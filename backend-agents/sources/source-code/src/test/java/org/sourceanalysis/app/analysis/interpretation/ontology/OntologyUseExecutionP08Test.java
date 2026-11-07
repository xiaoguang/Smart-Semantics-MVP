package org.sourceanalysis.app.analysis.interpretation.ontology;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Consumer;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.sourceanalysis.app.adapter.provider.StructuredModelProvider;
import org.sourceanalysis.app.adapter.provider.StructuredModelProviderFailure;
import org.sourceanalysis.app.adapter.provider.StructuredModelRawCapture;
import org.sourceanalysis.app.adapter.provider.StructuredModelRequest;
import org.sourceanalysis.app.adapter.provider.StructuredModelResponse;
import org.sourceanalysis.app.analysis.interpretation.ModelRuntimeIdentityV1;
import org.sourceanalysis.app.analysis.knowledge.OntologyDiscoveryCoordinator;
import org.sourceanalysis.app.artifact.AnalysisRunId;
import org.sourceanalysis.app.artifact.CanonicalJsonCodec;
import org.sourceanalysis.app.artifact.ImmutableBytes;
import org.sourceanalysis.app.runtime.modeljob.ModelJobExecutionConfiguration;
import org.sourceanalysis.app.runtime.modeljob.ModelJobProviderBinding;
import org.sourceanalysis.app.runtime.modeljob.PrivateModelJobResultStore;
import org.sourceanalysis.app.runtime.modeljob.PrivateModelJobResultStore.ReadingBudgetBinding;

/** P08 RED tests for the private typed use execution boundary. */
class OntologyUseExecutionP08Test {
  private static final JsonNodeFactory JSON = JsonNodeFactory.instance;
  private static final CanonicalJsonCodec CODEC = new CanonicalJsonCodec();
  private static final String BINDING_KEY = "fixture-codex";
  private static final String QUOTA_SCOPE = "fixture-quota";
  private static final ModelRuntimeIdentityV1 RUNTIME = OntologyT08T09Fixture.IDENTITY;

  @TempDir Path journal;

  @Test
  void strictResultSetCountsRejectFractionalNumericValues() {
    OntologyUseTaskPlannerTest.Fixture fixture = OntologyUseTestFixture.p03();
    UseTaskManifest manifest = OntologyUseTaskPlannerTest.planForTests(fixture);
    UseTaskManifest.Task task = firstTask(manifest, OntologyUseKind.LOCAL);
    PreparedOntologyUseRequest prepared =
        prepared(fixture, manifest, task, OntologyUsePrerequisites.none());
    OntologyUseRoundResultSet result =
        new OntologyTaskExecutor(
                config(
                    journal.resolve("fractional-counts"),
                    ScriptedProvider.responses(Map.of(task.taskRef(), prepared)),
                    run("fractional-counts"),
                    null,
                    actualIdentity(),
                    OntologyUseTaskPlannerTest.profile()))
            .executeUses(List.of(prepared), "ontologySingleEntry");

    for (String field : List.of("planned", "started", "completed", "reused", "blocked", "failed")) {
      ObjectNode tampered = result.toJson();
      tampered.with("counts").put(field, 1.5d);
      assertThatThrownBy(() -> OntologyUseRoundResultSet.fromJson(tampered))
          .as("fractional count %s must not truncate", field)
          .isInstanceOf(IllegalArgumentException.class);
    }
  }

  @Test
  void identityAndPhasePreflightHappenBeforeStartedOrProvider() {
    OntologyUseTaskPlannerTest.Fixture fixture = OntologyUseTestFixture.p03();
    UseTaskManifest manifest = OntologyUseTaskPlannerTest.planForTests(fixture);
    UseTaskManifest.Task localTask = firstTask(manifest, OntologyUseKind.LOCAL);
    PreparedOntologyUseRequest local = prepared(fixture, manifest, localTask, OntologyUsePrerequisites.none());

    ScriptedProvider successful = ScriptedProvider.responses(Map.of(local.packet().task().taskRef(), local));
    OntologyUseRoundResultSet result =
        new OntologyTaskExecutor(config(journal.resolve("success"), successful, run("success"), null, actualIdentity(), OntologyUseTaskPlannerTest.profile()))
            .executeUses(List.of(local), "ontologySingleEntry");
    OntologyUseJobOutcome outcome = result.outcomes().get(0);
    assertThat(successful.calls()).isEqualTo(1);
    assertThat(outcome.kind()).isEqualTo(OntologyUseKind.LOCAL);
    assertThat(outcome.status()).isEqualTo(OntologyUseJobOutcome.Status.SUCCEEDED);
    assertThat(outcome.completeMetadata().path("providerBindingKey").asText()).isEqualTo(BINDING_KEY);
    assertThat(outcome.completeMetadata().path("quotaScope").asText()).isEqualTo(QUOTA_SCOPE);
    assertThat(outcome.completeMetadata().path("phase").asText()).isEqualTo("ontologySingleEntry");
    assertThat(outcome.completeMetadata().path("serviceTier").isNull()).isTrue();

    ObjectNode exposed = local.executionIdentity();
    exposed.with("runtimeIdentity").put("model", "mutated-outside-request");
    exposed.put("launcherSha256", sha256("mutated-outside-request"));
    assertThat(local.executionIdentity()).isEqualTo(actualIdentity());

    assertRejectedBeforeStart(
        fixture,
        manifest,
        local,
        "ontologyEntryPair",
        actualIdentity(),
        "wrong-phase");

    PreparedOntologyUseRequest nonLocal =
        OntologyUseP06Fixture.computationPrepared();
    assertRejectedBeforeStart(
        fixture,
        manifest,
        nonLocal,
        "ontologySingleEntry",
        actualIdentity(),
        "wrong-kind");

    ScriptedProvider duplicateProvider = new ScriptedProvider();
    ModelJobExecutionConfiguration duplicateConfig =
        config(journal.resolve("duplicate"), duplicateProvider, run("duplicate"), null, actualIdentity(), OntologyUseTaskPlannerTest.profile());
    assertThatThrownBy(
            () ->
                new OntologyTaskExecutor(duplicateConfig)
                    .executeUses(List.of(local, local), "ontologySingleEntry"))
        .isInstanceOf(IllegalArgumentException.class);
    assertThat(duplicateProvider.calls()).isZero();

    for (String changed : List.of("quota", "model", "launcher")) {
      ObjectNode mismatched = actualIdentity();
      switch (changed) {
        case "quota" -> mismatched.put("quotaScope", "different-quota");
        case "model" -> mismatched.with("runtimeIdentity").put("model", "different-model");
        case "launcher" -> mismatched.put("launcherSha256", sha256("different-launcher"));
        default -> throw new AssertionError(changed);
      }
      assertRejectedBeforeStart(
          fixture,
          manifest,
          prepared(fixture, manifest, localTask, OntologyUsePrerequisites.none(), mismatched),
          "ontologySingleEntry",
          actualIdentity(),
          "identity-" + changed);
    }

    assertRejectedBeforeStart(
        fixture,
        manifest,
        OntologyUseP06Fixture.localPrepared(),
        "ontologySingleEntry",
        actualIdentity(),
        "offline-placeholder");
  }

  @Test
  void rawIsRetainedBeforeP06PartialValidationAndRealSnapshotFeedsDependentInput() {
    OntologyUseTaskPlannerTest.Fixture fixture = OntologyUseTestFixture.p03();
    UseTaskManifest manifest = OntologyUseTaskPlannerTest.planForTests(fixture);
    List<UseTaskManifest.Task> localTasks = tasks(manifest, OntologyUseKind.LOCAL);
    List<PreparedOntologyUseRequest> preparedLocals =
        localTasks.stream()
            .map(task -> prepared(fixture, manifest, task, OntologyUsePrerequisites.none()))
            .toList();
    PreparedOntologyUseRequest partialPrepared =
        preparedLocals.stream()
            .filter(
                value ->
                    !OntologyUseP06Fixture.selectionKeys(value.packet().input()).isEmpty())
            .findFirst()
            .orElseThrow(
                () -> new AssertionError("P08 partial fixture needs an actual selection key"));
    UseTaskManifest.Task partialTask =
        partialPrepared.packet().task();
    UseTaskManifest.Task dependent =
        tasks(manifest, OntologyUseKind.REFERENCE).stream()
            .filter(task -> task.dependencyTaskRefs().contains(partialTask.taskRef()))
            .findFirst()
            .orElseThrow();

    Map<String, ObjectNode> replies = new LinkedHashMap<>();
    for (PreparedOntologyUseRequest prepared : preparedLocals) {
      ObjectNode reply = OntologyUseP06Fixture.validResponse(prepared);
      if (prepared.packet().task().taskRef().equals(partialTask.taskRef())) {
        String selection = OntologyUseP06Fixture.selectionKeys(prepared.packet().input()).get(0);
        ((ObjectNode) reply.path("sourceObservations").path(selection).path("evidence").path(0))
            .put("quote", "not present in this prepared source body");
      }
      replies.put(prepared.packet().task().taskRef(), reply);
    }
    ScriptedProvider provider = ScriptedProvider.responses(replies, preparedLocals);
    AnalysisRunId run = run("partial");
    OntologyUseRoundResultSet localResults =
        new OntologyTaskExecutor(
                config(journal, provider, run, null, actualIdentity(), OntologyUseTaskPlannerTest.profile()))
            .executeUses(preparedLocals, "ontologySingleEntry");

    OntologyUseJobOutcome partial =
        localResults.outcomes().stream()
            .filter(value -> value.taskRef().equals(partialTask.taskRef()))
            .findFirst()
            .orElseThrow();
    assertThat(partial.status()).isEqualTo(OntologyUseJobOutcome.Status.SUCCEEDED);
    assertThat(partial.structureValid()).isTrue();
    assertThat(partial.contractComplete()).isFalse();
    assertThat(partial.response()).isPresent();
    assertThat(partial.snapshot()).isPresent();
    assertThat(partial.snapshot().orElseThrow().validReferences())
        .containsExactlyElementsOf(
            partial.validation().path("validReferenceCatalog").findValuesAsText("path").stream()
                .map(path -> findReference(partial.validation().path("validReferenceCatalog"), path))
                .map(value -> new OntologyRecordRef(value.path("taskRef").asText(), value.path("category").asText(), value.path("path").asText()))
                .toList());

    PrivateModelJobResultStore store =
        new PrivateModelJobResultStore(journalRoot(), run, "ontology-single-entry");
    assertThat(store.readOntologyRaw(sha256(partialTask.taskRef()))).hasValueSatisfying(
        raw -> {
          assertThat(raw.status()).isEqualTo(StructuredModelRawCapture.Status.COMPLETE);
          assertThat(raw.capturedUtf8())
              .isEqualTo(CODEC.encodeCanonical(replies.get(partialTask.taskRef())));
        });

    Map<String, OntologyUsePrerequisites.Snapshot> snapshots =
        localResults.outcomes().stream()
            .collect(Collectors.toMap(OntologyUseJobOutcome::taskRef, value -> value.snapshot().orElseThrow()));
    List<OntologyUsePrerequisites.Snapshot> dependentSnapshots =
        dependent.dependencyTaskRefs().stream().map(snapshots::get).toList();
    PreparedOntologyUseRequest dependentPrepared =
        prepared(
            fixture,
            manifest,
            dependent,
            OntologyUsePrerequisites.of(dependentSnapshots));
    JsonNode prior = prerequisiteFor(dependentPrepared, partialTask.taskRef());
    assertThat(prior).isNotNull();
    assertThat(prior.path("response")).isEqualTo(partial.response().orElseThrow().toJson());
    assertThat(prior.path("validReferences"))
        .isEqualTo(snapshotReferences(partial.snapshot().orElseThrow()));
    assertThat(dependentPrepared.packet().input().toString())
        .contains(partial.response().orElseThrow().toJson().toString());
  }

  @Test
  void malformedRawAndBudgetFailuresStayLocalWhileIndependentSiblingRuns() {
    OntologyUseTaskPlannerTest.Fixture fixture = OntologyUseTestFixture.p03();
    UseTaskManifest manifest = OntologyUseTaskPlannerTest.planForTests(fixture);
    List<PreparedOntologyUseRequest> prepared =
        tasks(manifest, OntologyUseKind.LOCAL).stream()
            .limit(2)
            .map(task -> prepared(fixture, manifest, task, OntologyUsePrerequisites.none()))
            .toList();
    ImmutableBytes malformed = ImmutableBytes.copyOf("{not-json".getBytes(StandardCharsets.UTF_8));
    ScriptedProvider provider =
        new ScriptedProvider()
            .failure("INVALID_JSON", malformed)
            .response(prepared.get(1));
    AnalysisRunId run = run("malformed");
    OntologyUseRoundResultSet result =
        new OntologyTaskExecutor(
                config(journal, provider, run, null, actualIdentity(), OntologyUseTaskPlannerTest.profile()))
            .executeUses(prepared, "ontologySingleEntry");
    OntologyUseJobOutcome invalid = result.outcomes().get(0);
    assertThat(provider.calls()).isEqualTo(2);
    assertThat(invalid.status()).isEqualTo(OntologyUseJobOutcome.Status.INVALID_CONTRACT);
    assertThat(invalid.snapshot()).isEmpty();
    assertThat(new PrivateModelJobResultStore(journalRoot(), run, "ontology-single-entry")
            .readOntologyRaw(sha256(prepared.get(0).packet().task().taskRef())))
        .hasValueSatisfying(raw -> {
          assertThat(raw.status()).isEqualTo(StructuredModelRawCapture.Status.COMPLETE);
          assertThat(raw.capturedUtf8()).isEqualTo(malformed);
        });
    assertThat(result.outcomes().get(1).status()).isEqualTo(OntologyUseJobOutcome.Status.SUCCEEDED);

    OntologyProfile tinyOutput =
        new OntologyProfile(Set.of(), false, Set.of(), 1, 20, 1, 20, 1_000_000, 1);
    PreparedOntologyUseRequest budgetPrepared =
        prepared(fixture, manifest, prepared.get(0).packet().task(), OntologyUsePrerequisites.none(), actualIdentity(), tinyOutput);
    ObjectNode budgetResponse = OntologyUseP06Fixture.validResponse(budgetPrepared);
    ImmutableBytes budgetRaw = CODEC.encodeCanonical(budgetResponse);
    ScriptedProvider budgetProvider = new ScriptedProvider().failure("RESPONSE_BUDGET_EXCEEDED", budgetRaw);
    AnalysisRunId budgetRun = run("budget");
    OntologyUseJobOutcome budgetOutcome =
        new OntologyTaskExecutor(
                config(journal.resolve("budget"), budgetProvider, budgetRun, null, actualIdentity(), tinyOutput))
            .executeUses(List.of(budgetPrepared), "ontologySingleEntry")
            .outcomes()
            .get(0);
    assertThat(budgetProvider.calls()).isEqualTo(1);
    assertThat(budgetOutcome.status()).isEqualTo(OntologyUseJobOutcome.Status.PROVIDER_FAILED);
    assertThat(budgetOutcome.snapshot()).isEmpty();
    assertThat(new PrivateModelJobResultStore(journalRoot().resolve("budget"), budgetRun, "ontology-single-entry")
            .readOntologyRaw(sha256(budgetPrepared.packet().task().taskRef())))
        .hasValueSatisfying(raw -> assertThat(raw.capturedUtf8()).isEqualTo(budgetRaw));
  }

  @Test
  void missingOrTruncatedCaptureCannotBecomeSuccessfulOrAUsablePrerequisite() {
    OntologyUseTaskPlannerTest.Fixture fixture = OntologyUseTestFixture.p03();
    UseTaskManifest manifest = OntologyUseTaskPlannerTest.planForTests(fixture);
    List<PreparedOntologyUseRequest> prepared =
        tasks(manifest, OntologyUseKind.LOCAL).stream()
            .limit(2)
            .map(task -> prepared(fixture, manifest, task, OntologyUsePrerequisites.none()))
            .toList();
    ScriptedProvider provider =
        new ScriptedProvider()
            .responseWithoutCapture(prepared.get(0))
            .truncatedResponse(prepared.get(1));
    OntologyUseRoundResultSet result =
        new OntologyTaskExecutor(
                config(journal, provider, run("capture-integrity"), null, actualIdentity(), OntologyUseTaskPlannerTest.profile()))
            .executeUses(prepared, "ontologySingleEntry");
    assertThat(provider.calls()).isEqualTo(2);
    assertThat(result.outcomes()).allSatisfy(
        outcome -> {
          assertThat(outcome.status()).isEqualTo(OntologyUseJobOutcome.Status.INVALID_CONTRACT);
          assertThat(outcome.snapshot()).isEmpty();
        });
  }

