package org.sourceanalysis.app.analysis.knowledge;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.sourceanalysis.app.adapter.provider.StructuredModelProvider;
import org.sourceanalysis.app.adapter.provider.StructuredModelProviderFailure;
import org.sourceanalysis.app.adapter.provider.StructuredModelRawCapture;
import org.sourceanalysis.app.adapter.provider.StructuredModelRequest;
import org.sourceanalysis.app.adapter.provider.StructuredModelResponse;
import org.sourceanalysis.app.analysis.interpretation.ModelRuntimeIdentityV1;
import org.sourceanalysis.app.artifact.AnalysisRunId;
import org.sourceanalysis.app.artifact.CanonicalJsonCodec;
import org.sourceanalysis.app.artifact.ImmutableBytes;
import org.sourceanalysis.app.runtime.OntologyRefinementExecutionContext.ExactReuse;
import org.sourceanalysis.app.runtime.modeljob.BoundedModelJobExecutor;
import org.sourceanalysis.app.runtime.modeljob.PrivateModelJobResultStore;
import org.sourceanalysis.app.runtime.modeljob.PrivateModelJobResultStore.ReadingBudgetBinding;

/** T05 behavior contract for the narrow business-reading execution seam. */
class OntologyBusinessRefinerTest {
  private static final ObjectMapper JSON = new ObjectMapper();
  private static final String INPUT =
      "org.sourceanalysis.app.analysis.knowledge.OntologyRefinementInput";
  private static final String MATERIAL =
      "org.sourceanalysis.app.analysis.knowledge.OntologyRefinementMaterial";
  private static final String REFINER =
      "org.sourceanalysis.app.analysis.knowledge.OntologyBusinessRefiner";
  private static final String LOCAL_TASK = "ontology-use-local-canonical-l";
  private static final String JOINT_TASK = "ontology-use-reference-joint-multi-subject";
  private static final String RESOURCE_ROOT = "/refinement-v1/";
  private static final String V2_SOURCE_BASIS_SHA = "a".repeat(64);
  private static final List<String> V2_ENTRY_IDS = List.of("0".repeat(64), "1".repeat(64));
  private static final ModelRuntimeIdentityV1 IDENTITY =
      new ModelRuntimeIdentityV1("scripted", "fixture-model", "xhigh", "read-only");

  @TempDir Path temporaryDirectory;

  @Test
  void malformedAnswerIsCapturedBeforeParsingAndDoesNotImplicitlyRetry() throws Exception {
    Object input = input(List.of(LOCAL_TASK), 1, "business-refiner-raw");
    Object prepared = preparedRead(LOCAL_TASK);
    StructuredModelRequest request = requestOf(prepared);
    byte[] malformed = "{\n  \"objects\": }\n".getBytes(StandardCharsets.UTF_8);
    ScriptedProvider provider = new ScriptedProvider(Set.of(request.taskId()), malformed);
    PrivateModelJobResultStore store = store("raw");

    Object refiner = refiner(provider, store);
    try {
      execute(refiner, input, List.of(prepared));
    } catch (RuntimeException expectedLocalParseFailure) {
      // A terminal local parse issue is acceptable; the raw capture must still be durable.
    }

    assertThat(provider.calls()).isEqualTo(1);
    assertThat(provider.requests()).extracting(StructuredModelRequest::taskId)
        .containsExactly(request.taskId());
    StructuredModelRawCapture capture = store.readOntologyRaw(request.taskId()).orElseThrow();
    assertThat(capture.status()).isEqualTo(StructuredModelRawCapture.Status.COMPLETE);
    assertThat(capture.capturedUtf8().copyToByteArray()).containsExactly(malformed);
  }

  @Test
  void completedOutcomeIsReusedAcrossInvocationsWithoutProviderReviewOrRetry() throws Exception {
    Object input = input(List.of(LOCAL_TASK), 1, "business-refiner-reuse");
    Object prepared = preparedRead(LOCAL_TASK);
    StructuredModelRequest request = requestOf(prepared);
    ScriptedProvider provider = new ScriptedProvider(Set.of(), null);
    PrivateModelJobResultStore store = store("reuse");
    Object refiner = refiner(provider, store);

    List<ObjectNode> first = resultJson(execute(refiner, input, List.of(prepared)));
    List<ObjectNode> second = resultJson(execute(refiner, input, List.of(prepared)));

    assertThat(provider.calls()).isEqualTo(1);
    assertThat(first).isNotEmpty();
    assertThat(first.get(0).path("metadata").path("structureValid").asBoolean()).isTrue();
    assertThat(first.get(0).path("response").isObject()).isTrue();
    assertThat(second).containsExactlyElementsOf(first);
    assertThat(store.readOntologyOutcome(request.taskId())).isPresent();
  }

  @Test
  void changedPreparedFingerprintIsRejectedBeforeASecondProviderCall() throws Exception {
    Object input = input(List.of(LOCAL_TASK), 2, "business-refiner-input-drift");
    Object firstPrepared = preparedRead(LOCAL_TASK);
    Object changedPrepared = preparedRead(LOCAL_TASK, "同一任务但请求问题已改变");
    ScriptedProvider provider = new ScriptedProvider(Set.of(), null);
    PrivateModelJobResultStore store = store("input-drift");
    Object refiner = refiner(provider, store);

    execute(refiner, input, List.of(firstPrepared));
    try {
      execute(refiner, input, List.of(changedPrepared));
      throw new AssertionError("changed prepared input must not be reused");
    } catch (IllegalStateException expected) {
      assertThat(expected).hasMessage("ONTOLOGY_REFINEMENT_JOB_INPUT_DRIFT");
    }

    assertThat(provider.calls()).isEqualTo(1);
  }

  @Test
  void explicitReuseReopensPriorReverseSourceUseNavigationWithoutProviderOrBudgetStart()
      throws Exception {
    LegacyReuseFixture fixture = legacyReuseFixture("positive");
    PrivateModelJobResultStore currentStore =
        store(
            fixture.journal(),
            runId("source-use-order-current-positive"));
    int callsBeforeReuse = fixture.provider().calls();
    ObjectNode budgetBeforeReuse = currentStore.ontologyRefinementBudget(fixture.planId());

    List<ObjectNode> results =
        resultJson(
            execute(
                refiner(fixture.provider(), currentStore),
                fixture.input(),
                List.of(fixture.stablePrepared()),
                Map.of(LOCAL_TASK, fixture.receipt())));

    ObjectNode reused = resultFor(results, LOCAL_TASK);
    assertThat(fixture.provider().calls()).isEqualTo(callsBeforeReuse);
    ObjectNode budgetAfterReuse = currentStore.ontologyRefinementBudget(fixture.planId());
    assertThat(budgetAfterReuse.path("maxStarts").asInt())
        .isEqualTo(budgetBeforeReuse.path("maxStarts").asInt());
    assertThat(budgetAfterReuse.path("usedStarts").asInt())
        .isEqualTo(budgetBeforeReuse.path("usedStarts").asInt());
    assertThat(reused.path("request")).isEqualTo(fixture.priorOutcome().path("request"));
    assertThat(reused.path("metadata").path("exactReuse")).isEqualTo(fixture.receipt().toJson());
    assertThat(
            currentStore
                .readOntologyRaw(LOCAL_TASK)
                .orElseThrow()
                .capturedUtf8()
                .copyToByteArray())
        .containsExactly(fixture.rawBytes());
  }

