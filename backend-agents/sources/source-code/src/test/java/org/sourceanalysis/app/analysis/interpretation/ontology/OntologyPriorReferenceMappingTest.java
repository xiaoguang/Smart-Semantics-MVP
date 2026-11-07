package org.sourceanalysis.app.analysis.interpretation.ontology;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.sourceanalysis.app.analysis.knowledge.OntologyCatalogConsolidator;
import org.sourceanalysis.app.artifact.ImmutableBytes;

class OntologyPriorReferenceMappingTest {
  @Test
  void currentCandidateMappedToPriorObjectUsesTheTypedAliasAtItsRelationEndpoint() {
    PreparedOntologyRequest prepared =
        prepared("pair-mapped-candidate", priors(RIGHT_TASK, "E1", "M1"));
    JsonNode input = input(prepared);
    String leftObject = alias(input, LEFT_TASK, "objectTypes", "E1");
    String rightObject = alias(input, RIGHT_TASK, "objectTypes", "E1");
    ObjectNode response = currentResponse(prepared, rightObject, leftObject, true, false);
    String use = prepared.packet().useRefs().iterator().next();
    ObjectNode candidate = response.withArray("businessCandidates").addObject();
    candidate
        .put("candidateRef", "candidate-prior")
        .put("observedName", "observed record")
        .put("observationRole", "CURRENT");
    candidate.putArray("locationRefs").add(prepared.packet().locationRefs().iterator().next());
    candidate.putArray("useRefs").add(use);
    candidate.putArray("typeConditions");
    candidate.putArray("availableIdentity");
    candidate.putArray("behavior");
    candidate.putArray("factRefs");
    candidate.putArray("limitations");
    ObjectNode assessment = response.withArray("typeAssessments").addObject();
    assessment
        .put("candidateRef", "candidate-prior")
        .put("reviewedBusinessName", "observed record")
        .put("candidateDisposition", "RETAINED")
        .put("modelingDecision", "ENTITY")
        .putNull("mergeIntoCandidateRef")
        .put("reason", "An explicitly scoped prior definition");
    assessment
        .putObject("definitionRef")
        .put("taskRef", RIGHT_TASK)
        .put("category", "objectTypes")
        .put("localId", "E1");
    assessment.putArray("conditionRefs");
    assessment.putArray("behaviorDifferences");
    assessment.putArray("factRefs");
    ((ObjectNode) response.path("ontology").path("relations").get(0))
        .put("sourceCandidateRef", "candidate-prior");
    assertThat(validate(prepared, response).issues()).isEmpty();
  }

  private static final String LEFT_TASK = "prior-left";
  private static final String RIGHT_TASK = "prior-right";

