package org.sourceanalysis.app.artifact;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.sourceanalysis.app.analysis.interpretation.ontology.UseTaskManifest;
import org.sourceanalysis.app.analysis.knowledge.OntologyPublicationSupport;

/** Finite public-store invariants for the exact v2 use-manifest standalone payload. */
class OntologyUseManifestCanonicalStoreContractTest {
  private static final ObjectMapper JSON = new ObjectMapper();
  private static final CanonicalJsonCodec CODEC = new CanonicalJsonCodec();
  private static final String MANIFEST_FILE = "ontology-task-manifest.json";
  private static final String MANIFEST_TYPE = "FLOW_INTERPRETATION_ONTOLOGY_TASK_MANIFEST";
  private static final String MANIFEST_SCHEMA = "ontology-use-task-manifest-v1";
  private static final String RESULTS_FILE = "ontology-single-results.jsonl";
  private static final String RESULTS_TYPE = "FLOW_INTERPRETATION_ONTOLOGY_SINGLE_RESULTS";
  private static final String RESULTS_SCHEMA = "ontology-use-round-result-v1";
  private static final String COVERAGE_FILE = "ontology-single-coverage.json";
  private static final String COVERAGE_TYPE = "FLOW_INTERPRETATION_ONTOLOGY_COVERAGE";
  private static final String COVERAGE_SCHEMA = "ontology-use-coverage-v1";
  private static final String STANDALONE_ID_DOMAIN = "canonical-standalone-json-artifact-id-v1";
  private static final int ENVELOPE_MEMORY_TASK_COUNT = 512;
  private static final int ENVELOPE_MEMORY_TEXT_CHARS = 20_000;
  private static final int ENVELOPE_MEMORY_CHILD_HEAP_MB = 96;
  private static final int ENVELOPE_MEMORY_CHILD_TIMEOUT_SECONDS = 60;
  private static final int READER_MEMORY_CHILD_HEAP_MB = 160;
  private static final int READER_MEMORY_CHILD_TIMEOUT_SECONDS = 90;

  @TempDir Path temporaryDirectory;

  @Test
  void installsAndFreshReopensActualUseManifestWithIndependentCanonicalBytesAndId() throws Exception {
    Scenario scenario = installScenario(temporaryDirectory.resolve("fresh-reopen"), 8, null);
    CanonicalModulePayload manifestPayload = scenario.payloads().get(2);
    ExpectedStandalone expected = expectedStandalone(scenario.policies(), scenario.manifestContent());

    assertThat(manifestPayload.canonicalUtf8()).isEqualTo(expected.bytes());
    assertThat(manifestPayload.artifactId()).isEqualTo(expected.artifactId());
    assertThat(scenario.installed().artifactDescriptors())
        .extracting(ArtifactDescriptor::fileName)
        .containsExactly(COVERAGE_FILE, RESULTS_FILE, MANIFEST_FILE);

    ReopenedModulePublication reopened;
    try (RunStoreHandle handle = RunStoreBootstrap.open(scenario.root())) {
      CanonicalModuleArtifactStore modules =
          OntologyP09StorageFixture.moduleStore(handle, scenario.policies());
      reopened = modules.reopen(scenario.installed().reference());
    }

    CanonicalModulePayload reopenedManifest =
        reopened.payloads().stream()
            .filter(payload -> MANIFEST_FILE.equals(payload.descriptor().fileName()))
            .map(
                payload ->
                    new CanonicalModulePayload(
                        payload.descriptor().fileName(),
                        payload.descriptor().artifactType(),
                        payload.descriptor().schemaVersion(),
                        payload.descriptor().artifactId(),
                        payload.descriptor().mediaType(),
                        payload.canonicalUtf8()))
            .findFirst()
            .orElseThrow();
    assertThat(reopenedManifest.canonicalUtf8()).isEqualTo(expected.bytes());
    assertThat(reopenedManifest.artifactId()).isEqualTo(expected.artifactId());

    ObjectNode persisted = (ObjectNode) CODEC.parseCanonical(reopenedManifest.canonicalUtf8());
    assertThat(persisted.path("tasks")).isEqualTo(scenario.manifestContent().path("tasks"));
    ObjectNode domain = persisted.deepCopy();
    domain.remove("artifactType");
    domain.remove("artifactId");
    UseTaskManifest reopenedManifestGraph = UseTaskManifest.reopen(domain);
    assertThat(reopenedManifestGraph.tasks())
        .extracting(UseTaskManifest.Task::taskRef)
        .containsExactlyElementsOf(
            scenario.manifest().tasks().stream().map(UseTaskManifest.Task::taskRef).toList());
  }

