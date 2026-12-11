package org.sourceanalysis.app.analysis.knowledge;

import static org.assertj.core.api.Assertions.*;
import com.fasterxml.jackson.databind.node.*;
import org.junit.jupiter.api.Test;

class OntologyNativeSummaryRepairTest {
  static final JsonNodeFactory N=JsonNodeFactory.instance;
  @Test void finiteSummaryRepairPreservesActualQuantityAndCannotAddStagesOrChangeOwner() {
    var value=N.objectNode().put("businessMeaning","Query quantity");value.putObject("expression").put("operator","OTHER");value.putArray("valueStages");value.putObject("ownerEntityRef").put("taskRef","local:neutral").put("category","entities").put("path","/ontology/entities/0");
    var summary=value.putObject("valueSummary").put("state","COMPLETE").put("summary","The source returns the quantity");summary.putArray("stageRefs");summary.putArray("gaps");summary.putArray("runtimeUnknowns");
    var wire=N.objectNode().put("schemaVersion","ontology-native-record-repair-with-summary-completeness").put("sourceBasisKey","source:neutral").put("originalTaskKey","local:neutral").put("category","measures").put("recordPath","/ontology/measures/0").put("recordRef","measure:neutral").put("originalPreimageSha256",OntologyActualUseReadbackTest.hash(value)).put("currentPreimageSha256",OntologyActualUseReadbackTest.hash(value)).put("originalRawSha256","a".repeat(64)).put("originalResponseSha256","b".repeat(64));
    wire.put("stableIdentity",OntologyRecordCorrectionLoop.scopedOriginalIdentity("source:neutral","local:neutral","measures","/ontology/measures/0",value));wire.putArray("allowedFieldPaths").add("/valueSummary/state").add("/valueSummary/gaps");wire.putArray("lockedFieldPaths").add("/expression").add("/valueStages").add("/valueSummary/stageRefs").add("/ownerEntityRef");wire.putArray("endpointCandidates");
    var policy=OntologyRecordCorrectionPolicy.reopenNativeRepair(wire);var changes=N.objectNode().put("/valueSummary/state","PARTIAL");changes.putArray("/valueSummary/gaps").add("The actual stage trail was not retained");var after=policy.apply(value,changes);
    assertThat(after.path("expression")).isEqualTo(value.path("expression"));assertThat(after.path("valueStages")).isEqualTo(value.path("valueStages"));assertThat(after.path("ownerEntityRef")).isEqualTo(value.path("ownerEntityRef"));assertThat(after.at("/valueSummary/stageRefs")).isEqualTo(value.at("/valueSummary/stageRefs"));assertThat(value.at("/valueSummary/state").asText()).isEqualTo("COMPLETE");
    assertThatThrownBy(()->policy.apply(value,N.objectNode().put("/valueSummary/state","READY"))).isInstanceOf(IllegalArgumentException.class);
    var bad=changes.deepCopy();bad.putArray("/valueStages");assertThatThrownBy(()->policy.apply(value,bad)).isInstanceOf(IllegalArgumentException.class);
    var expanded=wire.deepCopy();expanded.withArray("allowedFieldPaths").add("/businessName");assertThatThrownBy(()->OntologyRecordCorrectionPolicy.reopenNativeRepair(expanded)).isInstanceOf(IllegalArgumentException.class);
    var legacy=wire.deepCopy().put("schemaVersion","ontology-native-record-repair-policy");assertThatThrownBy(()->OntologyRecordCorrectionPolicy.reopenNativeRepair(legacy)).isInstanceOf(IllegalArgumentException.class);
    wire.put("category","metrics");assertThatThrownBy(()->OntologyRecordCorrectionPolicy.reopenNativeRepair(wire)).isInstanceOf(IllegalArgumentException.class);
  }
  @Test void exactEmptyStagePredicateIsRecomputedWithoutDecidingTheBusinessQuantity() throws Exception {
    var f=OntologyActualUseReadbackTest.grounded("SOURCE_EXPRESSION","unit_cost");
    var input=(ObjectNode)f.path("input");var map=(ObjectNode)f.path("sourceMap");
    var value=N.objectNode().put("businessMeaning","Quantity selected by this query");value.putObject("expression").put("operator","OTHER");value.putArray("valueStages");value.putObject("ownerEntityRef");var summary=value.putObject("valueSummary").put("state","COMPLETE");summary.putArray("stageRefs");summary.putArray("gaps");
    ((ObjectNode)input.at("/records/0")).put("category","measures").set("value",value);((ObjectNode)input.at("/records/0/nativeRef")).put("category","measures").put("path","/ontology/measures/0");
    var policy=(ObjectNode)map.path("nativeRepairPolicy");policy.put("schemaVersion","ontology-native-record-repair-with-summary-completeness").put("category","measures").put("recordPath","/ontology/measures/0").put("currentPreimageSha256",OntologyActualUseReadbackTest.hash(value)).put("originalPreimageSha256",OntologyActualUseReadbackTest.hash(value));policy.remove(java.util.List.of("sourceOperandPaths","operandCandidates"));policy.put("stableIdentity",OntologyRecordCorrectionLoop.scopedOriginalIdentity("source:neutral","local:neutral","measures","/ontology/measures/0",value));policy.putArray("allowedFieldPaths").add("/valueSummary/state").add("/valueSummary/gaps");policy.putArray("lockedFieldPaths").add("/expression").add("/valueStages").add("/valueSummary/stageRefs").add("/ownerEntityRef");
    ((ObjectNode)input.at("/allowedChanges/0")).putArray("fields").add("/valueSummary/state").add("/valueSummary/gaps");
    var issue=input.putArray("knownIssues").addObject().put("issueRef","summary:missing").put("code","ONTOLOGY_VALUE_SUMMARY_COMPLETE_INVALID").put("fieldPath","/ontology/measures/0/valueSummary/state").put("expected","complete summaries retain their necessary actual stages").put("actual","no stage references");
    var proof=map.putObject("currentSummaryDiagnostics").putObject("record:neutral").put("valueSha256",OntologyActualUseReadbackTest.hash(value));proof.putArray("issues").add(issue.deepCopy());map.put("nativeRevisionClosure","reviewed-structural-issue-closure");map.putArray("nativeDependencyRepairTargets").add("record:neutral");
    var changes=(ObjectNode)input.at("/actualProposal/questionAnswers/issue:one/items/0/statement/changes");changes.removeAll();changes.put("/valueSummary/state","PARTIAL");changes.putArray("/valueSummary/gaps").add("Actual stage trail was not retained");input.set("atoms",OntologyRefinementMaterial.scopedLiveAtoms((ObjectNode)input.path("actualProposal")));
    var prepared=OntologyActualUseReadbackTest.prepare(f);String pointer="/properties/recordReview/properties/knownIssueDispositions/properties/summary:missing/const";
    assertThat(prepared.schema().at(pointer).asText()).isEqualTo("RESOLVED");
    var wrong=OntologyActualUseReadbackTest.accept(prepared);((ObjectNode)wrong.at("/recordReview/knownIssueDispositions")).put("summary:missing","OPEN");assertThat(OntologyRefinementMaterial.scopedLiveV2ReviewIssues(prepared,wrong).toString()).contains("MECHANICAL_SUMMARY_RECHECK_CONTRADICTION");
    changes.put("/valueSummary/state","COMPLETE");input.set("atoms",OntologyRefinementMaterial.scopedLiveAtoms((ObjectNode)input.path("actualProposal")));assertThat(OntologyActualUseReadbackTest.prepare(f).schema().at(pointer).asText()).isEqualTo("OPEN");
    changes.put("/valueSummary/state","UNRESOLVED");input.set("atoms",OntologyRefinementMaterial.scopedLiveAtoms((ObjectNode)input.path("actualProposal")));proof.put("valueSha256","0".repeat(64));assertThat(OntologyActualUseReadbackTest.prepare(f).schema().at(pointer).asText()).isEqualTo("NEEDS_SOURCE");
    proof.put("valueSha256",OntologyActualUseReadbackTest.hash(value));issue.put("actual","invalid stage reference");assertThat(OntologyActualUseReadbackTest.prepare(f).schema().at(pointer).isMissingNode()).isTrue();
  }
}
