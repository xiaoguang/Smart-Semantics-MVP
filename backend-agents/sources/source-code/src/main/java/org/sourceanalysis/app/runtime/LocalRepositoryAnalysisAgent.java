package org.sourceanalysis.app.runtime;

import java.util.Objects;
import org.sourceanalysis.app.RepositoryAnalysisAgent;
import org.sourceanalysis.app.artifact.AnalysisRunId;
import org.sourceanalysis.app.artifact.AnalysisStepModuleAddress;
import org.sourceanalysis.app.artifact.AnalysisStepKey;
import org.sourceanalysis.app.artifact.RunStoreBootstrap;
import org.sourceanalysis.app.artifact.RunStoreHandle;

/** Filesystem-backed implementation of the public run-creation and observation seam. */
public final class LocalRepositoryAnalysisAgent implements RepositoryAnalysisAgent {

  private final RunStoreHandle store;
  private final RepositoryAnalysisRunCoordinator coordinator;
  private final CompletedReportRenderer reportRenderer;
  private final CompletedBusinessArtifactReader businessArtifactReader;
  private final CompletedTechnicalArtifactReader technicalArtifactReader;

  /** Uses the already-open configured store without accepting or exposing a filesystem path. */
  public LocalRepositoryAnalysisAgent(RunStoreHandle store) {
    this(store, null, null, null, null);
  }

  /** Uses an application-owned internal coordinator to execute the final report target. */
  public LocalRepositoryAnalysisAgent(
      RunStoreHandle store, RepositoryAnalysisRunCoordinator coordinator) {
    this(store, coordinator, null, null, null);
  }

  /** Uses configured internal execution and read-only report-rendering dependencies. */
  public LocalRepositoryAnalysisAgent(
      RunStoreHandle store,
      RepositoryAnalysisRunCoordinator coordinator,
      CompletedReportRenderer reportRenderer) {
    this(store, coordinator, reportRenderer, null, null);
  }

  /** Uses configured internal execution and read-only report/artifact dependencies. */
  public LocalRepositoryAnalysisAgent(
      RunStoreHandle store,
      RepositoryAnalysisRunCoordinator coordinator,
      CompletedReportRenderer reportRenderer,
      CompletedBusinessArtifactReader businessArtifactReader) {
    this(store, coordinator, reportRenderer, businessArtifactReader, null);
  }

  /** Adds a distinct technical artifact reader without changing the business-reader contract. */
  public LocalRepositoryAnalysisAgent(
      RunStoreHandle store,
      RepositoryAnalysisRunCoordinator coordinator,
      CompletedReportRenderer reportRenderer,
      CompletedBusinessArtifactReader businessArtifactReader,
      CompletedTechnicalArtifactReader technicalArtifactReader) {
    this.store = Objects.requireNonNull(store, "run store");
    this.coordinator = coordinator;
    this.reportRenderer = reportRenderer;
    this.businessArtifactReader = businessArtifactReader;
    this.technicalArtifactReader = technicalArtifactReader;
  }

  @Override
  public AnalysisRunReference start(AnalysisRunRequest request) {
    return RunStoreBootstrap.queueAnalysisRun(store, request);
  }

