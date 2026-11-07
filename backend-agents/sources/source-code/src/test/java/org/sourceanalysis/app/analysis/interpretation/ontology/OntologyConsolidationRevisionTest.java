package org.sourceanalysis.app.analysis.interpretation.ontology;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.sourceanalysis.app.analysis.knowledge.OntologyCatalogConsolidator;

class OntologyConsolidationRevisionTest {
  @Test
  void objectReferencesResolveOnlyObjectTypesWhenLocalIdsCollideWithActions() {
    ObjectNode a = response("single-a");
    objectType(a, "E1", "fact-single-a");
    action(a, "E1");
    ObjectNode b = response("single-b");
    objectType(b, "E1", "fact-single-b");
    action(b, "E1");
    ObjectNode pair =
        correspondence("pair-ab", "single-a", "single-b", "E1", "E1", "SAME_BUSINESS_TYPE");

    ObjectNode catalog =
        consolidate(
            List.of(outcome("single-a", a), outcome("single-b", b)),
            List.of(outcome("pair-ab", pair)));
    assertThat(catalogIds(catalog, "single-a", "objectTypes"))
        .isEqualTo(catalogIds(catalog, "single-b", "objectTypes"));
    assertThat(catalogIds(catalog, "single-a", "actions"))
        .isNotEqualTo(catalogIds(catalog, "single-b", "actions"));
  }

  @Test
  void conditionalSameIsRetainedButDoesNotCreateAnUnconditionalEquivalence() {
    ObjectNode a = response("single-a");
    objectType(a, "E1", "fact-single-a");
    ObjectNode b = response("single-b");
    objectType(b, "E1", "fact-single-b");
    ObjectNode pair =
        correspondence(
            "pair-conditional", "single-a", "single-b", "E1", "E1", "SAME_BUSINESS_TYPE");
    ((ObjectNode) pair.path("correspondences").get(0))
        .withArray("conditionRefs")
        .add("condition-1");

    ObjectNode catalog =
        consolidate(
            List.of(outcome("single-a", a), outcome("single-b", b)),
            List.of(outcome("pair-conditional", pair)));
    assertThat(catalogIds(catalog, "single-a", "objectTypes"))
        .isNotEqualTo(catalogIds(catalog, "single-b", "objectTypes"));
    JsonNode saved = catalog.path("correspondences").get(0);
    assertThat(saved.path("conditionRefs"))
        .extracting(JsonNode::asText)
        .containsExactly("condition-1");
  }

  @Test
  void contradictoryPairsQuarantineTheEquivalenceInsteadOfLastWinsUnion() {
    ObjectNode a = response("single-a");
    objectType(a, "E1", "fact-single-a");
    ObjectNode b = response("single-b");
    objectType(b, "E1", "fact-single-b");
    ObjectNode same =
        correspondence("pair-same", "single-a", "single-b", "E1", "E1", "SAME_BUSINESS_TYPE");
    ObjectNode different =
        correspondence(
            "pair-different", "single-a", "single-b", "E1", "E1", "DIFFERENT_BUSINESS_TYPE");

    ObjectNode catalog =
        consolidate(
            List.of(outcome("single-a", a), outcome("single-b", b)),
            List.of(outcome("pair-same", same), outcome("pair-different", different)));
    assertThat(catalogIds(catalog, "single-a", "objectTypes"))
        .isNotEqualTo(catalogIds(catalog, "single-b", "objectTypes"));
    assertThat(catalog.path("conflicts"))
        .anySatisfy(
            conflict -> {
              assertThat(conflict.path("effectiveState").asText()).isEqualTo("QUARANTINED");
              assertThat(conflict.path("leftRef").asText()).isNotBlank();
              assertThat(conflict.path("rightRef").asText()).isNotBlank();
            });
  }

