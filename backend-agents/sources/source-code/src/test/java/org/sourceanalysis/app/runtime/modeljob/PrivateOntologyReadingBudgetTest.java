package org.sourceanalysis.app.runtime.modeljob;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.node.ObjectNode;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.List;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.sourceanalysis.app.artifact.AnalysisRunId;
import org.sourceanalysis.app.artifact.CanonicalJsonCodec;
import org.sourceanalysis.app.artifact.ImmutableBytes;
import org.sourceanalysis.app.runtime.modeljob.PrivateModelJobResultStore.ReadingBudgetBinding;

/** Store-only REDs for the v2 shared ontology-reading budget. */
class PrivateOntologyReadingBudgetTest {

  private static final CanonicalJsonCodec CODEC = new CanonicalJsonCodec();
  private static final String TASK_KEY = "task-local-shared";
  private static final List<String> ENTRY_IDS =
      List.of("0".repeat(64), "1".repeat(64));
  private static final List<String> CHANGED_ENTRY_IDS =
      List.of("0".repeat(64), "2".repeat(64));

  @Test void anAuthorizedSuccessorKeepsExactOlderUnknownStartsAndTheSharedConcurrencyCeiling(
      @org.junit.jupiter.api.io.TempDir Path directory) throws Exception {
    var owner = store(directory, "active-history", "configured-reading");
    var history = owner.bindOntologyReadingBudget(sourceSha("continuation"), ENTRY_IDS, 8, 6);
    List<String> olderKeys = List.of(sha256("older 1"), sha256("older 2"),
        sha256("older 3"), sha256("older 4"));
    for (int i = 0; i < olderKeys.size(); i++) {
      owner.reserveOntologyReadingStart(history, olderKeys.get(i), sha256("old logical " + i));
    }
    owner.observeOntologyReadingStart(history, olderKeys.get(0));
    var originalSnapshot = owner.ontologyReadingBudget(history);
    var originalLimits = Files.readAllBytes(directory.resolve("ontology-reading-budgets-v2")
        .resolve(history.cohortId()).resolve("limits.json"));

    assertThatThrownBy(() -> owner.prepareAuthorizedReadingCampaignWithCarry(history,
        sha256("new grant"), 4, olderKeys.subList(0, 3)))
        .hasMessage("ONTOLOGY_READING_CAMPAIGN_PARENT_CHANGED");
    var approval = owner.prepareAuthorizedReadingCampaignWithCarry(history, sha256("new grant"), 4, olderKeys);
    assertThat(approval.path("maxConcurrency").asInt()).isEqualTo(2);
    assertThatThrownBy(() -> owner.bindAuthorizedReadingCampaign(history,
        approval.deepCopy().put("maxConcurrency", 3))).hasMessage("ONTOLOGY_READING_CAMPAIGN_BINDING_MISMATCH");
    assertThatThrownBy(() -> owner.bindAuthorizedReadingCampaign(history,
        approval.deepCopy().put("priorUnsettledRequestsSha256", sha256("unmatched proof"))))
        .hasMessage("ONTOLOGY_READING_CAMPAIGN_PARENT_CHANGED");

    var child = owner.bindAuthorizedReadingCampaign(history, approval);
    owner.verifyOntologyReadingBudgetContinuation(history, child);
    var legacy = owner.prepareAuthorizedReadingCampaignWithCarry(child, sha256("unsafe ceiling"), 4, List.of());
    legacy.put("schemaVersion", "ontology-authorized-reading-campaign").put("maxConcurrency", 6);
    legacy.remove(List.of("priorUnsettledRequestKeys", "priorUnsettledRequestsSha256", "dispatchConcurrencyCeiling"));
    assertThatThrownBy(() -> owner.bindAuthorizedReadingCampaign(child, legacy))
        .hasMessage("ONTOLOGY_READING_CAMPAIGN_INVALID");
    assertThat(owner.readingDispatchRequestState(child, sha256("old logical 0")))
        .isEqualTo(PrivateModelJobResultStore.ReadingRequestState.UNSETTLED);
    assertThatThrownBy(() -> owner.reserveOntologyReadingStart(child, sha256("repeat old"), sha256("old logical 0")))
        .hasMessage("ONTOLOGY_READING_LOGICAL_TASK_IN_FLIGHT");
    assertThatThrownBy(() -> owner.reserveOntologyReadingStart(history, sha256("late parent")))
        .hasMessage("ONTOLOGY_READING_BUDGET_SEALED");
    assertThatThrownBy(() -> owner.finishOntologyReadingStart(history, olderKeys.get(0), true))
        .hasMessage("ONTOLOGY_READING_CAMPAIGN_PARENT_SEALED");
    assertThatThrownBy(() -> owner.finishProvenOntologyPreDispatchRejection(history,
        olderKeys.get(1), sha256("old logical 1"), sha256("external rejection")))
        .hasMessage("ONTOLOGY_READING_CAMPAIGN_PARENT_SEALED");

    String a = sha256("new physical A"), b = sha256("new physical B");
    owner.reserveOntologyReadingStart(child, a, sha256("new logical A"));
    owner.reserveOntologyReadingStart(child, b, sha256("new logical B"));
    assertThatThrownBy(() -> owner.reserveOntologyReadingStart(child, sha256("too many")))
        .hasMessage("ONTOLOGY_READING_CONCURRENCY_EXHAUSTED");
    owner.observeOntologyReadingStart(child, a);
    owner.finishOntologyReadingStart(child, a, true);
    assertThat(owner.readingDispatchRequestState(child, sha256("new logical A")))
        .isEqualTo(PrivateModelJobResultStore.ReadingRequestState.FINISHED);

    var nextApproval = owner.prepareAuthorizedReadingCampaignWithCarry(child, sha256("next grant"), 4, List.of(b));
    var leaf = owner.bindAuthorizedReadingCampaign(child, nextApproval);
    var fresh = store(directory, "fresh-reader", "configured-reading");
    var reopened = fresh.reopenOntologyReadingBudget(leaf.cohortId(), leaf.sourceBasisSha256(),
        leaf.entryIds(), leaf.maxStarts(), leaf.maxConcurrency());
    fresh.verifyOntologyReadingBudgetContinuation(history, reopened);
    assertThat(reopened.maxConcurrency()).isEqualTo(1);
    owner.reserveOntologyReadingStart(reopened, sha256("one allowed leaf dispatch"));
    assertThatThrownBy(() -> fresh.reserveOntologyReadingStart(reopened, sha256("too many in leaf")))
        .hasMessage("ONTOLOGY_READING_CONCURRENCY_EXHAUSTED");
    assertThat(fresh.readingUnsettledRequestKeys(history)).containsExactlyInAnyOrderElementsOf(olderKeys);
    assertThat(fresh.readingDispatchRequestState(reopened, sha256("new logical B")))
        .isEqualTo(PrivateModelJobResultStore.ReadingRequestState.UNSETTLED);
    assertThat(fresh.ontologyReadingBudget(history)).isEqualTo(originalSnapshot);
    assertThat(Files.readAllBytes(directory.resolve("ontology-reading-budgets-v2")
        .resolve(history.cohortId()).resolve("limits.json"))).containsExactly(originalLimits);
  }

