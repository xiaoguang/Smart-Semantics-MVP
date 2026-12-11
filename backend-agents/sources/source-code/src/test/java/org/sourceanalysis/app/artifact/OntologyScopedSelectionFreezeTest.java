package org.sourceanalysis.app.artifact;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.io.IOException;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyTaskPlanner;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUseKind;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUseMaterials;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUseScopeSelection;
import org.sourceanalysis.app.analysis.interpretation.ontology.UseTaskManifest;
import org.sourceanalysis.app.adapter.cli.SourceAnalysisCli;
import org.sourceanalysis.app.runtime.AnalysisRunRequest;
import org.sourceanalysis.app.runtime.OntologyRuntimeCodec;
import org.sourceanalysis.app.runtime.OntologyRunInputs;
import org.sourceanalysis.app.runtime.OntologyUseExecutionContext;
import org.sourceanalysis.app.runtime.PersistedAnalysisRunRequest;
import org.sourceanalysis.app.runtime.PersistedOntologyRunExecutor;
import org.sourceanalysis.app.runtime.modeljob.PrivateModelJobResultStore;
import org.sourceanalysis.app.runtime.modeljob.PrivateModelJobResultStore.ReadingBudgetBinding;

/** Direct RED contracts for page-scoped ontology selection and its versioned freeze. */
class OntologyScopedSelectionFreezeTest {

  private static final ObjectMapper JSON = new ObjectMapper();
  private static final CanonicalJsonCodec CODEC = new CanonicalJsonCodec();
  private static final String FRONTEND_REGISTERED = "FRONTEND_REGISTERED";
  private static final String TEST_RUN_ID =
      "analysis-run:0123456789abcdef0123456789abcdef0123456789abcdef0123456789abcdef";

  @TempDir Path temporaryDirectory;

  @org.junit.jupiter.api.BeforeEach
  void usePhysicalTemporaryDirectory() throws IOException {
    temporaryDirectory = temporaryDirectory.toRealPath();
  }

  @Test
  void legacyStartKeepsStrictV7AndV8AndRejectsScopedOrEmptyLegacySelection() throws Exception {
    OntologyConfiguredEntryTest.ConfigFixture fixture =
        OntologyConfiguredEntryTest.ConfigFixture.createComplete(
            temporaryDirectory.resolve("legacy-round-trip"));
    Invocation start = invoke(fixture.configFile(), "start", "--target", "ontology-single");

    assertThat(start.exitCode()).isZero();
    ObjectNode request = findSchema(fixture.runStore(), "analysis-run-request-v7");
    ObjectNode frozen =
        findSchema(fixture.configFile().getParent().resolve("journal"), "model-job-execution-config-v8");
    assertThat(request.path("schemaVersion").asText()).isEqualTo("analysis-run-request-v7");
    assertThat(frozen.path("schemaVersion").asText())
        .isEqualTo("model-job-execution-config-v8");
    assertThat(request.path("ontologyInputs").has("scopeSelection")).isFalse();

    OntologyRuntimeCodec codec = new OntologyRuntimeCodec();
    AnalysisRunRequest reopened = codec.requestFromJson(request);
    ObjectNode encoded = codec.requestJson(reopened);
    assertThat(encoded.path("schemaVersion").asText()).isEqualTo("analysis-run-request-v7");
    assertThat(CODEC.encodeCanonical(encoded).copyToByteArray())
        .containsExactly(CODEC.encodeCanonical(request).copyToByteArray());

    ObjectNode injectedScope = request.deepCopy();
    injectedScope
        .with("ontologyInputs")
        .putObject("scopeSelection")
        .put("mode", FRONTEND_REGISTERED)
        .put("receiptSha256", "a".repeat(64))
        .putNull("readingKind")
        .putArray("prerequisiteRuns");
    assertThatThrownBy(() -> codec.requestFromJson(injectedScope))
        .isInstanceOf(IllegalArgumentException.class);

    OntologyConfiguredEntryTest.ConfigFixture emptyFixture =
        OntologyConfiguredEntryTest.ConfigFixture.createComplete(
            temporaryDirectory.resolve("legacy-empty-selection"));
    ObjectNode emptyConfig = emptyFixture.config().deepCopy();
    emptyConfig.with("ontology").putArray("selectedSingleTaskRefs");
    write(emptyFixture.configFile(), emptyConfig);

    Invocation emptyStart =
        invoke(emptyFixture.configFile(), "start", "--target", "ontology-single");
    assertThat(emptyStart.exitCode()).isNotZero();
    assertThat(emptyStart.errors()).contains("SOURCE_ANALYSIS_FAILED");
    assertThat(Files.exists(emptyFixture.providerInvocationMarker())).isFalse();
    assertThat(schemaDocuments(emptyFixture.runStore(), "analysis-run-request-v7")).isEmpty();
  }

  @Test
  void v8CodecRequiresClosedScopeAndPreservesUseTaskRefAndReceiptHash() throws Exception {
    OntologyConfiguredEntryTest.ConfigFixture fixture =
        OntologyConfiguredEntryTest.ConfigFixture.createComplete(
            temporaryDirectory.resolve("v8-codec"));
    Invocation start = invoke(fixture.configFile(), "start", "--target", "ontology-single");
    assertThat(start.exitCode()).isZero();

    ObjectNode v7 = findSchema(fixture.runStore(), "analysis-run-request-v7");
    ObjectNode oldFrozen =
        findSchema(fixture.configFile().getParent().resolve("journal"), "model-job-execution-config-v8");
    String useTaskRef =
        oldFrozen
            .path("useExecution")
            .path("useManifest")
            .path("tasks")
            .path(0)
            .path("taskRef")
            .asText();
    assertThat(useTaskRef).isNotBlank();

    ObjectNode v8 = v7.deepCopy();
    v8.put("schemaVersion", "analysis-run-request-v8");
    ObjectNode inputs = v8.with("ontologyInputs");
    inputs.putArray("selectedTaskRefs").add(useTaskRef);
    inputs
        .putObject("scopeSelection")
        .put("mode", FRONTEND_REGISTERED)
        .put("receiptSha256", "b".repeat(64))
        .putNull("readingKind")
        .putArray("prerequisiteRuns");

    OntologyRuntimeCodec codec = new OntologyRuntimeCodec();
    AnalysisRunRequest decoded = codec.requestFromJson(v8);
    assertThat(decoded.ontologyInputs().selectedTaskRefs()).containsExactly(useTaskRef);
    ObjectNode roundTripped = codec.requestJson(decoded);
    assertThat(roundTripped.path("schemaVersion").asText())
        .isEqualTo("analysis-run-request-v8");
    assertThat(roundTripped.path("ontologyInputs").path("selectedTaskRefs"))
        .extracting(JsonNode::asText)
        .containsExactly(useTaskRef);
    assertThat(roundTripped.path("ontologyInputs").path("scopeSelection").path("mode").asText())
        .isEqualTo(FRONTEND_REGISTERED);
    assertThat(
            roundTripped
                .path("ontologyInputs")
                .path("scopeSelection")
                .path("receiptSha256")
                .asText())
        .isEqualTo("b".repeat(64));
    JsonNode roundTrippedScope = roundTripped.path("ontologyInputs").path("scopeSelection");
    assertThat(fieldNames(roundTrippedScope))
        .containsExactlyInAnyOrder("mode", "receiptSha256", "readingKind", "prerequisiteRuns");
    assertThat(roundTrippedScope.path("readingKind").isNull()).isTrue();
    assertThat(roundTrippedScope.path("prerequisiteRuns")).isEmpty();
    assertThat(CODEC.encodeCanonical(roundTripped).copyToByteArray())
        .containsExactly(CODEC.encodeCanonical(v8).copyToByteArray());

    ObjectNode missingScope = v8.deepCopy();
    missingScope.with("ontologyInputs").remove("scopeSelection");
    assertThatThrownBy(() -> codec.requestFromJson(missingScope))
        .isInstanceOf(IllegalArgumentException.class);

    ObjectNode unknownField = v8.deepCopy();
    unknownField.with("ontologyInputs").put("unexpected", true);
    assertThatThrownBy(() -> codec.requestFromJson(unknownField))
        .isInstanceOf(IllegalArgumentException.class);

    ObjectNode missingReadingKind = v8.deepCopy();
    missingReadingKind.with("ontologyInputs").with("scopeSelection").remove("readingKind");
    assertThatThrownBy(() -> codec.requestFromJson(missingReadingKind))
        .isInstanceOf(IllegalArgumentException.class);

    ObjectNode unknownReadingKind = v8.deepCopy();
    unknownReadingKind.with("ontologyInputs").with("scopeSelection").put("readingKind", "UNKNOWN");
    assertThatThrownBy(() -> codec.requestFromJson(unknownReadingKind))
        .isInstanceOf(IllegalArgumentException.class);

    ObjectNode unknownScopeField = v8.deepCopy();
    unknownScopeField.with("ontologyInputs").with("scopeSelection").put("unexpected", true);
    assertThatThrownBy(() -> codec.requestFromJson(unknownScopeField))
        .isInstanceOf(IllegalArgumentException.class);

    ObjectNode missingPrerequisites = v8.deepCopy();
    missingPrerequisites.with("ontologyInputs").with("scopeSelection").remove("prerequisiteRuns");
    assertThatThrownBy(() -> codec.requestFromJson(missingPrerequisites))
        .isInstanceOf(IllegalArgumentException.class);

    ObjectNode unknownPrerequisiteShape = v8.deepCopy();
    unknownPrerequisiteShape
        .with("ontologyInputs")
        .with("scopeSelection")
        .put("prerequisiteRuns", true);
    assertThatThrownBy(() -> codec.requestFromJson(unknownPrerequisiteShape))
        .isInstanceOf(IllegalArgumentException.class);

    ObjectNode emptyScopedSingle = v8.deepCopy();
    emptyScopedSingle.with("ontologyInputs").putArray("selectedTaskRefs");
    assertThatThrownBy(() -> codec.requestFromJson(emptyScopedSingle))
        .isInstanceOf(IllegalArgumentException.class);
  }