  @Test
  void sameRunRetainsTerminalOutcomeAndCrossRunReusesOnlyCompleteExactMaterial() {
    OntologyUseTaskPlannerTest.Fixture fixture = OntologyUseTestFixture.p03();
    UseTaskManifest manifest = OntologyUseTaskPlannerTest.planForTests(fixture);
    UseTaskManifest.Task task = firstTask(manifest, OntologyUseKind.LOCAL);
    PreparedOntologyUseRequest prepared = prepared(fixture, manifest, task, OntologyUsePrerequisites.none());
    AnalysisRunId sourceRun = run("reuse-source");
    ScriptedProvider first = ScriptedProvider.responses(Map.of(task.taskRef(), prepared));
    ModelJobExecutionConfiguration sourceConfig =
        config(journal, first, sourceRun, null, actualIdentity(), OntologyUseTaskPlannerTest.profile());
    OntologyTaskExecutor sourceExecutor = new OntologyTaskExecutor(sourceConfig);
    sourceExecutor.executeUses(List.of(prepared), "ontologySingleEntry");

    ScriptedProvider sameRunProvider = new ScriptedProvider();
    OntologyUseJobOutcome reopened =
        new OntologyTaskExecutor(
                config(journal, sameRunProvider, sourceRun, null, actualIdentity(), OntologyUseTaskPlannerTest.profile()))
            .executeUses(List.of(prepared), "ontologySingleEntry")
            .outcomes()
            .get(0);
    assertThat(sameRunProvider.calls()).isZero();
    assertThat(reopened.status()).isEqualTo(OntologyUseJobOutcome.Status.SUCCEEDED);

    ScriptedProvider reuseProvider = new ScriptedProvider();
    OntologyUseJobOutcome reused =
        new OntologyTaskExecutor(
                config(journal, reuseProvider, run("reuse-target"), sourceRun, actualIdentity(), OntologyUseTaskPlannerTest.profile()))
            .executeUses(List.of(prepared), "ontologySingleEntry")
            .outcomes()
            .get(0);
    assertThat(reuseProvider.calls()).isZero();
    assertThat(reused.status()).isEqualTo(OntologyUseJobOutcome.Status.REUSED);
    assertThat(reused.contractComplete()).isTrue();

    ObjectNode changed = actualIdentity();
    changed.put("launcherSha256", sha256("different-launcher"));
    PreparedOntologyUseRequest changedPrepared =
        prepared(fixture, manifest, task, OntologyUsePrerequisites.none(), changed);
    ScriptedProvider changedProvider = ScriptedProvider.responses(Map.of(task.taskRef(), changedPrepared));
    OntologyUseJobOutcome changedResult =
        new OntologyTaskExecutor(
                config(journal, changedProvider, run("changed"), sourceRun, changed, OntologyUseTaskPlannerTest.profile()))
            .executeUses(List.of(changedPrepared), "ontologySingleEntry")
            .outcomes()
            .get(0);
    assertThat(changedProvider.calls()).isEqualTo(1);
    assertThat(changedResult.status()).isEqualTo(OntologyUseJobOutcome.Status.SUCCEEDED);

    OntologyUseTaskPlannerTest.Fixture prerequisiteFixture = OntologyUseTestFixture.p03();
    UseTaskManifest prerequisiteManifest =
        OntologyUseTaskPlannerTest.planForTests(prerequisiteFixture);
    List<UseTaskManifest.Task> prerequisiteLocals =
        tasks(prerequisiteManifest, OntologyUseKind.LOCAL);
    List<PreparedOntologyUseRequest> prerequisitePrepared =
        prerequisiteLocals.stream()
            .map(
                value ->
                    prepared(
                        prerequisiteFixture,
                        prerequisiteManifest,
                        value,
                        OntologyUsePrerequisites.none()))
            .toList();
    AnalysisRunId prerequisiteSourceRun = run("prerequisite-source");
    OntologyUseRoundResultSet prerequisiteLocalResults =
        new OntologyTaskExecutor(
                config(
                    journal,
                    ScriptedProvider.responses(prerequisitePrepared),
                    prerequisiteSourceRun,
                    null,
                    actualIdentity(),
                    OntologyUseTaskPlannerTest.profile()))
            .executeUses(prerequisitePrepared, "ontologySingleEntry");
    Map<String, OntologyUsePrerequisites.Snapshot> prerequisiteSnapshots =
        prerequisiteLocalResults.outcomes().stream()
            .collect(
                Collectors.toMap(
                    OntologyUseJobOutcome::taskRef,
                    value -> value.snapshot().orElseThrow()));
    UseTaskManifest.Task referenceTask =
        tasks(prerequisiteManifest, OntologyUseKind.REFERENCE).stream()
            .filter(
                value ->
                    prerequisiteSnapshots.keySet().containsAll(value.dependencyTaskRefs()))
            .findFirst()
            .orElseThrow();
    PreparedOntologyUseRequest referencePrepared =
        prepared(
            prerequisiteFixture,
            prerequisiteManifest,
            referenceTask,
            OntologyUsePrerequisites.of(
                referenceTask.dependencyTaskRefs().stream()
                    .map(prerequisiteSnapshots::get)
                    .toList()));
    new OntologyTaskExecutor(
            config(
                journal,
                ScriptedProvider.responses(Map.of(referenceTask.taskRef(), referencePrepared)),
                prerequisiteSourceRun,
                null,
                actualIdentity(),
                OntologyUseTaskPlannerTest.profile()))
        .executeUses(List.of(referencePrepared), "ontologyEntryPair");
    String changedPrerequisiteRef = referenceTask.dependencyTaskRefs().get(0);
    OntologyUsePrerequisites.Snapshot originalPrerequisite =
        prerequisiteSnapshots.get(changedPrerequisiteRef);
    ObjectNode changedDiagnostics = originalPrerequisite.diagnostics();
    changedDiagnostics.put("driftMarker", "new-diagnostic");
    Map<String, OntologyUsePrerequisites.Snapshot> changedPrerequisites =
        new LinkedHashMap<>(prerequisiteSnapshots);
    changedPrerequisites.put(
        changedPrerequisiteRef,
        new OntologyUsePrerequisites.Snapshot(
            originalPrerequisite.taskRef(),
            originalPrerequisite.kind(),
            originalPrerequisite.response(),
            changedDiagnostics,
            originalPrerequisite.validReferences()));
    PreparedOntologyUseRequest changedReference =
        prepared(
            prerequisiteFixture,
            prerequisiteManifest,
            referenceTask,
            OntologyUsePrerequisites.of(
                referenceTask.dependencyTaskRefs().stream()
                    .map(changedPrerequisites::get)
                    .toList()));
    ScriptedProvider changedPrerequisiteProvider =
        ScriptedProvider.responses(Map.of(referenceTask.taskRef(), changedReference));
    OntologyUseJobOutcome changedPrerequisiteOutcome =
        new OntologyTaskExecutor(
                config(
                    journal,
                    changedPrerequisiteProvider,
                    run("prerequisite-target"),
                    prerequisiteSourceRun,
                    actualIdentity(),
                    OntologyUseTaskPlannerTest.profile()))
            .executeUses(List.of(changedReference), "ontologyEntryPair")
            .outcomes()
            .get(0);
    assertThat(changedPrerequisiteProvider.calls()).isEqualTo(1);
    assertThat(changedPrerequisiteOutcome.status())
        .isEqualTo(OntologyUseJobOutcome.Status.SUCCEEDED);

    PreparedOntologyUseRequest partialPrepared =
        tasks(manifest, OntologyUseKind.LOCAL).stream()
            .map(value -> prepared(fixture, manifest, value, OntologyUsePrerequisites.none()))
            .filter(value -> !OntologyUseP06Fixture.selectionKeys(value.packet().input()).isEmpty())
            .findFirst()
            .orElseThrow(
                () -> new AssertionError("P08 partial fixture needs an actual selection key"));
    ObjectNode partialResponse = OntologyUseP06Fixture.validResponse(partialPrepared);
    String selection = OntologyUseP06Fixture.selectionKeys(partialPrepared.packet().input()).get(0);
    ((ObjectNode) partialResponse.path("sourceObservations").path(selection).path("evidence").path(0))
        .put("quote", "not present in this prepared source body");
    AnalysisRunId partialRun = run("partial-source");
    ScriptedProvider partialProvider = new ScriptedProvider().response(partialResponse);
    OntologyUseJobOutcome partial =
        new OntologyTaskExecutor(
                config(journal, partialProvider, partialRun, null, actualIdentity(), OntologyUseTaskPlannerTest.profile()))
            .executeUses(List.of(partialPrepared), "ontologySingleEntry")
            .outcomes()
            .get(0);
    assertThat(partial.status()).isEqualTo(OntologyUseJobOutcome.Status.SUCCEEDED);
    assertThat(partial.contractComplete()).isFalse();
    ScriptedProvider partialReuseProvider =
        ScriptedProvider.responses(
            Map.of(partialPrepared.packet().task().taskRef(), partialPrepared));
    OntologyUseJobOutcome partialReuse =
        new OntologyTaskExecutor(
                config(journal, partialReuseProvider, run("partial-target"), partialRun, actualIdentity(), OntologyUseTaskPlannerTest.profile()))
            .executeUses(List.of(partialPrepared), "ontologySingleEntry")
            .outcomes()
            .get(0);
    assertThat(partialReuseProvider.calls()).isEqualTo(1);
    assertThat(partialReuse.status()).isEqualTo(OntologyUseJobOutcome.Status.SUCCEEDED);
  }

  @Test
  void sharedOntologyReadingBudgetCapsRealUseStartsAcrossRunsAndPhases() {
    OntologyUseTaskPlannerTest.Fixture fixture = OntologyUseTestFixture.p03();
    UseTaskManifest manifest = OntologyUseTaskPlannerTest.planForTests(fixture);
    UseTaskManifest.Task localTask = firstTask(manifest, OntologyUseKind.LOCAL);
    UseTaskManifest.Task secondTask =
        tasks(manifest, OntologyUseKind.COMPUTATION).stream()
            .filter(task -> task.dependencyTaskRefs().isEmpty())
            .filter(task -> task.recipe().path("gaps").isEmpty())
            .findFirst()
            .orElseGet(() -> tasks(manifest, OntologyUseKind.LOCAL).get(1));
    PreparedOntologyUseRequest local =
        prepared(fixture, manifest, localTask, OntologyUsePrerequisites.none());
    PreparedOntologyUseRequest second =
        prepared(fixture, manifest, secondTask, OntologyUsePrerequisites.none());
    String secondPhase =
        secondTask.kind() == OntologyUseKind.LOCAL
            ? "ontologySingleEntry"
            : "ontologyEntryPair";
    Path root = journal.resolve("shared-start-budget");
    AnalysisRunId firstRun = run("shared-budget-local");
    AnalysisRunId secondRun = run("shared-budget-second");
    ReadingBudgetBinding binding =
        readingBinding(root, firstRun, "ontologySingleEntry", fixture, 2, 1);

    ScriptedProvider firstProvider =
        ScriptedProvider.responses(Map.of(local.packet().task().taskRef(), local));
    OntologyUseJobOutcome firstOutcome =
        new OntologyTaskExecutor(
                config(
                    root,
                    firstProvider,
                    firstRun,
                    null,
                    actualIdentity(),
                    OntologyUseTaskPlannerTest.profile()))
            .executeUses(List.of(local), "ontologySingleEntry", binding)
            .outcomes()
            .get(0);
    assertThat(firstOutcome.status()).isEqualTo(OntologyUseJobOutcome.Status.SUCCEEDED);
    assertThat(firstProvider.calls()).isEqualTo(1);
    assertThat(firstOutcome.completeMetadata().path("requestStarted").asBoolean()).isTrue();
    assertThat(firstOutcome.completeMetadata().path("requestEnded").asBoolean()).isTrue();

    ScriptedProvider secondProvider =
        ScriptedProvider.responses(Map.of(second.packet().task().taskRef(), second));
    OntologyUseJobOutcome secondOutcome =
        new OntologyTaskExecutor(
                config(
                    root,
                    secondProvider,
                    secondRun,
                    null,
                    actualIdentity(),
                    OntologyUseTaskPlannerTest.profile()))
            .executeUses(List.of(second), secondPhase, binding)
            .outcomes()
            .get(0);
    assertThat(secondOutcome.status()).isEqualTo(OntologyUseJobOutcome.Status.SUCCEEDED);
    assertThat(secondProvider.calls()).isEqualTo(1);
    assertThat(new PrivateModelJobResultStore(root, firstRun, "ontology-single-entry")
            .readOntologyRaw(sha256(local.packet().task().taskRef())))
        .hasValueSatisfying(raw -> {
          assertThat(raw.status()).isEqualTo(StructuredModelRawCapture.Status.COMPLETE);
          assertThat(raw.capturedUtf8())
              .isEqualTo(CODEC.encodeCanonical(OntologyUseP06Fixture.validResponse(local)));
        });
    assertThat(new PrivateModelJobResultStore(root, firstRun, "ontology-single-entry")
            .readOntologyOutcome(sha256(local.packet().task().taskRef())))
        .isPresent();
    assertThat(new PrivateModelJobResultStore(root, secondRun, storagePhase(secondPhase))
            .readOntologyRaw(sha256(second.packet().task().taskRef())))
        .hasValueSatisfying(raw ->
            assertThat(raw.status()).isEqualTo(StructuredModelRawCapture.Status.COMPLETE));
    assertReadingBudget(root, binding, 2, 2, 0);

    ScriptedProvider rejectedProvider = new ScriptedProvider();
    OntologyUseRoundResultSet rejected = null;
    try {
      rejected =
          new OntologyTaskExecutor(
                  config(
                      root,
                      rejectedProvider,
                      run("shared-budget-rejected"),
                      null,
                      actualIdentity(),
                      OntologyUseTaskPlannerTest.profile()))
              .executeUses(List.of(local), "ontologySingleEntry", binding);
    } catch (RuntimeException expectedCapacityRejection) {
      // A reserve failure may be surfaced or represented as a local CAPACITY_BLOCKED outcome.
    }
    if (rejected != null) {
      OntologyUseJobOutcome outcome = rejected.outcomes().get(0);
      assertThat(outcome.status()).isEqualTo(OntologyUseJobOutcome.Status.CAPACITY_BLOCKED);
      assertThat(outcome.completeMetadata().path("requestStarted").asBoolean()).isFalse();
      assertThat(outcome.completeMetadata().path("requestEnded").asBoolean()).isFalse();
    }
    assertThat(rejectedProvider.calls()).isZero();
    assertReadingBudget(root, binding, 2, 2, 0);
  }