  @Test
  void pairRequestGeneratesDeterministicAliasesAndRetainsCompletePriors() {
    FirstRoundInputs priors = priors(RIGHT_TASK, "E1", "M1");
    PreparedOntologyRequest prepared = prepared("pair-catalog", priors);
    JsonNode input = input(prepared);
    ArrayNode catalog = (ArrayNode) input.path("priorReferenceCatalog");

    assertThat(input.path("task").path("taskKind").asText()).isEqualTo("ENTRY_PAIR");
    assertThat(catalog.size()).isEqualTo(14);

    Set<String> expectedKeys = new LinkedHashSet<>();
    for (String task : List.of(LEFT_TASK, RIGHT_TASK)) {
      for (String category :
          List.of(
              "objectTypes",
              "measures",
              "evidenceSelections",
              "facts",
              "locationReviews",
              "valueSummaries",
              "unknowns")) {
        String id =
            switch (category) {
              case "objectTypes" -> "E1";
              case "measures" -> "M1";
              case "evidenceSelections" -> "sel-" + (task.endsWith("left") ? "left" : "right");
              case "facts" -> "fact-" + (task.endsWith("left") ? "left" : "right");
              case "locationReviews" -> "location-" + (task.endsWith("left") ? "left" : "right");
              case "valueSummaries" -> "M1";
              default -> "unknown-" + (task.endsWith("left") ? "left" : "right");
            };
        expectedKeys.add(task + "/" + category + "/" + id);
      }
    }

    List<String> actualKeys = new ArrayList<>();
    List<String> aliases = new ArrayList<>();
    for (JsonNode row : catalog) {
      assertThat(fieldNames(row))
          .containsExactlyInAnyOrder("ref", "taskRef", "category", "localId", "side");
      aliases.add(row.path("ref").asText());
      actualKeys.add(
          row.path("taskRef").asText()
              + "/"
              + row.path("category").asText()
              + "/"
              + row.path("localId").asText());
      assertThat(row.path("ref").asText()).matches("[A-Za-z][A-Za-z0-9._-]*");
      assertThat(row.path("ref").asText().length()).isLessThanOrEqualTo(64);
      assertThat(row.path("side").asText()).isIn("left", "right");
      assertThat(row.path("ref").asText()).isNotEqualTo(row.path("localId").asText());
    }
    assertThat(new HashSet<>(aliases)).hasSize(aliases.size());
    assertThat(actualKeys).containsExactlyInAnyOrderElementsOf(expectedKeys);
    List<String> sortedKeys = new ArrayList<>(actualKeys);
    sortedKeys.sort(String::compareTo);
    assertThat(actualKeys).containsExactlyElementsOf(sortedKeys);

    String leftObject = alias(input, LEFT_TASK, "objectTypes", "E1");
    String rightObject = alias(input, RIGHT_TASK, "objectTypes", "E1");
    String leftMeasure = alias(input, LEFT_TASK, "measures", "M1");
    String rightMeasure = alias(input, RIGHT_TASK, "measures", "M1");
    assertThat(Set.of(leftObject, rightObject, leftMeasure, rightMeasure)).hasSize(4);
    assertThat(aliases).contains(leftObject, rightObject, leftMeasure, rightMeasure);
    assertThat(catalog).noneMatch(row -> "amendments".equals(row.path("category").asText()));

    assertThat(input.path("firstRoundResults")).isEqualTo(priors.toJson());
    assertThat(
            input
                .path("firstRoundResults")
                .get(0)
                .path("validation")
                .path("report")
                .path("nested")
                .path("unknown")
                .asText())
        .isEqualTo("left-validation-marker");
    assertThat(
            input
                .path("firstRoundResults")
                .get(1)
                .path("validation")
                .path("report")
                .path("nested")
                .path("unknown")
                .asText())
        .isEqualTo("right-validation-marker");
    assertThat(input.path("firstRoundResults").get(0).path("validation").path("status").asText())
        .isEqualTo("UNREVIEWED");
    assertThat(input.path("firstRoundResults").toString()).doesNotContain("semanticPASS");

    PreparedOntologyRequest changedRecord =
        prepared("pair-catalog", priors("prior-right", "E2", "M2"));
    PreparedOntologyRequest changedTask =
        prepared("pair-catalog", priors("prior-right-changed", "E1", "M1"));
    assertThat(changedRecord.fingerprint()).isNotEqualTo(prepared.fingerprint());
    assertThat(changedTask.fingerprint()).isNotEqualTo(prepared.fingerprint());
    assertThat(input(changedRecord).path("priorReferenceCatalog"))
        .isNotEqualTo(input.path("priorReferenceCatalog"));
  }

  @Test
  void relationMayPointRightToLeftThroughPriorObjectAliasesWithoutDuplicatingObjects() {
    PreparedOntologyRequest prepared = prepared("pair-relation", priors(RIGHT_TASK, "E1", "M1"));
    JsonNode input = input(prepared);
    String leftObject = alias(input, LEFT_TASK, "objectTypes", "E1");
    String rightObject = alias(input, RIGHT_TASK, "objectTypes", "E1");
    ObjectNode response = currentResponse(prepared, rightObject, leftObject, true, false);

    assertThat(response.path("ontology").path("objectTypes").size()).isZero();
    OntologyValidationReport report = validate(prepared, response);
    assertThat(report.issues()).isEmpty();
    JsonNode relation = response.path("ontology").path("relations").get(0);
    assertThat(relation.path("sourceObjectRef").asText()).isEqualTo(rightObject);
    assertThat(relation.path("targetObjectRef").asText()).isEqualTo(leftObject);
    assertThat(relation.path("sourceCandidateRef").isNull()).isTrue();
    assertThat(relation.path("targetCandidateRef").isNull()).isTrue();
  }

