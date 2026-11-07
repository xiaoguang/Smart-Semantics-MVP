package org.sourceanalysis.app.analysis.knowledge;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import org.sourceanalysis.app.analysis.inventory.VerifiedSourceTextDocument;
import org.sourceanalysis.app.analysis.inventory.VerifiedSourceTextSet;

/**
 * Replays the explicitly bound, finite second-layer history without reading a live source or
 * treating the saved final view as a semantic source of truth.
 *
 * <p>This is intentionally not a JSON Patch interpreter. The history manifest admits only the
 * small operation vocabulary emitted by the frozen relation and facet audits. A stale operation
 * is isolated locally; it never causes a later result file to be substituted for the preimage.
 */
public final class OntologyRefinementHistory {
  private static final ObjectMapper JSON = new ObjectMapper();
  private static final String VERSION = "ontology-refinement-history-v1";
  private static final Set<String> MANIFEST_FIELDS =
      Set.of(
          "schemaVersion",
          "sourceBasis",
          "scope",
          "inputIndex",
          "definitionCatalog",
          "lineage",
          "finalCatalog",
          "layoutDecisions");
  private static final Set<String> MANIFEST_OPTIONAL_FIELDS = Set.of("ancestry");
  private static final Set<String> FILE_REFERENCE_FIELDS = Set.of("path", "sha256");
  private static final Set<String> OPERATIONS =
      Set.of(
          "SET_FIELDS",
          "ISOLATE_LINK",
          "MOVE_PROPERTY",
          "SET_PROPERTY_FIELDS",
          "ISOLATE_PROPERTY",
          "ADD_RECORD",
          "ISOLATE_RECORD",
          "SET_CONTEXT_FIELDS");
  private static final Set<String> ROOT_COLLECTIONS =
      Set.of(
          "objects",
          "links",
          "actions",
          "rules",
          "measures",
          "metrics",
          "dimensions",
          "effects",
          "processes");
  private static final List<String> BUSINESS_COLLECTIONS =
      List.of(
          "objects",
          "links",
          "actions",
          "rules",
          "measures",
          "metrics",
          "dimensions",
          "effects",
          "processes");
  private static final Set<String> HISTORY_SOURCE_METADATA_FIELDS =
      Set.of(
          "historicalIssueDispositions",
          "provenanceByRef",
          "relationEvidenceByRef",
          "refinementTypedChanges",
          "facetAuditReceipt",
          "sixGroupReceipt");

  private OntologyRefinementHistory() {}

  /**
   * Loads one manifest-addressed history chain.
   *
   * <p>All bytes named by the manifest are hash-checked before they are used. The supplied text
   * set is used only to verify audit witnesses; this method never opens a repository checkout.
   */
  public static OntologyRefinementInput.EffectiveCatalog load(
      OntologyRefinementInput input,
      Path manifestPath,
      String expectedManifestSha256,
      VerifiedSourceTextSet verifiedSourceTexts)
      throws IOException {
    Objects.requireNonNull(input, "refinement input");
    Objects.requireNonNull(manifestPath, "history manifest path");
    Objects.requireNonNull(expectedManifestSha256, "expected manifest SHA-256");
    Objects.requireNonNull(verifiedSourceTexts, "verified source texts");
    requireHash(expectedManifestSha256, "expected manifest SHA-256");

    byte[] manifestBytes = Files.readAllBytes(manifestPath);
    if (!expectedManifestSha256.equals(sha256(manifestBytes))) {
      throw invalid("HISTORY_MANIFEST_SHA256_MISMATCH");
    }
    ObjectNode manifest = object(parse(manifestBytes), "HISTORY_MANIFEST_OBJECT_REQUIRED");
    requireAllowedFields(manifest, MANIFEST_FIELDS, MANIFEST_OPTIONAL_FIELDS, "history manifest");
    if (!VERSION.equals(text(manifest, "schemaVersion"))) {
      throw invalid("HISTORY_MANIFEST_VERSION_UNSUPPORTED");
    }
    ObjectNode sourceBasis = input.sourceBasis();
    if (!sourceBasis.equals(object(manifest.get("sourceBasis"), "HISTORY_SOURCE_BASIS_REQUIRED"))) {
      throw invalid("HISTORY_SOURCE_BASIS_MISMATCH");
    }
    if (!input.scope().toJson().equals(manifest.get("scope"))) {
      throw invalid("HISTORY_SCOPE_MISMATCH");
    }

    Path manifestDirectory = manifestPath.toAbsolutePath().normalize().getParent();
    if (manifestDirectory == null) {
      throw invalid("HISTORY_MANIFEST_PARENT_REQUIRED");
    }
    LoadedFile indexFile = readReferenced(manifestDirectory, object(manifest.get("inputIndex"), "HISTORY_INDEX_REQUIRED"));
    LoadedFile definitionsFile =
        readReferenced(manifestDirectory, object(manifest.get("definitionCatalog"), "HISTORY_DEFINITION_CATALOG_REQUIRED"));
    ObjectNode index = object(parse(indexFile.bytes()), "HISTORY_INDEX_OBJECT_REQUIRED");
    ObjectNode definitions = object(parse(definitionsFile.bytes()), "HISTORY_DEFINITION_CATALOG_OBJECT_REQUIRED");
    HistoryInputIndex historyInputIndex = validateIndex(input, index);
    DefinitionCatalog definitionCatalog = DefinitionCatalog.read(index, definitions);
    InputSnapshot inputSnapshot = InputSnapshot.capture(input);
    SourceRecordIndex sourceRecords =
        SourceRecordIndex.create(inputSnapshot.records(), inputSnapshot.sourceSelections());

    List<Stage> stages = readStages(manifestDirectory, array(manifest.get("lineage"), "HISTORY_LINEAGE_REQUIRED"));
    validateStageSequence(stages);
    ArrayNode layoutDecisions = array(manifest.get("layoutDecisions"), "HISTORY_LAYOUT_DECISIONS_REQUIRED");
    validateLayoutDecisions(layoutDecisions);
    LoadedFile finalFile =
        readReferenced(manifestDirectory, object(manifest.get("finalCatalog"), "HISTORY_FINAL_CATALOG_REQUIRED"));
    ObjectNode finalCatalog = object(parse(finalFile.bytes()), "HISTORY_FINAL_CATALOG_OBJECT_REQUIRED");
    HistoryAncestry ancestry =
        manifest.has("ancestry")
            ? readAncestry(manifestDirectory, object(manifest.get("ancestry"), "HISTORY_ANCESTRY_INVALID"))
            : null;

    ObjectNode working = stages.get(0).baseline().deepCopy();
    ArrayNode replayIssues = JSON.createArrayNode();
    ArrayNode isolated = copiedArray(working, "isolated");
    ArrayNode quarantined = copiedArray(working, "quarantined");
    ArrayNode agentDecisions = JSON.createArrayNode();
    Map<String, VerifiedSourceTextDocument> documents = documentsByPath(verifiedSourceTexts);
    Map<String, Boolean> historyWitnesses = new LinkedHashMap<>();
    Map<String, List<ObjectNode>> verifiedRelationCards = new LinkedHashMap<>();
    Map<String, ObjectNode> latestVerifiedRelationCards = new LinkedHashMap<>();
    Set<String> relationCardRefs = new LinkedHashSet<>();
    ObjectNode historyWitnessMetadata = JSON.createObjectNode();

    for (int stageIndex = 0; stageIndex < stages.size(); stageIndex++) {
      Stage stage = stages.get(stageIndex);
      if (stageIndex > 0 && !sameBusinessState(stages.get(stageIndex - 1).result(), stage.baseline())) {
        throw invalid("HISTORY_LINEAGE_RESULT_BASELINE_MISMATCH");
      }
      if (stageIndex > 0 && !sameBusinessState(working, stage.baseline())) {
        appendIssue(replayIssues, "HISTORY_PRIOR_STAGE_DIVERGENCE", stage.kind(), null);
      }
      Map<String, Boolean> witnesses = verifyWitnesses(stage.audit(), documents);
      copyHistoryWitnesses(historyWitnessMetadata, stageIndex, stage.audit(), witnesses);
      mergeWitnesses(historyWitnesses, witnesses);
      if ("RELATION".equals(stage.kind())) {
        collectRelationCards(
            stage.audit(),
            witnesses,
            verifiedRelationCards,
            latestVerifiedRelationCards,
            relationCardRefs);
      }
      applyStage(working, stage, witnesses, replayIssues, isolated, quarantined, agentDecisions);
      if (!sameBusinessState(working, stage.result())) {
        appendIssue(replayIssues, "HISTORY_STAGE_RESULT_DIVERGENCE", stage.kind(), null);
      }
    }
    if (!sameBusinessState(working, finalCatalog)) {
      appendIssue(replayIssues, "HISTORY_FINAL_CATALOG_DIVERGENCE", "finalCatalog", null);
    }
    joinRelationCards(working, latestVerifiedRelationCards, relationCardRefs, replayIssues);

    reconstructSourceFacets(
        working,
        definitionCatalog,
        sourceRecords,
        historyInputIndex.sourceSelections(),
        replayIssues);
    applyLayoutDecisions(
        working,
        layoutDecisions,
        historyWitnesses,
        verifiedRelationCards,
        agentDecisions);
    ObjectNode effective =
        effectiveCatalog(
            sourceBasis,
            inputSnapshot,
            working,
            replayIssues,
            isolated,
            quarantined,
            agentDecisions,
            finalCatalog,
            historyWitnessMetadata);
    ObjectNode projectionData = effective.putObject("projectionData");
    projectBusinessScopes(working, finalCatalog, effective, projectionData);
    ObjectNode replay = projectionData.putObject("historicalReplay");
    replay.put("manifestSha256", expectedManifestSha256);
    replay.put("stageCount", stages.size());
    replay.put("businessProviderCalls", 0);
    replay.set("layoutDecisions", layoutDecisions.deepCopy());
    ArrayNode files = replay.putArray("files");
    fileReference(files, "manifest", manifestPath.toString(), expectedManifestSha256);
    fileReference(files, "inputIndex", indexFile.path().toString(), indexFile.sha256());
    fileReference(files, "definitionCatalog", definitionsFile.path().toString(), definitionsFile.sha256());
    fileReference(files, "finalCatalog", finalFile.path().toString(), finalFile.sha256());
    for (Stage stage : stages) {
      fileReference(files, stage.kind() + ":baseline", stage.baselineFile().path().toString(), stage.baselineFile().sha256());
      fileReference(files, stage.kind() + ":audit", stage.auditFile().path().toString(), stage.auditFile().sha256());
      fileReference(files, stage.kind() + ":result", stage.resultFile().path().toString(), stage.resultFile().sha256());
    }
    if (ancestry != null) {
      appendAncestry(effective, ancestry);
    }
    return new OntologyRefinementInput.EffectiveCatalog(effective);
  }

