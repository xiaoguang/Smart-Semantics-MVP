package org.sourceanalysis.app.analysis.interpretation.ontology;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.sourceanalysis.app.artifact.ImmutableBytes;

/** P07 finite quantity, formula, value-stage, and state-effect direct tests. */
class OntologyUseRecordValidationP07Test {
  private static final OntologyResultValidator VALIDATOR = new OntologyResultValidator();
  private static final JsonNodeFactory J = JsonNodeFactory.instance;

  @Test
  void fiveFamiliesUseKnownFamilyRolesAndOrderedRootComparisons() {
    PreparedOntologyUseRequest prepared = OntologyUseP07Fixture.prepared();
    ObjectNode raw = OntologyUseP07Fixture.positiveResponse(prepared);
    schemaPreflight(prepared, raw);

    OntologyUseValidationReport report = validate(prepared, raw);
    assertThat(report.structureValid()).isTrue();
    assertThat(report.response()).isPresent();
    assertThat(rootComparisonPaths(raw))
        .containsExactly(
            "/quantityFamilies/UI_CURRENT/comparisons/0",
            "/quantityFamilies/VALIDATION_NEW/comparisons/0",
            "/quantityFamilies/VALIDATION_EDIT/comparisons/0",
            "/quantityFamilies/POST_SAVE_AGGREGATE/comparisons/0",
            "/quantityFamilies/ANALYSIS_PROPOSAL/comparisons/0");

    ObjectNode wrongFamily = raw.deepCopy();
    OntologyUseP07Fixture.comparison(wrongFamily, "UI_CURRENT")
        .with("baselineRole")
        .set(
            "ref",
            new OntologyRecordRef(
                    prepared.packet().task().taskRef(),
                    "measures",
                    OntologyUseP07Fixture.measurePath("VALIDATION_NEW", 0))
                .toJson());
    schemaPreflight(prepared, wrongFamily);
    OntologyUseValidationReport wrongFamilyReport = validate(prepared, wrongFamily);
    assertNoMetrics(wrongFamilyReport, OntologyUseP07Fixture.comparisonPath("UI_CURRENT"));
    assertIssueFor(wrongFamilyReport, "UI_CURRENT");

    ObjectNode currentHandling = raw.deepCopy();
    OntologyUseP07Fixture.measure(currentHandling, "UI_CURRENT", 0)
        .set("role", knownValue("currentHandling"));
    schemaPreflight(prepared, currentHandling);
    OntologyUseValidationReport currentHandlingReport = validate(prepared, currentHandling);
    assertNoMetrics(currentHandlingReport, OntologyUseP07Fixture.comparisonPath("UI_CURRENT"));
    assertIssueFor(currentHandlingReport, "UI_CURRENT");

    ObjectNode crossFamily = raw.deepCopy();
    OntologyUseP07Fixture.comparison(crossFamily, "UI_CURRENT")
        .with("cumulativeRole")
        .set(
            "ref",
            new OntologyRecordRef(
                    prepared.packet().task().taskRef(),
                    "measures",
                    OntologyUseP07Fixture.measurePath("POST_SAVE_AGGREGATE", 1))
                .toJson());
    schemaPreflight(prepared, crossFamily);
    OntologyUseValidationReport crossFamilyReport = validate(prepared, crossFamily);
    assertNoMetrics(crossFamilyReport, OntologyUseP07Fixture.comparisonPath("UI_CURRENT"));
    assertIssueFor(crossFamilyReport, "UI_CURRENT");
  }

  @Test
  void compatibleKnownPhysicalQuantitiesProduceOrderedCandidatesAndRetainBoundaries() {
    PreparedOntologyUseRequest prepared = OntologyUseP07Fixture.prepared();
    ObjectNode raw = OntologyUseP07Fixture.positiveResponse(prepared);
    schemaPreflight(prepared, raw);

    OntologyUseValidationReport report = validate(prepared, raw);
    List<JsonNode> metrics = metricsFor(report, OntologyUseP07Fixture.comparisonPath("UI_CURRENT"));
    assertThat(metrics).hasSize(2);
    assertThat(metrics).extracting(value -> value.path("operator").asText())
        .containsExactly("SUBTRACT", "DIVIDE");
    assertThat(metrics).extracting(value -> value.path("nature").asText())
        .containsOnly("ANALYSIS_PROPOSAL");
    assertThat(metrics).extracting(value -> value.path("semanticReviewState").asText())
        .containsOnly("CANDIDATE_UNREVIEWED");
    assertThat(metrics.get(0).path("comparisonRef").path("path").asText())
        .isEqualTo(OntologyUseP07Fixture.comparisonPath("UI_CURRENT"));
    assertThat(measureRefPaths(metrics.get(0).path("measureRefs")))
        .containsExactly(
            OntologyUseP07Fixture.measurePath("UI_CURRENT", 0),
            OntologyUseP07Fixture.measurePath("UI_CURRENT", 1));
    assertThat(measureRefPaths(metrics.get(1).path("measureRefs")))
        .containsExactly(
            OntologyUseP07Fixture.measurePath("UI_CURRENT", 1),
            OntologyUseP07Fixture.measurePath("UI_CURRENT", 0));
    assertThat(metrics.get(0).path("boundaries"))
        .isEqualTo(
            OntologyUseP07Fixture
                .comparison(raw, "UI_CURRENT")
                .path("difference")
                .path("boundaries"));
    JsonNode expectedBoundaries =
        OntologyUseP07Fixture
            .comparison(raw, "UI_CURRENT")
            .path("difference")
            .path("boundaries");
    assertThat(metrics)
        .allSatisfy(metric -> assertThat(metric.path("boundaries")).isEqualTo(expectedBoundaries));
    assertThat(metrics).allSatisfy(metric -> assertThat(metric.path("ownerRefs")).isNotEmpty());
  }

