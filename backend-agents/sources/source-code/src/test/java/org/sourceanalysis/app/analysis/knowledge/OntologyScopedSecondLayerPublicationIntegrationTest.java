package org.sourceanalysis.app.analysis.knowledge;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.util.ArrayList;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Base64;
import java.util.List;
import java.util.concurrent.TimeUnit;
import org.sourceanalysis.app.analysis.inventory.VerifiedSourceTextDocument;
import org.sourceanalysis.app.analysis.inventory.VerifiedSourceTextSet;
import org.sourceanalysis.app.artifact.AnalysisRunId;
import org.sourceanalysis.app.artifact.ArtifactControls;
import org.sourceanalysis.app.artifact.ArtifactId;
import org.sourceanalysis.app.artifact.ArtifactReference;
import org.sourceanalysis.app.artifact.CanonicalAnalysisStepArtifactStore;
import org.sourceanalysis.app.artifact.CanonicalArtifactPolicyRegistry;
import org.sourceanalysis.app.artifact.CanonicalJsonCodec;
import org.sourceanalysis.app.artifact.CanonicalModuleArtifactStore;
import org.sourceanalysis.app.artifact.ImmutableBytes;
import org.sourceanalysis.app.artifact.AnalysisStepArtifactRoot;
import org.sourceanalysis.app.artifact.AnalysisStepKey;
import org.sourceanalysis.app.artifact.AnalysisStepPublicationAddress;
import org.sourceanalysis.app.artifact.AnalysisStepPublicationReference;
import org.sourceanalysis.app.artifact.AnalysisStepReceiptId;
import org.sourceanalysis.app.artifact.ModulePublicationReference;
import org.sourceanalysis.app.artifact.OntologyP09StorageFixture;
import org.sourceanalysis.app.artifact.RunStoreHandle;
import org.sourceanalysis.app.artifact.Sha256Digest;
import org.sourceanalysis.app.runtime.AnalysisRunOutput;
import org.sourceanalysis.app.runtime.ArtifactView;
import org.sourceanalysis.app.runtime.BusinessOutputArtifactKey;
import org.sourceanalysis.app.runtime.OntologyArtifactReader;
import org.sourceanalysis.app.runtime.OntologyRunOutput;
import org.sourceanalysis.app.runtime.OntologyRuntimeCodec;
import org.sourceanalysis.app.runtime.SelectedSourceBasis;
import org.sourceanalysis.app.runtime.modeljob.PrivateModelJobResultStore;
import org.sourceanalysis.app.analysis.inventory.VerifiedSourceFileActivationRangeR0Fixture;
import org.sourceanalysis.app.adapter.cli.SourcePreparationPolicyFixture;
import org.sourceanalysis.app.adapter.cli.SourceAnalysisCli;
import org.sourceanalysis.app.artifact.RunStoreBootstrap;
import org.sourceanalysis.app.runtime.AnalysisRunLifecycleState;
import org.sourceanalysis.app.runtime.AnalysisRunReference;

/** Continuation of the persisted, scripted v12 fixture in OntologyBusinessViewImportTest. */
public final class OntologyScopedSecondLayerPublicationIntegrationTest {
  private static final CanonicalJsonCodec JSON = new CanonicalJsonCodec();
  private static final JsonNodeFactory N = JsonNodeFactory.instance;
  private static final int MAX_ARTIFACT_BYTES = 32 * 1048576;

  private OntologyScopedSecondLayerPublicationIntegrationTest() {}

  /** Runs the real configured v19/v20/v21 path and independently reopens v27/v28/v29. */
  public static ConfiguredV34Result verifyConfiguredV19V27V34(
      RunStoreHandle handle,
      Path configurationFile,
      Path fixtureRoot,
      AnalysisRunId v12Run,
      OntologyRunOutput v12Output,
      ModulePublicationReference v12Checkpoint,
      ModulePublicationReference semanticHandoff,
      VerifiedSourceTextSet sources,
      ObjectNode v38Configuration)
      throws Exception {
    Path root = Files.createDirectories(fixtureRoot).toRealPath();
    CanonicalArtifactPolicyRegistry outputPolicies = policyRegistry();
    CanonicalArtifactPolicyRegistry evidencePolicies =
        OntologyP09StorageFixture.policiesWithScopedStep06AndStep07V4();
    CanonicalModuleArtifactStore modules = OntologyP09StorageFixture.moduleStore(handle, outputPolicies);
    CanonicalAnalysisStepArtifactStore evidenceSteps =
        OntologyP09StorageFixture.stepStore(handle, evidencePolicies);
    OntologyArtifactReader parentReader = new OntologyArtifactReader(modules, evidenceSteps);
    OntologyRunOutput parentOutput = outputFor(v12Output, v12Checkpoint);
    String parentSha = catalogSha(parentReader, v12Run, parentOutput);
    JsonNode parentCatalog = readCatalog(parentReader, v12Run, parentOutput);
    ObjectNode input = emptyReviewedCompositionInput(parentCatalog, sources);
    Path inputFile = writeFixtureJson(root.resolve("v27-reviewed-compositions.json"), input);

    ObjectNode plan = N.objectNode()
        .put("schemaVersion", "ontology-refinement-plan-v19")
        .put("profile", "DERIVE_REVIEWED_BUSINESS_VIEW")
        .put("expectedReviewAuthor", "SOURCE_REVIEWER")
        .put("expectedBaseCatalogSha256", parentSha);
    plan.set("semanticHandoffCheckpoint", OntologyPublicationSupport.metadataNode(semanticHandoff));
    plan.set("baseViewCheckpoint", OntologyPublicationSupport.metadataNode(v12Checkpoint));
    plan.set("reviewedCompositions", fileDeclaration(inputFile, input));
    plan.putArray("tasks");
    Path planFile = writeFixtureJson(root.resolve("v19-plan.json"), plan);

    ConfiguredInvocation started = invokeConfiguredCli(
        configurationFile, "start", "--target", "ontology-refinement", "--refinement-plan", planFile.toString());
    assertThat(started.exitCode())
        .withFailMessage("configured v19 start failed: stdout=%s, stderr=%s", started.stdout(), started.stderr())
        .isZero();
    assertThat(started.stderr()).isEmpty();
    assertThat(started.stdout()).contains("lifecycleState=QUEUED");
    AnalysisRunId v27Run = runIdFromOutput(started.stdout());
    assertConfiguredPlanInspection(
        configurationFile, planFile, v27Run, "QUEUED", "v19 queued");
    ConfiguredInvocation executed = invokeConfiguredCli(
        configurationFile, "execute-step", "--target", "ontology-refinement", "--run", v27Run.value(),
        "--refinement-plan", planFile.toString());
    assertThat(executed.exitCode())
        .withFailMessage("configured v19 execute failed: stdout=%s, stderr=%s", executed.stdout(), executed.stderr())
        .isZero();
    assertThat(executed.stderr()).isEmpty();
    assertThat(executed.stdout()).contains("lifecycleState=FINISHED");
    assertConfiguredPlanInspection(
        configurationFile, planFile, v27Run, "FINISHED", "v19 finished");
    assertFailedExactPlanSibling(
        handle, configurationFile, planFile, v27Run, "v19");

    AnalysisRunReference finished = RunStoreBootstrap.reopenAnalysisRun(handle, v27Run);
    assertThat(finished.lifecycleState()).isEqualTo(AnalysisRunLifecycleState.FINISHED);
    AnalysisRunOutput savedOutput = RunStoreBootstrap.reopenAnalysisRunOutput(handle, v27Run).orElseThrow();
    OntologyRunOutput v27Output = savedOutput.ontologyOutput();
    assertThat(v27Output).isNotNull();
    assertThat(v27Output.catalogCheckpoint().address().runId()).isEqualTo(v27Run);
    ArtifactReference frozenRef =
        RunStoreBootstrap.reopenPersistedAnalysisRunRequest(handle, v27Run)
            .request().ontologyInputs().modelExecutionConfigurationRef();
    assertThat(readFrozenConfiguration(configurationFile, frozenRef).path("schemaVersion").asText())
        .isEqualTo("model-job-execution-config-v32");

    OntologyArtifactReader v27Reader = OntologyArtifactReader.forReviewedCompositions(
        modules,
        evidenceSteps,
        () -> OntologyReviewedComposition.open(
            parentReader,
            v12Run,
            AnalysisRunOutput.ontology(parentOutput),
            input,
            sources,
            "SOURCE_REVIEWER",
            parentSha),
        frozenRef);
    JsonNode reopenedV27 = readCatalog(v27Reader, v27Run, v27Output);
    assertThat(reopenedV27.path("schemaVersion").asText())
        .isEqualTo("ontology-reviewed-composition-catalog-v1");
    assertThat(reopenedV27.at("/derivedView/reviewedComposition/facts")).isEmpty();
    assertThat(reopenedV27.at("/derivedView/effectiveCatalog"))
        .isEqualTo(parentCatalog.at("/derivedView/effectiveCatalog"));

    return verifyConfiguredV20V21(
        handle,
        configurationFile,
        root,
        semanticHandoff,
        sources,
        v38Configuration,
        modules,
        evidenceSteps,
        v27Run,
        v27Output,
        v27Reader,
        reopenedV27,
        catalogSha(v27Reader, v27Run, v27Output));
  }

