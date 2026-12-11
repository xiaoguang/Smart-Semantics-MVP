package org.sourceanalysis.app.analysis.knowledge;

import static org.assertj.core.api.Assertions.*;
import com.fasterxml.jackson.databind.node.*;
import java.nio.file.Path;
import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.sourceanalysis.app.adapter.provider.*;
import org.sourceanalysis.app.analysis.interpretation.ModelRuntimeIdentityV1;
import org.sourceanalysis.app.artifact.*;
import org.sourceanalysis.app.runtime.modeljob.*;

class OntologySupplementalCorrectionDispatchTest {
  static final CanonicalJsonCodec C=new CanonicalJsonCodec();static final JsonNodeFactory N=JsonNodeFactory.instance;
  @TempDir Path directory;

  @Test void onlyStoreBoundFourthAttemptReachesProviderAndSavedRecoveryDoesNotStartAgain() throws Exception {
    var f=fixture(directory);var attempt=supplementalAttempt(f);var calls=new AtomicInteger();
    var refiner=new OntologyBusinessRefiner(provider(calls,f.proposal),new BoundedModelJobExecutor(1,Map.of("ontology-refinement",1)),f.store);
    var scope=new OntologyRefinementInput.Scope("neutral-scope",List.of("local:neutral"));var budget=new OntologyRefinementInput.Budget("neutral-supplement",2,1,0);
    var result=refiner.executeScopedLive(scope,budget,List.of(f.prepared),Map.of(f.prepared.request().taskId(),attempt),f.budget).get(0).toJson();
    assertThat(calls).hasValue(1);assertThat(result.at("/metadata/structureValid").asBoolean()).isTrue();assertThat(result.at("/metadata/requestEnded").asBoolean()).isTrue();
    assertThat(f.store.ontologySupplementalCorrectionSnapshot(f.token).path("usedAttempts").asInt()).isEqualTo(4);
    assertThat(f.store.ontologyRefinementRecordAttemptSnapshot(attempt.stableIdentity(),3).path("usedAttempts").asInt()).isEqualTo(3);
    refiner.executeScopedLive(scope,budget,List.of(f.prepared),Map.of(f.prepared.request().taskId(),attempt),f.budget);
    assertThat(calls).hasValue(1);assertThat(f.store.ontologyReadingBudget(f.budget).path("reservedStarts").asInt()).isEqualTo(4);
    assertThat(new String(f.prepared.request().untrustedInputJson().copyToByteArray(),java.nio.charset.StandardCharsets.UTF_8)).doesNotContain(f.descriptor.path("authorizationSha256").asText());
  }

  @Test void authorizedSuccessorChargesOnlyItsBudgetAndKeepsOriginalFourthSlotHistory()throws Exception {
    var f=fixture(directory);byte[] oldLimits=java.nio.file.Files.readAllBytes(directory.resolve("ontology-reading-budgets-v2").resolve(f.budget.cohortId()).resolve("limits.json"));
    ObjectNode grant=N.objectNode().put("schemaVersion","ontology-authorized-reading-campaign").put("authorizationId","7".repeat(64)).put("journalRootSha256",OntologyPublicationSupport.sha256Hex(directory.toRealPath().toString().getBytes(java.nio.charset.StandardCharsets.UTF_8))).put("sourceBasisSha256",f.budget.sourceBasisSha256()).put("priorCohortId",f.budget.cohortId()).put("priorSnapshotSha256",OntologyActualUseReadbackTest.hash(f.store.ontologyReadingBudget(f.budget))).put("maxNewStarts",20).put("maxConcurrency",1);f.budget.entryIds().forEach(grant.putArray("entryIds")::add);
    var child=f.store.bindAuthorizedReadingCampaign(f.budget,grant);var calls=new AtomicInteger();var refiner=new OntologyBusinessRefiner(provider(calls,f.proposal),new BoundedModelJobExecutor(1,Map.of("ontology-refinement",1)),f.store);var attempt=supplementalAttempt(f);
    refiner.executeScopedLive(new OntologyRefinementInput.Scope("scope",List.of("local:neutral")),new OntologyRefinementInput.Budget("run-only-one",2,1,0),List.of(f.prepared),Map.of(f.prepared.request().taskId(),attempt),child);
    assertThat(calls).hasValue(1);assertThat(f.store.ontologyReadingBudget(child).path("reservedStarts").asInt()).isEqualTo(1);assertThat(f.store.ontologyReadingBudget(f.budget).path("reservedStarts").asInt()).isEqualTo(3);
    assertThat(java.nio.file.Files.readAllBytes(directory.resolve("ontology-reading-budgets-v2").resolve(f.budget.cohortId()).resolve("limits.json"))).containsExactly(oldLimits);
    assertThat(f.store.ontologySupplementalCorrectionSnapshot(f.token).path("usedAttempts").asInt()).isEqualTo(4);assertThat(f.store.ontologyRefinementRecordAttemptSnapshot(f.token.stableIdentity(),3).path("usedAttempts").asInt()).isEqualTo(3);
    var slot=(ObjectNode)C.parseStrictJson(ImmutableBytes.copyOf(java.nio.file.Files.readAllBytes(directory.resolve("ontology-refinement-supplemental-corrections").resolve(f.token.stableIdentity()).resolve("slot.json"))));assertThat(slot.path("cohortId").asText()).isEqualTo(child.cohortId());assertThat(f.token.descriptor().path("cohortId").asText()).isEqualTo(f.budget.cohortId());
    assertThatThrownBy(()->f.store.reserveOntologySupplementalCorrectionStart(child,f.token,f.store.ontologyReadingAttemptKey("ontology-refinement","fifth","1".repeat(64)),"fifth","1".repeat(64))).isInstanceOf(RuntimeException.class);
    assertThatThrownBy(()->f.store.reserveOntologyReadingStart(f.budget,"2".repeat(64))).hasMessageContaining("SEALED");
  }
  @Test void authorizedGrandchildKeepsTheOriginalFourthSlotAndCannotSpendSealedIntermediateBalance()throws Exception {
    var f=fixture(directory);var child=f.store.bindAuthorizedReadingCampaign(f.budget,successorGrant(f,"7".repeat(64)));
    var grant=successorGrant(f,"8".repeat(64)).put("priorCohortId",child.cohortId())
        .put("priorSnapshotSha256",OntologyActualUseReadbackTest.hash(f.store.ontologyReadingBudget(child))).put("maxNewStarts",4);
    var leaf=f.store.bindAuthorizedReadingCampaign(child,grant);var old=f.store.ontologyReadingBudget(f.budget);var middle=f.store.ontologyReadingBudget(child);
    var calls=new AtomicInteger();var refiner=new OntologyBusinessRefiner(provider(calls,f.proposal),new BoundedModelJobExecutor(1,Map.of("ontology-refinement",1)),f.store);
    var attempt=supplementalAttempt(f);var scope=new OntologyRefinementInput.Scope("scope",List.of("local:neutral"));var limit=new OntologyRefinementInput.Budget("one",2,1,0);
    f.store.verifyOntologyReadingBudgetContinuation(f.budget,leaf);
    refiner.executeScopedLive(scope,limit,List.of(f.prepared),Map.of(f.prepared.request().taskId(),attempt),leaf);
    assertThat(calls).hasValue(1);assertThat(f.store.ontologyReadingBudget(leaf).path("reservedStarts").asInt()).isEqualTo(1);
    assertThat(f.store.ontologyReadingBudget(f.budget)).isEqualTo(old);assertThat(f.store.ontologyReadingBudget(child)).isEqualTo(middle);
    assertThat(f.store.ontologySupplementalCorrectionSnapshot(f.token).path("usedAttempts").asInt()).isEqualTo(4);
    refiner.executeScopedLive(scope,limit,List.of(f.prepared),Map.of(f.prepared.request().taskId(),attempt),leaf);assertThat(calls).hasValue(1);
    assertThatThrownBy(()->f.store.reserveOntologySupplementalCorrectionStart(leaf,f.token,f.store.ontologyReadingAttemptKey("ontology-refinement","fifth","1".repeat(64)),"fifth","1".repeat(64))).isInstanceOf(RuntimeException.class);
    assertThatThrownBy(()->f.store.reserveOntologyReadingStart(child,"2".repeat(64))).hasMessageContaining("SEALED");
  }

