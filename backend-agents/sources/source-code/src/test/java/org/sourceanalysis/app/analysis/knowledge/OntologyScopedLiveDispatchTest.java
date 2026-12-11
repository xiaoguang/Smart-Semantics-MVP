package org.sourceanalysis.app.analysis.knowledge;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.lang.reflect.InvocationTargetException;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.sourceanalysis.app.adapter.provider.*;
import org.sourceanalysis.app.analysis.interpretation.ModelRuntimeIdentityV1;
import org.sourceanalysis.app.artifact.*;
import org.sourceanalysis.app.runtime.modeljob.*;

/** Native scoped jobs must retain the existing journal, raw capture and physical budget. */
class OntologyScopedLiveDispatchTest {
  private static final JsonNodeFactory N = JsonNodeFactory.instance;
  private static final CanonicalJsonCodec JSON = new CanonicalJsonCodec();
  @TempDir Path journal;

  @Test void nativeStageReachesProviderAndIsSavedWithoutBeingRelabelledBuild() throws Exception {
    AtomicInteger calls = new AtomicInteger();
    var store = new PrivateModelJobResultStore(journal, new AnalysisRunId("analysis-run:" + "a".repeat(64)), "ontology-refinement");
    var budget = store.bindOntologyReadingBudget("b".repeat(64), List.of("c".repeat(64)), 10, 1);
    var refiner = new OntologyBusinessRefiner(provider(calls, false), new BoundedModelJobExecutor(1, Map.of("ontology-refinement", 1)), store);
    var prepared = prepared();
    var results = invoke(refiner, prepared, budget);
    assertThat(calls).hasValue(1);
    assertThat(results.get(0).toJson().path("kind").asText()).isEqualTo("ONTOLOGY_SCOPED_READ");
    assertThat(results.get(0).toJson().at("/metadata/structureValid").asBoolean()).isTrue();
    assertThat(store.readOntologyStarted("new-read").orElseThrow().path("kind").asText()).isEqualTo("ONTOLOGY_SCOPED_READ");
    assertThat(store.readOntologyRaw("new-read")).isPresent();
    assertThat(store.ontologyReadingBudget(budget).path("observedStarts").asInt()).isEqualTo(1);
    String fingerprint = results.get(0).toJson().at("/metadata/inputFingerprint").asText();
    PrivateModelJobResultStore.class.getMethod("verifyCompletedOntologyReadingStart",
        PrivateModelJobResultStore.ReadingBudgetBinding.class, String.class, String.class)
        .invoke(store, budget, "new-read", fingerprint);
    invoke(refiner, prepared, budget);
    assertThat(calls).hasValue(1);
  }

  @Test void malformedNativeReplyStillPreservesActualRawWithoutImplicitRetry() throws Exception {
    AtomicInteger calls = new AtomicInteger();
    var store = new PrivateModelJobResultStore(journal, new AnalysisRunId("analysis-run:" + "d".repeat(64)), "ontology-refinement");
    var budget = store.bindOntologyReadingBudget("b".repeat(64), List.of("c".repeat(64)), 10, 1);
    var refiner = new OntologyBusinessRefiner(provider(calls, true), new BoundedModelJobExecutor(1, Map.of("ontology-refinement", 1)), store);
    var result = invoke(refiner, prepared(), budget).get(0).toJson();
    assertThat(result.at("/metadata/structureValid").asBoolean()).isFalse();
    assertThat(calls).hasValue(1);
    assertThat(store.readOntologyRaw("new-read").orElseThrow().capturedUtf8().copyToByteArray()).isEqualTo("{bad".getBytes(java.nio.charset.StandardCharsets.UTF_8));
  }

