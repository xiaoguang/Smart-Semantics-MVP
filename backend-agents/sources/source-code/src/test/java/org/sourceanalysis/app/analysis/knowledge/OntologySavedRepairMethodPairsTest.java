package org.sourceanalysis.app.analysis.knowledge;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.sourceanalysis.app.artifact.AnalysisRunId;
import org.sourceanalysis.app.artifact.ArtifactId;
import org.sourceanalysis.app.artifact.ArtifactReference;
import org.sourceanalysis.app.artifact.Sha256Digest;
import org.sourceanalysis.app.artifact.CanonicalJsonCodec;
import org.sourceanalysis.app.adapter.provider.*;
import org.sourceanalysis.app.analysis.interpretation.ModelRuntimeIdentityV1;
import org.sourceanalysis.app.runtime.modeljob.BoundedModelJobExecutor;
import org.sourceanalysis.app.runtime.modeljob.PrivateModelJobResultStore;

/** Saved method captures confer no current authority merely because their CHECK accepted. */
class OntologySavedRepairMethodPairsTest {
  static final JsonNodeFactory N=JsonNodeFactory.instance;
  static final CanonicalJsonCodec C=new CanonicalJsonCodec();
  @TempDir Path directory;

  @Test void currentContextRejectsAnUndeclaredMethodPairBeforeReadingOrReserving() throws Exception {
    var fixture = OntologySupplementalCorrectionDispatchTest.fixture(directory);
    var context = OntologySavedCorrectionRecheckTest.context(fixture);
    Method adopt;
    try {
      adopt = context.getClass().getMethod("adoptSavedRepairMethodPairs", ObjectNode.class,
          PrivateModelJobResultStore.class, PrivateModelJobResultStore.ReadingBudgetBinding.class,
          AnalysisRunId.class, ArtifactReference.class);
    } catch (NoSuchMethodException missing) {
      throw new AssertionError("Current authority has no finite saved-method-pair adoption seam", missing);
    }
    var declaration = com.fasterxml.jackson.databind.node.JsonNodeFactory.instance.objectNode()
        .put("schemaVersion", "unissued-method-result");
    declaration.putArray("targets");
    var publication = AnalysisRunId.parse("analysis-run:" + "e".repeat(64));
    var input = new ArtifactReference(ArtifactId.parse("model-job-execution-config:" + "f".repeat(64)),
        Sha256Digest.parse("f".repeat(64)));
    assertThatThrownBy(() -> adopt.invoke(context, declaration, fixture.store(), fixture.budget(), publication, input))
        .hasCauseInstanceOf(IllegalArgumentException.class)
        .hasStackTraceContaining("NATIVE_SAVED_METHOD_DECLARATION_INVALID");
  }

  @Test void completedOrdinaryThirdPairNeedsNoAnalysisRunOwnerOrFourthRound() throws Exception {
    var f=pairFixture(directory);var before=f.journal().ontologyReadingBudget(f.budget());
    var quota=f.journal().ontologyRefinementRecordAttemptSnapshot(f.stable(),3);
    var result=adopt(f,f.declaration());
    assertThat(result.derivedView().at("/nativeCorrections/amendments/0/disposition").asText()).isEqualTo("ADOPTED");
    assertThat(result.derivedView().at("/nativeCorrections/amendments/0/changes/~1formula~1operands~11/kind").asText())
        .isEqualTo("SOURCE_EXPRESSION");
    assertThat(result.binding().path("maxNewStarts").asInt()).isZero();
    assertThat(result.binding().path("inheritedModelStarts").asInt()).isEqualTo(2);
    assertThat(result.binding().path("taskEvidenceOwners").toString()).contains(f.run().value())
        .doesNotContain("analysis-run:"+"e".repeat(64));
    OntologyCatalogPublisher.requireCurrentPublicSafety(result.binding(), "");
    assertThat(result.binding().at("/nativeSavedMethodPairs/targets/0/sourceGoalSha256").asText())
        .isEqualTo(f.declaration().at("/targets/0/sourceGoal/sha256").asText());
    assertThat(result.binding().at("/nativeSavedMethodPairs/targets/0/sourceGoal").isMissingNode()).isTrue();
    assertThat(f.journal().ontologyRefinementRecordAttemptSnapshot(f.stable(),3)).isEqualTo(quota);
    assertThat(quota.path("usedAttempts").asInt()).isEqualTo(3);
    assertThat(f.journal().ontologyReadingBudget(f.budget())).isEqualTo(before);
    assertThat(f.calls()).hasValue(2);
  }