  @Test
  void scopedBindingCanonicalAffectedRefsAreSortedUniqueAndInsideFullSelection()
      throws Exception {
    PlannedPageSelection planned = actualPageSelectionAndManifest();
    OntologyUseScopeSelection selection = planned.selection();
    List<String> finalRefs = selection.taskRefs().stream().sorted().toList();
    assertThat(finalRefs).hasSizeGreaterThan(1);
    List<String> affected = List.of(finalRefs.get(0));

    Object selected = scopedBinding(selection, List.of(), finalRefs, affected);
    assertThat(affectedTaskRefs(selected)).containsExactlyElementsOf(affected);
    assertThatThrownBy(
            () ->
                scopedBinding(
                    selection,
                    List.of(),
                    finalRefs,
                    List.of(finalRefs.get(1), finalRefs.get(0))))
        .as("affected task refs are canonical sorted input")
        .isInstanceOf(IllegalArgumentException.class);
    assertThatThrownBy(
            () ->
                scopedBinding(
                    selection,
                    List.of(),
                    finalRefs,
                    List.of(finalRefs.get(0), finalRefs.get(0))))
        .as("affected task refs are unique")
        .isInstanceOf(IllegalArgumentException.class);
    assertThatThrownBy(
            () ->
                scopedBinding(
                    selection,
                    List.of(),
                    finalRefs,
                    List.of("ontology-use-unknown-neutral-task")))
        .as("unknown and out-of-scope refs cannot enter the bound affected stage")
        .isInstanceOf(IllegalArgumentException.class);
    String knownButOutside =
        planned.manifest().tasks().stream()
            .map(UseTaskManifest.Task::taskRef)
            .filter(taskRef -> !finalRefs.contains(taskRef))
            .findFirst()
            .orElseThrow(
                () ->
                    new AssertionError(
                        "neutral fixture must include a real task outside the selected closure"));
    assertThatThrownBy(
            () ->
                scopedBinding(
                    selection, List.of(), finalRefs, List.of(knownButOutside)))
        .as("a known generated task outside the frozen closure is also out of scope")
        .isInstanceOf(IllegalArgumentException.class);
  }

  @Test
  void historicalScopedBindingConstructorsKeepEmptyAffectedTaskSentinel() throws Exception {
    OntologyUseScopeSelection selection = actualPageSelection();
    List<String> finalRefs = selection.taskRefs().stream().sorted().toList();
    String receiptSha256 = "a".repeat(64);
    OntologyUseExecutionContext.ScopedBinding sixArgumentBinding =
        new OntologyUseExecutionContext.ScopedBinding(
            selection, List.of(), finalRefs, null, receiptSha256, null);
    OntologyUseExecutionContext.ScopedBinding fiveArgumentBinding =
        new OntologyUseExecutionContext.ScopedBinding(
            selection, List.of(), finalRefs, null, receiptSha256);

    assertThat(affectedTaskRefs(sixArgumentBinding)).isEmpty();
    assertThat(affectedTaskRefs(fiveArgumentBinding)).isEmpty();
  }

  @Test
  void separatedReadingBindingRequiresTheSemanticUnchangedScope() throws Exception {
    OntologyUseScopeSelection selection = actualPageSelection();
    List<String> refs = selection.taskRefs().stream().sorted().toList();
    String readingRule = "ontology-model-reading-with-shared-navigation";
    String validationRule = "ontology-use-validation-v2";
    var binding = new OntologyUseExecutionContext.ScopedBinding(
        selection, List.of(), refs, null, "a".repeat(64), null, List.of(),
        "ontology-use-reference-v3-corroboration-v1", readingRule, validationRule, true);
    assertThat(binding.modelEvidenceProjection()).isEqualTo(readingRule);
    assertThat(binding.semanticPublication()).isTrue();
    assertThatThrownBy(() -> new OntologyUseExecutionContext.ScopedBinding(
        selection, List.of(), refs, null, "a".repeat(64), null, List.of(refs.get(0)),
        "ontology-use-reference-v3-corroboration-v1", readingRule, validationRule, true))
        .isInstanceOf(IllegalArgumentException.class);
    assertThatThrownBy(() -> new OntologyUseExecutionContext.ScopedBinding(
        selection, List.of(), refs, null, "a".repeat(64), null, List.of(),
        "ontology-use-reference-v3-corroboration-v1", readingRule, validationRule, false))
        .isInstanceOf(IllegalArgumentException.class);
    assertThatThrownBy(() -> new OntologyUseExecutionContext.ScopedBinding(
        selection, List.of(), refs, null, "a".repeat(64), null, List.of(),
        "ontology-use-reference-v3-corroboration-v1", "unknown-reading-rule", validationRule, true))
        .isInstanceOf(IllegalArgumentException.class);
  }

  @Test
  void configuredStartParserAcceptsRepeatedAffectedTaskRefsAsASeparateFilter() throws Exception {
    List<String> finalRefs = actualPageSelection().taskRefs().stream().sorted().toList();
    assertThat(finalRefs).hasSizeGreaterThan(1);
    List<String> affected = List.of(finalRefs.get(0), finalRefs.get(1));

    Object parsed =
        parseConfiguredArguments(
            "start",
            "--target",
            "ontology-catalog",
            "--scope",
            "frontend-registered",
            "--max-starts",
            "10",
            "--affected-task-ref",
            affected.get(1),
            "--affected-task-ref",
            affected.get(0));

    assertThat(affectedTaskRefs(parsed)).containsExactlyElementsOf(affected);
  }

  @Test
  void artifactTaskRefRemainsArtifactOnlyAndIsNotAnAffectedStartFilter() throws Exception {
    String selectedTaskRef = "ontology-use-neutral-artifact-task";
    Object artifact =
        parseConfiguredArguments(
            "artifact",
            "--run",
            TEST_RUN_ID,
            "--key",
            "ONTOLOGY_TASK_RESULT",
            "--max-bytes",
            "1000",
            "--task-ref",
            selectedTaskRef);
    assertThat(recordComponent(artifact, "taskRef", String.class)).isEqualTo(selectedTaskRef);
    assertThat(affectedTaskRefs(artifact)).isEmpty();

    assertThatThrownBy(
            () ->
                parseConfiguredArguments(
                    "start",
                    "--target",
                    "ontology-catalog",
                    "--scope",
                    "frontend-registered",
                    "--max-starts",
                    "10",
                    "--task-ref",
                    selectedTaskRef))
        .isInstanceOf(IllegalArgumentException.class);
  }