  private static HistoryAncestry readAncestry(Path directory, ObjectNode reference) throws IOException {
    LoadedFile file = readReferenced(directory, reference);
    ObjectNode value = object(parse(file.bytes()), "HISTORY_ANCESTRY_OBJECT_REQUIRED");
    requireExactFields(
        value,
        Set.of("schemaVersion", "pathBase", "summary", "artifacts", "bindings"),
        "history ancestry");
    if (!"ontology-refinement-ancestry-v1".equals(text(value, "schemaVersion"))) {
      throw invalid("HISTORY_ANCESTRY_SCHEMA_MISMATCH");
    }
    ObjectNode summary = object(value.get("summary"), "HISTORY_ANCESTRY_SUMMARY_REQUIRED");
    ArrayNode bindings = array(value.get("bindings"), "HISTORY_ANCESTRY_BINDINGS_REQUIRED");
    ArrayNode entries = array(value.get("artifacts"), "HISTORY_ANCESTRY_ARTIFACTS_REQUIRED");
    List<HistoryArtifact> artifacts = new ArrayList<>();
    Set<String> identities = new HashSet<>();
    for (JsonNode node : entries) {
      ObjectNode artifact = object(node, "HISTORY_ANCESTRY_ARTIFACT_INVALID");
      requireExactFields(
          artifact,
          Set.of("kind", "taskRef", "path", "sha256", "bytes"),
          "history ancestry artifact");
      String kind = textRequired(artifact, "kind", "HISTORY_ANCESTRY_ARTIFACT_KIND_REQUIRED");
      String taskRef = textRequired(artifact, "taskRef", "HISTORY_ANCESTRY_ARTIFACT_TASK_REQUIRED");
      long expectedBytes = artifact.path("bytes").asLong(-1);
      if (expectedBytes < 0) throw invalid("HISTORY_ANCESTRY_ARTIFACT_BYTES_INVALID");
      ObjectNode artifactReference = JSON.createObjectNode();
      artifactReference.put("path", textRequired(artifact, "path", "HISTORY_ANCESTRY_ARTIFACT_PATH_REQUIRED"));
      artifactReference.put("sha256", textRequired(artifact, "sha256", "HISTORY_ANCESTRY_ARTIFACT_SHA_REQUIRED"));
      LoadedFile opened = readReferenced(directory, artifactReference);
      if (opened.bytes().length != expectedBytes) throw invalid("HISTORY_ANCESTRY_ARTIFACT_BYTES_MISMATCH");
      if (!identities.add(kind + "\u0000" + taskRef + "\u0000" + opened.sha256())) {
        throw invalid("HISTORY_ANCESTRY_ARTIFACT_DUPLICATE");
      }
      artifacts.add(new HistoryArtifact(kind, taskRef, opened));
    }
    return new HistoryAncestry(file, summary.deepCopy(), entries.deepCopy(), bindings.deepCopy(), List.copyOf(artifacts));
  }

  private static void appendAncestry(ObjectNode effective, HistoryAncestry ancestry) {
    ObjectNode metadata = object(effective.get("metadata"), "HISTORY_EFFECTIVE_METADATA_REQUIRED");
    ObjectNode saved = metadata.putObject("historyAncestry");
    saved.put("schemaVersion", "ontology-refinement-ancestry-v1");
    saved.put("sha256", ancestry.file().sha256());
    saved.set("summary", ancestry.summary().deepCopy());
    saved.set("artifacts", ancestry.artifactIndex().deepCopy());
    saved.set("bindings", ancestry.bindings().deepCopy());
    ArrayNode rawArtifacts = array(effective.get("rawArtifacts"), "HISTORY_RAW_ARTIFACTS_REQUIRED");
    Set<String> identities = new HashSet<>();
    for (JsonNode inherited : rawArtifacts) {
      ObjectNode artifact = object(inherited, "HISTORY_INHERITED_RAW_ARTIFACT_INVALID");
      identities.add(textRequired(artifact, "taskRef", "HISTORY_INHERITED_RAW_TASK_REQUIRED")
          + "\u0000"
          + textRequired(artifact, "diagnostic", "HISTORY_INHERITED_RAW_DIAGNOSTIC_REQUIRED"));
    }
    for (HistoryArtifact artifact : ancestry.artifacts()) {
      if (!"RAW_RESPONSE".equals(artifact.kind())) continue;
      String diagnostic = "HISTORY_RAW_ARTIFACT:" + artifact.file().sha256();
      String identity = artifact.taskRef() + "\u0000" + diagnostic;
      if (!identities.add(identity)) throw invalid("HISTORY_RAW_ARTIFACT_DUPLICATE");
      rawArtifacts
          .addObject()
          .put("taskRef", artifact.taskRef())
          .put("diagnostic", diagnostic)
          .put("rawBytes", strictUtf8(artifact.file().bytes(), "HISTORY_RAW_ARTIFACT_UTF8_INVALID"));
    }
  }

  private static List<Stage> readStages(Path directory, ArrayNode lineage) throws IOException {
    if (lineage.size() < 2 || lineage.size() > 5) {
      throw invalid("HISTORY_LINEAGE_SIZE_INVALID");
    }
    List<Stage> stages = new ArrayList<>();
    for (JsonNode node : lineage) {
      ObjectNode entry = object(node, "HISTORY_LINEAGE_ENTRY_REQUIRED");
      requireExactFields(entry, Set.of("kind", "baseline", "audit", "result"), "history lineage entry");
      String kind = text(entry, "kind");
      if (!"RELATION".equals(kind) && !"FACET".equals(kind)) {
        throw invalid("HISTORY_LINEAGE_KIND_UNSUPPORTED");
      }
      LoadedFile baselineFile = readReferenced(directory, object(entry.get("baseline"), "HISTORY_BASELINE_REQUIRED"));
      LoadedFile auditFile = readReferenced(directory, object(entry.get("audit"), "HISTORY_AUDIT_REQUIRED"));
      LoadedFile resultFile = readReferenced(directory, object(entry.get("result"), "HISTORY_RESULT_REQUIRED"));
      ObjectNode baseline = object(parse(baselineFile.bytes()), "HISTORY_BASELINE_OBJECT_REQUIRED");
      ObjectNode audit = object(parse(auditFile.bytes()), "HISTORY_AUDIT_OBJECT_REQUIRED");
      ObjectNode result = object(parse(resultFile.bytes()), "HISTORY_RESULT_OBJECT_REQUIRED");
      String expectedAuditSchema =
          "RELATION".equals(kind)
              ? "business-relation-explanation-experiment-v1"
              : "business-facet-audit-experiment-v1";
      if (!expectedAuditSchema.equals(text(audit, "schemaVersion"))) {
        throw invalid("HISTORY_AUDIT_SCHEMA_MISMATCH");
      }
      if (!baselineFile.sha256().equals(text(audit, "baselineSHA"))) {
        throw invalid("HISTORY_AUDIT_BASELINE_MISMATCH");
      }
      JsonNode resultBaseline = result.get("baselineSHA");
      if (resultBaseline != null && !resultBaseline.isNull() && !baselineFile.sha256().equals(resultBaseline.textValue())) {
        throw invalid("HISTORY_RESULT_BASELINE_MISMATCH");
      }
      if (audit.path("businessProviderCalls").asInt(-1) != 0) {
        throw invalid("HISTORY_PROVIDER_CALLS_NOT_ZERO");
      }
      stages.add(new Stage(kind, baselineFile, auditFile, resultFile, baseline, audit, result));
    }
    return List.copyOf(stages);
  }

  private static void validateStageSequence(List<Stage> stages) {
    boolean facetStarted = false;
    int relations = 0;
    int facets = 0;
    for (Stage stage : stages) {
      if ("RELATION".equals(stage.kind())) {
        if (facetStarted || ++relations > 2) throw invalid("HISTORY_LINEAGE_SEQUENCE_INVALID");
      } else {
        facetStarted = true;
        if (++facets > 3) throw invalid("HISTORY_LINEAGE_SEQUENCE_INVALID");
      }
    }
    if (relations < 1 || facets < 1) throw invalid("HISTORY_LINEAGE_SEQUENCE_INVALID");
  }

  private static void applyStage(
      ObjectNode working,
      Stage stage,
      Map<String, Boolean> witnesses,
      ArrayNode issues,
      ArrayNode isolated,
      ArrayNode quarantined,
      ArrayNode agentDecisions) {
    ArrayNode operations = array(stage.audit().get("operations"), "HISTORY_OPERATIONS_REQUIRED");
    for (int index = 0; index < operations.size(); index++) {
      ObjectNode operation = object(operations.get(index), "HISTORY_OPERATION_OBJECT_REQUIRED");
      String kind = text(operation, "kind");
      if (!OPERATIONS.contains(kind)) throw invalid("HISTORY_OPERATION_UNSUPPORTED");
      agentDecisions.add(operation.deepCopy());
      try {
        applyOperation(working, operation, witnesses, issues, isolated, quarantined);
      } catch (PreimageFailure stale) {
        isolateAffected(working, operation, isolated);
        appendIssue(issues, "HISTORY_STALE_PARTIAL_BEFORE", kind, text(operation, "key"));
      }
    }
  }

