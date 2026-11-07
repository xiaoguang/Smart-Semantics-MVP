package org.sourceanalysis.app.artifact;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.sourceanalysis.app.analysis.knowledge.OntologyCheckpointReader;
import org.sourceanalysis.app.analysis.knowledge.OntologyUseCheckpoint;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUseKind;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUsePublishedOutcome;
import org.sourceanalysis.app.runtime.AnalysisRunLifecycleState;
import org.sourceanalysis.app.runtime.AnalysisRunOutput;
import org.sourceanalysis.app.runtime.PersistedAnalysisRunRequest;

/** Direct CLI contracts for published LOCAL task results and unpublished scoped-task state. */
class OntologyScopedTaskArtifactAvailabilityTest {

  private static final ObjectMapper JSON = new ObjectMapper();
  private static final CanonicalJsonCodec CODEC = new CanonicalJsonCodec();
  private static final int RESULT_MAX_BYTES = 2_000_000;
  private static final long CHILD_JVM_TIMEOUT_SECONDS = 60L;
  private static final int CHILD_OUTPUT_LIMIT = RESULT_MAX_BYTES + 1024;
  private static final ArtifactStoreLimits STORE_LIMITS =
      new ArtifactStoreLimits(1_000, 384_000_000L, 1_000_000_000L, 1_100);

  @TempDir Path temporaryDirectory;

  @BeforeEach
  void usePhysicalTemporaryDirectory() throws IOException {
    temporaryDirectory = temporaryDirectory.toRealPath();
  }

  @Test
  void publishedLocalTaskResultUsesTheActualStep06OutcomeAndRejectsForeignAndTinyQueries()
      throws Exception {
    Path root = temporaryDirectory.resolve("published-local-task-result");
    OntologyConfiguredEntryTest.ConfigFixture fixture =
        OntologyConfiguredEntryTest.ConfigFixture.createComplete(root);
    OntologyUseConfiguredRuntimeTest.addScopedStep06V4OutputPolicies(fixture.configFile());
    Path capture = Files.createDirectories(root.resolve("transport-capture"));
    installNormalSpeedFakeProvider(fixture, capture);
    clearConfiguredTaskSelection(fixture.configFile());

    Map<String, String> environment =
        Map.of("P11_CODEX_HOME", Files.createDirectories(root.resolve("codex-home")).toString());
    String includedEntry = EntryEvidenceCanonicalStoreContractTest.entryIds(2).get(0);
    Invocation start =
        invokeFreshJvm(
            fixture.configFile(),
            environment,
            "start",
            "--target",
            "ontology-single",
            "--scope",
            "frontend-registered",
            "--include-entry",
            includedEntry,
            "--max-starts",
            "10");
    assertThat(start.exitCode()).as(start.errors()).isZero();
    String runId = runId(start);

    Invocation execution =
        invokeFreshJvm(
            fixture.configFile(),
            environment, "execute-step", "--target", "ontology-single", "--run", runId);
    assertThat(execution.exitCode()).as(execution.errors()).isZero();
    assertThat(execution.output()).contains("lifecycleState=FINISHED");

    PublishedLocal published = reopenPublishedLocal(fixture, runId);
    String taskRef = published.outcome().taskRef();
    assertThat(published.request().request().ontologyInputs().selectedTaskRefs())
        .contains(taskRef);
    Invocation artifact =
        queryTask(fixture.configFile(), environment, runId, taskRef, RESULT_MAX_BYTES);
    assertThat(artifact.exitCode()).as(artifact.errors()).isZero();
    JsonNode result = JSON.readTree(artifact.output());
    assertThat(result.isObject()).isTrue();
    assertThat(fieldNames(result))
        .containsExactlyInAnyOrder(
            "schemaVersion",
            "runId",
            "taskRef",
            "kind",
            "status",
            "sourceKey",
            "publication",
            "outcome");
    assertThat(result.path("schemaVersion").asText()).isEqualTo("ontology-task-result-v1");
    assertThat(result.path("runId").asText()).isEqualTo(runId);
    assertThat(result.path("taskRef").asText()).isEqualTo(taskRef);
    assertThat(result.path("kind").asText()).isEqualTo("LOCAL");
    assertThat(result.path("status").asText()).isEqualTo(published.outcome().status().name());
    assertThat(result.path("sourceKey").asText())
        .isEqualTo(published.checkpoint().manifest().sourceKey());
    assertThat(result.path("outcome")).isEqualTo(published.outcome().toJson());
    assertThat(result.path("publication"))
        .isEqualTo(moduleReferenceJson(published.checkpointReference()));
    assertThat(result.path("publication").path("address").path("analysisStepKey").asText())
        .isEqualTo(AnalysisStepKey.FLOW_INTERPRETATION.wireValue());
    assertThat(result.path("publication").path("address").path("moduleNumber").asInt())
        .isEqualTo(12);
    assertThat(result.path("publication").path("address").path("moduleKey").asText())
        .isEqualTo("ontology-single-recognizer");

    String foreignTaskRef =
        nonSelectedTaskRef(
            root,
            published.request(),
            published.request().request().ontologyInputs().selectedTaskRefs());
    Invocation foreign =
        queryTask(fixture.configFile(), environment, runId, foreignTaskRef, RESULT_MAX_BYTES);
    assertThat(foreign.exitCode()).isNotZero();

    Invocation tooSmall = queryTask(fixture.configFile(), environment, runId, taskRef, 1);
    assertThat(tooSmall.exitCode()).isNotZero();

    assertThat(Files.exists(fixture.providerInvocationMarker())).isTrue();
    assertNormalSpeedCalls(capture);
  }