  @Test
  void programMetricsUseThePreparedRequestEntityCatalogForEachEndpoint() {
    assertProgramMetricOwners("SOURCE_SELECTION", "SOURCE", "CURRENT");
    assertProgramMetricOwners("GENERAL_LINK", "LEFT", "RIGHT");
  }

  @Test
  void incompatibleKnownMoneyAndPhysicalQuantitiesProduceNoMetric() {
    PreparedOntologyUseRequest prepared = OntologyUseP07Fixture.prepared();
    ObjectNode raw = OntologyUseP07Fixture.positiveResponse(prepared);
    OntologyUseP07Fixture.measure(raw, "UI_CURRENT", 0).put("quantityKind", "MONETARY_AMOUNT");
    OntologyUseP07Fixture.comparison(raw, "UI_CURRENT").with("compatibility").put("state", "INCOMPATIBLE");
    OntologyUseP07Fixture.comparison(raw, "UI_CURRENT")
        .with("compatibility")
        .with("quantityKind")
        .put("state", "DIFFERENT");
    schemaPreflight(prepared, raw);

    OntologyUseValidationReport report = validate(prepared, raw);
    assertNoMetrics(report, OntologyUseP07Fixture.comparisonPath("UI_CURRENT"));
    assertIssueFor(report, "UI_CURRENT");
  }

  @Test
  void unknownKeyAspectsDoNotBecomeCompatibleAndConditionalNeedsConditions() {
    PreparedOntologyUseRequest prepared = OntologyUseP07Fixture.prepared();
    ObjectNode unknown = OntologyUseP07Fixture.positiveResponse(prepared);
    ObjectNode comparison = OntologyUseP07Fixture.comparison(unknown, "UI_CURRENT");
    OntologyUseP07Fixture.setAspect(comparison, "grain", "UNKNOWN", "same explanation is not proof");
    OntologyUseP07Fixture.setAspect(comparison, "unit", "UNKNOWN", "same explanation is not proof");
    OntologyUseP07Fixture.setAspect(comparison, "valueStage", "UNKNOWN", "guard is not proven");
    schemaPreflight(prepared, unknown);
    OntologyUseValidationReport unknownReport = validate(prepared, unknown);
    assertNoMetrics(unknownReport, OntologyUseP07Fixture.comparisonPath("UI_CURRENT"));

    ObjectNode missingCondition = OntologyUseP07Fixture.positiveResponse(prepared);
    ObjectNode missingConditionComparison =
        OntologyUseP07Fixture.comparison(missingCondition, "UI_CURRENT");
    OntologyUseP07Fixture.setCompatibilityState(missingConditionComparison, "CONDITIONAL");
    OntologyUseP07Fixture.setAspect(
        missingConditionComparison, "grain", "CONDITIONAL", "requires a named condition");
    missingConditionComparison.with("compatibility").withArray("conditions").removeAll();
    schemaPreflight(prepared, missingCondition);
    OntologyUseValidationReport missingConditionReport = validate(prepared, missingCondition);
    assertNoMetrics(missingConditionReport, OntologyUseP07Fixture.comparisonPath("UI_CURRENT"));

    ObjectNode conditional = missingCondition.deepCopy();
    ObjectNode namedCondition = OntologyUseP07Fixture.condition();
    OntologyUseP07Fixture.actualize(namedCondition, prepared);
    ObjectNode conditionalComparison =
        (ObjectNode)
            conditional.path("quantityFamilies").path("UI_CURRENT").path("comparisons").path(0);
    ArrayNode conditionalConditions =
        conditionalComparison.with("compatibility").withArray("conditions");
    conditionalConditions.add(namedCondition);
    schemaPreflight(prepared, conditional);
    OntologyUseValidationReport conditionalReport = validate(prepared, conditional);
    assertThat(metricsFor(conditionalReport, OntologyUseP07Fixture.comparisonPath("UI_CURRENT")))
        .hasSize(2);
  }