  @Test void readsTheOriginalPhysicalAttemptWithoutConfusingALaterRun(
      @org.junit.jupiter.api.io.TempDir Path directory) {
    var owner = store(directory, "original-attempt", "configured-reading");
    var binding = owner.bindOntologyReadingBudget(sourceSha("continued-source"), ENTRY_IDS, 4, 2);
    String logical = sha256("logical activity request");
    String original = sha256("original physical attempt");
    String later = sha256("a later physical attempt");
    owner.reserveOntologyReadingStart(binding, original, logical);
    assertThat(owner.readingRequestState(binding, logical, original))
        .isEqualTo(PrivateModelJobResultStore.ReadingRequestState.UNSETTLED);
    owner.observeOntologyReadingStart(binding, original);
    owner.finishOntologyReadingStart(binding, original, true);
    owner.reserveOntologyReadingStart(binding, later, logical);
    var before = owner.ontologyReadingBudget(binding);
    assertThat(owner.readingRequestState(binding, logical))
        .isEqualTo(PrivateModelJobResultStore.ReadingRequestState.UNSETTLED);
    assertThat(owner.readingRequestState(binding, logical, original))
        .isEqualTo(PrivateModelJobResultStore.ReadingRequestState.FINISHED);
    assertThat(owner.readingRequestState(binding, logical, sha256("not dispatched")))
        .isEqualTo(PrivateModelJobResultStore.ReadingRequestState.ABSENT);
    assertThatThrownBy(() -> owner.readingRequestState(binding, sha256("different logical key"), original))
        .hasMessage("ONTOLOGY_READING_BUDGET_INVALID");
    assertThat(owner.ontologyReadingBudget(binding)).isEqualTo(before);
  }

  @Test void authenticatedOperationCanPinExactNativeAnchorsWithoutNewStarts(
      @org.junit.jupiter.api.io.TempDir Path directory) throws Exception {
    var owner=store(directory.resolve("anchor-proof"),"owner","ontology-refinement");
    var binding=owner.bindOntologyReadingBudget(sourceSha("anchor-proof"),ENTRY_IDS,4,1);
    java.lang.reflect.Method pin;
    try {pin=PrivateModelJobResultStore.class.getMethod("bindOntologyNativeRecordCorrectionAnchor",ReadingBudgetBinding.class,
        String.class,String.class,String.class,String.class,String.class,String.class,
        PrivateModelJobResultStore.CompletedOntologyReadingVerification.class);}
    catch(NoSuchMethodException missing){throw new AssertionError("Static source pins need the same operation's full budget authentication",missing);}
    String receipt=sha256("source-receipt"),stable=sha256("first-stable");
    owner.ontologyReadingBudget(binding); // Initialize the empty immutable budget, without reserving.
    try(var proof=owner.openCompletedOntologyReadingVerification(binding)) {
      pin.invoke(owner,binding,binding.sourceBasisSha256(),"task:one","relations","/relations/0",receipt,stable,proof);
      owner.verifyOntologyNativeRecordCorrectionAnchor(binding.sourceBasisSha256(),"task:one","relations","/relations/0",receipt,stable);
      var foreign=store(directory.resolve("foreign"),"owner","ontology-refinement");
      assertThatThrownBy(()->pin.invoke(foreign,binding,binding.sourceBasisSha256(),"task:two","relations","/relations/1",receipt,sha256("second-stable"),proof))
          .hasCauseInstanceOf(IllegalStateException.class);
      proof.close();
      assertThatThrownBy(()->pin.invoke(owner,binding,binding.sourceBasisSha256(),"task:two","relations","/relations/1",receipt,sha256("second-stable"),proof))
          .hasCauseInstanceOf(IllegalStateException.class);
    }
    assertThat(owner.ontologyReadingBudget(binding).path("reservedStarts").asInt()).isZero();
    owner.verifyOntologyNativeRecordCorrectionAnchor(binding.sourceBasisSha256(),"task:one","relations","/relations/0",receipt,stable);
  }

  @Test void completedConfiguredReadingProofChecksExactPhysicalAndLogicalAttempts(
      @org.junit.jupiter.api.io.TempDir Path directory) {
    var owner = store(directory, "settled-configured", "configured-reading");
    var binding = owner.bindOntologyReadingBudget(sourceSha("settled-configured"), ENTRY_IDS, 4, 2);
    String logical = sha256("settled activity request");
    String physical = sha256("settled activity launch");
    String unknown = sha256("undecided activity launch");
    owner.reserveOntologyReadingStart(binding, physical, logical);
    owner.observeOntologyReadingStart(binding, physical);
    owner.finishOntologyReadingStart(binding, physical, true);
    owner.reserveOntologyReadingStart(binding, unknown, logical);
    owner.observeOntologyReadingStart(binding, unknown);
    ObjectNode before = owner.ontologyReadingBudget(binding);
    var otherCohort = owner.bindOntologyReadingBudget(sourceSha("foreign-cohort"), ENTRY_IDS, 4, 2);
    var wrongPhase = store(directory, "settled-configured", "ontology-refinement");
    try (var proof = owner.openCompletedOntologyReadingVerification(binding)) {
      proof.verifyConfiguredReservation(owner, binding, physical, logical);
      proof.verifyConfiguredReservation(owner, binding, physical, logical);
      assertThatThrownBy(() -> proof.verifyConfiguredReservation(owner, binding, physical, sha256("wrong logical")))
          .hasMessage("ONTOLOGY_READING_BUDGET_INVALID");
      assertThatThrownBy(() -> proof.verifyConfiguredReservation(owner, binding, unknown, logical))
          .hasMessage("ONTOLOGY_READING_BUDGET_INVALID");
      assertThatThrownBy(() -> proof.verifyConfiguredReservation(owner, binding, sha256("not dispatched"), logical))
          .hasMessage("ONTOLOGY_READING_BUDGET_INVALID");
      assertThatThrownBy(() -> proof.verifyConfiguredReservation(owner, otherCohort, physical, logical))
          .hasMessage("ONTOLOGY_COMPLETED_READING_AUTHORITY_DIFFERS");
      assertThatThrownBy(() -> proof.verifyConfiguredReservation(wrongPhase, binding, physical, logical))
          .hasMessage("ONTOLOGY_COMPLETED_READING_AUTHORITY_DIFFERS");
      assertThat(owner.ontologyReadingBudget(binding)).isEqualTo(before);
      proof.close();
      assertThatThrownBy(() -> proof.verifyConfiguredReservation(owner, binding, physical, logical))
          .hasMessage("ONTOLOGY_COMPLETED_READING_AUTHORITY_DIFFERS");
    }
    // A different operation reads the ledger again and sees a genuinely later terminal event.
    owner.finishOntologyReadingStart(binding, unknown, true);
    try (var fresh = owner.openCompletedOntologyReadingVerification(binding)) {
      fresh.verifyConfiguredReservation(owner, binding, unknown, logical);
    }
  }

