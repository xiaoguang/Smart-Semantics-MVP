package org.sourceanalysis.app.analysis.interpretation.ontology;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Base64;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import org.sourceanalysis.app.adapter.provider.StructuredModelRequest;
import org.sourceanalysis.app.artifact.CanonicalJsonCodec;
import org.sourceanalysis.app.artifact.ImmutableBytes;
import org.sourceanalysis.app.runtime.OntologyRunInputs;
import org.sourceanalysis.app.runtime.OntologyRuntimeCodec;

/** Builds one bounded, canonical structured-model request from a frozen reading packet. */
public final class OntologyRequestFactory {
  private static final ObjectMapper JSON = new ObjectMapper();
  private static final CanonicalJsonCodec CANONICAL = new CanonicalJsonCodec();
  public static final String SCOPED_PROJECTION_V1 = OntologyModelEvidenceProjection.RULE_VERSION;
  public static final String FIRST_LAYER_MATERIAL_V2 = "ontology-use-material-projection-v2";
  public static final String FIRST_LAYER_VALIDATION_V2 = "ontology-use-validation-v2";
  private final String scopedProjectionRule;
  private final String firstLayerValidationPolicy;

  /** Existing callers retain the original, identity model representation. */
  public OntologyRequestFactory() { this(null); }

  /** The caller must select this rule from its authenticated frozen scoped configuration. */
  public OntologyRequestFactory(String scopedProjectionRule) {
    this(scopedProjectionRule, null);
  }

  /** Only a runtime binding authenticated against v38 may select the new first-layer rules. */
  public OntologyRequestFactory(String scopedProjectionRule, String firstLayerValidationPolicy) {
    if (scopedProjectionRule != null
        && !OntologyModelEvidenceProjection.RULE_VERSION.equals(scopedProjectionRule)) {
      throw new IllegalArgumentException("ONTOLOGY_MODEL_EVIDENCE_RULE_INVALID");
    }
    this.scopedProjectionRule = scopedProjectionRule;
    if (firstLayerValidationPolicy != null
        && (!FIRST_LAYER_VALIDATION_V2.equals(firstLayerValidationPolicy) || scopedProjectionRule == null)) {
      throw new IllegalArgumentException("ONTOLOGY_FIRST_LAYER_RULE_INVALID");
    }
    this.firstLayerValidationPolicy = firstLayerValidationPolicy;
  }

  private PreparedUse scopedPacket(PreparedUse assembled, ObjectNode input, ObjectNode sourceMap) {
    if (scopedProjectionRule == null)
      return new PreparedUse(assembled.task(), input, sourceMap, assembled.organizationReceipt());
    if (sourceMap.has("projectionReceipt") || sourceMap.has("projectionReceiptSha256")) {
      throw new IllegalArgumentException("ONTOLOGY_MODEL_EVIDENCE_RECEIPT_INVALID");
    }
    var projection = OntologyModelEvidenceProjection.project(input);
    ObjectNode receipt = projection.receipt();
    sourceMap.set("projectionReceipt", receipt);
    sourceMap.put("projectionReceiptSha256", hex(sha256(CANONICAL.encodeCanonical(receipt).copyToByteArray())));
    return new PreparedUse(assembled.task(), projection.input(), sourceMap, assembled.organizationReceipt());
  }

  private void requireScopedProjection(PreparedUse packet) {
    ObjectNode map = packet.sourceMap();
    if (scopedProjectionRule == null) {
      if (map.has("projectionReceipt") || map.has("projectionReceiptSha256"))
        throw new IllegalArgumentException("ONTOLOGY_MODEL_EVIDENCE_RECEIPT_INVALID");
      return;
    }
    verifyScopedProjectionReceipt(packet.task(), packet.input(), map);
  }

  /** Recomputes a task receipt after the caller has authenticated its frozen rule and outcome. */
  public static void verifyScopedProjectionReceipt(UseTaskManifest.Task task, ObjectNode input, ObjectNode map) {
    if (task == null || input == null || map == null || !task.taskRef().equals(input.path("task").path("taskRef").asText()))
      throw new IllegalArgumentException("ONTOLOGY_MODEL_EVIDENCE_RECEIPT_INVALID");
    JsonNode gaps = task.recipe().get("gaps");
    if (gaps == null || !gaps.isArray() || !(map.get("projectionReceipt") instanceof ObjectNode receipt)
        || !map.path("projectionReceiptSha256").isTextual()
        || !hex(sha256(CANONICAL.encodeCanonical(receipt).copyToByteArray()))
            .equals(map.path("projectionReceiptSha256").textValue())) {
      throw new IllegalArgumentException("ONTOLOGY_MODEL_EVIDENCE_RECEIPT_INVALID");
    }
    ObjectNode original = input.deepCopy();
    original.set("technicalGaps", gaps.deepCopy());
    var expected = OntologyModelEvidenceProjection.project(original);
    if (!input.equals(expected.input()) || !receipt.equals(expected.receipt()))
      throw new IllegalArgumentException("ONTOLOGY_MODEL_EVIDENCE_RECEIPT_INVALID");
    JsonNode preparation = map.path("preparationReceipt");
    if (!sameReferences(input.path("sourceUnits"), "unitRef", preparation.path("sourceUnitRefs"))
        || !sameReferences(input.path("uses"), "useRef", preparation.path("useRefs")))
      throw new IllegalArgumentException("ONTOLOGY_MODEL_EVIDENCE_RECEIPT_INVALID");
  }

  private static boolean sameReferences(JsonNode rows, String field, JsonNode declared) {
    if (!rows.isArray() || !declared.isArray()) return false;
    java.util.Set<String> actual = new java.util.HashSet<>();
    for (JsonNode row : rows) {
      JsonNode ref = row.path(field);
      if (!row.isObject() || !ref.isTextual() || ref.textValue().isBlank() || !actual.add(ref.textValue())) return false;
    }
    java.util.Set<String> expected = new java.util.HashSet<>();
    for (JsonNode ref : declared)
      if (!ref.isTextual() || ref.textValue().isBlank() || !expected.add(ref.textValue())) return false;
    return actual.equals(expected);
  }

