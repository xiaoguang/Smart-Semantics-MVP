package org.sourceanalysis.app.runtime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.sourceanalysis.app.artifact.AnalysisStepKey;
import org.sourceanalysis.app.artifact.AnalysisStepModuleAddress;
import org.sourceanalysis.app.artifact.AnalysisStepArtifactRoot;
import org.sourceanalysis.app.artifact.AnalysisStepPublicationAddress;
import org.sourceanalysis.app.artifact.AnalysisStepPublicationReference;
import org.sourceanalysis.app.artifact.AnalysisStepReceiptId;
import org.sourceanalysis.app.artifact.ArtifactControls;
import org.sourceanalysis.app.artifact.ArtifactPolicyRegistryReference;
import org.sourceanalysis.app.artifact.ArtifactId;
import org.sourceanalysis.app.artifact.ArtifactReference;
import org.sourceanalysis.app.artifact.ModuleArtifactRoot;
import org.sourceanalysis.app.artifact.ModulePublicationReference;
import org.sourceanalysis.app.artifact.ModuleReceiptId;
import org.sourceanalysis.app.artifact.RunStoreBootstrap;
import org.sourceanalysis.app.artifact.RunStoreHandle;
import org.sourceanalysis.app.artifact.Sha256Digest;

/** Exercises the sole public Agent's guarded run state around an existing internal coordinator. */
class LocalRepositoryAnalysisAgentExecutionTest {

  @TempDir Path temporaryDirectory;

  @Test
  void executesActivityAndProcessIntentsThroughTheConfiguredCoordinator() throws Exception {
    try (RunStoreHandle store = openStore(temporaryDirectory.resolve("explicit-intent-store"))) {
      AnalysisRunReference materialRun = stoppedRun(store);
      AnalysisRunReference activityRun = RunStoreBootstrap.queueAnalysisRun(store, request());
      RepositoryAnalysisRunCoordinator activityCoordinator =
          RepositoryAnalysisRunCoordinator.configured(
              execution -> {
                assertThat(execution.intent())
                    .isEqualTo(AnalysisExecutionIntent.EXPLAIN_ACTIVITIES);
                assertThat(execution.exactMaterialId()).isNull();
                return new AnalysisRunOutput(
                    materialRun.runId(),
                    modulePublication(
                        materialRun.runId(), AnalysisStepKey.FLOW_INTERPRETATION, 10, 'a'),
                    modulePublication(
                        execution.runId(), AnalysisStepKey.FLOW_INTERPRETATION, 11, 'd'),
                    null,
                    null);
              });
      LocalRepositoryAnalysisAgent activityAgent =
          new LocalRepositoryAnalysisAgent(store, activityCoordinator);

      AnalysisRunReference activityFinished =
          activityAgent.executeStep(
              new AnalysisStepExecutionRequest(
                  activityRun.runId(), AnalysisExecutionIntent.EXPLAIN_ACTIVITIES, null, null));
      assertThat(activityFinished.lifecycleState()).isEqualTo(AnalysisRunLifecycleState.FINISHED);
      assertThat(
              activityAgent.inspect(activityRun.runId().value()).output().hasCompletedActivities())
          .isTrue();

      AnalysisRunReference processRun = RunStoreBootstrap.queueAnalysisRun(store, request());
      RepositoryAnalysisRunCoordinator processCoordinator =
          RepositoryAnalysisRunCoordinator.configured(
              execution -> {
                assertThat(execution.intent())
                    .isEqualTo(AnalysisExecutionIntent.DISCOVER_PROCESSES);
                assertThat(execution.upstreamRunId()).isEqualTo(activityRun.runId());
                return new AnalysisRunOutput(
                    materialRun.runId(),
                    modulePublication(
                        materialRun.runId(), AnalysisStepKey.FLOW_INTERPRETATION, 10, 'a'),
                    modulePublication(
                        activityRun.runId(), AnalysisStepKey.FLOW_INTERPRETATION, 11, 'd'),
                    processPublication(execution.runId(), '7'),
                    null);
              });
      LocalRepositoryAnalysisAgent processAgent =
          new LocalRepositoryAnalysisAgent(store, processCoordinator);

      AnalysisRunReference processFinished =
          processAgent.executeStep(
              new AnalysisStepExecutionRequest(
                  processRun.runId(),
                  AnalysisExecutionIntent.DISCOVER_PROCESSES,
                  activityRun.runId(),
                  null));
      assertThat(processFinished.lifecycleState()).isEqualTo(AnalysisRunLifecycleState.FINISHED);
      assertThat(processAgent.inspect(processRun.runId().value()).output().hasCompletedProcesses())
          .isTrue();
    }
  }

