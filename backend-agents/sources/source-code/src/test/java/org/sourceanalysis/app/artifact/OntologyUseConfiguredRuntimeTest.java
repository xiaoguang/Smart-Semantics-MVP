package org.sourceanalysis.app.artifact;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.api.Assertions.assertAll;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.RecordComponent;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.HexFormat;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Stream;
import java.util.stream.StreamSupport;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyEvidenceCorpus;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyRequestFactory;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyProfile;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyRecordRef;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUseJobOutcome;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUseKind;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUseMaterials;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUsePublishedOutcome;
import org.sourceanalysis.app.analysis.interpretation.ontology.UseTaskManifest;
import org.sourceanalysis.app.analysis.inventory.PreparedVerifiedSourceTextReader;
import org.sourceanalysis.app.analysis.inventory.SourcePreparationReader;
import org.sourceanalysis.app.analysis.inventory.VerifiedSourceInventoryReference;
import org.sourceanalysis.app.analysis.inventory.VerifiedSourceTextDocument;
import org.sourceanalysis.app.analysis.inventory.VerifiedSourceTextSet;
import org.sourceanalysis.app.analysis.knowledge.OntologyCatalogPublisher;
import org.sourceanalysis.app.analysis.knowledge.OntologyCheckpointReader;
import org.sourceanalysis.app.analysis.knowledge.OntologyPublication;
import org.sourceanalysis.app.analysis.knowledge.OntologyPublicationSupport;
import org.sourceanalysis.app.analysis.knowledge.OntologyRefinementInput;
import org.sourceanalysis.app.analysis.knowledge.OntologyRefinementOverlay;
import org.sourceanalysis.app.analysis.knowledge.OntologyScopedCatalogCheckpoint;
import org.sourceanalysis.app.analysis.knowledge.OntologyScopedComputationCheckpoint;
import org.sourceanalysis.app.analysis.knowledge.OntologyUseCheckpoint;
import org.sourceanalysis.app.capture.preparation.PreparedSourceArchive;
import org.sourceanalysis.app.runtime.AnalysisExecutionIntent;
import org.sourceanalysis.app.runtime.AnalysisRunOutput;
import org.sourceanalysis.app.runtime.AnalysisRunReference;
import org.sourceanalysis.app.runtime.AnalysisRunRequest;
import org.sourceanalysis.app.runtime.AnalysisStepExecutionRequest;
import org.sourceanalysis.app.runtime.ArtifactQuery;
import org.sourceanalysis.app.runtime.ArtifactView;
import org.sourceanalysis.app.runtime.BusinessOutputArtifactKey;
import org.sourceanalysis.app.runtime.CompletedBusinessArtifactReader;
import org.sourceanalysis.app.runtime.LocalRepositoryAnalysisAgent;
import org.sourceanalysis.app.runtime.OntologyArtifactReader;
import org.sourceanalysis.app.runtime.OntologyRunInputs;
import org.sourceanalysis.app.runtime.OntologyRunOutput;
import org.sourceanalysis.app.runtime.OntologyRuntimeCodec;
import org.sourceanalysis.app.runtime.OntologyUseExecutionContext;
import org.sourceanalysis.app.runtime.PersistedAnalysisRunRequest;
import org.sourceanalysis.app.runtime.PersistedOntologyRunExecutor;
import org.sourceanalysis.app.runtime.RepositoryAnalysisRunCoordinator;
import org.sourceanalysis.app.runtime.SelectedSourceBasis;
import org.sourceanalysis.app.runtime.modeljob.ModelJobExecutionConfiguration;
import org.sourceanalysis.app.runtime.modeljob.PrivateModelJobResultStore;
import org.sourceanalysis.app.runtime.modeljob.PrivateModelJobResultStore.ReadingBudgetBinding;

/** Finite v8 configured-use checks using the existing frozen R0/Step05 fixture. */
class OntologyUseConfiguredRuntimeTest {
  private static final ObjectMapper JSON = new ObjectMapper();
  private static final CanonicalJsonCodec CODEC = new CanonicalJsonCodec();
  private static final String CONFIGURED_RUNTIME_CLASS =
      "org.sourceanalysis.app.adapter.cli.OntologyConfiguredRuntime";
  private static final String R3_GENERAL_LINK_BINDING_TASK_ENV =
      "P11_CONFIGURED_FAKE_R3_GENERAL_LINK_BINDING_TASK_REF";
  private static final String R3_GENERAL_LINK_BINDING_NAME_ENV =
      "P11_CONFIGURED_FAKE_R3_GENERAL_LINK_BINDING_NAME";
  private static final String LOCAL_TWO_ENTITY_FIXTURE_ENV =
      "P11_CONFIGURED_FAKE_LOCAL_TWO_ENTITY_FIXTURE";
  private static final String R3_GENERAL_LINK_SECOND_LEFT_ENTITY_TASK_ENV =
      "P11_CONFIGURED_FAKE_R3_GENERAL_LINK_SECOND_LEFT_ENTITY_TASK_REF";
  private static final String FRESH_READER_SLF4J_WARNING =
      "SLF4J(W): No SLF4J providers were found.\n"
          + "SLF4J(W): Defaulting to no-operation (NOP) logger implementation\n"
          + "SLF4J(W): See https://www.slf4j.org/codes.html#noProviders for further details.\n";
  private static final long DEFAULT_FRESH_JVM_TIMEOUT_SECONDS = 20L;
  private static final long SCOPED_CATALOG_FRESH_JVM_TIMEOUT_SECONDS = 60L;
  private static final int FRESH_JVM_TIMEOUT_DIAGNOSTIC_LIMIT = 16 * 1024;
  private static final long FRESH_JVM_CLEANUP_TIMEOUT_SECONDS = 5L;

  private static String semanticUseSchema(String legacy, boolean semantic) {
    return semantic ? org.sourceanalysis.app.analysis.knowledge.OntologyUsePublicationContract.semanticSchema(legacy) : legacy;
  }

  private static void selectSemanticUsePublication(ObjectNode config, Path root) throws Exception {
    config.put("schemaVersion", "ontology-use-reading-from-saved-materials");
    Path policy = root.resolve("semantic-use-output-policy.json");
    Files.copy(Path.of("src/main/resources/org/sourceanalysis/app/artifact/policies/ontology-use-readings-from-saved-materials.json"), policy);
    config.with("policies").put("output", policy.toRealPath().toString());
  }

  @TempDir Path temporaryDirectory;

  @org.junit.jupiter.api.BeforeEach
  void usePhysicalTemporaryDirectory() throws IOException {
    temporaryDirectory = temporaryDirectory.toRealPath();
  }

  @Test
  void backendOnlyStartFreezesNotRequiredFrontendToolWithoutStartingProvider() throws Exception {
    OntologyConfiguredEntryTest.ConfigFixture fixture =
        OntologyConfiguredEntryTest.ConfigFixture.create(
            temporaryDirectory.resolve("backend-only"));
    Invocation start = invoke(fixture.configFile(), "start", "--target", "ontology-single");

    assertThat(start.exitCode()).isZero();
    ObjectNode frozen = findFrozen(fixture.configFile().getParent().resolve("journal"));
    assertThat(frozen.path("schemaVersion").asText()).isEqualTo("model-job-execution-config-v8");
    assertThat(frozen.path("useExecution").path("frontendTool").path("state").asText())
        .isEqualTo("NOT_REQUIRED");
    assertThat(frozen.path("useExecution").path("frontendLocators").path("state").asText())
        .isEqualTo("NOT_REQUIRED");
    assertThat(Files.exists(fixture.providerInvocationMarker())).isFalse();
  }

  @Test
  void v8UseManifestIsACompleteUseGraphAndOldPublicSelectionRemainsSeparate() throws Exception {
    Path root = temporaryDirectory.resolve("complete-manifest");
    OntologyConfiguredEntryTest.ConfigFixture fixture =
        OntologyConfiguredEntryTest.ConfigFixture.create(root);
    Invocation start = invoke(fixture.configFile(), "start", "--target", "ontology-single");

    assertThat(start.exitCode()).isZero();
    ObjectNode frozen = findFrozen(root.resolve("journal"));
    JsonNode useManifest = frozen.path("useExecution").path("useManifest");
    assertThat(useManifest.path("schemaVersion").asText())
        .isEqualTo("ontology-use-task-manifest-v1");
    assertThat(useManifest.path("tasks").isArray()).isTrue();
    assertThat(useManifest.path("tasks")).isNotEmpty();
    assertThat(useManifest.has("singleTaskExpansions")).isTrue();
    assertThat(useManifest.has("pairTaskExpansions")).isTrue();
    assertThat(frozen.path("manifest").path("fingerprint").asText())
        .isEqualTo(fixture.manifestFingerprint());
    assertThat(frozen.path("selectedScope").path("taskRefs"))
        .extracting(JsonNode::asText)
        .containsExactlyInAnyOrderElementsOf(fixture.singleTaskRefs());
    assertThat(CODEC.encodeCanonical(frozen.path("useExecution").path("useManifest")))
        .isEqualTo(CODEC.encodeCanonical(useManifest));
  }

  @Test
  void freshJvmStartAndReopenUseTheSamePhysicalConfiguredStoreWithoutProvider() throws Exception {
    OntologyConfiguredEntryTest.ConfigFixture fixture =
        OntologyConfiguredEntryTest.ConfigFixture.create(
            temporaryDirectory.resolve("fresh-jvm-start"));

    Invocation start = invokeFreshJvm(fixture.configFile(), "start", "--target", "ontology-single");
    assertThat(start.exitCode()).as(start.errors()).isZero();
    String runId =
        start
            .output()
            .lines()
            .filter(line -> line.startsWith("runId="))
            .findFirst()
            .orElseThrow()
            .substring("runId=".length());
    assertThat(start.output()).contains("lifecycleState=QUEUED");
    assertThat(Files.exists(fixture.providerInvocationMarker())).isFalse();

    Invocation inspect = invokeFreshJvm(fixture.configFile(), "inspect", "--run", runId);
    assertThat(inspect.exitCode()).as(inspect.errors()).isZero();
    assertThat(inspect.output()).contains("runId=" + runId, "lifecycleState=QUEUED");
    assertThat(inspect.errors()).isBlank();
    assertThat(Files.exists(fixture.providerInvocationMarker())).isFalse();
  }

  @Test
  void freshJvmExecuteRejectsLauncherByteDriftBeforeProviderPreflight() throws Exception {
    OntologyConfiguredEntryTest.ConfigFixture fixture =
        OntologyConfiguredEntryTest.ConfigFixture.create(
            temporaryDirectory.resolve("fresh-jvm-launcher-drift"));
    Invocation start = invokeFreshJvm(fixture.configFile(), "start", "--target", "ontology-single");
    assertThat(start.exitCode()).as(start.errors()).isZero();
    String runId =
        start
            .output()
            .lines()
            .filter(line -> line.startsWith("runId="))
            .findFirst()
            .orElseThrow()
            .substring("runId=".length());

    Files.writeString(fixture.providerExecutable(), "#!/bin/sh\nexit 71\n", StandardCharsets.UTF_8);
    Invocation failure =
        invokeFreshJvm(
            fixture.configFile(), "execute-step", "--target", "ontology-single", "--run", runId);

    assertThat(failure.exitCode()).isNotZero();
    assertThat(failure.output()).isBlank();
    assertThat(failure.errors()).doesNotContain("AUTH", "CODEX_HOME", "PROVIDER");
    assertThat(Files.exists(fixture.providerInvocationMarker())).isFalse();
  }

  @Test
  void freshJvmExecuteRejectsNodeWrapperByteDriftBeforeNodeAndProvider() throws Exception {
    assertFrontendIdentityDriftRejected(
        temporaryDirectory.resolve("frontend-node-wrapper-drift"), FrontendDrift.NODE_WRAPPER);
  }

  @Test
  void freshJvmExecuteRejectsFrameworkHelperByteDriftBeforeNodeAndProvider() throws Exception {
    assertFrontendIdentityDriftRejected(
        temporaryDirectory.resolve("frontend-helper-drift"), FrontendDrift.HELPER_MAIN);
  }

  @Test
  void freshJvmExecuteRejectsFrontendLocatorByteDriftBeforeNodeAndProvider() throws Exception {
    assertFrontendIdentityDriftRejected(
        temporaryDirectory.resolve("frontend-locator-drift"), FrontendDrift.LOCATOR);
  }

  @Test
  void actualConfiguredCliRunsSingleThenCatalogAndReadsJsonMarkdownAndHtmlArtifacts()
      throws Exception {
    Path root = temporaryDirectory.resolve("actual-configured-flow");
    OntologyConfiguredEntryTest.ConfigFixture fixture =
        OntologyConfiguredEntryTest.ConfigFixture.createComplete(root);
    assertThat(fixture.preparationState())
        .as("R0/Step05-only configured fixture has no persisted navigation/persistence support")
        .isEqualTo("PARTIAL_INDEX");
    assertThat(fixture.plannedTaskKinds())
        .as("complete frozen source must plan computation and business-binding work")
        .contains("COMPUTATION", "BUSINESS_BINDING");
    assertThat(fixture.pairTaskRefs()).as("selected frozen technical pair").isNotEmpty();
    Path codexHome = Files.createDirectories(root.resolve("codex-home"));
    Path capture = Files.createDirectories(root.resolve("transport-capture"));
    installActualTransport(fixture, capture);
    Map<String, String> environment = Map.of("P11_CODEX_HOME", codexHome.toString());

    Invocation start =
        invokeFreshJvm(fixture.configFile(), environment, "start", "--target", "ontology-single");
    assertThat(start.exitCode()).as(start.errors()).isZero();
    String singleRun = runId(start);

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
    assertThat(single.output()).contains("lifecycleState=FINISHED");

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
    assertThat(catalog.output()).contains("lifecycleState=FINISHED");

    Invocation json =
        invokeFreshJvm(
            fixture.configFile(),
            environment,
            "artifact",
            "--run",
            catalogRun,
            "--key",
            "ONTOLOGY_CATALOG",
            "--max-bytes",
            "16000000");
    assertThat(json.exitCode()).as(json.errors()).isZero();
    JsonNode rawCatalog = JSON.readTree(json.output());
    assertThat(rawCatalog.path("artifactType").asText())
        .isEqualTo("REPOSITORY_KNOWLEDGE_ONTOLOGY_CATALOG");
    assertThat(rawCatalog.path("artifactId").asText()).isNotBlank();
    assertThat(rawCatalog.path("schemaVersion").asText()).isEqualTo("ontology-use-catalog-v1");

    Invocation markdown =
        invokeFreshJvm(
            fixture.configFile(),
            environment,
            "artifact",
            "--run",
            catalogRun,
            "--key",
            "ONTOLOGY_VIEW_MARKDOWN",
            "--max-bytes",
            "16000000");
    assertThat(markdown.exitCode()).as(markdown.errors()).isZero();
    assertThat(markdown.output()).startsWith("# Ontology use catalog");

    Invocation html =
        invokeFreshJvm(
            fixture.configFile(),
            environment,
            "artifact",
            "--run",
            catalogRun,
            "--key",
            "ONTOLOGY_VIEW_HTML",
            "--max-bytes",
            "16000000");
    assertThat(html.exitCode()).as(html.errors()).isZero();
    assertThat(html.output()).startsWith("<!doctype html>");

    assertThat(Files.exists(fixture.providerInvocationMarker())).isTrue();
    assertThat(Files.exists(capture.resolve("login-status"))).isTrue();
    int requestCount =
        Integer.parseInt(
            Files.readString(capture.resolve("sequence"), StandardCharsets.UTF_8).trim());
    List<String> transportKinds = new ArrayList<>();
    for (int index = 1; index <= requestCount; index++) {
      List<String> arguments =
          Files.readAllLines(capture.resolve("exec-" + index + ".args"), StandardCharsets.UTF_8);
      assertThat(arguments.subList(0, 3))
          .as("configured Codex global flags must precede the exec subcommand")
          .containsExactly("--no-daemon", "--ask-for-approval", "never");
      assertThat(arguments)
          .contains(
              "exec",
              "--output-schema",
              "--output-last-message",
              "--model",
              "fixture-model",
              "--sandbox",
              "read-only");
      String prompt =
          Files.readString(capture.resolve("exec-" + index + ".prompt"), StandardCharsets.UTF_8);
      assertThat(prompt).contains("结构化输入：\n", "\n\n只返回与提供 JSON Schema");
      JsonNode schema =
          JSON.readTree(
              Files.readString(
                  capture.resolve("exec-" + index + ".schema"), StandardCharsets.UTF_8));
      JsonNode response =
          JSON.readTree(
              Files.readString(
                  capture.resolve("exec-" + index + ".response"), StandardCharsets.UTF_8));
      assertThat(schema.path("properties").path("taskRef").path("const").asText()).isNotBlank();
      String schemaKind = schema.path("properties").path("kind").path("const").asText();
      assertThat(schemaKind).isNotBlank();
      transportKinds.add(schemaKind);
      assertThat(response.path("taskRef").asText())
          .isEqualTo(schema.path("properties").path("taskRef").path("const").asText());
      assertThat(response.path("kind").asText()).isEqualTo(schemaKind);
    }
    assertThat(requestCount).isEqualTo(transportKinds.size());
    assertThat(transportKinds)
        .as("actual configured transport kinds; missing R/B kinds remain uncovered")
        .contains("LOCAL", "COMPUTATION", "REFERENCE", "BUSINESS_BINDING");
  }

  @org.junit.jupiter.params.ParameterizedTest
  @org.junit.jupiter.params.provider.ValueSource(booleans = {false, true})
  void scopedLocalCliPublishesAndIndependentlyReopens(boolean semantic) throws Exception {
    Path root = temporaryDirectory.resolve("scoped-default-single-local-v4");
    OntologyConfiguredEntryTest.ConfigFixture fixture =
        OntologyConfiguredEntryTest.ConfigFixture.createComplete(root);
    addScopedStep06V4OutputPolicies(fixture.configFile());

    Path codexHome = Files.createDirectories(root.resolve("codex-home"));
    Path capture = Files.createDirectories(root.resolve("transport-capture"));
    installActualTransport(fixture, capture);
    ObjectNode config = (ObjectNode) JSON.readTree(Files.readString(fixture.configFile()));
    if (semantic) {
      config.put("schemaVersion", "ontology-use-reading-from-saved-materials");
      Path namedPolicy = root.resolve("semantic-use-output-policy.json");
      Files.copy(Path.of("src/main/resources/org/sourceanalysis/app/artifact/policies/ontology-use-readings-from-saved-materials.json"), namedPolicy);
      config.with("policies").put("output", namedPolicy.toRealPath().toString());
    }
    config.with("ontology").putArray("selectedSingleTaskRefs");
    config.with("ontology").putArray("selectedPairTaskRefs");
    Files.write(fixture.configFile(), CODEC.encodeCanonical(config).copyToByteArray());
    Map<String, String> environment = Map.of("P11_CODEX_HOME", codexHome.toString());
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
    assertThat(start.output()).contains("lifecycleState=QUEUED");
    String runId = runId(start);
    assertThat(Files.exists(fixture.providerInvocationMarker())).isFalse();

    ObjectNode request = findSchema(fixture.runStore(), "analysis-run-request-v8");
    ObjectNode frozen = findSchema(root.resolve("journal"), semantic ? "ontology-execution-scoped-use-readings-with-source-validation" : "model-job-execution-config-v38");
    assertThat(frozen.path("modelEvidenceProjection").path("ruleVersion").asText())
        .isEqualTo("ontology-model-evidence-projection-v1");
    assertThat(frozen.path("firstLayerRules").path("materialProjection").asText())
        .isEqualTo("ontology-use-material-projection-v2");
    assertThat(frozen.path("firstLayerRules").path("validationPolicy").asText())
        .isEqualTo("ontology-use-validation-v2");
    JsonNode requestInputs = request.path("ontologyInputs");
    JsonNode requestScope = requestInputs.path("scopeSelection");
    assertThat(fieldNames(requestScope))
        .containsExactlyInAnyOrder("mode", "receiptSha256", "readingKind", "prerequisiteRuns");
    assertThat(requestScope.path("readingKind").isNull()).isTrue();
    assertThat(requestScope.path("prerequisiteRuns")).isEmpty();
    assertThat(requestInputs.path("operation").asText()).isEqualTo("SINGLE");
    String scopeReceiptSha256 = requestScope.path("receiptSha256").asText();
    List<String> finalTaskRefs = textValues(requestInputs.path("selectedTaskRefs"));
    assertThat(finalTaskRefs).isNotEmpty();

    JsonNode useExecution = frozen.path("useExecution");
    JsonNode orchestration = frozen.path("orchestration");
    assertThat(orchestration.path("readingKind").isNull()).isTrue();
    assertThat(orchestration.path("prerequisiteRuns")).isEmpty();
    assertThat(orchestration.path("modelProtocol").asText())
        .isEqualTo("urn:sourceanalysis:ontology-local-response-v1");
    assertThat(useExecution.path("executionBinding").path("serviceTier").asText())
        .isEqualTo("default");
    assertThat(frozen.path("upstreamRefs").path("firstRoundCheckpoint").isNull()).isTrue();
    JsonNode nativeManifest = useExecution.path("useManifest");
    Set<String> expectedStageRefs = new TreeSet<>();
    Set<String> nativeLocalTaskRefs = new TreeSet<>();
    for (JsonNode task : nativeManifest.path("tasks")) {
      if (task.path("kind").asText().equals("LOCAL")) {
        nativeLocalTaskRefs.add(task.path("taskRef").asText());
      }
      if (finalTaskRefs.contains(task.path("taskRef").asText())
          && task.path("kind").asText().equals("LOCAL")) {
        expectedStageRefs.add(task.path("taskRef").asText());
      }
    }
    assertThat(nativeLocalTaskRefs).isNotEmpty();
    assertThat(expectedStageRefs).isNotEmpty();
    assertThat(expectedStageRefs).isSubsetOf(nativeLocalTaskRefs);
    assertThat(nativeLocalTaskRefs.size()).isGreaterThanOrEqualTo(expectedStageRefs.size());
    boolean selectedLocalScopeIsProperSubset =
        expectedStageRefs.size() < nativeLocalTaskRefs.size();
    if (selectedLocalScopeIsProperSubset) {
      assertThat(expectedStageRefs).isNotEqualTo(nativeLocalTaskRefs);
    }
    Set<String> selectedReceiptEntryIds =
        new TreeSet<>(textValues(orchestration.path("scope").path("receipt").path("entryIds")));
    assertThat(selectedReceiptEntryIds).contains(includedEntry);
    Invocation execution =
        invokeFreshJvm(
            fixture.configFile(),
            environment,
            "execute-step",
            "--target",
            "ontology-single",
            "--run",
            runId,
            "--format",
            "json");
    assertThat(execution.exitCode()).as(execution.errors()).isZero();
    JsonNode executionResult = commandResult(execution);
    assertThat(executionResult.path("schemaVersion").asText())
        .isEqualTo("source-analysis-command-result-v4");
    assertThat(executionResult.path("operation").asText()).isEqualTo("execute-step");
    assertThat(executionResult.path("stage").asText()).isEqualTo("LOCAL");
    assertThat(executionResult.path("runId").asText()).isEqualTo(runId);
    assertThat(executionResult.path("lifecycleState").asText()).isEqualTo("FINISHED");
    assertThat(executionResult.path("execution").isBoolean()).isTrue();
    assertThat(executionResult.path("execution").asBoolean()).isTrue();
    assertThat(executionResult.path("contract").isBoolean()).isTrue();
    assertThat(executionResult.path("contract").asBoolean()).isTrue();
    assertThat(executionResult.path("semanticReview").asText()).isEqualTo("CANDIDATE_UNREVIEWED");
    assertThat(executionResult.path("scope").path("requiredScopeComplete").isBoolean()).isTrue();
    assertThat(executionResult.path("scope").path("requiredScopeCompleteMeaning").asText())
        .isEqualTo("SAVED_SCOPED_SELECTION_COVERAGE");
    assertThat(executionResult.path("scope").path("requiredScopeComplete").asBoolean())
        .isEqualTo(!selectedLocalScopeIsProperSubset);
    assertThat(executionResult.path("outputs").path("queryableKeys")).isEmpty();
    assertThat(executionResult.path("outputs").toString())
        .doesNotContain(
            "ONTOLOGY_SINGLE",
            "ontology-single-results",
            "ontology-single-coverage",
            "raw",
            "path");

    assertThat(Files.exists(fixture.providerInvocationMarker())).isTrue();
    int requestCount =
        Integer.parseInt(
            Files.readString(capture.resolve("sequence"), StandardCharsets.UTF_8).trim());
    assertThat(requestCount).isEqualTo(expectedStageRefs.size());
    Set<String> sentTaskRefs = new TreeSet<>();
    Map<String, ObjectNode> capturedInputs = new HashMap<>();
    for (int index = 1; index <= requestCount; index++) {
      List<String> arguments =
          Files.readAllLines(capture.resolve("exec-" + index + ".args"), StandardCharsets.UTF_8);
      int execIndex = arguments.indexOf("exec");
      int normalTierIndex = arguments.indexOf("service_tier=\"default\"");
      int disableFastModeIndex = arguments.indexOf("--disable");
      assertThat(execIndex).isGreaterThan(0);
      assertThat(normalTierIndex).isGreaterThan(execIndex);
      assertThat(arguments.get(normalTierIndex - 1)).isEqualTo("--config");
      assertThat(arguments.stream().filter("service_tier=\"default\""::equals).count())
          .isEqualTo(1);
      assertThat(arguments).doesNotContain("service_tier=\"fast\"", "--enable");
      assertThat(arguments.stream().filter("--enable"::equals).count()).isZero();
      assertThat(disableFastModeIndex).isGreaterThan(normalTierIndex);
      assertThat(arguments.get(disableFastModeIndex + 1)).isEqualTo("fast_mode");
      assertThat(arguments.stream().filter("fast_mode"::equals).count()).isEqualTo(1);
      JsonNode input =
          structuredInput(
              Files.readString(
                  capture.resolve("exec-" + index + ".prompt"), StandardCharsets.UTF_8));
      assertThat(input.path("schemaVersion").asText()).isEqualTo("ontology-use-input-v2");
      assertThat(fieldNames(input))
          .containsExactlyInAnyOrder(
              "schemaVersion",
              "task",
              "bodyStore",
              "sourceUnits",
              "uses",
              "necessaryLinks",
              "technicalGaps",
              "selectionInventory");
      JsonNode inputTask = input.findValue("task");
      assertThat(inputTask).isNotNull();
      String taskRef = inputTask.path("taskRef").asText();
      capturedInputs.put(taskRef, ((ObjectNode) input).deepCopy());
      assertThat(expectedStageRefs).contains(taskRef);
      assertThat(inputTask.path("kind").asText()).isEqualTo("LOCAL");
      assertThat(textValues(inputTask.path("entryIds")))
          .isNotEmpty()
          .allSatisfy(entryId -> assertThat(selectedReceiptEntryIds).contains(entryId));
      JsonNode schema =
          JSON.readTree(
              Files.readString(
                  capture.resolve("exec-" + index + ".schema"), StandardCharsets.UTF_8));
      assertThat(schema.path("properties").path("taskRef").path("const").asText())
          .isEqualTo(taskRef);
      assertThat(schema.path("properties").path("kind").path("const").asText()).isEqualTo("LOCAL");
      sentTaskRefs.add(taskRef);
    }
    assertThat(sentTaskRefs).containsExactlyInAnyOrderElementsOf(expectedStageRefs);
    assertThat(capturedInputs.keySet()).containsExactlyInAnyOrderElementsOf(expectedStageRefs);

    Class<?> configurationType = Class.forName(CONFIGURED_RUNTIME_CLASS + "$Configuration");
    Object configuration =
        invokeReflective(
            configurationType.getDeclaredMethod("load", Path.class), null, fixture.configFile());
    Class<?> openedStoresType = Class.forName(CONFIGURED_RUNTIME_CLASS + "$OpenedStores");
    Object openedStores =
        invokeReflective(
            openedStoresType.getDeclaredMethod("open", configurationType), null, configuration);
    try (AutoCloseable stores = (AutoCloseable) openedStores) {
      RunStoreHandle store = component(openedStores, "store", RunStoreHandle.class);
      AnalysisRunId analysisRunId = AnalysisRunId.parse(runId);
      AnalysisRunOutput output =
          RunStoreBootstrap.reopenAnalysisRunOutput(store, analysisRunId).orElseThrow();
      assertThat(output.ontologyOutput().kind().name()).isEqualTo("ONTOLOGY_SCOPED_SINGLE");
      assertThat(
              findSchema(fixture.runStore(), "analysis-run-output-v12")
                  .path("schemaVersion")
                  .asText())
          .isEqualTo("analysis-run-output-v12");
      assertThat(output.ontologyOutput().catalogCheckpoint()).isNull();
      assertThat(output.ontologyOutput().singleCheckpoint()).isNotNull();
      assertThat(output.ontologyOutput().singleCheckpoint().address())
          .isInstanceOf(AnalysisStepModuleAddress.class);
      AnalysisStepModuleAddress address =
          (AnalysisStepModuleAddress) output.ontologyOutput().singleCheckpoint().address();
      assertThat(address.moduleNumber()).isEqualTo(12);
      assertThat(address.moduleKey()).isEqualTo("ontology-single-recognizer");

      ReopenedModulePublication reopened =
          component(openedStores, "outputModules", CanonicalModuleArtifactStore.class)
              .reopen(output.ontologyOutput().singleCheckpoint());
      assertThat(reopened.receipt().moduleVersion()).isEqualTo(semantic ? "ontology-use-readings-from-saved-materials" : "v4");
      assertThat(reopened.payloads())
          .extracting(payload -> payload.descriptor().fileName())
          .containsExactlyInAnyOrder(
              "ontology-task-manifest.json",
              "ontology-single-results.jsonl",
              "ontology-single-coverage.json");
      assertThat(reopened.payloads())
          .extracting(payload -> payload.descriptor().schemaVersion())
          .containsExactlyInAnyOrder(
              semanticUseSchema("ontology-use-task-manifest-v2", semantic),
              semanticUseSchema("ontology-use-round-result-v2", semantic),
              semanticUseSchema("ontology-use-coverage-v2", semantic));

      Map<String, JsonNode> documents = payloadDocuments(reopened);
      JsonNode manifest = documents.get("ontology-task-manifest.json");
      assertThat(manifest.path("schemaVersion").asText())
          .isEqualTo(semanticUseSchema("ontology-use-task-manifest-v2", semantic));
      JsonNode embeddedNativeManifest = manifest.path("nativeManifestV1");
      assertThat(embeddedNativeManifest.isObject()).isTrue();
      assertThat(manifest.path("nativeManifestSha256").asText())
          .isEqualTo(sha256(CODEC.encodeCanonical(embeddedNativeManifest).copyToByteArray()));
      assertThat(CODEC.encodeCanonical(embeddedNativeManifest))
          .isEqualTo(CODEC.encodeCanonical(nativeManifest));
      assertThat(manifest.path("nativeManifestSha256").asText())
          .isEqualTo(useExecution.path("useManifestSha256").asText());

      List<JsonNode> resultRecords = jsonlRecords(reopened, "ontology-single-results.jsonl");
      JsonNode resultHeader = resultRecords.get(0);
      JsonNode resultContext = resultHeader.path("context");
      assertThat(resultHeader.path("schemaVersion").asText())
          .isEqualTo(semanticUseSchema("ontology-use-round-result-v2", semantic));
      assertThat(fieldNames(resultContext))
          .containsExactlyInAnyOrder(
              "sourceKey",
              "manifestSha256",
              "scopeReceiptSha256",
              "operation",
              "readingKind",
              "prerequisiteRuns",
              "selectedTaskRefs",
              "outcomeCount",
              "executionComplete");
      assertThat(resultContext.path("sourceKey").asText())
          .isEqualTo(embeddedNativeManifest.path("sourceKey").asText());
      assertThat(resultContext.path("manifestSha256").asText())
          .isEqualTo(manifest.path("nativeManifestSha256").asText());
      assertThat(resultContext.path("scopeReceiptSha256").asText()).isEqualTo(scopeReceiptSha256);
      assertThat(resultContext.path("operation").asText()).isEqualTo("SINGLE");
      assertThat(resultContext.path("readingKind").isNull()).isTrue();
      assertThat(resultContext.path("prerequisiteRuns")).isEmpty();
      assertThat(textValues(resultContext.path("selectedTaskRefs")))
          .containsExactlyInAnyOrderElementsOf(expectedStageRefs);
      assertThat(resultContext.path("outcomeCount").asInt()).isEqualTo(resultRecords.size() - 1);
      assertThat(resultContext.path("executionComplete").asBoolean()).isTrue();
      assertThat(resultContext.path("executionComplete").asBoolean()).isTrue();

      Set<String> persistedOutcomeRefs = new TreeSet<>();
      UseTaskManifest savedManifest = UseTaskManifest.reopen((ObjectNode) embeddedNativeManifest);
      for (JsonNode row : resultRecords.subList(1, resultRecords.size())) {
        assertThat(row.path("schemaVersion").asText()).isEqualTo(semanticUseSchema("ontology-use-round-result-v2", semantic));
        assertThat(row.path("outcomeWireVersion").asText())
            .isEqualTo("ontology-use-published-outcome-v1");
        assertThat(row.path("outcome").path("kind").asText()).isEqualTo("LOCAL");
        assertThat(row.path("outcomeSha256").asText())
            .isEqualTo(sha256(CODEC.encodeCanonical(row.path("outcome")).copyToByteArray()));
        assertThat(row.path("sourceMap").isObject()).isTrue();
        assertThat(row.path("sourceMapSha256").asText())
            .isEqualTo(sha256(CODEC.encodeCanonical(row.path("sourceMap")).copyToByteArray()));
        String taskRef = row.path("outcome").path("taskRef").asText();
        ObjectNode sourceMap = (ObjectNode) row.path("sourceMap");
        ObjectNode capturedInput = capturedInputs.get(taskRef);
        assertThat(sourceMap.path("projectionReceipt").path("taskRef").asText()).isEqualTo(taskRef);
        assertThat(sourceMap.path("projectionReceiptSha256").asText())
            .isEqualTo(sha256(CODEC.encodeCanonical(sourceMap.path("projectionReceipt")).copyToByteArray()));
        OntologyRequestFactory.verifyScopedProjectionReceipt(
            savedManifest.task(taskRef), capturedInput, sourceMap);

        ObjectNode missingReceipt = sourceMap.deepCopy();
        missingReceipt.remove("projectionReceipt");
        missingReceipt.remove("projectionReceiptSha256");
        assertThatThrownBy(
                () -> OntologyRequestFactory.verifyScopedProjectionReceipt(
                    savedManifest.task(taskRef), capturedInput, missingReceipt))
            .isInstanceOf(IllegalArgumentException.class);
        ObjectNode wrongReceiptHash = sourceMap.deepCopy();
        wrongReceiptHash.put("projectionReceiptSha256", "0".repeat(64));
        assertThatThrownBy(
                () -> OntologyRequestFactory.verifyScopedProjectionReceipt(
                    savedManifest.task(taskRef), capturedInput, wrongReceiptHash))
            .isInstanceOf(IllegalArgumentException.class);
        persistedOutcomeRefs.add(taskRef);
      }
      assertThat(persistedOutcomeRefs).containsExactlyInAnyOrderElementsOf(expectedStageRefs);

      JsonNode coverage = documents.get("ontology-single-coverage.json");
      JsonNode selectedScope = coverage.path("selectedScope");
      assertThat(coverage.path("schemaVersion").asText()).isEqualTo(semanticUseSchema("ontology-use-coverage-v2", semantic));
      assertThat(coverage.path("sourceKey").asText())
          .isEqualTo(resultContext.path("sourceKey").asText());
      assertThat(coverage.path("manifestSha256").asText())
          .isEqualTo(resultContext.path("manifestSha256").asText());
      assertThat(coverage.path("operation").asText()).isEqualTo("SINGLE");
      assertThat(coverage.path("readingKind").isNull()).isTrue();
      assertThat(coverage.path("prerequisiteRuns")).isEmpty();
      assertThat(coverage.path("firstCheckpoint").isNull()).isTrue();
      assertThat(fieldNames(selectedScope))
          .containsExactlyInAnyOrder(
              "mode",
              "receipt",
              "scopeReceiptSha256",
              "explicitLegacyTaskRefs",
              "finalTaskRefs",
              "finalTaskRefsSha256",
              "stageTaskRefs",
              "stageTaskRefsSha256");
      assertThat(selectedScope.path("mode").asText()).isEqualTo("FRONTEND_REGISTERED");
      assertThat(selectedScope.path("receipt"))
          .isEqualTo(orchestration.path("scope").path("receipt"));
      assertThat(selectedScope.path("scopeReceiptSha256").asText()).isEqualTo(scopeReceiptSha256);
      assertThat(sha256(CODEC.encodeCanonical(selectedScope.path("receipt")).copyToByteArray()))
          .isEqualTo(scopeReceiptSha256);
      assertThat(selectedScope.path("explicitLegacyTaskRefs")).isEmpty();
      assertThat(textValues(selectedScope.path("finalTaskRefs")))
          .containsExactlyInAnyOrderElementsOf(finalTaskRefs);
      assertThat(textValues(selectedScope.path("stageTaskRefs")))
          .containsExactlyInAnyOrderElementsOf(expectedStageRefs);
      assertThat(selectedScope.path("finalTaskRefsSha256").asText())
          .isEqualTo(
              sha256(
                  CODEC.encodeCanonical(requestInputs.path("selectedTaskRefs")).copyToByteArray()));
      assertThat(selectedScope.path("stageTaskRefsSha256").asText())
          .isEqualTo(
              sha256(CODEC.encodeCanonical(selectedScope.path("stageTaskRefs")).copyToByteArray()));
      assertThat(coverage.path("counts").path("outcomes").asInt())
          .isEqualTo(resultContext.path("outcomeCount").asInt());
      assertThat(output.ontologyOutput().requiredScopeComplete())
          .isEqualTo(coverage.path("requiredScopeComplete").asBoolean());
      if (selectedLocalScopeIsProperSubset) {
        assertThat(output.ontologyOutput().executionComplete()).isTrue();
        assertThat(output.ontologyOutput().contractComplete()).isTrue();
        assertThat(coverage.path("executionComplete").asBoolean()).isTrue();
        assertThat(coverage.path("contractComplete").asBoolean()).isTrue();
        assertThat(output.ontologyOutput().requiredScopeComplete()).isFalse();
        assertThat(coverage.path("requiredScopeComplete").asBoolean()).isFalse();
      }
    }

    Invocation freshReader = invokeFreshReaderProbe(fixture.configFile(), runId);
    assertThat(freshReader.exitCode()).as(freshReader.errors()).isZero();
    assertThat(freshReader.output()).isEqualTo("fresh-reader=OK\n");
    assertFreshReaderStderrAllowed(freshReader.errors());
    Invocation wrongBasis =
        invokeFreshReaderProbe(fixture.configFile(), runId, "wrong-source-basis");
    assertThat(wrongBasis.exitCode()).as(wrongBasis.errors()).isZero();
    assertThat(wrongBasis.output()).isEqualTo("wrong-source-basis=REJECTED\n");
    assertFreshReaderStderrAllowed(wrongBasis.errors());
  }

  @Test
  void scopedAffectedSingleExecutesOneIssuedLocalTaskAndFreshReaderReopensV9()
      throws Exception {
    Path root = temporaryDirectory.resolve("scoped-affected-single-local-v16-v9");
    OntologyConfiguredEntryTest.ConfigFixture fixture =
        OntologyConfiguredEntryTest.ConfigFixture.createComplete(root);
    Path codexHome = Files.createDirectories(root.resolve("codex-home"));
    Path capture = Files.createDirectories(root.resolve("transport-capture"));
    installActualTransport(fixture, capture);
    ObjectNode config = (ObjectNode) JSON.readTree(Files.readString(fixture.configFile()));
    Path outputPolicy = Path.of(config.path("policies").path("output").asText());
    Files.write(outputPolicy, OntologyP09StorageFixture.affectedSingleV9PolicyRegistryBytes());
    config = (ObjectNode) JSON.readTree(Files.readString(fixture.configFile()));
    config.with("ontology").putArray("selectedSingleTaskRefs");
    config.with("ontology").putArray("selectedPairTaskRefs");
    Files.write(fixture.configFile(), CODEC.encodeCanonical(config).copyToByteArray());

    Map<String, String> environment =
        Map.of("P11_CODEX_HOME", codexHome.toString(), "P11_CAPTURE_FAKE_STDERR", "1");
    String includedEntry = EntryEvidenceCanonicalStoreContractTest.entryIds(2).get(0);
    List<String> baseStart =
        List.of(
            "start",
            "--target",
            "ontology-single",
            "--scope",
            "frontend-registered",
            "--include-entry",
            includedEntry,
            "--max-starts",
            "10");

    Invocation baselineStart =
        invokeFreshJvmWithTimeout(
            fixture.configFile(),
            environment,
            baseStart.get(0),
            baseStart.subList(1, baseStart.size()).toArray(String[]::new));
    assertThat(baselineStart.exitCode()).as(baselineStart.errors()).isZero();
    assertThat(baselineStart.output()).contains("lifecycleState=QUEUED");
    String baselineRun = runId(baselineStart);
    PersistedAnalysisRunRequest baselinePersisted =
        reopenRequest(fixture.configFile(), baselineRun);
    ObjectNode baselineRequest =
        (ObjectNode) JSON.readTree(baselinePersisted.canonicalJson().copyToByteArray());
    ObjectNode baselineFrozen = frozenFor(root.resolve("journal"), baselinePersisted.request());
    List<String> fullSelectedRefs =
        textValues(baselineRequest.path("ontologyInputs").path("selectedTaskRefs"));
    UseTaskManifest manifest =
        UseTaskManifest.reopen(
            (ObjectNode) baselineFrozen.path("useExecution").path("useManifest"));
    String affectedTaskRef =
        manifest.tasks().stream()
            .filter(task -> task.kind() == OntologyUseKind.LOCAL)
            .map(UseTaskManifest.Task::taskRef)
            .filter(fullSelectedRefs::contains)
            .sorted()
            .findFirst()
            .orElseThrow(() -> new AssertionError("prepared scope has no selected LOCAL task"));
    assertThat(requestCount(capture)).as("baseline preparation does not execute").isZero();

    List<String> affectedStartArguments = new ArrayList<>(baseStart);
    affectedStartArguments.addAll(List.of("--affected-task-ref", affectedTaskRef));
    Invocation affectedStart =
        invokeFreshJvmWithTimeout(
            fixture.configFile(),
            environment,
            affectedStartArguments.get(0),
            affectedStartArguments.subList(1, affectedStartArguments.size()).toArray(String[]::new));
    assertThat(affectedStart.exitCode()).as(affectedStart.errors()).isZero();
    assertThat(affectedStart.output()).contains("lifecycleState=QUEUED");
    String affectedRun = runId(affectedStart);
    assertThat(affectedRun).isNotEqualTo(baselineRun);
    assertThat(requestCount(capture)).as("queueing v16 stays Provider-free").isZero();

    PersistedAnalysisRunRequest affectedPersisted =
        reopenRequest(fixture.configFile(), affectedRun);
    ObjectNode affectedRequest =
        (ObjectNode) JSON.readTree(affectedPersisted.canonicalJson().copyToByteArray());
    ObjectNode affectedFrozen = frozenFor(root.resolve("journal"), affectedPersisted.request());
    assertThat(textValues(affectedRequest.path("ontologyInputs").path("selectedTaskRefs")))
        .containsExactlyInAnyOrderElementsOf(fullSelectedRefs);
    JsonNode baselineScope = baselineRequest.path("ontologyInputs").path("scopeSelection");
    JsonNode affectedScope = affectedRequest.path("ontologyInputs").path("scopeSelection");
    assertThat(affectedScope.path("receiptSha256")).isEqualTo(baselineScope.path("receiptSha256"));
    assertThat(affectedFrozen.path("schemaVersion").asText())
        .isEqualTo("model-job-execution-config-v16");
    assertThat(affectedFrozen.path("selectedScope")).isEqualTo(baselineFrozen.path("selectedScope"));
    assertThat(affectedFrozen.path("useExecution").path("expandedTaskRefs"))
        .isEqualTo(baselineFrozen.path("useExecution").path("expandedTaskRefs"));
    assertThat(
            CODEC.encodeCanonical(
                affectedFrozen.path("orchestration").path("scope").path("receipt")))
        .isEqualTo(
            CODEC.encodeCanonical(
                baselineFrozen.path("orchestration").path("scope").path("receipt")));
    assertThat(
            textValues(
                affectedFrozen.path("orchestration").path("scope").path("affectedTaskRefs")))
        .containsExactly(affectedTaskRef);

    Invocation execution =
        invokeFreshJvmWithTimeout(
            fixture.configFile(),
            environment,
            "execute-step",
            "--target",
            "ontology-single",
            "--run",
            affectedRun,
            "--format",
            "json");
    assertThat(execution.exitCode()).as(execution.errors()).isZero();
    JsonNode executionResult = commandResult(execution);
    assertThat(executionResult.path("stage").asText()).isEqualTo("LOCAL");
    assertThat(executionResult.path("lifecycleState").asText()).isEqualTo("FINISHED");
    assertThat(executionResult.path("scope").path("requiredScopeComplete").asBoolean()).isFalse();
    assertThat(requestCount(capture)).as("one affected LOCAL is the only Provider call").isEqualTo(1);
    JsonNode capturedInput =
        structuredInput(
            Files.readString(capture.resolve("exec-1.prompt"), StandardCharsets.UTF_8));
    assertThat(capturedInput.path("task").path("kind").asText()).isEqualTo("LOCAL");
    assertThat(capturedInput.path("task").path("taskRef").asText()).isEqualTo(affectedTaskRef);

    Object configuration = configuredConfiguration(fixture.configFile());
    Object openedStores = configuredStores(configuration);
    ModulePublicationReference checkpoint;
    ObjectNode publishedOutcomeJson = null;
    OntologyUsePublishedOutcome outcome;
    try (AutoCloseable stores = (AutoCloseable) openedStores) {
      RunStoreHandle store = component(openedStores, "store", RunStoreHandle.class);
      AnalysisRunOutput output =
          RunStoreBootstrap.reopenAnalysisRunOutput(store, AnalysisRunId.parse(affectedRun))
              .orElseThrow();
      checkpoint = output.ontologyOutput().singleCheckpoint();
      assertThat(checkpoint).isNotNull();
      assertThat(output.ontologyOutput().requiredScopeComplete()).isFalse();
      OntologyCheckpointReader reader =
          new OntologyCheckpointReader(
              component(openedStores, "outputModules", CanonicalModuleArtifactStore.class),
              component(openedStores, "evidenceSteps", CanonicalAnalysisStepArtifactStore.class));
      OntologyUseCheckpoint typed =
          reader.reopenUses(checkpoint, affectedPersisted.request().selectedSourceBasis());
      assertThat(typed.verifiedCheckpointReceipt().moduleVersion()).isEqualTo("v9");
      assertThat(typed.manifest().canonicalSha256()).isEqualTo(manifest.canonicalSha256());
      assertThat(typed.manifest().sourceKey()).isEqualTo(manifest.sourceKey());
      assertThat(typed.verifiedScopedSelection().finalTaskRefs())
          .containsExactlyInAnyOrderElementsOf(fullSelectedRefs);
      assertThat(typed.verifiedScopedSelection().stageTaskRefs()).containsExactly(affectedTaskRef);
      assertThat(typed.publishedOutcomes()).hasSize(1);
      outcome = typed.publishedOutcomes().get(0);
      publishedOutcomeJson = outcome.toJson();
      assertThat(outcome.taskRef()).isEqualTo(affectedTaskRef);
      assertThat(outcome.kind()).isEqualTo(OntologyUseKind.LOCAL);
      assertThat(outcome.status()).isEqualTo(OntologyUseJobOutcome.Status.SUCCEEDED);

      ReopenedModulePublication reopened =
          component(openedStores, "outputModules", CanonicalModuleArtifactStore.class)
              .reopen(checkpoint);
      assertThat(reopened.payloads())
          .extracting(payload -> payload.descriptor().fileName())
          .containsExactlyInAnyOrder(
              "ontology-task-manifest.json",
              "ontology-single-results.jsonl",
              "ontology-single-coverage.json");
      assertThat(reopened.payloads())
          .extracting(payload -> payload.descriptor().schemaVersion())
          .containsExactlyInAnyOrder(
              "ontology-use-task-manifest-v2",
              "ontology-use-round-result-v2",
              "ontology-use-coverage-v3");
      Map<String, JsonNode> documents = payloadDocuments(reopened);
      JsonNode coverage = documents.get("ontology-single-coverage.json");
      assertThat(coverage.path("schemaVersion").asText()).isEqualTo("ontology-use-coverage-v3");
      assertThat(textValues(coverage.path("selectedScope").path("finalTaskRefs")))
          .containsExactlyInAnyOrderElementsOf(fullSelectedRefs);
      assertThat(textValues(coverage.path("selectedScope").path("stageTaskRefs")))
          .containsExactly(affectedTaskRef);
      assertThat(textValues(coverage.path("selectedScope").path("affectedTaskRefs")))
          .containsExactly(affectedTaskRef);
      assertThat(coverage.path("requiredScopeComplete").asBoolean()).isFalse();
      List<JsonNode> rows = jsonlRecords(reopened, "ontology-single-results.jsonl");
      assertThat(rows).hasSize(2);
      JsonNode resultRow = rows.get(1);
      assertThat(resultRow.path("outcome").path("taskRef").asText()).isEqualTo(affectedTaskRef);
      assertThat(resultRow.path("sourceMap").path("sourceKey").asText())
          .isEqualTo(manifest.sourceKey());
      assertThat(resultRow.path("sourceMapSha256").asText())
          .isEqualTo(sha256(CODEC.encodeCanonical(resultRow.path("sourceMap")).copyToByteArray()));
    }

    Invocation freshReader = invokeFreshReaderProbe(fixture.configFile(), affectedRun);
    assertThat(freshReader.exitCode()).as(freshReader.errors()).isZero();
    assertThat(freshReader.output()).isEqualTo("fresh-reader=OK\n");
    assertFreshReaderStderrAllowed(freshReader.errors());

    Invocation taskQuery =
        invokeFreshJvmWithTimeout(
            fixture.configFile(),
            environment,
            "artifact",
            "--run",
            affectedRun,
            "--key",
            "ONTOLOGY_TASK_RESULT",
            "--task-ref",
            affectedTaskRef,
            "--max-bytes",
            "16000000");
    assertThat(taskQuery.exitCode()).as(taskQuery.errors()).isZero();
    JsonNode queried = commandResult(taskQuery);
    assertThat(publishedOutcomeJson).isNotNull();
    assertThat(queried.path("taskRef").asText()).isEqualTo(affectedTaskRef);
    assertThat(queried.path("kind").asText()).isEqualTo("LOCAL");
    assertThat(queried.path("status").asText()).isEqualTo("SUCCEEDED");
    assertThat(queried.path("publication")).isEqualTo(moduleReferenceJson(checkpoint));
    assertThat(queried.path("outcome")).isEqualTo(publishedOutcomeJson);

    Invocation html =
        invokeFreshJvmWithTimeout(
            fixture.configFile(),
            environment,
            "artifact",
            "--run",
            affectedRun,
            "--key",
            "ONTOLOGY_VIEW_HTML",
            "--max-bytes",
            "16000000");
    assertThat(html.exitCode()).as(html.errors()).isZero();
    assertThat(html.output()).startsWith("<!doctype html>");
    assertThat(requestCount(capture)).isEqualTo(1);
  }

  @Test
  void scopedReferenceAcceptsActualPartialV16LocalPrerequisiteAndRejectsMissingOrDriftedPriors()
      throws Exception {
    V16ReferenceChain chain =
        executePartialV16ReferenceChain("scoped-v16-local-to-reference-prerequisite");
    assertThat(chain.localCheckpoint()).isNotNull();
    assertThat(chain.referenceCheckpoint()).isNotNull();
    assertThat(chain.plan().localTaskRefs()).isNotEmpty();
    assertThat(chain.plan().referenceTaskRefs()).isNotEmpty();

    List<String> missingPrior =
        scopedCatalogStartOptions(
            chain.includedEntries(),
            "reference",
            List.of(),
            chain.plan().referenceTaskRefs());
    Invocation missing = startScopedCatalog(chain, missingPrior);
    assertConfigurationInvalidBeforeProvider(missing, chain, "REFERENCE cannot auto-run LOCAL prerequisites");

    List<String> wrongScope =
        scopedCatalogStartOptions(
            List.of(chain.includedEntries().get(0)),
            "reference",
            List.of(chain.localRun()),
            chain.plan().referenceTaskRefs());
    Invocation scopeDrift = startScopedCatalog(chain, wrongScope);
    assertConfigurationInvalidBeforeProvider(scopeDrift, chain, "partial LOCAL prior has a different frozen scope");

    List<String> wrongKind =
        scopedCatalogStartOptions(
            chain.includedEntries(),
            "reference",
            List.of(chain.referenceRun()),
            chain.plan().referenceTaskRefs());
    Invocation kindDrift = startScopedCatalog(chain, wrongKind);
    assertConfigurationInvalidBeforeProvider(kindDrift, chain, "REFERENCE cannot consume another REFERENCE as its LOCAL prior");
  }

  @Test
  void scopedAffectedMixedCatalogAcceptsActualV16ReferencePriorForBusinessTask()
      throws Exception {
    V16ReferenceChain chain =
        executePartialV16ReferenceChain("scoped-v16-reference-to-mixed-business-prerequisite");
    List<String> affectedTaskRefs = new TreeSet<>(chain.plan().computationTaskRefs()).stream().toList();
    affectedTaskRefs = new ArrayList<>(affectedTaskRefs);
    affectedTaskRefs.add(chain.plan().businessTaskRef());
    affectedTaskRefs = affectedTaskRefs.stream().sorted().toList();
    assertThat(affectedTaskRefs).contains(chain.plan().businessTaskRef());
    assertThat(chain.plan().referenceTaskRefs())
        .as("the actual V16/v9 REFERENCE publication is required by this BUSINESS_BINDING")
        .isNotEmpty();

    List<String> missingReference =
        scopedCatalogStartOptions(
            chain.includedEntries(),
            null,
            List.of(chain.localRun()),
            affectedTaskRefs);
    Invocation missing = startScopedCatalog(chain, missingReference);
    assertConfigurationInvalidBeforeProvider(missing, chain, "mixed affected B cannot auto-run its REFERENCE prerequisite");

    List<String> validOptions =
        scopedCatalogStartOptions(
            chain.includedEntries(),
            null,
            List.of(chain.localRun(), chain.referenceRun()),
            affectedTaskRefs);
    Invocation accepted = startScopedCatalog(chain, validOptions);
    assertThat(accepted.exitCode()).as(accepted.errors()).isZero();
    assertThat(accepted.output()).contains("lifecycleState=QUEUED");
    String mixedRun = runId(accepted);
    assertThat(requestCount(chain.capture()))
        .as("preflight with actual V16/v9 priors does not dispatch any mixed-stage task")
        .isEqualTo(chain.providerCallsAfterReference());

    PersistedAnalysisRunRequest mixedPersisted = reopenRequest(chain.fixture().configFile(), mixedRun);
    ObjectNode mixedRequest =
        (ObjectNode) JSON.readTree(mixedPersisted.canonicalJson().copyToByteArray());
    ObjectNode mixedFrozen = frozenFor(chain.root().resolve("journal"), mixedPersisted.request());
    JsonNode mixedInputs = mixedRequest.path("ontologyInputs");
    JsonNode mixedScope = mixedInputs.path("scopeSelection");
    assertThat(mixedInputs.path("operation").asText()).isEqualTo("CATALOG");
    assertThat(mixedScope.path("readingKind").isNull()).isTrue();
    assertThat(textValues(mixedInputs.path("selectedTaskRefs")))
        .containsExactlyInAnyOrderElementsOf(chain.fullFinalTaskRefs());
    assertThat(textValues(mixedFrozen.path("orchestration").path("scope").path("affectedTaskRefs")))
        .containsExactlyElementsOf(affectedTaskRefs);
    assertThat(mixedFrozen.path("schemaVersion").asText()).isEqualTo("model-job-execution-config-v16");
    assertThat(mixedFrozen.path("selectedScope")).isEqualTo(chain.baselineFrozen().path("selectedScope"));
    assertThat(mixedFrozen.path("useExecution").path("expandedTaskRefs"))
        .isEqualTo(chain.baselineFrozen().path("useExecution").path("expandedTaskRefs"));
    assertThat(
            CODEC.encodeCanonical(
                mixedFrozen.path("orchestration").path("scope").path("receipt")))
        .isEqualTo(
            CODEC.encodeCanonical(
                chain.baselineFrozen().path("orchestration").path("scope").path("receipt")));
    assertThat(mixedScope.path("prerequisiteRuns")).hasSize(2);
    assertThat(CODEC.encodeCanonical(mixedFrozen.path("orchestration").path("prerequisiteRuns")))
        .isEqualTo(CODEC.encodeCanonical(mixedScope.path("prerequisiteRuns")));

    Map<String, JsonNode> expectedPriors =
        Map.of(
            chain.localRun(),
            prerequisiteJson(
                chain,
                chain.localRun(),
                chain.localCheckpoint(),
                chain.localOutcomeTaskRefsSha256()),
            chain.referenceRun(),
            prerequisiteJson(
                chain,
                chain.referenceRun(),
                chain.referenceCheckpoint(),
                chain.referenceOutcomeTaskRefsSha256()));
    for (JsonNode prior : mixedScope.path("prerequisiteRuns")) {
      String priorRun = prior.path("runId").asText();
      assertThat(expectedPriors).containsKey(priorRun);
      assertThat(prior).isEqualTo(expectedPriors.get(priorRun));
    }

    List<String> wrongScope =
        scopedCatalogStartOptions(
            List.of(chain.includedEntries().get(0)),
            null,
            List.of(chain.localRun(), chain.referenceRun()),
            affectedTaskRefs);
    Invocation scopeDrift = startScopedCatalog(chain, wrongScope);
    assertConfigurationInvalidBeforeProvider(scopeDrift, chain, "mixed stage scope differs from both saved priors");
  }

  @Test
  void affectedV16ReferenceR3PublishesAndFreshReaderRecomputesProgramResolution()
      throws Exception {
    V16ReferenceChain chain =
        executePartialV16ReferenceChain("scoped-v16-reference-r3-program-resolution", true);
    PersistedAnalysisRunRequest persisted = reopenRequest(chain.fixture().configFile(), chain.referenceRun());
    String taskRef = programResolutionReferenceTaskRef(chain, persisted);
    ObjectNode frozen = frozenFor(chain.root().resolve("journal"), persisted.request());
    assertThat(frozen.path("orchestration").path("modelProtocol").asText())
        .isEqualTo("ontology-use-reference-v3-corroboration-v2");

    CapturedReferenceRequest captured = capturedReferenceRequest(chain.capture(), taskRef);
    assertThat(captured.schema().path("$id").asText())
        .isEqualTo("urn:sourceanalysis:ontology-reference-response-v3");
    assertThat(captured.prompt()).contains("referenceEvidenceUnits").contains(taskRef);

    Object openedStores = configuredStores(configuredConfiguration(chain.fixture().configFile()));
    JsonNode persistedRow;
    ObjectNode programResolution;
    try (AutoCloseable stores = (AutoCloseable) openedStores) {
      RunStoreHandle runStore = component(openedStores, "store", RunStoreHandle.class);
      AnalysisRunOutput output =
          RunStoreBootstrap.reopenAnalysisRunOutput(runStore, AnalysisRunId.parse(chain.referenceRun()))
              .orElseThrow();
      ModulePublicationReference checkpoint = output.ontologyOutput().catalogCheckpoint();
      CanonicalModuleArtifactStore modules =
          component(openedStores, "outputModules", CanonicalModuleArtifactStore.class);
      CanonicalAnalysisStepArtifactStore steps =
          component(openedStores, "evidenceSteps", CanonicalAnalysisStepArtifactStore.class);
      ReopenedModulePublication publication = modules.reopen(checkpoint);
      assertThat(publication.receipt().moduleVersion()).isEqualTo("v9");
      assertThat(publication.payloads())
          .filteredOn(payload -> OntologyCatalogPublisher.PAIR_RESULTS_FILE.equals(payload.descriptor().fileName()))
          .singleElement()
          .satisfies(
              payload ->
                  assertThat(payload.descriptor().schemaVersion())
                      .isEqualTo("ontology-use-round-result-v3"));
      JsonNode resultRow =
          jsonlRecords(publication, OntologyCatalogPublisher.PAIR_RESULTS_FILE).stream()
              .filter(row -> taskRef.equals(row.path("outcome").path("taskRef").asText()))
              .findFirst()
              .orElseThrow();
      assertThat(resultRow.path("schemaVersion").asText())
          .isEqualTo("ontology-use-round-result-v3");
      assertPublishedV3ReferenceOutcome(resultRow, taskRef);
      ArtifactView draftView = new OntologyArtifactReader(modules).read(AnalysisRunId.parse(chain.referenceRun()), output,
          new ArtifactQuery(chain.referenceRun(), BusinessOutputArtifactKey.ONTOLOGY_CORRECTION_DRAFT,
              null, 16_000_000, taskRef));
      JsonNode selectedDraft = JSON.readTree(draftView.contentUtf8());
      assertThat(selectedDraft.path("schemaVersion").asText()).isEqualTo("ontology-correction-draft-v1");
      assertThat(selectedDraft.path("dispatchAllowed").asBoolean()).isFalse();
      assertThat(selectedDraft.path("taskRef").asText()).isEqualTo(taskRef);
      assertThat(selectedDraft.at("/selectedOutcome/outcomeSha256").asText())
          .isEqualTo(resultRow.path("outcomeSha256").asText());
      assertThat(draftView.contentUtf8()).doesNotContain("\"sourceMap\"", "\"programResolution\"");
      assertThat(resultRow.path("actualInputFingerprint").asText())
          .isEqualTo(resultRow.path("outcome").path("inputFingerprint").asText());
      assertThat(resultRow.path("programResolutionSha256").asText())
          .isEqualTo(sha256(CODEC.encodeCanonical(resultRow.path("programResolution")).copyToByteArray()));
      programResolution = (ObjectNode) resultRow.path("programResolution").deepCopy();
      persistedRow = resultRow.deepCopy();
      assertThat(resultRow.path("outcome").path("response"))
          .isEqualTo(JSON.readTree(captured.responseBytes()));
      assertThat(captured.responseBytes())
          .containsExactly(CODEC.encodeCanonical(resultRow.path("outcome").path("response")).copyToByteArray());
      assertThat(programResolution.path("schemaVersion").asText())
          .isEqualTo("ontology-reference-resolution-v1");
      assertThat(programResolution.path("taskRef").asText()).isEqualTo(taskRef);
      assertThat(programResolution.path("relations"))
          .as("the selected actual GENERAL_LINK has a nonempty recomputed program resolution")
          .isNotEmpty();
      assertThat(programResolution.path("responseFingerprint").asText())
          .isEqualTo(resultRow.path("outcome").path("responseFingerprint").asText());

      SelectedSourceBasis basis = persisted.request().selectedSourceBasis();
      assertThatThrownBy(
              () ->
                  new OntologyCheckpointReader(modules, steps)
                      .reopenScopedCatalog(checkpoint, basis))
          .isInstanceOf(RuntimeException.class);
      OntologyScopedCatalogCheckpoint verified =
          sourceAwareCheckpointReader(openedStores, chain.fixture().configFile())
              .reopenScopedCatalog(checkpoint, basis);
      assertThat(verified.checkpoint()).isEqualTo(checkpoint);
      assertThat(verified.sourceBasis()).isEqualTo(basis);
      assertFreshCandidateEndpointsMatchProgramResolution(verified, taskRef, programResolution);
    }

    Invocation taskQuery =
        invokeFreshJvmWithTimeout(
            chain.fixture().configFile(),
            chain.environment(),
            "artifact",
            "--run",
            chain.referenceRun(),
            "--key",
            "ONTOLOGY_TASK_RESULT",
            "--task-ref",
            taskRef,
            "--max-bytes",
            "16000000");
    assertThat(taskQuery.exitCode()).as(taskQuery.errors()).isZero();
    JsonNode queried = commandResult(taskQuery);
    assertThat(queried.path("programResolution")).isEqualTo(programResolution);
    assertThat(queried.path("programResolutionSha256").asText())
        .isEqualTo(persistedRow.path("programResolutionSha256").asText());
    assertThat(queried.path("actualInputFingerprint").asText())
        .isEqualTo(persistedRow.path("actualInputFingerprint").asText());

    Invocation view =
        invokeFreshJvmWithTimeout(
            chain.fixture().configFile(),
            chain.environment(),
            "artifact",
            "--run",
            chain.referenceRun(),
            "--key",
            "ONTOLOGY_VIEW_HTML",
            "--max-bytes",
            "16000000");
    assertThat(view.exitCode()).as(view.errors()).isZero();
    assertThat(view.output()).startsWith("<!doctype html>");
    assertThat(requestCount(chain.capture())).isEqualTo(chain.providerCallsAfterReference());
  }

  @Test
  void nativeReferenceCorrectionGoalUsesRealPublishedR3TargetAndFormalV17Route()
      throws Exception {
    V16ReferenceChain chain =
        executePartialV16ReferenceChain("native-reference-goal-actual-r3-positive", true);
    PersistedAnalysisRunRequest originalPersisted =
        reopenRequest(chain.fixture().configFile(), chain.referenceRun());
    String taskRef = programResolutionReferenceTaskRef(chain, originalPersisted);
    ObjectNode originalFrozen = frozenFor(chain.root().resolve("journal"), originalPersisted.request());
    assertThat(originalFrozen.path("schemaVersion").asText())
        .as("the original native result remains a strict v16 publication")
        .isEqualTo("model-job-execution-config-v16");
    assertThat(originalFrozen.path("orchestration").has("nativeReferenceRecordCorrectionGoal"))
        .isFalse();
    assertThat(originalFrozen.path("orchestration").has("feedbackPromptSha256"))
        .as("the legacy v1 run has no feedback prompt binding")
        .isFalse();

    ObjectNode goal = nativeReferenceRecordCorrectionGoal(chain, taskRef);
    Path goalFile = chain.root().resolve("native-reference-record-correction-goal.json");
    Files.write(goalFile, CODEC.encodeCanonical(goal).copyToByteArray());
    List<String> options =
        new ArrayList<>(
            scopedCatalogStartOptions(
                chain.includedEntries(), "reference", List.of(chain.localRun()), List.of(taskRef)));
    options.addAll(List.of("--native-correction-goal", goalFile.toString()));
    int providerCallsBeforeCorrection = requestCount(chain.capture());

    Invocation start = startScopedCatalog(chain, options);
    assertThat(start.exitCode()).as(start.errors()).isZero();
    assertThat(start.output()).contains("lifecycleState=QUEUED");
    assertThat(requestCount(chain.capture()))
        .as("formal start only freezes the verified goal")
        .isEqualTo(providerCallsBeforeCorrection);

    String correctionRun = runId(start);
    PersistedAnalysisRunRequest correctionPersisted =
        reopenRequest(chain.fixture().configFile(), correctionRun);
    ObjectNode correctionFrozen =
        frozenFor(chain.root().resolve("journal"), correctionPersisted.request());
    ObjectNode orchestration = (ObjectNode) correctionFrozen.path("orchestration");
    assertThat(correctionFrozen.path("schemaVersion").asText())
        .isEqualTo("model-job-execution-config-v17");
    assertThat(orchestration.path("nativeReferenceRecordCorrectionGoal"))
        .isEqualTo(goal);
    assertThat(orchestration.path("nativeReferenceRecordCorrectionGoalSha256").asText())
        .isEqualTo(sha256(CODEC.encodeCanonical(goal).copyToByteArray()));
    assertThat(orchestration.has("feedbackPromptSha256"))
        .as("a native goal-v1 run has no feedback prompt binding")
        .isFalse();
    assertThat(textValues(orchestration.path("scope").path("affectedTaskRefs")))
        .containsExactly(taskRef);
    assertThat(correctionFrozen.path("selectedScope"))
        .isEqualTo(originalFrozen.path("selectedScope"));
    assertThat(correctionFrozen.path("useExecution").path("expandedTaskRefs"))
        .isEqualTo(originalFrozen.path("useExecution").path("expandedTaskRefs"));
    assertThat(orchestration.path("prerequisiteRuns"))
        .isEqualTo(originalFrozen.path("orchestration").path("prerequisiteRuns"));
    assertThat(orchestration.path("budget"))
        .as("native correction retains the original shared cohort and complete entry IDs")
        .isEqualTo(originalFrozen.path("orchestration").path("budget"));
    assertThat(correctionPersisted.request().selectedSourceBasis())
        .isEqualTo(originalPersisted.request().selectedSourceBasis());

    var parsedGoal =
        org.sourceanalysis.app.analysis.knowledge.OntologyNativeReferenceRecordCorrectionGoal
            .parse(goal);
    String stableIdentity = parsedGoal.derivedStableIdentity(chain.sourceKey());
    PrivateModelJobResultStore correctionStore =
        new PrivateModelJobResultStore(
            chain.root().resolve("journal"),
            AnalysisRunId.parse(correctionRun),
            "ontology-entry-pair");
    ObjectNode correctionBudget = (ObjectNode) orchestration.path("budget");
    ReadingBudgetBinding readingBudget =
        correctionStore.bindOntologyReadingBudget(
            goal.path("sourceBasisSha256").asText(),
            textValues(correctionBudget.path("completeGeneratedEntryIds")),
            correctionBudget.path("maxStarts").asInt(),
            correctionBudget.path("cohortMaxConcurrency").asInt());
    ObjectNode readingBudgetBefore = correctionStore.ontologyReadingBudget(readingBudget);
    assertThat(readingBudgetBefore.path("cohortId").asText())
        .isEqualTo(correctionBudget.path("cohortId").asText());
    ObjectNode attemptsBefore =
        correctionStore.ontologyRefinementRecordAttemptSnapshot(stableIdentity, 3);
    assertThat(attemptsBefore.path("stableIdentity").asText()).isEqualTo(stableIdentity);
    assertThat(attemptsBefore.path("usedAttempts").asInt()).isZero();
    assertThat(attemptsBefore.path("occupiedRounds").toString()).isEqualTo("[]");

    Invocation resumed =
        invokeScopedCatalogFreshJvm(
            chain.fixture().configFile(),
            chain.environment(),
            chain.frontendFrameworkHome(),
            "execute-step",
            "--target",
            "ontology-catalog",
            "--run",
            correctionRun);
    assertThat(resumed.exitCode()).as(resumed.errors()).isZero();
    assertThat(resumed.output()).contains("lifecycleState=FINISHED");
    assertThat(requestCount(chain.capture()))
        .as("one affected native R task consumes one scripted Provider start")
        .isEqualTo(providerCallsBeforeCorrection + 1);

    ObjectNode readingBudgetAfter = correctionStore.ontologyReadingBudget(readingBudget);
    assertThat(readingBudgetAfter.path("cohortId").asText())
        .isEqualTo(readingBudgetBefore.path("cohortId").asText());
    assertThat(readingBudgetAfter.path("reservedStarts").asInt())
        .isEqualTo(readingBudgetBefore.path("reservedStarts").asInt() + 1);
    assertThat(readingBudgetAfter.path("observedStarts").asInt())
        .isEqualTo(readingBudgetBefore.path("observedStarts").asInt() + 1);
    assertThat(readingBudgetAfter.path("inFlight").asInt())
        .as("the Provider start reached its terminal event")
        .isEqualTo(readingBudgetBefore.path("inFlight").asInt());

    String taskKey = sha256(taskRef.getBytes(StandardCharsets.UTF_8));
    ObjectNode correctionStarted = correctionStore.readOntologyStarted(taskKey).orElseThrow();
    ObjectNode correctionOutcome = correctionStore.readOntologyOutcome(taskKey).orElseThrow();
    ObjectNode attemptSnapshot =
        correctionStore.ontologyRefinementRecordAttemptSnapshot(stableIdentity, 3);
    assertThat(attemptSnapshot.path("stableIdentity").asText()).isEqualTo(stableIdentity);
    assertThat(attemptSnapshot.path("usedAttempts").asInt()).isEqualTo(1);
    assertThat(attemptSnapshot.path("maxAttempts").asInt()).isEqualTo(3);
    assertThat(attemptSnapshot.path("occupiedRounds").toString()).isEqualTo("[1]");
    ObjectNode attemptOrigin =
        correctionStore.ontologyRefinementRecordAttemptOrigin(stableIdentity, 1, 3).orElseThrow();
    assertThat(attemptOrigin.path("stableIdentity").asText()).isEqualTo(stableIdentity);
    assertThat(attemptOrigin.path("round").asInt()).isEqualTo(1);
    assertThat(attemptOrigin.path("runId").asText()).isEqualTo(correctionRun);
    assertThat(attemptOrigin.path("taskKey").asText()).isEqualTo(taskKey);
    assertThat(correctionStarted.path("taskRef").asText()).isEqualTo(taskRef);
    assertThat(attemptOrigin.path("inputFingerprint").asText())
        .isEqualTo(correctionStarted.path("fingerprint").asText());
    assertThat(correctionOutcome.path("taskRef").asText()).isEqualTo(taskRef);
    assertThat(correctionOutcome.path("inputFingerprint").asText())
        .isEqualTo(correctionStarted.path("fingerprint").asText());

    NativeRFeedbackEvidence priorNativeR =
        captureNativeRFeedbackEvidence(
            chain.fixture().configFile(),
            chain.root().resolve("journal"),
            correctionRun,
            taskRef,
            stableIdentity);
    assertThat(priorNativeR.runId()).isEqualTo(correctionRun);
    assertThat(priorNativeR.taskRef()).isEqualTo(taskRef);
    assertThat(priorNativeR.inputFingerprint())
        .isEqualTo(correctionStarted.path("fingerprint").asText());
    assertThat(priorNativeR.responseBytes())
        .containsExactly(CODEC.encodeCanonical(correctionOutcome.path("response")).copyToByteArray());
    assertThat(priorNativeR.stableIdentity()).isEqualTo(stableIdentity);

    ObjectNode anchorKey = JSON.createObjectNode();
    anchorKey
        .put("domain", "ontology-native-record-anchor-key-v1")
        .put("sourceBasisSha256", goal.path("sourceBasisSha256").asText())
        .put("taskRef", parsedGoal.originalRecord().taskRef())
        .put("category", parsedGoal.originalRecord().category())
        .put("path", parsedGoal.originalRecord().path());
    String anchorFileKey = sha256(CODEC.encodeCanonical(anchorKey).copyToByteArray());
    Path anchorFile =
        chain.root()
            .resolve("journal")
            .resolve("ontology-native-record-anchors-v1")
            .resolve(anchorFileKey + ".json");
    assertThat(Files.isRegularFile(anchorFile)).isTrue();
    JsonNode anchor = JSON.readTree(Files.readAllBytes(anchorFile));
    assertThat(anchor.path("stableIdentity").asText()).isEqualTo(stableIdentity);
    assertThat(anchor.path("originalSourceReceiptSha256").asText())
        .isEqualTo(chain.referenceCheckpoint().moduleReceiptSha256().value());

    Object configuration = configuredConfiguration(chain.fixture().configFile());
    Object openedStores = configuredStores(configuration);
    ObjectNode publishedResolution;
    ObjectNode publishedResultRow;
    try (AutoCloseable stores = (AutoCloseable) openedStores) {
      RunStoreHandle runStore = component(openedStores, "store", RunStoreHandle.class);
      AnalysisRunOutput output =
          RunStoreBootstrap.reopenAnalysisRunOutput(runStore, AnalysisRunId.parse(correctionRun))
              .orElseThrow();
      ModulePublicationReference checkpoint = output.ontologyOutput().catalogCheckpoint();
      assertThat(checkpoint).isNotNull();
      PersistedAnalysisRunRequest publishedRequest =
          RunStoreBootstrap.reopenPersistedAnalysisRunRequest(
              runStore, AnalysisRunId.parse(correctionRun));
      OntologyScopedCatalogCheckpoint verified =
          sourceAwareCheckpointReader(openedStores, chain.fixture().configFile())
              .reopenScopedCatalog(checkpoint, publishedRequest.request().selectedSourceBasis());
      assertThat(verified.checkpoint()).isEqualTo(checkpoint);
      assertThat(verified.publishedOutcomes())
          .extracting(OntologyUsePublishedOutcome::taskRef)
          .contains(taskRef);

      CanonicalModuleArtifactStore modules =
          component(openedStores, "outputModules", CanonicalModuleArtifactStore.class);
      ReopenedModulePublication publication = modules.reopen(checkpoint);
      publishedResultRow =
          (ObjectNode)
              jsonlRecords(publication, OntologyCatalogPublisher.PAIR_RESULTS_FILE).stream()
                  .filter(row -> taskRef.equals(row.path("outcome").path("taskRef").asText()))
                  .findFirst()
                  .orElseThrow();
      assertPublishedV3ReferenceOutcome(publishedResultRow, taskRef);
      publishedResolution =
          (ObjectNode) publishedResultRow.path("programResolution").deepCopy();
      assertThat(publishedResolution.path("relations").isObject()).isTrue();
      assertThat(publishedResolution.path("relations")).isNotEmpty();
    }

    Invocation taskQuery =
        invokeFreshJvmWithTimeout(
            chain.fixture().configFile(),
            chain.environment(),
            "artifact",
            "--run",
            correctionRun,
            "--key",
            "ONTOLOGY_TASK_RESULT",
            "--task-ref",
            taskRef,
            "--max-bytes",
            "16000000");
    assertThat(taskQuery.exitCode()).as(taskQuery.errors()).isZero();
    JsonNode queried = commandResult(taskQuery);
    assertThat(queried.path("programResolution")).isEqualTo(publishedResolution);
    assertThat(queried.path("actualInputFingerprint").asText())
        .isEqualTo(publishedResultRow.path("actualInputFingerprint").asText());

    Invocation view =
        invokeFreshJvmWithTimeout(
            chain.fixture().configFile(),
            chain.environment(),
            "artifact",
            "--run",
            correctionRun,
            "--key",
            "ONTOLOGY_VIEW_HTML",
            "--max-bytes",
            "16000000");
    assertThat(view.exitCode()).as(view.errors()).isZero();
    assertThat(view.output()).startsWith("<!doctype html>");
    assertThat(requestCount(chain.capture()))
        .as("fresh reads do not issue additional Provider requests")
        .isEqualTo(providerCallsBeforeCorrection + 1);

    ObjectNode v2Goal = nativeReferenceRecordCorrectionGoalV2(goal, priorNativeR);
    var parsedV1 =
        org.sourceanalysis.app.analysis.knowledge.OntologyNativeReferenceRecordCorrectionGoal
            .parse(goal);
    var parsedV2 =
        org.sourceanalysis.app.analysis.knowledge.OntologyNativeReferenceRecordCorrectionGoal
            .parse(v2Goal);
    assertThat(parsedV2.derivedStableIdentity(chain.sourceKey()))
        .as("goal version and prior R run do not change the original target identity")
        .isEqualTo(parsedV1.derivedStableIdentity(chain.sourceKey()));
    assertThat(
            invokeReflective(
                parsedV1.getClass().getMethod("priorNativeRAttempt"), parsedV1))
        .isNull();
    assertThat(
            invokeReflective(parsedV1.getClass().getMethod("namedErrors"), parsedV1))
        .isEqualTo(List.of());
    assertThat(
            invokeReflective(
                parsedV2.getClass().getMethod("priorNativeRAttempt"), parsedV2))
        .isNotNull();
    Object parsedErrors = invokeReflective(parsedV2.getClass().getMethod("namedErrors"), parsedV2);
    assertThat(parsedErrors).isInstanceOf(List.class);
    assertThat((List<?>) parsedErrors).hasSize(1);
    ObjectNode mislabeledV1 = v2Goal.deepCopy().put("schemaVersion", "ontology-native-record-correction-goal-v1");
    assertThatThrownBy(
            () ->
                org.sourceanalysis.app.analysis.knowledge.OntologyNativeReferenceRecordCorrectionGoal
                    .parse(mislabeledV1))
        .as("the closed v1 wire does not accept feedback-only fields")
        .isInstanceOf(IllegalArgumentException.class);
    ObjectNode malformedPriorSha = v2Goal.deepCopy();
    ((ObjectNode) malformedPriorSha.path("priorNativeRAttempt"))
        .put("startedSha256", "not-a-lowercase-sha256");
    assertThatThrownBy(
            () ->
                org.sourceanalysis.app.analysis.knowledge.OntologyNativeReferenceRecordCorrectionGoal
                    .parse(malformedPriorSha))
        .as("the closed v2 parser rejects malformed journal digests")
        .isInstanceOf(IllegalArgumentException.class);
    ObjectNode noNamedErrors = v2Goal.deepCopy();
    noNamedErrors.putArray("namedErrors");
    assertThatThrownBy(
            () ->
                org.sourceanalysis.app.analysis.knowledge.OntologyNativeReferenceRecordCorrectionGoal
                    .parse(noNamedErrors))
        .as("a v2 goal must identify at least one actual field error")
        .isInstanceOf(IllegalArgumentException.class);
    ObjectNode wrongSourceIdentity = v2Goal.deepCopy();
    wrongSourceIdentity.put("sourceBasisSha256", "0".repeat(64));
    assertNativeGoalV2RejectedBeforeProvider(
        chain,
        scopedCatalogStartOptions(
            chain.includedEntries(), "reference", List.of(chain.localRun()), List.of(taskRef)),
        wrongSourceIdentity,
        "native goal-v2 source identity must match the original target",
        providerCallsBeforeCorrection + 1);
    ObjectNode wrongPriorOrigin = v2Goal.deepCopy();
    ((ObjectNode) wrongPriorOrigin.path("priorNativeRAttempt"))
        .put("priorRunId", chain.referenceRun());
    assertNativeGoalV2RejectedBeforeProvider(
        chain,
        scopedCatalogStartOptions(
            chain.includedEntries(), "reference", List.of(chain.localRun()), List.of(taskRef)),
        wrongPriorOrigin,
        "goal-v2 must bind the actual prior native correction origin",
        providerCallsBeforeCorrection + 1);
    ObjectNode wrongPriorTask = v2Goal.deepCopy();
    String differentGoalTask = chain.plan().localTaskRefs().get(0);
    assertThat(differentGoalTask).isNotEqualTo(taskRef);
    ((ObjectNode) wrongPriorTask.path("priorNativeRAttempt"))
        .put("taskRef", differentGoalTask);
    assertNativeGoalV2RejectedBeforeProvider(
        chain,
        scopedCatalogStartOptions(
            chain.includedEntries(), "reference", List.of(chain.localRun()), List.of(taskRef)),
        wrongPriorTask,
        "the prior R attempt must belong to the same stable target task",
        providerCallsBeforeCorrection + 1);
    assertNativeGoalV2RejectedBeforeProvider(
        chain,
        scopedCatalogStartOptions(
            chain.includedEntries(), "reference", List.of(chain.localRun()), List.of(taskRef)),
        malformedPriorSha,
        "malformed private journal hashes reject before Provider",
        providerCallsBeforeCorrection + 1);
    ObjectNode fakeButWellFormedStartedSha = v2Goal.deepCopy();
    ObjectNode fakeStartedShaAttempt =
        (ObjectNode) fakeButWellFormedStartedSha.path("priorNativeRAttempt");
    String actualStartedSha = fakeStartedShaAttempt.path("startedSha256").asText();
    fakeStartedShaAttempt.put(
        "startedSha256",
        (actualStartedSha.charAt(0) == '0' ? "1" : "0") + actualStartedSha.substring(1));
    assertNativeGoalV2RejectedBeforeProvider(
        chain,
        scopedCatalogStartOptions(
            chain.includedEntries(), "reference", List.of(chain.localRun()), List.of(taskRef)),
        fakeButWellFormedStartedSha,
        "a well-formed but false started digest must match no saved prior R journal",
        providerCallsBeforeCorrection + 1);
    assertNativeGoalV2RejectedBeforeProvider(
        chain,
        scopedCatalogStartOptions(
            chain.includedEntries(), "reference", List.of(chain.localRun()), List.of(taskRef)),
        noNamedErrors,
        "an empty named error list rejects before Provider",
        providerCallsBeforeCorrection + 1);
    ObjectNode wrongBindingPreimage = v2Goal.deepCopy();
    ObjectNode wrongAttempt = (ObjectNode) wrongBindingPreimage.path("priorNativeRAttempt");
    String bindingHash = wrongAttempt.path("canonicalPreimageSha256").asText();
    wrongAttempt.put(
        "canonicalPreimageSha256",
        (bindingHash.charAt(0) == '0' ? "1" : "0") + bindingHash.substring(1));
    assertNativeGoalV2RejectedBeforeProvider(
        chain,
        scopedCatalogStartOptions(
            chain.includedEntries(), "reference", List.of(chain.localRun()), List.of(taskRef)),
        wrongBindingPreimage,
        "goal-v2 must reauthenticate the whole prior binding preimage",
        providerCallsBeforeCorrection + 1);
    ObjectNode wrongErrorPath = v2Goal.deepCopy();
    String priorBindingPath =
        v2Goal.path("priorNativeRAttempt").path("bindingPath").asText();
    JsonNode priorBinding = priorNativeR.outcome().path("response").at(priorBindingPath);
    assertThat(priorBinding).isInstanceOf(ObjectNode.class);
    ((ObjectNode) wrongErrorPath.path("namedErrors").path(0))
        .put("fieldPath", "/linkResults/not-the-issued-scene/bindings/0/leftEntityKey")
        .put(
            "beforeSha256",
            sha256(
                CODEC.encodeCanonical(priorBinding.path("leftEntityKey")).copyToByteArray()));
    assertNativeGoalV2RejectedBeforeProvider(
        chain,
        scopedCatalogStartOptions(
            chain.includedEntries(), "reference", List.of(chain.localRun()), List.of(taskRef)),
        wrongErrorPath,
        "a source identity in another scene is not a descendant of the authenticated prior binding",
        providerCallsBeforeCorrection + 1);
    ObjectNode wrongErrorHash = v2Goal.deepCopy();
    ObjectNode error = (ObjectNode) wrongErrorHash.path("namedErrors").path(0);
    String beforeSha = error.path("beforeSha256").asText();
    error.put(
        "beforeSha256", (beforeSha.charAt(0) == '0' ? "1" : "0") + beforeSha.substring(1));
    assertNativeGoalV2RejectedBeforeProvider(
        chain,
        scopedCatalogStartOptions(
            chain.includedEntries(), "reference", List.of(chain.localRun()), List.of(taskRef)),
        wrongErrorHash,
        "named error field preimage must match the actual prior response",
        providerCallsBeforeCorrection + 1);
    ObjectNode wrongOriginalIdentity = v2Goal.deepCopy();
    ((ObjectNode) wrongOriginalIdentity.path("originalRecord"))
        .put("taskRef", chain.plan().localTaskRefs().get(0));
    assertNativeGoalV2RejectedBeforeProvider(
        chain,
        scopedCatalogStartOptions(
            chain.includedEntries(), "reference", List.of(chain.localRun()), List.of(taskRef)),
        wrongOriginalIdentity,
        "goal-v2 cannot rebind the original native target to an out-of-directory LOCAL task identity",
        providerCallsBeforeCorrection + 1);

    Path v2GoalFile = chain.root().resolve("native-reference-record-correction-goal-v2.json");
    Files.write(v2GoalFile, CODEC.encodeCanonical(v2Goal).copyToByteArray());
    List<String> v2Options =
        scopedCatalogStartOptions(
            chain.includedEntries(), "reference", List.of(chain.localRun()), List.of(taskRef));
    Invocation v2Start = startScopedCatalogWithGoal(chain, v2Options, v2GoalFile);
    assertThat(v2Start.exitCode()).as(v2Start.errors()).isZero();
    assertThat(v2Start.output()).contains("lifecycleState=QUEUED");
    assertThat(requestCount(chain.capture()))
        .as("goal-v2 authentication and preparation do not call the Provider")
        .isEqualTo(providerCallsBeforeCorrection + 1);
    String v2Run = runId(v2Start);
    Invocation v2Execution =
        invokeScopedCatalogFreshJvm(
            chain.fixture().configFile(),
            chain.environment(),
            chain.frontendFrameworkHome(),
            "execute-step",
            "--target",
            "ontology-catalog",
            "--run",
            v2Run);
    assertThat(v2Execution.exitCode()).as(v2Execution.errors()).isZero();
    assertThat(v2Execution.output()).contains("lifecycleState=FINISHED");
    assertThat(requestCount(chain.capture())).isEqualTo(providerCallsBeforeCorrection + 2);

    CapturedReferenceRequest v2Captured =
        capturedReferenceRequestAt(chain.capture(), taskRef, requestCount(chain.capture()));
    ObjectNode v2Input = (ObjectNode) structuredInput(v2Captured.prompt());
    assertThat(v2Input.path("schemaVersion").asText()).isEqualTo("ontology-use-input-v4");
    assertThat(v2Captured.prompt())
        .contains("如果输入包含 correctionFeedback", "不应继承未经支持的结论。");
    assertThat(v2Input.path("correctionFeedback"))
        .as("Factory input must contain the runtime-authenticated saved feedback")
        .isEqualTo(expectedNativeCorrectionFeedback(v2Goal, priorNativeR));
    PersistedAnalysisRunRequest v2Persisted =
        reopenRequest(chain.fixture().configFile(), v2Run);
    ObjectNode v2Frozen =
        frozenFor(chain.root().resolve("journal"), v2Persisted.request());
    ObjectNode v2Orchestration = (ObjectNode) v2Frozen.path("orchestration");
    String expectedFeedbackPromptSha =
        org.sourceanalysis.app.analysis.interpretation.ontology.OntologyRequestFactory
            .feedbackPromptSha256();
    assertThat(v2Orchestration.path("feedbackPromptSha256").asText())
        .isEqualTo(expectedFeedbackPromptSha);
    Method validateFrozenNativeReferenceRecord =
        Class.forName("org.sourceanalysis.app.adapter.cli.OntologyConfiguredRuntime")
            .getDeclaredMethod("validateFrozenNativeReferenceRecord", ObjectNode.class);
    invokeReflective(validateFrozenNativeReferenceRecord, null, v2Frozen);
    ObjectNode wrongFeedbackPromptSha = v2Frozen.deepCopy();
    ((ObjectNode) wrongFeedbackPromptSha.path("orchestration"))
        .put("feedbackPromptSha256", "0".repeat(64));
    assertThatThrownBy(
            () -> invokeReflective(validateFrozenNativeReferenceRecord, null, wrongFeedbackPromptSha))
        .as("only changing the frozen feedback prompt digest invalidates the saved run")
        .isInstanceOf(IllegalArgumentException.class);
    PrivateModelJobResultStore v2Store =
        new PrivateModelJobResultStore(
            chain.root().resolve("journal"), AnalysisRunId.parse(v2Run), "ontology-entry-pair");
    String v2TaskKey = sha256(taskRef.getBytes(StandardCharsets.UTF_8));
    ObjectNode v2Started = v2Store.readOntologyStarted(v2TaskKey).orElseThrow();
    ObjectNode v2Outcome = v2Store.readOntologyOutcome(v2TaskKey).orElseThrow();
    ObjectNode v2Attempts = v2Store.ontologyRefinementRecordAttemptSnapshot(stableIdentity, 3);
    ObjectNode v2Origin = v2Store.ontologyRefinementRecordAttemptOrigin(stableIdentity, 2, 3).orElseThrow();
    assertThat(v2Attempts.path("usedAttempts").asInt()).isEqualTo(2);
    assertThat(v2Attempts.path("maxAttempts").asInt()).isEqualTo(3);
    assertThat(v2Attempts.path("occupiedRounds")).isEqualTo(JSON.valueToTree(List.of(1, 2)));
    assertThat(v2Origin.path("runId").asText()).isEqualTo(v2Run);
    assertThat(v2Origin.path("inputFingerprint").asText())
        .isEqualTo(v2Started.path("fingerprint").asText());
    assertThat(v2Outcome.path("inputFingerprint").asText())
        .isEqualTo(v2Started.path("fingerprint").asText());
    ObjectNode v2PublishedResultRow;
    Object v2Stores = configuredStores(configuredConfiguration(chain.fixture().configFile()));
    try (AutoCloseable stores = (AutoCloseable) v2Stores) {
      RunStoreHandle runStore = component(v2Stores, "store", RunStoreHandle.class);
      AnalysisRunOutput output =
          RunStoreBootstrap.reopenAnalysisRunOutput(runStore, AnalysisRunId.parse(v2Run))
              .orElseThrow();
      CanonicalModuleArtifactStore modules =
          component(v2Stores, "outputModules", CanonicalModuleArtifactStore.class);
      ReopenedModulePublication publication =
          modules.reopen(output.ontologyOutput().catalogCheckpoint());
      v2PublishedResultRow =
          (ObjectNode)
              jsonlRecords(publication, OntologyCatalogPublisher.PAIR_RESULTS_FILE).stream()
                  .filter(row -> taskRef.equals(row.path("outcome").path("taskRef").asText()))
                  .findFirst()
                  .orElseThrow();
    }
    assertPublishedV3ReferenceOutcome(v2PublishedResultRow, taskRef);
    assertThat(v2PublishedResultRow.path("actualInputFingerprint").asText())
        .isEqualTo(v2Outcome.path("inputFingerprint").asText());
    assertThat(v2PublishedResultRow.path("outcome").path("response"))
        .isEqualTo(JSON.readTree(v2Captured.responseBytes()));
  }

  @Test
  void nativeReferenceGoalV2AcceptsWrongSameSceneIssuedLeftEntityAsCorrectableFeedback()
      throws Exception {
    V16ReferenceChain chain =
        executePartialV16ReferenceChain(
            "native-reference-goal-v2-same-scene-issued-entity", true, null, true);
    PersistedAnalysisRunRequest originalPersisted =
        reopenRequest(chain.fixture().configFile(), chain.referenceRun());
    String taskRef = programResolutionReferenceTaskRef(chain, originalPersisted);
    CapturedReferenceRequest originalCaptured =
        capturedReferenceRequest(chain.capture(), taskRef);
    ObjectNode originalInput = (ObjectNode) structuredInput(originalCaptured.prompt());
    String pairKey = originalInput.path("fixedLinkPairs").fieldNames().next();
    JsonNode leftDefinitions = originalInput.path("fixedLinkPairs").path(pairKey).path("leftDefinitions");
    assertThat(leftDefinitions.isArray()).isTrue();
    assertThat(leftDefinitions.size())
        .as("the actual R3 request contains two separately issued left-side candidates")
        .isGreaterThanOrEqualTo(2);
    String secondLeftKey = leftDefinitions.path(1).asText();
    JsonNode originalResponse = JSON.readTree(originalCaptured.responseBytes());
    String originalLeftKey =
        originalResponse.path("linkResults").path(pairKey).path("bindings").path(0)
            .path("leftEntityKey").asText();
    assertThat(originalLeftKey).isEqualTo(leftDefinitions.path(0).asText());
    assertThat(secondLeftKey).isNotEqualTo(originalLeftKey);
    assertThat(originalInput.path("entityCatalog").path(secondLeftKey).isObject()).isTrue();

    ObjectNode originalGoal = nativeReferenceRecordCorrectionGoal(chain, taskRef);
    Path originalGoalFile = chain.root().resolve("native-reference-record-correction-goal-v1.json");
    Files.write(originalGoalFile, CODEC.encodeCanonical(originalGoal).copyToByteArray());
    List<String> startOptions =
        scopedCatalogStartOptions(
            chain.includedEntries(), "reference", List.of(chain.localRun()), List.of(taskRef));
    int providerCallsBeforeCorrection = requestCount(chain.capture());
    Invocation v1Start = startScopedCatalogWithGoal(chain, startOptions, originalGoalFile);
    assertThat(v1Start.exitCode()).as(v1Start.errors()).isZero();
    assertThat(v1Start.output()).contains("lifecycleState=QUEUED");
    assertThat(requestCount(chain.capture())).isEqualTo(providerCallsBeforeCorrection);
    String v1Run = runId(v1Start);

    chain.environment().put(R3_GENERAL_LINK_SECOND_LEFT_ENTITY_TASK_ENV, taskRef);
    Invocation v1Execution =
        invokeScopedCatalogFreshJvm(
            chain.fixture().configFile(),
            chain.environment(),
            chain.frontendFrameworkHome(),
            "execute-step",
            "--target",
            "ontology-catalog",
            "--run",
            v1Run);
    assertThat(v1Execution.exitCode()).as(v1Execution.errors()).isZero();
    assertThat(v1Execution.output()).contains("lifecycleState=FINISHED");
    assertThat(requestCount(chain.capture())).isEqualTo(providerCallsBeforeCorrection + 1);
    chain.environment().remove(R3_GENERAL_LINK_SECOND_LEFT_ENTITY_TASK_ENV);

    var parsedOriginalGoal =
        org.sourceanalysis.app.analysis.knowledge.OntologyNativeReferenceRecordCorrectionGoal
            .parse(originalGoal);
    String stableIdentity = parsedOriginalGoal.derivedStableIdentity(chain.sourceKey());
    NativeRFeedbackEvidence priorNativeR =
        captureNativeRFeedbackEvidence(
            chain.fixture().configFile(),
            chain.root().resolve("journal"),
            v1Run,
            taskRef,
            stableIdentity);
    ObjectNode priorResponse = (ObjectNode) priorNativeR.outcome().path("response");
    String bindingPath =
        originalGoal.path("originalRecord").path("path").asText().replaceFirst("/relation$", "");
    JsonNode priorBinding = priorResponse.at(bindingPath);
    assertThat(priorBinding).isInstanceOf(ObjectNode.class);
    assertThat(priorBinding.path("leftEntityKey").asText())
        .as("the scripted prior answer selects a different entity from the same issued scene")
        .isEqualTo(secondLeftKey)
        .isNotEqualTo(originalLeftKey);
    assertThat(
            StreamSupport.stream(leftDefinitions.spliterator(), false)
                .map(JsonNode::asText)
                .toList())
        .contains(secondLeftKey);

    ObjectNode v2Goal = nativeReferenceRecordCorrectionGoalV2(originalGoal, priorNativeR);
    ((ObjectNode) v2Goal.path("namedErrors").path(0))
        .put("fieldPath", bindingPath + "/leftEntityKey")
        .put(
            "beforeSha256",
            sha256(CODEC.encodeCanonical(priorBinding.path("leftEntityKey")).copyToByteArray()));
    var parsedV2 =
        org.sourceanalysis.app.analysis.knowledge.OntologyNativeReferenceRecordCorrectionGoal
            .parse(v2Goal);
    assertThat(parsedV2.derivedStableIdentity(chain.sourceKey()))
        .isEqualTo(parsedOriginalGoal.derivedStableIdentity(chain.sourceKey()));

    Path v2GoalFile = chain.root().resolve("native-reference-record-correction-goal-v2-same-scene.json");
    Files.write(v2GoalFile, CODEC.encodeCanonical(v2Goal).copyToByteArray());
    int providerCallsBeforeV2 = requestCount(chain.capture());
    Invocation v2Start = startScopedCatalogWithGoal(chain, startOptions, v2GoalFile);
    assertThat(v2Start.exitCode())
        .as("an incorrect endpoint identity within the same issued scene is correctable feedback")
        .isZero();
    assertThat(v2Start.output()).contains("lifecycleState=QUEUED");
    assertThat(requestCount(chain.capture())).isEqualTo(providerCallsBeforeV2);
    Invocation v2Execution =
        invokeScopedCatalogFreshJvm(
            chain.fixture().configFile(),
            chain.environment(),
            chain.frontendFrameworkHome(),
            "execute-step",
            "--target",
            "ontology-catalog",
            "--run",
            runId(v2Start));
    assertThat(v2Execution.exitCode()).as(v2Execution.errors()).isZero();
    assertThat(v2Execution.output()).contains("lifecycleState=FINISHED");
    assertThat(requestCount(chain.capture())).isEqualTo(providerCallsBeforeV2 + 1);
  }

  @Test
  void nativeReferenceCorrectionGoalRejectsRebasedTargetAndOriginalRRunPresentedAsHistory()
      throws Exception {
    V16ReferenceChain chain =
        executePartialV16ReferenceChain("native-reference-goal-actual-r3-negative", true);
    PersistedAnalysisRunRequest originalPersisted =
        reopenRequest(chain.fixture().configFile(), chain.referenceRun());
    String taskRef = programResolutionReferenceTaskRef(chain, originalPersisted);
    ObjectNode goodGoal = nativeReferenceRecordCorrectionGoal(chain, taskRef);
    Path goodGoalFile = chain.root().resolve("native-reference-record-correction-goal.json");
    Files.write(goodGoalFile, CODEC.encodeCanonical(goodGoal).copyToByteArray());
    List<String> baseOptions =
        scopedCatalogStartOptions(
            chain.includedEntries(), "reference", List.of(chain.localRun()), List.of(taskRef));
    int providerCallsBeforeGoal = requestCount(chain.capture());

    Invocation authenticControl =
        startScopedCatalogWithGoal(chain, baseOptions, goodGoalFile);
    assertThat(authenticControl.exitCode()).as(authenticControl.errors()).isZero();
    assertThat(authenticControl.output()).contains("lifecycleState=QUEUED");
    assertThat(requestCount(chain.capture())).isEqualTo(providerCallsBeforeGoal);

    ObjectNode rebasedTarget = goodGoal.deepCopy();
    ObjectNode target = (ObjectNode) rebasedTarget.path("originalRecord");
    String originalPreimage = target.path("canonicalPreimageSha256").asText();
    target.put(
        "canonicalPreimageSha256",
        (originalPreimage.charAt(0) == '0' ? "1" : "0") + originalPreimage.substring(1));
    Path rebasedFile = chain.root().resolve("native-reference-record-correction-goal-rebased.json");
    Files.write(rebasedFile, CODEC.encodeCanonical(rebasedTarget).copyToByteArray());
    assertNativeCorrectionGoalRejectedBeforeProvider(
        chain, baseOptions, rebasedFile, "original record preimage must reauthenticate");

    ObjectNode originalRAsHistory = goodGoal.deepCopy();
    ObjectNode falseCorrectionAttempt = nativeOriginalRRunHistoryClaim(chain, taskRef, goodGoal);
    originalRAsHistory.putArray("historicalAttempts").add(falseCorrectionAttempt);
    Path falseHistoryFile =
        chain.root().resolve("native-reference-record-correction-goal-original-r-history.json");
    Files.write(falseHistoryFile, CODEC.encodeCanonical(originalRAsHistory).copyToByteArray());
    assertNativeCorrectionGoalRejectedBeforeProvider(
        chain,
        baseOptions,
        falseHistoryFile,
        "an authentic initial R3 receipt is not an authenticated prior BUILD correction");
  }

  @Test
  void nativeReferenceCorrectionGoalRejectsDifferentValidLocalPrerequisitePublication()
      throws Exception {
    V16ReferenceChain chain =
        executePartialV16ReferenceChain("native-reference-goal-alternate-local-prerequisite", true);
    PersistedAnalysisRunRequest originalPersisted =
        reopenRequest(chain.fixture().configFile(), chain.referenceRun());
    PersistedAnalysisRunRequest originalLocalPersisted =
        reopenRequest(chain.fixture().configFile(), chain.localRun());
    String taskRef = programResolutionReferenceTaskRef(chain, originalPersisted);
    ObjectNode originalFrozen = frozenFor(chain.root().resolve("journal"), originalPersisted.request());
    ObjectNode originalLocalFrozen =
        frozenFor(chain.root().resolve("journal"), originalLocalPersisted.request());
    ObjectNode goal = nativeReferenceRecordCorrectionGoal(chain, taskRef);
    Path goalFile = chain.root().resolve("native-reference-record-correction-goal.json");
    Files.write(goalFile, CODEC.encodeCanonical(goal).copyToByteArray());

    List<String> alternateLocalOptions =
        scopedLocalStartOptions(chain.includedEntries(), chain.plan().localTaskRefs());
    int providerCallsBeforeAlternateLocal = requestCount(chain.capture());
    Invocation alternateLocalStart = startScopedCatalog(chain, alternateLocalOptions);
    assertThat(alternateLocalStart.exitCode()).as(alternateLocalStart.errors()).isZero();
    assertThat(alternateLocalStart.output()).contains("lifecycleState=QUEUED");
    assertThat(requestCount(chain.capture())).isEqualTo(providerCallsBeforeAlternateLocal);
    String alternateLocalRun = runId(alternateLocalStart);
    PersistedAnalysisRunRequest alternateLocalPersisted =
        reopenRequest(chain.fixture().configFile(), alternateLocalRun);
    ObjectNode alternateLocalFrozen =
        frozenFor(chain.root().resolve("journal"), alternateLocalPersisted.request());
    assertThat(alternateLocalFrozen.path("schemaVersion").asText())
        .isEqualTo("model-job-execution-config-v16");
    assertThat(alternateLocalFrozen.path("selectedScope"))
        .as("the second LOCAL run retains the exact previously frozen LOCAL scope")
        .isEqualTo(originalLocalFrozen.path("selectedScope"));
    assertThat(textValues(alternateLocalFrozen.path("useExecution").path("expandedTaskRefs")))
        .isEqualTo(textValues(originalLocalFrozen.path("useExecution").path("expandedTaskRefs")));
    assertThat(alternateLocalPersisted.request().selectedSourceBasis())
        .isEqualTo(originalPersisted.request().selectedSourceBasis());
    assertThat(alternateLocalFrozen.path("useExecution").path("useManifestSha256").asText())
        .isEqualTo(chain.manifestSha256());

    Invocation alternateLocalExecution =
        invokeScopedCatalogFreshJvm(
            chain.fixture().configFile(),
            chain.environment(),
            chain.frontendFrameworkHome(),
            "execute-step",
            "--target",
            "ontology-single",
            "--run",
            alternateLocalRun);
    assertThat(alternateLocalExecution.exitCode()).as(alternateLocalExecution.errors()).isZero();
    assertThat(alternateLocalExecution.output()).contains("lifecycleState=FINISHED");
    int providerCallsAfterAlternateLocal = requestCount(chain.capture());
    assertThat(providerCallsAfterAlternateLocal).isGreaterThan(providerCallsBeforeAlternateLocal);
    Object configured = configuredConfiguration(chain.fixture().configFile());
    Object opened = configuredStores(configured);
    try (AutoCloseable stores = (AutoCloseable) opened) {
      RunStoreHandle runStore = component(opened, "store", RunStoreHandle.class);
      AnalysisRunOutput localOutput =
          RunStoreBootstrap.reopenAnalysisRunOutput(runStore, AnalysisRunId.parse(alternateLocalRun))
              .orElseThrow();
      assertThat(localOutput.ontologyOutput().kind())
          .isEqualTo(OntologyRunOutput.Kind.ONTOLOGY_SCOPED_SINGLE);
      ModulePublicationReference localCheckpoint =
          localOutput.ontologyOutput().singleCheckpoint();
      assertThat(localCheckpoint).isNotNull();
      assertThat(localOutput.ontologyOutput().sourceBasis())
          .isEqualTo(alternateLocalPersisted.request().selectedSourceBasis());
      assertThat(
              component(opened, "outputModules", CanonicalModuleArtifactStore.class)
                  .reopen(localCheckpoint)
                  .reference())
          .isEqualTo(localCheckpoint);
    }

    List<String> alternatePriorOptions =
        scopedCatalogStartOptions(
            chain.includedEntries(), "reference", List.of(alternateLocalRun), List.of(taskRef));
    Invocation withoutOriginalGoal = startScopedCatalog(chain, alternatePriorOptions);
    assertThat(withoutOriginalGoal.exitCode()).as(withoutOriginalGoal.errors()).isZero();
    assertThat(withoutOriginalGoal.output()).contains("lifecycleState=QUEUED");
    assertThat(requestCount(chain.capture())).isEqualTo(providerCallsAfterAlternateLocal);
    PersistedAnalysisRunRequest alternatePriorPersisted =
        reopenRequest(chain.fixture().configFile(), runId(withoutOriginalGoal));
    ObjectNode alternatePriorFrozen =
        frozenFor(chain.root().resolve("journal"), alternatePriorPersisted.request());
    assertThat(alternatePriorFrozen.path("selectedScope"))
        .isEqualTo(originalFrozen.path("selectedScope"));
    assertThat(alternatePriorFrozen.path("orchestration").path("prerequisiteRuns").get(0).path("runId").asText())
        .isEqualTo(alternateLocalRun);

    List<String> goalBoundOptions = new ArrayList<>(alternatePriorOptions);
    goalBoundOptions.addAll(List.of("--native-correction-goal", goalFile.toString()));
    Invocation goalOnAlternatePrior = startScopedCatalog(chain, goalBoundOptions);
    assertThat(goalOnAlternatePrior.exitCode())
        .as("the original target cannot be rebound to a distinct valid LOCAL run")
        .isEqualTo(2);
    assertThat(goalOnAlternatePrior.output()).isBlank();
    assertThat(goalOnAlternatePrior.errors()).contains("CONFIGURATION_INVALID");
    assertThat(requestCount(chain.capture()))
        .as("rejected rebind performs no Provider call")
        .isEqualTo(providerCallsAfterAlternateLocal);
  }

  @Test
  void freshR3ReaderRejectsTamperedProgramResolutionAfterCanonicalReinstall() throws Exception {
    V16ReferenceChain chain =
        executePartialV16ReferenceChain("scoped-v16-reference-r3-program-resolution-tamper", true);
    PersistedAnalysisRunRequest persisted = reopenRequest(chain.fixture().configFile(), chain.referenceRun());
    String taskRef = programResolutionReferenceTaskRef(chain, persisted);
    Object openedStores = configuredStores(configuredConfiguration(chain.fixture().configFile()));
    try (AutoCloseable stores = (AutoCloseable) openedStores) {
      CanonicalModuleArtifactStore modules =
          component(openedStores, "outputModules", CanonicalModuleArtifactStore.class);
      ReopenedModulePublication original = modules.reopen(chain.referenceCheckpoint());
      JsonNode originalRow =
          jsonlRecords(original, OntologyCatalogPublisher.PAIR_RESULTS_FILE).stream()
              .filter(row -> taskRef.equals(row.path("outcome").path("taskRef").asText()))
              .findFirst()
              .orElseThrow();
      assertPublishedV3ReferenceOutcome(originalRow, taskRef);
      List<CanonicalModulePayload> changedPayloads = new ArrayList<>();
      for (VerifiedCanonicalPayload payload : original.payloads()) {
        if (!OntologyCatalogPublisher.PAIR_RESULTS_FILE.equals(payload.descriptor().fileName())) {
          changedPayloads.add(copyPayload(payload));
          continue;
        }
        List<ObjectNode> rows =
            jsonlRecords(original, OntologyCatalogPublisher.PAIR_RESULTS_FILE).stream()
                .map(value -> (ObjectNode) value.deepCopy())
                .toList();
        ObjectNode changedRow =
            rows.stream()
                .filter(row -> taskRef.equals(row.path("outcome").path("taskRef").asText()))
                .findFirst()
                .orElseThrow();
        ObjectNode changedResolution = (ObjectNode) changedRow.path("programResolution");
        var relation = changedResolution.path("relations").fields();
        assertThat(relation.hasNext()).isTrue();
        ObjectNode firstRelation = (ObjectNode) relation.next().getValue();
        firstRelation.set("toEntityRef", firstRelation.path("fromEntityRef").deepCopy());
        changedRow.put(
            "programResolutionSha256",
            sha256(CODEC.encodeCanonical(changedResolution).copyToByteArray()));
        changedPayloads.add(
            OntologyPublicationSupport.jsonlPayload(
                modules,
                payload.descriptor().fileName(),
                payload.descriptor().artifactType(),
                payload.descriptor().schemaVersion(),
                rows));
      }
      changedPayloads.sort(Comparator.comparing(CanonicalModulePayload::fileName));
      AnalysisRunId tamperedRun =
          AnalysisRunId.parse(
              "analysis-run:"
                  + sha256(
                      ("r3-program-resolution-tamper:" + chain.referenceRun())
                          .getBytes(StandardCharsets.UTF_8)));
      InstalledModulePublication tampered =
          modules.install(
              new ModuleInstallRequest(
                  new AnalysisStepModuleAddress(
                      tamperedRun,
                      AnalysisStepKey.REPOSITORY_KNOWLEDGE,
                      6,
                      "ontology-catalog-publisher"),
                  original.receipt().moduleVersion(),
                  original.receipt().upstreamArtifacts(),
                  original.receipt().controls(),
                  original.receipt().status(),
                  original.receipt().gapRefs(),
                  changedPayloads));
      ReopenedModulePublication reopenedTampered = modules.reopen(tampered.reference());
      JsonNode tamperedRow =
          jsonlRecords(reopenedTampered, OntologyCatalogPublisher.PAIR_RESULTS_FILE).stream()
              .filter(row -> taskRef.equals(row.path("outcome").path("taskRef").asText()))
              .findFirst()
              .orElseThrow();
      assertThat(tamperedRow.path("outcome")).isEqualTo(originalRow.path("outcome"));
      assertThat(tamperedRow.path("sourceMapSha256"))
          .isEqualTo(originalRow.path("sourceMapSha256"));
      assertThat(tamperedRow.path("actualInputFingerprint"))
          .isEqualTo(originalRow.path("actualInputFingerprint"));
      assertThat(payloadBytes(reopenedTampered, OntologyCatalogPublisher.SOURCE_MAP_FILE))
          .containsExactly(payloadBytes(original, OntologyCatalogPublisher.SOURCE_MAP_FILE));
      assertThat(tamperedRow.path("programResolutionSha256").asText())
          .isEqualTo(sha256(CODEC.encodeCanonical(tamperedRow.path("programResolution")).copyToByteArray()));
      assertThat(tamperedRow.path("programResolution"))
          .isNotEqualTo(originalRow.path("programResolution"));

      OntologyCheckpointReader reader = sourceAwareCheckpointReader(openedStores, chain.fixture().configFile());
      assertThatThrownBy(
              () ->
                  reader.reopenScopedCatalog(
                      tampered.reference(), persisted.request().selectedSourceBasis()))
          .isInstanceOf(RuntimeException.class);
    }
  }

  @Test
  void acceptedNativeCanonicalR3ReplacementPublishesAndFreshReaderRecomputesPlanV8()
      throws Exception {
    NativeCanonicalPlanFixture fixture =
        prepareNativeCanonicalPlanV8("native-canonical-plan-v8-positive");
    JsonNode baseView = fixture.baseView();
    Invocation catalogRead =
        invokeFreshJvmWithTimeout(
            fixture.refinementConfigFile(),
            fixture.chain().environment(),
            "artifact",
            "--run",
            fixture.refinementRun(),
            "--key",
            "ONTOLOGY_CATALOG",
            "--max-bytes",
            "16000000");
    assertThat(catalogRead.exitCode()).as(catalogRead.errors()).isZero();
    ObjectNode catalog = (ObjectNode) JSON.readTree(catalogRead.output());
    assertThat(catalog.path("schemaVersion").asText())
        .isEqualTo("ontology-native-relation-adoption-catalog-v1");
    ObjectNode effectiveCatalog = (ObjectNode) catalog.path("effectiveCatalog");
    ObjectNode freshView = (ObjectNode) catalog.path("derivedView");
    assertThat(CODEC.encodeCanonical(effectiveCatalog))
        .isEqualTo(CODEC.encodeCanonical(fixture.baseEffective().toJson()));
    assertSingleNativeCanonicalRelationReplacement(
        baseView,
        freshView,
        fixture.effectiveKey(),
        fixture.proposalName());
    assertThat(CODEC.encodeCanonical(effectiveCatalog.path("rawArtifacts")))
        .isEqualTo(CODEC.encodeCanonical(fixture.baseEffective().toJson().path("rawArtifacts")));
    assertThat(CODEC.encodeCanonical(catalog.path("nativeRelationAdoption")))
        .isEqualTo(CODEC.encodeCanonical(fixture.adoption()));
    Object refinementConfiguration = configuredConfiguration(fixture.refinementConfigFile());
    Object refinementStores = configuredStores(refinementConfiguration);
    try (AutoCloseable refined = (AutoCloseable) refinementStores) {
      org.sourceanalysis.app.runtime.OntologyArtifactReader freshReader =
          configuredNativeAdoptionArtifactReader(
              refinementConfiguration, refined, fixture.refinementRun());
      assertThat(
              CODEC.encodeCanonical(
                  reopenNativeRelationAdoptionWithFreshReader(
                      freshReader, fixture.refinedCheckpoint())))
          .isEqualTo(CODEC.encodeCanonical(catalog));
    }
    assertThat(fixture.providerCallsAfterPlan())
        .as("start, execution, and fresh reads of the empty-task plan-v8 run start no jobs")
        .isEqualTo(fixture.providerCallsBeforePlan());

    ReopenedModulePublication publication = fixture.refinedPublication();
    assertThat(publication.receipt().moduleVersion()).isEqualTo("v9");
    assertThat(publication.payloads())
        .extracting(payload -> payload.descriptor().fileName())
        .containsExactlyInAnyOrder(
            OntologyCatalogPublisher.CATALOG_FILE,
            OntologyCatalogPublisher.REFINEMENT_FILE,
            OntologyCatalogPublisher.COVERAGE_FILE,
            OntologyCatalogPublisher.SOURCE_MAP_FILE,
            OntologyCatalogPublisher.ADMISSION_FILE);
    assertThat(publication.payloads())
        .extracting(payload -> payload.descriptor().schemaVersion())
        .containsExactlyInAnyOrder(
            "ontology-native-relation-adoption-catalog-v1",
            "ontology-native-relation-adoption-log-v1",
            "ontology-native-relation-adoption-coverage-v1",
            "ontology-native-relation-adoption-source-map-v1",
            "ontology-native-relation-adoption-admission-v1");

    Invocation htmlRead =
        invokeFreshJvmWithTimeout(
            fixture.refinementConfigFile(),
            fixture.chain().environment(),
            "artifact",
            "--run",
            fixture.refinementRun(),
            "--key",
            "ONTOLOGY_VIEW_HTML",
            "--max-bytes",
            "16000000");
    assertThat(htmlRead.exitCode()).as(htmlRead.errors()).isZero();
    assertThat(htmlRead.output()).startsWith("<!doctype html>").contains(fixture.proposalName());
    assertThat(requestCount(fixture.chain().capture()))
        .isEqualTo(fixture.providerCallsAfterPlan());
  }

  @Test
  void freshReaderRejectsTamperedNativeCanonicalAdoptionBinding() throws Exception {
    NativeCanonicalPlanFixture fixture =
        prepareNativeCanonicalPlanV8("native-canonical-plan-v8-tamper");
    Object refinementConfiguration = configuredConfiguration(fixture.refinementConfigFile());
    Object openedRefinementStores = configuredStores(refinementConfiguration);
    try (AutoCloseable refinementStores = (AutoCloseable) openedRefinementStores) {
      CanonicalModuleArtifactStore outputModules =
          component(refinementStores, "outputModules", CanonicalModuleArtifactStore.class);

      InstalledModulePublication validReinstall =
          reinstallNativeAdoptionModule(
              fixture,
              outputModules,
              fixture.refinedPublication().payloads().stream()
                  .map(OntologyUseConfiguredRuntimeTest::copyPayload)
                  .toList(),
              "native-canonical-adoption-control");
      org.sourceanalysis.app.runtime.OntologyArtifactReader controlReader =
          configuredNativeAdoptionArtifactReader(
              refinementConfiguration, refinementStores, fixture.refinementRun());
      assertThat(
              CODEC.encodeCanonical(
                  reopenNativeRelationAdoptionWithFreshReader(
                      controlReader, validReinstall.reference())))
          .isEqualTo(CODEC.encodeCanonical(fixture.refinedCatalog()));

      List<CanonicalModulePayload> tamperedPayloads = new ArrayList<>();
      boolean changedBinding = false;
      for (VerifiedCanonicalPayload payload : fixture.refinedPublication().payloads()) {
        if (!OntologyCatalogPublisher.CATALOG_FILE.equals(payload.descriptor().fileName())) {
          tamperedPayloads.add(copyPayload(payload));
          continue;
        }
        ObjectNode content =
            changedNativeAdoptionProposalDigest(
                standaloneDocument(JSON.readTree(payload.canonicalUtf8().copyToByteArray())));
        changedBinding = true;
        tamperedPayloads.add(
            OntologyPublicationSupport.standalonePayload(
                outputModules,
                payload.descriptor().fileName(),
                payload.descriptor().artifactType(),
                payload.descriptor().schemaVersion(),
                content));
      }
      assertThat(changedBinding).isTrue();
      tamperedPayloads.sort(Comparator.comparing(CanonicalModulePayload::fileName));
      InstalledModulePublication tampered =
          reinstallNativeAdoptionModule(
              fixture,
              outputModules,
              tamperedPayloads,
              "native-canonical-adoption-tampered");
      ReopenedModulePublication reopenedTampered = outputModules.reopen(tampered.reference());
      ObjectNode tamperedCatalog =
          standaloneDocument(
              JSON.readTree(
                  payloadBytes(reopenedTampered, OntologyCatalogPublisher.CATALOG_FILE)));
      assertThat(tamperedCatalog.path("nativeRelationAdoption").path("proposal").path("programResolutionSha256").asText())
          .isEqualTo(changedSha256(fixture.adoption().path("proposal").path("programResolutionSha256").asText()));

      org.sourceanalysis.app.runtime.OntologyArtifactReader newReader =
          configuredNativeAdoptionArtifactReader(
              refinementConfiguration, refinementStores, fixture.refinementRun());
      assertThatThrownBy(
              () -> reopenNativeRelationAdoptionWithFreshReader(newReader, tampered.reference()))
          .isInstanceOf(RuntimeException.class);
      assertThat(requestCount(fixture.chain().capture()))
          .isEqualTo(fixture.providerCallsAfterPlan());
    }
  }

  @Test
  void copiedPolicyRegistryHandsOffExactLocalPrerequisiteAndRejectsOldPolicyDrift()
      throws Exception {
    V16ReferenceChain chain =
        executePartialV16ReferenceChain("copied-policy-registry-local-handoff", true);
    byte[] originalConfigBytes = Files.readAllBytes(chain.fixture().configFile());
    ObjectNode originalConfig = (ObjectNode) JSON.readTree(originalConfigBytes);
    Path originalPolicyPath = Path.of(originalConfig.path("policies").path("output").asText());
    byte[] originalPolicyBytes = Files.readAllBytes(originalPolicyPath);
    Path nextConfig =
        copyConfigWithOneNeutralV9Policy(
            chain.fixture().configFile(), chain.root(), "reference-policy-registry-next");
    ObjectNode nextConfigJson = (ObjectNode) JSON.readTree(Files.readString(nextConfig));
    ObjectNode originalRegistry =
        (ObjectNode)
            CODEC.parseCanonical(
                ImmutableBytes.copyOf(
                    Files.readAllBytes(Path.of(originalConfig.path("policies").path("output").asText()))));
    ObjectNode nextRegistry =
        (ObjectNode)
            CODEC.parseCanonical(
                ImmutableBytes.copyOf(
                    Files.readAllBytes(Path.of(nextConfigJson.path("policies").path("output").asText()))));
    assertThat(originalRegistry.path("artifactPolicyRegistryId"))
        .isNotEqualTo(nextRegistry.path("artifactPolicyRegistryId"));
    assertExistingPoliciesUnchanged(originalRegistry, nextRegistry);

    List<String> options =
        scopedCatalogStartOptions(
            chain.includedEntries(),
            "reference",
            List.of(chain.localRun()),
            chain.plan().referenceTaskRefs());
    int callsBeforeHandoff = requestCount(chain.capture());
    Invocation start =
        invokeScopedCatalogFreshJvm(
            nextConfig,
            chain.environment(),
            chain.frontendFrameworkHome(),
            "start",
            options.toArray(String[]::new));
    if (start.exitCode() != 0) {
      throw diagnoseCopiedPolicyStartFailure(
          "copied-policy LOCAL-to-R prerequisite handoff",
          nextConfig,
          options,
          start);
    }
    assertThat(start.exitCode()).as(start.errors()).isZero();
    String referenceRun = runId(start);
    boolean reused = start.output().contains("REUSED");
    int callsAfterHandoff;
    if (reused) {
      assertThat(start.output()).contains("lifecycleState=REUSED");
      assertThat(requestCount(chain.capture()))
          .as("an exact reused R preserves the old recorded response and starts no Provider")
          .isEqualTo(callsBeforeHandoff);
      callsAfterHandoff = callsBeforeHandoff;
    } else {
      assertThat(start.output()).contains("lifecycleState=QUEUED");
      assertThat(requestCount(chain.capture())).isEqualTo(callsBeforeHandoff);
      Invocation execution =
          invokeScopedCatalogFreshJvm(
              nextConfig,
              chain.environment(),
              chain.frontendFrameworkHome(),
              "execute-step",
              "--target",
              "ontology-catalog",
              "--run",
              referenceRun);
      assertThat(execution.exitCode()).as(execution.errors()).isZero();
      assertThat(execution.output()).contains("lifecycleState=FINISHED");
      int providerDelta = requestCount(chain.capture()) - callsBeforeHandoff;
      assertThat(providerDelta)
          .as("the actual R route either reuses its exact prior raw outcome or executes its selected tasks")
          .isIn(0, chain.plan().referenceTaskRefs().size());
      callsAfterHandoff = requestCount(chain.capture());
    }

    PersistedAnalysisRunRequest newReferenceRequest = reopenRequest(nextConfig, referenceRun);
    PersistedAnalysisRunRequest oldLocalRequest =
        reopenRequest(chain.fixture().configFile(), chain.localRun());
    assertThat(newReferenceRequest.request().selectedSourceBasis())
        .isEqualTo(oldLocalRequest.request().selectedSourceBasis());
    ObjectNode oldReferenceFrozen =
        frozenFor(
            chain.root().resolve("journal"),
            reopenRequest(chain.fixture().configFile(), chain.referenceRun()).request());
    ObjectNode newReferenceFrozen =
        frozenFor(chain.root().resolve("journal"), newReferenceRequest.request());
    assertThat(CODEC.encodeCanonical(newReferenceFrozen.path("selectedScope")))
        .isEqualTo(CODEC.encodeCanonical(oldReferenceFrozen.path("selectedScope")));
    assertThat(CODEC.encodeCanonical(newReferenceFrozen.path("orchestration").path("budget")))
        .isEqualTo(CODEC.encodeCanonical(oldReferenceFrozen.path("orchestration").path("budget")));
    assertThat(
            CODEC.encodeCanonical(
                newReferenceFrozen.path("orchestration").path("prerequisiteRuns")))
        .isEqualTo(
            CODEC.encodeCanonical(
                oldReferenceFrozen.path("orchestration").path("prerequisiteRuns")));
    ModulePublicationReference newReferenceCheckpoint = checkpointForRun(nextConfig, referenceRun);
    Object nextConfiguration = configuredConfiguration(nextConfig);
    Object openedNextStores = configuredStores(nextConfiguration);
    try (AutoCloseable stores = (AutoCloseable) openedNextStores) {
      CanonicalModuleArtifactStore routedPrerequisites =
          scopedPrerequisiteStoreForSavedRun(
              nextConfiguration,
              stores,
              AnalysisRunId.parse(referenceRun),
              newReferenceRequest.request().selectedSourceBasis());
      OntologyCheckpointReader reader =
          sourceAwareCheckpointReader(stores, nextConfig, routedPrerequisites);
      OntologyUseCheckpoint reopenedLocal =
          reader.reopenUses(
              chain.localCheckpoint(), newReferenceRequest.request().selectedSourceBasis());
      OntologyScopedCatalogCheckpoint reopenedReference =
          reader.reopenScopedCatalog(
              newReferenceCheckpoint, newReferenceRequest.request().selectedSourceBasis());
      assertThat(reopenedLocal.sourceBasis())
          .isEqualTo(reopenedReference.sourceBasis())
          .isEqualTo(oldLocalRequest.request().selectedSourceBasis());
      assertThat(reopenedLocal.publishedOutcomes())
          .extracting(OntologyUsePublishedOutcome::taskRef)
          .containsAll(chain.plan().localTaskRefs());
      assertThat(reopenedReference.prerequisiteRuns())
          .extracting(run -> run.runId().value())
          .containsExactly(chain.localRun());
      assertThat(reopenedReference.verifiedPrerequisites()).hasSize(1);
      assertThat(reopenedReference.publishedOutcomes())
          .extracting(OntologyUsePublishedOutcome::taskRef)
          .containsExactlyElementsOf(chain.plan().referenceTaskRefs());
      if (requestCount(chain.capture()) == callsBeforeHandoff) {
        assertThat(reopenedReference.publishedOutcomes())
            .allSatisfy(
                outcome ->
                    assertThat(outcome.status()).isEqualTo(OntologyUseJobOutcome.Status.REUSED));
        ObjectNode previousRun =
            publishedReferenceResultRow(
                chain, chain.referenceRun(), chain.configuredProgramResolutionTaskRef());
        assertThat(reopenedReference.publishedOutcomes())
            .filteredOn(outcome -> outcome.taskRef().equals(chain.configuredProgramResolutionTaskRef()))
            .singleElement()
            .satisfies(
                outcome -> {
                  assertThat(outcome.status()).isEqualTo(OntologyUseJobOutcome.Status.REUSED);
                  assertThat(outcome.responseFingerprint())
                      .isEqualTo(previousRun.path("outcome").path("responseFingerprint").asText());
                  assertThat(
                          CODEC.encodeCanonical(outcome.response().orElseThrow().toJson()))
                      .isEqualTo(
                          CODEC.encodeCanonical(previousRun.path("outcome").path("response")));
                  assertThat(CODEC.encodeCanonical(outcome.sourceMap()))
                      .isEqualTo(
                          CODEC.encodeCanonical(
                              publishedReferenceSourceMap(
                                  chain,
                                  chain.referenceRun(),
                                  chain.configuredProgramResolutionTaskRef())));
                });
      }
    }

    Invocation query =
        invokeFreshJvmWithTimeout(
            nextConfig,
            chain.environment(),
            chain.frontendFrameworkHome(),
            "artifact",
            "--run",
            referenceRun,
            "--key",
            "ONTOLOGY_CATALOG",
            "--max-bytes",
            "16000000");
    assertThat(query.exitCode()).as(query.errors()).isZero();
    assertThat(query.output()).contains(chain.configuredProgramResolutionTaskRef());
    assertThat(requestCount(chain.capture())).isEqualTo(callsAfterHandoff);

    int callsBeforeDrift = requestCount(chain.capture());
    Invocation drift;
    try {
      String changedRegistryId = driftHistoricalFrozenLocalPolicy(originalPolicyPath, chain);
      assertThat(changedRegistryId)
          .isNotEqualTo(originalRegistry.path("artifactPolicyRegistryId").asText());
      drift =
          invokeScopedCatalogFreshJvm(
              nextConfig,
              chain.environment(),
              chain.frontendFrameworkHome(),
              "start",
              options.toArray(String[]::new));
    } finally {
      Files.write(originalPolicyPath, originalPolicyBytes);
    }
    assertThat(drift.exitCode()).as(drift.errors()).isEqualTo(2);
    assertThat(drift.output()).isBlank();
    assertThat(drift.errors()).contains("CONFIGURATION_INVALID");
    assertThat(requestCount(chain.capture()))
        .as("old frozen policy drift is rejected before any Provider start")
        .isEqualTo(callsBeforeDrift);
    assertThat(Files.readAllBytes(chain.fixture().configFile())).containsExactly(originalConfigBytes);
    assertThat(Files.readAllBytes(originalPolicyPath)).containsExactly(originalPolicyBytes);
  }

  @Test
  void nativeReferenceCorrectionGoalReopensOriginalTargetAcrossCopiedPolicyRegistry()
      throws Exception {
    V16ReferenceChain chain =
        executePartialV16ReferenceChain("native-reference-goal-copied-policy-handoff", true);
    PersistedAnalysisRunRequest originalPersisted =
        reopenRequest(chain.fixture().configFile(), chain.referenceRun());
    String taskRef = programResolutionReferenceTaskRef(chain, originalPersisted);
    ObjectNode originalFrozen =
        frozenFor(chain.root().resolve("journal"), originalPersisted.request());
    ObjectNode goal = nativeReferenceRecordCorrectionGoal(chain, taskRef);
    Path goalFile = chain.root().resolve("native-reference-record-correction-goal.json");
    Files.write(goalFile, CODEC.encodeCanonical(goal).copyToByteArray());
    Path nextConfig =
        copyConfigWithOneNeutralV9Policy(
            chain.fixture().configFile(), chain.root(), "native-goal-policy-registry-next");
    ObjectNode newConfigJson = (ObjectNode) JSON.readTree(Files.readString(nextConfig));
    ObjectNode originalConfigJson =
        (ObjectNode) JSON.readTree(Files.readString(chain.fixture().configFile()));
    ObjectNode oldRegistry =
        (ObjectNode)
            CODEC.parseCanonical(
                ImmutableBytes.copyOf(
                    Files.readAllBytes(
                        Path.of(originalConfigJson.path("policies").path("output").asText()))));
    ObjectNode newRegistry =
        (ObjectNode)
            CODEC.parseCanonical(
                ImmutableBytes.copyOf(
                    Files.readAllBytes(
                        Path.of(newConfigJson.path("policies").path("output").asText()))));
    assertExistingPoliciesUnchanged(oldRegistry, newRegistry);
    assertThat(oldRegistry.path("artifactPolicyRegistryId"))
        .isNotEqualTo(newRegistry.path("artifactPolicyRegistryId"));

    List<String> options =
        new ArrayList<>(
            scopedCatalogStartOptions(
                chain.includedEntries(), "reference", List.of(chain.localRun()), List.of(taskRef)));
    options.addAll(List.of("--native-correction-goal", goalFile.toString()));
    int providerCallsBeforeCorrection = requestCount(chain.capture());
    Invocation start =
        invokeScopedCatalogFreshJvm(
            nextConfig,
            chain.environment(),
            chain.frontendFrameworkHome(),
            "start",
            options.toArray(String[]::new));
    if (start.exitCode() != 0) {
      throw diagnoseCopiedPolicyStartFailure(
          "copied-policy native-reference correction goal", nextConfig, options, start);
    }
    assertThat(start.exitCode()).as(start.errors()).isZero();
    assertThat(start.output()).contains("lifecycleState=QUEUED");
    assertThat(requestCount(chain.capture())).isEqualTo(providerCallsBeforeCorrection);

    String correctionRun = runId(start);
    PersistedAnalysisRunRequest correctionPersisted = reopenRequest(nextConfig, correctionRun);
    ObjectNode correctionFrozen =
        frozenFor(chain.root().resolve("journal"), correctionPersisted.request());
    ObjectNode orchestration = (ObjectNode) correctionFrozen.path("orchestration");
    assertThat(correctionFrozen.path("schemaVersion").asText())
        .isEqualTo("model-job-execution-config-v17");
    assertThat(orchestration.path("nativeReferenceRecordCorrectionGoal"))
        .isEqualTo(goal);
    assertThat(orchestration.path("nativeReferenceRecordCorrectionGoalSha256").asText())
        .isEqualTo(sha256(CODEC.encodeCanonical(goal).copyToByteArray()));
    assertThat(correctionFrozen.path("selectedScope"))
        .isEqualTo(originalFrozen.path("selectedScope"));
    assertThat(orchestration.path("prerequisiteRuns"))
        .isEqualTo(originalFrozen.path("orchestration").path("prerequisiteRuns"));
    assertThat(orchestration.path("budget"))
        .as("the copied registry does not reset the existing cohort budget")
        .isEqualTo(originalFrozen.path("orchestration").path("budget"));
    assertThat(correctionPersisted.request().selectedSourceBasis())
        .isEqualTo(originalPersisted.request().selectedSourceBasis());

    var parsedGoal =
        org.sourceanalysis.app.analysis.knowledge.OntologyNativeReferenceRecordCorrectionGoal
            .parse(goal);
    String stableIdentity = parsedGoal.derivedStableIdentity(chain.sourceKey());
    PrivateModelJobResultStore correctionStore =
        new PrivateModelJobResultStore(
            chain.root().resolve("journal"),
            AnalysisRunId.parse(correctionRun),
            "ontology-entry-pair");
    ObjectNode correctionBudget = (ObjectNode) orchestration.path("budget");
    ReadingBudgetBinding readingBudget =
        correctionStore.bindOntologyReadingBudget(
            goal.path("sourceBasisSha256").asText(),
            textValues(correctionBudget.path("completeGeneratedEntryIds")),
            correctionBudget.path("maxStarts").asInt(),
            correctionBudget.path("cohortMaxConcurrency").asInt());
    ObjectNode budgetBefore = correctionStore.ontologyReadingBudget(readingBudget);
    ObjectNode attemptsBefore = correctionStore.ontologyRefinementRecordAttemptSnapshot(stableIdentity, 3);
    assertThat(budgetBefore.path("cohortId").asText())
        .isEqualTo(correctionBudget.path("cohortId").asText());
    assertThat(attemptsBefore.path("stableIdentity").asText()).isEqualTo(stableIdentity);
    assertThat(attemptsBefore.path("usedAttempts").asInt()).isZero();

    Invocation execution =
        invokeScopedCatalogFreshJvm(
            nextConfig,
            chain.environment(),
            chain.frontendFrameworkHome(),
            "execute-step",
            "--target",
            "ontology-catalog",
            "--run",
            correctionRun);
    assertThat(execution.exitCode()).as(execution.errors()).isZero();
    assertThat(execution.output()).contains("lifecycleState=FINISHED");
    assertThat(requestCount(chain.capture()))
        .as("one selected scripted native-reference task starts once")
        .isEqualTo(providerCallsBeforeCorrection + 1);

    ObjectNode budgetAfter = correctionStore.ontologyReadingBudget(readingBudget);
    assertThat(budgetAfter.path("cohortId").asText()).isEqualTo(budgetBefore.path("cohortId").asText());
    assertThat(budgetAfter.path("reservedStarts").asInt())
        .isEqualTo(budgetBefore.path("reservedStarts").asInt() + 1);
    assertThat(budgetAfter.path("observedStarts").asInt())
        .isEqualTo(budgetBefore.path("observedStarts").asInt() + 1);
    assertThat(budgetAfter.path("inFlight").asInt()).isEqualTo(budgetBefore.path("inFlight").asInt());
    String taskKey = sha256(taskRef.getBytes(StandardCharsets.UTF_8));
    ObjectNode started = correctionStore.readOntologyStarted(taskKey).orElseThrow();
    ObjectNode privateOutcome = correctionStore.readOntologyOutcome(taskKey).orElseThrow();
    var raw = correctionStore.readOntologyRaw(taskKey).orElseThrow();
    ObjectNode attemptsAfter = correctionStore.ontologyRefinementRecordAttemptSnapshot(stableIdentity, 3);
    ObjectNode attemptOrigin =
        correctionStore.ontologyRefinementRecordAttemptOrigin(stableIdentity, 1, 3).orElseThrow();
    assertThat(started.path("taskRef").asText()).isEqualTo(taskRef);
    assertThat(attemptsAfter.path("usedAttempts").asInt()).isEqualTo(1);
    assertThat(attemptsAfter.path("occupiedRounds").toString()).isEqualTo("[1]");
    assertThat(attemptOrigin.path("runId").asText()).isEqualTo(correctionRun);
    assertThat(attemptOrigin.path("taskKey").asText()).isEqualTo(taskKey);
    assertThat(attemptOrigin.path("inputFingerprint").asText())
        .isEqualTo(started.path("fingerprint").asText());
    assertThat(privateOutcome.path("inputFingerprint").asText())
        .isEqualTo(started.path("fingerprint").asText());
    assertThat(raw.capturedUtf8()).isNotNull();
    assertThat(privateOutcome.path("responseFingerprint").asText())
        .isEqualTo(sha256(raw.capturedUtf8().copyToByteArray()));
    assertThat(raw.capturedUtf8().copyToByteArray())
        .containsExactly(
            CODEC.encodeCanonical(privateOutcome.path("response")).copyToByteArray());
    ObjectNode anchorKey = JSON.createObjectNode();
    anchorKey
        .put("domain", "ontology-native-record-anchor-key-v1")
        .put("sourceBasisSha256", goal.path("sourceBasisSha256").asText())
        .put("taskRef", parsedGoal.originalRecord().taskRef())
        .put("category", parsedGoal.originalRecord().category())
        .put("path", parsedGoal.originalRecord().path());
    String anchorFileKey = sha256(CODEC.encodeCanonical(anchorKey).copyToByteArray());
    Path anchorFile =
        chain.root()
            .resolve("journal")
            .resolve("ontology-native-record-anchors-v1")
            .resolve(anchorFileKey + ".json");
    assertThat(Files.isRegularFile(anchorFile)).isTrue();
    JsonNode anchor = JSON.readTree(Files.readAllBytes(anchorFile));
    assertThat(anchor.path("stableIdentity").asText()).isEqualTo(stableIdentity);
    assertThat(anchor.path("originalSourceReceiptSha256").asText())
        .isEqualTo(chain.referenceCheckpoint().moduleReceiptSha256().value());

    ModulePublicationReference checkpoint = checkpointForRun(nextConfig, correctionRun);
    Object nextConfiguration = configuredConfiguration(nextConfig);
    Object openedNextStores = configuredStores(nextConfiguration);
    ObjectNode expectedProgramResolution;
    try (AutoCloseable stores = (AutoCloseable) openedNextStores) {
      CanonicalModuleArtifactStore routedPrerequisites =
          scopedPrerequisiteStoreForSavedRun(
              nextConfiguration,
              stores,
              AnalysisRunId.parse(correctionRun),
              correctionPersisted.request().selectedSourceBasis());
      OntologyCheckpointReader freshReader =
          sourceAwareCheckpointReader(stores, nextConfig, routedPrerequisites);
      OntologyUseCheckpoint reopenedLocal =
          freshReader.reopenUses(
              chain.localCheckpoint(), correctionPersisted.request().selectedSourceBasis());
      OntologyScopedCatalogCheckpoint reopenedReference =
          freshReader.reopenScopedCatalog(checkpoint, correctionPersisted.request().selectedSourceBasis());
      assertThat(reopenedLocal.sourceBasis()).isEqualTo(reopenedReference.sourceBasis());
      assertThat(reopenedReference.prerequisiteRuns())
          .extracting(run -> run.runId().value())
          .containsExactly(chain.localRun());
      assertThat(reopenedReference.publishedOutcomes())
          .extracting(OntologyUsePublishedOutcome::taskRef)
          .containsExactly(taskRef);
      assertThat(reopenedReference.publishedOutcomes().get(0).status())
          .isEqualTo(OntologyUseJobOutcome.Status.SUCCEEDED);
      assertThat(reopenedReference.publishedOutcomes().get(0).responseFingerprint())
          .isEqualTo(privateOutcome.path("responseFingerprint").asText());
      assertThat(
              CODEC.encodeCanonical(
                  reopenedReference.publishedOutcomes().get(0).response().orElseThrow().toJson()))
          .isEqualTo(CODEC.encodeCanonical(privateOutcome.path("response")));
      OntologyUsePublishedOutcome reopenedOutcome =
          reopenedReference.publishedOutcomes().get(0);
      expectedProgramResolution =
          org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUseResponse
              .resolveReferenceV3(
                  reopenedOutcome.response().orElseThrow(), reopenedOutcome.sourceMap())
              .toJson();
    }

    Invocation taskQuery =
        invokeFreshJvmWithTimeout(
            nextConfig,
            chain.environment(),
            chain.frontendFrameworkHome(),
            "artifact",
            "--run",
            correctionRun,
            "--key",
            "ONTOLOGY_TASK_RESULT",
            "--task-ref",
            taskRef,
            "--max-bytes",
            "16000000");
    assertThat(taskQuery.exitCode()).as(taskQuery.errors()).isZero();
    JsonNode queried = commandResult(taskQuery);
    assertThat(queried.path("actualInputFingerprint").asText())
        .isEqualTo(started.path("fingerprint").asText());
    assertThat(queried.path("programResolution")).isEqualTo(expectedProgramResolution);
    Invocation html =
        invokeFreshJvmWithTimeout(
            nextConfig,
            chain.environment(),
            chain.frontendFrameworkHome(),
            "artifact",
            "--run",
            correctionRun,
            "--key",
            "ONTOLOGY_VIEW_HTML",
            "--max-bytes",
            "16000000");
    assertThat(html.exitCode()).as(html.errors()).isZero();
    assertThat(html.output()).startsWith("<!doctype html>");
    assertThat(requestCount(chain.capture())).isEqualTo(providerCallsBeforeCorrection + 1);
  }

  private NativeCanonicalPlanFixture prepareNativeCanonicalPlanV8(String directoryName)
      throws Exception {
    V16ReferenceChain chain = executePartialV16ReferenceChain(directoryName, true);
    String taskRef = chain.configuredProgramResolutionTaskRef();
    PersistedAnalysisRunRequest basePersisted =
        reopenRequest(chain.fixture().configFile(), chain.referenceRun());
    ObjectNode baseFrozen =
        frozenFor(chain.root().resolve("journal"), basePersisted.request());
    ObjectNode baseRow = publishedReferenceResultRow(chain, chain.referenceRun(), taskRef);
    assertPublishedV3ReferenceOutcome(baseRow, taskRef);
    ObjectNode targetRaw = (ObjectNode) baseRow.path("outcome").path("response").deepCopy();
    String proposalName = "Native plan-v8 proposal relation";
    chain.environment().put(R3_GENERAL_LINK_BINDING_NAME_ENV, proposalName);
    int providerCallsBeforeProposal = requestCount(chain.capture());
    List<String> proposalOptions =
        scopedCatalogStartOptions(
            chain.includedEntries(),
            "reference",
            List.of(chain.localRun()),
            chain.plan().referenceTaskRefs());
    Invocation proposalStart = startScopedCatalog(chain, proposalOptions);
    assertThat(proposalStart.exitCode()).as(proposalStart.errors()).isZero();
    assertThat(proposalStart.output()).contains("lifecycleState=QUEUED");
    assertThat(requestCount(chain.capture())).isEqualTo(providerCallsBeforeProposal);
    String proposalRun = runId(proposalStart);
    Invocation proposalExecution =
        invokeScopedCatalogFreshJvm(
            chain.fixture().configFile(),
            chain.environment(),
            chain.frontendFrameworkHome(),
            "execute-step",
            "--target",
            "ontology-catalog",
            "--run",
            proposalRun);
    assertThat(proposalExecution.exitCode()).as(proposalExecution.errors()).isZero();
    assertThat(proposalExecution.output()).contains("lifecycleState=FINISHED");
    assertThat(requestCount(chain.capture()))
        .isEqualTo(providerCallsBeforeProposal + chain.plan().referenceTaskRefs().size());
    PersistedAnalysisRunRequest proposalPersisted =
        reopenRequest(chain.fixture().configFile(), proposalRun);
    ObjectNode proposalFrozen =
        frozenFor(chain.root().resolve("journal"), proposalPersisted.request());
    assertThat(proposalPersisted.request().selectedSourceBasis())
        .isEqualTo(basePersisted.request().selectedSourceBasis());
    assertThat(proposalFrozen.path("selectedScope")).isEqualTo(baseFrozen.path("selectedScope"));
    assertThat(
            CODEC.encodeCanonical(proposalFrozen.path("useExecution").path("useManifest")))
        .isEqualTo(
            CODEC.encodeCanonical(baseFrozen.path("useExecution").path("useManifest")));
    assertThat(proposalFrozen.path("orchestration").path("identity").path("scopeReceiptSha256"))
        .isEqualTo(baseFrozen.path("orchestration").path("identity").path("scopeReceiptSha256"));
    assertThat(proposalFrozen.path("orchestration").path("prerequisiteRuns"))
        .isEqualTo(baseFrozen.path("orchestration").path("prerequisiteRuns"));
    ModulePublicationReference proposalCheckpoint =
        checkpointForRun(chain.fixture().configFile(), proposalRun);
    ObjectNode proposalRow = publishedReferenceResultRow(chain, proposalRun, taskRef);
    assertPublishedV3ReferenceOutcome(proposalRow, taskRef);
    ObjectNode proposalRaw = (ObjectNode) proposalRow.path("outcome").path("response").deepCopy();
    String relationPath = firstRelationPath(baseRow);
    assertThat(firstRelationPath(proposalRow)).isEqualTo(relationPath);
    assertThat(proposalRaw.at(relationPath).path("businessName").asText())
        .isEqualTo(proposalName);
    assertThat(proposalRaw.at(relationPath)).isNotEqualTo(targetRaw.at(relationPath));
    assertThat(proposalRow.path("outcome").path("responseFingerprint"))
        .isNotEqualTo(baseRow.path("outcome").path("responseFingerprint"));

    ObjectNode config =
        (ObjectNode) JSON.readTree(Files.readString(chain.fixture().configFile()));
    Path currentPolicy = Path.of(config.path("policies").path("output").asText()).toRealPath();
    Path refinementPolicy = chain.root().resolve("native-canonical-refinement-output-policy.json");
    Files.write(refinementPolicy, Files.readAllBytes(currentPolicy));
    ObjectNode refinementConfig = config.deepCopy();
    refinementConfig.with("policies").put("output", refinementPolicy.toAbsolutePath().toString());
    Path refinementConfigFile = chain.root().resolve("native-canonical-refinement-config.json");
    Files.write(refinementConfigFile, CODEC.encodeCanonical(refinementConfig).copyToByteArray());
    addScopedV4OutputPolicies(
        refinementConfigFile,
        new ScopedV4Policy(
            "REPOSITORY_KNOWLEDGE_ONTOLOGY_CATALOG",
            "ontology-native-relation-adoption-catalog-v1",
            "ontology-native-adoption-catalog",
            "application/json",
            "STANDALONE_JSON"),
        new ScopedV4Policy(
            "REPOSITORY_KNOWLEDGE_ONTOLOGY_COVERAGE",
            "ontology-native-relation-adoption-coverage-v1",
            "ontology-native-adoption-coverage",
            "application/json",
            "STANDALONE_JSON"),
        new ScopedV4Policy(
            "REPOSITORY_KNOWLEDGE_ONTOLOGY_REFINEMENT",
            "ontology-native-relation-adoption-log-v1",
            "ontology-native-adoption-log",
            "application/x-ndjson",
            "CANONICAL_JSONL"),
        new ScopedV4Policy(
            "REPOSITORY_KNOWLEDGE_ONTOLOGY_SOURCE_MAP",
            "ontology-native-relation-adoption-source-map-v1",
            "ontology-native-adoption-source-map",
            "application/x-ndjson",
            "CANONICAL_JSONL"),
        new ScopedV4Policy(
            "REPOSITORY_KNOWLEDGE_ONTOLOGY_ADMISSION",
            "ontology-native-relation-adoption-admission-v1",
            "ontology-native-adoption-admission",
            "application/json",
            "STANDALONE_JSON"));
    assertNativeAdoptionOutputPoliciesResolve(refinementConfigFile);

    List<String> scopedTaskRefs =
        textValues(baseFrozen.path("selectedScope").path("taskRefs")).stream().sorted().toList();
    String scopeFingerprint = taskRefsSha256(scopedTaskRefs);
    OntologyRefinementInput.Scope scope =
        new OntologyRefinementInput.Scope(scopeFingerprint, scopedTaskRefs);
    String planId = "native-canonical-relation-adoption-v8";
    OntologyRefinementInput.Budget budget = new OntologyRefinementInput.Budget(planId, 1, 1, 0);
    OntologyScopedCatalogCheckpoint verifiedBase =
        verifyScopedReferenceCheckpoint(
            chain.fixture().configFile(), chain.referenceRun(), chain.referenceCheckpoint());
    OntologyRefinementInput input =
        OntologyRefinementInput.readScopedCatalog(verifiedBase, scope, budget);
    OntologyRefinementInput.EffectiveCatalog baseEffective =
        OntologyRefinementOverlay.apply(input, List.of());
    ObjectNode publishedView =
        org.sourceanalysis.app.analysis.knowledge.OntologyFreshCandidateView.projectPublishedCatalog(
            verifiedBase);
    JsonNode oldResponse = baseRow.path("outcome").path("response");
    String oldResponseDigest = sha256(CODEC.encodeCanonical(oldResponse).copyToByteArray());
    ObjectNode canonicalCandidate =
        input.canonicalCandidateMenu(List.of(taskRef)).stream()
            .filter(candidate -> "links".equals(candidate.path("category").asText()))
            .filter(candidate ->
                taskRef.equals(candidate.path("sourceFacets").path(0).path("taskRef").asText())
                    && relationPath.equals(candidate.path("sourceFacets").path(0).path("path").asText())
                    && oldResponseDigest.equals(
                        candidate.path("sourceFacets").path(0).path("responseFingerprint").asText()))
            .findFirst()
            .orElseThrow(() -> new AssertionError("the actual R3 canonical relation is not in the menu"));
    String effectiveKey = canonicalCandidate.path("key").asText();
    JsonNode publishedBefore =
        rowsByKey(publishedView.path("effectiveCatalog").path("relations")).get(effectiveKey);
    assertThat(publishedBefore)
        .as(
            "the exact canonical key from the actual R3 raw outcome and programResolution must be "
                + "present in the independently projected verified publication")
        .isNotNull();
    ObjectNode baseView =
        org.sourceanalysis.app.analysis.knowledge.OntologyFreshCandidateView.project(
            input, baseEffective);
    JsonNode before =
        rowsByKey(baseView.path("effectiveCatalog").path("relations")).get(effectiveKey);
    assertThat(before)
        .as(
            "scoped refinement canonical handoff lost the exact verified R3 relation: the raw "
                + "canonical record remains in OntologyRefinementInput, but its programResolution "
                + "endpoints are absent from the closed input projection")
        .isNotNull();
    String beforeSha256 = sha256(CODEC.encodeCanonical(before).copyToByteArray());

    ObjectNode adoption = JSON.createObjectNode();
    adoption.put("schemaVersion", "ontology-native-canonical-relation-adoption-v1");
    adoption.put("decisionId", "native-canonical-relation-adoption-test");
    adoption.put("decision", "ACCEPTED");
    adoption.put("author", "fixture-reviewer");
    adoption.put("reason", "Accept the separate actual R3 proposal for the same relation.");
    adoption.put("sourceBasisSha256", baseFrozen.path("orchestration").path("budget").path("sourceBasisSha256").asText());
    adoption.put("scopeReceiptSha256", baseFrozen.path("orchestration").path("identity").path("scopeReceiptSha256").asText());
    adoption.set("baseCheckpoint", moduleReferenceJson(chain.referenceCheckpoint()));
    adoption.set("proposalCheckpoint", moduleReferenceJson(proposalCheckpoint));
    adoption.putNull("retainedParentCheckpoint");
    adoption
        .putObject("target")
        .put("originKind", "CANONICAL_RECORD")
        .put("taskRef", taskRef)
        .put("category", "relations")
        .put("path", relationPath)
        .put("responseFingerprint", baseRow.path("outcome").path("responseFingerprint").asText())
        .put("canonicalResponseSha256", oldResponseDigest)
        .put("effectiveKey", effectiveKey)
        .put("beforeSha256", beforeSha256);
    ObjectNode proposal = adoption.putObject("proposal");
    proposal
        .put("kind", "NATIVE_REFERENCE_V3")
        .put("taskRef", taskRef)
        .put("responseFingerprint", proposalRow.path("outcome").path("responseFingerprint").asText())
        .put("canonicalResponseSha256", sha256(CODEC.encodeCanonical(proposalRaw).copyToByteArray()))
        .put("inputFingerprint", proposalRow.path("actualInputFingerprint").asText())
        .put("sourceMapSha256", proposalRow.path("sourceMapSha256").asText())
        .put("recordPath", relationPath)
        .put("programResolutionSha256", proposalRow.path("programResolutionSha256").asText());
    String unitKey = proposalRaw.at(relationPath).path("evidence").path(0).path("unitKey").asText();
    assertThat(unitKey).isNotBlank();
    adoption.putArray("allowedFacets").add("NAME");
    adoption
        .putArray("witnesses")
        .addObject()
        .put("proposalEvidencePointer", relationPath + "/evidence/0")
        .put("unitKey", unitKey);
    Path adoptionFile = chain.root().resolve("native-canonical-relation-adoption-v1.json");
    ImmutableBytes adoptionBytes = CODEC.encodeCanonical(adoption);
    Files.write(adoptionFile, adoptionBytes.copyToByteArray());

    ObjectNode plan = JSON.createObjectNode();
    plan.put("schemaVersion", "ontology-refinement-plan-v8");
    plan.put("planId", planId);
    plan.set("baseCatalogCheckpoint", moduleReferenceJson(chain.referenceCheckpoint()));
    plan.putObject("scope").put("fingerprint", scopeFingerprint).set("taskRefs", JSON.valueToTree(scopedTaskRefs));
    plan.putObject("budget").put("maxStarts", 1).put("maxConcurrency", 1);
    plan.putNull("privateImport");
    plan.putNull("historicalReplay");
    plan.putNull("reviewedSupplement");
    plan.putNull("recordCorrectionPolicy");
    plan.putNull("businessViewRecipe");
    plan.putArray("tasks");
    plan.putObject("nativeRelationAdoption")
        .put("path", adoptionFile.toAbsolutePath().toString())
        .put("sha256", sha256(adoptionBytes.copyToByteArray()));
    assertThat(fieldNames(plan))
        .containsExactlyInAnyOrder(
            "schemaVersion", "planId", "baseCatalogCheckpoint", "scope", "budget",
            "privateImport", "historicalReplay", "reviewedSupplement", "recordCorrectionPolicy",
            "businessViewRecipe", "tasks", "nativeRelationAdoption");
    Path planFile = chain.root().resolve("native-canonical-relation-plan-v8.json");
    Files.write(planFile, CODEC.encodeCanonical(plan).copyToByteArray());
    int providerCallsBeforePlan = requestCount(chain.capture());
    Invocation refinementStart =
        invokeScopedCatalogFreshJvm(
            refinementConfigFile,
            chain.environment(),
            chain.frontendFrameworkHome(),
            "start",
            "--target",
            "ontology-refinement",
            "--refinement-plan",
            planFile.toString());
    if (refinementStart.exitCode() != 0) {
      throw diagnoseNativePlanV8StartFailure(
          refinementConfigFile, planFile, refinementStart);
    }
    assertThat(refinementStart.exitCode()).as(refinementStart.errors()).isZero();
    assertThat(refinementStart.output()).contains("lifecycleState=QUEUED");
    String refinementRun = runId(refinementStart);
    assertThat(requestCount(chain.capture()))
        .as("plan-v8 start only freezes the reviewed R3 adoption")
        .isEqualTo(providerCallsBeforePlan);
    PersistedAnalysisRunRequest persistedRefinement =
        reopenRequest(refinementConfigFile, refinementRun);
    ObjectNode frozenRefinement =
        frozenFor(chain.root().resolve("journal"), persistedRefinement.request());
    assertThat(frozenRefinement.path("schemaVersion").asText())
        .isEqualTo("model-job-execution-config-v17");
    assertThat(frozenRefinement.path("refinementExecution").path("plan"))
        .isEqualTo(plan);
    assertThat(frozenRefinement.path("refinementExecution").path("planSha256").asText())
        .isEqualTo(sha256(CODEC.encodeCanonical(plan).copyToByteArray()));
    Invocation refinementExecution =
        invokeScopedCatalogFreshJvm(
            refinementConfigFile,
            chain.environment(),
            chain.frontendFrameworkHome(),
            "execute-step",
            "--target",
            "ontology-refinement",
            "--run",
            refinementRun,
            "--refinement-plan",
            planFile.toString());
    assertThat(refinementExecution.exitCode()).as(refinementExecution.errors()).isZero();
    assertThat(refinementExecution.output()).contains("lifecycleState=FINISHED");
    assertThat(requestCount(chain.capture()))
        .as("empty-task plan-v8 execution performs no Provider call")
        .isEqualTo(providerCallsBeforePlan);
    ModulePublicationReference refinedCheckpoint =
        checkpointForRun(refinementConfigFile, refinementRun);
    Object openedStores = configuredStores(configuredConfiguration(refinementConfigFile));
    ReopenedModulePublication refinedPublication;
    ObjectNode refinedCatalog;
    try (AutoCloseable stores = (AutoCloseable) openedStores) {
      CanonicalModuleArtifactStore modules =
          component(stores, "outputModules", CanonicalModuleArtifactStore.class);
      refinedPublication = modules.reopen(refinedCheckpoint);
      refinedCatalog =
          standaloneDocument(
              JSON.readTree(payloadBytes(refinedPublication, OntologyCatalogPublisher.CATALOG_FILE)));
    }
    return new NativeCanonicalPlanFixture(
        chain,
        refinementConfigFile,
        refinementRun,
        planFile,
        plan,
        adoption,
        proposalName,
        taskRef,
        effectiveKey,
        input,
        baseEffective,
        baseView,
        refinedCheckpoint,
        refinedPublication,
        refinedCatalog,
        providerCallsBeforePlan,
        requestCount(chain.capture()));
  }

  private static void assertSingleNativeCanonicalRelationReplacement(
      JsonNode beforeView, JsonNode afterView, String targetKey, String expectedName) {
    Map<String, JsonNode> before = rowsByKey(beforeView.path("effectiveCatalog").path("relations"));
    Map<String, JsonNode> after = rowsByKey(afterView.path("effectiveCatalog").path("relations"));
    assertThat(after.keySet()).containsExactlyInAnyOrderElementsOf(before.keySet());
    List<String> changed =
        before.keySet()
            .stream()
            .filter(
                key ->
                    !CODEC.encodeCanonical(before.get(key))
                        .equals(CODEC.encodeCanonical(after.get(key))))
            .toList();
    assertThat(changed).containsExactly(targetKey);
    assertThat(after.get(targetKey).path("businessName").asText()).isEqualTo(expectedName);
    assertThat(after.get(targetKey).path("name").asText()).isEqualTo(expectedName);
  }

  private static Map<String, JsonNode> rowsByKey(JsonNode rows) {
    Map<String, JsonNode> result = new java.util.LinkedHashMap<>();
    for (JsonNode row : rows) {
      assertThat(result.putIfAbsent(row.path("key").asText(), row)).isNull();
    }
    return result;
  }

  private static String firstRelationPath(JsonNode resultRow) {
    var relations = resultRow.path("programResolution").path("relations").fieldNames();
    if (!relations.hasNext()) throw new AssertionError("R3 relation task has no program resolution");
    return relations.next();
  }

  private static String taskRefsSha256(List<String> taskRefs) {
    ArrayNode canonical = JSON.createArrayNode();
    taskRefs.stream().sorted().forEach(canonical::add);
    return sha256(CODEC.encodeCanonical(canonical).copyToByteArray());
  }

  private static Path copyConfigWithOneNeutralV9Policy(
      Path sourceConfig, Path root, String basename) throws IOException {
    ObjectNode config = (ObjectNode) JSON.readTree(Files.readString(sourceConfig));
    Path sourceRegistry = Path.of(config.path("policies").path("output").asText()).toRealPath();
    Path copiedRegistry = root.resolve(basename + "-output-policy.json");
    Files.write(copiedRegistry, Files.readAllBytes(sourceRegistry));
    config.with("policies").put("output", copiedRegistry.toAbsolutePath().toString());
    Path copiedConfig = root.resolve(basename + "-config.json");
    Files.write(copiedConfig, CODEC.encodeCanonical(config).copyToByteArray());
    addScopedV4OutputPolicies(
        copiedConfig,
        new ScopedV4Policy(
            "REPOSITORY_KNOWLEDGE_ONTOLOGY_PAIR_RESULTS",
            "ontology-use-neutral-policy-handoff-v9",
            "ontology-pair-results-handoff",
            "application/x-ndjson",
            "CANONICAL_JSONL"));
    CanonicalArtifactPolicyRegistry loadedRegistry =
        CanonicalArtifactPolicyRegistry.load(
            ImmutableBytes.copyOf(Files.readAllBytes(copiedRegistry)), CODEC);
    assertThat(
            loadedRegistry.resolve(
                new ArtifactPolicyKey(
                    "REPOSITORY_KNOWLEDGE_ONTOLOGY_PAIR_RESULTS",
                    "ontology-use-neutral-policy-handoff-v9")))
        .isNotNull();
    return copiedConfig;
  }

  private static void assertExistingPoliciesUnchanged(
      ObjectNode originalRegistry, ObjectNode copiedRegistry) {
    ArrayNode originalPolicies = (ArrayNode) originalRegistry.path("policies");
    ArrayNode copiedPolicies = (ArrayNode) copiedRegistry.path("policies");
    assertThat(copiedPolicies).hasSize(originalPolicies.size() + 1);
    for (JsonNode original : originalPolicies) {
      JsonNode copied =
          StreamSupport.stream(copiedPolicies.spliterator(), false)
              .filter(
                  candidate ->
                      original.path("artifactType").equals(candidate.path("artifactType"))
                          && original.path("schemaVersion").equals(candidate.path("schemaVersion")))
              .findFirst()
              .orElseThrow(() -> new AssertionError("copied output policy is missing an old key"));
      assertThat(CODEC.encodeCanonical(copied)).isEqualTo(CODEC.encodeCanonical(original));
    }
  }

  private String driftHistoricalFrozenLocalPolicy(
      Path historicalRegistryPath, V16ReferenceChain chain) throws Exception {
    ObjectNode registry =
        (ObjectNode)
            CODEC.parseCanonical(
                ImmutableBytes.copyOf(Files.readAllBytes(historicalRegistryPath)));
    String oldLocalArtifactType;
    String oldLocalSchema;
    Object openedOldStores = configuredStores(configuredConfiguration(chain.fixture().configFile()));
    try (AutoCloseable stores = (AutoCloseable) openedOldStores) {
      ReopenedModulePublication oldLocal =
          component(stores, "outputModules", CanonicalModuleArtifactStore.class)
              .reopen(chain.localCheckpoint());
      VerifiedCanonicalPayload localPayload =
          oldLocal.payloads().stream()
              .findFirst()
              .orElseThrow(() -> new AssertionError("old LOCAL publication has no payload"));
      oldLocalArtifactType = localPayload.descriptor().artifactType();
      oldLocalSchema = localPayload.descriptor().schemaVersion();
    }
    ObjectNode unsigned = registry.deepCopy();
    unsigned.remove("artifactPolicyRegistryId");
    boolean changed = false;
    for (JsonNode candidate : unsigned.path("policies")) {
      if (oldLocalArtifactType.equals(candidate.path("artifactType").asText())
          && oldLocalSchema.equals(candidate.path("schemaVersion").asText())) {
        ((ObjectNode) candidate).put("artifactIdPrefix", "drift-ontology-policy");
        changed = true;
        break;
      }
    }
    assertThat(changed).isTrue();
    ObjectNode changedUnsigned = unsigned.deepCopy();
    changedUnsigned.remove("artifactPolicyRegistryId");
    unsigned.put(
        "artifactPolicyRegistryId",
        "artifact-policy-registry:"
            + OntologyT10CanonicalStoreContractTest.digest(
                OntologyT10CanonicalStoreContractTest.concat(
                    OntologyT10CanonicalStoreContractTest.frame(
                        "canonical-artifact-policy-registry-id-v2"),
                    OntologyT10CanonicalStoreContractTest.frame(
                        CODEC.encodeCanonical(changedUnsigned).copyToByteArray()))));
    Files.write(historicalRegistryPath, CODEC.encodeCanonical(unsigned).copyToByteArray());
    return unsigned.path("artifactPolicyRegistryId").asText();
  }

  private static ModulePublicationReference checkpointForRun(Path configFile, String runId)
      throws Exception {
    Object openedStores = configuredStores(configuredConfiguration(configFile));
    try (AutoCloseable stores = (AutoCloseable) openedStores) {
      RunStoreHandle store = component(stores, "store", RunStoreHandle.class);
      return RunStoreBootstrap.reopenAnalysisRunOutput(store, AnalysisRunId.parse(runId))
          .orElseThrow()
          .ontologyOutput()
          .catalogCheckpoint();
    }
  }

  private static ObjectNode publishedReferenceResultRow(
      V16ReferenceChain chain, String runId, String taskRef) throws Exception {
    ModulePublicationReference checkpoint = checkpointForRun(chain.fixture().configFile(), runId);
    Object openedStores = configuredStores(configuredConfiguration(chain.fixture().configFile()));
    try (AutoCloseable stores = (AutoCloseable) openedStores) {
      CanonicalModuleArtifactStore modules =
          component(stores, "outputModules", CanonicalModuleArtifactStore.class);
      return (ObjectNode)
          jsonlRecords(modules.reopen(checkpoint), OntologyCatalogPublisher.PAIR_RESULTS_FILE)
              .stream()
              .filter(row -> taskRef.equals(row.path("outcome").path("taskRef").asText()))
              .findFirst()
              .orElseThrow();
    }
  }

  private static ObjectNode publishedReferenceSourceMap(
      V16ReferenceChain chain, String runId, String taskRef) throws Exception {
    ModulePublicationReference checkpoint = checkpointForRun(chain.fixture().configFile(), runId);
    Object openedStores = configuredStores(configuredConfiguration(chain.fixture().configFile()));
    try (AutoCloseable stores = (AutoCloseable) openedStores) {
      CanonicalModuleArtifactStore modules =
          component(stores, "outputModules", CanonicalModuleArtifactStore.class);
      return (ObjectNode)
          jsonlRecords(modules.reopen(checkpoint), OntologyCatalogPublisher.SOURCE_MAP_FILE)
              .stream()
              .filter(
                  row ->
                      ("canonical-outcome:" + taskRef).equals(row.path("ref").asText()))
              .map(row -> row.path("value"))
              .findFirst()
              .orElseThrow(() -> new AssertionError("missing actual R3 source map for " + taskRef));
    }
  }

  private static OntologyScopedCatalogCheckpoint verifyScopedReferenceCheckpoint(
      Path configFile, String runId, ModulePublicationReference checkpoint) throws Exception {
    PersistedAnalysisRunRequest persisted = reopenRequest(configFile, runId);
    Object openedStores = configuredStores(configuredConfiguration(configFile));
    try (AutoCloseable stores = (AutoCloseable) openedStores) {
      return sourceAwareCheckpointReader(stores, configFile)
          .reopenScopedCatalog(checkpoint, persisted.request().selectedSourceBasis());
    }
  }

  private static ObjectNode changedNativeAdoptionProposalDigest(ObjectNode catalog) {
    ObjectNode proposal = (ObjectNode) catalog.path("nativeRelationAdoption").path("proposal");
    String digest = proposal.path("programResolutionSha256").asText();
    assertThat(digest).matches("[0-9a-f]{64}");
    proposal.put("programResolutionSha256", changedSha256(digest));
    return catalog;
  }

  private static ObjectNode reopenNativeRelationAdoptionWithFreshReader(
      Object reader, ModulePublicationReference checkpoint) throws Exception {
    java.lang.reflect.Method method;
    try {
      method =
          reader
              .getClass()
              .getMethod("reopenNativeRelationAdoption", ModulePublicationReference.class);
    } catch (NoSuchMethodException missingApi) {
      throw new AssertionError(
          "missing API OntologyArtifactReader.reopenNativeRelationAdoption(ModulePublicationReference)",
          missingApi);
    }
    try {
      Object reopened = method.invoke(reader, checkpoint);
      if (!(reopened instanceof ObjectNode object)) {
        throw new AssertionError("native relation adoption Reader must return its recomputed wrapper");
      }
      return object;
    } catch (java.lang.reflect.InvocationTargetException invocationFailure) {
      Throwable cause = invocationFailure.getCause();
      if (cause instanceof Exception exception) throw exception;
      if (cause instanceof Error error) throw error;
      throw new AssertionError("native relation adoption Reader failed", cause);
    }
  }

  private static String changedSha256(String digest) {
    return (digest.charAt(0) == '0' ? "1" : "0") + digest.substring(1);
  }

  private InstalledModulePublication reinstallNativeAdoptionModule(
      NativeCanonicalPlanFixture fixture,
      CanonicalModuleArtifactStore modules,
      List<CanonicalModulePayload> payloads,
      String label) {
    ModuleReceipt original = fixture.refinedPublication().receipt();
    AnalysisRunId newRun =
        AnalysisRunId.parse(
            "analysis-run:"
                + sha256(
                    (label + ":" + fixture.refinementRun()).getBytes(StandardCharsets.UTF_8)));
    return modules.install(
        new ModuleInstallRequest(
            new AnalysisStepModuleAddress(
                newRun,
                AnalysisStepKey.REPOSITORY_KNOWLEDGE,
                6,
                "ontology-catalog-publisher"),
            original.moduleVersion(),
            original.upstreamArtifacts(),
            original.controls(),
            original.status(),
            original.gapRefs(),
            payloads));
  }

  private static org.sourceanalysis.app.runtime.OntologyArtifactReader
      configuredNativeAdoptionArtifactReader(
          Object configuration, Object openedStores, String runId) throws Exception {
    Method factory =
        configuredRuntimeType()
            .getDeclaredMethod(
                "nativeAdoptionArtifactReader",
                configuration.getClass(),
                openedStores.getClass(),
                AnalysisRunId.class);
    return (org.sourceanalysis.app.runtime.OntologyArtifactReader)
        invokeReflective(
            factory,
            null,
            configuration,
            openedStores,
            AnalysisRunId.parse(runId));
  }

  private record NativeCanonicalPlanFixture(
      V16ReferenceChain chain,
      Path refinementConfigFile,
      String refinementRun,
      Path planFile,
      ObjectNode plan,
      ObjectNode adoption,
      String proposalName,
      String taskRef,
      String effectiveKey,
      OntologyRefinementInput input,
      OntologyRefinementInput.EffectiveCatalog baseEffective,
      ObjectNode baseView,
      ModulePublicationReference refinedCheckpoint,
      ReopenedModulePublication refinedPublication,
      ObjectNode refinedCatalog,
      int providerCallsBeforePlan,
      int providerCallsAfterPlan) {}

  @Test
  void programLocatedExistingClaimPublishesAndReopensWithoutAdoptingBusinessValues() throws Exception {
    runExistingClaimPublication(false);
  }

  @Test
  void programMaterialMenuPublishesAndReopensWithoutAdoptingBusinessValues() throws Exception {
    runExistingClaimPublication(true);
  }

  private void runExistingClaimPublication(boolean programMaterialMenu) throws Exception {
    temporaryDirectory = Files.createDirectories(Path.of("target", "program-located-existing-claim-acceptance", java.util.UUID.randomUUID().toString()).toAbsolutePath());
    V16ReferenceChain chain = executePartialV16ReferenceChain("formal", true, null, true);
    Path configFile = chain.fixture().configFile();
    ObjectNode config = (ObjectNode) JSON.readTree(Files.readAllBytes(configFile));
    ObjectNode originalOntology = ((ObjectNode) config.path("ontology")).deepCopy();
    config.put("schemaVersion", "ontology-reading-from-technical-materials");
    ObjectNode nativeOntology = config.putObject("ontology");
    nativeOntology.put("materialRunId", reopenRequest(configFile, chain.localRun()).request().ontologyInputs().evidenceInput().step05Reference().address().runId().value());
    nativeOntology.set("profile", originalOntology.path("profile"));
    ((ObjectNode) config.at("/modelJobs/provider")).put("model", "gpt-5.6-luna").put("reasoningEffort", "low");
    ((ObjectNode) config.path("policies")).put("output", Path.of("src/main/resources/org/sourceanalysis/app/artifact/policies/ontology-issue-guided-native-review.json").toAbsolutePath().toString());
    Files.write(configFile, CODEC.encodeCanonical(config).copyToByteArray());
    var environment = new java.util.HashMap<>(chain.environment()); environment.put("JAVA_TOOL_OPTIONS", "-Xmx768m");
    String localTask = chain.plan().localTaskRefs().get(0);
    var localJournal = new org.sourceanalysis.app.runtime.modeljob.PrivateModelJobResultStore(chain.root().resolve("journal"), AnalysisRunId.parse(chain.localRun()), "ontology-single-entry");
    var local = org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUseJobOutcome.fromJson(localJournal.readOntologyOutcome(sha256(localTask.getBytes(java.nio.charset.StandardCharsets.UTF_8))).orElseThrow());
    var definitions = org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUsePrerequisites.completeRecordDirectory(localTask, local.kind(), local.response().orElseThrow().toJson())
        .stream().filter(ref -> "entities".equals(ref.category())).limit(2).toList();
    assertThat(definitions).hasSize(2);
    java.util.List<String> targets = new java.util.ArrayList<>();
    for (var definition : definitions) {
      ObjectNode identity = JSON.createObjectNode(); identity.set("checkpoint", OntologyPublicationSupport.metadataNode(chain.localCheckpoint()));
      identity.set("nativeRef", definition.toJson()); identity.put("responseFingerprint", local.responseFingerprint());
      targets.add("native-record:" + sha256(CODEC.encodeCanonical(identity).copyToByteArray()));
    }
    ObjectNode plan = JSON.createObjectNode().put("schemaVersion", "ontology-plan-issue-guided-native-review")
        .put("profile", "DERIVE_REVIEWED_BUSINESS_VIEW").put("serviceTier", "fast").put("nativeReadingRepresentation", "use-and-source-context");
    plan.set("firstReadingCheckpoint", OntologyPublicationSupport.metadataNode(chain.localCheckpoint()));
    plan.set("jointReadingCheckpoint", OntologyPublicationSupport.metadataNode(chain.referenceCheckpoint()));
    plan.putArray("tasks"); plan.putArray("selectedRecordRefs").add(targets.get(0));
    plan.putObject("readingBudget").put("maxNewStarts", 2).put("maxConcurrency", 1);
    Path budgetRoot = chain.root().resolve("journal/ontology-reading-budgets-v2");
    java.util.List<Path> oldLimits;
    try (var files = Files.list(budgetRoot)) { oldLimits = files.map(p -> p.resolve("limits.json")).filter(Files::isRegularFile).toList(); }
    assertThat(oldLimits).hasSize(1);
    ObjectNode limits = (ObjectNode) JSON.readTree(Files.readAllBytes(oldLimits.get(0)));
    var prior = localJournal.reopenOntologyReadingBudget(limits.path("cohortId").asText(), limits.path("sourceBasisSha256").asText(),
        textValues(limits.path("entryIds")), limits.path("maxStarts").asInt(), limits.path("maxConcurrency").asInt());
    ObjectNode campaign = plan.putObject("readingCampaign"), descriptor = campaign.putObject("priorBudget");
    for (String key : List.of("cohortId", "sourceBasisSha256", "entryIds", "maxStarts", "maxConcurrency")) descriptor.set(key, limits.path(key).deepCopy());
    ObjectNode grant = campaign.putObject("authorization").put("schemaVersion", "ontology-authorized-reading-campaign")
        .put("authorizationId", sha256("scripted-existing-claim-test".getBytes(java.nio.charset.StandardCharsets.UTF_8)))
        .put("journalRootSha256", sha256(chain.root().resolve("journal").toRealPath().toString().getBytes(java.nio.charset.StandardCharsets.UTF_8)))
        .put("sourceBasisSha256", prior.sourceBasisSha256()).put("priorCohortId", prior.cohortId())
        .put("priorSnapshotSha256", sha256(CODEC.encodeCanonical(localJournal.ontologyReadingBudget(prior)).copyToByteArray()))
        .put("maxNewStarts", 32).put("maxConcurrency", 1);
    grant.set("entryIds", limits.path("entryIds").deepCopy());
    // Produce the normal authorized first-layer parents rather than weakening the native budget gate.
    config.put("schemaVersion", "ontology-use-reading-from-saved-materials");
    config.set("ontology", originalOntology.deepCopy());
    ((ObjectNode) config.path("ontology")).set("readingCampaign", campaign.deepCopy());
    ((ObjectNode) config.path("modelJobs")).put("maxConcurrentJobs", 1);
    ((ObjectNode) config.at("/modelJobs/provider")).put("maxConcurrentJobs", 1);
    ((ObjectNode) config.path("policies")).put("output", Path.of("src/main/resources/org/sourceanalysis/app/artifact/policies/ontology-use-shared-body-materials.json").toAbsolutePath().toString());
    Files.write(configFile, CODEC.encodeCanonical(config).copyToByteArray());
    List<String> localOptions = new ArrayList<>(scopedLocalStartOptions(chain.includedEntries(), List.of()));
    localOptions.set(localOptions.indexOf("--max-starts") + 1, "32"); localOptions.addAll(List.of("--service-tier", "fast", "--format", "json"));
    Invocation newLocalStart = invokeScopedCatalogFreshJvm(configFile, environment, chain.frontendFrameworkHome(), "start", localOptions.toArray(String[]::new));
    assertThat(newLocalStart.exitCode()).as(newLocalStart.errors()).isZero(); String newLocalRun = JSON.readTree(newLocalStart.output()).path("runId").asText();
    localTask = reopenRequest(configFile, newLocalRun).request().ontologyInputs().selectedTaskRefs().stream().sorted().findFirst().orElseThrow();
    Invocation newLocalDone = invokeScopedCatalogFreshJvm(configFile, environment, chain.frontendFrameworkHome(), "execute-step", "--target", "ontology-single", "--run", newLocalRun, "--format", "json");
    assertThat(newLocalDone.exitCode()).as(newLocalDone.errors()).isZero();
    List<String> jointOptions = new ArrayList<>(scopedCatalogStartOptions(chain.includedEntries(), "reference", List.of(newLocalRun), List.of()));
    jointOptions.set(jointOptions.indexOf("--max-starts") + 1, "32"); jointOptions.addAll(List.of("--service-tier", "fast", "--format", "json"));
    Invocation newJointStart = invokeScopedCatalogFreshJvm(configFile, environment, chain.frontendFrameworkHome(), "start", jointOptions.toArray(String[]::new));
    assertThat(newJointStart.exitCode()).as(newJointStart.errors()).isZero(); String newJointRun = JSON.readTree(newJointStart.output()).path("runId").asText();
    Invocation newJointDone = invokeScopedCatalogFreshJvm(configFile, environment, chain.frontendFrameworkHome(), "execute-step", "--target", "ontology-catalog", "--run", newJointRun, "--format", "json");
    assertThat(newJointDone.exitCode()).as(newJointDone.errors()).isZero();
    ModulePublicationReference sourceFirst, sourceJoint;
    try (var sourceStore = RunStoreBootstrap.open(Path.of(config.at("/paths/runStore").asText()))) {
      sourceFirst = RunStoreBootstrap.reopenAnalysisRunOutput(sourceStore, AnalysisRunId.parse(newLocalRun)).orElseThrow().ontologyOutput().singleCheckpoint();
      sourceJoint = RunStoreBootstrap.reopenAnalysisRunOutput(sourceStore, AnalysisRunId.parse(newJointRun)).orElseThrow().ontologyOutput().catalogCheckpoint();
    }
    var freshLocalJournal = new org.sourceanalysis.app.runtime.modeljob.PrivateModelJobResultStore(chain.root().resolve("journal"), AnalysisRunId.parse(newLocalRun), "ontology-single-entry");
    local = org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUseJobOutcome.fromJson(freshLocalJournal.readOntologyOutcome(sha256(localTask.getBytes(java.nio.charset.StandardCharsets.UTF_8))).orElseThrow());
    definitions = org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUsePrerequisites.completeRecordDirectory(localTask, local.kind(), local.response().orElseThrow().toJson())
        .stream().filter(ref -> "entities".equals(ref.category())).limit(2).toList();
    assertThat(definitions).hasSize(2);
    targets.clear();
    for (var definition : definitions) {
      ObjectNode identity = JSON.createObjectNode(); identity.set("checkpoint", OntologyPublicationSupport.metadataNode(sourceFirst));
      identity.set("nativeRef", definition.toJson()); identity.put("responseFingerprint", local.responseFingerprint());
      targets.add("native-record:" + sha256(CODEC.encodeCanonical(identity).copyToByteArray()));
    }
    plan.remove("readingCampaign"); plan.set("firstReadingCheckpoint", OntologyPublicationSupport.metadataNode(sourceFirst));
    plan.set("jointReadingCheckpoint", OntologyPublicationSupport.metadataNode(sourceJoint));
    plan.putArray("selectedRecordRefs").add(targets.get(0));
    config.put("schemaVersion", "ontology-reading-from-technical-materials");
    config.set("ontology", nativeOntology);
    ((ObjectNode) config.path("policies")).put("output", Path.of("src/main/resources/org/sourceanalysis/app/artifact/policies/ontology-issue-guided-native-review.json").toAbsolutePath().toString());
    Files.write(configFile, CODEC.encodeCanonical(config).copyToByteArray());
    Path initialPlan = chain.root().resolve("native-parent-plan.json"); Files.write(initialPlan, CODEC.encodeCanonical(plan).copyToByteArray());
    Invocation start = invokeScopedCatalogFreshJvm(configFile, environment, chain.frontendFrameworkHome(), "start", "--target", "ontology-refinement", "--refinement-plan", initialPlan.toString(), "--format", "json");
    assertThat(start.exitCode()).as(start.errors()).isZero(); String parent = JSON.readTree(start.output()).path("runId").asText();
    Invocation execute = invokeScopedCatalogFreshJvm(configFile, environment, chain.frontendFrameworkHome(), "execute-step", "--target", "ontology-refinement", "--refinement-plan", initialPlan.toString(), "--run", parent, "--format", "json");
    assertThat(execute.exitCode()).as(execute.errors()+execute.output()).isZero();
    Invocation before = invokeScopedCatalogFreshJvm(configFile, environment, chain.frontendFrameworkHome(), "artifact", "--run", parent, "--key", "ONTOLOGY_CATALOG", "--max-bytes", "8000000");
    assertThat(before.exitCode()).as(before.errors()).isZero();
    ObjectNode menu = JSON.createObjectNode().put("schemaVersion", "ontology-existing-claim-questions").put("materialTaskRef", localTask).put("scopeRef", "scope:engineering-existing-definitions");
    ObjectNode question = menu.putArray("questions").addObject().put("questionKind", "SCOPED_DEFINITION_CORRESPONDENCE");
    var selected = question.putArray("targetRefs"); targets.forEach(selected::add); question.putArray("reviewedFields").add("businessName");
    question.putArray("operationRefs"); question.putArray("sourceObservationRefs");
    Path menuFile = chain.root().resolve("questions.json"); Files.write(menuFile, CODEC.encodeCanonical(menu).copyToByteArray());
    plan.remove("readingCampaign"); plan.put("currentNativeReviewRun", parent).put("nativeRepairRepresentation", "referenced-source-context")
        .put("nativeMemberReviewContract", programMaterialMenu
            ? "existing-claims-with-program-material-menu" : "existing-claims-with-program-located-evidence")
        .put("reviewPhase", "READ_CHECK_ONLY");
    var allTargets = plan.putArray("selectedRecordRefs"); targets.stream().sorted().forEach(allTargets::add);
    plan.putObject("existingClaimQuestions").put("file", menuFile.toString()).put("sha256", sha256(Files.readAllBytes(menuFile)));
    Path reviewPlan = chain.root().resolve("existing-claim-plan.json"); Files.write(reviewPlan, CODEC.encodeCanonical(plan).copyToByteArray());
    Invocation queued = invokeScopedCatalogFreshJvm(configFile, environment, chain.frontendFrameworkHome(), "start", "--target", "ontology-refinement", "--refinement-plan", reviewPlan.toString(), "--format", "json");
    assertThat(queued.exitCode()).as(queued.errors()).isZero(); String run = JSON.readTree(queued.output()).path("runId").asText();
    Invocation done = invokeScopedCatalogFreshJvm(configFile, environment, chain.frontendFrameworkHome(), "execute-step", "--target", "ontology-refinement", "--refinement-plan", reviewPlan.toString(), "--run", run, "--format", "json");
    assertThat(done.exitCode()).as(done.errors()+done.output()).isZero(); int calls = requestCount(chain.capture());
    Invocation reopened = invokeScopedCatalogFreshJvm(configFile, environment, chain.frontendFrameworkHome(), "artifact", "--run", run, "--key", "ONTOLOGY_CATALOG", "--max-bytes", "8000000");
    assertThat(reopened.exitCode()).as(reopened.errors()).isZero(); JsonNode catalog = JSON.readTree(reopened.output());
    assertThat(catalog.path("derivedView")).isEqualTo(JSON.readTree(before.output()).path("derivedView"));
    if (!programMaterialMenu) {
      assertThat(catalog.at("/nativeReviewBinding/existingClaimReviews/0/pairState").asText()).isEqualTo("AGREED");
      assertThat(catalog.at("/nativeReviewBinding/existingClaimReviews/0/adoption").asText()).isEqualTo("NOT_APPLIED");
      assertThat(catalog.at("/nativeReviewBinding/observations/0/questions/0/questionRef"))
          .isEqualTo(catalog.at("/nativeReviewBinding/existingClaimReviews/0/questionRef"));
    }
    assertThat(catalog.at("/nativeReviewBinding/observations/0/taskWitnesses")).hasSize(2);
    if (programMaterialMenu) {
      JsonNode receipt = catalog.at("/nativeReviewBinding/existingClaimReviews/0");
      assertThat(receipt.path("adoption").asText()).isEqualTo("NOT_APPLIED");
      assertThat(receipt.path("pairState").asText()).isEqualTo("AGREED");
      assertThat(receipt.path("readConclusion").asText()).isEqualTo("UNRESOLVED");
      assertThat(receipt.path("checkConclusion").asText()).isEqualTo("UNRESOLVED");
      assertThat(receipt.at("/reading/responseSha256").asText()).isNotBlank();
      assertThat(receipt.at("/reading/answerSha256").asText()).isNotBlank();
      assertThat(receipt.at("/reading/businessUnknowns/0/statementSha256").asText()).isNotBlank();
      assertThat(receipt.at("/reading/businessUnknowns/0/relevantFields")).isEmpty();
      assertThat(receipt.at("/reading/materialRequests")).isEmpty();
      assertThat(receipt.at("/independentCheck/responseSha256").asText()).isNotBlank();
      assertThat(receipt.at("/independentCheck/answerSha256").asText()).isNotBlank();
      assertThat(receipt.at("/independentCheck/businessUnknowns/0/statementSha256").asText()).isNotBlank();
      assertThat(receipt.at("/independentCheck/businessUnknowns/0/relevantFields")).isEmpty();
      assertThat(receipt.at("/independentCheck/materialRequests")).isEmpty();
      assertThat(receipt.path("programMaterialPreparation").isObject()).isTrue();
      assertThat(catalog.toString()).doesNotContain(
          "SCRIPTED engineering uncertainty; not a customer answer",
          "SCRIPTED engineering response; no customer business judgment");

      var refinementJournal = new PrivateModelJobResultStore(
          chain.root().resolve("journal"), AnalysisRunId.parse(run), "ontology-refinement");
      ObjectNode report = refinementJournal.readActivityReadingPlan("native-review-execution").orElseThrow();
      boolean retainedInPrivateResponse = false;
      for (JsonNode task : report.path("tasks")) {
        ObjectNode outcome = refinementJournal.readOntologyOutcome(task.asText()).orElseThrow();
        if (outcome.at("/response/questionAnswers").toString()
            .contains("SCRIPTED engineering uncertainty; not a customer answer")) retainedInPrivateResponse = true;
      }
      assertThat(retainedInPrivateResponse).as("the authenticated private response retains the raw unknown").isTrue();
    }
    assertThat(requestCount(chain.capture())).isEqualTo(calls);
    Files.writeString(chain.root().resolve("current-catalog.json"), reopened.output());
    Files.writeString(chain.root().resolve("acceptance.json"), "{\"formalPublishAndFreshJvm\":true,\"businessAdoptions\":0,\"realModelStarts\":0}");
    byte[] originalMenu = Files.readAllBytes(menuFile);
    try {
      Files.writeString(menuFile, "{}");
      Invocation drifted = invokeScopedCatalogFreshJvm(configFile, environment, chain.frontendFrameworkHome(), "artifact", "--run", run, "--key", "ONTOLOGY_CATALOG", "--max-bytes", "8000000");
      assertThat(drifted.exitCode()).isNotZero();
      assertThat(requestCount(chain.capture())).isEqualTo(calls);
    } finally { Files.write(menuFile, originalMenu); }
  }

  private V16ReferenceChain executePartialV16ReferenceChain(String directoryName)
      throws Exception {
    return executePartialV16ReferenceChain(directoryName, false);
  }

  private V16ReferenceChain executePartialV16ReferenceChain(
      String directoryName, boolean requireReferenceV3Protocol) throws Exception {
    return executePartialV16ReferenceChain(
        directoryName, requireReferenceV3Protocol, null);
  }

  private V16ReferenceChain executePartialV16ReferenceChain(
      String directoryName,
      boolean requireReferenceV3Protocol,
      String requiredBusinessVariant)
      throws Exception {
    return executePartialV16ReferenceChain(
        directoryName, requireReferenceV3Protocol, requiredBusinessVariant, false);
  }

  private V16ReferenceChain executePartialV16ReferenceChain(
      String directoryName,
      boolean requireReferenceV3Protocol,
      String requiredBusinessVariant,
      boolean emitTwoLocalEntities)
      throws Exception {
    Path root = temporaryDirectory.resolve(directoryName);
    OntologyConfiguredEntryTest.ConfigFixture fixture =
        OntologyConfiguredEntryTest.ConfigFixture.createCompleteWithDistinctBackendEntry(root);
    ObjectNode configured = (ObjectNode) JSON.readTree(Files.readString(fixture.configFile()));
    Path outputPolicy = Path.of(configured.path("policies").path("output").asText());
    Files.write(
        outputPolicy,
        OntologyP09StorageFixture.affectedCatalogAndSingleV9PolicyRegistryBytes());
    addScopedStep06V4OutputPolicies(fixture.configFile());
    addScopedV4OutputPolicies(
        fixture.configFile(),
        new ScopedV4Policy(
            "REPOSITORY_KNOWLEDGE_ONTOLOGY_PAIR_RESULTS",
            "ontology-use-round-result-v3",
            "repository-knowledge-ontology-pair-results",
            "application/x-ndjson",
            "CANONICAL_JSONL"));

    Path codexHome = Files.createDirectories(root.resolve("codex-home"));
    Path capture = Files.createDirectories(root.resolve("transport-capture"));
    installActualTransport(fixture, capture);
    FrontendToolchain frontendToolchain = installFrontendToolchain(root);
    Map<String, String> environment =
        new HashMap<>(Map.of("P11_CODEX_HOME", codexHome.toString(), "P11_CAPTURE_FAKE_STDERR", "1"));
    if (emitTwoLocalEntities) {
      environment.put(LOCAL_TWO_ENTITY_FIXTURE_ENV, "1");
    }
    environment.put("SOURCE_ANALYSIS_FRONTEND_NODE", resolveWorkingNodeExecutable().toString());
    environment.put(
        "SOURCE_ANALYSIS_ONTOLOGY_FRONTEND_DEPENDENCIES",
        frontendToolchain.locatorDirectory().toString());
    List<String> includedEntries = EntryEvidenceCanonicalStoreContractTest.entryIds(3);
    String maxStarts = "64";
    List<String> localOptions =
        new ArrayList<>(List.of("--target", "ontology-single", "--scope", "frontend-registered"));
    for (String entry : includedEntries) localOptions.addAll(List.of("--include-entry", entry));
    localOptions.addAll(List.of("--max-starts", maxStarts));
    Invocation localBaselineStart =
        invokeScopedCatalogFreshJvm(
            fixture.configFile(),
            environment,
            frontendToolchain.frameworkHome(),
            "start",
            localOptions.toArray(String[]::new));
    assertThat(localBaselineStart.exitCode()).as(localBaselineStart.errors()).isZero();
    assertThat(localBaselineStart.output()).contains("lifecycleState=QUEUED");
    String localBaselineRun = runId(localBaselineStart);
    Invocation localBaselineExecution =
        invokeScopedCatalogFreshJvm(
            fixture.configFile(),
            environment,
            frontendToolchain.frameworkHome(),
            "execute-step",
            "--target",
            "ontology-single",
            "--run",
            localBaselineRun);
    assertThat(localBaselineExecution.exitCode()).as(localBaselineExecution.errors()).isZero();
    assertThat(localBaselineExecution.output()).contains("lifecycleState=FINISHED");
    int providerCallsAfterHistoricalLocal = requestCount(capture);
    assertThat(providerCallsAfterHistoricalLocal).isGreaterThan(0);
    PersistedAnalysisRunRequest historicalLocalPersisted =
        reopenRequest(fixture.configFile(), localBaselineRun);
    ObjectNode historicalLocalRequest =
        (ObjectNode) JSON.readTree(historicalLocalPersisted.canonicalJson().copyToByteArray());
    ObjectNode historicalLocalFrozen =
        frozenFor(root.resolve("journal"), historicalLocalPersisted.request());
    List<String> historicalLocalFinalTaskRefs =
        textValues(historicalLocalFrozen.path("selectedScope").path("taskRefs"));
    assertThat(historicalLocalFinalTaskRefs)
        .containsExactlyElementsOf(historicalLocalFinalTaskRefs.stream().sorted().toList());
    assertThat(textValues(historicalLocalFrozen.path("useExecution").path("expandedTaskRefs")))
        .containsExactlyElementsOf(historicalLocalFinalTaskRefs);
    assertThat(textValues(historicalLocalRequest.path("ontologyInputs").path("selectedTaskRefs")))
        .containsExactlyInAnyOrderElementsOf(historicalLocalFinalTaskRefs);

    List<String> catalogBaselineOptions =
        scopedCatalogStartOptions(includedEntries, null, List.of(localBaselineRun), List.of());
    Invocation catalogBaselineStart =
        invokeScopedCatalogFreshJvm(
            fixture.configFile(),
            environment,
            frontendToolchain.frameworkHome(),
            "start",
            catalogBaselineOptions.toArray(String[]::new));
    assertThat(catalogBaselineStart.exitCode()).as(catalogBaselineStart.errors()).isZero();
    assertThat(catalogBaselineStart.output()).contains("lifecycleState=QUEUED");
    String catalogBaselineRun = runId(catalogBaselineStart);
    assertThat(requestCount(capture)).isEqualTo(providerCallsAfterHistoricalLocal);
    PersistedAnalysisRunRequest baselinePersisted = reopenRequest(fixture.configFile(), catalogBaselineRun);
    ObjectNode baselineRequest =
        (ObjectNode) JSON.readTree(baselinePersisted.canonicalJson().copyToByteArray());
    ObjectNode baselineFrozen = frozenFor(root.resolve("journal"), baselinePersisted.request());
    UseTaskManifest manifest =
        UseTaskManifest.reopen((ObjectNode) baselineFrozen.path("useExecution").path("useManifest"));
    UseTaskManifest historicalLocalManifest =
        UseTaskManifest.reopen(
            (ObjectNode) historicalLocalFrozen.path("useExecution").path("useManifest"));
    assertThat(historicalLocalManifest.sourceKey()).isEqualTo(manifest.sourceKey());
    assertThat(historicalLocalManifest.canonicalSha256()).isEqualTo(manifest.canonicalSha256());
    List<String> fullFinalTaskRefs =
        textValues(baselineFrozen.path("selectedScope").path("taskRefs"));
    assertThat(fullFinalTaskRefs)
        .containsExactlyElementsOf(fullFinalTaskRefs.stream().sorted().toList());
    assertThat(textValues(baselineFrozen.path("useExecution").path("expandedTaskRefs")))
        .containsExactlyElementsOf(fullFinalTaskRefs);
    assertThat(textValues(baselineRequest.path("ontologyInputs").path("selectedTaskRefs")))
        .containsExactlyInAnyOrderElementsOf(fullFinalTaskRefs);
    List<String> frozenLegacyRoots =
        textValues(
            baselineFrozen
                .path("orchestration")
                .path("scope")
                .path("explicitLegacyTaskRefs"));
    List<String> frozenDirectRefs =
        textValues(
            baselineFrozen
                .path("orchestration")
                .path("scope")
                .path("receipt")
                .path("directTaskRefs"));
    assertThat(fullFinalTaskRefs)
        .containsExactlyElementsOf(
            expectedScopedTaskRefs(manifest, frozenLegacyRoots, frozenDirectRefs));
    V16PrerequisitePlan plan =
        selectV16PrerequisitePlan(
            manifest, fullFinalTaskRefs, requiredBusinessVariant);
    List<String> allSelectedLocalTaskRefs =
        manifest.tasks().stream()
            .filter(task -> task.kind() == OntologyUseKind.LOCAL)
            .map(UseTaskManifest.Task::taskRef)
            .filter(fullFinalTaskRefs::contains)
            .sorted()
            .toList();
    List<String> allSelectedReferenceTaskRefs =
        manifest.tasks().stream()
            .filter(task -> task.kind() == OntologyUseKind.REFERENCE)
            .map(UseTaskManifest.Task::taskRef)
            .filter(fullFinalTaskRefs::contains)
            .sorted()
            .toList();
    assertThat(allSelectedLocalTaskRefs)
        .as("the saved LOCAL publication is an actual subset of the frozen full scope")
        .containsAll(plan.localTaskRefs())
        .isNotEqualTo(plan.localTaskRefs());
    assertThat(allSelectedReferenceTaskRefs).containsAll(plan.referenceTaskRefs());
    assertThat(allSelectedReferenceTaskRefs).isNotEmpty();
    assertThat(historicalLocalFinalTaskRefs).containsAll(plan.localTaskRefs());
    assertThat(requestCount(capture)).isEqualTo(providerCallsAfterHistoricalLocal);
    String configuredProgramResolutionTaskRef =
        requireReferenceV3Protocol
            ? plan.referenceTaskRefs().stream()
                .filter(
                    taskRef ->
                        "GENERAL_LINK"
                            .equals(
                                manifest
                                    .task(taskRef)
                                    .recipe()
                                    .path("kindVariant")
                                    .asText()))
                .findFirst()
                .orElse(null)
            : null;
    if (configuredProgramResolutionTaskRef != null) {
      environment.put(R3_GENERAL_LINK_BINDING_TASK_ENV, configuredProgramResolutionTaskRef);
    }

    List<String> localStartOptions = new ArrayList<>(localOptions);
    for (String taskRef : plan.localTaskRefs()) {
      localStartOptions.addAll(List.of("--affected-task-ref", taskRef));
    }
    Invocation localStart =
        invokeScopedCatalogFreshJvm(
            fixture.configFile(),
            environment,
            frontendToolchain.frameworkHome(),
            "start",
            localStartOptions.toArray(String[]::new));
    assertThat(localStart.exitCode()).as(localStart.errors()).isZero();
    assertThat(localStart.output()).contains("lifecycleState=QUEUED");
    String localRun = runId(localStart);
    PersistedAnalysisRunRequest localPersisted = reopenRequest(fixture.configFile(), localRun);
    ObjectNode localRequest =
        (ObjectNode) JSON.readTree(localPersisted.canonicalJson().copyToByteArray());
    ObjectNode localFrozen = frozenFor(root.resolve("journal"), localPersisted.request());
    assertThat(localFrozen.path("schemaVersion").asText()).isEqualTo("model-job-execution-config-v16");
    assertThat(textValues(localFrozen.path("orchestration").path("scope").path("affectedTaskRefs")))
        .containsExactlyElementsOf(plan.localTaskRefs());
    assertThat(textValues(localRequest.path("ontologyInputs").path("selectedTaskRefs")))
        .containsExactlyInAnyOrderElementsOf(historicalLocalFinalTaskRefs);
    assertThat(textValues(localFrozen.path("useExecution").path("expandedTaskRefs")))
        .containsExactlyElementsOf(historicalLocalFinalTaskRefs);
    assertThat(localFrozen.path("selectedScope"))
        .isEqualTo(historicalLocalFrozen.path("selectedScope"));
    assertThat(
            CODEC.encodeCanonical(localFrozen.path("orchestration").path("scope").path("receipt")))
        .isEqualTo(
            CODEC.encodeCanonical(
                historicalLocalFrozen.path("orchestration").path("scope").path("receipt")));

    Invocation localExecution =
        invokeScopedCatalogFreshJvm(
            fixture.configFile(),
            environment,
            frontendToolchain.frameworkHome(),
            "execute-step",
            "--target",
            "ontology-single",
            "--run",
            localRun);
    assertThat(localExecution.exitCode()).as(localExecution.errors()).isZero();
    assertThat(localExecution.output()).contains("lifecycleState=FINISHED");
    int providerCallsAfterLocal = requestCount(capture);
    assertThat(providerCallsAfterLocal).isGreaterThan(0);

    ModulePublicationReference localCheckpoint;
    String localOutcomeTaskRefsSha256;
    Object configuration = configuredConfiguration(fixture.configFile());
    Object openedStores = configuredStores(configuration);
    try (AutoCloseable stores = (AutoCloseable) openedStores) {
      RunStoreHandle store = component(openedStores, "store", RunStoreHandle.class);
      AnalysisRunOutput output =
          RunStoreBootstrap.reopenAnalysisRunOutput(store, AnalysisRunId.parse(localRun))
              .orElseThrow();
      localCheckpoint = output.ontologyOutput().singleCheckpoint();
      assertThat(localCheckpoint).isNotNull();
      OntologyUseCheckpoint typed =
          new OntologyCheckpointReader(
                  component(openedStores, "outputModules", CanonicalModuleArtifactStore.class),
                  component(openedStores, "evidenceSteps", CanonicalAnalysisStepArtifactStore.class))
              .reopenUses(localCheckpoint, localPersisted.request().selectedSourceBasis());
      assertThat(typed.verifiedCheckpointReceipt().moduleVersion()).isEqualTo("v9");
      assertThat(typed.verifiedScopedSelection().stageTaskRefs())
          .containsExactlyElementsOf(plan.localTaskRefs());
      assertThat(typed.verifiedScopedSelection().finalTaskRefs())
          .containsExactlyElementsOf(historicalLocalFinalTaskRefs);
      assertThat(typed.publishedOutcomes())
          .extracting(OntologyUsePublishedOutcome::taskRef)
          .containsExactlyElementsOf(plan.localTaskRefs());
      assertThat(typed.publishedOutcomes())
          .allSatisfy(
              outcome ->
                  assertThat(outcome.status()).isEqualTo(OntologyUseJobOutcome.Status.SUCCEEDED));
      localOutcomeTaskRefsSha256 = outcomeTaskRefsSha256(typed.publishedOutcomes());
    }

    List<String> referenceOptions =
        scopedCatalogStartOptions(
            includedEntries,
            "reference",
            List.of(localRun),
            plan.referenceTaskRefs());
    Invocation referenceStart =
        invokeScopedCatalogFreshJvm(
            fixture.configFile(),
            environment,
            frontendToolchain.frameworkHome(),
            "start",
            referenceOptions.toArray(String[]::new));
    assertThat(referenceStart.exitCode()).as(referenceStart.errors()).isZero();
    assertThat(referenceStart.output()).contains("lifecycleState=QUEUED");
    String referenceRun = runId(referenceStart);
    assertThat(requestCount(capture)).isEqualTo(providerCallsAfterLocal);
    PersistedAnalysisRunRequest referencePersisted = reopenRequest(fixture.configFile(), referenceRun);
    ObjectNode referenceRequest =
        (ObjectNode) JSON.readTree(referencePersisted.canonicalJson().copyToByteArray());
    ObjectNode referenceFrozen = frozenFor(root.resolve("journal"), referencePersisted.request());
    JsonNode referenceScope = referenceRequest.path("ontologyInputs").path("scopeSelection");
    assertThat(referenceFrozen.path("schemaVersion").asText()).isEqualTo("model-job-execution-config-v16");
    assertThat(textValues(referenceRequest.path("ontologyInputs").path("selectedTaskRefs")))
        .containsExactlyInAnyOrderElementsOf(fullFinalTaskRefs);
    assertThat(textValues(referenceFrozen.path("orchestration").path("scope").path("affectedTaskRefs")))
        .containsExactlyElementsOf(plan.referenceTaskRefs());
    assertThat(referenceFrozen.path("selectedScope")).isEqualTo(baselineFrozen.path("selectedScope"));
    if (requireReferenceV3Protocol) {
      assertThat(referenceFrozen.path("orchestration").path("modelProtocol").asText())
          .as("the current affected v16 REFERENCE freezes corroboration-v2")
          .isEqualTo("ontology-use-reference-v3-corroboration-v2");
    }
    assertThat(referenceFrozen.path("useExecution").path("expandedTaskRefs"))
        .isEqualTo(baselineFrozen.path("useExecution").path("expandedTaskRefs"));
    assertThat(
            CODEC.encodeCanonical(
                referenceFrozen.path("orchestration").path("scope").path("receipt")))
        .isEqualTo(
            CODEC.encodeCanonical(baselineFrozen.path("orchestration").path("scope").path("receipt")));
    assertThat(referenceScope.path("receiptSha256"))
        .isEqualTo(baselineRequest.path("ontologyInputs").path("scopeSelection").path("receiptSha256"));
    assertThat(referenceScope.path("prerequisiteRuns")).hasSize(1);
    JsonNode localPrior = referenceScope.path("prerequisiteRuns").path(0);
    assertThat(localPrior.path("runId").asText()).isEqualTo(localRun);
    assertThat(CODEC.encodeCanonical(localPrior.path("checkpoint")))
        .isEqualTo(CODEC.encodeCanonical(moduleReferenceJson(localCheckpoint)));
    assertThat(localPrior.path("sourceKey").asText()).isEqualTo(manifest.sourceKey());
    assertThat(localPrior.path("useManifestSha256").asText()).isEqualTo(manifest.canonicalSha256());
    assertThat(localPrior.path("outcomeTaskRefsSha256").asText())
        .isEqualTo(localOutcomeTaskRefsSha256);

    Invocation referenceExecution =
        invokeScopedCatalogFreshJvm(
            fixture.configFile(),
            environment,
            frontendToolchain.frameworkHome(),
            "execute-step",
            "--target",
            "ontology-catalog",
            "--run",
            referenceRun);
    assertThat(referenceExecution.exitCode()).as(referenceExecution.errors()).isZero();
    assertThat(referenceExecution.output()).contains("lifecycleState=FINISHED");
    int providerCallsAfterReference = requestCount(capture);
    assertThat(providerCallsAfterReference).isGreaterThan(providerCallsAfterLocal);

    ModulePublicationReference referenceCheckpoint;
    String referenceOutcomeTaskRefsSha256;
    Object openedReferenceStores = configuredStores(configuredConfiguration(fixture.configFile()));
    try (AutoCloseable stores = (AutoCloseable) openedReferenceStores) {
      RunStoreHandle store = component(openedReferenceStores, "store", RunStoreHandle.class);
      AnalysisRunOutput output =
          RunStoreBootstrap.reopenAnalysisRunOutput(store, AnalysisRunId.parse(referenceRun))
              .orElseThrow();
      referenceCheckpoint = output.ontologyOutput().catalogCheckpoint();
      assertThat(referenceCheckpoint).isNotNull();
      String referenceProtocol =
          referenceFrozen.path("orchestration").path("modelProtocol").asText();
      OntologyCheckpointReader checkpointReader =
          Set.of(
                  "ontology-use-reference-v3-corroboration-v1",
                  "ontology-use-reference-v3-corroboration-v2")
                  .contains(referenceProtocol)
              ? sourceAwareCheckpointReader(openedReferenceStores, fixture.configFile())
              : new OntologyCheckpointReader(
                  component(
                      openedReferenceStores,
                      "outputModules",
                      CanonicalModuleArtifactStore.class),
                  component(
                      openedReferenceStores,
                      "evidenceSteps",
                      CanonicalAnalysisStepArtifactStore.class));
      OntologyScopedCatalogCheckpoint typed =
          checkpointReader.reopenScopedCatalog(
              referenceCheckpoint, referencePersisted.request().selectedSourceBasis());
      assertThat(typed.verifiedCheckpointReceipt().moduleVersion()).isEqualTo("v9");
      assertThat(typed.verifiedScopedSelection().stageTaskRefs())
          .containsExactlyElementsOf(plan.referenceTaskRefs());
      assertThat(typed.verifiedScopedSelection().finalTaskRefs())
          .containsExactlyElementsOf(fullFinalTaskRefs);
      assertThat(typed.publishedOutcomes())
          .extracting(OntologyUsePublishedOutcome::taskRef)
          .containsExactlyElementsOf(plan.referenceTaskRefs());
      referenceOutcomeTaskRefsSha256 = outcomeTaskRefsSha256(typed.publishedOutcomes());
    }

    return new V16ReferenceChain(
        fixture,
        root,
        environment,
        frontendToolchain.frameworkHome(),
        capture,
        List.copyOf(includedEntries),
        baselineFrozen,
        List.copyOf(fullFinalTaskRefs),
        plan,
        localRun,
        referenceRun,
        localCheckpoint,
        referenceCheckpoint,
        manifest.sourceKey(),
        manifest.canonicalSha256(),
        localOutcomeTaskRefsSha256,
        referenceOutcomeTaskRefsSha256,
        configuredProgramResolutionTaskRef,
        providerCallsAfterReference);
  }

  private static CapturedReferenceRequest capturedReferenceRequest(Path capture, String taskRef)
      throws IOException {
    int requests = requestCount(capture);
    for (int index = 1; index <= requests; index++) {
      Path schemaPath = capture.resolve("exec-" + index + ".schema");
      if (!Files.isRegularFile(schemaPath)) continue;
      JsonNode schema =
          CODEC.parseCanonical(ImmutableBytes.copyOf(Files.readAllBytes(schemaPath)));
      if (!"urn:sourceanalysis:ontology-reference-response-v3".equals(
              schema.path("$id").asText())
          || !taskRef.equals(schema.path("properties").path("taskRef").path("const").asText())) {
        continue;
      }
      Path promptPath = capture.resolve("exec-" + index + ".prompt");
      Path responsePath = capture.resolve("exec-" + index + ".response");
      return new CapturedReferenceRequest(
          schema,
          Files.readString(promptPath, StandardCharsets.UTF_8),
          Files.readAllBytes(responsePath));
    }
    throw new AssertionError("no captured R3 request for task " + taskRef);
  }

  private static CapturedReferenceRequest capturedReferenceRequestAt(
      Path capture, String taskRef, int requestNumber) throws IOException {
    Path schemaPath = capture.resolve("exec-" + requestNumber + ".schema");
    Path promptPath = capture.resolve("exec-" + requestNumber + ".prompt");
    Path responsePath = capture.resolve("exec-" + requestNumber + ".response");
    assertThat(Files.isRegularFile(schemaPath)).isTrue();
    JsonNode schema = CODEC.parseCanonical(ImmutableBytes.copyOf(Files.readAllBytes(schemaPath)));
    assertThat(schema.path("$id").asText())
        .isEqualTo("urn:sourceanalysis:ontology-reference-response-v3");
    assertThat(schema.path("properties").path("taskRef").path("const").asText())
        .isEqualTo(taskRef);
    return new CapturedReferenceRequest(
        schema,
        Files.readString(promptPath, StandardCharsets.UTF_8),
        Files.readAllBytes(responsePath));
  }

  private static void assertPublishedV3ReferenceOutcome(JsonNode resultRow, String taskRef) {
    JsonNode outcome = resultRow.path("outcome");
    String diagnostic = outcome.toPrettyString();
    assertThat(outcome.path("taskRef").asText()).as(diagnostic).isEqualTo(taskRef);
    assertThat(outcome.path("status").asText()).as(diagnostic).isEqualTo("SUCCEEDED");
    assertThat(outcome.path("structureValid").asBoolean()).as(diagnostic).isTrue();
    assertThat(outcome.path("contractComplete").asBoolean()).as(diagnostic).isTrue();
    assertThat(outcome.path("response").isObject()).as(diagnostic).isTrue();
    assertThat(resultRow.path("actualInputFingerprint").asText())
        .as(diagnostic)
        .isNotBlank();
    assertThat(resultRow.path("programResolution").isObject()).as(diagnostic).isTrue();
  }

  private ObjectNode nativeReferenceRecordCorrectionGoal(
      V16ReferenceChain chain, String taskRef) throws Exception {
    PersistedAnalysisRunRequest persisted =
        reopenRequest(chain.fixture().configFile(), chain.referenceRun());
    ObjectNode frozen = frozenFor(chain.root().resolve("journal"), persisted.request());
    CapturedReferenceRequest captured = capturedReferenceRequest(chain.capture(), taskRef);
    ObjectNode capturedResponse = (ObjectNode) JSON.readTree(captured.responseBytes());
    ObjectNode resultRow;
    try (AutoCloseable stores =
        (AutoCloseable) configuredStores(configuredConfiguration(chain.fixture().configFile()))) {
      CanonicalModuleArtifactStore modules =
          component(stores, "outputModules", CanonicalModuleArtifactStore.class);
      ReopenedModulePublication publication = modules.reopen(chain.referenceCheckpoint());
      resultRow =
          (ObjectNode)
              jsonlRecords(publication, OntologyCatalogPublisher.PAIR_RESULTS_FILE).stream()
                  .filter(row -> taskRef.equals(row.path("outcome").path("taskRef").asText()))
                  .findFirst()
                  .orElseThrow();
      assertPublishedV3ReferenceOutcome(resultRow, taskRef);
      assertThat(resultRow.path("outcome").path("response")).isEqualTo(capturedResponse);
    }
    assertThat(captured.schema().path("$id").asText())
        .isEqualTo("urn:sourceanalysis:ontology-reference-response-v3");
    assertThat(CODEC.encodeCanonical(capturedResponse).copyToByteArray())
        .containsExactly(captured.responseBytes());

    var relationEntries = resultRow.path("programResolution").path("relations").fields();
    assertThat(relationEntries.hasNext())
        .as("the authentic R3 task has a resolved relation target")
        .isTrue();
    String recordPath = relationEntries.next().getKey();
    JsonNode originalRecord = capturedResponse.at(recordPath);
    OntologyRecordRef relationRef = new OntologyRecordRef(taskRef, "relations", recordPath);
    assertThat(resultRow.path("programResolution").path("relations").has(recordPath)).isTrue();
    assertThat(originalRecord.isObject()).isTrue();
    JsonNode registeredRefs =
        resultRow.path("outcome").path("validation").path("validReferenceCatalog");
    assertThat(registeredRefs.isArray()).isTrue();
    boolean registeredRelation =
        StreamSupport.stream(registeredRefs.spliterator(), false)
            .anyMatch(
                reference ->
                    taskRef.equals(reference.path("taskRef").asText())
                        && relationRef.category().equals(reference.path("category").asText())
                        && recordPath.equals(reference.path("path").asText()));
    assertThat(registeredRelation).isTrue();

    PrivateModelJobResultStore sourceStore =
        new PrivateModelJobResultStore(
            chain.root().resolve("journal"),
            AnalysisRunId.parse(chain.referenceRun()),
            "ontology-entry-pair");
    String jobKey = sha256(taskRef.getBytes(StandardCharsets.UTF_8));
    ObjectNode started = sourceStore.readOntologyStarted(jobKey).orElseThrow();
    ObjectNode outcome = sourceStore.readOntologyOutcome(jobKey).orElseThrow();
    var raw = sourceStore.readOntologyRaw(jobKey).orElseThrow();
    assertThat(raw.capturedUtf8()).isNotNull();
    assertThat(raw.capturedUtf8().copyToByteArray()).containsExactly(captured.responseBytes());
    assertThat(outcome.path("response")).isEqualTo(capturedResponse);

    ObjectNode identity = (ObjectNode) frozen.path("orchestration").path("identity");
    ObjectNode budget = (ObjectNode) frozen.path("orchestration").path("budget");
    ObjectNode goal = JSON.createObjectNode();
    goal.put("schemaVersion", "ontology-native-record-correction-goal-v1");
    goal.put("sourceBasisSha256", budget.path("sourceBasisSha256").asText());
    goal.put("scopeReceiptSha256", identity.path("scopeReceiptSha256").asText());
    goal.put("useManifestSha256", identity.path("useManifestSha256").asText());
    goal.set("originalCheckpoint", moduleReferenceJson(chain.referenceCheckpoint()));
    goal.putObject("originalRecord")
        .put("taskRef", taskRef)
        .put("category", "relations")
        .put("path", recordPath)
        .put("responseFingerprint", outcome.path("responseFingerprint").asText())
        .put("inputFingerprint", resultRow.path("actualInputFingerprint").asText())
        .put(
            "canonicalPreimageSha256",
            sha256(CODEC.encodeCanonical(originalRecord).copyToByteArray()))
        .put("rawSha256", sha256(raw.capturedUtf8().copyToByteArray()));
    goal.putArray("historicalAttempts");

    assertThat(goal.path("sourceBasisSha256").asText()).matches("[0-9a-f]{64}");
    assertThat(goal.path("scopeReceiptSha256").asText())
        .isEqualTo(identity.path("scopeReceiptSha256").asText());
    assertThat(goal.path("useManifestSha256").asText()).isEqualTo(chain.manifestSha256());
    assertThat(goal.path("originalRecord").path("inputFingerprint").asText())
        .isEqualTo(resultRow.path("actualInputFingerprint").asText());
    assertThat(frozen.path("schemaVersion").asText())
        .isEqualTo("model-job-execution-config-v16");
    return goal;
  }

  private NativeRFeedbackEvidence captureNativeRFeedbackEvidence(
      Path configurationFile,
      Path journal,
      String runId,
      String taskRef,
      String stableIdentity)
      throws Exception {
    PersistedAnalysisRunRequest persisted = reopenRequest(configurationFile, runId);
    ObjectNode frozen = frozenFor(journal, persisted.request());
    assertThat(frozen.path("schemaVersion").asText())
        .as("the prior correction attempt is the actual frozen v17 native run")
        .isEqualTo("model-job-execution-config-v17");
    PrivateModelJobResultStore store =
        new PrivateModelJobResultStore(
            journal, AnalysisRunId.parse(runId), "ontology-entry-pair");
    String taskKey = sha256(taskRef.getBytes(StandardCharsets.UTF_8));
    ObjectNode started = store.readOntologyStarted(taskKey).orElseThrow();
    ObjectNode outcome = store.readOntologyOutcome(taskKey).orElseThrow();
    byte[] raw = store.readOntologyRaw(taskKey).orElseThrow().capturedUtf8().copyToByteArray();
    ObjectNode attempts = store.ontologyRefinementRecordAttemptSnapshot(stableIdentity, 3);
    ObjectNode origin =
        store.ontologyRefinementRecordAttemptOrigin(stableIdentity, 1, 3).orElseThrow();
    assertThat(attempts.path("usedAttempts").asInt()).isEqualTo(1);
    assertThat(attempts.path("maxAttempts").asInt()).isEqualTo(3);
    assertThat(attempts.path("occupiedRounds")).isEqualTo(JSON.valueToTree(List.of(1)));
    assertThat(origin.path("runId").asText()).isEqualTo(runId);
    assertThat(origin.path("taskKey").asText()).isEqualTo(taskKey);
    assertThat(origin.path("inputFingerprint").asText())
        .isEqualTo(started.path("fingerprint").asText());
    assertThat(outcome.path("taskRef").asText()).isEqualTo(taskRef);
    assertThat(outcome.path("inputFingerprint").asText())
        .isEqualTo(started.path("fingerprint").asText());
    assertThat(raw)
        .containsExactly(CODEC.encodeCanonical(outcome.path("response")).copyToByteArray());
    return new NativeRFeedbackEvidence(
        runId,
        taskRef,
        taskKey,
        started.path("fingerprint").asText(),
        started.deepCopy(),
        outcome.deepCopy(),
        raw,
        attempts.deepCopy(),
        origin.deepCopy(),
        stableIdentity,
        sha256(CODEC.encodeCanonical(frozen).copyToByteArray()));
  }

  private ObjectNode nativeReferenceRecordCorrectionGoalV2(
      ObjectNode originalGoal, NativeRFeedbackEvidence priorNativeR) {
    ObjectNode original = (ObjectNode) originalGoal.path("originalRecord");
    String relationPath = original.path("path").asText();
    assertThat(relationPath).endsWith("/relation");
    String bindingPath = relationPath.substring(0, relationPath.length() - "/relation".length());
    ObjectNode priorResponse = (ObjectNode) priorNativeR.outcome().path("response");
    JsonNode binding = priorResponse.at(bindingPath);
    JsonNode relation = priorResponse.at(relationPath);
    assertThat(binding).isInstanceOf(ObjectNode.class);
    assertThat(relation).isInstanceOf(ObjectNode.class);
    String directionPath = actualDirectionErrorPath(binding, bindingPath);
    return nativeReferenceRecordCorrectionGoalV2(
        originalGoal,
        priorNativeR,
        directionPath,
        "Recheck this saved direction against the cited source evidence.");
  }

  private ObjectNode nativeReferenceRecordCorrectionGoalV2(
      ObjectNode originalGoal,
      NativeRFeedbackEvidence priorNativeR,
      String namedErrorPath,
      String namedErrorMessage) {
    ObjectNode original = (ObjectNode) originalGoal.path("originalRecord");
    String relationPath = original.path("path").asText();
    assertThat(relationPath).endsWith("/relation");
    String bindingPath = relationPath.substring(0, relationPath.length() - "/relation".length());
    ObjectNode priorResponse = (ObjectNode) priorNativeR.outcome().path("response");
    JsonNode binding = priorResponse.at(bindingPath);
    JsonNode namedErrorValue = priorResponse.at(namedErrorPath);
    assertThat(binding).isInstanceOf(ObjectNode.class);
    assertThat(namedErrorPath).startsWith(bindingPath + "/");
    assertThat(namedErrorValue.isMissingNode()).isFalse();

    ObjectNode goal = originalGoal.deepCopy();
    goal.put("schemaVersion", "ontology-native-record-correction-goal-v2");
    ObjectNode attempt = goal.putObject("priorNativeRAttempt");
    attempt
        .put("priorRunId", priorNativeR.runId())
        .put("taskRef", priorNativeR.taskRef())
        .put("inputFingerprint", priorNativeR.inputFingerprint())
        .put("startedSha256", sha256(CODEC.encodeCanonical(priorNativeR.started()).copyToByteArray()))
        .put("outcomeSha256", sha256(CODEC.encodeCanonical(priorNativeR.outcome()).copyToByteArray()))
        .put("rawSha256", sha256(priorNativeR.responseBytes()))
        .put("frozenConfigSha256", priorNativeR.frozenConfigSha256())
        .put("bindingPath", bindingPath)
        .put("canonicalPreimageSha256", sha256(CODEC.encodeCanonical(binding).copyToByteArray()));
    goal.putArray("namedErrors")
        .addObject()
        .put("fieldPath", namedErrorPath)
        .put("beforeSha256", sha256(CODEC.encodeCanonical(namedErrorValue).copyToByteArray()))
        .put("message", namedErrorMessage);
    return goal;
  }

  private static String actualDirectionErrorPath(JsonNode binding, String bindingPath) {
    if (binding.path("relation").has("direction")) {
      return bindingPath + "/relation/direction";
    }
    if (binding.path("reference").has("direction")) {
      return bindingPath + "/reference/direction";
    }
    throw new AssertionError("the saved binding has no actual relation.direction or reference.direction");
  }

  private static ObjectNode expectedNativeCorrectionFeedback(
      ObjectNode v2Goal, NativeRFeedbackEvidence priorNativeR) {
    ObjectNode feedback = JSON.createObjectNode();
    feedback.put("schemaVersion", "ontology-reference-correction-feedback-v1");
    feedback.set("priorNativeRAttempt", v2Goal.path("priorNativeRAttempt").deepCopy());
    feedback.set("priorResponse", priorNativeR.outcome().path("response").deepCopy());
    feedback.set(
        "priorDiagnostics",
        priorNativeR.outcome().path("validation").path("diagnostics").deepCopy());
    feedback.set("namedErrors", v2Goal.path("namedErrors").deepCopy());
    return feedback;
  }

  private ObjectNode nativeOriginalRRunHistoryClaim(
      V16ReferenceChain chain, String taskRef, ObjectNode goal) throws Exception {
    PersistedAnalysisRunRequest persisted =
        reopenRequest(chain.fixture().configFile(), chain.referenceRun());
    ObjectNode frozen = frozenFor(chain.root().resolve("journal"), persisted.request());
    PrivateModelJobResultStore sourceStore =
        new PrivateModelJobResultStore(
            chain.root().resolve("journal"),
            AnalysisRunId.parse(chain.referenceRun()),
            "ontology-entry-pair");
    String jobKey = sha256(taskRef.getBytes(StandardCharsets.UTF_8));
    ObjectNode started = sourceStore.readOntologyStarted(jobKey).orElseThrow();
    ObjectNode outcome = sourceStore.readOntologyOutcome(jobKey).orElseThrow();
    var raw = sourceStore.readOntologyRaw(jobKey).orElseThrow();
    ObjectNode target = (ObjectNode) goal.path("originalRecord");
    assertThat(started.path("taskRef").asText()).isEqualTo(taskRef);
    assertThat(outcome.path("taskRef").asText()).isEqualTo(taskRef);
    assertThat(raw.capturedUtf8()).isNotNull();
    return JSON.createObjectNode()
        .put("priorRunId", chain.referenceRun())
        .put("taskKey", jobKey)
        .put("inputFingerprint", target.path("inputFingerprint").asText())
        .put("startedSha256", sha256(CODEC.encodeCanonical(started).copyToByteArray()))
        .put("outcomeSha256", sha256(CODEC.encodeCanonical(outcome).copyToByteArray()))
        .put("rawSha256", sha256(raw.capturedUtf8().copyToByteArray()))
        .put("frozenPlanSha256", sha256(CODEC.encodeCanonical(frozen).copyToByteArray()))
        .put("targetSlot", target.path("path").asText());
  }

  private Invocation startScopedCatalogWithGoal(
      V16ReferenceChain chain, List<String> baseOptions, Path goalFile) throws Exception {
    List<String> options = new ArrayList<>(baseOptions);
    options.addAll(List.of("--native-correction-goal", goalFile.toString()));
    return startScopedCatalog(chain, options);
  }

  private void assertNativeCorrectionGoalRejectedBeforeProvider(
      V16ReferenceChain chain, List<String> baseOptions, Path goalFile, String reason)
      throws Exception {
    Invocation start = startScopedCatalogWithGoal(chain, baseOptions, goalFile);
    if (start.exitCode() == 0 && start.output().contains("lifecycleState=QUEUED")) {
      Invocation execute =
          invokeScopedCatalogFreshJvm(
              chain.fixture().configFile(),
              chain.environment(),
              chain.frontendFrameworkHome(),
              "execute-step",
              "--target",
              "ontology-catalog",
              "--run",
              runId(start));
      assertConfigurationInvalidBeforeProvider(execute, chain, reason);
    } else {
      assertConfigurationInvalidBeforeProvider(start, chain, reason);
    }
  }

  private void assertNativeGoalV2RejectedBeforeProvider(
      V16ReferenceChain chain,
      List<String> baseOptions,
      ObjectNode goal,
      String reason,
      int expectedProviderCalls)
      throws Exception {
    String fileKey = sha256(CODEC.encodeCanonical(goal).copyToByteArray());
    Path goalFile = chain.root().resolve("native-goal-v2-negative-" + fileKey + ".json");
    Files.write(goalFile, CODEC.encodeCanonical(goal).copyToByteArray());
    Invocation start = startScopedCatalogWithGoal(chain, baseOptions, goalFile);
    if (start.exitCode() == 0 && start.output().contains("lifecycleState=QUEUED")) {
      assertThat(requestCount(chain.capture())).as(reason).isEqualTo(expectedProviderCalls);
      Invocation execute =
          invokeScopedCatalogFreshJvm(
              chain.fixture().configFile(),
              chain.environment(),
              chain.frontendFrameworkHome(),
              "execute-step",
              "--target",
              "ontology-catalog",
              "--run",
              runId(start));
      assertThat(execute.exitCode()).as(reason + "; execution rejects before Provider").isEqualTo(2);
      assertThat(execute.errors()).as(reason).contains("CONFIGURATION_INVALID");
    } else {
      assertThat(start.exitCode()).as(reason).isEqualTo(2);
      assertThat(start.errors()).as(reason).contains("CONFIGURATION_INVALID");
    }
    assertThat(requestCount(chain.capture())).as(reason).isEqualTo(expectedProviderCalls);
  }

  private static String programResolutionReferenceTaskRef(
      V16ReferenceChain chain, PersistedAnalysisRunRequest persisted) throws IOException {
    ObjectNode frozen = frozenFor(chain.root().resolve("journal"), persisted.request());
    UseTaskManifest manifest =
        UseTaskManifest.reopen((ObjectNode) frozen.path("useExecution").path("useManifest"));
    String taskRef = chain.configuredProgramResolutionTaskRef();
    assertThat(taskRef).as("the test-only configured responder task was frozen").isNotBlank();
    assertThat(chain.plan().referenceTaskRefs()).contains(taskRef);
    assertThat(manifest.task(taskRef).recipe().path("kindVariant").asText())
        .isEqualTo("GENERAL_LINK");
    return taskRef;
  }

  private static String generalLinkProgramResolutionTaskRef(
      UseTaskManifest manifest, List<String> referenceTaskRefs) {
    return referenceTaskRefs.stream()
        .filter(
            taskRef ->
                "GENERAL_LINK".equals(manifest.task(taskRef).recipe().path("kindVariant").asText()))
        .findFirst()
        .orElseThrow(
            () ->
                new AssertionError(
                    "actual v16 reference subset has no GENERAL_LINK task for a nonempty program resolution"));
  }

  private static CanonicalModuleArtifactStore scopedPrerequisiteStoreForSavedRun(
      Object configuration,
      Object openedStores,
      AnalysisRunId runId,
      SelectedSourceBasis selectedSourceBasis)
      throws Exception {
    Class<?> runtime = Class.forName("org.sourceanalysis.app.adapter.cli.OntologyConfiguredRuntime");
    Method method =
        runtime.getDeclaredMethod(
            "scopedPrerequisiteStore",
            configuration.getClass(),
            openedStores.getClass(),
            List.class,
            SelectedSourceBasis.class);
    return (CanonicalModuleArtifactStore)
        invokeReflective(method, null, configuration, openedStores, List.of(runId), selectedSourceBasis);
  }

  private static OntologyCheckpointReader sourceAwareCheckpointReader(
      Object openedStores, Path configFile) throws Exception {
    return sourceAwareCheckpointReader(
        openedStores,
        configFile,
        component(openedStores, "outputModules", CanonicalModuleArtifactStore.class));
  }

  private static OntologyCheckpointReader sourceAwareCheckpointReader(
      Object openedStores,
      Path configFile,
      CanonicalModuleArtifactStore outputModules)
      throws Exception {
    ObjectNode config = (ObjectNode) JSON.readTree(Files.readString(configFile));
    Path preparedSourceArchiveRoot =
        Path.of(config.path("paths").path("preparedSourceArchive").asText());
    PreparedSourceArchive preparedSourceArchive =
        new PreparedSourceArchive(preparedSourceArchiveRoot);
    SourcePreparationReader sourcePreparationReader =
        new SourcePreparationReader(
            component(openedStores, "sourceModules", CanonicalModuleArtifactStore.class),
            component(openedStores, "sourceSteps", CanonicalAnalysisStepArtifactStore.class),
            preparedSourceArchive);
    PreparedVerifiedSourceTextReader verifiedSourceTextReader =
        new PreparedVerifiedSourceTextReader(sourcePreparationReader, preparedSourceArchive);
    Constructor<?> constructor =
        OntologyCheckpointReader.class.getConstructor(
            CanonicalModuleArtifactStore.class,
            CanonicalAnalysisStepArtifactStore.class,
            org.sourceanalysis.app.analysis.inventory.VerifiedSourceTextReader.class);
    try {
      return (OntologyCheckpointReader)
          constructor.newInstance(
              outputModules,
              component(openedStores, "evidenceSteps", CanonicalAnalysisStepArtifactStore.class),
              verifiedSourceTextReader);
    } catch (InvocationTargetException invocation) {
      Throwable cause = invocation.getCause();
      if (cause instanceof RuntimeException runtime) throw runtime;
      if (cause instanceof Error error) throw error;
      throw new IllegalStateException("source-aware ontology checkpoint reader failed", cause);
    }
  }

  private static void assertFreshCandidateEndpointsMatchProgramResolution(
      OntologyScopedCatalogCheckpoint checkpoint, String taskRef, ObjectNode programResolution) {
    Map<String, String> responseFingerprints = new HashMap<>();
    for (OntologyScopedCatalogCheckpoint.VerifiedPrerequisite prior :
        checkpoint.verifiedPrerequisites()) {
      for (OntologyUsePublishedOutcome outcome : prior.publishedOutcomes()) {
        responseFingerprints.put(outcome.taskRef(), outcome.responseFingerprint());
      }
    }
    for (OntologyUsePublishedOutcome outcome : checkpoint.publishedOutcomes()) {
      responseFingerprints.put(outcome.taskRef(), outcome.responseFingerprint());
    }
    assertThat(responseFingerprints.get(taskRef))
        .isEqualTo(programResolution.path("responseFingerprint").asText());

    ObjectNode projected =
        org.sourceanalysis.app.analysis.knowledge.OntologyFreshCandidateView
            .projectPublishedCatalog(checkpoint);
    JsonNode projectedRelations = projected.path("effectiveCatalog").path("relations");
    var relations = programResolution.path("relations").fields();
    int checked = 0;
    while (relations.hasNext()) {
      var entry = relations.next();
      String relationKey =
          rawRecordKey(
              taskRef,
              "relations",
              entry.getKey(),
              programResolution.path("responseFingerprint").asText());
      JsonNode projectedRelation = null;
      for (JsonNode candidate : projectedRelations) {
        if (relationKey.equals(candidate.path("key").asText())) {
          projectedRelation = candidate;
          break;
        }
      }
      assertThat(projectedRelation)
          .as("fresh candidate projection contains resolved relation %s", entry.getKey())
          .isNotNull();
      String expectedFrom = rawRecordKey(entry.getValue().path("fromEntityRef"), responseFingerprints);
      String expectedTo = rawRecordKey(entry.getValue().path("toEntityRef"), responseFingerprints);
      assertThat(projectedRelation.path("from").asText()).isEqualTo(expectedFrom);
      assertThat(projectedRelation.path("to").asText()).isEqualTo(expectedTo);
      checked++;
    }
    assertThat(checked).isPositive();
  }

  private static String rawRecordKey(JsonNode typedRef, Map<String, String> responseFingerprints) {
    return rawRecordKey(
        typedRef.path("taskRef").asText(),
        typedRef.path("category").asText(),
        typedRef.path("path").asText(),
        responseFingerprints.get(typedRef.path("taskRef").asText()));
  }

  private static String rawRecordKey(
      String taskRef, String category, String path, String responseFingerprint) {
    assertThat(responseFingerprint).matches("[0-9a-f]{64}");
    ObjectNode identity =
        JSON.createObjectNode()
            .put("sourceKind", "CURRENT_CANONICAL_RECORD_V1")
            .put("taskRef", taskRef)
            .put("category", category)
            .put("path", path)
            .put("responseFingerprint", responseFingerprint);
    return "raw-record-v1-" + sha256(CODEC.encodeCanonical(identity).copyToByteArray());
  }

  private static V16PrerequisitePlan selectV16PrerequisitePlan(
      UseTaskManifest manifest,
      List<String> selectedTaskRefs,
      String requiredBusinessVariant) {
    Set<String> selected = Set.copyOf(selectedTaskRefs);
    Set<String> allSelectedLocalRefs =
        selected.stream()
            .filter(taskRef -> manifest.task(taskRef).kind() == OntologyUseKind.LOCAL)
            .collect(java.util.stream.Collectors.toCollection(TreeSet::new));
    List<UseTaskManifest.Task> candidates =
        manifest.tasks().stream()
            .filter(task -> task.kind() == OntologyUseKind.BUSINESS_BINDING)
            .filter(task -> selected.contains(task.taskRef()))
            .filter(
                task ->
                    requiredBusinessVariant == null
                        || requiredBusinessVariant.equals(
                            task.recipe().path("kindVariant").asText()))
            .filter(
                task ->
                    task.dependencyTaskRefs().stream()
                        .map(manifest::task)
                        .anyMatch(dependency -> dependency.kind() == OntologyUseKind.REFERENCE))
            .sorted(Comparator.comparing(UseTaskManifest.Task::taskRef))
            .toList();
    for (UseTaskManifest.Task businessTask : candidates) {
      V16PrerequisitePlan plan = planForBusinessTask(manifest, selected, businessTask);
      Set<String> requiredLocalRefs = new TreeSet<>(plan.localTaskRefs());
      if (allSelectedLocalRefs.containsAll(requiredLocalRefs)
          && !allSelectedLocalRefs.equals(requiredLocalRefs)) {
        return plan;
      }
    }
    throw new AssertionError(
        "frozen native scope has no BUSINESS_BINDING with a direct REFERENCE dependency and a strict LOCAL subset; "
            + "selectedRefs="
            + selected.size()
            + ", selectedLocal="
            + allSelectedLocalRefs.size()
            + ", BWithReference="
            + candidates.size());
  }

  private static List<String> expectedScopedTaskRefs(
      UseTaskManifest manifest, List<String> legacyRoots, List<String> directTaskRefs) {
    Set<String> allowed =
        legacyRoots.isEmpty()
            ? null
            : manifest.expandLegacyRoots(legacyRoots).stream()
                .map(UseTaskManifest.Task::taskRef)
                .collect(java.util.stream.Collectors.toSet());
    TreeSet<String> expected = new TreeSet<>();
    for (String directRef : directTaskRefs) {
      manifest.task(directRef);
      if (allowed == null || allowed.contains(directRef)) expected.add(directRef);
    }
    List<String> pending = new ArrayList<>(expected);
    for (int index = 0; index < pending.size(); index++) {
      for (String dependencyRef : manifest.task(pending.get(index)).dependencyTaskRefs()) {
        if (expected.add(dependencyRef)) pending.add(dependencyRef);
      }
    }
    return List.copyOf(expected);
  }

  private static V16PrerequisitePlan planForBusinessTask(
      UseTaskManifest manifest, Set<String> selected, UseTaskManifest.Task businessTask) {
    Set<String> local = new TreeSet<>();
    Set<String> references = new TreeSet<>();
    Set<String> computations = new TreeSet<>();
    List<String> computationQueue = new ArrayList<>();
    for (String dependencyRef : businessTask.dependencyTaskRefs()) {
      addPrerequisiteKind(manifest, dependencyRef, local, references, computations, computationQueue);
    }
    for (int index = 0; index < computationQueue.size(); index++) {
      UseTaskManifest.Task computation = manifest.task(computationQueue.get(index));
      for (String dependencyRef : computation.dependencyTaskRefs()) {
        addPrerequisiteKind(manifest, dependencyRef, local, references, computations, computationQueue);
      }
    }
    for (String referenceRef : references) {
      UseTaskManifest.Task reference = manifest.task(referenceRef);
      if (reference.dependencyTaskRefs().isEmpty()) {
        throw new AssertionError("native REFERENCE task has no LOCAL prerequisites: " + referenceRef);
      }
      for (String dependencyRef : reference.dependencyTaskRefs()) {
        if (manifest.task(dependencyRef).kind() != OntologyUseKind.LOCAL) {
          throw new AssertionError("neutral REFERENCE fixture has a non-LOCAL prerequisite: " + dependencyRef);
        }
        local.add(dependencyRef);
      }
    }
    assertThat(local).isNotEmpty();
    assertThat(references).isNotEmpty();
    assertThat(selected).containsAll(local).containsAll(references).containsAll(computations);
    return new V16PrerequisitePlan(
        businessTask.taskRef(),
        List.copyOf(local),
        List.copyOf(references),
        List.copyOf(computations));
  }

  private static void addPrerequisiteKind(
      UseTaskManifest manifest,
      String dependencyRef,
      Set<String> local,
      Set<String> references,
      Set<String> computations,
      List<String> computationQueue) {
    OntologyUseKind kind = manifest.task(dependencyRef).kind();
    switch (kind) {
      case LOCAL -> local.add(dependencyRef);
      case REFERENCE -> references.add(dependencyRef);
      case COMPUTATION -> {
        if (computations.add(dependencyRef)) computationQueue.add(dependencyRef);
      }
      case BUSINESS_BINDING ->
          throw new AssertionError("neutral B prerequisite unexpectedly depends on another B task");
    }
  }

  private static List<String> scopedCatalogStartOptions(
      List<String> includedEntries,
      String readingKind,
      List<String> prerequisiteRuns,
      List<String> affectedTaskRefs) {
    List<String> options = new ArrayList<>(List.of("--target", "ontology-catalog", "--scope", "frontend-registered"));
    if (readingKind != null) options.addAll(List.of("--reading-kind", readingKind));
    for (String entry : includedEntries) options.addAll(List.of("--include-entry", entry));
    for (String prerequisite : prerequisiteRuns) options.addAll(List.of("--prerequisite-run", prerequisite));
    for (String taskRef : affectedTaskRefs) options.addAll(List.of("--affected-task-ref", taskRef));
    options.addAll(List.of("--max-starts", "64"));
    return List.copyOf(options);
  }

  private static List<String> scopedLocalStartOptions(
      List<String> includedEntries, List<String> affectedTaskRefs) {
    List<String> options =
        new ArrayList<>(List.of("--target", "ontology-single", "--scope", "frontend-registered"));
    for (String entry : includedEntries) options.addAll(List.of("--include-entry", entry));
    options.addAll(List.of("--max-starts", "64"));
    for (String taskRef : affectedTaskRefs) options.addAll(List.of("--affected-task-ref", taskRef));
    return List.copyOf(options);
  }

  private Invocation startScopedCatalog(V16ReferenceChain chain, List<String> options)
      throws Exception {
    return invokeScopedCatalogFreshJvm(
        chain.fixture().configFile(),
        chain.environment(),
        chain.frontendFrameworkHome(),
        "start",
        options.toArray(String[]::new));
  }

  private static void assertConfigurationInvalidBeforeProvider(
      Invocation result, V16ReferenceChain chain, String reason) throws IOException {
    assertThat(result.exitCode()).as(reason).isEqualTo(2);
    assertThat(result.output()).as(reason).isBlank();
    assertThat(result.errors()).as(reason).contains("CONFIGURATION_INVALID");
    assertThat(requestCount(chain.capture())).as(reason).isEqualTo(chain.providerCallsAfterReference());
  }

  private static String outcomeTaskRefsSha256(List<OntologyUsePublishedOutcome> outcomes) {
    List<String> refs = outcomes.stream().map(OntologyUsePublishedOutcome::taskRef).sorted().toList();
    return sha256(CODEC.encodeCanonical(JSON.valueToTree(refs)).copyToByteArray());
  }

  private static ObjectNode prerequisiteJson(
      V16ReferenceChain chain,
      String runId,
      ModulePublicationReference checkpoint,
      String outcomeTaskRefsSha256) {
    ObjectNode prior = JSON.createObjectNode();
    prior.put("runId", runId);
    prior.set("checkpoint", moduleReferenceJson(checkpoint));
    prior.put("sourceKey", chain.sourceKey());
    prior.put("useManifestSha256", chain.manifestSha256());
    prior.put("outcomeTaskRefsSha256", outcomeTaskRefsSha256);
    return prior;
  }

  private record V16PrerequisitePlan(
      String businessTaskRef,
      List<String> localTaskRefs,
      List<String> referenceTaskRefs,
      List<String> computationTaskRefs) {}

  private record V16ReferenceChain(
      OntologyConfiguredEntryTest.ConfigFixture fixture,
      Path root,
      Map<String, String> environment,
      Path frontendFrameworkHome,
      Path capture,
      List<String> includedEntries,
      ObjectNode baselineFrozen,
      List<String> fullFinalTaskRefs,
      V16PrerequisitePlan plan,
      String localRun,
      String referenceRun,
      ModulePublicationReference localCheckpoint,
      ModulePublicationReference referenceCheckpoint,
      String sourceKey,
      String manifestSha256,
      String localOutcomeTaskRefsSha256,
      String referenceOutcomeTaskRefsSha256,
      String configuredProgramResolutionTaskRef,
      int providerCallsAfterReference) {}

  private record CapturedReferenceRequest(JsonNode schema, String prompt, byte[] responseBytes) {}

  private record NativeRFeedbackEvidence(
      String runId,
      String taskRef,
      String taskKey,
      String inputFingerprint,
      ObjectNode started,
      ObjectNode outcome,
      byte[] responseBytes,
      ObjectNode attemptSnapshot,
      ObjectNode attemptOrigin,
      String stableIdentity,
      String frozenConfigSha256) {}

  @Test
  void scopedCatalogStartFreezesActualLocalPublicationAndVersionedResourcesWithoutProvider()
      throws Exception {
    Path root = temporaryDirectory.resolve("scoped-catalog-prior-local-v4");
    OntologyConfiguredEntryTest.ConfigFixture fixture =
        OntologyConfiguredEntryTest.ConfigFixture.createComplete(root);
    addScopedStep06V4OutputPolicies(fixture.configFile());
    addScopedStep07V4OutputPolicies(fixture.configFile());

    Path codexHome = Files.createDirectories(root.resolve("codex-home"));
    Path capture = Files.createDirectories(root.resolve("transport-capture"));
    installActualTransport(fixture, capture);
    ObjectNode config = (ObjectNode) JSON.readTree(Files.readString(fixture.configFile()));
    config.with("ontology").putArray("selectedSingleTaskRefs");
    config.with("ontology").putArray("selectedPairTaskRefs");
    Files.write(fixture.configFile(), CODEC.encodeCanonical(config).copyToByteArray());
    Map<String, String> environment = Map.of("P11_CODEX_HOME", codexHome.toString());
    List<String> includedEntries = EntryEvidenceCanonicalStoreContractTest.entryIds(2);

    Invocation localStart =
        invokeFreshJvmWithTimeout(
            fixture.configFile(),
            environment,
            "start",
            "--target",
            "ontology-single",
            "--scope",
            "frontend-registered",
            "--include-entry",
            includedEntries.get(0),
            "--include-entry",
            includedEntries.get(1),
            "--max-starts",
            "10");
    assertThat(localStart.exitCode()).as(localStart.errors()).isZero();
    assertThat(localStart.output()).contains("lifecycleState=QUEUED");
    String localRun = runId(localStart);

    Invocation localExecution =
        invokeFreshJvmWithTimeout(
            fixture.configFile(),
            environment,
            "execute-step",
            "--target",
            "ontology-single",
            "--run",
            localRun);
    assertThat(localExecution.exitCode()).as(localExecution.errors()).isZero();
    assertThat(localExecution.output()).contains("lifecycleState=FINISHED");

    PersistedAnalysisRunRequest localPersisted = reopenRequest(fixture.configFile(), localRun);
    ModulePublicationReference firstRef;
    String priorSourceKey;
    String priorManifestSha256;
    String priorOutcomeTaskRefsSha256;
    ObjectNode priorCheckpoint;
    Object configuration = configuredConfiguration(fixture.configFile());
    Object openedStores = configuredStores(configuration);
    try (AutoCloseable stores = (AutoCloseable) openedStores) {
      RunStoreHandle store = component(openedStores, "store", RunStoreHandle.class);
      AnalysisRunOutput localOutput =
          RunStoreBootstrap.reopenAnalysisRunOutput(store, AnalysisRunId.parse(localRun))
              .orElseThrow();
      assertThat(localOutput.ontologyOutput().kind().name()).isEqualTo("ONTOLOGY_SCOPED_SINGLE");
      firstRef = localOutput.ontologyOutput().singleCheckpoint();
      assertThat(firstRef).isNotNull();
      AnalysisStepModuleAddress firstAddress = (AnalysisStepModuleAddress) firstRef.address();
      assertThat(firstAddress.analysisStepKey()).isEqualTo(AnalysisStepKey.FLOW_INTERPRETATION);
      assertThat(firstAddress.moduleNumber()).isEqualTo(12);
      assertThat(firstAddress.moduleKey()).isEqualTo("ontology-single-recognizer");

      SelectedSourceBasis selectedSourceBasis = localPersisted.request().selectedSourceBasis();
      OntologyCheckpointReader reader =
          new OntologyCheckpointReader(
              component(openedStores, "outputModules", CanonicalModuleArtifactStore.class),
              component(openedStores, "evidenceSteps", CanonicalAnalysisStepArtifactStore.class),
              null,
              org.sourceanalysis.app.adapter.cli.OntologyConfiguredRuntime
                  .scopedProjectionVerifier(store, root.resolve("journal")));
      OntologyUseCheckpoint typedFirst = reader.reopenUses(firstRef, selectedSourceBasis);
      assertThat(typedFirst.verifiedCheckpointReceipt().moduleVersion()).isEqualTo("v4");
      List<OntologyUsePublishedOutcome> localOutcomes =
          typedFirst.publishedOutcomes().stream()
              .filter(outcome -> outcome.kind() == OntologyUseKind.LOCAL)
              .toList();
      assertThat(localOutcomes)
          .as("the real LOCAL publication must retain typed LOCAL outcomes")
          .isNotEmpty()
          .allSatisfy(OntologyUseConfiguredRuntimeTest::assertCompleteLocalOutcome);

      priorSourceKey = typedFirst.manifest().sourceKey();
      priorManifestSha256 = typedFirst.manifest().canonicalSha256();
      List<String> sortedOutcomeRefs =
          localOutcomes.stream().map(OntologyUsePublishedOutcome::taskRef).sorted().toList();
      JsonNode outcomeRefs = JSON.valueToTree(sortedOutcomeRefs);
      priorOutcomeTaskRefsSha256 = sha256(CODEC.encodeCanonical(outcomeRefs).copyToByteArray());
      priorCheckpoint = moduleReferenceJson(firstRef);
      int localTransportRequestCount = requestCount(capture);
      assertThat(localTransportRequestCount)
          .as("the scripted transport must have produced the real LOCAL publication")
          .isGreaterThan(0);

      Invocation catalogStart =
          invokeFreshJvmWithTimeout(
              fixture.configFile(),
              environment,
              "start",
              "--target",
              "ontology-catalog",
              "--scope",
              "frontend-registered",
              "--include-entry",
              includedEntries.get(0),
              "--include-entry",
              includedEntries.get(1),
              "--prerequisite-run",
              localRun,
              "--max-starts",
              "10");
      assertThat(catalogStart.exitCode()).as(catalogStart.errors()).isZero();
      assertThat(catalogStart.output()).contains("lifecycleState=QUEUED");
      String catalogRun = runId(catalogStart);
      assertThat(catalogRun).isNotEqualTo(localRun);
      assertThat(requestCount(capture)).isEqualTo(localTransportRequestCount);

      PersistedAnalysisRunRequest catalogPersisted =
          reopenRequest(fixture.configFile(), catalogRun);
      assertThat(catalogPersisted.analysisRun().runId().value()).isEqualTo(catalogRun);
      ObjectNode request =
          (ObjectNode) JSON.readTree(catalogPersisted.canonicalJson().copyToByteArray());
      assertThat(request.path("schemaVersion").asText()).isEqualTo("analysis-run-request-v8");
      ObjectNode frozen = frozenFor(root.resolve("journal"), catalogPersisted.request());
      assertThat(frozen.path("schemaVersion").asText())
          .isEqualTo("model-job-execution-config-v38");
      assertThat(frozen.path("modelEvidenceProjection").path("ruleVersion").asText())
          .isEqualTo("ontology-model-evidence-projection-v1");
      JsonNode requestInputs = request.path("ontologyInputs");
      JsonNode requestScope = requestInputs.path("scopeSelection");
      assertThat(requestInputs.path("operation").asText()).isEqualTo("CATALOG");
      assertThat(fieldNames(requestScope))
          .containsExactlyInAnyOrder("mode", "receiptSha256", "readingKind", "prerequisiteRuns");
      assertThat(requestScope.path("readingKind").isNull()).isTrue();
      assertThat(requestScope.path("prerequisiteRuns")).hasSize(1);

      JsonNode prerequisite = requestScope.path("prerequisiteRuns").get(0);
      assertThat(prerequisite.path("runId").asText()).isEqualTo(localRun);
      assertThat(CODEC.encodeCanonical(prerequisite.path("checkpoint")))
          .isEqualTo(CODEC.encodeCanonical(priorCheckpoint));
      assertThat(prerequisite.path("sourceKey").asText()).isEqualTo(priorSourceKey);
      assertThat(prerequisite.path("useManifestSha256").asText()).isEqualTo(priorManifestSha256);
      assertThat(prerequisite.path("outcomeTaskRefsSha256").asText())
          .isEqualTo(priorOutcomeTaskRefsSha256);

      JsonNode orchestration = frozen.path("orchestration");
      assertThat(orchestration.path("readingKind").isNull()).isTrue();
      assertThat(CODEC.encodeCanonical(orchestration.path("prerequisiteRuns")))
          .isEqualTo(CODEC.encodeCanonical(requestScope.path("prerequisiteRuns")));
      assertThat(orchestration.path("modelProtocol").asText())
          .isEqualTo("urn:sourceanalysis:ontology-scoped-catalog-v2");

      List<String> finalTaskRefs = textValues(requestInputs.path("selectedTaskRefs"));
      assertThat(finalTaskRefs).isNotEmpty();
      UseTaskManifest nativeManifest =
          UseTaskManifest.reopen((ObjectNode) frozen.path("useExecution").path("useManifest"));
      Set<OntologyUseKind> selectedKinds = new HashSet<>();
      for (String taskRef : finalTaskRefs) selectedKinds.add(nativeManifest.task(taskRef).kind());
      assertThat(selectedKinds).contains(OntologyUseKind.COMPUTATION);
      assertThat(selectedKinds)
          .containsAnyOf(OntologyUseKind.REFERENCE, OntologyUseKind.BUSINESS_BINDING);

      JsonNode resourceDigests = frozen.path("useExecution").path("resourceDigests");
      Set<String> expectedPromptResources =
          Set.of(
              "use-first-v1/common.zh.txt",
              "use-first-v1/computation.zh.txt",
              "use-first-v1/output-contract.zh.txt",
              "use-first-v2/reference.zh.txt",
              "use-first-v2/business-binding.zh.txt",
              "use-first-v2/output-contract.zh.txt");
      assertThat(resourceDigests.fieldNames())
          .toIterable()
          .containsExactlyInAnyOrder(
              "use-first-v1/common.zh.txt",
              "use-first-v1/computation.zh.txt",
              "use-first-v1/output-contract.zh.txt",
              "use-first-v2/reference.zh.txt",
              "use-first-v2/business-binding.zh.txt",
              "use-first-v2/output-contract.zh.txt",
              "schemaBundleSha256");
      for (String resource : expectedPromptResources) {
        assertThat(resourceDigests.path(resource).asText())
            .as(resource)
            .isEqualTo(sha256(classpathResourceBytes(resource)));
      }
      assertThat(resourceDigests.path("schemaBundleSha256").asText()).matches("[0-9a-f]{64}");

      AnalysisRunRequest savedRequest = catalogPersisted.request();
      OntologyRunInputs savedCatalogInputs = savedRequest.ontologyInputs();
      assertThat(savedCatalogInputs.operation()).isEqualTo(OntologyRunInputs.Operation.CATALOG);
      assertThat(savedCatalogInputs.firstRoundCheckpoint()).isNull();
      PersistedOntologyRunExecutor catalogExecutor =
          configuredExecutor(
              configuration, openedStores, savedRequest, savedCatalogInputs, "CATALOG");
      assertThat(catalogExecutor).isNotNull();
      assertThat(requestCount(capture))
          .as("genuine saved CATALOG preflight must not dispatch a Provider request")
          .isEqualTo(localTransportRequestCount);

      String changedOutcomeTaskRefsSha256 =
          priorOutcomeTaskRefsSha256.equals("0".repeat(64)) ? "1".repeat(64) : "0".repeat(64);
      OntologyRunInputs.ScopedSelection changedPrerequisiteSelection =
          new OntologyRunInputs.ScopedSelection(
              savedCatalogInputs.scopeSelection().mode(),
              savedCatalogInputs.scopeSelection().receiptSha256(),
              savedCatalogInputs.scopeSelection().readingKind(),
              List.of(
                  new OntologyRunInputs.PrerequisiteRun(
                      AnalysisRunId.parse(localRun),
                      firstRef,
                      priorSourceKey,
                      priorManifestSha256,
                      changedOutcomeTaskRefsSha256)));
      OntologyRunInputs changedPrerequisiteInputs =
          new OntologyRunInputs(
              savedCatalogInputs.operation(),
              savedCatalogInputs.evidenceInput(),
              savedCatalogInputs.navigationPublication(),
              savedCatalogInputs.persistencePublication(),
              savedCatalogInputs.profile(),
              savedCatalogInputs.manifestFingerprint(),
              savedCatalogInputs.selectedTaskRefs(),
              savedCatalogInputs.firstRoundCheckpoint(),
              savedCatalogInputs.modelExecutionConfigurationRef(),
              changedPrerequisiteSelection);
      AnalysisRunRequest changedPrerequisiteRequest =
          AnalysisRunRequest.ontology(
              changedPrerequisiteInputs, savedRequest.selectedSourceBasis());
      assertThatThrownBy(
              () ->
                  configuredExecutor(
                      configuration,
                      openedStores,
                      changedPrerequisiteRequest,
                      changedPrerequisiteInputs,
                      "CATALOG"))
          .isInstanceOf(IllegalArgumentException.class);
      assertThat(requestCount(capture))
          .as("prior outcome digest drift must be rejected before Provider dispatch")
          .isEqualTo(localTransportRequestCount);

      ObjectNode alteredFrozen = frozen.deepCopy();
      String alteredPromptResource = "use-first-v2/reference.zh.txt";
      String originalPromptDigest =
          alteredFrozen
              .path("useExecution")
              .path("resourceDigests")
              .path(alteredPromptResource)
              .asText();
      String alteredPromptDigest =
          originalPromptDigest.equals("0".repeat(64)) ? "1".repeat(64) : "0".repeat(64);
      alteredFrozen
          .with("useExecution")
          .with("resourceDigests")
          .put(alteredPromptResource, alteredPromptDigest);
      Class<?> configurationType = configuration.getClass();
      Method writeFrozen =
          configuredRuntimeType()
              .getDeclaredMethod("writeFrozen", configurationType, ObjectNode.class);
      ArtifactReference alteredFrozenRef =
          (ArtifactReference) invokeReflective(writeFrozen, null, configuration, alteredFrozen);
      assertThat(alteredFrozenRef)
          .as("resource-drift artifact must be a new content-addressed frozen artifact")
          .isNotEqualTo(savedCatalogInputs.modelExecutionConfigurationRef());
      OntologyRunInputs alteredResourceInputs =
          new OntologyRunInputs(
              savedCatalogInputs.operation(),
              savedCatalogInputs.evidenceInput(),
              savedCatalogInputs.navigationPublication(),
              savedCatalogInputs.persistencePublication(),
              savedCatalogInputs.profile(),
              savedCatalogInputs.manifestFingerprint(),
              savedCatalogInputs.selectedTaskRefs(),
              savedCatalogInputs.firstRoundCheckpoint(),
              alteredFrozenRef,
              savedCatalogInputs.scopeSelection());
      AnalysisRunRequest alteredResourceRequest =
          AnalysisRunRequest.ontology(alteredResourceInputs, savedRequest.selectedSourceBasis());
      assertThatThrownBy(
              () ->
                  configuredExecutor(
                      configuration,
                      openedStores,
                      alteredResourceRequest,
                      alteredResourceInputs,
                      "CATALOG"))
          .isInstanceOf(IllegalArgumentException.class);
      assertThat(requestCount(capture))
          .as("prompt resource-byte drift must be rejected before Provider dispatch")
          .isEqualTo(localTransportRequestCount);

      Invocation mismatchedLocalStart =
          invokeFreshJvmWithTimeout(
              fixture.configFile(),
              environment,
              "start",
              "--target",
              "ontology-single",
              "--scope",
              "frontend-registered",
              "--include-entry",
              includedEntries.get(0),
              "--max-starts",
              "10");
      assertThat(mismatchedLocalStart.exitCode()).as(mismatchedLocalStart.errors()).isZero();
      String mismatchedLocalRun = runId(mismatchedLocalStart);
      assertThat(requestCount(capture))
          .as("queuing the counterexample must not dispatch a Provider request")
          .isEqualTo(localTransportRequestCount);

      PersistedAnalysisRunRequest mismatchedLocalPersisted =
          RunStoreBootstrap.reopenPersistedAnalysisRunRequest(
              store, AnalysisRunId.parse(mismatchedLocalRun));
      ObjectNode mismatchedLocalRequest =
          (ObjectNode) JSON.readTree(mismatchedLocalPersisted.canonicalJson().copyToByteArray());
      assertThat(mismatchedLocalRequest.path("schemaVersion").asText())
          .isEqualTo("analysis-run-request-v8");
      ObjectNode mismatchedLocalFrozen =
          frozenFor(root.resolve("journal"), mismatchedLocalPersisted.request());
      assertThat(mismatchedLocalFrozen.path("schemaVersion").asText())
          .isEqualTo("model-job-execution-config-v38");
      assertThat(
              mismatchedLocalFrozen
                  .path("modelEvidenceProjection")
                  .path("ruleVersion")
                  .asText())
          .isEqualTo("ontology-model-evidence-projection-v1");

      OntologyRunInputs localInputs = localPersisted.request().ontologyInputs();
      OntologyRunInputs mismatchedLocalInputs = mismatchedLocalPersisted.request().ontologyInputs();
      assertThat(localInputs.scopeSelection()).isNotNull();
      assertThat(mismatchedLocalInputs.scopeSelection()).isNotNull();
      assertThat(mismatchedLocalInputs.scopeSelection().receiptSha256())
          .as("one-entry B must have a different persisted scope receipt from two-entry A")
          .isNotEqualTo(localInputs.scopeSelection().receiptSha256());
      assertThat(mismatchedLocalInputs.selectedTaskRefs())
          .as("one-entry B must have different persisted final task refs from two-entry A")
          .isNotEqualTo(localInputs.selectedTaskRefs());
      ObjectNode localFrozen = frozenFor(root.resolve("journal"), localPersisted.request());
      assertThat(
              textValues(
                  localFrozen.path("orchestration").path("scope").path("receipt").path("entryIds")))
          .containsExactlyInAnyOrderElementsOf(includedEntries);
      assertThat(
              textValues(
                  mismatchedLocalFrozen
                      .path("orchestration")
                      .path("scope")
                      .path("receipt")
                      .path("entryIds")))
          .containsExactly(includedEntries.get(0));

      Path localRunDirectory = fixture.runStore().resolve("analysis-runs").resolve(localRun);
      ObjectNode localState =
          (ObjectNode)
              JSON.readTree(Files.readAllBytes(localRunDirectory.resolve("run-state.json")));
      assertThat(localState.path("runId").asText()).isEqualTo(localRun);
      assertThat(localState.path("lifecycleState").asText()).isEqualTo("FINISHED");
      ObjectNode mismatchedLocalReference = localState.putObject("analysisRunRequestRef");
      mismatchedLocalReference.put(
          "artifactId",
          mismatchedLocalPersisted
              .analysisRun()
              .analysisRunRequestReference()
              .analysisRunRequestId()
              .value());
      mismatchedLocalReference.put(
          "sha256",
          mismatchedLocalPersisted.analysisRun().analysisRunRequestReference().sha256().value());
      Files.write(
          localRunDirectory.resolve("run-request.json"),
          mismatchedLocalPersisted.canonicalJson().copyToByteArray());
      Files.write(
          localRunDirectory.resolve("run-state.json"),
          CODEC.encodeCanonical(localState).copyToByteArray());

      PersistedAnalysisRunRequest reopenedMismatchedLocal =
          RunStoreBootstrap.reopenPersistedAnalysisRunRequest(store, AnalysisRunId.parse(localRun));
      assertThat(reopenedMismatchedLocal.analysisRun().runId().value()).isEqualTo(localRun);
      assertThat(reopenedMismatchedLocal.analysisRun().lifecycleState())
          .isEqualTo(org.sourceanalysis.app.runtime.AnalysisRunLifecycleState.FINISHED);
      assertThat(reopenedMismatchedLocal.canonicalJson())
          .isEqualTo(mismatchedLocalPersisted.canonicalJson());
      AnalysisRunOutput reopenedMismatchedLocalOutput =
          RunStoreBootstrap.reopenAnalysisRunOutput(store, AnalysisRunId.parse(localRun))
              .orElseThrow();
      assertThat(reopenedMismatchedLocalOutput.ontologyOutput().singleCheckpoint())
          .isEqualTo(firstRef);
      OntologyUseCheckpoint rereadLocalPublication =
          reader.reopenUses(firstRef, localPersisted.request().selectedSourceBasis());
      assertThat(rereadLocalPublication.verifiedCheckpointReceipt().moduleVersion())
          .isEqualTo("v4");
      assertThat(localInputs.scopeSelection().receiptSha256())
          .isNotEqualTo(mismatchedLocalInputs.scopeSelection().receiptSha256());
      assertThat(localInputs.selectedTaskRefs())
          .isNotEqualTo(mismatchedLocalInputs.selectedTaskRefs());

      Invocation rejectedCatalogStart =
          invokeFreshJvmWithTimeout(
              fixture.configFile(),
              environment,
              "start",
              "--target",
              "ontology-catalog",
              "--scope",
              "frontend-registered",
              "--include-entry",
              includedEntries.get(0),
              "--include-entry",
              includedEntries.get(1),
              "--prerequisite-run",
              localRun,
              "--max-starts",
              "10");
      assertThat(rejectedCatalogStart.exitCode()).isEqualTo(2);
      assertThat(rejectedCatalogStart.output()).isBlank();
      assertThat(rejectedCatalogStart.errors()).contains("CONFIGURATION_INVALID");
      assertThat(requestCount(capture))
          .as("scope-mismatched prior publication must be rejected before Provider dispatch")
          .isEqualTo(localTransportRequestCount);
    }
  }

  @org.junit.jupiter.params.ParameterizedTest
  @org.junit.jupiter.params.provider.ValueSource(booleans = {false, true})
  void scopedReferenceUsesPublishedLocalPriorsAndSharedBudget(boolean semantic)
      throws Exception {
    Path root = temporaryDirectory.resolve("scoped-reference-actual-stage-v4");
    OntologyConfiguredEntryTest.ConfigFixture fixture =
        OntologyConfiguredEntryTest.ConfigFixture.createComplete(root);
    addScopedStep06V4OutputPolicies(fixture.configFile());
    addScopedStep07V4OutputPolicies(fixture.configFile());

    Path codexHome = Files.createDirectories(root.resolve("codex-home"));
    Path capture = Files.createDirectories(root.resolve("transport-capture"));
    installActualTransport(fixture, capture);
    ObjectNode config = (ObjectNode) JSON.readTree(Files.readString(fixture.configFile()));
    if (semantic) selectSemanticUsePublication(config, root);
    config.with("ontology").putArray("selectedSingleTaskRefs");
    config.with("ontology").putArray("selectedPairTaskRefs");
    Files.write(fixture.configFile(), CODEC.encodeCanonical(config).copyToByteArray());
    Map<String, String> environment =
        Map.of("P11_CODEX_HOME", codexHome.toString(), "P11_CAPTURE_FAKE_STDERR", "1");
    List<String> includedEntries = EntryEvidenceCanonicalStoreContractTest.entryIds(2);

    Invocation localStart =
        invokeFreshJvmWithTimeout(
            fixture.configFile(),
            environment,
            "start",
            "--target",
            "ontology-single",
            "--scope",
            "frontend-registered",
            "--include-entry",
            includedEntries.get(0),
            "--include-entry",
            includedEntries.get(1),
            "--max-starts",
            "10");
    assertThat(localStart.exitCode()).as(localStart.errors()).isZero();
    assertThat(localStart.output()).contains("lifecycleState=QUEUED");
    String localRun = runId(localStart);

    Invocation localExecution =
        invokeFreshJvmWithTimeout(
            fixture.configFile(),
            environment,
            "execute-step",
            "--target",
            "ontology-single",
            "--run",
            localRun);
    assertThat(localExecution.exitCode()).as(localExecution.errors()).isZero();
    assertThat(localExecution.output()).contains("lifecycleState=FINISHED");

    PersistedAnalysisRunRequest localPersisted = reopenRequest(fixture.configFile(), localRun);
    ObjectNode localRequest =
        (ObjectNode) JSON.readTree(localPersisted.canonicalJson().copyToByteArray());
    assertThat(localRequest.path("schemaVersion").asText()).isEqualTo("analysis-run-request-v8");
    ObjectNode localFrozen = frozenFor(root.resolve("journal"), localPersisted.request());
    assertThat(localFrozen.path("schemaVersion").asText())
        .isEqualTo(semantic ? "ontology-execution-scoped-use-readings-with-source-validation" : "model-job-execution-config-v38");
    assertThat(localFrozen.path("modelEvidenceProjection").path("ruleVersion").asText())
        .isEqualTo("ontology-model-evidence-projection-v1");
    JsonNode localBudget = localFrozen.path("orchestration").path("budget");
    List<String> completeGeneratedEntryIds =
        textValues(localFrozen.path("orchestration").path("scope").path("receipt").path("entryIds"))
            .stream()
            .sorted()
            .toList();
    assertThat(completeGeneratedEntryIds)
        .containsExactlyElementsOf(includedEntries.stream().sorted().toList());
    String localSourceBasisSha256 =
        sha256(
            CODEC
                .encodeCanonical(
                    org.sourceanalysis.app.runtime.OntologyRuntimeCodec.encodeSelectedSourceBasis(
                        localPersisted.request().selectedSourceBasis()))
                .copyToByteArray());
    assertThat(localBudget.path("maxStarts").asInt()).isEqualTo(10);
    assertThat(localBudget.path("cohortMaxConcurrency").asInt()).isEqualTo(Math.min(8, 10));
    assertThat(localBudget.path("sourceBasisSha256").asText()).isEqualTo(localSourceBasisSha256);
    assertThat(textValues(localBudget.path("completeGeneratedEntryIds")))
        .containsExactlyElementsOf(completeGeneratedEntryIds);
    assertThat(localBudget.path("cohortId").asText()).matches("[0-9a-f]{64}");

    ModulePublicationReference localCheckpoint;
    String priorSourceKey;
    String priorManifestSha256;
    String priorOutcomeTaskRefsSha256;
    ObjectNode priorCheckpoint;
    Object configuration = configuredConfiguration(fixture.configFile());
    Object openedStores = configuredStores(configuration);
    try (AutoCloseable stores = (AutoCloseable) openedStores) {
      RunStoreHandle store = component(openedStores, "store", RunStoreHandle.class);
      AnalysisRunOutput localOutput =
          RunStoreBootstrap.reopenAnalysisRunOutput(store, AnalysisRunId.parse(localRun))
              .orElseThrow();
      assertThat(localOutput.ontologyOutput().kind().name()).isEqualTo("ONTOLOGY_SCOPED_SINGLE");
      localCheckpoint = localOutput.ontologyOutput().singleCheckpoint();
      assertThat(localCheckpoint).isNotNull();

      SelectedSourceBasis selectedSourceBasis = localPersisted.request().selectedSourceBasis();
      OntologyCheckpointReader reader =
          new OntologyCheckpointReader(
              component(openedStores, "outputModules", CanonicalModuleArtifactStore.class),
              component(openedStores, "evidenceSteps", CanonicalAnalysisStepArtifactStore.class),
              null,
              org.sourceanalysis.app.adapter.cli.OntologyConfiguredRuntime
                  .scopedProjectionVerifier(store, root.resolve("journal")));
      OntologyUseCheckpoint typedLocal = reader.reopenUses(localCheckpoint, selectedSourceBasis);
      assertThat(typedLocal.verifiedCheckpointReceipt().moduleVersion()).isEqualTo(semantic ? "ontology-use-readings-from-saved-materials" : "v4");
      List<OntologyUsePublishedOutcome> localOutcomes =
          typedLocal.publishedOutcomes().stream()
              .filter(outcome -> outcome.kind() == OntologyUseKind.LOCAL)
              .toList();
      assertThat(localOutcomes)
          .as("actual LOCAL publication must contain completed LOCAL outcomes")
          .isNotEmpty()
          .allSatisfy(OntologyUseConfiguredRuntimeTest::assertCompleteLocalOutcome);
      priorSourceKey = typedLocal.manifest().sourceKey();
      priorManifestSha256 = typedLocal.manifest().canonicalSha256();
      List<String> sortedOutcomeRefs =
          localOutcomes.stream().map(OntologyUsePublishedOutcome::taskRef).sorted().toList();
      priorOutcomeTaskRefsSha256 =
          sha256(CODEC.encodeCanonical(JSON.valueToTree(sortedOutcomeRefs)).copyToByteArray());
      priorCheckpoint = moduleReferenceJson(localCheckpoint);
      int localTransportRequestCount = requestCount(capture);
      assertThat(localTransportRequestCount)
          .as("actual LOCAL execution must have called the scripted Provider")
          .isGreaterThan(0);

      Invocation referenceStart =
          invokeFreshJvmWithTimeout(
              fixture.configFile(),
              environment,
              "start",
              "--target",
              "ontology-catalog",
              "--scope",
              "frontend-registered",
              "--reading-kind",
              "reference",
              "--include-entry",
              includedEntries.get(0),
              "--include-entry",
              includedEntries.get(1),
              "--prerequisite-run",
              localRun,
              "--max-starts",
              "10");
      assertThat(referenceStart.exitCode()).as(referenceStart.errors()).isZero();
      assertThat(referenceStart.output()).contains("lifecycleState=QUEUED");
      String referenceRun = runId(referenceStart);
      assertThat(referenceRun).isNotEqualTo(localRun);
      assertThat(requestCount(capture))
          .as("REFERENCE start must not dispatch a Provider request")
          .isEqualTo(localTransportRequestCount);

      PersistedAnalysisRunRequest referencePersisted =
          reopenRequest(fixture.configFile(), referenceRun);
      ObjectNode referenceRequest =
          (ObjectNode) JSON.readTree(referencePersisted.canonicalJson().copyToByteArray());
      assertThat(referenceRequest.path("schemaVersion").asText())
          .isEqualTo("analysis-run-request-v8");
      JsonNode referenceRequestInputs = referenceRequest.path("ontologyInputs");
      JsonNode referenceRequestScope = referenceRequestInputs.path("scopeSelection");
      assertThat(referenceRequestInputs.path("operation").asText()).isEqualTo("CATALOG");
      assertThat(referenceRequestScope.path("readingKind").asText()).isEqualTo("REFERENCE");
      assertThat(referenceRequestScope.path("receiptSha256").asText())
          .isEqualTo(
              localRequest
                  .path("ontologyInputs")
                  .path("scopeSelection")
                  .path("receiptSha256")
                  .asText());
      assertThat(referenceRequestScope.path("prerequisiteRuns")).hasSize(1);
      JsonNode prerequisite = referenceRequestScope.path("prerequisiteRuns").get(0);
      assertThat(prerequisite.path("runId").asText()).isEqualTo(localRun);
      assertThat(CODEC.encodeCanonical(prerequisite.path("checkpoint")))
          .isEqualTo(CODEC.encodeCanonical(priorCheckpoint));
      assertThat(prerequisite.path("sourceKey").asText()).isEqualTo(priorSourceKey);
      assertThat(prerequisite.path("useManifestSha256").asText()).isEqualTo(priorManifestSha256);
      assertThat(prerequisite.path("outcomeTaskRefsSha256").asText())
          .isEqualTo(priorOutcomeTaskRefsSha256);

      ObjectNode referenceFrozen = frozenFor(root.resolve("journal"), referencePersisted.request());
      assertThat(referenceFrozen.path("schemaVersion").asText())
          .isEqualTo(semantic ? "ontology-execution-scoped-use-readings-with-source-validation" : "model-job-execution-config-v38");
      assertThat(referenceFrozen.path("modelEvidenceProjection").path("ruleVersion").asText())
          .isEqualTo("ontology-model-evidence-projection-v1");
      JsonNode referenceOrchestration = referenceFrozen.path("orchestration");
      assertThat(referenceOrchestration.path("readingKind").asText()).isEqualTo("REFERENCE");
      assertThat(CODEC.encodeCanonical(referenceOrchestration.path("prerequisiteRuns")))
          .isEqualTo(CODEC.encodeCanonical(referenceRequestScope.path("prerequisiteRuns")));
      assertThat(referenceOrchestration.path("modelProtocol").asText())
          .isEqualTo("urn:sourceanalysis:ontology-reference-selected-endpoints-with-quotes");
      assertThat(
              referenceFrozen
                  .path("useExecution")
                  .path("executionBinding")
                  .path("serviceTier")
                  .asText())
          .isEqualTo("default");
      JsonNode referenceResources = referenceFrozen.path("useExecution").path("resourceDigests");
      for (String resource :
          List.of("use-first-v2/reference.zh.txt", "use-first-v2/output-contract.zh.txt", "selected-endpoints/reference.zh.txt")) {
        assertThat(referenceResources.path(resource).asText())
            .as(resource)
            .isEqualTo(sha256(classpathResourceBytes(resource)));
      }
      assertThat(referenceResources.path("schemaBundleSha256").asText()).matches("[0-9a-f]{64}");

      JsonNode referenceBudget = referenceOrchestration.path("budget");
      String referencePublicSourceBasisSha256 =
          sha256(
              CODEC
                  .encodeCanonical(
                      org.sourceanalysis.app.runtime.OntologyRuntimeCodec.encodeSelectedSourceBasis(
                          referencePersisted.request().selectedSourceBasis()))
                  .copyToByteArray());
      assertThat(referencePublicSourceBasisSha256).isEqualTo(localSourceBasisSha256);
      assertThat(referenceBudget.path("maxStarts").asInt()).isEqualTo(10);
      assertThat(referenceBudget.path("cohortMaxConcurrency").asInt()).isEqualTo(Math.min(8, 10));
      assertThat(referenceBudget.path("sourceBasisSha256").asText())
          .isEqualTo(localBudget.path("sourceBasisSha256").asText());
      assertThat(textValues(referenceBudget.path("completeGeneratedEntryIds")))
          .containsExactlyElementsOf(completeGeneratedEntryIds);
      assertThat(
              textValues(
                  referenceFrozen
                      .path("orchestration")
                      .path("scope")
                      .path("receipt")
                      .path("entryIds")))
          .containsExactlyElementsOf(completeGeneratedEntryIds);
      assertThat(referenceBudget.path("cohortId").asText())
          .isEqualTo(localBudget.path("cohortId").asText());

      List<String> finalTaskRefs = textValues(referenceRequestInputs.path("selectedTaskRefs"));
      UseTaskManifest nativeManifest =
          UseTaskManifest.reopen(
              (ObjectNode) referenceFrozen.path("useExecution").path("useManifest"));
      Set<String> expectedReferenceStageRefs = new TreeSet<>();
      for (String taskRef : finalTaskRefs) {
        UseTaskManifest.Task task = nativeManifest.task(taskRef);
        if (task.kind() == OntologyUseKind.REFERENCE) {
          expectedReferenceStageRefs.add(taskRef);
          assertThat(task.dependencyTaskRefs())
              .as("REFERENCE task must declare its exact LOCAL prerequisites: " + taskRef)
              .isNotEmpty();
          assertThat(task.dependencyTaskRefs())
              .allSatisfy(
                  dependencyRef ->
                      assertThat(nativeManifest.task(dependencyRef).kind())
                          .isEqualTo(OntologyUseKind.LOCAL));
        }
      }
      assertThat(expectedReferenceStageRefs)
          .as("complete ConfigFixture has no selected REFERENCE task in its saved native manifest")
          .isNotEmpty();
      assertThat(textValues(referenceFrozen.path("selectedScope").path("taskRefs")))
          .containsExactlyInAnyOrderElementsOf(finalTaskRefs);
      assertThat(textValues(referenceFrozen.path("useExecution").path("expandedTaskRefs")))
          .containsExactlyInAnyOrderElementsOf(finalTaskRefs);

      Invocation referenceExecution =
          invokeFreshJvmWithTimeout(
              fixture.configFile(),
              environment,
              "execute-step",
              "--target",
              "ontology-catalog",
              "--run",
              referenceRun);
      assertThat(referenceExecution.exitCode()).as(referenceExecution.errors()).isZero();
      assertThat(referenceExecution.output()).contains("lifecycleState=FINISHED");

      int referenceTransportRequestCount = requestCount(capture);
      assertThat(referenceTransportRequestCount).isGreaterThan(localTransportRequestCount);
      Set<String> sentReferenceTaskRefs = new TreeSet<>();
      for (int index = localTransportRequestCount + 1;
          index <= referenceTransportRequestCount;
          index++) {
        List<String> arguments =
            Files.readAllLines(capture.resolve("exec-" + index + ".args"), StandardCharsets.UTF_8);
        int normalTierIndex = arguments.indexOf("service_tier=\"default\"");
        int disableFastModeIndex = arguments.indexOf("--disable");
        assertThat(normalTierIndex).isGreaterThan(arguments.indexOf("exec"));
        assertThat(arguments.get(normalTierIndex - 1)).isEqualTo("--config");
        assertThat(arguments.stream().filter("service_tier=\"default\""::equals).count())
            .isEqualTo(1);
        assertThat(arguments).doesNotContain("service_tier=\"fast\"", "--enable");
        assertThat(disableFastModeIndex).isGreaterThan(normalTierIndex);
        assertThat(arguments.get(disableFastModeIndex + 1)).isEqualTo("fast_mode");
        assertThat(arguments.stream().filter("fast_mode"::equals).count()).isEqualTo(1);
        JsonNode input =
            structuredInput(
                Files.readString(
                    capture.resolve("exec-" + index + ".prompt"), StandardCharsets.UTF_8));
        assertThat(input.path("schemaVersion").asText()).isEqualTo("ontology-use-input-v2");
        JsonNode inputTask = input.path("task");
        assertThat(inputTask.path("kind").asText()).isEqualTo("REFERENCE");
        String taskRef = inputTask.path("taskRef").asText();
        assertThat(expectedReferenceStageRefs).contains(taskRef);
        assertThat(input.path("taskPrerequisites").isArray()).isTrue();
        List<String> expectedDependencies = nativeManifest.task(taskRef).dependencyTaskRefs();
        Set<String> actualDependencyRefs = new TreeSet<>();
        for (JsonNode taskPrerequisite : input.path("taskPrerequisites")) {
          String dependencyRef = taskPrerequisite.path("taskRef").asText();
          assertThat(dependencyRef).isNotBlank();
          assertThat(actualDependencyRefs.add(dependencyRef))
              .as("duplicate task prerequisite for " + taskRef)
              .isTrue();
          assertThat(taskPrerequisite.path("kind").asText()).isEqualTo("LOCAL");
        }
        assertThat(actualDependencyRefs)
            .as("task prerequisites must be the manifest-declared dependencies only: " + taskRef)
            .containsExactlyInAnyOrderElementsOf(expectedDependencies);
        JsonNode schema =
            JSON.readTree(
                Files.readString(
                    capture.resolve("exec-" + index + ".schema"), StandardCharsets.UTF_8));
        assertThat(schema.path("$id").asText())
            .isEqualTo("urn:sourceanalysis:ontology-reference-selected-endpoints-with-quotes");
        assertThat(schema.path("properties").path("taskRef").path("const").asText())
            .isEqualTo(taskRef);
        assertThat(schema.path("properties").path("kind").path("const").asText())
            .isEqualTo("REFERENCE");
        sentReferenceTaskRefs.add(taskRef);
      }
      assertThat(sentReferenceTaskRefs)
          .containsExactlyInAnyOrderElementsOf(expectedReferenceStageRefs);

      AnalysisRunOutput referenceOutput =
          RunStoreBootstrap.reopenAnalysisRunOutput(store, AnalysisRunId.parse(referenceRun))
              .orElseThrow();
      assertThat(referenceOutput.ontologyOutput().kind().name())
          .isEqualTo("ONTOLOGY_SCOPED_CATALOG");
      assertThat(referenceOutput.ontologyOutput().singleCheckpoint()).isNull();
      ModulePublicationReference referenceCheckpoint =
          referenceOutput.ontologyOutput().catalogCheckpoint();
      assertThat(referenceCheckpoint).isNotNull();
      assertThat(referenceCheckpoint.address()).isInstanceOf(AnalysisStepModuleAddress.class);
      AnalysisStepModuleAddress referenceAddress =
          (AnalysisStepModuleAddress) referenceCheckpoint.address();
      assertThat(referenceAddress.analysisStepKey())
          .isEqualTo(AnalysisStepKey.REPOSITORY_KNOWLEDGE);
      assertThat(referenceAddress.moduleNumber()).isEqualTo(6);
      assertThat(referenceAddress.moduleKey()).isEqualTo("ontology-catalog-publisher");

      ReopenedModulePublication reopened =
          component(openedStores, "outputModules", CanonicalModuleArtifactStore.class)
              .reopen(referenceCheckpoint);
      assertThat(reopened.receipt().moduleVersion()).isEqualTo(semantic ? "ontology-use-readings-from-saved-materials" : "v4");
      assertThat(reopened.payloads())
          .extracting(payload -> payload.descriptor().fileName())
          .containsExactlyInAnyOrder(
              "ontology-catalog.json",
              "ontology-pair-results.jsonl",
              "ontology-coverage.json",
              "ontology-source-map.jsonl",
              "ontology-admission.json");
      assertThat(reopened.payloads())
          .extracting(payload -> payload.descriptor().schemaVersion())
          .containsExactlyInAnyOrder(
              semanticUseSchema("ontology-use-catalog-v2", semantic),
              semanticUseSchema("ontology-use-round-result-v2", semantic),
              semanticUseSchema("ontology-use-coverage-v2", semantic),
              semanticUseSchema("ontology-use-source-map-v2", semantic),
              semanticUseSchema("ontology-use-admission-v2", semantic));

      Map<String, JsonNode> documents = payloadDocuments(reopened);
      JsonNode catalog = documents.get("ontology-catalog.json");
      assertThat(catalog.path("schemaVersion").asText()).isEqualTo(semanticUseSchema("ontology-use-catalog-v2", semantic));
      assertThat(catalog.path("readingKind").asText()).isEqualTo("REFERENCE");
      assertThat(catalog.path("operation").asText()).isEqualTo("CATALOG");
      assertThat(catalog.path("firstCheckpoint").isNull()).isTrue();
      assertThat(CODEC.encodeCanonical(catalog.path("prerequisiteRuns")))
          .isEqualTo(CODEC.encodeCanonical(referenceRequestScope.path("prerequisiteRuns")));
      assertThat(catalog.path("selectedScopeSha256").asText())
          .isEqualTo(
              sha256(
                  CODEC
                      .encodeCanonical(JSON.valueToTree(expectedReferenceStageRefs))
                      .copyToByteArray()));

      List<JsonNode> resultRecords = jsonlRecords(reopened, "ontology-pair-results.jsonl");
      assertThat(resultRecords).hasSize(expectedReferenceStageRefs.size() + 1);
      JsonNode resultContext = resultRecords.get(0).path("context");
      assertThat(resultContext.path("readingKind").asText()).isEqualTo("REFERENCE");
      assertThat(CODEC.encodeCanonical(resultContext.path("prerequisiteRuns")))
          .isEqualTo(CODEC.encodeCanonical(referenceRequestScope.path("prerequisiteRuns")));
      assertThat(textValues(resultContext.path("selectedTaskRefs")))
          .containsExactlyInAnyOrderElementsOf(expectedReferenceStageRefs);
      for (JsonNode row : resultRecords.subList(1, resultRecords.size())) {
        assertThat(row.path("outcome").path("kind").asText()).isEqualTo("REFERENCE");
        assertThat(expectedReferenceStageRefs)
            .contains(row.path("outcome").path("taskRef").asText());
      }
      JsonNode coverage = documents.get("ontology-coverage.json");
      assertThat(coverage.path("readingKind").asText()).isEqualTo("REFERENCE");
      assertThat(coverage.path("operation").asText()).isEqualTo("CATALOG");
      assertThat(coverage.path("firstCheckpoint").isNull()).isTrue();
      assertThat(textValues(coverage.path("selectedScope").path("stageTaskRefs")))
          .containsExactlyInAnyOrderElementsOf(expectedReferenceStageRefs);

      List<JsonNode> referenceSourceMapRecords =
          jsonlRecords(reopened, "ontology-source-map.jsonl");
      JsonNode referenceSourceMapContext = referenceSourceMapRecords.get(0).path("context");
      OntologyScopedCatalogCheckpoint typedReference =
          reader.reopenScopedCatalog(
              referenceCheckpoint, referencePersisted.request().selectedSourceBasis());
      assertThat(typedReference.manifest().sourceKey()).isEqualTo(nativeManifest.sourceKey());
      assertThat(typedReference.manifest().canonicalSha256())
          .isEqualTo(nativeManifest.canonicalSha256());
      assertThat(referenceSourceMapContext.path("sourceKey").asText())
          .isEqualTo(typedReference.manifest().sourceKey());
      assertThat(referenceSourceMapContext.path("manifestSha256").asText())
          .isEqualTo(typedReference.manifest().canonicalSha256());
      assertThat(typedReference.publishedOutcomes())
          .extracting(OntologyUsePublishedOutcome::taskRef)
          .containsExactlyInAnyOrderElementsOf(expectedReferenceStageRefs);
      String referenceFakeStderrDiagnostic =
          collectReferenceFakeStderrDiagnostic(
              capture, localTransportRequestCount + 1, referenceTransportRequestCount);
      assertThat(typedReference.publishedOutcomes())
          .allSatisfy(
              outcome -> {
                assertThat(outcome.toJson().path("schemaVersion").asText())
                    .isEqualTo(OntologyUsePublishedOutcome.VERSION);
                assertThat(outcome.kind()).isEqualTo(OntologyUseKind.REFERENCE);
                assertThat(outcome.response())
                    .as(
                        "missing response: taskRef=%s, status=%s, validationDiagnosticCodes=%s, rawCaptureStatus=%s, fakeStderr=%s",
                        outcome.taskRef(),
                        outcome.status(),
                        StreamSupport.stream(
                                outcome.validation().path("diagnostics").spliterator(), false)
                            .map(diagnostic -> diagnostic.path("code").asText())
                            .toList(),
                        outcome.completeMetadata().path("rawCaptureStatus").asText("<absent>"),
                        referenceFakeStderrDiagnostic)
                    .isPresent();
                assertThat(outcome.response().orElseThrow().schemaVersion())
                    .isEqualTo("urn:sourceanalysis:ontology-reference-selected-endpoints-with-quotes");
                assertThat(outcome.outputSchema().path("$id").asText())
                    .isEqualTo("urn:sourceanalysis:ontology-reference-selected-endpoints-with-quotes");
              });
      assertThat(typedReference.verifiedScopedSelection()).isNotNull();
      assertThat(typedReference.verifiedScopedSelection().scopeReceiptSha256())
          .isEqualTo(referenceRequestScope.path("receiptSha256").asText());
      assertThat(typedReference.verifiedScopedSelection().finalTaskRefs())
          .containsExactlyInAnyOrderElementsOf(finalTaskRefs);
      assertThat(typedReference.verifiedScopedSelection().stageTaskRefs())
          .containsExactlyInAnyOrderElementsOf(expectedReferenceStageRefs);
      assertThat(typedReference.verifiedScopedSelection().readingKind())
          .isEqualTo(OntologyUseKind.REFERENCE);
      assertThat(typedReference.prerequisiteRuns())
          .isEqualTo(
              referencePersisted.request().ontologyInputs().scopeSelection().prerequisiteRuns());
      assertThat(typedReference.sourceBasis())
          .isEqualTo(referencePersisted.request().selectedSourceBasis());
      assertThat(typedReference.checkpoint()).isEqualTo(referenceCheckpoint);
      assertThat(typedReference.verifiedCheckpointReceipt().moduleVersion()).isEqualTo(semantic ? "ontology-use-readings-from-saved-materials" : "v4");
      assertThat(typedReference.verifiedEvidenceReceipt()).isNotNull();
      assertThat(typedReference.verifiedPayloads()).hasSize(5);
      assertThatThrownBy(
              () ->
                  reader.reopenScopedComputation(
                      referenceCheckpoint, referencePersisted.request().selectedSourceBasis()))
          .isInstanceOf(IllegalArgumentException.class);
      assertSavedUseReadingsFeedNonemptyRefinement(
          "reference",
          fixture,
          root,
          capture,
          environment,
          referenceRun,
          referenceCheckpoint,
          localPersisted.request().selectedSourceBasis(),
          OntologyUseKind.REFERENCE);
    }
  }

  @Test
  void scopedBusinessBindingConsumesNonemptyBindingsFromActualR3Publication()
      throws Exception {
    V16ReferenceChain chain =
        executePartialV16ReferenceChain(
            "scoped-business-binding-actual-r3-nonempty", true);
    String businessTaskRef = chain.plan().businessTaskRef();
    PersistedAnalysisRunRequest referencePersisted =
        reopenRequest(chain.fixture().configFile(), chain.referenceRun());
    ObjectNode referenceFrozen =
        frozenFor(chain.root().resolve("journal"), referencePersisted.request());
    UseTaskManifest manifest =
        UseTaskManifest.reopen(
            (ObjectNode) referenceFrozen.path("useExecution").path("useManifest"));
    UseTaskManifest.Task businessTask = manifest.task(businessTaskRef);
    assertThat(businessTask.kind()).isEqualTo(OntologyUseKind.BUSINESS_BINDING);
    assertThat(businessTask.recipe().path("kindVariant").asText())
        .isEqualTo("GENERAL_LINK");
    List<String> referenceDependencies =
        businessTask.dependencyTaskRefs().stream()
            .filter(ref -> manifest.task(ref).kind() == OntologyUseKind.REFERENCE)
            .sorted()
            .toList();
    assertThat(referenceDependencies).isNotEmpty();
    assertThat(chain.plan().referenceTaskRefs()).containsAll(referenceDependencies);

    String referenceTaskRef = referenceDependencies.get(0);
    ObjectNode referenceRow =
        publishedReferenceResultRow(chain, chain.referenceRun(), referenceTaskRef);
    assertPublishedV3ReferenceOutcome(referenceRow, referenceTaskRef);
    assertThat(referenceRow.path("outcome").path("outputSchema").path("$id").asText())
        .isEqualTo("urn:sourceanalysis:ontology-reference-response-v3");
    assertThat(referenceRow.path("outcome").path("response").path("kindVariant").asText())
        .isEqualTo("GENERAL_LINK");

    String computationRun = null;
    int providerCallsBeforeComputation = requestCount(chain.capture());
    if (!chain.plan().computationTaskRefs().isEmpty()) {
      List<String> computationOptions =
          scopedCatalogStartOptions(
              chain.includedEntries(),
              "computation",
              List.of(),
              chain.plan().computationTaskRefs());
      Invocation computationStart =
          invokeScopedCatalogFreshJvm(
              chain.fixture().configFile(),
              chain.environment(),
              chain.frontendFrameworkHome(),
              "start",
              computationOptions.toArray(String[]::new));
      assertThat(computationStart.exitCode()).as(computationStart.errors()).isZero();
      assertThat(computationStart.output()).contains("lifecycleState=QUEUED");
      computationRun = runId(computationStart);
      assertThat(requestCount(chain.capture())).isEqualTo(providerCallsBeforeComputation);
      Invocation computationExecution =
          invokeScopedCatalogFreshJvm(
              chain.fixture().configFile(),
              chain.environment(),
              chain.frontendFrameworkHome(),
              "execute-step",
              "--target",
              "ontology-catalog",
              "--run",
              computationRun);
      assertThat(computationExecution.exitCode()).as(computationExecution.errors()).isZero();
      assertThat(computationExecution.output()).contains("lifecycleState=FINISHED");
      assertThat(requestCount(chain.capture()) - providerCallsBeforeComputation)
          .isEqualTo(chain.plan().computationTaskRefs().size());
    }

    List<String> businessPriors = new ArrayList<>(List.of(chain.localRun(), chain.referenceRun()));
    if (computationRun != null) businessPriors.add(computationRun);
    List<String> businessOptions =
        scopedCatalogStartOptions(
            chain.includedEntries(),
            "business-binding",
            businessPriors,
            List.of(businessTaskRef));
    int providerCallsBeforeBusiness = requestCount(chain.capture());
    Invocation businessStart =
        invokeScopedCatalogFreshJvm(
            chain.fixture().configFile(),
            chain.environment(),
            chain.frontendFrameworkHome(),
            "start",
            businessOptions.toArray(String[]::new));
    assertThat(businessStart.exitCode()).as(businessStart.errors()).isZero();
    assertThat(businessStart.output()).contains("lifecycleState=QUEUED");
    String businessRun = runId(businessStart);
    assertThat(requestCount(chain.capture())).isEqualTo(providerCallsBeforeBusiness);

    PersistedAnalysisRunRequest businessPersisted =
        reopenRequest(chain.fixture().configFile(), businessRun);
    ObjectNode businessFrozen =
        frozenFor(chain.root().resolve("journal"), businessPersisted.request());
    assertThat(businessFrozen.path("orchestration").path("readingKind").asText())
        .isEqualTo("BUSINESS_BINDING");
    assertThat(
            textValues(
                businessFrozen.path("orchestration").path("scope").path("affectedTaskRefs")))
        .containsExactly(businessTaskRef);
    assertThat(businessPersisted.request().selectedSourceBasis())
        .isEqualTo(referencePersisted.request().selectedSourceBasis());

    Invocation businessExecution =
        invokeScopedCatalogFreshJvm(
            chain.fixture().configFile(),
            chain.environment(),
            chain.frontendFrameworkHome(),
            "execute-step",
            "--target",
            "ontology-catalog",
            "--run",
            businessRun);
    assertThat(businessExecution.exitCode()).as(businessExecution.errors()).isZero();
    assertThat(businessExecution.output()).contains("lifecycleState=FINISHED");
    int providerCallsAfterBusiness = requestCount(chain.capture());
    assertThat(providerCallsAfterBusiness).isEqualTo(providerCallsBeforeBusiness + 1);

    JsonNode businessInput =
        structuredInput(
            Files.readString(
                chain.capture().resolve("exec-" + providerCallsAfterBusiness + ".prompt"),
                StandardCharsets.UTF_8));
    assertThat(businessInput.path("task").path("taskRef").asText()).isEqualTo(businessTaskRef);
    assertThat(businessInput.path("task").path("kindVariant").asText())
        .isEqualTo("GENERAL_LINK");
    JsonNode availableBindings = businessInput.path("availableBindings");
    assertThat(availableBindings.isObject()).isTrue();
    assertThat(availableBindings.size()).isGreaterThan(0);
    Map<String, JsonNode> prerequisiteSnapshots = new HashMap<>();
    businessInput.path("taskPrerequisites").forEach(
        snapshot -> prerequisiteSnapshots.put(snapshot.path("taskRef").asText(), snapshot));
    assertThat(prerequisiteSnapshots.keySet())
        .containsExactlyInAnyOrderElementsOf(businessTask.dependencyTaskRefs());
    int validatedBindingCount = 0;
    var bindings = availableBindings.fields();
    while (bindings.hasNext()) {
      JsonNode binding = bindings.next().getValue();
      JsonNode relationRef = binding.path("relationRef");
      JsonNode referenceSnapshot = prerequisiteSnapshots.get(relationRef.path("taskRef").asText());
      assertThat(referenceSnapshot).isNotNull();
      assertThat(referenceSnapshot.path("kind").asText()).isEqualTo("REFERENCE");
      assertThat(referenceSnapshot.path("response").path("kindVariant").asText())
          .isEqualTo("GENERAL_LINK");
      assertThat(
              StreamSupport.stream(
                      referenceSnapshot.path("validReferences").spliterator(), false)
                  .anyMatch(relationRef::equals))
          .isTrue();
      JsonNode relation = referenceSnapshot.path("response").at(relationRef.path("path").asText());
      assertThat(relation.isObject()).isTrue();
      ObjectNode publishedReference =
          publishedReferenceResultRow(chain, chain.referenceRun(), relationRef.path("taskRef").asText());
      JsonNode resolution =
          publishedReference.path("programResolution").path("relations").path(relationRef.path("path").asText());
      assertThat(resolution.isObject())
          .as("the saved R3 program resolution carries the typed relation endpoints")
          .isTrue();
      JsonNode fromEntityRef = resolution.path("fromEntityRef");
      JsonNode toEntityRef = resolution.path("toEntityRef");
      assertThat(fromEntityRef.isObject()).isTrue();
      assertThat(toEntityRef.isObject()).isTrue();
      List<String> ownerSlots = new ArrayList<>();
      binding.path("owners").fieldNames().forEachRemaining(ownerSlots::add);
      assertThat(ownerSlots).containsExactlyInAnyOrder("LEFT", "RIGHT");
      Set<JsonNode> owners = new HashSet<>();
      binding.path("owners").elements().forEachRemaining(owners::add);
      Set<JsonNode> endpoints = new HashSet<>();
      endpoints.add(fromEntityRef);
      endpoints.add(toEntityRef);
      assertThat(owners).containsExactlyInAnyOrderElementsOf(endpoints);
      validatedBindingCount++;
    }
    assertThat(validatedBindingCount).isGreaterThan(0);

    Object configuration = configuredConfiguration(chain.fixture().configFile());
    Object openedStores = configuredStores(configuration);
    try (AutoCloseable stores = (AutoCloseable) openedStores) {
      RunStoreHandle runStore = component(openedStores, "store", RunStoreHandle.class);
      AnalysisRunOutput output =
          RunStoreBootstrap.reopenAnalysisRunOutput(runStore, AnalysisRunId.parse(businessRun))
              .orElseThrow();
      ModulePublicationReference businessCheckpoint = output.ontologyOutput().catalogCheckpoint();
      assertThat(businessCheckpoint).isNotNull();
      OntologyScopedCatalogCheckpoint fresh =
          sourceAwareCheckpointReader(openedStores, chain.fixture().configFile())
              .reopenScopedCatalog(
                  businessCheckpoint, businessPersisted.request().selectedSourceBasis());
      assertThat(fresh.verifiedCheckpointReceipt().moduleVersion()).isEqualTo("v9");
      assertThat(fresh.verifiedScopedSelection().readingKind())
          .isEqualTo(OntologyUseKind.BUSINESS_BINDING);
      assertThat(fresh.verifiedScopedSelection().stageTaskRefs())
          .containsExactly(businessTaskRef);
      OntologyUsePublishedOutcome businessOutcome =
          fresh.publishedOutcomes().stream()
              .filter(outcome -> businessTaskRef.equals(outcome.taskRef()))
              .findFirst()
              .orElseThrow();
      assertThat(businessOutcome.status()).isEqualTo(OntologyUseJobOutcome.Status.SUCCEEDED);
      assertThat(businessOutcome.sourceMap().path("availableBindings").size())
          .isEqualTo(validatedBindingCount);
    }
    assertThat(requestCount(chain.capture())).isEqualTo(providerCallsAfterBusiness);
  }

  @Test
  void scopedBusinessBindingExecutesFromActualLocalReferenceAndComputationPublications()
      throws Exception {
    runScopedBusinessBindingActualPrerequisiteStage(
        "scoped-business-binding-actual-stage-v4", false);
  }

  @Test
  void semanticBusinessBindingConsumesPublishedLocalReferenceAndComputation() throws Exception {
    runScopedBusinessBindingActualPrerequisiteStage("semantic-binding-stage", false, true);
  }

  @Test
  void scopedAffectedDedicatedBusinessBindingBlocksEmptyValidatedBindings()
      throws Exception {
    runScopedBusinessBindingActualPrerequisiteStage(
        "scoped-business-binding-affected-v16-v9", true);
  }

  private void runScopedBusinessBindingActualPrerequisiteStage(
      String temporaryDirectoryName, boolean affectedBusinessSubsets) throws Exception {
    runScopedBusinessBindingActualPrerequisiteStage(temporaryDirectoryName, affectedBusinessSubsets, false);
  }

  private void runScopedBusinessBindingActualPrerequisiteStage(
      String temporaryDirectoryName, boolean affectedBusinessSubsets, boolean semantic) throws Exception {
    Path root = temporaryDirectory.resolve(temporaryDirectoryName);
    OntologyConfiguredEntryTest.ConfigFixture fixture =
        OntologyConfiguredEntryTest.ConfigFixture.createComplete(root);
    if (affectedBusinessSubsets) {
      ObjectNode configured = (ObjectNode) JSON.readTree(Files.readString(fixture.configFile()));
      Path outputPolicy = Path.of(configured.path("policies").path("output").asText());
      Files.write(outputPolicy, OntologyP09StorageFixture.affectedCatalogV9PolicyRegistryBytes());
      addScopedStep06V4OutputPolicies(fixture.configFile());
    } else {
      addScopedStep06V4OutputPolicies(fixture.configFile());
      addScopedStep07V4OutputPolicies(fixture.configFile());
    }

    Path codexHome = Files.createDirectories(root.resolve("codex-home"));
    Path capture = Files.createDirectories(root.resolve("transport-capture"));
    installActualTransport(fixture, capture);
    ObjectNode config = (ObjectNode) JSON.readTree(Files.readString(fixture.configFile()));
    if (semantic) selectSemanticUsePublication(config, root);
    config.with("ontology").putArray("selectedSingleTaskRefs");
    config.with("ontology").putArray("selectedPairTaskRefs");
    Files.write(fixture.configFile(), CODEC.encodeCanonical(config).copyToByteArray());
    Map<String, String> environment =
        Map.of("P11_CODEX_HOME", codexHome.toString(), "P11_CAPTURE_FAKE_STDERR", "1");
    List<String> includedEntries = EntryEvidenceCanonicalStoreContractTest.entryIds(2);
    String maxStarts = "64";

    Invocation localStart =
        invokeFreshJvmWithTimeout(
            fixture.configFile(),
            environment,
            "start",
            "--target",
            "ontology-single",
            "--scope",
            "frontend-registered",
            "--include-entry",
            includedEntries.get(0),
            "--include-entry",
            includedEntries.get(1),
            "--max-starts",
            maxStarts);
    assertThat(localStart.exitCode()).as(localStart.errors()).isZero();
    assertThat(localStart.output()).contains("lifecycleState=QUEUED");
    String localRun = runId(localStart);
    Invocation localExecution =
        invokeFreshJvmWithTimeout(
            fixture.configFile(),
            environment,
            "execute-step",
            "--target",
            "ontology-single",
            "--run",
            localRun);
    assertThat(localExecution.exitCode()).as(localExecution.errors()).isZero();
    assertThat(localExecution.output()).contains("lifecycleState=FINISHED");

    PersistedAnalysisRunRequest localPersisted = reopenRequest(fixture.configFile(), localRun);
    ObjectNode localRequest =
        (ObjectNode) JSON.readTree(localPersisted.canonicalJson().copyToByteArray());
    ObjectNode localFrozen = frozenFor(root.resolve("journal"), localPersisted.request());

    Invocation referenceStart =
        invokeFreshJvmWithTimeout(
            fixture.configFile(),
            environment,
            "start",
            "--target",
            "ontology-catalog",
            "--scope",
            "frontend-registered",
            "--reading-kind",
            "reference",
            "--include-entry",
            includedEntries.get(0),
            "--include-entry",
            includedEntries.get(1),
            "--prerequisite-run",
            localRun,
            "--max-starts",
            maxStarts);
    assertThat(referenceStart.exitCode()).as(referenceStart.errors()).isZero();
    assertThat(referenceStart.output()).contains("lifecycleState=QUEUED");
    String referenceRun = runId(referenceStart);
    Invocation referenceExecution =
        invokeFreshJvmWithTimeout(
            fixture.configFile(),
            environment,
            "execute-step",
            "--target",
            "ontology-catalog",
            "--run",
            referenceRun);
    assertThat(referenceExecution.exitCode()).as(referenceExecution.errors()).isZero();
    assertThat(referenceExecution.output()).contains("lifecycleState=FINISHED");
    PersistedAnalysisRunRequest referencePersisted =
        reopenRequest(fixture.configFile(), referenceRun);

    Invocation computationStart =
        invokeFreshJvmWithTimeout(
            fixture.configFile(),
            environment,
            "start",
            "--target",
            "ontology-catalog",
            "--scope",
            "frontend-registered",
            "--reading-kind",
            "computation",
            "--include-entry",
            includedEntries.get(0),
            "--include-entry",
            includedEntries.get(1),
            "--max-starts",
            maxStarts);
    assertThat(computationStart.exitCode()).as(computationStart.errors()).isZero();
    assertThat(computationStart.output()).contains("lifecycleState=QUEUED");
    String computationRun = runId(computationStart);
    Invocation computationExecution =
        invokeFreshJvmWithTimeout(
            fixture.configFile(),
            environment,
            "execute-step",
            "--target",
            "ontology-catalog",
            "--run",
            computationRun);
    assertThat(computationExecution.exitCode()).as(computationExecution.errors()).isZero();
    assertThat(computationExecution.output()).contains("lifecycleState=FINISHED");
    PersistedAnalysisRunRequest computationPersisted =
        reopenRequest(fixture.configFile(), computationRun);

    ModulePublicationReference localCheckpoint;
    ModulePublicationReference referenceCheckpoint;
    ModulePublicationReference computationCheckpoint;
    UseTaskManifest nativeManifest;
    List<OntologyUsePublishedOutcome> localOutcomes;
    String sourceKey;
    String manifestSha256;
    String localOutcomeTaskRefsSha256;
    String referenceOutcomeTaskRefsSha256;
    String computationOutcomeTaskRefsSha256;
    ObjectNode localBudget = localFrozen.path("orchestration").path("budget").deepCopy();
    Object configuration = configuredConfiguration(fixture.configFile());
    Object openedStores = configuredStores(configuration);
    try (AutoCloseable stores = (AutoCloseable) openedStores) {
      RunStoreHandle store = component(openedStores, "store", RunStoreHandle.class);
      AnalysisRunOutput localOutput =
          RunStoreBootstrap.reopenAnalysisRunOutput(store, AnalysisRunId.parse(localRun))
              .orElseThrow();
      AnalysisRunOutput referenceOutput =
          RunStoreBootstrap.reopenAnalysisRunOutput(store, AnalysisRunId.parse(referenceRun))
              .orElseThrow();
      AnalysisRunOutput computationOutput =
          RunStoreBootstrap.reopenAnalysisRunOutput(store, AnalysisRunId.parse(computationRun))
              .orElseThrow();
      localCheckpoint = localOutput.ontologyOutput().singleCheckpoint();
      referenceCheckpoint = referenceOutput.ontologyOutput().catalogCheckpoint();
      computationCheckpoint = computationOutput.ontologyOutput().catalogCheckpoint();
      assertThat(localCheckpoint).isNotNull();
      assertThat(referenceCheckpoint).isNotNull();
      assertThat(computationCheckpoint).isNotNull();

      SelectedSourceBasis selectedSourceBasis = localPersisted.request().selectedSourceBasis();
      assertThat(referencePersisted.request().selectedSourceBasis()).isEqualTo(selectedSourceBasis);
      assertThat(computationPersisted.request().selectedSourceBasis())
          .isEqualTo(selectedSourceBasis);
      OntologyCheckpointReader reader =
          new OntologyCheckpointReader(
              component(openedStores, "outputModules", CanonicalModuleArtifactStore.class),
              component(openedStores, "evidenceSteps", CanonicalAnalysisStepArtifactStore.class),
              null,
              org.sourceanalysis.app.adapter.cli.OntologyConfiguredRuntime
                  .scopedProjectionVerifier(store, root.resolve("journal")));
      OntologyUseCheckpoint verifiedLocal = reader.reopenUses(localCheckpoint, selectedSourceBasis);
      OntologyScopedCatalogCheckpoint verifiedReference =
          reader.reopenScopedCatalog(referenceCheckpoint, selectedSourceBasis);
      OntologyScopedComputationCheckpoint verifiedComputation =
          reader.reopenScopedComputation(computationCheckpoint, selectedSourceBasis);
      assertThat(verifiedLocal.verifiedCheckpointReceipt().moduleVersion()).isEqualTo(semantic ? "ontology-use-readings-from-saved-materials" : "v4");
      assertThat(verifiedReference.verifiedCheckpointReceipt().moduleVersion()).isEqualTo(semantic ? "ontology-use-readings-from-saved-materials" : "v4");
      assertThat(verifiedComputation.verifiedCheckpointReceipt().moduleVersion()).isEqualTo(semantic ? "ontology-use-readings-from-saved-materials" : "v4");
      assertThat(verifiedLocal.publishedOutcomes()).isNotEmpty();
      assertThat(verifiedReference.publishedOutcomes()).isNotEmpty();
      assertThat(verifiedComputation.publishedOutcomes()).isNotEmpty();
      assertThat(verifiedLocal.sourceBasis()).isEqualTo(selectedSourceBasis);
      assertThat(verifiedReference.sourceBasis()).isEqualTo(selectedSourceBasis);
      assertThat(verifiedComputation.sourceBasis()).isEqualTo(selectedSourceBasis);
      assertThat(verifiedLocal.manifest().canonicalSha256())
          .isEqualTo(verifiedReference.manifest().canonicalSha256())
          .isEqualTo(verifiedComputation.manifest().canonicalSha256());
      assertThat(verifiedLocal.manifest().sourceKey())
          .isEqualTo(verifiedReference.manifest().sourceKey())
          .isEqualTo(verifiedComputation.manifest().sourceKey());
      nativeManifest = verifiedLocal.manifest();
      sourceKey = nativeManifest.sourceKey();
      manifestSha256 = nativeManifest.canonicalSha256();
      localOutcomes =
          verifiedLocal.publishedOutcomes().stream()
              .filter(outcome -> outcome.kind() == OntologyUseKind.LOCAL)
              .toList();
      localOutcomeTaskRefsSha256 =
          sha256(
              CODEC
                  .encodeCanonical(
                      JSON.valueToTree(
                          localOutcomes.stream()
                              .map(OntologyUsePublishedOutcome::taskRef)
                              .sorted()
                              .toList()))
                  .copyToByteArray());
      referenceOutcomeTaskRefsSha256 =
          sha256(
              CODEC
                  .encodeCanonical(
                      JSON.valueToTree(
                          verifiedReference.publishedOutcomes().stream()
                              .map(OntologyUsePublishedOutcome::taskRef)
                              .sorted()
                              .toList()))
                  .copyToByteArray());
      computationOutcomeTaskRefsSha256 =
          sha256(
              CODEC
                  .encodeCanonical(
                      JSON.valueToTree(
                          verifiedComputation.publishedOutcomes().stream()
                              .map(OntologyUsePublishedOutcome::taskRef)
                              .sorted()
                              .toList()))
                  .copyToByteArray());
    }

    Set<String> selectedFinalTaskRefs =
        new TreeSet<>(textValues(localRequest.path("ontologyInputs").path("selectedTaskRefs")));
    Set<String> selectedBusinessTaskRefs = new TreeSet<>();
    Set<OntologyUseKind> requiredPriorKinds = new HashSet<>();
    for (String taskRef : selectedFinalTaskRefs) {
      UseTaskManifest.Task task = nativeManifest.task(taskRef);
      if (task.kind() != OntologyUseKind.BUSINESS_BINDING) continue;
      selectedBusinessTaskRefs.add(taskRef);
      assertThat(task.dependencyTaskRefs())
          .as("actual BUSINESS_BINDING dependencies for " + taskRef)
          .isNotEmpty()
          .doesNotHaveDuplicates();
      for (String dependencyRef : task.dependencyTaskRefs()) {
        UseTaskManifest.Task dependency = nativeManifest.task(dependencyRef);
        assertThat(
                Set.of(
                    OntologyUseKind.LOCAL, OntologyUseKind.REFERENCE, OntologyUseKind.COMPUTATION))
            .contains(dependency.kind());
        requiredPriorKinds.add(dependency.kind());
      }
    }
    assertThat(selectedBusinessTaskRefs)
        .as("the same saved native manifest must contain a selected BUSINESS_BINDING stage")
        .isNotEmpty();
    Set<String> emptyBusinessTaskRefs = selectedBusinessTaskRefs.stream()
        .filter(ref -> "GENERAL_LINK".equals(nativeManifest.task(ref).recipeMetadata().path("kindVariant").asText()))
        .collect(java.util.stream.Collectors.toCollection(TreeSet::new));
    assertThat(emptyBusinessTaskRefs).as("fixture has explicit R NO_LINK scenes").isNotEmpty();
    Set<String> expectedSentBusinessTaskRefs = new TreeSet<>(selectedBusinessTaskRefs);
    expectedSentBusinessTaskRefs.removeAll(emptyBusinessTaskRefs);

    List<String> expectedBusinessPrerequisiteRuns = new ArrayList<>();
    if (requiredPriorKinds.contains(OntologyUseKind.LOCAL))
      expectedBusinessPrerequisiteRuns.add(localRun);
    if (requiredPriorKinds.contains(OntologyUseKind.REFERENCE))
      expectedBusinessPrerequisiteRuns.add(referenceRun);
    if (requiredPriorKinds.contains(OntologyUseKind.COMPUTATION))
      expectedBusinessPrerequisiteRuns.add(computationRun);
    if (affectedBusinessSubsets) {
      executeAffectedDedicatedBusinessAndReopen(
          fixture,
          root,
          capture,
          environment,
          includedEntries,
          maxStarts,
          expectedBusinessPrerequisiteRuns,
          localPersisted.request().selectedSourceBasis(),
          nativeManifest,
          selectedFinalTaskRefs,
          selectedBusinessTaskRefs,
          sourceKey,
          manifestSha256);
      return;
    }
    List<String> businessStartOptions =
        new ArrayList<>(
            List.of(
                "--target",
                "ontology-catalog",
                "--scope",
                "frontend-registered",
                "--reading-kind",
                "business-binding",
                "--include-entry",
                includedEntries.get(0),
                "--include-entry",
                includedEntries.get(1)));
    for (String prerequisiteRun : expectedBusinessPrerequisiteRuns) {
      businessStartOptions.add("--prerequisite-run");
      businessStartOptions.add(prerequisiteRun);
    }
    businessStartOptions.add("--max-starts");
    businessStartOptions.add(maxStarts);
    int providerCallsBeforeBusiness = requestCount(capture);
    Invocation businessStart =
        invokeFreshJvmWithTimeout(
            fixture.configFile(),
            environment,
            "start",
            businessStartOptions.toArray(String[]::new));
    assertThat(businessStart.exitCode()).as(businessStart.errors()).isZero();
    assertThat(businessStart.output()).contains("lifecycleState=QUEUED");
    String businessRun = runId(businessStart);
    assertThat(requestCount(capture))
        .as("scoped BUSINESS_BINDING start must not dispatch Provider")
        .isEqualTo(providerCallsBeforeBusiness);

    PersistedAnalysisRunRequest businessPersisted =
        reopenRequest(fixture.configFile(), businessRun);
    assertThat(businessPersisted.request().selectedSourceBasis())
        .isEqualTo(localPersisted.request().selectedSourceBasis());
    ObjectNode businessRequest =
        (ObjectNode) JSON.readTree(businessPersisted.canonicalJson().copyToByteArray());
    ObjectNode businessScope =
        businessRequest.path("ontologyInputs").path("scopeSelection").deepCopy();
    assertThat(businessRequest.path("schemaVersion").asText()).isEqualTo("analysis-run-request-v8");
    assertThat(businessRequest.path("ontologyInputs").path("operation").asText())
        .isEqualTo("CATALOG");
    assertThat(businessRequest.path("ontologyInputs").path("firstRoundCheckpoint").isNull())
        .isTrue();
    assertThat(fieldNames(businessScope))
        .containsExactlyInAnyOrder("mode", "receiptSha256", "readingKind", "prerequisiteRuns");
    assertThat(businessScope.path("readingKind").asText()).isEqualTo("BUSINESS_BINDING");
    assertThat(textValues(businessRequest.path("ontologyInputs").path("selectedTaskRefs")))
        .containsExactlyInAnyOrderElementsOf(selectedFinalTaskRefs);
    assertThat(
            StreamSupport.stream(businessScope.path("prerequisiteRuns").spliterator(), false)
                .map(prior -> prior.path("runId").asText())
                .toList())
        .containsExactlyInAnyOrderElementsOf(expectedBusinessPrerequisiteRuns);

    ObjectNode businessFrozen = frozenFor(root.resolve("journal"), businessPersisted.request());
    assertThat(businessFrozen.path("schemaVersion").asText())
        .isEqualTo(semantic ? "ontology-execution-scoped-use-readings-with-source-validation" : "model-job-execution-config-v38");
    assertThat(businessFrozen.path("modelEvidenceProjection").path("ruleVersion").asText())
        .isEqualTo("ontology-model-evidence-projection-v1");
    assertThat(CODEC.encodeCanonical(businessFrozen.path("useExecution").path("useManifest")))
        .isEqualTo(CODEC.encodeCanonical(localFrozen.path("useExecution").path("useManifest")));
    JsonNode businessUseExecution = businessFrozen.path("useExecution");
    JsonNode businessOrchestration = businessFrozen.path("orchestration");
    assertThat(businessOrchestration.path("readingKind").asText()).isEqualTo("BUSINESS_BINDING");
    assertThat(businessOrchestration.path("modelProtocol").asText())
        .isEqualTo("urn:sourceanalysis:ontology-business-binding-response-v2");
    assertThat(CODEC.encodeCanonical(businessOrchestration.path("prerequisiteRuns")))
        .isEqualTo(CODEC.encodeCanonical(businessScope.path("prerequisiteRuns")));
    assertThat(businessUseExecution.path("executionBinding").path("serviceTier").asText())
        .isEqualTo("default");
    assertThat(textValues(businessUseExecution.path("expandedTaskRefs")))
        .containsExactlyInAnyOrderElementsOf(selectedFinalTaskRefs);
    assertThat(textValues(businessFrozen.path("selectedScope").path("taskRefs")))
        .containsExactlyInAnyOrderElementsOf(selectedFinalTaskRefs);
    JsonNode businessBudget = businessOrchestration.path("budget");
    assertThat(businessBudget.path("sourceBasisSha256").asText())
        .isEqualTo(localBudget.path("sourceBasisSha256").asText());
    assertThat(businessBudget.path("cohortId").asText())
        .isEqualTo(localBudget.path("cohortId").asText());
    assertThat(textValues(businessBudget.path("completeGeneratedEntryIds")))
        .containsExactlyInAnyOrderElementsOf(
            textValues(localBudget.path("completeGeneratedEntryIds")));
    assertThat(textValues(businessOrchestration.path("scope").path("receipt").path("entryIds")))
        .containsExactlyInAnyOrderElementsOf(includedEntries);
    assertThat(businessBudget.path("maxStarts").asInt()).isEqualTo(Integer.parseInt(maxStarts));

    Set<String> expectedBusinessResources =
        Set.of(
            "use-first-v1/common.zh.txt",
            "use-first-v2/business-binding.zh.txt",
            "use-first-v2/output-contract.zh.txt",
            "schemaBundleSha256");
    JsonNode businessResources = businessUseExecution.path("resourceDigests");
    assertThat(fieldNames(businessResources))
        .containsExactlyInAnyOrderElementsOf(expectedBusinessResources);
    for (String resource : expectedBusinessResources) {
      if ("schemaBundleSha256".equals(resource)) {
        assertThat(businessResources.path(resource).asText()).matches("[0-9a-f]{64}");
      } else {
        assertThat(businessResources.path(resource).asText())
            .as(resource)
            .isEqualTo(sha256(classpathResourceBytes(resource)));
      }
    }

    Map<String, ObjectNode> priorCheckpoints =
        Map.of(
            localRun, moduleReferenceJson(localCheckpoint),
            referenceRun, moduleReferenceJson(referenceCheckpoint),
            computationRun, moduleReferenceJson(computationCheckpoint));
    Map<String, String> priorOutcomeDigests =
        Map.of(
            localRun, localOutcomeTaskRefsSha256,
            referenceRun, referenceOutcomeTaskRefsSha256,
            computationRun, computationOutcomeTaskRefsSha256);
    for (JsonNode prerequisite : businessScope.path("prerequisiteRuns")) {
      String priorRun = prerequisite.path("runId").asText();
      assertThat(expectedBusinessPrerequisiteRuns).contains(priorRun);
      assertThat(CODEC.encodeCanonical(prerequisite.path("checkpoint")))
          .isEqualTo(CODEC.encodeCanonical(priorCheckpoints.get(priorRun)));
      assertThat(prerequisite.path("sourceKey").asText()).isEqualTo(sourceKey);
      assertThat(prerequisite.path("useManifestSha256").asText()).isEqualTo(manifestSha256);
      assertThat(prerequisite.path("outcomeTaskRefsSha256").asText())
          .isEqualTo(priorOutcomeDigests.get(priorRun));
    }

    Path reservationFiles = root.resolve("journal/ontology-reading-budgets-v2")
        .resolve(businessBudget.path("cohortId").asText()).resolve("starts");
    long reservationsBeforeBusiness;
    try (var entries = Files.list(reservationFiles)) { reservationsBeforeBusiness = entries.count(); }
    Invocation businessExecution =
        invokeFreshJvmWithTimeout(
            fixture.configFile(),
            environment,
            "execute-step",
            "--target",
            "ontology-catalog",
            "--run",
            businessRun);
    String preparationError = "";
    Path failureDirectory = root.resolve("journal/model-jobs")
        .resolve(businessRun.substring("analysis-run:".length())).resolve("ontology-input-preparation");
    if (businessExecution.exitCode() != 0 && Files.isDirectory(failureDirectory)) {
      try (var entries = Files.walk(failureDirectory)) {
        var first = entries.filter(path -> path.getFileName().toString().equals("failed-result.json")).findFirst();
        if (first.isPresent()) preparationError = JSON.readTree(Files.readString(first.get()))
            .path("privateStacktrace").asText().split("\n", 2)[0];
      }
    }
    assertThat(businessExecution.exitCode()).as(businessExecution.errors() + preparationError).isZero();
    assertThat(businessExecution.output()).contains("lifecycleState=FINISHED");
    int businessProviderCalls = requestCount(capture);
    try (var entries = Files.list(reservationFiles)) {
      assertThat(entries.count() - reservationsBeforeBusiness).isEqualTo(expectedSentBusinessTaskRefs.size());
    }
    assertThat(businessProviderCalls - providerCallsBeforeBusiness)
        .as("only B tasks with actual validated bindings may dispatch")
        .isEqualTo(expectedSentBusinessTaskRefs.size());
    for (String emptyRef : emptyBusinessTaskRefs) {
      Path privateJob = root.resolve("journal/model-jobs").resolve(businessRun.substring("analysis-run:".length()))
          .resolve("ontology-entry-pair").resolve(sha256(emptyRef.getBytes(StandardCharsets.UTF_8)));
      assertThat(privateJob).as("empty B must not reserve/start/create a model job").doesNotExist();
    }

    Set<String> sentBusinessTaskRefs = new TreeSet<>();
    for (int index = providerCallsBeforeBusiness + 1; index <= businessProviderCalls; index++) {
      List<String> arguments =
          Files.readAllLines(capture.resolve("exec-" + index + ".args"), StandardCharsets.UTF_8);
      int normalTierIndex = arguments.indexOf("service_tier=\"default\"");
      int disableFastModeIndex = arguments.indexOf("--disable");
      assertThat(normalTierIndex).isGreaterThan(arguments.indexOf("exec"));
      assertThat(arguments.get(normalTierIndex - 1)).isEqualTo("--config");
      assertThat(arguments.stream().filter("service_tier=\"default\""::equals).count())
          .isEqualTo(1);
      assertThat(arguments).doesNotContain("service_tier=\"fast\"", "--enable");
      assertThat(disableFastModeIndex).isGreaterThan(normalTierIndex);
      assertThat(arguments.get(disableFastModeIndex + 1)).isEqualTo("fast_mode");
      assertThat(arguments.stream().filter("fast_mode"::equals).count()).isEqualTo(1);
      JsonNode input =
          structuredInput(
              Files.readString(
                  capture.resolve("exec-" + index + ".prompt"), StandardCharsets.UTF_8));
      assertThat(input.path("schemaVersion").asText()).isEqualTo("ontology-use-input-v2");
      JsonNode inputTask = input.path("task");
      assertThat(inputTask.path("kind").asText()).isEqualTo("BUSINESS_BINDING");
      String taskRef = inputTask.path("taskRef").asText();
      assertThat(selectedBusinessTaskRefs).contains(taskRef);
      assertThat(inputTask.path("kindVariant").asText()).isIn("SOURCE_SELECTION", "GENERAL_LINK");
      UseTaskManifest.Task nativeTask = nativeManifest.task(taskRef);
      Set<String> actualDependencyRefs = new TreeSet<>();
      Map<String, JsonNode> snapshots = new java.util.HashMap<>();
      for (JsonNode snapshot : input.path("taskPrerequisites")) {
        String dependencyRef = snapshot.path("taskRef").asText();
        assertThat(actualDependencyRefs.add(dependencyRef))
            .as("duplicate B task prerequisite for " + taskRef)
            .isTrue();
        snapshots.put(dependencyRef, snapshot);
        assertThat(snapshot.path("kind").asText())
            .isEqualTo(nativeManifest.task(dependencyRef).kind().name());
      }
      assertThat(actualDependencyRefs)
          .as("B task prerequisites must be its native dependencyTaskRefs: " + taskRef)
          .containsExactlyInAnyOrderElementsOf(nativeTask.dependencyTaskRefs());
      assertThat(input.path("availableBindings").isObject()).isTrue();
      JsonNode availableBindings = input.path("availableBindings");
      boolean sourceSelection = "SOURCE_SELECTION".equals(inputTask.path("kindVariant").asText());
      if (sourceSelection) {
        assertThat(availableBindings.size()).isGreaterThan(0);
        boolean sawReference = false;
        var bindings = availableBindings.fields();
        while (bindings.hasNext()) {
          JsonNode binding = bindings.next().getValue();
          JsonNode relationRef = binding.path("relationRef");
          assertThat(relationRef.path("category").asText()).isEqualTo("relations");
          JsonNode referenceSnapshot = snapshots.get(relationRef.path("taskRef").asText());
          assertThat(referenceSnapshot).isNotNull();
          assertThat(referenceSnapshot.path("kind").asText()).isEqualTo("REFERENCE");
          assertThat(referenceSnapshot.path("response").path("kindVariant").asText())
              .isEqualTo("SOURCE_SELECTION");
          sawReference = true;
          JsonNode relation =
              referenceSnapshot.path("response").at(relationRef.path("path").asText());
          assertThat(relation.isObject()).isTrue();
          Set<JsonNode> owners = new HashSet<>();
          binding.path("owners").elements().forEachRemaining(owner -> owners.add(owner));
          Set<JsonNode> endpoints = new HashSet<>();
          endpoints.add(relation.path("fromEntityRef"));
          endpoints.add(relation.path("toEntityRef"));
          assertThat(owners).containsExactlyInAnyOrderElementsOf(endpoints);
          boolean exposed = false;
          for (JsonNode validReference : referenceSnapshot.path("validReferences")) {
            if (validReference.equals(relationRef)) {
              exposed = true;
              break;
            }
          }
          assertThat(exposed).isTrue();
        }
        assertThat(sawReference).isTrue();
      } else {
        assertThat(availableBindings.size()).isZero();
        boolean sawReference = false;
        boolean sawNoLink = false;
        for (JsonNode snapshot : snapshots.values()) {
          if (!"REFERENCE".equals(snapshot.path("kind").asText())) continue;
          sawReference = true;
          assertThat(snapshot.path("response").path("kindVariant").asText())
              .isEqualTo("GENERAL_LINK");
          for (JsonNode link : snapshot.path("response").path("linkResults")) {
            if ("NO_LINK".equals(link.path("state").asText())) {
              sawNoLink = true;
            }
          }
        }
        assertThat(sawReference).isTrue();
        assertThat(sawNoLink).isTrue();
      }
      JsonNode schema =
          JSON.readTree(
              Files.readString(
                  capture.resolve("exec-" + index + ".schema"), StandardCharsets.UTF_8));
      assertThat(schema.path("$id").asText())
          .isEqualTo("urn:sourceanalysis:ontology-business-binding-response-v2");
      assertThat(schema.path("properties").path("taskRef").path("const").asText())
          .isEqualTo(taskRef);
      assertThat(schema.path("properties").path("kind").path("const").asText())
          .isEqualTo("BUSINESS_BINDING");
      sentBusinessTaskRefs.add(taskRef);
    }
    assertThat(sentBusinessTaskRefs).containsExactlyInAnyOrderElementsOf(expectedSentBusinessTaskRefs);

    PersistedAnalysisRunRequest finishedBusiness = reopenRequest(fixture.configFile(), businessRun);
    Object configurationAfterBusiness = configuredConfiguration(fixture.configFile());
    Object openedStoresAfterBusiness = configuredStores(configurationAfterBusiness);
    try (AutoCloseable stores = (AutoCloseable) openedStoresAfterBusiness) {
      RunStoreHandle store = component(openedStoresAfterBusiness, "store", RunStoreHandle.class);
      AnalysisRunOutput businessOutput =
          RunStoreBootstrap.reopenAnalysisRunOutput(store, AnalysisRunId.parse(businessRun))
              .orElseThrow();
      assertThat(businessOutput.ontologyOutput().kind().name())
          .isEqualTo("ONTOLOGY_SCOPED_CATALOG");
      ModulePublicationReference businessCheckpoint =
          businessOutput.ontologyOutput().catalogCheckpoint();
      assertThat(businessCheckpoint).isNotNull();
      OntologyCheckpointReader freshReader =
          new OntologyCheckpointReader(
              component(
                  openedStoresAfterBusiness, "outputModules", CanonicalModuleArtifactStore.class),
              component(
                  openedStoresAfterBusiness,
                  "evidenceSteps",
                  CanonicalAnalysisStepArtifactStore.class),
              null,
              org.sourceanalysis.app.adapter.cli.OntologyConfiguredRuntime
                  .scopedProjectionVerifier(store, root.resolve("journal")));
      OntologyScopedCatalogCheckpoint verifiedBusiness =
          freshReader.reopenScopedCatalog(
              businessCheckpoint, finishedBusiness.request().selectedSourceBasis());
      assertThat(verifiedBusiness.sourceBasis())
          .isEqualTo(finishedBusiness.request().selectedSourceBasis());
      assertThat(verifiedBusiness.manifest().canonicalSha256()).isEqualTo(manifestSha256);
      assertThat(verifiedBusiness.manifest().sourceKey()).isEqualTo(sourceKey);
      assertThat(verifiedBusiness.verifiedScopedSelection().readingKind())
          .isEqualTo(OntologyUseKind.BUSINESS_BINDING);
      assertThat(verifiedBusiness.verifiedScopedSelection().stageTaskRefs())
          .containsExactlyInAnyOrderElementsOf(selectedBusinessTaskRefs);
      assertThat(verifiedBusiness.prerequisiteRuns())
          .containsExactlyInAnyOrderElementsOf(
              finishedBusiness.request().ontologyInputs().scopeSelection().prerequisiteRuns());
      assertThat(verifiedBusiness.publishedOutcomes())
          .extracting(OntologyUsePublishedOutcome::taskRef)
          .containsExactlyInAnyOrderElementsOf(selectedBusinessTaskRefs);
      assertThat(verifiedBusiness.publishedOutcomes())
          .allSatisfy(
              outcome -> {
                assertThat(outcome.kind()).isEqualTo(OntologyUseKind.BUSINESS_BINDING);
                if (emptyBusinessTaskRefs.contains(outcome.taskRef())) {
                  assertEmptyValidatedBindingsOutcome(outcome, outcome.taskRef());
                  return;
                }
                assertThat(outcome.status()).isEqualTo(OntologyUseJobOutcome.Status.SUCCEEDED);
                assertThat(outcome.response()).isPresent();
                assertThat(outcome.response().orElseThrow().schemaVersion())
                    .isEqualTo("urn:sourceanalysis:ontology-business-binding-response-v2");
                assertThat(
                        outcome.response().orElseThrow().toJson().path("bindingResults").isObject())
                    .isTrue();
                assertThat(outcome.outputSchema().path("$id").asText())
                    .isEqualTo("urn:sourceanalysis:ontology-business-binding-response-v2");
              });

      ReopenedModulePublication reopened =
          component(openedStoresAfterBusiness, "outputModules", CanonicalModuleArtifactStore.class)
              .reopen(businessCheckpoint);
      assertThat(reopened.receipt().moduleVersion()).isEqualTo(semantic ? "ontology-use-readings-from-saved-materials" : "v4");
      assertThat(reopened.payloads())
          .extracting(payload -> payload.descriptor().fileName())
          .containsExactlyInAnyOrder(
              "ontology-catalog.json",
              "ontology-pair-results.jsonl",
              "ontology-coverage.json",
              "ontology-source-map.jsonl",
              "ontology-admission.json");
      assertThat(reopened.payloads())
          .extracting(payload -> payload.descriptor().schemaVersion())
          .containsExactlyInAnyOrder(
              semanticUseSchema("ontology-use-catalog-v2", semantic),
              semanticUseSchema("ontology-use-round-result-v2", semantic),
              semanticUseSchema("ontology-use-coverage-v2", semantic),
              semanticUseSchema("ontology-use-source-map-v2", semantic),
              semanticUseSchema("ontology-use-admission-v2", semantic));
      Map<String, JsonNode> documents = payloadDocuments(reopened);
      JsonNode catalog = documents.get("ontology-catalog.json");
      assertThat(catalog.path("readingKind").asText()).isEqualTo("BUSINESS_BINDING");
      assertThat(catalog.path("operation").asText()).isEqualTo("CATALOG");
      assertThat(catalog.path("firstCheckpoint").isNull()).isTrue();
      assertThat(CODEC.encodeCanonical(catalog.path("prerequisiteRuns")))
          .isEqualTo(
              CODEC.encodeCanonical(
                  businessRequest
                      .path("ontologyInputs")
                      .path("scopeSelection")
                      .path("prerequisiteRuns")));
      assertThat(catalog.path("selectedScopeSha256").asText())
          .isEqualTo(
              sha256(
                  CODEC
                      .encodeCanonical(JSON.valueToTree(selectedBusinessTaskRefs))
                      .copyToByteArray()));

      List<JsonNode> resultRecords = jsonlRecords(reopened, "ontology-pair-results.jsonl");
      assertThat(resultRecords).hasSize(selectedBusinessTaskRefs.size() + 1);
      JsonNode resultContext = resultRecords.get(0).path("context");
      assertThat(resultContext.path("readingKind").asText()).isEqualTo("BUSINESS_BINDING");
      assertThat(resultContext.path("operation").asText()).isEqualTo("CATALOG");
      assertThat(CODEC.encodeCanonical(resultContext.path("prerequisiteRuns")))
          .isEqualTo(CODEC.encodeCanonical(catalog.path("prerequisiteRuns")));
      assertThat(textValues(resultContext.path("selectedTaskRefs")))
          .containsExactlyInAnyOrderElementsOf(selectedBusinessTaskRefs);
      for (JsonNode row : resultRecords.subList(1, resultRecords.size())) {
        assertThat(row.path("outcome").path("kind").asText()).isEqualTo("BUSINESS_BINDING");
        if (emptyBusinessTaskRefs.contains(row.path("outcome").path("taskRef").asText())) {
          assertThat(row.path("outcome").path("response").isNull()).isTrue();
          assertThat(row.path("outcome").path("outputSchema").isNull()).isTrue();
          continue;
        }
        assertThat(row.path("outcome").path("outputSchema").path("$id").asText())
            .isEqualTo("urn:sourceanalysis:ontology-business-binding-response-v2");
        assertThat(row.path("outcome").path("response").path("kind").asText())
            .isEqualTo("BUSINESS_BINDING");
      }
      JsonNode coverage = documents.get("ontology-coverage.json");
      assertThat(coverage.path("readingKind").asText()).isEqualTo("BUSINESS_BINDING");
      assertThat(textValues(coverage.path("selectedScope").path("stageTaskRefs")))
          .containsExactlyInAnyOrderElementsOf(selectedBusinessTaskRefs);
      List<JsonNode> sourceMaps = jsonlRecords(reopened, "ontology-source-map.jsonl");
      assertThat(sourceMaps).hasSize(resultRecords.size());
      assertThat(sourceMaps.get(0).path("context").path("readingKind").asText())
          .isEqualTo("BUSINESS_BINDING");
      assertThat(CODEC.encodeCanonical(sourceMaps.get(0).path("context").path("prerequisiteRuns")))
          .isEqualTo(CODEC.encodeCanonical(catalog.path("prerequisiteRuns")));

      OntologyScopedCatalogCheckpoint verifiedReferenceForQuery =
          freshReader.reopenScopedCatalog(
              referenceCheckpoint, referencePersisted.request().selectedSourceBasis());
      OntologyUsePublishedOutcome referenceOutcomeForQuery =
          verifiedReferenceForQuery.publishedOutcomes().stream()
              .filter(outcome -> outcome.kind() == OntologyUseKind.REFERENCE)
              .findFirst()
              .orElseThrow();
      String referenceTaskRefForQuery = referenceOutcomeForQuery.taskRef();
      String businessTaskRefForQuery = selectedBusinessTaskRefs.iterator().next();
      OntologyUsePublishedOutcome businessOutcomeForQuery =
          verifiedBusiness.publishedOutcomes().stream()
              .filter(outcome -> businessTaskRefForQuery.equals(outcome.taskRef()))
              .findFirst()
              .orElseThrow();
      java.util.function.Function<String[], Invocation> artifactQuery =
          values -> {
            try {
              List<String> options =
                  new ArrayList<>(List.of("--run", values[0], "--key", values[1]));
              if (values.length == 4) {
                options.add("--task-ref");
                options.add(values[3]);
              }
              options.addAll(List.of("--max-bytes", values[2]));
              return invokeFreshJvmWithTimeout(
                  fixture.configFile(), environment, "artifact", options.toArray(String[]::new));
            } catch (Exception failure) {
              throw new AssertionError(failure);
            }
          };
      java.util.function.Function<Object[], JsonNode> savedTaskResult =
          values -> {
            try {
              String run = (String) values[0];
              OntologyUsePublishedOutcome expectedOutcome = (OntologyUsePublishedOutcome) values[1];
              ModulePublicationReference expectedPublication =
                  (ModulePublicationReference) values[2];
              Invocation invocation =
                  artifactQuery.apply(
                      new String[] {
                        run, "ONTOLOGY_TASK_RESULT", "16000000", expectedOutcome.taskRef()
                      });
              assertThat(invocation.exitCode()).as(invocation.errors()).isZero();
              JsonNode result = commandResult(invocation);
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
              assertThat(result.path("schemaVersion").asText())
                  .isEqualTo("ontology-task-result-v1");
              assertThat(result.path("runId").asText()).isEqualTo(run);
              assertThat(result.path("taskRef").asText()).isEqualTo(expectedOutcome.taskRef());
              assertThat(result.path("kind").asText()).isEqualTo(expectedOutcome.kind().name());
              assertThat(result.path("status").asText()).isEqualTo(expectedOutcome.status().name());
              assertThat(result.path("sourceKey").asText()).isEqualTo(sourceKey);
              assertThat(result.path("publication"))
                  .isEqualTo(moduleReferenceJson(expectedPublication));
              assertThat(result.path("outcome")).isEqualTo(expectedOutcome.toJson());
              return result;
            } catch (IOException failure) {
              throw new AssertionError(failure);
            }
          };
      java.util.function.Consumer<Invocation> rejected =
          invocation -> {
            assertThat(invocation.exitCode()).isEqualTo(2);
            assertThat(invocation.output()).isBlank();
          };
      int providerCallsBeforeQueries = requestCount(capture);
      savedTaskResult.apply(
          new Object[] {referenceRun, referenceOutcomeForQuery, referenceCheckpoint});
      savedTaskResult.apply(
          new Object[] {businessRun, businessOutcomeForQuery, businessCheckpoint});
      OntologyUsePublishedOutcome emptyForQuery = verifiedBusiness.publishedOutcomes().stream()
          .filter(value -> emptyBusinessTaskRefs.contains(value.taskRef())).findFirst().orElseThrow();
      savedTaskResult.apply(new Object[] {businessRun, emptyForQuery, businessCheckpoint});
      String sourceMapSha = reopened.payloads().stream()
          .filter(value -> "ontology-source-map.jsonl".equals(value.descriptor().fileName()))
          .findFirst().orElseThrow().descriptor().sha256().value();
      String emptyReceiptSha = sha256(CODEC.encodeCanonical(
          emptyForQuery.validation().path("diagnostics").path(0).path("preparation")).copyToByteArray());
      Invocation freshEmpty = invokeFreshCatalogReaderProbe(fixture.configFile(), businessRun,
          emptyForQuery.taskRef(), sourceMapSha, emptyReceiptSha, selectedBusinessTaskRefs.size());
      assertThat(freshEmpty.exitCode()).as(freshEmpty.errors()).isZero();
      assertThat(freshEmpty.output()).isEqualTo("fresh-catalog-reader=OK\n");
      assertFreshReaderStderrAllowed(freshEmpty.errors());
      rejected.accept(
          artifactQuery.apply(
              new String[] {
                referenceRun, "ONTOLOGY_TASK_RESULT", "16000000", businessTaskRefForQuery
              }));
      rejected.accept(
          artifactQuery.apply(
              new String[] {referenceRun, "ONTOLOGY_TASK_RESULT", "16000000", "unknown-task-ref"}));
      rejected.accept(
          artifactQuery.apply(
              new String[] {businessRun, "ONTOLOGY_TASK_RESULT", "1", businessTaskRefForQuery}));
      Invocation oldCatalog =
          artifactQuery.apply(new String[] {businessRun, "ONTOLOGY_CATALOG", "16000000"});
      assertThat(oldCatalog.exitCode()).as(oldCatalog.errors()).isZero();
      assertThat(JSON.readTree(oldCatalog.output()).path("schemaVersion").asText())
          .isEqualTo(semanticUseSchema("ontology-use-catalog-v2", semantic));
      rejected.accept(
          artifactQuery.apply(
              new String[] {businessRun, "ONTOLOGY_CATALOG", "16000000", businessTaskRefForQuery}));
      assertThat(requestCount(capture)).isEqualTo(providerCallsBeforeQueries);

      if (!expectedSentBusinessTaskRefs.isEmpty()) {
        assertSavedUseReadingsFeedNonemptyRefinement(
            "business-binding",
            fixture,
            root,
            capture,
            environment,
            businessRun,
            businessCheckpoint,
            localPersisted.request().selectedSourceBasis(),
            OntologyUseKind.BUSINESS_BINDING);
      }
      int providerCallsBeforeTamper = requestCount(capture);

      ObjectNode referenceFrozen = frozenFor(root.resolve("journal"), referencePersisted.request());
      ObjectNode alteredReferenceFrozen = referenceFrozen.deepCopy();
      ObjectNode alteredUseManifest =
          ((ObjectNode) alteredReferenceFrozen.path("useExecution").path("useManifest")).deepCopy();
      assertThat(alteredUseManifest.path("sourceKey").asText()).isNotBlank();
      alteredUseManifest.put(
          "sourceKey", alteredUseManifest.path("sourceKey").asText() + "-tampered");
      alteredReferenceFrozen.with("useExecution").set("useManifest", alteredUseManifest);
      String originalManifestFingerprint =
          alteredReferenceFrozen.path("manifest").path("fingerprint").asText();
      assertThat(originalManifestFingerprint).matches("[0-9a-f]{64}");
      alteredReferenceFrozen
          .with("manifest")
          .put(
              "fingerprint",
              (originalManifestFingerprint.charAt(0) == '0' ? '1' : '0')
                  + originalManifestFingerprint.substring(1));
      assertThat(alteredReferenceFrozen.path("useExecution").path("useManifestSha256"))
          .isEqualTo(referenceFrozen.path("useExecution").path("useManifestSha256"));
      assertThat(alteredReferenceFrozen.path("useExecution").path("useManifestSha256").asText())
          .isEqualTo(manifestSha256);
      assertThat(alteredReferenceFrozen.path("selectedScope"))
          .isEqualTo(referenceFrozen.path("selectedScope"));

      Method writeFrozen =
          configuredRuntimeType()
              .getDeclaredMethod("writeFrozen", configuration.getClass(), ObjectNode.class);
      ArtifactReference alteredConfigurationRef =
          (ArtifactReference)
              invokeReflective(writeFrozen, null, configuration, alteredReferenceFrozen);
      Path alteredConfigurationFile =
          root.resolve("journal")
              .resolve("ontology-configurations")
              .resolve(alteredConfigurationRef.sha256().value() + ".json");
      assertThat(alteredConfigurationRef.artifactId().value())
          .isEqualTo("model-job-execution-config:" + alteredConfigurationRef.sha256().value());
      assertThat(Files.readAllBytes(alteredConfigurationFile))
          .isEqualTo(CODEC.encodeCanonical(alteredReferenceFrozen).copyToByteArray());
      assertThat(sha256(Files.readAllBytes(alteredConfigurationFile)))
          .isEqualTo(alteredConfigurationRef.sha256().value());
      assertThat(alteredReferenceFrozen.path("useExecution").path("useManifest"))
          .isNotEqualTo(referenceFrozen.path("useExecution").path("useManifest"));
      assertThat(nativeManifest.canonicalSha256()).isEqualTo(manifestSha256);
      assertThat(businessFrozen.path("useExecution").path("useManifest"))
          .isEqualTo(localFrozen.path("useExecution").path("useManifest"));

      ObjectNode alteredReferenceRequest =
          (ObjectNode) JSON.readTree(referencePersisted.canonicalJson().copyToByteArray());
      ObjectNode alteredReferenceConfiguration =
          ((ObjectNode) alteredReferenceRequest.path("ontologyInputs"))
              .with("modelExecutionConfigurationRef");
      alteredReferenceConfiguration.put("artifactId", alteredConfigurationRef.artifactId().value());
      alteredReferenceConfiguration.put("sha256", alteredConfigurationRef.sha256().value());
      byte[] alteredReferenceRequestBytes =
          CODEC.encodeCanonical(alteredReferenceRequest).copyToByteArray();
      String alteredRequestSha256 = sha256(alteredReferenceRequestBytes);
      String alteredRequestArtifactId =
          "run-request:"
              + sha256(
                  OntologyT10CanonicalStoreContractTest.concat(
                      framedBytes("analysis-run-request-id-v7"),
                      framedBytes(alteredReferenceRequestBytes)));
      Path referenceRunDirectory =
          fixture.runStore().resolve("analysis-runs").resolve(referenceRun);
      ObjectNode alteredReferenceState =
          (ObjectNode)
              JSON.readTree(Files.readAllBytes(referenceRunDirectory.resolve("run-state.json")));
      alteredReferenceState
          .with("analysisRunRequestRef")
          .put("artifactId", alteredRequestArtifactId)
          .put("sha256", alteredRequestSha256);
      Files.write(referenceRunDirectory.resolve("run-request.json"), alteredReferenceRequestBytes);
      Files.write(
          referenceRunDirectory.resolve("run-state.json"),
          CODEC.encodeCanonical(alteredReferenceState).copyToByteArray());
      PersistedAnalysisRunRequest alteredReferencePersisted =
          RunStoreBootstrap.reopenPersistedAnalysisRunRequest(
              component(openedStoresAfterBusiness, "store", RunStoreHandle.class),
              AnalysisRunId.parse(referenceRun));
      assertThat(
              alteredReferencePersisted.request().ontologyInputs().modelExecutionConfigurationRef())
          .isEqualTo(alteredConfigurationRef);
      assertThat(
              alteredReferencePersisted
                  .analysisRun()
                  .analysisRunRequestReference()
                  .sha256()
                  .value())
          .isEqualTo(alteredRequestSha256);

      Method verifyBusinessPriorFrozen =
          PersistedOntologyRunExecutor.class.getDeclaredMethod(
              "verifyBusinessPriorFrozen",
              OntologyRunInputs.class,
              SelectedSourceBasis.class,
              UseTaskManifest.class,
              JsonNode.class,
              Path.class,
              OntologyUseExecutionContext.class);
      assertThatThrownBy(
              () ->
                  invokeReflective(
                      verifyBusinessPriorFrozen,
                      null,
                      alteredReferencePersisted.request().ontologyInputs(),
                      finishedBusiness.request().selectedSourceBasis(),
                      nativeManifest,
                      JSON.readTree(alteredReferencePersisted.canonicalJson().copyToByteArray()),
                      root.resolve("journal"),
                      null))
          .isInstanceOf(IllegalArgumentException.class)
          .hasMessage("ONTOLOGY_SCOPED_CONTEXT_INVALID");
      assertThat(requestCount(capture))
          .as("private pre-Corpus prior authentication must not dispatch Provider")
          .isEqualTo(providerCallsBeforeTamper);
    }
  }

  private void executeAffectedDedicatedBusinessAndReopen(
      OntologyConfiguredEntryTest.ConfigFixture fixture,
      Path root,
      Path capture,
      Map<String, String> environment,
      List<String> includedEntries,
      String maxStarts,
      List<String> prerequisiteRuns,
      SelectedSourceBasis selectedSourceBasis,
      UseTaskManifest manifest,
      Set<String> fullFinalTaskRefs,
      Set<String> selectedBusinessTaskRefs,
      String sourceKey,
      String manifestSha256)
      throws Exception {
    String emptyBindingTaskRef =
        selectedBusinessTaskRefs.stream()
            .filter(
                taskRef ->
                    "GENERAL_LINK".equals(
                        manifest.task(taskRef).recipe().path("kindVariant").asText()))
            .sorted()
            .findFirst()
            .orElseThrow();
    List<String> baselineStart = new ArrayList<>(List.of("start", "--target", "ontology-catalog"));
    baselineStart.addAll(List.of("--scope", "frontend-registered", "--reading-kind", "business-binding"));
    for (String entry : includedEntries) baselineStart.addAll(List.of("--include-entry", entry));
    for (String prerequisite : prerequisiteRuns)
      baselineStart.addAll(List.of("--prerequisite-run", prerequisite));
    baselineStart.addAll(List.of("--max-starts", maxStarts));

    int callsBeforeQueue = requestCount(capture);
    Invocation baselineQueued =
        invokeFreshJvmWithTimeout(
            fixture.configFile(),
            environment,
            baselineStart.get(0),
            baselineStart.subList(1, baselineStart.size()).toArray(String[]::new));
    assertThat(baselineQueued.exitCode()).as(baselineQueued.errors()).isZero();
    assertThat(baselineQueued.output()).contains("lifecycleState=QUEUED");
    String baselineRun = runId(baselineQueued);
    assertThat(requestCount(capture)).isEqualTo(callsBeforeQueue);
    PersistedAnalysisRunRequest baselinePersisted = reopenRequest(fixture.configFile(), baselineRun);
    ObjectNode baselineRequest =
        (ObjectNode) JSON.readTree(baselinePersisted.canonicalJson().copyToByteArray());
    ObjectNode baselineFrozen = frozenFor(root.resolve("journal"), baselinePersisted.request());
    assertThat(textValues(baselineRequest.path("ontologyInputs").path("selectedTaskRefs")))
        .containsExactlyInAnyOrderElementsOf(fullFinalTaskRefs);

    List<String> affectedStart = new ArrayList<>(baselineStart);
    affectedStart.addAll(List.of("--affected-task-ref", emptyBindingTaskRef));
    Invocation affectedQueued =
        invokeFreshJvmWithTimeout(
            fixture.configFile(),
            environment,
            affectedStart.get(0),
            affectedStart.subList(1, affectedStart.size()).toArray(String[]::new));
    assertThat(affectedQueued.exitCode()).as(affectedQueued.errors()).isZero();
    assertThat(affectedQueued.output()).contains("lifecycleState=QUEUED");
    String affectedRun = runId(affectedQueued);
    assertThat(requestCount(capture)).isEqualTo(callsBeforeQueue);
    PersistedAnalysisRunRequest affectedPersisted = reopenRequest(fixture.configFile(), affectedRun);
    ObjectNode affectedRequest =
        (ObjectNode) JSON.readTree(affectedPersisted.canonicalJson().copyToByteArray());
    ObjectNode affectedFrozen = frozenFor(root.resolve("journal"), affectedPersisted.request());
    assertThat(affectedFrozen.path("schemaVersion").asText())
        .isEqualTo("model-job-execution-config-v16");
    assertThat(textValues(affectedRequest.path("ontologyInputs").path("selectedTaskRefs")))
        .containsExactlyInAnyOrderElementsOf(
            textValues(baselineRequest.path("ontologyInputs").path("selectedTaskRefs")));
    assertThat(affectedFrozen.path("selectedScope")).isEqualTo(baselineFrozen.path("selectedScope"));
    assertThat(affectedFrozen.path("useExecution").path("expandedTaskRefs"))
        .isEqualTo(baselineFrozen.path("useExecution").path("expandedTaskRefs"));
    assertThat(
            CODEC.encodeCanonical(
                affectedFrozen.path("orchestration").path("scope").path("receipt")))
        .isEqualTo(
            CODEC.encodeCanonical(
                baselineFrozen.path("orchestration").path("scope").path("receipt")));
    assertThat(textValues(affectedFrozen.path("orchestration").path("scope").path("affectedTaskRefs")))
        .containsExactly(emptyBindingTaskRef);

    Invocation execution =
        invokeFreshJvmWithTimeout(
            fixture.configFile(), environment, "execute-step", "--target", "ontology-catalog", "--run", affectedRun);
    assertThat(execution.exitCode()).as(execution.errors()).isZero();
    assertThat(execution.output()).contains("lifecycleState=FINISHED");
    assertThat(requestCount(capture)).isEqualTo(callsBeforeQueue);

    Object configuration = configuredConfiguration(fixture.configFile());
    Object openedStores = configuredStores(configuration);
    ModulePublicationReference checkpoint;
    ObjectNode publishedOutcomeJson = null;
    String publishedSourceMapSha256 = null;
    String emptyBindingReceiptSha256 = null;
    try (AutoCloseable stores = (AutoCloseable) openedStores) {
      RunStoreHandle store = component(openedStores, "store", RunStoreHandle.class);
      AnalysisRunOutput output =
          RunStoreBootstrap.reopenAnalysisRunOutput(store, AnalysisRunId.parse(affectedRun))
              .orElseThrow();
      checkpoint = output.ontologyOutput().catalogCheckpoint();
      assertThat(checkpoint).isNotNull();
      assertThat(output.ontologyOutput().requiredScopeComplete()).isFalse();
      OntologyScopedCatalogCheckpoint typed =
          new OntologyCheckpointReader(
                  component(openedStores, "outputModules", CanonicalModuleArtifactStore.class),
                  component(openedStores, "evidenceSteps", CanonicalAnalysisStepArtifactStore.class),
                  null, org.sourceanalysis.app.adapter.cli.OntologyConfiguredRuntime
                      .scopedProjectionVerifier(store, root.resolve("journal")))
              .reopenScopedCatalog(checkpoint, selectedSourceBasis);
      assertThat(typed.verifiedCheckpointReceipt().moduleVersion()).isEqualTo("v9");
      assertThat(typed.manifest().sourceKey()).isEqualTo(sourceKey);
      assertThat(typed.manifest().canonicalSha256()).isEqualTo(manifestSha256);
      assertThat(typed.verifiedScopedSelection().finalTaskRefs())
          .containsExactlyInAnyOrderElementsOf(textValues(affectedRequest.path("ontologyInputs").path("selectedTaskRefs")));
      assertThat(typed.verifiedScopedSelection().stageTaskRefs()).containsExactly(emptyBindingTaskRef);
      assertThat(typed.publishedOutcomes()).hasSize(1);
      OntologyUsePublishedOutcome outcome = typed.publishedOutcomes().get(0);
      assertEmptyValidatedBindingsOutcome(outcome, emptyBindingTaskRef);
      publishedOutcomeJson = outcome.toJson();
      ReopenedModulePublication reopened =
          component(openedStores, "outputModules", CanonicalModuleArtifactStore.class)
              .reopen(checkpoint);
      assertThat(reopened.payloads())
          .extracting(payload -> payload.descriptor().fileName())
          .containsExactlyInAnyOrder(
              "ontology-catalog.json",
              "ontology-pair-results.jsonl",
              "ontology-coverage.json",
              "ontology-source-map.jsonl",
              "ontology-admission.json");
      assertThat(reopened.payloads())
          .extracting(payload -> payload.descriptor().schemaVersion())
          .containsExactlyInAnyOrder(
              "ontology-use-catalog-v2",
              "ontology-use-round-result-v2",
              "ontology-use-coverage-v3",
              "ontology-use-source-map-v2",
              "ontology-use-admission-v2");
      List<VerifiedCanonicalPayload> sourceMapPayloads =
          reopened.payloads().stream()
              .filter(payload -> "ontology-source-map.jsonl".equals(payload.descriptor().fileName()))
              .toList();
      assertThat(sourceMapPayloads).hasSize(1);
      publishedSourceMapSha256 =
          sha256(sourceMapPayloads.get(0).canonicalUtf8().copyToByteArray());
      JsonNode preparationReceipt =
          outcome.validation().path("diagnostics").path(0).path("preparation");
      assertThat(preparationReceipt).isNotNull();
      emptyBindingReceiptSha256 =
          sha256(CODEC.encodeCanonical(preparationReceipt).copyToByteArray());
      JsonNode coverage = payloadDocuments(reopened).get("ontology-coverage.json");
      assertThat(coverage.path("schemaVersion").asText()).isEqualTo("ontology-use-coverage-v3");
      assertThat(textValues(coverage.path("selectedScope").path("affectedTaskRefs")))
          .containsExactly(emptyBindingTaskRef);
      assertThat(coverage.path("counts").path("outcomes").asInt()).isEqualTo(1);
      assertThat(coverage.path("requiredScopeComplete").asBoolean()).isFalse();
    }
    Invocation taskQuery =
        invokeFreshJvmWithTimeout(
            fixture.configFile(), environment, "artifact", "--run", affectedRun,
            "--key", "ONTOLOGY_TASK_RESULT", "--task-ref", emptyBindingTaskRef, "--max-bytes", "16000000");
    assertThat(taskQuery.exitCode()).as(taskQuery.errors()).isZero();
    JsonNode query = commandResult(taskQuery);
    assertThat(publishedOutcomeJson).isNotNull();
    assertThat(query.path("status").asText()).isEqualTo("BLOCKED_BY_DEPENDENCY");
    assertThat(query.path("outcome")).isEqualTo(publishedOutcomeJson);
    assertThat(publishedSourceMapSha256).isNotBlank();
    assertThat(emptyBindingReceiptSha256).isNotBlank();
    Invocation freshReader =
        invokeFreshCatalogReaderProbe(
            fixture.configFile(),
            affectedRun,
            emptyBindingTaskRef,
            publishedSourceMapSha256,
            emptyBindingReceiptSha256);
    assertThat(freshReader.exitCode()).as(freshReader.errors()).isZero();
    assertThat(freshReader.output()).isEqualTo("fresh-catalog-reader=OK\n");
    assertFreshReaderStderrAllowed(freshReader.errors());
    assertThat(requestCount(capture)).isEqualTo(callsBeforeQueue);
  }

  private static void assertEmptyValidatedBindingsOutcome(
      OntologyUsePublishedOutcome outcome, String expectedTaskRef) {
    assertThat(outcome.taskRef()).isEqualTo(expectedTaskRef);
    assertThat(outcome.kind()).isEqualTo(OntologyUseKind.BUSINESS_BINDING);
    assertThat(outcome.status()).isEqualTo(OntologyUseJobOutcome.Status.BLOCKED_BY_DEPENDENCY);
    assertThat(outcome.structureValid()).isFalse();
    assertThat(outcome.contractComplete()).isFalse();
    assertThat(outcome.inputFingerprint()).matches("[0-9a-f]{64}");
    assertThat(outcome.response()).isEmpty();
    assertThat(outcome.outputSchema()).isNull();
    assertThat(outcome.sourceMap()).isNull();
    assertThat(outcome.completeMetadata().path("requestStarted").asBoolean()).isFalse();
    assertThat(outcome.completeMetadata().path("requestEnded").asBoolean()).isFalse();
    assertThat(outcome.completeMetadata().path("rawCaptureStatus").asText())
        .isEqualTo("NOT_AVAILABLE");
    ObjectNode publicOutcome = outcome.toJson();
    assertThat(fieldNames(publicOutcome))
        .containsExactlyInAnyOrder(
            "schemaVersion",
            "taskRef",
            "kind",
            "status",
            "structureValid",
            "contractComplete",
            "inputFingerprint",
            "responseFingerprint",
            "outputSchema",
            "response",
            "validation",
            "completeMetadata");
    assertThat(publicOutcome.path("outputSchema").isNull()).isTrue();
    assertThat(publicOutcome.path("response").isNull()).isTrue();
    assertThat(publicOutcome.has("preparedSnapshot")).isFalse();
    assertThat(publicOutcome.has("snapshot")).isFalse();
    OntologyUsePublishedOutcome reopenedPublicOutcome =
        OntologyUsePublishedOutcome.reopen(publicOutcome, outcome.sourceMap());
    assertThat(reopenedPublicOutcome.toJson()).isEqualTo(publicOutcome);
    assertThat(reopenedPublicOutcome.sourceMap()).isNull();
    JsonNode validation = outcome.validation();
    assertThat(validation.path("admission").path("state").asText()).isEqualTo("WITHHELD");
    assertThat(validation.path("diagnostics").findValuesAsText("code"))
        .containsExactly("NO_VALIDATED_BINDINGS");
    JsonNode diagnostic = validation.path("diagnostics").path(0);
    assertThat(diagnostic.path("layer").asText()).isEqualTo("dependency");
    assertThat(diagnostic.path("targetRef").isNull()).isTrue();
    assertThat(diagnostic.path("sourceRefs").isEmpty()).isTrue();
    JsonNode receipt = diagnostic.path("preparation");
    assertThat(fieldNames(receipt))
        .containsExactlyInAnyOrder(
            "schemaVersion",
            "taskRef",
            "kind",
            "inputFingerprint",
            "blockedAt",
            "contextKey",
            "referenceOrigins",
            "availableBindingCount",
            "measurements");
    assertThat(receipt.path("schemaVersion").asText())
        .isEqualTo("ontology-use-preparation-receipt-v1");
    assertThat(receipt.path("taskRef").asText()).isEqualTo(expectedTaskRef);
    assertThat(receipt.path("kind").asText()).isEqualTo(OntologyUseKind.BUSINESS_BINDING.name());
    assertThat(receipt.path("inputFingerprint").asText()).isEqualTo(outcome.inputFingerprint());
    assertThat(receipt.path("blockedAt").asText()).isEqualTo("BINDING_SELECTION");
    assertThat(receipt.path("contextKey").isObject()).isTrue();
    assertThat(receipt.path("contextKey").size()).isGreaterThan(0);
    assertThat(receipt.path("referenceOrigins").isObject()).isTrue();
    assertThat(receipt.path("referenceOrigins").size()).isGreaterThan(0);
    assertThat(receipt.path("availableBindingCount").asInt(-1)).isZero();
    assertThat(receipt.path("measurements").isObject()).isTrue();
    assertThat(receipt.path("measurements").size()).isGreaterThan(0);
  }

  private void assertSavedUseReadingsFeedNonemptyRefinement(
      String label,
      OntologyConfiguredEntryTest.ConfigFixture fixture,
      Path root,
      Path capture,
      Map<String, String> environment,
      String baseRunId,
      ModulePublicationReference baseCheckpoint,
      SelectedSourceBasis selectedSourceBasis,
      OntologyUseKind selectedKind)
      throws Exception {
    PersistedAnalysisRunRequest basePersisted = reopenRequest(fixture.configFile(), baseRunId);
    ObjectNode baseFrozen = frozenFor(root.resolve("journal"), basePersisted.request());
    UseTaskManifest baseManifest = null;
    OntologyScopedCatalogCheckpoint baseCatalog = null;
    OntologyUsePublishedOutcome selectedSourceOutcome = null;
    JsonNode selectedSourceLocator = null;
    Set<String> baseOutcomeRefs = new TreeSet<>();
    Object baseConfiguration = configuredConfiguration(fixture.configFile());
    Object baseOpenedStores = configuredStores(baseConfiguration);
    try (AutoCloseable stores = (AutoCloseable) baseOpenedStores) {
      RunStoreHandle store = component(baseOpenedStores, "store", RunStoreHandle.class);
      AnalysisRunOutput baseOutput =
          RunStoreBootstrap.reopenAnalysisRunOutput(store, AnalysisRunId.parse(baseRunId))
              .orElseThrow();
      assertThat(baseOutput.ontologyOutput().catalogCheckpoint()).isEqualTo(baseCheckpoint);
      OntologyCheckpointReader reader =
          new OntologyCheckpointReader(
              component(baseOpenedStores, "outputModules", CanonicalModuleArtifactStore.class),
              component(
                  baseOpenedStores, "evidenceSteps", CanonicalAnalysisStepArtifactStore.class),
              null,
              org.sourceanalysis.app.adapter.cli.OntologyConfiguredRuntime
                  .scopedProjectionVerifier(store, root.resolve("journal")));
      baseCatalog = reader.reopenScopedCatalog(baseCheckpoint, selectedSourceBasis);
      assertThat(org.sourceanalysis.app.analysis.knowledge.OntologyUsePublicationContract
          .isCompleteScopedProducer(baseCatalog.verifiedCheckpointReceipt().moduleVersion())).isTrue();
      assertThat(baseCatalog.sourceBasis()).isEqualTo(selectedSourceBasis);
      assertThat(baseCatalog.verifiedScopedSelection().readingKind()).isEqualTo(selectedKind);
      baseManifest = baseCatalog.manifest();
      assertThat(baseCatalog.publishedOutcomes()).isNotEmpty();
      for (OntologyUsePublishedOutcome outcome : baseCatalog.publishedOutcomes()) {
        baseOutcomeRefs.add(outcome.taskRef());
        if (outcome.kind() != selectedKind
            || !baseCatalog.verifiedScopedSelection().stageTaskRefs().contains(outcome.taskRef())
            || outcome.response().isEmpty()) {
          continue;
        }
        ObjectNode sourceMap = outcome.sourceMap();
        if (sourceMap == null || !sourceMap.path("sourceLocators").isArray()) continue;
        for (JsonNode locator : sourceMap.path("sourceLocators")) {
          JsonNode range = locator.path("range");
          if (!locator.path("unitRef").isTextual()
              || locator.path("unitRef").asText().isBlank()
              || !locator.path("path").isTextual()
              || locator.path("path").asText().isBlank()
              || !locator.path("sha256").isTextual()
              || !locator.path("sha256").asText().matches("[0-9a-f]{64}")
              || !range.isObject()
              || !range.path("startOffsetUtf16").isIntegralNumber()
              || !range.path("lengthUtf16").isIntegralNumber()
              || range.path("startOffsetUtf16").asInt(-1) < 0
              || range.path("lengthUtf16").asInt(-1) <= 0) {
            continue;
          }
          selectedSourceOutcome = outcome;
          selectedSourceLocator = locator.deepCopy();
          break;
        }
        if (selectedSourceOutcome != null) break;
      }
    }
    assertThat(selectedSourceOutcome)
        .as(
            "%s-v4 selected stage must expose a real outcome with a physical source locator",
            selectedKind)
        .isNotNull();
    assertThat(selectedSourceLocator).isNotNull();
    String sourceTaskRef = selectedSourceOutcome.taskRef();
    assertThat(baseManifest.task(sourceTaskRef).kind()).isEqualTo(selectedKind);
    if (selectedKind == OntologyUseKind.BUSINESS_BINDING) {
      assertThat(baseManifest.task(sourceTaskRef).recipe().path("kindVariant").asText())
          .isIn("SOURCE_SELECTION", "GENERAL_LINK");
    }
    ObjectNode selectedSourceMap = selectedSourceOutcome.sourceMap();
    assertThat(selectedSourceMap.path("sourceKey").asText()).isEqualTo(baseManifest.sourceKey());
    PrivateModelJobResultStore baseResultStore =
        new PrivateModelJobResultStore(
            root.resolve("journal"), AnalysisRunId.parse(baseRunId), "ontology-entry-pair");
    var originalRaw =
        baseResultStore
            .readOntologyRaw(sha256(sourceTaskRef.getBytes(StandardCharsets.UTF_8)))
            .orElseThrow();
    assertThat(originalRaw.status().name()).isEqualTo("COMPLETE");
    assertThat(originalRaw.capturedUtf8()).isNotNull();
    assertThat(originalRaw.capturedUtf8().copyToByteArray())
        .containsExactly(
            CODEC
                .encodeCanonical(selectedSourceOutcome.response().orElseThrow().toJson())
                .copyToByteArray());

    int providerCallsBeforeMenu = requestCount(capture);
    Invocation sourceMenuInvocation =
        invokeFreshJvmWithTimeout(
            fixture.configFile(),
            environment,
            "artifact",
            "--run",
            baseRunId,
            "--key",
            "ONTOLOGY_REFINEMENT_SOURCE_MENU",
            "--task-ref",
            sourceTaskRef,
            "--max-bytes",
            "16000000");
    assertThat(sourceMenuInvocation.exitCode()).as(sourceMenuInvocation.errors()).isZero();
    assertThat(requestCount(capture)).isEqualTo(providerCallsBeforeMenu);
    JsonNode publicSourceMenu = JSON.readTree(sourceMenuInvocation.output());
    assertThat(publicSourceMenu.path("schemaVersion").asText())
        .isEqualTo("ontology-refinement-source-menu-v1");
    assertThat(publicSourceMenu.path("baseCatalogCheckpoint"))
        .isEqualTo(moduleReferenceJson(baseCheckpoint));
    assertThat(publicSourceMenu.path("taskRef").asText()).isEqualTo(sourceTaskRef);
    assertThat(publicSourceMenu.path("sourceMenuReceiptSha256").asText()).matches("[0-9a-f]{64}");
    assertThat(publicSourceMenu.path("items").isArray()).isTrue();
    assertThat(publicSourceMenu.path("items")).isNotEmpty();
    assertThat(publicSourceMenu.path("gaps").isArray()).isTrue();

    JsonNode matchingSourceMenuItem = null;
    for (JsonNode item : publicSourceMenu.path("items")) {
      if (!"LOCATOR_SLICE".equals(item.path("mode").asText())) continue;
      JsonNode physical = item.path("physical");
      JsonNode physicalRange = physical.path("range");
      if (selectedSourceLocator.path("unitRef").asText().equals(item.path("sourceRef").asText())
          && selectedSourceLocator.path("path").asText().equals(physical.path("path").asText())
          && selectedSourceLocator.path("sha256").asText().equals(physical.path("sha256").asText())
          && selectedSourceLocator.path("range").path("startOffsetUtf16").asInt(-1)
              == physicalRange.path("startOffsetUtf16").asInt(-1)
          && selectedSourceLocator.path("range").path("lengthUtf16").asInt(-1)
              == physicalRange.path("lengthUtf16").asInt(-1)) {
        matchingSourceMenuItem = item;
        break;
      }
    }
    assertThat(matchingSourceMenuItem)
        .as("the issued %s-v4 menu must contain the selected physical locator", selectedKind)
        .isNotNull();
    assertThat(matchingSourceMenuItem.path("sourceTaskRef").asText()).isEqualTo(sourceTaskRef);
    assertThat(matchingSourceMenuItem.path("sourceKey").asText())
        .isEqualTo(baseManifest.sourceKey());
    assertThat(matchingSourceMenuItem.path("shortKey").isTextual()).isTrue();
    assertThat(matchingSourceMenuItem.path("shortKey").asText()).isNotBlank();
    assertThat(matchingSourceMenuItem.path("blockRef").isTextual()).isTrue();
    assertThat(matchingSourceMenuItem.path("blockRef").asText()).isNotBlank();
    assertThat(matchingSourceMenuItem.path("bodySha256").asText()).matches("[0-9a-f]{64}");
    assertThat(matchingSourceMenuItem.path("bodyByteCount").asInt(-1)).isPositive();

    JsonNode baseBudget = baseFrozen.path("orchestration").path("budget");
    assertThat(baseBudget.path("cohortId").asText()).matches("[0-9a-f]{64}");
    assertThat(baseBudget.path("sourceBasisSha256").asText()).matches("[0-9a-f]{64}");
    assertThat(baseBudget.path("completeGeneratedEntryIds").isArray()).isTrue();
    assertThat(baseBudget.path("maxStarts").isIntegralNumber()).isTrue();
    assertThat(baseBudget.path("cohortMaxConcurrency").isIntegralNumber()).isTrue();
    PrivateModelJobResultStore inheritedBudgetStore =
        new PrivateModelJobResultStore(
            root.resolve("journal"), AnalysisRunId.parse(baseRunId), "ontology-single-entry");
    ReadingBudgetBinding inheritedBudgetBinding =
        inheritedBudgetStore.bindOntologyReadingBudget(
            baseBudget.path("sourceBasisSha256").asText(),
            textValues(baseBudget.path("completeGeneratedEntryIds")),
            baseBudget.path("maxStarts").asInt(),
            baseBudget.path("cohortMaxConcurrency").asInt());
    ObjectNode budgetBeforeRefinement =
        inheritedBudgetStore.ontologyReadingBudget(inheritedBudgetBinding);
    assertThat(budgetBeforeRefinement.path("reservedStarts").isIntegralNumber()).isTrue();
    assertThat(budgetBeforeRefinement.path("observedStarts").isIntegralNumber()).isTrue();
    assertThat(budgetBeforeRefinement.path("inFlight").isIntegralNumber()).isTrue();
    assertThat(budgetBeforeRefinement.path("inFlight").asInt()).isZero();

    ObjectNode config = (ObjectNode) JSON.readTree(Files.readString(fixture.configFile()));
    Path currentOutputPolicy =
        Path.of(config.path("policies").path("output").asText()).toRealPath();
    Path refinementOutputPolicy = root.resolve(label + "-refinement-output-policy-v5.json");
    Files.write(refinementOutputPolicy, Files.readAllBytes(currentOutputPolicy));
    ObjectNode refinementConfig = config.deepCopy();
    refinementConfig.put("schemaVersion", "repository-run-config-v5");
    refinementConfig
        .with("policies")
        .put("output", refinementOutputPolicy.toAbsolutePath().toString());
    Path refinementConfigFile =
        root.resolve("repository-run-" + label + "-refinement-config-v5.json");
    Files.write(refinementConfigFile, CODEC.encodeCanonical(refinementConfig).copyToByteArray());
    addScopedV4OutputPolicies(
        refinementConfigFile,
        new ScopedV4Policy(
            "REPOSITORY_KNOWLEDGE_ONTOLOGY_CATALOG",
            "ontology-refinement-catalog-v2",
            "repository-knowledge-ontology-catalog",
            "application/json",
            "STANDALONE_JSON"),
        new ScopedV4Policy(
            "REPOSITORY_KNOWLEDGE_ONTOLOGY_COVERAGE",
            "ontology-refinement-coverage-v2",
            "repository-knowledge-ontology-coverage",
            "application/json",
            "STANDALONE_JSON"),
        new ScopedV4Policy(
            "REPOSITORY_KNOWLEDGE_ONTOLOGY_REFINEMENT",
            "ontology-refinement-log-v2",
            "repository-knowledge-ontology-refinement",
            "application/x-ndjson",
            "CANONICAL_JSONL"),
        new ScopedV4Policy(
            "REPOSITORY_KNOWLEDGE_ONTOLOGY_SOURCE_MAP",
            "ontology-refinement-source-map-v2",
            "repository-knowledge-ontology-source-map",
            "application/x-ndjson",
            "CANONICAL_JSONL"),
        new ScopedV4Policy(
            "REPOSITORY_KNOWLEDGE_ONTOLOGY_ADMISSION",
            "ontology-refinement-admission-v2",
            "repository-knowledge-ontology-admission",
            "application/json",
            "STANDALONE_JSON"));

    List<String> sortedFinalTaskRefs =
        basePersisted.request().ontologyInputs().selectedTaskRefs().stream().sorted().toList();
    ArrayNode canonicalFinalTaskRefs = JSON.createArrayNode();
    sortedFinalTaskRefs.forEach(canonicalFinalTaskRefs::add);
    ObjectNode refinementPlan = JSON.createObjectNode();
    refinementPlan.put("schemaVersion", "ontology-refinement-plan-v4");
    refinementPlan.put("planId", "scoped-" + label + "-refinement-v4-issued-build");
    refinementPlan.set(
        "baseCatalogCheckpoint", OntologyPublicationSupport.metadataNode(baseCheckpoint));
    ObjectNode refinementScope = refinementPlan.putObject("scope");
    refinementScope.put(
        "fingerprint", sha256(CODEC.encodeCanonical(canonicalFinalTaskRefs).copyToByteArray()));
    refinementScope.set("taskRefs", canonicalFinalTaskRefs);
    refinementPlan.putObject("budget").put("maxStarts", 1).put("maxConcurrency", 1);
    refinementPlan.putNull("privateImport");
    refinementPlan.putNull("historicalReplay");
    refinementPlan.putNull("reviewedSupplement");
    refinementPlan.putNull("recordCorrectionPolicy");
    ObjectNode taskEnvelope = refinementPlan.putArray("tasks").addObject();
    ObjectNode buildTask = taskEnvelope.putObject("task");
    String buildTaskKey = "scoped-" + label + "-entry-build";
    buildTask.put("taskKey", buildTaskKey);
    buildTask.put("kind", "BUILD");
    buildTask.put("question", "What source-defined object is represented by this code slice?");
    buildTask.putArray("scopeTaskRefs").add(sourceTaskRef);
    buildTask.putArray("candidateMenu");
    buildTask.putArray("recordKinds").add("objects");
    ObjectNode providerConfiguration =
        (ObjectNode) config.path("modelJobs").path("provider").deepCopy();
    buildTask
        .putObject("modelConfiguration")
        .put("model", providerConfiguration.path("model").asText())
        .put("reasoningEffort", providerConfiguration.path("reasoningEffort").asText())
        .put("serviceTier", "default")
        .put("fastMode", false);
    ObjectNode sourceAddress = buildTask.putArray("sourceMenu").addObject();
    for (String field :
        List.of("shortKey", "sourceTaskRef", "sourceKey", "sourceRef", "blockRef")) {
      sourceAddress.set(field, matchingSourceMenuItem.path(field).deepCopy());
    }
    taskEnvelope.put(
        "sourceMenuReceiptSha256", publicSourceMenu.path("sourceMenuReceiptSha256").asText());
    assertThat(buildTask.path("taskKey").asText()).isNotEqualTo(sourceTaskRef);
    assertThat(textValues(buildTask.path("scopeTaskRefs"))).containsExactly(sourceTaskRef);
    assertThat(buildTask.path("modelConfiguration"))
        .isEqualTo(
            JSON.createObjectNode()
                .put("model", providerConfiguration.path("model").asText())
                .put("reasoningEffort", providerConfiguration.path("reasoningEffort").asText())
                .put("serviceTier", "default")
                .put("fastMode", false));
    assertThat(refinementPlan.toString())
        .doesNotContain("actualInput", "sourceMap", "rawBytes", "sourceBodies");
    assertThat(buildTask.toString()).doesNotContain("actualInput", "rawBytes", "sourceBodies");
    assertThat(
            OntologyPublicationSupport.metadataModuleReference(
                (ObjectNode) refinementPlan.path("baseCatalogCheckpoint")))
        .isEqualTo(baseCheckpoint);

    Path refinementPlanFile = root.resolve("scoped-" + label + "-refinement-v4-issued-build.json");
    Files.write(refinementPlanFile, CODEC.encodeCanonical(refinementPlan).copyToByteArray());
    ObjectNode corruptReceiptPlan = refinementPlan.deepCopy();
    corruptReceiptPlan.put("planId", "scoped-" + label + "-refinement-v4-corrupt-receipt");
    String issuedReceipt = publicSourceMenu.path("sourceMenuReceiptSha256").asText();
    String corruptReceipt =
        (issuedReceipt.charAt(0) == '0' ? '1' : '0') + issuedReceipt.substring(1);
    ((ObjectNode) corruptReceiptPlan.path("tasks").get(0))
        .put("sourceMenuReceiptSha256", corruptReceipt);
    Path corruptReceiptPlanFile = root.resolve("scoped-" + label + "-refinement-v4-corrupt.json");
    Files.write(
        corruptReceiptPlanFile, CODEC.encodeCanonical(corruptReceiptPlan).copyToByteArray());
    int providerCallsBeforeCorruptReceipt = requestCount(capture);
    Invocation corruptReceiptStart =
        invokeFreshJvmWithTimeout(
            refinementConfigFile,
            environment,
            "start",
            "--target",
            "ontology-refinement",
            "--refinement-plan",
            corruptReceiptPlanFile.toString());
    assertThat(corruptReceiptStart.exitCode()).isNotZero();
    assertThat(requestCount(capture)).isEqualTo(providerCallsBeforeCorruptReceipt);

    int providerCallsBeforeStart = requestCount(capture);
    Invocation refinementStart =
        invokeFreshJvmWithTimeout(
            refinementConfigFile,
            environment,
            "start",
            "--target",
            "ontology-refinement",
            "--refinement-plan",
            refinementPlanFile.toString());
    assertThat(refinementStart.exitCode()).as(refinementStart.errors()).isZero();
    assertThat(refinementStart.output()).contains("lifecycleState=QUEUED");
    assertThat(requestCount(capture)).isEqualTo(providerCallsBeforeStart);
    String refinementRun = runId(refinementStart);
    PersistedAnalysisRunRequest persistedRefinement =
        reopenRequest(refinementConfigFile, refinementRun);
    assertThat(persistedRefinement.request().selectedSourceBasis()).isEqualTo(selectedSourceBasis);
    assertThat(persistedRefinement.request().ontologyInputs().selectedTaskRefs())
        .containsExactlyInAnyOrderElementsOf(sortedFinalTaskRefs);
    ObjectNode refinementFrozen =
        schemaDocuments(root.resolve("journal"), "model-job-execution-config-v12").stream()
            .filter(value -> refinementPlan.equals(value.path("refinementExecution").path("plan")))
            .findFirst()
            .orElseThrow(() -> new AssertionError("missing selected-kind v4 refinement freeze"));
    assertThat(refinementFrozen.path("refinementExecution").path("plan")).isEqualTo(refinementPlan);
    assertThat(refinementFrozen.path("upstreamRefs").path("baseCatalogCheckpoint"))
        .isEqualTo(moduleReferenceJson(baseCheckpoint));
    assertThat(
            refinementFrozen
                .path("refinementExecution")
                .path("executionBinding")
                .path("serviceTier")
                .asText())
        .isEqualTo("default");

    Invocation refinementExecution =
        invokeFreshJvmWithTimeout(
            refinementConfigFile,
            environment,
            "execute-step",
            "--target",
            "ontology-refinement",
            "--run",
            refinementRun,
            "--refinement-plan",
            refinementPlanFile.toString());
    assertThat(refinementExecution.exitCode()).as(refinementExecution.errors()).isZero();
    assertThat(refinementExecution.output()).contains("lifecycleState=FINISHED");
    assertThat(requestCount(capture)).isEqualTo(providerCallsBeforeStart + 1);
    int providerRequest = providerCallsBeforeStart + 1;
    List<String> providerArguments =
        Files.readAllLines(
            capture.resolve("exec-" + providerRequest + ".args"), StandardCharsets.UTF_8);
    int execIndex = providerArguments.indexOf("exec");
    int normalTierIndex = providerArguments.indexOf("service_tier=\"default\"");
    int disableFastModeIndex = providerArguments.indexOf("--disable");
    assertThat(execIndex).isGreaterThan(0);
    assertThat(normalTierIndex).isGreaterThan(execIndex);
    assertThat(providerArguments.get(normalTierIndex - 1)).isEqualTo("--config");
    assertThat(providerArguments.stream().filter("service_tier=\"default\""::equals).count())
        .isEqualTo(1);
    assertThat(providerArguments).doesNotContain("service_tier=\"fast\"", "--enable");
    assertThat(disableFastModeIndex).isGreaterThan(normalTierIndex);
    assertThat(providerArguments.get(disableFastModeIndex + 1)).isEqualTo("fast_mode");
    assertThat(providerArguments.stream().filter("fast_mode"::equals).count()).isEqualTo(1);

    JsonNode refinementInput =
        structuredInput(
            Files.readString(
                capture.resolve("exec-" + providerRequest + ".prompt"), StandardCharsets.UTF_8));
    assertThat(refinementInput.path("schemaVersion").asText())
        .isEqualTo("ontology-refinement-material-v1");
    assertThat(refinementInput.path("taskKey").asText()).isEqualTo(buildTaskKey);
    assertThat(refinementInput.path("kind").asText()).isEqualTo("BUILD");
    assertThat(textValues(refinementInput.path("scopeTaskRefs"))).containsExactly(sourceTaskRef);
    assertThat(textValues(refinementInput.path("recordKinds"))).containsExactly("objects");
    assertThat(refinementInput.path("sourceBodies").isArray()).isTrue();
    assertThat(refinementInput.path("sourceBodies")).hasSize(1);
    assertThat(refinementInput.path("sourceUses").isArray()).isTrue();
    assertThat(refinementInput.path("sourceUses")).hasSize(1);
    JsonNode sourceBody = refinementInput.path("sourceBodies").get(0);
    JsonNode sourceUse = refinementInput.path("sourceUses").get(0);
    assertThat(sourceBody.path("text").isTextual()).isTrue();
    assertThat(sha256(sourceBody.path("text").asText().getBytes(StandardCharsets.UTF_8)))
        .isEqualTo(matchingSourceMenuItem.path("bodySha256").asText());
    assertThat(sourceBody.path("text").asText().getBytes(StandardCharsets.UTF_8).length)
        .isEqualTo(matchingSourceMenuItem.path("bodyByteCount").asInt());
    assertThat(sourceUse.path("sourceRef").asText())
        .isEqualTo(matchingSourceMenuItem.path("sourceRef").asText());
    assertThat(textValues(sourceUse.path("blockRefs")))
        .containsExactly(matchingSourceMenuItem.path("blockRef").asText());
    assertThat(sourceUse.path("blocks").path(0).path("sourceKey").asText())
        .isEqualTo(matchingSourceMenuItem.path("shortKey").asText());
    assertThat(sourceUse.path("blocks").path(0).path("blockRef").asText())
        .isEqualTo(matchingSourceMenuItem.path("blockRef").asText());
    JsonNode refinementSchema =
        JSON.readTree(
            Files.readString(
                capture.resolve("exec-" + providerRequest + ".schema"), StandardCharsets.UTF_8));
    assertThat(refinementSchema.path("properties").path("schemaVersion").path("const").asText())
        .isEqualTo("ontology-refinement-response-v1");
    assertThat(refinementSchema.path("properties").path("taskKey").path("const").asText())
        .isEqualTo(buildTaskKey);
    assertThat(fieldNames(refinementSchema.path("properties")))
        .containsExactlyInAnyOrder(
            "schemaVersion", "taskKey", "objects", "explicitDecisions", "readRequests", "issues");
    JsonNode refinementResponse =
        JSON.readTree(
            Files.readString(
                capture.resolve("exec-" + providerRequest + ".response"), StandardCharsets.UTF_8));
    assertThat(refinementResponse.path("schemaVersion").asText())
        .isEqualTo("ontology-refinement-response-v1");
    assertThat(refinementResponse.path("taskKey").asText()).isEqualTo(buildTaskKey);
    assertThat(fieldNames(refinementResponse))
        .containsExactlyInAnyOrder(
            "schemaVersion", "taskKey", "objects", "explicitDecisions", "readRequests", "issues");

    PrivateModelJobResultStore refinementResultStore =
        new PrivateModelJobResultStore(
            root.resolve("journal"), AnalysisRunId.parse(refinementRun), "ontology-refinement");
    var refinementRaw = refinementResultStore.readOntologyRaw(buildTaskKey).orElseThrow();
    assertThat(refinementRaw.status().name()).isEqualTo("COMPLETE");
    assertThat(refinementRaw.capturedUtf8()).isNotNull();
    assertThat(refinementRaw.capturedUtf8().copyToByteArray())
        .containsExactly(CODEC.encodeCanonical(refinementResponse).copyToByteArray());

    ModulePublicationReference refinedCheckpoint;
    JsonNode refinedCatalog;
    Object refinementConfiguration = configuredConfiguration(refinementConfigFile);
    Object refinementStores = configuredStores(refinementConfiguration);
    Object originalConfiguration = configuredConfiguration(fixture.configFile());
    Object originalStores = configuredStores(originalConfiguration);
    try (AutoCloseable stores = (AutoCloseable) refinementStores;
        AutoCloseable originalBaseStores = (AutoCloseable) originalStores) {
      RunStoreHandle store = component(refinementStores, "store", RunStoreHandle.class);
      RunStoreHandle originalBaseStore = component(originalStores, "store", RunStoreHandle.class);
      AnalysisRunOutput refinementOutput =
          RunStoreBootstrap.reopenAnalysisRunOutput(store, AnalysisRunId.parse(refinementRun))
              .orElseThrow();
      refinedCheckpoint = refinementOutput.ontologyOutput().catalogCheckpoint();
      assertThat(refinedCheckpoint).isNotNull();
      ReopenedModulePublication refinedPublication =
          component(refinementStores, "outputModules", CanonicalModuleArtifactStore.class)
              .reopen(refinedCheckpoint);
      ReopenedModulePublication originalPublication =
          component(originalStores, "outputModules", CanonicalModuleArtifactStore.class)
              .reopen(baseCheckpoint);
      assertThat(refinedPublication.receipt().moduleVersion()).isEqualTo("v5");
      assertThat(refinedPublication.receipt().upstreamArtifacts())
          .containsAll(
              originalPublication.receipt().payloadArtifacts().stream()
                  .map(
                      descriptor ->
                          new ArtifactReference(descriptor.artifactId(), descriptor.sha256()))
                  .toList());
      assertThat(refinedPublication.payloads())
          .extracting(payload -> payload.descriptor().fileName())
          .containsExactlyInAnyOrder(
              "ontology-catalog.json",
              "ontology-refinement.jsonl",
              "ontology-coverage.json",
              "ontology-source-map.jsonl",
              "ontology-admission.json");
      assertThat(refinedPublication.payloads())
          .extracting(payload -> payload.descriptor().schemaVersion())
          .containsExactlyInAnyOrder(
              "ontology-refinement-catalog-v2",
              "ontology-refinement-log-v2",
              "ontology-refinement-coverage-v2",
              "ontology-refinement-source-map-v2",
              "ontology-refinement-admission-v2");
      refinedCatalog = payloadDocuments(refinedPublication).get("ontology-catalog.json");
      assertThat(refinedCatalog.path("schemaVersion").asText())
          .isEqualTo("ontology-refinement-catalog-v2");
      assertThat(refinedCatalog.path("baseCheckpoint").path("catalogCheckpoint"))
          .isEqualTo(refinementPlan.path("baseCatalogCheckpoint"));
      assertThat(refinedCatalog.path("sourceBasis"))
          .isEqualTo(OntologyPublicationSupport.metadataNode(selectedSourceBasis));
      Set<String> refinedCandidateRefs = new TreeSet<>();
      JsonNode retainedSourceCandidate = null;
      for (JsonNode candidate : refinedCatalog.path("projectionData").path("candidateRecords")) {
        String candidateTaskRef = candidate.path("identity").path("taskRef").asText();
        if (!candidateTaskRef.isBlank()) refinedCandidateRefs.add(candidateTaskRef);
        if (sourceTaskRef.equals(candidateTaskRef)) retainedSourceCandidate = candidate;
      }
      assertThat(refinedCandidateRefs).containsAll(baseOutcomeRefs);
      assertThat(retainedSourceCandidate)
          .as("the selected %s-v4 outcome must remain attributable after BUILD", selectedKind)
          .isNotNull();
      assertThat(retainedSourceCandidate.path("record").path("payload"))
          .isEqualTo(selectedSourceOutcome.response().orElseThrow().toJson());
      assertThat(textValues(retainedSourceCandidate.path("record").path("sourceMapRefs")))
          .contains("canonical-outcome:" + sourceTaskRef);
      assertThat(retainedSourceCandidate.path("record").path("responseFingerprint").asText())
          .isEqualTo(selectedSourceOutcome.responseFingerprint());
      JsonNode selectedDisposition = null;
      for (JsonNode disposition : refinedCatalog.path("projectionData").path("taskDispositions")) {
        if (sourceTaskRef.equals(disposition.path("taskRef").asText())) {
          selectedDisposition = disposition;
          break;
        }
      }
      assertThat(selectedDisposition).isNotNull();
      assertThat(selectedDisposition.path("publishedStatus").asText())
          .isEqualTo(selectedSourceOutcome.status().name());
      assertThat(selectedDisposition.path("answerState").asText()).isEqualTo("PRESENT");
      assertThat(selectedDisposition.path("rawArtifacts")).isEmpty();

      JsonNode completedRaw = null;
      for (JsonNode row : jsonlRecords(refinedPublication, "ontology-refinement.jsonl")) {
        if (buildTaskKey.equals(row.path("rawArtifact").path("taskRef").asText())) {
          completedRaw = row.path("rawArtifact");
          break;
        }
      }
      assertThat(completedRaw).isNotNull();
      assertThat(completedRaw.path("taskRef").asText()).isEqualTo(buildTaskKey);
      assertThat(completedRaw.path("rawBytes").asText())
          .isEqualTo(
              new String(
                  CODEC.encodeCanonical(refinementResponse).copyToByteArray(),
                  StandardCharsets.UTF_8));

      OntologyArtifactReader freshReader =
          new OntologyArtifactReader(
              component(refinementStores, "outputModules", CanonicalModuleArtifactStore.class),
              component(
                  refinementStores, "evidenceSteps", CanonicalAnalysisStepArtifactStore.class),
              component(originalStores, "outputModules", CanonicalModuleArtifactStore.class),
              component(refinementStores, "outputModules", CanonicalModuleArtifactStore.class),
              null,
              org.sourceanalysis.app.adapter.cli.OntologyConfiguredRuntime
                  .scopedProjectionVerifier(originalBaseStore, root.resolve("journal")));
      JsonNode reopenedCatalog = freshReader.reopenScopedRefined(refinedCheckpoint).toJson();
      assertThat(reopenedCatalog.path("sourceBasis")).isEqualTo(refinedCatalog.path("sourceBasis"));
      assertThat(reopenedCatalog.path("baseCheckpoint"))
          .isEqualTo(refinedCatalog.path("baseCheckpoint"));
      boolean reopenedRetainsSource = false;
      for (JsonNode candidate : reopenedCatalog.path("projectionData").path("candidateRecords")) {
        if (sourceTaskRef.equals(candidate.path("identity").path("taskRef").asText())) {
          reopenedRetainsSource = true;
          break;
        }
      }
      assertThat(reopenedCatalog.path("projectionData").path("candidateRecords")).isNotEmpty();
      assertThat(reopenedRetainsSource).isTrue();
    }

    Invocation refinedSourceMapArtifact =
        invokeFreshJvmWithTimeout(
            refinementConfigFile,
            environment,
            "artifact",
            "--run",
            refinementRun,
            "--key",
            "ONTOLOGY_SOURCE_MAP",
            "--max-bytes",
            "16000000");
    assertThat(refinedSourceMapArtifact.exitCode()).as(refinedSourceMapArtifact.errors()).isZero();
    assertThat(refinedSourceMapArtifact.output()).contains(sourceTaskRef);
    Invocation refinedCatalogArtifact =
        invokeFreshJvmWithTimeout(
            refinementConfigFile,
            environment,
            "artifact",
            "--run",
            refinementRun,
            "--key",
            "ONTOLOGY_CATALOG",
            "--max-bytes",
            "16000000");
    assertThat(refinedCatalogArtifact.exitCode()).as(refinedCatalogArtifact.errors()).isZero();
    JsonNode publicRefinedCatalog = JSON.readTree(refinedCatalogArtifact.output());
    assertThat(publicRefinedCatalog.path("schemaVersion").asText())
        .isEqualTo("ontology-refinement-catalog-v2");
    assertThat(refinedCatalogArtifact.output()).contains(sourceTaskRef);
    assertThat(CODEC.encodeCanonical(publicRefinedCatalog.path("projectionData")).copyToByteArray())
        .containsExactly(
            CODEC.encodeCanonical(refinedCatalog.path("projectionData")).copyToByteArray());
    Invocation refinedHtmlArtifact =
        invokeFreshJvmWithTimeout(
            refinementConfigFile,
            environment,
            "artifact",
            "--run",
            refinementRun,
            "--key",
            "ONTOLOGY_VIEW_HTML",
            "--max-bytes",
            "16000000");
    assertThat(refinedHtmlArtifact.exitCode()).as(refinedHtmlArtifact.errors()).isZero();
    assertThat(refinedHtmlArtifact.output())
        .startsWith("<!doctype html>")
        .contains(
            "有效目录版本：ontology-refinement-catalog-v2",
            "基础目录结果：" + baseCheckpoint.moduleReceiptId().value(),
            "<script id=\"refined-ontology-data\" type=\"application/json\">");

    JsonNode verifiedScope = refinementFrozen.path("refinementExecution").path("verifiedScope");
    assertThat(verifiedScope.path("cohortId").asText())
        .isEqualTo(baseBudget.path("cohortId").asText());
    assertThat(verifiedScope.path("sourceBasisSha256").asText())
        .isEqualTo(baseBudget.path("sourceBasisSha256").asText());
    assertThat(textValues(verifiedScope.path("completeGeneratedEntryIds")))
        .containsExactlyElementsOf(textValues(baseBudget.path("completeGeneratedEntryIds")));
    assertThat(verifiedScope.path("maxStarts").asInt())
        .isEqualTo(baseBudget.path("maxStarts").asInt());
    assertThat(verifiedScope.path("cohortMaxConcurrency").asInt())
        .isEqualTo(baseBudget.path("cohortMaxConcurrency").asInt());
    PrivateModelJobResultStore postRefinementBudgetStore =
        new PrivateModelJobResultStore(
            root.resolve("journal"), AnalysisRunId.parse(refinementRun), "ontology-refinement");
    ReadingBudgetBinding postRefinementBudgetBinding =
        postRefinementBudgetStore.bindOntologyReadingBudget(
            baseBudget.path("sourceBasisSha256").asText(),
            textValues(baseBudget.path("completeGeneratedEntryIds")),
            baseBudget.path("maxStarts").asInt(),
            baseBudget.path("cohortMaxConcurrency").asInt());
    ObjectNode postRefinementBudget =
        postRefinementBudgetStore.ontologyReadingBudget(postRefinementBudgetBinding);
    assertThat(postRefinementBudget.path("reservedStarts").asInt())
        .isEqualTo(budgetBeforeRefinement.path("reservedStarts").asInt() + 1);
    assertThat(postRefinementBudget.path("observedStarts").asInt())
        .isEqualTo(budgetBeforeRefinement.path("observedStarts").asInt() + 1);
    assertThat(postRefinementBudget.path("inFlight").asInt()).isZero();
    assertThat(refinedCheckpoint).isNotNull();
  }

  private static byte[] framedBytes(String value) {
    return framedBytes(value.getBytes(StandardCharsets.UTF_8));
  }

  private static byte[] framedBytes(byte[] value) {
    return java.nio.ByteBuffer.allocate(Long.BYTES + value.length)
        .order(java.nio.ByteOrder.BIG_ENDIAN)
        .putLong(value.length)
        .put(value)
        .array();
  }

  private static void executeAffectedMixedCatalogWithEmptyGeneralLinkAndReopen(
      Path root,
      Path configFile,
      Map<String, String> environment,
      Path frontendFrameworkHome,
      Path capture,
      String localRun,
      List<String> localOutcomeRefs,
      int localTransportRequestCount,
      List<String> scopedEntryArguments,
      String maxStarts,
      String baselineCatalogRun,
      PersistedAnalysisRunRequest baselineCatalogPersisted,
      ObjectNode baselineCatalogRequest,
      ObjectNode baselineCatalogFrozen,
      List<String> fullFinalTaskRefs,
      Set<String> expectedStageRefs,
      Set<String> expectedComputationRefs,
      Set<String> expectedReferenceRefs,
      Set<String> expectedBusinessRefs,
      UseTaskManifest manifest,
      String localSourceKey,
      String localManifestSha256)
      throws Exception {
    List<String> generalLinkRefs =
        expectedBusinessRefs.stream()
            .filter(
                taskRef ->
                    "GENERAL_LINK".equals(
                        manifest.task(taskRef).recipe().path("kindVariant").asText()))
            .sorted()
            .toList();
    List<String> sourceSelectionRefs =
        expectedBusinessRefs.stream()
            .filter(
                taskRef ->
                    "SOURCE_SELECTION".equals(
                        manifest.task(taskRef).recipe().path("kindVariant").asText()))
            .sorted()
            .toList();
    assertThat(generalLinkRefs).as("the saved manifest contains a GENERAL_LINK B").isNotEmpty();
    assertThat(sourceSelectionRefs)
        .as("this mixed fixture has no SOURCE_SELECTION B; the empty GENERAL_LINK is tested alone")
        .isEmpty();
    String emptyBindingTaskRef = generalLinkRefs.get(0);
    Set<String> affectedTaskRefSet = new TreeSet<>();
    affectedTaskRefSet.addAll(expectedComputationRefs);
    affectedTaskRefSet.addAll(expectedReferenceRefs);
    affectedTaskRefSet.add(emptyBindingTaskRef);
    List<String> affectedTaskRefs = List.copyOf(affectedTaskRefSet);
    assertThat(expectedStageRefs).containsAll(affectedTaskRefs);
    assertThat(baselineCatalogPersisted.request().ontologyInputs().selectedTaskRefs())
        .containsExactlyInAnyOrderElementsOf(fullFinalTaskRefs);
    assertThat(requestCount(capture)).isEqualTo(localTransportRequestCount);

    List<String> affectedStartArguments =
        new ArrayList<>(List.of("start", "--target", "ontology-catalog"));
    affectedStartArguments.addAll(scopedEntryArguments);
    affectedStartArguments.addAll(List.of("--prerequisite-run", localRun));
    for (String taskRef : affectedTaskRefs)
      affectedStartArguments.addAll(List.of("--affected-task-ref", taskRef));
    affectedStartArguments.addAll(List.of("--max-starts", maxStarts));
    Invocation affectedStart =
        invokeScopedCatalogFreshJvm(
            configFile,
            environment,
            frontendFrameworkHome,
            affectedStartArguments.get(0),
            affectedStartArguments.subList(1, affectedStartArguments.size()).toArray(String[]::new));
    assertThat(affectedStart.exitCode()).as(affectedStart.errors()).isZero();
    assertThat(affectedStart.output()).contains("lifecycleState=QUEUED");
    String affectedRun = runId(affectedStart);
    assertThat(affectedRun).isNotEqualTo(localRun).isNotEqualTo(baselineCatalogRun);
    assertThat(requestCount(capture)).isEqualTo(localTransportRequestCount);

    PersistedAnalysisRunRequest affectedPersisted = reopenRequest(configFile, affectedRun);
    ObjectNode affectedRequest =
        (ObjectNode) JSON.readTree(affectedPersisted.canonicalJson().copyToByteArray());
    ObjectNode affectedFrozen = frozenFor(root.resolve("journal"), affectedPersisted.request());
    JsonNode affectedInputs = affectedRequest.path("ontologyInputs");
    assertThat(affectedInputs.path("operation").asText()).isEqualTo("CATALOG");
    assertThat(textValues(affectedInputs.path("selectedTaskRefs")))
        .containsExactlyInAnyOrderElementsOf(
            textValues(baselineCatalogRequest.path("ontologyInputs").path("selectedTaskRefs")));
    assertThat(affectedFrozen.path("schemaVersion").asText())
        .isEqualTo("model-job-execution-config-v16");
    assertThat(affectedFrozen.path("selectedScope"))
        .isEqualTo(baselineCatalogFrozen.path("selectedScope"));
    assertThat(affectedFrozen.path("useExecution").path("expandedTaskRefs"))
        .isEqualTo(baselineCatalogFrozen.path("useExecution").path("expandedTaskRefs"));
    assertThat(
            CODEC.encodeCanonical(
                affectedFrozen.path("orchestration").path("scope").path("receipt")))
        .isEqualTo(
            CODEC.encodeCanonical(
                baselineCatalogFrozen.path("orchestration").path("scope").path("receipt")));
    assertThat(
            textValues(
                affectedFrozen.path("orchestration").path("scope").path("affectedTaskRefs")))
        .containsExactlyElementsOf(affectedTaskRefs);

    Invocation execution =
        invokeScopedCatalogFreshJvm(
            configFile,
            environment,
            frontendFrameworkHome,
            "execute-step",
            "--target",
            "ontology-catalog",
            "--run",
            affectedRun);
    assertThat(execution.exitCode()).as(execution.errors()).isZero();
    assertThat(execution.output()).contains("lifecycleState=FINISHED");
    int providerCallsAfterExecution = requestCount(capture);
    assertThat(providerCallsAfterExecution).isGreaterThan(localTransportRequestCount);
    List<JsonNode> capturedInputs = new ArrayList<>();
    for (int index = localTransportRequestCount + 1; index <= providerCallsAfterExecution; index++) {
      capturedInputs.add(
          structuredInput(
              Files.readString(
                  capture.resolve("exec-" + index + ".prompt"), StandardCharsets.UTF_8)));
    }
    List<String> dispatchedBusinessTaskRefs =
        capturedInputs.stream()
            .filter(input -> "BUSINESS_BINDING".equals(input.path("task").path("kind").asText()))
            .map(input -> input.path("task").path("taskRef").asText())
            .sorted()
            .toList();
    assertThat(dispatchedBusinessTaskRefs)
        .as("the empty GENERAL_LINK B is skipped; no B task reaches the configured Provider")
        .isEmpty();
    Set<String> expectedIndependentTaskRefs = new TreeSet<>(expectedComputationRefs);
    expectedIndependentTaskRefs.addAll(expectedReferenceRefs);
    assertThat(capturedInputs.stream()
            .map(input -> input.path("task").path("taskRef").asText())
            .collect(java.util.stream.Collectors.toSet()))
        .as("independent R/C tasks in the selected stage still execute")
        .containsExactlyInAnyOrderElementsOf(expectedIndependentTaskRefs)
        .doesNotContain(emptyBindingTaskRef);

    Object configuration = configuredConfiguration(configFile);
    Object openedStores = configuredStores(configuration);
    ModulePublicationReference checkpoint;
    ObjectNode blockedOutcomeJson = null;
    try (AutoCloseable stores = (AutoCloseable) openedStores) {
      RunStoreHandle store = component(openedStores, "store", RunStoreHandle.class);
      AnalysisRunOutput output =
          RunStoreBootstrap.reopenAnalysisRunOutput(store, AnalysisRunId.parse(affectedRun))
              .orElseThrow();
      checkpoint = output.ontologyOutput().catalogCheckpoint();
      assertThat(checkpoint).isNotNull();
      assertThat(output.ontologyOutput().requiredScopeComplete()).isFalse();
      OntologyCheckpointReader reader =
          new OntologyCheckpointReader(
              component(openedStores, "outputModules", CanonicalModuleArtifactStore.class),
              component(openedStores, "evidenceSteps", CanonicalAnalysisStepArtifactStore.class));
      OntologyScopedCatalogCheckpoint typed =
          reader.reopenScopedCatalog(checkpoint, affectedPersisted.request().selectedSourceBasis());
      assertThat(typed.verifiedCheckpointReceipt().moduleVersion()).isEqualTo("v9");
      assertThat(typed.manifest().canonicalSha256()).isEqualTo(localManifestSha256);
      assertThat(typed.manifest().sourceKey()).isEqualTo(localSourceKey);
      assertThat(typed.verifiedScopedSelection().finalTaskRefs())
          .containsExactlyInAnyOrderElementsOf(fullFinalTaskRefs);
      assertThat(typed.verifiedScopedSelection().stageTaskRefs())
          .containsExactlyElementsOf(affectedTaskRefs);
      assertThat(typed.prerequisiteRuns())
          .isEqualTo(affectedPersisted.request().ontologyInputs().scopeSelection().prerequisiteRuns());
      assertThat(typed.verifiedPrerequisites()).hasSize(1);
      assertThat(typed.verifiedPrerequisites().get(0).reference().runId().value())
          .isEqualTo(localRun);
      assertThat(typed.verifiedPrerequisites().get(0).publishedOutcomes())
          .extracting(OntologyUsePublishedOutcome::taskRef)
          .containsExactlyInAnyOrderElementsOf(localOutcomeRefs);
      assertThat(typed.publishedOutcomes())
          .extracting(OntologyUsePublishedOutcome::taskRef)
          .containsExactlyElementsOf(affectedTaskRefs);
      OntologyUsePublishedOutcome blockedOutcome =
          typed.publishedOutcomes().stream()
              .filter(outcome -> emptyBindingTaskRef.equals(outcome.taskRef()))
              .findFirst()
              .orElseThrow();
      assertEmptyValidatedBindingsOutcome(blockedOutcome, emptyBindingTaskRef);
      blockedOutcomeJson = blockedOutcome.toJson();
      typed.publishedOutcomes().stream()
          .filter(outcome -> expectedIndependentTaskRefs.contains(outcome.taskRef()))
          .forEach(
              outcome -> {
                assertThat(outcome.status()).isEqualTo(OntologyUseJobOutcome.Status.SUCCEEDED);
                assertThat(outcome.response()).isPresent();
              });

      ReopenedModulePublication reopened =
          component(openedStores, "outputModules", CanonicalModuleArtifactStore.class)
              .reopen(checkpoint);
      assertThat(reopened.payloads())
          .extracting(payload -> payload.descriptor().fileName())
          .containsExactlyInAnyOrder(
              "ontology-catalog.json",
              "ontology-pair-results.jsonl",
              "ontology-coverage.json",
              "ontology-source-map.jsonl",
              "ontology-admission.json");
      assertThat(reopened.payloads())
          .extracting(payload -> payload.descriptor().schemaVersion())
          .containsExactlyInAnyOrder(
              "ontology-use-catalog-v2",
              "ontology-use-round-result-v2",
              "ontology-use-coverage-v3",
              "ontology-use-source-map-v2",
              "ontology-use-admission-v2");
      Map<String, JsonNode> documents = payloadDocuments(reopened);
      JsonNode coverage = documents.get("ontology-coverage.json");
      assertThat(coverage.path("schemaVersion").asText()).isEqualTo("ontology-use-coverage-v3");
      assertThat(textValues(coverage.path("selectedScope").path("finalTaskRefs")))
          .containsExactlyInAnyOrderElementsOf(fullFinalTaskRefs);
      assertThat(textValues(coverage.path("selectedScope").path("stageTaskRefs")))
          .containsExactlyElementsOf(affectedTaskRefs);
      assertThat(textValues(coverage.path("selectedScope").path("affectedTaskRefs")))
          .containsExactlyElementsOf(affectedTaskRefs);
      assertThat(coverage.path("counts").path("outcomes").asInt())
          .isEqualTo(affectedTaskRefs.size());
      assertThat(coverage.path("requiredScopeComplete").asBoolean()).isFalse();
      List<JsonNode> rows = jsonlRecords(reopened, "ontology-pair-results.jsonl");
      assertThat(rows).hasSize(affectedTaskRefs.size() + 1);
      assertThat(textValues(rows.get(0).path("context").path("selectedTaskRefs")))
          .containsExactlyElementsOf(affectedTaskRefs);
      assertThat(
              rows.subList(1, rows.size()).stream()
                  .map(row -> row.path("outcome").path("taskRef").asText())
                  .collect(java.util.stream.Collectors.toSet()))
          .containsExactlyInAnyOrderElementsOf(affectedTaskRefs);
      assertThat(
              rows.stream()
                  .filter(row -> emptyBindingTaskRef.equals(row.path("outcome").path("taskRef").asText())))
          .hasSize(1);
    }

    Invocation taskQuery =
        invokeFreshJvmWithTimeout(
            configFile,
            environment,
            "artifact",
            "--run",
            affectedRun,
            "--key",
            "ONTOLOGY_TASK_RESULT",
            "--task-ref",
            emptyBindingTaskRef,
            "--max-bytes",
            "16000000");
    assertThat(taskQuery.exitCode()).as(taskQuery.errors()).isZero();
    JsonNode query = commandResult(taskQuery);
    assertThat(blockedOutcomeJson).isNotNull();
    assertThat(query.path("status").asText()).isEqualTo("BLOCKED_BY_DEPENDENCY");
    assertThat(query.path("outcome")).isEqualTo(blockedOutcomeJson);
    assertThat(requestCount(capture)).isEqualTo(providerCallsAfterExecution);
  }

  private static void executeAffectedComputationCatalogAndReopen(
      Path root,
      Path configFile,
      Map<String, String> environment,
      Path frontendFrameworkHome,
      Path capture,
      String localRun,
      List<String> localOutcomeRefs,
      int localTransportRequestCount,
      List<String> scopedEntryArguments,
      String maxStarts,
      String baselineCatalogRun,
      PersistedAnalysisRunRequest baselineCatalogPersisted,
      ObjectNode baselineCatalogRequest,
      ObjectNode baselineCatalogFrozen,
      List<String> fullFinalTaskRefs,
      UseTaskManifest manifest,
      String localSourceKey,
      String localManifestSha256)
      throws Exception {
    String affectedTaskRef =
        fullFinalTaskRefs.stream()
            .filter(
                ref ->
                    manifest.task(ref).kind() == OntologyUseKind.COMPUTATION
                        && manifest.task(ref).dependencyTaskRefs().isEmpty())
            .findFirst()
            .orElseThrow();
    assertThat(manifest.task(affectedTaskRef).kind()).isEqualTo(OntologyUseKind.COMPUTATION);
    assertThat(manifest.task(affectedTaskRef).dependencyTaskRefs()).isEmpty();
    assertThat(
            baselineCatalogPersisted
                .request()
                .ontologyInputs()
                .selectedTaskRefs())
        .containsExactlyInAnyOrderElementsOf(fullFinalTaskRefs);
    assertThat(requestCount(capture)).isEqualTo(localTransportRequestCount);

    List<String> affectedStartArguments =
        new ArrayList<>(List.of("start", "--target", "ontology-catalog"));
    affectedStartArguments.addAll(scopedEntryArguments);
    affectedStartArguments.addAll(
        List.of(
            "--prerequisite-run",
            localRun,
            "--affected-task-ref",
            affectedTaskRef,
            "--max-starts",
            maxStarts));
    Invocation affectedStart =
        invokeScopedCatalogFreshJvm(
            configFile,
            environment,
            frontendFrameworkHome,
            affectedStartArguments.get(0),
            affectedStartArguments.subList(1, affectedStartArguments.size()).toArray(String[]::new));
    assertThat(affectedStart.exitCode()).as(affectedStart.errors()).isZero();
    assertThat(affectedStart.output()).contains("lifecycleState=QUEUED");
    String affectedRun = runId(affectedStart);
    assertThat(affectedRun).isNotEqualTo(localRun).isNotEqualTo(baselineCatalogRun);
    assertThat(requestCount(capture))
        .as("queueing a narrowed CATALOG must not invoke the configured Provider")
        .isEqualTo(localTransportRequestCount);

    PersistedAnalysisRunRequest affectedPersisted = reopenRequest(configFile, affectedRun);
    ObjectNode affectedRequest =
        (ObjectNode) JSON.readTree(affectedPersisted.canonicalJson().copyToByteArray());
    ObjectNode affectedFrozen = frozenFor(root.resolve("journal"), affectedPersisted.request());
    JsonNode affectedInputs = affectedRequest.path("ontologyInputs");
    JsonNode affectedScope = affectedInputs.path("scopeSelection");
    assertThat(affectedRequest.path("schemaVersion").asText())
        .isEqualTo("analysis-run-request-v8");
    assertThat(affectedInputs.path("operation").asText()).isEqualTo("CATALOG");
    assertThat(textValues(affectedInputs.path("selectedTaskRefs")))
        .containsExactlyInAnyOrderElementsOf(
            textValues(baselineCatalogRequest.path("ontologyInputs").path("selectedTaskRefs")));
    assertThat(affectedScope.path("prerequisiteRuns"))
        .isEqualTo(
            baselineCatalogRequest
                .path("ontologyInputs")
                .path("scopeSelection")
                .path("prerequisiteRuns"));
    assertThat(affectedFrozen.path("schemaVersion").asText())
        .isEqualTo("model-job-execution-config-v16");
    assertThat(affectedFrozen.path("selectedScope"))
        .isEqualTo(baselineCatalogFrozen.path("selectedScope"));
    assertThat(affectedFrozen.path("useExecution").path("expandedTaskRefs"))
        .isEqualTo(baselineCatalogFrozen.path("useExecution").path("expandedTaskRefs"));
    assertThat(
            CODEC.encodeCanonical(
                affectedFrozen.path("orchestration").path("scope").path("receipt")))
        .isEqualTo(
            CODEC.encodeCanonical(
                baselineCatalogFrozen.path("orchestration").path("scope").path("receipt")));
    assertThat(textValues(affectedFrozen.path("orchestration").path("scope").path("affectedTaskRefs")))
        .containsExactly(affectedTaskRef);

    Invocation execution =
        invokeScopedCatalogFreshJvm(
            configFile,
            environment,
            frontendFrameworkHome,
            "execute-step",
            "--target",
            "ontology-catalog",
            "--run",
            affectedRun);
    assertThat(execution.exitCode()).as(execution.errors()).isZero();
    assertThat(execution.output()).contains("lifecycleState=FINISHED");
    assertThat(requestCount(capture) - localTransportRequestCount)
        .as("one selected independent COMPUTATION must make exactly one Provider request")
        .isEqualTo(1);

    List<String> capturedArguments =
        Files.readAllLines(
            capture.resolve("exec-" + (localTransportRequestCount + 1) + ".args"),
            StandardCharsets.UTF_8);
    assertThat(capturedArguments).contains("exec");
    JsonNode capturedInput =
        structuredInput(
            Files.readString(
                capture.resolve("exec-" + (localTransportRequestCount + 1) + ".prompt"),
                StandardCharsets.UTF_8));
    assertThat(capturedInput.path("schemaVersion").asText())
        .isEqualTo("ontology-use-input-v2");
    assertThat(capturedInput.path("task").path("kind").asText()).isEqualTo("COMPUTATION");
    assertThat(capturedInput.path("task").path("taskRef").asText())
        .isEqualTo(affectedTaskRef);
    assertThat(capturedInput.path("taskPrerequisites")).isEmpty();
    JsonNode capturedSchema =
        JSON.readTree(
            Files.readString(
                capture.resolve("exec-" + (localTransportRequestCount + 1) + ".schema"),
                StandardCharsets.UTF_8));
    assertThat(capturedSchema.path("$id").asText())
        .isEqualTo("urn:sourceanalysis:ontology-computation-response-v1");

    Object configuration = configuredConfiguration(configFile);
    Object openedStores = configuredStores(configuration);
    ModulePublicationReference checkpoint;
    ObjectNode publishedOutcomeJson = null;
    ObjectNode publishedSourceMap = null;
    try (AutoCloseable stores = (AutoCloseable) openedStores) {
      RunStoreHandle store = component(openedStores, "store", RunStoreHandle.class);
      AnalysisRunOutput output =
          RunStoreBootstrap.reopenAnalysisRunOutput(store, AnalysisRunId.parse(affectedRun))
              .orElseThrow();
      PersistedAnalysisRunRequest persisted =
          RunStoreBootstrap.reopenPersistedAnalysisRunRequest(store, AnalysisRunId.parse(affectedRun));
      checkpoint = output.ontologyOutput().catalogCheckpoint();
      assertThat(output.ontologyOutput().kind().name()).isEqualTo("ONTOLOGY_SCOPED_CATALOG");
      assertThat(checkpoint).isNotNull();
      assertThat(output.ontologyOutput().requiredScopeComplete()).isFalse();
      OntologyCheckpointReader reader =
          new OntologyCheckpointReader(
              component(openedStores, "outputModules", CanonicalModuleArtifactStore.class),
              component(openedStores, "evidenceSteps", CanonicalAnalysisStepArtifactStore.class));
      OntologyScopedCatalogCheckpoint typed =
          reader.reopenScopedCatalog(checkpoint, persisted.request().selectedSourceBasis());
      assertThat(typed.verifiedCheckpointReceipt().moduleVersion()).isEqualTo("v9");
      assertThat(typed.manifest().canonicalSha256()).isEqualTo(localManifestSha256);
      assertThat(typed.manifest().sourceKey()).isEqualTo(localSourceKey);
      assertThat(typed.verifiedScopedSelection().finalTaskRefs())
          .containsExactlyElementsOf(fullFinalTaskRefs);
      assertThat(typed.verifiedScopedSelection().stageTaskRefs())
          .containsExactly(affectedTaskRef);
      assertThat(typed.prerequisiteRuns())
          .isEqualTo(persisted.request().ontologyInputs().scopeSelection().prerequisiteRuns());
      assertThat(typed.verifiedPrerequisites()).hasSize(1);
      assertThat(typed.verifiedPrerequisites().get(0).publishedOutcomes())
          .extracting(OntologyUsePublishedOutcome::taskRef)
          .containsExactlyInAnyOrderElementsOf(localOutcomeRefs);
      assertThat(typed.publishedOutcomes())
          .extracting(OntologyUsePublishedOutcome::taskRef)
          .containsExactly(affectedTaskRef);
      OntologyUsePublishedOutcome outcome = typed.publishedOutcomes().get(0);
      publishedOutcomeJson = outcome.toJson();
      publishedSourceMap = outcome.sourceMap();
      assertThat(outcome.taskRef()).isEqualTo(affectedTaskRef);
      assertThat(outcome.kind()).isEqualTo(OntologyUseKind.COMPUTATION);
      assertThat(outcome.status()).isEqualTo(OntologyUseJobOutcome.Status.SUCCEEDED);
      assertThat(outcome.response()).isPresent();
      assertThat(outcome.response().orElseThrow().schemaVersion())
          .isEqualTo("urn:sourceanalysis:ontology-computation-response-v1");
      assertThat(outcome.sourceMap().path("sourceKey").asText()).isEqualTo(localSourceKey);

      ReopenedModulePublication reopened =
          component(openedStores, "outputModules", CanonicalModuleArtifactStore.class)
              .reopen(checkpoint);
      assertThat(reopened.payloads())
          .extracting(payload -> payload.descriptor().fileName())
          .containsExactlyInAnyOrder(
              "ontology-catalog.json",
              "ontology-pair-results.jsonl",
              "ontology-coverage.json",
              "ontology-source-map.jsonl",
              "ontology-admission.json");
      Map<String, JsonNode> documents = payloadDocuments(reopened);
      JsonNode catalog = documents.get("ontology-catalog.json");
      assertThat(catalog.path("manifestSha256").asText()).isEqualTo(localManifestSha256);
      assertThat(catalog.path("scopeReceiptSha256").asText())
          .isEqualTo(affectedScope.path("receiptSha256").asText());
      JsonNode coverage = documents.get("ontology-coverage.json");
      assertThat(coverage.path("schemaVersion").asText()).isEqualTo("ontology-use-coverage-v3");
      assertThat(textValues(coverage.path("selectedScope").path("finalTaskRefs")))
          .containsExactlyElementsOf(fullFinalTaskRefs);
      assertThat(textValues(coverage.path("selectedScope").path("stageTaskRefs")))
          .containsExactly(affectedTaskRef);
      assertThat(textValues(coverage.path("selectedScope").path("affectedTaskRefs")))
          .containsExactly(affectedTaskRef);
      assertThat(coverage.path("requiredScopeComplete").asBoolean()).isFalse();

      List<JsonNode> resultRecords = jsonlRecords(reopened, "ontology-pair-results.jsonl");
      assertThat(resultRecords).hasSize(2);
      JsonNode resultContext = resultRecords.get(0).path("context");
      assertThat(resultContext.path("sourceKey").asText()).isEqualTo(localSourceKey);
      assertThat(resultContext.path("manifestSha256").asText()).isEqualTo(localManifestSha256);
      assertThat(textValues(resultContext.path("selectedTaskRefs")))
          .containsExactly(affectedTaskRef);
      JsonNode outcomeRow = resultRecords.get(1);
      assertThat(outcomeRow.path("outcome").path("taskRef").asText())
          .isEqualTo(affectedTaskRef);
      assertThat(outcomeRow.path("outcome").path("kind").asText()).isEqualTo("COMPUTATION");
      assertThat(outcomeRow.path("sourceMapSha256").asText())
          .isEqualTo(sha256(CODEC.encodeCanonical(publishedSourceMap).copyToByteArray()));

      List<JsonNode> sourceMapRecords = jsonlRecords(reopened, "ontology-source-map.jsonl");
      assertThat(sourceMapRecords).hasSize(2);
      assertThat(sourceMapRecords.get(0).path("context").path("sourceKey").asText())
          .isEqualTo(localSourceKey);
      assertThat(sourceMapRecords.get(0).path("context").path("manifestSha256").asText())
          .isEqualTo(localManifestSha256);
      assertThat(sourceMapRecords.get(1).path("taskRef").asText()).isEqualTo(affectedTaskRef);
      assertThat(sourceMapRecords.get(1).path("sourceMap")).isEqualTo(publishedSourceMap);
    }

    Invocation queriedTask =
        invokeFreshJvmWithTimeout(
            configFile,
            environment,
            "artifact",
            "--run",
            affectedRun,
            "--key",
            "ONTOLOGY_TASK_RESULT",
            "--task-ref",
            affectedTaskRef,
            "--max-bytes",
            "16000000");
    assertThat(queriedTask.exitCode()).as(queriedTask.errors()).isZero();
    JsonNode queryResult = commandResult(queriedTask);
    assertThat(fieldNames(queryResult))
        .containsExactlyInAnyOrder(
            "schemaVersion",
            "runId",
            "taskRef",
            "kind",
            "status",
            "sourceKey",
            "publication",
            "outcome");
    assertThat(queryResult.path("schemaVersion").asText()).isEqualTo("ontology-task-result-v1");
    assertThat(queryResult.path("runId").asText()).isEqualTo(affectedRun);
    assertThat(queryResult.path("taskRef").asText()).isEqualTo(affectedTaskRef);
    assertThat(queryResult.path("kind").asText()).isEqualTo("COMPUTATION");
    assertThat(queryResult.path("status").asText()).isEqualTo("SUCCEEDED");
    assertThat(queryResult.path("sourceKey").asText()).isEqualTo(localSourceKey);
    assertThat(queryResult.path("publication")).isEqualTo(moduleReferenceJson(checkpoint));
    assertThat(publishedOutcomeJson).isNotNull();
    assertThat(queryResult.path("outcome")).isEqualTo(publishedOutcomeJson);

    Invocation html =
        invokeFreshJvmWithTimeout(
            configFile,
            environment,
            "artifact",
            "--run",
            affectedRun,
            "--key",
            "ONTOLOGY_VIEW_HTML",
            "--max-bytes",
            "16000000");
    assertThat(html.exitCode()).as(html.errors()).isZero();
    assertThat(html.output()).startsWith("<!doctype html>");
    assertThat(requestCount(capture)).isEqualTo(localTransportRequestCount + 1);
  }

  private static ObjectNode historicalClosureDeclaration(Path root, ObjectNode legacy,
      ObjectNode observed, Path configuration, Path store) throws Exception {
    ObjectNode declaration = legacy.deepCopy();
    declaration.remove(List.of("launch", "exit"));
    declaration.put("schemaVersion", "ontology-historical-command-close-evidence")
        .put("storeIdentitySha256", sha256(store.toRealPath().toString().getBytes(StandardCharsets.UTF_8)));
    ObjectNode raw = observed.deepCopy().put("sessionId", "isolated-child-completion")
        .put("status", "failed")
        .put("startedAtMillis", java.time.Instant.parse(observed.path("processStartInstant").asText()).toEpochMilli())
        .put("completedAtMillis", java.time.Instant.parse(observed.path("observedAt").asText()).toEpochMilli());
    Path completed = root.resolve("historical-completion.json"); Files.write(completed, CODEC.encodeCanonical(raw).copyToByteArray());
    ObjectNode completion = declaration.putObject("completion");
    completion.putObject("record").put("path", completed.toRealPath().toString()).put("sha256", sha256(Files.readAllBytes(completed)));
    completion.put("commandPointer", "/arguments").put("sessionPointer", "/sessionId")
        .put("statusPointer", "/status").put("exitCodePointer", "/exitCode")
        .put("startedAtPointer", "/startedAtMillis").put("completedAtPointer", "/completedAtMillis");
    var supporting = declaration.putArray("supportingRecords");
    for (String field : List.of("launch", "exit")) supporting.add(legacy.get(field).deepCopy());
    ObjectNode accepted = declaration.putObject("acceptance");
    for (String field : List.of("runId", "requestSha256", "frozenSha256", "configurationSha256", "stateSha256", "storeIdentitySha256"))
      accepted.set(field, declaration.get(field));
    accepted.put("acceptedBy", "isolated-fixture-operator").put("acceptedAt", java.time.Instant.now().toString())
        .put("approvalReference", "isolated-formal-close-fixture").put("operation", "CLOSE_INTERRUPTED_ONLY")
        .put("commandReview", "ONE_FOREGROUND_EXECUTION").put("singleHostLocalStore", true)
        .put("commandSha256", sha256(CODEC.encodeCanonical(raw.get("arguments")).copyToByteArray()))
        .put("toolSessionId", raw.path("sessionId").asText()).put("exitCode", raw.path("exitCode").asInt())
        .put("status", "failed").put("historicalPid", raw.path("pid").asLong());
    accepted.set("startedAtMillis", raw.get("startedAtMillis")); accepted.set("completedAtMillis", raw.get("completedAtMillis"));
    accepted.set("cliArguments", raw.get("arguments").deepCopy());
    return declaration;
  }

  private enum MixedContinuationCheck {
    NONE,
    READ_ONLY_DISPOSITIONS,
    SAVED_RECOVERY,
    PROTECTED_CLOSE,
    MIXED_BINDINGS,
    MIXED_REFERENCE_BUSINESS_SUPERSESSION,
    SEMANTIC_SAVED_RECOVERY,
    NORMAL_OBSERVATION,
    HISTORICAL_CLOSE,
    OBSERVATION_FAILURE,
    ABRUPT_CLI
  }

  @Test void observationPersistenceFailureStopsBeforeProviderAndStateTransition() throws Exception {
    runScopedDefaultCatalogExecutesActualMixedDependencyStage(
        "observation-write-failure", true, false, false, false, false, true, MixedContinuationCheck.OBSERVATION_FAILURE);
  }

  @Test void abruptChildExitDoesNotInventCommandReturn() throws Exception {
    runScopedDefaultCatalogExecutesActualMixedDependencyStage(
        "abrupt-observed-child", true, false, false, false, false, true, MixedContinuationCheck.ABRUPT_CLI);
  }

  @Test
  void normalCliCreatesItsOwnExecutionObservations() throws Exception {
    runScopedDefaultCatalogExecutesActualMixedDependencyStage(
        "normal-runtime-observation", true, false, false, false, false, true,
        MixedContinuationCheck.NORMAL_OBSERVATION);
  }

  @Test
  void mixedSavedDispositionAuditAuthenticatesComputationAndEmptyBindingWithoutDispatch() throws Exception {
    runScopedDefaultCatalogExecutesActualMixedDependencyStage(
        "mixed-saved-disposition-audit", true, false, false, false, false, false,
        MixedContinuationCheck.READ_ONLY_DISPOSITIONS);
  }

  @Test
  void mixedSavedOnlyRecoveryReusesBoundedAuthenticationAndNeverRestartsProvider() throws Exception {
    runScopedDefaultCatalogExecutesActualMixedDependencyStage(
        "mixed-bounded-saved-recovery", true, false, false, false, false, false,
        MixedContinuationCheck.SAVED_RECOVERY);
  }

  @Test
  void protectedCloseAuthenticatesActualExitedOwnerAndIsIdempotentBeforeSavedRecovery() throws Exception {
    runScopedDefaultCatalogExecutesActualMixedDependencyStage(
        "mixed-protected-close", true, false, false, false, false, false,
        MixedContinuationCheck.PROTECTED_CLOSE);
  }

  @Test
  void historicalCompletedCommandClosesAndReopensWithoutDispatch() throws Exception {
    runScopedDefaultCatalogExecutesActualMixedDependencyStage(
        "historical-protected-close", true, false, false, false, false, false,
        MixedContinuationCheck.HISTORICAL_CLOSE);
  }

  @Test
  void mixedEmptyAndNonemptyBindingSiblingsPublishAndReopenTogether() throws Exception {
    runScopedDefaultCatalogExecutesActualMixedDependencyStage(
        "mixed-empty-nonempty-siblings", true, false, false, false, false, false,
        MixedContinuationCheck.MIXED_BINDINGS);
  }

  @Test
  void finishedMixedCatalogCanServeAsBusinessBindingPriorThroughRuntimeAndExecutor()
      throws Exception {
    runScopedDefaultCatalogExecutesActualMixedDependencyStage(
        "mixed-catalog-business-binding-prior", true, false, false, false, false, false,
        MixedContinuationCheck.MIXED_BINDINGS, true);
  }

  @Test
  void affectedMixedReferenceAndBusinessBindingSupersedeOnlyTheirExactPriorTasks()
      throws Exception {
    runScopedDefaultCatalogExecutesActualMixedDependencyStage(
        "mixed-reference-business-supersession",
        true,
        false,
        false,
        false,
        false,
        false,
        MixedContinuationCheck.MIXED_REFERENCE_BUSINESS_SUPERSESSION);
  }

  @Test
  void semanticSavedRecoveryKeepsItsExistingReaderAndDoesNotEnterLegacyOnlyBranch() throws Exception {
    runScopedDefaultCatalogExecutesActualMixedDependencyStage(
        "semantic-saved-recovery-compatibility", true, false, false, false, false, true,
        MixedContinuationCheck.SEMANTIC_SAVED_RECOVERY);
  }

  @Test
  void scopedDefaultCatalogExecutesActualMixedDependencyStage() throws Exception {
    runScopedDefaultCatalogExecutesActualMixedDependencyStage(
        "scoped-default-catalog-mixed-v4-empty-roots", true);
  }

  @Test
  void semanticMixedCatalogReopensEveryStageAndItsSecondLayerInput() throws Exception {
    runScopedDefaultCatalogExecutesActualMixedDependencyStage(
        "semantic-mixed-catalog", true, false, false, false, false, true);
  }

  @Test
  void scopedConfiguredCatalogExecutesActualMixedDependencyStageFromSingleAndPairRoots()
      throws Exception {
    runScopedDefaultCatalogExecutesActualMixedDependencyStage(
        "scoped-default-catalog-mixed-v4-configured-roots", false);
  }

  @Test
  void scopedDefaultCatalogProtectedCorrectionQueuesFromSavedBuildWithoutProvider()
      throws Exception {
    runScopedDefaultCatalogExecutesActualMixedDependencyStage(
        "scoped-default-catalog-mixed-v4-protected-correction", true, true);
  }

  @Test
  void scopedDefaultCatalogProtectedCorrectionExecutesFromSavedBuild() throws Exception {
    runScopedDefaultCatalogExecutesActualMixedDependencyStage(
        "scoped-default-catalog-mixed-v4-protected-correction-execute", true, true, true);
  }

  @Test
  void scopedAffectedComputationCatalogExecutesOnlyTheIssuedTaskAndReopensSubset()
      throws Exception {
    runScopedDefaultCatalogExecutesActualMixedDependencyStage(
        "scoped-affected-computation-v16", true, false, false, true);
  }

  @Test
  void scopedAffectedMixedCatalogBlocksEmptyGeneralLinkAndExecutesIndependentStages()
      throws Exception {
    runScopedDefaultCatalogExecutesActualMixedDependencyStage(
        "scoped-affected-mixed-empty-general-v16", true, false, false, false, true);
  }

  private void runScopedDefaultCatalogExecutesActualMixedDependencyStage(
      String temporaryDirectoryName, boolean emptyRootControl) throws Exception {
    runScopedDefaultCatalogExecutesActualMixedDependencyStage(
        temporaryDirectoryName, emptyRootControl, false);
  }

  private void runScopedDefaultCatalogExecutesActualMixedDependencyStage(
      String temporaryDirectoryName, boolean emptyRootControl, boolean protectedCorrection)
      throws Exception {
    runScopedDefaultCatalogExecutesActualMixedDependencyStage(
        temporaryDirectoryName, emptyRootControl, protectedCorrection, false);
  }

  private void runScopedDefaultCatalogExecutesActualMixedDependencyStage(
      String temporaryDirectoryName,
      boolean emptyRootControl,
      boolean protectedCorrection,
      boolean executeProtectedCorrection)
      throws Exception {
    runScopedDefaultCatalogExecutesActualMixedDependencyStage(
        temporaryDirectoryName,
        emptyRootControl,
        protectedCorrection,
        executeProtectedCorrection,
        false);
  }

  private void runScopedDefaultCatalogExecutesActualMixedDependencyStage(
      String temporaryDirectoryName,
      boolean emptyRootControl,
      boolean protectedCorrection,
      boolean executeProtectedCorrection,
      boolean executeAffectedComputationOnly)
      throws Exception {
    runScopedDefaultCatalogExecutesActualMixedDependencyStage(
        temporaryDirectoryName,
        emptyRootControl,
        protectedCorrection,
        executeProtectedCorrection,
        executeAffectedComputationOnly,
        false);
  }

  private void runScopedDefaultCatalogExecutesActualMixedDependencyStage(
      String temporaryDirectoryName,
      boolean emptyRootControl,
      boolean protectedCorrection,
      boolean executeProtectedCorrection,
      boolean executeAffectedComputationOnly,
      boolean executeAffectedEmptyGeneralLink)
      throws Exception {
    runScopedDefaultCatalogExecutesActualMixedDependencyStage(
        temporaryDirectoryName, emptyRootControl, protectedCorrection,
        executeProtectedCorrection, executeAffectedComputationOnly,
        executeAffectedEmptyGeneralLink, false);
  }

  private void runScopedDefaultCatalogExecutesActualMixedDependencyStage(
      String temporaryDirectoryName,
      boolean emptyRootControl,
      boolean protectedCorrection,
      boolean executeProtectedCorrection,
      boolean executeAffectedComputationOnly,
      boolean executeAffectedEmptyGeneralLink,
      boolean semantic)
      throws Exception {
    runScopedDefaultCatalogExecutesActualMixedDependencyStage(temporaryDirectoryName,
        emptyRootControl, protectedCorrection, executeProtectedCorrection,
        executeAffectedComputationOnly, executeAffectedEmptyGeneralLink, semantic,
        MixedContinuationCheck.NONE);
  }

  private void runScopedDefaultCatalogExecutesActualMixedDependencyStage(
      String temporaryDirectoryName, boolean emptyRootControl, boolean protectedCorrection,
      boolean executeProtectedCorrection, boolean executeAffectedComputationOnly,
      boolean executeAffectedEmptyGeneralLink, boolean semantic, MixedContinuationCheck continuation)
      throws Exception {
    runScopedDefaultCatalogExecutesActualMixedDependencyStage(
        temporaryDirectoryName,
        emptyRootControl,
        protectedCorrection,
        executeProtectedCorrection,
        executeAffectedComputationOnly,
        executeAffectedEmptyGeneralLink,
        semantic,
        continuation,
        false);
  }

  private void runScopedDefaultCatalogExecutesActualMixedDependencyStage(
      String temporaryDirectoryName,
      boolean emptyRootControl,
      boolean protectedCorrection,
      boolean executeProtectedCorrection,
      boolean executeAffectedComputationOnly,
      boolean executeAffectedEmptyGeneralLink,
      boolean semantic,
      MixedContinuationCheck continuation,
      boolean exerciseMixedPriorBusinessBinding)
      throws Exception {
    StringWriter discoveryOutput = new StringWriter();
    StringWriter discoveryErrors = new StringWriter();
    int discoveryExit =
        org.sourceanalysis.app.adapter.cli.SourceAnalysisCli.executeConfigured(
            new String[] {"capabilities", "--format", "json"},
            new PrintWriter(discoveryOutput),
            new PrintWriter(discoveryErrors));
    assertThat(discoveryExit).isZero();
    assertThat(discoveryErrors.toString()).isEmpty();
    JsonNode discoveredCapabilities = JSON.readTree(discoveryOutput.toString());
    assertThat(discoveredCapabilities.path("schemaVersion").asText())
        .isEqualTo("source-analysis-capabilities-v1");
    assertThat(discoveredCapabilities.path("executableCommands").toString())
        .contains("--prerequisite-run RUN", "ONTOLOGY_TASK_RESULT", "--task-ref REF");

    Path root = temporaryDirectory.resolve(temporaryDirectoryName);
    OntologyConfiguredEntryTest.ConfigFixture fixture =
        (continuation == MixedContinuationCheck.MIXED_BINDINGS
                || continuation == MixedContinuationCheck.MIXED_REFERENCE_BUSINESS_SUPERSESSION)
            ? OntologyConfiguredEntryTest.ConfigFixture.createCompleteWithThreeSharedBackendEntries(root)
            : emptyRootControl
            ? OntologyConfiguredEntryTest.ConfigFixture.createComplete(root)
            : OntologyConfiguredEntryTest.ConfigFixture.createCompleteWithDistinctBackendEntry(
                root);
    if (executeAffectedComputationOnly
        || executeAffectedEmptyGeneralLink
        || exerciseMixedPriorBusinessBinding
        || continuation == MixedContinuationCheck.MIXED_REFERENCE_BUSINESS_SUPERSESSION) {
      ObjectNode config = (ObjectNode) JSON.readTree(Files.readString(fixture.configFile()));
      Path outputPolicy = Path.of(config.path("policies").path("output").asText());
      Files.write(
          outputPolicy, OntologyP09StorageFixture.affectedCatalogV9PolicyRegistryBytes());
      addScopedStep06V4OutputPolicies(fixture.configFile());
    } else {
      addScopedStep06V4OutputPolicies(fixture.configFile());
      addScopedStep07V4OutputPolicies(fixture.configFile());
    }

    Path codexHome = Files.createDirectories(root.resolve("codex-home"));
    Path capture = Files.createDirectories(root.resolve("transport-capture"));
    installActualTransport(fixture, capture);
    FrontendToolchain frontendToolchain = emptyRootControl ? null : installFrontendToolchain(root);
    Path frontendFrameworkHome =
        frontendToolchain == null ? null : frontendToolchain.frameworkHome();
    ObjectNode config = (ObjectNode) JSON.readTree(Files.readString(fixture.configFile()));
    List<String> actualSingleTaskRefs =
        textValues(config.path("ontology").path("selectedSingleTaskRefs"));
    List<String> actualPairTaskRefs =
        textValues(config.path("ontology").path("selectedPairTaskRefs"));
    assertThat(actualSingleTaskRefs).isNotEmpty();
    assertThat(actualPairTaskRefs).isNotEmpty();
    assertThat(actualSingleTaskRefs)
        .containsExactlyElementsOf(actualSingleTaskRefs.stream().sorted().toList());
    assertThat(actualPairTaskRefs)
        .containsExactlyElementsOf(actualPairTaskRefs.stream().sorted().toList());
    assertThat(new TreeSet<>(actualSingleTaskRefs)).hasSize(actualSingleTaskRefs.size());
    assertThat(new TreeSet<>(actualPairTaskRefs)).hasSize(actualPairTaskRefs.size());
    Set<String> actualRootRefSet = new TreeSet<>(actualSingleTaskRefs);
    actualRootRefSet.addAll(actualPairTaskRefs);
    List<String> actualRootRefs = List.copyOf(actualRootRefSet);
    if (emptyRootControl) {
      config.with("ontology").putArray("selectedSingleTaskRefs");
      config.with("ontology").putArray("selectedPairTaskRefs");
    }
    if (semantic) {
      selectSemanticUsePublication(config, root);
    }
    Files.write(fixture.configFile(), CODEC.encodeCanonical(config).copyToByteArray());
    Map<String, String> environment =
        new HashMap<>(
            Map.of("P11_CODEX_HOME", codexHome.toString(), "P11_CAPTURE_FAKE_STDERR", "1"));
    if (!emptyRootControl) {
      environment.put("SOURCE_ANALYSIS_FRONTEND_NODE", resolveWorkingNodeExecutable().toString());
      environment.put(
          "SOURCE_ANALYSIS_ONTOLOGY_FRONTEND_DEPENDENCIES",
          frontendToolchain.locatorDirectory().toString());
    }
    if (protectedCorrection) {
      environment.put(
          "P11_CONFIGURED_FAKE_SOURCE_CONSTRAINED_BUILD_TASK_KEY", "scoped-mixed-entry-build");
    }
    List<String> includedEntries = EntryEvidenceCanonicalStoreContractTest.entryIds(
        emptyRootControl
                && continuation != MixedContinuationCheck.MIXED_BINDINGS
                && continuation != MixedContinuationCheck.MIXED_REFERENCE_BUSINESS_SUPERSESSION
            ? 2
            : 3);
    List<String> scopedEntryArguments =
        new ArrayList<>(
            List.of(
                "--scope",
                "frontend-registered",
                "--include-entry",
                includedEntries.get(0),
                "--include-entry",
                includedEntries.get(1)));
    if (!emptyRootControl
        || continuation == MixedContinuationCheck.MIXED_BINDINGS
        || continuation == MixedContinuationCheck.MIXED_REFERENCE_BUSINESS_SUPERSESSION) {
      scopedEntryArguments.add("--include-entry");
      scopedEntryArguments.add(includedEntries.get(2));
    }
    String maxStarts = "64";

    List<String> localStartArguments =
        new ArrayList<>(List.of("start", "--target", "ontology-single"));
    localStartArguments.addAll(scopedEntryArguments);
    localStartArguments.addAll(List.of("--max-starts", maxStarts));
    Invocation localStart =
        invokeScopedCatalogFreshJvm(
            fixture.configFile(),
            environment,
            frontendFrameworkHome,
            localStartArguments.get(0),
            localStartArguments.subList(1, localStartArguments.size()).toArray(String[]::new));
    assertThat(localStart.exitCode()).as(localStart.errors()).isZero();
    assertThat(localStart.output()).contains("lifecycleState=QUEUED");
    String localRun = runId(localStart);
    Invocation localExecution =
        invokeScopedCatalogFreshJvm(
            fixture.configFile(),
            environment,
            frontendFrameworkHome,
            "execute-step",
            "--target",
            "ontology-single",
            "--run",
            localRun);
    assertThat(localExecution.exitCode()).as(localExecution.errors()).isZero();
    assertThat(localExecution.output()).contains("lifecycleState=FINISHED");

    PersistedAnalysisRunRequest localPersisted = reopenRequest(fixture.configFile(), localRun);
    ObjectNode localFrozen = frozenFor(root.resolve("journal"), localPersisted.request());
    assertThat(localFrozen.path("schemaVersion").asText())
        .isEqualTo(semantic ? "ontology-execution-scoped-use-readings-with-source-validation" : "model-job-execution-config-v38");
    assertThat(localFrozen.path("modelEvidenceProjection").path("ruleVersion").asText())
        .isEqualTo("ontology-model-evidence-projection-v1");
    SelectedSourceBasis selectedSourceBasis = localPersisted.request().selectedSourceBasis();
    ModulePublicationReference localCheckpoint;
    UseTaskManifest localManifest;
    List<String> localOutcomeRefs;
    String localSourceKey;
    String localManifestSha256;
    ObjectNode localCheckpointJson;
    int localTransportRequestCount;
    Object localConfiguration = configuredConfiguration(fixture.configFile());
    Object localOpenedStores = configuredStores(localConfiguration);
    try (AutoCloseable stores = (AutoCloseable) localOpenedStores) {
      RunStoreHandle store = component(localOpenedStores, "store", RunStoreHandle.class);
      AnalysisRunOutput localOutput =
          RunStoreBootstrap.reopenAnalysisRunOutput(store, AnalysisRunId.parse(localRun))
              .orElseThrow();
      localCheckpoint = localOutput.ontologyOutput().singleCheckpoint();
      assertThat(localCheckpoint).isNotNull();
      OntologyUseCheckpoint typedLocal =
          new OntologyCheckpointReader(
                  component(localOpenedStores, "outputModules", CanonicalModuleArtifactStore.class),
                  component(
                      localOpenedStores, "evidenceSteps", CanonicalAnalysisStepArtifactStore.class),
                  null,
                  org.sourceanalysis.app.adapter.cli.OntologyConfiguredRuntime
                      .scopedProjectionVerifier(store, root.resolve("journal")))
              .reopenUses(localCheckpoint, selectedSourceBasis);
      assertThat(typedLocal.verifiedCheckpointReceipt().moduleVersion()).isEqualTo(semantic ? "ontology-use-readings-from-saved-materials" : "v4");
      List<OntologyUsePublishedOutcome> localOutcomes =
          typedLocal.publishedOutcomes().stream()
              .filter(outcome -> outcome.kind() == OntologyUseKind.LOCAL)
              .toList();
      assertThat(localOutcomes)
          .isNotEmpty()
          .allSatisfy(OntologyUseConfiguredRuntimeTest::assertCompleteLocalOutcome);
      localManifest = typedLocal.manifest();
      localOutcomeRefs = localOutcomes.stream().map(OntologyUsePublishedOutcome::taskRef).toList();
      localSourceKey = localManifest.sourceKey();
      localManifestSha256 = localManifest.canonicalSha256();
      localCheckpointJson = moduleReferenceJson(localCheckpoint);
      localTransportRequestCount = requestCount(capture);
      assertThat(localTransportRequestCount).isGreaterThan(0);
    }

    List<String> catalogStartArguments =
        new ArrayList<>(List.of("start", "--target", "ontology-catalog"));
    catalogStartArguments.addAll(scopedEntryArguments);
    catalogStartArguments.addAll(
        List.of("--prerequisite-run", localRun, "--max-starts", maxStarts, "--format", "json"));
    Invocation catalogStart =
        invokeScopedCatalogFreshJvm(
            fixture.configFile(),
            environment,
            frontendFrameworkHome,
            catalogStartArguments.get(0),
            catalogStartArguments.subList(1, catalogStartArguments.size()).toArray(String[]::new));
    assertThat(catalogStart.exitCode()).as(catalogStart.errors()).isZero();
    JsonNode catalogStartResult = commandResult(catalogStart);
    assertThat(catalogStartResult.path("lifecycleState").asText()).isEqualTo("QUEUED");
    assertThat(catalogStartResult.path("stage").asText()).isEqualTo("ONTOLOGY_CATALOG_MIXED");
    String catalogRun = catalogStartResult.path("runId").asText();
    assertThat(catalogRun).isNotEqualTo(localRun);
    assertThat(requestCount(capture)).isEqualTo(localTransportRequestCount);

    PersistedAnalysisRunRequest catalogPersisted = reopenRequest(fixture.configFile(), catalogRun);
    ObjectNode catalogRequest =
        (ObjectNode) JSON.readTree(catalogPersisted.canonicalJson().copyToByteArray());
    ObjectNode catalogFrozen = frozenFor(root.resolve("journal"), catalogPersisted.request());
    JsonNode requestInputs = catalogRequest.path("ontologyInputs");
    JsonNode requestScope = requestInputs.path("scopeSelection");
    assertThat(catalogRequest.path("schemaVersion").asText()).isEqualTo("analysis-run-request-v8");
    assertThat(requestInputs.path("operation").asText()).isEqualTo("CATALOG");
    assertThat(requestInputs.path("firstRoundCheckpoint").isNull()).isTrue();
    assertThat(requestScope.path("readingKind").isNull()).isTrue();
    assertThat(requestScope.path("prerequisiteRuns")).hasSize(1);
    JsonNode prerequisite = requestScope.path("prerequisiteRuns").get(0);
    assertThat(prerequisite.path("runId").asText()).isEqualTo(localRun);
    assertThat(CODEC.encodeCanonical(prerequisite.path("checkpoint")))
        .isEqualTo(CODEC.encodeCanonical(localCheckpointJson));
    assertThat(prerequisite.path("sourceKey").asText()).isEqualTo(localSourceKey);
    assertThat(prerequisite.path("useManifestSha256").asText()).isEqualTo(localManifestSha256);

    assertThat(catalogFrozen.path("schemaVersion").asText())
        .isEqualTo(semantic ? "ontology-execution-scoped-use-readings-with-source-validation" : "model-job-execution-config-v38");
    assertThat(catalogFrozen.path("modelEvidenceProjection").path("ruleVersion").asText())
        .isEqualTo("ontology-model-evidence-projection-v1");
    JsonNode orchestration = catalogFrozen.path("orchestration");
    assertThat(orchestration.path("readingKind").isNull()).isTrue();
    assertThat(orchestration.path("modelProtocol").asText())
        .isEqualTo(
            org.sourceanalysis.app.analysis.interpretation.ontology.ReferenceReadingCapability
                .forOrdinaryReading(
                    org.sourceanalysis.app.analysis.interpretation.ontology.OntologyRequestFactory
                        .DISTINCT_RECORD_ISSUES_VALIDATION)
                .catalogProtocol());
    assertThat(CODEC.encodeCanonical(orchestration.path("prerequisiteRuns")))
        .isEqualTo(CODEC.encodeCanonical(requestScope.path("prerequisiteRuns")));
    assertThat(catalogFrozen.path("upstreamRefs").path("firstRoundCheckpoint").isNull()).isTrue();
    assertThat(
            catalogFrozen
                .path("useExecution")
                .path("executionBinding")
                .path("serviceTier")
                .asText())
        .isEqualTo("default");

    JsonNode localBudget = localFrozen.path("orchestration").path("budget");
    JsonNode catalogBudget = orchestration.path("budget");
    assertThat(catalogBudget.path("maxStarts")).isEqualTo(localBudget.path("maxStarts"));
    assertThat(catalogBudget.path("cohortMaxConcurrency"))
        .isEqualTo(localBudget.path("cohortMaxConcurrency"));
    assertThat(catalogBudget.path("sourceBasisSha256"))
        .isEqualTo(localBudget.path("sourceBasisSha256"));
    assertThat(catalogBudget.path("cohortId")).isEqualTo(localBudget.path("cohortId"));
    List<String> localEntryScope =
        textValues(
            localFrozen.path("orchestration").path("scope").path("receipt").path("entryIds"));
    assertThat(localEntryScope).containsExactlyInAnyOrderElementsOf(includedEntries);
    assertThat(textValues(catalogBudget.path("completeGeneratedEntryIds")))
        .containsExactlyInAnyOrderElementsOf(localEntryScope);
    assertThat(textValues(orchestration.path("scope").path("receipt").path("entryIds")))
        .containsExactlyInAnyOrderElementsOf(localEntryScope);

    List<String> finalTaskRefs = textValues(requestInputs.path("selectedTaskRefs"));
    assertThat(finalTaskRefs).isNotEmpty();
    UseTaskManifest nativeManifest =
        UseTaskManifest.reopen((ObjectNode) catalogFrozen.path("useExecution").path("useManifest"));
    assertThat(nativeManifest.canonicalSha256()).isEqualTo(localManifest.canonicalSha256());
    Set<String> actualSingleExpandedRefs = new TreeSet<>();
    Set<String> actualPairExpandedRefs = new TreeSet<>();
    if (!emptyRootControl) {
      nativeManifest
          .expandSelection(actualSingleTaskRefs, List.of())
          .forEach(task -> actualSingleExpandedRefs.add(task.taskRef()));
      nativeManifest
          .expandSelection(List.of(), actualPairTaskRefs)
          .forEach(task -> actualPairExpandedRefs.add(task.taskRef()));
      JsonNode catalogScope = orchestration.path("scope");
      assertThat(textValues(catalogScope.path("explicitLegacyTaskRefs")))
          .containsExactlyElementsOf(actualRootRefs);

      Set<String> expandedRootRefs = new TreeSet<>(actualSingleExpandedRefs);
      expandedRootRefs.addAll(actualPairExpandedRefs);
      List<String> directTypedTaskRefs =
          textValues(catalogScope.path("receipt").path("directTaskRefs"));
      assertThat(directTypedTaskRefs).isNotEmpty();
      Set<String> expectedFinalRefSet = new TreeSet<>(directTypedTaskRefs);
      expectedFinalRefSet.retainAll(expandedRootRefs);
      assertThat(expectedFinalRefSet)
          .as("the configured root classes must retain direct typed selection")
          .isNotEmpty();
      boolean addedDependency;
      do {
        addedDependency = false;
        for (String taskRef : List.copyOf(expectedFinalRefSet)) {
          for (String dependencyRef : nativeManifest.task(taskRef).dependencyTaskRefs()) {
            addedDependency |= expectedFinalRefSet.add(dependencyRef);
          }
        }
      } while (addedDependency);
      assertThat(finalTaskRefs)
          .as("final CATALOG refs must be direct typed selection plus native closure")
          .containsExactlyElementsOf(List.copyOf(expectedFinalRefSet));
    }
    Set<String> expectedComputationRefs = new TreeSet<>();
    Set<String> expectedReferenceRefs = new TreeSet<>();
    Set<String> expectedBusinessRefs = new TreeSet<>();
    for (String taskRef : finalTaskRefs) {
      UseTaskManifest.Task task = nativeManifest.task(taskRef);
      switch (task.kind()) {
        case COMPUTATION -> expectedComputationRefs.add(taskRef);
        case REFERENCE -> expectedReferenceRefs.add(taskRef);
        case BUSINESS_BINDING -> expectedBusinessRefs.add(taskRef);
        default -> {}
      }
    }
    assertThat(expectedComputationRefs).as("selected independent C tasks").isNotEmpty();
    assertThat(expectedReferenceRefs).as("selected R tasks").isNotEmpty();
    assertThat(expectedBusinessRefs).as("selected B tasks").isNotEmpty();
    String mixedNonemptyReference =
        (continuation == MixedContinuationCheck.MIXED_BINDINGS
                || continuation == MixedContinuationCheck.MIXED_REFERENCE_BUSINESS_SUPERSESSION)
        ? expectedReferenceRefs.stream().filter(ref -> "GENERAL_LINK".equals(
            nativeManifest.task(ref).recipeMetadata().path("kindVariant").asText())).findFirst().orElseThrow()
        : null;
    if (mixedNonemptyReference != null) {
      environment.put("P11_CONFIGURED_FAKE_R2_GENERAL_LINK_BINDING_TASK_REF", mixedNonemptyReference);
      environment.put(R3_GENERAL_LINK_BINDING_TASK_ENV, mixedNonemptyReference);
    }
    Set<String> emptyBusinessRefs = expectedBusinessRefs.stream()
        .filter(ref -> "GENERAL_LINK".equals(nativeManifest.task(ref).recipeMetadata().path("kindVariant").asText()))
        .filter(ref -> mixedNonemptyReference == null
            || !nativeManifest.task(ref).dependencyTaskRefs().contains(mixedNonemptyReference))
        .collect(java.util.stream.Collectors.toCollection(TreeSet::new));
    Set<String> expectedSentBusinessRefs = new TreeSet<>(expectedBusinessRefs);
    expectedSentBusinessRefs.removeAll(emptyBusinessRefs);
    assertThat(emptyBusinessRefs).as("the fixture includes genuine empty GENERAL_LINK selections").isNotEmpty();
    if (continuation == MixedContinuationCheck.MIXED_BINDINGS
        || continuation == MixedContinuationCheck.MIXED_REFERENCE_BUSINESS_SUPERSESSION)
      assertThat(expectedSentBusinessRefs).as("a genuine nonempty sibling in the very same formal batch").isNotEmpty();
    Set<String> expectedStageRefs = new TreeSet<>();
    expectedStageRefs.addAll(expectedComputationRefs);
    expectedStageRefs.addAll(expectedReferenceRefs);
    expectedStageRefs.addAll(expectedBusinessRefs);
    Set<String> selectedNonLocalStageRefs = new TreeSet<>();
    for (String taskRef : finalTaskRefs) {
      if (nativeManifest.task(taskRef).kind() != OntologyUseKind.LOCAL) {
        selectedNonLocalStageRefs.add(taskRef);
      }
    }
    if (!emptyRootControl) {
      assertThat(expectedStageRefs)
          .as("C/R/B stage must equal the selected nonLOCAL final task set")
          .containsExactlyElementsOf(selectedNonLocalStageRefs);
    }
    Set<String> singleExclusiveNonLocalRefs = new TreeSet<>(actualSingleExpandedRefs);
    singleExclusiveNonLocalRefs.removeAll(actualPairExpandedRefs);
    singleExclusiveNonLocalRefs.retainAll(expectedStageRefs);
    singleExclusiveNonLocalRefs.removeIf(
        taskRef -> nativeManifest.task(taskRef).kind() == OntologyUseKind.LOCAL);
    Set<String> pairExclusiveNonLocalRefs = new TreeSet<>(actualPairExpandedRefs);
    pairExclusiveNonLocalRefs.removeAll(actualSingleExpandedRefs);
    pairExclusiveNonLocalRefs.retainAll(expectedStageRefs);
    pairExclusiveNonLocalRefs.removeIf(
        taskRef -> nativeManifest.task(taskRef).kind() == OntologyUseKind.LOCAL);
    if (!emptyRootControl) {
      assertThat(singleExclusiveNonLocalRefs)
          .as("actual single roots must contribute an exclusive nonLOCAL stage task")
          .isNotEmpty();
      assertThat(pairExclusiveNonLocalRefs)
          .as("actual pair roots must contribute an exclusive nonLOCAL stage task")
          .isNotEmpty();
    }
    Set<String> blockedReferenceRefs = new TreeSet<>();
    JsonNode nativeManifestJson = catalogFrozen.path("useExecution").path("useManifest");
    for (JsonNode taskJson : nativeManifestJson.path("tasks")) {
      String taskRef = taskJson.path("taskRef").asText();
      JsonNode recipe = taskJson.path("recipe");
      if (!singleExclusiveNonLocalRefs.contains(taskRef)
          || !"REFERENCE".equals(taskJson.path("kind").asText())
          || !"SOURCE_SELECTION".equals(recipe.path("kindVariant").asText())
          || !recipe.path("candidates").isArray()
          || recipe.path("candidates").size() != 0) {
        continue;
      }
      blockedReferenceRefs.add(taskRef);
    }
    if (emptyRootControl) {
      assertThat(blockedReferenceRefs).isEmpty();
    } else {
      assertThat(blockedReferenceRefs)
          .as("single-exclusive SOURCE_SELECTION reference with no frozen literal candidate")
          .hasSize(1);
      assertThat(singleExclusiveNonLocalRefs).containsAll(blockedReferenceRefs);
      assertThat(expectedStageRefs).containsAll(blockedReferenceRefs);
    }
    assertThat(textValues(catalogFrozen.path("selectedScope").path("taskRefs")))
        .containsExactlyInAnyOrderElementsOf(finalTaskRefs);

    if (executeAffectedEmptyGeneralLink) {
      executeAffectedMixedCatalogWithEmptyGeneralLinkAndReopen(
          root,
          fixture.configFile(),
          environment,
          frontendFrameworkHome,
          capture,
          localRun,
          localOutcomeRefs,
          localTransportRequestCount,
          scopedEntryArguments,
          maxStarts,
          catalogRun,
          catalogPersisted,
          catalogRequest,
          catalogFrozen,
          finalTaskRefs,
          expectedStageRefs,
          expectedComputationRefs,
          expectedReferenceRefs,
          expectedBusinessRefs,
          nativeManifest,
          localSourceKey,
          localManifestSha256);
      return;
    }

    if (executeAffectedComputationOnly) {
      executeAffectedComputationCatalogAndReopen(
          root,
          fixture.configFile(),
          environment,
          frontendFrameworkHome,
          capture,
          localRun,
          localOutcomeRefs,
          localTransportRequestCount,
          scopedEntryArguments,
          maxStarts,
          catalogRun,
          catalogPersisted,
          catalogRequest,
          catalogFrozen,
          finalTaskRefs,
          nativeManifest,
          localSourceKey,
          localManifestSha256);
      return;
    }

    String queuedTaskRef = expectedBusinessRefs.iterator().next();
    Invocation queuedTaskResult =
        invokeScopedCatalogFreshJvm(
            fixture.configFile(),
            environment,
            frontendFrameworkHome,
            "artifact",
            "--run",
            catalogRun,
            "--key",
            "ONTOLOGY_TASK_RESULT",
            "--task-ref",
            queuedTaskRef,
            "--max-bytes",
            "16000000");
    assertThat(queuedTaskResult.exitCode()).as(queuedTaskResult.errors()).isZero();
    JsonNode queuedAvailability = commandResult(queuedTaskResult);
    assertThat(queuedAvailability.path("schemaVersion").asText())
        .isEqualTo("ontology-task-availability-v1");
    assertThat(queuedAvailability.path("runId").asText()).isEqualTo(catalogRun);
    assertThat(queuedAvailability.path("taskRef").asText()).isEqualTo(queuedTaskRef);
    assertThat(queuedAvailability.path("runLifecycleState").asText()).isEqualTo("QUEUED");
    assertThat(queuedAvailability.path("resultAvailability").asText())
        .isEqualTo("NO_PUBLISHED_RESULT");
    assertThat(queuedAvailability.path("stageMembership").asText()).isEqualTo("UNVERIFIED");
    assertThat(queuedAvailability.path("publication").isNull()).isTrue();
    assertThat(queuedAvailability.path("outcome").isNull()).isTrue();
    assertThat(requestCount(capture)).isEqualTo(localTransportRequestCount);

    Path publicationBlocker = null;
    if (continuation == MixedContinuationCheck.OBSERVATION_FAILURE) {
      Path phase = root.resolve("journal/model-jobs").resolve(catalogRun.substring("analysis-run:".length()))
          .resolve("ontology-run-observation");
      Files.createDirectories(phase.getParent()); Files.writeString(phase, "isolated observation write obstruction");
    }
    if (continuation == MixedContinuationCheck.ABRUPT_CLI) environment.put("P11_TEST_TERMINATE_AFTER_ENTRY", "true");
    if ((continuation == MixedContinuationCheck.SAVED_RECOVERY || (continuation == MixedContinuationCheck.PROTECTED_CLOSE || continuation == MixedContinuationCheck.HISTORICAL_CLOSE)
        || continuation == MixedContinuationCheck.SEMANTIC_SAVED_RECOVERY)) {
      ObjectNode fixtureConfig = (ObjectNode) JSON.readTree(Files.readString(fixture.configFile()));
      publicationBlocker = Path.of(fixtureConfig.path("paths").path("runStore").asText())
          .resolve("runs").resolve(catalogRun.replace(":", "--"))
          .resolve("steps/07-repository-knowledge/modules/06-ontology-catalog-publisher");
      Files.createDirectories(publicationBlocker.getParent());
      Files.writeString(publicationBlocker, "isolated publication failure after saved answers");
    }

    Invocation catalogExecution =
        invokeScopedCatalogFreshJvm(
            fixture.configFile(),
            environment,
            frontendFrameworkHome,
            "execute-step",
            "--target",
            "ontology-catalog",
            "--run",
            catalogRun,
            "--format",
            "json");
    if (continuation == MixedContinuationCheck.OBSERVATION_FAILURE) {
      assertThat(catalogExecution.exitCode()).isEqualTo(2);
      assertThat(catalogExecution.errors()).contains("EXECUTION_OBSERVATION_UNAVAILABLE");
      assertThat(requestCount(capture)).isEqualTo(localTransportRequestCount);
      try (AutoCloseable owner = (AutoCloseable) configuredStores(configuredConfiguration(fixture.configFile()))) {
        assertThat(RunStoreBootstrap.reopenAnalysisRun(component(owner, "store", RunStoreHandle.class),
            AnalysisRunId.parse(catalogRun)).lifecycleState().name()).isEqualTo("QUEUED");
      }
      return;
    }
    if (continuation == MixedContinuationCheck.ABRUPT_CLI) {
      assertThat(catalogExecution.exitCode()).isNotZero();
      Path phase = root.resolve("journal/model-jobs").resolve(catalogRun.substring("analysis-run:".length()))
          .resolve("ontology-run-observation");
      var events = new java.util.ArrayList<String>();
      try (var files = Files.walk(phase)) {
        for (Path file : files.filter(value -> value.getFileName().toString().equals("reviewed-result.json")).toList())
          events.add(JSON.readTree(Files.readAllBytes(file)).path("event").asText());
      }
      assertThat(events).containsExactlyInAnyOrder("LAUNCH_OBSERVED", "EXECUTION_ENTERED");
      return;
    }
    if (continuation == MixedContinuationCheck.NORMAL_OBSERVATION) {
      assertThat(catalogExecution.exitCode()).as(catalogExecution.errors()).isZero();
      ObjectNode wire = (ObjectNode) JSON.readTree(Files.readString(fixture.configFile()));
      Path observationDirectory = Path.of(wire.path("paths").path("journalDirectory").asText())
          .resolve("model-jobs").resolve(catalogRun.substring("analysis-run:".length()))
          .resolve("ontology-run-observation");
      assertThat(observationDirectory).isDirectory();
      var events = new java.util.LinkedHashMap<String, JsonNode>();
      try (var files = Files.walk(observationDirectory)) {
        for (Path file : files.filter(value -> value.getFileName().toString().equals("reviewed-result.json")).toList()) {
          JsonNode event = JSON.readTree(Files.readAllBytes(file));
          assertThat(event.path("runId").asText()).isEqualTo(catalogRun);
          assertThat(event.path("pid").asLong()).isEqualTo(catalogExecution.ownerObservation().path("pid").asLong());
          assertThat(event.path("configurationSha256").asText()).isEqualTo(sha256(Files.readAllBytes(fixture.configFile())));
          assertThat(event.has("manifest")).isFalse();
          assertThat(events.put(event.path("event").asText(), event)).isNull();
        }
      }
      assertThat(events.keySet()).containsExactlyInAnyOrder("LAUNCH_OBSERVED", "EXECUTION_ENTERED", "COMMAND_RETURNED");
      assertThat(events.get("EXECUTION_ENTERED").path("beforeLifecycleState").asText()).isEqualTo("QUEUED");
      assertThat(events.get("EXECUTION_ENTERED").path("afterLifecycleState").asText()).isEqualTo("RUNNING");
      assertThat(events.get("COMMAND_RETURNED").path("osExitObserved").asBoolean(true)).isFalse();
      int requestsBeforeQuery = requestCount(capture);
      String observationRef = commandResult(catalogExecution).path("executionObservationRef").asText();
      assertThat(observationRef).startsWith("ontology-run-observation:");
      Invocation observed = invokeScopedCatalogFreshJvm(fixture.configFile(), environment, frontendFrameworkHome,
          "inspect", "--run", catalogRun, "--observation-ref", observationRef, "--format", "json");
      assertThat(observed.exitCode()).as(observed.errors()).isZero();
      assertThat(commandResult(observed).path("commandReturned").asBoolean()).isTrue();
      assertThat(commandResult(observed).path("osExitObserved").asBoolean(true)).isFalse();
      Invocation query = invokeScopedCatalogFreshJvm(fixture.configFile(), environment, frontendFrameworkHome,
          "inspect", "--run", catalogRun, "--format", "json");
      assertThat(query.exitCode()).as(query.errors()).isZero();
      assertThat(requestCount(capture)).isEqualTo(requestsBeforeQuery);
      try (var files = Files.walk(observationDirectory)) {
        assertThat(files.filter(value -> value.getFileName().toString().equals("reviewed-result.json")).count()).isEqualTo(3);
      }
      Invocation rejected = invokeScopedCatalogFreshJvm(fixture.configFile(), environment, frontendFrameworkHome,
          "execute-step", "--target", "ontology-catalog", "--run", catalogRun, "--format", "json");
      assertThat(rejected.exitCode()).isEqualTo(2);
      String rejectedObservation = commandResult(rejected).path("executionObservationRef").asText();
      assertThat(rejectedObservation).as("controlled failures must expose their exact safe receipt").startsWith("ontology-run-observation:");
      assertThat(rejected.output()).doesNotContain("privateCause", fixture.configFile().toString());
      Invocation rejectedQuery = invokeScopedCatalogFreshJvm(fixture.configFile(), environment, frontendFrameworkHome,
          "inspect", "--run", catalogRun, "--observation-ref", rejectedObservation, "--format", "json");
      assertThat(rejectedQuery.exitCode()).as(rejectedQuery.errors()).isZero();
      assertThat(commandResult(rejectedQuery).path("executionEntered").asBoolean(true)).isFalse();
      assertThat(commandResult(rejectedQuery).path("commandReturnCode").asInt()).isEqualTo(2);
      assertThat(rejectedQuery.output()).doesNotContain("privateCause", fixture.configFile().toString());
      assertThat(requestCount(capture)).isEqualTo(requestsBeforeQuery);
      try (var files = Files.walk(observationDirectory)) {
        var records = files.filter(value -> value.getFileName().toString().equals("reviewed-result.json")).toList();
        long enteredCount = 0;
        for (Path file : records) if ("EXECUTION_ENTERED".equals(JSON.readTree(Files.readAllBytes(file)).path("event").asText())) enteredCount++;
        assertThat(enteredCount).as("rejected new LAUNCH cannot replace the original owner").isEqualTo(1);
        assertThat(records).hasSize(5);
      }
    }
    if ((continuation == MixedContinuationCheck.SAVED_RECOVERY || (continuation == MixedContinuationCheck.PROTECTED_CLOSE || continuation == MixedContinuationCheck.HISTORICAL_CLOSE)
        || continuation == MixedContinuationCheck.SEMANTIC_SAVED_RECOVERY)) {
      assertThat(catalogExecution.exitCode()).as("isolated publisher refusal").isEqualTo(2);
      int startsAfterFailure = requestCount(capture);
      assertThat(startsAfterFailure - localTransportRequestCount)
          .isEqualTo(expectedStageRefs.size() - blockedReferenceRefs.size() - emptyBusinessRefs.size());
      Files.delete(publicationBlocker);
      if (continuation == MixedContinuationCheck.PROTECTED_CLOSE || continuation == MixedContinuationCheck.HISTORICAL_CLOSE) {
        // Only the isolated fixture's failed execution is made pending. Historical production is untouched.
        Object ownerStores = configuredStores(configuredConfiguration(fixture.configFile()));
        try (AutoCloseable ownerResources = (AutoCloseable) ownerStores) {
          RunStoreBootstrap.transitionAnalysisRun(component(ownerStores, "store", RunStoreHandle.class), AnalysisRunId.parse(catalogRun),
              org.sourceanalysis.app.runtime.AnalysisRunLifecycleState.FAILED,
              org.sourceanalysis.app.runtime.AnalysisRunLifecycleState.RUNNING);
        }
        Invocation audit = invokeScopedCatalogFreshJvm(fixture.configFile(), environment, frontendFrameworkHome,
            "inspect", "--run", catalogRun, "--format", "json", "--preparation-audit", "true",
            "--audit-task-ref", expectedComputationRefs.iterator().next());
        assertThat(audit.exitCode()).as(audit.errors()).isZero();
        String auditRef = commandResult(audit).path("auditRef").asText();
        ObjectNode configWire = (ObjectNode) JSON.readTree(Files.readString(fixture.configFile()));
        Path stateFile = Path.of(configWire.path("paths").path("runStore").asText())
            .resolve("analysis-runs").resolve(catalogRun).resolve("run-state.json");
        String before = sha256(Files.readAllBytes(stateFile));
        ObjectNode observed = catalogExecution.ownerObservation();
        assertThat(observed).as("real child JVM launch and exit observation").isNotNull();
        ObjectNode launch = observed.deepCopy();
        launch.remove(List.of("exitCode", "observedAt"));
        launch.put("schemaVersion", "ontology-cli-execution-observation").put("runId", catalogRun)
            .put("requestSha256", sha256(catalogPersisted.canonicalJson().copyToByteArray()))
            .put("frozenSha256", catalogPersisted.request().ontologyInputs().modelExecutionConfigurationRef().sha256().value())
            .put("configurationSha256", sha256(Files.readAllBytes(fixture.configFile())));
        Path launchFile = root.resolve("original-cli-launch.json");
        Files.write(launchFile, CODEC.encodeCanonical(launch).copyToByteArray());
        ObjectNode exit = JSON.createObjectNode().put("schemaVersion", "ontology-cli-exit-observation")
            .put("runId", catalogRun).put("host", launch.path("host").asText())
            .put("pid", launch.path("pid").asLong()).put("processStartInstant", launch.path("processStartInstant").asText())
            .put("exitCode", observed.path("exitCode").asInt()).put("observedAt", observed.path("observedAt").asText())
            .put("launchSha256", sha256(Files.readAllBytes(launchFile)));
        Path exitFile = root.resolve("original-cli-exit.json");
        Files.write(exitFile, CODEC.encodeCanonical(exit).copyToByteArray());
        ObjectNode declaration = JSON.createObjectNode().put("schemaVersion", "ontology-interrupted-run-closure-evidence")
            .put("runId", catalogRun).put("requestSha256", launch.path("requestSha256").asText())
            .put("frozenSha256", launch.path("frozenSha256").asText())
            .put("configurationSha256", launch.path("configurationSha256").asText()).put("stateSha256", before);
        declaration.putObject("launch").put("path", launchFile.toRealPath().toString()).put("sha256", sha256(Files.readAllBytes(launchFile)));
        declaration.putObject("exit").put("path", exitFile.toRealPath().toString()).put("sha256", sha256(Files.readAllBytes(exitFile)));
        if (continuation == MixedContinuationCheck.HISTORICAL_CLOSE) {
          declaration = historicalClosureDeclaration(root, declaration, observed,
              fixture.configFile(), Path.of(configWire.path("paths").path("runStore").asText()));
        }
        Path declarationFile = root.resolve("closure-evidence.json");
        Files.write(declarationFile, CODEC.encodeCanonical(declaration).copyToByteArray());
        String[] closeOptions = {"--target", "ontology-catalog", "--run", catalogRun, "--format", "json",
            "--close-interrupted", "true", "--preparation-audit-ref", auditRef,
            "--expected-state-sha256", before, "--closure-evidence", declarationFile.toRealPath().toString()};
        // This bounded two-JVM competition is the plan's explicit concurrency test; other heavy checks stay serial.
        var competitors = java.util.concurrent.Executors.newFixedThreadPool(2);
        Invocation closed;
        try {
          java.util.concurrent.Callable<Invocation> call = () -> invokeScopedCatalogFreshJvm(fixture.configFile(),
              environment, frontendFrameworkHome, "execute-step", closeOptions);
          var firstClose = competitors.submit(call); var secondClose = competitors.submit(call);
          Invocation firstResult = firstClose.get(120, java.util.concurrent.TimeUnit.SECONDS);
          Invocation secondResult = secondClose.get(120, java.util.concurrent.TimeUnit.SECONDS);
          var successful = List.of(firstResult, secondResult).stream().filter(value -> value.exitCode() == 0).toList();
          assertThat(successful).isNotEmpty();
          assertThat(successful.stream().filter(value -> {
            try { return !commandResult(value).path("idempotent").asBoolean(); }
            catch (Exception bad) { throw new AssertionError(bad); }
          }).count()).isEqualTo(1);
          for (Invocation contender : List.of(firstResult, secondResult)) if (contender.exitCode() != 0)
            assertThat(commandResult(contender).path("code").asText()).isEqualTo("ONTOLOGY_RUN_OPERATION_BUSY");
          closed = successful.get(0);
        } finally { competitors.shutdownNow(); }
        assertThat(closed.exitCode()).as(closed.errors()).isZero();
        JsonNode closedWire = commandResult(closed);
        assertThat(closedWire.path("lifecycleState").asText()).isEqualTo("FAILED");
        assertThat(closedWire.path("businessPublicationCreated").asBoolean(true)).isFalse();
        byte[] closedState = Files.readAllBytes(stateFile);
        Invocation closeQuery = invokeScopedCatalogFreshJvm(fixture.configFile(), environment, frontendFrameworkHome,
            "inspect", "--run", catalogRun, "--closure-ref", closedWire.path("closureRef").asText(), "--format", "json");
        assertThat(closeQuery.exitCode()).as(closeQuery.errors()).isZero();
        assertThat(commandResult(closeQuery).path("currentLifecycleState").asText()).isEqualTo("FAILED");
        assertThat(commandResult(closeQuery).path("resultAvailable").asBoolean()).isTrue();
        assertThat(Files.readAllBytes(stateFile)).isEqualTo(closedState);
        Invocation repeated = invokeScopedCatalogFreshJvm(fixture.configFile(), environment, frontendFrameworkHome,
            "execute-step", closeOptions);
        assertThat(repeated.exitCode()).as(repeated.errors() + "\n" + repeated.output()).isZero();
        assertThat(commandResult(repeated).path("idempotent").asBoolean()).isTrue();
        assertThat(Files.readAllBytes(stateFile)).isEqualTo(closedState);
        String closeKey = closedWire.path("closureRef").asText().substring("ontology-interrupted-close:".length());
        Path resultFile = root.resolve("journal/model-jobs").resolve(catalogRun.substring("analysis-run:".length()))
            .resolve("ontology-interrupted-close").resolve(closeKey).resolve("reviewed-result.json");
        byte[] savedResult = Files.readAllBytes(resultFile);
        Files.delete(resultFile); // isolated crash window: transition happened but result receipt is absent
        Invocation uncertain = invokeScopedCatalogFreshJvm(fixture.configFile(), environment, frontendFrameworkHome,
            "execute-step", closeOptions);
        assertThat(uncertain.exitCode()).isEqualTo(2);
        assertThat(commandResult(uncertain).path("code").asText()).isEqualTo("CLOSURE_RESULT_UNCERTAIN");
        assertThat(resultFile).doesNotExist();
        assertThat(Files.readAllBytes(stateFile)).isEqualTo(closedState);
        Files.write(resultFile, savedResult, java.nio.file.StandardOpenOption.CREATE_NEW);
        assertThat(requestCount(capture)).isEqualTo(startsAfterFailure);
      }
      catalogExecution = invokeScopedCatalogFreshJvm(fixture.configFile(), environment,
          frontendFrameworkHome, "execute-step", "--target", "ontology-catalog", "--run", catalogRun,
          "--saved-outcomes-only", "true", "--format", "json");
      assertThat(requestCount(capture)).as("saved-only creates no new Provider call").isEqualTo(startsAfterFailure);
      Path authPhase = root.resolve("journal/model-jobs")
          .resolve(catalogRun.substring("analysis-run:".length()))
          .resolve("ontology-saved-source-authentication");
      if (continuation == MixedContinuationCheck.SEMANTIC_SAVED_RECOVERY) {
        assertThat(authPhase).as("keep the existing supported semantic recovery route").doesNotExist();
      } else {
      assertThat(authPhase).as("actual bounded authentication receipt, not generic frozen parse").isDirectory();
      try (var files = Files.walk(authPhase)) {
        var decisions = files.filter(file -> file.getFileName().toString().equals("decision-result.json")).toList();
        assertThat(decisions).hasSize(1);
        JsonNode proof = JSON.readTree(Files.readString(decisions.get(0)));
        assertThat(proof.path("authenticationPath").asText()).isEqualTo("BOUNDED_ORIGINAL_FROZEN");
        assertThat(proof.path("frozenSha256").asText())
            .isEqualTo(catalogPersisted.request().ontologyInputs().modelExecutionConfigurationRef().sha256().value());
      }
      }
    }
    assertThat(catalogExecution.exitCode()).as(catalogExecution.errors()).isZero();
    JsonNode catalogExecutionResult = commandResult(catalogExecution);
    assertThat(catalogExecutionResult.path("lifecycleState").asText()).isEqualTo("FINISHED");
    assertThat(catalogExecutionResult.path("stage").asText()).isEqualTo("ONTOLOGY_CATALOG_MIXED");

    if (continuation == MixedContinuationCheck.READ_ONLY_DISPOSITIONS) {
      List<String> audited = new ArrayList<>();
      audited.add(expectedComputationRefs.iterator().next());
      audited.add(emptyBusinessRefs.iterator().next());
      var auditOptions = new ArrayList<>(List.of("--run", catalogRun, "--format", "json", "--preparation-audit", "true"));
      audited.forEach(ref -> auditOptions.addAll(List.of("--audit-task-ref", ref)));
      int beforeAudit = requestCount(capture);
      Invocation audit = invokeScopedCatalogFreshJvm(fixture.configFile(), environment,
          frontendFrameworkHome, "inspect", auditOptions.toArray(String[]::new));
      assertThat(audit.exitCode()).as(audit.errors()).isZero();
      JsonNode auditResult = commandResult(audit);
      assertThat(auditResult.path("complete").asBoolean()).isTrue();
      assertThat(auditResult.path("tasks")).hasSize(2);
      assertThat(auditResult.path("continuationBudget").path("executionAuthorizedStarts").asInt(-1)).isZero();
      assertThat(auditResult.path("continuationBudget").path("remainingSharedStarts").asInt(-1)).isGreaterThanOrEqualTo(0);
      JsonNode budget = auditResult.path("continuationBudget");
      assertThat(budget.path("scopeFullyCovered").asBoolean())
          .isEqualTo(budget.path("currentPreparedTaskCount").asInt() == budget.path("currentStageTaskCount").asInt());
      assertThat(budget.path("independentReviewPool").path("notPreparedByThisAudit").asBoolean()).isTrue();
      for (JsonNode task : auditResult.path("tasks")) {
        assertThat(audited).contains(task.path("taskRef").asText());
        assertThat(task.path("disposition").asText()).isIn("READY_SAVED_TERMINAL", "BLOCKED_SOURCE_OR_DEPENDENCY");
      }
      assertThat(requestCount(capture)).isEqualTo(beforeAudit);
      return;
    }

    int totalTransportRequestCount = requestCount(capture);
    assertThat(totalTransportRequestCount - localTransportRequestCount)
        .isEqualTo(expectedStageRefs.size() - blockedReferenceRefs.size() - emptyBusinessRefs.size());
    for (String emptyRef : emptyBusinessRefs) {
      Path privateJob = root.resolve("journal/model-jobs").resolve(catalogRun.substring("analysis-run:".length()))
          .resolve("ontology-entry-pair").resolve(sha256(emptyRef.getBytes(StandardCharsets.UTF_8)));
      assertThat(privateJob).doesNotExist();
    }
    Set<String> sentComputationRefs = new TreeSet<>();
    Set<String> sentReferenceRefs = new TreeSet<>();
    Set<String> sentBusinessRefs = new TreeSet<>();
    Set<String> expectedSentReferenceRefs = new TreeSet<>(expectedReferenceRefs);
    expectedSentReferenceRefs.removeAll(blockedReferenceRefs);
    for (int index = localTransportRequestCount + 1; index <= totalTransportRequestCount; index++) {
      List<String> arguments =
          Files.readAllLines(capture.resolve("exec-" + index + ".args"), StandardCharsets.UTF_8);
      int normalTierIndex = arguments.indexOf("service_tier=\"default\"");
      int disableFastModeIndex = arguments.indexOf("--disable");
      assertThat(normalTierIndex).isGreaterThan(arguments.indexOf("exec"));
      assertThat(arguments.get(normalTierIndex - 1)).isEqualTo("--config");
      assertThat(arguments.stream().filter("service_tier=\"default\""::equals).count())
          .isEqualTo(1);
      assertThat(arguments).doesNotContain("service_tier=\"fast\"", "--enable");
      assertThat(disableFastModeIndex).isGreaterThan(normalTierIndex);
      assertThat(arguments.get(disableFastModeIndex + 1)).isEqualTo("fast_mode");
      assertThat(arguments.stream().filter("fast_mode"::equals).count()).isEqualTo(1);
      JsonNode input =
          structuredInput(
              Files.readString(
                  capture.resolve("exec-" + index + ".prompt"), StandardCharsets.UTF_8));
      assertThat(input.path("schemaVersion").asText()).isEqualTo("ontology-use-input-v2");
      JsonNode inputTask = input.path("task");
      String kindName = inputTask.path("kind").asText();
      String taskRef = inputTask.path("taskRef").asText();
      UseTaskManifest.Task nativeTask = nativeManifest.task(taskRef);
      assertThat(taskRef).isEqualTo(nativeTask.taskRef());
      Set<String> actualDependencyRefs = new TreeSet<>();
      for (JsonNode snapshot : input.path("taskPrerequisites")) {
        assertThat(actualDependencyRefs.add(snapshot.path("taskRef").asText()))
            .as("duplicate mixed task prerequisite for " + taskRef)
            .isTrue();
      }
      assertThat(actualDependencyRefs)
          .as("only native dependency snapshots may be sent for " + taskRef)
          .containsExactlyInAnyOrderElementsOf(nativeTask.dependencyTaskRefs());
      if ("COMPUTATION".equals(kindName)) {
        assertThat(expectedComputationRefs).contains(taskRef);
        sentComputationRefs.add(taskRef);
        assertThat(nativeTask.dependencyTaskRefs()).isEmpty();
      } else if ("REFERENCE".equals(kindName)) {
        assertThat(expectedReferenceRefs).contains(taskRef);
        assertThat(blockedReferenceRefs).doesNotContain(taskRef);
        sentReferenceRefs.add(taskRef);
        assertThat(nativeTask.dependencyTaskRefs()).isNotEmpty();
      } else if ("BUSINESS_BINDING".equals(kindName)) {
        assertThat(expectedBusinessRefs).contains(taskRef);
        sentBusinessRefs.add(taskRef);
        assertThat(nativeTask.dependencyTaskRefs()).isNotEmpty();
        assertThat(actualDependencyRefs)
            .as("B snapshots must equal native dependencyTaskRefs for " + taskRef)
            .containsExactlyInAnyOrderElementsOf(nativeTask.dependencyTaskRefs());
      } else {
        throw new AssertionError("unexpected mixed catalog transport kind: " + kindName);
      }
      JsonNode schema =
          JSON.readTree(
              Files.readString(
                  capture.resolve("exec-" + index + ".schema"), StandardCharsets.UTF_8));
      String expectedSchema =
          "COMPUTATION".equals(kindName)
              ? "urn:sourceanalysis:ontology-computation-response-v1"
              : "REFERENCE".equals(kindName)
                  ? org.sourceanalysis.app.analysis.interpretation.ontology.ReferenceReadingCapability
                      .forOrdinaryReading(
                          org.sourceanalysis.app.analysis.interpretation.ontology.OntologyRequestFactory
                              .DISTINCT_RECORD_ISSUES_VALIDATION)
                      .referenceProtocol()
                  : "urn:sourceanalysis:ontology-business-binding-response-v2";
      assertThat(schema.path("$id").asText()).isEqualTo(expectedSchema);
      assertThat(schema.path("properties").path("taskRef").path("const").asText())
          .isEqualTo(taskRef);
      assertThat(schema.path("properties").path("kind").path("const").asText()).isEqualTo(kindName);
    }
    assertThat(sentComputationRefs).containsExactlyInAnyOrderElementsOf(expectedComputationRefs);
    assertThat(sentReferenceRefs).containsExactlyInAnyOrderElementsOf(expectedSentReferenceRefs);
    assertThat(sentBusinessRefs).containsExactlyInAnyOrderElementsOf(expectedSentBusinessRefs);

    PersistedAnalysisRunRequest finishedCatalog = reopenRequest(fixture.configFile(), catalogRun);
    Object catalogConfiguration = configuredConfiguration(fixture.configFile());
    Object catalogOpenedStores = configuredStores(catalogConfiguration);
    try (AutoCloseable stores = (AutoCloseable) catalogOpenedStores) {
      RunStoreHandle store = component(catalogOpenedStores, "store", RunStoreHandle.class);
      AnalysisRunOutput catalogOutput =
          RunStoreBootstrap.reopenAnalysisRunOutput(store, AnalysisRunId.parse(catalogRun))
              .orElseThrow();
      assertThat(catalogOutput.ontologyOutput().kind().name()).isEqualTo("ONTOLOGY_SCOPED_CATALOG");
      assertThat(catalogOutput.ontologyOutput().singleCheckpoint()).isNull();
      ModulePublicationReference catalogCheckpoint =
          catalogOutput.ontologyOutput().catalogCheckpoint();
      assertThat(catalogCheckpoint).isNotNull();
      OntologyCheckpointReader freshReader =
          new OntologyCheckpointReader(
              component(catalogOpenedStores, "outputModules", CanonicalModuleArtifactStore.class),
              component(
                  catalogOpenedStores, "evidenceSteps", CanonicalAnalysisStepArtifactStore.class),
              null,
              org.sourceanalysis.app.adapter.cli.OntologyConfiguredRuntime
                  .scopedProjectionVerifier(store, root.resolve("journal")));
      OntologyScopedCatalogCheckpoint typedCatalog =
          freshReader.reopenScopedCatalog(
              catalogCheckpoint, finishedCatalog.request().selectedSourceBasis());
      assertThat(typedCatalog.manifest().canonicalSha256()).isEqualTo(localManifestSha256);
      assertThat(typedCatalog.manifest().sourceKey()).isEqualTo(localSourceKey);
      assertThat(typedCatalog.verifiedScopedSelection()).isNotNull();
      assertThat(typedCatalog.verifiedScopedSelection().readingKind()).isNull();
      assertThat(typedCatalog.verifiedScopedSelection().finalTaskRefs())
          .containsExactlyInAnyOrderElementsOf(finalTaskRefs);
      assertThat(typedCatalog.verifiedScopedSelection().stageTaskRefs())
          .containsExactlyInAnyOrderElementsOf(expectedStageRefs);
      assertThat(typedCatalog.prerequisiteRuns())
          .containsExactlyInAnyOrderElementsOf(
              finishedCatalog.request().ontologyInputs().scopeSelection().prerequisiteRuns());
      assertThat(typedCatalog.verifiedPrerequisites()).hasSize(1);
      var verifiedLocal = typedCatalog.verifiedPrerequisites().get(0);
      assertThat(verifiedLocal.reference())
          .isEqualTo(
              finishedCatalog
                  .request()
                  .ontologyInputs()
                  .scopeSelection()
                  .prerequisiteRuns()
                  .get(0));
      assertThat(verifiedLocal.publishedOutcomes())
          .extracting(OntologyUsePublishedOutcome::taskRef)
          .containsExactlyInAnyOrderElementsOf(localOutcomeRefs);
      assertThat(verifiedLocal.publishedOutcomes())
          .allSatisfy(OntologyUseConfiguredRuntimeTest::assertCompleteLocalOutcome);

      assertThat(typedCatalog.publishedOutcomes())
          .extracting(OntologyUsePublishedOutcome::taskRef)
          .containsExactlyInAnyOrderElementsOf(expectedStageRefs);
      typedCatalog
          .publishedOutcomes()
          .forEach(
              outcome -> {
                UseTaskManifest.Task task = nativeManifest.task(outcome.taskRef());
                assertThat(expectedStageRefs).contains(outcome.taskRef());
                assertThat(outcome.kind()).isEqualTo(task.kind());
                if (blockedReferenceRefs.contains(outcome.taskRef())) {
                  assertThat(outcome.status())
                      .isEqualTo(OntologyUseJobOutcome.Status.BLOCKED_BY_DEPENDENCY);
                  assertThat(outcome.response()).isEmpty();
                  assertThat(outcome.sourceMap()).isNull();
                  assertThat(outcome.validation().path("diagnostics").findValuesAsText("code"))
                      .containsExactly("NO_LITERAL_CANDIDATE");
                } else if (emptyBusinessRefs.contains(outcome.taskRef())) {
                  assertEmptyValidatedBindingsOutcome(outcome, outcome.taskRef());
                } else {
                  assertThat(outcome.status()).isEqualTo(OntologyUseJobOutcome.Status.SUCCEEDED);
                  assertThat(outcome.response()).isPresent();
                  String expectedSchema =
                      task.kind() == OntologyUseKind.COMPUTATION
                          ? "urn:sourceanalysis:ontology-computation-response-v1"
                          : task.kind() == OntologyUseKind.REFERENCE
                              ? org.sourceanalysis.app.analysis.interpretation.ontology.ReferenceReadingCapability
                                  .forOrdinaryReading(
                                      org.sourceanalysis.app.analysis.interpretation.ontology.OntologyRequestFactory
                                          .DISTINCT_RECORD_ISSUES_VALIDATION)
                                  .referenceProtocol()
                              : "urn:sourceanalysis:ontology-business-binding-response-v2";
                  assertThat(outcome.response().orElseThrow().schemaVersion())
                      .isEqualTo(expectedSchema);
                  assertThat(outcome.outputSchema().path("$id").asText()).isEqualTo(expectedSchema);
                }
              });
      if (!emptyRootControl) {
        Set<String> ownedOutcomeRefs = new TreeSet<>();
        typedCatalog
            .publishedOutcomes()
            .forEach(outcome -> ownedOutcomeRefs.add(outcome.taskRef()));
        assertThat(ownedOutcomeRefs)
            .as("owned CATALOG outcomes must equal the selected nonLOCAL stage")
            .containsExactlyElementsOf(selectedNonLocalStageRefs);
      }

      ReopenedModulePublication reopened =
          component(catalogOpenedStores, "outputModules", CanonicalModuleArtifactStore.class)
              .reopen(catalogCheckpoint);
      assertThat(reopened.receipt().moduleVersion()).isEqualTo(semantic ? "ontology-use-readings-from-saved-materials" : "v4");
      assertThat(reopened.payloads())
          .extracting(payload -> payload.descriptor().fileName())
          .containsExactlyInAnyOrder(
              "ontology-catalog.json",
              "ontology-pair-results.jsonl",
              "ontology-coverage.json",
              "ontology-source-map.jsonl",
              "ontology-admission.json");
      assertThat(reopened.payloads())
          .extracting(payload -> payload.descriptor().schemaVersion())
          .containsExactlyInAnyOrder(
              semanticUseSchema("ontology-use-catalog-v2", semantic),
              semanticUseSchema("ontology-use-round-result-v2", semantic),
              semanticUseSchema("ontology-use-coverage-v2", semantic),
              semanticUseSchema("ontology-use-source-map-v2", semantic),
              semanticUseSchema("ontology-use-admission-v2", semantic));
      Map<String, JsonNode> documents = payloadDocuments(reopened);
      JsonNode catalog = documents.get("ontology-catalog.json");
      assertThat(catalog.path("schemaVersion").asText()).isEqualTo(semanticUseSchema("ontology-use-catalog-v2", semantic));
      assertThat(catalog.path("operation").asText()).isEqualTo("CATALOG");
      assertThat(catalog.path("readingKind").isNull()).isTrue();
      assertThat(catalog.path("firstCheckpoint").isNull()).isTrue();
      assertThat(CODEC.encodeCanonical(catalog.path("prerequisiteRuns")))
          .isEqualTo(CODEC.encodeCanonical(requestScope.path("prerequisiteRuns")));
      assertThat(
              textValues(
                  documents
                      .get("ontology-coverage.json")
                      .path("selectedScope")
                      .path("stageTaskRefs")))
          .containsExactlyInAnyOrderElementsOf(expectedStageRefs);
      List<JsonNode> resultRecords = jsonlRecords(reopened, "ontology-pair-results.jsonl");
      assertThat(resultRecords).hasSize(expectedStageRefs.size() + 1);
      JsonNode resultContext = resultRecords.get(0).path("context");
      assertThat(resultContext.path("readingKind").isNull()).isTrue();
      assertThat(resultContext.path("operation").asText()).isEqualTo("CATALOG");
      assertThat(CODEC.encodeCanonical(resultContext.path("prerequisiteRuns")))
          .isEqualTo(CODEC.encodeCanonical(requestScope.path("prerequisiteRuns")));
      assertThat(textValues(resultContext.path("selectedTaskRefs")))
          .containsExactlyInAnyOrderElementsOf(expectedStageRefs);
      for (JsonNode row : resultRecords.subList(1, resultRecords.size())) {
        assertThat(row.path("schemaVersion").asText()).isEqualTo(semanticUseSchema("ontology-use-round-result-v2", semantic));
        String taskRef = row.path("outcome").path("taskRef").asText();
        UseTaskManifest.Task task = nativeManifest.task(taskRef);
        assertThat(expectedStageRefs).contains(taskRef);
        assertThat(row.path("outcome").path("kind").asText()).isEqualTo(task.kind().name());
      }
      assertThat(
              resultRecords.subList(1, resultRecords.size()).stream()
                  .map(row -> row.path("outcome").path("taskRef").asText())
                  .collect(java.util.stream.Collectors.toSet()))
          .containsExactlyInAnyOrderElementsOf(expectedStageRefs);

      OntologyUsePublishedOutcome mixedBusinessOutcome =
          typedCatalog.publishedOutcomes().stream()
              .filter(outcome -> outcome.kind() == OntologyUseKind.BUSINESS_BINDING)
              .findFirst()
              .orElseThrow();
      int providerCallsBeforeMixedQueries = requestCount(capture);
      Invocation mixedBusinessTaskResult =
          invokeFreshJvmWithTimeout(
              fixture.configFile(),
              environment,
              "artifact",
              "--run",
              catalogRun,
              "--key",
              "ONTOLOGY_TASK_RESULT",
              "--task-ref",
              mixedBusinessOutcome.taskRef(),
              "--max-bytes",
              "16000000");
      assertThat(mixedBusinessTaskResult.exitCode()).as(mixedBusinessTaskResult.errors()).isZero();
      JsonNode mixedBusinessTaskResultJson = commandResult(mixedBusinessTaskResult);
      assertThat(mixedBusinessTaskResultJson.path("schemaVersion").asText())
          .isEqualTo("ontology-task-result-v1");
      assertThat(mixedBusinessTaskResultJson.path("runId").asText()).isEqualTo(catalogRun);
      assertThat(mixedBusinessTaskResultJson.path("taskRef").asText())
          .isEqualTo(mixedBusinessOutcome.taskRef());
      assertThat(mixedBusinessTaskResultJson.path("kind").asText())
          .isEqualTo(mixedBusinessOutcome.kind().name());
      assertThat(mixedBusinessTaskResultJson.path("status").asText())
          .isEqualTo(mixedBusinessOutcome.status().name());
      assertThat(mixedBusinessTaskResultJson.path("sourceKey").asText()).isEqualTo(localSourceKey);
      assertThat(mixedBusinessTaskResultJson.path("publication"))
          .isEqualTo(moduleReferenceJson(catalogCheckpoint));
      assertThat(mixedBusinessTaskResultJson.path("outcome"))
          .isEqualTo(mixedBusinessOutcome.toJson());
      assertThat(requestCount(capture)).isEqualTo(providerCallsBeforeMixedQueries);

      JsonNode coverage = documents.get("ontology-coverage.json");
      List<String> verifiedStageRefs = typedCatalog.verifiedScopedSelection().stageTaskRefs();
      List<String> mixedStageKinds =
          verifiedStageRefs.stream()
              .map(ref -> nativeManifest.task(ref).kind().name())
              .distinct()
              .sorted()
              .toList();
      assertThat(catalog.path("stageProfile").asText()).isEqualTo("MIXED_CATALOG");
      assertThat(textValues(catalog.path("stageKinds"))).containsExactlyElementsOf(mixedStageKinds);
      assertThat(coverage.path("stageProfile").asText()).isEqualTo("MIXED_CATALOG");
      assertThat(textValues(coverage.path("stageKinds")))
          .containsExactlyElementsOf(mixedStageKinds);

      if (continuation == MixedContinuationCheck.MIXED_REFERENCE_BUSINESS_SUPERSESSION) {
        String priorReferenceTaskRef = mixedNonemptyReference;
        assertThat(priorReferenceTaskRef).isNotBlank();
        assertThat(typedCatalog.publishedOutcomes())
            .filteredOn(outcome -> priorReferenceTaskRef.equals(outcome.taskRef()))
            .singleElement()
            .satisfies(
                outcome -> {
                  assertThat(outcome.kind()).isEqualTo(OntologyUseKind.REFERENCE);
                  assertThat(outcome.status()).isEqualTo(OntologyUseJobOutcome.Status.SUCCEEDED);
                });

        String businessTaskRef =
            expectedSentBusinessRefs.stream()
                .filter(
                    ref ->
                        nativeManifest
                            .task(ref)
                            .dependencyTaskRefs()
                            .contains(priorReferenceTaskRef))
                .findFirst()
                .orElseThrow();
        assertThat(typedCatalog.publishedOutcomes())
            .filteredOn(outcome -> businessTaskRef.equals(outcome.taskRef()))
            .singleElement()
            .satisfies(
                outcome -> {
                  assertThat(outcome.kind()).isEqualTo(OntologyUseKind.BUSINESS_BINDING);
                  assertThat(outcome.status()).isEqualTo(OntologyUseJobOutcome.Status.SUCCEEDED);
                });
        List<String> affectedReferenceAndBusinessRefs =
            java.util.stream.Stream.of(priorReferenceTaskRef, businessTaskRef).sorted().toList();
        assertThat(affectedReferenceAndBusinessRefs).hasSize(2).doesNotHaveDuplicates();

        int callsBeforeInvalidShadow = requestCount(capture);
        List<String> undeclaredShadowRefs = new ArrayList<>(affectedReferenceAndBusinessRefs);
        undeclaredShadowRefs.add("undeclared-shadow-task-ref");
        undeclaredShadowRefs.sort(String::compareTo);
        List<String> invalidShadowOptions =
            new ArrayList<>(
                scopedCatalogStartOptions(
                    includedEntries,
                    null,
                    List.of(localRun, catalogRun),
                    undeclaredShadowRefs));
        invalidShadowOptions.addAll(List.of("--format", "json"));
        Invocation invalidShadowStart =
            invokeScopedCatalogFreshJvm(
                fixture.configFile(),
                environment,
                frontendFrameworkHome,
                "start",
                invalidShadowOptions.toArray(String[]::new));
        assertThat(invalidShadowStart.exitCode()).isEqualTo(2);
        assertThat(invalidShadowStart.errors()).contains("CONFIGURATION_INVALID");
        assertThat(requestCount(capture))
            .as("an undeclared task ref cannot widen the mixed overwrite scope")
            .isEqualTo(callsBeforeInvalidShadow);

        List<String> mixedPriorRuns = java.util.stream.Stream.of(localRun, catalogRun).sorted().toList();
        List<String> childOptions =
            new ArrayList<>(
                scopedCatalogStartOptions(
                    includedEntries,
                    null,
                    mixedPriorRuns,
                    affectedReferenceAndBusinessRefs));
        childOptions.addAll(List.of("--format", "json"));
        Invocation childStart =
            invokeScopedCatalogFreshJvm(
                fixture.configFile(),
                environment,
                frontendFrameworkHome,
                "start",
                childOptions.toArray(String[]::new));
        assertThat(childStart.exitCode())
            .as("an affected MIXED stage may replace its exact authenticated prior R+B outcomes: %s",
                childStart.errors())
            .isZero();
        JsonNode childStartResult = commandResult(childStart);
        assertThat(childStartResult.path("lifecycleState").asText()).isEqualTo("QUEUED");
        String childRun = childStartResult.path("runId").asText();
        PersistedAnalysisRunRequest childRequest = reopenRequest(fixture.configFile(), childRun);
        assertThat(childRequest.request().ontologyInputs().selectedTaskRefs())
            .containsExactlyInAnyOrderElementsOf(finalTaskRefs);
        assertThat(
                childRequest
                    .request()
                    .ontologyInputs()
                    .scopeSelection()
                    .prerequisiteRuns())
            .extracting(prior -> prior.runId().value())
            .containsExactlyInAnyOrder(localRun, catalogRun);
        ObjectNode childFrozen = frozenFor(root.resolve("journal"), childRequest.request());
        assertThat(textValues(childFrozen.path("orchestration").path("scope").path("affectedTaskRefs")))
            .containsExactlyElementsOf(affectedReferenceAndBusinessRefs);
        var completeMixedPrior =
            childRequest
                .request()
                .ontologyInputs()
                .scopeSelection()
                .prerequisiteRuns()
                .stream()
                .filter(prior -> catalogRun.equals(prior.runId().value()))
                .findFirst()
                .orElseThrow();
        assertThat(typedCatalog.publishedOutcomes())
            .extracting(OntologyUsePublishedOutcome::taskRef)
            .containsExactlyElementsOf(expectedStageRefs);
        assertThat(completeMixedPrior.outcomeTaskRefsSha256())
            .as("the child authenticates the complete historical C/R/B prior before replacement")
            .isEqualTo(outcomeTaskRefsSha256(typedCatalog.publishedOutcomes()));

        int callsBeforeChildExecution = requestCount(capture);
        Invocation childExecution =
            invokeScopedCatalogFreshJvm(
                fixture.configFile(),
                environment,
                frontendFrameworkHome,
                "execute-step",
                "--target",
                "ontology-catalog",
                "--run",
                childRun,
                "--format",
                "json");
        assertThat(childExecution.exitCode())
            .as("Executor consumes authenticated unaffected priors and current affected R+B: %s",
                childExecution.errors())
            .isZero();
        assertThat(commandResult(childExecution).path("lifecycleState").asText()).isEqualTo("FINISHED");
        assertThat(requestCount(capture) - callsBeforeChildExecution)
            .as("only the explicitly affected R and B tasks dispatch")
            .isEqualTo(affectedReferenceAndBusinessRefs.size());

        Object childConfiguration = configuredConfiguration(fixture.configFile());
        Object childStores = configuredStores(childConfiguration);
        try (AutoCloseable ignored = (AutoCloseable) childStores) {
          RunStoreHandle childStore = component(childStores, "store", RunStoreHandle.class);
          var childVerifiedSourceReader =
              (org.sourceanalysis.app.analysis.inventory.VerifiedSourceTextReader)
                  invokeReflective(
                      configuredRuntimeType()
                          .getDeclaredMethod("refinementSourceReader", childStores.getClass()),
                      null,
                      childStores);
          AnalysisRunOutput childOutput =
              RunStoreBootstrap.reopenAnalysisRunOutput(childStore, AnalysisRunId.parse(childRun))
                  .orElseThrow();
          ModulePublicationReference childCheckpoint =
              childOutput.ontologyOutput().catalogCheckpoint();
          OntologyScopedCatalogCheckpoint reopenedChild =
              new OntologyCheckpointReader(
                      component(childStores, "outputModules", CanonicalModuleArtifactStore.class),
                      component(childStores, "evidenceSteps", CanonicalAnalysisStepArtifactStore.class),
                      childVerifiedSourceReader,
                      org.sourceanalysis.app.adapter.cli.OntologyConfiguredRuntime
                          .scopedProjectionVerifier(childStore, root.resolve("journal")))
                  .reopenScopedCatalog(
                      childCheckpoint, childRequest.request().selectedSourceBasis());
          assertThat(reopenedChild.verifiedScopedSelection().finalTaskRefs())
              .containsExactlyElementsOf(finalTaskRefs);
          assertThat(reopenedChild.verifiedScopedSelection().stageTaskRefs())
              .containsExactlyElementsOf(affectedReferenceAndBusinessRefs);
          assertThat(reopenedChild.publishedOutcomes())
              .extracting(OntologyUsePublishedOutcome::taskRef)
              .containsExactlyElementsOf(affectedReferenceAndBusinessRefs);
          var reopenedMixedPrior =
              reopenedChild.verifiedPrerequisites().stream()
                  .filter(prior -> catalogRun.equals(prior.reference().runId().value()))
                  .findFirst()
                  .orElseThrow();
          assertThat(reopenedMixedPrior.publishedOutcomes())
              .extracting(OntologyUsePublishedOutcome::taskRef)
              .containsExactlyElementsOf(expectedStageRefs);
          assertThat(reopenedMixedPrior.publishedOutcomes())
              .filteredOn(outcome -> outcome.kind() == OntologyUseKind.COMPUTATION)
              .extracting(OntologyUsePublishedOutcome::taskRef)
              .containsExactlyElementsOf(expectedComputationRefs);
        }

        int callsBeforeConflictingPriors = requestCount(capture);
        List<String> conflictingPriorRuns =
            java.util.stream.Stream.of(localRun, catalogRun, childRun).sorted().toList();
        List<String> conflictingOptions =
            new ArrayList<>(
                scopedCatalogStartOptions(
                    includedEntries,
                    null,
                    conflictingPriorRuns,
                    affectedReferenceAndBusinessRefs));
        conflictingOptions.addAll(List.of("--format", "json"));
        Invocation conflictingSiblingStart =
            invokeScopedCatalogFreshJvm(
                fixture.configFile(),
                environment,
                frontendFrameworkHome,
                "start",
                conflictingOptions.toArray(String[]::new));
        assertThat(conflictingSiblingStart.exitCode()).isEqualTo(2);
        assertThat(conflictingSiblingStart.errors()).contains("CONFIGURATION_INVALID");
        assertThat(requestCount(capture))
            .as("a second authenticated prior with the same R+B task identities is a conflict")
            .isEqualTo(callsBeforeConflictingPriors);
        return;
      }

      if (continuation == MixedContinuationCheck.MIXED_BINDINGS
          && !exerciseMixedPriorBusinessBinding) return;
      if (exerciseMixedPriorBusinessBinding) {
        String businessTaskRef = expectedSentBusinessRefs.iterator().next();
        assertThat(typedCatalog.publishedOutcomes())
            .filteredOn(outcome -> businessTaskRef.equals(outcome.taskRef()))
            .singleElement()
            .satisfies(
                outcome -> {
                  assertThat(outcome.kind()).isEqualTo(OntologyUseKind.BUSINESS_BINDING);
                  assertThat(outcome.status()).isEqualTo(OntologyUseJobOutcome.Status.SUCCEEDED);
                  assertThat(outcome.response()).isPresent();
                });
        assertThat(typedCatalog.publishedOutcomes())
            .filteredOn(
                outcome ->
                    outcome.kind() == OntologyUseKind.BUSINESS_BINDING
                        && !businessTaskRef.equals(outcome.taskRef())
                        && outcome.status()
                            == OntologyUseJobOutcome.Status.BLOCKED_BY_DEPENDENCY)
            .as("the finished mixed parent may include an incomplete B sibling")
            .isNotEmpty()
            .allSatisfy(outcome -> assertThat(outcome.contractComplete()).isFalse());

        int callsBeforeBusinessChild = requestCount(capture);
        List<String> businessChildOptions =
            new ArrayList<>(scopedCatalogStartOptions(
                includedEntries,
                "business-binding",
                List.of(localRun, catalogRun),
                List.of(businessTaskRef)));
        businessChildOptions.addAll(List.of("--format", "json"));
        Invocation businessChildStart =
            invokeScopedCatalogFreshJvm(
                fixture.configFile(),
                environment,
                frontendFrameworkHome,
                "start",
                businessChildOptions.toArray(String[]::new));
        assertThat(businessChildStart.exitCode())
            .as(
                "a verified LOCAL plus finished MIXED_CATALOG may prepare a B-only child: %s",
                businessChildStart.errors())
            .isZero();
        JsonNode businessChildStartResult = commandResult(businessChildStart);
        assertThat(businessChildStartResult.path("lifecycleState").asText()).isEqualTo("QUEUED");
        String businessChildRun = businessChildStartResult.path("runId").asText();
        assertThat(requestCount(capture))
            .as("Runtime authenticates the complete mixed prior before any Provider call")
            .isEqualTo(callsBeforeBusinessChild);

        PersistedAnalysisRunRequest businessChildRequest =
            reopenRequest(fixture.configFile(), businessChildRun);
        assertThat(businessChildRequest.request().ontologyInputs().scopeSelection().readingKind())
            .isEqualTo(OntologyUseKind.BUSINESS_BINDING);
        assertThat(
                businessChildRequest.request().ontologyInputs().scopeSelection().prerequisiteRuns())
            .extracting(prior -> prior.runId().value())
            .containsExactlyInAnyOrder(localRun, catalogRun);
        var mixedChildPrior =
            businessChildRequest.request().ontologyInputs().scopeSelection().prerequisiteRuns().stream()
                .filter(prior -> catalogRun.equals(prior.runId().value()))
                .findFirst()
                .orElseThrow();
        assertThat(typedCatalog.publishedOutcomes())
            .extracting(OntologyUsePublishedOutcome::taskRef)
            .containsExactlyElementsOf(expectedStageRefs);
        assertThat(mixedChildPrior.outcomeTaskRefsSha256())
            .as("the mixed child prior commits its complete C/R/B outcome set")
            .isEqualTo(outcomeTaskRefsSha256(typedCatalog.publishedOutcomes()));

        int callsBeforeBusinessChildExecution = requestCount(capture);
        Invocation businessChildExecution =
            invokeScopedCatalogFreshJvm(
                fixture.configFile(),
                environment,
                frontendFrameworkHome,
                "execute-step",
                "--target",
                "ontology-catalog",
                "--run",
                businessChildRun,
                "--format",
                "json");
        assertThat(businessChildExecution.exitCode())
            .as(
                "Executor reauthenticates the MIXED_CATALOG prior before dispatch: %s",
                businessChildExecution.errors())
            .isZero();
        assertThat(commandResult(businessChildExecution).path("lifecycleState").asText())
            .isEqualTo("FINISHED");
        assertThat(requestCount(capture) - callsBeforeBusinessChildExecution)
            .as("the selected nonempty B task is read once after prerequisite authentication")
            .isEqualTo(1);

        Invocation businessChildResult =
            invokeScopedCatalogFreshJvm(
                fixture.configFile(),
                environment,
                frontendFrameworkHome,
                "artifact",
                "--run",
                businessChildRun,
                "--key",
                "ONTOLOGY_TASK_RESULT",
                "--task-ref",
                businessTaskRef,
                "--max-bytes",
                "16000000");
        assertThat(businessChildResult.exitCode()).as(businessChildResult.errors()).isZero();
        JsonNode businessChildTask = commandResult(businessChildResult);
        assertThat(businessChildTask.path("kind").asText()).isEqualTo("BUSINESS_BINDING");
        assertThat(businessChildTask.path("status").asText()).isEqualTo("SUCCEEDED");
        assertThat(businessChildTask.path("publication").isObject()).isTrue();
        return;
      }

      CanonicalModuleArtifactStore outputModules =
          component(catalogOpenedStores, "outputModules", CanonicalModuleArtifactStore.class);
      CanonicalAnalysisStepArtifactStore evidenceSteps =
          component(catalogOpenedStores, "evidenceSteps", CanonicalAnalysisStepArtifactStore.class);
      OntologyRefinementInput.Scope refinementScope =
          new OntologyRefinementInput.Scope("ontology-mixed-v5-scope", finalTaskRefs);
      OntologyRefinementInput.Budget zeroReadingBudget =
          new OntologyRefinementInput.Budget("ontology-mixed-v5-zero-reading", 1, 1, 0);
      if (emptyRootControl && !protectedCorrection && !executeProtectedCorrection) {
        assertScopedRefinementPrivateInputHandoff(
            catalogConfiguration,
            catalogOpenedStores,
            catalogCheckpoint,
            finishedCatalog.request().selectedSourceBasis(),
            finishedCatalog.request().ontologyInputs().scopeSelection(),
            refinementScope,
            zeroReadingBudget);
      }
      OntologyRefinementInput refinementInput =
          new OntologyArtifactReader(
                  outputModules,
                  evidenceSteps,
                  outputModules,
                  outputModules,
                  null,
                  org.sourceanalysis.app.adapter.cli.OntologyConfiguredRuntime
                      .scopedProjectionVerifier(store, root.resolve("journal")))
              .openScopedRefinementBase(
                  catalogCheckpoint,
                  finishedCatalog.request().selectedSourceBasis(),
                  refinementScope,
                  zeroReadingBudget);
      ObjectNode refinementWire = refinementInput.toJson();
      assertThat(refinementWire.path("schemaVersion").asText())
          .isEqualTo(OntologyRefinementInput.VERSION_V2);
      ObjectNode baseCheckpoint = (ObjectNode) refinementWire.path("baseCheckpoint");
      assertThat(baseCheckpoint.path("schemaVersion").asText())
          .isEqualTo("ontology-refinement-scoped-base-v2");
      assertThat(baseCheckpoint.path("stageProfile").asText()).isEqualTo("MIXED_CATALOG");
      assertThat(baseCheckpoint.path("readingKind").isNull()).isTrue();
      assertThat(textValues(baseCheckpoint.path("stageKinds")))
          .containsExactlyElementsOf(mixedStageKinds);
      assertThat(textValues(baseCheckpoint.path("finalTaskRefs")))
          .containsExactlyElementsOf(finalTaskRefs);
      assertThat(textValues(baseCheckpoint.path("stageTaskRefs")))
          .containsExactlyElementsOf(verifiedStageRefs);
      assertThat(textValues(baseCheckpoint.path("priorTaskRefs")))
          .containsExactlyElementsOf(localOutcomeRefs);

      JsonNode publishedStage = refinementWire.path("publishedStage");
      assertThat(textValues(publishedStage.path("finalTaskRefs")))
          .containsExactlyElementsOf(finalTaskRefs);
      assertThat(textValues(publishedStage.path("stageTaskRefs")))
          .containsExactlyElementsOf(verifiedStageRefs);
      assertThat(publishedStage.path("outcomes").findValuesAsText("taskRef"))
          .containsExactlyInAnyOrderElementsOf(verifiedStageRefs);
      for (JsonNode state : publishedStage.path("outcomes")) {
        OntologyUsePublishedOutcome outcome =
            typedCatalog.publishedOutcomes().stream()
                .filter(value -> value.taskRef().equals(state.path("taskRef").asText()))
                .findFirst()
                .orElseThrow();
        assertThat(state.path("kind").asText()).isEqualTo(outcome.kind().name());
        assertThat(state.path("status").asText()).isEqualTo(outcome.status().name());
        assertThat(state.path("responseFingerprint").asText())
            .isEqualTo(outcome.responseFingerprint());
        assertThat(state.path("responsePresent").asBoolean())
            .isEqualTo(outcome.response().isPresent());
      }

      Map<String, OntologyUsePublishedOutcome> actualOutcomes = new java.util.LinkedHashMap<>();
      verifiedLocal
          .publishedOutcomes()
          .forEach(outcome -> assertThat(actualOutcomes.put(outcome.taskRef(), outcome)).isNull());
      typedCatalog
          .publishedOutcomes()
          .forEach(outcome -> assertThat(actualOutcomes.put(outcome.taskRef(), outcome)).isNull());
      Map<String, JsonNode> canonicalRecords = new java.util.LinkedHashMap<>();
      for (JsonNode record : refinementWire.path("records")) {
        assertThat(record.path("sourceKind").asText()).isEqualTo("CANONICAL_PUBLICATION");
        assertThat(canonicalRecords.put(record.path("taskRef").asText(), record)).isNull();
      }
      assertThat(canonicalRecords.keySet())
          .containsExactlyInAnyOrderElementsOf(actualOutcomes.keySet());
      assertThat(canonicalRecords.keySet()).containsAll(localOutcomeRefs);
      assertThat(canonicalRecords.keySet()).containsAll(verifiedStageRefs);
      for (Map.Entry<String, OntologyUsePublishedOutcome> entry : actualOutcomes.entrySet()) {
        String taskRef = entry.getKey();
        OntologyUsePublishedOutcome outcome = entry.getValue();
        JsonNode record = canonicalRecords.get(taskRef);
        assertThat(record.path("kind").asText()).isEqualTo(outcome.kind().name());
        if (outcome.response().isPresent()) {
          assertThat(record.path("payload")).isEqualTo(outcome.response().orElseThrow().toJson());
        } else {
          assertThat(record.path("payload").isNull()).isTrue();
        }
        List<String> sourceMapRefs = textValues(record.path("sourceMapRefs"));
        if (outcome.sourceMap() == null) {
          assertThat(sourceMapRefs).isEmpty();
        } else {
          String sourceMapRef = "canonical-outcome:" + taskRef;
          assertThat(sourceMapRefs).containsExactly(sourceMapRef);
          JsonNode storedSourceMap = null;
          for (JsonNode sourceMap : refinementWire.path("sourceMaps")) {
            if (sourceMapRef.equals(sourceMap.path("ref").asText())) {
              storedSourceMap = sourceMap.path("value");
              break;
            }
          }
          assertThat(storedSourceMap).isEqualTo(outcome.sourceMap());
        }
      }

      OntologyRefinementInput.EffectiveCatalog effectiveCatalog =
          OntologyRefinementOverlay.apply(refinementInput, List.of());
      ObjectNode effectiveWire = effectiveCatalog.toJson();
      assertThat(effectiveWire.path("rawArtifacts").isArray()).isTrue();
      assertThat(effectiveWire.path("rawArtifacts").size()).isZero();
      Set<String> expectedDispositionRefs = new TreeSet<>();
      expectedDispositionRefs.addAll(localOutcomeRefs);
      expectedDispositionRefs.addAll(verifiedStageRefs);
      assertThat(new TreeSet<>(finalTaskRefs)).containsExactlyElementsOf(expectedDispositionRefs);
      for (JsonNode disposition : effectiveWire.at("/projectionData/taskDispositions")) {
        String taskRef = disposition.path("taskRef").asText();
        if (localOutcomeRefs.contains(taskRef)) {
          assertThat(disposition.path("answerState").asText()).isEqualTo("NOT_IN_STAGE");
          assertThat(disposition.has("publishedStatus")).isFalse();
        } else {
          assertThat(verifiedStageRefs).contains(taskRef);
          assertThat(disposition.path("answerState").asText()).isNotEqualTo("NOT_IN_STAGE");
          assertThat(disposition.has("publishedStatus")).isTrue();
        }
      }

      if (semantic) {
        // This gate ends at the complete mixed-stage handoff. Other fixtures exercise
        // publication of second-layer results under their own exact policy owner.
        assertThat(requestCount(capture)).isEqualTo(providerCallsBeforeMixedQueries);
        return;
      }

      CanonicalArtifactPolicyRegistry v5Policies =
          OntologyP09StorageFixture.policiesWithScopedStep07V4AndRefinementV5();
      CanonicalModuleArtifactStore v5OutputModules =
          OntologyP09StorageFixture.moduleStore(store, v5Policies);
      ArtifactControls v5Controls = OntologyP09StorageFixture.controls(v5Policies);
      AnalysisRunId v5RunId =
          AnalysisRunId.parse(
              "analysis-run:"
                  + sha256(("ontology-mixed-v5:" + catalogRun).getBytes(StandardCharsets.UTF_8)));
      OntologyPublication refinedPublication =
          new OntologyCatalogPublisher(
                  outputModules,
                  evidenceSteps,
                  v5OutputModules,
                  v5Controls,
                  null,
                  org.sourceanalysis.app.adapter.cli.OntologyConfiguredRuntime
                      .scopedProjectionVerifier(store, root.resolve("journal")))
              .publishScopedRefined(v5RunId, v5Controls, refinementInput, effectiveCatalog);
      ModulePublicationReference refinedCheckpoint = refinedPublication.checkpoint();
      ReopenedModulePublication refined = v5OutputModules.reopen(refinedCheckpoint);
      assertThat(refined.receipt().moduleVersion()).isEqualTo("v5");
      assertThat(refined.payloads())
          .extracting(payload -> payload.descriptor().fileName())
          .containsExactlyInAnyOrder(
              "ontology-catalog.json",
              "ontology-refinement.jsonl",
              "ontology-coverage.json",
              "ontology-source-map.jsonl",
              "ontology-admission.json");
      assertThat(refined.payloads())
          .extracting(payload -> payload.descriptor().schemaVersion())
          .containsExactlyInAnyOrder(
              "ontology-refinement-catalog-v2",
              "ontology-refinement-log-v2",
              "ontology-refinement-coverage-v2",
              "ontology-refinement-source-map-v2",
              "ontology-refinement-admission-v2");

      OntologyArtifactReader freshV5Reader =
          new OntologyArtifactReader(
              v5OutputModules,
              evidenceSteps,
              outputModules,
              v5OutputModules,
              null,
              org.sourceanalysis.app.adapter.cli.OntologyConfiguredRuntime
                  .scopedProjectionVerifier(store, root.resolve("journal")));
      OntologyRefinementInput.EffectiveCatalog reopenedEffective =
          freshV5Reader.reopenScopedRefined(refinedCheckpoint);
      assertThat(CODEC.encodeCanonical(reopenedEffective.toJson()).copyToByteArray())
          .isEqualTo(CODEC.encodeCanonical(effectiveWire).copyToByteArray());

      CanonicalModuleArtifactStore forgedPriorStore =
          new CanonicalModuleArtifactStore() {
            @Override
            public InstalledModulePublication install(ModuleInstallRequest request) {
              return outputModules.install(request);
            }

            @Override
            public CanonicalArtifactPolicy resolveArtifactPolicy(ArtifactPolicyKey key) {
              return outputModules.resolveArtifactPolicy(key);
            }

            @Override
            public ReopenedModulePublication reopen(ModulePublicationReference reference) {
              ReopenedModulePublication publication = outputModules.reopen(reference);
              ModulePublicationReference forgedReference =
                  new ModulePublicationReference(
                      publication.reference().address(),
                      publication.reference().moduleArtifactRoot(),
                      publication.reference().moduleReceiptId(),
                      Sha256Digest.parse("0".repeat(64)));
              return new ReopenedModulePublication(
                  forgedReference, publication.receipt(), publication.payloads());
            }
          };
      assertThatThrownBy(
              () ->
                  new OntologyArtifactReader(v5OutputModules, evidenceSteps, forgedPriorStore)
                      .reopenScopedRefined(refinedCheckpoint))
          .isInstanceOf(RuntimeException.class);

      OntologyUsePublishedOutcome mixedOwnedOutcome = null;
      JsonNode mixedOwnedSourceLocator = null;
      List<String> observedMixedLocatorShapes = new ArrayList<>();
      for (OntologyUsePublishedOutcome outcome : typedCatalog.publishedOutcomes()) {
        if (!verifiedStageRefs.contains(outcome.taskRef())
            || localOutcomeRefs.contains(outcome.taskRef())) {
          continue;
        }
        ObjectNode outcomeSourceMap = outcome.sourceMap();
        if (outcomeSourceMap == null || !outcomeSourceMap.path("sourceLocators").isArray()) {
          observedMixedLocatorShapes.add(outcome.taskRef() + ":no-sourceLocators");
          continue;
        }
        for (JsonNode locator : outcomeSourceMap.path("sourceLocators")) {
          JsonNode range = locator.path("range");
          observedMixedLocatorShapes.add(
              outcome.taskRef()
                  + ":"
                  + locator.path("path").asText("<missing-path>")
                  + ":"
                  + locator.path("sha256").asText("<missing-sha256>")
                  + ":"
                  + range.path("startOffsetUtf16").asText("<missing-start>")
                  + ":"
                  + range.path("lengthUtf16").asText("<missing-length>"));
          if (locator.path("path").isTextual()
              && !locator.path("path").asText().isBlank()
              && locator.path("sha256").isTextual()
              && locator.path("sha256").asText().matches("[0-9a-f]{64}")
              && range.isObject()
              && range.path("startOffsetUtf16").isIntegralNumber()
              && range.path("lengthUtf16").isIntegralNumber()
              && range.path("startOffsetUtf16").asInt(-1) >= 0
              && range.path("lengthUtf16").asInt(-1) > 0) {
            mixedOwnedOutcome = outcome;
            mixedOwnedSourceLocator = locator.deepCopy();
            break;
          }
        }
        if (mixedOwnedOutcome != null) break;
      }
      assertThat(mixedOwnedOutcome)
          .as(
              "mixed own C/R/B stage must expose one physical source locator; observed="
                  + observedMixedLocatorShapes)
          .isNotNull();
      assertThat(mixedOwnedSourceLocator).isNotNull();
      final OntologyUsePublishedOutcome selectedMixedOutcome = mixedOwnedOutcome;
      final JsonNode selectedMixedSourceLocator = mixedOwnedSourceLocator;
      String mixedSourceTaskRef = selectedMixedOutcome.taskRef();
      assertThat(verifiedStageRefs).contains(mixedSourceTaskRef);
      assertThat(localOutcomeRefs).doesNotContain(mixedSourceTaskRef);
      String mixedSourceKey = selectedMixedOutcome.sourceMap().path("sourceKey").asText();
      assertThat(mixedSourceKey).isNotBlank();
      String mixedSourcePath = selectedMixedSourceLocator.path("path").asText();
      String mixedSourceSha256 = selectedMixedSourceLocator.path("sha256").asText();
      int mixedSourceStartOffsetUtf16 =
          selectedMixedSourceLocator.path("range").path("startOffsetUtf16").asInt();
      int mixedSourceLengthUtf16 =
          selectedMixedSourceLocator.path("range").path("lengthUtf16").asInt();

      Path preparedSourceArchiveRoot =
          Path.of(config.path("paths").path("preparedSourceArchive").asText());
      PreparedSourceArchive preparedSourceArchive =
          new PreparedSourceArchive(preparedSourceArchiveRoot);
      SourcePreparationReader sourcePreparationReader =
          new SourcePreparationReader(
              component(catalogOpenedStores, "sourceModules", CanonicalModuleArtifactStore.class),
              component(
                  catalogOpenedStores, "sourceSteps", CanonicalAnalysisStepArtifactStore.class),
              preparedSourceArchive);
      VerifiedSourceTextSet mixedVerifiedSourceTexts =
          new PreparedVerifiedSourceTextReader(sourcePreparationReader, preparedSourceArchive)
              .reopen(
                  new VerifiedSourceInventoryReference(
                      finishedCatalog
                          .request()
                          .selectedSourceBasis()
                          .preparedSource()
                          .publication()));
      final String selectedMixedPath = mixedSourcePath;
      final String selectedMixedSha256 = mixedSourceSha256;
      VerifiedSourceTextDocument selectedMixedSourceDocument =
          mixedVerifiedSourceTexts.documents().stream()
              .filter(
                  document ->
                      selectedMixedPath.equals(document.path())
                          && selectedMixedSha256.equals(document.sha256().value()))
              .findFirst()
              .orElse(null);
      assertThat(selectedMixedSourceDocument)
          .as("mixed source locator must name one reopened same-basis R0 source document")
          .isNotNull();
      String selectedMixedSourceText =
          new String(
              selectedMixedSourceDocument.rawUtf8().copyToByteArray(), StandardCharsets.UTF_8);
      assertThat((long) mixedSourceStartOffsetUtf16 + mixedSourceLengthUtf16)
          .as("mixed source locator must fit the same-basis R0 source document")
          .isLessThanOrEqualTo((long) selectedMixedSourceText.length());
      String selectedMixedSourceBody =
          selectedMixedSourceText.substring(
              mixedSourceStartOffsetUtf16, mixedSourceStartOffsetUtf16 + mixedSourceLengthUtf16);
      assertThat(selectedMixedSourceBody).isNotEmpty();
      byte[] selectedMixedSourceBodyUtf8 = selectedMixedSourceBody.getBytes(StandardCharsets.UTF_8);
      String mixedSourceBodySha256 = sha256(selectedMixedSourceBodyUtf8);
      int mixedSourceBodyByteCount = selectedMixedSourceBodyUtf8.length;
      JsonNode originalMixedSourceOutcome = selectedMixedOutcome.toJson();
      JsonNode originalMixedSourceMap = selectedMixedOutcome.sourceMap().deepCopy();

      String localPriorTaskRef = localOutcomeRefs.get(0);
      int providerCallsBeforePriorMenu = requestCount(capture);
      Invocation localPriorSourceMenu =
          invokeFreshJvmWithTimeout(
              fixture.configFile(),
              environment,
              "artifact",
              "--run",
              catalogRun,
              "--key",
              "ONTOLOGY_REFINEMENT_SOURCE_MENU",
              "--task-ref",
              localPriorTaskRef,
              "--max-bytes",
              "16000000");
      assertThat(localPriorSourceMenu.exitCode()).isNotZero();
      assertThat(requestCount(capture)).isEqualTo(providerCallsBeforePriorMenu);
      String foreignTaskRef =
          finalTaskRefs.stream()
              .filter(candidate -> !expectedStageRefs.contains(candidate))
              .filter(candidate -> !localOutcomeRefs.contains(candidate))
              .findFirst()
              .orElse("foreign-task-ref-not-in-stage");
      int providerCallsBeforeForeignMenu = requestCount(capture);
      Invocation foreignSourceMenu =
          invokeFreshJvmWithTimeout(
              fixture.configFile(),
              environment,
              "artifact",
              "--run",
              catalogRun,
              "--key",
              "ONTOLOGY_REFINEMENT_SOURCE_MENU",
              "--task-ref",
              foreignTaskRef,
              "--max-bytes",
              "16000000");
      assertThat(foreignSourceMenu.exitCode()).isNotZero();
      assertThat(requestCount(capture)).isEqualTo(providerCallsBeforeForeignMenu);

      int providerCallsBeforeMixedSourceMenu = requestCount(capture);
      Invocation mixedSourceMenu =
          invokeFreshJvmWithTimeout(
              fixture.configFile(),
              environment,
              "artifact",
              "--run",
              catalogRun,
              "--key",
              "ONTOLOGY_REFINEMENT_SOURCE_MENU",
              "--task-ref",
              mixedSourceTaskRef,
              "--max-bytes",
              "16000000");
      assertThat(mixedSourceMenu.exitCode()).as(mixedSourceMenu.errors()).isZero();
      assertThat(requestCount(capture)).isEqualTo(providerCallsBeforeMixedSourceMenu);
      JsonNode publicMixedSourceMenu = JSON.readTree(mixedSourceMenu.output());
      assertThat(fieldNames(publicMixedSourceMenu))
          .containsExactlyInAnyOrder(
              "schemaVersion",
              "baseCatalogCheckpoint",
              "taskRef",
              "sourceMenuReceiptSha256",
              "items",
              "gaps");
      assertThat(publicMixedSourceMenu.path("schemaVersion").asText())
          .isEqualTo("ontology-refinement-source-menu-v1");
      assertThat(publicMixedSourceMenu.path("baseCatalogCheckpoint"))
          .isEqualTo(moduleReferenceJson(catalogCheckpoint));
      assertThat(publicMixedSourceMenu.path("taskRef").asText()).isEqualTo(mixedSourceTaskRef);
      assertThat(publicMixedSourceMenu.path("sourceMenuReceiptSha256").asText())
          .matches("[0-9a-f]{64}");
      assertThat(publicMixedSourceMenu.path("items").isArray()).isTrue();
      assertThat(publicMixedSourceMenu.path("items")).isNotEmpty();
      assertThat(publicMixedSourceMenu.path("gaps").isArray()).isTrue();

      List<JsonNode> matchingMixedSourceMenuItems = new ArrayList<>();
      for (JsonNode item : publicMixedSourceMenu.path("items")) {
        if (!"LOCATOR_SLICE".equals(item.path("mode").asText())) continue;
        JsonNode physical = item.path("physical");
        JsonNode physicalRange = physical.path("range");
        if (selectedMixedSourceLocator
                .path("unitRef")
                .asText()
                .equals(item.path("sourceRef").asText())
            && mixedSourcePath.equals(physical.path("path").asText())
            && mixedSourceSha256.equals(physical.path("sha256").asText())
            && mixedSourceStartOffsetUtf16 == physicalRange.path("startOffsetUtf16").asInt(-1)
            && mixedSourceLengthUtf16 == physicalRange.path("lengthUtf16").asInt(-1)) {
          matchingMixedSourceMenuItems.add(item);
        }
      }
      assertThat(matchingMixedSourceMenuItems)
          .as("the issued mixed menu must contain exactly one matching physical locator")
          .hasSize(1);
      JsonNode matchingMixedSourceMenuItem = matchingMixedSourceMenuItems.get(0);
      assertThat(matchingMixedSourceMenuItem.path("sourceTaskRef").asText())
          .isEqualTo(mixedSourceTaskRef);
      assertThat(matchingMixedSourceMenuItem.path("sourceKey").asText()).isEqualTo(mixedSourceKey);
      assertThat(matchingMixedSourceMenuItem.path("shortKey").isTextual()).isTrue();
      assertThat(matchingMixedSourceMenuItem.path("shortKey").asText()).isNotBlank();
      assertThat(matchingMixedSourceMenuItem.path("sourceRef").isTextual()).isTrue();
      assertThat(matchingMixedSourceMenuItem.path("sourceRef").asText()).isNotBlank();
      assertThat(matchingMixedSourceMenuItem.path("blockRef").isTextual()).isTrue();
      assertThat(matchingMixedSourceMenuItem.path("blockRef").asText()).isNotBlank();
      assertThat(matchingMixedSourceMenuItem.path("physical").path("path").asText())
          .isEqualTo(mixedSourcePath);
      assertThat(matchingMixedSourceMenuItem.path("physical").path("sha256").asText())
          .isEqualTo(mixedSourceSha256);
      assertThat(
              matchingMixedSourceMenuItem
                  .path("physical")
                  .path("range")
                  .path("startOffsetUtf16")
                  .asInt(-1))
          .isEqualTo(mixedSourceStartOffsetUtf16);
      assertThat(
              matchingMixedSourceMenuItem
                  .path("physical")
                  .path("range")
                  .path("lengthUtf16")
                  .asInt(-1))
          .isEqualTo(mixedSourceLengthUtf16);
      assertThat(matchingMixedSourceMenuItem.path("bodySha256").asText())
          .isEqualTo(mixedSourceBodySha256);
      assertThat(matchingMixedSourceMenuItem.path("bodyByteCount").asInt(-1))
          .isEqualTo(mixedSourceBodyByteCount);

      JsonNode inheritedBudget = localFrozen.path("orchestration").path("budget");
      assertThat(inheritedBudget.path("cohortId").asText()).matches("[0-9a-f]{64}");
      assertThat(inheritedBudget.path("sourceBasisSha256").asText()).matches("[0-9a-f]{64}");
      assertThat(inheritedBudget.path("quotaScope").asText()).isNotBlank();
      assertThat(inheritedBudget.path("maxStarts").isIntegralNumber()).isTrue();
      assertThat(inheritedBudget.path("maxConcurrency").isIntegralNumber()).isTrue();
      assertThat(inheritedBudget.path("cohortMaxConcurrency").isIntegralNumber()).isTrue();
      int inheritedMaxStarts = inheritedBudget.path("maxStarts").asInt(-1);
      int inheritedMaxConcurrency = inheritedBudget.path("maxConcurrency").asInt(-1);
      int inheritedCohortMaxConcurrency = inheritedBudget.path("cohortMaxConcurrency").asInt(-1);
      assertThat(inheritedMaxStarts).isPositive();
      assertThat(inheritedMaxConcurrency).isPositive();
      assertThat(inheritedCohortMaxConcurrency).isPositive();
      String inheritedCohortId = inheritedBudget.path("cohortId").asText();
      String inheritedSourceBasisSha256 = inheritedBudget.path("sourceBasisSha256").asText();
      String inheritedQuotaScope = inheritedBudget.path("quotaScope").asText();
      List<String> inheritedEntryIds =
          textValues(inheritedBudget.path("completeGeneratedEntryIds"));
      assertThat(inheritedEntryIds).isNotEmpty();
      assertThat(inheritedEntryIds).allSatisfy(entryId -> assertThat(entryId).isNotBlank());
      PrivateModelJobResultStore inheritedBudgetStore =
          new PrivateModelJobResultStore(
              root.resolve("journal"), AnalysisRunId.parse(localRun), "ontology-single-entry");
      ReadingBudgetBinding inheritedBudgetBinding =
          inheritedBudgetStore.bindOntologyReadingBudget(
              inheritedSourceBasisSha256,
              inheritedEntryIds,
              inheritedMaxStarts,
              inheritedCohortMaxConcurrency);
      assertThat(inheritedBudgetBinding.cohortId()).isEqualTo(inheritedCohortId);
      assertThat(inheritedBudgetBinding.sourceBasisSha256()).isEqualTo(inheritedSourceBasisSha256);
      assertThat(inheritedBudgetBinding.entryIds()).containsExactlyElementsOf(inheritedEntryIds);
      assertThat(inheritedBudgetBinding.maxStarts()).isEqualTo(inheritedMaxStarts);
      assertThat(inheritedBudgetBinding.maxConcurrency()).isEqualTo(inheritedCohortMaxConcurrency);
      ObjectNode budgetBeforeMixedBuild =
          inheritedBudgetStore.ontologyReadingBudget(inheritedBudgetBinding);

      Path mixedCurrentOutputPolicy =
          Path.of(config.path("policies").path("output").asText()).toRealPath();
      Path mixedRefinementOutputPolicy = root.resolve("mixed-refinement-output-policy-v5.json");
      Files.write(mixedRefinementOutputPolicy, Files.readAllBytes(mixedCurrentOutputPolicy));
      ObjectNode mixedRefinementConfig = config.deepCopy();
      mixedRefinementConfig
          .with("policies")
          .put("output", mixedRefinementOutputPolicy.toAbsolutePath().toString());
      Path mixedRefinementConfigFile =
          root.resolve("repository-run-mixed-refinement-config-v5.json");
      Files.write(
          mixedRefinementConfigFile,
          CODEC.encodeCanonical(mixedRefinementConfig).copyToByteArray());
      addScopedV4OutputPolicies(
          mixedRefinementConfigFile,
          new ScopedV4Policy(
              "REPOSITORY_KNOWLEDGE_ONTOLOGY_CATALOG",
              "ontology-refinement-catalog-v2",
              "repository-knowledge-ontology-catalog",
              "application/json",
              "STANDALONE_JSON"),
          new ScopedV4Policy(
              "REPOSITORY_KNOWLEDGE_ONTOLOGY_COVERAGE",
              "ontology-refinement-coverage-v2",
              "repository-knowledge-ontology-coverage",
              "application/json",
              "STANDALONE_JSON"),
          new ScopedV4Policy(
              "REPOSITORY_KNOWLEDGE_ONTOLOGY_REFINEMENT",
              "ontology-refinement-log-v2",
              "repository-knowledge-ontology-refinement",
              "application/x-ndjson",
              "CANONICAL_JSONL"),
          new ScopedV4Policy(
              "REPOSITORY_KNOWLEDGE_ONTOLOGY_SOURCE_MAP",
              "ontology-refinement-source-map-v2",
              "repository-knowledge-ontology-source-map",
              "application/x-ndjson",
              "CANONICAL_JSONL"),
          new ScopedV4Policy(
              "REPOSITORY_KNOWLEDGE_ONTOLOGY_ADMISSION",
              "ontology-refinement-admission-v2",
              "repository-knowledge-ontology-admission",
              "application/json",
              "STANDALONE_JSON"),
          new ScopedV4Policy(
              "REPOSITORY_KNOWLEDGE_ONTOLOGY_CATALOG",
              "ontology-refinement-protected-catalog-v1",
              "repository-knowledge-ontology-catalog",
              "application/json",
              "STANDALONE_JSON"),
          new ScopedV4Policy(
              "REPOSITORY_KNOWLEDGE_ONTOLOGY_COVERAGE",
              "ontology-refinement-protected-coverage-v1",
              "repository-knowledge-ontology-coverage",
              "application/json",
              "STANDALONE_JSON"),
          new ScopedV4Policy(
              "REPOSITORY_KNOWLEDGE_ONTOLOGY_REFINEMENT",
              "ontology-refinement-protected-log-v1",
              "repository-knowledge-ontology-refinement",
              "application/x-ndjson",
              "CANONICAL_JSONL"),
          new ScopedV4Policy(
              "REPOSITORY_KNOWLEDGE_ONTOLOGY_SOURCE_MAP",
              "ontology-refinement-protected-source-map-v1",
              "repository-knowledge-ontology-source-map",
              "application/x-ndjson",
              "CANONICAL_JSONL"),
          new ScopedV4Policy(
              "REPOSITORY_KNOWLEDGE_ONTOLOGY_ADMISSION",
              "ontology-refinement-protected-admission-v1",
              "repository-knowledge-ontology-admission",
              "application/json",
              "STANDALONE_JSON"));

      List<String> mixedReaderFinalTaskRefs =
          typedCatalog.verifiedScopedSelection().finalTaskRefs();
      List<String> sortedMixedReaderFinalTaskRefs =
          mixedReaderFinalTaskRefs.stream().sorted().toList();
      ArrayNode mixedCanonicalFinalTaskRefs = JSON.createArrayNode();
      sortedMixedReaderFinalTaskRefs.forEach(mixedCanonicalFinalTaskRefs::add);
      ObjectNode mixedRefinementPlan = JSON.createObjectNode();
      mixedRefinementPlan.put("schemaVersion", "ontology-refinement-plan-v4");
      mixedRefinementPlan.put("planId", "scoped-mixed-refinement-v4-issued-build");
      mixedRefinementPlan.set(
          "baseCatalogCheckpoint", OntologyPublicationSupport.metadataNode(catalogCheckpoint));
      ObjectNode mixedPlanScope = mixedRefinementPlan.putObject("scope");
      mixedPlanScope.put(
          "fingerprint",
          sha256(CODEC.encodeCanonical(mixedCanonicalFinalTaskRefs).copyToByteArray()));
      mixedPlanScope.set("taskRefs", mixedCanonicalFinalTaskRefs);
      mixedRefinementPlan.putObject("budget").put("maxStarts", 1).put("maxConcurrency", 1);
      mixedRefinementPlan.putNull("privateImport");
      mixedRefinementPlan.putNull("historicalReplay");
      mixedRefinementPlan.putNull("reviewedSupplement");
      mixedRefinementPlan.putNull("recordCorrectionPolicy");
      ArrayNode mixedPlanTasks = mixedRefinementPlan.putArray("tasks");
      ObjectNode mixedTaskEnvelope = mixedPlanTasks.addObject();
      ObjectNode mixedBuildTask = mixedTaskEnvelope.putObject("task");
      String mixedBuildTaskKey = "scoped-mixed-entry-build";
      mixedBuildTask.put("taskKey", mixedBuildTaskKey);
      mixedBuildTask.put("kind", "BUILD");
      mixedBuildTask.put(
          "question", "What source-defined object is represented by this code slice?");
      mixedBuildTask.putArray("scopeTaskRefs").add(mixedSourceTaskRef);
      mixedBuildTask.putArray("candidateMenu");
      mixedBuildTask.putArray("recordKinds").add("objects");
      ObjectNode configuredProvider =
          (ObjectNode) config.path("modelJobs").path("provider").deepCopy();
      mixedBuildTask
          .putObject("modelConfiguration")
          .put("model", configuredProvider.path("model").asText())
          .put("reasoningEffort", configuredProvider.path("reasoningEffort").asText())
          .put("serviceTier", "default")
          .put("fastMode", false);
      ObjectNode mixedSourceAddress = mixedBuildTask.putArray("sourceMenu").addObject();
      for (String field :
          List.of("shortKey", "sourceTaskRef", "sourceKey", "sourceRef", "blockRef")) {
        mixedSourceAddress.set(field, matchingMixedSourceMenuItem.path(field).deepCopy());
      }
      mixedTaskEnvelope.put(
          "sourceMenuReceiptSha256",
          publicMixedSourceMenu.path("sourceMenuReceiptSha256").asText());
      assertThat(fieldNames(mixedTaskEnvelope))
          .containsExactlyInAnyOrder("task", "sourceMenuReceiptSha256");
      assertThat(fieldNames(mixedBuildTask))
          .containsExactlyInAnyOrder(
              "taskKey",
              "kind",
              "question",
              "scopeTaskRefs",
              "candidateMenu",
              "recordKinds",
              "modelConfiguration",
              "sourceMenu");
      assertThat(mixedBuildTask.path("taskKey").asText()).isNotEqualTo(mixedSourceTaskRef);
      assertThat(textValues(mixedBuildTask.path("scopeTaskRefs")))
          .containsExactly(mixedSourceTaskRef);
      assertThat(fieldNames(mixedSourceAddress))
          .containsExactlyInAnyOrder(
              "shortKey", "sourceTaskRef", "sourceKey", "sourceRef", "blockRef");
      assertThat(mixedBuildTask.path("modelConfiguration"))
          .isEqualTo(
              JSON.createObjectNode()
                  .put("model", configuredProvider.path("model").asText())
                  .put("reasoningEffort", configuredProvider.path("reasoningEffort").asText())
                  .put("serviceTier", "default")
                  .put("fastMode", false));
      assertThat(mixedTaskEnvelope.path("sourceMenuReceiptSha256").asText())
          .isEqualTo(publicMixedSourceMenu.path("sourceMenuReceiptSha256").asText());
      assertThat(
              OntologyPublicationSupport.metadataModuleReference(
                  (ObjectNode) mixedRefinementPlan.path("baseCatalogCheckpoint")))
          .isEqualTo(catalogCheckpoint);
      assertThat(fieldNames(mixedRefinementPlan.path("baseCatalogCheckpoint")))
          .containsExactlyInAnyOrder(
              "address", "moduleArtifactRoot", "moduleReceiptId", "moduleReceiptSha256");
      assertThat(
              fieldNames(mixedRefinementPlan.path("baseCatalogCheckpoint").path("moduleReceiptId")))
          .containsExactly("value");
      assertThat(mixedRefinementPlan.toString())
          .doesNotContain("actualInput", "sourceMap", "rawBytes", "sourceBodies");
      assertThat(mixedBuildTask.toString())
          .doesNotContain("actualInput", "rawBytes", "sourceBodies");

      Path mixedRefinementPlanFile = root.resolve("scoped-mixed-refinement-v4-issued-build.json");
      Files.write(
          mixedRefinementPlanFile, CODEC.encodeCanonical(mixedRefinementPlan).copyToByteArray());
      ObjectNode corruptMixedReceiptPlan = mixedRefinementPlan.deepCopy();
      corruptMixedReceiptPlan.put("planId", "scoped-mixed-refinement-v4-corrupt-receipt");
      String issuedMixedReceipt = publicMixedSourceMenu.path("sourceMenuReceiptSha256").asText();
      String corruptMixedReceipt =
          (issuedMixedReceipt.charAt(0) == '0' ? '1' : '0') + issuedMixedReceipt.substring(1);
      ((ObjectNode) corruptMixedReceiptPlan.path("tasks").get(0))
          .put("sourceMenuReceiptSha256", corruptMixedReceipt);
      Path corruptMixedReceiptPlanFile =
          root.resolve("scoped-mixed-refinement-v4-corrupt-receipt.json");
      Files.write(
          corruptMixedReceiptPlanFile,
          CODEC.encodeCanonical(corruptMixedReceiptPlan).copyToByteArray());
      int providerCallsBeforeCorruptMixedReceipt = requestCount(capture);
      Invocation corruptMixedReceiptStart =
          invokeFreshJvmWithTimeout(
              mixedRefinementConfigFile,
              environment,
              "start",
              "--target",
              "ontology-refinement",
              "--refinement-plan",
              corruptMixedReceiptPlanFile.toString());
      assertThat(corruptMixedReceiptStart.exitCode())
          .as(
              "corrupt mixed menu receipt must fail before Provider work: "
                  + corruptMixedReceiptStart.errors())
          .isNotZero();
      assertThat(requestCount(capture)).isEqualTo(providerCallsBeforeCorruptMixedReceipt);

      int providerCallsBeforeMixedStart = requestCount(capture);
      Invocation mixedRefinementStart =
          invokeFreshJvmWithTimeout(
              mixedRefinementConfigFile,
              environment,
              "start",
              "--target",
              "ontology-refinement",
              "--refinement-plan",
              mixedRefinementPlanFile.toString());
      assertThat(mixedRefinementStart.exitCode()).as(mixedRefinementStart.errors()).isZero();
      assertThat(mixedRefinementStart.output()).contains("lifecycleState=QUEUED");
      assertThat(requestCount(capture)).isEqualTo(providerCallsBeforeMixedStart);
      String mixedRefinementRun = runId(mixedRefinementStart);
      PersistedAnalysisRunRequest persistedMixedRefinement =
          reopenRequest(mixedRefinementConfigFile, mixedRefinementRun);
      assertThat(persistedMixedRefinement.request().selectedSourceBasis())
          .isEqualTo(finishedCatalog.request().selectedSourceBasis());
      assertThat(persistedMixedRefinement.request().ontologyInputs().selectedTaskRefs())
          .containsExactlyInAnyOrderElementsOf(sortedMixedReaderFinalTaskRefs);
      ObjectNode mixedFrozen =
          schemaDocuments(root.resolve("journal"), "model-job-execution-config-v12").stream()
              .filter(
                  value ->
                      mixedRefinementPlan.equals(value.path("refinementExecution").path("plan")))
              .findFirst()
              .orElseThrow(() -> new AssertionError("missing mixed v4 refinement freeze"));
      assertThat(mixedFrozen.path("refinementExecution").path("plan"))
          .isEqualTo(mixedRefinementPlan);
      assertThat(mixedFrozen.path("upstreamRefs").path("baseCatalogCheckpoint"))
          .isEqualTo(moduleReferenceJson(catalogCheckpoint));
      assertThat(
              mixedFrozen
                  .path("refinementExecution")
                  .path("executionBinding")
                  .path("serviceTier")
                  .asText())
          .isEqualTo("default");

      Invocation mixedRefinementExecution =
          invokeFreshJvmWithTimeout(
              mixedRefinementConfigFile,
              environment,
              "execute-step",
              "--target",
              "ontology-refinement",
              "--run",
              mixedRefinementRun,
              "--refinement-plan",
              mixedRefinementPlanFile.toString());
      assertThat(mixedRefinementExecution.exitCode())
          .as(mixedRefinementExecution.errors())
          .isZero();
      assertThat(mixedRefinementExecution.output()).contains("lifecycleState=FINISHED");
      assertThat(requestCount(capture)).isEqualTo(providerCallsBeforeMixedStart + 1);
      int mixedProviderRequest = providerCallsBeforeMixedStart + 1;
      List<String> mixedProviderArguments =
          Files.readAllLines(
              capture.resolve("exec-" + mixedProviderRequest + ".args"), StandardCharsets.UTF_8);
      int mixedExecIndex = mixedProviderArguments.indexOf("exec");
      int mixedNormalTierIndex = mixedProviderArguments.indexOf("service_tier=\"default\"");
      int mixedDisableFastModeIndex = mixedProviderArguments.indexOf("--disable");
      assertThat(mixedExecIndex).isGreaterThan(0);
      assertThat(mixedNormalTierIndex).isGreaterThan(mixedExecIndex);
      assertThat(mixedProviderArguments.get(mixedNormalTierIndex - 1)).isEqualTo("--config");
      assertThat(mixedProviderArguments.stream().filter("service_tier=\"default\""::equals).count())
          .isEqualTo(1);
      assertThat(mixedProviderArguments).doesNotContain("service_tier=\"fast\"", "--enable");
      assertThat(mixedProviderArguments.stream().filter("--enable"::equals).count()).isZero();
      assertThat(mixedDisableFastModeIndex).isGreaterThan(mixedNormalTierIndex);
      assertThat(mixedProviderArguments.get(mixedDisableFastModeIndex + 1)).isEqualTo("fast_mode");
      assertThat(mixedProviderArguments.stream().filter("fast_mode"::equals).count()).isEqualTo(1);
      JsonNode mixedProviderInput =
          structuredInput(
              Files.readString(
                  capture.resolve("exec-" + mixedProviderRequest + ".prompt"),
                  StandardCharsets.UTF_8));
      assertThat(fieldNames(mixedProviderInput))
          .containsExactlyInAnyOrder(
              "schemaVersion",
              "taskKey",
              "kind",
              "question",
              "scopeTaskRefs",
              "candidates",
              "recordKinds",
              "sourceBodies",
              "sourceUses");
      assertThat(mixedProviderInput.path("schemaVersion").asText())
          .isEqualTo("ontology-refinement-material-v1");
      assertThat(mixedProviderInput.path("taskKey").asText()).isEqualTo(mixedBuildTaskKey);
      assertThat(mixedProviderInput.path("kind").asText()).isEqualTo("BUILD");
      assertThat(textValues(mixedProviderInput.path("scopeTaskRefs")))
          .containsExactly(mixedSourceTaskRef);
      assertThat(textValues(mixedProviderInput.path("recordKinds"))).containsExactly("objects");
      assertThat(mixedProviderInput.path("sourceBodies")).hasSize(1);
      assertThat(mixedProviderInput.path("sourceUses")).hasSize(1);
      JsonNode mixedPreparedSourceBody = mixedProviderInput.path("sourceBodies").get(0);
      JsonNode mixedPreparedSourceUse = mixedProviderInput.path("sourceUses").get(0);
      assertThat(mixedPreparedSourceBody.path("text").isTextual()).isTrue();
      byte[] mixedPreparedBodyUtf8 =
          mixedPreparedSourceBody.path("text").asText().getBytes(StandardCharsets.UTF_8);
      assertThat(sha256(mixedPreparedBodyUtf8)).isEqualTo(mixedSourceBodySha256);
      assertThat(mixedPreparedBodyUtf8.length).isEqualTo(mixedSourceBodyByteCount);
      assertThat(mixedPreparedSourceUse.path("sourceRef").asText())
          .isEqualTo(matchingMixedSourceMenuItem.path("sourceRef").asText());
      assertThat(textValues(mixedPreparedSourceUse.path("blockRefs")))
          .containsExactly(matchingMixedSourceMenuItem.path("blockRef").asText());
      assertThat(mixedPreparedSourceUse.path("blocks").path(0).path("sourceKey").asText())
          .isEqualTo(matchingMixedSourceMenuItem.path("shortKey").asText());
      assertThat(mixedPreparedSourceUse.path("blocks").path(0).path("blockRef").asText())
          .isEqualTo(matchingMixedSourceMenuItem.path("blockRef").asText());
      assertThat(mixedPreparedSourceUse.path("blocks").path(0).path("bodyRef").asText())
          .isEqualTo(mixedPreparedSourceBody.path("bodyRef").asText());

      JsonNode mixedProviderSchema =
          JSON.readTree(
              Files.readString(
                  capture.resolve("exec-" + mixedProviderRequest + ".schema"),
                  StandardCharsets.UTF_8));
      assertThat(
              mixedProviderSchema.path("properties").path("schemaVersion").path("const").asText())
          .isEqualTo("ontology-refinement-response-v1");
      assertThat(mixedProviderSchema.path("properties").path("taskKey").path("const").asText())
          .isEqualTo(mixedBuildTaskKey);
      JsonNode mixedProviderResponse =
          JSON.readTree(
              Files.readString(
                  capture.resolve("exec-" + mixedProviderRequest + ".response"),
                  StandardCharsets.UTF_8));
      assertThat(mixedProviderResponse.path("schemaVersion").asText())
          .isEqualTo("ontology-refinement-response-v1");
      assertThat(mixedProviderResponse.path("taskKey").asText()).isEqualTo(mixedBuildTaskKey);
      assertThat(mixedProviderResponse.path("objects").isArray()).isTrue();
      assertThat(mixedProviderResponse.path("explicitDecisions").isArray()).isTrue();
      assertThat(mixedProviderResponse.path("readRequests").isArray()).isTrue();
      assertThat(mixedProviderResponse.path("issues").isArray()).isTrue();

      Invocation mixedRefinementInspection =
          invokeFreshJvmWithTimeout(
              mixedRefinementConfigFile,
              environment,
              "inspect",
              "--run",
              mixedRefinementRun,
              "--format",
              "json");
      assertThat(mixedRefinementInspection.exitCode())
          .as(mixedRefinementInspection.errors())
          .isZero();
      JsonNode mixedInspectionResult = commandResult(mixedRefinementInspection);
      assertThat(mixedInspectionResult.path("lifecycleState").asText()).isEqualTo("FINISHED");
      assertThat(mixedInspectionResult.path("outputs").path("checkpoint").path("runId").asText())
          .isEqualTo(mixedRefinementRun);

      ModulePublicationReference mixedRefinedCheckpoint;
      JsonNode mixedRefinedCatalog;
      Object mixedRefinementConfiguration = configuredConfiguration(mixedRefinementConfigFile);
      Object mixedRefinementStores = configuredStores(mixedRefinementConfiguration);
      try (AutoCloseable mixedStores = (AutoCloseable) mixedRefinementStores) {
        RunStoreHandle mixedStore = component(mixedRefinementStores, "store", RunStoreHandle.class);
        AnalysisRunOutput mixedRefinedOutput =
            RunStoreBootstrap.reopenAnalysisRunOutput(
                    mixedStore, AnalysisRunId.parse(mixedRefinementRun))
                .orElseThrow();
        mixedRefinedCheckpoint = mixedRefinedOutput.ontologyOutput().catalogCheckpoint();
        assertThat(mixedRefinedOutput.ontologyOutput().sourceBasis())
            .isEqualTo(finishedCatalog.request().selectedSourceBasis());
        assertThat(mixedRefinedCheckpoint).isNotNull();
        ReopenedModulePublication mixedRefinedPublication =
            component(mixedRefinementStores, "outputModules", CanonicalModuleArtifactStore.class)
                .reopen(mixedRefinedCheckpoint);
        ReopenedModulePublication oldMixedPublication = outputModules.reopen(catalogCheckpoint);
        assertThat(oldMixedPublication.receipt().moduleVersion()).isEqualTo(semantic ? "ontology-use-readings-from-saved-materials" : "v4");
        assertThat(oldMixedPublication.payloads())
            .extracting(payload -> payload.descriptor().fileName())
            .containsExactlyInAnyOrder(
                "ontology-catalog.json",
                "ontology-pair-results.jsonl",
                "ontology-coverage.json",
                "ontology-source-map.jsonl",
                "ontology-admission.json");
        assertThat(mixedRefinedPublication.receipt().moduleVersion()).isEqualTo("v5");
        assertThat(mixedRefinedPublication.receipt().upstreamArtifacts())
            .containsAll(
                oldMixedPublication.receipt().payloadArtifacts().stream()
                    .map(
                        descriptor ->
                            new ArtifactReference(descriptor.artifactId(), descriptor.sha256()))
                    .toList());
        assertThat(mixedRefinedPublication.payloads())
            .extracting(payload -> payload.descriptor().fileName())
            .containsExactlyInAnyOrder(
                "ontology-catalog.json",
                "ontology-refinement.jsonl",
                "ontology-coverage.json",
                "ontology-source-map.jsonl",
                "ontology-admission.json");
        assertThat(mixedRefinedPublication.payloads())
            .extracting(payload -> payload.descriptor().schemaVersion())
            .containsExactlyInAnyOrder(
                "ontology-refinement-catalog-v2",
                "ontology-refinement-log-v2",
                "ontology-refinement-coverage-v2",
                "ontology-refinement-source-map-v2",
                "ontology-refinement-admission-v2");

        Map<String, JsonNode> mixedRefinedDocuments = payloadDocuments(mixedRefinedPublication);
        mixedRefinedCatalog = mixedRefinedDocuments.get("ontology-catalog.json");
        assertThat(mixedRefinedCatalog.path("schemaVersion").asText())
            .isEqualTo("ontology-refinement-catalog-v2");
        assertThat(mixedRefinedCatalog.path("sourceBasis"))
            .isEqualTo(OntologyPublicationSupport.metadataNode(selectedSourceBasis));
        assertThat(mixedRefinedCatalog.path("scope")).isEqualTo(mixedRefinementPlan.path("scope"));
        assertThat(mixedRefinedCatalog.path("baseCheckpoint").path("catalogCheckpoint"))
            .isEqualTo(mixedRefinementPlan.path("baseCatalogCheckpoint"));

        JsonNode retainedMixedRecord = null;
        for (JsonNode candidate :
            mixedRefinedCatalog.path("projectionData").path("candidateRecords")) {
          if (mixedSourceTaskRef.equals(candidate.path("identity").path("taskRef").asText())) {
            retainedMixedRecord = candidate;
            break;
          }
        }
        assertThat(retainedMixedRecord).isNotNull();
        assertThat(retainedMixedRecord.path("record").path("taskRef").asText())
            .isEqualTo(mixedSourceTaskRef);
        assertThat(retainedMixedRecord.path("record").path("payload"))
            .isEqualTo(originalMixedSourceOutcome.path("response"));
        assertThat(textValues(retainedMixedRecord.path("record").path("sourceMapRefs")))
            .contains("canonical-outcome:" + mixedSourceTaskRef);
        assertThat(retainedMixedRecord.path("record").path("responseFingerprint"))
            .isEqualTo(originalMixedSourceOutcome.path("responseFingerprint"));

        JsonNode localPriorDisposition = null;
        JsonNode mixedOwnDisposition = null;
        for (JsonNode disposition :
            mixedRefinedCatalog.path("projectionData").path("taskDispositions")) {
          if (localPriorTaskRef.equals(disposition.path("taskRef").asText())) {
            localPriorDisposition = disposition;
          }
          if (mixedSourceTaskRef.equals(disposition.path("taskRef").asText())) {
            mixedOwnDisposition = disposition;
          }
        }
        assertThat(localPriorDisposition).isNotNull();
        assertThat(localPriorDisposition.path("answerState").asText()).isEqualTo("NOT_IN_STAGE");
        assertThat(localPriorDisposition.has("publishedStatus")).isFalse();
        assertThat(mixedOwnDisposition).isNotNull();
        assertThat(mixedOwnDisposition.path("answerState").asText()).isNotEqualTo("NOT_IN_STAGE");
        assertThat(mixedOwnDisposition.has("publishedStatus")).isTrue();

        JsonNode completedMixedRaw = null;
        Set<String> mixedRawTaskRefs = new TreeSet<>();
        for (JsonNode row : jsonlRecords(mixedRefinedPublication, "ontology-refinement.jsonl")) {
          if (row.path("rawArtifact").path("taskRef").isTextual()) {
            mixedRawTaskRefs.add(row.path("rawArtifact").path("taskRef").asText());
          }
          if (mixedBuildTaskKey.equals(row.path("rawArtifact").path("taskRef").asText())) {
            completedMixedRaw = row.path("rawArtifact");
          }
        }
        assertThat(completedMixedRaw).isNotNull();
        assertThat(completedMixedRaw.path("taskRef").asText()).isEqualTo(mixedBuildTaskKey);
        assertThat(completedMixedRaw.path("diagnostic").asText())
            .isEqualTo("ACTUAL_MODEL_RESPONSE_CAPTURED");
        assertThat(completedMixedRaw.path("rawBytes").asText())
            .isEqualTo(
                new String(
                    CODEC.encodeCanonical(mixedProviderResponse).copyToByteArray(),
                    StandardCharsets.UTF_8));
        assertThat(mixedRawTaskRefs).containsExactly(mixedBuildTaskKey);

        OntologyArtifactReader mixedFreshV5Reader =
            new OntologyArtifactReader(
                component(
                    mixedRefinementStores, "outputModules", CanonicalModuleArtifactStore.class),
                component(
                    mixedRefinementStores,
                    "evidenceSteps",
                    CanonicalAnalysisStepArtifactStore.class),
                outputModules,
                component(
                    mixedRefinementStores, "outputModules", CanonicalModuleArtifactStore.class),
                null,
                org.sourceanalysis.app.adapter.cli.OntologyConfiguredRuntime
                    .scopedProjectionVerifier(store, root.resolve("journal")));
        JsonNode reopenedMixedCatalog =
            mixedFreshV5Reader.reopenScopedRefined(mixedRefinedCheckpoint).toJson();
        ObjectNode expectedMixedEffectiveCatalog = (ObjectNode) mixedRefinedCatalog.deepCopy();
        expectedMixedEffectiveCatalog.remove(List.of("artifactId", "artifactType"));
        ArrayNode expectedMixedRawArtifacts =
            expectedMixedEffectiveCatalog.putArray("rawArtifacts");
        for (JsonNode row : jsonlRecords(mixedRefinedPublication, "ontology-refinement.jsonl")) {
          if (row.path("rawArtifact").isObject()) {
            expectedMixedRawArtifacts.add(row.path("rawArtifact").deepCopy());
          }
        }
        assertThat(CODEC.encodeCanonical(reopenedMixedCatalog).copyToByteArray())
            .containsExactly(
                CODEC.encodeCanonical(expectedMixedEffectiveCatalog).copyToByteArray());
        assertThat(reopenedMixedCatalog.path("projectionData").path("candidateRecords"))
            .isNotEmpty();
        if (protectedCorrection) {
          assertProtectedCorrectionQueuesFromSavedOriginal(
              root,
              capture,
              environment,
              mixedRefinementConfigFile,
              mixedRefinementPlan,
              mixedRefinementRun,
              mixedBuildTask,
              mixedBuildTaskKey,
              mixedSourceTaskRef,
              matchingMixedSourceMenuItem,
              mixedProviderInput,
              mixedProviderResponse,
              catalogCheckpoint,
              mixedRefinedCheckpoint,
              mixedRefinedPublication,
              reopenedMixedCatalog,
              finishedCatalog.request().selectedSourceBasis(),
              executeProtectedCorrection);
        }
      }

      Invocation mixedSourceMapArtifact =
          invokeFreshJvmWithTimeout(
              mixedRefinementConfigFile,
              environment,
              "artifact",
              "--run",
              mixedRefinementRun,
              "--key",
              "ONTOLOGY_SOURCE_MAP",
              "--max-bytes",
              "16000000");
      assertThat(mixedSourceMapArtifact.exitCode()).as(mixedSourceMapArtifact.errors()).isZero();
      JsonNode retainedMixedSourceMap = null;
      for (String line : mixedSourceMapArtifact.output().lines().toList()) {
        if (line.isBlank()) continue;
        JsonNode row = JSON.readTree(line);
        if (("canonical-outcome:" + mixedSourceTaskRef).equals(row.path("ref").asText())) {
          retainedMixedSourceMap = row.path("value");
          break;
        }
      }
      assertThat(retainedMixedSourceMap).isEqualTo(originalMixedSourceMap);

      Invocation mixedCatalogArtifact =
          invokeFreshJvmWithTimeout(
              mixedRefinementConfigFile,
              environment,
              "artifact",
              "--run",
              mixedRefinementRun,
              "--key",
              "ONTOLOGY_CATALOG",
              "--max-bytes",
              "16000000");
      assertThat(mixedCatalogArtifact.exitCode()).as(mixedCatalogArtifact.errors()).isZero();
      assertThat(mixedCatalogArtifact.output())
          .contains("ontology-refinement-catalog-v2", mixedSourceTaskRef, localPriorTaskRef);
      Invocation mixedHtmlArtifact =
          invokeFreshJvmWithTimeout(
              mixedRefinementConfigFile,
              environment,
              "artifact",
              "--run",
              mixedRefinementRun,
              "--key",
              "ONTOLOGY_VIEW_HTML",
              "--max-bytes",
              "16000000");
      assertThat(mixedHtmlArtifact.exitCode()).as(mixedHtmlArtifact.errors()).isZero();
      assertThat(mixedHtmlArtifact.output())
          .startsWith("<!doctype html>")
          .contains(
              "有效目录版本：ontology-refinement-catalog-v2",
              "基础目录结果：" + catalogCheckpoint.moduleReceiptId().value(),
              "<script id=\"refined-ontology-data\" type=\"application/json\">");
      Invocation preservedMixedCatalog =
          invokeFreshJvmWithTimeout(
              fixture.configFile(),
              environment,
              "artifact",
              "--run",
              catalogRun,
              "--key",
              "ONTOLOGY_CATALOG",
              "--max-bytes",
              "16000000");
      assertThat(preservedMixedCatalog.exitCode()).as(preservedMixedCatalog.errors()).isZero();
      assertThat(preservedMixedCatalog.output())
          .contains(semanticUseSchema("ontology-use-catalog-v2", semantic), "MIXED_CATALOG", mixedSourceTaskRef);

      PrivateModelJobResultStore postMixedBudgetStore =
          new PrivateModelJobResultStore(
              root.resolve("journal"),
              AnalysisRunId.parse(mixedRefinementRun),
              "ontology-refinement");
      ReadingBudgetBinding postMixedBudgetBinding =
          postMixedBudgetStore.bindOntologyReadingBudget(
              inheritedSourceBasisSha256,
              inheritedEntryIds,
              inheritedMaxStarts,
              inheritedCohortMaxConcurrency);
      assertThat(postMixedBudgetBinding.cohortId()).isEqualTo(inheritedCohortId);
      assertThat(postMixedBudgetBinding.sourceBasisSha256()).isEqualTo(inheritedSourceBasisSha256);
      assertThat(postMixedBudgetBinding.entryIds()).containsExactlyElementsOf(inheritedEntryIds);
      assertThat(postMixedBudgetBinding.maxStarts()).isEqualTo(inheritedMaxStarts);
      assertThat(postMixedBudgetBinding.maxConcurrency()).isEqualTo(inheritedCohortMaxConcurrency);
      ObjectNode budgetAfterMixedBuild =
          postMixedBudgetStore.ontologyReadingBudget(postMixedBudgetBinding);
      assertThat(budgetBeforeMixedBuild.path("inFlight").asInt()).isZero();
      int expectedNewStarts = executeProtectedCorrection ? 2 : 1;
      assertThat(budgetAfterMixedBuild.path("reservedStarts").asInt())
          .isEqualTo(budgetBeforeMixedBuild.path("reservedStarts").asInt() + expectedNewStarts);
      assertThat(budgetAfterMixedBuild.path("observedStarts").asInt())
          .isEqualTo(budgetBeforeMixedBuild.path("observedStarts").asInt() + expectedNewStarts);
      assertThat(budgetAfterMixedBuild.path("inFlight").asInt()).isZero();

      JsonNode verifiedMixedScope = mixedFrozen.path("refinementExecution").path("verifiedScope");
      assertThat(verifiedMixedScope.isObject()).isTrue();
      assertThat(verifiedMixedScope.has("journalDirectory")).isFalse();
      assertThat(verifiedMixedScope.path("receiptSha256").asText())
          .isEqualTo(typedCatalog.verifiedScopedSelection().scopeReceiptSha256());
      assertThat(textValues(verifiedMixedScope.path("finalTaskRefs")))
          .containsExactlyElementsOf(sortedMixedReaderFinalTaskRefs);
      assertThat(textValues(verifiedMixedScope.path("stageTaskRefs")))
          .containsExactlyElementsOf(verifiedStageRefs);
      assertThat(verifiedMixedScope.path("readingKind").isNull()).isTrue();
      assertThat(verifiedMixedScope.path("cohortId").asText()).isEqualTo(inheritedCohortId);
      assertThat(verifiedMixedScope.path("sourceBasisSha256").asText())
          .isEqualTo(inheritedSourceBasisSha256);
      assertThat(textValues(verifiedMixedScope.path("completeGeneratedEntryIds")))
          .containsExactlyElementsOf(inheritedEntryIds);
      assertThat(verifiedMixedScope.path("maxStarts").asInt()).isEqualTo(inheritedMaxStarts);
      assertThat(verifiedMixedScope.path("maxConcurrency").asInt())
          .isEqualTo(inheritedMaxConcurrency);
      assertThat(verifiedMixedScope.path("quotaScope").asText()).isEqualTo(inheritedQuotaScope);
      assertThat(verifiedMixedScope.path("cohortMaxConcurrency").asInt())
          .isEqualTo(inheritedCohortMaxConcurrency);
    }
  }

  private void assertProtectedCorrectionQueuesFromSavedOriginal(
      Path root,
      Path capture,
      Map<String, String> environment,
      Path mixedRefinementConfigFile,
      ObjectNode mixedRefinementPlan,
      String mixedRefinementRun,
      ObjectNode mixedBuildTask,
      String mixedBuildTaskKey,
      String mixedSourceTaskRef,
      JsonNode matchingMixedSourceMenuItem,
      JsonNode mixedProviderInput,
      JsonNode mixedProviderResponse,
      ModulePublicationReference baseV4Checkpoint,
      ModulePublicationReference mixedRefinedCheckpoint,
      ReopenedModulePublication mixedRefinedPublication,
      JsonNode reopenedMixedCatalog,
      SelectedSourceBasis selectedSourceBasis,
      boolean executeProtectedCorrection)
      throws Exception {
    assertThat(mixedRefinedPublication.receipt().moduleVersion()).isEqualTo("v5");
    ObjectNode response = (ObjectNode) mixedProviderResponse;
    assertThat(response.path("schemaVersion").asText())
        .isEqualTo("ontology-refinement-response-v1");
    assertThat(response.path("taskKey").asText()).isEqualTo(mixedBuildTaskKey);
    assertThat(response.path("objects")).hasSize(2);
    ObjectNode originalRecord = (ObjectNode) response.path("objects").get(0).deepCopy();
    ObjectNode siblingRecord = (ObjectNode) response.path("objects").get(1).deepCopy();
    String originalRecordKey = originalRecord.path("key").asText();
    String siblingRecordKey = siblingRecord.path("key").asText();
    assertThat(originalRecordKey).isNotBlank().isNotEqualTo(siblingRecordKey);
    assertThat(originalRecordKey).startsWith("synthetic.mixed.protected.");
    assertThat(siblingRecordKey).startsWith("synthetic.mixed.protected.");
    assertThat(originalRecordKey).doesNotContain("response-local:");
    assertThat(siblingRecordKey).doesNotContain("response-local:");

    String preparedSourceKey =
        mixedProviderInput
            .path("sourceUses")
            .path(0)
            .path("blocks")
            .path(0)
            .path("sourceKey")
            .asText();
    String sourceText = mixedProviderInput.path("sourceBodies").path(0).path("text").asText();
    assertThat(preparedSourceKey).isNotBlank();
    assertThat(sourceText).isNotBlank();
    String sourceQuote = sourceText.substring(0, Math.min(48, sourceText.length()));
    for (JsonNode record : response.path("objects")) {
      assertThat(record.path("support")).hasSize(1);
      assertThat(record.path("support").path(0).path("sourceKey").asText())
          .isEqualTo(preparedSourceKey);
      assertThat(sourceText).contains(record.path("support").path(0).path("quote").asText());
      assertThat(record.path("support").path(0).path("quote").asText()).isEqualTo(sourceQuote);
    }

    for (JsonNode record : reopenedMixedCatalog.path("objects")) {
      if (!Set.of(originalRecordKey, siblingRecordKey).contains(record.path("key").asText())) {
        continue;
      }
      assertThat(record.path("candidateState").asText()).isEqualTo("CANDIDATE");
      assertThat(record.path("adoptionState").asText()).isEqualTo("NOT_ADOPTED");
      assertThat(record.path("adopted").asBoolean()).isFalse();
      assertThat(record.path("formallyAdmitted").asBoolean()).isFalse();
    }
    assertThat(reopenedMixedCatalog.path("objects").findValuesAsText("key"))
        .contains(originalRecordKey, siblingRecordKey);
    List<String> retainedGeneratedKeys = new ArrayList<>();
    for (JsonNode record : reopenedMixedCatalog.path("objects")) {
      if (Set.of(originalRecordKey, siblingRecordKey).contains(record.path("key").asText())) {
        retainedGeneratedKeys.add(record.path("key").asText());
      }
    }
    assertThat(retainedGeneratedKeys)
        .containsExactlyInAnyOrder(originalRecordKey, siblingRecordKey);
    assertThat(reopenedMixedCatalog.path("metadata").path("adoptionState").asText())
        .isEqualTo("NOT_ADOPTED");

    String sourceBasisKey = OntologyPublicationSupport.sourceKeyFor(selectedSourceBasis);

    PrivateModelJobResultStore originalStore =
        new PrivateModelJobResultStore(
            root.resolve("journal"),
            AnalysisRunId.parse(mixedRefinementRun),
            "ontology-refinement");
    ObjectNode started = originalStore.readOntologyStarted(mixedBuildTaskKey).orElseThrow();
    ObjectNode outcome = originalStore.readOntologyOutcome(mixedBuildTaskKey).orElseThrow();
    var rawCapture = originalStore.readOntologyRaw(mixedBuildTaskKey).orElseThrow();
    assertThat(started.path("schemaVersion").asText()).isEqualTo("ontology-refinement-started-v1");
    assertThat(started.path("taskKey").asText()).isEqualTo(mixedBuildTaskKey);
    assertThat(started.path("inputFingerprint").asText())
        .isEqualTo(outcome.path("metadata").path("inputFingerprint").asText());
    assertThat(outcome.path("taskKey").asText()).isEqualTo(mixedBuildTaskKey);
    assertThat(outcome.path("kind").asText()).isEqualTo("BUILD");
    assertThat(outcome.path("response")).isEqualTo(response);
    assertThat(outcome.path("metadata").path("requestStarted").asBoolean()).isTrue();
    assertThat(outcome.path("metadata").path("requestEnded").asBoolean()).isTrue();
    assertThat(outcome.path("metadata").path("structureValid").asBoolean()).isTrue();
    assertThat(outcome.path("metadata").path("frozenTask")).isEqualTo(mixedBuildTask);
    assertThat(rawCapture.status().name()).isEqualTo("COMPLETE");
    assertThat(rawCapture.capturedUtf8()).isNotNull();
    byte[] rawBytes = rawCapture.capturedUtf8().copyToByteArray();
    assertThat(rawBytes).containsExactly(CODEC.encodeCanonical(response).copyToByteArray());
    assertThat(reopenedMixedCatalog.path("rawArtifacts").findValuesAsText("taskRef"))
        .contains(mixedBuildTaskKey);
    assertThat(reopenedMixedCatalog.path("rawArtifacts").findValuesAsText("rawBytes"))
        .contains(new String(rawBytes, StandardCharsets.UTF_8));

    JsonNode savedOriginalObject = null;
    JsonNode savedSiblingObject = null;
    for (JsonNode record : reopenedMixedCatalog.path("objects")) {
      if (originalRecordKey.equals(record.path("key").asText())) {
        savedOriginalObject = record.deepCopy();
      }
      if (siblingRecordKey.equals(record.path("key").asText())) {
        savedSiblingObject = record.deepCopy();
      }
    }
    assertThat(savedOriginalObject)
        .as("saved BUILD original object must be retained by (objects,key)")
        .isNotNull();
    assertThat(savedSiblingObject)
        .as("saved BUILD sibling object must be retained by (objects,key)")
        .isNotNull();

    JsonNode savedOriginalRawRow =
        jsonlRecords(mixedRefinedPublication, "ontology-refinement.jsonl").stream()
            .filter(
                row ->
                    "RAW_ARTIFACT".equals(row.path("recordKind").asText())
                        && mixedBuildTaskKey.equals(
                            row.path("rawArtifact").path("taskRef").asText()))
            .findFirst()
            .orElseThrow(() -> new AssertionError("missing saved BUILD raw row"));
    JsonNode savedOriginalSourceRow =
        jsonlRecords(mixedRefinedPublication, "ontology-source-map.jsonl").stream()
            .filter(
                row ->
                    "SOURCE_MAP".equals(row.path("recordKind").asText())
                        && ("canonical-outcome:" + mixedSourceTaskRef)
                            .equals(row.path("ref").asText()))
            .findFirst()
            .orElseThrow(() -> new AssertionError("missing saved BUILD source row"));
    // The canonical first-layer outcome and the private BUILD reading have distinct source maps.
    assertThat(savedOriginalSourceRow.path("value").isObject()).isTrue();
    assertThat(outcome.path("metadata").path("sourceMap").isObject()).isTrue();

    String originalPreimageSha256 = sha256(CODEC.encodeCanonical(originalRecord).copyToByteArray());
    String stableIdentity =
        correctionStableIdentity(
            sourceBasisKey,
            mixedBuildTaskKey,
            "objects",
            originalRecordKey,
            originalPreimageSha256);
    ObjectNode policy =
        protectedCorrectionPolicy(
            sourceBasisKey,
            preparedSourceKey,
            mixedBuildTaskKey,
            mixedSourceTaskRef,
            matchingMixedSourceMenuItem,
            mixedProviderInput,
            outcome.path("metadata").path("sourceMap"),
            mixedBuildTask,
            originalRecord,
            originalRecordKey,
            originalPreimageSha256,
            stableIdentity,
            mixedRefinedCheckpoint,
            mixedRefinementRun,
            started,
            outcome,
            rawBytes,
            sourceQuote);
    assertThat(policy.path("schemaVersion").asText())
        .isEqualTo("ontology-record-correction-policy-v3");
    assertThat(fieldNames(policy))
        .containsExactlyInAnyOrder("schemaVersion", "sourceBasisKey", "targets");
    ObjectNode target = (ObjectNode) policy.path("targets").get(0);
    assertThat(fieldNames(target))
        .containsExactlyInAnyOrder(
            "stableIdentity",
            "originalTaskKey",
            "category",
            "recordKey",
            "recordPath",
            "originalPreimageSha256",
            "lockedFields",
            "allowedPatchFields",
            "recipes",
            "historicalAttempts",
            "originalBuildReceipt");
    assertThat(target.path("stableIdentity").asText()).isEqualTo(stableIdentity);
    assertThat(target.path("originalTaskKey").asText()).isEqualTo(mixedBuildTaskKey);
    assertThat(target.path("category").asText()).isEqualTo("objects");
    assertThat(target.path("recordKey").asText()).isEqualTo(originalRecordKey);
    assertThat(target.path("recordPath").isNull()).isTrue();
    assertThat(target.path("originalPreimageSha256").asText()).isEqualTo(originalPreimageSha256);
    assertThat(target.path("historicalAttempts")).isEmpty();
    assertThat(target.path("recipes")).hasSize(1);
    ObjectNode recipe = (ObjectNode) target.path("recipes").get(0);
    assertThat(fieldNames(recipe))
        .containsExactlyInAnyOrder(
            "round",
            "taskTemplate",
            "actualInput",
            "sourceMap",
            "requiredSourceBlocks",
            "namedErrors");
    assertThat(fieldNames(recipe.path("taskTemplate")))
        .containsExactlyInAnyOrder(
            "taskKey",
            "kind",
            "question",
            "scopeTaskRefs",
            "candidateMenu",
            "sourceMenu",
            "recordKinds",
            "modelConfiguration",
            "targetKind",
            "targetKey",
            "preimageSha256",
            "allowedFields",
            "namedErrors",
            "round");
    assertThat(recipe.path("taskTemplate").path("kind").asText()).isEqualTo("PATCH");
    assertThat(recipe.path("taskTemplate").path("modelConfiguration"))
        .isEqualTo(mixedBuildTask.path("modelConfiguration"));
    assertThat(recipe.path("sourceMap")).isEqualTo(outcome.path("metadata").path("sourceMap"));
    assertThat(recipe.path("requiredSourceBlocks")).hasSize(1);
    assertThat(fieldNames(target.path("originalBuildReceipt")))
        .containsExactlyInAnyOrder(
            "priorV5Checkpoint",
            "priorRunId",
            "taskKey",
            "startedSha256",
            "inputFingerprint",
            "outcomeSha256",
            "rawSha256");
    assertThat(target.path("originalBuildReceipt").path("priorV5Checkpoint"))
        .isEqualTo(moduleReferenceJson(mixedRefinedCheckpoint));
    assertThat(mixedRefinedCheckpoint.address()).isInstanceOf(AnalysisStepModuleAddress.class);
    assertThat(((AnalysisStepModuleAddress) mixedRefinedCheckpoint.address()).runId().value())
        .isEqualTo(mixedRefinementRun);
    assertThat(target.path("originalBuildReceipt").path("priorRunId").asText())
        .isEqualTo(mixedRefinementRun);
    assertThat(target.path("originalBuildReceipt").path("taskKey").asText())
        .isEqualTo(mixedBuildTaskKey);
    assertThat(target.path("originalBuildReceipt").path("startedSha256").asText())
        .isEqualTo(sha256(CODEC.encodeCanonical(started).copyToByteArray()));
    assertThat(target.path("originalBuildReceipt").path("inputFingerprint").asText())
        .isEqualTo(outcome.path("metadata").path("inputFingerprint").asText());
    assertThat(target.path("originalBuildReceipt").path("outcomeSha256").asText())
        .isEqualTo(sha256(CODEC.encodeCanonical(outcome).copyToByteArray()));
    assertThat(target.path("originalBuildReceipt").path("rawSha256").asText())
        .isEqualTo(sha256(rawBytes));

    Path policyFile = root.resolve("ontology-record-correction-policy-v3.json");
    byte[] policyBytes = CODEC.encodeCanonical(policy).copyToByteArray();
    Files.write(policyFile, policyBytes);
    String policySha256 = sha256(policyBytes);
    ObjectNode correctionPlan = mixedRefinementPlan.deepCopy();
    correctionPlan.put("planId", "scoped-mixed-refinement-v4-protected-correction");
    correctionPlan.putNull("privateImport");
    correctionPlan.putNull("historicalReplay");
    correctionPlan.putNull("reviewedSupplement");
    correctionPlan
        .putObject("recordCorrectionPolicy")
        .put("path", policyFile.toAbsolutePath().toString())
        .put("sha256", policySha256);
    correctionPlan.putArray("tasks");
    Path correctionPlanFile = root.resolve("scoped-mixed-refinement-v4-protected-correction.json");
    byte[] correctionPlanBytes = CODEC.encodeCanonical(correctionPlan).copyToByteArray();
    Files.write(correctionPlanFile, correctionPlanBytes);
    assertThat(correctionPlan.path("recordCorrectionPolicy").path("path").asText())
        .isEqualTo(policyFile.toAbsolutePath().toString());
    assertThat(correctionPlan.path("recordCorrectionPolicy").path("sha256").asText())
        .isEqualTo(policySha256);
    assertThat(correctionPlan.path("privateImport").isNull()).isTrue();
    assertThat(correctionPlan.path("historicalReplay").isNull()).isTrue();
    assertThat(correctionPlan.path("reviewedSupplement").isNull()).isTrue();
    assertThat(correctionPlan.path("tasks")).isEmpty();

    int providerCallsBeforeProtectedStart = requestCount(capture);
    Invocation protectedStart =
        invokeFreshJvmWithTimeout(
            mixedRefinementConfigFile,
            environment,
            "start",
            "--target",
            "ontology-refinement",
            "--refinement-plan",
            correctionPlanFile.toString());
    assertThat(protectedStart.exitCode()).as(protectedStart.errors()).isZero();
    assertThat(protectedStart.output()).contains("lifecycleState=QUEUED");
    assertThat(requestCount(capture))
        .as("protected correction start must not launch another Provider request")
        .isEqualTo(providerCallsBeforeProtectedStart);

    if (executeProtectedCorrection) {
      String protectedRun = runId(protectedStart);
      int providerCallsBeforeProtectedExecution = requestCount(capture);
      String protectedPatchTaskKey = "record-correction-" + stableIdentity + "-r1";
      environment.put(
          "P11_CONFIGURED_FAKE_SOURCE_CONSTRAINED_PATCH_TASK_KEY", protectedPatchTaskKey);
      Invocation protectedExecution =
          invokeFreshJvmWithTimeout(
              mixedRefinementConfigFile,
              environment,
              "execute-step",
              "--target",
              "ontology-refinement",
              "--run",
              protectedRun,
              "--refinement-plan",
              correctionPlanFile.toString());
      assertThat(protectedExecution.exitCode()).as(protectedExecution.errors()).isZero();
      assertThat(protectedExecution.output()).contains("lifecycleState=FINISHED");
      int providerCallsAfterProtectedExecution = requestCount(capture);
      assertThat(providerCallsAfterProtectedExecution)
          .as("protected correction must issue exactly one PATCH request")
          .isEqualTo(providerCallsBeforeProtectedExecution + 1);
      int protectedPatchRequest = providerCallsBeforeProtectedExecution + 1;
      List<String> protectedPatchArguments =
          Files.readAllLines(
              capture.resolve("exec-" + protectedPatchRequest + ".args"), StandardCharsets.UTF_8);
      int protectedPatchExecIndex = protectedPatchArguments.indexOf("exec");
      int protectedPatchNormalTierIndex =
          protectedPatchArguments.indexOf("service_tier=\"default\"");
      int protectedPatchDisableFastModeIndex = protectedPatchArguments.indexOf("--disable");
      assertThat(protectedPatchExecIndex).isGreaterThan(0);
      assertThat(protectedPatchNormalTierIndex).isGreaterThan(protectedPatchExecIndex);
      assertThat(protectedPatchArguments.get(protectedPatchNormalTierIndex - 1))
          .isEqualTo("--config");
      assertThat(
              protectedPatchArguments.stream().filter("service_tier=\"default\""::equals).count())
          .isEqualTo(1);
      assertThat(protectedPatchArguments).doesNotContain("service_tier=\"fast\"", "--enable");
      assertThat(protectedPatchArguments.stream().filter("--enable"::equals).count()).isZero();
      assertThat(protectedPatchDisableFastModeIndex).isGreaterThan(protectedPatchNormalTierIndex);
      assertThat(protectedPatchArguments.get(protectedPatchDisableFastModeIndex + 1))
          .isEqualTo("fast_mode");
      assertThat(protectedPatchArguments.stream().filter("fast_mode"::equals).count()).isEqualTo(1);

      JsonNode protectedPatchInput =
          structuredInput(
              Files.readString(
                  capture.resolve("exec-" + protectedPatchRequest + ".prompt"),
                  StandardCharsets.UTF_8));
      assertThat(fieldNames(protectedPatchInput))
          .containsExactlyInAnyOrder(
              "schemaVersion",
              "taskKey",
              "kind",
              "question",
              "scopeTaskRefs",
              "candidates",
              "recordKinds",
              "sourceBodies",
              "sourceUses",
              "patch");
      assertThat(protectedPatchInput.path("schemaVersion").asText())
          .isEqualTo("ontology-refinement-material-v1");
      assertThat(protectedPatchInput.path("taskKey").asText()).isEqualTo(protectedPatchTaskKey);
      assertThat(protectedPatchInput.path("kind").asText()).isEqualTo("PATCH");
      assertThat(protectedPatchInput.path("sourceBodies"))
          .isEqualTo(mixedProviderInput.path("sourceBodies"));
      assertThat(protectedPatchInput.path("sourceUses"))
          .isEqualTo(mixedProviderInput.path("sourceUses"));
      JsonNode protectedPatchSourceUse = protectedPatchInput.path("sourceUses").path(0);
      assertThat(protectedPatchSourceUse.path("sourceRef").asText())
          .isEqualTo(matchingMixedSourceMenuItem.path("sourceRef").asText());
      assertThat(textValues(protectedPatchSourceUse.path("blockRefs")))
          .containsExactly(matchingMixedSourceMenuItem.path("blockRef").asText());
      assertThat(protectedPatchSourceUse.path("blocks").path(0).path("sourceKey").asText())
          .isEqualTo(matchingMixedSourceMenuItem.path("shortKey").asText());
      assertThat(protectedPatchSourceUse.path("blocks").path(0).path("blockRef").asText())
          .isEqualTo(matchingMixedSourceMenuItem.path("blockRef").asText());
      JsonNode protectedPatchInputPatch = protectedPatchInput.path("patch");
      assertThat(fieldNames(protectedPatchInputPatch))
          .containsExactlyInAnyOrder(
              "targetKind", "targetKey", "preimageSha256", "allowedFields", "namedErrors", "round");
      assertThat(protectedPatchInputPatch.path("targetKind").asText()).isEqualTo("objects");
      assertThat(protectedPatchInputPatch.path("targetKey").asText()).isEqualTo(originalRecordKey);
      assertThat(textValues(protectedPatchInputPatch.path("allowedFields")))
          .containsExactly("meaning");
      assertThat(protectedPatchInputPatch.path("round").asInt()).isEqualTo(1);

      JsonNode protectedPatchSchema =
          JSON.readTree(
              Files.readString(
                  capture.resolve("exec-" + protectedPatchRequest + ".schema"),
                  StandardCharsets.UTF_8));
      assertThat(fieldNames(protectedPatchSchema.path("properties")))
          .containsExactlyInAnyOrder("schemaVersion", "taskKey", "patch", "readRequests", "issues");
      assertThat(textValues(protectedPatchSchema.path("required")))
          .containsExactlyInAnyOrder("schemaVersion", "taskKey", "patch", "readRequests", "issues");
      assertThat(
              fieldNames(protectedPatchSchema.path("properties").path("patch").path("properties")))
          .containsExactlyInAnyOrder("meaning", "support");
      assertThat(textValues(protectedPatchSchema.path("properties").path("patch").path("required")))
          .containsExactlyInAnyOrder("meaning", "support");

      Invocation protectedInspection =
          invokeFreshJvmWithTimeout(
              mixedRefinementConfigFile,
              environment,
              "inspect",
              "--run",
              protectedRun,
              "--format",
              "json");
      assertThat(protectedInspection.exitCode()).as(protectedInspection.errors()).isZero();
      JsonNode protectedInspectionResult = commandResult(protectedInspection);
      assertThat(protectedInspectionResult.path("lifecycleState").asText()).isEqualTo("FINISHED");
      assertThat(
              protectedInspectionResult.path("outputs").path("checkpoint").path("runId").asText())
          .isEqualTo(protectedRun);

      Invocation protectedCatalogArtifact =
          invokeFreshJvmWithTimeout(
              mixedRefinementConfigFile,
              environment,
              "artifact",
              "--run",
              protectedRun,
              "--key",
              "ONTOLOGY_CATALOG",
              "--max-bytes",
              "16000000");
      assertThat(protectedCatalogArtifact.exitCode())
          .as(protectedCatalogArtifact.errors())
          .isZero();
      JsonNode protectedCatalog = JSON.readTree(protectedCatalogArtifact.output());
      JsonNode protectedOriginalObject = null;
      JsonNode protectedSiblingObject = null;
      for (JsonNode record : protectedCatalog.path("objects")) {
        if (originalRecordKey.equals(record.path("key").asText())) {
          protectedOriginalObject = record;
        }
        if (siblingRecordKey.equals(record.path("key").asText())) {
          protectedSiblingObject = record;
        }
      }
      assertThat(protectedOriginalObject)
          .as("executed correction must retain the original BUILD object by (objects,key)")
          .isNotNull();
      assertThat(protectedOriginalObject.path("key")).isEqualTo(savedOriginalObject.path("key"));
      assertThat(protectedOriginalObject.path("identity"))
          .isEqualTo(savedOriginalObject.path("identity"));
      assertThat(protectedSiblingObject)
          .as("executed correction must retain the sibling BUILD object by (objects,key)")
          .isEqualTo(savedSiblingObject);
      assertThat(protectedOriginalObject.path("meaning"))
          .as("the protected correction remains a review proposal, not a silent object mutation")
          .isEqualTo(savedOriginalObject.path("meaning"));

      List<JsonNode> protectedRawRows;
      Object protectedRawConfiguration = configuredConfiguration(mixedRefinementConfigFile);
      Object protectedRawStores = configuredStores(protectedRawConfiguration);
      try (AutoCloseable openedProtectedRawStores = (AutoCloseable) protectedRawStores) {
        RunStoreHandle protectedRawRunStore =
            component(protectedRawStores, "store", RunStoreHandle.class);
        CanonicalModuleArtifactStore protectedRawModules =
            component(protectedRawStores, "outputModules", CanonicalModuleArtifactStore.class);
        AnalysisRunOutput protectedRawOutput =
            RunStoreBootstrap.reopenAnalysisRunOutput(
                    protectedRawRunStore, AnalysisRunId.parse(protectedRun))
                .orElseThrow();
        ReopenedModulePublication protectedRawPublication =
            protectedRawModules.reopen(protectedRawOutput.ontologyOutput().catalogCheckpoint());
        assertThat(protectedRawPublication.receipt().moduleVersion()).isEqualTo("v6");
        protectedRawRows =
            jsonlRecords(protectedRawPublication, OntologyCatalogPublisher.REFINEMENT_FILE);
      }
      ObjectNode expectedSavedOriginalRawRow = (ObjectNode) savedOriginalRawRow.deepCopy();
      expectedSavedOriginalRawRow.put("schemaVersion", "ontology-refinement-protected-log-v1");
      assertThat(protectedRawRows).contains(expectedSavedOriginalRawRow);
      JsonNode protectedPatchRawRow = null;
      for (JsonNode row : protectedRawRows) {
        if (protectedPatchTaskKey.equals(row.path("rawArtifact").path("taskRef").asText())) {
          protectedPatchRawRow = row;
          break;
        }
      }
      assertThat(protectedPatchRawRow)
          .as("private refinement raw must retain the actual PATCH response")
          .isNotNull();
      assertThat(protectedPatchRawRow.path("rawArtifact").path("diagnostic").asText())
          .isEqualTo("ACTUAL_MODEL_RESPONSE_CAPTURED");
      JsonNode protectedPatchResponse =
          JSON.readTree(protectedPatchRawRow.path("rawArtifact").path("rawBytes").asText());
      assertThat(fieldNames(protectedPatchResponse))
          .containsExactlyInAnyOrder("schemaVersion", "taskKey", "patch", "readRequests", "issues");
      assertThat(protectedPatchResponse.path("schemaVersion").asText())
          .isEqualTo("ontology-refinement-response-v1");
      assertThat(protectedPatchResponse.path("taskKey").asText()).isEqualTo(protectedPatchTaskKey);
      assertThat(protectedPatchResponse.path("readRequests")).isEmpty();
      assertThat(protectedPatchResponse.path("issues")).isEmpty();
      assertThat(fieldNames(protectedPatchResponse.path("patch")))
          .containsExactlyInAnyOrder("meaning", "support");
      String protectedPatchMeaning = protectedPatchResponse.path("patch").path("meaning").asText();
      assertThat(protectedPatchMeaning)
          .isNotBlank()
          .isNotEqualTo(savedOriginalObject.path("meaning").asText());
      assertThat(protectedPatchResponse.path("patch").path("support")).hasSize(1);
      assertThat(
              protectedPatchResponse
                  .path("patch")
                  .path("support")
                  .path(0)
                  .path("sourceKey")
                  .asText())
          .isEqualTo(protectedPatchSourceUse.path("blocks").path(0).path("sourceKey").asText());
      String protectedPatchQuote =
          protectedPatchResponse.path("patch").path("support").path(0).path("quote").asText();
      assertThat(protectedPatchQuote).isNotBlank();
      assertThat(protectedPatchInput.path("sourceBodies").path(0).path("text").asText())
          .contains(protectedPatchQuote);

      Invocation protectedSourceMapArtifact =
          invokeFreshJvmWithTimeout(
              mixedRefinementConfigFile,
              environment,
              "artifact",
              "--run",
              protectedRun,
              "--key",
              "ONTOLOGY_SOURCE_MAP",
              "--max-bytes",
              "16000000");
      assertThat(protectedSourceMapArtifact.exitCode())
          .as(protectedSourceMapArtifact.errors())
          .isZero();
      List<JsonNode> protectedSourceRows = new ArrayList<>();
      for (String line : protectedSourceMapArtifact.output().lines().toList()) {
        if (!line.isBlank()) protectedSourceRows.add(JSON.readTree(line));
      }
      ObjectNode expectedSavedOriginalSourceRow = (ObjectNode) savedOriginalSourceRow.deepCopy();
      expectedSavedOriginalSourceRow.put(
          "schemaVersion", "ontology-refinement-protected-source-map-v1");
      assertThat(protectedSourceRows).contains(expectedSavedOriginalSourceRow);
      assertThat(protectedOriginalObject.path("meaning"))
          .isNotEqualTo(protectedPatchResponse.path("patch").path("meaning"));

      JsonNode protectedCorrectionProposal = null;
      for (JsonNode decision : protectedCatalog.path("modelDecisions")) {
        if ("PATCH".equals(decision.path("kind").asText())
            && originalRecordKey.equals(decision.path("target").path("targetKey").asText())) {
          protectedCorrectionProposal = decision;
          break;
        }
      }
      assertThat(protectedCorrectionProposal)
          .as("protected execution must retain its PATCH proposal for review")
          .isNotNull();
      assertThat(protectedCorrectionProposal.path("patch").path("meaning").asText())
          .isEqualTo(protectedPatchMeaning);
      assertThat(protectedCorrectionProposal.path("patch").path("support"))
          .isEqualTo(protectedPatchResponse.path("patch").path("support"));
      assertThat(protectedCorrectionProposal.path("candidateState").asText())
          .isEqualTo("CANDIDATE");
      assertThat(protectedCorrectionProposal.path("adoptionState").asText())
          .isEqualTo("NOT_ADOPTED");
      assertThat(protectedCorrectionProposal.path("formalState").asText())
          .isEqualTo("NOT_FORMALLY_ADMITTED");
      assertThat(protectedCatalog.path("metadata").path("formalState").asText())
          .isEqualTo("NOT_FORMALLY_ADMITTED");
      JsonNode protectedCorrectionReceipt =
          protectedCatalog.path("metadata").path("recordCorrectionLoop");
      assertThat(protectedCorrectionReceipt.path("schemaVersion").asText())
          .isEqualTo("ontology-record-correction-receipt-v1");
      assertThat(protectedCorrectionReceipt.path("issues")).isEmpty();
      JsonNode protectedCorrectionState = null;
      for (JsonNode state : protectedCorrectionReceipt.path("states")) {
        if (stableIdentity.equals(state.path("stableIdentity").asText())) {
          protectedCorrectionState = state;
          break;
        }
      }
      assertThat(protectedCorrectionState).isNotNull();
      assertThat(protectedCorrectionState.path("state").asText()).isEqualTo("AWAITING_REVIEW");

      Object protectedConfiguration = configuredConfiguration(mixedRefinementConfigFile);
      Object protectedOpenedStores = configuredStores(protectedConfiguration);
      try (AutoCloseable protectedStores = (AutoCloseable) protectedOpenedStores) {
        RunStoreHandle protectedRunStore =
            component(protectedOpenedStores, "store", RunStoreHandle.class);
        CanonicalModuleArtifactStore protectedOutputModules =
            component(protectedOpenedStores, "outputModules", CanonicalModuleArtifactStore.class);
        CanonicalModuleArtifactStore protectedBaseModules =
            configuredFrozenModulesForArtifact(
                "refinementBaseModulesForArtifact",
                protectedConfiguration,
                protectedOpenedStores,
                AnalysisRunId.parse(protectedRun));
        CanonicalModuleArtifactStore protectedPriorModules =
            configuredFrozenModulesForArtifact(
                "protectedPriorModulesForArtifact",
                protectedConfiguration,
                protectedOpenedStores,
                AnalysisRunId.parse(protectedRun));
        CanonicalAnalysisStepArtifactStore protectedEvidenceSteps =
            component(
                protectedOpenedStores, "evidenceSteps", CanonicalAnalysisStepArtifactStore.class);
        AnalysisRunOutput protectedOutput =
            RunStoreBootstrap.reopenAnalysisRunOutput(
                    protectedRunStore, AnalysisRunId.parse(protectedRun))
                .orElseThrow();
        ModulePublicationReference protectedCheckpoint =
            protectedOutput.ontologyOutput().catalogCheckpoint();
        assertThat(protectedCheckpoint).isNotNull();
        ReopenedModulePublication protectedPublication =
            protectedOutputModules.reopen(protectedCheckpoint);
        assertThat(protectedPublication.receipt().moduleVersion()).isEqualTo("v6");
        assertThat(protectedPublication.payloads())
            .extracting(payload -> payload.descriptor().fileName())
            .containsExactlyInAnyOrder(
                "ontology-catalog.json",
                "ontology-refinement.jsonl",
                "ontology-coverage.json",
                "ontology-source-map.jsonl",
                "ontology-admission.json");
        assertThat(protectedPublication.payloads())
            .extracting(payload -> payload.descriptor().schemaVersion())
            .containsExactlyInAnyOrder(
                "ontology-refinement-protected-catalog-v1",
                "ontology-refinement-protected-log-v1",
                "ontology-refinement-protected-coverage-v1",
                "ontology-refinement-protected-source-map-v1",
                "ontology-refinement-protected-admission-v1");

        ReopenedModulePublication baseV4Publication = protectedBaseModules.reopen(baseV4Checkpoint);
        ReopenedModulePublication savedPriorV5Publication =
            protectedPriorModules.reopen(mixedRefinedCheckpoint);
        assertThat(savedPriorV5Publication.reference()).isEqualTo(mixedRefinedCheckpoint);
        List<ArtifactReference> expectedProtectedUpstreams = new ArrayList<>();
        expectedProtectedUpstreams.addAll(
            baseV4Publication.receipt().payloadArtifacts().stream()
                .map(
                    descriptor ->
                        new ArtifactReference(descriptor.artifactId(), descriptor.sha256()))
                .toList());
        expectedProtectedUpstreams.addAll(
            savedPriorV5Publication.receipt().payloadArtifacts().stream()
                .map(
                    descriptor ->
                        new ArtifactReference(descriptor.artifactId(), descriptor.sha256()))
                .toList());
        assertThat(protectedPublication.receipt().upstreamArtifacts())
            .containsExactlyInAnyOrderElementsOf(new HashSet<>(expectedProtectedUpstreams));

        Map<String, JsonNode> protectedDocuments = payloadDocuments(protectedPublication);
        ObjectNode protectedCatalogContent =
            standaloneDocument(protectedDocuments.get("ontology-catalog.json"));
        assertThat(protectedCatalogContent.path("agentDecisions").isMissingNode()).isTrue();
        assertThat(protectedCatalogContent.path("baseCheckpoint").path("catalogCheckpoint"))
            .isEqualTo(OntologyPublicationSupport.metadataNode(baseV4Checkpoint));
        assertThat(
                protectedCatalogContent
                    .path("metadata")
                    .path("protectedCorrection")
                    .path("priorV5Checkpoint"))
            .isEqualTo(OntologyPublicationSupport.metadataNode(mixedRefinedCheckpoint));
        ObjectNode protectedCoverageContent =
            standaloneDocument(protectedDocuments.get("ontology-coverage.json"));
        ObjectNode protectedAdmissionContent =
            standaloneDocument(protectedDocuments.get("ontology-admission.json"));
        List<JsonNode> protectedRefinementRows =
            jsonlRecords(protectedPublication, "ontology-refinement.jsonl");
        assertThat(protectedRefinementRows).isNotEmpty();
        Map<String, byte[]> protectedOriginalPayloadBytes = new HashMap<>();
        for (VerifiedCanonicalPayload payload : protectedPublication.payloads()) {
          protectedOriginalPayloadBytes.put(
              payload.descriptor().fileName(), payload.canonicalUtf8().copyToByteArray());
        }

        AnalysisRunId cloneRunId =
            AnalysisRunId.parse(
                "analysis-run:"
                    + sha256((protectedRun + ":v6-clone").getBytes(StandardCharsets.UTF_8)));
        InstalledModulePublication clone =
            installProtectedV6Copy(protectedOutputModules, protectedPublication, cloneRunId);
        ReopenedModulePublication reopenedClone = protectedOutputModules.reopen(clone.reference());
        for (Map.Entry<String, byte[]> entry : protectedOriginalPayloadBytes.entrySet()) {
          assertThat(payloadBytes(reopenedClone, entry.getKey())).containsExactly(entry.getValue());
        }
        OntologyArtifactReader freshProtectedReader =
            new OntologyArtifactReader(
                protectedOutputModules,
                protectedEvidenceSteps,
                protectedBaseModules,
                protectedPriorModules);
        JsonNode cloneEffective =
            freshProtectedReader.reopenScopedProtectedRefined(reopenedClone.reference()).toJson();
        assertThat(cloneEffective.path("schemaVersion").asText())
            .isEqualTo(OntologyRefinementInput.EffectiveCatalog.VERSION_V2);
        ArtifactView cloneHtml =
            freshProtectedReader.read(
                cloneRunId,
                reopenedClone.reference(),
                BusinessOutputArtifactKey.ONTOLOGY_VIEW_HTML,
                16_000_000);
        assertThat(cloneHtml.contentUtf8()).startsWith("<!doctype html>");

        ObjectNode optionalFieldCatalog = protectedCatalogContent.deepCopy();
        optionalFieldCatalog.putArray("agentDecisions");
        assertThat(optionalFieldCatalog.path("agentDecisions").isArray()).isTrue();
        assertThat(optionalFieldCatalog.path("agentDecisions")).isEmpty();
        AnalysisRunId optionalFieldRunId =
            AnalysisRunId.parse(
                "analysis-run:"
                    + sha256(
                        (protectedRun + ":v6-agent-decisions").getBytes(StandardCharsets.UTF_8)));
        InstalledModulePublication optionalFieldForged =
            installProtectedV6Variant(
                protectedOutputModules,
                protectedPublication,
                optionalFieldRunId,
                optionalFieldCatalog);
        ReopenedModulePublication reopenedOptionalFieldForged =
            protectedOutputModules.reopen(optionalFieldForged.reference());
        assertProtectedV6NegativePayloadContinuity(
            protectedPublication,
            reopenedOptionalFieldForged,
            protectedCatalogContent,
            optionalFieldCatalog,
            protectedRefinementRows,
            protectedOriginalPayloadBytes,
            protectedCoverageContent,
            protectedAdmissionContent,
            savedPriorV5Publication,
            mixedRefinedCheckpoint);
        ReopenedModulePublication priorAfterOptionalFieldForgery =
            protectedPriorModules.reopen(mixedRefinedCheckpoint);
        assertThat(priorAfterOptionalFieldForgery.reference())
            .isEqualTo(savedPriorV5Publication.reference());
        for (VerifiedCanonicalPayload payload : savedPriorV5Publication.payloads()) {
          assertThat(payloadBytes(priorAfterOptionalFieldForgery, payload.descriptor().fileName()))
              .containsExactly(payload.canonicalUtf8().copyToByteArray());
        }
        assertThatThrownBy(
                () ->
                    freshProtectedReader.reopenScopedProtectedRefined(
                        reopenedOptionalFieldForged.reference()))
            .isInstanceOf(RuntimeException.class);
        assertThatThrownBy(
                () ->
                    freshProtectedReader.read(
                        optionalFieldRunId,
                        reopenedOptionalFieldForged.reference(),
                        BusinessOutputArtifactKey.ONTOLOGY_VIEW_HTML,
                        16_000_000))
            .isInstanceOf(RuntimeException.class);

        ObjectNode presentValueCatalog = protectedCatalogContent.deepCopy();
        ObjectNode presentValueSibling = null;
        for (JsonNode record : presentValueCatalog.path("objects")) {
          if (siblingRecordKey.equals(record.path("key").asText())) {
            presentValueSibling = (ObjectNode) record;
            break;
          }
        }
        assertThat(presentValueSibling).isNotNull();
        assertThat(presentValueSibling.path("meaning").isTextual()).isTrue();
        String originalSiblingMeaning = presentValueSibling.path("meaning").asText();
        presentValueSibling.put("meaning", originalSiblingMeaning + " [continuity drift]");
        assertThat(presentValueSibling.path("meaning").asText())
            .isNotEqualTo(originalSiblingMeaning);
        AnalysisRunId presentValueRunId =
            AnalysisRunId.parse(
                "analysis-run:"
                    + sha256((protectedRun + ":v6-object-value").getBytes(StandardCharsets.UTF_8)));
        InstalledModulePublication presentValueForged =
            installProtectedV6Variant(
                protectedOutputModules,
                protectedPublication,
                presentValueRunId,
                presentValueCatalog);
        ReopenedModulePublication reopenedPresentValueForged =
            protectedOutputModules.reopen(presentValueForged.reference());
        assertProtectedV6NegativePayloadContinuity(
            protectedPublication,
            reopenedPresentValueForged,
            protectedCatalogContent,
            presentValueCatalog,
            protectedRefinementRows,
            protectedOriginalPayloadBytes,
            protectedCoverageContent,
            protectedAdmissionContent,
            savedPriorV5Publication,
            mixedRefinedCheckpoint);
        assertThatThrownBy(
                () ->
                    freshProtectedReader.reopenScopedProtectedRefined(
                        reopenedPresentValueForged.reference()))
            .isInstanceOf(RuntimeException.class);
        assertThatThrownBy(
                () ->
                    freshProtectedReader.read(
                        presentValueRunId,
                        reopenedPresentValueForged.reference(),
                        BusinessOutputArtifactKey.ONTOLOGY_VIEW_HTML,
                        16_000_000))
            .isInstanceOf(RuntimeException.class);

        ObjectNode actualProtectedCorrectionReceipt =
            (ObjectNode) protectedCatalogContent.path("metadata").path("protectedCorrection");
        assertThat(actualProtectedCorrectionReceipt.isObject()).isTrue();
        assertThat(actualProtectedCorrectionReceipt.path("originalBuild").isObject()).isTrue();
        assertThat(
                actualProtectedCorrectionReceipt
                    .path("originalBuild")
                    .path("priorRunId")
                    .isTextual())
            .isTrue();
        assertThat(
                actualProtectedCorrectionReceipt.path("originalBuild").path("priorRunId").asText())
            .isEqualTo(mixedRefinementRun);
        assertThat(protectedCoverageContent.path("protectedCorrection"))
            .isEqualTo(actualProtectedCorrectionReceipt);
        assertThat(protectedAdmissionContent.path("protectedCorrection"))
            .isEqualTo(actualProtectedCorrectionReceipt);

        AnalysisRunId forgedPriorRunId =
            AnalysisRunId.parse(
                "analysis-run:"
                    + sha256(
                        (protectedRun + ":v6-prior-run-id-mismatch")
                            .getBytes(StandardCharsets.UTF_8)));
        assertThat(forgedPriorRunId.value()).isNotEqualTo(mixedRefinementRun);
        ObjectNode mismatchedPriorRunCatalog = protectedCatalogContent.deepCopy();
        ObjectNode mismatchedPriorRunReceipt =
            (ObjectNode) mismatchedPriorRunCatalog.path("metadata").path("protectedCorrection");
        assertThat(mismatchedPriorRunReceipt).isEqualTo(actualProtectedCorrectionReceipt);
        assertThat(mismatchedPriorRunReceipt.path("originalBuild").path("priorRunId").asText())
            .isEqualTo(mixedRefinementRun);
        mismatchedPriorRunReceipt.with("originalBuild").put("priorRunId", forgedPriorRunId.value());
        assertThat(mismatchedPriorRunReceipt.path("originalBuild").path("priorRunId").asText())
            .isNotEqualTo(mixedRefinementRun);
        AnalysisRunId mismatchedPriorRunModuleId =
            AnalysisRunId.parse(
                "analysis-run:"
                    + sha256(
                        (protectedRun + ":v6-forged-prior-run-id")
                            .getBytes(StandardCharsets.UTF_8)));
        InstalledModulePublication mismatchedPriorRunForged =
            installProtectedV6Variant(
                protectedOutputModules,
                protectedPublication,
                mismatchedPriorRunModuleId,
                mismatchedPriorRunCatalog);
        ReopenedModulePublication reopenedMismatchedPriorRun =
            protectedOutputModules.reopen(mismatchedPriorRunForged.reference());
        assertThat(reopenedMismatchedPriorRun.reference())
            .isEqualTo(mismatchedPriorRunForged.reference());
        assertProtectedV6NegativePayloadContinuity(
            protectedPublication,
            reopenedMismatchedPriorRun,
            protectedCatalogContent,
            mismatchedPriorRunCatalog,
            protectedRefinementRows,
            protectedOriginalPayloadBytes,
            protectedCoverageContent,
            protectedAdmissionContent,
            savedPriorV5Publication,
            mixedRefinedCheckpoint);
        ReopenedModulePublication baseAfterMismatchedPriorRun =
            protectedBaseModules.reopen(baseV4Checkpoint);
        assertThat(baseAfterMismatchedPriorRun.reference())
            .isEqualTo(baseV4Publication.reference());
        assertThat(baseAfterMismatchedPriorRun.receipt().moduleVersion()).isEqualTo("v4");
        for (VerifiedCanonicalPayload payload : baseV4Publication.payloads()) {
          assertThat(payloadBytes(baseAfterMismatchedPriorRun, payload.descriptor().fileName()))
              .containsExactly(payload.canonicalUtf8().copyToByteArray());
        }
        ReopenedModulePublication priorAfterMismatchedPriorRun =
            protectedPriorModules.reopen(mixedRefinedCheckpoint);
        assertThat(priorAfterMismatchedPriorRun.reference())
            .isEqualTo(savedPriorV5Publication.reference());
        assertThat(priorAfterMismatchedPriorRun.receipt().moduleVersion()).isEqualTo("v5");
        for (VerifiedCanonicalPayload payload : savedPriorV5Publication.payloads()) {
          assertThat(payloadBytes(priorAfterMismatchedPriorRun, payload.descriptor().fileName()))
              .containsExactly(payload.canonicalUtf8().copyToByteArray());
        }

        ObjectNode nullPriorRunCatalog = protectedCatalogContent.deepCopy();
        ObjectNode nullPriorRunReceipt =
            (ObjectNode) nullPriorRunCatalog.path("metadata").path("protectedCorrection");
        assertThat(nullPriorRunReceipt).isEqualTo(actualProtectedCorrectionReceipt);
        assertThat(nullPriorRunReceipt.path("originalBuild").path("priorRunId").asText())
            .isEqualTo(mixedRefinementRun);
        nullPriorRunReceipt.with("originalBuild").putNull("priorRunId");
        assertThat(nullPriorRunReceipt.path("originalBuild").path("priorRunId").isNull()).isTrue();
        AnalysisRunId nullPriorRunModuleId =
            AnalysisRunId.parse(
                "analysis-run:"
                    + sha256(
                        (protectedRun + ":v6-forged-null-prior-run-id")
                            .getBytes(StandardCharsets.UTF_8)));
        InstalledModulePublication nullPriorRunForged =
            installProtectedV6Variant(
                protectedOutputModules,
                protectedPublication,
                nullPriorRunModuleId,
                nullPriorRunCatalog);
        ReopenedModulePublication reopenedNullPriorRun =
            protectedOutputModules.reopen(nullPriorRunForged.reference());
        assertThat(reopenedNullPriorRun.reference()).isEqualTo(nullPriorRunForged.reference());
        assertProtectedV6NegativePayloadContinuity(
            protectedPublication,
            reopenedNullPriorRun,
            protectedCatalogContent,
            nullPriorRunCatalog,
            protectedRefinementRows,
            protectedOriginalPayloadBytes,
            protectedCoverageContent,
            protectedAdmissionContent,
            savedPriorV5Publication,
            mixedRefinedCheckpoint);
        ReopenedModulePublication baseAfterNullPriorRun =
            protectedBaseModules.reopen(baseV4Checkpoint);
        assertThat(baseAfterNullPriorRun.reference()).isEqualTo(baseV4Publication.reference());
        assertThat(baseAfterNullPriorRun.receipt().moduleVersion()).isEqualTo("v4");
        for (VerifiedCanonicalPayload payload : baseV4Publication.payloads()) {
          assertThat(payloadBytes(baseAfterNullPriorRun, payload.descriptor().fileName()))
              .containsExactly(payload.canonicalUtf8().copyToByteArray());
        }
        ReopenedModulePublication priorAfterNullPriorRun =
            protectedPriorModules.reopen(mixedRefinedCheckpoint);
        assertThat(priorAfterNullPriorRun.reference())
            .isEqualTo(savedPriorV5Publication.reference());
        assertThat(priorAfterNullPriorRun.receipt().moduleVersion()).isEqualTo("v5");
        for (VerifiedCanonicalPayload payload : savedPriorV5Publication.payloads()) {
          assertThat(payloadBytes(priorAfterNullPriorRun, payload.descriptor().fileName()))
              .containsExactly(payload.canonicalUtf8().copyToByteArray());
        }

        assertAll(
            () ->
                assertThatThrownBy(
                        () ->
                            freshProtectedReader.reopenScopedProtectedRefined(
                                reopenedMismatchedPriorRun.reference()))
                    .isInstanceOf(RuntimeException.class),
            () ->
                assertThatThrownBy(
                        () ->
                            freshProtectedReader.read(
                                mismatchedPriorRunModuleId,
                                reopenedMismatchedPriorRun.reference(),
                                BusinessOutputArtifactKey.ONTOLOGY_VIEW_HTML,
                                16_000_000))
                    .isInstanceOf(RuntimeException.class),
            () ->
                assertThatThrownBy(
                        () ->
                            freshProtectedReader.reopenScopedProtectedRefined(
                                reopenedNullPriorRun.reference()))
                    .isInstanceOf(RuntimeException.class),
            () ->
                assertThatThrownBy(
                        () ->
                            freshProtectedReader.read(
                                nullPriorRunModuleId,
                                reopenedNullPriorRun.reference(),
                                BusinessOutputArtifactKey.ONTOLOGY_VIEW_HTML,
                                16_000_000))
                    .isInstanceOf(RuntimeException.class));
      }
    }
  }

  private static InstalledModulePublication installProtectedV6Copy(
      CanonicalModuleArtifactStore outputModules,
      ReopenedModulePublication original,
      AnalysisRunId runId) {
    return installProtectedV6Publication(outputModules, original, runId, copyPayloads(original));
  }

  private static InstalledModulePublication installProtectedV6Variant(
      CanonicalModuleArtifactStore outputModules,
      ReopenedModulePublication original,
      AnalysisRunId runId,
      ObjectNode catalogContent)
      throws IOException {
    String catalogSha256 = sha256(CODEC.encodeCanonical(catalogContent).copyToByteArray());
    ObjectNode coverageContent =
        standaloneDocument(payloadDocuments(original).get(OntologyCatalogPublisher.COVERAGE_FILE));
    JsonNode protectedCorrectionReceipt =
        catalogContent.path("metadata").path("protectedCorrection");
    assertThat(protectedCorrectionReceipt.isObject()).isTrue();
    coverageContent.set("protectedCorrection", protectedCorrectionReceipt.deepCopy());
    coverageContent.put("catalogSha256", catalogSha256);
    String coverageSha256 = sha256(CODEC.encodeCanonical(coverageContent).copyToByteArray());
    ObjectNode admissionContent =
        standaloneDocument(payloadDocuments(original).get(OntologyCatalogPublisher.ADMISSION_FILE));
    admissionContent.set("protectedCorrection", protectedCorrectionReceipt.deepCopy());
    admissionContent.put("catalogSha256", catalogSha256);
    admissionContent.put("coverageSha256", coverageSha256);
    List<ObjectNode> refinementRows = new ArrayList<>();
    for (JsonNode row : jsonlRecords(original, OntologyCatalogPublisher.REFINEMENT_FILE)) {
      refinementRows.add((ObjectNode) row.deepCopy());
    }
    ObjectNode refinementHeader = refinementRows.get(0);
    assertThat(refinementHeader.path("context").isObject()).isTrue();
    ((ObjectNode) refinementHeader.path("context")).put("catalogSha256", catalogSha256);

    List<CanonicalModulePayload> payloads = new ArrayList<>();
    for (VerifiedCanonicalPayload payload : original.payloads()) {
      String fileName = payload.descriptor().fileName();
      if (OntologyCatalogPublisher.CATALOG_FILE.equals(fileName)) {
        payloads.add(
            OntologyPublicationSupport.standalonePayload(
                outputModules,
                fileName,
                payload.descriptor().artifactType(),
                payload.descriptor().schemaVersion(),
                catalogContent));
      } else if (OntologyCatalogPublisher.REFINEMENT_FILE.equals(fileName)) {
        payloads.add(
            OntologyPublicationSupport.jsonlPayload(
                outputModules,
                fileName,
                payload.descriptor().artifactType(),
                payload.descriptor().schemaVersion(),
                refinementRows));
      } else if (OntologyCatalogPublisher.COVERAGE_FILE.equals(fileName)) {
        payloads.add(
            OntologyPublicationSupport.standalonePayload(
                outputModules,
                fileName,
                payload.descriptor().artifactType(),
                payload.descriptor().schemaVersion(),
                coverageContent));
      } else if (OntologyCatalogPublisher.SOURCE_MAP_FILE.equals(fileName)) {
        payloads.add(copyPayload(payload));
      } else if (OntologyCatalogPublisher.ADMISSION_FILE.equals(fileName)) {
        payloads.add(
            OntologyPublicationSupport.standalonePayload(
                outputModules,
                fileName,
                payload.descriptor().artifactType(),
                payload.descriptor().schemaVersion(),
                admissionContent));
      } else {
        throw new AssertionError("unexpected protected v6 payload " + fileName);
      }
    }
    return installProtectedV6Publication(outputModules, original, runId, payloads);
  }

  private static void assertProtectedV6NegativePayloadContinuity(
      ReopenedModulePublication original,
      ReopenedModulePublication forged,
      ObjectNode originalCatalogContent,
      ObjectNode forgedCatalogContent,
      List<JsonNode> originalRefinementRows,
      Map<String, byte[]> originalPayloadBytes,
      ObjectNode originalCoverageContent,
      ObjectNode originalAdmissionContent,
      ReopenedModulePublication savedPriorV5Publication,
      ModulePublicationReference priorV5Checkpoint)
      throws IOException {
    assertThat(forged.receipt().moduleVersion()).isEqualTo(original.receipt().moduleVersion());
    assertThat(forged.receipt().upstreamArtifacts())
        .containsExactlyInAnyOrderElementsOf(original.receipt().upstreamArtifacts());
    assertThat(forged.receipt().controls()).isEqualTo(original.receipt().controls());
    assertThat(forged.receipt().status()).isEqualTo(original.receipt().status());
    assertThat(forged.receipt().gapRefs()).containsExactlyElementsOf(original.receipt().gapRefs());
    ObjectNode reopenedCatalog =
        standaloneDocument(payloadDocuments(forged).get(OntologyCatalogPublisher.CATALOG_FILE));
    assertThat(reopenedCatalog).isEqualTo(forgedCatalogContent);

    String forgedCatalogSha256 =
        sha256(CODEC.encodeCanonical(forgedCatalogContent).copyToByteArray());
    ObjectNode expectedCoverage = originalCoverageContent.deepCopy();
    JsonNode forgedProtectedCorrection =
        forgedCatalogContent.path("metadata").path("protectedCorrection");
    assertThat(forgedProtectedCorrection.isObject()).isTrue();
    expectedCoverage.set("protectedCorrection", forgedProtectedCorrection.deepCopy());
    expectedCoverage.put("catalogSha256", forgedCatalogSha256);
    ObjectNode reopenedCoverage =
        standaloneDocument(payloadDocuments(forged).get(OntologyCatalogPublisher.COVERAGE_FILE));
    assertThat(reopenedCoverage).isEqualTo(expectedCoverage);

    String forgedCoverageSha256 = sha256(CODEC.encodeCanonical(expectedCoverage).copyToByteArray());
    ObjectNode expectedAdmission = originalAdmissionContent.deepCopy();
    expectedAdmission.set("protectedCorrection", forgedProtectedCorrection.deepCopy());
    expectedAdmission.put("catalogSha256", forgedCatalogSha256);
    expectedAdmission.put("coverageSha256", forgedCoverageSha256);
    ObjectNode reopenedAdmission =
        standaloneDocument(payloadDocuments(forged).get(OntologyCatalogPublisher.ADMISSION_FILE));
    assertThat(reopenedAdmission).isEqualTo(expectedAdmission);

    List<JsonNode> forgedRefinementRows =
        jsonlRecords(forged, OntologyCatalogPublisher.REFINEMENT_FILE);
    assertThat(forgedRefinementRows).hasSize(originalRefinementRows.size());
    ObjectNode expectedHeader = (ObjectNode) originalRefinementRows.get(0).deepCopy();
    assertThat(expectedHeader.path("context").isObject()).isTrue();
    ((ObjectNode) expectedHeader.path("context")).put("catalogSha256", forgedCatalogSha256);
    assertThat(forgedRefinementRows.get(0)).isEqualTo(expectedHeader);
    assertThat(forgedRefinementRows.get(0).path("context").path("decisionAddressCount"))
        .isEqualTo(originalRefinementRows.get(0).path("context").path("decisionAddressCount"));
    assertThat(forgedRefinementRows.subList(1, forgedRefinementRows.size()))
        .containsExactlyElementsOf(
            originalRefinementRows.subList(1, originalRefinementRows.size()));
    for (int index = 1; index < forgedRefinementRows.size(); index++) {
      assertThat(CODEC.encodeCanonical(forgedRefinementRows.get(index)).copyToByteArray())
          .containsExactly(
              CODEC.encodeCanonical(originalRefinementRows.get(index)).copyToByteArray());
    }
    assertThat(payloadBytes(forged, OntologyCatalogPublisher.SOURCE_MAP_FILE))
        .containsExactly(originalPayloadBytes.get(OntologyCatalogPublisher.SOURCE_MAP_FILE));
    assertThat(payloadBytes(original, OntologyCatalogPublisher.REFINEMENT_FILE))
        .containsExactly(originalPayloadBytes.get(OntologyCatalogPublisher.REFINEMENT_FILE));

    JsonNode originalPriorCheckpoint =
        originalCatalogContent
            .path("metadata")
            .path("protectedCorrection")
            .path("priorV5Checkpoint");
    JsonNode forgedPriorCheckpoint =
        forgedCatalogContent.path("metadata").path("protectedCorrection").path("priorV5Checkpoint");
    assertThat(originalPriorCheckpoint)
        .isEqualTo(OntologyPublicationSupport.metadataNode(priorV5Checkpoint));
    assertThat(forgedPriorCheckpoint).isEqualTo(originalPriorCheckpoint);
    assertThat(savedPriorV5Publication.reference()).isEqualTo(priorV5Checkpoint);
  }

  private static InstalledModulePublication installProtectedV6Publication(
      CanonicalModuleArtifactStore outputModules,
      ReopenedModulePublication original,
      AnalysisRunId runId,
      List<CanonicalModulePayload> payloads) {
    List<CanonicalModulePayload> sortedPayloads = new ArrayList<>(payloads);
    sortedPayloads.sort(Comparator.comparing(CanonicalModulePayload::fileName));
    return outputModules.install(
        new ModuleInstallRequest(
            new AnalysisStepModuleAddress(
                runId, AnalysisStepKey.REPOSITORY_KNOWLEDGE, 6, "ontology-catalog-publisher"),
            "v6",
            original.receipt().upstreamArtifacts(),
            original.receipt().controls(),
            original.receipt().status(),
            original.receipt().gapRefs(),
            List.copyOf(sortedPayloads)));
  }

  private static List<CanonicalModulePayload> copyPayloads(ReopenedModulePublication publication) {
    return publication.payloads().stream()
        .map(OntologyUseConfiguredRuntimeTest::copyPayload)
        .toList();
  }

  private static CanonicalModulePayload copyPayload(VerifiedCanonicalPayload payload) {
    return new CanonicalModulePayload(
        payload.descriptor().fileName(),
        payload.descriptor().artifactType(),
        payload.descriptor().schemaVersion(),
        payload.descriptor().artifactId(),
        payload.descriptor().mediaType(),
        payload.canonicalUtf8());
  }

  private static byte[] payloadBytes(ReopenedModulePublication publication, String fileName) {
    return publication.payloads().stream()
        .filter(payload -> fileName.equals(payload.descriptor().fileName()))
        .findFirst()
        .orElseThrow()
        .canonicalUtf8()
        .copyToByteArray();
  }

  private static ObjectNode standaloneDocument(JsonNode document) {
    assertThat(document).isNotNull();
    assertThat(document.isObject()).isTrue();
    ObjectNode content = (ObjectNode) document.deepCopy();
    content.remove(List.of("artifactType", "artifactId"));
    return content;
  }

  private static ObjectNode protectedCorrectionPolicy(
      String sourceBasisKey,
      String sourceKey,
      String originalTaskKey,
      String sourceTaskRef,
      JsonNode sourceMenuItem,
      JsonNode presentedInput,
      JsonNode sourceMap,
      ObjectNode originalBuildTask,
      ObjectNode originalRecord,
      String originalRecordKey,
      String originalPreimageSha256,
      String stableIdentity,
      ModulePublicationReference priorV5Checkpoint,
      String priorRunId,
      ObjectNode started,
      ObjectNode outcome,
      byte[] rawBytes,
      String sourceQuote) {
    ObjectNode policy = JSON.createObjectNode();
    policy.put("schemaVersion", "ontology-record-correction-policy-v3");
    policy.put("sourceBasisKey", sourceBasisKey);
    ObjectNode target = policy.putArray("targets").addObject();
    target.put("stableIdentity", stableIdentity);
    target.put("originalTaskKey", originalTaskKey);
    target.put("category", "objects");
    target.put("recordKey", originalRecordKey);
    target.putNull("recordPath");
    target.put("originalPreimageSha256", originalPreimageSha256);
    target.putArray("lockedFields").add("/owners");
    target.putArray("allowedPatchFields").add("meaning");
    ObjectNode recipe = target.putArray("recipes").addObject();
    recipe.put("round", 1);
    ObjectNode task = recipe.putObject("taskTemplate");
    task.put("taskKey", "protected-patch-recipe-round-1");
    task.put("kind", "PATCH");
    task.put("question", "What source-defined correction is supported by this code slice?");
    task.putArray("scopeTaskRefs").add(sourceTaskRef);
    ObjectNode candidate = task.putArray("candidateMenu").addObject();
    candidate.put("shortKey", "protected-original-object");
    candidate.put("taskRef", sourceTaskRef);
    candidate.put("category", "objects");
    candidate.put("key", originalRecordKey);
    candidate.set("record", originalRecord.deepCopy());
    candidate
        .putArray("sourceFacets")
        .addObject()
        .put("readingTaskKey", originalTaskKey)
        .put("sourceKind", "SYNTHETIC_SOURCE_CONSTRAINED_BUILD")
        .put("sourceKey", sourceKey)
        .put("quote", sourceQuote);
    ObjectNode sourceMenu = task.putArray("sourceMenu").addObject();
    for (String field :
        List.of("shortKey", "sourceTaskRef", "sourceKey", "sourceRef", "blockRef")) {
      sourceMenu.set(field, sourceMenuItem.path(field).deepCopy());
    }
    task.putArray("recordKinds").add("objects");
    task.set("modelConfiguration", originalBuildTask.path("modelConfiguration").deepCopy());
    task.put("targetKind", "objects");
    task.put("targetKey", originalRecordKey);
    task.put("preimageSha256", originalPreimageSha256);
    task.putArray("allowedFields").add("meaning");
    task.putArray("namedErrors").add("SOURCE_QUOTE_NOT_CONTIGUOUS");
    task.put("round", 1);
    recipe.set("actualInput", sourceConstrainedActualInput(presentedInput));
    recipe.set("sourceMap", sourceMap.deepCopy());
    recipe
        .putArray("requiredSourceBlocks")
        .addObject()
        .put("sourceRef", sourceMenuItem.path("sourceRef").asText())
        .put("blockRef", sourceMenuItem.path("blockRef").asText());
    recipe.putArray("namedErrors").add("SOURCE_QUOTE_NOT_CONTIGUOUS");
    target.putArray("historicalAttempts");
    ObjectNode receipt = target.putObject("originalBuildReceipt");
    receipt.set("priorV5Checkpoint", moduleReferenceJson(priorV5Checkpoint));
    receipt.put("priorRunId", priorRunId);
    receipt.put("taskKey", originalTaskKey);
    receipt.put("startedSha256", sha256(CODEC.encodeCanonical(started).copyToByteArray()));
    receipt.put("inputFingerprint", outcome.path("metadata").path("inputFingerprint").asText());
    receipt.put("outcomeSha256", sha256(CODEC.encodeCanonical(outcome).copyToByteArray()));
    receipt.put("rawSha256", sha256(rawBytes));
    return policy;
  }

  private static ObjectNode sourceConstrainedActualInput(JsonNode presentedInput) {
    ObjectNode actual = JSON.createObjectNode();
    actual.set("bodyStore", presentedInput.path("sourceBodies").deepCopy());
    ArrayNode sourceUnits = actual.putArray("sourceUnits");
    for (JsonNode use : presentedInput.path("sourceUses")) {
      ObjectNode unit = sourceUnits.addObject();
      unit.put("unitRef", use.path("sourceRef").asText());
      unit.put("role", use.path("role").asText());
      unit.set("useRefs", use.path("useRefs").deepCopy());
      unit.set("selectionRefs", use.path("selectionRefs").deepCopy());
      ArrayNode blocks = unit.putArray("blocks");
      for (JsonNode block : use.path("blocks")) {
        blocks
            .addObject()
            .put("blockRef", block.path("blockRef").asText())
            .put("bodyRef", block.path("bodyRef").asText());
      }
    }
    return actual;
  }

  private static String correctionStableIdentity(
      String sourceBasisKey,
      String originalTaskKey,
      String category,
      String recordKey,
      String originalPreimageSha256) {
    ObjectNode identity =
        JSON.createObjectNode()
            .put("sourceBasisKey", sourceBasisKey)
            .put("originalTaskKey", originalTaskKey)
            .put("category", category)
            .put("recordKey", recordKey)
            .putNull("recordPath")
            .put("originalPreimageSha256", originalPreimageSha256);
    return sha256(CODEC.encodeCanonical(identity).copyToByteArray());
  }

  @Test
  void queuesSeparatedSealDeclarationWithoutPreparingOrCertifyingItsUpstream() throws Exception {
    ConfiguredScopedCatalogSource source =
        configuredScopedCatalogSource(temporaryDirectory.resolve("separated-seal-start-only"));
    Path root = source.root();
    OntologyConfiguredEntryTest.ConfigFixture fixture = source.fixture();
    Path capture = source.capture();
    Map<String, String> environment = source.environment();
    String sourceRunId = source.runId();
    AnalysisRunRequest sourceRequest = source.request();
    AnalysisRunOutput sourceOutput = source.output();
    assertThat(sourceRequest.ontologyInputs().operation())
        .isEqualTo(OntologyRunInputs.Operation.CATALOG);
    assertThat(sourceRequest.ontologyInputs().scopeSelection().readingKind())
        .isEqualTo(OntologyUseKind.COMPUTATION);
    assertThat(sourceOutput.ontologyOutput().kind())
        .isEqualTo(OntologyRunOutput.Kind.ONTOLOGY_SCOPED_CATALOG);
    assertThat(sourceRequest.ontologyInputs().firstRoundCheckpoint()).isNull();
    assertThat(sourceRequest.ontologyInputs().selectedTaskRefs()).isNotEmpty();
    ModulePublicationReference currentCheckpoint =
        sourceOutput.ontologyOutput().catalogCheckpoint();
    assertThat(currentCheckpoint).isNotNull();
    assertThat(currentCheckpoint.address())
        .isInstanceOf(AnalysisStepModuleAddress.class);
    AnalysisStepModuleAddress currentAddress =
        (AnalysisStepModuleAddress) currentCheckpoint.address();
    assertThat(currentAddress.analysisStepKey()).isEqualTo(AnalysisStepKey.REPOSITORY_KNOWLEDGE);
    assertThat(currentAddress.moduleNumber()).isEqualTo(6);
    assertThat(currentAddress.moduleKey()).isEqualTo("ontology-catalog-publisher");
    assertThat(currentAddress.runId()).isEqualTo(AnalysisRunId.parse(sourceRunId));

    Path planPath =
        writeSeparatedSealPlan(
            root,
            currentCheckpoint,
            sourceRunId,
            sourceRequest.ontologyInputs().selectedTaskRefs());
    Path retainedRecipe =
        root.resolve("not-present-retained-recipe.json").toAbsolutePath().normalize();
    Path archiveInventory =
        root.resolve("not-present-archive-inventory.json").toAbsolutePath().normalize();
    assertThat(Files.exists(retainedRecipe)).isFalse();
    assertThat(Files.exists(archiveInventory)).isFalse();
    ObjectNode plan = (ObjectNode) JSON.readTree(Files.readString(planPath));

    Path preparedSourceArchive = source.preparedSourceArchive();
    Path hiddenSourceArchive = root.resolve("prepared-source-archive-hidden");
    Files.move(preparedSourceArchive, hiddenSourceArchive);
    try {
      Files.createDirectory(preparedSourceArchive);
      int providerCalls = requestCount(capture);
      Invocation sealStart =
          invokeFreshJvm(
              fixture.configFile(),
              environment,
              "start",
              "--target",
              "ontology-refinement",
              "--refinement-plan",
              planPath.toString());
      assertThat(sealStart.exitCode()).as(sealStart.errors()).isZero();
      assertThat(sealStart.output()).contains("lifecycleState=QUEUED");
      assertThat(requestCount(capture)).isEqualTo(providerCalls);
      assertThat(Files.exists(retainedRecipe)).isFalse();
      assertThat(Files.exists(archiveInventory)).isFalse();

      String sealRunId = runId(sealStart);
      AnalysisRunRequest sealRequest;
      try (RunStoreHandle store = RunStoreBootstrap.open(fixture.runStore())) {
        sealRequest =
            RunStoreBootstrap.reopenPersistedAnalysisRunRequest(
                    store, AnalysisRunId.parse(sealRunId))
                .request();
      }
      assertThat(sealRequest.requestKind())
          .isEqualTo(AnalysisRunRequest.RequestKind.ONTOLOGY_ANALYSIS);
      OntologyRunInputs sourceInputs = sourceRequest.ontologyInputs();
      OntologyRunInputs sealedInputs = sealRequest.ontologyInputs();
      assertThat(sealedInputs)
          .isEqualTo(
              new OntologyRunInputs(
                  sourceInputs.operation(),
                  sourceInputs.evidenceInput(),
                  sourceInputs.navigationPublication(),
                  sourceInputs.persistencePublication(),
                  sourceInputs.profile(),
                  sourceInputs.manifestFingerprint(),
                  sourceInputs.selectedTaskRefs(),
                  sourceInputs.firstRoundCheckpoint(),
                  sealedInputs.modelExecutionConfigurationRef(),
                  sourceInputs.scopeSelection()));
      assertThat(sealedInputs.modelExecutionConfigurationRef())
          .isNotEqualTo(sourceInputs.modelExecutionConfigurationRef());
      assertThat(sealRequest.selectedSourceBasis()).isEqualTo(sourceRequest.selectedSourceBasis());

      List<ObjectNode> frozenV19Documents =
          schemaDocuments(root.resolve("journal"), "model-job-execution-config-v19");
      assertThat(frozenV19Documents).hasSize(1);
      JsonNode frozenExecution = frozenV19Documents.get(0).path("refinementExecution");
      assertThat(frozenExecution.path("profile").asText())
          .isEqualTo("SEAL_SEMANTIC_HANDOFF");
      assertThat(frozenExecution.path("plan")).isEqualTo(plan);
      assertThat(frozenExecution.path("planSha256").asText())
          .isEqualTo(canonicalBusinessViewSha256(plan));
      assertThat(frozenV19Documents.get(0).path("sourceBasis"))
          .isEqualTo(
              OntologyRuntimeCodec.encodeSelectedSourceBasis(
                  sourceRequest.selectedSourceBasis()));
      for (String oldPayload :
          List.of(
              "input",
              "corpus",
              "manifest",
              "fullManifest",
              "useManifest",
              "sourceText",
              "sourceTexts")) {
        assertThat(frozenExecution.findValue(oldPayload))
            .as("v19 must not freeze the old large %s payload", oldPayload)
            .isNull();
      }
    } finally {
      if (Files.exists(preparedSourceArchive)) {
        deleteBusinessViewWorkspace(preparedSourceArchive);
      }
      if (Files.exists(hiddenSourceArchive)) {
        Files.move(hiddenSourceArchive, preparedSourceArchive);
      }
    }
  }

  @Test
  void rejectsV4SealCheckpointDuringExecuteBeforeLegacyRefinementPreparation() throws Exception {
    ConfiguredScopedCatalogSource source =
        configuredScopedCatalogSource(temporaryDirectory.resolve("separated-seal-v4-execute"));
    Path root = source.root();
    OntologyConfiguredEntryTest.ConfigFixture fixture = source.fixture();
    String sourceRunId = source.runId();
    ModulePublicationReference currentCheckpoint =
        source.output().ontologyOutput().catalogCheckpoint();
    Path planPath =
        writeSeparatedSealPlan(
            root,
            currentCheckpoint,
            sourceRunId,
            source.request().ontologyInputs().selectedTaskRefs());
    Path preparedSourceArchive = source.preparedSourceArchive();
    Path hiddenSourceArchive = root.resolve("prepared-source-archive-hidden");
    Files.move(preparedSourceArchive, hiddenSourceArchive);
    try {
      Files.createDirectory(preparedSourceArchive);
      int providerCalls = requestCount(source.capture());
      Invocation sealStart =
          invokeFreshJvm(
              fixture.configFile(),
              source.environment(),
              "start",
              "--target",
              "ontology-refinement",
              "--refinement-plan",
              planPath.toString());
      assertThat(sealStart.exitCode()).as(sealStart.errors()).isZero();
      String sealRunId = runId(sealStart);

      Invocation execute =
          invokeFreshJvm(
              fixture.configFile(),
              source.environment(),
              "execute-step",
              "--target",
              "ontology-refinement",
              "--run",
              sealRunId,
              "--refinement-plan",
              planPath.toString());
      assertThat(execute.exitCode()).as(execute.errors()).isZero();
      assertThat(execute.output()).contains("lifecycleState=FAILED");
      assertThat(execute.errors()).isEmpty();
      assertThat(requestCount(source.capture())).isEqualTo(providerCalls);
      try (RunStoreHandle store = RunStoreBootstrap.open(fixture.runStore())) {
        assertThat(RunStoreBootstrap.reopenAnalysisRun(store, AnalysisRunId.parse(sealRunId))
                .lifecycleState().name())
            .isEqualTo("FAILED");
        assertThat(
                RunStoreBootstrap.reopenAnalysisRunOutput(store, AnalysisRunId.parse(sealRunId)))
            .isEmpty();
      }
      assertThat(schemaDocuments(fixture.runStore(), "ontology-semantic-handoff-catalog-v1"))
          .isEmpty();
    } finally {
      if (Files.exists(preparedSourceArchive)) deleteBusinessViewWorkspace(preparedSourceArchive);
      if (Files.exists(hiddenSourceArchive)) Files.move(hiddenSourceArchive, preparedSourceArchive);
    }
  }

  @Test
  void queuesDerivedBusinessViewDeclarationWithoutAuthenticatingItsCheckpoint() throws Exception {
    ConfiguredScopedCatalogSource source =
        configuredScopedCatalogSource(temporaryDirectory.resolve("separated-derive-start-only"));
    OntologyConfiguredEntryTest.ConfigFixture fixture = source.fixture();
    Path root = source.root();
    // The configured source fixture's v4 checkpoint is carried only as an untrusted declaration.
    ModulePublicationReference declaredCheckpoint =
        source.output().ontologyOutput().catalogCheckpoint();
    ObjectNode plan = JSON.createObjectNode();
    plan.put("schemaVersion", "ontology-refinement-plan-v10");
    plan.put("profile", "DERIVE_REVIEWED_BUSINESS_VIEW");
    plan.set(
        "semanticHandoffCheckpoint", OntologyPublicationSupport.metadataNode(declaredCheckpoint));
    plan.put("verifyFullArchive", true);
    plan.putArray("tasks");
    assertThat(fieldNames(plan))
        .containsExactlyInAnyOrder(
            "schemaVersion", "profile", "semanticHandoffCheckpoint", "verifyFullArchive", "tasks");
    Path planPath = root.resolve("separated-derive-start-plan-v10.json");
    writeCanonicalBusinessViewFixture(planPath, plan);

    Path preparedSourceArchive = source.preparedSourceArchive();
    Path hiddenSourceArchive = root.resolve("prepared-source-archive-hidden");
    Files.move(preparedSourceArchive, hiddenSourceArchive);
    try {
      Files.createDirectory(preparedSourceArchive);
      int providerCalls = requestCount(source.capture());
      Invocation deriveStart =
          invokeFreshJvm(
              fixture.configFile(),
              source.environment(),
              "start",
              "--target",
              "ontology-refinement",
              "--refinement-plan",
              planPath.toString());
      assertThat(deriveStart.exitCode()).as(deriveStart.errors()).isZero();
      assertThat(deriveStart.output()).contains("lifecycleState=QUEUED");
      assertThat(requestCount(source.capture())).isEqualTo(providerCalls);

      String deriveRunId = runId(deriveStart);
      AnalysisRunRequest deriveRequest;
      try (RunStoreHandle store = RunStoreBootstrap.open(fixture.runStore())) {
        deriveRequest =
            RunStoreBootstrap.reopenPersistedAnalysisRunRequest(
                    store, AnalysisRunId.parse(deriveRunId))
                .request();
      }
      OntologyRunInputs sourceInputs = source.request().ontologyInputs();
      OntologyRunInputs derivedInputs = deriveRequest.ontologyInputs();
      assertThat(derivedInputs)
          .isEqualTo(
              new OntologyRunInputs(
                  sourceInputs.operation(),
                  sourceInputs.evidenceInput(),
                  sourceInputs.navigationPublication(),
                  sourceInputs.persistencePublication(),
                  sourceInputs.profile(),
                  sourceInputs.manifestFingerprint(),
                  sourceInputs.selectedTaskRefs(),
                  sourceInputs.firstRoundCheckpoint(),
                  derivedInputs.modelExecutionConfigurationRef(),
                  sourceInputs.scopeSelection()));
      assertThat(derivedInputs.modelExecutionConfigurationRef())
          .isNotEqualTo(sourceInputs.modelExecutionConfigurationRef());
      assertThat(deriveRequest.selectedSourceBasis())
          .isEqualTo(source.request().selectedSourceBasis());
      List<ObjectNode> frozenV19Documents =
          schemaDocuments(root.resolve("journal"), "model-job-execution-config-v19");
      assertThat(frozenV19Documents).hasSize(1);
      JsonNode frozenExecution = frozenV19Documents.get(0).path("refinementExecution");
      assertThat(frozenExecution.path("profile").asText())
          .isEqualTo("DERIVE_REVIEWED_BUSINESS_VIEW");
      assertThat(frozenExecution.path("plan")).isEqualTo(plan);
      assertThat(frozenExecution.path("planSha256").asText())
          .isEqualTo(canonicalBusinessViewSha256(plan));
      assertThat(frozenExecution.path("declarationState").asText())
          .isEqualTo("PENDING_AUTHENTICATION");
      assertThat(frozenV19Documents.get(0).path("sourceBasis"))
          .isEqualTo(
              OntologyRuntimeCodec.encodeSelectedSourceBasis(
                  source.request().selectedSourceBasis()));
      for (String oldPayload :
          List.of(
              "input",
              "corpus",
              "manifest",
              "fullManifest",
              "useManifest",
              "sourceText",
              "sourceTexts")) {
        assertThat(frozenExecution.findValue(oldPayload))
            .as("v19 must not freeze the old large %s payload", oldPayload)
            .isNull();
      }
    } finally {
      if (Files.exists(preparedSourceArchive)) deleteBusinessViewWorkspace(preparedSourceArchive);
      if (Files.exists(hiddenSourceArchive)) Files.move(hiddenSourceArchive, preparedSourceArchive);
    }
  }

  @Test
  void scopedComputationExecutesWithoutStep06AndPublishesFiveFileStep07V4() throws Exception {
    OntologyProfile regressionProfile = profileWithNonemptyUnusedSets();
    Path root = temporaryDirectory.resolve("scoped-computation-catalog-v4");
    OntologyConfiguredEntryTest.ConfigFixture fixture =
        OntologyConfiguredEntryTest.ConfigFixture.createComplete(root, regressionProfile);
    addScopedStep07V4OutputPolicies(fixture.configFile());

    Path codexHome = Files.createDirectories(root.resolve("codex-home"));
    Path capture = Files.createDirectories(root.resolve("transport-capture"));
    installActualTransport(fixture, capture);
    ObjectNode config = (ObjectNode) JSON.readTree(Files.readString(fixture.configFile()));
    config.with("ontology").putArray("selectedSingleTaskRefs");
    config.with("ontology").putArray("selectedPairTaskRefs");
    Files.write(fixture.configFile(), CODEC.encodeCanonical(config).copyToByteArray());
    Map<String, String> environment = Map.of("P11_CODEX_HOME", codexHome.toString());
    List<String> includedEntries = EntryEvidenceCanonicalStoreContractTest.entryIds(2);
    AnalysisRunOutput computationOutput;
    ModulePublicationReference computationCheckpoint;
    SelectedSourceBasis computationSourceBasis;
    List<String> verifiedComputationFinalTaskRefs;
    JsonNode originalCatalogForContinuation;
    String sourceMenuTaskRef = null;
    String sourceMenuSourceKey = null;
    String sourceMenuShortKey = null;
    String sourceMenuSourceRef = null;
    String sourceMenuBlockRef = null;
    String sourceMenuPath = null;
    String sourceMenuSha256 = null;
    int sourceMenuStartOffsetUtf16 = -1;
    int sourceMenuLengthUtf16 = -1;
    String sourceMenuBodySha256 = null;
    int sourceMenuBodyByteCount = -1;
    JsonNode originalSourceOutcomeForContinuation = null;
    JsonNode originalSourceMapForContinuation = null;

    Invocation start =
        invokeFreshJvm(
            fixture.configFile(),
            environment,
            "start",
            "--target",
            "ontology-catalog",
            "--scope",
            "frontend-registered",
            "--reading-kind",
            "computation",
            "--include-entry",
            includedEntries.get(0),
            "--include-entry",
            includedEntries.get(1),
            "--max-starts",
            "10");
    assertThat(start.exitCode()).as(start.errors()).isZero();
    assertThat(start.output()).contains("lifecycleState=QUEUED");
    String runId = runId(start);
    assertThat(Files.exists(fixture.providerInvocationMarker())).isFalse();

    ObjectNode request = findSchema(fixture.runStore(), "analysis-run-request-v8");
    ObjectNode frozen = findSchema(root.resolve("journal"), "model-job-execution-config-v38");
    assertThat(frozen.path("modelEvidenceProjection").path("ruleVersion").asText())
        .isEqualTo("ontology-model-evidence-projection-v1");
    JsonNode requestInputs = request.path("ontologyInputs");
    JsonNode requestScope = requestInputs.path("scopeSelection");
    assertSavedProfileSetOrderIsDifferentFromTheFrozenWire(fixture, runId, config, request, frozen);
    assertThat(requestInputs.path("operation").asText()).isEqualTo("CATALOG");
    assertThat(requestInputs.path("firstRoundCheckpoint").isNull()).isTrue();
    assertThat(fieldNames(requestScope))
        .containsExactlyInAnyOrder("mode", "receiptSha256", "readingKind", "prerequisiteRuns");
    assertThat(requestScope.path("readingKind").asText()).isEqualTo("COMPUTATION");
    assertThat(requestScope.path("prerequisiteRuns")).isEmpty();
    String scopeReceiptSha256 = requestScope.path("receiptSha256").asText();
    List<String> finalTaskRefs = textValues(requestInputs.path("selectedTaskRefs"));
    assertThat(finalTaskRefs).isNotEmpty();

    JsonNode useExecution = frozen.path("useExecution");
    JsonNode orchestration = frozen.path("orchestration");
    assertThat(frozen.path("upstreamRefs").path("firstRoundCheckpoint").isNull()).isTrue();
    assertThat(orchestration.path("readingKind").asText()).isEqualTo("COMPUTATION");
    assertThat(orchestration.path("prerequisiteRuns")).isEmpty();
    assertThat(orchestration.path("modelProtocol").asText())
        .isEqualTo("urn:sourceanalysis:ontology-computation-response-v1");
    assertThat(useExecution.path("executionBinding").path("serviceTier").asText())
        .isEqualTo("default");
    assertThat(textValues(useExecution.path("expandedTaskRefs")))
        .containsExactlyInAnyOrderElementsOf(finalTaskRefs);
    assertThat(textValues(frozen.path("selectedScope").path("taskRefs")))
        .containsExactlyInAnyOrderElementsOf(finalTaskRefs);

    JsonNode nativeManifest = useExecution.path("useManifest");
    Set<String> nativeComputationTaskRefs = new TreeSet<>();
    Set<String> expectedStageRefs = new TreeSet<>();
    Set<String> selectedComputationEntryIds = new TreeSet<>();
    Set<String> selectedReceiptEntryIds =
        new TreeSet<>(textValues(orchestration.path("scope").path("receipt").path("entryIds")));
    assertThat(selectedReceiptEntryIds).containsAll(includedEntries);
    for (JsonNode task : nativeManifest.path("tasks")) {
      if ("COMPUTATION".equals(task.path("kind").asText())) {
        nativeComputationTaskRefs.add(task.path("taskRef").asText());
      }
      if (finalTaskRefs.contains(task.path("taskRef").asText())
          && "COMPUTATION".equals(task.path("kind").asText())) {
        expectedStageRefs.add(task.path("taskRef").asText());
        assertThat(task.path("dependencyTaskRefs")).isEmpty();
        selectedComputationEntryIds.addAll(textValues(task.path("entryIds")));
      }
    }
    assertThat(nativeComputationTaskRefs).isNotEmpty();
    assertThat(expectedStageRefs)
        .as("the frozen native manifest must retain a nonempty selected COMPUTATION stage")
        .isNotEmpty();
    assertThat(expectedStageRefs).isSubsetOf(nativeComputationTaskRefs);
    assertThat(selectedComputationEntryIds).containsAll(includedEntries);

    Invocation execution =
        invokeFreshJvm(
            fixture.configFile(),
            environment,
            "execute-step",
            "--target",
            "ontology-catalog",
            "--run",
            runId);
    assertThat(execution.exitCode()).as(execution.errors()).isZero();
    assertThat(execution.output()).contains("lifecycleState=FINISHED");

    Invocation inspection =
        invokeFreshJvm(
            fixture.configFile(), environment, "inspect", "--run", runId, "--format", "json");
    assertThat(inspection.exitCode()).as(inspection.errors()).isZero();
    JsonNode inspectionResult = commandResult(inspection);
    assertThat(inspectionResult.path("schemaVersion").asText())
        .isEqualTo("source-analysis-command-result-v4");
    assertThat(inspectionResult.path("operation").asText()).isEqualTo("inspect");
    assertThat(inspectionResult.path("stage").asText()).isEqualTo("COMPUTATION");
    assertThat(inspectionResult.path("runId").asText()).isEqualTo(runId);
    assertThat(inspectionResult.path("lifecycleState").asText()).isEqualTo("FINISHED");
    assertThat(inspectionResult.path("upstream").hasNonNull("firstRoundCheckpoint")).isFalse();
    assertThat(inspectionResult.path("execution").isBoolean()).isTrue();
    assertThat(inspectionResult.path("execution").asBoolean()).isTrue();
    assertThat(inspectionResult.path("contract").isBoolean()).isTrue();
    String cContractDiagnostic =
        "C inspection: stage="
            + inspectionResult.path("stage").asText()
            + ", execution="
            + inspectionResult.path("execution").asText()
            + ", contract="
            + inspectionResult.path("contract").asText()
            + ", scopeComplete="
            + inspectionResult.path("scope").path("requiredScopeComplete").asText()
            + ", semanticReview="
            + inspectionResult.path("semanticReview").asText();
    if (!inspectionResult.path("contract").asBoolean()) {
      int observedStarts = requestCount(capture);
      cContractDiagnostic +=
          ", transportStarts="
              + observedStarts
              + ", fakeStderr="
              + collectReferenceFakeStderrDiagnostic(capture, 1, observedStarts);
      Path firstArguments = capture.resolve("exec-1.args");
      if (Files.isRegularFile(firstArguments)) {
        cContractDiagnostic +=
            ", firstTransportArguments="
                + Files.readAllLines(firstArguments, StandardCharsets.UTF_8).stream()
                    .limit(8)
                    .toList();
      }
      try {
        Class<?> configurationType = Class.forName(CONFIGURED_RUNTIME_CLASS + "$Configuration");
        Object configuration =
            invokeReflective(
                configurationType.getDeclaredMethod("load", Path.class),
                null,
                fixture.configFile());
        Class<?> openedStoresType = Class.forName(CONFIGURED_RUNTIME_CLASS + "$OpenedStores");
        Object diagnosticStores =
            invokeReflective(
                openedStoresType.getDeclaredMethod("open", configurationType), null, configuration);
        try (AutoCloseable stores = (AutoCloseable) diagnosticStores) {
          RunStoreHandle runStore = component(diagnosticStores, "store", RunStoreHandle.class);
          AnalysisRunOutput savedOutput =
              RunStoreBootstrap.reopenAnalysisRunOutput(runStore, AnalysisRunId.parse(runId))
                  .orElseThrow();
          SelectedSourceBasis savedBasis =
              RunStoreBootstrap.reopenPersistedAnalysisRunRequest(
                      runStore, AnalysisRunId.parse(runId))
                  .request()
                  .selectedSourceBasis();
          OntologyScopedComputationCheckpoint savedComputation =
              new OntologyCheckpointReader(
                      component(
                          diagnosticStores, "outputModules", CanonicalModuleArtifactStore.class),
                      component(
                          diagnosticStores,
                          "evidenceSteps",
                          CanonicalAnalysisStepArtifactStore.class),
                      null,
                      org.sourceanalysis.app.adapter.cli.OntologyConfiguredRuntime
                          .scopedProjectionVerifier(runStore, root.resolve("journal")))
                  .reopenScopedComputation(
                      savedOutput.ontologyOutput().catalogCheckpoint(), savedBasis);
          List<String> outcomeStates = new ArrayList<>();
          for (OntologyUsePublishedOutcome outcome : savedComputation.publishedOutcomes()) {
            outcomeStates.add(
                outcome.taskRef()
                    + ":"
                    + outcome.status()
                    + ":structure="
                    + outcome.structureValid()
                    + ":contract="
                    + outcome.contractComplete()
                    + ":codes="
                    + outcome.validation().path("diagnostics").findValuesAsText("reasonCode"));
          }
          cContractDiagnostic += ", outcomes=" + outcomeStates;
        }
      } catch (Exception diagnosticFailure) {
        cContractDiagnostic += ", typedDiagnostic=" + diagnosticFailure.getClass().getSimpleName();
      }
    }
    assertThat(inspectionResult.path("contract").asBoolean()).as(cContractDiagnostic).isTrue();
    assertThat(inspectionResult.path("scope").path("requiredScopeComplete").isBoolean()).isTrue();
    assertThat(inspectionResult.path("scope").path("requiredScopeCompleteMeaning").asText())
        .isEqualTo("SAVED_SCOPED_SELECTION_COVERAGE");
    assertThat(inspectionResult.path("semanticReview").asText()).isEqualTo("CANDIDATE_UNREVIEWED");
    assertThat(textValues(inspectionResult.path("outputs").path("queryableKeys")))
        .containsExactlyInAnyOrder(
            "ONTOLOGY_CATALOG", "ONTOLOGY_COVERAGE", "ONTOLOGY_SOURCE_MAP", "ONTOLOGY_ADMISSION");
    JsonNode admissionState = inspectionResult.path("admission").path("state");
    assertThat(
            admissionState.isMissingNode()
                || admissionState.isNull()
                || "WITHHELD".equals(admissionState.asText()))
        .isTrue();

    assertThat(Files.exists(fixture.providerInvocationMarker())).isTrue();
    int requestCount =
        Integer.parseInt(
            Files.readString(capture.resolve("sequence"), StandardCharsets.UTF_8).trim());
    assertThat(requestCount).isEqualTo(expectedStageRefs.size());
    Set<String> sentTaskRefs = new TreeSet<>();
    for (int index = 1; index <= requestCount; index++) {
      List<String> arguments =
          Files.readAllLines(capture.resolve("exec-" + index + ".args"), StandardCharsets.UTF_8);
      int execIndex = arguments.indexOf("exec");
      int normalTierIndex = arguments.indexOf("service_tier=\"default\"");
      int disableFastModeIndex = arguments.indexOf("--disable");
      assertThat(execIndex).isGreaterThan(0);
      assertThat(normalTierIndex).isGreaterThan(execIndex);
      assertThat(arguments.get(normalTierIndex - 1)).isEqualTo("--config");
      assertThat(arguments.stream().filter("service_tier=\"default\""::equals).count())
          .isEqualTo(1);
      assertThat(arguments).doesNotContain("service_tier=\"fast\"", "--enable");
      assertThat(arguments.stream().filter("--enable"::equals).count()).isZero();
      assertThat(disableFastModeIndex).isGreaterThan(normalTierIndex);
      assertThat(arguments.get(disableFastModeIndex + 1)).isEqualTo("fast_mode");
      assertThat(arguments.stream().filter("fast_mode"::equals).count()).isEqualTo(1);
      String prompt =
          Files.readString(capture.resolve("exec-" + index + ".prompt"), StandardCharsets.UTF_8);
      JsonNode input = structuredInput(prompt);
      assertThat(input.path("schemaVersion").asText()).isEqualTo("ontology-use-input-v2");
      assertThat(fieldNames(input))
          .contains(
              "schemaVersion",
              "task",
              "bodyStore",
              "sourceUnits",
              "uses",
              "necessaryLinks",
              "technicalGaps",
              "queryCandidates",
              "methodCandidates",
              "calleeCandidates");
      JsonNode inputTask = input.path("task");
      assertThat(inputTask.path("kind").asText()).isEqualTo("COMPUTATION");
      String taskRef = inputTask.path("taskRef").asText();
      assertThat(expectedStageRefs).contains(taskRef);
      assertThat(textValues(inputTask.path("entryIds")))
          .isNotEmpty()
          .allSatisfy(entryId -> assertThat(selectedReceiptEntryIds).contains(entryId));
      assertThat(inputTask.path("kindVariant").asText()).isNotBlank();
      assertThat(input.path("queryCandidates").isObject()).isTrue();
      assertThat(input.path("methodCandidates").isObject()).isTrue();
      assertThat(input.path("calleeCandidates").isObject()).isTrue();
      assertThat(input.toString())
          .doesNotContain(
              "scopeReceiptSha256",
              "finalTaskRefsSha256",
              "executionBinding",
              "requestFingerprint",
              "runLedger",
              "runId");
      assertThat(prompt)
          .doesNotContain(
              "scopeReceiptSha256", "finalTaskRefsSha256", "executionBinding", "runLedger");
      JsonNode schema =
          JSON.readTree(
              Files.readString(
                  capture.resolve("exec-" + index + ".schema"), StandardCharsets.UTF_8));
      assertThat(schema.path("properties").path("taskRef").path("const").asText())
          .isEqualTo(taskRef);
      assertThat(schema.path("properties").path("kind").path("const").asText())
          .isEqualTo("COMPUTATION");
      sentTaskRefs.add(taskRef);
    }
    assertThat(sentTaskRefs).containsExactlyInAnyOrderElementsOf(expectedStageRefs);

    Class<?> configurationType = Class.forName(CONFIGURED_RUNTIME_CLASS + "$Configuration");
    Object configuration =
        invokeReflective(
            configurationType.getDeclaredMethod("load", Path.class), null, fixture.configFile());
    Class<?> openedStoresType = Class.forName(CONFIGURED_RUNTIME_CLASS + "$OpenedStores");
    Object openedStores =
        invokeReflective(
            openedStoresType.getDeclaredMethod("open", configurationType), null, configuration);
    try (AutoCloseable stores = (AutoCloseable) openedStores) {
      RunStoreHandle store = component(openedStores, "store", RunStoreHandle.class);
      AnalysisRunOutput output =
          RunStoreBootstrap.reopenAnalysisRunOutput(store, AnalysisRunId.parse(runId))
              .orElseThrow();
      computationOutput = output;
      computationCheckpoint = output.ontologyOutput().catalogCheckpoint();
      PersistedAnalysisRunRequest persistedComputationRequest =
          RunStoreBootstrap.reopenPersistedAnalysisRunRequest(store, AnalysisRunId.parse(runId));
      computationSourceBasis = persistedComputationRequest.request().selectedSourceBasis();
      OntologyScopedComputationCheckpoint verifiedComputation =
          new OntologyCheckpointReader(
                  component(openedStores, "outputModules", CanonicalModuleArtifactStore.class),
                  component(
                      openedStores, "evidenceSteps", CanonicalAnalysisStepArtifactStore.class),
                  null,
                  org.sourceanalysis.app.adapter.cli.OntologyConfiguredRuntime
                      .scopedProjectionVerifier(store, root.resolve("journal")))
              .reopenScopedComputation(computationCheckpoint, computationSourceBasis);
      verifiedComputationFinalTaskRefs =
          verifiedComputation.verifiedScopedSelection().finalTaskRefs();
      assertThat(output.ontologyOutput().kind().name()).isEqualTo("ONTOLOGY_SCOPED_CATALOG");
      assertThat(output.ontologyOutput().singleCheckpoint()).isNull();
      assertThat(output.ontologyOutput().catalogCheckpoint()).isNotNull();
      assertThat(
              findSchema(fixture.runStore(), "analysis-run-output-v12")
                  .path("schemaVersion")
                  .asText())
          .isEqualTo("analysis-run-output-v12");
      assertThat(output.ontologyOutput().catalogCheckpoint().address())
          .isInstanceOf(AnalysisStepModuleAddress.class);
      AnalysisStepModuleAddress address =
          (AnalysisStepModuleAddress) output.ontologyOutput().catalogCheckpoint().address();
      assertThat(address.moduleNumber()).isEqualTo(6);
      assertThat(address.moduleKey()).isEqualTo("ontology-catalog-publisher");

      ReopenedModulePublication reopened =
          component(openedStores, "outputModules", CanonicalModuleArtifactStore.class)
              .reopen(output.ontologyOutput().catalogCheckpoint());
      assertThat(reopened.receipt().moduleVersion()).isEqualTo("v4");
      assertThat(reopened.payloads())
          .extracting(payload -> payload.descriptor().fileName())
          .containsExactlyInAnyOrder(
              "ontology-catalog.json",
              "ontology-pair-results.jsonl",
              "ontology-coverage.json",
              "ontology-source-map.jsonl",
              "ontology-admission.json");
      assertThat(reopened.payloads())
          .extracting(payload -> payload.descriptor().schemaVersion())
          .containsExactlyInAnyOrder(
              "ontology-use-catalog-v2",
              "ontology-use-round-result-v2",
              "ontology-use-coverage-v2",
              "ontology-use-source-map-v2",
              "ontology-use-admission-v2");

      Map<String, JsonNode> documents = payloadDocuments(reopened);
      JsonNode catalog = documents.get("ontology-catalog.json");
      originalCatalogForContinuation = catalog.deepCopy();
      JsonNode embeddedNativeManifest = catalog.path("nativeManifestV1");
      assertThat(catalog.path("schemaVersion").asText()).isEqualTo("ontology-use-catalog-v2");
      assertThat(embeddedNativeManifest.isObject()).isTrue();
      assertThat(CODEC.encodeCanonical(embeddedNativeManifest))
          .isEqualTo(CODEC.encodeCanonical(nativeManifest));
      assertThat(catalog.path("manifestSha256").asText())
          .isEqualTo(sha256(CODEC.encodeCanonical(embeddedNativeManifest).copyToByteArray()));
      assertThat(catalog.path("manifestSha256").asText())
          .isEqualTo(useExecution.path("useManifestSha256").asText());
      assertThat(catalog.path("firstCheckpoint").isNull()).isTrue();
      assertThat(catalog.path("prerequisiteRuns")).isEmpty();
      assertThat(catalog.path("operation").asText()).isEqualTo("CATALOG");
      assertThat(catalog.path("readingKind").asText()).isEqualTo("COMPUTATION");
      assertThat(catalog.path("scopeReceiptSha256").asText()).isEqualTo(scopeReceiptSha256);
      assertThat(catalog.path("selectedScopeSha256").asText())
          .isEqualTo(
              sha256(CODEC.encodeCanonical(JSON.valueToTree(expectedStageRefs)).copyToByteArray()));
      assertThat(catalog.path("candidateRecords").isArray()).isTrue();

      List<JsonNode> resultRecords = jsonlRecords(reopened, "ontology-pair-results.jsonl");
      JsonNode savedOutcomeRow = resultRecords.stream().filter(row -> "OUTCOME".equals(row.path("recordKind").asText())
          && row.path("outcome").path("response").isObject()).findFirst().orElseThrow();
      String draftTask = savedOutcomeRow.path("outcome").path("taskRef").asText();
      ArtifactQuery draftQuery = new ArtifactQuery(runId, BusinessOutputArtifactKey.valueOf("ONTOLOGY_CORRECTION_DRAFT"),
          null, 16_000_000, draftTask);
      CanonicalModuleArtifactStore outputModules =
          component(openedStores, "outputModules", CanonicalModuleArtifactStore.class);
      ArtifactView draftView =
          new OntologyArtifactReader(
                  outputModules,
                  component(
                      openedStores, "evidenceSteps", CanonicalAnalysisStepArtifactStore.class),
                  outputModules,
                  outputModules,
                  null,
                  org.sourceanalysis.app.adapter.cli.OntologyConfiguredRuntime
                      .scopedProjectionVerifier(store, root.resolve("journal")))
          .read(AnalysisRunId.parse(runId), output, draftQuery);
      JsonNode draftResult = JSON.readTree(draftView.contentUtf8());
      assertThat(draftResult.path("schemaVersion").asText()).isEqualTo("ontology-correction-draft-v1");
      assertThat(draftResult.path("dispatchAllowed").asBoolean()).isFalse();
      assertThat(draftResult.path("taskRef").asText()).isEqualTo(draftTask);
      assertThat(draftResult.at("/selectedOutcome/outcomeSha256").asText())
          .isEqualTo(savedOutcomeRow.path("outcomeSha256").asText());
      assertThat(draftResult.toString()).doesNotContain("sourceMap\"", "rawArtifacts", "preparedSnapshot");
      assertThat(draftResult.at("/io/verifiedBytes").asLong()).isPositive();
      assertThat(draftResult.at("/io/streamedBytes").asLong()).isEqualTo(draftResult.at("/io/verifiedBytes").asLong());

      JsonNode resultHeader = resultRecords.get(0);
      JsonNode resultContext = resultHeader.path("context");
      assertThat(resultHeader.path("schemaVersion").asText())
          .isEqualTo("ontology-use-round-result-v2");
      assertThat(fieldNames(resultContext))
          .containsExactlyInAnyOrder(
              "sourceKey",
              "manifestSha256",
              "scopeReceiptSha256",
              "operation",
              "readingKind",
              "prerequisiteRuns",
              "selectedTaskRefs",
              "outcomeCount",
              "executionComplete");
      assertThat(resultContext.path("sourceKey").asText())
          .isEqualTo(embeddedNativeManifest.path("sourceKey").asText());
      assertThat(resultContext.path("manifestSha256").asText())
          .isEqualTo(catalog.path("manifestSha256").asText());
      assertThat(resultContext.path("scopeReceiptSha256").asText()).isEqualTo(scopeReceiptSha256);
      assertThat(resultContext.path("operation").asText()).isEqualTo("CATALOG");
      assertThat(resultContext.path("readingKind").asText()).isEqualTo("COMPUTATION");
      assertThat(resultContext.path("prerequisiteRuns")).isEmpty();
      assertThat(textValues(resultContext.path("selectedTaskRefs")))
          .containsExactlyInAnyOrderElementsOf(expectedStageRefs);
      assertThat(resultContext.path("outcomeCount").asInt()).isEqualTo(resultRecords.size() - 1);

      Set<String> persistedOutcomeRefs = new TreeSet<>();
      for (JsonNode row : resultRecords.subList(1, resultRecords.size())) {
        assertThat(row.path("schemaVersion").asText()).isEqualTo("ontology-use-round-result-v2");
        assertThat(row.path("outcomeWireVersion").asText())
            .isEqualTo("ontology-use-published-outcome-v1");
        assertThat(row.path("outcome").path("kind").asText()).isEqualTo("COMPUTATION");
        assertThat(row.path("outcomeSha256").asText())
            .isEqualTo(sha256(CODEC.encodeCanonical(row.path("outcome")).copyToByteArray()));
        assertThat(row.path("sourceMapSha256").asText()).matches("[0-9a-f]{64}");
        persistedOutcomeRefs.add(row.path("outcome").path("taskRef").asText());
      }
      assertThat(persistedOutcomeRefs).containsExactlyInAnyOrderElementsOf(expectedStageRefs);

      JsonNode coverage = documents.get("ontology-coverage.json");
      JsonNode selectedScope = coverage.path("selectedScope");
      assertThat(coverage.path("schemaVersion").asText()).isEqualTo("ontology-use-coverage-v2");
      assertThat(coverage.path("sourceKey").asText())
          .isEqualTo(resultContext.path("sourceKey").asText());
      assertThat(coverage.path("manifestSha256").asText())
          .isEqualTo(resultContext.path("manifestSha256").asText());
      assertThat(coverage.path("operation").asText()).isEqualTo("CATALOG");
      assertThat(coverage.path("readingKind").asText()).isEqualTo("COMPUTATION");
      assertThat(coverage.path("prerequisiteRuns")).isEmpty();
      assertThat(coverage.path("firstCheckpoint").isNull()).isTrue();
      assertThat(textValues(selectedScope.path("finalTaskRefs")))
          .containsExactlyInAnyOrderElementsOf(finalTaskRefs);
      assertThat(textValues(selectedScope.path("stageTaskRefs")))
          .containsExactlyInAnyOrderElementsOf(expectedStageRefs);
      assertThat(selectedScope.path("scopeReceiptSha256").asText()).isEqualTo(scopeReceiptSha256);
      assertThat(selectedScope.path("finalTaskRefsSha256").asText())
          .isEqualTo(
              sha256(
                  CODEC.encodeCanonical(requestInputs.path("selectedTaskRefs")).copyToByteArray()));
      assertThat(selectedScope.path("stageTaskRefsSha256").asText())
          .isEqualTo(
              sha256(CODEC.encodeCanonical(selectedScope.path("stageTaskRefs")).copyToByteArray()));
      assertThat(coverage.path("counts").path("outcomes").asInt())
          .isEqualTo(resultContext.path("outcomeCount").asInt());
      assertThat(output.ontologyOutput().executionComplete())
          .isEqualTo(coverage.path("executionComplete").asBoolean());
      assertThat(output.ontologyOutput().contractComplete())
          .isEqualTo(coverage.path("contractComplete").asBoolean());

      List<JsonNode> sourceMapRecords = jsonlRecords(reopened, "ontology-source-map.jsonl");
      JsonNode sourceMapHeader = sourceMapRecords.get(0);
      JsonNode sourceMapContext = sourceMapHeader.path("context");
      assertThat(sourceMapHeader.path("schemaVersion").asText())
          .isEqualTo("ontology-use-source-map-v2");
      assertThat(fieldNames(sourceMapContext))
          .containsExactlyInAnyOrder(
              "sourceKey",
              "manifestSha256",
              "scopeReceiptSha256",
              "operation",
              "readingKind",
              "prerequisiteRuns",
              "firstCheckpoint",
              "outcomeCount");
      assertThat(sourceMapContext.path("sourceKey").asText())
          .isEqualTo(embeddedNativeManifest.path("sourceKey").asText());
      assertThat(sourceMapContext.path("manifestSha256").asText())
          .isEqualTo(catalog.path("manifestSha256").asText());
      assertThat(sourceMapContext.path("scopeReceiptSha256").asText())
          .isEqualTo(scopeReceiptSha256);
      assertThat(sourceMapContext.path("firstCheckpoint").isNull()).isTrue();
      assertThat(sourceMapContext.path("prerequisiteRuns")).isEmpty();
      assertThat(sourceMapContext.path("operation").asText()).isEqualTo("CATALOG");
      assertThat(sourceMapContext.path("readingKind").asText()).isEqualTo("COMPUTATION");
      assertThat(sourceMapContext.path("outcomeCount").asInt())
          .isEqualTo(sourceMapRecords.size() - 1);
      Set<String> sourceMapRefs = new TreeSet<>();
      for (JsonNode row : sourceMapRecords.subList(1, sourceMapRecords.size())) {
        assertThat(row.path("schemaVersion").asText()).isEqualTo("ontology-use-source-map-v2");
        assertThat(row.path("sourceMap").isObject()).isTrue();
        assertThat(row.path("sourceMapSha256").asText())
            .isEqualTo(sha256(CODEC.encodeCanonical(row.path("sourceMap")).copyToByteArray()));
        sourceMapRefs.add(row.path("taskRef").asText());
      }
      assertThat(sourceMapRefs).containsExactlyInAnyOrderElementsOf(expectedStageRefs);

      JsonNode admission = documents.get("ontology-admission.json");
      assertThat(admission.path("schemaVersion").asText()).isEqualTo("ontology-use-admission-v2");
      assertThat(admission.path("decision").path("state").asText()).isEqualTo("WITHHELD");
      assertThat(catalog.path("publicationState").asText()).isEqualTo("CANDIDATE_UNREVIEWED");
      assertThat(catalog.path("candidateRecords").findValuesAsText("admissionState"))
          .allSatisfy(state -> assertThat(state).isEqualTo("WITHHELD"))
          .doesNotContain("ACCEPTED");

      OntologyUsePublishedOutcome selectedSourceOutcome = null;
      JsonNode selectedSourceLocator = null;
      for (OntologyUsePublishedOutcome outcome : verifiedComputation.publishedOutcomes()) {
        if (!verifiedComputation
            .verifiedScopedSelection()
            .stageTaskRefs()
            .contains(outcome.taskRef())) {
          continue;
        }
        ObjectNode outcomeSourceMap = outcome.sourceMap();
        if (outcomeSourceMap == null || !outcomeSourceMap.path("sourceLocators").isArray()) {
          continue;
        }
        for (JsonNode locator : outcomeSourceMap.path("sourceLocators")) {
          JsonNode range = locator.path("range");
          if (!locator.path("path").isTextual()
              || locator.path("path").asText().isBlank()
              || !locator.path("path").asText().endsWith("Entry.java")
              || !locator.path("sha256").isTextual()
              || locator.path("sha256").asText().isBlank()
              || !range.isObject()
              || !range.path("startOffsetUtf16").isIntegralNumber()
              || !range.path("lengthUtf16").isIntegralNumber()
              || range.path("startOffsetUtf16").asInt(-1) < 0
              || range.path("lengthUtf16").asInt(-1) <= 0) {
            continue;
          }
          selectedSourceOutcome = outcome;
          selectedSourceLocator = locator.deepCopy();
          break;
        }
        if (selectedSourceOutcome != null) break;
      }
      assertThat(selectedSourceOutcome)
          .as("C-v4 fixture must publish a staged outcome with a physical Entry.java locator")
          .isNotNull();
      assertThat(selectedSourceLocator)
          .as("C-v4 fixture must provide the selected physical locator")
          .isNotNull();

      ObjectNode selectedOutcomeSourceMap = selectedSourceOutcome.sourceMap();
      originalSourceOutcomeForContinuation = selectedSourceOutcome.toJson();
      originalSourceMapForContinuation = selectedOutcomeSourceMap.deepCopy();
      sourceMenuTaskRef = selectedSourceOutcome.taskRef();
      sourceMenuSourceKey = selectedOutcomeSourceMap.path("sourceKey").asText();
      sourceMenuPath = selectedSourceLocator.path("path").asText();
      sourceMenuSha256 = selectedSourceLocator.path("sha256").asText();
      sourceMenuStartOffsetUtf16 =
          selectedSourceLocator.path("range").path("startOffsetUtf16").asInt();
      sourceMenuLengthUtf16 = selectedSourceLocator.path("range").path("lengthUtf16").asInt();
      assertThat(sourceMenuSourceKey).isNotBlank();
      assertThat(verifiedComputation.verifiedScopedSelection().stageTaskRefs())
          .contains(sourceMenuTaskRef);

      Path preparedSourceArchiveRoot =
          Path.of(config.path("paths").path("preparedSourceArchive").asText());
      PreparedSourceArchive preparedSourceArchive =
          new PreparedSourceArchive(preparedSourceArchiveRoot);
      SourcePreparationReader sourcePreparationReader =
          new SourcePreparationReader(
              component(openedStores, "sourceModules", CanonicalModuleArtifactStore.class),
              component(openedStores, "sourceSteps", CanonicalAnalysisStepArtifactStore.class),
              preparedSourceArchive);
      VerifiedSourceTextSet verifiedSourceTexts =
          new PreparedVerifiedSourceTextReader(sourcePreparationReader, preparedSourceArchive)
              .reopen(
                  new VerifiedSourceInventoryReference(
                      computationSourceBasis.preparedSource().publication()));
      final String selectedSourcePath = sourceMenuPath;
      final String selectedSourceSha256 = sourceMenuSha256;
      VerifiedSourceTextDocument selectedSourceDocument =
          verifiedSourceTexts.documents().stream()
              .filter(
                  document ->
                      selectedSourcePath.equals(document.path())
                          && selectedSourceSha256.equals(document.sha256().value()))
              .findFirst()
              .orElse(null);
      assertThat(selectedSourceDocument)
          .as("selected locator must name one reopened R0 verified source document")
          .isNotNull();
      String verifiedSourceText =
          new String(selectedSourceDocument.rawUtf8().copyToByteArray(), StandardCharsets.UTF_8);
      assertThat((long) sourceMenuStartOffsetUtf16 + sourceMenuLengthUtf16)
          .as("selected UTF-16 locator must fit the reopened R0 document")
          .isLessThanOrEqualTo((long) verifiedSourceText.length());
      String selectedSourceBody =
          verifiedSourceText.substring(
              sourceMenuStartOffsetUtf16, sourceMenuStartOffsetUtf16 + sourceMenuLengthUtf16);
      assertThat(selectedSourceBody)
          .as("selected R0 locator must yield a nonempty substring")
          .isNotEmpty();
      byte[] selectedSourceBodyUtf8 = selectedSourceBody.getBytes(StandardCharsets.UTF_8);
      sourceMenuBodySha256 = sha256(selectedSourceBodyUtf8);
      sourceMenuBodyByteCount = selectedSourceBodyUtf8.length;
    }

    Invocation agentCatalog =
        invokeFreshJvm(
            fixture.configFile(),
            environment,
            "artifact",
            "--run",
            runId,
            "--key",
            "ONTOLOGY_CATALOG",
            "--max-bytes",
            "16000000");
    assertThat(agentCatalog.exitCode()).as(agentCatalog.errors()).isZero();
    JsonNode publicCatalog = JSON.readTree(agentCatalog.output());
    assertThat(publicCatalog.path("artifactType").asText())
        .isEqualTo("REPOSITORY_KNOWLEDGE_ONTOLOGY_CATALOG");
    assertThat(publicCatalog.path("schemaVersion").asText()).isEqualTo("ontology-use-catalog-v2");
    assertThat(publicCatalog.path("firstCheckpoint").isNull()).isTrue();
    assertThat(publicCatalog.path("scopeReceiptSha256").asText()).isEqualTo(scopeReceiptSha256);
    assertThat(publicCatalog.path("selectedScopeSha256").asText())
        .isEqualTo(
            sha256(CODEC.encodeCanonical(JSON.valueToTree(expectedStageRefs)).copyToByteArray()));

    Invocation agentCoverage =
        invokeFreshJvm(
            fixture.configFile(),
            environment,
            "artifact",
            "--run",
            runId,
            "--key",
            "ONTOLOGY_COVERAGE",
            "--max-bytes",
            "16000000");
    assertThat(agentCoverage.exitCode()).as(agentCoverage.errors()).isZero();
    JsonNode publicCoverage = JSON.readTree(agentCoverage.output());
    assertThat(publicCoverage.path("schemaVersion").asText()).isEqualTo("ontology-use-coverage-v2");
    assertThat(publicCoverage.path("firstCheckpoint").isNull()).isTrue();
    assertThat(publicCoverage.path("selectedScope").path("scopeReceiptSha256").asText())
        .isEqualTo(scopeReceiptSha256);
    assertThat(textValues(publicCoverage.path("selectedScope").path("finalTaskRefs")))
        .containsExactlyElementsOf(finalTaskRefs);
    assertThat(textValues(publicCoverage.path("selectedScope").path("stageTaskRefs")))
        .containsExactlyElementsOf(expectedStageRefs);
    assertThat(publicCoverage.path("selectedScope").path("finalTaskRefsSha256").asText())
        .isEqualTo(
            sha256(
                CODEC.encodeCanonical(requestInputs.path("selectedTaskRefs")).copyToByteArray()));
    assertThat(publicCoverage.path("selectedScope").path("stageTaskRefsSha256").asText())
        .isEqualTo(
            sha256(
                CODEC
                    .encodeCanonical(publicCoverage.path("selectedScope").path("stageTaskRefs"))
                    .copyToByteArray()));

    Invocation agentSourceMap =
        invokeFreshJvm(
            fixture.configFile(),
            environment,
            "artifact",
            "--run",
            runId,
            "--key",
            "ONTOLOGY_SOURCE_MAP",
            "--max-bytes",
            "16000000");
    assertThat(agentSourceMap.exitCode()).as(agentSourceMap.errors()).isZero();
    List<JsonNode> publicSourceMapRecords = new ArrayList<>();
    for (String line : agentSourceMap.output().lines().toList()) {
      if (!line.isBlank()) publicSourceMapRecords.add(JSON.readTree(line));
    }
    assertThat(publicSourceMapRecords).hasSize(expectedStageRefs.size() + 1);
    JsonNode publicSourceMapHeader = publicSourceMapRecords.get(0);
    assertThat(publicSourceMapHeader.path("schemaVersion").asText())
        .isEqualTo("ontology-use-source-map-v2");
    assertThat(publicSourceMapHeader.path("artifactType").asText())
        .isEqualTo("REPOSITORY_KNOWLEDGE_ONTOLOGY_SOURCE_MAP");
    assertThat(publicSourceMapHeader.path("recordKind").asText()).isEqualTo("HEADER");
    JsonNode publicSourceMapContext = publicSourceMapHeader.path("context");
    assertThat(fieldNames(publicSourceMapContext))
        .containsExactlyInAnyOrder(
            "sourceKey",
            "manifestSha256",
            "scopeReceiptSha256",
            "operation",
            "readingKind",
            "prerequisiteRuns",
            "firstCheckpoint",
            "outcomeCount");
    assertThat(publicSourceMapContext.path("manifestSha256").asText())
        .isEqualTo(publicCatalog.path("manifestSha256").asText());
    assertThat(publicSourceMapContext.path("scopeReceiptSha256").asText())
        .isEqualTo(publicCoverage.path("selectedScope").path("scopeReceiptSha256").asText());
    assertThat(publicSourceMapContext.path("operation").asText()).isEqualTo("CATALOG");
    assertThat(publicSourceMapContext.path("readingKind").asText()).isEqualTo("COMPUTATION");
    assertThat(publicSourceMapContext.path("prerequisiteRuns")).isEmpty();
    assertThat(publicSourceMapContext.path("firstCheckpoint").isNull()).isTrue();
    assertThat(publicSourceMapContext.path("outcomeCount").asInt())
        .isEqualTo(publicSourceMapRecords.size() - 1);
    Set<String> publicSourceMapRefs = new TreeSet<>();
    for (JsonNode row : publicSourceMapRecords.subList(1, publicSourceMapRecords.size())) {
      assertThat(row.path("schemaVersion").asText()).isEqualTo("ontology-use-source-map-v2");
      assertThat(row.path("artifactType").asText())
          .isEqualTo("REPOSITORY_KNOWLEDGE_ONTOLOGY_SOURCE_MAP");
      assertThat(row.path("recordKind").asText()).isEqualTo("SOURCE_MAP");
      assertThat(row.path("sourceMap").isObject()).isTrue();
      assertThat(row.path("sourceMapSha256").asText()).matches("[0-9a-f]{64}");
      assertThat(row.path("sourceMapSha256").asText())
          .isEqualTo(sha256(CODEC.encodeCanonical(row.path("sourceMap")).copyToByteArray()));
      publicSourceMapRefs.add(row.path("taskRef").asText());
    }
    assertThat(publicSourceMapRefs).containsExactlyInAnyOrderElementsOf(expectedStageRefs);

    Invocation agentAdmission =
        invokeFreshJvm(
            fixture.configFile(),
            environment,
            "artifact",
            "--run",
            runId,
            "--key",
            "ONTOLOGY_ADMISSION",
            "--max-bytes",
            "16000000");
    assertThat(agentAdmission.exitCode()).as(agentAdmission.errors()).isZero();
    JsonNode publicAdmission = JSON.readTree(agentAdmission.output());
    assertThat(publicAdmission.path("schemaVersion").asText())
        .isEqualTo("ontology-use-admission-v2");
    assertThat(publicAdmission.path("artifactType").asText())
        .isEqualTo("REPOSITORY_KNOWLEDGE_ONTOLOGY_ADMISSION");
    assertThat(publicAdmission.path("decision").path("state").asText()).isEqualTo("WITHHELD");
    assertThat(publicAdmission.path("decision").path("reviewBasis").asText())
        .isEqualTo("UNREVIEWED");
    ObjectNode publicCatalogForAdmission = (ObjectNode) publicCatalog.deepCopy();
    publicCatalogForAdmission.remove("artifactType");
    publicCatalogForAdmission.remove("artifactId");
    assertThat(publicAdmission.path("catalogSha256").asText())
        .isEqualTo(sha256(CODEC.encodeCanonical(publicCatalogForAdmission).copyToByteArray()));
    ObjectNode publicScopeBinding = JSON.createObjectNode();
    publicScopeBinding.put("manifestSha256", publicCatalog.path("manifestSha256").asText());
    publicScopeBinding.put(
        "finalTaskRefsSha256",
        publicCoverage.path("selectedScope").path("finalTaskRefsSha256").asText());
    publicScopeBinding.put(
        "stageTaskRefsSha256",
        publicCoverage.path("selectedScope").path("stageTaskRefsSha256").asText());
    publicScopeBinding.put("operation", "CATALOG");
    publicScopeBinding.put("readingKind", "COMPUTATION");
    publicScopeBinding.put("stageKind", "COMPUTATION");
    publicScopeBinding.putArray("prerequisiteRuns");
    assertThat(publicAdmission.path("scopeSha256").asText())
        .isEqualTo(sha256(CODEC.encodeCanonical(publicScopeBinding).copyToByteArray()));

    int providerCallsBeforeSourceMenu = requestCount(capture);
    Invocation sourceMenu =
        invokeFreshJvm(
            fixture.configFile(),
            environment,
            "artifact",
            "--run",
            runId,
            "--key",
            "ONTOLOGY_REFINEMENT_SOURCE_MENU",
            "--task-ref",
            sourceMenuTaskRef,
            "--max-bytes",
            "16000000");
    assertThat(sourceMenu.exitCode()).as(sourceMenu.errors()).isZero();
    assertThat(requestCount(capture)).isEqualTo(providerCallsBeforeSourceMenu);
    JsonNode publicSourceMenu = JSON.readTree(sourceMenu.output());
    assertThat(fieldNames(publicSourceMenu))
        .containsExactlyInAnyOrder(
            "schemaVersion",
            "baseCatalogCheckpoint",
            "taskRef",
            "sourceMenuReceiptSha256",
            "items",
            "gaps");
    assertThat(publicSourceMenu.path("schemaVersion").asText())
        .isEqualTo("ontology-refinement-source-menu-v1");
    assertThat(publicSourceMenu.path("baseCatalogCheckpoint"))
        .isEqualTo(moduleReferenceJson(computationCheckpoint));
    assertThat(publicSourceMenu.path("taskRef").asText()).isEqualTo(sourceMenuTaskRef);
    assertThat(publicSourceMenu.path("sourceMenuReceiptSha256").asText()).matches("[0-9a-f]{64}");
    assertThat(publicSourceMenu.path("items").isArray()).isTrue();
    assertThat(publicSourceMenu.path("items")).isNotEmpty();
    assertThat(publicSourceMenu.path("gaps").isArray()).isTrue();

    JsonNode matchingSourceMenuItem = null;
    for (JsonNode item : publicSourceMenu.path("items")) {
      if ("LOCATOR_SLICE".equals(item.path("mode").asText())) {
        JsonNode physical = item.path("physical");
        JsonNode physicalRange = physical.path("range");
        if (sourceMenuPath.equals(physical.path("path").asText())
            && sourceMenuSha256.equals(physical.path("sha256").asText())
            && sourceMenuStartOffsetUtf16 == physicalRange.path("startOffsetUtf16").asInt(-1)
            && sourceMenuLengthUtf16 == physicalRange.path("lengthUtf16").asInt(-1)) {
          matchingSourceMenuItem = item;
          break;
        }
      }
    }
    assertThat(matchingSourceMenuItem)
        .as("program-issued C-v4 menu must contain the selected physical locator")
        .isNotNull();
    assertThat(
            matchingSourceMenuItem.path("shortKey").isTextual()
                && !matchingSourceMenuItem.path("shortKey").asText().isBlank())
        .isTrue();
    sourceMenuShortKey = matchingSourceMenuItem.path("shortKey").asText();
    assertThat(matchingSourceMenuItem.path("sourceTaskRef").asText()).isEqualTo(sourceMenuTaskRef);
    assertThat(matchingSourceMenuItem.path("sourceKey").asText()).isEqualTo(sourceMenuSourceKey);
    assertThat(
            matchingSourceMenuItem.path("sourceRef").isTextual()
                && !matchingSourceMenuItem.path("sourceRef").asText().isBlank())
        .isTrue();
    sourceMenuSourceRef = matchingSourceMenuItem.path("sourceRef").asText();
    assertThat(
            matchingSourceMenuItem.path("blockRef").isTextual()
                && !matchingSourceMenuItem.path("blockRef").asText().isBlank())
        .isTrue();
    sourceMenuBlockRef = matchingSourceMenuItem.path("blockRef").asText();
    assertThat(matchingSourceMenuItem.path("physical").path("path").asText())
        .isEqualTo(sourceMenuPath);
    assertThat(matchingSourceMenuItem.path("physical").path("sha256").asText())
        .isEqualTo(sourceMenuSha256);
    assertThat(
            matchingSourceMenuItem
                .path("physical")
                .path("range")
                .path("startOffsetUtf16")
                .asInt(-1))
        .isEqualTo(sourceMenuStartOffsetUtf16);
    assertThat(matchingSourceMenuItem.path("physical").path("range").path("lengthUtf16").asInt(-1))
        .isEqualTo(sourceMenuLengthUtf16);
    assertThat(matchingSourceMenuItem.path("bodySha256").asText()).isEqualTo(sourceMenuBodySha256);
    assertThat(matchingSourceMenuItem.path("bodySha256").asText()).matches("[0-9a-f]{64}");
    assertThat(matchingSourceMenuItem.path("bodyByteCount").asInt(-1))
        .isEqualTo(sourceMenuBodyByteCount);

    String foreignTaskRef =
        finalTaskRefs.stream()
            .filter(candidate -> !expectedStageRefs.contains(candidate))
            .findFirst()
            .orElse("final-foreign-task-ref");
    assertThat(foreignTaskRef).isNotEqualTo(sourceMenuTaskRef);
    int providerCallsBeforeForeignSourceMenu = requestCount(capture);
    Invocation foreignSourceMenu =
        invokeFreshJvm(
            fixture.configFile(),
            environment,
            "artifact",
            "--run",
            runId,
            "--key",
            "ONTOLOGY_REFINEMENT_SOURCE_MENU",
            "--task-ref",
            foreignTaskRef,
            "--max-bytes",
            "16000000");
    assertThat(foreignSourceMenu.exitCode()).isNotZero();
    assertThat(requestCount(capture)).isEqualTo(providerCallsBeforeForeignSourceMenu);

    JsonNode inheritedBudget = frozen.path("orchestration").path("budget");
    assertThat(fieldNames(inheritedBudget))
        .containsExactlyInAnyOrder(
            "maxStarts",
            "maxConcurrency",
            "quotaScope",
            "cohortId",
            "sourceBasisSha256",
            "completeGeneratedEntryIds",
            "cohortMaxConcurrency");
    String inheritedCohortId = inheritedBudget.path("cohortId").asText();
    String inheritedSourceBasisSha256 = inheritedBudget.path("sourceBasisSha256").asText();
    String inheritedQuotaScope = inheritedBudget.path("quotaScope").asText();
    int inheritedMaxStarts = inheritedBudget.path("maxStarts").asInt(-1);
    int inheritedMaxConcurrency = inheritedBudget.path("maxConcurrency").asInt(-1);
    int inheritedCohortMaxConcurrency = inheritedBudget.path("cohortMaxConcurrency").asInt(-1);
    assertThat(inheritedCohortId).matches("[0-9a-f]{64}");
    assertThat(inheritedSourceBasisSha256).matches("[0-9a-f]{64}");
    assertThat(inheritedQuotaScope).isNotBlank();
    assertThat(inheritedBudget.path("maxStarts").isIntegralNumber()).isTrue();
    assertThat(inheritedBudget.path("maxConcurrency").isIntegralNumber()).isTrue();
    assertThat(inheritedBudget.path("cohortMaxConcurrency").isIntegralNumber()).isTrue();
    assertThat(inheritedMaxStarts).isPositive();
    assertThat(inheritedMaxConcurrency).isPositive();
    assertThat(inheritedCohortMaxConcurrency).isPositive();
    List<String> inheritedEntryIds = textValues(inheritedBudget.path("completeGeneratedEntryIds"));
    assertThat(inheritedEntryIds).isNotEmpty();
    assertThat(inheritedEntryIds).allSatisfy(entryId -> assertThat(entryId).isNotBlank());
    assertThat(inheritedEntryIds)
        .containsExactlyElementsOf(inheritedEntryIds.stream().sorted().toList());

    PrivateModelJobResultStore inheritedBudgetStore =
        new PrivateModelJobResultStore(
            root.resolve("journal"), AnalysisRunId.parse(runId), "ontology-single-entry");
    ReadingBudgetBinding inheritedBudgetBinding =
        inheritedBudgetStore.bindOntologyReadingBudget(
            inheritedSourceBasisSha256,
            inheritedEntryIds,
            inheritedMaxStarts,
            inheritedCohortMaxConcurrency);
    assertThat(inheritedBudgetBinding.cohortId()).isEqualTo(inheritedCohortId);
    assertThat(inheritedBudgetBinding.sourceBasisSha256()).isEqualTo(inheritedSourceBasisSha256);
    assertThat(inheritedBudgetBinding.entryIds()).containsExactlyElementsOf(inheritedEntryIds);
    assertThat(inheritedBudgetBinding.maxStarts()).isEqualTo(inheritedMaxStarts);
    assertThat(inheritedBudgetBinding.maxConcurrency()).isEqualTo(inheritedCohortMaxConcurrency);
    ObjectNode budgetBeforeNonemptyExecute =
        inheritedBudgetStore.ontologyReadingBudget(inheritedBudgetBinding);

    assertThat(computationOutput.ontologyOutput().catalogCheckpoint())
        .isEqualTo(computationCheckpoint);
    assertThat(verifiedComputationFinalTaskRefs).containsExactlyInAnyOrderElementsOf(finalTaskRefs);

    Path currentOutputPolicy =
        Path.of(config.path("policies").path("output").asText()).toRealPath();
    Path refinementOutputPolicy = root.resolve("refinement-output-policy.json");
    Files.write(refinementOutputPolicy, Files.readAllBytes(currentOutputPolicy));
    ObjectNode refinementConfig = config.deepCopy();
    refinementConfig
        .with("policies")
        .put("output", refinementOutputPolicy.toAbsolutePath().toString());
    Path refinementConfigFile = root.resolve("repository-run-refinement-config-v5.json");
    Files.write(refinementConfigFile, CODEC.encodeCanonical(refinementConfig).copyToByteArray());
    addScopedV4OutputPolicies(
        refinementConfigFile,
        new ScopedV4Policy(
            "REPOSITORY_KNOWLEDGE_ONTOLOGY_CATALOG",
            "ontology-refinement-catalog-v2",
            "repository-knowledge-ontology-catalog",
            "application/json",
            "STANDALONE_JSON"),
        new ScopedV4Policy(
            "REPOSITORY_KNOWLEDGE_ONTOLOGY_COVERAGE",
            "ontology-refinement-coverage-v2",
            "repository-knowledge-ontology-coverage",
            "application/json",
            "STANDALONE_JSON"),
        new ScopedV4Policy(
            "REPOSITORY_KNOWLEDGE_ONTOLOGY_REFINEMENT",
            "ontology-refinement-log-v2",
            "repository-knowledge-ontology-refinement",
            "application/x-ndjson",
            "CANONICAL_JSONL"),
        new ScopedV4Policy(
            "REPOSITORY_KNOWLEDGE_ONTOLOGY_SOURCE_MAP",
            "ontology-refinement-source-map-v2",
            "repository-knowledge-ontology-source-map",
            "application/x-ndjson",
            "CANONICAL_JSONL"),
        new ScopedV4Policy(
            "REPOSITORY_KNOWLEDGE_ONTOLOGY_ADMISSION",
            "ontology-refinement-admission-v2",
            "repository-knowledge-ontology-admission",
            "application/json",
            "STANDALONE_JSON"));

    List<String> sortedFinalTaskRefs = verifiedComputationFinalTaskRefs.stream().sorted().toList();
    ArrayNode canonicalFinalTaskRefs = JSON.createArrayNode();
    sortedFinalTaskRefs.forEach(canonicalFinalTaskRefs::add);
    ObjectNode refinementPlan = JSON.createObjectNode();
    refinementPlan.put("schemaVersion", "ontology-refinement-plan-v4");
    refinementPlan.put("planId", "scoped-computation-refinement-v4-zero-task");
    refinementPlan.set(
        "baseCatalogCheckpoint",
        org.sourceanalysis.app.analysis.knowledge.OntologyPublicationSupport.metadataNode(
            computationCheckpoint));
    ObjectNode refinementScope = refinementPlan.putObject("scope");
    refinementScope.put(
        "fingerprint", sha256(CODEC.encodeCanonical(canonicalFinalTaskRefs).copyToByteArray()));
    refinementScope.set("taskRefs", canonicalFinalTaskRefs);
    refinementPlan.putObject("budget").put("maxStarts", 1).put("maxConcurrency", 1);
    refinementPlan.putNull("privateImport");
    refinementPlan.putNull("historicalReplay");
    refinementPlan.putNull("reviewedSupplement");
    refinementPlan.putNull("recordCorrectionPolicy");
    refinementPlan.putArray("tasks");
    assertThat(refinementPlan.path("tasks")).isEmpty();
    assertThat(fieldNames(refinementPlan))
        .containsExactlyInAnyOrder(
            "schemaVersion",
            "planId",
            "baseCatalogCheckpoint",
            "scope",
            "budget",
            "privateImport",
            "historicalReplay",
            "reviewedSupplement",
            "recordCorrectionPolicy",
            "tasks");
    Path refinementPlanFile = root.resolve("scoped-computation-refinement-v4-zero-task.json");
    Files.write(refinementPlanFile, CODEC.encodeCanonical(refinementPlan).copyToByteArray());

    OntologyRefinementInput.Scope scopedRefinementScope =
        new OntologyRefinementInput.Scope(
            refinementScope.path("fingerprint").asText(), sortedFinalTaskRefs);
    OntologyRefinementInput.Budget scopedRefinementBudget =
        new OntologyRefinementInput.Budget(
            refinementPlan.path("planId").asText(),
            refinementPlan.path("budget").path("maxStarts").asInt(),
            refinementPlan.path("budget").path("maxConcurrency").asInt(),
            0);
    Object computationBaseConfiguration = configuredConfiguration(fixture.configFile());
    Object computationBaseStores = configuredStores(computationBaseConfiguration);
    try (AutoCloseable stores = (AutoCloseable) computationBaseStores) {
      assertScopedRefinementPrivateInputHandoff(
          computationBaseConfiguration,
          computationBaseStores,
          computationCheckpoint,
          computationSourceBasis,
          reopenRequest(fixture.configFile(), runId).request().ontologyInputs().scopeSelection(),
          scopedRefinementScope,
          scopedRefinementBudget);
    }

    int providerCallsBeforeRefinement = requestCount(capture);
    Invocation refinementStart =
        invokeFreshJvm(
            refinementConfigFile,
            environment,
            "start",
            "--target",
            "ontology-refinement",
            "--refinement-plan",
            refinementPlanFile.toString());
    assertThat(refinementStart.exitCode()).as(refinementStart.errors()).isZero();
    assertThat(refinementStart.output()).contains("lifecycleState=QUEUED");
    String refinementRun = runId(refinementStart);
    assertThat(requestCount(capture)).isEqualTo(providerCallsBeforeRefinement);

    PersistedAnalysisRunRequest persistedRefinement =
        reopenRequest(refinementConfigFile, refinementRun);
    assertThat(persistedRefinement.request().ontologyInputs().firstRoundCheckpoint()).isNull();
    assertThat(persistedRefinement.request().ontologyInputs().scopeSelection()).isNotNull();
    assertThat(persistedRefinement.request().selectedSourceBasis())
        .isEqualTo(computationSourceBasis);
    List<ObjectNode> frozenV12Documents =
        schemaDocuments(root.resolve("journal"), "model-job-execution-config-v12");
    assertThat(frozenV12Documents).hasSize(1);
    ObjectNode refinementFrozen =
        frozenV12Documents.stream()
            .filter(value -> value.path("refinementExecution").isObject())
            .findFirst()
            .orElseThrow(() -> new AssertionError("missing v12 refinement branch"));
    assertThat(fieldNames(refinementFrozen))
        .containsExactlyInAnyOrder(
            "schemaVersion",
            "normalizedConfig",
            "profile",
            "sourceBasis",
            "upstreamRefs",
            "selectedScope",
            "manifest",
            "outputControls",
            "modelSettings",
            "useExecution",
            "refinementExecution",
            "orchestration");
    assertThat(refinementFrozen.path("schemaVersion").asText())
        .isEqualTo("model-job-execution-config-v12");
    assertThat(refinementFrozen.path("useExecution").isNull()).isTrue();
    assertThat(refinementFrozen.path("orchestration").isNull()).isTrue();
    assertThat(refinementFrozen.path("refinementExecution").isObject()).isTrue();
    assertThat(refinementFrozen.path("upstreamRefs").path("firstRoundCheckpoint").isNull())
        .isTrue();
    assertThat(refinementFrozen.path("upstreamRefs").path("baseCatalogCheckpoint"))
        .isEqualTo(moduleReferenceJson(computationCheckpoint));
    JsonNode frozenPlan = refinementFrozen.path("refinementExecution").path("plan");
    assertThat(frozenPlan).isEqualTo(refinementPlan);
    assertThat(refinementFrozen.path("refinementExecution").path("planSha256").asText())
        .isEqualTo(sha256(CODEC.encodeCanonical(refinementPlan).copyToByteArray()));
    assertThat(
            refinementFrozen
                .path("refinementExecution")
                .path("executionBinding")
                .path("serviceTier")
                .asText())
        .isEqualTo("default");
    assertThat(
            refinementFrozen
                .path("refinementExecution")
                .path("resourceDigests")
                .path("promptBundleSha256")
                .isNull())
        .isTrue();
    assertThat(
            refinementFrozen
                .path("refinementExecution")
                .path("resourceDigests")
                .path("schemaBundleSha256")
                .isNull())
        .isTrue();

    Invocation refinementExecution =
        invokeFreshJvm(
            refinementConfigFile,
            environment,
            "execute-step",
            "--target",
            "ontology-refinement",
            "--run",
            refinementRun,
            "--refinement-plan",
            refinementPlanFile.toString());
    assertThat(refinementExecution.exitCode()).as(refinementExecution.errors()).isZero();
    assertThat(refinementExecution.output()).contains("lifecycleState=FINISHED");
    assertThat(requestCount(capture)).isEqualTo(providerCallsBeforeRefinement);

    Invocation refinementInspection =
        invokeFreshJvm(
            refinementConfigFile,
            environment,
            "inspect",
            "--run",
            refinementRun,
            "--format",
            "json");
    assertThat(refinementInspection.exitCode()).as(refinementInspection.errors()).isZero();
    JsonNode refinementInspectionResult = commandResult(refinementInspection);
    assertThat(refinementInspectionResult.path("schemaVersion").asText())
        .isEqualTo("source-analysis-command-result-v4");
    assertThat(refinementInspectionResult.path("operation").asText()).isEqualTo("inspect");
    assertThat(refinementInspectionResult.path("runId").asText()).isEqualTo(refinementRun);
    assertThat(refinementInspectionResult.path("lifecycleState").asText()).isEqualTo("FINISHED");
    assertThat(refinementInspectionResult.path("upstream").path("firstRoundCheckpoint").isNull())
        .isTrue();
    assertThat(refinementInspectionResult.path("outputs").path("checkpoint").path("runId").asText())
        .isEqualTo(refinementRun);
    assertThat(textValues(refinementInspectionResult.path("outputs").path("queryableKeys")))
        .contains(
            "ONTOLOGY_CATALOG", "ONTOLOGY_COVERAGE", "ONTOLOGY_SOURCE_MAP", "ONTOLOGY_ADMISSION");
    assertThat(requestCount(capture)).isEqualTo(providerCallsBeforeRefinement);

    AnalysisRunOutput refinedOutput;
    ModulePublicationReference refinedCheckpoint;
    JsonNode refinedCatalog;
    Set<String> originalCandidateTaskRefs = new TreeSet<>();
    for (JsonNode candidate : originalCatalogForContinuation.path("candidateRecords")) {
      JsonNode taskRef = candidate.path("ref").path("taskRef");
      if (taskRef.isTextual()) originalCandidateTaskRefs.add(taskRef.asText());
    }
    assertThat(originalCandidateTaskRefs).isNotEmpty();
    Object refinementConfiguration = configuredConfiguration(refinementConfigFile);
    Object refinementStores = configuredStores(refinementConfiguration);
    Object baseConfiguration = configuredConfiguration(fixture.configFile());
    Object baseStores = configuredStores(baseConfiguration);
    try (AutoCloseable stores = (AutoCloseable) refinementStores;
        AutoCloseable originalBaseStores = (AutoCloseable) baseStores) {
      RunStoreHandle store = component(refinementStores, "store", RunStoreHandle.class);
      RunStoreHandle baseStore = component(baseStores, "store", RunStoreHandle.class);
      refinedOutput =
          RunStoreBootstrap.reopenAnalysisRunOutput(store, AnalysisRunId.parse(refinementRun))
              .orElseThrow();
      refinedCheckpoint = refinedOutput.ontologyOutput().catalogCheckpoint();
      assertThat(refinedOutput.ontologyOutput().kind().name()).isEqualTo("ONTOLOGY_SCOPED_CATALOG");
      assertThat(refinedOutput.ontologyOutput().singleCheckpoint()).isNull();
      assertThat(refinedOutput.ontologyOutput().sourceBasis()).isEqualTo(computationSourceBasis);
      assertThat(refinedCheckpoint).isNotNull();

      ReopenedModulePublication refinedPublication =
          component(refinementStores, "outputModules", CanonicalModuleArtifactStore.class)
              .reopen(refinedCheckpoint);
      assertThat(refinedPublication.receipt().moduleVersion()).isEqualTo("v5");
      ReopenedModulePublication computationPublication =
          component(baseStores, "outputModules", CanonicalModuleArtifactStore.class)
              .reopen(computationCheckpoint);
      assertThat(refinedPublication.receipt().upstreamArtifacts())
          .containsAll(
              computationPublication.receipt().payloadArtifacts().stream()
                  .map(
                      descriptor ->
                          new ArtifactReference(descriptor.artifactId(), descriptor.sha256()))
                  .toList());
      assertThat(refinedPublication.payloads())
          .extracting(payload -> payload.descriptor().fileName())
          .containsExactlyInAnyOrder(
              "ontology-catalog.json",
              "ontology-refinement.jsonl",
              "ontology-coverage.json",
              "ontology-source-map.jsonl",
              "ontology-admission.json");
      assertThat(refinedPublication.payloads())
          .extracting(payload -> payload.descriptor().schemaVersion())
          .containsExactlyInAnyOrder(
              "ontology-refinement-catalog-v2",
              "ontology-refinement-log-v2",
              "ontology-refinement-coverage-v2",
              "ontology-refinement-source-map-v2",
              "ontology-refinement-admission-v2");

      Map<String, JsonNode> refinedDocuments = payloadDocuments(refinedPublication);
      refinedCatalog = refinedDocuments.get("ontology-catalog.json");
      assertThat(refinedCatalog.path("schemaVersion").asText())
          .isEqualTo("ontology-refinement-catalog-v2");
      assertThat(refinedCatalog.path("sourceBasis"))
          .isEqualTo(
              org.sourceanalysis.app.analysis.knowledge.OntologyPublicationSupport.metadataNode(
                  computationSourceBasis));
      assertThat(refinedCatalog.path("scope")).isEqualTo(refinementPlan.path("scope"));
      assertThat(refinedCatalog.path("baseCheckpoint").path("catalogCheckpoint"))
          .isEqualTo(refinementPlan.path("baseCatalogCheckpoint"));
      Set<String> refinedCandidateTaskRefs = new TreeSet<>();
      for (JsonNode candidate : refinedCatalog.path("projectionData").path("candidateRecords")) {
        JsonNode taskRef = candidate.path("identity").path("taskRef");
        if (taskRef.isTextual()) refinedCandidateTaskRefs.add(taskRef.asText());
      }
      assertThat(refinedCandidateTaskRefs).containsAll(originalCandidateTaskRefs);

      org.sourceanalysis.app.runtime.OntologyArtifactReader freshReader =
          new org.sourceanalysis.app.runtime.OntologyArtifactReader(
              component(refinementStores, "outputModules", CanonicalModuleArtifactStore.class),
              component(
                  refinementStores, "evidenceSteps", CanonicalAnalysisStepArtifactStore.class),
              component(baseStores, "outputModules", CanonicalModuleArtifactStore.class),
              component(refinementStores, "outputModules", CanonicalModuleArtifactStore.class),
              null,
              org.sourceanalysis.app.adapter.cli.OntologyConfiguredRuntime
                  .scopedProjectionVerifier(baseStore, root.resolve("journal")));
      JsonNode freshRefinedCatalog = freshReader.reopenScopedRefined(refinedCheckpoint).toJson();
      assertThat(freshRefinedCatalog.path("sourceBasis"))
          .isEqualTo(refinedCatalog.path("sourceBasis"));
      assertThat(freshRefinedCatalog.path("baseCheckpoint"))
          .isEqualTo(refinedCatalog.path("baseCheckpoint"));
      assertThat(freshRefinedCatalog.path("projectionData").path("candidateRecords")).isNotEmpty();
    }
    assertThat(
            refinementInspectionResult
                .path("outputs")
                .path("checkpoint")
                .path("receiptSha256")
                .asText())
        .isEqualTo(refinedCheckpoint.moduleReceiptSha256().value());

    Invocation refinementCatalogArtifact =
        invokeFreshJvm(
            refinementConfigFile,
            environment,
            "artifact",
            "--run",
            refinementRun,
            "--key",
            "ONTOLOGY_CATALOG",
            "--max-bytes",
            "16000000");
    assertThat(refinementCatalogArtifact.exitCode())
        .as(refinementCatalogArtifact.errors())
        .isZero();
    JsonNode publicRefinedCatalog = JSON.readTree(refinementCatalogArtifact.output());
    assertThat(publicRefinedCatalog.path("schemaVersion").asText())
        .isEqualTo("ontology-refinement-catalog-v2");
    assertThat(publicRefinedCatalog.path("projectionData").path("candidateRecords")).isNotEmpty();
    assertThat(refinementCatalogArtifact.output())
        .contains(originalCandidateTaskRefs.iterator().next());

    for (String key : List.of("ONTOLOGY_COVERAGE", "ONTOLOGY_SOURCE_MAP", "ONTOLOGY_ADMISSION")) {
      Invocation refinementArtifact = invokeFreshJvm(
          refinementConfigFile, environment, "artifact", "--run", refinementRun,
          "--key", key, "--max-bytes", "16000000");
      assertThat(refinementArtifact.exitCode()).as(key + ": " + refinementArtifact.errors()).isZero();
      assertThat(refinementArtifact.output()).as(key).isNotBlank();
    }

    Invocation refinementHtmlArtifact =
        invokeFreshJvm(
            refinementConfigFile,
            environment,
            "artifact",
            "--run",
            refinementRun,
            "--key",
            "ONTOLOGY_VIEW_HTML",
            "--max-bytes",
            "16000000");
    assertThat(refinementHtmlArtifact.exitCode()).as(refinementHtmlArtifact.errors()).isZero();
    assertThat(refinementHtmlArtifact.output())
        .startsWith("<!doctype html>")
        .contains(
            "有效目录版本：ontology-refinement-catalog-v2",
            "基础目录结果：" + computationCheckpoint.moduleReceiptId().value(),
            "<script id=\"refined-ontology-data\" type=\"application/json\">");
    assertThat(requestCount(capture)).isEqualTo(providerCallsBeforeRefinement);

    assertProfileDriftRejectedBeforeAnotherProviderRequest(
        root, refinementConfig, refinementPlanFile, environment, capture);

    ObjectNode nonemptyRefinementPlan = refinementPlan.deepCopy();
    nonemptyRefinementPlan.put("planId", "scoped-computation-refinement-v4-issued-build");
    ArrayNode nonemptyTasks = (ArrayNode) nonemptyRefinementPlan.path("tasks");
    assertThat(nonemptyTasks).isEmpty();
    ObjectNode taskEnvelope = nonemptyTasks.addObject();
    ObjectNode buildTask = taskEnvelope.putObject("task");
    buildTask.put("taskKey", "scoped-computation-entry-build");
    buildTask.put("kind", "BUILD");
    buildTask.put("question", "What source-defined object is represented by this code slice?");
    buildTask.putArray("scopeTaskRefs").add(sourceMenuTaskRef);
    buildTask.putArray("candidateMenu");
    buildTask.putArray("recordKinds").add("objects");
    ObjectNode providerConfiguration =
        (ObjectNode) config.path("modelJobs").path("provider").deepCopy();
    buildTask
        .putObject("modelConfiguration")
        .put("model", providerConfiguration.path("model").asText())
        .put("reasoningEffort", providerConfiguration.path("reasoningEffort").asText())
        .put("serviceTier", "default")
        .put("fastMode", false);
    ObjectNode sourceAddress = buildTask.putArray("sourceMenu").addObject();
    for (String field :
        List.of("shortKey", "sourceTaskRef", "sourceKey", "sourceRef", "blockRef")) {
      sourceAddress.set(field, matchingSourceMenuItem.path(field).deepCopy());
    }
    taskEnvelope.put(
        "sourceMenuReceiptSha256", publicSourceMenu.path("sourceMenuReceiptSha256").asText());
    assertThat(fieldNames(taskEnvelope))
        .containsExactlyInAnyOrder("task", "sourceMenuReceiptSha256");
    assertThat(taskEnvelope.path("sourceMenuReceiptSha256").asText())
        .isEqualTo(publicSourceMenu.path("sourceMenuReceiptSha256").asText());
    assertThat(fieldNames(buildTask))
        .containsExactlyInAnyOrder(
            "taskKey",
            "kind",
            "question",
            "scopeTaskRefs",
            "candidateMenu",
            "recordKinds",
            "modelConfiguration",
            "sourceMenu");
    assertThat(buildTask.path("taskKey").asText()).isNotEqualTo(sourceMenuTaskRef);
    assertThat(textValues(buildTask.path("scopeTaskRefs"))).containsExactly(sourceMenuTaskRef);
    assertThat(fieldNames(sourceAddress))
        .containsExactlyInAnyOrder(
            "shortKey", "sourceTaskRef", "sourceKey", "sourceRef", "blockRef");
    assertThat(buildTask.path("modelConfiguration"))
        .isEqualTo(
            JSON.createObjectNode()
                .put("model", providerConfiguration.path("model").asText())
                .put("reasoningEffort", providerConfiguration.path("reasoningEffort").asText())
                .put("serviceTier", "default")
                .put("fastMode", false));
    assertThat(
            OntologyPublicationSupport.metadataModuleReference(
                (ObjectNode) nonemptyRefinementPlan.path("baseCatalogCheckpoint")))
        .isEqualTo(computationCheckpoint);
    assertThat(fieldNames(nonemptyRefinementPlan.path("baseCatalogCheckpoint")))
        .containsExactlyInAnyOrder(
            "address", "moduleArtifactRoot", "moduleReceiptId", "moduleReceiptSha256");
    assertThat(
            fieldNames(
                nonemptyRefinementPlan.path("baseCatalogCheckpoint").path("moduleReceiptId")))
        .containsExactly("value");
    assertThat(nonemptyRefinementPlan.path("baseCatalogCheckpoint"))
        .isEqualTo(refinementPlan.path("baseCatalogCheckpoint"));

    Path nonemptyRefinementPlanFile =
        root.resolve("scoped-computation-refinement-v4-issued-build.json");
    Files.write(
        nonemptyRefinementPlanFile,
        CODEC.encodeCanonical(nonemptyRefinementPlan).copyToByteArray());

    ObjectNode corruptReceiptPlan = nonemptyRefinementPlan.deepCopy();
    corruptReceiptPlan.put("planId", "scoped-computation-refinement-v4-corrupt-receipt");
    String issuedReceipt = publicSourceMenu.path("sourceMenuReceiptSha256").asText();
    String corruptReceipt =
        (issuedReceipt.charAt(0) == '0' ? '1' : '0') + issuedReceipt.substring(1);
    ((ObjectNode) corruptReceiptPlan.path("tasks").get(0))
        .put("sourceMenuReceiptSha256", corruptReceipt);
    Path corruptReceiptPlanFile = root.resolve("scoped-computation-refinement-v4-corrupt.json");
    Files.write(
        corruptReceiptPlanFile, CODEC.encodeCanonical(corruptReceiptPlan).copyToByteArray());
    int providerCallsBeforeCorruptReceipt = requestCount(capture);
    Invocation corruptReceiptStart =
        invokeFreshJvm(
            refinementConfigFile,
            environment,
            "start",
            "--target",
            "ontology-refinement",
            "--refinement-plan",
            corruptReceiptPlanFile.toString());
    assertThat(corruptReceiptStart.exitCode())
        .as(
            "corrupted issued menu receipt must fail before Provider work: "
                + corruptReceiptStart.errors())
        .isNotZero();
    assertThat(requestCount(capture)).isEqualTo(providerCallsBeforeCorruptReceipt);

    int providerCallsBeforeNonemptyStart = requestCount(capture);
    Invocation nonemptyRefinementStart =
        invokeFreshJvm(
            refinementConfigFile,
            environment,
            "start",
            "--target",
            "ontology-refinement",
            "--refinement-plan",
            nonemptyRefinementPlanFile.toString());
    assertThat(nonemptyRefinementStart)
        .as("issued C menu BUILD task should reach the scoped v4 runtime")
        .isNotNull();
    assertThat(nonemptyRefinementStart.exitCode()).as(nonemptyRefinementStart.errors()).isZero();
    assertThat(nonemptyRefinementStart.output()).contains("lifecycleState=QUEUED");
    assertThat(requestCount(capture)).isEqualTo(providerCallsBeforeNonemptyStart);
    String nonemptyRefinementRun = runId(nonemptyRefinementStart);
    PersistedAnalysisRunRequest persistedNonemptyRefinement =
        reopenRequest(refinementConfigFile, nonemptyRefinementRun);
    assertThat(persistedNonemptyRefinement.request().selectedSourceBasis())
        .isEqualTo(computationSourceBasis);
    assertThat(persistedNonemptyRefinement.request().ontologyInputs().selectedTaskRefs())
        .containsExactlyInAnyOrderElementsOf(verifiedComputationFinalTaskRefs);

    ObjectNode nonemptyFrozen =
        schemaDocuments(root.resolve("journal"), "model-job-execution-config-v12").stream()
            .filter(
                value ->
                    nonemptyRefinementPlan.equals(value.path("refinementExecution").path("plan")))
            .findFirst()
            .orElseThrow(() -> new AssertionError("missing nonempty v4 refinement freeze"));
    assertThat(nonemptyFrozen.path("refinementExecution").path("plan"))
        .isEqualTo(nonemptyRefinementPlan);
    assertThat(
            nonemptyFrozen
                .path("refinementExecution")
                .path("executionBinding")
                .path("serviceTier")
                .asText())
        .isEqualTo("default");
    assertThat(
            nonemptyFrozen
                .path("refinementExecution")
                .path("resourceDigests")
                .path("promptBundleSha256")
                .isTextual())
        .isTrue();
    assertThat(
            nonemptyFrozen
                .path("refinementExecution")
                .path("resourceDigests")
                .path("schemaBundleSha256")
                .isTextual())
        .isTrue();

    Invocation nonemptyRefinementExecution =
        invokeFreshJvm(
            refinementConfigFile,
            environment,
            "execute-step",
            "--target",
            "ontology-refinement",
            "--run",
            nonemptyRefinementRun,
            "--refinement-plan",
            nonemptyRefinementPlanFile.toString());
    assertThat(nonemptyRefinementExecution.exitCode())
        .as(nonemptyRefinementExecution.errors())
        .isZero();
    assertThat(nonemptyRefinementExecution.output()).contains("lifecycleState=FINISHED");
    assertThat(requestCount(capture)).isEqualTo(providerCallsBeforeNonemptyStart + 1);
    int nonemptyRequest = providerCallsBeforeNonemptyStart + 1;
    List<String> nonemptyArguments =
        Files.readAllLines(
            capture.resolve("exec-" + nonemptyRequest + ".args"), StandardCharsets.UTF_8);
    int nonemptyExecIndex = nonemptyArguments.indexOf("exec");
    int nonemptyNormalTierIndex = nonemptyArguments.indexOf("service_tier=\"default\"");
    int nonemptyDisableFastModeIndex = nonemptyArguments.indexOf("--disable");
    assertThat(nonemptyExecIndex).isGreaterThan(0);
    assertThat(nonemptyNormalTierIndex).isGreaterThan(nonemptyExecIndex);
    assertThat(nonemptyArguments.get(nonemptyNormalTierIndex - 1)).isEqualTo("--config");
    assertThat(nonemptyArguments.stream().filter("service_tier=\"default\""::equals).count())
        .isEqualTo(1);
    assertThat(nonemptyArguments).doesNotContain("service_tier=\"fast\"", "--enable");
    assertThat(nonemptyArguments.stream().filter("--enable"::equals).count()).isZero();
    assertThat(nonemptyDisableFastModeIndex).isGreaterThan(nonemptyNormalTierIndex);
    assertThat(nonemptyArguments.get(nonemptyDisableFastModeIndex + 1)).isEqualTo("fast_mode");
    assertThat(nonemptyArguments.stream().filter("fast_mode"::equals).count()).isEqualTo(1);
    JsonNode nonemptyInput =
        structuredInput(
            Files.readString(
                capture.resolve("exec-" + nonemptyRequest + ".prompt"), StandardCharsets.UTF_8));
    assertThat(fieldNames(nonemptyInput))
        .containsExactlyInAnyOrder(
            "schemaVersion",
            "taskKey",
            "kind",
            "question",
            "scopeTaskRefs",
            "candidates",
            "recordKinds",
            "sourceBodies",
            "sourceUses");
    assertThat(nonemptyInput.path("schemaVersion").asText())
        .isEqualTo("ontology-refinement-material-v1");
    assertThat(nonemptyInput.path("taskKey").asText())
        .isEqualTo(buildTask.path("taskKey").asText());
    assertThat(nonemptyInput.path("kind").asText()).isEqualTo("BUILD");
    assertThat(textValues(nonemptyInput.path("scopeTaskRefs"))).containsExactly(sourceMenuTaskRef);
    assertThat(textValues(nonemptyInput.path("recordKinds"))).containsExactly("objects");
    assertThat(nonemptyInput.path("sourceBodies").isArray()).isTrue();
    assertThat(nonemptyInput.path("sourceBodies")).hasSize(1);
    assertThat(nonemptyInput.path("sourceUses").isArray()).isTrue();
    assertThat(nonemptyInput.path("sourceUses")).hasSize(1);
    JsonNode preparedSourceBody = nonemptyInput.path("sourceBodies").get(0);
    JsonNode preparedSourceUse = nonemptyInput.path("sourceUses").get(0);
    assertThat(preparedSourceBody.path("text").isTextual()).isTrue();
    assertThat(sha256(preparedSourceBody.path("text").asText().getBytes(StandardCharsets.UTF_8)))
        .isEqualTo(sourceMenuBodySha256);
    assertThat(preparedSourceBody.path("text").asText().getBytes(StandardCharsets.UTF_8).length)
        .isEqualTo(sourceMenuBodyByteCount);
    assertThat(preparedSourceUse.path("sourceRef").asText()).isEqualTo(sourceMenuSourceRef);
    assertThat(textValues(preparedSourceUse.path("blockRefs"))).containsExactly(sourceMenuBlockRef);
    assertThat(preparedSourceUse.path("blocks").path(0).path("sourceKey").asText())
        .isEqualTo(sourceMenuShortKey);
    assertThat(preparedSourceUse.path("blocks").path(0).path("blockRef").asText())
        .isEqualTo(sourceMenuBlockRef);
    assertThat(preparedSourceUse.path("blocks").path(0).path("bodyRef").asText())
        .isEqualTo(preparedSourceBody.path("bodyRef").asText());

    JsonNode nonemptySchema =
        JSON.readTree(
            Files.readString(
                capture.resolve("exec-" + nonemptyRequest + ".schema"), StandardCharsets.UTF_8));
    assertThat(nonemptySchema.path("properties").path("schemaVersion").path("const").asText())
        .isEqualTo("ontology-refinement-response-v1");
    assertThat(nonemptySchema.path("properties").path("taskKey").path("const").asText())
        .isEqualTo(buildTask.path("taskKey").asText());
    assertThat(fieldNames(nonemptySchema.path("properties")))
        .containsExactlyInAnyOrder(
            "schemaVersion", "taskKey", "objects", "explicitDecisions", "readRequests", "issues");
    JsonNode nonemptyResponse =
        JSON.readTree(
            Files.readString(
                capture.resolve("exec-" + nonemptyRequest + ".response"), StandardCharsets.UTF_8));
    assertThat(fieldNames(nonemptyResponse))
        .containsExactlyInAnyOrder(
            "schemaVersion", "taskKey", "objects", "explicitDecisions", "readRequests", "issues");
    assertThat(nonemptyResponse.path("schemaVersion").asText())
        .isEqualTo("ontology-refinement-response-v1");
    assertThat(nonemptyResponse.path("taskKey").asText())
        .isEqualTo(buildTask.path("taskKey").asText());
    assertThat(nonemptyResponse.path("objects").isArray()).isTrue();
    assertThat(nonemptyResponse.path("explicitDecisions").isArray()).isTrue();
    assertThat(nonemptyResponse.path("readRequests").isArray()).isTrue();
    assertThat(nonemptyResponse.path("issues").isArray()).isTrue();

    Invocation nonemptyRefinementInspection =
        invokeFreshJvm(
            refinementConfigFile,
            environment,
            "inspect",
            "--run",
            nonemptyRefinementRun,
            "--format",
            "json");
    assertThat(nonemptyRefinementInspection.exitCode())
        .as(nonemptyRefinementInspection.errors())
        .isZero();
    JsonNode nonemptyInspectionResult = commandResult(nonemptyRefinementInspection);
    assertThat(nonemptyInspectionResult.path("lifecycleState").asText()).isEqualTo("FINISHED");
    assertThat(nonemptyInspectionResult.path("outputs").path("checkpoint").path("runId").asText())
        .isEqualTo(nonemptyRefinementRun);

    ModulePublicationReference nonemptyRefinedCheckpoint;
    JsonNode nonemptyRefinedCatalog;
    Object nonemptyRefinementConfiguration = configuredConfiguration(refinementConfigFile);
    Object nonemptyRefinementStores = configuredStores(nonemptyRefinementConfiguration);
    Object nonemptyBaseConfiguration = configuredConfiguration(fixture.configFile());
    Object nonemptyBaseStores = configuredStores(nonemptyBaseConfiguration);
    try (AutoCloseable stores = (AutoCloseable) nonemptyRefinementStores;
        AutoCloseable originalBaseStores = (AutoCloseable) nonemptyBaseStores) {
      RunStoreHandle store = component(nonemptyRefinementStores, "store", RunStoreHandle.class);
      RunStoreHandle nonemptyBaseStore =
          component(nonemptyBaseStores, "store", RunStoreHandle.class);
      AnalysisRunOutput nonemptyOutput =
          RunStoreBootstrap.reopenAnalysisRunOutput(
                  store, AnalysisRunId.parse(nonemptyRefinementRun))
              .orElseThrow();
      nonemptyRefinedCheckpoint = nonemptyOutput.ontologyOutput().catalogCheckpoint();
      assertThat(nonemptyOutput.ontologyOutput().sourceBasis()).isEqualTo(computationSourceBasis);
      assertThat(nonemptyRefinedCheckpoint).isNotNull();
      ReopenedModulePublication nonemptyPublication =
          component(nonemptyRefinementStores, "outputModules", CanonicalModuleArtifactStore.class)
              .reopen(nonemptyRefinedCheckpoint);
      ReopenedModulePublication computationPublication =
          component(nonemptyBaseStores, "outputModules", CanonicalModuleArtifactStore.class)
              .reopen(computationCheckpoint);
      assertThat(nonemptyPublication.receipt().moduleVersion()).isEqualTo("v5");
      assertThat(nonemptyPublication.receipt().upstreamArtifacts())
          .containsAll(
              computationPublication.receipt().payloadArtifacts().stream()
                  .map(
                      descriptor ->
                          new ArtifactReference(descriptor.artifactId(), descriptor.sha256()))
                  .toList());
      assertThat(nonemptyPublication.payloads())
          .extracting(payload -> payload.descriptor().fileName())
          .containsExactlyInAnyOrder(
              "ontology-catalog.json",
              "ontology-refinement.jsonl",
              "ontology-coverage.json",
              "ontology-source-map.jsonl",
              "ontology-admission.json");
      Map<String, JsonNode> nonemptyDocuments = payloadDocuments(nonemptyPublication);
      nonemptyRefinedCatalog = nonemptyDocuments.get("ontology-catalog.json");
      assertThat(nonemptyRefinedCatalog.path("schemaVersion").asText())
          .isEqualTo("ontology-refinement-catalog-v2");
      assertThat(nonemptyRefinedCatalog.path("scope"))
          .isEqualTo(nonemptyRefinementPlan.path("scope"));
      assertThat(nonemptyRefinedCatalog.path("baseCheckpoint").path("catalogCheckpoint"))
          .isEqualTo(nonemptyRefinementPlan.path("baseCatalogCheckpoint"));

      JsonNode retainedOriginalRecord = null;
      for (JsonNode candidate :
          nonemptyRefinedCatalog.path("projectionData").path("candidateRecords")) {
        if (sourceMenuTaskRef.equals(candidate.path("identity").path("taskRef").asText())) {
          retainedOriginalRecord = candidate;
          break;
        }
      }
      assertThat(retainedOriginalRecord)
          .as("the original C record must remain attributable after BUILD")
          .isNotNull();
      assertThat(retainedOriginalRecord.path("record").path("taskRef").asText())
          .isEqualTo(sourceMenuTaskRef);
      assertThat(retainedOriginalRecord.path("record").path("payload"))
          .isEqualTo(originalSourceOutcomeForContinuation.path("response"));
      assertThat(textValues(retainedOriginalRecord.path("record").path("sourceMapRefs")))
          .contains("canonical-outcome:" + sourceMenuTaskRef);
      assertThat(retainedOriginalRecord.path("record").path("responseFingerprint"))
          .isEqualTo(originalSourceOutcomeForContinuation.path("responseFingerprint"));

      JsonNode retainedDisposition = null;
      for (JsonNode disposition :
          nonemptyRefinedCatalog.path("projectionData").path("taskDispositions")) {
        if (sourceMenuTaskRef.equals(disposition.path("taskRef").asText())) {
          retainedDisposition = disposition;
          break;
        }
      }
      assertThat(retainedDisposition)
          .as("the original C answer disposition must remain attributable")
          .isNotNull();
      assertThat(retainedDisposition.path("publishedStatus").asText())
          .isEqualTo(originalSourceOutcomeForContinuation.path("status").asText());
      assertThat(retainedDisposition.path("answerState").asText())
          .isEqualTo(
              originalSourceOutcomeForContinuation.path("response").isNull()
                  ? "MISSING_RESPONSE"
                  : "PRESENT");
      assertThat(retainedDisposition.path("rawArtifacts")).isEmpty();

      JsonNode completedRaw = null;
      Set<String> refinementRawTaskRefs = new TreeSet<>();
      for (JsonNode row : jsonlRecords(nonemptyPublication, "ontology-refinement.jsonl")) {
        if (row.path("rawArtifact").path("taskRef").isTextual()) {
          refinementRawTaskRefs.add(row.path("rawArtifact").path("taskRef").asText());
        }
        if (buildTask
            .path("taskKey")
            .asText()
            .equals(row.path("rawArtifact").path("taskRef").asText())) {
          completedRaw = row.path("rawArtifact");
        }
      }
      assertThat(completedRaw)
          .as("the completed BUILD task must retain its actual raw response")
          .isNotNull();
      assertThat(completedRaw.path("taskRef").asText())
          .isEqualTo(buildTask.path("taskKey").asText());
      assertThat(completedRaw.path("diagnostic").asText())
          .isEqualTo("ACTUAL_MODEL_RESPONSE_CAPTURED");
      assertThat(completedRaw.path("rawBytes").asText())
          .isEqualTo(
              new String(
                  CODEC.encodeCanonical(nonemptyResponse).copyToByteArray(),
                  StandardCharsets.UTF_8));
      assertThat(refinementRawTaskRefs)
          .as("the source task must not be counted as a refinement execution")
          .containsExactly(buildTask.path("taskKey").asText());

      org.sourceanalysis.app.runtime.OntologyArtifactReader nonemptyFreshReader =
          new org.sourceanalysis.app.runtime.OntologyArtifactReader(
              component(
                  nonemptyRefinementStores, "outputModules", CanonicalModuleArtifactStore.class),
              component(
                  nonemptyRefinementStores,
                  "evidenceSteps",
                  CanonicalAnalysisStepArtifactStore.class),
              component(nonemptyBaseStores, "outputModules", CanonicalModuleArtifactStore.class),
              component(
                  nonemptyRefinementStores,
                  "outputModules",
                  CanonicalModuleArtifactStore.class),
              null,
              org.sourceanalysis.app.adapter.cli.OntologyConfiguredRuntime
                  .scopedProjectionVerifier(nonemptyBaseStore, root.resolve("journal")));
      JsonNode reopenedNonemptyCatalog =
          nonemptyFreshReader.reopenScopedRefined(nonemptyRefinedCheckpoint).toJson();
      ObjectNode expectedEffectiveCatalog = (ObjectNode) nonemptyRefinedCatalog.deepCopy();
      expectedEffectiveCatalog.remove(List.of("artifactId", "artifactType"));
      ArrayNode expectedRawArtifacts = expectedEffectiveCatalog.putArray("rawArtifacts");
      for (JsonNode row : jsonlRecords(nonemptyPublication, "ontology-refinement.jsonl")) {
        if (row.path("rawArtifact").isObject()) {
          expectedRawArtifacts.add(row.path("rawArtifact").deepCopy());
        }
      }
      assertThat(CODEC.encodeCanonical(reopenedNonemptyCatalog).copyToByteArray())
          .containsExactly(CODEC.encodeCanonical(expectedEffectiveCatalog).copyToByteArray());
      assertThat(reopenedNonemptyCatalog.path("projectionData").path("candidateRecords"))
          .isNotEmpty();
    }

    Invocation nonemptySourceMapArtifact =
        invokeFreshJvm(
            refinementConfigFile,
            environment,
            "artifact",
            "--run",
            nonemptyRefinementRun,
            "--key",
            "ONTOLOGY_SOURCE_MAP",
            "--max-bytes",
            "16000000");
    assertThat(nonemptySourceMapArtifact.exitCode())
        .as(nonemptySourceMapArtifact.errors())
        .isZero();
    JsonNode retainedSourceMap = null;
    for (String line : nonemptySourceMapArtifact.output().lines().toList()) {
      if (line.isBlank()) continue;
      JsonNode row = JSON.readTree(line);
      if (("canonical-outcome:" + sourceMenuTaskRef).equals(row.path("ref").asText())) {
        retainedSourceMap = row.path("value");
        break;
      }
    }
    assertThat(retainedSourceMap)
        .as("the original C source map must remain attributable after BUILD")
        .isEqualTo(originalSourceMapForContinuation);

    Invocation nonemptyCatalogArtifact =
        invokeFreshJvm(
            refinementConfigFile,
            environment,
            "artifact",
            "--run",
            nonemptyRefinementRun,
            "--key",
            "ONTOLOGY_CATALOG",
            "--max-bytes",
            "16000000");
    assertThat(nonemptyCatalogArtifact.exitCode()).as(nonemptyCatalogArtifact.errors()).isZero();
    assertThat(nonemptyCatalogArtifact.output())
        .contains("ontology-refinement-catalog-v2", sourceMenuTaskRef);
    Invocation nonemptyHtmlArtifact =
        invokeFreshJvm(
            refinementConfigFile,
            environment,
            "artifact",
            "--run",
            nonemptyRefinementRun,
            "--key",
            "ONTOLOGY_VIEW_HTML",
            "--max-bytes",
            "16000000");
    assertThat(nonemptyHtmlArtifact.exitCode()).as(nonemptyHtmlArtifact.errors()).isZero();
    assertThat(nonemptyHtmlArtifact.output())
        .startsWith("<!doctype html>")
        .contains(
            "有效目录版本：ontology-refinement-catalog-v2",
            "基础目录结果：" + computationCheckpoint.moduleReceiptId().value(),
            "<script id=\"refined-ontology-data\" type=\"application/json\">");
    assertThat(requestCount(capture)).isEqualTo(providerCallsBeforeNonemptyStart + 1);

    PrivateModelJobResultStore postRefinementBudgetStore =
        new PrivateModelJobResultStore(
            root.resolve("journal"),
            AnalysisRunId.parse(nonemptyRefinementRun),
            "ontology-refinement");
    ReadingBudgetBinding postRefinementBudgetBinding =
        postRefinementBudgetStore.bindOntologyReadingBudget(
            inheritedSourceBasisSha256,
            inheritedEntryIds,
            inheritedMaxStarts,
            inheritedCohortMaxConcurrency);
    assertThat(postRefinementBudgetBinding.cohortId()).isEqualTo(inheritedCohortId);
    assertThat(postRefinementBudgetBinding.sourceBasisSha256())
        .isEqualTo(inheritedSourceBasisSha256);
    assertThat(postRefinementBudgetBinding.entryIds()).containsExactlyElementsOf(inheritedEntryIds);
    assertThat(postRefinementBudgetBinding.maxStarts()).isEqualTo(inheritedMaxStarts);
    assertThat(postRefinementBudgetBinding.maxConcurrency())
        .isEqualTo(inheritedCohortMaxConcurrency);
    ObjectNode budgetAfterNonemptyExecute =
        postRefinementBudgetStore.ontologyReadingBudget(postRefinementBudgetBinding);
    assertThat(budgetBeforeNonemptyExecute.path("reservedStarts").isIntegralNumber()).isTrue();
    assertThat(budgetBeforeNonemptyExecute.path("observedStarts").isIntegralNumber()).isTrue();
    assertThat(budgetBeforeNonemptyExecute.path("inFlight").isIntegralNumber()).isTrue();
    assertThat(budgetBeforeNonemptyExecute.path("inFlight").asInt()).isZero();
    assertThat(budgetAfterNonemptyExecute.path("reservedStarts").asInt())
        .isEqualTo(budgetBeforeNonemptyExecute.path("reservedStarts").asInt() + 1);
    assertThat(budgetAfterNonemptyExecute.path("observedStarts").asInt())
        .isEqualTo(budgetBeforeNonemptyExecute.path("observedStarts").asInt() + 1);
    assertThat(budgetAfterNonemptyExecute.path("inFlight").asInt())
        .isEqualTo(budgetBeforeNonemptyExecute.path("inFlight").asInt())
        .isZero();

    JsonNode verifiedScope = nonemptyFrozen.path("refinementExecution").path("verifiedScope");
    assertThat(verifiedScope.isObject()).isTrue();
    // The public-safe handoff is a flat budget identity; the private journal path is excluded.
    assertThat(fieldNames(verifiedScope))
        .containsExactlyInAnyOrder(
            "receiptSha256",
            "finalTaskRefs",
            "stageTaskRefs",
            "readingKind",
            "cohortId",
            "sourceBasisSha256",
            "completeGeneratedEntryIds",
            "maxStarts",
            "maxConcurrency",
            "quotaScope",
            "cohortMaxConcurrency");
    assertThat(verifiedScope.has("journalDirectory")).isFalse();
    assertThat(verifiedScope.path("receiptSha256").asText()).isEqualTo(scopeReceiptSha256);
    assertThat(textValues(verifiedScope.path("finalTaskRefs")))
        .containsExactlyElementsOf(sortedFinalTaskRefs);
    assertThat(textValues(verifiedScope.path("stageTaskRefs")))
        .containsExactlyElementsOf(expectedStageRefs);
    assertThat(verifiedScope.path("readingKind").asText()).isEqualTo("COMPUTATION");
    assertThat(verifiedScope.path("cohortId").asText()).isEqualTo(inheritedCohortId);
    assertThat(verifiedScope.path("sourceBasisSha256").asText())
        .isEqualTo(inheritedSourceBasisSha256);
    assertThat(textValues(verifiedScope.path("completeGeneratedEntryIds")))
        .containsExactlyElementsOf(inheritedEntryIds);
    assertThat(verifiedScope.path("maxStarts").asInt()).isEqualTo(inheritedMaxStarts);
    assertThat(verifiedScope.path("maxConcurrency").asInt()).isEqualTo(inheritedMaxConcurrency);
    assertThat(verifiedScope.path("quotaScope").asText()).isEqualTo(inheritedQuotaScope);
    assertThat(verifiedScope.path("cohortMaxConcurrency").asInt())
        .isEqualTo(inheritedCohortMaxConcurrency);

    ObjectNode alteredBudgetPlan = nonemptyRefinementPlan.deepCopy();
    alteredBudgetPlan.put("planId", "scoped-computation-refinement-v4-issued-build-budget-drift");
    int originalPlanMaxStarts = alteredBudgetPlan.path("budget").path("maxStarts").asInt(-1);
    assertThat(originalPlanMaxStarts).isPositive();
    alteredBudgetPlan.with("budget").put("maxStarts", inheritedMaxStarts + 1);
    Path alteredBudgetPlanFile =
        root.resolve("scoped-computation-refinement-v4-issued-build-budget-drift.json");
    Files.write(alteredBudgetPlanFile, CODEC.encodeCanonical(alteredBudgetPlan).copyToByteArray());
    int providerCallsBeforeAlteredBudgetStart = requestCount(capture);
    Invocation alteredBudgetStart =
        invokeFreshJvm(
            refinementConfigFile,
            environment,
            "start",
            "--target",
            "ontology-refinement",
            "--refinement-plan",
            alteredBudgetPlanFile.toString());
    assertThat(alteredBudgetStart.exitCode())
        .as(
            "plan-local budget drift must fail before Provider work: "
                + alteredBudgetStart.errors())
        .isNotZero();
    assertThat(requestCount(capture)).isEqualTo(providerCallsBeforeAlteredBudgetStart);

    Class<?> agentConfigurationType = Class.forName(CONFIGURED_RUNTIME_CLASS + "$Configuration");
    Object agentConfiguration =
        invokeReflective(
            agentConfigurationType.getDeclaredMethod("load", Path.class),
            null,
            fixture.configFile());
    Class<?> agentOpenedStoresType = Class.forName(CONFIGURED_RUNTIME_CLASS + "$OpenedStores");
    Object agentOpenedStores =
        invokeReflective(
            agentOpenedStoresType.getDeclaredMethod("open", agentConfigurationType),
            null,
            agentConfiguration);
    try (AutoCloseable stores = (AutoCloseable) agentOpenedStores) {
      Method configuredArtifactReaderFactory =
          configuredRuntimeType()
              .getDeclaredMethod(
                  "configuredArtifactReader",
                  agentConfigurationType,
                  agentOpenedStoresType,
                  AnalysisRunId.class,
                  BusinessOutputArtifactKey.class);
      CompletedBusinessArtifactReader configuredArtifactReader =
          (CompletedBusinessArtifactReader)
              invokeReflective(
                  configuredArtifactReaderFactory,
                  null,
                  agentConfiguration,
                  agentOpenedStores,
                  AnalysisRunId.parse(runId),
                  BusinessOutputArtifactKey.ONTOLOGY_REFINEMENT_SOURCE_MENU);
      LocalRepositoryAnalysisAgent configuredAgent =
          new LocalRepositoryAnalysisAgent(
              component(agentOpenedStores, "store", RunStoreHandle.class),
              null,
              null,
              configuredArtifactReader);
      ArtifactQuery menuQuery =
          new ArtifactQuery(
              runId,
              BusinessOutputArtifactKey.ONTOLOGY_REFINEMENT_SOURCE_MENU,
              null,
              16000000,
              sourceMenuTaskRef);
      int providerCallsBeforeConfiguredAgent = requestCount(capture);
      ArtifactView configuredMenu = configuredAgent.artifact(menuQuery);
      byte[] cliMenuBytes = sourceMenu.output().getBytes(StandardCharsets.UTF_8);
      assertThat(configuredMenu.businessOutputArtifactKey())
          .isEqualTo(BusinessOutputArtifactKey.ONTOLOGY_REFINEMENT_SOURCE_MENU);
      assertThat(configuredMenu.schemaVersion()).isEqualTo("ontology-refinement-source-menu-v1");
      assertThat(configuredMenu.mediaType()).isEqualTo("application/json");
      assertThat(configuredMenu.contentUtf8()).isEqualTo(sourceMenu.output());
      assertThat(configuredMenu.contentUtf8().getBytes(StandardCharsets.UTF_8))
          .containsExactly(cliMenuBytes);
      assertThat(configuredMenu.immutableReference().sha256().value())
          .isEqualTo(sha256(cliMenuBytes));
      assertThat(requestCount(capture)).isEqualTo(providerCallsBeforeConfiguredAgent);

      ArtifactQuery foreignMenuQuery =
          new ArtifactQuery(
              runId,
              BusinessOutputArtifactKey.ONTOLOGY_REFINEMENT_SOURCE_MENU,
              null,
              16000000,
              foreignTaskRef);
      assertThatThrownBy(() -> configuredAgent.artifact(foreignMenuQuery))
          .isExactlyInstanceOf(IllegalArgumentException.class)
          .hasMessage("CONFIGURATION_INVALID");
      assertThat(requestCount(capture)).isEqualTo(providerCallsBeforeConfiguredAgent);
    }

    String invalidJsonTaskKey = "scoped-computation-entry-build-invalid-json";
    String invalidJsonPlanId = "scoped-computation-refinement-v4-issued-build-invalid-json";
    ObjectNode invalidJsonPlan = nonemptyRefinementPlan.deepCopy();
    invalidJsonPlan.put("planId", invalidJsonPlanId);
    ObjectNode invalidJsonTask = (ObjectNode) invalidJsonPlan.path("tasks").get(0).path("task");
    invalidJsonTask.put("taskKey", invalidJsonTaskKey);
    assertThat(invalidJsonPlan.path("planId").asText())
        .isNotEqualTo(nonemptyRefinementPlan.path("planId").asText());
    assertThat(invalidJsonTask.path("taskKey").asText())
        .isNotEqualTo(buildTask.path("taskKey").asText());
    assertThat(invalidJsonTask.path("kind").asText()).isEqualTo("BUILD");
    assertThat(invalidJsonTask.path("scopeTaskRefs")).isEqualTo(buildTask.path("scopeTaskRefs"));
    assertThat(invalidJsonTask.path("sourceMenu")).isEqualTo(buildTask.path("sourceMenu"));
    assertThat(invalidJsonPlan.path("tasks").get(0).path("sourceMenuReceiptSha256").asText())
        .isEqualTo(publicSourceMenu.path("sourceMenuReceiptSha256").asText());
    assertThat(invalidJsonPlan.path("baseCatalogCheckpoint"))
        .isEqualTo(nonemptyRefinementPlan.path("baseCatalogCheckpoint"));
    Path invalidJsonPlanFile =
        root.resolve("scoped-computation-refinement-v4-issued-build-invalid-json.json");
    Files.write(invalidJsonPlanFile, CODEC.encodeCanonical(invalidJsonPlan).copyToByteArray());

    int providerCallsBeforeInvalidJson = requestCount(capture);
    Invocation invalidJsonStart =
        invokeFreshJvm(
            refinementConfigFile,
            environment,
            "start",
            "--target",
            "ontology-refinement",
            "--refinement-plan",
            invalidJsonPlanFile.toString());
    assertThat(invalidJsonStart.exitCode()).as(invalidJsonStart.errors()).isZero();
    assertThat(invalidJsonStart.output()).contains("lifecycleState=QUEUED");
    assertThat(requestCount(capture)).isEqualTo(providerCallsBeforeInvalidJson);
    String invalidJsonRun = runId(invalidJsonStart);

    Map<String, String> invalidJsonEnvironment =
        Map.of(
            "P11_CODEX_HOME",
            codexHome.toString(),
            "P11_CONFIGURED_FAKE_INVALID_JSON_TASK_KEY",
            invalidJsonTaskKey);
    Invocation invalidJsonExecution =
        invokeFreshJvm(
            refinementConfigFile,
            invalidJsonEnvironment,
            "execute-step",
            "--target",
            "ontology-refinement",
            "--run",
            invalidJsonRun,
            "--refinement-plan",
            invalidJsonPlanFile.toString());
    assertThat(invalidJsonExecution.exitCode()).as(invalidJsonExecution.errors()).isZero();
    assertThat(invalidJsonExecution.output()).contains("lifecycleState=FINISHED");
    assertThat(requestCount(capture)).isEqualTo(providerCallsBeforeInvalidJson + 1);
    int invalidJsonRequest = providerCallsBeforeInvalidJson + 1;
    byte[] invalidJsonBytes = "{\"schemaVersion\":".getBytes(StandardCharsets.UTF_8);
    assertThat(Files.readAllBytes(capture.resolve("exec-" + invalidJsonRequest + ".response")))
        .containsExactly(invalidJsonBytes);

    PrivateModelJobResultStore invalidJsonJobStore =
        new PrivateModelJobResultStore(
            root.resolve("journal"), AnalysisRunId.parse(invalidJsonRun), "ontology-refinement");
    ObjectNode invalidJsonOutcome =
        invalidJsonJobStore.readOntologyOutcome(invalidJsonTaskKey).orElseThrow();
    assertThat(invalidJsonOutcome.path("taskKey").asText()).isEqualTo(invalidJsonTaskKey);
    assertThat(invalidJsonOutcome.path("kind").asText()).isEqualTo("BUILD");
    assertThat(invalidJsonOutcome.path("response").isNull()).isTrue();
    assertThat(invalidJsonOutcome.path("metadata").path("requestStarted").asBoolean()).isTrue();
    assertThat(invalidJsonOutcome.path("metadata").path("requestEnded").asBoolean()).isTrue();
    assertThat(invalidJsonOutcome.path("metadata").path("structureValid").asBoolean()).isFalse();
    assertThat(invalidJsonOutcome.path("metadata").path("rawCaptureStatus").asText())
        .isEqualTo("COMPLETE");
    assertThat(invalidJsonOutcome.findValuesAsText("code")).containsExactly("INVALID_JSON");
    var invalidJsonRaw = invalidJsonJobStore.readOntologyRaw(invalidJsonTaskKey).orElseThrow();
    assertThat(invalidJsonRaw.status()).hasToString("COMPLETE");
    assertThat(invalidJsonRaw.actualBytes()).isEqualTo(invalidJsonBytes.length);
    assertThat(invalidJsonRaw.capturedUtf8().copyToByteArray()).containsExactly(invalidJsonBytes);

    Invocation invalidJsonInspection =
        invokeFreshJvm(
            refinementConfigFile,
            environment,
            "inspect",
            "--run",
            invalidJsonRun,
            "--format",
            "json");
    assertThat(invalidJsonInspection.exitCode()).as(invalidJsonInspection.errors()).isZero();
    JsonNode invalidJsonInspectionResult = commandResult(invalidJsonInspection);
    assertThat(invalidJsonInspectionResult.path("lifecycleState").asText()).isEqualTo("FINISHED");

    Object invalidJsonConfiguration = configuredConfiguration(refinementConfigFile);
    Object invalidJsonStores = configuredStores(invalidJsonConfiguration);
    Object invalidJsonBaseConfiguration = configuredConfiguration(fixture.configFile());
    Object invalidJsonBaseStores = configuredStores(invalidJsonBaseConfiguration);
    ModulePublicationReference invalidJsonCheckpoint;
    JsonNode reopenedInvalidJsonCatalog;
    try (AutoCloseable outputStores = (AutoCloseable) invalidJsonStores;
        AutoCloseable originalBaseStores = (AutoCloseable) invalidJsonBaseStores) {
      RunStoreHandle outputStore = component(invalidJsonStores, "store", RunStoreHandle.class);
      RunStoreHandle baseStore = component(invalidJsonBaseStores, "store", RunStoreHandle.class);
      AnalysisRunOutput invalidJsonOutput =
          RunStoreBootstrap.reopenAnalysisRunOutput(
                  outputStore, AnalysisRunId.parse(invalidJsonRun))
              .orElseThrow();
      assertThat(invalidJsonOutput.ontologyOutput().executionComplete()).isTrue();
      assertThat(invalidJsonOutput.ontologyOutput().contractComplete()).isFalse();
      assertThat(invalidJsonOutput.ontologyOutput().requiredScopeComplete()).isFalse();
      assertThat(invalidJsonOutput.ontologyOutput().semanticReviewState())
          .isEqualTo("CONTRACT_INVALID");
      invalidJsonCheckpoint = invalidJsonOutput.ontologyOutput().catalogCheckpoint();
      assertThat(invalidJsonCheckpoint).isNotNull();

      CanonicalModuleArtifactStore outputModules =
          component(invalidJsonStores, "outputModules", CanonicalModuleArtifactStore.class);
      CanonicalAnalysisStepArtifactStore outputEvidenceSteps =
          component(invalidJsonStores, "evidenceSteps", CanonicalAnalysisStepArtifactStore.class);
      CanonicalModuleArtifactStore baseModules =
          component(invalidJsonBaseStores, "outputModules", CanonicalModuleArtifactStore.class);
      CanonicalAnalysisStepArtifactStore baseEvidenceSteps =
          component(
              invalidJsonBaseStores, "evidenceSteps", CanonicalAnalysisStepArtifactStore.class);
      ReopenedModulePublication invalidJsonPublication =
          outputModules.reopen(invalidJsonCheckpoint);
      assertThat(invalidJsonPublication.receipt().moduleVersion()).isEqualTo("v5");
      OntologyScopedComputationCheckpoint reopenedBase =
          new OntologyCheckpointReader(
                  baseModules,
                  baseEvidenceSteps,
                  null,
                  org.sourceanalysis.app.adapter.cli.OntologyConfiguredRuntime
                      .scopedProjectionVerifier(baseStore, root.resolve("journal")))
              .reopenScopedComputation(computationCheckpoint, computationSourceBasis);
      final String invalidJsonSourceTaskRef = sourceMenuTaskRef;
      OntologyUsePublishedOutcome reopenedBaseSourceOutcome =
          reopenedBase.publishedOutcomes().stream()
              .filter(outcome -> invalidJsonSourceTaskRef.equals(outcome.taskRef()))
              .findFirst()
              .orElseThrow();
      assertThat(reopenedBaseSourceOutcome.contractComplete()).isTrue();

      org.sourceanalysis.app.runtime.OntologyArtifactReader freshInvalidJsonReader =
          new org.sourceanalysis.app.runtime.OntologyArtifactReader(
              outputModules,
              outputEvidenceSteps,
              baseModules,
              outputModules,
              null,
              org.sourceanalysis.app.adapter.cli.OntologyConfiguredRuntime
                  .scopedProjectionVerifier(baseStore, root.resolve("journal")));
      JsonNode reopenedSuccessfulV5Catalog =
          freshInvalidJsonReader.reopenScopedRefined(nonemptyRefinedCheckpoint).toJson();
      assertThat(reopenedSuccessfulV5Catalog.path("projectionData").path("candidateRecords"))
          .isEqualTo(nonemptyRefinedCatalog.path("projectionData").path("candidateRecords"));
      reopenedInvalidJsonCatalog =
          freshInvalidJsonReader.reopenScopedRefined(invalidJsonCheckpoint).toJson();
      assertThat(reopenedInvalidJsonCatalog.path("projectionData").path("candidateRecords"))
          .isEqualTo(nonemptyRefinedCatalog.path("projectionData").path("candidateRecords"));
      assertThat(reopenedInvalidJsonCatalog.path("rawArtifacts")).hasSize(1);
      JsonNode invalidJsonRawArtifact = reopenedInvalidJsonCatalog.path("rawArtifacts").get(0);
      assertThat(invalidJsonRawArtifact.path("taskRef").asText()).isEqualTo(invalidJsonTaskKey);
      assertThat(invalidJsonRawArtifact.path("diagnostic").asText())
          .isEqualTo("ACTUAL_MODEL_RESPONSE_CAPTURED");
      assertThat(invalidJsonRawArtifact.path("rawBytes").asText())
          .isEqualTo(new String(invalidJsonBytes, StandardCharsets.UTF_8));
      JsonNode retainedInvalidSourceMap = null;
      for (JsonNode row : jsonlRecords(invalidJsonPublication, "ontology-source-map.jsonl")) {
        if (("canonical-outcome:" + sourceMenuTaskRef).equals(row.path("ref").asText())) {
          retainedInvalidSourceMap = row.path("value");
          break;
        }
      }
      assertThat(retainedInvalidSourceMap).isEqualTo(originalSourceMapForContinuation);
    }

    Invocation invalidJsonCatalogArtifact =
        invokeFreshJvm(
            refinementConfigFile,
            environment,
            "artifact",
            "--run",
            invalidJsonRun,
            "--key",
            "ONTOLOGY_CATALOG",
            "--max-bytes",
            "16000000");
    assertThat(invalidJsonCatalogArtifact.exitCode())
        .as(invalidJsonCatalogArtifact.errors())
        .isZero();
    JsonNode publicInvalidJsonCatalog = JSON.readTree(invalidJsonCatalogArtifact.output());
    assertThat(publicInvalidJsonCatalog.path("projectionData").path("candidateRecords"))
        .isNotEmpty();
    JsonNode invalidJsonIssue = null;
    for (JsonNode issue : publicInvalidJsonCatalog.path("issues")) {
      if (invalidJsonTaskKey.equals(issue.path("targetKey").asText())) {
        invalidJsonIssue = issue;
        break;
      }
    }
    assertThat(invalidJsonIssue).isNotNull();
    assertThat(invalidJsonIssue.path("category").asText()).isEqualTo("reading");
    assertThat(invalidJsonIssue.path("reasonCode").asText()).isEqualTo("INVALID_JSON");
    assertThat(invalidJsonCatalogArtifact.output()).contains(sourceMenuTaskRef, invalidJsonTaskKey);

    Invocation invalidJsonHtmlArtifact =
        invokeFreshJvm(
            refinementConfigFile,
            environment,
            "artifact",
            "--run",
            invalidJsonRun,
            "--key",
            "ONTOLOGY_VIEW_HTML",
            "--max-bytes",
            "16000000");
    assertThat(invalidJsonHtmlArtifact.exitCode()).as(invalidJsonHtmlArtifact.errors()).isZero();
    assertThat(invalidJsonHtmlArtifact.output())
        .startsWith("<!doctype html>")
        .contains(invalidJsonTaskKey, "INVALID_JSON");

    String schemaInvalidTaskKey = "scoped-computation-entry-build-schema-invalid";
    String schemaInvalidPlanId = "scoped-computation-refinement-v4-issued-build-schema-invalid";
    ObjectNode schemaInvalidPlan = nonemptyRefinementPlan.deepCopy();
    schemaInvalidPlan.put("planId", schemaInvalidPlanId);
    ObjectNode schemaInvalidTask = (ObjectNode) schemaInvalidPlan.path("tasks").get(0).path("task");
    schemaInvalidTask.put("taskKey", schemaInvalidTaskKey);
    assertThat(schemaInvalidPlan.path("planId").asText())
        .isNotEqualTo(nonemptyRefinementPlan.path("planId").asText());
    assertThat(schemaInvalidTask.path("taskKey").asText())
        .isNotEqualTo(buildTask.path("taskKey").asText())
        .isNotEqualTo(invalidJsonTaskKey);
    assertThat(schemaInvalidTask.path("kind").asText()).isEqualTo("BUILD");
    assertThat(schemaInvalidTask.path("scopeTaskRefs")).isEqualTo(buildTask.path("scopeTaskRefs"));
    assertThat(schemaInvalidTask.path("sourceMenu")).isEqualTo(buildTask.path("sourceMenu"));
    assertThat(schemaInvalidPlan.path("tasks").get(0).path("sourceMenuReceiptSha256").asText())
        .isEqualTo(publicSourceMenu.path("sourceMenuReceiptSha256").asText());
    assertThat(schemaInvalidPlan.path("baseCatalogCheckpoint"))
        .isEqualTo(nonemptyRefinementPlan.path("baseCatalogCheckpoint"));
    Path schemaInvalidPlanFile =
        root.resolve("scoped-computation-refinement-v4-issued-build-schema-invalid.json");
    Files.write(schemaInvalidPlanFile, CODEC.encodeCanonical(schemaInvalidPlan).copyToByteArray());

    int providerCallsBeforeSchemaInvalid = requestCount(capture);
    Invocation schemaInvalidStart =
        invokeFreshJvm(
            refinementConfigFile,
            environment,
            "start",
            "--target",
            "ontology-refinement",
            "--refinement-plan",
            schemaInvalidPlanFile.toString());
    assertThat(schemaInvalidStart.exitCode()).as(schemaInvalidStart.errors()).isZero();
    assertThat(schemaInvalidStart.output()).contains("lifecycleState=QUEUED");
    assertThat(requestCount(capture)).isEqualTo(providerCallsBeforeSchemaInvalid);
    String schemaInvalidRun = runId(schemaInvalidStart);

    Map<String, String> schemaInvalidEnvironment =
        Map.of(
            "P11_CODEX_HOME",
            codexHome.toString(),
            "P11_CONFIGURED_FAKE_SCHEMA_INVALID_TASK_KEY",
            schemaInvalidTaskKey);
    Invocation schemaInvalidExecution =
        invokeFreshJvm(
            refinementConfigFile,
            schemaInvalidEnvironment,
            "execute-step",
            "--target",
            "ontology-refinement",
            "--run",
            schemaInvalidRun,
            "--refinement-plan",
            schemaInvalidPlanFile.toString());
    assertThat(schemaInvalidExecution.exitCode()).as(schemaInvalidExecution.errors()).isZero();
    assertThat(schemaInvalidExecution.output()).contains("lifecycleState=FINISHED");
    assertThat(requestCount(capture)).isEqualTo(providerCallsBeforeSchemaInvalid + 1);
    int schemaInvalidRequest = providerCallsBeforeSchemaInvalid + 1;
    ObjectNode expectedSchemaInvalidResponse =
        JSON.createObjectNode()
            .put("schemaVersion", "ontology-refinement-response-v1")
            .put("taskKey", schemaInvalidTaskKey);
    expectedSchemaInvalidResponse.putArray("objects");
    expectedSchemaInvalidResponse.putArray("explicitDecisions");
    expectedSchemaInvalidResponse.putArray("readRequests");
    expectedSchemaInvalidResponse.putArray("issues");
    expectedSchemaInvalidResponse.put("fixtureBadShape", true);
    byte[] schemaInvalidBytes =
        CODEC.encodeCanonical(expectedSchemaInvalidResponse).copyToByteArray();
    assertThat(Files.readAllBytes(capture.resolve("exec-" + schemaInvalidRequest + ".response")))
        .containsExactly(schemaInvalidBytes);
    JsonNode schemaInvalidResponse = JSON.readTree(schemaInvalidBytes);
    assertThat(schemaInvalidResponse.isObject()).isTrue();
    assertThat(fieldNames(schemaInvalidResponse))
        .containsExactlyInAnyOrder(
            "schemaVersion",
            "taskKey",
            "objects",
            "explicitDecisions",
            "readRequests",
            "issues",
            "fixtureBadShape");
    assertThat(schemaInvalidResponse).isEqualTo(expectedSchemaInvalidResponse);

    PrivateModelJobResultStore schemaInvalidJobStore =
        new PrivateModelJobResultStore(
            root.resolve("journal"), AnalysisRunId.parse(schemaInvalidRun), "ontology-refinement");
    ObjectNode schemaInvalidOutcome =
        schemaInvalidJobStore.readOntologyOutcome(schemaInvalidTaskKey).orElseThrow();
    assertThat(schemaInvalidOutcome.path("taskKey").asText()).isEqualTo(schemaInvalidTaskKey);
    assertThat(schemaInvalidOutcome.path("kind").asText()).isEqualTo("BUILD");
    assertThat(schemaInvalidOutcome.path("response").isObject()).isTrue();
    assertThat(schemaInvalidOutcome.path("response")).isEqualTo(expectedSchemaInvalidResponse);
    assertThat(schemaInvalidOutcome.path("metadata").path("requestStarted").asBoolean()).isTrue();
    assertThat(schemaInvalidOutcome.path("metadata").path("requestEnded").asBoolean()).isTrue();
    assertThat(schemaInvalidOutcome.path("metadata").path("structureValid").asBoolean()).isFalse();
    assertThat(schemaInvalidOutcome.path("metadata").path("rawCaptureStatus").asText())
        .isEqualTo("COMPLETE");
    assertThat(schemaInvalidOutcome.findValuesAsText("code"))
        .contains("ONTOLOGY_REFINEMENT_RESPONSE_SCHEMA_INVALID");
    var schemaInvalidRaw =
        schemaInvalidJobStore.readOntologyRaw(schemaInvalidTaskKey).orElseThrow();
    assertThat(schemaInvalidRaw.status()).hasToString("COMPLETE");
    assertThat(schemaInvalidRaw.actualBytes()).isEqualTo(schemaInvalidBytes.length);
    assertThat(schemaInvalidRaw.capturedUtf8().copyToByteArray())
        .containsExactly(schemaInvalidBytes);

    Object schemaInvalidConfiguration = configuredConfiguration(refinementConfigFile);
    Object schemaInvalidStores = configuredStores(schemaInvalidConfiguration);
    Object schemaInvalidBaseConfiguration = configuredConfiguration(fixture.configFile());
    Object schemaInvalidBaseStores = configuredStores(schemaInvalidBaseConfiguration);
    ModulePublicationReference schemaInvalidCheckpoint;
    JsonNode reopenedSchemaInvalidCatalog;
    try (AutoCloseable outputStores = (AutoCloseable) schemaInvalidStores;
        AutoCloseable originalBaseStores = (AutoCloseable) schemaInvalidBaseStores) {
      RunStoreHandle outputStore = component(schemaInvalidStores, "store", RunStoreHandle.class);
      RunStoreHandle baseStore = component(schemaInvalidBaseStores, "store", RunStoreHandle.class);
      AnalysisRunOutput schemaInvalidOutput =
          RunStoreBootstrap.reopenAnalysisRunOutput(
                  outputStore, AnalysisRunId.parse(schemaInvalidRun))
              .orElseThrow();
      assertThat(schemaInvalidOutput.ontologyOutput().executionComplete()).isTrue();
      assertThat(schemaInvalidOutput.ontologyOutput().contractComplete()).isFalse();
      assertThat(schemaInvalidOutput.ontologyOutput().requiredScopeComplete()).isFalse();
      assertThat(schemaInvalidOutput.ontologyOutput().semanticReviewState())
          .isEqualTo("CONTRACT_INVALID");
      schemaInvalidCheckpoint = schemaInvalidOutput.ontologyOutput().catalogCheckpoint();
      assertThat(schemaInvalidCheckpoint).isNotNull();

      CanonicalModuleArtifactStore outputModules =
          component(schemaInvalidStores, "outputModules", CanonicalModuleArtifactStore.class);
      CanonicalAnalysisStepArtifactStore outputEvidenceSteps =
          component(schemaInvalidStores, "evidenceSteps", CanonicalAnalysisStepArtifactStore.class);
      CanonicalModuleArtifactStore baseModules =
          component(schemaInvalidBaseStores, "outputModules", CanonicalModuleArtifactStore.class);
      CanonicalAnalysisStepArtifactStore baseEvidenceSteps =
          component(
              schemaInvalidBaseStores, "evidenceSteps", CanonicalAnalysisStepArtifactStore.class);
      ReopenedModulePublication schemaInvalidPublication =
          outputModules.reopen(schemaInvalidCheckpoint);
      assertThat(schemaInvalidPublication.receipt().moduleVersion()).isEqualTo("v5");
      OntologyScopedComputationCheckpoint reopenedBase =
          new OntologyCheckpointReader(
                  baseModules,
                  baseEvidenceSteps,
                  null,
                  org.sourceanalysis.app.adapter.cli.OntologyConfiguredRuntime
                      .scopedProjectionVerifier(baseStore, root.resolve("journal")))
              .reopenScopedComputation(computationCheckpoint, computationSourceBasis);
      final String schemaInvalidSourceTaskRef = sourceMenuTaskRef;
      OntologyUsePublishedOutcome reopenedBaseSourceOutcome =
          reopenedBase.publishedOutcomes().stream()
              .filter(outcome -> schemaInvalidSourceTaskRef.equals(outcome.taskRef()))
              .findFirst()
              .orElseThrow();
      assertThat(reopenedBaseSourceOutcome.contractComplete()).isTrue();

      org.sourceanalysis.app.runtime.OntologyArtifactReader freshSchemaInvalidReader =
          new org.sourceanalysis.app.runtime.OntologyArtifactReader(
              outputModules,
              outputEvidenceSteps,
              baseModules,
              outputModules,
              null,
              org.sourceanalysis.app.adapter.cli.OntologyConfiguredRuntime
                  .scopedProjectionVerifier(baseStore, root.resolve("journal")));
      JsonNode reopenedSuccessfulV5Catalog =
          freshSchemaInvalidReader.reopenScopedRefined(nonemptyRefinedCheckpoint).toJson();
      assertThat(reopenedSuccessfulV5Catalog.path("projectionData").path("candidateRecords"))
          .isEqualTo(nonemptyRefinedCatalog.path("projectionData").path("candidateRecords"));
      reopenedSchemaInvalidCatalog =
          freshSchemaInvalidReader.reopenScopedRefined(schemaInvalidCheckpoint).toJson();
      assertThat(reopenedSchemaInvalidCatalog.path("projectionData").path("candidateRecords"))
          .isEqualTo(nonemptyRefinedCatalog.path("projectionData").path("candidateRecords"));
      JsonNode retainedSchemaInvalidOriginalRecord = null;
      for (JsonNode candidate :
          reopenedSchemaInvalidCatalog.path("projectionData").path("candidateRecords")) {
        if (sourceMenuTaskRef.equals(candidate.path("identity").path("taskRef").asText())) {
          retainedSchemaInvalidOriginalRecord = candidate;
          break;
        }
      }
      assertThat(retainedSchemaInvalidOriginalRecord)
          .as("the original C record must remain attributable after schema-invalid BUILD")
          .isNotNull();
      assertThat(retainedSchemaInvalidOriginalRecord.path("record").path("payload"))
          .isEqualTo(originalSourceOutcomeForContinuation.path("response"));
      assertThat(reopenedSchemaInvalidCatalog.path("rawArtifacts")).hasSize(1);
      JsonNode schemaInvalidRawArtifact = reopenedSchemaInvalidCatalog.path("rawArtifacts").get(0);
      assertThat(schemaInvalidRawArtifact.path("taskRef").asText()).isEqualTo(schemaInvalidTaskKey);
      assertThat(schemaInvalidRawArtifact.path("diagnostic").asText())
          .isEqualTo("ACTUAL_MODEL_RESPONSE_CAPTURED");
      assertThat(schemaInvalidRawArtifact.path("rawBytes").asText())
          .isEqualTo(new String(schemaInvalidBytes, StandardCharsets.UTF_8));
      JsonNode retainedSchemaInvalidSourceMap = null;
      for (JsonNode row : jsonlRecords(schemaInvalidPublication, "ontology-source-map.jsonl")) {
        if (("canonical-outcome:" + sourceMenuTaskRef).equals(row.path("ref").asText())) {
          retainedSchemaInvalidSourceMap = row.path("value");
          break;
        }
      }
      assertThat(retainedSchemaInvalidSourceMap).isEqualTo(originalSourceMapForContinuation);
    }

    Invocation schemaInvalidCatalogArtifact =
        invokeFreshJvm(
            refinementConfigFile,
            environment,
            "artifact",
            "--run",
            schemaInvalidRun,
            "--key",
            "ONTOLOGY_CATALOG",
            "--max-bytes",
            "16000000");
    assertThat(schemaInvalidCatalogArtifact.exitCode())
        .as(schemaInvalidCatalogArtifact.errors())
        .isZero();
    JsonNode publicSchemaInvalidCatalog = JSON.readTree(schemaInvalidCatalogArtifact.output());
    assertThat(publicSchemaInvalidCatalog.path("projectionData").path("candidateRecords"))
        .isNotEmpty();
    JsonNode schemaInvalidIssue = null;
    for (JsonNode issue : publicSchemaInvalidCatalog.path("issues")) {
      if (schemaInvalidTaskKey.equals(issue.path("targetKey").asText())) {
        schemaInvalidIssue = issue;
        break;
      }
    }
    assertThat(schemaInvalidIssue).isNotNull();
    assertThat(schemaInvalidIssue.path("category").asText()).isEqualTo("reading");
    assertThat(schemaInvalidIssue.path("reasonCode").asText())
        .isEqualTo("ONTOLOGY_REFINEMENT_RESPONSE_SCHEMA_INVALID");
    assertThat(schemaInvalidCatalogArtifact.output())
        .contains(sourceMenuTaskRef, schemaInvalidTaskKey);

    Invocation schemaInvalidHtmlArtifact =
        invokeFreshJvm(
            refinementConfigFile,
            environment,
            "artifact",
            "--run",
            schemaInvalidRun,
            "--key",
            "ONTOLOGY_VIEW_HTML",
            "--max-bytes",
            "16000000");
    assertThat(schemaInvalidHtmlArtifact.exitCode())
        .as(schemaInvalidHtmlArtifact.errors())
        .isZero();
    assertThat(schemaInvalidHtmlArtifact.output())
        .startsWith("<!doctype html>")
        .contains(schemaInvalidTaskKey, "ONTOLOGY_REFINEMENT_RESPONSE_SCHEMA_INVALID");

    Invocation preservedSuccessfulCatalog =
        invokeFreshJvm(
            refinementConfigFile,
            environment,
            "artifact",
            "--run",
            nonemptyRefinementRun,
            "--key",
            "ONTOLOGY_CATALOG",
            "--max-bytes",
            "16000000");
    assertThat(preservedSuccessfulCatalog.exitCode())
        .as(preservedSuccessfulCatalog.errors())
        .isZero();
    assertThat(preservedSuccessfulCatalog.output()).contains(sourceMenuTaskRef);
    Invocation preservedSuccessfulHtml =
        invokeFreshJvm(
            refinementConfigFile,
            environment,
            "artifact",
            "--run",
            nonemptyRefinementRun,
            "--key",
            "ONTOLOGY_VIEW_HTML",
            "--max-bytes",
            "16000000");
    assertThat(preservedSuccessfulHtml.exitCode()).as(preservedSuccessfulHtml.errors()).isZero();
    assertThat(preservedSuccessfulHtml.output()).startsWith("<!doctype html>");

    assertEmptyBusinessViewV5RunsThroughV13(
        root,
        refinementConfigFile,
        environment,
        capture,
        computationCheckpoint,
        computationSourceBasis,
        verifiedComputationFinalTaskRefs);
  }

  @org.junit.jupiter.params.ParameterizedTest
  @org.junit.jupiter.params.provider.ValueSource(booleans = {false, true})
  void scopedLocalAndComputationShareConfiguredReadingBudgetAcrossFreshRuns(boolean semantic)
      throws Exception {
    Path root = temporaryDirectory.resolve("scoped-shared-reading-budget");
    OntologyConfiguredEntryTest.ConfigFixture fixture =
        OntologyConfiguredEntryTest.ConfigFixture.createComplete(root);
    Path codexHome = Files.createDirectories(root.resolve("codex-home"));
    Path capture = Files.createDirectories(root.resolve("transport-capture"));
    installActualTransport(fixture, capture);
    ObjectNode config = (ObjectNode) JSON.readTree(Files.readString(fixture.configFile()));
    config.with("ontology").putArray("selectedSingleTaskRefs");
    config.with("ontology").putArray("selectedPairTaskRefs");
    config.with("modelJobs").put("maxConcurrentJobs", 6);
    config.with("modelJobs").with("provider").put("maxConcurrentJobs", 6);
    Files.write(fixture.configFile(), CODEC.encodeCanonical(config).copyToByteArray());
    addScopedStep06V4OutputPolicies(fixture.configFile());
    addScopedStep07V4OutputPolicies(fixture.configFile());
    if (semantic) {
      ObjectNode scopedConfig = (ObjectNode) JSON.readTree(Files.readString(fixture.configFile()));
      selectSemanticUsePublication(scopedConfig, root);
      Files.write(fixture.configFile(), CODEC.encodeCanonical(scopedConfig).copyToByteArray());
    }

    Map<String, String> environment = Map.of("P11_CODEX_HOME", codexHome.toString());
    List<String> entries = EntryEvidenceCanonicalStoreContractTest.entryIds(2);

    Invocation localStart =
        invokeFreshJvm(
            fixture.configFile(),
            environment,
            "start",
            "--target",
            "ontology-single",
            "--scope",
            "frontend-registered",
            "--include-entry",
            entries.get(0),
            "--include-entry",
            entries.get(1),
            "--max-starts",
            "8");
    assertThat(localStart.exitCode()).as(localStart.errors()).isZero();
    String localRun = runId(localStart);
    PersistedAnalysisRunRequest localPersisted = reopenRequest(fixture.configFile(), localRun);
    ObjectNode localFrozen = frozenFor(root.resolve("journal"), localPersisted.request());
    ScopedBudget localBudget =
        scopedBudget(root.resolve("journal"), localRun, localPersisted.request(), localFrozen);
    assertThat(Files.exists(fixture.providerInvocationMarker())).isFalse();

    PrivateModelJobResultStore seedStore =
        new PrivateModelJobResultStore(
            root.resolve("journal"), AnalysisRunId.parse(localRun), "ontology-single-entry");
    seedTerminalStarts(seedStore, localBudget.binding(), 7);
    assertBudgetSnapshot(seedStore, localBudget.binding(), 7, 7, 0);

    Invocation localExecution =
        invokeFreshJvm(
            fixture.configFile(),
            environment,
            "execute-step",
            "--target",
            "ontology-single",
            "--run",
            localRun);
    assertThat(localExecution.exitCode()).as(localExecution.errors()).isZero();
    assertThat(localExecution.output()).contains("lifecycleState=FINISHED");
    int localProviderCalls = requestCount(capture);
    assertThat(localProviderCalls)
        .as("the seeded v2 journal leaves at most one real LOCAL Provider slot")
        .isPositive()
        .isLessThanOrEqualTo(1);
    assertBudgetSnapshot(seedStore, localBudget.binding(), 8, 8, 0);

    Invocation computationStart =
        invokeFreshJvm(
            fixture.configFile(),
            environment,
            "start",
            "--target",
            "ontology-catalog",
            "--scope",
            "frontend-registered",
            "--reading-kind",
            "computation",
            "--include-entry",
            entries.get(0),
            "--include-entry",
            entries.get(1),
            "--max-starts",
            "8");
    assertThat(computationStart.exitCode()).as(computationStart.errors()).isZero();
    String computationRun = runId(computationStart);
    PersistedAnalysisRunRequest computationPersisted =
        reopenRequest(fixture.configFile(), computationRun);
    ObjectNode computationFrozen =
        frozenFor(root.resolve("journal"), computationPersisted.request());
    JsonNode computationBudget = computationFrozen.path("orchestration").path("budget");
    assertThat(computationBudget.path("cohortId").asText())
        .as("independent LOCAL and C runs over the same source/page scope share a cohort")
        .isEqualTo(localBudget.binding().cohortId());
    assertThat(computationBudget.path("sourceBasisSha256").asText())
        .isEqualTo(localBudget.sourceBasisSha256());
    assertThat(textValues(computationBudget.path("completeGeneratedEntryIds")))
        .containsExactlyElementsOf(localBudget.entryIds());
    assertThat(computationRun).isNotEqualTo(localRun);

    Invocation computationExecution =
        invokeFreshJvm(
            fixture.configFile(),
            environment,
            "execute-step",
            "--target",
            "ontology-catalog",
            "--run",
            computationRun);
    assertThat(computationExecution.exitCode()).as(computationExecution.errors()).isZero();
    assertThat(computationExecution.output()).contains("lifecycleState=FINISHED");
    assertThat(requestCount(capture))
        .as("C must be admitted per task but cannot start a ninth Provider request")
        .isEqualTo(localProviderCalls);

    Object computationConfiguration = configuredConfiguration(fixture.configFile());
    Object computationStores = configuredStores(computationConfiguration);
    try (AutoCloseable stores = (AutoCloseable) computationStores) {
      RunStoreHandle store = component(computationStores, "store", RunStoreHandle.class);
      AnalysisRunOutput output =
          RunStoreBootstrap.reopenAnalysisRunOutput(store, AnalysisRunId.parse(computationRun))
              .orElseThrow();
      assertThat(output.ontologyOutput().catalogCheckpoint()).isNotNull();
      var checkpoint =
          new OntologyCheckpointReader(
                  component(computationStores, "outputModules", CanonicalModuleArtifactStore.class),
                  component(
                      computationStores, "evidenceSteps", CanonicalAnalysisStepArtifactStore.class),
                  null,
                  org.sourceanalysis.app.adapter.cli.OntologyConfiguredRuntime
                      .scopedProjectionVerifier(store, root.resolve("journal")))
              .reopenScopedComputation(
                  output.ontologyOutput().catalogCheckpoint(),
                  computationPersisted.request().selectedSourceBasis());
      assertThat(checkpoint.publishedOutcomes()).isNotEmpty();
      assertThat(checkpoint.publishedOutcomes())
          .allSatisfy(
              outcome ->
                  assertThat(outcome.status())
                      .as("shared-budget exhaustion is a local per-task admission outcome")
                      .isEqualTo(OntologyUseJobOutcome.Status.CAPACITY_BLOCKED));
    }
  }

  @Test
  void directAgentRejectsScopedContextWithoutReadingBudgetProofBeforeCorpusOrProvider()
      throws Exception {
    Path root = temporaryDirectory.resolve("scoped-missing-reading-budget-proof");
    OntologyConfiguredEntryTest.ConfigFixture fixture =
        OntologyConfiguredEntryTest.ConfigFixture.createComplete(root);
    ObjectNode config = fixture.config().deepCopy();
    config.with("ontology").putArray("selectedSingleTaskRefs");
    config.with("ontology").putArray("selectedPairTaskRefs");
    config.with("modelJobs").put("maxConcurrentJobs", 6);
    config.with("modelJobs").with("provider").put("maxConcurrentJobs", 6);
    Files.write(fixture.configFile(), CODEC.encodeCanonical(config).copyToByteArray());
    addScopedStep06V4OutputPolicies(fixture.configFile());
    List<String> entries = EntryEvidenceCanonicalStoreContractTest.entryIds(2);
    Invocation start =
        invoke(
            fixture.configFile(),
            "start",
            "--target",
            "ontology-single",
            "--scope",
            "frontend-registered",
            "--include-entry",
            entries.get(0),
            "--include-entry",
            entries.get(1),
            "--max-starts",
            "8");
    assertThat(start.exitCode()).as(start.errors()).isZero();
    String runId = runId(start);

    Object configuration = configuredConfiguration(fixture.configFile());
    Object openedStores = configuredStores(configuration);
    try (AutoCloseable stores = (AutoCloseable) openedStores) {
      PersistedAnalysisRunRequest persisted = reopenRequest(fixture.configFile(), runId);
      PersistedOntologyRunExecutor configured =
          configuredExecutor(
              configuration,
              openedStores,
              persisted.request(),
              persisted.request().ontologyInputs());
      OntologyUseExecutionContext configuredContext =
          field(configured, "useExecutionContext", OntologyUseExecutionContext.class);
      OntologyUseExecutionContext missingBudgetContext =
          contextWithoutReadingBudget(configuredContext);
      AtomicInteger corpusLoads = new AtomicInteger();
      AtomicInteger configurationCalls = new AtomicInteger();
      PersistedOntologyRunExecutor direct =
          new PersistedOntologyRunExecutor(
              component(openedStores, "store", RunStoreHandle.class),
              ignored -> {
                corpusLoads.incrementAndGet();
                throw new AssertionError("scoped budget denial must precede corpus loading");
              },
              component(openedStores, "outputModules", CanonicalModuleArtifactStore.class),
              component(openedStores, "evidenceSteps", CanonicalAnalysisStepArtifactStore.class),
              ignored -> {
                configurationCalls.incrementAndGet();
                throw new AssertionError(
                    "scoped budget denial must precede configuration creation");
              },
              field(configured, "explicitOutputControls", ArtifactControls.class),
              missingBudgetContext);
      LocalRepositoryAnalysisAgent agent =
          new LocalRepositoryAnalysisAgent(
              component(openedStores, "store", RunStoreHandle.class),
              RepositoryAnalysisRunCoordinator.configured(direct::execute));

      assertThatThrownBy(
              () ->
                  agent.executeStep(
                      new AnalysisStepExecutionRequest(
                          AnalysisRunId.parse(runId),
                          AnalysisExecutionIntent.RECOGNIZE_ONTOLOGY,
                          null,
                          null)))
          .isExactlyInstanceOf(IllegalArgumentException.class)
          .hasMessage("ONTOLOGY_SCOPED_CONTEXT_INVALID");
      assertThat(corpusLoads).hasValue(0);
      assertThat(configurationCalls).hasValue(0);
      assertThat(Files.exists(fixture.providerInvocationMarker())).isFalse();
      assertThat(
              RunStoreBootstrap.reopenAnalysisRunOutput(
                  component(openedStores, "store", RunStoreHandle.class),
                  AnalysisRunId.parse(runId)))
          .isEmpty();
    }
  }

  @Test
  void directAgentRejectsScopedContextWithHigherUnboundBudgetBeforeCorpusOrProvider()
      throws Exception {
    Path root = temporaryDirectory.resolve("scoped-higher-reading-budget-proof");
    OntologyConfiguredEntryTest.ConfigFixture fixture =
        OntologyConfiguredEntryTest.ConfigFixture.createComplete(root);
    ObjectNode config = fixture.config().deepCopy();
    config.with("ontology").putArray("selectedSingleTaskRefs");
    config.with("ontology").putArray("selectedPairTaskRefs");
    config.with("modelJobs").put("maxConcurrentJobs", 2);
    config.with("modelJobs").with("provider").put("maxConcurrentJobs", 2);
    Files.write(fixture.configFile(), CODEC.encodeCanonical(config).copyToByteArray());
    addScopedStep06V4OutputPolicies(fixture.configFile());
    addScopedStep07V4OutputPolicies(fixture.configFile());
    List<String> entries = EntryEvidenceCanonicalStoreContractTest.entryIds(2);
    Invocation start =
        invoke(
            fixture.configFile(),
            "start",
            "--target",
            "ontology-single",
            "--scope",
            "frontend-registered",
            "--include-entry",
            entries.get(0),
            "--include-entry",
            entries.get(1),
            "--max-starts",
            "2");
    assertThat(start.exitCode()).as(start.errors()).isZero();
    String runId = runId(start);

    Object configuration = configuredConfiguration(fixture.configFile());
    Object openedStores = configuredStores(configuration);
    try (AutoCloseable stores = (AutoCloseable) openedStores) {
      PersistedAnalysisRunRequest persisted = reopenRequest(fixture.configFile(), runId);
      PersistedOntologyRunExecutor configured =
          configuredExecutor(
              configuration,
              openedStores,
              persisted.request(),
              persisted.request().ontologyInputs());
      OntologyUseExecutionContext configuredContext =
          field(configured, "useExecutionContext", OntologyUseExecutionContext.class);
      OntologyUseExecutionContext.ScopedReadingBudgetProof savedProof =
          scopedReadingBudgetProof(configuredContext);
      assertThat(savedProof.maxStarts()).isEqualTo(2);
      assertThat(savedProof.maxConcurrency()).isEqualTo(2);
      assertThat(savedProof.cohortMaxConcurrency()).isEqualTo(2);

      PrivateModelJobResultStore store =
          new PrivateModelJobResultStore(
              savedProof.journalDirectory(), AnalysisRunId.parse(runId), "ontology-single-entry");
      ReadingBudgetBinding raisedBinding =
          store.bindOntologyReadingBudget(
              savedProof.sourceBasisSha256(),
              savedProof.completeGeneratedEntryIds(),
              savedProof.maxStarts() + 1,
              savedProof.cohortMaxConcurrency() + 1);
      assertThat(raisedBinding.cohortId())
          .as("the forged higher-limit proof keeps the saved source/entry cohort")
          .isEqualTo(savedProof.cohortId());
      assertBudgetSnapshot(store, raisedBinding, 0, 0, 0);
      OntologyUseExecutionContext.ScopedReadingBudgetProof higherProof =
          new OntologyUseExecutionContext.ScopedReadingBudgetProof(
              savedProof.journalDirectory(),
              raisedBinding.cohortId(),
              raisedBinding.sourceBasisSha256(),
              raisedBinding.entryIds(),
              raisedBinding.maxStarts(),
              savedProof.maxConcurrency(),
              raisedBinding.maxConcurrency(),
              savedProof.quotaScope());
      OntologyUseExecutionContext forgedContext =
          contextWithReadingBudgetProof(configuredContext, higherProof);
      AtomicInteger corpusLoads = new AtomicInteger();
      AtomicInteger configurationCalls = new AtomicInteger();
      LocalRepositoryAnalysisAgent agent =
          directAgent(openedStores, configured, forgedContext, corpusLoads, configurationCalls);

      assertThatThrownBy(
              () ->
                  agent.executeStep(
                      new AnalysisStepExecutionRequest(
                          AnalysisRunId.parse(runId),
                          AnalysisExecutionIntent.RECOGNIZE_ONTOLOGY,
                          null,
                          null)))
          .isExactlyInstanceOf(IllegalArgumentException.class)
          .hasMessage("ONTOLOGY_SCOPED_CONTEXT_INVALID");
      assertThat(corpusLoads).hasValue(0);
      assertThat(configurationCalls).hasValue(0);
      assertThat(Files.exists(fixture.providerInvocationMarker())).isFalse();
    }
  }

  @Test
  void directAgentRejectsScopedContextWithForeignBudgetJournalBeforeCorpusOrProvider()
      throws Exception {
    Path root = temporaryDirectory.resolve("scoped-foreign-reading-budget-journal");
    OntologyConfiguredEntryTest.ConfigFixture fixture =
        OntologyConfiguredEntryTest.ConfigFixture.createComplete(root);
    ObjectNode config = fixture.config().deepCopy();
    config.with("ontology").putArray("selectedSingleTaskRefs");
    config.with("ontology").putArray("selectedPairTaskRefs");
    config.with("modelJobs").put("maxConcurrentJobs", 2);
    config.with("modelJobs").with("provider").put("maxConcurrentJobs", 2);
    Files.write(fixture.configFile(), CODEC.encodeCanonical(config).copyToByteArray());
    addScopedStep06V4OutputPolicies(fixture.configFile());
    addScopedStep07V4OutputPolicies(fixture.configFile());
    List<String> entries = EntryEvidenceCanonicalStoreContractTest.entryIds(2);
    Invocation start =
        invoke(
            fixture.configFile(),
            "start",
            "--target",
            "ontology-single",
            "--scope",
            "frontend-registered",
            "--include-entry",
            entries.get(0),
            "--include-entry",
            entries.get(1),
            "--max-starts",
            "2");
    assertThat(start.exitCode()).as(start.errors()).isZero();
    String runId = runId(start);

    Object configuration = configuredConfiguration(fixture.configFile());
    Object openedStores = configuredStores(configuration);
    try (AutoCloseable stores = (AutoCloseable) openedStores) {
      PersistedAnalysisRunRequest persisted = reopenRequest(fixture.configFile(), runId);
      PersistedOntologyRunExecutor configured =
          configuredExecutor(
              configuration,
              openedStores,
              persisted.request(),
              persisted.request().ontologyInputs());
      OntologyUseExecutionContext configuredContext =
          field(configured, "useExecutionContext", OntologyUseExecutionContext.class);
      OntologyUseExecutionContext.ScopedReadingBudgetProof savedProof =
          scopedReadingBudgetProof(configuredContext);
      Path foreignJournal = Files.createDirectories(root.resolve("foreign-journal")).toRealPath();
      assertThat(foreignJournal).isNotEqualTo(savedProof.journalDirectory());
      String persistedConfigurationSha256 =
          persisted.request().ontologyInputs().modelExecutionConfigurationRef().sha256().value();
      Path foreignConfiguration =
          Files.createDirectories(foreignJournal.resolve("ontology-configurations"))
              .resolve(persistedConfigurationSha256 + ".json");
      Files.copy(
          savedProof
              .journalDirectory()
              .resolve("ontology-configurations")
              .resolve(persistedConfigurationSha256 + ".json"),
          foreignConfiguration);
      assertThat(sha256(Files.readAllBytes(foreignConfiguration)))
          .isEqualTo(persistedConfigurationSha256);
      OntologyUseExecutionContext.ScopedReadingBudgetProof foreignProof =
          new OntologyUseExecutionContext.ScopedReadingBudgetProof(
              foreignJournal,
              savedProof.cohortId(),
              savedProof.sourceBasisSha256(),
              savedProof.completeGeneratedEntryIds(),
              savedProof.maxStarts(),
              savedProof.maxConcurrency(),
              savedProof.cohortMaxConcurrency(),
              savedProof.quotaScope());
      OntologyUseExecutionContext forgedContext =
          contextWithReadingBudgetProof(configuredContext, foreignProof);
      AtomicInteger corpusLoads = new AtomicInteger();
      AtomicInteger configurationCalls = new AtomicInteger();
      LocalRepositoryAnalysisAgent agent =
          directAgent(openedStores, configured, forgedContext, corpusLoads, configurationCalls);

      assertThatThrownBy(
              () ->
                  agent.executeStep(
                      new AnalysisStepExecutionRequest(
                          AnalysisRunId.parse(runId),
                          AnalysisExecutionIntent.RECOGNIZE_ONTOLOGY,
                          null,
                          null)))
          .isExactlyInstanceOf(IllegalArgumentException.class)
          .hasMessage("ONTOLOGY_SCOPED_CONTEXT_INVALID");
      assertThat(corpusLoads).hasValue(0);
      assertThat(configurationCalls).hasValue(0);
      assertThat(Files.exists(fixture.providerInvocationMarker())).isFalse();
    }
  }

  @Test
  void scopedVerifierReusesOneIssuedMenuForTwoBlocksAndRejectsSignedDrift() throws Exception {
    Path root = temporaryDirectory.resolve("scoped-menu-reuse-two-blocks");
    OntologyConfiguredEntryTest.ConfigFixture fixture =
        OntologyConfiguredEntryTest.ConfigFixture.createComplete(root);
    addScopedStep06V4OutputPolicies(fixture.configFile());
    addScopedStep07V4OutputPolicies(fixture.configFile());

    Path codexHome = Files.createDirectories(root.resolve("codex-home"));
    Path capture = Files.createDirectories(root.resolve("transport-capture"));
    installActualTransport(fixture, capture);
    ObjectNode config =
        (ObjectNode) JSON.readTree(Files.readString(fixture.configFile(), StandardCharsets.UTF_8));
    config.with("ontology").putArray("selectedSingleTaskRefs");
    config.with("ontology").putArray("selectedPairTaskRefs");
    Files.write(fixture.configFile(), CODEC.encodeCanonical(config).copyToByteArray());
    Map<String, String> environment =
        Map.of("P11_CODEX_HOME", codexHome.toString(), "P11_CAPTURE_FAKE_STDERR", "1");
    List<String> includedEntries = EntryEvidenceCanonicalStoreContractTest.entryIds(2);

    Invocation localStart =
        invokeFreshJvmWithTimeout(
            fixture.configFile(),
            environment,
            "start",
            "--target",
            "ontology-single",
            "--scope",
            "frontend-registered",
            "--include-entry",
            includedEntries.get(0),
            "--include-entry",
            includedEntries.get(1),
            "--max-starts",
            "10");
    assertThat(localStart.exitCode()).as(localStart.errors()).isZero();
    String localRun = runId(localStart);
    Invocation localExecution =
        invokeFreshJvmWithTimeout(
            fixture.configFile(),
            environment,
            "execute-step",
            "--target",
            "ontology-single",
            "--run",
            localRun);
    assertThat(localExecution.exitCode()).as(localExecution.errors()).isZero();

    Invocation referenceStart =
        invokeFreshJvmWithTimeout(
            fixture.configFile(),
            environment,
            "start",
            "--target",
            "ontology-catalog",
            "--scope",
            "frontend-registered",
            "--reading-kind",
            "reference",
            "--include-entry",
            includedEntries.get(0),
            "--include-entry",
            includedEntries.get(1),
            "--prerequisite-run",
            localRun,
            "--max-starts",
            "10");
    assertThat(referenceStart.exitCode()).as(referenceStart.errors()).isZero();
    String referenceRun = runId(referenceStart);
    Invocation referenceExecution =
        invokeFreshJvmWithTimeout(
            fixture.configFile(),
            environment,
            "execute-step",
            "--target",
            "ontology-catalog",
            "--run",
            referenceRun);
    assertThat(referenceExecution.exitCode()).as(referenceExecution.errors()).isZero();

    PersistedAnalysisRunRequest referenceRequest =
        reopenRequest(fixture.configFile(), referenceRun);
    Object configuration = configuredConfiguration(fixture.configFile());
    Object openedStores = configuredStores(configuration);
    try (AutoCloseable stores = (AutoCloseable) openedStores) {
      RunStoreHandle store = component(openedStores, "store", RunStoreHandle.class);
      AnalysisRunOutput output =
          RunStoreBootstrap.reopenAnalysisRunOutput(store, AnalysisRunId.parse(referenceRun))
              .orElseThrow();
      ModulePublicationReference checkpoint = output.ontologyOutput().catalogCheckpoint();
      assertThat(checkpoint).isNotNull();
      SelectedSourceBasis basis = referenceRequest.request().selectedSourceBasis();
      OntologyCheckpointReader reader =
          new OntologyCheckpointReader(
              component(openedStores, "outputModules", CanonicalModuleArtifactStore.class),
              component(openedStores, "evidenceSteps", CanonicalAnalysisStepArtifactStore.class));
      OntologyScopedCatalogCheckpoint catalog = reader.reopenScopedCatalog(checkpoint, basis);

      String sourceTaskRef = null;
      ObjectNode publicMenu = null;
      for (OntologyUsePublishedOutcome outcome : catalog.publishedOutcomes()) {
        if (outcome.kind() != OntologyUseKind.REFERENCE
            || !catalog.verifiedScopedSelection().stageTaskRefs().contains(outcome.taskRef())) {
          continue;
        }
        Invocation menuInvocation =
            invokeFreshJvmWithTimeout(
                fixture.configFile(),
                environment,
                "artifact",
                "--run",
                referenceRun,
                "--key",
                "ONTOLOGY_REFINEMENT_SOURCE_MENU",
                "--task-ref",
                outcome.taskRef(),
                "--max-bytes",
                "16000000");
        if (menuInvocation.exitCode() != 0) continue;
        ObjectNode menu = (ObjectNode) JSON.readTree(menuInvocation.output());
        long locatorCount =
            StreamSupport.stream(menu.path("items").spliterator(), false)
                .filter(item -> "LOCATOR_SLICE".equals(item.path("mode").asText()))
                .count();
        if (locatorCount >= 2) {
          sourceTaskRef = outcome.taskRef();
          publicMenu = menu;
          break;
        }
      }
      assertThat(sourceTaskRef)
          .as("the finite reference fixture must expose one task with two issued blocks")
          .isNotNull();
      assertThat(publicMenu).isNotNull();
      assertThat(publicMenu.path("sourceMenuReceiptSha256").asText()).matches("[0-9a-f]{64}");
      List<ObjectNode> issuedItems = locatorItems(publicMenu);
      assertThat(issuedItems).hasSizeGreaterThanOrEqualTo(2);

      List<String> finalTaskRefs =
          referenceRequest.request().ontologyInputs().selectedTaskRefs().stream().sorted().toList();
      String scopeFingerprint =
          sha256(CODEC.encodeCanonical(JSON.valueToTree(finalTaskRefs)).copyToByteArray());
      OntologyRefinementInput input =
          OntologyRefinementInput.readScopedCatalog(
              catalog,
              new OntologyRefinementInput.Scope(scopeFingerprint, finalTaskRefs),
              new OntologyRefinementInput.Budget("menu-reuse", 1, 1, 0));
      ObjectNode planWire =
          twoBlockScopedPlan(
              checkpoint,
              finalTaskRefs,
              sourceTaskRef,
              publicMenu.path("sourceMenuReceiptSha256").asText(),
              issuedItems.subList(0, 2),
              config);
      Path planPath = root.resolve("two-block-plan-v4.json");
      Files.write(planPath, CODEC.encodeCanonical(planWire).copyToByteArray());

      Class<?> planType = Class.forName(CONFIGURED_RUNTIME_CLASS + "$RefinementPlan");
      Object plan =
          invokeReflective(planType.getDeclaredMethod("load", Path.class), null, planPath);
      ObjectNode binding = normalRefinementExecutionBinding(configuration);
      CanonicalModuleArtifactStore outputModules =
          component(openedStores, "outputModules", CanonicalModuleArtifactStore.class);
      CountingModuleStore countingModules = new CountingModuleStore(outputModules, checkpoint);
      Object countingStores = replaceOutputModules(openedStores, countingModules);
      Object verified =
          invokeScopedRefinementVerifier(
              configuration,
              countingStores,
              countingModules,
              AnalysisRunId.parse(referenceRun),
              plan,
              input,
              basis,
              catalog.verifiedScopedSelection().stageTaskRefs(),
              binding);
      assertThat(verified).isInstanceOf(List.class);
      assertThat(countingModules.reopenCount())
          .as("one signed source task with two blocks must authenticate its menu once")
          .isEqualTo(1);

      ObjectNode wrongReceipt = planWire.deepCopy();
      String receipt = publicMenu.path("sourceMenuReceiptSha256").asText();
      String changedReceipt = (receipt.charAt(0) == '0' ? '1' : '0') + receipt.substring(1);
      ((ObjectNode) wrongReceipt.path("tasks").get(0))
          .put("sourceMenuReceiptSha256", changedReceipt);
      assertScopedVerifierRejectsVariant(
          root.resolve("wrong-receipt-plan-v4.json"),
          wrongReceipt,
          configuration,
          openedStores,
          checkpoint,
          referenceRun,
          input,
          basis,
          catalog.verifiedScopedSelection().stageTaskRefs(),
          binding);

      ObjectNode wrongTask = planWire.deepCopy();
      ((ObjectNode) wrongTask.at("/tasks/0/task/sourceMenu/0"))
          .put("sourceTaskRef", "foreign-source-task");
      assertScopedVerifierRejectsVariant(
          root.resolve("wrong-task-plan-v4.json"),
          wrongTask,
          configuration,
          openedStores,
          checkpoint,
          referenceRun,
          input,
          basis,
          catalog.verifiedScopedSelection().stageTaskRefs(),
          binding);

      ObjectNode wrongPhysical = planWire.deepCopy();
      ((ObjectNode) wrongPhysical.at("/tasks/0/task/sourceMenu/0"))
          .put("blockRef", "locator-slice-v1-physical-drift");
      assertScopedVerifierRejectsVariant(
          root.resolve("wrong-physical-plan-v4.json"),
          wrongPhysical,
          configuration,
          openedStores,
          checkpoint,
          referenceRun,
          input,
          basis,
          catalog.verifiedScopedSelection().stageTaskRefs(),
          binding);
    }
  }

  private static List<ObjectNode> locatorItems(ObjectNode menu) {
    List<ObjectNode> result = new ArrayList<>();
    for (JsonNode item : menu.path("items")) {
      if (item instanceof ObjectNode object
          && "LOCATOR_SLICE".equals(object.path("mode").asText())) {
        result.add(object.deepCopy());
      }
    }
    return result;
  }

  private static ObjectNode twoBlockScopedPlan(
      ModulePublicationReference checkpoint,
      List<String> finalTaskRefs,
      String sourceTaskRef,
      String receipt,
      List<ObjectNode> items,
      ObjectNode config) {
    ObjectNode plan = JSON.createObjectNode().put("schemaVersion", "ontology-refinement-plan-v4");
    plan.put("planId", "menu-reuse-two-blocks");
    plan.set("baseCatalogCheckpoint", OntologyPublicationSupport.metadataNode(checkpoint));
    ObjectNode scope = plan.putObject("scope");
    scope.put(
        "fingerprint",
        sha256(CODEC.encodeCanonical(JSON.valueToTree(finalTaskRefs)).copyToByteArray()));
    scope.set("taskRefs", JSON.valueToTree(finalTaskRefs));
    plan.putObject("budget").put("maxStarts", 1).put("maxConcurrency", 1);
    plan.putNull("privateImport");
    plan.putNull("historicalReplay");
    plan.putNull("reviewedSupplement");
    plan.putNull("recordCorrectionPolicy");
    ObjectNode entry = plan.putArray("tasks").addObject();
    ObjectNode task = entry.putObject("task");
    task.put("taskKey", "menu-reuse-two-block-task");
    task.put("kind", "BUILD");
    task.put("question", "What source-defined object is represented by these two code slices?");
    task.putArray("scopeTaskRefs").add(sourceTaskRef);
    task.putArray("candidateMenu");
    task.putArray("recordKinds").add("objects");
    JsonNode provider = config.path("modelJobs").path("provider");
    task.putObject("modelConfiguration")
        .put("model", provider.path("model").asText())
        .put("reasoningEffort", provider.path("reasoningEffort").asText())
        .put("serviceTier", "default")
        .put("fastMode", false);
    ArrayNode sourceMenu = task.putArray("sourceMenu");
    for (ObjectNode item : items) {
      ObjectNode selected = sourceMenu.addObject();
      for (String field :
          List.of("shortKey", "sourceTaskRef", "sourceKey", "sourceRef", "blockRef")) {
        selected.set(field, item.path(field).deepCopy());
      }
    }
    entry.put("sourceMenuReceiptSha256", receipt);
    return plan;
  }

  private static ObjectNode normalRefinementExecutionBinding(Object configuration)
      throws Exception {
    Method provider =
        configuredRuntimeType()
            .getDeclaredMethod(
                "providerExecutionIdentity",
                configuration.getClass(),
                boolean.class,
                boolean.class);
    Object identity = invokeReflective(provider, null, configuration, true, false);
    return (ObjectNode)
        invokeReflective(identity.getClass().getDeclaredMethod("identity"), identity);
  }

  private static Object invokeScopedRefinementVerifier(
      Object configuration,
      Object openedStores,
      CanonicalModuleArtifactStore publicationModules,
      AnalysisRunId baseRunId,
      Object plan,
      OntologyRefinementInput input,
      SelectedSourceBasis basis,
      List<String> stageRefs,
      ObjectNode binding)
      throws Exception {
    Method verifier =
        configuredRuntimeType()
            .getDeclaredMethod(
                "verifyScopedRefinementTasks",
                configuration.getClass(),
                openedStores.getClass(),
                CanonicalModuleArtifactStore.class,
                AnalysisRunId.class,
                plan.getClass(),
                OntologyRefinementInput.class,
                SelectedSourceBasis.class,
                List.class,
                ObjectNode.class);
    return invokeReflective(
        verifier,
        null,
        configuration,
        openedStores,
        publicationModules,
        baseRunId,
        plan,
        input,
        basis,
        stageRefs,
        binding);
  }

  private static void assertScopedVerifierRejectsVariant(
      Path path,
      ObjectNode planWire,
      Object configuration,
      Object openedStores,
      ModulePublicationReference checkpoint,
      String baseRun,
      OntologyRefinementInput input,
      SelectedSourceBasis basis,
      List<String> stageRefs,
      ObjectNode binding)
      throws Exception {
    Files.write(path, CODEC.encodeCanonical(planWire).copyToByteArray());
    Class<?> planType = Class.forName(CONFIGURED_RUNTIME_CLASS + "$RefinementPlan");
    Object plan = invokeReflective(planType.getDeclaredMethod("load", Path.class), null, path);
    CanonicalModuleArtifactStore outputModules =
        component(openedStores, "outputModules", CanonicalModuleArtifactStore.class);
    CountingModuleStore countingModules = new CountingModuleStore(outputModules, checkpoint);
    Object countingStores = replaceOutputModules(openedStores, countingModules);
    assertThatThrownBy(
            () ->
                invokeScopedRefinementVerifier(
                    configuration,
                    countingStores,
                    countingModules,
                    AnalysisRunId.parse(baseRun),
                    plan,
                    input,
                    basis,
                    stageRefs,
                    binding))
        .isInstanceOfAny(IllegalArgumentException.class, IllegalStateException.class);
  }

  @Test
  void catalogPreparationAndExecutionReuseTheVerifiedFirstUseCheckpointInProcess()
      throws Exception {
    Path root = temporaryDirectory.resolve("same-process-checkpoint-reuse");
    OntologyConfiguredEntryTest.ConfigFixture fixture =
        OntologyConfiguredEntryTest.ConfigFixture.createComplete(root);
    Path capture = Files.createDirectories(root.resolve("transport-capture"));
    installActualTransport(fixture, capture);
    useCurrentHomeForConfiguredProvider(fixture);

    Invocation start = invoke(fixture.configFile(), "start", "--target", "ontology-single");
    assertThat(start.exitCode()).as(start.errors()).isZero();
    String singleRun = runId(start);
    Invocation single =
        invoke(
            fixture.configFile(),
            "execute-step",
            "--target",
            "ontology-single",
            "--run",
            singleRun);
    assertThat(single.exitCode()).as(single.errors()).isZero();
    assertThat(single.output()).contains("lifecycleState=FINISHED");

    Class<?> configurationType = Class.forName(CONFIGURED_RUNTIME_CLASS + "$Configuration");
    Object configuration =
        invokeReflective(
            configurationType.getDeclaredMethod("load", Path.class), null, fixture.configFile());
    Class<?> openedStoresType = Class.forName(CONFIGURED_RUNTIME_CLASS + "$OpenedStores");
    Object openedStores =
        invokeReflective(
            openedStoresType.getDeclaredMethod("open", configurationType), null, configuration);

    try (AutoCloseable ignored = (AutoCloseable) openedStores) {
      RunStoreHandle store = component(openedStores, "store", RunStoreHandle.class);
      AnalysisRunId firstRunId = AnalysisRunId.parse(singleRun);
      AnalysisRunOutput firstOutput =
          RunStoreBootstrap.reopenAnalysisRunOutput(store, firstRunId).orElseThrow();
      ModulePublicationReference firstRef = firstOutput.ontologyOutput().singleCheckpoint();
      SelectedSourceBasis basis =
          RunStoreBootstrap.reopenPersistedAnalysisRunRequest(store, firstRunId)
              .request()
              .selectedSourceBasis();

      CanonicalModuleArtifactStore originalOutputModules =
          component(openedStores, "outputModules", CanonicalModuleArtifactStore.class);
      CanonicalAnalysisStepArtifactStore evidenceSteps =
          component(openedStores, "evidenceSteps", CanonicalAnalysisStepArtifactStore.class);
      OntologyUseCheckpoint typedFirst =
          new OntologyCheckpointReader(originalOutputModules, evidenceSteps)
              .reopenUses(firstRef, basis);
      assertThat(typedFirst.publishedOutcomes())
          .as("the real single run must retain complete typed LOCAL outcomes")
          .isNotEmpty()
          .allSatisfy(OntologyUseConfiguredRuntimeTest::assertCompleteLocalOutcome);
      assertThat(typedFirst.selection().oldPairTaskRefs()).isEmpty();
      assertThat(Files.exists(capture.resolve("login-status"))).isTrue();

      CountingModuleStore countingOutputModules =
          new CountingModuleStore(originalOutputModules, firstRef);
      Object preparedStores = replaceOutputModules(openedStores, countingOutputModules);
      Class<?> targetType = Class.forName(CONFIGURED_RUNTIME_CLASS + "$Target");
      Object catalogTarget = enumConstant(targetType, "CATALOG");
      Method prepareUseTaskReadings =
          configuredRuntimeType()
              .getDeclaredMethod(
                  "prepareUseTaskReadings",
                  configurationType,
                  openedStoresType,
                  targetType,
                  ModulePublicationReference.class,
                  ObjectNode.class);
      Object prepared =
          invokeReflective(
              prepareUseTaskReadings, null, configuration, preparedStores, catalogTarget, firstRef, null);

      assertThat(countingOutputModules.reopenCount())
          .as("catalog preparation must reopen the finished first checkpoint once")
          .isEqualTo(1);

      OntologyRunInputs provisionalInputs =
          component(prepared, "provisionalInputs", OntologyRunInputs.class);
      SelectedSourceBasis preparedBasis =
          component(prepared, "sourceBasis", SelectedSourceBasis.class);
      OntologyEvidenceCorpus preparedCorpus =
          component(prepared, "corpus", OntologyEvidenceCorpus.class);
      ArtifactControls outputControls =
          component(prepared, "outputControls", ArtifactControls.class);
      ObjectNode frozen = component(prepared, "frozen", ObjectNode.class);
      OntologyUseExecutionContext useContext =
          (OntologyUseExecutionContext)
              invokeReflective(
                  prepared.getClass().getDeclaredMethod("useExecutionContext"), prepared);
      assertThat(useContext).isNotNull();

      Method writeFrozen =
          configuredRuntimeType()
              .getDeclaredMethod("writeFrozen", configurationType, ObjectNode.class);
      ArtifactReference frozenRef =
          (ArtifactReference) invokeReflective(writeFrozen, null, configuration, frozen);
      OntologyRunInputs queuedInputs =
          (OntologyRunInputs)
              invokeReflective(
                  prepared.getClass().getDeclaredMethod("inputs", ArtifactReference.class),
                  prepared,
                  frozenRef);
      assertThat(queuedInputs.operation()).isEqualTo(OntologyRunInputs.Operation.CATALOG);
      assertThat(queuedInputs.firstRoundCheckpoint()).isEqualTo(firstRef);
      assertThat(queuedInputs.profile()).isEqualTo(provisionalInputs.profile());
      assertThat(preparedBasis).isEqualTo(basis);

      AnalysisRunReference queued =
          new LocalRepositoryAnalysisAgent(store)
              .start(AnalysisRunRequest.ontology(queuedInputs, preparedBasis));
      PersistedOntologyRunExecutor executor =
          new PersistedOntologyRunExecutor(
              store,
              inputs -> {
                assertThat(inputs).isEqualTo(queuedInputs);
                return preparedCorpus;
              },
              countingOutputModules,
              evidenceSteps,
              runId ->
                  modelConfiguration(
                      configuration,
                      runId,
                      queuedInputs.profile(),
                      useContext.providerExecutionIdentity()),
              outputControls,
              useContext);
      LocalRepositoryAnalysisAgent executing =
          new LocalRepositoryAnalysisAgent(
              store, RepositoryAnalysisRunCoordinator.configured(executor::execute));
      AnalysisRunReference completed =
          executing.executeStep(
              new AnalysisStepExecutionRequest(
                  queued.runId(), AnalysisExecutionIntent.CONSOLIDATE_ONTOLOGY, firstRunId, null));

      assertThat(completed.lifecycleState())
          .isEqualTo(org.sourceanalysis.app.runtime.AnalysisRunLifecycleState.FINISHED);
      assertThat(countingOutputModules.reopenCount())
          .as("the real coordinator must consume the same verified first checkpoint")
          .isEqualTo(1);
    }
  }

  @Test
  void sourceProfileAndStep05ReferenceDriftStopAtTheConfiguredBoundaryBeforeProvider()
      throws Exception {
    for (ConfigurationDrift drift : ConfigurationDrift.values()) {
      Path root = temporaryDirectory.resolve("mismatch-" + drift.name().toLowerCase());
      OntologyConfiguredEntryTest.ConfigFixture fixture =
          OntologyConfiguredEntryTest.ConfigFixture.createComplete(root);
      Invocation start = invoke(fixture.configFile(), "start", "--target", "ontology-single");
      assertThat(start.exitCode()).as(drift.name()).isZero();
      String runId = runId(start);

      ObjectNode mutated = fixture.config().deepCopy();
      switch (drift) {
        case SOURCE_REFERENCE ->
            mutated
                .with("source")
                .with("preparedPublication")
                .put("analysisStepReceiptSha256", "f".repeat(64));
        case PROFILE -> mutateProfile(mutated);
        case STEP05_REFERENCE ->
            mutated
                .with("ontology")
                .with("evidenceInput")
                .with("step05Reference")
                .put("moduleReceiptSha256", "e".repeat(64));
      }
      Files.write(fixture.configFile(), CODEC.encodeCanonical(mutated).copyToByteArray());

      Invocation failure =
          invoke(
              fixture.configFile(), "execute-step", "--target", "ontology-single", "--run", runId);
      assertThat(failure.exitCode()).as(drift.name()).isNotZero();
      assertThat(failure.output()).as(drift.name()).isBlank();
      assertThat(failure.errors())
          .as(drift.name())
          .doesNotContain("AUTH", "CODEX_HOME", "PROVIDER");
      assertThat(Files.exists(fixture.providerInvocationMarker())).as(drift.name()).isFalse();
    }
  }

  private static void assertCompleteLocalOutcome(OntologyUsePublishedOutcome outcome) {
    assertThat(outcome.kind()).isEqualTo(OntologyUseKind.LOCAL);
    assertThat(outcome.status()).isEqualTo(OntologyUseJobOutcome.Status.SUCCEEDED);
    assertThat(outcome.structureValid()).isTrue();
    assertThat(outcome.outputSchema()).isNotNull();
    assertThat(outcome.response()).isPresent();
    assertThat(outcome.sourceMap()).isNotNull();
    assertThat(outcome.completeMetadata()).isNotEmpty();
  }

  private static void useCurrentHomeForConfiguredProvider(
      OntologyConfiguredEntryTest.ConfigFixture fixture) throws IOException {
    ObjectNode config = fixture.config().deepCopy();
    config.with("modelJobs").with("provider").with("auth").put("codexHomeEnv", "HOME");
    Files.write(fixture.configFile(), CODEC.encodeCanonical(config).copyToByteArray());
  }

  private static void mutateProfile(ObjectNode config) {
    ObjectNode profile = config.with("ontology").with("profile");
    Iterator<String> fields = profile.fieldNames();
    while (fields.hasNext()) {
      String field = fields.next();
      JsonNode value = profile.path(field);
      if (value.isIntegralNumber()) {
        profile.put(field, value.longValue() + 1L);
        return;
      }
    }
    throw new AssertionError("ontology profile fixture has no mutable numeric field");
  }

  private ConfiguredScopedCatalogSource configuredScopedCatalogSource(Path root) throws Exception {
    OntologyConfiguredEntryTest.ConfigFixture fixture =
        OntologyConfiguredEntryTest.ConfigFixture.createComplete(
            root, profileWithNonemptyUnusedSets());
    addScopedStep07V4OutputPolicies(fixture.configFile());
    Path codexHome = Files.createDirectories(root.resolve("codex-home"));
    Path capture = Files.createDirectories(root.resolve("transport-capture"));
    installActualTransport(fixture, capture);
    ObjectNode config = (ObjectNode) JSON.readTree(Files.readString(fixture.configFile()));
    config.with("ontology").putArray("selectedSingleTaskRefs");
    config.with("ontology").putArray("selectedPairTaskRefs");
    Files.write(fixture.configFile(), CODEC.encodeCanonical(config).copyToByteArray());
    Map<String, String> environment = Map.of("P11_CODEX_HOME", codexHome.toString());
    List<String> includedEntries = EntryEvidenceCanonicalStoreContractTest.entryIds(2);

    Invocation start =
        invokeFreshJvm(
            fixture.configFile(),
            environment,
            "start",
            "--target",
            "ontology-catalog",
            "--scope",
            "frontend-registered",
            "--reading-kind",
            "computation",
            "--include-entry",
            includedEntries.get(0),
            "--include-entry",
            includedEntries.get(1),
            "--max-starts",
            "10");
    assertThat(start.exitCode()).as(start.errors()).isZero();
    assertThat(start.output()).contains("lifecycleState=QUEUED");
    String sourceRunId = runId(start);
    Invocation execute =
        invokeFreshJvm(
            fixture.configFile(),
            environment,
            "execute-step",
            "--target",
            "ontology-catalog",
            "--run",
            sourceRunId);
    assertThat(execute.exitCode()).as(execute.errors()).isZero();
    assertThat(execute.output()).contains("lifecycleState=FINISHED");
    assertThat(Files.exists(fixture.providerInvocationMarker())).isTrue();

    AnalysisRunRequest request;
    AnalysisRunOutput output;
    try (RunStoreHandle store = RunStoreBootstrap.open(fixture.runStore())) {
      AnalysisRunId sourceId = AnalysisRunId.parse(sourceRunId);
      request = RunStoreBootstrap.reopenPersistedAnalysisRunRequest(store, sourceId).request();
      output = RunStoreBootstrap.reopenAnalysisRunOutput(store, sourceId).orElseThrow();
    }
    assertThat(request.ontologyInputs().operation()).isEqualTo(OntologyRunInputs.Operation.CATALOG);
    assertThat(request.ontologyInputs().scopeSelection()).isNotNull();
    assertThat(request.ontologyInputs().firstRoundCheckpoint()).isNull();
    assertThat(request.ontologyInputs().selectedTaskRefs()).isNotEmpty();
    assertThat(output.ontologyOutput().kind())
        .isEqualTo(OntologyRunOutput.Kind.ONTOLOGY_SCOPED_CATALOG);
    assertThat(output.ontologyOutput().catalogCheckpoint().address())
        .isInstanceOf(AnalysisStepModuleAddress.class);
    assertThat(
            ((AnalysisStepModuleAddress) output.ontologyOutput().catalogCheckpoint().address())
                .runId())
        .isEqualTo(AnalysisRunId.parse(sourceRunId));
    Path preparedSourceArchive =
        Path.of(config.path("paths").path("preparedSourceArchive").asText());
    return new ConfiguredScopedCatalogSource(
        root,
        fixture,
        capture,
        environment,
        sourceRunId,
        request,
        output,
        preparedSourceArchive);
  }

  private static Path writeSeparatedSealPlan(
      Path root,
      ModulePublicationReference checkpoint,
      String sourceRunId,
      Set<String> selectedTaskRefs)
      throws IOException {
    Path retainedRecipe =
        root.resolve("not-present-retained-recipe.json").toAbsolutePath().normalize();
    Path archiveInventory =
        root.resolve("not-present-archive-inventory.json").toAbsolutePath().normalize();
    ObjectNode plan = JSON.createObjectNode();
    plan.put("schemaVersion", "ontology-refinement-plan-v10");
    plan.put("profile", "SEAL_SEMANTIC_HANDOFF");
    plan.set("currentCheckpoint", OntologyPublicationSupport.metadataNode(checkpoint));
    plan.set("reviewedCheckpoint", OntologyPublicationSupport.metadataNode(checkpoint));
    plan.putObject("retainedRecipe")
        .put("file", retainedRecipe.toString())
        .put("sha256", sha256("declaration-recipe".getBytes(StandardCharsets.UTF_8)));
    plan.putObject("archiveInventory")
        .put("file", archiveInventory.toString())
        .put("sha256", sha256("declaration-archive".getBytes(StandardCharsets.UTF_8)));
    plan.putObject("correspondenceReview")
        .put("runId", sourceRunId.substring("analysis-run:".length()))
        .put("taskKey", selectedTaskRefs.stream().sorted().findFirst().orElseThrow())
        .put("outcomeSha256", sha256("declaration-outcome".getBytes(StandardCharsets.UTF_8)));
    plan.putArray("tasks");
    Path planPath = root.resolve("separated-seal-start-plan-v10.json");
    writeCanonicalBusinessViewFixture(planPath, plan);
    return planPath;
  }

  private static OntologyProfile profileWithNonemptyUnusedSets() {
    return new OntologyProfile(
        new java.util.LinkedHashSet<>(List.of("alpha", "zeta")),
        false,
        new java.util.LinkedHashSet<>(List.of("alpha", "zeta")),
        1,
        20,
        10,
        20,
        2_000_000,
        2_000_000,
        new java.util.LinkedHashSet<>(List.of("alpha", "zeta")));
  }

  private static void assertSavedProfileSetOrderIsDifferentFromTheFrozenWire(
      OntologyConfiguredEntryTest.ConfigFixture fixture,
      String runId,
      ObjectNode config,
      ObjectNode savedRequest,
      ObjectNode frozen)
      throws Exception {
    ObjectNode reencodedRequest =
        new OntologyRuntimeCodec()
            .requestJson(reopenRequest(fixture.configFile(), runId).request());
    assertThat(CODEC.encodeCanonical(reencodedRequest).copyToByteArray())
        .as("the inspected request must be the saved request re-encoded from its typed form")
        .isEqualTo(CODEC.encodeCanonical(savedRequest).copyToByteArray());

    JsonNode configuredProfile = config.path("ontology").path("profile");
    JsonNode frozenProfile = frozen.path("profile");
    JsonNode runtimeProfile = reencodedRequest.path("ontologyInputs").path("profile");
    assertThat(CODEC.encodeCanonical(frozenProfile).copyToByteArray())
        .as("the frozen profile must retain the configured profile bytes")
        .isEqualTo(CODEC.encodeCanonical(configuredProfile).copyToByteArray());

    for (String field :
        List.of("excludedMethodKeys", "excludedPathFragments", "specificMethodPathFragments")) {
      assertThat(frozenProfile.path(field).isArray()).as(field).isTrue();
      assertThat(runtimeProfile.path(field).isArray()).as(field).isTrue();
      assertThat(textValues(frozenProfile.path(field)))
          .as("frozen %s order", field)
          .containsExactly("alpha", "zeta");
      assertThat(textValues(runtimeProfile.path(field)))
          .as("typed runtime %s order", field)
          .containsExactly("zeta", "alpha")
          .containsExactlyInAnyOrder("alpha", "zeta");
    }

    String frozenCanonical =
        new String(CODEC.encodeCanonical(frozenProfile).copyToByteArray(), StandardCharsets.UTF_8);
    String runtimeCanonical =
        new String(CODEC.encodeCanonical(runtimeProfile).copyToByteArray(), StandardCharsets.UTF_8);
    assertThat(runtimeCanonical)
        .as("the guard inputs must differ only by Set-array order before refinement start")
        .isNotEqualTo(frozenCanonical);
  }

  private static void assertProfileDriftRejectedBeforeAnotherProviderRequest(
      Path root,
      ObjectNode refinementConfig,
      Path refinementPlanFile,
      Map<String, String> environment,
      Path capture)
      throws Exception {
    assertProfileDriftRejected(
        root,
        refinementConfig,
        refinementPlanFile,
        environment,
        capture,
        "member",
        profile ->
            profile
                .withArray("excludedMethodKeys")
                .set(0, com.fasterxml.jackson.databind.node.TextNode.valueOf("changed-member")));
    assertProfileDriftRejected(
        root,
        refinementConfig,
        refinementPlanFile,
        environment,
        capture,
        "scalar",
        profile -> profile.put("ratioNumerator", profile.path("ratioNumerator").asInt() + 1));
  }

  private static void assertProfileDriftRejected(
      Path root,
      ObjectNode refinementConfig,
      Path refinementPlanFile,
      Map<String, String> environment,
      Path capture,
      String label,
      java.util.function.Consumer<ObjectNode> mutation)
      throws Exception {
    ObjectNode driftedConfig = refinementConfig.deepCopy();
    mutation.accept(driftedConfig.with("ontology").with("profile"));
    Path driftedConfigFile = root.resolve("repository-run-refinement-config-v5-" + label + ".json");
    Files.write(driftedConfigFile, CODEC.encodeCanonical(driftedConfig).copyToByteArray());

    int providerCallsBefore = requestCount(capture);
    Invocation refusal =
        invokeFreshJvm(
            driftedConfigFile,
            environment,
            "start",
            "--target",
            "ontology-refinement",
            "--refinement-plan",
            refinementPlanFile.toString());
    assertThat(refusal.exitCode())
        .as(
            "changed %s profile must be refused before Provider dispatch: %s",
            label, refusal.errors())
        .isNotZero();
    assertThat(requestCount(capture))
        .as("changed %s profile must not dispatch a Provider request", label)
        .isEqualTo(providerCallsBefore);
  }

  private static ModelJobExecutionConfiguration modelConfiguration(
      Object configuration,
      AnalysisRunId runId,
      org.sourceanalysis.app.analysis.interpretation.ontology.OntologyProfile profile,
      ObjectNode expectedIdentity) {
    try {
      Class<?> configurationType = configuration.getClass();
      Method method =
          configuredRuntimeType()
              .getDeclaredMethod(
                  "modelConfiguration",
                  configurationType,
                  AnalysisRunId.class,
                  org.sourceanalysis.app.analysis.interpretation.ontology.OntologyProfile.class,
                  ObjectNode.class);
      return (ModelJobExecutionConfiguration)
          invokeReflective(method, null, configuration, runId, profile, expectedIdentity);
    } catch (Exception failure) {
      throw new AssertionError(failure);
    }
  }

  private static Object replaceOutputModules(
      Object openedStores, CanonicalModuleArtifactStore outputModules) throws Exception {
    RecordComponent[] components = openedStores.getClass().getRecordComponents();
    Class<?>[] types = new Class<?>[components.length];
    Object[] values = new Object[components.length];
    for (int index = 0; index < components.length; index++) {
      RecordComponent component = components[index];
      types[index] = component.getType();
      values[index] = invokeReflective(component.getAccessor(), openedStores);
      if ("outputModules".equals(component.getName())) values[index] = outputModules;
    }
    Constructor<?> constructor = openedStores.getClass().getDeclaredConstructor(types);
    constructor.setAccessible(true);
    return constructor.newInstance(values);
  }

  private static <T> T component(Object record, String name, Class<T> type) throws Exception {
    return type.cast(invokeReflective(record.getClass().getDeclaredMethod(name), record));
  }

  private static Class<?> configuredRuntimeType() {
    try {
      return Class.forName(CONFIGURED_RUNTIME_CLASS);
    } catch (ClassNotFoundException failure) {
      throw new AssertionError(failure);
    }
  }

  private static Object enumConstant(Class<?> type, String name) {
    @SuppressWarnings({"rawtypes", "unchecked"})
    Object value = Enum.valueOf((Class) type, name);
    return value;
  }

  private static Object invokeReflective(Method method, Object target, Object... arguments)
      throws Exception {
    method.setAccessible(true);
    try {
      return method.invoke(target, arguments);
    } catch (InvocationTargetException failure) {
      Throwable cause = failure.getCause();
      if (cause instanceof Exception exception) throw exception;
      if (cause instanceof Error error) throw error;
      throw new AssertionError(cause);
    }
  }

  private static void assertScopedRefinementPrivateInputHandoff(
      Object configuration,
      Object openedStores,
      ModulePublicationReference checkpoint,
      SelectedSourceBasis sourceBasis,
      OntologyRunInputs.ScopedSelection savedSelection,
      OntologyRefinementInput.Scope scope,
      OntologyRefinementInput.Budget budget)
      throws Exception {
    CanonicalModuleArtifactStore baseModules =
        component(openedStores, "outputModules", CanonicalModuleArtifactStore.class);
    CanonicalAnalysisStepArtifactStore evidenceSteps =
        component(openedStores, "evidenceSteps", CanonicalAnalysisStepArtifactStore.class);
    RunStoreHandle runStore = component(openedStores, "store", RunStoreHandle.class);
    Path journalDirectory =
        (Path)
            invokeReflective(
                configuration.getClass().getDeclaredMethod("journalDirectory"), configuration);
    OntologyCheckpointReader.ScopedProjectionVerifier projectionVerifier =
        org.sourceanalysis.app.adapter.cli.OntologyConfiguredRuntime.scopedProjectionVerifier(
            runStore, journalDirectory);
    OntologyRefinementInput independentlyRead =
        independentlyReadScopedInput(
            baseModules,
            evidenceSteps,
            projectionVerifier,
            checkpoint,
            sourceBasis,
            savedSelection,
            scope,
            budget);
    OntologyRefinementInput publiclyRead =
        new OntologyArtifactReader(
                baseModules,
                evidenceSteps,
                baseModules,
                baseModules,
                null,
                projectionVerifier)
            .openScopedRefinementBase(checkpoint, sourceBasis, scope, budget);
    assertThat(CODEC.encodeCanonical(publiclyRead.toJson()).copyToByteArray())
        .as("independent v4 reader and public opener must produce the same complete input")
        .containsExactly(CODEC.encodeCanonical(independentlyRead.toJson()).copyToByteArray());

    CountingModuleStore countingModules = new CountingModuleStore(baseModules, checkpoint);
    Method handoff;
    try {
      handoff =
          configuredRuntimeType()
              .getDeclaredMethod(
                  "reopenRefinementScopedBase",
                  configuration.getClass(),
                  CanonicalModuleArtifactStore.class,
                  openedStores.getClass(),
                  ModulePublicationReference.class,
                  SelectedSourceBasis.class,
                  OntologyRunInputs.ScopedSelection.class,
                  OntologyRefinementInput.Scope.class,
                  OntologyRefinementInput.Budget.class);
    } catch (NoSuchMethodException missing) {
      throw new AssertionError(
          "API RED: missing private reopenRefinementScopedBase overload with Scope and Budget",
          missing);
    }
    try {
      Method existingConfigurationHelper =
          configuredRuntimeType()
              .getDeclaredMethod(
                  "reopenRefinementScopedBase",
                  configuration.getClass(),
                  CanonicalModuleArtifactStore.class,
                  openedStores.getClass(),
                  ModulePublicationReference.class,
                  SelectedSourceBasis.class,
                  OntologyRunInputs.ScopedSelection.class);
      assertThat(handoff.getReturnType())
          .as("same-start overload must return the existing RefinementScopedBase record")
          .isEqualTo(existingConfigurationHelper.getReturnType());
    } catch (NoSuchMethodException missing) {
      throw new AssertionError(
          "API RED: existing configuration-aware reopenRefinementScopedBase helper is missing",
          missing);
    }
    Object reopened =
        invokeReflective(
            handoff,
            null,
            configuration,
            countingModules,
            openedStores,
            checkpoint,
            sourceBasis,
            savedSelection,
            scope,
            budget);
    assertThat(reopened)
        .as("same-start scoped base handoff must return the existing private record")
        .isNotNull();

    Method inputAccessor;
    try {
      inputAccessor = reopened.getClass().getDeclaredMethod("input");
    } catch (NoSuchMethodException missing) {
      throw new AssertionError(
          "API RED: private RefinementScopedBase must expose the handed-off input accessor",
          missing);
    }
    Object handedOff = invokeReflective(inputAccessor, reopened);
    assertThat(handedOff)
        .as("private scoped base handoff must expose OntologyRefinementInput")
        .isInstanceOf(OntologyRefinementInput.class);
    assertThat(
            CODEC.encodeCanonical(((OntologyRefinementInput) handedOff).toJson()).copyToByteArray())
        .as("private same-start input must retain the complete canonical input")
        .containsExactly(CODEC.encodeCanonical(publiclyRead.toJson()).copyToByteArray());
    assertThat(countingModules.reopenCount())
        .as("private same-start handoff must reopen the v4 checkpoint exactly once")
        .isEqualTo(1);
  }

  private static OntologyRefinementInput independentlyReadScopedInput(
      CanonicalModuleArtifactStore modules,
      CanonicalAnalysisStepArtifactStore evidenceSteps,
      OntologyCheckpointReader.ScopedProjectionVerifier projectionVerifier,
      ModulePublicationReference checkpoint,
      SelectedSourceBasis sourceBasis,
      OntologyRunInputs.ScopedSelection savedSelection,
      OntologyRefinementInput.Scope scope,
      OntologyRefinementInput.Budget budget) {
    OntologyCheckpointReader reader =
        new OntologyCheckpointReader(modules, evidenceSteps, null, projectionVerifier);
    if (savedSelection.readingKind() == OntologyUseKind.COMPUTATION) {
      assertThat(savedSelection.prerequisiteRuns()).isEmpty();
      OntologyScopedComputationCheckpoint verified =
          reader.reopenScopedComputation(checkpoint, sourceBasis);
      assertThat(verified.verifiedScopedSelection().readingKind())
          .isEqualTo(savedSelection.readingKind());
      return OntologyRefinementInput.readScopedCanonical(
          verified.sourceBasis(),
          verified.checkpoint(),
          verified.evidencePublication(),
          verified.controls(),
          verified.verifiedScopedSelection(),
          verified.publishedOutcomes(),
          scope,
          budget);
    }
    OntologyScopedCatalogCheckpoint verified = reader.reopenScopedCatalog(checkpoint, sourceBasis);
    assertThat(verified.verifiedScopedSelection().readingKind())
        .isEqualTo(savedSelection.readingKind());
    assertThat(verified.prerequisiteRuns()).isEqualTo(savedSelection.prerequisiteRuns());
    return OntologyRefinementInput.readScopedCatalog(verified, scope, budget);
  }

  private enum ConfigurationDrift {
    SOURCE_REFERENCE,
    PROFILE,
    STEP05_REFERENCE
  }

  private static final class CountingModuleStore implements CanonicalModuleArtifactStore {
    private final CanonicalModuleArtifactStore delegate;
    private final ModulePublicationReference countedReference;
    private final AtomicInteger reopenCount = new AtomicInteger();

    private CountingModuleStore(
        CanonicalModuleArtifactStore delegate, ModulePublicationReference countedReference) {
      this.delegate = delegate;
      this.countedReference = countedReference;
    }

    @Override
    public InstalledModulePublication install(ModuleInstallRequest request) {
      return delegate.install(request);
    }

    @Override
    public CanonicalArtifactPolicy resolveArtifactPolicy(ArtifactPolicyKey key) {
      return delegate.resolveArtifactPolicy(key);
    }

    @Override
    public ReopenedModulePublication reopen(ModulePublicationReference reference) {
      if (countedReference.equals(reference)) reopenCount.incrementAndGet();
      return delegate.reopen(reference);
    }

    private int reopenCount() {
      return reopenCount.get();
    }
  }

  private static void installActualTransport(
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
            + "for arg in \"$@\"; do printf '%s\\n' \"$arg\" >> \"$capture/exec-$next.args\"; done\n"
            + "[ \"$1\" = \"--no-daemon\" ] && [ \"$2\" = \"--ask-for-approval\" ] && [ \"$3\" = \"never\" ] || exit 41\n"
            + "while [ \"$#\" -gt 0 ] && [ \"$1\" != \"exec\" ]; do shift; done\n"
            + "[ \"$1\" = \"exec\" ] || exit 41\n"
            + "shift\n"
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
            + "printf '%s' started > \"$0.started\"\n"
            + "cat > \"$capture/exec-$next.prompt\"\n"
            + "cp \"$schema\" \"$capture/exec-$next.schema\"\n"
            + "if [ \"${P11_CAPTURE_FAKE_STDERR:-}\" = \"1\" ]; then\n"
            + "  "
            + shellQuote(java)
            + " -cp "
            + shellQuote(classPath)
            + " org.sourceanalysis.app.analysis.interpretation.ontology.ConfiguredCliFakeCodex \"$schema\" \"$output\" \"$capture/exec-$next.prompt\" 2>\"$capture/exec-$next.stderr\" || exit $?\n"
            + "else\n"
            + "  "
            + shellQuote(java)
            + " -cp "
            + shellQuote(classPath)
            + " org.sourceanalysis.app.analysis.interpretation.ontology.ConfiguredCliFakeCodex \"$schema\" \"$output\" \"$capture/exec-$next.prompt\" || exit $?\n"
            + "fi\n"
            + "cp \"$output\" \"$capture/exec-$next.response\"\n"
            + "";
    Files.writeString(fixture.providerExecutable(), script, StandardCharsets.UTF_8);
    if (!fixture.providerExecutable().toFile().setExecutable(true, true)) {
      throw new IOException("configured fake Codex executable could not be enabled");
    }
    ObjectNode config = fixture.config().deepCopy();
    config.with("modelJobs").with("provider").with("auth").put("codexHomeEnv", "P11_CODEX_HOME");
    Files.write(fixture.configFile(), CODEC.encodeCanonical(config).copyToByteArray());
  }

  private static void assertFrontendIdentityDriftRejected(Path root, FrontendDrift drift)
      throws Exception {
    OntologyConfiguredEntryTest.ConfigFixture fixture =
        OntologyConfiguredEntryTest.ConfigFixture.createCompleteFrontend(root);
    assertThat(fixture.preparationState()).isEqualTo("PARTIAL_INDEX");

    FrontendToolchain toolchain = installFrontendToolchain(root);
    Path codexHome = Files.createDirectories(root.resolve("codex-home"));
    Path capture = Files.createDirectories(root.resolve("transport-capture"));
    installActualTransport(fixture, capture);
    Map<String, String> environment =
        Map.of(
            "P11_CODEX_HOME", codexHome.toString(),
            "SOURCE_ANALYSIS_FRONTEND_NODE", toolchain.nodeExecutable().toString(),
            "SOURCE_ANALYSIS_ONTOLOGY_FRONTEND_DEPENDENCIES",
                toolchain.locatorDirectory().toString());

    Invocation start =
        invokeFreshJvm(
            fixture.configFile(),
            environment,
            toolchain.frameworkHome(),
            "start",
            "--target",
            "ontology-single");
    assertThat(start.exitCode()).as(start.errors()).isZero();

    JsonNode frontendUnit = findFrontendUnit(fixture.runStore(), fixture.frontendSourceUnitId());
    assertThat(frontendUnit.path("path").asText()).isEqualTo(fixture.frontendSourcePath());
    assertThat(frontendUnit.path("text").asText()).isEqualTo(fixture.frontendSourceText());
    assertThat(frontendUnit.path("sourceSha256").asText())
        .isEqualTo(fixture.frontendSourceSha256());
    assertThat(fixture.frontendSourceSha256())
        .isEqualTo(sha256(fixture.frontendSourceText().getBytes(StandardCharsets.UTF_8)));
    assertThat(frontendUnit.path("sourceUnitRange").path("startOffsetUtf16").asInt())
        .isEqualTo(fixture.frontendSourceStartOffsetUtf16());
    assertThat(frontendUnit.path("sourceUnitRange").path("lengthUtf16").asInt())
        .isEqualTo(fixture.frontendSourceLengthUtf16());
    assertThat(frontendUnit.path("sourceUnitRange").path("startLine").asInt())
        .isEqualTo(fixture.frontendSourceStartLine());
    assertThat(frontendUnit.path("sourceUnitRange").path("endLine").asInt())
        .isEqualTo(fixture.frontendSourceEndLine());

    ObjectNode frozen = findFrozen(root.resolve("journal"));
    assertFrontendFrozenIdentity(frozen, fixture, toolchain);
    String runId = runId(start);

    switch (drift) {
      case NODE_WRAPPER ->
          Files.writeString(
              toolchain.nodeExecutable(),
              Files.readString(toolchain.nodeExecutable(), StandardCharsets.UTF_8) + "\n",
              StandardCharsets.UTF_8);
      case HELPER_MAIN ->
          Files.writeString(
              toolchain.helperMain(),
              Files.readString(toolchain.helperMain(), StandardCharsets.UTF_8) + "\n",
              StandardCharsets.UTF_8);
      case LOCATOR ->
          Files.writeString(
              toolchain.locatorFile(),
              Files.readString(toolchain.locatorFile(), StandardCharsets.UTF_8) + "\n",
              StandardCharsets.UTF_8);
    }

    Invocation failure =
        invokeFreshJvm(
            fixture.configFile(),
            environment,
            toolchain.frameworkHome(),
            "execute-step",
            "--target",
            "ontology-single",
            "--run",
            runId);
    assertThat(failure.exitCode()).isNotZero();
    assertThat(failure.output()).isBlank();
    assertThat(failure.errors()).doesNotContain("AUTH", "CODEX_HOME", "PROVIDER");
    assertThat(Files.exists(toolchain.nodeInvocationMarker())).isFalse();
    assertThat(Files.exists(fixture.providerInvocationMarker())).isFalse();
    assertThat(Files.exists(capture.resolve("login-status"))).isFalse();
    assertThat(findFrozen(root.resolve("journal"))).isEqualTo(frozen);
  }

  private static void assertFrontendFrozenIdentity(
      ObjectNode frozen,
      OntologyConfiguredEntryTest.ConfigFixture fixture,
      FrontendToolchain toolchain)
      throws IOException {
    JsonNode useExecution = frozen.path("useExecution");
    JsonNode tool = useExecution.path("frontendTool");
    assertThat(tool.path("state").asText()).isEqualTo("PRESENT");
    assertThat(tool.path("declaredNodeExecutable").asText())
        .isEqualTo(toolchain.nodeExecutable().toRealPath().toString());
    assertThat(tool.path("nodeExecutable").asText())
        .isEqualTo(toolchain.nodeExecutable().toRealPath().toString());
    assertThat(tool.path("nodeSha256").asText()).isEqualTo(toolchain.nodeSha256());
    assertThat(tool.path("helperMain").asText())
        .isEqualTo(toolchain.helperMain().toRealPath().toString());
    assertThat(tool.path("helperMainSha256").asText()).isEqualTo(toolchain.helperMainSha256());
    assertThat(tool.path("helperEntry").asText())
        .isEqualTo(toolchain.helperEntry().toRealPath().toString());
    assertThat(tool.path("helperEntrySha256").asText()).isEqualTo(toolchain.helperEntrySha256());
    assertThat(tool.path("packageJsonSha256").asText()).isEqualTo(toolchain.packageJsonSha256());
    assertThat(tool.path("packageLockSha256").asText()).isEqualTo(toolchain.packageLockSha256());

    JsonNode locator = useExecution.path("frontendLocators");
    assertThat(locator.path("state").asText()).isEqualTo("PRESENT");
    assertThat(locator.path("directory").asText())
        .isEqualTo(toolchain.locatorDirectory().toRealPath().toString());
    assertThat(locator.path("schemaVersion").asText())
        .isEqualTo("ontology-frontend-dependencies-v1");
    assertThat(locator.path("entries")).isEmpty();
    assertThat(locator.path("fileSha256").asText()).isEqualTo(toolchain.locatorSha256());
    assertThat(locator.path("canonicalSha256").asText())
        .isEqualTo(toolchain.locatorCanonicalSha256());
    assertThat(fixture.frontendSourceSha256()).isNotBlank();
  }

  private static FrontendToolchain installFrontendToolchain(Path root) throws Exception {
    Path frameworkHome = Files.createDirectories(root.resolve("framework-home")).toRealPath();
    Path repositoryHelper = Path.of("tools", "frontend-syntax-helper");
    Path helperDirectory = Files.createDirectories(frameworkHome.resolve(repositoryHelper));
    Path helperSourceDirectory = repositoryHelper.resolve("src");
    Path helperEntry = Files.createDirectories(helperDirectory.resolve("src")).resolve("main.cjs");
    Path helperMain = helperDirectory.resolve("main.cjs");
    Path packageJson = helperDirectory.resolve("package.json");
    Path packageLock = helperDirectory.resolve("package-lock.json");
    Files.copy(repositoryHelper.resolve("main.cjs"), helperMain);
    Files.copy(helperSourceDirectory.resolve("main.cjs"), helperEntry);
    Files.copy(repositoryHelper.resolve("package.json"), packageJson);
    Files.copy(repositoryHelper.resolve("package-lock.json"), packageLock);

    Path nodeExecutable = root.resolve("node-wrapper");
    Path nodeInvocationMarker = root.resolve("node-wrapper.started");
    Files.writeString(
        nodeExecutable,
        "#!/bin/sh\nprintf '%s' started > "
            + shellQuote(nodeInvocationMarker.toString())
            + "\nexit 72\n",
        StandardCharsets.UTF_8);
    if (!nodeExecutable.toFile().setExecutable(true, false)) {
      throw new IOException("frontend Node wrapper could not be enabled");
    }

    Path locatorDirectory = Files.createDirectories(root.resolve("frontend-locator")).toRealPath();
    Path locatorFile = locatorDirectory.resolve("frontend-dependencies.json");
    ObjectNode locator = JSON.createObjectNode();
    locator.put("schemaVersion", "ontology-frontend-dependencies-v1").putArray("dependencies");
    byte[] locatorBytes = CODEC.encodeCanonical(locator).copyToByteArray();
    Files.write(locatorFile, locatorBytes);
    return new FrontendToolchain(
        frameworkHome,
        nodeExecutable.toRealPath(),
        nodeInvocationMarker,
        helperMain.toRealPath(),
        helperEntry.toRealPath(),
        packageJson.toRealPath(),
        packageLock.toRealPath(),
        locatorDirectory,
        locatorFile.toRealPath(),
        sha256(Files.readAllBytes(nodeExecutable)),
        sha256(Files.readAllBytes(helperMain)),
        sha256(Files.readAllBytes(helperEntry)),
        sha256(Files.readAllBytes(packageJson)),
        sha256(Files.readAllBytes(packageLock)),
        sha256(locatorBytes),
        sha256(CODEC.encodeCanonical(locator).copyToByteArray()));
  }

  private static Path resolveWorkingNodeExecutable() throws IOException {
    String pathValue = System.getenv("PATH");
    if (pathValue == null || pathValue.isBlank()) {
      throw new AssertionError("test process PATH is empty; a working Node executable is required");
    }
    for (String entry :
        pathValue.split(java.util.regex.Pattern.quote(java.io.File.pathSeparator))) {
      if (entry.isBlank()) continue;
      Path directory = Path.of(entry).toAbsolutePath().normalize();
      for (String executableName : List.of("node", "node.exe")) {
        Path candidate = directory.resolve(executableName);
        if (Files.isRegularFile(candidate) && Files.isExecutable(candidate)) {
          return candidate.toRealPath();
        }
      }
    }
    throw new AssertionError("no working Node executable found on test process PATH: " + pathValue);
  }

  private static JsonNode findFrontendUnit(Path runStore, String sourceUnitId) throws IOException {
    try (Stream<Path> paths = Files.walk(runStore)) {
      return paths
          .filter(Files::isRegularFile)
          .map(OntologyUseConfiguredRuntimeTest::readJson)
          .filter(value -> value != null)
          .flatMap(
              value ->
                  StreamSupport.stream(value.path("frontend").path("units").spliterator(), false))
          .filter(value -> sourceUnitId.equals(value.path("sourceUnitId").asText()))
          .findFirst()
          .orElseThrow();
    }
  }

  private static String shellQuote(String value) {
    return "'" + value.replace("'", "'\"'\"'") + "'";
  }

  private enum FrontendDrift {
    NODE_WRAPPER,
    HELPER_MAIN,
    LOCATOR
  }

  private record FrontendToolchain(
      Path frameworkHome,
      Path nodeExecutable,
      Path nodeInvocationMarker,
      Path helperMain,
      Path helperEntry,
      Path packageJson,
      Path packageLock,
      Path locatorDirectory,
      Path locatorFile,
      String nodeSha256,
      String helperMainSha256,
      String helperEntrySha256,
      String packageJsonSha256,
      String packageLockSha256,
      String locatorSha256,
      String locatorCanonicalSha256) {}

  private static String runId(Invocation invocation) {
    return invocation
        .output()
        .lines()
        .filter(line -> line.startsWith("runId="))
        .findFirst()
        .orElseThrow()
        .substring("runId=".length());
  }

  private static ObjectNode findSchema(Path root, String schemaVersion) throws IOException {
    List<ObjectNode> matches = schemaDocuments(root, schemaVersion);
    assertThat(matches).as("schema " + schemaVersion + " under " + root).hasSize(1);
    return matches.get(0);
  }

  private static List<ObjectNode> schemaDocuments(Path root, String schemaVersion)
      throws IOException {
    if (!Files.exists(root)) return List.of();
    try (Stream<Path> paths = Files.walk(root)) {
      return paths
          .filter(Files::isRegularFile)
          .map(OntologyUseConfiguredRuntimeTest::readJson)
          .filter(value -> value != null)
          .filter(value -> schemaVersion.equals(value.path("schemaVersion").asText()))
          .toList();
    }
  }

  private static Set<String> fieldNames(JsonNode value) {
    Set<String> fields = new java.util.TreeSet<>();
    value.fieldNames().forEachRemaining(fields::add);
    return fields;
  }

  private static List<String> textValues(JsonNode array) {
    if (!array.isArray()) return List.of();
    List<String> values = new ArrayList<>();
    for (JsonNode value : array) values.add(value.asText());
    return List.copyOf(values);
  }

  private static JsonNode requiredValue(JsonNode root, String fieldName) {
    JsonNode value = root.findValue(fieldName);
    assertThat(value).as("structured input field " + fieldName).isNotNull();
    return value;
  }

  private static JsonNode structuredInput(String prompt) throws IOException {
    String inputMarker = "结构化输入：\n";
    String schemaMarker = "\n\n只返回与提供 JSON Schema";
    int start = prompt.indexOf(inputMarker);
    int end = prompt.lastIndexOf(schemaMarker);
    assertThat(start).isGreaterThanOrEqualTo(0);
    assertThat(end).isGreaterThan(start);
    return JSON.readTree(prompt.substring(start + inputMarker.length(), end));
  }

  private static Map<String, JsonNode> payloadDocuments(ReopenedModulePublication reopened)
      throws IOException {
    Map<String, JsonNode> documents = new java.util.TreeMap<>();
    for (VerifiedCanonicalPayload payload : reopened.payloads()) {
      if (!payload.descriptor().fileName().endsWith(".json")) continue;
      documents.put(
          payload.descriptor().fileName(),
          JSON.readTree(payload.canonicalUtf8().copyToByteArray()));
    }
    return Map.copyOf(documents);
  }

  private static List<JsonNode> jsonlRecords(ReopenedModulePublication reopened, String fileName)
      throws IOException {
    VerifiedCanonicalPayload payload =
        reopened.payloads().stream()
            .filter(value -> fileName.equals(value.descriptor().fileName()))
            .findFirst()
            .orElseThrow();
    List<JsonNode> records = new ArrayList<>();
    for (String line :
        new String(payload.canonicalUtf8().copyToByteArray(), StandardCharsets.UTF_8)
            .lines()
            .toList()) {
      if (!line.isBlank()) records.add(JSON.readTree(line));
    }
    return List.copyOf(records);
  }

  private static ObjectNode findFrozen(Path journal) throws IOException {
    try (Stream<Path> paths = Files.walk(journal)) {
      return paths
          .filter(Files::isRegularFile)
          .map(OntologyUseConfiguredRuntimeTest::readJson)
          .filter(value -> value != null)
          .filter(
              value -> "model-job-execution-config-v8".equals(value.path("schemaVersion").asText()))
          .findFirst()
          .orElseThrow();
    }
  }

  private static Object configuredConfiguration(Path configFile) throws Exception {
    Class<?> configuration = Class.forName(configuredRuntimeType().getName() + "$Configuration");
    return invokeReflective(configuration.getDeclaredMethod("load", Path.class), null, configFile);
  }

  private static AssertionError diagnoseCopiedPolicyStartFailure(
      String stage, Path configFile, List<String> options, Invocation cliStart) {
    String context =
        stage
            + " CLI start failed with exit code "
            + cliStart.exitCode()
            + ": "
            + cliStart.errors();
    try {
      Class<?> runtime = configuredRuntimeType();
      Class<?> configurationType = Class.forName(runtime.getName() + "$Configuration");
      Object configuration =
          invokeReflective(
              configurationType.getDeclaredMethod("load", Path.class), null, configFile);
      Object stores = configuredStores(configuration);
      try (AutoCloseable ignored = (AutoCloseable) stores) {
        Class<?> argumentsType = Class.forName(runtime.getName() + "$Arguments");
        Object arguments =
            invokeReflective(
                argumentsType.getDeclaredMethod("parse", String.class, List.class),
                null,
                "start",
                options);
        Method prepareScoped =
            runtime.getDeclaredMethod(
                "prepareScoped", configurationType, stores.getClass(), argumentsType);
        Object prepared;
        try {
          prepared = invokeReflective(prepareScoped, null, configuration, stores, arguments);
        } catch (Throwable cause) {
          return diagnosticAssertion(
              context + "; private prepareScoped(Configuration, OpenedStores, Arguments) failed",
              cause);
        }

        Path nativeGoalPath = optionPath(options, "--native-correction-goal");
        if (nativeGoalPath == null) {
          return new AssertionError(
              context + "; private prepareScoped returned normally, before the CLI failure");
        }
        try {
          JsonNode goalJson = JSON.readTree(Files.readAllBytes(nativeGoalPath));
          if (!(goalJson instanceof ObjectNode goalObject)) {
            throw new IllegalArgumentException("native correction goal must be a JSON object");
          }
          var goal =
              org.sourceanalysis.app.analysis.knowledge.OntologyNativeReferenceRecordCorrectionGoal
                  .parse(goalObject);
          Method attachNativeGoal =
              runtime.getDeclaredMethod(
                  "attachNativeGoal",
                  configurationType,
                  stores.getClass(),
                  prepared.getClass(),
                  goal.getClass());
          invokeReflective(attachNativeGoal, null, configuration, stores, prepared, goal);
        } catch (Throwable cause) {
          return diagnosticAssertion(
              context + "; private attachNativeGoal after prepareScoped failed", cause);
        }
        return new AssertionError(
            context + "; private prepareScoped and attachNativeGoal returned normally");
      }
    } catch (Throwable diagnosticFailure) {
      return diagnosticAssertion(
          context + "; private preparation diagnostic failed", diagnosticFailure);
    }
  }

  private static AssertionError diagnoseNativePlanV8StartFailure(
      Path configFile, Path planFile, Invocation cliStart) {
    String context =
        "native plan-v8 refinement start failed with exit code "
            + cliStart.exitCode()
            + ": "
            + cliStart.errors();
    try {
      Class<?> runtime = configuredRuntimeType();
      Class<?> configurationType = Class.forName(runtime.getName() + "$Configuration");
      Object configuration =
          invokeReflective(
              configurationType.getDeclaredMethod("load", Path.class), null, configFile);
      Object stores = configuredStores(configuration);
      try (AutoCloseable ignored = (AutoCloseable) stores) {
        Class<?> planType = Class.forName(runtime.getName() + "$RefinementPlan");
        Object plan =
            invokeReflective(planType.getDeclaredMethod("load", Path.class), null, planFile);
        Method prepare =
            runtime.getDeclaredMethod(
                "prepareScopedRefinement", configurationType, stores.getClass(), planType);
        try {
          invokeReflective(prepare, null, configuration, stores, plan);
        } catch (Throwable cause) {
          return diagnosticAssertion(
              context
                  + "; private prepareScopedRefinement(Configuration, OpenedStores, RefinementPlan) failed",
              cause);
        }
        return new AssertionError(
            context + "; private prepareScopedRefinement returned normally before the CLI failure");
      }
    } catch (Throwable diagnosticFailure) {
      return diagnosticAssertion(
          context + "; private plan-v8 preparation diagnostic failed", diagnosticFailure);
    }
  }

  private static AssertionError diagnosticAssertion(String message, Throwable cause) {
    AssertionError diagnostic = new AssertionError(message);
    diagnostic.initCause(cause);
    return diagnostic;
  }

  private static Path optionPath(List<String> options, String optionName) {
    for (int index = 0; index + 1 < options.size(); index += 2) {
      if (optionName.equals(options.get(index))) return Path.of(options.get(index + 1));
    }
    return null;
  }

  private static Object configuredStores(Object configuration) throws Exception {
    Class<?> stores =
        Class.forName(
            configuration.getClass().getName().replace("$Configuration", "$OpenedStores"));
    return invokeReflective(
        stores.getDeclaredMethod("open", configuration.getClass()), null, configuration);
  }

  private static CanonicalModuleArtifactStore configuredFrozenModulesForArtifact(
      String methodName, Object configuration, Object openedStores, AnalysisRunId runId)
      throws Exception {
    Method method =
        configuredRuntimeType()
            .getDeclaredMethod(
                methodName, configuration.getClass(), openedStores.getClass(), AnalysisRunId.class);
    return (CanonicalModuleArtifactStore)
        invokeReflective(method, null, configuration, openedStores, runId);
  }

  private static PersistedOntologyRunExecutor configuredExecutor(
      Object configuration,
      Object openedStores,
      AnalysisRunRequest savedRequest,
      OntologyRunInputs inputs)
      throws Exception {
    return configuredExecutor(configuration, openedStores, savedRequest, inputs, "SINGLE");
  }

  private static PersistedOntologyRunExecutor configuredExecutor(
      Object configuration,
      Object openedStores,
      AnalysisRunRequest savedRequest,
      OntologyRunInputs inputs,
      String targetName)
      throws Exception {
    Class<?> runtime = configuredRuntimeType();
    Class<?> target = Class.forName(runtime.getName() + "$Target");
    Method preflight =
        runtime.getDeclaredMethod(
            "preflightExecutor",
            configuration.getClass(),
            openedStores.getClass(),
            target,
            ModulePublicationReference.class,
            AnalysisRunRequest.class,
            OntologyRunInputs.class,
            Path.class);
    return (PersistedOntologyRunExecutor)
        invokeReflective(
            preflight,
            null,
            configuration,
            openedStores,
            enumConstant(target, targetName),
            null,
            savedRequest,
            inputs,
            null);
  }

  private static PersistedAnalysisRunRequest reopenRequest(Path configFile, String runId)
      throws Exception {
    Class<?> configurationType = Class.forName(CONFIGURED_RUNTIME_CLASS + "$Configuration");
    Object configuration =
        invokeReflective(configurationType.getDeclaredMethod("load", Path.class), null, configFile);
    Class<?> openedStoresType = Class.forName(CONFIGURED_RUNTIME_CLASS + "$OpenedStores");
    Object openedStores =
        invokeReflective(
            openedStoresType.getDeclaredMethod("open", configurationType), null, configuration);
    try (AutoCloseable stores = (AutoCloseable) openedStores) {
      RunStoreHandle store = component(openedStores, "store", RunStoreHandle.class);
      return RunStoreBootstrap.reopenPersistedAnalysisRunRequest(store, AnalysisRunId.parse(runId));
    }
  }

  private static ObjectNode frozenFor(Path journal, AnalysisRunRequest request) throws IOException {
    String digest = request.ontologyInputs().modelExecutionConfigurationRef().sha256().value();
    Path path = journal.resolve("ontology-configurations").resolve(digest + ".json");
    assertThat(Files.isRegularFile(path)).as("saved frozen configuration " + digest).isTrue();
    return readJson(path);
  }

  private static ScopedBudget scopedBudget(
      Path journal, String runId, AnalysisRunRequest request, ObjectNode frozen) {
    JsonNode budget = frozen.path("orchestration").path("budget");
    List<String> entryIds =
        textValues(frozen.path("orchestration").path("scope").path("receipt").path("entryIds"))
            .stream()
            .sorted()
            .toList();
    String sourceBasisSha256 =
        sha256(
            CODEC
                .encodeCanonical(
                    org.sourceanalysis.app.runtime.OntologyRuntimeCodec.encodeSelectedSourceBasis(
                        request.selectedSourceBasis()))
                .copyToByteArray());
    ReadingBudgetBinding binding =
        new PrivateModelJobResultStore(journal, AnalysisRunId.parse(runId), "ontology-single-entry")
            .bindOntologyReadingBudget(
                sourceBasisSha256,
                entryIds,
                budget.path("maxStarts").asInt(),
                budget.path("cohortMaxConcurrency").asInt());
    assertThat(budget.path("maxStarts").asInt()).isEqualTo(8);
    assertThat(budget.path("maxConcurrency").asInt()).isEqualTo(6);
    assertThat(budget.path("sourceBasisSha256").asText()).isEqualTo(sourceBasisSha256);
    assertThat(budget.path("cohortId").asText()).isEqualTo(binding.cohortId());
    assertThat(textValues(budget.path("completeGeneratedEntryIds")))
        .containsExactlyElementsOf(entryIds);
    assertThat(budget.path("cohortMaxConcurrency").asInt()).isEqualTo(8);
    return new ScopedBudget(binding, sourceBasisSha256, entryIds);
  }

  private static void seedTerminalStarts(
      PrivateModelJobResultStore store, ReadingBudgetBinding binding, int count) {
    for (int index = 1; index <= count; index++) {
      String key = String.format("%064x", index);
      store.reserveOntologyReadingStart(binding, key, key);
      store.observeOntologyReadingStart(binding, key);
      store.finishOntologyReadingStart(binding, key, true);
    }
  }

  private static void assertBudgetSnapshot(
      PrivateModelJobResultStore store,
      ReadingBudgetBinding binding,
      int reservedStarts,
      int observedStarts,
      int inFlight) {
    ObjectNode snapshot = store.ontologyReadingBudget(binding);
    assertThat(snapshot.path("reservedStarts").asInt()).isEqualTo(reservedStarts);
    assertThat(snapshot.path("observedStarts").asInt()).isEqualTo(observedStarts);
    assertThat(snapshot.path("inFlight").asInt()).isEqualTo(inFlight);
  }

  private static int requestCount(Path capture) throws IOException {
    Path sequence = capture.resolve("sequence");
    return Files.exists(sequence)
        ? Integer.parseInt(Files.readString(sequence, StandardCharsets.UTF_8).trim())
        : 0;
  }

  private static String collectReferenceFakeStderrDiagnostic(
      Path capture, int firstRequestIndex, int lastRequestIndex) throws IOException {
    List<String> diagnostics = new ArrayList<>();
    for (int index = firstRequestIndex; index <= lastRequestIndex; index++) {
      Path stderr = capture.resolve("exec-" + index + ".stderr");
      diagnostics.add("exec-" + index + "=" + firstFakeStderrException(stderr));
    }
    return String.join("; ", diagnostics);
  }

  private static String firstFakeStderrException(Path stderr) throws IOException {
    if (!Files.isRegularFile(stderr)) return "<absent>";
    try (BufferedReader reader = Files.newBufferedReader(stderr, StandardCharsets.UTF_8)) {
      String line;
      int linesRead = 0;
      while ((line = reader.readLine()) != null && linesRead++ < 256) {
        String candidate = line.trim();
        if (candidate.startsWith("Exception in thread \"")) {
          int prefixEnd = candidate.indexOf("\" ", "Exception in thread \"".length());
          if (prefixEnd >= 0) candidate = candidate.substring(prefixEnd + 2).trim();
        } else if (candidate.startsWith("Caused by: ")) {
          candidate = candidate.substring("Caused by: ".length()).trim();
        }
        int messageStart = candidate.indexOf(':');
        String exceptionClass =
            messageStart >= 0 ? candidate.substring(0, messageStart).trim() : candidate;
        if (!isThrowableClass(exceptionClass)) continue;
        String message =
            messageStart >= 0 ? safeFakeStderrMessage(candidate.substring(messageStart + 1)) : "";
        return message.isEmpty() ? exceptionClass : exceptionClass + ": " + message;
      }
    }
    return "<absent>";
  }

  private static boolean isThrowableClass(String value) {
    return value.endsWith("Exception") || value.endsWith("Error") || value.endsWith("Throwable");
  }

  private static String safeFakeStderrMessage(String value) {
    String normalized = value.replaceAll("\\s+", " ").trim();
    if (normalized.isEmpty()) return "";
    String lower = normalized.toLowerCase(java.util.Locale.ROOT);
    if (normalized.indexOf('/') >= 0
        || normalized.indexOf('\\') >= 0
        || normalized.indexOf('{') >= 0
        || normalized.indexOf('}') >= 0
        || lower.contains("prompt")
        || lower.contains("output")
        || lower.contains("source")
        || lower.contains("customer")
        || lower.contains("raw")) {
      return "<redacted>";
    }
    return normalized.length() <= 180 ? normalized : normalized.substring(0, 177) + "...";
  }

  private static OntologyUseExecutionContext contextWithoutReadingBudget(
      OntologyUseExecutionContext context) throws Exception {
    assertThat(context).isNotNull();
    Object binding =
        invokeReflective(
            OntologyUseExecutionContext.class.getDeclaredMethod("scopedBinding"), context);
    assertThat(binding).isNotNull();
    RecordComponent[] components = binding.getClass().getRecordComponents();
    Class<?>[] types = new Class<?>[components.length];
    Object[] values = new Object[components.length];
    boolean removed = false;
    for (int index = 0; index < components.length; index++) {
      RecordComponent component = components[index];
      types[index] = component.getType();
      values[index] = invokeReflective(component.getAccessor(), binding);
      if (component.getName().toLowerCase().contains("budget")
          || component.getType().getName().contains("ReadingBudget")) {
        values[index] = null;
        removed = true;
      }
    }
    if (!removed) return context;
    Constructor<?> bindingConstructor = binding.getClass().getDeclaredConstructor(types);
    bindingConstructor.setAccessible(true);
    Object strippedBinding = bindingConstructor.newInstance(values);
    return new OntologyUseExecutionContext(
        contextPart(context, "corpus", OntologyEvidenceCorpus.class),
        contextPart(context, "materials", OntologyUseMaterials.class),
        contextPart(context, "manifest", UseTaskManifest.class),
        contextPart(context, "expandedSelection", List.class),
        contextPart(context, "frontendToolIdentity", ObjectNode.class),
        context.providerExecutionIdentity(),
        contextPart(context, "firstRoundExecutionIdentity", ObjectNode.class),
        contextPart(context, "firstUseCheckpoint", OntologyUseCheckpoint.class),
        (OntologyUseExecutionContext.ScopedBinding) strippedBinding);
  }

  private static OntologyUseExecutionContext.ScopedReadingBudgetProof scopedReadingBudgetProof(
      OntologyUseExecutionContext context) throws Exception {
    Object binding =
        invokeReflective(
            OntologyUseExecutionContext.class.getDeclaredMethod("scopedBinding"), context);
    assertThat(binding).isNotNull();
    Object proof =
        invokeReflective(binding.getClass().getDeclaredMethod("readingBudgetProof"), binding);
    return (OntologyUseExecutionContext.ScopedReadingBudgetProof) proof;
  }

  private static OntologyUseExecutionContext contextWithReadingBudgetProof(
      OntologyUseExecutionContext context,
      OntologyUseExecutionContext.ScopedReadingBudgetProof proof)
      throws Exception {
    Object binding =
        invokeReflective(
            OntologyUseExecutionContext.class.getDeclaredMethod("scopedBinding"), context);
    assertThat(binding).isNotNull();
    RecordComponent[] components = binding.getClass().getRecordComponents();
    Class<?>[] types = new Class<?>[components.length];
    Object[] values = new Object[components.length];
    boolean replaced = false;
    for (int index = 0; index < components.length; index++) {
      RecordComponent component = components[index];
      types[index] = component.getType();
      values[index] = invokeReflective(component.getAccessor(), binding);
      if (component.getType() == OntologyUseExecutionContext.ScopedReadingBudgetProof.class) {
        values[index] = proof;
        replaced = true;
      }
    }
    assertThat(replaced).isTrue();
    Constructor<?> bindingConstructor = binding.getClass().getDeclaredConstructor(types);
    bindingConstructor.setAccessible(true);
    Object replacedBinding = bindingConstructor.newInstance(values);
    return new OntologyUseExecutionContext(
        contextPart(context, "corpus", OntologyEvidenceCorpus.class),
        contextPart(context, "materials", OntologyUseMaterials.class),
        contextPart(context, "manifest", UseTaskManifest.class),
        contextPart(context, "expandedSelection", List.class),
        contextPart(context, "frontendToolIdentity", ObjectNode.class),
        context.providerExecutionIdentity(),
        contextPart(context, "firstRoundExecutionIdentity", ObjectNode.class),
        contextPart(context, "firstUseCheckpoint", OntologyUseCheckpoint.class),
        (OntologyUseExecutionContext.ScopedBinding) replacedBinding);
  }

  private static LocalRepositoryAnalysisAgent directAgent(
      Object openedStores,
      PersistedOntologyRunExecutor configured,
      OntologyUseExecutionContext context,
      AtomicInteger corpusLoads,
      AtomicInteger configurationCalls)
      throws Exception {
    PersistedOntologyRunExecutor direct =
        new PersistedOntologyRunExecutor(
            component(openedStores, "store", RunStoreHandle.class),
            ignored -> {
              corpusLoads.incrementAndGet();
              throw new AssertionError("scoped budget denial must precede corpus loading");
            },
            component(openedStores, "outputModules", CanonicalModuleArtifactStore.class),
            component(openedStores, "evidenceSteps", CanonicalAnalysisStepArtifactStore.class),
            ignored -> {
              configurationCalls.incrementAndGet();
              throw new AssertionError("scoped budget denial must precede configuration creation");
            },
            field(configured, "explicitOutputControls", ArtifactControls.class),
            context);
    return new LocalRepositoryAnalysisAgent(
        component(openedStores, "store", RunStoreHandle.class),
        RepositoryAnalysisRunCoordinator.configured(direct::execute));
  }

  private static <T> T contextPart(OntologyUseExecutionContext context, String name, Class<T> type)
      throws Exception {
    return type.cast(
        invokeReflective(OntologyUseExecutionContext.class.getDeclaredMethod(name), context));
  }

  private static <T> T field(Object target, String name, Class<T> type) throws Exception {
    var field = target.getClass().getDeclaredField(name);
    field.setAccessible(true);
    return type.cast(field.get(target));
  }

  private record ScopedBudget(
      ReadingBudgetBinding binding, String sourceBasisSha256, List<String> entryIds) {}

  private static ObjectNode readJson(Path path) {
    try {
      JsonNode value = JSON.readTree(Files.readAllBytes(path));
      return value instanceof ObjectNode object ? object : null;
    } catch (IOException | RuntimeException ignored) {
      return null;
    }
  }

  private static JsonNode commandResult(Invocation invocation) throws IOException {
    assertThat(invocation.output()).isNotBlank();
    JsonNode result = JSON.readTree(invocation.output());
    assertThat(result.isObject()).isTrue();
    return result;
  }

  private static Invocation invoke(Path config, String operation, String... options) {
    StringWriter output = new StringWriter();
    StringWriter errors = new StringWriter();
    java.util.ArrayList<String> arguments = new java.util.ArrayList<>();
    arguments.add("--config");
    arguments.add(config.toString());
    arguments.add(operation);
    arguments.addAll(java.util.List.of(options));
    int exitCode =
        org.sourceanalysis.app.adapter.cli.SourceAnalysisCli.executeConfigured(
            arguments.toArray(String[]::new), new PrintWriter(output), new PrintWriter(errors));
    return new Invocation(exitCode, output.toString(), errors.toString());
  }

  private static Invocation invokeFreshJvm(Path config, String operation, String... options)
      throws Exception {
    return invokeFreshJvm(config, Map.of(), operation, options);
  }

  private static Invocation invokeFreshJvm(
      Path config, Map<String, String> environment, String operation, String... options)
      throws Exception {
    return invokeFreshJvm(
        config, environment, DEFAULT_FRESH_JVM_TIMEOUT_SECONDS, operation, options);
  }

  private static Invocation invokeFreshJvmWithTimeout(
      Path config, Map<String, String> environment, String operation, String... options)
      throws Exception {
    return invokeFreshJvm(
        config, environment, SCOPED_CATALOG_FRESH_JVM_TIMEOUT_SECONDS, operation, options);
  }

  private static Invocation invokeFreshJvmWithTimeout(
      Path config,
      Map<String, String> environment,
      Path frameworkHome,
      String operation,
      String... options)
      throws Exception {
    return invokeFreshJvm(
        config,
        environment,
        frameworkHome,
        SCOPED_CATALOG_FRESH_JVM_TIMEOUT_SECONDS,
        operation,
        options);
  }

  private static Invocation invokeScopedCatalogFreshJvm(
      Path config,
      Map<String, String> environment,
      Path frameworkHome,
      String operation,
      String... options)
      throws Exception {
    return frameworkHome == null
        ? invokeFreshJvmWithTimeout(config, environment, operation, options)
        : invokeFreshJvmWithTimeout(config, environment, frameworkHome, operation, options);
  }

  private static Invocation invokeFreshJvm(
      Path config,
      Map<String, String> environment,
      long timeoutSeconds,
      String operation,
      String... options)
      throws Exception {
    String configuredHome = System.getProperty("sourceanalysis.framework.home");
    Path frameworkHome =
        configuredHome == null || configuredHome.isBlank()
            ? Path.of(".").toRealPath()
            : Path.of(configuredHome).toRealPath();
    return invokeFreshJvm(config, environment, frameworkHome, timeoutSeconds, operation, options);
  }

  private static Invocation invokeFreshJvm(
      Path config,
      Map<String, String> environment,
      Path frameworkHome,
      String operation,
      String... options)
      throws Exception {
    return invokeFreshJvm(
        config, environment, frameworkHome, DEFAULT_FRESH_JVM_TIMEOUT_SECONDS, operation, options);
  }

  private static Invocation invokeFreshJvm(
      Path config,
      Map<String, String> environment,
      Path frameworkHome,
      long timeoutSeconds,
      String operation,
      String... options)
      throws Exception {
    if (timeoutSeconds <= 0) {
      throw new IllegalArgumentException("timeoutSeconds must be positive");
    }
    List<String> command = new ArrayList<>();
    command.add(Path.of(System.getProperty("java.home"), "bin", "java").toString());
    command.add("-Dsourceanalysis.framework.home=" + frameworkHome.toRealPath());
    command.add("-cp");
    command.add(System.getProperty("java.class.path"));
    command.add("org.sourceanalysis.app.adapter.cli.SourceAnalysisCli");
    command.add("--config");
    command.add(config.toString());
    command.add(operation);
    command.addAll(List.of(options));

    Path outputFile = Files.createTempFile("ontology-configured-cli-output-", ".txt");
    Path errorFile = Files.createTempFile("ontology-configured-cli-errors-", ".txt");
    Process process = null;
    try {
      ProcessBuilder processBuilder =
          new ProcessBuilder(command)
              .redirectOutput(outputFile.toFile())
              .redirectError(errorFile.toFile());
      processBuilder.environment().putAll(environment);
      process = processBuilder.start();
      ObjectNode observation = JSON.createObjectNode().put("host", java.net.InetAddress.getLocalHost().getHostName())
          .put("pid", process.pid()).put("processStartInstant", process.info().startInstant().orElseThrow().toString());
      command.forEach(observation.putArray("arguments")::add);
      if ("true".equals(environment.get("P11_TEST_TERMINATE_AFTER_ENTRY"))
          && "execute-step".equals(operation) && List.of(options).contains("ontology-catalog")) {
        List<String> arguments = List.of(options);
        String run = arguments.get(arguments.indexOf("--run") + 1);
        ObjectNode configuration = (ObjectNode) JSON.readTree(Files.readAllBytes(config));
        Path phase = Path.of(configuration.path("paths").path("journalDirectory").asText())
            .resolve("model-jobs").resolve(run.substring("analysis-run:".length())).resolve("ontology-run-observation");
        boolean entered = false;
        long deadline = System.nanoTime() + java.util.concurrent.TimeUnit.SECONDS.toNanos(30);
        while (process.isAlive() && System.nanoTime() < deadline && !entered) {
          if (Files.isDirectory(phase)) try (var files = Files.walk(phase)) {
            for (Path file : files.filter(value -> value.getFileName().toString().equals("reviewed-result.json")).toList())
              if ("EXECUTION_ENTERED".equals(JSON.readTree(Files.readAllBytes(file)).path("event").asText())) entered = true;
          }
          if (!entered) Thread.sleep(5);
        }
        assertThat(entered).as("only kill this test-owned child after its actual Runtime entry observation").isTrue();
        List<ProcessHandle> children = process.descendants().toList();
        process.destroyForcibly();
        for (ProcessHandle child : children) child.destroyForcibly();
      }
      if (!process.waitFor(timeoutSeconds, java.util.concurrent.TimeUnit.SECONDS)) {
        String output = boundedProcessOutput(outputFile);
        String errors = boundedProcessOutput(errorFile);
        throw new AssertionError(
            "Fresh JVM timed out after "
                + timeoutSeconds
                + " seconds for operation="
                + operation
                + " options="
                + List.of(options)
                + "\nstdout:\n"
                + output
                + "\nstderr:\n"
                + errors);
      }
      observation.put("exitCode", process.exitValue()).put("observedAt", java.time.Instant.now().toString());
      return new Invocation(
          process.exitValue(), Files.readString(outputFile, StandardCharsets.UTF_8),
          Files.readString(errorFile, StandardCharsets.UTF_8), observation);
    } finally {
      terminateAndReap(process);
      Files.deleteIfExists(outputFile);
      Files.deleteIfExists(errorFile);
    }
  }

  private static String boundedProcessOutput(Path file) {
    try {
      String value = Files.readString(file, StandardCharsets.UTF_8);
      if (value.length() <= FRESH_JVM_TIMEOUT_DIAGNOSTIC_LIMIT) {
        return value;
      }
      int halfLimit = FRESH_JVM_TIMEOUT_DIAGNOSTIC_LIMIT / 2;
      return value.substring(0, halfLimit)
          + "\n...[output truncated]...\n"
          + value.substring(value.length() - halfLimit);
    } catch (IOException exception) {
      return "<unable to read " + file + ": " + exception + ">";
    }
  }

  private static void terminateAndReap(Process process) {
    if (process == null) {
      return;
    }
    if (process.isAlive()) {
      process.destroy();
    }
    reap(process);
  }

  private static void reap(Process process) {
    try {
      if (!process.waitFor(
          FRESH_JVM_CLEANUP_TIMEOUT_SECONDS, java.util.concurrent.TimeUnit.SECONDS)) {
        process.destroyForcibly();
        process.waitFor(FRESH_JVM_CLEANUP_TIMEOUT_SECONDS, java.util.concurrent.TimeUnit.SECONDS);
      }
    } catch (InterruptedException exception) {
      if (process.isAlive()) {
        process.destroyForcibly();
      }
      Thread.currentThread().interrupt();
    }
  }

  private static Invocation invokeFreshReaderProbe(Path config, String runId, String... options)
      throws Exception {
    List<String> command = new ArrayList<>();
    command.add(Path.of(System.getProperty("java.home"), "bin", "java").toString());
    command.add("-cp");
    command.add(System.getProperty("java.class.path"));
    command.add(OntologyScopedLocalFreshReaderProbe.class.getName());
    command.add(config.toString());
    command.add(runId);
    command.addAll(List.of(options));

    Path outputFile = Files.createTempFile("ontology-fresh-reader-output-", ".txt");
    Path errorFile = Files.createTempFile("ontology-fresh-reader-errors-", ".txt");
    try {
      Process process =
          new ProcessBuilder(command)
              .redirectOutput(outputFile.toFile())
              .redirectError(errorFile.toFile())
              .start();
      assertThat(process.waitFor(20, java.util.concurrent.TimeUnit.SECONDS)).isTrue();
      return new Invocation(
          process.exitValue(),
          Files.readString(outputFile, StandardCharsets.UTF_8),
          Files.readString(errorFile, StandardCharsets.UTF_8));
    } finally {
      Files.deleteIfExists(outputFile);
      Files.deleteIfExists(errorFile);
    }
  }

  private static Invocation invokeFreshCatalogReaderProbe(
      Path config,
      String runId,
      String taskRef,
      String sourceMapSha256,
      String preparationReceiptSha256, int... expectedOutcomeCount)
      throws Exception {
    List<String> command = new ArrayList<>();
    command.add(Path.of(System.getProperty("java.home"), "bin", "java").toString());
    command.add("-cp");
    command.add(System.getProperty("java.class.path"));
    command.add(OntologyScopedCatalogFreshReaderProbe.class.getName());
    command.add(config.toString());
    command.add(runId);
    command.add(taskRef);
    command.add(sourceMapSha256);
    command.add(preparationReceiptSha256);
    if (expectedOutcomeCount.length == 1) command.add(Integer.toString(expectedOutcomeCount[0]));

    Path outputFile = Files.createTempFile("ontology-fresh-catalog-reader-output-", ".txt");
    Path errorFile = Files.createTempFile("ontology-fresh-catalog-reader-errors-", ".txt");
    Process process = null;
    try {
      process =
          new ProcessBuilder(command)
              .redirectOutput(outputFile.toFile())
              .redirectError(errorFile.toFile())
              .start();
      if (!process.waitFor(
          SCOPED_CATALOG_FRESH_JVM_TIMEOUT_SECONDS, java.util.concurrent.TimeUnit.SECONDS)) {
        String output = boundedProcessOutput(outputFile);
        String errors = boundedProcessOutput(errorFile);
        throw new AssertionError(
            "Fresh catalog Reader timed out after "
                + SCOPED_CATALOG_FRESH_JVM_TIMEOUT_SECONDS
                + " seconds\nstdout:\n"
                + output
                + "\nstderr:\n"
                + errors);
      }
      return new Invocation(
          process.exitValue(),
          Files.readString(outputFile, StandardCharsets.UTF_8),
          Files.readString(errorFile, StandardCharsets.UTF_8));
    } finally {
      terminateAndReap(process);
      Files.deleteIfExists(outputFile);
      Files.deleteIfExists(errorFile);
    }
  }

  private static void assertFreshReaderStderrAllowed(String stderr) {
    assertThat(stderr.isBlank() || FRESH_READER_SLF4J_WARNING.equals(stderr))
        .as("fresh Reader stderr must be blank or the exact SLF4J warning")
        .isTrue();
  }

  private static void assertEmptyBusinessViewV5RunsThroughV13(
      Path root,
      Path configFile,
      Map<String, String> environment,
      Path capture,
      ModulePublicationReference parent,
      SelectedSourceBasis basis,
      List<String> scopeTaskRefs)
      throws Exception {
    addScopedV4OutputPolicies(
        configFile,
        new ScopedV4Policy(
            "REPOSITORY_KNOWLEDGE_ONTOLOGY_CATALOG",
            "ontology-refinement-catalog-v3",
            "repository-knowledge-ontology-catalog",
            "application/json",
            "STANDALONE_JSON"),
        new ScopedV4Policy(
            "REPOSITORY_KNOWLEDGE_ONTOLOGY_COVERAGE",
            "ontology-refinement-coverage-v3",
            "repository-knowledge-ontology-coverage",
            "application/json",
            "STANDALONE_JSON"),
        new ScopedV4Policy(
            "REPOSITORY_KNOWLEDGE_ONTOLOGY_REFINEMENT",
            "ontology-refinement-log-v3",
            "repository-knowledge-ontology-refinement",
            "application/x-ndjson",
            "CANONICAL_JSONL",
            "METADATA_ONLY"),
        new ScopedV4Policy(
            "REPOSITORY_KNOWLEDGE_ONTOLOGY_SOURCE_MAP",
            "ontology-refinement-source-map-v3",
            "repository-knowledge-ontology-source-map",
            "application/x-ndjson",
            "CANONICAL_JSONL",
            "METADATA_ONLY"),
        new ScopedV4Policy(
            "REPOSITORY_KNOWLEDGE_ONTOLOGY_ADMISSION",
            "ontology-refinement-admission-v3",
            "repository-knowledge-ontology-admission",
            "application/json",
            "STANDALONE_JSON"));

    Path moduleRoot = Path.of("").toAbsolutePath().normalize();
    Path workspace =
        Files.createDirectories(
            moduleRoot
                .resolve(".workspace/business-view-production-migration-20261028")
                .resolve("scoped-runtime-" + java.util.UUID.randomUUID()));
    try {
      List<String> sortedTaskRefs = scopeTaskRefs.stream().sorted().toList();
      String scopeFingerprint =
          sha256(CODEC.encodeCanonical(JSON.valueToTree(sortedTaskRefs)).copyToByteArray());
      Path recipe =
          writeFiniteReviewRecipeForScopedParent(
              workspace, parent, basis, sortedTaskRefs, scopeFingerprint);
      String recipeSha256 = sha256(Files.readAllBytes(recipe));
      ObjectNode plan = JSON.createObjectNode();
      plan.put("schemaVersion", "ontology-refinement-plan-v5");
      plan.put("planId", "scoped-business-view-v13-empty");
      plan.set("baseCatalogCheckpoint", OntologyPublicationSupport.metadataNode(parent));
      ObjectNode scope = plan.putObject("scope");
      scope.put("fingerprint", scopeFingerprint);
      scope.set("taskRefs", JSON.valueToTree(sortedTaskRefs));
      plan.putObject("budget").put("maxStarts", 1).put("maxConcurrency", 1);
      plan.putNull("privateImport");
      plan.putNull("historicalReplay");
      plan.putNull("reviewedSupplement");
      plan.putNull("recordCorrectionPolicy");
      plan.putObject("businessViewRecipe")
          .put("path", recipe.toAbsolutePath().normalize().toString())
          .put("sha256", recipeSha256);
      plan.putArray("tasks");
      Path planPath = root.resolve("scoped-business-view-v13-empty-v5.json");
      writeCanonicalBusinessViewFixture(planPath, plan);

      int providerCalls = requestCount(capture);
      ObjectNode wrongDigestPlan = plan.deepCopy();
      wrongDigestPlan.put("planId", "scoped-business-view-v13-wrong-recipe-digest");
      ((ObjectNode) wrongDigestPlan.path("businessViewRecipe")).put("sha256", "0".repeat(64));
      Path wrongDigestPlanPath = root.resolve("scoped-business-view-wrong-recipe-digest-v5.json");
      writeCanonicalBusinessViewFixture(wrongDigestPlanPath, wrongDigestPlan);
      Invocation wrongDigestStart =
          invokeFreshJvm(
              configFile,
              environment,
              "start",
              "--target",
              "ontology-refinement",
              "--refinement-plan",
              wrongDigestPlanPath.toString());
      assertThat(wrongDigestStart.exitCode()).as(wrongDigestStart.errors()).isNotZero();
      assertThat(requestCount(capture)).isEqualTo(providerCalls);

      JsonNode loadedRecipe = JSON.readTree(Files.readAllBytes(recipe));
      if (!(loadedRecipe instanceof ObjectNode)) {
        throw new AssertionError("expected an object in the business-view fixture");
      }
      ObjectNode wrongBasisRecipe = ((ObjectNode) loadedRecipe).deepCopy();
      wrongBasisRecipe.set("sourceBasis", JSON.createObjectNode());
      Path wrongBasisRecipePath = workspace.resolve("wrong-source-basis-recipe.json");
      writeCanonicalBusinessViewFixture(wrongBasisRecipePath, wrongBasisRecipe);
      ObjectNode wrongBasisPlan = plan.deepCopy();
      wrongBasisPlan.put("planId", "scoped-business-view-v13-wrong-source-basis");
      wrongBasisPlan
          .with("businessViewRecipe")
          .put("path", wrongBasisRecipePath.toAbsolutePath().normalize().toString())
          .put("sha256", sha256(Files.readAllBytes(wrongBasisRecipePath)));
      Path wrongBasisPlanPath = root.resolve("scoped-business-view-wrong-source-basis-v5.json");
      writeCanonicalBusinessViewFixture(wrongBasisPlanPath, wrongBasisPlan);
      Invocation wrongBasisStart =
          invokeFreshJvm(
              configFile,
              environment,
              "start",
              "--target",
              "ontology-refinement",
              "--refinement-plan",
              wrongBasisPlanPath.toString());
      assertThat(wrongBasisStart.exitCode()).as(wrongBasisStart.errors()).isNotZero();
      assertThat(requestCount(capture)).isEqualTo(providerCalls);

      Invocation start =
          invokeFreshJvm(
              configFile,
              environment,
              "start",
              "--target",
              "ontology-refinement",
              "--refinement-plan",
              planPath.toString());
      assertThat(start.exitCode()).as(start.errors()).isZero();
      assertThat(start.output()).contains("lifecycleState=QUEUED");
      String runId = runId(start);
      assertThat(requestCount(capture)).isEqualTo(providerCalls);

      ObjectNode frozenV13 =
          schemaDocuments(root.resolve("journal"), "model-job-execution-config-v13").stream()
              .filter(value -> value.path("refinementExecution").isObject())
              .findFirst()
              .orElseThrow(() -> new AssertionError("missing private business-view v13 config"));
      JsonNode execution = frozenV13.path("refinementExecution");
      assertThat(execution.path("plan")).isEqualTo(plan);
      assertThat(execution.path("planSha256").asText())
          .isEqualTo(sha256(CODEC.encodeCanonical(plan).copyToByteArray()));
      assertThat(execution.path("businessViewRecipeSha256").asText()).isEqualTo(recipeSha256);
      assertThat(execution.path("plan").path("tasks")).isEmpty();
      assertThat(frozenV13.path("sourceBasis"))
          .isEqualTo(OntologyRuntimeCodec.encodeSelectedSourceBasis(basis));
      assertThat(frozenV13.path("upstreamRefs").path("baseCatalogCheckpoint"))
          .isEqualTo(moduleReferenceJson(parent));

      Invocation execute =
          invokeFreshJvm(
              configFile,
              environment,
              "execute-step",
              "--target",
              "ontology-refinement",
              "--run",
              runId,
              "--refinement-plan",
              planPath.toString());
      assertThat(execute.exitCode()).as(execute.errors()).isZero();
      assertThat(execute.output()).contains("lifecycleState=FINISHED");
      assertThat(requestCount(capture))
          .as("an empty v5 business-view plan must not start Provider work")
          .isEqualTo(providerCalls);

      Invocation catalogArtifact =
          invokeFreshJvm(
              configFile,
              environment,
              "artifact",
              "--run",
              runId,
              "--key",
              "ONTOLOGY_CATALOG",
              "--max-bytes",
              "16000000");
      assertThat(catalogArtifact.exitCode()).as(catalogArtifact.errors()).isZero();
      JsonNode catalog = JSON.readTree(catalogArtifact.output());
      assertThat(catalog.path("schemaVersion").asText())
          .isEqualTo("ontology-refinement-catalog-v3");
      assertThat(catalog.path("derivedView").path("schemaVersion").asText())
          .isEqualTo("ontology-derived-view-v1");
      assertThat(
              catalog
                  .path("derivedView")
                  .at("/effectiveCatalog/data/normalizedRecords/metrics/0/meaning")
                  .isNull())
          .isTrue();

      Invocation coverageArtifact =
          invokeFreshJvm(
              configFile,
              environment,
              "artifact",
              "--run",
              runId,
              "--key",
              "ONTOLOGY_COVERAGE",
              "--max-bytes",
              "16000000");
      assertThat(coverageArtifact.exitCode()).as(coverageArtifact.errors()).isZero();
      assertThat(JSON.readTree(coverageArtifact.output()).path("schemaVersion").asText())
          .isEqualTo("ontology-refinement-coverage-v3");
      assertThat(requestCount(capture)).isEqualTo(providerCalls);
    } finally {
      deleteBusinessViewWorkspace(workspace);
    }
  }

  private static Path writeFiniteReviewRecipeForScopedParent(
      Path workspace,
      ModulePublicationReference parent,
      SelectedSourceBasis basis,
      List<String> scopeTaskRefs,
      String scopeFingerprint)
      throws IOException {
    String pointer = "/data/normalizedRecords/metrics/0";
    String taskRef = scopeTaskRefs.get(0);
    ObjectNode metric = JSON.createObjectNode();
    metric.put("key", "business-view-v13-sample-metric");
    metric.put("kind", "metrics");
    metric.put("businessName", "Sample service metric");
    metric.put("meaning", "This count is divided without a defined boundary.");
    ObjectNode formula = metric.putObject("formula");
    formula.put("expression", "count service entries");
    formula.putArray("operands").add("service entries");
    metric.put("candidateState", "CANDIDATE");
    metric.put("adoptionState", "NOT_ADOPTED");
    metric.put("formalState", "NOT_FORMALLY_ADMITTED");
    metric.put("sourceReviewState", "SOURCE_REVIEWED");
    ObjectNode original = JSON.createObjectNode();
    original.putObject("data").putObject("normalizedRecords").putArray("metrics").add(metric);
    Path originalPath = workspace.resolve("v13-original-answer.json");
    writeCanonicalBusinessViewFixture(originalPath, original);
    String originalSha256 = sha256(Files.readAllBytes(originalPath));

    ObjectNode review = JSON.createObjectNode();
    ObjectNode decision = review.putArray("quarantines").addObject();
    decision.put("kind", "SUBTRACTION_EXPLANATION_HAS_DIVISION_BOUNDARY");
    decision.put("authority", "APPROVED_NAMED_CONFLICT_ISOLATION_NOT_FORMULA_ACCEPTANCE");
    decision.put("rawPointer", pointer + "/meaning");
    decision.put("before", metric.path("meaning").asText());
    decision.set("formula", formula.deepCopy());
    Path reviewPath = workspace.resolve("v13-saved-review.json");
    writeCanonicalBusinessViewFixture(reviewPath, review);
    String reviewSha256 = sha256(Files.readAllBytes(reviewPath));

    ObjectNode reviewedPlan = JSON.createObjectNode();
    reviewedPlan.put("schemaVersion", "ontology-reviewed-view-plan-v1");
    ObjectNode operation = reviewedPlan.putArray("operations").addObject();
    operation.put("kind", "QUARANTINE_MEANING");
    operation.put("authority", "FINITE_SOURCE_REVIEW");
    ObjectNode target = operation.putObject("target");
    target.put("taskRef", taskRef);
    target.put("category", "metrics");
    target.put("recordPointer", pointer);
    target.put("responseFingerprint", originalSha256);
    target.put("projectionPointer", pointer);
    operation.put("beforeSha256", canonicalBusinessViewSha256(metric.path("meaning")));
    ObjectNode reviewRef =
        businessViewFileReference(workspace, reviewPath, reviewSha256, "/quarantines/0");
    operation.set("review", reviewRef.deepCopy());
    ObjectNode evidence = operation.putArray("evidence").addObject();
    evidence.put("kind", "ORIGINAL_RECORD_FIELD");
    evidence.set(
        "record",
        businessViewFileReference(workspace, originalPath, originalSha256, pointer + "/formula"));
    evidence.put("valueSha256", canonicalBusinessViewSha256(formula));
    operation.putNull("definitionRef");
    Path reviewPlanPath = workspace.resolve("v13-reviewed-plan.json");
    writeCanonicalBusinessViewFixture(reviewPlanPath, reviewedPlan);

    ObjectNode effectiveCatalog = JSON.createObjectNode();
    effectiveCatalog.set("data", original.path("data").deepCopy());
    ObjectNode priorView = JSON.createObjectNode();
    priorView.put("schemaVersion", "ontology-business-view-baseline-v1");
    priorView.set("effectiveCatalog", effectiveCatalog.deepCopy());
    Path priorViewPath = workspace.resolve("v13-prior-view.json");
    writeCanonicalBusinessViewFixture(priorViewPath, priorView);
    ObjectNode priorPayload = JSON.createObjectNode();
    priorPayload.set("effectiveCatalog", effectiveCatalog.deepCopy());
    Path priorPayloadPath = workspace.resolve("v13-prior-payload.json");
    writeCanonicalBusinessViewFixture(priorPayloadPath, priorPayload);

    ObjectNode recipe = JSON.createObjectNode();
    recipe.put("schemaVersion", "ontology-business-view-import-recipe-v1");
    recipe.set("sourceBasis", OntologyPublicationSupport.metadataNode(basis));
    recipe.set("parentCheckpoint", OntologyPublicationSupport.metadataNode(parent));
    ObjectNode scope = recipe.putObject("scope");
    scope.put("fingerprint", scopeFingerprint);
    scope.set("taskRefs", JSON.valueToTree(scopeTaskRefs));
    recipe.set(
        "priorView",
        businessViewFileReference(
            workspace, priorViewPath, sha256(Files.readAllBytes(priorViewPath)), null));
    recipe.set(
        "priorPayload",
        businessViewFileReference(
            workspace, priorPayloadPath, sha256(Files.readAllBytes(priorPayloadPath)), null));
    recipe.set(
        "reviewedViewPlan",
        businessViewFileReference(
            workspace, reviewPlanPath, sha256(Files.readAllBytes(reviewPlanPath)), null));
    ObjectNode entry = recipe.putArray("recordEvidence").addObject();
    entry.put("sourceKind", "FINITE_SOURCE_REVIEW");
    entry.put("kind", "metrics");
    entry.put("id", "business-view-v13-sample-metric");
    entry.put("taskRef", taskRef);
    entry.put("recordPointer", pointer);
    entry.put("responseFingerprint", originalSha256);
    entry.put("projectionPointer", pointer);
    entry.set(
        "originalRecord",
        businessViewFileReference(workspace, originalPath, originalSha256, pointer));
    entry.set("reviewRecord", reviewRef);
    entry.putArray("witnesses");
    Path recipePath = workspace.resolve("v13-business-view-recipe.json");
    writeCanonicalBusinessViewFixture(recipePath, recipe);
    return recipePath;
  }

  private static ObjectNode businessViewFileReference(
      Path workspace, Path path, String sha256, String pointer) {
    Path moduleRoot = Path.of("").toAbsolutePath().normalize();
    Path normalizedWorkspace = workspace.toAbsolutePath().normalize();
    Path normalizedPath = path.toAbsolutePath().normalize();
    if (!normalizedPath.startsWith(normalizedWorkspace)) {
      throw new IllegalArgumentException("business-view fixture reference escapes its workspace");
    }
    ObjectNode reference = JSON.createObjectNode();
    reference.put("path", moduleRoot.relativize(normalizedPath).toString().replace('\\', '/'));
    reference.put("sha256", sha256);
    if (pointer != null) reference.put("pointer", pointer);
    return reference;
  }

  private static String canonicalBusinessViewSha256(JsonNode value) {
    return sha256(CODEC.encodeCanonical(value).copyToByteArray());
  }

  private static void writeCanonicalBusinessViewFixture(Path path, ObjectNode value)
      throws IOException {
    Files.createDirectories(path.getParent());
    Files.write(path, CODEC.encodeCanonical(value).copyToByteArray());
  }

  private static void deleteBusinessViewWorkspace(Path workspace) throws IOException {
    if (!Files.exists(workspace)) return;
    try (Stream<Path> paths = Files.walk(workspace)) {
      for (Path path : paths.sorted(Comparator.reverseOrder()).toList()) Files.deleteIfExists(path);
    }
  }

  private static void assertNativeAdoptionOutputPoliciesResolve(Path configFile)
      throws IOException {
    ObjectNode config = (ObjectNode) JSON.readTree(Files.readAllBytes(configFile));
    Path registryPath =
        Path.of(config.path("policies").path("output").asText()).toRealPath();
    CanonicalArtifactPolicyRegistry registry =
        CanonicalArtifactPolicyRegistry.load(
            ImmutableBytes.copyOf(Files.readAllBytes(registryPath)), CODEC);
    assertThat(registry.resolve(new ArtifactPolicyKey(
            "REPOSITORY_KNOWLEDGE_ONTOLOGY_CATALOG",
            "ontology-native-relation-adoption-catalog-v1")).artifactIdPrefix())
        .isEqualTo("ontology-native-adoption-catalog");
    assertThat(registry.resolve(new ArtifactPolicyKey(
            "REPOSITORY_KNOWLEDGE_ONTOLOGY_COVERAGE",
            "ontology-native-relation-adoption-coverage-v1")).artifactIdPrefix())
        .isEqualTo("ontology-native-adoption-coverage");
    assertThat(registry.resolve(new ArtifactPolicyKey(
            "REPOSITORY_KNOWLEDGE_ONTOLOGY_REFINEMENT",
            "ontology-native-relation-adoption-log-v1")).artifactIdPrefix())
        .isEqualTo("ontology-native-adoption-log");
    assertThat(registry.resolve(new ArtifactPolicyKey(
            "REPOSITORY_KNOWLEDGE_ONTOLOGY_SOURCE_MAP",
            "ontology-native-relation-adoption-source-map-v1")).artifactIdPrefix())
        .isEqualTo("ontology-native-adoption-source-map");
    assertThat(registry.resolve(new ArtifactPolicyKey(
            "REPOSITORY_KNOWLEDGE_ONTOLOGY_ADMISSION",
            "ontology-native-relation-adoption-admission-v1")).artifactIdPrefix())
        .isEqualTo("ontology-native-adoption-admission");
  }

  private static String sha256(byte[] value) {
    try {
      return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(value));
    } catch (NoSuchAlgorithmException impossible) {
      throw new AssertionError(impossible);
    }
  }

  private static ObjectNode moduleReferenceJson(ModulePublicationReference reference) {
    assertThat(reference.address()).isInstanceOf(AnalysisStepModuleAddress.class);
    AnalysisStepModuleAddress address = (AnalysisStepModuleAddress) reference.address();
    ObjectNode value = JSON.createObjectNode();
    ObjectNode addressValue = value.putObject("address");
    addressValue.put("runId", address.runId().value());
    addressValue.put("analysisStepKey", address.analysisStepKey().wireValue());
    addressValue.put("moduleNumber", address.moduleNumber());
    addressValue.put("moduleKey", address.moduleKey());
    value.put("moduleArtifactRoot", reference.moduleArtifactRoot().value());
    value.put("moduleReceiptId", reference.moduleReceiptId().value());
    value.put("moduleReceiptSha256", reference.moduleReceiptSha256().value());
    return value;
  }

  private static byte[] classpathResourceBytes(String relativePath) throws IOException {
    String path = "/prompts/evidence-ontology/" + relativePath;
    try (java.io.InputStream stream =
        OntologyUseConfiguredRuntimeTest.class.getResourceAsStream(path)) {
      if (stream == null) throw new IOException("missing classpath resource " + path);
      return stream.readAllBytes();
    }
  }

  static void addScopedStep06V4OutputPolicies(Path configFile) throws IOException {
    addScopedV4OutputPolicies(
        configFile,
        new ScopedV4Policy(
            "FLOW_INTERPRETATION_ONTOLOGY_TASK_MANIFEST",
            "ontology-use-task-manifest-v2",
            "flow-interpretation-ontology-task-manifest",
            "application/json",
            "STANDALONE_JSON"),
        new ScopedV4Policy(
            "FLOW_INTERPRETATION_ONTOLOGY_SINGLE_RESULTS",
            "ontology-use-round-result-v2",
            "flow-interpretation-ontology-single-results",
            "application/x-ndjson",
            "CANONICAL_JSONL"),
        new ScopedV4Policy(
            "FLOW_INTERPRETATION_ONTOLOGY_COVERAGE",
            "ontology-use-coverage-v2",
            "flow-interpretation-ontology-coverage",
            "application/json",
            "STANDALONE_JSON"));
  }

  private static void addScopedStep07V4OutputPolicies(Path configFile) throws IOException {
    addScopedV4OutputPolicies(
        configFile,
        new ScopedV4Policy(
            "REPOSITORY_KNOWLEDGE_ONTOLOGY_CATALOG",
            "ontology-use-catalog-v2",
            "repository-knowledge-ontology-catalog",
            "application/json",
            "STANDALONE_JSON"),
        new ScopedV4Policy(
            "REPOSITORY_KNOWLEDGE_ONTOLOGY_PAIR_RESULTS",
            "ontology-use-round-result-v2",
            "repository-knowledge-ontology-pair-results",
            "application/x-ndjson",
            "CANONICAL_JSONL"),
        new ScopedV4Policy(
            "REPOSITORY_KNOWLEDGE_ONTOLOGY_COVERAGE",
            "ontology-use-coverage-v2",
            "repository-knowledge-ontology-coverage",
            "application/json",
            "STANDALONE_JSON"),
        new ScopedV4Policy(
            "REPOSITORY_KNOWLEDGE_ONTOLOGY_SOURCE_MAP",
            "ontology-use-source-map-v2",
            "repository-knowledge-ontology-source-map",
            "application/x-ndjson",
            "CANONICAL_JSONL"),
        new ScopedV4Policy(
            "REPOSITORY_KNOWLEDGE_ONTOLOGY_ADMISSION",
            "ontology-use-admission-v2",
            "repository-knowledge-ontology-admission",
            "application/json",
            "STANDALONE_JSON"));
  }

  private static void addScopedV4OutputPolicies(Path configFile, ScopedV4Policy... additions)
      throws IOException {
    ObjectNode config = (ObjectNode) JSON.readTree(Files.readString(configFile));
    Path outputPolicy = Path.of(config.path("policies").path("output").asText());
    ImmutableBytes existing = ImmutableBytes.copyOf(Files.readAllBytes(outputPolicy));
    ObjectNode registry = (ObjectNode) CODEC.parseCanonical(existing);
    ObjectNode unsigned = registry.deepCopy();
    unsigned.remove("artifactPolicyRegistryId");
    ArrayNode policies = (ArrayNode) unsigned.withArray("policies");

    Set<String> keys = new HashSet<>();
    for (JsonNode policy : policies) {
      String key =
          policy.path("artifactType").asText() + "\u0000" + policy.path("schemaVersion").asText();
      if (!keys.add(key)) {
        throw new AssertionError("duplicate artifact policy key: " + key);
      }
    }
    for (ScopedV4Policy addition : additions) {
      addScopedStep06V4Policy(
          policies,
          keys,
          addition.artifactType(),
          addition.schemaVersion(),
          addition.prefix(),
          addition.mediaType(),
          addition.envelopeKind(),
          addition.publicContentExposure());
    }

    List<JsonNode> sorted = new ArrayList<>();
    policies.forEach(sorted::add);
    sorted.sort(
        Comparator.comparing((JsonNode value) -> value.path("artifactType").asText())
            .thenComparing(value -> value.path("schemaVersion").asText()));
    policies.removeAll();
    sorted.forEach(policies::add);

    ImmutableBytes unsignedBytes = CODEC.encodeCanonical(unsigned);
    ObjectNode canonicalRegistry = unsigned.deepCopy();
    canonicalRegistry.put(
        "artifactPolicyRegistryId",
        "artifact-policy-registry:"
            + OntologyT10CanonicalStoreContractTest.digest(
                OntologyT10CanonicalStoreContractTest.concat(
                    OntologyT10CanonicalStoreContractTest.frame(
                        "canonical-artifact-policy-registry-id-v2"),
                    OntologyT10CanonicalStoreContractTest.frame(unsignedBytes.copyToByteArray()))));
    Files.write(outputPolicy, CODEC.encodeCanonical(canonicalRegistry).copyToByteArray());
  }

  private static void addScopedStep06V4Policy(
      ArrayNode policies,
      Set<String> keys,
      String artifactType,
      String schemaVersion,
      String prefix,
      String mediaType,
      String envelopeKind) {
    addScopedStep06V4Policy(
        policies,
        keys,
        artifactType,
        schemaVersion,
        prefix,
        mediaType,
        envelopeKind,
        "PATH_FREE_COMPLETE_UTF8");
  }

  private static void addScopedStep06V4Policy(
      ArrayNode policies,
      Set<String> keys,
      String artifactType,
      String schemaVersion,
      String prefix,
      String mediaType,
      String envelopeKind,
      String publicContentExposure) {
    String key = artifactType + "\u0000" + schemaVersion;
    if (!keys.add(key)) {
      throw new AssertionError("duplicate artifact policy key: " + key);
    }
    policies
        .addObject()
        .put("artifactType", artifactType)
        .put("schemaVersion", schemaVersion)
        .put("artifactIdPrefix", prefix)
        .put("mediaType", mediaType)
        .put("envelopeKind", envelopeKind)
        .put("emptyJsonlAllowed", false)
        .put("publicContentExposure", publicContentExposure);
  }

  private record ScopedV4Policy(
      String artifactType,
      String schemaVersion,
      String prefix,
      String mediaType,
      String envelopeKind,
      String publicContentExposure) {
    private ScopedV4Policy(
        String artifactType,
        String schemaVersion,
        String prefix,
        String mediaType,
        String envelopeKind) {
      this(artifactType, schemaVersion, prefix, mediaType, envelopeKind, "PATH_FREE_COMPLETE_UTF8");
    }
  }

  private record ConfiguredScopedCatalogSource(
      Path root,
      OntologyConfiguredEntryTest.ConfigFixture fixture,
      Path capture,
      Map<String, String> environment,
      String runId,
      AnalysisRunRequest request,
      AnalysisRunOutput output,
      Path preparedSourceArchive) {}

  private record Invocation(int exitCode, String output, String errors, ObjectNode ownerObservation) {
    private Invocation(int exitCode, String output, String errors) { this(exitCode, output, errors, null); }
  }
}