  @Override
  public AnalysisRunReference executeStep(AnalysisStepExecutionRequest request) {
    Objects.requireNonNull(request, "analysis step execution request");
    if (coordinator == null) {
      throw new IllegalStateException("ANALYSIS_RUN_EXECUTION_NOT_CONFIGURED");
    }
    AnalysisRunReference running =
        RunStoreBootstrap.transitionAnalysisRun(
            store,
            request.runId(),
            AnalysisRunLifecycleState.QUEUED,
            AnalysisRunLifecycleState.RUNNING);
    try {
      AnalysisRunOutput output = coordinator.executeIntent(request);
      RunStoreBootstrap.recordAnalysisRunOutput(store, running.runId(), output);
      if (output.ontologyOutput() != null) {
        return RunStoreBootstrap.transitionAnalysisRun(
            store,
            running.runId(),
            AnalysisRunLifecycleState.RUNNING,
            output.ontologyOutput().executionComplete()
                ? AnalysisRunLifecycleState.FINISHED
                : AnalysisRunLifecycleState.FAILED);
      }
      if (output.technicalOutput() != null) {
        return RunStoreBootstrap.transitionAnalysisRun(
            store,
            running.runId(),
            AnalysisRunLifecycleState.RUNNING,
            output.technicalOutput().continuationStatus() == TechnicalContinuationStatus.BLOCKED
                ? AnalysisRunLifecycleState.FAILED
                : AnalysisRunLifecycleState.FINISHED);
      }
      if (output.sourcePreparationCheckpoint() != null) {
        return RunStoreBootstrap.transitionAnalysisRun(
            store,
            running.runId(),
            AnalysisRunLifecycleState.RUNNING,
            output.hasUsablePreparedSource()
                ? AnalysisRunLifecycleState.FINISHED
                : AnalysisRunLifecycleState.FAILED);
      }
      if (output.readingMaterialCheckpoint() != null
          && output.hasActivityCheckpoint()
          && !output.hasCompletedActivities()) {
        return RunStoreBootstrap.transitionAnalysisRun(
            store,
            running.runId(),
            AnalysisRunLifecycleState.RUNNING,
            AnalysisRunLifecycleState.FAILED);
      }
      return RunStoreBootstrap.transitionAnalysisRun(
          store,
          running.runId(),
          AnalysisRunLifecycleState.RUNNING,
          AnalysisRunLifecycleState.FINISHED);
    } catch (RuntimeException failure) {
      try {
        RunStoreBootstrap.transitionAnalysisRun(
            store,
            running.runId(),
            AnalysisRunLifecycleState.RUNNING,
            AnalysisRunLifecycleState.FAILED);
      } catch (RuntimeException transitionFailure) {
        failure.addSuppressed(transitionFailure);
      }
      throw failure;
    }
  }

  @Override
  public RunInspection inspect(String runId) {
    AnalysisRunReference run =
        RunStoreBootstrap.reopenAnalysisRun(store, AnalysisRunId.parse(runId));
    AnalysisRunOutput output =
        (run.lifecycleState() == AnalysisRunLifecycleState.FINISHED
                || run.lifecycleState() == AnalysisRunLifecycleState.FAILED)
            ? RunStoreBootstrap.reopenAnalysisRunOutput(store, run.runId()).orElse(null)
            : null;
    return new RunInspection(run, output);
  }

  @Override
  public ArtifactView artifact(ArtifactQuery query) {
    Objects.requireNonNull(query, "artifact query");
    return query.technicalArtifactQueryKey() == null
        ? businessArtifact(query)
        : technicalArtifact(query);
  }