  @Test void completedSupplementalFourthPairAdoptsWithoutReservingAnotherRound() throws Exception {
    var f=pairFixture(directory,true);
    var token=f.journal().reopenOntologySupplementalCorrectionAllowance(
        (ObjectNode)f.goal().at("/sourceMap/nativeSupplementalCorrectionAllowance"));
    var ordinary=f.journal().ontologyRefinementRecordAttemptSnapshot(f.stable(),3);
    var supplemental=f.journal().ontologySupplementalCorrectionSnapshot(token);
    var origin=f.journal().ontologySupplementalCorrectionOrigin(token).orElseThrow();
    var beforeHistory=f.journal().ontologyReadingBudget(f.history());
    var beforeDispatch=f.journal().ontologyReadingBudget(f.budget());
    assertThat(ordinary.path("usedAttempts").asInt()).isEqualTo(3);
    assertThat(supplemental.path("usedAttempts").asInt()).isEqualTo(4);
    assertThat(beforeDispatch.path("reservedStarts").asInt()).isEqualTo(2);
    assertThat(origin.path("runId").asText()).isEqualTo(f.run().value());
    var result=adopt(f,f.declaration());
    assertThat(result.derivedView().at("/nativeCorrections/amendments/0/disposition").asText()).isEqualTo("ADOPTED");
    assertThat(result.binding().path("maxNewStarts").asInt()).isZero();
    assertThat(result.binding().path("inheritedModelStarts").asInt()).isEqualTo(2);
    assertThat(result.binding().at("/nativeSavedMethodPairs/targets/0/sourceRun").asText()).isEqualTo(f.run().value());
    OntologyCatalogPublisher.requireCurrentPublicSafety(result.binding(), "");
    assertThat(f.journal().ontologyRefinementRecordAttemptSnapshot(f.stable(),3)).isEqualTo(ordinary);
    assertThat(f.journal().ontologySupplementalCorrectionSnapshot(token)).isEqualTo(supplemental);
    assertThat(f.journal().ontologySupplementalCorrectionOrigin(token).orElseThrow()).isEqualTo(origin);
    assertThat(f.journal().ontologyReadingBudget(f.history())).isEqualTo(beforeHistory);
    assertThat(f.journal().ontologyReadingBudget(f.budget())).isEqualTo(beforeDispatch);
    assertThat(f.calls()).hasValue(2);
  }

  @Test void aRegisteredFourthPairCannotAuthorizeAFifthRoundWithAFreshGoalDigest() throws Exception {
    var f=pairFixture(directory,true);
    var token=f.journal().reopenOntologySupplementalCorrectionAllowance(
        (ObjectNode)f.goal().at("/sourceMap/nativeSupplementalCorrectionAllowance"));
    var ordinary=f.journal().ontologyRefinementRecordAttemptSnapshot(f.stable(),3);
    var supplemental=f.journal().ontologySupplementalCorrectionSnapshot(token);
    var origin=f.journal().ontologySupplementalCorrectionOrigin(token).orElseThrow();
    var beforeHistory=f.journal().ontologyReadingBudget(f.history());
    var beforeDispatch=f.journal().ontologyReadingBudget(f.budget());
    ObjectNode fifth=f.goal().deepCopy().put("nextRound",5),declaration=f.declaration().deepCopy();
    Path file=directory.resolve("fifth-goal.json");write(file,fifth);
    ((ObjectNode)declaration.at("/targets/0")).set("sourceGoal",fileDeclaration(file));
    assertThatThrownBy(()->adopt(f,declaration)).isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("NATIVE_SAVED_METHOD");
    assertThat(f.journal().ontologyRefinementRecordAttemptSnapshot(f.stable(),3)).isEqualTo(ordinary);
    assertThat(f.journal().ontologySupplementalCorrectionSnapshot(token)).isEqualTo(supplemental);
    assertThat(f.journal().ontologySupplementalCorrectionOrigin(token).orElseThrow()).isEqualTo(origin);
    assertThat(f.journal().ontologyReadingBudget(f.history())).isEqualTo(beforeHistory);
    assertThat(f.journal().ontologyReadingBudget(f.budget())).isEqualTo(beforeDispatch);
    assertThat(f.calls()).hasValue(2);
  }

