package org.sourceanalysis.app.analysis.knowledge;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyCorrectionDraft;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUsePublishedOutcome;
import org.sourceanalysis.app.artifact.AnalysisRunId;
import org.sourceanalysis.app.artifact.AnalysisStepKey;
import org.sourceanalysis.app.artifact.AnalysisStepModuleAddress;
import org.sourceanalysis.app.artifact.ArtifactId;
import org.sourceanalysis.app.artifact.ArtifactPolicyKey;
import org.sourceanalysis.app.artifact.ArtifactReference;
import org.sourceanalysis.app.artifact.CanonicalEnvelopeKind;
import org.sourceanalysis.app.artifact.CanonicalJsonCodec;
import org.sourceanalysis.app.artifact.CanonicalMediaType;
import org.sourceanalysis.app.artifact.CanonicalModuleArtifactStore;
import org.sourceanalysis.app.artifact.ImmutableBytes;
import org.sourceanalysis.app.artifact.ModulePublicationReference;
import org.sourceanalysis.app.artifact.Sha256Digest;
import org.sourceanalysis.app.runtime.ArtifactView;
import org.sourceanalysis.app.runtime.BusinessOutputArtifactKey;
import org.sourceanalysis.app.runtime.OntologyCorrectionDraftRows;

/** Projects one explicitly selected saved diagnostic without reopening the analysis history. */
public final class OntologyCorrectionDraftArtifact {
  private static final CanonicalJsonCodec JSON = new CanonicalJsonCodec();
  private static final String RESULTS = "ontology-pair-results.jsonl";
  private static final String MAPS = "ontology-source-map.jsonl";
  private static final Set<String> FILES = Set.of(RESULTS, MAPS);
  private OntologyCorrectionDraftArtifact() {}