  private ArtifactView businessArtifact(ArtifactQuery query) {
    if (businessArtifactReader == null) {
      throw new IllegalStateException("ANALYSIS_RUN_ARTIFACT_READ_NOT_CONFIGURED");
    }
    AnalysisRunId runId = AnalysisRunId.parse(query.runId());
    AnalysisRunReference run = RunStoreBootstrap.reopenAnalysisRun(store, runId);
    if (query.businessOutputArtifactKey() == BusinessOutputArtifactKey.ONTOLOGY_TASK_RESULT) {
      AnalysisRunOutput output = RunStoreBootstrap.reopenAnalysisRunOutput(store, runId).orElse(null);
      if (output != null) return businessArtifactReader.read(runId, output, query);
      if (run.lifecycleState() == AnalysisRunLifecycleState.FINISHED) {
        throw new IllegalStateException("ANALYSIS_RUN_OUTPUT_MISSING");
      }
      AnalysisRunRequest request =
          RunStoreBootstrap.reopenPersistedAnalysisRunRequest(store, runId).request();
      if (request.requestKind() != AnalysisRunRequest.RequestKind.ONTOLOGY_ANALYSIS
          || request.ontologyInputs().scopeSelection() == null
          || !request.ontologyInputs().selectedTaskRefs().contains(query.taskRef())) {
        throw new IllegalStateException("ANALYSIS_RUN_ARTIFACT_NOT_READY");
      }
      return scopedTaskAvailability(run, query);
    }
    if (run.lifecycleState() != AnalysisRunLifecycleState.FINISHED
        && run.lifecycleState() != AnalysisRunLifecycleState.FAILED) {
      throw new IllegalStateException("ANALYSIS_RUN_ARTIFACT_NOT_READY");
    }
    AnalysisRunOutput output =
        RunStoreBootstrap.reopenAnalysisRunOutput(store, runId)
            .orElseThrow(() -> new IllegalStateException("ANALYSIS_RUN_OUTPUT_MISSING"));
    if (output.technicalOutput() != null) {
      throw new IllegalStateException("ANALYSIS_RUN_ARTIFACT_NOT_READY");
    }
    // Partial publication is readable, not admitted. The owning-checkpoint and Reader
    // authentication below still apply; this grants no execution or correction access.
    boolean partialOntologyCatalog = output.ontologyOutput() != null
        && output.ontologyOutput().kind() == OntologyRunOutput.Kind.ONTOLOGY_SCOPED_CATALOG
        && output.ontologyOutput().catalogCheckpoint() != null
        && switch (query.businessOutputArtifactKey()) {
          case ONTOLOGY_CATALOG, ONTOLOGY_COVERAGE, ONTOLOGY_SOURCE_MAP, ONTOLOGY_ADMISSION,
              ONTOLOGY_VIEW_HTML, ONTOLOGY_CANDIDATE_VIEW_HTML, ONTOLOGY_VIEW_MARKDOWN -> true;
          default -> false;
        };
    if (run.lifecycleState() == AnalysisRunLifecycleState.FAILED
        && !partialOntologyCatalog
        && !(output.readingMaterialCheckpoint() != null
            && output.hasActivityCheckpoint()
            && !output.hasCompletedActivities()
            && (query.businessOutputArtifactKey() == BusinessOutputArtifactKey.ACTIVITY_EXPLANATIONS
                || query.businessOutputArtifactKey()
                    == BusinessOutputArtifactKey.ACTIVITY_COVERAGE))) {
      throw new IllegalStateException("ANALYSIS_RUN_ARTIFACT_NOT_READY");
    }
    if (query.businessOutputArtifactKey().readsOntology()) {
      OntologyRunOutput ontology = output.ontologyOutput();
      boolean scopedLocalView = ontology != null
          && ontology.kind() == OntologyRunOutput.Kind.ONTOLOGY_SCOPED_SINGLE
          && (query.businessOutputArtifactKey() == BusinessOutputArtifactKey.ONTOLOGY_VIEW_HTML
              || query.businessOutputArtifactKey() == BusinessOutputArtifactKey.ONTOLOGY_VIEW_MARKDOWN)
          && ontology.catalogCheckpoint() == null
          && ontology.singleCheckpoint() != null
          && ontology.singleCheckpoint().address() instanceof AnalysisStepModuleAddress localAddress
          && runId.equals(localAddress.runId())
          && localAddress.analysisStepKey() == AnalysisStepKey.FLOW_INTERPRETATION
          && localAddress.moduleNumber() == 12
          && "ontology-single-recognizer".equals(localAddress.moduleKey());
      if (!scopedLocalView
          && (ontology == null
              || (ontology.kind() != OntologyRunOutput.Kind.ONTOLOGY_CATALOG
                  && ontology.kind() != OntologyRunOutput.Kind.ONTOLOGY_SCOPED_CATALOG)
              || (ontology.kind() == OntologyRunOutput.Kind.ONTOLOGY_SCOPED_CATALOG
                  && ontology.singleCheckpoint() != null)
              || ontology.catalogCheckpoint() == null
              || !(ontology.catalogCheckpoint().address() instanceof AnalysisStepModuleAddress address)
              || !runId.equals(address.runId()))) {
        throw new IllegalStateException("ANALYSIS_RUN_ARTIFACT_NOT_READY");
      }
    } else if (query.businessOutputArtifactKey().readsReadingMaterials()) {
      query.businessOutputArtifactKey().readingMaterialCheckpoint(output);
    } else {
      query.businessOutputArtifactKey().checkpoint(output);
    }
    return query.taskRef() == null
        ? businessArtifactReader.read(
            runId, output, query.businessOutputArtifactKey(), query.maxBytes())
        : businessArtifactReader.read(runId, output, query);
  }

