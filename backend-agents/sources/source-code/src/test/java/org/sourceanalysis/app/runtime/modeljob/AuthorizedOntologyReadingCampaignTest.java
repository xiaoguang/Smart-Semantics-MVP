package org.sourceanalysis.app.runtime.modeljob;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.lang.reflect.InvocationTargetException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.sourceanalysis.app.artifact.AnalysisRunId;
import org.sourceanalysis.app.artifact.CanonicalJsonCodec;
import org.sourceanalysis.app.runtime.modeljob.PrivateModelJobResultStore.ReadingBudgetBinding;

/** Actual Store reservations only; no Provider or business reading is constructed. */
class AuthorizedOntologyReadingCampaignTest {
  @TempDir Path directory;
  private static final CanonicalJsonCodec JSON = new CanonicalJsonCodec();

  @Test void authenticatedPredispatchCompletionFreesOnlyConcurrencyAndKeepsSpentSlot() throws Exception {
    Path root = Files.createDirectory(directory.resolve("preflight-journal"));
    var store = store(root, "old-owner"); var budget = store.bindOntologyReadingBudget(sha("source"), List.of("entry-a"), 4, 1);
    String key = sha("preflight-physical"), logical = sha("preflight-logical");
    store.reserveOntologyReadingStart(budget, key, logical);
    assertThatThrownBy(() -> store.reserveOntologyReadingStart(budget, sha("next"), sha("next-logical"))).hasMessageContaining("CONCURRENCY");
    Path limits = root.resolve("ontology-reading-budgets-v2").resolve(budget.cohortId()).resolve("limits.json"); byte[] originalLimits = Files.readAllBytes(limits);
    java.lang.reflect.Method finish;
    try { finish = PrivateModelJobResultStore.class.getMethod("finishProvenOntologyPreDispatchRejection", ReadingBudgetBinding.class, String.class, String.class, String.class); }
    catch (NoSuchMethodException missing) { throw new AssertionError("A certified legacy preflight must close only its exact unobserved reservation", missing); }
    var verify = PrivateModelJobResultStore.class.getMethod("verifyOntologyPreDispatchReservation", ReadingBudgetBinding.class, String.class, String.class);
    verify.invoke(store, budget, key, logical);
    assertThat(store.ontologyReadingBudget(budget).path("inFlight").asInt()).isEqualTo(1);
    assertThatThrownBy(() -> finish.invoke(store, budget, key, sha("wrong-logical"), sha("proof"))).hasCauseInstanceOf(IllegalStateException.class);
    finish.invoke(store, budget, key, logical, sha("proof"));
    finish.invoke(store, budget, key, logical, sha("proof"));
    assertThat(store.ontologyReadingBudget(budget).path("reservedStarts").asInt()).isEqualTo(1);
    assertThat(store.ontologyReadingBudget(budget).path("observedStarts").asInt()).isZero();
    assertThat(store.ontologyReadingBudget(budget).path("inFlight").asInt()).isZero();
    assertThat(Files.readAllBytes(limits)).containsExactly(originalLimits);
    assertThatThrownBy(() -> finish.invoke(store, budget, key, logical, sha("different-proof"))).hasCauseInstanceOf(IllegalStateException.class);
    String actual = sha("actual-physical"), actualLogical = sha("actual-logical");
    store.reserveOntologyReadingStart(budget, actual, actualLogical); store.observeOntologyReadingStart(budget, actual);
    assertThatThrownBy(() -> finish.invoke(store, budget, actual, actualLogical, sha("proof"))).hasCauseInstanceOf(IllegalStateException.class);
    assertThat(store.ontologyReadingBudget(budget).path("inFlight").asInt()).isEqualTo(1);
    assertThatThrownBy(() -> finish.invoke(store, budget, sha("missing"), logical, sha("proof"))).hasCauseInstanceOf(IllegalStateException.class);
  }

