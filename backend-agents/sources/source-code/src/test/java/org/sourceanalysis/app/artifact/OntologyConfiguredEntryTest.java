package org.sourceanalysis.app.artifact;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.sourceanalysis.app.adapter.cli.SourceAnalysisCli;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyEvidenceCorpus;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyMaterialInput;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyProfile;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyReadingProjector;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyTaskManifest;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyTaskPlanner;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUseMaterials;
import org.sourceanalysis.app.analysis.interpretation.ontology.UseTaskManifest;
import org.sourceanalysis.app.analysis.material.publish.EntryEvidenceContract;
import org.sourceanalysis.app.runtime.AnalysisRunRequest;
import org.sourceanalysis.app.runtime.OntologyRunInputs;
import org.sourceanalysis.app.runtime.OntologyRuntimeCodec;

/**
 * RED contracts for repository-run-config-v5 ontology entry execution.
 *
 * <p>The fixture installs a memory-backed frozen R0 and an entry-evidence publication. Configured
 * start must reopen both without a Provider; mutation must fail before authentication.
 */
class OntologyConfiguredEntryTest {

  private static final ObjectMapper JSON = new ObjectMapper();
  private static final CanonicalJsonCodec CODEC = new CanonicalJsonCodec();
  private static final OntologyProfile PROFILE =
      new OntologyProfile(Set.of(), false, Set.of(), 1, 20, 10, 20, 2_000_000, 2_000_000);

  @TempDir Path temporaryDirectory;

  @org.junit.jupiter.api.BeforeEach
  void usePhysicalTemporaryDirectory() throws IOException {
    temporaryDirectory = temporaryDirectory.toRealPath();
  }

  @Test
  void validStartQueuesFromTheRealEntryPublicationAndPersistsV7RequestAndPrivateConfigV8()
      throws Exception {
    ConfigFixture fixture = ConfigFixture.create(temporaryDirectory.resolve("valid-start"));
    Invocation start = invoke(fixture.configFile(), "start", "--target", "ontology-single");

    assertThat(start.exitCode()).isZero();
    String runId = queuedRunId(start.output());
    assertThat(AnalysisRunId.parse(runId).value()).isEqualTo(runId);

    ObjectNode request =
        documents(fixture.runStore()).stream()
            .filter(value -> "analysis-run-request-v7".equals(value.path("schemaVersion").asText()))
            .findFirst()
            .orElseThrow();
    assertThat(request.path("ontologyInputs").path("manifestFingerprint").asText())
        .isEqualTo(fixture.manifestFingerprint());
    assertThat(request.path("ontologyInputs").path("selectedTaskRefs"))
        .extracting(JsonNode::asText)
        .containsExactlyInAnyOrderElementsOf(fixture.singleTaskRefs());
    assertThat(request.path("ontologyInputs").path("evidenceInput").path("step05Reference"))
        .isEqualTo(fixture.requestInputs().path("evidenceInput").path("step05Reference"));
    assertThat(CODEC.encodeCanonical(request.path("ontologyInputs").path("profile")))
        .isEqualTo(CODEC.encodeCanonical(fixture.requestInputs().path("profile")));

    ObjectNode privateConfiguration =
        documents(fixture.configFile().getParent().resolve("journal")).stream()
            .filter(
                value ->
                    "model-job-execution-config-v8".equals(value.path("schemaVersion").asText()))
            .findFirst()
            .orElseThrow();
    JsonNode configurationRef =
        request.path("ontologyInputs").path("modelExecutionConfigurationRef");
    assertThat(configurationRef.path("artifactId").asText()).isNotBlank();
    assertThat(configurationRef.path("sha256").asText()).matches("[0-9a-f]{64}");
    assertThat(sha256(CODEC.encodeCanonical(privateConfiguration).copyToByteArray()))
        .isEqualTo(configurationRef.path("sha256").asText());
    assertThat(configurationRef.path("artifactId").asText())
        .endsWith(configurationRef.path("sha256").asText());

    JsonNode useExecution = privateConfiguration.path("useExecution");
    assertThat(useExecution.isObject()).isTrue();
    JsonNode useManifest = useExecution.path("useManifest");
    assertThat(useManifest.path("schemaVersion").asText())
        .isEqualTo("ontology-use-task-manifest-v1");
    assertThat(useExecution.path("useManifestSha256").asText())
        .isEqualTo(sha256(CODEC.encodeCanonical(useManifest).copyToByteArray()));
    assertThat(useExecution.path("materialFingerprint").asText())
        .isEqualTo(useManifest.path("materialFingerprint").asText());
    assertThat(useExecution.path("expandedTaskRefs").isArray()).isTrue();
    assertThat(useExecution.path("expandedTaskRefs")).isNotEmpty();
    assertThat(useExecution.path("expandedSelectionSha256").asText())
        .isEqualTo(
            sha256(CODEC.encodeCanonical(useExecution.path("expandedTaskRefs")).copyToByteArray()));
    assertThat(privateConfiguration.path("selectedScope").path("taskRefs"))
        .extracting(JsonNode::asText)
        .containsExactlyInAnyOrderElementsOf(fixture.singleTaskRefs());
    assertThat(useExecution.path("frontendTool").path("state").asText())
        .isEqualTo("NOT_REQUIRED");
    assertThat(useExecution.path("frontendLocators").path("state").asText())
        .isEqualTo("NOT_REQUIRED");
    assertThat(useExecution.path("resourceDigests").fieldNames())
        .toIterable()
        .containsExactlyInAnyOrder(
            "common.zh.txt",
            "local.zh.txt",
            "reference.zh.txt",
            "computation.zh.txt",
            "business-binding.zh.txt",
            "output-contract.zh.txt",
            "schemaBundleSha256");
    assertThat(CODEC.encodeCanonical(privateConfiguration.path("profile")))
        .isEqualTo(CODEC.encodeCanonical(fixture.requestInputs().path("profile")));

    JsonNode modelSettings = privateConfiguration.path("modelSettings");
    assertThat(modelSettings.path("maxConcurrentJobs").asInt()).isEqualTo(1);
    assertThat(CODEC.encodeCanonical(modelSettings.path("provider")))
        .isEqualTo(CODEC.encodeCanonical(fixture.config().path("modelJobs").path("provider")));
    assertThat(modelSettings.path("launcherRealPath").asText())
        .isEqualTo(fixture.providerExecutable().toRealPath().toString());
    assertThat(useExecution.path("executionBinding").path("launcherSha256").asText())
        .isEqualTo(sha256(Files.readAllBytes(fixture.providerExecutable())));
  }