  @Test void falseOwnerRawAndCurrentPreimageCannotAuthorizeAdoption() throws Exception {
    var f=pairFixture(directory);
    for(String fault:List.of("owner","raw","current")) {
      ObjectNode bad=f.declaration().deepCopy(),target=(ObjectNode)bad.at("/targets/0");
      if(fault.equals("owner"))target.put("sourceRun","analysis-run:"+"f".repeat(64));
      if(fault.equals("raw"))((ObjectNode)target.path("check")).put("rawSha256","0".repeat(64));
      if(fault.equals("current"))target.put("expectedCurrentSha256","0".repeat(64));
      assertThatThrownBy(()->adopt(f,bad)).isInstanceOf(RuntimeException.class);
    }
    assertThat(f.calls()).hasValue(2);
  }

  @Test void aFreshDigestCannotAuthorizeAChangedPolicyOrDirectDefinition() throws Exception {
    var f=pairFixture(directory);
    for(String fault:List.of("permission","definition")) {
      ObjectNode bad=f.declaration().deepCopy(),goal=f.goal().deepCopy();
      if(fault.equals("permission"))((ArrayNode)goal.at("/sourceMap/nativeRepairPolicy/allowedFieldPaths")).add("/unit");
      else ((ObjectNode)goal.at("/input/records/1/value")).put("businessMeaning","Different direct definition");
      Path file=directory.resolve("changed-"+fault+".json");write(file,goal);
      ((ObjectNode)bad.at("/targets/0")).set("sourceGoal",fileDeclaration(file));
      assertThatThrownBy(()->adopt(f,bad)).isInstanceOf(IllegalArgumentException.class)
          .hasMessageContaining(fault.equals("permission")?"PERMISSION_DRIFT":"CURRENT_CONTEXT_DRIFT");
    }
    assertThat(f.calls()).hasValue(2);
  }

  @Test void uncompletedPhysicalStartCannotBeHiddenByAnAcceptingReport() throws Exception {
    var f=pairFixture(directory);
    Path finished=directory.resolve("ontology-reading-budgets-v2").resolve(f.budget().cohortId()).resolve("finished");
    try(var files=Files.list(finished)){Files.delete(files.findFirst().orElseThrow());}
    assertThatThrownBy(()->adopt(f,f.declaration())).isInstanceOf(RuntimeException.class);
    assertThat(f.calls()).hasValue(2);
  }

  static OntologyReviewedComposition.VerifiedNativeReviews adopt(PairFixture f,ObjectNode declaration) {
    return f.context().adoptSavedRepairMethodPairs(declaration,f.journal(),f.history(),
        AnalysisRunId.parse("analysis-run:"+"e".repeat(64)),new ArtifactReference(
            ArtifactId.parse("model-job-execution-config:"+"f".repeat(64)),Sha256Digest.parse("f".repeat(64))));
  }

  record PairFixture(OntologyReviewedComposition.NativeCurrentCorrectionContext context,
      PrivateModelJobResultStore journal,PrivateModelJobResultStore.ReadingBudgetBinding history,
      PrivateModelJobResultStore.ReadingBudgetBinding budget,AnalysisRunId run,String stable,
      ObjectNode goal,ObjectNode declaration,AtomicInteger calls) {}