  @Test void completedRecordProofKeepsLogicalTargetAndFreshCompletionRequired(
      @org.junit.jupiter.api.io.TempDir Path directory) throws Exception {
    var owner=store(directory.resolve("record-journal"),"record-owner","ontology-refinement");
    var binding=owner.bindOntologyReadingBudget(sourceSha("record-proof"),ENTRY_IDS,4,1);
    String stable=sha256("stable-record"),fp=sourceSha("record-input"),task="native-correction";
    String key=owner.ontologyReadingAttemptKey("ontology-refinement",task,fp);
    owner.reserveOntologyReadingRecordStart(binding,stable,1,key,task,fp);
    owner.observeOntologyReadingStart(binding,key);owner.finishOntologyReadingStart(binding,key,true);
    var proof=owner.openCompletedOntologyReadingVerification(binding);
    java.lang.reflect.Method verify;
    try{verify=proof.getClass().getMethod("verifyRecordStart",PrivateModelJobResultStore.class,ReadingBudgetBinding.class,String.class,String.class);}
    catch(NoSuchMethodException missing){throw new AssertionError("Completed correction authentication must share the same read-only budget proof without confusing logical task roles",missing);}
    var before=owner.ontologyReadingBudget(binding);
    verify.invoke(proof,owner,binding,stable,key);
    assertThatThrownBy(()->verify.invoke(proof,owner,binding,sha256("wrong-target"),key)).hasCauseInstanceOf(RuntimeException.class);
    var run=new AnalysisRunId("analysis-run:"+sha256("record-owner"));
    assertThatThrownBy(()->proof.verifyStart(owner,binding,run,task,fp)).isInstanceOf(RuntimeException.class);
    assertThat(owner.ontologyReadingBudget(binding)).isEqualTo(before);
    proof.close();assertThatThrownBy(()->verify.invoke(proof,owner,binding,stable,key)).hasCauseInstanceOf(RuntimeException.class);
    Files.delete(directory.resolve("record-journal/ontology-reading-budgets-v2").resolve(binding.cohortId()).resolve("finished").resolve(key+".json"));
    try(var fresh=owner.openCompletedOntologyReadingVerification(binding)) {
      assertThatThrownBy(()->verify.invoke(fresh,owner,binding,stable,key)).hasCauseInstanceOf(RuntimeException.class);
    }
  }

  @Test void completedReadingVerificationIsScopedReadOnlyAndCannotHideIndependentDrift(
      @org.junit.jupiter.api.io.TempDir Path directory) throws Exception {
    var owner=store(directory.resolve("journal"),"completed-owner","ontology-refinement");
    var binding=owner.bindOntologyReadingBudget(sourceSha("completed"),ENTRY_IDS,5,1);
    String fp=sourceSha("input"),task="native-completed",key=owner.ontologyReadingAttemptKey("ontology-refinement",task,fp);
    var logical=com.fasterxml.jackson.databind.node.JsonNodeFactory.instance.objectNode()
        .put("domain","ontology-reading-refinement-logical-task-v1").put("taskKey",task);
    owner.reserveOntologyReadingStart(binding,key,sha256(CODEC.encodeCanonical(logical).copyToByteArray()));
    owner.observeOntologyReadingStart(binding,key);owner.finishOntologyReadingStart(binding,key,true);
    var open=PrivateModelJobResultStore.class.getMethod("openCompletedOntologyReadingVerification",ReadingBudgetBinding.class);
    var proof=(AutoCloseable)open.invoke(owner,binding);
    var verify=proof.getClass().getMethod("verifyStart",PrivateModelJobResultStore.class,ReadingBudgetBinding.class,
        AnalysisRunId.class,String.class,String.class);
    var run=new AnalysisRunId("analysis-run:"+sha256("completed-owner"));
    var before=owner.ontologyReadingBudget(binding);
    verify.invoke(proof,owner,binding,run,task,fp);verify.invoke(proof,owner,binding,run,task,fp);
    assertThat(owner.ontologyReadingBudget(binding)).isEqualTo(before);
    assertThatThrownBy(()->verify.invoke(proof,owner,binding,run,task,sourceSha("wrong-input"))).hasCauseInstanceOf(RuntimeException.class);
    assertThatThrownBy(()->verify.invoke(proof,owner,binding,new AnalysisRunId("analysis-run:"+sha256("wrong-owner")),task,fp)).hasCauseInstanceOf(RuntimeException.class);
    var wrongPhase=store(directory.resolve("journal"),"completed-owner","another-phase");
    assertThatThrownBy(()->verify.invoke(proof,wrongPhase,binding,run,task,fp)).hasCauseInstanceOf(RuntimeException.class);
    var another=owner.bindOntologyReadingBudget(sourceSha("different"),ENTRY_IDS,5,1);
    assertThatThrownBy(()->verify.invoke(proof,owner,another,run,task,fp)).hasCauseInstanceOf(RuntimeException.class);
    proof.close();assertThatThrownBy(()->verify.invoke(proof,owner,binding,run,task,fp)).hasCauseInstanceOf(RuntimeException.class);
    Path finished=directory.resolve("journal/ontology-reading-budgets-v2").resolve(binding.cohortId()).resolve("finished").resolve(key+".json");
    Files.delete(finished);
    var fresh=(AutoCloseable)open.invoke(owner,binding);
    assertThatThrownBy(()->verify.invoke(fresh,owner,binding,run,task,fp)).hasCauseInstanceOf(RuntimeException.class);fresh.close();
  }

  @Test
  void configured495And8BindingAcceptsLowerNonConstantLimits(
      @org.junit.jupiter.api.io.TempDir Path temporaryDirectory)
      throws Exception {
    PrivateModelJobResultStore store =
        store(temporaryDirectory.resolve("configured"), "configured");
    ReadingBudgetBinding configured =
        store.bindOntologyReadingBudget(sourceSha("configured"), ENTRY_IDS, 495, 8);

    assertThat(configured.maxStarts()).isEqualTo(495);
    assertThat(configured.maxConcurrency()).isEqualTo(8);
    assertThat(configured.sourceBasisSha256()).isEqualTo(sourceSha("configured"));
    assertThat(configured.entryIds()).containsExactlyElementsOf(ENTRY_IDS);
    assertThatThrownBy(
            () ->
                store.bindOntologyReadingBudget(
                    sourceSha("configured"), ENTRY_IDS, 495, 9))
        .isInstanceOf(IllegalArgumentException.class);

    assertThatThrownBy(
            () ->
                store.bindOntologyReadingBudget(
                    sourceSha("configured"), List.of(ENTRY_IDS.get(1), ENTRY_IDS.get(0)), 495, 8))
        .isInstanceOf(IllegalArgumentException.class);
    assertThatThrownBy(
            () ->
                store.bindOntologyReadingBudget(
                    sourceSha("configured"), List.of(ENTRY_IDS.get(0), ENTRY_IDS.get(0)), 495, 8))
        .isInstanceOf(IllegalArgumentException.class);

    PrivateModelJobResultStore lowerLimitStore =
        store(temporaryDirectory.resolve("lower-limit"), "lower-limit");
    ReadingBudgetBinding lowerLimit =
        lowerLimitStore.bindOntologyReadingBudget(sourceSha("lower-limit"), ENTRY_IDS, 17, 2);
    assertThat(lowerLimit.maxStarts()).isEqualTo(17);
    assertThat(lowerLimit.maxConcurrency()).isEqualTo(2);
  }

  @Test
  void historicalV1StillRejects401And7Boundaries(
      @org.junit.jupiter.api.io.TempDir Path temporaryDirectory) {
    PrivateModelJobResultStore store = store(temporaryDirectory.resolve("v1"), "v1");

    assertThatThrownBy(
            () ->
                store.reserveOntologyRefinementStart(
                    "ontology-refinement-v1-401", requestKey("v1-401"), 401, 6))
        .isInstanceOf(IllegalArgumentException.class);
    assertThatThrownBy(
            () ->
                store.reserveOntologyRefinementStart(
                    "ontology-refinement-v1-7", requestKey("v1-7"), 400, 7))
        .isInstanceOf(IllegalArgumentException.class);
  }

