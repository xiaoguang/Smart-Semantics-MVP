package org.sourceanalysis.app.analysis.knowledge;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HashMap;
import java.util.HashSet;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import org.sourceanalysis.app.adapter.provider.StructuredModelRawCapture;
import org.sourceanalysis.app.analysis.inventory.VerifiedSourceTextDocument;
import org.sourceanalysis.app.analysis.inventory.VerifiedSourceTextSet;
import org.sourceanalysis.app.artifact.CanonicalJsonCodec;
import org.sourceanalysis.app.artifact.ImmutableBytes;
import org.sourceanalysis.app.runtime.SelectedSourceBasis;

/**
 * A finite, source-verified adoption package for explicitly reviewed refinement records.
 *
 * <p>The package preserves a saved model reading as lineage, but its reviewed {@code after}
 * records are the only values offered to the finite overlay. It does not infer business meaning
 * from a quote, a record name, or an unreviewed model response.
 */
public final class OntologyReviewedSupplement {
  public static final String VERSION = "ontology-reviewed-supplement-v1";

  private static final JsonNodeFactory JSON = JsonNodeFactory.instance;
  private static final CanonicalJsonCodec CANONICAL = new CanonicalJsonCodec();
  private static final Set<String> ROOT_FIELDS =
      Set.of(
          "schemaVersion",
          "baselineSha256",
          "sourceBasisKey",
          "readings",
          "rawCaptures",
          "verifiedSourceReceipts",
          "decisions",
          "businessScopes",
          "relationBindings",
          "receipt");
  private static final Set<String> RECEIPT_FIELDS =
      Set.of(
          "basisRef",
          "sourceRef",
          "quote",
          "path",
          "sha256",
          "startOffsetUtf16",
          "lengthUtf16",
          "verification",
          "sourceBasisKey");
  private static final Set<String> RAW_CAPTURE_FIELDS = Set.of("taskKey", "capture");
  private static final Set<String> RAW_CAPTURE_VALUE_FIELDS =
      Set.of(
          "schemaVersion", "status", "actualBytes", "retentionLimitBytes", "capturedUtf8Base64");
  private static final Set<String> RELATION_BINDING_FIELDS =
      Set.of("relationKey", "taskKey", "recordRefs");
  private static final Set<String> RELATION_RECORD_REF_FIELDS =
      Set.of("measures", "metrics", "rules", "effects");
  private static final Set<String> EFFECTIVE_ONLY_FIELDS =
      Set.of("verifiedSourceReceipts", "sourceBasisKey", "rejectedDecisions", "refinementMappings", "counts");
  private static final Set<String> REVIEW_RECORD_KINDS =
      Set.of("objects", "properties", "links", "measures", "metrics", "actions", "rules", "dimensions", "effects", "processes");

  private final ObjectNode verified;
  private final String baselineSha256;
  private final Map<String, ObjectNode> readingsByTaskKey;
  private final Map<String, ObjectNode> rawCapturesByTaskKey;
  private final List<String> rawCaptureTaskOrder;

  private OntologyReviewedSupplement(
      ObjectNode verified,
      String baselineSha256,
      Map<String, ObjectNode> readingsByTaskKey,
      Map<String, ObjectNode> rawCapturesByTaskKey) {
    this.verified = verified.deepCopy();
    this.baselineSha256 = baselineSha256;
    this.readingsByTaskKey = immutableCopies(readingsByTaskKey);
    this.rawCapturesByTaskKey = immutableCopies(rawCapturesByTaskKey);
    this.rawCaptureTaskOrder = rawCapturesByTaskKey.keySet().stream().sorted().toList();
  }

  /**
   * Verifies the closed review package against one exact effective baseline and the already
   * reopened frozen source texts. No filesystem or Provider access occurs here.
   */
  public static OntologyReviewedSupplement verify(
      ObjectNode wire,
      OntologyRefinementInput.EffectiveCatalog baseline,
      VerifiedSourceTextSet source) {
    return verifyInternal(wire, baseline, source, null);
  }

  /**
   * Adds the registered correction-policy lock check to the historical review contract. The
   * policy is optional only for the retained three-argument reader path.
   */
  public static OntologyReviewedSupplement verify(
      ObjectNode wire,
      OntologyRefinementInput.EffectiveCatalog baseline,
      VerifiedSourceTextSet source,
      OntologyRecordCorrectionPolicy policy) {
    return verifyInternal(
        wire,
        baseline,
        source,
        Objects.requireNonNull(policy, "record correction policy"));
  }

  private static OntologyReviewedSupplement verifyInternal(
      ObjectNode wire,
      OntologyRefinementInput.EffectiveCatalog baseline,
      VerifiedSourceTextSet source,
      OntologyRecordCorrectionPolicy policy) {
    Objects.requireNonNull(wire, "reviewed supplement");
    Objects.requireNonNull(baseline, "effective catalog baseline");
    Objects.requireNonNull(source, "verified source text set");

    ObjectNode checked = wire.deepCopy();
    requireExactFields(checked, ROOT_FIELDS, "reviewed supplement");
    if (!VERSION.equals(requiredText(checked, "schemaVersion"))) {
      throw invalid("REVIEWED_SUPPLEMENT_VERSION_INVALID");
    }
    String expectedBaselineSha = canonicalSha256(baseline.toJson());
    String declaredBaselineSha = requiredHash(checked, "baselineSha256");
    if (!expectedBaselineSha.equals(declaredBaselineSha)) {
      throw invalid("REVIEWED_SUPPLEMENT_BASELINE_MISMATCH");
    }

    String sourceBasisKey = requiredText(checked, "sourceBasisKey");
    if (!expectedSourceBasisKey(baseline, source).equals(sourceBasisKey)) {
      throw invalid("REVIEWED_SUPPLEMENT_SOURCE_BASIS_MISMATCH");
    }

    Map<String, ObjectNode> readings = readings(requiredArray(checked, "readings"));
    Map<String, ObjectNode> rawCaptures = rawCaptures(requiredArray(checked, "rawCaptures"), readings);
    Map<String, VerifiedSourceTextDocument> documents = sourceDocuments(source);
    Map<String, ObjectNode> receipts =
        receipts(requiredArray(checked, "verifiedSourceReceipts"), documents, sourceBasisKey);
    validateDecisions(
        requiredArray(checked, "decisions"), readings, receipts, policy, sourceBasisKey);
    validateBusinessScopes(requiredArray(checked, "businessScopes"));
    validateRelationBindings(requiredArray(checked, "relationBindings"));
    validateReceipt(requiredObject(checked.get("receipt"), "receipt"), declaredBaselineSha, sourceBasisKey);

    return new OntologyReviewedSupplement(checked, declaredBaselineSha, readings, rawCaptures);
  }