  @Test void intermediateAuthorizationOrSealDriftCannotReachTheGrandchildProvider()throws Exception {
    var f=fixture(directory);var child=f.store.bindAuthorizedReadingCampaign(f.budget,successorGrant(f,"7".repeat(64)));
    var grant=successorGrant(f,"8".repeat(64)).put("priorCohortId",child.cohortId())
        .put("priorSnapshotSha256",OntologyActualUseReadbackTest.hash(f.store.ontologyReadingBudget(child))).put("maxNewStarts",4);
    var leaf=f.store.bindAuthorizedReadingCampaign(child,grant);var calls=new AtomicInteger();
    var refiner=new OntologyBusinessRefiner(provider(calls,f.proposal),new BoundedModelJobExecutor(1,Map.of("ontology-refinement",1)),f.store);
    for(String name:List.of("campaign-authorization.json","sealed-by-campaign.json")) {
      Path file=directory.resolve("ontology-reading-budgets-v2").resolve(child.cohortId()).resolve(name);
      byte[] original=java.nio.file.Files.readAllBytes(file);var changed=(ObjectNode)C.parseStrictJson(ImmutableBytes.copyOf(original));
      changed.put("priorSnapshotSha256","0".repeat(64));java.nio.file.Files.write(file,C.encodeCanonical(changed).copyToByteArray());
      try {
        assertThatThrownBy(()->refiner.executeScopedLive(new OntologyRefinementInput.Scope("scope",List.of("local:neutral")),
            new OntologyRefinementInput.Budget("one",2,1,0),List.of(f.prepared),Map.of(f.prepared.request().taskId(),supplementalAttempt(f)),leaf))
            .isInstanceOf(RuntimeException.class);
        assertThat(calls).hasValue(0);
      } finally {java.nio.file.Files.write(file,original);}
    }
    assertThat(f.store.ontologyReadingBudget(leaf).path("reservedStarts").asInt()).isZero();
  }

  @Test void successorCannotChangeHistoryUseAnUnrelatedBudgetOrBorrowAnotherSuccessorSlot()throws Exception {
    var f=fixture(directory);var grant=successorGrant(f,"7".repeat(64));var child=f.store.bindAuthorizedReadingCampaign(f.budget,grant);
    var unrelated=f.store.bindOntologyReadingBudget("d".repeat(64),List.of("entry:neutral"),20,1);
    assertThatThrownBy(()->f.store.verifyOntologySupplementalCorrectionBinding(f.token,unrelated)).isInstanceOf(RuntimeException.class);
    String task="fourth-child",fp="8".repeat(64);f.store.reserveOntologySupplementalCorrectionStart(child,f.token,f.store.ontologyReadingAttemptKey("ontology-refinement",task,fp),task,fp);
    Path slotPath=directory.resolve("ontology-refinement-supplemental-corrections").resolve(f.token.stableIdentity()).resolve("slot.json");var slot=(ObjectNode)C.parseStrictJson(ImmutableBytes.copyOf(java.nio.file.Files.readAllBytes(slotPath)));slot.put("cohortId",unrelated.cohortId());java.nio.file.Files.write(slotPath,C.encodeCanonical(slot).copyToByteArray());
    assertThatThrownBy(()->f.store.ontologySupplementalCorrectionSnapshot(f.token)).isInstanceOf(RuntimeException.class);
    assertThat(f.store.ontologyReadingBudget(child).path("reservedStarts").asInt()).isEqualTo(1);
  }

  @Test void occupiedFourthSlotDoesNotBecomeAvailableInAnAuthorizedSuccessor()throws Exception {
    var f=fixture(directory);String task="original-fourth",fp="8".repeat(64),key=f.store.ontologyReadingAttemptKey("ontology-refinement",task,fp);
    f.store.reserveOntologySupplementalCorrectionStart(f.budget,f.token,key,task,fp);f.store.observeOntologyReadingStart(f.budget,key);f.store.finishOntologyReadingStart(f.budget,key,true);
    var child=f.store.bindAuthorizedReadingCampaign(f.budget,successorGrant(f,"7".repeat(64)));
    assertThatThrownBy(()->f.store.reserveOntologySupplementalCorrectionStart(child,f.token,f.store.ontologyReadingAttemptKey("ontology-refinement","new-fifth","9".repeat(64)),"new-fifth","9".repeat(64))).hasMessageContaining("ATTEMPTS_EXHAUSTED");
    assertThat(f.store.ontologySupplementalCorrectionSnapshot(f.token).path("usedAttempts").asInt()).isEqualTo(4);assertThat(f.store.ontologyReadingBudget(child).path("reservedStarts").asInt()).isZero();
  }

