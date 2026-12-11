package org.sourceanalysis.app.analysis.knowledge;

import static org.assertj.core.api.Assertions.*;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Neutral source fixture: expression repair and summary repair belong to the same current value. */
class OntologyNativeMeasureExpressionRepairTest {
  private static final String CONTRACT = "ontology-native-record-repair-with-expression-and-known-issues";
  @TempDir java.nio.file.Path directory;

  @Test void sourceOperandAndKnownSummaryCanBeRepairedTogetherWithoutChangingOtherFields() {
    ObjectNode f = fixture(), wire = (ObjectNode) f.at("/sourceMap/nativeRepairPolicy");
    ObjectNode before = (ObjectNode) f.at("/input/records/0/value");
    ObjectNode changes = changes(f);
    ObjectNode after = OntologyRecordCorrectionPolicy.reopenNativeRepair(wire)
        .applyWithSources(before, changes, (ObjectNode) f.path("input"));
    assertThat(after.at("/expression/operands/1/kind").asText()).isEqualTo("LITERAL");
    assertThat(after.at("/expression/operands/1/expression").asText()).isEqualTo("unit_cost");
    assertThat(after.at("/expression/operands/1/value").isMissingNode()).isTrue();
    assertThat(after.at("/valueSummary/state").asText()).isEqualTo("PARTIAL");
    for (String path : List.of("/expression/operator", "/expression/operands/0", "/expression/sourceExpression",
        "/valueStages", "/valueSummary/stageRefs", "/ownerEntityRef", "/grain", "/unit", "/conditions")) {
      assertThat(after.at(path)).as(path).isEqualTo(before.at(path));
    }
    assertThat(before.at("/expression/operands/1/kind").asText()).isEqualTo("MEASURE");
    assertThat(before.at("/valueSummary/state").asText()).isEqualTo("COMPLETE");
  }

  @Test void materialAndMechanicalChecksUseTheSameExpressionSlotAndActualAfterimage() {
    ObjectNode f = fixture();
    var prepared = OntologyActualUseReadbackTest.prepare(f);
    JsonNode sent = OntologyActualUseReadbackTest.sent(prepared);
    assertThat(sent.at("/currentRecord/value/expression/operands/1/expression").asText()).isEqualTo("unit_cost");
    assertThat(sent.at("/currentRecord/value/valueSummary/state").asText()).isEqualTo("PARTIAL");
    for (String issue : List.of("issue:missing", "summary:missing")) {
      assertThat(prepared.schema().at("/properties/recordReview/properties/knownIssueDispositions/properties/" + issue + "/const").asText())
          .as(issue).isEqualTo("RESOLVED");
    }
    assertThat(prepared.schema().at("/properties/semanticChecks/properties/~1expression").isObject()).isTrue();
  }

  @Test void wrongCategoryRootArbitraryChangesAndUnregisteredSourceAreRejected() {
    ObjectNode f = fixture(), wire = (ObjectNode) f.at("/sourceMap/nativeRepairPolicy");
    ObjectNode before = (ObjectNode) f.at("/input/records/0/value");
    for (String wrong : List.of("/formula/operands/1", "/expression/operator", "/expression/operands/99")) {
      ObjectNode bad = wire.deepCopy(); bad.putArray("allowedFieldPaths").add(wrong);
      bad.putArray("sourceOperandPaths").add(wrong);
      assertThatThrownBy(() -> OntologyRecordCorrectionPolicy.reopenNativeRepair(bad)
          .applyWithSources(before, changes(f), (ObjectNode) f.path("input"))).isInstanceOf(IllegalArgumentException.class);
    }
    var policy = OntologyRecordCorrectionPolicy.reopenNativeRepair(wire);
    ObjectNode arbitrary = changes(f).deepCopy(); arbitrary.put("/unit/state", "KNOWN");
    assertThatThrownBy(() -> policy.applyWithSources(before, arbitrary, (ObjectNode) f.path("input")))
        .isInstanceOf(IllegalArgumentException.class);
    ObjectNode badSource = changes(f).deepCopy(); ((ObjectNode) badSource.path("/expression/operands/1")).put("expression", "unprovided_cost");
    assertThatThrownBy(() -> policy.applyWithSources(before, badSource, (ObjectNode) f.path("input")))
        .isInstanceOf(IllegalArgumentException.class);
    ObjectNode old = wire.deepCopy().put("schemaVersion", "ontology-native-record-repair-with-source-expressions");
    assertThatThrownBy(() -> OntologyRecordCorrectionPolicy.reopenNativeRepair(old)).isInstanceOf(IllegalArgumentException.class);
  }

