package org.sourceanalysis.app.analysis.interpretation.ontology;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.PosixFilePermission;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import org.sourceanalysis.app.analysis.knowledge.OntologyPublicationSupport;
import org.sourceanalysis.app.artifact.AnalysisRunId;
import org.sourceanalysis.app.artifact.CanonicalJsonCodec;
import org.sourceanalysis.app.artifact.ModulePublicationReference;

/** Child-process configured CLI driver for scripted v37 scoped-live acceptance. */
public final class OntologyConfiguredScopedLiveV37Fixture {
  private static final ObjectMapper JSON = new ObjectMapper();
  private static final CanonicalJsonCodec CANONICAL = new CanonicalJsonCodec();
  private static final long CLI_TIMEOUT_SECONDS = 180;

  private OntologyConfiguredScopedLiveV37Fixture() {}

  /** Runs a read-only scope against the registered predecessor and its real test budget binding. */
  public static String verifyReadOnly(
      OntologyConfiguredInitialFreezeFixture.Result initialFreeze,
      Path fixtureRoot,
      ModulePublicationReference handoff,
      ModulePublicationReference predecessor,
      String predecessorCatalogSha256,
      JsonNode predecessorCatalog,
      String selectedRecord,
      JsonNode selectedSource,
      String sourceBasisSha256)
      throws Exception {
    Driver driver = prepare(initialFreeze, fixtureRoot);
    Path root = fixtureRoot.toRealPath();
    JsonNode budget = initialFreeze.frozenConfiguration().at("/orchestration/budget");
    ObjectNode history = JSON.createObjectNode()
        .put("schemaVersion", "object-boundary-budget-config-v1")
        .put("journalRoot", initialFreeze.journalDirectory().toRealPath().toString())
        .put("privateAccountingRunId", "analysis-run:" + OntologyPublicationSupport.sha256Hex(
            UUID.randomUUID().toString().getBytes(StandardCharsets.UTF_8)))
        .put("privateAccountingRunIsNotFormalPublication", true)
        .put("phase", "ontology-refinement")
        .put("cohortId", budget.path("cohortId").asText())
        .put("sourceBasisSha256", sourceBasisSha256)
        .put("maxStarts", budget.path("maxStarts").asInt())
        .put("maxConcurrency", budget.path("cohortMaxConcurrency").asInt())
        .put("externalPhysicalStarts", 0);
    history.set("entryIds", budget.path("completeGeneratedEntryIds").deepCopy());
    history.putArray("externalLedgers");
    history.putArray("targets");
    ObjectNode sourceManifest = JSON.createObjectNode()
        .put("schemaVersion", "generic-refinement-frozen-inputs-v1");
    sourceManifest.putArray("suites").addObject().put("id", "configured-v37-test").putArray("calls");

    ObjectNode scope = JSON.createObjectNode().put("schemaVersion", "ontology-scoped-live-scope-v3");
    ObjectNode historicalAccounting = scope.putObject("historicalAccounting");
    historicalAccounting.set("configuration", writeDeclaration(root.resolve("budget-history.json"), history));
    historicalAccounting.set("sourceManifest", writeDeclaration(root.resolve("history-manifest.json"), sourceManifest));
    scope.putArray("sourceUnits").add(selectedSource.deepCopy());
    ObjectNode group = scope.putArray("scopes").addObject().put("scopeRef", "scope:configured-v37");
    group.putArray("recordRefs").add(selectedRecord);
    group.putArray("sourceRefs").add(selectedSource.path("id").asText());
    group.putArray("allowedChanges");
    group.putNull("correctionRecordRef");
    ObjectNode question = group.putArray("questions").addObject()
        .put("questionRef", "question:configured-v37")
        .put("problem", "Check whether the selected material establishes a new business assertion.");
    question.putArray("targetRefs").add(selectedRecord);
    question.putArray("requestedFacets").add("meaning");
    question.putArray("operationRefs");

    ObjectNode plan = JSON.createObjectNode().put("schemaVersion", "ontology-refinement-plan-v24")
        .put("profile", "DERIVE_REVIEWED_BUSINESS_VIEW")
        .put("mode", "READ_REVIEW_ADOPT")
        .put("expectedBaseCatalogSha256", predecessorCatalogSha256);
    plan.set("semanticHandoffCheckpoint", OntologyPublicationSupport.metadataNode(handoff));
    plan.set("baseViewCheckpoint", OntologyPublicationSupport.metadataNode(predecessor));
    plan.set("scopedLiveScope", writeDeclaration(root.resolve("scope.json"), scope));
    plan.putObject("readingBudget").put("maxNewStarts", 2).put("maxConcurrency", 1);
    plan.putArray("tasks");
    Path planPath = root.resolve("plan-v24.json");
    writeDeclaration(planPath, plan);

    JsonNode queued = successfulJson(driver.start("--target", "ontology-refinement",
        "--refinement-plan", planPath.toString(), "--format", "json"));
    assertThat(queued.path("lifecycleState").asText()).isEqualTo("QUEUED");
    assertThat(queued.path("stage").asText()).isEqualTo("ONTOLOGY_SCOPED_LIVE_READING");
    assertThat(queued.at("/counts/physicalStarts").asInt(-1)).isZero();
    String runId = queued.path("runId").asText();
    AnalysisRunId.parse(runId);

    JsonNode executed = successfulJson(driver.execute("--target", "ontology-refinement", "--run", runId,
        "--refinement-plan", planPath.toString(), "--format", "json"));
    assertThat(executed.path("lifecycleState").asText()).isEqualTo("FINISHED");
    assertThat(executed.at("/counts/physicalStarts").asInt(-1)).isEqualTo(2);
    assertThat(executed.at("/scopedLiveExecution/scopeObservations/0/questions/0/questionRef").asText())
        .isEqualTo(question.path("questionRef").asText());
    JsonNode inspected = successfulJson(driver.inspect("--run", runId, "--target", "ontology-refinement",
        "--refinement-plan", planPath.toString(), "--format", "json"));
    assertThat(inspected.path("lifecycleState").asText()).isEqualTo("FINISHED");
    assertThat(inspected.path("scopedLiveExecution")).isEqualTo(executed.path("scopedLiveExecution"));
    JsonNode ordinary = successfulJson(driver.inspect("--run", runId, "--format", "json"));
    assertThat(ordinary.path("schemaVersion").asText()).isEqualTo("source-analysis-command-result-v4");
    assertThat(ordinary.path("stage").asText()).isEqualTo("ONTOLOGY_SCOPED_LIVE_READING");
    assertThat(ordinary.at("/counts/physicalStarts").isNull()).isTrue();
    for (JsonNode summary : List.of(ordinary, inspected)) {
      List<String> keys = new ArrayList<>();
      summary.at("/outputs/queryableKeys").forEach(key -> keys.add(key.asText()));
      assertThat(keys).containsExactlyInAnyOrder("ONTOLOGY_CATALOG", "ONTOLOGY_COVERAGE",
          "ONTOLOGY_ADMISSION", "ONTOLOGY_VIEW_HTML", "ONTOLOGY_VIEW_MARKDOWN", "ONTOLOGY_BUSINESS_READING");
    }

    JsonNode catalog = successfulJson(driver.artifact("--run", runId, "--key", "ONTOLOGY_CATALOG",
        "--max-bytes", "16000000"));
    assertThat(catalog.at("/derivedView/effectiveCatalog"))
        .isEqualTo(predecessorCatalog.at("/derivedView/effectiveCatalog"));
    JsonNode admission = successfulJson(driver.artifact("--run", runId, "--key", "ONTOLOGY_ADMISSION",
        "--max-bytes", "16000000"));
    assertThat(admission.path("admission").asText()).isEqualTo("WITHHELD");
    JsonNode coverage = successfulJson(driver.artifact("--run", runId, "--key", "ONTOLOGY_COVERAGE",
        "--max-bytes", "16000000"));
    assertThat(coverage.path("schemaVersion").asText()).isEqualTo("ontology-scoped-relation-coverage-v5");
    assertThat(coverage.at("/execution/modelStarts").asInt(-1)).isEqualTo(2);
    JsonNode reading = successfulJson(driver.artifact("--run", runId, "--key", "ONTOLOGY_BUSINESS_READING",
        "--max-bytes", "16000000"));
    assertThat(reading.path("schemaVersion").asText()).isEqualTo("ontology-scoped-relation-reading-v5");
    Invocation markdown = driver.artifact("--run", runId, "--key", "ONTOLOGY_VIEW_MARKDOWN",
        "--max-bytes", "16000000");
    assertThat(markdown.exitCode()).withFailMessage("%s\n%s", markdown.stdout(), markdown.stderr()).isZero();
    assertThat(markdown.stdout()).isNotBlank();
    Invocation html = driver.artifact("--run", runId, "--key", "ONTOLOGY_VIEW_HTML",
        "--max-bytes", "16000000");
    assertThat(html.exitCode()).withFailMessage("%s\n%s", html.stdout(), html.stderr()).isZero();
    assertThat(html.stdout()).contains("<!doctype html>", "business-view-data");
    Invocation privateSourceMap = driver.artifact("--run", runId, "--key", "ONTOLOGY_SOURCE_MAP",
        "--max-bytes", "16000000");
    assertThat(privateSourceMap.exitCode()).isNotZero();
    assertThat(privateSourceMap.stdout()).isEmpty();

    assertThat(Files.readString(driver.captureRoot().resolve("sequence"))).isEqualTo("2");
    JsonNode read = readObject(driver.captureRoot().resolve("exec-1.raw"));
    JsonNode check = readObject(driver.captureRoot().resolve("exec-2.raw"));
    assertThat(read.path("schemaVersion").asText()).isEqualTo("ontology-scoped-relation-response-v3");
    assertThat(read.path("questionAnswers").path(question.path("questionRef").asText()).path("outcome").asText())
        .isEqualTo("UNRESOLVED");
    assertThat(check.path("schemaVersion").asText()).isEqualTo("scoped-atomic-review-response-v3");
    assertThat(check.path("unansweredRequirements").has(question.path("questionRef").asText())).isTrue();
    String receiptDirectory = System.getenv("SOURCE_ANALYSIS_V37_TEST_RECEIPTS");
    if (receiptDirectory != null && !receiptDirectory.isBlank()) {
      Path retained = Files.createDirectories(Path.of(receiptDirectory));
      for (String file : List.of("exec-1.prompt", "exec-1.schema", "exec-1.raw",
          "exec-2.prompt", "exec-2.schema", "exec-2.raw")) {
        Files.copy(driver.captureRoot().resolve(file), retained.resolve(file),
            java.nio.file.StandardCopyOption.REPLACE_EXISTING);
      }
      Files.writeString(retained.resolve("configured-v37-v32.html"), html.stdout(), StandardCharsets.UTF_8);
      Files.writeString(retained.resolve("start.json"), queued.toString(), StandardCharsets.UTF_8);
      Files.writeString(retained.resolve("execute.json"), executed.toString(), StandardCharsets.UTF_8);
      Files.writeString(retained.resolve("fresh-inspect.json"), inspected.toString(), StandardCharsets.UTF_8);
      Files.writeString(retained.resolve("ordinary-inspect.json"), ordinary.toString(), StandardCharsets.UTF_8);
      Files.writeString(retained.resolve("fresh-admission.json"), admission.toString(), StandardCharsets.UTF_8);
      Files.writeString(retained.resolve("fresh-coverage.json"), coverage.toString(), StandardCharsets.UTF_8);
    }
    return runId;
  }