  @Test
  void keepsIndependentArtifactIdCalculationForFirstAndMiddleRootPositions() throws Exception {
    Scenario first = installScenario(temporaryDirectory.resolve("root-first"), 6, null);
    CanonicalModulePayload firstPayload = first.payloads().get(2);
    assertThat(fieldOffset(firstPayload.canonicalUtf8(), "artifactId")).isEqualTo(1);
    assertThat(firstPayload.canonicalUtf8())
        .isEqualTo(expectedStandalone(first.policies(), first.manifestContent()).bytes());

    ObjectNode middleContent = first.manifestContent().deepCopy();
    middleContent.putObject("a-before").put("value", "前置\n\\\"");
    middleContent.putObject("z-after").put("value", "后置");
    Scenario middle = installScenario(temporaryDirectory.resolve("root-middle"), 7, middleContent);
    CanonicalModulePayload middlePayload = middle.payloads().get(2);
    int before = fieldOffset(middlePayload.canonicalUtf8(), "a-before");
    int artifactId = fieldOffset(middlePayload.canonicalUtf8(), "artifactId");
    int artifactType = fieldOffset(middlePayload.canonicalUtf8(), "artifactType");
    int after = fieldOffset(middlePayload.canonicalUtf8(), "z-after");
    assertThat(before).isLessThan(artifactId);
    assertThat(artifactId).isLessThan(artifactType);
    assertThat(artifactType).isLessThan(after);
    assertThat(middlePayload.canonicalUtf8())
        .isEqualTo(expectedStandalone(middle.policies(), middleContent).bytes());

    try (RunStoreHandle handle = RunStoreBootstrap.open(middle.root())) {
      CanonicalModuleArtifactStore modules =
          OntologyP09StorageFixture.moduleStore(handle, middle.policies());
      assertThat(modules.reopen(middle.installed().reference()).payloads())
          .extracting(payload -> payload.descriptor().fileName())
          .containsExactly(COVERAGE_FILE, RESULTS_FILE, MANIFEST_FILE);
    }
  }

  @Test
  void publishesCompleteUseManifestEnvelopeWithinBoundedFreshJvmMemory() throws Exception {
    String testClasspath = System.getProperty("surefire.test.class.path");
    assertThat(testClasspath).as("Surefire must provide the actual test classpath").isNotBlank();

    Process child =
        new ProcessBuilder(
                javaExecutable(),
                "-Xmx" + ENVELOPE_MEMORY_CHILD_HEAP_MB + "m",
                "-Dfile.encoding=UTF-8",
                "-cp",
                testClasspath,
                ManifestEnvelopeMemoryChild.class.getName())
            .redirectErrorStream(true)
            .start();
    boolean completed = child.waitFor(ENVELOPE_MEMORY_CHILD_TIMEOUT_SECONDS, TimeUnit.SECONDS);
    if (!completed) {
      child.destroyForcibly();
      child.waitFor(5, TimeUnit.SECONDS);
    }
    String receipt = new String(child.getInputStream().readAllBytes(), StandardCharsets.UTF_8);

    assertThat(completed).as("bounded envelope child receipt: %s", receipt).isTrue();
    assertThat(child.exitValue()).as("bounded envelope child receipt: %s", receipt).isZero();
    assertThat(receipt)
        .contains(
            "success=true",
            "payloadSize=",
            "payloadSha256=",
            "artifactId=flow-interpretation-ontology-task-manifest:");
  }

  @Test
  void readsCompleteUseManifestThroughStandaloneDocumentWithinBoundedFreshJvmMemory()
      throws Exception {
    String testClasspath = System.getProperty("surefire.test.class.path");
    assertThat(testClasspath).as("Surefire must provide the actual test classpath").isNotBlank();

    Process child =
        new ProcessBuilder(
                javaExecutable(),
                "-Xmx" + READER_MEMORY_CHILD_HEAP_MB + "m",
                "-Dfile.encoding=UTF-8",
                "-cp",
                testClasspath,
                ManifestReaderMemoryChild.class.getName())
            .redirectErrorStream(true)
            .start();
    boolean completed = child.waitFor(READER_MEMORY_CHILD_TIMEOUT_SECONDS, TimeUnit.SECONDS);
    if (!completed) {
      child.destroyForcibly();
      child.waitFor(5, TimeUnit.SECONDS);
    }
    String receipt = new String(child.getInputStream().readAllBytes(), StandardCharsets.UTF_8);

    assertThat(completed).as("bounded reader child receipt: %s", receipt).isTrue();
    assertThat(child.exitValue()).as("bounded reader child receipt: %s", receipt).isZero();
    assertThat(receipt)
        .contains(
            "success=true",
            "taskCount=" + ENVELOPE_MEMORY_TASK_COUNT,
            "metadataVerified=true",
            "payloadSize=",
            "payloadSha256=",
            "artifactId=flow-interpretation-ontology-task-manifest:");
  }

  @Test
  void standaloneDocumentRejectsRawNoncanonicalUseManifestBytesBeforeReturningDocument()
      throws Exception {
    Path root = temporaryDirectory.resolve("reader-negative-cases");
    Files.createDirectory(root);
    CanonicalArtifactPolicyRegistry policies = OntologyP09StorageFixture.policies();

    try (RunStoreHandle handle = RunStoreBootstrap.openForTest(root)) {
      CanonicalModuleArtifactStore modules =
          OntologyP09StorageFixture.moduleStore(handle, policies);
      CanonicalAnalysisStepArtifactStore steps =
          OntologyP09StorageFixture.stepStore(handle, policies);
      ArtifactControls controls = OntologyP09StorageFixture.controls(policies);
      OntologyP09StorageFixture.Step05 step05 =
          OntologyP09StorageFixture.frozenStep05(modules, steps, controls, policies);
      ObjectNode content = withWireValues(OntologyP09StorageFixture.useManifest(step05).toJson());
      CanonicalModulePayload base =
          OntologyPublicationSupport.standalonePayload(
              modules, MANIFEST_FILE, MANIFEST_TYPE, MANIFEST_SCHEMA, content);
      List<byte[]> invalidFixtures =
          List.of(
              prepend(base, " "),
              artifactIdLast(base),
              duplicateRootField(base, "sourceKey", "duplicate"));

      for (int index = 0; index < invalidFixtures.size(); index++) {
        ImmutableBytes raw = ImmutableBytes.copyOf(invalidFixtures.get(index));
        assertThatThrownBy(
                () ->
                    standaloneDocument(
                        verified(base, raw), MANIFEST_FILE, MANIFEST_TYPE, MANIFEST_SCHEMA))
            .as("direct reader raw invalid fixture %d", index)
            .isInstanceOf(IllegalArgumentException.class);
      }
    }
  }