  @Test
  void retractedCorrespondenceEndpointDoesNotKeepAnActiveMergedCanonicalIdentity() {
    ObjectNode a = response("single-a");
    objectType(a, "E1", "fact-single-a");
    ObjectNode b = response("single-b");
    objectType(b, "E1", "fact-single-b");
    ObjectNode pair =
        correspondence("pair-endpoint", "single-a", "single-b", "E1", "E1", "SAME_BUSINESS_TYPE");
    ObjectNode revision = response("revision");
    amendment(revision, "single-b", "objectTypes", "E1", "RETRACT", null);

    ObjectNode catalog =
        consolidate(
            List.of(outcome("single-a", a), outcome("single-b", b)),
            List.of(outcome("pair-endpoint", pair), outcome("revision", revision)));

    assertThat(catalogIds(catalog, "single-a", "objectTypes"))
        .isNotEqualTo(catalogIds(catalog, "single-b", "objectTypes"));
    assertThat(state(catalog, "single-a", "objectTypes", "E1")).isEqualTo("ACTIVE");
    assertThat(state(catalog, "single-b", "objectTypes", "E1")).isEqualTo("RETRACTED");
    assertThat(lineage(catalog, "single-b", "objectTypes", "E1")).contains("RETRACT");
    assertThat(canonicalTask(catalog, "single-a", "objectTypes", "E1")).isEqualTo("single-a");
    assertThat(canonicalTask(catalog, "single-b", "objectTypes", "E1")).isEqualTo("single-b");
  }

  @Test
  void retractingSchemaValidMeasureDependenciesQuarantinesEachActiveMeasure() {
    ObjectNode original = response("original");
    objectType(original, "E1", "fact-original");
    sourceBinding(original, "SB-self");
    sourceBinding(original, "SB-direct");
    relation(original, "R1", "E1", "E1");
    condition(original, "C-filter");
    measure(original, "M-self", List.of("SB-self"), List.of(), List.of(), List.of());
    measure(original, "M-direct", List.of(), List.of("SB-direct"), List.of(), List.of());
    measure(original, "M-join", List.of(), List.of(), List.of("R1"), List.of());
    measure(original, "M-filter", List.of(), List.of(), List.of(), List.of("C-filter"));

    ObjectNode revision = response("revision");
    amendment(revision, "original", "sourceBindings", "SB-self", "RETRACT", null);
    amendment(revision, "original", "sourceBindings", "SB-direct", "RETRACT", null);
    amendment(revision, "original", "relations", "R1", "RETRACT", null);
    amendment(revision, "original", "conditions", "C-filter", "RETRACT", null);

    ObjectNode catalog =
        consolidate(List.of(outcome("original", original)), List.of(outcome("revision", revision)));
    for (String id : List.of("M-self", "M-direct", "M-join", "M-filter")) {
      assertThat(state(catalog, "original", "measures", id)).isEqualTo("QUARANTINED");
    }
  }

  @Test
  void retractingPropertyReadAndWriteConditionsQuarantinesTheActiveProperties() {
    ObjectNode original = response("original");
    objectType(original, "E1", "fact-original");
    condition(original, "C-read");
    condition(original, "C-write");
    property(original, "P-read", List.of("C-read"), List.of());
    property(original, "P-write", List.of(), List.of("C-write"));

    ObjectNode revision = response("revision");
    amendment(revision, "original", "conditions", "C-read", "RETRACT", null);
    amendment(revision, "original", "conditions", "C-write", "RETRACT", null);

    ObjectNode catalog =
        consolidate(List.of(outcome("original", original)), List.of(outcome("revision", revision)));
    assertThat(state(catalog, "original", "properties", "P-read")).isEqualTo("QUARANTINED");
    assertThat(state(catalog, "original", "properties", "P-write")).isEqualTo("QUARANTINED");
  }

  @Test
  void retractingValueSummarySourceFactQuarantinesTheActiveSummary() {
    ObjectNode original = response("original");
    measure(original, "M1", List.of(), List.of(), List.of(), List.of());
    fact(original, "F1");
    valueSummary(original, "M1", List.of("F1"));

    ObjectNode revision = response("revision");
    amendment(revision, "original", "facts", "F1", "RETRACT", null);

    ObjectNode catalog =
        consolidate(List.of(outcome("original", original)), List.of(outcome("revision", revision)));
    JsonNode summary = auxiliary(catalog, "original", "valueSummaries", "M1");
    assertThat(summary).isNotNull();
    assertThat(summary.path("effectiveState").asText()).isEqualTo("QUARANTINED");
  }

