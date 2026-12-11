package org.sourceanalysis.app.analysis.knowledge;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.sourceanalysis.app.artifact.CanonicalJsonCodec;

/** Local finite call-state permission tests; fixtures carry no business conclusion. */
class OntologyNativeLocalCallStateRepairTest {
  private static final JsonNodeFactory N = JsonNodeFactory.instance;
  private static final CanonicalJsonCodec JSON = new CanonicalJsonCodec();
  private static final String POLICY = "ontology-native-record-repair-with-local-call-state";
  private static final String RECORD_PATH =
      "/bindingResults/binding-1/quantityFamilies/UI_CURRENT/measures/0";
  private static final String SOURCE =
      "first source line\ncontinuous evidence line\nlast source line";
  private static final List<String> ALLOWED =
      List.of("/callState", "/conditions/0/evidence/0");
  private static final List<String> CALL_STATES =
      List.of("NOT_APPLICABLE", "CANDIDATE", "UNRESOLVED");

  @Test
  void policyAcceptsOnlyTheThreeNonConfirmedStatesAndLocksTheMeasure() {
    ObjectNode before = measure("CONFIRMED_DIRECT", "UI_CURRENT");
    ObjectNode wire = callStatePolicy(before);
    var target = OntologyRecordCorrectionPolicy.reopenNativeRepair(wire);
    ObjectNode sources = sources();

    for (String state : CALL_STATES) {
      ObjectNode changes = changes(state);
      ObjectNode after = target.applyWithSources(before, changes, sources);

      assertThat(after.path("callState").asText()).isEqualTo(state);
      assertThat(after.at("/conditions/0/evidence/0/sourceRef").asText()).isEqualTo("source:one");
      assertThat(after.at("/conditions/0/evidence/0/quote").asText())
          .isEqualTo("continuous evidence line");
      assertThat(after.path("family")).isEqualTo(before.path("family"));
      assertThat(after.path("expression")).isEqualTo(before.path("expression"));
      assertThat(after.path("valueSummary")).isEqualTo(before.path("valueSummary"));
      assertThat(after.path("callRef")).isEqualTo(before.path("callRef"));
      assertThat(after.path("sourceQueryRef")).isEqualTo(before.path("sourceQueryRef"));
      assertThat(before.path("callState").asText()).isEqualTo("CONFIRMED_DIRECT");
    }

    for (JsonNode invalid : List.of(
        N.textNode("CONFIRMED_DIRECT"),
        N.textNode("CONFIRMED_INDIRECT"),
        N.textNode("candidate"),
        N.nullNode(),
        N.numberNode(1))) {
      ObjectNode changes = N.objectNode();
      changes.set("/callState", invalid);
      assertThatThrownBy(() -> target.apply(before, changes))
          .as("callState replacement %s is outside the finite local menu", invalid)
          .isInstanceOf(IllegalArgumentException.class);
    }

    ObjectNode wrongCategory = wire.deepCopy().put("category", "relations");
    wrongCategory.put("stableIdentity", OntologyRecordCorrectionPolicy.identity(
        "source:neutral", "local:neutral", "relations", null, RECORD_PATH,
        wrongCategory.path("originalPreimageSha256").asText()));
    assertThatThrownBy(() -> OntologyRecordCorrectionPolicy.reopenNativeRepair(wrongCategory))
        .isInstanceOf(IllegalArgumentException.class);

    ObjectNode wrongPath = callStatePolicy(before);
    wrongPath.put("recordPath", "/ontology/measures/0");
    wrongPath.put("stableIdentity", OntologyRecordCorrectionPolicy.identity(
        "source:neutral", "local:neutral", "measures", null, "/ontology/measures/0",
        wrongPath.path("originalPreimageSha256").asText()));
    assertThatThrownBy(() -> OntologyRecordCorrectionPolicy.reopenNativeRepair(wrongPath))
        .isInstanceOf(IllegalArgumentException.class);

    ObjectNode wrongFamilyBefore = measure("CONFIRMED_DIRECT", "UI_PREVIOUS");
    ObjectNode wrongFamily = callStatePolicy(wrongFamilyBefore);
    var wrongFamilyTarget = OntologyRecordCorrectionPolicy.reopenNativeRepair(wrongFamily);
    ObjectNode stateOnly = N.objectNode().put("/callState", "CANDIDATE");
    assertThatThrownBy(() -> wrongFamilyTarget.apply(wrongFamilyBefore, stateOnly))
        .isInstanceOf(IllegalArgumentException.class);

    ObjectNode legacy = wire.deepCopy().put("schemaVersion", "ontology-native-record-repair-policy");
    assertThatThrownBy(() -> OntologyRecordCorrectionPolicy.reopenNativeRepair(legacy))
        .as("the legacy repair policy must not gain callState permission")
        .isInstanceOf(IllegalArgumentException.class);
  }

