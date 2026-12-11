package org.sourceanalysis.app.analysis.knowledge;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import org.junit.jupiter.api.Test;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUseKind;
import org.sourceanalysis.app.analysis.interpretation.ontology.UseTaskManifest;
import org.sourceanalysis.app.artifact.ArtifactDescriptor;
import org.sourceanalysis.app.artifact.ArtifactPolicyKey;
import org.sourceanalysis.app.artifact.CanonicalArtifactPolicy;
import org.sourceanalysis.app.artifact.CanonicalEnvelopeKind;
import org.sourceanalysis.app.artifact.CanonicalJsonCodec;
import org.sourceanalysis.app.artifact.CanonicalMediaType;
import org.sourceanalysis.app.artifact.CanonicalModuleArtifactStore;
import org.sourceanalysis.app.artifact.CanonicalModulePayload;
import org.sourceanalysis.app.artifact.ImmutableBytes;
import org.sourceanalysis.app.artifact.ModuleInstallRequest;
import org.sourceanalysis.app.artifact.ModulePublicationReference;
import org.sourceanalysis.app.artifact.PublicContentExposure;
import org.sourceanalysis.app.artifact.ReopenedModulePublication;
import org.sourceanalysis.app.artifact.Sha256Digest;
import org.sourceanalysis.app.artifact.VerifiedCanonicalPayload;

/** Direct M1 ownership tests for the private typed use-manifest read boundary. */
class OntologyUseManifestThinOwnershipTest {
  private static final ObjectMapper JSON = new ObjectMapper();
  private static final CanonicalJsonCodec CODEC = new CanonicalJsonCodec();
  private static final String FILE_NAME = "ontology-task-manifest.json";
  private static final String ARTIFACT_TYPE = "FLOW_INTERPRETATION_ONTOLOGY_TASK_MANIFEST";
  private static final String SCHEMA_VERSION = "ontology-use-task-manifest-v1";
  private static final String ARTIFACT_ID_PREFIX = "flow-interpretation-ontology-task-manifest";
  private static final ArtifactPolicyKey POLICY_KEY =
      new ArtifactPolicyKey(ARTIFACT_TYPE, SCHEMA_VERSION);
  private static final CanonicalArtifactPolicy POLICY =
      new CanonicalArtifactPolicy(
          POLICY_KEY,
          ARTIFACT_ID_PREFIX,
          CanonicalMediaType.APPLICATION_JSON,
          CanonicalEnvelopeKind.STANDALONE_JSON,
          false,
          PublicContentExposure.PATH_FREE_COMPLETE_UTF8);
  private static final CanonicalModuleArtifactStore POLICY_STORE =
      new CanonicalModuleArtifactStore() {
        @Override
        public org.sourceanalysis.app.artifact.InstalledModulePublication install(
            ModuleInstallRequest request) {
          throw new UnsupportedOperationException("M1 test store does not install modules");
        }

        @Override
        public CanonicalArtifactPolicy resolveArtifactPolicy(ArtifactPolicyKey key) {
          return POLICY_KEY.equals(key) ? POLICY : null;
        }

        @Override
        public ReopenedModulePublication reopen(ModulePublicationReference reference) {
          throw new UnsupportedOperationException("M1 test store does not reopen modules");
        }
      };

  @Test
  void typedHelperRoundTripsTheSameCanonicalIdentityAsTheExistingStandalonePath() {
    VerifiedCanonicalPayload payload = published(validManifestContent());

    UseTaskManifest expected = reopenThroughExistingStandalonePath(payload);
    UseTaskManifest actual = invokeUseManifest(payload);

    assertThat(actual.toJson()).isEqualTo(expected.toJson());
    assertThat(actual.canonicalJson()).isEqualTo(expected.canonicalJson());
    assertThat(actual.fingerprint()).isEqualTo(expected.fingerprint());
    assertThat(actual.canonicalSha256()).isEqualTo(expected.canonicalSha256());
  }

