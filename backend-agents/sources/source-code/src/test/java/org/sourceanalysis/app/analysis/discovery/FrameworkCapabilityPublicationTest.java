package org.sourceanalysis.app.analysis.discovery;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.jar.JarEntry;
import java.util.jar.JarOutputStream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.sourceanalysis.app.analysis.code.*;
import org.sourceanalysis.app.analysis.graph.ProgramGraphsExecution;
import org.sourceanalysis.app.analysis.inventory.*;
import org.sourceanalysis.app.artifact.*;

/** Real stores and a new JVM, with a finite engine catalog; no JDT or model startup. */
class FrameworkCapabilityPublicationTest {
  @TempDir Path directory;
  private static final CanonicalJsonCodec JSON = new CanonicalJsonCodec();
  private static final ArtifactStoreLimits LIMITS = new ArtifactStoreLimits(8, 200_000, 800_000, 20);

  @Test
  void publishesTransitiveCapabilityAndConsumesItInAnotherJvmWithoutLocalJars() throws Exception {
    var policies = policies();
    var source = source(policies);
    Path store = Files.createDirectory(directory.resolve("store"));
    Path jar = apiJar(directory.resolve("internal-client.jar"));
    var environment = environment(source, jar);
    ApplicationDiscoveryReference result;
    try (var handle = RunStoreBootstrap.openForTest(store)) {
      var modules = new FileSystemCanonicalModuleArtifactStore(handle, JSON, policies, LIMITS);
      var steps = new FileSystemCanonicalAnalysisStepArtifactStore(handle, JSON, policies, LIMITS);
      var readiness = publishReadiness(modules, policies, source, environment);
      var evidence = FrameworkCapabilityEvidence.inspect(environment, readiness);
      var verified = FrameworkCapabilityEvidence.reopen(evidence.toJson(), modules, source,
          ApplicationDiscoveryExecutionTest.frozenSource().publication().address().runId(), source.controls());
      assertThat(verified.supports("src/main/java/com/example/DepotHeadController.java", FrameworkSignalKind.SPRING_MVC)).isTrue();
      ObjectNode drift = evidence.toJson();
      ((ObjectNode) drift.path("modules").get(0)).put("classpathExportDigest", "f".repeat(64));
      assertThatThrownBy(() -> FrameworkCapabilityEvidence.reopen(drift, modules, source,
          ApplicationDiscoveryExecutionTest.frozenSource().publication().address().runId(), source.controls()))
          .hasMessageContaining("FRAMEWORK_CAPABILITY");
      result = new ApplicationDiscoveryExecutor(reference -> source, modules, steps,
          ApplicationDiscoveryExecutionTest.catalogSession(source)).execute(
              new ApplicationDiscoveryRequest(new AnalysisStepPublicationAddress(
                  ApplicationDiscoveryExecutionTest.frozenSource().publication().address().runId(), AnalysisStepKey.APPLICATION_DISCOVERY),
                  ApplicationDiscoveryExecutionTest.frozenSource(), DiscoveryProfile.classpathCapabilities()), environment, readiness);
      var report = steps.reopen(result.publication()).semanticPayloads().stream()
          .filter(p -> p.descriptor().fileName().equals("capability-report.json")).findFirst().orElseThrow();
      assertThat(report.descriptor().schemaVersion()).isEqualTo(FrameworkCapabilityEvidence.REPORT_SCHEMA);
      var step = steps.reopen(result.publication());
      var provenance = (AnalysisStepPublisherModuleProvenance) step.receipt().publicationProvenance();
      var publisher = modules.reopen(provenance.publisherSpecificationModuleReference());
      var wrongProducerPayloads = publisher.payloads().stream().map(p -> new CanonicalModulePayload(
          p.descriptor().fileName(), p.descriptor().artifactType(), p.descriptor().schemaVersion(),
          p.descriptor().artifactId(), p.descriptor().mediaType(), p.canonicalUtf8())).toList();
      assertThatThrownBy(() -> modules.install(new ModuleInstallRequest(new AnalysisStepModuleAddress(
          AnalysisRunId.parse("analysis-run:" + "f".repeat(64)), AnalysisStepKey.APPLICATION_DISCOVERY, 4, "publish"),
          "v4", publisher.receipt().upstreamArtifacts(), publisher.receipt().controls(), publisher.receipt().status(),
          publisher.receipt().gapRefs(), wrongProducerPayloads))).hasMessageContaining("MODULE_INSTALL_REQUEST_INVALID");

      var document = JSON.parseCanonical(report.canonicalUtf8());
      assertThat(document.at("/repositoryEntryCoverage/entryCount").asInt()).isEqualTo(1);
      assertThat(document.at("/frameworkCapabilities/modules/0/findings/0/status").asText()).isEqualTo("AVAILABLE");
      assertThat(new ProgramGraphsExecution(reference -> source, modules, steps).reopenMapperCatalog(
          ApplicationDiscoveryExecutionTest.frozenSource(), result, source.controls())).hasSize(1);
    }
    Files.delete(jar);
    var ref = result.publication();
    List<String> command = new ArrayList<>();
    if (Boolean.getBoolean("portability.measureRss") && System.getProperty("os.name").contains("Mac") && Files.isExecutable(Path.of("/usr/bin/time")))
      command.addAll(List.of("/usr/bin/time", "-l"));
    command.addAll(List.of(Path.of(System.getProperty("java.home"), "bin", "java").toString(),
        "-Xmx256m", "-cp", System.getProperty("surefire.test.class.path", System.getProperty("java.class.path")),
        FrameworkCapabilityPublicationTest.class.getName(), store.toString(), ref.analysisStepArtifactRoot().value(),
        ref.analysisStepReceiptId().value(), ref.analysisStepReceiptSha256().value()));
    long reopenStarted = System.nanoTime();
    Process process = new ProcessBuilder(command)
        .redirectErrorStream(true).redirectOutput(directory.resolve("reopen.log").toFile()).start();
    boolean completed = process.waitFor(45, TimeUnit.SECONDS);
    if (!completed) process.destroyForcibly();
    assertThat(completed).isTrue();
    assertThat(process.exitValue()).withFailMessage(Files.readString(directory.resolve("reopen.log"))).isZero();
    assertThat(Files.readString(directory.resolve("reopen.log"))).contains("FRESH_CAPABILITY_CONSUMER_OK");
    String receiptDirectory = System.getProperty("portability.receiptDirectory");
    if (receiptDirectory != null) {
      Path receipts = Files.createDirectories(Path.of(receiptDirectory));
      Files.copy(directory.resolve("reopen.log"), receipts.resolve("capability-fresh-reopen.log"), java.nio.file.StandardCopyOption.REPLACE_EXISTING);
      Files.writeString(receipts.resolve("capability-fresh-reopen-seconds.txt"), Double.toString((System.nanoTime() - reopenStarted) / 1e9));
    }

  }