  @Test
  void retractWithdrawsTheObjectAndQuarantinesRelationDependenciesWithoutExplicitActions() {
    ObjectNode original = response("original");
    objectType(original, "E1", "fact-original");
    objectType(original, "E2", "fact-original");
    relation(original, "R1", "E1", "E2");
    ObjectNode amendment = response("revision");
    amendment(amendment, "original", "objectTypes", "E1", "RETRACT", null);

    ObjectNode catalog =
        consolidate(
            List.of(outcome("original", original)), List.of(outcome("revision", amendment)));
    assertThat(state(catalog, "original", "objectTypes", "E1")).isEqualTo("RETRACTED");
    assertThat(state(catalog, "original", "relations", "R1")).isEqualTo("QUARANTINED");
    assertThat(lineage(catalog, "original", "objectTypes", "E1")).isNotBlank();
  }

  @Test
  void replacePreservesOriginalAndRevisionAndQuarantinesInvalidDependentsWithScopedAuxiliaryIds() {
    ObjectNode original = response("original");
    fact(original, "F1");
    typeAssessment(original, "A1", "F1");
    ObjectNode revision = response("revision");
    fact(revision, "F2");
    typeAssessment(revision, "A2", "F2");
    amendment(revision, "original", "facts", "F1", "REPLACE", "F2");

    ObjectNode catalog =
        consolidate(List.of(outcome("original", original)), List.of(outcome("revision", revision)));
    assertThat(auxiliary(catalog, "original", "facts", "F1")).isNotNull();
    assertThat(auxiliary(catalog, "revision", "facts", "F2")).isNotNull();
    assertThat(
            auxiliary(catalog, "original", "typeAssessments", "A1").path("effectiveState").asText())
        .isEqualTo("QUARANTINED");
    assertThat(auxiliary(catalog, "revision", "facts", "F2").path("effectiveState").asText())
        .isEqualTo("ACTIVE");
    for (JsonNode record : catalog.path("auxiliaryRecords")) {
      assertThat(record.has("catalogId")).isFalse();
      assertThat(record.path("recordRef").asText())
          .startsWith(
              record.path("taskRef").asText() + ":" + record.path("category").asText() + ":");
    }
  }

  @Test
  void allAuxiliaryArraysSurviveAsTaskCategoryScopedRecordsAndCatalogRecordsStayCanonical() {
    ObjectNode value = response("task");
    for (String category :
        List.of(
            "evidenceSelections",
            "facts",
            "conditions",
            "sourceBindings",
            "valueStages",
            "businessCandidates",
            "typeAssessments",
            "quantityComparisons",
            "locationReviews",
            "valueSummaries",
            "unknowns",
            "conflicts")) {
      ObjectNode record = value.withArray(category).addObject();
      String id = category + "-1";
      String field =
          switch (category) {
            case "evidenceSelections" -> "selectionRef";
            case "facts" -> "factRef";
            case "businessCandidates", "typeAssessments" -> "candidateRef";
            case "locationReviews" -> "locationRef";
            case "valueSummaries" -> "quantityRef";
            default -> "localId";
          };
      record.put(field, id);
    }
    ObjectNode catalog = consolidate(List.of(outcome("task", value)), List.of());
    assertThat(categories(catalog.path("auxiliaryRecords")))
        .containsExactlyInAnyOrderElementsOf(
            Set.of(
                "evidenceSelections",
                "facts",
                "conditions",
                "sourceBindings",
                "valueStages",
                "businessCandidates",
                "typeAssessments",
                "quantityComparisons",
                "locationReviews",
                "valueSummaries",
                "unknowns",
                "conflicts"));
    for (JsonNode record : catalog.path("records")) {
      assertThat(record.path("taskScopedRef").path("category").asText())
          .isIn(
              "objectTypes",
              "identityCandidates",
              "properties",
              "relations",
              "actions",
              "rules",
              "processes",
              "dimensions",
              "measures",
              "metrics");
    }
  }