  @Test void sealedParentRejectsLateObservationAndKeepsExistingEventsIdempotent()throws Exception {
    Path root=Files.createDirectory(directory.resolve("sealed-observation"));var store=store(root,"owner");var prior=store.bindOntologyReadingBudget(sha("source"),List.of("entry-a"),4,1);String physical=sha("finished-unobserved");store.reserveOntologyReadingStart(prior,physical);store.finishOntologyReadingStart(prior,physical,true);
    var bound=bind(store,prior,grant(store,prior,root,"approved",2));var before=store.ontologyReadingBudget(prior);
    assertThatThrownBy(()->store.observeOntologyReadingStart(prior,physical)).hasMessageContaining("SEALED");
    store.finishOntologyReadingStart(prior,physical,true);assertThat(store.ontologyReadingBudget(prior)).isEqualTo(before);
    assertThat(store.reopenOntologyReadingBudget(bound.cohortId(),bound.sourceBasisSha256(),bound.entryIds(),bound.maxStarts(),bound.maxConcurrency()).cohortId()).isEqualTo(bound.cohortId());
  }

  @Test void explicitSegmentPreservesHistoryAndIsSharedAcrossRuns() throws Exception {
    Path root = Files.createDirectory(directory.resolve("journal"));
    var store = store(root, "first");
    var old = store.bindOntologyReadingBudget(sha("source"), List.of("entry-a"), 3, 1);
    complete(store, old, "historical");
    Path limits = root.resolve("ontology-reading-budgets-v2").resolve(old.cohortId()).resolve("limits.json");
    byte[] before = Files.readAllBytes(limits);
    ObjectNode grant = grant(store, old, root, "approved", 2);
    var campaign = bind(store, old, grant);
    assertThat(campaign.cohortId()).isNotEqualTo(old.cohortId());
    assertThatThrownBy(() -> complete(store, old, "late-old-start"))
        .isInstanceOf(IllegalStateException.class).hasMessageContaining("SEALED");
    complete(store, campaign, "new-a");
    complete(store, campaign, "new-b");
    assertThat(Files.readAllBytes(limits)).containsExactly(before);
    assertThat(store.ontologyReadingBudget(old).path("reservedStarts").asInt()).isEqualTo(1);
    var reopened = store(root, "different-run");
    var same = bind(reopened, reopened.bindOntologyReadingBudget(sha("source"), List.of("entry-a"), 3, 1), grant);
    assertThat(same.cohortId()).isEqualTo(campaign.cohortId());
    assertThat(reopened.ontologyReadingBudget(same).path("reservedStarts").asInt()).isEqualTo(2);
    assertThatThrownBy(() -> complete(reopened, same, "third-new-start"))
        .isInstanceOf(IllegalStateException.class).hasMessageContaining("EXHAUSTED");
  }

