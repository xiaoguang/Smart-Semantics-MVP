package org.sourceanalysis.app.analysis.knowledge;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.*;
import java.lang.reflect.*;
import java.nio.file.Path;
import java.nio.file.Files;
import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.sourceanalysis.app.adapter.provider.*;
import org.sourceanalysis.app.analysis.interpretation.ModelRuntimeIdentityV1;
import org.sourceanalysis.app.artifact.*;
import org.sourceanalysis.app.runtime.modeljob.*;

class OntologyScopedLiveLoopTest {
  static final JsonNodeFactory N = JsonNodeFactory.instance;
  static final CanonicalJsonCodec JSON = new CanonicalJsonCodec();
  @TempDir Path journal;

  @Test void existingClaimBlindCheckExcludesReadBeforeAndAfterRestore() throws Exception {
    runClaimBlindCheck(false);
  }

  @Test void programMaterialMenuBlindCheckExcludesReadBeforeAndAfterRestore() throws Exception {
    runClaimBlindCheck(true);
  }

  private void runClaimBlindCheck(boolean programMaterialMenu) throws Exception {
    var run = new AnalysisRunId("analysis-run:" + "4".repeat(64));
    var store = new PrivateModelJobResultStore(journal, run, "ontology-refinement");
    var prior = store.bindOntologyReadingBudget("a".repeat(64), List.of("b".repeat(64)), 4, 1);
    var grant = N.objectNode().put("schemaVersion", "ontology-authorized-reading-campaign").put("authorizationId", "c".repeat(64))
        .put("journalRootSha256", OntologyPublicationSupport.sha256Hex(journal.toRealPath().toString().getBytes(java.nio.charset.StandardCharsets.UTF_8)))
        .put("sourceBasisSha256", prior.sourceBasisSha256()).put("priorCohortId", prior.cohortId())
        .put("priorSnapshotSha256", OntologyPublicationSupport.sha256Hex(JSON.encodeCanonical(store.ontologyReadingBudget(prior)).copyToByteArray()))
        .put("maxNewStarts", 4).put("maxConcurrency", 1);
    grant.putArray("entryIds").add("b".repeat(64));
    var shared = store.bindAuthorizedReadingCampaign(prior, grant);
    var calls = new AtomicInteger();
    var sent = new java.util.ArrayList<ObjectNode>();
    var kinds = new java.util.ArrayList<String>();
    StructuredModelProvider provider = new StructuredModelProvider() {
      public StructuredModelResponse generate(StructuredModelRequest request) { throw new AssertionError("raw observer required"); }
      public StructuredModelResponse generate(StructuredModelRequest request, Consumer<StructuredModelRawCapture> observer) {
        ObjectNode input = (ObjectNode) JSON.parseStrictJson(request.untrustedInputJson());
        sent.add(input); kinds.add(request.taskKind()); int n = calls.incrementAndGet();
        assertThat(input.has("actualProposal")).isFalse(); assertThat(input.has("atoms")).isFalse();
        assertThat(input.toString()).doesNotContain("READ_ONLY_SECRET");
        ObjectNode answer = N.objectNode().put("schemaVersion", programMaterialMenu
            ? "ontology-existing-claim-with-program-material-menu-response" : "ontology-existing-claim-response")
            .put("taskRef", request.taskId());
        ObjectNode claimAnswer = answer.putObject("questionAnswers").putObject("question:one")
            .put("conclusion", n == 1 ? "SUPPORTED" : "CONTRADICTED")
            .put("reason", n == 1 ? "READ_ONLY_SECRET" : "Independent contradictory judgment");
        if (programMaterialMenu) {
          claimAnswer.putArray("materialRequests"); claimAnswer.putArray("businessUnknowns");
        } else claimAnswer.putArray("limitations");
        var raw = JSON.encodeCanonical(answer); observer.accept(StructuredModelRawCapture.fromActual(raw));
        return new StructuredModelResponse(raw, new ModelRuntimeIdentityV1("scripted", "luna", "low", "read-only"));
      }
    };
    var refiner = new OntologyBusinessRefiner(provider, new BoundedModelJobExecutor(1, Map.of("ontology-refinement", 1)), store);
    var goal = programMaterialMenu
        ? OntologyProgramLocatedEvidenceTest.programMaterialMenuGoal() : OntologyProgramLocatedEvidenceTest.goal();
    var goals = N.arrayNode().add(goal);
    var result = new OntologyRecordCorrectionLoop(store).executeScopedLive(run,
        new OntologyRefinementInput.Scope("selected", List.of("task:one")), new OntologyRefinementInput.Budget("bounded", 4, 1, 0), shared, refiner, goals, 4);
    assertThat(calls).hasValue(2); assertThat(result.at("/sessions/0/readings")).hasSize(2);
    assertThat(kinds).containsExactly("ONTOLOGY_SCOPED_READ", "ONTOLOGY_SCOPED_CHECK");
    var left = sent.get(0).deepCopy(); var right = sent.get(1).deepCopy(); left.remove("taskRef"); right.remove("taskRef");
    assertThat(left).isEqualTo(right);
    assertThat(OntologyRecordCorrectionLoop.reopenScopedLiveSessions(store, run, goals, result, shared, 4)).isEqualTo(result.path("sessions"));
    var restored = new OntologyRecordCorrectionLoop(store).restoreCompletedNativeReviewBatch(run,
        new OntologyRefinementInput.Scope("selected", List.of("task:one")), new OntologyRefinementInput.Budget("bounded", 4, 1, 0), shared, goals, 4);
    assertThat(restored.path("newModelStarts").asInt()).isZero(); assertThat(calls).hasValue(2);
    ArrayNode observations = OntologyRecordCorrectionLoop.reopenScopedLiveObservations(store, run, goals, result, shared, 4);
    assertThat(observations.at("/0/questions/0/questionRef").asText()).isEqualTo("question:one");
    assertThat(observations.at("/0/taskWitnesses")).hasSize(2);
    String checkTask = result.path("tasks").get(1).asText();
    Path savedFile = journal.resolve("model-jobs").resolve("4".repeat(64)).resolve("ontology-refinement").resolve(checkTask).resolve("ontology-outcome.json");
    byte[] before = Files.readAllBytes(savedFile);
    ObjectNode changed = (ObjectNode) JSON.parseCanonical(ImmutableBytes.copyOf(before));
    ((ObjectNode) changed.at("/metadata/sourceMap")).put("forgedPrivateWitness", true);
    try {
      Files.write(savedFile, JSON.encodeCanonical(changed).copyToByteArray());
      assertThatThrownBy(() -> OntologyRecordCorrectionLoop.reopenScopedLiveSessions(store, run, goals, result, shared, 4))
          .isInstanceOf(IllegalArgumentException.class);
    } finally { Files.write(savedFile, before); }
    Path rawFile = savedFile.resolveSibling("ontology-raw.json"), unavailable = rawFile.resolveSibling("held-raw-for-test.json");
    Files.move(rawFile, unavailable);
    try {
      assertThatThrownBy(() -> OntologyRecordCorrectionLoop.reopenScopedLiveSessions(store, run, goals, result, shared, 4))
          .isInstanceOf(IllegalArgumentException.class);
    } finally { Files.move(unavailable, rawFile); }
    for (String changedField : List.of("sourceBasis", "current-value", "contract")) {
      ArrayNode drift = goals.deepCopy(); ObjectNode changedGoal = (ObjectNode) drift.get(0);
      if (changedField.equals("sourceBasis")) ((ObjectNode) changedGoal.path("input")).put("sourceBasis", "another-basis");
      else if (changedField.equals("current-value")) ((ObjectNode) changedGoal.at("/input/records/0/value")).put("meaning", "another current value");
      else ((ObjectNode) changedGoal.path("sourceMap")).remove("nativeMemberReviewContract");
      assertThatThrownBy(() -> OntologyRecordCorrectionLoop.reopenScopedLiveSessions(store, run, drift, result, shared, 4))
          .isInstanceOf(IllegalArgumentException.class);
    }
    var wrongStore = new PrivateModelJobResultStore(Files.createDirectory(journal.resolve("wrong-store")), run, "ontology-refinement");
    assertThatThrownBy(() -> OntologyRecordCorrectionLoop.reopenScopedLiveSessions(wrongStore, run, goals, result, shared, 4))
        .isInstanceOf(IllegalStateException.class).hasMessage("ONTOLOGY_READING_BUDGET_ROOT_MISMATCH");
    var wrongOwner = new PrivateModelJobResultStore(journal, new AnalysisRunId("analysis-run:" + "5".repeat(64)), "ontology-refinement");
    assertThatThrownBy(() -> OntologyRecordCorrectionLoop.reopenScopedLiveSessions(wrongOwner, run, goals, result, shared, 4))
        .isInstanceOf(IllegalArgumentException.class);
    assertThat(calls).hasValue(2);
  }

