package org.sourceanalysis.app.analysis.interpretation.ontology;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.LinkedHashSet;
import java.util.Objects;
import java.util.Set;
import org.sourceanalysis.app.artifact.CanonicalJsonCodec;

/** Immutable private checkpoint for one prepared ontology request. */
public final class OntologyJobOutcome {
  public enum Status {
    SUCCEEDED,
    INVALID_CONTRACT,
    PROVIDER_FAILED,
    REUSED,
    CAPACITY_BLOCKED,
    UNCERTAIN_STARTED,
    BLOCKED_BY_FIRST_ROUND
  }

  private final String taskRef;
  private final Status status;
  private final boolean contractComplete;
  private final ObjectNode response, validation, preparedSnapshot, completeMetadata;
  private final String inputFingerprint, sourceFingerprint, responseFingerprint, scopeFingerprint;
  private static final Set<String> JSON_FIELDS =
      Set.of(
          "schemaVersion",
          "taskRef",
          "status",
          "contractComplete",
          "semanticState",
          "inputFingerprint",
          "sourceFingerprint",
          "responseFingerprint",
          "scopeFingerprint",
          "response",
          "validation",
          "preparedSnapshot",
          "completeMetadata");

  public OntologyJobOutcome(
      String taskRef,
      Status status,
      boolean contractComplete,
      ObjectNode response,
      ObjectNode validation,
      ObjectNode preparedSnapshot,
      String inputFingerprint,
      String sourceFingerprint,
      String responseFingerprint,
      String scopeFingerprint,
      ObjectNode completeMetadata) {
    if (taskRef == null || taskRef.isBlank())
      throw new IllegalArgumentException("taskRef is required");
    this.taskRef = taskRef;
    this.status = Objects.requireNonNull(status, "status");
    this.contractComplete = contractComplete;
    this.response = copy(response);
    this.validation = copy(validation);
    this.preparedSnapshot = copy(preparedSnapshot);
    this.inputFingerprint = requiredFingerprint(inputFingerprint);
    this.sourceFingerprint = requiredFingerprint(sourceFingerprint);
    this.responseFingerprint = requiredFingerprint(responseFingerprint);
    this.scopeFingerprint = requiredFingerprint(scopeFingerprint);
    this.completeMetadata = copy(Objects.requireNonNull(completeMetadata, "complete metadata"));
    if ((status == Status.SUCCEEDED || status == Status.REUSED) != contractComplete) {
      throw new IllegalArgumentException("ontology outcome completion and status are inconsistent");
    }
  }

  public String taskRef() {
    return taskRef;
  }

  public Status status() {
    return status;
  }

  public boolean contractComplete() {
    return contractComplete;
  }

  public String inputFingerprint() {
    return inputFingerprint;
  }

  public ObjectNode response() {
    return copy(response);
  }

  public ObjectNode validation() {
    return copy(validation);
  }

  public ObjectNode preparedSnapshot() {
    return copy(preparedSnapshot);
  }

  public ObjectNode completeMetadata() {
    return copy(completeMetadata);
  }

  public boolean executionComplete() {
    return status != Status.UNCERTAIN_STARTED;
  }

  public OntologyJobOutcome reused() {
    if (!contractComplete || status != Status.SUCCEEDED)
      throw new IllegalStateException("only complete successes may be reused");
    ObjectNode metadata = completeMetadata();
    metadata.put("reused", true);
    metadata.put("requestStarted", false);
    metadata.put("requestEnded", false);
    return new OntologyJobOutcome(
        taskRef,
        Status.REUSED,
        true,
        response,
        validation,
        preparedSnapshot,
        inputFingerprint,
        sourceFingerprint,
        responseFingerprint,
        scopeFingerprint,
        metadata);
  }

  public ObjectNode toJson() {
    ObjectNode out = JsonNodeFactory.instance.objectNode();
    out.put("schemaVersion", "ontology-job-outcome-v1");
    out.put("taskRef", taskRef);
    out.put("status", status.name());
    out.put("contractComplete", contractComplete);
    out.put("semanticState", contractComplete ? "CANDIDATE_UNREVIEWED" : "CONTRACT_INVALID");
    out.put("inputFingerprint", inputFingerprint);
    out.put("sourceFingerprint", sourceFingerprint);
    out.put("responseFingerprint", responseFingerprint);
    out.put("scopeFingerprint", scopeFingerprint);
    set(out, "response", response);
    set(out, "validation", validation);
    set(out, "preparedSnapshot", preparedSnapshot);
    set(out, "completeMetadata", completeMetadata);
    return out;
  }

