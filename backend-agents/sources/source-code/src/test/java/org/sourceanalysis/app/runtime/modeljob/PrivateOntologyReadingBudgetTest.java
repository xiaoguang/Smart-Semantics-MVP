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