  @Test
  void preservesExistingStrictNegativeClassificationsForUseManifestTransportAndIdentity() throws Exception {
    Path root = temporaryDirectory.resolve("negative-cases");
    Files.createDirectory(root);
    CanonicalArtifactPolicyRegistry policies = OntologyP09StorageFixture.policies();
    ArtifactControls controls = OntologyP09StorageFixture.controls(policies);

    try (RunStoreHandle handle = RunStoreBootstrap.openForTest(root)) {
      CanonicalModuleArtifactStore modules =
          OntologyP09StorageFixture.moduleStore(handle, policies);
      CanonicalAnalysisStepArtifactStore steps =
          OntologyP09StorageFixture.stepStore(handle, policies);
      OntologyP09StorageFixture.Step05 step05 =
          OntologyP09StorageFixture.frozenStep05(modules, steps, controls, policies);
      ObjectNode content = withWireValues(OntologyP09StorageFixture.useManifest(step05).toJson());
      PayloadSet base = payloads(modules, content);

      ObjectNode badIdDocument =
          (ObjectNode) CODEC.parseCanonical(base.manifest().canonicalUtf8());
      String badArtifactId =
          policies
                  .resolve(new ArtifactPolicyKey(MANIFEST_TYPE, MANIFEST_SCHEMA))
                  .artifactIdPrefix()
              + ":"
              + "0".repeat(64);
      badIdDocument.put("artifactId", badArtifactId);
      CanonicalModulePayload badIdPayload =
          new CanonicalModulePayload(
              MANIFEST_FILE,
              MANIFEST_TYPE,
              MANIFEST_SCHEMA,
              ArtifactId.parse(badArtifactId),
              CanonicalMediaType.APPLICATION_JSON,
              CODEC.encodeCanonical(badIdDocument));
      assertRejected(
          modules,
          request(run(10), controls, replaceManifest(base, badIdPayload).payloads()),
          "MODULE_INSTALL_REQUEST_INVALID");

      assertRejected(
          modules,
          request(
              run(11),
              controls,
              replaceManifest(
                      base, payloadWithBytes(base.manifest(), prepend(base.manifest(), " ")))
                  .payloads()),
          "MODULE_PAYLOAD_NOT_CANONICAL");
      assertRejected(
          modules,
          request(
              run(12),
              controls,
              replaceManifest(
                      base, payloadWithBytes(base.manifest(), artifactIdLast(base.manifest())))
                  .payloads()),
          "MODULE_PAYLOAD_NOT_CANONICAL");
      assertRejected(
          modules,
          request(
              run(13),
              controls,
              replaceManifest(base, payloadWithBytes(base.manifest(), append(base.manifest(), "{}")))
                  .payloads()),
          "MODULE_PAYLOAD_NOT_CANONICAL");
      assertRejected(
          modules,
          request(
              run(14),
              controls,
              replaceManifest(
                      base,
                      payloadWithBytes(
                          base.manifest(),
                          replaceOnce(base.manifest().canonicalUtf8(), "\\n", "\\u000a")))
                  .payloads()),
          "MODULE_PAYLOAD_NOT_CANONICAL");
      assertRejected(
          modules,
          request(
              run(15),
              controls,
              replaceManifest(
                      base,
                      payloadWithBytes(
                          base.manifest(),
                          replaceOnce(
                              base.manifest().canonicalUtf8(),
                              "\"smallInteger\":7,",
                              "\"smallInteger\":07,")))
                  .payloads()),
          "MODULE_PAYLOAD_NOT_CANONICAL");
      assertRejected(
          modules,
          request(
              run(16),
              controls,
              replaceManifest(
                      base,
                      payloadWithBytes(
                          base.manifest(), duplicateRootField(base.manifest(), "sourceKey", "duplicate")))
                  .payloads()),
          "MODULE_PAYLOAD_NOT_CANONICAL");

      ObjectNode wrongSchemaContent = content.deepCopy();
      wrongSchemaContent.put("schemaVersion", "ontology-task-manifest-v1");
      CanonicalModulePayload wrongSchema =
          OntologyPublicationSupport.standalonePayload(
              modules,
              MANIFEST_FILE,
              MANIFEST_TYPE,
              "ontology-task-manifest-v1",
              wrongSchemaContent);
      assertRejected(
          modules,
          request(run(17), controls, replaceManifest(base, wrongSchema).payloads()),
          "MODULE_INSTALL_REQUEST_INVALID");
    }
  }

