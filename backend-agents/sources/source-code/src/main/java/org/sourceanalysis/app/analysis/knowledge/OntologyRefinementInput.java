package org.sourceanalysis.app.analysis.knowledge;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyRecordRef;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUseKind;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUseJobOutcome;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUsePrerequisites;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUsePublishedOutcome;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUseResponse;
import org.sourceanalysis.app.adapter.provider.StructuredModelRequest;
import org.sourceanalysis.app.artifact.AnalysisStepKey;
import org.sourceanalysis.app.artifact.AnalysisStepModuleAddress;
import org.sourceanalysis.app.artifact.AnalysisStepPublicationReference;
import org.sourceanalysis.app.artifact.ArtifactControls;
import org.sourceanalysis.app.artifact.CanonicalJsonCodec;
import org.sourceanalysis.app.artifact.ModulePublicationReference;
import org.sourceanalysis.app.runtime.OntologyRuntimeCodec;
import org.sourceanalysis.app.runtime.SelectedSourceBasis;

/**
 * Immutable handoff from the frozen first ontology layer to later refinement work.
 *
 * <p>The typed entry points only receive values reopened by their owning boundaries. {@link
 * ImportReceipt} is intentionally a finite receipt for one already-verified private-V2 snapshot:
 * this type does not open receipt paths or treat a path/hash as proof that bytes were read. The
 * owning import boundary must verify and provide that snapshot before constructing the receipt.
 *
 * <p>The two package-private {@code *Wire} methods exist only for the synthetic verified
 * projections used by {@code OntologyRefinementInputTest}. They are not checkpoint readers and do
 * not widen the typed runtime boundary.
 */
public final class OntologyRefinementInput {
  public static final String VERSION = "ontology-refinement-input-v1";
  public static final String VERSION_V2 = "ontology-refinement-input-v2";
  private static final String SCOPED_BASE_V1 = "ontology-refinement-scoped-base-v1";
  private static final String SCOPED_BASE_V2 = "ontology-refinement-scoped-base-v2";
  private static final String EMPTY_SHA256 =
      "e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855";
  private static final String CANONICAL = "CANONICAL_PUBLICATION";
  private static final String CURRENT_CANONICAL_RECORD = "CURRENT_CANONICAL_RECORD_V1";
  private static final String RAW_RECORD_KEY_PREFIX = "raw-record-v1-";
  private static final String RAW_CANDIDATE_KEY_PREFIX = "raw-candidate-v1-";
  private static final String PRIVATE_V2 = "PRIVATE_EXPERIMENT_V2";
  private static final String MIXED = "MIXED";
  private static final String COMPOSITE_PARTS_ONLY = "COMPOSITE_REFERENCE_PHYSICAL_PARTS_ONLY";
  private static final String IMPORT_RECEIPT_V1 = "ontology-refinement-import-receipt-v1";
  private static final String IMPORT_RECEIPT_V2 = "ontology-refinement-import-receipt-v2";
  private static final Set<String> ROOT_FIELDS =
      Set.of(
          "schemaVersion",
          "sourceBasis",
          "inputOrigin",
          "scope",
          "budget",
          "baseCheckpoint",
          "records",
          "sourceMaps",
          "rawArtifacts",
          "importReceipt",
          "sourceSelections");
  private static final Set<String> RECORD_FIELDS =
      Set.of(
          "taskRef",
          "kind",
          "sourceKind",
          "responseFingerprint",
          "inputFingerprint",
          "recordKeys",
          "payload",
          "legacyValidation",
          "legacyAdmission",
          "outcomeMetadata",
          "rawParts",
          "dependencyTaskRefs",
          "privateMetadata",
          "sourceMapRefs");
  private static final Set<String> RECORD_KEY_FIELDS =
      Set.of("taskRef", "category", "path", "responseFingerprint");
  private static final Set<String> SOURCE_MAP_FIELDS = Set.of("ref", "value");
  private static final Set<String> SOURCE_SELECTION_FIELDS =
      Set.of("taskRef", "availableSources", "selectedSourceKind");
  private static final Set<String> RAW_ARTIFACT_FIELDS =
      Set.of("taskRef", "rawBytes", "diagnostic");
  private static final Set<String> IMPORT_SUMMARY_V1_FIELDS =
      Set.of(
          "schemaVersion",
          "inputOrigin",
          "experimentVersion",
          "scopeFingerprint",
          "logicalTaskRef",
          "physicalPartCount",
          "selectedPhysicalPartIds",
          "sourceScope",
          "dependencyTaskRefs",
          "partOrder",
          "combinationRule");
  private static final Set<String> IMPORT_SUMMARY_V2_FIELDS =
      Set.of(
          "schemaVersion",
          "inputOrigin",
          "experimentVersion",
          "scopeFingerprint",
          "sourceBasis",
          "sourceScope",
          "itemCount",
          "compositeCount",
          "partCount");
  private static final Set<String> RECEIPT_V1_REQUIRED_FIELDS =
      Set.of(
          "schemaVersion",
          "inputOrigin",
          "experimentVersion",
          "scopeFingerprint",
          "logicalTaskRef",
          "physicalPartCount",
          "selectedPhysicalPartIds",
          "sourceScope",
          "dependencyTaskRefs",
          "parts",
          "composites",
          "partOrder",
          "combinationRule");
  private static final Set<String> RECEIPT_OPTIONAL_FIELDS =
      Set.of("fixtureKind", "rawArtifacts", "items");
  private static final Set<String> RECEIPT_V2_REQUIRED_FIELDS =
      Set.of(
          "schemaVersion",
          "inputOrigin",
          "experimentVersion",
          "scopeFingerprint",
          "sourceBasis",
          "sourceScope",
          "parts",
          "composites",
          "items");
  private static final Set<String> PRIVATE_PART_FIELDS =
      Set.of(
          "partId",
          "logicalTaskRef",
          "state",
          "completeAnswer",
          "rawSchemaValid",
          "summary",
          "rawResponseArtifact",
          "parentAnswerIdentity",
          "candidateArtifact");
  private static final Set<String> PRIVATE_COMPOSITE_FIELDS =
      Set.of(
          "taskRef",
          "kind",
          "dependencyTaskRefs",
          "selectedArtifacts",
          "sourceMapPath",
          "citationMapPath",
          "referenceMapPath",
          "readingScope",
          "responseOrigin",
          "physicalRawSchemaValid",
          "singleLogicalRawExists",
          "physicalPartCount",
          "selectedPhysicalPartIds");
  private static final Set<String> PRIVATE_COMPOSITE_V2_OPTIONAL_FIELDS =
      Set.of("selectedPhysicalPartCount");
  private static final Set<String> PRIVATE_SINGLE_ITEM_FIELDS =
      Set.of(
          "itemKind",
          "taskRef",
          "kind",
          "sourceKind",
          "normalizedPayload",
          "raw",
          "actualRequest",
          "schema",
          "sourceMap",
          "sourceIdentity",
          "normalizedResponse");
  private static final Set<String> PRIVATE_SINGLE_ITEM_OPTIONAL_FIELDS =
      Set.of(
          "recordDirectory", "legacyValidation", "legacyAdmission", "outcomeMetadata", "validation");
  private static final Set<String> PRIVATE_RECORD_DIRECTORY_REF_FIELDS =
      Set.of("taskRef", "category", "path");
  private static final Set<String> PRIVATE_RECORD_DIRECTORY_LOCAL_REF_FIELDS =
      Set.of("category", "path");
  private static final Set<String> PRIVATE_COMPOSITE_ITEM_REQUIRED_FIELDS =
      Set.of("itemKind", "taskRef", "kind", "sourceKind", "partIds", "sourceIdentity");
  private static final Set<String> PRIVATE_COMPOSITE_ITEM_OPTIONAL_FIELDS =
      Set.of(
          "normalizedPayload",
          "normalizedResponse",
          "recordDirectory",
          "legacyValidation",
          "legacyAdmission",
          "outcomeMetadata",
          "validation");
  private static final Set<String> PRIVATE_CANDIDATE_ARTIFACT_FIELDS =
      Set.of("path", "bytes", "sha256", "exists");
  private static final Set<String> PRIVATE_SCHEMA_ARTIFACT_FIELDS =
      Set.of("path", "bytes", "sha256", "exists", "jsonPointer");
  private static final Set<String> PRIVATE_SINGLE_SOURCE_IDENTITY_REQUIRED_FIELDS =
      Set.of(
          "taskRef",
          "kind",
          "inputOrigin",
          "scopeMode",
          "descriptor",
          "sourceMapPath",
          "citationMapPath",
          "referenceMapPath");
  private static final Set<String> PRIVATE_SINGLE_SOURCE_IDENTITY_OPTIONAL_FIELDS =
      Set.of("physicalTaskRef", "identityKind", "syntheticProjection");
  private static final Set<String> PRIVATE_COMPOSITE_SOURCE_IDENTITY_FIELDS =
      Set.of("taskRef", "inputOrigin", "responseOrigin");

  private final ObjectNode value;

  private OntologyRefinementInput(ObjectNode value) {
    validateRoot(value);
    this.value = value.deepCopy();
  }

  /** Adds the exact typed published-stage states to an existing closed v1 handoff. */
  public static OntologyRefinementInput withPublishedStageV2(
      OntologyRefinementInput base,
      List<String> finalTaskRefs,
      List<String> stageTaskRefs,
      List<OntologyUsePublishedOutcome> publishedOutcomes) {
    ObjectNode root = Objects.requireNonNull(base, "base refinement input").toJson();
    if (!VERSION.equals(requiredText(root, "schemaVersion"))) {
      throw invalid("published stage requires a v1 base");
    }
    root.put("schemaVersion", VERSION_V2);
    addPublishedStage(root, finalTaskRefs, stageTaskRefs, publishedOutcomes);
    return new OntologyRefinementInput(root);
  }

  private static void addPublishedStage(
      ObjectNode root,
      List<String> finalTaskRefs,
      List<String> stageTaskRefs,
      List<OntologyUsePublishedOutcome> publishedOutcomes) {
    ObjectNode stage = root.putObject("publishedStage");
    ArrayNode finalRefs = stage.putArray("finalTaskRefs");
    Objects.requireNonNull(finalTaskRefs, "final task refs").forEach(finalRefs::add);
    ArrayNode stageRefs = stage.putArray("stageTaskRefs");
    Objects.requireNonNull(stageTaskRefs, "stage task refs").forEach(stageRefs::add);
    ArrayNode states = stage.putArray("outcomes");
    for (OntologyUsePublishedOutcome outcome :
        Objects.requireNonNull(publishedOutcomes, "published outcomes")) {
      Objects.requireNonNull(outcome, "published outcome");
      ObjectNode state = states.addObject();
      state.put("taskRef", outcome.taskRef());
      state.put("kind", outcome.kind().name());
      state.put("status", outcome.status().name());
      state.put("responseFingerprint", outcome.responseFingerprint());
      state.put("responsePresent", outcome.response().isPresent());
      ObjectNode record = canonicalRecord(root, outcome.taskRef());
      JsonNode payload = record.get("payload");
      if (outcome.response().isPresent()
          ? !outcome.response().get().toJson().equals(payload)
          : payload == null || !payload.isNull()) {
        throw invalid("published response does not match canonical payload: " + outcome.taskRef());
      }
    }
  }

  /** Constructs a scoped handoff from facts supplied by the independently verified v4 reader. */
  public static OntologyRefinementInput readScopedCanonical(
      SelectedSourceBasis sourceBasis,
      ModulePublicationReference v4Checkpoint,
      AnalysisStepPublicationReference evidencePublication,
      ArtifactControls controls,
      OntologyVerifiedScopedSelection selection,
      List<OntologyUsePublishedOutcome> outcomes,
      Scope scope,
      Budget budget) {
    Objects.requireNonNull(sourceBasis, "source basis");
    Objects.requireNonNull(v4Checkpoint, "v4 checkpoint");
    Objects.requireNonNull(evidencePublication, "evidence publication");
    Objects.requireNonNull(controls, "controls");
    Objects.requireNonNull(selection, "verified scoped selection");
    Objects.requireNonNull(outcomes, "published outcomes");
    Objects.requireNonNull(scope, "scope");
    Objects.requireNonNull(budget, "budget");
    if (!scope.taskRefs().equals(selection.finalTaskRefs())) {
      throw invalid("scope must equal verified final selection");
    }
    ObjectNode checkpoint = JsonNodeFactory.instance.objectNode();
    checkpoint.put("schemaVersion", SCOPED_BASE_V1);
    checkpoint.set("catalogCheckpoint", OntologyPublicationSupport.metadataNode(v4Checkpoint));
    checkpoint.set(
        "evidencePublication", OntologyPublicationSupport.metadataNode(evidencePublication));
    checkpoint.set("controls", OntologyPublicationSupport.metadataNode(controls));
    checkpoint.put("scopeReceiptSha256", selection.scopeReceiptSha256());
    selection.finalTaskRefs().forEach(checkpoint.putArray("finalTaskRefs")::add);
    selection.stageTaskRefs().forEach(checkpoint.putArray("stageTaskRefs")::add);
    checkpoint.put("operation", "CATALOG");
    if (selection.readingKind() == null) {
      checkpoint.putNull("readingKind");
    } else {
      checkpoint.put("readingKind", selection.readingKind().name());
    }

    ObjectNode root =
        emptyRoot(
            OntologyPublicationSupport.metadataNode(sourceBasis), CANONICAL, scope, budget, checkpoint);
    root.put("schemaVersion", VERSION_V2);
    ArrayNode sourceMaps = requiredArray(root, "sourceMaps");
    Set<String> identities = new HashSet<>();
    for (OntologyUsePublishedOutcome outcome : outcomes) {
      addCanonicalOutcome(root, outcome, scope, identities, null, sourceMaps, false);
    }
    addPublishedStage(root, selection.finalTaskRefs(), selection.stageTaskRefs(), outcomes);
    return new OntologyRefinementInput(root);
  }

