package org.sourceanalysis.app.analysis.knowledge;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** Direct byte-lean field-conservation contract for an explicitly untrusted v10 wrapper. */
class OntologySemanticHandoffProjectionTest {

  private static final ObjectMapper JSON = new ObjectMapper();
  private static final int TRANSPORT_CHARS = 64 * 1024;

  @Test
  void projectsOnlyTheCurrentUntrustedSemanticStateAndPreservesEveryCandidateField() throws Exception {
    ObjectNode firstInput = currentWrapper('A');
    ObjectNode secondInput = currentWrapper('B');
    ObjectNode firstBefore = firstInput.deepCopy();

    ObjectNode first = projectCurrentSemanticState(firstInput);
    ObjectNode second = projectCurrentSemanticState(secondInput);

    assertThat(firstInput).isEqualTo(firstBefore);
    assertThat(firstInput.path("effectiveCatalog").has("records")).isFalse();
    assertThat(first).isExactlyInstanceOf(ObjectNode.class);
    assertThat(first.toString())
        .doesNotContain("VerifiedBusinessView")
        .doesNotContain("VerifiedBusinessViewLineage");
    assertThat(fieldNames(first))
        .containsExactlyInAnyOrder(
            "schemaVersion",
            "sourceRecords",
            "candidateRecords",
            "unadoptedRecords",
            "taskDispositions",
            "effectiveOverlay",
            "protectedRecords",
            "protectedDependencies",
            "archivedFieldRefs",
            "projectionIssues");
    assertThat(first.path("schemaVersion").asText()).isNotBlank();
    assertThat(first.path("projectionIssues")).isEmpty();

    JsonNode sourceRecords = first.path("sourceRecords");
    assertThat(sourceRecords).hasSize(2);
    assertThat(sourceRecordsForInput(firstInput, sourceRecords))
        .containsExactlyInAnyOrder(
            semanticRecord(recordForTask(firstInput, "task-query")),
            semanticRecord(recordForTask(firstInput, "task-computation")));
    assertThat(sourceRecords.path(0).path("record").path("payload").path("rawArtifacts"))
        .isEqualTo(JSON.readTree("[\"semantic raw artifact\",null]"));
    assertThat(sourceRecords.path(0).path("record").path("payload").path("sourceMaps"))
        .isEqualTo(JSON.readTree("{\"meaning\":\"business source map\",\"unknown\":null}"));

    assertCandidateReferences(firstInput.path("effectiveCatalog").path("projectionData").path("candidateRecords"),
        first.path("candidateRecords"), sourceRecords);
    assertCandidateReferences(firstInput.path("effectiveCatalog").path("projectionData").path("unadoptedRecords"),
        first.path("unadoptedRecords"), sourceRecords);
    assertThat(first.path("candidateRecords")).hasSize(2);
    assertThat(first.path("unadoptedRecords")).hasSize(2);
    assertThat(first.path("candidateRecords").get(0).path("candidateState").asText())
        .isEqualTo("CANDIDATE_UNREVIEWED");
    assertThat(first.path("candidateRecords").get(0).path("adoptionState").asText())
        .isEqualTo("NOT_ADOPTED");
    assertThat(first.path("unadoptedRecords").get(0).path("sourceReviewState").asText())
        .isEqualTo("NOT_SOURCE_REVIEWED");
    assertThat(first.path("unadoptedRecords").get(1).path("formalState").asText())
        .isEqualTo("NOT_FORMALLY_ADMITTED");

    assertThat(first.path("taskDispositions")).hasSize(2);
    assertThat(first.path("taskDispositions").get(0).path("taskRef").asText())
        .isEqualTo("task-query");
    assertThat(first.path("taskDispositions").get(0).path("executionRole").asText())
        .isEqualTo("READING");
    assertThat(first.path("taskDispositions").get(0).path("candidateAddress").path("slot").asText())
        .isEqualTo("slot-query");
    assertThat(first.path("taskDispositions").get(0).path("candidates").get(0).path("sourceMapRefs"))
        .isEqualTo(JSON.readTree("[\"source-map-task-query\"]"));
    assertThat(first.path("taskDispositions").toString())
        .doesNotContain("transport-block-")
        .doesNotContain("source-map-transport-");

    // The saved effective overlay and the derived current after-image remain separate layers.
    ObjectNode oldWrongRelation =
        (ObjectNode) firstInput.path("effectiveCatalog").path("relations").get(0);
    ObjectNode correctedRelation =
        (ObjectNode) firstInput.path("derivedView").path("effectiveCatalog").path("records").get(0);
    ObjectNode targetEvidence =
        (ObjectNode) firstInput.path("derivedView").path("memberEvidence").get(0);
    assertThat(containsSubtree(first.path("effectiveOverlay"), oldWrongRelation)).isTrue();
    assertThat(containsSubtree(first.path("effectiveOverlay"), correctedRelation)).isFalse();
    assertThat(containsSubtree(first.path("protectedRecords"), correctedRelation)).isTrue();
    assertThat(containsSubtree(first.path("protectedRecords"), targetEvidence)).isTrue();
    assertThat(containsSubtree(first.path("protectedRecords"),
        firstInput.path("effectiveCatalog").path("projectionData").path("candidateRecords").get(1).path("record")))
        .isFalse();
    assertThat(containsSubtree(first.path("protectedDependencies"),
        objectRecord("endpoint-from", "direct endpoint from"))).isTrue();
    assertThat(containsSubtree(first.path("protectedDependencies"),
        objectRecord("endpoint-to", "direct endpoint to"))).isTrue();
    assertThat(containsSubtree(first.path("protectedDependencies"),
        objectRecord("content-parent", "explicit document parent"))).isTrue();
    assertThat(first.path("projectionIssues").toString()).doesNotContain("content-parent");

    ObjectNode effectiveOverlay = first.path("effectiveOverlay") instanceof ObjectNode object
        ? object
        : JSON.createObjectNode();
    assertThat(effectiveOverlay.path("projectionData").has("candidateRecords")).isFalse();
    assertThat(effectiveOverlay.path("projectionData").has("unadoptedRecords")).isFalse();
    assertThat(effectiveOverlay.path("projectionData").has("taskDispositions")).isFalse();
    assertThat(effectiveOverlay.path("projectionData").path("unknownProjectionValue").has("preserveNull"))
        .isTrue();
    assertThat(effectiveOverlay.path("projectionData").path("unknownProjectionValue").path("preserveNull").isNull())
        .isTrue();
    assertThat(containsSubtree(effectiveOverlay,
        firstInput.path("effectiveCatalog").path("projectionData").path("supplementEvidenceIndex").get(0)))
        .isTrue();

    assertArchivedPointer(first, "/effectiveCatalog/rawArtifacts");
    assertArchivedPointer(first, "/effectiveCatalog/projectionData/taskDispositions/0/rawArtifacts");
    assertArchivedPointer(first, "/effectiveCatalog/projectionData/taskDispositions/0/candidates/0/sourceMaps");
    assertArchivedPointer(first, "/effectiveCatalog/projectionData/candidateRecords/0/record/rawParts");
    assertThat(first.toString())
        .doesNotContain("transport-block-A")
        .doesNotContain("source-map-transport-A");
    assertThat(second.toString())
        .doesNotContain("transport-block-B")
        .doesNotContain("source-map-transport-B");
    assertThat(first.toString().length()).isLessThan(50_000);
    assertThat(second.toString().length()).isLessThan(50_000);
    assertThat(withoutArchives(first)).isEqualTo(withoutArchives(second));
  }

