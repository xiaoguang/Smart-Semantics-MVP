package org.sourceanalysis.app.adapter.cli;

import static org.assertj.core.api.Assertions.*;

import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.lang.reflect.InvocationTargetException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.sourceanalysis.app.artifact.AnalysisRunId;

class OntologyInterruptedRunOperationTest {
  private static final String RUN = "analysis-run:" + "a".repeat(64);
  @TempDir Path root;

  @Test void historicalCompletedCommandRequiresExactAcceptedRunBinding() throws Exception {
    ObjectNode evidence = historicalEvidence();
    assertThat(authenticateHistorical(evidence)).isNotNull();
    for (String field : List.of("runId", "requestSha256", "configurationSha256", "frozenSha256",
        "stateSha256", "storeIdentitySha256", "commandSha256", "toolSessionId")) {
      ObjectNode changed = evidence.deepCopy();
      ((ObjectNode) changed.get("acceptance")).put(field, "wrong");
      assertThatThrownBy(() -> authenticateHistorical(changed)).as(field)
          .isInstanceOf(IllegalArgumentException.class);
    }
  }

  @Test void shellTextAloneCannotAuthorizeClosure() throws Exception {
    ObjectNode evidence = historicalEvidence();
    ObjectNode incomplete = evidence.deepCopy(); incomplete.remove("acceptance");
    assertThatThrownBy(() -> authenticateHistorical(incomplete)).isInstanceOf(IllegalArgumentException.class);
    for (String mode : List.of("BACKGROUND", "AMBIGUOUS_MULTIPLE_EXECUTIONS", "UNREVIEWED")) {
      ObjectNode changed = evidence.deepCopy();
      ((ObjectNode) changed.get("acceptance")).put("commandReview", mode);
      assertThatThrownBy(() -> authenticateHistorical(changed)).isInstanceOf(IllegalArgumentException.class);
    }
    ObjectNode nonlocal = evidence.deepCopy();
    ((ObjectNode) nonlocal.get("acceptance")).put("singleHostLocalStore", false);
    assertThatThrownBy(() -> authenticateHistorical(nonlocal)).isInstanceOf(IllegalArgumentException.class);
    ObjectNode changed = evidence.deepCopy();
    ((ObjectNode) changed.get("completion")).put("commandPointer", "/not-present");
    ObjectNode wrongPointer = changed;
    assertThatThrownBy(() -> authenticateHistorical(wrongPointer)).isInstanceOf(IllegalArgumentException.class);
  }

  @Test void historicalRecordsKeepToolSessionSeparateAndRejectRawDrift() throws Exception {
    ObjectNode evidence = historicalEvidence();
    ((ObjectNode) evidence.get("acceptance")).put("toolSessionId", "different-session");
    assertThatThrownBy(() -> authenticateHistorical(evidence)).isInstanceOf(IllegalArgumentException.class);
    ObjectNode original = historicalEvidence();
    Path raw = Path.of(original.path("completion").path("record").path("path").asText());
    Files.writeString(raw, "{}");
    ObjectNode drift = original;
    assertThatThrownBy(() -> authenticateHistorical(drift)).isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("CLOSURE_EVIDENCE_DRIFT");
  }

  private Object authenticateHistorical(ObjectNode evidence) throws Exception {
    return invoke("authenticateHistoricalCommandExecution", new Class<?>[] {ObjectNode.class, Path.class},
        evidence, root.toRealPath());
  }