  @Test
  void explicitReuseRejectsNonSourceUseDriftBeforeProvider() throws Exception {
    LegacyReuseFixture fixture = legacyReuseFixture("negative");
    List<InputMutation> mutations =
        List.of(
            new InputMutation(
                "source body",
                value -> arrayRows(value, "sourceBodies").get(0).put("text", "changed source body")),
            new InputMutation(
                "missing sourceRef",
                value -> value.withArray("sourceUses").remove(1)),
            new InputMutation(
                "extra sourceRef",
                value -> {
                  ObjectNode extra = arrayRows(value, "sourceUses").get(0).deepCopy();
                  extra.put("sourceRef", "S-extra");
                  value.withArray("sourceUses").add(extra);
                }),
            new InputMutation(
                "duplicate sourceRef",
                value ->
                    value.withArray("sourceUses").add(arrayRows(value, "sourceUses").get(0).deepCopy())),
            new InputMutation(
                "changed block",
                value ->
                    arrayRows(arrayRows(value, "sourceUses").get(0), "blocks")
                        .get(0)
                        .put("bodyRef", "B-changed")),
            new InputMutation(
                "changed role",
                value -> arrayRows(value, "sourceUses").get(0).put("role", "CHANGED_ROLE")),
            new InputMutation(
                "another array order",
                value -> {
                  ArrayNode bodies = value.withArray("sourceBodies");
                  JsonNode first = bodies.get(0).deepCopy();
                  bodies.set(0, bodies.get(1).deepCopy());
                  bodies.set(1, first);
                }));

    for (int index = 0; index < mutations.size(); index++) {
      InputMutation mutation = mutations.get(index);
      ObjectNode changedInput = fixture.stablePrepared().input();
      mutation.change().accept(changedInput);
      Object currentInput =
          input(
              List.of(LOCAL_TASK),
              1,
              "business-refiner-source-order-negative-" + index);
      PrivateModelJobResultStore currentStore =
          store(fixture.journal(), runId("source-use-order-negative-" + index));
      int callsBefore = fixture.provider().calls();
      RuntimeException rejection = null;
      try {
        execute(
            refiner(fixture.provider(), currentStore),
            currentInput,
            List.of(preparedWithInput(fixture.stablePrepared(), changedInput)),
            Map.of(LOCAL_TASK, fixture.receipt()));
      } catch (RuntimeException expected) {
        rejection = expected;
      }
      assertThat(rejection).as("reuse drift must reject: " + mutation.name()).isNotNull();
      assertThat(fixture.provider().calls())
          .as("reuse drift must not call Provider: " + mutation.name())
          .isEqualTo(callsBefore);
    }
  }

  @Test
  void unknownStartedReadingIsReturnedAsUncertainWithoutAProviderCall() throws Exception {
    Object input = input(List.of(LOCAL_TASK), 1, "business-refiner-unknown-started");
    Object prepared = preparedRead(LOCAL_TASK);
    StructuredModelRequest request = requestOf(prepared);
    ScriptedProvider provider = new ScriptedProvider(Set.of(), null);
    PrivateModelJobResultStore store = store("unknown-started");
    store.writeOntologyStarted(
        request.taskId(),
        JSON.createObjectNode()
            .put("schemaVersion", "ontology-refinement-started-v1")
            .put("taskKey", request.taskId())
            .put("kind", request.taskKind())
            .put("inputFingerprint", "a".repeat(64))
            .put("providerBindingKey", "ontology-refinement")
            .put("quotaScope", "ontology-refinement")
            .putObject("modelConfiguration")
            .put("model", "fixture-model")
            .put("reasoningEffort", "xhigh")
            .put("serviceTier", "default")
            .put("fastMode", false)
            .put("maxAttempts", 1));
    Object refiner = refiner(provider, store);

    ObjectNode result = resultFor(resultJson(execute(refiner, input, List.of(prepared))), request.taskId());

    assertThat(provider.calls()).isZero();
    assertThat(result.path("diagnostics").findValuesAsText("code"))
        .containsExactly("ONTOLOGY_REFINEMENT_JOB_UNCERTAIN_STARTED");
    assertThat(result.path("metadata").path("requestEnded").asBoolean()).isFalse();
  }

  @Test
  void budgetIsSharedAcrossSeparateExecutionsAndExecutorNeverExceedsSix() throws Exception {
    Object input = input(List.of(LOCAL_TASK, JOINT_TASK), 2, "business-refiner-shared-budget");
    Object firstRead = preparedRead(LOCAL_TASK);
    Object secondRead = preparedRead(JOINT_TASK);
    ScriptedProvider provider = new ScriptedProvider(Set.of(), null);
    PrivateModelJobResultStore store = store("shared-budget");
    Object refiner = refiner(provider, store);

    execute(refiner, input, List.of(firstRead));
    execute(refiner, input, List.of(secondRead));

    assertThat(provider.calls()).isEqualTo(2);
    assertThat(provider.maxActive()).isLessThanOrEqualTo(6);
    ObjectNode budget = store.ontologyRefinementBudget("business-refiner-shared-budget");
    assertThat(budget.path("usedStarts").asInt()).isEqualTo(2);
    assertThat(budget.path("inFlight").asInt()).isZero();
    assertThat(requestOf(firstRead).presentedPrompt()).doesNotContain("\"fastMode\":true");
    assertThat(requestOf(secondRead).presentedPrompt()).doesNotContain("\"fastMode\":true");
  }

  @Test
  void malformedSiblingDoesNotEraseIndependentAnswerOrTriggerImplicitRepair() throws Exception {
    Object input = input(List.of(LOCAL_TASK, JOINT_TASK), 2, "business-refiner-isolation");
    Object validRead = preparedRead(LOCAL_TASK);
    Object malformedRead = preparedRead(JOINT_TASK);
    StructuredModelRequest validRequest = requestOf(validRead);
    StructuredModelRequest malformedRequest = requestOf(malformedRead);
    byte[] malformed = "{\"links\": }".getBytes(StandardCharsets.UTF_8);
    ScriptedProvider provider = new ScriptedProvider(Set.of(malformedRequest.taskId()), malformed);
    PrivateModelJobResultStore store = store("isolation");
    Object refiner = refiner(provider, store);

    List<ObjectNode> results = resultJson(execute(refiner, input, List.of(validRead, malformedRead)));

    assertThat(provider.calls()).isEqualTo(2);
    assertThat(results).anySatisfy(result -> assertThat(result.toString()).contains(validRequest.taskId()));
    assertThat(store.readOntologyRaw(malformedRequest.taskId())).isPresent();
    assertThat(store.readOntologyOutcome(validRequest.taskId())).isPresent();
  }