  ObjectNode successorGrant(Fixture f,String id)throws Exception {
    var grant=N.objectNode().put("schemaVersion","ontology-authorized-reading-campaign").put("authorizationId",id).put("journalRootSha256",OntologyPublicationSupport.sha256Hex(directory.toRealPath().toString().getBytes(java.nio.charset.StandardCharsets.UTF_8))).put("sourceBasisSha256",f.budget.sourceBasisSha256()).put("priorCohortId",f.budget.cohortId()).put("priorSnapshotSha256",OntologyActualUseReadbackTest.hash(f.store.ontologyReadingBudget(f.budget))).put("maxNewStarts",20).put("maxConcurrency",1);var entries=grant.putArray("entryIds");f.budget.entryIds().forEach(entries::add);return grant;
  }

  @Test void currentContextKeepsItsEvidenceCohortWhileDispatchUsesTheVerifiedChild()throws Exception {
    var f=fixture(directory);var child=f.store.bindAuthorizedReadingCampaign(f.budget,successorGrant(f,"7".repeat(64)));var context=OntologySavedCorrectionRecheckTest.context(f);
    java.lang.reflect.Method bridge;try{bridge=context.getClass().getMethod("withDispatchBudget",PrivateModelJobResultStore.class,PrivateModelJobResultStore.ReadingBudgetBinding.class,PrivateModelJobResultStore.ReadingBudgetBinding.class);}catch(NoSuchMethodException missing){throw new AssertionError("Current evidence owner must remain old while dispatch authenticates its authorized child",missing);}
    var bound=(OntologyReviewedComposition.NativeCurrentCorrectionContext)bridge.invoke(context,f.store,f.budget,child);assertThat(bound.preparedGoals().at("/0/sourceMap/nativeDispatchBudget/priorBudget/cohortId").asText()).isEqualTo(f.budget.cohortId());assertThat(bound.preparedGoals().at("/0/sourceMap/nativeDispatchBudget/dispatchBudget/cohortId").asText()).isEqualTo(child.cohortId());
    var check=context.getClass().getDeclaredMethod("requireCurrentDispatchBudget",PrivateModelJobResultStore.class,PrivateModelJobResultStore.ReadingBudgetBinding.class);check.setAccessible(true);check.invoke(bound,f.store,child);
    var unrelated=f.store.bindOntologyReadingBudget("e".repeat(64),List.of("entry:neutral"),20,1);assertThatThrownBy(()->check.invoke(bound,f.store,unrelated)).hasCauseInstanceOf(RuntimeException.class);
    assertThat(context.preparedGoals().at("/0/sourceMap/nativeDispatchBudget").isMissingNode()).isTrue();assertThat(f.store.ontologyReadingBudget(child).path("reservedStarts").asInt()).isZero();
  }

  @Test void ordinaryFourthForeignBindingAndChangedAllowanceFailBeforeProvider() throws Exception {
    var f=fixture(directory);assertThatThrownBy(()->new OntologyBusinessRefiner.RecordCorrectionAttempt(f.token.stableIdentity(),4)).isInstanceOf(IllegalArgumentException.class);
    var attempt=supplementalAttempt(f);var other=new PrivateModelJobResultStore(directory,AnalysisRunId.parse("analysis-run:"+"d".repeat(64)),"ontology-refinement");
    var calls=new AtomicInteger();var refiner=new OntologyBusinessRefiner(provider(calls,f.proposal),new BoundedModelJobExecutor(1,Map.of("ontology-refinement",1)),other);
    assertThatThrownBy(()->refiner.executeScopedLive(new OntologyRefinementInput.Scope("scope",List.of("local:neutral")),new OntologyRefinementInput.Budget("p",2,1,0),List.of(f.prepared),Map.of(f.prepared.request().taskId(),attempt),f.budget)).isInstanceOf(RuntimeException.class);
    assertThat(calls).hasValue(0);
    ObjectNode changed=f.prepared.sourceMap();((ObjectNode)changed.path("nativeSupplementalCorrectionAllowance")).put("authorizationSha256","e".repeat(64));var bad=new OntologyRefinementInput.PreparedRead(f.prepared.request(),f.prepared.input(),f.prepared.schema(),changed,f.prepared.presentedUtf8Bytes());
    var owner=new OntologyBusinessRefiner(provider(calls,f.proposal),new BoundedModelJobExecutor(1,Map.of("ontology-refinement",1)),f.store);
    assertThatThrownBy(()->owner.executeScopedLive(new OntologyRefinementInput.Scope("scope",List.of("local:neutral")),new OntologyRefinementInput.Budget("p",2,1,0),List.of(bad),Map.of(bad.request().taskId(),attempt),f.budget)).isInstanceOf(RuntimeException.class);
    assertThat(calls).hasValue(0);
  }