  private static ConfiguredV34Result verifyConfiguredV20V21(
      RunStoreHandle handle,
      Path configurationFile,
      Path fixtureRoot,
      ModulePublicationReference semanticHandoff,
      VerifiedSourceTextSet sources,
      ObjectNode v38Configuration,
      CanonicalModuleArtifactStore modules,
      CanonicalAnalysisStepArtifactStore evidenceSteps,
      AnalysisRunId v27Run,
      OntologyRunOutput v27Output,
      OntologyArtifactReader v27Reader,
      JsonNode v27Catalog,
      String v27Sha)
      throws Exception {
    ObjectNode v38Budget = (ObjectNode) v38Configuration.at("/orchestration/budget");
    if (!v38Budget.isObject()) throw new AssertionError("v38 frozen budget is missing");
    List<String> generatedEntryIds = new ArrayList<>();
    for (JsonNode value : v38Budget.path("completeGeneratedEntryIds")) {
      if (!value.isTextual()) throw new AssertionError("v38 generated entry ID is not text");
      generatedEntryIds.add(value.asText());
    }
    List<String> sortedEntryIds = generatedEntryIds.stream().sorted().toList();
    int maxStarts = v38Budget.path("maxStarts").asInt(-1);
    int cohortMaxConcurrency = v38Budget.path("cohortMaxConcurrency").asInt(-1);
    String cohortId = v38Budget.path("cohortId").asText();
    if (!generatedEntryIds.equals(sortedEntryIds) || generatedEntryIds.isEmpty()
        || maxStarts < 1 || cohortMaxConcurrency < 1 || cohortMaxConcurrency > 8
        || cohortId.isBlank()) {
      throw new AssertionError("v38 frozen budget does not expose a valid scripted cohort");
    }
    Path configurationRoot = Path.of(
        JSON.parseCanonical(ImmutableBytes.copyOf(Files.readAllBytes(configurationFile)))
            .at("/paths/journalDirectory").asText()).toRealPath();
    Path journalRoot = configurationRoot;

    OntologyScopedAtomicRepairPairFixture.V28 v28Fixture =
        OntologyScopedAtomicRepairPairFixture.createV28Input(
            v27Catalog,
            v27Output.sourceBasis(),
            sources,
            v27Sha,
            journalRoot,
            runId("configured-v28-scripted-reading"),
            generatedEntryIds,
            cohortMaxConcurrency);
    assertThat(v28Fixture.budget().sourceBasisSha256())
        .isEqualTo(v38Budget.path("sourceBasisSha256").asText());
    assertThat(v28Fixture.budget().entryIds()).containsExactlyElementsOf(generatedEntryIds);
    assertThat(v28Fixture.budget().maxStarts()).isEqualTo(maxStarts);
    assertThat(v28Fixture.budget().maxConcurrency()).isEqualTo(cohortMaxConcurrency);
    assertThat(v28Fixture.budget().cohortId()).isEqualTo(cohortId);

    ObjectNode v28Input = v28Fixture.input();
    Path v28InputFile = writeFixtureJson(fixtureRoot.resolve("v28-scoped-relations.json"), v28Input);
    ObjectNode v20Plan = scopedPlan(
        "ontology-refinement-plan-v20",
        semanticHandoff,
        v27Output.catalogCheckpoint(),
        v27Sha,
        "ADOPT_SAVED_READINGS",
        "expectedReviewAuthor",
        "SOURCE_REVIEWER",
        fileDeclaration(v28InputFile, v28Input));
    Path v20PlanFile = writeFixtureJson(fixtureRoot.resolve("v20-plan.json"), v20Plan);
    assertConfiguredPlanRejectedForRun(
        configurationFile, v20PlanFile, v27Run, "v19 owner rejects a v20 plan");
    AnalysisRunId v28Run = startAndExecuteConfiguredPlan(handle, configurationFile, v20PlanFile, "v20");
    AnalysisRunOutput v28SavedOutput = RunStoreBootstrap.reopenAnalysisRunOutput(handle, v28Run).orElseThrow();
    OntologyRunOutput v28Output = v28SavedOutput.ontologyOutput();
    assertThat(v28Output).isNotNull();
    assertThat(v28Output.catalogCheckpoint().address().runId()).isEqualTo(v28Run);
    ArtifactReference v33FrozenRef = RunStoreBootstrap.reopenPersistedAnalysisRunRequest(handle, v28Run)
        .request().ontologyInputs().modelExecutionConfigurationRef();
    ObjectNode v33Frozen = readFrozenConfiguration(configurationFile, v33FrozenRef);
    assertThat(v33Frozen.path("schemaVersion").asText()).isEqualTo("model-job-execution-config-v33");
    ArtifactReference v28InputRef = v33FrozenRef;
    String v27CatalogInputSha = v27Sha;
    OntologyArtifactReader v28Reader = OntologyArtifactReader.forScopedRelations(
        modules,
        OntologyP09StorageFixture.stepStore(handle, policyRegistry()),
        () -> OntologyReviewedComposition.openScopedRelations(
            v27Reader,
            v27Run,
            AnalysisRunOutput.ontology(v27Output),
            v28Input,
            sources,
            "SOURCE_REVIEWER",
            v27CatalogInputSha),
        v28InputRef);
    JsonNode v28Catalog = readCatalog(v28Reader, v28Run, v28Output);
    assertThat(v28Catalog.at("/derivedView/scopedRelations/schemaVersion").asText())
        .isEqualTo(OntologyReviewedComposition.SCOPED_VIEW_VERSION);
    assertThat(v28Catalog.at("/derivedView/effectiveCatalog"))
        .isEqualTo(v27Catalog.at("/derivedView/effectiveCatalog"));
    assertThat(v28Catalog.at("/derivedView/scopedRelations/readingReceipts")).hasSize(1);
    assertThat(v28Catalog.at("/derivedView/scopedRelations/historyReceipts/0/cohortId").asText())
        .isEqualTo(cohortId);
    assertThat(v28Catalog.at("/derivedView/scopedRelations/historyReceipts/0/supplementalStarts").asInt())
        .isEqualTo(1);

    String v28Sha = catalogSha(v28Reader, v28Run, v28Output);
    OntologyScopedAtomicRepairPairFixture.V29 v29Fixture =
        OntologyScopedAtomicRepairPairFixture.createV29RepairInput(v28Catalog, sources, v28Fixture);
    ObjectNode v29Input = v29Fixture.input();
    Path v29InputFile = writeFixtureJson(fixtureRoot.resolve("v29-scoped-repairs.json"), v29Input);
    ObjectNode v21Plan = scopedPlan(
        "ontology-refinement-plan-v21",
        semanticHandoff,
        v28Output.catalogCheckpoint(),
        v28Sha,
        "ADOPT_SAVED_READINGS",
        "expectedReviewJobs",
        null,
        fileDeclaration(v29InputFile, v29Input));
    v21Plan.set("expectedReviewJobs", v29Fixture.reviewJobs());
    Path v21PlanFile = writeFixtureJson(fixtureRoot.resolve("v21-plan.json"), v21Plan);
    assertConfiguredPlanRejectedForRun(
        configurationFile, v21PlanFile, v28Run, "v20 owner rejects a v21 plan");
    AnalysisRunId v29Run = startAndExecuteConfiguredPlan(handle, configurationFile, v21PlanFile, "v21");
    AnalysisRunOutput v29SavedOutput = RunStoreBootstrap.reopenAnalysisRunOutput(handle, v29Run).orElseThrow();
    OntologyRunOutput v29Output = v29SavedOutput.ontologyOutput();
    assertThat(v29Output).isNotNull();
    assertThat(v29Output.catalogCheckpoint().address().runId()).isEqualTo(v29Run);
    ArtifactReference v34FrozenRef = RunStoreBootstrap.reopenPersistedAnalysisRunRequest(handle, v29Run)
        .request().ontologyInputs().modelExecutionConfigurationRef();
    ObjectNode v34Frozen = readFrozenConfiguration(configurationFile, v34FrozenRef);
    assertThat(v34Frozen.path("schemaVersion").asText()).isEqualTo("model-job-execution-config-v34");
    OntologyArtifactReader v29Reader = OntologyArtifactReader.forScopedRelations(
        modules,
        OntologyP09StorageFixture.stepStore(handle, policyRegistry()),
        () -> OntologyReviewedComposition.openScopedRepairs(
            v28Reader,
            v28Run,
            AnalysisRunOutput.ontology(v28Output),
            v29Input,
            sources,
            v29Fixture.reviewJobs(),
            v28Sha),
        v34FrozenRef);
    JsonNode reopenedV29Catalog = readCatalog(v29Reader, v29Run, v29Output);
    assertThat(reopenedV29Catalog.isObject()).isTrue();
    ObjectNode v29Catalog = (ObjectNode) reopenedV29Catalog;
    assertThat(v29Catalog.at("/derivedView/scopedRelations/schemaVersion").asText())
        .isEqualTo(OntologyReviewedComposition.SCOPED_REPAIR_VIEW_VERSION);
    assertThat(v29Catalog.at("/derivedView/effectiveCatalog"))
        .isEqualTo(v28Catalog.at("/derivedView/effectiveCatalog"));
    assertThat(v29Catalog.at("/derivedView/scopedRelations/historyReceipts/0/cohortId").asText())
        .isEqualTo(cohortId);
    assertThat(v28Fixture.store().ontologyReadingBudget(v28Fixture.budget()).path("observedStarts").asInt())
        .isEqualTo(3);
    assertThat(readArtifactJson(v29Reader, v29Run, v29Output, BusinessOutputArtifactKey.ONTOLOGY_COVERAGE)
        .at("/execution/modelStarts").asInt()).isZero();

    return new ConfiguredV34Result(
        v29Output,
        v29Catalog,
        catalogSha(v29Reader, v29Run, v29Output),
        v29Input,
        v28Fixture.budget().sourceBasisSha256());
  }

  private static ObjectNode scopedPlan(
      String schemaVersion,
      ModulePublicationReference semanticHandoff,
      ModulePublicationReference baseView,
      String baseCatalogSha256,
      String mode,
      String reviewerField,
      String reviewerValue,
      ObjectNode scopedInputDeclaration) {
    ObjectNode plan = N.objectNode()
        .put("schemaVersion", schemaVersion)
        .put("profile", "DERIVE_REVIEWED_BUSINESS_VIEW")
        .put("mode", mode)
        .put("expectedBaseCatalogSha256", baseCatalogSha256);
    plan.set("semanticHandoffCheckpoint", OntologyPublicationSupport.metadataNode(semanticHandoff));
    plan.set("baseViewCheckpoint", OntologyPublicationSupport.metadataNode(baseView));
    plan.set("scopedRelations", scopedInputDeclaration.deepCopy());
    if ("expectedReviewAuthor".equals(reviewerField)) {
      plan.put(reviewerField, reviewerValue);
    } else if ("expectedReviewJobs".equals(reviewerField)) {
      plan.putObject(reviewerField);
    } else {
      throw new IllegalArgumentException("unsupported configured review binding");
    }
    plan.putArray("tasks");
    return plan;
  }

  private static AnalysisRunId startAndExecuteConfiguredPlan(
      RunStoreHandle handle, Path configurationFile, Path planFile, String stage) throws Exception {
    ConfiguredInvocation started = invokeConfiguredCli(
        configurationFile,
        "start",
        "--target",
        "ontology-refinement",
        "--refinement-plan",
        planFile.toAbsolutePath().toString());
    assertThat(started.exitCode())
        .withFailMessage("configured %s start failed: stdout=%s, stderr=%s", stage, started.stdout(), started.stderr())
        .isZero();
    assertThat(started.stderr()).isEmpty();
    assertThat(started.stdout()).contains("lifecycleState=QUEUED");
    AnalysisRunId runId = runIdFromOutput(started.stdout());
    assertConfiguredPlanInspection(configurationFile, planFile, runId, "QUEUED", stage + " queued");
    ConfiguredInvocation executed = invokeConfiguredCli(
        configurationFile,
        "execute-step",
        "--target",
        "ontology-refinement",
        "--run",
        runId.value(),
        "--refinement-plan",
        planFile.toAbsolutePath().toString());
    assertThat(executed.exitCode())
        .withFailMessage("configured %s execute failed: stdout=%s, stderr=%s", stage, executed.stdout(), executed.stderr())
        .isZero();
    assertThat(executed.stderr()).isEmpty();
    assertThat(executed.stdout()).contains("lifecycleState=FINISHED");
    assertConfiguredPlanInspection(configurationFile, planFile, runId, "FINISHED", stage + " finished");
    assertFailedExactPlanSibling(handle, configurationFile, planFile, runId, stage);
    return runId;
  }

  private static JsonNode assertConfiguredPlanInspection(
      Path configurationFile,
      Path planFile,
      AnalysisRunId runId,
      String lifecycleState,
      String description) throws Exception {
    ConfiguredInvocation inspected = invokeConfiguredCli(
        configurationFile,
        "inspect",
        "--run",
        runId.value(),
        "--target",
        "ontology-refinement",
        "--refinement-plan",
        planFile.toAbsolutePath().toString(),
        "--format",
        "json");
    assertThat(inspected.exitCode())
        .withFailMessage("%s inspect failed: stdout=%s, stderr=%s", description, inspected.stdout(), inspected.stderr())
        .isZero();
    assertThat(inspected.stderr()).isEmpty();
    JsonNode summary = JSON.parseStrictJson(
        ImmutableBytes.copyOf(inspected.stdout().getBytes(StandardCharsets.UTF_8)));
    assertThat(summary.path("runId").asText()).isEqualTo(runId.value());
    assertThat(summary.path("lifecycleState").asText()).isEqualTo(lifecycleState);
    assertThat(summary.path("stage").asText()).isEqualTo("ONTOLOGY_BUSINESS_VIEW_DERIVATION");
    if ("FINISHED".equals(lifecycleState)) {
      assertThat(summary.at("/outputs/checkpoint/runId").asText()).isEqualTo(runId.value());
    }
    if ("FAILED".equals(lifecycleState)) {
      assertThat(summary.at("/outputs/queryableKeys").isArray()).isTrue();
      assertThat(summary.at("/outputs/queryableKeys").size()).isZero();
      assertThat(summary.at("/counts/physicalStarts").asInt(-1)).isZero();
    }
    return summary;
  }

