package org.sourceanalysis.app.analysis.knowledge;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.sourceanalysis.app.artifact.AnalysisRunId;
import org.sourceanalysis.app.artifact.CanonicalJsonCodec;
import org.sourceanalysis.app.runtime.modeljob.PrivateModelJobResultStore;

/** Focused REDs for the persistent record-local correction-attempt ledger. */
class OntologyRecordCorrectionLifecycleTest {
  private static final ObjectMapper JSON = new ObjectMapper();
  private static final CanonicalJsonCodec CANONICAL = new CanonicalJsonCodec();
  private static final String POLICY_V1 = "ontology-record-correction-policy-v1";
  private static final String POLICY_V2 = "ontology-record-correction-policy-v2";
  private static final String PLAN_ID = "ontology-refinement-plan-v3/config-v11";
  private static final String SOURCE_BASIS = "source-basis:correction-fixture-v3";
  private static final String ORIGINAL_TASK = "task-local-shared";
  private static final String RECORD_KEY = "entity.order";
  private static final String ORIGINAL_PREIMAGE = sha256("original-record-preimage");

  @TempDir Path temporaryDirectory;

  @Test
  void recordAttemptCapSurvivesReopenAndExactRoundReuseDoesNotCreateAFourthLedgerEvent() {
    Path journal = temporaryDirectory.resolve("record-attempt-journal");
    String stableIdentity = "a".repeat(64);
    PrivateModelJobResultStore firstStore = store(journal, "first");
    assertThat(reserve(firstStore, PLAN_ID, stableIdentity, 1).path("usedAttempts").asInt())
        .isEqualTo(1);
    assertThat(reserve(firstStore, PLAN_ID, stableIdentity, 2).path("usedAttempts").asInt())
        .isEqualTo(2);

    // A new Store instance must reopen the same immutable target ledger.
    PrivateModelJobResultStore reopenedStore = store(journal, "reopened");
    assertThat(reserve(reopenedStore, PLAN_ID, stableIdentity, 3).path("usedAttempts").asInt())
        .isEqualTo(3);

    // Exact round reuse is handled before reservation. Re-entering the reservation boundary must
    // reject and cannot grant a new Provider permission.
    assertThatThrownBy(() -> reserve(reopenedStore, PLAN_ID, stableIdentity, 1))
        .isInstanceOf(IllegalStateException.class)
        .hasMessage("ONTOLOGY_REFINEMENT_RECORD_ATTEMPT_ALREADY_RESERVED");
    assertThat(recordAttemptEventCount(journal)).isEqualTo(3);
  }

  @Test
  void recordAttemptCapCannotBeResetByRenamingTheParentPlan() {
    Path journal = temporaryDirectory.resolve("renamed-plan-journal");
    String stableIdentity = "b".repeat(64);
    PrivateModelJobResultStore store = store(journal, "original-plan");

    for (int round = 1; round <= 3; round++) {
      reserve(store, PLAN_ID, stableIdentity, round);
    }

    assertThatThrownBy(
            () ->
                reserve(
                    store,
                    PLAN_ID + "-renamed-by-parent",
                    stableIdentity,
                    1))
        .isInstanceOf(IllegalStateException.class)
        .hasMessageMatching("ONTOLOGY_REFINEMENT_RECORD_ATTEMPT.*");
    assertThatThrownBy(
            () ->
                reserve(
                    store,
                    PLAN_ID + "-renamed-by-parent",
                    stableIdentity,
                    4))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("record attempt is invalid");
  }