  @Test
  void frontendRegisteredStartFreezesFinalUseRefsAndClosedV12Orchestration() throws Exception {
    OntologyConfiguredEntryTest.ConfigFixture fixture =
        OntologyConfiguredEntryTest.ConfigFixture.createComplete(
            temporaryDirectory.resolve("frontend-registered"));
    ObjectNode config = fixture.config().deepCopy();
    ObjectNode ontology = config.with("ontology");
    ontology.putArray("selectedSingleTaskRefs");
    ontology.putArray("selectedPairTaskRefs");
    write(fixture.configFile(), config);
    String includedEntry = EntryEvidenceCanonicalStoreContractTest.entryIds(2).get(0);

    Invocation start =
        invoke(
            fixture.configFile(),
            "start",
            "--target",
            "ontology-single",
            "--scope",
            "frontend-registered",
            "--service-tier",
            "fast",
            "--include-entry",
            includedEntry,
            "--max-starts",
            "10");

    assertThat(start.exitCode()).as(start.errors()).isZero();
    ObjectNode request = findSchema(fixture.runStore(), "analysis-run-request-v8");
    ObjectNode frozen =
        findSchema(fixture.configFile().getParent().resolve("journal"), "model-job-execution-config-v12");
    assertThat(schemaDocuments(fixture.configFile().getParent().resolve("journal"), "model-job-execution-config-v12"))
        .hasSize(1);
    assertThat(Files.exists(fixture.providerInvocationMarker())).isFalse();

    JsonNode requestInputs = request.path("ontologyInputs");
    List<String> selectedRefs = textValues(requestInputs.path("selectedTaskRefs"));
    assertThat(selectedRefs).isNotEmpty();
    JsonNode scopeSelection = requestInputs.path("scopeSelection");
    assertThat(scopeSelection.path("mode").asText()).isEqualTo(FRONTEND_REGISTERED);
    String receiptSha = scopeSelection.path("receiptSha256").asText();
    assertThat(receiptSha).matches("[0-9a-f]{64}");

    JsonNode useExecution = frozen.path("useExecution");
    assertThat(useExecution.isObject()).isTrue();
    assertThat(frozen.path("refinementExecution").isNull()).isTrue();
    assertThat(textValues(useExecution.path("expandedTaskRefs")))
        .containsExactlyInAnyOrderElementsOf(selectedRefs);

    JsonNode orchestration = frozen.path("orchestration");
    assertThat(fieldNames(orchestration))
        .containsExactlyInAnyOrder(
            "scope", "readingKind", "prerequisiteRuns", "modelProtocol", "budget", "identity");
    JsonNode scope = orchestration.path("scope");
    assertThat(fieldNames(scope))
        .containsExactlyInAnyOrder(
            "mode",
            "includeEntryIds",
            "explicitLegacyTaskRefs",
            "receipt",
            "selectedTaskRefsSha256");
    assertThat(scope.path("mode").asText()).isEqualTo(FRONTEND_REGISTERED);
    assertThat(fieldNames(requestInputs.path("scopeSelection")))
        .containsExactlyInAnyOrder("mode", "receiptSha256", "readingKind", "prerequisiteRuns");
    assertThat(scopeSelection.path("readingKind").isNull()).isTrue();
    assertThat(scopeSelection.path("prerequisiteRuns")).isEmpty();
    assertThat(textValues(scope.path("includeEntryIds"))).containsExactly(includedEntry);
    assertThat(scope.path("explicitLegacyTaskRefs").isArray()).isTrue();
    assertThat(scope.path("receipt").path("schemaVersion").asText())
        .isEqualTo("ontology-use-scope-selection-v1");
    assertThat(textValues(scope.path("receipt").path("additionalEntryIds")))
        .contains(includedEntry);
    assertThat(textValues(scope.path("receipt").path("entryIds"))).contains(includedEntry);
    assertThat(textValues(scope.path("receipt").path("taskRefs")))
        .containsExactlyInAnyOrderElementsOf(selectedRefs);
    assertThat(scope.path("selectedTaskRefsSha256").asText())
        .isEqualTo(sha256(CODEC.encodeCanonical(requestInputs.path("selectedTaskRefs")).copyToByteArray()));
    assertThat(sha256(CODEC.encodeCanonical(scope.path("receipt")).copyToByteArray()))
        .isEqualTo(receiptSha);

    JsonNode useManifest = useExecution.path("useManifest");
    Set<String> manifestTaskRefs = new TreeSet<>(textValues(useManifest.path("tasks"), "taskRef"));
    assertThat(manifestTaskRefs).containsAll(selectedRefs);

    assertThat(orchestration.path("readingKind").isNull()).isTrue();
    assertThat(orchestration.path("modelProtocol").asText())
        .isEqualTo("urn:sourceanalysis:ontology-local-response-v1");
    assertThat(orchestration.path("prerequisiteRuns").isArray()).isTrue();
    assertThat(orchestration.path("prerequisiteRuns")).isEmpty();

    JsonNode executionBinding = useExecution.path("executionBinding");
    assertThat(executionBinding.path("serviceTier").asText()).isEqualTo("fast");
    assertThat(orchestration.path("identity").path("executionBindingSha256").asText())
        .isEqualTo(sha256(CODEC.encodeCanonical(executionBinding).copyToByteArray()));

    JsonNode budget = orchestration.path("budget");
    assertThat(fieldNames(budget))
        .containsExactlyInAnyOrder(
            "maxStarts",
            "maxConcurrency",
            "quotaScope",
            "cohortId",
            "sourceBasisSha256",
            "completeGeneratedEntryIds",
            "cohortMaxConcurrency");
    assertThat(budget.path("maxStarts").asInt()).isEqualTo(10);
    assertThat(budget.path("maxConcurrency").asInt())
        .isEqualTo(fixture.config().path("modelJobs").path("maxConcurrentJobs").asInt());
    assertThat(budget.path("quotaScope").asText())
        .isEqualTo(fixture.config().path("modelJobs").path("provider").path("quotaScope").asText());
    AnalysisRunRequest savedRequest = new OntologyRuntimeCodec().requestFromJson(request);
    List<String> completeEntryIds =
        textValues(scope.path("receipt").path("entryIds")).stream().sorted().toList();
    String sourceBasisSha256 =
        sha256(
            CODEC
                .encodeCanonical(
                    OntologyRuntimeCodec.encodeSelectedSourceBasis(
                        savedRequest.selectedSourceBasis()))
                .copyToByteArray());
    ReadingBudgetBinding expectedBudget =
        new PrivateModelJobResultStore(
                fixture.configFile().getParent().resolve("journal"),
                AnalysisRunId.parse(runId(start)),
                "ontology-single-entry")
            .bindOntologyReadingBudget(sourceBasisSha256, completeEntryIds, 10, 8);
    assertThat(budget.path("cohortId").asText()).isEqualTo(expectedBudget.cohortId());
    assertThat(budget.path("sourceBasisSha256").asText()).isEqualTo(sourceBasisSha256);
    assertThat(textValues(budget.path("completeGeneratedEntryIds")))
        .containsExactlyElementsOf(completeEntryIds);
    assertThat(budget.path("cohortMaxConcurrency").asInt()).isEqualTo(8);

    JsonNode identity = orchestration.path("identity");
    assertThat(fieldNames(identity))
        .containsExactlyInAnyOrder(
            "sourceKey",
            "materialFingerprint",
            "useManifestSha256",
            "scopeReceiptSha256",
            "executionBindingSha256");
    assertThat(identity.path("sourceKey").asText()).isEqualTo(useManifest.path("sourceKey").asText());
    assertThat(identity.path("materialFingerprint").asText())
        .isEqualTo(useManifest.path("materialFingerprint").asText());
    assertThat(identity.path("useManifestSha256").asText())
        .isEqualTo(sha256(CODEC.encodeCanonical(useManifest).copyToByteArray()));
    assertThat(identity.path("scopeReceiptSha256").asText()).isEqualTo(receiptSha);
    assertThat(identity.path("executionBindingSha256").asText())
        .isEqualTo(
            sha256(CODEC.encodeCanonical(useExecution.path("executionBinding")).copyToByteArray()));
  }

  @Test
  void affectedLocalStartQueuesV16AndPreservesTheFullFrontendSelection() throws Exception {
    String includedEntry = EntryEvidenceCanonicalStoreContractTest.entryIds(2).get(0);
    OntologyConfiguredEntryTest.ConfigFixture fixture =
        frontendRegisteredFixture(temporaryDirectory.resolve("affected-freeze-positive"));
    Invocation baselineStart = startFrontendRegistered(fixture, includedEntry);
    assertThat(baselineStart.exitCode()).as(baselineStart.errors()).isZero();
    assertThat(Files.exists(fixture.providerInvocationMarker())).isFalse();

    ObjectNode baselineRequest =
        findSchema(fixture.runStore(), "analysis-run-request-v8");
    ObjectNode baselineFrozen =
        frozenFor(
            fixture.configFile().getParent().resolve("journal"),
            new OntologyRuntimeCodec().requestFromJson(baselineRequest));
    List<String> fullSelectedRefs =
        textValues(baselineRequest.path("ontologyInputs").path("selectedTaskRefs"));
    JsonNode baselineUseExecution = baselineFrozen.path("useExecution");
    List<String> fullExpandedRefs =
        textValues(baselineUseExecution.path("expandedTaskRefs"));
    String affectedLocalRef =
        selectedManifestTask(
            baselineUseExecution.path("useManifest"), Set.copyOf(fullSelectedRefs), "LOCAL");

    Invocation filteredStart =
        startFrontendRegistered(fixture, includedEntry, affectedLocalRef);

    assertThat(filteredStart.exitCode()).as(filteredStart.errors()).isZero();
    assertThat(filteredStart.output()).contains("lifecycleState=QUEUED");
    assertThat(Files.exists(fixture.providerInvocationMarker())).isFalse();
    ObjectNode filteredFrozen =
        findSchema(
            fixture.configFile().getParent().resolve("journal"),
            "model-job-execution-config-v16");
    ObjectNode filteredRequest =
        requestForFrozenConfig(fixture.runStore(), "analysis-run-request-v8", filteredFrozen);

    assertThat(filteredFrozen.path("selectedScope"))
        .isEqualTo(baselineFrozen.path("selectedScope"));
    assertThat(filteredFrozen.path("useExecution").path("expandedTaskRefs"))
        .isEqualTo(baselineFrozen.path("useExecution").path("expandedTaskRefs"));
    assertThat(filteredFrozen.path("useExecution").path("expandedTaskRefs"))
        .extracting(JsonNode::asText)
        .containsExactlyElementsOf(fullExpandedRefs);
    assertThat(filteredFrozen.at("/orchestration/scope/receipt"))
        .isEqualTo(baselineFrozen.at("/orchestration/scope/receipt"));
    assertThat(
            textValues(
                filteredFrozen.at("/orchestration/scope/affectedTaskRefs")))
        .containsExactly(affectedLocalRef);
    assertThat(
            filteredRequest.path("ontologyInputs").path("selectedTaskRefs"))
        .isEqualTo(baselineRequest.path("ontologyInputs").path("selectedTaskRefs"));
    assertThat(
            filteredRequest.path("ontologyInputs").path("scopeSelection"))
        .isEqualTo(baselineRequest.path("ontologyInputs").path("scopeSelection"));
  }