  private static void assertFailedExactPlanSibling(
      RunStoreHandle handle,
      Path configurationFile,
      Path planFile,
      AnalysisRunId sourceRun,
      String stage) throws Exception {
    var saved = RunStoreBootstrap.reopenPersistedAnalysisRunRequest(handle, sourceRun);
    var sibling = RunStoreBootstrap.queueAnalysisRun(handle, saved.request());
    assertThat(sibling.runId()).isNotEqualTo(sourceRun);
    assertThat(sibling.lifecycleState()).isEqualTo(AnalysisRunLifecycleState.QUEUED);
    assertThat(RunStoreBootstrap.transitionAnalysisRun(
        handle, sibling.runId(), AnalysisRunLifecycleState.QUEUED, AnalysisRunLifecycleState.RUNNING)
        .lifecycleState()).isEqualTo(AnalysisRunLifecycleState.RUNNING);
    assertThat(RunStoreBootstrap.transitionAnalysisRun(
        handle, sibling.runId(), AnalysisRunLifecycleState.RUNNING, AnalysisRunLifecycleState.FAILED)
        .lifecycleState()).isEqualTo(AnalysisRunLifecycleState.FAILED);
    assertThat(RunStoreBootstrap.reopenAnalysisRunOutput(handle, sibling.runId())).isEmpty();
    assertConfiguredPlanInspection(
        configurationFile, planFile, sibling.runId(), "FAILED", stage + " failed sibling");
  }

  private static void assertConfiguredPlanRejectedForRun(
      Path configurationFile, Path mismatchedPlan, AnalysisRunId runId, String description) {
    ConfiguredInvocation inspected = invokeConfiguredCli(
        configurationFile,
        "inspect",
        "--run",
        runId.value(),
        "--target",
        "ontology-refinement",
        "--refinement-plan",
        mismatchedPlan.toAbsolutePath().toString(),
        "--format",
        "json");
    assertThat(inspected.exitCode())
        .withFailMessage("%s unexpectedly passed: stdout=%s, stderr=%s", description, inspected.stdout(), inspected.stderr())
        .isNotZero();
  }

  public record ConfiguredV34Result(
      OntologyRunOutput v29Output,
      ObjectNode v29Catalog,
      String v29CatalogSha256,
      ObjectNode v29Input,
      String sourceBasisSha256) {
    public ConfiguredV34Result {
      v29Catalog = (ObjectNode) v29Catalog.deepCopy();
      v29Input = v29Input.deepCopy();
    }

    @Override public ObjectNode v29Catalog() { return (ObjectNode) v29Catalog.deepCopy(); }
    @Override public ObjectNode v29Input() { return v29Input.deepCopy(); }
  }

  private static Path writeFixtureJson(Path destination, ObjectNode value) throws Exception {
    Files.createDirectories(destination.getParent());
    Files.write(destination, JSON.encodeCanonical(value).copyToByteArray());
    return destination.toRealPath();
  }

  private static ObjectNode fileDeclaration(Path file, ObjectNode value) throws Exception {
    byte[] canonical = JSON.encodeCanonical(value).copyToByteArray();
    if (!java.util.Arrays.equals(Files.readAllBytes(file), canonical)) {
      throw new AssertionError("configured plan input bytes differ from their canonical value");
    }
    return N.objectNode().put("file", file.toRealPath().toString()).put("sha256", sha256(canonical));
  }

  private static ObjectNode readFrozenConfiguration(Path configurationFile, ArtifactReference reference)
      throws Exception {
    JsonNode configuration = JSON.parseCanonical(ImmutableBytes.copyOf(Files.readAllBytes(configurationFile)));
    Path journal = Path.of(configuration.at("/paths/journalDirectory").asText());
    Path frozenFile = journal.resolve("ontology-configurations")
        .resolve(reference.sha256().value() + ".json");
    byte[] frozenBytes = Files.readAllBytes(frozenFile);
    assertThat(sha256(frozenBytes)).isEqualTo(reference.sha256().value());
    JsonNode frozen = JSON.parseCanonical(ImmutableBytes.copyOf(frozenBytes));
    assertThat(frozen.isObject()).isTrue();
    return (ObjectNode) frozen;
  }

  private static ConfiguredInvocation invokeConfiguredCli(
      Path configurationFile, String operation, String... options) {
    List<String> arguments = new ArrayList<>();
    arguments.add("--config");
    arguments.add(configurationFile.toAbsolutePath().toString());
    arguments.add(operation);
    arguments.addAll(List.of(options));
    StringWriter stdout = new StringWriter();
    StringWriter stderr = new StringWriter();
    int exitCode = SourceAnalysisCli.executeConfigured(
        arguments.toArray(String[]::new), new PrintWriter(stdout), new PrintWriter(stderr));
    return new ConfiguredInvocation(exitCode, stdout.toString(), stderr.toString());
  }

  private static AnalysisRunId runIdFromOutput(String stdout) {
    return stdout.lines()
        .filter(line -> line.startsWith("runId="))
        .findFirst()
        .map(line -> AnalysisRunId.parse(line.substring("runId=".length())))
        .orElseThrow(() -> new AssertionError("configured stage did not print runId="));
  }

  private record ConfiguredInvocation(int exitCode, String stdout, String stderr) {}

