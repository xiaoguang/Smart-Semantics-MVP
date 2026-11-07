package org.sourceanalysis.app.analysis.interpretation.ontology;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.Test;

class OntologyT06ValidationTest {
  private static String firstUse(OntologyValidationFixture.PreparedCase c) {
    return OntologyValidationFixture.first(c.packet().useRefs());
  }

  private static void idArray(ObjectNode value, String field, String... ids) {
    ArrayNode items = value.putArray(field);
    for (String id : ids) items.add(id);
  }

  private static void common(ObjectNode value, String id, String use) {
    value
        .put("localId", id)
        .put("name", id)
        .put("meaning", "bounded reference fixture")
        .put("nature", "BUSINESS_INTERPRETATION");
    idArray(value, "useRefs", use);
    idArray(value, "conditionRefs");
    idArray(value, "factRefs", "fact-body");
    idArray(value, "limitations");
  }

  private static ObjectNode attributeCandidateResponse(
      OntologyValidationFixture.PreparedCase c, String disposition) {
    ObjectNode response = OntologyValidationFixture.candidateResponse(c);
    ((ObjectNode) response.with("ontology").withArray("objectTypes").get(0))
        .putArray("candidateRefs");
    ObjectNode property = response.with("ontology").withArray("properties").addObject();
    common(property, "property-reservation", firstUse(c));
    property
        .put("ownerObjectRef", "object-reservation")
        .put("fieldExpression", "reserved")
        .put("dataType", "number")
        .put("propertyRole", "stored amount")
        .putNull("defaultValue");
    idArray(property, "valueDomain");
    idArray(property, "readConditionRefs");
    idArray(property, "writeConditionRefs");
    ObjectNode assessment = (ObjectNode) response.withArray("typeAssessments").get(0);
    assessment.put("candidateDisposition", disposition).put("modelingDecision", "ATTRIBUTE");
    assessment.set(
        "definitionRef",
        OntologyValidationFixture.taskScoped(
            c.task().taskRef(), "properties", "property-reservation"));
    return response;
  }

  private static ObjectNode mergedCandidateResponse(OntologyValidationFixture.PreparedCase c) {
    ObjectNode response = OntologyValidationFixture.candidateResponse(c);
    ObjectNode candidate = response.withArray("businessCandidates").get(0).deepCopy();
    candidate.put("candidateRef", "candidate-merged");
    response.withArray("businessCandidates").add(candidate);
    ObjectNode assessment = response.withArray("typeAssessments").get(0).deepCopy();
    assessment
        .put("candidateRef", "candidate-merged")
        .put("candidateDisposition", "MERGED")
        .put("modelingDecision", "SAME_AS_EXISTING")
        .put("mergeIntoCandidateRef", "candidate-reservation");
    response.withArray("typeAssessments").add(assessment);
    ((ObjectNode) response.with("ontology").withArray("objectTypes").get(0))
        .withArray("candidateRefs")
        .add("candidate-merged");
    OntologyValidationFixture.addRelation(
        response,
        "relation-merged",
        "object-reservation",
        "object-reservation",
        "candidate-merged");
    return response;
  }

  private static ObjectNode referenceNamespaceResponse(OntologyValidationFixture.PreparedCase c) {
    ObjectNode response = OntologyValidationFixture.quantityResponse(c);
    ObjectNode other = response.with("ontology").withArray("measures").get(0).deepCopy();
    other.put("localId", "measure-other");
    response.with("ontology").withArray("measures").add(other);
    ObjectNode summary = response.withArray("valueSummaries").get(0).deepCopy();
    summary.put("quantityRef", "measure-other");
    response.withArray("valueSummaries").add(summary);
    OntologyValidationFixture.addCondition(response, "condition-loop", "EQ", 2);
    OntologyValidationFixture.addQuantityComparison(response);
    ObjectNode action = response.with("ontology").withArray("actions").addObject();
    common(action, "action-reserve", firstUse(c));
    for (String field :
        new String[] {
          "participantObjectRefs",
          "triggers",
          "preconditionRefs",
          "changes",
          "sideEffects",
          "ruleRefs"
        }) idArray(action, field);
    idArray(action, "inputRefs", "bind-available");
    idArray(action, "outputRefs", "bind-requested");
    for (String field : new String[] {"operation", "rejection", "path"})
      action.put(field, "bounded");
    ObjectNode rule = response.with("ontology").withArray("rules").addObject();
    common(rule, "rule-reserve", firstUse(c));
    idArray(rule, "actionRefs", "action-reserve");
    idArray(rule, "objectRefs");
    rule.set(
        "predicate",
        OntologyValidationFixture.expression(
            "EQ",
            OntologyValidationFixture.bindingOperand("bind-available"),
            OntologyValidationFixture.bindingOperand("bind-requested")));
    for (String field :
        new String[] {
          "onSatisfied", "onRejected", "exceptionHandling", "defaultHandling", "ordering"
        }) rule.put(field, "bounded");
    idArray(rule, "configurationRefs", "bind-available");
    idArray(rule, "loopConditionRefs", "condition-loop");
    for (JsonNode measure : response.path("ontology").path("measures"))
      idArray(
          (ObjectNode) measure,
          "observationExitRefs",
          OntologyValidationFixture.first(c.packet().locationRefs()));
    for (JsonNode metric : response.path("ontology").path("metrics")) {
      idArray((ObjectNode) metric, "filterConditionRefs", "condition-loop");
      idArray((ObjectNode) metric, "comparisonRefs", "comparison-total-other");
    }
    return response;
  }