  private static JsonNode successfulJson(Invocation invocation) throws IOException {
    assertThat(invocation.exitCode()).withFailMessage("CLI failed: %s\n%s\n%s",
        invocation.stdoutFile(), invocation.stdout(), invocation.stderr()).isZero();
    return JSON.readTree(invocation.stdout());
  }

  private static ObjectNode writeDeclaration(Path path, ObjectNode value) throws IOException {
    var bytes = CANONICAL.encodeCanonical(value);
    Files.write(path, bytes.copyToByteArray());
    return JSON.createObjectNode().put("file", path.toString())
        .put("sha256", OntologyPublicationSupport.sha256Hex(bytes.copyToByteArray()));
  }

  /** Derives an isolated CLI config without mutating the v38 configuration or its provider ref. */
  public static Driver prepare(
      OntologyConfiguredInitialFreezeFixture.Result initialFreeze, Path fixtureRoot)
      throws IOException {
    if (initialFreeze == null || fixtureRoot == null) {
      throw new IllegalArgumentException("initial freeze and v37 fixture root are required");
    }
    Path originalConfig = initialFreeze.configurationFile().toRealPath();
    Path root = Files.createDirectories(fixtureRoot.toAbsolutePath().normalize()).toRealPath();
    ObjectNode copied = readObject(originalConfig);
    JsonNode frozen = initialFreeze.frozenConfiguration();
    if (!"model-job-execution-config-v38".equals(frozen.path("schemaVersion").asText())) {
      throw new IllegalArgumentException("v37 driver requires the authenticated v38 initial freeze");
    }
    JsonNode authEnv = copied.path("modelJobs").path("provider").path("auth").path("codexHomeEnv");
    if (!authEnv.isTextual() || authEnv.asText().isBlank()) {
      throw new IllegalArgumentException("configured provider must declare its Codex home environment name");
    }

    Path fakeHome = Files.createDirectories(root.resolve("fake-codex-home")).toRealPath();
    Path captureRoot = Files.createDirectories(root.resolve("model-captures")).toRealPath();
    Path fakeExecutable = root.resolve("fake-scoped-live-codex").toAbsolutePath();
    writeFakeCodex(fakeExecutable, captureRoot);
    ((ObjectNode) copied.path("modelJobs").path("provider"))
        .put("executable", fakeExecutable.toString());

    Path derivedConfig = root.resolve("repository-run-config-v37.json");
    Files.write(derivedConfig, CANONICAL.encodeCanonical(copied).copyToByteArray());
    return new Driver(
        root,
        derivedConfig,
        fakeHome,
        authEnv.asText(),
        captureRoot,
        Path.of(System.getProperty("java.home"), "bin", "java").toString(),
        System.getProperty("surefire.test.class.path", System.getProperty("java.class.path")),
        frameworkHome(),
        OntologyConfiguredInitialFreezeFixture.resolveWorkingNodeExecutable());
  }