  private Scenario installScenario(Path root, int runDigit, ObjectNode suppliedContent)
      throws Exception {
    Files.createDirectory(root);
    CanonicalArtifactPolicyRegistry policies = OntologyP09StorageFixture.policies();
    ArtifactControls controls = OntologyP09StorageFixture.controls(policies);
    InstalledModulePublication installed;
    UseTaskManifest manifest;
    ObjectNode content;
    PayloadSet payloadSet;
    try (RunStoreHandle handle = RunStoreBootstrap.openForTest(root)) {
      CanonicalModuleArtifactStore modules =
          OntologyP09StorageFixture.moduleStore(handle, policies);
      CanonicalAnalysisStepArtifactStore steps =
          OntologyP09StorageFixture.stepStore(handle, policies);
      OntologyP09StorageFixture.Step05 step05 =
          OntologyP09StorageFixture.frozenStep05(modules, steps, controls, policies);
      manifest = OntologyP09StorageFixture.useManifest(step05);
      content = suppliedContent == null ? manifest.toJson() : suppliedContent.deepCopy();
      payloadSet = payloads(modules, content);
      installed = modules.install(request(run(runDigit), controls, payloadSet.payloads()));
    }
    return new Scenario(root, policies, controls, manifest, content, payloadSet.payloads(), installed);
  }

  private static PayloadSet payloads(CanonicalModuleArtifactStore modules, ObjectNode manifest) {
    CanonicalModulePayload manifestPayload =
        OntologyPublicationSupport.standalonePayload(
            modules, MANIFEST_FILE, MANIFEST_TYPE, MANIFEST_SCHEMA, manifest);
    ObjectNode header =
        JSON.createObjectNode()
            .put("schemaVersion", RESULTS_SCHEMA)
            .put("artifactType", RESULTS_TYPE)
            .put("recordKind", "HEADER");
    CanonicalModulePayload resultsPayload =
        OntologyPublicationSupport.jsonlPayload(
            modules, RESULTS_FILE, RESULTS_TYPE, RESULTS_SCHEMA, List.of(header));
    ObjectNode coverage =
        JSON.createObjectNode()
            .put("schemaVersion", COVERAGE_SCHEMA)
            .put("sourceKey", manifest.path("sourceKey").asText())
            .put("status", "COMPLETE");
    CanonicalModulePayload coveragePayload =
        OntologyPublicationSupport.standalonePayload(
            modules, COVERAGE_FILE, COVERAGE_TYPE, COVERAGE_SCHEMA, coverage);
    return new PayloadSet(List.of(coveragePayload, resultsPayload, manifestPayload));
  }

  private static ModuleInstallRequest request(
      AnalysisRunId run, ArtifactControls controls, List<CanonicalModulePayload> payloads) {
    return new ModuleInstallRequest(
        new AnalysisStepModuleAddress(
            run, AnalysisStepKey.FLOW_INTERPRETATION, 12, "ontology-single-recognizer"),
        "v2",
        List.of(),
        controls,
        ModuleCompletionStatus.SUCCEEDED,
        List.of(),
        payloads);
  }

  private static PayloadSet replaceManifest(PayloadSet source, CanonicalModulePayload manifest) {
    List<CanonicalModulePayload> values = new ArrayList<>(source.payloads());
    values.removeIf(payload -> MANIFEST_FILE.equals(payload.fileName()));
    values.add(manifest);
    values.sort(Comparator.comparing(CanonicalModulePayload::fileName));
    return new PayloadSet(List.copyOf(values));
  }

  private static CanonicalModulePayload payloadWithBytes(
      CanonicalModulePayload source, byte[] bytes) {
    return new CanonicalModulePayload(
        source.fileName(),
        source.artifactType(),
        source.schemaVersion(),
        source.artifactId(),
        source.mediaType(),
        ImmutableBytes.copyOf(bytes));
  }

  private static void assertRejected(
      CanonicalModuleArtifactStore modules, ModuleInstallRequest request, String code) {
    assertThatThrownBy(() -> modules.install(request))
        .isInstanceOfSatisfying(
            ArtifactStoreException.class,
            failure -> assertThat(failure.code()).isEqualTo(code));
  }

  private static ExpectedStandalone expectedStandalone(
      CanonicalArtifactPolicyRegistry policies, ObjectNode content) {
    CanonicalArtifactPolicy policy =
        policies.resolve(new ArtifactPolicyKey(MANIFEST_TYPE, MANIFEST_SCHEMA));
    ObjectNode unsigned = content.deepCopy();
    unsigned.put("artifactType", MANIFEST_TYPE);
    byte[] unsignedBytes = CODEC.encodeCanonical(unsigned).copyToByteArray();
    String artifactId =
        policy.artifactIdPrefix()
            + ":"
            + sha256(
                concat(
                    frame(STANDALONE_ID_DOMAIN),
                    frame(MANIFEST_SCHEMA),
                    frame(MANIFEST_TYPE),
                    frame(unsignedBytes)));
    ObjectNode complete = unsigned.deepCopy().put("artifactId", artifactId);
    return new ExpectedStandalone(
        ArtifactId.parse(artifactId), CODEC.encodeCanonical(complete));
  }

