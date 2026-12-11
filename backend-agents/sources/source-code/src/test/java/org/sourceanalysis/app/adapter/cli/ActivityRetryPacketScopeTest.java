package org.sourceanalysis.app.adapter.cli;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.sourceanalysis.app.adapter.provider.StructuredModelRequest;
import org.sourceanalysis.app.analysis.interpretation.activity.ActivityEntryCoverage;
import org.sourceanalysis.app.analysis.interpretation.activity.ActivityExplanationResult;
import org.sourceanalysis.app.analysis.interpretation.activity.ActivityPacketCompletion;
import org.sourceanalysis.app.analysis.interpretation.activity.ReviewedActivity;
import org.sourceanalysis.app.analysis.material.CodeReadingMaterialSet;
import org.sourceanalysis.app.artifact.AnalysisRunId;
import org.sourceanalysis.app.artifact.CanonicalJsonCodec;
import org.sourceanalysis.app.artifact.ImmutableBytes;
import org.sourceanalysis.app.runtime.modeljob.PrivateModelJobResultStore;

class ActivityRetryPacketScopeTest {

  @Test
  void bindsTheContinuedSliceToItsActualPlanAndRun() {
    var codec = new CanonicalJsonCodec();
    String owner = "analysis-run:" + "a".repeat(64);
    var current = JsonNodeFactory.instance.objectNode().put("packetId", "packet");
    current.putArray("finalSliceKeys").add("current-slice");
    var prepared = JsonNodeFactory.instance.objectNode().put("target", "SLICE")
        .put("sliceKey", "current-slice").put("sliceJobKey", "b".repeat(64))
        .put("continuationPlanSha256", SourceAnalysisExecution.sha256(codec.encodeCanonical(current).copyToByteArray()));
    prepared.putObject("intent").put("packetId", "packet");
    String preparedSha = SourceAnalysisExecution.sha256(codec.encodeCanonical(prepared).copyToByteArray());
    var proof = JsonNodeFactory.instance.objectNode().put("destinationRun", owner);
    proof.set("preparation", prepared);
    proof.set("plan", current);
    assertThat(SourceAnalysisExecution.verifyContinuedSlicePlan(codec, proof, owner, preparedSha, "packet", "current-slice"))
        .isEqualTo(current);
    assertThatThrownBy(() -> SourceAnalysisExecution.verifyContinuedSlicePlan(
        codec, proof, owner, preparedSha, "packet", "old-slice"))
        .hasMessage("ACTIVITY_CONTINUATION_SLICE_PROOF_MISMATCH");
    ((ObjectNode) proof.path("plan")).put("packetId", "other-packet");
    assertThatThrownBy(() -> SourceAnalysisExecution.verifyContinuedSlicePlan(
        codec, proof, owner, preparedSha, "packet", "current-slice"))
        .hasMessage("ACTIVITY_CONTINUATION_SLICE_PROOF_MISMATCH");
  }

  @Test
  void continuationBindsOneDispatchPerOriginalRoleDespiteConfigurationAliases() {
    var codec = new CanonicalJsonCodec();
    var receipt = JsonNodeFactory.instance.objectNode().put("target", "NEXT_SELECTION")
        .put("cohortId", "cohort").put("materialBasisSha256", "basis").put("providerTier", "fast");
    receipt.putObject("intent").put("target", "NEXT_SELECTION").put("originalRun", "original")
        .put("packetId", "packet").put("planJobKey", "first-plan").put("originalConfiguration", "/old/one.json");
    String key = SourceAnalysisExecution.activityContinuationBindingKey(codec, receipt, "first");
    var alternate = receipt.deepCopy().put("providerTier", "default");
    ((ObjectNode) alternate.path("intent")).put("originalConfiguration", "/old/./one.json");
    assertThat(SourceAnalysisExecution.activityContinuationBindingKey(codec, alternate, "second")).isEqualTo(key);
    ((ObjectNode) alternate.path("intent")).put("planJobKey", "other-plan");
    assertThat(SourceAnalysisExecution.activityContinuationBindingKey(codec, alternate, "second")).isNotEqualTo(key);
  }

  @Test
  void packingPolicyCannotCreateASecondDispatchForTheSameSelectionPosition() {
    var codec = new CanonicalJsonCodec();
    var receipt = JsonNodeFactory.instance.objectNode().put("target", "NEXT_SELECTION")
        .put("materialBasisSha256", "basis");
    var intent = receipt.putObject("intent").put("target", "NEXT_SELECTION");
    intent.putObject("priorSelection").put("run", "prior").put("preparedSha256", "prior-digest");
    String sourceOrder = SourceAnalysisExecution.activityContinuationBindingKey(codec, receipt, "first");
    intent.put("bodyOrder", "REQUESTED_MISSING_FIRST");
    assertThat(SourceAnalysisExecution.activityContinuationBindingKey(codec, receipt, "second")).isEqualTo(sourceOrder);
  }