  /** Constructs a typed catalog handoff from the verified catalog and its priors. */
  public static OntologyRefinementInput readScopedCatalog(
      OntologyScopedCatalogCheckpoint verified, Scope scope, Budget budget) {
    Objects.requireNonNull(verified, "verified scoped catalog");
    Objects.requireNonNull(scope, "scope");
    Objects.requireNonNull(budget, "budget");
    OntologyVerifiedScopedSelection selection = verified.verifiedScopedSelection();
    OntologyUseKind stageKind = selection.readingKind();
    boolean mixed = stageKind == null;
    List<String> stageKinds = selection.stageTaskRefs().stream()
        .map(ref -> verified.manifest().task(ref).kind().name()).distinct().sorted().toList();
    if ((mixed
            ? !Set.of("COMPUTATION", "REFERENCE", "BUSINESS_BINDING").containsAll(stageKinds)
                || (!stageKinds.contains("REFERENCE") && !stageKinds.contains("BUSINESS_BINDING"))
            : stageKind != OntologyUseKind.REFERENCE && stageKind != OntologyUseKind.BUSINESS_BINDING)
        || !scope.taskRefs().equals(selection.finalTaskRefs())) {
      throw invalid("typed catalog scope or profile is invalid");
    }
    ObjectNode checkpoint = JsonNodeFactory.instance.objectNode();
    checkpoint.put("schemaVersion", SCOPED_BASE_V2);
    checkpoint.set(
        "catalogCheckpoint", OntologyPublicationSupport.metadataNode(verified.checkpoint()));
    checkpoint.set(
        "evidencePublication",
        OntologyPublicationSupport.metadataNode(verified.evidencePublication()));
    checkpoint.set("controls", OntologyPublicationSupport.metadataNode(verified.controls()));
    checkpoint.put("scopeReceiptSha256", selection.scopeReceiptSha256());
    selection.finalTaskRefs().forEach(checkpoint.putArray("finalTaskRefs")::add);
    selection.stageTaskRefs().forEach(checkpoint.putArray("stageTaskRefs")::add);
    checkpoint.put("operation", "CATALOG");
    if (mixed) {
      checkpoint.putNull("readingKind");
      checkpoint.put("stageProfile", "MIXED_CATALOG");
      ArrayNode kinds = checkpoint.putArray("stageKinds");
      stageKinds.forEach(kinds::add);
    } else {
      checkpoint.put("readingKind", stageKind.name());
      checkpoint.put("stageProfile", stageKind.name());
    }
    checkpoint.putArray("priorTaskRefs");
    ObjectNode root =
        emptyRoot(
            OntologyPublicationSupport.metadataNode(verified.sourceBasis()),
            CANONICAL,
            scope,
            budget,
            checkpoint);
    root.put("schemaVersion", VERSION_V2);
    ArrayNode priorRefs = requiredArray(requiredObject(root, "baseCheckpoint"), "priorTaskRefs");
    ArrayNode sourceMaps = requiredArray(root, "sourceMaps");
    Set<String> identities = new HashSet<>();
    for (OntologyScopedCatalogCheckpoint.VerifiedPrerequisite prior :
        verified.verifiedPrerequisites()) {
      for (OntologyUsePublishedOutcome outcome : prior.publishedOutcomes()) {
        if (outcome.kind() != OntologyUseKind.LOCAL
            && (mixed || stageKind != OntologyUseKind.BUSINESS_BINDING
                || (outcome.kind() != OntologyUseKind.COMPUTATION
                    && outcome.kind() != OntologyUseKind.REFERENCE))) {
          throw invalid("typed catalog prior kind is invalid");
        }
        ObjectNode priorSourceMap = outcome.sourceMap();
        if (priorSourceMap != null && priorSourceMap.isEmpty()) {
          throw invalid("typed catalog prior source map must not be empty");
        }
        priorRefs.add(outcome.taskRef());
        addCanonicalOutcome(root, outcome, scope, identities, null, sourceMaps, true);
      }
    }
    for (OntologyUsePublishedOutcome outcome : verified.publishedOutcomes()) {
      if ((mixed ? !stageKinds.contains(outcome.kind().name()) : outcome.kind() != stageKind)
          || verified.manifest().task(outcome.taskRef()).kind() != outcome.kind()) {
        throw invalid("typed catalog stage outcome kind is invalid");
      }
      addCanonicalOutcome(root, outcome, scope, identities, null, sourceMaps, true);
    }
    addPublishedStage(
        root, selection.finalTaskRefs(), selection.stageTaskRefs(), verified.publishedOutcomes());
    return new OntologyRefinementInput(root);
  }

  /** Reads both canonical first-round outcomes and the separately supplied joint outcomes. */
  public static OntologyRefinementInput readCanonical(
      OntologyUseCheckpoint first,
      List<OntologyUsePublishedOutcome> joint,
      ObjectNode sourceMap,
      Scope scope,
      Budget budget) {
    Objects.requireNonNull(first, "first checkpoint");
    Objects.requireNonNull(joint, "joint outcomes");
    Objects.requireNonNull(sourceMap, "source map");
    Objects.requireNonNull(scope, "scope");
    Objects.requireNonNull(budget, "budget");

    ObjectNode root = emptyRoot(
        OntologyPublicationSupport.metadataNode(first.sourceBasis()),
        CANONICAL,
        scope,
        budget,
        canonicalCheckpoint(first));
    ArrayNode sourceMaps = (ArrayNode) root.get("sourceMaps");
    sourceMaps.add(sourceMap("canonical-source-map", sourceMap));

    Set<String> identities = new HashSet<>();
    for (OntologyUsePublishedOutcome outcome : first.publishedOutcomes()) {
      addCanonicalOutcome(root, outcome, scope, identities, "canonical-source-map", sourceMaps, false);
    }
    for (OntologyUsePublishedOutcome outcome : joint) {
      addCanonicalOutcome(root, outcome, scope, identities, "canonical-source-map", sourceMaps, false);
    }
    return new OntologyRefinementInput(root);
  }

  /**
   * Binds the real Step07 catalog publication to the canonical first-round handoff.
   *
   * <p>This deliberately delegates all record construction to the historical five-argument
   * overload, then adds one closed metadata reference. It does not reopen the catalog or infer
   * any outcome from it.
   */
  public static OntologyRefinementInput readCanonical(
      OntologyUseCheckpoint first,
      List<OntologyUsePublishedOutcome> joint,
      ObjectNode sourceMap,
      Scope scope,
      Budget budget,
      ModulePublicationReference catalogCheckpoint) {
    Objects.requireNonNull(catalogCheckpoint, "catalog checkpoint");
    OntologyRefinementInput base = readCanonical(first, joint, sourceMap, scope, budget);
    ObjectNode root = base.toJson();
    ObjectNode checkpoint = requiredObject(root, "baseCheckpoint");
    checkpoint.set("catalogCheckpoint", OntologyPublicationSupport.metadataNode(catalogCheckpoint));
    return new OntologyRefinementInput(root);
  }

  /**
   * Adds one verified private-V2 receipt without changing the base frozen source identity.
   *
   * <p>A private record with the same logical task as a canonical record is retained as a second
   * source candidate. It is not selected implicitly.
   */
  public static OntologyRefinementInput importPrivateV2(
      OntologyRefinementInput base, ImportReceipt verified) {
    Objects.requireNonNull(base, "base input");
    Objects.requireNonNull(verified, "verified import receipt");
    ObjectNode root = base.toJson();
    if (!root.path("importReceipt").isNull()) {
      throw invalid("only one finite private-V2 receipt may be imported into an input");
    }

    ObjectNode receipt = verified.verifiedSnapshot();
    Scope scope = base.scope();
    validateReceiptForScope(receipt, scope);
    if (IMPORT_RECEIPT_V2.equals(receiptVersion(receipt))
        && !sameSourceBasis(base.sourceBasis(), requiredObject(receipt, "sourceBasis"))) {
      throw invalid("private batch source basis does not match the canonical base");
    }
    ArrayNode records = requiredArray(root, "records");
    Set<String> identities = recordIdentities(records);
    ArrayNode items = optionalArray(receipt, "items");
    if (items == null) {
      Map<String, ObjectNode> parts = partsById(receipt);
      for (JsonNode node : requiredArray(receipt, "composites")) {
        addPrivateCompositeRecord(
            records,
            receipt,
            requiredObject(node, "private composite"),
            null,
            scope,
            identities,
            parts);
      }
    } else {
      Map<String, ObjectNode> composites = compositesByTask(receipt);
      for (JsonNode node : items) {
        ObjectNode item = requiredObject(node, "private batch item");
        String itemKind = requiredText(item, "itemKind");
        if ("SINGLE_RESPONSE".equals(itemKind)) {
          addPrivateSingleRecord(records, item, scope, identities);
        } else if ("COMPOSITE_REFERENCE".equals(itemKind)) {
          String taskRef = requiredText(item, "taskRef");
          ObjectNode composite = composites.get(taskRef);
          if (composite == null) {
            throw invalid("private composite item has no physical part receipt");
          }
          addPrivateCompositeRecord(
              records,
              receipt,
              composite,
              item,
              scope,
              identities,
              partsForComposite(receipt, taskRef));
        } else {
          throw invalid("private batch item kind is invalid");
        }
      }
    }
    ArrayNode rawArtifacts = requiredArray(root, "rawArtifacts");
    JsonNode receiptRawArtifacts = receipt.get("rawArtifacts");
    if (receiptRawArtifacts != null) {
      for (JsonNode raw : requiredArray(receipt, "rawArtifacts")) {
        rawArtifacts.add(raw.deepCopy());
      }
    }
    root.set("importReceipt", importSummary(receipt));
    root.put("inputOrigin", MIXED);
    rebuildSourceSelections(root);
    return new OntologyRefinementInput(root);
  }

  private static void addPrivateSingleRecord(
      ArrayNode records, ObjectNode item, Scope scope, Set<String> identities) {
    String taskRef = requiredText(item, "taskRef");
    OntologyUseKind kind = ontologyKind(requiredText(item, "kind"));
    if (!scope.contains(taskRef)) {
      throw invalid("private task is outside frozen scope: " + taskRef);
    }
    if (!identities.add(PRIVATE_V2 + "\u0000" + taskRef)) {
      throw invalid("duplicate private task identity: " + taskRef);
    }
    ObjectNode payload = requiredObject(item, "normalizedPayload");
    String responseFingerprint =
        requiredHash(requiredObject(item, "normalizedResponse"), "sha256");
    PrivateRecordDirectory directory =
        privateRecordDirectory(item, payload, taskRef, responseFingerprint);
    ObjectNode privateMetadata = JsonNodeFactory.instance.objectNode();
    privateMetadata.set("candidate", candidateMetadata(item));
    if (!directory.diagnostics().isEmpty()) {
      privateMetadata.set("recordDirectoryDiagnostics", directory.diagnostics());
    }
    records.add(
        record(
            taskRef,
            kind,
            PRIVATE_V2,
            responseFingerprint,
            null,
            directory.recordKeys(),
            payload,
            optionalNullableObjectValue(item, "legacyValidation"),
            privateLegacyAdmission(item),
            optionalNullableObjectValue(item, "outcomeMetadata"),
            JsonNodeFactory.instance.arrayNode(),
            List.of(),
            privateMetadata,
            List.of()));
  }

  private static void addPrivateCompositeRecord(
      ArrayNode records,
      ObjectNode receipt,
      ObjectNode composite,
      ObjectNode item,
      Scope scope,
      Set<String> identities,
      Map<String, ObjectNode> parts) {
    String taskRef = requiredText(composite, "taskRef");
    OntologyUseKind kind = ontologyKind(requiredText(composite, "kind"));
    if (!scope.contains(taskRef)) {
      throw invalid("private task is outside frozen scope: " + taskRef);
    }
    if (!identities.add(PRIVATE_V2 + "\u0000" + taskRef)) {
      throw invalid("duplicate private task identity: " + taskRef);
    }
    List<String> dependencyTaskRefs = textArray(composite, "dependencyTaskRefs");
    requireScope(scope, dependencyTaskRefs, "private dependency");
    List<String> selectedPartIds =
        item == null ? textArray(composite, "selectedPhysicalPartIds") : textArray(item, "partIds");
    ArrayNode rawParts = JsonNodeFactory.instance.arrayNode();
    for (String partId : selectedPartIds) {
      ObjectNode part = parts.get(partId);
      if (part == null || !taskRef.equals(requiredText(part, "logicalTaskRef"))) {
        throw invalid("selected private part does not belong to its logical task");
      }
      rawParts.add(part.deepCopy());
    }
    ObjectNode payload = item == null ? null : optionalNullableObjectValue(item, "normalizedPayload");
    String responseFingerprint =
        item == null ? null : compositeResponseFingerprint(item, composite);
    PrivateRecordDirectory directory =
        payload == null
            ? new PrivateRecordDirectory(List.of(), JsonNodeFactory.instance.arrayNode())
            : privateRecordDirectory(item, payload, taskRef, responseFingerprint);
    ObjectNode privateMetadata = JsonNodeFactory.instance.objectNode();
    privateMetadata.put("experimentVersion", requiredText(receipt, "experimentVersion"));
    privateMetadata.put("receiptVersion", receiptVersion(receipt));
    privateMetadata.set("sourceScope", requiredObject(receipt, "sourceScope").deepCopy());
    privateMetadata.set("composite", composite.deepCopy());
    if (item != null) {
      privateMetadata.set("candidate", candidateMetadata(item));
    }
    records.add(
        record(
            taskRef,
            kind,
            PRIVATE_V2,
            responseFingerprint,
            null,
            directory.recordKeys(),
            payload,
            item == null ? null : optionalNullableObjectValue(item, "legacyValidation"),
            item == null ? null : privateLegacyAdmission(item),
            item == null ? null : optionalNullableObjectValue(item, "outcomeMetadata"),
            rawParts,
            dependencyTaskRefs,
            privateMetadata,
            List.of()));
  }

  private static ObjectNode candidateMetadata(ObjectNode item) {
    ObjectNode metadata = item.deepCopy();
    metadata.remove("normalizedPayload");
    metadata.remove("recordDirectory");
    return metadata;
  }

  private static JsonNode privateLegacyAdmission(ObjectNode item) {
    if (item.has("legacyAdmission")) {
      return nullableCopy(item.get("legacyAdmission"));
    }
    ObjectNode legacyValidation = optionalNullableObjectValue(item, "legacyValidation");
    return legacyValidation != null && legacyValidation.has("admissionState")
        ? nullableCopy(legacyValidation.get("admissionState"))
        : null;
  }

  private static PrivateRecordDirectory privateRecordDirectory(
      ObjectNode item, ObjectNode payload, String taskRef, String responseFingerprint) {
    JsonNode supplied = item.get("recordDirectory");
    if (supplied == null) {
      return new PrivateRecordDirectory(List.of(), JsonNodeFactory.instance.arrayNode());
    }
    if (!(supplied instanceof ArrayNode directory)) {
      throw invalid("private record directory must be an array");
    }
    List<ObjectNode> keys = new ArrayList<>();
    ArrayNode diagnostics = JsonNodeFactory.instance.arrayNode();
    for (int index = 0; index < directory.size(); index++) {
      try {
        ObjectNode reference = privateRecordDirectoryReference(directory.get(index));
        JsonNode declaredTaskRef = reference.get("taskRef");
        if (declaredTaskRef != null && !taskRef.equals(requiredText(reference, "taskRef"))) {
          recordDirectoryDiagnostic(diagnostics, index, "TASK_REF_MISMATCH", reference);
          continue;
        }
        String category = requiredText(reference, "category");
        String path = requiredText(reference, "path");
        validatePrivateRecordAddress(taskRef, category, path);
        JsonNode resolved = payload.at(path);
        if (resolved.isMissingNode() || resolved.isNull()) {
          recordDirectoryDiagnostic(diagnostics, index, "RECORD_PATH_NOT_FOUND", reference);
          continue;
        }
        keys.add(recordKey(taskRef, category, path, responseFingerprint));
      } catch (IllegalArgumentException invalidDirectoryReference) {
        diagnostics.addObject().put("index", index).put("code", "INVALID_REGISTERED_RECORD_REF");
      }
    }
    return new PrivateRecordDirectory(List.copyOf(keys), diagnostics);
  }

  private static ObjectNode privateRecordDirectoryReference(JsonNode supplied) {
    ObjectNode entry = requiredObject(supplied, "private record directory entry");
    ObjectNode reference;
    if (entry.has("ref")) {
      requireFields(entry, Set.of("ref"), "private record directory entry");
      reference = requiredObject(entry, "ref");
    } else {
      reference = entry;
    }
    Set<String> fields = fieldNames(reference);
    if (!fields.equals(PRIVATE_RECORD_DIRECTORY_REF_FIELDS)
        && !fields.equals(PRIVATE_RECORD_DIRECTORY_LOCAL_REF_FIELDS)) {
      throw invalid("private record directory reference has unsupported fields");
    }
    return reference;
  }

  private static void recordDirectoryDiagnostic(
      ArrayNode diagnostics, int index, String reason, ObjectNode reference) {
    ObjectNode diagnostic = diagnostics.addObject();
    diagnostic.put("index", index);
    diagnostic.put("code", reason);
    diagnostic.set("ref", reference.deepCopy());
    if (reference.has("category") && reference.path("category").isTextual()) {
      diagnostic.put("category", reference.path("category").textValue());
    }
    if (reference.has("path") && reference.path("path").isTextual()) {
      diagnostic.put("path", reference.path("path").textValue());
    }
  }

  private static void validatePrivateRecordAddress(String taskRef, String category, String path) {
    if ("associations".equals(category)) {
      if (!OntologyRecordRef.isCanonicalPointer(path)) {
        throw invalid("private association record path is not a canonical JSON Pointer");
      }
      return;
    }
    new OntologyRecordRef(taskRef, category, path);
  }

  private static String compositeResponseFingerprint(ObjectNode item, ObjectNode composite) {
    JsonNode normalizedResponse = item.get("normalizedResponse");
    if (normalizedResponse != null) {
      return requiredHash(requiredObject(normalizedResponse, "private composite normalized response"), "sha256");
    }
    JsonNode candidate = requiredObject(composite, "selectedArtifacts").get("candidate");
    return candidate == null ? null : requiredHash(requiredObject(candidate, "private composite candidate"), "sha256");
  }