  @Test
  void metricFormulasUseOrderedPriorMeasuresWithExplicitUnitsAndScope() {
    PreparedOntologyRequest prepared = prepared("pair-metrics", priors(RIGHT_TASK, "E1", "M1"));
    JsonNode input = input(prepared);
    String leftMeasure = alias(input, LEFT_TASK, "measures", "M1");
    String rightMeasure = alias(input, RIGHT_TASK, "measures", "M1");
    ObjectNode response = currentResponse(prepared, "unused-source", "unused-target", false, true);

    ArrayNode metrics = (ArrayNode) response.path("ontology").path("metrics");
    assertThat(metrics.size()).isEqualTo(2);
    for (JsonNode metric : metrics) {
      assertThat(metric.path("measureRefs"))
          .extracting(JsonNode::asText)
          .containsExactly(leftMeasure, rightMeasure);
      assertThat(metric.path("operandRefs"))
          .extracting(JsonNode::asText)
          .containsExactly(leftMeasure, rightMeasure);
      assertThat(metric.path("granularity").asText()).isNotBlank();
      assertThat(metric.path("scope").asText()).isNotBlank();
      assertThat(metric.path("unit").asText()).isNotBlank();
      assertThat(metric.path("expression").path("operands").get(0).path("measureRef").asText())
          .isEqualTo(leftMeasure);
      assertThat(metric.path("expression").path("operands").get(1).path("measureRef").asText())
          .isEqualTo(rightMeasure);
    }
    assertThat(response.path("ontology").path("measures").size()).isZero();
    assertThat(metrics.get(0).path("expression").path("operator").asText()).isEqualTo("SUBTRACT");
    assertThat(metrics.get(1).path("expression").path("operator").asText()).isEqualTo("DIVIDE");
    assertThat(validate(prepared, response).issues()).isEmpty();
  }

  @Test
  void wrongCategoryAliasIsRejectedForObjectEndpoint() {
    PreparedOntologyRequest prepared =
        prepared("pair-wrong-category", priors(RIGHT_TASK, "E1", "M1"));
    JsonNode input = input(prepared);
    String leftObject = alias(input, LEFT_TASK, "objectTypes", "E1");
    String rightObject = alias(input, RIGHT_TASK, "objectTypes", "E1");
    String rightMeasure = alias(input, RIGHT_TASK, "measures", "M1");
    ObjectNode response = currentResponse(prepared, rightObject, leftObject, true, false);
    ObjectNode relation = (ObjectNode) response.path("ontology").path("relations").get(0);
    relation.put("sourceObjectRef", rightMeasure);

    assertThat(validate(prepared, response).issues()).isNotEmpty();
  }

  @Test
  void unregisteredAliasAndReservedCurrentIdAreRejected() {
    PreparedOntologyRequest prepared =
        prepared("pair-invalid-alias", priors(RIGHT_TASK, "E1", "M1"));
    JsonNode input = input(prepared);
    String leftObject = alias(input, LEFT_TASK, "objectTypes", "E1");
    String rightObject = alias(input, RIGHT_TASK, "objectTypes", "E1");

    ObjectNode unregistered = currentResponse(prepared, rightObject, leftObject, true, false);
    ObjectNode unregisteredRelation =
        (ObjectNode) unregistered.path("ontology").path("relations").get(0);
    unregisteredRelation.put("targetObjectRef", "prior-object-not-registered");
    assertThat(validate(prepared, unregistered).issues()).isNotEmpty();

    ObjectNode shadow = currentResponse(prepared, rightObject, leftObject, true, false);
    ObjectNode shadowObject =
        objectDefinition(rightObject, actual(prepared).use, "fact-pair-invalid-alias");
    ((ArrayNode) shadow.path("ontology").path("objectTypes")).add(shadowObject);
    assertThat(validate(prepared, shadow).issues()).isNotEmpty();
  }