  private ObjectNode historicalEvidence() throws Exception {
    var json = new com.fasterxml.jackson.databind.ObjectMapper();
    var codec = new org.sourceanalysis.app.artifact.CanonicalJsonCodec();
    Path config = root.resolve("configuration.json"); Files.writeString(config, "{}");
    ObjectNode evidence = json.createObjectNode().put("schemaVersion", "ontology-historical-command-close-evidence")
        .put("runId", RUN).put("requestSha256", "b".repeat(64)).put("frozenSha256", "c".repeat(64))
        .put("configurationSha256", hash(Files.readAllBytes(config))).put("stateSha256", "d".repeat(64))
        .put("storeIdentitySha256", hash(root.toRealPath().toString().getBytes(java.nio.charset.StandardCharsets.UTF_8)));
    ObjectNode raw = json.createObjectNode().put("session", "tool-42").put("exit", 1)
        .put("status", "failed").put("start", 1000).put("end", 2000);
    raw.putArray("argv").add("/bin/sh").add("-c").add("foreground reviewed wrapper");
    Path completed = root.resolve("completed.json"); Files.write(completed, codec.encodeCanonical(raw).copyToByteArray());
    ObjectNode completion = evidence.putObject("completion");
    completion.putObject("record").put("path", completed.toRealPath().toString()).put("sha256", hash(Files.readAllBytes(completed)));
    completion.put("commandPointer", "/argv").put("sessionPointer", "/session").put("exitCodePointer", "/exit")
        .put("statusPointer", "/status").put("startedAtPointer", "/start").put("completedAtPointer", "/end");
    var records = evidence.putArray("supportingRecords");
    for (int i = 0; i < 3; i++) {
      Path record = root.resolve("support-" + i + ".json"); Files.writeString(record, "{\"record\":" + i + "}");
      records.addObject().put("path", record.toRealPath().toString()).put("sha256", hash(Files.readAllBytes(record)));
    }
    ObjectNode accepted = evidence.putObject("acceptance");
    for (String field : List.of("runId", "requestSha256", "configurationSha256", "frozenSha256", "stateSha256", "storeIdentitySha256"))
      accepted.set(field, evidence.get(field));
    accepted.put("acceptedBy", "fixture-operator").put("acceptedAt", java.time.Instant.now().toString())
        .put("approvalReference", "explicit-isolated-fixture-approval").put("operation", "CLOSE_INTERRUPTED_ONLY")
        .put("commandReview", "ONE_FOREGROUND_EXECUTION").put("singleHostLocalStore", true)
        .put("commandSha256", hash(codec.encodeCanonical(raw.get("argv")).copyToByteArray()))
        .put("toolSessionId", "tool-42").put("exitCode", 1).put("status", "failed")
        .put("startedAtMillis", 1000).put("completedAtMillis", 2000).put("historicalPid", 2147483647L);
    accepted.putArray("cliArguments").add("org.sourceanalysis.app.adapter.cli.SourceAnalysisCli")
        .add("--config").add(config.toRealPath().toString()).add("execute-step").add("--target")
        .add("ontology-catalog").add("--run").add(RUN).add("--format").add("json");
    return evidence;
  }

  private static String hash(byte[] bytes) throws Exception {
    return java.util.HexFormat.of().formatHex(java.security.MessageDigest.getInstance("SHA-256").digest(bytes));
  }

  @Test void closeIntentIsExplicitAndCannotAlsoRecoverOrPrepare() throws Exception {
    Path evidence = root.resolve("evidence.json").toAbsolutePath();
    List<String> options = List.of("--target", "ontology-catalog", "--run", RUN,
        "--format", "json", "--close-interrupted", "true", "--preparation-audit-ref",
        "ontology-preparation-audit:" + "b".repeat(64), "--expected-state-sha256",
        "c".repeat(64), "--closure-evidence", evidence.toString());
    assertThat(parse("execute-step", options)).isNotNull();
    var combined = new java.util.ArrayList<>(options);
    combined.addAll(List.of("--saved-outcomes-only", "true"));
    assertThatThrownBy(() -> parse("execute-step", combined)).isInstanceOf(IllegalArgumentException.class);
    assertThatThrownBy(() -> parse("inspect", options)).isInstanceOf(IllegalArgumentException.class);
    var single = new java.util.ArrayList<>(options); single.set(1, "ontology-single");
    assertThatThrownBy(() -> parse("execute-step", single)).isInstanceOf(IllegalArgumentException.class);
  }

  @Test void runLockExcludesSameStoreRunAndReleasesWithoutTouchingBudget() throws Exception {
    Path journal = Files.createDirectory(root.resolve("journal")).toRealPath();
    Path store = Files.createDirectory(root.resolve("store")).toRealPath();
    try (AutoCloseable first = lock(journal, store, RUN)) {
      assertThatThrownBy(() -> lock(journal, store, RUN))
          .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("ONTOLOGY_RUN_OPERATION_BUSY");
      try (AutoCloseable sibling = lock(journal, store, "analysis-run:" + "d".repeat(64))) {
        assertThat(sibling).isNotNull();
      }
      assertThat(journal.resolve("ontology-reading-budgets-v2")).doesNotExist();
    }
    try (AutoCloseable reopened = lock(journal, store, RUN)) { assertThat(reopened).isNotNull(); }
  }