  @Test
  void inspectsAFinishedPreviewWithoutInventingAFormalOutput() throws Exception {
    try (RunStoreHandle store = openStore(temporaryDirectory.resolve("preview-inspection-store"))) {
      AnalysisRunReference queued = RunStoreBootstrap.queueAnalysisRun(store, request());
      RunStoreBootstrap.transitionAnalysisRun(
          store,
          queued.runId(),
          AnalysisRunLifecycleState.QUEUED,
          AnalysisRunLifecycleState.RUNNING);
      RunStoreBootstrap.transitionAnalysisRun(
          store,
          queued.runId(),
          AnalysisRunLifecycleState.RUNNING,
          AnalysisRunLifecycleState.FINISHED);
      LocalRepositoryAnalysisAgent agent = new LocalRepositoryAnalysisAgent(store);

      RunInspection inspection = agent.inspect(queued.runId().value());

      assertThat(inspection.analysisRun().lifecycleState())
          .isEqualTo(AnalysisRunLifecycleState.FINISHED);
      assertThat(inspection.output()).isNull();
    }
  }

  @Test
  void persistsFailedWhenTheConfiguredExecutionCannotProduceTheTechnicalPrefix() throws Exception {
    try (RunStoreHandle store = openStore(temporaryDirectory.resolve("failed-agent-run-store"))) {
      RepositoryAnalysisRunCoordinator coordinator =
          RepositoryAnalysisRunCoordinator.configured(
              ignored -> {
                throw new IllegalStateException("fixture execution failure");
              });
      LocalRepositoryAnalysisAgent agent = new LocalRepositoryAnalysisAgent(store, coordinator);
      AnalysisRunReference queued = agent.start(request());

      assertThatThrownBy(
              () ->
                  agent.executeStep(
                      new AnalysisStepExecutionRequest(
                          queued.runId(), AnalysisExecutionIntent.PREPARE_MATERIALS, null, null)))
          .isInstanceOf(IllegalStateException.class)
          .hasMessage("fixture execution failure");

      assertThat(agent.inspect(queued.runId().value()).analysisRun().lifecycleState())
          .isEqualTo(AnalysisRunLifecycleState.FAILED);
    }
  }

  @Test
  void finishesAMaterialsOnlyRunWithoutStartingActivitiesProcessesOrAReport() throws Exception {
    try (RunStoreHandle store = openStore(temporaryDirectory.resolve("materials-only-agent-run"))) {
      RepositoryAnalysisRunCoordinator coordinator =
          RepositoryAnalysisRunCoordinator.configured(
              execution ->
                  new AnalysisRunOutput(
                      execution.runId(),
                      modulePublication(
                          execution.runId(), AnalysisStepKey.FLOW_INTERPRETATION, 10, 'a'),
                      null,
                      null,
                      null));
      LocalRepositoryAnalysisAgent agent = new LocalRepositoryAnalysisAgent(store, coordinator);
      AnalysisRunReference queued = agent.start(request());

      AnalysisRunReference finished =
          agent.executeStep(
              new AnalysisStepExecutionRequest(
                  queued.runId(), AnalysisExecutionIntent.PREPARE_MATERIALS, null, null));

      assertThat(finished.lifecycleState()).isEqualTo(AnalysisRunLifecycleState.FINISHED);
      AnalysisRunOutput output = agent.inspect(queued.runId().value()).output();
      assertThat(output.businessMaterialCheckpoint())
          .isEqualTo(
              modulePublication(queued.runId(), AnalysisStepKey.FLOW_INTERPRETATION, 10, 'a'));
      assertThat(output.activityCheckpoint()).isNull();
      assertThat(output.knowledgeCheckpoint()).isNull();
      assertThat(output.reportCheckpoint()).isNull();
    }
  }