  @Test
  void consolidatorResolvesAliasEndpointsToExactPriorTaskCategoryAndLocalId() {
    FirstRoundInputs priors = priors(RIGHT_TASK, "E1", "M1");
    PreparedOntologyRequest prepared = prepared("pair-consolidation", priors);
    JsonNode input = input(prepared);
    String leftObject = alias(input, LEFT_TASK, "objectTypes", "E1");
    String rightObject = alias(input, RIGHT_TASK, "objectTypes", "E1");
    ObjectNode pairResponse = currentResponse(prepared, rightObject, leftObject, true, false);
    assertThat(pairResponse.path("ontology").path("objectTypes").size()).isZero();

    OntologyJobOutcome left = outcome(LEFT_TASK, priors.leftResponse(), prepared);
    OntologyJobOutcome right = outcome(RIGHT_TASK, priors.rightResponse(), prepared);
    OntologyJobOutcome pair = outcome(prepared.packet().taskRef(), pairResponse, prepared);
    OntologyRoundResultSet singles = new OntologyRoundResultSet(List.of(left, right));
    OntologyRoundResultSet pairRound = new OntologyRoundResultSet(List.of(pair));

    ObjectNode catalog = new OntologyCatalogConsolidator().consolidate(singles, pairRound);
    long objectCount = 0;
    long relationCount = 0;
    for (JsonNode record : catalog.path("records")) {
      String category = record.path("taskScopedRef").path("category").asText();
      if ("objectTypes".equals(category)) objectCount++;
      if ("relations".equals(category)) relationCount++;
    }
    assertThat(objectCount).isEqualTo(2);
    assertThat(relationCount).isEqualTo(1);
    assertResolved(
        catalog.path("resolvedReferences"), "sourceObjectRef", RIGHT_TASK, "objectTypes", "E1");
    assertResolved(
        catalog.path("resolvedReferences"), "targetObjectRef", LEFT_TASK, "objectTypes", "E1");
    String encoded = pair.preparedSnapshot().path("request").path("untrustedInputBase64").asText();
    assertThat(new String(Base64.getDecoder().decode(encoded), StandardCharsets.UTF_8))
        .contains("priorReferenceCatalog");
    assertThat(catalog.path("publicationState").asText()).isEqualTo("CANDIDATE_UNREVIEWED");
  }

  private static PreparedOntologyRequest prepared(String taskRef, FirstRoundInputs priors) {
    OntologyReadingPacket packet =
        new OntologyReadingProjector()
            .project(
                OntologyT03T04T05Fixture.corpus(
                    OntologyT03T04T05Fixture.javaEntry("entry-left"),
                    OntologyT03T04T05Fixture.javaEntry("entry-right")),
                OntologyT03T04T05Fixture.pair(taskRef, "entry-left", "entry-right"));
    return new OntologyRequestFactory()
        .prepare(packet, priors, OntologyT03T04T05Fixture.profile(2_000_000, 2_000_000));
  }

  private static FirstRoundInputs priors(
      String rightTask, String rightObject, String rightMeasure) {
    ObjectNode left = priorResponse(LEFT_TASK, "left", "E1", "M1");
    ObjectNode right = priorResponse(rightTask, "right", rightObject, rightMeasure);
    return FirstRoundInputs.pair(
        left,
        validation(LEFT_TASK, "left-validation-marker"),
        right,
        validation(rightTask, "right-validation-marker"));
  }