  @Test
  void scopedPayloadFactoryKeepsTheOldBytesWithoutReturningTheParsedCarrier() {
    UseTaskManifest manifest = UseTaskManifest.reopen(validManifestContent());
    String schema = OntologyUsePublicationContract.semanticSchema("ontology-use-task-manifest-v2");
    var registry = OntologyUsePublicationContract.policies(CODEC);
    CanonicalModuleArtifactStore store = new CanonicalModuleArtifactStore() {
      @Override public org.sourceanalysis.app.artifact.InstalledModulePublication install(ModuleInstallRequest r) { throw new AssertionError(); }
      @Override public ReopenedModulePublication reopen(ModulePublicationReference r) { throw new AssertionError(); }
      @Override public CanonicalArtifactPolicy resolveArtifactPolicy(ArtifactPolicyKey key) { return registry.resolve(key); }
    };
    ObjectNode carrier = JSON.createObjectNode().put("schemaVersion", schema)
        .put("nativeManifestSha256", manifest.canonicalSha256());
    carrier.set("nativeManifestV1", manifest.toJson());
    var policy = registry.resolve(new ArtifactPolicyKey(ARTIFACT_TYPE, schema));
    ObjectNode oracle = OntologyPublicationSupport.standaloneEnvelope(policy, ARTIFACT_TYPE, schema, carrier);
    Method factory;
    try {
      factory = OntologyPublicationSupport.class.getDeclaredMethod("scopedUseManifestPayload",
          CanonicalModuleArtifactStore.class, UseTaskManifest.class, String.class);
      factory.setAccessible(true);
      CanonicalModulePayload actual = (CanonicalModulePayload) factory.invoke(null, store, manifest, schema);
      assertThat(actual.canonicalUtf8()).isEqualTo(CODEC.encodeCanonical(oracle));
      assertThat(actual.artifactId().value()).isEqualTo(oracle.path("artifactId").asText());
      assertThat(manifest.toJson()).isEqualTo(carrier.path("nativeManifestV1"));
    } catch (ReflectiveOperationException missingOrFailed) {
      throw new AssertionError("scoped payload must leave parsed carrier ownership in its factory", missingOrFailed);
    }
  }

  @Test
  void typedHelperRejectsWrongDescriptorFileTypeAndSchema() {
    CanonicalModulePayload published = publish(validManifestContent());
    ImmutableBytes bytes = published.canonicalUtf8();
    String sha256 = sha256(bytes);

    List<ArtifactDescriptor> wrongDescriptors =
        List.of(
            new ArtifactDescriptor(
                "wrong-manifest.json",
                published.artifactType(),
                published.schemaVersion(),
                published.artifactId(),
                published.mediaType(),
                bytes.size(),
                new Sha256Digest(sha256)),
            new ArtifactDescriptor(
                published.fileName(),
                "WRONG_ARTIFACT_TYPE",
                published.schemaVersion(),
                published.artifactId(),
                published.mediaType(),
                bytes.size(),
                new Sha256Digest(sha256)),
            new ArtifactDescriptor(
                published.fileName(),
                published.artifactType(),
                "wrong-schema-v1",
                published.artifactId(),
                published.mediaType(),
                bytes.size(),
                new Sha256Digest(sha256)));

    for (ArtifactDescriptor descriptor : wrongDescriptors) {
      assertThatThrownBy(
              () -> invokeUseManifest(new VerifiedCanonicalPayload(descriptor, bytes)))
          .isInstanceOf(IllegalArgumentException.class);
    }
  }

  @Test
  void typedHelperRejectsWrongEnvelopeArtifactTypeSchemaAndId() {
    CanonicalModulePayload published = publish(validManifestContent());
    ObjectNode validEnvelope =
        (ObjectNode) CODEC.parseCanonical(published.canonicalUtf8());

    ObjectNode wrongType = validEnvelope.deepCopy();
    wrongType.put("artifactType", "WRONG_ENVELOPE_ARTIFACT_TYPE");
    assertEnvelopeRejected(published, CODEC.encodeCanonical(wrongType));

    ObjectNode wrongSchema = validEnvelope.deepCopy();
    wrongSchema.put("schemaVersion", "wrong-envelope-schema-v1");
    assertEnvelopeRejected(published, CODEC.encodeCanonical(wrongSchema));

    ObjectNode wrongId = validEnvelope.deepCopy();
    wrongId.put("artifactId", ARTIFACT_ID_PREFIX + ":" + "0".repeat(64));
    assertEnvelopeRejected(published, CODEC.encodeCanonical(wrongId));
  }

