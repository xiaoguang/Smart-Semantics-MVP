package org.sourceanalysis.app.analysis.knowledge;

import static org.assertj.core.api.Assertions.*;
import com.fasterxml.jackson.databind.node.*;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.sourceanalysis.app.artifact.*;
import org.sourceanalysis.app.runtime.modeljob.PrivateModelJobResultStore;

class OntologyNativeCorrectionGoalsTest {
  @TempDir Path directory;
  private static final JsonNodeFactory N=JsonNodeFactory.instance;

  @Test void confirmedIssuesCannotDisappearFromTargetOrUnresolvedDispositions() throws Exception {
    var view=N.objectNode();var member=view.putObject("nativeReviews").putArray("members").addObject().put("recordRef","record:one");
    member.putObject("claim").put("disposition","ISSUE");member.putObject("independentReview").put("decision","ACCEPT");
    var decisions=N.objectNode();decisions.putArray("targets");decisions.putArray("unresolvedTargets");
    var method=OntologyReviewedComposition.class.getDeclaredMethod("verifyNativeDecisionCoverage",ObjectNode.class,ObjectNode.class,ArrayNode.class);method.setAccessible(true);
    assertThatThrownBy(()->method.invoke(null,view,decisions,N.arrayNode())).hasCauseInstanceOf(IllegalArgumentException.class);
    decisions.withArray("unresolvedTargets").addObject().put("recordRef","record:one").put("reason","UNSUPPORTED_NATIVE_CORRECTION_FIELD");
    method.invoke(null,view,decisions,N.arrayNode());
    decisions.withArray("targets").addObject().put("recordRef","record:one");
    assertThatThrownBy(()->method.invoke(null,view,decisions,N.arrayNode())).hasCauseInstanceOf(IllegalArgumentException.class);
  }
  @Test void immutableStartingDecisionIsRebuiltInsteadOfUsingTodaysAttemptCount() throws Exception {
    var goal=N.objectNode().put("stableIdentity","a".repeat(64)).put("nextRound",1);goal.putObject("sourceMap").putObject("nativeCorrectionOrigin").put("recordRef","record:one");
    var previous=goal.deepCopy().put("nextRound",2);
    var decisions=N.objectNode().put("schemaVersion","native-confirmed-record-target-decisions");
    decisions.putArray("unresolvedTargets");var target=decisions.putArray("targets").addObject().put("stableIdentity","a".repeat(64)).put("recordRef","record:one").put("nextRound",2)
      .put("goalSha256",OntologyPublicationSupport.sha256Hex(new CanonicalJsonCodec().encodeCanonical(previous).copyToByteArray()));
    var method=OntologyReviewedComposition.class.getDeclaredMethod("nativeGoalsAtDecisions",ArrayNode.class,ObjectNode.class);method.setAccessible(true);
    var restored=(ArrayNode)method.invoke(null,N.arrayNode().add(goal),decisions);
    assertThat(restored.get(0)).isEqualTo(previous);
    target.put("nextRound",1);assertThatThrownBy(()->method.invoke(null,N.arrayNode().add(goal),decisions)).hasCauseInstanceOf(IllegalArgumentException.class);
    target.put("nextRound",4);assertThatThrownBy(()->method.invoke(null,N.arrayNode().add(goal),decisions)).hasCauseInstanceOf(IllegalArgumentException.class);
  }
  @Test void selectedRepairTargetsFollowTheirExactTypePrerequisiteBeforeContextRepairs() throws Exception {
    var goals=N.arrayNode();
    var background=goals.addObject().put("stableIdentity","other"); background.putObject("sourceMap").putObject("nativeCorrectionOrigin").put("recordRef","record:background");
    var selected=goals.addObject().put("stableIdentity","focus"); selected.putObject("sourceMap").putObject("nativeCorrectionOrigin").put("recordRef","record:selected");
    var unrelatedType=goals.addObject().put("stableIdentity","unrelated-type"); unrelatedType.putObject("sourceMap").putObject("nativeTypePolicy").putArray("memberCandidates");
    var prerequisite=goals.addObject().put("stableIdentity","required-type"); prerequisite.putObject("sourceMap").putObject("nativeTypePolicy").putArray("memberCandidates").addObject().put("memberRef","record:selected");
    java.lang.reflect.Method order;
    try { order=OntologyReviewedComposition.class.getDeclaredMethod("orderNativeCorrectionGoals",ArrayNode.class,java.util.List.class); }
    catch(NoSuchMethodException missing){throw new AssertionError("Finite correction budget must prioritize exact selected records and their authenticated definition dependency",missing);}
    order.setAccessible(true); order.invoke(null,goals,java.util.List.of("record:selected"));
    assertThat(goals.findValuesAsText("stableIdentity")).containsExactly("required-type","focus","unrelated-type","other");
    assertThat(goals).hasSize(4);
    var alternate=goals.deepCopy(); ((ObjectNode)alternate.at("/0/sourceMap/nativeTypePolicy/memberCandidates/0")).put("memberRef","record:unselected");
    order.invoke(null,alternate,java.util.List.of("record:selected"));
    assertThat(alternate.at("/0/stableIdentity").asText()).isEqualTo("focus");
  }