  private record PrivateRecordDirectory(List<ObjectNode> recordKeys, ArrayNode diagnostics) {}

  /** Returns a detached wire representation suitable for deterministic persistence. */
  public ObjectNode toJson() {
    return value.deepCopy();
  }

  /** Reopens only the closed handoff representation; unknown root fields fail closed. */
  public static OntologyRefinementInput reopen(ObjectNode value) {
    return new OntologyRefinementInput(Objects.requireNonNull(value, "refinement input"));
  }

  public ObjectNode sourceBasis() {
    return requiredObject(value, "sourceBasis").deepCopy();
  }

  public InputOrigin inputOrigin() {
    return inputOrigin(requiredText(value, "inputOrigin"));
  }

  public Scope scope() {
    return Scope.reopen(requiredObject(value, "scope"));
  }

  public Budget budget() {
    return Budget.reopen(requiredObject(value, "budget"));
  }

  /** Returns one detached record per logical source task, never recursive prerequisite copies. */
  public List<ObjectNode> records() {
    List<ObjectNode> result = new ArrayList<>();
    for (JsonNode record : requiredArray(value, "records")) {
      result.add(requiredObject(record, "refinement record").deepCopy());
    }
    return List.copyOf(result);
  }

  /**
   * Builds detached candidate-menu rows that address registered records in current canonical
   * responses. The generated keys identify a saved raw record only; they do not assert a
   * business identity, a review result, or an adoption decision.
   */
  public List<ObjectNode> canonicalCandidateMenu(List<String> taskRefs) {
    Objects.requireNonNull(taskRefs, "canonical candidate task refs");
    Scope scope = scope();
    LinkedHashSet<String> requested = new LinkedHashSet<>();
    for (String taskRef : taskRefs) {
      String checked = requiredText(taskRef, "canonical candidate task ref");
      if (!scope.contains(checked) || !requested.add(checked)) {
        throw invalid("canonical candidate task is outside scope or duplicated");
      }
    }

    List<ObjectNode> candidates = new ArrayList<>();
    Set<String> keys = new HashSet<>();
    for (String taskRef : requested) {
      ObjectNode sourceRecord = canonicalRecordForCandidateMenu(taskRef);
      if (sourceRecord != null) {
        appendCanonicalCandidateRows(sourceRecord, candidates, keys);
      }
    }
    return List.copyOf(candidates);
  }

  /** Matches a canonical menu entry without treating an optional nonblank role as identity. */
  public static boolean matchesCanonicalCandidate(
      List<ObjectNode> generatedCandidates, ObjectNode candidate) {
    Set<String> candidateFields = Set.of("shortKey", "taskRef", "category", "key", "record", "sourceFacets");
    Set<String> facetFieldsRequired = Set.of("sourceKind", "taskRef", "category", "path", "responseFingerprint");
    Set<String> fields = new LinkedHashSet<>();
    candidate.fieldNames().forEachRemaining(fields::add);
    Set<String> allowed = new LinkedHashSet<>(candidateFields);
    allowed.add("role");
    if (!fields.containsAll(candidateFields) || !allowed.containsAll(fields)) {
      return false;
    }
    JsonNode role = candidate.get("role");
    if (role != null && (!role.isTextual() || role.textValue().isBlank())) {
      return false;
    }
    if (!(candidate.get("record") instanceof ObjectNode)
        || !(candidate.get("sourceFacets") instanceof ArrayNode facets)
        || facets.size() != 1
        || !(facets.get(0) instanceof ObjectNode facet)) {
      return false;
    }
    Set<String> facetFields = new LinkedHashSet<>();
    facet.fieldNames().forEachRemaining(facetFields::add);
    if (!facetFieldsRequired.equals(facetFields)
        || !CURRENT_CANONICAL_RECORD.equals(facet.path("sourceKind").asText())) {
      return false;
    }
    for (ObjectNode expected : generatedCandidates) {
      if (candidate.get("shortKey").equals(expected.get("shortKey"))
          && candidate.get("taskRef").equals(expected.get("taskRef"))
          && candidate.get("category").equals(expected.get("category"))
          && candidate.get("key").equals(expected.get("key"))
          && candidate.get("record").equals(expected.get("record"))
          && candidate.get("sourceFacets").equals(expected.get("sourceFacets"))) {
        return true;
      }
    }
    return false;
  }

  private ObjectNode canonicalRecordForCandidateMenu(String taskRef) {
    ObjectNode result = null;
    for (JsonNode node : requiredArray(value, "records")) {
      ObjectNode record = requiredObject(node, "refinement record");
      if (!CANONICAL.equals(requiredText(record, "sourceKind"))
          || !taskRef.equals(requiredText(record, "taskRef"))) {
        continue;
      }
      if (result != null) {
        throw invalid("duplicate canonical candidate source record: " + taskRef);
      }
      result = record;
    }
    return result;
  }

  /** Regenerates one authenticated source record's menu without pretending it is a full input. */
  static List<ObjectNode> canonicalCandidateRows(ObjectNode sourceRecord) {
    Objects.requireNonNull(sourceRecord, "canonical source record");
    List<ObjectNode> result = new ArrayList<>();
    appendCanonicalCandidateRows(sourceRecord, result, new HashSet<>());
    return List.copyOf(result);
  }

  private static void appendCanonicalCandidateRows(
      ObjectNode sourceRecord, List<ObjectNode> candidates, Set<String> keys) {
    String taskRef = requiredText(sourceRecord, "taskRef");
    OntologyUseKind kind = ontologyKind(requiredText(sourceRecord, "kind"));
    JsonNode payloadNode = sourceRecord.get("payload");
    if (!(payloadNode instanceof ObjectNode payload)) {
      return;
    }
    String responseFingerprint = nullableHash(sourceRecord, "responseFingerprint");
    if (responseFingerprint == null) {
      return;
    }
    if (!responseFingerprint.equals(payloadFingerprint(payload))) {
      throw invalid("canonical candidate payload fingerprint drifts: " + taskRef);
    }

    List<OntologyRecordRef> directory =
        OntologyUsePrerequisites.completeRecordDirectory(taskRef, kind, payload);
    Set<OntologyRecordRef> rederived = new HashSet<>(directory);
    if (rederived.size() != directory.size()) {
      throw invalid("canonical candidate record directory is duplicated: " + taskRef);
    }
    Set<OntologyRecordRef> saved = new HashSet<>();
    for (JsonNode keyNode : requiredArray(sourceRecord, "recordKeys")) {
      ObjectNode savedKey = requiredObject(keyNode, "canonical candidate record key");
      String savedTaskRef = requiredText(savedKey, "taskRef");
      String sourceCategory = requiredText(savedKey, "category");
      String path = requiredText(savedKey, "path");
      if (!taskRef.equals(savedTaskRef)
          || !responseFingerprint.equals(requiredHash(savedKey, "responseFingerprint"))) {
        throw invalid("canonical candidate record key does not match its response");
      }
      OntologyRecordRef reference = new OntologyRecordRef(taskRef, sourceCategory, path);
      if (!saved.add(reference) || !rederived.contains(reference)) {
        throw invalid("canonical candidate record key is not a registered response record");
      }

      String category = canonicalCandidateCategory(sourceCategory);
      if (category == null) {
        continue;
      }
      JsonNode raw = payload.at(path);
      if (!(raw instanceof ObjectNode rawRecord)) {
        throw invalid("canonical candidate record is not an object");
      }
      ObjectNode facet =
          JsonNodeFactory.instance
              .objectNode()
              .put("sourceKind", CURRENT_CANONICAL_RECORD)
              .put("taskRef", taskRef)
              .put("category", sourceCategory)
              .put("path", path)
              .put("responseFingerprint", responseFingerprint);
      String digest = payloadFingerprint(facet);
      String key = RAW_RECORD_KEY_PREFIX + digest;
      if (!keys.add(key)) {
        throw invalid("canonical candidate key is duplicated");
      }
      ObjectNode candidate =
          JsonNodeFactory.instance
              .objectNode()
              .put("shortKey", RAW_CANDIDATE_KEY_PREFIX + digest)
              .put("taskRef", taskRef)
              .put("category", category)
              .put("key", key);
      candidate.set("record", rawRecord.deepCopy());
      candidate.putArray("sourceFacets").add(facet);
      candidates.add(candidate);
    }
  }

  private static String canonicalCandidateCategory(String sourceCategory) {
    return switch (sourceCategory) {
      case "entities" -> "objects";
      case "relations" -> "links";
      case "actions", "rules", "processes", "dimensions", "measures", "metrics" -> sourceCategory;
      default -> null;
    };
  }

  /** A finite selected task scope; logical tasks, not physical composite parts, are allowlisted. */
  public record Scope(String fingerprint, List<String> taskRefs) {
    public Scope {
      fingerprint = requiredText(fingerprint, "scope fingerprint");
      taskRefs = immutableTexts(taskRefs, "scope taskRef");
    }

    boolean contains(String taskRef) {
      return taskRefs.contains(taskRef);
    }

    ObjectNode toJson() {
      ObjectNode value = JsonNodeFactory.instance.objectNode();
      value.put("fingerprint", fingerprint);
      ArrayNode values = value.putArray("taskRefs");
      taskRefs.forEach(values::add);
      return value;
    }

    static Scope reopen(ObjectNode value) {
      requireFields(value, Set.of("fingerprint", "taskRefs"), "refinement scope");
      return new Scope(requiredText(value, "fingerprint"), textArray(value, "taskRefs"));
    }
  }

  /** Immutable physical-start budget binding; this handoff never changes its counters. */
  public record Budget(String planId, int maxStarts, int maxConcurrency, int usedStarts) {
    public Budget {
      planId = requiredText(planId, "budget planId");
      if (maxStarts < 1 || maxConcurrency < 1 || maxConcurrency > maxStarts) {
        throw invalid("budget limits are invalid");
      }
      if (usedStarts < 0 || usedStarts > maxStarts) {
        throw invalid("budget used starts are invalid");
      }
    }

    ObjectNode toJson() {
      return JsonNodeFactory.instance
          .objectNode()
          .put("planId", planId)
          .put("maxStarts", maxStarts)
          .put("maxConcurrency", maxConcurrency)
          .put("usedStarts", usedStarts);
    }

    static Budget reopen(ObjectNode value) {
      requireFields(
          value,
          Set.of("planId", "maxStarts", "maxConcurrency", "usedStarts"),
          "refinement budget");
      return new Budget(
          requiredText(value, "planId"),
          requiredPositiveInteger(value, "maxStarts"),
          requiredPositiveInteger(value, "maxConcurrency"),
          requiredNonnegativeInteger(value, "usedStarts"));
    }
  }

  /**
   * One finite BUILD or PATCH recipe supplied by the frozen refinement plan.
   *
   * <p>The public wire is retained as a defensive copy because its candidate and source menus are
   * source-specific closed JSON values. An optional verified recipe is private preparation input:
   * it is never returned by {@link #task()} or placed in model-visible request JSON. A caller that
   * has not already supplied that recipe must use the explicit unavailable path in the material
   * preparer; this value does not imply a live source lookup.
   */
  public record Task(ObjectNode task, ObjectNode verifiedActualInput, ObjectNode verifiedSourceMap) {
    public Task {
      task = Objects.requireNonNull(task, "refinement task").deepCopy();
      if ((verifiedActualInput == null) != (verifiedSourceMap == null)) {
        throw invalid("verified refinement task material must contain both input and source map");
      }
      verifiedActualInput =
          verifiedActualInput == null ? null : verifiedActualInput.deepCopy();
      verifiedSourceMap = verifiedSourceMap == null ? null : verifiedSourceMap.deepCopy();
    }

    /** Creates a task recipe whose source material remains unavailable to the typed seam. */
    public Task(ObjectNode task) {
      this(task, null, null);
    }

    @Override
    public ObjectNode task() {
      return task.deepCopy();
    }

    /** Whether the owning frozen-material boundary supplied both private recipe values. */
    public boolean hasVerifiedSourceRecipe() {
      return verifiedActualInput != null;
    }

    public ObjectNode verifiedActualInput() {
      if (verifiedActualInput == null) {
        throw new IllegalStateException("REFINEMENT_VERIFIED_SOURCE_RECIPE_UNAVAILABLE");
      }
      return verifiedActualInput.deepCopy();
    }

    public ObjectNode verifiedSourceMap() {
      if (verifiedSourceMap == null) {
        throw new IllegalStateException("REFINEMENT_VERIFIED_SOURCE_RECIPE_UNAVAILABLE");
      }
      return verifiedSourceMap.deepCopy();
    }
  }

  /**
   * Frozen request material ready for a later bounded provider dispatch.
   *
   * <p>The source map remains private to the program. It is a map of registered material, not a
   * statement that paths or digests alone prove the underlying source bytes.
   */
  public static final class PreparedRead {
    private final StructuredModelRequest request;
    private final ObjectNode input;
    private final ObjectNode schema;
    private final ObjectNode sourceMap;
    private final long presentedUtf8Bytes;

    public PreparedRead(
        StructuredModelRequest request,
        ObjectNode input,
        ObjectNode schema,
        ObjectNode sourceMap,
        long presentedUtf8Bytes) {
      this.request = Objects.requireNonNull(request, "structured model request");
      this.input = Objects.requireNonNull(input, "prepared input").deepCopy();
      this.schema = Objects.requireNonNull(schema, "prepared schema").deepCopy();
      this.sourceMap = Objects.requireNonNull(sourceMap, "prepared source map").deepCopy();
      if (presentedUtf8Bytes != request.presentedUtf8Bytes()) {
        throw invalid("prepared request byte measurement does not match its actual request");
      }
      this.presentedUtf8Bytes = presentedUtf8Bytes;
    }

    public StructuredModelRequest request() {
      return request;
    }

    public ObjectNode input() {
      return input.deepCopy();
    }

    public ObjectNode schema() {
      return schema.deepCopy();
    }

    public ObjectNode sourceMap() {
      return sourceMap.deepCopy();
    }

    public long presentedUtf8Bytes() {
      return presentedUtf8Bytes;
    }
  }

  /**
   * One saved second-layer raw/model result. Semantic validity remains a later consumer concern.
   */
  public static final class ReadingResult {
    public static final String VERSION = "ontology-refinement-reading-result-v1";
    private static final Set<String> FIELDS =
        Set.of(
            "schemaVersion",
            "taskKey",
            "kind",
            "request",
            "rawResponse",
            "response",
            "diagnostics",
            "metadata");
    private final ObjectNode value;

    public ReadingResult(ObjectNode value) {
      ObjectNode checked = Objects.requireNonNull(value, "refinement reading result").deepCopy();
      requireFields(checked, FIELDS, "refinement reading result");
      if (!VERSION.equals(requiredText(checked, "schemaVersion"))) {
        throw invalid("unsupported refinement reading result version");
      }
      requiredText(checked, "taskKey");
      requiredText(checked, "kind");
      requireObjectOrNull(checked, "request", "refinement reading request");
      requireObjectOrNull(checked, "rawResponse", "refinement reading raw response");
      requireObjectOrNull(checked, "response", "refinement reading response");
      requireArray(checked, "diagnostics", "refinement reading diagnostics");
      requireObjectOrNull(checked, "metadata", "refinement reading metadata");
      this.value = checked;
    }

    public static ReadingResult reopen(ObjectNode value) {
      return new ReadingResult(value);
    }

    public ObjectNode toJson() {
      return value.deepCopy();
    }
  }

  /**
   * Closed persisted effective-catalog value for publication and reading projection.
   *
   * <p>It retains the supplied full facets, raw-artifact addresses, decisions, and projection
   * data. It deliberately does not pronounce a business conclusion semantically valid.
   */
  public static final class EffectiveCatalog {
    public static final String VERSION = "ontology-refinement-catalog-v1";
    public static final String VERSION_V2 = "ontology-refinement-catalog-v2";
    private static final Set<String> FIELDS =
        Set.of(
            "schemaVersion",
            "fixtureKind",
            "sourceBasis",
            "scope",
            "baseCheckpoint",
            "metadata",
            "objects",
            "detailLines",
            "relations",
            "actions",
            "rules",
            "measures",
            "metrics",
            "dimensions",
            "effects",
            "processes",
            "issues",
            "isolated",
            "quarantined",
            "rawArtifacts",
            "decisions",
            "agentDecisions",
            "modelDecisions",
            "projectionData");
    private final ObjectNode value;