  @Test
  void reportsOneMissingProtectedEndpointWithoutDiscardingTheCorrectedRecordOrValidSiblings()
      throws Exception {
    ObjectNode wrapper = currentWrapper('M');
    ObjectNode target =
        (ObjectNode) wrapper.path("derivedView").path("effectiveCatalog").path("records").get(0);
    target.put("from", "missing-endpoint");

    ObjectNode projection = projectCurrentSemanticState(wrapper);

    assertThat(projection.path("projectionIssues")).isNotEmpty();
    assertThat(projection.path("projectionIssues").toString()).contains("missing-endpoint");
    assertThat(containsSubtree(projection.path("protectedRecords"), target)).isTrue();
    assertThat(containsSubtree(projection.path("protectedDependencies"),
        objectRecord("endpoint-to", "direct endpoint to"))).isTrue();
    assertThat(containsSubtree(projection.path("protectedRecords"),
        wrapper.path("derivedView").path("effectiveCatalog").path("records").get(1))).isTrue();
    assertThat(projection.path("protectedDependencies").toString()).doesNotContain("missing-endpoint");
  }

  @Test
  void rejectsMalformedCurrentRootAndConflictingBodiesForOneSourceIdentity() throws Exception {
    ObjectNode malformedRoot = currentWrapper('R');
    malformedRoot.remove("derivedView");
    assertThatThrownBy(() -> projectCurrentSemanticState(malformedRoot))
        .isInstanceOf(IllegalArgumentException.class);

    ObjectNode conflicting = currentWrapper('C');
    ObjectNode secondCopy = (ObjectNode) conflicting.path("effectiveCatalog")
        .path("projectionData").path("unadoptedRecords").get(0);
    ((ObjectNode) secondCopy.path("record").path("payload")).put("unknownValue", "conflicting body");
    assertThatThrownBy(() -> projectCurrentSemanticState(conflicting))
        .isInstanceOf(IllegalArgumentException.class);
  }