  private static void applyOperation(
      ObjectNode working,
      ObjectNode operation,
      Map<String, Boolean> witnesses,
      ArrayNode issues,
      ArrayNode isolated,
      ArrayNode quarantined) {
    String kind = text(operation, "kind");
    String collection = text(operation, "collection");
    String key = text(operation, "key");
    if (collection == null || key == null || (!ROOT_COLLECTIONS.contains(collection) && !"properties".equals(collection))) {
      throw invalid("HISTORY_OPERATION_TARGET_INVALID");
    }
    boolean witnessesVerified = witnessRefsVerified(operation, witnesses);
    if ("ADD_RECORD".equals(kind)) {
      JsonNode before = operation.get("before");
      if (before != null && !before.isNull()) throw new PreimageFailure();
      addRecord(working, operation);
      if (!witnessesVerified) downgradeAddedRecord(working, operation, issues);
      return;
    }

    Target target = target(working, operation);
    if (!matchesPartialBefore(target.value(), operation.get("before"), operation.get("absentBefore"))) {
      throw new PreimageFailure();
    }
    switch (kind) {
      case "SET_FIELDS", "SET_CONTEXT_FIELDS", "SET_PROPERTY_FIELDS" -> applyFields(target.value(), operation, key);
      case "MOVE_PROPERTY" -> moveProperty(working, operation, target);
      case "ISOLATE_LINK", "ISOLATE_PROPERTY", "ISOLATE_RECORD" -> {
        isolated.add(target.value().deepCopy());
        target.remove();
      }
      default -> throw invalid("HISTORY_OPERATION_UNSUPPORTED");
    }
    if (!witnessesVerified) downgrade(target, issues, kind, key);
  }

  private static void addRecord(ObjectNode working, ObjectNode operation) {
    ObjectNode after = object(operation.get("after"), "HISTORY_ADD_AFTER_REQUIRED");
    String key = text(operation, "key");
    if (!key.equals(text(after, "key"))) throw invalid("HISTORY_ADD_KEY_MISMATCH");
    String collection = text(operation, "collection");
    if ("properties".equals(collection)) {
      String ownerRef = text(operation, "ownerRef");
      ObjectNode owner = rootRecord(working, "objects", ownerRef);
      if (owner == null || property(owner, key) != null) throw invalid("HISTORY_ADD_TARGET_EXISTS");
      propertyArray(owner).add(after.deepCopy());
      return;
    }
    ArrayNode records = rootArray(working, collection);
    if (rootRecord(working, collection, key) != null) throw invalid("HISTORY_ADD_TARGET_EXISTS");
    records.add(after.deepCopy());
  }

  private static void applyFields(ObjectNode current, ObjectNode operation, String key) {
    ObjectNode after = object(operation.get("after"), "HISTORY_AFTER_REQUIRED");
    if (after.has("key") && !key.equals(text(after, "key"))) throw invalid("HISTORY_KEY_MUTATION");
    after.fields().forEachRemaining(field -> current.set(field.getKey(), field.getValue().deepCopy()));
  }

  private static void moveProperty(ObjectNode working, ObjectNode operation, Target target) {
    if (!(target instanceof PropertyTarget propertyTarget)) throw invalid("HISTORY_MOVE_PROPERTY_TARGET_INVALID");
    String newOwnerRef = text(operation, "newOwnerRef");
    ObjectNode newOwner = rootRecord(working, "objects", newOwnerRef);
    if (newOwner == null || property(newOwner, text(operation, "key")) != null) {
      throw invalid("HISTORY_MOVE_PROPERTY_OWNER_INVALID");
    }
    ObjectNode moved = propertyTarget.value().deepCopy();
    propertyTarget.remove();
    propertyArray(newOwner).add(moved);
  }

  private static void isolateAffected(ObjectNode working, ObjectNode operation, ArrayNode isolated) {
    try {
      Target target = target(working, operation);
      isolated.add(target.value().deepCopy());
      target.remove();
    } catch (IllegalArgumentException ignored) {
      // A stale prior isolation leaves no current record to remove. It must not remove a sibling.
    }
  }

  private static void downgradeAddedRecord(
      ObjectNode working, ObjectNode operation, ArrayNode issues) {
    try {
      downgrade(target(working, operation), issues, "ADD_RECORD", text(operation, "key"));
    } catch (IllegalArgumentException ignored) {
      appendIssue(issues, "SOURCE_WITNESS_UNVERIFIED", "ADD_RECORD", text(operation, "key"));
    }
  }

  private static void downgrade(Target target, ArrayNode issues, String kind, String key) {
    ObjectNode value = target.value();
    if (value.has("relationshipSourceReviewed")) value.put("relationshipSourceReviewed", false);
    if (value.has("evidenceStatus")) value.put("evidenceStatus", "SOURCE_WITNESS_UNVERIFIED");
    if (value.get("review") instanceof ObjectNode review) {
      review.put("status", "SOURCE_WITNESS_UNVERIFIED");
      if (review.has("acceptedByModel")) review.put("acceptedByModel", false);
    }
    appendIssue(issues, "SOURCE_WITNESS_UNVERIFIED", kind, key);
  }

  private static void joinRelationCards(
      ObjectNode working,
      Map<String, ObjectNode> latestVerifiedRelationCards,
      Set<String> relationCardRefs,
      ArrayNode issues) {
    for (String relationRef : relationCardRefs) {
      ObjectNode relation = rootRecord(working, "links", relationRef);
      if (relation == null) continue;
      ObjectNode card = latestVerifiedRelationCards.get(relationRef);
      if (card != null) {
        for (String field : List.of("connections", "constraints", "actions", "outcomes")) {
          JsonNode value = card.get(field);
          if (value instanceof ArrayNode && (relation.get(field) == null || relation.get(field).isNull())) {
            relation.set(field, value.deepCopy());
          }
        }
      } else {
        downgrade(
            new RootTarget(
                rootArray(working, "links"),
                indexOf(rootArray(working, "links"), relationRef),
                relation),
            issues,
            "RELATION_CARD",
            relationRef);
      }
    }
  }

  private static boolean relationCardVerified(ObjectNode card, Map<String, Boolean> witnesses) {
    return card.get("assessment") instanceof ObjectNode assessment
        && "VERIFIED".equals(text(assessment, "status"))
        && cardWitnessesVerified(card, witnesses);
  }

  private static Map<String, Boolean> verifyWitnesses(
      ObjectNode audit, Map<String, VerifiedSourceTextDocument> documents) {
    Map<String, Boolean> result = new HashMap<>();
    JsonNode witnessesNode = audit.get("witnesses");
    if (!(witnessesNode instanceof ArrayNode witnesses)) return result;
    for (JsonNode node : witnesses) {
      if (!(node instanceof ObjectNode witness)) throw invalid("HISTORY_WITNESS_INVALID");
      String key = text(witness, "key");
      if (key == null || result.containsKey(key)) throw invalid("HISTORY_WITNESS_KEY_INVALID");
      result.put(key, witnessMatches(witness, documents));
    }
    return result;
  }

  private static boolean witnessMatches(
      ObjectNode witness, Map<String, VerifiedSourceTextDocument> documents) {
    if (!"FROZEN_SOURCE_RANGE".equals(text(witness, "kind"))) return false;
    String path = text(witness, "sourceRelativePath");
    String fileSha = text(witness, "fileSHA");
    String quote = text(witness, "quote");
    int startLine = positiveInt(witness, "startLine");
    int endLine = positiveInt(witness, "endLine");
    if (path == null || quote == null || startLine > endLine || !isHash(fileSha)) return false;
    VerifiedSourceTextDocument document = documents.get(path);
    if (document == null || !fileSha.equals(document.sha256().value())) return false;
    JsonNode blob = witness.get("manifestBlobRef");
    if (!(blob instanceof ObjectNode) || !fileSha.equals(text((ObjectNode) blob, "sha256"))) return false;
    String text = new String(document.rawUtf8().copyToByteArray(), StandardCharsets.UTF_8);
    String range = lines(text, startLine, endLine);
    if (range == null || !range.contains(quote)) return false;
    byte[] rangeBytes = range.getBytes(StandardCharsets.UTF_8);
    if (witness.has("textBytes") && witness.path("textBytes").asLong(-1) != rangeBytes.length) return false;
    return !witness.has("textSHA") || sha256(rangeBytes).equals(text(witness, "textSHA"));
  }

  private static boolean witnessRefsVerified(ObjectNode operation, Map<String, Boolean> witnesses) {
    JsonNode values = operation.get("basisRefs");
    if (!(values instanceof ArrayNode references) || references.isEmpty()) return false;
    for (JsonNode reference : references) {
      if (!reference.isTextual() || !Boolean.TRUE.equals(witnesses.get(reference.textValue()))) return false;
    }
    return true;
  }

  private static boolean cardWitnessesVerified(ObjectNode card, Map<String, Boolean> witnesses) {
    JsonNode assessment = card.get("assessment");
    if (!(assessment instanceof ObjectNode) || !"VERIFIED".equals(text((ObjectNode) assessment, "status"))) return true;
    LinkedHashSet<String> refs = new LinkedHashSet<>();
    for (String arrayName : List.of("connections", "constraints", "actions", "outcomes")) {
      JsonNode values = card.get(arrayName);
      if (values instanceof ArrayNode array) {
        for (JsonNode value : array) {
          if (value instanceof ObjectNode object && object.get("sourceRefs") instanceof ArrayNode sourceRefs) {
            for (JsonNode sourceRef : sourceRefs) if (sourceRef.isTextual()) refs.add(sourceRef.textValue());
          }
        }
      }
    }
    return !refs.isEmpty() && refs.stream().allMatch(ref -> Boolean.TRUE.equals(witnesses.get(ref)));
  }