  public static void main(String[] args) throws Exception {
    var policies = policies();
    var source = source(policies);
    try (var handle = RunStoreBootstrap.open(Path.of(args[0]))) {
      var modules = new FileSystemCanonicalModuleArtifactStore(handle, JSON, policies, LIMITS);
      var steps = new FileSystemCanonicalAnalysisStepArtifactStore(handle, JSON, policies, LIMITS);
      var result = new ApplicationDiscoveryReference(new AnalysisStepPublicationReference(
          new AnalysisStepPublicationAddress(ApplicationDiscoveryExecutionTest.frozenSource().publication().address().runId(),
              AnalysisStepKey.APPLICATION_DISCOVERY), AnalysisStepArtifactRoot.parse(args[1]),
          AnalysisStepReceiptId.parse(args[2]), Sha256Digest.parse(args[3])));
      if (new ProgramGraphsExecution(reference -> source, modules, steps).reopenMapperCatalog(
          ApplicationDiscoveryExecutionTest.frozenSource(), result, source.controls()).size() != 1) throw new AssertionError();
      System.out.println("FRESH_CAPABILITY_CONSUMER_OK");
    }
  }

  private static VerifiedSourceTextSet source(CanonicalArtifactPolicyRegistry policies) {
    var original = ApplicationDiscoveryExecutionTest.source(new ArtifactControls(hash('9'), hash('a'), hash('b'), null, policies.reference()));
    var documents = new ArrayList<>(original.documents());
    documents.set(0, ApplicationDiscoveryExecutionTest.document("pom.xml",
        "<project><dependencies><dependency><groupId>example</groupId><artifactId>internal-runtime</artifactId></dependency></dependencies></project>"));
    return new VerifiedSourceTextSet(original.snapshotId(), original.inventoryScopeKind(), original.repositoryCompletionEligible(),
        original.capabilityProfileRef(), original.sourceInventoryRef(), original.verifiedSnapshotRef(), original.controls(), documents);
  }

