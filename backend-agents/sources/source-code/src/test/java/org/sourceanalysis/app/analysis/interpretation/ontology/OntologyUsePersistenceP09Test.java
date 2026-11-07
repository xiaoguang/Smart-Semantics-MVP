package org.sourceanalysis.app.analysis.interpretation.ontology;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.api.Assertions.assertAll;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;
import org.junit.jupiter.api.io.TempDir;
import org.sourceanalysis.app.adapter.provider.StructuredModelProvider;
import org.sourceanalysis.app.adapter.provider.StructuredModelProviderFailure;
import org.sourceanalysis.app.adapter.provider.StructuredModelRawCapture;
import org.sourceanalysis.app.adapter.provider.StructuredModelRequest;
import org.sourceanalysis.app.adapter.provider.StructuredModelResponse;
import org.sourceanalysis.app.analysis.inventory.VerifiedSourceTextDocument;
import org.sourceanalysis.app.analysis.inventory.VerifiedSourceTextSet;
import org.sourceanalysis.app.analysis.knowledge.OntologyCatalogPublisher;
import org.sourceanalysis.app.analysis.knowledge.OntologyCheckpointPublisher;
import org.sourceanalysis.app.analysis.knowledge.OntologyCheckpointReader;
import org.sourceanalysis.app.analysis.knowledge.OntologyDiscoveryCoordinator;
import org.sourceanalysis.app.analysis.knowledge.OntologyPublication;
import org.sourceanalysis.app.analysis.knowledge.OntologyPublicationSupport;
import org.sourceanalysis.app.analysis.knowledge.OntologyRefinementInput;
import org.sourceanalysis.app.analysis.knowledge.OntologyRefinementMaterial;
import org.sourceanalysis.app.analysis.knowledge.OntologyRefinementOverlay;
import org.sourceanalysis.app.analysis.knowledge.OntologyReviewedSupplement;
import org.sourceanalysis.app.analysis.knowledge.OntologyUseCatalogInput;
import org.sourceanalysis.app.analysis.knowledge.OntologyUseCheckpoint;
import org.sourceanalysis.app.analysis.knowledge.OntologyUsePublicationContext;
import org.sourceanalysis.app.analysis.knowledge.OntologyUseSelection;
import org.sourceanalysis.app.analysis.interpretation.ModelRuntimeIdentityV1;
import org.sourceanalysis.app.artifact.AnalysisRunId;
import org.sourceanalysis.app.artifact.AnalysisStepKey;
import org.sourceanalysis.app.artifact.AnalysisStepModuleAddress;
import org.sourceanalysis.app.artifact.ArtifactControls;
import org.sourceanalysis.app.artifact.ArtifactId;
import org.sourceanalysis.app.artifact.ArtifactReference;
import org.sourceanalysis.app.artifact.CanonicalAnalysisStepArtifactStore;
import org.sourceanalysis.app.artifact.CanonicalArtifactPolicyRegistry;
import org.sourceanalysis.app.artifact.CanonicalJsonCodec;
import org.sourceanalysis.app.artifact.CanonicalModuleArtifactStore;
import org.sourceanalysis.app.artifact.CanonicalModulePayload;
import org.sourceanalysis.app.artifact.ImmutableBytes;
import org.sourceanalysis.app.artifact.InstalledModulePublication;
import org.sourceanalysis.app.artifact.ModuleInstallRequest;
import org.sourceanalysis.app.artifact.ModulePublicationReference;
import org.sourceanalysis.app.artifact.OntologyP09StorageFixture;
import org.sourceanalysis.app.artifact.ReopenedModulePublication;
import org.sourceanalysis.app.artifact.RunStoreBootstrap;
import org.sourceanalysis.app.artifact.RunStoreHandle;
import org.sourceanalysis.app.artifact.Sha256Digest;
import org.sourceanalysis.app.artifact.VerifiedCanonicalPayload;
import org.sourceanalysis.app.runtime.BusinessOutputArtifactKey;
import org.sourceanalysis.app.runtime.OntologyArtifactReader;
import org.sourceanalysis.app.runtime.SelectedSourceBasis;
import org.sourceanalysis.app.runtime.modeljob.ModelJobExecutionConfiguration;
import org.sourceanalysis.app.runtime.modeljob.ModelJobProviderBinding;

/** P09 RED tests for typed canonical storage and fresh-process reopen. */
class OntologyUsePersistenceP09Test {
  private static final ObjectMapper JSON = new ObjectMapper();
  private static final CanonicalJsonCodec CODEC = new CanonicalJsonCodec();
  private static final AnalysisRunId RUN =
      AnalysisRunId.parse("analysis-run:" + "9".repeat(64));
  private static final String BINDING_KEY = "p09-scripted-provider";
  private static final String QUOTA_SCOPE = "p09-scripted-quota";
  private static final String SOURCE_PROVIDER = "codex_subscription";
  private static final String REVIEWED_READING_TASK = "p09-same-basis-reviewed-relation-reading";
  private static final String REVIEWED_SOURCE_SCOPE = "p09-same-basis-reviewed-relation-scope";
  private static final String REVIEWED_SOURCE_REF = "p09-reviewed-java-unit";
  private static final String REVIEWED_BLOCK_REF = "p09-reviewed-java-block";
  private static final String REVIEWED_BASIS_REF = "p09-reviewed-java-quote";
  private static final String REVIEWED_OBJECT_KEY =
      "p09-reviewed-independent-object";
  private static final ModelRuntimeIdentityV1 RUNTIME =
      new ModelRuntimeIdentityV1(SOURCE_PROVIDER, "p09-fixture-model", "xhigh", "read-only");

  @TempDir Path temporaryDirectory;

  private static OntologyCheckpointPublisher scopedPublisher(
      CanonicalModuleArtifactStore modules, boolean semantic) throws Exception {
    OntologyCheckpointPublisher publisher = new OntologyCheckpointPublisher(modules);
    return semantic
        ? (OntologyCheckpointPublisher) OntologyCheckpointPublisher.class
            .getMethod("withSemanticPublication").invoke(publisher)
        : publisher;
  }

  private static String publishedSchema(String legacy, boolean semantic) throws Exception {
    if (!semantic) return legacy;
    return (String) Class.forName(
        "org.sourceanalysis.app.analysis.knowledge.OntologyUsePublicationContract")
        .getMethod("semanticSchema", String.class).invoke(null, legacy);
  }

  private static CanonicalArtifactPolicyRegistry semanticScopedPolicies() throws Exception {
    return OntologyP09StorageFixture.policiesWithSemanticUseReadings(
        OntologyP09StorageFixture.policiesWithScopedStep06AndStep07V4Bytes());
  }

  @org.junit.jupiter.params.ParameterizedTest
  @org.junit.jupiter.params.provider.ValueSource(booleans = {false, true})
  void publishesPageScopedLocalAndFreshReaderRejectsWrongBasis(boolean semantic)
      throws Exception {
    Path root = temporaryDirectory.resolve("scoped-local-v4");
    Path storeRoot = root.resolve("store");
    Path journal = root.resolve("journal");
    Files.createDirectory(root);
    Files.createDirectory(storeRoot);
    Files.createDirectory(journal);

    CanonicalArtifactPolicyRegistry policies =
        semantic ? semanticScopedPolicies() : OntologyP09StorageFixture.policiesWithScopedStep06V4();
    ArtifactControls controls = OntologyP09StorageFixture.controls(policies);
    OntologyP09StorageFixture.Step05 step05;
    Scenario scenario;
    ModulePublicationReference checkpoint;
    OntologyUseScopeSelection typedPageSelection;
    List<String> finalTaskRefs;
    List<String> stageTaskRefs;
    Map<String, PreparedOntologyUseRequest> preparedByTask;
    OntologyUseRoundResultSet scopedResults;

    try (RunStoreHandle handle = RunStoreBootstrap.openForTest(storeRoot)) {
      CanonicalModuleArtifactStore modules =
          OntologyP09StorageFixture.moduleStore(handle, policies);
      CanonicalAnalysisStepArtifactStore steps =
          OntologyP09StorageFixture.stepStore(handle, policies);
      step05 = OntologyP09StorageFixture.frozenStep05(modules, steps, controls, policies);
      scenario =
          actualScenario(
              journal,
              OntologyEvidenceCorpus.sourceKeyFor(step05.sourceBasis()),
              null,
              true,
              OntologyUseTestFixture.p03Scoped());

      Set<String> additionalEntryIds = new java.util.TreeSet<>();
      for (OntologyUseJobOutcome outcome : scenario.localResults().outcomes()) {
        additionalEntryIds.addAll(scenario.manifest().task(outcome.taskRef()).entryIds());
      }
      typedPageSelection =
          OntologyTaskPlanner.selectFrontendUses(
              scenario.fixture().materials(), scenario.manifest(), additionalEntryIds);
      assertThat(typedPageSelection.gaps()).isEmpty();
      assertThat(typedPageSelection.entryIds()).containsAll(additionalEntryIds);

      finalTaskRefs = List.copyOf(typedPageSelection.taskRefs());
      assertThat(finalTaskRefs).containsExactlyElementsOf(typedPageSelection.taskRefs());
      stageTaskRefs =
          finalTaskRefs.stream()
              .filter(ref -> scenario.manifest().task(ref).kind() == OntologyUseKind.LOCAL)
              .toList();
      Map<String, OntologyUseJobOutcome> actualLocalOutcomes = new LinkedHashMap<>();
      for (OntologyUseJobOutcome outcome : scenario.localResults().outcomes()) {
        actualLocalOutcomes.put(outcome.taskRef(), outcome);
      }
      assertThat(actualLocalOutcomes.keySet())
          .containsExactlyInAnyOrderElementsOf(stageTaskRefs);
      OntologyUseRoundResultSet legacyScopedResults =
          new OntologyUseRoundResultSet(
              stageTaskRefs.stream().map(actualLocalOutcomes::get).toList());

      OntologyProfile profile = OntologyUseTaskPlannerTest.profile();
      String scopeReceiptSha256 = canonicalSha256(typedPageSelection.receipt());
      String finalTaskRefsSha256 = canonicalSha256(stringArray(finalTaskRefs));
      preparedByTask = new LinkedHashMap<>();
      OntologyRequestFactory factory = new OntologyRequestFactory();
      for (String taskRef : stageTaskRefs) {
        preparedByTask.put(
            taskRef,
            factory.prepareScopedLocalUse(
                scenario.manifest(),
                taskRef,
                scenario.fixture().corpus(),
                scenario.fixture().materials(),
                profile,
                actualIdentity(),
                scopeReceiptSha256,
                finalTaskRefsSha256,
                null,
                "urn:sourceanalysis:ontology-local-response-v1"));
      }
      Path scopedJournal = journal.resolve("scoped-local-v4-execution");
      Files.createDirectory(scopedJournal);
      scopedResults =
          new OntologyTaskExecutor(
                  config(
                      scopedJournal,
                      new ActualProvider(scenario.fixture(), scenario.manifest(), null),
                      run("p09-scoped-local-v4"),
                      profile))
              .executeUses(new ArrayList<>(preparedByTask.values()), "ontologySingleEntry");

      assertThatThrownBy(
              () ->
                  new OntologyCheckpointPublisher(modules)
                      .publishScopedLocal(
                          RUN,
                          controls,
                          step05.stepReference(),
                          step05.sourceBasis(),
                          scenario.manifest(),
                          scenario.fixture().materials(),
                          legacyScopedResults,
                          typedPageSelection,
                          List.of(),
                          finalTaskRefs,
                          null,
                          profile,
                          preparedByTask))
          .isInstanceOf(IllegalArgumentException.class);

      OntologyUseJobOutcome genuineScopedOutcome =
          scopedResults.outcomes().stream().findFirst().orElseThrow();
      ObjectNode tamperedOutcomeJson = genuineScopedOutcome.toJson();
      ObjectNode tamperedMetadata = (ObjectNode) tamperedOutcomeJson.get("completeMetadata");
      tamperedMetadata.put("providerBindingKey", "p09-forged-provider");
      tamperedMetadata.put("quotaScope", "p09-forged-quota");
      OntologyUseJobOutcome reopenedTamperedOutcome =
          OntologyUseJobOutcome.fromJson(tamperedOutcomeJson);
      assertThat(reopenedTamperedOutcome.taskRef()).isEqualTo(genuineScopedOutcome.taskRef());
      assertThat(reopenedTamperedOutcome.completeMetadata().path("providerBindingKey").asText())
          .isEqualTo("p09-forged-provider");
      assertThat(reopenedTamperedOutcome.completeMetadata().path("quotaScope").asText())
          .isEqualTo("p09-forged-quota");
      List<OntologyUseJobOutcome> tamperedOutcomes = new ArrayList<>(scopedResults.outcomes());
      tamperedOutcomes.set(0, reopenedTamperedOutcome);
      OntologyUseRoundResultSet tamperedScopedResults =
          new OntologyUseRoundResultSet(tamperedOutcomes);
      assertThatThrownBy(
              () ->
                  new OntologyCheckpointPublisher(modules)
                      .publishScopedLocal(
                          RUN,
                          controls,
                          step05.stepReference(),
                          step05.sourceBasis(),
                          scenario.manifest(),
                          scenario.fixture().materials(),
                          tamperedScopedResults,
                          typedPageSelection,
                          List.of(),
                          finalTaskRefs,
                          null,
                          profile,
                          preparedByTask))
          .isInstanceOf(IllegalArgumentException.class);

      checkpoint =
          scopedPublisher(modules, semantic)
              .publishScopedLocal(
                  RUN,
                  controls,
                  step05.stepReference(),
                  step05.sourceBasis(),
                  scenario.manifest(),
                  scenario.fixture().materials(),
                  scopedResults,
                  typedPageSelection,
                  List.of(),
                  finalTaskRefs,
                  null,
                  profile,
                  preparedByTask);
    }

    try (RunStoreHandle handle = RunStoreBootstrap.open(storeRoot)) {
      CanonicalModuleArtifactStore modules =
          OntologyP09StorageFixture.moduleStore(handle, policies);
      CanonicalAnalysisStepArtifactStore steps =
          OntologyP09StorageFixture.stepStore(handle, policies);
      ReopenedModulePublication raw = modules.reopen(checkpoint);
      String wrongProducer = semantic ? "v4" : "ontology-use-readings-from-saved-materials";
      assertThatThrownBy(() -> modules.install(new ModuleInstallRequest(
          raw.receipt().address(), wrongProducer, raw.receipt().upstreamArtifacts(), controls,
          raw.receipt().status(), raw.receipt().gapRefs(), raw.payloads().stream()
              .map(payload -> new CanonicalModulePayload(payload.descriptor().fileName(),
                  payload.descriptor().artifactType(), payload.descriptor().schemaVersion(),
                  payload.descriptor().artifactId(), payload.descriptor().mediaType(),
                  payload.canonicalUtf8())).toList())))
          .isInstanceOf(org.sourceanalysis.app.artifact.ArtifactStoreException.class);
      OntologyUseCheckpoint reopened =
          new OntologyCheckpointReader(modules, steps)
              .reopenUses(checkpoint, step05.sourceBasis());

      assertThat(raw.receipt().moduleVersion()).isEqualTo(semantic ? "ontology-use-readings-from-saved-materials" : "v4");
      assertThat(raw.payloads())
          .extracting(payload -> payload.descriptor().fileName())
          .containsExactlyInAnyOrder(
              "ontology-task-manifest.json",
              "ontology-single-results.jsonl",
              "ontology-single-coverage.json");
      assertThat(raw.payloads())
          .extracting(payload -> payload.descriptor().schemaVersion())
          .containsExactlyInAnyOrder(
              publishedSchema("ontology-use-task-manifest-v2", semantic),
              publishedSchema("ontology-use-round-result-v2", semantic),
              publishedSchema("ontology-use-coverage-v2", semantic));

      ObjectNode manifestCarrier = jsonPayload(raw, "ontology-task-manifest.json");
      assertThat(fieldNames(manifestCarrier))
          .containsExactlyInAnyOrder(
              "artifactId",
              "artifactType",
              "nativeManifestSha256",
              "nativeManifestV1",
              "schemaVersion");
      assertThat(manifestCarrier.path("schemaVersion").asText())
          .isEqualTo(publishedSchema("ontology-use-task-manifest-v2", semantic));
      ObjectNode nativeManifest = (ObjectNode) manifestCarrier.path("nativeManifestV1");
      assertThat(nativeManifest.path("schemaVersion").asText())
          .isEqualTo("ontology-use-task-manifest-v1");
      assertThat(nativeManifest).isEqualTo(scenario.manifest().toJson());
      assertThat(manifestCarrier.path("nativeManifestSha256").asText())
          .isEqualTo(canonicalSha256(nativeManifest));

      List<ObjectNode> resultLines = jsonlPayload(raw, "ontology-single-results.jsonl");
      assertThat(resultLines.get(0).path("schemaVersion").asText())
          .isEqualTo(publishedSchema("ontology-use-round-result-v2", semantic));
      assertThat(resultLines.get(0).path("context").path("selectedTaskRefs"))
          .isEqualTo(stringArray(stageTaskRefs));

      ObjectNode coverage = jsonPayload(raw, "ontology-single-coverage.json");
      assertThat(coverage.path("schemaVersion").asText())
          .isEqualTo(publishedSchema("ontology-use-coverage-v2", semantic));
      ObjectNode scope = (ObjectNode) coverage.path("selectedScope");
      assertThat(fieldNames(scope))
          .containsExactlyInAnyOrder(
              "mode",
              "receipt",
              "scopeReceiptSha256",
              "explicitLegacyTaskRefs",
              "finalTaskRefs",
              "finalTaskRefsSha256",
              "stageTaskRefs",
              "stageTaskRefsSha256");
      assertThat(scope.path("mode").asText()).isEqualTo("FRONTEND_REGISTERED");
      assertThat(scope.path("receipt")).isEqualTo(typedPageSelection.receipt());
      assertThat(scope.path("scopeReceiptSha256").asText())
          .isEqualTo(canonicalSha256(typedPageSelection.receipt()));
      assertThat(scope.path("explicitLegacyTaskRefs")).isEqualTo(stringArray(List.of()));
      assertThat(scope.path("finalTaskRefs")).isEqualTo(stringArray(finalTaskRefs));
      assertThat(scope.path("finalTaskRefsSha256").asText())
          .isEqualTo(canonicalSha256(stringArray(finalTaskRefs)));
      assertThat(scope.path("stageTaskRefs")).isEqualTo(stringArray(stageTaskRefs));
      assertThat(scope.path("stageTaskRefsSha256").asText())
          .isEqualTo(canonicalSha256(stringArray(stageTaskRefs)));
      assertThat(coverage.path("readingKind").isNull()).isTrue();
      assertThat(coverage.path("prerequisiteRuns")).hasSize(0);
      assertThat(coverage.path("firstCheckpoint").isNull()).isTrue();

      assertThat(reopened.manifest().canonicalSha256())
          .isEqualTo(scenario.manifest().canonicalSha256());
      assertThat(reopened.publishedOutcomes())
          .extracting(OntologyUsePublishedOutcome::taskRef)
          .containsExactlyElementsOf(stageTaskRefs);
      assertThat(reopened.sourceBasis()).isEqualTo(step05.sourceBasis());
      var verifiedScopedSelection = reopened.verifiedScopedSelection();
      assertThat(verifiedScopedSelection).isNotNull();
      assertThat(verifiedScopedSelection.scopeReceiptSha256())
          .isEqualTo(canonicalSha256(typedPageSelection.receipt()));
      assertThat(verifiedScopedSelection.finalTaskRefs()).isEqualTo(finalTaskRefs);
      assertThat(verifiedScopedSelection.stageTaskRefs()).isEqualTo(stageTaskRefs);
      assertThat(verifiedScopedSelection.readingKind()).isNull();
      assertThatThrownBy(() -> verifiedScopedSelection.finalTaskRefs().add("tampered-final-ref"))
          .isInstanceOf(UnsupportedOperationException.class);
      assertThatThrownBy(() -> verifiedScopedSelection.stageTaskRefs().add("tampered-stage-ref"))
          .isInstanceOf(UnsupportedOperationException.class);
      assertThatThrownBy(
              () ->
                  new OntologyCheckpointReader(modules, steps)
                      .reopenUses(checkpoint, OntologyP09StorageFixture.wrongBasis(step05)))
          .isInstanceOf(RuntimeException.class);
    }
  }