  @Test
  void actualRecordOriginSidecarRemainsStableWhenReopenedByAStoreWithDifferentRunId() {
    Path journal = temporaryDirectory.resolve("actual-origin-journal");
    String stableIdentity = "c".repeat(64);
    String inputFingerprint = sha256("actual-origin-input");
    PrivateModelJobResultStore firstStore = store(journal, "origin-first");

    reserveStart(firstStore, stableIdentity, ORIGINAL_TASK, inputFingerprint, 1);
    ObjectNode firstOrigin =
        firstStore
            .ontologyRefinementRecordAttemptOrigin(stableIdentity, 1, 3)
            .orElseThrow();

    PrivateModelJobResultStore differentRunStore = store(journal, "origin-second");
    ObjectNode reopenedOrigin =
        differentRunStore
            .ontologyRefinementRecordAttemptOrigin(stableIdentity, 1, 3)
            .orElseThrow();

    assertThat(reopenedOrigin).isEqualTo(firstOrigin);
    assertThat(reopenedOrigin.path("runId").asText())
        .isEqualTo("analysis-run:" + sha256("origin-first"));
    assertThat(reopenedOrigin.path("taskKey").asText()).isEqualTo(ORIGINAL_TASK);
    assertThat(reopenedOrigin.path("inputFingerprint").asText()).isEqualTo(inputFingerprint);
  }

  @Test
  void oldOccupiedRecordSlotWithoutOriginRemainsUnbound() {
    Path journal = temporaryDirectory.resolve("legacy-origin-journal");
    String stableIdentity = "d".repeat(64);
    PrivateModelJobResultStore legacyStore = store(journal, "legacy-origin");

    reserve(legacyStore, PLAN_ID, stableIdentity, 1);

    PrivateModelJobResultStore reopenedStore = store(journal, "legacy-reopened");
    assertThat(reopenedStore.ontologyRefinementRecordAttemptOrigin(stableIdentity, 1, 3))
        .isEmpty();
    ObjectNode reopenedSnapshot =
        reopenedStore.ontologyRefinementRecordAttemptSnapshot(stableIdentity, 3);
    assertThat(reopenedSnapshot.path("occupiedRounds").toString()).isEqualTo("[1]");
  }

  @Test
  void actualRecordOriginSidecarCannotBeRewrittenByHistoricalSeed() {
    Path journal = temporaryDirectory.resolve("immutable-origin-journal");
    String stableIdentity = "e".repeat(64);
    String inputFingerprint = sha256("immutable-origin-input");
    PrivateModelJobResultStore firstStore = store(journal, "immutable-origin-first");

    reserveStart(firstStore, stableIdentity, ORIGINAL_TASK, inputFingerprint, 1);
    ObjectNode firstOrigin =
        firstStore
            .ontologyRefinementRecordAttemptOrigin(stableIdentity, 1, 3)
            .orElseThrow();

    PrivateModelJobResultStore differentRunStore = store(journal, "immutable-origin-second");
    assertThatThrownBy(
            () ->
                differentRunStore.seedOntologyRefinementHistoricalRecordAttempt(
                    stableIdentity,
                    1,
                    3,
                    "analysis-run:" + sha256("historical-origin"),
                    ORIGINAL_TASK,
                    inputFingerprint))
        .isInstanceOf(IllegalStateException.class)
        .hasMessage("ONTOLOGY_REFINEMENT_RECORD_ORIGIN_INVALID");

    assertThat(
            differentRunStore
                .ontologyRefinementRecordAttemptOrigin(stableIdentity, 1, 3)
                .orElseThrow())
        .isEqualTo(firstOrigin);
  }

  @Test
  void stableLedgerAfterOneStartedRoundPointsAtTheSecondRegisteredRecipe() throws Exception {
    OntologyRecordCorrectionPolicy.Target target =
        OntologyRecordCorrectionPolicy.reopen(policyWire(false)).targets().get(0);
    PrivateModelJobResultStore store = store(temporaryDirectory.resolve("next-recipe-journal"), "next-recipe");
    String taskKey = "correction-record-round-1";
    String fingerprint = sha256("actual-round-one-fingerprint");
    ObjectNode reservation = reserveStartedRound(store, target.stableIdentity(), 1, taskKey, fingerprint);
    store.writeOntologyStarted(taskKey, started(taskKey, fingerprint));

    Object ledger = invokeRecordLedger(new OntologyRecordCorrectionLoop(store), target);
    int nextRound = recordInt(ledger, "nextRound");

    assertThat(recordInt(ledger, "usedAttempts")).isEqualTo(1);
    assertThat(nextRound).isEqualTo(2);
    assertThat(target.recipes().get(nextRound - 1).round()).isEqualTo(2);
    assertThat(reservation.path("maxStarts").asInt()).isEqualTo(400);
    assertThat(reservation.path("usedStarts").asInt()).isEqualTo(1);
    assertThat(store.readOntologyStarted(taskKey)).isPresent();
  }