  @Test
  void sharedOntologyReadingBudgetSkipsSameRunAndExplicitExactReuseWithoutStarting() {
    OntologyUseTaskPlannerTest.Fixture fixture = OntologyUseTestFixture.p03();
    UseTaskManifest manifest = OntologyUseTaskPlannerTest.planForTests(fixture);
    UseTaskManifest.Task task = firstTask(manifest, OntologyUseKind.LOCAL);
    PreparedOntologyUseRequest prepared =
        prepared(fixture, manifest, task, OntologyUsePrerequisites.none());
    Path root = journal.resolve("reuse-start-budget");
    AnalysisRunId sourceRun = run("budget-reuse-source");
    ReadingBudgetBinding binding =
        readingBinding(root, sourceRun, "ontologySingleEntry", fixture, 3, 1);
    ScriptedProvider sourceProvider =
        ScriptedProvider.responses(Map.of(task.taskRef(), prepared));
    new OntologyTaskExecutor(
            config(
                root,
                sourceProvider,
                sourceRun,
                null,
                actualIdentity(),
                OntologyUseTaskPlannerTest.profile()))
        .executeUses(List.of(prepared), "ontologySingleEntry", binding);
    ImmutableBytes sourceRaw =
        new PrivateModelJobResultStore(root, sourceRun, "ontology-single-entry")
            .readOntologyRaw(sha256(task.taskRef()))
            .orElseThrow()
            .capturedUtf8();
    assertReadingBudget(root, binding, 1, 1, 0);

    ScriptedProvider sameRunProvider = new ScriptedProvider();
    OntologyUseJobOutcome sameRun =
        new OntologyTaskExecutor(
                config(
                    root,
                    sameRunProvider,
                    sourceRun,
                    null,
                    actualIdentity(),
                    OntologyUseTaskPlannerTest.profile()))
            .executeUses(List.of(prepared), "ontologySingleEntry", binding)
            .outcomes()
            .get(0);
    assertThat(sameRun.status()).isEqualTo(OntologyUseJobOutcome.Status.SUCCEEDED);
    assertThat(sameRunProvider.calls()).isZero();
    assertReadingBudget(root, binding, 1, 1, 0);

    AnalysisRunId reuseRun = run("budget-reuse-target");
    ScriptedProvider reuseProvider = new ScriptedProvider();
    OntologyUseJobOutcome reused =
        new OntologyTaskExecutor(
                config(
                    root,
                    reuseProvider,
                    reuseRun,
                    sourceRun,
                    actualIdentity(),
                    OntologyUseTaskPlannerTest.profile()))
            .executeUses(List.of(prepared), "ontologySingleEntry", binding)
            .outcomes()
            .get(0);
    assertThat(reused.status()).isEqualTo(OntologyUseJobOutcome.Status.REUSED);
    assertThat(reused.contractComplete()).isTrue();
    assertThat(reused.completeMetadata().path("requestStarted").asBoolean()).isFalse();
    assertThat(reused.completeMetadata().path("requestEnded").asBoolean()).isFalse();
    assertThat(reuseProvider.calls()).isZero();
    assertThat(sourceProvider.calls()).isEqualTo(1);
    assertThat(new PrivateModelJobResultStore(root, sourceRun, "ontology-single-entry")
            .readOntologyRaw(sha256(task.taskRef())))
        .hasValueSatisfying(raw -> assertThat(raw.capturedUtf8()).isEqualTo(sourceRaw));
    assertReadingBudget(root, binding, 1, 1, 0);
  }

  @Test
  void sharedOntologyReadingBudgetPreflightsCapacityIdentityAndJournalBeforeReservation() {
    OntologyUseTaskPlannerTest.Fixture fixture = OntologyUseTestFixture.p03();
    UseTaskManifest manifest = OntologyUseTaskPlannerTest.planForTests(fixture);
    UseTaskManifest.Task task = firstTask(manifest, OntologyUseKind.LOCAL);
    Path root = journal.resolve("preflight-start-budget");
    AnalysisRunId baseRun = run("preflight-base");
    ReadingBudgetBinding binding =
        readingBinding(root, baseRun, "ontologySingleEntry", fixture, 3, 1);
    OntologyProfile tinyProfile =
        new OntologyProfile(Set.of(), false, Set.of(), 1, 20, 1, 20, 1, 1_000_000);
    PreparedOntologyUseRequest prepared =
        prepared(fixture, manifest, task, OntologyUsePrerequisites.none());
    assertThat(prepared.request().presentedUtf8Bytes())
        .isGreaterThan(tinyProfile.maxModelInputBytes());
    ScriptedProvider capacityProvider = new ScriptedProvider();
    OntologyUseJobOutcome capacityOutcome =
        new OntologyTaskExecutor(
                config(
                    root,
                    capacityProvider,
                    baseRun,
                    null,
                    actualIdentity(),
                    tinyProfile))
            .executeUses(List.of(prepared), "ontologySingleEntry", binding)
            .outcomes()
            .get(0);
    assertThat(capacityOutcome.status()).isEqualTo(OntologyUseJobOutcome.Status.CAPACITY_BLOCKED);
    assertThat(capacityOutcome.completeMetadata().path("requestStarted").asBoolean()).isFalse();
    assertThat(capacityOutcome.completeMetadata().path("requestEnded").asBoolean()).isFalse();
    assertThat(capacityProvider.calls()).isZero();
    assertReadingBudget(root, binding, 0, 0, 0);

    ObjectNode badIdentity = actualIdentity().put("quotaScope", "wrong-quota");
    PreparedOntologyUseRequest mismatched =
        prepared(fixture, manifest, task, OntologyUsePrerequisites.none(), badIdentity);
    ScriptedProvider identityProvider = new ScriptedProvider();
    assertThatThrownBy(
            () ->
                new OntologyTaskExecutor(
                        config(
                            root,
                            identityProvider,
                            run("preflight-identity"),
                            null,
                            actualIdentity(),
                            OntologyUseTaskPlannerTest.profile()))
                    .executeUses(List.of(mismatched), "ontologySingleEntry", binding))
        .isInstanceOf(RuntimeException.class);
    assertThat(identityProvider.calls()).isZero();
    assertReadingBudget(root, binding, 0, 0, 0);

    Path wrongRoot = journal.resolve("preflight-wrong-root");
    ReadingBudgetBinding wrongRootBinding =
        readingBinding(wrongRoot, run("preflight-wrong-root"), "ontologySingleEntry", fixture, 3, 1);
    ScriptedProvider wrongRootProvider = new ScriptedProvider();
    assertThatThrownBy(
            () ->
                new OntologyTaskExecutor(
                        config(
                            root,
                            wrongRootProvider,
                            run("preflight-wrong-root-target"),
                            null,
                            actualIdentity(),
                            OntologyUseTaskPlannerTest.profile()))
                    .executeUses(List.of(prepared(fixture, manifest, task, OntologyUsePrerequisites.none())),
                        "ontologySingleEntry",
                        wrongRootBinding))
        .isInstanceOf(RuntimeException.class);
    assertThat(wrongRootProvider.calls()).isZero();
    assertReadingBudget(root, binding, 0, 0, 0);
  }

  @Test
  void endedProviderFailureReleasesSharedOntologyReadingSlotWithoutRetry() {
    OntologyUseTaskPlannerTest.Fixture fixture = OntologyUseTestFixture.p03();
    UseTaskManifest manifest = OntologyUseTaskPlannerTest.planForTests(fixture);
    List<PreparedOntologyUseRequest> preparedLocals =
        tasks(manifest, OntologyUseKind.LOCAL).stream()
            .limit(2)
            .map(task -> prepared(fixture, manifest, task, OntologyUsePrerequisites.none()))
            .toList();
    PreparedOntologyUseRequest timedOut = preparedLocals.get(0);
    PreparedOntologyUseRequest sibling = preparedLocals.get(1);
    Path root = journal.resolve("ended-failure-start-budget");
    AnalysisRunId timeoutRun = run("ended-timeout");
    ReadingBudgetBinding binding =
        readingBinding(root, timeoutRun, "ontologySingleEntry", fixture, 2, 1);
    ScriptedProvider timeoutProvider =
        new ScriptedProvider()
            .failureFirst(
                new StructuredModelProviderFailure(
                    "REQUEST_TIMEOUT", true, true, "REQUEST_TIMEOUT", null, null));
    OntologyUseJobOutcome timeoutOutcome =
        new OntologyTaskExecutor(
                config(
                    root,
                    timeoutProvider,
                    timeoutRun,
                    null,
                    actualIdentity(),
                    OntologyUseTaskPlannerTest.profile()))
            .executeUses(List.of(timedOut), "ontologySingleEntry", binding)
            .outcomes()
            .get(0);
    assertThat(timeoutOutcome.status()).isEqualTo(OntologyUseJobOutcome.Status.PROVIDER_FAILED);
    assertThat(timeoutOutcome.completeMetadata().path("requestStarted").asBoolean()).isTrue();
    assertThat(timeoutOutcome.completeMetadata().path("requestEnded").asBoolean()).isTrue();
    assertThat(timeoutProvider.calls()).isEqualTo(1);
    assertThat(new PrivateModelJobResultStore(root, timeoutRun, "ontology-single-entry")
            .readOntologyOutcome(sha256(timedOut.packet().task().taskRef())))
        .hasValueSatisfying(
            saved ->
                assertThat(OntologyUseJobOutcome.fromJson(saved).status())
                    .isEqualTo(OntologyUseJobOutcome.Status.PROVIDER_FAILED));
    assertReadingBudget(root, binding, 1, 1, 0);

    AnalysisRunId siblingRun = run("ended-timeout-sibling");
    ScriptedProvider siblingProvider =
        ScriptedProvider.responses(Map.of(sibling.packet().task().taskRef(), sibling));
    OntologyUseJobOutcome siblingOutcome =
        new OntologyTaskExecutor(
                config(
                    root,
                    siblingProvider,
                    siblingRun,
                    null,
                    actualIdentity(),
                    OntologyUseTaskPlannerTest.profile()))
            .executeUses(List.of(sibling), "ontologySingleEntry", binding)
            .outcomes()
            .get(0);
    assertThat(siblingOutcome.status()).isEqualTo(OntologyUseJobOutcome.Status.SUCCEEDED);
    assertThat(siblingOutcome.completeMetadata().path("requestStarted").asBoolean()).isTrue();
    assertThat(siblingOutcome.completeMetadata().path("requestEnded").asBoolean()).isTrue();
    assertThat(siblingProvider.calls()).isEqualTo(1);
    assertThat(new PrivateModelJobResultStore(root, siblingRun, "ontology-single-entry")
            .readOntologyRaw(sha256(sibling.packet().task().taskRef())))
        .hasValueSatisfying(raw -> {
          assertThat(raw.status()).isEqualTo(StructuredModelRawCapture.Status.COMPLETE);
          assertThat(raw.capturedUtf8())
              .isEqualTo(CODEC.encodeCanonical(OntologyUseP06Fixture.validResponse(sibling)));
        });
    assertReadingBudget(root, binding, 2, 2, 0);
  }

  @Test
  void unknownStartedProviderFailureRemainsInFlightAndIsNeverRetried() {
    OntologyUseTaskPlannerTest.Fixture fixture = OntologyUseTestFixture.p03();
    UseTaskManifest manifest = OntologyUseTaskPlannerTest.planForTests(fixture);
    List<PreparedOntologyUseRequest> preparedLocals =
        tasks(manifest, OntologyUseKind.LOCAL).stream()
            .limit(2)
            .map(task -> prepared(fixture, manifest, task, OntologyUsePrerequisites.none()))
            .toList();
    PreparedOntologyUseRequest uncertain = preparedLocals.get(0);
    PreparedOntologyUseRequest blockedSibling = preparedLocals.get(1);
    Path root = journal.resolve("unknown-start-budget");
    AnalysisRunId uncertainRun = run("unknown-start");
    ReadingBudgetBinding binding =
        readingBinding(root, uncertainRun, "ontologySingleEntry", fixture, 2, 1);
    ScriptedProvider uncertainProvider =
        new ScriptedProvider()
            .failureFirst(new StructuredModelProviderFailure("OUTCOME_UNKNOWN", true, false));
    OntologyUseJobOutcome uncertainOutcome =
        new OntologyTaskExecutor(
                config(
                    root,
                    uncertainProvider,
                    uncertainRun,
                    null,
                    actualIdentity(),
                    OntologyUseTaskPlannerTest.profile()))
            .executeUses(List.of(uncertain), "ontologySingleEntry", binding)
            .outcomes()
            .get(0);
    assertThat(uncertainOutcome.status()).isEqualTo(OntologyUseJobOutcome.Status.UNCERTAIN_STARTED);
    assertThat(uncertainOutcome.completeMetadata().path("requestStarted").asBoolean()).isTrue();
    assertThat(uncertainOutcome.completeMetadata().path("requestEnded").asBoolean()).isFalse();
    assertThat(uncertainProvider.calls()).isEqualTo(1);
    assertThat(new PrivateModelJobResultStore(root, uncertainRun, "ontology-single-entry")
            .readOntologyStarted(sha256(uncertain.packet().task().taskRef())))
        .isPresent();
    assertReadingBudget(root, binding, 1, 1, 1);

    ScriptedProvider reopenProvider = new ScriptedProvider();
    OntologyUseRoundResultSet reopened = null;
    try {
      reopened =
          new OntologyTaskExecutor(
                  config(
                      root,
                      reopenProvider,
                      uncertainRun,
                      null,
                      actualIdentity(),
                      OntologyUseTaskPlannerTest.profile()))
              .executeUses(List.of(uncertain), "ontologySingleEntry", binding);
    } catch (RuntimeException expectedUncertainReopenRejection) {
      // An uncertain STARTED record is fail-closed; it is never sent to the Provider again.
    }
    assertThat(reopenProvider.calls()).isZero();
    if (reopened != null) {
      assertThat(reopened.outcomes().get(0).status())
          .isEqualTo(OntologyUseJobOutcome.Status.UNCERTAIN_STARTED);
    }

    ScriptedProvider differentRunProvider = new ScriptedProvider();
    OntologyUseRoundResultSet blocked = null;
    try {
      blocked =
          new OntologyTaskExecutor(
                  config(
                      root,
                      differentRunProvider,
                      run("unknown-start-sibling"),
                      null,
                      actualIdentity(),
                      OntologyUseTaskPlannerTest.profile()))
              .executeUses(List.of(blockedSibling), "ontologySingleEntry", binding);
    } catch (RuntimeException expectedInFlightRejection) {
      // The persisted in-flight reservation may reject the new run at admission.
    }
    assertThat(differentRunProvider.calls()).isZero();
    if (blocked != null) {
      assertThat(blocked.outcomes().get(0).status())
          .isEqualTo(OntologyUseJobOutcome.Status.CAPACITY_BLOCKED);
      assertThat(blocked.outcomes().get(0).completeMetadata().path("requestStarted").asBoolean())
          .isFalse();
    }
    assertReadingBudget(root, binding, 1, 1, 1);
  }

