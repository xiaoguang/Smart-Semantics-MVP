package org.sourceanalysis.app.analysis.knowledge;

import static org.assertj.core.api.Assertions.*;

import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.sourceanalysis.app.adapter.provider.StructuredModelProvider;
import org.sourceanalysis.app.adapter.provider.StructuredModelRawCapture;
import org.sourceanalysis.app.adapter.provider.StructuredModelRequest;
import org.sourceanalysis.app.adapter.provider.StructuredModelResponse;
import org.sourceanalysis.app.analysis.interpretation.ModelRuntimeIdentityV1;
import org.sourceanalysis.app.artifact.AnalysisRunId;
import org.sourceanalysis.app.runtime.modeljob.BoundedModelJobExecutor;
import org.sourceanalysis.app.runtime.modeljob.PrivateModelJobResultStore;

/** The real Loop owns terminal proposal handling; the Provider supplies neutral captured replies. */
class OntologyNativeRelationSetUnresolvedLoopTest {
  @TempDir Path directory;

  @Test void needsSourceProposalStopsWithoutCheckAndReopensItsCompletedCapture() throws Exception {
    assertTerminalProposal("NEEDS_SOURCE");
  }

  @Test void unresolvedProposalStopsWithoutCheckAndReopensItsCompletedCapture() throws Exception {
    assertTerminalProposal("UNRESOLVED");
  }

  @Test void proposedRelationSetStillRunsCheckAndReopensTheExactPair() throws Exception {
    Fixture fixture = execute("PROPOSE");
    assertThat(fixture.calls()).hasValue(2);
    assertThat(fixture.report().at("/dispositions/0/state").asText()).isEqualTo("CHECKED");
    ArrayNode sessions = OntologyRecordCorrectionLoop.reopenScopedLiveSessions(
        fixture.store(), fixture.run(), fixture.goals(), fixture.report());
    assertThat(sessions).hasSize(1);
    assertThat(sessions.get(0).path("readings")).hasSize(2);
    assertThat(sessions.get(0).at("/readings/0/outcome/response/questionAnswers/issue:one/items")).hasSize(3);
    assertThat(sessions.get(0).at("/readings/1/outcome/response/replacementReview/decision").asText())
        .isEqualTo("ACCEPT");
    assertThat(fixture.calls()).hasValue(2);
  }

  @Test void programLocatedUnitResponseRunsActualCheckAndReopensWithoutInventedCoordinates() throws Exception {
    Fixture fixture=execute("PROPOSE_UNITS");assertThat(fixture.calls()).hasValue(2);
    assertThat(fixture.report().at("/dispositions/0/state").asText()).isEqualTo("CHECKED");
    ArrayNode sessions=OntologyRecordCorrectionLoop.reopenScopedLiveSessions(fixture.store(),fixture.run(),fixture.goals(),fixture.report());
    assertThat(sessions).hasSize(1);assertThat(sessions.get(0).path("readings")).hasSize(2);
    assertThat(sessions.get(0).at("/readings/0/outcome/response/questionAnswers/issue:one/items/0/statement/evidence/0/startLine").isMissingNode()).isTrue();
  }

  @Test void finiteSubgraphCheckDoesNotReCorrectARejectedUnneededExtra()throws Exception {
    Fixture f=execute("PROPOSE_SUBGRAPH");assertThat(f.calls()).hasValue(2);
    assertThat(f.report().at("/dispositions/0/state").asText()).isEqualTo("CHECKED");
    ArrayNode sessions=OntologyRecordCorrectionLoop.reopenScopedLiveSessions(f.store(),f.run(),f.goals(),f.report());
    assertThat(sessions).hasSize(1);assertThat(sessions.at("/0/readings/1/outcome/response/atomicReviews/f1/decision").asText()).isEqualTo("REJECT");
    assertThat(f.store().ontologyRefinementRecordAttemptSnapshot(f.goals().get(0).path("stableIdentity").asText(),3).path("usedAttempts").asInt()).isEqualTo(1);
  }