  /**
   * Applies the verified finite decisions through the existing overlay and reopens a typed
   * effective catalog. Original records and relation records are never changed by this method.
   */
  public OntologyRefinementInput.EffectiveCatalog apply(
      OntologyRefinementInput.EffectiveCatalog baseline) {
    Objects.requireNonNull(baseline, "effective catalog baseline");
    ObjectNode baselineWire = baseline.toJson();
    if (!baselineSha256.equals(canonicalSha256(baselineWire))) {
      throw invalid("REVIEWED_SUPPLEMENT_APPLY_BASELINE_MISMATCH");
    }

    ObjectNode overlayBaseline = baselineWire.deepCopy();
    overlayBaseline.put("sourceBasisKey", requiredText(verified, "sourceBasisKey"));
    overlayBaseline.set("verifiedSourceReceipts", verified.path("verifiedSourceReceipts").deepCopy());
    ObjectNode applied =
        OntologyRefinementOverlay.applyReviewedAdoption(
            overlayBaseline, requiredArray(verified, "decisions"));
    appendRejectedDecisionDiagnostics(applied);
    appendOriginalRawArtifacts(applied);
    retainReviewProjection(applied, baselineWire.path("decisions").size());
    for (String field : EFFECTIVE_ONLY_FIELDS) {
      if (!"rejectedDecisions".equals(field)
          && !"refinementMappings".equals(field)
          && !"counts".equals(field)) {
        applied.remove(field);
      }
    }
    return OntologyRefinementInput.EffectiveCatalog.reopen(applied);
  }

  /** Returns a defensive immutable-snapshot representation of the verified package. */
  public ObjectNode toJson() {
    return verified.deepCopy();
  }

  /**
   * Returns whether {@code candidate} is exactly one saved source draft in the named reviewed
   * reading. Callers must still apply their normal task scope and protected PATCH-field checks.
   */
  public boolean containsReadingCandidate(String readingTaskKey, ObjectNode candidate) {
    if (readingTaskKey == null || candidate == null) {
      return false;
    }
    ObjectNode reading = readingsByTaskKey.get(readingTaskKey);
    return reading != null
        && containsResponseRecord(requiredObject(reading.get("response"), "response"), candidate);
  }

  private static Map<String, ObjectNode> readings(ArrayNode values) {
    if (values.isEmpty()) {
      throw invalid("REVIEWED_SUPPLEMENT_READINGS_REQUIRED");
    }
    Map<String, ObjectNode> result = new LinkedHashMap<>();
    for (JsonNode value : values) {
      ObjectNode reading = requiredObject(value, "reviewed reading");
      OntologyRefinementInput.ReadingResult reopened =
          OntologyRefinementInput.ReadingResult.reopen(reading);
      ObjectNode saved = reopened.toJson();
      String taskKey = requiredText(saved, "taskKey");
      if (!(saved.get("response") instanceof ObjectNode)) {
        throw invalid("REVIEWED_SUPPLEMENT_READING_RESPONSE_REQUIRED");
      }
      if (result.putIfAbsent(taskKey, saved) != null) {
        throw invalid("REVIEWED_SUPPLEMENT_READING_TASK_DUPLICATE");
      }
    }
    return Map.copyOf(result);
  }

  private static Map<String, ObjectNode> rawCaptures(
      ArrayNode values, Map<String, ObjectNode> readings) {
    if (values.size() != readings.size()) {
      throw invalid("REVIEWED_SUPPLEMENT_RAW_CAPTURE_CARDINALITY_INVALID");
    }
    Map<String, ObjectNode> result = new LinkedHashMap<>();
    for (JsonNode value : values) {
      ObjectNode entry = requiredObject(value, "reviewed raw capture");
      requireExactFields(entry, RAW_CAPTURE_FIELDS, "reviewed raw capture");
      String taskKey = requiredText(entry, "taskKey");
      ObjectNode reading = readings.get(taskKey);
      if (reading == null) {
        throw invalid("REVIEWED_SUPPLEMENT_RAW_CAPTURE_READING_UNKNOWN");
      }
      ObjectNode capture = requiredObject(entry.get("capture"), "capture");
      requireExactFields(capture, RAW_CAPTURE_VALUE_FIELDS, "reviewed raw capture value");
      String rawText = completeRawCapture(capture);
      JsonNode parsed;
      try {
        parsed = CANONICAL.parseStrictJson(ImmutableBytes.copyOf(rawText.getBytes(StandardCharsets.UTF_8)));
      } catch (RuntimeException malformed) {
        throw invalid("REVIEWED_SUPPLEMENT_RAW_CAPTURE_JSON_INVALID");
      }
      if (!parsed.equals(requiredObject(reading.get("response"), "response"))) {
        throw invalid("REVIEWED_SUPPLEMENT_RAW_CAPTURE_RESPONSE_MISMATCH");
      }
      ObjectNode saved = entry.deepCopy();
      if (result.putIfAbsent(taskKey, saved) != null) {
        throw invalid("REVIEWED_SUPPLEMENT_RAW_CAPTURE_TASK_DUPLICATE");
      }
    }
    return Map.copyOf(result);
  }

  private static String completeRawCapture(ObjectNode capture) {
    if (!"ontology-raw-capture-v1".equals(requiredText(capture, "schemaVersion"))
        || !"COMPLETE".equals(requiredText(capture, "status"))) {
      throw invalid("REVIEWED_SUPPLEMENT_RAW_CAPTURE_NOT_COMPLETE");
    }
    long actualBytes = requiredNonnegativeLong(capture, "actualBytes");
    long retentionLimit = requiredNonnegativeLong(capture, "retentionLimitBytes");
    if (retentionLimit != StructuredModelRawCapture.RETENTION_LIMIT_BYTES) {
      throw invalid("REVIEWED_SUPPLEMENT_RAW_CAPTURE_RETENTION_LIMIT_INVALID");
    }
    String encoded = requiredText(capture, "capturedUtf8Base64");
    byte[] bytes;
    try {
      bytes = Base64.getDecoder().decode(encoded);
    } catch (IllegalArgumentException malformed) {
      throw invalid("REVIEWED_SUPPLEMENT_RAW_CAPTURE_BASE64_INVALID");
    }
    if (actualBytes != bytes.length || actualBytes > retentionLimit) {
      throw invalid("REVIEWED_SUPPLEMENT_RAW_CAPTURE_LENGTH_INVALID");
    }
    try {
      return StandardCharsets.UTF_8
          .newDecoder()
          .onMalformedInput(CodingErrorAction.REPORT)
          .onUnmappableCharacter(CodingErrorAction.REPORT)
          .decode(ByteBuffer.wrap(bytes))
          .toString();
    } catch (CharacterCodingException malformed) {
      throw invalid("REVIEWED_SUPPLEMENT_RAW_CAPTURE_UTF8_INVALID");
    }
  }

