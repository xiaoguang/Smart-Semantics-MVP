package org.sourceanalysis.app.analysis.knowledge;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.sourceanalysis.app.artifact.CanonicalJsonCodec;

/** Neutral combined repair-contract tests; no business answer or source authority is issued here. */
class OntologyNativeLocalCallStateSourceOperandRepairTest {
  private static final JsonNodeFactory N = JsonNodeFactory.instance;
  private static final CanonicalJsonCodec CANONICAL = new CanonicalJsonCodec();
  private static final ObjectMapper JSON = new ObjectMapper();
  private static final String POLICY =
      "ontology-native-record-repair-with-local-call-state-and-source-operand";
  private static final String RECORD_PATH =
      "/bindingResults/binding-1/quantityFamilies/UI_CURRENT/measures/2";
  private static final String OPERAND_PATH = "/expression/operands/1";
  private static final List<String> CALL_STATES =
      List.of("NOT_APPLICABLE", "CANDIDATE", "UNRESOLVED");

  @Test
  void policyCombinesOnlyLocalCallStateAndTheOneIssueLocatedMeasureOperand() {
    Fixture fixture = fixture();
    ObjectNode before = fixture.before();
    ObjectNode wire = fixture.policy();

    assertThat(before.path("family").path("state").asText()).isEqualTo("KNOWN");
    assertThat(before.path("family").path("value").asText()).isEqualTo("UI_CURRENT");
    assertThat(before.path("callState").asText()).isEqualTo("CONFIRMED_DIRECT");
    assertThat(before.at(OPERAND_PATH + "/kind").asText()).isEqualTo("MEASURE");
    assertThat(before.at(OPERAND_PATH + "/ref/path").asText()).isEqualTo("/ontology/measures/99");
    assertThat(before.at("/expression/operands")).hasSize(2);
    assertThat(wire.path("operandCandidates")).hasSize(1);
    assertThat(wire.at("/operandCandidates/0/recordRef").asText()).isEqualTo("measure:quantity");
    assertThat(textArray(wire.path("allowedFieldPaths")))
        .containsExactly("/callState", OPERAND_PATH);

    var target = OntologyRecordCorrectionPolicy.reopenNativeRepair(wire);
    for (String callState : CALL_STATES) {
      ObjectNode changes = changes(callState, sourceExpression("unit_cost"));
      ObjectNode after = target.applyWithSources(before, changes, fixture.input());

      assertThat(after.path("callState").asText()).isEqualTo(callState);
      assertThat(after.at(OPERAND_PATH + "/kind").asText()).isEqualTo("LITERAL");
      assertThat(after.at(OPERAND_PATH + "/expression").asText()).isEqualTo("unit_cost");
      assertThat(after.at("/expression/operator")).isEqualTo(before.at("/expression/operator"));
      assertThat(after.at("/expression/operands")).hasSize(2);
      assertThat(after.at("/expression/operands/0")).isEqualTo(before.at("/expression/operands/0"));
      assertThat(after.path("valueSummary")).isEqualTo(before.path("valueSummary"));
      assertThat(before.path("callState").asText()).isEqualTo("CONFIRMED_DIRECT");
      assertThat(before.at(OPERAND_PATH + "/kind").asText()).isEqualTo("MEASURE");
    }

    for (JsonNode invalid : List.of(
        N.textNode("CONFIRMED_DIRECT"), N.textNode("CONFIRMED_INDIRECT"),
        N.textNode("candidate"), N.nullNode(), N.numberNode(1))) {
      ObjectNode bad = changes("CANDIDATE", sourceExpression("unit_cost"));
      bad.set("/callState", invalid);
      assertThatThrownBy(() -> target.applyWithSources(before, bad, fixture.input()))
          .as("callState replacement %s is outside the three-state menu", invalid)
          .isInstanceOf(IllegalArgumentException.class);
    }

    ObjectNode wrongSource = changes("CANDIDATE", sourceExpression("invented_measure"));
    assertThatThrownBy(() -> target.applyWithSources(before, wrongSource, fixture.input()))
        .as("the operand text must be fetched from the exact cited source unit")
        .isInstanceOf(IllegalArgumentException.class);

    ObjectNode extraOperator = changes("CANDIDATE", sourceExpression("unit_cost"));
    extraOperator.put("/expression/operator", "SUM");
    assertThatThrownBy(() -> target.applyWithSources(before, extraOperator, fixture.input()))
        .isInstanceOf(IllegalArgumentException.class);

    ObjectNode legacyCallState = wire.deepCopy()
        .put("schemaVersion", "ontology-native-record-repair-with-local-call-state");
    assertThatThrownBy(() -> OntologyRecordCorrectionPolicy.reopenNativeRepair(legacyCallState))
        .as("the call-state-only policy cannot acquire source-operand permission")
        .isInstanceOf(IllegalArgumentException.class);
    ObjectNode legacyExpression = wire.deepCopy()
        .put("schemaVersion", "ontology-native-record-repair-with-expression-and-known-issues");
    assertThatThrownBy(() -> OntologyRecordCorrectionPolicy.reopenNativeRepair(legacyExpression))
        .as("the previous source-operand policy cannot acquire call-state permission")
        .isInstanceOf(IllegalArgumentException.class);
  }