  @Test
  void correctSchemaIsFiniteAndCheckReadsTheProgramAppliedAfter() {
    Fixture fixture = fixture();
    var correct = OntologyRefinementMaterial.prepareScopedLive(
        "CORRECT", fixture.input().deepCopy(), fixture.sourceMap().deepCopy());

    assertThat(correct.schema().at(
        "/properties/questionAnswers/properties/issue:one/properties/items/items/properties/statement/properties/changes/properties/~1callState/enum"))
        .isEqualTo(N.arrayNode()
            .add("NOT_APPLICABLE")
            .add("CANDIDATE")
            .add("UNRESOLVED"));

    ObjectNode proposal = proposal("repair:one", "CANDIDATE");
    OntologyRefinementMaterial.parseScopedLive(correct, JSON.encodeCanonical(proposal));

    ObjectNode checkInput = fixture.input().deepCopy().put("taskRef", "check:one");
    checkInput.remove(List.of("priorProposal", "errors", "lockedRecordRefs"));
    checkInput.set("actualProposal", proposal);
    checkInput.set("atoms", OntologyRefinementMaterial.scopedLiveAtoms(proposal));
    ObjectNode checkMap = fixture.sourceMap().deepCopy();
    ((ObjectNode) checkMap.path("scopedReadingTask"))
        .put("taskKey", "check:one")
        .put("stage", "CHECK");

    var check = OntologyRefinementMaterial.prepareScopedLive("CHECK", checkInput, checkMap);
    ObjectNode sent = (ObjectNode) JSON.parseCanonical(check.request().untrustedInputJson());
    ObjectNode expected = OntologyRecordCorrectionPolicy.reopenNativeRepair(fixture.policy())
        .applyWithSources(fixture.before(), changes("CANDIDATE"), sources());

    assertThat(sent.at("/currentRecord/value")).isEqualTo(expected);
    assertThat(sent.at("/currentRecord/value/callState").asText()).isEqualTo("CANDIDATE");
    assertThat(sent.at("/currentRecord/value/conditions/0/expression"))
        .isEqualTo(fixture.before().at("/conditions/0/expression"));
    assertThat(sent.at("/currentRecord/value/family"))
        .isEqualTo(fixture.before().path("family"));
    assertThat(sent.at("/currentRecord/value/expression"))
        .isEqualTo(fixture.before().path("expression"));
    assertThat(sent.at("/currentRecord/value/valueSummary"))
        .isEqualTo(fixture.before().path("valueSummary"));
    JsonNode decision = resolveSchema(check.schema().at("/properties/recordReview/properties/decision"), check.schema());
    assertThat(decision.path("enum"))
        .isEqualTo(N.arrayNode().add("ACCEPT").add("REJECT").add("NEEDS_SOURCE"));
    assertThat(decision.path("const").isMissingNode())
        .isTrue();
  }

  private static JsonNode resolveSchema(JsonNode value, JsonNode schema) {
    var seen = new java.util.HashSet<String>();
    while (value.has("$ref")) {
      String ref = value.path("$ref").asText();
      assertThat(ref).startsWith("#/");
      assertThat(seen.add(ref)).isTrue();
      value = schema.at(ref.substring(1));
    }
    return value;
  }

  private static Fixture fixture() {
    ObjectNode before = measure("CONFIRMED_DIRECT", "UI_CURRENT");
    ObjectNode policy = callStatePolicy(before);
    ObjectNode input = OntologyNativeIssueRepairTest.repairInput(before);
    ((ObjectNode) input.at("/records/0"))
        .put("category", "measures");
    ((ObjectNode) input.at("/records/0/nativeRef"))
        .put("category", "measures")
        .put("path", RECORD_PATH);
    ArrayNode allowed = (ArrayNode) input.at("/allowedChanges/0/fields");
    allowed.removeAll();
    ALLOWED.forEach(allowed::add);
    ((ObjectNode) input.at("/questions/0"))
        .put("problem", "The local call state needs a bounded correction");
    ((ObjectNode) input.at("/errors/0"))
        .put("fieldPath", "/callState")
        .put("code", "ONTOLOGY_CONFIRMED_CALL_PAIR_REQUIRED");
    input.putArray("knownIssues").addObject()
        .put("issueRef", "issue:call-state")
        .put("fieldPath", RECORD_PATH + "/callState")
        .put("code", "ONTOLOGY_CONFIRMED_CALL_PAIR_REQUIRED")
        .put("expected", "a matching prior confirmed call pair")
        .put("actual", "no matching confirmed call pair")
        .put("severity", "ERROR");
    ((ObjectNode) input.at("/sourceUnits/0")).put("text", SOURCE);
    ((ObjectNode) input.at("/codeUnits/0")).put("endLine", 3);
    ObjectNode context = input.putObject("taskContexts").putObject("local:neutral");
    context.putObject("entityAliases");
    context.putObject("endpointScopes");
    context.putObject("relationBindings");
    context.putArray("businessUses");

    ObjectNode sourceMap = OntologyNativeIssueRepairTest.repairMap(policy, "CORRECT", "repair:one");
    sourceMap.put("nativeReadingRepresentation", OntologyNativeReadingHandoff.USE_CONTEXT_REPRESENTATION);
    return new Fixture(input, sourceMap, policy, before);
  }

