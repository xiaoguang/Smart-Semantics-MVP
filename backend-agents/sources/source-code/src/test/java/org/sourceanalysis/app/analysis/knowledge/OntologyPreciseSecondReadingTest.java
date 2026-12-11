package org.sourceanalysis.app.analysis.knowledge;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.node.*;
import java.lang.reflect.Method;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import java.nio.file.Path;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;
import org.sourceanalysis.app.adapter.provider.*;
import org.sourceanalysis.app.analysis.interpretation.ModelRuntimeIdentityV1;
import org.sourceanalysis.app.artifact.AnalysisRunId;
import org.sourceanalysis.app.artifact.CanonicalJsonCodec;
import org.sourceanalysis.app.runtime.modeljob.*;

class OntologyPreciseSecondReadingTest {
  private static final JsonNodeFactory N=JsonNodeFactory.instance;
  private static final CanonicalJsonCodec JSON=new CanonicalJsonCodec();
  static final String CONTRACT="ontology-precise-second-reading";
  @TempDir Path journal;

  @Test void sourceScopeModelIdentityIsSeparateFromNativeTaskWithoutChangingTheInput() {
    ObjectNode goal=sourceScopeGoal(),input=(ObjectNode)goal.path("input"),map=(ObjectNode)goal.path("sourceMap");
    String output=input.at("/scope/outputTaskRef").asText();
    var prepared=OntologyRefinementMaterial.prepareScopedLive("READ",input,map);
    assertThat(prepared.input()).isEqualTo(input);assertThat(prepared.input().has("taskRef")).isFalse();
    assertThat(prepared.request().taskId()).isEqualTo("read-task");
    assertThat(prepared.schema().at("/properties/taskRef/const").asText()).isEqualTo(output);
    assertThat(OntologyRefinementMaterial.parseScopedLive(prepared,JSON.encodeCanonical(answer(output)))).isEqualTo(answer(output));
  }

  static ObjectNode sourceScopeGoal() {
    ObjectNode old=goal(),material=((ObjectNode)old.at("/input/evidenceMaterial")).deepCopy();
    ((ObjectNode)material.path("task")).putArray("entryIds").add("entry:test");
    ((ObjectNode)material.path("task")).putArray("useRefs").add("U1");
    String output="precise-second-reading-"+OntologyPublicationSupport.sha256Hex("source-task".getBytes(java.nio.charset.StandardCharsets.UTF_8));
    ObjectNode input=N.objectNode().put("schemaVersion","isolated-precise-second-reading-input");
    ObjectNode scope=input.putObject("scope").put("sourceRun","analysis-run:"+"a".repeat(64))
        .put("sourceTaskRef","source-task").put("outputTaskRef",output);
    scope.set("entryIds",material.at("/task/entryIds"));scope.set("useRefs",material.at("/task/useRefs"));
    input.set("completeSourceMaterials",material);input.set("firstReadingAnswer",old.at("/input/firstReadingAnswer"));
    ObjectNode map=((ObjectNode)old.path("sourceMap")).deepCopy();map.put("nativeMemberReviewContract","ontology-source-scope-independent-reading");
    ObjectNode authority=map.putObject("preciseReadingAuthority").put("materialTaskRef","source-task")
        .put("sourceOwnerRunId",scope.path("sourceRun").asText()).put("modelSchemaId","urn:test:source-scope")
        .put("modelEvidenceSha256",hash(material)).put("firstReadingAnswerSha256",hash((ObjectNode)input.path("firstReadingAnswer")))
        .put("sourceSystemInstructions","仅返回符合本次JSON Schema的JSON对象。");
    authority.set("sourceOutputSchema",org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUseWireContract.schemaForReadingDriven(
        org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUseKind.LOCAL,"source-task",material));
    ObjectNode result=old.deepCopy();result.set("input",input);result.set("sourceMap",map);return result;
  }