  @org.junit.jupiter.params.ParameterizedTest
  @org.junit.jupiter.params.provider.ValueSource(booleans = {false, true})
  void publishesIndependentComputationAndFreshReaderChecksBasisAndStage(boolean semantic) throws Exception {
    Path root = temporaryDirectory.resolve("scoped-computation-v4");
    Path storeRoot = root.resolve("store");
    Path journal = root.resolve("journal");
    Files.createDirectory(root);
    Files.createDirectory(storeRoot);
    Files.createDirectory(journal);

    CanonicalArtifactPolicyRegistry policies =
        semantic ? OntologyP09StorageFixture.policiesWithSemanticUseReadings(
            OntologyP09StorageFixture.scopedRefinementPolicyBytes())
            : OntologyP09StorageFixture.policiesWithScopedStep07V4AndRefinementV5();
    ArtifactControls controls = OntologyP09StorageFixture.controls(policies);
    OntologyP09StorageFixture.Step05 step05;
    UseTaskManifest manifest;
    OntologyUseMaterials materials;
    OntologyUseScopeSelection typedPageSelection;
    List<String> finalTaskRefs;
    List<String> stageTaskRefs;
    Map<String, PreparedOntologyUseRequest> preparedByTask = new LinkedHashMap<>();
    OntologyUseRoundResultSet scopedResults;
    ModulePublicationReference checkpoint;
    ModulePublicationReference blockedCheckpoint;
    OntologyPublication refinedPublication;
    OntologyRefinementInput input;
    ObjectNode effectiveWire;
    AnalysisRunId refinedRun = run("p09-scoped-computation-refined-v5-publication");
    AnalysisRunId reviewedSupplementRun =
        run("p09-scoped-computation-reviewed-supplement-v5-publication");
    OntologyPublication reviewedSupplementPublication;
    OntologyRefinementInput.EffectiveCatalog reviewedSupplementCatalog;

    try (RunStoreHandle handle = RunStoreBootstrap.openForTest(storeRoot)) {
      CanonicalModuleArtifactStore modules =
          OntologyP09StorageFixture.moduleStore(handle, policies);
      CanonicalAnalysisStepArtifactStore steps =
          OntologyP09StorageFixture.stepStore(handle, policies);
      step05 = OntologyP09StorageFixture.frozenStep05(modules, steps, controls, policies);

      OntologyUseTaskPlannerTest.Fixture base = OntologyUseTestFixture.p03Scoped();
      String sourceKey = OntologyEvidenceCorpus.sourceKeyFor(step05.sourceBasis());
      Map<String, JsonNode> entries = new LinkedHashMap<>();
      base.corpus()
          .entries()
          .forEach(
              (entryId, document) -> {
                ObjectNode copy = (ObjectNode) document.deepCopy();
                copy.put("sourceKey", sourceKey);
                entries.put(entryId, copy);
              });
      OntologyEvidenceCorpus corpus = new OntologyEvidenceCorpus(sourceKey, entries);
      OntologyUseMaterials baseMaterials = base.materials();
      ObjectNode sourceMap = baseMaterials.sourceMap();
      sourceMap.put("sourceKey", sourceKey);
      rebindOriginalEntries(sourceMap, corpus);
      ObjectNode organizationReceipt = baseMaterials.organizationReceipt();
      organizationReceipt.put("sourceKey", sourceKey);
      materials =
          new OntologyUseMaterials(
              sourceKey, baseMaterials.input(), organizationReceipt, sourceMap);
      materials.requireExactOriginalEntries(corpus);
      OntologyUseTaskPlannerTest.Fixture fixture =
          new OntologyUseTaskPlannerTest.Fixture(
              corpus, materials, OntologyTaskPlanner.plan(corpus, OntologyUseTaskPlannerTest.profile()));
      manifest = OntologyUseTaskPlannerTest.planForTests(fixture);

      typedPageSelection =
          OntologyTaskPlanner.selectFrontendUses(materials, manifest, Set.of("entry-current"));
      assertThat(typedPageSelection.gaps()).isEmpty();
      finalTaskRefs = List.copyOf(typedPageSelection.taskRefs());
      stageTaskRefs =
          finalTaskRefs.stream()
              .filter(ref -> manifest.task(ref).kind() == OntologyUseKind.COMPUTATION)
              .toList();
      assertThat(stageTaskRefs).isNotEmpty();
      assertThat(stageTaskRefs)
          .allSatisfy(ref -> assertThat(manifest.task(ref).dependencyTaskRefs()).isEmpty());

      OntologyProfile profile = OntologyUseTaskPlannerTest.profile();
      String scopeReceiptSha256 = canonicalSha256(typedPageSelection.receipt());
      String finalTaskRefsSha256 = canonicalSha256(stringArray(finalTaskRefs));
      OntologyRequestFactory factory = new OntologyRequestFactory();
      for (String taskRef : stageTaskRefs) {
        preparedByTask.put(
            taskRef,
            factory.prepareScopedComputationUse(
                manifest,
                taskRef,
                corpus,
                materials,
                profile,
                actualIdentity(),
                scopeReceiptSha256,
                finalTaskRefsSha256,
                OntologyUseKind.COMPUTATION,
                "urn:sourceanalysis:ontology-computation-response-v1"));
      }
      Path executionJournal = journal.resolve("scoped-computation-v4-execution");
      Files.createDirectory(executionJournal);
      scopedResults =
          new OntologyTaskExecutor(
                  config(
                      executionJournal,
                      new ActualProvider(fixture, manifest, null),
                      run("p09-scoped-computation-v4"),
                      profile))
              .executeUses(new ArrayList<>(preparedByTask.values()), "ontologyEntryPair");
      assertThat(scopedResults.executionComplete()).isTrue();
      assertThat(scopedResults.outcomes())
          .extracting(OntologyUseJobOutcome::taskRef)
          .containsExactlyElementsOf(stageTaskRefs);
      assertThat(scopedResults.outcomes())
          .allSatisfy(
              outcome -> {
                assertThat(outcome.kind()).isEqualTo(OntologyUseKind.COMPUTATION);
                assertThat(outcome.status()).isEqualTo(OntologyUseJobOutcome.Status.SUCCEEDED);
              });

      checkpoint =
          new OntologyCatalogPublisher(modules, steps, modules, controls)
              .withSemanticUsePublication(semantic)
              .publishScopedComputation(
                  run("p09-scoped-computation-v4-publication"),
                  controls,
                  step05.stepReference(),
                  step05.sourceBasis(),
                  manifest,
                  materials,
                  scopedResults,
                  typedPageSelection,
                  List.of(),
                  finalTaskRefs,
                  OntologyUseKind.COMPUTATION,
                  profile,
                  preparedByTask)
              .checkpoint();

      OntologyUseRoundResultSet blockedScopedResults =
          new OntologyUseRoundResultSet(
              stageTaskRefs.stream()
                  .map(
                      ref ->
                          OntologyUseJobOutcome.blocked(
                              ref,
                              OntologyUseKind.COMPUTATION,
                              "ontologyEntryPair",
                              "SOURCE_MISSING"))
                  .toList());
      Map<String, PreparedOntologyUseRequest> blockedPreparedByTask = Map.of();
      blockedCheckpoint =
          new OntologyCatalogPublisher(modules, steps, modules, controls)
              .withSemanticUsePublication(semantic)
              .publishScopedComputation(
                  run("p09-scoped-computation-v4-blocked-publication"),
                  controls,
                  step05.stepReference(),
                  step05.sourceBasis(),
                  manifest,
                  materials,
                  blockedScopedResults,
                  typedPageSelection,
                  List.of(),
                  finalTaskRefs,
                  OntologyUseKind.COMPUTATION,
                  profile,
                  blockedPreparedByTask)
              .checkpoint();
    }

    try (RunStoreHandle handle = RunStoreBootstrap.open(storeRoot)) {
      CanonicalModuleArtifactStore modules =
          OntologyP09StorageFixture.moduleStore(
              handle, semantic ? OntologyP09StorageFixture.policiesWithSemanticUseReadings(
            OntologyP09StorageFixture.scopedRefinementPolicyBytes())
            : OntologyP09StorageFixture.policiesWithScopedStep07V4AndRefinementV5());
      CanonicalAnalysisStepArtifactStore steps =
          OntologyP09StorageFixture.stepStore(
              handle, semantic ? OntologyP09StorageFixture.policiesWithSemanticUseReadings(
            OntologyP09StorageFixture.scopedRefinementPolicyBytes())
            : OntologyP09StorageFixture.policiesWithScopedStep07V4AndRefinementV5());
      var reopened =
          new OntologyCheckpointReader(modules, steps)
              .reopenScopedComputation(checkpoint, step05.sourceBasis());

      assertThat(reopened.manifest().canonicalSha256()).isEqualTo(manifest.canonicalSha256());
      assertThat(reopened.manifest().toJson()).isEqualTo(manifest.toJson());
      assertThat(reopened.sourceBasis()).isEqualTo(step05.sourceBasis());
      assertThat(reopened.verifiedCheckpointReceipt()).isNotNull();
      assertThat(reopened.verifiedCheckpointReceipt().moduleVersion()).isEqualTo(semantic ? "ontology-use-readings-from-saved-materials" : "v4");
      assertThat(reopened.verifiedCheckpointReceipt().controls()).isEqualTo(controls);
      assertThat(reopened.verifiedEvidenceReceipt()).isNotNull();
      assertThat(reopened.publishedOutcomes())
          .extracting(OntologyUsePublishedOutcome::taskRef)
          .containsExactlyElementsOf(stageTaskRefs);
      assertThat(reopened.publishedOutcomes())
          .allSatisfy(
              outcome -> {
                assertThat(outcome.kind()).isEqualTo(OntologyUseKind.COMPUTATION);
                assertThat(outcome.status()).isEqualTo(OntologyUseJobOutcome.Status.SUCCEEDED);
              });
      var verifiedScopedSelection = reopened.verifiedScopedSelection();
      assertThat(verifiedScopedSelection).isNotNull();
      assertThat(verifiedScopedSelection.scopeReceiptSha256())
          .isEqualTo(canonicalSha256(typedPageSelection.receipt()));
      assertThat(verifiedScopedSelection.finalTaskRefs()).isEqualTo(finalTaskRefs);
      assertThat(verifiedScopedSelection.stageTaskRefs()).isEqualTo(stageTaskRefs);
      assertThat(verifiedScopedSelection.readingKind()).isEqualTo(OntologyUseKind.COMPUTATION);
      assertThatThrownBy(() -> verifiedScopedSelection.finalTaskRefs().add("tampered-final-ref"))
          .isInstanceOf(UnsupportedOperationException.class);
      assertThatThrownBy(() -> verifiedScopedSelection.stageTaskRefs().add("tampered-stage-ref"))
          .isInstanceOf(UnsupportedOperationException.class);

      OntologyArtifactReader artifactReader = new OntologyArtifactReader(modules, steps);
      OntologyRefinementInput.Scope refinementScope =
          new OntologyRefinementInput.Scope(
              "p09-scoped-computation-refinement-scope", finalTaskRefs);
      OntologyRefinementInput.Budget refinementBudget =
          new OntologyRefinementInput.Budget(
              "p09-scoped-computation-refinement-plan", 1, 1, 0);
      input =
          openScopedRefinementBase(
              artifactReader,
              checkpoint,
              step05.sourceBasis(),
              refinementScope,
              refinementBudget);
      ObjectNode inputWire = input.toJson();
      assertThat(inputWire.path("schemaVersion").asText())
          .isEqualTo(OntologyRefinementInput.VERSION_V2);
      ObjectNode baseCheckpoint = (ObjectNode) inputWire.get("baseCheckpoint");
      assertThat(baseCheckpoint).isNotNull();
      assertThat(baseCheckpoint.path("schemaVersion").asText())
          .isEqualTo("ontology-refinement-scoped-base-v1");
      assertThat(baseCheckpoint.path("catalogCheckpoint"))
          .isEqualTo(OntologyPublicationSupport.metadataNode(checkpoint));
      assertThat(baseCheckpoint.path("evidencePublication"))
          .isEqualTo(OntologyPublicationSupport.metadataNode(reopened.evidencePublication()));
      assertThat(baseCheckpoint.path("controls"))
          .isEqualTo(OntologyPublicationSupport.metadataNode(reopened.controls()));
      assertThat(baseCheckpoint.path("scopeReceiptSha256").asText())
          .isEqualTo(verifiedScopedSelection.scopeReceiptSha256());
      assertThat(baseCheckpoint.path("finalTaskRefs")).isEqualTo(stringArray(finalTaskRefs));
      assertThat(baseCheckpoint.path("stageTaskRefs")).isEqualTo(stringArray(stageTaskRefs));
      assertThat(baseCheckpoint.path("operation").asText()).isEqualTo("CATALOG");
      assertThat(baseCheckpoint.path("readingKind").asText()).isEqualTo("COMPUTATION");
      assertThat(baseCheckpoint.get("selection")).isNull();
      assertThat(baseCheckpoint.get("step06")).isNull();
      assertThat(inputWire.get("selection")).isNull();
      assertThat(inputWire.get("step06")).isNull();
      assertThat(input.scope().taskRefs()).containsExactlyElementsOf(finalTaskRefs);

      ObjectNode publishedStage = (ObjectNode) inputWire.get("publishedStage");
      assertThat(publishedStage).isNotNull();
      assertThat(publishedStage.path("finalTaskRefs")).isEqualTo(stringArray(finalTaskRefs));
      assertThat(publishedStage.path("stageTaskRefs")).isEqualTo(stringArray(stageTaskRefs));
      List<String> publishedStageRefs = new ArrayList<>();
      publishedStage
          .path("outcomes")
          .forEach(value -> publishedStageRefs.add(value.path("taskRef").asText()));
      assertThat(publishedStageRefs).containsExactlyElementsOf(stageTaskRefs);
      Map<String, OntologyUsePublishedOutcome> reopenedOutcomes =
          reopened.publishedOutcomes().stream()
              .collect(java.util.stream.Collectors.toMap(
                  OntologyUsePublishedOutcome::taskRef,
                  value -> value,
                  (left, right) -> left,
                  LinkedHashMap::new));
      for (OntologyUsePublishedOutcome outcome : reopened.publishedOutcomes()) {
        ObjectNode state = stageOutcome(publishedStage, outcome.taskRef());
        assertThat(state).isNotNull();
        assertThat(state.path("kind").asText()).isEqualTo(outcome.kind().name());
        assertThat(state.path("status").asText()).isEqualTo(outcome.status().name());
        assertThat(state.path("responseFingerprint").asText())
            .isEqualTo(outcome.responseFingerprint());
        assertThat(state.path("responsePresent").asBoolean())
            .isEqualTo(outcome.response().isPresent());
        ObjectNode record = recordFor(input, outcome.taskRef());
        assertThat(record.path("responseFingerprint").asText())
            .isEqualTo(outcome.responseFingerprint());
        if (outcome.response().isPresent()) {
          assertThat(record.path("payload")).isEqualTo(outcome.response().orElseThrow().toJson());
        } else {
          assertThat(record.get("payload")).isNotNull();
          assertThat(record.get("payload").isNull()).isTrue();
        }
        ObjectNode sourceMap = outcome.sourceMap();
        ObjectNode sourceMapEntry =
            sourceMapEntry(inputWire, "canonical-outcome:" + outcome.taskRef());
        if (sourceMap == null) {
          assertThat(sourceMapEntry).isNull();
        } else {
          assertThat(sourceMapEntry).isNotNull();
          assertThat(sourceMapEntry.path("value")).isEqualTo(sourceMap);
        }
      }
      assertThat(reopenedOutcomes.keySet()).containsExactlyElementsOf(stageTaskRefs);

      OntologyRefinementInput.EffectiveCatalog effectiveCatalog =
          OntologyRefinementOverlay.apply(input, List.of());
      effectiveWire = effectiveCatalog.toJson();
      assertThat(effectiveWire.path("schemaVersion").asText())
          .isEqualTo(OntologyRefinementInput.EffectiveCatalog.VERSION_V2);
      assertThat(effectiveWire.path("rawArtifacts").isArray()).isTrue();
      assertThat(input.toJson().path("rawArtifacts").size()).isZero();
      List<String> finalOnlyTaskRefs =
          finalTaskRefs.stream().filter(ref -> !stageTaskRefs.contains(ref)).toList();
      assertThat(finalOnlyTaskRefs).isNotEmpty();
      for (String taskRef : finalTaskRefs) {
        ObjectNode disposition = dispositionFor(effectiveWire, taskRef);
        assertThat(disposition).isNotNull();
        if (stageTaskRefs.contains(taskRef)) {
          OntologyUsePublishedOutcome outcome = reopenedOutcomes.get(taskRef);
          assertThat(disposition.path("publishedStatus").asText())
              .isEqualTo(outcome.status().name());
          assertThat(disposition.path("answerState").asText())
              .isEqualTo(outcome.response().isPresent() ? "PRESENT" : "MISSING_RESPONSE");
        } else {
          assertThat(disposition.path("answerState").asText()).isEqualTo("NOT_IN_STAGE");
          assertThat(disposition.get("publishedStatus")).isNull();
        }
      }

      assertThatThrownBy(
              () ->
                  openScopedRefinementBase(
                      artifactReader,
                      checkpoint,
                      OntologyP09StorageFixture.wrongBasis(step05),
                      refinementScope,
                      refinementBudget))
          .isInstanceOf(RuntimeException.class);

      refinedPublication =
          publishScopedRefined(
              new OntologyCatalogPublisher(modules, steps, modules, controls)
              .withSemanticUsePublication(semantic),
              refinedRun,
              controls,
              input,
              effectiveCatalog);
      ObjectNode expectedCatalog = effectiveWire.deepCopy();
      expectedCatalog.remove("rawArtifacts");
      assertThat(refinedPublication.catalog()).isEqualTo(expectedCatalog);
      assertThat(refinedPublication.catalog().get("rawArtifacts")).isNull();

      OntologyRefinementInput blockedInput =
          openScopedRefinementBase(
              artifactReader,
              blockedCheckpoint,
              step05.sourceBasis(),
              refinementScope,
              refinementBudget);
      ObjectNode blockedInputWire = blockedInput.toJson();
      ObjectNode blockedStage = (ObjectNode) blockedInputWire.get("publishedStage");
      assertThat(blockedStage.path("finalTaskRefs")).isEqualTo(stringArray(finalTaskRefs));
      assertThat(blockedStage.path("stageTaskRefs")).isEqualTo(stringArray(stageTaskRefs));
      for (String taskRef : stageTaskRefs) {
        ObjectNode state = stageOutcome(blockedStage, taskRef);
        assertThat(state.path("status").asText())
            .isEqualTo(OntologyUseJobOutcome.Status.BLOCKED_BY_DEPENDENCY.name());
        assertThat(state.path("responsePresent").asBoolean()).isFalse();
        ObjectNode record = recordFor(blockedInput, taskRef);
        assertThat(record.get("payload")).isNotNull();
        assertThat(record.get("payload").isNull()).isTrue();
        assertThat(sourceMapEntry(blockedInputWire, "canonical-outcome:" + taskRef)).isNull();
      }
      OntologyRefinementInput.EffectiveCatalog blockedCatalog =
          OntologyRefinementOverlay.apply(blockedInput, List.of());
      for (String taskRef : stageTaskRefs) {
        ObjectNode disposition = dispositionFor(blockedCatalog.toJson(), taskRef);
        assertThat(disposition.path("publishedStatus").asText())
            .isEqualTo(OntologyUseJobOutcome.Status.BLOCKED_BY_DEPENDENCY.name());
        assertThat(disposition.path("answerState").asText()).isEqualTo("MISSING_RESPONSE");
      }

      OntologyRefinementInput.EffectiveCatalog reopenedRefined =
          reopenScopedRefined(artifactReader, refinedPublication.checkpoint());
      assertThat(CODEC.encodeCanonical(reopenedRefined.toJson()).copyToByteArray())
          .isEqualTo(CODEC.encodeCanonical(effectiveWire).copyToByteArray());

      ReopenedModulePublication refined = modules.reopen(refinedPublication.checkpoint());
      assertThat(refined.receipt().moduleVersion()).isEqualTo("v5");
      assertThat(refined.receipt().controls())
          .isEqualTo(controls);
      assertThat(refined.receipt().status())
          .isEqualTo(org.sourceanalysis.app.artifact.ModuleCompletionStatus.SUCCEEDED_WITH_GAPS);
      assertThat(refined.receipt().gapRefs())
          .contains("ONTOLOGY_REFINEMENT_FORMAL_ADMISSION_WITHHELD");
      AnalysisStepModuleAddress refinedAddress =
          (AnalysisStepModuleAddress) refined.reference().address();
      assertThat(refinedAddress.analysisStepKey())
          .isEqualTo(AnalysisStepKey.REPOSITORY_KNOWLEDGE);
      assertThat(refinedAddress.moduleNumber()).isEqualTo(6);
      assertThat(refinedAddress.moduleKey()).isEqualTo("ontology-catalog-publisher");
      assertThat(refined.payloads()).hasSize(5);
      Map<String, String> refinedSchemas = new LinkedHashMap<>();
      refined.payloads()
          .forEach(
              payload ->
                  refinedSchemas.put(
                      payload.descriptor().fileName(), payload.descriptor().schemaVersion()));
      assertThat(refinedSchemas)
          .containsExactlyInAnyOrderEntriesOf(
              Map.of(
                  OntologyCatalogPublisher.CATALOG_FILE, "ontology-refinement-catalog-v2",
                  OntologyCatalogPublisher.COVERAGE_FILE, "ontology-refinement-coverage-v2",
                  OntologyCatalogPublisher.REFINEMENT_FILE, "ontology-refinement-log-v2",
                  OntologyCatalogPublisher.SOURCE_MAP_FILE, "ontology-refinement-source-map-v2",
                  OntologyCatalogPublisher.ADMISSION_FILE, "ontology-refinement-admission-v2"));
      assertThat(refined.receipt().upstreamArtifacts())
          .containsAll(
              modules.reopen(checkpoint).receipt().payloadArtifacts().stream()
                  .map(
                      descriptor ->
                          new ArtifactReference(descriptor.artifactId(), descriptor.sha256()))
                  .toList());

      ObjectNode savedCatalogDocument =
          jsonPayload(refined, OntologyCatalogPublisher.CATALOG_FILE);
      ObjectNode savedCatalog = withoutEnvelope(savedCatalogDocument);
      assertThat(savedCatalog).isEqualTo(refinedPublication.catalog());
      assertThat(savedCatalog.path("schemaVersion").asText())
          .isEqualTo(OntologyRefinementInput.EffectiveCatalog.VERSION_V2);
      assertThat(savedCatalog.path("projectionData").path("taskDispositions"))
          .isEqualTo(
              refinedPublication.catalog().path("projectionData").path("taskDispositions"));

      ObjectNode savedCoverage =
          withoutEnvelope(jsonPayload(refined, OntologyCatalogPublisher.COVERAGE_FILE));
      assertThat(savedCoverage).isEqualTo(refinedPublication.coverage());
      assertThat(savedCoverage.path("schemaVersion").asText())
          .isEqualTo("ontology-refinement-coverage-v2");
      assertThat(savedCoverage.path("baseCheckpoint"))
          .isEqualTo(input.toJson().path("baseCheckpoint"));
      assertThat(savedCoverage.path("inputSha256").asText())
          .isEqualTo(canonicalSha256(input.toJson()));
      assertThat(savedCoverage.path("catalogSha256").asText())
          .isEqualTo(canonicalSha256(savedCatalog));
      assertThat(savedCoverage.path("counts").path("records").asInt())
          .isEqualTo(input.records().size());
      assertThat(savedCoverage.path("counts").path("sourceMaps").asInt())
          .isEqualTo(input.toJson().path("sourceMaps").size());
      assertThat(savedCoverage.path("counts").path("rawArtifacts").asInt())
          .isEqualTo(input.toJson().path("rawArtifacts").size());
      assertThat(savedCoverage.path("counts").path("rawArtifacts").asInt()).isZero();

      ObjectNode savedAdmission =
          withoutEnvelope(jsonPayload(refined, OntologyCatalogPublisher.ADMISSION_FILE));
      assertThat(savedAdmission).isEqualTo(refinedPublication.admission());
      assertThat(savedAdmission.path("states").path("formallyAdmitted").asText())
          .isEqualTo("WITHHELD");
      assertThat(savedAdmission.path("states").path("sourceReviewed").asText())
          .isEqualTo("NOT_ASSERTED");

      List<ObjectNode> refinedSourceMapRows =
          jsonlPayload(refined, OntologyCatalogPublisher.SOURCE_MAP_FILE);
      assertThat(refinedSourceMapRows.get(0).path("recordKind").asText())
          .isEqualTo("HEADER");
      assertThat(refinedSourceMapRows.get(0).path("context").path("sourceMapCount").asInt())
          .isEqualTo(input.toJson().path("sourceMaps").size());
      Map<String, ObjectNode> savedSourceMaps = new LinkedHashMap<>();
      refinedSourceMapRows.stream()
          .skip(1)
          .forEach(row -> savedSourceMaps.put(row.path("ref").asText(), row));
      Map<String, ObjectNode> expectedSourceMaps = new LinkedHashMap<>();
      input.toJson()
          .path("sourceMaps")
          .forEach(
              value ->
                  expectedSourceMaps.put(value.path("ref").asText(), (ObjectNode) value));
      assertThat(savedSourceMaps.keySet())
          .containsExactlyInAnyOrderElementsOf(expectedSourceMaps.keySet());
      expectedSourceMaps.forEach(
          (ref, sourceMap) -> {
            ObjectNode row = savedSourceMaps.get(ref);
            assertThat(row).isNotNull();
            assertThat(CODEC.encodeCanonical(row.path("value")).copyToByteArray())
                .isEqualTo(
                    CODEC.encodeCanonical(sourceMap.path("value")).copyToByteArray());
            assertThat(row.path("valueSha256").asText())
                .isEqualTo(canonicalSha256((ObjectNode) sourceMap.path("value")));
          });

      // This is deliberately after the raw selector checks above: the v4 input remains the
      // independent raw control, while this assertion verifies the new v5 publication label.
      for (OntologyUsePublishedOutcome outcome : reopened.publishedOutcomes()) {
        ObjectNode outcomeSourceMap = outcome.sourceMap();
        if (outcomeSourceMap == null) {
          continue;
        }
        ObjectNode row = savedSourceMaps.get("canonical-outcome:" + outcome.taskRef());
        assertThat(row).isNotNull();
        assertThat(row.path("verificationState").asText())
            .isEqualTo("MATCHES_REOPENED_BASE");
        assertThat(row.path("value")).isEqualTo(outcomeSourceMap);
      }

      P09ReviewedSource reviewedSource = selectP09ReviewedSource(inputWire, materials);
      VerifiedSourceTextSet trustedSource =
          syntheticTrustedSourceSet(step05, reviewedSource, controls);
      ObjectNode reviewedTask = reviewedObjectTask(reviewedSource);
      OntologyRefinementInput.PreparedRead reviewedPrepared =
          OntologyRefinementMaterial.prepareActual(
              reviewedSource.actualInput(),
              reviewedSource.sourceMap(),
              new OntologyRefinementInput.Task(reviewedTask));
      ObjectNode reviewedReading = emptyReviewedObjectBuildReading(reviewedPrepared);
      ObjectNode reviewedDecision = reviewedObjectDecision(reviewedSource);
      assertThat(reviewedTask.path("recordKinds").size()).isEqualTo(1);
      assertThat(reviewedTask.path("recordKinds").get(0).asText()).isEqualTo("objects");
      assertThat(reviewedReading.path("response").path("objects").isArray()).isTrue();
      assertThat(reviewedReading.path("response").path("objects").size()).isZero();
      assertThat(reviewedDecision.path("targetKind").asText()).isEqualTo("objects");
      assertThat(reviewedDecision.path("before").isNull()).isTrue();
      assertThat(reviewedDecision.path("reviewBefore").isNull()).isTrue();
      assertThat(reviewedDecision.path("readingRecordPath").isNull()).isTrue();
      assertThat(reviewedDecision.path("readingTaskKey").asText())
          .isEqualTo(REVIEWED_READING_TASK);
      assertThat(reviewedDecision.path("basisRefs").size()).isEqualTo(1);
      assertThat(reviewedDecision.path("basisRefs").get(0).asText())
          .isEqualTo(REVIEWED_BASIS_REF);
      assertThat(reviewedDecision.path("after").path("kind").asText())
          .isEqualTo("OBJECT");
      assertThat(reviewedDecision.path("after").path("sourceFacets").isArray()).isTrue();
      assertThat(reviewedDecision.path("after").path("support").isArray()).isTrue();
      ObjectNode reviewedSupplement =
          reviewedObjectSupplement(
              effectiveCatalog, reviewedSource, reviewedReading, reviewedDecision);
      OntologyReviewedSupplement verifiedSupplement =
          OntologyReviewedSupplement.verify(reviewedSupplement, effectiveCatalog, trustedSource);
      reviewedSupplementCatalog = verifiedSupplement.apply(effectiveCatalog);
      ObjectNode reviewedSupplementWire = reviewedSupplementCatalog.toJson();
      assertThat(reviewedSupplementWire.path("projectionData").path("candidateRecords"))
          .isEqualTo(effectiveWire.path("projectionData").path("candidateRecords"));
      for (String projectionField : List.of("unadoptedRecords", "taskDispositions")) {
        assertThat(reviewedSupplementWire.path("projectionData").path(projectionField))
            .as("preserved reviewed-supplement projection field: %s", projectionField)
            .isEqualTo(effectiveWire.path("projectionData").path(projectionField));
      }
      assertThat(reviewedSupplementWire.path("objects").findValuesAsText("key"))
          .containsExactly(REVIEWED_OBJECT_KEY);
      for (String category :
          List.of(
              "detailLines",
              "relations",
              "measures",
              "metrics",
              "actions",
              "rules",
              "dimensions",
              "effects",
              "processes",
              "issues",
              "isolated",
              "quarantined")) {
        assertThat(reviewedSupplementWire.path(category))
            .as("preserved reviewed-supplement sibling category: %s", category)
            .isEqualTo(effectiveWire.path(category));
      }
      ObjectNode reviewedProjection =
          (ObjectNode) reviewedSupplementWire.path("projectionData");
      assertThat(reviewedProjection.path("supplementReviewReceipt"))
          .isEqualTo(reviewedSupplement.path("receipt"));
      assertThat(reviewedProjection.path("supplementEvidenceIndex"))
          .isEqualTo(reviewedSupplement.path("verifiedSourceReceipts"));
      assertThat(reviewedProjection.path("supplementBusinessScopes"))
          .isEqualTo(reviewedSupplement.path("businessScopes"));
      assertThat(reviewedProjection.path("supplementDecisionLineage"))
          .isEqualTo(reviewedSupplement.path("decisions"));
      assertThat(reviewedProjection.path("supplementReadings"))
          .isEqualTo(reviewedSupplement.path("readings"));
      assertThat(reviewedSupplementWire.path("decisions").findValuesAsText("decisionId"))
          .contains(reviewedDecision.path("decisionId").asText());
      assertThat(reviewedSupplementWire.path("rawArtifacts").findValuesAsText("taskRef"))
          .contains(REVIEWED_READING_TASK);
      // Synthetic trusted-source fixture only: exact P09 source-map/body bytes (possibly a method
      // fragment) are used here; this does not establish original full-file identity or an
      // independent prepared-source inventory closure.
      assertThat(reviewedSource.sourceKey())
          .isEqualTo(OntologyPublicationSupport.sourceKeyFor(step05.sourceBasis()));
      reviewedSupplementPublication =
          publishScopedRefined(
              new OntologyCatalogPublisher(modules, steps, modules, controls)
              .withSemanticUsePublication(semantic),
              reviewedSupplementRun,
              controls,
              input,
              reviewedSupplementCatalog);
      assertThat(
              reviewedSupplementPublication
                  .admission()
                  .path("states")
                  .path("formallyAdmitted")
                  .asText())
          .isEqualTo("WITHHELD");

      List<ObjectNode> refinedLogRows =
          jsonlPayload(refined, OntologyCatalogPublisher.REFINEMENT_FILE);
      assertThat(refinedLogRows.get(0).path("recordKind").asText()).isEqualTo("HEADER");
      assertThat(refinedLogRows.get(0).path("context").path("rawArtifactCount").asInt())
          .isEqualTo(input.toJson().path("rawArtifacts").size());
      ArrayNode candidateRecords =
          (ArrayNode) savedCatalog.path("projectionData").path("candidateRecords");
      assertThat(candidateRecords).hasSize(input.records().size());
      assertThat(candidateRecords).isNotEmpty();
      assertThat(candidateRecords.get(0).path("record").isObject()).isTrue();
      assertThat(candidateRecords.get(0).path("record").size()).isGreaterThan(0);
      for (ObjectNode record : input.records()) {
        assertThat(candidateRecords)
            .anySatisfy(candidate -> assertThat(candidate.path("record")).isEqualTo(record));
      }

      var genericCatalog =
          artifactReader.read(
              refinedRun,
              refinedPublication.checkpoint(),
              BusinessOutputArtifactKey.ONTOLOGY_CATALOG,
              16_000_000);
      assertThat(genericCatalog.schemaVersion()).isEqualTo("ontology-refinement-catalog-v2");
      assertThat(JSON.readTree(genericCatalog.contentUtf8())).isEqualTo(savedCatalogDocument);

      assertThatThrownBy(
              () ->
                  new OntologyCheckpointReader(modules, steps)
                      .reopenScopedComputation(
                          checkpoint, OntologyP09StorageFixture.wrongBasis(step05)))
          .isInstanceOf(RuntimeException.class);

      ReopenedModulePublication blocked = modules.reopen(blockedCheckpoint);
      assertThat(blocked.receipt().moduleVersion()).isEqualTo(semantic ? "ontology-use-readings-from-saved-materials" : "v4");
      List<ObjectNode> blockedPairLines =
          jsonlPayload(blocked, "ontology-pair-results.jsonl");
      assertThat(blockedPairLines.get(0).path("recordKind").asText()).isEqualTo("HEADER");
      assertThat(blockedPairLines.get(0).path("context").path("outcomeCount").asInt())
          .isEqualTo(stageTaskRefs.size());
      List<ObjectNode> blockedPairRows = blockedPairLines.subList(1, blockedPairLines.size());
      assertThat(blockedPairRows).hasSize(stageTaskRefs.size());
      assertThat(blockedPairRows.stream().map(row -> row.path("outcome").path("taskRef").asText()).toList())
          .containsExactlyInAnyOrderElementsOf(stageTaskRefs);
      assertThat(blockedPairRows)
          .allSatisfy(
              row -> {
                assertThat(row.path("recordKind").asText()).isEqualTo("OUTCOME");
                assertThat(row.path("outcome").path("status").asText())
                    .isEqualTo("BLOCKED_BY_DEPENDENCY");
                assertThat(row.get("sourceMapSha256")).isNotNull();
                assertThat(row.get("sourceMapSha256").isNull()).isTrue();
              });

      List<ObjectNode> blockedSourceMapLines =
          jsonlPayload(blocked, "ontology-source-map.jsonl");
      ObjectNode blockedSourceMapHeader = blockedSourceMapLines.get(0);
      assertThat(blockedSourceMapHeader.path("recordKind").asText()).isEqualTo("HEADER");
      assertThat(blockedSourceMapHeader.path("context").path("outcomeCount").asInt())
          .isEqualTo(stageTaskRefs.size());
      List<ObjectNode> blockedSourceMapRows =
          blockedSourceMapLines.subList(1, blockedSourceMapLines.size());
      assertThat(blockedSourceMapRows).hasSize(stageTaskRefs.size());
      assertThat(blockedSourceMapRows.stream().map(row -> row.path("taskRef").asText()).toList())
          .containsExactlyInAnyOrderElementsOf(stageTaskRefs);
      assertThat(blockedSourceMapRows)
          .allSatisfy(
              row -> {
                assertThat(row.path("recordKind").asText()).isEqualTo("SOURCE_MAP");
                assertThat(row.get("sourceMap")).isNotNull();
                assertThat(row.get("sourceMap").isNull()).isTrue();
                assertThat(row.get("sourceMapSha256")).isNotNull();
                assertThat(row.get("sourceMapSha256").isNull()).isTrue();
              });

      var reopenedBlocked =
          new OntologyCheckpointReader(modules, steps)
              .reopenScopedComputation(blockedCheckpoint, step05.sourceBasis());
      assertThat(reopenedBlocked.publishedOutcomes())
          .extracting(OntologyUsePublishedOutcome::taskRef)
          .containsExactlyElementsOf(stageTaskRefs);
      assertThat(reopenedBlocked.publishedOutcomes())
          .allSatisfy(
              outcome -> {
                assertThat(outcome.status())
                    .isEqualTo(OntologyUseJobOutcome.Status.BLOCKED_BY_DEPENDENCY);
                assertThat(outcome.sourceMap()).isNull();
              });

      ReopenedModulePublication original = modules.reopen(checkpoint);
      ObjectNode tamperedCoverage = jsonPayload(original, "ontology-coverage.json");
      ObjectNode tamperedScope = (ObjectNode) tamperedCoverage.path("selectedScope");
      tamperedScope.putArray("stageTaskRefs");
      tamperedScope.put(
          "stageTaskRefsSha256", canonicalSha256(tamperedScope.path("stageTaskRefs")));
      ObjectNode tamperedCoverageContent = tamperedCoverage.deepCopy();
      tamperedCoverageContent.remove("artifactType");
      tamperedCoverageContent.remove("artifactId");
      List<CanonicalModulePayload> tamperedPayloads = new ArrayList<>();
      for (VerifiedCanonicalPayload payload : original.payloads()) {
        if ("ontology-coverage.json".equals(payload.descriptor().fileName())) {
          tamperedPayloads.add(
              OntologyPublicationSupport.standalonePayload(
                  modules,
                  payload.descriptor().fileName(),
                  payload.descriptor().artifactType(),
                  payload.descriptor().schemaVersion(),
                  tamperedCoverageContent));
        } else {
          tamperedPayloads.add(
              new CanonicalModulePayload(
                  payload.descriptor().fileName(),
                  payload.descriptor().artifactType(),
                  payload.descriptor().schemaVersion(),
                  payload.descriptor().artifactId(),
                  payload.descriptor().mediaType(),
                  payload.canonicalUtf8()));
        }
      }
      tamperedPayloads.sort(Comparator.comparing(CanonicalModulePayload::fileName));
      InstalledModulePublication altered =
          modules.install(
              new ModuleInstallRequest(
                  new AnalysisStepModuleAddress(
                      run("p09-scoped-computation-tampered"),
                      AnalysisStepKey.REPOSITORY_KNOWLEDGE,
                      6,
                      "ontology-catalog-publisher"),
                  semantic ? "ontology-use-readings-from-saved-materials" : "v4",
                  original.receipt().upstreamArtifacts(),
                  original.receipt().controls(),
                  original.receipt().status(),
                  original.receipt().gapRefs(),
                  tamperedPayloads));
      assertThat(modules.reopen(altered.reference()).receipt().moduleVersion()).isEqualTo(semantic ? "ontology-use-readings-from-saved-materials" : "v4");
      assertThatThrownBy(
              () ->
                  new OntologyCheckpointReader(modules, steps)
                      .reopenScopedComputation(altered.reference(), step05.sourceBasis()))
          .isInstanceOf(RuntimeException.class);
      assertThatThrownBy(
              () ->
                  openScopedRefinementBase(
                      artifactReader,
                      altered.reference(),
                      step05.sourceBasis(),
                      new OntologyRefinementInput.Scope(
                          "p09-scoped-computation-refinement-scope", finalTaskRefs),
                      new OntologyRefinementInput.Budget(
                          "p09-scoped-computation-refinement-plan", 1, 1, 0)))
          .isInstanceOf(RuntimeException.class);
    }

    try (RunStoreHandle handle = RunStoreBootstrap.open(storeRoot)) {
      CanonicalArtifactPolicyRegistry freshPolicies =
          semantic ? OntologyP09StorageFixture.policiesWithSemanticUseReadings(
            OntologyP09StorageFixture.scopedRefinementPolicyBytes())
            : OntologyP09StorageFixture.policiesWithScopedStep07V4AndRefinementV5();
      CanonicalModuleArtifactStore modules =
          OntologyP09StorageFixture.moduleStore(handle, freshPolicies);
      CanonicalAnalysisStepArtifactStore steps =
          OntologyP09StorageFixture.stepStore(handle, freshPolicies);
      OntologyArtifactReader freshReader = new OntologyArtifactReader(modules, steps);
      var freshBase =
          new OntologyCheckpointReader(modules, steps)
              .reopenScopedComputation(checkpoint, step05.sourceBasis());

      OntologyRefinementInput.EffectiveCatalog freshCatalog =
          reopenScopedRefined(freshReader, refinedPublication.checkpoint());
      assertThat(CODEC.encodeCanonical(freshCatalog.toJson()).copyToByteArray())
          .isEqualTo(CODEC.encodeCanonical(effectiveWire).copyToByteArray());
      assertThat(freshCatalog.toJson().path("projectionData").path("taskDispositions"))
          .isEqualTo(effectiveWire.path("projectionData").path("taskDispositions"));

      ReopenedModulePublication freshPublication =
          modules.reopen(refinedPublication.checkpoint());
      assertThat(freshPublication.receipt().moduleVersion()).isEqualTo("v5");
      assertThat(freshPublication.receipt().controls()).isEqualTo(controls);
      assertThat(freshPublication.receipt().gapRefs())
          .contains("ONTOLOGY_REFINEMENT_FORMAL_ADMISSION_WITHHELD");
      assertThat(freshPublication.payloads()).hasSize(5);
      Map<String, String> freshSchemas = new LinkedHashMap<>();
      freshPublication.payloads()
          .forEach(
              payload ->
                  freshSchemas.put(
                      payload.descriptor().fileName(), payload.descriptor().schemaVersion()));
      assertThat(freshSchemas)
          .containsExactlyInAnyOrderEntriesOf(
              Map.of(
                  OntologyCatalogPublisher.CATALOG_FILE, "ontology-refinement-catalog-v2",
                  OntologyCatalogPublisher.COVERAGE_FILE, "ontology-refinement-coverage-v2",
                  OntologyCatalogPublisher.REFINEMENT_FILE, "ontology-refinement-log-v2",
                  OntologyCatalogPublisher.SOURCE_MAP_FILE,
                  "ontology-refinement-source-map-v2",
                  OntologyCatalogPublisher.ADMISSION_FILE, "ontology-refinement-admission-v2"));

      ObjectNode freshSavedCatalog =
          withoutEnvelope(jsonPayload(freshPublication, OntologyCatalogPublisher.CATALOG_FILE));
      assertThat(freshSavedCatalog).isEqualTo(refinedPublication.catalog());
      ObjectNode freshCoverage =
          withoutEnvelope(jsonPayload(freshPublication, OntologyCatalogPublisher.COVERAGE_FILE));
      assertThat(freshCoverage.path("baseCheckpoint"))
          .isEqualTo(input.toJson().path("baseCheckpoint"));
      assertThat(freshCoverage.path("inputSha256").asText())
          .isEqualTo(canonicalSha256(input.toJson()));
      assertThat(freshCoverage.path("catalogSha256").asText())
          .isEqualTo(canonicalSha256(freshSavedCatalog));

      List<ObjectNode> freshSourceMapRows =
          jsonlPayload(freshPublication, OntologyCatalogPublisher.SOURCE_MAP_FILE);
      Map<String, ObjectNode> freshSourceMaps = new LinkedHashMap<>();
      freshSourceMapRows.stream()
          .skip(1)
          .forEach(row -> freshSourceMaps.put(row.path("ref").asText(), row));
      Map<String, ObjectNode> expectedSourceMaps = new LinkedHashMap<>();
      input.toJson()
          .path("sourceMaps")
          .forEach(
              value -> expectedSourceMaps.put(value.path("ref").asText(), (ObjectNode) value));
      assertThat(freshSourceMaps.keySet())
          .containsExactlyInAnyOrderElementsOf(expectedSourceMaps.keySet());
      expectedSourceMaps.forEach(
          (ref, sourceMap) -> {
            ObjectNode row = freshSourceMaps.get(ref);
            assertThat(row).isNotNull();
            assertThat(row.path("value")).isEqualTo(sourceMap.path("value"));
            assertThat(row.path("valueSha256").asText())
                .isEqualTo(canonicalSha256((ObjectNode) sourceMap.path("value")));
          });
      for (OntologyUsePublishedOutcome outcome : freshBase.publishedOutcomes()) {
        ObjectNode outcomeSourceMap = outcome.sourceMap();
        if (outcomeSourceMap == null) {
          continue;
        }
        ObjectNode row = freshSourceMaps.get("canonical-outcome:" + outcome.taskRef());
        assertThat(row).isNotNull();
        assertThat(row.path("verificationState").asText())
            .isEqualTo("MATCHES_REOPENED_BASE");
        assertThat(row.path("value")).isEqualTo(outcomeSourceMap);
      }

      List<ObjectNode> freshLogRows =
          jsonlPayload(freshPublication, OntologyCatalogPublisher.REFINEMENT_FILE);
      assertThat(freshLogRows.get(0).path("context").path("rawArtifactCount").asInt())
          .isEqualTo(input.toJson().path("rawArtifacts").size());
      assertThat(freshLogRows.get(0).path("context").path("rawArtifactCount").asInt())
          .isZero();
      ArrayNode freshCandidates =
          (ArrayNode) freshSavedCatalog.path("projectionData").path("candidateRecords");
      assertThat(freshCandidates).hasSize(input.records().size());
      assertThat(freshCandidates).isNotEmpty();
      assertThat(freshCandidates.get(0).path("record").isObject()).isTrue();
      assertThat(freshCandidates.get(0).path("record").size()).isGreaterThan(0);
      for (ObjectNode record : input.records()) {
        assertThat(freshCandidates)
            .anySatisfy(candidate -> assertThat(candidate.path("record")).isEqualTo(record));
      }

      var freshGenericCatalog =
          freshReader.read(
              refinedRun,
              refinedPublication.checkpoint(),
              BusinessOutputArtifactKey.ONTOLOGY_CATALOG,
              16_000_000);
      assertThat(freshGenericCatalog.schemaVersion()).isEqualTo("ontology-refinement-catalog-v2");
      assertThat(JSON.readTree(freshGenericCatalog.contentUtf8()))
          .isEqualTo(jsonPayload(freshPublication, OntologyCatalogPublisher.CATALOG_FILE));

      var genericSourceMap =
          freshReader.read(
              refinedRun,
              refinedPublication.checkpoint(),
              BusinessOutputArtifactKey.ONTOLOGY_SOURCE_MAP,
              16_000_000);
      assertThat(genericSourceMap.schemaVersion())
          .isEqualTo("ontology-refinement-source-map-v2");
      List<ObjectNode> genericSourceMapRows = jsonlContent(genericSourceMap.contentUtf8());
      assertThat(genericSourceMapRows).containsExactlyElementsOf(freshSourceMapRows);
      for (OntologyUsePublishedOutcome outcome : freshBase.publishedOutcomes()) {
        if (outcome.sourceMap() == null) {
          continue;
        }
        ObjectNode row =
            genericSourceMapRows.stream()
                .filter(
                    value ->
                        ("canonical-outcome:" + outcome.taskRef())
                            .equals(value.path("ref").asText()))
                .findFirst()
                .orElseThrow();
        assertThat(row.path("verificationState").asText())
            .isEqualTo("MATCHES_REOPENED_BASE");
        assertThat(row.path("value")).isEqualTo(outcome.sourceMap());
      }

      OntologyRefinementInput.EffectiveCatalog freshReviewedSupplementCatalog =
          reopenScopedRefined(freshReader, reviewedSupplementPublication.checkpoint());
      assertThat(
              CODEC.encodeCanonical(freshReviewedSupplementCatalog.toJson()).copyToByteArray())
          .isEqualTo(CODEC.encodeCanonical(reviewedSupplementCatalog.toJson()).copyToByteArray());
      ReopenedModulePublication freshReviewedSupplement =
          modules.reopen(reviewedSupplementPublication.checkpoint());
      assertThat(freshReviewedSupplement.receipt().moduleVersion()).isEqualTo("v5");
      assertThat(freshReviewedSupplement.receipt().gapRefs())
          .contains("ONTOLOGY_REFINEMENT_FORMAL_ADMISSION_WITHHELD");
      List<ObjectNode> freshReviewedSourceMapRows =
          jsonlPayload(freshReviewedSupplement, OntologyCatalogPublisher.SOURCE_MAP_FILE);
      Map<String, ObjectNode> freshReviewedSourceMaps = new LinkedHashMap<>();
      freshReviewedSourceMapRows.stream()
          .skip(1)
          .forEach(row -> freshReviewedSourceMaps.put(row.path("ref").asText(), row));
      Map<String, ObjectNode> reviewedPublishedSourceMaps =
          reviewedSupplementPublication.sourceMaps();
      Set<String> reviewedSupplementRefs =
          reviewedPublishedSourceMaps.keySet().stream()
              .filter(ref -> ref.startsWith("reviewed-supplement:"))
              .collect(java.util.stream.Collectors.toCollection(java.util.LinkedHashSet::new));
      assertThat(reviewedSupplementRefs).hasSize(2);
      assertThat(reviewedSupplementRefs)
          .contains(
              "reviewed-supplement:review-receipt",
              "reviewed-supplement:source-receipt:" + REVIEWED_BASIS_REF);
      assertThat(freshReviewedSourceMaps.keySet())
          .containsAll(reviewedPublishedSourceMaps.keySet());
      expectedSourceMaps.forEach(
          (ref, sourceMap) -> {
            ObjectNode row = freshReviewedSourceMaps.get(ref);
            assertThat(row).isNotNull();
            assertThat(row.path("value")).isEqualTo(sourceMap.path("value"));
            assertThat(row.path("verificationState").asText())
                .isEqualTo("MATCHES_REOPENED_BASE");
          });
      for (String ref : reviewedSupplementRefs) {
        ObjectNode row = freshReviewedSourceMaps.get(ref);
        assertThat(row).isNotNull();
        assertThat(CODEC.encodeCanonical(row.path("value")).copyToByteArray())
            .isEqualTo(
                CODEC.encodeCanonical(reviewedPublishedSourceMaps.get(ref)).copyToByteArray());
        assertThat(row.path("verificationState").asText()).isEqualTo("UNVERIFIED");
      }
      var reviewedGenericSourceMap =
          freshReader.read(
              reviewedSupplementRun,
              reviewedSupplementPublication.checkpoint(),
              BusinessOutputArtifactKey.ONTOLOGY_SOURCE_MAP,
              16_000_000);
      assertThat(reviewedGenericSourceMap.schemaVersion())
          .isEqualTo("ontology-refinement-source-map-v2");
      List<ObjectNode> reviewedGenericSourceMapRows =
          jsonlContent(reviewedGenericSourceMap.contentUtf8());
      assertThat(reviewedGenericSourceMapRows)
          .containsExactlyElementsOf(freshReviewedSourceMapRows);
      for (String ref : reviewedSupplementRefs) {
        ObjectNode row =
            reviewedGenericSourceMapRows.stream()
                .filter(value -> ref.equals(value.path("ref").asText()))
                .findFirst()
                .orElseThrow();
        assertThat(row.path("verificationState").asText()).isEqualTo("UNVERIFIED");
      }

      List<ObjectNode> forgedSourceMapRows =
          freshReviewedSourceMapRows.stream().map(ObjectNode::deepCopy).toList();
      ObjectNode forgedSourceMapRow =
          forgedSourceMapRows.stream()
              .filter(row -> row.path("ref").asText().startsWith("reviewed-supplement:"))
              .findFirst()
              .orElseThrow();
      assertThat(forgedSourceMapRow.path("verificationState").asText())
          .isEqualTo("UNVERIFIED");
      forgedSourceMapRow.put("verificationState", "MATCHES_REOPENED_BASE");
      List<CanonicalModulePayload> forgedPayloads = new ArrayList<>();
      for (VerifiedCanonicalPayload payload : freshReviewedSupplement.payloads()) {
        if (OntologyCatalogPublisher.SOURCE_MAP_FILE.equals(payload.descriptor().fileName())) {
          forgedPayloads.add(
              OntologyPublicationSupport.jsonlPayload(
                  modules,
                  payload.descriptor().fileName(),
                  payload.descriptor().artifactType(),
                  payload.descriptor().schemaVersion(),
                  forgedSourceMapRows));
        } else {
          forgedPayloads.add(
              new CanonicalModulePayload(
                  payload.descriptor().fileName(),
                  payload.descriptor().artifactType(),
                  payload.descriptor().schemaVersion(),
                  payload.descriptor().artifactId(),
                  payload.descriptor().mediaType(),
                  payload.canonicalUtf8()));
        }
      }
      forgedPayloads.sort(Comparator.comparing(CanonicalModulePayload::fileName));
      InstalledModulePublication forgedReviewedSupplement =
          modules.install(
              new ModuleInstallRequest(
                  new AnalysisStepModuleAddress(
                      run("p09-scoped-computation-reviewed-supplement-v5-forged-state"),
                      AnalysisStepKey.REPOSITORY_KNOWLEDGE,
                      6,
                      "ontology-catalog-publisher"),
                  "v5",
                  freshReviewedSupplement.receipt().upstreamArtifacts(),
                  freshReviewedSupplement.receipt().controls(),
                  freshReviewedSupplement.receipt().status(),
                  freshReviewedSupplement.receipt().gapRefs(),
                  forgedPayloads));
      ReopenedModulePublication reopenedForgedReviewedSupplement =
          modules.reopen(forgedReviewedSupplement.reference());
      assertThat(reopenedForgedReviewedSupplement.receipt().moduleVersion()).isEqualTo("v5");
      assertThat(reopenedForgedReviewedSupplement.receipt().upstreamArtifacts())
          .isEqualTo(freshReviewedSupplement.receipt().upstreamArtifacts());
      assertThat(reopenedForgedReviewedSupplement.receipt().controls())
          .isEqualTo(freshReviewedSupplement.receipt().controls());
      assertThat(reopenedForgedReviewedSupplement.receipt().status())
          .isEqualTo(freshReviewedSupplement.receipt().status());
      assertThat(reopenedForgedReviewedSupplement.receipt().gapRefs())
          .isEqualTo(freshReviewedSupplement.receipt().gapRefs());
      assertThat(reopenedForgedReviewedSupplement.payloads()).hasSize(5);
      assertThat(
              reopenedForgedReviewedSupplement.payloads().stream()
                  .map(payload -> payload.descriptor().fileName())
                  .toList())
          .containsExactly(
              OntologyCatalogPublisher.ADMISSION_FILE,
              OntologyCatalogPublisher.CATALOG_FILE,
              OntologyCatalogPublisher.COVERAGE_FILE,
              OntologyCatalogPublisher.REFINEMENT_FILE,
              OntologyCatalogPublisher.SOURCE_MAP_FILE);
      List<ObjectNode> reopenedForgedSourceMapRows =
          jsonlPayload(
              reopenedForgedReviewedSupplement, OntologyCatalogPublisher.SOURCE_MAP_FILE);
      assertThat(reopenedForgedSourceMapRows).hasSize(freshReviewedSourceMapRows.size());
      assertThat(reopenedForgedSourceMapRows.get(0))
          .isEqualTo(freshReviewedSourceMapRows.get(0));
      assertThat(
              reopenedForgedSourceMapRows
                  .get(0)
                  .path("context")
                  .path("sourceMapCount")
                  .asInt())
          .isEqualTo(
              freshReviewedSourceMapRows
                  .get(0)
                  .path("context")
                  .path("sourceMapCount")
                  .asInt());
      assertThat(
              reopenedForgedSourceMapRows.stream()
                  .filter(
                      row ->
                          forgedSourceMapRow.path("ref").asText().equals(row.path("ref").asText()))
                  .findFirst()
                  .orElseThrow()
                  .path("verificationState")
                  .asText())
          .isEqualTo("MATCHES_REOPENED_BASE");
      for (VerifiedCanonicalPayload payload : freshReviewedSupplement.payloads()) {
        if (OntologyCatalogPublisher.SOURCE_MAP_FILE.equals(payload.descriptor().fileName())) {
          continue;
        }
        VerifiedCanonicalPayload forgedPayload =
            reopenedForgedReviewedSupplement.payloads().stream()
                .filter(
                    value ->
                        value.descriptor().fileName().equals(payload.descriptor().fileName()))
                .findFirst()
                .orElseThrow();
        assertThat(forgedPayload.canonicalUtf8().copyToByteArray())
            .isEqualTo(payload.canonicalUtf8().copyToByteArray());
      }
      assertThatThrownBy(
              () -> reopenScopedRefined(freshReader, forgedReviewedSupplement.reference()))
          .isInstanceOf(RuntimeException.class);

      OntologyUsePublishedOutcome anchoredOutcome =
          freshBase.publishedOutcomes().stream()
              .filter(outcome -> outcome.sourceMap() != null)
              .filter(
                  outcome ->
                      freshSourceMaps.containsKey("canonical-outcome:" + outcome.taskRef()))
              .findFirst()
              .orElseThrow();
      String anchoredRef = "canonical-outcome:" + anchoredOutcome.taskRef();
      List<ObjectNode> downgradedSourceMapRows =
          freshSourceMapRows.stream().map(ObjectNode::deepCopy).toList();
      ObjectNode downgradedSourceMapRow =
          downgradedSourceMapRows.stream()
              .filter(row -> anchoredRef.equals(row.path("ref").asText()))
              .findFirst()
              .orElseThrow();
      assertThat(downgradedSourceMapRow.path("verificationState").asText())
          .isEqualTo("MATCHES_REOPENED_BASE");
      assertThat(downgradedSourceMapRow.path("value").isObject()).isTrue();
      assertThat(CODEC.encodeCanonical(downgradedSourceMapRow.path("value")).copyToByteArray())
          .isEqualTo(CODEC.encodeCanonical(anchoredOutcome.sourceMap()).copyToByteArray());
      ObjectNode driftedSourceMapValue =
          (ObjectNode) downgradedSourceMapRow.path("value").deepCopy();
      driftedSourceMapValue.put("readerNegativeNeutralField", "value-drift");
      assertThat(CODEC.encodeCanonical(driftedSourceMapValue).copyToByteArray())
          .isNotEqualTo(CODEC.encodeCanonical(anchoredOutcome.sourceMap()).copyToByteArray());
      downgradedSourceMapRow.set("value", driftedSourceMapValue);
      downgradedSourceMapRow.put("valueSha256", canonicalSha256(driftedSourceMapValue));
      downgradedSourceMapRow.put("verificationState", "UNVERIFIED");
      List<CanonicalModulePayload> downgradedPayloads = new ArrayList<>();
      for (VerifiedCanonicalPayload payload : freshPublication.payloads()) {
        if (OntologyCatalogPublisher.SOURCE_MAP_FILE.equals(payload.descriptor().fileName())) {
          downgradedPayloads.add(
              OntologyPublicationSupport.jsonlPayload(
                  modules,
                  payload.descriptor().fileName(),
                  payload.descriptor().artifactType(),
                  payload.descriptor().schemaVersion(),
                  downgradedSourceMapRows));
        } else {
          downgradedPayloads.add(
              new CanonicalModulePayload(
                  payload.descriptor().fileName(),
                  payload.descriptor().artifactType(),
                  payload.descriptor().schemaVersion(),
                  payload.descriptor().artifactId(),
                  payload.descriptor().mediaType(),
                  payload.canonicalUtf8()));
        }
      }
      downgradedPayloads.sort(Comparator.comparing(CanonicalModulePayload::fileName));
      InstalledModulePublication downgradedPublication =
          modules.install(
              new ModuleInstallRequest(
                  new AnalysisStepModuleAddress(
                      run("p09-scoped-computation-v5-canonical-ref-downgraded"),
                      AnalysisStepKey.REPOSITORY_KNOWLEDGE,
                      6,
                      "ontology-catalog-publisher"),
                  "v5",
                  freshPublication.receipt().upstreamArtifacts(),
                  freshPublication.receipt().controls(),
                  freshPublication.receipt().status(),
                  freshPublication.receipt().gapRefs(),
                  downgradedPayloads));
      ReopenedModulePublication reopenedDowngraded =
          modules.reopen(downgradedPublication.reference());
      assertThat(reopenedDowngraded.receipt().moduleVersion()).isEqualTo("v5");
      assertThat(reopenedDowngraded.receipt().upstreamArtifacts())
          .isEqualTo(freshPublication.receipt().upstreamArtifacts());
      assertThat(reopenedDowngraded.receipt().controls())
          .isEqualTo(freshPublication.receipt().controls());
      assertThat(reopenedDowngraded.receipt().status())
          .isEqualTo(freshPublication.receipt().status());
      assertThat(reopenedDowngraded.receipt().gapRefs())
          .isEqualTo(freshPublication.receipt().gapRefs());
      assertThat(reopenedDowngraded.payloads()).hasSize(5);
      List<ObjectNode> reopenedDowngradedSourceMapRows =
          jsonlPayload(reopenedDowngraded, OntologyCatalogPublisher.SOURCE_MAP_FILE);
      assertThat(reopenedDowngradedSourceMapRows).hasSize(freshSourceMapRows.size());
      assertThat(
              CODEC.encodeCanonical(reopenedDowngradedSourceMapRows.get(0)).copyToByteArray())
          .isEqualTo(CODEC.encodeCanonical(freshSourceMapRows.get(0)).copyToByteArray());
      ObjectNode reopenedDowngradedRow =
          reopenedDowngradedSourceMapRows.stream()
              .filter(row -> anchoredRef.equals(row.path("ref").asText()))
              .findFirst()
              .orElseThrow();
      assertThat(reopenedDowngradedRow.path("verificationState").asText())
          .isEqualTo("UNVERIFIED");
      assertThat(reopenedDowngradedRow.path("valueSha256").asText())
          .isEqualTo(canonicalSha256(reopenedDowngradedRow.path("value")));
      assertThat(CODEC.encodeCanonical(reopenedDowngradedRow.path("value")).copyToByteArray())
          .isEqualTo(CODEC.encodeCanonical(driftedSourceMapValue).copyToByteArray());
      for (ObjectNode sourceMapRow : freshSourceMapRows) {
        if (anchoredRef.equals(sourceMapRow.path("ref").asText())
            || "HEADER".equals(sourceMapRow.path("recordKind").asText())) {
          continue;
        }
        ObjectNode reopenedSourceMapRow =
            reopenedDowngradedSourceMapRows.stream()
                .filter(
                    value ->
                        sourceMapRow.path("ref").asText().equals(value.path("ref").asText()))
                .findFirst()
                .orElseThrow();
        assertThat(CODEC.encodeCanonical(reopenedSourceMapRow).copyToByteArray())
            .isEqualTo(CODEC.encodeCanonical(sourceMapRow).copyToByteArray());
      }
      for (VerifiedCanonicalPayload payload : freshPublication.payloads()) {
        if (OntologyCatalogPublisher.SOURCE_MAP_FILE.equals(payload.descriptor().fileName())) {
          continue;
        }
        VerifiedCanonicalPayload reopenedPayload =
            reopenedDowngraded.payloads().stream()
                .filter(
                    value ->
                        value.descriptor().fileName().equals(payload.descriptor().fileName()))
                .findFirst()
                .orElseThrow();
        assertThat(reopenedPayload.canonicalUtf8().copyToByteArray())
            .isEqualTo(payload.canonicalUtf8().copyToByteArray());
      }
      Executable rejectDowngradedCanonical =
          () ->
              assertThatThrownBy(
                      () -> reopenScopedRefined(freshReader, downgradedPublication.reference()))
                  .isInstanceOf(RuntimeException.class);

      assertThat(input.toJson().path("rawArtifacts")).isEmpty();
      assertThat(finalTaskRefs).hasSizeGreaterThan(1);
      String terminalTaskRef = finalTaskRefs.get(0);
      String externalReadingTaskRef = "p09-refinement-reading:unselected";
      assertThat(finalTaskRefs).doesNotContain(externalReadingTaskRef);
      ObjectNode terminalRaw =
          JSON.createObjectNode()
              .put("taskRef", terminalTaskRef)
              .put("diagnostic", "ACTUAL_MODEL_RESPONSE_CAPTURED")
              .put("rawBytes", "synthetic terminal capture UTF-8");
      ObjectNode externalReadingRaw =
          JSON.createObjectNode()
              .put("taskRef", externalReadingTaskRef)
              .put("diagnostic", "REFINEMENT_READING_RAW_CAPTURED")
              .put("rawBytes", "synthetic refinement reading capture UTF-8");

      ObjectNode externalOnlyWire = effectiveWire.deepCopy();
      ((ArrayNode) externalOnlyWire.path("rawArtifacts")).add(externalReadingRaw.deepCopy());
      OntologyRefinementInput.EffectiveCatalog externalOnlyCatalog =
          OntologyRefinementInput.EffectiveCatalog.reopen(externalOnlyWire);
      OntologyPublication externalOnlyPublication =
          publishScopedRefined(
              new OntologyCatalogPublisher(modules, steps, modules, controls)
              .withSemanticUsePublication(semantic),
              run("p09-scoped-computation-v5-external-reading-raw"),
              controls,
              input,
              externalOnlyCatalog);
      OntologyRefinementInput.EffectiveCatalog externalOnlyReopened =
          reopenScopedRefined(freshReader, externalOnlyPublication.checkpoint());
      ObjectNode externalOnlyReopenedWire = externalOnlyReopened.toJson();
      assertThat(externalOnlyReopenedWire.path("rawArtifacts")).hasSize(1);
      assertThat(
              externalOnlyReopenedWire.path("rawArtifacts").findValues("taskRef").stream()
                  .filter(value -> externalReadingTaskRef.equals(value.asText()))
                  .count())
          .isEqualTo(1);
      assertThat(externalOnlyReopenedWire.path("rawArtifacts").get(0))
          .isEqualTo(externalReadingRaw);
      for (String taskRef : finalTaskRefs) {
        assertThat(dispositionFor(externalOnlyReopenedWire, taskRef)).isNotNull();
        assertThat(dispositionFor(externalOnlyReopenedWire, taskRef).path("rawArtifacts"))
            .isEmpty();
      }

      ObjectNode linkedWire = effectiveWire.deepCopy();
      ArrayNode linkedRawArtifacts = (ArrayNode) linkedWire.path("rawArtifacts");
      linkedRawArtifacts.add(terminalRaw.deepCopy());
      linkedRawArtifacts.add(externalReadingRaw.deepCopy());
      ObjectNode linkedDisposition = dispositionFor(linkedWire, terminalTaskRef);
      assertThat(linkedDisposition).isNotNull();
      ((ArrayNode) linkedDisposition.path("rawArtifacts")).add(terminalRaw.deepCopy());
      OntologyRefinementInput.EffectiveCatalog linkedCatalog =
          OntologyRefinementInput.EffectiveCatalog.reopen(linkedWire);
      OntologyPublication linkedPublication =
          publishScopedRefined(
              new OntologyCatalogPublisher(modules, steps, modules, controls)
              .withSemanticUsePublication(semantic),
              run("p09-scoped-computation-v5-linked-raw"),
              controls,
              input,
              linkedCatalog);
      ReopenedModulePublication linkedSaved = modules.reopen(linkedPublication.checkpoint());
      List<ObjectNode> linkedLogRows =
          jsonlPayload(linkedSaved, OntologyCatalogPublisher.REFINEMENT_FILE);
      assertThat(linkedLogRows)
          .allSatisfy(
              row ->
                  assertThat(row.path("schemaVersion").asText())
                      .isEqualTo("ontology-refinement-log-v2"));
      assertThat(linkedLogRows.get(0).path("context").path("rawArtifactCount").asInt())
          .isEqualTo(2);
      List<ObjectNode> linkedRawRows =
          linkedLogRows.stream()
              .skip(1)
              .filter(row -> "RAW_ARTIFACT".equals(row.path("recordKind").asText()))
              .toList();
      assertThat(linkedRawRows).hasSize(2);
      assertThat(linkedRawRows.get(0).path("rawArtifact")).isEqualTo(terminalRaw);
      assertThat(linkedRawRows.get(1).path("rawArtifact")).isEqualTo(externalReadingRaw);
      assertThat(
              linkedRawRows.stream()
                  .filter(row -> terminalRaw.equals(row.path("rawArtifact")))
                  .count())
          .isEqualTo(1);
      assertThat(
              linkedRawRows.stream()
                  .filter(row -> externalReadingRaw.equals(row.path("rawArtifact")))
                  .count())
          .isEqualTo(1);
      assertThat(linkedRawRows)
          .allSatisfy(
              row -> {
                ObjectNode raw = (ObjectNode) row.path("rawArtifact");
                assertThat(raw.path("taskRef").asText())
                    .isIn(terminalTaskRef, externalReadingTaskRef);
                assertThat(raw.path("rawBytes").asText())
                    .isIn(
                        terminalRaw.path("rawBytes").asText(),
                        externalReadingRaw.path("rawBytes").asText());
                assertThat(row.path("rawArtifactSha256").asText())
                    .isEqualTo(canonicalSha256(raw));
              });

      OntologyRefinementInput.EffectiveCatalog linkedReopened =
          reopenScopedRefined(freshReader, linkedPublication.checkpoint());
      ObjectNode linkedReopenedWire = linkedReopened.toJson();
      assertThat(linkedReopenedWire.path("rawArtifacts")).hasSize(2);
      assertThat(
              linkedReopenedWire.path("rawArtifacts").findValues("taskRef").stream()
                  .filter(value -> terminalTaskRef.equals(value.asText()))
                  .count())
          .isEqualTo(1);
      assertThat(
              linkedReopenedWire.path("rawArtifacts").findValues("taskRef").stream()
                  .filter(value -> externalReadingTaskRef.equals(value.asText()))
                  .count())
          .isEqualTo(1);
      ObjectNode reopenedTerminalDisposition =
          dispositionFor(linkedReopenedWire, terminalTaskRef);
      assertThat(reopenedTerminalDisposition).isNotNull();
      assertThat(reopenedTerminalDisposition.path("rawArtifacts")).hasSize(1);
      assertThat(reopenedTerminalDisposition.path("rawArtifacts").get(0))
          .isEqualTo(terminalRaw);
      for (String otherTaskRef : finalTaskRefs) {
        if (!terminalTaskRef.equals(otherTaskRef)) {
          assertThat(dispositionFor(linkedReopenedWire, otherTaskRef).path("rawArtifacts"))
              .isEmpty();
        }
      }

      ObjectNode duplicatedRawCoverage =
          withoutEnvelope(jsonPayload(linkedSaved, OntologyCatalogPublisher.COVERAGE_FILE));
      assertThat(duplicatedRawCoverage.path("rawArtifactCount").asInt()).isEqualTo(2);
      assertThat(duplicatedRawCoverage.path("counts").path("rawArtifacts").asInt())
          .isEqualTo(2);
      duplicatedRawCoverage.put("rawArtifactCount", 3);
      ((ObjectNode) duplicatedRawCoverage.path("counts")).put("rawArtifacts", 3);
      ObjectNode duplicatedRawAdmission =
          withoutEnvelope(jsonPayload(linkedSaved, OntologyCatalogPublisher.ADMISSION_FILE));
      duplicatedRawAdmission.put("coverageSha256", canonicalSha256(duplicatedRawCoverage));

      List<ObjectNode> duplicatedRawLogRows = new ArrayList<>();
      linkedLogRows.forEach(row -> duplicatedRawLogRows.add(row.deepCopy()));
      ObjectNode externalReadingRawLogRow =
          linkedLogRows.stream()
              .filter(row -> externalReadingRaw.equals(row.path("rawArtifact")))
              .findFirst()
              .orElseThrow();
      assertThat(externalReadingRawLogRow.path("rawArtifactSha256").asText())
          .isEqualTo(canonicalSha256(externalReadingRaw));
      int rawRowEnd = duplicatedRawLogRows.size();
      for (int index = 1; index < duplicatedRawLogRows.size(); index++) {
        if ("DECISION_ADDRESS"
            .equals(duplicatedRawLogRows.get(index).path("recordKind").asText())) {
          rawRowEnd = index;
          break;
        }
      }
      duplicatedRawLogRows.add(rawRowEnd, externalReadingRawLogRow.deepCopy());
      ((ObjectNode) duplicatedRawLogRows.get(0).path("context")).put("rawArtifactCount", 3);
      List<ObjectNode> duplicatedRawRows =
          duplicatedRawLogRows.stream()
              .skip(1)
              .filter(row -> "RAW_ARTIFACT".equals(row.path("recordKind").asText()))
              .toList();
      assertThat(duplicatedRawRows).hasSize(3);
      assertThat(
              duplicatedRawRows.stream()
                  .filter(row -> externalReadingRaw.equals(row.path("rawArtifact")))
                  .count())
          .isEqualTo(2);
      assertThat(
              duplicatedRawRows.stream()
                  .filter(row -> terminalRaw.equals(row.path("rawArtifact")))
                  .count())
          .isEqualTo(1);
      duplicatedRawRows.forEach(
          row ->
              assertThat(row.path("rawArtifactSha256").asText())
                  .isEqualTo(canonicalSha256(row.path("rawArtifact"))));
      List<ObjectNode> linkedDecisionRows =
          linkedLogRows.stream()
              .skip(1)
              .filter(row -> !"RAW_ARTIFACT".equals(row.path("recordKind").asText()))
              .toList();
      List<ObjectNode> duplicatedDecisionRows =
          duplicatedRawLogRows.stream()
              .skip(1)
              .filter(row -> !"RAW_ARTIFACT".equals(row.path("recordKind").asText()))
              .toList();
      assertThat(duplicatedDecisionRows).hasSize(linkedDecisionRows.size());
      for (int index = 0; index < linkedDecisionRows.size(); index++) {
        assertThat(CODEC.encodeCanonical(duplicatedDecisionRows.get(index)).copyToByteArray())
            .isEqualTo(CODEC.encodeCanonical(linkedDecisionRows.get(index)).copyToByteArray());
      }

      List<CanonicalModulePayload> duplicatedRawPayloads = new ArrayList<>();
      for (VerifiedCanonicalPayload payload : linkedSaved.payloads()) {
        if (OntologyCatalogPublisher.REFINEMENT_FILE.equals(payload.descriptor().fileName())) {
          duplicatedRawPayloads.add(
              OntologyPublicationSupport.jsonlPayload(
                  modules,
                  payload.descriptor().fileName(),
                  payload.descriptor().artifactType(),
                  payload.descriptor().schemaVersion(),
                  duplicatedRawLogRows));
        } else if (OntologyCatalogPublisher.COVERAGE_FILE.equals(payload.descriptor().fileName())) {
          duplicatedRawPayloads.add(
              OntologyPublicationSupport.standalonePayload(
                  modules,
                  payload.descriptor().fileName(),
                  payload.descriptor().artifactType(),
                  payload.descriptor().schemaVersion(),
                  duplicatedRawCoverage));
        } else if (OntologyCatalogPublisher.ADMISSION_FILE.equals(
            payload.descriptor().fileName())) {
          duplicatedRawPayloads.add(
              OntologyPublicationSupport.standalonePayload(
                  modules,
                  payload.descriptor().fileName(),
                  payload.descriptor().artifactType(),
                  payload.descriptor().schemaVersion(),
                  duplicatedRawAdmission));
        } else {
          duplicatedRawPayloads.add(
              new CanonicalModulePayload(
                  payload.descriptor().fileName(),
                  payload.descriptor().artifactType(),
                  payload.descriptor().schemaVersion(),
                  payload.descriptor().artifactId(),
                  payload.descriptor().mediaType(),
                  payload.canonicalUtf8()));
        }
      }
      duplicatedRawPayloads.sort(Comparator.comparing(CanonicalModulePayload::fileName));
      InstalledModulePublication duplicatedRawPublication =
          modules.install(
              new ModuleInstallRequest(
                  new AnalysisStepModuleAddress(
                      run("p09-scoped-computation-v5-duplicated-off-final-raw"),
                      AnalysisStepKey.REPOSITORY_KNOWLEDGE,
                      6,
                      "ontology-catalog-publisher"),
                  "v5",
                  linkedSaved.receipt().upstreamArtifacts(),
                  linkedSaved.receipt().controls(),
                  linkedSaved.receipt().status(),
                  linkedSaved.receipt().gapRefs(),
                  duplicatedRawPayloads));
      ReopenedModulePublication reopenedDuplicatedRaw =
          modules.reopen(duplicatedRawPublication.reference());
      assertThat(reopenedDuplicatedRaw.receipt().moduleVersion()).isEqualTo("v5");
      assertThat(reopenedDuplicatedRaw.receipt().upstreamArtifacts())
          .isEqualTo(linkedSaved.receipt().upstreamArtifacts());
      assertThat(reopenedDuplicatedRaw.receipt().controls())
          .isEqualTo(linkedSaved.receipt().controls());
      assertThat(reopenedDuplicatedRaw.receipt().status())
          .isEqualTo(linkedSaved.receipt().status());
      assertThat(reopenedDuplicatedRaw.receipt().gapRefs())
          .isEqualTo(linkedSaved.receipt().gapRefs());
      assertThat(reopenedDuplicatedRaw.payloads()).hasSize(5);
      List<ObjectNode> reopenedDuplicatedRawLogRows =
          jsonlPayload(reopenedDuplicatedRaw, OntologyCatalogPublisher.REFINEMENT_FILE);
      List<ObjectNode> reopenedDuplicatedRawRows =
          reopenedDuplicatedRawLogRows.stream()
              .skip(1)
              .filter(row -> "RAW_ARTIFACT".equals(row.path("recordKind").asText()))
              .toList();
      assertThat(
              reopenedDuplicatedRawLogRows
                  .get(0)
                  .path("context")
                  .path("rawArtifactCount")
                  .asInt())
          .isEqualTo(3);
      assertThat(reopenedDuplicatedRawRows).hasSize(3);
      assertThat(
              reopenedDuplicatedRawRows.stream()
                  .filter(row -> externalReadingRaw.equals(row.path("rawArtifact")))
                  .count())
          .isEqualTo(2);
      ObjectNode reopenedDuplicatedCoverage =
          withoutEnvelope(
              jsonPayload(reopenedDuplicatedRaw, OntologyCatalogPublisher.COVERAGE_FILE));
      assertThat(reopenedDuplicatedCoverage.path("rawArtifactCount").asInt()).isEqualTo(3);
      assertThat(reopenedDuplicatedCoverage.path("counts").path("rawArtifacts").asInt())
          .isEqualTo(3);
      ObjectNode reopenedDuplicatedAdmission =
          withoutEnvelope(
              jsonPayload(reopenedDuplicatedRaw, OntologyCatalogPublisher.ADMISSION_FILE));
      assertThat(reopenedDuplicatedAdmission.path("coverageSha256").asText())
          .isEqualTo(canonicalSha256(duplicatedRawCoverage));
      assertThat(reopenedDuplicatedAdmission).isEqualTo(duplicatedRawAdmission);
      for (VerifiedCanonicalPayload payload : linkedSaved.payloads()) {
        if (OntologyCatalogPublisher.REFINEMENT_FILE.equals(payload.descriptor().fileName())
            || OntologyCatalogPublisher.COVERAGE_FILE.equals(payload.descriptor().fileName())
            || OntologyCatalogPublisher.ADMISSION_FILE.equals(payload.descriptor().fileName())) {
          continue;
        }
        VerifiedCanonicalPayload reopenedPayload =
            reopenedDuplicatedRaw.payloads().stream()
                .filter(
                    value ->
                        value.descriptor().fileName().equals(payload.descriptor().fileName()))
                .findFirst()
                .orElseThrow();
        assertThat(reopenedPayload.canonicalUtf8().copyToByteArray())
            .isEqualTo(payload.canonicalUtf8().copyToByteArray());
      }
      Executable rejectDuplicatedOffFinalRaw =
          () ->
              assertThatThrownBy(
                      () -> reopenScopedRefined(freshReader, duplicatedRawPublication.reference()))
                  .isInstanceOf(RuntimeException.class);
      Executable rejectDuplicatedOffFinalRawHtml =
          () ->
              assertThatThrownBy(
                      () ->
                          freshReader.read(
                              run("p09-scoped-computation-v5-duplicated-off-final-raw"),
                              duplicatedRawPublication.reference(),
                              BusinessOutputArtifactKey.ONTOLOGY_VIEW_HTML,
                              16_000_000))
                  .isInstanceOf(RuntimeException.class);

      ObjectNode unlinkedWire = effectiveWire.deepCopy();
      ArrayNode unlinkedRawArtifacts = (ArrayNode) unlinkedWire.path("rawArtifacts");
      unlinkedRawArtifacts.add(terminalRaw.deepCopy());
      unlinkedRawArtifacts.add(externalReadingRaw.deepCopy());
      OntologyRefinementInput.EffectiveCatalog unlinkedCatalog =
          OntologyRefinementInput.EffectiveCatalog.reopen(unlinkedWire);
      assertThatThrownBy(
              () ->
                  publishScopedRefined(
                      new OntologyCatalogPublisher(modules, steps, modules, controls)
              .withSemanticUsePublication(semantic),
                      run("p09-scoped-computation-v5-unlinked-final-raw"),
                      controls,
                      input,
                      unlinkedCatalog))
          .isInstanceOf(RuntimeException.class);
      assertAll(
          "re-signed v5 Reader negatives",
          rejectDowngradedCanonical,
          rejectDuplicatedOffFinalRaw,
          rejectDuplicatedOffFinalRawHtml);
    }
  }

