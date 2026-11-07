package org.sourceanalysis.app.analysis.interpretation.ontology;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.sourceanalysis.app.analysis.material.publish.EntryEvidenceContract;
import org.sourceanalysis.app.analysis.knowledge.OntologyCatalogPublisher;
import org.sourceanalysis.app.analysis.knowledge.OntologyCheckpointReader;
import org.sourceanalysis.app.analysis.knowledge.OntologyPublication;
import org.sourceanalysis.app.analysis.knowledge.OntologyRefinementInput;
import org.sourceanalysis.app.analysis.knowledge.OntologyRefinementOverlay;
import org.sourceanalysis.app.analysis.knowledge.OntologyScopedCatalogCheckpoint;
import org.sourceanalysis.app.artifact.AnalysisRunId;
import org.sourceanalysis.app.artifact.ArtifactPolicyKey;
import org.sourceanalysis.app.artifact.ArtifactControls;
import org.sourceanalysis.app.artifact.ArtifactReference;
import org.sourceanalysis.app.artifact.CanonicalArtifactPolicy;
import org.sourceanalysis.app.artifact.CanonicalArtifactPolicyRegistry;
import org.sourceanalysis.app.artifact.CanonicalJsonCodec;
import org.sourceanalysis.app.artifact.CanonicalModuleArtifactStore;
import org.sourceanalysis.app.artifact.InstalledModulePublication;
import org.sourceanalysis.app.artifact.ModuleInstallRequest;
import org.sourceanalysis.app.artifact.ModulePublicationReference;
import org.sourceanalysis.app.artifact.OntologyP09StorageFixture;
import org.sourceanalysis.app.artifact.ReopenedModulePublication;
import org.sourceanalysis.app.artifact.RunStoreBootstrap;
import org.sourceanalysis.app.artifact.RunStoreHandle;
import org.sourceanalysis.app.artifact.VerifiedCanonicalPayload;
import org.sourceanalysis.app.runtime.AnalysisExecutionIntent;
import org.sourceanalysis.app.runtime.AnalysisRunLifecycleState;
import org.sourceanalysis.app.runtime.AnalysisRunReference;
import org.sourceanalysis.app.runtime.AnalysisRunRequest;
import org.sourceanalysis.app.runtime.AnalysisRunOutput;
import org.sourceanalysis.app.runtime.AnalysisStepExecutionRequest;
import org.sourceanalysis.app.runtime.ArtifactView;
import org.sourceanalysis.app.runtime.BusinessOutputArtifactKey;
import org.sourceanalysis.app.runtime.OntologyArtifactReader;
import org.sourceanalysis.app.runtime.OntologyRefinementExecutionContext;
import org.sourceanalysis.app.runtime.OntologyRunInputs;
import org.sourceanalysis.app.runtime.OntologyRunOutput;
import org.sourceanalysis.app.runtime.LocalRepositoryAnalysisAgent;
import org.sourceanalysis.app.runtime.PersistedOntologyRunExecutor;
import org.sourceanalysis.app.runtime.RepositoryAnalysisRunCoordinator;

/** Direct RED coverage for carrying verified LOCAL prerequisites into an R refinement. */
class OntologyScopedRefinementPriorBridgeTest {
  private static final CanonicalJsonCodec CODEC = new CanonicalJsonCodec();

  @TempDir Path temporaryDirectory;