  /** Reopens a captured R3 reference request without establishing source or runtime authority. */
  public static PreparedOntologyUseRequest reopenCapturedReferenceRequest(
      UseTaskManifest manifest, ObjectNode preparedSnapshot) {
    Objects.requireNonNull(manifest, "manifest");
    ObjectNode snapshot = Objects.requireNonNull(preparedSnapshot, "preparedSnapshot").deepCopy();
    String taskRef = snapshot.path("taskRef").asText();
    String fingerprint = snapshot.path("fingerprint").asText();
    if (!fingerprint.matches("[0-9a-f]{64}")) {
      throw new IllegalArgumentException("invalid captured reference fingerprint");
    }
    UseTaskManifest.Task task = manifest.task(taskRef);
    if (task.kind() != OntologyUseKind.REFERENCE) {
      throw new IllegalArgumentException("captured request is not a reference task");
    }
    OntologyUseJobOutcome.validatePreparedSnapshot(snapshot, taskRef, task.kind(), fingerprint);
    ObjectNode requestValue = (ObjectNode) snapshot.get("request");
    if (!requestValue.path("maxOutputBytes").isIntegralNumber()) {
      throw new IllegalArgumentException("invalid captured request output limit");
    }
    ImmutableBytes inputBytes = decodeCapturedBytes(requestValue, "untrustedInputBase64");
    ImmutableBytes schemaBytes = decodeCapturedBytes(requestValue, "outputSchemaBase64");
    JsonNode inputValue = CANONICAL.parseCanonical(inputBytes);
    JsonNode schema = CANONICAL.parseCanonical(schemaBytes);
    if (!(inputValue instanceof ObjectNode input)
        || !java.util.Set.of("ontology-use-input-v3", "ontology-use-input-v4").contains(input.path("schemaVersion").asText())
        || !"urn:sourceanalysis:ontology-reference-response-v3".equals(schema.path("$id").asText())
        || !taskRef.equals(schema.path("properties").path("taskRef").path("const").asText())) {
      throw new IllegalArgumentException("invalid captured R3 request identity");
    }
    ObjectNode expectedTask = JSON.createObjectNode();
    expectedTask.put("taskRef", taskRef);
    expectedTask.put("kind", task.kind().name());
    expectedTask.set("kindVariant", task.recipe().path("kindVariant"));
    expectedTask.put("correctionPolicy", "REPORT_ONLY");
    task.entryIds().forEach(expectedTask.putArray("entryIds")::add);
    task.useRefs().forEach(expectedTask.putArray("useRefs")::add);
    if (!expectedTask.path("kindVariant").isTextual()
        || expectedTask.path("kindVariant").asText().isBlank()
        || !OntologyUseJobOutcome.sameCanonical(expectedTask, input.get("task"))) {
      throw new IllegalArgumentException("captured reference task does not match manifest");
    }
    ObjectNode sourceMap = (ObjectNode) snapshot.get("sourceMap");
    if (!(sourceMap.get("preparationReceipt") instanceof ObjectNode receipt)) {
      throw new IllegalArgumentException("captured reference preparation receipt is missing");
    }
    OntologyUseWireContract.requireProviderCompatible(schema);
    PreparedUse packet = new PreparedUse(task, input, sourceMap, receipt);
    StructuredModelRequest request = new StructuredModelRequest(
        taskRef, task.kind().name(), requestValue.path("systemInstructions").textValue(),
        inputBytes, schemaBytes, requestValue.path("maxOutputBytes").intValue());
    return new PreparedOntologyUseRequest(packet, request, fingerprint, schema,
        (ObjectNode) snapshot.get("measurements"), (ObjectNode) snapshot.get("executionIdentity"));
  }

  private static ImmutableBytes decodeCapturedBytes(ObjectNode request, String field) {
    String encoded = request.path(field).textValue();
    byte[] bytes = Base64.getDecoder().decode(encoded);
    if (!Base64.getEncoder().encodeToString(bytes).equals(encoded)) {
      throw new IllegalArgumentException("invalid captured request base64");
    }
    return ImmutableBytes.copyOf(bytes);
  }

  /** A local request-size rejection with a bounded, defensively copied receipt. */
  public static final class CapacityExceededException extends IllegalArgumentException {
    private final ObjectNode preparationReceipt;

    private CapacityExceededException(
        String message, String gate, long maxModelInputBytes, ObjectNode measurements) {
      super(message);
      preparationReceipt = JSON.createObjectNode();
      preparationReceipt.put("schemaVersion", "ontology-use-preparation-receipt-v1");
      preparationReceipt.put("blockedAt", "CAPACITY");
      preparationReceipt.put("capacityGate", gate);
      preparationReceipt.put("maxModelInputBytes", maxModelInputBytes);
      preparationReceipt.put("maxPresentedUtf16CodeUnits", 1_048_576L);
      preparationReceipt.set("measurements", measurements.deepCopy());
    }

    public ObjectNode preparationReceipt() {
      return preparationReceipt.deepCopy();
    }
  }

  public PreparedOntologyRequest prepare(
      OntologyReadingPacket packet, FirstRoundInputs firstRoundInputs, OntologyProfile profile) {
    return prepare(packet, firstRoundInputs, profile, true);
  }

  /**
   * Builds the identical frozen request material without rejecting its measured input size.
   * Execution remains responsible for the local capacity outcome before any provider dispatch.
   */
  public PreparedOntologyRequest prepareUnbounded(
      OntologyReadingPacket packet, FirstRoundInputs firstRoundInputs, OntologyProfile profile) {
    return prepare(packet, firstRoundInputs, profile, false);
  }

  /**
   * Prepares one frozen use-first request without dispatching it to a provider.
   *
   * <p>The old packet/first-round overloads deliberately remain separate. This seam only consumes
   * the P02 material, P03 graph, and P04 typed prerequisite values already supplied by the caller.
   */
  public PreparedOntologyUseRequest prepareUse(
      UseTaskManifest manifest,
      String taskRef,
      OntologyEvidenceCorpus corpus,
      OntologyUseMaterials materials,
      OntologyUsePrerequisites prerequisites,
      OntologyProfile profile,
      ObjectNode executionIdentity) {
    Objects.requireNonNull(manifest, "manifest");
    Objects.requireNonNull(taskRef, "taskRef");
    Objects.requireNonNull(corpus, "corpus");
    Objects.requireNonNull(materials, "materials");
    Objects.requireNonNull(prerequisites, "prerequisites");
    Objects.requireNonNull(profile, "profile");
    ObjectNode frozenExecutionIdentity = Objects.requireNonNull(executionIdentity, "executionIdentity").deepCopy();
    if (frozenExecutionIdentity.isEmpty()) {
      throw new IllegalArgumentException("EXECUTION_IDENTITY_REQUIRED: provider binding is required");
    }

    PreparedUse packet =
        OntologyUseRequestAssembler.assemble(manifest, taskRef, corpus, materials, prerequisites);
    JsonNode schema = OntologySchemaFactory.forUseTask(packet.task().kind(), taskRef, packet.input());
    OntologyUseWireContract.requireProviderCompatible(schema);
    ImmutableBytes inputBytes = CANONICAL.encodeCanonical(packet.input());
    ImmutableBytes schemaBytes = CANONICAL.encodeCanonical(schema);
    UsePrompts prompts = usePrompts(packet.task().kind());
    StructuredModelRequest request =
        new StructuredModelRequest(
            taskRef,
            packet.task().kind().name(),
            prompts.instructions(),
            inputBytes,
            schemaBytes,
            outputReserve(profile.maxModelOutputBytes()));
    ObjectNode measurements = measurements(packet, request);
    enforceUseCapacity(profile, request, measurements);
    String fingerprint =
        useFingerprint(
            manifest,
            packet,
            prerequisites,
            profile,
            frozenExecutionIdentity,
            prompts,
            schema,
            request);
    return new PreparedOntologyUseRequest(
        packet, request, fingerprint, schema, measurements, frozenExecutionIdentity);
  }

