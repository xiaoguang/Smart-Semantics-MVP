package org.sourceanalysis.app.artifact;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.io.IOException;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import java.util.stream.Stream;
import java.util.stream.StreamSupport;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.sourceanalysis.app.adapter.cli.SourceAnalysisCli;
import org.sourceanalysis.app.analysis.inventory.SourceEntry;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUsePublishedOutcome;
import org.sourceanalysis.app.analysis.knowledge.OntologyCheckpointReader;
import org.sourceanalysis.app.analysis.knowledge.OntologyPublicationSupport;
import org.sourceanalysis.app.analysis.knowledge.OntologyRefinementInput;
import org.sourceanalysis.app.analysis.knowledge.OntologyRefinementOverlay;
import org.sourceanalysis.app.analysis.knowledge.OntologyUseCheckpoint;
import org.sourceanalysis.app.runtime.AnalysisRunOutput;
import org.sourceanalysis.app.artifact.ArtifactId;
import org.sourceanalysis.app.capture.preparation.PreparedSourceArchive;
import org.sourceanalysis.app.runtime.OntologyArtifactReader;
import org.sourceanalysis.app.runtime.OntologyRuntimeCodec;

/** T08 configured-runtime contracts for a real Step06/Step07 base and the closed plan wire. */
class OntologyRefinementConfiguredRuntimeTest {
  private static final ObjectMapper JSON = new ObjectMapper();
  private static final CanonicalJsonCodec CODEC = new CanonicalJsonCodec();
  private static final String PLAN_VERSION = "ontology-refinement-plan-v1";
  private static final String PLAN_V2_VERSION = "ontology-refinement-plan-v2";
  private static final String HTML_KEY = "ONTOLOGY_VIEW_HTML";
  private static final int MAX_ARTIFACT_BYTES = 16_000_000;
  private static final ArtifactStoreLimits ACTUAL_CLI_STORE_LIMITS =
      new ArtifactStoreLimits(1_000, 384_000_000L, 1_000_000_000L, 1_100);

  @TempDir Path temporaryDirectory;

  @org.junit.jupiter.api.BeforeEach
  void usePhysicalTemporaryDirectory() throws IOException {
    temporaryDirectory = temporaryDirectory.toRealPath();
  }

  @Test
  void queuesV9WithoutProviderAndRejectsMissingChangedOrWrongBasisPlans() throws Exception {
    ActualBase base = actualBase(temporaryDirectory.resolve("plan-gates"));
    Path plan = writePlan(base, "t08-plan-gates");
    int providerCalls = providerCalls(base.capture());

    Invocation queued =
        invokeFreshJvm(
            base.refinementConfigFile(),
            base.environment(),
            "start",
            "--target",
            "ontology-refinement",
            "--first-round-model-batch",
            base.singleRun(),
            "--refinement-plan",
            plan.toString());
    assertThat(queued.exitCode()).as(queued.errors()).isZero();
    String refinementRun = runId(queued);
    assertThat(queued.output()).contains("lifecycleState=QUEUED");
    assertThat(documents(base.fixture().runStore()))
        .anyMatch(value -> "analysis-run-request-v7".equals(value.path("schemaVersion").asText()));
    ObjectNode frozenV9 =
        documents(base.fixture().configFile().getParent().resolve("journal")).stream()
            .filter(
                value ->
                    "model-job-execution-config-v9".equals(value.path("schemaVersion").asText()))
            .findFirst()
            .orElseThrow(() -> new AssertionError("missing private refinement v9 config"));
    assertThat(frozenV9.path("refinementExecution").isObject()).isTrue();
    assertThat(providerCalls(base.capture())).isEqualTo(providerCalls);

    Invocation missingPlan =
        invokeFreshJvm(
            base.refinementConfigFile(),
            base.environment(),
            "start",
            "--target",
            "ontology-refinement",
            "--first-round-model-batch",
            base.singleRun());
    assertThat(missingPlan.exitCode()).isNotZero();
    assertThat(providerCalls(base.capture())).isEqualTo(providerCalls);

    ObjectNode changed = (ObjectNode) JSON.readTree(Files.readAllBytes(plan));
    changed.put("planId", "t08-plan-mutated");
    Files.write(plan, CODEC.encodeCanonical(changed).copyToByteArray());
    Invocation changedPlan =
        invokeFreshJvm(
            base.refinementConfigFile(),
            base.environment(),
            "execute-step",
            "--target",
            "ontology-refinement",
            "--run",
            refinementRun,
            "--first-round-model-batch",
            base.singleRun(),
            "--refinement-plan",
            plan.toString());
    assertThat(changedPlan.exitCode()).isNotZero();
    assertThat(providerCalls(base.capture())).isEqualTo(providerCalls);

    Path wrongBasisPlan = writePlan(base, "t08-wrong-basis");
    ObjectNode wrongBasis = (ObjectNode) JSON.readTree(Files.readAllBytes(wrongBasisPlan));
    wrongBasis
        .with("baseCatalogCheckpoint")
        .with("moduleReceiptSha256")
        .put("value", "f".repeat(64));
    Files.write(wrongBasisPlan, CODEC.encodeCanonical(wrongBasis).copyToByteArray());
    Invocation wrongBasisStart =
        invokeFreshJvm(
            base.refinementConfigFile(),
            base.environment(),
            "start",
            "--target",
            "ontology-refinement",
            "--first-round-model-batch",
            base.singleRun(),
            "--refinement-plan",
            wrongBasisPlan.toString());
    assertThat(wrongBasisStart.exitCode()).isNotZero();
    assertThat(providerCalls(base.capture())).isEqualTo(providerCalls);
  }

  @Test
  void acceptsV2WithNullReviewedSupplementFreezesV10AndReopensHtmlWithoutProvider()
      throws Exception {
    ActualBase base = actualBase(temporaryDirectory.resolve("v10-null-supplement"));
    Path plan = writePlanV2(base, "t08-v10-null-supplement");
    int providerCalls = providerCalls(base.capture());

    Invocation start =
        invokeFreshJvm(
            base.refinementConfigFile(),
            base.environment(),
            "start",
            "--target",
            "ontology-refinement",
            "--first-round-model-batch",
            base.singleRun(),
            "--refinement-plan",
            plan.toString());
    assertThat(start.exitCode()).as(start.errors()).isZero();
    String refinementRun = runId(start);
    assertThat(start.output()).contains("lifecycleState=QUEUED");

    ObjectNode frozenV10 =
        documents(base.fixture().configFile().getParent().resolve("journal")).stream()
            .filter(
                value ->
                    "model-job-execution-config-v10".equals(value.path("schemaVersion").asText()))
            .findFirst()
            .orElseThrow(() -> new AssertionError("missing private refinement v10 config"));
    assertThat(frozenV10.path("refinementExecution").path("plan").path("schemaVersion").asText())
        .isEqualTo(PLAN_V2_VERSION);
    assertThat(frozenV10.path("refinementExecution").path("plan").path("reviewedSupplement").isNull())
        .isTrue();

    Invocation execute =
        invokeFreshJvm(
            base.refinementConfigFile(),
            base.environment(),
            "execute-step",
            "--target",
            "ontology-refinement",
            "--run",
            refinementRun,
            "--first-round-model-batch",
            base.singleRun(),
            "--refinement-plan",
            plan.toString());
    assertThat(execute.exitCode()).as(execute.errors()).isZero();
    assertThat(execute.output()).contains("lifecycleState=FINISHED");
    assertThat(providerCalls(base.capture()))
        .as("a V2 null reviewed-supplement plan must not issue Provider work")
        .isEqualTo(providerCalls);

    Invocation html =
        invokeFreshJvm(
            base.refinementConfigFile(),
            base.environment(),
            "artifact",
            "--run",
            refinementRun,
            "--key",
            HTML_KEY,
            "--max-bytes",
            Integer.toString(MAX_ARTIFACT_BYTES));
    assertThat(html.exitCode()).as(html.errors()).isZero();
    assertThat(html.output()).startsWith("<!doctype html>");
  }

  @Test
  void rejectsV1WithReviewedSupplementFieldBeforeProvider() throws Exception {
    ActualBase base = actualBase(temporaryDirectory.resolve("v9-strict-reviewed-supplement"));
    Path plan = writePlan(base, "t08-v9-strict-reviewed-supplement");
    ObjectNode v1WithReviewedSupplement =
        (ObjectNode) JSON.readTree(Files.readAllBytes(plan));
    v1WithReviewedSupplement.putNull("reviewedSupplement");
    Files.write(plan, CODEC.encodeCanonical(v1WithReviewedSupplement).copyToByteArray());
    int providerCalls = providerCalls(base.capture());

    Invocation rejected =
        invokeFreshJvm(
            base.refinementConfigFile(),
            base.environment(),
            "start",
            "--target",
            "ontology-refinement",
            "--first-round-model-batch",
            base.singleRun(),
            "--refinement-plan",
            plan.toString());
    assertThat(rejected.exitCode()).as(rejected.errors()).isNotZero();
    assertThat(providerCalls(base.capture()))
        .as("the strict V1 reader must reject the added field before Provider work")
        .isEqualTo(providerCalls);
    assertThat(documents(base.fixture().configFile().getParent().resolve("journal")))
        .noneMatch(
            value ->
                "model-job-execution-config-v10".equals(value.path("schemaVersion").asText()));
  }