  @Test
  void configuredLauncherByteDriftFailsBeforeProviderStart() throws Exception {
    ConfigFixture fixture = ConfigFixture.create(temporaryDirectory.resolve("launcher-drift"));
    String runId = startQueued(fixture);
    Files.writeString(fixture.providerExecutable(), "#!/bin/sh\nexit 71\n", StandardCharsets.UTF_8);

    Invocation failure =
        invoke(
            fixture.configFile(),
            "execute-step",
            "--target",
            "ontology-single",
            "--run",
            runId);

    assertThat(failure.exitCode()).isNotZero();
    assertThat(failure.output()).isBlank();
    assertThat(failure.errors()).doesNotContain("AUTH", "CODEX_HOME", "PROVIDER");
    assertThat(Files.exists(fixture.providerInvocationMarker())).isFalse();
  }

  @Test
  void configuredSourceBindingDriftFailsBeforeProviderStart() throws Exception {
    ConfigFixture fixture = ConfigFixture.create(temporaryDirectory.resolve("source-drift"));
    String runId = startQueued(fixture);
    ObjectNode mutated = fixture.config().deepCopy();
    mutated
        .with("source")
        .with("preparedPublication")
        .put("analysisStepReceiptSha256", "f".repeat(64));
    write(fixture.configFile(), mutated);

    Invocation failure =
        invoke(
            fixture.configFile(),
            "execute-step",
            "--target",
            "ontology-single",
            "--run",
            runId);

    assertThat(failure.exitCode()).isNotZero();
    assertThat(failure.output()).isBlank();
    assertThat(failure.errors()).doesNotContain("AUTH", "CODEX_HOME", "PROVIDER");
    assertThat(Files.exists(fixture.providerInvocationMarker())).isFalse();
  }

  @Test
  void profileAndModelMutationUseTheSamePreflightFailureBeforeMissingProviderAuth()
      throws Exception {
    ConfigFixture profileFixture =
        ConfigFixture.create(temporaryDirectory.resolve("profile-mutation"));
    String profileRun = startQueued(profileFixture);
    ObjectNode profileMutation = profileFixture.config().deepCopy();
    mutateProfile(profileMutation);
    write(profileFixture.configFile(), profileMutation);
    Invocation profileFailure =
        invoke(
            profileFixture.configFile(),
            "execute-step",
            "--target",
            "ontology-single",
            "--run",
            profileRun);

    ConfigFixture modelFixture = ConfigFixture.create(temporaryDirectory.resolve("model-mutation"));
    String modelRun = startQueued(modelFixture);
    ObjectNode modelMutation = modelFixture.config().deepCopy();
    modelMutation.with("modelJobs").with("provider").put("model", "mutated-after-start");
    write(modelFixture.configFile(), modelMutation);
    Invocation modelFailure =
        invoke(
            modelFixture.configFile(),
            "execute-step",
            "--target",
            "ontology-single",
            "--run",
            modelRun);

    assertThat(profileFailure.exitCode()).isNotZero();
    assertThat(modelFailure.exitCode()).isEqualTo(profileFailure.exitCode());
    assertThat(modelFailure.errors()).isEqualTo(profileFailure.errors());
    assertThat(profileFailure.output()).isBlank();
    assertThat(profileFailure.errors()).doesNotContain("AUTH", "CODEX_HOME", "PROVIDER");
  }

  @Test
  void apiProviderAndOldConfigurationVersionAreRejectedByTheNewConfiguredBranch() throws Exception {
    ConfigFixture fixture = ConfigFixture.create(temporaryDirectory.resolve("invalid-configs"));

    ObjectNode apiProvider = fixture.config().deepCopy();
    apiProvider.with("modelJobs").with("provider").put("kind", "api");
    write(fixture.configFile(), apiProvider);
    Invocation apiResult = invoke(fixture.configFile(), "start", "--target", "ontology-single");

    ObjectNode oldVersion = fixture.config().deepCopy();
    oldVersion.put("schemaVersion", "repository-run-config-v4");
    write(fixture.configFile(), oldVersion);
    Invocation oldVersionResult =
        invoke(fixture.configFile(), "start", "--target", "ontology-single");

    assertThat(apiResult.exitCode()).isNotZero();
    assertThat(oldVersionResult.exitCode()).isNotZero();
    assertThat(apiResult.output()).isBlank();
    assertThat(oldVersionResult.output()).isBlank();
    assertThat(apiResult.errors()).isNotBlank();
    assertThat(oldVersionResult.errors()).isNotBlank();
    assertThat(documents(fixture.runStore()))
        .noneMatch(value -> "analysis-run-request-v7".equals(value.path("schemaVersion").asText()));
  }

  @Test
  void configuredInspectFlushesBufferedOutputWithoutTestFlush() throws Exception {
    ConfigFixture fixture = ConfigFixture.create(temporaryDirectory.resolve("buffered-inspect"));
    String runId = startQueued(fixture);
    ByteArrayOutputStream output = new ByteArrayOutputStream();
    ByteArrayOutputStream errors = new ByteArrayOutputStream();

    int exitCode =
        SourceAnalysisCli.executeConfigured(
            new String[] {"--config", fixture.configFile().toString(), "inspect", "--run", runId},
            new PrintWriter(output, false, StandardCharsets.UTF_8),
            new PrintWriter(errors, false, StandardCharsets.UTF_8));

    assertThat(exitCode).isZero();
    assertThat(output.toString(StandardCharsets.UTF_8)).isNotBlank();
  }

  private static String startQueued(ConfigFixture fixture) {
    Invocation result = invoke(fixture.configFile(), "start", "--target", "ontology-single");
    assertThat(result.exitCode()).isZero();
    return queuedRunId(result.output());
  }

  private static String queuedRunId(String output) {
    return output
        .lines()
        .filter(line -> line.startsWith("runId="))
        .findFirst()
        .orElseThrow()
        .substring("runId=".length());
  }