  /** Builds the scoped LOCAL wire without exposing scope bookkeeping to the model. */
  public PreparedOntologyUseRequest prepareScopedLocalUse(
      UseTaskManifest manifest,
      String taskRef,
      OntologyEvidenceCorpus corpus,
      OntologyUseMaterials materials,
      OntologyProfile profile,
      ObjectNode executionIdentity,
      String scopeReceiptSha256,
      String finalTaskRefsSha256,
      OntologyUseKind readingKind,
      String modelProtocol) {
    if (manifest.task(taskRef).kind() != OntologyUseKind.LOCAL
        || (readingKind != null && readingKind != OntologyUseKind.LOCAL)
        || !"urn:sourceanalysis:ontology-local-response-v1".equals(modelProtocol)
        || scopeReceiptSha256 == null || !scopeReceiptSha256.matches("[0-9a-f]{64}")
        || finalTaskRefsSha256 == null || !finalTaskRefsSha256.matches("[0-9a-f]{64}")) {
      throw new IllegalArgumentException("invalid scoped LOCAL request binding");
    }
    ObjectNode identity = Objects.requireNonNull(executionIdentity, "executionIdentity").deepCopy();
    if (identity.isEmpty()) throw new IllegalArgumentException("EXECUTION_IDENTITY_REQUIRED");
    OntologyUsePrerequisites prerequisites = OntologyUsePrerequisites.none();
    PreparedUse assembled =
        OntologyUseRequestAssembler.assemble(manifest, taskRef, corpus, materials, prerequisites);
    ObjectNode input = assembled.input();
    java.util.Set<String> fields = new java.util.LinkedHashSet<>();
    input.fieldNames().forEachRemaining(fields::add);
    if (!fields.equals(java.util.Set.of("task", "bodyStore", "sourceUnits", "uses",
        "necessaryLinks", "technicalGaps", "selectionInventory"))) {
      throw new IllegalArgumentException("invalid scoped LOCAL input fields");
    }
    input.put("schemaVersion", "ontology-use-input-v2");
    PreparedUse packet = scopedPacket(assembled, input, assembled.sourceMap());
    input = packet.input();
    JsonNode schema = OntologySchemaFactory.forUseTask(packet.task().kind(), taskRef, input);
    OntologyUseWireContract.requireProviderCompatible(schema);
    UsePrompts prompts = usePrompts(OntologyUseKind.LOCAL);
    StructuredModelRequest request = new StructuredModelRequest(
        taskRef, OntologyUseKind.LOCAL.name(), prompts.instructions(), CANONICAL.encodeCanonical(input),
        CANONICAL.encodeCanonical(schema), outputReserve(profile.maxModelOutputBytes()));
    ObjectNode measurements = measurements(packet, request);
    enforceUseCapacity(profile, request, measurements);
    ObjectNode scope = JSON.createObjectNode();
    scope.put("scopeReceiptSha256", scopeReceiptSha256);
    scope.put("finalTaskRefsSha256", finalTaskRefsSha256);
    if (readingKind == null) scope.putNull("readingKind");
    else scope.put("readingKind", readingKind.name());
    scope.putArray("prerequisiteRuns");
    scope.put("modelProtocol", modelProtocol);
    String fingerprint = useFingerprint(manifest, packet, prerequisites, profile, identity, prompts, schema, request, scope);
    return new PreparedOntologyUseRequest(packet, request, fingerprint, schema, measurements, identity, firstLayerValidationPolicy);
  }

  /** Prepares the bounded REFERENCE v2 wire; execution and publication remain separately gated. */
  public PreparedOntologyUseRequest prepareScopedRelationUse(
      UseTaskManifest manifest, String taskRef, OntologyEvidenceCorpus corpus,
      OntologyUseMaterials materials, OntologyUsePrerequisites prerequisites, OntologyProfile profile,
      ObjectNode executionIdentity, String scopeReceiptSha256, String finalTaskRefsSha256,
      OntologyUseKind readingKind, String modelProtocol) {
    return prepareScopedRelationUse(manifest, taskRef, corpus, materials, prerequisites, profile,
        executionIdentity, scopeReceiptSha256, finalTaskRefsSha256, readingKind, modelProtocol,
        List.of());
  }

  /** Binds the supplied publication identities to the scoped relation fingerprint. */
  public PreparedOntologyUseRequest prepareScopedRelationUse(
      UseTaskManifest manifest, String taskRef, OntologyEvidenceCorpus corpus,
      OntologyUseMaterials materials, OntologyUsePrerequisites prerequisites, OntologyProfile profile,
      ObjectNode executionIdentity, String scopeReceiptSha256, String finalTaskRefsSha256,
      OntologyUseKind readingKind, String modelProtocol,
      List<OntologyRunInputs.PrerequisiteRun> prerequisiteRuns) {
    return prepareScopedRelationUse(manifest, taskRef, corpus, materials, prerequisites, profile,
        executionIdentity, scopeReceiptSha256, finalTaskRefsSha256, readingKind, modelProtocol, prerequisiteRuns, null);
  }

  public PreparedOntologyUseRequest prepareScopedRelationUse(
      UseTaskManifest manifest, String taskRef, OntologyEvidenceCorpus corpus,
      OntologyUseMaterials materials, OntologyUsePrerequisites prerequisites, OntologyProfile profile,
      ObjectNode executionIdentity, String scopeReceiptSha256, String finalTaskRefsSha256,
      OntologyUseKind readingKind, String modelProtocol,
      List<OntologyRunInputs.PrerequisiteRun> prerequisiteRuns,
      org.sourceanalysis.app.adapter.cli.VerifiedNativeRecordCorrectionTarget nativeTarget) {
    OntologyUseKind kind = manifest.task(taskRef).kind();
    ReferenceReadingCapability reference = kind == OntologyUseKind.REFERENCE
        ? ReferenceReadingCapability.forReferenceProtocol(modelProtocol) : null;
    boolean groupedSourceUnits =
        reference == ReferenceReadingCapability.GROUPED_SOURCE_UNITS_AND_PRIOR_CORROBORATION;
    boolean corroboration = reference != null && reference.corroborationPrompt() != null;
    boolean sourceUnits = reference != null && reference != ReferenceReadingCapability.SCOPED_ENDPOINTS;
    if ((kind != OntologyUseKind.REFERENCE && kind != OntologyUseKind.BUSINESS_BINDING)
        || (readingKind != null && readingKind != kind)
        || !(reference != null || (kind == OntologyUseKind.BUSINESS_BINDING
            && "urn:sourceanalysis:ontology-business-binding-response-v2".equals(modelProtocol)))
        || scopeReceiptSha256 == null || !scopeReceiptSha256.matches("[0-9a-f]{64}")
        || finalTaskRefsSha256 == null || !finalTaskRefsSha256.matches("[0-9a-f]{64}")) {
      throw new IllegalArgumentException("invalid scoped relation v2 request binding");
    }
    if (prerequisiteRuns == null || prerequisiteRuns.stream().anyMatch(Objects::isNull)) {
      throw new IllegalArgumentException("invalid scoped relation prerequisite runs");
    }
    List<OntologyRunInputs.PrerequisiteRun> frozenRuns = List.copyOf(prerequisiteRuns);
    String priorKey = null;
    for (OntologyRunInputs.PrerequisiteRun prerequisite : frozenRuns) {
      String key = prerequisite.referenceKey();
      if ((priorKey != null && priorKey.compareTo(key) >= 0)
          || !manifest.sourceKey().equals(prerequisite.sourceKey())
          || !manifest.canonicalSha256().equals(prerequisite.useManifestSha256())) {
        throw new IllegalArgumentException("invalid scoped relation prerequisite identity");
      }
      priorKey = key;
    }
    ObjectNode identity = Objects.requireNonNull(executionIdentity, "executionIdentity").deepCopy();
    if (identity.isEmpty()) throw new IllegalArgumentException("EXECUTION_IDENTITY_REQUIRED");
    PreparedUse assembled = OntologyUseRequestAssembler.assembleScopedReference(
        manifest, taskRef, corpus, materials, prerequisites);
    ObjectNode input = assembled.input();
    if (nativeTarget != null && nativeTarget.correctionFeedback() != null) {
      if (!groupedSourceUnits || !taskRef.equals(nativeTarget.taskRef()))
        throw new IllegalArgumentException("invalid authenticated correction feedback");
      input.set("correctionFeedback", nativeTarget.correctionFeedback());
    }
    ObjectNode taskSourceMap = assembled.sourceMap();
    input.put("schemaVersion", groupedSourceUnits ? "ontology-use-input-v4" : sourceUnits ? "ontology-use-input-v3" : "ontology-use-input-v2");
    if (sourceUnits) OntologyUseRequestAssembler.issueReferenceEvidenceUnits(input, taskSourceMap, taskRef);
    if (groupedSourceUnits) OntologyUseRequestAssembler.groupReferenceEvidenceByBody(input);
    if (corroboration) OntologyUseRequestAssembler.issuePriorCorroboration(taskSourceMap, prerequisites, taskRef,
        groupedSourceUnits ? "ontology-reference-prior-corroboration-v2" : "ontology-reference-prior-corroboration-v1");
    PreparedUse packet = scopedPacket(assembled, input, taskSourceMap);
    input = packet.input();
    JsonNode schema = OntologySchemaFactory.forUseTask(kind, taskRef, input);
    OntologyUseWireContract.requireProviderCompatible(schema);
    UsePrompts prompts = reference == null ? scopedRelationBindingPrompts() : switch (reference) {
      case SCOPED_ENDPOINTS -> scopedEndpointReferencePrompts();
      case SOURCE_UNITS -> sourceUnitReferencePrompts();
      case PRIOR_CORROBORATION, GROUPED_SOURCE_UNITS_AND_PRIOR_CORROBORATION ->
          referenceCorroborationPrompts(reference);
    };
    if (nativeTarget != null && nativeTarget.correctionFeedback() != null)
      prompts = new UsePrompts(prompts.common(), prompts.current(), prompts.output() + "\n\n"
          + resource("prompts/evidence-ontology/use-first-v3/reference-corroboration-v2-feedback.zh.txt"));
    StructuredModelRequest request = new StructuredModelRequest(taskRef, kind.name(),
        prompts.instructions(), CANONICAL.encodeCanonical(input), CANONICAL.encodeCanonical(schema),
        outputReserve(profile.maxModelOutputBytes()));
    ObjectNode measurements = measurements(packet, request);
    enforceUseCapacity(profile, request, measurements);
    ObjectNode scope = JSON.createObjectNode();
    scope.put("scopeReceiptSha256", scopeReceiptSha256);
    scope.put("finalTaskRefsSha256", finalTaskRefsSha256);
    if (readingKind == null) scope.putNull("readingKind");
    else scope.put("readingKind", readingKind.name());
    scope.set("prerequisiteRuns", OntologyRuntimeCodec.prerequisiteRunsToJson(frozenRuns));
    scope.put("modelProtocol", modelProtocol);
    String fingerprint = useFingerprint(manifest, packet, prerequisites, profile, identity, prompts, schema, request, scope);
    return new PreparedOntologyUseRequest(packet, request, fingerprint, schema, measurements, identity, firstLayerValidationPolicy);
  }