  @Test void runLockRejectsSymbolicJournalInsteadOfFollowingIt() throws Exception {
    Path journal = Files.createDirectory(root.resolve("journal")).toRealPath();
    Path store = Files.createDirectory(root.resolve("store")).toRealPath();
    Path alias = root.resolve("alias"); Files.createSymbolicLink(alias, journal);
    assertThatThrownBy(() -> lock(alias, store, RUN)).isInstanceOf(IllegalArgumentException.class);
  }

  @Test void aLegacyExitFlagCannotBecomeAnOwnerBinding() throws Exception {
    ObjectNode declaration = JsonNodeFactory.instance.objectNode().put("runId", RUN);
    ObjectNode observation = declaration.deepCopy().put("processPid", 42).put("processExited", true);
    assertThatThrownBy(() -> invoke("validateInterruptedOwnerBindings",
        new Class<?>[] {ObjectNode.class, ObjectNode.class, ObjectNode.class},
        declaration, observation, observation))
        .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("NEEDS_OWNER_CONFIRMATION");
  }

  @Test void currentOwnerMustBeLocalAndActuallyExited() throws Exception {
    String host = java.net.InetAddress.getLocalHost().getHostName();
    ObjectNode active = JsonNodeFactory.instance.objectNode().put("host", host)
        .put("pid", ProcessHandle.current().pid())
        .put("processStartInstant", ProcessHandle.current().info().startInstant().orElseThrow().toString());
    assertThatThrownBy(() -> invoke("verifyInterruptedOwnerNow", new Class<?>[] {ObjectNode.class}, active))
        .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("OWNER_EXECUTION_ACTIVE");
    ObjectNode remote = active.deepCopy().put("host", "different-fixture-host");
    assertThatThrownBy(() -> invoke("verifyInterruptedOwnerNow", new Class<?>[] {ObjectNode.class}, remote))
        .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("OWNER_CHECK_UNAVAILABLE");
    Process child = new ProcessBuilder("/bin/sleep", "0.1").start();
    var started = child.info().startInstant().orElseThrow();
    child.waitFor();
    ObjectNode exited = active.deepCopy().put("pid", child.pid()).put("processStartInstant", started.toString());
    assertThatCode(() -> invoke("verifyInterruptedOwnerNow", new Class<?>[] {ObjectNode.class}, exited))
        .doesNotThrowAnyException();
  }

  @Test void twoJvmsCannotOwnTheSameOperationAndFailureReleasesTheLock() throws Exception {
    Path journal = Files.createDirectory(root.resolve("journal")).toRealPath();
    Path store = Files.createDirectory(root.resolve("store")).toRealPath();
    try (AutoCloseable owner = lock(journal, store, RUN)) {
      assertThat(runLockProbe(journal, store)).isEqualTo(3);
    }
    assertThat(runLockProbe(journal, store)).isZero();
    assertThat(journal.resolve("ontology-reading-budgets-v2")).doesNotExist();
  }

  private int runLockProbe(Path journal, Path store) throws Exception {
    Path output = root.resolve("lock-probe-output.txt");
    Process child = new ProcessBuilder(Path.of(System.getProperty("java.home"), "bin", "java").toString(),
        "-cp", System.getProperty("java.class.path"), LockProbe.class.getName(),
        journal.toString(), store.toString(), RUN).redirectErrorStream(true).redirectOutput(output.toFile()).start();
    try {
      assertThat(child.waitFor(15, java.util.concurrent.TimeUnit.SECONDS)).isTrue();
      return child.exitValue();
    } finally { if (child.isAlive()) { child.destroyForcibly(); child.waitFor(); } }
  }

  public static final class LockProbe {
    public static void main(String[] args) throws Exception {
      try (AutoCloseable lease = lock(Path.of(args[0]), Path.of(args[1]), args[2])) {
        System.exit(0);
      } catch (IllegalArgumentException busy) {
        if ("ONTOLOGY_RUN_OPERATION_BUSY".equals(busy.getMessage())) System.exit(3);
        throw busy;
      }
    }
  }

  @Test void closureQueryIsExactAndCannotAcceptMutationFlags() throws Exception {
    var type = Class.forName(OntologyConfiguredRuntime.class.getName() + "$ClosureQueryArguments");
    var parse = type.getDeclaredMethod("parse", String.class, List.class); parse.setAccessible(true);
    List<String> args = List.of("--run", RUN, "--closure-ref", "ontology-interrupted-close:" + "b".repeat(64), "--format", "json");
    assertThat(parse.invoke(null, "inspect", args)).isNotNull();
    var mixed = new java.util.ArrayList<>(args); mixed.addAll(List.of("--close-interrupted", "true"));
    assertThatThrownBy(() -> parse.invoke(null, "inspect", mixed)).isInstanceOf(InvocationTargetException.class);
    assertThatThrownBy(() -> parse.invoke(null, "execute-step", args)).isInstanceOf(InvocationTargetException.class);
  }