  public static ArtifactView read(CanonicalModuleArtifactStore store, AnalysisRunId runId,
      ModulePublicationReference checkpoint, String taskRef, int maxBytes) {
    if (store == null || runId == null || checkpoint == null || taskRef == null || taskRef.isBlank()
        || maxBytes <= 0 || !(checkpoint.address() instanceof AnalysisStepModuleAddress address)
        || !runId.equals(address.runId()) || address.analysisStepKey() != AnalysisStepKey.REPOSITORY_KNOWLEDGE
        || address.moduleNumber() != 6 || !"ontology-catalog-publisher".equals(address.moduleKey())) throw invalid();
    var identity = store.verifyPublicationBytes(checkpoint, Set.of());
    var receipt = identity.receipt();
    if (!checkpoint.address().equals(receipt.address()) || !checkpoint.moduleArtifactRoot().equals(receipt.moduleArtifactRoot())
        || !checkpoint.moduleReceiptId().equals(receipt.moduleReceiptId())) throw invalid();
    ObjectNode result = JsonNodeFactory.instance.objectNode();
    result.put("schemaVersion", "ontology-correction-draft-v1");
    result.put("dispatchAllowed", false);
    result.put("runId", runId.value());
    result.put("taskRef", taskRef);
    result.set("publication", OntologyPublicationSupport.metadataNode(checkpoint));
    ArrayNode drafts = result.putArray("drafts");
    if ("v24".equals(receipt.moduleVersion())) {
      result.put("state", "missingSelectedOutcomeRef");
      result.put("selectionVerified", false);
      return view(runId, result, maxBytes);
    }
    if (!OntologyUsePublicationContract.isScopedProducer(receipt.moduleVersion())) throw invalid();
    Map<String, OntologyCorrectionDraftRows.Selection> selections = new HashMap<>();
    var first = store.visitVerifiedPayloads(checkpoint, FILES, (descriptor, input) -> {
      String name = descriptor.fileName();
      return OntologyCorrectionDraftRows.locate(input, RESULTS.equals(name) ? "OUTCOME" : "SOURCE_MAP", taskRef, maxBytes);
    });
    if (!receipt.equals(first.receipt())) throw invalid();
    for (var visit : first.payloads()) {
      String name = visit.descriptor().fileName();
      validatePolicy(store, visit.descriptor(), receipt.moduleVersion());
      if (selections.putIfAbsent(name, visit.value()) != null) throw invalid();
    }
    if (!selections.keySet().equals(FILES)) throw invalid();
    var second = store.visitVerifiedPayloads(checkpoint, FILES, (descriptor, input) -> {
      var selection = selections.get(descriptor.fileName());
      if (selection == null) throw invalid();
      return OntologyCorrectionDraftRows.capture(input, selection.offset(), selection.length());
    });
    if (!receipt.equals(second.receipt())) throw invalid();
    Map<String, ObjectNode> selectedRows = new HashMap<>();
    Map<String, org.sourceanalysis.app.artifact.ArtifactDescriptor> descriptors = new HashMap<>();
    long retained = 0;
    for (var visit : second.payloads()) {
      var row = JSON.parseCanonical(ImmutableBytes.copyOf(visit.value()));
      if (!(row instanceof ObjectNode object) || selectedRows.putIfAbsent(visit.descriptor().fileName(), object) != null) throw invalid();
      descriptors.put(visit.descriptor().fileName(), visit.descriptor());
      retained = Math.addExact(retained, visit.value().length);
    }
    if (!selectedRows.keySet().equals(FILES)) throw invalid();
    ObjectNode outcomeRow = selectedRows.get(RESULTS), sourceRow = selectedRows.get(MAPS);
    ObjectNode resultHeader = selections.get(RESULTS).header(), mapHeader = selections.get(MAPS).header();
    validateHeaders(resultHeader, mapHeader, descriptors.get(RESULTS).schemaVersion(), taskRef);
    String resultsSchema = descriptors.get(RESULTS).schemaVersion();
    Set<String> resultFields = OntologyUsePublicationContract.matchesSchema("ontology-use-round-result-v3", resultsSchema)
        ? Set.of("schemaVersion", "artifactType", "recordKind", "outcome", "outcomeSha256", "sourceMapSha256", "outcomeWireVersion", "programResolution", "programResolutionSha256", "actualInputFingerprint")
        : Set.of("schemaVersion", "artifactType", "recordKind", "outcome", "outcomeSha256", "sourceMapSha256", "outcomeWireVersion");
    if (!fields(outcomeRow).equals(resultFields)
        || !resultsSchema.equals(outcomeRow.path("schemaVersion").asText())
        || !OntologyCatalogPublisher.PAIR_RESULTS_TYPE.equals(outcomeRow.path("artifactType").asText())
        || !"OUTCOME".equals(outcomeRow.path("recordKind").asText())
        || !OntologyUsePublishedOutcome.VERSION.equals(outcomeRow.path("outcomeWireVersion").asText())
        || !fields(sourceRow).equals(Set.of("schemaVersion", "artifactType", "recordKind", "taskRef", "sourceMap", "sourceMapSha256"))
        || !OntologyUsePublicationContract.matchesSchema("ontology-use-source-map-v2", sourceRow.path("schemaVersion").asText())
        || !OntologyCatalogPublisher.SOURCE_MAP_TYPE.equals(sourceRow.path("artifactType").asText())
        || !"SOURCE_MAP".equals(sourceRow.path("recordKind").asText())
        || !taskRef.equals(sourceRow.path("taskRef").asText())) throw invalid();
    ObjectNode savedOutcome = object(outcomeRow.path("outcome"));
    if (!taskRef.equals(savedOutcome.path("taskRef").asText())
        || !hash(savedOutcome).equals(outcomeRow.path("outcomeSha256").asText())) throw invalid();
    JsonNode source = sourceRow.get("sourceMap"), sourceHash = sourceRow.get("sourceMapSha256");
    if (source == null || sourceHash == null || !sourceHash.equals(outcomeRow.get("sourceMapSha256"))) throw invalid();
    ObjectNode sourceMap = null;
    if (source.isNull()) { if (!sourceHash.isNull()) throw invalid(); }
    else {
      sourceMap = object(source);
      if (!sourceHash.isTextual() || !hash(sourceMap).equals(sourceHash.textValue())) throw invalid();
    }
    OntologyUsePublishedOutcome outcome = OntologyUsePublishedOutcome.reopen(savedOutcome, sourceMap);
    ObjectNode selected = result.putObject("selectedOutcome");
    selected.put("outcomeSha256", outcomeRow.path("outcomeSha256").asText());
    if (sourceHash.isNull()) selected.putNull("sourceMapSha256"); else selected.put("sourceMapSha256", sourceHash.asText());
    selected.put("responseFingerprint", outcome.responseFingerprint());
    selected.put("kind", outcome.kind().name());
    selected.put("status", outcome.status().name());
    selected.put("resultArtifactId", descriptors.get(RESULTS).artifactId().value());
    selected.put("resultArtifactSha256", descriptors.get(RESULTS).sha256().value());
    selected.put("sourceMapArtifactId", descriptors.get(MAPS).artifactId().value());
    selected.put("sourceMapArtifactSha256", descriptors.get(MAPS).sha256().value());
    if (outcome.response().isEmpty()) result.put("state", "NO_SAVED_RESPONSE");
    else {
      result.put("state", "SAVED_VALIDATION_DIAGNOSTIC");
      for (OntologyCorrectionDraft draft : OntologyCorrectionDraft.fromPublishedOutcome(outcome)) drafts.add(draft.toJson());
    }
    result.put("selectionVerified", true);
    ObjectNode io = result.putObject("io");
    io.put("verifiedBytes", Math.addExact(first.verifiedBytes(), second.verifiedBytes()));
    io.put("streamedBytes", Math.addExact(first.streamedBytes(), second.streamedBytes()));
    io.put("retainedRowBytes", retained);
    OntologyCatalogPublisher.requireCurrentPublicSafety(result, "");
    return view(runId, result, maxBytes);
  }