  /** Binds a relation result to the actual supplied frozen inputs and prepared request. */
  public void requireScopedRelationResultBinding(
      UseTaskManifest manifest, OntologyUseJobOutcome outcome, PreparedOntologyUseRequest prepared,
      OntologyEvidenceCorpus corpus, OntologyUseMaterials materials,
      OntologyUsePrerequisites prerequisites, OntologyProfile profile, String scopeReceiptSha256,
      String finalTaskRefsSha256, OntologyUseKind readingKind, String modelProtocol,
      List<OntologyRunInputs.PrerequisiteRun> prerequisiteRuns) {
    requireScopedRelationResultBinding(manifest, outcome, prepared, corpus, materials, prerequisites,
        profile, scopeReceiptSha256, finalTaskRefsSha256, readingKind, modelProtocol, prerequisiteRuns, null);
  }

  public void requireScopedRelationResultBinding(
      UseTaskManifest manifest, OntologyUseJobOutcome outcome, PreparedOntologyUseRequest prepared,
      OntologyEvidenceCorpus corpus, OntologyUseMaterials materials,
      OntologyUsePrerequisites prerequisites, OntologyProfile profile, String scopeReceiptSha256,
      String finalTaskRefsSha256, OntologyUseKind readingKind, String modelProtocol,
      List<OntologyRunInputs.PrerequisiteRun> prerequisiteRuns,
      org.sourceanalysis.app.adapter.cli.VerifiedNativeRecordCorrectionTarget nativeTarget) {
    if (manifest == null || outcome == null || prepared == null || corpus == null
        || materials == null || prerequisites == null || profile == null
        || prerequisiteRuns == null) {
      throw new IllegalArgumentException("invalid scoped relation result binding arguments");
    }
    PreparedOntologyUseRequest expected;
    try {
      expected = prepareScopedRelationUse(manifest, outcome.taskRef(), corpus, materials,
          prerequisites, profile, prepared.executionIdentity(), scopeReceiptSha256,
          finalTaskRefsSha256, readingKind, modelProtocol, prerequisiteRuns, nativeTarget);
    } catch (NullPointerException invalid) {
      throw new IllegalArgumentException("invalid scoped relation result binding arguments", invalid);
    }
    PreparedUse actualPacket = prepared.packet();
    PreparedUse expectedPacket = expected.packet();
    StructuredModelRequest actualRequest = prepared.request();
    StructuredModelRequest expectedRequest = expected.request();
    if (outcome.kind() != expectedPacket.task().kind()
        || !outcome.taskRef().equals(expectedPacket.task().taskRef())
        || !useTaskJson(actualPacket.task()).equals(useTaskJson(expectedPacket.task()))
        || !actualPacket.input().equals(expectedPacket.input())
        || !actualPacket.sourceMap().equals(expectedPacket.sourceMap())
        || !actualPacket.organizationReceipt().equals(expectedPacket.organizationReceipt())
        || !actualRequest.taskId().equals(expectedRequest.taskId())
        || !actualRequest.taskKind().equals(expectedRequest.taskKind())
        || !actualRequest.systemInstructions().equals(expectedRequest.systemInstructions())
        || !Arrays.equals(actualRequest.untrustedInputJson().copyToByteArray(),
            expectedRequest.untrustedInputJson().copyToByteArray())
        || !Arrays.equals(actualRequest.outputJsonSchema().copyToByteArray(),
            expectedRequest.outputJsonSchema().copyToByteArray())
        || actualRequest.maxOutputBytes() != expectedRequest.maxOutputBytes()
        || !prepared.schema().equals(expected.schema())
        || !prepared.measurements().equals(expected.measurements())
        || !prepared.executionIdentity().equals(expected.executionIdentity())
        || !prepared.fingerprint().equals(expected.fingerprint())) {
      throw new IllegalArgumentException("invalid scoped relation prepared request");
    }
    ObjectNode identity = expected.executionIdentity();
    ObjectNode metadata = outcome.completeMetadata();
    if (!Objects.equals(metadata.get("providerBindingKey"), identity.get("providerBindingKey"))
        || !Objects.equals(metadata.get("quotaScope"), identity.get("quotaScope"))
        || !Objects.equals(metadata.get("expectedRuntimeIdentity"), identity.get("runtimeIdentity"))
        || !Objects.equals(metadata.get("requestedServiceTier"), identity.get("serviceTier"))) {
      throw new IllegalArgumentException("scoped relation outcome provider identity does not match prepared request");
    }
    if (!outcome.matches(expected)) {
      throw new IllegalArgumentException("scoped relation outcome does not match prepared request");
    }
  }