  private static void reconstructSourceFacets(
      ObjectNode working,
      DefinitionCatalog catalog,
      SourceRecordIndex sourceRecords,
      Map<String, SourceArtifactSelection> sourceSelections,
      ArrayNode issues) {
    for (JsonNode node : rootArray(working, "objects")) {
      if (!(node instanceof ObjectNode object)) throw invalid("HISTORY_OBJECT_INVALID");
      String existingRef = text(object, "existingRef");
      if (existingRef == null || existingRef.isBlank()) continue;
      CanonicalDefinition definition = catalog.forExistingRef(existingRef);
      if (definition == null) {
        appendIssue(issues, "HISTORY_EXISTING_REF_UNRESOLVED", "object", text(object, "key"));
        continue;
      }
      ArrayNode facets =
          object.get("sourceFacets") instanceof ArrayNode existing ? existing.deepCopy() : JSON.createArrayNode();
      for (ObjectNode existingFacet : definition.existingFacets()) facets.add(existingFacet.deepCopy());
      for (ObjectNode memberRef : definition.memberRefs()) {
        ObjectNode original = object(memberRef.get("originalRef"), "HISTORY_MEMBER_ORIGINAL_REF_REQUIRED");
        String taskRef = text(original, "taskRef");
        String category = text(original, "category");
        String path = text(original, "path");
        String recordId = taskRef + "|" + category + "|" + path;
        if (!recordId.equals(text(memberRef, "recordId")) || !definition.members().contains(recordId)) {
          throw invalid("HISTORY_MEMBER_REFERENCE_MISMATCH");
        }
        SourceResolution resolution = sourceRecords.resolve(recordId, sourceSelections.get(taskRef));
        if (!resolution.resolved()) {
          appendSourceFacetIssue(issues, resolution, taskRef, category, path);
          continue;
        }
        SourceRecord source = resolution.source();
        JsonNode rawDefinition = source.payload() == null ? null : source.payload().at(path);
        if (!(rawDefinition instanceof ObjectNode)) {
          appendSourceFacetIssue(
              issues,
              SourceResolution.unresolved(
                  "HISTORY_MEMBER_PAYLOAD_POINTER_UNRESOLVED",
                  List.of(source.responseFingerprint())),
              taskRef,
              category,
              path);
          continue;
        }
        ObjectNode facet = facets.addObject();
        facet.put("facetId", text(object, "key") + "|" + recordId);
        facet.put("sourceRecordRef", recordId);
        facet.put("sourceKind", source.sourceKind());
        facet.put("sourceArtifactSha256", source.responseFingerprint());
        facet.set("definition", rawDefinition.deepCopy());
        facet.set("facts", definition.facts().deepCopy());
        JsonNode conditions = rawDefinition.get("conditions");
        facet.set("conditions", conditions instanceof ArrayNode ? conditions.deepCopy() : JSON.createArrayNode());
        facet.set("memberRef", memberRef.deepCopy());
        facet.put("canonicalDefinitionId", definition.id());
      }
      object.set("sourceFacets", facets);
    }
  }

  private static void appendSourceFacetIssue(
      ArrayNode issues,
      SourceResolution resolution,
      String taskRef,
      String category,
      String path) {
    ObjectNode issue = issues.addObject();
    issue.put("code", resolution.code());
    issue.put("kind", "sourceFacet");
    issue.put("key", recordAddress(taskRef, category, path));
    issue.put("taskRef", taskRef);
    issue.put("category", category);
    issue.put("path", path);
    ArrayNode fingerprints = issue.putArray("candidateFingerprints");
    resolution.candidateFingerprints().forEach(fingerprints::add);
  }

  private static ObjectNode effectiveCatalog(
      ObjectNode sourceBasis,
      InputSnapshot input,
      ObjectNode working,
      ArrayNode replayIssues,
      ArrayNode isolated,
      ArrayNode quarantined,
      ArrayNode agentDecisions,
      ObjectNode finalCatalog,
      ObjectNode historyWitnessMetadata) {
    ObjectNode effective = JSON.createObjectNode();
    effective.put("schemaVersion", OntologyRefinementInput.EffectiveCatalog.VERSION);
    effective.set("sourceBasis", sourceBasis.deepCopy());
    effective.set("scope", input.scope().deepCopy());
    JsonNode baseCheckpoint = input.baseCheckpoint();
    if (baseCheckpoint != null) effective.set("baseCheckpoint", baseCheckpoint.deepCopy());
    ObjectNode metadata = effective.putObject("metadata");
    metadata.put("candidateState", "HISTORICAL_CANDIDATE");
    metadata.put("adoptionState", "NOT_ADOPTED");
    metadata.put("sourceReviewState", "PARTIALLY_SOURCE_REVIEWED");
    metadata.put("formalState", "WITHHELD");
    metadata.put("businessProviderCalls", 0);
    metadata.set("historyReadingScopes", copiedArray(working, "scopes"));
    copyHistorySourceMetadata(metadata, finalCatalog);
    metadata.set("historyWitnesses", historyWitnessMetadata.deepCopy());
    copyArray(working, effective, "objects");
    effective.putArray("detailLines");
    copyArrayAs(working, effective, "links", "relations");
    for (String collection : List.of("actions", "rules", "measures", "metrics", "dimensions", "effects", "processes")) {
      copyArray(working, effective, collection);
    }
    ArrayNode issues = effective.putArray("issues");
    copyInto(copiedArray(working, "issues"), issues);
    copyInto(replayIssues, issues);
    effective.set("isolated", isolated.deepCopy());
    effective.set("quarantined", quarantined.deepCopy());
    effective.set("rawArtifacts", input.rawArtifacts().deepCopy());
    effective.set("agentDecisions", agentDecisions.deepCopy());
    return effective;
  }

  private static void copyHistorySourceMetadata(ObjectNode metadata, ObjectNode finalCatalog) {
    ObjectNode historySourceMetadata = metadata.putObject("historySourceMetadata");
    for (String field : HISTORY_SOURCE_METADATA_FIELDS) {
      JsonNode value = finalCatalog.get(field);
      if (value != null) historySourceMetadata.set(field, value.deepCopy());
    }
  }

  private static void copyHistoryWitnesses(
      ObjectNode historyWitnessMetadata,
      int stageIndex,
      ObjectNode audit,
      Map<String, Boolean> verifiedWitnesses) {
    JsonNode witnessNode = audit.get("witnesses");
    if (!(witnessNode instanceof ArrayNode witnesses)) return;
    ObjectNode stageWitnesses = historyWitnessMetadata.putObject(Integer.toString(stageIndex));
    for (JsonNode node : witnesses) {
      ObjectNode witness = object(node, "HISTORY_WITNESS_INVALID");
      String key = textRequired(witness, "key", "HISTORY_WITNESS_KEY_INVALID");
      ObjectNode saved = stageWitnesses.putObject(key);
      saved.put("key", key);
      for (String field :
          List.of(
              "kind",
              "sourceRelativePath",
              "fileSHA",
              "startLine",
              "endLine",
              "textSHA",
              "textBytes",
              "quote",
              "manifestFileId")) {
        JsonNode value = witness.get(field);
        if (value != null) saved.set(field, value.deepCopy());
      }
      JsonNode manifestBlobRef = witness.get("manifestBlobRef");
      if (manifestBlobRef instanceof ObjectNode blob) {
        ObjectNode savedBlob = saved.putObject("manifestBlobRef");
        for (String field : List.of("artifactId", "sha256")) {
          JsonNode value = blob.get(field);
          if (value != null) savedBlob.set(field, value.deepCopy());
        }
      }
      saved.put("verified", Boolean.TRUE.equals(verifiedWitnesses.get(key)));
    }
  }

  private static HistoryInputIndex validateIndex(OntologyRefinementInput input, ObjectNode index) {
    requireExactFields(index, Set.of("definitions", "uses", "taskIndex"), "history input index");
    ArrayNode tasks = array(index.get("taskIndex"), "HISTORY_TASK_INDEX_REQUIRED");
    LinkedHashSet<String> indexed = new LinkedHashSet<>();
    LinkedHashSet<String> nonComputations = new LinkedHashSet<>();
    Map<String, SourceArtifactSelection> sourceSelections = new LinkedHashMap<>();
    for (JsonNode node : tasks) {
      ObjectNode task = object(node, "HISTORY_TASK_INDEX_ENTRY_REQUIRED");
      String taskRef = text(task, "taskRef");
      if (taskRef == null || !indexed.add(taskRef)) throw invalid("HISTORY_TASK_INDEX_INVALID");
      SourceArtifactSelection selection = SourceArtifactSelection.from(taskRef, task.get("selectedArtifacts"));
      if (selection != null) sourceSelections.put(taskRef, selection);
      if (!"COMPUTATION".equals(text(task, "kind"))) nonComputations.add(taskRef);
    }
    List<String> expected = input.scope().taskRefs();
    if (!indexed.equals(new LinkedHashSet<>(expected))) throw invalid("HISTORY_TASK_INDEX_SCOPE_MISMATCH");
    if (indexed.size() != expected.size()) throw invalid("HISTORY_TASK_INDEX_DUPLICATE_SCOPE");
    ArrayNode uses = array(index.get("uses"), "HISTORY_USES_REQUIRED");
    Set<String> useKeys = new HashSet<>();
    LinkedHashSet<String> useTasks = new LinkedHashSet<>();
    for (JsonNode node : uses) {
      ObjectNode use = object(node, "HISTORY_USE_ENTRY_REQUIRED");
      if (!useKeys.add(textRequired(use, "key", "HISTORY_USE_KEY_REQUIRED"))) throw invalid("HISTORY_USE_KEY_DUPLICATE");
      for (JsonNode task : array(use.get("taskRefs"), "HISTORY_USE_TASK_REFS_REQUIRED")) {
        if (!task.isTextual() || !nonComputations.contains(task.textValue())) throw invalid("HISTORY_USE_TASK_REF_INVALID");
        useTasks.add(task.textValue());
      }
    }
    if (!useTasks.equals(nonComputations)) throw invalid("HISTORY_USE_COVERAGE_MISMATCH");
    for (JsonNode node : array(index.get("definitions"), "HISTORY_DEFINITIONS_REQUIRED")) {
      ObjectNode definition = object(node, "HISTORY_INDEX_DEFINITION_REQUIRED");
      for (JsonNode useRef : array(definition.get("useRefs"), "HISTORY_DEFINITION_USE_REFS_REQUIRED")) {
        if (!useRef.isTextual() || !useKeys.contains(useRef.textValue())) throw invalid("HISTORY_DEFINITION_USE_REF_INVALID");
      }
    }
    return new HistoryInputIndex(Map.copyOf(sourceSelections));
  }