  private static ObjectNode consolidate(
      List<OntologyJobOutcome> singles, List<OntologyJobOutcome> pairs) {
    return new OntologyCatalogConsolidator()
        .consolidate(new OntologyRoundResultSet(singles), new OntologyRoundResultSet(pairs));
  }

  private static OntologyJobOutcome outcome(String taskRef, ObjectNode response) {
    return OntologyT09T11Fixture.success(taskRef, response);
  }

  private static ObjectNode response(String taskRef) {
    return OntologyT03T04T05Fixture.fullEmptyResponse(taskRef, "SINGLE_ENTRY");
  }

  private static void objectType(ObjectNode response, String id, String factRef) {
    ObjectNode value = response.with("ontology").withArray("objectTypes").addObject();
    value
        .put("localId", id)
        .put("name", id)
        .put("meaning", "meaning")
        .put("nature", "BUSINESS_INTERPRETATION");
    value
        .put("businessThing", id)
        .put("responsibility", "responsibility")
        .put("instanceHandling", "identified");
    value.put("modelingKind", "ENTITY").putNull("baseObjectRef");
    value.putArray("useRefs");
    value.putArray("conditionRefs");
    value.putArray("factRefs").add(factRef);
    value.putArray("limitations");
    value.putArray("typeDiscriminators");
    value.putArray("candidateRefs");
  }

  private static void action(ObjectNode response, String id) {
    ObjectNode value = response.with("ontology").withArray("actions").addObject();
    value
        .put("localId", id)
        .put("name", id)
        .put("meaning", "meaning")
        .put("nature", "BUSINESS_INTERPRETATION");
    value.putArray("useRefs");
    value.putArray("conditionRefs");
    value.putArray("factRefs");
    value.putArray("limitations");
    value.putArray("participantObjectRefs");
    value.putArray("triggers");
    value.putArray("inputRefs");
    value.putArray("preconditionRefs");
    value.put("operation", "operation").putArray("outputRefs");
    value.putArray("changes");
    value.put("rejection", "rejection").putArray("sideEffects");
    value.put("path", "path").putArray("ruleRefs");
  }

  private static void relation(ObjectNode response, String id, String source, String target) {
    ObjectNode value = response.with("ontology").withArray("relations").addObject();
    value
        .put("localId", id)
        .put("name", id)
        .put("meaning", "meaning")
        .put("nature", "BUSINESS_INTERPRETATION");
    value.putArray("useRefs");
    value.putArray("conditionRefs");
    value.putArray("factRefs");
    value.putArray("limitations");
    value
        .put("sourceObjectRef", source)
        .put("targetObjectRef", target)
        .putNull("sourceCandidateRef")
        .putNull("targetCandidateRef");
    value
        .put("direction", "forward")
        .put("carrier", "carrier")
        .put("mechanism", "mechanism")
        .put("optional", false);
    value.putObject("cardinality").put("minimum", "0").put("maximum", "many").putArray("basisRefs");
  }

  private static ObjectNode correspondence(
      String taskRef,
      String leftTask,
      String rightTask,
      String left,
      String right,
      String decision) {
    ObjectNode response = response(taskRef);
    ObjectNode value = response.withArray("correspondences").addObject();
    value
        .put("localId", "C-" + taskRef)
        .put("leftTaskRef", leftTask)
        .put("rightTaskRef", rightTask);
    value
        .put("leftObjectRef", left)
        .put("rightObjectRef", right)
        .put("decision", decision)
        .put("reason", "explicit");
    value.putArray("conditionRefs");
    value.putArray("factRefs");
    value.putArray("limitations");
    ObjectNode prior = value.putObject("priorEntityRefs");
    prior.putArray("left").add(left);
    prior.putArray("right").add(right);
    return response;
  }

  private static void amendment(
      ObjectNode response,
      String task,
      String category,
      String localId,
      String operation,
      String replacement) {
    ObjectNode value = response.withArray("amendments").addObject();
    ObjectNode target = value.putObject("targetTaskScopedRef");
    target.put("taskRef", task).put("category", category).put("localId", localId);
    value.put("operation", operation).put("reason", "revision");
    if (replacement == null) value.putNull("replacementRecordRef");
    else {
      ObjectNode ref = value.putObject("replacementRecordRef");
      ref.put("taskRef", "revision").put("category", category).put("localId", replacement);
    }
    value.putArray("factRefs");
    value.putArray("dependentRefActions");
  }