    public EffectiveCatalog(ObjectNode value) {
      ObjectNode checked = Objects.requireNonNull(value, "effective refinement catalog").deepCopy();
      Set<String> fields = fieldNames(checked);
      if (!FIELDS.containsAll(fields)) {
        throw invalid("effective refinement catalog has unsupported fields");
      }
      String version = requiredText(checked, "schemaVersion");
      if (!VERSION.equals(version) && !VERSION_V2.equals(version)) {
        throw invalid("unsupported effective refinement catalog version");
      }
      for (String array :
          List.of(
              "objects",
              "detailLines",
              "relations",
              "issues",
              "isolated",
              "quarantined",
              "rawArtifacts")) {
        requireArray(checked, array, "effective refinement catalog " + array);
      }
      for (String optionalArray :
          List.of(
              "actions",
              "rules",
              "measures",
              "metrics",
              "dimensions",
              "effects",
              "processes",
              "decisions",
              "agentDecisions",
              "modelDecisions")) {
        if (checked.has(optionalArray)) {
          requireArray(checked, optionalArray, "effective refinement catalog " + optionalArray);
        }
      }
      if (checked.has("sourceBasis")) validateSourceBasis(requiredObject(checked, "sourceBasis"));
      if (checked.has("scope")) Scope.reopen(requiredObject(checked, "scope"));
      if (checked.has("baseCheckpoint")) {
        validateBaseCheckpoint(
            requiredObject(checked, "baseCheckpoint"),
            VERSION_V2.equals(version),
            checked.has("scope") ? Scope.reopen(requiredObject(checked, "scope")) : null);
      }
      if (checked.has("metadata")) requireObjectOrNull(checked, "metadata", "effective catalog metadata");
      if (checked.has("projectionData")) {
        requireObjectOrNull(checked, "projectionData", "effective catalog projection data");
      }
      if (VERSION_V2.equals(version)) {
        validateCanonicalCatalogProjection(checked);
      } else if (checked.path("projectionData").has("taskDispositions")) {
        throw invalid("catalog v1 does not support task dispositions");
      }
      this.value = checked;
    }

    private static void validateCanonicalCatalogProjection(ObjectNode catalog) {
      Scope scope = Scope.reopen(requiredObject(catalog, "scope"));
      requiredObject(catalog, "sourceBasis");
      ObjectNode projection = requiredObject(catalog, "projectionData");
      Set<String> projectionFields =
          new HashSet<>(Set.of("candidateRecords", "unadoptedRecords", "taskDispositions"));
      if (!fieldNames(projection).equals(projectionFields)) {
        projectionFields.addAll(
            Set.of(
                "supplementReviewReceipt",
                "supplementEvidenceIndex",
                "supplementRelationBindings",
                "supplementBusinessScopes",
                "supplementDecisionLineage",
                "supplementReadings",
                "supplementRejectedDecisions",
                "supplementRefinementMappings"));
        if (projection.has("supplementOverlayCounts")) {
          projectionFields.add("supplementOverlayCounts");
        }
        requireFields(projection, projectionFields, "catalog v2 projection data");
        requiredObject(projection, "supplementReviewReceipt");
        for (String field :
            List.of(
                "supplementEvidenceIndex",
                "supplementRelationBindings",
                "supplementBusinessScopes",
                "supplementDecisionLineage",
                "supplementReadings",
                "supplementRejectedDecisions",
                "supplementRefinementMappings")) {
          requiredArray(projection, field);
        }
        if (projection.has("supplementOverlayCounts")) {
          requiredObject(projection, "supplementOverlayCounts");
        }
      }
      requiredArray(projection, "candidateRecords");
      requiredArray(projection, "unadoptedRecords");
      Set<String> tasks = new HashSet<>();
      for (JsonNode node : requiredArray(projection, "taskDispositions")) {
        ObjectNode disposition = requiredObject(node, "task disposition");
        String state = requiredText(disposition, "answerState");
        boolean inStage = !"NOT_IN_STAGE".equals(state);
        requireFields(disposition, inStage
            ? Set.of("taskRef", "answerState", "publishedStatus", "candidates", "rawArtifacts")
            : Set.of("taskRef", "answerState", "candidates", "rawArtifacts"), "task disposition");
        String taskRef = requiredText(disposition, "taskRef");
        if (!scope.contains(taskRef) || !tasks.add(taskRef)) {
          throw invalid("task disposition identity is invalid: " + taskRef);
        }
        if (inStage) {
          if (!"PRESENT".equals(state) && !"MISSING_RESPONSE".equals(state)) {
            throw invalid("task disposition answer state is invalid");
          }
          validateStatusPresence(requiredText(disposition, "publishedStatus"), "PRESENT".equals(state));
        }
        ArrayNode rawArtifacts = requiredArray(disposition, "rawArtifacts");
        validateRawArtifacts(rawArtifacts);
        for (JsonNode artifact : rawArtifacts) {
          if (!taskRef.equals(requiredText(requiredObject(artifact, "raw artifact"), "taskRef"))) {
            throw invalid("task disposition raw artifact identity is invalid");
          }
        }
        Set<String> sources = new HashSet<>();
        for (JsonNode item : requiredArray(disposition, "candidates")) {
          ObjectNode candidate = requiredObject(item, "task candidate identity");
          requireFields(candidate, Set.of("taskRef", "kind", "sourceKind", "responseFingerprint",
              "inputFingerprint", "recordKeys", "rawParts", "privateMetadata", "outcomeMetadata",
              "sourceMapRefs", "sourceMaps"), "task candidate identity");
          String source = requiredText(candidate, "sourceKind");
          if (!taskRef.equals(requiredText(candidate, "taskRef"))
              || (!CANONICAL.equals(source) && !PRIVATE_V2.equals(source)) || !sources.add(source)) {
            throw invalid("task candidate identity is invalid");
          }
          ontologyKind(requiredText(candidate, "kind"));
          String fingerprint = nullableHash(candidate, "responseFingerprint");
          nullableHash(candidate, "inputFingerprint");
          for (JsonNode key : requiredArray(candidate, "recordKeys")) {
            validateRecordKey(requiredObject(key, "record key"), fingerprint, source);
          }
          requiredArray(candidate, "rawParts");
          nullableObjectValue(candidate, "privateMetadata");
          nullableObjectValue(candidate, "outcomeMetadata");
          textArray(candidate, "sourceMapRefs");
          requiredArray(candidate, "sourceMaps");
        }
      }
    }

    public static EffectiveCatalog reopen(ObjectNode value) {
      return new EffectiveCatalog(value);
    }

    public ObjectNode toJson() {
      return value.deepCopy();
    }
  }

  /**
   * Preverified private-V2 receipt content supplied by the owning saved-artifact boundary.
   *
   * <p>This constructor validates the closed receipt shape and retains the supplied snapshot. It
   * deliberately performs no filesystem I/O and makes no assertion that a declared path was
   * opened by this class.
   */
  public static final class ImportReceipt {
    private final ObjectNode verifiedSnapshot;

    public ImportReceipt(ObjectNode verifiedSnapshot) {
      validateReceipt(Objects.requireNonNull(verifiedSnapshot, "verified import snapshot"));
      this.verifiedSnapshot = verifiedSnapshot.deepCopy();
    }

    public ObjectNode verifiedSnapshot() {
      return verifiedSnapshot.deepCopy();
    }
  }

  /** Origin of the complete input, distinct from the immutable frozen source basis. */
  public enum InputOrigin {
    CANONICAL_PUBLICATION,
    PRIVATE_EXPERIMENT_V2,
    MIXED
  }

  static OntologyRefinementInput readCanonicalWire(
      ObjectNode first,
      List<ObjectNode> joint,
      ObjectNode sourceMap,
      Scope scope,
      Budget budget) {
    Objects.requireNonNull(first, "synthetic canonical first projection");
    Objects.requireNonNull(joint, "synthetic canonical joint projections");
    Objects.requireNonNull(sourceMap, "synthetic source map");
    Objects.requireNonNull(scope, "scope");
    Objects.requireNonNull(budget, "budget");
    requireFixture(
        first,
        "ontology-refinement-canonical-base-v1",
        Set.of("schemaVersion", "fixtureKind", "inputOrigin", "sourceBasis", "checkpoint", "records"),
        "synthetic canonical first projection");
    if (!CANONICAL.equals(requiredText(first, "inputOrigin"))) {
      throw invalid("synthetic first projection origin is invalid");
    }
    ObjectNode root = emptyRoot(
        requiredObject(first, "sourceBasis").deepCopy(),
        CANONICAL,
        scope,
        budget,
        requiredObject(first, "checkpoint").deepCopy());
    ArrayNode sourceMaps = requiredArray(root, "sourceMaps");
    sourceMaps.add(sourceMap("canonical-source-map", sourceMap));
    Set<String> identities = new HashSet<>();
    for (JsonNode record : requiredArray(first, "records")) {
      addSyntheticCanonicalRecord(
          root, requiredObject(record, "synthetic canonical record"), scope, identities);
    }
    for (ObjectNode outcome : joint) {
      addSyntheticJointRecord(root, outcome, scope, identities);
    }
    return new OntologyRefinementInput(root);
  }

  private static ObjectNode emptyRoot(
      ObjectNode sourceBasis,
      String inputOrigin,
      Scope scope,
      Budget budget,
      ObjectNode baseCheckpoint) {
    ObjectNode root = JsonNodeFactory.instance.objectNode();
    root.put("schemaVersion", VERSION);
    root.set("sourceBasis", sourceBasis.deepCopy());
    root.put("inputOrigin", inputOrigin);
    root.set("scope", scope.toJson());
    root.set("budget", budget.toJson());
    root.set("baseCheckpoint", baseCheckpoint.deepCopy());
    root.putArray("records");
    root.putArray("sourceMaps");
    root.putArray("rawArtifacts");
    root.putNull("importReceipt");
    root.putArray("sourceSelections");
    return root;
  }

  private static ObjectNode canonicalCheckpoint(OntologyUseCheckpoint first) {
    ObjectNode result = JsonNodeFactory.instance.objectNode();
    result.set("checkpoint", OntologyPublicationSupport.metadataNode(first.checkpoint()));
    result.set("evidencePublication", OntologyPublicationSupport.metadataNode(first.evidencePublication()));
    result.set("controls", OntologyPublicationSupport.metadataNode(first.controls()));
    result.set("selection", OntologyPublicationSupport.metadataNode(first.selection()));
    return result;
  }

  /** Projects a selected published outcome using the same scoped-catalog record rules. */
  static ObjectNode canonicalSourceRecord(OntologyUsePublishedOutcome outcome, Scope scope) {
    Objects.requireNonNull(scope, "canonical source scope");
    ObjectNode root = JsonNodeFactory.instance.objectNode();
    root.putArray("records");
    ArrayNode maps = JsonNodeFactory.instance.arrayNode();
    addCanonicalOutcome(root, outcome, scope, new HashSet<>(), null, maps, true);
    return ((ObjectNode) root.path("records").get(0)).deepCopy();
  }

  private static void addCanonicalOutcome(
      ObjectNode root,
      OntologyUsePublishedOutcome outcome,
      Scope scope,
      Set<String> identities,
      String baseSourceMapRef,
      ArrayNode sourceMaps,
      boolean scopedReferenceResolution) {
    Objects.requireNonNull(outcome, "canonical outcome");
    String taskRef = outcome.taskRef();
    if (!scope.contains(taskRef)) {
      throw invalid("canonical task is outside frozen scope: " + taskRef);
    }
    if (!identities.add(CANONICAL + "\u0000" + taskRef)) {
      throw invalid("duplicate canonical task identity: " + taskRef);
    }
    ObjectNode payload = outcome.response().map(response -> response.toJson()).orElse(null);
    List<ObjectNode> keys = new ArrayList<>();
    if (payload != null) {
      for (OntologyRecordRef reference :
          OntologyUsePrerequisites.completeRecordDirectory(taskRef, outcome.kind(), payload)) {
        keys.add(recordKey(reference, outcome.responseFingerprint()));
      }
    }
    List<String> sourceMapRefs = new ArrayList<>();
    if (baseSourceMapRef != null) sourceMapRefs.add(baseSourceMapRef);
    ObjectNode outcomeSourceMap = outcome.sourceMap();
    if (outcomeSourceMap != null) {
      String outcomeRef = "canonical-outcome:" + taskRef;
      sourceMaps.add(sourceMap(outcomeRef, outcomeSourceMap));
      sourceMapRefs.add(outcomeRef);
    }
    ObjectNode privateMetadata = null;
    if (scopedReferenceResolution && outcome.response().isPresent()
        && "urn:sourceanalysis:ontology-reference-response-v3"
            .equals(outcome.response().get().schemaVersion())) {
      ObjectNode resolution = OntologyUseResponse
          .resolveReferenceV3(outcome.response().get(), outcomeSourceMap).toJson();
      privateMetadata = JsonNodeFactory.instance.objectNode();
      ObjectNode handoff = privateMetadata.putObject("referenceResolution");
      for (String field : List.of("schemaVersion", "taskRef", "responseFingerprint",
          "sourceMapSha256", "relations")) {
        handoff.set(field, resolution.path(field).deepCopy());
      }
    }
    ObjectNode validation = outcome.validation();
    requiredArray(root, "records")
        .add(
            record(
                taskRef,
                outcome.kind(),
                CANONICAL,
                outcome.responseFingerprint(),
                outcome.inputFingerprint(),
                keys,
                payload,
                validation,
                nullableCopy(validation.get("admissionState")),
                outcome.completeMetadata(),
                JsonNodeFactory.instance.arrayNode(),
                List.of(),
                privateMetadata,
                sourceMapRefs));
  }

  private static void addSyntheticCanonicalRecord(
      ObjectNode root, ObjectNode source, Scope scope, Set<String> identities) {
    requireFields(
        source,
        Set.of("recordKey", "kind", "sourceKind", "legacyValidation", "payload"),
        "synthetic canonical record");
    if (!CANONICAL.equals(requiredText(source, "sourceKind"))) {
      throw invalid("synthetic canonical record has an invalid source kind");
    }
    OntologyUseKind kind = ontologyKind(requiredText(source, "kind"));
    ObjectNode recordKey = requiredObject(source, "recordKey");
    String taskRef = requiredText(recordKey, "taskRef");
    if (!scope.contains(taskRef)) {
      throw invalid("synthetic canonical task is outside frozen scope: " + taskRef);
    }
    if (!identities.add(CANONICAL + "\u0000" + taskRef)) {
      throw invalid("duplicate synthetic canonical task identity: " + taskRef);
    }
    String responseFingerprint = requiredHash(recordKey, "responseFingerprint");
    ObjectNode payload = requiredObject(source, "payload");
    if (!kind.name().equals(requiredText(payload, "kind"))) {
      throw invalid("synthetic canonical payload kind does not match its record");
    }
    requiredArray(root, "records")
        .add(
            record(
                taskRef,
                kind,
                CANONICAL,
                responseFingerprint,
                null,
                List.of(normalizedRecordKey(recordKey, responseFingerprint)),
                payload,
                requiredObject(source, "legacyValidation"),
                nullableCopy(source.path("legacyValidation").get("admissionState")),
                null,
                JsonNodeFactory.instance.arrayNode(),
                List.of(),
                null,
                List.of("canonical-source-map")));
  }