  @Test
  void scopedReferenceExecutorCountsOnlyVerifiedReaderAndPublisherReopens() throws Exception {
    Path root = temporaryDirectory.resolve("real-reference-v4-executor-reopen-count");
    Path storeRoot = root.resolve("store");
    Path journal = root.resolve("journal");
    Files.createDirectories(storeRoot);
    Files.createDirectories(journal);

    CanonicalArtifactPolicyRegistry basePolicies =
        OntologyP09StorageFixture.policiesWithScopedStep06AndStep07V4();
    ArtifactControls baseControls = OntologyP09StorageFixture.controls(basePolicies);
    CanonicalArtifactPolicyRegistry outputPolicies =
        OntologyP09StorageFixture.policiesWithScopedStep07V4AndRefinementV5();
    ArtifactControls outputControls = OntologyP09StorageFixture.controls(outputPolicies);

    try (RunStoreHandle handle = RunStoreBootstrap.openForTest(storeRoot)) {
      CanonicalModuleArtifactStore baseModules =
          OntologyP09StorageFixture.moduleStore(handle, basePolicies);
      var baseSteps = OntologyP09StorageFixture.stepStore(handle, basePolicies);
      CanonicalModuleArtifactStore outputModules =
          OntologyP09StorageFixture.moduleStore(handle, outputPolicies);
      OntologyScopedReferencePersistenceTest.ScopedCase scoped =
          OntologyScopedReferencePersistenceTest.prepareActualSourceSelectionLocalStage(
              root, journal, baseModules, baseSteps, baseControls, basePolicies);
      OntologyP09StorageFixture.Step05 step05 = scoped.step05();
      OntologyProfile profile = OntologyUseTaskPlannerTest.profile();
      List<OntologyRunInputs.PrerequisiteRun> prerequisiteRuns =
          List.of(OntologyScopedReferencePersistenceTest.prerequisiteRun(scoped));
      OntologyUseKind readingKind = OntologyUseKind.REFERENCE;
      OntologyRunInputs runInputs =
          new OntologyRunInputs(
              OntologyRunInputs.Operation.CATALOG,
              new OntologyMaterialInput(
                  step05.stepReference(),
                  step05.stepReference().address().runId(),
                  step05.sourceBasis(),
                  baseControls,
                  EntryEvidenceContract.ENTRY_SCHEMA),
              null,
              null,
              profile,
              scoped.manifest().oldManifestFingerprint(),
              Set.copyOf(scoped.finalTaskRefs()),
              null,
              OntologyT09T11Fixture.modelConfigurationRef(),
              new OntologyRunInputs.ScopedSelection(
                  "FRONTEND_REGISTERED",
                  sha256(CODEC.encodeCanonical(scoped.selection().receipt()).copyToByteArray()),
                  readingKind,
                  prerequisiteRuns));

      var baseRun =
          RunStoreBootstrap.queueAnalysisRun(
              handle, AnalysisRunRequest.ontology(runInputs, step05.sourceBasis()));
      Map<String, PreparedOntologyUseRequest> preparedReferences =
          OntologyScopedReferencePersistenceTest.prepareReferences(
              scoped, profile, prerequisiteRuns);
      Map<String, OntologyUsePrerequisites> prerequisitesByTask = new LinkedHashMap<>();
      for (String taskRef : preparedReferences.keySet()) {
        prerequisitesByTask.put(
            taskRef,
            OntologyScopedReferencePersistenceTest.prerequisitesFor(scoped, taskRef));
      }
      OntologyUseRoundResultSet referenceResults =
          new OntologyTaskExecutor(
                  OntologyUsePersistenceP09Test.config(
                      Files.createDirectories(journal.resolve("executor-reference-v4")),
                      new OntologyScopedReferencePersistenceTest.ReferenceProvider(
                          preparedReferences),
                      run("executor-reference-v4"),
                      profile))
              .executeUses(new ArrayList<>(preparedReferences.values()), "ontologyEntryPair");
      ModulePublicationReference referenceCheckpoint =
          new OntologyCatalogPublisher(baseModules, baseSteps, baseModules, baseControls)
              .publishScopedCatalog(
                  baseRun.runId(),
                  baseControls,
                  step05.stepReference(),
                  step05.sourceBasis(),
                  scoped.manifest(),
                  scoped.scenario().fixture().corpus(),
                  scoped.scenario().fixture().materials(),
                  referenceResults,
                  scoped.selection(),
                  List.of(),
                  scoped.finalTaskRefs(),
                  readingKind,
                  profile,
                  preparedReferences,
                  prerequisitesByTask,
                  prerequisiteRuns)
              .checkpoint();
      OntologyScopedCatalogCheckpoint verified =
          new OntologyCheckpointReader(baseModules, baseSteps)
              .reopenScopedCatalog(referenceCheckpoint, step05.sourceBasis());
      assertThat(verified.verifiedPrerequisites()).hasSize(1);
      assertThat(verified.publishedOutcomes()).isNotEmpty();

      AnalysisRunOutput baseOutput =
          AnalysisRunOutput.ontology(
              new OntologyRunOutput(
                  OntologyRunOutput.Kind.ONTOLOGY_SCOPED_CATALOG,
                  null,
                  referenceCheckpoint,
                  step05.stepReference(),
                  step05.sourceBasis(),
                  verified.manifest().oldManifestFingerprint(),
                  true,
                  true,
                  true,
                  "CANDIDATE_UNREVIEWED"));
      RunStoreBootstrap.transitionAnalysisRun(
          handle, baseRun.runId(), AnalysisRunLifecycleState.QUEUED, AnalysisRunLifecycleState.RUNNING);
      RunStoreBootstrap.recordAnalysisRunOutput(handle, baseRun.runId(), baseOutput);
      RunStoreBootstrap.transitionAnalysisRun(
          handle, baseRun.runId(), AnalysisRunLifecycleState.RUNNING, AnalysisRunLifecycleState.FINISHED);

      OntologyRefinementInput.Scope scope =
          new OntologyRefinementInput.Scope(
              "executor-reference-v4-scope", verified.verifiedScopedSelection().finalTaskRefs());
      OntologyRefinementInput.Budget budget =
          new OntologyRefinementInput.Budget("executor-reference-v4-zero-reading", 1, 1, 0);
      OntologyRefinementInput input =
          OntologyRefinementInput.readScopedCatalog(verified, scope, budget);
      ObjectNode inputWire = input.toJson();
      List<String> priorTaskRefs =
          verified.verifiedPrerequisites().stream()
              .flatMap(prior -> prior.publishedOutcomes().stream())
              .map(OntologyUsePublishedOutcome::taskRef)
              .toList();
      assertThat(inputWire.path("baseCheckpoint").path("priorTaskRefs").isArray()).isTrue();
      assertThat(inputWire.path("baseCheckpoint").path("priorTaskRefs"))
          .isEqualTo(stringArray(priorTaskRefs));
      assertThat(inputWire.path("publishedStage").path("outcomes"))
          .hasSize(verified.publishedOutcomes().size());
      assertThat(input.records())
          .hasSize(priorTaskRefs.size() + verified.publishedOutcomes().size());

      var refinementRun =
          RunStoreBootstrap.queueAnalysisRun(
              handle, AnalysisRunRequest.ontology(runInputs, step05.sourceBasis()));
      AtomicInteger countedReferenceReopens = new AtomicInteger();
      CanonicalModuleArtifactStore countedBaseModules =
          new CanonicalModuleArtifactStore() {
            @Override
            public InstalledModulePublication install(ModuleInstallRequest request) {
              return baseModules.install(request);
            }

            @Override
            public CanonicalArtifactPolicy resolveArtifactPolicy(ArtifactPolicyKey key) {
              return baseModules.resolveArtifactPolicy(key);
            }

            @Override
            public ReopenedModulePublication reopen(ModulePublicationReference reference) {
              if (referenceCheckpoint.equals(reference)) countedReferenceReopens.incrementAndGet();
              return baseModules.reopen(reference);
            }
          };
      OntologyRefinementExecutionContext context =
          new OntologyRefinementExecutionContext(input, List.of(), null, countedBaseModules);
      PersistedOntologyRunExecutor executor =
          new PersistedOntologyRunExecutor(
              handle,
              ignored -> {
                throw new AssertionError("scoped refinement must not load the source corpus");
              },
              outputModules,
              baseSteps,
              ignored -> {
                throw new AssertionError("zero-reading refinement must not create model config");
              },
              outputControls,
              null,
              context);
      AnalysisRunReference finished =
          new LocalRepositoryAnalysisAgent(
                  handle, RepositoryAnalysisRunCoordinator.configured(executor::execute))
              .executeStep(
                  new AnalysisStepExecutionRequest(
                      refinementRun.runId(),
                      AnalysisExecutionIntent.CONSOLIDATE_SCOPED_ONTOLOGY,
                      null,
                      null));

      assertThat(finished.lifecycleState()).isEqualTo(AnalysisRunLifecycleState.FINISHED);
      assertThat(countedReferenceReopens)
          .as(
              "M6 interval: independent Executor strict reader=1 plus independent Publisher strict "
                  + "reader=1; expected-input reconstruction and receipt-only reopen are removed")
          .hasValue(2);
      AnalysisRunOutput refinementOutput =
          RunStoreBootstrap.reopenAnalysisRunOutput(handle, refinementRun.runId()).orElseThrow();
      assertThat(refinementOutput.ontologyOutput().catalogCheckpoint()).isNotNull();
      assertThat(refinementOutput.ontologyOutput().executionComplete()).isTrue();
      assertThat(refinementOutput.ontologyOutput().contractComplete()).isTrue();
    }
  }