  private static ObjectNode projectCurrentSemanticState(ObjectNode savedWrapper) throws Exception {
    Method method =
        OntologyBusinessViewImport.class.getMethod("projectCurrentSemanticState", ObjectNode.class);
    assertThat(Modifier.isPublic(method.getModifiers())).isTrue();
    assertThat(Modifier.isStatic(method.getModifiers())).isTrue();
    assertThat(method.getReturnType()).isEqualTo(ObjectNode.class);
    try {
      Object result = method.invoke(null, savedWrapper);
      assertThat(result).isExactlyInstanceOf(ObjectNode.class);
      return (ObjectNode) result;
    } catch (InvocationTargetException failure) {
      if (failure.getCause() instanceof RuntimeException runtime) throw runtime;
      if (failure.getCause() instanceof Error error) throw error;
      throw failure;
    }
  }

  private static ObjectNode currentWrapper(char transportMarker) {
    String bigTransport = "transport-block-" + transportMarker + "x".repeat(TRANSPORT_CHARS);
    String bigSourceMap = "source-map-transport-" + transportMarker + "y".repeat(TRANSPORT_CHARS);
    ObjectNode wrapper = JSON.createObjectNode();
    wrapper.put("schemaVersion", "ontology-protected-by-target-catalog-v1");
    ObjectNode catalog = wrapper.putObject("effectiveCatalog");
    catalog.put("schemaVersion", "ontology-refinement-catalog-v2");
    catalog.putObject("sourceBasis").put("snapshotId", "snapshot:synthetic-two-task");
    catalog.putObject("scope").putArray("taskRefs").add("task-query").add("task-computation");
    catalog.putObject("metadata").put("candidateState", "CANDIDATE_UNREVIEWED");
    ObjectNode wrong = catalog.putArray("relations").addObject();
    wrong.put("kind", "relations").put("key", "target-relation");
    wrong.put("from", "old-wrong-from").put("to", "old-wrong-to");
    wrong.put("meaning", "old wrong relation from effective overlay");
    catalog.putArray("objects")
        .add(objectRecord("endpoint-from", "direct endpoint from"))
        .add(objectRecord("endpoint-to", "direct endpoint to"));
    for (String field : List.of(
        "detailLines", "actions", "rules", "measures", "metrics", "dimensions", "effects", "processes")) {
      catalog.putArray(field);
    }
    catalog.putArray("issues").addObject().put("code", "SYNTHETIC_EXISTING_ISSUE");
    catalog.putArray("isolated");
    catalog.putArray("quarantined");
    ArrayNode rootRaw = catalog.putArray("rawArtifacts");
    rootRaw.addObject().put("taskRef", "task-query").put("rawBytes", bigTransport);
    ObjectNode projectionData = catalog.putObject("projectionData");
    ArrayNode candidates = projectionData.putArray("candidateRecords");
    ArrayNode unadopted = projectionData.putArray("unadoptedRecords");
    ArrayNode dispositions = projectionData.putArray("taskDispositions");
    projectionData.putArray("supplementEvidenceIndex").addObject().put("evidenceRef", "synthetic");
    projectionData.putObject("unknownProjectionValue").putNull("preserveNull");

    ObjectNode queryRecord = sourceRecord(
        "task-query", "CANONICAL", "REFERENCE", "query-candidate", bigTransport);
    ObjectNode computationRecord = sourceRecord(
        "task-computation", "PRIVATE_EXPERIMENT_V2", "COMPUTATION", "computation-candidate", bigTransport);
    ObjectNode queryCandidate = candidate(queryRecord, "slot-query");
    ObjectNode computationCandidate = candidate(computationRecord, "slot-computation");
    candidates.add(queryCandidate.deepCopy()).add(computationCandidate.deepCopy());
    ObjectNode queryUnadopted = queryCandidate.deepCopy().put("candidateRole", "unadopted-query");
    ObjectNode computationUnadopted = computationCandidate.deepCopy().put("candidateRole", "unadopted-computation");
    unadopted.add(queryUnadopted).add(computationUnadopted);

    dispositions.add(taskDisposition(
        "task-query", "READING", "slot-query", bigTransport, bigSourceMap, queryRecord));
    dispositions.add(taskDisposition(
        "task-computation", "COMPUTING", "slot-computation", bigTransport, bigSourceMap, computationRecord));

    ObjectNode derived = wrapper.putObject("derivedView");
    derived.put("schemaVersion", "ontology-derived-view-v1");
    ArrayNode evidence = derived.putArray("memberEvidence");
    evidence.add(memberEvidence("target-relation", "corrected relation evidence"));
    evidence.add(memberEvidence("sibling-relation", "sibling relation evidence"));
    derived.putArray("aliases");
    derived.putArray("issues");
    derived.putArray("dispositions");
    ObjectNode afterCatalog = derived.putObject("effectiveCatalog");
    afterCatalog.put("schemaVersion", "ontology-effective-current-v1");
    afterCatalog.putArray("objects").add(objectRecord("content-parent", "explicit document parent"));
    afterCatalog.putArray("records")
        .add(correctedRelation("target-relation", "endpoint-from", "endpoint-to"))
        .add(correctedRelation("sibling-relation", "endpoint-from", "endpoint-to"));

    ObjectNode protectedCorrection = wrapper.putObject("protectedByTargetCorrection");
    protectedCorrection.put("schemaVersion", "ontology-protected-by-target-receipt-v1");
    protectedCorrection.putObject("policy")
        .put("schemaVersion", "ontology-record-correction-policy-v4")
        .putArray("targets").addObject()
        .put("category", "links").put("recordKey", "target-relation");
    return wrapper;
  }