  @Test
  void notApplicableAndInsufficientDecisionsDoNotBypassThroughAnotherField() {
    PreparedOntologyUseRequest prepared = OntologyUseP07Fixture.prepared();
    ObjectNode onlyRatio = OntologyUseP07Fixture.positiveResponse(prepared);
    ObjectNode ratioComparison = OntologyUseP07Fixture.comparison(onlyRatio, "UI_CURRENT");
    OntologyUseP07Fixture.setDecision(ratioComparison, "difference", "NOT_APPLICABLE", notApplicable());
    OntologyUseP07Fixture.setDecision(ratioComparison, "ratio", "ANALYSIS_PROPOSAL", notApplicable());
    addCurrentHandlingAlternative(onlyRatio);
    schemaPreflight(prepared, onlyRatio);
    OntologyUseValidationReport ratioReport = validate(prepared, onlyRatio);
    assertThat(metricsFor(ratioReport, OntologyUseP07Fixture.comparisonPath("UI_CURRENT")))
        .extracting(value -> value.path("operator").asText())
        .containsExactly("DIVIDE");

    ObjectNode onlyDifference = OntologyUseP07Fixture.positiveResponse(prepared);
    ObjectNode differenceComparison =
        OntologyUseP07Fixture.comparison(onlyDifference, "UI_CURRENT");
    OntologyUseP07Fixture.setDecision(
        differenceComparison, "difference", "ANALYSIS_PROPOSAL", notApplicable());
    OntologyUseP07Fixture.setDecision(
        differenceComparison, "ratio", "INSUFFICIENT_EVIDENCE", notApplicable());
    addCurrentHandlingAlternative(onlyDifference);
    schemaPreflight(prepared, onlyDifference);
    OntologyUseValidationReport differenceReport = validate(prepared, onlyDifference);
    assertThat(metricsFor(differenceReport, OntologyUseP07Fixture.comparisonPath("UI_CURRENT")))
        .extracting(value -> value.path("operator").asText())
        .containsExactly("SUBTRACT");
  }

  @Test
  void existingFormulaMustBeAnActualPriorFormulaAndCannotUseWrongKindOrRoleOrder() {
    PreparedOntologyUseRequest prepared = OntologyUseP07Fixture.prepared();
    ObjectNode actualFormula =
        OntologyUseP07Fixture.resolvedRef(
            OntologyUseP07Fixture.actualPriorRef(prepared, "transforms"));
    ObjectNode valid = OntologyUseP07Fixture.positiveResponse(prepared);
    ObjectNode validComparison = OntologyUseP07Fixture.comparison(valid, "UI_CURRENT");
    OntologyUseP07Fixture.setDecision(
        validComparison, "difference", "EXISTING_IMPLEMENTATION", actualFormula.deepCopy());
    OntologyUseP07Fixture.setDecision(
        validComparison, "ratio", "EXISTING_IMPLEMENTATION", actualFormula.deepCopy());
    schemaPreflight(prepared, valid);
    OntologyUseValidationReport validReport = validate(prepared, valid);
    assertNoMetrics(validReport, OntologyUseP07Fixture.comparisonPath("UI_CURRENT"));

    ObjectNode wrongKind = valid.deepCopy();
    ObjectNode wrongKindComparison = OntologyUseP07Fixture.comparison(wrongKind, "UI_CURRENT");
    OntologyUseP07Fixture.setDecision(
        wrongKindComparison,
        "difference",
        "EXISTING_IMPLEMENTATION",
        OntologyUseP07Fixture.resolvedRef(
            new OntologyRecordRef(
                prepared.packet().task().taskRef(),
                "measures",
                OntologyUseP07Fixture.measurePath("UI_CURRENT", 0))));
    assertThatThrownBy(() -> OntologyUseResponse.parse(bytes(wrongKind), prepared.schema()))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("violates its schema");

    ObjectNode reversed = valid.deepCopy();
    ObjectNode reversedComparison = OntologyUseP07Fixture.comparison(reversed, "UI_CURRENT");
    reversedComparison
        .with("baselineRole")
        .set(
            "ref",
            new OntologyRecordRef(
                    prepared.packet().task().taskRef(),
                    "measures",
                    OntologyUseP07Fixture.measurePath("UI_CURRENT", 1))
                .toJson());
    reversedComparison
        .with("cumulativeRole")
        .set(
            "ref",
            new OntologyRecordRef(
                    prepared.packet().task().taskRef(),
                    "measures",
                    OntologyUseP07Fixture.measurePath("UI_CURRENT", 0))
                .toJson());
    schemaPreflight(prepared, reversed);
    OntologyUseValidationReport reversedReport = validate(prepared, reversed);
    assertNoMetrics(reversedReport, OntologyUseP07Fixture.comparisonPath("UI_CURRENT"));
    assertIssueFor(reversedReport, "UI_CURRENT");
  }