  @Test
  void invalidRecordShapeRetainsParsedSiblingAndDoesNotRewriteTheBadRecord() throws Exception {
    Object input = input(List.of(LOCAL_TASK, JOINT_TASK), 2, "business-refiner-record-isolation");
    Object validRead = preparedRead(LOCAL_TASK);
    Object invalidRead = preparedRead(JOINT_TASK);
    StructuredModelRequest validRequest = requestOf(validRead);
    StructuredModelRequest invalidRequest = requestOf(invalidRead);
    byte[] invalidResponse = responseWithOneBadObject(invalidRequest);
    ScriptedProvider provider =
        new ScriptedProvider(
            Set.of(), null, Map.of(invalidRequest.taskId(), invalidResponse));
    PrivateModelJobResultStore store = store("record-isolation");
    Object refiner = refiner(provider, store);

    List<ObjectNode> results = resultJson(execute(refiner, input, List.of(validRead, invalidRead)));

    assertThat(provider.calls()).isEqualTo(2);
    ObjectNode valid = resultFor(results, validRequest.taskId());
    ObjectNode invalid = resultFor(results, invalidRequest.taskId());
    assertThat(valid.path("metadata").path("structureValid").asBoolean()).isTrue();
    assertThat(valid.path("response").isObject()).isTrue();
    assertThat(invalid.path("metadata").path("structureValid").asBoolean()).isFalse();
    assertThat(invalid.path("response").isObject()).isTrue();
    assertThat(invalid.path("response").path("objects").size()).isEqualTo(2);
    assertThat(invalid.path("response").path("objects").get(1).path("fixtureBadShape").asBoolean())
        .isTrue();
    assertThat(invalid.path("diagnostics").toString()).contains("ONTOLOGY_REFINEMENT_RESPONSE_SCHEMA_INVALID");
    assertThat(store.readOntologyOutcome(validRequest.taskId())).isPresent();
    assertThat(store.readOntologyOutcome(invalidRequest.taskId())).isPresent();
  }

  @Test
  void sharedV2ReadingBudgetCountsSeedAndRefinementAcrossRunsWithoutUsingV1Ledger()
      throws Exception {
    Path journal = Files.createDirectories(temporaryDirectory.resolve("v2-shared-budget"));
    PrivateModelJobResultStore seedStore = store(journal, runId("v2-seed"));
    ReadingBudgetBinding seedBinding = readingBinding(seedStore, 2, 2);
    String seedRequest = readingRequestKey("ordinary-reading-seed");
    seedStore.reserveOntologyReadingStart(seedBinding, seedRequest);
    seedStore.observeOntologyReadingStart(seedBinding, seedRequest);
    seedStore.finishOntologyReadingStart(seedBinding, seedRequest, true);
    assertReadingBudget(seedStore.ontologyReadingBudget(seedBinding), 1, 1, 0);

    String firstPlan = "business-refiner-v2-first";
    Object firstInput = input(List.of(LOCAL_TASK), 2, firstPlan);
    Object firstPrepared = preparedRead(LOCAL_TASK);
    ScriptedProvider firstProvider = new ScriptedProvider(Set.of(), null);
    PrivateModelJobResultStore firstStore = store(journal, runId("v2-first"));
    ReadingBudgetBinding firstBinding = readingBinding(firstStore, 2, 2);
    assertThat(firstBinding.cohortId()).isEqualTo(seedBinding.cohortId());

    ObjectNode firstResult =
        resultFor(
            resultJson(
                executeV2(
                    refiner(firstProvider, firstStore),
                    firstInput,
                    List.of(firstPrepared),
                    Map.of(),
                    Map.of(),
                    firstBinding)),
            LOCAL_TASK);

    assertThat(firstProvider.calls()).isEqualTo(1);
    assertThat(firstResult.path("metadata").path("requestStarted").asBoolean()).isTrue();
    assertThat(firstResult.path("metadata").path("requestEnded").asBoolean()).isTrue();
    assertThat(firstResult.path("metadata").path("structureValid").asBoolean()).isTrue();
    assertThat(firstStore.readOntologyRaw(LOCAL_TASK))
        .hasValueSatisfying(
            raw -> assertThat(raw.status()).isEqualTo(StructuredModelRawCapture.Status.COMPLETE));
    assertThat(firstStore.readOntologyOutcome(LOCAL_TASK)).isPresent();
    assertReadingBudget(firstStore.ontologyReadingBudget(firstBinding), 2, 2, 0);

    String secondPlan = "business-refiner-v2-second";
    Object secondInput = input(List.of(LOCAL_TASK, JOINT_TASK), 2, secondPlan);
    Object secondPrepared = preparedRead(JOINT_TASK);
    ScriptedProvider exhaustedProvider = new ScriptedProvider(Set.of(), null);
    PrivateModelJobResultStore secondStore = store(journal, runId("v2-second"));
    ReadingBudgetBinding secondBinding = readingBinding(secondStore, 2, 2);
    try {
      executeV2(
          refiner(exhaustedProvider, secondStore),
          secondInput,
          List.of(secondPrepared),
          Map.of(),
          Map.of(),
          secondBinding);
    } catch (RuntimeException expectedSharedBudgetRejection) {
      // Exhaustion may be returned as a terminal local result or raised by the executor.
    }
    assertThat(exhaustedProvider.calls()).isZero();
    assertReadingBudget(secondStore.ontologyReadingBudget(secondBinding), 2, 2, 0);
    assertThat(firstStore.ontologyRefinementBudget(firstPlan).path("usedStarts").asInt()).isZero();
    assertThat(secondStore.ontologyRefinementBudget(secondPlan).path("usedStarts").asInt()).isZero();
  }

  @Test
  void scopedFastCorrectionCarriesAttemptsAndSharedBudgetWithoutWideningNormalEntry()
      throws Exception {
    Path journal = Files.createDirectories(temporaryDirectory.resolve("scoped-fast-correction"));
    String stableIdentity = "a".repeat(64);
    Object scopedInput = inputV2(List.of(LOCAL_TASK), 1, "scoped-fast-correction-plan");
    Object prepared = preparedScopedFastRead(LOCAL_TASK, stableIdentity, 1);
    PrivateModelJobResultStore fastStore = store(journal, runId("scoped-fast-correction-fast"));
    ReadingBudgetBinding fastBudget = readingBinding(fastStore, 1, 1);
    ScriptedProvider fastProvider = new ScriptedProvider(Set.of(), null);
    ObjectNode result =
        resultFor(
            resultJson(
                executeScopedFastWithCorrection(
                    refiner(fastProvider, fastStore),
                    scopedInput,
                    List.of(prepared),
                    Map.of(),
                    Map.of(
                        LOCAL_TASK,
                        new OntologyBusinessRefiner.RecordCorrectionAttempt(stableIdentity, 1)),
                    fastBudget)),
            LOCAL_TASK);

    assertThat(fastProvider.calls()).isEqualTo(1);
    assertThat(result.path("metadata").path("requestStarted").asBoolean()).isTrue();
    assertThat(result.path("metadata").path("requestEnded").asBoolean()).isTrue();
    assertThat(result.path("metadata").path("structureValid").asBoolean()).isTrue();
    assertThat(
            ((OntologyRefinementInput.PreparedRead) prepared)
                .sourceMap()
                .path("refinementTask")
                .path("modelConfiguration")
                .path("fastMode")
                .asBoolean())
        .isTrue();
    assertThat(fastStore.readOntologyRaw(LOCAL_TASK))
        .hasValueSatisfying(
            raw -> assertThat(raw.status()).isEqualTo(StructuredModelRawCapture.Status.COMPLETE));
    assertReadingBudget(fastStore.ontologyReadingBudget(fastBudget), 1, 1, 0);
    ObjectNode attemptSnapshot = fastStore.ontologyRefinementRecordAttemptSnapshot(stableIdentity, 3);
    assertThat(attemptSnapshot.path("usedAttempts").asInt()).isEqualTo(1);
    assertThat(attemptSnapshot.path("occupiedRounds")).isEqualTo(JSON.createArrayNode().add(1));

    PrivateModelJobResultStore normalStore = store(journal, runId("scoped-fast-correction-normal"));
    ReadingBudgetBinding normalBudget = readingBinding(normalStore, 1, 1);
    ScriptedProvider normalProvider = new ScriptedProvider(Set.of(), null);
    assertThatThrownBy(
            () ->
                executeV2(
                    refiner(normalProvider, normalStore),
                    inputV2(List.of(LOCAL_TASK), 1, "scoped-fast-correction-normal-plan"),
                    List.of(prepared),
                    Map.of(),
                    Map.of(
                        LOCAL_TASK,
                        new OntologyBusinessRefiner.RecordCorrectionAttempt(stableIdentity, 1)),
                    normalBudget))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("normal");
    assertThat(normalProvider.calls()).isZero();
    assertReadingBudget(normalStore.ontologyReadingBudget(normalBudget), 1, 1, 0);
    assertThat(normalStore.ontologyRefinementRecordAttemptSnapshot(stableIdentity, 3))
        .isEqualTo(attemptSnapshot);
  }