  @Test
  void oversizedScopeIntentUsesOneBindingForTheExactGenesisOnly() {
    var codec = new CanonicalJsonCodec();
    var receipt = JsonNodeFactory.instance.objectNode().put("target", "NEXT_SELECTION")
        .put("materialBasisSha256", "basis");
    var intent = receipt.putObject("intent").put("target", "NEXT_SELECTION")
        .put("originalConfiguration", "/frozen/config.json");
    assertThat(SourceAnalysisExecution.activityCapacityRepartitionSlice(intent)).isNull();
    String regular = SourceAnalysisExecution.activityContinuationBindingKey(codec, receipt, "ordinary");
    intent.put("repartitionSliceKey", "oversized-scope");
    assertThat(SourceAnalysisExecution.activityCapacityRepartitionSlice(intent)).isEqualTo("oversized-scope");
    String scoped = SourceAnalysisExecution.activityContinuationBindingKey(codec, receipt, "scoped");
    assertThat(scoped).isNotEqualTo(regular);
    intent.put("originalConfiguration", "/frozen/./config.json");
    assertThat(SourceAnalysisExecution.activityContinuationBindingKey(codec, receipt, "alternate")).isEqualTo(scoped);
    for (String incompatible : List.of("priorSelection", "failedSelectionReservationId", "bodyOrder")) {
      intent.put(incompatible, "another purpose");
      assertThatThrownBy(() -> SourceAnalysisExecution.activityCapacityRepartitionSlice(intent))
          .hasMessage("ACTIVITY_CONTINUATION_CAPACITY_REPARTITION_INTENT_INVALID");
      intent.remove(incompatible);
    }
  }

  @Test
  void exactFailedSelectionProofRequiresInvalidTerminalRawAndRepairedEntryMap(@TempDir Path journal) {
    var codec = new CanonicalJsonCodec();
    var store = new PrivateModelJobResultStore(journal, AnalysisRunId.parse("analysis-run:" + "a".repeat(64)),
        "activity");
    String packet = "packet:entry-map-fixture";
    String oldJob = "b".repeat(64);
    String unsettledJob = "c".repeat(64);
    String stage = "READING_selection_1";
    var previous = selectionRequest(codec, "activity-reading:" + packet + ":selection:1:attempt-1",
        "{\"entryKeys\":[\"E1\"]}");
    String nextTask = "activity-reading:" + packet + ":continuation-selection:1:attempt-1";
    var next = selectionRequest(codec, nextTask, """
        {"entryKeys":["E1"],"entries":[{"key":"E1","methodRef":"M1"}],"completeUnits":[{"ref":"M1"}]}
        """);
    var bad = selectionRequest(codec, nextTask, """
        {"entryKeys":["E1"],"entries":[{"key":"E1","methodRef":"M2"}],"completeUnits":[{"ref":"M1"}]}
        """);
    var raw = codec.canonicalizeStrictJson(selectionBytes("{\"slices\":[{\"entryKeys\":[]}]}"));
    var requestRecord = selectionAttempt("REQUEST", null).put("packetId", packet)
        .put("taskId", previous.taskId()).put("taskKind", previous.taskKind())
        .put("inputBase64", Base64.getEncoder().encodeToString(previous.untrustedInputJson().copyToByteArray()));
    for (String job : List.of(oldJob, unsettledJob)) {
      store.writeStageAttemptRecord(job, stage, 1, "request", requestRecord);
      store.writeStageAttemptRecord(job, stage, 1, "started", selectionAttempt("STARTED", null));
      store.writeStageAttemptRecord(job, stage, 1, "validation", selectionAttempt("INVALID", "RESPONSE_SCHEMA_INVALID"));
      store.writeStageAttemptRecord(job, stage, 1, "response", selectionAttempt("RESPONSE", null)
          .put("responseBase64", Base64.getEncoder().encodeToString(raw.copyToByteArray())));
    }
    store.writeStageAttemptRecord(oldJob, stage, 1, "outcome", selectionAttempt("FAILED", "RESPONSE_SCHEMA_INVALID"));
    var proof = SourceAnalysisExecution.verifyFailedActivitySelectionNative(codec, store, oldJob, packet, previous, next, raw);
    assertThat(proof.path("stage").asText()).isEqualTo(stage);
    assertThat(proof.path("reason").asText()).isEqualTo("RESPONSE_SCHEMA_INVALID");
    assertThat(SourceAnalysisExecution.verifyFailedActivitySelectionNative(codec, store, oldJob, packet, previous, next, raw))
        .isEqualTo(proof);
    assertThatThrownBy(() -> SourceAnalysisExecution.verifyFailedActivitySelectionNative(
        codec, store, unsettledJob, packet, previous, next, raw))
        .hasMessage("ACTIVITY_CONTINUATION_FAILED_SELECTION_NATIVE_MISMATCH");
    assertThatThrownBy(() -> SourceAnalysisExecution.verifyFailedActivitySelectionNative(
        codec, store, oldJob, packet, previous, bad, raw))
        .hasMessage("ACTIVITY_CONTINUATION_FAILED_SELECTION_MAPPING_NOT_REPAIRED");
    assertThatThrownBy(() -> SourceAnalysisExecution.verifyFailedActivitySelectionNative(
        codec, store, oldJob, "packet:other", previous, next, raw))
        .hasMessage("ACTIVITY_CONTINUATION_FAILED_SELECTION_NATIVE_MISMATCH");
    assertThatThrownBy(() -> SourceAnalysisExecution.verifyFailedActivitySelectionNative(
        codec, store, oldJob, packet, previous, next, selectionBytes("{\"slices\":[]}")))
        .hasMessage("ACTIVITY_CONTINUATION_FAILED_SELECTION_RAW_MISMATCH");
  }