  @Test
  void publishesActualLocalOutcomesAsV2ThreeFileCheckpointAndReopensFreshly() throws Exception {
    StoredScenario stored = installScenario();
    ReopenedModulePublication raw;
    OntologyUseCheckpoint reopened;
    try (RunStoreHandle handle = RunStoreBootstrap.open(stored.storeRoot())) {
      CanonicalArtifactPolicyRegistry policies = OntologyP09StorageFixture.policies();
      CanonicalModuleArtifactStore modules =
          OntologyP09StorageFixture.moduleStore(handle, policies);
      CanonicalAnalysisStepArtifactStore steps =
          OntologyP09StorageFixture.stepStore(handle, policies);
      raw = modules.reopen(stored.checkpoint());
      reopened =
          new OntologyCheckpointReader(modules, steps)
              .reopenUses(stored.checkpoint(), stored.step05().sourceBasis());
    }

    assertThat(reopened.verifiedScopedSelection()).isNull();
    assertThat(raw.receipt().moduleVersion()).isEqualTo("v2");
    assertThat(raw.payloads())
        .extracting(payload -> payload.descriptor().fileName())
        .containsExactlyInAnyOrder(
            "ontology-task-manifest.json",
            "ontology-single-results.jsonl",
            "ontology-single-coverage.json");
    assertThat(raw.payloads())
        .extracting(payload -> payload.descriptor().schemaVersion())
        .containsExactlyInAnyOrder(
            "ontology-use-task-manifest-v1",
            "ontology-use-round-result-v1",
            "ontology-use-coverage-v1");

    ObjectNode manifest = jsonPayload(raw, "ontology-task-manifest.json");
    assertThat(manifest.path("schemaVersion").asText())
        .isEqualTo("ontology-use-task-manifest-v1");
    assertThat(manifest.path("tasks")).isNotEmpty();

    List<ObjectNode> resultLines = jsonlPayload(raw, "ontology-single-results.jsonl");
    assertThat(resultLines).isNotEmpty();
    assertThat(resultLines.get(0).path("recordKind").asText()).isEqualTo("HEADER");
    assertThat(resultLines.get(0).path("context").path("selectedTaskRefs").size())
        .isEqualTo(resultLines.size() - 1);
    ObjectNode publishedOutcome = resultLines.get(1).path("outcome").deepCopy();
    List<String> outcomeFields = new ArrayList<>();
    publishedOutcome.fieldNames().forEachRemaining(outcomeFields::add);
    assertThat(outcomeFields)
        .contains(
            "schemaVersion",
            "taskRef",
            "kind",
            "status",
            "inputFingerprint",
            "responseFingerprint",
            "outputSchema",
            "response",
            "validation",
            "completeMetadata");
    assertThat(publishedOutcome.has("preparedSnapshot")).isFalse();
    assertThat(resultLines.get(1).has("sourceMap")).isTrue();
    assertThat(rawText(raw)).doesNotContain("preparedSnapshot", "taskPrerequisites");

    ObjectNode coverage = jsonPayload(raw, "ontology-single-coverage.json");
    assertThat(coverage.path("schemaVersion").asText()).isEqualTo("ontology-use-coverage-v1");
    assertThat(coverage.path("counts").path("outcomes").asInt())
        .isEqualTo(resultLines.size() - 1);
    assertThat(coverage.path("counts").path("failed").asInt())
        .isGreaterThanOrEqualTo(1);

    var typed =
        reopened.publishedOutcomes().stream()
            .filter(value -> value.taskRef().equals(stored.successfulLocalTaskRef()))
            .findFirst()
            .orElseThrow();
    OntologyUseJobOutcome rehydrated =
        typed.rehydrate(stored.scenario().preparedByTask().get(stored.successfulLocalTaskRef()));
    assertThat(rehydrated.status()).isEqualTo(OntologyUseJobOutcome.Status.SUCCEEDED);
    assertThat(rehydrated.response()).isPresent();
    assertThat(rehydrated.validation()).isEqualTo(typed.validation());
    assertThat(rehydrated.responseFingerprint()).isEqualTo(typed.responseFingerprint());
  }

