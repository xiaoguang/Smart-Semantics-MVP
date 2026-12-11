package org.sourceanalysis.app.runtime.modeljob;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.sourceanalysis.app.artifact.AnalysisRunId;
import org.sourceanalysis.app.artifact.CanonicalJsonCodec;
import org.sourceanalysis.app.runtime.modeljob.PrivateModelJobResultStore.ReadingBudgetBinding;

/** Real Store events across sealed campaigns; no Provider or business answers. */
class PrivateOntologySupplementalHistoryTest {
  private static final CanonicalJsonCodec JSON = new CanonicalJsonCodec();
  private static final JsonNodeFactory N = JsonNodeFactory.instance;
  private static final List<String> ENTRIES = List.of("entry:one");
  @TempDir Path directory;

  @Test void threeSuccessiveCampaignsAuthenticateTheirOwnCompletedOriginsWithoutRewritingHistory()
      throws Exception {
    Fixture f = fixture(directory, true, false);
    Map<String, String> before = budgetFiles(directory);
    var ordinary = f.store.ontologyRefinementRecordAttemptSnapshot(f.stable, 3);
    assertThatCode(() -> f.store.bindOntologySupplementalCorrectionAllowance(f.current(), f.allowance))
        .doesNotThrowAnyException();
    var token = f.store.reopenOntologySupplementalCorrectionAllowance(f.allowance);
    assertThat(f.store.reopenOntologySupplementalCorrectionAllowance(f.allowance).descriptor())
        .isEqualTo(token.descriptor());
    assertThat(f.store.ontologySupplementalCorrectionSnapshot(token).path("usedAttempts").asInt())
        .isEqualTo(3);
    assertThat(f.store.ontologyRefinementRecordAttemptSnapshot(f.stable, 3)).isEqualTo(ordinary);
    assertThat(budgetFiles(directory)).isEqualTo(before);
  }

  @Test void sameSourceUnrelatedBudgetCannotSupplyAnOrdinaryOrigin() throws Exception {
    Fixture f = fixture(directory, true, true);
    assertRejectedWithoutAllowance(f, f.current(), f.allowance);
  }

  @Test void descendantBudgetCannotSupplyAnOriginToItsAncestorAllowance() throws Exception {
    Fixture f = fixture(directory, true, false);
    ReadingBudgetBinding parent = f.budgets.get(1);
    assertRejectedWithoutAllowance(f, parent, f.allowance.deepCopy().put("cohortId", parent.cohortId()));
  }

  @Test void sealedAncestorTerminalOrSnapshotDriftCannotAuthorizeTheExtraRound() throws Exception {
    for (String fault : List.of("finished", "observed", "snapshot")) {
      Fixture f = fixture(directory.resolve(fault), true, false);
      String key = fault.equals("snapshot") ? sha("auxiliary-physical") : f.keys.get(0);
      String event = fault.equals("finished") ? "finished" : "observed";
      Files.delete(budgetDirectory(f.root, f.budgets.get(0)).resolve(event).resolve(key + ".json"));
      assertRejectedWithoutAllowance(f, f.current(), f.allowance);
    }
  }

  @Test void onePhysicalOriginCannotBorrowEventsFromTwoAdmittedCohorts() throws Exception {
    Fixture f = fixture(directory, true, false);
    String key = f.keys.get(0);
    f.store.reserveOntologyReadingStart(f.current(), key, stableLogical(f.stable));
    f.store.observeOntologyReadingStart(f.current(), key);
    f.store.finishOntologyReadingStart(f.current(), key, true);
    assertRejectedWithoutAllowance(f, f.current(), f.allowance);
  }

  @Test void currentOwnerWithWrongLogicalIdentityCannotUseItsCompletedEvent() throws Exception {
    Fixture f = fixture(directory, true, false);
    Path start = budgetDirectory(f.root, f.current()).resolve("starts").resolve(f.keys.get(2) + ".json");
    ObjectNode changed = (ObjectNode) JSON.parseStrictJson(
        org.sourceanalysis.app.artifact.ImmutableBytes.copyOf(Files.readAllBytes(start)));
    changed.put("logicalRequestKey", sha("different-stable"));
    Files.write(start, JSON.encodeCanonical(changed).copyToByteArray());
    assertRejectedWithoutAllowance(f, f.current(), f.allowance);
  }