  static PairFixture pairFixture(Path root) throws Exception {return pairFixture(root,false);}

  static PairFixture pairFixture(Path root,boolean fourth) throws Exception {
    Files.createDirectories(root);var run=AnalysisRunId.parse("analysis-run:"+"c".repeat(64));
    var journal=new PrivateModelJobResultStore(root,run,"ontology-refinement");
    var history=journal.bindOntologyReadingBudget("a".repeat(64),List.of("entry:neutral"),20,1);
    ObjectNode f=OntologyActualUseReadbackTest.grounded("SOURCE_EXPRESSION","unit_cost");
    ObjectNode original=(ObjectNode)f.path("input"),map=((ObjectNode)f.path("sourceMap")).deepCopy();
    ((ArrayNode)original.path("knownIssues")).removeAll(); // Missing typed addresses are rechecked by the program below.
    ObjectNode policy=(ObjectNode)map.path("nativeRepairPolicy");String stable=policy.path("stableIdentity").asText();
    map.remove("nativeRepairPolicy");map.put("nativeExpressionRepairContract",OntologyRecordCorrectionPolicy.NATIVE_EXPRESSION_WITH_KNOWN_ISSUES)
        .put("nativeRepairRepresentation","referenced-source-context").put("nativeCurrentValidation","record-specific-actual-use");
    ((ObjectNode)map.path("scopedReadingTask")).put("protocolVersion","issue-guided-native-review").put("stage","READ");
    map.putObject("nativeRecordAnchors").set("record:neutral",policy.deepCopy());
    ObjectNode directoryNode=N.objectNode().put("schemaVersion","ontology-issue-guided-native-handoff").put("sourceKey","source:neutral");
    directoryNode.putArray("tasks");directoryNode.putObject("sourceCheckpoints").putObject("base").putObject("checkpoint")
        .putObject("moduleReceiptSha256").put("value","b".repeat(64));
    ArrayNode originals=directoryNode.putArray("records"),groups=N.arrayNode();ObjectNode group=groups.addObject().put("scopeRef","scope:neutral");
    ObjectNode input=original.deepCopy();input.remove(List.of("actualProposal","atoms","priorProposal","errors","lockedRecordRefs"));
    input.put("schemaVersion","ontology-issue-guided-native-reading");ArrayNode wrapped=input.putArray("records");
    ObjectNode view=N.objectNode(),effective=view.putObject("effectiveCatalog");ArrayNode projected=effective.putArray("records");
    ArrayNode members=view.putObject("nativeReviews").putArray("members");
    view.putObject("nativeCorrections").put("revisionClosure","reviewed-structural-issue-closure").putObject("currentDefinitions");
    for(JsonNode record:original.path("records")) {
      String ref=record.path("recordRef").asText();ObjectNode row=wrapped.addObject().put("recordRef",ref).put("category",record.path("category").asText());
      ObjectNode value=row.putObject("value");value.set("nativeRef",record.path("nativeRef"));value.set("definition",record.path("value"));
      value.set("knownIssues",ref.equals("record:neutral")?original.path("knownIssues").deepCopy():N.arrayNode());
      ObjectNode origin=originals.addObject().put("recordRef",ref).put("originCheckpointRef","base")
          .put("category",record.path("category").asText()).put("recordValidationState","VALID_FOR_REVIEW")
          .put("nativeValueSha256",hash(record.path("value")));
      origin.set("nativeRef",record.path("nativeRef"));origin.set("nativeValue",record.path("value"));origin.putArray("issues");
      projected.add(((ObjectNode)record.path("value")).deepCopy().put("id",ref).put("kind",record.path("category").asText()));
      ObjectNode member=members.addObject().put("recordRef",ref).put("nativeValueSha256",hash(record.path("value")))
          .put("proposalRawSha256","1".repeat(64)).put("checkRawSha256","2".repeat(64)).put("disposition","ADOPTED");
      member.putObject("claim").put("disposition","KEEP");member.putObject("independentReview").put("decision","ACCEPT");
    }
    // The method target is registered context, but is deliberately not an original operation seed.
    for(JsonNode question:input.path("questions"))((ObjectNode)question).putArray("targetRefs").add("object:zero");
    group.set("input",input);group.set("sourceMap",map);
    ObjectNode scopes=N.objectNode();scopes.putArray("scopes").addObject().put("scopeRef","scope:neutral")
        .putArray("primaryRecordRefs").add("object:zero");
    ObjectNode packet=N.objectNode();packet.set("sourceUnits",original.path("sourceUnits"));packet.set("codeUnits",original.path("codeUnits"));
    packet.putObject("taskCodeUnits").putArray("local:neutral").add("unit:one");
    ObjectNode provenance=N.objectNode();provenance.putObject("taskAuthentication").putObject("local:neutral").put("readable",true);
    var hc=OntologyNativeReadingHandoff.VerifiedNativeHandoff.class.getDeclaredConstructors()[0];hc.setAccessible(true);
    var handoff=hc.newInstance(null,directoryNode,packet,provenance,List.of(),root);
    var oldReport=N.objectNode().put("unknownStarts",0);oldReport.putArray("dispositions");
    var binding=N.objectNode().put("cohortId",history.cohortId()).put("evidenceRunId","analysis-run:"+"b".repeat(64));
    var vc=OntologyReviewedComposition.VerifiedNativeReviews.class.getDeclaredConstructors()[0];vc.setAccessible(true);
    var verified=vc.newInstance(handoff,view,scopes,oldReport,binding,null,null,hash(groups),List.of("object:zero"));
    var cc=OntologyReviewedComposition.NativeCurrentCorrectionContext.class.getDeclaredConstructor(
        OntologyReviewedComposition.VerifiedNativeReviews.class,ArrayNode.class,ObjectNode.class,Map.class);cc.setAccessible(true);
    var context=(OntologyReviewedComposition.NativeCurrentCorrectionContext)cc.newInstance(verified,groups,
        N.objectNode().put("sourceRun","analysis-run:"+"b".repeat(64)),Map.of());
    var prior=new PrivateModelJobResultStore(root,AnalysisRunId.parse("analysis-run:"+"a".repeat(64)),"ontology-refinement");
    for(int round=1;round<=2;round++) {
      String task="prior-"+round,fp=(""+round).repeat(64),key=prior.ontologyReadingAttemptKey("ontology-refinement",task,fp);
      prior.reserveOntologyReadingRecordStart(history,stable,round,key,task,fp);prior.observeOntologyReadingStart(history,key);prior.finishOntologyReadingStart(history,key,true);
    }
    journal.bindOntologyNativeRecordCorrectionAnchor(history,history.sourceBasisSha256(),"local:neutral","metrics","/ontology/metrics/0","b".repeat(64),stable);
    var prepare=context.getClass().getDeclaredMethod("prepareSavedMethodGoalAuthority",String.class,PrivateModelJobResultStore.class);prepare.setAccessible(true);
    ObjectNode goal=(ObjectNode)prepare.invoke(context,"record:neutral",journal);goal.put("nextRound",3);
    if(fourth)goal=registeredFourthGoal(journal,prior,history,goal);
    ObjectNode grant=N.objectNode().put("schemaVersion","ontology-authorized-reading-campaign").put("authorizationId","7".repeat(64))
        .put("journalRootSha256",OntologyPublicationSupport.sha256Hex(root.toRealPath().toString().getBytes(java.nio.charset.StandardCharsets.UTF_8)))
        .put("sourceBasisSha256",history.sourceBasisSha256()).put("priorCohortId",history.cohortId())
        .put("priorSnapshotSha256",hash(journal.ontologyReadingBudget(history))).put("maxNewStarts",2).put("maxConcurrency",1);
    history.entryIds().forEach(grant.putArray("entryIds")::add);var budget=journal.bindAuthorizedReadingCampaign(history,grant);
    var calls=new AtomicInteger();StructuredModelProvider provider=new StructuredModelProvider(){
      public StructuredModelResponse generate(StructuredModelRequest request){throw new AssertionError("raw capture required");}
      public StructuredModelResponse generate(StructuredModelRequest request,java.util.function.Consumer<StructuredModelRawCapture> observer){
        calls.incrementAndGet();ObjectNode shown=(ObjectNode)C.parseStrictJson(request.untrustedInputJson());ObjectNode response;
        if(request.taskKind().equals("ONTOLOGY_SCOPED_CHECK"))response=OntologySavedCorrectionRecheckTest.accept(shown,request.taskId());
        else {response=N.objectNode().put("schemaVersion","ontology-issue-guided-native-response").put("taskRef",request.taskId());
          response.putObject("questionAnswers").set(shown.at("/questions/0/questionRef").asText(),original.at("/actualProposal/questionAnswers/issue:one").deepCopy());}
        var raw=C.encodeCanonical(response);observer.accept(StructuredModelRawCapture.fromActual(raw));
        return new StructuredModelResponse(raw,new ModelRuntimeIdentityV1("scripted","luna","low","read-only"));
      }};
    var refiner=new OntologyBusinessRefiner(provider,new BoundedModelJobExecutor(1,Map.of("ontology-refinement",1)),journal);
    var report=new OntologyRecordCorrectionLoop(journal).executeScopedLive(run,new OntologyRefinementInput.Scope("fixture",List.of("local:neutral")),
        new OntologyRefinementInput.Budget("fixture",2,1,0),budget,refiner,N.arrayNode().add(goal),2);
    assertThat(report.at("/dispositions/0/state").asText()).isEqualTo("CHECKED");
    var sessions=OntologyRecordCorrectionLoop.reopenScopedLiveSessions(journal,run,N.arrayNode().add(goal),report,budget,2);
    assertThat(sessions).isEqualTo(report.path("sessions"));
    assertThat(OntologyRecordCorrectionLoop.reopenScopedLiveSessions(journal,run,N.arrayNode().add(goal),report))
        .isEqualTo(sessions);
    Path goalFile=root.resolve("goal.json"),reportFile=root.resolve("report.json");write(goalFile,goal);write(reportFile,report);
    ObjectNode storedGoal=(ObjectNode)C.parseStrictJson(org.sourceanalysis.app.artifact.ImmutableBytes.copyOf(Files.readAllBytes(goalFile)));
    ObjectNode storedReport=(ObjectNode)C.parseStrictJson(org.sourceanalysis.app.artifact.ImmutableBytes.copyOf(Files.readAllBytes(reportFile)));
    JsonNode storedReplay=OntologyRecordCorrectionLoop.reopenScopedLiveSessions(journal,run,N.arrayNode().add(storedGoal),storedReport);
    assertThat(hash(storedReplay)).isEqualTo(hash(storedReport.path("sessions")));
    assertThat(firstDifference(storedReplay,storedReport.path("sessions"),""))
        .isEqualTo("/0/readings/0/raw/actualBytes:LongNode/IntNode");
    ObjectNode declaration=N.objectNode().put("schemaVersion","ontology-saved-native-method-pairs");
    ObjectNode target=declaration.putArray("targets").addObject().put("recordRef","record:neutral").put("stableIdentity",stable)
        .put("sourceRun",run.value()).put("expectedCurrentSha256",policy.path("currentPreimageSha256").asText());
    target.set("sourceGoal",fileDeclaration(goalFile));target.set("sourceReport",fileDeclaration(reportFile));
    ObjectNode descriptor=target.putObject("sourceBudget").put("cohortId",budget.cohortId()).put("sourceBasisSha256",budget.sourceBasisSha256())
        .put("maxStarts",budget.maxStarts()).put("maxConcurrency",budget.maxConcurrency());budget.entryIds().forEach(descriptor.putArray("entryIds")::add);
    for(int index=0;index<2;index++) {
      JsonNode capture=sessions.at("/0/readings/"+index),outcome=capture.path("outcome");
      target.putObject(index==0?"correct":"check").put("taskRef",outcome.path("taskKey").asText())
          .put("inputFingerprint",capture.at("/started/inputFingerprint").asText()).put("outcomeSha256",hash(outcome))
          .put("rawSha256",hash(capture.path("raw"))).put("responseSha256",hash(outcome.path("response")));
    }
    return new PairFixture(context,journal,history,budget,run,stable,goal,declaration,calls);
  }

