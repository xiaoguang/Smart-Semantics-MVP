package org.sourceanalysis.app.artifact;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Keeps top-level artifact-ID validation from copying large immutable JSON subtrees. */
class AtomicCanonicalPublicationEngineIdCopyTest {
  private static final ObjectMapper JSON = new ObjectMapper();
  private static final CanonicalJsonCodec CODEC = new CanonicalJsonCodec();
  private static final String SCHEMA = "thin-copy-test-v1";
  private static final String TYPE = "THIN_COPY_TEST";
  private static final String PREFIX = "thin-copy-test";

  @Test
  void standaloneArtifactIdCheckDoesNotDeepCopyNestedPayloadAndStillRejectsMutation()
      throws Exception {
    AtomicCanonicalPublicationEngine engine = engine();
    CanonicalArtifactPolicy policy = policy(CanonicalEnvelopeKind.STANDALONE_JSON);
    CountingObjectNode nested = nestedPayload();
    ObjectNode document = JSON.createObjectNode();
    document.put("schemaVersion", SCHEMA);
    document.put("artifactType", TYPE);
    document.set("payload", nested);
    document.put("artifactId", artifactId(document, "canonical-standalone-json-artifact-id-v1"));
    CanonicalModulePayload payload = payload(document);
    String originalArtifactId = document.path("artifactId").asText();
    String originalNestedArtifactId = nested.path("artifactId").asText();
    nested.resetDeepCopyCount();

    validateStandalone(engine, payload, document, policy);

    assertThat(nested.deepCopyCount()).as("nested subtree copies during valid ID check").isZero();
    assertThat(document.path("artifactId").asText()).isEqualTo(originalArtifactId);
    assertThat(nested.path("artifactId").asText()).isEqualTo(originalNestedArtifactId);

    nested.put("value", "tampered");
    assertThatThrownBy(() -> validateStandalone(engine, payload, document, policy))
        .isInstanceOf(ArtifactStoreException.class);
    assertThat(document.path("artifactId").asText()).isEqualTo(originalArtifactId);
    assertThat(nested.path("artifactId").asText()).isEqualTo(originalNestedArtifactId);
  }

  @Test
  void moduleArtifactIdCheckDoesNotDeepCopyNestedPayloadAndStillRejectsMutation()
      throws Exception {
    AtomicCanonicalPublicationEngine engine = engine();
    CanonicalArtifactPolicy policy = policy(CanonicalEnvelopeKind.MODULE_ARTIFACT_JSON);
    ModuleInstallRequest request = moduleRequest();
    CountingObjectNode nested = nestedPayload();
    ObjectNode envelope = moduleEnvelope(request, nested);
    String originalArtifactId = envelope.path("artifactId").asText();
    String originalNestedArtifactId = nested.path("artifactId").asText();
    CanonicalModulePayload payload = payload(envelope);
    nested.resetDeepCopyCount();

    validateModuleEnvelope(engine, request, payload, envelope, policy);

    assertThat(nested.deepCopyCount()).as("nested subtree copies during valid ID check").isZero();
    assertThat(envelope.path("artifactId").asText()).isEqualTo(originalArtifactId);
    assertThat(nested.path("artifactId").asText()).isEqualTo(originalNestedArtifactId);

    nested.put("value", "tampered");
    assertThatThrownBy(() -> validateModuleEnvelope(engine, request, payload, envelope, policy))
        .isInstanceOf(ArtifactStoreException.class);
    assertThat(envelope.path("artifactId").asText()).isEqualTo(originalArtifactId);
    assertThat(nested.path("artifactId").asText()).isEqualTo(originalNestedArtifactId);
  }

  private static AtomicCanonicalPublicationEngine engine() {
    return new AtomicCanonicalPublicationEngine(null, CODEC, null, null);
  }

  private static CanonicalArtifactPolicy policy(CanonicalEnvelopeKind envelopeKind) {
    return new CanonicalArtifactPolicy(
        new ArtifactPolicyKey(TYPE, SCHEMA),
        PREFIX,
        CanonicalMediaType.APPLICATION_JSON,
        envelopeKind,
        false,
        PublicContentExposure.METADATA_ONLY);
  }

  private static CountingObjectNode nestedPayload() {
    CountingObjectNode nested = new CountingObjectNode();
    nested.put("artifactId", "nested-identity-remains-unchanged");
    nested.put("value", "signed-value");
    return nested;
  }

  private static CanonicalModulePayload payload(ObjectNode document) {
    return new CanonicalModulePayload(
        "copy-test.json",
        TYPE,
        SCHEMA,
        ArtifactId.parse(document.path("artifactId").asText()),
        CanonicalMediaType.APPLICATION_JSON,
        CODEC.encodeCanonical(document));
  }

  private static ObjectNode moduleEnvelope(
      ModuleInstallRequest request, CountingObjectNode nested) throws Exception {
    ObjectNode envelope = JSON.createObjectNode();
    envelope.put("schemaVersion", SCHEMA);
    envelope.put("artifactType", TYPE);
    envelope.set("producer", producer(request));
    envelope.putArray("upstreamArtifacts");
    envelope.set("controls", controls(request.controls()));
    envelope.set("completion", completion(request));
    ObjectNode content = JSON.createObjectNode();
    content.set("identityPayload", nested);
    envelope.set("payload", content);
    envelope.put("artifactId", artifactId(envelope, "canonical-module-artifact-id-v1"));
    return envelope;
  }

