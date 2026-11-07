package org.sourceanalysis.app.analysis.interpretation.ontology;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.Base64;
import java.util.List;
import java.util.function.Consumer;
import org.junit.jupiter.api.Test;
import org.sourceanalysis.app.artifact.CanonicalJsonCodec;
import org.sourceanalysis.app.artifact.ImmutableBytes;

/** Structural recovery of the actual saved R3 request, without granting source authority. */
class OntologyPreparedReferenceSnapshotTest {
  private static final JsonNodeFactory JSON = JsonNodeFactory.instance;
  private static final CanonicalJsonCodec CANONICAL = new CanonicalJsonCodec();
  private static final String REFERENCE_V3 = "urn:sourceanalysis:ontology-reference-response-v3";

  @Test
  void reopensPersistedPreparedSnapshotWithoutChangingItsRequestOrPrivateReceipts() {
    OntologyScopedRelationRequestTest.ReferenceCase reference =
        OntologyScopedRelationRequestTest.fixedPageGeneralLinkCase();
    PreparedOntologyUseRequest prepared = prepareR3(reference);
    assertThat(prepared.schema().path("$id").asText()).isEqualTo(REFERENCE_V3);

    ObjectNode snapshot = OntologyUseJobOutcome.preparedSnapshot(prepared);
    ImmutableBytes persisted = CANONICAL.encodeCanonical(snapshot);
    ObjectNode reopenedSnapshot = (ObjectNode) CANONICAL.parseCanonical(persisted);
    ImmutableBytes originalSnapshotBytes = CANONICAL.encodeCanonical(reopenedSnapshot);

    PreparedOntologyUseRequest reopened = reopen(reference.manifest(), reopenedSnapshot);

    assertThat(CANONICAL.encodeCanonical(reopenedSnapshot)).isEqualTo(originalSnapshotBytes);
    assertThat(reopened.packet().task().taskRef()).isEqualTo(prepared.packet().task().taskRef());
    assertThat(reopened.packet().task().kind()).isEqualTo(OntologyUseKind.REFERENCE);
    assertThat(CANONICAL.encodeCanonical(taskJson(reopened.packet().task())))
        .isEqualTo(CANONICAL.encodeCanonical(taskJson(prepared.packet().task())));
    assertThat(reopened.request().taskId()).isEqualTo(prepared.request().taskId());
    assertThat(reopened.request().taskKind()).isEqualTo(prepared.request().taskKind());
    assertThat(reopened.request().systemInstructions()).isEqualTo(prepared.request().systemInstructions());
    assertThat(reopened.request().untrustedInputJson()).isEqualTo(prepared.request().untrustedInputJson());
    assertThat(reopened.request().outputJsonSchema()).isEqualTo(prepared.request().outputJsonSchema());
    assertThat(reopened.request().maxOutputBytes()).isEqualTo(prepared.request().maxOutputBytes());
    assertThat(reopened.fingerprint()).isEqualTo(prepared.fingerprint());
    assertThat(reopened.schema().path("$id").asText()).isEqualTo(REFERENCE_V3);
    assertThat(CANONICAL.encodeCanonical(reopened.packet().sourceMap()))
        .isEqualTo(CANONICAL.encodeCanonical(prepared.packet().sourceMap()));
    assertThat(CANONICAL.encodeCanonical(reopened.packet().organizationReceipt()))
        .isEqualTo(CANONICAL.encodeCanonical(prepared.packet().organizationReceipt()));
    assertThat(CANONICAL.encodeCanonical(reopened.measurements()))
        .isEqualTo(CANONICAL.encodeCanonical(prepared.measurements()));
    assertThat(CANONICAL.encodeCanonical(reopened.executionIdentity()))
        .isEqualTo(CANONICAL.encodeCanonical(prepared.executionIdentity()));
  }

  @Test
  void rejectsMalformedOrMismatchedSavedR3RequestStructure() {
    OntologyScopedRelationRequestTest.ReferenceCase reference =
        OntologyScopedRelationRequestTest.fixedPageGeneralLinkCase();
    PreparedOntologyUseRequest prepared = prepareR3(reference);
    ObjectNode original = OntologyUseJobOutcome.preparedSnapshot(prepared);
    assertThat(reopen(reference.manifest(), original).packet().task().taskRef())
        .isEqualTo(reference.task().taskRef());

    assertRejected(reference, original, value -> value.put("unexpected", true));
    assertRejected(reference, original, value -> value.put("taskRef", "unknown-task"));
    assertRejected(reference, original, value -> value.put("kind", OntologyUseKind.LOCAL.name()));
    assertRejected(reference, original, value -> value.putObject("sourceMap").put("fixture", "missing-receipt"));
    assertRejected(reference, original, value -> {
      value.putObject("request").put("untrustedInputBase64", "%%%not-base64%%%");
    });
    assertRejected(reference, original, value -> {
      ObjectNode input = decode(value, "untrustedInputBase64");
      input.with("task").put("taskRef", "unknown-task");
      encode(value, "untrustedInputBase64", input);
    });
    assertRejected(reference, original, value -> {
      ObjectNode schema = decode(value, "outputSchemaBase64");
      schema.put("$id", "urn:sourceanalysis:ontology-reference-response-v2");
      encode(value, "outputSchemaBase64", schema);
    });
    assertRejected(reference, original, value -> {
      ObjectNode schema = decode(value, "outputSchemaBase64");
      ((ObjectNode) schema.path("properties").path("taskRef")).put("const", "unknown-task");
      encode(value, "outputSchemaBase64", schema);
    });
  }