  private static void addSyntheticJointRecord(
      ObjectNode root, ObjectNode source, Scope scope, Set<String> identities) {
    requireFixture(
        source,
        OntologyUsePublishedOutcome.VERSION,
        Set.of(
            "schemaVersion",
            "fixtureKind",
            "inputOrigin",
            "taskRef",
            "kind",
            "status",
            "recordKeys",
            "legacyValidation",
            "payload"),
        "synthetic joint outcome");
    if (!CANONICAL.equals(requiredText(source, "inputOrigin"))) {
      throw invalid("synthetic joint outcome origin is invalid");
    }
    String taskRef = requiredText(source, "taskRef");
    if (!scope.contains(taskRef)) {
      throw invalid("synthetic joint task is outside frozen scope: " + taskRef);
    }
    if (!identities.add(CANONICAL + "\u0000" + taskRef)) {
      throw invalid("duplicate synthetic joint task identity: " + taskRef);
    }
    OntologyUseKind kind = ontologyKind(requiredText(source, "kind"));
    ObjectNode payload = requiredObject(source, "payload");
    if (!kind.name().equals(requiredText(payload, "kind"))) {
      throw invalid("synthetic joint payload kind does not match its record");
    }
    List<ObjectNode> keys = new ArrayList<>();
    for (JsonNode key : requiredArray(source, "recordKeys")) {
      keys.add(normalizedRecordKey(requiredObject(key, "synthetic joint record key"), null));
    }
    requiredArray(root, "records")
        .add(
            record(
                taskRef,
                kind,
                CANONICAL,
                null,
                null,
                keys,
                payload,
                requiredObject(source, "legacyValidation"),
                nullableCopy(source.path("legacyValidation").get("admissionState")),
                null,
                JsonNodeFactory.instance.arrayNode(),
                List.of(),
                null,
                List.of("canonical-source-map")));
  }

  private static ObjectNode record(
      String taskRef,
      OntologyUseKind kind,
      String sourceKind,
      String responseFingerprint,
      String inputFingerprint,
      List<ObjectNode> recordKeys,
      ObjectNode payload,
      ObjectNode legacyValidation,
      JsonNode legacyAdmission,
      ObjectNode outcomeMetadata,
      ArrayNode rawParts,
      List<String> dependencyTaskRefs,
      ObjectNode privateMetadata,
      List<String> sourceMapRefs) {
    ObjectNode result = JsonNodeFactory.instance.objectNode();
    result.put("taskRef", taskRef);
    result.put("kind", kind.name());
    result.put("sourceKind", sourceKind);
    nullableText(result, "responseFingerprint", responseFingerprint);
    nullableText(result, "inputFingerprint", inputFingerprint);
    ArrayNode keys = result.putArray("recordKeys");
    recordKeys.forEach(key -> keys.add(key.deepCopy()));
    nullableObject(result, "payload", payload);
    nullableObject(result, "legacyValidation", legacyValidation);
    nullableNode(result, "legacyAdmission", legacyAdmission);
    nullableObject(result, "outcomeMetadata", outcomeMetadata);
    result.set("rawParts", rawParts.deepCopy());
    ArrayNode dependencies = result.putArray("dependencyTaskRefs");
    dependencyTaskRefs.forEach(dependencies::add);
    nullableObject(result, "privateMetadata", privateMetadata);
    ArrayNode maps = result.putArray("sourceMapRefs");
    sourceMapRefs.forEach(maps::add);
    return result;
  }

  private static ObjectNode recordKey(OntologyRecordRef reference, String responseFingerprint) {
    return recordKey(
        reference.taskRef(), reference.category(), reference.path(), responseFingerprint);
  }

  private static ObjectNode recordKey(
      String taskRef, String category, String path, String responseFingerprint) {
    return JsonNodeFactory.instance
        .objectNode()
        .put("taskRef", taskRef)
        .put("category", category)
        .put("path", path)
        .put("responseFingerprint", responseFingerprint);
  }

  private static ObjectNode normalizedRecordKey(ObjectNode source, String responseFingerprint) {
    Set<String> fields = fieldNames(source);
    if (!fields.equals(Set.of("taskRef", "category", "path")) && !fields.equals(RECORD_KEY_FIELDS)) {
      throw invalid("record key has unsupported fields");
    }
    ObjectNode result = JsonNodeFactory.instance.objectNode();
    result.put("taskRef", requiredText(source, "taskRef"));
    result.put("category", requiredText(source, "category"));
    result.put("path", requiredText(source, "path"));
    JsonNode fingerprint = source.get("responseFingerprint");
    if (fingerprint != null && !fingerprint.isNull()) {
      result.put("responseFingerprint", requiredHash(source, "responseFingerprint"));
    } else if (responseFingerprint == null) {
      result.putNull("responseFingerprint");
    } else {
      result.put("responseFingerprint", responseFingerprint);
    }
    return result;
  }

  private static ObjectNode sourceMap(String reference, ObjectNode value) {
    return JsonNodeFactory.instance
        .objectNode()
        .put("ref", requiredText(reference, "source map reference"))
        .set("value", Objects.requireNonNull(value, "source map value").deepCopy());
  }

  private static ObjectNode importSummary(ObjectNode receipt) {
    ObjectNode summary = JsonNodeFactory.instance.objectNode();
    String version = receiptVersion(receipt);
    Set<String> fields = IMPORT_RECEIPT_V1.equals(version) ? IMPORT_SUMMARY_V1_FIELDS : IMPORT_SUMMARY_V2_FIELDS;
    for (String field : fields) {
      if (IMPORT_RECEIPT_V2.equals(version) && "itemCount".equals(field)) {
        summary.put(field, requiredArray(receipt, "items").size());
      } else if (IMPORT_RECEIPT_V2.equals(version) && "compositeCount".equals(field)) {
        summary.put(field, requiredArray(receipt, "composites").size());
      } else if (IMPORT_RECEIPT_V2.equals(version) && "partCount".equals(field)) {
        summary.put(field, requiredArray(receipt, "parts").size());
      } else {
        JsonNode value = receipt.get(field);
        if (value == null) {
          throw invalid("private receipt summary is missing " + field);
        }
        summary.set(field, value.deepCopy());
      }
    }
    return summary;
  }

  private static void rebuildSourceSelections(ObjectNode root) {
    Map<String, LinkedHashSet<String>> sources = new HashMap<>();
    for (JsonNode node : requiredArray(root, "records")) {
      ObjectNode record = requiredObject(node, "refinement record");
      sources
          .computeIfAbsent(requiredText(record, "taskRef"), ignored -> new LinkedHashSet<>())
          .add(requiredText(record, "sourceKind"));
    }
    ArrayNode selections = JsonNodeFactory.instance.arrayNode();
    sources.entrySet().stream()
        .filter(entry -> entry.getValue().size() > 1)
        .sorted(Map.Entry.comparingByKey())
        .forEach(
            entry -> {
              ObjectNode selection = selections.addObject();
              selection.put("taskRef", entry.getKey());
              ArrayNode available = selection.putArray("availableSources");
              entry.getValue().stream().sorted().forEach(available::add);
              selection.putNull("selectedSourceKind");
            });
    root.set("sourceSelections", selections);
  }

  private static void validateRoot(ObjectNode root) {
    String version = requiredText(root, "schemaVersion");
    if (VERSION.equals(version)) {
      requireFields(root, ROOT_FIELDS, "refinement input");
    } else if (VERSION_V2.equals(version)) {
      Set<String> fields = new HashSet<>(ROOT_FIELDS);
      fields.add("publishedStage");
      requireFields(root, fields, "refinement input v2");
    } else {
      throw invalid("unsupported refinement input version");
    }
    validateSourceBasis(requiredObject(root, "sourceBasis"));
    InputOrigin origin = inputOrigin(requiredText(root, "inputOrigin"));
    Scope scope = Scope.reopen(requiredObject(root, "scope"));
    Budget.reopen(requiredObject(root, "budget"));
    ObjectNode baseCheckpoint = requiredObject(root, "baseCheckpoint");
    validateBaseCheckpoint(baseCheckpoint, VERSION_V2.equals(version), scope);
    Set<String> sourceMapRefs = validateSourceMaps(requiredArray(root, "sourceMaps"));
    Set<String> recordIdentities = new HashSet<>();
    Set<String> sources = new HashSet<>();
    for (JsonNode node : requiredArray(root, "records")) {
      ObjectNode record = requiredObject(node, "refinement record");
      validateRecord(record, scope, sourceMapRefs, recordIdentities);
      sources.add(requiredText(record, "sourceKind"));
    }
    validateRawArtifacts(requiredArray(root, "rawArtifacts"));
    validateImportSummary(root.get("importReceipt"), requiredObject(root, "sourceBasis"));
    validateImportSummaryScope(root.get("importReceipt"), scope);
    validateSourceSelections(requiredArray(root, "sourceSelections"), scope, sources);
    if (VERSION_V2.equals(version)) {
      validatePublishedStage(root, scope);
      if (Set.of(SCOPED_BASE_V1, SCOPED_BASE_V2)
          .contains(baseCheckpoint.path("schemaVersion").asText())) {
        ObjectNode stage = requiredObject(root, "publishedStage");
        if (!textArray(baseCheckpoint, "finalTaskRefs").equals(textArray(stage, "finalTaskRefs"))
            || !textArray(baseCheckpoint, "stageTaskRefs")
                .equals(textArray(stage, "stageTaskRefs"))) {
          throw invalid("published stage disagrees with scoped base selection");
        }
        Set<String> canonicalTasks = new HashSet<>();
        for (JsonNode node : requiredArray(root, "records")) {
          ObjectNode record = requiredObject(node, "refinement record");
          if (CANONICAL.equals(requiredText(record, "sourceKind"))) {
            canonicalTasks.add(requiredText(record, "taskRef"));
          }
        }
        Set<String> expectedTasks = new HashSet<>(textArray(stage, "stageTaskRefs"));
        if (SCOPED_BASE_V2.equals(baseCheckpoint.path("schemaVersion").asText())) {
          String stageKind = requiredText(baseCheckpoint, "stageProfile");
          for (String prior : textArray(baseCheckpoint, "priorTaskRefs")) {
            String priorKind = requiredText(canonicalRecord(root, prior), "kind");
            if (!scope.contains(prior)
                || !expectedTasks.add(prior)
                || !("LOCAL".equals(priorKind)
                    || ("BUSINESS_BINDING".equals(stageKind)
                        && Set.of("COMPUTATION", "REFERENCE").contains(priorKind)))) {
              throw invalid("typed catalog prior must be a disjoint permitted final task");
            }
          }
          Set<String> actualKinds = new HashSet<>();
          for (JsonNode outcome : requiredArray(stage, "outcomes")) {
            String outcomeKind = requiredText(requiredObject(outcome, "outcome"), "kind");
            actualKinds.add(outcomeKind);
            if (!"MIXED_CATALOG".equals(stageKind) && !stageKind.equals(outcomeKind)) {
              throw invalid("typed catalog stage outcome kind is invalid");
            }
          }
          if ("MIXED_CATALOG".equals(stageKind)
              && !actualKinds.stream().sorted().toList().equals(textArray(baseCheckpoint, "stageKinds"))) {
            throw invalid("mixed catalog stage kinds disagree with published outcomes");
          }
        }
        if (!canonicalTasks.equals(expectedTasks)) {
          throw invalid(
              "canonical tasks must equal scoped published stage tasks and verified priors");
        }
      }
    }
    if (origin == InputOrigin.CANONICAL_PUBLICATION && !sources.equals(Set.of(CANONICAL))) {
      throw invalid("canonical input contains a noncanonical record");
    }
    if (origin == InputOrigin.PRIVATE_EXPERIMENT_V2 && !sources.equals(Set.of(PRIVATE_V2))) {
      throw invalid("private input contains a nonprivate record");
    }
    if (origin == InputOrigin.MIXED
        && (!sources.contains(CANONICAL)
            || (!sources.contains(PRIVATE_V2) && root.path("importReceipt").isNull()))) {
      throw invalid("mixed input must retain canonical data and a private candidate or raw receipt");
    }
  }

  private static ObjectNode canonicalRecord(ObjectNode root, String taskRef) {
    for (JsonNode node : requiredArray(root, "records")) {
      ObjectNode record = requiredObject(node, "refinement record");
      if (taskRef.equals(requiredText(record, "taskRef"))
          && CANONICAL.equals(requiredText(record, "sourceKind"))) return record;
    }
    throw invalid("published stage lacks canonical record: " + taskRef);
  }

  private static void validatePublishedStage(ObjectNode root, Scope scope) {
    ObjectNode stage = requiredObject(root, "publishedStage");
    requireFields(stage, Set.of("finalTaskRefs", "stageTaskRefs", "outcomes"), "published stage");
    List<String> finalRefs = textArray(stage, "finalTaskRefs");
    List<String> stageRefs = textArray(stage, "stageTaskRefs");
    requireScope(scope, finalRefs, "final task");
    requireScope(scope, stageRefs, "stage task");
    if (!new HashSet<>(finalRefs).containsAll(stageRefs)) {
      throw invalid("stage tasks must belong to final selection");
    }
    Set<String> actual = new HashSet<>();
    for (JsonNode node : requiredArray(stage, "outcomes")) {
      ObjectNode state = requiredObject(node, "published outcome state");
      requireFields(state, Set.of("taskRef", "kind", "status", "responseFingerprint", "responsePresent"),
          "published outcome state");
      String taskRef = requiredText(state, "taskRef");
      if (!actual.add(taskRef)) throw invalid("duplicate published outcome: " + taskRef);
      String kind = ontologyKind(requiredText(state, "kind")).name();
      String fingerprint = requiredHash(state, "responseFingerprint");
      JsonNode presence = state.get("responsePresent");
      if (presence == null || !presence.isBoolean()) throw invalid("responsePresent must be boolean");
      validateStatusPresence(requiredText(state, "status"), presence.booleanValue());
      ObjectNode record = canonicalRecord(root, taskRef);
      JsonNode payload = record.get("payload");
      if (!kind.equals(requiredText(record, "kind"))
          || !fingerprint.equals(nullableHash(record, "responseFingerprint"))
          || presence.booleanValue() != (payload instanceof ObjectNode)) {
        throw invalid("published outcome disagrees with canonical record: " + taskRef);
      }
      String actualFingerprint = presence.booleanValue() ? payloadFingerprint(payload) : EMPTY_SHA256;
      if (!fingerprint.equals(actualFingerprint)) {
        throw invalid("published response fingerprint disagrees with canonical payload: " + taskRef);
      }
    }
    if (!actual.equals(new HashSet<>(stageRefs))) {
      throw invalid("published outcome refs must equal stage task refs");
    }
  }

  private static void validateStatusPresence(String statusText, boolean responsePresent) {
    OntologyUseJobOutcome.Status status;
    try {
      status = OntologyUseJobOutcome.Status.valueOf(statusText);
    } catch (IllegalArgumentException failure) {
      throw invalid("published outcome status is invalid");
    }
    boolean expectedPresence = switch (status) {
      case SUCCEEDED, REUSED -> true;
      case INVALID_CONTRACT, PROVIDER_FAILED, CAPACITY_BLOCKED, UNCERTAIN_STARTED,
          BLOCKED_BY_DEPENDENCY -> false;
      default -> throw invalid("published outcome status is invalid");
    };
    if (responsePresent != expectedPresence) {
      throw invalid("published outcome status disagrees with response presence");
    }
  }

  private static String payloadFingerprint(JsonNode payload) {
    try {
      byte[] bytes = new CanonicalJsonCodec().encodeCanonical(payload).copyToByteArray();
      return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
    } catch (NoSuchAlgorithmException failure) {
      throw new IllegalStateException("SHA-256 is unavailable", failure);
    }
  }

  private static void validateSourceBasis(ObjectNode sourceBasis) {
    decodeSourceBasis(sourceBasis);
  }

  private static boolean sameSourceBasis(ObjectNode left, ObjectNode right) {
    return decodeSourceBasis(left).equals(decodeSourceBasis(right));
  }