  /** Publishes and reopens v27 through v32 from the fixture's independently reopened v12 checkpoint. */
  public static void verifyV12ThroughV29(
      RunStoreHandle handle,
      OntologyArtifactReader parentReader,
      ModulePublicationReference v12Checkpoint,
      OntologyRunOutput historicalOutput,
      VerifiedSourceTextSet sources,
      VerifiedSourceFileActivationRangeR0Fixture.PublishedSource publishedSource,
      Path fixtureRoot,
      Path storeRoot,
      byte[] parentPolicyRegistryBytes)
      throws Exception {
    Files.createDirectories(fixtureRoot);
    assertThat(publishedSource.reopenTexts()).isEqualTo(sources);
    CanonicalArtifactPolicyRegistry parentPolicies =
        CanonicalArtifactPolicyRegistry.load(
            ImmutableBytes.copyOf(parentPolicyRegistryBytes), JSON);
    assertThat(parentPolicies.reference()).isEqualTo(policyRegistry().reference());
    CanonicalArtifactPolicyRegistry policies = policyRegistry();
    CanonicalModuleArtifactStore modules = OntologyP09StorageFixture.moduleStore(handle, policies);
    CanonicalAnalysisStepArtifactStore steps = OntologyP09StorageFixture.stepStore(handle, policies);
    ArtifactControls controls = OntologyP09StorageFixture.controls(policies);
    AnalysisRunId parentRun = v12Checkpoint.address().runId();
    OntologyRunOutput parentOutput = outputFor(historicalOutput, v12Checkpoint);
    String parentSha = catalogSha(parentReader, parentRun, parentOutput);
    JsonNode parentCatalog = readCatalog(parentReader, parentRun, parentOutput);
    assertThat(parentCatalog.path("schemaVersion").asText())
        .isEqualTo("ontology-current-business-view-catalog-v1");
    assertThat(parentCatalog.path("sourceBasis")).isEqualTo(
        OntologyPublicationSupport.metadataNode(parentOutput.sourceBasis()));
    assertThat(parentCatalog.path("derivedView").at("/effectiveCatalog/objects")).isNotEmpty();

    OntologyCatalogPublisher publisher =
        new OntologyCatalogPublisher(modules, steps, modules, controls);
    ObjectNode v27Input = emptyReviewedCompositionInput(parentCatalog, sources);
    ArtifactReference v27InputRef = privateInput("v27", v27Input);
    AnalysisRunId v27Run = runId("scoped-live-evidence-v27-fixture");
    OntologyReviewedComposition.Verified v27Verified =
        OntologyReviewedComposition.open(
            parentReader,
            parentRun,
            AnalysisRunOutput.ontology(parentOutput),
            v27Input,
            sources,
            "SOURCE_REVIEWER",
            parentSha);
    OntologyPublication v27Publication =
        publisher.publishReviewedCompositions(v27Run, controls, v27Verified, v27InputRef);
    OntologyRunOutput v27Output = outputFor(parentOutput, v27Publication.checkpoint());
    OntologyArtifactReader v27Reader = OntologyArtifactReader.forReviewedCompositions(
        modules,
        steps,
        () ->
            OntologyReviewedComposition.open(
                parentReader,
                parentRun,
                AnalysisRunOutput.ontology(parentOutput),
                v27Input,
                sources,
                "SOURCE_REVIEWER",
                parentSha),
        v27InputRef);
    JsonNode reopenedV27 = readCatalog(v27Reader, v27Run, v27Output);
    assertThat(reopenedV27.at("/derivedView/reviewedComposition/facts")).isEmpty();
    assertThat(reopenedV27.at("/derivedView/effectiveCatalog"))
        .isEqualTo(parentCatalog.at("/derivedView/effectiveCatalog"));

    String v27Sha = catalogSha(v27Reader, v27Run, v27Output);
    Path journalRoot = Files.createDirectories(fixtureRoot.resolve("journals")).toRealPath();
    OntologyScopedAtomicRepairPairFixture.V28 v28Fixture =
        OntologyScopedAtomicRepairPairFixture.createV28Input(
            reopenedV27,
            parentOutput.sourceBasis(),
            sources,
            v27Sha,
            journalRoot,
            runId("scoped-atomic-v28-scripted-journal"));
    ObjectNode v28Input = v28Fixture.input();
    ArtifactReference v28InputRef = privateInput("v28", v28Input);
    AnalysisRunId v28Run = runId("scoped-live-evidence-v28-fixture");
    OntologyReviewedComposition.VerifiedScopedRelations v28Verified =
        OntologyReviewedComposition.openScopedRelations(
            v27Reader,
            v27Run,
            AnalysisRunOutput.ontology(v27Output),
            v28Input,
            sources,
            "SOURCE_REVIEWER",
            v27Sha);
    OntologyPublication v28Publication =
        publisher.publishScopedRelations(v28Run, controls, v28Verified, v28InputRef);
    OntologyRunOutput v28Output = outputFor(parentOutput, v28Publication.checkpoint());
    OntologyArtifactReader v28Reader =
        OntologyArtifactReader.forScopedRelations(
            modules,
            steps,
            () ->
                OntologyReviewedComposition.openScopedRelations(
                    v27Reader,
                    v27Run,
                    AnalysisRunOutput.ontology(v27Output),
                    v28Input,
                    sources,
                    "SOURCE_REVIEWER",
                    v27Sha),
            v28InputRef);
    JsonNode reopenedV28 = readCatalog(v28Reader, v28Run, v28Output);
    assertThat(reopenedV28.at("/derivedView/scopedRelations/schemaVersion").asText())
        .isEqualTo(OntologyReviewedComposition.SCOPED_VIEW_VERSION);
    assertThat(reopenedV28.at("/derivedView/effectiveCatalog"))
        .isEqualTo(reopenedV27.at("/derivedView/effectiveCatalog"));
    JsonNode v28ReadingReceipt = reopenedV28.at("/derivedView/scopedRelations/readingReceipts/0");
    assertThat(v28ReadingReceipt.path("taskRef").asText()).isEqualTo(v28Fixture.savedReading().path("taskRef").asText());
    assertThat(v28ReadingReceipt.path("requestSha256").asText())
        .isEqualTo(v28Fixture.savedReading().path("requestSha256").asText());
    assertThat(v28ReadingReceipt.path("responseSha256").asText())
        .isEqualTo(v28Fixture.savedReading().path("responseSha256").asText());
    assertThat(v28ReadingReceipt.path("rawCaptureSha256").asText())
        .isEqualTo(v28Fixture.savedReading().path("rawCaptureSha256").asText());
    assertThat(reopenedV28.at("/derivedView/scopedRelations/historyReceipts")).hasSize(1);
    JsonNode inheritedHistory = reopenedV28.at("/derivedView/scopedRelations/historyReceipts/0");
    assertThat(inheritedHistory.path("stableIdentity").asText()).isEqualTo(v28Fixture.stableIdentity());
    assertThat(inheritedHistory.path("originalStarts").asInt()).isZero();
    assertThat(inheritedHistory.path("supplementalStarts").asInt()).isEqualTo(1);
    assertThat(inheritedHistory.path("cohortId").asText()).isEqualTo(v28Fixture.budget().cohortId());

    OntologyScopedAtomicRepairPairFixture.V29 v29Fixture =
        OntologyScopedAtomicRepairPairFixture.createV29RepairInput(reopenedV28, sources, v28Fixture);
    int scriptedPredecessorStarts = v28Fixture.store()
        .ontologyReadingBudget(v28Fixture.budget()).path("observedStarts").asInt();
    assertThat(scriptedPredecessorStarts).isEqualTo(3);
    ObjectNode v29Input = v29Fixture.input();
    ArtifactReference v29InputRef = privateInput("v29", v29Input);
    AnalysisRunId v29Run = runId("scoped-live-evidence-v29-fixture");
    ObjectNode v29ReviewJobs = v29Fixture.reviewJobs();
    String v28Sha = catalogSha(v28Reader, v28Run, v28Output);
    OntologyReviewedComposition.VerifiedScopedRelations v29Verified =
        OntologyReviewedComposition.openScopedRepairs(
            v28Reader,
            v28Run,
            AnalysisRunOutput.ontology(v28Output),
            v29Input,
            sources,
            v29ReviewJobs,
            v28Sha);
    OntologyPublication v29Publication =
        publisher.publishScopedRelations(v29Run, controls, v29Verified, v29InputRef);
    OntologyRunOutput v29Output = outputFor(parentOutput, v29Publication.checkpoint());
    OntologyArtifactReader v29Reader =
        OntologyArtifactReader.forScopedRelations(
            modules,
            steps,
            () ->
                OntologyReviewedComposition.openScopedRepairs(
                    v28Reader,
                    v28Run,
                    AnalysisRunOutput.ontology(v28Output),
                    v29Input,
                    sources,
                    v29ReviewJobs,
                    v28Sha),
            v29InputRef);
    JsonNode reopenedV29 = readCatalog(v29Reader, v29Run, v29Output);
    assertThat(reopenedV29.at("/derivedView/scopedRelations/schemaVersion").asText())
        .isEqualTo(OntologyReviewedComposition.SCOPED_REPAIR_VIEW_VERSION);
    assertThat(reopenedV29.at("/derivedView/effectiveCatalog"))
        .isEqualTo(reopenedV27.at("/derivedView/effectiveCatalog"));
    assertThat(reopenedV29.at("/derivedView/scopedRelations/repairDispositions")).hasSize(1);
    assertThat(reopenedV29.at("/derivedView/scopedRelations/repairDispositions/0/state").asText())
        .isEqualTo("RESOLVED_AND_ADOPTED");
    assertThat(reopenedV29.at("/derivedView/scopedRelations/boundaryDecisions")).hasSize(1);
    assertThat(reopenedV29.at("/derivedView/scopedRelations/modelReviewReceipts")).hasSize(1);

    VerifiedSourceTextDocument firstSource = sourceAt(sources, "src/main/java/fixture/service/ServiceDocument.java");
    VerifiedSourceTextDocument secondSource = sourceAt(sources, "src/main/resources/fixture/service.xml");
    TargetField selected = firstEditableTarget(reopenedV29.at("/derivedView/effectiveCatalog"));
    String recordRef = selected.recordRef();
    OntologyScopedScriptedPublicationFixture.SourceSpan firstSpan = sourceSpan(firstSource);
    OntologyScopedScriptedPublicationFixture.SourceSpan secondSpan = sourceSpan(secondSource);

    AnalysisRunId v31EvidenceRun = runId("scoped-live-evidence-v31-journal");
    var v31Live = OntologyScopedScriptedPublicationFixture.run(
        (ObjectNode) reopenedV29,
        parentOutput.sourceBasis(),
        sources,
        recordRef,
        selected.field(),
        null,
        firstSpan,
        null,
        OntologyScopedScriptedPublicationFixture.Protocol.V2,
        journalRoot,
        v31EvidenceRun);
    String v29Sha = catalogSha(v29Reader, v29Run, v29Output);
    OntologyReviewedComposition.VerifiedScopedRelations v31Verified =
        OntologyReviewedComposition.openNativeScopedReadings(
            v29Reader,
            v29Run,
            AnalysisRunOutput.ontology(v29Output),
            v31Live.input(),
            sources,
            v29Sha,
            v31Live.store(),
            v31Live.runId(),
            v31Live.sharedBudget());
    AnalysisRunId v31Run = runId("scoped-live-evidence-v31-publication");
    OntologyPublication v31Publication =
        publisher.publishScopedRelations(v31Run, controls, v31Verified, v31Live.privateInputRef());
    OntologyRunOutput v31Output = outputFor(v29Output, v31Publication.checkpoint());
    OntologyArtifactReader v31Reader = OntologyArtifactReader.forScopedRelations(
        modules,
        steps,
        () ->
            OntologyReviewedComposition.openNativeScopedReadings(
                v29Reader,
                v29Run,
                AnalysisRunOutput.ontology(v29Output),
                v31Live.input(),
                sources,
                v29Sha,
                v31Live.store(),
                v31Live.runId(),
                v31Live.sharedBudget()),
        v31Live.privateInputRef());
    JsonNode reopenedV31 = readCatalog(v31Reader, v31Run, v31Output);
    assertThat(reopenedV31.at("/derivedView/scopedRelations/schemaVersion").asText())
        .isEqualTo(OntologyReviewedComposition.SCOPED_LIVE_FULL_VIEW_VERSION);
    assertThat(reopenedV31.at("/derivedView/effectiveCatalog"))
        .isEqualTo(reopenedV29.at("/derivedView/effectiveCatalog"));
    assertThat(reopenedV31.at("/derivedView/scopedRelations/liveAmendments")).hasSize(1);
    JsonNode oldAmendment = reopenedV31.at("/derivedView/scopedRelations/liveAmendments/0");
    String oldItemRef = oldAmendment.path("itemRef").asText();
    assertThat(oldAmendment.path("recordRef").asText()).isEqualTo(recordRef);
    assertThat(oldAmendment.path("field").asText()).isEqualTo(selected.field());
    ObjectNode v31JournalBeforeV32 = journalSnapshot(v31Live);

    AnalysisRunId v32EvidenceRun = runId("scoped-live-evidence-v32-journal");
    var selector = new OntologyScopedScriptedPublicationFixture.ReplacementSelector(oldItemRef, 0);
    var v32Live = OntologyScopedScriptedPublicationFixture.run(
        (ObjectNode) reopenedV31,
        v31Output.sourceBasis(),
        sources,
        recordRef,
        selected.field(),
        firstSpan,
        secondSpan,
        selector,
        OntologyScopedScriptedPublicationFixture.Protocol.V3,
        journalRoot,
        v32EvidenceRun);
    ObjectNode v32JournalBeforeReopen = journalSnapshot(v32Live);
    String v31Sha = catalogSha(v31Reader, v31Run, v31Output);
    OntologyReviewedComposition.VerifiedScopedRelations v32Verified =
        OntologyReviewedComposition.openNativeScopedReadingsV3(
            v31Reader,
            v31Run,
            AnalysisRunOutput.ontology(v31Output),
            v32Live.input(),
            sources,
            v31Sha,
            v32Live.store(),
            v32Live.runId(),
            v32Live.sharedBudget(),
            v32Live.frozenLive(),
            v32Live.report(),
            10);
    AnalysisRunId v32Run = runId("scoped-live-evidence-v32-publication");
    OntologyPublication v32Publication =
        publisher.publishScopedRelations(v32Run, controls, v32Verified, v32Live.privateInputRef());
    OntologyRunOutput v32Output = outputFor(v31Output, v32Publication.checkpoint());
    OntologyArtifactReader v32Reader = OntologyArtifactReader.forScopedRelations(
        modules,
        steps,
        () ->
            OntologyReviewedComposition.openNativeScopedReadingsV3(
                v31Reader,
                v31Run,
                AnalysisRunOutput.ontology(v31Output),
                v32Live.input(),
                sources,
                v31Sha,
                v32Live.store(),
                v32Live.runId(),
                v32Live.sharedBudget(),
                v32Live.frozenLive(),
                v32Live.report(),
                10),
        v32Live.privateInputRef());
    JsonNode reopenedV32 = readCatalog(v32Reader, v32Run, v32Output);
    assertThat(reopenedV32.at("/derivedView/scopedRelations/schemaVersion").asText())
        .isEqualTo(OntologyReviewedComposition.SCOPED_LIVE_V3_VIEW_VERSION);
    assertThat(reopenedV32.at("/derivedView/effectiveCatalog"))
        .isEqualTo(reopenedV31.at("/derivedView/effectiveCatalog"));
    JsonNode supersession = reopenedV32.at("/derivedView/scopedRelations/evidenceSupersessions/0");
    assertThat(supersession.path("oldItemRef").asText()).isEqualTo(oldItemRef);
    assertThat(supersession.path("oldCitationIndex").asInt()).isZero();
    String newItemRef = supersession.path("newItemRef").asText();
    assertThat(newItemRef).isNotEqualTo(oldItemRef);
    JsonNode historicalCitation = evidenceIndexEntry(reopenedV32, oldItemRef, 0);
    JsonNode currentCitation = evidenceIndexEntry(reopenedV32, newItemRef, 0);
    assertThat(historicalCitation.path("status").asText()).isEqualTo("HISTORICAL");
    assertThat(currentCitation.path("status").asText()).isEqualTo("CURRENT");
    assertThat(historicalCitation.path("citation")).isNotEqualTo(currentCitation.path("citation"));
    assertThat(historicalCitation.at("/citation/unitRef").asText()).contains(firstSource.fileId().value());
    assertThat(currentCitation.at("/citation/unitRef").asText()).contains(secondSource.fileId().value());
    assertThat(v31Live.sharedBudget().cohortId()).isEqualTo(v32Live.sharedBudget().cohortId());
    int v31ModelStarts = readArtifactJson(v31Reader, v31Run, v31Output, BusinessOutputArtifactKey.ONTOLOGY_COVERAGE)
        .at("/execution/modelStarts").asInt();
    int v32ModelStarts = readArtifactJson(v32Reader, v32Run, v32Output, BusinessOutputArtifactKey.ONTOLOGY_COVERAGE)
        .at("/execution/modelStarts").asInt();
    assertThat(v31ModelStarts).isEqualTo(2);
    assertThat(v32ModelStarts).isEqualTo(2);
    int expectedSharedStarts = scriptedPredecessorStarts + v31ModelStarts + v32ModelStarts;
    assertThat(expectedSharedStarts).isEqualTo(7);
    assertThat(v32Live.store().ontologyReadingBudget(v32Live.sharedBudget())
        .path("observedStarts").asInt()).isEqualTo(expectedSharedStarts);

    ArtifactView html = v32Reader.read(
        v32Run,
        AnalysisRunOutput.ontology(v32Output),
        BusinessOutputArtifactKey.ONTOLOGY_VIEW_HTML,
        MAX_ARTIFACT_BYTES);
    assertThat(html.businessOutputArtifactKey()).isEqualTo(BusinessOutputArtifactKey.ONTOLOGY_VIEW_HTML);
    assertThat(html.schemaVersion()).isEqualTo("ontology-scoped-relation-catalog-v5");
    assertThat(html.mediaType()).isEqualTo("text/html");
    assertThat(html.contentUtf8()).contains(
        "scoped-relation-data", "CURRENT", "HISTORICAL", oldItemRef, newItemRef,
        firstSource.fileId().value(), secondSource.fileId().value());
    assertThat(journalSnapshot(v31Live)).isEqualTo(v31JournalBeforeV32);
    assertThat(journalSnapshot(v32Live)).isEqualTo(v32JournalBeforeReopen);
    Files.writeString(fixtureRoot.resolve("published-v32.html"), html.contentUtf8(), StandardCharsets.UTF_8);
    var semanticPolicies = OntologyCitationLifecycleContract.policies(JSON);
    var semanticModules = OntologyP09StorageFixture.moduleStore(handle, semanticPolicies);
    ArtifactControls semanticControls = new ArtifactControls(controls.toolchainSha256(), controls.profileSha256(),
        controls.schemaBundleSha256(), controls.promptBundleSha256(), semanticPolicies.reference());
    var semanticVerified = v32Verified.withSemanticCitationLifecyclePublication();
    AnalysisRunId semanticRun = runId("semantic-live-citation-publication");
    var semanticPublication = new OntologyCatalogPublisher(modules, steps, semanticModules, semanticControls)
        .publishScopedRelations(semanticRun, semanticControls, semanticVerified, v32Live.privateInputRef());
    OntologyRunOutput semanticOutput = outputFor(v31Output, semanticPublication.checkpoint());
    var semanticReader = OntologyArtifactReader.forScopedRelations(semanticModules, steps,
        () -> semanticVerified, v32Live.privateInputRef());
    assertThat(readCatalog(semanticReader, semanticRun, semanticOutput).at("/derivedView"))
        .isEqualTo(reopenedV32.at("/derivedView"));
    assertThat(journalSnapshot(v32Live)).isEqualTo(v32JournalBeforeReopen);
    runFreshJvmReopen(
        freshJvmDescriptor(
            storeRoot,
            fixtureRoot,
            journalRoot,
            publishedSource,
            parentPolicyRegistryBytes,
            parentOutput,
            v27Input,
            v27InputRef,
            v27Output,
            v28Input,
            v28InputRef,
            v28Output,
            v29Input,
            v29InputRef,
            v29ReviewJobs,
            v29Output,
            v31Live,
            v31Output,
            v32Live,
            v32Output,
            recordRef,
            selected.field(),
            firstSpan,
            secondSpan,
            oldItemRef,
            newItemRef,
            semanticOutput),
        fixtureRoot);
    assertThat(Files.readString(
            fixtureRoot.resolve("fresh-jvm-published-v32.html"), StandardCharsets.UTF_8))
        .isEqualTo(html.contentUtf8());
  }