  @Test
  void correctSchemaAndCheckReadTheActualCombinedAfterimage() throws Exception {
    Fixture fixture = fixture();
    var correct = OntologyRefinementMaterial.prepareScopedLive(
        "CORRECT", fixture.input().deepCopy(), fixture.sourceMap().deepCopy());
    assertThat(correct.request().systemInstructions())
        .contains("核原文")
        .doesNotContain("核SQL");

    assertThat(correct.schema().at(
        "/properties/questionAnswers/properties/issue:one/properties/items/items/properties/statement/properties/changes/properties/~1callState/enum"))
        .isEqualTo(N.arrayNode()
            .add("NOT_APPLICABLE")
            .add("CANDIDATE")
            .add("UNRESOLVED"));
    JsonNode operandSchema = correct.schema().at(
        "/properties/questionAnswers/properties/issue:one/properties/items/items/properties/statement/properties/changes/properties/~1expression~1operands~11");
    assertThat(operandSchema.path("anyOf")).hasSize(2);
    assertThat(operandSchema.path("anyOf").findValuesAsText("const"))
        .contains("MEASURE", "SOURCE_EXPRESSION");
    assertThat(operandSchema.toString()).contains("measure:quantity");
    JsonNode unitSchema = operandSchema.at("/anyOf/1/properties/unitRef");
    var seen = new java.util.HashSet<String>();
    while (unitSchema.has("$ref")) {
      String ref = unitSchema.path("$ref").asText();
      assertThat(ref).startsWith("#/");
      assertThat(seen.add(ref)).isTrue();
      unitSchema = correct.schema().at(ref.substring(1));
    }
    assertThat(unitSchema.path("enum")).contains(N.textNode("unit:one"));
    assertThat(operandSchema.toString()).doesNotContain("measure:amount", "measure:foreign");

    ObjectNode proposal = proposal("repair:combined", "CANDIDATE", "unit_cost");
    OntologyRefinementMaterial.parseScopedLive(correct, CANONICAL.encodeCanonical(proposal));

    ObjectNode checkInput = fixture.input().deepCopy().put("taskRef", "check:combined");
    checkInput.remove(List.of("priorProposal", "errors", "lockedRecordRefs"));
    checkInput.set("actualProposal", proposal);
    checkInput.set("atoms", OntologyRefinementMaterial.scopedLiveAtoms(proposal));
    ObjectNode checkMap = fixture.sourceMap().deepCopy();
    ((ObjectNode) checkMap.path("scopedReadingTask"))
        .put("taskKey", "check:combined")
        .put("stage", "CHECK");

    var check = OntologyRefinementMaterial.prepareScopedLive("CHECK", checkInput, checkMap);
    ObjectNode sent = (ObjectNode) JSON.readTree(
        check.request().untrustedInputJson().copyToByteArray());
    JsonNode after = sent.at("/currentRecord/value");
    assertThat(after.path("callState").asText()).isEqualTo("CANDIDATE");
    assertThat(after.at(OPERAND_PATH + "/kind").asText()).isEqualTo("LITERAL");
    assertThat(after.at(OPERAND_PATH + "/expression").asText()).isEqualTo("unit_cost");
    assertThat(after.at("/expression/operator").asText()).isEqualTo("MULTIPLY");
    assertThat(after.at("/expression/operands")).hasSize(2);
    assertThat(after.at("/expression/operands/0"))
        .isEqualTo(fixture.before().at("/expression/operands/0"));
    assertThat(after.path("valueSummary")).isEqualTo(fixture.before().path("valueSummary"));
    assertThat(after.toString()).doesNotContain("SUM", "measure:99");

    ObjectNode unauthorized = proposal.deepCopy();
    ObjectNode changes = (ObjectNode) unauthorized.at(
        "/questionAnswers/issue:one/items/0/statement/changes");
    changes.put("/expression/operator", "SUM");
    assertThatThrownBy(() -> OntologyRefinementMaterial.parseScopedLive(
        correct, CANONICAL.encodeCanonical(unauthorized)))
        .as("the combined request does not authorize operator or arity changes")
        .isInstanceOf(IllegalArgumentException.class);

    ObjectNode wrongSource = checkInput.deepCopy();
    ObjectNode wrongProposal = proposal("repair:combined", "CANDIDATE", "not_in_source");
    wrongSource.set("actualProposal", wrongProposal);
    wrongSource.set("atoms", OntologyRefinementMaterial.scopedLiveAtoms(wrongProposal));
    assertThatThrownBy(() -> OntologyRefinementMaterial.prepareScopedLive(
        "CHECK", wrongSource, checkMap.deepCopy()))
        .as("CHECK must reapply the citation against the actual source body")
        .isInstanceOf(IllegalArgumentException.class);
  }