  @Test
  void existingTransformFormulaUsesActualOrderedBindingsAndRejectsReversedBinding() {
    PreparedOntologyUseRequest prepared = OntologyUseP07Fixture.prepared();
    ObjectNode actualFormula =
        OntologyUseP07Fixture.resolvedRef(
            OntologyUseP07Fixture.actualPriorRef(prepared, "transforms"));

    ObjectNode positive = OntologyUseP07Fixture.positiveResponse(prepared);
    OntologyUseP07Fixture.setDecision(
        OntologyUseP07Fixture.comparison(positive, "UI_CURRENT"),
        "difference",
        "EXISTING_IMPLEMENTATION",
        actualFormula.deepCopy());
    schemaPreflight(prepared, positive);
    OntologyUseValidationReport positiveReport = validate(prepared, positive);
    assertThat(positiveReport.issues())
        .noneMatch(
            issue ->
                "ONTOLOGY_EXISTING_FORMULA_INVALID".equals(issue.code())
                    && issue.targetRef().endsWith("/difference"));

    ObjectNode reversed = positive.deepCopy();
    ObjectNode reversedComparison = OntologyUseP07Fixture.comparison(reversed, "UI_CURRENT");
    OntologyUseP07Fixture.reverseMeasureBindings(reversed, "UI_CURRENT");
    schemaPreflight(prepared, reversed);
    OntologyUseValidationReport reversedReport = validate(prepared, reversed);
    assertThat(reversedReport.issues())
        .noneMatch(issue -> "ONTOLOGY_QUANTITY_ROLE_INVALID".equals(issue.code()));
    assertThat(reversedReport.issues())
        .anyMatch(
            issue ->
                "ONTOLOGY_EXISTING_FORMULA_INVALID".equals(issue.code())
                    && issue.targetRef().endsWith("/difference"));
  }

  @Test
  void subtractAndDivideRequireTwoOperandsWhileIdentityRemainsUnary() {
    PreparedOntologyUseRequest prepared = OntologyUseP07Fixture.prepared();
    ObjectNode valid = OntologyUseP07Fixture.positiveResponse(prepared);
    schemaPreflight(prepared, valid);
    OntologyUseValidationReport validReport = validate(prepared, valid);
    assertThat(metricsFor(validReport, OntologyUseP07Fixture.comparisonPath("UI_CURRENT")))
        .hasSize(2);

    ObjectNode wrongArity = valid.deepCopy();
    for (int index = 0; index < 2; index++) {
      ObjectNode measure = OntologyUseP07Fixture.measure(wrongArity, "UI_CURRENT", index);
      JsonNode binding = measure.path("sourceBinding").path("value");
      measure.set(
          "expression",
          OntologyUseP07Fixture.formula(index == 0 ? "SUBTRACT" : "DIVIDE", 1, binding));
    }
    schemaPreflight(prepared, wrongArity);
    OntologyUseValidationReport wrongArityReport = validate(prepared, wrongArity);
    assertNoMetrics(wrongArityReport, OntologyUseP07Fixture.comparisonPath("UI_CURRENT"));
    assertIssueFor(wrongArityReport, "measures");
  }

  @Test
  void confirmedCallsNeedActualCallPairsAndCandidatesAreNotConfirmedByAddress() {
    PreparedOntologyUseRequest prepared = OntologyUseP07Fixture.prepared();
    ObjectNode candidate = OntologyUseP07Fixture.positiveResponse(prepared);
    ObjectNode candidateMeasure = OntologyUseP07Fixture.measure(candidate, "UI_CURRENT", 0);
    candidateMeasure.put("callState", "CANDIDATE");
    candidateMeasure.set(
        "callRef",
        OntologyUseP07Fixture.resolvedRef(
            OntologyUseP07Fixture.actualPriorRef(prepared, "calls")));
    schemaPreflight(prepared, candidate);
    OntologyUseValidationReport candidateReport = validate(prepared, candidate);
    assertThat(candidateReport.response().orElseThrow().toJson()
            .at("/quantityFamilies/UI_CURRENT/measures/0/callState").asText())
        .isEqualTo("CANDIDATE");

    ObjectNode confirmed = OntologyUseP07Fixture.positiveResponse(prepared);
    ObjectNode confirmedMeasure = OntologyUseP07Fixture.measure(confirmed, "UI_CURRENT", 0);
    confirmedMeasure.put("callState", "CONFIRMED_DIRECT");
    confirmedMeasure.set(
        "callRef",
        OntologyUseP07Fixture.resolvedRef(
            OntologyUseP07Fixture.actualPriorRef(prepared, "calls")));
    confirmedMeasure.set(
        "sourceQueryRef",
        OntologyUseP07Fixture.resolvedRef(
            OntologyUseP07Fixture.actualPriorRef(prepared, "queryResults")));
    schemaPreflight(prepared, confirmed);
    OntologyUseValidationReport confirmedReport = validate(prepared, confirmed);
    assertIssueFor(confirmedReport, "callState");
  }