  @Test
  void rejectsV2WithReviewedSupplementHashMismatchOrUnknownSchemaBeforeProvider()
      throws Exception {
    ActualBase base = actualBase(temporaryDirectory.resolve("v10-supplement-preflight"));
    byte[] mismatchBytes =
        "{\"schemaVersion\":\"ontology-reviewed-supplement-v1\"}\n"
            .getBytes(StandardCharsets.UTF_8);
    Path mismatchSupplement =
        base.fixture().configFile().getParent().resolve("reviewed-supplement-hash-mismatch.json");
    Files.write(mismatchSupplement, mismatchBytes);
    Path mismatchPlan = writePlanV2(base, "t08-v10-supplement-hash-mismatch");
    setReviewedSupplement(
        mismatchPlan,
        mismatchSupplement,
        differentSha256(sha256(mismatchBytes)));
    int providerCalls = providerCalls(base.capture());

    Invocation hashMismatch =
        invokeFreshJvm(
            base.refinementConfigFile(),
            base.environment(),
            "start",
            "--target",
            "ontology-refinement",
            "--first-round-model-batch",
            base.singleRun(),
            "--refinement-plan",
            mismatchPlan.toString());
    assertThat(hashMismatch.exitCode()).as(hashMismatch.errors()).isNotZero();
    assertThat(providerCalls(base.capture()))
        .as("a reviewed-supplement hash mismatch must fail before Provider work")
        .isEqualTo(providerCalls);

    byte[] unknownSchemaBytes =
        "{\"schemaVersion\":\"unknown-reviewed-supplement\"}\n"
            .getBytes(StandardCharsets.UTF_8);
    Path unknownSchemaSupplement =
        base.fixture().configFile().getParent().resolve("reviewed-supplement-unknown-schema.json");
    Files.write(unknownSchemaSupplement, unknownSchemaBytes);
    Path unknownSchemaPlan = writePlanV2(base, "t08-v10-supplement-unknown-schema");
    setReviewedSupplement(
        unknownSchemaPlan,
        unknownSchemaSupplement,
        sha256(unknownSchemaBytes));

    Invocation unknownSchema =
        invokeFreshJvm(
            base.refinementConfigFile(),
            base.environment(),
            "start",
            "--target",
            "ontology-refinement",
            "--first-round-model-batch",
            base.singleRun(),
            "--refinement-plan",
            unknownSchemaPlan.toString());
    assertThat(unknownSchema.exitCode()).as(unknownSchema.errors()).isNotZero();
    assertThat(providerCalls(base.capture()))
        .as("an unknown reviewed-supplement schema must fail before Provider work")
        .isEqualTo(providerCalls);
  }

  @Test
  void executesExplicitZeroTaskReuseAndReopensHtmlInFreshJvm() throws Exception {
    ActualBase base = actualBase(temporaryDirectory.resolve("zero-task-reuse"));
    Path plan = writePlan(base, "t08-zero-task-reuse");
    int providerCalls = providerCalls(base.capture());

    Invocation start =
        invokeFreshJvm(
            base.refinementConfigFile(),
            base.environment(),
            "start",
            "--target",
            "ontology-refinement",
            "--first-round-model-batch",
            base.singleRun(),
            "--refinement-plan",
            plan.toString());
    assertThat(start.exitCode()).as(start.errors()).isZero();
    String refinementRun = runId(start);
    ObjectNode frozenV9 =
        documents(base.fixture().configFile().getParent().resolve("journal")).stream()
            .filter(
                value ->
                    "model-job-execution-config-v9".equals(value.path("schemaVersion").asText()))
            .findFirst()
            .orElseThrow(() -> new AssertionError("missing private refinement v9 config"));
    JsonNode resourceDigests = frozenV9.path("refinementExecution").path("resourceDigests");
    JsonNode promptBundleSha256 = resourceDigests.get("promptBundleSha256");
    JsonNode schemaBundleSha256 = resourceDigests.get("schemaBundleSha256");
    assertThat(promptBundleSha256).isNotNull();
    assertThat(promptBundleSha256.isNull()).isTrue();
    assertThat(schemaBundleSha256).isNotNull();
    assertThat(schemaBundleSha256.isNull()).isTrue();

    Invocation execute =
        invokeFreshJvm(
            base.refinementConfigFile(),
            base.environment(),
            "execute-step",
            "--target",
            "ontology-refinement",
            "--run",
            refinementRun,
            "--first-round-model-batch",
            base.singleRun(),
            "--refinement-plan",
            plan.toString());
    assertThat(execute.exitCode()).as(execute.errors()).isZero();
    assertThat(execute.output()).contains("lifecycleState=FINISHED");
    assertThat(providerCalls(base.capture()))
        .as("an explicit zero-task reuse plan must not start a model job")
        .isEqualTo(providerCalls);

    Invocation inspect =
        invokeFreshJvm(
            base.refinementConfigFile(), base.environment(), "inspect", "--run", refinementRun);
    assertThat(inspect.exitCode()).as(inspect.errors()).isZero();
    assertThat(inspect.output()).contains("runId=" + refinementRun, "lifecycleState=FINISHED");

    Invocation html =
        invokeFreshJvm(
            base.refinementConfigFile(),
            base.environment(),
            "artifact",
            "--run",
            refinementRun,
            "--key",
            HTML_KEY,
            "--max-bytes",
            Integer.toString(MAX_ARTIFACT_BYTES));
    assertThat(html.exitCode()).as(html.errors()).isZero();
    assertThat(html.output()).startsWith("<!doctype html>");

    try (RunStoreHandle store = RunStoreBootstrap.open(base.fixture().runStore())) {
      AnalysisRunOutput output =
          RunStoreBootstrap.reopenAnalysisRunOutput(store, AnalysisRunId.parse(refinementRun))
              .orElseThrow();
      assertThat(output.ontologyOutput()).isNotNull();
      assertThat(output.ontologyOutput().catalogCheckpoint()).isNotNull();
    }

    assertThat(refinementArtifact(base, refinementRun, "ONTOLOGY_CATALOG"))
        .contains("REPOSITORY_KNOWLEDGE_ONTOLOGY_CATALOG");
    assertThat(refinementArtifact(base, refinementRun, "ONTOLOGY_COVERAGE"))
        .contains("REPOSITORY_KNOWLEDGE_ONTOLOGY_COVERAGE");
    assertThat(refinementArtifact(base, refinementRun, "ONTOLOGY_ADMISSION"))
        .contains("REPOSITORY_KNOWLEDGE_ONTOLOGY_ADMISSION");
    assertThat(refinementArtifact(base, refinementRun, "ONTOLOGY_SOURCE_MAP"))
        .contains("REPOSITORY_KNOWLEDGE_ONTOLOGY_SOURCE_MAP");

    assertThat(Files.readAllBytes(base.oldOutputPolicyFile()))
        .containsExactly(base.oldOutputPolicyBytes());
  }