  @Test
  void pendingSharedReadingTaskCannotRestartAcrossRunsButIndependentUseCanContinue() {
    OntologyUseTaskPlannerTest.Fixture fixture = OntologyUseTestFixture.p03();
    UseTaskManifest manifest = OntologyUseTaskPlannerTest.planForTests(fixture);
    List<PreparedOntologyUseRequest> preparedLocals =
        tasks(manifest, OntologyUseKind.LOCAL).stream()
            .limit(2)
            .map(task -> prepared(fixture, manifest, task, OntologyUsePrerequisites.none()))
            .toList();
    assertThat(preparedLocals).hasSizeGreaterThanOrEqualTo(2);
    PreparedOntologyUseRequest pending = preparedLocals.get(0);
    PreparedOntologyUseRequest independent = preparedLocals.get(1);
    assertThat(independent.packet().task().taskRef())
        .isNotEqualTo(pending.packet().task().taskRef());

    Path root = journal.resolve("pending-shared-task");
    AnalysisRunId runA = run("pending-shared-task-a");
    ReadingBudgetBinding binding =
        readingBinding(root, runA, "ontologySingleEntry", fixture, 4, 2);
    ScriptedProvider firstProvider =
        new ScriptedProvider()
            .failureFirst(new StructuredModelProviderFailure("OUTCOME_UNKNOWN", true, false));
    OntologyUseJobOutcome firstOutcome =
        new OntologyTaskExecutor(
                config(
                    root,
                    firstProvider,
                    runA,
                    null,
                    actualIdentity(),
                    OntologyUseTaskPlannerTest.profile()))
            .executeUses(List.of(pending), "ontologySingleEntry", binding)
            .outcomes()
            .get(0);
    assertThat(firstOutcome.status())
        .isEqualTo(OntologyUseJobOutcome.Status.UNCERTAIN_STARTED);
    assertThat(firstProvider.calls()).isEqualTo(1);
    assertThat(firstOutcome.completeMetadata().path("requestStarted").asBoolean()).isTrue();
    assertThat(firstOutcome.completeMetadata().path("requestEnded").asBoolean()).isFalse();
    PrivateModelJobResultStore firstStore =
        new PrivateModelJobResultStore(root, runA, "ontology-single-entry");
    assertThat(firstStore.readOntologyOutcome(sha256(pending.packet().task().taskRef())))
        .hasValueSatisfying(
            saved ->
                assertThat(OntologyUseJobOutcome.fromJson(saved).status())
                    .isEqualTo(OntologyUseJobOutcome.Status.UNCERTAIN_STARTED));
    assertThat(firstStore.readOntologyStarted(sha256(pending.packet().task().taskRef())))
        .isPresent();
    assertThat(firstStore.readOntologyRaw(sha256(pending.packet().task().taskRef())))
        .isEmpty();
    assertReadingBudget(root, binding, 1, 1, 1);

    AnalysisRunId runB = run("pending-shared-task-b");
    ScriptedProvider duplicateProvider =
        ScriptedProvider.responses(Map.of(pending.packet().task().taskRef(), pending));
    OntologyUseRoundResultSet duplicateResult = null;
    try {
      duplicateResult =
          new OntologyTaskExecutor(
                  config(
                      root,
                      duplicateProvider,
                      runB,
                      null,
                      actualIdentity(),
                      OntologyUseTaskPlannerTest.profile()))
              .executeUses(List.of(pending), "ontologySingleEntry", binding);
    } catch (RuntimeException expectedPendingDuplicateRejection) {
      // An in-flight logical task may be rejected at admission before a Provider call.
    }
    assertThat(duplicateProvider.calls()).isZero();
    if (duplicateResult != null) {
      assertThat(duplicateResult.outcomes()).hasSize(1);
      assertThat(duplicateResult.outcomes().get(0).status())
          .isIn(
              OntologyUseJobOutcome.Status.CAPACITY_BLOCKED,
              OntologyUseJobOutcome.Status.UNCERTAIN_STARTED);
    }
    assertReadingBudget(root, binding, 1, 1, 1);

    AnalysisRunId runC = run("pending-shared-task-independent");
    ScriptedProvider independentProvider =
        ScriptedProvider.responses(Map.of(independent.packet().task().taskRef(), independent));
    OntologyUseJobOutcome independentOutcome =
        new OntologyTaskExecutor(
                config(
                    root,
                    independentProvider,
                    runC,
                    null,
                    actualIdentity(),
                    OntologyUseTaskPlannerTest.profile()))
            .executeUses(List.of(independent), "ontologySingleEntry", binding)
            .outcomes()
            .get(0);
    assertThat(independentOutcome.status())
        .isEqualTo(OntologyUseJobOutcome.Status.SUCCEEDED);
    assertThat(independentProvider.calls()).isEqualTo(1);
    PrivateModelJobResultStore independentStore =
        new PrivateModelJobResultStore(root, runC, "ontology-single-entry");
    assertThat(independentStore.readOntologyRaw(sha256(independent.packet().task().taskRef())))
        .hasValueSatisfying(
            raw -> {
              assertThat(raw.status()).isEqualTo(StructuredModelRawCapture.Status.COMPLETE);
              assertThat(raw.capturedUtf8())
                  .isEqualTo(CODEC.encodeCanonical(OntologyUseP06Fixture.validResponse(independent)));
            });
    assertThat(independentStore.readOntologyOutcome(sha256(independent.packet().task().taskRef())))
        .hasValueSatisfying(
            saved ->
                assertThat(OntologyUseJobOutcome.fromJson(saved).status())
                    .isEqualTo(OntologyUseJobOutcome.Status.SUCCEEDED));
    assertReadingBudget(root, binding, 2, 2, 1);
  }

  @Test
  void pendingSharedReadingTaskAndIndependentUseReturnBothOutcomesInOneBatch() {
    OntologyUseTaskPlannerTest.Fixture fixture = OntologyUseTestFixture.p03();
    UseTaskManifest manifest = OntologyUseTaskPlannerTest.planForTests(fixture);
    List<PreparedOntologyUseRequest> preparedLocals =
        tasks(manifest, OntologyUseKind.LOCAL).stream()
            .limit(2)
            .map(task -> prepared(fixture, manifest, task, OntologyUsePrerequisites.none()))
            .toList();
    assertThat(preparedLocals).hasSizeGreaterThanOrEqualTo(2);
    PreparedOntologyUseRequest pending = preparedLocals.get(0);
    PreparedOntologyUseRequest independent = preparedLocals.get(1);
    assertThat(independent.packet().task().taskRef())
        .isNotEqualTo(pending.packet().task().taskRef());

    Path root = journal.resolve("pending-shared-task-batch");
    AnalysisRunId runA = run("pending-shared-task-batch-a");
    ReadingBudgetBinding binding =
        readingBinding(root, runA, "ontologySingleEntry", fixture, 4, 2);
    ScriptedProvider firstProvider =
        new ScriptedProvider()
            .failureFirst(new StructuredModelProviderFailure("OUTCOME_UNKNOWN", true, false));
    OntologyUseJobOutcome firstOutcome =
        new OntologyTaskExecutor(
                config(
                    root,
                    firstProvider,
                    runA,
                    null,
                    actualIdentity(),
                    OntologyUseTaskPlannerTest.profile()))
            .executeUses(List.of(pending), "ontologySingleEntry", binding)
            .outcomes()
            .get(0);
    assertThat(firstOutcome.status())
        .isEqualTo(OntologyUseJobOutcome.Status.UNCERTAIN_STARTED);
    assertThat(firstProvider.calls()).isEqualTo(1);
    assertReadingBudget(root, binding, 1, 1, 1);

    AnalysisRunId runB = run("pending-shared-task-batch-b");
    ScriptedProvider secondProvider =
        ScriptedProvider.responses(Map.of(independent.packet().task().taskRef(), independent));
    OntologyUseRoundResultSet batchResult =
        new OntologyTaskExecutor(
                config(
                    root,
                    secondProvider,
                    runB,
                    null,
                    actualIdentity(),
                    OntologyUseTaskPlannerTest.profile()))
            .executeUses(List.of(pending, independent), "ontologySingleEntry", binding);

    assertThat(batchResult.outcomes()).hasSize(2);
    OntologyUseJobOutcome pendingOutcome = outcome(batchResult, pending.packet().task().taskRef());
    assertThat(pendingOutcome.status())
        .isEqualTo(OntologyUseJobOutcome.Status.CAPACITY_BLOCKED);
    assertThat(pendingOutcome.validation().path("diagnostics").findValuesAsText("code"))
        .contains("ONTOLOGY_READING_LOGICAL_TASK_IN_FLIGHT");
    assertThat(pendingOutcome.completeMetadata().path("requestStarted").asBoolean())
        .isFalse();
    assertThat(pendingOutcome.completeMetadata().path("requestEnded").asBoolean()).isFalse();

    OntologyUseJobOutcome independentOutcome =
        outcome(batchResult, independent.packet().task().taskRef());
    assertThat(independentOutcome.status()).isEqualTo(OntologyUseJobOutcome.Status.SUCCEEDED);
    assertThat(independentOutcome.response()).isPresent();
    assertThat(secondProvider.calls()).isEqualTo(1);
    assertThat(secondProvider.callsFor(independent.packet().task().taskRef())).isEqualTo(1);
    assertThat(secondProvider.callsFor(pending.packet().task().taskRef())).isZero();

    PrivateModelJobResultStore secondStore =
        new PrivateModelJobResultStore(root, runB, "ontology-single-entry");
    assertThat(secondStore.readOntologyRaw(sha256(independent.packet().task().taskRef())))
        .hasValueSatisfying(
            raw -> {
              assertThat(raw.status()).isEqualTo(StructuredModelRawCapture.Status.COMPLETE);
              assertThat(raw.capturedUtf8())
                  .isEqualTo(
                      CODEC.encodeCanonical(OntologyUseP06Fixture.validResponse(independent)));
            });
    assertThat(secondStore.readOntologyOutcome(sha256(independent.packet().task().taskRef())))
        .hasValueSatisfying(
            saved ->
                assertThat(OntologyUseJobOutcome.fromJson(saved).status())
                    .isEqualTo(OntologyUseJobOutcome.Status.SUCCEEDED));
    assertReadingBudget(root, binding, 2, 2, 1);
  }

  @Test
  void uncertainStartedOldV1AndCorruptTypedRecordsFailClosed() throws IOException {
    OntologyUseTaskPlannerTest.Fixture fixture = OntologyUseTestFixture.p03();
    UseTaskManifest manifest = OntologyUseTaskPlannerTest.planForTests(fixture);
    UseTaskManifest.Task task = firstTask(manifest, OntologyUseKind.LOCAL);
    PreparedOntologyUseRequest prepared = prepared(fixture, manifest, task, OntologyUsePrerequisites.none());
    AnalysisRunId run = run("strict-reopen");
    PrivateModelJobResultStore store = new PrivateModelJobResultStore(journalRoot(), run, "ontology-single-entry");
    String key = sha256(task.taskRef());
    store.writeOntologyStarted(
        key,
        JSON.objectNode()
            .put("schemaVersion", "ontology-started-v1")
            .put("taskRef", task.taskRef())
            .put("fingerprint", prepared.fingerprint())
            .put("providerBindingKey", BINDING_KEY)
            .put("quotaScope", QUOTA_SCOPE)
            .put("maxAttempts", 1));
    ScriptedProvider uncertainProvider = new ScriptedProvider();
    assertThatThrownBy(
            () ->
                new OntologyTaskExecutor(
                        config(journal, uncertainProvider, run, null, actualIdentity(), OntologyUseTaskPlannerTest.profile()))
                    .executeUses(List.of(prepared), "ontologySingleEntry"))
        .hasMessageContaining("ONTOLOGY_JOB_UNCERTAIN_STARTED");
    assertThat(uncertainProvider.calls()).isZero();

    ScriptedProvider success = ScriptedProvider.responses(Map.of(task.taskRef(), prepared));
    OntologyUseJobOutcome outcome =
        new OntologyTaskExecutor(
                config(journal.resolve("typed"), success, run("typed"), null, actualIdentity(), OntologyUseTaskPlannerTest.profile()))
            .executeUses(List.of(prepared), "ontologySingleEntry")
            .outcomes()
            .get(0);
    ObjectNode corruptVersion = outcome.toJson();
    corruptVersion.put("schemaVersion", "ontology-job-outcome-v1");
    assertThatThrownBy(() -> OntologyUseJobOutcome.fromJson(corruptVersion))
        .isInstanceOf(IllegalArgumentException.class);

    ObjectNode corruptDigest = outcome.toJson();
    corruptDigest.put("responseFingerprint", sha256("different-response"));
    assertThatThrownBy(() -> OntologyUseJobOutcome.fromJson(corruptDigest))
        .isInstanceOf(IllegalArgumentException.class);

    ObjectNode corruptCatalog = outcome.toJson();
    corruptCatalog
        .with("validation")
        .withArray("validReferenceCatalog")
        .add(new OntologyRecordRef(task.taskRef(), "entities", "/ontology/entities/999").toJson());
    assertThatThrownBy(() -> OntologyUseJobOutcome.fromJson(corruptCatalog))
        .isInstanceOf(IllegalArgumentException.class);

    ObjectNode corruptValidationType = outcome.toJson();
    corruptValidationType.with("validation").put("structureValid", "true");
    assertThatThrownBy(() -> OntologyUseJobOutcome.fromJson(corruptValidationType))
        .isInstanceOf(IllegalArgumentException.class);

    ObjectNode corruptMetadata = outcome.toJson();
    corruptMetadata.with("completeMetadata").put("unexpectedField", "must-reject");
    assertThatThrownBy(() -> OntologyUseJobOutcome.fromJson(corruptMetadata))
        .isInstanceOf(IllegalArgumentException.class);

    Path oldJournal =
        Files.createTempDirectory(journalRoot(), "old-v1-").toAbsolutePath().normalize();
    PrivateModelJobResultStore oldStore =
        new PrivateModelJobResultStore(oldJournal, run("old-v1"), "ontology-single-entry");
    oldStore.writeOntologyOutcome(
        key,
        JSON.objectNode()
            .put("schemaVersion", "ontology-job-outcome-v1")
            .put("taskRef", task.taskRef())
            .put("status", "SUCCEEDED"));
    ScriptedProvider oldProvider = new ScriptedProvider();
    assertThatThrownBy(
            () ->
                new OntologyTaskExecutor(
                        config(oldJournal, oldProvider, run("old-v1"), null, actualIdentity(), OntologyUseTaskPlannerTest.profile()))
                    .executeUses(List.of(prepared), "ontologySingleEntry"))
        .isInstanceOf(IllegalArgumentException.class);
    assertThat(oldProvider.calls()).isZero();
  }

  @Test
  void dependencySchedulerRunsSharedComputationOnceAndUsesActualSnapshots() {
    OntologyUseTaskPlannerTest.Fixture fixture = OntologyUseTestFixture.p03();
    UseTaskManifest manifest = OntologyUseTaskPlannerTest.planForTests(fixture);
    List<String> selectedSingles =
        fixture.oldPlan().singletons().stream().map(value -> value.taskRef()).toList();
    List<UseTaskManifest.Task> closure = manifest.expandSelection(selectedSingles, List.of());
    List<UseTaskManifest.Task> localTasks =
        closure.stream().filter(task -> task.kind() == OntologyUseKind.LOCAL).toList();
    List<PreparedOntologyUseRequest> preparedLocals =
        localTasks.stream().map(task -> prepared(fixture, manifest, task, OntologyUsePrerequisites.none())).toList();
    ScriptedProvider localProvider = ScriptedProvider.responses(preparedLocals);
    AnalysisRunId run = run("scheduler");
    OntologyUseRoundResultSet localResults =
        new OntologyTaskExecutor(
        config(journal, localProvider, run, null, actualIdentity(), OntologyUseTaskPlannerTest.profile()))
            .executeUses(preparedLocals, "ontologySingleEntry");

    Map<String, OntologyUsePrerequisites.Snapshot> snapshots =
        localResults.outcomes().stream()
            .collect(Collectors.toMap(OntologyUseJobOutcome::taskRef, value -> value.snapshot().orElseThrow()));
    ScriptedProvider pairProvider =
        ScriptedProvider.forManifest(fixture, manifest, snapshots);
    OntologyUseRoundResultSet pairResults =
        new OntologyDiscoveryCoordinator(
                config(journal, pairProvider, run, null, actualIdentity(), OntologyUseTaskPlannerTest.profile()))
            .discoverUses(manifest, fixture.corpus(), fixture.materials(), closure, localResults);

    List<String> expectedNonLocal =
        closure.stream()
            .filter(task -> task.kind() != OntologyUseKind.LOCAL)
            .map(UseTaskManifest.Task::taskRef)
            .sorted()
            .toList();
    assertThat(pairResults.outcomes()).extracting(OntologyUseJobOutcome::taskRef).containsExactlyElementsOf(expectedNonLocal);
    assertThat(pairResults.outcomes()).extracting(OntologyUseJobOutcome::kind)
        .contains(OntologyUseKind.REFERENCE, OntologyUseKind.COMPUTATION, OntologyUseKind.BUSINESS_BINDING);

    List<UseTaskManifest.Task> businessBindings =
        closure.stream().filter(task -> task.kind() == OntologyUseKind.BUSINESS_BINDING).toList();
    UseTaskManifest.Task sharedComputation =
        closure.stream()
            .filter(task -> task.kind() == OntologyUseKind.COMPUTATION)
            .filter(task -> businessBindings.stream().filter(binding -> binding.dependencyTaskRefs().contains(task.taskRef())).count() >= 2)
            .findFirst()
            .orElseThrow();
    assertThat(pairProvider.callsFor(sharedComputation.taskRef())).isEqualTo(1);
    assertThat(pairResults.outcomes().stream().filter(value -> value.taskRef().equals(sharedComputation.taskRef())).count())
        .isEqualTo(1);
    OntologyUsePrerequisites.Snapshot sharedSnapshot =
        pairResults.outcomes().stream()
            .filter(value -> value.taskRef().equals(sharedComputation.taskRef()))
            .findFirst()
            .orElseThrow()
            .snapshot()
            .orElseThrow();
    for (UseTaskManifest.Task binding : businessBindings) {
      if (!binding.dependencyTaskRefs().contains(sharedComputation.taskRef())) continue;
      StructuredModelRequest request = pairProvider.request(binding.taskRef());
      assertThat(request).isNotNull();
      String input = json(request.untrustedInputJson());
      assertThat(input)
          .contains(sharedSnapshot.response().toJson().toString());
      assertThat(input)
          .contains("\"taskRef\":\"" + sharedComputation.taskRef() + "\"");
      for (String dependency : binding.dependencyTaskRefs()) {
        assertThat(input).contains("\"taskRef\":\"" + dependency + "\"");
      }
    }
  }

