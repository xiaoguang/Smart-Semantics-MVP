package org.sourceanalysis.app.analysis.knowledge;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.lang.reflect.Method;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.sourceanalysis.app.adapter.provider.StructuredModelProvider;
import org.sourceanalysis.app.adapter.provider.StructuredModelRawCapture;
import org.sourceanalysis.app.adapter.provider.StructuredModelRequest;
import org.sourceanalysis.app.adapter.provider.StructuredModelResponse;
import org.sourceanalysis.app.analysis.interpretation.ModelRuntimeIdentityV1;
import org.sourceanalysis.app.artifact.AnalysisRunId;
import org.sourceanalysis.app.artifact.CanonicalJsonCodec;
import org.sourceanalysis.app.runtime.modeljob.BoundedModelJobExecutor;
import org.sourceanalysis.app.runtime.modeljob.PrivateModelJobResultStore;

class OntologyReadingDrivenClaimReviewTest {
  private static final JsonNodeFactory N = JsonNodeFactory.instance;
  private static final CanonicalJsonCodec JSON = new CanonicalJsonCodec();
  private static final String CONTRACT = "ontology-reading-driven-claim-review";
  @TempDir Path journal;

  @Test void ordinaryMetricOpinionKeepsUnknownAndCannotExpressCorrection() {
    ObjectNode goal = goal();
    var prepared = OntologyRefinementMaterial.prepareScopedLive("READ", (ObjectNode) goal.path("input"),
        (ObjectNode) goal.path("sourceMap"));
    ObjectNode answer = answer(prepared.request().taskId(), "UNRESOLVED", "Unknown formula meaning");
    assertThat(OntologyRefinementMaterial.parseScopedLive(prepared, JSON.encodeCanonical(answer))).isEqualTo(answer);
    assertThat(prepared.schema().toString()).doesNotContain("recordReview", "knownIssueDispositions", "quantityKind", "changes");
    assertThat(prepared.input().at("/records/0/value/details/0/value").asText()).isEqualTo("value / value / value");
    assertThatThrownBy(() -> OntologyRefinementMaterial.prepareScopedLive("CORRECT", (ObjectNode) goal.path("input"),
        (ObjectNode) goal.path("sourceMap"))).isInstanceOf(IllegalArgumentException.class);
  }

  @Test void ordinaryBlindPairStopsAfterDisagreementAndRestoresWithoutCalls() throws Exception {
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
    var sent = new ArrayList<ObjectNode>();
    var kinds = new ArrayList<String>();
    StructuredModelProvider provider = new StructuredModelProvider() {
      public StructuredModelResponse generate(StructuredModelRequest request) { throw new AssertionError("raw observer required"); }
      public StructuredModelResponse generate(StructuredModelRequest request, Consumer<StructuredModelRawCapture> observer) {
        ObjectNode input = (ObjectNode) JSON.parseStrictJson(request.untrustedInputJson());
        assertThat(input.has("actualProposal")).isFalse();
        assertThat(input.has("atoms")).isFalse();
        assertThat(input.toString()).doesNotContain("FIRST_PRIVATE_OPINION");
        sent.add(input); kinds.add(request.taskKind());
        int n = calls.incrementAndGet();
        var raw = JSON.encodeCanonical(answer(request.taskId(), n == 1 ? "SUPPORTED" : "CONTRADICTED",
            n == 1 ? "FIRST_PRIVATE_OPINION" : "Independent wrong opinion is still only an opinion"));
        observer.accept(StructuredModelRawCapture.fromActual(raw));
        return new StructuredModelResponse(raw, new ModelRuntimeIdentityV1("scripted", "luna", "low", "read-only"));
      }
    };
    var refiner = new OntologyBusinessRefiner(provider, new BoundedModelJobExecutor(1, Map.of("ontology-refinement", 1)), store);
    ArrayNode goals = N.arrayNode().add(goal());
    ArrayNode original = goals.deepCopy();
    var scope = new OntologyRefinementInput.Scope("selected", List.of("task:one"));
    var budget = new OntologyRefinementInput.Budget("bounded", 4, 1, 0);
    var loop = new OntologyRecordCorrectionLoop(store);
    var report = loop.executeScopedLive(run, scope, budget, shared, refiner, goals, 4);
    assertThat(calls).hasValue(2);
    assertThat(kinds).containsExactly("ONTOLOGY_SCOPED_READ", "ONTOLOGY_SCOPED_CHECK");
    ObjectNode left = sent.get(0).deepCopy(), right = sent.get(1).deepCopy();
    left.remove("taskRef"); right.remove("taskRef");
    assertThat(right).isEqualTo(left);
    assertThat(goals).isEqualTo(original);
    assertThat(report.at("/sessions/0/readings")).hasSize(2);
    assertThat(report.path("supplements")).isEmpty();
    assertThat(receipts(goals, (ArrayNode) report.path("sessions")).at("/0/pairState").asText()).isEqualTo("DISAGREED");
    assertThat(receipts(goals, (ArrayNode) report.path("sessions")).at("/0/adoption").asText()).isEqualTo("NOT_APPLIED");
    var restored = loop.restoreCompletedNativeReviewBatch(run, scope, budget, shared, goals, 4);
    assertThat(restored.path("sessions")).isEqualTo(report.path("sessions"));
    assertThat(restored.path("newModelStarts").asInt()).isZero();
    assertThat(calls).hasValue(2);
    ArrayNode drift = goals.deepCopy();
    ((ObjectNode) drift.at("/0/input/records/0/value")).put("meaning", "substituted preimage");
    assertThatThrownBy(() -> OntologyRecordCorrectionLoop.reopenScopedLiveSessions(store, run, drift, report, shared, 4))
        .isInstanceOf(IllegalArgumentException.class);
  }