  @Test
  void affectedStartRejectsGeneratedOutOfScopeAndNonLocalTaskRefsBeforeProvider() throws Exception {
    String includedEntry = EntryEvidenceCanonicalStoreContractTest.entryIds(2).get(0);
    OntologyConfiguredEntryTest.ConfigFixture fixture =
        frontendRegisteredFixture(temporaryDirectory.resolve("affected-freeze-invalid"));
    Invocation baselineStart = startFrontendRegistered(fixture, includedEntry);
    assertThat(baselineStart.exitCode()).as(baselineStart.errors()).isZero();

    ObjectNode request = findSchema(fixture.runStore(), "analysis-run-request-v8");
    ObjectNode frozen =
        frozenFor(
            fixture.configFile().getParent().resolve("journal"),
            new OntologyRuntimeCodec().requestFromJson(request));
    Set<String> selectedRefs =
        Set.copyOf(textValues(request.path("ontologyInputs").path("selectedTaskRefs")));
    JsonNode manifest = frozen.path("useExecution").path("useManifest");
    String outsideLocalRef = manifestTaskOutsideSelection(manifest, selectedRefs, "LOCAL");
    String nonLocalRef = manifestTaskOfKind(manifest, "NON_LOCAL");
    assertThat(selectedRefs).doesNotContain(outsideLocalRef, nonLocalRef);

    for (String rejectedRef : List.of(outsideLocalRef, nonLocalRef)) {
      Invocation rejected = startFrontendRegistered(fixture, includedEntry, rejectedRef);
      assertThat(rejected.exitCode()).as(rejected.errors()).isNotZero();
      assertThat(rejected.output()).isBlank();
      assertThat(Files.exists(fixture.providerInvocationMarker())).isFalse();
    }
    assertThat(
            schemaDocuments(
                fixture.configFile().getParent().resolve("journal"),
                "model-job-execution-config-v16"))
        .isEmpty();
  }

  @Test
  void scopedLocalStartAndQueuedInspectUseFiniteJsonWithoutProvider() throws Exception {
    Path root = temporaryDirectory.resolve("scoped-command-json");
    OntologyConfiguredEntryTest.ConfigFixture fixture =
        OntologyConfiguredEntryTest.ConfigFixture.createComplete(root);
    ObjectNode config = fixture.config().deepCopy();
    config.with("ontology").putArray("selectedSingleTaskRefs");
    config.with("ontology").putArray("selectedPairTaskRefs");
    write(fixture.configFile(), config);
    String includedEntry = EntryEvidenceCanonicalStoreContractTest.entryIds(2).get(0);

    Invocation start =
        invoke(
            fixture.configFile(),
            "start",
            "--target",
            "ontology-single",
            "--scope",
            "frontend-registered",
            "--include-entry",
            includedEntry,
            "--max-starts",
            "10",
            "--format",
            "json");
    assertThat(start.exitCode()).as(start.errors()).isZero();
    JsonNode started = commandResult(start);
    assertThat(started.path("schemaVersion").asText())
        .isEqualTo("source-analysis-command-result-v1");
    assertThat(started.path("operation").asText()).isEqualTo("start");
    assertThat(started.path("stage").asText()).isEqualTo("LOCAL");
    assertThat(started.path("lifecycleState").asText()).isEqualTo("QUEUED");
    String runId = started.path("runId").asText();
    assertThat(runId).isNotBlank();
    assertUnknownCommandResultState(started);
    assertThat(Files.exists(fixture.providerInvocationMarker())).isFalse();

    Invocation inspect =
        invoke(
            fixture.configFile(),
            "inspect",
            "--run",
            runId,
            "--format",
            "json");
    assertThat(inspect.exitCode()).as(inspect.errors()).isZero();
    JsonNode inspected = commandResult(inspect);
    assertThat(inspected.path("schemaVersion").asText())
        .isEqualTo("source-analysis-command-result-v1");
    assertThat(inspected.path("operation").asText()).isEqualTo("inspect");
    assertThat(inspected.path("stage").asText()).isEqualTo("LOCAL");
    assertThat(inspected.path("runId").asText()).isEqualTo(runId);
    assertThat(inspected.path("lifecycleState").asText()).isEqualTo("QUEUED");
    assertUnknownCommandResultState(inspected);
    assertThat(Files.exists(fixture.providerInvocationMarker())).isFalse();
  }

  @Test
  void scopedStartRejectsUnsupportedFormatBeforeProvider() throws Exception {
    Path root = temporaryDirectory.resolve("scoped-invalid-format");
    OntologyConfiguredEntryTest.ConfigFixture fixture =
        OntologyConfiguredEntryTest.ConfigFixture.createComplete(root);
    String includedEntry = EntryEvidenceCanonicalStoreContractTest.entryIds(2).get(0);

    Invocation invalid =
        invoke(
            fixture.configFile(),
            "start",
            "--target",
            "ontology-single",
            "--scope",
            "frontend-registered",
            "--include-entry",
            includedEntry,
            "--max-starts",
            "10",
            "--format",
            "yaml");
    assertThat(invalid.exitCode()).isEqualTo(2);
    assertThat(invalid.output()).isBlank();
    assertThat(invalid.errors()).contains("SOURCE_ANALYSIS_FAILED");
    assertThat(Files.exists(fixture.providerInvocationMarker())).isFalse();
    assertThat(schemaDocuments(root.resolve("journal"), "model-job-execution-config-v12"))
        .isEmpty();
  }