  private static SelectedSourceBasis decodeSourceBasis(ObjectNode sourceBasis) {
    try {
      SelectedSourceBasis decoded = OntologyRuntimeCodec.decodeSelectedSourceBasis(sourceBasis);
      if (!OntologyRuntimeCodec.encodeSelectedSourceBasis(decoded).equals(sourceBasis)) {
        throw invalid("runtime sourceBasis does not round-trip exactly");
      }
      return decoded;
    } catch (IllegalArgumentException runtimeWireInvalid) {
      try {
        SelectedSourceBasis decoded =
            OntologyPublicationSupport.metadataValue(sourceBasis, SelectedSourceBasis.class);
        if (!OntologyPublicationSupport.metadataNode(decoded).equals(sourceBasis)) {
          throw invalid("publication sourceBasis does not round-trip exactly");
        }
        return decoded;
      } catch (IllegalArgumentException publicationMetadataInvalid) {
        throw invalid("sourceBasis is not a complete supported typed source identity");
      }
    }
  }

  private static void validateBaseCheckpoint(
      ObjectNode checkpoint, boolean scopedAllowed, Scope scope) {
    if (checkpoint.isEmpty()) {
      throw invalid("base checkpoint must not be empty");
    }
    if (Set.of(SCOPED_BASE_V1, SCOPED_BASE_V2)
        .contains(checkpoint.path("schemaVersion").asText())) {
      validateScopedBaseCheckpoint(checkpoint, scopedAllowed, scope);
      return;
    }
    Set<String> core = Set.of("checkpoint", "evidencePublication", "controls", "selection");
    Set<String> fields = fieldNames(checkpoint);
    boolean isStructuredCheckpoint =
        checkpoint.has("catalogCheckpoint") || fields.stream().anyMatch(core::contains);
    if (!isStructuredCheckpoint) {
      // Synthetic T01 fixtures predate the typed checkpoint metadata shape.
      return;
    }
    Set<String> expected = new HashSet<>(core);
    expected.add("catalogCheckpoint");
    if (!fields.containsAll(core) || !expected.containsAll(fields)) {
      throw invalid("base checkpoint has unsupported fields");
    }
    if (checkpoint.has("catalogCheckpoint")) {
      try {
        ObjectNode catalogCheckpoint = requiredObject(checkpoint, "catalogCheckpoint");
        ModulePublicationReference reference =
            OntologyPublicationSupport.metadataModuleReference(catalogCheckpoint);
        if (!OntologyPublicationSupport.metadataNode(reference).equals(catalogCheckpoint)) {
          throw invalid("base checkpoint catalog metadata does not round-trip exactly");
        }
      } catch (IllegalArgumentException invalidMetadata) {
        throw invalid("base checkpoint catalog metadata is invalid");
      }
    }
  }

  private static void validateScopedBaseCheckpoint(
      ObjectNode checkpoint, boolean scopedAllowed, Scope scope) {
    boolean typedProfile = SCOPED_BASE_V2.equals(checkpoint.path("schemaVersion").asText());
    boolean mixed = typedProfile && "MIXED_CATALOG".equals(checkpoint.path("stageProfile").asText());
    Set<String> fields =
        new HashSet<>(
            Set.of(
                "schemaVersion",
                "catalogCheckpoint",
                "evidencePublication",
                "controls",
                "scopeReceiptSha256",
                "finalTaskRefs",
                "stageTaskRefs",
                "operation",
                "readingKind"));
    if (typedProfile) fields.addAll(Set.of("stageProfile", "priorTaskRefs"));
    if (mixed) fields.add("stageKinds");
    requireFields(checkpoint, fields, "scoped base checkpoint");
    if (!scopedAllowed
        || !(typedProfile || SCOPED_BASE_V1.equals(requiredText(checkpoint, "schemaVersion")))
        || scope == null
        || !"CATALOG".equals(requiredText(checkpoint, "operation"))) {
      throw invalid("scoped base checkpoint version or operation is invalid");
    }
    requiredHash(checkpoint, "scopeReceiptSha256");
    List<String> finalRefs = textArray(checkpoint, "finalTaskRefs");
    List<String> stageRefs = textArray(checkpoint, "stageTaskRefs");
    if (!scope.taskRefs().equals(finalRefs)
        || stageRefs.isEmpty()
        || !new HashSet<>(finalRefs).containsAll(stageRefs)) {
      throw invalid("scoped base checkpoint selection is invalid");
    }
    JsonNode kind = checkpoint.get("readingKind");
    if (kind == null || !(kind.isNull() || kind.isTextual())) {
      throw invalid("scoped base reading kind is invalid");
    }
    if (kind.isTextual()) ontologyKind(kind.textValue());
    if (typedProfile) {
      if (mixed) {
        List<String> kinds = textArray(checkpoint, "stageKinds");
        if (!kind.isNull()
            || !Set.of("COMPUTATION", "REFERENCE", "BUSINESS_BINDING").containsAll(kinds)
            || (!kinds.contains("REFERENCE") && !kinds.contains("BUSINESS_BINDING"))
            || !kinds.equals(kinds.stream().sorted().toList())) {
          throw invalid("scoped mixed catalog profile is invalid");
        }
      } else if (!Set.of("REFERENCE", "BUSINESS_BINDING")
              .contains(requiredText(checkpoint, "stageProfile"))
          || !kind.isTextual()
          || !requiredText(checkpoint, "stageProfile").equals(kind.textValue())) {
        throw invalid("scoped typed catalog profile is invalid");
      }
    }
    if (typedProfile) textArray(checkpoint, "priorTaskRefs");
    try {
      ObjectNode catalog = requiredObject(checkpoint, "catalogCheckpoint");
      ModulePublicationReference reference =
          OntologyPublicationSupport.metadataModuleReference(catalog);
      if (!OntologyPublicationSupport.metadataNode(reference).equals(catalog)
          || !(reference.address() instanceof AnalysisStepModuleAddress address)
          || address.analysisStepKey() != AnalysisStepKey.REPOSITORY_KNOWLEDGE
          || address.moduleNumber() != 6
          || !"ontology-catalog-publisher".equals(address.moduleKey())) {
        throw invalid("scoped catalog checkpoint metadata is invalid");
      }
      ObjectNode evidence = requiredObject(checkpoint, "evidencePublication");
      AnalysisStepPublicationReference evidenceRef =
          OntologyPublicationSupport.metadataValue(evidence, AnalysisStepPublicationReference.class);
      if (evidenceRef.address() == null
          || evidenceRef.analysisStepArtifactRoot() == null
          || evidenceRef.analysisStepReceiptId() == null
          || evidenceRef.analysisStepReceiptSha256() == null
          || !OntologyPublicationSupport.metadataNode(evidenceRef).equals(evidence)) {
        throw invalid("scoped evidence publication metadata is invalid");
      }
      OntologyPublicationSupport.requireStepIdentity(evidenceRef, 5, "BUSINESS_FLOWS");
      ObjectNode controls = requiredObject(checkpoint, "controls");
      ArtifactControls controlValue =
          OntologyPublicationSupport.metadataValue(controls, ArtifactControls.class);
      if (!OntologyPublicationSupport.metadataNode(controlValue).equals(controls)) {
        throw invalid("scoped controls metadata is invalid");
      }
    } catch (RuntimeException invalidMetadata) {
      throw invalid("scoped base checkpoint metadata is invalid");
    }
  }

  private static void requireObjectOrNull(ObjectNode parent, String field, String description) {
    JsonNode value = parent.get(field);
    if (value == null || !(value.isNull() || value instanceof ObjectNode)) {
      throw invalid(description + " must be an object or null");
    }
  }

  private static void requireArray(ObjectNode parent, String field, String description) {
    if (!(parent.get(field) instanceof ArrayNode)) {
      throw invalid(description + " must be an array");
    }
  }

  private static Set<String> validateSourceMaps(ArrayNode values) {
    Set<String> references = new HashSet<>();
    for (JsonNode node : values) {
      ObjectNode sourceMap = requiredObject(node, "source map");
      requireFields(sourceMap, SOURCE_MAP_FIELDS, "source map");
      String reference = requiredText(sourceMap, "ref");
      if (!references.add(reference) || !(sourceMap.get("value") instanceof ObjectNode)) {
        throw invalid("source maps are invalid");
      }
    }
    return references;
  }

  private static void validateRecord(
      ObjectNode record,
      Scope scope,
      Set<String> sourceMapRefs,
      Set<String> recordIdentities) {
    requireFields(record, RECORD_FIELDS, "refinement record");
    String taskRef = requiredText(record, "taskRef");
    if (!scope.contains(taskRef)) {
      throw invalid("record is outside frozen scope: " + taskRef);
    }
    ontologyKind(requiredText(record, "kind"));
    String sourceKind = requiredText(record, "sourceKind");
    if (!CANONICAL.equals(sourceKind) && !PRIVATE_V2.equals(sourceKind)) {
      throw invalid("record source kind is invalid");
    }
    if (!recordIdentities.add(sourceKind + "\u0000" + taskRef)) {
      throw invalid("duplicate record identity: " + taskRef);
    }
    String responseFingerprint = nullableHash(record, "responseFingerprint");
    nullableHash(record, "inputFingerprint");
    for (JsonNode key : requiredArray(record, "recordKeys")) {
      validateRecordKey(requiredObject(key, "record key"), responseFingerprint, sourceKind);
    }
    ObjectNode payload = nullableObjectValue(record, "payload");
    nullableObjectValue(record, "legacyValidation");
    JsonNode admission = record.get("legacyAdmission");
    if (admission == null) {
      throw invalid("record legacy admission is missing");
    }
    nullableObjectValue(record, "outcomeMetadata");
    ArrayNode rawParts = requiredArray(record, "rawParts");
    List<String> dependencies = textArray(record, "dependencyTaskRefs");
    requireScope(scope, dependencies, "record dependency");
    for (String sourceMapRef : textArray(record, "sourceMapRefs")) {
      if (!sourceMapRefs.contains(sourceMapRef)) {
        throw invalid("record references an unknown source map");
      }
    }
    ObjectNode privateMetadata = nullableObjectValue(record, "privateMetadata");
    if (CANONICAL.equals(sourceKind)) {
      if (!rawParts.isEmpty() || !dependencies.isEmpty()) {
        throw invalid("canonical record contains private import data");
      }
      if (privateMetadata != null) {
        requireFields(privateMetadata, Set.of("referenceResolution"), "canonical private metadata");
        ObjectNode resolution = requiredObject(privateMetadata, "referenceResolution");
        requireFields(resolution, Set.of("schemaVersion", "taskRef", "responseFingerprint",
            "sourceMapSha256", "relations"), "canonical reference resolution");
        if (!"REFERENCE".equals(requiredText(record, "kind"))
            || !"ontology-reference-resolution-v1".equals(requiredText(resolution, "schemaVersion"))
            || !taskRef.equals(requiredText(resolution, "taskRef"))
            || !Objects.equals(responseFingerprint, requiredHash(resolution, "responseFingerprint"))
            || !textArray(record, "sourceMapRefs").contains("canonical-outcome:" + taskRef)) {
          throw invalid("canonical reference resolution identity is invalid");
        }
        requiredHash(resolution, "sourceMapSha256");
        requiredObject(resolution, "relations");
      }
    } else {
      if (privateMetadata == null || (payload == null && rawParts.isEmpty())) {
        throw invalid("private record has neither normalized payload nor physical parts");
      }
      if (payload != null) {
        validatePayloadIdentity(payload, taskRef, requiredText(record, "kind"));
      }
      boolean permitsUnavailableParts = permitsUnavailableParts(privateMetadata);
      for (JsonNode part : rawParts) {
        ObjectNode rawPart = requiredObject(part, "private raw part");
        validatePrivatePart(rawPart, permitsUnavailableParts);
        if (!taskRef.equals(requiredText(rawPart, "logicalTaskRef"))) {
          throw invalid("private raw part does not belong to record task");
        }
      }
    }
  }

  private static void validateRecordKey(
      ObjectNode key, String responseFingerprint, String sourceKind) {
    requireFields(key, RECORD_KEY_FIELDS, "record key");
    String taskRef = requiredText(key, "taskRef");
    String category = requiredText(key, "category");
    String path = requiredText(key, "path");
    if (!PRIVATE_V2.equals(sourceKind) && "associations".equals(category)) {
      throw invalid("canonical record key category is invalid");
    }
    validatePrivateRecordAddress(taskRef, category, path);
    String keyFingerprint = nullableHash(key, "responseFingerprint");
    if (!Objects.equals(responseFingerprint, keyFingerprint)) {
      throw invalid("record key fingerprint does not match its response");
    }
  }

  private static void validateRawArtifacts(ArrayNode rawArtifacts) {
    Set<String> identities = new HashSet<>();
    for (JsonNode node : rawArtifacts) {
      ObjectNode rawArtifact = requiredObject(node, "raw artifact");
      requireFields(rawArtifact, RAW_ARTIFACT_FIELDS, "raw artifact");
      String taskRef = requiredText(rawArtifact, "taskRef");
      requiredText(rawArtifact, "rawBytes");
      requiredText(rawArtifact, "diagnostic");
      if (!identities.add(taskRef + "\u0000" + rawArtifact.path("diagnostic").asText())) {
        throw invalid("duplicate raw artifact identity");
      }
    }
  }

  private static void validateImportSummary(JsonNode value, ObjectNode baseSourceBasis) {
    if (value == null) {
      throw invalid("import receipt field is missing");
    }
    if (value.isNull()) {
      return;
    }
    ObjectNode summary = requiredObject(value, "import receipt");
    String version = receiptVersion(summary);
    if (IMPORT_RECEIPT_V1.equals(version)) {
      requireFields(summary, IMPORT_SUMMARY_V1_FIELDS, "import receipt");
      if (!PRIVATE_V2.equals(requiredText(summary, "inputOrigin"))
          || !COMPOSITE_PARTS_ONLY.equals(requiredText(summary, "combinationRule"))) {
        throw invalid("import receipt identity is invalid");
      }
      requiredText(summary, "experimentVersion");
      requiredText(summary, "scopeFingerprint");
      requiredText(summary, "logicalTaskRef");
      requiredPositiveInteger(summary, "physicalPartCount");
      textArray(summary, "selectedPhysicalPartIds");
      textArray(summary, "dependencyTaskRefs");
      textArray(summary, "partOrder");
      validateSourceScope(requiredObject(summary, "sourceScope"));
      return;
    }
    requireFields(summary, IMPORT_SUMMARY_V2_FIELDS, "import receipt");
    if (!PRIVATE_V2.equals(requiredText(summary, "inputOrigin"))) {
      throw invalid("private batch import summary identity is invalid");
    }
    requiredText(summary, "experimentVersion");
    requiredText(summary, "scopeFingerprint");
    ObjectNode sourceBasis = requiredObject(summary, "sourceBasis");
    validateSourceBasis(sourceBasis);
    if (!sameSourceBasis(baseSourceBasis, sourceBasis)) {
      throw invalid("private batch import summary source basis does not match canonical base");
    }
    validateSourceScope(requiredObject(summary, "sourceScope"));
    requiredPositiveInteger(summary, "itemCount");
    requiredNonnegativeInteger(summary, "compositeCount");
    requiredNonnegativeInteger(summary, "partCount");
  }

  private static void validateImportSummaryScope(JsonNode value, Scope scope) {
    if (value == null || value.isNull()) {
      return;
    }
    ObjectNode summary = requiredObject(value, "import receipt");
    if (!scope.fingerprint().equals(requiredText(summary, "scopeFingerprint"))) {
      throw invalid("import receipt is outside frozen scope");
    }
    if (IMPORT_RECEIPT_V1.equals(receiptVersion(summary))) {
      if (!scope.contains(requiredText(summary, "logicalTaskRef"))) {
        throw invalid("import receipt is outside frozen scope");
      }
      requireScope(scope, textArray(summary, "dependencyTaskRefs"), "import receipt dependency");
    }
  }

  private static void validateSourceSelections(
      ArrayNode selections, Scope scope, Set<String> recordSources) {
    Set<String> tasks = new HashSet<>();
    for (JsonNode node : selections) {
      ObjectNode selection = requiredObject(node, "source selection");
      requireFields(selection, SOURCE_SELECTION_FIELDS, "source selection");
      String taskRef = requiredText(selection, "taskRef");
      if (!scope.contains(taskRef) || !tasks.add(taskRef)) {
        throw invalid("source selection task is invalid");
      }
      List<String> available = textArray(selection, "availableSources");
      if (available.size() < 2 || !available.contains(CANONICAL) || !available.contains(PRIVATE_V2)) {
        throw invalid("source selection does not retain both source candidates");
      }
      JsonNode selected = selection.get("selectedSourceKind");
      if (selected == null || (!selected.isNull() && !available.contains(selected.asText()))) {
        throw invalid("source selection is invalid");
      }
    }
    if (!selections.isEmpty() && !recordSources.containsAll(Set.of(CANONICAL, PRIVATE_V2))) {
      throw invalid("source selection has no corresponding source candidates");
    }
  }