  @Test
  void retainedAndCorrectedAttributeCandidatesReferenceProperties() {
    OntologyValidationFixture.PreparedCase c = OntologyValidationFixture.preparedCase();

    for (String disposition : Set.of("RETAINED", "CORRECTED")) {
      ObjectNode response = attributeCandidateResponse(c, disposition);
      assertThat(OntologyValidationFixture.validate(c, response).contractComplete())
          .as(disposition)
          .isTrue();
    }

    ObjectNode objectDefinition = attributeCandidateResponse(c, "RETAINED");
    ((ObjectNode) objectDefinition.withArray("typeAssessments").get(0))
        .set(
            "definitionRef",
            OntologyValidationFixture.taskScoped(
                c.task().taskRef(), "objectTypes", "object-reservation"));
    OntologyValidationFixture.assertCode(
        OntologyValidationFixture.validate(c, objectDefinition), "ONTOLOGY_REFERENCE_INVALID");
  }

  @Test
  void mergedCandidatesRequireSameAsExistingAndTheTerminalDefinition() {
    OntologyValidationFixture.PreparedCase c = OntologyValidationFixture.preparedCase();
    assertThat(OntologyValidationFixture.validate(c, mergedCandidateResponse(c)).contractComplete())
        .isTrue();

    ObjectNode wrongDecision = mergedCandidateResponse(c);
    ((ObjectNode) wrongDecision.withArray("typeAssessments").get(1))
        .put("modelingDecision", "ENTITY");
    ObjectNode unrelatedDefinition = mergedCandidateResponse(c);
    OntologyValidationFixture.addObjectType(
        unrelatedDefinition, c, "object-unrelated", "candidate-unrelated", firstUse(c));
    ((ObjectNode) unrelatedDefinition.with("ontology").withArray("objectTypes").get(1))
        .withArray("candidateRefs")
        .removeAll();
    ((ObjectNode) unrelatedDefinition.withArray("typeAssessments").get(1))
        .set(
            "definitionRef",
            OntologyValidationFixture.taskScoped(
                c.task().taskRef(), "objectTypes", "object-unrelated"));

    OntologyValidationFixture.assertCode(
        OntologyValidationFixture.validate(c, wrongDecision), "ONTOLOGY_CANDIDATE_MAPPING");
    OntologyValidationFixture.assertCode(
        OntologyValidationFixture.validate(c, unrelatedDefinition), "ONTOLOGY_CANDIDATE_MAPPING");
  }

  @Test
  void retainedCandidateDefinitionsRequireReciprocalCandidateRefs() {
    OntologyValidationFixture.PreparedCase c = OntologyValidationFixture.preparedCase();
    ObjectNode response = OntologyValidationFixture.candidateResponse(c);
    ((ObjectNode) response.with("ontology").withArray("objectTypes").get(0))
        .withArray("candidateRefs")
        .removeAll();

    OntologyValidationFixture.assertCode(
        OntologyValidationFixture.validate(c, response), "ONTOLOGY_CANDIDATE_MAPPING");
  }