  private static Map<String, ObjectNode> receipts(
      ArrayNode values,
      Map<String, VerifiedSourceTextDocument> documents,
      String sourceBasisKey) {
    if (values.isEmpty()) {
      throw invalid("REVIEWED_SUPPLEMENT_SOURCE_RECEIPTS_REQUIRED");
    }
    Map<String, ObjectNode> result = new LinkedHashMap<>();
    for (JsonNode value : values) {
      ObjectNode receipt = requiredObject(value, "verified source receipt");
      requireExactFields(receipt, RECEIPT_FIELDS, "verified source receipt");
      String basisRef = requiredText(receipt, "basisRef");
      String sourceRef = requiredText(receipt, "sourceRef");
      String quote = requiredText(receipt, "quote");
      String path = requiredText(receipt, "path");
      String sha256 = requiredHash(receipt, "sha256");
      int start = requiredNonnegativeInteger(receipt, "startOffsetUtf16");
      int length = requiredNonnegativeInteger(receipt, "lengthUtf16");
      if (!sourceRef.equals(path + "#" + start)) {
        throw invalid("REVIEWED_SUPPLEMENT_SOURCE_RECEIPT_REFERENCE_INVALID");
      }
      if (length == 0
          || !"CONTINUOUS_RAW_MATCH".equals(requiredText(receipt, "verification"))
          || !sourceBasisKey.equals(requiredText(receipt, "sourceBasisKey"))) {
        throw invalid("REVIEWED_SUPPLEMENT_SOURCE_RECEIPT_INVALID");
      }
      VerifiedSourceTextDocument document = documents.get(path);
      if (document == null || !sha256.equals(document.sha256().value())) {
        throw invalid("REVIEWED_SUPPLEMENT_SOURCE_RECEIPT_DOCUMENT_MISMATCH");
      }
      String sourceText = strictUtf8(document.rawUtf8().copyToByteArray());
      if (start > sourceText.length()
          || length > sourceText.length() - start
          || !quote.equals(sourceText.substring(start, start + length))) {
        throw invalid("REVIEWED_SUPPLEMENT_SOURCE_RECEIPT_RANGE_MISMATCH");
      }
      if (result.putIfAbsent(basisRef, receipt.deepCopy()) != null) {
        throw invalid("REVIEWED_SUPPLEMENT_SOURCE_RECEIPT_BASIS_DUPLICATE");
      }
    }
    return Map.copyOf(result);
  }

  private static void validateDecisions(
      ArrayNode decisions,
      Map<String, ObjectNode> readings,
      Map<String, ObjectNode> receipts,
      OntologyRecordCorrectionPolicy policy,
      String sourceBasisKey) {
    if (decisions.isEmpty()) {
      throw invalid("REVIEWED_SUPPLEMENT_DECISIONS_REQUIRED");
    }
    Set<String> ids = new LinkedHashSet<>();
    for (JsonNode value : decisions) {
      ObjectNode decision = requiredObject(value, "reviewed decision");
      if (!"ADD_RECORD".equals(requiredText(decision, "kind"))
          || !REVIEW_RECORD_KINDS.contains(requiredText(decision, "targetKind"))
          || requiredText(decision, "targetKey").isBlank()
          || !decision.path("before").isNull()) {
        throw invalid("REVIEWED_SUPPLEMENT_DECISION_KIND_INVALID");
      }
      String decisionId = requiredText(decision, "decisionId");
      if (!ids.add(decisionId)) {
        throw invalid("REVIEWED_SUPPLEMENT_DECISION_ID_DUPLICATE");
      }
      String taskKey = requiredText(decision, "readingTaskKey");
      ObjectNode reading = readings.get(taskKey);
      if (reading == null) {
        throw invalid("REVIEWED_SUPPLEMENT_DECISION_READING_UNKNOWN");
      }
      JsonNode reviewBefore = decision.get("reviewBefore");
      if (reviewBefore == null) {
        throw invalid("REVIEWED_SUPPLEMENT_DECISION_REVIEW_BEFORE_REQUIRED");
      }
      if (reviewBefore.isNull()) {
        if (!decision.has("readingRecordPath") || !decision.path("readingRecordPath").isNull()) {
          throw invalid("REVIEWED_SUPPLEMENT_DECISION_READING_RECORD_PATH_INVALID");
        }
      } else if (reviewBefore instanceof ObjectNode reviewedRecord) {
        validateReadingRecordPath(decision, reading, reviewedRecord);
      } else {
        throw invalid("REVIEWED_SUPPLEMENT_DECISION_REVIEW_BEFORE_MISMATCH");
      }
      ObjectNode after = requiredObject(decision.get("after"), "after");
      if (!requiredText(decision, "targetKey").equals(requiredText(after, "key"))) {
        throw invalid("REVIEWED_SUPPLEMENT_DECISION_AFTER_IDENTITY_MISMATCH");
      }
      String evidenceReadingTaskKey = optionalText(decision, "evidenceReadingTaskKey");
      if (evidenceReadingTaskKey == null) {
        evidenceReadingTaskKey = taskKey;
      }
      ObjectNode evidenceReading = readings.get(evidenceReadingTaskKey);
      if (evidenceReading == null) {
        throw invalid("REVIEWED_SUPPLEMENT_DECISION_EVIDENCE_READING_UNKNOWN");
      }
      ArrayNode basisRefs = requiredArray(decision, "basisRefs");
      if (basisRefs.isEmpty()) {
        throw invalid("REVIEWED_SUPPLEMENT_DECISION_BASIS_REQUIRED");
      }
      for (JsonNode basisRef : basisRefs) {
        if (!basisRef.isTextual() || !receipts.containsKey(basisRef.textValue())) {
          throw invalid("REVIEWED_SUPPLEMENT_DECISION_BASIS_UNKNOWN");
        }
        if (!receiptBelongsToReading(receipts.get(basisRef.textValue()), evidenceReading)) {
          throw invalid("REVIEWED_SUPPLEMENT_DECISION_SOURCE_BLOCK_MISMATCH");
        }
      }
      validateReviewedCitations(after, requestInput(evidenceReading));
      ObjectNode correctionPatch =
          validateModelLocalCorrection(decision, after, reviewBefore, evidenceReading);
      if (policy != null && correctionPatch == null) {
        correctionPatch = authenticatedPatchCorrection(decision, reviewBefore, evidenceReading);
      }
      if (policy != null && reviewBefore instanceof ObjectNode original) {
        if (correctionPatch != null) {
          validatePolicyLocks(
              policy, sourceBasisKey, decision, original, correctionPatch, after);
        } else {
          List<OntologyRecordCorrectionPolicy.Target> matches =
              matchingPolicyTargets(policy, sourceBasisKey, decision, original);
          for (OntologyRecordCorrectionPolicy.Target target : matches) {
            validatePolicyAfterLocks(original, after, target);
          }
        }
      }
      requiredArray(decision, "reasons");
      if (reviewBefore instanceof ObjectNode && reviewBefore.equals(after)) {
        throw invalid("REVIEWED_SUPPLEMENT_DECISION_AFTER_NOT_REVIEWED");
      }
    }
  }