  @Test void exactTypedPriorityClosureFollowsCurrentEndpointAndKeepsSelectedRepairFirst() throws Exception {
    var group=N.objectNode();var records=group.putObject("input").putArray("records");
    for(String ref:java.util.List.of("relation:focus","object:old","object:new","object:actor")) {
      var row=records.addObject().put("recordRef",ref);var value=row.putObject("value");
      value.putObject("nativeRef").put("taskRef","local:neutral").put("category",ref.startsWith("relation")?"relations":"entities").put("path","/registered/"+ref);
      value.putObject("definition").put("meaning","A neutral independently identified role");
    }
    var definition=(ObjectNode)records.get(0).at("/value/definition");definition.set("fromEntityRef",records.get(3).at("/value/nativeRef").deepCopy());definition.set("toEntityRef",records.get(1).at("/value/nativeRef").deepCopy());
    var groups=N.arrayNode().add(group);var seeds=java.util.List.of("relation:focus");
    var initial=OntologyReviewedComposition.nativeCorrectionPriorities(groups,seeds);
    assertThat(initial).contains("object:old","object:actor","relation:focus").doesNotContain("object:new");
    var current=groups.deepCopy();((ObjectNode)current.at("/0/input/records/0/value/definition")).set("toEntityRef",records.get(2).at("/value/nativeRef").deepCopy());
    var after=OntologyReviewedComposition.nativeCorrectionPriorities(current,seeds);
    assertThat(after).contains("object:new","object:actor","relation:focus").doesNotContain("object:old");
    var goals=N.arrayNode();for(String ref:java.util.List.of("object:old","object:new","relation:focus"))goals.addObject().putObject("sourceMap").putObject("nativeCorrectionOrigin").put("recordRef",ref);
    var order=OntologyReviewedComposition.class.getDeclaredMethod("orderNativeCorrectionGoals",ArrayNode.class,java.util.List.class,java.util.List.class);order.setAccessible(true);
    order.invoke(null,goals,initial,seeds);
    assertThat(goals.at("/0/sourceMap/nativeCorrectionOrigin/recordRef").asText()).isEqualTo("relation:focus");
    assertThat(goals.at("/1/sourceMap/nativeCorrectionOrigin/recordRef").asText()).isEqualTo("object:old");
    order.invoke(null,goals,after,seeds);
    assertThat(goals.at("/0/sourceMap/nativeCorrectionOrigin/recordRef").asText()).isEqualTo("relation:focus");
    assertThat(goals.at("/1/sourceMap/nativeCorrectionOrigin/recordRef").asText()).isEqualTo("object:new");
  }