  @Test
  void v12ScopedReadingBudgetFreezesStoreCohortAndRejectsOuterArtifactTamper() throws Exception {
    OntologyConfiguredEntryTest.ConfigFixture fixture =
        OntologyConfiguredEntryTest.ConfigFixture.createComplete(
            temporaryDirectory.resolve("v12-reading-budget-freeze"));
    List<String> entries = EntryEvidenceCanonicalStoreContractTest.entryIds(2);
    ObjectNode config = fixture.config().deepCopy();
    config.with("ontology").putArray("selectedSingleTaskRefs");
    config.with("ontology").putArray("selectedPairTaskRefs");
    setModelConcurrency(config, 6);
    write(fixture.configFile(), config);
    // The existing helper supplies the v4 LOCAL policies needed for an unmodified preflight;
    // this test does not execute a Provider.
    OntologyUseConfiguredRuntimeTest.addScopedStep06V4OutputPolicies(fixture.configFile());

    Invocation localStart =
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
    assertThat(localStart.exitCode()).as(localStart.errors()).isZero();
    assertThat(Files.exists(fixture.providerInvocationMarker())).isFalse();

    String localRun = runId(localStart);
    AnalysisRunRequest localRequest =
        new OntologyRuntimeCodec()
            .requestFromJson(findSchema(fixture.runStore(), "analysis-run-request-v8"));
    ObjectNode localFrozen = frozenFor(fixture.configFile().getParent().resolve("journal"), localRequest);
    JsonNode localBudget = localFrozen.path("orchestration").path("budget");
    List<String> completeEntryIds =
        textValues(localFrozen.path("orchestration").path("scope").path("receipt").path("entryIds"))
            .stream()
            .sorted()
            .toList();
    String sourceBasisSha256 = sourceBasisSha256(localRequest);
    ReadingBudgetBinding localBinding =
        new PrivateModelJobResultStore(
                fixture.configFile().getParent().resolve("journal"),
                AnalysisRunId.parse(localRun),
                "ontology-single-entry")
            .bindOntologyReadingBudget(sourceBasisSha256, completeEntryIds, 8, 8);

    assertThat(fieldNames(localBudget))
        .containsExactlyInAnyOrder(
            "maxStarts",
            "maxConcurrency",
            "quotaScope",
            "cohortId",
            "sourceBasisSha256",
            "completeGeneratedEntryIds",
            "cohortMaxConcurrency");
    assertThat(localBudget.path("maxStarts").asInt()).isEqualTo(8);
    assertThat(localBudget.path("maxConcurrency").asInt()).isEqualTo(6);
    assertThat(localBudget.path("quotaScope").asText())
        .isEqualTo(config.path("modelJobs").path("provider").path("quotaScope").asText());
    assertThat(localBudget.path("cohortId").asText()).isEqualTo(localBinding.cohortId());
    assertThat(localBudget.path("sourceBasisSha256").asText()).isEqualTo(sourceBasisSha256);
    assertThat(textValues(localBudget.path("completeGeneratedEntryIds")))
        .containsExactlyElementsOf(completeEntryIds)
        .containsExactlyInAnyOrderElementsOf(entries);
    assertThat(localBudget.path("cohortMaxConcurrency").asInt()).isEqualTo(8);

    Object configuration = configuredConfiguration(fixture.configFile());
    Object openedStores = configuredStores(configuration);
    try (AutoCloseable stores = (AutoCloseable) openedStores) {
      assertThat(
              configuredExecutor(
                  configuration, openedStores, localRequest, localRequest.ontologyInputs()))
          .isNotNull();

      Path frozenPath =
          fixture
              .configFile()
              .getParent()
              .resolve("journal")
              .resolve("ontology-configurations")
              .resolve(
                  localRequest.ontologyInputs().modelExecutionConfigurationRef().sha256().value()
                      + ".json");
      byte[] originalFrozenBytes = Files.readAllBytes(frozenPath);
      ObjectNode tamperedFrozen = localFrozen.deepCopy();
      tamperedFrozen.with("orchestration").with("budget").put("maxStarts", 7);
      Files.write(frozenPath, CODEC.encodeCanonical(tamperedFrozen).copyToByteArray());
      assertThat(sha256(Files.readAllBytes(frozenPath)))
          .as("this first tamper is rejected by the saved artifact's outer SHA")
          .isNotEqualTo(
              localRequest
                  .ontologyInputs()
                  .modelExecutionConfigurationRef()
                  .sha256()
                  .value());
      assertThatThrownBy(
              () ->
                  configuredExecutor(
                      configuration, openedStores, localRequest, localRequest.ontologyInputs()))
          .isInstanceOf(IllegalArgumentException.class);
      assertThat(Files.exists(fixture.providerInvocationMarker())).isFalse();
      Files.write(frozenPath, originalFrozenBytes);
    }

    Invocation computationStart =
        invoke(
            fixture.configFile(),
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
    AnalysisRunRequest computationRequest =
        reopenRequest(fixture.configFile(), computationRun).request();
    ObjectNode computationFrozen =
        frozenFor(fixture.configFile().getParent().resolve("journal"), computationRequest);
    assertThat(computationFrozen.path("orchestration").path("budget").path("cohortId").asText())
        .as("kind and run identity must not enter the shared cohort")
        .isEqualTo(localBinding.cohortId());
    assertThat(computationRun).isNotEqualTo(localRun);

    Invocation narrowedStart =
        invoke(
            fixture.configFile(),
            "start",
            "--target",
            "ontology-single",
            "--scope",
            "frontend-registered",
            "--include-entry",
            entries.get(0),
            "--max-starts",
            "8");
    assertThat(narrowedStart.exitCode()).as(narrowedStart.errors()).isZero();
    AnalysisRunRequest narrowedRequest =
        reopenRequest(fixture.configFile(), runId(narrowedStart)).request();
    ObjectNode narrowedFrozen =
        frozenFor(fixture.configFile().getParent().resolve("journal"), narrowedRequest);
    assertThat(narrowedFrozen.path("orchestration").path("budget").path("cohortId").asText())
        .as("a truthful complete-entry scope change must create a different cohort")
        .isNotEqualTo(localBinding.cohortId());

    ObjectNode raisedPoolConfig = (ObjectNode) JSON.readTree(Files.readString(fixture.configFile()));
    setModelConcurrency(raisedPoolConfig, 8);
    write(fixture.configFile(), raisedPoolConfig);
    Invocation raisedPoolStart =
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
    assertThat(raisedPoolStart.exitCode()).as(raisedPoolStart.errors()).isZero();
    AnalysisRunRequest raisedPoolRequest =
        reopenRequest(fixture.configFile(), runId(raisedPoolStart)).request();
    ObjectNode raisedPoolFrozen =
        frozenFor(fixture.configFile().getParent().resolve("journal"), raisedPoolRequest);
    assertThat(raisedPoolFrozen.path("orchestration").path("budget").path("maxConcurrency").asInt())
        .isEqualTo(8);
    assertThat(raisedPoolFrozen.path("orchestration").path("budget").path("cohortId").asText())
        .isEqualTo(localBinding.cohortId());
    Object changedConfiguration = configuredConfiguration(fixture.configFile());
    Object changedStores = configuredStores(changedConfiguration);
    try (AutoCloseable stores = (AutoCloseable) changedStores) {
      assertThatThrownBy(
              () ->
                  configuredExecutor(
                      changedConfiguration,
                      changedStores,
                      localRequest,
                      localRequest.ontologyInputs()))
          .as("an old v12 run still rejects effective-pool drift through sameCanonical")
          .isInstanceOf(IllegalArgumentException.class);
    }

    ObjectNode overCeilingConfig = (ObjectNode) JSON.readTree(Files.readString(fixture.configFile()));
    setModelConcurrency(overCeilingConfig, 9);
    write(fixture.configFile(), overCeilingConfig);
    Invocation overCeiling =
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
            "9");
    assertThat(overCeiling.exitCode()).isNotZero();
    assertThat(overCeiling.errors()).contains("SOURCE_ANALYSIS_FAILED");
    assertThat(Files.exists(fixture.providerInvocationMarker())).isFalse();
  }

  @Test
  void scopedStartAcceptsSmallBudgetAndRejectsEffectivePoolAboveItsCeilingBeforeProvider()
      throws Exception {
    Path root = temporaryDirectory.resolve("scoped-small-reading-budget");
    OntologyConfiguredEntryTest.ConfigFixture fixture =
        OntologyConfiguredEntryTest.ConfigFixture.createComplete(root);
    List<String> entries = EntryEvidenceCanonicalStoreContractTest.entryIds(2);
    ObjectNode config = fixture.config().deepCopy();
    config.with("ontology").putArray("selectedSingleTaskRefs");
    config.with("ontology").putArray("selectedPairTaskRefs");
    setModelConcurrency(config, 2);
    write(fixture.configFile(), config);
    OntologyUseConfiguredRuntimeTest.addScopedStep06V4OutputPolicies(fixture.configFile());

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
    assertThat(Files.exists(fixture.providerInvocationMarker())).isFalse();

    String run = runId(start);
    AnalysisRunRequest request =
        new OntologyRuntimeCodec()
            .requestFromJson(findSchema(fixture.runStore(), "analysis-run-request-v8"));
    ObjectNode frozen = frozenFor(root.resolve("journal"), request);
    JsonNode budget = frozen.path("orchestration").path("budget");
    assertThat(fieldNames(budget))
        .containsExactlyInAnyOrder(
            "maxStarts",
            "maxConcurrency",
            "quotaScope",
            "cohortId",
            "sourceBasisSha256",
            "completeGeneratedEntryIds",
            "cohortMaxConcurrency");
    assertThat(budget.path("maxStarts").asInt()).isEqualTo(2);
    assertThat(budget.path("maxConcurrency").asInt()).isEqualTo(2);
    assertThat(config.path("modelJobs").path("maxConcurrentJobs").asInt()).isEqualTo(2);
    assertThat(config.path("modelJobs").path("provider").path("maxConcurrentJobs").asInt())
        .isEqualTo(2);
    assertThat(budget.path("quotaScope").asText())
        .isEqualTo(config.path("modelJobs").path("provider").path("quotaScope").asText());

    String sourceBasisSha256 = sourceBasisSha256(request);
    List<String> completeEntryIds =
        textValues(frozen.path("orchestration").path("scope").path("receipt").path("entryIds"))
            .stream()
            .sorted()
            .toList();
    ReadingBudgetBinding expectedBinding =
        new PrivateModelJobResultStore(
                root.resolve("journal"), AnalysisRunId.parse(run), "ontology-single-entry")
            .bindOntologyReadingBudget(sourceBasisSha256, completeEntryIds, 2, 2);
    assertThat(budget.path("cohortId").asText()).isEqualTo(expectedBinding.cohortId());
    assertThat(budget.path("sourceBasisSha256").asText()).isEqualTo(sourceBasisSha256);
    assertThat(textValues(budget.path("completeGeneratedEntryIds")))
        .containsExactlyElementsOf(completeEntryIds)
        .containsExactlyInAnyOrderElementsOf(entries);
    assertThat(budget.path("cohortMaxConcurrency").asInt()).isEqualTo(2);

    ObjectNode raisedPoolConfig =
        (ObjectNode) JSON.readTree(Files.readString(fixture.configFile()));
    setModelConcurrency(raisedPoolConfig, 3);
    write(fixture.configFile(), raisedPoolConfig);
    Invocation raisedPool =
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
    assertThat(raisedPool.exitCode()).isNotZero();
    assertThat(raisedPool.output()).isBlank();
    assertThat(raisedPool.errors()).contains("SOURCE_ANALYSIS_FAILED");
    assertThat(Files.exists(fixture.providerInvocationMarker())).isFalse();
  }