  private static ObjectNode priorResponse(
      String task, String side, String objectId, String measureId) {
    ObjectNode response = OntologyT03T04T05Fixture.fullEmptyResponse(task, "SINGLE_ENTRY");
    String material = "prior-material-" + side;
    String use = "prior-use-" + side;
    String location = "location-" + side;
    String selection = "sel-" + side;
    String fact = "fact-" + side;

    ObjectNode evidence = ((ArrayNode) response.get("evidenceSelections")).addObject();
    evidence.put("selectionRef", selection);
    evidence.put("materialRef", material);
    evidence.put("useRef", use);
    evidence.put("locationRef", location);
    evidence.put("quote", "prior body " + side);
    evidence.put("context", "prior snapshot " + side);
    ObjectNode factRecord = ((ArrayNode) response.get("facts")).addObject();
    factRecord.put("factRef", fact);
    factRecord.put("evidenceSelectionRef", selection);
    factRecord.put("observation", "prior observation " + side);
    factRecord.putArray("limitations");
    ObjectNode review = ((ArrayNode) response.get("locationReviews")).addObject();
    review.put("locationRef", location);
    review.put("decision", "RELEVANT");
    review.put("executionContext", "prior-context-" + side);
    review.put("explanation", "prior source location");
    review.putArray("effectKinds").add("READ");
    review.putArray("readBindings");
    review.putArray("writeBindings");
    review.putArray("quantityRefs");
    review.putArray("conditionRefs");
    review.putArray("orderingClaims");

    ObjectNode object = objectDefinition(objectId, use, fact);
    ((ArrayNode) response.path("ontology").path("objectTypes")).add(object);
    ObjectNode measure = measureDefinition(measureId, objectId, use, fact);
    ((ArrayNode) response.path("ontology").path("measures")).add(measure);
    ObjectNode summary = ((ArrayNode) response.get("valueSummaries")).addObject();
    summary.put("quantityRef", measureId);
    summary.putArray("sourceFactRefs").add(fact);
    summary.putArray("stageRefs");
    summary.put("staticStatus", "PARTIAL");
    summary.putArray("staticGaps").add("prior snapshot does not prove runtime completion");
    summary.putArray("runtimeUnknowns");
    summary.put("summary", "partial prior quantity " + side);
    ObjectNode unknown = ((ArrayNode) response.get("unknowns")).addObject();
    unknown.put("localId", "unknown-" + side);
    unknown.putNull("subjectRef");
    unknown.put("question", "unknown prior detail " + side);
    unknown.put("reason", "synthetic complete snapshot retains an explicit gap");
    unknown.putArray("factRefs").add(fact);
    unknown.putArray("limitations").add("unreviewed prior snapshot");
    ObjectNode amendment = ((ArrayNode) response.get("amendments")).addObject();
    ObjectNode target = amendment.putObject("targetTaskScopedRef");
    target.put("taskRef", task);
    target.put("category", "objectTypes");
    target.put("localId", objectId);
    amendment.put("operation", "RESTRICT_SCOPE");
    amendment.putNull("replacementRecordRef");
    amendment.put("reason", "raw amendment has no keyed local record");
    amendment.putArray("factRefs").add(fact);
    amendment.putArray("dependentRefActions");
    return response;
  }

  private static ObjectNode validation(String task, String marker) {
    ObjectNode value = OntologyT03T04T05Fixture.object();
    value.put("taskRef", task);
    value.put("status", "UNREVIEWED");
    value.put("validationStatus", "UNREVIEWED");
    ObjectNode report = value.putObject("report");
    ObjectNode nested = report.putObject("nested");
    nested.put("unknown", marker);
    return value;
  }