  private static RunStoreHandle openStore(Path path) throws Exception {
    Files.createDirectory(path);
    return RunStoreBootstrap.openForTest(path);
  }

  @Test
  void partialOntologyCatalogReachesTheReaderForOnlyItsSixPublishedViews() throws Exception {
    for (var state : List.of(AnalysisRunLifecycleState.FAILED, AnalysisRunLifecycleState.FINISHED)) {
      try (var store = openStore(temporaryDirectory.resolve("partial-catalog-" + state))) {
        var run = ontologyRun(store, true, state);
        var expected = RunStoreBootstrap.reopenAnalysisRunOutput(store, run.runId()).orElseThrow();
        AtomicInteger reads = new AtomicInteger();
        var agent = new LocalRepositoryAnalysisAgent(store, null, null, (id, output, key, max) -> {
          assertThat(id).isEqualTo(run.runId());
          assertThat(output).isEqualTo(expected);
          assertThat(max).isEqualTo(4096);
          reads.incrementAndGet();
          return new ArtifactView(id, key, reference("fixture-view", 'f'),
              "fixture-view", "application/json", "{}");
        });
        for (var key : List.of(BusinessOutputArtifactKey.ONTOLOGY_CATALOG,
            BusinessOutputArtifactKey.ONTOLOGY_COVERAGE, BusinessOutputArtifactKey.ONTOLOGY_SOURCE_MAP,
            BusinessOutputArtifactKey.ONTOLOGY_ADMISSION, BusinessOutputArtifactKey.ONTOLOGY_VIEW_HTML,
            BusinessOutputArtifactKey.ONTOLOGY_VIEW_MARKDOWN)) {
          assertThatCode(() -> agent.artifact(new ArtifactQuery(run.runId().value(), key, 4096)))
              .doesNotThrowAnyException();
        }
        assertThat(reads.get()).isEqualTo(6);
        assertThat(agent.inspect(run.runId().value()).analysisRun().lifecycleState()).isEqualTo(state);
        assertThat(agent.inspect(run.runId().value()).output()).isEqualTo(expected);
        assertThat(expected.ontologyOutput().executionComplete()).isFalse();
        assertThat(expected.ontologyOutput().semanticReviewState()).isEqualTo("PARTIAL_SUPPORTED");
      }
    }
  }

  @Test
  void failedPartialCatalogCannotBypassTheReadersSourceAuthentication() throws Exception {
    try (var store = openStore(temporaryDirectory.resolve("partial-source-drift"))) {
      var run = ontologyRun(store, true, AnalysisRunLifecycleState.FAILED);
      var agent = new LocalRepositoryAnalysisAgent(store, null, null, (id, output, key, max) -> {
        throw new IllegalStateException("FIXTURE_SOURCE_DRIFT");
      });
      assertThatThrownBy(() -> agent.artifact(new ArtifactQuery(run.runId().value(),
          BusinessOutputArtifactKey.ONTOLOGY_VIEW_HTML, 4096)))
          .isInstanceOf(IllegalStateException.class).hasMessage("FIXTURE_SOURCE_DRIFT");
      assertThat(agent.inspect(run.runId().value()).analysisRun().lifecycleState())
          .isEqualTo(AnalysisRunLifecycleState.FAILED);
    }
  }

  @Test
  void failedPartialCatalogDoesNotOpenMenusDraftsOrOtherBusinessArtifacts() throws Exception {
    try (var store = openStore(temporaryDirectory.resolve("partial-closed-keys"))) {
      var run = ontologyRun(store, true, AnalysisRunLifecycleState.FAILED);
      var agent = new LocalRepositoryAnalysisAgent(store, null, null, (id, output, key, max) -> {
        throw new AssertionError("Unpublished key must not reach Reader");
      });
      for (var key : List.of(BusinessOutputArtifactKey.ONTOLOGY_BUSINESS_READING,
          BusinessOutputArtifactKey.ACTIVITY_EXPLANATIONS, BusinessOutputArtifactKey.BUSINESS_REPORT,
          BusinessOutputArtifactKey.ONTOLOGY_REFINEMENT_SOURCE_MENU,
          BusinessOutputArtifactKey.ONTOLOGY_CORRECTION_DRAFT)) {
        String task = key == BusinessOutputArtifactKey.ONTOLOGY_REFINEMENT_SOURCE_MENU
            || key == BusinessOutputArtifactKey.ONTOLOGY_CORRECTION_DRAFT ? "selected-use" : null;
        assertThatThrownBy(() -> agent.artifact(new ArtifactQuery(run.runId().value(), key, null, 4096, task)))
            .isInstanceOf(IllegalStateException.class).hasMessage("ANALYSIS_RUN_ARTIFACT_NOT_READY");
      }
    }
  }

