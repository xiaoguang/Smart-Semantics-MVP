package org.sourceanalysis.app.analysis.interpretation.ontology;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.util.Base64;
import java.util.LinkedHashSet;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import org.sourceanalysis.app.artifact.CanonicalJsonCodec;

/**
 * Compact canonical representation of one P08 outcome.
 *
 * <p>The private prepared packet and prerequisite snapshots never cross this boundary. The source
 * map is retained as a separate, directly-addressed publication value so that a later exact
 * prepare can prove rehydration without publishing model inputs.
 */
public final class OntologyUsePublishedOutcome {
  public static final String VERSION = "ontology-use-published-outcome-v1";
  private static final CanonicalJsonCodec JSON = new CanonicalJsonCodec();
  private static final Set<String> FIELDS =
      Set.of(
          "schemaVersion",
          "taskRef",
          "kind",
          "status",
          "structureValid",
          "contractComplete",
          "inputFingerprint",
          "responseFingerprint",
          "outputSchema",
          "response",
          "validation",
          "completeMetadata");

  private final String taskRef;
  private final OntologyUseKind kind;
  private final OntologyUseJobOutcome.Status status;
  private final boolean structureValid;
  private final boolean contractComplete;
  private final String inputFingerprint;
  private final String responseFingerprint;
  private final ObjectNode outputSchema;
  private final OntologyUseResponse response;
  private final ObjectNode validation;
  private final ObjectNode completeMetadata;
  private final ObjectNode sourceMap;

  private OntologyUsePublishedOutcome(
      String taskRef,
      OntologyUseKind kind,
      OntologyUseJobOutcome.Status status,
      boolean structureValid,
      boolean contractComplete,
      String inputFingerprint,
      String responseFingerprint,
      ObjectNode outputSchema,
      OntologyUseResponse response,
      ObjectNode validation,
      ObjectNode completeMetadata,
      ObjectNode sourceMap) {
    this.taskRef = requiredText(taskRef, "taskRef");
    this.kind = Objects.requireNonNull(kind, "kind");
    this.status = Objects.requireNonNull(status, "status");
    this.structureValid = structureValid;
    this.contractComplete = contractComplete;
    this.inputFingerprint = hash(inputFingerprint, "inputFingerprint");
    this.responseFingerprint = hash(responseFingerprint, "responseFingerprint");
    this.outputSchema = copy(outputSchema);
    this.response = response;
    this.validation = copyRequired(validation, "validation");
    this.completeMetadata = copyRequired(completeMetadata, "completeMetadata");
    this.sourceMap = copy(sourceMap);
    validate();
  }

  /** Derives the bounded public representation from the actual private P08 dispatch outcome. */
  public static OntologyUsePublishedOutcome from(OntologyUseJobOutcome outcome) {
    Objects.requireNonNull(outcome, "ontology use outcome");
    ObjectNode prepared = outcome.preparedSnapshot();
    ObjectNode schema = null;
    ObjectNode sourceMap = null;
    if (prepared != null) {
      schema = schema(prepared);
      JsonNode source = prepared.get("sourceMap");
      if (!(source instanceof ObjectNode map)) {
        throw invalid();
      }
      sourceMap = map.deepCopy();
    }
    return new OntologyUsePublishedOutcome(
        outcome.taskRef(),
        outcome.kind(),
        outcome.status(),
        outcome.structureValid(),
        outcome.contractComplete(),
        outcome.inputFingerprint(),
        outcome.responseFingerprint(),
        schema,
        outcome.response().orElse(null),
        outcome.validation(),
        outcome.completeMetadata(),
        sourceMap);
  }

