package org.sourceanalysis.app.analysis.interpretation.ontology;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.nio.file.Path;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.sourceanalysis.app.artifact.AnalysisRunId;
import org.sourceanalysis.app.artifact.AnalysisStepInstallRequest;
import org.sourceanalysis.app.artifact.AnalysisStepPublicationReference;
import org.sourceanalysis.app.artifact.ArtifactControls;
import org.sourceanalysis.app.artifact.ArtifactPolicyKey;
import org.sourceanalysis.app.artifact.CanonicalAnalysisStepArtifactStore;
import org.sourceanalysis.app.artifact.CanonicalArtifactPolicy;
import org.sourceanalysis.app.artifact.CanonicalModuleArtifactStore;
import org.sourceanalysis.app.artifact.InstalledAnalysisStepPublication;
import org.sourceanalysis.app.artifact.InstalledModulePublication;
import org.sourceanalysis.app.artifact.ModuleInstallRequest;
import org.sourceanalysis.app.artifact.ModulePublicationReference;
import org.sourceanalysis.app.artifact.ReopenedAnalysisStepPublication;
import org.sourceanalysis.app.artifact.ReopenedModulePublication;
import org.sourceanalysis.app.artifact.RunStoreBootstrap;
import org.sourceanalysis.app.artifact.RunStoreHandle;
import org.sourceanalysis.app.runtime.AnalysisExecutionIntent;
import org.sourceanalysis.app.runtime.AnalysisRunLifecycleState;
import org.sourceanalysis.app.runtime.AnalysisRunReference;
import org.sourceanalysis.app.runtime.AnalysisRunRequest;
import org.sourceanalysis.app.runtime.AnalysisStepExecutionRequest;
import org.sourceanalysis.app.runtime.OntologyRefinementExecutionContext;
import org.sourceanalysis.app.runtime.OntologyRunInputs;
import org.sourceanalysis.app.runtime.PersistedOntologyRunExecutor;

/** Verifies only early dispatch isolation; the trusted callback is not a source-proof token. */
class OntologySeparatedBusinessViewExecutorDispatchTest {
  @TempDir Path temporaryDirectory;

  @Test
  void dispatchesTheBoundCallbackBeforeAnyLegacySourceOrArtifactBoundary() {
    OntologyMaterialInput material = OntologyT09T11Fixture.materialInput();
    OntologyEvidenceCorpus corpus =
        OntologyT09T11Fixture.corpus(OntologyT09T11Fixture.context());
    OntologyTaskManifest manifest = OntologyT09T11Fixture.manifest(corpus);
    OntologyRunInputs inputs =
        new OntologyRunInputs(
            OntologyRunInputs.Operation.CATALOG,
            material,
            null,
            null,
            OntologyT09T11Fixture.PROFILE,
            OntologyT09T11Fixture.manifestFingerprint(manifest),
            Set.of(manifest.pairs().get(0).taskRef()),
            null,
            OntologyT09T11Fixture.modelConfigurationRef(),
            new OntologyRunInputs.ScopedSelection("FRONTEND_REGISTERED", "b".repeat(64)));

    AtomicInteger sourceLoads = new AtomicInteger();
    AtomicInteger configurationLoads = new AtomicInteger();
    AtomicInteger moduleReopens = new AtomicInteger();
    AtomicInteger stepReopens = new AtomicInteger();
    AtomicInteger callbackCalls = new AtomicInteger();
    AtomicReference<AnalysisRunId> expectedRunId = new AtomicReference<>();
    AtomicReference<AnalysisRunId> callbackRunId = new AtomicReference<>();
    AtomicReference<ArtifactControls> callbackControls = new AtomicReference<>();
    BoundaryMarker sourceMarker = new BoundaryMarker("legacy source loader was called");
    BoundaryMarker configurationMarker =
        new BoundaryMarker("legacy configuration loader was called");
    BoundaryMarker moduleMarker = new BoundaryMarker("legacy module reopen was called");
    BoundaryMarker stepMarker = new BoundaryMarker("Step05 verification was called");
    BoundaryMarker callbackMarker = new BoundaryMarker("separated callback reached");
    CanonicalModuleArtifactStore modules =
        new CanonicalModuleArtifactStore() {
          @Override
          public InstalledModulePublication install(ModuleInstallRequest request) {
            throw new AssertionError(
                "separated dispatch must not publish through the legacy store");
          }

          @Override
          public CanonicalArtifactPolicy resolveArtifactPolicy(ArtifactPolicyKey key) {
            throw new AssertionError(
                "separated dispatch must not resolve a legacy artifact policy");
          }

          @Override
          public ReopenedModulePublication reopen(ModulePublicationReference reference) {
            moduleReopens.incrementAndGet();
            throw moduleMarker;
          }
        };
    CanonicalAnalysisStepArtifactStore steps =
        new CanonicalAnalysisStepArtifactStore() {
          @Override
          public InstalledAnalysisStepPublication install(AnalysisStepInstallRequest request) {
            throw new AssertionError("separated dispatch must not install Step05 artifacts");
          }

          @Override
          public ReopenedAnalysisStepPublication reopen(
              AnalysisStepPublicationReference reference) {
            stepReopens.incrementAndGet();
            throw stepMarker;
          }
        };
    OntologyRefinementExecutionContext context =
        OntologyRefinementExecutionContext.separatedBusinessView(
            (runId, controls) -> {
              callbackCalls.incrementAndGet();
              callbackRunId.set(runId);
              callbackControls.set(controls);
              throw callbackMarker;
            });

    try (RunStoreHandle store = RunStoreBootstrap.openForTest(temporaryDirectory)) {
      AnalysisRunReference queued =
          RunStoreBootstrap.queueAnalysisRun(
              store, AnalysisRunRequest.ontology(inputs, material.expectedSourceBasis()));
      expectedRunId.set(queued.runId());
      AnalysisRunReference running =
          RunStoreBootstrap.transitionAnalysisRun(
              store,
              queued.runId(),
              AnalysisRunLifecycleState.QUEUED,
              AnalysisRunLifecycleState.RUNNING);
      assertThat(running.lifecycleState()).isEqualTo(AnalysisRunLifecycleState.RUNNING);

      PersistedOntologyRunExecutor executor =
          new PersistedOntologyRunExecutor(
              store,
              ignored -> {
                sourceLoads.incrementAndGet();
                throw sourceMarker;
              },
              modules,
              steps,
              ignored -> {
                configurationLoads.incrementAndGet();
                throw configurationMarker;
              },
              material.expectedControls(),
              null,
              context);

      assertThatThrownBy(
              () ->
                  executor.execute(
                      new AnalysisStepExecutionRequest(
                          queued.runId(),
                          AnalysisExecutionIntent.CONSOLIDATE_SCOPED_ONTOLOGY,
                          null,
                          null)))
          .isSameAs(callbackMarker);
    }

    assertThat(callbackCalls.get()).isEqualTo(1);
    assertThat(callbackRunId.get()).isSameAs(expectedRunId.get());
    assertThat(callbackControls.get()).isEqualTo(material.expectedControls());
    assertThat(sourceLoads.get()).isZero();
    assertThat(configurationLoads.get()).isZero();
    assertThat(moduleReopens.get()).isZero();
    assertThat(stepReopens.get()).isZero();
  }

  private static final class BoundaryMarker extends RuntimeException {
    private BoundaryMarker(String message) {
      super(message);
    }
  }
}