  /** Verifies the actual prepared request and outcome against the publisher's recomputed scope. */
  public void requireScopedLocalResultBinding(
      UseTaskManifest manifest, OntologyUseJobOutcome outcome, PreparedOntologyUseRequest prepared,
      OntologyProfile profile, String scopeReceiptSha256, String finalTaskRefsSha256,
      OntologyUseKind readingKind) {
    Objects.requireNonNull(manifest, "manifest");
    Objects.requireNonNull(outcome, "outcome");
    Objects.requireNonNull(prepared, "prepared");
    Objects.requireNonNull(profile, "profile");
    if ((readingKind != null && readingKind != OntologyUseKind.LOCAL)
        || scopeReceiptSha256 == null || !scopeReceiptSha256.matches("[0-9a-f]{64}")
        || finalTaskRefsSha256 == null || !finalTaskRefsSha256.matches("[0-9a-f]{64}")) {
      throw new IllegalArgumentException("invalid scoped LOCAL result scope");
    }
    PreparedUse packet = prepared.packet();
    requireScopedProjection(packet);
    UseTaskManifest.Task task = manifest.task(outcome.taskRef());
    ObjectNode input = packet.input();
    java.util.Set<String> fields = new java.util.LinkedHashSet<>();
    input.fieldNames().forEachRemaining(fields::add);
    StructuredModelRequest request = prepared.request();
    UsePrompts prompts = usePrompts(OntologyUseKind.LOCAL);
    JsonNode schema = OntologySchemaFactory.forUseTask(OntologyUseKind.LOCAL, task.taskRef(), input);
    OntologyUseWireContract.requireProviderCompatible(schema);
    ObjectNode identity = prepared.executionIdentity();
    ObjectNode visibleTask = JSON.createObjectNode();
    visibleTask.put("taskRef", task.taskRef());
    visibleTask.put("kind", OntologyUseKind.LOCAL.name());
    ArrayNode entryIds = visibleTask.putArray("entryIds");
    task.entryIds().forEach(entryIds::add);
    ArrayNode useRefs = visibleTask.putArray("useRefs");
    task.useRefs().forEach(useRefs::add);
    if (task.kind() != OntologyUseKind.LOCAL || outcome.kind() != OntologyUseKind.LOCAL
        || !useTaskJson(task).equals(useTaskJson(packet.task()))
        || !fields.equals(java.util.Set.of("schemaVersion", "task", "bodyStore", "sourceUnits", "uses",
            "necessaryLinks", "technicalGaps", "selectionInventory"))
        || !"ontology-use-input-v2".equals(input.path("schemaVersion").textValue())
        || !visibleTask.equals(input.get("task"))
        || !task.taskRef().equals(request.taskId())
        || !OntologyUseKind.LOCAL.name().equals(request.taskKind())
        || !prompts.instructions().equals(request.systemInstructions())
        || !Arrays.equals(CANONICAL.encodeCanonical(input).copyToByteArray(), request.untrustedInputJson().copyToByteArray())
        || !schema.equals(prepared.schema())
        || !Arrays.equals(CANONICAL.encodeCanonical(schema).copyToByteArray(), request.outputJsonSchema().copyToByteArray())
        || request.maxOutputBytes() != outputReserve(profile.maxModelOutputBytes())
        || identity.isEmpty()) {
      throw new IllegalArgumentException("invalid scoped LOCAL prepared request");
    }
    enforceUseCapacity(profile, request, measurements(packet, request));
    ObjectNode scope = JSON.createObjectNode();
    scope.put("scopeReceiptSha256", scopeReceiptSha256);
    scope.put("finalTaskRefsSha256", finalTaskRefsSha256);
    if (readingKind == null) scope.putNull("readingKind"); else scope.put("readingKind", readingKind.name());
    scope.putArray("prerequisiteRuns");
    scope.put("modelProtocol", "urn:sourceanalysis:ontology-local-response-v1");
    String fingerprint = useFingerprint(manifest, packet, OntologyUsePrerequisites.none(), profile,
        identity, prompts, schema, request, scope);
    ObjectNode metadata = outcome.completeMetadata();
    if (!Objects.equals(metadata.get("providerBindingKey"), identity.get("providerBindingKey"))
        || !Objects.equals(metadata.get("quotaScope"), identity.get("quotaScope"))
        || !Objects.equals(metadata.get("expectedRuntimeIdentity"), identity.get("runtimeIdentity"))
        || !Objects.equals(metadata.get("requestedServiceTier"), identity.get("serviceTier"))) {
      throw new IllegalArgumentException("scoped LOCAL outcome provider identity does not match prepared request");
    }
    if (!fingerprint.equals(prepared.fingerprint()) || !outcome.matches(prepared)) {
      throw new IllegalArgumentException("scoped LOCAL outcome does not match prepared request");
    }
  }

  /** Builds the scoped COMPUTATION wire without exposing scope bookkeeping to the model. */
  public PreparedOntologyUseRequest prepareScopedComputationUse(
      UseTaskManifest manifest,
      String taskRef,
      OntologyEvidenceCorpus corpus,
      OntologyUseMaterials materials,
      OntologyProfile profile,
      ObjectNode executionIdentity,
      String scopeReceiptSha256,
      String finalTaskRefsSha256,
      OntologyUseKind readingKind,
      String modelProtocol) {
    if (!manifest.task(taskRef).dependencyTaskRefs().isEmpty()
        || manifest.task(taskRef).kind() != OntologyUseKind.COMPUTATION
        || (readingKind != null && readingKind != OntologyUseKind.COMPUTATION)
        || !"urn:sourceanalysis:ontology-computation-response-v1".equals(modelProtocol)
        || scopeReceiptSha256 == null || !scopeReceiptSha256.matches("[0-9a-f]{64}")
        || finalTaskRefsSha256 == null || !finalTaskRefsSha256.matches("[0-9a-f]{64}")) {
      throw new IllegalArgumentException("invalid scoped COMPUTATION request binding");
    }
    ObjectNode identity = Objects.requireNonNull(executionIdentity, "executionIdentity").deepCopy();
    if (identity.isEmpty()) throw new IllegalArgumentException("EXECUTION_IDENTITY_REQUIRED");
    OntologyUsePrerequisites prerequisites = OntologyUsePrerequisites.none();
    PreparedUse assembled =
        OntologyUseRequestAssembler.assemble(manifest, taskRef, corpus, materials, prerequisites);
    ObjectNode input = assembled.input();
    java.util.Set<String> fields = new java.util.LinkedHashSet<>();
    input.fieldNames().forEachRemaining(fields::add);
    if (!scopedComputationFields(fields, false)) {
      throw new IllegalArgumentException("invalid scoped COMPUTATION input fields");
    }
    input.put("schemaVersion", "ontology-use-input-v2");
    PreparedUse packet = scopedPacket(assembled, input, assembled.sourceMap());
    input = packet.input();
    JsonNode schema = OntologySchemaFactory.forUseTask(packet.task().kind(), taskRef, input);
    OntologyUseWireContract.requireProviderCompatible(schema);
    UsePrompts prompts = usePrompts(OntologyUseKind.COMPUTATION);
    StructuredModelRequest request = new StructuredModelRequest(
        taskRef, OntologyUseKind.COMPUTATION.name(), prompts.instructions(), CANONICAL.encodeCanonical(input),
        CANONICAL.encodeCanonical(schema), outputReserve(profile.maxModelOutputBytes()));
    ObjectNode measurements = measurements(packet, request);
    enforceUseCapacity(profile, request, measurements);
    ObjectNode scope = JSON.createObjectNode();
    scope.put("scopeReceiptSha256", scopeReceiptSha256);
    scope.put("finalTaskRefsSha256", finalTaskRefsSha256);
    if (readingKind == null) scope.putNull("readingKind");
    else scope.put("readingKind", readingKind.name());
    scope.putArray("prerequisiteRuns");
    scope.put("modelProtocol", modelProtocol);
    String fingerprint = useFingerprint(manifest, packet, prerequisites, profile, identity, prompts, schema, request, scope);
    return new PreparedOntologyUseRequest(packet, request, fingerprint, schema, measurements, identity, firstLayerValidationPolicy);
  }