  @Test void typedLiveProtocolUsesTheSameProviderRawStoreAndBudget() throws Exception {
    AtomicInteger calls=new AtomicInteger();
    var store=new PrivateModelJobResultStore(journal,new AnalysisRunId("analysis-run:"+"e".repeat(64)),"ontology-refinement");
    var shared=store.bindOntologyReadingBudget("b".repeat(64),List.of("c".repeat(64)),10,1);
    var before=prepared();var map=before.sourceMap().deepCopy();
    ((ObjectNode)map.path("scopedReadingTask")).put("protocolVersion","scoped-live-v2");
    var read=new OntologyRefinementInput.PreparedRead(before.request(),before.input(),before.schema(),map,before.presentedUtf8Bytes());
    var refiner=new OntologyBusinessRefiner(provider(calls,false),new BoundedModelJobExecutor(1,Map.of("ontology-refinement",1)),store);
    assertThat(invoke(refiner,read,shared).get(0).toJson().at("/metadata/requestStarted").asBoolean()).isTrue();
    assertThat(calls).hasValue(1);assertThat(store.readOntologyRaw("new-read")).isPresent();
    assertThat(store.ontologyReadingBudget(shared).path("observedStarts").asInt()).isEqualTo(1);
  }

  @Test void normalSpeedScopedReadRetainsActualIdentityAndRejectsMixedFlags() throws Exception {
    var calls=new AtomicInteger();
    var store=new PrivateModelJobResultStore(journal,new AnalysisRunId("analysis-run:"+"f".repeat(64)),"ontology-refinement");
    var shared=store.bindOntologyReadingBudget("b".repeat(64),List.of("c".repeat(64)),10,1);
    var before=prepared();var map=before.sourceMap();
    ((ObjectNode)map.at("/scopedReadingTask/modelConfiguration")).put("serviceTier","default").put("fastMode",false);
    var read=new OntologyRefinementInput.PreparedRead(before.request(),before.input(),before.schema(),map,before.presentedUtf8Bytes());
    var refiner=new OntologyBusinessRefiner(provider(calls,false),new BoundedModelJobExecutor(1,Map.of("ontology-refinement",1)),store);
    var result=invoke(refiner,read,shared).get(0).toJson();
    assertThat(calls).hasValue(1);
    assertThat(result.at("/metadata/modelConfiguration/serviceTier").asText()).isEqualTo("default");
    assertThat(result.at("/metadata/modelConfiguration/fastMode").asBoolean()).isFalse();
    var mixed=read.sourceMap();
    ((ObjectNode)mixed.at("/scopedReadingTask/modelConfiguration")).put("serviceTier","fast");
    var bad=new OntologyRefinementInput.PreparedRead(read.request(),read.input(),read.schema(),mixed,read.presentedUtf8Bytes());
    assertThatThrownBy(()->invoke(refiner,bad,shared)).isInstanceOf(Exception.class);
    assertThat(calls).hasValue(1);
  }

  private static StructuredModelProvider provider(AtomicInteger calls, boolean malformed) {
    return new StructuredModelProvider() {
      public StructuredModelResponse generate(StructuredModelRequest r) { throw new AssertionError("raw capture required"); }
      public StructuredModelResponse generate(StructuredModelRequest r, Consumer<StructuredModelRawCapture> observer) {
        calls.incrementAndGet();
        assertThat(r.taskKind()).isEqualTo("ONTOLOGY_SCOPED_READ");
        var raw = ImmutableBytes.copyOf((malformed ? "{bad" : "{\"ok\":true}").getBytes(java.nio.charset.StandardCharsets.UTF_8));
        observer.accept(StructuredModelRawCapture.fromActual(raw));
        return new StructuredModelResponse(raw, new ModelRuntimeIdentityV1("scripted", "luna", "low", "read-only"));
      }
    };
  }

