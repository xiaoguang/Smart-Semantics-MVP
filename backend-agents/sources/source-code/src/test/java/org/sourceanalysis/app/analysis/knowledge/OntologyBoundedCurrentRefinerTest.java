package org.sourceanalysis.app.analysis.knowledge;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.node.ObjectNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.Base64;
import java.util.HexFormat;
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
import org.sourceanalysis.app.analysis.inventory.VerifiedSourceTextSet;
import org.sourceanalysis.app.analysis.knowledge.OntologyBusinessRefiner.RecordCorrectionAttempt;
import org.sourceanalysis.app.analysis.knowledge.OntologyRecordCorrectionPolicy.CurrentPolicy;
import org.sourceanalysis.app.analysis.knowledge.OntologyRefinementInput.Budget;
import org.sourceanalysis.app.analysis.knowledge.OntologyRefinementInput.PreparedRead;
import org.sourceanalysis.app.analysis.knowledge.OntologyRefinementInput.ReadingResult;
import org.sourceanalysis.app.analysis.knowledge.OntologyRefinementInput.Scope;
import org.sourceanalysis.app.artifact.AnalysisRunId;
import org.sourceanalysis.app.artifact.CanonicalJsonCodec;
import org.sourceanalysis.app.artifact.ImmutableBytes;
import org.sourceanalysis.app.runtime.modeljob.BoundedModelJobExecutor;
import org.sourceanalysis.app.runtime.modeljob.PrivateModelJobResultStore;
import org.sourceanalysis.app.runtime.modeljob.PrivateModelJobResultStore.ReadingBudgetBinding;

/** Exercises the real executor/Provider/raw-store path without constructing a full refinement input. */
class OntologyBoundedCurrentRefinerTest {
  private static final CanonicalJsonCodec CANONICAL = new CanonicalJsonCodec();
  @TempDir Path temporaryDirectory;

  @Test
  void capturesOneActualCurrentRequestAndPersistsRawBeforeReturningTheCompleteResult() throws Exception {
    Fixture fixture = fixture("capture", 2);
    ObjectNode result = execute(fixture, fixture.read()).get(0).toJson();
    StructuredModelRequest actual = fixture.provider().request;

    assertThat(fixture.provider().calls.get()).isEqualTo(1);
    assertThat(fixture.provider().rawWasSavedBeforeReturn).isTrue();
    assertThat(actual).isEqualTo(fixture.read().request());
    assertThat(actual.systemInstructions()).contains("currentEditBefore", "originAnchor", "readRequests");
    assertThat(result.path("metadata").path("structureValid").asBoolean()).isTrue();
    assertThat(result.path("metadata").path("requestStarted").asBoolean()).isTrue();
    assertThat(result.path("metadata").path("requestEnded").asBoolean()).isTrue();
    assertThat(result.path("response")).isEqualTo(fixture.response());
    assertThat(Base64.getDecoder().decode(result.path("request").path("inputBase64").asText()))
        .containsExactly(actual.untrustedInputJson().copyToByteArray());
    assertThat(Base64.getDecoder().decode(result.path("request").path("schemaBase64").asText()))
        .containsExactly(actual.outputJsonSchema().copyToByteArray());
    assertThat(fixture.store().readOntologyRaw(actual.taskId()).orElseThrow().capturedUtf8().copyToByteArray())
        .containsExactly(CANONICAL.encodeCanonical(fixture.response()).copyToByteArray());
    assertThat(fixture.store().readOntologyOutcome(actual.taskId())).hasValue(result);
    assertThat(fixture.store().ontologyReadingBudget(fixture.readingBudget()).path("observedStarts").asInt()).isEqualTo(3);
    assertThat(fixture.store().ontologyRefinementRecordAttemptSnapshot(fixture.attempt().stableIdentity(), 3)
        .path("usedAttempts").asInt()).isEqualTo(3);
  }

  @Test
  void sameCompletedJobIsReusedWithoutAnotherProviderCallOrBudgetReservation() throws Exception {
    Fixture fixture = fixture("reuse", 2);
    ObjectNode first = execute(fixture, fixture.read()).get(0).toJson();
    ObjectNode budget = fixture.store().ontologyReadingBudget(fixture.readingBudget());

    ObjectNode second = execute(fixture, fixture.read()).get(0).toJson();

    assertThat(second).isEqualTo(first);
    assertThat(fixture.provider().calls.get()).isEqualTo(1);
    assertThat(fixture.store().ontologyReadingBudget(fixture.readingBudget())).isEqualTo(budget);
  }