  private static ObjectNode measure(String callState, String family) {
    ObjectNode before = N.objectNode().put("businessMeaning", "Neutral current-period quantity measure")
        .put("quantityKind", "PHYSICAL_QUANTITY")
        .put("callState", callState);
    before.putObject("family").put("state", "KNOWN").put("value", family).putNull("reason");
    before.putObject("role").put("state", "KNOWN").put("value", "currentHandling").putNull("reason");
    before.putObject("sourceQueryRef").put("state", "NOT_APPLICABLE").putNull("ref").put("reason", "neutral fixture");
    before.putObject("callRef").put("state", "UNRESOLVED").putNull("ref").put("reason", "neutral fixture");
    before.putObject("expression").put("operator", "IDENTITY").putArray("operands");
    before.putObject("valueSummary").put("state", "PARTIAL").putArray("gaps").add("retained fixture limit");
    ObjectNode condition = before.putArray("conditions").addObject().put("expression", "neutral condition");
    condition.putArray("evidence").addObject()
        .put("sourceRef", "old:quote")
        .put("quote", "old unmatched evidence")
        .put("contextBefore", "")
        .put("contextAfter", "");
    return before;
  }

  private static ObjectNode callStatePolicy(ObjectNode before) {
    String preimage = hash(before);
    ObjectNode wire = N.objectNode().put("schemaVersion", POLICY)
        .put("sourceBasisKey", "source:neutral")
        .put("originalTaskKey", "local:neutral")
        .put("category", "measures")
        .put("recordPath", RECORD_PATH)
        .put("recordRef", "record:neutral")
        .put("originalPreimageSha256", preimage)
        .put("currentPreimageSha256", preimage)
        .put("originalRawSha256", "a".repeat(64))
        .put("originalResponseSha256", "b".repeat(64));
    wire.put("stableIdentity", OntologyRecordCorrectionPolicy.identity(
        "source:neutral", "local:neutral", "measures", null, RECORD_PATH, preimage));
    wire.putArray("allowedFieldPaths").add(ALLOWED.get(0)).add(ALLOWED.get(1));
    wire.putArray("lockedFieldPaths")
        .add("/family")
        .add("/role")
        .add("/callRef")
        .add("/sourceQueryRef")
        .add("/expression")
        .add("/valueSummary")
        .add("/conditions/0/expression");
    wire.putArray("endpointCandidates");
    wire.putArray("citationUnits").addObject()
        .put("unitRef", "unit:one")
        .put("sourceRef", "source:one")
        .put("bodySha256", OntologyPublicationSupport.sha256Hex(SOURCE.getBytes(StandardCharsets.UTF_8)))
        .put("startLine", 1)
        .put("endLine", 3);
    return wire;
  }

  private static ObjectNode sources() {
    ObjectNode sources = N.objectNode();
    sources.putArray("sourceUnits").addObject().put("sourceRef", "source:one").put("text", SOURCE);
    sources.putArray("codeUnits").addObject()
        .put("unitRef", "unit:one")
        .put("sourceRef", "source:one")
        .put("startLine", 1)
        .put("endLine", 3);
    return sources;
  }

  private static ObjectNode changes(String callState) {
    ObjectNode changes = N.objectNode().put("/callState", callState);
    changes.putObject("/conditions/0/evidence/0")
        .put("unitRef", "unit:one")
        .put("startLine", 2)
        .put("endLine", 2);
    return changes;
  }

  private static ObjectNode proposal(String taskRef, String callState) {
    ObjectNode proposal = N.objectNode().put("schemaVersion", "ontology-issue-guided-native-response")
        .put("taskRef", taskRef);
    ObjectNode answer = proposal.putObject("questionAnswers").putObject("issue:one").put("outcome", "PROPOSE");
    answer.putArray("missingSources");
    ObjectNode statement = answer.putArray("items").addObject().put("mode", "NEW_STATEMENT")
        .putObject("statement").put("kind", "NATIVE_REPAIR")
        .put("targetRef", "record:neutral")
        .put("scope", "bounded neutral local repair");
    statement.putObject("changes").put("/callState", callState)
        .putObject("/conditions/0/evidence/0")
        .put("unitRef", "unit:one")
        .put("startLine", 2)
        .put("endLine", 2);
    statement.putArray("evidence").addObject()
        .put("unitRef", "unit:one")
        .put("startLine", 2)
        .put("endLine", 2);
    return proposal;
  }

  private static String hash(JsonNode value) {
    return OntologyPublicationSupport.sha256Hex(JSON.encodeCanonical(value).copyToByteArray());
  }

  private record Fixture(
      ObjectNode input, ObjectNode sourceMap, ObjectNode policy, ObjectNode before) {}
}