  @Test
  void crossCategoryReferencesUseTheRuledNamespaces() {
    OntologyValidationFixture.PreparedCase c = OntologyValidationFixture.preparedCase();
    ObjectNode valid = referenceNamespaceResponse(c);
    assertThat(OntologyValidationFixture.validate(c, valid).contractComplete()).isTrue();

    ObjectNode actionInput = referenceNamespaceResponse(c);
    ((ObjectNode) actionInput.with("ontology").withArray("actions").get(0))
        .withArray("inputRefs")
        .removeAll()
        .add("condition-loop");
    ObjectNode actionOutput = referenceNamespaceResponse(c);
    ((ObjectNode) actionOutput.with("ontology").withArray("actions").get(0))
        .withArray("outputRefs")
        .removeAll()
        .add("binding-missing");
    ObjectNode ruleConfiguration = referenceNamespaceResponse(c);
    ((ObjectNode) ruleConfiguration.with("ontology").withArray("rules").get(0))
        .withArray("configurationRefs")
        .removeAll()
        .add("condition-loop");
    ObjectNode ruleLoop = referenceNamespaceResponse(c);
    ((ObjectNode) ruleLoop.with("ontology").withArray("rules").get(0))
        .withArray("loopConditionRefs")
        .removeAll()
        .add("bind-available");
    ObjectNode observationExit = referenceNamespaceResponse(c);
    ((ObjectNode) observationExit.with("ontology").withArray("measures").get(0))
        .withArray("observationExitRefs")
        .removeAll()
        .add("bind-available");
    ObjectNode metricFilter = referenceNamespaceResponse(c);
    ((ObjectNode) metricFilter.with("ontology").withArray("metrics").get(0))
        .withArray("filterConditionRefs")
        .removeAll()
        .add("bind-available");
    ObjectNode metricComparison = referenceNamespaceResponse(c);
    ((ObjectNode) metricComparison.with("ontology").withArray("metrics").get(0))
        .withArray("comparisonRefs")
        .removeAll()
        .add("measure-total");

    for (ObjectNode invalid :
        new ObjectNode[] {
          actionInput,
          actionOutput,
          ruleConfiguration,
          ruleLoop,
          observationExit,
          metricFilter,
          metricComparison
        }) {
      OntologyValidationFixture.assertCode(
          OntologyValidationFixture.validate(c, invalid), "ONTOLOGY_REFERENCE_INVALID");
    }
  }

  @Test
  void validWholeSourceResponseIsContractCompleteButUnreviewed() {
    OntologyValidationFixture.PreparedCase c = OntologyValidationFixture.preparedCase();
    OntologyValidationReport report =
        OntologyValidationFixture.validate(c, OntologyValidationFixture.validResponse(c));

    assertThat(report.contractComplete()).isTrue();
    assertThat(report.semanticReviewState()).isEqualTo("CANDIDATE_UNREVIEWED");
    assertThat(report.codes())
        .doesNotContain("ONTOLOGY_SCHEMA_INVALID", "ONTOLOGY_REFERENCE_INVALID");
    assertThat(report.toJson().path("layers")).isNotEmpty();
  }

  @Test
  void requestSchemaIsClosedAndContainsEveryDeclaredRootArray() {
    JsonNode schema = OntologyValidationFixture.preparedCase().prepared().schema();
    Set<String> properties = new HashSet<>();
    schema.path("properties").fieldNames().forEachRemaining(properties::add);
    Set<String> expected = new HashSet<>(OntologyWireContract.ROOT_ARRAYS);
    expected.addAll(Set.of("taskRef", "ontology", "scopeAssessment"));

    assertThat(schema.path("additionalProperties").asBoolean()).isFalse();
    assertThat(properties).containsExactlyInAnyOrderElementsOf(expected);
    assertThat(schema.path("required"))
        .extracting(JsonNode::asText)
        .containsAll(OntologyWireContract.ROOT_ARRAYS);
  }

  @Test
  void duplicateJsonKeysAreRejectedBeforeSemanticAcceptance() {
    OntologyValidationFixture.PreparedCase c = OntologyValidationFixture.preparedCase();
    String raw = "{\"taskRef\":\"" + c.task().taskRef() + "\",\"taskRef\":\"duplicate\"}";
    OntologyValidationReport report =
        new OntologyResultValidator().validate(c.prepared(), OntologyValidationFixture.bytes(raw));

    assertThat(report.contractComplete()).isFalse();
    OntologyValidationFixture.assertCode(report, "ONTOLOGY_JSON_INVALID");
  }

  @Test
  void schemaExtrasAndTypedInputReferencesAreRejected() {
    OntologyValidationFixture.PreparedCase c = OntologyValidationFixture.preparedCase();
    ObjectNode extra =
        OntologyValidationFixture.validResponse(c).put("responseHelperKey", "not-owned");
    OntologyValidationReport extraReport = OntologyValidationFixture.validate(c, extra);
    ObjectNode wrongType = OntologyValidationFixture.validResponse(c);
    ((ObjectNode) wrongType.withArray("evidenceSelections").get(0))
        .put("locationRef", OntologyValidationFixture.first(c.packet().materialRefs()));
    OntologyValidationReport typeReport = OntologyValidationFixture.validate(c, wrongType);

    assertThat(extraReport.contractComplete()).isFalse();
    OntologyValidationFixture.assertCode(extraReport, "ONTOLOGY_SCHEMA_INVALID");
    assertThat(typeReport.contractComplete()).isFalse();
    OntologyValidationFixture.assertCode(typeReport, "ONTOLOGY_SCHEMA_INVALID");
  }