  private static void validateReadingRecordPath(
      ObjectNode decision, ObjectNode reading, ObjectNode reviewBefore) {
    JsonNode pointerNode = decision.get("readingRecordPath");
    if (!(pointerNode != null && pointerNode.isTextual())) {
      throw invalid("REVIEWED_SUPPLEMENT_DECISION_READING_RECORD_PATH_INVALID");
    }
    String pointer = pointerNode.textValue();
    if (!pointer.matches("/response/[^/]+/(?:0|[1-9][0-9]*)")) {
      throw invalid("REVIEWED_SUPPLEMENT_DECISION_READING_RECORD_PATH_INVALID");
    }
    JsonNode pointed = reading.at(pointer);
    if (!(pointed instanceof ObjectNode original)
        || !original.equals(reviewBefore)
        || !requiredText(original, "key").equals(requiredText(reviewBefore, "key"))) {
      throw invalid("REVIEWED_SUPPLEMENT_DECISION_REVIEW_BEFORE_MISMATCH");
    }
  }

  private static ObjectNode validateModelLocalCorrection(
      ObjectNode decision,
      ObjectNode after,
      JsonNode reviewBefore,
      ObjectNode correctionReading) {
    if (!(after.get("sourceFacets") instanceof ArrayNode facets)) {
      return null;
    }
    List<ObjectNode> correctionFacets = new ArrayList<>();
    for (JsonNode value : facets) {
      if (value instanceof ObjectNode facet
          && ("MODEL_LOCAL_CORRECTION".equals(optionalText(facet, "sourceKind"))
              || "MODEL_LOCAL_CORRECTION".equals(optionalText(facet, "sourceReviewState")))) {
        correctionFacets.add(facet);
      }
    }
    if (correctionFacets.isEmpty()) {
      return null;
    }
    String correctionPath = optionalText(decision, "correctionRecordPath");
    if (correctionPath == null) {
      throw invalid("REVIEWED_SUPPLEMENT_DECISION_CORRECTION_RECORD_PATH_REQUIRED");
    }
    String kind = requiredText(correctionReading, "kind");
    ObjectNode definition;
    ObjectNode correctionPatch = null;
    if ("PATCH".equals(kind)) {
      if (!(reviewBefore instanceof ObjectNode original) || !"/response/patch".equals(correctionPath)) {
        throw invalid("REVIEWED_SUPPLEMENT_DECISION_CORRECTION_RECORD_PATH_INVALID");
      }
      definition = patchDefinition(original, correctionReading);
      correctionPatch =
          requiredObject(
              correctionReading.path("response").get("patch"), "correction patch response");
    } else if ("BUILD".equals(kind)) {
      if (!correctionPath.matches("/response/[^/]+/(?:0|[1-9][0-9]*)")) {
        throw invalid("REVIEWED_SUPPLEMENT_DECISION_CORRECTION_RECORD_PATH_INVALID");
      }
      JsonNode pointed = correctionReading.at(correctionPath);
      if (!(pointed instanceof ObjectNode record)) {
        throw invalid("REVIEWED_SUPPLEMENT_DECISION_CORRECTION_RECORD_PATH_INVALID");
      }
      definition = record;
    } else {
      throw invalid("REVIEWED_SUPPLEMENT_DECISION_CORRECTION_KIND_INVALID");
    }
    for (ObjectNode facet : correctionFacets) {
      if (!(facet.get("definition") instanceof ObjectNode declared)
          || !declared.equals(definition)) {
        throw invalid("REVIEWED_SUPPLEMENT_DECISION_CORRECTION_DEFINITION_MISMATCH");
      }
    }
    var definitionFields = definition.fields();
    while (definitionFields.hasNext()) {
      Map.Entry<String, JsonNode> field = definitionFields.next();
      // The canonical record address is program-generated; business values retain model authorship.
      if (!"key".equals(field.getKey())
          && !field.getValue().equals(after.get(field.getKey()))) {
        throw invalid("REVIEWED_SUPPLEMENT_DECISION_CORRECTION_VALUE_MISMATCH");
      }
    }
    return correctionPatch;
  }

  /** Returns a mechanically bound PATCH even when the after-image has no correction facet. */
  private static ObjectNode authenticatedPatchCorrection(
      ObjectNode decision, JsonNode reviewBefore, ObjectNode correctionReading) {
    if (!(reviewBefore instanceof ObjectNode original)
        || !"/response/patch".equals(optionalText(decision, "correctionRecordPath"))
        || !"PATCH".equals(requiredText(correctionReading, "kind"))) {
      return null;
    }
    patchDefinition(original, correctionReading);
    return requiredObject(
        correctionReading.path("response").get("patch"), "correction patch response");
  }

  private static ObjectNode patchDefinition(ObjectNode reviewBefore, ObjectNode correctionReading) {
    ObjectNode input = requestInput(correctionReading);
    ObjectNode patchInput = requiredObject(input.get("patch"), "correction patch input");
    if (!requiredText(patchInput, "targetKey").equals(requiredText(reviewBefore, "key"))
        || !requiredHash(patchInput, "preimageSha256").equals(canonicalSha256(reviewBefore))) {
      throw invalid("REVIEWED_SUPPLEMENT_DECISION_CORRECTION_PATCH_IDENTITY_MISMATCH");
    }
    Set<String> allowedFields = new LinkedHashSet<>();
    for (JsonNode field : requiredArray(patchInput, "allowedFields")) {
      if (!field.isTextual() || field.textValue().isBlank() || !allowedFields.add(field.textValue())) {
        throw invalid("REVIEWED_SUPPLEMENT_DECISION_CORRECTION_PATCH_FIELDS_INVALID");
      }
    }
    ObjectNode response = requiredObject(correctionReading.get("response"), "correction response");
    ObjectNode patch = requiredObject(response.get("patch"), "correction patch response");
    if (!(patch.get("support") instanceof ArrayNode)) {
      throw invalid("REVIEWED_SUPPLEMENT_DECISION_CORRECTION_PATCH_SUPPORT_INVALID");
    }
    var fields = patch.fields();
    while (fields.hasNext()) {
      String field = fields.next().getKey();
      if (!"support".equals(field) && !allowedFields.contains(field)) {
        throw invalid("REVIEWED_SUPPLEMENT_DECISION_CORRECTION_PATCH_FIELDS_INVALID");
      }
    }
    ObjectNode definition = reviewBefore.deepCopy();
    for (String field : allowedFields) {
      JsonNode replacement = patch.get(field);
      if (replacement != null) {
        definition.set(field, replacement.deepCopy());
      }
    }
    definition.set("support", patch.get("support").deepCopy());
    return definition;
  }