  @Test
  void occupiedRoundWithUnknownStartOrMissingTerminalRemainsUnresolved() throws Exception {
    OntologyRecordCorrectionPolicy.Target target =
        OntologyRecordCorrectionPolicy.reopen(policyWire(false)).targets().get(0);

    PrivateModelJobResultStore unknownStore =
        store(temporaryDirectory.resolve("unknown-start-journal"), "unknown-start");
    String unknownTask = "correction-record-unknown-start";
    reserveStartedRound(
        unknownStore, target.stableIdentity(), 1, unknownTask, sha256("unknown-start-fingerprint"));
    Object unknown =
        invokePriorRound(new OntologyRecordCorrectionLoop(unknownStore), target, 1, 2);
    assertThat(recordString(unknown, "state")).isEqualTo("UNRESOLVED_TERMINAL");
    assertThat(((OntologyRecordCorrectionLoop.Issue) recordIssues(unknown).get(0)).code())
        .isEqualTo("RECORD_ATTEMPT_ORIGIN_INVALID");

    PrivateModelJobResultStore unfinishedStore =
        store(temporaryDirectory.resolve("unfinished-round-journal"), "unfinished-round");
    String unfinishedTask = "correction-record-missing-terminal";
    String fingerprint = sha256("unfinished-round-fingerprint");
    reserveStartedRound(unfinishedStore, target.stableIdentity(), 1, unfinishedTask, fingerprint);
    unfinishedStore.writeOntologyStarted(unfinishedTask, started(unfinishedTask, fingerprint));
    Object unfinished =
        invokePriorRound(new OntologyRecordCorrectionLoop(unfinishedStore), target, 1, 2);

    assertThat(recordString(unfinished, "state")).isEqualTo("UNRESOLVED_TERMINAL");
    assertThat(((OntologyRecordCorrectionLoop.Issue) recordIssues(unfinished).get(0)).code())
        .isEqualTo("RECORD_ATTEMPT_OUTCOME_UNRESOLVED");
    assertThat(unfinishedStore.readOntologyOutcome(unfinishedTask)).isEmpty();
    assertThat(unfinishedStore.readOntologyRaw(unfinishedTask)).isEmpty();
  }

  @Test
  void threeOccupiedStartedRoundsHaveNoFourthRecipe() throws Exception {
    OntologyRecordCorrectionPolicy.Target target =
        OntologyRecordCorrectionPolicy.reopen(policyWire(false)).targets().get(0);
    PrivateModelJobResultStore store =
        store(temporaryDirectory.resolve("exhausted-round-journal"), "exhausted-rounds");
    for (int round = 1; round <= 3; round++) {
      String taskKey = "correction-record-round-" + round;
      String fingerprint = sha256("exhausted-round-fingerprint-" + round);
      reserveStartedRound(store, target.stableIdentity(), round, taskKey, fingerprint);
      store.writeOntologyStarted(taskKey, started(taskKey, fingerprint));
    }

    Object ledger = invokeRecordLedger(new OntologyRecordCorrectionLoop(store), target);

    assertThat(recordInt(ledger, "usedAttempts")).isEqualTo(3);
    assertThat(recordInt(ledger, "nextRound")).isZero();
    assertThat(target.recipes()).hasSize(3);
    assertThatThrownBy(
            () -> reserveStartedRound(
                store, target.stableIdentity(), 4, "correction-record-round-4", sha256("round-four")))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessage("ontology refinement record origin is invalid");

    Object ledgerAfterRejectedFourth = invokeRecordLedger(new OntologyRecordCorrectionLoop(store), target);
    assertThat(recordInt(ledgerAfterRejectedFourth, "usedAttempts")).isEqualTo(3);
    assertThat(recordInt(ledgerAfterRejectedFourth, "nextRound")).isZero();
  }