  private void assertTerminalProposal(String terminal) throws Exception {
    Fixture fixture = execute(terminal);
    assertThat(fixture.calls()).hasValue(1);
    assertThat(fixture.report().at("/dispositions/0/state").asText()).isEqualTo(terminal);
    assertThat(fixture.report().path("tasks")).hasSize(1);
    assertThat(fixture.report().path("sessions")).isEmpty();
    assertThat(fixture.report().path("startAttempts").asInt()).isEqualTo(1);
    assertThat(fixture.report().path("unknownStarts").asInt()).isZero();
    String correctTask = fixture.report().path("tasks").get(0).asText();
    ObjectNode saved = fixture.store().readOntologyOutcome(correctTask).orElseThrow();
    assertThat(saved.at("/metadata/requestEnded").asBoolean()).isTrue();
    assertThat(saved.at("/metadata/structureValid").asBoolean()).isTrue();
    assertThat(saved.path("response")).isEqualTo(unresolvedResponse(terminal, correctTask));
    assertThat(fixture.store().ontologyRefinementRecordAttemptSnapshot(
        fixture.goals().get(0).path("stableIdentity").asText(), 3).path("usedAttempts").asInt())
        .isEqualTo(1);
    assertThat(OntologyRecordCorrectionLoop.reopenScopedLiveSessions(
        fixture.store(), fixture.run(), fixture.goals(), fixture.report())).isEmpty();
    ArrayNode observations = OntologyRecordCorrectionLoop.reopenScopedLiveObservations(
        fixture.store(), fixture.run(), fixture.goals(), fixture.report(), 2);
    assertThat(observations).hasSize(1);
    assertThat(observations.get(0).path("reason").asText()).isEqualTo(terminal);
    assertThat(observations.get(0).path("state").asText()).isNotEqualTo("CHECKED");
    assertThat(fixture.calls()).hasValue(1);
  }