  @Test
  void failedSelectionProofMayOnlyBindTheInitialContinuationAndDoesNotCreateAnotherDispatchKey() {
    var codec = new CanonicalJsonCodec();
    var receipt = JsonNodeFactory.instance.objectNode().put("target", "NEXT_SELECTION")
        .put("materialBasisSha256", "basis");
    var intent = receipt.putObject("intent").put("target", "NEXT_SELECTION");
    String key = SourceAnalysisExecution.activityContinuationBindingKey(codec, receipt, "old");
    assertThat(SourceAnalysisExecution.activityFailedSelectionReservation(intent)).isNull();
    intent.put("failedSelectionReservationId", "d".repeat(64));
    assertThat(SourceAnalysisExecution.activityFailedSelectionReservation(intent)).isEqualTo("d".repeat(64));
    assertThat(SourceAnalysisExecution.activityContinuationBindingKey(codec, receipt, "new")).isEqualTo(key);
    intent.putObject("priorSelection");
    assertThatThrownBy(() -> SourceAnalysisExecution.activityFailedSelectionReservation(intent))
        .hasMessage("ACTIVITY_CONTINUATION_FAILED_SELECTION_INTENT_INVALID");
    intent.remove("priorSelection");
    intent.put("target", "SLICE");
    assertThatThrownBy(() -> SourceAnalysisExecution.activityFailedSelectionReservation(intent))
        .hasMessage("ACTIVITY_CONTINUATION_FAILED_SELECTION_INTENT_INVALID");
  }

  private static StructuredModelRequest selectionRequest(CanonicalJsonCodec codec, String task, String input) {
    return new StructuredModelRequest(task, "ACTIVITY_READING_PLAN", "read the exact scope",
        codec.canonicalizeStrictJson(selectionBytes(input)), selectionBytes("{}"), 3_000);
  }

  private static ImmutableBytes selectionBytes(String json) {
    return ImmutableBytes.copyOf(json.getBytes(StandardCharsets.UTF_8));
  }

  private static ObjectNode selectionAttempt(String status, String reason) {
    var event = JsonNodeFactory.instance.objectNode().put("schemaVersion", "activity-reading-attempt-v1")
        .put("status", status).put("attemptOrdinal", 1);
    return reason == null ? event.putNull("reasonCode") : event.put("reasonCode", reason);
  }

  @Test
  void historicalSliceGuardRecognizesAnAttemptAtItsOriginalKey(@TempDir Path journal) {
    var store = new PrivateModelJobResultStore(journal, AnalysisRunId.parse("analysis-run:" + "a".repeat(64)),
        "activity");
    String oldKey = "b".repeat(64);
    var event = JsonNodeFactory.instance.objectNode().put("status", "STARTED");
    store.writeStageAttemptRecord(oldKey, "DRAFT", 1, "started", event);
    assertThat(SourceAnalysisExecution.hasHistoricalActivityStage(store, oldKey, "DRAFT", 2)).isFalse();
    store.writeStageAttemptRecord(oldKey, "DRAFT", 2, "outcome", event.put("status", "FAILED"));
    assertThat(SourceAnalysisExecution.hasHistoricalActivityStage(store, oldKey, "DRAFT", 2)).isTrue();
    assertThat(SourceAnalysisExecution.hasHistoricalActivityStage(store, "c".repeat(64), "DRAFT", 2)).isFalse();
  }