  private static ObjectNode reserveStartedRound(
      PrivateModelJobResultStore store, String stableIdentity, int round, String taskKey,
      String fingerprint) {
    return store.reserveOntologyRefinementRecordStart(
        PLAN_ID, stableIdentity, round, sha256("request-" + stableIdentity + "-" + round),
        taskKey, fingerprint, 400, 6);
  }

  private static ObjectNode started(String taskKey, String fingerprint) {
    ObjectNode value = JSON.createObjectNode()
        .put("schemaVersion", "ontology-refinement-started-v1")
        .put("taskKey", taskKey)
        .put("kind", "PATCH")
        .put("inputFingerprint", fingerprint)
        .put("providerBindingKey", "provider-binding:correction-test")
        .put("quotaScope", "scope:correction-test");
    value.set("modelConfiguration", JSON.createObjectNode().put("model", "test-model"));
    value.put("maxAttempts", 1);
    return value;
  }

  private static Object invokeRecordLedger(
      OntologyRecordCorrectionLoop loop, OntologyRecordCorrectionPolicy.Target target)
      throws Exception {
    Method method = OntologyRecordCorrectionLoop.class.getDeclaredMethod(
        "recordLedger", OntologyRecordCorrectionPolicy.Target.class);
    method.setAccessible(true);
    return invoke(method, loop, target);
  }

  private static Object invokePriorRound(
      OntologyRecordCorrectionLoop loop, OntologyRecordCorrectionPolicy.Target target,
      int usedAttempts, int nextRound) throws Exception {
    Class<?> ledgerType = Class.forName(
        "org.sourceanalysis.app.analysis.knowledge.OntologyRecordCorrectionLoop$RecordLedger");
    Constructor<?> constructor = ledgerType.getDeclaredConstructor(int.class, int.class);
    constructor.setAccessible(true);
    Object ledger = constructor.newInstance(usedAttempts, nextRound);
    Method method = OntologyRecordCorrectionLoop.class.getDeclaredMethod(
        "reopenPriorRound", OntologyRecordCorrectionPolicy.Target.class, ledgerType);
    method.setAccessible(true);
    return invoke(method, loop, target, ledger);
  }

  private static Object invoke(Method method, Object receiver, Object... arguments) throws Exception {
    try {
      return method.invoke(receiver, arguments);
    } catch (InvocationTargetException invocation) {
      Throwable cause = invocation.getCause();
      if (cause instanceof Exception exception) throw exception;
      if (cause instanceof Error error) throw error;
      throw new AssertionError("correction history helper failed", cause);
    }
  }

  private static int recordInt(Object record, String accessor) throws Exception {
    Method method = record.getClass().getDeclaredMethod(accessor);
    method.setAccessible(true);
    return ((Number) method.invoke(record)).intValue();
  }

  private static String recordString(Object record, String accessor) throws Exception {
    Method method = record.getClass().getDeclaredMethod(accessor);
    method.setAccessible(true);
    return (String) method.invoke(record);
  }

  private static List<?> recordIssues(Object record) throws Exception {
    Method method = record.getClass().getDeclaredMethod("issues");
    method.setAccessible(true);
    return (List<?>) method.invoke(record);
  }

  private static PrivateModelJobResultStore store(Path journal, String runSuffix) {
    try { Files.createDirectories(journal); }
    catch (IOException failure) { throw new AssertionError(failure); }
    return new PrivateModelJobResultStore(
        journal.toAbsolutePath(), new AnalysisRunId("analysis-run:" + sha256(runSuffix)), "ontology-refinement");
  }

  private static ObjectNode reserve(
      PrivateModelJobResultStore store, String planId, String stableIdentity, int round) {
    return store.reserveOntologyRefinementRecordAttempt(planId, stableIdentity, round, 3);
  }