  private static ObjectNode currentResponse(
      PreparedOntologyRequest prepared,
      String sourceObject,
      String targetObject,
      boolean relation,
      boolean metrics) {
    ObjectNode response =
        OntologyT03T04T05Fixture.fullEmptyResponse(prepared.packet().taskRef(), "ENTRY_PAIR");
    Actual actual = actual(prepared);
    ObjectNode selection = ((ArrayNode) response.get("evidenceSelections")).addObject();
    selection.put("selectionRef", "selection-current");
    selection.put("materialRef", actual.material);
    selection.put("useRef", actual.use);
    selection.put("locationRef", actual.location);
    selection.put("quote", actual.quote);
    selection.put("context", actual.context);
    ObjectNode fact = ((ArrayNode) response.get("facts")).addObject();
    fact.put("factRef", "fact-" + prepared.packet().taskRef());
    fact.put("evidenceSelectionRef", "selection-current");
    fact.put("observation", "actual evidence from the projected packet");
    fact.putArray("limitations");
    for (String location : prepared.packet().locationRefs()) {
      ObjectNode review = ((ArrayNode) response.get("locationReviews")).addObject();
      review.put("locationRef", location);
      review.put("decision", location.equals(actual.location) ? "RELEVANT" : "CONTEXT");
      review.putArray("effectKinds").add("READ");
      review.putArray("readBindings");
      review.putArray("writeBindings");
      review.putArray("quantityRefs");
      review.putArray("conditionRefs");
      review.put("executionContext", locationContext(prepared.packet().input(), location));
      review.putArray("orderingClaims");
      review.put("explanation", "projected source location reviewed exactly once");
    }
    if (relation) {
      JsonNode firstRound = input(prepared).path("firstRoundResults");
      ObjectNode correspondence = ((ArrayNode) response.get("correspondences")).addObject();
      correspondence.put("localId", "correspondence-current");
      correspondence.put(
          "leftTaskRef", firstRound.get(0).path("response").path("taskRef").asText());
      correspondence.put(
          "rightTaskRef", firstRound.get(1).path("response").path("taskRef").asText());
      correspondence.put("leftObjectRef", "E1");
      correspondence.put("rightObjectRef", "E1");
      correspondence.put("decision", "DIFFERENT_BUSINESS_TYPE");
      correspondence.put("reason", "side-specific raw correspondence contract");
      correspondence.putArray("conditionRefs");
      correspondence.putArray("factRefs").add("fact-" + prepared.packet().taskRef());
      correspondence.putArray("limitations");
      ObjectNode priorRefs = correspondence.putObject("priorEntityRefs");
      priorRefs.putArray("left").add("E1");
      priorRefs.putArray("right").add("E1");
      ObjectNode item = ((ArrayNode) response.path("ontology").path("relations")).addObject();
      common(
          item, "relation-current", actual.use, "fact-" + prepared.packet().taskRef(), "relation");
      item.put("sourceObjectRef", sourceObject);
      item.put("targetObjectRef", targetObject);
      item.putNull("sourceCandidateRef");
      item.putNull("targetCandidateRef");
      item.put("direction", "explicit source to target");
      item.put("carrier", "record reference");
      item.put("mechanism", "declared relation");
      item.put("optional", false);
      ObjectNode cardinality = item.putObject("cardinality");
      cardinality.put("minimum", "0");
      cardinality.put("maximum", "many");
      cardinality.putArray("basisRefs");
    }
    if (metrics) {
      JsonNode packetInput = input(prepared);
      String leftMeasure = alias(packetInput, LEFT_TASK, "measures", "M1");
      String rightMeasure = alias(packetInput, RIGHT_TASK, "measures", "M1");
      addMetric(
          response, "metric-subtract", "SUBTRACT", leftMeasure, rightMeasure, actual.use, "units");
      addMetric(
          response, "metric-divide", "DIVIDE", leftMeasure, rightMeasure, actual.use, "ratio");
    }
    response.putObject("scopeAssessment").put("summary", "bounded pair evidence");
    ObjectNode scope = (ObjectNode) response.get("scopeAssessment");
    scope.put("conclusion", "PARTIAL_SUPPORTED");
    scope.putArray("limitations").add("prior definitions remain unreviewed snapshots");
    return response;
  }