  @Test
  void routesExactActivityReviewRecoveryToTheConfiguredRuntime() {
    StringWriter errors = new StringWriter();
    int exit = SourceAnalysisCli.executeConfigured(new String[] {
        "--config", "/missing-activity-config.json", "execute-step", "--target",
        "flow-interpretation", "--material-run", "analysis-run:" + "a".repeat(64),
        "--technical-config", "/missing-technical-config.json", "--activity-review-resume",
        "/missing-activity-recovery.json"
    }, new PrintWriter(new StringWriter()), new PrintWriter(errors));

    assertThat(exit).isNotZero();
    assertThat(errors.toString()).contains("CONFIGURATION").doesNotContain("ARGUMENTS_INVALID");
  }

  @Test
  void routesExactContinuationOnlyForItsOwnStep05Binding() {
    String[] command = {
        "--config", "/missing-activity-continuation-config.json", "execute-step", "--target",
        "flow-interpretation", "--material-run", "analysis-run:" + "a".repeat(64),
        "--technical-config", "/missing-technical-config.json", "--activity-continuation",
        "/missing-continuation.json"
    };
    StringWriter errors = new StringWriter();
    assertThat(SourceAnalysisCli.executeConfigured(command, new PrintWriter(new StringWriter()),
        new PrintWriter(errors))).isNotZero();
    assertThat(errors.toString()).contains("CONFIGURATION").doesNotContain("ARGUMENTS_INVALID");

    String[] ambiguous = java.util.Arrays.copyOf(command, command.length + 2);
    ambiguous[command.length] = "--activity-review-resume";
    ambiguous[command.length + 1] = "/missing-review-resume.json";
    errors.getBuffer().setLength(0);
    assertThat(SourceAnalysisCli.executeConfigured(ambiguous, new PrintWriter(new StringWriter()),
        new PrintWriter(errors))).isNotZero();
    assertThat(errors.toString()).contains("ARGUMENTS_INVALID");
  }

  @Test
  void reopensPublicationOrderWithoutIgnoringAnyPacketDisposition() {
    var first = activity("activity:a", "packet:a", "entry:a", "First");
    var second = activity("activity:b", "packet:b", "entry:b", "Second");
    var alpha = new ActivityPacketCompletion("packet:a", List.of("entry:a"),
        ActivityPacketCompletion.Completion.COMPLETE, List.of("whole-packet"), List.of("whole-packet"), List.of());
    var beta = new ActivityPacketCompletion("packet:b", List.of("entry:b"),
        ActivityPacketCompletion.Completion.COMPLETE, List.of("whole-packet"), List.of("whole-packet"), List.of());
    var expected = new ActivityExplanationResult(List.of(second, first), List.of(), List.of(), List.of(beta, alpha), null);
    var published = new ActivityExplanationResult(List.of(first, second), List.of(), List.of(), List.of(alpha, beta), null);
    var drift = new ActivityPacketCompletion("packet:b", List.of("entry:b"),
        ActivityPacketCompletion.Completion.INCOMPLETE, List.of("whole-packet"), List.of(),
        List.of(new ActivityPacketCompletion.IncompleteScope("whole-packet", List.of("entry:b"), "FIXTURE_GAP")));

    assertThat(SourceAnalysisExecution.samePublishedActivities(expected, published)).isTrue();
    assertThat(SourceAnalysisExecution.samePublishedActivities(expected,
        new ActivityExplanationResult(List.of(first, second), List.of(), List.of(), List.of(alpha, drift), null))).isFalse();
    var changed = activity("activity:b", "packet:b", "entry:b", "Changed");
    assertThat(SourceAnalysisExecution.samePublishedActivities(expected,
        new ActivityExplanationResult(List.of(first, changed), List.of(), List.of(), List.of(alpha, beta), null))).isFalse();
  }

  @Test
  void selectsFailedPacketsWithoutTreatingSampleOmissionsAsFailures() {
    List<CodeReadingMaterialSet.EntryCoverage> materialCoverage =
        List.of(
            entry("entry:failed", "packet:failed"),
            entry("entry:sample-omitted", "packet:omitted"),
            entry("entry:complete", "packet:complete"));
    List<ActivityEntryCoverage> activityCoverage =
        List.of(
            new ActivityEntryCoverage(
                "entry:failed", "NOT_ANALYZED", List.of(), "MODEL_PROVIDER_TIMEOUT"),
            new ActivityEntryCoverage(
                "entry:sample-omitted",
                "NOT_ANALYZED",
                List.of(),
                "NOT_SELECTED_FOR_ACTIVITY_BATCH"),
            new ActivityEntryCoverage(
                "entry:complete", "ANALYZED", List.of("activity:complete"), null));

    assertThat(SourceAnalysisExecution.retryablePacketIds(materialCoverage, activityCoverage))
        .containsExactly("packet:failed");
  }