  @Test
  void valueStagesStayBoundToTheirMeasureContextAndInvalidSummaryIsRetainedNotCompleted() {
    PreparedOntologyUseRequest prepared = OntologyUseP07Fixture.prepared();
    ObjectNode raw = OntologyUseP07Fixture.positiveResponse(prepared);
    String task = prepared.packet().task().taskRef();
    ObjectNode measure = OntologyUseP07Fixture.measure(raw, "UI_CURRENT", 0);
    ArrayNode stages = measure.withArray("valueStages");
    ObjectNode first = (ObjectNode) stages.get(0);
    ObjectNode override = first.deepCopy();
    override.put("stage", "OVERRIDE");
    ObjectNode formBinding = J.objectNode();
    formBinding.put("kind", "OBJECT_FIELD");
    formBinding.put("expression", "form.amount");
    String actualSourceRef =
        measure.path("sourceBinding").path("value").path("context").path("sourceRef").asText();
    String wrongSourceRef = "";
    for (JsonNode sourceUnit : prepared.packet().input().path("sourceUnits")) {
      String candidate = sourceUnit.path("unitRef").asText();
      if (!candidate.isBlank() && !actualSourceRef.equals(candidate)) {
        wrongSourceRef = candidate;
        break;
      }
    }
    assertThat(wrongSourceRef).isNotBlank().isNotEqualTo(actualSourceRef);
    formBinding.set(
        "context", J.objectNode().put("sourceRef", wrongSourceRef).put("scopeExpression", "form"));
    override.set("binding", formBinding);
    override.set(
        "executionContext",
        J.objectNode().put("sourceRef", actualSourceRef).put("scopeExpression", "form"));
    override.set("assignment", OntologyUseP07Fixture.formula("IDENTITY", 1, formBinding));
    stages.add(override);
    first.withArray("overwrittenBy").add(
        new OntologyRecordRef(
                task,
                "valueStages",
                "/quantityFamilies/UI_CURRENT/measures/0/valueStages/1")
            .toJson());
    measure
        .with("valueSummary")
        .withArray("stageRefs")
        .add(
            new OntologyRecordRef(
                    task,
                    "valueStages",
                    "/quantityFamilies/UI_CURRENT/measures/0/valueStages/1")
                .toJson());
    schemaPreflight(prepared, raw);
    OntologyUseValidationReport report = validate(prepared, raw);
    assertThat(report.response().orElseThrow().toJson()).isEqualTo(raw);
    assertThat(report.response().orElseThrow().toJson()
            .at("/quantityFamilies/UI_CURRENT/measures/0/valueStages")).hasSize(2);
    assertIssueFor(report, "overwrittenBy");
    assertIssueFor(report, "executionContext");

    ObjectNode wrongSummary = OntologyUseP07Fixture.positiveResponse(prepared);
    ObjectNode summary =
        OntologyUseP07Fixture.measure(wrongSummary, "UI_CURRENT", 0).with("valueSummary");
    summary.put("state", "COMPLETE");
    summary.withArray("stageRefs").removeAll();
    summary.withArray("stageRefs").add(
        new OntologyRecordRef(
                task,
                "valueStages",
                "/quantityFamilies/UI_CURRENT/measures/0/valueStages/99")
            .toJson());
    schemaPreflight(prepared, wrongSummary);
    OntologyUseValidationReport wrongSummaryReport = validate(prepared, wrongSummary);
    assertThat(wrongSummaryReport.response().orElseThrow().toJson()).isEqualTo(wrongSummary);
    assertThat(wrongSummaryReport.validReferences())
        .noneMatch(
            reference ->
                reference.path().equals("/quantityFamilies/UI_CURRENT/measures/0/valueSummary"));
    assertIssueFor(wrongSummaryReport, "valueSummary");
  }