  @Test void supplementalPairAndRejectedLastPairBothReopenWithoutCreatingFifthCandidate() throws Exception {
    for(boolean reject:List.of(false,true)) {
      var f=fixture(directory.resolve(reject?"rejected":"accepted"));var calls=new AtomicInteger();
      ObjectNode goal=N.objectNode().put("scopeRef",f.prepared.input().path("scopeRef").asText()).put("initialStage","CORRECT").put("stableIdentity",f.token.stableIdentity()).put("nextRound",4);
      goal.set("input",f.prepared.input());ObjectNode map=f.prepared.sourceMap();map.remove("recordCorrection");map.putArray("supplementAuthorization");goal.set("sourceMap",map);
      var source=new StructuredModelProvider(){public StructuredModelResponse generate(StructuredModelRequest request){throw new AssertionError();}public StructuredModelResponse generate(StructuredModelRequest request,Consumer<StructuredModelRawCapture> observer){calls.incrementAndGet();ObjectNode answer;
        if(request.taskKind().equals("ONTOLOGY_SCOPED_CORRECTION"))answer=f.proposal.deepCopy().put("taskRef",request.taskId());
        else {var checkMap=map.deepCopy();((ObjectNode)checkMap.path("scopedReadingTask")).put("stage","CHECK").put("taskKey",request.taskId());var checkInput=(ObjectNode)C.parseStrictJson(request.untrustedInputJson());var checked=OntologyRefinementMaterial.prepareScopedLive("CHECK",checkInput,checkMap);answer=OntologyActualUseReadbackTest.accept(checked);((ObjectNode)answer.at("/recordReview/knownIssueDispositions")).put("issue:missing","RESOLVED");
          if(reject){((ObjectNode)answer.at("/semanticChecks/~1formula")).put("decision","REJECT");((ObjectNode)answer.path("recordReview")).put("decision","REJECT");((ArrayNode)answer.at("/recordReview/remainingIssues")).addObject().put("fieldPath","/formula/operands/1").put("problemCode","FIXTURE_EDITABLE_ROLE_ERROR").put("problem","synthetic final-round semantic rejection");}}
        var raw=C.encodeCanonical(answer);observer.accept(StructuredModelRawCapture.fromActual(raw));return new StructuredModelResponse(raw,new ModelRuntimeIdentityV1("scripted","luna","low","read-only"));}};
      var refiner=new OntologyBusinessRefiner(source,new BoundedModelJobExecutor(1,Map.of("ontology-refinement",1)),f.store);var goals=N.arrayNode().add(goal);var run=AnalysisRunId.parse("analysis-run:"+"c".repeat(64));
      var scope=new OntologyRefinementInput.Scope("fixture-scope",List.of("local:neutral"));var budget=new OntologyRefinementInput.Budget("fixture-budget",2,1,0);var loop=new OntologyRecordCorrectionLoop(f.store);
      ObjectNode report=loop.executeScopedLive(run,scope,budget,f.budget,refiner,goals,2);
      assertThat(calls).hasValue(2);assertThat(report.path("startAttempts").asInt()).isEqualTo(2);assertThat(report.at("/dispositions/0/state").asText()).isEqualTo(reject?"CORRECTION_ALLOWANCE_EXHAUSTED":"CHECKED");
      var reopened=OntologyRecordCorrectionLoop.reopenScopedLiveSessions(f.store,run,goals,report);assertThat(reopened.get(0).path("readings")).hasSize(2);
      assertThat(OntologyRecordCorrectionLoop.reopenScopedLiveObservations(f.store,run,goals,report,2)).hasSize(1);
      ObjectNode saved=loop.executeScopedLive(run,scope,budget,f.budget,refiner,goals,2);assertThat(calls).hasValue(2);assertThat(saved.path("newModelStarts").asInt()).isZero();
      assertThat(f.store.ontologyReadingBudget(f.budget).path("reservedStarts").asInt()).isEqualTo(5);
    }
  }

  @Test void fourthDecisionAndOriginRequireTheSameRegisteredSupplementalBinding() throws Exception {
    var f=fixture(directory);var map=f.prepared.sourceMap();map.putObject("nativeCorrectionOrigin").put("recordRef","record:neutral");
    var goal=N.objectNode().put("scopeRef",f.prepared.input().path("scopeRef").asText()).put("initialStage","CORRECT").put("stableIdentity",f.token.stableIdentity()).put("nextRound",1);goal.set("input",f.prepared.input());goal.set("sourceMap",map);
    var expected=goal.deepCopy().put("nextRound",4);var decisions=N.objectNode().put("schemaVersion","native-confirmed-record-target-decisions");var target=decisions.putArray("targets").addObject().put("stableIdentity",f.token.stableIdentity()).put("recordRef","record:neutral").put("nextRound",4).put("goalSha256",OntologyActualUseReadbackTest.hash(expected));
    var regenerate=OntologyReviewedComposition.class.getDeclaredMethod("nativeGoalsAtDecisions",ArrayNode.class,ObjectNode.class);regenerate.setAccessible(true);
    assertThat((ArrayNode)regenerate.invoke(null,N.arrayNode().add(goal),decisions)).containsExactly(expected);
    target.put("nextRound",5);assertThatThrownBy(()->regenerate.invoke(null,N.arrayNode().add(goal),decisions)).hasCauseInstanceOf(IllegalArgumentException.class);target.put("nextRound",4);
    var ordinary=goal.deepCopy();((ObjectNode)ordinary.path("sourceMap")).remove("nativeSupplementalCorrectionAllowance");assertThatThrownBy(()->regenerate.invoke(null,N.arrayNode().add(ordinary),decisions)).hasCauseInstanceOf(IllegalArgumentException.class);
    var origin=OntologyReviewedComposition.class.getDeclaredMethod("nativeCorrectionAttemptOrigin",PrivateModelJobResultStore.class,ObjectNode.class,int.class);origin.setAccessible(true);
    assertThat((java.util.Optional<?>)origin.invoke(null,f.store,expected,4)).isEmpty();
    String fp="9".repeat(64),task="origin-fourth";f.store.reserveOntologySupplementalCorrectionStart(f.budget,f.token,f.store.ontologyReadingAttemptKey("ontology-refinement",task,fp),task,fp);
    var fourth=(ObjectNode)((java.util.Optional<?>)origin.invoke(null,f.store,expected,4)).orElseThrow();assertThat(fourth.path("taskKey").asText()).isEqualTo(task);
    assertThat((java.util.Optional<?>)origin.invoke(null,f.store,expected,3)).isPresent();
    assertThatThrownBy(()->origin.invoke(null,f.store,ordinary,4)).hasCauseInstanceOf(RuntimeException.class);
  }

  @Test void mechanismAcceptanceAuthenticatesActualCheckJobsRatherThanPassedFlag() throws Exception {
    var f=fixture(directory);var captured=captureMechanismGate(f);ObjectNode gate=captured.gate();
    java.lang.reflect.Method verify;try{verify=OntologyReviewedComposition.class.getDeclaredMethod("verifySupplementalMechanismGate",ObjectNode.class,PrivateModelJobResultStore.class,PrivateModelJobResultStore.ReadingBudgetBinding.class);}catch(NoSuchMethodException missing){throw new AssertionError("A supplemental allowance needs native CHECK receipt authentication, not a passed flag",missing);}verify.setAccessible(true);
    assertThat((ArrayNode)verify.invoke(null,gate,f.store,f.budget)).hasSize(2);assertThat(captured.calls()).isEqualTo(4);
    var tampered=gate.deepCopy();((ObjectNode)tampered.at("/checks/0/sourceAudit")).put("outcomeSha256","0".repeat(64));assertThatThrownBy(()->verify.invoke(null,tampered,f.store,f.budget)).hasCauseInstanceOf(RuntimeException.class);
    var duplicate=gate.deepCopy();((ArrayNode)duplicate.path("checks")).set(1,duplicate.at("/checks/0").deepCopy());assertThatThrownBy(()->verify.invoke(null,duplicate,f.store,f.budget)).hasCauseInstanceOf(RuntimeException.class);
    assertThatThrownBy(()->verify.invoke(null,N.objectNode().put("gatePassed",true),f.store,f.budget)).hasCauseInstanceOf(RuntimeException.class);
  }