  @Test
  void retriesIncompletePacketCompletionEvenWhenEntryCoverageHasNoRetryReason() {
    List<CodeReadingMaterialSet.EntryCoverage> materialCoverage =
        List.of(
            entry("entry:incomplete", "packet:incomplete"),
            entry("entry:complete", "packet:complete"));
    List<ActivityEntryCoverage> activityCoverage =
        List.of(
            new ActivityEntryCoverage(
                "entry:incomplete", "ANALYZED_WITH_GAPS", List.of("activity:incomplete"), null),
            new ActivityEntryCoverage(
                "entry:complete", "ANALYZED", List.of("activity:complete"), null));
    List<ActivityPacketCompletion> packetCompletion =
        List.of(
            new ActivityPacketCompletion(
                "packet:incomplete",
                List.of("entry:incomplete"),
                ActivityPacketCompletion.Completion.INCOMPLETE,
                List.of("slice:complete", "slice:missing"),
                List.of("slice:complete"),
                List.of(
                    new ActivityPacketCompletion.IncompleteScope(
                        "slice:missing",
                        List.of("entry:incomplete"),
                        "ACTIVITY_READING_INCOMPLETE"))),
            new ActivityPacketCompletion(
                "packet:complete",
                List.of("entry:complete"),
                ActivityPacketCompletion.Completion.COMPLETE,
                List.of("whole-packet"),
                List.of("whole-packet"),
                List.of()));

    assertThat(
            SourceAnalysisExecution.retryablePacketIds(
                materialCoverage, activityCoverage, packetCompletion))
        .containsExactly("packet:incomplete");
  }

  @Test
  void mixedBatchMayRetryUnselectedFailureOnlyWhenItHasNoCompletedSlice() {
    ActivityPacketCompletion newlyCompleted = completion("packet:new", "entry:new", "slice:new");
    ActivityPacketCompletion untouchedFailure =
        undeterminedCompletion(
            "packet:untouched", "entry:untouched", "ACTIVITY_READING_UNIT_UNKNOWN");
    ActivityPacketCompletion partialFailure =
        incompleteCompletion("packet:partial", "entry:partial", "slice:missing");
    List<ActivityPacketCompletion> saved =
        List.of(newlyCompleted, untouchedFailure, partialFailure);
    ActivityExplanationResult source =
        result(
            List.of(activity("activity:partial", "packet:partial", "entry:partial", "Prior")),
            List.of(
                new ActivityEntryCoverage("entry:new", "ANALYZED", List.of("activity:new"), null),
                new ActivityEntryCoverage("entry:untouched", "NOT_ANALYZED", List.of(), "READING"),
                new ActivityEntryCoverage(
                    "entry:partial", "ANALYZED_WITH_GAPS", List.of("activity:partial"), null)),
            saved);

    assertThatCode(
            () ->
                SourceAnalysisExecution.requireMixedOnlineRetryScope(
                    java.util.Set.of("packet:untouched"), java.util.Set.of("packet:new"), source))
        .doesNotThrowAnyException();
    assertThatThrownBy(
            () ->
                SourceAnalysisExecution.requireMixedOnlineRetryScope(
                    java.util.Set.of("packet:partial"), java.util.Set.of("packet:new"), source))
        .hasMessageContaining("ACTIVITY_MIXED_ONLINE_REUSE_UNSUPPORTED");
    assertThatThrownBy(
            () ->
                SourceAnalysisExecution.requireMixedOnlineRetryScope(
                    java.util.Set.of("packet:new"), java.util.Set.of("packet:new"), source))
        .hasMessageContaining("ACTIVITY_MIXED_ONLINE_REUSE_UNSUPPORTED");
  }