  @Test
  void executesOneVerifiedMaterialTaskAndReopensItsFinishedHtmlInFreshJvm() throws Exception {
    ActualBase base = actualBase(temporaryDirectory.resolve("nonempty-material"));
    ObjectNode task = materialTask(base, "t08-nonempty-material");
    Path response = writeEmptyRefinementResponse(base, task.path("taskKey").asText());
    installRefinementTransport(base.fixture(), base.capture(), response);
    ObjectNode refinementConfig =
        (ObjectNode) JSON.readTree(Files.readAllBytes(base.refinementConfigFile()));
    refinementConfig
        .with("modelJobs")
        .with("provider")
        .with("auth")
        .put("codexHomeEnv", "P11_CODEX_HOME");
    Files.write(
        base.refinementConfigFile(), CODEC.encodeCanonical(refinementConfig).copyToByteArray());
    Path plan = writeMaterialPlan(base, "t08-nonempty-material", task, false);
    int providerCalls = providerCalls(base.capture());

    Invocation start =
        invokeFreshJvm(
            base.refinementConfigFile(),
            base.environment(),
            "start",
            "--target",
            "ontology-refinement",
            "--first-round-model-batch",
            base.singleRun(),
            "--refinement-plan",
            plan.toString());
    assertThat(start.exitCode()).as(start.errors()).isZero();
    String refinementRun = runId(start);
    ObjectNode frozenV9 =
        documents(base.fixture().configFile().getParent().resolve("journal")).stream()
            .filter(
                value ->
                    "model-job-execution-config-v9".equals(value.path("schemaVersion").asText()))
            .findFirst()
            .orElseThrow(() -> new AssertionError("missing private refinement v9 config"));
    JsonNode resourceDigests = frozenV9.path("refinementExecution").path("resourceDigests");
    JsonNode promptBundleSha256 = resourceDigests.get("promptBundleSha256");
    JsonNode schemaBundleSha256 = resourceDigests.get("schemaBundleSha256");
    assertThat(promptBundleSha256).isNotNull();
    assertThat(promptBundleSha256.isTextual()).isTrue();
    assertThat(schemaBundleSha256).isNotNull();
    assertThat(schemaBundleSha256.isTextual()).isTrue();

    Invocation execute =
        invokeFreshJvm(
            base.refinementConfigFile(),
            base.environment(),
            "execute-step",
            "--target",
            "ontology-refinement",
            "--run",
            refinementRun,
            "--first-round-model-batch",
            base.singleRun(),
            "--refinement-plan",
            plan.toString());
    assertThat(execute.exitCode()).as(execute.errors()).isZero();
    assertThat(execute.output()).contains("lifecycleState=FINISHED");
    assertThat(providerCalls(base.capture()))
        .as("one nonempty BUILD task must issue exactly one provider request")
        .isEqualTo(providerCalls + 1);

    Invocation inspect =
        invokeFreshJvm(base.refinementConfigFile(), base.environment(), "inspect", "--run", refinementRun);
    assertThat(inspect.exitCode()).as(inspect.errors()).isZero();
    assertThat(inspect.output()).contains("runId=" + refinementRun, "lifecycleState=FINISHED");
    Invocation html =
        invokeFreshJvm(
            base.refinementConfigFile(),
            base.environment(),
            "artifact",
            "--run",
            refinementRun,
            "--key",
            HTML_KEY,
            "--max-bytes",
            Integer.toString(MAX_ARTIFACT_BYTES));
    assertThat(html.exitCode()).as(html.errors()).isZero();
    assertThat(html.output()).startsWith("<!doctype html>");
  }

  @Test
  void executesTwoConfiguredMaterialTasksPersistsOneTimeoutAndReopensRawArtifacts()
      throws Exception {
    ActualBase base = actualBase(temporaryDirectory.resolve("configured-two-task-timeout"));
    String successTaskKey = "aud14-configured-success";
    String failedTaskKey = "aud14-configured-timeout";
    ObjectNode successTask = materialTask(base, successTaskKey);
    ObjectNode failedTask = materialTask(base, failedTaskKey);
    Path response = writeEmptyRefinementResponse(base, successTaskKey);
    int callsBefore = providerCalls(base.capture());
    installRefinementTransport(base.fixture(), base.capture(), response, true);

    ObjectNode refinementConfig =
        (ObjectNode) JSON.readTree(Files.readAllBytes(base.refinementConfigFile()));
    refinementConfig
        .with("modelJobs")
        .with("provider")
        .with("auth")
        .put("codexHomeEnv", "P11_CODEX_HOME");
    refinementConfig.with("modelJobs").with("provider").put("timeoutSeconds", 1);
    Files.write(
        base.refinementConfigFile(), CODEC.encodeCanonical(refinementConfig).copyToByteArray());

    String planId = "aud14-configured-two-task-timeout";
    Path plan =
        writeMaterialPlan(base, planId, List.of(successTask, failedTask), false, 2);
    ObjectNode planWire = readJson(plan);
    assertThat(planWire.path("budget").path("maxStarts").asInt()).isEqualTo(2);
    assertThat(planWire.path("budget").path("maxConcurrency").asInt()).isEqualTo(1);

    Invocation start =
        invokeFreshJvm(
            base.refinementConfigFile(),
            base.environment(),
            "start",
            "--target",
            "ontology-refinement",
            "--first-round-model-batch",
            base.singleRun(),
            "--refinement-plan",
            plan.toString());
    assertThat(start.exitCode()).as(start.errors()).isZero();
    String refinementRun = runId(start);

    Invocation execute =
        invokeFreshJvm(
            base.refinementConfigFile(),
            base.environment(),
            "execute-step",
            "--target",
            "ontology-refinement",
            "--run",
            refinementRun,
            "--first-round-model-batch",
            base.singleRun(),
            "--refinement-plan",
            plan.toString());
    assertThat(execute.exitCode()).as(execute.errors()).isZero();
    assertThat(execute.output()).contains("lifecycleState=FINISHED");
    assertThat(providerCalls(base.capture()))
        .as("the configured two-task plan must reserve exactly two provider starts")
        .isEqualTo(callsBefore + 2);

    Path successJob = refinementJobDirectory(base, refinementRun, successTaskKey);
    Path failedJob = refinementJobDirectory(base, refinementRun, failedTaskKey);
    assertThat(successJob.getFileName().toString()).isEqualTo(successTaskKey);
    assertThat(failedJob.getFileName().toString()).isEqualTo(failedTaskKey);
    Path successOutcomePath = successJob.resolve("ontology-outcome.json");
    Path successRawPath = successJob.resolve("ontology-raw.json");
    Path failedOutcomePath = failedJob.resolve("ontology-outcome.json");
    Path failedRawPath = failedJob.resolve("ontology-raw.json");
    assertThat(Files.exists(successOutcomePath)).isTrue();
    assertThat(Files.exists(successRawPath)).isTrue();
    assertThat(Files.exists(failedOutcomePath)).isTrue();
    assertThat(Files.exists(failedRawPath)).isTrue();

    byte[] canonicalResponse = Files.readAllBytes(response);
    ObjectNode successOutcome = readJson(successOutcomePath);
    ObjectNode successRaw = readJson(successRawPath);
    assertThat(successOutcome.path("taskKey").asText()).isEqualTo(successTaskKey);
    assertThat(successOutcome.path("kind").asText()).isEqualTo("BUILD");
    assertThat(successOutcome.path("metadata").path("requestStarted").asBoolean()).isTrue();
    assertThat(successOutcome.path("metadata").path("requestEnded").asBoolean()).isTrue();
    assertThat(successOutcome.path("metadata").path("structureValid").asBoolean()).isTrue();
    assertThat(successOutcome.path("metadata").path("rawCaptureStatus").asText())
        .isEqualTo("COMPLETE");
    assertThat(successOutcome.path("diagnostics")).isEmpty();
    assertThat(CODEC.encodeCanonical(successOutcome.path("response")).copyToByteArray())
        .isEqualTo(canonicalResponse);
    assertThat(successRaw.path("status").asText()).isEqualTo("COMPLETE");
    assertThat(successRaw.path("actualBytes").asInt()).isEqualTo(canonicalResponse.length);
    assertThat(successRaw.path("capturedUtf8Base64").isTextual()).isTrue();
    assertThat(
            java.util.Base64.getDecoder()
                .decode(successRaw.path("capturedUtf8Base64").asText()))
        .isEqualTo(canonicalResponse);

    ObjectNode failedOutcome = readJson(failedOutcomePath);
    ObjectNode failedRaw = readJson(failedRawPath);
    assertThat(failedOutcome.path("taskKey").asText()).isEqualTo(failedTaskKey);
    assertThat(failedOutcome.path("kind").asText()).isEqualTo("BUILD");
    assertThat(failedOutcome.path("response").isNull()).isTrue();
    assertThat(failedOutcome.path("metadata").path("requestStarted").asBoolean()).isTrue();
    assertThat(failedOutcome.path("metadata").path("requestEnded").asBoolean()).isTrue();
    assertThat(failedOutcome.path("metadata").path("structureValid").asBoolean()).isFalse();
    assertThat(failedOutcome.path("metadata").path("rawCaptureStatus").asText())
        .isEqualTo("NOT_AVAILABLE");
    assertThat(failedOutcome.findValuesAsText("code")).containsExactly("REQUEST_TIMEOUT");
    assertThat(failedRaw.path("status").asText()).isEqualTo("NOT_AVAILABLE");
    assertThat(failedRaw.path("actualBytes").asInt()).isEqualTo(-1);
    assertThat(failedRaw.path("capturedUtf8Base64").isNull()).isTrue();

    int successfulCall = callsBefore + 1;
    int failedCall = callsBefore + 2;
    assertThat(Files.readAllLines(base.capture().resolve("exec-" + successfulCall + ".args")))
        .contains("exec", "--output-schema", "--output-last-message");
    assertThat(Files.size(base.capture().resolve("exec-" + successfulCall + ".prompt")))
        .isPositive();
    assertThat(
            JSON.readTree(
                Files.readAllBytes(base.capture().resolve("exec-" + successfulCall + ".schema"))))
        .isInstanceOf(ObjectNode.class);
    assertThat(Files.readAllBytes(base.capture().resolve("exec-" + successfulCall + ".response")))
        .isEqualTo(canonicalResponse);
    assertThat(Files.readAllLines(base.capture().resolve("exec-" + failedCall + ".args")))
        .contains("exec", "--output-schema", "--output-last-message");
    assertThat(Files.exists(base.capture().resolve("exec-" + failedCall + ".response"))).isFalse();

    ObjectNode reopenedWire;
    ObjectNode inheritedWire;
    try (RunStoreHandle store = RunStoreBootstrap.open(base.fixture().runStore())) {
      AnalysisRunOutput output =
          RunStoreBootstrap.reopenAnalysisRunOutput(store, AnalysisRunId.parse(refinementRun))
              .orElseThrow();
      assertThat(output.ontologyOutput()).isNotNull();
      ModulePublicationReference refinementCheckpoint = output.ontologyOutput().catalogCheckpoint();
      assertThat(refinementCheckpoint).isNotNull();

      CanonicalArtifactPolicyRegistry oldPolicies =
          loadActualPolicies(configuredPolicyPath(base.fixture(), "output"));
      Path refinementOutputPolicy =
          Path.of(
                  JSON.readTree(Files.readAllBytes(base.refinementConfigFile()))
                      .path("policies")
                      .path("output")
                      .asText())
              .toRealPath();
      CanonicalArtifactPolicyRegistry newPolicies = loadActualPolicies(refinementOutputPolicy);
      CanonicalArtifactPolicyRegistry evidencePolicies =
          loadActualPolicies(configuredPolicyPath(base.fixture(), "evidence"));
      CanonicalModuleArtifactStore oldBaseModules =
          new FileSystemCanonicalModuleArtifactStore(
              store, CODEC, oldPolicies, ACTUAL_CLI_STORE_LIMITS);
      CanonicalModuleArtifactStore newOutputModules =
          new FileSystemCanonicalModuleArtifactStore(
              store, CODEC, newPolicies, ACTUAL_CLI_STORE_LIMITS);
      CanonicalAnalysisStepArtifactStore evidenceSteps =
          new FileSystemCanonicalAnalysisStepArtifactStore(
              store, CODEC, evidencePolicies, ACTUAL_CLI_STORE_LIMITS);

      ObjectNode selectedBasis =
          (ObjectNode)
              base.fixture()
                  .config()
                  .path("ontology")
                  .path("evidenceInput")
                  .path("independentlySelectedBasis");
      var sourceBasis = OntologyRuntimeCodec.decodeSelectedSourceBasis(selectedBasis);
      OntologyArtifactReader oldBaseReader =
          new OntologyArtifactReader(oldBaseModules, evidenceSteps);
      OntologyRefinementInput inheritedInput =
          oldBaseReader.readRefinementBase(
              base.catalogCheckpoint(),
              sourceBasis,
              new OntologyRefinementInput.Scope(base.scopeFingerprint(), base.scopeTaskRefs()),
              new OntologyRefinementInput.Budget(planId, 2, 1, 0));
      inheritedWire = OntologyRefinementOverlay.apply(inheritedInput, List.of()).toJson();

      OntologyArtifactReader reader =
          new OntologyArtifactReader(newOutputModules, evidenceSteps, oldBaseModules);
      reopenedWire = reader.reopenRefined(refinementCheckpoint).toJson();
    }

    assertThat(CODEC.encodeCanonical(reopenedWire.path("objects")).copyToByteArray())
        .isEqualTo(CODEC.encodeCanonical(inheritedWire.path("objects")).copyToByteArray());
    assertThat(CODEC.encodeCanonical(reopenedWire.path("relations")).copyToByteArray())
        .isEqualTo(CODEC.encodeCanonical(inheritedWire.path("relations")).copyToByteArray());
    ArrayNode inheritedRaw = (ArrayNode) inheritedWire.path("rawArtifacts");
    ArrayNode reopenedRaw = (ArrayNode) reopenedWire.path("rawArtifacts");
    List<JsonNode> inheritedRawValues =
        StreamSupport.stream(inheritedRaw.spliterator(), false).toList();
    List<JsonNode> reopenedRawValues =
        StreamSupport.stream(reopenedRaw.spliterator(), false).toList();
    assertThat(reopenedRaw.size()).isEqualTo(inheritedRaw.size() + 1);
    assertThat(reopenedRawValues).containsAll(inheritedRawValues);
    List<JsonNode> successfulRaw =
        StreamSupport.stream(reopenedRaw.spliterator(), false)
            .filter(value -> successTaskKey.equals(value.path("taskRef").asText()))
            .toList();
    assertThat(successfulRaw).hasSize(1);
    assertThat(successfulRaw.get(0).path("diagnostic").asText())
        .isEqualTo("ACTUAL_MODEL_RESPONSE_CAPTURED");
    assertThat(successfulRaw.get(0).path("rawBytes").asText().getBytes(StandardCharsets.UTF_8))
        .isEqualTo(canonicalResponse);
    assertThat(reopenedRawValues)
        .noneMatch(value -> failedTaskKey.equals(value.path("taskRef").asText()));
    assertThat(
            StreamSupport.stream(reopenedWire.path("issues").spliterator(), false)
                .toList())
        .anySatisfy(
            issue -> {
              assertThat(issue.path("category").asText()).isEqualTo("reading");
              assertThat(issue.path("targetKey").asText()).isEqualTo(failedTaskKey);
              assertThat(issue.path("reasonCode").asText()).isEqualTo("REQUEST_TIMEOUT");
            });

    Invocation html =
        invokeFreshJvm(
            base.refinementConfigFile(),
            base.environment(),
            "artifact",
            "--run",
            refinementRun,
            "--key",
            HTML_KEY,
            "--max-bytes",
            Integer.toString(MAX_ARTIFACT_BYTES));
    assertThat(html.exitCode()).as(html.errors()).isZero();
    assertThat(html.output()).startsWith("<!doctype html>");
  }