  /**
   * Formal adoption must bind a model-local PATCH to one exact frozen policy target. A merely
   * similar target, or no target at all, cannot weaken a registered protected correction.
   */
  private static void validatePolicyLocks(
      OntologyRecordCorrectionPolicy policy,
      String sourceBasisKey,
      ObjectNode decision,
      ObjectNode reviewBefore,
      ObjectNode actualPatch,
      ObjectNode after) {
    OntologyRecordCorrectionPolicy.Target target =
        requiredPolicyTarget(policy, sourceBasisKey, decision, reviewBefore);
    if (!OntologyRecordCorrectionPolicy.lockedMutationPaths(
            reviewBefore, actualPatch, target.lockedFields())
        .isEmpty()) {
      throw invalid("REVIEWED_SUPPLEMENT_POLICY_LOCK_MUTATION");
    }
    validatePolicyAfterLocks(reviewBefore, after, target);
  }

  private static List<OntologyRecordCorrectionPolicy.Target> matchingPolicyTargets(
      OntologyRecordCorrectionPolicy policy,
      String sourceBasisKey,
      ObjectNode decision,
      ObjectNode reviewBefore) {
    if (!policy.sourceBasisKey().equals(sourceBasisKey)) {
      return List.of();
    }
    String originalTask = requiredText(decision, "readingTaskKey");
    String category = requiredText(decision, "targetKind");
    String originalKey = requiredText(reviewBefore, "key");
    String originalPath = optionalText(decision, "readingRecordPath");
    String preimage = canonicalSha256(reviewBefore);
    List<OntologyRecordCorrectionPolicy.Target> matches = new ArrayList<>();
    for (OntologyRecordCorrectionPolicy.Target target : policy.targets()) {
      boolean recordMatches =
          target.recordKey() == null
              ? target.recordPath().equals(originalPath)
              : target.recordKey().equals(originalKey);
      if (target.originalTaskKey().equals(originalTask)
          && target.category().equals(category)
          && recordMatches
          && target.originalPreimageSha256().equals(preimage)) {
        matches.add(target);
      }
    }
    return List.copyOf(matches);
  }

  private static OntologyRecordCorrectionPolicy.Target requiredPolicyTarget(
      OntologyRecordCorrectionPolicy policy,
      String sourceBasisKey,
      ObjectNode decision,
      ObjectNode reviewBefore) {
    if (!policy.sourceBasisKey().equals(sourceBasisKey)) {
      throw invalid("REVIEWED_SUPPLEMENT_POLICY_SOURCE_LOCK_MISMATCH");
    }
    List<OntologyRecordCorrectionPolicy.Target> matches =
        matchingPolicyTargets(policy, sourceBasisKey, decision, reviewBefore);
    if (matches.size() != 1) {
      throw invalid("REVIEWED_SUPPLEMENT_POLICY_TARGET_LOCK_MISMATCH");
    }
    return matches.get(0);
  }

  private static void validatePolicyAfterLocks(
      ObjectNode reviewBefore,
      ObjectNode after,
      OntologyRecordCorrectionPolicy.Target target) {
    if (!OntologyRecordCorrectionPolicy.lockedValueDifferencePaths(
            reviewBefore, after, target.lockedFields())
        .isEmpty()) {
      throw invalid("REVIEWED_SUPPLEMENT_POLICY_LOCK_MUTATION");
    }
  }

  private static void validateBusinessScopes(ArrayNode scopes) {
    Set<String> keys = new LinkedHashSet<>();
    for (JsonNode value : scopes) {
      ObjectNode scope = requiredObject(value, "reviewed business scope");
      String key = requiredText(scope, "key");
      if (!keys.add(key)) {
        throw invalid("REVIEWED_SUPPLEMENT_BUSINESS_SCOPE_DUPLICATE");
      }
    }
  }

  private static void validateRelationBindings(ArrayNode bindings) {
    Set<String> keys = new LinkedHashSet<>();
    for (JsonNode value : bindings) {
      ObjectNode binding = requiredObject(value, "reviewed relation binding");
      Set<String> fields = fieldNames(binding);
      if (!RELATION_BINDING_FIELDS.containsAll(fields)
          || !fields.contains("relationKey")
          || !fields.contains("recordRefs")) {
        throw invalid("REVIEWED_SUPPLEMENT_RELATION_BINDING_FIELDS_INVALID");
      }
      String relationKey = requiredText(binding, "relationKey");
      String taskKey = optionalText(binding, "taskKey");
      String identity = relationKey + "\u0000" + (taskKey == null ? "" : taskKey);
      if (!keys.add(identity)) {
        throw invalid("REVIEWED_SUPPLEMENT_RELATION_BINDING_DUPLICATE");
      }
      ObjectNode refs = requiredObject(binding.get("recordRefs"), "recordRefs");
      if (!fieldNames(refs).equals(RELATION_RECORD_REF_FIELDS)) {
        throw invalid("REVIEWED_SUPPLEMENT_RELATION_BINDING_RECORD_REFS_INVALID");
      }
      for (String category : RELATION_RECORD_REF_FIELDS) {
        Set<String> memberKeys = new HashSet<>();
        for (JsonNode member : requiredArray(refs, category)) {
          if (!member.isTextual() || member.textValue().isBlank() || !memberKeys.add(member.textValue())) {
            throw invalid("REVIEWED_SUPPLEMENT_RELATION_BINDING_MEMBER_INVALID");
          }
        }
      }
    }
  }

  private static void validateReceipt(
      ObjectNode receipt, String baselineSha256, String sourceBasisKey) {
    requiredText(receipt, "schemaVersion");
    if (receipt.has("baselineSha256")
        && !baselineSha256.equals(requiredHash(receipt, "baselineSha256"))) {
      throw invalid("REVIEWED_SUPPLEMENT_RECEIPT_BASELINE_MISMATCH");
    }
    if (receipt.has("sourceBasisKey")
        && !sourceBasisKey.equals(requiredText(receipt, "sourceBasisKey"))) {
      throw invalid("REVIEWED_SUPPLEMENT_RECEIPT_SOURCE_BASIS_MISMATCH");
    }
  }