  private static ObjectNode sourceRecord(
      String taskRef, String sourceKind, String kind, String key, String rawParts) {
    ObjectNode record = JSON.createObjectNode();
    record.put("taskRef", taskRef).put("kind", kind).put("sourceKind", sourceKind);
    record.put("responseFingerprint", "response-" + taskRef);
    record.put("inputFingerprint", "input-" + taskRef);
    record.putArray("recordKeys")
        .addObject().put("kind", "relations").put("key", key);
    ((ArrayNode) record.path("recordKeys"))
        .addObject().put("kind", "relations").put("key", key);
    record.putArray("rawParts").add(rawParts);
    ObjectNode privateMetadata = record.putObject("privateMetadata");
    privateMetadata.putObject("referenceResolution")
        .put("state", "RESOLVED")
        .put("semanticRef", "endpoint-from")
        .putNull("unknownResolutionDetail");
    ObjectNode payload = record.putObject("payload");
    payload.put("schemaVersion", "structured-response-synthetic-v1");
    payload.putNull("unknownNull");
    payload.putObject("query")
        .put("entity", "invoice")
        .put("filter", "state = open");
    payload.putObject("call")
        .put("method", "calculateTotal")
        .putArray("arguments").add("invoice").add("invoice");
    payload.putArray("branches")
        .addObject().put("predicate", "paid").put("result", "settled");
    ((ArrayNode) payload.path("branches"))
        .addObject().put("predicate", "unpaid").put("result", "pending");
    payload.putArray("operations")
        .add("query").add("call").add("branch").add("call").addNull();
    payload.putArray("rawArtifacts").add("semantic raw artifact").addNull();
    payload.putObject("sourceMaps").put("meaning", "business source map").putNull("unknown");
    payload.putObject("unknownBusinessExtension").put("keep", true).putNull("future");
    return record;
  }