  @Test void frozenCampaignIdentityReopensWithoutAllocatingAnotherSegment() throws Exception {
    Path root = Files.createDirectory(directory.resolve("journal"));
    var store = store(root, "initial");
    var prior = store.bindOntologyReadingBudget(sha("source"), List.of("entry-a"), 3, 1);
    var campaign = bind(store, prior, grant(store, prior, root, "approved", 2));
    complete(store, campaign, "one");
    var fresh = store(root, "fresh-reader");
    java.lang.reflect.Method method;
    try { method = PrivateModelJobResultStore.class.getMethod("reopenOntologyReadingBudget", String.class,
        String.class, List.class, int.class, int.class); }
    catch (NoSuchMethodException absent) { throw new AssertionError("Frozen campaign budget cannot be restored by executor/Reader", absent); }
    ReadingBudgetBinding restored = (ReadingBudgetBinding) method.invoke(fresh, campaign.cohortId(),
        campaign.sourceBasisSha256(), campaign.entryIds(), campaign.maxStarts(), campaign.maxConcurrency());
    assertThat(restored.cohortId()).isEqualTo(campaign.cohortId());
    assertThat(fresh.ontologyReadingBudget(restored).path("reservedStarts").asInt()).isEqualTo(1);
    assertThatThrownBy(() -> method.invoke(fresh, campaign.cohortId(), sha("other-source"), campaign.entryIds(), 2, 1))
        .hasCauseInstanceOf(RuntimeException.class);
    Path missing = root.resolve("ontology-reading-budgets-v2").resolve("f".repeat(64));
    assertThatThrownBy(() -> method.invoke(fresh, "f".repeat(64), sha("source"), List.of("entry-a"), 2, 1))
        .hasCauseInstanceOf(RuntimeException.class);
    assertThat(Files.exists(missing)).isFalse();
    java.lang.reflect.Method frozen;
    try { frozen = PrivateModelJobResultStore.class.getMethod("bindFrozenOntologyReadingBudget", String.class,
        String.class, List.class, int.class, int.class); }
    catch (NoSuchMethodException absent) { throw new AssertionError("Frozen executor binding cannot select an authorized campaign", absent); }
    ReadingBudgetBinding routed = (ReadingBudgetBinding) frozen.invoke(fresh, campaign.cohortId(),
        campaign.sourceBasisSha256(), campaign.entryIds(), campaign.maxStarts(), campaign.maxConcurrency());
    assertThat(routed.cohortId()).isEqualTo(campaign.cohortId());
    var legacy = fresh.bindOntologyReadingBudget(sha("new-legacy-source"), List.of("entry-new"), 2, 1);
    assertThat(((ReadingBudgetBinding) frozen.invoke(fresh, legacy.cohortId(), legacy.sourceBasisSha256(),
        legacy.entryIds(), legacy.maxStarts(), legacy.maxConcurrency())).cohortId()).isEqualTo(legacy.cohortId());
  }

  @Test void readonlyAuthorizedReopenCannotCreateOrRegrantAnAllowance() throws Exception {
    Path root=Files.createDirectory(directory.resolve("readonly-campaign"));
    var store=store(root,"reader");
    var prior=store.bindOntologyReadingBudget(sha("source"),List.of("entry-a"),3,1);
    store.ontologyReadingBudget(prior);
    var grant=grant(store,prior,root,"approved",2);
    java.lang.reflect.Method reopen;
    try{reopen=PrivateModelJobResultStore.class.getMethod("reopenAuthorizedReadingCampaign",ReadingBudgetBinding.class,ObjectNode.class);}
    catch(NoSuchMethodException missing){throw new AssertionError("Native query must reopen the exact grant without creating a campaign",missing);}
    long before;
    try(var files=Files.walk(root)){before=files.count();}
    assertThatThrownBy(()->reopen.invoke(store,prior,grant)).hasCauseInstanceOf(RuntimeException.class);
    try(var files=Files.walk(root)){assertThat(files.count()).isEqualTo(before);}
    var bound=bind(store,prior,grant);
    var restored=(ReadingBudgetBinding)reopen.invoke(store,prior,grant);
    assertThat(restored.cohortId()).isEqualTo(bound.cohortId());
    assertThat(store.ontologyReadingBudget(restored).path("reservedStarts").asInt()).isZero();
    var changed=grant.deepCopy().put("maxNewStarts",3);
    assertThatThrownBy(()->reopen.invoke(store,prior,changed)).hasCauseInstanceOf(RuntimeException.class);
  }

  @Test void copiedRootChangedGrantAndSiblingForkCannotCreateExtraAllowance() throws Exception {
    Path root = Files.createDirectory(directory.resolve("journal"));
    var store = store(root, "first");
    var old = store.bindOntologyReadingBudget(sha("source"), List.of("entry-a"), 3, 1);
    store.ontologyReadingBudget(old);
    ObjectNode grant = grant(store, old, root, "approved", 2);
    bind(store, old, grant);
    ObjectNode changed = grant.deepCopy().put("maxNewStarts", 3);
    assertThatThrownBy(() -> bind(store, old, changed)).isInstanceOf(RuntimeException.class);
    ObjectNode sibling = grant.deepCopy().put("authorizationId", sha("sibling"));
    assertThatThrownBy(() -> bind(store, old, sibling)).isInstanceOf(RuntimeException.class);
    Path copied = Files.createDirectory(directory.resolve("copied"));
    var other = store(copied, "copied");
    var otherOld = other.bindOntologyReadingBudget(sha("source"), List.of("entry-a"), 3, 1);
    assertThatThrownBy(() -> bind(other, otherOld, grant)).isInstanceOf(RuntimeException.class);
    assertThat(Files.exists(copied.resolve("ontology-reading-budgets-v2"))).isFalse();
  }