  private static ModuleInstallRequest moduleRequest() {
    ArtifactPolicyRegistryReference registryRef =
        new ArtifactPolicyRegistryReference(
            ArtifactId.parse("artifact-policy-registry:" + "a".repeat(64)),
            Sha256Digest.parse("b".repeat(64)));
    ArtifactControls controls =
        new ArtifactControls(
            Sha256Digest.parse("c".repeat(64)),
            Sha256Digest.parse("d".repeat(64)),
            Sha256Digest.parse("e".repeat(64)),
            null,
            registryRef);
    AnalysisStepModuleAddress address =
        new AnalysisStepModuleAddress(
            AnalysisRunId.parse("analysis-run:" + "f".repeat(64)),
            AnalysisStepKey.BUSINESS_FLOWS,
            1,
            "flow-compiler");
    return new ModuleInstallRequest(
        address, "v1", List.of(), controls, ModuleCompletionStatus.SUCCEEDED, List.of(), List.of());
  }

  private static ObjectNode producer(ModuleInstallRequest request) {
    ObjectNode address = JSON.createObjectNode();
    address.put("kind", "ANALYSIS_STEP");
    address.put("runId", request.address().runId().value());
    address.put("analysisStepKey", ((AnalysisStepModuleAddress) request.address()).analysisStepKey().wireValue());
    address.put("moduleNumber", request.address().moduleNumber());
    address.put("moduleKey", request.address().moduleKey());
    ObjectNode producer = JSON.createObjectNode();
    producer.set("address", address);
    producer.put("moduleVersion", request.moduleVersion());
    return producer;
  }

  private static ObjectNode controls(ArtifactControls controls) {
    ObjectNode registry = JSON.createObjectNode();
    registry.put("artifactId", controls.artifactPolicyRegistryRef().artifactId().value());
    registry.put("sha256", controls.artifactPolicyRegistryRef().sha256().value());
    ObjectNode node = JSON.createObjectNode();
    node.put("toolchainSha256", controls.toolchainSha256().value());
    node.put("profileSha256", controls.profileSha256().value());
    node.put("schemaBundleSha256", controls.schemaBundleSha256().value());
    node.putNull("promptBundleSha256");
    node.set("artifactPolicyRegistryRef", registry);
    return node;
  }

  private static ObjectNode completion(ModuleInstallRequest request) {
    ObjectNode node = JSON.createObjectNode();
    node.put("status", request.status().name());
    node.putArray("gapRefs");
    node.putNull("failureRef");
    return node;
  }

  private static String artifactId(ObjectNode document, String domain) throws Exception {
    ObjectNode withoutId = document.deepCopy();
    withoutId.remove("artifactId");
    byte[] digestInput =
        concatenate(
            frame(domain),
            frame(SCHEMA),
            frame(TYPE),
            frame(CODEC.encodeCanonical(withoutId).copyToByteArray()));
    return PREFIX + ":" + HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(digestInput));
  }

  private static byte[] frame(String value) {
    return frame(value.getBytes(StandardCharsets.UTF_8));
  }

  private static byte[] frame(byte[] value) {
    return concatenate(ByteBuffer.allocate(Long.BYTES).order(ByteOrder.BIG_ENDIAN).putLong(value.length).array(), value);
  }

  private static byte[] concatenate(byte[]... arrays) {
    int length = 0;
    for (byte[] array : arrays) length = Math.addExact(length, array.length);
    byte[] joined = new byte[length];
    int offset = 0;
    for (byte[] array : arrays) {
      System.arraycopy(array, 0, joined, offset, array.length);
      offset += array.length;
    }
    return joined;
  }

  private static void validateStandalone(
      AtomicCanonicalPublicationEngine engine,
      CanonicalModulePayload payload,
      ObjectNode document,
      CanonicalArtifactPolicy policy)
      throws Exception {
    Method validate =
        AtomicCanonicalPublicationEngine.class.getDeclaredMethod(
            "validateStandaloneJsonArtifact",
            CanonicalModulePayload.class,
            JsonNode.class,
            CanonicalArtifactPolicy.class);
    validate.setAccessible(true);
    invoke(validate, engine, payload, document, policy);
  }

  private static void validateModuleEnvelope(
      AtomicCanonicalPublicationEngine engine,
      ModuleInstallRequest request,
      CanonicalModulePayload payload,
      ObjectNode envelope,
      CanonicalArtifactPolicy policy)
      throws Exception {
    Method validate =
        AtomicCanonicalPublicationEngine.class.getDeclaredMethod(
            "validateModuleArtifactEnvelope",
            ModuleInstallRequest.class,
            CanonicalModulePayload.class,
            JsonNode.class,
            CanonicalArtifactPolicy.class);
    validate.setAccessible(true);
    invoke(validate, engine, request, payload, envelope, policy);
  }

  private static void invoke(Method method, Object receiver, Object... arguments) throws Exception {
    try {
      method.invoke(receiver, arguments);
    } catch (InvocationTargetException failure) {
      Throwable cause = failure.getCause();
      if (cause instanceof RuntimeException runtime) throw runtime;
      if (cause instanceof Error error) throw error;
      throw new AssertionError("artifact ID validation failed", cause);
    }
  }

  private static final class CountingObjectNode extends ObjectNode {
    private int deepCopyCount;

    private CountingObjectNode() {
      super(JsonNodeFactory.instance);
    }

    @Override
    public ObjectNode deepCopy() {
      deepCopyCount++;
      return (ObjectNode) super.deepCopy();
    }

    private int deepCopyCount() {
      return deepCopyCount;
    }

    private void resetDeepCopyCount() {
      deepCopyCount = 0;
    }
  }
}