  public static OntologyJobOutcome fromJson(ObjectNode value) {
    if (value == null || !fields(value).equals(JSON_FIELDS)) {
      throw new IllegalArgumentException("ontology outcome fields are invalid");
    }
    if (!"ontology-job-outcome-v1".equals(text(value, "schemaVersion"))) {
      throw new IllegalArgumentException("ontology outcome schema is invalid");
    }
    Status status;
    try {
      status = Status.valueOf(text(value, "status"));
    } catch (IllegalArgumentException invalid) {
      throw new IllegalArgumentException("ontology outcome status is invalid", invalid);
    }
    JsonNode complete = value.get("contractComplete");
    if (complete == null || !complete.isBoolean())
      throw new IllegalArgumentException("ontology outcome completion is invalid");
    boolean contractComplete = complete.booleanValue();
    if ((status == Status.SUCCEEDED || status == Status.REUSED) != contractComplete
        || !(contractComplete ? "CANDIDATE_UNREVIEWED" : "CONTRACT_INVALID")
            .equals(text(value, "semanticState"))) {
      throw new IllegalArgumentException("ontology outcome completion state is inconsistent");
    }
    String taskRef = text(value, "taskRef");
    ObjectNode response = nullableObject(value, "response");
    ObjectNode validation = nullableObject(value, "validation");
    ObjectNode preparedSnapshot = nullableObject(value, "preparedSnapshot");
    String inputFingerprint = text(value, "inputFingerprint");
    String sourceFingerprint = text(value, "sourceFingerprint");
    String responseFingerprint = text(value, "responseFingerprint");
    String scopeFingerprint = text(value, "scopeFingerprint");
    requireFingerprint(inputFingerprint);
    requireFingerprint(sourceFingerprint);
    requireFingerprint(responseFingerprint);
    requireFingerprint(scopeFingerprint);
    if (!responseFingerprint.equals(responseFingerprint(response))) {
      throw new IllegalArgumentException("ontology outcome response fingerprint is invalid");
    }
    if (contractComplete) {
      if (response == null || validation == null || preparedSnapshot == null) {
        throw new IllegalArgumentException(
            "completed ontology outcome is missing its contract material");
      }
      String responseTaskRef = text(response, "taskRef");
      String snapshotTaskRef = text(preparedSnapshot, "taskRef");
      String snapshotTaskKind = text(preparedSnapshot, "taskKind");
      if (!taskRef.equals(responseTaskRef)
          || !taskRef.equals(snapshotTaskRef)
          || !Set.of("SINGLE_ENTRY", "ENTRY_PAIR").contains(snapshotTaskKind)) {
        throw new IllegalArgumentException(
            "completed ontology outcome task identity is inconsistent");
      }
    }
    return new OntologyJobOutcome(
        taskRef,
        status,
        contractComplete,
        response,
        validation,
        preparedSnapshot,
        inputFingerprint,
        sourceFingerprint,
        responseFingerprint,
        scopeFingerprint,
        requiredObject(value, "completeMetadata"));
  }

  private static ObjectNode copy(ObjectNode value) {
    return value == null ? null : value.deepCopy();
  }

  private static void set(ObjectNode into, String name, ObjectNode value) {
    if (value == null) into.putNull(name);
    else into.set(name, value.deepCopy());
  }

  private static ObjectNode nullableObject(ObjectNode value, String name) {
    JsonNode node = value.get(name);
    if (node == null)
      throw new IllegalArgumentException("ontology outcome " + name + " is missing");
    if (node.isNull()) return null;
    if (!(node instanceof ObjectNode object))
      throw new IllegalArgumentException("ontology outcome " + name + " is invalid");
    return object.deepCopy();
  }

  private static ObjectNode requiredObject(ObjectNode value, String name) {
    ObjectNode node = nullableObject(value, name);
    if (node == null)
      throw new IllegalArgumentException("ontology outcome " + name + " is invalid");
    return node;
  }

  private static String text(ObjectNode value, String name) {
    JsonNode node = value.get(name);
    if (node == null || !node.isTextual() || node.textValue().isBlank())
      throw new IllegalArgumentException("ontology outcome " + name + " is invalid");
    return node.textValue();
  }

  private static String requiredFingerprint(String value) {
    requireFingerprint(value);
    return value;
  }

  private static void requireFingerprint(String value) {
    if (value == null || !value.matches("[0-9a-f]{64}"))
      throw new IllegalArgumentException("ontology outcome fingerprint is invalid");
  }

  private static Set<String> fields(ObjectNode value) {
    LinkedHashSet<String> result = new LinkedHashSet<>();
    value.fieldNames().forEachRemaining(result::add);
    return result;
  }

  private static String responseFingerprint(ObjectNode response) {
    return digest(
        response == null
            ? new byte[0]
            : new CanonicalJsonCodec().encodeCanonical(response).copyToByteArray());
  }

  private static String digest(byte[] value) {
    try {
      byte[] digest = MessageDigest.getInstance("SHA-256").digest(value);
      StringBuilder result = new StringBuilder(64);
      for (byte item : digest) result.append(String.format("%02x", item));
      return result.toString();
    } catch (NoSuchAlgorithmException unavailable) {
      throw new IllegalStateException("SHA-256 is unavailable", unavailable);
    }
  }
}
