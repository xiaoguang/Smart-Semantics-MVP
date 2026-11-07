package org.sourceanalysis.app.analysis.interpretation.ontology;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.node.ObjectNode;
import java.util.List;
import org.junit.jupiter.api.Test;

class OntologyT07ValidationTest {
  @Test
  void expressionArityAndOrderedInputsAreValidated() {
    OntologyValidationFixture.PreparedCase c = OntologyValidationFixture.preparedCase();
    ObjectNode arity = OntologyValidationFixture.quantityResponse(c);
    ObjectNode formula =
        (ObjectNode) arity.with("ontology").withArray("measures").get(0).get("expression");
    formula.put("operator", "DIVIDE");
    formula.withArray("operands").remove(1);
    ObjectNode order = OntologyValidationFixture.quantityResponse(c);
    ((ObjectNode) order.with("ontology").withArray("measures").get(0))
        .withArray("directInputBindings")
        .removeAll()
        .add("bind-requested")
        .add("bind-available");

    OntologyValidationFixture.assertCode(
        OntologyValidationFixture.validate(c, arity), "ONTOLOGY_EXPRESSION_ARITY");
    OntologyValidationFixture.assertCode(
        OntologyValidationFixture.validate(c, order), "ONTOLOGY_QUANTITY_INPUT_MISMATCH");
  }

  @Test
  void sourceBindingReferencesAndSelfInputsAreDisjoint() {
    OntologyValidationFixture.PreparedCase c = OntologyValidationFixture.preparedCase();
    ObjectNode missing = OntologyValidationFixture.quantityResponse(c);
    ((ObjectNode) missing.with("ontology").withArray("measures").get(0))
        .withArray("sourceBindingRefs")
        .set(0, com.fasterxml.jackson.databind.node.TextNode.valueOf("missing-binding"));
    ObjectNode overlap = OntologyValidationFixture.quantityResponse(c);
    ((ObjectNode) overlap.with("ontology").withArray("measures").get(0))
        .withArray("selfBindingRefs")
        .add("bind-available");

    OntologyValidationFixture.assertCode(
        OntologyValidationFixture.validate(c, missing), "ONTOLOGY_REFERENCE_INVALID");
    OntologyValidationFixture.assertCode(
        OntologyValidationFixture.validate(c, overlap), "ONTOLOGY_QUANTITY_INPUT_MISMATCH");
  }

  @Test
  void ExpressionOperandsMustMatchExplicitInputBindings() {
    OntologyValidationFixture.PreparedCase c = OntologyValidationFixture.preparedCase();
    ObjectNode response = OntologyValidationFixture.quantityResponse(c);
    ObjectNode firstOperand =
        (ObjectNode)
            ((ObjectNode) response.with("ontology").withArray("measures").get(0))
                .with("expression")
                .withArray("operands")
                .get(0);
    firstOperand.put("bindingRef", "bind-requested");

    OntologyValidationFixture.assertCode(
        OntologyValidationFixture.validate(c, response), "ONTOLOGY_QUANTITY_INPUT_MISMATCH");
  }

  @Test
  void QuantityComparisonsUseMeasuresAndClosedProposedMetrics() {
    OntologyValidationFixture.PreparedCase c = OntologyValidationFixture.preparedCase();
    ObjectNode response = OntologyValidationFixture.quantityResponse(c);
    OntologyValidationFixture.addBinding(response, c, "bind-other", "other", "LOCAL", "LOCAL");
    OntologyValidationFixture.addMeasure(
        response,
        "measure-other",
        OntologyValidationFixture.expression(
            "ADD",
            OntologyValidationFixture.bindingOperand("bind-other"),
            OntologyValidationFixture.bindingOperand("bind-other")),
        List.of("bind-other"),
        List.of("bind-other"),
        List.of(),
        OntologyValidationFixture.first(c.packet().useRefs()));
    ObjectNode otherStage = ((ObjectNode) response.path("valueStages").get(0)).deepCopy();
    otherStage.put("localId", "stage-other").put("bindingRef", "bind-other");
    response.withArray("valueStages").add(otherStage);
    ((ObjectNode) response.with("ontology").withArray("measures").get(1))
        .withArray("stageRefs")
        .removeAll()
        .add("stage-other");
    ObjectNode otherSummary = response.withArray("valueSummaries").addObject();
    otherSummary
        .put("quantityRef", "measure-other")
        .put("staticStatus", "PARTIAL")
        .put("summary", "Other quantity awaits full value review");
    otherSummary.putArray("sourceFactRefs").add("fact-body");
    otherSummary.putArray("stageRefs").add("stage-other");
    otherSummary.putArray("staticGaps").add("other value stages are not separately evidenced");
    otherSummary.putArray("runtimeUnknowns");
    OntologyValidationFixture.addQuantityComparison(response);
    assertThat(OntologyValidationFixture.validate(c, response).contractComplete()).isTrue();

    ObjectNode wrongSide = response.deepCopy();
    ((ObjectNode) wrongSide.withArray("quantityComparisons").get(0))
        .put("leftQuantityRef", "bind-other");
    OntologyValidationFixture.assertCode(
        OntologyValidationFixture.validate(c, wrongSide), "ONTOLOGY_QUANTITY_COMPARISON");
  }