  @Test
  void opaqueExpressionHasNoSemanticSlotButStillRequiresDirectWholeRecordReview() throws Exception {
    Fixture fixture = fixture();
    ((ObjectNode) fixture.before().path("expression")).put("operator", "OTHER");
    rebindPreimage(fixture);
    fixture.sourceMap().put("nativeCurrentValidation", "record-specific-actual-use");

    CheckFixture prepared = prepareCheck(fixture);
    ObjectNode sent = prepared.sent();
    assertThat(sent.at("/currentRecord/value/expression/operator").asText()).isEqualTo("OTHER");
    assertThat(sent.at("/currentRecord/actualUseReadback/expression/state").asText())
        .isEqualTo("OPAQUE");
    assertThat(sent.at("/currentRecord/actualUseApplicability/directRecordReview").asText())
        .isEqualTo("REQUIRED");
    assertThat(textArray(sent.at("/currentRecord/actualUseApplicability/structuredPaths")))
        .doesNotContain("/expression");
    assertThat(prepared.check().schema().at("/properties/semanticChecks/properties/~1expression").isMissingNode())
        .isTrue();
    assertThat(prepared.check().input().path("knownIssues").findValuesAsText("issueRef"))
        .containsExactly("issue:missing", "issue:call-state");
    assertThat(sent.at("/currentRecord/value").path("valueSummary"))
        .isEqualTo(fixture.before().path("valueSummary"));

    ObjectNode completeNeutralReview = completeNeutralReview(prepared.check(), sent);
    ObjectNode parsedComplete = OntologyRefinementMaterial.parseScopedLive(
        prepared.check(), CANONICAL.encodeCanonical(completeNeutralReview));
    assertThat(OntologyRefinementMaterial.scopedLiveV2ReviewIssues(
        prepared.check(), parsedComplete)).isEmpty();

    ObjectNode needsSource = completeNeutralReview.deepCopy();
    ObjectNode whole = (ObjectNode) needsSource.path("recordReview");
    whole.put("decision", "NEEDS_SOURCE");
    whole.putArray("remainingIssues").addObject()
        .put("fieldPath", "/callState")
        .put("problemCode", "REFERENCE")
        .put("problem", "neutral call-state evidence remains open");
    ObjectNode parsedNeedsSource = OntologyRefinementMaterial.parseScopedLive(
        prepared.check(), CANONICAL.encodeCanonical(needsSource));
    assertThat(OntologyRefinementMaterial.scopedLiveV2ReviewIssues(
        prepared.check(), parsedNeedsSource).findValuesAsText("problem"))
        .contains("WHOLE_RECORD_NOT_ACCEPTED");

    ObjectNode openIssue = completeNeutralReview.deepCopy();
    ((ObjectNode) openIssue.at("/recordReview/knownIssueDispositions"))
        .put("issue:call-state", "OPEN");
    ObjectNode parsedOpenIssue = OntologyRefinementMaterial.parseScopedLive(
        prepared.check(), CANONICAL.encodeCanonical(openIssue));
    assertThat(OntologyRefinementMaterial.scopedLiveV2ReviewIssues(
        prepared.check(), parsedOpenIssue).findValuesAsText("problem"))
        .contains("KNOWN_RECORD_ISSUE_OPEN");

    ObjectNode unanswered = completeNeutralReview.deepCopy();
    ((ObjectNode) unanswered.path("unansweredRequirements"))
        .putArray("issue:one").addObject()
        .put("originalFragment", "neutral unresolved fragment")
        .put("explanation", "the question still needs an answer");
    ObjectNode parsedUnanswered = OntologyRefinementMaterial.parseScopedLive(
        prepared.check(), CANONICAL.encodeCanonical(unanswered));
    assertThat(OntologyRefinementMaterial.scopedLiveV2ReviewIssues(
        prepared.check(), parsedUnanswered))
        .as("an opaque root does not make an unanswered whole review acceptable")
        .isNotEmpty();
  }