  @Test
  void completedV2ReadingRepeatAndExplicitExactReuseDoNotReserveAnotherStart() throws Exception {
    Path journal = Files.createDirectories(temporaryDirectory.resolve("v2-reuse-budget"));
    AnalysisRunId sourceRun = runId("v2-reuse-source");
    String sourcePlan = "business-refiner-v2-reuse-source";
    Object sourceInput = input(List.of(LOCAL_TASK), 2, sourcePlan);
    Object prepared = preparedRead(LOCAL_TASK);
    PrivateModelJobResultStore sourceStore = store(journal, sourceRun);
    ReadingBudgetBinding sourceBinding = readingBinding(sourceStore, 2, 2);
    ScriptedProvider sourceProvider = new ScriptedProvider(Set.of(), null);
    Object sourceRefiner = refiner(sourceProvider, sourceStore);

    resultJson(
        executeV2(
            sourceRefiner,
            sourceInput,
            List.of(prepared),
            Map.of(),
            Map.of(),
            sourceBinding));
    resultJson(
        executeV2(
            sourceRefiner,
            sourceInput,
            List.of(prepared),
            Map.of(),
            Map.of(),
            sourceBinding));

    assertThat(sourceProvider.calls()).isEqualTo(1);
    assertReadingBudget(sourceStore.ontologyReadingBudget(sourceBinding), 1, 1, 0);

    ObjectNode priorOutcome = sourceStore.readOntologyOutcome(LOCAL_TASK).orElseThrow();
    byte[] rawBytes =
        sourceStore.readOntologyRaw(LOCAL_TASK).orElseThrow().capturedUtf8().copyToByteArray();
    ExactReuse receipt =
        new ExactReuse(
            sourceRun.value(),
            LOCAL_TASK,
            priorOutcome.path("metadata").path("inputFingerprint").asText(),
            sha256(rawBytes));
    AnalysisRunId targetRun = runId("v2-reuse-target");
    PrivateModelJobResultStore targetStore = store(journal, targetRun);
    ReadingBudgetBinding targetBinding = readingBinding(targetStore, 2, 2);
    ScriptedProvider targetProvider = new ScriptedProvider(Set.of(), null);
    ObjectNode reused =
        resultFor(
            resultJson(
                executeV2(
                    refiner(targetProvider, targetStore),
                    input(List.of(LOCAL_TASK), 2, "business-refiner-v2-reuse-target"),
                    List.of(preparedRead(LOCAL_TASK)),
                    Map.of(LOCAL_TASK, receipt),
                    Map.of(),
                    targetBinding)),
            LOCAL_TASK);

    assertThat(targetProvider.calls()).isZero();
    assertThat(reused.path("metadata").path("requestStarted").asBoolean()).isFalse();
    assertThat(reused.path("metadata").path("exactReuse")).isEqualTo(receipt.toJson());
    assertThat(
            targetStore.readOntologyRaw(LOCAL_TASK).orElseThrow().capturedUtf8().copyToByteArray())
        .containsExactly(rawBytes);
    assertReadingBudget(targetStore.ontologyReadingBudget(targetBinding), 1, 1, 0);
    assertThat(sourceStore.ontologyRefinementBudget(sourcePlan).path("usedStarts").asInt())
        .isZero();
    assertThat(
            targetStore
                .ontologyRefinementBudget("business-refiner-v2-reuse-target")
                .path("usedStarts")
                .asInt())
        .isZero();
  }

  @Test
  void unknownStartedV2FailureCannotRestartSameLogicalTaskButIndependentTaskCanRun()
      throws Exception {
    Path journal = Files.createDirectories(temporaryDirectory.resolve("v2-unknown-start"));
    Object firstInput = input(List.of(LOCAL_TASK), 4, "business-refiner-v2-unknown-first");
    Object firstPrepared = preparedRead(LOCAL_TASK);
    StructuredModelRequest firstRequest = requestOf(firstPrepared);
    StructuredFailureProvider provider =
        new StructuredFailureProvider(
            firstRequest.taskId(), new StructuredModelProviderFailure("OUTCOME_UNKNOWN", true, false));
    PrivateModelJobResultStore firstStore = store(journal, runId("v2-unknown-first"));
    ReadingBudgetBinding firstBinding = readingBinding(firstStore, 4, 4);

    ObjectNode uncertain =
        resultFor(
            resultJson(
                executeV2(
                    refiner(provider, firstStore),
                    firstInput,
                    List.of(firstPrepared),
                    Map.of(),
                    Map.of(),
                    firstBinding)),
            LOCAL_TASK);

    assertThat(provider.calls()).isEqualTo(1);
    assertThat(uncertain.path("diagnostics").findValuesAsText("code"))
        .contains("OUTCOME_UNKNOWN");
    assertThat(uncertain.path("metadata").path("requestStarted").asBoolean()).isTrue();
    assertThat(uncertain.path("metadata").path("requestEnded").asBoolean()).isFalse();
    assertThat(firstStore.readOntologyStarted(LOCAL_TASK)).isPresent();
    assertThat(firstStore.readOntologyOutcome(LOCAL_TASK)).isPresent();
    assertReadingBudget(firstStore.ontologyReadingBudget(firstBinding), 1, 1, 1);

    PrivateModelJobResultStore duplicateStore = store(journal, runId("v2-unknown-duplicate"));
    ReadingBudgetBinding duplicateBinding = readingBinding(duplicateStore, 4, 4);
    try {
      executeV2(
          refiner(provider, duplicateStore),
          input(List.of(LOCAL_TASK), 4, "business-refiner-v2-unknown-duplicate"),
          List.of(preparedRead(LOCAL_TASK)),
          Map.of(),
          Map.of(),
          duplicateBinding);
    } catch (RuntimeException expectedLogicalTaskRejection) {
      // An in-flight logical task may be surfaced as an admission failure.
    }
    assertThat(provider.calls()).isEqualTo(1);

    PrivateModelJobResultStore independentStore = store(journal, runId("v2-unknown-independent"));
    ReadingBudgetBinding independentBinding = readingBinding(independentStore, 4, 4);
    ObjectNode independent =
        resultFor(
            resultJson(
                executeV2(
                    refiner(provider, independentStore),
                    input(List.of(LOCAL_TASK, JOINT_TASK), 4, "business-refiner-v2-unknown-independent"),
                    List.of(preparedRead(JOINT_TASK)),
                    Map.of(),
                    Map.of(),
                    independentBinding)),
            JOINT_TASK);

    assertThat(provider.calls()).isEqualTo(2);
    assertThat(independent.path("metadata").path("requestStarted").asBoolean()).isTrue();
    assertThat(independent.path("metadata").path("requestEnded").asBoolean()).isTrue();
    assertThat(independentStore.readOntologyRaw(JOINT_TASK)).isPresent();
    assertThat(independentStore.readOntologyOutcome(JOINT_TASK)).isPresent();
    assertReadingBudget(independentStore.ontologyReadingBudget(independentBinding), 2, 2, 1);
  }