  private static void addMetric(
      ObjectNode response,
      String id,
      String operator,
      String left,
      String right,
      String use,
      String unit) {
    ObjectNode metric = ((ArrayNode) response.path("ontology").path("metrics")).addObject();
    common(metric, id, use, "", "metric");
    metric.put("businessQuestion", "compare prior quantities");
    metric.put("metricNature", "ANALYSIS_PROPOSAL");
    ObjectNode expression = metric.putObject("expression");
    expression.put("operator", operator);
    ArrayNode operands = expression.putArray("operands");
    ObjectNode first = operands.addObject();
    first.put("kind", "MEASURE");
    first.put("measureRef", left);
    ObjectNode second = operands.addObject();
    second.put("kind", "MEASURE");
    second.put("measureRef", right);
    expression.putNull("resultBindingRef");
    expression.putArray("conditionRefs");
    expression.putNull("sourceExpression");
    expression.putNull("gap");
    metric.putArray("operandRefs").add(left).add(right);
    metric.putArray("measureRefs").add(left).add(right);
    metric.putArray("dimensionRefs");
    metric.put("granularity", "pair-record");
    metric.put("scope", "same frozen pair packet");
    metric.put("unit", unit);
    metric.putArray("filterConditionRefs");
    metric.put("timeContext", "same snapshot");
    metric.putArray("boundaries").add("no fresh base measure");
    metric.putArray("comparisonRefs");
  }

  private static ObjectNode objectDefinition(String id, String use, String fact) {
    ObjectNode value = OntologyT03T04T05Fixture.object();
    common(value, id, use, fact, "object");
    value.put("businessThing", "SharedEntity");
    value.put("responsibility", "stores an independently identified record");
    value.put("instanceHandling", "one record per source instance");
    value.put("modelingKind", "ENTITY");
    value.putNull("baseObjectRef");
    value.putArray("typeDiscriminators");
    value.putArray("candidateRefs");
    return value;
  }

  private static ObjectNode measureDefinition(String id, String object, String use, String fact) {
    ObjectNode value = OntologyT03T04T05Fixture.object();
    common(value, id, use, fact, "measure");
    value.putArray("objectRefs").add(object);
    value.put("role", "observed quantity");
    value.putArray("sourceBindingRefs");
    value.set("expression", zeroExpression());
    value.putArray("selfBindingRefs");
    value.putArray("directInputBindings");
    value.putArray("stageRefs");
    value.put("granularity", "record");
    value.put("aggregation", "SUM");
    value.putArray("filterConditionRefs");
    value.putArray("joinRelationRefs");
    value.put("deduplication", "NONE");
    value.put("timeContext", "source snapshot");
    value.put("unit", "units");
    value.put("conversion", "NONE");
    value.put("nullHandling", "UNKNOWN");
    value.put("defaultHandling", "NONE");
    value.put("rounding", "NONE");
    value.put("postProcessing", "NONE");
    value.putArray("observationExitRefs");
    return value;
  }

  private static ObjectNode zeroExpression() {
    ObjectNode expression = OntologyT03T04T05Fixture.object();
    expression.put("operator", "ADD");
    ArrayNode operands = expression.putArray("operands");
    ObjectNode first = operands.addObject();
    first.put("kind", "CONSTANT");
    first.put("value", "0");
    ObjectNode second = operands.addObject();
    second.put("kind", "CONSTANT");
    second.put("value", "0");
    expression.putNull("resultBindingRef");
    expression.putArray("conditionRefs");
    expression.putNull("sourceExpression");
    expression.putNull("gap");
    return expression;
  }

  private static void common(ObjectNode value, String id, String use, String fact, String name) {
    value.put("localId", id);
    value.put("name", name);
    value.put("meaning", "synthetic complete prior definition");
    value.put("nature", "ANALYSIS_PROPOSAL");
    value.putArray("useRefs");
    if (!use.isEmpty()) value.path("useRefs");
    if (!use.isEmpty()) ((ArrayNode) value.get("useRefs")).add(use);
    value.putArray("conditionRefs");
    value.putArray("factRefs");
    if (!fact.isEmpty()) ((ArrayNode) value.get("factRefs")).add(fact);
    value.putArray("limitations");
  }

  private static OntologyValidationReport validate(
      PreparedOntologyRequest prepared, ObjectNode response) {
    return new OntologyResultValidator()
        .validate(prepared, OntologyT03T04T05Fixture.CODEC.encodeCanonical(response));
  }

  private static JsonNode input(PreparedOntologyRequest prepared) {
    return OntologyT03T04T05Fixture.canonical(prepared.request().untrustedInputJson());
  }