  @Test
  void checkpointReaderRejectsReversedManifestTasksInNewCanonicalEnvelope() throws Exception {
    StoredScenario stored = installScopedScenario();
    try (RunStoreHandle handle = RunStoreBootstrap.open(stored.storeRoot())) {
      CanonicalArtifactPolicyRegistry policies = OntologyP09StorageFixture.policies();
      CanonicalModuleArtifactStore modules =
          OntologyP09StorageFixture.moduleStore(handle, policies);
      CanonicalAnalysisStepArtifactStore steps =
          OntologyP09StorageFixture.stepStore(handle, policies);
      assertPreparationIdentity(stored);
      OntologyUseCheckpoint correctlyReopened =
          new OntologyCheckpointReader(modules, steps)
              .reopenUses(stored.checkpoint(), stored.step05().sourceBasis());
      assertThat(correctlyReopened.checkpoint()).isEqualTo(stored.checkpoint());
      ReopenedModulePublication original = modules.reopen(stored.checkpoint());

      ObjectNode nativeManifest = jsonPayload(original, "ontology-task-manifest.json");
      nativeManifest.remove("artifactType");
      nativeManifest.remove("artifactId");
      assertThat(correctlyReopened.manifest().toJson()).isEqualTo(nativeManifest);
      ObjectNode originalManifest = nativeManifest.deepCopy();
      ArrayNode tasks = (ArrayNode) nativeManifest.get("tasks");
      assertThat(tasks).hasSizeGreaterThan(1);
      reverse(tasks);
      assertManifestCountsAndIntegrity(originalManifest, nativeManifest);
      CanonicalModulePayload reorderedManifest =
          OntologyPublicationSupport.standalonePayload(
              modules,
              "ontology-task-manifest.json",
              OntologyPublicationSupport.MANIFEST_TYPE,
              OntologyPublicationSupport.USE_MANIFEST_SCHEMA,
              nativeManifest);

      List<CanonicalModulePayload> payloads = new ArrayList<>();
      for (VerifiedCanonicalPayload payload : original.payloads()) {
        if (!"ontology-task-manifest.json".equals(payload.descriptor().fileName())) {
          payloads.add(
              new CanonicalModulePayload(
                  payload.descriptor().fileName(),
                  payload.descriptor().artifactType(),
                  payload.descriptor().schemaVersion(),
                  payload.descriptor().artifactId(),
                  payload.descriptor().mediaType(),
                  payload.canonicalUtf8()));
        }
      }
      payloads.add(reorderedManifest);
      payloads.sort(Comparator.comparing(CanonicalModulePayload::fileName));

      InstalledModulePublication altered =
          modules.install(
              new ModuleInstallRequest(
                  new AnalysisStepModuleAddress(
                      run("p09-reordered-manifest-consumer"),
                      AnalysisStepKey.FLOW_INTERPRETATION,
                      12,
                      "ontology-single-recognizer"),
                  "v2",
                  original.receipt().upstreamArtifacts(),
                  original.receipt().controls(),
                  original.receipt().status(),
                  original.receipt().gapRefs(),
                  payloads));

      assertThatThrownBy(
              () ->
                  new OntologyCheckpointReader(modules, steps)
                      .reopenUses(altered.reference(), stored.step05().sourceBasis()))
          .isInstanceOf(RuntimeException.class);
    }
  }