  private static ObjectNode registeredFourthGoal(PrivateModelJobResultStore journal,
      PrivateModelJobResultStore prior,PrivateModelJobResultStore.ReadingBudgetBinding history,
      ObjectNode ordinary) {
    String stable=ordinary.path("stableIdentity").asText();ArrayNode origins=N.arrayNode();
    for(int round=1;round<=3;round++) {
      String task="prior-"+round,fp=(""+round).repeat(64),key=prior.ontologyReadingAttemptKey("ontology-refinement",task,fp);
      if(round==3) {
        prior.reserveOntologyReadingRecordStart(history,stable,round,key,task,fp);
        prior.observeOntologyReadingStart(history,key);prior.finishOntologyReadingStart(history,key,true);
      }
      ObjectNode outcome=N.objectNode().put("taskKey",task);
      outcome.putObject("metadata").put("inputFingerprint",fp).put("requestStarted",true).put("requestEnded",true);
      prior.writeOntologyOutcome(task,outcome);origins.add(prior.ontologyRefinementRecordAttemptOrigin(stable,round,3).orElseThrow());
    }
    ObjectNode base=N.objectNode();base.set("snapshot",journal.ontologyRefinementRecordAttemptSnapshot(stable,3));base.set("origins",origins);
    ObjectNode descriptor=N.objectNode().put("schemaVersion","ontology-native-supplemental-correction-allowance")
        .put("stableIdentity",stable).put("cohortId",history.cohortId()).put("sourceBasisSha256",history.sourceBasisSha256())
        .put("originalTaskRef","local:neutral").put("category","metrics").put("path","/ontology/metrics/0")
        .put("originalSourceReceiptSha256","b".repeat(64)).put("baseHistorySha256",hash(base))
        .put("authorizationSha256","f".repeat(64)).put("mechanismGateSha256","e".repeat(64));
    var token=journal.bindOntologySupplementalCorrectionAllowance(history,descriptor);
    String scope=OntologyBusinessRefiner.supplementalCorrectionScope(token);
    ObjectNode goal=ordinary.deepCopy().put("scopeRef",scope).put("nextRound",4);
    ((ObjectNode)goal.path("input")).put("scopeRef",scope);
    ObjectNode map=(ObjectNode)goal.path("sourceMap");map.set("nativeSupplementalCorrectionAllowance",token.descriptor());
    map.putObject("nativeSupplementalCorrectionAllowances").set(stable,token.descriptor());
    ((ObjectNode)map.path("scopedReadingTask")).put("scopeRef",scope);
    return goal;
  }

  static void write(Path path,JsonNode value)throws Exception{Files.write(path,C.encodeCanonical(value).copyToByteArray());}
  static String firstDifference(JsonNode a,JsonNode b,String path) {
    if(a.equals(b))return "";
    if(a.isContainerNode() && a.getNodeType()==b.getNodeType() && a.size()==b.size()) {
      if(a.isArray())for(int i=0;i<a.size();i++){String d=firstDifference(a.get(i),b.path(i),path+"/"+i);if(!d.isEmpty())return d;}
      else {var fields=a.fieldNames();while(fields.hasNext()){String k=fields.next(),d=firstDifference(a.path(k),b.path(k),path+"/"+k);if(!d.isEmpty())return d;}}
    }
    return path+":"+a.getClass().getSimpleName()+"/"+b.getClass().getSimpleName();
  }
  static String hash(JsonNode value){return OntologyActualUseReadbackTest.hash(value);}
  static ObjectNode fileDeclaration(Path path)throws Exception{return N.objectNode().put("file",path.toRealPath().toString())
      .put("sha256",OntologyPublicationSupport.sha256Hex(Files.readAllBytes(path)));}
}