  private static ObjectNode withWireValues(ObjectNode source) {
    ObjectNode copy = source.deepCopy();
    copy.putObject("wireFixtures")
        .put("text", "Unicode🙂\n\t\\\"\u0001")
        .put("smallInteger", 7)
        .put("minInteger", Long.MIN_VALUE)
        .put("maxInteger", Long.MAX_VALUE);
    return copy;
  }

  private static int fieldOffset(ImmutableBytes bytes, String name) {
    byte[] raw = bytes.copyToByteArray();
    byte[] field = ("\"" + name + "\"").getBytes(StandardCharsets.UTF_8);
    for (int index = 0; index <= raw.length - field.length; index++) {
      boolean match = true;
      for (int offset = 0; offset < field.length; offset++) {
        if (raw[index + offset] != field[offset]) {
          match = false;
          break;
        }
      }
      if (match) return index;
    }
    throw new AssertionError("field not found: " + name);
  }

  private static byte[] artifactIdLast(CanonicalModulePayload source) {
    ObjectNode document =
        (ObjectNode) CODEC.parseCanonical(source.canonicalUtf8());
    List<String> names = new ArrayList<>();
    document.fieldNames().forEachRemaining(names::add);
    names.remove("artifactId");
    names.add("artifactId");
    StringBuilder result = new StringBuilder();
    result.append('{');
    for (int index = 0; index < names.size(); index++) {
      if (index > 0) result.append(',');
      String name = names.get(index);
      result.append(new String(CODEC.encodeCanonical(JsonNodeFactory.instance.textNode(name)).copyToByteArray(), StandardCharsets.UTF_8));
      result.append(':');
      result.append(new String(CODEC.encodeCanonical(document.get(name)).copyToByteArray(), StandardCharsets.UTF_8));
    }
    result.append('}');
    return result.toString().getBytes(StandardCharsets.UTF_8);
  }

  private static byte[] duplicateRootField(
      CanonicalModulePayload source, String name, String value) {
    byte[] raw = source.canonicalUtf8().copyToByteArray();
    byte[] suffix = (",\"" + name + "\":\"" + value + "\"}").getBytes(StandardCharsets.UTF_8);
    byte[] result = new byte[raw.length - 1 + suffix.length];
    System.arraycopy(raw, 0, result, 0, raw.length - 1);
    System.arraycopy(suffix, 0, result, raw.length - 1, suffix.length);
    return result;
  }

  private static byte[] prepend(CanonicalModulePayload source, String value) {
    byte[] prefix = value.getBytes(StandardCharsets.UTF_8);
    byte[] raw = source.canonicalUtf8().copyToByteArray();
    return concat(prefix, raw);
  }

  private static byte[] append(CanonicalModulePayload source, String value) {
    return concat(source.canonicalUtf8().copyToByteArray(), value.getBytes(StandardCharsets.UTF_8));
  }

  private static byte[] replaceOnce(ImmutableBytes source, String from, String to) {
    return replaceOnce(source.copyToByteArray(), from.getBytes(StandardCharsets.UTF_8), to.getBytes(StandardCharsets.UTF_8));
  }

  private static byte[] replaceOnce(byte[] source, byte[] from, byte[] to) {
    for (int index = 0; index <= source.length - from.length; index++) {
      boolean match = true;
      for (int offset = 0; offset < from.length; offset++) {
        if (source[index + offset] != from[offset]) {
          match = false;
          break;
        }
      }
      if (!match) continue;
      byte[] result = new byte[source.length - from.length + to.length];
      System.arraycopy(source, 0, result, 0, index);
      System.arraycopy(to, 0, result, index, to.length);
      System.arraycopy(source, index + from.length, result, index + to.length, source.length - index - from.length);
      return result;
    }
    throw new AssertionError("replacement source not found");
  }

  private static AnalysisRunId run(int digit) {
    return AnalysisRunId.parse(
        "analysis-run:" + String.format(java.util.Locale.ROOT, "%064x", digit));
  }

  private static byte[] frame(String value) {
    return frame(value.getBytes(StandardCharsets.UTF_8));
  }

  private static byte[] frame(byte[] value) {
    return ByteBuffer.allocate(Long.BYTES + value.length)
        .order(ByteOrder.BIG_ENDIAN)
        .putLong(value.length)
        .put(value)
        .array();
  }

  private static byte[] concat(byte[]... values) {
    int length = 0;
    for (byte[] value : values) length = Math.addExact(length, value.length);
    byte[] result = new byte[length];
    int offset = 0;
    for (byte[] value : values) {
      System.arraycopy(value, 0, result, offset, value.length);
      offset += value.length;
    }
    return result;
  }

  private static String sha256(byte[] value) {
    try {
      return java.util.HexFormat.of()
          .formatHex(MessageDigest.getInstance("SHA-256").digest(value));
    } catch (NoSuchAlgorithmException impossible) {
      throw new IllegalStateException("SHA-256 is unavailable", impossible);
    }
  }

  private static String sha256(ImmutableBytes value) {
    return sha256(value.copyToByteArray());
  }

  private static VerifiedCanonicalPayload verified(
      CanonicalModulePayload source, ImmutableBytes bytes) {
    ArtifactDescriptor descriptor =
        new ArtifactDescriptor(
            source.fileName(),
            source.artifactType(),
            source.schemaVersion(),
            source.artifactId(),
            source.mediaType(),
            bytes.size(),
            new Sha256Digest(sha256(bytes)));
    return new VerifiedCanonicalPayload(descriptor, bytes);
  }