  private static String alias(JsonNode input, String task, String category, String localId) {
    for (JsonNode row : input.path("priorReferenceCatalog")) {
      if (task.equals(row.path("taskRef").asText())
          && category.equals(row.path("category").asText())
          && localId.equals(row.path("localId").asText())) return row.path("ref").asText();
    }
    throw new AssertionError("missing catalog alias " + task + "/" + category + "/" + localId);
  }

  private static List<String> fieldNames(JsonNode value) {
    List<String> names = new ArrayList<>();
    Iterator<String> fields = value.fieldNames();
    fields.forEachRemaining(names::add);
    return names;
  }

  private record Actual(
      String material, String use, String location, String quote, String context) {}

  private static Actual actual(PreparedOntologyRequest prepared) {
    ObjectNode input = prepared.packet().input();
    String material = prepared.packet().materialRefs().iterator().next();
    String use = "";
    for (JsonNode item : input.path("uses")) {
      if (material.equals(item.path("materialRef").asText())
          || item.path("materialRefs").has(material)) {
        use = item.path("useRef").asText();
        break;
      }
    }
    if (use.isEmpty()) use = prepared.packet().useRefs().iterator().next();
    String location = "";
    for (JsonNode item : input.path("sourceLocations")) {
      if (material.equals(item.path("materialRef").asText())
          && use.equals(item.path("useRef").asText())) {
        location = item.path("locationRef").asText();
        break;
      }
    }
    if (location.isEmpty()) location = prepared.packet().locationRefs().iterator().next();
    String quote = OntologyT03T04T05Fixture.bodyForMaterial(input, material);
    return new Actual(material, use, location, quote, locationContext(input, location));
  }

  private static String locationContext(ObjectNode input, String location) {
    for (JsonNode item : input.path("sourceLocations")) {
      if (location.equals(item.path("locationRef").asText())) {
        return item.path("executionContext").asText();
      }
    }
    return "";
  }

  private static OntologyJobOutcome outcome(
      String task, ObjectNode response, PreparedOntologyRequest prepared) {
    ObjectNode snapshot = OntologyT03T04T05Fixture.object();
    ObjectNode request = snapshot.putObject("request");
    request.put(
        "untrustedInputBase64",
        Base64.getEncoder()
            .encodeToString(prepared.request().untrustedInputJson().copyToByteArray()));
    request.put("inputFingerprint", prepared.fingerprint());
    ObjectNode metadata = OntologyT03T04T05Fixture.object();
    metadata.put("requestStarted", true);
    metadata.put("requestEnded", true);
    metadata.put("reused", false);
    metadata.put("executor", "truthful-test-snapshot");
    return new OntologyJobOutcome(
        task,
        OntologyJobOutcome.Status.SUCCEEDED,
        true,
        response,
        validation(task, "outcome-validation"),
        snapshot,
        prepared.fingerprint(),
        digest(OntologyT03T04T05Fixture.CODEC.encodeCanonical(prepared.packet().input())),
        digest(OntologyT03T04T05Fixture.CODEC.encodeCanonical(response)),
        digest(OntologyT03T04T05Fixture.CODEC.encodeCanonical(prepared.packet().sourceMap())),
        metadata);
  }

  private static String digest(ImmutableBytes bytes) {
    try {
      byte[] digest = MessageDigest.getInstance("SHA-256").digest(bytes.copyToByteArray());
      StringBuilder result = new StringBuilder(64);
      for (byte value : digest) result.append(String.format("%02x", Byte.toUnsignedInt(value)));
      return result.toString();
    } catch (Exception failure) {
      throw new AssertionError(failure);
    }
  }

  private static void assertResolved(
      JsonNode resolved, String field, String task, String category, String localId) {
    boolean found = false;
    for (JsonNode item : resolved) {
      if (item.path("fieldPath").asText().contains(field)
          && task.equals(item.path("target").path("taskRef").asText())
          && category.equals(item.path("target").path("category").asText())
          && localId.equals(item.path("target").path("localId").asText())) {
        found = true;
      }
    }
    assertThat(found).as("resolved %s -> %s/%s/%s", field, task, category, localId).isTrue();
  }
}