  @Test
  void typedHelperRunsTheRealManifestGraphValidationForDanglingDependenciesAndCycles() {
    ObjectNode dangling = validManifestContent();
    ObjectNode dependent = task(dangling, taskRef("entry-b", "use-b"));
    ((ArrayNode) dependent.get("dependencyTaskRefs")).add("unknown-use-task");
    dangling.put("dependencyEdgeCount", 2);
    reseal(dangling);
    assertThatThrownBy(() -> invokeUseManifest(published(dangling)))
        .isInstanceOf(IllegalArgumentException.class);

    ObjectNode cycle = validManifestContent();
    String firstRef = taskRef("entry-a", "use-a");
    String secondRef = taskRef("entry-b", "use-b");
    task(cycle, firstRef).withArray("dependencyTaskRefs").add(secondRef);
    cycle.put("dependencyEdgeCount", 2);
    reseal(cycle);
    assertThatThrownBy(() -> invokeUseManifest(published(cycle)))
        .isInstanceOf(IllegalArgumentException.class);
  }

  @Test
  void canonicalTransportRejectsMalformedManifestBytesThroughBothReadPaths() {
    CanonicalModulePayload published = publish(validManifestContent());
    byte[] canonical = published.canonicalUtf8().copyToByteArray();
    byte[][] malformedTransports =
        new byte[][] {
          insertBytes(canonical, 1, " ".getBytes(StandardCharsets.UTF_8)),
          insertBytes(
              canonical,
              1,
              ("\"artifactType\":\"" + ARTIFACT_TYPE + "\",")
                  .getBytes(StandardCharsets.UTF_8)),
          malformedUtf8(canonical),
          appendByte(canonical, (byte) '0')
        };

    for (byte[] malformedTransport : malformedTransports) {
      VerifiedCanonicalPayload payload = transportPayload(published, malformedTransport);

      assertThatThrownBy(
              () ->
                  OntologyPublicationSupport.standaloneDocument(
                      payload, FILE_NAME, ARTIFACT_TYPE, SCHEMA_VERSION))
          .isInstanceOf(IllegalArgumentException.class);
      assertThatThrownBy(() -> invokeUseManifest(payload))
          .isInstanceOf(IllegalArgumentException.class);
    }
  }

  @Test
  void helperAndPublicManifestViewsRemainIsolatedFromCallerMutations() {
    ObjectNode callerContent = validManifestContent();
    VerifiedCanonicalPayload payload = published(callerContent);
    UseTaskManifest actual = invokeUseManifest(payload);
    ImmutableBytes expectedBytes = actual.canonicalJson();
    String expectedFingerprint = actual.fingerprint();
    String expectedCanonicalSha = actual.canonicalSha256();

    callerContent.put("sourceKey", "caller-mutated-source");
    ((ObjectNode) callerContent.withArray("tasks").get(0).path("recipe"))
        .put("callerMutation", true);

    ObjectNode exposed = actual.toJson();
    exposed.put("sourceKey", "mutated-view-source");
    ((ObjectNode) exposed.withArray("tasks").get(0).path("recipe")).put("mutated", true);
    actual.tasks().get(0).recipe().put("mutatedRecipe", true);

    ObjectNode callerInput =
        OntologyPublicationSupport.standaloneDocument(
            payload, FILE_NAME, ARTIFACT_TYPE, SCHEMA_VERSION);
    callerInput.remove("artifactType");
    callerInput.remove("artifactId");
    UseTaskManifest reopenedFromCallerInput = UseTaskManifest.reopen(callerInput);
    callerInput.put("sourceKey", "mutated-after-reopen");
    ((ObjectNode) callerInput.withArray("tasks").get(0).path("recipe"))
        .put("mutated", true);

    assertThat(actual.canonicalJson()).isEqualTo(expectedBytes);
    assertThat(actual.fingerprint()).isEqualTo(expectedFingerprint);
    assertThat(actual.canonicalSha256()).isEqualTo(expectedCanonicalSha);
    assertThat(reopenedFromCallerInput.canonicalJson()).isEqualTo(expectedBytes);
    assertThat(reopenedFromCallerInput.fingerprint()).isEqualTo(expectedFingerprint);
    assertThat(reopenedFromCallerInput.canonicalSha256()).isEqualTo(expectedCanonicalSha);
  }