  private static ObjectNode standaloneDocument(
      VerifiedCanonicalPayload payload,
      String fileName,
      String artifactType,
      String schemaVersion) {
    try {
      Method method =
          OntologyPublicationSupport.class.getDeclaredMethod(
              "standaloneDocument",
              VerifiedCanonicalPayload.class,
              String.class,
              String.class,
              String.class);
      method.setAccessible(true);
      return (ObjectNode) method.invoke(null, payload, fileName, artifactType, schemaVersion);
    } catch (InvocationTargetException failure) {
      Throwable cause = failure.getCause();
      if (cause instanceof RuntimeException runtime) throw runtime;
      if (cause instanceof Error error) throw error;
      throw new AssertionError("standaloneDocument invocation failed", cause);
    } catch (ReflectiveOperationException failure) {
      throw new AssertionError("standaloneDocument reflection setup failed", failure);
    }
  }

  private static void requireCompleteReaderDocument(
      ObjectNode document, ObjectNode expectedContent, String expectedArtifactId) {
    if (!MANIFEST_SCHEMA.equals(document.path("schemaVersion").asText())
        || !MANIFEST_TYPE.equals(document.path("artifactType").asText())
        || !expectedArtifactId.equals(document.path("artifactId").asText())
        || document.size() != expectedContent.size() + 2
        || document.path("tasks").size() != ENVELOPE_MEMORY_TASK_COUNT
        || !document.path("tasks").equals(expectedContent.path("tasks"))) {
      throw new AssertionError("reader returned an incomplete manifest document");
    }
    var fields = expectedContent.fields();
    while (fields.hasNext()) {
      var field = fields.next();
      if (!field.getValue().equals(document.get(field.getKey()))) {
        throw new AssertionError("reader changed manifest field: " + field.getKey());
      }
    }
    for (int index = 0; index < ENVELOPE_MEMORY_TASK_COUNT; index++) {
      String expectedTaskRef =
          "ontology-use-local-" + String.format(java.util.Locale.ROOT, "%064x", index);
      if (!expectedTaskRef.equals(document.path("tasks").get(index).path("taskRef").asText())) {
        throw new AssertionError("reader changed task " + index);
      }
    }
  }

  private static String javaExecutable() {
    return Path.of(System.getProperty("java.home"), "bin", "java").toString();
  }

  private static ObjectNode boundedEnvelopeManifestContent() {
    String sharedChineseText = "采购业务共享证据".repeat(ENVELOPE_MEMORY_TEXT_CHARS / 8);
    ObjectNode sharedRecipe = JsonNodeFactory.instance.objectNode();
    sharedRecipe.set(
        "sharedChineseText", JsonNodeFactory.instance.textNode(sharedChineseText));
    sharedRecipe.put("recipeKind", "LOCAL");

    ObjectNode content =
        JsonNodeFactory.instance
            .objectNode()
            .put("schemaVersion", OntologyPublicationSupport.USE_MANIFEST_SCHEMA)
            .put("sourceKey", "bounded-envelope-memory-regression")
            .put("materialFingerprint", "a".repeat(64))
            .put("oldManifestFingerprint", "b".repeat(64));
    ArrayNode tasks = content.putArray("tasks");
    for (int index = 0; index < ENVELOPE_MEMORY_TASK_COUNT; index++) {
      ObjectNode task =
          tasks
              .addObject()
              .put(
                  "taskRef",
                  "ontology-use-local-" + String.format(java.util.Locale.ROOT, "%064x", index))
              .put("kind", "LOCAL");
      task.putArray("entryIds").add("entry-" + index);
      task.putArray("useRefs").add("use-" + index);
      task.putArray("dependencyTaskRefs");
      task.set("recipe", sharedRecipe.deepCopy());
    }
    content.putArray("singleTaskExpansions");
    content.putArray("pairTaskExpansions");
    content.put("taskCount", ENVELOPE_MEMORY_TASK_COUNT);
    content.put("dependencyEdgeCount", 0);
    content.put("computationReuseCount", 0);
    content.put("gapCount", 0);
    content.put("integritySha256", "c".repeat(64));
    return content;
  }

  private static ExpectedStreamedStandalone expectedStreamedStandalone(
      CanonicalArtifactPolicyRegistry policies, ObjectNode content) {
    String artifactType = OntologyPublicationSupport.MANIFEST_TYPE;
    String schemaVersion = OntologyPublicationSupport.USE_MANIFEST_SCHEMA;
    String artifactIdPrefix =
        policies
            .resolve(new ArtifactPolicyKey(artifactType, schemaVersion))
            .artifactIdPrefix();
    long unsignedSize = canonicalEnvelopeSize(content, artifactType, null);

    MessageDigest idDigest = sha256Digest();
    updateFrame(idDigest, STANDALONE_ID_DOMAIN);
    updateFrame(idDigest, schemaVersion);
    updateFrame(idDigest, artifactType);
    updateFrameLength(idDigest, unsignedSize);
    CanonicalSink idSink = new CanonicalSink(idDigest);
    writeCanonicalEnvelope(idSink, content, artifactType, null);
    if (idSink.size() != unsignedSize) {
      throw new AssertionError("unsigned canonical size changed during streaming digest");
    }
    String artifactId = artifactIdPrefix + ":" + hex(idDigest.digest());

    CanonicalSink completeSink = new CanonicalSink(sha256Digest());
    writeCanonicalEnvelope(completeSink, content, artifactType, artifactId);
    return new ExpectedStreamedStandalone(
        artifactId, completeSink.size(), hex(completeSink.digest()));
  }