  @Test void knownCapacityRejectionKeepsSpentSlotButReleasesConcurrency() throws Exception {
    var store = new PrivateModelJobResultStore(journal,
        new AnalysisRunId("analysis-run:" + "8".repeat(64)), "ontology-refinement");
    var shared = store.bindOntologyReadingBudget("b".repeat(64), List.of("c".repeat(64)), 10, 1);
    StructuredModelProvider provider = request -> {
      throw new StructuredModelProviderFailure("INPUT_CAPACITY_EXCEEDED", false, false);
    };
    var refiner = new OntologyBusinessRefiner(provider,
        new BoundedModelJobExecutor(1, Map.of("ontology-refinement", 1)), store);
    var result = invoke(refiner, prepared(), shared).get(0).toJson();
    assertThat(result.at("/metadata/requestStarted").asBoolean()).isFalse();
    assertThat(result.at("/metadata/requestEnded").asBoolean()).isFalse();
    assertThat(store.ontologyReadingBudget(shared).path("reservedStarts").asInt()).isEqualTo(1);
    assertThat(store.ontologyReadingBudget(shared).path("observedStarts").asInt()).isZero();
    assertThat(store.ontologyReadingBudget(shared).path("inFlight").asInt()).isZero();
    // Capacity is also checked by the real Store rather than inferred from the displayed count.
    store.reserveOntologyReadingStart(shared, "d".repeat(64), "e".repeat(64));
    assertThat(store.ontologyReadingBudget(shared).path("reservedStarts").asInt()).isEqualTo(2);
  }

  @Test void genericUnknownWithoutAStartObservationDoesNotReleaseConcurrency() throws Exception {
    var store = new PrivateModelJobResultStore(journal,
        new AnalysisRunId("analysis-run:" + "9".repeat(64)), "ontology-refinement");
    var shared = store.bindOntologyReadingBudget("b".repeat(64), List.of("c".repeat(64)), 10, 1);
    StructuredModelProvider provider = request -> { throw new StructuredModelProviderFailure("UNKNOWN", false, false); };
    var refiner = new OntologyBusinessRefiner(provider,
        new BoundedModelJobExecutor(1, Map.of("ontology-refinement", 1)), store);
    invoke(refiner, prepared(), shared);
    assertThat(store.ontologyReadingBudget(shared).path("inFlight").asInt()).isEqualTo(1);
    assertThatThrownBy(() -> store.reserveOntologyReadingStart(shared, "d".repeat(64), "e".repeat(64)))
        .hasMessageContaining("ONTOLOGY_READING_CONCURRENCY_EXHAUSTED");
  }

  private static OntologyRefinementInput.PreparedRead prepared() {
    ObjectNode input = N.objectNode().put("taskRef", "new-read").put("scopeRef", "bounded-scope");
    ObjectNode map = N.objectNode(), task = map.putObject("scopedReadingTask");
    task.put("taskKey", "new-read").put("stage", "READ").put("scopeRef", "bounded-scope").put("protocolVersion", "scoped-live-v1");
    task.putArray("scopeTaskRefs").add("selected-original-task");
    task.putObject("modelConfiguration").put("model", "luna").put("reasoningEffort", "low").put("serviceTier", "fast").put("fastMode", true);
    ObjectNode schema = N.objectNode().put("type", "object").put("additionalProperties", false);
    schema.putObject("properties").putObject("ok").put("type", "boolean"); schema.putArray("required").add("ok");
    var req = new StructuredModelRequest("new-read", "ONTOLOGY_SCOPED_READ", "finite read", JSON.encodeCanonical(input), JSON.encodeCanonical(schema), 2000);
    return new OntologyRefinementInput.PreparedRead(req, input, schema, map, req.presentedUtf8Bytes());
  }

  @SuppressWarnings("unchecked") private static List<OntologyRefinementInput.ReadingResult> invoke(OntologyBusinessRefiner refiner, OntologyRefinementInput.PreparedRead read, PrivateModelJobResultStore.ReadingBudgetBinding shared) throws Exception {
    try {
      return (List<OntologyRefinementInput.ReadingResult>) OntologyBusinessRefiner.class.getMethod("executeScopedLive", OntologyRefinementInput.Scope.class, OntologyRefinementInput.Budget.class, List.class, Map.class, PrivateModelJobResultStore.ReadingBudgetBinding.class)
          .invoke(refiner, new OntologyRefinementInput.Scope("scope", List.of("selected-original-task")), new OntologyRefinementInput.Budget("live-plan", 10, 1, 0), List.of(read), Map.of(), shared);
    } catch (InvocationTargetException e) { if (e.getCause() instanceof RuntimeException r) throw r; throw e; }
  }
}