  private static ObjectNode candidate(ObjectNode record, String slot) {
    ObjectNode candidate = JSON.createObjectNode();
    ObjectNode identity = candidate.putObject("identity");
    for (String field : List.of("taskRef", "kind", "sourceKind", "responseFingerprint", "inputFingerprint")) {
      identity.set(field, record.path(field).deepCopy());
    }
    candidate.set("recordKeys", record.path("recordKeys").deepCopy());
    candidate.set("record", record.deepCopy());
    candidate.put("candidateState", "CANDIDATE_UNREVIEWED");
    candidate.put("adoptionState", "NOT_ADOPTED");
    candidate.put("sourceReviewState", "NOT_SOURCE_REVIEWED");
    candidate.put("formalState", "NOT_FORMALLY_ADMITTED");
    candidate.put("candidateAddress", slot);
    candidate.put("businessReviewKnowledge", "must-not-be-promoted");
    return candidate;
  }

  private static ObjectNode taskDisposition(
      String taskRef,
      String role,
      String slot,
      String rawArtifact,
      String sourceMap,
      ObjectNode record) {
    ObjectNode disposition = JSON.createObjectNode();
    disposition.put("taskRef", taskRef);
    disposition.put("answerState", "PRESENT");
    disposition.put("publishedStatus", "SUCCEEDED");
    disposition.put("executionRole", role);
    disposition.putObject("candidateAddress")
        .put("slot", slot)
        .put("recordKey", record.path("recordKeys").get(0).path("key").asText());
    disposition.putArray("rawArtifacts").addObject().put("taskRef", taskRef).put("rawBytes", rawArtifact);
    ObjectNode candidate = disposition.putArray("candidates").addObject();
    for (String field : List.of("taskRef", "kind", "sourceKind", "responseFingerprint", "inputFingerprint")) {
      candidate.set(field, record.path(field).deepCopy());
    }
    candidate.set("recordKeys", record.path("recordKeys").deepCopy());
    candidate.putArray("rawParts").add("rawpart-ref-" + taskRef);
    candidate.set("privateMetadata", record.path("privateMetadata").deepCopy());
    candidate.putObject("outcomeMetadata").put("role", role).putNull("unknown");
    candidate.putArray("sourceMapRefs").add("source-map-" + taskRef);
    candidate.putArray("sourceMaps").addObject().put("ref", "source-map-" + taskRef).put("rawSourceMap", sourceMap);
    return disposition;
  }

  private static ObjectNode correctedRelation(String key, String from, String to) {
    ObjectNode relation = JSON.createObjectNode();
    relation.put("kind", "relations").put("key", key);
    relation.put("from", from).put("to", to);
    relation.put("meaning", "corrected structured relation " + key);
    relation.put("documentRef", "content-parent");
    relation.putArray("connections")
        .addObject().put("holderRef", "endpoint-from").put("targetRef", "endpoint-to");
    relation.putArray("operands").add("endpoint-from").add("endpoint-to").add("endpoint-from").addNull();
    relation.putObject("unknownSemanticFields").put("rawArtifacts", "relation business semantics").putNull("future");
    return relation;
  }

  private static ObjectNode memberEvidence(String id, String detail) {
    ObjectNode evidence = JSON.createObjectNode();
    evidence.put("kind", "relations").put("id", id);
    evidence.put("authority", "PROTECTED_CHANGE_EVIDENCE");
    evidence.put("detail", detail).putNull("unknownEvidenceMetadata");
    evidence.putArray("evidenceRefs").add("evidence-a").add("evidence-a");
    return evidence;
  }