  @Test
  void quoteIsolatedConcreteCurrentAllowsDependentReadingAndIndependentComputation() {
    OntologyUseTaskPlannerTest.Fixture fixture = OntologyUseTestFixture.p03();
    UseTaskManifest manifest = OntologyUseTaskPlannerTest.planForTests(fixture);
    List<String> selectedSingles =
        fixture.oldPlan().singletons().stream().map(value -> value.taskRef()).toList();
    List<UseTaskManifest.Task> closure = manifest.expandSelection(selectedSingles, List.of());
    UseTaskManifest.Task malformedLocal =
        closure.stream()
            .filter(task -> task.kind() == OntologyUseKind.LOCAL)
            .filter(
                local ->
                    closure.stream()
                        .anyMatch(
                            candidate ->
                                (candidate.kind() == OntologyUseKind.REFERENCE
                                        || candidate.kind() == OntologyUseKind.BUSINESS_BINDING)
                                    && dependsOn(manifest, candidate, local.taskRef())))
            .findFirst()
            .orElseThrow(
                () -> new AssertionError("P08 malformed-CURRENT fixture needs a dependent R/B"));
    UseTaskManifest.Task independentComputation =
        closure.stream()
            .filter(task -> task.kind() == OntologyUseKind.COMPUTATION)
            .filter(task -> !dependsOn(manifest, task, malformedLocal.taskRef()))
            .findFirst()
            .orElseThrow(
                () -> new AssertionError("P08 malformed-CURRENT fixture needs an independent C"));

    List<UseTaskManifest.Task> localTasks =
        closure.stream().filter(task -> task.kind() == OntologyUseKind.LOCAL).toList();
    List<PreparedOntologyUseRequest> preparedLocals =
        localTasks.stream()
            .map(task -> prepared(fixture, manifest, task, OntologyUsePrerequisites.none()))
            .toList();
    Map<String, ObjectNode> localResponses = new LinkedHashMap<>();
    for (PreparedOntologyUseRequest prepared : preparedLocals) {
      ObjectNode response = OntologyUseP06Fixture.validResponse(prepared);
      if (prepared.packet().task().taskRef().equals(malformedLocal.taskRef())) {
        ObjectNode entity =
            (ObjectNode) response.path("ontology").path("entities").path(0);
        ((ObjectNode) entity.withArray("evidence").get(0))
            .put("quote", "not present in this prepared source body");
      }
      localResponses.put(prepared.packet().task().taskRef(), response);
    }
    ScriptedProvider localProvider =
        ScriptedProvider.responses(localResponses, preparedLocals);
    AnalysisRunId run = run("malformed-current");
    OntologyUseRoundResultSet localResults =
        new OntologyTaskExecutor(
                config(
                    journal.resolve("malformed-current"),
                    localProvider,
                    run,
                    null,
                    actualIdentity(),
                    OntologyUseTaskPlannerTest.profile()))
            .executeUses(preparedLocals, "ontologySingleEntry");

    OntologyUseJobOutcome malformedOutcome =
        localResults.outcomes().stream()
            .filter(value -> value.taskRef().equals(malformedLocal.taskRef()))
            .findFirst()
            .orElseThrow();
    assertThat(malformedOutcome.status()).isEqualTo(OntologyUseJobOutcome.Status.SUCCEEDED);
    assertThat(malformedOutcome.structureValid()).isTrue();
    assertThat(malformedOutcome.contractComplete()).isFalse();
    assertThat(malformedOutcome.snapshot()).isPresent();
    Map<String, OntologyUsePrerequisites.Snapshot> localSnapshots =
        localResults.outcomes().stream()
            .collect(
                Collectors.toMap(
                    OntologyUseJobOutcome::taskRef,
                    value -> value.snapshot().orElseThrow()));
    ScriptedProvider pairProvider =
        ScriptedProvider.forManifest(fixture, manifest, localSnapshots);

    OntologyUseRoundResultSet pairResults =
        assertDoesNotThrow(
            () ->
                new OntologyDiscoveryCoordinator(
                        config(
                            journal.resolve("malformed-current-pairs"),
                            pairProvider,
                            run,
                            null,
                            actualIdentity(),
                            OntologyUseTaskPlannerTest.profile()))
                    .discoverUses(
                        manifest,
                        fixture.corpus(),
                        fixture.materials(),
                        closure,
                        localResults));

    Set<String> dependentRefs =
        closure.stream()
            .filter(
                task ->
                    task.kind() == OntologyUseKind.REFERENCE
                        || task.kind() == OntologyUseKind.BUSINESS_BINDING)
            .filter(task -> dependsOn(manifest, task, malformedLocal.taskRef()))
            .map(UseTaskManifest.Task::taskRef)
            .collect(java.util.stream.Collectors.toSet());
    assertThat(dependentRefs).isNotEmpty();
    assertThat(pairResults.outcomes())
        .extracting(OntologyUseJobOutcome::taskRef)
        .containsAll(dependentRefs);
    pairResults.outcomes().stream()
        .filter(value -> dependentRefs.contains(value.taskRef()))
        .forEach(
            value -> {
              assertThat(value.status()).isEqualTo(OntologyUseJobOutcome.Status.SUCCEEDED);
              assertThat(pairProvider.callsFor(value.taskRef())).isEqualTo(1);
            });
    assertThat(malformedOutcome.snapshot().orElseThrow().validReferences())
        .noneMatch(reference ->
            "entities".equals(reference.category())
                && "/ontology/entities/0".equals(reference.path()));
    OntologyUseJobOutcome computationOutcome =
        pairResults.outcomes().stream()
            .filter(value -> value.taskRef().equals(independentComputation.taskRef()))
            .findFirst()
            .orElseThrow();
    assertThat(computationOutcome.status()).isEqualTo(OntologyUseJobOutcome.Status.SUCCEEDED);
    assertThat(pairProvider.callsFor(independentComputation.taskRef())).isEqualTo(1);
  }

  @Test
  void unresolvedSourceOwnerBlocksOnlyItsDependentAndRunsIndependentComputation() {
    OntologyUseTaskPlannerTest.Fixture fixture = ambiguousSourceOwnerFixture();
    UseTaskManifest manifest = OntologyUseTaskPlannerTest.planForTests(fixture);
    List<String> selectedSingles =
        fixture.oldPlan().singletons().stream().map(value -> value.taskRef()).toList();
    List<UseTaskManifest.Task> plannedClosure =
        manifest.expandSelection(selectedSingles, List.of());
    UseTaskManifest.Task unresolvedSourceOwner =
        plannedClosure.stream()
            .filter(task -> task.kind() == OntologyUseKind.REFERENCE)
            .filter(task -> "SOURCE_SELECTION".equals(task.recipe().path("kindVariant").asText()))
            .filter(task -> task.recipe().path("currentOwnerUseRefs").size() != 1)
            .filter(
                reference ->
                    plannedClosure.stream()
                        .anyMatch(
                            candidate ->
                                candidate.kind() == OntologyUseKind.BUSINESS_BINDING
                                    && candidate.dependencyTaskRefs().contains(reference.taskRef())))
            .findFirst()
            .orElseThrow(
                () ->
                    new AssertionError(
                        "P08 ambiguity fixture must produce a SOURCE_SELECTION R with a real B"));
    UseTaskManifest.Task dependentBinding =
        plannedClosure.stream()
            .filter(task -> task.kind() == OntologyUseKind.BUSINESS_BINDING)
            .filter(task -> task.dependencyTaskRefs().contains(unresolvedSourceOwner.taskRef()))
            .findFirst()
            .orElseThrow();
    UseTaskManifest.Task independentComputation =
        plannedClosure.stream()
            .filter(task -> task.kind() == OntologyUseKind.COMPUTATION)
            .filter(task -> task.recipe().path("gaps").isEmpty())
            .filter(task -> !dependsOn(manifest, task, unresolvedSourceOwner.taskRef()))
            .findFirst()
            .orElseThrow(
                () -> new AssertionError("P08 ambiguity fixture must retain an independent C"));
    assertThat(unresolvedSourceOwner.recipe().path("currentOwnerUseRefs")).hasSize(2);

    List<UseTaskManifest.Task> closure =
        closureFromRoots(manifest, List.of(dependentBinding, independentComputation));
    List<UseTaskManifest.Task> localTasks =
        closure.stream().filter(task -> task.kind() == OntologyUseKind.LOCAL).toList();
    List<PreparedOntologyUseRequest> preparedLocals =
        localTasks.stream()
            .map(task -> prepared(fixture, manifest, task, OntologyUsePrerequisites.none()))
            .toList();
    AnalysisRunId run = run("unresolved-source-owner");
    ScriptedProvider localProvider = ScriptedProvider.responses(preparedLocals);
    OntologyUseRoundResultSet localResults =
        new OntologyTaskExecutor(
                config(
                    journal.resolve("unresolved-source-owner-local"),
                    localProvider,
                    run,
                    null,
                    actualIdentity(),
                    OntologyUseTaskPlannerTest.profile()))
            .executeUses(preparedLocals, "ontologySingleEntry");
    Map<String, OntologyUsePrerequisites.Snapshot> localSnapshots =
        localResults.outcomes().stream()
            .collect(
                Collectors.toMap(
                    OntologyUseJobOutcome::taskRef,
                    value -> value.snapshot().orElseThrow()));

    ScriptedProvider pairProvider =
        ScriptedProvider.forManifest(fixture, manifest, localSnapshots);
    OntologyUseRoundResultSet pairResults =
        new OntologyDiscoveryCoordinator(
                config(
                    journal.resolve("unresolved-source-owner-pairs"),
                    pairProvider,
                    run,
                    null,
                    actualIdentity(),
                    OntologyUseTaskPlannerTest.profile()))
            .discoverUses(manifest, fixture.corpus(), fixture.materials(), closure, localResults);

    OntologyUseJobOutcome unresolvedOutcome = outcome(pairResults, unresolvedSourceOwner.taskRef());
    assertThat(unresolvedOutcome.status())
        .isEqualTo(OntologyUseJobOutcome.Status.BLOCKED_BY_DEPENDENCY);
    assertThat(unresolvedOutcome.validation().path("diagnostics").path(0).path("code").asText())
        .isEqualTo("UNRESOLVED_SOURCE_OWNER");

    OntologyUseJobOutcome bindingOutcome = outcome(pairResults, dependentBinding.taskRef());
    assertThat(bindingOutcome.status())
        .isEqualTo(OntologyUseJobOutcome.Status.BLOCKED_BY_DEPENDENCY);
    assertThat(bindingOutcome.validation().path("diagnostics").path(0).path("code").asText())
        .isEqualTo("BLOCKED_BY_DEPENDENCY");

    OntologyUseJobOutcome computationOutcome = outcome(pairResults, independentComputation.taskRef());
    assertThat(computationOutcome.status()).isEqualTo(OntologyUseJobOutcome.Status.SUCCEEDED);
    assertThat(computationOutcome.snapshot()).isPresent();
    assertThat(computationOutcome.contractComplete()).isTrue();
    assertThat(pairProvider.callsFor(independentComputation.taskRef())).isEqualTo(1);
    assertThat(pairProvider.callsFor(unresolvedSourceOwner.taskRef())).isZero();
    assertThat(pairProvider.callsFor(dependentBinding.taskRef())).isZero();
  }

  @Test
  void invalidReferenceBlocksOnlyItsDependentsAndSharedAuthStopsFurtherStarts() {
    OntologyUseTaskPlannerTest.Fixture fixture = OntologyUseTestFixture.p03();
    UseTaskManifest manifest = OntologyUseTaskPlannerTest.planForTests(fixture);
    List<String> selectedSingles = fixture.oldPlan().singletons().stream().map(value -> value.taskRef()).toList();
    List<UseTaskManifest.Task> closure = manifest.expandSelection(selectedSingles, List.of());
    List<UseTaskManifest.Task> localTasks = closure.stream().filter(task -> task.kind() == OntologyUseKind.LOCAL).toList();
    List<PreparedOntologyUseRequest> preparedLocals = localTasks.stream().map(task -> prepared(fixture, manifest, task, OntologyUsePrerequisites.none())).toList();
    ScriptedProvider localProvider = ScriptedProvider.responses(preparedLocals);
    AnalysisRunId run = run("dependency-failure");
    OntologyUseRoundResultSet localResults = new OntologyTaskExecutor(
        config(journal.resolve("dependency-failure"), localProvider, run, null, actualIdentity(), OntologyUseTaskPlannerTest.profile()))
        .executeUses(preparedLocals, "ontologySingleEntry");
    UseTaskManifest.Task rejectedReference = closure.stream().filter(task -> task.kind() == OntologyUseKind.REFERENCE)
        .filter(task -> closure.stream().anyMatch(candidate -> candidate.kind() == OntologyUseKind.BUSINESS_BINDING && candidate.dependencyTaskRefs().contains(task.taskRef())))
        .findFirst().orElseThrow();
    Map<String, OntologyUsePrerequisites.Snapshot> localSnapshots =
        localResults.outcomes().stream()
            .collect(Collectors.toMap(OntologyUseJobOutcome::taskRef, value -> value.snapshot().orElseThrow()));
    ScriptedProvider provider =
        ScriptedProvider.forManifest(fixture, manifest, localSnapshots)
        .removeField(rejectedReference.taskRef(), "typeCorrespondences");
    OntologyUseRoundResultSet result = new OntologyDiscoveryCoordinator(
        config(journal.resolve("dependency-failure"), provider, run, null, actualIdentity(), OntologyUseTaskPlannerTest.profile()))
        .discoverUses(manifest, fixture.corpus(), fixture.materials(), closure, localResults);
    OntologyUseJobOutcome invalid = result.outcomes().stream().filter(value -> value.taskRef().equals(rejectedReference.taskRef())).findFirst().orElseThrow();
    assertThat(invalid.status()).isEqualTo(OntologyUseJobOutcome.Status.INVALID_CONTRACT);
    result.outcomes().stream()
        .filter(value -> manifest.task(value.taskRef()).dependencyTaskRefs().contains(rejectedReference.taskRef()))
        .forEach(value -> assertThat(value.status()).isEqualTo(OntologyUseJobOutcome.Status.BLOCKED_BY_DEPENDENCY));

    AnalysisRunId authRun = run("auth");
    ScriptedProvider authLocalProvider = ScriptedProvider.responses(preparedLocals);
    OntologyUseRoundResultSet authLocalResults =
        new OntologyTaskExecutor(
                config(
                    journal,
                    authLocalProvider,
                    authRun,
                    null,
                    actualIdentity(),
                    OntologyUseTaskPlannerTest.profile()))
            .executeUses(preparedLocals, "ontologySingleEntry");
    Map<String, OntologyUsePrerequisites.Snapshot> authSnapshots =
        authLocalResults.outcomes().stream()
            .collect(Collectors.toMap(OntologyUseJobOutcome::taskRef, value -> value.snapshot().orElseThrow()));
    ScriptedProvider authProvider =
        ScriptedProvider.forManifest(fixture, manifest, authSnapshots)
        .failureFirst(new StructuredModelProviderFailure("AUTHENTICATION_FAILED", true, true));
    assertThatThrownBy(
            () ->
                new OntologyDiscoveryCoordinator(
                        config(
                            journal.resolve("auth"),
                            authProvider,
                            run("auth"),
                            null,
                            actualIdentity(),
                            OntologyUseTaskPlannerTest.profile()))
                    .discoverUses(
                        manifest,
                        fixture.corpus(),
                        fixture.materials(),
                        closure,
                        authLocalResults))
        .isInstanceOf(RuntimeException.class);
    assertThat(authProvider.calls()).isEqualTo(1);
  }