  @Test
  void realReferenceV4PreservesVerifiedLocalPriorThroughZeroReadingV5() throws Exception {
    Path root = temporaryDirectory.resolve("real-reference-v4-prior-bridge");
    Path storeRoot = root.resolve("store");
    Path journal = root.resolve("journal");
    Files.createDirectories(storeRoot);
    Files.createDirectories(journal);

    CanonicalArtifactPolicyRegistry basePolicies =
        OntologyP09StorageFixture.policiesWithScopedStep06AndStep07V4();
    ArtifactControls baseControls = OntologyP09StorageFixture.controls(basePolicies);
    CanonicalArtifactPolicyRegistry outputPolicies =
        OntologyP09StorageFixture.policiesWithScopedStep07V4AndRefinementV5();
    ArtifactControls outputControls = OntologyP09StorageFixture.controls(outputPolicies);

    OntologyP09StorageFixture.Step05 step05;
    OntologyScopedReferencePersistenceTest.ScopedCase scoped;
    ModulePublicationReference realRCheckpoint;
    OntologyPublication refinedPublication;
    ObjectNode expectedEffectiveWire;

    try (RunStoreHandle handle = RunStoreBootstrap.openForTest(storeRoot)) {
      CanonicalModuleArtifactStore baseModules =
          OntologyP09StorageFixture.moduleStore(handle, basePolicies);
      var baseSteps = OntologyP09StorageFixture.stepStore(handle, basePolicies);
      CanonicalModuleArtifactStore outputModules =
          OntologyP09StorageFixture.moduleStore(handle, outputPolicies);

      scoped =
          OntologyScopedReferencePersistenceTest.prepareActualSourceSelectionLocalStage(
              root, journal, baseModules, baseSteps, baseControls, basePolicies);
      step05 = scoped.step05();
      OntologyProfile profile = OntologyUseTaskPlannerTest.profile();
      List<OntologyRunInputs.PrerequisiteRun> prerequisiteRuns =
          List.of(OntologyScopedReferencePersistenceTest.prerequisiteRun(scoped));
      Map<String, PreparedOntologyUseRequest> preparedReferences =
          OntologyScopedReferencePersistenceTest.prepareReferences(
              scoped, profile, prerequisiteRuns);
      Map<String, OntologyUsePrerequisites> prerequisitesByTask = new LinkedHashMap<>();
      for (String taskRef : preparedReferences.keySet()) {
        prerequisitesByTask.put(
            taskRef,
            OntologyScopedReferencePersistenceTest.prerequisitesFor(scoped, taskRef));
      }

      Path referenceJournal = Files.createDirectories(journal.resolve("reference-v4"));
      OntologyUseRoundResultSet referenceResults =
          new OntologyTaskExecutor(
                  OntologyUsePersistenceP09Test.config(
                      referenceJournal,
                      new OntologyScopedReferencePersistenceTest.ReferenceProvider(
                          preparedReferences),
                      run("real-reference-v4"),
                      profile))
              .executeUses(new ArrayList<>(preparedReferences.values()), "ontologyEntryPair");
      assertThat(referenceResults.executionComplete()).isTrue();
      assertThat(referenceResults.outcomes())
          .extracting(OntologyUseJobOutcome::taskRef)
          .containsExactlyElementsOf(scoped.referenceTaskRefs());
      assertThat(referenceResults.outcomes())
          .allSatisfy(
              outcome -> {
                assertThat(outcome.kind()).isEqualTo(OntologyUseKind.REFERENCE);
                assertThat(outcome.status()).isEqualTo(OntologyUseJobOutcome.Status.SUCCEEDED);
              });

      realRCheckpoint =
          new OntologyCatalogPublisher(baseModules, baseSteps, baseModules, baseControls)
              .publishScopedCatalog(
                  run("real-reference-v4-catalog"),
                  baseControls,
                  step05.stepReference(),
                  step05.sourceBasis(),
                  scoped.manifest(),
                  scoped.scenario().fixture().corpus(),
                  scoped.scenario().fixture().materials(),
                  referenceResults,
                  scoped.selection(),
                  List.of(),
                  scoped.finalTaskRefs(),
                  OntologyUseKind.REFERENCE,
                  profile,
                  preparedReferences,
                  prerequisitesByTask,
                  prerequisiteRuns)
              .checkpoint();

      OntologyScopedCatalogCheckpoint reopenedR =
          new OntologyCheckpointReader(baseModules, baseSteps)
              .reopenScopedCatalog(realRCheckpoint, step05.sourceBasis());
      assertThat(reopenedR.sourceBasis()).isEqualTo(step05.sourceBasis());
      assertThat(reopenedR.verifiedScopedSelection().finalTaskRefs())
          .containsExactlyElementsOf(scoped.finalTaskRefs());
      assertThat(reopenedR.verifiedScopedSelection().stageTaskRefs())
          .containsExactlyElementsOf(scoped.referenceTaskRefs());
      assertThat(reopenedR.verifiedScopedSelection().readingKind())
          .isEqualTo(OntologyUseKind.REFERENCE);
      assertThat(reopenedR.publishedOutcomes())
          .extracting(OntologyUsePublishedOutcome::taskRef)
          .containsExactlyElementsOf(scoped.referenceTaskRefs());
      assertThat(reopenedR.publishedOutcomes())
          .allSatisfy(
              outcome -> {
                assertThat(outcome.kind()).isEqualTo(OntologyUseKind.REFERENCE);
                assertThat(outcome.status()).isEqualTo(OntologyUseJobOutcome.Status.SUCCEEDED);
              });
      assertThat(reopenedR.prerequisiteRuns()).containsExactlyElementsOf(prerequisiteRuns);
      assertThat(reopenedR.verifiedPrerequisites()).hasSize(1);
      assertThat(reopenedR.verifiedPrerequisites().get(0).reference())
          .isEqualTo(prerequisiteRuns.get(0));
      assertThat(reopenedR.verifiedPrerequisites().get(0).publishedOutcomes())
          .isNotEmpty()
          .allSatisfy(
              outcome -> assertThat(outcome.kind()).isEqualTo(OntologyUseKind.LOCAL));
      assertThat(
              reopenedR.verifiedPrerequisites().get(0).publishedOutcomes().stream()
                  .map(OntologyUsePublishedOutcome::taskRef)
                  .toList())
          .containsExactlyElementsOf(scoped.localTaskRefs());
      assertThat(reopenedR.prerequisiteRuns().get(0).sourceKey())
          .isEqualTo(scoped.manifest().sourceKey());
      assertThat(reopenedR.prerequisiteRuns().get(0).useManifestSha256())
          .isEqualTo(scoped.manifest().canonicalSha256());

      OntologyRefinementInput.Scope refinementScope =
          new OntologyRefinementInput.Scope(
              "real-reference-v4-refinement-scope",
              reopenedR.verifiedScopedSelection().finalTaskRefs());
      OntologyRefinementInput.Budget smallBudget =
          new OntologyRefinementInput.Budget("real-reference-v4-zero-reading", 1, 1, 0);

      // Direct typed call: the current implementation rejects the real R profile here.
      OntologyRefinementInput input =
          new OntologyArtifactReader(baseModules, baseSteps)
              .openScopedRefinementBase(
                  realRCheckpoint, step05.sourceBasis(), refinementScope, smallBudget);
      ObjectNode inputWire = input.toJson();
      assertThat(inputWire.path("schemaVersion").asText())
          .isEqualTo(OntologyRefinementInput.VERSION_V2);
      ObjectNode baseCheckpoint = (ObjectNode) inputWire.path("baseCheckpoint");
      assertThat(baseCheckpoint.path("schemaVersion").asText())
          .isEqualTo("ontology-refinement-scoped-base-v2");
      assertThat(baseCheckpoint.path("stageProfile").asText()).isEqualTo("REFERENCE");
      assertThat(baseCheckpoint.path("readingKind").asText()).isEqualTo("REFERENCE");

      List<String> priorTaskRefs =
          reopenedR.verifiedPrerequisites().stream()
              .flatMap(prior -> prior.publishedOutcomes().stream())
              .map(OntologyUsePublishedOutcome::taskRef)
              .toList();
      assertThat(priorTaskRefs).isNotEmpty().doesNotHaveDuplicates();
      assertThat(baseCheckpoint.path("priorTaskRefs"))
          .isEqualTo(stringArray(priorTaskRefs));

      ObjectNode publishedStage = (ObjectNode) inputWire.path("publishedStage");
      assertThat(publishedStage.path("finalTaskRefs"))
          .isEqualTo(stringArray(scoped.finalTaskRefs()));
      assertThat(publishedStage.path("stageTaskRefs"))
          .isEqualTo(stringArray(scoped.referenceTaskRefs()));
      assertThat(publishedStage.path("outcomes"))
          .extracting(value -> value.path("taskRef").asText())
          .containsExactlyElementsOf(scoped.referenceTaskRefs());
      assertThat(publishedStage.path("outcomes"))
          .allSatisfy(
              value -> assertThat(value.path("kind").asText()).isEqualTo("REFERENCE"));

      List<String> canonicalTaskRefs =
          input.records().stream().map(record -> record.path("taskRef").asText()).toList();
      List<String> expectedCanonicalTaskRefs = new ArrayList<>(priorTaskRefs);
      expectedCanonicalTaskRefs.addAll(scoped.referenceTaskRefs());
      assertThat(canonicalTaskRefs)
          .containsExactlyInAnyOrderElementsOf(expectedCanonicalTaskRefs)
          .doesNotHaveDuplicates();
      for (String priorTaskRef : priorTaskRefs) {
        ObjectNode priorRecord = recordFor(inputWire, priorTaskRef);
        assertThat(priorRecord.path("kind").asText()).isEqualTo("LOCAL");
        assertThat(priorRecord.path("sourceKind").asText())
            .isEqualTo("CANONICAL_PUBLICATION");
        assertThat(priorRecord.path("payload").isObject()).isTrue();
        assertThat(priorRecord.path("sourceMapRefs").isArray()).isTrue();
        assertThat(priorRecord.path("sourceMapRefs")).isNotEmpty();
        assertThat(sourceMapFor(inputWire, priorRecord.path("sourceMapRefs").path(0).asText()))
            .isNotNull();
      }
      for (String referenceTaskRef : scoped.referenceTaskRefs()) {
        assertThat(recordFor(inputWire, referenceTaskRef).path("kind").asText())
            .isEqualTo("REFERENCE");
      }

      OntologyRefinementInput.EffectiveCatalog effectiveCatalog =
          OntologyRefinementOverlay.apply(input, List.of());
      expectedEffectiveWire = effectiveCatalog.toJson();
      assertThat(expectedEffectiveWire.path("rawArtifacts")).isEmpty();
      for (String priorTaskRef : priorTaskRefs) {
        ObjectNode disposition = dispositionFor(expectedEffectiveWire, priorTaskRef);
        assertThat(disposition.path("answerState").asText()).isEqualTo("NOT_IN_STAGE");
        ObjectNode candidate = candidateFor(expectedEffectiveWire, priorTaskRef);
        assertThat(candidate.path("record").path("payload"))
            .isEqualTo(recordFor(inputWire, priorTaskRef).path("payload"));
        assertThat(candidate.path("record").path("sourceMapRefs"))
            .isEqualTo(recordFor(inputWire, priorTaskRef).path("sourceMapRefs"));
        assertThat(disposition.path("candidates"))
            .anySatisfy(
                value -> {
                  assertThat(value.path("sourceKind").asText())
                      .isEqualTo("CANONICAL_PUBLICATION");
                  assertThat(value.path("sourceMaps")).isNotEmpty();
                });
      }
      for (String referenceTaskRef : scoped.referenceTaskRefs()) {
        ObjectNode disposition = dispositionFor(expectedEffectiveWire, referenceTaskRef);
        assertThat(disposition.path("answerState").asText()).isNotEqualTo("NOT_IN_STAGE");
        assertThat(disposition.path("candidates"))
            .allSatisfy(
                value -> assertThat(value.path("kind").asText()).isEqualTo("REFERENCE"));
      }

      AtomicInteger inputRootCopies = new AtomicInteger();
      AtomicInteger effectiveRootCopies = new AtomicInteger();
      OntologyRefinementInput measuredInput =
          OntologyRefinementInput.reopen(countingRoot(input.toJson(), inputRootCopies));
      OntologyRefinementInput.EffectiveCatalog measuredEffective =
          new OntologyRefinementInput.EffectiveCatalog(
              countingRoot(effectiveCatalog.toJson(), effectiveRootCopies));
      inputRootCopies.set(0);
      effectiveRootCopies.set(0);

      refinedPublication =
          new OntologyCatalogPublisher(baseModules, baseSteps, outputModules, outputControls)
              .publishScopedRefined(
                  run("real-reference-v4-zero-reading-v5"),
                  outputControls,
                  measuredInput,
                  measuredEffective);
      // This input budget reaches two only after M2's one-snapshot-per-Overlay-method change.
      assertThat(inputRootCopies.get())
          .as("publisher input snapshot plus M2 Overlay binding snapshot")
          .isEqualTo(2);
      assertThat(effectiveRootCopies.get())
          .as("publisher keeps bound, Overlay, canonical envelope and immutable result copies")
          .isEqualTo(8);
      ReopenedModulePublication savedV5 = outputModules.reopen(refinedPublication.checkpoint());
      assertThat(savedV5.receipt().moduleVersion()).isEqualTo("v5");
      assertThat(savedV5.payloads())
          .extracting(payload -> payload.descriptor().fileName())
          .containsExactlyInAnyOrder(
              OntologyCatalogPublisher.CATALOG_FILE,
              OntologyCatalogPublisher.REFINEMENT_FILE,
              OntologyCatalogPublisher.COVERAGE_FILE,
              OntologyCatalogPublisher.SOURCE_MAP_FILE,
              OntologyCatalogPublisher.ADMISSION_FILE);

      ObjectNode tamperedInputWire = input.toJson();
      ObjectNode tamperedPrior = recordFor(tamperedInputWire, priorTaskRefs.get(0));
      String originalInputFingerprint = tamperedPrior.path("inputFingerprint").asText("");
      String differentInputFingerprint = "0".repeat(64);
      if (differentInputFingerprint.equals(originalInputFingerprint)) {
        differentInputFingerprint = "1".repeat(64);
      }
      tamperedPrior.put("inputFingerprint", differentInputFingerprint);
      OntologyRefinementInput tamperedInput = OntologyRefinementInput.reopen(tamperedInputWire);
      OntologyRefinementInput.EffectiveCatalog tamperedCatalog =
          OntologyRefinementOverlay.apply(tamperedInput, List.of());
      assertThatThrownBy(
              () ->
                  new OntologyCatalogPublisher(baseModules, baseSteps, outputModules, outputControls)
                      .publishScopedRefined(
                          run("real-reference-v4-fake-prior-v5"),
                          outputControls,
                          tamperedInput,
                          tamperedCatalog))
          .isInstanceOf(RuntimeException.class);
    }

    try (RunStoreHandle handle = RunStoreBootstrap.open(storeRoot)) {
      CanonicalModuleArtifactStore baseModules =
          OntologyP09StorageFixture.moduleStore(handle, basePolicies);
      var baseSteps = OntologyP09StorageFixture.stepStore(handle, basePolicies);
      CanonicalModuleArtifactStore outputModules =
          OntologyP09StorageFixture.moduleStore(handle, outputPolicies);
      OntologyRefinementInput.EffectiveCatalog freshCatalog =
          new OntologyArtifactReader(outputModules, baseSteps, baseModules)
              .reopenScopedRefined(refinedPublication.checkpoint());
      assertThat(CODEC.encodeCanonical(freshCatalog.toJson()).copyToByteArray())
          .isEqualTo(CODEC.encodeCanonical(expectedEffectiveWire).copyToByteArray());
      assertThat(freshCatalog.toJson().path("projectionData").path("taskDispositions"))
          .isEqualTo(expectedEffectiveWire.path("projectionData").path("taskDispositions"));
      assertThat(outputModules.reopen(refinedPublication.checkpoint()).payloads())
          .extracting(payload -> payload.descriptor().fileName())
          .containsExactlyInAnyOrder(
              OntologyCatalogPublisher.CATALOG_FILE,
              OntologyCatalogPublisher.REFINEMENT_FILE,
              OntologyCatalogPublisher.COVERAGE_FILE,
              OntologyCatalogPublisher.SOURCE_MAP_FILE,
              OntologyCatalogPublisher.ADMISSION_FILE);

      OntologyScopedCatalogCheckpoint reopenedR =
          new OntologyCheckpointReader(baseModules, baseSteps)
              .reopenScopedCatalog(realRCheckpoint, step05.sourceBasis());
      boolean executionComplete =
          reopenedR.publishedOutcomes().stream()
              .allMatch(
                  outcome -> outcome.status() != OntologyUseJobOutcome.Status.UNCERTAIN_STARTED);
      boolean contractComplete =
          reopenedR.publishedOutcomes().stream()
              .allMatch(OntologyUsePublishedOutcome::contractComplete);
      OntologyUseKind ownedKind = reopenedR.verifiedScopedSelection().readingKind();
      List<String> actualManifestRefs =
          reopenedR.manifest().tasks().stream()
              .filter(task -> task.kind() == ownedKind)
              .map(UseTaskManifest.Task::taskRef)
              .sorted()
              .toList();
      List<String> actualOutcomeRefs =
          reopenedR.publishedOutcomes().stream()
              .map(OntologyUsePublishedOutcome::taskRef)
              .sorted()
              .toList();
      boolean requiredScopeComplete =
          actualManifestRefs.equals(actualOutcomeRefs) && executionComplete && contractComplete;
      AnalysisRunId outputRunId = run("real-reference-v4-zero-reading-v5");
      AnalysisRunOutput output =
          AnalysisRunOutput.ontology(
              new OntologyRunOutput(
                  OntologyRunOutput.Kind.ONTOLOGY_SCOPED_CATALOG,
                  null,
                  refinedPublication.checkpoint(),
                  reopenedR.evidencePublication(),
                  step05.sourceBasis(),
                  reopenedR.manifest().oldManifestFingerprint(),
                  executionComplete,
                  contractComplete,
                  requiredScopeComplete,
                  contractComplete ? "CANDIDATE_UNREVIEWED" : "CONTRACT_INVALID"));
      ReopenedModulePublication savedV5 = outputModules.reopen(refinedPublication.checkpoint());
      VerifiedCanonicalPayload savedCatalog =
          savedV5.payloads().stream()
              .filter(
                  payload ->
                      OntologyCatalogPublisher.CATALOG_FILE.equals(payload.descriptor().fileName()))
              .findFirst()
              .orElseThrow();
      byte[] savedCatalogBytes = savedCatalog.canonicalUtf8().copyToByteArray();
      ArtifactView view =
          new OntologyArtifactReader(outputModules, baseSteps, baseModules)
              .read(
                  outputRunId,
                  output,
                  BusinessOutputArtifactKey.ONTOLOGY_CATALOG,
                  savedCatalogBytes.length + 1024);
      assertThat(view.businessOutputArtifactKey())
          .isEqualTo(BusinessOutputArtifactKey.ONTOLOGY_CATALOG);
      assertThat(view.immutableReference())
          .isEqualTo(
              new ArtifactReference(
                  savedCatalog.descriptor().artifactId(), savedCatalog.descriptor().sha256()));
      assertThat(view.contentUtf8())
          .isEqualTo(new String(savedCatalogBytes, StandardCharsets.UTF_8));
    }
  }