  @Test
  void sameSourceAndCompleteEntriesShareTotalsAcrossRunsAndPhases(
      @org.junit.jupiter.api.io.TempDir Path temporaryDirectory) {
    Path journal = temporaryDirectory.resolve("cross-run");
    PrivateModelJobResultStore firstStore =
        store(journal, "cross-run-first", "ontology-reading-first");
    ReadingBudgetBinding firstBinding =
        firstStore.bindOntologyReadingBudget(sourceSha("cross-run"), ENTRY_IDS, 3, 2);

    for (String kindAndFingerprint :
        List.of("LOCAL:fingerprint-a", "REFERENCE:fingerprint-b", "COMPUTATION:fingerprint-c")) {
      String requestKey = requestKey(kindAndFingerprint);
      firstStore.reserveOntologyReadingStart(firstBinding, requestKey);
      firstStore.observeOntologyReadingStart(firstBinding, requestKey);
      firstStore.finishOntologyReadingStart(firstBinding, requestKey, true);
    }
    assertReadingBudget(firstStore.ontologyReadingBudget(firstBinding), 3, 3, 0, 3, 2);

    assertThatThrownBy(
            () ->
                firstStore.reserveOntologyReadingStart(
                    firstBinding, requestKey("BUSINESS_BINDING:fingerprint-d")))
        .isInstanceOf(RuntimeException.class);

    PrivateModelJobResultStore reopenedStore =
        store(journal, "cross-run-reopened", "ontology-reading-reopened");
    ReadingBudgetBinding reopenedBinding =
        reopenedStore.bindOntologyReadingBudget(sourceSha("cross-run"), ENTRY_IDS, 3, 2);
    assertThat(reopenedBinding.cohortId()).isEqualTo(firstBinding.cohortId());
    assertReadingBudget(reopenedStore.ontologyReadingBudget(reopenedBinding), 3, 3, 0, 3, 2);
  }

  @Test
  void capacityFinishAndUnknownOperationsPreserveReservationAndObservationCounts(
      @org.junit.jupiter.api.io.TempDir Path temporaryDirectory) {
    Path journal = temporaryDirectory.resolve("capacity");
    PrivateModelJobResultStore store = store(journal, "capacity-first", "ontology-reading");
    ReadingBudgetBinding binding =
        store.bindOntologyReadingBudget(sourceSha("capacity"), ENTRY_IDS, 5, 2);
    String requestA = requestKey("capacity-a");
    String requestB = requestKey("capacity-b");
    String requestC = requestKey("capacity-c");

    store.reserveOntologyReadingStart(binding, requestA);
    store.reserveOntologyReadingStart(binding, requestB);
    assertReadingBudget(store.ontologyReadingBudget(binding), 2, 0, 2, 5, 2);
    assertThatThrownBy(() -> store.reserveOntologyReadingStart(binding, requestC))
        .isInstanceOf(RuntimeException.class);

    store.observeOntologyReadingStart(binding, requestA);
    store.observeOntologyReadingStart(binding, requestA);
    store.finishOntologyReadingStart(binding, requestA, true);
    store.reserveOntologyReadingStart(binding, requestC);
    assertReadingBudget(store.ontologyReadingBudget(binding), 3, 1, 2, 5, 2);

    assertThatThrownBy(() -> store.finishOntologyReadingStart(binding, requestB, false))
        .isInstanceOf(RuntimeException.class);
    assertThatThrownBy(
            () ->
                store.observeOntologyReadingStart(binding, requestKey("capacity-unknown")))
        .isInstanceOf(RuntimeException.class);
    assertThatThrownBy(
            () ->
                store.finishOntologyReadingStart(
                    binding, requestKey("capacity-unknown"), true))
        .isInstanceOf(RuntimeException.class);
    assertReadingBudget(store.ontologyReadingBudget(binding), 3, 1, 2, 5, 2);

    PrivateModelJobResultStore reopenedStore =
        store(journal, "capacity-reopened", "ontology-reading-reopened");
    ReadingBudgetBinding reopenedBinding =
        reopenedStore.bindOntologyReadingBudget(sourceSha("capacity"), ENTRY_IDS, 5, 2);
    assertThatThrownBy(() -> reopenedStore.reserveOntologyReadingStart(reopenedBinding, requestB))
        .isInstanceOf(RuntimeException.class);
    assertReadingBudget(reopenedStore.ontologyReadingBudget(reopenedBinding), 3, 1, 2, 5, 2);
  }

  @Test
  void missingLogicalRequestKeyInCurrentV2StartFailsClosedInsteadOfDerivingPhysicalKey(
      @org.junit.jupiter.api.io.TempDir Path temporaryDirectory) throws IOException {
    Path journal = temporaryDirectory.resolve("missing-logical-v2");
    PrivateModelJobResultStore store = store(journal, "missing-logical-v2", "ontology-reading");
    ReadingBudgetBinding binding =
        store.bindOntologyReadingBudget(sourceSha("missing-logical-v2"), ENTRY_IDS, 3, 2);
    String physicalRequestKey = requestKey("missing-logical-v2-physical");
    String logicalRequestKey = requestKey("missing-logical-v2-logical");
    ObjectNode reservation =
        store.reserveOntologyReadingStart(binding, physicalRequestKey, logicalRequestKey);
    assertThat(reservation.path("logicalRequestKey").asText()).isEqualTo(logicalRequestKey);
    assertThat(reservation.path("inFlight").asInt()).isEqualTo(1);
    assertThat(reservation.path("maxConcurrency").asInt()).isEqualTo(2);

    Path savedStart =
        journal
            .resolve("ontology-reading-budgets-v2")
            .resolve(binding.cohortId())
            .resolve("starts")
            .resolve(physicalRequestKey + ".json");
    ObjectNode event =
        (ObjectNode) CODEC.parseCanonical(ImmutableBytes.copyOf(Files.readAllBytes(savedStart)));
    assertThat(event.path("schemaVersion").asText()).isEqualTo("ontology-reading-start-v2");
    assertThat(event.path("requestKey").asText()).isEqualTo(physicalRequestKey);
    assertThat(event.path("logicalRequestKey").asText()).isEqualTo(logicalRequestKey);
    event.remove("logicalRequestKey");
    Files.write(savedStart, CODEC.encodeCanonical(event).copyToByteArray());

    assertThatThrownBy(() -> store.ontologyReadingBudget(binding))
        .hasMessage("ONTOLOGY_REFINEMENT_BUDGET_INVALID");
    assertThatThrownBy(
            () ->
                store.reserveOntologyReadingStart(
                    binding, requestKey("missing-logical-v2-replay"), logicalRequestKey))
        .hasMessage("ONTOLOGY_REFINEMENT_BUDGET_INVALID");
  }

  @Test
  void changedLimitsAreRejectedWithoutChangingTheFrozenCohortBudget(
      @org.junit.jupiter.api.io.TempDir Path temporaryDirectory) {
    PrivateModelJobResultStore store =
        store(temporaryDirectory.resolve("limit-drift"), "limit-drift");
    String sourceBasisSha256 = sourceSha("limit-drift");
    ReadingBudgetBinding original =
        store.bindOntologyReadingBudget(sourceBasisSha256, ENTRY_IDS, 3, 2);
    store.reserveOntologyReadingStart(original, requestKey("limit-drift-first"));

    assertLimitDriftRejected(store, sourceBasisSha256, original, 4, 2, "total");
    assertReadingBudget(store.ontologyReadingBudget(original), 1, 0, 1, 3, 2);
    assertLimitDriftRejected(store, sourceBasisSha256, original, 3, 3, "ceiling");
    assertReadingBudget(store.ontologyReadingBudget(original), 1, 0, 1, 3, 2);
  }