  private ArtifactView scopedTaskAvailability(AnalysisRunReference run, ArtifactQuery query) {
    var result = com.fasterxml.jackson.databind.node.JsonNodeFactory.instance.objectNode();
    result.put("schemaVersion", "ontology-task-availability-v1");
    result.put("runId", run.runId().value());
    result.put("taskRef", query.taskRef());
    result.put("runLifecycleState", run.lifecycleState().name());
    result.put("resultAvailability", "NO_PUBLISHED_RESULT");
    result.put("stageMembership", "UNVERIFIED");
    result.putNull("publication");
    result.putNull("outcome");
    byte[] bytes = new org.sourceanalysis.app.artifact.CanonicalJsonCodec()
        .encodeCanonical(result).copyToByteArray();
    if (bytes.length > query.maxBytes()) {
      throw new IllegalStateException("ANALYSIS_RUN_ARTIFACT_NOT_READY");
    }
    String digest = org.sourceanalysis.app.analysis.knowledge.OntologyPublicationSupport.sha256Hex(bytes);
    return new ArtifactView(run.runId(), query.businessOutputArtifactKey(),
        new org.sourceanalysis.app.artifact.ArtifactReference(
            org.sourceanalysis.app.artifact.ArtifactId.parse("ontology-task-availability:" + digest),
            org.sourceanalysis.app.artifact.Sha256Digest.parse(digest)),
        "ontology-task-availability-v1", "application/json",
        new String(bytes, java.nio.charset.StandardCharsets.UTF_8));
  }

  private ArtifactView technicalArtifact(ArtifactQuery query) {
    if (technicalArtifactReader == null) {
      throw new IllegalStateException("ANALYSIS_RUN_ARTIFACT_READ_NOT_CONFIGURED");
    }
    AnalysisRunId runId = AnalysisRunId.parse(query.runId());
    AnalysisRunReference run = RunStoreBootstrap.reopenAnalysisRun(store, runId);
    if (run.lifecycleState() != AnalysisRunLifecycleState.FINISHED
        && run.lifecycleState() != AnalysisRunLifecycleState.FAILED) {
      throw new IllegalStateException("ANALYSIS_RUN_ARTIFACT_NOT_READY");
    }
    AnalysisRunOutput output =
        RunStoreBootstrap.reopenAnalysisRunOutput(store, runId)
            .orElseThrow(() -> new IllegalStateException("ANALYSIS_RUN_OUTPUT_MISSING"));
    if (output.technicalOutput() == null) {
      throw new IllegalStateException("ANALYSIS_RUN_ARTIFACT_NOT_READY");
    }
    return technicalArtifactReader.read(
        runId, output, query.technicalArtifactQueryKey(), query.maxBytes());
  }

  @Override
  public RenderedDocumentReference render(String runId) {
    if (reportRenderer == null) {
      throw new IllegalStateException("ANALYSIS_RUN_DOCUMENT_READ_NOT_CONFIGURED");
    }
    AnalysisRunReference run =
        RunStoreBootstrap.reopenAnalysisRun(store, AnalysisRunId.parse(runId));
    if (run.lifecycleState() != AnalysisRunLifecycleState.FINISHED) {
      throw new IllegalStateException("ANALYSIS_RUN_DOCUMENT_NOT_READY");
    }
    AnalysisRunOutput output =
        RunStoreBootstrap.reopenAnalysisRunOutput(store, run.runId())
            .orElseThrow(() -> new IllegalStateException("ANALYSIS_RUN_OUTPUT_MISSING"));
    if (!output.hasCompletedReport()) {
      throw new IllegalStateException("ANALYSIS_RUN_DOCUMENT_NOT_READY");
    }
    return reportRenderer.render(run.runId(), output.reportCheckpoint());
  }
}
