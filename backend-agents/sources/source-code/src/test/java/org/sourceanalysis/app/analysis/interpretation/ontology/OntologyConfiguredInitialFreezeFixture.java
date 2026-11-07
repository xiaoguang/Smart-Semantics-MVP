package org.sourceanalysis.app.analysis.interpretation.ontology;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.io.IOException;
import java.security.MessageDigest;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.PosixFilePermission;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HexFormat;
import java.util.List;
import java.util.concurrent.TimeUnit;
import org.sourceanalysis.app.artifact.AnalysisRunId;
import org.sourceanalysis.app.artifact.ArtifactReference;
import org.sourceanalysis.app.artifact.CanonicalJsonCodec;
import org.sourceanalysis.app.artifact.RunStoreBootstrap;
import org.sourceanalysis.app.artifact.RunStoreHandle;
import org.sourceanalysis.app.runtime.AnalysisRunLifecycleState;
import org.sourceanalysis.app.runtime.AnalysisRunReference;
import org.sourceanalysis.app.runtime.AnalysisRunRequest;
import org.sourceanalysis.app.runtime.OntologyRunInputs;
import org.sourceanalysis.app.runtime.PersistedAnalysisRunRequest;
import org.sourceanalysis.app.runtime.SelectedSourceBasis;
import org.sourceanalysis.app.runtime.OntologyRuntimeCodec;

/** Builds and starts one isolated configured scoped run, without dispatching model work. */
public final class OntologyConfiguredInitialFreezeFixture {
  private static final ObjectMapper JSON = new ObjectMapper();
  private static final CanonicalJsonCodec CANONICAL = new CanonicalJsonCodec();
  private static final long START_TIMEOUT_SECONDS = 180;
  private static final String EXPECTED_FROZEN_SCHEMA = "model-job-execution-config-v38";
  private static final String EXPECTED_SYNTHETIC_XML_DIAGNOSTIC =
      "[Fatal Error] :1:1: Premature end of file.";

  private OntologyConfiguredInitialFreezeFixture() {}