  @Test void aggregateKeepsInitialAndCorrectionReportsSeparateAndCountsAllPhysicalAttempts() {
    var initial=N.objectNode().put("modelStarts",4).put("newModelStarts",4).put("startAttempts",4).put("unknownStarts",0);
    for(String key:java.util.List.of("tasks","sessions","dispositions","supplements"))initial.putArray(key);
    var local=N.objectNode().put("modelStarts",2).put("newModelStarts",2).put("startAttempts",2).put("unknownStarts",0);
    for(String key:java.util.List.of("tasks","sessions","dispositions","supplements"))local.putArray(key);
    local.withArray("tasks").add("correct:one").add("check:one");
    var reports=N.arrayNode();reports.addObject().put("stableIdentity","a".repeat(64)).set("report",local);
    var result=OntologyReviewedComposition.nativeAggregateReport(initial,N.objectNode(),reports);
    assertThat(result.path("modelStarts").asInt()).isEqualTo(6);assertThat(result.path("initialExecution")).isEqualTo(initial);
    assertThat(result.path("recordCorrections")).isEqualTo(reports);assertThat(initial.path("modelStarts").asInt()).isEqualTo(4);
    assertThat(initial.path("tasks")).isEmpty();
  }
  @Test void exactConfirmedIssueCreatesOnlyOneFieldGoalAndKeepsOriginalIdentity() throws Exception {
    ObjectNode input=OntologyNativeReviewMaterialTest.input(3), map=OntologyNativeReviewMaterialTest.binding("READ","read:group");
    // Real native packets carry source authentication metadata; typed correction input does not.
    ((ObjectNode)input.path("sourceUnits").get(0)).put("bodySha256","d".repeat(64)).putObject("physical").put("path","registered/source.java");
    var goals=N.arrayNode();var group=goals.addObject().put("scopeRef",input.path("scopeRef").asText());
    group.set("input",input);group.set("sourceMap",map);
    var value=input.at("/records/0/value/definition");
    String digest=OntologyPublicationSupport.sha256Hex(new CanonicalJsonCodec().encodeCanonical(value).copyToByteArray());
    ObjectNode view=N.objectNode();var issue=view.putObject("nativeReviews").putArray("members").addObject()
      .put("recordRef","record:0").put("nativeValueSha256",digest).put("disposition","CANDIDATE")
      .put("proposalTaskRef","read:group").put("checkTaskRef","check:group")
      .put("proposalRawSha256","a".repeat(64)).put("checkRawSha256","b".repeat(64)).put("reason","MEMBER_REQUIRES_FURTHER_READING");
    issue.putObject("claim").put("disposition","ISSUE").put("field","/meaning").put("text","Meaning contradicts supplied evidence.");
    issue.putObject("independentReview").put("decision","ACCEPT").put("reason","The same exact field needs correction.");
    var store=new PrivateModelJobResultStore(directory,AnalysisRunId.parse("analysis-run:"+"c".repeat(64)),"ontology-refinement");
    java.lang.reflect.Method method;
    try {method=OntologyReviewedComposition.class.getDeclaredMethod("nativeCorrectionGoals",ArrayNode.class,ObjectNode.class,String.class,PrivateModelJobResultStore.class);}
    catch(NoSuchMethodException absent){throw new AssertionError("Confirmed native issue must reach a protected single-record correction goal",absent);}
    method.setAccessible(true);ObjectNode result=(ObjectNode)method.invoke(null,goals,view,"source-basis:fixture",store);
    assertThat(result.path("goals")).hasSize(1);
    issue.put("reason","NATIVE_REVIEW_INVALID_ATOM");
    ObjectNode invalidReview=(ObjectNode)method.invoke(null,goals,view,"source-basis:fixture",store);
    assertThat(invalidReview.path("goals")).as("Mechanically invalid evidence cannot authorize a correction").isEmpty();
    assertThat(invalidReview.at("/unresolvedTargets/0/reason").asText()).isEqualTo("NATIVE_REVIEW_NOT_MECHANICALLY_VALID");
    issue.put("reason","MEMBER_REQUIRES_FURTHER_READING");

    var goal=result.at("/goals/0");assertThat(goal.path("initialStage").asText()).isEqualTo("CORRECT");
    assertThat(goal.path("nextRound").asInt()).isEqualTo(1);
    assertThat(goal.at("/input/allowedChanges/0/recordRef").asText()).isEqualTo("record:0");
    assertThat(goal.at("/input/allowedChanges/0/fields").toString()).isEqualTo("[\"meaning\"]");
    assertThat(goal.at("/input/lockedRecordRefs")).hasSize(2);
    assertThat(goal.at("/input/records/0/value")).isEqualTo(value);
    String expected=OntologyRecordCorrectionLoop.scopedOriginalIdentity("source-basis:fixture","local:one","entities","/ontology/entities/0",value);
    assertThat(goal.path("stableIdentity").asText()).isEqualTo(expected);
    var parsed=OntologyRefinementMaterial.prepareScopedLive("CORRECT",(ObjectNode)goal.path("input"),(ObjectNode)goal.path("sourceMap"));
    assertThat(parsed.request().taskKind()).isEqualTo("ONTOLOGY_SCOPED_CORRECTION");
    ArrayNode derived=(ArrayNode)result.path("goals");
    var calls=new java.util.concurrent.atomic.AtomicInteger();
    org.sourceanalysis.app.adapter.provider.StructuredModelProvider provider=new org.sourceanalysis.app.adapter.provider.StructuredModelProvider(){
      public org.sourceanalysis.app.adapter.provider.StructuredModelResponse generate(org.sourceanalysis.app.adapter.provider.StructuredModelRequest request){throw new AssertionError("capture required");}
      public org.sourceanalysis.app.adapter.provider.StructuredModelResponse generate(org.sourceanalysis.app.adapter.provider.StructuredModelRequest request,
          java.util.function.Consumer<org.sourceanalysis.app.adapter.provider.StructuredModelRawCapture> capture){
        calls.incrementAndGet();var codec=new CanonicalJsonCodec();
        ObjectNode actual=(ObjectNode)codec.parseStrictJson(request.untrustedInputJson());
        boolean check=request.taskKind().equals("ONTOLOGY_SCOPED_CHECK");
        ObjectNode response=N.objectNode().put("schemaVersion",check?"scoped-atomic-review-response-v3":"scoped-atomic-correction-response-v3").put("taskRef",request.taskId());
        if(check){
          var verdicts=response.putObject("atomicReviews");
          for(var atom:actual.path("atoms"))verdicts.putObject(atom.path("atomRef").asText()).put("decision","ACCEPT")
            .put("reason","Neutral exact-field fixture verified").putArray("evidence").addObject().put("unitRef","unit:one").put("startLine",1).put("endLine",1);
          var missing=response.putObject("unansweredRequirements");
          for(var q:actual.path("questions"))missing.putArray(q.path("questionRef").asText());
        }else{
          var answers=response.putObject("questionAnswers");
          for(var q:actual.path("questions")){
            var answer=answers.putObject(q.path("questionRef").asText()).put("outcome","PROPOSE");answer.putArray("missingSources");
            var statement=answer.putArray("items").addObject().put("mode","NEW_STATEMENT").putObject("statement")
              .put("kind","RECORD_FIELD").put("targetRef","record:0").put("field","meaning")
              .put("value","Corrected neutral meaning").put("scope","registered purpose");
            statement.putArray("evidence").addObject().put("unitRef","unit:one").put("startLine",1).put("endLine",1);
          }
        }
        var raw=codec.encodeCanonical(response);capture.accept(org.sourceanalysis.app.adapter.provider.StructuredModelRawCapture.fromActual(raw));
        return new org.sourceanalysis.app.adapter.provider.StructuredModelResponse(raw,
          new org.sourceanalysis.app.analysis.interpretation.ModelRuntimeIdentityV1("scripted","luna","low","neutral"));
      }
    };
    var shared=store.bindOntologyReadingBudget("d".repeat(64),java.util.List.of("entry:neutral"),2,1);
    var refiner=new OntologyBusinessRefiner(provider,new org.sourceanalysis.app.runtime.modeljob.BoundedModelJobExecutor(1,java.util.Map.of("ontology-refinement",1)),store);
    var loop=new OntologyRecordCorrectionLoop(store);
    var report=loop.executeScopedLive(AnalysisRunId.parse("analysis-run:"+"c".repeat(64)),
      new OntologyRefinementInput.Scope("neutral",java.util.List.of("local:one")),new OntologyRefinementInput.Budget("neutral",2,1,0),shared,refiner,derived,2);
    assertThat(calls).hasValue(2);
    assertThat(report.at("/dispositions/0/state").asText()).isEqualTo("CHECKED");
    assertThat(OntologyRecordCorrectionLoop.reopenScopedLiveSessions(store,AnalysisRunId.parse("analysis-run:"+"c".repeat(64)),derived,report)).hasSize(1);
    assertThat(store.ontologyRefinementRecordAttemptSnapshot(expected,3).path("usedAttempts").asInt()).isEqualTo(1);
    ObjectNode baseline=N.objectNode();var effective=baseline.putObject("effectiveCatalog");
    var originals=effective.putArray("records");var objects=effective.putArray("objects");
    for(var r:input.path("records")) {var projected=((ObjectNode)r.at("/value/definition")).deepCopy().put("id",r.path("recordRef").asText());originals.add(projected);objects.add(projected.deepCopy());}
    var sibling=originals.get(1).deepCopy();var originalDefinition=value.deepCopy();
    java.lang.reflect.Method projection;
    try {projection=OntologyReviewedComposition.class.getDeclaredMethod("projectNativeFieldCorrections",ObjectNode.class,ArrayNode.class,ArrayNode.class);}
    catch(NoSuchMethodException missing){throw new AssertionError("Accepted native correction has no protected current-view projection",missing);}
    projection.setAccessible(true);
    var sessions=OntologyRecordCorrectionLoop.reopenScopedLiveSessions(store,AnalysisRunId.parse("analysis-run:"+"c".repeat(64)),derived,report);
    projection.invoke(null,baseline,derived,sessions);
    assertThat(baseline.at("/effectiveCatalog/records/0/meaning").asText()).isEqualTo("Corrected neutral meaning");
    assertThat(baseline.at("/effectiveCatalog/objects/0/meaning")).isEqualTo(baseline.at("/effectiveCatalog/records/0/meaning"));
    assertThat(baseline.at("/effectiveCatalog/records/1")).isEqualTo(sibling);
    assertThat(value).isEqualTo(originalDefinition);
    assertThat(baseline.at("/nativeCorrections/amendments/0/field").asText()).isEqualTo("meaning");

    ObjectNode next=(ObjectNode)method.invoke(null,goals,view,"source-basis:fixture",store);
    assertThat(next.at("/goals/0/stableIdentity").asText()).isEqualTo(expected);
    assertThat(next.at("/goals/0/nextRound").asInt()).isEqualTo(2);
    issue.withObject("/claim").put("field","/formula/operands/0");
    result=(ObjectNode)method.invoke(null,goals,view,"source-basis:fixture",store);
    assertThat(result.path("goals")).isEmpty();
    assertThat(result.at("/unresolvedTargets/0/reason").asText()).isEqualTo("UNSUPPORTED_NATIVE_CORRECTION_FIELD");
    assertThat(store.ontologyRefinementRecordAttemptSnapshot(expected,3).path("usedAttempts").asInt()).isEqualTo(1);
  }
}