  private static void validateHeaders(ObjectNode results, ObjectNode maps, String resultSchema, String taskRef) {
    if (!resultSchema.equals(results.path("schemaVersion").asText())
        || !OntologyCatalogPublisher.PAIR_RESULTS_TYPE.equals(results.path("artifactType").asText())
        || !"HEADER".equals(results.path("recordKind").asText())
        || !OntologyUsePublicationContract.matchesSchema("ontology-use-source-map-v2", maps.path("schemaVersion").asText())
        || !OntologyCatalogPublisher.SOURCE_MAP_TYPE.equals(maps.path("artifactType").asText())
        || !"HEADER".equals(maps.path("recordKind").asText())) throw invalid();
    JsonNode left = results.path("context"), right = maps.path("context");
    if (!left.isObject() || !right.isObject()) throw invalid();
    for (String field : List.of("sourceKey", "manifestSha256", "scopeReceiptSha256", "operation", "readingKind", "prerequisiteRuns", "outcomeCount"))
      if (left.get(field) == null || !left.get(field).equals(right.get(field))) throw invalid();
    if (!"CATALOG".equals(left.path("operation").asText()) || !left.path("selectedTaskRefs").isArray()) throw invalid();
    int matches = 0;
    List<String> refs = new java.util.ArrayList<>();
    Set<String> unique = new java.util.HashSet<>();
    for (JsonNode ref : left.path("selectedTaskRefs")) {
      if (!ref.isTextual() || ref.textValue().isBlank() || !unique.add(ref.textValue())) throw invalid();
      refs.add(ref.textValue());
      if (taskRef.equals(ref.textValue())) matches++;
    }
    if (matches != 1) throw invalid();
    // The v4 computation producer predates this source-map field; the v9/R3
    // producer includes it and binds the map to the result's selected task list.
    if (right.has("stageTaskRefsSha256")) {
      if (!OntologyCheckpointPublisher.selectionHash(refs).equals(right.path("stageTaskRefsSha256").asText())) throw invalid();
    } else if (!OntologyUsePublicationContract.matchesSchema("ontology-use-round-result-v2", resultSchema)
        || !"COMPUTATION".equals(left.path("readingKind").asText())) throw invalid();
  }

  private static void validatePolicy(CanonicalModuleArtifactStore store,
      org.sourceanalysis.app.artifact.ArtifactDescriptor descriptor, String version) {
    boolean result = RESULTS.equals(descriptor.fileName());
    String expectedType = result ? OntologyCatalogPublisher.PAIR_RESULTS_TYPE : OntologyCatalogPublisher.SOURCE_MAP_TYPE;
    String schema = descriptor.schemaVersion();
    if (!expectedType.equals(descriptor.artifactType()) || descriptor.mediaType() != CanonicalMediaType.APPLICATION_X_NDJSON
        || !(result ? OntologyUsePublicationContract.matchesSchema("ontology-use-round-result-v2", schema) || ("v9".equals(version) && OntologyUsePublicationContract.matchesSchema("ontology-use-round-result-v3", schema))
            : OntologyUsePublicationContract.matchesSchema("ontology-use-source-map-v2", schema))) throw invalid();
    var policy = store.resolveArtifactPolicy(new ArtifactPolicyKey(expectedType, schema));
    if (policy.mediaType() != CanonicalMediaType.APPLICATION_X_NDJSON || policy.envelopeKind() != CanonicalEnvelopeKind.CANONICAL_JSONL
        || !descriptor.artifactId().value().startsWith(policy.artifactIdPrefix() + ":")) throw invalid();
  }

  private static ArtifactView view(AnalysisRunId runId, ObjectNode result, int maxBytes) {
    byte[] bytes = JSON.encodeCanonical(result).copyToByteArray();
    if (bytes.length > maxBytes) throw new IllegalArgumentException("ONTOLOGY_CORRECTION_DRAFT_OUTPUT_LIMIT");
    String hash = OntologyPublicationSupport.sha256Hex(bytes);
    return new ArtifactView(runId, BusinessOutputArtifactKey.ONTOLOGY_CORRECTION_DRAFT,
        new ArtifactReference(ArtifactId.parse("ontology-correction-draft:" + hash), Sha256Digest.parse(hash)),
        "ontology-correction-draft-v1", "application/json", new String(bytes, java.nio.charset.StandardCharsets.UTF_8));
  }
  private static ObjectNode object(JsonNode node) { if (!(node instanceof ObjectNode object)) throw invalid(); return object; }
  private static Set<String> fields(JsonNode node) { Set<String> result = new java.util.HashSet<>(); node.fieldNames().forEachRemaining(result::add); return result; }
  private static String hash(JsonNode node) { return OntologyPublicationSupport.sha256Hex(JSON.encodeCanonical(node).copyToByteArray()); }
  private static IllegalArgumentException invalid() { return new IllegalArgumentException("ONTOLOGY_CORRECTION_DRAFT_INPUT_INVALID"); }
}