  /** Verifies the actual prepared request and outcome against the publisher's recomputed scope. */
  public void requireScopedComputationResultBinding(
      UseTaskManifest manifest, OntologyUseJobOutcome outcome, PreparedOntologyUseRequest prepared,
      OntologyProfile profile, String scopeReceiptSha256, String finalTaskRefsSha256,
      OntologyUseKind readingKind) {
    Objects.requireNonNull(manifest, "manifest");
    Objects.requireNonNull(outcome, "outcome");
    Objects.requireNonNull(prepared, "prepared");
    Objects.requireNonNull(profile, "profile");
    if ((readingKind != null && readingKind != OntologyUseKind.COMPUTATION)
        || scopeReceiptSha256 == null || !scopeReceiptSha256.matches("[0-9a-f]{64}")
        || finalTaskRefsSha256 == null || !finalTaskRefsSha256.matches("[0-9a-f]{64}")) {
      throw new IllegalArgumentException("invalid scoped COMPUTATION result scope");
    }
    PreparedUse packet = prepared.packet();
    requireScopedProjection(packet);
    UseTaskManifest.Task task = manifest.task(outcome.taskRef());
    ObjectNode input = packet.input();
    java.util.Set<String> fields = new java.util.LinkedHashSet<>();
    input.fieldNames().forEachRemaining(fields::add);
    StructuredModelRequest request = prepared.request();
    UsePrompts prompts = usePrompts(OntologyUseKind.COMPUTATION);
    JsonNode schema = OntologySchemaFactory.forUseTask(OntologyUseKind.COMPUTATION, task.taskRef(), input);
    OntologyUseWireContract.requireProviderCompatible(schema);
    ObjectNode identity = prepared.executionIdentity();
    ObjectNode visibleTask = JSON.createObjectNode();
    visibleTask.put("taskRef", task.taskRef());
    visibleTask.put("kind", OntologyUseKind.COMPUTATION.name());
    visibleTask.put("kindVariant", task.recipe().path("kindVariant").asText());
    ArrayNode entryIds = visibleTask.putArray("entryIds");
    task.entryIds().forEach(entryIds::add);
    ArrayNode useRefs = visibleTask.putArray("useRefs");
    task.useRefs().forEach(useRefs::add);
    if (!task.dependencyTaskRefs().isEmpty() || task.kind() != OntologyUseKind.COMPUTATION || outcome.kind() != OntologyUseKind.COMPUTATION
        || !useTaskJson(task).equals(useTaskJson(packet.task()))
        || !scopedComputationFields(fields, true)
        || !"ontology-use-input-v2".equals(input.path("schemaVersion").textValue())
        || !visibleTask.equals(input.get("task"))
        || !task.taskRef().equals(request.taskId())
        || !OntologyUseKind.COMPUTATION.name().equals(request.taskKind())
        || !prompts.instructions().equals(request.systemInstructions())
        || !Arrays.equals(CANONICAL.encodeCanonical(input).copyToByteArray(), request.untrustedInputJson().copyToByteArray())
        || !schema.equals(prepared.schema())
        || !Arrays.equals(CANONICAL.encodeCanonical(schema).copyToByteArray(), request.outputJsonSchema().copyToByteArray())
        || request.maxOutputBytes() != outputReserve(profile.maxModelOutputBytes())
        || identity.isEmpty()) {
      throw new IllegalArgumentException("invalid scoped COMPUTATION prepared request");
    }
    enforceUseCapacity(profile, request, measurements(packet, request));
    ObjectNode scope = JSON.createObjectNode();
    scope.put("scopeReceiptSha256", scopeReceiptSha256);
    scope.put("finalTaskRefsSha256", finalTaskRefsSha256);
    if (readingKind == null) scope.putNull("readingKind"); else scope.put("readingKind", readingKind.name());
    scope.putArray("prerequisiteRuns");
    scope.put("modelProtocol", "urn:sourceanalysis:ontology-computation-response-v1");
    String fingerprint = useFingerprint(manifest, packet, OntologyUsePrerequisites.none(), profile,
        identity, prompts, schema, request, scope);
    ObjectNode metadata = outcome.completeMetadata();
    if (!Objects.equals(metadata.get("providerBindingKey"), identity.get("providerBindingKey"))
        || !Objects.equals(metadata.get("quotaScope"), identity.get("quotaScope"))
        || !Objects.equals(metadata.get("expectedRuntimeIdentity"), identity.get("runtimeIdentity"))
        || !Objects.equals(metadata.get("requestedServiceTier"), identity.get("serviceTier"))) {
      throw new IllegalArgumentException("scoped COMPUTATION outcome provider identity does not match prepared request");
    }
    if (!fingerprint.equals(prepared.fingerprint()) || !outcome.matches(prepared)) {
      throw new IllegalArgumentException("scoped COMPUTATION outcome does not match prepared request");
    }
  }

  private static boolean scopedComputationFields(java.util.Set<String> fields, boolean versioned) {
    java.util.Set<String> required = new java.util.HashSet<>(java.util.Set.of(
        "task", "bodyStore", "sourceUnits", "uses", "necessaryLinks", "technicalGaps",
        "queryCandidates", "methodCandidates", "calleeCandidates"));
    if (versioned) required.add("schemaVersion");
    java.util.Set<String> actual = new java.util.HashSet<>(fields);
    actual.remove("selectionInventory");
    return actual.equals(required);
  }

  private PreparedOntologyRequest prepare(
      OntologyReadingPacket packet,
      FirstRoundInputs firstRoundInputs,
      OntologyProfile profile,
      boolean enforceInputCapacity) {
    Objects.requireNonNull(packet, "packet");
    Objects.requireNonNull(firstRoundInputs, "firstRoundInputs");
    Objects.requireNonNull(profile, "profile");

    JsonNode priors = validateAndCopyPriors(packet, firstRoundInputs);
    PriorReferenceCatalog priorCatalog = PriorReferenceCatalog.from(firstRoundInputs);
    ObjectNode input = packet.input();
    if ("ENTRY_PAIR".equals(packet.taskKind())) {
      input.set("firstRoundResults", priors);
      input.set("priorReferenceCatalog", priorCatalog.toJson());
    }

    JsonNode schemaNode =
        OntologySchemaFactory.forTask(
            packet.taskRef(),
            packet.materialRefs(),
            packet.useRefs(),
            packet.locationRefs(),
            packet.declarationRefs(),
            firstRoundInputs);
    ImmutableBytes inputBytes = CANONICAL.encodeCanonical(input);
    ImmutableBytes schemaBytes = CANONICAL.encodeCanonical(schemaNode);
    int outputReserve = outputReserve(profile.maxModelOutputBytes());
    String instructions = instructions(packet.taskKind());
    StructuredModelRequest request =
        new StructuredModelRequest(
            packet.taskRef(),
            packet.taskKind(),
            instructions,
            inputBytes,
            schemaBytes,
            outputReserve);

    long visibleBytes = request.presentedUtf8Bytes();
    if (enforceInputCapacity && visibleBytes > profile.maxModelInputBytes()) {
      throw new IllegalArgumentException(
          "ONTOLOGY_REQUEST_CAPACITY_EXCEEDED: visible request is "
              + visibleBytes
              + " bytes but limit is "
              + profile.maxModelInputBytes());
    }
    String fingerprint = fingerprint(packet, profile, input, instructions, schemaBytes);
    return new PreparedOntologyRequest(
        packet,
        request,
        fingerprint,
        inputBytes.size(),
        schemaBytes.size(),
        instructions.getBytes(StandardCharsets.UTF_8).length,
        visibleBytes,
        outputReserve);
  }