  private static void assertRejected(
      OntologyScopedRelationRequestTest.ReferenceCase reference,
      ObjectNode original,
      Consumer<ObjectNode> mutation) {
    ObjectNode changed = original.deepCopy();
    mutation.accept(changed);
    assertThatExceptionOfType(IllegalArgumentException.class)
        .as("malformed prepared snapshot should be rejected")
        .isThrownBy(() -> reopen(reference.manifest(), changed));
  }

  private static PreparedOntologyUseRequest reopen(UseTaskManifest manifest, ObjectNode snapshot) {
    Method method;
    try {
      method = OntologyRequestFactory.class.getMethod(
          "reopenCapturedReferenceRequest", UseTaskManifest.class, ObjectNode.class);
    } catch (NoSuchMethodException missing) {
      throw new AssertionError(
          "missingAPI: OntologyRequestFactory.reopenCapturedReferenceRequest(UseTaskManifest, ObjectNode)",
          missing);
    }
    try {
      return (PreparedOntologyUseRequest)
          method.invoke(new OntologyRequestFactory(), manifest, snapshot);
    } catch (InvocationTargetException failure) {
      Throwable cause = failure.getCause();
      if (cause instanceof RuntimeException runtime) throw runtime;
      throw new AssertionError("snapshot reopen failed", cause);
    } catch (ReflectiveOperationException failure) {
      throw new AssertionError("snapshot reopen API could not be invoked", failure);
    }
  }

  private static ObjectNode decode(ObjectNode snapshot, String field) {
    byte[] bytes = Base64.getDecoder().decode(snapshot.path("request").path(field).asText());
    JsonNode parsed = CANONICAL.parseCanonical(ImmutableBytes.copyOf(bytes));
    return (ObjectNode) parsed;
  }

  private static PreparedOntologyUseRequest prepareR3(
      OntologyScopedRelationRequestTest.ReferenceCase reference) {
    return new OntologyRequestFactory()
        .prepareScopedRelationUse(
            reference.manifest(),
            reference.task().taskRef(),
            reference.fixture().corpus(),
            reference.fixture().materials(),
            reference.prerequisites(),
            OntologyUseTaskPlannerTest.profile(),
            nativeExecutionIdentity(),
            "b".repeat(64),
            "c".repeat(64),
            OntologyUseKind.REFERENCE,
            REFERENCE_V3);
  }

  private static ObjectNode nativeExecutionIdentity() {
    ObjectNode runtime =
        JSON.objectNode()
            .put("upstreamProvider", "fixture")
            .put("model", "fixture-model")
            .put("reasoningEffort", "xhigh")
            .put("sandbox", "fixture");
    ObjectNode identity =
        JSON.objectNode()
            .put("providerBindingKey", "prepared-reference-fixture-provider")
            .put("quotaScope", "prepared-reference-fixture-quota");
    identity.set("runtimeIdentity", runtime);
    identity.put("launcherSha256", "a".repeat(64));
    identity.putNull("serviceTier");
    return identity;
  }

  private static void encode(ObjectNode snapshot, String field, ObjectNode value) {
    byte[] bytes = CANONICAL.encodeCanonical(value).copyToByteArray();
    snapshot.with("request").put(field, Base64.getEncoder().encodeToString(bytes));
  }

  private static ObjectNode taskJson(UseTaskManifest.Task task) {
    ObjectNode value = JSON.objectNode();
    value.put("taskRef", task.taskRef());
    value.put("kind", task.kind().name());
    value.set("entryIds", strings(task.entryIds()));
    value.set("useRefs", strings(task.useRefs()));
    value.set("dependencyTaskRefs", strings(task.dependencyTaskRefs()));
    value.set("recipe", task.recipe());
    return value;
  }

  private static com.fasterxml.jackson.databind.node.ArrayNode strings(List<String> values) {
    var result = JSON.arrayNode();
    values.forEach(result::add);
    return result;
  }
}