  @Test void unknownParentStartCannotBeHiddenByANewGrant() throws Exception {
    Path root = Files.createDirectory(directory.resolve("unknown-parent"));
    var store = store(root, "unknown");
    var prior = store.bindOntologyReadingBudget(sha("source"), List.of("entry-a"), 3, 1);
    store.reserveOntologyReadingStart(prior, sha("unknown-start"));
    var grant = grant(store, prior, root, "approved", 2);
    assertThatThrownBy(() -> bind(store, prior, grant)).isInstanceOf(IllegalStateException.class)
        .hasMessageContaining("PARENT_CHANGED");
    assertThat(store.ontologyReadingBudget(prior).path("inFlight").asInt()).isEqualTo(1);
    assertThat(Files.exists(root.resolve("ontology-reading-budgets-v2").resolve(prior.cohortId())
        .resolve("sealed-by-campaign.json"))).isFalse();
  }

  @Test void changedAuthorizationFileIsRejectedBeforeReservation() throws Exception {
    Path root = Files.createDirectory(directory.resolve("tampered-grant"));
    var store = store(root, "tamper");
    var prior = store.bindOntologyReadingBudget(sha("source"), List.of("entry-a"), 3, 1);
    var grant = grant(store, prior, root, "approved", 2);
    var binding = bind(store, prior, grant);
    store.ontologyReadingBudget(binding);
    Path auth = root.resolve("ontology-reading-budgets-v2").resolve(binding.cohortId())
        .resolve("campaign-authorization.json");
    Files.write(auth, JSON.encodeCanonical(grant.deepCopy().put("maxNewStarts", 999)).copyToByteArray());
    assertThatThrownBy(() -> complete(store, binding, "unexpected"))
        .isInstanceOf(IllegalStateException.class).hasMessageContaining("AUTHORIZATION_DRIFT");
    try (var starts = Files.list(auth.getParent().resolve("starts"))) {
      assertThat(starts.count()).isZero();
    }
  }

  @Test void lastSlotIsSharedAndAnUnknownStartDoesNotAcquireAnotherSlotOnReopen() throws Exception {
    Path root = Files.createDirectory(directory.resolve("concurrent"));
    var store = store(root, "parent");
    var prior = store.bindOntologyReadingBudget(sha("source"), List.of("entry-a"), 3, 1);
    var grant = grant(store, prior, root, "approved", 1);
    var binding = bind(store, prior, grant);
    var barrier = new java.util.concurrent.CyclicBarrier(2);
    var pool = java.util.concurrent.Executors.newFixedThreadPool(2);
    try {
      java.util.List<java.util.concurrent.Future<Boolean>> results = new java.util.ArrayList<>();
      for (int i = 0; i < 2; i++) {
        final int index = i;
        results.add(pool.submit(() -> {
          var sibling = store(root, "sibling-" + index);
          barrier.await();
          try { sibling.reserveOntologyReadingStart(binding, sha("attempt-" + index)); return true; }
          catch (IllegalStateException exhausted) { return false; }
        }));
      }
      int accepted = 0;
      for (var result : results) if (result.get(5, java.util.concurrent.TimeUnit.SECONDS)) accepted++;
      assertThat(accepted).isEqualTo(1);
    } finally { pool.shutdownNow(); }
    var reopened = bind(store, prior, grant);
    ObjectNode snapshot = store.ontologyReadingBudget(reopened);
    assertThat(snapshot.path("reservedStarts").asInt()).isEqualTo(1);
    assertThat(snapshot.path("observedStarts").asInt()).isZero();
    assertThat(snapshot.path("inFlight").asInt()).isEqualTo(1);
    assertThatThrownBy(() -> complete(store, reopened, "replacement-attempt"))
        .isInstanceOf(IllegalStateException.class).hasMessageContaining("EXHAUSTED");
  }