  private static void validateLayoutDecisions(ArrayNode decisions) {
    for (JsonNode node : decisions) {
      ObjectNode decision = object(node, "HISTORY_LAYOUT_DECISION_INVALID");
      requireExactFields(
          decision,
          Set.of(
              "kind",
              "parentRef",
              "detailRef",
              "before",
              "basisRefs",
              "relationRefs",
              "connectionFields",
              "authority",
              "meaning"),
          "history layout decision");
      if (!"DOCUMENT_DETAIL".equals(text(decision, "kind"))
          || text(decision, "parentRef") == null
          || text(decision, "detailRef") == null
          || "EXPLICIT_SOURCE_REVIEWED_LAYOUT".equals(text(decision, "authority")) == false
          || text(decision, "meaning") == null) {
        throw invalid("HISTORY_LAYOUT_DECISION_INVALID");
      }
      ObjectNode before = object(decision.get("before"), "HISTORY_LAYOUT_BEFORE_INVALID");
      requireExactFields(before, Set.of("parent", "detail"), "history layout before");
      validateLayoutBeforeObject(object(before.get("parent"), "HISTORY_LAYOUT_BEFORE_INVALID"));
      validateLayoutBeforeObject(object(before.get("detail"), "HISTORY_LAYOUT_BEFORE_INVALID"));
      array(decision.get("basisRefs"), "HISTORY_LAYOUT_BASIS_REFS_INVALID");
      array(decision.get("relationRefs"), "HISTORY_LAYOUT_RELATION_REFS_INVALID");
      array(decision.get("connectionFields"), "HISTORY_LAYOUT_CONNECTION_FIELDS_INVALID");
    }
  }

  private static void validateLayoutBeforeObject(ObjectNode value) {
    requireExactFields(value, Set.of("identity", "existingRef"), "history layout before object");
    if (text(value, "identity") == null || text(value, "existingRef") == null) {
      throw invalid("HISTORY_LAYOUT_BEFORE_INVALID");
    }
  }

  private static void mergeWitnesses(
      Map<String, Boolean> historyWitnesses, Map<String, Boolean> stageWitnesses) {
    for (Map.Entry<String, Boolean> entry : stageWitnesses.entrySet()) {
      historyWitnesses.merge(entry.getKey(), entry.getValue(), (left, right) -> left || right);
    }
  }

  private static void collectRelationCards(
      ObjectNode audit,
      Map<String, Boolean> witnesses,
      Map<String, List<ObjectNode>> verifiedRelationCards,
      Map<String, ObjectNode> latestVerifiedRelationCards,
      Set<String> relationCardRefs) {
    JsonNode cardsNode = audit.get("cards");
    if (!(cardsNode instanceof ArrayNode cards)) return;
    for (JsonNode cardNode : cards) {
      ObjectNode card = object(cardNode, "HISTORY_RELATION_CARD_INVALID");
      String relationRef = text(card, "relationRef");
      if (relationRef == null) throw invalid("HISTORY_RELATION_CARD_INVALID");
      relationCardRefs.add(relationRef);
      if (!relationCardVerified(card, witnesses)) continue;
      verifiedRelationCards
          .computeIfAbsent(relationRef, ignored -> new ArrayList<>())
          .add(card.deepCopy());
      latestVerifiedRelationCards.put(relationRef, card.deepCopy());
    }
  }

  private static void applyLayoutDecisions(
      ObjectNode working,
      ArrayNode decisions,
      Map<String, Boolean> witnesses,
      Map<String, List<ObjectNode>> verifiedRelationCards,
      ArrayNode agentDecisions) {
    Set<String> detailRefs = new HashSet<>();
    for (JsonNode node : decisions) {
      ObjectNode decision = object(node, "HISTORY_LAYOUT_DECISION_INVALID");
      String parentRef = textRequired(decision, "parentRef", "HISTORY_LAYOUT_PARENT_REQUIRED");
      String detailRef = textRequired(decision, "detailRef", "HISTORY_LAYOUT_DETAIL_REQUIRED");
      if (parentRef.equals(detailRef) || !detailRefs.add(detailRef)) {
        throw invalid("HISTORY_LAYOUT_DETAIL_DUPLICATE");
      }
      ObjectNode parent = rootRecord(working, "objects", parentRef);
      ObjectNode detail = rootRecord(working, "objects", detailRef);
      if (parent == null || detail == null) throw invalid("HISTORY_LAYOUT_OBJECT_UNRESOLVED");
      ObjectNode before = object(decision.get("before"), "HISTORY_LAYOUT_BEFORE_INVALID");
      requireLayoutBefore(parent, object(before.get("parent"), "HISTORY_LAYOUT_BEFORE_INVALID"));
      requireLayoutBefore(detail, object(before.get("detail"), "HISTORY_LAYOUT_BEFORE_INVALID"));
      validateLayoutEvidence(decision, working, witnesses, verifiedRelationCards);
      if (detail.get("documentRef") != null && !detail.get("documentRef").isNull()) {
        throw invalid("HISTORY_LAYOUT_DETAIL_ALREADY_BOUND");
      }
      JsonNode parentKind = parent.get("kind");
      if (parentKind != null
          && !parentKind.isNull()
          && !"DOCUMENT".equals(parentKind.textValue())) {
        throw invalid("HISTORY_LAYOUT_PARENT_KIND_CONFLICT");
      }
      parent.put("kind", "DOCUMENT");
      ArrayNode detailLineRefs =
          parent.get("detailLineRefs") instanceof ArrayNode values
              ? values
              : parent.putArray("detailLineRefs");
      if (containsText(detailLineRefs, detailRef)) {
        throw invalid("HISTORY_LAYOUT_DETAIL_DUPLICATE");
      }
      detailLineRefs.add(detailRef);
      detail.put("kind", "DETAIL_LINE");
      detail.put("documentRef", parentRef);
      agentDecisions.add(decision.deepCopy());
    }
  }

  private static void requireLayoutBefore(ObjectNode object, ObjectNode expected) {
    validateLayoutBeforeObject(expected);
    if (!Objects.equals(text(object, "identity"), text(expected, "identity"))
        || !Objects.equals(text(object, "existingRef"), text(expected, "existingRef"))) {
      throw invalid("HISTORY_LAYOUT_BEFORE_MISMATCH");
    }
  }

  private static void validateLayoutEvidence(
      ObjectNode decision,
      ObjectNode working,
      Map<String, Boolean> witnesses,
      Map<String, List<ObjectNode>> verifiedRelationCards) {
    Set<String> basisRefs = requiredVerifiedRefs(decision.get("basisRefs"), witnesses, "HISTORY_LAYOUT_BASIS");
    Set<String> relationRefs = requiredUniqueTexts(decision.get("relationRefs"), "HISTORY_LAYOUT_RELATION_REFS_INVALID");
    ArrayNode connections = array(decision.get("connectionFields"), "HISTORY_LAYOUT_CONNECTION_FIELDS_INVALID");
    if (connections.isEmpty()) throw invalid("HISTORY_LAYOUT_CONNECTION_FIELDS_INVALID");
    for (String relationRef : relationRefs) {
      if (rootRecord(working, "links", relationRef) == null) {
        throw invalid("HISTORY_LAYOUT_RELATION_UNRESOLVED");
      }
      if (!verifiedRelationCards.containsKey(relationRef)) {
        throw invalid("HISTORY_LAYOUT_RELATION_UNVERIFIED");
      }
    }
    for (JsonNode node : connections) {
      ObjectNode connection = object(node, "HISTORY_LAYOUT_CONNECTION_INVALID");
      Set<String> sourceRefs =
          requiredVerifiedRefs(connection.get("sourceRefs"), witnesses, "HISTORY_LAYOUT_CONNECTION_SOURCE_REFS");
      if (!basisRefs.containsAll(sourceRefs)) {
        throw invalid("HISTORY_LAYOUT_CONNECTION_BASIS_MISMATCH");
      }
      if (!relationRefs.isEmpty() && !connectionAppearsIn(relationRefs, connection, verifiedRelationCards)) {
        throw invalid("HISTORY_LAYOUT_CONNECTION_UNSUPPORTED");
      }
    }
  }

  private static Set<String> requiredVerifiedRefs(
      JsonNode node, Map<String, Boolean> witnesses, String code) {
    Set<String> refs = requiredUniqueTexts(node, code + "_INVALID");
    if (refs.isEmpty() || !refs.stream().allMatch(ref -> Boolean.TRUE.equals(witnesses.get(ref)))) {
      throw invalid(code + "_UNVERIFIED");
    }
    return refs;
  }

  private static Set<String> requiredUniqueTexts(JsonNode node, String code) {
    ArrayNode values = array(node, code);
    Set<String> result = new LinkedHashSet<>();
    for (JsonNode value : values) {
      if (!value.isTextual() || !result.add(value.textValue())) throw invalid(code);
    }
    return Set.copyOf(result);
  }