  @Test
  void carriedBatchAuditComparesTopLevelRecordsByIdentityNotPublicationOrder() {
    List<CodeReadingMaterialSet.EntryCoverage> source =
        List.of(
            entry("entry:changed", "packet:changed"),
            entry("entry:kept-a", "packet:kept-a"),
            entry("entry:kept-b", "packet:kept-b"));
    ReviewedActivity keptA = activity("activity:kept-a", "packet:kept-a", "entry:kept-a", "A");
    ReviewedActivity keptB = activity("activity:kept-b", "packet:kept-b", "entry:kept-b", "B");
    ActivityEntryCoverage keptACoverage =
        new ActivityEntryCoverage("entry:kept-a", "ANALYZED", List.of("activity:kept-a"), null);
    ActivityEntryCoverage keptBCoverage =
        new ActivityEntryCoverage("entry:kept-b", "ANALYZED", List.of("activity:kept-b"), null);
    ActivityExplanationResult origin =
        result(
            List.of(keptB, keptA),
            List.of(
                keptBCoverage,
                new ActivityEntryCoverage("entry:changed", "NOT_ANALYZED", List.of(), "OLD"),
                keptACoverage),
            List.of());
    ActivityExplanationResult selected =
        result(
            List.of(keptA, keptB),
            List.of(
                keptACoverage,
                keptBCoverage,
                new ActivityEntryCoverage("entry:changed", "NOT_ANALYZED", List.of(), "NEW")),
            List.of());

    assertThatCode(
            () ->
                SourceAnalysisExecution.requireUnchangedCarriedActivities(
                    source, selected, origin, java.util.Set.of("packet:changed")))
        .doesNotThrowAnyException();
    ActivityExplanationResult altered =
        result(
            List.of(activity("activity:kept-a", "packet:kept-a", "entry:kept-a", "ALTERED"), keptB),
            selected.coverage(),
            List.of());
    assertThatThrownBy(
            () ->
                SourceAnalysisExecution.requireUnchangedCarriedActivities(
                    source, altered, origin, java.util.Set.of("packet:changed")))
        .hasMessageContaining("ACTIVITY_BATCH_RESULT_ADOPTION_INVALID");
  }

  @Test
  void targetedRetryKeepsOtherIncompletePartialAndCompletePacketsUntouched() {
    List<CodeReadingMaterialSet.EntryCoverage> materialCoverage =
        List.of(
            entry("entry:f1", "packet:f1"),
            entry("entry:f2", "packet:f2"),
            entry("entry:complete", "packet:complete"));
    ActivityPacketCompletion newF1Completion =
        completion("packet:f1", "entry:f1", "slice:f1-retry");
    ActivityPacketCompletion oldF1Completion =
        incompleteCompletion("packet:f1", "entry:f1", "slice:f1-old-gap");
    ActivityPacketCompletion oldF2Completion =
        incompleteCompletion("packet:f2", "entry:f2", "slice:f2-gap");
    ActivityPacketCompletion oldCompleteCompletion =
        completion("packet:complete", "entry:complete", "whole-packet");
    ActivityPacketCompletion newF2Completion =
        undeterminedCompletion("packet:f2", "entry:f2", "NOT_SELECTED_FOR_ACTIVITY_BATCH");
    ActivityPacketCompletion newCompleteCompletion =
        undeterminedCompletion(
            "packet:complete", "entry:complete", "NOT_SELECTED_FOR_ACTIVITY_BATCH");

    ReviewedActivity oldF2Partial =
        activity("activity:f2-prior-slice", "packet:f2", "entry:f2", "F2 successful slice body");
    ReviewedActivity oldComplete =
        activity("activity:complete-prior", "packet:complete", "entry:complete", "complete body");
    ReviewedActivity newF1 =
        activity("activity:f1-retried", "packet:f1", "entry:f1", "F1 retried body");
    ActivityEntryCoverage newF1Coverage =
        new ActivityEntryCoverage("entry:f1", "ANALYZED", List.of("activity:f1-retried"), null);
    ActivityEntryCoverage oldF1Coverage =
        new ActivityEntryCoverage("entry:f1", "NOT_ANALYZED", List.of(), "MODEL_PROVIDER_TIMEOUT");
    ActivityEntryCoverage newF2Coverage =
        new ActivityEntryCoverage(
            "entry:f2", "NOT_ANALYZED", List.of(), "NOT_SELECTED_FOR_ACTIVITY_BATCH");
    ActivityEntryCoverage oldF2Coverage =
        new ActivityEntryCoverage(
            "entry:f2",
            "ANALYZED_WITH_GAPS",
            List.of("activity:f2-prior-slice"),
            "ACTIVITY_READING_INCOMPLETE");
    ActivityEntryCoverage newCompleteCoverage =
        new ActivityEntryCoverage(
            "entry:complete", "NOT_ANALYZED", List.of(), "NOT_SELECTED_FOR_ACTIVITY_BATCH");
    ActivityEntryCoverage oldCompleteCoverage =
        new ActivityEntryCoverage(
            "entry:complete", "ANALYZED", List.of("activity:complete-prior"), null);

    ActivityExplanationResult executed =
        result(
            List.of(newF1),
            List.of(newF1Coverage, newF2Coverage, newCompleteCoverage),
            List.of(newF1Completion, newF2Completion, newCompleteCompletion));
    ActivityExplanationResult reusable =
        result(
            List.of(oldF2Partial, oldComplete),
            List.of(oldF1Coverage, oldF2Coverage, oldCompleteCoverage),
            List.of(oldF1Completion, oldF2Completion, oldCompleteCompletion));
    assertThat(
            SourceAnalysisExecution.retryablePacketIds(
                materialCoverage, reusable.coverage(), reusable.packetCompletion().orElseThrow()))
        .containsExactly("packet:f1", "packet:f2");

    ActivityExplanationResult carried =
        SourceAnalysisExecution.carryForwardCompletePackets(
            materialCoverage, executed, reusable, java.util.Set.of("packet:f1"));

    assertThat(executed.reviewedActivities())
        .extracting(ReviewedActivity::materialId)
        .containsExactly("packet:f1");
    assertThat(carried.reviewedActivities())
        .extracting(ReviewedActivity::activityId)
        .containsExactly(
            "activity:complete-prior", "activity:f1-retried", "activity:f2-prior-slice");
    assertThat(carried.reviewedActivities())
        .extracting(ReviewedActivity::activitySteps)
        .containsExactly(
            List.of("complete body"),
            List.of("F1 retried body"),
            List.of("F2 successful slice body"));
    assertThat(carried.coverage())
        .containsExactly(newF1Coverage, oldF2Coverage, oldCompleteCoverage);
    assertThat(carried.packetCompletion().orElseThrow())
        .containsExactly(newF1Completion, oldF2Completion, oldCompleteCompletion);
    assertThat(carried.packetCompletion().orElseThrow().get(1).completion())
        .isEqualTo(ActivityPacketCompletion.Completion.INCOMPLETE);
    assertThat(carried.packetCompletion().orElseThrow().get(1).completedSliceKeys())
        .containsExactly("slice:complete");
    assertThat(carried.packetCompletion().orElseThrow().get(1).incompleteScopes())
        .singleElement()
        .satisfies(scope -> assertThat(scope.sliceKey()).isEqualTo("slice:f2-gap"));
  }