  private JsonNode validateAndCopyPriors(OntologyReadingPacket packet, FirstRoundInputs inputs) {
    boolean pair = "ENTRY_PAIR".equals(packet.taskKind());
    if (!pair) {
      if (inputs.isPair()) {
        throw new IllegalArgumentException("SINGLE_ENTRY tasks forbid first-round priors");
      }
      return inputs.toJson().deepCopy();
    }
    if (!inputs.isPair()) {
      throw new IllegalArgumentException(
          "ENTRY_PAIR tasks require exactly two first-round results");
    }
    Objects.requireNonNull(inputs.leftResponse(), "left first-round response");
    Objects.requireNonNull(inputs.rightResponse(), "right first-round response");
    JsonNode serialized = inputs.toJson();
    if (!serialized.isArray() || serialized.size() != 2) {
      throw new IllegalArgumentException(
          "ENTRY_PAIR tasks require exactly two complete first-round results");
    }
    for (JsonNode result : serialized) {
      if (!result.isObject()) {
        throw new IllegalArgumentException("first-round results must retain full JSON objects");
      }
    }
    return serialized.deepCopy();
  }

  private String instructions(String taskKind) {
    String taskPrompt =
        switch (taskKind) {
          case "SINGLE_ENTRY" -> resource("prompts/evidence-ontology/single-entry.zh.txt");
          case "ENTRY_PAIR" -> resource("prompts/evidence-ontology/entry-pair.zh.txt");
          default ->
              throw new IllegalArgumentException("unsupported ontology task kind: " + taskKind);
        };
    return resource("prompts/evidence-ontology/common.zh.txt")
        + "\n\n"
        + taskPrompt
        + "\n\n"
        + resource("prompts/evidence-ontology/output-contract.zh.txt")
        + "\n\nThe response contract is supplied in the outputSchema request field.";
  }

  private UsePrompts usePrompts(OntologyUseKind kind) {
    String common = resource("prompts/evidence-ontology/use-first-v1/common.zh.txt");
    String current =
        switch (kind) {
          case LOCAL -> resource("prompts/evidence-ontology/use-first-v1/local.zh.txt");
          case REFERENCE -> resource("prompts/evidence-ontology/use-first-v1/reference.zh.txt");
          case COMPUTATION -> resource("prompts/evidence-ontology/use-first-v1/computation.zh.txt");
          case BUSINESS_BINDING ->
              resource("prompts/evidence-ontology/use-first-v1/business-binding.zh.txt");
        };
    String output = resource("prompts/evidence-ontology/use-first-v1/output-contract.zh.txt");
    return new UsePrompts(common, current, output);
  }

  private UsePrompts scopedEndpointReferencePrompts() {
    return new UsePrompts(resource("prompts/evidence-ontology/use-first-v1/common.zh.txt"),
        resource("prompts/evidence-ontology/use-first-v2/reference.zh.txt"),
        resource("prompts/evidence-ontology/use-first-v2/output-contract.zh.txt"));
  }

  private UsePrompts sourceUnitReferencePrompts() {
    return new UsePrompts(resource("prompts/evidence-ontology/use-first-v1/common.zh.txt"),
        resource("prompts/evidence-ontology/use-first-v3/reference.zh.txt"),
        resource("prompts/evidence-ontology/use-first-v3/output-contract.zh.txt"));
  }

  private UsePrompts referenceCorroborationPrompts(ReferenceReadingCapability capability) {
    return new UsePrompts(
        resource("prompts/evidence-ontology/use-first-v1/common.zh.txt"),
        resource("prompts/evidence-ontology/" + capability.corroborationPrompt()),
        resource("prompts/evidence-ontology/use-first-v3/output-contract.zh.txt"));
  }

  private UsePrompts scopedRelationBindingPrompts() {
    return new UsePrompts(resource("prompts/evidence-ontology/use-first-v1/common.zh.txt"),
        resource("prompts/evidence-ontology/use-first-v2/business-binding.zh.txt"),
        resource("prompts/evidence-ontology/use-first-v2/output-contract.zh.txt"));
  }

  private ObjectNode measurements(PreparedUse packet, StructuredModelRequest request) {
    ObjectNode result = JSON.createObjectNode();
    ObjectNode input = packet.input();
    ArrayNode bodyStore = input.withArray("bodyStore");
    long sourceTextBytes = 0;
    for (JsonNode body : bodyStore) {
      sourceTextBytes =
          Math.addExact(sourceTextBytes, body.path("text").asText().getBytes(StandardCharsets.UTF_8).length);
    }
    long localPrerequisites = 0;
    long referenceComputationPrerequisites = 0;
    JsonNode prerequisiteValues = input.get("taskPrerequisites");
    long taskPrerequisitesBytes = 0;
    if (prerequisiteValues != null && prerequisiteValues.isArray()) {
      taskPrerequisitesBytes = CANONICAL.encodeCanonical(prerequisiteValues).size();
      for (JsonNode value : prerequisiteValues) {
        long bytes = CANONICAL.encodeCanonical(value).size();
        if (OntologyUseKind.LOCAL.name().equals(value.path("kind").asText())) {
          localPrerequisites = Math.addExact(localPrerequisites, bytes);
        } else if (OntologyUseKind.REFERENCE.name().equals(value.path("kind").asText())
            || OntologyUseKind.COMPUTATION.name().equals(value.path("kind").asText())) {
          referenceComputationPrerequisites = Math.addExact(referenceComputationPrerequisites, bytes);
        }
      }
    }
    long presentedPromptBytes = request.presentedPrompt().getBytes(StandardCharsets.UTF_8).length;
    long providerWrapperBytes =
        presentedPromptBytes
            - request.systemInstructions().getBytes(StandardCharsets.UTF_8).length
            - request.untrustedInputJson().size();
    if (providerWrapperBytes < 0) {
      throw new IllegalStateException("presented request wrapper measurement is invalid");
    }
    result.put("inputJsonUtf8Bytes", request.untrustedInputJson().size());
    result.put("outputSchemaUtf8Bytes", request.outputJsonSchema().size());
    result.put("instructionsUtf8Bytes", request.systemInstructions().getBytes(StandardCharsets.UTF_8).length);
    result.put("sourceTextUtf8Bytes", sourceTextBytes);
    long bodyStoreBytes = CANONICAL.encodeCanonical(bodyStore).size();
    long privateOrganizationReceiptBytes = CANONICAL.encodeCanonical(packet.organizationReceipt()).size();
    long modelOrganizationBytes = request.untrustedInputJson().size() - bodyStoreBytes - taskPrerequisitesBytes;
    if (modelOrganizationBytes < 0) {
      throw new IllegalStateException("model organization measurement is invalid");
    }
    result.put("bodyStoreJsonUtf8Bytes", bodyStoreBytes);
    result.put("taskPrerequisitesJsonUtf8Bytes", taskPrerequisitesBytes);
    result.put("modelOrganizationJsonUtf8Bytes", modelOrganizationBytes);
    result.put("privateOrganizationReceiptUtf8Bytes", privateOrganizationReceiptBytes);
    result.put("organizationReceiptUtf8Bytes", privateOrganizationReceiptBytes);
    result.put("priorLocalJsonUtf8Bytes", localPrerequisites);
    result.put("priorReferenceComputationJsonUtf8Bytes", referenceComputationPrerequisites);
    result.put("providerWrapperUtf8Bytes", providerWrapperBytes);
    result.put("presentedUtf8Bytes", request.presentedUtf8Bytes());
    result.put("presentedUtf16CodeUnits", request.presentedPrompt().length());
    return result;
  }