  private static ObjectNode readObject(Path file) throws IOException {
    JsonNode parsed = JSON.readTree(Files.readAllBytes(file));
    if (!(parsed instanceof ObjectNode object)) {
      throw new IllegalArgumentException("configured CLI source file must be a JSON object");
    }
    return object;
  }

  private static void writeFakeCodex(Path executable, Path captureRoot) throws IOException {
    String javaExecutable = Path.of(System.getProperty("java.home"), "bin", "java").toString();
    String classPath = System.getProperty("surefire.test.class.path", System.getProperty("java.class.path"));
    String helperClass = ConfiguredCliFakeScopedLiveCodex.class.getName();
    String script = "#!/bin/sh\n"
        + "capture=" + shellQuoted(captureRoot.toString()) + "\n"
        + "if [ \"$1\" = login ] && [ \"$2\" = status ]; then printf '%s\\n' 'Logged in using ChatGPT'; exit 0; fi\n"
        + "n=0; [ ! -f \"$capture/sequence\" ] || read n < \"$capture/sequence\"; n=$((n+1)); printf '%s' \"$n\" > \"$capture/sequence\"\n"
        + "while [ \"$#\" -gt 0 ] && [ \"$1\" != exec ]; do shift; done; [ \"$1\" = exec ] || exit 41; shift\n"
        + "schema=''; output=''; while [ \"$#\" -gt 0 ]; do case \"$1\" in --output-schema) schema=\"$2\"; shift 2;; --output-last-message) output=\"$2\"; shift 2;; *) shift;; esac; done\n"
        + "[ -n \"$schema\" ] && [ -n \"$output\" ] || exit 42; prompt=\"$capture/exec-$n.prompt\"; cat > \"$prompt\"\n"
        + "cp \"$prompt\" \"$capture/exec-$n.request\"\n"
        + "cp \"$schema\" \"$capture/exec-$n.schema\"\n"
        + shellQuoted(javaExecutable) + " -cp " + shellQuoted(classPath) + " " + helperClass
        + " \"$schema\" \"$output\" \"$prompt\" > \"$capture/exec-$n.stdout\" 2> \"$capture/exec-$n.stderr\" || exit $?\n"
        + "cp \"$output\" \"$capture/exec-$n.raw\"\n";
    Files.writeString(executable, script, StandardCharsets.UTF_8);
    Files.setPosixFilePermissions(
        executable,
        EnumSet.of(
            PosixFilePermission.OWNER_READ,
            PosixFilePermission.OWNER_WRITE,
            PosixFilePermission.OWNER_EXECUTE));
  }