  @Test
  void publishesActualPartialPairResultsAsV2FiveFileCatalogWithoutAcceptance() throws Exception {
    StoredScenario stored = installScenario();
    OntologyPublication publication;
    ReopenedModulePublication raw;
    try (RunStoreHandle handle = RunStoreBootstrap.open(stored.storeRoot())) {
      CanonicalArtifactPolicyRegistry policies = OntologyP09StorageFixture.policies();
      CanonicalModuleArtifactStore modules =
          OntologyP09StorageFixture.moduleStore(handle, policies);
      CanonicalAnalysisStepArtifactStore steps =
          OntologyP09StorageFixture.stepStore(handle, policies);
      OntologyUseCheckpoint first =
          new OntologyCheckpointReader(modules, steps)
              .reopenUses(stored.checkpoint(), stored.step05().sourceBasis());
      OntologyUsePublicationContext context =
          new OntologyUsePublicationContext(
              RUN,
              stored.controls(),
              stored.step05().stepReference(),
              stored.checkpoint(),
              stored.step05().sourceBasis());
      Map<String, ObjectNode> sourceMaps = new LinkedHashMap<>();
      for (OntologyUseJobOutcome outcome : stored.scenario().pairResults().outcomes()) {
        ObjectNode prepared = outcome.preparedSnapshot();
        if (prepared != null) {
          sourceMaps.put(outcome.taskRef(), (ObjectNode) prepared.path("sourceMap").deepCopy());
        }
      }
      OntologyUseCatalogInput input =
          new OntologyUseCatalogInput(
              context,
              first,
              stored.scenario().manifest(),
              stored.scenario().pairResults(),
              sourceMaps,
              stored.scenario().catalogSelection());
      publication =
          new OntologyCatalogPublisher(modules, steps, modules, stored.controls())
              .publishUses(input);
      raw = modules.reopen(publication.checkpoint());
    }

    assertThat(raw.receipt().moduleVersion()).isEqualTo("v2");
    assertThat(raw.payloads())
        .extracting(payload -> payload.descriptor().fileName())
        .containsExactlyInAnyOrder(
            "ontology-catalog.json",
            "ontology-pair-results.jsonl",
            "ontology-coverage.json",
            "ontology-source-map.jsonl",
            "ontology-admission.json");
    assertThat(raw.payloads())
        .extracting(payload -> payload.descriptor().schemaVersion())
        .containsExactlyInAnyOrder(
            "ontology-use-catalog-v1",
            "ontology-use-round-result-v1",
            "ontology-use-coverage-v1",
            "ontology-use-source-map-v1",
            "ontology-use-admission-v1");

    ObjectNode catalog = jsonPayload(raw, "ontology-catalog.json");
    assertThat(catalog.path("schemaVersion").asText()).isEqualTo("ontology-use-catalog-v1");
    assertThat(catalog.path("candidateRecords").isArray()).isTrue();
    assertThat(catalog.path("candidateRecords").findValuesAsText("admissionState"))
        .doesNotContain("ACCEPTED");
    assertThat(catalog.path("programMetrics").isArray()).isTrue();

    List<ObjectNode> pairLines = jsonlPayload(raw, "ontology-pair-results.jsonl");
    assertThat(pairLines).isNotEmpty();
    assertThat(pairLines.get(1).has("sourceMap")).isFalse();
    assertThat(pairLines.get(1).path("outcome").has("preparedSnapshot")).isFalse();
    Set<String> localRefs =
        stored.scenario().localResults().outcomes().stream()
            .map(OntologyUseJobOutcome::taskRef)
            .collect(java.util.stream.Collectors.toSet());
    List<ObjectNode> sourceMapLines = jsonlPayload(raw, "ontology-source-map.jsonl");
    assertThat(sourceMapLines).isNotEmpty();
    assertThat(
            sourceMapLines.stream()
                .skip(1)
                .map(value -> value.path("taskRef").asText())
                .toList())
        .doesNotContainAnyElementsOf(localRefs);
    assertThat(rawText(raw)).doesNotContain("preparedSnapshot", "taskPrerequisites");

    ObjectNode admission = jsonPayload(raw, "ontology-admission.json");
    assertThat(admission.path("schemaVersion").asText()).isEqualTo("ontology-use-admission-v1");
    assertThat(admission.path("decision").path("state").asText()).isEqualTo("WITHHELD");
    assertThat(admission.path("decision").path("admittedRecordRefs")).hasSize(0);
    assertThat(admission.path("decision").path("admittedProgramIds")).hasSize(0);
    assertThat(publication.admission().path("decision").path("state").asText())
        .isEqualTo("WITHHELD");
  }