  @Test
  void exactReuseReceiptReusesPriorSuccessfulReadingAcrossFreshCliRunsWithoutProviderOrNewStart()
      throws Exception {
    ActualBase base = actualBase(temporaryDirectory.resolve("exact-reuse-receipt"));
    String taskKey = "t08-exact-reuse-receipt";
    ObjectNode firstTask = materialTask(base, taskKey);
    Path response = writeEmptyRefinementResponse(base, taskKey);
    installRefinementTransport(base.fixture(), base.capture(), response);
    ObjectNode refinementConfig =
        (ObjectNode) JSON.readTree(Files.readAllBytes(base.refinementConfigFile()));
    refinementConfig
        .with("modelJobs")
        .with("provider")
        .with("auth")
        .put("codexHomeEnv", "P11_CODEX_HOME");
    Files.write(
        base.refinementConfigFile(), CODEC.encodeCanonical(refinementConfig).copyToByteArray());
    Path firstPlan = writeMaterialPlan(base, taskKey + "-first", firstTask, false);
    int callsBeforeFirstRun = providerCalls(base.capture());
    long startsBeforeFirstRun = budgetStartCount(base);

    Invocation firstStart =
        invokeFreshJvm(
            base.refinementConfigFile(),
            base.environment(),
            "start",
            "--target",
            "ontology-refinement",
            "--first-round-model-batch",
            base.singleRun(),
            "--refinement-plan",
            firstPlan.toString());
    assertThat(firstStart.exitCode()).as(firstStart.errors()).isZero();
    String firstRun = runId(firstStart);
    Invocation firstExecute =
        invokeFreshJvm(
            base.refinementConfigFile(),
            base.environment(),
            "execute-step",
            "--target",
            "ontology-refinement",
            "--run",
            firstRun,
            "--first-round-model-batch",
            base.singleRun(),
            "--refinement-plan",
            firstPlan.toString());
    assertThat(firstExecute.exitCode()).as(firstExecute.errors()).isZero();
    assertThat(providerCalls(base.capture())).isEqualTo(callsBeforeFirstRun + 1);
    assertThat(budgetStartCount(base)).isEqualTo(startsBeforeFirstRun + 1);

    Path firstJob = refinementJobDirectory(base, firstRun, taskKey);
    ObjectNode firstOutcome = readJson(firstJob.resolve("ontology-outcome.json"));
    ObjectNode firstRaw = readJson(firstJob.resolve("ontology-raw.json"));
    assertThat(firstOutcome).isNotNull();
    assertThat(firstRaw).isNotNull();
    String inputFingerprint = firstOutcome.path("metadata").path("inputFingerprint").asText();
    byte[] rawBytes =
        java.util.Base64.getDecoder()
            .decode(firstRaw.path("capturedUtf8Base64").asText());
    String rawSha256 = sha256(rawBytes);
    ObjectNode exactReuse =
        JSON.createObjectNode()
            .put("priorRunId", firstRun)
            .put("taskKey", taskKey)
            .put("inputFingerprint", inputFingerprint)
            .put("rawSha256", rawSha256);

    ObjectNode secondTask = firstTask.deepCopy();
    secondTask.set("__testExactReuse", exactReuse.deepCopy());
    Path secondPlan =
        writeMaterialPlan(base, taskKey + "-second", secondTask, false);
    int callsBeforeSecondRun = providerCalls(base.capture());
    long startsBeforeSecondRun = budgetStartCount(base);
    Invocation secondStart =
        invokeFreshJvm(
            base.refinementConfigFile(),
            base.environment(),
            "start",
            "--target",
            "ontology-refinement",
            "--first-round-model-batch",
            base.singleRun(),
            "--refinement-plan",
            secondPlan.toString());
    assertThat(secondStart.exitCode()).as(secondStart.errors()).isZero();
    String secondRun = runId(secondStart);
    Invocation secondExecute =
        invokeFreshJvm(
            base.refinementConfigFile(),
            base.environment(),
            "execute-step",
            "--target",
            "ontology-refinement",
            "--run",
            secondRun,
            "--first-round-model-batch",
            base.singleRun(),
            "--refinement-plan",
            secondPlan.toString());
    assertThat(secondExecute.exitCode()).as(secondExecute.errors()).isZero();
    assertThat(providerCalls(base.capture()))
        .as("an exact prior successful reading must not call the Provider again")
        .isEqualTo(callsBeforeSecondRun);
    assertThat(budgetStartCount(base))
        .as("reuse must not reserve another physical model start")
        .isEqualTo(startsBeforeSecondRun);

    Path secondJob = refinementJobDirectory(base, secondRun, taskKey);
    ObjectNode secondOutcome = readJson(secondJob.resolve("ontology-outcome.json"));
    assertThat(secondOutcome.path("metadata").path("exactReuse")).isEqualTo(exactReuse);
    assertThat(Files.readAllBytes(secondJob.resolve("ontology-raw.json")))
        .isEqualTo(Files.readAllBytes(firstJob.resolve("ontology-raw.json")));
    assertThat(secondOutcome.path("rawResponse")).isEqualTo(firstOutcome.path("rawResponse"));

    String wrongRawSha256 = "0".repeat(64).equals(rawSha256) ? "1".repeat(64) : "0".repeat(64);
    String wrongInputFingerprint =
        "0".repeat(64).equals(inputFingerprint) ? "1".repeat(64) : "0".repeat(64);
    for (Map.Entry<String, String> drift :
        Map.of("rawSha256", wrongRawSha256, "inputFingerprint", wrongInputFingerprint)
            .entrySet()) {
      ObjectNode driftReuse = exactReuse.deepCopy().put(drift.getKey(), drift.getValue());
      ObjectNode driftTask = firstTask.deepCopy();
      driftTask.set("__testExactReuse", driftReuse);
      Path driftPlan = writeMaterialPlan(base, taskKey + "-drift-" + drift.getKey(), driftTask, false);
      int callsBeforeDrift = providerCalls(base.capture());
      long startsBeforeDrift = budgetStartCount(base);
      Invocation driftResult =
          invokeFreshJvm(
              base.refinementConfigFile(),
              base.environment(),
              "start",
              "--target",
              "ontology-refinement",
              "--first-round-model-batch",
              base.singleRun(),
              "--refinement-plan",
              driftPlan.toString());
      if (driftResult.exitCode() == 0) {
        driftResult =
            invokeFreshJvm(
                base.refinementConfigFile(),
                base.environment(),
                "execute-step",
                "--target",
                "ontology-refinement",
                "--run",
                runId(driftResult),
                "--first-round-model-batch",
                base.singleRun(),
                "--refinement-plan",
                driftPlan.toString());
      }
      assertThat(driftResult.exitCode()).as(driftResult.errors()).isNotZero();
      assertThat(providerCalls(base.capture())).isEqualTo(callsBeforeDrift);
      assertThat(budgetStartCount(base)).isEqualTo(startsBeforeDrift);
    }
  }