  @Test void mechanismAcceptanceRejectsActualRawAndStartedDrift() throws Exception {
    for(boolean raw:List.of(true,false)) {
      var f=fixture(directory.resolve(raw?"raw":"started"));var gate=captureMechanismGate(f).gate();
      Path file;
      try(var paths=java.nio.file.Files.walk(directory.resolve(raw?"raw":"started"))){file=paths.filter(p->p.getFileName().toString().equals(raw?"ontology-raw.json":"ontology-started.json")).filter(p->{try{return C.parseStrictJson(ImmutableBytes.copyOf(java.nio.file.Files.readAllBytes(p))).path("taskKey").asText().equals("neutral-gate-0") || p.toString().contains("neutral-gate-0");}catch(Exception e){return false;}}).findFirst().orElseThrow();}
      ObjectNode value=(ObjectNode)C.parseStrictJson(ImmutableBytes.copyOf(java.nio.file.Files.readAllBytes(file)));
      if(raw){var body=(ObjectNode)C.parseStrictJson(ImmutableBytes.copyOf(java.util.Base64.getDecoder().decode(value.path("capturedUtf8Base64").asText())));((ObjectNode)body.path("recordReview")).put("reason","Changed captured reason");byte[] bytes=C.encodeCanonical(body).copyToByteArray();value.put("capturedUtf8Base64",java.util.Base64.getEncoder().encodeToString(bytes)).put("actualBytes",bytes.length);}
      else value.put("inputFingerprint","0".repeat(64));
      java.nio.file.Files.write(file,C.encodeCanonical(value).copyToByteArray());
      var verify=OntologyReviewedComposition.class.getDeclaredMethod("verifySupplementalMechanismGate",ObjectNode.class,PrivateModelJobResultStore.class,PrivateModelJobResultStore.ReadingBudgetBinding.class);verify.setAccessible(true);
      assertThatThrownBy(()->verify.invoke(null,gate,f.store,f.budget)).hasCauseInstanceOf(RuntimeException.class);
    }
  }

  @Test void repeatingMechanicalProblemsCannotTurnThemIntoSuccessfulSemanticNegatives() throws Exception {
    var f=fixture(directory);var gate=captureMechanismGate(f,true).gate();
    var verify=OntologyReviewedComposition.class.getDeclaredMethod("verifySupplementalMechanismGate",ObjectNode.class,PrivateModelJobResultStore.class,PrivateModelJobResultStore.ReadingBudgetBinding.class);verify.setAccessible(true);
    assertThatThrownBy(()->verify.invoke(null,gate,f.store,f.budget)).hasCauseInstanceOf(RuntimeException.class);
  }

  @Test void currentContextBindsOnlyApprovedOriginalTargetsAfterAuthenticMechanismGate() throws Exception {
    java.lang.reflect.Method bind;try{bind=OntologyReviewedComposition.NativeCurrentCorrectionContext.class.getMethod("bindSupplementalCorrections",ImmutableBytes.class,ImmutableBytes.class,ArrayNode.class,PrivateModelJobResultStore.class,PrivateModelJobResultStore.ReadingBudgetBinding.class);}catch(NoSuchMethodException missing){throw new AssertionError("Current source authority must bind the saved grant and actual mechanism captures before issuing a supplemental slot",missing);}
    var f=fixture(directory,false);var captured=captureMechanismGate(f);String stable=f.descriptor.path("stableIdentity").asText();
    ObjectNode group=N.objectNode();var in=group.putObject("input");in.set("sourceUnits",f.prepared.input().path("sourceUnits").deepCopy());var row=in.putArray("records").addObject().put("recordRef","record:neutral");row.putObject("value").set("nativeRef",f.prepared.input().at("/records/0/nativeRef"));((ObjectNode)row.path("value")).set("definition",f.prepared.input().at("/records/0/value"));
    ObjectNode map=group.putObject("sourceMap").put("nativeCurrentValidation","mechanically-grounded-actual-use");map.putObject("nativeRecordAnchors").set("record:neutral",f.prepared.sourceMap().path("nativeRepairPolicy"));var groups=N.arrayNode().add(group);
    ObjectNode directoryNode=N.objectNode().put("schemaVersion","ontology-issue-guided-native-handoff").put("sourceKey","source:neutral");directoryNode.putArray("records");directoryNode.putArray("tasks");
    var hc=OntologyNativeReadingHandoff.VerifiedNativeHandoff.class.getDeclaredConstructors()[0];hc.setAccessible(true);Object handoff=hc.newInstance(null,directoryNode,N.objectNode(),N.objectNode(),List.of(),directory);
    var original=directoryNode.withArray("records").addObject().put("recordRef","record:neutral").put("originCheckpointRef","base");original.set("nativeRef",f.prepared.input().at("/records/0/nativeRef"));original.set("nativeValue",f.prepared.input().at("/records/0/value"));directoryNode.putObject("sourceCheckpoints").putObject("base").putObject("checkpoint").putObject("moduleReceiptSha256").put("value",f.descriptor.path("originalSourceReceiptSha256").asText());
    var vc=OntologyReviewedComposition.VerifiedNativeReviews.class.getDeclaredConstructors()[0];vc.setAccessible(true);var verified=vc.newInstance(handoff,N.objectNode(),N.objectNode(),N.objectNode(),N.objectNode(),null,null,OntologyActualUseReadbackTest.hash(groups),List.of("record:neutral"));
    var cc=OntologyReviewedComposition.NativeCurrentCorrectionContext.class.getDeclaredConstructor(OntologyReviewedComposition.VerifiedNativeReviews.class,ArrayNode.class,ObjectNode.class,Map.class);cc.setAccessible(true);Object context=cc.newInstance(verified,groups,N.objectNode(),Map.of());
    ObjectNode approval=N.objectNode().put("schemaVersion","operator-approved-record-correction-addition").put("authorizationRef","user:neutral-approval").put("maxAdditionalRoundsPerTarget",1).put("requiredHistoryPreservation",true).put("sharedCohortId",f.budget.cohortId()).put("sharedTotalLimit",f.budget.maxStarts());approval.putArray("targets").addObject().put("stableIdentity",stable).set("originalQuota",f.store.ontologyRefinementRecordAttemptSnapshot(stable,3));
    var targets=N.arrayNode();targets.addObject().put("recordRef","record:neutral").put("stableIdentity",stable).put("baseHistorySha256",f.descriptor.path("baseHistorySha256").asText());
    ((ObjectNode)groups.at("/0/input")).put("unapprovedMutation",true);
    assertThatThrownBy(()->bind.invoke(context,C.encodeCanonical(approval),C.encodeCanonical(captured.gate()),targets,f.store,f.budget)).hasCauseInstanceOf(RuntimeException.class);
    ((ObjectNode)groups.at("/0/input")).remove("unapprovedMutation");
    Object linked=bind.invoke(context,C.encodeCanonical(approval),C.encodeCanonical(captured.gate()),targets,f.store,f.budget);
    var next=(OntologyReviewedComposition.NativeCurrentCorrectionContext)linked;assertThat(next.preparedGoals().at("/0/sourceMap/nativeSupplementalCorrectionAllowances/"+stable+"/stableIdentity").asText()).isEqualTo(stable);
    assertThat(f.store.ontologyReadingBudget(f.budget).path("reservedStarts").asInt()).isEqualTo(7);assertThat(f.store.ontologyRefinementRecordAttemptSnapshot(stable,3).path("usedAttempts").asInt()).isEqualTo(3);
    bind.invoke(linked,C.encodeCanonical(approval),C.encodeCanonical(captured.gate()),targets,f.store,f.budget);
    var child=f.store.bindAuthorizedReadingCampaign(f.budget,successorGrant(f,"7".repeat(64)));var beforeChild=f.store.ontologyReadingBudget(child);var beforeOld=f.store.ontologyReadingBudget(f.budget);
    var currentBinding=N.objectNode().put("cohortId",child.cohortId());var childVerified=vc.newInstance(handoff,N.objectNode(),N.objectNode(),N.objectNode(),currentBinding,null,null,OntologyActualUseReadbackTest.hash(next.preparedGoals()),List.of("record:neutral"));
    Object childContext=cc.newInstance(childVerified,next.preparedGoals(),N.objectNode(),Map.of());
    var continued=(OntologyReviewedComposition.NativeCurrentCorrectionContext)bind.invoke(childContext,C.encodeCanonical(approval),C.encodeCanonical(captured.gate()),targets,f.store,child);
    assertThat(continued.preparedGoals().at("/0/sourceMap/nativeSupplementalCorrectionAllowances/"+stable)).isEqualTo(next.preparedGoals().at("/0/sourceMap/nativeSupplementalCorrectionAllowances/"+stable));
    assertThat(f.store.ontologyReadingBudget(child)).isEqualTo(beforeChild);assertThat(f.store.ontologyReadingBudget(f.budget)).isEqualTo(beforeOld);
    assertThatThrownBy(()->bind.invoke(linked,C.encodeCanonical(approval),C.encodeCanonical(captured.gate()),targets,f.store,child)).hasCauseInstanceOf(RuntimeException.class);
    var changedApproval=approval.deepCopy().put("authorizationRef","unregistered:other-authorization");assertThatThrownBy(()->bind.invoke(childContext,C.encodeCanonical(changedApproval),C.encodeCanonical(captured.gate()),targets,f.store,child)).hasCauseInstanceOf(RuntimeException.class);
    var outside=targets.deepCopy();((ObjectNode)outside.get(0)).put("recordRef","record:outside");assertThatThrownBy(()->bind.invoke(linked,C.encodeCanonical(approval),C.encodeCanonical(captured.gate()),outside,f.store,f.budget)).hasCauseInstanceOf(RuntimeException.class);
  }