  @Test void sameWrongOpinionsAndUnknownsRemainNotAppliedAndMissingPairIncomplete() throws Exception {
    ArrayNode goals = N.arrayNode().add(goal());
    for (String conclusion : List.of("SUPPORTED", "UNRESOLVED")) {
      ArrayNode sessions = N.arrayNode();
      ArrayNode readings = sessions.addObject().put("sessionRef", "scope:one").putArray("readings");
      for (String stage : List.of("READ", "CHECK")) {
        ObjectNode outcome = readings.addObject().putObject("outcome").put("taskKey", "task:" + stage);
        outcome.set("response", answer("task:" + stage, conclusion, "Both readers may be wrong"));
        outcome.putObject("metadata").putObject("sourceMap").putObject("scopedReadingTask").put("stage", stage);
      }
      assertThat(receipts(goals, sessions).at("/0/pairState").asText()).isEqualTo("AGREED");
      assertThat(receipts(goals, sessions).at("/0/adoption").asText()).isEqualTo("NOT_APPLIED");
      readings.remove(1);
      assertThat(receipts(goals, sessions).at("/0/pairState").asText()).isEqualTo("INCOMPLETE");
      assertThat(receipts(goals, sessions).at("/0/adoption").asText()).isEqualTo("NOT_APPLIED");
    }
  }

  @Test void ordinaryReceiptsRetainTheCompleteIndependentAnswers() throws Exception {
    ArrayNode goals = N.arrayNode().add(goal()), sessions = N.arrayNode();
    ((ObjectNode) goals.at("/0/sourceMap")).put("ordinaryReviewScope", "ALL_MODEL_RECORDS");
    ArrayNode readings = sessions.addObject().put("sessionRef", "scope:one").putArray("readings");
    List<ObjectNode> answers = new ArrayList<>();
    for (String stage : List.of("READ", "CHECK")) {
      ObjectNode response = answer("task:" + stage, stage.equals("READ") ? "UNRESOLVED" : "SUPPORTED",
          stage.equals("READ") ? "Unknown: the metric might mean an unrelated quantity" : "A confidently wrong second opinion");
      ((ArrayNode) response.at("/questionAnswers/question:one/limitations")).add("The evidence may be incomplete");
      answers.add((ObjectNode) response.at("/questionAnswers/question:one"));
      ObjectNode outcome = readings.addObject().putObject("outcome").put("taskKey", "task:" + stage);
      outcome.set("response", response);
      outcome.putObject("metadata").putObject("sourceMap").putObject("scopedReadingTask").put("stage", stage);
    }
    JsonNode receipt = receipts(goals, sessions).get(0);
    assertThat(receipt.at("/reading/answer")).isEqualTo(answers.get(0));
    assertThat(receipt.at("/independentCheck/answer")).isEqualTo(answers.get(1));
    assertThat(receipt.path("pairState").asText()).isEqualTo("DISAGREED");
    assertThat(receipt.path("adoption").asText()).isEqualTo("NOT_APPLIED");
    ((ObjectNode) goals.at("/0/sourceMap")).remove("ordinaryReviewScope");
    assertThat(receipts(goals, sessions).at("/0/reading").has("answer")).isFalse();
  }