  private static boolean connectionAppearsIn(
      Set<String> relationRefs,
      ObjectNode connection,
      Map<String, List<ObjectNode>> verifiedRelationCards) {
    for (String relationRef : relationRefs) {
      for (ObjectNode card : verifiedRelationCards.getOrDefault(relationRef, List.of())) {
        JsonNode values = card.get("connections");
        if (!(values instanceof ArrayNode connections)) continue;
        for (JsonNode candidate : connections) if (connection.equals(candidate)) return true;
      }
    }
    return false;
  }

  private static boolean containsText(ArrayNode values, String expected) {
    for (JsonNode value : values) if (value.isTextual() && expected.equals(value.textValue())) return true;
    return false;
  }

  private static void projectBusinessScopes(
      ObjectNode working,
      ObjectNode finalCatalog,
      ObjectNode effective,
      ObjectNode projectionData) {
    ArrayNode projected = projectionData.putArray("businessScopes");
    JsonNode scenarios = finalCatalog.path("explanationLayer").get("scenarios");
    if (scenarios instanceof ArrayNode values) {
      object(effective.get("metadata"), "HISTORY_EFFECTIVE_METADATA_REQUIRED")
          .set("historyPresentationScenarios", values.deepCopy());
      ArrayNode issues = array(effective.get("issues"), "HISTORY_EFFECTIVE_ISSUES_REQUIRED");
      Set<String> scenarioKeys = new HashSet<>();
      for (JsonNode node : values) {
        ObjectNode scenario = node instanceof ObjectNode value ? value : null;
        if (scenario == null || !projectPresentationScenario(working, scenario, projected, scenarioKeys)) {
          appendIssue(
              issues,
              "HISTORY_PRESENTATION_SCENARIO_UNRESOLVED",
              "scenario",
              scenario == null ? null : text(scenario, "key"));
        }
      }
    }
    for (JsonNode node : copiedArray(working, "scopes")) {
      ObjectNode scope = object(node, "HISTORY_READING_SCOPE_INVALID");
      ObjectNode view = projected.addObject();
      view.put("key", textRequired(scope, "key", "HISTORY_READING_SCOPE_KEY_REQUIRED"));
      view.put("name", textRequired(scope, "name", "HISTORY_READING_SCOPE_NAME_REQUIRED"));
      view.set("objectRefs", array(scope.get("objectRefs"), "HISTORY_READING_SCOPE_OBJECT_REFS_REQUIRED").deepCopy());
      view.set("recordKeys", array(scope.get("recordRefs"), "HISTORY_READING_SCOPE_RECORD_REFS_REQUIRED").deepCopy());
    }
  }

  private static boolean projectPresentationScenario(
      ObjectNode working, ObjectNode scenario, ArrayNode projected, Set<String> scenarioKeys) {
    String key = text(scenario, "key");
    String title = text(scenario, "title");
    JsonNode nodeRefs = scenario.get("nodeRefs");
    JsonNode relationRefs = scenario.get("relationRefs");
    if (key == null
        || key.isBlank()
        || title == null
        || title.isBlank()
        || !(nodeRefs instanceof ArrayNode nodes)
        || !(relationRefs instanceof ArrayNode relations)
        || scenarioKeys.contains(key)) return false;
    for (JsonNode ref : nodes) if (!ref.isTextual() || rootRecord(working, "objects", ref.textValue()) == null) return false;
    for (JsonNode ref : relations) if (!ref.isTextual() || rootRecord(working, "links", ref.textValue()) == null) return false;
    scenarioKeys.add(key);
    ObjectNode view = projected.addObject();
    view.put("key", key);
    view.put("name", title);
    view.set("objectRefs", nodes.deepCopy());
    view.set("recordKeys", relations.deepCopy());
    return true;
  }

  private static LoadedFile readReferenced(Path directory, ObjectNode reference) throws IOException {
    requireExactFields(reference, FILE_REFERENCE_FIELDS, "history file reference");
    String declaredPath = textRequired(reference, "path", "HISTORY_FILE_PATH_REQUIRED");
    String expectedSha = textRequired(reference, "sha256", "HISTORY_FILE_SHA_REQUIRED");
    requireHash(expectedSha, "history file SHA-256");
    Path path = Path.of(declaredPath);
    if (!path.isAbsolute()) path = directory.resolve(path).normalize();
    byte[] bytes = Files.readAllBytes(path);
    String actualSha = sha256(bytes);
    if (!expectedSha.equals(actualSha)) throw invalid("HISTORY_FILE_SHA256_MISMATCH");
    return new LoadedFile(path, bytes, actualSha);
  }

  private static JsonNode parse(byte[] bytes) throws IOException {
    return JSON.readTree(bytes);
  }

  private static String strictUtf8(byte[] bytes, String code) {
    try {
      String value =
          StandardCharsets.UTF_8
              .newDecoder()
              .onMalformedInput(CodingErrorAction.REPORT)
              .onUnmappableCharacter(CodingErrorAction.REPORT)
              .decode(ByteBuffer.wrap(bytes))
              .toString();
      if (!Arrays.equals(bytes, value.getBytes(StandardCharsets.UTF_8))) throw invalid(code);
      return value;
    } catch (CharacterCodingException invalidUtf8) {
      throw invalid(code);
    }
  }

  private static boolean sameBusinessState(ObjectNode left, ObjectNode right) {
    for (String collection : BUSINESS_COLLECTIONS) {
      JsonNode leftValue = left.get(collection);
      JsonNode rightValue = right.get(collection);
      if (leftValue == null) leftValue = JSON.createArrayNode();
      if (rightValue == null) rightValue = JSON.createArrayNode();
      if (!leftValue.equals(rightValue)) return false;
    }
    return true;
  }

  private static Target target(ObjectNode working, ObjectNode operation) {
    String collection = text(operation, "collection");
    String key = text(operation, "key");
    if ("properties".equals(collection)) {
      String ownerRef = text(operation, "ownerRef");
      ObjectNode owner = rootRecord(working, "objects", ownerRef);
      PropertyLocation location = propertyLocation(owner, key);
      if (location == null) throw invalid("HISTORY_PROPERTY_TARGET_MISSING");
      return new PropertyTarget(location.properties(), location.index(), location.value());
    }
    ArrayNode values = rootArray(working, collection);
    int index = indexOf(values, key);
    if (index < 0) throw invalid("HISTORY_RECORD_TARGET_MISSING");
    JsonNode value = values.get(index);
    if (!(value instanceof ObjectNode object)) throw invalid("HISTORY_RECORD_TARGET_INVALID");
    return new RootTarget(values, index, object);
  }

  private static boolean matchesPartialBefore(JsonNode current, JsonNode before, JsonNode absentBefore) {
    if (!(current instanceof ObjectNode object) || !(before instanceof ObjectNode expected)) return false;
    var fields = expected.fields();
    while (fields.hasNext()) {
      Map.Entry<String, JsonNode> field = fields.next();
      if (!field.getValue().equals(object.get(field.getKey()))) return false;
    }
    if (absentBefore == null || absentBefore.isNull()) return true;
    if (!(absentBefore instanceof ArrayNode fieldsAbsent)) return false;
    for (JsonNode name : fieldsAbsent) {
      if (!name.isTextual() || object.has(name.textValue())) return false;
    }
    return true;
  }

  private static Map<String, VerifiedSourceTextDocument> documentsByPath(
      VerifiedSourceTextSet sourceTexts) {
    Map<String, VerifiedSourceTextDocument> documents = new HashMap<>();
    for (VerifiedSourceTextDocument document : sourceTexts.documents()) {
      if (documents.put(document.path(), document) != null) throw invalid("HISTORY_SOURCE_PATH_DUPLICATE");
    }
    return documents;
  }

  private static String lines(String text, int startLine, int endLine) {
    int line = 1;
    int start = 0;
    int end = text.length();
    for (int index = 0; index < text.length(); index++) {
      if (line == startLine) {
        start = index;
        break;
      }
      if (text.charAt(index) == '\n') line++;
    }
    if (line != startLine) return null;
    line = startLine;
    for (int index = start; index < text.length(); index++) {
      if (text.charAt(index) == '\n' && line++ == endLine) {
        end = index + 1;
        return text.substring(start, end);
      }
    }
    return line == endLine ? text.substring(start) : null;
  }

  private static void fileReference(ArrayNode artifacts, String kind, String path, String sha256) {
    ObjectNode entry = artifacts.addObject();
    entry.put("kind", kind);
    entry.put("path", path);
    entry.put("sha256", sha256);
  }

  private static void appendIssue(ArrayNode issues, String code, String kind, String key) {
    ObjectNode issue = issues.addObject();
    issue.put("code", code);
    if (kind != null) issue.put("kind", kind);
    if (key != null) issue.put("key", key);
  }

  private static void copyArray(ObjectNode source, ObjectNode target, String name) {
    target.set(name, copiedArray(source, name));
  }

  private static void copyArrayAs(ObjectNode source, ObjectNode target, String sourceName, String targetName) {
    target.set(targetName, copiedArray(source, sourceName));
  }

  private static ArrayNode copiedArray(ObjectNode source, String name) {
    JsonNode value = source.get(name);
    return value instanceof ArrayNode array ? array.deepCopy() : JSON.createArrayNode();
  }

  private static void copyInto(ArrayNode from, ArrayNode to) {
    for (JsonNode value : from) to.add(value.deepCopy());
  }

  private static ArrayNode rootArray(ObjectNode root, String collection) {
    if (!ROOT_COLLECTIONS.contains(collection)) throw invalid("HISTORY_COLLECTION_UNSUPPORTED");
    JsonNode value = root.get(collection);
    if (value == null) {
      ArrayNode created = JSON.createArrayNode();
      root.set(collection, created);
      return created;
    }
    return array(value, "HISTORY_COLLECTION_ARRAY_REQUIRED");
  }