  @Test void observationQueryIsExactReadOnlyAndRequiresItsOwnNamespace() throws Exception {
    List<String> options = List.of("--run", RUN, "--format", "json", "--observation-ref",
        "ontology-run-observation:" + "b".repeat(64));
    var type = Class.forName(OntologyConfiguredRuntime.class.getName() + "$ObservationQueryArguments");
    var parse = type.getDeclaredMethod("parse", String.class, List.class); parse.setAccessible(true);
    assertThat(parse.invoke(null, "inspect", options)).isNotNull();
    assertThatThrownBy(() -> parse.invoke(null, "execute-step", options)).isInstanceOf(InvocationTargetException.class);
    var mixed = new java.util.ArrayList<>(options); mixed.addAll(List.of("--saved-outcomes-only", "true"));
    assertThatThrownBy(() -> parse.invoke(null, "inspect", mixed)).isInstanceOf(InvocationTargetException.class);
    var wrong = new java.util.ArrayList<>(options); wrong.set(wrong.size()-1, "ontology-interrupted-close:" + "b".repeat(64));
    assertThatThrownBy(() -> parse.invoke(null, "inspect", wrong)).isInstanceOf(InvocationTargetException.class);
  }

  @Test void runtimeObservationOwnerRequiresAnActualEnteredEvent() throws Exception {
    var codec = new org.sourceanalysis.app.artifact.CanonicalJsonCodec();
    var json = new com.fasterxml.jackson.databind.ObjectMapper();
    Path journal = Files.createDirectory(root.resolve("observed-journal")).toRealPath();
    var history = new org.sourceanalysis.app.runtime.modeljob.PrivateModelJobResultStore(journal,
        AnalysisRunId.parse(RUN), "ontology-run-observation");
    ObjectNode launch = json.createObjectNode().put("schemaVersion", "ontology-cli-operation-observation")
        .put("event", "LAUNCH_OBSERVED").put("runId", RUN).put("attempt", "isolated-attempt")
        .put("requestSha256", "b".repeat(64)).put("frozenSha256", "c".repeat(64))
        .put("configurationSha256", "d".repeat(64)).put("storeIdentitySha256", hash(root.toRealPath().toString().getBytes(java.nio.charset.StandardCharsets.UTF_8)))
        .put("host", java.net.InetAddress.getLocalHost().getHostName()).put("pid", 2147483647L)
        .put("processStartInstant", "2026-11-08T00:00:00Z").put("observedAt", "2026-11-08T00:00:01Z")
        .put("target", "CATALOG").put("intent", "EXECUTE").put("beforeLifecycleState", "QUEUED")
        .put("beforeStateSha256", "e".repeat(64));
    String launchKey = hash(codec.encodeCanonical(launch).copyToByteArray()); history.write(launchKey, launch);
    ObjectNode entered = launch.deepCopy().put("event", "EXECUTION_ENTERED")
        .put("launchRef", "ontology-run-observation:" + launchKey).put("afterLifecycleState", "RUNNING")
        .put("afterStateSha256", "f".repeat(64)).put("observedAt", "2026-11-08T00:00:02Z");
    String enteredKey = hash(codec.encodeCanonical(entered).copyToByteArray()); history.write(enteredKey, entered);
    ObjectNode evidence = json.createObjectNode().put("schemaVersion", "ontology-observed-operation-close-evidence")
        .put("runId", RUN).put("requestSha256", "b".repeat(64)).put("frozenSha256", "c".repeat(64))
        .put("configurationSha256", "d".repeat(64)).put("stateSha256", "f".repeat(64));
    Path phase = journal.resolve("model-jobs").resolve("a".repeat(64)).resolve("ontology-run-observation");
    for (var pair : List.of(List.of("launch", launchKey), List.of("entered", enteredKey))) {
      Path file = phase.resolve(pair.get(1)).resolve("reviewed-result.json");
      evidence.putObject(pair.get(0)).put("path", file.toRealPath().toString()).put("sha256", hash(Files.readAllBytes(file)));
    }
    assertThat(authenticateObserved(evidence, journal)).isNotNull();
    ObjectNode noEntry = evidence.deepCopy(); noEntry.set("entered", evidence.get("launch"));
    assertThatThrownBy(() -> authenticateObserved(noEntry, journal)).isInstanceOf(IllegalArgumentException.class);
    ObjectNode changed = evidence.deepCopy().put("stateSha256", "0".repeat(64));
    assertThatThrownBy(() -> authenticateObserved(changed, journal)).isInstanceOf(IllegalArgumentException.class);
  }