  @Test void explicitlyApprovedDependencyCanBindWithoutExpandingTheOriginalScope() throws Exception {
    var f=fixture(directory,false);var original=OntologyActualUseReadbackTest.grounded("SOURCE_EXPRESSION","unit_cost");
    ObjectNode originalMetric=(ObjectNode)original.at("/input/records/0/value");
    ObjectNode quantityRow=null;
    for(var row:original.at("/input/records"))if("measure:quantity".equals(row.path("recordRef").asText()))quantityRow=(ObjectNode)row;
    assertThat(quantityRow).isNotNull();
    ObjectNode quantity=(ObjectNode)quantityRow.path("value"),quantityRef=(ObjectNode)quantityRow.path("nativeRef");
    String stable=OntologyRecordCorrectionLoop.scopedOriginalIdentity("source:neutral","local:neutral","measures","/ontology/measures/0",quantity);var origins=N.arrayNode();
    for(int i=1;i<=3;i++){String task="quantity-prior-"+i,fp=OntologyActualUseReadbackTest.hash(N.textNode(task)),key=f.store.ontologyReadingAttemptKey("ontology-refinement",task,fp);f.store.reserveOntologyReadingRecordStart(f.budget,stable,i,key,task,fp);f.store.observeOntologyReadingStart(f.budget,key);f.store.finishOntologyReadingStart(f.budget,key,true);var o=N.objectNode().put("taskKey",task);o.putObject("metadata").put("inputFingerprint",fp).put("requestStarted",true).put("requestEnded",true);f.store.writeOntologyOutcome(task,o);origins.add(f.store.ontologyRefinementRecordAttemptOrigin(stable,i,3).orElseThrow());}
    var captured=captureMechanismGate(f);var history=N.objectNode();history.set("snapshot",f.store.ontologyRefinementRecordAttemptSnapshot(stable,3));history.set("origins",origins);
    var current=OntologyRecordCorrectionPolicy.reopenNativeRepair(f.prepared.sourceMap().deepCopy().with("nativeRepairPolicy")).applyWithSources(originalMetric,(ObjectNode)f.proposal.at("/questionAnswers/issue:one/items/0/statement/changes"),f.prepared.input());
    ObjectNode group=N.objectNode().put("scopeRef","scope:neutral");group.putObject("input").set("sourceUnits",f.prepared.input().path("sourceUnits"));var rows=group.with("input").putArray("records");var mr=rows.addObject().put("recordRef","record:neutral");mr.putObject("value").set("nativeRef",original.at("/input/records/0/nativeRef"));((ObjectNode)mr.path("value")).set("definition",current);var qr=rows.addObject().put("recordRef","measure:quantity");qr.putObject("value").set("nativeRef",quantityRef);((ObjectNode)qr.path("value")).set("definition",quantity);((ObjectNode)qr.path("value")).putArray("knownIssues");
    var map=group.putObject("sourceMap").put("nativeCurrentValidation","mechanically-grounded-actual-use");var anchors=map.putObject("nativeRecordAnchors");anchors.set("record:neutral",f.prepared.sourceMap().path("nativeRepairPolicy"));var qa=anchors.putObject("measure:quantity").put("sourceBasisKey","source:neutral").put("originalTaskKey","local:neutral").put("category","measures").put("recordPath","/ontology/measures/0").put("originalPreimageSha256",OntologyActualUseReadbackTest.hash(quantity)).put("originalRawSha256","a".repeat(64)).put("originalResponseSha256","b".repeat(64)).put("stableIdentity",stable);
    var groups=N.arrayNode().add(group);var directoryNode=N.objectNode().put("schemaVersion","ontology-issue-guided-native-handoff").put("sourceKey","source:neutral");directoryNode.putArray("records");directoryNode.putArray("tasks");var hc=OntologyNativeReadingHandoff.VerifiedNativeHandoff.class.getDeclaredConstructors()[0];hc.setAccessible(true);Object handoff=hc.newInstance(null,directoryNode,N.objectNode(),N.objectNode(),List.of(),directory);
    for(var pair:List.of(mr,qr)){var r=directoryNode.withArray("records").addObject().put("recordRef",pair.path("recordRef").asText()).put("originCheckpointRef","base");r.set("nativeRef",pair.at("/value/nativeRef"));r.set("nativeValue",pair==mr?originalMetric:quantity);}directoryNode.putObject("sourceCheckpoints").putObject("base").putObject("checkpoint").putObject("moduleReceiptSha256").put("value","b".repeat(64));
    var view=N.objectNode();view.putObject("effectiveCatalog").putArray("records").addObject().put("id","record:neutral").put("kind","metrics");view.with("effectiveCatalog").withArray("records").addObject().put("id","measure:quantity").put("kind","measures");view.putObject("nativeCorrections").putObject("currentDefinitions").set("record:neutral",current);
    var scopes=N.objectNode();var scope=scopes.putArray("scopes").addObject().put("scopeRef","scope:neutral");scope.putArray("primaryRecordRefs").add("record:neutral");scope.putArray("auxiliaryPrimaryRecordRefs").add("measure:quantity");
    var vc=OntologyReviewedComposition.VerifiedNativeReviews.class.getDeclaredConstructors()[0];vc.setAccessible(true);var verified=vc.newInstance(handoff,view,scopes,N.objectNode(),N.objectNode(),null,null,OntologyActualUseReadbackTest.hash(groups),List.of("record:neutral"));var cc=OntologyReviewedComposition.NativeCurrentCorrectionContext.class.getDeclaredConstructor(OntologyReviewedComposition.VerifiedNativeReviews.class,ArrayNode.class,ObjectNode.class,Map.class);cc.setAccessible(true);var context=(OntologyReviewedComposition.NativeCurrentCorrectionContext)cc.newInstance(verified,groups,N.objectNode(),Map.of());
    var approval=N.objectNode().put("schemaVersion","operator-approved-record-correction-addition").put("authorizationRef","user:neutral-dependent").put("maxAdditionalRoundsPerTarget",1).put("requiredHistoryPreservation",true).put("sharedCohortId",f.budget.cohortId()).put("sharedTotalLimit",f.budget.maxStarts());approval.putArray("targets").addObject().put("stableIdentity",stable).set("originalQuota",f.store.ontologyRefinementRecordAttemptSnapshot(stable,3));var targets=N.arrayNode();targets.addObject().put("recordRef","measure:quantity").put("stableIdentity",stable).put("baseHistorySha256",OntologyActualUseReadbackTest.hash(history));
    assertThatThrownBy(()->context.bindSupplementalCorrections(C.encodeCanonical(approval),C.encodeCanonical(captured.gate()),targets,f.store,f.budget)).isInstanceOf(IllegalArgumentException.class);
    var linked=context.bindSupplementalCorrections(C.encodeCanonical(approval),C.encodeCanonical(captured.gate()),targets,f.store,f.budget,"reviewed-structural-issue-closure");assertThat(linked.preparedGoals().at("/0/sourceMap/nativeDependencyReadiness/nodes")).hasSize(2);assertThat(linked.preparedGoals().at("/0/sourceMap/nativeDependencyRepairTargets")).contains(N.textNode("measure:quantity"));assertThat(view.at("/nativeCorrections/revisionClosure").isMissingNode()).isTrue();assertThat(f.store.ontologyReadingBudget(f.budget).path("reservedStarts").asInt()).isEqualTo(10);
  }