  @Test
  void rejectsPlainOrDriftedMaterialBeforeProviderInvocation() throws Exception {
    ActualBase base = actualBase(temporaryDirectory.resolve("material-gates"));
    ObjectNode task = materialTask(base, "t08-material-gates");
    int providerCalls = providerCalls(base.capture());

    Path missingRecipe = writePlanWithTask(base, "t08-missing-recipe", task, false);
    Invocation missingStart =
        invokeFreshJvm(
            base.refinementConfigFile(),
            base.environment(),
            "start",
            "--target",
            "ontology-refinement",
            "--first-round-model-batch",
            base.singleRun(),
            "--refinement-plan",
            missingRecipe.toString());
    if (missingStart.exitCode() == 0) {
      Invocation missingExecute =
          invokeFreshJvm(
              base.refinementConfigFile(),
              base.environment(),
              "execute-step",
              "--target",
              "ontology-refinement",
              "--run",
              runId(missingStart),
              "--first-round-model-batch",
              base.singleRun(),
              "--refinement-plan",
              missingRecipe.toString());
      assertThat(missingExecute.exitCode()).as(missingExecute.errors()).isNotZero();
    } else {
      assertThat(missingStart.exitCode()).as(missingStart.errors()).isNotZero();
    }
    assertThat(providerCalls(base.capture())).isEqualTo(providerCalls);

    Path driftedRecipe = writeMaterialPlan(base, "t08-drifted-material", task, true);
    Invocation driftStart =
        invokeFreshJvm(
            base.refinementConfigFile(),
            base.environment(),
            "start",
            "--target",
            "ontology-refinement",
            "--first-round-model-batch",
            base.singleRun(),
            "--refinement-plan",
            driftedRecipe.toString());
    if (driftStart.exitCode() == 0) {
      Invocation driftExecute =
          invokeFreshJvm(
              base.refinementConfigFile(),
              base.environment(),
              "execute-step",
              "--target",
              "ontology-refinement",
              "--run",
              runId(driftStart),
              "--first-round-model-batch",
              base.singleRun(),
              "--refinement-plan",
              driftedRecipe.toString());
      assertThat(driftExecute.exitCode()).as(driftExecute.errors()).isNotZero();
    } else {
      assertThat(driftStart.exitCode()).as(driftStart.errors()).isNotZero();
    }
    assertThat(providerCalls(base.capture())).isEqualTo(providerCalls);
  }

  private static ActualBase actualBase(Path root) throws Exception {
    OntologyConfiguredEntryTest.ConfigFixture fixture =
        OntologyConfiguredEntryTest.ConfigFixture.createComplete(root);
    Path capture = Files.createDirectories(root.resolve("transport-capture"));
    installActualTransport(fixture, capture);
    Path codexHome = Files.createDirectories(root.resolve("codex-home"));
    Map<String, String> environment = Map.of("P11_CODEX_HOME", codexHome.toString());

    Invocation singleStart =
        invokeFreshJvm(
            fixture.configFile(), environment, "start", "--target", "ontology-single");
    assertThat(singleStart.exitCode()).as(singleStart.errors()).isZero();
    String singleRun = runId(singleStart);
    Invocation single =
        invokeFreshJvm(
            fixture.configFile(),
            environment,
            "execute-step",
            "--target",
            "ontology-single",
            "--run",
            singleRun);
    assertThat(single.exitCode()).as(single.errors()).isZero();

    Invocation catalogStart =
        invokeFreshJvm(
            fixture.configFile(),
            environment,
            "start",
            "--target",
            "ontology-catalog",
            "--first-round-model-batch",
            singleRun);
    assertThat(catalogStart.exitCode()).as(catalogStart.errors()).isZero();
    String catalogRun = runId(catalogStart);
    Invocation catalog =
        invokeFreshJvm(
            fixture.configFile(),
            environment,
            "execute-step",
            "--target",
            "ontology-catalog",
            "--run",
            catalogRun,
            "--first-round-model-batch",
            singleRun);
    assertThat(catalog.exitCode()).as(catalog.errors()).isZero();

    Invocation coverageArtifact =
        invokeFreshJvm(
            fixture.configFile(),
            environment,
            "artifact",
            "--run",
            catalogRun,
            "--key",
            "ONTOLOGY_COVERAGE",
            "--max-bytes",
            Integer.toString(MAX_ARTIFACT_BYTES));
    assertThat(coverageArtifact.exitCode()).as(coverageArtifact.errors()).isZero();
    JsonNode selectedScope = JSON.readTree(coverageArtifact.output()).path("selectedScope");
    JsonNode expandedTaskRefs = selectedScope.path("expandedTaskRefs");
    assertThat(expandedTaskRefs.isArray()).isTrue();
    List<String> scopeTaskRefAccumulator = new ArrayList<>();
    try (RunStoreHandle store = RunStoreBootstrap.open(fixture.runStore())) {
      AnalysisRunOutput singleOutput =
          RunStoreBootstrap.reopenAnalysisRunOutput(store, AnalysisRunId.parse(singleRun))
              .orElseThrow();
      assertThat(singleOutput.ontologyOutput()).isNotNull();
      assertThat(singleOutput.ontologyOutput().singleCheckpoint()).isNotNull();

      CanonicalArtifactPolicyRegistry outputPolicies =
          loadActualPolicies(configuredPolicyPath(fixture, "output"));
      CanonicalArtifactPolicyRegistry evidencePolicies =
          loadActualPolicies(configuredPolicyPath(fixture, "evidence"));
      CanonicalModuleArtifactStore outputModules =
          new FileSystemCanonicalModuleArtifactStore(
              store, CODEC, outputPolicies, ACTUAL_CLI_STORE_LIMITS);
      CanonicalAnalysisStepArtifactStore evidenceSteps =
          new FileSystemCanonicalAnalysisStepArtifactStore(
              store, CODEC, evidencePolicies, ACTUAL_CLI_STORE_LIMITS);
      OntologyUseCheckpoint first =
          new OntologyCheckpointReader(outputModules, evidenceSteps)
              .reopenUses(
                  singleOutput.ontologyOutput().singleCheckpoint(),
                  singleOutput.ontologyOutput().sourceBasis());
      first.publishedOutcomes().stream()
          .map(OntologyUsePublishedOutcome::taskRef)
          .forEach(scopeTaskRefAccumulator::add);
    }
    expandedTaskRefs.forEach(value -> scopeTaskRefAccumulator.add(value.asText()));
    List<String> scopeTaskRefs = scopeTaskRefAccumulator.stream().distinct().sorted().toList();
    assertThat(scopeTaskRefs).isNotEmpty();
    String scopeFingerprint = scopeFingerprint(scopeTaskRefs);

    Path oldOutputPolicyFile = configuredPolicyPath(fixture, "output");
    byte[] oldOutputPolicyBytes = Files.readAllBytes(oldOutputPolicyFile);
    try (RunStoreHandle store = RunStoreBootstrap.open(fixture.runStore())) {
      AnalysisRunOutput output =
          RunStoreBootstrap.reopenAnalysisRunOutput(store, AnalysisRunId.parse(catalogRun))
              .orElseThrow();
      ModulePublicationReference checkpoint = output.ontologyOutput().catalogCheckpoint();
      return new ActualBase(
          fixture,
          prepareRefinementConfig(fixture, root),
          capture,
          environment,
          singleRun,
          catalogRun,
          scopeTaskRefs,
          scopeFingerprint,
          checkpoint,
          oldOutputPolicyBytes,
          oldOutputPolicyFile);
    }
  }