  @Test void sourceScopePairUsesUnchangedModelPacketsAndSeparateNativeJobs() throws Exception {
    ObjectNode goal=sourceScopeGoal();var run=new AnalysisRunId("analysis-run:"+"7".repeat(64));
    var store=new PrivateModelJobResultStore(journal,run,"ontology-refinement");
    var prior=store.bindOntologyReadingBudget("a".repeat(64),List.of("b".repeat(64)),4,1);
    var grant=N.objectNode().put("schemaVersion","ontology-authorized-reading-campaign").put("authorizationId","c".repeat(64))
        .put("journalRootSha256",OntologyPublicationSupport.sha256Hex(journal.toRealPath().toString().getBytes(java.nio.charset.StandardCharsets.UTF_8)))
        .put("sourceBasisSha256",prior.sourceBasisSha256()).put("priorCohortId",prior.cohortId())
        .put("priorSnapshotSha256",hash(store.ontologyReadingBudget(prior))).put("maxNewStarts",4).put("maxConcurrency",1);
    grant.putArray("entryIds").add("b".repeat(64));var shared=store.bindAuthorizedReadingCampaign(prior,grant);
    List<StructuredModelRequest> sent=new ArrayList<>();
    StructuredModelProvider provider=new StructuredModelProvider() {
      public StructuredModelResponse generate(StructuredModelRequest request){throw new AssertionError("raw required");}
      public StructuredModelResponse generate(StructuredModelRequest request,Consumer<StructuredModelRawCapture> observer){
        sent.add(request);ObjectNode result=answer(goal.at("/input/scope/outputTaskRef").asText());
        if(sent.size()==1)((ArrayNode)result.at("/ontology/entities")).add(record("Candidate"));
        var bytes=JSON.encodeCanonical(result);observer.accept(StructuredModelRawCapture.fromActual(bytes));
        return new StructuredModelResponse(bytes,new ModelRuntimeIdentityV1("scripted","luna","low","read-only"));
      }
    };
    var refiner=new OntologyBusinessRefiner(provider,new BoundedModelJobExecutor(1,Map.of("ontology-refinement",1)),store);
    var scope=new OntologyRefinementInput.Scope("selected",List.of("source-task"));var budget=new OntologyRefinementInput.Budget("bounded",4,1,0);
    var loop=new OntologyRecordCorrectionLoop(store);ArrayNode goals=N.arrayNode().add(goal);
    ObjectNode report=loop.executeScopedLive(run,scope,budget,shared,refiner,goals,4);
    assertThat(sent).hasSize(2);assertThat(sent.get(0).taskId()).isNotEqualTo(sent.get(1).taskId());
    assertThat(sent.get(0).presentedPrompt()).isEqualTo(sent.get(1).presentedPrompt());
    assertThat(sent.get(0).untrustedInputJson()).isEqualTo(sent.get(1).untrustedInputJson());
    assertThat(sent.get(0).outputJsonSchema()).isEqualTo(sent.get(1).outputJsonSchema());
    assertThat(loop.restoreCompletedNativeReviewBatch(run,scope,budget,shared,goals,4).path("sessions")).isEqualTo(report.path("sessions"));
    assertThat(sent).hasSize(2);
    var observations=OntologyRecordCorrectionLoop.reopenScopedLiveObservations(store,run,goals,report,shared,4);
    assertThat(observations.at("/0/sourceTaskRef").asText()).isEqualTo("source-task");
    assertThat(JSON.encodeCanonical(observations).size()).isPositive();
  }

  @Test void formalCandidateProjectionKeepsBothAnswersAndLeavesMissingSideIncomplete() throws Exception {
    ArrayNode goals=N.arrayNode().add(goal()),sessions=N.arrayNode();ObjectNode session=sessions.addObject().put("sessionRef","scope:one");
    ArrayNode readings=session.putArray("readings");
    for(String stage:List.of("READ","CHECK")) {
      ObjectNode row=readings.addObject(),outcome=row.putObject("outcome").put("taskKey",stage.toLowerCase());
      outcome.putObject("metadata").putObject("sourceMap").putObject("scopedReadingTask").put("stage",stage);
      ObjectNode response=answer(stage.toLowerCase());
      if(stage.equals("READ"))((ArrayNode)response.at("/ontology/entities")).add(record("Unreviewed candidate"));
      outcome.set("response",response);
    }
    Method method=OntologyReviewedComposition.class.getDeclaredMethod("preciseCandidateViews",ArrayNode.class,ArrayNode.class);method.setAccessible(true);
    ArrayNode result=(ArrayNode)method.invoke(null,goals,sessions);
    assertThat(result.at("/0/reading/candidate/ontology/entities")).hasSize(1);
    assertThat(result.at("/0/independentReading/candidate/ontology/entities")).isEmpty();
    assertThat(result.at("/0/adoption").asText()).isEqualTo("NOT_APPLIED");
    assertThat(result.at("/0/pairState").asText()).isEqualTo("TWO_INDEPENDENT_CANDIDATES");
    readings.remove(1);result=(ArrayNode)method.invoke(null,goals,sessions);
    assertThat(result.at("/0/pairState").asText()).isEqualTo("INCOMPLETE");
    assertThat(result.at("/0/reading/candidate/ontology/entities")).hasSize(1);
  }