  @Test
  void businessBindingValueStageOverwriteUsesNumericArrayOrder() {
    PreparedOntologyUseRequest prepared = OntologyUseP07Fixture.prepared();
    ObjectNode base = OntologyUseP07Fixture.positiveResponse(prepared);
    addElevenValueStages(base, "UI_CURRENT", 0);
    assertValidBusinessValueStageBase(prepared, base);

    ObjectNode forward = base.deepCopy();
    String forwardStagePath = businessValueStagePath("UI_CURRENT", 0, 2);
    setOverwrittenBy(
        forward,
        "UI_CURRENT",
        0,
        2,
        businessValueStageRef(prepared, "UI_CURRENT", 0, 10));
    schemaPreflight(prepared, forward);
    OntologyUseValidationReport forwardReport = validate(prepared, forward);
    assertThat(forwardReport.validReferences())
        .contains(businessValueStageRef(prepared, "UI_CURRENT", 0, 2));
    assertThat(forwardReport.issues())
        .noneMatch(
            issue ->
                "ONTOLOGY_VALUE_STAGE_OVERWRITE_INVALID".equals(issue.code())
                    && (issue.targetRef().equals(forwardStagePath + "/overwrittenBy")
                        || issue.targetRef().equals(forwardStagePath)));
    assertRetainsPartialUnresolvedValueStageBoundary(
        forwardReport, forward, "UI_CURRENT", 0, 2);

    ObjectNode reverse = base.deepCopy();
    String reverseStagePath = businessValueStagePath("UI_CURRENT", 0, 10);
    setOverwrittenBy(
        reverse,
        "UI_CURRENT",
        0,
        10,
        businessValueStageRef(prepared, "UI_CURRENT", 0, 2));
    schemaPreflight(prepared, reverse);
    OntologyUseValidationReport reverseReport = validate(prepared, reverse);
    assertThat(reverseReport.validReferences())
        .doesNotContain(businessValueStageRef(prepared, "UI_CURRENT", 0, 10));
    assertThat(reverseReport.issues())
        .anySatisfy(
            issue -> {
              assertThat(issue.code()).isEqualTo("ONTOLOGY_VALUE_STAGE_OVERWRITE_INVALID");
              assertThat(issue.targetRef()).isEqualTo(reverseStagePath + "/overwrittenBy");
            });
    assertRetainsPartialUnresolvedValueStageBoundary(
        reverseReport, reverse, "UI_CURRENT", 0, 10);
  }

  @Test
  void businessBindingValueStageOverwriteRejectsActualCrossMeasureTarget() {
    PreparedOntologyUseRequest prepared = OntologyUseP07Fixture.prepared();
    ObjectNode raw = OntologyUseP07Fixture.positiveResponse(prepared);
    addElevenValueStages(raw, "UI_CURRENT", 0);
    assertValidBusinessValueStageBase(prepared, raw);
    ObjectNode sourceStage =
        (ObjectNode) OntologyUseP07Fixture.measure(raw, "UI_CURRENT", 0)
            .path("valueStages")
            .path(2);
    ObjectNode otherMeasureStage =
        (ObjectNode) OntologyUseP07Fixture.measure(raw, "UI_CURRENT", 1)
            .path("valueStages")
            .path(0);
    otherMeasureStage.set("binding", sourceStage.path("binding").deepCopy());
    otherMeasureStage.set(
        "executionContext", sourceStage.path("executionContext").deepCopy());
    setOverwrittenBy(
        raw,
        "UI_CURRENT",
        0,
        2,
        businessValueStageRef(prepared, "UI_CURRENT", 1, 0));

    schemaPreflight(prepared, raw);
    OntologyUseValidationReport report = validate(prepared, raw);
    assertThat(report.validReferences())
        .doesNotContain(businessValueStageRef(prepared, "UI_CURRENT", 0, 2));
    assertThat(report.issues())
        .anySatisfy(
            issue -> {
              assertThat(issue.code()).isEqualTo("ONTOLOGY_VALUE_STAGE_OVERWRITE_INVALID");
              assertThat(issue.targetRef())
                  .isEqualTo(businessValueStagePath("UI_CURRENT", 0, 2) + "/overwrittenBy");
            });
    assertThat(report.response().orElseThrow().toJson()).isEqualTo(raw);
  }

  @Test
  void businessBindingValueStageOverwriteRejectsMismatchedBindingOnLaterStage() {
    PreparedOntologyUseRequest prepared = OntologyUseP07Fixture.prepared();
    ObjectNode raw = OntologyUseP07Fixture.positiveResponse(prepared);
    addElevenValueStages(raw, "UI_CURRENT", 0);
    assertValidBusinessValueStageBase(prepared, raw);
    ObjectNode later =
        (ObjectNode) OntologyUseP07Fixture.measure(raw, "UI_CURRENT", 0)
            .path("valueStages")
            .path(10);
    later.with("binding").put("expression", "different-binding");
    setOverwrittenBy(
        raw,
        "UI_CURRENT",
        0,
        2,
        businessValueStageRef(prepared, "UI_CURRENT", 0, 10));

    schemaPreflight(prepared, raw);
    OntologyUseValidationReport report = validate(prepared, raw);
    assertThat(report.validReferences())
        .doesNotContain(businessValueStageRef(prepared, "UI_CURRENT", 0, 2));
    assertThat(report.issues())
        .anySatisfy(
            issue -> {
              assertThat(issue.code()).isEqualTo("ONTOLOGY_VALUE_STAGE_OVERWRITE_INVALID");
              assertThat(issue.targetRef())
                  .isEqualTo(businessValueStagePath("UI_CURRENT", 0, 2) + "/overwrittenBy");
            });
    assertThat(report.response().orElseThrow().toJson()).isEqualTo(raw);
  }