  private static Path configuredPolicyPath(
      OntologyConfiguredEntryTest.ConfigFixture fixture, String policyName) throws IOException {
    JsonNode configured = fixture.config().path("policies").path(policyName);
    if (!configured.isTextual() || configured.textValue().isBlank()) {
      throw new IOException("missing configured policy path: " + policyName);
    }
    return Path.of(configured.textValue()).toRealPath();
  }

  private static CanonicalArtifactPolicyRegistry loadActualPolicies(Path policyPath)
      throws Exception {
    Method method =
        Class.forName("org.sourceanalysis.app.adapter.cli.OntologyConfiguredRuntime")
            .getDeclaredMethod("loadRegistry", Path.class);
    method.setAccessible(true);
    try {
      return (CanonicalArtifactPolicyRegistry) method.invoke(null, policyPath);
    } catch (InvocationTargetException failure) {
      Throwable cause = failure.getCause();
      if (cause instanceof Exception exception) {
        throw exception;
      }
      if (cause instanceof Error error) {
        throw error;
      }
      throw failure;
    }
  }

  private static Path prepareRefinementConfig(
      OntologyConfiguredEntryTest.ConfigFixture fixture, Path root) throws IOException {
    Path oldOutputPolicy =
        Path.of(fixture.config().path("policies").path("output").asText()).toRealPath();
    byte[] oldOutputPolicyBytes = Files.readAllBytes(oldOutputPolicy);
    Path refinementOutputPolicy = root.resolve("output-policy-registry-v3.json");
    Files.write(refinementOutputPolicy, refinementPolicyBytes(oldOutputPolicyBytes));

    ObjectNode refinementConfig = fixture.config().deepCopy();
    refinementConfig
        .with("policies")
        .put("output", refinementOutputPolicy.toAbsolutePath().toString());
    Path refinementConfigFile = root.resolve("repository-run-refinement-config-v5.json");
    Files.write(
        refinementConfigFile, CODEC.encodeCanonical(refinementConfig).copyToByteArray());
    return refinementConfigFile.toRealPath();
  }

  private static byte[] refinementPolicyBytes(byte[] oldOutputPolicyBytes) throws IOException {
    JsonNode parsed = JSON.readTree(oldOutputPolicyBytes);
    if (!(parsed instanceof ObjectNode document)) {
      throw new IOException("configured output policy is not an object");
    }
    document.remove("artifactPolicyRegistryId");
    ArrayNode values = document.withArray("policies");
    OntologyT10CanonicalStoreContractTest.policy(
        values,
        "REPOSITORY_KNOWLEDGE_ONTOLOGY_ADMISSION",
        "ontology-refinement-admission-v1",
        "repository-knowledge-ontology-admission",
        "application/json",
        "STANDALONE_JSON");
    OntologyT10CanonicalStoreContractTest.policy(
        values,
        "REPOSITORY_KNOWLEDGE_ONTOLOGY_CATALOG",
        "ontology-refinement-catalog-v1",
        "repository-knowledge-ontology-catalog",
        "application/json",
        "STANDALONE_JSON");
    OntologyT10CanonicalStoreContractTest.policy(
        values,
        "REPOSITORY_KNOWLEDGE_ONTOLOGY_COVERAGE",
        "ontology-refinement-coverage-v1",
        "repository-knowledge-ontology-coverage",
        "application/json",
        "STANDALONE_JSON");
    OntologyT10CanonicalStoreContractTest.policy(
        values,
        "REPOSITORY_KNOWLEDGE_ONTOLOGY_REFINEMENT",
        "ontology-refinement-log-v1",
        "repository-knowledge-ontology-refinement",
        "application/x-ndjson",
        "CANONICAL_JSONL");
    OntologyT10CanonicalStoreContractTest.policy(
        values,
        "REPOSITORY_KNOWLEDGE_ONTOLOGY_SOURCE_MAP",
        "ontology-refinement-source-map-v1",
        "repository-knowledge-ontology-source-map",
        "application/x-ndjson",
        "CANONICAL_JSONL");

    List<ObjectNode> sorted = new ArrayList<>();
    values.forEach(
        value -> {
          if (!(value instanceof ObjectNode object)) {
            throw new IllegalArgumentException("output policy entry is not an object");
          }
          sorted.add(object);
        });
    sorted.sort(
        Comparator.comparing((ObjectNode value) -> value.path("artifactType").asText())
            .thenComparing(value -> value.path("schemaVersion").asText()));
    values.removeAll();
    sorted.forEach(values::add);
    document.put(
        "artifactPolicyRegistryId",
        "artifact-policy-registry:"
            + OntologyT10CanonicalStoreContractTest.digest(
                OntologyT10CanonicalStoreContractTest.concat(
                    OntologyT10CanonicalStoreContractTest.frame(
                        "canonical-artifact-policy-registry-id-v2"),
                    OntologyT10CanonicalStoreContractTest.frame(
                        CODEC.encodeCanonical(document).copyToByteArray()))));
    return CODEC.encodeCanonical(document).copyToByteArray();
  }

  private static Path writePlan(ActualBase base, String planId) throws IOException {
    ObjectNode plan = JSON.createObjectNode();
    plan.put("schemaVersion", PLAN_VERSION);
    plan.put("planId", planId);
    plan.set(
        "baseCatalogCheckpoint",
        OntologyPublicationSupport.metadataNode(base.catalogCheckpoint()));
    ObjectNode scope = plan.putObject("scope");
    scope.put("fingerprint", base.scopeFingerprint());
    var taskRefs = scope.putArray("taskRefs");
    base.scopeTaskRefs().forEach(taskRefs::add);
    ObjectNode budget = plan.putObject("budget");
    budget.put("maxStarts", 1);
    budget.put("maxConcurrency", 1);
    plan.putNull("privateImport");
    plan.putNull("historicalReplay");
    plan.putArray("tasks");
    Path path = base.fixture().configFile().getParent().resolve(planId + ".json");
    Files.write(path, CODEC.encodeCanonical(plan).copyToByteArray());
    return path;
  }

  private static Path writePlanV2(ActualBase base, String planId) throws IOException {
    Path path = writePlan(base, planId);
    ObjectNode plan = (ObjectNode) JSON.readTree(Files.readAllBytes(path));
    plan.put("schemaVersion", PLAN_V2_VERSION);
    plan.putNull("reviewedSupplement");
    Files.write(path, CODEC.encodeCanonical(plan).copyToByteArray());
    return path;
  }

  private static void setReviewedSupplement(Path planPath, Path supplementPath, String sha256)
      throws IOException {
    ObjectNode plan = (ObjectNode) JSON.readTree(Files.readAllBytes(planPath));
    plan.putObject("reviewedSupplement")
        .put("path", supplementPath.toAbsolutePath().toString())
        .put("sha256", sha256);
    Files.write(planPath, CODEC.encodeCanonical(plan).copyToByteArray());
  }