  @Test
  void bindingIsRootOwnedAndSourceOrEntryChangesCreateDistinctCohorts(
      @org.junit.jupiter.api.io.TempDir Path temporaryDirectory) {
    Path originalJournal = temporaryDirectory.resolve("original-root");
    PrivateModelJobResultStore originalStore =
        store(originalJournal, "original-root", "ontology-reading");
    String sourceBasisSha256 = sourceSha("root-owned");
    ReadingBudgetBinding original =
        originalStore.bindOntologyReadingBudget(sourceBasisSha256, ENTRY_IDS, 5, 2);

    PrivateModelJobResultStore wrongRootStore =
        store(temporaryDirectory.resolve("wrong-root"), "wrong-root", "ontology-reading");
    assertThatThrownBy(() -> wrongRootStore.ontologyReadingBudget(original))
        .isInstanceOf(RuntimeException.class);
    assertReadingBudget(originalStore.ontologyReadingBudget(original), 0, 0, 0, 5, 2);

    ReadingBudgetBinding changedSource =
        originalStore.bindOntologyReadingBudget(sourceSha("root-owned-changed"), ENTRY_IDS, 5, 2);
    ReadingBudgetBinding changedEntries =
        originalStore.bindOntologyReadingBudget(sourceBasisSha256, CHANGED_ENTRY_IDS, 5, 2);
    assertThat(changedSource.cohortId()).isNotEqualTo(original.cohortId());
    assertThat(changedEntries.cohortId()).isNotEqualTo(original.cohortId());
    assertThat(original.entryIds()).containsExactlyElementsOf(ENTRY_IDS);
    assertThatThrownBy(() -> original.entryIds().add("3".repeat(64)))
        .isInstanceOf(UnsupportedOperationException.class);
  }

  @Test
  void concurrentLastSlotAcrossStoresProducesOneDurableReservation(
      @org.junit.jupiter.api.io.TempDir Path temporaryDirectory) throws Exception {
    Path journal = temporaryDirectory.resolve("race");
    PrivateModelJobResultStore leftStore =
        store(journal, "race-left", "ontology-reading-left");
    PrivateModelJobResultStore rightStore =
        store(journal, "race-right", "ontology-reading-right");
    ReadingBudgetBinding leftBinding =
        leftStore.bindOntologyReadingBudget(sourceSha("race"), ENTRY_IDS, 1, 1);
    ReadingBudgetBinding rightBinding =
        rightStore.bindOntologyReadingBudget(sourceSha("race"), ENTRY_IDS, 1, 1);
    assertThat(rightBinding.cohortId()).isEqualTo(leftBinding.cohortId());

    ExecutorService workers = Executors.newFixedThreadPool(2);
    CyclicBarrier gate = new CyclicBarrier(2);
    Object leftResult;
    Object rightResult;
    try {
      Future<Object> left =
          workers.submit(
              () ->
                  raceReservation(
                      gate, leftStore, leftBinding, requestKey("race-left-request")));
      Future<Object> right =
          workers.submit(
              () ->
                  raceReservation(
                      gate, rightStore, rightBinding, requestKey("race-right-request")));
      leftResult = left.get(5, TimeUnit.SECONDS);
      rightResult = right.get(5, TimeUnit.SECONDS);
    } finally {
      workers.shutdownNow();
      assertThat(workers.awaitTermination(5, TimeUnit.SECONDS)).isTrue();
    }

    List<Object> results = List.of(leftResult, rightResult);
    assertThat(results.stream().filter(ObjectNode.class::isInstance).count()).isEqualTo(1);
    assertThat(results.stream().filter(RuntimeException.class::isInstance).count()).isEqualTo(1);
    assertReadingBudget(leftStore.ontologyReadingBudget(leftBinding), 1, 0, 1, 1, 1);
  }

  @Test
  void historicalThreeRoundRecordBlocksV2RecordGrantWithoutCohortReservation(
      @org.junit.jupiter.api.io.TempDir Path temporaryDirectory) {
    PrivateModelJobResultStore store =
        store(
            temporaryDirectory.resolve("historical-record"),
            "historical-record",
            "ontology-refinement");
    String stableIdentity = sha256("historical-stable-record");

    for (int round = 1; round <= 3; round++) {
      String planId = "ontology-refinement-old-plan-" + round;
      String requestKey = requestKey("historical-request-" + round);
      store.reserveOntologyRefinementRecordStart(
          planId,
          stableIdentity,
          round,
          requestKey,
          TASK_KEY,
          sha256("historical-input-" + round),
          6,
          1);
      store.finishOntologyRefinementStart(planId, requestKey);
    }

    ObjectNode historicalSnapshot =
        store.ontologyRefinementRecordAttemptSnapshot(stableIdentity, 3);
    assertThat(historicalSnapshot.path("usedAttempts").asInt()).isEqualTo(3);
    assertThat(historicalSnapshot.path("occupiedRounds").toString()).isEqualTo("[1,2,3]");

    ReadingBudgetBinding binding =
        store.bindOntologyReadingBudget(sourceSha("historical-record"), ENTRY_IDS, 5, 2);
    assertReadingBudget(store.ontologyReadingBudget(binding), 0, 0, 0, 5, 2);
    assertThatThrownBy(
            () ->
                store.reserveOntologyReadingRecordStart(
                    binding,
                    stableIdentity,
                    3,
                    requestKey("historical-v2-replay"),
                    TASK_KEY,
                    sha256("historical-v2-replay-input")))
        .isInstanceOf(RuntimeException.class);
    assertThatThrownBy(
            () ->
                store.reserveOntologyReadingRecordStart(
                    binding,
                    stableIdentity,
                    4,
                    requestKey("historical-v2-round-four"),
                    TASK_KEY,
                    sha256("historical-v2-round-four-input")))
        .isInstanceOf(IllegalArgumentException.class);
    assertReadingBudget(store.ontologyReadingBudget(binding), 0, 0, 0, 5, 2);
  }

  @Test
  void freshV2RecordRoundsAndOrdinaryReadingConsumeOneCohortBudget(
      @org.junit.jupiter.api.io.TempDir Path temporaryDirectory) {
    PrivateModelJobResultStore store =
        store(temporaryDirectory.resolve("fresh-v2"), "fresh-v2", "ontology-reading");
    ReadingBudgetBinding binding =
        store.bindOntologyReadingBudget(sourceSha("fresh-v2"), ENTRY_IDS, 5, 2);
    String target = sha256("fresh-v2-target");

    for (int round = 1; round <= 3; round++) {
      String requestKey = requestKey("fresh-v2-target-round-" + round);
      store.reserveOntologyReadingRecordStart(
          binding, target, round, requestKey, TASK_KEY, sha256("fresh-v2-input-" + round));
      store.observeOntologyReadingStart(binding, requestKey);
      store.finishOntologyReadingStart(binding, requestKey, true);
    }

    String ordinaryRequest = requestKey("fresh-v2-ordinary");
    store.reserveOntologyReadingStart(binding, ordinaryRequest);
    store.observeOntologyReadingStart(binding, ordinaryRequest);
    store.finishOntologyReadingStart(binding, ordinaryRequest, true);
    assertReadingBudget(store.ontologyReadingBudget(binding), 4, 4, 0, 5, 2);

    assertThatThrownBy(
            () ->
                store.reserveOntologyReadingRecordStart(
                    binding,
                    target,
                    4,
                    requestKey("fresh-v2-target-round-four"),
                    TASK_KEY,
                    sha256("fresh-v2-input-four")))
        .isInstanceOf(RuntimeException.class);
    assertReadingBudget(store.ontologyReadingBudget(binding), 4, 4, 0, 5, 2);

    String otherTarget = sha256("fresh-v2-other-target");
    String otherRequest = requestKey("fresh-v2-other-target-round-one");
    store.reserveOntologyReadingRecordStart(
        binding, otherTarget, 1, otherRequest, TASK_KEY, sha256("fresh-v2-other-input"));
    store.observeOntologyReadingStart(binding, otherRequest);
    store.finishOntologyReadingStart(binding, otherRequest, true);
    assertReadingBudget(store.ontologyReadingBudget(binding), 5, 5, 0, 5, 2);
  }