  /** Reopens one public outcome row and its separately published source map. */
  public static OntologyUsePublishedOutcome reopen(ObjectNode value, ObjectNode sourceMap) {
    if (value == null || !fields(value).equals(FIELDS) || !VERSION.equals(text(value, "schemaVersion"))) {
      throw invalid();
    }
    String taskRef = text(value, "taskRef");
    OntologyUseKind kind = enumValue(OntologyUseKind.class, text(value, "kind"));
    OntologyUseJobOutcome.Status status =
        enumValue(OntologyUseJobOutcome.Status.class, text(value, "status"));
    boolean structureValid = bool(value, "structureValid");
    boolean contractComplete = bool(value, "contractComplete");
    ObjectNode outputSchema = nullableObject(value, "outputSchema");
    ObjectNode responseValue = nullableObject(value, "response");
    OntologyUseResponse response = null;
    if (responseValue != null) {
      if (outputSchema == null) throw invalid();
      response = OntologyUseResponse.reopen(JSON.encodeCanonical(responseValue), outputSchema);
    }
    return new OntologyUsePublishedOutcome(
        taskRef,
        kind,
        status,
        structureValid,
        contractComplete,
        text(value, "inputFingerprint"),
        text(value, "responseFingerprint"),
        outputSchema,
        response,
        requiredObject(value, "validation"),
        requiredObject(value, "completeMetadata"),
        copy(sourceMap));
  }

  public String taskRef() {
    return taskRef;
  }

  public OntologyUseKind kind() {
    return kind;
  }

  public OntologyUseJobOutcome.Status status() {
    return status;
  }

  public boolean structureValid() {
    return structureValid;
  }

  public boolean contractComplete() {
    return contractComplete;
  }

  public String inputFingerprint() {
    return inputFingerprint;
  }

  public String responseFingerprint() {
    return responseFingerprint;
  }

  public ObjectNode outputSchema() {
    return copy(outputSchema);
  }

  public Optional<OntologyUseResponse> response() {
    return Optional.ofNullable(response);
  }

  public ObjectNode validation() {
    return validation.deepCopy();
  }

  public ObjectNode completeMetadata() {
    return completeMetadata.deepCopy();
  }

  public ObjectNode sourceMap() {
    return copy(sourceMap);
  }

  /** Returns exactly the public outcome object stored within an outcome JSONL row. */
  public ObjectNode toJson() {
    ObjectNode value = JsonNodeFactory.instance.objectNode();
    value.put("schemaVersion", VERSION);
    value.put("taskRef", taskRef);
    value.put("kind", kind.name());
    value.put("status", status.name());
    value.put("structureValid", structureValid);
    value.put("contractComplete", contractComplete);
    value.put("inputFingerprint", inputFingerprint);
    value.put("responseFingerprint", responseFingerprint);
    if (outputSchema == null) value.putNull("outputSchema");
    else value.set("outputSchema", outputSchema());
    if (response == null) value.putNull("response");
    else value.set("response", response.toJson());
    value.set("validation", validation());
    value.set("completeMetadata", completeMetadata());
    return value;
  }

  /** Reconstitutes the private execution DTO only after exact fresh preparation proves identity. */
  public OntologyUseJobOutcome rehydrate(PreparedOntologyUseRequest prepared) {
    Objects.requireNonNull(prepared, "prepared ontology use request");
    if (!taskRef.equals(prepared.packet().task().taskRef())
        || kind != prepared.packet().task().kind()
        || !inputFingerprint.equals(prepared.fingerprint())
        || outputSchema == null
        || sourceMap == null
        || !sameCanonical(outputSchema, prepared.schema())
        || !sameCanonical(sourceMap, prepared.packet().sourceMap())
        || !matchesExecutionBinding(prepared.executionIdentity(), completeMetadata)) {
      throw invalid();
    }
    OntologyUseResponse restored = null;
    if (response != null) {
      restored = OntologyUseResponse.reopen(response.canonicalJson(), prepared.schema());
      if (!taskRef.equals(restored.taskRef()) || kind != restored.kind()) throw invalid();
      OntologyUseValidationReport recomputed =
          new OntologyResultValidator().validate(prepared, restored.canonicalJson());
      if (recomputed.structureValid() != structureValid
          || recomputed.contractComplete() != contractComplete
          || !sameCanonical(recomputed.toJson(), validation)) {
        throw invalid();
      }
    }
    return new OntologyUseJobOutcome(
        taskRef,
        kind,
        status,
        structureValid,
        contractComplete,
        restored,
        validation(),
        OntologyUseJobOutcome.preparedSnapshot(prepared),
        inputFingerprint,
        completeMetadata());
  }