  @Test
  void ProposedComparisonMetricsMustExistAndUseMatchingOrderedMeasures() {
    OntologyValidationFixture.PreparedCase c = OntologyValidationFixture.preparedCase();
    ObjectNode response = OntologyValidationFixture.quantityResponse(c);
    OntologyValidationFixture.addBinding(response, c, "bind-other", "other", "LOCAL", "LOCAL");
    OntologyValidationFixture.addMeasure(
        response,
        "measure-other",
        OntologyValidationFixture.expression(
            "ADD",
            OntologyValidationFixture.bindingOperand("bind-other"),
            OntologyValidationFixture.bindingOperand("bind-other")),
        List.of("bind-other"),
        List.of("bind-other"),
        List.of(),
        OntologyValidationFixture.first(c.packet().useRefs()));
    ObjectNode otherStage = ((ObjectNode) response.path("valueStages").get(0)).deepCopy();
    otherStage.put("localId", "stage-other").put("bindingRef", "bind-other");
    response.withArray("valueStages").add(otherStage);
    ((ObjectNode) response.with("ontology").withArray("measures").get(1))
        .withArray("stageRefs")
        .removeAll()
        .add("stage-other");
    ObjectNode otherSummary = response.withArray("valueSummaries").addObject();
    otherSummary
        .put("quantityRef", "measure-other")
        .put("staticStatus", "PARTIAL")
        .put("summary", "Other quantity awaits full value review");
    otherSummary.putArray("sourceFactRefs").add("fact-body");
    otherSummary.putArray("stageRefs").add("stage-other");
    otherSummary.putArray("staticGaps").add("other value stages are not separately evidenced");
    otherSummary.putArray("runtimeUnknowns");
    OntologyValidationFixture.addQuantityComparison(response);
    ((ObjectNode) response.withArray("quantityComparisons").get(0))
        .with("difference")
        .put("metricRef", "metric-missing");

    OntologyValidationFixture.assertCode(
        OntologyValidationFixture.validate(c, response), "ONTOLOGY_REFERENCE_INVALID");
  }

  @Test
  void EveryMeasureHasExactlyOneValueSummary() {
    OntologyValidationFixture.PreparedCase c = OntologyValidationFixture.preparedCase();
    ObjectNode response = OntologyValidationFixture.quantityResponse(c);
    response
        .withArray("valueSummaries")
        .add(response.withArray("valueSummaries").get(0).deepCopy());

    OntologyValidationFixture.assertCode(
        OntologyValidationFixture.validate(c, response), "ONTOLOGY_VALUE_SUMMARY_COVERAGE");
  }

  @Test
  void StageIdsAreClosedAndStageOwnerUsesMatch() {
    OntologyValidationFixture.PreparedCase c = OntologyValidationFixture.preparedCase();
    ObjectNode missingBinding = OntologyValidationFixture.quantityResponse(c);
    ((ObjectNode) missingBinding.withArray("valueStages").get(0))
        .put("bindingRef", "missing-binding");
    ObjectNode wrongUse = OntologyValidationFixture.quantityResponse(c);
    String secondUse = c.packet().useRefs().stream().skip(1).findFirst().orElseThrow();
    ((ObjectNode) wrongUse.withArray("valueStages").get(0)).put("useRef", secondUse);

    OntologyValidationFixture.assertCode(
        OntologyValidationFixture.validate(c, missingBinding), "ONTOLOGY_REFERENCE_INVALID");
    OntologyValidationFixture.assertCode(
        OntologyValidationFixture.validate(c, wrongUse), "ONTOLOGY_VALUE_STAGE_SCOPE");
  }

  @Test
  void DistinctFormAndLocalBindingsMayShareTheSameExpressionText() {
    OntologyValidationFixture.PreparedCase c = OntologyValidationFixture.preparedCase();
    ObjectNode response = OntologyValidationFixture.quantityResponse(c);
    OntologyValidationFixture.addBinding(
        response, c, "form-amount", "amount", "FORM", "FORM_FIELD");
    OntologyValidationFixture.addBinding(response, c, "local-amount", "amount", "LOCAL", "LOCAL");
    ObjectNode measure = (ObjectNode) response.with("ontology").withArray("measures").get(0);
    measure.withArray("sourceBindingRefs").removeAll().add("form-amount").add("local-amount");
    measure.withArray("directInputBindings").removeAll().add("form-amount").add("local-amount");
    measure.set(
        "expression",
        OntologyValidationFixture.expression(
            "ADD",
            OntologyValidationFixture.bindingOperand("form-amount"),
            OntologyValidationFixture.bindingOperand("local-amount")));

    assertThat(OntologyValidationFixture.validate(c, response).contractComplete()).isTrue();
  }