  private static CanonicalArtifactPolicyRegistry policies() throws Exception {
    try (var in = FrameworkCapabilityPublicationTest.class.getResourceAsStream("/org/sourceanalysis/app/artifact/policies/technical-portability-canonical-registry.json")) {
      return CanonicalArtifactPolicyRegistry.load(ImmutableBytes.copyOf(in.readAllBytes()), JSON);
    }
  }

  private static JavaCompilationEnvironment environment(VerifiedSourceTextSet source, Path jar) {
    var project = VerifiedJavaProject.fromVerifiedSourceTextSetPartition(source, List.of("src/main/java"),
        source.documents().stream().map(VerifiedSourceTextDocument::path).filter(p -> p.endsWith(".java")).toList(), List.of(jar), "17");
    return new JavaCompilationEnvironment(source.snapshotId(), List.of(new JavaCompilationModuleEnvironment(".", project, "c".repeat(64),
        new JavaModuleTargetPlatform(".", "JavaSE-17", Path.of(System.getProperty("java.home")), "17"),
        new JavaCompilationTarget("17", null, null), List.of())));
  }

  private static Path apiJar(Path path) throws Exception {
    try (var out = new JarOutputStream(Files.newOutputStream(path))) {
      for (String api : List.of("org/springframework/web/servlet/DispatcherServlet.class", "org/springframework/web/bind/annotation/RequestMapping.class")) {
        out.putNextEntry(new JarEntry(api)); out.write(new byte[] {0}); out.closeEntry();
      }
    }
    return path;
  }

  private static ModulePublicationReference publishReadiness(CanonicalModuleArtifactStore store, CanonicalArtifactPolicyRegistry policies,
      VerifiedSourceTextSet source, JavaCompilationEnvironment environment) throws Exception {
    ObjectNode report = JsonNodeFactory.instance.objectNode().put("readiness", "READY").put("sourceSnapshotId", source.snapshotId()).put("moduleCount", 1);
    ObjectNode env = JsonNodeFactory.instance.objectNode().put("status", "READY").put("sourceSnapshotId", source.snapshotId());
    var module = environment.modules().get(0);
    var value = env.putArray("modules").addObject().put("modulePath", module.modulePath()).put("classpathExportDigest", module.classpathExportDigest());
    value.putArray("sourceRoots").add("src/main/java");
    var jars = value.putArray("orderedClasspathSha256"); module.project().orderedClasspathSha256().forEach(jars::add);
    return store.install(new ModuleInstallRequest(new AnalysisStepModuleAddress(
        ApplicationDiscoveryExecutionTest.frozenSource().publication().address().runId(), AnalysisStepKey.APPLICATION_DISCOVERY, 5, "java-analysis-readiness"),
        "v1", java.util.stream.Stream.of(source.sourceInventoryRef(), source.verifiedSnapshotRef()).sorted(java.util.Comparator.comparing(reference -> reference.artifactId().value())).toList(), source.controls(), ModuleCompletionStatus.SUCCEEDED, List.of(),
        List.of(payload(policies, "java-analysis-readiness.json", "APPLICATION_DISCOVERY_JAVA_ANALYSIS_READINESS", "java-analysis-readiness-v1", report),
            payload(policies, "java-compilation-environment.json", "APPLICATION_DISCOVERY_JAVA_COMPILATION_ENVIRONMENT", "java-compilation-environment-v1", env)))).reference();
  }

  private static CanonicalModulePayload payload(CanonicalArtifactPolicyRegistry policies, String name, String type, String schema, ObjectNode value) throws Exception {
    value.put("schemaVersion", schema).put("artifactType", type);
    var policy = policies.resolve(new ArtifactPolicyKey(type, schema));
    var bytes = new java.io.ByteArrayOutputStream();
    for (byte[] part : List.of("canonical-standalone-json-artifact-id-v1".getBytes(StandardCharsets.UTF_8), schema.getBytes(StandardCharsets.UTF_8),
        type.getBytes(StandardCharsets.UTF_8), JSON.encodeCanonical(value).copyToByteArray())) {
      bytes.write(ByteBuffer.allocate(8).putLong(part.length).array()); bytes.write(part);
    }
    var id = ArtifactId.parse(policy.artifactIdPrefix() + ":" + HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes.toByteArray())));
    value.put("artifactId", id.value());
    return new CanonicalModulePayload(name, type, schema, id, CanonicalMediaType.APPLICATION_JSON, JSON.encodeCanonical(value));
  }

  private static Sha256Digest hash(char value) { return Sha256Digest.parse(String.valueOf(value).repeat(64)); }
}