  @Test
  void actualPreparedMissingSourceStopsAffectedReferenceBeforeAnyProviderBoundary() {
    OntologyUseTaskPlannerTest.Fixture fixture = actualMissingRequiredSourceFixture();
    UseTaskManifest manifest = OntologyUseTaskPlannerTest.planForTests(fixture);

    assertThat(fixture.materials().organizationReceipt().path("preparationState").asText())
        .isEqualTo("MISSING_REQUIRED_SOURCE");
    UseTaskManifest.Task affected =
        manifest.tasks().stream()
            .filter(
                task ->
                    task.kind() == OntologyUseKind.REFERENCE
                        || task.kind() == OntologyUseKind.BUSINESS_BINDING)
            .filter(task -> hasGap(task, "MISSING_REQUIRED_SOURCE"))
            .findFirst()
            .orElseThrow(
                () ->
                    new AssertionError(
                        "actual prepared-source fixture has no affected R/B use task"));

    assertThatThrownBy(
            () ->
                new OntologyRequestFactory()
                    .prepareUse(
                        manifest,
                        affected.taskRef(),
                        fixture.corpus(),
                        fixture.materials(),
                        OntologyUsePrerequisites.none(),
                        OntologyUseTaskPlannerTest.profile(),
                        OntologyUseTestFixture.executionIdentity()))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("MISSING_REQUIRED_SOURCE");

    UseTaskManifest.Task independentComputation =
        manifest.tasks().stream()
            .filter(task -> task.kind() == OntologyUseKind.COMPUTATION)
            .filter(task -> task.recipe().path("gaps").isEmpty())
            .findFirst()
            .orElseThrow(
                () ->
                    new AssertionError(
                        "actual prepared-source fixture has no independent gap-free C task"));
    assertDoesNotThrow(
        () ->
            new OntologyRequestFactory()
                .prepareUse(
                    manifest,
                    independentComputation.taskRef(),
                    fixture.corpus(),
                    fixture.materials(),
                    OntologyUsePrerequisites.none(),
                    OntologyUseTaskPlannerTest.profile(),
                    OntologyUseTestFixture.executionIdentity()));
  }

  @Test
  void visibleInputCapacityBlocksOnlyTheOversizedActualReferenceAndKeepsIndependentComputation() {
    OntologyUseTaskPlannerTest.Fixture fixture = OntologyUseTestFixture.p03();
    UseTaskManifest manifest = OntologyUseTaskPlannerTest.planForTests(fixture);
    List<String> selectedSingles =
        fixture.oldPlan().singletons().stream().map(value -> value.taskRef()).toList();
    List<UseTaskManifest.Task> fullClosure = manifest.expandSelection(selectedSingles, List.of());

    List<UseTaskManifest.Task> localTasks =
        fullClosure.stream()
            .filter(task -> task.kind() == OntologyUseKind.LOCAL)
            .sorted(Comparator.comparing(UseTaskManifest.Task::taskRef))
            .toList();
    List<PreparedOntologyUseRequest> preparedLocals =
        localTasks.stream()
            .map(task -> prepared(fixture, manifest, task, OntologyUsePrerequisites.none()))
            .toList();
    AnalysisRunId run = run("capacity-boundary");
    OntologyUseRoundResultSet localResults =
        new OntologyTaskExecutor(
                config(
                    journal.resolve("capacity-boundary-local"),
                    ScriptedProvider.responses(preparedLocals),
                    run,
                    null,
                    actualIdentity(),
                    OntologyUseTaskPlannerTest.profile()))
            .executeUses(preparedLocals, "ontologySingleEntry");
    Map<String, OntologyUsePrerequisites.Snapshot> localSnapshots =
        localResults.outcomes().stream()
            .collect(
                Collectors.toMap(
                    OntologyUseJobOutcome::taskRef,
                    value -> value.snapshot().orElseThrow()));

    OntologyProfile normalProfile = OntologyUseTaskPlannerTest.profile();
    UseTaskManifest.Task independentComputation =
        fullClosure.stream()
            .filter(task -> task.kind() == OntologyUseKind.COMPUTATION)
            .filter(task -> task.recipe().path("gaps").isEmpty())
            .filter(task -> localSnapshots.keySet().containsAll(task.dependencyTaskRefs()))
            .findFirst()
            .orElseThrow(
                () ->
                    new AssertionError(
                        "actual capacity fixture has no independent gap-free computation"));
    PreparedOntologyUseRequest independentPrepared =
        prepared(
            fixture,
            manifest,
            independentComputation,
            prerequisitesFor(independentComputation, localSnapshots));
    long independentBytes = independentPrepared.request().presentedUtf8Bytes();

    Map<String, PreparedOntologyUseRequest> measuredReferences = new LinkedHashMap<>();
    for (UseTaskManifest.Task task : fullClosure) {
      if ((task.kind() != OntologyUseKind.REFERENCE
              && task.kind() != OntologyUseKind.BUSINESS_BINDING)
          || hasUnresolvedPairGap(task)
          || !localSnapshots.keySet().containsAll(task.dependencyTaskRefs())) {
        continue;
      }
      PreparedOntologyUseRequest measured =
          prepared(fixture, manifest, task, prerequisitesFor(task, localSnapshots));
      if (measured.request().presentedUtf8Bytes() > independentBytes) {
        measuredReferences.put(task.taskRef(), measured);
      }
    }
    UseTaskManifest.Task oversizedTask =
        measuredReferences.values().stream()
            .max(Comparator.comparingLong(value -> value.request().presentedUtf8Bytes()))
            .map(value -> value.packet().task())
            .orElseThrow(
                () ->
                    new AssertionError(
                        "actual capacity fixture has no eligible R/B larger than the independent C"));
    long inputLimit = independentBytes + 1;
    OntologyProfile lowInputProfile =
        new OntologyProfile(
            normalProfile.excludedMethodKeys(),
            normalProfile.excludeConstructors(),
            normalProfile.excludedPathFragments(),
            normalProfile.ratioNumerator(),
            normalProfile.ratioDenominator(),
            normalProfile.minimumCommonFeatures(),
            normalProfile.maxSpecificFrequency(),
            inputLimit,
            normalProfile.maxModelOutputBytes(),
            normalProfile.specificMethodPathFragments());

    List<UseTaskManifest.Task> selectedClosure =
        closureFromRoots(manifest, List.of(oversizedTask, independentComputation));
    List<UseTaskManifest.Task> selectedLocals =
        selectedClosure.stream()
            .filter(task -> task.kind() == OntologyUseKind.LOCAL)
            .sorted(Comparator.comparing(UseTaskManifest.Task::taskRef))
            .toList();
    OntologyUseRoundResultSet selectedLocalResults =
        new OntologyTaskExecutor(
                config(
                    journal.resolve("capacity-boundary-selected-local"),
                    ScriptedProvider.responses(
                        selectedLocals.stream()
                            .map(
                                task ->
                                    prepared(
                                        fixture,
                                        manifest,
                                        task,
                                        OntologyUsePrerequisites.none()))
                            .toList()),
                    run,
                    null,
                    actualIdentity(),
                    normalProfile))
            .executeUses(
                selectedLocals.stream()
                    .map(
                        task ->
                            prepared(
                                fixture,
                                manifest,
                                task,
                                OntologyUsePrerequisites.none()))
                    .toList(),
                "ontologySingleEntry");
    Map<String, OntologyUsePrerequisites.Snapshot> selectedSnapshots =
        selectedLocalResults.outcomes().stream()
            .collect(
                Collectors.toMap(
                    OntologyUseJobOutcome::taskRef,
                    value -> value.snapshot().orElseThrow()));
    ScriptedProvider pairProvider =
        ScriptedProvider.forManifest(fixture, manifest, selectedSnapshots);
    OntologyUseRoundResultSet results =
        new OntologyDiscoveryCoordinator(
                config(
                    journal.resolve("capacity-boundary-pair"),
                    pairProvider,
                    run,
                    null,
                    actualIdentity(),
                    lowInputProfile))
            .discoverUses(
                manifest,
                fixture.corpus(),
                fixture.materials(),
                selectedClosure,
                selectedLocalResults);

    OntologyUseJobOutcome oversized = outcome(results, oversizedTask.taskRef());
    assertThat(oversized.status())
        .isEqualTo(OntologyUseJobOutcome.Status.BLOCKED_BY_DEPENDENCY);
    assertThat(oversized.validation().path("diagnostics").findValuesAsText("code"))
        .contains("ONTOLOGY_USE_REQUEST_CAPACITY_EXCEEDED");
    assertThat(pairProvider.callsFor(oversizedTask.taskRef())).isZero();
    OntologyUseJobOutcome independent = outcome(results, independentComputation.taskRef());
    assertThat(independent.status()).isEqualTo(OntologyUseJobOutcome.Status.SUCCEEDED);
    assertThat(pairProvider.callsFor(independentComputation.taskRef())).isEqualTo(1);
  }

  @Test
  void blockedEarlierReferenceCannotShiftLaterReferenceToAnotherFrozenProviderOrdinal() {
    assertLocalPreparationIsolation(false);
  }

  @Test
  void invalidResidualMembershipDoesNotStopIndependentReferenceAndComputation() {
    assertLocalPreparationIsolation(true);
  }

  private void assertLocalPreparationIsolation(boolean invalidResidualMembership) {
    OntologyUseTaskPlannerTest.Fixture fixture = actualOrdinalRoutingFixture();
    UseTaskManifest originalManifest = OntologyUseTaskPlannerTest.planForTests(fixture);
    List<String> selectedPairs =
        fixture.oldPlan().pairs().stream().map(value -> value.taskRef()).toList();
    List<UseTaskManifest.Task> closure = originalManifest.expandSelection(List.of(), selectedPairs);
    List<UseTaskManifest.Task> blockedReferences =
        closure.stream()
            .filter(task -> task.kind() == OntologyUseKind.REFERENCE)
            .filter(task -> "GENERAL_LINK".equals(task.recipe().path("kindVariant").asText()))
            .filter(task -> hasGap(task, "UNRESOLVED_USE_PAIR"))
            .filter(OntologyUseExecutionP08Test::hasUnresolvedPairGap)
            .filter(task -> allDependenciesAreLocal(originalManifest, task))
            .sorted(Comparator.comparing(UseTaskManifest.Task::taskRef))
            .toList();
    List<UseTaskManifest.Task> validReferences =
        closure.stream()
            .filter(task -> task.kind() == OntologyUseKind.REFERENCE)
            .filter(task -> "GENERAL_LINK".equals(task.recipe().path("kindVariant").asText()))
            .filter(task -> !hasDispatchBlockingGap(task))
            .filter(task -> allDependenciesAreLocal(originalManifest, task))
            .sorted(Comparator.comparing(UseTaskManifest.Task::taskRef))
            .toList();

    UseTaskManifest.Task blocked = null;
    UseTaskManifest.Task valid = null;
    UseTaskManifest.Task independentComputation = null;
    for (UseTaskManifest.Task candidateBlocked : blockedReferences) {
      for (UseTaskManifest.Task candidateValid : validReferences) {
        if (candidateBlocked.taskRef().compareTo(candidateValid.taskRef()) >= 0) continue;
        for (UseTaskManifest.Task candidateComputation : closure) {
          if (candidateComputation.kind() != OntologyUseKind.COMPUTATION
              || candidateComputation.taskRef().compareTo(candidateBlocked.taskRef()) >= 0) {
            continue;
          }
          blocked = candidateBlocked;
          valid = candidateValid;
          independentComputation = candidateComputation;
          break;
        }
        if (blocked != null) break;
      }
      if (blocked != null) break;
    }
    if (blocked == null || valid == null || independentComputation == null) {
      throw new AssertionError(
          "actual routing fixture lacks C < earlier blocked R < later valid R topology");
    }

    UseTaskManifest manifest = originalManifest;
    if (invalidResidualMembership) {
      ObjectNode recipe = blocked.recipe().deepCopy();
      recipe.putArray("unpairedLeftUseRefs");
      recipe.putArray("unpairedRightUseRefs");
      String taskRef =
          UseTaskManifest.taskRefFor(
              originalManifest.sourceKey(), blocked.kind(), blocked.entryIds(), blocked.useRefs(), recipe);
      blocked = new UseTaskManifest.Task(
          taskRef, blocked.kind(), blocked.entryIds(), blocked.useRefs(),
          blocked.dependencyTaskRefs(), recipe);
      List<UseTaskManifest.Task> tasks = new ArrayList<>(originalManifest.tasks());
      tasks.add(blocked);
      JsonNode persisted = originalManifest.toJson();
      manifest = new UseTaskManifest(
          originalManifest.sourceKey(), persisted.path("materialFingerprint").asText(),
          persisted.path("oldManifestFingerprint").asText(), tasks, Map.of(), Map.of());
    }
    UseTaskManifest frozenManifest = manifest;
    List<UseTaskManifest.Task> selectedClosure =
        closureFromRoots(frozenManifest, List.of(blocked, valid, independentComputation));
    UseTaskManifest.Task selectedValid = valid;
    String unavailableLocalRef =
        blocked.dependencyTaskRefs().stream()
            .filter(ref -> !selectedValid.dependencyTaskRefs().contains(ref))
            .filter(ref -> frozenManifest.task(ref).kind() == OntologyUseKind.LOCAL)
            .findFirst()
            .orElseThrow(() -> new AssertionError("routing fixture needs an independent unavailable endpoint"));
    List<UseTaskManifest.Task> selectedLocals =
        selectedClosure.stream()
            .filter(task -> task.kind() == OntologyUseKind.LOCAL)
            .sorted(Comparator.comparing(UseTaskManifest.Task::taskRef))
            .toList();
    List<PreparedOntologyUseRequest> preparedLocals =
        selectedLocals.stream()
            .map(task -> prepared(fixture, frozenManifest, task, OntologyUsePrerequisites.none()))
            .toList();
    Map<String, ObjectNode> localResponses = new LinkedHashMap<>();
    for (PreparedOntologyUseRequest local : preparedLocals) {
      ObjectNode response = actualRetainedLocalResponse(local);
      if (!invalidResidualMembership && unavailableLocalRef.equals(local.packet().task().taskRef())) {
        for (JsonNode entity : response.path("ontology").path("entities")) {
          if ("CURRENT".equals(entity.path("role").asText())) {
            ((ObjectNode) entity).put("modelingKind", "GENERAL_SUPPORT");
          }
        }
      }
      localResponses.put(local.packet().task().taskRef(), response);
    }
    AnalysisRunId run = run("ordinal-routing");
    OntologyUseRoundResultSet localResults =
        new OntologyTaskExecutor(
                config(
                    journal.resolve("ordinal-routing-local"),
                    ScriptedProvider.responses(localResponses, preparedLocals),
                    run,
                    null,
                    actualIdentity(),
                    OntologyUseTaskPlannerTest.profile()))
            .executeUses(preparedLocals, "ontologySingleEntry");
    Map<String, OntologyUsePrerequisites.Snapshot> snapshots =
        localResults.outcomes().stream()
            .collect(
                Collectors.toMap(
                    OntologyUseJobOutcome::taskRef,
                    value -> value.snapshot().orElseThrow()));
    ScriptedProvider providerA = ScriptedProvider.forManifest(fixture, frozenManifest, snapshots);
    ScriptedProvider providerB = ScriptedProvider.forManifest(fixture, frozenManifest, snapshots);
    assertThat(prerequisitesFor(selectedValid, snapshots).snapshots())
        .as("selected valid GENERAL_LINK prerequisites for %s", selectedValid.taskRef())
        .allSatisfy(
            snapshot ->
                assertThat(snapshot.validReferences())
                    .as("valid references for %s", snapshot.taskRef())
                    .anyMatch(reference -> "entities".equals(reference.category())));
    assertDoesNotThrow(
        () ->
            prepared(
                fixture, frozenManifest, selectedValid, prerequisitesFor(selectedValid, snapshots)),
        "the selected valid GENERAL_LINK reference must be directly preparable");
    OntologyUseRoundResultSet results =
        new OntologyDiscoveryCoordinator(
                routedPairConfig(
                    journal.resolve("ordinal-routing-pair"),
                    providerA,
                    providerB,
                    run,
                    OntologyUseTaskPlannerTest.profile()))
            .discoverUses(
                frozenManifest,
                fixture.corpus(),
                fixture.materials(),
                selectedClosure,
                localResults);

    OntologyUseJobOutcome validOutcome = outcome(results, valid.taskRef());
    assertThat(validOutcome.status()).isEqualTo(OntologyUseJobOutcome.Status.SUCCEEDED);
    String preparedBinding =
        validOutcome.preparedSnapshot().path("executionIdentity").path("providerBindingKey").asText();
    assertThat(validOutcome.completeMetadata().path("providerBindingKey").asText())
        .isEqualTo(preparedBinding)
        .isIn("provider-a", "provider-b");
    assertThat(providerA.callsFor(valid.taskRef()) + providerB.callsFor(valid.taskRef()))
        .isEqualTo(1);
    assertThat(providerA.callsFor(blocked.taskRef()) + providerB.callsFor(blocked.taskRef()))
        .isZero();
    assertThat(outcome(results, blocked.taskRef()).status())
        .isEqualTo(OntologyUseJobOutcome.Status.BLOCKED_BY_DEPENDENCY);
    assertThat(outcome(results, independentComputation.taskRef()).status())
        .isEqualTo(OntologyUseJobOutcome.Status.SUCCEEDED);
  }