  private void appendOriginalRawArtifacts(ObjectNode catalog) {
    ArrayNode rawArtifacts = requiredArray(catalog, "rawArtifacts");
    Set<String> identities = new LinkedHashSet<>();
    for (JsonNode value : rawArtifacts) {
      ObjectNode raw = requiredObject(value, "existing raw artifact");
      identities.add(requiredText(raw, "taskRef") + "\u0000" + requiredText(raw, "diagnostic"));
    }
    for (String taskKey : rawCaptureTaskOrder) {
      ObjectNode capture = requiredObject(rawCapturesByTaskKey.get(taskKey).get("capture"), "capture");
      String raw = completeRawCapture(capture);
      String diagnostic = "REVIEWED_SUPPLEMENT_RAW:" + sha256(raw.getBytes(StandardCharsets.UTF_8));
      if (!identities.add(taskKey + "\u0000" + diagnostic)) {
        throw invalid("REVIEWED_SUPPLEMENT_RAW_ARTIFACT_DUPLICATE");
      }
      rawArtifacts.addObject().put("taskRef", taskKey).put("diagnostic", diagnostic).put("rawBytes", raw);
    }
  }

  private static void appendRejectedDecisionDiagnostics(ObjectNode catalog) {
    JsonNode rejectedNode = catalog.get("rejectedDecisions");
    if (!(rejectedNode instanceof ArrayNode rejected)) {
      return;
    }
    ArrayNode issues = mutableArray(catalog, "issues");
    ArrayNode isolated = mutableArray(catalog, "isolated");
    for (JsonNode value : rejected) {
      ObjectNode rejection = requiredObject(value, "rejected reviewed decision");
      String reasonCode = requiredText(rejection, "reasonCode");
      ObjectNode offendingDecision = requiredObject(rejection.get("decision"), "rejected decision");
      String targetKey = requiredText(offendingDecision, "targetKey");
      String targetKind = requiredText(offendingDecision, "targetKind");
      String decisionId = requiredText(offendingDecision, "decisionId");

      ObjectNode retained = isolated.addObject();
      retained.put("key", "supplement-rejected:" + decisionId);
      retained.put("category", targetKind);
      retained.put("targetKey", targetKey);
      retained.put("reasonCode", reasonCode);
      retained.put("isolationReason", reasonCode);
      retained.set("offendingDecision", offendingDecision.deepCopy());
      copyRejectedDecisionPayload(retained, offendingDecision);

      ObjectNode issue = issues.addObject();
      issue.put("key", "supplement-issue:rejected:" + decisionId);
      issue.put("category", targetKind);
      issue.put("assessment", "NEEDS_REVIEW");
      issue.put("targetKey", targetKey);
      issue.put("reasonCode", reasonCode);
      issue.set("offendingDecision", offendingDecision.deepCopy());
      copyRejectedDecisionPayload(issue, offendingDecision);
    }
  }

  private static void copyRejectedDecisionPayload(ObjectNode target, ObjectNode decision) {
    if (decision.get("after") instanceof ObjectNode after) {
      target.set("after", after.deepCopy());
      if (after.get("operands") instanceof ArrayNode operands) {
        target.set("operands", operands.deepCopy());
      }
    }
  }

  private static ArrayNode mutableArray(ObjectNode parent, String field) {
    JsonNode value = parent.get(field);
    if (value instanceof ArrayNode values) {
      return values;
    }
    ArrayNode created = JSON.arrayNode();
    parent.set(field, created);
    return created;
  }

  private void retainReviewProjection(ObjectNode catalog, int baselineDecisionCount) {
    ObjectNode projection =
        catalog.get("projectionData") instanceof ObjectNode existing
            ? existing
            : catalog.putObject("projectionData");
    ArrayNode rejected = arrayOrEmpty(catalog, "rejectedDecisions");
    ArrayNode mappings = arrayOrEmpty(catalog, "refinementMappings");
    JsonNode accepted = catalog.path("decisions");
    for (int index = baselineDecisionCount; index < accepted.size(); index++) {
      JsonNode decision = accepted.get(index);
      if (!"ADD_RECORD".equals(decision.path("kind").asText())
          || !"links".equals(decision.path("targetKind").asText())) {
        continue;
      }
      ObjectNode mapping = mappings.addObject();
      mapping.put("decisionId", decision.path("decisionId").asText());
      mapping.put("originalTargetKind", "links");
      JsonNode originalPath = decision.get("readingRecordPath");
      if (originalPath == null || originalPath.isNull()) {
        mapping.putNull("originalResponsePath");
      } else {
        mapping.set("originalResponsePath", originalPath.deepCopy());
      }
      mapping.put("targetKind", "relations");
      mapping.put("targetKey", decision.path("targetKey").asText());
      JsonNode original = decision.get("reviewBefore");
      if (original == null || original.isNull()) {
        mapping.putNull("originalPreimageSha256");
      } else {
        mapping.put("originalPreimageSha256", canonicalSha256(original));
      }
    }
    JsonNode counts = catalog.get("counts");
    catalog.remove("rejectedDecisions");
    catalog.remove("refinementMappings");
    catalog.remove("counts");
    projection.set(
        "supplementReviewReceipt", requiredObject(verified.get("receipt"), "receipt").deepCopy());
    projection.set("supplementEvidenceIndex", verified.path("verifiedSourceReceipts").deepCopy());
    projection.set("supplementRelationBindings", verified.path("relationBindings").deepCopy());
    projection.set("supplementBusinessScopes", verified.path("businessScopes").deepCopy());
    projection.set("supplementDecisionLineage", verified.path("decisions").deepCopy());
    projection.set("supplementReadings", verified.path("readings").deepCopy());
    projection.set("supplementRejectedDecisions", rejected);
    projection.set("supplementRefinementMappings", mappings);
    if (counts != null) {
      projection.set("supplementOverlayCounts", counts.deepCopy());
    }
  }

  private static ArrayNode arrayOrEmpty(ObjectNode parent, String field) {
    JsonNode value = parent.get(field);
    return value instanceof ArrayNode values ? values.deepCopy() : JSON.arrayNode();
  }

  private static boolean containsResponseRecord(ObjectNode response, ObjectNode candidate) {
    var fields = response.fields();
    while (fields.hasNext()) {
      Map.Entry<String, JsonNode> field = fields.next();
      if (!(field.getValue() instanceof ArrayNode records)) {
        continue;
      }
      for (JsonNode record : records) {
        if (candidate.equals(record)) {
          return true;
        }
      }
    }
    return false;
  }

