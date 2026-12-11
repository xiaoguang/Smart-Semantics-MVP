package org.sourceanalysis.app.analysis.discovery;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.io.IOException;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.HashSet;
import org.sourceanalysis.app.analysis.inventory.VerifiedSourceTextSet;
import org.sourceanalysis.app.artifact.AnalysisRunId;
import org.sourceanalysis.app.artifact.ArtifactControls;
import org.sourceanalysis.app.artifact.ArtifactId;
import org.sourceanalysis.app.artifact.CanonicalModuleArtifactStore;
import org.sourceanalysis.app.artifact.ModuleArtifactRoot;
import org.sourceanalysis.app.artifact.ModuleReceiptId;
import org.sourceanalysis.app.artifact.ModuleCompletionStatus;
import org.sourceanalysis.app.artifact.Sha256Digest;
import java.util.Objects;
import java.util.jar.JarFile;
import org.sourceanalysis.app.analysis.code.JavaCompilationEnvironment;
import org.sourceanalysis.app.artifact.AnalysisStepKey;
import org.sourceanalysis.app.artifact.AnalysisStepModuleAddress;
import org.sourceanalysis.app.artifact.CanonicalJsonCodec;
import org.sourceanalysis.app.artifact.ModulePublicationReference;

/** Limited, module-scoped observations of API entries in an already admitted classpath. */
public final class FrameworkCapabilityEvidence {
  public static final String SCHEMA = "framework-capabilities-from-admitted-classpath";
  public static final String REPORT_SCHEMA = "application-capabilities-from-admitted-classpath";
  private static final JsonNodeFactory JSON = JsonNodeFactory.instance;
  private static final Map<FrameworkSignalKind, List<String>> API_ENTRIES = Map.of(
      FrameworkSignalKind.SPRING_MVC, List.of(
          "org/springframework/web/servlet/DispatcherServlet.class",
          "org/springframework/web/bind/annotation/RequestMapping.class"),
      FrameworkSignalKind.MYBATIS, List.of(
          "org/apache/ibatis/session/SqlSession.class",
          "org/apache/ibatis/annotations/Mapper.class"));

  private final ObjectNode value;
  private final ModulePublicationReference readiness;

  private FrameworkCapabilityEvidence(ObjectNode value, ModulePublicationReference readiness) {
    this.value = value.deepCopy();
    this.readiness = Objects.requireNonNull(readiness);
  }