  @Test
  void v2ReadingBudgetRejectsWrongJournalAndExcessEffectiveConcurrencyBeforeProvider()
      throws Exception {
    Path targetJournal = Files.createDirectories(temporaryDirectory.resolve("v2-wrong-journal"));
    PrivateModelJobResultStore targetStore = store(targetJournal, runId("v2-wrong-target"));
    ReadingBudgetBinding targetBinding = readingBinding(targetStore, 2, 2);
    PrivateModelJobResultStore wrongStore =
        store(
            Files.createDirectories(temporaryDirectory.resolve("v2-wrong-binding")),
            runId("v2-wrong-binding"));
    ReadingBudgetBinding wrongBinding = readingBinding(wrongStore, 2, 2);
    ScriptedProvider wrongJournalProvider = new ScriptedProvider(Set.of(), null);
    RuntimeException wrongJournalRejection = null;
    try {
      executeV2(
          refiner(wrongJournalProvider, targetStore),
          input(List.of(LOCAL_TASK), 2, "business-refiner-v2-wrong-journal"),
          List.of(preparedRead(LOCAL_TASK)),
          Map.of(),
          Map.of(),
          wrongBinding);
    } catch (RuntimeException expectedWrongJournalRejection) {
      wrongJournalRejection = expectedWrongJournalRejection;
    }
    assertThat(wrongJournalRejection).isNotNull();
    assertThat(wrongJournalProvider.calls()).isZero();
    assertReadingBudget(targetStore.ontologyReadingBudget(targetBinding), 0, 0, 0);

    Path concurrencyJournal =
        Files.createDirectories(temporaryDirectory.resolve("v2-concurrency-ceiling"));
    PrivateModelJobResultStore concurrencyStore =
        store(concurrencyJournal, runId("v2-concurrency-target"));
    ReadingBudgetBinding concurrencyBinding = readingBinding(concurrencyStore, 2, 1);
    ScriptedProvider concurrencyProvider = new ScriptedProvider(Set.of(), null);
    RuntimeException concurrencyRejection = null;
    try {
      executeV2(
          refiner(concurrencyProvider, concurrencyStore),
          input(List.of(LOCAL_TASK), 2, "business-refiner-v2-concurrency"),
          List.of(preparedRead(LOCAL_TASK)),
          Map.of(),
          Map.of(),
          concurrencyBinding);
    } catch (RuntimeException expectedConcurrencyRejection) {
      concurrencyRejection = expectedConcurrencyRejection;
    }
    assertThat(concurrencyRejection).isNotNull();
    assertThat(concurrencyProvider.calls()).isZero();
    assertReadingBudget(concurrencyStore.ontologyReadingBudget(concurrencyBinding), 0, 0, 0);
  }

  private PrivateModelJobResultStore store(String suffix) throws IOException {
    Path journal = Files.createDirectories(temporaryDirectory.resolve("journal-" + suffix));
    return new PrivateModelJobResultStore(
        journal,
        new AnalysisRunId("analysis-run:" + suffixDigest(suffix)),
        "ontology-refinement");
  }

  private static String suffixDigest(String suffix) {
    StringBuilder value = new StringBuilder();
    for (int index = 0; index < 64; index++) {
      value.append(Integer.toHexString((suffix.hashCode() + index) & 0xf));
    }
    return value.toString();
  }

  private static Object refiner(
      StructuredModelProvider provider, PrivateModelJobResultStore store) throws Exception {
    Class<?> type = loadType(REFINER);
    Constructor<?> constructor;
    try {
      constructor =
          type.getConstructor(
              StructuredModelProvider.class,
              BoundedModelJobExecutor.class,
              PrivateModelJobResultStore.class);
    } catch (NoSuchMethodException missing) {
      throw new AssertionError(
          "missing refinement API: OntologyBusinessRefiner(provider, executor, store)", missing);
    }
    BoundedModelJobExecutor executor =
        new BoundedModelJobExecutor(6, Map.of("ontology-refinement", 6, "fixture", 6));
    try {
      return constructor.newInstance(provider, executor, store);
    } catch (InvocationTargetException failure) {
      throw new AssertionError("OntologyBusinessRefiner constructor failed", failure.getCause());
    }
  }

  private static Object execute(Object refiner, Object input, List<?> reads) throws Exception {
    Class<?> inputType = loadType(INPUT);
    Method method;
    try {
      method = refiner.getClass().getMethod("execute", inputType, List.class);
    } catch (NoSuchMethodException missing) {
      throw new AssertionError(
          "missing refinement API: OntologyBusinessRefiner.execute(OntologyRefinementInput,List)",
          missing);
    }
    try {
      return method.invoke(refiner, input, reads);
    } catch (InvocationTargetException failure) {
      Throwable cause = failure.getCause();
      if (cause instanceof RuntimeException runtime) throw runtime;
      if (cause instanceof Error error) throw error;
      throw new AssertionError("OntologyBusinessRefiner.execute failed", cause);
    }
  }

  private static Object execute(
      Object refiner, Object input, List<?> reads, Map<String, ExactReuse> exactReuses)
      throws Exception {
    Class<?> inputType = loadType(INPUT);
    Method method;
    try {
      method = refiner.getClass().getMethod("execute", inputType, List.class, Map.class);
    } catch (NoSuchMethodException missing) {
      throw new AssertionError(
          "missing refinement API: OntologyBusinessRefiner.execute(OntologyRefinementInput,List,Map)",
          missing);
    }
    try {
      return method.invoke(refiner, input, reads, exactReuses);
    } catch (InvocationTargetException failure) {
      Throwable cause = failure.getCause();
      if (cause instanceof RuntimeException runtime) throw runtime;
      if (cause instanceof Error error) throw error;
      throw new AssertionError("OntologyBusinessRefiner.execute failed", cause);
    }
  }

  private static Object executeV2(
      Object refiner,
      Object input,
      List<?> reads,
      Map<String, ExactReuse> exactReuses,
      Map<String, ?> recordCorrectionAttempts,
      ReadingBudgetBinding readingBudget)
      throws Exception {
    Class<?> inputType = loadType(INPUT);
    Method method;
    try {
      method =
          refiner
              .getClass()
              .getMethod(
                  "execute",
                  inputType,
                  List.class,
                  Map.class,
                  Map.class,
                  ReadingBudgetBinding.class);
    } catch (NoSuchMethodException missing) {
      throw new AssertionError(
          "missing refinement API: OntologyBusinessRefiner.execute(OntologyRefinementInput,List,Map,Map,ReadingBudgetBinding)",
          missing);
    }
    try {
      return method.invoke(refiner, input, reads, exactReuses, recordCorrectionAttempts, readingBudget);
    } catch (InvocationTargetException failure) {
      Throwable cause = failure.getCause();
      if (cause instanceof RuntimeException runtime) throw runtime;
      if (cause instanceof Error error) throw error;
      throw new AssertionError("OntologyBusinessRefiner.execute failed", cause);
    }
  }

