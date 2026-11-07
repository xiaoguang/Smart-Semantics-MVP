package org.sourceanalysis.app.adapter.cli;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.HashSet;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.sourceanalysis.app.artifact.AnalysisRunId;
import org.sourceanalysis.app.runtime.modeljob.PrivateModelJobResultStore;
import org.sourceanalysis.app.runtime.modeljob.PrivateModelJobResultStore.ReadingBudgetBinding;

/** Neutral ledger checks; budget accounting is not source authentication or semantic approval. */
class OntologyExistingReadingLedgerTest {
  private static final ObjectMapper JSON = new ObjectMapper();
  private static final String RUNTIME =
      "org.sourceanalysis.app.adapter.cli.OntologyConfiguredRuntime";
  private static final String PHASE = "ontology-refinement";
  private static final String TASK_KEY = "neutral-ledger-task";
  private static final String FINGERPRINT = "a".repeat(64);
  private static final String OTHER_FINGERPRINT = "b".repeat(64);
  private static final String SOURCE_BASIS_SHA = "c".repeat(64);
  private static final List<String> ENTRY_IDS = List.of("0".repeat(64), "1".repeat(64));
  private static final Set<String> BUDGET_FIELDS =
      Set.of(
          "cohortId",
          "sourceBasisSha256",
          "completeGeneratedEntryIds",
          "maxStarts",
          "cohortMaxConcurrency");
  private static final Set<String> SNAPSHOT_FIELDS =
      Set.of(
          "schemaVersion",
          "cohortId",
          "reservedStarts",
          "observedStarts",
          "inFlight",
          "maxStarts",
          "maxConcurrency");

  @TempDir Path temporaryDirectory;

  @Test
  void readsOnlyAnExistingCompletedLedgerAndReturnsTheStoreSnapshot() throws Exception {
    LedgerFixture fixture = ledgerFixture("completed", true, true, true);
    Map<String, String> before = tree(fixture.journalDirectory());

    ObjectNode snapshot =
        invokeVerifier(
            verifier(),
            fixture.journalDirectory(),
            fixture.runId(),
            fixture.budgetDeclaration(),
            fixture.completedRequestKey());

    assertThat(fieldNames(snapshot)).isEqualTo(SNAPSHOT_FIELDS);
    assertThat(snapshot).isEqualTo(fixture.expectedSnapshot());
    assertThat(snapshot.path("schemaVersion").asText())
        .isEqualTo("ontology-reading-budget-snapshot-v2");
    assertThat(snapshot.path("cohortId").asText())
        .isEqualTo(fixture.budgetDeclaration().path("cohortId").asText());
    assertThat(snapshot.path("reservedStarts").asInt()).isEqualTo(1);
    assertThat(snapshot.path("observedStarts").asInt()).isEqualTo(1);
    assertThat(snapshot.path("inFlight").asInt()).isZero();
    assertThat(tree(fixture.journalDirectory())).isEqualTo(before);
  }

  @Test
  void rejectsMissingIncompleteAndMismatchedLedgersWithoutWriting() throws Exception {
    Method verifier = verifier();

    LedgerFixture missing = ledgerFixture("missing", false, false, false);
    assertRejectedWithoutWriting(
        verifier,
        missing,
        missing.budgetDeclaration(),
        missing.completedRequestKey());

    LedgerFixture notObserved = ledgerFixture("not-observed", true, false, false);
    assertRejectedWithoutWriting(
        verifier,
        notObserved,
        notObserved.budgetDeclaration(),
        notObserved.completedRequestKey());

    LedgerFixture notFinished = ledgerFixture("not-finished", true, true, false);
    assertRejectedWithoutWriting(
        verifier,
        notFinished,
        notFinished.budgetDeclaration(),
        notFinished.completedRequestKey());

    LedgerFixture complete = ledgerFixture("wrong-cohort", true, true, true);
    ObjectNode wrongCohort = complete.budgetDeclaration().deepCopy();
    wrongCohort.put("cohortId", "f".repeat(64));
    assertRejectedWithoutWriting(
        verifier, complete, wrongCohort, complete.completedRequestKey());

    LedgerFixture wrongKey = ledgerFixture("wrong-completed-key", true, true, true);
    PrivateModelJobResultStore wrongKeyStore = store(wrongKey);
    String unknownRequestKey =
        wrongKeyStore.ontologyReadingAttemptKey(PHASE, "other-neutral-task", OTHER_FINGERPRINT);
    assertRejectedWithoutWriting(
        verifier, wrongKey, wrongKey.budgetDeclaration(), unknownRequestKey);
  }