  private Object authenticateObserved(ObjectNode evidence, Path journal) throws Exception {
    return invoke("authenticateObservedCommandExecution", new Class<?>[] {ObjectNode.class, Path.class, Path.class},
        evidence, root.toRealPath(), journal);
  }

  @Test void capabilitiesExplainCloseSideEffectsAndBoundedReadOnlyBudget() {
    assertThat(SourceAnalysisCliCapabilities.json()).contains("--close-interrupted true", "--closure-ref REF",
        "RUNNING to FAILED", "R/C/B", "zero execution authorization", "historical command",
        "COMMAND_RETURNED", "--observation-ref REF");
  }

  @Test void resultPersistenceFailureReportsUncertainInsteadOfPretendingNothingChanged() throws Exception {
    Path journal = Files.createDirectory(root.resolve("journal")).toRealPath();
    var history = new org.sourceanalysis.app.runtime.modeljob.PrivateModelJobResultStore(journal,
        AnalysisRunId.parse(RUN), "ontology-interrupted-close");
    String key = "e".repeat(64);
    Path obstruction = journal.resolve("model-jobs").resolve("a".repeat(64))
        .resolve("ontology-interrupted-close").resolve(key).resolve("reviewed-result.json");
    Files.createDirectories(obstruction);
    assertThatThrownBy(() -> invoke("writeInterruptedCloseResult",
        new Class<?>[] {org.sourceanalysis.app.runtime.modeljob.PrivateModelJobResultStore.class, String.class, ObjectNode.class},
        history, key, JsonNodeFactory.instance.objectNode().put("runId", RUN)))
        .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("CLOSURE_RESULT_UNCERTAIN");
    assertThat(obstruction).isDirectory();
    assertThat(journal.resolve("ontology-reading-budgets-v2")).doesNotExist();
  }

  @Test void aCloseContenderIsNotMistakenForTheLegacyRunningExecutor() throws Exception {
    List<String> original = List.of("org.sourceanalysis.app.adapter.cli.SourceAnalysisCli", "execute-step",
        "--target", "ontology-catalog", "--run", RUN);
    assertThat(invoke("isConcurrentOntologyExecutor", new Class<?>[] {List.class, String.class}, original, RUN)).isEqualTo(true);
    var closing = new java.util.ArrayList<>(original); closing.addAll(List.of("--close-interrupted", "true"));
    assertThat(invoke("isConcurrentOntologyExecutor", new Class<?>[] {List.class, String.class}, closing, RUN)).isEqualTo(false);
    assertThat(invoke("isConcurrentOntologyExecutor", new Class<?>[] {List.class, String.class}, original,
        "analysis-run:" + "b".repeat(64))).isEqualTo(false);
  }

  private static Object parse(String operation, List<String> options) throws Exception {
    try {
      var type = Class.forName(OntologyConfiguredRuntime.class.getName() + "$InterruptedCloseArguments");
      var method = type.getDeclaredMethod("parse", String.class, List.class); method.setAccessible(true);
      return method.invoke(null, operation, options);
    } catch (ClassNotFoundException | NoSuchMethodException absent) {
      throw new AssertionError("Explicit protected close intent is not implemented", absent);
    } catch (InvocationTargetException wrapper) { throw unwrap(wrapper); }
  }

  private static AutoCloseable lock(Path journal, Path store, String run) throws Exception {
    return (AutoCloseable) invoke("acquireOntologyRunOperation",
        new Class<?>[] {Path.class, Path.class, AnalysisRunId.class}, journal, store, AnalysisRunId.parse(run));
  }

  private static Object invoke(String name, Class<?>[] parameters, Object... values) throws Exception {
    try {
      var method = OntologyConfiguredRuntime.class.getDeclaredMethod(name, parameters);
      method.setAccessible(true); return method.invoke(null, values);
    } catch (NoSuchMethodException absent) { throw new AssertionError("Protected run operation is not implemented", absent); }
    catch (InvocationTargetException wrapper) { throw unwrap(wrapper); }
  }

  private static Exception unwrap(InvocationTargetException wrapper) {
    if (wrapper.getCause() instanceof Exception cause) return cause;
    throw new AssertionError(wrapper.getCause());
  }
}