  /** Does not load classes, evaluate dependencies, or retain JAR contents. */
  public static FrameworkCapabilityEvidence inspect(
      JavaCompilationEnvironment environment, ModulePublicationReference readiness) {
    Objects.requireNonNull(environment);
    requireReadinessAddress(readiness);
    ObjectNode root = JSON.objectNode().put("schemaVersion", SCHEMA)
        .put("sourceSnapshotId", environment.sourceSnapshotId());
    root.set("readiness", readinessWire(readiness));
    var inventory = environment.modules().get(0).project().sourceInventoryRef();
    root.putObject("sourceInventoryRef").put("artifactId", inventory.artifactId().value()).put("sha256", inventory.sha256().value());
    ArrayNode modules = root.putArray("modules");
    Map<String, JarObservation> observations = new LinkedHashMap<>();
    for (var module : environment.modules()) {
      if (!environment.sourceSnapshotId().equals(module.project().snapshotId())
          || !inventory.equals(module.project().sourceInventoryRef())) throw invalid();
      module.project().validateForJdt();
      ObjectNode item = modules.addObject().put("modulePath", module.modulePath())
          .put("classpathExportDigest", module.classpathExportDigest());
      ArrayNode roots = item.putArray("sourceRoots");
      module.project().sourceRoots().forEach(roots::add);
      ArrayNode identities = item.putArray("orderedClasspathSha256");
      module.project().orderedClasspathSha256().forEach(identities::add);
      Map<String, List<Integer>> locations = new LinkedHashMap<>();
      API_ENTRIES.values().stream().flatMap(List::stream).forEach(name -> locations.put(name, new ArrayList<>()));
      String unconfirmedReason = null;
      List<Path> classpath = module.project().classpath();
      for (int index = 0; index < classpath.size(); index++) {
        String hash = identities.get(index).asText();
        JarObservation observation = observations.get(hash);
        if (observation == null) {
          observation = inspectJar(classpath.get(index));
          observations.put(hash, observation);
        }
        if (observation.unconfirmedReason() != null) unconfirmedReason = observation.unconfirmedReason();
        for (String entry : observation.entries()) locations.get(entry).add(index);
      }
      boolean unavailable = unconfirmedReason != null;
      ArrayNode findings = item.putArray("findings");
      for (FrameworkSignalKind kind : List.of(FrameworkSignalKind.SPRING_MVC, FrameworkSignalKind.MYBATIS)) {
        List<String> entries = API_ENTRIES.get(kind);
        boolean conflict = entries.stream().anyMatch(name -> locations.get(name).size() > 1);
        boolean available = !unavailable && !conflict
            && entries.stream().allMatch(name -> locations.get(name).size() == 1);
        ObjectNode finding = findings.addObject().put("frameworkKind", kind.name())
            .put("status", available ? "AVAILABLE"
                : unavailable || conflict ? "UNCONFIRMED" : "NOT_DETECTED_IN_SELECTED_CLASSPATH");
        finding.put("reason", unavailable ? unconfirmedReason
            : conflict ? "DUPLICATE_API_ENTRIES" : available ? "STANDARD_API_ENTRIES_PRESENT" : "REQUIRED_API_NOT_DETECTED");
        ArrayNode anchors = finding.putArray("apiEntries");
        for (String entry : entries) {
          for (int position : locations.get(entry)) {
            anchors.addObject().put("apiEntry", entry).put("classpathPosition", position)
                .put("jarSha256", identities.get(position).asText());
          }
        }
      }
    }
    return new FrameworkCapabilityEvidence(root, readiness);
  }

  private record JarObservation(Set<String> entries, String unconfirmedReason) {}

  private static JarObservation inspectJar(Path path) {
    Set<String> found = new HashSet<>();
    try (JarFile jar = new JarFile(path.toFile(), false)) {
      for (String api : API_ENTRIES.values().stream().flatMap(List::stream).toList()) {
        if (jar.getJarEntry(api) != null) found.add(api);
      }
      boolean versionedOnly = jar.stream().anyMatch(entry -> entry.getName().startsWith("META-INF/versions/")
          && API_ENTRIES.values().stream().flatMap(List::stream)
              .anyMatch(api -> entry.getName().endsWith("/" + api) && !found.contains(api)));
      return new JarObservation(Set.copyOf(found), versionedOnly ? "MULTI_RELEASE_API_UNCONFIRMED" : null);
    } catch (IOException failure) {
      return new JarObservation(Set.of(), "CLASSPATH_JAR_UNREADABLE");
    }
  }

  public void requireSource(VerifiedSourceTextSet source) {
    if (!source.snapshotId().equals(value.path("sourceSnapshotId").asText())
        || !source.sourceInventoryRef().artifactId().value().equals(value.at("/sourceInventoryRef/artifactId").asText())
        || !source.sourceInventoryRef().sha256().value().equals(value.at("/sourceInventoryRef/sha256").asText())) throw invalid();
  }