  public static void main(String[] args) throws Exception {
    if (args.length != 2 || !"--fresh-v32".equals(args[0])) {
      throw new IllegalArgumentException("expected --fresh-v32 <descriptor>");
    }
    verifyFreshV32Process(Path.of(args[1]));
    System.out.println("fresh-v32=verified");
  }

  private static ObjectNode freshJvmDescriptor(
      Path storeRoot,
      Path fixtureRoot,
      Path journalRoot,
      VerifiedSourceFileActivationRangeR0Fixture.PublishedSource publishedSource,
      byte[] parentPolicyRegistryBytes,
      OntologyRunOutput v12Output,
      ObjectNode v27Input,
      ArtifactReference v27InputRef,
      OntologyRunOutput v27Output,
      ObjectNode v28Input,
      ArtifactReference v28InputRef,
      OntologyRunOutput v28Output,
      ObjectNode v29Input,
      ArtifactReference v29InputRef,
      ObjectNode v29ReviewJobs,
      OntologyRunOutput v29Output,
      OntologyScopedScriptedPublicationFixture.Result v31Live,
      OntologyRunOutput v31Output,
      OntologyScopedScriptedPublicationFixture.Result v32Live,
      OntologyRunOutput v32Output,
      String recordRef,
      String field,
      OntologyScopedScriptedPublicationFixture.SourceSpan firstSpan,
      OntologyScopedScriptedPublicationFixture.SourceSpan secondSpan,
      String oldItemRef,
      String newItemRef,
      OntologyRunOutput semanticOutput)
      throws Exception {
    OntologyRuntimeCodec codec = new OntologyRuntimeCodec();
    ObjectNode descriptor = N.objectNode().put("schemaVersion", "scoped-second-layer-fresh-v1");
    descriptor.put("runStore", storeRoot.toRealPath().toString());
    descriptor.put("fixtureRoot", fixtureRoot.toRealPath().toString());
    descriptor.put("journalRoot", journalRoot.toRealPath().toString());
    descriptor.put(
        "parentPolicyRegistryBase64",
        Base64.getEncoder().encodeToString(parentPolicyRegistryBytes));
    descriptor.set("publishedSource", encodePublishedSource(publishedSource));
    descriptor.set("v12Output", codec.outputJson(AnalysisRunOutput.ontology(v12Output)));
    descriptor.set("v27Input", v27Input.deepCopy());
    descriptor.set("v27InputRef", encodeArtifactReference(v27InputRef));
    descriptor.set("v27Output", codec.outputJson(AnalysisRunOutput.ontology(v27Output)));
    descriptor.set("v28Input", v28Input.deepCopy());
    descriptor.set("v28InputRef", encodeArtifactReference(v28InputRef));
    descriptor.set("v28Output", codec.outputJson(AnalysisRunOutput.ontology(v28Output)));
    descriptor.set("v29Input", v29Input.deepCopy());
    descriptor.set("v29InputRef", encodeArtifactReference(v29InputRef));
    descriptor.set("v29ReviewJobs", v29ReviewJobs.deepCopy());
    descriptor.set("v29Output", codec.outputJson(AnalysisRunOutput.ontology(v29Output)));
    descriptor.put("v31EvidenceRun", v31Live.runId().value());
    descriptor.set("v31Input", v31Live.input());
    descriptor.set("v31FrozenLive", v31Live.frozenLive());
    descriptor.set("v31Report", v31Live.report());
    descriptor.set("v31TaskRefs", v31Live.taskRefs());
    descriptor.set("v31InputRef", encodeArtifactReference(v31Live.privateInputRef()));
    descriptor.set("v31Output", codec.outputJson(AnalysisRunOutput.ontology(v31Output)));
    descriptor.put("v32EvidenceRun", v32Live.runId().value());
    descriptor.set("v32Input", v32Live.input());
    descriptor.set("v32FrozenLive", v32Live.frozenLive());
    descriptor.set("v32Report", v32Live.report());
    descriptor.set("v32TaskRefs", v32Live.taskRefs());
    descriptor.set("v32InputRef", encodeArtifactReference(v32Live.privateInputRef()));
    descriptor.set("v32Output", codec.outputJson(AnalysisRunOutput.ontology(v32Output)));
    descriptor.set("semanticOutput", codec.outputJson(AnalysisRunOutput.ontology(semanticOutput)));
    descriptor.put("recordRef", recordRef).put("field", field);
    descriptor.put("firstSpanPath", firstSpan.relativePath());
    descriptor.put("firstSpanStart", firstSpan.lineStart()).put("firstSpanEnd", firstSpan.lineEnd());
    descriptor.put("secondSpanPath", secondSpan.relativePath());
    descriptor.put("secondSpanStart", secondSpan.lineStart()).put("secondSpanEnd", secondSpan.lineEnd());
    descriptor.put("oldItemRef", oldItemRef).put("newItemRef", newItemRef);
    return descriptor;
  }

  private static ObjectNode encodePublishedSource(
      VerifiedSourceFileActivationRangeR0Fixture.PublishedSource source) {
    ObjectNode value = N.objectNode()
        .put("storeRoot", source.storeRoot().toAbsolutePath().toString())
        .put("archiveRoot", source.archiveRoot().toAbsolutePath().toString())
        .put("sourceVersionId", source.sourceVersionId());
    value.set("reportReference", encodeStepReference(source.reportReference()));
    value.set("sourceInventoryRef", encodeArtifactReference(source.sourceInventoryRef()));
    return value;
  }

  private static VerifiedSourceFileActivationRangeR0Fixture.PublishedSource decodePublishedSource(
      JsonNode value) throws Exception {
    CanonicalArtifactPolicyRegistry policies = SourcePreparationPolicyFixture.load(
        Path.of("tools/repository-run/source-preparation-artifact-policy-set-v1.json")
            .toAbsolutePath(),
        JSON);
    return new VerifiedSourceFileActivationRangeR0Fixture.PublishedSource(
        policies,
        Path.of(value.path("storeRoot").asText()),
        Path.of(value.path("archiveRoot").asText()),
        decodeStepReference(value.path("reportReference")),
        value.path("sourceVersionId").asText(),
        decodeArtifactReference(value.path("sourceInventoryRef")));
  }

  private static ObjectNode encodeStepReference(AnalysisStepPublicationReference reference) {
    ObjectNode value = N.objectNode();
    value.putObject("address")
        .put("runId", reference.address().runId().value())
        .put("analysisStepKey", reference.address().analysisStepKey().wireValue());
    value.put("analysisStepArtifactRoot", reference.analysisStepArtifactRoot().value());
    value.put("analysisStepReceiptId", reference.analysisStepReceiptId().value());
    value.put("analysisStepReceiptSha256", reference.analysisStepReceiptSha256().value());
    return value;
  }

  private static AnalysisStepPublicationReference decodeStepReference(JsonNode value) {
    JsonNode address = value.path("address");
    return new AnalysisStepPublicationReference(
        new AnalysisStepPublicationAddress(
            AnalysisRunId.parse(address.path("runId").asText()),
            AnalysisStepKey.parse(address.path("analysisStepKey").asText())),
        AnalysisStepArtifactRoot.parse(value.path("analysisStepArtifactRoot").asText()),
        AnalysisStepReceiptId.parse(value.path("analysisStepReceiptId").asText()),
        Sha256Digest.parse(value.path("analysisStepReceiptSha256").asText()));
  }