  private void validate() {
    if (contractComplete && !structureValid) throw invalid();
    if (structureValid != (response != null)) throw invalid();
    if (response != null && (!taskRef.equals(response.taskRef()) || kind != response.kind())) throw invalid();
    String expectedResponseFingerprint =
        OntologyUseJobOutcome.sha(
            response == null ? new byte[0] : response.canonicalJson().copyToByteArray());
    if (!expectedResponseFingerprint.equals(responseFingerprint)) throw invalid();
    if (outputSchema == null && (response != null || sourceMap != null)) throw invalid();
    if (outputSchema != null && sourceMap == null) throw invalid();
    if (validation.path("structureValid").isBoolean()
        && validation.path("structureValid").booleanValue() != structureValid) throw invalid();
    if (validation.path("contractComplete").isBoolean()
        && validation.path("contractComplete").booleanValue() != contractComplete) throw invalid();
  }

  private static ObjectNode schema(ObjectNode prepared) {
    JsonNode request = prepared.get("request");
    if (!(request instanceof ObjectNode object) || !object.path("outputSchemaBase64").isTextual()) {
      throw invalid();
    }
    try {
      JsonNode parsed =
          JSON.parseCanonical(
              org.sourceanalysis.app.artifact.ImmutableBytes.copyOf(
                  Base64.getDecoder().decode(object.path("outputSchemaBase64").textValue())));
      if (!(parsed instanceof ObjectNode schema)) throw invalid();
      return schema.deepCopy();
    } catch (IllegalArgumentException failure) {
      throw invalid();
    }
  }

  private static boolean matchesExecutionBinding(ObjectNode identity, ObjectNode metadata) {
    if (identity == null || metadata == null) return false;
    for (String field : java.util.List.of("providerBindingKey", "quotaScope")) {
      if (!identity.path(field).isTextual()
          || !identity.path(field).equals(metadata.path(field))) return false;
    }
    JsonNode expectedRuntime = metadata.get("expectedRuntimeIdentity");
    return expectedRuntime instanceof ObjectNode
        && sameCanonical(identity.path("runtimeIdentity"), expectedRuntime);
  }

  private static boolean sameCanonical(JsonNode left, JsonNode right) {
    return left != null
        && right != null
        && JSON.encodeCanonical(left).equals(JSON.encodeCanonical(right));
  }

  private static Set<String> fields(ObjectNode value) {
    Set<String> result = new LinkedHashSet<>();
    value.fieldNames().forEachRemaining(result::add);
    return result;
  }

  private static ObjectNode nullableObject(ObjectNode parent, String field) {
    JsonNode value = parent.get(field);
    if (value == null) throw invalid();
    if (value.isNull()) return null;
    if (!(value instanceof ObjectNode object)) throw invalid();
    return object.deepCopy();
  }

  private static ObjectNode requiredObject(ObjectNode parent, String field) {
    ObjectNode value = nullableObject(parent, field);
    if (value == null) throw invalid();
    return value;
  }

  private static boolean bool(ObjectNode parent, String field) {
    JsonNode value = parent.get(field);
    if (value == null || !value.isBoolean()) throw invalid();
    return value.booleanValue();
  }

  private static <T extends Enum<T>> T enumValue(Class<T> type, String value) {
    try {
      return Enum.valueOf(type, value);
    } catch (IllegalArgumentException invalid) {
      throw invalid();
    }
  }

  private static String text(ObjectNode value, String field) {
    JsonNode node = value.get(field);
    return requiredText(node != null && node.isTextual() ? node.textValue() : null, field);
  }

  private static String hash(String value, String field) {
    String checked = requiredText(value, field);
    if (!checked.matches("[0-9a-f]{64}")) throw invalid();
    return checked;
  }

  private static String requiredText(String value, String field) {
    if (value == null || value.isBlank()) throw invalid();
    return value;
  }

  private static ObjectNode copyRequired(ObjectNode value, String field) {
    if (value == null) throw new IllegalArgumentException(field + " must be present");
    return value.deepCopy();
  }

  private static ObjectNode copy(ObjectNode value) {
    return value == null ? null : value.deepCopy();
  }

  private static IllegalArgumentException invalid() {
    return new IllegalArgumentException("ontology published outcome is invalid");
  }
}