  private static ObjectNode recordFor(ObjectNode input, String taskRef) {
    for (JsonNode value : input.path("records")) {
      if (taskRef.equals(value.path("taskRef").asText())) {
        return (ObjectNode) value;
      }
    }
    throw new AssertionError("missing canonical record: " + taskRef);
  }

  private static ObjectNode sourceMapFor(ObjectNode input, String ref) {
    for (JsonNode value : input.path("sourceMaps")) {
      if (ref.equals(value.path("ref").asText())) {
        return (ObjectNode) value;
      }
    }
    return null;
  }

  private static ObjectNode candidateFor(ObjectNode catalog, String taskRef) {
    for (JsonNode value : catalog.path("projectionData").path("candidateRecords")) {
      if (taskRef.equals(value.path("identity").path("taskRef").asText())) {
        return (ObjectNode) value;
      }
    }
    throw new AssertionError("missing candidate record: " + taskRef);
  }

  private static CountingRootObjectNode countingRoot(
      ObjectNode source, AtomicInteger rootCopies) {
    CountingRootObjectNode result = new CountingRootObjectNode(rootCopies);
    source
        .fields()
        .forEachRemaining(entry -> result.set(entry.getKey(), entry.getValue().deepCopy()));
    return result;
  }

  /** Counts only root defensive copies; source-file reopen and nested JSON copies stay real. */
  private static final class CountingRootObjectNode extends ObjectNode {
    private final AtomicInteger rootCopies;