  private static ObjectNode encodeArtifactReference(ArtifactReference reference) {
    return N.objectNode()
        .put("artifactId", reference.artifactId().value())
        .put("sha256", reference.sha256().value());
  }

  private static ArtifactReference decodeArtifactReference(JsonNode value) {
    return new ArtifactReference(
        ArtifactId.parse(value.path("artifactId").asText()),
        Sha256Digest.parse(value.path("sha256").asText()));
  }

  private static void runFreshJvmReopen(ObjectNode descriptor, Path fixtureRoot) throws Exception {
    Path descriptorPath = fixtureRoot.resolve("fresh-v32-reopen.json");
    Files.write(descriptorPath, JSON.encodeCanonical(descriptor).copyToByteArray());
    String java = Path.of(System.getProperty("java.home"), "bin", "java").toString();
    String classpath = System.getProperty(
        "surefire.test.class.path", System.getProperty("java.class.path"));
    Path logPath = fixtureRoot.resolve("fresh-v32-jvm.log");
    Process process = new ProcessBuilder(
        java,
        "-cp",
        classpath,
        OntologyScopedSecondLayerPublicationIntegrationTest.class.getName(),
        "--fresh-v32",
        descriptorPath.toAbsolutePath().toString())
        .directory(Path.of("").toAbsolutePath().toFile())
        .redirectErrorStream(true)
        .redirectOutput(logPath.toFile())
        .start();
    boolean finished = process.waitFor(90, TimeUnit.SECONDS);
    if (!finished) {
      process.destroyForcibly();
      throw new AssertionError("fresh JVM v32 verification timed out");
    }
    String output = Files.readString(logPath, StandardCharsets.UTF_8);
    assertThat(process.exitValue()).withFailMessage("fresh JVM v32 verification failed:\n%s", output).isZero();
    assertThat(output).contains("fresh-v32=verified");
    assertThat(Files.exists(fixtureRoot.resolve("fresh-jvm-published-v32.html"))).isTrue();
    assertThat(Files.exists(fixtureRoot.resolve("fresh-jvm-evidence-receipt.json"))).isTrue();
  }