  /**
   * Starts the real configured frontend-registered ontology flow against the supplied prepared
   * source and registries. The launcher authenticates only as a synthetic Codex process and fails
   * closed if the CLI attempts provider execution.
   */
  public static Result start(
      Path fixtureRoot,
      Path runStoreRoot,
      Path preparedSourceArchive,
      Path evidencePolicy,
      Path technicalPolicy,
      Path sourcePreparationPolicy,
      Path outputPolicy,
      OntologyRunInputs inputs,
      SelectedSourceBasis basis,
      String entryId)
      throws Exception {
    if (fixtureRoot == null || runStoreRoot == null || preparedSourceArchive == null
        || evidencePolicy == null || technicalPolicy == null || sourcePreparationPolicy == null
        || outputPolicy == null || inputs == null || basis == null) {
      throw new IllegalArgumentException("configured initial-freeze fixture inputs are required");
    }
    Path root = Files.createDirectories(fixtureRoot.toAbsolutePath().normalize()).toRealPath();
    Path store = existingDirectory(runStoreRoot);
    Path archive = existingDirectory(preparedSourceArchive);
    Path evidence = existingFile(evidencePolicy);
    Path technical = existingFile(technicalPolicy);
    Path sourcePolicy = existingFile(sourcePreparationPolicy);
    Path outputPolicyFile = existingFile(outputPolicy);
    if (!basis.equals(inputs.evidenceInput().expectedSourceBasis())) {
      throw new IllegalArgumentException("configured initial-freeze fixture requires the exact source basis");
    }

    Path journal = Files.createDirectories(root.resolve("journal")).toRealPath();
    Path fakeHome = Files.createDirectories(root.resolve("fake-codex-home")).toRealPath();
    Path fakeExecutable = root.resolve("fake-codex").toAbsolutePath();
    Path dispatchMarker = fakeHome.resolve("dispatch-attempted");
    writeFakeCodex(fakeExecutable);

    ObjectNode requestJson =
        new OntologyRuntimeCodec().requestJson(AnalysisRunRequest.ontology(inputs, basis));
    JsonNode ontologyRequest = requestJson.path("ontologyInputs");
    JsonNode selectedBasis = requestJson.path("selectedSourceBasis");
    JsonNode publication = selectedBasis.path("preparedSource").path("publication");
    if (!publication.isObject()) {
      throw new IllegalArgumentException("prepared source publication is required");
    }

    ObjectNode config = JSON.createObjectNode().put("schemaVersion", "repository-run-config-v5");
    ObjectNode paths = config.putObject("paths");
    paths.put("runStore", store.toString());
    paths.put("preparedSourceArchive", archive.toString());
    paths.put("journalDirectory", journal.toString());
    ObjectNode policies = config.putObject("policies");
    policies.put("evidence", evidence.toString());
    policies.put("technical", technical.toString());
    policies.put("sourcePreparation", sourcePolicy.toString());
    policies.put("output", outputPolicyFile.toString());
    config.putObject("source").set("preparedPublication", publication.deepCopy());

    ObjectNode ontology = config.putObject("ontology");
    ontology.set("evidenceInput", ontologyRequest.path("evidenceInput").deepCopy());
    ontology.set("navigationPublication", nullableCopy(ontologyRequest.get("navigationPublication")));
    ontology.set("persistencePublication", nullableCopy(ontologyRequest.get("persistencePublication")));
    ontology.set("profile", ontologyRequest.path("profile").deepCopy());
    ontology.put("manifestFingerprint", inputs.manifestFingerprint());
    ontology.putArray("selectedSingleTaskRefs");
    ontology.putArray("selectedPairTaskRefs");

    ObjectNode modelJobs = config.putObject("modelJobs").put("maxConcurrentJobs", 1).putObject("provider");
    modelJobs.put("kind", "codexSubscription");
    modelJobs.put("executable", fakeExecutable.toString());
    modelJobs.put("quotaScope", "v37-initial-freeze-fixture");
    modelJobs.putObject("auth").put("mode", "chatgpt").put("codexHomeEnv", "CODEX_HOME");
    modelJobs.put("timeoutSeconds", 10);
    modelJobs.put("model", "gpt-5.6-luna");
    modelJobs.put("reasoningEffort", "low");
    modelJobs.put("maxConcurrentJobs", 1);

    Path configFile = root.resolve("repository-run-config.json");
    Files.write(configFile, CANONICAL.encodeCanonical(config).copyToByteArray());
    List<String> command = new ArrayList<>();
    command.add(Path.of(System.getProperty("java.home"), "bin", "java").toString());
    command.add("-Dsourceanalysis.framework.home=" + frameworkHome());
    command.add("-cp");
    command.add(System.getProperty("java.class.path"));
    command.add("org.sourceanalysis.app.adapter.cli.SourceAnalysisCli");
    command.add("--config");
    command.add(configFile.toString());
    command.add("start");
    command.add("--target");
    command.add("ontology-single");
    command.add("--scope");
    command.add("frontend-registered");
    command.add("--max-starts");
    command.add("10");
    if (entryId != null && !entryId.isBlank()) {
      command.add("--include-entry");
      command.add(entryId);
    }

    Path stdout = root.resolve("start.stdout");
    Path stderr = root.resolve("start.stderr");
    ProcessBuilder builder = new ProcessBuilder(command)
        .directory(root.toFile())
        .redirectOutput(stdout.toFile())
        .redirectError(stderr.toFile());
    var environment = builder.environment();
    for (String name : List.of(
        "OPENAI_API_KEY", "OPENAI_ADMIN_KEY", "OPENAI_BASE_URL", "OPENAI_ORG_ID",
        "OPENAI_PROJECT_ID")) {
      environment.remove(name);
    }
    environment.put("CODEX_HOME", fakeHome.toString());
    environment.put("SOURCE_ANALYSIS_FRONTEND_NODE", resolveWorkingNodeExecutable().toString());
    Process process = builder.start();
    if (!process.waitFor(START_TIMEOUT_SECONDS, TimeUnit.SECONDS)) {
      process.destroyForcibly();
      process.waitFor(5, TimeUnit.SECONDS);
      throw new AssertionError("configured initial ontology start timed out");
    }
    String output = Files.readString(stdout, StandardCharsets.UTF_8);
    String errors = Files.readString(stderr, StandardCharsets.UTF_8);
    if (process.exitValue() != 0 || !onlyExpectedSyntheticXmlDiagnostics(errors)) {
      throw new AssertionError(
          "configured initial ontology start failed: exit=" + process.exitValue()
              + ", stdout=" + output + ", stderr=" + errors);
    }
    if (Files.exists(dispatchMarker)) {
      throw new AssertionError("configured start unexpectedly attempted model dispatch");
    }
    AnalysisRunId runId = runIdFromOutput(output);

    try (RunStoreHandle runStore = RunStoreBootstrap.open(store)) {
      AnalysisRunReference run = RunStoreBootstrap.reopenAnalysisRun(runStore, runId);
      PersistedAnalysisRunRequest persisted =
          RunStoreBootstrap.reopenPersistedAnalysisRunRequest(runStore, runId);
      ArtifactReference frozenRef =
          persisted.request().ontologyInputs().modelExecutionConfigurationRef();
      if (run.lifecycleState() != AnalysisRunLifecycleState.QUEUED
          || !persisted.analysisRun().equals(run)
          || !basis.equals(persisted.request().selectedSourceBasis())) {
        throw new AssertionError("configured start did not persist the expected queued source run");
      }
      Path frozenFile = journal.resolve("ontology-configurations")
          .resolve(frozenRef.sha256().value() + ".json");
      if (!Files.isRegularFile(frozenFile) || Files.isSymbolicLink(frozenFile)) {
        throw new AssertionError("configured start did not save its frozen model configuration");
      }
      byte[] frozenBytes = Files.readAllBytes(frozenFile);
      if (!sha256(frozenBytes).equals(frozenRef.sha256().value())
          || !frozenRef.artifactId().value().equals("model-job-execution-config:" + frozenRef.sha256().value())) {
        throw new AssertionError("persisted frozen configuration bytes do not match the run reference");
      }
      JsonNode frozenNode = CANONICAL.parseCanonical(
          org.sourceanalysis.app.artifact.ImmutableBytes.copyOf(frozenBytes));
      if (!(frozenNode instanceof ObjectNode frozen)
          || !EXPECTED_FROZEN_SCHEMA.equals(frozen.path("schemaVersion").asText())) {
        throw new AssertionError("initial scoped run did not freeze the expected v38 configuration");
      }
      return new Result(run, frozenRef, configFile, journal, fakeExecutable, frozen);
    }
  }