    private CountingRootObjectNode(AtomicInteger rootCopies) {
      super(JsonNodeFactory.instance);
      this.rootCopies = rootCopies;
    }

    @Override
    public CountingRootObjectNode deepCopy() {
      rootCopies.incrementAndGet();
      return countingRoot(this, rootCopies);
    }
  }

  private static ObjectNode dispositionFor(ObjectNode catalog, String taskRef) {
    for (JsonNode value : catalog.path("projectionData").path("taskDispositions")) {
      if (taskRef.equals(value.path("taskRef").asText())) {
        return (ObjectNode) value;
      }
    }
    throw new AssertionError("missing task disposition: " + taskRef);
  }

  private static ArrayNode stringArray(List<String> values) {
    ArrayNode result = JsonNodeFactory.instance.arrayNode();
    values.forEach(result::add);
    return result;
  }

  private static AnalysisRunId run(String value) {
    try {
      return AnalysisRunId.parse(
          "analysis-run:"
              + java.util.HexFormat.of()
                  .formatHex(
                      MessageDigest.getInstance("SHA-256")
                          .digest(value.getBytes(StandardCharsets.UTF_8))));
    } catch (Exception failure) {
      throw new AssertionError(failure);
    }
  }

  private static String sha256(byte[] bytes) {
    try {
      return java.util.HexFormat.of()
          .formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
    } catch (Exception failure) {
      throw new AssertionError(failure);
    }
  }
}