  private static String shellQuoted(String value) {
    return "'" + value.replace("'", "'\"'\"'") + "'";
  }

  private static String frameworkHome() throws IOException {
    String configured = System.getProperty("sourceanalysis.framework.home");
    return configured == null || configured.isBlank()
        ? Path.of(".").toRealPath().toString()
        : Path.of(configured).toRealPath().toString();
  }

  public static final class Driver {
    private final Path root;
    private final Path configurationFile;
    private final Path fakeHome;
    private final String authEnvironmentName;
    private final Path captureRoot;
    private final String javaExecutable;
    private final String classPath;
    private final String frameworkHome;
    private final Path nodeExecutable;
    private final AtomicInteger invocationNumber = new AtomicInteger();

    private Driver(
        Path root,
        Path configurationFile,
        Path fakeHome,
        String authEnvironmentName,
        Path captureRoot,
        String javaExecutable,
        String classPath,
        String frameworkHome,
        Path nodeExecutable) {
      this.root = root;
      this.configurationFile = configurationFile;
      this.fakeHome = fakeHome;
      this.authEnvironmentName = authEnvironmentName;
      this.captureRoot = captureRoot;
      this.javaExecutable = javaExecutable;
      this.classPath = classPath;
      this.frameworkHome = frameworkHome;
      this.nodeExecutable = nodeExecutable;
    }