  private static OntologyUseTaskPlannerTest.Fixture actualMissingRequiredSourceFixture() {
    String page = OntologyUseMaterialPreparationTest.actualProjectionPageText();
    String pageEntryId = "missing-required-source-page";
    String pageSha = sha256(page);
    ObjectNode backendEntry = actualCompleteBackendEntry("independent-backend");
    String pagePath =
        backendPagePath(
            OntologyUseMaterialPreparationTest.actualProjectionEntry(pageEntryId, page, pageSha));
    OntologySourceSupport support =
        actualCompleteBackendSupport(
            pagePath,
            page,
            backendEntry,
            List.of(
                new OntologySourceSupport.FrontendDependency(
                    pageEntryId,
                    "unit-submit",
                    "src/main/web/MissingField.js",
                    "f".repeat(64),
                    "FORM_COLLECTION",
                    true)));
    String sourceKey = OntologyEvidenceCorpus.sourceKeyFor(support.basis());
    ObjectNode pageEntry =
        OntologyUseMaterialPreparationTest.actualProjectionEntry(pageEntryId, page, pageSha);
    pageEntry.put("sourceKey", sourceKey);
    backendEntry.put("sourceKey", sourceKey);
    Map<String, JsonNode> entries = new LinkedHashMap<>();
    entries.put(pageEntryId, pageEntry);
    entries.put(backendEntry.path("entryId").asText(), backendEntry);
    OntologyEvidenceCorpus corpus =
        new OntologyEvidenceCorpus(sourceKey, entries).withSourceSupport(support);
    OntologyUseMaterials materials =
        OntologyUseMaterialPreparationTest.actualProjectionProjector().prepareUses(corpus);
    return new OntologyUseTaskPlannerTest.Fixture(
        corpus, materials, OntologyTaskPlanner.plan(corpus, OntologyUseTaskPlannerTest.profile()));
  }

  private static OntologyUseTaskPlannerTest.Fixture actualOrdinalRoutingFixture() {
    String page = OntologyUseMaterialPreparationTest.actualProjectionPageText();
    ObjectNode left =
        OntologyUseMaterialPreparationTest.actualProjectionEntry(
            "ordinal-page-left", page, sha256(page));
    ObjectNode right =
        OntologyUseMaterialPreparationTest.actualProjectionEntry(
            "ordinal-page-right", page, sha256(page));
    addBackendMaterial(left, "ordinal-page-left");
    addBackendMaterial(right, "ordinal-page-right");
    ObjectNode backend = actualCompleteBackendEntry("ordinal-backend");
    OntologySourceSupport support =
        actualCompleteBackendSupport(
            backendPagePath(left), page, backend, List.of());
    String sourceKey = OntologyEvidenceCorpus.sourceKeyFor(support.basis());
    left.put("sourceKey", sourceKey);
    right.put("sourceKey", sourceKey);
    backend.put("sourceKey", sourceKey);
    Map<String, JsonNode> entries = new LinkedHashMap<>();
    entries.put(left.path("entryId").asText(), left);
    entries.put(right.path("entryId").asText(), right);
    entries.put(backend.path("entryId").asText(), backend);
    OntologyEvidenceCorpus corpus =
        new OntologyEvidenceCorpus(sourceKey, entries).withSourceSupport(support);
    OntologyUseMaterials materials =
        OntologyUseMaterialPreparationTest.actualProjectionProjector().prepareUses(corpus);
    return new OntologyUseTaskPlannerTest.Fixture(
        corpus, materials, OntologyTaskPlanner.plan(corpus, OntologyUseTaskPlannerTest.profile()));
  }

  private static void addBackendMaterial(ObjectNode entry, String entryId) {
    ObjectNode backend = actualCompleteBackendEntry(entryId);
    entry.set("java", backend.path("java").deepCopy());
    entry.set("persistence", backend.path("persistence").deepCopy());
  }

  private static ObjectNode actualCompleteBackendEntry(String entryId) {
    ObjectNode backend =
        (ObjectNode)
            OntologyUseTaskPlannerTest.scopedSharedBackendFixture()
                .corpus()
                .entry("entry-current");
    backend.remove("frontend");
    backend.put("entryId", entryId);
    JsonNode javaSource = backend.path("java").path("methods").path(0).path("source");
    if (javaSource instanceof ObjectNode source) {
      source.put("sha256", sha256(source.path("text").asText()));
    }
    return backend;
  }

  private static String backendPagePath(ObjectNode entry) {
    String path = entry.path("frontend").path("units").path(0).path("path").asText();
    if (path.isBlank()) throw new AssertionError("actual frontend entry has no frozen page path");
    return path;
  }

  private static OntologySourceSupport actualCompleteBackendSupport(
      String pagePath,
      String page,
      ObjectNode backend,
      List<OntologySourceSupport.FrontendDependency> dependencies) {
    JsonNode javaSource = backend.path("java").path("methods").path(0).path("source");
    String javaPath = javaSource.path("path").asText();
    String javaText = javaSource.path("text").asText();
    JsonNode resource = backend.path("persistence").path("resources").path(0);
    String xmlPath = resource.path("resourcePath").asText();
    String xmlText = resource.path("rawSource").asText();
    if (javaPath.isBlank() || javaText.isBlank() || xmlPath.isBlank() || xmlText.isBlank()) {
      throw new AssertionError("P03 complete backend fixture lacks Java/XML source material");
    }
    return OntologyUseMaterialPreparationTest.sourceSupport(
        Map.of(pagePath, page, javaPath, javaText, xmlPath, xmlText), dependencies);
  }

  private static ObjectNode actualRetainedLocalResponse(
      PreparedOntologyUseRequest prepared) {
    ObjectNode response = OntologyUseP06Fixture.validResponse(prepared);
    ObjectNode evidence = actualRetainedEvidence(prepared);
    ((ObjectNode) response.path("ontology").path("entities").path(0))
        .putArray("evidence")
        .add(evidence.deepCopy());
    JsonNode observations = response.path("sourceObservations");
    observations
        .fields()
        .forEachRemaining(
            entry -> ((ObjectNode) entry.getValue()).putArray("evidence").add(evidence.deepCopy()));
    return response;
  }

  private static ObjectNode actualRetainedEvidence(PreparedOntologyUseRequest prepared) {
    Set<String> taskSourceRefs = new LinkedHashSet<>();
    for (JsonNode unit : prepared.packet().task().recipe().path("sourceSet").path("sourceUnits")) {
      String sourceRef = unit.path("unitRef").asText();
      if (!sourceRef.isBlank()) taskSourceRefs.add(sourceRef);
    }
    String sourceRef = "";
    String bodyRef = "";
    int start = -1;
    int length = -1;
    for (JsonNode segment : prepared.packet().sourceMap().path("projectionSegments")) {
      String candidateBodyRef = segment.path("bodyRef").asText();
      for (JsonNode unit : prepared.packet().input().path("sourceUnits")) {
        if (candidateBodyRef.equals(unit.path("bodyRef").asText())
            && taskSourceRefs.contains(unit.path("unitRef").asText())) {
          sourceRef = unit.path("unitRef").asText();
          bodyRef = candidateBodyRef;
          start = segment.path("projectedStartOffsetUtf16").asInt(-1);
          length = segment.path("lengthUtf16").asInt(-1);
          break;
        }
      }
      if (!sourceRef.isBlank()) break;
    }
    String body = "";
    if (sourceRef.isBlank()) {
      for (JsonNode unit : prepared.packet().input().path("sourceUnits")) {
        if (!taskSourceRefs.contains(unit.path("unitRef").asText())) continue;
        sourceRef = unit.path("unitRef").asText();
        bodyRef = unit.path("bodyRef").asText();
        break;
      }
    }
    for (JsonNode candidate : prepared.packet().input().path("bodyStore")) {
      if (bodyRef.equals(candidate.path("bodyRef").asText())) {
        body = candidate.path("text").asText();
        break;
      }
    }
    if (sourceRef.isBlank() || body.isBlank()) {
      throw new AssertionError("actual local response has no prepared source body");
    }
    String quote =
        start >= 0 && length > 0
            ? body.substring(start, start + length)
            : body;
    return JSON.objectNode()
        .put("sourceRef", sourceRef)
        .put("quote", quote)
        .put("contextBefore", "")
        .put("contextAfter", "");
  }

  private static OntologyUseTaskPlannerTest.Fixture ambiguousSourceOwnerFixture() {
    OntologyUseTaskPlannerTest.Fixture original = OntologyUseTestFixture.p03();
    ObjectNode input = original.materials().input().deepCopy();
    ObjectNode sourceMap = original.materials().sourceMap().deepCopy();
    for (JsonNode selection : input.path("selectionInventory")) {
      JsonNode owners = selection.path("ownerUseRefs");
      if (!owners.isArray() || owners.size() != 1) continue;
      String owner = owners.get(0).asText();
      String entryId = sourceEntryForUse(sourceMap, owner);
      String alternative = "";
      for (JsonNode use : input.path("useInventory")) {
        String role = use.path("role").asText();
        String useRef = use.path("useKey").asText();
        if (!("PAGE_OPERATION".equals(role) || "BACKEND_OPERATION".equals(role))
            || owner.equals(useRef)
            || !entryId.equals(sourceEntryForUse(sourceMap, useRef))) continue;
        alternative = useRef;
        break;
      }
      if (alternative.isBlank()) continue;
      ObjectNode changedInput = input.deepCopy();
      ObjectNode changedSelection = null;
      for (JsonNode candidate : changedInput.path("selectionInventory")) {
        if (selection.path("selectionKey").asText().equals(candidate.path("selectionKey").asText())) {
          changedSelection = (ObjectNode) candidate;
          break;
        }
      }
      if (changedSelection == null) continue;
      changedSelection.withArray("ownerUseRefs").add(alternative);
      changedSelection.withArray("useRefs").add(alternative);
      OntologyUseMaterials changedMaterials =
          new OntologyUseMaterials(
              original.materials().sourceKey(),
              changedInput,
              original.materials().organizationReceipt(),
              sourceMap);
      OntologyUseTaskPlannerTest.Fixture changedFixture =
          new OntologyUseTaskPlannerTest.Fixture(
              original.corpus(), changedMaterials, original.oldPlan());
      UseTaskManifest planned = OntologyUseTaskPlannerTest.planForTests(changedFixture);
      boolean hasDependentBinding =
          planned.tasks().stream()
              .filter(task -> task.kind() == OntologyUseKind.REFERENCE)
              .filter(task -> task.recipe().path("currentOwnerUseRefs").size() != 1)
              .anyMatch(
                  reference ->
                      planned.tasks().stream()
                          .anyMatch(
                              task ->
                                  task.kind() == OntologyUseKind.BUSINESS_BINDING
                                      && task.dependencyTaskRefs().contains(reference.taskRef())));
      if (hasDependentBinding) return changedFixture;
    }
    throw new AssertionError("P08 P03 fixture could not produce an ambiguous source owner with B");
  }

  private static String sourceEntryForUse(ObjectNode sourceMap, String useRef) {
    for (JsonNode alias : sourceMap.path("aliases").path("uses")) {
      if (useRef.equals(alias.path("alias").asText())) return alias.path("entryId").asText();
    }
    return "";
  }

  private static boolean hasDispatchBlockingGap(UseTaskManifest.Task task) {
    for (JsonNode gap : task.recipe().path("gaps")) {
      String code = gap.path("code").asText();
      if (!"NO_RELATED_COMPUTATION_GROUP".equals(code)) return true;
    }
    return false;
  }

  private static boolean hasUnresolvedPairGap(UseTaskManifest.Task task) {
    return hasGap(task, "UNRESOLVED_USE_PAIR")
        || hasGap(task, "GENERAL_LINK_PAIR_AMBIGUOUS");
  }

  private static boolean hasGap(UseTaskManifest.Task task, String code) {
    return task.recipe().path("gaps").findValuesAsText("code").contains(code);
  }

  private static boolean allDependenciesAreLocal(
      UseTaskManifest manifest, UseTaskManifest.Task task) {
    return task.dependencyTaskRefs().stream()
        .map(manifest::task)
        .allMatch(dependency -> dependency.kind() == OntologyUseKind.LOCAL);
  }

  private static OntologyUsePrerequisites prerequisitesFor(
      UseTaskManifest.Task task,
      Map<String, OntologyUsePrerequisites.Snapshot> snapshots) {
    return OntologyUsePrerequisites.of(
        task.dependencyTaskRefs().stream().map(snapshots::get).toList());
  }

  private static List<UseTaskManifest.Task> closureFromRoots(
      UseTaskManifest manifest, List<UseTaskManifest.Task> roots) {
    Set<String> refs = new LinkedHashSet<>();
    for (UseTaskManifest.Task root : roots) addTaskAndDependencies(manifest, root, refs);
    return refs.stream()
        .map(manifest::task)
        .sorted(Comparator.comparing(UseTaskManifest.Task::taskRef))
        .toList();
  }

  private static void addTaskAndDependencies(
      UseTaskManifest manifest, UseTaskManifest.Task task, Set<String> refs) {
    if (!refs.add(task.taskRef())) return;
    for (String dependency : task.dependencyTaskRefs()) {
      addTaskAndDependencies(manifest, manifest.task(dependency), refs);
    }
  }

  private static OntologyUseJobOutcome outcome(
      OntologyUseRoundResultSet results, String taskRef) {
    return results.outcomes().stream()
        .filter(value -> value.taskRef().equals(taskRef))
        .findFirst()
        .orElseThrow(() -> new AssertionError("missing P08 outcome: " + taskRef));
  }

  private static void assertRejectedBeforeStart(
      OntologyUseTaskPlannerTest.Fixture fixture,
      UseTaskManifest manifest,
      PreparedOntologyUseRequest prepared,
      String phase,
      ObjectNode bindingIdentity,
      String label) {
    ScriptedProvider provider = new ScriptedProvider();
    AnalysisRunId run = run(label);
    Path root = Path.of("target", "p08", label).toAbsolutePath().normalize();
    ModelJobExecutionConfiguration config =
        config(root, provider, run, null, bindingIdentity, OntologyUseTaskPlannerTest.profile());
    assertThatThrownBy(
            () -> new OntologyTaskExecutor(config).executeUses(List.of(prepared), phase))
        .isInstanceOf(RuntimeException.class);
    assertThat(provider.calls()).isZero();
    assertThat(new PrivateModelJobResultStore(root, run, storagePhase(phase))
            .readOntologyStarted(sha256(prepared.packet().task().taskRef())))
        .isEmpty();
  }