  private static boolean receiptBelongsToReading(ObjectNode receipt, ObjectNode reading) {
    JsonNode metadata = reading.get("metadata");
    if (!(metadata instanceof ObjectNode metadataObject)
        || !(metadataObject.get("sourceMap") instanceof ObjectNode sourceMap)
        || !(sourceMap.get("readingBlocks") instanceof ArrayNode blocks)) {
      return false;
    }
    String receiptPath = requiredText(receipt, "path");
    String receiptSha = requiredHash(receipt, "sha256");
    int receiptStart = requiredNonnegativeInteger(receipt, "startOffsetUtf16");
    int receiptLength = requiredNonnegativeInteger(receipt, "lengthUtf16");
    long receiptEnd = (long) receiptStart + receiptLength;
    ObjectNode requestInput = requestInput(reading);
    Map<String, ObjectNode> sourceBodies = sourceBodies(requestInput);
    for (JsonNode value : blocks) {
      if (!(value instanceof ObjectNode block)
          || !(block.get("sourceRange") instanceof ObjectNode range)) {
        continue;
      }
      JsonNode path = range.get("path");
      JsonNode sha = range.get("sha256");
      JsonNode start = range.get("sourceStartOffsetUtf16");
      JsonNode length = range.get("lengthUtf16");
      if (!path.isTextual()
          || !sha.isTextual()
          || !start.isIntegralNumber()
          || !length.isIntegralNumber()
          || !start.canConvertToInt()
          || !length.canConvertToInt()
          || start.intValue() < 0
          || length.intValue() < 0
          || !receiptPath.equals(path.textValue())
          || !receiptSha.equals(sha.textValue())) {
        continue;
      }
      long blockStart = start.intValue();
      long blockEnd = blockStart + length.intValue();
      if (receiptStart >= blockStart && receiptEnd <= blockEnd) {
        String originalBodyRef = optionalText(range, "bodyRef");
        String blockRef = optionalText(block, "blockRef");
        String sourceRef = optionalText(block, "sourceRef");
        if (originalBodyRef == null || blockRef == null || sourceRef == null) {
          continue;
        }
        // The transmitted body is already the selected reading block. Its offset is therefore
        // relative to sourceStartOffsetUtf16, not to the original projected-body coordinate.
        long blockRelativeQuoteStart = (long) receiptStart - blockStart;
        if (blockRelativeQuoteStart > Integer.MAX_VALUE) {
          continue;
        }
        ObjectNode body = sentBody(requestInput, sourceBodies, sourceRef, blockRef, originalBodyRef);
        if (body == null) {
          continue;
        }
        String text = requiredText(body, "text");
        int startOffset = (int) blockRelativeQuoteStart;
        if (startOffset <= text.length()
            && receiptLength <= text.length() - startOffset
            && requiredText(receipt, "quote").equals(text.substring(startOffset, startOffset + receiptLength))) {
          return true;
        }
      }
    }
    return false;
  }

  private static ObjectNode requestInput(ObjectNode reading) {
    ObjectNode request = requiredObject(reading.get("request"), "reading request");
    String encoded = requiredText(request, "inputBase64");
    byte[] bytes;
    try {
      bytes = Base64.getDecoder().decode(encoded);
    } catch (IllegalArgumentException malformed) {
      throw invalid("REVIEWED_SUPPLEMENT_READING_INPUT_BASE64_INVALID");
    }
    try {
      return requiredObject(CANONICAL.parseStrictJson(ImmutableBytes.copyOf(bytes)), "reading request input");
    } catch (RuntimeException malformed) {
      throw invalid("REVIEWED_SUPPLEMENT_READING_INPUT_INVALID");
    }
  }

  private static Map<String, ObjectNode> sourceBodies(ObjectNode requestInput) {
    JsonNode sourceBodies = requestInput.get("sourceBodies");
    if (!(sourceBodies instanceof ArrayNode bodies)) {
      throw invalid("REVIEWED_SUPPLEMENT_READING_SOURCE_BODIES_REQUIRED");
    }
    Map<String, ObjectNode> result = new LinkedHashMap<>();
    for (JsonNode value : bodies) {
      ObjectNode body = requiredObject(value, "sent source body");
      String bodyRef = requiredText(body, "bodyRef");
      if (result.putIfAbsent(bodyRef, body) != null) {
        throw invalid("REVIEWED_SUPPLEMENT_READING_SOURCE_BODY_DUPLICATE");
      }
    }
    return Map.copyOf(result);
  }

  private static ObjectNode sentBody(
      ObjectNode requestInput,
      Map<String, ObjectNode> sourceBodies,
      String sourceRef,
      String blockRef,
      String originalBodyRef) {
    JsonNode sourceUses = requestInput.get("sourceUses");
    if (!(sourceUses instanceof ArrayNode uses)) {
      throw invalid("REVIEWED_SUPPLEMENT_READING_SOURCE_USES_REQUIRED");
    }
    for (JsonNode useValue : uses) {
      if (!(useValue instanceof ObjectNode use) || !sourceRef.equals(optionalText(use, "sourceRef"))) {
        continue;
      }
      JsonNode blocks = use.get("blocks");
      if (!(blocks instanceof ArrayNode sentBlocks)) {
        continue;
      }
      for (JsonNode sentValue : sentBlocks) {
        if (!(sentValue instanceof ObjectNode sent)
            || !blockRef.equals(optionalText(sent, "blockRef"))) {
          continue;
        }
        String bodyRef = optionalText(sent, "bodyRef");
        ObjectNode body = bodyRef == null ? null : sourceBodies.get(bodyRef);
        if (body != null && originalBodyRef.equals(optionalText(body, "originalBodyRef"))) {
          return body;
        }
      }
    }
    return null;
  }

  /**
   * Confirms every explicit source citation retained in a reviewed after-image against the exact
   * source block that the original reading received. This is deliberately mechanical: it binds a
   * {@code sourceKey}/{@code quote} pair without assigning any meaning to the quoted text.
   */
  private static void validateReviewedCitations(ObjectNode after, ObjectNode requestInput) {
    Map<String, ObjectNode> bodies = sourceBodies(requestInput);
    Map<String, ObjectNode> bodiesBySourceKey = new LinkedHashMap<>();
    JsonNode sourceUses = requestInput.get("sourceUses");
    if (!(sourceUses instanceof ArrayNode uses)) {
      throw invalid("REVIEWED_SUPPLEMENT_READING_SOURCE_USES_REQUIRED");
    }
    for (JsonNode useValue : uses) {
      ObjectNode use = requiredObject(useValue, "sent source use");
      JsonNode blocksNode = use.get("blocks");
      if (!(blocksNode instanceof ArrayNode blocks)) {
        throw invalid("REVIEWED_SUPPLEMENT_READING_SOURCE_USES_REQUIRED");
      }
      for (JsonNode blockValue : blocks) {
        ObjectNode block = requiredObject(blockValue, "sent source block");
        String sourceKey = requiredText(block, "sourceKey");
        String bodyRef = requiredText(block, "bodyRef");
        ObjectNode body = bodies.get(bodyRef);
        if (body == null || bodiesBySourceKey.putIfAbsent(sourceKey, body) != null) {
          throw invalid("REVIEWED_SUPPLEMENT_READING_SOURCE_KEY_INVALID");
        }
      }
    }
    validateReviewedCitations(after, bodiesBySourceKey);
  }