  @Test void existingGoalFactoryRegistersTheMeasureSlotAndKeepsLegacySelectionStrict() throws Exception {
    ObjectNode f=fixture(), supplied=(ObjectNode)f.path("input"), map=(ObjectNode)f.path("sourceMap");
    ObjectNode wire=(ObjectNode)map.path("nativeRepairPolicy");
    var group=com.fasterxml.jackson.databind.node.JsonNodeFactory.instance.objectNode().put("scopeRef","scope:neutral");
    ObjectNode input=supplied.deepCopy(); input.put("schemaVersion","ontology-issue-guided-native-reading");
    ArrayNode wrapped=input.putArray("records");
    for(JsonNode record:supplied.path("records")) {
      var row=wrapped.addObject().put("recordRef",record.path("recordRef").asText()).put("category",record.path("category").asText());
      var value=row.putObject("value");value.set("nativeRef",record.path("nativeRef").deepCopy());value.set("definition",record.path("value").deepCopy());
      value.set("knownIssues","record:neutral".equals(record.path("recordRef").asText())?supplied.path("knownIssues").deepCopy():com.fasterxml.jackson.databind.node.JsonNodeFactory.instance.arrayNode());
    }
    // The quantity's own source lookup is context, not a recursive repair target.
    ((ObjectNode)wrapped.get(1).at("/value/definition")).putObject("expression").put("operator","OTHER").putArray("operands");
    for(JsonNode row:wrapped)OntologyActualUseReadbackTest.proof((ObjectNode)map.path("currentReferenceDiagnostics"),row.path("recordRef").asText(),row.at("/value/definition"));
    map.put("nativeCurrentSourceSha256","c".repeat(64)).put("nativeMissingMeasureReferenceRepair",true).put("nativeExpressionRepairContract",CONTRACT);
    map.putObject("nativeRecordAnchors").set("record:neutral",wire.deepCopy());
    group.set("input",input);group.set("sourceMap",map);
    ObjectNode member=com.fasterxml.jackson.databind.node.JsonNodeFactory.instance.objectNode().put("recordRef","record:neutral")
        .put("nativeValueSha256",wire.path("currentPreimageSha256").asText()).put("reason","KNOWN_MECHANICAL_SOURCE_ISSUE");
    member.putArray("repairDiagnostics").addObject().put("fieldPath","/ontology/measures/2/expression/operands/1/ref").put("text","Unresolved original typed input");
    var method=OntologyReviewedComposition.class.getDeclaredMethod("appendIssueGuidedRepairGoal",ArrayNode.class,ArrayNode.class,ObjectNode.class,
        ObjectNode.class,JsonNode.class,String.class,org.sourceanalysis.app.runtime.modeljob.PrivateModelJobResultStore.class,boolean.class);
    method.setAccessible(true);
    var store=new org.sourceanalysis.app.runtime.modeljob.PrivateModelJobResultStore(directory,
        org.sourceanalysis.app.artifact.AnalysisRunId.parse("analysis-run:"+"c".repeat(64)),"ontology-refinement");
    ArrayNode goals=com.fasterxml.jackson.databind.node.JsonNodeFactory.instance.arrayNode(), unresolved=goals.deepCopy();
    method.invoke(null,goals,unresolved,group,wrapped.get(0),member,"source:neutral",store,false);
    assertThat(goals).as(unresolved.toString()).hasSize(1);
    assertThat(goals.at("/0/sourceMap/nativeRepairPolicy/schemaVersion").asText()).isEqualTo(CONTRACT);
    assertThat(goals.at("/0/sourceMap/nativeRepairPolicy/allowedFieldPaths").toString())
        .contains("/expression/operands/1","/valueSummary/state","/valueSummary/gaps");
    assertThat(goals.at("/0/sourceMap/nativeRepairPolicy/lockedFieldPaths").toString()).doesNotContain("\"/expression\"");
    map.remove("nativeExpressionRepairContract"); goals.removeAll(); unresolved.removeAll();
    method.invoke(null,goals,unresolved,group,wrapped.get(0),member,"source:neutral",store,false);
    assertThat(goals).isEmpty();assertThat(unresolved).hasSize(1);
  }

