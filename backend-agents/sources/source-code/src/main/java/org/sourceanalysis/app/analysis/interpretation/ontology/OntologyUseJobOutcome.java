package org.sourceanalysis.app.analysis.interpretation.ontology;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.Base64;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import org.sourceanalysis.app.adapter.provider.StructuredModelRequest;
import org.sourceanalysis.app.artifact.CanonicalJsonCodec;
import org.sourceanalysis.app.artifact.ImmutableBytes;

/** Private, typed result of one P08 formal ontology-use dispatch. */
public final class OntologyUseJobOutcome {
  static final String VERSION = "ontology-use-outcome-v1";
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
          "response",
          "validation",
          "preparedSnapshot",
          "completeMetadata");
  private static final Set<String> PREPARED_FIELDS =
      Set.of(
          "schemaVersion",
          "taskRef",
          "kind",
          "fingerprint",
          "request",
          "sourceMap",
          "measurements",
          "executionIdentity");
  private static final Set<String> REQUEST_FIELDS =
      Set.of(
          "systemInstructions",
          "untrustedInputBase64",
          "outputSchemaBase64",
          "maxOutputBytes");
  private static final Set<String> VALIDATED_REPORT_FIELDS =
      Set.of(
          "diagnostics",
          "isolatedRecords",
          "algorithmCoverage",
          "callPairs",
          "derivedOntology",
          "structureValid",
          "contractComplete",
          "semanticReviewState",
          "validReferenceCatalog",
          "admission");
  private static final Set<String> LOCAL_VALIDATION_FIELDS =
      Set.of(
          "diagnostics",
          "structureValid",
          "contractComplete",
          "semanticReviewState",
          "validReferenceCatalog",
          "admission");
  private static final Set<String> ADMISSION_FIELDS = Set.of("state");
  private static final Set<String> DERIVED_ONTOLOGY_FIELDS = Set.of("metrics");
  private static final Set<String> METADATA_FIELDS =
      Set.of(
          "providerBindingKey",
          "quotaScope",
          "phase",
          "expectedRuntimeIdentity",
          "returnedRuntimeIdentity",
          "requestStarted",
          "requestEnded",
          "rawCaptureStatus",
          "requestedServiceTier",
          "serviceTier",
          "reused");
  private static final Set<String> RUNTIME_IDENTITY_FIELDS =
      Set.of("upstreamProvider", "model", "reasoningEffort", "sandbox");
  private static final Set<String> RAW_CAPTURE_STATUSES =
      Set.of("COMPLETE", "CAPTURE_TRUNCATED", "NOT_AVAILABLE", "REUSED");

  public enum Status {
    SUCCEEDED,
    INVALID_CONTRACT,
    PROVIDER_FAILED,
    REUSED,
    CAPACITY_BLOCKED,
    UNCERTAIN_STARTED,
    BLOCKED_BY_DEPENDENCY
  }

  private final String taskRef;
  private final OntologyUseKind kind;
  private final Status status;
  private final boolean structureValid;
  private final boolean contractComplete;
  private final OntologyUseResponse response;
  private final OntologyUsePrerequisites.Snapshot snapshot;
  private final ObjectNode validation;
  private final ObjectNode preparedSnapshot;
  private final String inputFingerprint;
  private final String responseFingerprint;
  private final ObjectNode completeMetadata;

  OntologyUseJobOutcome(
      String taskRef,
      OntologyUseKind kind,
      Status status,
      boolean structureValid,
      boolean contractComplete,
      OntologyUseResponse response,
      ObjectNode validation,
      ObjectNode preparedSnapshot,
      String inputFingerprint,
      ObjectNode completeMetadata) {
    this.taskRef = requiredText(taskRef, "taskRef");
    this.kind = Objects.requireNonNull(kind, "kind");
    this.status = Objects.requireNonNull(status, "status");
    this.structureValid = structureValid;
    this.contractComplete = contractComplete;
    this.response = response;
    this.validation = copy(Objects.requireNonNull(validation, "validation"));
    this.preparedSnapshot = copy(preparedSnapshot);
    this.inputFingerprint = requiredHash(inputFingerprint, "input fingerprint");
    this.completeMetadata = copy(Objects.requireNonNull(completeMetadata, "complete metadata"));
    this.responseFingerprint = sha(response == null ? new byte[0] : response.canonicalJson().copyToByteArray());
    this.snapshot = snapshotOf(this.taskRef, this.kind, response, this.validation, structureValid);
    validateState();
  }

  /** A denominator-preserving non-dispatch result for a task whose actual prerequisite failed. */
  public static OntologyUseJobOutcome blocked(
      String taskRef, OntologyUseKind kind, String phase, String reasonCode) {
    ObjectNode validation = JsonNodeFactory.instance.objectNode();
    validation.put("structureValid", false);
    validation.put("contractComplete", false);
    validation.put("semanticReviewState", "STRUCTURE_INVALID");
    validation.putArray("validReferenceCatalog");
    ObjectNode diagnostic = validation.putArray("diagnostics").addObject();
    diagnostic.put("layer", "dependency");
    diagnostic.put("code", requiredText(reasonCode, "blocked reason"));
    diagnostic.putNull("targetRef");
    diagnostic.putArray("sourceRefs");
    diagnostic.putNull("expected");
    diagnostic.putNull("actual");
    diagnostic.put("severity", "ERROR");
    validation.putObject("admission").put("state", "WITHHELD");
    ObjectNode metadata = JsonNodeFactory.instance.objectNode();
    metadata.put("providerBindingKey", "not-dispatched");
    metadata.put("quotaScope", "not-dispatched");
    metadata.put("phase", requiredText(phase, "phase"));
    metadata.putNull("expectedRuntimeIdentity");
    metadata.putNull("returnedRuntimeIdentity");
    metadata.put("requestStarted", false);
    metadata.put("requestEnded", false);
    metadata.put("rawCaptureStatus", "NOT_AVAILABLE");
    metadata.putNull("requestedServiceTier");
    metadata.putNull("serviceTier");
    metadata.put("reused", false);
    return new OntologyUseJobOutcome(
        taskRef,
        kind,
        Status.BLOCKED_BY_DEPENDENCY,
        false,
        false,
        null,
        validation,
        null,
        sha(taskRef.getBytes(java.nio.charset.StandardCharsets.UTF_8)),
        metadata);
  }

  /** Retains bounded measurement data from a pre-dispatch capacity rejection. */
  public static OntologyUseJobOutcome blockedCapacity(
      String taskRef, OntologyUseKind kind, String phase, ObjectNode receipt) {
    if (receipt == null || !fieldNames(receipt).equals(Set.of("schemaVersion", "blockedAt", "capacityGate",
        "maxModelInputBytes", "maxPresentedUtf16CodeUnits", "measurements"))
        || !"ontology-use-preparation-receipt-v1".equals(receipt.path("schemaVersion").asText())
        || !"CAPACITY".equals(receipt.path("blockedAt").asText())
        || !receipt.path("maxModelInputBytes").isIntegralNumber()
        || !receipt.path("maxModelInputBytes").canConvertToLong()
        || receipt.path("maxModelInputBytes").longValue() <= 0
        || !receipt.path("maxPresentedUtf16CodeUnits").isIntegralNumber()
        || receipt.path("maxPresentedUtf16CodeUnits").longValue() != 1_048_576L
        || !(receipt.get("measurements") instanceof ObjectNode measures))
      throw new IllegalArgumentException("ONTOLOGY_CAPACITY_RECEIPT_INVALID");
    Set<String> fields = Set.of("inputJsonUtf8Bytes", "outputSchemaUtf8Bytes", "instructionsUtf8Bytes",
        "sourceTextUtf8Bytes", "bodyStoreJsonUtf8Bytes", "taskPrerequisitesJsonUtf8Bytes",
        "modelOrganizationJsonUtf8Bytes", "privateOrganizationReceiptUtf8Bytes", "organizationReceiptUtf8Bytes",
        "priorLocalJsonUtf8Bytes", "priorReferenceComputationJsonUtf8Bytes", "providerWrapperUtf8Bytes",
        "presentedUtf8Bytes", "presentedUtf16CodeUnits");
    if (!fieldNames(measures).equals(fields)) throw new IllegalArgumentException("ONTOLOGY_CAPACITY_RECEIPT_INVALID");
    measures.elements().forEachRemaining(value -> {
      if (!value.isIntegralNumber() || !value.canConvertToLong() || value.longValue() < 0)
        throw new IllegalArgumentException("ONTOLOGY_CAPACITY_RECEIPT_INVALID");
    });
    try {
      long reconstructed = Math.addExact(
          Math.addExact(measures.path("inputJsonUtf8Bytes").longValue(),
              measures.path("instructionsUtf8Bytes").longValue()),
          Math.addExact(measures.path("outputSchemaUtf8Bytes").longValue(),
              measures.path("providerWrapperUtf8Bytes").longValue()));
      long input = Math.addExact(measures.path("bodyStoreJsonUtf8Bytes").longValue(),
          Math.addExact(measures.path("taskPrerequisitesJsonUtf8Bytes").longValue(),
              measures.path("modelOrganizationJsonUtf8Bytes").longValue()));
      if (reconstructed != measures.path("presentedUtf8Bytes").longValue()
          || input != measures.path("inputJsonUtf8Bytes").longValue()
          || measures.path("organizationReceiptUtf8Bytes").longValue()
              != measures.path("privateOrganizationReceiptUtf8Bytes").longValue())
        throw new IllegalArgumentException("ONTOLOGY_CAPACITY_RECEIPT_INVALID");
    } catch (ArithmeticException overflow) {
      throw new IllegalArgumentException("ONTOLOGY_CAPACITY_RECEIPT_INVALID", overflow);
    }
    String gate = receipt.path("capacityGate").asText();
    long presented = measures.path("presentedUtf8Bytes").longValue();
    long limit = receipt.path("maxModelInputBytes").longValue();
    if (!("CONFIGURED_INPUT_BYTES".equals(gate) && presented > limit)
        && !("PROVIDER_INPUT_UTF16".equals(gate) && presented <= limit
            && measures.path("presentedUtf16CodeUnits").longValue() > 1_048_576L))
      throw new IllegalArgumentException("ONTOLOGY_CAPACITY_RECEIPT_INVALID");
    OntologyUseJobOutcome blocked = blocked(taskRef, kind, phase, "ONTOLOGY_USE_REQUEST_CAPACITY_EXCEEDED");
    ObjectNode validation = blocked.validation();
    ((ObjectNode) validation.withArray("diagnostics").get(0)).set("preparation", receipt.deepCopy());
    return new OntologyUseJobOutcome(taskRef, kind, blocked.status, false, false, null, validation,
        null, blocked.inputFingerprint, blocked.completeMetadata);
  }

  /** Reports an empty validated binding selection without dispatch or a NO_LINK conclusion. */
  public static OntologyUseJobOutcome blockedNoValidatedBindings(
      PreparedOntologyUseRequest prepared) {
    Objects.requireNonNull(prepared, "prepared");
    PreparedUse packet = prepared.packet();
    ObjectNode input = packet.input();
    JsonNode bindings = input.get("availableBindings");
    JsonNode context = input.get("contextKey");
    JsonNode origins = packet.sourceMap().get("useFirstReferenceOrigins");
    if (packet.task().kind() != OntologyUseKind.BUSINESS_BINDING
        || !(bindings instanceof ObjectNode available) || !available.isEmpty()
        || !(context instanceof ObjectNode contextObject) || contextObject.isEmpty()
        || !(origins instanceof ObjectNode originsObject) || originsObject.isEmpty()) {
      throw new IllegalArgumentException("NO_VALIDATED_BINDINGS_PREPARATION_INVALID");
    }
    OntologyUseJobOutcome blocked = blocked(
        packet.task().taskRef(), OntologyUseKind.BUSINESS_BINDING,
        "ontologyEntryPair", "NO_VALIDATED_BINDINGS");
    ObjectNode validation = blocked.validation();
    ObjectNode receipt = ((ObjectNode) validation.withArray("diagnostics").get(0))
        .putObject("preparation");
    receipt.put("schemaVersion", "ontology-use-preparation-receipt-v1");
    receipt.put("taskRef", packet.task().taskRef());
    receipt.put("kind", OntologyUseKind.BUSINESS_BINDING.name());
    receipt.put("inputFingerprint", prepared.fingerprint());
    receipt.put("blockedAt", "BINDING_SELECTION");
    receipt.set("contextKey", context.deepCopy());
    receipt.set("referenceOrigins", origins.deepCopy());
    receipt.put("availableBindingCount", 0);
    receipt.set("measurements", prepared.measurements());
    return new OntologyUseJobOutcome(
        blocked.taskRef, blocked.kind, blocked.status, false, false, null, validation, null,
        prepared.fingerprint(), blocked.completeMetadata);
  }

  public String taskRef() {
    return taskRef;
  }

  public OntologyUseKind kind() {
    return kind;
  }

  public Status status() {
    return status;
  }

  public boolean structureValid() {
    return structureValid;
  }

  public boolean contractComplete() {
    return contractComplete;
  }

  public Optional<OntologyUseResponse> response() {
    return Optional.ofNullable(response);
  }

  /** A schema-valid partial response remains usable only inside the current execution. */
  public Optional<OntologyUsePrerequisites.Snapshot> snapshot() {
    return Optional.ofNullable(snapshot);
  }

  public ObjectNode validation() {
    return validation.deepCopy();
  }

  public ObjectNode preparedSnapshot() {
    return copy(preparedSnapshot);
  }

  public String inputFingerprint() {
    return inputFingerprint;
  }

  public String responseFingerprint() {
    return responseFingerprint;
  }

  public ObjectNode completeMetadata() {
    return completeMetadata.deepCopy();
  }

  public boolean executionComplete() {
    return status != Status.UNCERTAIN_STARTED;
  }

  /** A cross-run reuse remains complete only when the original outcome was complete. */
  OntologyUseJobOutcome reused() {
    if (status != Status.SUCCEEDED || !structureValid || !contractComplete) {
      throw new IllegalStateException("only complete ontology use outcomes may be reused");
    }
    ObjectNode metadata = completeMetadata();
    metadata.put("requestStarted", false);
    metadata.put("requestEnded", false);
    metadata.put("rawCaptureStatus", "REUSED");
    metadata.put("reused", true);
    return new OntologyUseJobOutcome(
        taskRef,
        kind,
        Status.REUSED,
        true,
        true,
        response,
        validation,
        preparedSnapshot,
        inputFingerprint,
        metadata);
  }

  boolean matches(PreparedOntologyUseRequest prepared) {
    Objects.requireNonNull(prepared, "prepared");
    return taskRef.equals(prepared.packet().task().taskRef())
        && kind == prepared.packet().task().kind()
        && inputFingerprint.equals(prepared.fingerprint())
        && sameCanonical(preparedSnapshot, preparedSnapshot(prepared));
  }

  public ObjectNode toJson() {
    ObjectNode out = JsonNodeFactory.instance.objectNode();
    out.put("schemaVersion", VERSION);
    out.put("taskRef", taskRef);
    out.put("kind", kind.name());
    out.put("status", status.name());
    out.put("structureValid", structureValid);
    out.put("contractComplete", contractComplete);
    out.put("inputFingerprint", inputFingerprint);
    out.put("responseFingerprint", responseFingerprint);
    if (response == null) out.putNull("response");
    else out.set("response", response.toJson());
    out.set("validation", validation());
    if (preparedSnapshot == null) out.putNull("preparedSnapshot");
    else out.set("preparedSnapshot", preparedSnapshot());
    out.set("completeMetadata", completeMetadata());
    return out;
  }

  /** Strictly reopens the independent P08 shape; it never accepts a v1 legacy outcome. */
  public static OntologyUseJobOutcome fromJson(ObjectNode value) {
    if (value == null || !fieldNames(value).equals(FIELDS)) {
      throw new IllegalArgumentException("ontology use outcome fields are invalid");
    }
    if (!VERSION.equals(text(value, "schemaVersion"))) {
      throw new IllegalArgumentException("ontology use outcome schema is invalid");
    }
    String taskRef = text(value, "taskRef");
    OntologyUseKind kind = enumValue(OntologyUseKind.class, text(value, "kind"), "kind");
    Status status = enumValue(Status.class, text(value, "status"), "status");
    boolean structureValid = bool(value, "structureValid");
    boolean contractComplete = bool(value, "contractComplete");
    String fingerprint = requiredHash(text(value, "inputFingerprint"), "input fingerprint");
    String storedResponseFingerprint =
        requiredHash(text(value, "responseFingerprint"), "response fingerprint");
    ObjectNode prepared = nullableObject(value, "preparedSnapshot");
    if (prepared != null) validatePreparedSnapshot(prepared, taskRef, kind, fingerprint);
    if ((prepared == null) != (status == Status.BLOCKED_BY_DEPENDENCY)) {
      throw new IllegalArgumentException("ontology use prepared snapshot state is invalid");
    }
    ObjectNode responseValue = nullableObject(value, "response");
    OntologyUseResponse response = null;
    if (responseValue != null) {
      if (prepared == null) {
        throw new IllegalArgumentException("ontology use response has no prepared schema");
      }
      response =
          OntologyUseResponse.reopen(
              JSON.encodeCanonical(responseValue), schemaFromPrepared(prepared));
      if (!taskRef.equals(response.taskRef()) || kind != response.kind()) {
        throw new IllegalArgumentException("ontology use response identity is invalid");
      }
    }
    if (!storedResponseFingerprint.equals(sha(response == null ? new byte[0] : response.canonicalJson().copyToByteArray()))) {
      throw new IllegalArgumentException("ontology use response fingerprint is invalid");
    }
    ObjectNode validation = requiredObject(value, "validation");
    validateValidation(validation, status, structureValid, contractComplete);
    OntologyUseValidationReport.recordDiagnosticOwners(validation, taskRef, response == null ? null : response.toJson());
    ObjectNode metadata = requiredObject(value, "completeMetadata");
    validateCompleteMetadata(metadata, kind, status);
    return new OntologyUseJobOutcome(
        taskRef,
        kind,
        status,
        structureValid,
        contractComplete,
        response,
        validation,
        prepared,
        fingerprint,
        metadata);
  }

  static ObjectNode preparedSnapshot(PreparedOntologyUseRequest prepared) {
    Objects.requireNonNull(prepared, "prepared");
    StructuredModelRequest request = prepared.request();
    ObjectNode value = JsonNodeFactory.instance.objectNode();
    value.put("schemaVersion", "ontology-use-prepared-v1");
    value.put("taskRef", prepared.packet().task().taskRef());
    value.put("kind", prepared.packet().task().kind().name());
    value.put("fingerprint", prepared.fingerprint());
    ObjectNode requestValue = value.putObject("request");
    requestValue.put("systemInstructions", request.systemInstructions());
    requestValue.put(
        "untrustedInputBase64",
        Base64.getEncoder().encodeToString(request.untrustedInputJson().copyToByteArray()));
    requestValue.put(
        "outputSchemaBase64",
        Base64.getEncoder().encodeToString(request.outputJsonSchema().copyToByteArray()));
    requestValue.put("maxOutputBytes", request.maxOutputBytes());
    value.set("sourceMap", prepared.packet().sourceMap());
    value.set("measurements", prepared.measurements());
    value.set("executionIdentity", prepared.executionIdentity());
    return value;
  }

  static String sha(byte[] value) {
    try {
      return java.util.HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(value));
    } catch (NoSuchAlgorithmException unavailable) {
      throw new IllegalStateException("SHA-256 is unavailable", unavailable);
    }
  }

  /** Compares persisted JSON by its canonical wire representation, never by Jackson node class. */
  static boolean sameCanonical(JsonNode left, JsonNode right) {
    return left != null
        && right != null
        && JSON.encodeCanonical(left).equals(JSON.encodeCanonical(right));
  }

  private void validateState() {
    if (contractComplete && !structureValid) {
      throw new IllegalArgumentException("complete ontology use outcome is not structurally valid");
    }
    if (structureValid != (response != null) || structureValid != (snapshot != null)) {
      throw new IllegalArgumentException("ontology use response/snapshot state is inconsistent");
    }
    if (structureValid && (!taskRef.equals(response.taskRef()) || kind != response.kind())) {
      throw new IllegalArgumentException("ontology use response identity is inconsistent");
    }
    switch (status) {
      case SUCCEEDED -> {
        if (!structureValid) throw new IllegalArgumentException("successful ontology use is not structurally valid");
      }
      case REUSED -> {
        if (!structureValid || !contractComplete) {
          throw new IllegalArgumentException("reused ontology use is not complete");
        }
      }
      case INVALID_CONTRACT, PROVIDER_FAILED, CAPACITY_BLOCKED, UNCERTAIN_STARTED,
          BLOCKED_BY_DEPENDENCY -> {
        if (structureValid || contractComplete) {
          throw new IllegalArgumentException("failed ontology use has a usable response");
        }
      }
    }
  }

  private static OntologyUsePrerequisites.Snapshot snapshotOf(
      String taskRef,
      OntologyUseKind kind,
      OntologyUseResponse response,
      ObjectNode validation,
      boolean structureValid) {
    if (!structureValid) return null;
    if (response == null) {
      throw new IllegalArgumentException("structurally valid ontology use has no response");
    }
    List<OntologyRecordRef> refs = references(validation);
    ObjectNode diagnostics = validation.deepCopy();
    diagnostics.remove(
        List.of(
            "structureValid",
            "contractComplete",
            "semanticReviewState",
            "validReferenceCatalog",
            "admission"));
    OntologyUsePrerequisites.Snapshot snapshot =
        new OntologyUsePrerequisites.Snapshot(taskRef, kind, response, diagnostics, refs);
    OntologyUsePrerequisites.of(List.of(snapshot));
    return snapshot;
  }

  private static List<OntologyRecordRef> references(ObjectNode validation) {
    JsonNode node = validation.get("validReferenceCatalog");
    return references(node, "ontology use validation reference catalogue is invalid");
  }

  private static List<OntologyRecordRef> references(JsonNode node, String invalidMessage) {
    if (!(node instanceof ArrayNode values)) {
      throw new IllegalArgumentException(invalidMessage);
    }
    List<OntologyRecordRef> result = new ArrayList<>();
    Set<OntologyRecordRef> seen = new LinkedHashSet<>();
    for (JsonNode value : values) {
      if (!(value instanceof ObjectNode reference)
          || !fieldNames(reference).equals(Set.of("taskRef", "category", "path"))) {
        throw new IllegalArgumentException("ontology use validation reference is invalid");
      }
      OntologyRecordRef parsed =
          new OntologyRecordRef(
              text(reference, "taskRef"), text(reference, "category"), text(reference, "path"));
      if (!seen.add(parsed)) {
        throw new IllegalArgumentException("ontology use validation reference is duplicated");
      }
      result.add(parsed);
    }
    return List.copyOf(result);
  }

  private static void validateValidation(
      ObjectNode validation, Status status, boolean structureValid, boolean contractComplete) {
    Set<String> fields = fieldNames(validation);
    Set<String> ownedReportFields = new LinkedHashSet<>(VALIDATED_REPORT_FIELDS);
    ownedReportFields.add(OntologyUseValidationReport.RECORD_DIAGNOSTIC_OWNERS);
    boolean validatedReport = fields.equals(VALIDATED_REPORT_FIELDS) || fields.equals(ownedReportFields);
    boolean localFailure = fields.equals(LOCAL_VALIDATION_FIELDS);
    if (!validatedReport && !localFailure) {
      throw new IllegalArgumentException("ontology use validation fields are invalid");
    }
    if (localFailure) {
      if (structureValid
          || contractComplete
          || status == Status.SUCCEEDED
          || status == Status.REUSED) {
        throw new IllegalArgumentException("ontology use local validation state is invalid");
      }
    }
    if (bool(validation, "structureValid") != structureValid
        || bool(validation, "contractComplete") != contractComplete) {
      throw new IllegalArgumentException("ontology use validation state is invalid");
    }
    String expectedSemanticState =
        structureValid ? "CANDIDATE_UNREVIEWED" : "STRUCTURE_INVALID";
    if (!expectedSemanticState.equals(text(validation, "semanticReviewState"))) {
      throw new IllegalArgumentException("ontology use validation semantic state is invalid");
    }
    validateDiagnostics(validation);
    references(validation);
    validateAdmission(validation);
    if (validatedReport) {
      references(validation.get("isolatedRecords"), "ontology use isolated record is invalid");
      if (!(validation.get("algorithmCoverage") instanceof ArrayNode)
          || !(validation.get("callPairs") instanceof ArrayNode)
          || !(validation.get("derivedOntology") instanceof ObjectNode derivedOntology)
          || !fieldNames(derivedOntology).equals(DERIVED_ONTOLOGY_FIELDS)
          || !(derivedOntology.get("metrics") instanceof ArrayNode)) {
        throw new IllegalArgumentException("ontology use validation report fields are invalid");
      }
    }
  }

  private static void validateDiagnostics(ObjectNode validation) {
    if (!(validation.get("diagnostics") instanceof ArrayNode diagnostics)) {
      throw new IllegalArgumentException("ontology use validation diagnostics are invalid");
    }
    for (JsonNode item : diagnostics) {
      if (!(item instanceof ObjectNode diagnostic)
          || !diagnostic.path("layer").isTextual()
          || diagnostic.path("layer").textValue().isBlank()
          || !diagnostic.path("code").isTextual()
          || diagnostic.path("code").textValue().isBlank()
          || !nullableText(diagnostic.get("targetRef"))
          || !(diagnostic.get("sourceRefs") instanceof ArrayNode sourceRefs)
          || !nullableText(diagnostic.get("expected"))
          || !nullableText(diagnostic.get("actual"))
          || !diagnostic.path("severity").isTextual()
          || diagnostic.path("severity").textValue().isBlank()) {
        throw new IllegalArgumentException("ontology use validation diagnostic is invalid");
      }
      for (JsonNode sourceRef : sourceRefs) {
        if (!sourceRef.isTextual() || sourceRef.textValue().isBlank()) {
          throw new IllegalArgumentException("ontology use validation diagnostic source is invalid");
        }
      }
    }
  }

  private static void validateAdmission(ObjectNode validation) {
    if (!(validation.get("admission") instanceof ObjectNode admission)
        || !fieldNames(admission).equals(ADMISSION_FIELDS)
        || !"WITHHELD".equals(text(admission, "state"))) {
      throw new IllegalArgumentException("ontology use validation admission is invalid");
    }
  }

  private static void validateCompleteMetadata(
      ObjectNode metadata, OntologyUseKind kind, Status status) {
    if (!fieldNames(metadata).equals(METADATA_FIELDS)
        || !validText(metadata.get("providerBindingKey"))
        || !validText(metadata.get("quotaScope"))
        || !nullableRuntimeIdentity(metadata.get("returnedRuntimeIdentity"))
        || !metadata.path("requestStarted").isBoolean()
        || !metadata.path("requestEnded").isBoolean()
        || !RAW_CAPTURE_STATUSES.contains(text(metadata, "rawCaptureStatus"))
        || !nullableText(metadata.get("requestedServiceTier"))
        || !nullableText(metadata.get("serviceTier"))
        || !metadata.path("reused").isBoolean()) {
      throw new IllegalArgumentException("ontology use complete metadata is invalid");
    }
    boolean started = metadata.path("requestStarted").booleanValue();
    boolean ended = metadata.path("requestEnded").booleanValue();
    String phase = text(metadata, "phase");
    String rawCaptureStatus = text(metadata, "rawCaptureStatus");
    if ((kind == OntologyUseKind.LOCAL && !"ontologySingleEntry".equals(phase))
        || (kind != OntologyUseKind.LOCAL && !"ontologyEntryPair".equals(phase))
        || (ended && !started)) {
      throw new IllegalArgumentException("ontology use request completion state is invalid");
    }
    if (status == Status.BLOCKED_BY_DEPENDENCY) {
      if (!"not-dispatched".equals(text(metadata, "providerBindingKey"))
          || !"not-dispatched".equals(text(metadata, "quotaScope"))
          || !metadata.get("expectedRuntimeIdentity").isNull()
          || !metadata.get("returnedRuntimeIdentity").isNull()
          || started
          || ended
          || !"NOT_AVAILABLE".equals(rawCaptureStatus)
          || !metadata.get("requestedServiceTier").isNull()
          || !metadata.get("serviceTier").isNull()
          || metadata.path("reused").booleanValue()) {
        throw new IllegalArgumentException("ontology use blocked metadata is invalid");
      }
      return;
    }
    if (!runtimeIdentity(metadata.get("expectedRuntimeIdentity"))) {
      throw new IllegalArgumentException("ontology use expected runtime identity is invalid");
    }
    JsonNode returnedRuntime = metadata.get("returnedRuntimeIdentity");
    if (!returnedRuntime.isNull()
        && !sameCanonical(metadata.get("expectedRuntimeIdentity"), returnedRuntime)) {
      throw new IllegalArgumentException("ontology use returned runtime identity is invalid");
    }
    if (!metadata.get("serviceTier").isNull()) {
      throw new IllegalArgumentException("ontology use returned service tier is invalid");
    }
    if (status == Status.REUSED) {
      if (started
          || ended
          || !"REUSED".equals(rawCaptureStatus)
          || !metadata.path("reused").booleanValue()) {
        throw new IllegalArgumentException("ontology use reused metadata is invalid");
      }
    } else if (metadata.path("reused").booleanValue() || "REUSED".equals(rawCaptureStatus)) {
      throw new IllegalArgumentException("ontology use non-reused metadata is invalid");
    }
    if (status == Status.CAPACITY_BLOCKED
        && (started || ended || !"NOT_AVAILABLE".equals(rawCaptureStatus))) {
      throw new IllegalArgumentException("ontology use capacity metadata is invalid");
    }
    if (status == Status.SUCCEEDED
        && (!started || !ended || !"COMPLETE".equals(rawCaptureStatus))) {
      throw new IllegalArgumentException("ontology use successful metadata is invalid");
    }
    if (status == Status.UNCERTAIN_STARTED && (!started || ended)) {
      throw new IllegalArgumentException("ontology use uncertain metadata is invalid");
    }
  }

  private static boolean runtimeIdentity(JsonNode value) {
    if (!(value instanceof ObjectNode identity) || !fieldNames(identity).equals(RUNTIME_IDENTITY_FIELDS)) {
      return false;
    }
    return RUNTIME_IDENTITY_FIELDS.stream().allMatch(field -> validText(identity.get(field)));
  }

  private static boolean nullableRuntimeIdentity(JsonNode value) {
    return value != null && (value.isNull() || runtimeIdentity(value));
  }

  private static boolean nullableText(JsonNode value) {
    return value != null && (value.isNull() || validText(value));
  }

  private static boolean validText(JsonNode value) {
    return value != null && value.isTextual() && !value.textValue().isBlank();
  }

  static void validatePreparedSnapshot(
      ObjectNode snapshot, String taskRef, OntologyUseKind kind, String fingerprint) {
    if (!fieldNames(snapshot).equals(PREPARED_FIELDS)
        || !"ontology-use-prepared-v1".equals(text(snapshot, "schemaVersion"))
        || !taskRef.equals(text(snapshot, "taskRef"))
        || !kind.name().equals(text(snapshot, "kind"))
        || !fingerprint.equals(text(snapshot, "fingerprint"))) {
      throw new IllegalArgumentException("ontology use prepared snapshot is invalid");
    }
    ObjectNode request = requiredObject(snapshot, "request");
    if (!fieldNames(request).equals(REQUEST_FIELDS)
        || !request.path("systemInstructions").isTextual()
        || request.path("systemInstructions").textValue().isBlank()
        || !request.path("untrustedInputBase64").isTextual()
        || !request.path("outputSchemaBase64").isTextual()
        || !request.path("maxOutputBytes").canConvertToInt()
        || request.path("maxOutputBytes").asInt() < 1
        || !(snapshot.get("sourceMap") instanceof ObjectNode)
        || !(snapshot.get("measurements") instanceof ObjectNode)
        || !(snapshot.get("executionIdentity") instanceof ObjectNode identity)
        || !validExecutionIdentity(identity)) {
      throw new IllegalArgumentException("ontology use prepared snapshot fields are invalid");
    }
    try {
      Base64.getDecoder().decode(request.path("untrustedInputBase64").textValue());
      schemaFromPrepared(snapshot);
    } catch (IllegalArgumentException invalid) {
      throw new IllegalArgumentException("ontology use prepared snapshot encoding is invalid", invalid);
    }
  }

  private static JsonNode schemaFromPrepared(ObjectNode snapshot) {
    ObjectNode request = requiredObject(snapshot, "request");
    byte[] decoded = Base64.getDecoder().decode(text(request, "outputSchemaBase64"));
    return JSON.parseCanonical(ImmutableBytes.copyOf(decoded));
  }

  private static boolean validExecutionIdentity(ObjectNode value) {
    if (!fieldNames(value)
        .equals(
            Set.of(
                "providerBindingKey",
                "quotaScope",
                "runtimeIdentity",
                "launcherSha256",
                "serviceTier"))) {
      return false;
    }
    if (!value.path("providerBindingKey").isTextual()
        || value.path("providerBindingKey").textValue().isBlank()
        || !value.path("quotaScope").isTextual()
        || value.path("quotaScope").textValue().isBlank()
        || !value.path("launcherSha256").isTextual()
        || !value.path("launcherSha256").textValue().matches("[0-9a-f]{64}")) {
      return false;
    }
    JsonNode serviceTier = value.get("serviceTier");
    if (serviceTier == null
        || !(serviceTier.isNull()
            || (serviceTier.isTextual() && !serviceTier.textValue().isBlank()))) {
      return false;
    }
    if (!(value.get("runtimeIdentity") instanceof ObjectNode runtime)
        || !fieldNames(runtime).equals(Set.of("upstreamProvider", "model", "reasoningEffort", "sandbox"))) {
      return false;
    }
    for (String field : List.of("upstreamProvider", "model", "reasoningEffort", "sandbox")) {
      if (!runtime.path(field).isTextual() || runtime.path(field).textValue().isBlank()) {
        return false;
      }
    }
    return true;
  }

  private static ObjectNode copy(ObjectNode value) {
    return value == null ? null : value.deepCopy();
  }

  private static ObjectNode nullableObject(ObjectNode parent, String name) {
    JsonNode value = parent.get(name);
    if (value == null) throw new IllegalArgumentException("ontology use outcome " + name + " is missing");
    if (value.isNull()) return null;
    if (!(value instanceof ObjectNode object)) {
      throw new IllegalArgumentException("ontology use outcome " + name + " is invalid");
    }
    return object.deepCopy();
  }

  private static ObjectNode requiredObject(ObjectNode parent, String name) {
    ObjectNode value = nullableObject(parent, name);
    if (value == null) throw new IllegalArgumentException("ontology use outcome " + name + " is invalid");
    return value;
  }

  private static String text(ObjectNode value, String name) {
    return requiredText(value.path(name).isTextual() ? value.path(name).textValue() : null, name);
  }

  private static String requiredText(String value, String name) {
    if (value == null || value.isBlank()) {
      throw new IllegalArgumentException("ontology use outcome " + name + " is invalid");
    }
    return value;
  }

  private static boolean bool(ObjectNode value, String name) {
    JsonNode node = value.get(name);
    if (node == null || !node.isBoolean()) {
      throw new IllegalArgumentException("ontology use outcome " + name + " is invalid");
    }
    return node.booleanValue();
  }

  private static String requiredHash(String value, String name) {
    if (value == null || !value.matches("[0-9a-f]{64}")) {
      throw new IllegalArgumentException("ontology use " + name + " is invalid");
    }
    return value;
  }

  private static Set<String> fieldNames(ObjectNode value) {
    Set<String> result = new LinkedHashSet<>();
    value.fieldNames().forEachRemaining(result::add);
    return result;
  }

  private static <E extends Enum<E>> E enumValue(Class<E> type, String value, String name) {
    try {
      return Enum.valueOf(type, value);
    } catch (IllegalArgumentException invalid) {
      throw new IllegalArgumentException("ontology use outcome " + name + " is invalid", invalid);
    }
  }
}