  @Test
  void ontologyOutputControlsAreStageLocalAndDoNotReplaceStep05Controls() throws Exception {
    assertStageLocalOutputControls(false);
  }

  @Test
  void changedCatalogControlsDoNotInvalidateVerifiedPriorCheckpoint() throws Exception {
    assertStageLocalOutputControls(true);
  }

  private void assertStageLocalOutputControls(boolean changedCatalogControls) throws Exception {
    StoredScenario stored = installScenario();
    ArtifactControls outputControls = distinctOntologyControls(stored.controls());
    ArtifactControls firstControls = changedCatalogControls ? stored.controls() : outputControls;
    AnalysisRunId outputRun = run("p09-distinct-ontology-output-controls");
    ModulePublicationReference checkpoint;
    OntologyPublication publication;

    try (RunStoreHandle handle = RunStoreBootstrap.open(stored.storeRoot())) {
      CanonicalArtifactPolicyRegistry policies = OntologyP09StorageFixture.policies();
      CanonicalModuleArtifactStore modules = OntologyP09StorageFixture.moduleStore(handle, policies);
      CanonicalAnalysisStepArtifactStore steps = OntologyP09StorageFixture.stepStore(handle, policies);
      checkpoint =
          new OntologyCheckpointPublisher(modules)
              .publishUses(
                  outputRun,
                  firstControls,
                  stored.step05().stepReference(),
                  stored.step05().sourceBasis(),
                  stored.scenario().manifest(),
                  stored.scenario().localResults(),
                  stored.checkpointSelection());
      OntologyUseCheckpoint first =
          new OntologyCheckpointReader(modules, steps)
              .reopenUses(checkpoint, stored.step05().sourceBasis());
      OntologyUsePublicationContext context =
          new OntologyUsePublicationContext(
              outputRun,
              outputControls,
              stored.step05().stepReference(),
              checkpoint,
              stored.step05().sourceBasis());
      Map<String, ObjectNode> sourceMaps = new LinkedHashMap<>();
      for (OntologyUseJobOutcome outcome : stored.scenario().pairResults().outcomes()) {
        ObjectNode prepared = outcome.preparedSnapshot();
        if (prepared != null && prepared.path("sourceMap").isObject()) {
          sourceMaps.put(outcome.taskRef(), (ObjectNode) prepared.path("sourceMap").deepCopy());
        }
      }
      OntologyUseCatalogInput input =
          new OntologyUseCatalogInput(
              context,
              first,
              stored.scenario().manifest(),
              stored.scenario().pairResults(),
              sourceMaps,
              stored.scenario().catalogSelection());
      publication =
          new OntologyCatalogPublisher(modules, steps, modules, outputControls)
              .publishUses(input);
      assertThat(publication.checkpoint()).isNotNull();
      assertThat(publication.admission().path("decision").path("state").asText())
          .isEqualTo("WITHHELD");
    }

    try (RunStoreHandle handle = RunStoreBootstrap.open(stored.storeRoot())) {
      CanonicalArtifactPolicyRegistry policies = OntologyP09StorageFixture.policies();
      CanonicalModuleArtifactStore modules = OntologyP09StorageFixture.moduleStore(handle, policies);
      CanonicalAnalysisStepArtifactStore steps = OntologyP09StorageFixture.stepStore(handle, policies);
      OntologyUseCheckpoint reopened =
          new OntologyCheckpointReader(modules, steps)
              .reopenUses(checkpoint, stored.step05().sourceBasis());
      assertThat(reopened.controls()).isEqualTo(firstControls);
      assertThatThrownBy(
              () ->
                  new OntologyCheckpointReader(modules, steps)
                      .reopenUses(checkpoint, OntologyP09StorageFixture.wrongBasis(stored.step05())))
          .isInstanceOf(RuntimeException.class);
    }
  }