  private static void writeFakeCodex(Path executable) throws IOException {
    String script = "#!/bin/sh\n"
        + "if [ \"$1\" = \"login\" ] && [ \"$2\" = \"status\" ]; then\n"
        + "  printf '%s\\n' 'Logged in using ChatGPT'\n"
        + "  exit 0\n"
        + "fi\n"
        + "printf '%s\\n' 'unexpected provider dispatch' > \"$CODEX_HOME/dispatch-attempted\"\n"
        + "exit 91\n";
    Files.writeString(executable, script, StandardCharsets.UTF_8);
    Files.setPosixFilePermissions(
        executable,
        EnumSet.of(
            PosixFilePermission.OWNER_READ,
            PosixFilePermission.OWNER_WRITE,
            PosixFilePermission.OWNER_EXECUTE));
  }

  private static boolean onlyExpectedSyntheticXmlDiagnostics(String errors) {
    return errors.lines()
        .filter(line -> !line.isBlank())
        .allMatch(EXPECTED_SYNTHETIC_XML_DIAGNOSTIC::equals);
  }

  static Path resolveWorkingNodeExecutable() throws IOException {
    String pathValue = System.getenv("PATH");
    if (pathValue == null || pathValue.isBlank()) {
      throw new AssertionError("test process PATH is empty; a working Node executable is required");
    }
    for (String entry : pathValue.split(java.util.regex.Pattern.quote(java.io.File.pathSeparator))) {
      if (entry.isBlank()) continue;
      Path directory = Path.of(entry).toAbsolutePath().normalize();
      for (String executableName : List.of("node", "node.exe")) {
        Path candidate = directory.resolve(executableName);
        if (Files.isRegularFile(candidate) && Files.isExecutable(candidate)) return candidate.toRealPath();
      }
    }
    throw new AssertionError("no working Node executable found on test process PATH: " + pathValue);
  }

  private static JsonNode nullableCopy(JsonNode value) {
    return value == null || value.isNull()
        ? com.fasterxml.jackson.databind.node.NullNode.getInstance()
        : value.deepCopy();
  }

  private static String sha256(byte[] bytes) {
    try {
      return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
    } catch (java.security.NoSuchAlgorithmException unavailable) {
      throw new IllegalStateException("SHA-256 is unavailable", unavailable);
    }
  }

  private static Path existingDirectory(Path path) throws IOException {
    Path actual = path.toRealPath();
    if (!Files.isDirectory(actual) || Files.isSymbolicLink(path)) {
      throw new IllegalArgumentException("fixture directory is not a real directory");
    }
    return actual;
  }

  private static Path existingFile(Path path) throws IOException {
    Path actual = path.toRealPath();
    if (!Files.isRegularFile(actual) || Files.isSymbolicLink(path)) {
      throw new IllegalArgumentException("fixture policy is not a regular file");
    }
    return actual;
  }

  private static String frameworkHome() throws IOException {
    String configured = System.getProperty("sourceanalysis.framework.home");
    return configured == null || configured.isBlank()
        ? Path.of(".").toRealPath().toString()
        : Path.of(configured).toRealPath().toString();
  }

  private static AnalysisRunId runIdFromOutput(String output) {
    return output.lines()
        .filter(line -> line.startsWith("runId="))
        .findFirst()
        .map(line -> AnalysisRunId.parse(line.substring("runId=".length())))
        .orElseThrow(() -> new AssertionError("configured start did not report runId="));
  }

  public record Result(
      AnalysisRunReference run,
      ArtifactReference frozenConfigurationRef,
      Path configurationFile,
      Path journalDirectory,
      Path fakeCodexExecutable,
      ObjectNode frozenConfiguration) {

    public Result {
      frozenConfiguration = frozenConfiguration.deepCopy();
    }

    @Override
    public ObjectNode frozenConfiguration() {
      return frozenConfiguration.deepCopy();
    }
  }
}