  private static Object executeScopedFastWithCorrection(
      Object refiner,
      Object input,
      List<?> reads,
      Map<String, ExactReuse> exactReuses,
      Map<String, OntologyBusinessRefiner.RecordCorrectionAttempt> recordCorrectionAttempts,
      ReadingBudgetBinding readingBudget)
      throws Exception {
    Method method;
    try {
      method =
          refiner
              .getClass()
              .getMethod(
                  "executeScopedFast",
                  loadType(INPUT),
                  List.class,
                  Map.class,
                  Map.class,
                  ReadingBudgetBinding.class);
    } catch (NoSuchMethodException missing) {
      throw new AssertionError(
          "missing scoped-fast correction/budget entrance: "
              + "OntologyBusinessRefiner.executeScopedFast(input, reads, exactReuses, "
              + "recordCorrectionAttempts, readingBudget)",
          missing);
    }
    try {
      return method.invoke(refiner, input, reads, exactReuses, recordCorrectionAttempts, readingBudget);
    } catch (InvocationTargetException failure) {
      Throwable cause = failure.getCause();
      if (cause instanceof RuntimeException runtime) throw runtime;
      if (cause instanceof Error error) throw error;
      throw new AssertionError("OntologyBusinessRefiner.executeScopedFast failed", cause);
    }
  }

  private static Object inputV2(List<String> taskRefs, int maxStarts, String planId)
      throws Exception {
    OntologyRefinementInput base = (OntologyRefinementInput) input(taskRefs, maxStarts, planId);
    Method factory =
        OntologyRefinementInput.class.getMethod(
            "withPublishedStageV2", OntologyRefinementInput.class, List.class, List.class, List.class);
    return invoke(factory, null, base, taskRefs, List.of(), List.of());
  }

  private static OntologyRefinementInput.PreparedRead preparedScopedFastRead(
      String taskId, String stableIdentity, int round) throws Exception {
    ObjectNode material = fixture("material-local.json");
    ObjectNode actualInput = material.path("input").deepCopy();
    ObjectNode sourceMap = material.path("sourceMap").deepCopy();
    ObjectNode task = fixture("material-wire.json").path("buildTask").deepCopy();
    replaceText(task, "task-local-shared", taskId);
    task.put("taskKey", taskId);
    task.with("modelConfiguration").put("serviceTier", "fast").put("fastMode", true);
    OntologyRefinementInput.PreparedRead prepared =
        (OntologyRefinementInput.PreparedRead)
            OntologyRefinementMaterial.prepareScopedFastV2(
                actualInput, sourceMap, new OntologyRefinementInput.Task(task));
    ObjectNode privateSourceMap = prepared.sourceMap();
    privateSourceMap.putObject("recordCorrection").put("stableIdentity", stableIdentity).put("round", round);
    return new OntologyRefinementInput.PreparedRead(
        prepared.request(),
        prepared.input(),
        prepared.schema(),
        privateSourceMap,
        prepared.presentedUtf8Bytes());
  }

  private static Object input(List<String> taskRefs, int maxStarts, String planId) throws Exception {
    Class<?> inputType = loadType(INPUT);
    Class<?> scopeType = loadType(INPUT + "$Scope");
    Class<?> budgetType = loadType(INPUT + "$Budget");
    Object scope = construct(scopeType, "business-refiner-scope", taskRefs);
    Object budget = construct(budgetType, planId, maxStarts, Math.min(6, maxStarts), 0);
    Method method =
        declaredMethod(
            inputType,
            "readCanonicalWire",
            ObjectNode.class,
            List.class,
            ObjectNode.class,
            scopeType,
            budgetType);
    List<ObjectNode> joint =
        taskRefs.contains(JOINT_TASK) ? List.of(fixture("joint-multi-subject.json")) : List.of();
    return invoke(method, null, canonicalBase(), joint, sourceMap(), scope, budget);
  }

  private static Object preparedRead(String taskId) throws Exception {
    return preparedRead(taskId, null);
  }

  private static Object preparedRead(String taskId, String question) throws Exception {
    ObjectNode material = fixture("material-local.json");
    ObjectNode actualInput = material.path("input").deepCopy();
    ObjectNode sourceMap = material.path("sourceMap").deepCopy();
    ObjectNode task = fixture("material-wire.json").path("buildTask").deepCopy();
    replaceText(task, "task-local-shared", taskId);
    task.put("taskKey", taskId);
    if (question != null) task.put("question", question);
    Method method =
        Arrays.stream(loadType(MATERIAL).getDeclaredMethods())
            .filter(candidate -> candidate.getName().equals("prepareWire"))
            .filter(candidate -> candidate.getParameterCount() == 3)
            .findFirst()
            .orElseThrow(
                () ->
                    new AssertionError(
                        "missing refinement API: OntologyRefinementMaterial.prepareWire"));
    Object prepared = invoke(method, null, actualInput, sourceMap, task);
    Class<?> preparedType = loadType(INPUT + "$PreparedRead");
    if (!preparedType.isInstance(prepared)) {
      throw new AssertionError(
          "prepareWire must return OntologyRefinementInput.PreparedRead, got "
              + prepared.getClass().getName());
    }
    return prepared;
  }

  private LegacyReuseFixture legacyReuseFixture(String suffix) throws Exception {
    String planId = "business-refiner-source-order-" + suffix;
    Object refinementInput = input(List.of(LOCAL_TASK), 1, planId);
    Object stablePrepared = preparedRead(LOCAL_TASK);
    assertThat(sourceUseRefs(((OntologyRefinementInput.PreparedRead) stablePrepared).input()))
        .containsExactly("S5027", "S5028");
    OntologyRefinementInput.PreparedRead legacyPrepared =
        preparedWithReversedSourceUses(stablePrepared);
    ScriptedProvider provider = new ScriptedProvider(Set.of(), null);
    Path journal = Files.createDirectories(temporaryDirectory.resolve("journal-" + suffix));
    AnalysisRunId priorRun = runId("source-use-order-prior-" + suffix);
    PrivateModelJobResultStore priorStore = store(journal, priorRun);

    resultJson(execute(refiner(provider, priorStore), refinementInput, List.of(legacyPrepared)));
    ObjectNode priorOutcome = priorStore.readOntologyOutcome(LOCAL_TASK).orElseThrow();
    byte[] rawBytes =
        priorStore
            .readOntologyRaw(LOCAL_TASK)
            .orElseThrow()
            .capturedUtf8()
            .copyToByteArray();
    ExactReuse receipt =
        new ExactReuse(
            priorRun.value(),
            LOCAL_TASK,
            priorOutcome.path("metadata").path("inputFingerprint").asText(),
            sha256(rawBytes));
    return new LegacyReuseFixture(
        refinementInput,
        (OntologyRefinementInput.PreparedRead) stablePrepared,
        priorOutcome,
        rawBytes,
        receipt,
        planId,
        journal,
        provider);
  }

  private static OntologyRefinementInput.PreparedRead preparedWithReversedSourceUses(
      Object prepared) {
    ObjectNode value = ((OntologyRefinementInput.PreparedRead) prepared).input();
    ArrayNode sourceUses = value.withArray("sourceUses");
    List<JsonNode> rows = new ArrayList<>();
    sourceUses.forEach(row -> rows.add(row.deepCopy()));
    assertThat(rows).hasSize(2);
    sourceUses.removeAll();
    for (int index = rows.size() - 1; index >= 0; index--) {
      sourceUses.add(rows.get(index));
    }
    return preparedWithInput(prepared, value);
  }