  private static void validateReviewedCitations(
      JsonNode value, Map<String, ObjectNode> bodiesBySourceKey) {
    if (value instanceof ObjectNode object) {
      boolean hasSourceKey = object.has("sourceKey");
      boolean hasQuote = object.has("quote");
      if (hasSourceKey != hasQuote) {
        throw invalid("REVIEWED_SUPPLEMENT_CITATION_PAIR_INVALID");
      }
      if (hasSourceKey) {
        String sourceKey = requiredText(object, "sourceKey");
        String quote = requiredText(object, "quote");
        ObjectNode body = bodiesBySourceKey.get(sourceKey);
        if (body == null || !requiredText(body, "text").contains(quote)) {
          throw invalid("REVIEWED_SUPPLEMENT_CITATION_SOURCE_BLOCK_MISMATCH");
        }
      }
      var fields = object.fields();
      while (fields.hasNext()) {
        validateReviewedCitations(fields.next().getValue(), bodiesBySourceKey);
      }
      return;
    }
    if (value instanceof ArrayNode values) {
      for (JsonNode member : values) {
        validateReviewedCitations(member, bodiesBySourceKey);
      }
    }
  }

  private static Map<String, VerifiedSourceTextDocument> sourceDocuments(VerifiedSourceTextSet source) {
    Map<String, VerifiedSourceTextDocument> result = new LinkedHashMap<>();
    for (VerifiedSourceTextDocument document : source.documents()) {
      if (result.putIfAbsent(document.path(), document) != null) {
        throw invalid("REVIEWED_SUPPLEMENT_SOURCE_DOCUMENT_DUPLICATE");
      }
    }
    return Map.copyOf(result);
  }

  private static String expectedSourceBasisKey(
      OntologyRefinementInput.EffectiveCatalog baseline, VerifiedSourceTextSet source) {
    JsonNode sourceBasis = baseline.toJson().get("sourceBasis");
    if (sourceBasis == null || sourceBasis.isNull()) {
      return source.snapshotId();
    }
    SelectedSourceBasis basis;
    try {
      basis =
          OntologyPublicationSupport.metadataValue(
              requiredObject(sourceBasis, "source basis"), SelectedSourceBasis.class);
    } catch (IllegalArgumentException malformed) {
      // Historical typed fixtures can retain a source-basis metadata shape from a predecessor
      // contract. The independently reopened source snapshot remains the closed identity when
      // this baseline cannot be decoded as a SelectedSourceBasis.
      return source.snapshotId();
    }
    if (!basis.snapshotId().value().equals(source.snapshotId())) {
      throw invalid("REVIEWED_SUPPLEMENT_SOURCE_SNAPSHOT_MISMATCH");
    }
    return OntologyPublicationSupport.sourceKeyFor(basis);
  }

  private static Map<String, ObjectNode> immutableCopies(Map<String, ObjectNode> source) {
    Map<String, ObjectNode> copy = new LinkedHashMap<>();
    source.forEach((key, value) -> copy.put(key, value.deepCopy()));
    return Map.copyOf(copy);
  }

  private static String strictUtf8(byte[] bytes) {
    try {
      return StandardCharsets.UTF_8
          .newDecoder()
          .onMalformedInput(CodingErrorAction.REPORT)
          .onUnmappableCharacter(CodingErrorAction.REPORT)
          .decode(ByteBuffer.wrap(bytes))
          .toString();
    } catch (CharacterCodingException malformed) {
      throw invalid("REVIEWED_SUPPLEMENT_SOURCE_UTF8_INVALID");
    }
  }

  private static String canonicalSha256(JsonNode value) {
    return sha256(CANONICAL.encodeCanonical(value).copyToByteArray());
  }

  private static String sha256(byte[] bytes) {
    try {
      return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
    } catch (NoSuchAlgorithmException unavailable) {
      throw new IllegalStateException("SHA-256 unavailable", unavailable);
    }
  }

  private static void requireExactFields(ObjectNode value, Set<String> fields, String label) {
    if (!fieldNames(value).equals(fields)) {
      throw invalid("REVIEWED_SUPPLEMENT_" + label.toUpperCase().replace(' ', '_') + "_FIELDS_INVALID");
    }
  }

  private static Set<String> fieldNames(ObjectNode value) {
    Set<String> fields = new LinkedHashSet<>();
    value.fieldNames().forEachRemaining(fields::add);
    return fields;
  }

  private static ObjectNode requiredObject(JsonNode value, String label) {
    if (!(value instanceof ObjectNode object)) {
      throw invalid("REVIEWED_SUPPLEMENT_" + label.toUpperCase().replace(' ', '_') + "_OBJECT_REQUIRED");
    }
    return object;
  }

  private static ArrayNode requiredArray(ObjectNode value, String field) {
    JsonNode array = value.get(field);
    if (!(array instanceof ArrayNode values)) {
      throw invalid("REVIEWED_SUPPLEMENT_" + field.toUpperCase() + "_ARRAY_REQUIRED");
    }
    return values;
  }

  private static String requiredText(ObjectNode value, String field) {
    JsonNode text = value.get(field);
    if (text == null || !text.isTextual() || text.textValue().isBlank()) {
      throw invalid("REVIEWED_SUPPLEMENT_" + field.toUpperCase() + "_TEXT_REQUIRED");
    }
    return text.textValue();
  }

  private static String optionalText(ObjectNode value, String field) {
    JsonNode text = value.get(field);
    if (text == null || text.isNull()) {
      return null;
    }
    if (!text.isTextual() || text.textValue().isBlank()) {
      throw invalid("REVIEWED_SUPPLEMENT_" + field.toUpperCase() + "_TEXT_INVALID");
    }
    return text.textValue();
  }

  private static String requiredHash(ObjectNode value, String field) {
    String hash = requiredText(value, field);
    if (!hash.matches("[0-9a-f]{64}")) {
      throw invalid("REVIEWED_SUPPLEMENT_" + field.toUpperCase() + "_HASH_INVALID");
    }
    return hash;
  }

  private static int requiredNonnegativeInteger(ObjectNode value, String field) {
    JsonNode number = value.get(field);
    if (number == null || !number.isIntegralNumber() || !number.canConvertToInt() || number.intValue() < 0) {
      throw invalid("REVIEWED_SUPPLEMENT_" + field.toUpperCase() + "_INTEGER_INVALID");
    }
    return number.intValue();
  }

  private static long requiredNonnegativeLong(ObjectNode value, String field) {
    JsonNode number = value.get(field);
    if (number == null || !number.isIntegralNumber() || !number.canConvertToLong() || number.longValue() < 0) {
      throw invalid("REVIEWED_SUPPLEMENT_" + field.toUpperCase() + "_LONG_INVALID");
    }
    return number.longValue();
  }

  private static IllegalArgumentException invalid(String code) {
    return new IllegalArgumentException(code);
  }
}