  @Test
  void queuedRunningAndFailedScopedTaskQueriesExposeAvailabilityWithoutAProviderOrOutput()
      throws Exception {
    Path root = temporaryDirectory.resolve("unpublished-task-availability");
    OntologyConfiguredEntryTest.ConfigFixture fixture =
        OntologyConfiguredEntryTest.ConfigFixture.createComplete(root);
    OntologyUseConfiguredRuntimeTest.addScopedStep06V4OutputPolicies(fixture.configFile());
    clearConfiguredTaskSelection(fixture.configFile());
    Map<String, String> environment =
        Map.of("P11_CODEX_HOME", Files.createDirectories(root.resolve("codex-home")).toString());

    String includedEntry = EntryEvidenceCanonicalStoreContractTest.entryIds(2).get(0);
    Invocation start =
        invokeFreshJvm(
            fixture.configFile(),
            environment,
            "start",
            "--target",
            "ontology-single",
            "--scope",
            "frontend-registered",
            "--include-entry",
            includedEntry,
            "--max-starts",
            "10");
    assertThat(start.exitCode()).as(start.errors()).isZero();
    String runId = runId(start);
    PersistedAnalysisRunRequest persisted = reopenRequest(fixture, runId);
    assertThat(persisted.analysisRun().lifecycleState())
        .isEqualTo(AnalysisRunLifecycleState.QUEUED);
    assertThat(
            JSON.readTree(persisted.canonicalJson().copyToByteArray())
                .path("schemaVersion")
                .asText())
        .isEqualTo("analysis-run-request-v8");
    String taskRef =
        persisted.request().ontologyInputs().selectedTaskRefs().stream().findFirst().orElseThrow();
    String foreignTaskRef =
        nonSelectedTaskRef(
            root, persisted, persisted.request().ontologyInputs().selectedTaskRefs());

    assertAvailability(
        queryTask(fixture.configFile(), environment, runId, taskRef, RESULT_MAX_BYTES),
        runId,
        taskRef,
        "QUEUED");
    Invocation foreign =
        queryTask(fixture.configFile(), environment, runId, foreignTaskRef, RESULT_MAX_BYTES);
    assertThat(foreign.exitCode()).isNotZero();
    assertThat(Files.exists(fixture.providerInvocationMarker())).isFalse();

    try (RunStoreHandle store = RunStoreBootstrap.open(fixture.runStore())) {
      RunStoreBootstrap.reopenPersistedAnalysisRunRequest(store, AnalysisRunId.parse(runId));
      RunStoreBootstrap.transitionAnalysisRun(
          store,
          AnalysisRunId.parse(runId),
          AnalysisRunLifecycleState.QUEUED,
          AnalysisRunLifecycleState.RUNNING);
    }
    assertThat(reopenRequest(fixture, runId).analysisRun().lifecycleState())
        .isEqualTo(AnalysisRunLifecycleState.RUNNING);
    assertAvailability(
        queryTask(fixture.configFile(), environment, runId, taskRef, RESULT_MAX_BYTES),
        runId,
        taskRef,
        "RUNNING");
    assertThat(Files.exists(fixture.providerInvocationMarker())).isFalse();

    try (RunStoreHandle store = RunStoreBootstrap.open(fixture.runStore())) {
      RunStoreBootstrap.transitionAnalysisRun(
          store,
          AnalysisRunId.parse(runId),
          AnalysisRunLifecycleState.RUNNING,
          AnalysisRunLifecycleState.FAILED);
    }
    assertThat(reopenRequest(fixture, runId).analysisRun().lifecycleState())
        .isEqualTo(AnalysisRunLifecycleState.FAILED);
    assertAvailability(
        queryTask(fixture.configFile(), environment, runId, taskRef, RESULT_MAX_BYTES),
        runId,
        taskRef,
        "FAILED");
    assertThat(queryTask(fixture.configFile(), environment, runId, taskRef, 1).exitCode())
        .isNotZero();
    assertThat(Files.exists(fixture.providerInvocationMarker())).isFalse();
  }