  @Test
  void keepsV1StrictAndRejectsWrongBasisSelectionScopeAndManifestIntegrity() throws Exception {
    StoredScenario stored = installScenario();
    try (RunStoreHandle handle = RunStoreBootstrap.open(stored.storeRoot())) {
      CanonicalArtifactPolicyRegistry policies = OntologyP09StorageFixture.policies();
      CanonicalModuleArtifactStore modules =
          OntologyP09StorageFixture.moduleStore(handle, policies);
      CanonicalAnalysisStepArtifactStore steps =
          OntologyP09StorageFixture.stepStore(handle, policies);
      OntologyCheckpointReader reader = new OntologyCheckpointReader(modules, steps);

      ModulePublicationReference oldV1 =
          OntologyP09StorageFixture.publishLegacyCheckpoint(
              modules, stored.step05(), stored.controls());
      assertThatThrownBy(() -> reader.reopenUses(oldV1, stored.step05().sourceBasis()))
          .isInstanceOf(RuntimeException.class);

      SelectedSourceBasis wrongBasis = OntologyP09StorageFixture.wrongBasis(stored.step05());
      assertThatThrownBy(() -> reader.reopenUses(stored.checkpoint(), wrongBasis))
          .isInstanceOf(RuntimeException.class);

      OntologyUseSelection wrongScope =
          new OntologyUseSelection(
              stored.checkpointSelection().oldSingleTaskRefs(),
              stored.checkpointSelection().oldPairTaskRefs(),
              List.of("unknown-use-task"));
      assertThatThrownBy(
              () ->
                  new OntologyCheckpointPublisher(modules)
                      .publishUses(
                          RUN,
                          stored.controls(),
                          stored.step05().stepReference(),
                          stored.step05().sourceBasis(),
                          stored.scenario().manifest(),
                          stored.scenario().localResults(),
                          wrongScope))
          .isInstanceOf(RuntimeException.class);
    }

    ObjectNode unknown = stored.scenario().manifest().toJson().deepCopy();
    unknown.put("unknownField", true);
    assertThatThrownBy(() -> UseTaskManifest.reopen(CODEC.encodeCanonical(unknown)))
        .isInstanceOf(IllegalArgumentException.class);
    ObjectNode wrongVersion = stored.scenario().manifest().toJson().deepCopy();
    wrongVersion.put("schemaVersion", "ontology-task-manifest-v0");
    assertThatThrownBy(() -> UseTaskManifest.reopen(CODEC.encodeCanonical(wrongVersion)))
        .isInstanceOf(IllegalArgumentException.class);
    ObjectNode tamperedIntegrity = stored.scenario().manifest().toJson().deepCopy();
    tamperedIntegrity.put("integritySha256", "0".repeat(64));
    assertThatThrownBy(() -> UseTaskManifest.reopen(CODEC.encodeCanonical(tamperedIntegrity)))
        .isInstanceOf(IllegalArgumentException.class);
  }

  private static OntologyRefinementInput openScopedRefinementBase(
      OntologyArtifactReader reader,
      ModulePublicationReference checkpoint,
      SelectedSourceBasis sourceBasis,
      OntologyRefinementInput.Scope scope,
      OntologyRefinementInput.Budget budget)
      throws Exception {
    Method method;
    try {
      method =
          reader
              .getClass()
              .getMethod(
                  "openScopedRefinementBase",
                  ModulePublicationReference.class,
                  SelectedSourceBasis.class,
                  OntologyRefinementInput.Scope.class,
                  OntologyRefinementInput.Budget.class);
    } catch (NoSuchMethodException missing) {
      throw new AssertionError(
          "API RED: missing public OntologyArtifactReader.openScopedRefinementBase seam", missing);
    }
    Object result = invoke(method, reader, checkpoint, sourceBasis, scope, budget);
    if (!(result instanceof OntologyRefinementInput input)) {
      throw new AssertionError(
          "openScopedRefinementBase must return OntologyRefinementInput");
    }
    return input;
  }

  private static OntologyPublication publishScopedRefined(
      OntologyCatalogPublisher publisher,
      AnalysisRunId run,
      ArtifactControls controls,
      OntologyRefinementInput input,
      OntologyRefinementInput.EffectiveCatalog catalog)
      throws Exception {
    Method method;
    try {
      method =
          publisher
              .getClass()
              .getMethod(
                  "publishScopedRefined",
                  AnalysisRunId.class,
                  ArtifactControls.class,
                  OntologyRefinementInput.class,
                  OntologyRefinementInput.EffectiveCatalog.class);
    } catch (NoSuchMethodException missing) {
      throw new AssertionError(
          "API RED: missing public OntologyCatalogPublisher.publishScopedRefined seam", missing);
    }
    Object result = invoke(method, publisher, run, controls, input, catalog);
    if (!(result instanceof OntologyPublication publication)) {
      throw new AssertionError("publishScopedRefined must return OntologyPublication");
    }
    return publication;
  }

  private static OntologyRefinementInput.EffectiveCatalog reopenScopedRefined(
      OntologyArtifactReader reader, ModulePublicationReference checkpoint) throws Exception {
    Method method;
    try {
      method =
          reader
              .getClass()
              .getMethod("reopenScopedRefined", ModulePublicationReference.class);
    } catch (NoSuchMethodException missing) {
      throw new AssertionError(
          "API RED: missing public OntologyArtifactReader.reopenScopedRefined seam", missing);
    }
    Object result = invoke(method, reader, checkpoint);
    if (!(result instanceof OntologyRefinementInput.EffectiveCatalog catalog)) {
      throw new AssertionError(
          "reopenScopedRefined must return OntologyRefinementInput.EffectiveCatalog");
    }
    return catalog;
  }

  private static ObjectNode stageOutcome(ObjectNode stage, String taskRef) {
    for (JsonNode value : stage.path("outcomes")) {
      if (taskRef.equals(value.path("taskRef").asText())) {
        return (ObjectNode) value;
      }
    }
    return null;
  }

  private static ObjectNode sourceMapEntry(ObjectNode input, String ref) {
    for (JsonNode value : input.path("sourceMaps")) {
      if (ref.equals(value.path("ref").asText())) {
        return (ObjectNode) value;
      }
    }
    return null;
  }

  private static ObjectNode dispositionFor(ObjectNode catalog, String taskRef) {
    for (JsonNode value : catalog.path("projectionData").path("taskDispositions")) {
      if (taskRef.equals(value.path("taskRef").asText())) {
        return (ObjectNode) value;
      }
    }
    return null;
  }

  private static ObjectNode recordFor(OntologyRefinementInput input, String taskRef) {
    return input.records().stream()
        .filter(record -> taskRef.equals(record.path("taskRef").asText()))
        .findFirst()
        .orElseThrow(() -> new AssertionError("missing refinement record: " + taskRef));
  }

  private static P09ReviewedSource selectP09ReviewedSource(
      ObjectNode input, OntologyUseMaterials materials) {
    List<String> observedOriginBodies = new ArrayList<>();
    for (JsonNode sourceMapEntry : input.path("sourceMaps")) {
      if (!sourceMapEntry.path("ref").asText().startsWith("canonical-outcome:")) {
        continue;
      }
      if (!(sourceMapEntry.path("value") instanceof ObjectNode sourceMap)) {
        continue;
      }
      for (JsonNode origin : sourceMap.path("bodyOrigins")) {
        JsonNode range = origin.path("range");
        String bodyRef = origin.path("bodyRef").asText();
        ObjectNode body = materials.body(bodyRef);
        String language = body == null ? "" : body.path("language").asText();
        String text = body == null ? "" : body.path("text").asText();
        String path = sourcePath(origin);
        String storedSha256 = sourceHash(origin);
        observedOriginBodies.add(
            "bodyRef="
                + bodyRef
                + ",bodyPresent="
                + (body != null)
                + ",language="
                + language
                + ",textLength="
                + text.length()
                + ",path="
                + path
                + ",sha256="
                + storedSha256
                + ",rangeStart="
                + range.path("startOffsetUtf16").asInt(-1)
                + ",rangeLength="
                + range.path("lengthUtf16").asInt(-1));
        if (bodyRef.isBlank()
            || body == null
            || !"JAVA".equals(language)
            || text.isBlank()
            || path.isBlank()
            || !path.endsWith(".java")
            || range.path("startOffsetUtf16").asInt(-1) != 0
            || range.path("lengthUtf16").asInt(-1) != text.length()) {
          continue;
        }
        String bodyDigest = sha256(text);
        if (!storedSha256.isBlank() && !storedSha256.equals(bodyDigest)) {
          continue;
        }
        String sourceKey = sourceMap.path("sourceKey").asText();
        if (sourceKey.isBlank()) {
          continue;
        }
        // Synthetic trusted-source fixture only: the selected body bytes are trusted for this
        // test seam; a method fragment supplied under a Java path does not establish original
        // full-file identity, and a missing origin SHA is never fabricated into the base map.
        String quote = text.substring(0, Math.min(text.length(), 32));
        ObjectNode selectedSourceMap = sourceMap.deepCopy();
        selectedSourceMap
            .putArray("readingBlocks")
            .addObject()
            .put("sourceRef", REVIEWED_SOURCE_REF)
            .put("blockRef", REVIEWED_BLOCK_REF)
            .put("bodyRef", bodyRef)
            .put("originalBodyRef", bodyRef)
            .putObject("sourceRange")
            .put("bodyRef", bodyRef)
            .put("projectedStartOffsetUtf16", 0)
            .put("lengthUtf16", text.length())
            .put("sourceStartOffsetUtf16", 0)
            .put("path", path)
            .put("sha256", bodyDigest);
        selectedSourceMap
            .withArray("sourceLocators")
            .addObject()
            .put("unitRef", REVIEWED_SOURCE_REF)
            .put("path", path)
            .put("sha256", bodyDigest)
            .putObject("range")
            .put("startOffsetUtf16", 0)
            .put("lengthUtf16", text.length())
            .put("text", text);
        ObjectNode actualInput = JSON.createObjectNode();
        actualInput
            .putArray("bodyStore")
            .addObject()
            .put("bodyRef", bodyRef)
            .put("language", "JAVA")
            .put("text", text);
        ObjectNode sourceUnit =
            actualInput
                .putArray("sourceUnits")
                .addObject()
                .put("unitRef", REVIEWED_SOURCE_REF)
                .put("role", "BACKEND_IMPLEMENTATION");
        sourceUnit.putArray("useRefs").add("p09-reviewed-source-use");
        sourceUnit.putArray("selectionRefs").add("p09-reviewed-source-selection");
        sourceUnit.putArray("blocks")
            .addObject()
            .put("blockRef", REVIEWED_BLOCK_REF)
            .put("bodyRef", bodyRef);
        return new P09ReviewedSource(
            sourceKey, bodyRef, text, path, bodyDigest, quote, selectedSourceMap, actualInput);
      }
    }
    throw new AssertionError(
        "P09 C-v4 source maps have no eligible nonempty Java body with a full-body range; "
            + "observed origin/body shapes: "
            + observedOriginBodies);
  }

  private static String sourcePath(JsonNode origin) {
    String path = origin.path("path").asText();
    if (!path.isBlank()) {
      return path;
    }
    return origin.path("range").path("path").asText();
  }

  private static String sourceHash(JsonNode origin) {
    String sha256 = origin.path("sha256").asText();
    if (!sha256.isBlank()) {
      return sha256;
    }
    return origin.path("range").path("sha256").asText();
  }

  private static VerifiedSourceTextSet syntheticTrustedSourceSet(
      OntologyP09StorageFixture.Step05 step05,
      P09ReviewedSource source,
      ArtifactControls controls) {
    byte[] bytes = source.text().getBytes(StandardCharsets.UTF_8);
    String digest = sha256(source.text());
    assertThat(digest).isEqualTo(source.sha256());
    return new VerifiedSourceTextSet(
        step05.sourceBasis().snapshotId().value(),
        "BOUNDED_PATH_SET",
        false,
        syntheticReference("synthetic-capability-profile", 'a'),
        syntheticReference("synthetic-source-inventory", 'b'),
        syntheticReference("synthetic-verified-snapshot", 'c'),
        controls,
        List.of(
            new VerifiedSourceTextDocument(
                ArtifactId.parse(
                    "file:" + sha256(source.path() + digest)),
                source.path(),
                "100644",
                "text/x-java",
                bytes.length,
                new Sha256Digest(digest),
                ImmutableBytes.copyOf(bytes))));
  }

  private static ObjectNode reviewedObjectTask(P09ReviewedSource source) {
    ObjectNode task = JSON.createObjectNode();
    task.put("taskKey", REVIEWED_READING_TASK)
        .put("kind", "BUILD")
        .put("question", "核对同一 P09 基准冻结源码中的独立对象标记。");
    task.putArray("scopeTaskRefs").add(REVIEWED_SOURCE_SCOPE);
    task.putArray("candidateMenu");
    task.putArray("sourceMenu")
        .addObject()
        .put("shortKey", REVIEWED_SOURCE_REF)
        .put("sourceTaskRef", REVIEWED_SOURCE_SCOPE)
        .put("sourceKey", source.sourceKey())
        .put("sourceRef", REVIEWED_SOURCE_REF)
        .put("blockRef", REVIEWED_BLOCK_REF);
    task.putArray("recordKinds").add("objects");
    task.putObject("modelConfiguration")
        .put("model", "gpt-5.6-luna")
        .put("reasoningEffort", "xhigh")
        .put("serviceTier", "default")
        .put("fastMode", false);
    return task;
  }

  private static ObjectNode emptyReviewedObjectBuildReading(
      OntologyRefinementInput.PreparedRead prepared) {
    ObjectNode response =
        JSON.createObjectNode()
            .put("schemaVersion", "ontology-refinement-response-v1")
            .put("taskKey", REVIEWED_READING_TASK);
    response.putArray("explicitDecisions");
    response.putArray("readRequests");
    response.putArray("issues");
    response.putArray("objects");
    byte[] raw = CODEC.encodeCanonical(response).copyToByteArray();

    ObjectNode reading = JSON.createObjectNode();
    reading.put("schemaVersion", OntologyRefinementInput.ReadingResult.VERSION);
    reading.put("taskKey", REVIEWED_READING_TASK);
    reading.put("kind", prepared.request().taskKind());
    reading.set("request", requestReceipt(prepared.request()));
    reading
        .putObject("rawResponse")
        .put("status", "COMPLETE")
        .put("actualBytes", raw.length)
        .put("retentionLimitBytes", StructuredModelRawCapture.RETENTION_LIMIT_BYTES);
    reading.set("response", response);
    reading.putArray("diagnostics");
    reading.putObject("metadata").set("sourceMap", prepared.sourceMap());
    return reading;
  }

  private static ObjectNode reviewedObjectDecision(P09ReviewedSource source) {
    ObjectNode after =
        JSON.createObjectNode()
            .put("key", REVIEWED_OBJECT_KEY)
            .put("name", "P09 同基准审定独立对象")
            .put("kind", "OBJECT")
            .put("meaning", "由同一 P09 基准中的冻结源码连续片段审定");
    ObjectNode facet = after.putArray("sourceFacets").addObject();
    facet
        .put("facetId", "facet-" + REVIEWED_OBJECT_KEY)
        .put("sourceRecordRef", "p09-reviewed-source-record:" + REVIEWED_OBJECT_KEY)
        .put("sourceReviewState", "SOURCE_REVIEWED")
        .put("sourceReviewed", true)
        .put("sourceKey", REVIEWED_SOURCE_REF)
        .put("quote", source.quote());
    facet
        .putObject("definition")
        .put("name", "P09 同基准审定独立对象")
        .put("meaning", "冻结源码中的独立对象标记");
    facet.putArray("facts").add("冻结源码连续片段包含独立对象标记");
    facet.putArray("conditions");
    facet.putArray("basisRefs").add(REVIEWED_BASIS_REF);
    after
        .putArray("support")
        .addObject()
        .put("sourceKey", REVIEWED_SOURCE_REF)
        .put("quote", source.quote());

    ObjectNode decision =
        JSON.createObjectNode()
            .put("decisionId", "p09-reviewed-object-add")
            .put("kind", "ADD_RECORD")
            .put("targetKind", "objects")
            .put("targetKey", REVIEWED_OBJECT_KEY)
            .put("readingTaskKey", REVIEWED_READING_TASK)
            .putNull("before")
            .putNull("reviewBefore")
            .putNull("readingRecordPath")
            .set("after", after);
    decision.putArray("basisRefs").add(REVIEWED_BASIS_REF);
    decision
        .putArray("reasons")
        .add("同一 P09 基准的冻结源码连续片段经来源审定后新增独立对象");
    return decision;
  }

  private static ObjectNode reviewedObjectSupplement(
      OntologyRefinementInput.EffectiveCatalog baseline,
      P09ReviewedSource source,
      ObjectNode reading,
      ObjectNode decision) {
    String baselineSha256 = canonicalSha256(baseline.toJson());
    ObjectNode wire = JSON.createObjectNode();
    wire.put("schemaVersion", OntologyReviewedSupplement.VERSION);
    wire.put("baselineSha256", baselineSha256);
    wire.put("sourceBasisKey", source.sourceKey());
    wire.putArray("readings").add(reading);
    wire.putArray("rawCaptures").add(rawCapture(reading));
    wire.putArray("verifiedSourceReceipts")
        .addObject()
        .put("basisRef", REVIEWED_BASIS_REF)
        .put("sourceRef", source.path() + "#0")
        .put("quote", source.quote())
        .put("path", source.path())
        .put("sha256", source.sha256())
        .put("startOffsetUtf16", 0)
        .put("lengthUtf16", source.quote().length())
        .put("verification", "CONTINUOUS_RAW_MATCH")
        .put("sourceBasisKey", source.sourceKey());
    wire.putArray("decisions").add(decision);
    wire.putArray("businessScopes");
    wire.putArray("relationBindings");
    wire.putObject("receipt")
        .put("schemaVersion", "ontology-reviewed-supplement-receipt-v1")
        .put("baselineSha256", baselineSha256)
        .put("sourceBasisKey", source.sourceKey())
        .put("reviewState", "AGENT_REVIEWED")
        .put("decisionCount", 1);
    return wire;
  }

  private static ObjectNode rawCapture(ObjectNode reading) {
    byte[] raw = CODEC.encodeCanonical(reading.path("response")).copyToByteArray();
    ObjectNode capture =
        JSON.createObjectNode()
            .put("schemaVersion", "ontology-raw-capture-v1")
            .put("status", "COMPLETE")
            .put("actualBytes", raw.length)
            .put("retentionLimitBytes", StructuredModelRawCapture.RETENTION_LIMIT_BYTES)
            .put("capturedUtf8Base64", Base64.getEncoder().encodeToString(raw));
    return JSON.createObjectNode().put("taskKey", REVIEWED_READING_TASK).set("capture", capture);
  }

  private static ObjectNode requestReceipt(StructuredModelRequest request) {
    return JSON.createObjectNode()
        .put("schemaVersion", "ontology-refinement-request-v1")
        .put("taskId", request.taskId())
        .put("taskKind", request.taskKind())
        .put("systemInstructions", request.systemInstructions())
        .put(
            "inputBase64",
            Base64.getEncoder().encodeToString(request.untrustedInputJson().copyToByteArray()))
        .put(
            "schemaBase64",
            Base64.getEncoder().encodeToString(request.outputJsonSchema().copyToByteArray()))
        .put("maxOutputBytes", request.maxOutputBytes())
        .put("presentedUtf8Bytes", request.presentedUtf8Bytes());
  }

  private static ArtifactReference syntheticReference(String prefix, char fill) {
    return new ArtifactReference(
        ArtifactId.parse(prefix + ":" + String.valueOf(fill).repeat(64)),
        new Sha256Digest(String.valueOf((char) (fill + 1)).repeat(64)));
  }

  private static ObjectNode withoutEnvelope(ObjectNode document) {
    ObjectNode body = document.deepCopy();
    body.remove("artifactType");
    body.remove("artifactId");
    return body;
  }

  private static Object invoke(Method method, Object target, Object... arguments) throws Exception {
    try {
      return method.invoke(target, arguments);
    } catch (InvocationTargetException failure) {
      Throwable cause = failure.getCause();
      if (cause instanceof Error error) {
        throw error;
      }
      if (cause instanceof RuntimeException runtime) {
        throw runtime;
      }
      if (cause instanceof Exception exception) {
        throw exception;
      }
      throw new AssertionError("reflective scoped refinement helper failed", cause);
    }
  }