  @Test void originIdentityUsesTheExistingPolicyAlgorithm() throws Exception {
    ObjectNode original = N.objectNode().put("key", "old-record").put("meaning", "old claim");
    String expected = OntologyRecordCorrectionPolicy.identity("basis", "old-task", "properties", null,
        "/objects/0/properties/0", OntologyPublicationSupport.sha256Hex(JSON.encodeCanonical(original).copyToByteArray()));
    Object actual = OntologyRecordCorrectionLoop.class.getMethod("scopedOriginalIdentity", String.class,
        String.class, String.class, String.class, JsonNode.class).invoke(null, "basis", "old-task", "properties", "/objects/0/properties/0", original);
    assertThat(actual).isEqualTo(expected);
  }

  @Test void typedProtocolStagesKeepTheirOwnMaterialVersion() throws Exception {
    Method convert=OntologyRecordCorrectionLoop.class.getDeclaredMethod("liveStageInput",ObjectNode.class,String.class,String.class);convert.setAccessible(true);
    ObjectNode input=N.objectNode().put("schemaVersion","ontology-scoped-relation-material-v3");
    input.putObject("priorProposal");input.putArray("errors");input.putArray("lockedRecordRefs");
    for(String stage:List.of("READ","CORRECT","CHECK")){
      ObjectNode result=(ObjectNode)convert.invoke(null,input,stage,"task:typed");
      String prefix=stage.equals("READ")?"ontology-scoped-relation":stage.equals("CORRECT")?"scoped-atomic-correction":"scoped-atomic-review";
      assertThat(result.path("schemaVersion").asText()).isEqualTo(prefix+"-material-v3");
    }
  }