  @org.junit.jupiter.params.ParameterizedTest
  @org.junit.jupiter.params.provider.ValueSource(ints={0,1,2,3,4,5})
  void twoIndependentCandidateSetsAreSavedAndRestoredWithoutAdoptionOrRedispatch(int checkFailure) throws Exception {
    boolean independent=checkFailure>=3;int failureKind=checkFailure%3;
    ObjectNode selectedGoal=independent?sourceScopeGoal():goal();
    var run=new AnalysisRunId("analysis-run:"+"9".repeat(64));
    var store=new PrivateModelJobResultStore(journal,run,"ontology-refinement");
    var prior=store.bindOntologyReadingBudget("a".repeat(64),List.of("b".repeat(64)),4,1);
    var grant=N.objectNode().put("schemaVersion","ontology-authorized-reading-campaign").put("authorizationId","c".repeat(64))
        .put("journalRootSha256",OntologyPublicationSupport.sha256Hex(journal.toRealPath().toString().getBytes(java.nio.charset.StandardCharsets.UTF_8)))
        .put("sourceBasisSha256",prior.sourceBasisSha256()).put("priorCohortId",prior.cohortId())
        .put("priorSnapshotSha256",hash(store.ontologyReadingBudget(prior))).put("maxNewStarts",4).put("maxConcurrency",1);
    grant.putArray("entryIds").add("b".repeat(64));var shared=store.bindAuthorizedReadingCampaign(prior,grant);
    AtomicInteger calls=new AtomicInteger();List<ObjectNode> sent=new ArrayList<>();
    StructuredModelProvider provider=new StructuredModelProvider() {
      public StructuredModelResponse generate(StructuredModelRequest request){throw new AssertionError("raw required");}
      public StructuredModelResponse generate(StructuredModelRequest request,Consumer<StructuredModelRawCapture> observer){
        ObjectNode input=(ObjectNode)JSON.parseStrictJson(request.untrustedInputJson());
        assertThat(input.has("actualProposal")).isFalse();assertThat(input.toString()).doesNotContain("FIRST_PRIVATE_CANDIDATE");sent.add(input);
        int sequence=calls.incrementAndGet();
        if(sequence==2&&failureKind==1)throw new StructuredModelProviderFailure("UNKNOWN",true,true,"SIMULATED_TERMINAL_FAILURE",null);
        String resultTask=independent?selectedGoal.at("/input/scope/outputTaskRef").asText():request.taskId();
        ObjectNode answer=answer(resultTask);if(sequence==1)((ArrayNode)answer.at("/ontology/entities")).add(record("FIRST_PRIVATE_CANDIDATE"));
        if(sequence==2&&failureKind==2) {
          ObjectNode malformed=record("UNRESOLVED_REFERENCE");
          ((ArrayNode)malformed.path("relatedRefs")).add(ref(resultTask,"entities",99));
          ((ArrayNode)answer.at("/ontology/entities")).add(malformed);
        }
        var raw=JSON.encodeCanonical(answer);observer.accept(StructuredModelRawCapture.fromActual(raw));
        return new StructuredModelResponse(raw,new ModelRuntimeIdentityV1("scripted","luna","low","read-only"));
      }
    };
    var refiner=new OntologyBusinessRefiner(provider,new BoundedModelJobExecutor(1,Map.of("ontology-refinement",1)),store);
    ArrayNode goals=N.arrayNode().add(selectedGoal);var scope=new OntologyRefinementInput.Scope("selected",List.of("source-task"));
    var budget=new OntologyRefinementInput.Budget("bounded",4,1,0);var loop=new OntologyRecordCorrectionLoop(store);
    ObjectNode report=loop.executeScopedLive(run,scope,budget,shared,refiner,goals,4);
    assertThat(calls).hasValue(2);assertThat(report.at("/sessions/0/readings")).hasSize(failureKind==0?2:1);
    if(independent)assertThat(sent.get(1)).isEqualTo(sent.get(0));
    ObjectNode left=sent.get(0).deepCopy(),right=sent.get(1).deepCopy();left.remove("taskRef");right.remove("taskRef");assertThat(right).isEqualTo(left);
    assertThat(report.at("/sessions/0/readings/0/outcome/response/ontology/entities")).hasSize(1);
    if(failureKind==0)assertThat(report.at("/sessions/0/readings/1/outcome/response/ontology/entities")).isEmpty();
    ObjectNode restored=loop.restoreCompletedNativeReviewBatch(run,scope,budget,shared,goals,4);
    assertThat(restored.path("sessions")).isEqualTo(report.path("sessions"));assertThat(restored.path("newModelStarts").asInt()).isZero();assertThat(calls).hasValue(2);
    ArrayNode observations=OntologyRecordCorrectionLoop.reopenScopedLiveObservations(store,run,goals,report,shared,4);
    assertThat(observations.at("/0/sourceTaskRef").asText()).isEqualTo("source-task");
    assertThat(observations.get(0).has("questions")).isFalse();
    assertThat(JSON.encodeCanonical(observations).size()).isPositive();
  }