  @Test
  void fullThreeRoundHistoryAndUnknownStartedBothPreventAnotherPhysicalCall() throws Exception {
    Fixture full = fixture("full", 3);
    ObjectNode exhausted = execute(full, full.read()).get(0).toJson();
    assertThat(exhausted.path("diagnostics").findValuesAsText("code"))
        .containsExactly("ONTOLOGY_REFINEMENT_RECORD_ATTEMPTS_EXHAUSTED");
    assertThat(full.provider().calls.get()).isZero();
    assertThat(full.store().ontologyReadingBudget(full.readingBudget()).path("reservedStarts").asInt()).isEqualTo(3);
    assertThat(full.store().ontologyRefinementRecordAttemptSnapshot(full.attempt().stableIdentity(), 3)
        .path("usedAttempts").asInt()).isEqualTo(3);

    Fixture unknown = fixture("unknown", 2);
    unknown.store().writeOntologyStarted(unknown.read().request().taskId(), JsonNodeFactory.instance.objectNode()
        .put("schemaVersion", "ontology-refinement-started-v1").put("taskKey", unknown.read().request().taskId())
        .put("kind", "PATCH").put("inputFingerprint", "a".repeat(64)));
    ObjectNode uncertain = execute(unknown, unknown.read()).get(0).toJson();
    assertThat(uncertain.path("diagnostics").findValuesAsText("code"))
        .containsExactly("ONTOLOGY_REFINEMENT_JOB_UNCERTAIN_STARTED");
    assertThat(uncertain.path("metadata").path("requestEnded").asBoolean()).isFalse();
    assertThat(unknown.provider().calls.get()).isZero();
    assertThat(unknown.store().ontologyReadingBudget(unknown.readingBudget()).path("reservedStarts").asInt()).isEqualTo(2);
  }

  @Test
  void wrongPrivateStableIdentityOrRoundIsRejectedBeforeAnyReservationOrProviderCall() throws Exception {
    Fixture fixture = fixture("wrong-marker", 2);
    for (Consumer<ObjectNode> mutation : List.<Consumer<ObjectNode>>of(
        marker -> marker.put("stableIdentity", "f".repeat(64)), marker -> marker.put("round", 2))) {
      ObjectNode map = fixture.read().sourceMap();
      mutation.accept((ObjectNode) map.path("recordCorrection"));
      PreparedRead drift = new PreparedRead(fixture.read().request(), fixture.read().input(),
          fixture.read().schema(), map, fixture.read().presentedUtf8Bytes());
      assertThatThrownBy(() -> execute(fixture, drift)).isInstanceOf(IllegalArgumentException.class);
    }
    assertThat(fixture.provider().calls.get()).isZero();
    assertThat(fixture.store().ontologyReadingBudget(fixture.readingBudget()).path("reservedStarts").asInt()).isEqualTo(2);
  }

  @Test
  void boundedReportCountsOnlyThisInvocationsPhysicalCallAndNotCompletedReuse() throws Exception {
    Fixture fixture = fixture("report-reuse", 2);
    Object first = report(fixture, fixture.refiner());
    Object second = report(fixture, fixture.refiner());

    assertThat(member(first, "modelStarts")).isEqualTo(1);
    assertThat(member(second, "modelStarts")).isEqualTo(0);
    assertThat(fixture.providerCalls()).isEqualTo(1);
    ReadingResult reused = (ReadingResult) ((List<?>) member(second, "readings")).get(0);
    assertThat(reused.toJson().at("/metadata/requestStarted").asBoolean()).isTrue();
    assertThatThrownBy(((List<?>) member(first, "readings"))::clear).isInstanceOf(UnsupportedOperationException.class);
  }