  @Test void supplementIsBoundToBothQuestionAndOperationAndDoesNotRepeatSource() throws Exception {
    ObjectNode base=N.objectNode(); base.putArray("sourceUnits");base.putArray("codeUnits");
    base.putArray("questions").addObject().put("questionRef","question:save").putArray("operationRefs").add("SAVE");
    base.putArray("sourceMenu").addObject().put("sourceRef","source:extra");
    ObjectNode map=N.objectNode(),selected=map.putObject("supplementUnits").putObject("source:extra");
    selected.putArray("questionRefs").add("question:save");selected.putArray("operationRefs").add("QUERY");
    selected.putArray("sourceUnits").addObject().put("sourceRef","source:extra").put("text","same-snapshot source");
    selected.putArray("codeUnits").addObject().put("unitRef","unit:extra").put("sourceRef","source:extra").put("startLine",1).put("endLine",1);
    Method supply=OntologyRecordCorrectionLoop.class.getDeclaredMethod("liveSupplement",ObjectNode.class,ObjectNode.class,Map.class,ArrayNode.class,String.class);supply.setAccessible(true);
    ArrayNode receipts=N.arrayNode();var requested=Map.of("source:extra",Set.of("question:save"));
    assertThat(((ArrayNode)supply.invoke(null,base,map,requested,receipts,"scope:one")).size()).isEqualTo(1);
    assertThat(base.path("sourceUnits")).isEmpty();assertThat(receipts).isEmpty();
    selected.putArray("operationRefs").add("SAVE");
    assertThat((ArrayNode)supply.invoke(null,base,map,requested,receipts,"scope:one")).isEmpty();
    assertThat(base.path("sourceUnits").size()).isEqualTo(1);assertThat(base.path("codeUnits").size()).isEqualTo(1);
    assertThat(receipts.at("/0/beforeSha256")).isNotEqualTo(receipts.at("/0/afterSha256"));
    supply.invoke(null,base,map,requested,receipts,"scope:one");
    assertThat(base.path("sourceUnits").size()).isEqualTo(1);assertThat(base.path("codeUnits").size()).isEqualTo(1);
    assertThat((ArrayNode)supply.invoke(null,base,map,Map.of("source:extra",Set.of("question:other")),receipts,"scope:one")).hasSize(1);
  }