  private static ObjectNode reserveStart(
      PrivateModelJobResultStore store,
      String stableIdentity,
      String taskKey,
      String inputFingerprint,
      int round) {
    return store.reserveOntologyRefinementRecordStart(
        PLAN_ID,
        stableIdentity,
        round,
        sha256("request-" + stableIdentity + "-" + round),
        taskKey,
        inputFingerprint,
        6,
        1);
  }

  private static long recordAttemptEventCount(Path journal) {
    try (Stream<Path> paths = Files.walk(journal)) {
      return paths
          .filter(Files::isRegularFile)
          .map(path -> path.getFileName().toString())
          .filter(name -> name.matches("[0-9a-f]{64}-[1-9][0-9]*\\.json"))
          .count();
    } catch (IOException failure) {
      throw new AssertionError("record-attempt ledger cannot be inspected", failure);
    }
  }

  @Test
  void privateCorrectionPolicyAcceptsOnlyFiniteV1RecipesAndRoundIdentity() throws Exception {
    OntologyRecordCorrectionPolicy policy =
        OntologyRecordCorrectionPolicy.reopen(policyWire(false));

    assertThat(policy.toJson().path("schemaVersion").asText()).isEqualTo(POLICY_V1);
    assertThat(policy.targets()).hasSize(1);
    assertThat(policy.targets().get(0).recipes())
        .extracting(OntologyRecordCorrectionPolicy.RoundRecipe::round)
        .containsExactly(1, 2, 3);
  }

  @Test
  void unknownCorrectionPolicyVersionIsRejected() throws Exception {
    ObjectNode unknown = policyWire(false);
    unknown.put("schemaVersion", "ontology-record-correction-policy-v99");

    assertThatThrownBy(() -> OntologyRecordCorrectionPolicy.reopen(unknown))
        .isInstanceOf(IllegalArgumentException.class);
  }

  @Test
  void protectedV3ReaderDoesNotReinterpretTheNewProtectedV4Wire() throws Exception {
    ObjectNode nextVersion = policyWire(false);
    nextVersion.put("schemaVersion", "ontology-record-correction-policy-v4");

    assertThatThrownBy(() -> OntologyRecordCorrectionPolicy.reopenProtectedV3(nextVersion))
        .isInstanceOf(IllegalArgumentException.class);
  }

  @Test
  void policyRejectsRecomputedStableIdentityWhenOriginalTaskKeyDiffersFromCandidateTaskRef()
      throws Exception {
    ObjectNode policy = policyWire(false);
    ObjectNode target = (ObjectNode) policy.path("targets").get(0);
    String mutatedTask = ORIGINAL_TASK + "-mutated";
    target.put("originalTaskKey", mutatedTask);
    target.put("stableIdentity", stableIdentity(mutatedTask));

    assertThatThrownBy(() -> OntologyRecordCorrectionPolicy.reopen(policy))
        .isInstanceOf(IllegalArgumentException.class);
  }

  @Test
  void policyRejectsRecomputedStableIdentityWhenOriginalTaskKeyDiffersFromCandidateSourceFacet()
      throws Exception {
    ObjectNode policy = policyWire(false);
    for (JsonNode recipe : policy.path("targets").get(0).path("recipes")) {
      ObjectNode taskTemplate = (ObjectNode) recipe.path("taskTemplate");
      ObjectNode candidate = (ObjectNode) taskTemplate.path("candidateMenu").get(0);
      ((ObjectNode) candidate.path("sourceFacets").get(0))
          .put("readingTaskKey", ORIGINAL_TASK);
    }
    ObjectNode target = (ObjectNode) policy.path("targets").get(0);
    String mutatedTask = ORIGINAL_TASK + "-source-facet-mutated";
    target.put("originalTaskKey", mutatedTask);
    target.put("stableIdentity", stableIdentity(mutatedTask));

    assertThatThrownBy(() -> OntologyRecordCorrectionPolicy.reopen(policy))
        .isInstanceOf(IllegalArgumentException.class);
  }