  @Test
  void boundedReportCountsMalformedPhysicalCaptureButNotUnknownStartOrReservationRejection() throws Exception {
    Fixture unknown = fixture("report-unknown", 2);
    unknown.store().writeOntologyStarted(unknown.read().request().taskId(), JsonNodeFactory.instance.objectNode()
        .put("schemaVersion", "ontology-refinement-started-v1").put("taskKey", unknown.read().request().taskId()));
    assertThat(member(report(unknown, unknown.refiner()), "modelStarts")).isEqualTo(0);
    assertThat(unknown.providerCalls()).isZero();

    Fixture full = fixture("report-full", 3);
    assertThat(member(report(full, full.refiner()), "modelStarts")).isEqualTo(0);
    assertThat(full.providerCalls()).isZero();

    Fixture malformed = fixture("report-malformed", 2);
    AtomicInteger actualCalls = new AtomicInteger();
    ImmutableBytes raw = ImmutableBytes.copyOf("{not-json".getBytes(StandardCharsets.UTF_8));
    StructuredModelProvider provider = new StructuredModelProvider() {
      @Override public StructuredModelResponse generate(StructuredModelRequest request) {
        throw new AssertionError("raw observer required");
      }
      @Override public StructuredModelResponse generate(StructuredModelRequest request,
          Consumer<StructuredModelRawCapture> observer) {
        actualCalls.incrementAndGet();
        observer.accept(StructuredModelRawCapture.fromActual(raw));
        return new StructuredModelResponse(raw,
            new ModelRuntimeIdentityV1("scripted", "scripted-fixture", "minimal", "read-only"));
      }
    };
    OntologyBusinessRefiner actual = new OntologyBusinessRefiner(provider,
        new BoundedModelJobExecutor(1, Map.of("ontology-refinement", 1)), malformed.store());
    Object result = report(malformed, actual);
    assertThat(member(result, "modelStarts")).isEqualTo(1);
    assertThat(actualCalls.get()).isEqualTo(1);
    ReadingResult reading = (ReadingResult) ((List<?>) member(result, "readings")).get(0);
    assertThat(reading.toJson().at("/metadata/structureValid").asBoolean()).isFalse();
    assertThat(malformed.store().readOntologyRaw(malformed.read().request().taskId()).orElseThrow().capturedUtf8()).isEqualTo(raw);
  }

  @Test
  void currentExecutionRequiresTheExactJournalInstanceAndRunBeforeCallingAProvider() throws Exception {
    Fixture fixture = fixture("journal-binding", 2);
    requireJournal(fixture.refiner(), fixture.runId(), fixture.store());
    AnalysisRunId wrongRun = AnalysisRunId.parse("analysis-run:" + "f".repeat(64));
    assertThatThrownBy(() -> requireJournal(fixture.refiner(), wrongRun, fixture.store()))
        .isInstanceOf(IllegalArgumentException.class);
    PrivateModelJobResultStore anotherInstance = new PrivateModelJobResultStore(
        temporaryDirectory.resolve("journal-binding"), fixture.runId(), "ontology-refinement");
    assertThatThrownBy(() -> requireJournal(fixture.refiner(), fixture.runId(), anotherInstance))
        .isInstanceOf(IllegalArgumentException.class);
    assertThat(fixture.providerCalls()).isZero();
    assertThat(fixture.store().ontologyReadingBudget(fixture.readingBudget()).path("reservedStarts").asInt()).isEqualTo(2);
  }

  private static Object report(Fixture fixture, OntologyBusinessRefiner refiner) {
    return invokeNew(refiner, "executeBoundedCurrentWithReport",
        new Class<?>[] {Scope.class, Budget.class, List.class, Map.class, ReadingBudgetBinding.class, boolean.class},
        fixture.scope(), fixture.budget(), List.of(fixture.read()),
        Map.of(fixture.read().request().taskId(), fixture.attempt()), fixture.readingBudget(), false);
  }

  private static void requireJournal(OntologyBusinessRefiner refiner, AnalysisRunId run,
      PrivateModelJobResultStore journal) {
    invokeNew(refiner, "requireJournal", new Class<?>[] {AnalysisRunId.class, PrivateModelJobResultStore.class}, run, journal);
  }

  private static Object member(Object value, String name) throws Exception {
    Method method = value.getClass().getDeclaredMethod(name);
    method.setAccessible(true);
    return method.invoke(value);
  }

  private static Object invokeNew(Object receiver, String name, Class<?>[] types, Object... args) {
    try {
      Method method = receiver.getClass().getDeclaredMethod(name, types);
      method.setAccessible(true);
      return method.invoke(receiver, args);
    } catch (NoSuchMethodException missing) {
      throw new AssertionError("current refiner journal/report seam is missing: " + name, missing);
    } catch (InvocationTargetException failure) {
      if (failure.getCause() instanceof RuntimeException runtime) throw runtime;
      throw new AssertionError(failure.getCause());
    } catch (ReflectiveOperationException failure) { throw new AssertionError(failure); }
  }

  private Fixture fixture(String suffix, int priorRounds) throws Exception {
    return fixture(temporaryDirectory, suffix, priorRounds);
  }