  @Test void rejectedReadReceivesNamedCorrectionAndAnotherIndependentCheck() throws Exception {
    rejectedReadReceivesNamedCorrection(false, false, false);
  }
  @Test void typedProtocolKeepsIndependentCheckCorrectionAndFreshJournalProof() throws Exception {
    rejectedReadReceivesNamedCorrection(true, false, false);
  }
  @Test void auditedCorrectionRebuildsEveryStageAndItsScopeObservation() throws Exception {
    rejectedReadReceivesNamedCorrection(true, true, false);
  }
  @Test void auditedCorrectionAddsAuthorizedSupplementAndReopensNativeEvidence() throws Exception {
    rejectedReadReceivesNamedCorrection(true, true, true);
  }
  private void rejectedReadReceivesNamedCorrection(boolean typed, boolean audited, boolean supplement) throws Exception {
    var store = new PrivateModelJobResultStore(journal, new AnalysisRunId("analysis-run:" + "4".repeat(64)), "ontology-refinement");
    var shared = store.bindOntologyReadingBudget("a".repeat(64), List.of("b".repeat(64)), 10, 1);
    AtomicInteger calls = new AtomicInteger();
    var provider = new StructuredModelProvider() {
      public StructuredModelResponse generate(StructuredModelRequest request) { throw new AssertionError(); }
      public StructuredModelResponse generate(StructuredModelRequest request, Consumer<StructuredModelRawCapture> observer) {
        int number = calls.incrementAndGet();
        ObjectNode input = (ObjectNode) JSON.parseStrictJson(request.untrustedInputJson());
        ObjectNode answer = N.objectNode().put("taskRef", request.taskId());
        String question = input.path("questions").get(0).path("questionRef").asText();
        String evidenceUnit = supplement && number >= 3 ? "unit:device-supplement" : "unit:device-definition";
        if (request.taskKind().equals("ONTOLOGY_SCOPED_CHECK")) {
          answer.put("schemaVersion", "scoped-atomic-review-response-"+(typed?"v3":"v2"));
          ObjectNode reviews = answer.putObject("atomicReviews");
          for (JsonNode atom : input.path("atoms")) {
            ObjectNode v = reviews.putObject(atom.path("atomRef").asText()).put("decision", number == 2 ? "REJECT" : "ACCEPT").put("reason", number == 2 ? "The claim confuses the registered role" : "The target role is supported");
            v.putArray("evidence").addObject().put("unitRef", evidenceUnit).put("startLine", 1).put("endLine", 1);
          }
          answer.putObject("unansweredRequirements").putArray(question);
        } else {
          answer.put("schemaVersion", (request.taskKind().equals("ONTOLOGY_SCOPED_READ") ? "ontology-scoped-relation-response-" : "scoped-atomic-correction-response-")+(typed?"v3":"v2"));
          ObjectNode q = answer.putObject("questionAnswers").putObject(question).put("outcome", "PROPOSE");
          ObjectNode statement = q.putArray("items").addObject().put("mode", "NEW_STATEMENT").putObject("statement").put("kind", "RECORD_FIELD").put("targetRef", "record:device").put("field", "meaning").put("value", number == 1 ? "Incorrect role" : "Supported role").put("scope", "selected source");
          statement.putArray("evidence").addObject().put("unitRef", evidenceUnit).put("startLine", 1).put("endLine", 1);
          ArrayNode missing = q.putArray("missingSources");
          if (supplement && number == 1) missing.add("source:device-supplement");
          if (number == 3) {
            assertThat(input.path("errors").toString()).contains("The claim confuses the registered role");
            assertThat(input.path("priorProposal").path("questionAnswers").path(question).path("items").get(0).path("statement").path("value").asText()).isEqualTo("Incorrect role");
            if (supplement) {
              assertThat(input.path("sourceUnits").toString()).contains("source:device-supplement", "The supplemental registered role is documented here.");
              assertThat(input.path("codeUnits").toString()).contains("unit:device-supplement");
              assertThat(input.path("questions")).hasSize(1);
              assertThat(input.at("/questions/0/targetRefs")).containsExactly(N.textNode("record:device"));
              assertThat(input.at("/questions/0/operationRefs")).containsExactly(N.textNode("operation:device-meaning"));
            }
          }
        }
        var raw = JSON.encodeCanonical(answer);
        observer.accept(StructuredModelRawCapture.fromActual(raw));
        return new StructuredModelResponse(raw, new ModelRuntimeIdentityV1("scripted", "luna", "low", "read-only"));
      }
    };
    var refiner = new OntologyBusinessRefiner(provider, new BoundedModelJobExecutor(1, Map.of("ontology-refinement", 1)), store);
    ObjectNode input = OntologyScopedLiveMaterialTest.input("READ");
    if(typed)input.put("schemaVersion","ontology-scoped-relation-material-v3");
    if (supplement) {
      String question = input.at("/questions/0/questionRef").asText();
      ((ObjectNode) input.path("questions").get(0)).withArray("operationRefs").add("operation:device-meaning");
      input.withArray("sourceMenu").addObject().put("sourceRef", "source:device-supplement")
          .putArray("questionRefs").add(question);
      ((ObjectNode) input.path("sourceMenu").get(0)).putArray("operationRefs").add("operation:device-meaning");
    }
    ObjectNode goal = N.objectNode().put("scopeRef", input.path("scopeRef").asText()).put("initialStage", "READ").put("stableIdentity", "c".repeat(64)).put("nextRound", 1);
    goal.set("input", input); var sourceMap=OntologyScopedLiveMaterialTest.sourceMap("READ");
    if(typed)((ObjectNode)sourceMap.path("scopedReadingTask")).put("protocolVersion","scoped-live-v2");
    if(audited) sourceMap.putArray("supplementAuthorization");
    if (supplement) {
      ObjectNode selected = sourceMap.putObject("supplementUnits").putObject("source:device-supplement");
      selected.putArray("questionRefs").add(input.at("/questions/0/questionRef").asText());
      selected.putArray("operationRefs").add("operation:device-meaning");
      selected.putArray("sourceUnits").addObject().put("sourceRef", "source:device-supplement")
          .put("text", "The supplemental registered role is documented here.");
      selected.putArray("codeUnits").addObject().put("unitRef", "unit:device-supplement")
          .put("sourceRef", "source:device-supplement").put("startLine", 1).put("endLine", 1);
    }
    goal.set("sourceMap",sourceMap);
    ObjectNode result;
    try {
      result = (ObjectNode) OntologyRecordCorrectionLoop.class.getMethod("executeScopedLive", AnalysisRunId.class, OntologyRefinementInput.Scope.class, OntologyRefinementInput.Budget.class, PrivateModelJobResultStore.ReadingBudgetBinding.class, OntologyBusinessRefiner.class, ArrayNode.class, int.class)
          .invoke(new OntologyRecordCorrectionLoop(store), new AnalysisRunId("analysis-run:" + "4".repeat(64)), new OntologyRefinementInput.Scope("selected", List.of("task:synthetic-live-reading")), new OntologyRefinementInput.Budget("bounded", 10, 1, 0), shared, refiner, N.arrayNode().add(goal), 10);
    } catch (InvocationTargetException e) { throw new AssertionError(e.getCause()); }
    assertThat(calls).hasValue(4);
    assertThat(result.path("modelStarts").asInt()).isEqualTo(4);
    assertThat(result.at("/sessions/0/readings").size()).isEqualTo(4);
    assertThat(store.ontologyRefinementRecordAttemptSnapshot("c".repeat(64), 3).path("usedAttempts").asInt()).isEqualTo(2);
    assertThat(store.ontologyReadingBudget(shared).path("observedStarts").asInt()).isEqualTo(4);
    var reopen = OntologyRecordCorrectionLoop.class.getMethod("reopenScopedLiveSessions", PrivateModelJobResultStore.class,
        AnalysisRunId.class, ArrayNode.class, ObjectNode.class);
    Object rebuilt = reopen.invoke(null, store, new AnalysisRunId("analysis-run:" + "4".repeat(64)), N.arrayNode().add(goal), result);
    assertThat(rebuilt).isEqualTo(result.path("sessions"));
    if (audited) {
      ArrayNode observations = OntologyRecordCorrectionLoop.reopenScopedLiveObservations(store,
          new AnalysisRunId("analysis-run:" + "4".repeat(64)), N.arrayNode().add(goal), result, 10);
      assertThat(observations.at("/0/state").asText()).isEqualTo("CHECKED");
      assertThat(observations.at("/0/taskWitnesses")).hasSize(4);
      assertThat(observations.at("/0/questions")).isEqualTo(input.path("questions"));
      if (supplement) {
        assertThat(result.path("supplements")).hasSize(1);
        assertThat(result.at("/supplements/0/sourceRef").asText()).isEqualTo("source:device-supplement");
        assertThat(result.at("/supplements/0/questionRefs")).containsExactly(N.textNode("question:device-meaning"));
        assertThat(result.at("/supplements/0/operationRefs")).containsExactly(N.textNode("operation:device-meaning"));
        ObjectNode correctionMap = (ObjectNode) result.at("/sessions/0/readings/2/outcome/metadata/sourceMap");
        JsonNode grant = correctionMap.path("supplementAuthorization").get(0);
        assertThat(grant.path("unitRef").asText()).isEqualTo("unit:device-supplement");
        assertThat(grant.path("questionRef").asText()).isEqualTo("question:device-meaning");
        assertThat(grant.path("targetRefs")).containsExactly(N.textNode("record:device"));
        assertThat(grant.path("operationRefs")).containsExactly(N.textNode("operation:device-meaning"));
        JsonNode reopenedCorrection = ((JsonNode) rebuilt).at("/0/readings/2");
        ObjectNode reopenedCorrectionInput = (ObjectNode) JSON.parseStrictJson(ImmutableBytes.copyOf(
            Base64.getDecoder().decode(reopenedCorrection.at("/outcome/request/inputBase64").asText())));
        assertThat(reopenedCorrectionInput.path("sourceUnits").toString())
            .contains("source:device-supplement", "The supplemental registered role is documented here.");
        for (int task = 0; task < result.path("tasks").size(); task++) {
          String key = result.path("tasks").get(task).asText();
          assertThat(store.readOntologyRaw(key).orElseThrow().status())
              .isEqualTo(StructuredModelRawCapture.Status.COMPLETE);
        }
      }
      Path partialRoot = Files.createDirectory(journal.resolve("partial"));
      var partial = new PrivateModelJobResultStore(partialRoot,
          new AnalysisRunId("analysis-run:" + "4".repeat(64)), "ontology-refinement");
      for (int n=0;n<3;n++) {
        String key = result.path("tasks").get(n).asText();
        partial.writeOntologyStarted(key,store.readOntologyStarted(key).orElseThrow());
        partial.writeOntologyOutcome(key,store.readOntologyOutcome(key).orElseThrow());
        partial.writeOntologyRaw(key,store.readOntologyRaw(key).orElseThrow());
      }
      ObjectNode forgedComplete = result.deepCopy();
      ((ArrayNode) forgedComplete.path("tasks")).remove(3);
      forgedComplete.put("startAttempts",3).put("modelStarts",3).put("newModelStarts",3);
      ((ObjectNode) forgedComplete.at("/scopeDecisionEvidence/0"))
          .put("startAttemptsAtDecision",3).put("nextRound",1);
      assertThatThrownBy(() -> OntologyRecordCorrectionLoop.reopenScopedLiveObservations(partial,
          new AnalysisRunId("analysis-run:" + "4".repeat(64)), N.arrayNode().add(goal), forgedComplete, 10))
          .isInstanceOf(IllegalArgumentException.class);
    }
    ObjectNode forged = result.deepCopy();
    ((ObjectNode) forged.at("/sessions/0/readings/0/outcome")).put("disposition", "ADOPTED");
    assertThat(reopen.invoke(null, store, new AnalysisRunId("analysis-run:" + "4".repeat(64)), N.arrayNode().add(goal), forged)).isEqualTo(rebuilt);
  }
}
