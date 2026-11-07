package org.sourceanalysis.app.analysis.interpretation.ontology;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.sourceanalysis.app.adapter.provider.StructuredModelProviderFailure;
import org.sourceanalysis.app.analysis.interpretation.ModelRuntimeIdentityV1;
import org.sourceanalysis.app.runtime.modeljob.PrivateModelJobResultStore;

class OntologySingleEntryExecutorTest {
  @TempDir Path journal;

  @Test
  void executesEachPreparedRequestExactlyOnceAndReturnsCompleteOutcomes() {
    OntologyT08T09Fixture.ScriptedCommand command = new OntologyT08T09Fixture.ScriptedCommand();
    command
        .response(OntologyT08T09Fixture.response("S1", "use-S1", "E1", "Order"))
        .response(OntologyT08T09Fixture.response("S2", "use-S2", "E1", "Order"));
    var config =
        OntologyT08T09Fixture.fullConfig(
            journal, command, OntologyT08T09Fixture.runId("exec-one"), null);

    var result =
        new OntologyTaskExecutor(config)
            .execute(
                List.of(
                    OntologyT08T09Fixture.single("S1", "E1", "Order"),
                    OntologyT08T09Fixture.single("S2", "E1", "Order")),
                "ontologySingleEntry");

    assertThat(command.calls()).isEqualTo(2);
    assertThat(result.executionComplete()).isTrue();
    assertThat(result.outcomes())
        .extracting(OntologyJobOutcome::taskRef)
        .containsExactlyInAnyOrder("S1", "S2");
    assertThat(result.outcomes())
        .allSatisfy(
            outcome -> {
              assertThat(outcome.status()).hasToString("SUCCEEDED");
              assertThat(outcome.contractComplete()).isTrue();
              assertThat(outcome.toJson()).isNotNull();
            });
    assertThat(result.toJson()).isNotNull();
  }

  @Test
  void localProviderFailureBecomesOneOutcomeAndDoesNotStopOtherTasks() {
    OntologyT08T09Fixture.ScriptedCommand command = new OntologyT08T09Fixture.ScriptedCommand();
    command
        .failure(new StructuredModelProviderFailure("RESPONSE_BUDGET_EXCEEDED", true, true))
        .response(OntologyT08T09Fixture.response("S2", "use-S2", "E1", "Order"));
    var config =
        OntologyT08T09Fixture.fullConfig(
            journal, command, OntologyT08T09Fixture.runId("local-failure"), null);

    var result =
        new OntologyTaskExecutor(config)
            .execute(
                List.of(
                    OntologyT08T09Fixture.single("S1", "E1", "Order"),
                    OntologyT08T09Fixture.single("S2", "E1", "Order")),
                "ontologySingleEntry");

    assertThat(command.calls()).isEqualTo(2);
    assertThat(result.executionComplete()).isTrue();
    assertThat(result.outcomes())
        .anySatisfy(
            outcome -> {
              assertThat(outcome.taskRef()).isEqualTo("S1");
              assertThat(outcome.status()).hasToString("PROVIDER_FAILED");
              assertThat(outcome.contractComplete()).isFalse();
            });
    assertThat(result.outcomes())
        .anySatisfy(
            outcome -> {
              assertThat(outcome.taskRef()).isEqualTo("S2");
              assertThat(outcome.status()).hasToString("SUCCEEDED");
            });
  }

  @Test
  void invalidContractIsLocalAndTheRemainingRequestStillRuns() {
    var invalid = OntologyT08T09Fixture.response("S1", "use-S1", "E1", "Order");
    invalid.remove("scopeAssessment");
    OntologyT08T09Fixture.ScriptedCommand command = new OntologyT08T09Fixture.ScriptedCommand();
    command
        .response(invalid)
        .response(OntologyT08T09Fixture.response("S2", "use-S2", "E1", "Order"));
    var config =
        OntologyT08T09Fixture.fullConfig(
            journal, command, OntologyT08T09Fixture.runId("invalid-contract"), null);

    var result =
        new OntologyTaskExecutor(config)
            .execute(
                List.of(
                    OntologyT08T09Fixture.single("S1", "E1", "Order"),
                    OntologyT08T09Fixture.single("S2", "E1", "Order")),
                "ontologySingleEntry");

    assertThat(command.calls()).isEqualTo(2);
    assertThat(result.outcomes())
        .anySatisfy(
            outcome -> {
              assertThat(outcome.taskRef()).isEqualTo("S1");
              assertThat(outcome.status()).hasToString("INVALID_CONTRACT");
              assertThat(outcome.contractComplete()).isFalse();
            });
    assertThat(result.outcomes())
        .anySatisfy(
            outcome -> {
              assertThat(outcome.taskRef()).isEqualTo("S2");
              assertThat(outcome.status()).hasToString("SUCCEEDED");
            });
  }