  private static OntologyRefinementInput.PreparedRead preparedWithInput(
      Object prepared, ObjectNode input) {
    OntologyRefinementInput.PreparedRead original =
        (OntologyRefinementInput.PreparedRead) prepared;
    StructuredModelRequest originalRequest = original.request();
    StructuredModelRequest request =
        new StructuredModelRequest(
            originalRequest.taskId(),
            originalRequest.taskKind(),
            originalRequest.systemInstructions(),
            new CanonicalJsonCodec().encodeCanonical(input),
            originalRequest.outputJsonSchema(),
            originalRequest.maxOutputBytes());
    return new OntologyRefinementInput.PreparedRead(
        request, input, original.schema(), original.sourceMap(), request.presentedUtf8Bytes());
  }

  private static List<String> sourceUseRefs(ObjectNode input) {
    return arrayRows(input, "sourceUses").stream()
        .map(row -> row.path("sourceRef").asText())
        .toList();
  }

  private static List<ObjectNode> arrayRows(ObjectNode parent, String field) {
    return arrayRows(parent.get(field), field);
  }

  private static List<ObjectNode> arrayRows(JsonNode value, String field) {
    if (!(value instanceof ArrayNode array)) {
      throw new AssertionError(field + " must be an array");
    }
    List<ObjectNode> rows = new ArrayList<>();
    for (JsonNode row : array) {
      if (!(row instanceof ObjectNode object)) {
        throw new AssertionError(field + " must contain object rows");
      }
      rows.add(object);
    }
    return rows;
  }

  private static PrivateModelJobResultStore store(Path journal, AnalysisRunId runId) {
    return new PrivateModelJobResultStore(journal, runId, "ontology-refinement");
  }

  private static ReadingBudgetBinding readingBinding(
      PrivateModelJobResultStore store, int maxStarts, int maxConcurrency) {
    return store.bindOntologyReadingBudget(
        V2_SOURCE_BASIS_SHA, V2_ENTRY_IDS, maxStarts, maxConcurrency);
  }

  private static String readingRequestKey(String value) {
    return sha256(value.getBytes(StandardCharsets.UTF_8));
  }

  private static void assertReadingBudget(
      ObjectNode snapshot, int reservedStarts, int observedStarts, int inFlight) {
    assertThat(snapshot.path("schemaVersion").asText())
        .isEqualTo("ontology-reading-budget-snapshot-v2");
    assertThat(snapshot.path("reservedStarts").asInt()).isEqualTo(reservedStarts);
    assertThat(snapshot.path("observedStarts").asInt()).isEqualTo(observedStarts);
    assertThat(snapshot.path("inFlight").asInt()).isEqualTo(inFlight);
  }

  private static AnalysisRunId runId(String suffix) {
    return new AnalysisRunId("analysis-run:" + suffixDigest(suffix));
  }

  private static String sha256(byte[] value) {
    try {
      byte[] digest = MessageDigest.getInstance("SHA-256").digest(value);
      StringBuilder result = new StringBuilder(64);
      for (byte item : digest) result.append(String.format("%02x", item));
      return result.toString();
    } catch (NoSuchAlgorithmException unavailable) {
      throw new AssertionError(unavailable);
    }
  }

  private static StructuredModelRequest requestOf(Object prepared) {
    Object value = accessor(prepared, "request");
    if (!(value instanceof StructuredModelRequest request)) {
      throw new AssertionError("PreparedRead.request() must return StructuredModelRequest");
    }
    return request;
  }

  private static List<ObjectNode> resultJson(Object result) {
    if (!(result instanceof List<?> values)) {
      throw new AssertionError("OntologyBusinessRefiner.execute must return a List");
    }
    List<ObjectNode> json = new ArrayList<>();
    for (Object value : values) {
      ObjectNode row = (ObjectNode) accessor(value, "toJson");
      json.add(row);
    }
    return json;
  }

  private static ObjectNode resultFor(List<ObjectNode> results, String taskId) {
    return results.stream()
        .filter(result -> taskId.equals(result.path("taskKey").asText()))
        .findFirst()
        .orElseThrow(() -> new AssertionError("missing refinement result: " + taskId));
  }

  private static ObjectNode canonicalBase() throws IOException {
    return fixture("canonical-base.json");
  }

  private static ObjectNode sourceMap() throws IOException {
    ObjectNode value = JsonNodeFactory.instance.objectNode();
    value.set("sourceBasis", canonicalBase().path("sourceBasis").deepCopy());
    value.put("inputOrigin", "CANONICAL_PUBLICATION");
    value.put("checkpointRef", "ontology-checkpoint/formal-20261020");
    value.putArray("recordKeys").add(LOCAL_TASK).add(JOINT_TASK);
    return value;
  }

  private static ObjectNode fixture(String name) throws IOException {
    try (InputStream input = OntologyBusinessRefinerTest.class.getResourceAsStream(RESOURCE_ROOT + name)) {
      if (input == null) throw new IOException("missing fixture: " + name);
      return (ObjectNode) JSON.readTree(input);
    }
  }

  private static void replaceText(JsonNode node, String from, String to) {
    if (node.isTextual()) return;
    if (node.isObject()) {
      node.fields().forEachRemaining(entry -> replaceTextValue((ObjectNode) node, entry.getKey(), from, to));
    } else if (node.isArray()) {
      ArrayNode array = (ArrayNode) node;
      for (int index = 0; index < array.size(); index++) {
        JsonNode child = array.get(index);
        if (child.isTextual() && from.equals(child.textValue())) {
          array.set(index, JsonNodeFactory.instance.textNode(to));
        } else {
          replaceText(child, from, to);
        }
      }
    }
  }

  private static void replaceTextValue(ObjectNode parent, String field, String from, String to) {
    JsonNode value = parent.get(field);
    if (value.isTextual() && from.equals(value.textValue())) parent.put(field, to);
    else replaceText(value, from, to);
  }

  private static byte[] responseWithOneBadObject(StructuredModelRequest request) throws IOException {
    ObjectNode response =
        (ObjectNode) JSON.readTree(ScriptedProvider.validResponse(request));
    response.put("taskKey", request.taskId());
    ArrayNode objects = response.withArray("objects");
    JsonNode itemSchema =
        JSON.readTree(request.outputJsonSchema().copyToByteArray())
            .path("properties")
            .path("objects")
            .path("items");
    if (!itemSchema.isObject()) {
      throw new AssertionError("fixture response schema has no objects item schema");
    }
    ObjectNode valid = JSON.createObjectNode();
    ScriptedProvider.populate((ObjectNode) itemSchema, valid, "");
    objects.add(valid);
    ObjectNode bad = valid.deepCopy();
    bad.put("fixtureBadShape", true);
    objects.add(bad);
    return JSON.writeValueAsBytes(response);
  }

  private static Object construct(Class<?> type, Object... values) throws Exception {
    for (Constructor<?> constructor : type.getDeclaredConstructors()) {
      if (constructor.getParameterCount() != values.length) continue;
      try {
        constructor.setAccessible(true);
        return constructor.newInstance(values);
      } catch (IllegalArgumentException ignored) {
        // Try another constructor shape; the final assertion names the missing seam.
      }
    }
    throw new AssertionError("missing expected constructor for " + type.getName());
  }