  @Test
  void nativeRecordAnchorPinsFirstReceiptAndStableIdAcrossFreshRunStoreInstances(
      @org.junit.jupiter.api.io.TempDir Path temporaryDirectory) {
    Path journal = temporaryDirectory.resolve("native-record-anchor");
    String sourceBasisSha256 = sourceSha("native-record-anchor");
    String sourceKey = "native-source-key-for-anchor-fixture";
    String originalTaskRef = "ontology-use-reference-real-r3-task";
    String category = "relations";
    String recordPath = "/relations/1";
    String originalSourceReceiptSha256 = sha256("actual-original-module-receipt");
    String originalPreimageSha256 = sha256("original-native-record-preimage");
    String stableIdentity =
        nativeStableIdentity(
            sourceKey, originalTaskRef, category, recordPath, originalPreimageSha256);

    PrivateModelJobResultStore originalStore =
        store(journal, "native-original-run", "ontology-entry-pair");
    ReadingBudgetBinding originalBinding =
        originalStore.bindOntologyReadingBudget(sourceBasisSha256, ENTRY_IDS, 5, 2);
    bindNativeRecordCorrectionAnchor(
        originalStore,
        originalBinding,
        sourceBasisSha256,
        originalTaskRef,
        category,
        recordPath,
        originalSourceReceiptSha256,
        stableIdentity);

    for (int round = 1; round <= 3; round++) {
      PrivateModelJobResultStore correctionStore =
          store(journal, "native-correction-run-" + round, "ontology-entry-pair");
      ReadingBudgetBinding correctionBinding =
          correctionStore.bindOntologyReadingBudget(sourceBasisSha256, ENTRY_IDS, 5, 2);
      assertThat(correctionBinding.cohortId()).isEqualTo(originalBinding.cohortId());
      bindNativeRecordCorrectionAnchor(
          correctionStore,
          correctionBinding,
          sourceBasisSha256,
          originalTaskRef,
          category,
          recordPath,
          originalSourceReceiptSha256,
          stableIdentity);

      String request = requestKey("native-anchor-correction-round-" + round);
      correctionStore.reserveOntologyReadingRecordStart(
          correctionBinding,
          stableIdentity,
          round,
          request,
          "task-key-version-" + round,
          sha256("current-input-and-preimage-" + round));
      correctionStore.observeOntologyReadingStart(correctionBinding, request);
      correctionStore.finishOntologyReadingStart(correctionBinding, request, true);
    }

    PrivateModelJobResultStore fourthRunStore =
        store(journal, "native-correction-run-four", "ontology-entry-pair");
    ReadingBudgetBinding fourthRunBinding =
        fourthRunStore.bindOntologyReadingBudget(sourceBasisSha256, ENTRY_IDS, 5, 2);
    bindNativeRecordCorrectionAnchor(
        fourthRunStore,
        fourthRunBinding,
        sourceBasisSha256,
        originalTaskRef,
        category,
        recordPath,
        originalSourceReceiptSha256,
        stableIdentity);
    assertThatThrownBy(
            () ->
                fourthRunStore.reserveOntologyReadingRecordStart(
                    fourthRunBinding,
                    stableIdentity,
                    4,
                    requestKey("native-anchor-correction-round-four"),
                    "task-key-new-version",
                    sha256("current-input-new-preimage-four")))
        .isInstanceOf(RuntimeException.class);
    assertReadingBudget(
        fourthRunStore.ontologyReadingBudget(fourthRunBinding), 3, 3, 0, 5, 2);

    String rebasedStableIdentity =
        nativeStableIdentity(
            sourceKey,
            originalTaskRef,
            category,
            recordPath,
            sha256("changed-original-preimage"));
    assertThat(rebasedStableIdentity).isNotEqualTo(stableIdentity);
    assertThatThrownBy(
            () ->
                bindNativeRecordCorrectionAnchor(
                    fourthRunStore,
                    fourthRunBinding,
                    sourceBasisSha256,
                    originalTaskRef,
                    category,
                    recordPath,
                    originalSourceReceiptSha256,
                    rebasedStableIdentity))
        .isInstanceOf(RuntimeException.class);
    assertThatThrownBy(
            () ->
                bindNativeRecordCorrectionAnchor(
                    fourthRunStore,
                    fourthRunBinding,
                    sourceBasisSha256,
                    originalTaskRef,
                    category,
                    recordPath,
                    sha256("replacement-original-module-receipt"),
                    stableIdentity))
        .isInstanceOf(RuntimeException.class);
    assertThatThrownBy(
            () ->
                bindNativeRecordCorrectionAnchor(
                    fourthRunStore,
                    fourthRunBinding,
                    sha256("wrong-repeated-source-basis"),
                    originalTaskRef,
                    category,
                    recordPath,
                    originalSourceReceiptSha256,
                    stableIdentity))
        .isInstanceOf(RuntimeException.class);
  }

  private static void bindNativeRecordCorrectionAnchor(
      PrivateModelJobResultStore store,
      ReadingBudgetBinding binding,
      String sourceBasisSha256,
      String originalTaskRef,
      String category,
      String path,
      String originalSourceReceiptSha256,
      String stableIdentity) {
    try {
      java.lang.reflect.Method method =
          PrivateModelJobResultStore.class.getMethod(
              "bindOntologyNativeRecordCorrectionAnchor",
              ReadingBudgetBinding.class,
              String.class,
              String.class,
              String.class,
              String.class,
              String.class,
              String.class);
      method.invoke(
          store,
          binding,
          sourceBasisSha256,
          originalTaskRef,
          category,
          path,
          originalSourceReceiptSha256,
          stableIdentity);
    } catch (NoSuchMethodException missing) {
      throw new AssertionError(
          "missing narrow native record anchor pin in PrivateModelJobResultStore", missing);
    } catch (java.lang.reflect.InvocationTargetException invocation) {
      Throwable cause = invocation.getCause();
      if (cause instanceof RuntimeException runtime) throw runtime;
      if (cause instanceof Error error) throw error;
      throw new IllegalStateException("native record anchor binding failed", cause);
    } catch (ReflectiveOperationException inaccessible) {
      throw new AssertionError("native record anchor API cannot be invoked", inaccessible);
    }
  }

  private static String nativeStableIdentity(
      String sourceBasisKey,
      String originalTaskRef,
      String category,
      String recordPath,
      String originalPreimageSha256) {
    ObjectNode identity = new com.fasterxml.jackson.databind.ObjectMapper().createObjectNode();
    identity.put("sourceBasisKey", sourceBasisKey);
    identity.put("originalTaskKey", originalTaskRef);
    identity.put("category", category);
    identity.putNull("recordKey");
    identity.put("recordPath", recordPath);
    identity.put("originalPreimageSha256", originalPreimageSha256);
    return sha256(CODEC.encodeCanonical(identity).copyToByteArray());
  }

  private static PrivateModelJobResultStore store(Path journal, String runSuffix) {
    return store(journal, runSuffix, "ontology-reading");
  }

  private static PrivateModelJobResultStore store(Path journal, String runSuffix, String phase) {
    try {
      Files.createDirectories(journal);
      return new PrivateModelJobResultStore(
          journal.toRealPath(),
          new AnalysisRunId("analysis-run:" + sha256(runSuffix)),
          phase);
    } catch (IOException failure) {
      throw new AssertionError(failure);
    }
  }