  @Test void preparationRetainsAllFourKindsAndExactRecordOwnersWithoutBusinessCategories() {
    for (String kind : List.of("LOCAL", "REFERENCE", "COMPUTATION", "BUSINESS_BINDING")) {
      ObjectNode template = goal();
      ObjectNode material = ((ObjectNode) template.at("/input/evidenceMaterial")).deepCopy();
      ((ObjectNode) material.path("task")).put("kind", kind);
      ArrayNode records = N.arrayNode();
      ObjectNode packet = N.objectNode();
      packet.putArray("sourceUnits"); packet.putArray("codeUnits");
      packet.putObject("taskCodeUnits").putArray("task:one");
      packet.putObject("taskSourceAliases");
      ObjectNode owners = packet.putObject("recordSourceTasks");
      ObjectNode menu = N.objectNode().put("schemaVersion", CONTRACT + "-questions")
          .put("materialTaskRef", "task:one").put("scopeRef", "scope:ordinary");
      ObjectNode question = menu.putArray("questions").addObject().put("questionKind", "MODEL_RECORD");
      ArrayNode targets = question.putArray("targetRefs");
      question.putArray("reviewedFields").add("meaning");
      question.putArray("operationRefs"); question.putArray("sourceObservationRefs");
      for (String category : List.of("entities", "identities", "properties", "relations", "actions", "rules", "processes", "dimensions", "measures", "metrics")) {
        String ref = "record:" + category;
        ObjectNode record = records.addObject().put("recordRef", ref).put("category", category);
        record.set("value", template.at("/input/records/0/value").deepCopy());
        targets.add(ref); owners.put(ref, "task:one");
      }
      ArrayNode prepared = OntologyRefinementMaterial.prepareReadingDrivenClaimReviewGoals(records, packet, material, menu,
          (ObjectNode) template.at("/sourceMap/scopedReadingTask/modelConfiguration"), "snapshot:neutral");
      assertThat(prepared.at("/0/input/evidenceMaterial")).isEqualTo(material);
      assertThat(prepared.at("/0/input/records")).isEqualTo(records);
      assertThat(prepared.at("/0/input/schemaVersion").asText()).isEqualTo(CONTRACT);
      assertThat(prepared.at("/0/sourceMap/scopedReadingTask/scopeTaskRefs")).containsExactly(N.textNode("task:one"));
      owners.put("record:metrics", "foreign:task");
      assertThatThrownBy(() -> OntologyRefinementMaterial.prepareReadingDrivenClaimReviewGoals(records, packet, material, menu,
          (ObjectNode) template.at("/sourceMap/scopedReadingTask/modelConfiguration"), "snapshot:neutral"))
          .isInstanceOf(IllegalArgumentException.class);
    }
  }

  private static ArrayNode receipts(ArrayNode goals, ArrayNode sessions) throws Exception {
    Method compare = OntologyReviewedComposition.class.getDeclaredMethod("existingClaimReceipts", ArrayNode.class, ArrayNode.class);
    compare.setAccessible(true);
    return (ArrayNode) compare.invoke(null, goals, sessions);
  }

  private static ObjectNode answer(String task, String conclusion, String reason) {
    ObjectNode answer = N.objectNode().put("schemaVersion", CONTRACT + "-response").put("taskRef", task);
    answer.putObject("questionAnswers").putObject("question:one").put("conclusion", conclusion).put("reason", reason).putArray("limitations");
    return answer;
  }

  private static ObjectNode goal() {
    ObjectNode goal = OntologyProgramLocatedEvidenceTest.goal();
    ((ObjectNode) goal.path("sourceMap")).put("nativeMemberReviewContract", CONTRACT);
    ObjectNode input = (ObjectNode) goal.path("input");
    input.put("schemaVersion", CONTRACT);
    ((ObjectNode) input.path("evidenceMaterial")).putObject("task").put("taskRef", "task:one").put("kind", "COMPUTATION");
    ObjectNode record = (ObjectNode) input.at("/records/0");
    record.put("category", "metrics");
    ObjectNode value = record.putObject("value").put("businessName", "Unknown metric").put("meaning", "A model assertion");
    value.putArray("relatedRefs"); value.putArray("conditions"); value.putArray("evidence"); value.putArray("limitations");
    value.putArray("details").addObject().put("name", "formula").put("value", "value / value / value").putArray("relatedRefs");
    ObjectNode question = (ObjectNode) input.at("/questions/0");
    question.put("questionKind", "MODEL_RECORD");
    question.putArray("reviewedFields").add("meaning").add("details");
    return goal;
  }
}