  @Test
  void unselectedRequiredSourceMenuEntryIsRejectedBeforeProviderAdmission() throws Exception {
    ObjectNode policy = policyWire(true);
    ObjectNode recipe =
        (ObjectNode) policy.path("targets").get(0).path("recipes").get(0);
    ObjectNode taskTemplate = (ObjectNode) recipe.path("taskTemplate");
    assertThat(taskTemplate.path("sourceMenu").size()).isGreaterThan(1);
    assertThat(recipe.path("requiredSourceBlocks").size())
        .isEqualTo(taskTemplate.path("sourceMenu").size() + 1);
    assertThat(recipe.path("sourceMap").path("readingBlocks").size())
        .isGreaterThan(taskTemplate.path("sourceMenu").size());

    assertThatThrownBy(() -> OntologyRecordCorrectionPolicy.reopen(policy))
        .isInstanceOf(IllegalArgumentException.class);
  }

  @Test
  void policyV2RoundTripsObjectChildLocksWithoutChangingStableRecordIdentity() throws Exception {
    ObjectNode v1 = policyV1WireWithBusinessUnit();
    ObjectNode v2Wire =
        policyV2Wire(
            List.of("/owners", "/businessUnit/symbol"),
            List.of("name", "businessUnit"),
            true);

    OntologyRecordCorrectionPolicy policy = OntologyRecordCorrectionPolicy.reopen(v2Wire);
    OntologyRecordCorrectionPolicy.Target v1Target =
        OntologyRecordCorrectionPolicy.reopen(v1).targets().get(0);
    OntologyRecordCorrectionPolicy.Target v2Target = policy.targets().get(0);

    assertThat(policy.toJson().path("schemaVersion").asText()).isEqualTo(POLICY_V2);
    assertThat(v2Target.stableIdentity()).isEqualTo(v1Target.stableIdentity());
    assertThat(v2Target.originalTaskKey()).isEqualTo(v1Target.originalTaskKey());
    assertThat(v2Target.category()).isEqualTo(v1Target.category());
    assertThat(v2Target.recordKey()).isEqualTo(v1Target.recordKey());
    assertThat(v2Target.recordPath()).isEqualTo(v1Target.recordPath());
    assertThat(v2Target.originalPreimageSha256()).isEqualTo(v1Target.originalPreimageSha256());
    assertThat(v2Target.lockedFields())
        .containsExactly("/owners", "/businessUnit/symbol");
    assertThat(v2Target.allowedPatchFields()).containsExactly("name", "businessUnit");
    assertThat(policy.toJson()).isEqualTo(v2Wire);
  }

  @Test
  void policyV1StillRejectsChildLockThatOverlapsAnAllowedTopLevelReplacement() throws Exception {
    ObjectNode v1 = policyWire(false);
    ObjectNode target = (ObjectNode) v1.path("targets").get(0);
    target.putArray("lockedFields").add("/businessUnit/symbol");
    target.putArray("allowedPatchFields").add("businessUnit");

    assertThatThrownBy(() -> OntologyRecordCorrectionPolicy.reopen(v1))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessage("ontology record correction policy is invalid");
  }

  @Test
  void policyV2RejectsAncestorLockThatOverlapsAnAllowedTopLevelReplacement() throws Exception {
    ObjectNode v2 = policyV2Wire(List.of("/businessUnit"), List.of("businessUnit"), true);

    assertThatThrownBy(() -> OntologyRecordCorrectionPolicy.reopen(v2))
        .isInstanceOf(IllegalArgumentException.class);
  }

  @Test
  void policyV2RequiresEveryLockedChildToExistInTheOriginalCandidateRecord() throws Exception {
    ObjectNode v2 =
        policyV2Wire(List.of("/businessUnit/missing"), List.of("businessUnit"), true);

    assertThatThrownBy(() -> OntologyRecordCorrectionPolicy.reopen(v2))
        .isInstanceOf(IllegalArgumentException.class);
  }