  @Test void newCampaignDoesNotResetStableCorrectionRounds() throws Exception {
    Path root = Files.createDirectory(directory.resolve("correction-history"));
    var store = store(root, "parent");
    var prior = store.bindOntologyReadingBudget(sha("source"), List.of("entry-a"), 4, 1);
    String stable = sha("same-original-record");
    for (int round = 1; round <= 3; round++) {
      String key = sha("round-" + round);
      store.reserveOntologyReadingRecordStart(prior, stable, round, key, "task-" + round, sha("input-" + round));
      store.observeOntologyReadingStart(prior, key);
      store.finishOntologyReadingStart(prior, key, true);
    }
    var next = bind(store, prior, grant(store, prior, root, "approved", 2));
    assertThatThrownBy(() -> store.reserveNextOntologyReadingRecordStart(next, stable, sha("fourth"), "task-new", sha("new-input")))
        .isInstanceOf(IllegalStateException.class);
    assertThat(store.ontologyRefinementRecordAttemptSnapshot(stable, 3).path("usedAttempts").asInt()).isEqualTo(3);
    assertThat(store.ontologyReadingBudget(next).path("reservedStarts").asInt()).isZero();
  }

  private static ReadingBudgetBinding bind(PrivateModelJobResultStore store, ReadingBudgetBinding prior, ObjectNode grant) throws Exception {
    java.lang.reflect.Method method;
    try { method = PrivateModelJobResultStore.class.getMethod("bindAuthorizedReadingCampaign", ReadingBudgetBinding.class, ObjectNode.class); }
    catch (NoSuchMethodException absent) { throw new AssertionError("Explicit campaign binding is not implemented", absent); }
    try { return (ReadingBudgetBinding) method.invoke(store, prior, grant); }
    catch (InvocationTargetException invalid) {
      if (invalid.getCause() instanceof RuntimeException failure) throw failure;
      throw invalid;
    }
  }

  private static ObjectNode grant(PrivateModelJobResultStore store, ReadingBudgetBinding prior, Path root, String id, int starts) throws Exception {
    ObjectNode value = JsonNodeFactory.instance.objectNode().put("schemaVersion", "ontology-authorized-reading-campaign")
        .put("authorizationId", sha(id)).put("journalRootSha256", sha(root.toRealPath().toString()))
        .put("sourceBasisSha256", prior.sourceBasisSha256()).put("priorCohortId", prior.cohortId())
        .put("priorSnapshotSha256", sha(JSON.encodeCanonical(store.ontologyReadingBudget(prior)).copyToByteArray()))
        .put("maxNewStarts", starts).put("maxConcurrency", 1);
    prior.entryIds().forEach(value.putArray("entryIds")::add);
    return value;
  }

  private static PrivateModelJobResultStore store(Path root, String run) throws Exception {
    return new PrivateModelJobResultStore(root.toRealPath(), AnalysisRunId.parse("analysis-run:" + sha(run)), "ontology-reading");
  }
  private static void complete(PrivateModelJobResultStore store, ReadingBudgetBinding binding, String key) throws Exception {
    String attempt = sha(key);
    store.reserveOntologyReadingStart(binding, attempt);
    store.observeOntologyReadingStart(binding, attempt);
    store.finishOntologyReadingStart(binding, attempt, true);
  }
  private static String sha(String value) throws Exception { return sha(value.getBytes(StandardCharsets.UTF_8)); }
  private static String sha(byte[] value) throws Exception { return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(value)); }
}