  @Test void legacySingleCampaignStillAuthenticatesWithoutAdditionalHistoryEvents() throws Exception {
    Fixture f = fixture(directory, false, false);
    Map<String, String> before = budgetFiles(directory);
    var token = f.store.bindOntologySupplementalCorrectionAllowance(f.current(), f.allowance);
    assertThat(f.store.ontologySupplementalCorrectionSnapshot(token).path("usedAttempts").asInt())
        .isEqualTo(3);
    assertThat(budgetFiles(directory)).isEqualTo(before);
  }

  @Test void authorizedDispatchSuccessorKeepsTheSameFourthSlotAndCannotBecomeAFifth() throws Exception {
    Fixture f = fixture(directory, true, false);
    var token = f.store.bindOntologySupplementalCorrectionAllowance(f.current(), f.allowance);
    var next = child(f.store, f.current(), f.root, "fourth-dispatch");
    Map<String, String> history = budgetFiles(f.root);
    String task = "fourth", fp = sha("fourth-input");
    String key = f.store.ontologyReadingAttemptKey("ontology-refinement", task, fp);
    f.store.reserveOntologySupplementalCorrectionStart(next, token, key, task, fp);
    f.store.observeOntologyReadingStart(next, key);
    f.store.finishOntologyReadingStart(next, key, true);
    assertThat(f.store.ontologyRefinementRecordAttemptSnapshot(f.stable, 3).path("usedAttempts").asInt())
        .isEqualTo(3);
    assertThat(f.store.ontologySupplementalCorrectionSnapshot(token).path("usedAttempts").asInt())
        .isEqualTo(4);
    for (var file : history.entrySet())
      assertThat(budgetFiles(f.root).get(file.getKey())).as(file.getKey()).isEqualTo(file.getValue());
    var fifth = child(f.store, next, f.root, "fifth-dispatch");
    String fifthFp = sha("fifth-input");
    assertThatThrownBy(() -> f.store.reserveOntologySupplementalCorrectionStart(fifth, token,
        f.store.ontologyReadingAttemptKey("ontology-refinement", "fifth", fifthFp), "fifth", fifthFp))
        .isInstanceOf(IllegalStateException.class);
    assertThat(f.store.ontologyReadingBudget(fifth).path("reservedStarts").asInt()).isZero();
  }

  private static void assertRejectedWithoutAllowance(Fixture f, ReadingBudgetBinding budget,
      ObjectNode allowance) throws Exception {
    Map<String, String> before = budgetFiles(f.root);
    assertThatThrownBy(() -> f.store.bindOntologySupplementalCorrectionAllowance(budget, allowance))
        .isInstanceOf(IllegalStateException.class);
    Path supplemental = f.root.resolve("ontology-refinement-supplemental-corrections").resolve(f.stable);
    assertThat(Files.exists(supplemental.resolve("allowance.json"))).isFalse();
    assertThat(Files.exists(supplemental.resolve("slot.json"))).isFalse();
    assertThat(budgetFiles(f.root)).isEqualTo(before);
  }

  private record Fixture(Path root, PrivateModelJobResultStore store, List<ReadingBudgetBinding> budgets,
      List<String> keys, ObjectNode allowance, String stable) {
    ReadingBudgetBinding current() { return budgets.get(budgets.size() - 1); }
  }