  @Test
  void sharedAuthenticationFailureStopsNewDispatches() {
    OntologyT08T09Fixture.ScriptedCommand command = new OntologyT08T09Fixture.ScriptedCommand();
    command.failure(new StructuredModelProviderFailure("AUTHENTICATION_FAILED", false, false));
    var config =
        OntologyT08T09Fixture.fullConfig(
            journal, command, OntologyT08T09Fixture.runId("shared-failure"), null);

    assertThatThrownBy(
            () ->
                new OntologyTaskExecutor(config)
                    .execute(
                        List.of(
                            OntologyT08T09Fixture.single("S1", "E1", "Order"),
                            OntologyT08T09Fixture.single("S2", "E1", "Order")),
                        "ontologySingleEntry"))
        .isInstanceOf(RuntimeException.class);
    assertThat(command.calls()).isEqualTo(1);
  }

  @Test
  void runtimeIdentityMismatchIsFatalBeforeTheResultIsAccepted() {
    OntologyT08T09Fixture.ScriptedCommand command = new OntologyT08T09Fixture.ScriptedCommand();
    command.response(OntologyT08T09Fixture.response("S1", "use-S1", "E1", "Order"));
    ModelRuntimeIdentityV1 wrongIdentity =
        new ModelRuntimeIdentityV1("codex_subscription", "different-model", "medium", "read-only");
    var config =
        OntologyT08T09Fixture.fullConfig(
            journal,
            command,
            OntologyT08T09Fixture.runId("identity-mismatch"),
            null,
            wrongIdentity,
            OntologyT08T09Fixture.ONTOLOGY_PROFILE);

    assertThatThrownBy(
            () ->
                new OntologyTaskExecutor(config)
                    .execute(
                        List.of(OntologyT08T09Fixture.single("S1", "E1", "Order")),
                        "ontologySingleEntry"))
        .isInstanceOf(RuntimeException.class);
    assertThat(command.calls()).isEqualTo(1);
  }

  @Test
  void completedBatchCanBeReusedExactlyButChangedInputMustInvokeTheProvider() {
    OntologyT08T09Fixture.ScriptedCommand firstCommand =
        new OntologyT08T09Fixture.ScriptedCommand();
    firstCommand.response(OntologyT08T09Fixture.response("S1", "use-S1", "E1", "Order"));
    var firstRun = OntologyT08T09Fixture.runId("reuse-source");
    new OntologyTaskExecutor(
            OntologyT08T09Fixture.fullConfig(journal, firstCommand, firstRun, null))
        .execute(List.of(OntologyT08T09Fixture.single("S1", "E1", "Order")), "ontologySingleEntry");

    OntologyT08T09Fixture.ScriptedCommand reuseCommand =
        new OntologyT08T09Fixture.ScriptedCommand();
    var reused =
        new OntologyTaskExecutor(
                OntologyT08T09Fixture.fullConfig(
                    journal, reuseCommand, OntologyT08T09Fixture.runId("reuse-target"), firstRun))
            .execute(
                List.of(OntologyT08T09Fixture.single("S1", "E1", "Order")), "ontologySingleEntry");

    assertThat(reuseCommand.calls()).isZero();
    assertThat(reused.outcomes())
        .singleElement()
        .satisfies(
            outcome -> {
              assertThat(outcome.status()).hasToString("REUSED");
              assertThat(outcome.contractComplete()).isTrue();
            });

    OntologyT08T09Fixture.ScriptedCommand changedCommand =
        new OntologyT08T09Fixture.ScriptedCommand();
    changedCommand.response(OntologyT08T09Fixture.response("S1", "use-S1", "E1", "Changed input"));
    var changed = OntologyT08T09Fixture.single("S1", "E1", "Changed input");
    var changedResult =
        new OntologyTaskExecutor(
                OntologyT08T09Fixture.fullConfig(
                    journal,
                    changedCommand,
                    OntologyT08T09Fixture.runId("changed-input"),
                    firstRun))
            .execute(List.of(changed), "ontologySingleEntry");

    assertThat(changedCommand.calls()).isEqualTo(1);
    assertThat(changedResult.outcomes())
        .singleElement()
        .extracting(OntologyJobOutcome::status)
        .hasToString("SUCCEEDED");
  }

  @Test
  void aStartedJobCannotBeReplayed() {
    String taskRef = "prior-started";
    var runId = OntologyT08T09Fixture.runId("prior-started");
    var store = new PrivateModelJobResultStore(journal, runId, "ontology-single-entry");
    var identity =
        OntologyT03T04T05Fixture.object().put("taskRef", taskRef).put("status", "STARTED");
    store.writeOntologyStarted(taskRef, identity);
    store.writeOntologyStarted(OntologyT08T09Fixture.sha256(taskRef), identity);

    OntologyT08T09Fixture.ScriptedCommand command = new OntologyT08T09Fixture.ScriptedCommand();
    var config = OntologyT08T09Fixture.fullConfig(journal, command, runId, null);

    assertThatThrownBy(
            () ->
                new OntologyTaskExecutor(config)
                    .execute(
                        List.of(OntologyT08T09Fixture.single(taskRef, "E1", "Order")),
                        "ontologySingleEntry"))
        .isInstanceOf(RuntimeException.class);
    assertThat(command.calls()).isZero();
  }
}