  private static void assertReadingBudget(
      ObjectNode snapshot,
      int reservedStarts,
      int observedStarts,
      int inFlight,
      int maxStarts,
      int maxConcurrency) {
    assertThat(snapshot.path("schemaVersion").asText())
        .isEqualTo("ontology-reading-budget-snapshot-v2");
    assertThat(snapshot.path("reservedStarts").asInt()).isEqualTo(reservedStarts);
    assertThat(snapshot.path("observedStarts").asInt()).isEqualTo(observedStarts);
    assertThat(snapshot.path("inFlight").asInt()).isEqualTo(inFlight);
    assertThat(snapshot.path("maxStarts").asInt()).isEqualTo(maxStarts);
    assertThat(snapshot.path("maxConcurrency").asInt()).isEqualTo(maxConcurrency);
  }

  private static void assertLimitDriftRejected(
      PrivateModelJobResultStore store,
      String sourceBasisSha256,
      ReadingBudgetBinding original,
      int maxStarts,
      int maxConcurrency,
      String label) {
    ReadingBudgetBinding drift;
    try {
      drift =
          store.bindOntologyReadingBudget(
              sourceBasisSha256, ENTRY_IDS, maxStarts, maxConcurrency);
    } catch (RuntimeException rejectedAtBind) {
      return;
    }
    assertThat(drift.cohortId()).isEqualTo(original.cohortId());
    try {
      store.ontologyReadingBudget(drift);
      assertThatThrownBy(
              () ->
                  store.reserveOntologyReadingStart(
                      drift, requestKey("limit-drift-" + label)))
          .isInstanceOf(RuntimeException.class);
    } catch (RuntimeException rejectedAtRead) {
      // The contract permits limit drift to fail at bind, read, or reserve admission.
    }
  }

  private static Object raceReservation(
      CyclicBarrier gate,
      PrivateModelJobResultStore store,
      ReadingBudgetBinding binding,
      String requestKey)
      throws Exception {
    gate.await(5, TimeUnit.SECONDS);
    try {
      return store.reserveOntologyReadingStart(binding, requestKey);
    } catch (RuntimeException rejection) {
      return rejection;
    }
  }

  @Test void nativeSupplementalSlotKeepsOriginalThreeAndUsesSamePhysicalBudget(@org.junit.jupiter.api.io.TempDir Path directory) throws Exception {
    var f=supplementalFixture(directory);Object token=supplementalMethod("bindOntologySupplementalCorrectionAllowance",ReadingBudgetBinding.class,ObjectNode.class).invoke(f.owner,f.budget,f.allowance);
    var snapshot=supplementalMethod("ontologySupplementalCorrectionSnapshot",token.getClass());
    assertThat(((ObjectNode)snapshot.invoke(f.owner,token)).path("usedAttempts").asInt()).isEqualTo(3);
    assertThat(f.owner.ontologyReadingBudget(f.budget).path("reservedStarts").asInt()).isEqualTo(3);
    var reserve=supplementalMethod("reserveOntologySupplementalCorrectionStart",ReadingBudgetBinding.class,token.getClass(),String.class,String.class,String.class);
    String fp=sha256("fourth-input"),task="fourth-correction",key=f.owner.ontologyReadingAttemptKey("ontology-refinement",task,fp);
    reserve.invoke(f.owner,f.budget,token,key,task,fp);
    assertThat(((ObjectNode)snapshot.invoke(f.owner,token)).path("usedAttempts").asInt()).isEqualTo(4);
    assertThat(f.owner.ontologyRefinementRecordAttemptSnapshot(f.stable,3).path("usedAttempts").asInt()).isEqualTo(3);
    assertThatThrownBy(()->f.owner.ontologyRefinementRecordAttemptSnapshot(f.stable,4)).isInstanceOf(IllegalArgumentException.class);
    assertThat(f.owner.ontologyReadingBudget(f.budget).path("reservedStarts").asInt()).isEqualTo(4);
    assertThatThrownBy(()->reserve.invoke(f.owner,f.budget,token,sha256("fifth"),"fifth",sha256("fifth-input"))).hasCauseInstanceOf(IllegalStateException.class);
    var origin=(java.util.Optional<?>)supplementalMethod("ontologySupplementalCorrectionOrigin",token.getClass()).invoke(f.owner,token);
    assertThat(origin).isPresent();assertThat(((ObjectNode)origin.orElseThrow()).path("round").asInt()).isEqualTo(4);
  }

  @Test void supplementalAuthorityCannotMoveStoreSourceGrantOrHistory(@org.junit.jupiter.api.io.TempDir Path directory) throws Exception {
    var f=supplementalFixture(directory);var bind=supplementalMethod("bindOntologySupplementalCorrectionAllowance",ReadingBudgetBinding.class,ObjectNode.class);
    Object token=bind.invoke(f.owner,f.budget,f.allowance);var changed=f.allowance.deepCopy().put("authorizationSha256",sha256("different-grant"));
    assertThatThrownBy(()->bind.invoke(f.owner,f.budget,changed)).hasCauseInstanceOf(IllegalStateException.class);
    var foreign=store(directory.resolve("foreign"),"foreign","ontology-refinement");
    assertThatThrownBy(()->supplementalMethod("ontologySupplementalCorrectionSnapshot",token.getClass()).invoke(foreign,token)).hasCauseInstanceOf(IllegalStateException.class);
    var drift=f.allowance.deepCopy().put("baseHistorySha256",sha256("wrong-history"));
    assertThatThrownBy(()->bind.invoke(f.owner,f.budget,drift)).hasCauseInstanceOf(IllegalStateException.class);
    assertThat(f.owner.ontologyReadingBudget(f.budget).path("reservedStarts").asInt()).isEqualTo(3);
  }

  @Test void supplementalSlotRequiresKnownCompletedOriginalHistory(@org.junit.jupiter.api.io.TempDir Path directory) throws Exception {
    var f=supplementalFixture(directory);String task="original-3";var failed=com.fasterxml.jackson.databind.node.JsonNodeFactory.instance.objectNode().put("taskKey",task);failed.putObject("metadata").put("inputFingerprint",sha256("input-3")).put("requestStarted",true).put("requestEnded",false);
    // An isolated unknown-history fixture: never rewrite a real journal or an immutable outcome.
    Path outcome=Files.walk(directory).filter(p->p.getFileName().toString().equals("ontology-outcome.json")&&p.getParent().getFileName().toString().equals(task)).findFirst().orElseThrow();
    Files.write(outcome,CODEC.encodeCanonical(failed).copyToByteArray());
    assertThatThrownBy(()->supplementalMethod("bindOntologySupplementalCorrectionAllowance",ReadingBudgetBinding.class,ObjectNode.class).invoke(f.owner,f.budget,f.allowance)).hasCauseInstanceOf(IllegalStateException.class);
    assertThat(f.owner.ontologyReadingBudget(f.budget).path("reservedStarts").asInt()).isEqualTo(3);
  }