    public Invocation start(String... options) throws Exception {
      return invoke("start", options);
    }

    public Invocation execute(String... options) throws Exception {
      return invoke("execute-step", options);
    }

    public Invocation inspect(String... options) throws Exception {
      return invoke("inspect", options);
    }

    public Invocation artifact(String... options) throws Exception {
      return invoke("artifact", options);
    }

    public Path configurationFile() {
      return configurationFile;
    }

    public Path captureRoot() {
      return captureRoot;
    }

    private Invocation invoke(String operation, String... options) throws Exception {
      int sequence = invocationNumber.incrementAndGet();
      String stem = String.format(java.util.Locale.ROOT, "cli-%02d-%s", sequence, operation);
      Path stdoutFile = root.resolve(stem + ".stdout");
      Path stderrFile = root.resolve(stem + ".stderr");
      List<String> command = new ArrayList<>();
      command.add(javaExecutable);
      command.add("-Dsourceanalysis.framework.home=" + frameworkHome);
      command.add("-cp");
      command.add(classPath);
      command.add("org.sourceanalysis.app.adapter.cli.SourceAnalysisCli");
      command.add("--config");
      command.add(configurationFile.toString());
      command.add(operation);
      command.addAll(List.of(options));
      ProcessBuilder builder = new ProcessBuilder(command)
          .directory(root.toFile())
          .redirectOutput(stdoutFile.toFile())
          .redirectError(stderrFile.toFile());
      var environment = builder.environment();
      for (String name : List.of(
          "OPENAI_API_KEY", "OPENAI_ADMIN_KEY", "OPENAI_BASE_URL", "OPENAI_ORG_ID",
          "OPENAI_PROJECT_ID")) {
        environment.remove(name);
      }
      environment.put(authEnvironmentName, fakeHome.toString());
      environment.put("SOURCE_ANALYSIS_FRONTEND_NODE", nodeExecutable.toString());
      Process process = builder.start();
      if (!process.waitFor(CLI_TIMEOUT_SECONDS, TimeUnit.SECONDS)) {
        process.destroyForcibly();
        process.waitFor(5, TimeUnit.SECONDS);
        throw new AssertionError("configured scoped-live CLI timed out for " + operation);
      }
      return new Invocation(
          process.exitValue(),
          Files.readString(stdoutFile, StandardCharsets.UTF_8),
          Files.readString(stderrFile, StandardCharsets.UTF_8),
          stdoutFile,
          stderrFile,
          captureRoot,
          configurationFile);
    }
  }

  public record Invocation(
      int exitCode,
      String stdout,
      String stderr,
      Path stdoutFile,
      Path stderrFile,
      Path captureRoot,
      Path configurationFile) {}
}