  private static Fixture fixture(Path root, boolean campaigns, boolean unrelatedSecond) throws Exception {
    Files.createDirectories(root);
    var owner = store(root, "allowance-owner");
    String stable = sha("stable-record"), source = sha("source"), receipt = sha("original-receipt");
    ReadingBudgetBinding current = owner.bindOntologyReadingBudget(source, ENTRIES, 8, 1);
    List<ReadingBudgetBinding> budgets = new ArrayList<>();
    List<String> keys = new ArrayList<>();
    var origins = N.arrayNode();
    for (int round = 1; round <= 3; round++) {
      ReadingBudgetBinding actual = current;
      if (campaigns && round > 1) {
        if (unrelatedSecond && round == 2)
          actual = owner.bindOntologyReadingBudget(source, List.of("entry:unrelated"), 9, 1);
        else actual = current = child(owner, current, root, "round-" + round);
      }
      budgets.add(actual);
      var producer = store(root, "round-" + round);
      String task = "original-" + round, fp = sha("input-" + round);
      String key = producer.ontologyReadingAttemptKey("ontology-refinement", task, fp);
      keys.add(key);
      producer.reserveOntologyReadingRecordStart(actual, stable, round, key, task, fp);
      producer.observeOntologyReadingStart(actual, key);
      producer.finishOntologyReadingStart(actual, key, true);
      ObjectNode outcome = N.objectNode().put("taskKey", task);
      outcome.putObject("metadata").put("inputFingerprint", fp)
          .put("requestStarted", true).put("requestEnded", true);
      producer.writeOntologyOutcome(task, outcome);
      origins.add(owner.ontologyRefinementRecordAttemptOrigin(stable, round, 3).orElseThrow());
      if (round == 1) {
        String auxiliary = sha("auxiliary-physical");
        owner.reserveOntologyReadingStart(actual, auxiliary, sha("auxiliary-logical"));
        owner.observeOntologyReadingStart(actual, auxiliary);
        owner.finishOntologyReadingStart(actual, auxiliary, true);
      }
    }
    owner.bindOntologyNativeRecordCorrectionAnchor(current, source, "task:original", "relations",
        "/ontology/relations/0", receipt, stable);
    ObjectNode history = N.objectNode();
    history.set("snapshot", owner.ontologyRefinementRecordAttemptSnapshot(stable, 3));
    history.set("origins", origins);
    ObjectNode allowance = N.objectNode().put("schemaVersion", "ontology-native-supplemental-correction-allowance")
        .put("stableIdentity", stable).put("cohortId", current.cohortId()).put("sourceBasisSha256", source)
        .put("originalTaskRef", "task:original").put("category", "relations").put("path", "/ontology/relations/0")
        .put("originalSourceReceiptSha256", receipt).put("baseHistorySha256", hash(history))
        .put("authorizationSha256", sha("approved-fourth")).put("mechanismGateSha256", sha("validated-fix"));
    return new Fixture(root, owner, budgets, keys, allowance, stable);
  }

  private static ReadingBudgetBinding child(PrivateModelJobResultStore owner, ReadingBudgetBinding parent,
      Path root, String label) throws Exception {
    ObjectNode grant = N.objectNode().put("schemaVersion", "ontology-authorized-reading-campaign")
        .put("authorizationId", sha(label)).put("journalRootSha256", sha(root.toRealPath().toString()))
        .put("sourceBasisSha256", parent.sourceBasisSha256()).put("priorCohortId", parent.cohortId())
        .put("priorSnapshotSha256", hash(owner.ontologyReadingBudget(parent)))
        .put("maxNewStarts", 8).put("maxConcurrency", 1);
    parent.entryIds().forEach(grant.putArray("entryIds")::add);
    return owner.bindAuthorizedReadingCampaign(parent, grant);
  }

  private static Map<String, String> budgetFiles(Path root) throws Exception {
    Map<String, String> hashes = new LinkedHashMap<>();
    Path budgets = root.resolve("ontology-reading-budgets-v2");
    try (var files = Files.walk(budgets)) {
      for (Path file : files.filter(Files::isRegularFile).sorted().toList())
        hashes.put(budgets.relativize(file).toString(), sha(Files.readAllBytes(file)));
    }
    return hashes;
  }

  private static Path budgetDirectory(Path root, ReadingBudgetBinding budget) {
    return root.resolve("ontology-reading-budgets-v2").resolve(budget.cohortId());
  }

  private static PrivateModelJobResultStore store(Path root, String owner) throws Exception {
    return new PrivateModelJobResultStore(root.toRealPath(), AnalysisRunId.parse("analysis-run:" + sha(owner)),
        "ontology-refinement");
  }

  private static String stableLogical(String stable) throws Exception {
    return hash(N.objectNode().put("domain", "ontology-reading-record-logical-task-v1").put("stableIdentity", stable));
  }

  private static String hash(ObjectNode value) throws Exception { return sha(JSON.encodeCanonical(value).copyToByteArray()); }
  private static String sha(String value) throws Exception { return sha(value.getBytes(StandardCharsets.UTF_8)); }
  private static String sha(byte[] bytes) throws Exception {
    return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
  }
}