  @Test
  void policyV2RejectsMalformedEscapesArrayTraversalAndWildcardTraversal() throws Exception {
    ObjectNode malformedEscape =
        policyV2Wire(List.of("/businessUnit/symbol~2"), List.of("businessUnit"), true);
    ObjectNode arrayIndex =
        policyV2Wire(List.of("/properties/0/name"), List.of("properties"), false);
    ObjectNode wildcard = policyV2Wire(List.of("/properties/*"), List.of("properties"), false);

    for (ObjectNode invalid : List.of(malformedEscape, arrayIndex, wildcard)) {
      assertThatThrownBy(() -> OntologyRecordCorrectionPolicy.reopen(invalid))
          .isInstanceOf(IllegalArgumentException.class);
    }
  }

  @Test
  void policyV2DecodesOnlyStrictPointerEscapesAgainstActualObjectKeys() throws Exception {
    ObjectNode v2 =
        policyV2Wire(
            List.of("/identity/a~1b", "/identity/tilde~0key"), List.of("identity"), false);
    for (JsonNode recipe : v2.path("targets").get(0).path("recipes")) {
      ObjectNode candidateRecord =
          (ObjectNode)
              ((ObjectNode) recipe.path("taskTemplate"))
                  .path("candidateMenu")
                  .get(0)
                  .path("record");
      ((ObjectNode) candidateRecord.path("identity"))
          .put("a/b", "slash-key")
          .put("tilde~key", "tilde-key");
    }
    rebindOriginalPreimage(v2);

    OntologyRecordCorrectionPolicy policy = OntologyRecordCorrectionPolicy.reopen(v2);

    assertThat(policy.targets().get(0).lockedFields())
        .containsExactly("/identity/a~1b", "/identity/tilde~0key");
  }

  private static ObjectNode policyWire(boolean unselectOneRequiredSource) throws IOException {
    ObjectNode material = fixture("material-local.json");
    ObjectNode task = (ObjectNode) fixture("material-wire.json").path("buildTask").deepCopy();
    task.put("kind", "PATCH");
    task.put("targetKind", "objects");
    task.put("targetKey", RECORD_KEY);
    task.put("preimageSha256", ORIGINAL_PREIMAGE);
    task.putArray("allowedFields").add("name");
    task.putArray("namedErrors").add("SOURCE_QUOTE_NOT_CONTIGUOUS");

    ObjectNode root =
        JSON.createObjectNode()
            .put("schemaVersion", POLICY_V1)
            .put("sourceBasisKey", SOURCE_BASIS);
    ArrayNode targets = root.putArray("targets");
    ObjectNode target = targets.addObject();
    target.put("stableIdentity", stableIdentity());
    target.put("originalTaskKey", ORIGINAL_TASK);
    target.put("category", "objects");
    target.put("recordKey", RECORD_KEY);
    target.putNull("recordPath");
    target.put("originalPreimageSha256", ORIGINAL_PREIMAGE);
    target.putArray("lockedFields").add("/owners");
    target.putArray("allowedPatchFields").add("name");

    ArrayNode recipes = target.putArray("recipes");
    for (int round = 1; round <= 3; round++) {
      ObjectNode recipe = recipes.addObject();
      ObjectNode taskTemplate = task.deepCopy();
      taskTemplate.put("round", round);
      taskTemplate.put("taskKey", "correction-record-round-" + round);
      if (unselectOneRequiredSource && round == 1) {
        ((ArrayNode) taskTemplate.path("sourceMenu")).remove(0);
      }
      ObjectNode sourceMap = (ObjectNode) material.path("sourceMap").deepCopy();
      ArrayNode requiredBlocks = recipe.putArray("requiredSourceBlocks");
      for (JsonNode source : task.path("sourceMenu")) {
        requiredBlocks
            .addObject()
            .put("sourceRef", source.path("sourceRef").asText())
            .put("blockRef", source.path("blockRef").asText());
      }
      recipe.put("round", round);
      recipe.set("taskTemplate", taskTemplate);
      recipe.set("actualInput", material.path("input").deepCopy());
      recipe.set("sourceMap", sourceMap);
      recipe.putArray("namedErrors").add("SOURCE_QUOTE_NOT_CONTIGUOUS");
    }
    target.putArray("historicalAttempts");
    return root;
  }