  @Test
  void structuredExpressionRootRemainsARequiredSemanticCheckWhenItsChildIsOpaque()
      throws Exception {
    Fixture fixture = fixture();
    fixture.sourceMap().put("nativeCurrentValidation", "record-specific-actual-use");

    CheckFixture prepared = prepareCheck(fixture);
    ObjectNode sent = prepared.sent();
    assertThat(sent.at("/currentRecord/actualUseReadback/expression/state").asText())
        .isEqualTo("STRUCTURED");
    assertThat(sent.at("/currentRecord/actualUseReadback/expression/operands/0/usedExpression/state")
        .asText()).isEqualTo("OPAQUE");
    assertThat(textArray(sent.at("/currentRecord/actualUseApplicability/structuredPaths")))
        .contains("/expression");
    assertThat(prepared.check().schema()
        .at("/properties/semanticChecks/properties/~1expression").isObject())
        .isTrue();
  }

  @Test
  void previousExpressionPolicyRetainsItsExistingSourcePrompt() {
    ObjectNode prior = OntologyNativeMeasureExpressionRepairTest.fixture();
    var prepared = OntologyActualUseReadbackTest.prepare(prior);
    assertThat(prepared.request().systemInstructions())
        .contains("核SQL")
        .doesNotContain("核原文");
  }