  @Test
  void unknownFactReferencesAndDuplicateCategoryIdsAreRejected() {
    OntologyValidationFixture.PreparedCase c = OntologyValidationFixture.preparedCase();
    ObjectNode unknownFact = OntologyValidationFixture.validResponse(c);
    ((ObjectNode) unknownFact.withArray("facts").get(0))
        .put("evidenceSelectionRef", "selection-missing");
    ObjectNode duplicate = OntologyValidationFixture.validResponse(c);
    duplicate.withArray("facts").add(duplicate.withArray("facts").get(0).deepCopy());

    OntologyValidationReport referenceReport = OntologyValidationFixture.validate(c, unknownFact);
    OntologyValidationReport duplicateReport = OntologyValidationFixture.validate(c, duplicate);
    assertThat(referenceReport.contractComplete()).isFalse();
    OntologyValidationFixture.assertCode(referenceReport, "ONTOLOGY_REFERENCE_INVALID");
    assertThat(duplicateReport.contractComplete()).isFalse();
    OntologyValidationFixture.assertCode(duplicateReport, "ONTOLOGY_ID_DUPLICATE");
  }

  @Test
  void quoteMustBeContiguousAndLocationCoverageIsExactlyOnce() {
    OntologyValidationFixture.PreparedCase c = OntologyValidationFixture.preparedCase();
    ObjectNode quote = OntologyValidationFixture.validResponse(c);
    ((ObjectNode) quote.withArray("evidenceSelections").get(0)).put("quote", "stock - requested");
    ObjectNode duplicateLocation = OntologyValidationFixture.validResponse(c);
    duplicateLocation
        .withArray("locationReviews")
        .add(duplicateLocation.withArray("locationReviews").get(0).deepCopy());

    OntologyValidationReport quoteReport = OntologyValidationFixture.validate(c, quote);
    OntologyValidationReport locationReport =
        OntologyValidationFixture.validate(c, duplicateLocation);
    OntologyValidationFixture.assertCode(quoteReport, "ONTOLOGY_QUOTE_MISMATCH");
    OntologyValidationFixture.assertCode(locationReport, "ONTOLOGY_LOCATION_COVERAGE");
  }

  @Test
  void candidateCoverageAndCategoryMappingAreClosed() {
    OntologyValidationFixture.PreparedCase c = OntologyValidationFixture.preparedCase();
    ObjectNode missingAssessment = OntologyValidationFixture.candidateResponse(c);
    missingAssessment.withArray("typeAssessments").removeAll();
    ObjectNode wrongCategory = OntologyValidationFixture.candidateResponse(c);
    ((ObjectNode) wrongCategory.withArray("typeAssessments").get(0))
        .set(
            "definitionRef",
            OntologyValidationFixture.taskScoped(
                c.task().taskRef(), "properties", "object-reservation"));
    ObjectNode missingFact = OntologyValidationFixture.candidateResponse(c);
    ((ObjectNode) missingFact.withArray("businessCandidates").get(0))
        .withArray("factRefs")
        .removeAll()
        .add("fact-missing");

    OntologyValidationFixture.assertCode(
        OntologyValidationFixture.validate(c, missingAssessment), "ONTOLOGY_CANDIDATE_COVERAGE");
    OntologyValidationFixture.assertCode(
        OntologyValidationFixture.validate(c, wrongCategory), "ONTOLOGY_REFERENCE_INVALID");
    OntologyValidationFixture.assertCode(
        OntologyValidationFixture.validate(c, missingFact), "ONTOLOGY_REFERENCE_INVALID");
  }