  private record CapturedGate(ObjectNode gate,int calls){}
  private static CapturedGate captureMechanismGate(Fixture f) throws Exception { return captureMechanismGate(f,false); }
  private static CapturedGate captureMechanismGate(Fixture f,boolean mechanical) throws Exception {
    ObjectNode gate=N.objectNode().put("schemaVersion","ontology-native-correction-mechanism-acceptance").put("cohortId",f.budget.cohortId()).put("sourceBasisSha256",f.budget.sourceBasisSha256()).put("strategy","mechanically-grounded-actual-use");var checks=gate.putArray("checks");
    var calls=new AtomicInteger();var scope=new OntologyRefinementInput.Scope("gate",List.of("local:neutral"));var allowance=new OntologyRefinementInput.Budget("gate",4,1,0);
    for(int n=0;n<4;n++){boolean negative=n%2==0;var data=OntologyActualUseReadbackTest.grounded(negative?"MEASURE":"SOURCE_EXPRESSION",negative?"measure:quantity":"unit_cost");if(mechanical && negative){data=OntologyActualUseReadbackTest.grounded("MEASURE","measure:amount");((ArrayNode)data.at("/sourceMap/currentReferenceDiagnostics/measure:amount/issues")).addObject().put("code","ONTOLOGY_RECORD_REFERENCE_INVALID");}ObjectNode input=(ObjectNode)data.path("input"),map=(ObjectNode)data.path("sourceMap");String task="neutral-gate-"+n;input.put("taskRef",task);((ObjectNode)map.path("scopedReadingTask")).put("taskKey",task);((ObjectNode)map.at("/scopedReadingTask/modelConfiguration")).put("model","gpt-5.6-luna");var p=OntologyRefinementMaterial.prepareScopedLive("CHECK",input,map);
      var response=OntologyActualUseReadbackTest.accept(p);((ObjectNode)response.at("/recordReview/knownIssueDispositions")).put("issue:missing","RESOLVED");if(negative){((ObjectNode)response.at("/semanticChecks/~1formula")).put("decision","REJECT");((ObjectNode)response.path("recordReview")).put("decision","REJECT");((ArrayNode)response.at("/recordReview/remainingIssues")).addObject().put("fieldPath","/formula/operands/1").put("problemCode","FIXTURE_ROLE_MISMATCH").put("problem","fixture quantity used for cost");}
      if(mechanical && negative)for(var issue:OntologyRefinementMaterial.scopedLiveV2ReviewIssues(p,response))if(issue.path("fieldPath").isTextual() && issue.path("problem").asText().startsWith("CURRENT_"))((ArrayNode)response.at("/recordReview/remainingIssues")).addObject().put("fieldPath",issue.path("fieldPath").asText()).put("problemCode","COPIED_MECHANICAL").put("problem",issue.path("problem").asText());
      var refiner=new OntologyBusinessRefiner(provider(calls,response,"gpt-5.6-luna"),new BoundedModelJobExecutor(1,Map.of("ontology-refinement",1)),f.store);var result=refiner.executeScopedLive(scope,allowance,List.of(p),Map.of(),f.budget).get(0).toJson();
      var check=checks.addObject().put("runId","analysis-run:"+"c".repeat(64)).put("taskKey",task).put("expectedDecision",negative?"REJECT":"ACCEPT");check.putObject("sourceAudit").put("author","neutral-test-source-review").put("inputFingerprint",result.at("/metadata/inputFingerprint").asText()).put("outcomeSha256",OntologyActualUseReadbackTest.hash(result)).put("valueSha256",result.at("/response/recordReview/valueSha256").asText()).put("sourceUnitsSha256",OntologyActualUseReadbackTest.hash(p.input().path("sourceUnits"))).put("expectedDecision",negative?"REJECT":"ACCEPT").put("evidenceAccepted",true);
    }
    return new CapturedGate(gate,calls.get());
  }