  private Fixture execute(String terminal) throws Exception {
    var run = AnalysisRunId.parse("analysis-run:" + "b".repeat(64));
    var store = new PrivateModelJobResultStore(Files.createDirectories(directory.resolve(terminal)), run, "ontology-refinement");
    var shared = store.bindOntologyReadingBudget("a".repeat(64), List.of("entry:neutral"), 2, 1);
    ObjectNode map = normalMap("CORRECT", "repair:one");
    if("PROPOSE_UNITS".equals(terminal))((ObjectNode)map.path("nativeRelationSetPolicy")).put("schemaVersion","ontology-native-relation-set-policy-with-program-located-units");
    if("PROPOSE_SUBGRAPH".equals(terminal)) {
      ((ObjectNode)map.path("nativeRelationSetPolicy")).put("schemaVersion","ontology-native-relation-set-policy-with-shared-source-quotes");
      map.put("nativeRelationSetCheckMode","review-bound-source-evidence-by-local-claim");
    }
    map.putArray("supplementAuthorization");
    map.putObject("supplementUnits");
    ObjectNode goal = OntologyNativeRelationSetRepairTest.N.objectNode()
        .put("scopeRef", "scope:neutral").put("initialStage", "CORRECT")
        .put("stableIdentity", map.at("/nativeRelationSetPolicy/baseRepairPolicy/stableIdentity").asText())
        .put("nextRound", 1);
    goal.set("input", OntologyNativeRelationSetRepairTest.input());
    goal.set("sourceMap", map);
    ArrayNode goals = OntologyNativeRelationSetRepairTest.N.arrayNode().add(goal);
    AtomicInteger calls = new AtomicInteger();
    StructuredModelProvider provider = new StructuredModelProvider() {
      @Override public StructuredModelResponse generate(StructuredModelRequest request) {
        throw new AssertionError("Actual capture is required");
      }

      @Override public StructuredModelResponse generate(StructuredModelRequest request,
          java.util.function.Consumer<StructuredModelRawCapture> capture) {
        calls.incrementAndGet();
        ObjectNode response;
        if ("ONTOLOGY_SCOPED_CORRECTION".equals(request.taskKind())) {
          response = terminal.startsWith("PROPOSE")
              ? OntologyNativeRelationSetRepairTest.proposal().put("taskRef", request.taskId())
              : unresolvedResponse(terminal, request.taskId());
          if("PROPOSE_UNITS".equals(terminal)||"PROPOSE_SUBGRAPH".equals(terminal)){response.put("schemaVersion","ontology-native-relation-set-response-with-unit-references");OntologyNativeRelationSetRepairTest.removeCoordinates(response);}
        } else {
          assertThat(terminal).startsWith("PROPOSE");
          assertThat(request.taskKind()).isEqualTo("ONTOLOGY_SCOPED_CHECK");
          ObjectNode actual = (ObjectNode) OntologyNativeRelationSetRepairTest.C
              .parseStrictJson(request.untrustedInputJson());
          assertThat(actual.at("/currentRelationSet/relations")).hasSize(2);
          try {
            ObjectNode checkMap = map.deepCopy();
            ((ObjectNode) checkMap.path("scopedReadingTask"))
                .put("stage", "CHECK").put("taskKey", request.taskId());
            ObjectNode reopened=OntologyRefinementMaterial.authenticateNativeRepairPresentedInput(actual,checkMap);
            var checked = OntologyRefinementMaterial.prepareScopedLive("CHECK",reopened,checkMap);
            response = ("PROPOSE_SUBGRAPH".equals(terminal)?OntologyNativeRelationSetLocalClaimCheckTest.accepted(checked):OntologyNativeRelationSetRepairTest.accepted(checked)).put("taskRef", request.taskId());
            if("PROPOSE_SUBGRAPH".equals(terminal))response.with("atomicReviews").with("f1").put("decision","REJECT").put("reason","Unneeded extra not established");
          } catch (Exception invalid) {
            throw new AssertionError("The CHECK must contain the actual neutral relation set", invalid);
          }
        }
        var raw = OntologyNativeRelationSetRepairTest.C.encodeCanonical(response);
        capture.accept(StructuredModelRawCapture.fromActual(raw));
        return new StructuredModelResponse(raw,
            new ModelRuntimeIdentityV1("scripted", "luna", "low", "neutral"));
      }
    };
    var refiner = new OntologyBusinessRefiner(provider,
        new BoundedModelJobExecutor(1, Map.of("ontology-refinement", 1)), store);
    ObjectNode report = new OntologyRecordCorrectionLoop(store).executeScopedLive(run,
        new OntologyRefinementInput.Scope("neutral", List.of("local:neutral")),
        new OntologyRefinementInput.Budget("neutral", 2, 1, 0), shared, refiner, goals, 2);
    return new Fixture(run, store, goals, report, calls);
  }

  private static ObjectNode normalMap(String stage, String task) throws Exception {
    ObjectNode map = OntologyNativeRelationSetRepairTest.map(stage, task);
    ((ObjectNode) map.at("/scopedReadingTask/modelConfiguration"))
        .put("serviceTier", "default").put("fastMode", false);
    return map;
  }

  private static ObjectNode unresolvedResponse(String terminal, String task) {
    ObjectNode response = OntologyNativeRelationSetRepairTest.proposal().put("taskRef", task);
    ObjectNode answer = (ObjectNode) response.at("/questionAnswers/issue:one");
    answer.put("outcome", terminal);
    answer.putArray("items");
    answer.putArray("missingSources");
    if ("NEEDS_SOURCE".equals(terminal)) answer.withArray("missingSources").add("source:missing");
    for (var value : answer.path("originalCoverage")) {
      ObjectNode disposition = (ObjectNode) value;
      disposition.put("disposition", "RETAINED_UNRESOLVED").put("reason", "A necessary supporting definition remains unavailable");
      disposition.putArray("statementKeys");
    }
    return response;
  }

  private record Fixture(AnalysisRunId run, PrivateModelJobResultStore store, ArrayNode goals,
      ObjectNode report, AtomicInteger calls) {}
}