  private static long canonicalEnvelopeSize(
      ObjectNode content, String artifactType, String artifactId) {
    CanonicalSink sink = new CanonicalSink(null);
    writeCanonicalEnvelope(sink, content, artifactType, artifactId);
    return sink.size();
  }

  private static void writeCanonicalEnvelope(
      CanonicalSink sink, ObjectNode content, String artifactType, String artifactId) {
    List<CanonicalField> fields = new ArrayList<>();
    content.fields().forEachRemaining(entry -> fields.add(new CanonicalField(entry.getKey(), entry.getValue())));
    fields.add(new CanonicalField("artifactType", JsonNodeFactory.instance.textNode(artifactType)));
    if (artifactId != null) {
      fields.add(new CanonicalField("artifactId", JsonNodeFactory.instance.textNode(artifactId)));
    }
    writeCanonicalObject(sink, fields);
  }

  private static void writeCanonical(JsonNode value, CanonicalSink sink) {
    if (value.isObject()) {
      List<CanonicalField> fields = new ArrayList<>();
      value.fields().forEachRemaining(entry -> fields.add(new CanonicalField(entry.getKey(), entry.getValue())));
      writeCanonicalObject(sink, fields);
    } else if (value.isArray()) {
      sink.writeAscii("[");
      for (int index = 0; index < value.size(); index++) {
        if (index > 0) sink.writeAscii(",");
        writeCanonical(value.get(index), sink);
      }
      sink.writeAscii("]");
    } else if (value.isTextual()) {
      sink.writeJsonString(value.textValue());
    } else if (value.isIntegralNumber()) {
      sink.writeAscii(value.bigIntegerValue().toString());
    } else if (value.isBoolean()) {
      sink.writeAscii(Boolean.toString(value.booleanValue()));
    } else if (value.isNull()) {
      sink.writeAscii("null");
    } else {
      throw new AssertionError("unexpected canonical JSON value: " + value.getNodeType());
    }
  }

  private static void writeCanonicalObject(CanonicalSink sink, List<CanonicalField> fields) {
    fields.sort(
        (left, right) ->
            compareUnsignedBytes(
                left.name().getBytes(StandardCharsets.UTF_8),
                right.name().getBytes(StandardCharsets.UTF_8)));
    sink.writeAscii("{");
    for (int index = 0; index < fields.size(); index++) {
      if (index > 0) sink.writeAscii(",");
      CanonicalField field = fields.get(index);
      sink.writeJsonString(field.name());
      sink.writeAscii(":");
      writeCanonical(field.value(), sink);
    }
    sink.writeAscii("}");
  }

  private static int compareUnsignedBytes(byte[] first, byte[] second) {
    int commonLength = Math.min(first.length, second.length);
    for (int index = 0; index < commonLength; index++) {
      int comparison =
          Integer.compare(Byte.toUnsignedInt(first[index]), Byte.toUnsignedInt(second[index]));
      if (comparison != 0) return comparison;
    }
    return Integer.compare(first.length, second.length);
  }

  private static MessageDigest sha256Digest() {
    try {
      return MessageDigest.getInstance("SHA-256");
    } catch (NoSuchAlgorithmException impossible) {
      throw new IllegalStateException("SHA-256 is unavailable", impossible);
    }
  }

  private static void updateFrame(MessageDigest digest, String value) {
    byte[] bytes = value.getBytes(StandardCharsets.UTF_8);
    updateFrameLength(digest, bytes.length);
    digest.update(bytes);
  }

  private static void updateFrameLength(MessageDigest digest, long length) {
    digest.update(
        ByteBuffer.allocate(Long.BYTES)
            .order(ByteOrder.BIG_ENDIAN)
            .putLong(length)
            .array());
  }

  private static String hex(byte[] value) {
    return java.util.HexFormat.of().formatHex(value);
  }

  private static final class CanonicalSink {
    private final MessageDigest digest;
    private long size;

    private CanonicalSink(MessageDigest digest) {
      this.digest = digest;
    }

    private long size() {
      return size;
    }

    private void writeAscii(String value) {
      write(value.getBytes(StandardCharsets.US_ASCII));
    }

    private void writeJsonString(String value) {
      StringBuilder escaped = new StringBuilder(value.length() + 2);
      escaped.append('"');
      for (int index = 0; index < value.length(); index++) {
        char character = value.charAt(index);
        switch (character) {
          case '"' -> escaped.append("\\\"");
          case '\\' -> escaped.append("\\\\");
          case '\b' -> escaped.append("\\b");
          case '\t' -> escaped.append("\\t");
          case '\n' -> escaped.append("\\n");
          case '\f' -> escaped.append("\\f");
          case '\r' -> escaped.append("\\r");
          default -> {
            if (character <= 0x001f) {
              escaped.append("\\u00");
              escaped.append(Character.forDigit((character >>> 4) & 0x0f, 16));
              escaped.append(Character.forDigit(character & 0x0f, 16));
            } else {
              escaped.append(character);
            }
          }
        }
      }
      escaped.append('"');
      write(escaped.toString().getBytes(StandardCharsets.UTF_8));
    }