  @Test void twoOwnersCompeteForOneOriginalStableSupplementalSlot(@org.junit.jupiter.api.io.TempDir Path directory) throws Exception {
    var f=supplementalFixture(directory);var issue=supplementalMethod("bindOntologySupplementalCorrectionAllowance",ReadingBudgetBinding.class,ObjectNode.class);Object first=issue.invoke(f.owner,f.budget,f.allowance);
    var other=store(directory,"other-run","ontology-refinement");Object second=supplementalMethod("reopenOntologySupplementalCorrectionAllowance",ReadingBudgetBinding.class,ObjectNode.class).invoke(other,f.budget,f.allowance);
    var reserve=supplementalMethod("reserveOntologySupplementalCorrectionStart",ReadingBudgetBinding.class,first.getClass(),String.class,String.class,String.class);
    var barrier=new CyclicBarrier(2);var pool=Executors.newFixedThreadPool(2);
    try {var one=pool.submit(()->{barrier.await();try{String fp=sha256("race-a");reserve.invoke(f.owner,f.budget,first,f.owner.ontologyReadingAttemptKey("ontology-refinement","race-a",fp),"race-a",fp);return true;}catch(java.lang.reflect.InvocationTargetException rejected){return false;}});
      var two=pool.submit(()->{barrier.await();try{String fp=sha256("race-b");reserve.invoke(other,f.budget,second,other.ontologyReadingAttemptKey("ontology-refinement","race-b",fp),"race-b",fp);return true;}catch(java.lang.reflect.InvocationTargetException rejected){return false;}});
      assertThat((one.get(10,TimeUnit.SECONDS)?1:0)+(two.get(10,TimeUnit.SECONDS)?1:0)).isEqualTo(1);
    }finally{pool.shutdownNow();}
    assertThat(f.owner.ontologyReadingBudget(f.budget).path("reservedStarts").asInt()).isEqualTo(4);
  }

  @Test void twoJvmsCannotTakeTwoSupplementalSlotsForTheSameOriginalStable(@org.junit.jupiter.api.io.TempDir Path directory) throws Exception {
    var f=supplementalFixture(directory);f.owner.bindOntologySupplementalCorrectionAllowance(f.budget,f.allowance);
    Path descriptor=directory.resolve("descriptor.json");Files.write(descriptor,CODEC.encodeCanonical(f.allowance).copyToByteArray());
    String javaBinary=Path.of(System.getProperty("java.home"),"bin","java").toString(),cp=System.getProperty("surefire.test.class.path",System.getProperty("java.class.path"));
    var first=new ProcessBuilder(javaBinary,"-Xmx128m","-cp",cp,SupplementalClaimProcess.class.getName(),directory.toString(),descriptor.toString(),"process-a").redirectErrorStream(true).start();
    var second=new ProcessBuilder(javaBinary,"-Xmx128m","-cp",cp,SupplementalClaimProcess.class.getName(),directory.toString(),descriptor.toString(),"process-b").redirectErrorStream(true).start();
    try {assertThat(first.waitFor(20,TimeUnit.SECONDS)).isTrue();assertThat(second.waitFor(20,TimeUnit.SECONDS)).isTrue();
      String a=new String(first.getInputStream().readAllBytes(),java.nio.charset.StandardCharsets.UTF_8),b=new String(second.getInputStream().readAllBytes(),java.nio.charset.StandardCharsets.UTF_8);
      assertThat(first.exitValue()).as(a).isZero();assertThat(second.exitValue()).as(b).isZero();
      assertThat((a.contains("CLAIMED")?1:0)+(b.contains("CLAIMED")?1:0)).isEqualTo(1);
    }finally {first.destroyForcibly();second.destroyForcibly();}
    assertThat(f.owner.ontologyReadingBudget(f.budget).path("reservedStarts").asInt()).isEqualTo(4);
  }
  public static final class SupplementalClaimProcess {
    public static void main(String[] args) throws Exception {
      var owner=store(Path.of(args[0]),args[2],"ontology-refinement");
      var descriptor=(ObjectNode)CODEC.parseStrictJson(ImmutableBytes.copyOf(Files.readAllBytes(Path.of(args[1]))));
      var token=owner.reopenOntologySupplementalCorrectionAllowance(descriptor);
      var budget=owner.reopenOntologyReadingBudget(token.descriptor().path("cohortId").asText(),token.descriptor().path("sourceBasisSha256").asText(),ENTRY_IDS,8,2);
      String fp=sha256(args[2]);
      try {owner.reserveOntologySupplementalCorrectionStart(budget,token,owner.ontologyReadingAttemptKey("ontology-refinement",args[2],fp),args[2],fp);System.out.println("CLAIMED");}
      catch(IllegalStateException rejected){System.out.println("REJECTED");}
    }
  }

  private static java.lang.reflect.Method supplementalMethod(String name,Class<?>... types) {
    try{return PrivateModelJobResultStore.class.getMethod(name,types);}catch(NoSuchMethodException missing){throw new AssertionError("Original three-round contract lacks a protected supplemental slot: "+name,missing);}
  }
  private record SupplementalFixture(PrivateModelJobResultStore owner,ReadingBudgetBinding budget,ObjectNode allowance,String stable) {}
  private static SupplementalFixture supplementalFixture(Path directory) throws Exception {
    var owner=store(directory,"supplement-owner","ontology-refinement");var budget=owner.bindOntologyReadingBudget(sourceSha("supplement-source"),ENTRY_IDS,8,2);String stable=sha256("original-stable");
    var origins=com.fasterxml.jackson.databind.node.JsonNodeFactory.instance.arrayNode();
    for(int r=1;r<=3;r++){String task="original-"+r,fp=sha256("input-"+r),key=owner.ontologyReadingAttemptKey("ontology-refinement",task,fp);owner.reserveOntologyReadingRecordStart(budget,stable,r,key,task,fp);owner.observeOntologyReadingStart(budget,key);owner.finishOntologyReadingStart(budget,key,true);var outcome=com.fasterxml.jackson.databind.node.JsonNodeFactory.instance.objectNode().put("taskKey",task);outcome.putObject("metadata").put("inputFingerprint",fp).put("requestStarted",true).put("requestEnded",true);owner.writeOntologyOutcome(task,outcome);origins.add(owner.ontologyRefinementRecordAttemptOrigin(stable,r,3).orElseThrow());}
    String receipt=sha256("original-native-receipt");owner.bindOntologyNativeRecordCorrectionAnchor(budget,budget.sourceBasisSha256(),"task:original","metrics","/ontology/metrics/0",receipt,stable);
    var history=com.fasterxml.jackson.databind.node.JsonNodeFactory.instance.objectNode();history.set("snapshot",owner.ontologyRefinementRecordAttemptSnapshot(stable,3));history.set("origins",origins);
    var allowance=com.fasterxml.jackson.databind.node.JsonNodeFactory.instance.objectNode().put("schemaVersion","ontology-native-supplemental-correction-allowance").put("stableIdentity",stable).put("cohortId",budget.cohortId()).put("sourceBasisSha256",budget.sourceBasisSha256()).put("originalTaskRef","task:original").put("category","metrics").put("path","/ontology/metrics/0").put("originalSourceReceiptSha256",receipt).put("baseHistorySha256",sha256(CODEC.encodeCanonical(history).copyToByteArray())).put("authorizationSha256",sha256("approved-one-extra")).put("mechanismGateSha256",sha256("actual-negative-positive-gate"));
    return new SupplementalFixture(owner,budget,allowance,stable);
  }

  private static String sourceSha(String label) {
    return sha256("source-basis:" + label);
  }

  private static String requestKey(String label) {
    return sha256("request:" + label);
  }

  private static String sha256(String value) {
    try {
      return java.util.HexFormat.of()
          .formatHex(
              MessageDigest.getInstance("SHA-256")
                  .digest(value.getBytes(StandardCharsets.UTF_8)));
    } catch (java.security.NoSuchAlgorithmException impossible) {
      throw new AssertionError(impossible);
    }
  }

  private static String sha256(byte[] value) {
    try {
      return java.util.HexFormat.of()
          .formatHex(MessageDigest.getInstance("SHA-256").digest(value));
    } catch (java.security.NoSuchAlgorithmException impossible) {
      throw new AssertionError(impossible);
    }
  }
}