  @Test
  void retryingOneEntrySelectsEveryPacketThatSharesIt() {
    List<CodeReadingMaterialSet.EntryCoverage> materialCoverage =
        List.of(
            new CodeReadingMaterialSet.EntryCoverage(
                "entry:shared",
                List.of("packet:first", "packet:second"),
                CodeReadingMaterialSet.CoverageStatus.COLLECTED,
                List.of()));
    List<ActivityEntryCoverage> activityCoverage =
        List.of(
            new ActivityEntryCoverage(
                "entry:shared", "ANALYZED_WITH_GAPS", List.of("activity:shared"), null));
    List<ActivityPacketCompletion> packetCompletion =
        List.of(
            incompleteCompletion("packet:first", "entry:shared", "slice:missing"),
            completion("packet:second", "entry:shared", "whole-packet"));

    assertThat(
            SourceAnalysisExecution.retryablePacketIds(
                materialCoverage, activityCoverage, packetCompletion))
        .containsExactly("packet:first", "packet:second");
  }

  @Test
  void sampleCanSelectTwoExactPacketsSoTheSecondBatchReusesTheFirstSample() {
    assertThat(SourceAnalysisExecution.selectedInitialPackets("packet:first,packet:second"))
        .containsExactly("packet:first", "packet:second");
    assertThatThrownBy(() -> SourceAnalysisExecution.selectedInitialPackets("packet:first,"))
        .hasMessageContaining("ACTIVITY_PACKET_SELECTION_INVALID");
  }

  @Test
  void attachesSavedPacketFailureWithoutInventingAStageForAnUpstreamGap() {
    ObjectNode saved =
        JsonNodeFactory.instance
            .objectNode()
            .put("materialId", "packet:failed")
            .put("stageKey", "REVIEW")
            .put("attemptsUsed", 3)
            .put("maxAttempts", 3);
    ObjectNode failed = JsonNodeFactory.instance.objectNode();
    SourceAnalysisExecution.appendActivityFailureDetails(
        failed, List.of("packet:failed"), Map.of("packet:failed", saved));
    assertThat(failed.path("packetFailures").size()).isEqualTo(1);
    assertThat(failed.path("packetFailures").get(0).path("stageKey").asText()).isEqualTo("REVIEW");
    assertThat(failed.path("packetFailures").get(0).path("attemptsUsed").asInt()).isEqualTo(3);

    ObjectNode navigationGap = JsonNodeFactory.instance.objectNode();
    SourceAnalysisExecution.appendActivityFailureDetails(
        navigationGap, List.of(), Map.of("packet:failed", saved));
    assertThat(navigationGap.path("packetFailures")).isEmpty();
  }