  private static Path writePlanWithTask(
      ActualBase base, String planId, ObjectNode task, boolean envelope) throws IOException {
    return writePlanWithTasks(base, planId, List.of(task), envelope, 1);
  }

  private static Path writePlanWithTasks(
      ActualBase base, String planId, List<ObjectNode> taskValues, boolean envelope, int maxStarts)
      throws IOException {
    ObjectNode plan = JSON.createObjectNode();
    plan.put("schemaVersion", PLAN_VERSION);
    plan.put("planId", planId);
    plan.set(
        "baseCatalogCheckpoint",
        OntologyPublicationSupport.metadataNode(base.catalogCheckpoint()));
    ObjectNode scope = plan.putObject("scope");
    scope.put("fingerprint", base.scopeFingerprint());
    ArrayNode taskRefs = scope.putArray("taskRefs");
    base.scopeTaskRefs().forEach(taskRefs::add);
    plan.putObject("budget").put("maxStarts", maxStarts).put("maxConcurrency", 1);
    plan.putNull("privateImport");
    plan.putNull("historicalReplay");
    ArrayNode tasks = plan.putArray("tasks");
    for (ObjectNode task : taskValues) {
      ObjectNode taskWire = task.deepCopy();
      if (envelope) {
        ObjectNode value = tasks.addObject();
        ObjectNode material = value.putObject("material");
        ObjectNode actualInput = (ObjectNode) taskWire.remove("__testActualInput");
        ObjectNode sourceMap = (ObjectNode) taskWire.remove("__testSourceMap");
        ObjectNode exactReuse = (ObjectNode) taskWire.remove("__testExactReuse");
        value.set("task", taskWire);
        material.set("actualInput", actualInput);
        material.set("sourceMap", sourceMap);
        if (exactReuse != null) {
          value.set("exactReuse", exactReuse);
        }
      } else {
        taskWire.remove("__testActualInput");
        taskWire.remove("__testSourceMap");
        tasks.add(taskWire);
      }
    }
    Path path = base.fixture().configFile().getParent().resolve(planId + ".json");
    Files.write(path, CODEC.encodeCanonical(plan).copyToByteArray());
    return path;
  }

  private static Path writeMaterialPlan(
      ActualBase base, String planId, ObjectNode task, boolean driftedSource) throws IOException {
    return writeMaterialPlan(base, planId, List.of(task), driftedSource, 1);
  }

  private static Path writeMaterialPlan(
      ActualBase base,
      String planId,
      List<ObjectNode> tasks,
      boolean driftedSource,
      int maxStarts)
      throws IOException {
    List<ObjectNode> preparedTasks = new ArrayList<>();
    for (ObjectNode task : tasks) {
      ObjectNode copy = task.deepCopy();
      ObjectNode sourceMap = (ObjectNode) copy.remove("__testSourceMap");
      ObjectNode actualInput = (ObjectNode) copy.remove("__testActualInput");
      if (driftedSource) {
        ((ObjectNode) sourceMap.path("readingBlocks").get(0).path("sourceRange"))
            .put("sha256", "f".repeat(64));
      }
      copy.set("__testActualInput", actualInput);
      copy.set("__testSourceMap", sourceMap);
      preparedTasks.add(copy);
    }
    return writePlanWithTasks(base, planId, preparedTasks, true, maxStarts);
  }

  private static ObjectNode materialTask(ActualBase base, String taskKey) throws IOException {
    FrozenEntry entry = frozenEntry(base.fixture());
    String scopeTaskRef = base.scopeTaskRefs().get(0);
    ObjectNode independentlySelectedBasis =
        (ObjectNode)
            base.fixture()
                .config()
                .path("ontology")
                .path("evidenceInput")
                .path("independentlySelectedBasis");
    String sourceKey =
        OntologyPublicationSupport.sourceKeyFor(
            OntologyRuntimeCodec.decodeSelectedSourceBasis(independentlySelectedBasis));
    ObjectNode task =
        JSON.createObjectNode()
            .put("taskKey", taskKey)
            .put("kind", "BUILD")
            .put("question", "核对配置入口的订单读取边界。");
    task.putObject("modelConfiguration")
        .put("model", base.fixture().config().path("modelJobs").path("provider").path("model").asText())
        .put(
            "reasoningEffort",
            base.fixture().config().path("modelJobs").path("provider").path("reasoningEffort").asText())
        .put("serviceTier", "default")
        .put("fastMode", false);
    task.putArray("scopeTaskRefs").add(scopeTaskRef);
    task.putArray("candidateMenu");
    task.putArray("recordKinds").add("objects");
    task.putArray("sourceMenu")
        .addObject()
        .put("shortKey", "entry-source")
        .put("sourceTaskRef", scopeTaskRef)
        .put("sourceKey", sourceKey)
        .put("sourceRef", "S-entry")
        .put("blockRef", "entry-file");

    ObjectNode actualInput = JSON.createObjectNode();
    actualInput.putArray("bodyStore")
        .addObject()
        .put("bodyRef", "B-entry")
        .put("originalBodyRef", "B-entry")
        .put("language", "JAVA")
        .put("text", entry.text());
    ObjectNode sourceUnit = actualInput.putArray("sourceUnits").addObject();
    sourceUnit.put("unitRef", "S-entry");
    sourceUnit.put("role", "BACKEND_IMPLEMENTATION");
    sourceUnit.putArray("useRefs");
    sourceUnit.putArray("selectionRefs");
    sourceUnit.putArray("blocks").addObject().put("blockRef", "entry-file").put("bodyRef", "B-entry");
    ObjectNode sourceMap = JSON.createObjectNode().put("sourceKey", sourceKey);
    sourceMap.putArray("bodyOrigins")
        .addObject()
        .put("bodyRef", "B-entry")
        .put("originalIdentity", "fixture:" + entry.path())
        .putObject("range")
        .put("path", entry.path())
        .put("sha256", entry.sha256())
        .put("startOffsetUtf16", 0)
        .put("text", entry.text());
    sourceMap.putArray("originalBodies")
        .addObject()
        .put("bodyRef", "B-entry")
        .put("originalBodyRef", "B-entry")
        .put("language", "JAVA")
        .put("path", entry.path())
        .put("sha256", entry.sha256())
        .put("text", entry.text());
    sourceMap.putArray("sourceLocators")
        .addObject()
        .put("unitRef", "S-entry")
        .put("path", entry.path())
        .putObject("range")
        .put("startOffsetUtf16", 0)
        .put("lengthUtf16", entry.text().length())
        .put("sha256", entry.sha256())
        .put("text", entry.text());
    sourceMap.putArray("readingBlocks")
        .addObject()
        .put("sourceRef", "S-entry")
        .put("blockRef", "entry-file")
        .put("bodyRef", "B-entry")
        .put("originalBodyRef", "B-entry")
        .putObject("sourceRange")
        .put("bodyRef", "B-entry")
        .put("projectedStartOffsetUtf16", 0)
        .put("sourceStartOffsetUtf16", 0)
        .put("lengthUtf16", entry.text().length())
        .put("path", entry.path())
        .put("sha256", entry.sha256());
    task.set("__testActualInput", actualInput);
    task.set("__testSourceMap", sourceMap);
    return task;
  }

  private static FrozenEntry frozenEntry(OntologyConfiguredEntryTest.ConfigFixture fixture)
      throws IOException {
    String sourceVersionId =
        fixture
            .config()
            .path("ontology")
            .path("evidenceInput")
            .path("independentlySelectedBasis")
            .path("preparedSource")
            .path("sourceVersionId")
            .asText();
    Path archiveRoot = Path.of(fixture.config().path("paths").path("preparedSourceArchive").asText());
    PreparedSourceArchive archive = new PreparedSourceArchive(archiveRoot);
    ArtifactId sourceVersion = ArtifactId.parse(sourceVersionId);
    PreparedSourceArchive.StoredCapture stored = archive.reopen(sourceVersion);
    SourceEntry entry =
        stored.result().entries().stream()
            .filter(value -> "src/main/java/fixture/Entry.java".equals(value.relativePath()))
            .findFirst()
            .orElseThrow(() -> new IOException("configured fixture Entry.java is absent"));
    try (var input = archive.open(sourceVersion, entry)) {
      return new FrozenEntry(
          entry.relativePath(),
          new String(input.readAllBytes(), StandardCharsets.UTF_8),
          entry.sha256().value());
    }
  }

  private static Path writeEmptyRefinementResponse(ActualBase base, String taskKey)
      throws IOException {
    ObjectNode response =
        JSON.createObjectNode()
            .put("schemaVersion", "ontology-refinement-response-v1")
            .put("taskKey", taskKey);
    response.putArray("objects");
    response.putArray("explicitDecisions");
    response.putArray("readRequests");
    response.putArray("issues");
    Path path = base.fixture().configFile().getParent().resolve(taskKey + "-response.json");
    Files.write(path, CODEC.encodeCanonical(response).copyToByteArray());
    return path;
  }