  private static Fixture fixture() {
    ObjectNode f = OntologyNativeMeasureExpressionRepairTest.fixture();
    ObjectNode input = (ObjectNode) f.path("input");
    ObjectNode sourceMap = (ObjectNode) f.path("sourceMap");
    ObjectNode targetRow = (ObjectNode) input.at("/records/0");
    ObjectNode before = (ObjectNode) targetRow.path("value");
    ObjectNode wire = (ObjectNode) sourceMap.path("nativeRepairPolicy");

    String javascript = "function rowValue(quantity) { return quantity * unit_cost; }";
    ((ObjectNode) input.path("sourceUnits").get(0)).put("text", javascript);
    ((ObjectNode) wire.path("citationUnits").get(0)).put("bodySha256",
        OntologyPublicationSupport.sha256Hex(javascript.getBytes(StandardCharsets.UTF_8)));

    before.put("callState", "CONFIRMED_DIRECT");
    before.putObject("family").put("state", "KNOWN").put("value", "UI_CURRENT").putNull("reason");
    targetRow.put("category", "measures");
    ((ObjectNode) targetRow.path("nativeRef"))
        .put("category", "measures")
        .put("path", RECORD_PATH);

    wire.put("schemaVersion", POLICY)
        .put("category", "measures")
        .put("recordPath", RECORD_PATH)
        .put("originalPreimageSha256", OntologyActualUseReadbackTest.hash(before))
        .put("currentPreimageSha256", OntologyActualUseReadbackTest.hash(before));
    wire.put("stableIdentity", OntologyRecordCorrectionLoop.scopedOriginalIdentity(
        wire.path("sourceBasisKey").asText(), wire.path("originalTaskKey").asText(),
        "measures", RECORD_PATH, before));
    wire.putArray("allowedFieldPaths").add("/callState").add(OPERAND_PATH);
    wire.putArray("lockedFieldPaths")
        .add("/family")
        .add("/role")
        .add("/callRef")
        .add("/sourceQueryRef")
        .add("/expression/operator")
        .add("/expression/operands/0")
        .add("/valueStages")
        .add("/valueSummary")
        .add("/ownerEntityRef");
    wire.putArray("sourceOperandPaths").add(OPERAND_PATH);
    ArrayNode candidates = wire.putArray("operandCandidates");
    candidates.addObject()
        .put("fieldPath", OPERAND_PATH)
        .put("recordRef", "measure:quantity")
        .set("nativeRef", nativeRefFor(input, "measure:quantity"));

    ArrayNode allowed = (ArrayNode) input.at("/allowedChanges/0/fields");
    allowed.removeAll();
    allowed.add("/callState").add(OPERAND_PATH);
    input.put("taskRef", "repair:combined");
    input.remove(List.of("actualProposal", "atoms"));
    input.putObject("priorProposal").put("schemaVersion", "neutral-prior-proposal");
    input.putArray("errors")
        .addObject().put("fieldPath", RECORD_PATH + "/callState")
        .put("code", "ONTOLOGY_CONFIRMED_CALL_PAIR_REQUIRED")
        .put("text", "neutral local call-state issue");
    input.withArray("errors")
        .addObject().put("fieldPath", RECORD_PATH + OPERAND_PATH + "/ref")
        .put("code", "ONTOLOGY_RECORD_REFERENCE_INVALID")
        .put("text", "neutral local operand issue");
    input.putArray("lockedRecordRefs");

    ArrayNode knownIssues = N.arrayNode();
    for (JsonNode issue : input.path("knownIssues")) {
      if ("summary:missing".equals(issue.path("issueRef").asText())) continue;
      ObjectNode copied = ((ObjectNode) issue).deepCopy();
      if ("issue:missing".equals(copied.path("issueRef").asText()))
        copied.put("fieldPath", RECORD_PATH + OPERAND_PATH + "/ref");
      knownIssues.add(copied);
    }
    knownIssues.addObject()
        .put("issueRef", "issue:call-state")
        .put("code", "ONTOLOGY_CONFIRMED_CALL_PAIR_REQUIRED")
        .put("layer", "CONTRACT")
        .put("severity", "ERROR")
        .put("fieldPath", RECORD_PATH + "/callState")
        .put("expected", "a matching confirmed local call pair")
        .put("actual", "no matching confirmed local call pair");
    input.set("knownIssues", knownIssues);

    ObjectNode proof = (ObjectNode) sourceMap.at("/currentReferenceDiagnostics/record:neutral");
    proof.put("valueSha256", OntologyActualUseReadbackTest.hash(before));
    ArrayNode proofIssues = N.arrayNode();
    for (JsonNode issue : proof.path("issues")) {
      ObjectNode copied = ((ObjectNode) issue).deepCopy();
      if ("issue:missing".equals(copied.path("issueRef").asText()))
        copied.put("fieldPath", RECORD_PATH + OPERAND_PATH + "/ref");
      proofIssues.add(copied);
    }
    proof.set("issues", proofIssues);
    sourceMap.remove("currentSummaryDiagnostics");

    ObjectNode reading = (ObjectNode) sourceMap.path("scopedReadingTask");
    reading.put("taskKey", "repair:combined").put("stage", "CORRECT");
    return new Fixture(input, sourceMap, before, wire);
  }

  private static CheckFixture prepareCheck(Fixture fixture) throws Exception {
    var correct = OntologyRefinementMaterial.prepareScopedLive(
        "CORRECT", fixture.input().deepCopy(), fixture.sourceMap().deepCopy());
    ObjectNode proposal = proposal("repair:combined", "CANDIDATE", "unit_cost");
    OntologyRefinementMaterial.parseScopedLive(correct, CANONICAL.encodeCanonical(proposal));

    ObjectNode checkInput = fixture.input().deepCopy().put("taskRef", "check:combined");
    checkInput.remove(List.of("priorProposal", "errors", "lockedRecordRefs"));
    checkInput.set("actualProposal", proposal);
    checkInput.set("atoms", OntologyRefinementMaterial.scopedLiveAtoms(proposal));
    ObjectNode checkMap = fixture.sourceMap().deepCopy();
    ((ObjectNode) checkMap.path("scopedReadingTask"))
        .put("taskKey", "check:combined")
        .put("stage", "CHECK");
    var check = OntologyRefinementMaterial.prepareScopedLive("CHECK", checkInput, checkMap);
    ObjectNode sent = (ObjectNode) JSON.readTree(
        check.request().untrustedInputJson().copyToByteArray());
    return new CheckFixture(correct, check, sent);
  }