  @Test void legitimateEmptyReadingCanProduceMultipleNewCandidatesAndUnknown() {
    ObjectNode goal=goal();
    var prepared=OntologyRefinementMaterial.prepareScopedLive("READ",(ObjectNode)goal.path("input"),(ObjectNode)goal.path("sourceMap"));
    assertThat(prepared.input().at("/firstReadingAnswer/ontology/entities")).isEmpty();
    assertThat(prepared.schema().path("properties").has("ontology")).isTrue();
    ObjectNode result=answer(prepared.request().taskId());
    ObjectNode ontology=(ObjectNode)result.path("ontology");
    ((ArrayNode)ontology.path("entities")).add(record("person"));
    ((ArrayNode)ontology.path("entities")).add(record("project"));
    for(String role:List.of("participation","approval")) {
      ObjectNode relation=record(role);relation.set("fromEntityRef",ref(result.path("taskRef").asText(),"entities",0));
      relation.set("toEntityRef",ref(result.path("taskRef").asText(),"entities",1));
      ((ArrayNode)ontology.path("relations")).add(relation);
    }
    ((ArrayNode)result.at("/scopeAssessment/limitations")).add("Business meaning remains uncertain");
    assertThat(OntologyRefinementMaterial.parseScopedLive(prepared,JSON.encodeCanonical(result))).isEqualTo(result);
    ObjectNode empty=answer(prepared.request().taskId());
    assertThat(OntologyRefinementMaterial.parseScopedLive(prepared,JSON.encodeCanonical(empty))).isEqualTo(empty);
  }

  @Test void nonexistentAddressAndUnprovidedSourceAreStructuralErrorsNotSemanticRules() {
    ObjectNode goal=goal();
    var p=OntologyRefinementMaterial.prepareScopedLive("READ",(ObjectNode)goal.path("input"),(ObjectNode)goal.path("sourceMap"));
    ObjectNode a=answer(p.request().taskId()),entity=record("Uncertain object");
    ((ArrayNode)entity.path("relatedRefs")).add(ref(p.request().taskId(),"entities",99));
    ((ArrayNode)a.at("/ontology/entities")).add(entity);
    assertThatThrownBy(()->OntologyRefinementMaterial.parseScopedLive(p,JSON.encodeCanonical(a))).isInstanceOf(IllegalArgumentException.class);
    ((ArrayNode)entity.path("relatedRefs")).removeAll();
    entity.withArray("evidence").addObject().put("sourceRef","S999").put("quote","not provided")
        .put("contextBefore","").put("contextAfter","");
    assertThatThrownBy(()->OntologyRefinementMaterial.parseScopedLive(p,JSON.encodeCanonical(a))).isInstanceOf(IllegalArgumentException.class);
  }

  @Test void changedSourceMaterialIsRejectedBeforeProvider() {
    ObjectNode goal=goal();
    ((ObjectNode)goal.at("/input/evidenceMaterial/task")).put("taskRef","other-source-task");
    assertThatThrownBy(()->OntologyRefinementMaterial.prepareScopedLive("READ",(ObjectNode)goal.path("input"),(ObjectNode)goal.path("sourceMap")))
        .isInstanceOf(IllegalArgumentException.class);
    assertThatThrownBy(()->OntologyRefinementMaterial.prepareScopedLive("CORRECT",(ObjectNode)goal().path("input"),(ObjectNode)goal().path("sourceMap")))
        .isInstanceOf(IllegalArgumentException.class);
  }