  /** Reauthenticates persisted readiness; historical reopen never needs the original local JAR paths. */
  public static FrameworkCapabilityEvidence reopen(ObjectNode value, CanonicalModuleArtifactStore store,
      VerifiedSourceTextSet source, AnalysisRunId run, ArtifactControls controls) {
    try {
      if (!fields(value).equals(Set.of("schemaVersion", "sourceSnapshotId", "sourceInventoryRef", "readiness", "modules"))
          || !SCHEMA.equals(value.path("schemaVersion").asText())
          || !fields(value.path("sourceInventoryRef")).equals(Set.of("artifactId", "sha256"))) throw invalid();
      JsonNode ref = value.path("readiness");
      if (!fields(ref).equals(Set.of("runId", "moduleArtifactRoot", "moduleReceiptId", "moduleReceiptSha256"))
          || !run.value().equals(ref.path("runId").asText())) throw invalid();
      ModulePublicationReference readiness = new ModulePublicationReference(
          new AnalysisStepModuleAddress(run, AnalysisStepKey.APPLICATION_DISCOVERY, 5, "java-analysis-readiness"),
          ModuleArtifactRoot.parse(ref.path("moduleArtifactRoot").asText()), ModuleReceiptId.parse(ref.path("moduleReceiptId").asText()),
          Sha256Digest.parse(ref.path("moduleReceiptSha256").asText()));
      FrameworkCapabilityEvidence evidence = new FrameworkCapabilityEvidence(value, readiness);
      evidence.requireSource(source);
      var publication = store.reopen(readiness);
      if (!publication.reference().equals(readiness) || !publication.receipt().controls().equals(controls)
          || publication.receipt().status() != ModuleCompletionStatus.SUCCEEDED
          || !publication.receipt().upstreamArtifacts().contains(source.sourceInventoryRef())
          || !publication.receipt().upstreamArtifacts().contains(source.verifiedSnapshotRef())) throw invalid();
      if (publication.payloads().size() != 2) throw invalid();
      var readyPayload = publication.payloads().stream().filter(p -> p.descriptor().fileName().equals("java-analysis-readiness.json")
          && p.descriptor().schemaVersion().equals("java-analysis-readiness-v1")
          && p.descriptor().artifactType().equals("APPLICATION_DISCOVERY_JAVA_ANALYSIS_READINESS")).findFirst().orElseThrow();
      JsonNode ready = new CanonicalJsonCodec().parseCanonical(readyPayload.canonicalUtf8());
      if (!"READY".equals(ready.path("readiness").asText()) || !source.snapshotId().equals(ready.path("sourceSnapshotId").asText())
          || ready.path("moduleCount").asInt(-1) != value.path("modules").size()) throw invalid();
      var envPayload = publication.payloads().stream().filter(p -> p.descriptor().fileName().equals("java-compilation-environment.json")
          && p.descriptor().schemaVersion().equals("java-compilation-environment-v1")
          && p.descriptor().artifactType().equals("APPLICATION_DISCOVERY_JAVA_COMPILATION_ENVIRONMENT")).findFirst().orElseThrow();
      JsonNode environment = new CanonicalJsonCodec().parseCanonical(envPayload.canonicalUtf8());
      if (!source.snapshotId().equals(environment.path("sourceSnapshotId").asText())
          || !"READY".equals(environment.path("status").asText())
          || !value.path("modules").isArray() || value.path("modules").isEmpty()
          || environment.path("modules").size() != value.path("modules").size()) throw invalid();
      Set<String> moduleNames = new HashSet<>();
      for (int i = 0; i < value.path("modules").size(); i++) {
        JsonNode module = value.path("modules").get(i);
        JsonNode admitted = environment.path("modules").get(i);
        if (!fields(module).equals(Set.of("modulePath", "sourceRoots", "classpathExportDigest", "orderedClasspathSha256", "findings"))
            || !moduleNames.add(module.path("modulePath").asText())) throw invalid();
        for (String field : List.of("modulePath", "sourceRoots", "classpathExportDigest", "orderedClasspathSha256"))
          if (!module.path(field).equals(admitted.path(field))) throw invalid();
        if (!module.path("findings").isArray() || module.path("findings").size() != API_ENTRIES.size()) throw invalid();
        Set<FrameworkSignalKind> kinds = new HashSet<>();
        for (JsonNode finding : module.path("findings")) {
          FrameworkSignalKind kind = FrameworkSignalKind.valueOf(finding.path("frameworkKind").asText());
          if (!fields(finding).equals(Set.of("frameworkKind", "status", "reason", "apiEntries"))
              || !API_ENTRIES.containsKey(kind) || !kinds.add(kind) || !finding.path("apiEntries").isArray()
              || !Set.of("AVAILABLE", "UNCONFIRMED", "NOT_DETECTED_IN_SELECTED_CLASSPATH").contains(finding.path("status").asText())) throw invalid();
          Map<String, Set<Integer>> anchors = new LinkedHashMap<>();
          for (JsonNode anchor : finding.path("apiEntries")) {
            String api = anchor.path("apiEntry").asText();
            int position = anchor.path("classpathPosition").asInt(-1);
            if (!fields(anchor).equals(Set.of("apiEntry", "classpathPosition", "jarSha256")) || !API_ENTRIES.get(kind).contains(api)
                || !anchor.path("classpathPosition").isIntegralNumber() || position < 0 || position >= module.path("orderedClasspathSha256").size()
                || !anchor.path("jarSha256").equals(module.path("orderedClasspathSha256").get(position))
                || !anchors.computeIfAbsent(api, ignored -> new HashSet<>()).add(position)) throw invalid();
          }
          if ("AVAILABLE".equals(finding.path("status").asText())
              && !API_ENTRIES.get(kind).stream().allMatch(api -> anchors.getOrDefault(api, Set.of()).size() == 1)) throw invalid();
        }
      }
      return evidence;
    } catch (ApplicationDiscoveryException failure) { throw failure;
    } catch (RuntimeException failure) { throw invalid(); }
  }