  private static ObjectNode rootRecord(ObjectNode root, String collection, String key) {
    if (key == null) return null;
    ArrayNode values = rootArray(root, collection);
    int index = indexOf(values, key);
    return index < 0 || !(values.get(index) instanceof ObjectNode object) ? null : object;
  }

  private static int indexOf(ArrayNode values, String key) {
    for (int index = 0; index < values.size(); index++) {
      JsonNode node = values.get(index);
      if (node instanceof ObjectNode object && key.equals(text(object, "key"))) return index;
    }
    return -1;
  }

  private static ArrayNode propertyArray(ObjectNode owner) {
    JsonNode properties = owner.get("properties");
    if (properties == null) {
      ArrayNode created = JSON.createArrayNode();
      owner.set("properties", created);
      return created;
    }
    return array(properties, "HISTORY_PROPERTIES_ARRAY_REQUIRED");
  }

  private static ObjectNode property(ObjectNode owner, String key) {
    PropertyLocation location = propertyLocation(owner, key);
    return location == null ? null : location.value();
  }

  private static PropertyLocation propertyLocation(ObjectNode owner, String key) {
    if (owner == null) return null;
    ArrayNode properties = propertyArray(owner);
    int index = indexOf(properties, key);
    if (index < 0 || !(properties.get(index) instanceof ObjectNode value)) return null;
    return new PropertyLocation(properties, index, value);
  }

  private static ArrayNode array(JsonNode node, String code) {
    if (node instanceof ArrayNode array) return array;
    throw invalid(code);
  }

  private static ObjectNode object(JsonNode node, String code) {
    if (node instanceof ObjectNode object) return object;
    throw invalid(code);
  }

  private static String text(ObjectNode node, String field) {
    JsonNode value = node.get(field);
    return value != null && value.isTextual() ? value.textValue() : null;
  }

  private static String textRequired(ObjectNode node, String field, String code) {
    String value = text(node, field);
    if (value == null || value.isBlank()) throw invalid(code);
    return value;
  }

  private static int positiveInt(ObjectNode node, String field) {
    JsonNode value = node.get(field);
    return value != null && value.canConvertToInt() && value.intValue() > 0 ? value.intValue() : -1;
  }

  private static void requireExactFields(ObjectNode node, Set<String> expected, String subject) {
    Set<String> actual = new HashSet<>();
    node.fieldNames().forEachRemaining(actual::add);
    if (!actual.equals(expected)) throw invalid("HISTORY_" + subject.replace(' ', '_').toUpperCase() + "_FIELDS_INVALID");
  }

  private static void requireAllowedFields(
      ObjectNode node, Set<String> required, Set<String> optional, String subject) {
    Set<String> actual = new HashSet<>();
    node.fieldNames().forEachRemaining(actual::add);
    Set<String> allowed = new HashSet<>(required);
    allowed.addAll(optional);
    if (!actual.containsAll(required) || !allowed.containsAll(actual)) {
      throw invalid("HISTORY_" + subject.replace(' ', '_').toUpperCase() + "_FIELDS_INVALID");
    }
  }

  private static void requireHash(String value, String subject) {
    if (!isHash(value)) throw invalid(subject + " is invalid");
  }

  private static boolean isHash(String value) {
    return value != null && value.matches("[0-9a-f]{64}");
  }

  private static String sha256(byte[] bytes) {
    try {
      return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
    } catch (NoSuchAlgorithmException impossible) {
      throw new IllegalStateException(impossible);
    }
  }

  private static IllegalArgumentException invalid(String code) {
    return new IllegalArgumentException(code);
  }

  private record LoadedFile(Path path, byte[] bytes, String sha256) {}

  private record HistoryArtifact(String kind, String taskRef, LoadedFile file) {}

  private record HistoryAncestry(
      LoadedFile file,
      ObjectNode summary,
      ArrayNode artifactIndex,
      ArrayNode bindings,
      List<HistoryArtifact> artifacts) {}

  private record Stage(
      String kind,
      LoadedFile baselineFile,
      LoadedFile auditFile,
      LoadedFile resultFile,
      ObjectNode baseline,
      ObjectNode audit,
      ObjectNode result) {}

  private record SourceRecord(
      String sourceKind,
      String responseFingerprint,
      ObjectNode payload,
      PrivateNormalizedResponse privateNormalizedResponse) {}

  private record PrivateNormalizedResponse(String normalizedPath, String sha256) {}

  private record SourceArtifactSelection(String normalizedResponsePath) {
    static SourceArtifactSelection from(String taskRef, JsonNode node) {
      if (node == null || node.isNull()) return null;
      ObjectNode selected = object(node, "HISTORY_SELECTED_ARTIFACTS_INVALID");
      if (selected.isEmpty()) return null;
      if (!(selected.get("responsePath") instanceof ObjectNode responsePath)) return null;
      String path = text(responsePath, "path");
      if (path == null) throw invalid("HISTORY_SELECTED_RESPONSE_PATH_REQUIRED");
      if (path.isBlank()) return null;
      return new SourceArtifactSelection(normalizeArtifactPath(path));
    }
  }

  private record HistoryInputIndex(Map<String, SourceArtifactSelection> sourceSelections) {}

  private record InputSourceSelection(String taskRef, Set<String> availableSources) {}

  private record InputSnapshot(
      List<ObjectNode> records,
      Map<String, InputSourceSelection> sourceSelections,
      ObjectNode scope,
      JsonNode baseCheckpoint,
      ArrayNode rawArtifacts) {
    static InputSnapshot capture(OntologyRefinementInput input) {
      List<ObjectNode> records = input.records();
      ObjectNode wire = input.toJson();
      return new InputSnapshot(
          records,
          readInputSourceSelections(wire.get("sourceSelections")),
          object(wire.get("scope"), "HISTORY_INPUT_SCOPE_REQUIRED").deepCopy(),
          wire.get("baseCheckpoint"),
          copiedArray(wire, "rawArtifacts"));
    }
  }

  private static Map<String, InputSourceSelection> readInputSourceSelections(JsonNode node) {
    ArrayNode values = array(node, "HISTORY_INPUT_SOURCE_SELECTIONS_REQUIRED");
    Map<String, InputSourceSelection> selections = new LinkedHashMap<>();
    for (JsonNode nodeValue : values) {
      ObjectNode selection = object(nodeValue, "HISTORY_INPUT_SOURCE_SELECTION_INVALID");
      String taskRef = textRequired(selection, "taskRef", "HISTORY_INPUT_SOURCE_SELECTION_TASK_REQUIRED");
      Set<String> availableSources =
          requiredUniqueTexts(
              selection.get("availableSources"), "HISTORY_INPUT_SOURCE_SELECTION_SOURCES_INVALID");
      if (availableSources.isEmpty()
          || selections.put(taskRef, new InputSourceSelection(taskRef, availableSources)) != null) {
        throw invalid("HISTORY_INPUT_SOURCE_SELECTION_INVALID");
      }
    }
    return Map.copyOf(selections);
  }

  private static final class SourceRecordIndex {
    private final Map<String, List<SourceRecord>> recordsByAddress;

    private SourceRecordIndex(Map<String, List<SourceRecord>> recordsByAddress) {
      this.recordsByAddress = recordsByAddress;
    }

    static SourceRecordIndex create(
        List<ObjectNode> records, Map<String, InputSourceSelection> sourceSelections) {
      Map<String, LinkedHashMap<String, SourceRecord>> indexed = new LinkedHashMap<>();
      Map<String, Set<String>> sourceKindsByTask = new LinkedHashMap<>();
      for (ObjectNode record : records) {
        String taskRef = textRequired(record, "taskRef", "HISTORY_SOURCE_TASK_REQUIRED");
        String sourceKind = textRequired(record, "sourceKind", "HISTORY_SOURCE_KIND_REQUIRED");
        String responseFingerprint = text(record, "responseFingerprint");
        ObjectNode payload = record.get("payload") instanceof ObjectNode value ? value : null;
        SourceRecord source =
            new SourceRecord(
                sourceKind,
                responseFingerprint,
                payload,
                privateNormalizedResponse(record, sourceKind));
        sourceKindsByTask.computeIfAbsent(taskRef, ignored -> new LinkedHashSet<>()).add(sourceKind);
        for (JsonNode node : array(record.get("recordKeys"), "HISTORY_SOURCE_RECORD_KEYS_REQUIRED")) {
          ObjectNode key = object(node, "HISTORY_SOURCE_RECORD_KEY_INVALID");
          if (!taskRef.equals(text(key, "taskRef"))) continue;
          String category = textRequired(key, "category", "HISTORY_SOURCE_CATEGORY_REQUIRED");
          String path = textRequired(key, "path", "HISTORY_SOURCE_PATH_REQUIRED");
          String keyFingerprint = text(key, "responseFingerprint");
          if (responseFingerprint != null
              && keyFingerprint != null
              && !responseFingerprint.equals(keyFingerprint)) {
            throw invalid("HISTORY_SOURCE_ARTIFACT_SHA_MISMATCH");
          }
          String address = recordAddress(taskRef, category, path);
          indexed
              .computeIfAbsent(address, ignored -> new LinkedHashMap<>())
              .compute(
                  sourceKind + "\u0000" + responseFingerprint,
                  (ignored, existing) -> {
                    if (existing != null) throw invalid("HISTORY_SOURCE_RECORD_DUPLICATE");
                    return source;
                  });
        }
      }
      validateInputSourceSelections(sourceSelections, sourceKindsByTask);
      Map<String, List<SourceRecord>> immutable = new LinkedHashMap<>();
      for (Map.Entry<String, LinkedHashMap<String, SourceRecord>> entry : indexed.entrySet()) {
        immutable.put(entry.getKey(), List.copyOf(entry.getValue().values()));
      }
      return new SourceRecordIndex(Map.copyOf(immutable));
    }