  @Test
  void limitedButCollectedSourceStillCountsWhenDecidingWhetherModelBatchFailed() {
    List<CodeReadingMaterialSet.EntryCoverage> source =
        List.of(
            new CodeReadingMaterialSet.EntryCoverage(
                "entry:limited",
                List.of("packet:limited"),
                CodeReadingMaterialSet.CoverageStatus.COLLECTED_WITH_LIMITATIONS,
                List.of("JDT_CALL_BOUNDARY")),
            new CodeReadingMaterialSet.EntryCoverage(
                "entry:upstream-gap",
                List.of(),
                CodeReadingMaterialSet.CoverageStatus.NOT_COLLECTED,
                List.of("JDT_NAVIGATION_TIMEOUT")));
    ActivityEntryCoverage upstreamGap =
        new ActivityEntryCoverage(
            "entry:upstream-gap", "NOT_ANALYZED", List.of(), "JDT_NAVIGATION_TIMEOUT");

    assertThat(
            SourceAnalysisExecution.step05ActivityBatchComplete(
                source,
                List.of(
                    new ActivityEntryCoverage(
                        "entry:limited", "NOT_ANALYZED", List.of(), "MODEL_PROVIDER_TIMEOUT"),
                    upstreamGap)))
        .isFalse();
    assertThat(
            SourceAnalysisExecution.step05ActivityBatchComplete(
                source,
                List.of(
                    new ActivityEntryCoverage(
                        "entry:limited", "ANALYZED_WITH_GAPS", List.of("activity:limited"), null),
                    upstreamGap)))
        .isTrue();
  }

  @Test
  void sampleCliKeepsUnselectedEntriesInCoverageWithoutPrintingEachOne() {
    List<ActivityEntryCoverage> coverage =
        List.of(
            new ActivityEntryCoverage(
                "entry:unselected", "NOT_ANALYZED", List.of(), "NOT_SELECTED_FOR_ACTIVITY_BATCH"),
            new ActivityEntryCoverage(
                "entry:failed", "NOT_ANALYZED", List.of(), "ACTIVITY_READING_INCOMPLETE"),
            new ActivityEntryCoverage(
                "entry:upstream-gap", "NOT_ANALYZED", List.of(), "JDT_NAVIGATION_TIMEOUT"));

    assertThat(SourceAnalysisExecution.reportableUnprocessedEntries(coverage))
        .extracting(ActivityEntryCoverage::entryId)
        .containsExactly("entry:failed", "entry:upstream-gap");
  }

  private static CodeReadingMaterialSet.EntryCoverage entry(String entryId, String packetId) {
    return new CodeReadingMaterialSet.EntryCoverage(
        entryId, List.of(packetId), CodeReadingMaterialSet.CoverageStatus.COLLECTED, List.of());
  }

  private static ActivityExplanationResult result(
      List<ReviewedActivity> activities,
      List<ActivityEntryCoverage> coverage,
      List<ActivityPacketCompletion> packetCompletion) {
    return new ActivityExplanationResult(activities, coverage, List.of(), packetCompletion, null);
  }

  private static ReviewedActivity activity(
      String activityId, String packetId, String entryId, String body) {
    return new ReviewedActivity(
        activityId,
        packetId,
        List.of(entryId),
        "Name " + body,
        "Purpose " + body,
        List.of(),
        List.of(),
        List.of(),
        List.of(),
        List.of(body),
        List.of(),
        List.of(),
        List.of(),
        List.of(),
        "HIGH",
        List.of(),
        List.of(),
        List.of());
  }

  private static ActivityPacketCompletion completion(
      String packetId, String entryId, String sliceKey) {
    return new ActivityPacketCompletion(
        packetId,
        List.of(entryId),
        ActivityPacketCompletion.Completion.COMPLETE,
        List.of(sliceKey),
        List.of(sliceKey),
        List.of());
  }

  private static ActivityPacketCompletion incompleteCompletion(
      String packetId, String entryId, String missingSliceKey) {
    return new ActivityPacketCompletion(
        packetId,
        List.of(entryId),
        ActivityPacketCompletion.Completion.INCOMPLETE,
        List.of("slice:complete", missingSliceKey),
        List.of("slice:complete"),
        List.of(
            new ActivityPacketCompletion.IncompleteScope(
                missingSliceKey, List.of(entryId), "ACTIVITY_READING_INCOMPLETE")));
  }

  private static ActivityPacketCompletion undeterminedCompletion(
      String packetId, String entryId, String reasonCode) {
    return new ActivityPacketCompletion(
        packetId,
        List.of(entryId),
        ActivityPacketCompletion.Completion.UNDETERMINED,
        List.of("whole-packet"),
        List.of(),
        List.of(
            new ActivityPacketCompletion.IncompleteScope(
                "whole-packet", List.of(entryId), reasonCode)));
  }
}