  private static void assertAvailability(
      Invocation invocation, String runId, String taskRef, String lifecycleState)
      throws IOException {
    assertThat(invocation.exitCode()).as(invocation.errors()).isZero();
    JsonNode result = JSON.readTree(invocation.output());
    assertThat(result.isObject()).isTrue();
    assertThat(fieldNames(result))
        .containsExactlyInAnyOrder(
            "schemaVersion",
            "runId",
            "taskRef",
            "runLifecycleState",
            "resultAvailability",
            "stageMembership",
            "publication",
            "outcome");
    assertThat(result.path("schemaVersion").asText()).isEqualTo("ontology-task-availability-v1");
    assertThat(result.path("runId").asText()).isEqualTo(runId);
    assertThat(result.path("taskRef").asText()).isEqualTo(taskRef);
    assertThat(result.path("runLifecycleState").asText()).isEqualTo(lifecycleState);
    assertThat(result.path("resultAvailability").asText()).isEqualTo("NO_PUBLISHED_RESULT");
    assertThat(result.path("stageMembership").asText()).isEqualTo("UNVERIFIED");
    assertThat(result.path("publication").isNull()).isTrue();
    assertThat(result.path("outcome").isNull()).isTrue();
  }

  private static PublishedLocal reopenPublishedLocal(
      OntologyConfiguredEntryTest.ConfigFixture fixture, String runId) throws Exception {
    ObjectNode config = (ObjectNode) JSON.readTree(Files.readString(fixture.configFile()));
    try (RunStoreHandle store = RunStoreBootstrap.open(fixture.runStore())) {
      AnalysisRunId analysisRunId = AnalysisRunId.parse(runId);
      AnalysisRunOutput output =
          RunStoreBootstrap.reopenAnalysisRunOutput(store, analysisRunId).orElseThrow();
      PersistedAnalysisRunRequest request =
          RunStoreBootstrap.reopenPersistedAnalysisRunRequest(store, analysisRunId);
      if (output.ontologyOutput() == null || output.ontologyOutput().singleCheckpoint() == null) {
        throw new AssertionError("published scoped fixture has no Step06 single checkpoint");
      }
      CanonicalArtifactPolicyRegistry outputPolicies =
          policy(config.path("policies").path("output").asText());
      CanonicalArtifactPolicyRegistry evidencePolicies =
          policy(config.path("policies").path("evidence").asText());
      CanonicalModuleArtifactStore outputModules =
          new FileSystemCanonicalModuleArtifactStore(
              store, CODEC, outputPolicies, STORE_LIMITS);
      CanonicalAnalysisStepArtifactStore evidenceSteps =
          new FileSystemCanonicalAnalysisStepArtifactStore(
              store, CODEC, evidencePolicies, STORE_LIMITS);
      OntologyUseCheckpoint checkpoint =
          new OntologyCheckpointReader(outputModules, evidenceSteps)
              .reopenUses(
                  output.ontologyOutput().singleCheckpoint(),
                  request.request().selectedSourceBasis());
      assertThat(checkpoint.verifiedCheckpointReceipt().moduleVersion()).isEqualTo("v4");
      assertThat(checkpoint.checkpoint())
          .isEqualTo(output.ontologyOutput().singleCheckpoint());
      assertThat(checkpoint.checkpoint().address())
          .isInstanceOf(AnalysisStepModuleAddress.class);
      AnalysisStepModuleAddress address =
          (AnalysisStepModuleAddress) checkpoint.checkpoint().address();
      assertThat(address.analysisStepKey()).isEqualTo(AnalysisStepKey.FLOW_INTERPRETATION);
      assertThat(address.moduleNumber()).isEqualTo(12);
      assertThat(address.moduleKey()).isEqualTo("ontology-single-recognizer");
      OntologyUsePublishedOutcome outcome =
          checkpoint.publishedOutcomes().stream()
              .filter(value -> value.kind() == OntologyUseKind.LOCAL)
              .findFirst()
              .orElseThrow(() -> new AssertionError("Step06 published no LOCAL outcome"));
      return new PublishedLocal(
          output.ontologyOutput().singleCheckpoint(), request, checkpoint, outcome);
    }
  }