  static Fixture fixture(Path directory, String suffix, int priorRounds) throws Exception {
    var material = OntologyCurrentPatchMaterialTest.fixture();
    var policy = material.policy();
    PreparedRead prepared = OntologyRefinementMaterial.prepareCurrentPatchV4(policy, material.sources());
    RecordCorrectionAttempt attempt = new RecordCorrectionAttempt(policy.originAnchor().stableIdentity(), 3);
    ObjectNode sourceMap = prepared.sourceMap();
    sourceMap.putObject("recordCorrection").put("stableIdentity", attempt.stableIdentity()).put("round", attempt.round());
    PreparedRead read = new PreparedRead(prepared.request(), prepared.input(), prepared.schema(), sourceMap,
        prepared.presentedUtf8Bytes());
    List<String> taskRefs = new java.util.ArrayList<>();
    sourceMap.path("refinementTask").path("scopeTaskRefs").forEach(ref -> taskRefs.add(ref.asText()));
    Scope scope = new Scope("bounded-current-test-scope", taskRefs);
    Budget budget = new Budget("bounded-current-plan", 6, 1, priorRounds);
    AnalysisRunId runId = new AnalysisRunId("analysis-run:" + digest(suffix));
    PrivateModelJobResultStore store = new PrivateModelJobResultStore(
        Files.createDirectories(directory.resolve(suffix)), runId,
        "ontology-refinement");
    ReadingBudgetBinding readingBudget = store.bindOntologyReadingBudget("a".repeat(64), List.of("0".repeat(64)), 6, 1);
    for (int round = 1; round <= priorRounds; round++) {
      String request = digest("historical-request-" + round);
      store.reserveOntologyReadingRecordStart(readingBudget, attempt.stableIdentity(), round, request,
          "historical-patch-" + round, digest("historical-input-" + round));
      store.observeOntologyReadingStart(readingBudget, request);
      store.finishOntologyReadingStart(readingBudget, request, true);
    }
    ObjectNode response = OntologyCurrentRecordPatchTest.response(policy);
    CapturingProvider provider = new CapturingProvider(store, CANONICAL.encodeCanonical(response));
    OntologyBusinessRefiner refiner = new OntologyBusinessRefiner(provider,
        new BoundedModelJobExecutor(1, Map.of("ontology-refinement", 1)), store);
    return new Fixture(scope, budget, read, attempt, readingBudget, store, provider, refiner, response,
        policy, material.sources(), runId);
  }

  @SuppressWarnings("unchecked")
  static List<ReadingResult> execute(Fixture fixture, PreparedRead read) {
    try {
      Method method = OntologyBusinessRefiner.class.getDeclaredMethod("executeBoundedCurrent", Scope.class,
          Budget.class, List.class, Map.class, ReadingBudgetBinding.class, boolean.class);
      method.setAccessible(true);
      return (List<ReadingResult>) method.invoke(fixture.refiner(), fixture.scope(), fixture.budget(), List.of(read),
          Map.of(read.request().taskId(), fixture.attempt()), fixture.readingBudget(), false);
    } catch (NoSuchMethodException missing) {
      throw new AssertionError("bounded scope/budget current execution seam is missing", missing);
    } catch (InvocationTargetException failure) {
      if (failure.getCause() instanceof RuntimeException runtime) throw runtime;
      throw new AssertionError(failure.getCause());
    } catch (ReflectiveOperationException failure) {
      throw new AssertionError(failure);
    }
  }

  private static String digest(String value) throws Exception {
    return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8)));
  }

  private static final class CapturingProvider implements StructuredModelProvider {
    private final PrivateModelJobResultStore store;
    private final ImmutableBytes response;
    private final AtomicInteger calls = new AtomicInteger();
    private StructuredModelRequest request;
    private boolean rawWasSavedBeforeReturn;

    private CapturingProvider(PrivateModelJobResultStore store, ImmutableBytes response) {
      this.store = store;
      this.response = response;
    }

    @Override public StructuredModelResponse generate(StructuredModelRequest request) {
      throw new AssertionError("raw-observer Provider method is required");
    }

    @Override public StructuredModelResponse generate(StructuredModelRequest request,
        Consumer<StructuredModelRawCapture> observer) {
      calls.incrementAndGet();
      this.request = request;
      observer.accept(StructuredModelRawCapture.fromActual(response));
      rawWasSavedBeforeReturn = store.readOntologyRaw(request.taskId()).orElseThrow().capturedUtf8().equals(response);
      return new StructuredModelResponse(response,
          new ModelRuntimeIdentityV1("scripted", "scripted-fixture", "minimal", "read-only"));
    }
  }

  record Fixture(Scope scope, Budget budget, PreparedRead read, RecordCorrectionAttempt attempt,
      ReadingBudgetBinding readingBudget, PrivateModelJobResultStore store, CapturingProvider provider,
      OntologyBusinessRefiner refiner, ObjectNode response, CurrentPolicy policy, VerifiedSourceTextSet sources,
      AnalysisRunId runId) {
    int providerCalls() { return provider.calls.get(); }
    StructuredModelRequest capturedRequest() { return provider.request; }
    boolean rawWasSavedBeforeReturn() { return provider.rawWasSavedBeforeReturn; }
  }
}