  private static void assertEnvelopeRejected(
      CanonicalModulePayload published, ImmutableBytes bytes) {
    ArtifactDescriptor descriptor =
        new ArtifactDescriptor(
            published.fileName(),
            published.artifactType(),
            published.schemaVersion(),
            published.artifactId(),
            published.mediaType(),
            bytes.size(),
            new Sha256Digest(sha256(bytes)));
    assertThatThrownBy(
            () -> invokeUseManifest(new VerifiedCanonicalPayload(descriptor, bytes)))
        .isInstanceOf(IllegalArgumentException.class);
  }

  private static VerifiedCanonicalPayload transportPayload(
      CanonicalModulePayload published, byte[] transportBytes) {
    return new VerifiedCanonicalPayload(
        new ArtifactDescriptor(
            published.fileName(),
            published.artifactType(),
            published.schemaVersion(),
            published.artifactId(),
            published.mediaType(),
            transportBytes.length,
            new Sha256Digest(sha256(transportBytes))),
        ImmutableBytes.copyOf(transportBytes));
  }

  private static byte[] insertBytes(byte[] original, int offset, byte[] inserted) {
    byte[] result = new byte[original.length + inserted.length];
    System.arraycopy(original, 0, result, 0, offset);
    System.arraycopy(inserted, 0, result, offset, inserted.length);
    System.arraycopy(original, offset, result, offset + inserted.length, original.length - offset);
    return result;
  }

  private static byte[] malformedUtf8(byte[] canonical) {
    byte[] result = canonical.clone();
    byte[] sourceKey = "m1-neutral-source".getBytes(StandardCharsets.UTF_8);
    int offset = indexOf(canonical, sourceKey);
    if (offset < 0) throw new AssertionError("missing synthetic source key");
    result[offset] = (byte) 0xc3;
    return result;
  }

  private static byte[] appendByte(byte[] original, byte value) {
    byte[] result = java.util.Arrays.copyOf(original, original.length + 1);
    result[original.length] = value;
    return result;
  }

  private static int indexOf(byte[] value, byte[] searched) {
    for (int offset = 0; offset <= value.length - searched.length; offset++) {
      boolean match = true;
      for (int index = 0; index < searched.length; index++) {
        if (value[offset + index] != searched[index]) {
          match = false;
          break;
        }
      }
      if (match) return offset;
    }
    return -1;
  }

  private static UseTaskManifest reopenThroughExistingStandalonePath(
      VerifiedCanonicalPayload payload) {
    ObjectNode document =
        OntologyPublicationSupport.standaloneDocument(
            payload, FILE_NAME, ARTIFACT_TYPE, SCHEMA_VERSION);
    document.remove("artifactType");
    document.remove("artifactId");
    return UseTaskManifest.reopen(document);
  }

  private static VerifiedCanonicalPayload published(ObjectNode content) {
    return verified(publish(content));
  }

  private static CanonicalModulePayload publish(ObjectNode content) {
    return OntologyPublicationSupport.standalonePayload(
        POLICY_STORE, FILE_NAME, ARTIFACT_TYPE, SCHEMA_VERSION, content);
  }

  private static VerifiedCanonicalPayload verified(CanonicalModulePayload payload) {
    return new VerifiedCanonicalPayload(
        new ArtifactDescriptor(
            payload.fileName(),
            payload.artifactType(),
            payload.schemaVersion(),
            payload.artifactId(),
            payload.mediaType(),
            payload.canonicalUtf8().size(),
            new Sha256Digest(sha256(payload.canonicalUtf8()))),
        payload.canonicalUtf8());
  }

  private static UseTaskManifest invokeUseManifest(VerifiedCanonicalPayload payload) {
    try {
      Method method =
          OntologyPublicationSupport.class.getDeclaredMethod(
              "useManifest", VerifiedCanonicalPayload.class);
      method.setAccessible(true);
      Object value = method.invoke(null, payload);
      assertThat(value).isInstanceOf(UseTaskManifest.class);
      return (UseTaskManifest) value;
    } catch (NoSuchMethodException missingApi) {
      throw new AssertionError(
          "M1 RED: expected package-private OntologyPublicationSupport.useManifest(VerifiedCanonicalPayload)",
          missingApi);
    } catch (InvocationTargetException failure) {
      Throwable cause = failure.getCause();
      if (cause instanceof RuntimeException runtime) throw runtime;
      if (cause instanceof Error error) throw error;
      throw new AssertionError("typed use-manifest helper invocation failed", cause);
    } catch (ReflectiveOperationException failure) {
      throw new AssertionError("typed use-manifest helper reflection failed", failure);
    }
  }