  @Test
  void nonemptyLegacySingleRestrictionNarrowsPageCandidatesWithoutRewritingReceipt()
      throws Exception {
    OntologyConfiguredEntryTest.ConfigFixture fixture =
        OntologyConfiguredEntryTest.ConfigFixture.createComplete(
            temporaryDirectory.resolve("nonempty-legacy-single-restriction"));
    ObjectNode emptyLegacyConfig = fixture.config().deepCopy();
    emptyLegacyConfig.with("ontology").putArray("selectedSingleTaskRefs");
    emptyLegacyConfig.with("ontology").putArray("selectedPairTaskRefs");
    write(fixture.configFile(), emptyLegacyConfig);
    String includedEntry = EntryEvidenceCanonicalStoreContractTest.entryIds(2).get(0);
    String additionalIncludedEntry = EntryEvidenceCanonicalStoreContractTest.entryIds(2).get(1);

    Invocation fullStart =
        invoke(
            fixture.configFile(),
            "start",
            "--target",
            "ontology-single",
            "--scope",
            "frontend-registered",
            "--include-entry",
            includedEntry,
            "--include-entry",
            additionalIncludedEntry,
            "--max-starts",
            "10");
    assertThat(fullStart.exitCode()).as(fullStart.errors()).isZero();
    assertThat(Files.exists(fixture.providerInvocationMarker())).isFalse();

    AnalysisRunRequest fullRequest;
    ObjectNode fullFrozen;
    Object configuration = configuredConfiguration(fixture.configFile());
    Object openedStores = configuredStores(configuration);
    try (AutoCloseable stores = (AutoCloseable) openedStores) {
      RunStoreHandle store = recordComponent(openedStores, "store", RunStoreHandle.class);
      PersistedAnalysisRunRequest persisted =
          RunStoreBootstrap.reopenPersistedAnalysisRunRequest(
              store, AnalysisRunId.parse(runId(fullStart)));
      fullRequest = persisted.request();
      fullFrozen = frozenFor(fixture.configFile().getParent().resolve("journal"), fullRequest);
    }

    JsonNode fullScope = fullFrozen.path("orchestration").path("scope");
    ObjectNode fullReceipt = (ObjectNode) fullScope.path("receipt");
    Set<String> fullCandidateRefs = new TreeSet<>(textValues(fullReceipt.path("taskRefs")));
    Set<String> fullDirectRefs = new TreeSet<>(textValues(fullReceipt.path("directTaskRefs")));
    JsonNode useManifest = fullFrozen.path("useExecution").path("useManifest");
    JsonNode singleExpansions = useManifest.path("singleTaskExpansions");
    assertThat(singleExpansions.isArray()).isTrue();
    String selectedOldSingleRef = null;
    for (JsonNode expansion : singleExpansions) {
      Set<String> mappedRefs = new TreeSet<>(textValues(expansion.path("taskRefs")));
      Set<String> overlap = new TreeSet<>(mappedRefs);
      overlap.retainAll(fullDirectRefs);
      if (!overlap.isEmpty() && overlap.size() < fullDirectRefs.size()) {
        selectedOldSingleRef = expansion.path("oldTaskRef").asText();
        break;
      }
    }
    if (selectedOldSingleRef == null) {
      throw new AssertionError(
          "fixture limitation: no old SINGLE expansion overlaps but does not cover page direct candidates"
              + "; directCandidateCount="
              + fullDirectRefs.size()
              + ", singleExpansionCount="
              + singleExpansions.size());
    }

    ObjectNode narrowedConfig = emptyLegacyConfig.deepCopy();
    narrowedConfig.with("ontology").putArray("selectedSingleTaskRefs").add(selectedOldSingleRef);
    write(fixture.configFile(), narrowedConfig);

    Invocation narrowedStart =
        invoke(
            fixture.configFile(),
            "start",
            "--target",
            "ontology-single",
            "--scope",
            "frontend-registered",
            "--include-entry",
            includedEntry,
            "--include-entry",
            additionalIncludedEntry,
            "--max-starts",
            "10");
    assertThat(narrowedStart.exitCode()).as(narrowedStart.errors()).isZero();
    assertThat(Files.exists(fixture.providerInvocationMarker())).isFalse();

    AnalysisRunRequest narrowedRequest;
    ObjectNode narrowedFrozen;
    Object reopenedConfiguration = configuredConfiguration(fixture.configFile());
    Object reopenedStores = configuredStores(reopenedConfiguration);
    try (AutoCloseable stores = (AutoCloseable) reopenedStores) {
      RunStoreHandle store = recordComponent(reopenedStores, "store", RunStoreHandle.class);
      PersistedAnalysisRunRequest persisted =
          RunStoreBootstrap.reopenPersistedAnalysisRunRequest(
              store, AnalysisRunId.parse(runId(narrowedStart)));
      narrowedRequest = persisted.request();
      narrowedFrozen =
          frozenFor(fixture.configFile().getParent().resolve("journal"), narrowedRequest);
    }

    JsonNode narrowedScope = narrowedFrozen.path("orchestration").path("scope");
    assertThat(narrowedScope.path("receipt")).isEqualTo(fullReceipt);
    assertThat(fullRequest.ontologyInputs().scopeSelection().receiptSha256())
        .isEqualTo(sha256(CODEC.encodeCanonical(fullReceipt).copyToByteArray()));
    assertThat(narrowedRequest.ontologyInputs().scopeSelection().receiptSha256())
        .isEqualTo(fullRequest.ontologyInputs().scopeSelection().receiptSha256());
    assertThat(textValues(narrowedScope.path("explicitLegacyTaskRefs")))
        .containsExactly(selectedOldSingleRef);

    Set<String> finalRequestRefs =
        new TreeSet<>(narrowedRequest.ontologyInputs().selectedTaskRefs());
    Set<String> finalUseRefs =
        new TreeSet<>(textValues(narrowedFrozen.path("useExecution").path("expandedTaskRefs")));
    assertThat(finalRequestRefs)
        .isNotEmpty()
        .isSubsetOf(fullCandidateRefs)
        .isNotEqualTo(fullCandidateRefs);
    assertThat(finalUseRefs)
        .isNotEmpty()
        .isSubsetOf(fullCandidateRefs)
        .isNotEqualTo(fullCandidateRefs);
    assertThat(finalUseRefs).containsExactlyInAnyOrderElementsOf(finalRequestRefs);

    JsonNode useTasks = narrowedFrozen.path("useExecution").path("useManifest").path("tasks");
    Set<String> savedManifestRefs = new TreeSet<>(textValues(useTasks, "taskRef"));
    assertThat(savedManifestRefs).containsAll(finalUseRefs);
    for (JsonNode task : useTasks) {
      if (finalUseRefs.contains(task.path("taskRef").asText())) {
        assertThat(finalUseRefs).containsAll(textValues(task.path("dependencyTaskRefs")));
      }
    }

    ObjectNode narrowedWire = new OntologyRuntimeCodec().requestJson(narrowedRequest);
    assertThat(narrowedScope.path("selectedTaskRefsSha256").asText())
        .isEqualTo(
            sha256(
                CODEC
                    .encodeCanonical(narrowedWire.path("ontologyInputs").path("selectedTaskRefs"))
                    .copyToByteArray()));
  }