  @Test
  void partialReadGateKeepsMissingOutputRunningAndSingleReadingClosed() throws Exception {
    try (var store = openStore(temporaryDirectory.resolve("partial-unready"))) {
      var agent = new LocalRepositoryAnalysisAgent(store, null, null, (id, output, key, max) -> {
        throw new AssertionError("Unready run must not reach Reader");
      });
      var missing = stoppedRun(store);
      assertThatThrownBy(() -> agent.artifact(new ArtifactQuery(missing.runId().value(),
          BusinessOutputArtifactKey.ONTOLOGY_VIEW_HTML, 4096)))
          .hasMessage("ANALYSIS_RUN_OUTPUT_MISSING");
      var running = ontologyRun(store, true, AnalysisRunLifecycleState.RUNNING);
      assertThatThrownBy(() -> agent.artifact(new ArtifactQuery(running.runId().value(),
          BusinessOutputArtifactKey.ONTOLOGY_VIEW_HTML, 4096)))
          .hasMessage("ANALYSIS_RUN_ARTIFACT_NOT_READY");
      var single = ontologyRun(store, false, AnalysisRunLifecycleState.FAILED);
      assertThatThrownBy(() -> agent.artifact(new ArtifactQuery(single.runId().value(),
          BusinessOutputArtifactKey.ONTOLOGY_VIEW_HTML, 4096)))
          .hasMessage("ANALYSIS_RUN_ARTIFACT_NOT_READY");
    }
  }

  @Test
  void foreignRunCheckpointCannotReplaceTheSavedPartialCatalog() throws Exception {
    try (var store = openStore(temporaryDirectory.resolve("partial-foreign-owner"))) {
      var run = ontologyRun(store, true, AnalysisRunLifecycleState.RUNNING);
      var before = RunStoreBootstrap.reopenAnalysisRunOutput(store, run.runId()).orElseThrow();
      var original = before.ontologyOutput();
      var checkpoint = original.catalogCheckpoint();
      var foreign = new ModulePublicationReference(new AnalysisStepModuleAddress(
          org.sourceanalysis.app.artifact.AnalysisRunId.parse("analysis-run:" + "f".repeat(64)),
          AnalysisStepKey.REPOSITORY_KNOWLEDGE, 6, "ontology-catalog-publisher"),
          checkpoint.moduleArtifactRoot(), checkpoint.moduleReceiptId(), checkpoint.moduleReceiptSha256());
      var wrong = new OntologyRunOutput(original.kind(), null, foreign, original.evidencePublication(),
          original.sourceBasis(), original.manifestFingerprint(), false, false, false, "PARTIAL_SUPPORTED");
      assertThatThrownBy(() -> RunStoreBootstrap.recordAnalysisRunOutput(store, run.runId(),
          AnalysisRunOutput.ontology(wrong))).hasMessage("ANALYSIS_RUN_OUTPUT_INVALID");
      assertThat(RunStoreBootstrap.reopenAnalysisRunOutput(store, run.runId()).orElseThrow()).isEqualTo(before);
    }
  }