  private StoredScenario installScenario() throws Exception {
    return installScenarioAt(temporaryDirectory, null, true);
  }

  private StoredScenario installScopedScenario() throws Exception {
    return installScenarioAt(
        temporaryDirectory, null, true, OntologyUseTestFixture.p03Scoped());
  }

  /** Test-only bridge for finite downstream consumers; it runs the same actual P09 scenario. */
  static StoredScenario installScenarioForTests(Path root) throws Exception {
    return installScenarioAt(root, null, true);
  }

  /** Test-only P06-shaped response adjustment for a bounded downstream branch case. */
  static StoredScenario installScenarioForTests(Path root, ResponseAdjustment adjustment)
      throws Exception {
    return installScenarioAt(root, adjustment, true);
  }

  /** Test-only success variant for downstream consumers; the ordinary P09 fault remains intact. */
  static StoredScenario installSuccessfulScenarioForTests(Path root, ResponseAdjustment adjustment)
      throws Exception {
    return installScenarioAt(root, adjustment, false);
  }

  private static StoredScenario installScenarioAt(
      Path root, ResponseAdjustment adjustment, boolean failFirstLocal) throws Exception {
    return installScenarioAt(root, adjustment, failFirstLocal, OntologyUseTestFixture.p03());
  }

  private static StoredScenario installScenarioAt(
      Path root,
      ResponseAdjustment adjustment,
      boolean failFirstLocal,
      OntologyUseTaskPlannerTest.Fixture sourceFixture)
      throws Exception {
    Path storeRoot = root.resolve("store");
    Path journal = root.resolve("journal");
    Files.createDirectory(storeRoot);
    Files.createDirectory(journal);
    CanonicalArtifactPolicyRegistry policies = OntologyP09StorageFixture.policies();
    ArtifactControls controls = OntologyP09StorageFixture.controls(policies);
    OntologyP09StorageFixture.Step05 step05;
    Scenario scenario;
    ModulePublicationReference checkpoint;
    try (RunStoreHandle handle = RunStoreBootstrap.openForTest(storeRoot)) {
      CanonicalModuleArtifactStore modules =
          OntologyP09StorageFixture.moduleStore(handle, policies);
      CanonicalAnalysisStepArtifactStore steps =
          OntologyP09StorageFixture.stepStore(handle, policies);
      step05 = OntologyP09StorageFixture.frozenStep05(modules, steps, controls, policies);
      scenario =
          actualScenario(
              journal,
              OntologyEvidenceCorpus.sourceKeyFor(step05.sourceBasis()),
              adjustment,
              failFirstLocal,
              sourceFixture);
      checkpoint =
          new OntologyCheckpointPublisher(modules)
              .publishUses(
                  RUN,
                  controls,
                  step05.stepReference(),
                  step05.sourceBasis(),
                  scenario.manifest(),
                  scenario.localResults(),
                  scenario.checkpointSelection());
    }
    return new StoredScenario(
        storeRoot, controls, step05, scenario, checkpoint, scenario.checkpointSelection());
  }

  static Scenario actualScenario(
      Path journal,
      String sourceKey,
      ResponseAdjustment adjustment,
      boolean failFirstLocal,
      OntologyUseTaskPlannerTest.Fixture base) {
    Map<String, JsonNode> entries = new LinkedHashMap<>();
    base.corpus()
        .entries()
        .forEach(
            (entryId, document) -> {
              ObjectNode copy = (ObjectNode) document.deepCopy();
              copy.put("sourceKey", sourceKey);
              entries.put(entryId, copy);
            });
    OntologyEvidenceCorpus corpus = new OntologyEvidenceCorpus(sourceKey, entries);
    // Preserve the supplied fixture's explicit neutral source-span facts and backend links while
    // rebinding only the source-map basis used by this copied frozen corpus.
    OntologyUseMaterials baseMaterials = base.materials();
    ObjectNode sourceMap = baseMaterials.sourceMap();
    sourceMap.put("sourceKey", sourceKey);
    rebindOriginalEntries(sourceMap, corpus);
    ObjectNode organizationReceipt = baseMaterials.organizationReceipt();
    organizationReceipt.put("sourceKey", sourceKey);
    OntologyUseMaterials materials =
        new OntologyUseMaterials(
            sourceKey, baseMaterials.input(), organizationReceipt, sourceMap);
    materials.requireExactOriginalEntries(corpus);
    OntologyUseTaskPlannerTest.Fixture fixture =
        new OntologyUseTaskPlannerTest.Fixture(
            corpus, materials, OntologyTaskPlanner.plan(corpus, OntologyUseTaskPlannerTest.profile()));
    UseTaskManifest manifest = OntologyUseTaskPlannerTest.planForTests(fixture);
    List<String> oldSingles =
        fixture.oldPlan().singletons().stream().map(OntologyTaskManifest.SingletonTask::taskRef).toList();
    List<String> oldPairs =
        fixture.oldPlan().pairs().stream().map(OntologyTaskManifest.PairTask::taskRef).toList();
    // The default P09 fault path deliberately keeps the complete old-pair selection. The finite
    // P10 success path is a real user selection: all old singleton refs plus the one existing
    // unique-backend parent pair, entry-peer/entry-third. Ambiguous PAGE+BACKEND parents remain
    // covered by the native General direct tests and are not removed from the frozen manifest.
    List<String> selectedPairRefs =
        failFirstLocal ? oldPairs : p10SuccessPairRefs(fixture, manifest);
    List<UseTaskManifest.Task> closure = manifest.expandSelection(oldSingles, selectedPairRefs);
    List<UseTaskManifest.Task> localTasks =
        closure.stream().filter(task -> task.kind() == OntologyUseKind.LOCAL).toList();
    Map<String, PreparedOntologyUseRequest> prepared = new LinkedHashMap<>();
    for (UseTaskManifest.Task task : localTasks) {
      prepared.put(
          task.taskRef(),
          new OntologyRequestFactory()
              .prepareUse(
                  manifest,
                  task.taskRef(),
                  corpus,
                  materials,
                  OntologyUsePrerequisites.none(),
                  OntologyUseTaskPlannerTest.profile(),
                  actualIdentity()));
    }
    String failedLocal = localTasks.get(0).taskRef();
    OntologyUseRoundResultSet localResults =
        new OntologyTaskExecutor(
                config(
                    journal,
                    new ActualProvider(
                        fixture,
                        manifest,
                        failFirstLocal ? failedLocal : null,
                        adjustment),
                    run("p09-local"),
                    OntologyUseTaskPlannerTest.profile()))
            .executeUses(new ArrayList<>(prepared.values()), "ontologySingleEntry");
    OntologyUseRoundResultSet pairResults =
        new OntologyDiscoveryCoordinator(
                config(
                    journal,
                    new ActualProvider(fixture, manifest, null, adjustment),
                    run("p09-pairs"),
                    OntologyUseTaskPlannerTest.profile()))
            .discoverUses(manifest, corpus, materials, closure, localResults);
    List<String> localRefs = localResults.outcomes().stream().map(OntologyUseJobOutcome::taskRef).toList();
    List<String> pairRefs = pairResults.outcomes().stream().map(OntologyUseJobOutcome::taskRef).toList();
    return new Scenario(
        fixture,
        manifest,
        localResults,
        pairResults,
        prepared,
        new OntologyUseSelection(oldSingles, List.of(), localRefs),
        new OntologyUseSelection(oldSingles, selectedPairRefs, pairRefs));
  }

  private static void rebindOriginalEntries(
      ObjectNode sourceMap, OntologyEvidenceCorpus corpus) {
    JsonNode originalEntriesNode = sourceMap.get("originalEntries");
    if (!(originalEntriesNode instanceof ArrayNode originalEntries)) {
      throw new AssertionError("P02 source map must contain an originalEntries array");
    }
    Set<String> existingEntryIds = new java.util.LinkedHashSet<>();
    for (JsonNode row : originalEntries) {
      if (!row.isObject()
          || !row.path("entryId").isTextual()
          || !existingEntryIds.add(row.path("entryId").asText())) {
        throw new AssertionError("P02 originalEntries must contain unique object entry IDs");
      }
    }
    if (!existingEntryIds.equals(corpus.entryIds())) {
      throw new AssertionError("P02 originalEntries must cover the copied corpus exactly");
    }
    originalEntries.removeAll();
    List<String> entryIds = new ArrayList<>(corpus.entryIds());
    entryIds.sort(Comparator.naturalOrder());
    for (String entryId : entryIds) {
      originalEntries
          .addObject()
          .put("entryId", entryId)
          .set("originalEvidence", corpus.entry(entryId));
    }
  }

  private static void assertPreparationIdentity(StoredScenario stored) {
    String expectedSourceKey = OntologyEvidenceCorpus.sourceKeyFor(stored.step05().sourceBasis());
    OntologyUseTaskPlannerTest.Fixture fixture = stored.scenario().fixture();
    assertThat(fixture.corpus().sourceKey()).isEqualTo(expectedSourceKey);
    assertThat(fixture.materials().sourceKey()).isEqualTo(expectedSourceKey);
    assertThat(fixture.materials().sourceMap().path("sourceKey").asText())
        .isEqualTo(expectedSourceKey);
    assertThat(fixture.materials().organizationReceipt().path("sourceKey").asText())
        .isEqualTo(expectedSourceKey);
    fixture.materials().requireExactOriginalEntries(fixture.corpus());
  }

  private static void assertManifestCountsAndIntegrity(
      ObjectNode original, ObjectNode reordered) {
    for (String field :
        List.of(
            "taskCount",
            "dependencyEdgeCount",
            "computationReuseCount",
            "gapCount",
            "integritySha256")) {
      assertThat(reordered.path(field))
          .as("preserved manifest field: %s", field)
          .isEqualTo(original.path(field));
    }
  }

  private static List<String> p10SuccessPairRefs(
      OntologyUseTaskPlannerTest.Fixture fixture, UseTaskManifest manifest) {
    Map<String, Map<String, Integer>> rootRoleCounts = new LinkedHashMap<>();
    for (UseTaskManifest.Task task : manifest.tasks()) {
      if (task.kind() != OntologyUseKind.LOCAL || task.entryIds().size() != 1) continue;
      String entryId = task.entryIds().get(0);
      String role = task.recipe().path("rootRole").asText();
      rootRoleCounts
          .computeIfAbsent(entryId, ignored -> new LinkedHashMap<>())
          .merge(role, 1, Integer::sum);
    }

    List<OntologyTaskManifest.PairTask> selected =
        fixture.oldPlan().pairs().stream()
            .filter(
                pair ->
                    uniqueBackendEntry(rootRoleCounts, pair.leftEntryId())
                        && uniqueBackendEntry(rootRoleCounts, pair.rightEntryId()))
            .toList();
    if (selected.size() != 1
        || !"entry-peer".equals(selected.get(0).leftEntryId())
        || !"entry-third".equals(selected.get(0).rightEntryId())) {
      throw new AssertionError(
          "P10 finite success selection must resolve the existing entry-peer/entry-third "
              + "unique-backend parent from the actual manifest root-role counts: "
              + selected.stream()
                  .map(value -> value.leftEntryId() + "/" + value.rightEntryId())
                  .toList());
    }
    return selected.stream().map(OntologyTaskManifest.PairTask::taskRef).toList();
  }

  private static boolean uniqueBackendEntry(
      Map<String, Map<String, Integer>> rootRoleCounts, String entryId) {
    Map<String, Integer> counts = rootRoleCounts.getOrDefault(entryId, Map.of());
    return counts.getOrDefault("BACKEND_OPERATION", 0) == 1
        && counts.getOrDefault("PAGE_OPERATION", 0) == 0;
  }

  static ModelJobExecutionConfiguration config(
      Path journal,
      StructuredModelProvider provider,
      AnalysisRunId run,
      OntologyProfile profile) {
    ModelJobProviderBinding binding =
        new ModelJobProviderBinding(
            BINDING_KEY,
            QUOTA_SCOPE,
            1,
            List.of(provider),
            RUNTIME,
            null,
            actualIdentity());
    Map<String, List<String>> routing =
        Map.of(
            "activity", List.of(BINDING_KEY),
            "processGroup", List.of(BINDING_KEY),
            "repositorySummary", List.of(BINDING_KEY),
            "report", List.of(BINDING_KEY),
            "ontologySingleEntry", List.of(BINDING_KEY),
            "ontologyEntryPair", List.of(BINDING_KEY));
    return new ModelJobExecutionConfiguration(
        1,
        Map.of(BINDING_KEY, binding),
        routing,
        journal,
        run,
        null,
        org.sourceanalysis.app.analysis.interpretation.activity.ActivityRetryProfile.defaults(),
        null,
        profile);
  }

  static ObjectNode actualIdentity() {
    ObjectNode runtime =
        JSON.createObjectNode()
            .put("upstreamProvider", SOURCE_PROVIDER)
            .put("model", RUNTIME.model())
            .put("reasoningEffort", RUNTIME.reasoningEffort())
            .put("sandbox", RUNTIME.sandbox());
    ObjectNode identity =
        JSON.createObjectNode()
            .put("providerBindingKey", BINDING_KEY)
            .put("quotaScope", QUOTA_SCOPE);
    identity.set("runtimeIdentity", runtime);
    identity.put("launcherSha256", sha256("p09-fixture-launcher"));
    identity.putNull("serviceTier");
    return identity;
  }

  private static AnalysisRunId run(String value) {
    return AnalysisRunId.parse("analysis-run:" + sha256(value));
  }

  private static String sha256(String value) {
    try {
      return java.util.HexFormat.of()
          .formatHex(
              MessageDigest.getInstance("SHA-256")
                  .digest(value.getBytes(StandardCharsets.UTF_8)));
    } catch (Exception failure) {
      throw new AssertionError(failure);
    }
  }

  private static ArtifactControls distinctOntologyControls(ArtifactControls source) {
    return new ArtifactControls(
        new Sha256Digest("d".repeat(64)),
        source.profileSha256(),
        new Sha256Digest("e".repeat(64)),
        new Sha256Digest("f".repeat(64)),
        source.artifactPolicyRegistryRef());
  }

  private static ObjectNode jsonPayload(ReopenedModulePublication publication, String fileName) {
    return (ObjectNode)
        CODEC.parseCanonical(
            publication.payloads().stream()
                .filter(value -> value.descriptor().fileName().equals(fileName))
                .findFirst()
                .orElseThrow()
                .canonicalUtf8());
  }

  private static Set<String> fieldNames(ObjectNode value) {
    Set<String> fields = new java.util.LinkedHashSet<>();
    value.fieldNames().forEachRemaining(fields::add);
    return fields;
  }

  private static ArrayNode stringArray(List<String> values) {
    ArrayNode array = JSON.createArrayNode();
    values.forEach(array::add);
    return array;
  }

  private static String canonicalSha256(JsonNode value) {
    return OntologyPublicationSupport.sha256Hex(CODEC.encodeCanonical(value).copyToByteArray());
  }

  private static List<ObjectNode> jsonlPayload(
      ReopenedModulePublication publication, String fileName) {
    String text =
        new String(
            publication.payloads().stream()
                .filter(value -> value.descriptor().fileName().equals(fileName))
                .findFirst()
                .orElseThrow()
                .canonicalUtf8()
                .copyToByteArray(),
            StandardCharsets.UTF_8);
    return jsonlContent(text);
  }

  private static List<ObjectNode> jsonlContent(String text) {
    List<ObjectNode> rows = new ArrayList<>();
    for (String line : text.split("\\n")) {
      if (!line.isBlank()) {
        rows.add(
            (ObjectNode)
                CODEC.parseCanonical(
                    ImmutableBytes.copyOf(line.getBytes(StandardCharsets.UTF_8))));
      }
    }
    return rows;
  }

  private static void reverse(ArrayNode values) {
    List<JsonNode> copy = new ArrayList<>();
    values.forEach(value -> copy.add(value.deepCopy()));
    values.removeAll();
    for (int index = copy.size() - 1; index >= 0; index--) values.add(copy.get(index));
  }

  private static String rawText(ReopenedModulePublication publication) {
    StringBuilder result = new StringBuilder();
    publication
        .payloads()
        .forEach(
            value ->
                result.append(
                    new String(value.canonicalUtf8().copyToByteArray(), StandardCharsets.UTF_8)));
    return result.toString();
  }

  static final class ActualProvider implements StructuredModelProvider {
    private final OntologyUseTaskPlannerTest.Fixture fixture;
    private final UseTaskManifest manifest;
    private final String failedTaskRef;
    private final ResponseAdjustment adjustment;

    ActualProvider(
        OntologyUseTaskPlannerTest.Fixture fixture,
        UseTaskManifest manifest,
        String failedTaskRef) {
      this(fixture, manifest, failedTaskRef, null);
    }

    ActualProvider(
        OntologyUseTaskPlannerTest.Fixture fixture,
        UseTaskManifest manifest,
        String failedTaskRef,
        ResponseAdjustment adjustment) {
      this.fixture = fixture;
      this.manifest = manifest;
      this.failedTaskRef = failedTaskRef;
      this.adjustment = adjustment;
    }

    @Override
    public StructuredModelResponse generate(StructuredModelRequest request) {
      return generate(request, ignored -> {});
    }

    @Override
    public StructuredModelResponse generate(
        StructuredModelRequest request, Consumer<StructuredModelRawCapture> rawObserver) {
      if (request.taskId().equals(failedTaskRef)) {
        throw new StructuredModelProviderFailure("P09_FIXTURE_PROVIDER_FAILED", true, true);
      }
      UseTaskManifest.Task task = manifest.task(request.taskId());
      PreparedUse preparedUse =
          new PreparedUse(
              task,
              (ObjectNode) CODEC.parseCanonical(request.untrustedInputJson()),
              fixture.materials().sourceMap(),
              fixture.materials().organizationReceipt());
      PreparedOntologyUseRequest prepared =
          new PreparedOntologyUseRequest(
              preparedUse,
              request,
              "a".repeat(64),
              CODEC.parseCanonical(request.outputJsonSchema()),
              JSON.createObjectNode(),
              actualIdentity());
      ObjectNode value = OntologyUseP06Fixture.validResponse(prepared);
      if (adjustment != null) {
        adjustment.apply(value, prepared);
      }
      ImmutableBytes response = CODEC.encodeCanonical(value);
      rawObserver.accept(StructuredModelRawCapture.fromActual(response));
      return new StructuredModelResponse(response, RUNTIME);
    }
  }

  @FunctionalInterface
  interface ResponseAdjustment {
    void apply(ObjectNode response, PreparedOntologyUseRequest prepared);
  }

  record Scenario(
      OntologyUseTaskPlannerTest.Fixture fixture,
      UseTaskManifest manifest,
      OntologyUseRoundResultSet localResults,
      OntologyUseRoundResultSet pairResults,
      Map<String, PreparedOntologyUseRequest> preparedByTask,
      OntologyUseSelection checkpointSelection,
      OntologyUseSelection catalogSelection) {}

  record StoredScenario(
      Path storeRoot,
      ArtifactControls controls,
      OntologyP09StorageFixture.Step05 step05,
      Scenario scenario,
      ModulePublicationReference checkpoint,
      OntologyUseSelection checkpointSelection) {
    String successfulLocalTaskRef() {
      return scenario.localResults().outcomes().stream()
          .filter(value -> value.status() == OntologyUseJobOutcome.Status.SUCCEEDED)
          .map(OntologyUseJobOutcome::taskRef)
          .findFirst()
          .orElseThrow();
    }
  }

  record P09ReviewedSource(
      String sourceKey,
      String bodyRef,
      String text,
      String path,
      String sha256,
      String quote,
      ObjectNode sourceMap,
      ObjectNode actualInput) {}
}