    private void write(byte[] bytes) {
      if (digest != null) digest.update(bytes);
      size += bytes.length;
    }

    private void writeByte(int value) {
      if (digest != null) digest.update((byte) value);
      size++;
    }

    private byte[] digest() {
      if (digest == null) throw new IllegalStateException("count-only sink has no digest");
      return digest.digest();
    }
  }

  private record CanonicalField(String name, JsonNode value) {}

  private record ExpectedStreamedStandalone(
      String artifactId, long completeSize, String completeSha256) {}

  /** Fresh-JVM entry point for the checkpoint-envelope bounded-memory regression. */
  public static final class ManifestEnvelopeMemoryChild {
    public static void main(String[] args) throws Exception {
      if (args.length != 0) throw new IllegalArgumentException("unexpected child arguments");
      Path root = Files.createTempDirectory("ontology-use-manifest-envelope-memory-");
      try (RunStoreHandle handle = RunStoreBootstrap.openForTest(root)) {
        CanonicalArtifactPolicyRegistry policies = OntologyP09StorageFixture.policies();
        CanonicalModuleArtifactStore modules =
            OntologyP09StorageFixture.moduleStore(handle, policies);
        ObjectNode content = boundedEnvelopeManifestContent();
        ExpectedStreamedStandalone expected = expectedStreamedStandalone(policies, content);
        CanonicalModulePayload payload =
            OntologyPublicationSupport.standalonePayload(
                modules,
                OntologyPublicationSupport.MANIFEST_FILE,
                OntologyPublicationSupport.MANIFEST_TYPE,
                OntologyPublicationSupport.USE_MANIFEST_SCHEMA,
                content);
        byte[] actualBytes = payload.canonicalUtf8().copyToByteArray();
        String actualSha256 = sha256(actualBytes);
        if (actualBytes.length != expected.completeSize()) {
          throw new AssertionError(
              "payload size changed: expected="
                  + expected.completeSize()
                  + " actual="
                  + actualBytes.length);
        }
        if (!actualSha256.equals(expected.completeSha256())) {
          throw new AssertionError("payload bytes changed");
        }
        if (!payload.artifactId().value().equals(expected.artifactId())) {
          throw new AssertionError("artifact ID changed");
        }
        System.out.println(
            "success=true payloadSize="
                + actualBytes.length
                + " payloadSha256="
                + actualSha256
                + " artifactId="
                + payload.artifactId().value());
      }
    }
  }

  /** Fresh-JVM entry point for the complete standalone use-manifest reader regression. */
  public static final class ManifestReaderMemoryChild {
    public static void main(String[] args) throws Exception {
      if (args.length != 0) throw new IllegalArgumentException("unexpected child arguments");
      Path root = Files.createTempDirectory("ontology-use-manifest-reader-memory-");
      try (RunStoreHandle handle = RunStoreBootstrap.openForTest(root)) {
        CanonicalArtifactPolicyRegistry policies = OntologyP09StorageFixture.policies();
        CanonicalModuleArtifactStore modules =
            OntologyP09StorageFixture.moduleStore(handle, policies);
        ObjectNode content = boundedEnvelopeManifestContent();
        CanonicalModulePayload payload =
            OntologyPublicationSupport.standalonePayload(
                modules,
                MANIFEST_FILE,
                MANIFEST_TYPE,
                MANIFEST_SCHEMA,
                content);
        ExpectedStreamedStandalone expected = expectedStreamedStandalone(policies, content);
        VerifiedCanonicalPayload verified = verified(payload, payload.canonicalUtf8());
        ObjectNode document =
            standaloneDocument(verified, MANIFEST_FILE, MANIFEST_TYPE, MANIFEST_SCHEMA);
        requireCompleteReaderDocument(document, content, expected.artifactId());

        String actualSha256 = sha256(payload.canonicalUtf8());
        if (payload.canonicalUtf8().size() != expected.completeSize()
            || !actualSha256.equals(expected.completeSha256())
            || !payload.artifactId().value().equals(expected.artifactId())) {
          throw new AssertionError("reader fixture bytes or identity changed");
        }
        System.out.println(
            "success=true taskCount="
                + document.path("tasks").size()
                + " metadataVerified=true payloadSize="
                + payload.canonicalUtf8().size()
                + " payloadSha256="
                + actualSha256
                + " artifactId="
                + payload.artifactId().value());
      }
    }
  }

  private record ExpectedStandalone(ArtifactId artifactId, ImmutableBytes bytes) {}

  private record PayloadSet(List<CanonicalModulePayload> payloads) {
    private CanonicalModulePayload manifest() {
      return payloads.stream()
          .filter(payload -> MANIFEST_FILE.equals(payload.fileName()))
          .findFirst()
          .orElseThrow();
    }
  }

  private record Scenario(
      Path root,
      CanonicalArtifactPolicyRegistry policies,
      ArtifactControls controls,
      UseTaskManifest manifest,
      ObjectNode manifestContent,
      List<CanonicalModulePayload> payloads,
      InstalledModulePublication installed) {}
}