  @Test
  void failedPartialActivityKeepsItsExistingReadOnlyAccess() throws Exception {
    try (var store = openStore(temporaryDirectory.resolve("partial-activity"))) {
      var run = RunStoreBootstrap.queueAnalysisRun(store, request());
      RunStoreBootstrap.transitionAnalysisRun(store, run.runId(),
          AnalysisRunLifecycleState.QUEUED, AnalysisRunLifecycleState.RUNNING);
      var output = AnalysisRunOutput.codeReadingActivities(run.runId(),
          stepPublication(run.runId(), AnalysisStepKey.BUSINESS_FLOWS),
          modulePublication(run.runId(), AnalysisStepKey.FLOW_INTERPRETATION, 11, 'a'), false);
      RunStoreBootstrap.recordAnalysisRunOutput(store, run.runId(), output);
      RunStoreBootstrap.transitionAnalysisRun(store, run.runId(),
          AnalysisRunLifecycleState.RUNNING, AnalysisRunLifecycleState.FAILED);
      AtomicInteger reads = new AtomicInteger();
      var agent = new LocalRepositoryAnalysisAgent(store, null, null, (id, saved, key, max) -> {
        reads.incrementAndGet();
        assertThat(saved).isEqualTo(output);
        return new ArtifactView(id, key, reference("fixture-view", 'f'),
            "fixture-view", "application/json", "{}");
      });
      for (var key : List.of(BusinessOutputArtifactKey.ACTIVITY_EXPLANATIONS,
          BusinessOutputArtifactKey.ACTIVITY_COVERAGE)) {
        agent.artifact(new ArtifactQuery(run.runId().value(), key, 4096));
      }
      assertThat(reads.get()).isEqualTo(2);
    }
  }

  /** Isolated metadata fixture; only the actual export validates physical publication/source bytes. */
  private static AnalysisRunReference ontologyRun(RunStoreHandle store, boolean catalog,
      AnalysisRunLifecycleState finalState) {
    var sourceRun = org.sourceanalysis.app.artifact.AnalysisRunId.parse("analysis-run:" + "e".repeat(64));
    var source = stepPublication(sourceRun, AnalysisStepKey.VERIFIED_SOURCE_INVENTORY);
    var policy = new ArtifactPolicyRegistryReference(reference("artifact-policy-registry", '8').artifactId(),
        new Sha256Digest("8".repeat(64)));
    var snapshot = artifactId("snapshot", '9');
    var prepared = new org.sourceanalysis.app.analysis.inventory.PreparedSourceReference(
        snapshot, source, reference("schema-bundle", '7'), policy);
    var basis = new SelectedSourceBasis(SelectedSourceBasis.Kind.PREPARED_V1,
        prepared, null, snapshot, new Sha256Digest("a".repeat(64)));
    var evidence = stepPublication(sourceRun, AnalysisStepKey.BUSINESS_FLOWS);
    var controls = new ArtifactControls(new Sha256Digest("a".repeat(64)),
        new Sha256Digest("b".repeat(64)), new Sha256Digest("c".repeat(64)), null, policy);
    var material = new org.sourceanalysis.app.analysis.interpretation.ontology.OntologyMaterialInput(
        evidence, sourceRun, basis, controls, "entry-evidence-v1");
    var profile = new org.sourceanalysis.app.analysis.interpretation.ontology.OntologyProfile(
        Set.of(), true, Set.of(), 1, 2, 1, 10, 100_000, 100_000);
    var inputs = new OntologyRunInputs(catalog ? OntologyRunInputs.Operation.CATALOG : OntologyRunInputs.Operation.SINGLE,
        material, null, null, profile, "b".repeat(64), Set.of("selected-use"), null,
        reference("model-job-execution-config", catalog ? 'c' : 'd'),
        new OntologyRunInputs.ScopedSelection("FRONTEND_REGISTERED", "c".repeat(64)));
    var run = RunStoreBootstrap.queueAnalysisRun(store, AnalysisRunRequest.ontology(inputs, basis));
    RunStoreBootstrap.transitionAnalysisRun(store, run.runId(),
        AnalysisRunLifecycleState.QUEUED, AnalysisRunLifecycleState.RUNNING);
    var checkpoint = new ModulePublicationReference(new AnalysisStepModuleAddress(run.runId(),
        catalog ? AnalysisStepKey.REPOSITORY_KNOWLEDGE : AnalysisStepKey.FLOW_INTERPRETATION,
        catalog ? 6 : 12, catalog ? "ontology-catalog-publisher" : "ontology-single-recognizer"),
        ModuleArtifactRoot.parse("module-root:" + "a".repeat(64)),
        ModuleReceiptId.parse("module-receipt:" + "b".repeat(64)), new Sha256Digest("c".repeat(64)));
    var ontology = new OntologyRunOutput(catalog ? OntologyRunOutput.Kind.ONTOLOGY_SCOPED_CATALOG
        : OntologyRunOutput.Kind.ONTOLOGY_SCOPED_SINGLE, catalog ? null : checkpoint,
        catalog ? checkpoint : null, evidence, basis, inputs.manifestFingerprint(),
        false, false, false, "PARTIAL_SUPPORTED");
    RunStoreBootstrap.recordAnalysisRunOutput(store, run.runId(), AnalysisRunOutput.ontology(ontology));
    if (finalState != AnalysisRunLifecycleState.RUNNING) {
      RunStoreBootstrap.transitionAnalysisRun(store, run.runId(), AnalysisRunLifecycleState.RUNNING, finalState);
    }
    return RunStoreBootstrap.reopenAnalysisRun(store, run.runId());
  }