  private static ObjectNode policyV2Wire(
      List<String> lockedFields, List<String> allowedFields, boolean includeBusinessUnit)
      throws IOException {
    ObjectNode root = policyWire(false);
    if (includeBusinessUnit) {
      addBusinessUnitToCandidateRecords(root);
    }
    rebindOriginalPreimage(root);
    root.put("schemaVersion", POLICY_V2);
    ObjectNode target = (ObjectNode) root.path("targets").get(0);
    ArrayNode targetLocks = target.putArray("lockedFields");
    lockedFields.forEach(targetLocks::add);
    ArrayNode targetAllowed = target.putArray("allowedPatchFields");
    allowedFields.forEach(targetAllowed::add);
    for (JsonNode recipe : target.path("recipes")) {
      ObjectNode taskTemplate = (ObjectNode) recipe.path("taskTemplate");
      ArrayNode taskAllowed = taskTemplate.putArray("allowedFields");
      allowedFields.forEach(taskAllowed::add);
    }
    return root;
  }

  private static ObjectNode policyV1WireWithBusinessUnit() throws IOException {
    ObjectNode root = policyWire(false);
    addBusinessUnitToCandidateRecords(root);
    rebindOriginalPreimage(root);
    return root;
  }

  private static void addBusinessUnitToCandidateRecords(ObjectNode root) {
    for (JsonNode recipe : root.path("targets").get(0).path("recipes")) {
      ObjectNode candidateRecord =
          (ObjectNode) recipe.path("taskTemplate").path("candidateMenu").get(0).path("record");
      candidateRecord
          .putObject("businessUnit")
          .put("symbol", "sales")
          .put("name", "销售业务");
    }
  }

  private static void rebindOriginalPreimage(ObjectNode root) {
    ObjectNode target = (ObjectNode) root.path("targets").get(0);
    ObjectNode record =
        (ObjectNode)
            target
                .path("recipes")
                .get(0)
                .path("taskTemplate")
                .path("candidateMenu")
                .get(0)
                .path("record");
    String preimage =
        sha256(
            CANONICAL
                .encodeCanonical(record)
                .copyToByteArray());
    target.put("originalPreimageSha256", preimage);
    for (JsonNode recipe : target.path("recipes")) {
      ((ObjectNode) recipe.path("taskTemplate")).put("preimageSha256", preimage);
    }
    target.put(
        "stableIdentity",
        OntologyRecordCorrectionPolicy.identity(
            SOURCE_BASIS,
            target.path("originalTaskKey").asText(),
            target.path("category").asText(),
            target.path("recordKey").asText(),
            null,
            preimage));
  }

  private static String stableIdentity() {
    return stableIdentity(ORIGINAL_TASK);
  }

  private static String stableIdentity(String originalTaskKey) {
    ObjectNode identity =
        JSON.createObjectNode()
            .put("sourceBasisKey", SOURCE_BASIS)
            .put("originalTaskKey", originalTaskKey)
            .put("category", "objects")
            .put("recordKey", RECORD_KEY)
            .putNull("recordPath")
            .put("originalPreimageSha256", ORIGINAL_PREIMAGE);
    return sha256(new String(CANONICAL.encodeCanonical(identity).copyToByteArray(), java.nio.charset.StandardCharsets.UTF_8));
  }

  private static ObjectNode fixture(String name) throws IOException {
    try (InputStream input = OntologyRecordCorrectionLifecycleTest.class.getResourceAsStream(
        "/refinement-v1/" + name)) {
      if (input == null) throw new IOException("missing test fixture: " + name);
      return (ObjectNode) JSON.readTree(input);
    }
  }

  private static String sha256(String value) {
    return sha256(value.getBytes(java.nio.charset.StandardCharsets.UTF_8));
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