  private static PreparedOntologyUseRequest prepared(
      OntologyUseTaskPlannerTest.Fixture fixture,
      UseTaskManifest manifest,
      UseTaskManifest.Task task,
      OntologyUsePrerequisites prerequisites) {
    return prepared(fixture, manifest, task, prerequisites, actualIdentity(), OntologyUseTaskPlannerTest.profile());
  }

  private static PreparedOntologyUseRequest prepared(
      OntologyUseTaskPlannerTest.Fixture fixture,
      UseTaskManifest manifest,
      UseTaskManifest.Task task,
      OntologyUsePrerequisites prerequisites,
      ObjectNode identity) {
    return prepared(fixture, manifest, task, prerequisites, identity, OntologyUseTaskPlannerTest.profile());
  }

  private static PreparedOntologyUseRequest prepared(
      OntologyUseTaskPlannerTest.Fixture fixture,
      UseTaskManifest manifest,
      UseTaskManifest.Task task,
      OntologyUsePrerequisites prerequisites,
      ObjectNode identity,
      OntologyProfile profile) {
    return new OntologyRequestFactory()
        .prepareUse(manifest, task.taskRef(), fixture.corpus(), fixture.materials(), prerequisites, profile, identity);
  }

  private static UseTaskManifest.Task firstTask(UseTaskManifest manifest, OntologyUseKind kind) {
    return tasks(manifest, kind).get(0);
  }

  private static List<UseTaskManifest.Task> tasks(UseTaskManifest manifest, OntologyUseKind kind) {
    return manifest.tasks().stream().filter(task -> task.kind() == kind).toList();
  }

  private static boolean dependsOn(
      UseTaskManifest manifest, UseTaskManifest.Task task, String dependencyTaskRef) {
    return task.dependencyTaskRefs().stream()
        .anyMatch(
            dependency ->
                dependency.equals(dependencyTaskRef)
                    || dependsOn(manifest, manifest.task(dependency), dependencyTaskRef));
  }

  private Path journalRoot() {
    return journal.toAbsolutePath().normalize();
  }

  private static ReadingBudgetBinding readingBinding(
      Path root,
      AnalysisRunId run,
      String phase,
      OntologyUseTaskPlannerTest.Fixture fixture,
      int maxStarts,
      int maxConcurrency) {
    Path absoluteRoot = root.toAbsolutePath().normalize();
    try {
      Files.createDirectories(absoluteRoot);
    } catch (IOException failure) {
      throw new AssertionError("cannot create private fixture journal", failure);
    }
    return new PrivateModelJobResultStore(absoluteRoot, run, storagePhase(phase))
        .bindOntologyReadingBudget(
            sha256("source-basis:" + fixture.corpus().sourceKey()),
            fixture.corpus().entryIds().stream().sorted().toList(),
            maxStarts,
            maxConcurrency);
  }

  private static void assertReadingBudget(
      Path root,
      ReadingBudgetBinding binding,
      int reservedStarts,
      int observedStarts,
      int inFlight) {
    ObjectNode snapshot =
        new PrivateModelJobResultStore(
                root.toAbsolutePath().normalize(),
                run("reading-budget-snapshot"),
                "ontology-single-entry")
            .ontologyReadingBudget(binding);
    assertThat(snapshot.path("schemaVersion").asText())
        .isEqualTo("ontology-reading-budget-snapshot-v2");
    assertThat(snapshot.path("reservedStarts").asInt()).isEqualTo(reservedStarts);
    assertThat(snapshot.path("observedStarts").asInt()).isEqualTo(observedStarts);
    assertThat(snapshot.path("inFlight").asInt()).isEqualTo(inFlight);
  }

  private static JsonNode prerequisiteFor(PreparedOntologyUseRequest prepared, String taskRef) {
    for (JsonNode prerequisite : prepared.packet().input().path("taskPrerequisites")) {
      if (taskRef.equals(prerequisite.path("taskRef").asText())) return prerequisite;
    }
    return null;
  }

  private static ObjectNode findReference(JsonNode references, String path) {
    for (JsonNode value : references) if (path.equals(value.path("path").asText())) return (ObjectNode) value;
    throw new AssertionError("missing valid reference: " + path);
  }

  private static JsonNode snapshotReferences(OntologyUsePrerequisites.Snapshot snapshot) {
    return OntologyUsePrerequisites.of(List.of(snapshot)).toJson().path(0).path("validReferences");
  }

  private static ObjectNode actualIdentity() {
    return executionIdentity(BINDING_KEY, QUOTA_SCOPE, "p08-frozen-test-launcher");
  }

  private static ObjectNode executionIdentity(
      String providerBindingKey, String quotaScope, String launcherText) {
    ObjectNode runtime = JSON.objectNode()
        .put("upstreamProvider", RUNTIME.upstreamProvider())
        .put("model", RUNTIME.model())
        .put("reasoningEffort", RUNTIME.reasoningEffort())
        .put("sandbox", RUNTIME.sandbox());
    ObjectNode identity = JSON.objectNode();
    identity.put("providerBindingKey", providerBindingKey);
    identity.put("quotaScope", quotaScope);
    identity.set("runtimeIdentity", runtime);
    identity.put("launcherSha256", sha256(launcherText));
    identity.putNull("serviceTier");
    return identity;
  }

  private static ModelJobExecutionConfiguration routedPairConfig(
      Path root,
      StructuredModelProvider providerA,
      StructuredModelProvider providerB,
      AnalysisRunId run,
      OntologyProfile profile) {
    Path absoluteRoot = root.toAbsolutePath().normalize();
    try {
      Files.createDirectories(absoluteRoot);
    } catch (IOException failure) {
      throw new AssertionError("cannot create private fixture journal", failure);
    }
    ModelJobProviderBinding bindingA =
        new ModelJobProviderBinding(
            "provider-a",
            "quota-a",
            1,
            List.of(providerA),
            RUNTIME,
            null,
            executionIdentity("provider-a", "quota-a", "p08-provider-a"));
    ModelJobProviderBinding bindingB =
        new ModelJobProviderBinding(
            "provider-b",
            "quota-b",
            1,
            List.of(providerB),
            RUNTIME,
            null,
            executionIdentity("provider-b", "quota-b", "p08-provider-b"));
    Map<String, List<String>> routing =
        Map.of(
            "activity", List.of("provider-a"),
            "processGroup", List.of("provider-a"),
            "repositorySummary", List.of("provider-a"),
            "report", List.of("provider-a"),
            "ontologySingleEntry", List.of("provider-a"),
            "ontologyEntryPair", List.of("provider-a", "provider-b"));
    return new ModelJobExecutionConfiguration(
        1,
        Map.of("provider-a", bindingA, "provider-b", bindingB),
        routing,
        absoluteRoot,
        run,
        null,
        org.sourceanalysis.app.analysis.interpretation.activity.ActivityRetryProfile.defaults(),
        null,
        profile);
  }

  private static ModelJobExecutionConfiguration config(
      Path root,
      StructuredModelProvider provider,
      AnalysisRunId run,
      AnalysisRunId reuse,
      ObjectNode executionIdentity,
      OntologyProfile profile) {
    Path absoluteRoot = root.toAbsolutePath().normalize();
    try {
      Files.createDirectories(absoluteRoot);
    } catch (IOException failure) {
      throw new AssertionError("cannot create private fixture journal", failure);
    }
    ModelJobProviderBinding binding =
        new ModelJobProviderBinding(
            BINDING_KEY,
            QUOTA_SCOPE,
            1,
            List.of(provider),
            RUNTIME,
            null,
            executionIdentity);
    Map<String, List<String>> routing =
        Map.of(
            "activity", List.of(BINDING_KEY),
            "processGroup", List.of(BINDING_KEY),
            "repositorySummary", List.of(BINDING_KEY),
            "report", List.of(BINDING_KEY),
            "ontologySingleEntry", List.of(BINDING_KEY),
            "ontologyEntryPair", List.of(BINDING_KEY));
    return new ModelJobExecutionConfiguration(
        1,
        Map.of(BINDING_KEY, binding),
        routing,
        absoluteRoot,
        run,
        reuse,
        org.sourceanalysis.app.analysis.interpretation.activity.ActivityRetryProfile.defaults(),
        null,
        profile);
  }

  private static String storagePhase(String phase) {
    return switch (phase) {
      case "ontologySingleEntry" -> "ontology-single-entry";
      case "ontologyEntryPair" -> "ontology-entry-pair";
      default -> throw new IllegalArgumentException(phase);
    };
  }

  private static AnalysisRunId run(String value) {
    return AnalysisRunId.parse("analysis-run:" + sha256(value));
  }

  private static String sha256(String value) {
    try {
      return java.util.HexFormat.of()
          .formatHex(MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8)));
    } catch (Exception unavailable) {
      throw new AssertionError(unavailable);
    }
  }

  private static String json(ImmutableBytes value) {
    return new String(value.copyToByteArray(), StandardCharsets.UTF_8);
  }

  private static final class Step {
    private final ObjectNode response;
    private final ImmutableBytes raw;
    private final StructuredModelProviderFailure failure;
    private final StructuredModelRawCapture capture;

    private Step(ObjectNode response, ImmutableBytes raw, StructuredModelProviderFailure failure, StructuredModelRawCapture capture) {
      this.response = response;
      this.raw = raw;
      this.failure = failure;
      this.capture = capture;
    }
  }

  private static final class ScriptedProvider implements StructuredModelProvider {
    private final Deque<Step> steps = new ArrayDeque<>();
    private final Map<String, PreparedOntologyUseRequest> dynamic = new LinkedHashMap<>();
    private final Map<String, ObjectNode> overrides = new HashMap<>();
    private final List<String> removeFields = new ArrayList<>();
    private final List<StructuredModelRequest> requests = new ArrayList<>();
    private Map<String, OntologyUsePrerequisites.Snapshot> actualSnapshots = Map.of();
    private OntologyUseTaskPlannerTest.Fixture fixture;
    private UseTaskManifest manifest;
    private int calls;

    static ScriptedProvider responses(Map<String, PreparedOntologyUseRequest> prepared) {
      ScriptedProvider provider = new ScriptedProvider();
      provider.dynamic.putAll(prepared);
      return provider;
    }

    static ScriptedProvider responses(Map<String, ObjectNode> responses, List<PreparedOntologyUseRequest> order) {
      ScriptedProvider provider = new ScriptedProvider();
      for (PreparedOntologyUseRequest prepared : order) {
        provider.steps.addLast(responseStep(responses.get(prepared.packet().task().taskRef())));
      }
      return provider;
    }

    static ScriptedProvider responses(List<PreparedOntologyUseRequest> prepared) {
      ScriptedProvider provider = new ScriptedProvider();
      provider.dynamic.putAll(prepared.stream().collect(Collectors.toMap(value -> value.packet().task().taskRef(), value -> value)));
      return provider;
    }

    static ScriptedProvider forManifest(
        OntologyUseTaskPlannerTest.Fixture fixture, UseTaskManifest manifest) {
      return forManifest(fixture, manifest, Map.of());
    }

    static ScriptedProvider forManifest(
        OntologyUseTaskPlannerTest.Fixture fixture,
        UseTaskManifest manifest,
        Map<String, OntologyUsePrerequisites.Snapshot> actualSnapshots) {
      ScriptedProvider provider = new ScriptedProvider();
      provider.fixture = fixture;
      provider.manifest = manifest;
      provider.actualSnapshots = Map.copyOf(actualSnapshots);
      return provider;
    }

    ScriptedProvider response(PreparedOntologyUseRequest prepared) {
      steps.addLast(responseStep(OntologyUseP06Fixture.validResponse(prepared)));
      return this;
    }

    ScriptedProvider response(ObjectNode response) {
      steps.addLast(responseStep(response));
      return this;
    }

    ScriptedProvider responseWithoutCapture(PreparedOntologyUseRequest prepared) {
      ObjectNode response = OntologyUseP06Fixture.validResponse(prepared);
      ImmutableBytes bytes = CODEC.encodeCanonical(response);
      steps.addLast(new Step(response, bytes, null, null));
      return this;
    }

    ScriptedProvider truncatedResponse(PreparedOntologyUseRequest prepared) {
      ObjectNode response = OntologyUseP06Fixture.validResponse(prepared);
      ImmutableBytes bytes = CODEC.encodeCanonical(response);
      byte[] retained = new byte[(int) StructuredModelRawCapture.RETENTION_LIMIT_BYTES];
      steps.addLast(
          new Step(
              response,
              bytes,
              null,
              new StructuredModelRawCapture(
                  StructuredModelRawCapture.Status.CAPTURE_TRUNCATED,
                  ImmutableBytes.copyOf(retained),
                  StructuredModelRawCapture.RETENTION_LIMIT_BYTES + 1,
                  StructuredModelRawCapture.RETENTION_LIMIT_BYTES)));
      return this;
    }

    ScriptedProvider failure(String code, ImmutableBytes raw) {
      StructuredModelProviderFailure failure =
          new StructuredModelProviderFailure(code, true, true, code, null, raw);
      steps.addLast(new Step(null, raw, failure, StructuredModelRawCapture.fromActual(raw)));
      return this;
    }

    ScriptedProvider failureFirst(StructuredModelProviderFailure failure) {
      steps.addFirst(new Step(null, failure.rawResponse().orElse(null), failure, failure.rawResponse().map(StructuredModelRawCapture::fromActual).orElse(null)));
      return this;
    }

    ScriptedProvider override(String taskRef, ObjectNode response) {
      overrides.put(taskRef, response.deepCopy());
      return this;
    }

    ScriptedProvider removeField(String taskRef, String field) {
      removeFields.add(taskRef + "\u0000" + field);
      return this;
    }

    int calls() {
      return calls;
    }

    int callsFor(String taskRef) {
      return (int) requests.stream().filter(request -> request.taskId().equals(taskRef)).count();
    }

    StructuredModelRequest request(String taskRef) {
      return requests.stream().filter(request -> request.taskId().equals(taskRef)).findFirst().orElse(null);
    }

    @Override
    public StructuredModelResponse generate(StructuredModelRequest request) {
      return generate(request, ignored -> {});
    }

    @Override
    public StructuredModelResponse generate(
        StructuredModelRequest request, Consumer<StructuredModelRawCapture> rawObserver) {
      calls++;
      requests.add(request);
      Step step = steps.pollFirst();
      if (step == null) {
        PreparedOntologyUseRequest prepared = dynamic.get(request.taskId());
        ObjectNode response;
        if (prepared != null) {
          response = overrides.getOrDefault(request.taskId(), OntologyUseP06Fixture.validResponse(prepared)).deepCopy();
        } else if (actualSnapshots.containsKey(request.taskId())) {
          response = actualSnapshots.get(request.taskId()).response().toJson();
        } else if (fixture != null && manifest != null) {
          UseTaskManifest.Task task = manifest.task(request.taskId());
          PreparedUse packet =
              new PreparedUse(
                  task,
                  (ObjectNode) CODEC.parseCanonical(request.untrustedInputJson()),
                  fixture.materials().sourceMap(),
                  fixture.materials().organizationReceipt());
          prepared =
              new PreparedOntologyUseRequest(
                  packet,
                  request,
                  "a".repeat(64),
                  CODEC.parseCanonical(request.outputJsonSchema()),
                  JSON.objectNode(),
                  actualIdentity());
          response = OntologyUseP06Fixture.validResponse(prepared);
        } else {
          throw new AssertionError("unexpected provider task: " + request.taskId());
        }
        for (String field : removeFields) {
          String[] parts = field.split("\u0000", 2);
          if (parts[0].equals(request.taskId())) response.remove(parts[1]);
        }
        step = responseStep(response);
      }
      if (step.capture != null) rawObserver.accept(step.capture);
      if (step.failure != null) throw step.failure;
      ImmutableBytes response = CODEC.encodeCanonical(step.response);
      return new StructuredModelResponse(response, RUNTIME);
    }

    private static Step responseStep(ObjectNode response) {
      ImmutableBytes bytes = CODEC.encodeCanonical(Objects.requireNonNull(response, "response"));
      return new Step(response.deepCopy(), bytes, null, StructuredModelRawCapture.fromActual(bytes));
    }
  }
}