  static OntologyBusinessRefiner.RecordCorrectionAttempt supplementalAttempt(Fixture f) throws Exception {
    try {return OntologyBusinessRefiner.RecordCorrectionAttempt.class.getConstructor(String.class,int.class,PrivateModelJobResultStore.SupplementalCorrectionBinding.class).newInstance(f.token.stableIdentity(),4,f.token);}
    catch(NoSuchMethodException missing){throw new AssertionError("A supplemental attempt needs the actual Store-issued binding; ordinary round limit stays three",missing);}
  }
  static StructuredModelProvider provider(AtomicInteger calls,ObjectNode proposal){return provider(calls,proposal,"luna");}
  static StructuredModelProvider provider(AtomicInteger calls,ObjectNode proposal,String model){return new StructuredModelProvider(){public StructuredModelResponse generate(StructuredModelRequest request){throw new AssertionError("raw observer required");}public StructuredModelResponse generate(StructuredModelRequest request,Consumer<StructuredModelRawCapture> observer){calls.incrementAndGet();var raw=C.encodeCanonical(proposal);observer.accept(StructuredModelRawCapture.fromActual(raw));return new StructuredModelResponse(raw,new ModelRuntimeIdentityV1("scripted",model,"low","read-only"));}};}
  record Fixture(PrivateModelJobResultStore store,PrivateModelJobResultStore.ReadingBudgetBinding budget,PrivateModelJobResultStore.SupplementalCorrectionBinding token,ObjectNode descriptor,OntologyRefinementInput.PreparedRead prepared,ObjectNode proposal){}
  static Fixture fixture(Path directory) throws Exception {return fixture(directory,true);}
  static Fixture fixture(Path directory,boolean register) throws Exception {
    java.nio.file.Files.createDirectories(directory);
    var f=OntologyActualUseReadbackTest.grounded("SOURCE_EXPRESSION","unit_cost");ObjectNode input=(ObjectNode)f.path("input"),map=(ObjectNode)f.path("sourceMap"),wire=(ObjectNode)map.path("nativeRepairPolicy");String stable=wire.path("stableIdentity").asText();
    var store=new PrivateModelJobResultStore(directory,AnalysisRunId.parse("analysis-run:"+"c".repeat(64)),"ontology-refinement");var budget=store.bindOntologyReadingBudget("a".repeat(64),List.of("entry:neutral"),20,1);var origins=N.arrayNode();
    for(int r=1;r<=3;r++){String task="prior-"+r,fp=(""+r).repeat(64),key=store.ontologyReadingAttemptKey("ontology-refinement",task,fp);store.reserveOntologyReadingRecordStart(budget,stable,r,key,task,fp);store.observeOntologyReadingStart(budget,key);store.finishOntologyReadingStart(budget,key,true);var outcome=N.objectNode().put("taskKey",task);outcome.putObject("metadata").put("inputFingerprint",fp).put("requestStarted",true).put("requestEnded",true);store.writeOntologyOutcome(task,outcome);origins.add(store.ontologyRefinementRecordAttemptOrigin(stable,r,3).orElseThrow());}
    String receipt="b".repeat(64);store.bindOntologyNativeRecordCorrectionAnchor(budget,budget.sourceBasisSha256(),"local:neutral","metrics","/ontology/metrics/0",receipt,stable);
    var history=N.objectNode();history.set("snapshot",store.ontologyRefinementRecordAttemptSnapshot(stable,3));history.set("origins",origins);
    var descriptor=N.objectNode().put("schemaVersion","ontology-native-supplemental-correction-allowance").put("stableIdentity",stable).put("cohortId",budget.cohortId()).put("sourceBasisSha256",budget.sourceBasisSha256()).put("originalTaskRef","local:neutral").put("category","metrics").put("path","/ontology/metrics/0").put("originalSourceReceiptSha256",receipt).put("baseHistorySha256",OntologyActualUseReadbackTest.hash(history)).put("authorizationSha256","f".repeat(64)).put("mechanismGateSha256","e".repeat(64));
    var token=register?store.bindOntologySupplementalCorrectionAllowance(budget,descriptor):null;String task="native-fourth";ObjectNode proposal=((ObjectNode)input.path("actualProposal")).deepCopy().put("taskRef",task);
    input.put("taskRef",task);input.remove(List.of("actualProposal","atoms"));input.putObject("priorProposal");input.putArray("errors").addObject().put("fieldPath","/formula/operands/1").put("message","missing reference");input.putArray("lockedRecordRefs");
    String supplementalScope="native-record-correction:"+stable+":"+OntologyActualUseReadbackTest.hash(descriptor);input.put("scopeRef",supplementalScope);
    ((ObjectNode)map.path("scopedReadingTask")).put("stage","CORRECT").put("taskKey",task).put("scopeRef",supplementalScope);map.set("nativeSupplementalCorrectionAllowance",descriptor);map.putObject("recordCorrection").put("stableIdentity",stable).put("round",4);
    return new Fixture(store,budget,token,descriptor,OntologyRefinementMaterial.prepareScopedLive("CORRECT",input,map),proposal);
  }
}