  @Test
  void fullAlgorithmWithUnverifiedCoverageIsNotCompleteAndPartialRuleRemainsReviewable() {
    PreparedOntologyUseRequest prepared = OntologyUseP07Fixture.prepared();
    ObjectNode full = OntologyUseP07Fixture.positiveResponse(prepared);
    full.withArray("stateEffects")
        .add(
            OntologyUseP07Fixture.stateEffect(
                prepared,
                "FULL_ALGORITHM",
                OntologyUseP07Fixture.unresolvedRef("program coverage is not verified"),
                List.of()));
    schemaPreflight(prepared, full);
    OntologyUseValidationReport fullReport = validate(prepared, full);
    assertIssueFor(fullReport, "stateEffects");
    assertThat(fullReport.toJson().toString()).doesNotContain("FULL_ALGORITHM_COMPLETE");

    ObjectNode partial = OntologyUseP07Fixture.positiveResponse(prepared);
    partial
        .withArray("stateEffects")
        .add(
            OntologyUseP07Fixture.stateEffect(
                prepared,
                "PARTIAL_RULE",
                OntologyUseP07Fixture.unresolvedRef("full algorithm remains unverified"),
                List.of(OntologyUseP07Fixture.actualPriorRecord(prepared, "branches"))));
    schemaPreflight(prepared, partial);
    OntologyUseValidationReport partialReport = validate(prepared, partial);
    assertThat(partialReport.response()).isPresent();
    assertThat(partialReport.response().orElseThrow().toJson()
            .at("/stateEffects/0/scope").asText())
        .isEqualTo("PARTIAL_RULE");
    assertThat(partialReport.validReferences())
        .contains(
            new OntologyRecordRef(
                prepared.packet().task().taskRef(), "stateEffects", "/stateEffects/0"));
  }

  private static OntologyUseValidationReport validate(
      PreparedOntologyUseRequest prepared, ObjectNode response) {
    return VALIDATOR.validate(prepared, bytes(response));
  }

  private static void schemaPreflight(
      PreparedOntologyUseRequest prepared, ObjectNode response) {
    assertThatCode(() -> OntologyUseResponse.parse(bytes(response), prepared.schema()))
        .doesNotThrowAnyException();
  }

  private static ImmutableBytes bytes(ObjectNode response) {
    return ImmutableBytes.copyOf(response.toString().getBytes(StandardCharsets.UTF_8));
  }

  private static List<String> rootComparisonPaths(ObjectNode response) {
    List<String> result = new ArrayList<>();
    for (JsonNode reference : response.path("comparisons")) result.add(reference.path("path").asText());
    return result;
  }

  private static List<JsonNode> metricsFor(OntologyUseValidationReport report, String comparisonPath) {
    List<JsonNode> result = new ArrayList<>();
    for (JsonNode metric : report.toJson().path("derivedOntology").path("metrics")) {
      if (comparisonPath.equals(metric.path("comparisonRef").path("path").asText())) result.add(metric);
    }
    return result;
  }

  private static List<String> measureRefPaths(JsonNode refs) {
    List<String> result = new ArrayList<>();
    for (JsonNode reference : refs) result.add(reference.path("path").asText());
    return result;
  }

  private static void assertNoMetrics(OntologyUseValidationReport report, String comparisonPath) {
    assertThat(metricsFor(report, comparisonPath)).isEmpty();
  }

  private static void assertProgramMetricOwners(
      String variant, String firstOwnerSlot, String secondOwnerSlot) {
    PreparedOntologyUseRequest prepared = OntologyUseP07Fixture.prepared(variant);
    ObjectNode raw = OntologyUseP07Fixture.positiveResponse(prepared, false);
    OntologyUseP07Fixture.measure(raw, "UI_CURRENT", 0).put("ownerSlot", firstOwnerSlot);
    OntologyUseP07Fixture.measure(raw, "UI_CURRENT", 1).put("ownerSlot", secondOwnerSlot);
    schemaPreflight(prepared, raw);

    List<JsonNode> metrics =
        metricsFor(validate(prepared, raw), OntologyUseP07Fixture.comparisonPath("UI_CURRENT"));
    assertThat(metrics).hasSize(2);
    assertThat(metrics)
        .allSatisfy(
            metric -> {
              String operator = metric.path("operator").asText();
              List<ObjectNode> expectedOwners =
                  "SUBTRACT".equals(operator)
                      ? List.of(
                          entityCatalogRef(prepared, "entity-1").toJson(),
                          entityCatalogRef(prepared, "entity-2").toJson())
                      : List.of(
                          entityCatalogRef(prepared, "entity-2").toJson(),
                          entityCatalogRef(prepared, "entity-1").toJson());
              assertThat(metric.path("ownerRefs")).containsExactlyElementsOf(expectedOwners);
            });
  }