  private static String nonSelectedTaskRef(
      Path root, PersistedAnalysisRunRequest request, Set<String> selectedTaskRefs)
      throws IOException {
    String digest =
        request.request().ontologyInputs().modelExecutionConfigurationRef().sha256().value();
    Path frozen =
        root.resolve("journal").resolve("ontology-configurations").resolve(digest + ".json");
    JsonNode manifest =
        JSON.readTree(Files.readAllBytes(frozen)).path("useExecution").path("useManifest");
    for (JsonNode task : manifest.path("tasks")) {
      String taskRef = task.path("taskRef").asText();
      if (!taskRef.isBlank() && !selectedTaskRefs.contains(taskRef)) return taskRef;
    }
    throw new AssertionError("complete scoped fixture has no actual non-selected taskRef");
  }

  private static PersistedAnalysisRunRequest reopenRequest(
      OntologyConfiguredEntryTest.ConfigFixture fixture, String runId) {
    try (RunStoreHandle store = RunStoreBootstrap.open(fixture.runStore())) {
      return RunStoreBootstrap.reopenPersistedAnalysisRunRequest(
          store, AnalysisRunId.parse(runId));
    }
  }

  private static CanonicalArtifactPolicyRegistry policy(String path) throws IOException {
    return CanonicalArtifactPolicyRegistry.load(
        ImmutableBytes.copyOf(Files.readAllBytes(Path.of(path))), CODEC);
  }

  private static void clearConfiguredTaskSelection(Path configFile) throws IOException {
    ObjectNode config = (ObjectNode) JSON.readTree(Files.readString(configFile));
    config.with("ontology").putArray("selectedSingleTaskRefs");
    config.with("ontology").putArray("selectedPairTaskRefs");
    Files.write(configFile, CODEC.encodeCanonical(config).copyToByteArray());
  }

  private static Invocation queryTask(
      Path config, Map<String, String> environment, String runId, String taskRef, int maxBytes)
      throws Exception {
    return invokeFreshJvm(
        config,
        environment,
        "artifact",
        "--run",
        runId,
        "--key",
        "ONTOLOGY_TASK_RESULT",
        "--task-ref",
        taskRef,
        "--max-bytes",
        Integer.toString(maxBytes));
  }