  @Test
  void v12ReopenPreflightBindsSavedRequestAndRejectsReceiptOrFinalRefDrift() throws Exception {
    OntologyConfiguredEntryTest.ConfigFixture fixture =
        OntologyConfiguredEntryTest.ConfigFixture.createComplete(
            temporaryDirectory.resolve("v12-reopen-preflight"));
    ObjectNode config = fixture.config().deepCopy();
    config.with("ontology").putArray("selectedSingleTaskRefs");
    config.with("ontology").putArray("selectedPairTaskRefs");
    write(fixture.configFile(), config);
    OntologyUseConfiguredRuntimeTest.addScopedStep06V4OutputPolicies(fixture.configFile());
    String includedEntry = EntryEvidenceCanonicalStoreContractTest.entryIds(2).get(0);

    Invocation start =
        invoke(
            fixture.configFile(),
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

    Object configuration = configuredConfiguration(fixture.configFile());
    Object openedStores = configuredStores(configuration);
    try (AutoCloseable stores = (AutoCloseable) openedStores) {
      RunStoreHandle store = recordComponent(openedStores, "store", RunStoreHandle.class);
      PersistedAnalysisRunRequest persisted =
          RunStoreBootstrap.reopenPersistedAnalysisRunRequest(
              store, AnalysisRunId.parse(runId(start)));
      AnalysisRunRequest savedRequest = persisted.request();
      assertThat(savedRequest.ontologyInputs().scopeSelection()).isNotNull();
      ObjectNode savedFrozen =
          frozenFor(fixture.configFile().getParent().resolve("journal"), savedRequest);

      PersistedOntologyRunExecutor executor =
          configuredExecutor(
              configuration, openedStores, savedRequest, savedRequest.ontologyInputs());
      assertThat(executor).isNotNull();
      assertThat(Files.exists(fixture.providerInvocationMarker())).isFalse();

      OntologyRunInputs receiptDriftInputs =
          new OntologyRunInputs(
              savedRequest.ontologyInputs().operation(),
              savedRequest.ontologyInputs().evidenceInput(),
              savedRequest.ontologyInputs().navigationPublication(),
              savedRequest.ontologyInputs().persistencePublication(),
              savedRequest.ontologyInputs().profile(),
              savedRequest.ontologyInputs().manifestFingerprint(),
              savedRequest.ontologyInputs().selectedTaskRefs(),
              savedRequest.ontologyInputs().firstRoundCheckpoint(),
              savedRequest.ontologyInputs().modelExecutionConfigurationRef(),
              new OntologyRunInputs.ScopedSelection(
                  FRONTEND_REGISTERED,
                  "e".repeat(64),
                  savedRequest.ontologyInputs().scopeSelection().readingKind(),
                  savedRequest.ontologyInputs().scopeSelection().prerequisiteRuns()));
      AnalysisRunRequest receiptDriftRequest =
          AnalysisRunRequest.ontology(receiptDriftInputs, savedRequest.selectedSourceBasis());
      assertThatThrownBy(
              () ->
                  configuredExecutor(
                      configuration, openedStores, receiptDriftRequest, receiptDriftInputs))
          .isInstanceOf(IllegalArgumentException.class);
      assertThat(Files.exists(fixture.providerInvocationMarker())).isFalse();

      Set<String> realUseRefs =
          new TreeSet<>(
              textValues(
                  savedFrozen.path("useExecution").path("useManifest").path("tasks"),
                  "taskRef"));
      String differentUseRef =
          realUseRefs.stream()
              .filter(
                  ref ->
                      !savedRequest.ontologyInputs().selectedTaskRefs().equals(Set.of(ref)))
              .findFirst()
              .orElseThrow(
                  () ->
                      new AssertionError(
                          "fixture limitation: no different nonempty real use-task set; useTaskCount="
                              + realUseRefs.size()));
      Set<String> differentUseRefs = Set.of(differentUseRef);
      OntologyRunInputs finalRefsDriftInputs =
          new OntologyRunInputs(
              savedRequest.ontologyInputs().operation(),
              savedRequest.ontologyInputs().evidenceInput(),
              savedRequest.ontologyInputs().navigationPublication(),
              savedRequest.ontologyInputs().persistencePublication(),
              savedRequest.ontologyInputs().profile(),
              savedRequest.ontologyInputs().manifestFingerprint(),
              differentUseRefs,
              savedRequest.ontologyInputs().firstRoundCheckpoint(),
              savedRequest.ontologyInputs().modelExecutionConfigurationRef(),
              savedRequest.ontologyInputs().scopeSelection());
      AnalysisRunRequest finalRefsDriftRequest =
          AnalysisRunRequest.ontology(finalRefsDriftInputs, savedRequest.selectedSourceBasis());
      assertThatThrownBy(
              () ->
                  configuredExecutor(
                      configuration, openedStores, finalRefsDriftRequest, finalRefsDriftInputs))
          .isInstanceOf(IllegalArgumentException.class);
      assertThat(Files.exists(fixture.providerInvocationMarker())).isFalse();
    }
  }

  @Test
  void scopedStartRejectsUnknownEntriesBudgetsAndUnsupportedOptionsBeforeProvider() throws Exception {
    String knownEntry = EntryEvidenceCanonicalStoreContractTest.entryIds(2).get(0);
    Invocation noScope =
        invoke(
            configFor("missing-scope"),
            "start",
            "--target",
            "ontology-single",
            "--include-entry",
            knownEntry,
            "--max-starts",
            "10");
    assertRejectedBeforeProvider(noScope, temporaryDirectory.resolve("missing-scope"));

    Invocation unknownEntry =
        invoke(
            configFor("unknown-entry"),
            "start",
            "--target",
            "ontology-single",
            "--scope",
            "frontend-registered",
            "--include-entry",
            "entry:" + "f".repeat(64),
            "--max-starts",
            "10");
    assertRejectedBeforeProvider(unknownEntry, temporaryDirectory.resolve("unknown-entry"));

    Invocation zeroBudget =
        invoke(
            configFor("zero-budget"),
            "start",
            "--target",
            "ontology-single",
            "--scope",
            "frontend-registered",
            "--include-entry",
            knownEntry,
            "--max-starts",
            "0");
    assertRejectedBeforeProvider(zeroBudget, temporaryDirectory.resolve("zero-budget"));

    Invocation unsupportedKind =
        invoke(
            configFor("unsupported-kind"),
            "start",
            "--target",
            "ontology-single",
            "--scope",
            "frontend-registered",
            "--include-entry",
            knownEntry,
            "--reading-kind",
            "COMPUTATION",
            "--max-starts",
            "10");
    assertRejectedBeforeProvider(unsupportedKind, temporaryDirectory.resolve("unsupported-kind"));

    Invocation unsupportedPrerequisite =
        invoke(
            configFor("unsupported-prerequisite"),
            "start",
            "--target",
            "ontology-single",
            "--scope",
            "frontend-registered",
            "--include-entry",
            knownEntry,
            "--prerequisite-run",
            TEST_RUN_ID,
            "--max-starts",
            "10");
    assertRejectedBeforeProvider(
        unsupportedPrerequisite, temporaryDirectory.resolve("unsupported-prerequisite"));
  }

  @Test
  void scopedStartCannotExecuteThroughTheDirectAgentBeforeScopedStageIsReady() throws Exception {
    OntologyConfiguredEntryTest.ConfigFixture fixture =
        OntologyConfiguredEntryTest.ConfigFixture.createComplete(
            temporaryDirectory.resolve("direct-agent-protection"));
    ObjectNode config = fixture.config().deepCopy();
    config.with("ontology").putArray("selectedSingleTaskRefs");
    config.with("ontology").putArray("selectedPairTaskRefs");
    write(fixture.configFile(), config);
    String includedEntry = EntryEvidenceCanonicalStoreContractTest.entryIds(2).get(0);

    Invocation start =
        invoke(
            fixture.configFile(),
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

    AnalysisRunId runId = AnalysisRunId.parse(runId(start));
    Object configuration = configuredConfiguration(fixture.configFile());
    Object openedStores = configuredStores(configuration);
    try (AutoCloseable stores = (AutoCloseable) openedStores) {
      RunStoreHandle store = recordComponent(openedStores, "store", RunStoreHandle.class);
      PersistedAnalysisRunRequest persisted =
          RunStoreBootstrap.reopenPersistedAnalysisRunRequest(store, runId);
      AnalysisRunRequest savedRequest = persisted.request();
      ObjectNode savedWire = (ObjectNode) JSON.readTree(persisted.canonicalJson().copyToByteArray());
      assertThat(savedWire.path("schemaVersion").asText())
          .isEqualTo("analysis-run-request-v8");
      assertThat(savedWire.path("ontologyInputs").path("scopeSelection").path("mode").asText())
          .isEqualTo(FRONTEND_REGISTERED);

      assertThatThrownBy(
              () ->
                  configuredExecutor(
                      configuration, openedStores, savedRequest, savedRequest.ontologyInputs()))
          .isInstanceOf(IllegalArgumentException.class)
          .hasMessage("CONFIGURATION_INVALID");
      assertThat(Files.exists(fixture.providerInvocationMarker())).isFalse();
    }
  }

  private Path configFor(String name) throws Exception {
    return OntologyConfiguredEntryTest.ConfigFixture.createComplete(
            temporaryDirectory.resolve(name))
        .configFile();
  }

  private static void setModelConcurrency(ObjectNode config, int concurrency) {
    config.with("modelJobs").put("maxConcurrentJobs", concurrency);
    config.with("modelJobs").with("provider").put("maxConcurrentJobs", concurrency);
  }

  private static String sourceBasisSha256(AnalysisRunRequest request) {
    return sha256(
        CODEC
            .encodeCanonical(
                OntologyRuntimeCodec.encodeSelectedSourceBasis(request.selectedSourceBasis()))
            .copyToByteArray());
  }

  private static OntologyUseScopeSelection actualPageSelection() throws Exception {
    return actualPageSelectionAndManifest().selection();
  }

  private static PlannedPageSelection actualPageSelectionAndManifest() throws Exception {
    Class<?> fixtureType =
        Class.forName(
            "org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUseTaskPlannerTest");
    Object fixture = invokeReflective(fixtureType.getDeclaredMethod("fixture"), null);
    OntologyUseMaterials materials =
        recordComponent(fixture, "materials", OntologyUseMaterials.class);
    UseTaskManifest manifest =
        (UseTaskManifest)
            invokeReflective(
                fixtureType.getDeclaredMethod("planForTests", fixture.getClass()), null, fixture);
    OntologyUseScopeSelection selection =
        OntologyTaskPlanner.selectFrontendUses(materials, manifest, Set.of());
    return new PlannedPageSelection(selection, manifest);
  }

  private static OntologyConfiguredEntryTest.ConfigFixture frontendRegisteredFixture(Path root)
      throws Exception {
    OntologyConfiguredEntryTest.ConfigFixture fixture =
        OntologyConfiguredEntryTest.ConfigFixture.createComplete(root);
    ObjectNode config = fixture.config().deepCopy();
    config.with("ontology").putArray("selectedSingleTaskRefs");
    config.with("ontology").putArray("selectedPairTaskRefs");
    write(fixture.configFile(), config);
    return fixture;
  }

  private static Invocation startFrontendRegistered(
      OntologyConfiguredEntryTest.ConfigFixture fixture,
      String includedEntry,
      String... affectedTaskRefs) {
    List<String> options =
        new ArrayList<>(
            List.of(
                "--target",
                "ontology-single",
                "--scope",
                "frontend-registered",
                "--include-entry",
                includedEntry,
                "--max-starts",
                "10"));
    for (String affectedTaskRef : affectedTaskRefs) {
      options.add("--affected-task-ref");
      options.add(affectedTaskRef);
    }
    return invoke(fixture.configFile(), "start", options.toArray(String[]::new));
  }

  private static String selectedManifestTask(
      JsonNode manifest, Set<String> selectedRefs, String expectedKind) {
    for (JsonNode task : manifest.path("tasks")) {
      String taskRef = task.path("taskRef").asText();
      String kind = task.path("kind").asText();
      boolean kindMatches =
          "NON_LOCAL".equals(expectedKind) ? !"LOCAL".equals(kind) : expectedKind.equals(kind);
      if (selectedRefs.contains(taskRef) && kindMatches) return taskRef;
    }
    throw new AssertionError(
        "saved fixture must issue a selected task of kind " + expectedKind);
  }

  private static String manifestTaskOutsideSelection(
      JsonNode manifest, Set<String> selectedRefs, String expectedKind) {
    for (JsonNode task : manifest.path("tasks")) {
      String taskRef = task.path("taskRef").asText();
      if (!selectedRefs.contains(taskRef)
          && expectedKind.equals(task.path("kind").asText())) return taskRef;
    }
    throw new AssertionError(
        "saved fixture must issue an out-of-scope task of kind " + expectedKind);
  }

  private static String manifestTaskOfKind(JsonNode manifest, String expectedKind) {
    for (JsonNode task : manifest.path("tasks")) {
      String kind = task.path("kind").asText();
      boolean kindMatches =
          "NON_LOCAL".equals(expectedKind) ? !"LOCAL".equals(kind) : expectedKind.equals(kind);
      if (kindMatches) return task.path("taskRef").asText();
    }
    throw new AssertionError("saved fixture must issue a task of kind " + expectedKind);
  }

  private static Object scopedBinding(
      OntologyUseScopeSelection selection,
      List<String> explicitLegacyTaskRefs,
      List<String> finalTaskRefs,
      List<String> affectedTaskRefs)
      throws Exception {
    Constructor<?> canonical;
    try {
      canonical =
          OntologyUseExecutionContext.ScopedBinding.class.getDeclaredConstructor(
              OntologyUseScopeSelection.class,
              List.class,
              List.class,
              OntologyUseKind.class,
              String.class,
              OntologyUseExecutionContext.ScopedReadingBudgetProof.class,
              List.class);
      canonical.setAccessible(true);
    } catch (NoSuchMethodException missing) {
      throw new AssertionError(
          "missing canonical ScopedBinding constructor with affectedTaskRefs", missing);
    }
    try {
      return canonical.newInstance(
          selection,
          explicitLegacyTaskRefs,
          finalTaskRefs,
          null,
          "a".repeat(64),
          null,
          affectedTaskRefs);
    } catch (InvocationTargetException failure) {
      Throwable cause = failure.getCause();
      if (cause instanceof Exception exception) throw exception;
      if (cause instanceof Error error) throw error;
      throw new AssertionError(cause);
    }
  }

  private static List<String> affectedTaskRefs(Object scopedBindingOrArguments) throws Exception {
    Method accessor;
    try {
      accessor = scopedBindingOrArguments.getClass().getDeclaredMethod("affectedTaskRefs");
      accessor.setAccessible(true);
    } catch (NoSuchMethodException missing) {
      throw new AssertionError(
          "ScopedBinding and parsed start arguments must expose affected refs", missing);
    }
    Object value = invokeReflective(accessor, scopedBindingOrArguments);
    if (!(value instanceof List<?> refs)) {
      throw new AssertionError("affectedTaskRefs accessor must return a list");
    }
    return refs.stream().map(String.class::cast).toList();
  }

  private static Object parseConfiguredArguments(String operation, String... options)
      throws Exception {
    Class<?> runtime =
        Class.forName("org.sourceanalysis.app.adapter.cli.OntologyConfiguredRuntime");
    Class<?> arguments = Class.forName(runtime.getName() + "$Arguments");
    Method parse = arguments.getDeclaredMethod("parse", String.class, List.class);
    return invokeReflective(parse, null, operation, List.of(options));
  }

  private static PersistedAnalysisRunRequest reopenRequest(Path configFile, String runId)
      throws Exception {
    Object configuration = configuredConfiguration(configFile);
    Object openedStores = configuredStores(configuration);
    try (AutoCloseable stores = (AutoCloseable) openedStores) {
      RunStoreHandle store = recordComponent(openedStores, "store", RunStoreHandle.class);
      return RunStoreBootstrap.reopenPersistedAnalysisRunRequest(
          store, AnalysisRunId.parse(runId));
    }
  }

  private static String runId(Invocation invocation) {
    return invocation.output().lines()
        .filter(line -> line.startsWith("runId="))
        .map(line -> line.substring("runId=".length()))
        .findFirst()
        .orElseThrow(() -> new AssertionError("start output did not contain a run ID"));
  }

  private static Object configuredConfiguration(Path configFile) throws Exception {
    Class<?> runtime = Class.forName("org.sourceanalysis.app.adapter.cli.OntologyConfiguredRuntime");
    Class<?> configuration = Class.forName(runtime.getName() + "$Configuration");
    return invokeReflective(
        configuration.getDeclaredMethod("load", Path.class), null, configFile);
  }

  private static Object configuredStores(Object configuration) throws Exception {
    Class<?> stores =
        Class.forName(
            configuration.getClass().getName().replace("$Configuration", "$OpenedStores"));
    return invokeReflective(
        stores.getDeclaredMethod("open", configuration.getClass()), null, configuration);
  }

  private static PersistedOntologyRunExecutor configuredExecutor(
      Object configuration,
      Object openedStores,
      AnalysisRunRequest savedRequest,
      OntologyRunInputs inputs)
      throws Exception {
    Class<?> runtime = Class.forName("org.sourceanalysis.app.adapter.cli.OntologyConfiguredRuntime");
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
            enumConstant(target, "SINGLE"),
            null,
            savedRequest,
            inputs,
            null);
  }

  private static <T> T recordComponent(Object record, String name, Class<T> type)
      throws Exception {
    return type.cast(invokeReflective(record.getClass().getDeclaredMethod(name), record));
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

  private void assertRejectedBeforeProvider(Invocation result, Path fixtureRoot) throws IOException {
    assertThat(result.exitCode()).isNotZero();
    assertThat(result.output()).isBlank();
    assertThat(result.errors()).contains("SOURCE_ANALYSIS_FAILED");
    assertThat(Files.exists(fixtureRoot.resolve("fixture-codex.started"))).isFalse();
    assertThat(schemaDocuments(fixtureRoot.resolve("journal"), "model-job-execution-config-v12"))
        .isEmpty();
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

  private static JsonNode commandResult(Invocation invocation) throws IOException {
    assertThat(invocation.output()).isNotBlank();
    JsonNode result = JSON.readTree(invocation.output());
    assertThat(result.isObject()).isTrue();
    return result;
  }

  private static void assertUnknownCommandResultState(JsonNode result) {
    assertThat(result.hasNonNull("execution")).isFalse();
    assertThat(result.hasNonNull("contract")).isFalse();
    assertThat(result.hasNonNull("semanticReview")).isFalse();
    assertThat(result.hasNonNull("admission")).isFalse();
    JsonNode outputs = result.path("outputs");
    assertThat(outputs.hasNonNull("checkpoint")).isFalse();
    assertThat(textValues(outputs.path("queryableKeys"))).isEmpty();
    assertThat(outputs.toString())
        .doesNotContain(
            "ONTOLOGY_CATALOG",
            "ONTOLOGY_COVERAGE",
            "ONTOLOGY_SOURCE_MAP",
            "ONTOLOGY_ADMISSION");
  }

  private static ObjectNode findSchema(Path root, String schemaVersion) throws IOException {
    List<ObjectNode> matches = schemaDocuments(root, schemaVersion);
    assertThat(matches).as("schema " + schemaVersion + " under " + root).hasSize(1);
    return matches.get(0);
  }

  private static ObjectNode requestForFrozenConfig(
      Path runStore, String requestSchema, ObjectNode frozenConfig) throws IOException {
    String digest = sha256(CODEC.encodeCanonical(frozenConfig).copyToByteArray());
    List<ObjectNode> matches =
        schemaDocuments(runStore, requestSchema).stream()
            .filter(
                request ->
                    digest.equals(
                        request
                            .at("/ontologyInputs/modelExecutionConfigurationRef/sha256")
                            .asText()))
            .toList();
    assertThat(matches).hasSize(1);
    return matches.get(0);
  }

  private static ObjectNode frozenFor(Path journal, AnalysisRunRequest request) throws IOException {
    String digest = request.ontologyInputs().modelExecutionConfigurationRef().sha256().value();
    Path path = journal.resolve("ontology-configurations").resolve(digest + ".json");
    assertThat(Files.isRegularFile(path)).as("saved frozen configuration " + digest).isTrue();
    ObjectNode document = readJson(path);
    assertThat(document).as("saved frozen configuration JSON " + path).isNotNull();
    return document;
  }

  private static List<ObjectNode> schemaDocuments(Path root, String schemaVersion)
      throws IOException {
    if (!Files.exists(root)) return List.of();
    try (Stream<Path> paths = Files.walk(root)) {
      return paths
          .filter(Files::isRegularFile)
          .map(OntologyScopedSelectionFreezeTest::readJson)
          .filter(value -> value != null)
          .filter(value -> schemaVersion.equals(value.path("schemaVersion").asText()))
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

  private static void write(Path path, ObjectNode value) throws IOException {
    Files.write(path, CODEC.encodeCanonical(value).copyToByteArray());
  }

  private static List<String> textValues(JsonNode array) {
    return textValues(array, null);
  }

  private static List<String> textValues(JsonNode array, String childField) {
    if (!array.isArray()) return List.of();
    List<String> values = new ArrayList<>();
    for (JsonNode value : array) {
      JsonNode selected = childField == null ? value : value.path(childField);
      values.add(selected.asText());
    }
    return List.copyOf(values);
  }

  private static Set<String> fieldNames(JsonNode value) {
    Set<String> fields = new TreeSet<>();
    value.fieldNames().forEachRemaining(fields::add);
    return fields;
  }

  private static String sha256(byte[] value) {
    try {
      return HexFormat.of()
          .formatHex(MessageDigest.getInstance("SHA-256").digest(value));
    } catch (NoSuchAlgorithmException unavailable) {
      throw new AssertionError(unavailable);
    }
  }

  private record Invocation(int exitCode, String output, String errors) {}

  private record PlannedPageSelection(
      OntologyUseScopeSelection selection, UseTaskManifest manifest) {}
}