  private static void verifyFreshV32Process(Path descriptorPath) throws Exception {
    ObjectNode descriptor = (ObjectNode) JSON.parseCanonical(
        ImmutableBytes.copyOf(Files.readAllBytes(descriptorPath)));
    if (!"scoped-second-layer-fresh-v1".equals(descriptor.path("schemaVersion").asText())) {
      throw new IllegalArgumentException("fresh v32 fixture descriptor schema is invalid");
    }
    Path fixtureRoot = Path.of(descriptor.path("fixtureRoot").asText());
    Path journalRoot = Path.of(descriptor.path("journalRoot").asText());
    VerifiedSourceFileActivationRangeR0Fixture.PublishedSource publishedSource =
        decodePublishedSource(descriptor.path("publishedSource"));
    VerifiedSourceTextSet sources = publishedSource.reopenTexts();
    OntologyRuntimeCodec codec = new OntologyRuntimeCodec();
    OntologyRunOutput v12Output = codec.outputFromJson((ObjectNode) descriptor.path("v12Output")).ontologyOutput();
    OntologyRunOutput v27Output = codec.outputFromJson((ObjectNode) descriptor.path("v27Output")).ontologyOutput();
    OntologyRunOutput v28Output = codec.outputFromJson((ObjectNode) descriptor.path("v28Output")).ontologyOutput();
    OntologyRunOutput v29Output = codec.outputFromJson((ObjectNode) descriptor.path("v29Output")).ontologyOutput();
    OntologyRunOutput v31Output = codec.outputFromJson((ObjectNode) descriptor.path("v31Output")).ontologyOutput();
    OntologyRunOutput v32Output = codec.outputFromJson((ObjectNode) descriptor.path("v32Output")).ontologyOutput();
    ObjectNode v27Input = (ObjectNode) descriptor.path("v27Input");
    ObjectNode v28Input = (ObjectNode) descriptor.path("v28Input");
    ObjectNode v29Input = (ObjectNode) descriptor.path("v29Input");
    ObjectNode v29ReviewJobs = (ObjectNode) descriptor.path("v29ReviewJobs");
    ObjectNode v31Input = (ObjectNode) descriptor.path("v31Input");
    ObjectNode v31FrozenLive = (ObjectNode) descriptor.path("v31FrozenLive");
    ObjectNode v31Report = (ObjectNode) descriptor.path("v31Report");
    ObjectNode v32Input = (ObjectNode) descriptor.path("v32Input");
    ObjectNode v32FrozenLive = (ObjectNode) descriptor.path("v32FrozenLive");
    ObjectNode v32Report = (ObjectNode) descriptor.path("v32Report");
    ArtifactReference v27InputRef = decodeArtifactReference(descriptor.path("v27InputRef"));
    ArtifactReference v28InputRef = decodeArtifactReference(descriptor.path("v28InputRef"));
    ArtifactReference v29InputRef = decodeArtifactReference(descriptor.path("v29InputRef"));
    ArtifactReference v31InputRef = decodeArtifactReference(descriptor.path("v31InputRef"));
    ArtifactReference v32InputRef = decodeArtifactReference(descriptor.path("v32InputRef"));
    String recordRef = descriptor.path("recordRef").asText();
    String field = descriptor.path("field").asText();
    AnalysisRunId v31EvidenceRun = AnalysisRunId.parse(descriptor.path("v31EvidenceRun").asText());
    AnalysisRunId v32EvidenceRun = AnalysisRunId.parse(descriptor.path("v32EvidenceRun").asText());

    byte[] parentPolicyBytes = Base64.getDecoder().decode(descriptor.path("parentPolicyRegistryBase64").asText());
    CanonicalArtifactPolicyRegistry parentPolicies = CanonicalArtifactPolicyRegistry.load(
        ImmutableBytes.copyOf(parentPolicyBytes), JSON);
    assertThat(parentPolicies.reference()).isEqualTo(policyRegistry().reference());
    CanonicalArtifactPolicyRegistry policies = policyRegistry();
    try (RunStoreHandle handle = org.sourceanalysis.app.artifact.RunStoreBootstrap.open(
        Path.of(descriptor.path("runStore").asText()))) {
      CanonicalModuleArtifactStore parentModules = OntologyP09StorageFixture.moduleStore(handle, parentPolicies);
      CanonicalAnalysisStepArtifactStore parentSteps = OntologyP09StorageFixture.stepStore(handle, parentPolicies);
      CanonicalModuleArtifactStore modules = OntologyP09StorageFixture.moduleStore(handle, policies);
      CanonicalAnalysisStepArtifactStore steps = OntologyP09StorageFixture.stepStore(handle, policies);
      ArtifactControls controls = OntologyP09StorageFixture.controls(policies);
      OntologyCatalogPublisher publisher = new OntologyCatalogPublisher(modules, steps, modules, controls);
      OntologyArtifactReader parentReader = new OntologyArtifactReader(parentModules, parentSteps);

      AnalysisRunId v12Run = v12Output.catalogCheckpoint().address().runId();
      AnalysisRunId v27Run = v27Output.catalogCheckpoint().address().runId();
      AnalysisRunId v28Run = v28Output.catalogCheckpoint().address().runId();
      AnalysisRunId v29Run = v29Output.catalogCheckpoint().address().runId();
      AnalysisRunId v31Run = v31Output.catalogCheckpoint().address().runId();
      AnalysisRunId v32Run = v32Output.catalogCheckpoint().address().runId();

      JsonNode v12Catalog = readCatalog(parentReader, v12Run, v12Output);
      String v12Sha = catalogSha(parentReader, v12Run, v12Output);
      OntologyArtifactReader v27Reader = OntologyArtifactReader.forReviewedCompositions(
          modules,
          steps,
          () -> OntologyReviewedComposition.open(
              parentReader,
              v12Run,
              AnalysisRunOutput.ontology(v12Output),
              v27Input,
              sources,
              "SOURCE_REVIEWER",
              v12Sha),
          v27InputRef);
      JsonNode v27Catalog = readCatalog(v27Reader, v27Run, v27Output);
      String v27Sha = catalogSha(v27Reader, v27Run, v27Output);
      OntologyArtifactReader v28Reader = OntologyArtifactReader.forScopedRelations(
          modules,
          steps,
          () -> OntologyReviewedComposition.openScopedRelations(
              v27Reader,
              v27Run,
              AnalysisRunOutput.ontology(v27Output),
              v28Input,
              sources,
              "SOURCE_REVIEWER",
              v27Sha),
          v28InputRef);
      JsonNode v28Catalog = readCatalog(v28Reader, v28Run, v28Output);
      String v28Sha = catalogSha(v28Reader, v28Run, v28Output);
      OntologyArtifactReader v29Reader = OntologyArtifactReader.forScopedRelations(
          modules,
          steps,
          () -> OntologyReviewedComposition.openScopedRepairs(
              v28Reader,
              v28Run,
              AnalysisRunOutput.ontology(v28Output),
              v29Input,
              sources,
              v29ReviewJobs,
              v28Sha),
          v29InputRef);
      JsonNode v29Catalog = readCatalog(v29Reader, v29Run, v29Output);
      String v29Sha = catalogSha(v29Reader, v29Run, v29Output);

      PrivateModelJobResultStore v31Store = new PrivateModelJobResultStore(journalRoot, v31EvidenceRun, "ontology-refinement");
      PrivateModelJobResultStore.ReadingBudgetBinding v31Budget = v31Store.bindOntologyReadingBudget(
          sourceBasisSha256(v29Output.sourceBasis()), List.of(recordRef), 10, 1);
      ArrayNode v31AuthenticatedSessions = OntologyRecordCorrectionLoop.reopenScopedLiveSessions(
          v31Store, v31EvidenceRun, (ArrayNode) v31FrozenLive.path("goals"), v31Report);
      assertThat(sha256(JSON.encodeCanonical(v31Input.path("sessions")).copyToByteArray()))
          .isEqualTo(sha256(JSON.encodeCanonical(v31AuthenticatedSessions).copyToByteArray()));
      v31Input.set("sessions", v31AuthenticatedSessions);
      v31Input.set("executionTaskRefs", startedTaskRefs(v31Store, v31EvidenceRun, v31Report));
      OntologyArtifactReader v31Reader = OntologyArtifactReader.forScopedRelations(
          modules,
          steps,
          () -> OntologyReviewedComposition.openNativeScopedReadings(
              v29Reader,
              v29Run,
              AnalysisRunOutput.ontology(v29Output),
              v31Input,
              sources,
              v29Sha,
              v31Store,
              v31EvidenceRun,
              v31Budget),
          v31InputRef);
      ObjectNode v31JournalBefore = journalSnapshot(v31Store, v31EvidenceRun, descriptor.path("v31TaskRefs"));
      JsonNode v31Catalog = readCatalog(v31Reader, v31Run, v31Output);
      String v31Sha = catalogSha(v31Reader, v31Run, v31Output);

      PrivateModelJobResultStore v32Store = new PrivateModelJobResultStore(journalRoot, v32EvidenceRun, "ontology-refinement");
      PrivateModelJobResultStore.ReadingBudgetBinding v32Budget = v32Store.bindOntologyReadingBudget(
          sourceBasisSha256(v31Output.sourceBasis()), List.of(recordRef), 10, 1);
      ArrayNode v32AuthenticatedSessions = OntologyRecordCorrectionLoop.reopenScopedLiveSessions(
          v32Store, v32EvidenceRun, (ArrayNode) v32FrozenLive.path("goals"), v32Report);
      ArrayNode v32AuthenticatedObservations = OntologyRecordCorrectionLoop.reopenScopedLiveObservations(
          v32Store, v32EvidenceRun, (ArrayNode) v32FrozenLive.path("goals"), v32Report, 10);
      assertThat(sha256(JSON.encodeCanonical(v32Input.path("sessions")).copyToByteArray()))
          .isEqualTo(sha256(JSON.encodeCanonical(v32AuthenticatedSessions).copyToByteArray()));
      assertThat(sha256(JSON.encodeCanonical(v32Input.path("scopeObservations")).copyToByteArray()))
          .isEqualTo(sha256(JSON.encodeCanonical(v32AuthenticatedObservations).copyToByteArray()));
      v32Input.set("sessions", v32AuthenticatedSessions);
      v32Input.set("scopeObservations", v32AuthenticatedObservations);
      v32Input.set("executionTaskRefs", startedTaskRefs(v32Store, v32EvidenceRun, v32Report));
      v32Input.set("sourceUnits", v32FrozenLive.at("/scopeDeclaration/sourceUnits").deepCopy());
      v32Input.set("recordPreimages", v32FrozenLive.at("/selection/recordPreimages").deepCopy());
      ArrayNode v32Replacements = N.arrayNode();
      for (JsonNode group : v32FrozenLive.at("/scopeDeclaration/scopes")) {
        if (group.path("evidenceReplacements").isArray()) {
          v32Replacements.addAll((ArrayNode) group.path("evidenceReplacements"));
        }
      }
      v32Input.set("evidenceReplacements", v32Replacements);
      ObjectNode v32JournalBefore = journalSnapshot(v32Store, v32EvidenceRun, descriptor.path("v32TaskRefs"));
      OntologyArtifactReader v32Reader = OntologyArtifactReader.forScopedRelations(
          modules,
          steps,
          () -> OntologyReviewedComposition.openNativeScopedReadingsV3(
              v31Reader,
              v31Run,
              AnalysisRunOutput.ontology(v31Output),
              v32Input,
              sources,
              v31Sha,
              v32Store,
              v32EvidenceRun,
              v32Budget,
              v32FrozenLive,
              v32Report,
              10),
          v32InputRef);
      JsonNode v32Catalog = readCatalog(v32Reader, v32Run, v32Output);
      OntologyRunOutput semanticOutput = codec.outputFromJson((ObjectNode) descriptor.path("semanticOutput")).ontologyOutput();
      AnalysisRunId semanticRun = semanticOutput.catalogCheckpoint().address().runId();
      var semanticModules = OntologyP09StorageFixture.moduleStore(handle, OntologyCitationLifecycleContract.policies(JSON));
      OntologyArtifactReader semanticReader = OntologyArtifactReader.forScopedRelations(
          semanticModules, steps,
          () -> OntologyReviewedComposition.openNativeScopedReadingsV3(v31Reader, v31Run,
              AnalysisRunOutput.ontology(v31Output), v32Input, sources, v31Sha,
              v32Store, v32EvidenceRun, v32Budget, v32FrozenLive, v32Report, 10)
              .withSemanticCitationLifecyclePublication(), v32InputRef);
      assertThat(readCatalog(semanticReader, semanticRun, semanticOutput).at("/derivedView"))
          .isEqualTo(v32Catalog.at("/derivedView"));
      ArtifactView semanticHtml = semanticReader.read(semanticRun, AnalysisRunOutput.ontology(semanticOutput),
          BusinessOutputArtifactKey.ONTOLOGY_VIEW_HTML, MAX_ARTIFACT_BYTES);
      assertThat(semanticHtml.schemaVersion()).isEqualTo(OntologyCitationLifecycleContract.schema("catalog"));
      assertThat(semanticHtml.contentUtf8()).contains("CURRENT", "HISTORICAL",
          descriptor.path("oldItemRef").asText(), descriptor.path("newItemRef").asText());
      Files.writeString(fixtureRoot.resolve("fresh-jvm-semantic-live.html"), semanticHtml.contentUtf8(), StandardCharsets.UTF_8);

      assertThat(v27Catalog.at("/derivedView/effectiveCatalog")).isEqualTo(v12Catalog.at("/derivedView/effectiveCatalog"));
      assertThat(v28Catalog.at("/derivedView/effectiveCatalog")).isEqualTo(v27Catalog.at("/derivedView/effectiveCatalog"));
      assertThat(v29Catalog.at("/derivedView/effectiveCatalog")).isEqualTo(v28Catalog.at("/derivedView/effectiveCatalog"));
      assertThat(v31Catalog.at("/derivedView/effectiveCatalog")).isEqualTo(v29Catalog.at("/derivedView/effectiveCatalog"));
      assertThat(v32Catalog.at("/derivedView/effectiveCatalog")).isEqualTo(v31Catalog.at("/derivedView/effectiveCatalog"));

      String oldItemRef = descriptor.path("oldItemRef").asText();
      String newItemRef = descriptor.path("newItemRef").asText();
      JsonNode historical = evidenceIndexEntry(v32Catalog, oldItemRef, 0);
      JsonNode current = evidenceIndexEntry(v32Catalog, newItemRef, 0);
      assertThat(historical.path("status").asText()).isEqualTo("HISTORICAL");
      assertThat(current.path("status").asText()).isEqualTo("CURRENT");
      assertThat(historical.path("citation")).isNotEqualTo(current.path("citation"));
      assertThat(historical.at("/citation/unitRef").asText()).contains(
          sourceAt(sources, descriptor.path("firstSpanPath").asText()).fileId().value());
      assertThat(current.at("/citation/unitRef").asText()).contains(
          sourceAt(sources, descriptor.path("secondSpanPath").asText()).fileId().value());
      assertThat(v31Budget.cohortId()).isEqualTo(v32Budget.cohortId());
      int v28SupplementalStarts = v28Catalog.at("/derivedView/scopedRelations/historyReceipts/0/supplementalStarts").asInt();
      int v29PairStarts = v29Catalog.at("/derivedView/scopedRelations/modelReviewReceipts/0/historicalStarts").asInt();
      int v31ModelStarts = readArtifactJson(v31Reader, v31Run, v31Output, BusinessOutputArtifactKey.ONTOLOGY_COVERAGE)
          .at("/execution/modelStarts").asInt();
      int v32ModelStarts = readArtifactJson(v32Reader, v32Run, v32Output, BusinessOutputArtifactKey.ONTOLOGY_COVERAGE)
          .at("/execution/modelStarts").asInt();
      int scriptedPredecessorStarts = v28SupplementalStarts + v29PairStarts;
      assertThat(v28SupplementalStarts).isEqualTo(1);
      assertThat(v29PairStarts).isEqualTo(2);
      assertThat(scriptedPredecessorStarts).isEqualTo(3);
      assertThat(v31ModelStarts).isEqualTo(2);
      assertThat(v32ModelStarts).isEqualTo(2);
      int expectedSharedStarts = scriptedPredecessorStarts + v31ModelStarts + v32ModelStarts;
      assertThat(expectedSharedStarts).isEqualTo(7);
      assertThat(v31Store.ontologyReadingBudget(v31Budget).path("observedStarts").asInt())
          .isEqualTo(expectedSharedStarts);

      List<BusinessOutputArtifactKey> visibleKeys = OntologyArtifactReader.receiptVisibleKeys("v32");
      assertThat(visibleKeys).containsExactly(
          BusinessOutputArtifactKey.ONTOLOGY_CATALOG,
          BusinessOutputArtifactKey.ONTOLOGY_COVERAGE,
          BusinessOutputArtifactKey.ONTOLOGY_ADMISSION,
          BusinessOutputArtifactKey.ONTOLOGY_VIEW_MARKDOWN,
          BusinessOutputArtifactKey.ONTOLOGY_VIEW_HTML,
          BusinessOutputArtifactKey.ONTOLOGY_BUSINESS_READING);
      ObjectNode visibleArtifactReceipt = N.objectNode();
      for (BusinessOutputArtifactKey key : visibleKeys) {
        ArtifactView view = v32Reader.read(v32Run, AnalysisRunOutput.ontology(v32Output), key, MAX_ARTIFACT_BYTES);
        visibleArtifactReceipt.put(key.name(), view.immutableReference().sha256().value());
      }
      assertThatThrownBy(() -> v32Reader.read(
              v32Run,
              AnalysisRunOutput.ontology(v32Output),
              BusinessOutputArtifactKey.ONTOLOGY_SOURCE_MAP,
              MAX_ARTIFACT_BYTES))
          .isInstanceOf(IllegalArgumentException.class);

      ArtifactView html = v32Reader.read(
          v32Run,
          AnalysisRunOutput.ontology(v32Output),
          BusinessOutputArtifactKey.ONTOLOGY_VIEW_HTML,
          MAX_ARTIFACT_BYTES);
      assertThat(html.businessOutputArtifactKey()).isEqualTo(BusinessOutputArtifactKey.ONTOLOGY_VIEW_HTML);
      assertThat(html.schemaVersion()).isEqualTo("ontology-scoped-relation-catalog-v5");
      assertThat(html.mediaType()).isEqualTo("text/html");
      assertThat(html.contentUtf8()).contains("CURRENT", "HISTORICAL", oldItemRef, newItemRef);
      assertThat(journalSnapshot(v31Store, v31EvidenceRun, descriptor.path("v31TaskRefs"))).isEqualTo(v31JournalBefore);
      assertThat(journalSnapshot(v32Store, v32EvidenceRun, descriptor.path("v32TaskRefs"))).isEqualTo(v32JournalBefore);
      Files.writeString(fixtureRoot.resolve("fresh-jvm-published-v32.html"), html.contentUtf8(), StandardCharsets.UTF_8);
      ObjectNode receipt = N.objectNode().put("schemaVersion", "scoped-second-layer-fresh-receipt-v1");
      receipt.put("verificationProcess", "new-jvm");
      receipt.put("v12RunId", v12Run.value()).put("v27RunId", v27Run.value())
          .put("v28RunId", v28Run.value()).put("v29RunId", v29Run.value())
          .put("v31RunId", v31Run.value()).put("v32RunId", v32Run.value());
      receipt.put("v31EvidenceRunId", v31EvidenceRun.value()).put("v32EvidenceRunId", v32EvidenceRun.value());
      receipt.put("recordRef", recordRef).put("field", field);
      receipt.put("sourceSnapshotId", sources.snapshotId());
      receipt.put("sourceBasisSha256", sourceBasisSha256(v32Output.sourceBasis()));
      receipt.put("effectiveCatalogSha256", sha256(JSON.encodeCanonical(v32Catalog.at("/derivedView/effectiveCatalog")).copyToByteArray()));
      receipt.put("v32CatalogSha256", html.immutableReference().sha256().value());
      receipt.put("htmlSchema", html.schemaVersion()).put("htmlMediaType", html.mediaType())
          .put("htmlSourceCatalogSha256", html.immutableReference().sha256().value())
          .put("renderedHtmlSha256", sha256(html.contentUtf8().getBytes(StandardCharsets.UTF_8)));
      receipt.put("oldItemRef", oldItemRef).put("newItemRef", newItemRef);
      receipt.put("oldCitationStatus", historical.path("status").asText());
      receipt.put("currentCitationStatus", current.path("status").asText());
      receipt.put("oldSourcePath", descriptor.path("firstSpanPath").asText());
      receipt.put("newSourcePath", descriptor.path("secondSpanPath").asText());
      receipt.put("oldCitationStartLine", descriptor.path("firstSpanStart").asInt());
      receipt.put("oldCitationEndLine", descriptor.path("firstSpanEnd").asInt());
      receipt.put("newCitationStartLine", descriptor.path("secondSpanStart").asInt());
      receipt.put("newCitationEndLine", descriptor.path("secondSpanEnd").asInt());
      receipt.put("oldCitationUnitRef", historical.at("/citation/unitRef").asText());
      receipt.put("newCitationUnitRef", current.at("/citation/unitRef").asText());
      receipt.put("scriptedPredecessorReadingStarts", v28SupplementalStarts);
      receipt.put("scriptedPredecessorCorrectionReviewStarts", v29PairStarts);
      receipt.put("scriptedPredecessorStarts", scriptedPredecessorStarts);
      receipt.put("v31ModelStarts", v31ModelStarts).put("v32ModelStarts", v32ModelStarts);
      receipt.put("observedStarts", v31Store.ontologyReadingBudget(v31Budget).path("observedStarts").asInt());
      receipt.set("visibleArtifactHashes", visibleArtifactReceipt);
      receipt.put("privateSourceMapDenied", true);
      receipt.put("v31JournalSnapshotSha256", sha256(JSON.encodeCanonical(v31JournalBefore).copyToByteArray()));
      receipt.put("v32JournalSnapshotSha256", sha256(JSON.encodeCanonical(v32JournalBefore).copyToByteArray()));
      Files.write(fixtureRoot.resolve("fresh-jvm-evidence-receipt.json"), JSON.encodeCanonical(receipt).copyToByteArray());
    }
  }