  private static Invocation invokeFreshJvm(
      Path config, Map<String, String> environment, String operation, String... options)
      throws Exception {
    String configuredHome = System.getProperty("sourceanalysis.framework.home");
    Path frameworkHome =
        configuredHome == null || configuredHome.isBlank()
            ? Path.of(".").toRealPath()
            : Path.of(configuredHome).toRealPath();
    List<String> command = new ArrayList<>();
    command.add(Path.of(System.getProperty("java.home"), "bin", "java").toString());
    command.add("-Dsourceanalysis.framework.home=" + frameworkHome);
    command.add("-cp");
    command.add(System.getProperty("java.class.path"));
    command.add("org.sourceanalysis.app.adapter.cli.SourceAnalysisCli");
    command.add("--config");
    command.add(config.toString());
    command.add(operation);
    command.addAll(List.of(options));

    Path outputFile = Files.createTempFile("ontology-task-artifact-output-", ".txt");
    Path errorFile = Files.createTempFile("ontology-task-artifact-errors-", ".txt");
    Process process = null;
    try {
      ProcessBuilder processBuilder =
          new ProcessBuilder(command)
              .redirectOutput(outputFile.toFile())
              .redirectError(errorFile.toFile());
      processBuilder.environment().putAll(environment);
      process = processBuilder.start();
      if (!process.waitFor(CHILD_JVM_TIMEOUT_SECONDS, TimeUnit.SECONDS)) {
        throw new AssertionError(
            "child JVM timed out: " + operation + " " + List.of(options));
      }
      return new Invocation(
          process.exitValue(), boundedRead(outputFile), boundedRead(errorFile));
    } finally {
      if (process != null) {
        if (process.isAlive()) process.destroyForcibly();
        try {
          process.waitFor(5, TimeUnit.SECONDS);
        } catch (InterruptedException interrupted) {
          Thread.currentThread().interrupt();
        }
      }
      Files.deleteIfExists(outputFile);
      Files.deleteIfExists(errorFile);
    }
  }

  private static String boundedRead(Path file) throws IOException {
    long size = Files.size(file);
    if (size <= CHILD_OUTPUT_LIMIT) {
      return Files.readString(file, StandardCharsets.UTF_8);
    }
    int half = CHILD_OUTPUT_LIMIT / 2;
    return new String(readRange(file, 0, half), StandardCharsets.UTF_8)
        + "\n...[output truncated]...\n"
        + new String(readRange(file, size - half, half), StandardCharsets.UTF_8);
  }

  private static byte[] readRange(Path file, long offset, int length) throws IOException {
    ByteBuffer buffer = ByteBuffer.allocate(length);
    try (FileChannel channel = FileChannel.open(file)) {
      channel.position(offset);
      while (buffer.hasRemaining() && channel.read(buffer) >= 0) {
        // bounded diagnostic read
      }
    }
    return buffer.array();
  }