  private static void addElevenValueStages(
      ObjectNode response, String family, int measureIndex) {
    ArrayNode stages =
        OntologyUseP07Fixture.measure(response, family, measureIndex).withArray("valueStages");
    ObjectNode template = (ObjectNode) stages.get(0);
    for (int index = stages.size(); index < 11; index++) {
      ObjectNode stage = template.deepCopy();
      stage.withArray("overwrittenBy").removeAll();
      stages.add(stage);
    }
  }

  private static void setOverwrittenBy(
      ObjectNode response,
      String family,
      int measureIndex,
      int stageIndex,
      OntologyRecordRef target) {
    ObjectNode stage =
        (ObjectNode)
            OntologyUseP07Fixture.measure(response, family, measureIndex)
                .withArray("valueStages")
                .get(stageIndex);
    stage.withArray("overwrittenBy").removeAll().add(target.toJson());
  }

  private static void assertValidBusinessValueStageBase(
      PreparedOntologyUseRequest prepared, ObjectNode response) {
    schemaPreflight(prepared, response);
    OntologyUseValidationReport report = validate(prepared, response);
    assertThat(report.response()).isPresent();
    assertThat(report.validReferences())
        .contains(
            businessValueStageRef(prepared, "UI_CURRENT", 0, 0),
            businessValueSummaryRef(prepared, "UI_CURRENT", 0));
    assertRetainsPartialUnresolvedValueStageBoundary(report, response, "UI_CURRENT", 0, 0);
  }

  private static void assertRetainsPartialUnresolvedValueStageBoundary(
      OntologyUseValidationReport report,
      ObjectNode response,
      String family,
      int measureIndex,
      int stageIndex) {
    assertThat(report.response().orElseThrow().toJson()).isEqualTo(response);
    assertThat(
            response
                .at(
                    OntologyUseP07Fixture.measurePath(family, measureIndex)
                        + "/valueSummary/state")
                .asText())
        .isEqualTo("PARTIAL");
    assertThat(
            response
                .at(businessValueStagePath(family, measureIndex, stageIndex) + "/guard/state")
                .asText())
        .isEqualTo("UNRESOLVED");
  }

  private static OntologyRecordRef businessValueStageRef(
      PreparedOntologyUseRequest prepared, String family, int measureIndex, int stageIndex) {
    return new OntologyRecordRef(
        prepared.packet().task().taskRef(),
        "valueStages",
        businessValueStagePath(family, measureIndex, stageIndex));
  }

  private static OntologyRecordRef businessValueSummaryRef(
      PreparedOntologyUseRequest prepared, String family, int measureIndex) {
    return new OntologyRecordRef(
        prepared.packet().task().taskRef(),
        "valueSummaries",
        OntologyUseP07Fixture.measurePath(family, measureIndex) + "/valueSummary");
  }

  private static String businessValueStagePath(
      String family, int measureIndex, int stageIndex) {
    return OntologyUseP07Fixture.measurePath(family, measureIndex)
        + "/valueStages/"
        + stageIndex;
  }

  private static OntologyRecordRef entityCatalogRef(
      PreparedOntologyUseRequest prepared, String key) {
    JsonNode value = prepared.packet().input().path("entityCatalog").path(key);
    assertThat(value).as("prepared entity catalog entry %s", key).isNotNull();
    return new OntologyRecordRef(
        value.path("taskRef").asText(),
        value.path("category").asText(),
        value.path("path").asText());
  }

  private static void assertIssueFor(OntologyUseValidationReport report, String token) {
    assertThat(report.issues())
        .anySatisfy(issue -> assertThat(issue.targetRef()).contains(token));
  }

  private static ObjectNode knownValue(String value) {
    return J.objectNode().put("state", "KNOWN").put("value", value).putNull("reason");
  }

  private static ObjectNode notApplicable() {
    return OntologyUseP07Fixture.notApplicableRef("no existing formula in proposal");
  }

  private static void addCurrentHandlingAlternative(ObjectNode response) {
    ObjectNode family = (ObjectNode) response.path("quantityFamilies").path("UI_CURRENT");
    ObjectNode alternative = ((ObjectNode) family.path("measures").path(0)).deepCopy();
    alternative.set("role", knownValue("currentHandling"));
    family.withArray("measures").add(alternative);
  }
}