  private static void sourceBinding(ObjectNode response, String id) {
    ObjectNode value = response.withArray("sourceBindings").addObject();
    value
        .put("localId", id)
        .put("materialRef", "material-1")
        .put("useRef", "use-1")
        .put("expression", "expression")
        .putNull("declarationRef")
        .put("scope", "LOCAL")
        .put("bindingKind", "LOCAL");
    value.putArray("factRefs");
  }

  private static void condition(ObjectNode response, String id) {
    ObjectNode value = response.withArray("conditions").addObject();
    value.put("localId", id);
    emptyExpression(value);
    value.put("combinator", "LEAF");
    value.putArray("childConditionRefs");
    value.putArray("factRefs");
    value.putArray("useRefs");
  }

  private static void emptyExpression(ObjectNode value) {
    ObjectNode expression = value.putObject("expression");
    expression.put("operator", "EQ");
    expression.putArray("operands");
    expression.putNull("resultBindingRef");
    expression.putArray("conditionRefs");
    expression.putNull("sourceExpression");
    expression.putNull("gap");
  }

  private static void measure(
      ObjectNode response,
      String id,
      List<String> selfBindingRefs,
      List<String> directInputBindings,
      List<String> joinRelationRefs,
      List<String> filterConditionRefs) {
    ObjectNode value = response.with("ontology").withArray("measures").addObject();
    value
        .put("localId", id)
        .put("name", id)
        .put("meaning", "meaning")
        .put("nature", "BUSINESS_INTERPRETATION")
        .put("role", "role")
        .put("granularity", "granularity")
        .put("aggregation", "SUM")
        .put("deduplication", "deduplication")
        .put("timeContext", "timeContext")
        .put("unit", "unit")
        .put("conversion", "conversion")
        .put("nullHandling", "nullHandling")
        .put("defaultHandling", "defaultHandling")
        .put("rounding", "rounding")
        .put("postProcessing", "postProcessing");
    value.putArray("useRefs");
    value.putArray("conditionRefs");
    value.putArray("factRefs");
    value.putArray("limitations");
    refs(value, "objectRefs", List.of("E1"));
    refs(value, "sourceBindingRefs", List.of());
    emptyExpression(value);
    refs(value, "selfBindingRefs", selfBindingRefs);
    refs(value, "directInputBindings", directInputBindings);
    value.putArray("stageRefs");
    refs(value, "filterConditionRefs", filterConditionRefs);
    refs(value, "joinRelationRefs", joinRelationRefs);
    value.putArray("observationExitRefs");
  }

  private static void property(
      ObjectNode response,
      String id,
      List<String> readConditionRefs,
      List<String> writeConditionRefs) {
    ObjectNode value = response.with("ontology").withArray("properties").addObject();
    value
        .put("localId", id)
        .put("name", id)
        .put("meaning", "meaning")
        .put("nature", "BUSINESS_INTERPRETATION")
        .put("ownerObjectRef", "E1")
        .put("fieldExpression", "field")
        .put("dataType", "text")
        .put("propertyRole", "attribute");
    value.putArray("useRefs");
    value.putArray("conditionRefs");
    value.putArray("factRefs");
    value.putArray("limitations");
    value.putArray("valueDomain");
    value.putNull("defaultValue");
    refs(value, "readConditionRefs", readConditionRefs);
    refs(value, "writeConditionRefs", writeConditionRefs);
  }

  private static void valueSummary(
      ObjectNode response, String quantityRef, List<String> sourceFactRefs) {
    ObjectNode value = response.withArray("valueSummaries").addObject();
    value
        .put("quantityRef", quantityRef)
        .put("staticStatus", "COMPLETE_WITHIN_PROVIDED_SCOPE")
        .put("summary", "summary");
    refs(value, "sourceFactRefs", sourceFactRefs);
    value.putArray("stageRefs");
    value.putArray("staticGaps");
    value.putArray("runtimeUnknowns");
  }