  private static ObjectNode validManifestContent() {
    String firstRef = taskRef("entry-a", "use-a");
    String secondRef = taskRef("entry-b", "use-b");
    ObjectNode first = task(firstRef, "entry-a", "use-a", List.of());
    ObjectNode second = task(secondRef, "entry-b", "use-b", List.of(firstRef));

    ObjectNode root =
        JSON.createObjectNode()
            .put("schemaVersion", SCHEMA_VERSION)
            .put("sourceKey", "m1-neutral-source")
            .put("materialFingerprint", "a".repeat(64))
            .put("oldManifestFingerprint", "b".repeat(64));
    ArrayNode tasks = root.putArray("tasks");
    if (firstRef.compareTo(secondRef) < 0) {
      tasks.add(first);
      tasks.add(second);
    } else {
      tasks.add(second);
      tasks.add(first);
    }
    root.putArray("singleTaskExpansions");
    root.putArray("pairTaskExpansions");
    root.put("taskCount", 2);
    root.put("dependencyEdgeCount", 1);
    root.put("computationReuseCount", 0);
    root.put("gapCount", 0);
    reseal(root);
    return root;
  }

  private static ObjectNode task(
      String taskRef, String entryId, String useRef, List<String> dependencies) {
    ObjectNode recipe = JSON.createObjectNode().put("kindVariant", "LOCAL").put("value", useRef);
    return task(taskRef, entryId, useRef, dependencies, recipe);
  }

  private static ObjectNode task(
      String taskRef,
      String entryId,
      String useRef,
      List<String> dependencies,
      ObjectNode recipe) {
    ObjectNode value =
        JSON.createObjectNode()
            .put("taskRef", taskRef)
            .put("kind", OntologyUseKind.LOCAL.name());
    value.putArray("entryIds").add(entryId);
    value.putArray("useRefs").add(useRef);
    ArrayNode dependencyValues = value.putArray("dependencyTaskRefs");
    dependencies.forEach(dependencyValues::add);
    value.set("recipe", recipe.deepCopy());
    return value;
  }

  private static ObjectNode task(ObjectNode manifest, String taskRef) {
    for (var value : manifest.withArray("tasks")) {
      if (taskRef.equals(value.path("taskRef").asText())) return (ObjectNode) value;
    }
    throw new AssertionError("missing fixture task: " + taskRef);
  }

  private static String taskRef(String entryId, String useRef) {
    String sourceKey = "m1-neutral-source";
    ObjectNode recipe = JSON.createObjectNode().put("kindVariant", "LOCAL").put("value", useRef);
    MessageDigest digest = sha256Digest();
    updateFramed(digest, sourceKey);
    updateFramed(digest, OntologyUseKind.LOCAL.name());
    updateFramed(digest, entryId);
    updateFramed(digest, "useRefs");
    updateFramed(digest, useRef);
    byte[] recipeBytes = CODEC.encodeCanonical(recipe).copyToByteArray();
    digest.update(ByteBuffer.allocate(Integer.BYTES).putInt(recipeBytes.length).array());
    digest.update(recipeBytes);
    return
        "ontology-use-"
            + OntologyUseKind.LOCAL.name().toLowerCase(Locale.ROOT)
            + "-"
            + java.util.HexFormat.of().formatHex(digest.digest());
  }

  private static void reseal(ObjectNode manifest) {
    manifest.remove("integritySha256");
    manifest.put("integritySha256", sha256(CODEC.encodeCanonical(manifest)));
  }

  private static String sha256(ImmutableBytes bytes) {
    return sha256(bytes.copyToByteArray());
  }

  private static String sha256(byte[] bytes) {
    return java.util.HexFormat.of().formatHex(sha256Digest().digest(bytes));
  }

  private static MessageDigest sha256Digest() {
    try {
      return MessageDigest.getInstance("SHA-256");
    } catch (NoSuchAlgorithmException unavailable) {
      throw new AssertionError(unavailable);
    }
  }

  private static void updateFramed(MessageDigest digest, String value) {
    byte[] bytes = Objects.requireNonNull(value, "value").getBytes(StandardCharsets.UTF_8);
    digest.update(ByteBuffer.allocate(Integer.BYTES).putInt(bytes.length).array());
    digest.update(bytes);
  }
}