  private static void validateReceipt(ObjectNode receipt) {
    String version = receiptVersion(receipt);
    if (IMPORT_RECEIPT_V1.equals(version)) {
      validateCompositeReadingReceipt(receipt);
    } else {
      validateScopedReadingBatchReceipt(receipt);
    }
    validateRawArtifacts(receipt);
  }

  private static void validateCompositeReadingReceipt(ObjectNode receipt) {
    Set<String> fields = fieldNames(receipt);
    Set<String> accepted = new HashSet<>(RECEIPT_V1_REQUIRED_FIELDS);
    accepted.addAll(RECEIPT_OPTIONAL_FIELDS);
    if (!accepted.containsAll(fields) || !fields.containsAll(RECEIPT_V1_REQUIRED_FIELDS)) {
      throw invalid("private receipt has unsupported fields");
    }
    if (!PRIVATE_V2.equals(requiredText(receipt, "inputOrigin"))
        || !COMPOSITE_PARTS_ONLY.equals(requiredText(receipt, "combinationRule"))) {
      throw invalid("private receipt identity is invalid");
    }
    validateFixtureKind(receipt);
    requiredText(receipt, "experimentVersion");
    requiredText(receipt, "scopeFingerprint");
    requiredText(receipt, "logicalTaskRef");
    int physicalPartCount = requiredPositiveInteger(receipt, "physicalPartCount");
    List<String> selectedPartIds = textArray(receipt, "selectedPhysicalPartIds");
    List<String> partOrder = textArray(receipt, "partOrder");
    if (!selectedPartIds.equals(partOrder) || selectedPartIds.size() > physicalPartCount) {
      throw invalid("private receipt physical part selection is invalid");
    }
    validateSourceScope(requiredObject(receipt, "sourceScope"));
    textArray(receipt, "dependencyTaskRefs");
    Map<String, ObjectNode> parts = partsById(receipt);
    boolean rawOnlyReceipt = parts.isEmpty() && requiredArray(receipt, "composites").isEmpty();
    if (!rawOnlyReceipt && !parts.keySet().equals(new LinkedHashSet<>(selectedPartIds))) {
      throw invalid("private receipt selected part contents are incomplete");
    }
    ArrayNode composites = requiredArray(receipt, "composites");
    if (composites.isEmpty() && !rawOnlyReceipt) {
      throw invalid("private receipt has no composite records");
    }
    Set<String> compositeTasks = new HashSet<>();
    for (JsonNode node : composites) {
      ObjectNode composite = requiredObject(node, "private composite");
      validatePrivateComposite(composite, false);
      String taskRef = requiredText(composite, "taskRef");
      if (!compositeTasks.add(taskRef)
          || !taskRef.equals(requiredText(receipt, "logicalTaskRef"))
          || !selectedPartIds.equals(textArray(composite, "selectedPhysicalPartIds"))
          || physicalPartCount != requiredPositiveInteger(composite, "physicalPartCount")) {
        throw invalid("private receipt composite identity is invalid for frozen scope");
      }
      if (!textArray(receipt, "dependencyTaskRefs")
          .equals(textArray(composite, "dependencyTaskRefs"))) {
        throw invalid("private receipt dependencies drift from its composite");
      }
      for (ObjectNode part : parts.values()) {
        if (!taskRef.equals(requiredText(part, "logicalTaskRef"))) {
          throw invalid("private receipt part does not belong to its composite");
        }
      }
    }
    ArrayNode items = optionalArray(receipt, "items");
    if (items != null
        && !validatePrivateBatchItems(items, compositesByTask(receipt)).equals(compositeTasks)) {
      throw invalid("private receipt composite items do not close its single composite scope");
    }
  }

  private static void validateScopedReadingBatchReceipt(ObjectNode receipt) {
    Set<String> fields = fieldNames(receipt);
    Set<String> accepted = new HashSet<>(RECEIPT_V2_REQUIRED_FIELDS);
    accepted.addAll(RECEIPT_OPTIONAL_FIELDS);
    if (!accepted.containsAll(fields) || !fields.containsAll(RECEIPT_V2_REQUIRED_FIELDS)) {
      throw invalid("private batch receipt has unsupported fields");
    }
    if (!PRIVATE_V2.equals(requiredText(receipt, "inputOrigin"))) {
      throw invalid("private batch receipt identity is invalid");
    }
    validateFixtureKind(receipt);
    requiredText(receipt, "experimentVersion");
    requiredText(receipt, "scopeFingerprint");
    validateSourceBasis(requiredObject(receipt, "sourceBasis"));
    validateSourceScope(requiredObject(receipt, "sourceScope"));
    Map<String, ObjectNode> parts = partsByCompositePart(receipt);
    Map<String, ObjectNode> composites = compositesByTask(receipt);
    Set<String> usedPartIdentities = new HashSet<>();
    for (ObjectNode composite : composites.values()) {
      validatePrivateComposite(composite, true);
      List<String> selectedPartIds = textArray(composite, "selectedPhysicalPartIds");
      if (selectedPartIds.isEmpty()
          || selectedPartIds.size() > requiredPositiveInteger(composite, "physicalPartCount")) {
        throw invalid("private batch composite physical part selection is invalid");
      }
      for (String partId : selectedPartIds) {
        String partIdentity = privatePartKey(requiredText(composite, "taskRef"), partId);
        ObjectNode part = parts.get(partIdentity);
        if (part == null
            || !requiredText(composite, "taskRef").equals(requiredText(part, "logicalTaskRef"))
            || !usedPartIdentities.add(partIdentity)) {
          throw invalid("private batch physical part belongs to the wrong composite");
        }
      }
    }
    if (!usedPartIdentities.equals(parts.keySet())) {
      throw invalid("private batch contains an unregistered or cross-composite physical part");
    }
    Set<String> compositeItemTasks = validatePrivateBatchItems(requiredArray(receipt, "items"), composites);
    if (!compositeItemTasks.equals(composites.keySet())) {
      throw invalid("private batch composites and composite items differ");
    }
  }

  private static void validateRawArtifacts(ObjectNode receipt) {
    JsonNode rawArtifacts = receipt.get("rawArtifacts");
    if (rawArtifacts == null) {
      return;
    }
    for (JsonNode raw : requiredArray(receipt, "rawArtifacts")) {
      ObjectNode rawArtifact = requiredObject(raw, "private raw artifact");
      requireFields(rawArtifact, RAW_ARTIFACT_FIELDS, "private raw artifact");
      requiredText(rawArtifact, "taskRef");
      requiredText(rawArtifact, "rawBytes");
      requiredText(rawArtifact, "diagnostic");
    }
  }

  private static void validateFixtureKind(ObjectNode receipt) {
    JsonNode fixtureKind = receipt.get("fixtureKind");
    if (fixtureKind != null
        && (!fixtureKind.isTextual()
            || !Set.of(
                    "SYNTHETIC_IMPORT_RECEIPT_PROJECTION",
                    "SYNTHETIC_IMPORT_BATCH_RECEIPT_PROJECTION",
                    "SYNTHETIC_MULTI_COMPOSITE_IMPORT_RECEIPT_PROJECTION")
                .contains(fixtureKind.textValue()))) {
      throw invalid("private receipt fixture identity is invalid");
    }
  }

  private static String receiptVersion(ObjectNode receipt) {
    String version = requiredText(receipt, "schemaVersion");
    if (!IMPORT_RECEIPT_V1.equals(version) && !IMPORT_RECEIPT_V2.equals(version)) {
      throw invalid("private receipt version is unsupported");
    }
    return version;
  }

  private static void validateReceiptForScope(ObjectNode receipt, Scope scope) {
    if (!scope.fingerprint().equals(requiredText(receipt, "scopeFingerprint"))) {
      throw invalid("private receipt scope fingerprint does not match frozen scope");
    }
    if (IMPORT_RECEIPT_V1.equals(receiptVersion(receipt))) {
      requireScope(scope, textArray(receipt, "dependencyTaskRefs"), "private receipt dependency");
    }
    for (JsonNode partNode : requiredArray(receipt, "parts")) {
      ObjectNode part = requiredObject(partNode, "private part");
      validatePrivatePart(part, IMPORT_RECEIPT_V2.equals(receiptVersion(receipt)));
      if (!scope.contains(requiredText(part, "logicalTaskRef"))) {
        throw invalid("private part is outside frozen scope");
      }
    }
    for (JsonNode composite : requiredArray(receipt, "composites")) {
      ObjectNode compositeObject = requiredObject(composite, "private composite");
      if (!scope.contains(requiredText(compositeObject, "taskRef"))) {
        throw invalid("private composite is outside frozen scope");
      }
      requireScope(
          scope, textArray(compositeObject, "dependencyTaskRefs"), "private composite dependency");
    }
    ArrayNode items = optionalArray(receipt, "items");
    if (items != null) {
      for (JsonNode node : items) {
        ObjectNode item = requiredObject(node, "private batch item");
        if (!scope.contains(requiredText(item, "taskRef"))) {
          throw invalid("private batch item is outside frozen scope");
        }
      }
    }
  }

  private static Set<String> validatePrivateBatchItems(
      ArrayNode items, Map<String, ObjectNode> compositesByTask) {
    if (items.isEmpty()) {
      throw invalid("private batch items must not be empty");
    }
    Set<String> taskRefs = new HashSet<>();
    Set<String> compositeTasks = new HashSet<>();
    for (JsonNode node : items) {
      ObjectNode item = requiredObject(node, "private batch item");
      String itemKind = requiredText(item, "itemKind");
      String taskRef = requiredText(item, "taskRef");
      if (!taskRefs.add(taskRef)) {
        throw invalid("duplicate private batch task: " + taskRef);
      }
      if ("SINGLE_RESPONSE".equals(itemKind)) {
        validatePrivateSingleBatchItem(item);
      } else if ("COMPOSITE_REFERENCE".equals(itemKind)) {
        validatePrivateCompositeBatchItem(item, compositesByTask.get(taskRef));
        compositeTasks.add(taskRef);
      } else {
        throw invalid("private batch item kind is invalid");
      }
    }
    return Set.copyOf(compositeTasks);
  }

  private static void validatePrivateSingleBatchItem(ObjectNode item) {
    Set<String> fields = fieldNames(item);
    Set<String> accepted = new HashSet<>(PRIVATE_SINGLE_ITEM_FIELDS);
    accepted.addAll(PRIVATE_SINGLE_ITEM_OPTIONAL_FIELDS);
    if (!fields.containsAll(PRIVATE_SINGLE_ITEM_FIELDS) || !accepted.containsAll(fields)) {
      throw invalid("private single-response item has unsupported fields");
    }
    String taskRef = requiredText(item, "taskRef");
    String kind = requiredText(item, "kind");
    ontologyKind(kind);
    if (!PRIVATE_V2.equals(requiredText(item, "sourceKind"))) {
      throw invalid("private single-response item source kind is invalid");
    }
    validatePayloadIdentity(requiredObject(item, "normalizedPayload"), taskRef, kind);
    validateCandidateArtifact(requiredObject(item, "raw"), "private raw artifact");
    ObjectNode actualRequest = requiredObject(item, "actualRequest");
    validateCandidateArtifact(actualRequest, "private actual request artifact");
    ObjectNode schema = requiredObject(item, "schema");
    validateSchemaArtifact(schema);
    if (!requiredText(actualRequest, "path").equals(requiredText(schema, "path"))) {
      throw invalid("private schema must remain inside its actual request container");
    }
    validateCandidateArtifact(requiredObject(item, "sourceMap"), "private source map artifact");
    validatePrivateSingleSourceIdentity(
        requiredObject(item, "sourceIdentity"), taskRef, kind);
    validateCandidateArtifact(
        requiredObject(item, "normalizedResponse"), "private normalized response artifact");
    validateOptionalCandidateArtifact(item, "validation", "private validation artifact");
    if (item.has("legacyValidation")) {
      nullableObjectValue(item, "legacyValidation");
    }
    if (item.has("outcomeMetadata")) {
      nullableObjectValue(item, "outcomeMetadata");
    }
    JsonNode recordDirectory = item.get("recordDirectory");
    if (recordDirectory != null && !(recordDirectory instanceof ArrayNode)) {
      throw invalid("private record directory must be an array");
    }
  }

  private static void validatePrivateCompositeBatchItem(
      ObjectNode item, ObjectNode composite) {
    Set<String> fields = fieldNames(item);
    Set<String> accepted = new HashSet<>(PRIVATE_COMPOSITE_ITEM_REQUIRED_FIELDS);
    accepted.addAll(PRIVATE_COMPOSITE_ITEM_OPTIONAL_FIELDS);
    if (!fields.containsAll(PRIVATE_COMPOSITE_ITEM_REQUIRED_FIELDS) || !accepted.containsAll(fields)) {
      throw invalid("private composite-reference item has unsupported fields");
    }
    String taskRef = requiredText(item, "taskRef");
    String kind = requiredText(item, "kind");
    ontologyKind(kind);
    if (!PRIVATE_V2.equals(requiredText(item, "sourceKind"))) {
      throw invalid("private composite-reference item source kind is invalid");
    }
    if (composite == null
        || !kind.equals(requiredText(composite, "kind"))
        || !textArray(item, "partIds").equals(textArray(composite, "selectedPhysicalPartIds"))) {
      throw invalid("private composite-reference item does not match its physical parts");
    }
    ObjectNode sourceIdentity = requiredObject(item, "sourceIdentity");
    requireFields(
        sourceIdentity, PRIVATE_COMPOSITE_SOURCE_IDENTITY_FIELDS, "private composite source identity");
    if (!taskRef.equals(requiredText(sourceIdentity, "taskRef"))
        || !PRIVATE_V2.equals(requiredText(sourceIdentity, "inputOrigin"))) {
      throw invalid("private composite source identity does not match its item");
    }
    requiredText(sourceIdentity, "responseOrigin");
    JsonNode payload = item.get("normalizedPayload");
    if (payload != null) {
      validatePayloadIdentity(requiredObject(payload, "private composite normalized payload"), taskRef, kind);
    }
    if (item.has("normalizedResponse")) {
      validateCandidateArtifact(
          requiredObject(item, "normalizedResponse"), "private composite normalized response artifact");
    }
    validateOptionalCandidateArtifact(item, "validation", "private composite validation artifact");
    if (item.has("legacyValidation")) {
      nullableObjectValue(item, "legacyValidation");
    }
    if (item.has("outcomeMetadata")) {
      nullableObjectValue(item, "outcomeMetadata");
    }
    JsonNode recordDirectory = item.get("recordDirectory");
    if (recordDirectory != null && !(recordDirectory instanceof ArrayNode)) {
      throw invalid("private composite record directory must be an array");
    }
  }

  private static void validatePrivateSingleSourceIdentity(
      ObjectNode identity, String taskRef, String kind) {
    Set<String> fields = fieldNames(identity);
    Set<String> accepted = new HashSet<>(PRIVATE_SINGLE_SOURCE_IDENTITY_REQUIRED_FIELDS);
    accepted.addAll(PRIVATE_SINGLE_SOURCE_IDENTITY_OPTIONAL_FIELDS);
    if (!fields.containsAll(PRIVATE_SINGLE_SOURCE_IDENTITY_REQUIRED_FIELDS) || !accepted.containsAll(fields)) {
      throw invalid("private single-response source identity has unsupported fields");
    }
    if (!taskRef.equals(requiredText(identity, "taskRef"))
        || !kind.equals(requiredText(identity, "kind"))
        || !PRIVATE_V2.equals(requiredText(identity, "inputOrigin"))) {
      throw invalid("private single-response source identity does not match its item");
    }
    requiredText(identity, "scopeMode");
    validateSourceIdentityDescriptor(requiredObject(identity, "descriptor"));
    requiredText(identity, "sourceMapPath");
    requiredText(identity, "citationMapPath");
    requiredText(identity, "referenceMapPath");
    if (identity.has("physicalTaskRef")) requiredText(identity, "physicalTaskRef");
    if (identity.has("identityKind")) requiredText(identity, "identityKind");
    if (identity.has("syntheticProjection")) requiredBoolean(identity, "syntheticProjection");
  }