  @Test
  void mergedCandidatesCannotSelfCycleAndSpecificCandidatesCannotUseGenericEndpoints() {
    OntologyValidationFixture.PreparedCase c = OntologyValidationFixture.preparedCase();
    ObjectNode cycle = OntologyValidationFixture.candidateResponse(c);
    ObjectNode assessment = (ObjectNode) cycle.withArray("typeAssessments").get(0);
    assessment.put("candidateDisposition", "MERGED").put("modelingDecision", "SAME_AS_EXISTING");
    assessment.put("mergeIntoCandidateRef", "candidate-reservation");
    ObjectNode endpoint = OntologyValidationFixture.candidateResponse(c);
    OntologyValidationFixture.addObjectType(
        endpoint,
        c,
        "object-generic",
        "candidate-reservation",
        OntologyValidationFixture.first(c.packet().useRefs()));
    OntologyValidationFixture.addRelation(
        endpoint,
        "relation-invalid-endpoint",
        "object-generic",
        "object-reservation",
        "candidate-reservation");

    OntologyValidationFixture.assertCode(
        OntologyValidationFixture.validate(c, cycle), "ONTOLOGY_CANDIDATE_MAPPING");
    OntologyValidationFixture.assertCode(
        OntologyValidationFixture.validate(c, endpoint), "ONTOLOGY_CANDIDATE_MAPPING");
  }

  @Test
  void sameLocalIdWithWrongTaskOrCategorySideIsNotAccepted() {
    OntologyValidationFixture.PreparedCase c = OntologyValidationFixture.preparedCase();
    ObjectNode response = OntologyValidationFixture.candidateResponse(c);
    ((ObjectNode) response.withArray("typeAssessments").get(0))
        .set(
            "definitionRef",
            OntologyValidationFixture.taskScoped(
                "prior-task", "objectTypes", "object-reservation"));

    OntologyValidationFixture.assertCode(
        OntologyValidationFixture.validate(c, response), "ONTOLOGY_REFERENCE_INVALID");
  }

  @Test
  void oneCandidateCanPreserveMultipleUsesWithoutMergingTheirIdentity() {
    OntologyValidationFixture.PreparedCase c = OntologyValidationFixture.preparedCase();
    ObjectNode response = OntologyValidationFixture.candidateResponse(c);
    ArrayNode uses = (ArrayNode) response.withArray("businessCandidates").get(0).get("useRefs");

    assertThat(uses).hasSizeGreaterThan(1);
    assertThat(response.withArray("businessCandidates").get(0).path("observedName").asText())
        .isEqualTo("reservation");
    assertThat(OntologyValidationFixture.validate(c, response).contractComplete()).isTrue();
  }

  @Test
  void conditionsRequireTypedChildrenAndOperatorArity() {
    OntologyValidationFixture.PreparedCase c = OntologyValidationFixture.preparedCase();
    ObjectNode arity = OntologyValidationFixture.validResponse(c);
    OntologyValidationFixture.addCondition(arity, "condition-not", "NOT", 2);
    ObjectNode cycle = OntologyValidationFixture.validResponse(c);
    OntologyValidationFixture.addCondition(cycle, "condition-cycle", "AND", 2);
    ((ObjectNode) cycle.withArray("conditions").get(0))
        .withArray("childConditionRefs")
        .add("condition-cycle");

    OntologyValidationFixture.assertCode(
        OntologyValidationFixture.validate(c, arity), "ONTOLOGY_EXPRESSION_ARITY");
    OntologyValidationFixture.assertCode(
        OntologyValidationFixture.validate(c, cycle), "ONTOLOGY_CONDITION_CYCLE");
  }

  @Test
  void processTransitionsCannotUseValueStageIdsOrUndeclaredStages() {
    OntologyValidationFixture.PreparedCase c = OntologyValidationFixture.preparedCase();
    ObjectNode response = OntologyValidationFixture.validResponse(c);
    ObjectNode process = response.with("ontology").withArray("processes").addObject();
    process
        .put("localId", "process-reservation")
        .put("name", "reservation process")
        .put("meaning", "A process over reservation actions")
        .put("nature", "BUSINESS_INTERPRETATION")
        .put("scenario", "reservation");
    process.putArray("useRefs");
    process.putArray("conditionRefs");
    process.putArray("factRefs").add("fact-body");
    process.putArray("limitations");
    ObjectNode stage = process.putArray("stages").addObject();
    stage.put("localId", "process-stage-1").put("name", "reserve");
    stage.putArray("useRefs");
    stage.putArray("actionRefs");
    stage.putArray("conditionRefs");
    stage.putArray("factRefs");
    process.putArray("entryConditionRefs");
    process.putArray("exitConditionRefs");
    process.putArray("actionRefs");
    process.putArray("handoffs");
    ArrayNode transitions = process.putArray("transitions");
    ObjectNode transition = transitions.addObject();
    transition.putNull("fromStageRef").put("toStageRef", "stage-total").putArray("conditionRefs");
    transition.put("transitionKind", "SEQUENCE");
    process.put("result", "reservation result").putArray("gaps");

    OntologyValidationFixture.assertCode(
        OntologyValidationFixture.validate(c, response), "ONTOLOGY_REFERENCE_INVALID");
  }
}