  private static ObjectNode objectRecord(String key, String meaning) {
    ObjectNode record = JSON.createObjectNode();
    record.put("kind", "content-parent".equals(key) ? "DOCUMENT" : "objects")
        .put("key", key).put("meaning", meaning);
    if ("content-parent".equals(key)) record.put("contentType", "DOCUMENT");
    return record;
  }

  private static ObjectNode semanticRecord(JsonNode record) {
    ObjectNode semantic = ((ObjectNode) record).deepCopy();
    semantic.remove("rawParts");
    return semantic;
  }

  private static List<JsonNode> sourceRecordsForInput(ObjectNode input, JsonNode sources) {
    List<JsonNode> expected = new ArrayList<>();
    for (JsonNode candidate : input.path("effectiveCatalog").path("projectionData").path("candidateRecords")) {
      expected.add(semanticRecord(candidate.path("record")));
    }
    List<JsonNode> actual = new ArrayList<>();
    for (JsonNode source : sources) actual.add(source.path("record"));
    return List.copyOf(actual);
  }

  private static JsonNode recordForTask(ObjectNode input, String taskRef) {
    for (JsonNode candidate : input.path("effectiveCatalog").path("projectionData").path("candidateRecords")) {
      if (taskRef.equals(candidate.path("identity").path("taskRef").asText())) {
        return candidate.path("record");
      }
    }
    throw new AssertionError("synthetic candidate missing for " + taskRef);
  }

  private static void assertCandidateReferences(JsonNode before, JsonNode after, JsonNode sourceRecords) {
    assertThat(after).hasSize(before.size());
    for (int index = 0; index < before.size(); index++) {
      JsonNode prior = before.get(index);
      JsonNode projected = after.get(index);
      String taskRef = prior.path("identity").path("taskRef").asText();
      JsonNode source = null;
      for (JsonNode candidate : sourceRecords) {
        if (taskRef.equals(candidate.path("record").path("taskRef").asText())) {
          assertThat(source).as("one source row per task identity").isNull();
          source = candidate;
        }
      }
      assertThat(source).isNotNull();
      assertThat(projected.path("recordRef").asText()).isEqualTo(source.path("recordRef").asText());
      ObjectNode expected = ((ObjectNode) prior).deepCopy();
      expected.remove("record");
      expected.put("recordRef", source.path("recordRef").asText());
      assertThat(projected).isEqualTo(expected);
    }
  }

  private static void assertArchivedPointer(ObjectNode projection, String pointer) {
    assertThat(projection.path("archivedFieldRefs")).isNotEmpty();
    boolean found = false;
    for (JsonNode archive : projection.path("archivedFieldRefs")) {
      Set<String> values = new HashSet<>();
      collectText(archive, values);
      if (values.contains("CURRENT_PUBLICATION") && values.contains(pointer)) {
        assertThat(archive.size()).isEqualTo(3);
        values.remove("CURRENT_PUBLICATION");
        values.remove(pointer);
        assertThat(values).hasSize(1);
        assertThat(values.iterator().next()).isNotBlank();
        found = true;
      }
    }
    assertThat(found).as("archive exact pointer %s", pointer).isTrue();
  }

  private static void collectText(JsonNode value, Set<String> texts) {
    if (value.isTextual()) {
      texts.add(value.asText());
    } else if (value.isContainerNode()) {
      value.elements().forEachRemaining(child -> collectText(child, texts));
    }
  }

  private static ObjectNode withoutArchives(ObjectNode projection) {
    ObjectNode copy = projection.deepCopy();
    copy.remove("archivedFieldRefs");
    return copy;
  }

  private static boolean containsSubtree(JsonNode root, JsonNode expected) {
    if (root == null || expected == null || expected.isMissingNode()) return false;
    if (root.equals(expected)) return true;
    if (root.isContainerNode()) {
      var children = root.elements();
      while (children.hasNext()) {
        if (containsSubtree(children.next(), expected)) return true;
      }
    }
    return false;
  }

  private static Set<String> fieldNames(ObjectNode object) {
    Set<String> fields = new HashSet<>();
    object.fieldNames().forEachRemaining(fields::add);
    return fields;
  }
}