  private static void installNormalSpeedFakeProvider(
      OntologyConfiguredEntryTest.ConfigFixture fixture, Path capture) throws Exception {
    String java = Path.of(System.getProperty("java.home"), "bin", "java").toString();
    String classPath =
        System.getProperty("surefire.test.class.path", System.getProperty("java.class.path"));
    String script =
        "#!/bin/sh\n"
            + "capture="
            + shellQuote(capture.toString())
            + "\n"
            + "if [ \"$1\" = \"login\" ] && [ \"$2\" = \"status\" ]; then\n"
            + "  printf '%s' logged-in > \"$capture/login-status\"\n"
            + "  printf '%s\\n' 'Logged in using ChatGPT'\n"
            + "  exit 0\n"
            + "fi\n"
            + "previous=0\n"
            + "if [ -f \"$capture/sequence\" ]; then read previous < \"$capture/sequence\"; fi\n"
            + "next=$((previous + 1))\n"
            + "printf '%s' \"$next\" > \"$capture/sequence\"\n"
            + ": > \"$capture/exec-$next.args\"\n"
            + "for arg in \"$@\"; do printf '%s\\n' \"$arg\" >> "
            + "\"$capture/exec-$next.args\"; done\n"
            + "printf '%s' started > \"$0.started\"\n"
            + "schema=''\n"
            + "output=''\n"
            + "while [ \"$#\" -gt 0 ]; do\n"
            + "  case \"$1\" in\n"
            + "    --output-schema) schema=\"$2\"; shift 2 ;;\n"
            + "    --output-last-message) output=\"$2\"; shift 2 ;;\n"
            + "    *) shift ;;\n"
            + "  esac\n"
            + "done\n"
            + "[ -n \"$schema\" ] && [ -n \"$output\" ] || exit 42\n"
            + "cat > \"$capture/exec-$next.prompt\"\n"
            + shellQuote(java)
            + " -cp "
            + shellQuote(classPath)
            + " org.sourceanalysis.app.analysis.interpretation.ontology.ConfiguredCliFakeCodex "
            + "\"$schema\" \"$output\" \"$capture/exec-$next.prompt\" || exit $?\n"
            + "cp \"$output\" \"$capture/exec-$next.response\"\n";
    Files.writeString(fixture.providerExecutable(), script, StandardCharsets.UTF_8);
    if (!fixture.providerExecutable().toFile().setExecutable(true, true)) {
      throw new IOException("configured fake Codex executable could not be enabled");
    }
    ObjectNode config = (ObjectNode) JSON.readTree(Files.readString(fixture.configFile()));
    config.with("modelJobs").with("provider").with("auth").put("codexHomeEnv", "P11_CODEX_HOME");
    Files.write(fixture.configFile(), CODEC.encodeCanonical(config).copyToByteArray());
  }

  private static void assertNormalSpeedCalls(Path capture) throws IOException {
    int requestCount =
        Integer.parseInt(
            Files.readString(capture.resolve("sequence"), StandardCharsets.UTF_8).trim());
    assertThat(requestCount).isPositive();
    for (int index = 1; index <= requestCount; index++) {
      List<String> arguments =
          Files.readAllLines(capture.resolve("exec-" + index + ".args"), StandardCharsets.UTF_8);
      assertThat(arguments).contains("service_tier=\"default\"");
      assertThat(arguments).doesNotContain("service_tier=\"fast\"");
      int disableFastMode = arguments.indexOf("--disable");
      assertThat(disableFastMode).isGreaterThanOrEqualTo(0);
      assertThat(arguments.get(disableFastMode + 1)).isEqualTo("fast_mode");
    }
  }

  private static ObjectNode moduleReferenceJson(ModulePublicationReference reference) {
    if (!(reference.address() instanceof AnalysisStepModuleAddress address)) {
      throw new AssertionError("expected a module publication reference");
    }
    ObjectNode value = JSON.createObjectNode();
    value.putObject("address")
        .put("runId", address.runId().value())
        .put("analysisStepKey", address.analysisStepKey().wireValue())
        .put("moduleNumber", address.moduleNumber())
        .put("moduleKey", address.moduleKey());
    value.put("moduleArtifactRoot", reference.moduleArtifactRoot().value());
    value.put("moduleReceiptId", reference.moduleReceiptId().value());
    value.put("moduleReceiptSha256", reference.moduleReceiptSha256().value());
    return value;
  }

  private static Set<String> fieldNames(JsonNode value) {
    Set<String> names = new HashSet<>();
    value.fieldNames().forEachRemaining(names::add);
    return names;
  }

  private static String runId(Invocation invocation) {
    return invocation.output().lines()
        .filter(line -> line.startsWith("runId="))
        .findFirst()
        .orElseThrow(() -> new AssertionError("configured command did not return runId"))
        .substring("runId=".length());
  }

  private static String shellQuote(String value) {
    return "'" + value.replace("'", "'\\''") + "'";
  }

  private record PublishedLocal(
      ModulePublicationReference checkpointReference,
      PersistedAnalysisRunRequest request,
      OntologyUseCheckpoint checkpoint,
      OntologyUsePublishedOutcome outcome) {}

  private record Invocation(int exitCode, String output, String errors) {}
}