  private static AnalysisStepPublicationReference stepPublication(
      org.sourceanalysis.app.artifact.AnalysisRunId runId, AnalysisStepKey step) {
    return new AnalysisStepPublicationReference(new AnalysisStepPublicationAddress(runId, step),
        AnalysisStepArtifactRoot.parse("analysis-step-root:" + "a".repeat(64)),
        AnalysisStepReceiptId.parse("analysis-step-receipt:" + "b".repeat(64)),
        new Sha256Digest("c".repeat(64)));
  }

  private static AnalysisRunReference stoppedRun(RunStoreHandle store) {
    AnalysisRunReference queued = RunStoreBootstrap.queueAnalysisRun(store, request());
    RunStoreBootstrap.transitionAnalysisRun(
        store, queued.runId(), AnalysisRunLifecycleState.QUEUED, AnalysisRunLifecycleState.RUNNING);
    return RunStoreBootstrap.transitionAnalysisRun(
        store, queued.runId(), AnalysisRunLifecycleState.RUNNING, AnalysisRunLifecycleState.FAILED);
  }

  private static ModulePublicationReference modulePublication(
      org.sourceanalysis.app.artifact.AnalysisRunId runId,
      AnalysisStepKey step,
      int moduleNumber,
      char fill) {
    return new ModulePublicationReference(
        new AnalysisStepModuleAddress(runId, step, moduleNumber, moduleKey(step, moduleNumber)),
        ModuleArtifactRoot.parse("module-root:" + String.valueOf(fill).repeat(64)),
        ModuleReceiptId.parse("module-receipt:" + String.valueOf(fill).repeat(64)),
        new Sha256Digest(String.valueOf(fill).repeat(64)));
  }

  private static ModulePublicationReference processPublication(
      org.sourceanalysis.app.artifact.AnalysisRunId runId, char fill) {
    return new ModulePublicationReference(
        new AnalysisStepModuleAddress(
            runId, AnalysisStepKey.REPOSITORY_KNOWLEDGE, 1, "business-process-publisher"),
        ModuleArtifactRoot.parse("module-root:" + String.valueOf(fill).repeat(64)),
        ModuleReceiptId.parse("module-receipt:" + String.valueOf(fill).repeat(64)),
        new Sha256Digest(String.valueOf(fill).repeat(64)));
  }

  private static String moduleKey(AnalysisStepKey step, int moduleNumber) {
    return switch (step) {
      case FLOW_INTERPRETATION ->
          moduleNumber == 10 ? "business-material-builder" : "activity-explainer";
      case REPOSITORY_KNOWLEDGE -> "process-explainer";
      default -> throw new IllegalArgumentException("unexpected synthetic module step");
    };
  }

  private static AnalysisRunRequest request() {
    return new AnalysisRunRequest(
        artifactId("source-registration", 'a'),
        reference("frozen-repository-request", 'b'),
        reference("profile-bundle", 'c'),
        reference("resource-budget", 'd'),
        reference("toolchain", 'e'),
        reference("schema-bundle", 'f'),
        reference("prompt-bundle", '1'),
        null,
        reference("artifact-policy-registry", '2'),
        reference("candidate-series", '3'),
        ReaderCandidateRound.ROUND_1,
        null,
        List.of());
  }

  private static ArtifactId artifactId(String prefix, char fill) {
    return ArtifactId.parse(prefix + ":" + String.valueOf(fill).repeat(64));
  }

  private static ArtifactReference reference(String prefix, char fill) {
    return new ArtifactReference(
        artifactId(prefix, fill), new Sha256Digest(String.valueOf(fill).repeat(64)));
  }
}