  @Test
  void GuardReferencesAndSameContextOrderingMustBeSupported() {
    OntologyValidationFixture.PreparedCase c = OntologyValidationFixture.preparedCase();
    String first = OntologyValidationFixture.locations(c).get(0);
    String second = OntologyValidationFixture.locations(c).get(1);
    ObjectNode response = OntologyValidationFixture.validResponse(c);
    OntologyValidationFixture.addOrderingClaim(
        response,
        first,
        second,
        "SEQUENCE_WITHIN_GUARD",
        "condition-missing",
        "inventory.Reservation#reserve",
        null);

    OntologyValidationFixture.assertCode(
        OntologyValidationFixture.validate(c, response), "ONTOLOGY_ORDERING_INVALID");
  }

  @Test
  void BranchAlternativesCannotAlsoPromoteAnUnconditionalSequence() {
    OntologyValidationFixture.PreparedCase c = OntologyValidationFixture.preparedCase();
    String first = OntologyValidationFixture.locations(c).get(0);
    String second = OntologyValidationFixture.locations(c).get(1);
    ObjectNode response = OntologyValidationFixture.validResponse(c);
    OntologyValidationFixture.addOrderingClaim(
        response, first, second, "BRANCH_ALTERNATIVE", null, "inventory.Reservation#reserve", null);
    OntologyValidationFixture.addOrderingClaim(
        response,
        first,
        second,
        "SEQUENCE_WITHIN_GUARD",
        null,
        "inventory.Reservation#reserve",
        null);

    OntologyValidationFixture.assertCode(
        OntologyValidationFixture.validate(c, response), "ONTOLOGY_ORDERING_INVALID");
  }

  @Test
  void AsyncSchedulingDoesNotProveCallbackCompletionOrder() {
    OntologyValidationFixture.PreparedCase c = OntologyValidationFixture.preparedCase();
    String first = OntologyValidationFixture.locations(c).get(0);
    String second = OntologyValidationFixture.locations(c).get(1);
    ObjectNode response = OntologyValidationFixture.validResponse(c);
    OntologyValidationFixture.addOrderingClaim(
        response, second, first, "ASYNC_SCHEDULES", null, "callback", null);

    OntologyValidationFixture.assertCode(
        OntologyValidationFixture.validate(c, response), "ONTOLOGY_ORDERING_INVALID");
  }

  @Test
  void LoopCarriedClaimsRequireAnIterationBoundary() {
    OntologyValidationFixture.PreparedCase c = OntologyValidationFixture.preparedCase();
    String first = OntologyValidationFixture.locations(c).get(0);
    String second = OntologyValidationFixture.locations(c).get(1);
    ObjectNode response = OntologyValidationFixture.validResponse(c);
    OntologyValidationFixture.addOrderingClaim(
        response, first, second, "LOOP_CARRIED", null, "inventory.Reservation#reserve", null);

    OntologyValidationFixture.assertCode(
        OntologyValidationFixture.validate(c, response), "ONTOLOGY_ORDERING_INVALID");
  }

  @Test
  void CrossContextCyclesAreNotProvedByAnAcyclicLocalGraph() {
    OntologyValidationFixture.PreparedCase c = OntologyValidationFixture.preparedCase();
    String first = OntologyValidationFixture.locations(c).get(0);
    String second = OntologyValidationFixture.locations(c).get(1);
    ObjectNode response = OntologyValidationFixture.validResponse(c);
    OntologyValidationFixture.addOrderingClaim(
        response,
        first,
        second,
        "SEQUENCE_WITHIN_GUARD",
        null,
        "inventory.Reservation#reserve",
        null);
    OntologyValidationFixture.addOrderingClaim(
        response, second, first, "SEQUENCE_WITHIN_GUARD", null, "reservation-callback", null);

    OntologyValidationFixture.assertCode(
        OntologyValidationFixture.validate(c, response), "ONTOLOGY_ORDERING_INVALID");
  }

  @Test
  void UnsupportedNavigationProducesAControlSupportDiagnosticInsteadOfComplete() {
    OntologyValidationFixture.PreparedCase c = OntologyValidationFixture.preparedCase();
    String first = OntologyValidationFixture.locations(c).get(0);
    String second = OntologyValidationFixture.locations(c).get(1);
    ObjectNode response = OntologyValidationFixture.validResponse(c);
    OntologyValidationFixture.addOrderingClaim(
        response, first, second, "SEQUENCE_WITHIN_GUARD", null, "unsupported-saved-context", null);

    OntologyValidationReport report = OntologyValidationFixture.validate(c, response);
    assertThat(report.contractComplete()).isFalse();
    OntologyValidationFixture.assertCode(report, "CONTROL_SUPPORT_INSUFFICIENT");
  }
}