  private LedgerFixture ledgerFixture(
      String name, boolean reserve, boolean observe, boolean finish) throws Exception {
    Path journal = Files.createDirectory(temporaryDirectory.resolve(name));
    AnalysisRunId runId = AnalysisRunId.parse("analysis-run:" + sha256(name));
    PrivateModelJobResultStore store =
        new PrivateModelJobResultStore(journal.toRealPath(), runId, PHASE);
    ReadingBudgetBinding binding =
        store.bindOntologyReadingBudget(SOURCE_BASIS_SHA, ENTRY_IDS, 4, 2);
    String requestKey = store.ontologyReadingAttemptKey(PHASE, TASK_KEY, FINGERPRINT);
    if (reserve) store.reserveOntologyReadingStart(binding, requestKey);
    if (observe) store.observeOntologyReadingStart(binding, requestKey);
    if (finish) store.finishOntologyReadingStart(binding, requestKey, true);
    ObjectNode expectedSnapshot = reserve ? store.ontologyReadingBudget(binding) : null;
    return new LedgerFixture(
        journal,
        runId,
        budgetDeclaration(binding),
        requestKey,
        expectedSnapshot);
  }

  private static ObjectNode budgetDeclaration(ReadingBudgetBinding binding) {
    ObjectNode value =
        JSON.createObjectNode()
            .put("cohortId", binding.cohortId())
            .put("sourceBasisSha256", binding.sourceBasisSha256())
            .put("maxStarts", binding.maxStarts())
            .put("cohortMaxConcurrency", binding.maxConcurrency());
    binding.entryIds().forEach(value.putArray("completeGeneratedEntryIds")::add);
    assertThat(fieldNames(value)).isEqualTo(BUDGET_FIELDS);
    return value;
  }

  private static PrivateModelJobResultStore store(LedgerFixture fixture) {
    return new PrivateModelJobResultStore(fixture.journalDirectory(), fixture.runId(), PHASE);
  }

  private static void assertRejectedWithoutWriting(
      Method verifier,
      LedgerFixture fixture,
      ObjectNode declaration,
      String completedRequestKey)
      throws Exception {
    Map<String, String> before = tree(fixture.journalDirectory());
    assertThatThrownBy(
            () ->
                invokeVerifier(
                    verifier,
                    fixture.journalDirectory(),
                    fixture.runId(),
                    declaration,
                    completedRequestKey))
        .isInstanceOf(RuntimeException.class);
    assertThat(tree(fixture.journalDirectory())).isEqualTo(before);
  }

  private static Method verifier() throws Exception {
    Class<?> runtime = Class.forName(RUNTIME);
    Method method =
        runtime.getDeclaredMethod(
            "verifyExistingReadingLedger",
            Path.class,
            AnalysisRunId.class,
            ObjectNode.class,
            String.class);
    assertThat(Modifier.isPrivate(method.getModifiers())).isTrue();
    assertThat(Modifier.isStatic(method.getModifiers())).isTrue();
    assertThat(method.getReturnType()).isEqualTo(ObjectNode.class);
    method.setAccessible(true);
    return method;
  }

  private static ObjectNode invokeVerifier(
      Method method,
      Path journal,
      AnalysisRunId runId,
      ObjectNode declaration,
      String completedRequestKey)
      throws Exception {
    try {
      return (ObjectNode)
          method.invoke(null, journal, runId, declaration, completedRequestKey);
    } catch (InvocationTargetException failure) {
      Throwable cause = failure.getCause();
      if (cause instanceof RuntimeException exception) throw exception;
      if (cause instanceof Error error) throw error;
      throw new AssertionError(cause);
    }
  }

  private static Map<String, String> tree(Path root) throws Exception {
    try (var paths = Files.walk(root)) {
      return paths
          .collect(
              Collectors.toMap(
                  path -> root.relativize(path).toString(),
                  OntologyExistingReadingLedgerTest::pathState,
                  (first, second) -> first,
                  java.util.TreeMap::new));
    }
  }

  private static String pathState(Path path) {
    try {
      if (Files.isSymbolicLink(path)) return "LINK:" + Files.readSymbolicLink(path);
      if (Files.isDirectory(path)) return "DIRECTORY";
      byte[] bytes = Files.readAllBytes(path);
      return "FILE:" + bytes.length + ":" + sha256(bytes);
    } catch (Exception failure) {
      throw new IllegalStateException(failure);
    }
  }

  private static Set<String> fieldNames(ObjectNode value) {
    Set<String> fields = new HashSet<>();
    value.fieldNames().forEachRemaining(fields::add);
    return fields;
  }

  private static String sha256(String value) throws Exception {
    return HexFormat.of()
        .formatHex(
            MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8)));
  }

  private static String sha256(byte[] bytes) throws Exception {
    return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
  }

  private record LedgerFixture(
      Path journalDirectory,
      AnalysisRunId runId,
      ObjectNode budgetDeclaration,
      String completedRequestKey,
      ObjectNode expectedSnapshot) {}
}