  private static Method declaredMethod(Class<?> type, String name, Class<?>... parameterTypes) {
    try {
      return type.getDeclaredMethod(name, parameterTypes);
    } catch (NoSuchMethodException missing) {
      throw new AssertionError("missing refinement handoff API: " + type.getName() + "." + name, missing);
    }
  }

  private static Object invoke(Method method, Object target, Object... args) throws Exception {
    try {
      method.setAccessible(true);
      return method.invoke(target, args);
    } catch (InvocationTargetException failure) {
      Throwable cause = failure.getCause();
      if (cause instanceof Exception exception) throw exception;
      if (cause instanceof Error error) throw error;
      throw failure;
    }
  }

  private static Object accessor(Object target, String name) {
    if (target == null) throw new AssertionError("cannot access " + name + " on null");
    Method method =
        Arrays.stream(target.getClass().getDeclaredMethods())
            .filter(candidate -> candidate.getName().equals(name))
            .filter(candidate -> candidate.getParameterCount() == 0)
            .findFirst()
            .orElseThrow(() -> new AssertionError("missing accessor " + name));
    try {
      method.setAccessible(true);
      return method.invoke(target);
    } catch (IllegalAccessException | InvocationTargetException failure) {
      throw new AssertionError("cannot invoke " + name, failure);
    }
  }

  private record InputMutation(String name, Consumer<ObjectNode> change) {}

  private record LegacyReuseFixture(
      Object input,
      OntologyRefinementInput.PreparedRead stablePrepared,
      ObjectNode priorOutcome,
      byte[] rawBytes,
      ExactReuse receipt,
      String planId,
      Path journal,
      ScriptedProvider provider) {}

  private static Class<?> loadType(String name) {
    try {
      return Class.forName(name);
    } catch (ClassNotFoundException missing) {
      throw new AssertionError("missing refinement handoff seam: " + name, missing);
    }
  }

  private static final class StructuredFailureProvider implements StructuredModelProvider {
    private final String failingTaskId;
    private final StructuredModelProviderFailure failure;
    private final AtomicInteger calls = new AtomicInteger();

    private StructuredFailureProvider(
        String failingTaskId, StructuredModelProviderFailure failure) {
      this.failingTaskId = failingTaskId;
      this.failure = failure;
    }

    @Override
    public StructuredModelResponse generate(StructuredModelRequest request) {
      throw new AssertionError(
          "OntologyBusinessRefiner must call StructuredModelProvider.generate(request, rawObserver)");
    }

    @Override
    public StructuredModelResponse generate(
        StructuredModelRequest request,
        java.util.function.Consumer<StructuredModelRawCapture> rawObserver) {
      calls.incrementAndGet();
      if (failingTaskId.equals(request.taskId())) throw failure;
      byte[] response = ScriptedProvider.validResponse(request);
      rawObserver.accept(
          StructuredModelRawCapture.fromActual(ImmutableBytes.copyOf(response)));
      return new StructuredModelResponse(ImmutableBytes.copyOf(response), IDENTITY);
    }

    private int calls() {
      return calls.get();
    }
  }

  private static final class ScriptedProvider implements StructuredModelProvider {
    private final Set<String> malformedTaskIds;
    private final byte[] malformed;
    private final Map<String, byte[]> responseOverrides;
    private final AtomicInteger calls = new AtomicInteger();
    private final AtomicInteger active = new AtomicInteger();
    private final AtomicInteger maxActive = new AtomicInteger();
    private final List<StructuredModelRequest> requests = new ArrayList<>();

    private ScriptedProvider(Set<String> malformedTaskIds, byte[] malformed) {
      this(malformedTaskIds, malformed, Map.of());
    }

    private ScriptedProvider(
        Set<String> malformedTaskIds, byte[] malformed, Map<String, byte[]> responseOverrides) {
      this.malformedTaskIds = Set.copyOf(malformedTaskIds);
      this.malformed = malformed == null ? null : malformed.clone();
      this.responseOverrides = Map.copyOf(responseOverrides);
    }

    @Override
    public StructuredModelResponse generate(StructuredModelRequest request) {
      throw new AssertionError(
          "OntologyBusinessRefiner must call StructuredModelProvider.generate(request, rawObserver)");
    }

    @Override
    public StructuredModelResponse generate(
        StructuredModelRequest request,
        java.util.function.Consumer<StructuredModelRawCapture> rawObserver) {
      int current = active.incrementAndGet();
      maxActive.accumulateAndGet(current, Math::max);
      try {
        calls.incrementAndGet();
        synchronized (requests) {
          requests.add(request);
        }
        byte[] override = responseOverrides.get(request.taskId());
        byte[] response =
            override != null
                ? override.clone()
                : malformedTaskIds.contains(request.taskId())
                    ? malformed.clone()
                    : validResponse(request);
        rawObserver.accept(
            StructuredModelRawCapture.fromActual(ImmutableBytes.copyOf(response)));
        return new StructuredModelResponse(ImmutableBytes.copyOf(response), IDENTITY);
      } finally {
        active.decrementAndGet();
      }
    }

    private int calls() {
      return calls.get();
    }

    private int maxActive() {
      return maxActive.get();
    }

    private List<StructuredModelRequest> requests() {
      synchronized (requests) {
        return List.copyOf(requests);
      }
    }

    private static byte[] validResponse(StructuredModelRequest request) {
      try {
        ObjectNode schema = (ObjectNode) JSON.readTree(request.outputJsonSchema().copyToByteArray());
        ObjectNode response = JSON.createObjectNode();
        populate(schema, response, "");
        if (response.has("taskKey")) response.put("taskKey", request.taskId());
        return JSON.writeValueAsBytes(response);
      } catch (IOException failure) {
        throw new AssertionError("fixture response schema is not JSON", failure);
      }
    }

    private static void populate(ObjectNode schema, ObjectNode target, String property) {
      JsonNode selected = schema;
      if (selected.has("oneOf")) selected = selected.path("oneOf").get(0);
      if (selected.has("anyOf")) selected = selected.path("anyOf").get(0);
      if (selected.has("const")) {
        target.set(property, selected.path("const").deepCopy());
        return;
      }
      if (selected.has("enum")) {
        target.set(property, selected.path("enum").get(0).deepCopy());
        return;
      }
      String type = selected.path("type").asText("object");
      if ("object".equals(type)) {
        ObjectNode object = property.isEmpty() ? target : target.putObject(property);
        JsonNode properties = selected.path("properties");
        for (JsonNode required : selected.path("required")) {
          JsonNode child = properties.path(required.asText());
          if (!child.isObject()) {
            throw new AssertionError("fixture schema property is not an object: " + required.asText());
          }
          populate((ObjectNode) child, object, required.asText());
        }
      } else if ("array".equals(type)) {
        ArrayNode array = property.isEmpty() ? target.putArray("items") : target.putArray(property);
        int minimum = selected.path("minItems").asInt(0);
        for (int index = 0; index < minimum; index++) {
          JsonNode item = selected.path("items");
          if (item.path("type").asText("object").equals("object")) array.addObject();
          else if (item.path("type").asText().equals("string")) array.add("");
          else array.add(0);
        }
      } else if ("string".equals(type)) {
        target.put(property, "fixture");
      } else if ("boolean".equals(type)) {
        target.put(property, true);
      } else {
        target.put(property, 0);
      }
    }
  }
}