  @Test void preciseScopeIncludesValidEmptyAnswerButNotMissingResponse() throws Exception {
    ObjectNode directory=N.objectNode();directory.putObject("checkpoint");directory.putArray("records");
    directory.putArray("tasks").addObject().put("taskRef","empty").put("kind","LOCAL").put("disposition","NO_REGISTERED_RECORDS");
    directory.withArray("tasks").addObject().put("taskRef","failed").put("kind","LOCAL").put("disposition","NO_PARSED_RESPONSE");
    Method method=OntologySecondReadingScopePlanner.class.getDeclaredMethod("planDirectory",ObjectNode.class,Map.class,boolean.class);
    method.setAccessible(true);
    ObjectNode draft=(ObjectNode)method.invoke(null,directory,Map.of("empty",Set.of("empty"),"failed",Set.of("failed")),true);
    assertThat(draft.path("scopes")).hasSize(1);
    assertThat(draft.at("/scopes/0/taskRefs/0").asText()).isEqualTo("empty");
    assertThat(draft.at("/blockedTasks/0/reason").asText()).isEqualTo("NO_PARSED_RESPONSE");
  }

  static ObjectNode goal() {
    ObjectNode material=N.objectNode();material.putObject("task").put("taskRef","source-task").put("kind","LOCAL");
    material.putArray("sourceUnits").addObject().put("unitRef","S1").put("bodyRef","B1");
    material.putArray("bodyStore").addObject().put("bodyRef","B1").put("text","select person_id, project_id from participation");
    material.putArray("uses").addObject().put("useRef","U1");material.putArray("necessaryLinks");material.putArray("technicalGaps");
    ObjectNode first=answer("source-task");first.put("kind","LOCAL");
    ObjectNode input=N.objectNode().put("schemaVersion",CONTRACT).put("taskRef","read-task").put("scopeRef","scope:one").put("sourceBasis","a".repeat(64));
    input.set("evidenceMaterial",material);input.set("firstReadingAnswer",first);
    ObjectNode map=N.objectNode().put("nativeMemberReviewContract",CONTRACT).put("nativeReadingRepresentation","use-and-source-context");
    ObjectNode task=map.putObject("scopedReadingTask").put("taskKey","read-task").put("stage","READ").put("scopeRef","scope:one")
        .put("protocolVersion","issue-guided-native-review");task.putArray("scopeTaskRefs").add("source-task");
    task.putObject("modelConfiguration").put("model","luna").put("reasoningEffort","low").put("serviceTier","default").put("fastMode",false);
    ObjectNode authority=map.putObject("preciseReadingAuthority").put("materialTaskRef","source-task")
        .put("modelEvidenceSha256",hash(material)).put("firstReadingAnswerSha256",hash(first));
    authority.putArray("sourceRefs").add("S1");authority.putArray("useRefs").add("U1");authority.putArray("validReferenceCatalog");
    ObjectNode goal=N.objectNode().put("scopeRef","scope:one").put("initialStage","READ").putNull("stableIdentity").put("nextRound",1);
    goal.set("input",input);goal.set("sourceMap",map);return goal;
  }

  static ObjectNode answer(String task) {
    ObjectNode a=N.objectNode().put("kind","PRECISE_SECOND_READING").put("taskRef",task),o=a.putObject("ontology");
    for(String c:List.of("entities","identities","properties","relations","actions","rules","processes","dimensions","measures","metrics"))o.putArray(c);
    ObjectNode s=a.putObject("scopeAssessment");s.putArray("readUseRefs").add("U1");s.putArray("unresolvedScope");s.putArray("limitations");a.putArray("unknowns");return a;
  }
  static ObjectNode record(String name) {
    ObjectNode r=N.objectNode().put("businessName",name).put("meaning","Unreviewed model interpretation");
    for(String f:List.of("relatedRefs","conditions","evidence","limitations","details"))r.putArray(f);return r;
  }
  static ObjectNode ref(String task,String category,int i) { return N.objectNode().put("taskRef",task).put("category",category).put("path","/ontology/"+category+"/"+i); }
  static String hash(ObjectNode value) { return OntologyPublicationSupport.sha256Hex(JSON.encodeCanonical(value).copyToByteArray()); }
}