  private void enforceUseCapacity(
      OntologyProfile profile, StructuredModelRequest request, ObjectNode measurements) {
    long visible = request.presentedUtf8Bytes();
    long presentedUtf16 = measurements.path("presentedUtf16CodeUnits").asLong(-1);
    if (visible > profile.maxModelInputBytes()) {
      throw new CapacityExceededException(
          "ONTOLOGY_USE_REQUEST_CAPACITY_EXCEEDED: visible request is "
              + visible
              + " bytes but profile limit is "
              + profile.maxModelInputBytes(),
          "CONFIGURED_INPUT_BYTES", profile.maxModelInputBytes(), measurements);
    }
    if (presentedUtf16 > 1_048_576L) {
      throw new CapacityExceededException(
          "ONTOLOGY_USE_REQUEST_CAPACITY_EXCEEDED: presented prompt exceeds 1048576 UTF-16 code units",
          "PROVIDER_INPUT_UTF16", profile.maxModelInputBytes(), measurements);
    }
  }

  private String useFingerprint(
      UseTaskManifest manifest,
      PreparedUse packet,
      OntologyUsePrerequisites prerequisites,
      OntologyProfile profile,
      ObjectNode executionIdentity,
      UsePrompts prompts,
      JsonNode schema,
      StructuredModelRequest request) {
    return useFingerprint(manifest, packet, prerequisites, profile, executionIdentity, prompts, schema, request, null);
  }

  private String useFingerprint(
      UseTaskManifest manifest, PreparedUse packet, OntologyUsePrerequisites prerequisites,
      OntologyProfile profile, ObjectNode executionIdentity, UsePrompts prompts,
      JsonNode schema, StructuredModelRequest request, ObjectNode scope) {
    ObjectNode value = JSON.createObjectNode();
    value.put("fingerprintDomain", scope == null ? "ontology-use-request-fingerprint-v2" : "ontology-use-request-fingerprint-v3");
    if (scope != null) value.set("scope", scope.deepCopy());
    if (firstLayerValidationPolicy != null) {
      if (scope == null) throw new IllegalArgumentException("ONTOLOGY_FIRST_LAYER_RULE_INVALID");
      ObjectNode rules = value.putObject("firstLayerRules");
      rules.put("materialProjection", FIRST_LAYER_MATERIAL_V2);
      rules.put("validationPolicy", firstLayerValidationPolicy);
    }
    value.put("manifestCanonicalSha256", manifest.canonicalSha256());
    value.set("task", useTaskJson(packet.task()));
    value.set("input", packet.input());
    value.set("sourceMap", packet.sourceMap());
    value.set("organizationReceipt", packet.organizationReceipt());
    value.set("prerequisites", prerequisites.toJson());
    ObjectNode promptValues = value.putObject("prompts");
    promptValues.put("common", prompts.common());
    promptValues.put("kind", prompts.current());
    promptValues.put("output", prompts.output());
    if (scope != null && (ReferenceReadingCapability.forReferenceProtocol(scope.path("modelProtocol").asText()) != null
        || "urn:sourceanalysis:ontology-business-binding-response-v2".equals(scope.path("modelProtocol").asText()))) {
      promptValues.put("commonSha256", hex(sha256(prompts.common().getBytes(StandardCharsets.UTF_8))));
      promptValues.put("kindSha256", hex(sha256(prompts.current().getBytes(StandardCharsets.UTF_8))));
      promptValues.put("outputSha256", hex(sha256(prompts.output().getBytes(StandardCharsets.UTF_8))));
    }
    value.set("schema", schema.deepCopy());
    value.set("profile", profileJson(profile));
    value.set("executionIdentity", executionIdentity.deepCopy());
    value.put("presentedPrompt", request.presentedPrompt());
    return hex(sha256(CANONICAL.encodeCanonical(value).copyToByteArray()));
  }

  private static ObjectNode useTaskJson(UseTaskManifest.Task task) {
    ObjectNode value = JSON.createObjectNode();
    value.put("taskRef", task.taskRef());
    value.put("kind", task.kind().name());
    ArrayNode entryIds = value.putArray("entryIds");
    task.entryIds().forEach(entryIds::add);
    ArrayNode useRefs = value.putArray("useRefs");
    task.useRefs().forEach(useRefs::add);
    ArrayNode dependencies = value.putArray("dependencyTaskRefs");
    task.dependencyTaskRefs().forEach(dependencies::add);
    value.set("recipe", task.recipe());
    return value;
  }

  private String fingerprint(
      OntologyReadingPacket packet,
      OntologyProfile profile,
      ObjectNode requestInput,
      String instructions,
      ImmutableBytes schema) {
    ObjectNode value = JSON.createObjectNode();
    value.put("taskRef", packet.taskRef());
    value.put("taskKind", packet.taskKind());
    ArrayNode entries = value.putArray("entryIds");
    packet.entryIds().forEach(entries::add);
    value.set("packetInput", requestInput.deepCopy());
    value.set("packetSourceMap", packet.sourceMap());
    value.put("instructions", instructions);
    value.put("outputSchema", new String(schema.copyToByteArray(), StandardCharsets.UTF_8));
    value.set("profile", profileJson(profile));
    return hex(sha256(CANONICAL.encodeCanonical(value).copyToByteArray()));
  }

  private ObjectNode profileJson(OntologyProfile profile) {
    ObjectNode value = JSON.createObjectNode();
    putSorted(value.putArray("excludedMethodKeys"), profile.excludedMethodKeys());
    value.put("excludeConstructors", profile.excludeConstructors());
    putSorted(value.putArray("excludedPathFragments"), profile.excludedPathFragments());
    value.put("ratioNumerator", profile.ratioNumerator());
    value.put("ratioDenominator", profile.ratioDenominator());
    value.put("minimumCommonFeatures", profile.minimumCommonFeatures());
    value.put("maxSpecificFrequency", profile.maxSpecificFrequency());
    value.put("maxModelInputBytes", profile.maxModelInputBytes());
    value.put("maxModelOutputBytes", profile.maxModelOutputBytes());
    putSorted(value.putArray("specificMethodPathFragments"), profile.specificMethodPathFragments());
    return value;
  }

  private static void putSorted(ArrayNode target, Iterable<String> values) {
    List<String> sorted = new ArrayList<>();
    values.forEach(sorted::add);
    sorted.sort(Comparator.naturalOrder());
    sorted.forEach(target::add);
  }

  private static int outputReserve(long maximum) {
    if (maximum > Integer.MAX_VALUE) {
      throw new IllegalArgumentException(
          "maxModelOutputBytes exceeds StructuredModelRequest capacity");
    }
    return (int) maximum;
  }

  public static String feedbackPromptSha256() {
    return java.util.HexFormat.of().formatHex(sha256(resource(
        "prompts/evidence-ontology/use-first-v3/reference-corroboration-v2-feedback.zh.txt")
        .getBytes(StandardCharsets.UTF_8)));
  }

  private static String resource(String name) {
    try (InputStream stream =
        OntologyRequestFactory.class.getClassLoader().getResourceAsStream(name)) {
      if (stream == null) {
        throw new IllegalStateException("missing required ontology prompt resource: " + name);
      }
      return new String(stream.readAllBytes(), StandardCharsets.UTF_8);
    } catch (IOException failure) {
      throw new IllegalStateException("cannot read ontology prompt resource: " + name, failure);
    }
  }

  private static byte[] sha256(byte[] value) {
    try {
      return MessageDigest.getInstance("SHA-256").digest(value);
    } catch (NoSuchAlgorithmException impossible) {
      throw new IllegalStateException("SHA-256 unavailable", impossible);
    }
  }

  private static String hex(byte[] value) {
    StringBuilder result = new StringBuilder(value.length * 2);
    for (byte member : value) result.append(String.format("%02x", Byte.toUnsignedInt(member)));
    return result.toString();
  }

  private record UsePrompts(String common, String current, String output) {
    String instructions() {
      return common + "\n\n" + current + "\n\n" + output;
    }
  }
}