  private static void validateCandidateArtifact(ObjectNode artifact, String description) {
    requireFields(artifact, PRIVATE_CANDIDATE_ARTIFACT_FIELDS, description);
    requiredText(artifact, "path");
    requiredPositiveInteger(artifact, "bytes");
    requiredHash(artifact, "sha256");
    requiredBoolean(artifact, "exists");
  }

  private static void validateOptionalCandidateArtifact(
      ObjectNode parent, String field, String description) {
    JsonNode value = parent.get(field);
    if (value != null) {
      validateCandidateArtifact(requiredObject(value, description), description);
    }
  }

  private static void validateSchemaArtifact(ObjectNode artifact) {
    requireFields(artifact, PRIVATE_SCHEMA_ARTIFACT_FIELDS, "private schema artifact");
    requiredText(artifact, "path");
    requiredPositiveInteger(artifact, "bytes");
    requiredHash(artifact, "sha256");
    requiredBoolean(artifact, "exists");
    if (!"/schema".equals(requiredText(artifact, "jsonPointer"))) {
      throw invalid("private schema must use the actual request schema pointer");
    }
  }

  private static void validatePayloadIdentity(ObjectNode payload, String taskRef, String kind) {
    if (!taskRef.equals(requiredText(payload, "taskRef"))
        || !kind.equals(requiredText(payload, "kind"))) {
      throw invalid("private normalized payload does not match its task identity");
    }
  }

  private static Map<String, ObjectNode> partsById(ObjectNode receipt) {
    Map<String, ObjectNode> parts = new HashMap<>();
    for (JsonNode node : requiredArray(receipt, "parts")) {
      ObjectNode part = requiredObject(node, "private part");
      validatePrivatePart(part, false);
      String partId = requiredText(part, "partId");
      if (parts.putIfAbsent(partId, part.deepCopy()) != null) {
        throw invalid("duplicate private part identity: " + partId);
      }
    }
    return Map.copyOf(parts);
  }

  private static Map<String, ObjectNode> partsByCompositePart(ObjectNode receipt) {
    Map<String, ObjectNode> parts = new HashMap<>();
    for (JsonNode node : requiredArray(receipt, "parts")) {
      ObjectNode part = requiredObject(node, "private part");
      validatePrivatePart(part, true);
      String identity = privatePartKey(requiredText(part, "logicalTaskRef"), requiredText(part, "partId"));
      if (parts.putIfAbsent(identity, part.deepCopy()) != null) {
        throw invalid("duplicate private batch physical part identity");
      }
    }
    return Map.copyOf(parts);
  }

  private static Map<String, ObjectNode> partsForComposite(ObjectNode receipt, String taskRef) {
    Map<String, ObjectNode> parts = new HashMap<>();
    for (JsonNode node : requiredArray(receipt, "parts")) {
      ObjectNode part = requiredObject(node, "private part");
      validatePrivatePart(part, true);
      if (!taskRef.equals(requiredText(part, "logicalTaskRef"))) {
        continue;
      }
      String partId = requiredText(part, "partId");
      if (parts.putIfAbsent(partId, part.deepCopy()) != null) {
        throw invalid("duplicate private composite physical part identity");
      }
    }
    return Map.copyOf(parts);
  }

  private static String privatePartKey(String logicalTaskRef, String partId) {
    return logicalTaskRef + "\u0000" + partId;
  }

  private static Map<String, ObjectNode> compositesByTask(ObjectNode receipt) {
    Map<String, ObjectNode> composites = new HashMap<>();
    for (JsonNode node : requiredArray(receipt, "composites")) {
      ObjectNode composite = requiredObject(node, "private composite");
      String taskRef = requiredText(composite, "taskRef");
      if (composites.putIfAbsent(taskRef, composite.deepCopy()) != null) {
        throw invalid("duplicate private composite task: " + taskRef);
      }
    }
    return Map.copyOf(composites);
  }

  private static boolean permitsUnavailableParts(ObjectNode privateMetadata) {
    return privateMetadata != null
        && IMPORT_RECEIPT_V2.equals(optionalText(privateMetadata, "receiptVersion", ""));
  }

  private static void validatePrivatePart(ObjectNode part, boolean permitsUnavailableArtifacts) {
    requireFields(part, PRIVATE_PART_FIELDS, "private part");
    requiredText(part, "partId");
    requiredText(part, "logicalTaskRef");
    requiredText(part, "state");
    boolean completeAnswer = requiredBoolean(part, "completeAnswer");
    boolean rawSchemaValid = requiredBoolean(part, "rawSchemaValid");
    ObjectNode summary = requiredObject(part, "summary");
    requireFields(summary, Set.of("keys", "keyCount"), "private part summary");
    List<String> keys = textArray(summary, "keys");
    if (keys.size() != requiredNonnegativeInteger(summary, "keyCount")) {
      throw invalid("private part summary count is invalid");
    }
    boolean artifactsRequired = !permitsUnavailableArtifacts || (completeAnswer && rawSchemaValid);
    validatePrivatePartArtifact(part, "rawResponseArtifact", true, artifactsRequired);
    validatePrivatePartArtifact(part, "parentAnswerIdentity", false, artifactsRequired);
    validatePrivatePartArtifact(part, "candidateArtifact", false, artifactsRequired);
  }

  private static void validatePrivatePartArtifact(
      ObjectNode part, String field, boolean hasByteCount, boolean required) {
    JsonNode value = part.get(field);
    if (value == null || value.isNull()) {
      if (required) {
        throw invalid("complete private part is missing " + field);
      }
      return;
    }
    validateArtifact(requiredObject(value, field), hasByteCount);
  }

  private static void validatePrivateComposite(ObjectNode composite, boolean batchReceipt) {
    if (batchReceipt) {
      Set<String> accepted = new HashSet<>(PRIVATE_COMPOSITE_FIELDS);
      accepted.addAll(PRIVATE_COMPOSITE_V2_OPTIONAL_FIELDS);
      Set<String> fields = fieldNames(composite);
      if (!fields.containsAll(PRIVATE_COMPOSITE_FIELDS) || !accepted.containsAll(fields)) {
        throw invalid("private batch composite has unsupported fields");
      }
    } else {
      requireFields(composite, PRIVATE_COMPOSITE_FIELDS, "private composite");
    }
    requiredText(composite, "taskRef");
    ontologyKind(requiredText(composite, "kind"));
    textArray(composite, "dependencyTaskRefs");
    requiredObject(composite, "selectedArtifacts");
    requiredText(composite, "sourceMapPath");
    if (batchReceipt) {
      nullableTextValue(composite, "citationMapPath");
      nullableTextValue(composite, "referenceMapPath");
    } else {
      requiredText(composite, "citationMapPath");
      requiredText(composite, "referenceMapPath");
    }
    requiredObject(composite, "readingScope");
    requiredText(composite, "responseOrigin");
    requiredBoolean(composite, "physicalRawSchemaValid");
    if (composite.get("singleLogicalRawExists") == null
        || !composite.path("singleLogicalRawExists").isBoolean()
        || composite.path("singleLogicalRawExists").booleanValue()) {
      throw invalid("private composite must identify no single logical raw response");
    }
    requiredPositiveInteger(composite, "physicalPartCount");
    List<String> selectedPartIds = textArray(composite, "selectedPhysicalPartIds");
    if (batchReceipt
        && composite.has("selectedPhysicalPartCount")
        && selectedPartIds.size()
            != requiredNonnegativeInteger(composite, "selectedPhysicalPartCount")) {
      throw invalid("private batch composite selected physical part count is invalid");
    }
  }

  private static void validateSourceIdentityDescriptor(ObjectNode descriptor) {
    if (PRIVATE_CANDIDATE_ARTIFACT_FIELDS.equals(fieldNames(descriptor))) {
      validateCandidateArtifact(descriptor, "private source identity descriptor");
      return;
    }
    validateArtifact(descriptor, true);
  }

  private static void validateArtifact(ObjectNode artifact, boolean hasByteCount) {
    Set<String> expected = hasByteCount ? Set.of("path", "bytes", "sha256") : Set.of("path", "sha256");
    requireFields(artifact, expected, "private artifact");
    requiredText(artifact, "path");
    requiredHash(artifact, "sha256");
    if (hasByteCount) {
      requiredPositiveInteger(artifact, "bytes");
    }
  }

  private static void validateSourceScope(ObjectNode sourceScope) {
    requireFields(sourceScope, Set.of("descriptorPath", "descriptorSha256"), "source scope");
    requiredText(sourceScope, "descriptorPath");
    requiredHash(sourceScope, "descriptorSha256");
  }

  private static Set<String> recordIdentities(ArrayNode records) {
    Set<String> result = new HashSet<>();
    for (JsonNode node : records) {
      ObjectNode record = requiredObject(node, "base record");
      result.add(requiredText(record, "sourceKind") + "\u0000" + requiredText(record, "taskRef"));
    }
    return result;
  }

  private static void requireScope(Scope scope, List<String> taskRefs, String role) {
    for (String taskRef : taskRefs) {
      if (!scope.contains(taskRef)) {
        throw invalid(role + " is outside frozen scope: " + taskRef);
      }
    }
  }

  private static void requireFixture(
      ObjectNode value, String version, Set<String> fields, String description) {
    requireFields(value, fields, description);
    if (!version.equals(requiredText(value, "schemaVersion"))
        || !"SYNTHETIC_VERIFIED_TYPED_PROJECTION".equals(requiredText(value, "fixtureKind"))) {
      throw invalid(description + " identity is invalid");
    }
  }

  private static InputOrigin inputOrigin(String value) {
    try {
      return InputOrigin.valueOf(value);
    } catch (IllegalArgumentException failure) {
      throw invalid("input origin is invalid");
    }
  }

  private static OntologyUseKind ontologyKind(String value) {
    try {
      return OntologyUseKind.valueOf(value);
    } catch (IllegalArgumentException failure) {
      throw invalid("ontology use kind is invalid");
    }
  }

  private static List<String> immutableTexts(List<String> values, String description) {
    Objects.requireNonNull(values, description + " values");
    List<String> result = new ArrayList<>();
    Set<String> distinct = new HashSet<>();
    for (String value : values) {
      String checked = requiredText(value, description);
      if (!distinct.add(checked)) {
        throw invalid("duplicate " + description + ": " + checked);
      }
      result.add(checked);
    }
    if (result.isEmpty()) {
      throw invalid(description + " values must not be empty");
    }
    return List.copyOf(result);
  }

  private static List<String> textArray(ObjectNode parent, String field) {
    ArrayNode values = requiredArray(parent, field);
    List<String> result = new ArrayList<>();
    Set<String> distinct = new HashSet<>();
    for (JsonNode value : values) {
      if (!value.isTextual() || value.textValue().isBlank() || !distinct.add(value.textValue())) {
        throw invalid(field + " must contain distinct nonblank texts");
      }
      result.add(value.textValue());
    }
    return List.copyOf(result);
  }

  private static void requireFields(ObjectNode value, Set<String> expected, String description) {
    if (!fieldNames(value).equals(expected)) {
      throw invalid(description + " has unsupported fields");
    }
  }

  private static Set<String> fieldNames(ObjectNode value) {
    Set<String> names = new HashSet<>();
    value.fieldNames().forEachRemaining(names::add);
    return names;
  }

  private static ObjectNode requiredObject(ObjectNode parent, String field) {
    return requiredObject(parent.get(field), field);
  }

  private static ObjectNode requiredObject(JsonNode value, String description) {
    if (!(value instanceof ObjectNode object)) {
      throw invalid(description + " must be an object");
    }
    return object;
  }

  private static ArrayNode requiredArray(ObjectNode parent, String field) {
    JsonNode value = parent.get(field);
    if (!(value instanceof ArrayNode array)) {
      throw invalid(field + " must be an array");
    }
    return array;
  }

  private static ArrayNode optionalArray(ObjectNode parent, String field) {
    JsonNode value = parent.get(field);
    if (value == null) {
      return null;
    }
    if (!(value instanceof ArrayNode array)) {
      throw invalid(field + " must be an array when supplied");
    }
    return array;
  }

  private static ObjectNode nullableObjectValue(ObjectNode parent, String field) {
    JsonNode value = parent.get(field);
    if (value == null) {
      throw invalid(field + " is missing");
    }
    if (value.isNull()) {
      return null;
    }
    return requiredObject(value, field);
  }

  private static ObjectNode optionalNullableObjectValue(ObjectNode parent, String field) {
    return parent.has(field) ? nullableObjectValue(parent, field) : null;
  }

  private static String requiredText(ObjectNode parent, String field) {
    JsonNode value = parent.get(field);
    return requiredText(value != null && value.isTextual() ? value.textValue() : null, field);
  }

  private static String optionalText(ObjectNode parent, String field, String fallback) {
    JsonNode value = parent.get(field);
    if (value == null || value.isNull()) {
      return fallback;
    }
    return requiredText(value.isTextual() ? value.textValue() : null, field);
  }

  private static void nullableTextValue(ObjectNode parent, String field) {
    JsonNode value = parent.get(field);
    if (value == null || value.isNull()) {
      return;
    }
    requiredText(value.isTextual() ? value.textValue() : null, field);
  }

  private static String requiredText(String value, String description) {
    if (value == null || value.isBlank()) {
      throw invalid(description + " must be nonblank");
    }
    return value;
  }

  private static String requiredHash(ObjectNode parent, String field) {
    String value = requiredText(parent, field);
    if (!value.matches("[0-9a-f]{64}")) {
      throw invalid(field + " must be a lowercase SHA-256");
    }
    return value;
  }

  private static String nullableHash(ObjectNode parent, String field) {
    JsonNode value = parent.get(field);
    if (value == null) {
      throw invalid(field + " is missing");
    }
    if (value.isNull()) {
      return null;
    }
    if (!value.isTextual() || !value.textValue().matches("[0-9a-f]{64}")) {
      throw invalid(field + " must be a nullable lowercase SHA-256");
    }
    return value.textValue();
  }

  private static int requiredPositiveInteger(ObjectNode parent, String field) {
    JsonNode value = parent.get(field);
    if (value == null || !value.canConvertToInt() || value.intValue() < 1) {
      throw invalid(field + " must be a positive integer");
    }
    return value.intValue();
  }

  private static int requiredNonnegativeInteger(ObjectNode parent, String field) {
    JsonNode value = parent.get(field);
    if (value == null || !value.canConvertToInt() || value.intValue() < 0) {
      throw invalid(field + " must be a nonnegative integer");
    }
    return value.intValue();
  }

  private static boolean requiredBoolean(ObjectNode parent, String field) {
    JsonNode value = parent.get(field);
    if (value == null || !value.isBoolean()) {
      throw invalid(field + " must be a boolean");
    }
    return value.booleanValue();
  }

  private static JsonNode nullableCopy(JsonNode value) {
    return value == null ? null : value.deepCopy();
  }

  private static void nullableObject(ObjectNode parent, String field, ObjectNode value) {
    if (value == null) {
      parent.putNull(field);
    } else {
      parent.set(field, value.deepCopy());
    }
  }

  private static void nullableNode(ObjectNode parent, String field, JsonNode value) {
    if (value == null || value.isNull()) {
      parent.putNull(field);
    } else {
      parent.set(field, value.deepCopy());
    }
  }

  private static void nullableText(ObjectNode parent, String field, String value) {
    if (value == null) {
      parent.putNull(field);
    } else {
      parent.put(field, value);
    }
  }

  private static IllegalArgumentException invalid(String message) {
    return new IllegalArgumentException("ontology refinement input is invalid: " + message);
  }
}