    SourceResolution resolve(String recordAddress, SourceArtifactSelection selection) {
      List<SourceRecord> candidates = recordsByAddress.getOrDefault(recordAddress, List.of());
      if (candidates.isEmpty()) {
        return SourceResolution.unresolved("HISTORY_SOURCE_RECORD_AMBIGUOUS_OR_MISSING", List.of());
      }
      if (selection == null) {
        return candidates.size() == 1
            ? resolved(candidates.get(0))
            : SourceResolution.unresolved(
                "HISTORY_SOURCE_RECORD_AMBIGUOUS_OR_MISSING", candidateFingerprints(candidates));
      }
      List<SourceRecord> selectedPrivate = new ArrayList<>();
      List<SourceRecord> privateCandidates = new ArrayList<>();
      List<SourceRecord> canonicalCandidates = new ArrayList<>();
      for (SourceRecord candidate : candidates) {
        if (candidate.privateNormalizedResponse() != null) {
          privateCandidates.add(candidate);
          if (selection.normalizedResponsePath().equals(candidate.privateNormalizedResponse().normalizedPath())) {
            requirePrivateFingerprint(candidate);
            selectedPrivate.add(candidate);
          }
        } else if ("CANONICAL_PUBLICATION".equals(candidate.sourceKind())) {
          canonicalCandidates.add(candidate);
        }
      }
      if (selectedPrivate.size() == 1) return resolved(selectedPrivate.get(0));
      if (selectedPrivate.size() > 1) {
        return SourceResolution.unresolved(
            "HISTORY_SOURCE_RECORD_AMBIGUOUS_OR_MISSING", candidateFingerprints(selectedPrivate));
      }
      if (privateCandidates.isEmpty() && canonicalCandidates.size() == 1) {
        return resolved(canonicalCandidates.get(0));
      }
      return SourceResolution.unresolved(
          "HISTORY_SOURCE_RECORD_AMBIGUOUS_OR_MISSING", candidateFingerprints(candidates));
    }

    private static SourceResolution resolved(SourceRecord source) {
      if (!isHash(source.responseFingerprint())) {
        throw invalid("HISTORY_SOURCE_ARTIFACT_SHA_REQUIRED");
      }
      return SourceResolution.resolved(source);
    }

    private static void requirePrivateFingerprint(SourceRecord source) {
      PrivateNormalizedResponse normalizedResponse = source.privateNormalizedResponse();
      if (!isHash(normalizedResponse.sha256())
          || !normalizedResponse.sha256().equals(source.responseFingerprint())) {
        throw invalid("HISTORY_SOURCE_ARTIFACT_SHA_MISMATCH");
      }
    }
  }

  private record SourceResolution(
      SourceRecord source, String code, List<String> candidateFingerprints) {
    static SourceResolution resolved(SourceRecord source) {
      return new SourceResolution(source, null, List.of());
    }

    static SourceResolution unresolved(String code, List<String> candidateFingerprints) {
      return new SourceResolution(null, code, List.copyOf(candidateFingerprints));
    }

    boolean resolved() {
      return source != null;
    }
  }

  private static PrivateNormalizedResponse privateNormalizedResponse(
      ObjectNode record, String sourceKind) {
    if (!"PRIVATE_EXPERIMENT_V2".equals(sourceKind)) return null;
    if (!(record.get("privateMetadata") instanceof ObjectNode metadata)
        || !(metadata.get("candidate") instanceof ObjectNode candidate)
        || !(candidate.get("normalizedResponse") instanceof ObjectNode normalizedResponse)) {
      return null;
    }
    String path = text(normalizedResponse, "path");
    String sha256 = text(normalizedResponse, "sha256");
    if (path == null || sha256 == null) return null;
    return new PrivateNormalizedResponse(normalizeArtifactPath(path), sha256);
  }

  private static void validateInputSourceSelections(
      Map<String, InputSourceSelection> sourceSelections, Map<String, Set<String>> sourceKindsByTask) {
    for (InputSourceSelection selection : sourceSelections.values()) {
      Set<String> actual = sourceKindsByTask.get(selection.taskRef());
      if (actual == null || !actual.equals(selection.availableSources())) {
        throw invalid("HISTORY_INPUT_SOURCE_SELECTION_MISMATCH");
      }
    }
  }

  private static List<String> candidateFingerprints(List<SourceRecord> candidates) {
    LinkedHashSet<String> fingerprints = new LinkedHashSet<>();
    for (SourceRecord candidate : candidates) {
      if (isHash(candidate.responseFingerprint())) fingerprints.add(candidate.responseFingerprint());
    }
    return List.copyOf(fingerprints);
  }

  private static String recordAddress(String taskRef, String category, String path) {
    return taskRef + "|" + category + "|" + path;
  }

  private static String normalizeArtifactPath(String value) {
    try {
      return Path.of(value).toAbsolutePath().normalize().toString();
    } catch (RuntimeException invalidPath) {
      throw invalid("HISTORY_SOURCE_ARTIFACT_PATH_INVALID");
    }
  }

  private record PropertyLocation(ArrayNode properties, int index, ObjectNode value) {}

  private sealed interface Target permits RootTarget, PropertyTarget {
    ObjectNode value();

    void remove();
  }

  private record RootTarget(ArrayNode records, int index, ObjectNode value) implements Target {
    @Override
    public void remove() {
      records.remove(index);
    }
  }

  private record PropertyTarget(ArrayNode properties, int index, ObjectNode value) implements Target {
    @Override
    public void remove() {
      properties.remove(index);
    }
  }

  private static final class PreimageFailure extends RuntimeException {}

  private record CanonicalDefinition(
      String id,
      ArrayNode facts,
      Set<String> members,
      List<ObjectNode> memberRefs,
      List<ObjectNode> existingFacets) {}

  private static final class DefinitionCatalog {
    private final Map<String, CanonicalDefinition> byExistingRef;

    private DefinitionCatalog(Map<String, CanonicalDefinition> byExistingRef) {
      this.byExistingRef = byExistingRef;
    }

    static DefinitionCatalog read(ObjectNode index, ObjectNode canonical) {
      if (!"cross-group-experiment-v1".equals(text(canonical, "schemaVersion"))) {
        throw invalid("HISTORY_CANONICAL_SCHEMA_MISMATCH");
      }
      Map<String, String> idsByKey = new HashMap<>();
      for (JsonNode node : array(index.get("definitions"), "HISTORY_DEFINITIONS_REQUIRED")) {
        ObjectNode definition = object(node, "HISTORY_INDEX_DEFINITION_REQUIRED");
        String key = textRequired(definition, "key", "HISTORY_INDEX_DEFINITION_KEY_REQUIRED");
        String id = textRequired(definition, "id", "HISTORY_INDEX_DEFINITION_ID_REQUIRED");
        if (idsByKey.put(key, id) != null) throw invalid("HISTORY_INDEX_DEFINITION_DUPLICATE");
      }
      Map<String, ObjectNode> canonicalById = new HashMap<>();
      for (JsonNode node : array(canonical.get("definitions"), "HISTORY_CANONICAL_DEFINITIONS_REQUIRED")) {
        ObjectNode definition = object(node, "HISTORY_CANONICAL_DEFINITION_REQUIRED");
        String id = textRequired(definition, "id", "HISTORY_CANONICAL_DEFINITION_ID_REQUIRED");
        if (canonicalById.put(id, definition) != null) throw invalid("HISTORY_CANONICAL_DEFINITION_DUPLICATE");
      }
      Map<String, CanonicalDefinition> byExistingRef = new LinkedHashMap<>();
      for (Map.Entry<String, String> entry : idsByKey.entrySet()) {
        ObjectNode definition = canonicalById.get(entry.getValue());
        if (definition == null) throw invalid("HISTORY_CANONICAL_DEFINITION_MISSING");
        if (text(definition, "definition") == null) throw invalid("HISTORY_CANONICAL_DEFINITION_TEXT_REQUIRED");
        ArrayNode facts = array(definition.get("facts"), "HISTORY_CANONICAL_FACTS_REQUIRED");
        for (JsonNode fact : facts) object(fact, "HISTORY_CANONICAL_FACT_INVALID");
        ArrayNode membersNode = array(definition.get("members"), "HISTORY_CANONICAL_MEMBERS_REQUIRED");
        LinkedHashSet<String> members = new LinkedHashSet<>();
        for (JsonNode member : membersNode) {
          if (!member.isTextual() || !members.add(member.textValue())) throw invalid("HISTORY_CANONICAL_MEMBER_INVALID");
        }
        ArrayNode refs = array(definition.get("memberRefs"), "HISTORY_CANONICAL_MEMBER_REFS_REQUIRED");
        List<ObjectNode> memberRefs = new ArrayList<>();
        for (JsonNode ref : refs) memberRefs.add(object(ref, "HISTORY_CANONICAL_MEMBER_REF_INVALID").deepCopy());
        List<ObjectNode> existingFacets = new ArrayList<>();
        JsonNode sourceFacets = definition.get("sourceFacets");
        if (sourceFacets != null) {
          for (JsonNode facet : array(sourceFacets, "HISTORY_CANONICAL_SOURCE_FACETS_INVALID")) {
            existingFacets.add(object(facet, "HISTORY_CANONICAL_SOURCE_FACET_INVALID").deepCopy());
          }
        }
        byExistingRef.put(
            entry.getKey(),
            new CanonicalDefinition(
                entry.getValue(),
                facts.deepCopy(),
                Set.copyOf(members),
                List.copyOf(memberRefs),
                List.copyOf(existingFacets)));
      }
      return new DefinitionCatalog(Map.copyOf(byExistingRef));
    }

    CanonicalDefinition forExistingRef(String existingRef) {
      return byExistingRef.get(existingRef);
    }
  }
}