  private static void refs(ObjectNode value, String field, List<String> refs) {
    ArrayNode values = value.putArray(field);
    for (String ref : refs) values.add(ref);
  }

  private static void fact(ObjectNode response, String id) {
    ObjectNode value = response.withArray("facts").addObject();
    value
        .put("factRef", id)
        .put("evidenceSelectionRef", "selection-" + id)
        .put("observation", "observation")
        .putArray("limitations");
  }

  private static void typeAssessment(ObjectNode response, String id, String factRef) {
    ObjectNode value = response.withArray("typeAssessments").addObject();
    value
        .put("candidateRef", id)
        .put("reviewedBusinessName", id)
        .put("candidateDisposition", "RETAINED");
    value
        .put("modelingDecision", "ENTITY")
        .putNull("definitionRef")
        .putNull("mergeIntoCandidateRef")
        .put("reason", "reason");
    value.putArray("conditionRefs");
    value.putArray("behaviorDifferences");
    value.putArray("factRefs").add(factRef);
  }

  private static String catalogIds(ObjectNode catalog, String task, String category) {
    for (JsonNode record : catalog.path("records")) {
      JsonNode ref = record.path("taskScopedRef");
      if (task.equals(ref.path("taskRef").asText())
          && category.equals(ref.path("category").asText())) {
        return record.path("catalogId").asText();
      }
      for (JsonNode original : record.path("originals")) {
        JsonNode member = original.path("taskScopedRef");
        if (task.equals(member.path("taskRef").asText())
            && category.equals(member.path("category").asText()))
          return record.path("catalogId").asText();
      }
    }
    return "";
  }

  private static JsonNode savedCorrespondence(ObjectNode catalog, String id) {
    for (JsonNode value : catalog.path("correspondences")) {
      if (id.equals(value.path("localId").asText())) return value;
    }
    return null;
  }

  private static String canonicalTask(ObjectNode catalog, String task, String category, String id) {
    for (JsonNode record : catalog.path("records")) {
      JsonNode ref = record.path("taskScopedRef");
      if (task.equals(ref.path("taskRef").asText())
          && category.equals(ref.path("category").asText())
          && id.equals(ref.path("localId").asText())) {
        return ref.path("taskRef").asText();
      }
      for (JsonNode original : record.path("originals")) {
        JsonNode member = original.path("taskScopedRef");
        if (task.equals(member.path("taskRef").asText())
            && category.equals(member.path("category").asText())
            && id.equals(member.path("localId").asText())) {
          return ref.path("taskRef").asText();
        }
      }
    }
    return "";
  }

  private static String state(ObjectNode catalog, String task, String category, String id) {
    for (JsonNode record : catalog.path("records")) {
      JsonNode ref = record.path("taskScopedRef");
      if (task.equals(ref.path("taskRef").asText())
          && category.equals(ref.path("category").asText())
          && id.equals(ref.path("localId").asText())) {
        return record.path("effectiveState").asText();
      }
    }
    return "";
  }

  private static String lineage(ObjectNode catalog, String task, String category, String id) {
    for (JsonNode record : catalog.path("records")) {
      JsonNode ref = record.path("taskScopedRef");
      if (task.equals(ref.path("taskRef").asText())
          && category.equals(ref.path("category").asText())
          && id.equals(ref.path("localId").asText())) {
        return record.path("revisionLineage").isMissingNode()
            ? ""
            : record.path("revisionLineage").toString();
      }
    }
    return "";
  }

  private static JsonNode auxiliary(ObjectNode catalog, String task, String category, String id) {
    for (JsonNode record : catalog.path("auxiliaryRecords")) {
      if (task.equals(record.path("taskRef").asText())
          && category.equals(record.path("category").asText())
          && record.path("record").toString().contains(id)) return record;
    }
    return null;
  }

  private static Set<String> categories(JsonNode records) {
    Set<String> result = new HashSet<>();
    records.forEach(value -> result.add(value.path("category").asText()));
    return result;
  }
}