  private static ObjectNode changes(ObjectNode f) {
    return (ObjectNode) f.at("/input/actualProposal/questionAnswers/issue:one/items/0/statement/changes");
  }

  static ObjectNode fixture() {
    ObjectNode f = OntologyActualUseReadbackTest.grounded("SOURCE_EXPRESSION", "unit_cost");
    ObjectNode input = (ObjectNode) f.path("input"), map = (ObjectNode) f.path("sourceMap");
    ObjectNode row = (ObjectNode) input.at("/records/0"), before = (ObjectNode) row.path("value");
    before.set("expression", before.remove("formula"));
    before.putArray("valueStages"); before.putObject("ownerEntityRef").put("taskRef", "local:neutral")
        .put("category", "entities").put("path", "/ontology/entities/0");
    var summary = before.putObject("valueSummary").put("state", "COMPLETE"); summary.putArray("stageRefs"); summary.putArray("gaps");
    row.put("category", "measures"); ((ObjectNode) row.path("nativeRef")).put("category", "measures").put("path", "/ontology/measures/2");
    ObjectNode wire = (ObjectNode) map.path("nativeRepairPolicy");
    wire.put("schemaVersion", CONTRACT).put("category", "measures").put("recordPath", "/ontology/measures/2")
        .put("currentPreimageSha256", OntologyActualUseReadbackTest.hash(before)).put("originalPreimageSha256", OntologyActualUseReadbackTest.hash(before));
    wire.put("stableIdentity", OntologyRecordCorrectionLoop.scopedOriginalIdentity("source:neutral", "local:neutral", "measures", "/ontology/measures/2", before));
    wire.putArray("allowedFieldPaths").add("/expression/operands/1").add("/valueSummary/state").add("/valueSummary/gaps");
    wire.putArray("sourceOperandPaths").add("/expression/operands/1");
    wire.putArray("lockedFieldPaths").add("/valueStages").add("/valueSummary/stageRefs").add("/ownerEntityRef");
    for (JsonNode option : wire.path("operandCandidates")) ((ObjectNode) option).put("fieldPath", "/expression/operands/1");
    ((ObjectNode) input.at("/allowedChanges/0")).set("fields", wire.path("allowedFieldPaths").deepCopy());
    ObjectNode change = changes(f); JsonNode selected = change.remove("/formula/operands/1"); change.set("/expression/operands/1", selected);
    change.put("/valueSummary/state", "PARTIAL"); change.putArray("/valueSummary/gaps").add("Stage trail not retained in the saved record");
    var issue = (ObjectNode) input.at("/knownIssues/0"); issue.put("fieldPath", "/ontology/measures/2/expression/operands/1/ref");
    ObjectNode proof = (ObjectNode) map.at("/currentReferenceDiagnostics/record:neutral");
    proof.put("valueSha256", OntologyActualUseReadbackTest.hash(before)); proof.putArray("issues").add(issue.deepCopy());
    var summaryIssue = ((ArrayNode) input.path("knownIssues")).addObject().put("issueRef", "summary:missing")
        .put("code", "ONTOLOGY_VALUE_SUMMARY_COMPLETE_INVALID").put("fieldPath", "/ontology/measures/2/valueSummary/state")
        .put("expected", "complete summaries retain their necessary actual stages").put("actual", "no stage references");
    var summaryProof = map.putObject("currentSummaryDiagnostics").putObject("record:neutral").put("valueSha256", OntologyActualUseReadbackTest.hash(before));
    summaryProof.putArray("issues").add(summaryIssue.deepCopy()); map.put("nativeRevisionClosure", "reviewed-structural-issue-closure");
    input.set("atoms", OntologyRefinementMaterial.scopedLiveAtoms((ObjectNode) input.path("actualProposal")));
    return f;
  }
}