  private static Set<String> fields(JsonNode node) {
    Set<String> keys = new HashSet<>(); node.fieldNames().forEachRemaining(keys::add); return keys;
  }

  public ObjectNode toJson() {
    return value.deepCopy();
  }

  public String fingerprint() {
    try {
      return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
          .digest(new CanonicalJsonCodec().encodeCanonical(value).copyToByteArray()));
    } catch (NoSuchAlgorithmException impossible) {
      throw new IllegalStateException(impossible);
    }
  }

  public ModulePublicationReference readiness() {
    return readiness;
  }

  public void requireProfile(ArtifactId profileId, VerifiedSourceTextSet source,
      org.sourceanalysis.app.analysis.inventory.VerifiedSourceInventoryReference frozen, ArtifactControls controls) {
    requireSource(source);
    var expected = new ApplicationProfileDetector(reference -> source).detectWithCapabilities(
        frozen, DiscoveryProfile.classpathCapabilities(), controls, this);
    if (!profileId.equals(expected.applicationProfileId())) throw invalid();
  }

  /** A module's library availability does not imply that it has any business entry. */
  public boolean supports(String sourcePath, FrameworkSignalKind kind) {
    List<JsonNode> owners = new ArrayList<>();
    for (JsonNode module : value.path("modules")) {
      for (JsonNode root : module.path("sourceRoots")) {
        if (".".equals(root.asText()) || sourcePath.startsWith(root.asText() + "/")) {
          owners.add(module);
          break;
        }
      }
    }
    if (owners.size() != 1) return false;
    for (JsonNode finding : owners.get(0).path("findings")) {
      if (kind.name().equals(finding.path("frameworkKind").asText()))
        return "AVAILABLE".equals(finding.path("status").asText());
    }
    return false;
  }

  private static ObjectNode readinessWire(ModulePublicationReference reference) {
    AnalysisStepModuleAddress address = (AnalysisStepModuleAddress) reference.address();
    return JSON.objectNode().put("runId", address.runId().value())
        .put("moduleArtifactRoot", reference.moduleArtifactRoot().value())
        .put("moduleReceiptId", reference.moduleReceiptId().value())
        .put("moduleReceiptSha256", reference.moduleReceiptSha256().value());
  }

  private static void requireReadinessAddress(ModulePublicationReference reference) {
    if (reference == null || !(reference.address() instanceof AnalysisStepModuleAddress address)
        || address.analysisStepKey() != AnalysisStepKey.APPLICATION_DISCOVERY
        || address.moduleNumber() != 5 || !"java-analysis-readiness".equals(address.moduleKey())) throw invalid();
  }

  private static ApplicationDiscoveryException invalid() {
    return new ApplicationDiscoveryException("FRAMEWORK_CAPABILITY_EVIDENCE_INVALID");
  }
}