  private static ObjectNode completeNeutralReview(
      OntologyRefinementInput.PreparedRead check, ObjectNode sent) {
    ObjectNode response = OntologyActualUseReadbackTest.accept(check);
    ((ObjectNode) response.path("semanticChecks")).removeAll();
    ObjectNode limits = (ObjectNode) response.path("retainedLimits");
    limits.removeAll();
    sent.at("/currentRecord/declaredUnknowns").fieldNames().forEachRemaining(path ->
        limits.putObject(path)
            .put("disposition", "RETAIN_AS_LIMIT")
            .put("reason", "retained neutral fixture limit"));
    ObjectNode dispositions = (ObjectNode) response.at("/recordReview/knownIssueDispositions");
    for (JsonNode issue : check.input().path("knownIssues")) {
      dispositions.put(issue.path("issueRef").asText(), "RESOLVED");
    }
    return response;
  }

  private static void rebindPreimage(Fixture fixture) {
    String preimage = OntologyActualUseReadbackTest.hash(fixture.before());
    fixture.policy()
        .put("originalPreimageSha256", preimage)
        .put("currentPreimageSha256", preimage)
        .put("stableIdentity", OntologyRecordCorrectionLoop.scopedOriginalIdentity(
            fixture.policy().path("sourceBasisKey").asText(),
            fixture.policy().path("originalTaskKey").asText(),
            "measures", RECORD_PATH, fixture.before()));
    ((ObjectNode) fixture.sourceMap().at("/currentReferenceDiagnostics/record:neutral"))
        .put("valueSha256", preimage);
  }

  private static ObjectNode changes(String callState, ObjectNode operand) {
    ObjectNode result = N.objectNode().put("/callState", callState);
    result.set(OPERAND_PATH, operand);
    return result;
  }

  private static List<String> textArray(JsonNode array) {
    java.util.ArrayList<String> values = new java.util.ArrayList<>();
    for (JsonNode value : array) values.add(value.asText());
    return List.copyOf(values);
  }

  private static ObjectNode nativeRefFor(ObjectNode input, String recordRef) {
    for (JsonNode row : input.path("records")) {
      if (recordRef.equals(row.path("recordRef").asText())) {
        return ((ObjectNode) row.path("nativeRef")).deepCopy();
      }
    }
    throw new AssertionError("fixture is missing exact candidate record " + recordRef);
  }

  private static ObjectNode sourceExpression(String expression) {
    return N.objectNode()
        .put("kind", "SOURCE_EXPRESSION")
        .put("expression", expression)
        .put("unitRef", "unit:one")
        .put("startLine", 1)
        .put("endLine", 1);
  }

  private static ObjectNode proposal(String taskRef, String callState, String expression) {
    ObjectNode proposal = N.objectNode()
        .put("schemaVersion", "ontology-issue-guided-native-response")
        .put("taskRef", taskRef);
    ObjectNode answer = proposal.putObject("questionAnswers")
        .putObject("issue:one")
        .put("outcome", "PROPOSE");
    answer.putArray("missingSources");
    ObjectNode statement = answer.putArray("items").addObject()
        .put("mode", "NEW_STATEMENT")
        .putObject("statement")
        .put("kind", "NATIVE_REPAIR")
        .put("targetRef", "record:neutral")
        .put("scope", "bounded neutral source repair");
    statement.putObject("changes").put("/callState", callState)
        .set(OPERAND_PATH, sourceExpression(expression));
    statement.putArray("evidence").addObject()
        .put("unitRef", "unit:one")
        .put("startLine", 1)
        .put("endLine", 1);
    return proposal;
  }

  private record Fixture(ObjectNode input, ObjectNode sourceMap, ObjectNode before, ObjectNode policy) {}

  private record CheckFixture(
      OntologyRefinementInput.PreparedRead correct,
      OntologyRefinementInput.PreparedRead check,
      ObjectNode sent) {}
}