  private static Invocation invoke(Path config, String operation, String... options) {
    List<String> arguments = new ArrayList<>();
    arguments.add("--config");
    arguments.add(config.toString());
    arguments.add(operation);
    arguments.addAll(List.of(options));
    StringWriter output = new StringWriter();
    StringWriter errors = new StringWriter();
    int exitCode =
        SourceAnalysisCli.executeConfigured(
            arguments.toArray(String[]::new), new PrintWriter(output), new PrintWriter(errors));
    return new Invocation(exitCode, output.toString(), errors.toString());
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

  private static void write(Path path, ObjectNode value) throws IOException {
    Files.write(path, CODEC.encodeCanonical(value).copyToByteArray());
  }

  private static List<ObjectNode> documents(Path root) throws IOException {
    if (!Files.exists(root)) return List.of();
    try (Stream<Path> paths = Files.walk(root)) {
      return paths
          .filter(Files::isRegularFile)
          .filter(
              path -> {
                try {
                  return Files.size(path) <= 16 * 1024 * 1024;
                } catch (IOException ignored) {
                  return false;
                }
              })
          .map(OntologyConfiguredEntryTest::readJson)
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

  private record Invocation(int exitCode, String output, String errors) {}

  record ConfigFixture(
      Path configFile,
      Path runStore,
      ObjectNode config,
      ObjectNode requestInputs,
      String manifestFingerprint,
      Set<String> singleTaskRefs,
      Set<String> pairTaskRefs,
      Path providerExecutable,
      Path providerInvocationMarker,
      String preparationState,
      Set<String> plannedTaskKinds,
      String frontendSourcePath,
      String frontendSourceUnitId,
      String frontendSourceText,
      String frontendSourceSha256,
      int frontendSourceStartOffsetUtf16,
      int frontendSourceLengthUtf16,
      int frontendSourceStartLine,
      int frontendSourceEndLine) {

    private static final String FRONTEND_SOURCE_PATH = "src/main/web/fixture/Orders.vue";
    private static final String FRONTEND_SOURCE_UNIT_ID = "fixture-orders-page";
    private static final String FRONTEND_SOURCE_TEXT =
        "<template><button @click=\"load\">Load</button></template>\n"
            + "<script>\nexport default { methods: { load() {} } };\n</script>\n";
    private static final String DISTINCT_FRONTEND_SOURCE_PATH =
        "src/main/web/fixture/ReturnsPage.js";
    private static final String DISTINCT_FRONTEND_PAGE_UNIT_ID = "fixture-returns-page";
    private static final String DISTINCT_FRONTEND_PICKER_UNIT_ID = "fixture-returns-picker";
    private static final String DISTINCT_FRONTEND_PICKER_TEXT =
        "function sourcePicker(mode) { return mode; }\n";
    private static final String DISTINCT_FRONTEND_SOURCE_TEXT =
        "function loadReturns() {\n"
            + "  const model = {};\n"
            + "  model.mode = 'returns';\n"
            + "  return sourcePicker('returns');\n"
            + "}\n"
            + DISTINCT_FRONTEND_PICKER_TEXT;

    static ConfigFixture create(Path root) throws Exception {
      return create(root, false);
    }

    static ConfigFixture createComplete(Path root) throws Exception {
      return create(root, true);
    }

    static ConfigFixture createComplete(Path root, OntologyProfile profile) throws Exception {
      return create(root, true, false, false, profile);
    }

    static ConfigFixture createCompleteWithDistinctBackendEntry(Path root) throws Exception {
      return create(root, true, false, true);
    }

    static ConfigFixture createCompleteWithDistinctFrontendFallback(Path root) throws Exception {
      return create(root, true, false, true, PROFILE, 3, true);
    }

    static ConfigFixture createCompleteWithThreeSharedBackendEntries(Path root) throws Exception {
      return create(root, true, false, false, PROFILE, 3);
    }

    static ConfigFixture createCompleteFrontend(Path root) throws Exception {
      return create(root, true, true);
    }

    private static ConfigFixture create(Path root, boolean completeSource) throws Exception {
      return create(root, completeSource, false);
    }

    private static ConfigFixture create(Path root, boolean completeSource, boolean completeFrontend)
        throws Exception {
      return create(root, completeSource, completeFrontend, false);
    }

    private static ConfigFixture create(
        Path root, boolean completeSource, boolean completeFrontend, boolean distinctBackendEntry)
        throws Exception {
      return create(root, completeSource, completeFrontend, distinctBackendEntry, PROFILE);
    }

    private static ConfigFixture create(
        Path root,
        boolean completeSource,
        boolean completeFrontend,
        boolean distinctBackendEntry,
        OntologyProfile profile)
        throws Exception {
      return create(root, completeSource, completeFrontend, distinctBackendEntry, profile,
          distinctBackendEntry ? 3 : 2);
    }

    private static ConfigFixture create(Path root, boolean completeSource, boolean completeFrontend,
        boolean distinctBackendEntry, OntologyProfile profile, int entryCount) throws Exception {
      return create(root, completeSource, completeFrontend, distinctBackendEntry, profile, entryCount, false);
    }

    private static ConfigFixture create(Path root, boolean completeSource, boolean completeFrontend,
        boolean distinctBackendEntry, OntologyProfile profile, int entryCount, boolean frontendFallback) throws Exception {
      Files.createDirectories(root);
      Path runStore = Files.createDirectories(root.resolve("run-store"));
      Path sourceArchive = Files.createDirectories(root.resolve("prepared-source-archive"));
      Path journal = Files.createDirectories(root.resolve("journal"));
      Path providerExecutable = root.resolve("fixture-codex");
      Path providerInvocationMarker = root.resolve("fixture-codex.started");
      Files.writeString(
          providerExecutable,
          "#!/bin/sh\nprintf '%s' started > \"$0.started\"\nexit 73\n",
          StandardCharsets.UTF_8);
      if (!providerExecutable.toFile().setExecutable(true, false)) {
        throw new IOException("fixture provider executable could not be enabled");
      }
      ImmutableBytes registryBytes = unionRegistry();
      CanonicalArtifactPolicyRegistry policies =
          CanonicalArtifactPolicyRegistry.load(registryBytes, CODEC);
      ArtifactControls controls = EntryEvidenceCanonicalStoreContractTest.controls(policies);
      OntologyT10CanonicalStoreContractTest.Step05Fixture step05;
      Map<String, byte[]> frozenSources =
          completeSource ? completeSourceFiles(completeFrontend, distinctBackendEntry) : null;

      try (RunStoreHandle handle = RunStoreBootstrap.openForTest(runStore)) {
        CanonicalModuleArtifactStore modules =
            OntologyT10CanonicalStoreContractTest.moduleStore(handle, policies, 512);
        CanonicalAnalysisStepArtifactStore steps =
            OntologyT10CanonicalStoreContractTest.stepStore(handle, policies, 512);
        var basis =
            completeSource
                ? preparedBasis(root, modules, steps, sourceArchive, policies, frozenSources)
                : preparedBasis(root, modules, steps, sourceArchive, policies);
        step05 =
            completeSource
                ? OntologyT10CanonicalStoreContractTest.frozenStep05(
                    modules,
                    steps,
                    controls,
                    policies,
                    basis,
                    entryCount,
                    completeEntryPayloads(
                        policies, basis, frozenSources, entryCount, distinctBackendEntry, frontendFallback))
                : OntologyT10CanonicalStoreContractTest.frozenStep05(
                    modules, steps, controls, policies, basis);
      }

      byte[] registry = registryBytes.copyToByteArray();
      Path evidencePolicy = root.resolve("evidence-policy-registry.json");
      Path technicalPolicy = root.resolve("technical-policy-registry.json");
      Path sourcePolicy = root.resolve("source-policy-registry.json");
      Path outputPolicy = root.resolve("output-policy-registry.json");
      for (Path path : List.of(evidencePolicy, technicalPolicy, sourcePolicy, outputPolicy)) {
        Files.write(path, registry);
      }

      OntologyMaterialInput evidenceInput =
          new OntologyMaterialInput(
              step05.stepReference(),
              step05.stepReference().address().runId(),
              step05.sourceBasis(),
              controls,
              EntryEvidenceContract.ENTRY_SCHEMA);
      OntologyEvidenceCorpus corpus = step05.corpus();
      OntologyTaskManifest technicalManifest = OntologyTaskPlanner.plan(corpus, profile);
      OntologyUseMaterials preparedMaterials = new OntologyReadingProjector().prepareUses(corpus);
      UseTaskManifest useManifest =
          OntologyTaskPlanner.planUses(corpus, preparedMaterials, profile);
      String preparationState =
          preparedMaterials.organizationReceipt().path("preparationState").asText();
      Set<String> plannedTaskKinds =
          useManifest.tasks().stream()
              .map(UseTaskManifest.Task::kind)
              .map(Enum::name)
              .collect(java.util.stream.Collectors.toUnmodifiableSet());
      Set<String> singleRefs =
          technicalManifest.singletons().stream()
              .map(OntologyTaskManifest.SingletonTask::taskRef)
              .collect(java.util.stream.Collectors.toSet());
      Set<String> pairRefs =
          technicalManifest.pairs().stream()
              .map(OntologyTaskManifest.PairTask::taskRef)
              .collect(java.util.stream.Collectors.toCollection(java.util.TreeSet::new));
      String selectedPairRef =
          pairRefs.stream()
              .findFirst()
              .orElseThrow(
                  () -> new AssertionError("frozen ConfigFixture has no actual technical pair"));
      String manifestFingerprint = sha256(technicalManifest.canonicalJson().copyToByteArray());
      ArtifactReference placeholderModelRef =
          new ArtifactReference(
              ArtifactId.parse("model-execution-configuration:" + "c".repeat(64)),
              Sha256Digest.parse("d".repeat(64)));
      OntologyRunInputs inputs =
          new OntologyRunInputs(
              OntologyRunInputs.Operation.SINGLE,
              evidenceInput,
              null,
              null,
              profile,
              manifestFingerprint,
              singleRefs,
              null,
              placeholderModelRef);
      ObjectNode request =
          new OntologyRuntimeCodec()
              .requestJson(AnalysisRunRequest.ontology(inputs, step05.sourceBasis()));
      ObjectNode inputWire = (ObjectNode) request.path("ontologyInputs");
      ObjectNode config = ObjectNode.class.cast(JSON.createObjectNode());
      config.put("schemaVersion", "repository-run-config-v5");
      ObjectNode paths = config.putObject("paths");
      paths.put("runStore", runStore.toAbsolutePath().toString());
      paths.put("preparedSourceArchive", sourceArchive.toAbsolutePath().toString());
      paths.put("journalDirectory", journal.toAbsolutePath().toString());
      ObjectNode policyPaths = config.putObject("policies");
      policyPaths.put("evidence", evidencePolicy.toAbsolutePath().toString());
      policyPaths.put("technical", technicalPolicy.toAbsolutePath().toString());
      policyPaths.put("sourcePreparation", sourcePolicy.toAbsolutePath().toString());
      policyPaths.put("output", outputPolicy.toAbsolutePath().toString());
      ObjectNode source = config.putObject("source");
      source.set(
          "preparedPublication",
          request
              .path("selectedSourceBasis")
              .path("preparedSource")
              .path("publication")
              .deepCopy());
      ObjectNode ontology = config.putObject("ontology");
      ontology.set("evidenceInput", inputWire.path("evidenceInput").deepCopy());
      ontology.putNull("navigationPublication");
      ontology.putNull("persistencePublication");
      ontology.set("profile", inputWire.path("profile").deepCopy());
      ontology.put("manifestFingerprint", manifestFingerprint);
      ontology
          .putArray("selectedSingleTaskRefs")
          .addAll(
              singleRefs.stream()
                  .sorted()
                  .map(com.fasterxml.jackson.databind.node.TextNode::valueOf)
                  .toList());
      ontology.putArray("selectedPairTaskRefs").add(selectedPairRef);
      ObjectNode modelJobs = config.putObject("modelJobs");
      modelJobs.put("maxConcurrentJobs", 1);
      ObjectNode provider = modelJobs.putObject("provider");
      provider.put("kind", "codexSubscription");
      provider.put("executable", providerExecutable.toRealPath().toString());
      provider.put("quotaScope", "fixture-quota");
      provider
          .putObject("auth")
          .put("mode", "chatgpt")
          .put("codexHomeEnv", "MISSING_CODEX_HOME_FOR_PREFLIGHT_TEST");
      provider.put("timeoutSeconds", 5);
      provider.put("model", "fixture-model");
      provider.put("reasoningEffort", "medium");
      provider.put("maxConcurrentJobs", 1);

      Path configFile = root.resolve("repository-run-config.json");
      write(configFile, config);
      return new ConfigFixture(
          configFile,
          runStore,
          config,
          inputWire,
          manifestFingerprint,
          Set.copyOf(singleRefs),
          Set.of(selectedPairRef),
          providerExecutable,
          providerInvocationMarker,
          preparationState,
          plannedTaskKinds,
          completeFrontend ? FRONTEND_SOURCE_PATH : null,
          completeFrontend ? FRONTEND_SOURCE_UNIT_ID : null,
          completeFrontend ? FRONTEND_SOURCE_TEXT : null,
          completeFrontend ? sha256(FRONTEND_SOURCE_TEXT.getBytes(StandardCharsets.UTF_8)) : null,
          completeFrontend ? 0 : -1,
          completeFrontend ? FRONTEND_SOURCE_TEXT.length() : -1,
          completeFrontend ? 1 : -1,
          completeFrontend ? lastLine(FRONTEND_SOURCE_TEXT) : -1);
    }

    private static Map<String, byte[]> completeSourceFiles(
        boolean includeFrontend, boolean includeDistinctBackendEntry) {
      Map<String, byte[]> files = new LinkedHashMap<>();
      files.put(
          "src/main/java/fixture/Entry.java",
          ("package fixture;\n"
                  + "public final class Entry {\n"
                  + "  private final Support support = new Support();\n"
                  + "  public void loadOrders() {\n"
                  + "    support.load();\n"
                  + "  }\n"
                  + "}\n")
              .getBytes(StandardCharsets.UTF_8));
      files.put(
          "src/main/java/fixture/Support.java",
          ("package fixture;\n"
                  + "final class Support {\n"
                  + "  void load() {}\n"
                  + "}\n")
              .getBytes(StandardCharsets.UTF_8));
      files.put(
          "src/main/resources/mapper/OrdersMapper.xml",
          ("<mapper namespace=\"fixture.OrdersMapper\">"
                  + "<select id=\"list\">select * from orders</select>"
                  + "</mapper>\n")
              .getBytes(StandardCharsets.UTF_8));
      if (includeDistinctBackendEntry) {
        files.put(
            "src/main/java/fixture/ReturnsEntry.java",
            ("package fixture;\n"
                    + "public final class ReturnsEntry {\n"
                    + "  private final ReturnsSupport support = new ReturnsSupport();\n"
                    + "  public void loadReturns() {\n"
                    + "    support.loadReturns();\n"
                    + "  }\n"
                    + "}\n")
                .getBytes(StandardCharsets.UTF_8));
        files.put(
            "src/main/java/fixture/ReturnsSupport.java",
            ("package fixture;\n"
                    + "final class ReturnsSupport {\n"
                    + "  void loadReturns() {}\n"
                    + "}\n")
                .getBytes(StandardCharsets.UTF_8));
        files.put(
            "src/main/resources/mapper/ReturnsMapper.xml",
            ("<mapper namespace=\"fixture.ReturnsMapper\">"
                    + "<select id=\"listReturns\">select * from returns</select>"
                    + "</mapper>\n")
                .getBytes(StandardCharsets.UTF_8));
        files.put(
            DISTINCT_FRONTEND_SOURCE_PATH,
            DISTINCT_FRONTEND_SOURCE_TEXT.getBytes(StandardCharsets.UTF_8));
      }
      if (includeFrontend) {
        files.put(FRONTEND_SOURCE_PATH, FRONTEND_SOURCE_TEXT.getBytes(StandardCharsets.UTF_8));
      }
      return Map.copyOf(files);
    }

    private static List<CanonicalModulePayload> completeEntryPayloads(
        CanonicalArtifactPolicyRegistry policies,
        org.sourceanalysis.app.runtime.SelectedSourceBasis basis,
        Map<String, byte[]> sourceFiles,
        int entryCount,
        boolean includeDistinctBackendEntry,
        boolean frontendFallback)
        throws Exception {
      List<String> entryIds = EntryEvidenceCanonicalStoreContractTest.entryIds(entryCount);
      List<CanonicalModulePayload> ordinary =
          EntryEvidenceCanonicalStoreContractTest.entryEvidencePayloads(
              CODEC, policies, entryIds);
      List<CanonicalModulePayload> complete = new ArrayList<>();
      for (CanonicalModulePayload payload : ordinary) {
        if (!EntryEvidenceContract.ENTRY_TYPE.equals(payload.artifactType())) {
          complete.add(payload);
          continue;
        }
        ObjectNode body =
            (ObjectNode) JSON.readTree(payload.canonicalUtf8().copyToByteArray());
        body.remove("artifactId");
        String entryId = body.path("entryId").asText();
        boolean distinctEntry =
            includeDistinctBackendEntry && entryId.equals(entryIds.get(entryIds.size() - 1));
        completeEntry(body, sourceFiles, distinctEntry);
        if (frontendFallback && distinctEntry) {
          // The complete saved page is an eligible FILE_FALLBACK without technical source recovery.
          ((ObjectNode) body.at("/frontend/units/0")).put("sourceUnitKind", "FILE_FALLBACK");
        }
        complete.add(
            OntologyT10CanonicalStoreContractTest.standalonePayload(
                policies,
                payload.fileName(),
                payload.artifactType(),
                payload.schemaVersion(),
                "entry-evidence",
                body));
      }
      return EntryEvidenceCanonicalStoreContractTest.withSelectedBasis(
          CODEC, policies, complete, basis);
    }

    private static void completeEntry(
        ObjectNode body, Map<String, byte[]> sourceFiles, boolean distinctEntry) {
      String entryPath =
          distinctEntry
              ? "src/main/java/fixture/ReturnsEntry.java"
              : "src/main/java/fixture/Entry.java";
      String supportPath =
          distinctEntry
              ? "src/main/java/fixture/ReturnsSupport.java"
              : "src/main/java/fixture/Support.java";
      String xmlPath =
          distinctEntry
              ? "src/main/resources/mapper/ReturnsMapper.xml"
              : "src/main/resources/mapper/OrdersMapper.xml";
      byte[] entryBytes = sourceFiles.get(entryPath);
      byte[] supportBytes = sourceFiles.get(supportPath);
      byte[] xmlBytes = sourceFiles.get(xmlPath);
      String entryText = new String(entryBytes, StandardCharsets.UTF_8);
      String methodText =
          distinctEntry
              ? "public void loadReturns() {\n" + "    support.loadReturns();\n" + "  }"
              : "public void loadOrders() {\n" + "    support.load();\n" + "  }";
      int methodStart = entryText.indexOf(methodText);
      if (methodStart < 0) throw new AssertionError("complete Entry.java method is not present");
      ObjectNode method = (ObjectNode) body.with("java").withArray("methods").get(0);
      method.put("methodKey", distinctEntry ? "method:returns" : "method:shared");
      if (distinctEntry) method.put("body", methodText);
      method.put("bodyPresent", true).set(
          "source", sourceSlice(entryPath, entryBytes, methodStart, methodText.length()));
      ObjectNode supporting =
          (ObjectNode) body.with("java").withArray("supportingSources").get(0);
      supporting.removeAll();
      supporting
          .put("sourceUnitId", distinctEntry ? "fixture-returns-support" : "fixture-support")
          .put("kind", "BACKEND_IMPLEMENTATION")
          .set("source", sourceSlice(supportPath, supportBytes, 0, supportBytes.length));

      ObjectNode persistence = body.with("persistence");
      ObjectNode resource = (ObjectNode) persistence.withArray("resources").get(0);
      String xmlText = new String(xmlBytes, StandardCharsets.UTF_8);
      resource.removeAll();
      resource
          .put("resourcePath", xmlPath)
          .put("namespace", distinctEntry ? "fixture.ReturnsMapper" : "fixture.OrdersMapper")
          .put("rawSource", xmlText)
          .put("sourceSha256", sha256(xmlBytes))
          .put("startOffsetUtf16", 0)
          .put("lengthUtf16", xmlText.length())
          .set("source", sourceSlice(xmlPath, xmlBytes, 0, xmlBytes.length));

      ObjectNode statement = (ObjectNode) persistence.withArray("statements").get(0);
      statement.removeAll();
      statement
          .put("statementRef", distinctEntry ? "mapper:returns.list" : "mapper:orders.list")
          .put("resourceRef", xmlPath)
          .put("namespace", distinctEntry ? "fixture.ReturnsMapper" : "fixture.OrdersMapper")
          .put("statementId", distinctEntry ? "listReturns" : "list")
          .put("statementKind", "select")
          .put("databaseId", "default")
          .putArray("dependencyRefs");
      ObjectNode binding = (ObjectNode) persistence.withArray("bindings").get(0);
      binding.removeAll();
      binding
          .put("bindingKey", distinctEntry ? "method:returns" : "method:shared")
          .put("methodKey", distinctEntry ? "method:returns" : "method:shared")
          .putArray("statementRefs")
          .addObject()
          .put("statementRef", distinctEntry ? "mapper:returns.list" : "mapper:orders.list")
          .put("databaseId", "default");
      ObjectNode sqlAnalysis = (ObjectNode) persistence.withArray("sqlAnalyses").get(0);
      sqlAnalysis
          .put("statementId", distinctEntry ? "mapper:returns.list" : "mapper:orders.list")
          .put(
              "analysisCopy",
              distinctEntry
                  ? "select * from returns order by return_id desc"
                  : "select * from orders order by id desc");
      ObjectNode sourceRef = (ObjectNode) body.withArray("sourceRefs").get(0);
      sourceRef
          .put("reference", "source:entry")
          .put("path", entryPath)
          .put("sourceSha256", sha256(entryBytes));
      if (sourceFiles.containsKey(FRONTEND_SOURCE_PATH)) {
        ObjectNode frontend = body.putObject("frontend");
        ObjectNode unit = frontend.putArray("units").addObject();
        unit
            .put("sourceUnitId", FRONTEND_SOURCE_UNIT_ID)
            .put("path", FRONTEND_SOURCE_PATH)
            .put("sourceSha256", sha256(sourceFiles.get(FRONTEND_SOURCE_PATH)))
            .put("sourceUnitKind", "VUE_PAGE")
            .put("text", FRONTEND_SOURCE_TEXT)
            .set("sourceUnitRange", frontendSourceRange(FRONTEND_SOURCE_TEXT));
        frontend.putArray("requestUses");
        frontend.putArray("candidateRequestUses");
        frontend.putArray("pageContexts");
        frontend.putArray("supportingSources");
      }
      if (distinctEntry && sourceFiles.containsKey(DISTINCT_FRONTEND_SOURCE_PATH)) {
        addDistinctFrontendSelection(body, sourceFiles.get(DISTINCT_FRONTEND_SOURCE_PATH));
      }
    }

    private static void addDistinctFrontendSelection(ObjectNode body, byte[] sourceBytes) {
      String page = new String(sourceBytes, StandardCharsets.UTF_8);
      String picker = DISTINCT_FRONTEND_PICKER_TEXT;
      int pickerStart = page.indexOf(picker);
      String call = "sourcePicker('returns')";
      int callStart = page.indexOf(call);
      if (pickerStart < 0 || callStart < 0) {
        throw new AssertionError("distinct frontend fixture does not contain its saved picker call");
      }
      String sourceSha256 = sha256(sourceBytes);
      String pageRef = distinctFrontendPhysicalRef(0, page.length());
      String pickerRef = distinctFrontendPhysicalRef(pickerStart, picker.length());

      ObjectNode frontend = body.putObject("frontend");
      ArrayNode units = frontend.putArray("units");
      units
          .addObject()
          .put("sourceUnitId", DISTINCT_FRONTEND_PAGE_UNIT_ID)
          .put("sourceUnitKind", "FUNCTION")
          .put("path", DISTINCT_FRONTEND_SOURCE_PATH)
          .put("sourceSha256", sourceSha256)
          .put("text", page)
          .set("sourceUnitRange", frontendSourceRange(page));
      units
          .addObject()
          .put("sourceUnitId", DISTINCT_FRONTEND_PICKER_UNIT_ID)
          .put("sourceUnitKind", "FUNCTION")
          .put("path", DISTINCT_FRONTEND_SOURCE_PATH)
          .put("sourceSha256", sourceSha256)
          .put("text", picker)
          .set("sourceUnitRange", frontendSourceRange(page, pickerStart, picker.length()));

      frontend.putArray("requestUses");
      ArrayNode candidates = frontend.putArray("candidateRequestUses");
      ObjectNode candidate = candidates.addObject();
      candidate
          .putArray("candidateEntryIds")
          .add(body.path("entryId").asText());
      candidate
          .put("reason", "neutral saved returns branch")
          .put("resolution", "UNRESOLVED_REQUEST");
      candidate.putArray("sourceUnitIds").add(DISTINCT_FRONTEND_PAGE_UNIT_ID);

      String requestId = "returns-selection-request";
      ObjectNode context = JSON.createObjectNode();
      context
          .put("contextId", "returns-selection")
          .put("instanceKey", "neutral-returns")
          .put("pagePath", DISTINCT_FRONTEND_SOURCE_PATH)
          .put("sourceSha256", sourceSha256);
      context.putArray("requestIds").add(requestId);
      context
          .putArray("sourceUnits")
          .addObject()
          .put("sourcePath", DISTINCT_FRONTEND_SOURCE_PATH)
          .put("sourceSha256", sourceSha256)
          .put("sourceUnitKind", "FUNCTION")
          .put("unitRef", pageRef)
          .set("sourceUnitRange", frontendSourceRange(page));
      context
          .withArray("sourceUnits")
          .addObject()
          .put("sourcePath", DISTINCT_FRONTEND_SOURCE_PATH)
          .put("sourceSha256", sourceSha256)
          .put("sourceUnitKind", "FUNCTION")
          .put("unitRef", pickerRef)
          .set("sourceUnitRange", frontendSourceRange(page, pickerStart, picker.length()));

      ObjectNode observation = context.putArray("observations").addObject();
      observation
          .put("kind", "DIRECT_CALL")
          .put("observationId", "returns-selection:direct-call")
          .put("callKey", "returns-selection:source-picker")
          .put("fromUnitRef", pageRef)
          .put("toUnitRef", pickerRef)
          .set("callRange", frontendSourceRange(page, callStart, call.length()));
      observation.putArray("formalParameters").add("mode");
      observation.putArray("actualArguments").add("'returns'");
      observation
          .putArray("argumentBindings")
          .addObject()
          .put("disposition", "PASSED")
          .put("expression", "'returns'")
          .put("parameterIndex", 0)
          .put("parameterName", "mode");

      candidate.putArray("pageContexts").add(context);
      ObjectNode request =
          JSON.createObjectNode()
              .put("requestId", requestId)
              .put("pagePath", DISTINCT_FRONTEND_SOURCE_PATH)
              .put("instanceKey", "neutral-returns")
              .put("httpMethod", "POST")
              .put("resolvedPath", "/neutral/returns")
              .put("rawUrlExpression", "'/neutral/returns'")
              .put("sourceSha256", sourceSha256)
              .set("callRange", frontendSourceRange(page));
      candidate.set("request", request);
      frontend.putArray("pageContexts");
      frontend.putArray("supportingSources");
    }

    private static String distinctFrontendPhysicalRef(int start, int length) {
      return DISTINCT_FRONTEND_SOURCE_PATH + ":FUNCTION:" + start + ":" + length;
    }

    private static ObjectNode frontendSourceRange(String text) {
      return frontendSourceRange(text, 0, text.length());
    }

    private static ObjectNode frontendSourceRange(String text, int start, int length) {
      String slice = text.substring(start, start + length);
      int startLine = 1 + (int) text.substring(0, start).chars().filter(value -> value == '\n').count();
      int endLine = startLine + (int) slice.chars().filter(value -> value == '\n').count();
      return JSON.createObjectNode()
          .put("startOffsetUtf16", start)
          .put("lengthUtf16", length)
          .put("startLine", startLine)
          .put("endLine", endLine);
    }

    private static int lastLine(String text) {
      if (text.isEmpty()) return 1;
      int lastCharacter = text.length() - 1;
      return 1 + (int) text.substring(0, lastCharacter).chars().filter(value -> value == '\n').count();
    }

    private static ObjectNode sourceSlice(String path, byte[] bytes, int start, int length) {
      String full = new String(bytes, StandardCharsets.UTF_8);
      String text = full.substring(start, start + length);
      String sha = sha256(bytes);
      int startLine = 1 + (int) full.substring(0, start).chars().filter(value -> value == '\n').count();
      int endLine = startLine + (int) text.chars().filter(value -> value == '\n').count();
      return JSON.createObjectNode()
          .put("path", path)
          .put("startLine", startLine)
          .put("endLine", endLine)
          .put("startOffsetUtf16", start)
          .put("lengthUtf16", length)
          .put("sha256", sha)
          .put("sourceSha256", sha)
          .put("text", text);
    }
  }

  private static ImmutableBytes unionRegistry() throws IOException {
    ObjectNode document =
        (ObjectNode)
            CODEC.parseCanonical(OntologyT10CanonicalStoreContractTest.policyRegistryBytes(CODEC));
    document.remove("artifactPolicyRegistryId");
    var values = (com.fasterxml.jackson.databind.node.ArrayNode) document.path("policies");
    var source =
        JSON.readTree(
            Files.readAllBytes(
                Path.of("tools/repository-run/source-preparation-artifact-policy-set-v1.json")));
    for (JsonNode policy : source.path("policies")) values.add(policy.deepCopy());
      addOntologyUsePolicies(values);
    List<JsonNode> sorted = new ArrayList<>();
    values.forEach(sorted::add);
    sorted.sort(
        java.util.Comparator.comparing((JsonNode n) -> n.path("artifactType").asText())
            .thenComparing(n -> n.path("schemaVersion").asText()));
    values.removeAll();
    sorted.forEach(values::add);
    byte[] domain = "canonical-artifact-policy-registry-id-v2".getBytes(StandardCharsets.UTF_8);
    byte[] content = CODEC.encodeCanonical(document).copyToByteArray();
    var framed =
        java.nio.ByteBuffer.allocate(16 + domain.length + content.length)
            .putLong(domain.length)
            .put(domain)
            .putLong(content.length)
            .put(content)
            .array();
    document.put("artifactPolicyRegistryId", "artifact-policy-registry:" + sha256(framed));
    return CODEC.encodeCanonical(document);
  }

  private static void addOntologyUsePolicies(ArrayNode values) {
    OntologyT10CanonicalStoreContractTest.policy(
        values,
        "FLOW_INTERPRETATION_ONTOLOGY_TASK_MANIFEST",
        "ontology-use-task-manifest-v1",
        "flow-interpretation-ontology-task-manifest",
        "application/json",
        "STANDALONE_JSON");
    OntologyT10CanonicalStoreContractTest.policy(
        values,
        "FLOW_INTERPRETATION_ONTOLOGY_SINGLE_RESULTS",
        "ontology-use-round-result-v1",
        "flow-interpretation-ontology-single-results",
        "application/x-ndjson",
        "CANONICAL_JSONL");
    OntologyT10CanonicalStoreContractTest.policy(
        values,
        "FLOW_INTERPRETATION_ONTOLOGY_COVERAGE",
        "ontology-use-coverage-v1",
        "flow-interpretation-ontology-coverage",
        "application/json",
        "STANDALONE_JSON");
    OntologyT10CanonicalStoreContractTest.policy(
        values,
        "REPOSITORY_KNOWLEDGE_ONTOLOGY_CATALOG",
        "ontology-use-catalog-v1",
        "repository-knowledge-ontology-catalog",
        "application/json",
        "STANDALONE_JSON");
    OntologyT10CanonicalStoreContractTest.policy(
        values,
        "REPOSITORY_KNOWLEDGE_ONTOLOGY_PAIR_RESULTS",
        "ontology-use-round-result-v1",
        "repository-knowledge-ontology-pair-results",
        "application/x-ndjson",
        "CANONICAL_JSONL");
    OntologyT10CanonicalStoreContractTest.policy(
        values,
        "REPOSITORY_KNOWLEDGE_ONTOLOGY_COVERAGE",
        "ontology-use-coverage-v1",
        "repository-knowledge-ontology-coverage",
        "application/json",
        "STANDALONE_JSON");
    OntologyT10CanonicalStoreContractTest.policy(
        values,
        "REPOSITORY_KNOWLEDGE_ONTOLOGY_SOURCE_MAP",
        "ontology-use-source-map-v1",
        "repository-knowledge-ontology-source-map",
        "application/x-ndjson",
        "CANONICAL_JSONL");
    OntologyT10CanonicalStoreContractTest.policy(
        values,
        "REPOSITORY_KNOWLEDGE_ONTOLOGY_ADMISSION",
        "ontology-use-admission-v1",
        "repository-knowledge-ontology-admission",
        "application/json",
        "STANDALONE_JSON");
  }

  private static org.sourceanalysis.app.runtime.SelectedSourceBasis preparedBasis(
      Path root,
      CanonicalModuleArtifactStore modules,
      CanonicalAnalysisStepArtifactStore steps,
      Path archiveRoot,
      CanonicalArtifactPolicyRegistry policies)
      throws Exception {
    Map<String, byte[]> sourceFiles = new LinkedHashMap<>();
    sourceFiles.put(
        "src/BasisInput.java",
        "package fixture; final class BasisInput {}\n".getBytes(StandardCharsets.UTF_8));
    return preparedBasis(root, modules, steps, archiveRoot, policies, sourceFiles);
  }

  private static org.sourceanalysis.app.runtime.SelectedSourceBasis preparedBasis(
      Path root,
      CanonicalModuleArtifactStore modules,
      CanonicalAnalysisStepArtifactStore steps,
      Path archiveRoot,
      CanonicalArtifactPolicyRegistry policies,
      Map<String, byte[]> sourceFiles)
      throws Exception {
    var attributes =
        new org.sourceanalysis.app.analysis.inventory.SourceOriginAttributes(
            org.sourceanalysis.app.analysis.inventory.SourceOriginAttributes.Kind.DIRECTORY,
            null,
            null,
            null);
    List<org.sourceanalysis.app.analysis.inventory.SourceEntry> entries = new ArrayList<>();
    for (Map.Entry<String, byte[]> sourceFile : sourceFiles.entrySet()) {
      String path = sourceFile.getKey();
      byte[] bytes = sourceFile.getValue();
      var digest = Sha256Digest.parse(sha256(bytes));
      var blob = new ArtifactReference(ArtifactId.parse("source-blob:" + digest.value()), digest);
      var fileId =
          org.sourceanalysis.app.analysis.inventory.SourceVersionCalculator.fileId(
              path, bytes.length, digest, attributes);
      var observation =
          new org.sourceanalysis.app.analysis.inventory.SourceObservation(
              (long) bytes.length, digest, fileId, null, "fixture:" + path);
      entries.add(
          new org.sourceanalysis.app.analysis.inventory.SourceEntry(
              path,
              org.sourceanalysis.app.analysis.inventory.SourceEntry.Kind.REGULAR_FILE,
              org.sourceanalysis.app.analysis.inventory.SourceEntry.Disposition.VERIFIED_TEXT,
              (long) bytes.length,
              digest,
              blob,
              fileId,
              "UTF-8",
              attributes,
              new org.sourceanalysis.app.analysis.inventory.SourceEntryObservations(
                  observation, observation),
              List.of(),
              null,
              null));
    }
    var sourceRoot = Files.createDirectories(root.resolve("memory-origin"));
    var request =
        new org.sourceanalysis.app.analysis.inventory.SourcePreparationRequest(
            org.sourceanalysis.app.analysis.inventory.SourcePreparationOperation.NEW,
            new org.sourceanalysis.app.analysis.inventory.DirectorySourceOrigin(
                "fixture.invalid/configured-ontology", sourceRoot.toRealPath()),
            null,
            List.of(),
            List.of(),
            List.of(),
            new org.sourceanalysis.app.analysis.inventory.SourcePreparationLimits(20, 1_000_000),
            new ArtifactReference(
                policies.reference().artifactId(), policies.reference().sha256()));
    var result =
        new org.sourceanalysis.app.analysis.inventory.SourcePreparationResult(
            org.sourceanalysis.app.analysis.inventory.SourcePreparationResult.InspectionStatus
                .COMPLETED,
            true,
            entries,
            List.of(),
            List.of(),
            List.of());
    var capture =
        new org.sourceanalysis.app.capture.preparation.CapturedSourcePreparation(
            request,
            result,
            entry -> {
              byte[] bytes = sourceFiles.get(entry.relativePath());
              if (bytes == null) throw new IOException("missing fixture bytes: " + entry.relativePath());
              return new java.io.ByteArrayInputStream(bytes);
            },
            new org.sourceanalysis.app.capture.preparation.SourcePreparationToolIdentity(
                "verified-source-inventory/v3",
                "fixture",
                Sha256Digest.parse(sha256("configured-source-fixture".getBytes(StandardCharsets.UTF_8))),
                "fixture-vendor",
                "fixture-java",
                null));
    var saved =
        new org.sourceanalysis.app.analysis.inventory.SourcePreparationPublisher(
                modules,
                steps,
                new org.sourceanalysis.app.capture.preparation.PreparedSourceArchive(archiveRoot),
                policies)
            .publish(AnalysisRunId.parse("analysis-run:" + "0".repeat(64)), capture);
    return org.sourceanalysis.app.runtime.SelectedSourceBasisProjector.fromPrepared(saved);
  }

  private static String sha256(byte[] value) {
    try {
      return HexFormat.of()
          .formatHex(java.security.MessageDigest.getInstance("SHA-256").digest(value));
    } catch (java.security.NoSuchAlgorithmException impossible) {
      throw new AssertionError(impossible);
    }
  }
}