  private static ObjectNode journalSnapshot(
      PrivateModelJobResultStore store, AnalysisRunId runId, JsonNode taskRefs) {
    ObjectNode snapshot = N.objectNode();
    for (JsonNode task : taskRefs) {
      String key = task.asText();
      snapshot.set(key, OntologyReviewedComposition.authenticateNativeReading(store, runId, key));
    }
    return snapshot;
  }

  private static ArrayNode startedTaskRefs(
      PrivateModelJobResultStore store, AnalysisRunId runId, JsonNode report) {
    ArrayNode result = N.arrayNode();
    for (JsonNode task : report.path("tasks")) {
      String key = task.asText();
      if (store.readOntologyStarted(runId, key).isPresent()) result.add(key);
    }
    return result;
  }

  private static String sourceBasisSha256(SelectedSourceBasis sourceBasis) {
    return sha256(JSON.encodeCanonical(OntologyRuntimeCodec.encodeSelectedSourceBasis(sourceBasis)).copyToByteArray());
  }

  private static ObjectNode emptyScopedRelationsInput(JsonNode catalog, VerifiedSourceTextSet sources) {
    ObjectNode input = N.objectNode()
        .put("schemaVersion", OntologyReviewedComposition.SCOPED_INPUT_VERSION)
        .put("sourceSnapshotId", sources.snapshotId());
    addSourceUnits(input, sources);
    ObjectNode preimages = input.putObject("objectPreimages");
    for (JsonNode object : catalog.at("/derivedView/effectiveCatalog/objects")) {
      preimages.put(object.path("id").asText(), OntologyReviewedCompositionTest.canonicalHash(object));
    }
    input.putArray("tasks");
    input.putArray("questions");
    input.putArray("selectedClaims");
    input.putArray("qualifications");
    ObjectNode review = N.objectNode()
        .put("schemaVersion", "object-boundary-source-review-v1")
        .put("reviewer", "SOURCE_REVIEWER");
    review.putArray("accepted");
    review.putArray("rejected");
    OntologyReviewedCompositionTest.transport(input.putObject("review"), "original", review);
    return input;
  }

  private static ObjectNode emptyReviewedCompositionInput(
      JsonNode catalog, VerifiedSourceTextSet sources) {
    ObjectNode input = N.objectNode()
        .put("schemaVersion", OntologyReviewedComposition.INPUT_VERSION)
        .put("sourceSnapshotId", sources.snapshotId());
    addSourceUnits(input, sources);
    ObjectNode preimages = input.putObject("objectPreimages");
    for (JsonNode object : catalog.at("/derivedView/effectiveCatalog/objects")) {
      preimages.put(object.path("id").asText(), OntologyReviewedCompositionTest.canonicalHash(object));
    }
    input.putArray("tasks");
    input.putArray("questions");
    ObjectNode review = N.objectNode()
        .put("schemaVersion", "object-boundary-source-review-v1")
        .put("reviewer", "SOURCE_REVIEWER");
    review.putArray("accepted");
    review.putArray("rejected");
    OntologyReviewedCompositionTest.transport(input.putObject("review"), "original", review);
    return input;
  }

  private static ObjectNode emptyScopedRepairsInput(JsonNode catalog, VerifiedSourceTextSet sources) {
    ObjectNode input = N.objectNode()
        .put("schemaVersion", OntologyReviewedComposition.SCOPED_REPAIR_INPUT_VERSION)
        .put("sourceSnapshotId", sources.snapshotId());
    addSourceUnits(input, sources);
    ObjectNode preimages = input.putObject("objectPreimages");
    for (JsonNode object : catalog.at("/derivedView/effectiveCatalog/objects")) {
      preimages.put(object.path("id").asText(), OntologyReviewedCompositionTest.canonicalHash(object));
    }
    input.putArray("issueOrigins");
    input.putArray("savedRepairPairs");
    return input;
  }

  private static void addSourceUnits(ObjectNode input, VerifiedSourceTextSet sources) {
    var units = input.putArray("sourceUnits");
    for (VerifiedSourceTextDocument document : sources.documents()) {
      String text = new String(document.rawUtf8().copyToByteArray(), StandardCharsets.UTF_8);
      int lineCount = text.split("\n", -1).length;
      units.addObject()
          .put("id", "source:" + document.fileId().value())
          .put("relativePath", document.path())
          .put("sourceSha256", document.sha256().value())
          .put("lineStart", 1)
          .put("lineEnd", lineCount)
          .put("bodySha256", sha256(document.rawUtf8().copyToByteArray()));
    }
  }

  private static VerifiedSourceTextDocument sourceAt(VerifiedSourceTextSet sources, String path) {
    return sources.documents().stream()
        .filter(document -> path.equals(document.path()))
        .findFirst()
        .orElseThrow(() -> new AssertionError("expected scripted source document: " + path));
  }

  private static TargetField firstEditableTarget(JsonNode catalog) {
    for (String bucket : List.of(
        "objects", "properties", "records", "detailLines", "relations", "actions", "rules",
        "measures", "metrics", "dimensions", "effects", "processes")) {
      for (JsonNode row : catalog.path(bucket)) {
        String ref = row.path("id").asText(row.path("key").asText());
        if (ref.isBlank()) continue;
        for (String field : List.of("meaning", "name", "identity", "businessUnit", "valueType")) {
          JsonNode value = row.path(field);
          if (value.isTextual() && !value.asText().isBlank()) return new TargetField(ref, field);
        }
      }
    }
    throw new AssertionError(
        "v29 fixture has no record with a nonblank textual editable field (meaning/name/identity/businessUnit/valueType)");
  }

  private static OntologyScopedScriptedPublicationFixture.SourceSpan sourceSpan(
      VerifiedSourceTextDocument document) {
    String text = new String(document.rawUtf8().copyToByteArray(), StandardCharsets.UTF_8);
    return new OntologyScopedScriptedPublicationFixture.SourceSpan(
        document.path(), 1, text.split("\n", -1).length);
  }

  private static JsonNode evidenceIndexEntry(JsonNode catalog, String itemRef, int citationIndex) {
    for (JsonNode value : catalog.at("/derivedView/scopedRelations/evidenceIndex")) {
      if (itemRef.equals(value.path("itemRef").asText())
          && citationIndex == value.path("citationIndex").asInt(-1)) return value;
    }
    throw new AssertionError("expected evidence index entry: " + itemRef + " / " + citationIndex);
  }

  private static ObjectNode journalSnapshot(OntologyScopedScriptedPublicationFixture.Result result) {
    ObjectNode snapshot = N.objectNode();
    for (JsonNode task : result.taskRefs()) {
      String key = task.asText();
      snapshot.set(key, OntologyReviewedComposition.authenticateNativeReading(
          result.store(), result.runId(), key));
    }
    return snapshot;
  }

  private static OntologyRunOutput outputFor(
      OntologyRunOutput original, ModulePublicationReference checkpoint) {
    return new OntologyRunOutput(
        OntologyRunOutput.Kind.ONTOLOGY_SCOPED_CATALOG,
        null,
        checkpoint,
        original.evidencePublication(),
        original.sourceBasis(),
        original.manifestFingerprint(),
        true,
        original.contractComplete(),
        original.requiredScopeComplete(),
        original.semanticReviewState());
  }

  private static JsonNode readCatalog(
      OntologyArtifactReader reader, AnalysisRunId run, OntologyRunOutput output) {
    return readArtifactJson(reader, run, output, BusinessOutputArtifactKey.ONTOLOGY_CATALOG);
  }

  private static JsonNode readArtifactJson(
      OntologyArtifactReader reader,
      AnalysisRunId run,
      OntologyRunOutput output,
      BusinessOutputArtifactKey key) {
    return JSON.parseCanonical(
        ImmutableBytes.copyOf(
            reader.read(run, AnalysisRunOutput.ontology(output), key, MAX_ARTIFACT_BYTES)
                .contentUtf8().getBytes(StandardCharsets.UTF_8)));
  }

  private static String catalogSha(
      OntologyArtifactReader reader, AnalysisRunId run, OntologyRunOutput output) {
    return reader.read(
            run,
            AnalysisRunOutput.ontology(output),
            BusinessOutputArtifactKey.ONTOLOGY_CATALOG,
            MAX_ARTIFACT_BYTES)
        .immutableReference()
        .sha256()
        .value();
  }

  private static ArtifactReference privateInput(String name, ObjectNode value) {
    String digest = sha256(JSON.encodeCanonical(value).copyToByteArray());
    return new ArtifactReference(
        ArtifactId.parse("ontology-scoped-input:" + digest), Sha256Digest.parse(digest));
  }

  private static CanonicalArtifactPolicyRegistry policyRegistry() throws Exception {
    try (var input =
        OntologyScopedSecondLayerPublicationIntegrationTest.class.getResourceAsStream(
            "/org/sourceanalysis/app/artifact/policies/output-policy-v31.json")) {
      if (input == null) throw new AssertionError("v31 output policy fixture is missing");
      return CanonicalArtifactPolicyRegistry.load(
          ImmutableBytes.copyOf(input.readAllBytes()), JSON);
    }
  }

  private static String sha256(byte[] bytes) {
    return OntologyPublicationSupport.sha256Hex(bytes);
  }

  private static AnalysisRunId runId(String name) {
    return AnalysisRunId.parse(
        "analysis-run:" + sha256(name.getBytes(StandardCharsets.UTF_8)));
  }

  private record TargetField(String recordRef, String field) {}
}