  private static void installRefinementTransport(
      OntologyConfiguredEntryTest.ConfigFixture fixture, Path capture, Path response)
      throws IOException {
    installRefinementTransport(fixture, capture, response, false);
  }

  private static void installRefinementTransport(
      OntologyConfiguredEntryTest.ConfigFixture fixture,
      Path capture,
      Path response,
      boolean timeoutSecondRequest)
      throws IOException {
    int previousCalls = providerCalls(capture);
    int secondCall = previousCalls + 2;
    String script =
        "#!/bin/sh\n"
            + "capture=" + shellQuote(capture.toString()) + "\n"
            + "response=" + shellQuote(response.toString()) + "\n"
            + "timeoutSecondRequest=" + (timeoutSecondRequest ? "1" : "0") + "\n"
            + "secondCall=" + secondCall + "\n"
            + "if [ \"$1\" = \"login\" ] && [ \"$2\" = \"status\" ]; then\n"
            + "  printf '%s' logged-in > \"$capture/login-status\"\n"
            + "  printf '%s\\n' 'Logged in using ChatGPT'\n"
            + "  exit 0\n"
            + "fi\n"
            + "previous=0; if [ -f \"$capture/sequence\" ]; then read previous < \"$capture/sequence\"; fi\n"
            + "next=$((previous + 1)); printf '%s' \"$next\" > \"$capture/sequence\"\n"
            + ": > \"$capture/exec-$next.args\"; for arg in \"$@\"; do printf '%s\\n' \"$arg\" >> \"$capture/exec-$next.args\"; done\n"
            + "[ \"$1\" = \"--no-daemon\" ] && [ \"$2\" = \"--ask-for-approval\" ] && [ \"$3\" = \"never\" ] || exit 41\n"
            + "while [ \"$#\" -gt 0 ] && [ \"$1\" != \"exec\" ]; do shift; done; [ \"$1\" = \"exec\" ] || exit 41; shift\n"
            + "schema=''; output=''; while [ \"$#\" -gt 0 ]; do case \"$1\" in --output-schema) schema=\"$2\"; shift 2;; --output-last-message) output=\"$2\"; shift 2;; *) shift;; esac; done\n"
            + "[ -n \"$schema\" ] && [ -n \"$output\" ] || exit 42\n"
            + "if [ \"$timeoutSecondRequest\" = \"1\" ] && [ \"$next\" = \"$secondCall\" ]; then\n"
            + "  cat > /dev/null\n"
            + "  sleep 2\n"
            + "  exit 0\n"
            + "fi\n"
            + "cat > \"$capture/exec-$next.prompt\"; cp \"$schema\" \"$capture/exec-$next.schema\"; cp \"$response\" \"$output\"; cp \"$output\" \"$capture/exec-$next.response\"\n";
    Files.writeString(fixture.providerExecutable(), script, StandardCharsets.UTF_8);
    if (!fixture.providerExecutable().toFile().setExecutable(true, true)) {
      throw new IOException("configured refinement transport could not be enabled");
    }
    ObjectNode config = fixture.config().deepCopy();
    config.with("modelJobs").with("provider").with("auth").put("codexHomeEnv", "P11_CODEX_HOME");
    Files.write(fixture.configFile(), CODEC.encodeCanonical(config).copyToByteArray());
  }

  private static String shellQuote(String value) {
    return "'" + value.replace("'", "'\\''") + "'";
  }

  private static String refinementArtifact(ActualBase base, String runId, String key)
      throws Exception {
    Invocation artifact =
        invokeFreshJvm(
            base.refinementConfigFile(),
            base.environment(),
            "artifact",
            "--run",
            runId,
            "--key",
            key,
            "--max-bytes",
            Integer.toString(MAX_ARTIFACT_BYTES));
    assertThat(artifact.exitCode()).as(artifact.errors()).isZero();
    return artifact.output();
  }

  private static void installActualTransport(
      OntologyConfiguredEntryTest.ConfigFixture fixture, Path capture) throws Exception {
    Method method =
        OntologyUseConfiguredRuntimeTest.class.getDeclaredMethod(
            "installActualTransport", OntologyConfiguredEntryTest.ConfigFixture.class, Path.class);
    method.setAccessible(true);
    try {
      method.invoke(null, fixture, capture);
    } catch (InvocationTargetException failure) {
      Throwable cause = failure.getCause();
      if (cause instanceof Exception exception) {
        throw exception;
      }
      if (cause instanceof Error error) {
        throw error;
      }
      throw failure;
    }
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
    command.add(SourceAnalysisCli.class.getName());
    command.add("--config");
    command.add(config.toString());
    command.add(operation);
    command.addAll(List.of(options));

    Path outputFile = Files.createTempFile("ontology-refinement-cli-output-", ".txt");
    Path errorFile = Files.createTempFile("ontology-refinement-cli-errors-", ".txt");
    try {
      ProcessBuilder processBuilder = new ProcessBuilder(command);
      processBuilder.environment().putAll(environment);
      Process process =
          processBuilder
              .redirectOutput(outputFile.toFile())
              .redirectError(errorFile.toFile())
              .start();
      assertThat(process.waitFor(30, TimeUnit.SECONDS)).isTrue();
      return new Invocation(
          process.exitValue(),
          Files.readString(outputFile, StandardCharsets.UTF_8),
          Files.readString(errorFile, StandardCharsets.UTF_8));
    } finally {
      Files.deleteIfExists(outputFile);
      Files.deleteIfExists(errorFile);
    }
  }

  private static String runId(Invocation invocation) {
    return invocation.output().lines()
        .filter(line -> line.startsWith("runId="))
        .findFirst()
        .orElseThrow(() -> new AssertionError("missing runId: " + invocation.output()))
        .substring("runId=".length());
  }

  private static int providerCalls(Path capture) throws IOException {
    Path sequence = capture.resolve("sequence");
    return Files.exists(sequence) ? Integer.parseInt(Files.readString(sequence).trim()) : 0;
  }

  private static long budgetStartCount(ActualBase base) throws IOException {
    Path journal = base.fixture().configFile().getParent().resolve("journal");
    if (!Files.exists(journal)) return 0;
    try (Stream<Path> paths = Files.walk(journal)) {
      return paths
          .filter(Files::isRegularFile)
          .filter(
              path ->
                  path.getParent() != null
                      && "starts".equals(path.getParent().getFileName().toString()))
          .count();
    }
  }

  private static Path refinementJobDirectory(ActualBase base, String runId, String taskKey) {
    return base.fixture()
        .configFile()
        .getParent()
        .resolve("journal")
        .resolve("model-jobs")
        .resolve(runId.substring("analysis-run:".length()))
        .resolve("ontology-refinement")
        .resolve(taskKey);
  }

  private static String sha256(byte[] bytes) {
    try {
      return java.util.HexFormat.of()
          .formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
    } catch (NoSuchAlgorithmException unavailable) {
      throw new AssertionError(unavailable);
    }
  }

  private static String differentSha256(String digest) {
    char replacement = digest.charAt(0) == '0' ? '1' : '0';
    return replacement + digest.substring(1);
  }

  private static List<ObjectNode> documents(Path root) throws IOException {
    try (Stream<Path> paths = Files.walk(root)) {
      return paths
          .filter(Files::isRegularFile)
          .map(OntologyRefinementConfiguredRuntimeTest::readJson)
          .filter(value -> value != null)
          .toList();
    }
  }

  private static ObjectNode readJson(Path path) {
    try {
      JsonNode value = JSON.readTree(Files.readAllBytes(path));
      return value instanceof ObjectNode object ? object : null;
    } catch (IOException | RuntimeException ignored) {
      return null;
    }
  }

  private static String scopeFingerprint(List<String> taskRefs) {
    ArrayNode values = JSON.createArrayNode();
    taskRefs.forEach(values::add);
    try {
      return java.util.HexFormat.of()
          .formatHex(
              MessageDigest.getInstance("SHA-256")
                  .digest(CODEC.encodeCanonical(values).copyToByteArray()));
    } catch (NoSuchAlgorithmException impossible) {
      throw new AssertionError(impossible);
    }
  }

  private record Invocation(int exitCode, String output, String errors) {}

  private record ActualBase(
      OntologyConfiguredEntryTest.ConfigFixture fixture,
      Path refinementConfigFile,
      Path capture,
      Map<String, String> environment,
      String singleRun,
      String catalogRun,
      List<String> scopeTaskRefs,
      String scopeFingerprint,
      ModulePublicationReference catalogCheckpoint,
      byte[] oldOutputPolicyBytes,
      Path oldOutputPolicyFile) {}

  private record FrozenEntry(String path, String text, String sha256) {}
}
