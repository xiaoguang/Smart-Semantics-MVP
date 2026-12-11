package org.sourceanalysis.app.adapter.cli;

import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.fasterxml.jackson.dataformat.yaml.YAMLFactory;
import java.io.IOException;
import java.io.PrintWriter;
import java.net.URI;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.channels.FileChannel;
import java.nio.channels.OverlappingFileLockException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Arrays;
import java.util.Base64;
import java.util.HashMap;
import java.util.HashSet;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Consumer;
import java.util.function.Supplier;
import org.sourceanalysis.app.adapter.provider.CodexSubscriptionCallRecord;
import org.sourceanalysis.app.adapter.provider.StructuredModelRequest;
import org.sourceanalysis.app.adapter.provider.StructuredModelResponse;
import org.sourceanalysis.app.adapter.provider.StructuredModelRawCapture;
import org.sourceanalysis.app.adapter.provider.StructuredModelProviderFailure;
import org.sourceanalysis.app.adapter.provider.CodexSubscriptionProfile;
import org.sourceanalysis.app.adapter.provider.CodexSubscriptionStructuredProvider;
import org.sourceanalysis.app.adapter.provider.OpenAiResponsesProfile;
import org.sourceanalysis.app.adapter.provider.OpenAiResponsesStructuredProvider;
import org.sourceanalysis.app.adapter.provider.StructuredModelProvider;
import org.sourceanalysis.app.analysis.document.BusinessReportCheckpointRenderer;
import org.sourceanalysis.app.analysis.interpretation.ModelRuntimeIdentityV1;
import org.sourceanalysis.app.analysis.interpretation.activity.ActivityEntryCoverage;
import org.sourceanalysis.app.analysis.interpretation.activity.ActivityExplainer;
import org.sourceanalysis.app.analysis.interpretation.activity.ActivityExplanationCheckpointPublisher;
import org.sourceanalysis.app.analysis.interpretation.activity.ActivityExplanationCheckpointReader;
import org.sourceanalysis.app.analysis.interpretation.activity.ActivityExplanationProfile;
import org.sourceanalysis.app.analysis.interpretation.activity.ActivityExplanationResult;
import org.sourceanalysis.app.analysis.interpretation.activity.ActivityJobExecutionConfiguration;
import org.sourceanalysis.app.analysis.interpretation.activity.ActivityPacketCompletion;
import org.sourceanalysis.app.analysis.interpretation.activity.ActivityReadingProfile;
import org.sourceanalysis.app.analysis.interpretation.activity.ActivityMaterialView;
import org.sourceanalysis.app.analysis.interpretation.activity.ActivityReadingCoordinator;
import org.sourceanalysis.app.analysis.interpretation.activity.ActivityMaterialProjector;
import org.sourceanalysis.app.analysis.interpretation.activity.ActivityReadingPlan;
import org.sourceanalysis.app.analysis.interpretation.activity.ActivityHistoricalReuseResolver;
import org.sourceanalysis.app.analysis.interpretation.activity.ExplainActivitiesRequest;
import org.sourceanalysis.app.analysis.interpretation.activity.ExplainCodeReadingMaterialsRequest;
import org.sourceanalysis.app.analysis.interpretation.activity.ReviewedActivity;
import org.sourceanalysis.app.analysis.interpretation.activity.UnexplainedActivityEntry;
import org.sourceanalysis.app.analysis.interpretation.material.BusinessMaterial;
import org.sourceanalysis.app.analysis.interpretation.material.BusinessMaterialBuildResult;
import org.sourceanalysis.app.analysis.interpretation.material.BusinessMaterialEntryCoverage;
import org.sourceanalysis.app.analysis.interpretation.material.BusinessMaterialProfile;
import org.sourceanalysis.app.analysis.interpretation.material.BusinessMaterialSet;
import org.sourceanalysis.app.analysis.inventory.InventoryScope;
import org.sourceanalysis.app.analysis.inventory.PersistedVerifiedSourceTextReader;
import org.sourceanalysis.app.analysis.inventory.SavedSourcePreparation;
import org.sourceanalysis.app.analysis.inventory.SourcePreparationReader;
import org.sourceanalysis.app.analysis.inventory.SourcePreparationReadiness;
import org.sourceanalysis.app.analysis.inventory.VerifiedSourceInventoryIdentity;
import org.sourceanalysis.app.analysis.inventory.VerifiedSourceInventoryReference;
import org.sourceanalysis.app.analysis.knowledge.ProcessDiscoveryProfile;
import org.sourceanalysis.app.analysis.knowledge.ProcessDiscoveryRequest;
import org.sourceanalysis.app.analysis.material.CodeReadingMaterialMarkdown;
import org.sourceanalysis.app.analysis.material.CodeReadingMaterialSet;
import org.sourceanalysis.app.analysis.material.publish.CodeReadingMaterialReader;
import org.sourceanalysis.app.artifact.AnalysisRunId;
import org.sourceanalysis.app.artifact.AnalysisStepKey;
import org.sourceanalysis.app.artifact.AnalysisStepPublicationReference;
import org.sourceanalysis.app.artifact.ArtifactControls;
import org.sourceanalysis.app.artifact.ArtifactId;
import org.sourceanalysis.app.artifact.ArtifactPolicyRegistryReference;
import org.sourceanalysis.app.artifact.ArtifactReference;
import org.sourceanalysis.app.artifact.CanonicalAnalysisStepArtifactStore;
import org.sourceanalysis.app.artifact.CanonicalArtifactPolicyRegistry;
import org.sourceanalysis.app.artifact.CanonicalJsonCodec;
import org.sourceanalysis.app.artifact.CanonicalModuleArtifactStore;
import org.sourceanalysis.app.artifact.FileSystemCanonicalAnalysisStepArtifactStore;
import org.sourceanalysis.app.artifact.FileSystemCanonicalModuleArtifactStore;
import org.sourceanalysis.app.artifact.ImmutableBytes;
import org.sourceanalysis.app.artifact.ReopenedAnalysisStepPublication;
import org.sourceanalysis.app.artifact.RunStoreBootstrap;
import org.sourceanalysis.app.artifact.RunStoreHandle;
import org.sourceanalysis.app.artifact.Sha256Digest;
import org.sourceanalysis.app.capture.localgit.LocalGitCaptureRequestTemplate;
import org.sourceanalysis.app.capture.localgit.LocalGitCommitCaptureAdapter;
import org.sourceanalysis.app.capture.localgit.LocalGitSourceRegistry;
import org.sourceanalysis.app.capture.localgit.RegisteredSourceCapture;
import org.sourceanalysis.app.capture.localgit.SourceRegistrationReference;
import org.sourceanalysis.app.capture.preparation.PreparedSourceArchive;
import org.sourceanalysis.app.runtime.AnalysisExecutionIntent;
import org.sourceanalysis.app.runtime.AnalysisRunLifecycleState;
import org.sourceanalysis.app.runtime.AnalysisRunOutput;
import org.sourceanalysis.app.runtime.AnalysisRunReference;
import org.sourceanalysis.app.runtime.AnalysisRunRequest;
import org.sourceanalysis.app.runtime.AnalysisRunRequestTemplate;
import org.sourceanalysis.app.runtime.AnalysisStepExecutionRequest;
import org.sourceanalysis.app.runtime.ArtifactQuery;
import org.sourceanalysis.app.runtime.ArtifactView;
import org.sourceanalysis.app.runtime.BusinessCheckpointArtifactReader;
import org.sourceanalysis.app.runtime.BusinessOutputArtifactKey;
import org.sourceanalysis.app.runtime.BusinessProcessWorkflowResult;
import org.sourceanalysis.app.runtime.LocalRepositoryAnalysisAgent;
import org.sourceanalysis.app.runtime.PersistedAnalysisRunRequest;
import org.sourceanalysis.app.runtime.PersistedBusinessProcessRunExecutor;
import org.sourceanalysis.app.runtime.RenderedDocumentReference;
import org.sourceanalysis.app.runtime.RepositoryAnalysisRunCoordinator;
import org.sourceanalysis.app.runtime.RunInspection;
import org.sourceanalysis.app.runtime.SelectedSourceBasis;
import org.sourceanalysis.app.runtime.SelectedSourceBasisProjector;
import org.sourceanalysis.app.runtime.SourceBasisGuard;
import org.sourceanalysis.app.runtime.modeljob.ModelJobExecutionConfiguration;
import org.sourceanalysis.app.runtime.modeljob.ModelJobProviderBinding;
import org.sourceanalysis.app.runtime.modeljob.PrivateModelJobResultStore;

/** Application-service orchestration behind the unique {@link SourceAnalysisCli}. */
final class SourceAnalysisExecution {

  private static final String MODE_CAPTURE_LOCAL_GIT = "capture-local-git";
  private static final String MODE_START = "start";
  private static final String MODE_EXPORT_MATERIALS_STATE = "export-materials-state";
  private static final String MODE_ACTIVITIES_SAMPLE = "activities-sample";
  private static final String MODE_ACTIVITIES = "activities";
  private static final String MODE_BUSINESS_PROCESSES = "business-processes";
  private static final String MODE_INSPECT = "inspect";
  private static final String MODE_ARTIFACT = "artifact";
  private static final String MODE_RENDER = "render";
  static final String HISTORICAL_CONFIG_SCHEMA = "repository-run-config-v2";
  static final String CONFIG_SCHEMA = "repository-run-config-v3";
  static final String REPOSITORY_CONFIG_V4 = "repository-run-config-v4";
  private static final String POLICY_SCHEMA = "artifact-policy-registry-policy-set-v1";
  private static final String MODEL_JOB_EXECUTION_CONFIGURATION_SCHEMA =
      "model-job-execution-config-v2";
  private static final String PROCESS_MODEL_JOB_EXECUTION_CONFIGURATION_SCHEMA =
      "model-job-execution-config-v3";
  private static final String HISTORICAL_STEP05_MODEL_JOB_EXECUTION_CONFIGURATION_SCHEMA =
      "model-job-execution-config-v4";
  private static final String STEP05_MODEL_JOB_EXECUTION_CONFIGURATION_SCHEMA =
      "model-job-execution-config-v5";
  private static final String POLICY_ID_DOMAIN = "canonical-artifact-policy-registry-id-v2";
  private static final int CONFIG_MAX_BYTES = 1_048_576;
  private static final ObjectMapper JSON = new ObjectMapper();
  private static final ObjectMapper YAML = yaml();

  private SourceAnalysisExecution() {}

  /**
   * Initializes execution consumers only after a saved selected source basis exactly matches the
   * independently reopened upstream basis.
   */
  static <P, A, J> AdmittedExecution<P, A, J> admitSelectedSourceBasis(
      SelectedSourceBasis expectedSourceBasis,
      Supplier<SelectedSourceBasis> actualSourceBasisSupplier,
      Supplier<P> modelProviderSupplier,
      Supplier<A> activityProjectorSupplier,
      Supplier<J> jdtSupplier) {
    Objects.requireNonNull(expectedSourceBasis, "expectedSourceBasis");
    Objects.requireNonNull(actualSourceBasisSupplier, "actualSourceBasisSupplier");
    Objects.requireNonNull(modelProviderSupplier, "modelProviderSupplier");
    Objects.requireNonNull(activityProjectorSupplier, "activityProjectorSupplier");
    Objects.requireNonNull(jdtSupplier, "jdtSupplier");

    SelectedSourceBasis actualSourceBasis =
        Objects.requireNonNull(actualSourceBasisSupplier.get(), "actualSourceBasis");
    SourceBasisGuard.requireMatch(expectedSourceBasis, actualSourceBasis);

    P modelProvider = Objects.requireNonNull(modelProviderSupplier.get(), "modelProvider");
    A activityProjector =
        Objects.requireNonNull(activityProjectorSupplier.get(), "activityProjector");
    J jdt = Objects.requireNonNull(jdtSupplier.get(), "jdt");
    return new AdmittedExecution<>(modelProvider, activityProjector, jdt);
  }

  record AdmittedExecution<P, A, J>(P modelProvider, A activityProjector, J jdt) {
    AdmittedExecution {
      Objects.requireNonNull(modelProvider, "modelProvider");
      Objects.requireNonNull(activityProjector, "activityProjector");
      Objects.requireNonNull(jdt, "jdt");
    }
  }

  /**
   * Refuses a new analysis when its configured source, saved run request, saved output, and freshly
   * reopened upstream source do not name the same immutable basis.
   */
  static void requireAnalysisSourceBasis(
      SelectedSourceBasis expectedSourceBasis,
      PersistedAnalysisRunRequest persistedRequest,
      AnalysisRunOutput persistedOutput,
      Supplier<SelectedSourceBasis> freshActualSourceBasisSupplier) {
    Objects.requireNonNull(expectedSourceBasis, "expectedSourceBasis");
    Objects.requireNonNull(persistedRequest, "persistedRequest");
    Objects.requireNonNull(persistedOutput, "persistedOutput");
    Objects.requireNonNull(freshActualSourceBasisSupplier, "freshActualSourceBasisSupplier");

    if (persistedRequest.request().requestKind() != AnalysisRunRequest.RequestKind.ANALYSIS) {
      throw failure("SOURCE_BASIS_NOT_BOUND");
    }
    SelectedSourceBasis persistedRequestBasis = persistedRequest.request().selectedSourceBasis();
    SelectedSourceBasis persistedOutputBasis = persistedOutput.selectedSourceBasis();
    if (persistedRequestBasis == null || persistedOutputBasis == null) {
      throw new IllegalArgumentException("SOURCE_BASIS_NOT_BOUND");
    }
    SourceBasisGuard.requireMatch(expectedSourceBasis, persistedRequestBasis);
    SourceBasisGuard.requireMatch(expectedSourceBasis, persistedOutputBasis);

    SelectedSourceBasis freshActualSourceBasis =
        Objects.requireNonNull(freshActualSourceBasisSupplier.get(), "freshActualSourceBasis");
    SourceBasisGuard.requireMatch(expectedSourceBasis, freshActualSourceBasis);
  }

  /**
   * Reopens the exact prepared-source report named by a v4 selection before any downstream
   * execution is admitted.
   */
  static SelectedSourceBasis reopenPreparedSelection(
      SourceSelection selection,
      AnalysisRunOutput sourcePreparationOutput,
      Supplier<SavedSourcePreparation> reopenedPreparationSupplier) {
    Objects.requireNonNull(selection, "source selection");
    Objects.requireNonNull(sourcePreparationOutput, "source preparation output");
    Objects.requireNonNull(reopenedPreparationSupplier, "reopened preparation supplier");
    if (selection.kind() != SourceSelection.Kind.PREPARED_SOURCE) {
      throw failure("SOURCE_SELECTION_INVALID");
    }
    if (!selection.preparationRunId().equals(sourcePreparationOutput.sourceRunId())) {
      throw failure("SOURCE_BASIS_MISMATCH");
    }
    SourcePreparationReadiness readiness = sourcePreparationOutput.sourcePreparationReadiness();
    if (readiness != SourcePreparationReadiness.READY
        && readiness != SourcePreparationReadiness.READY_WITH_EXCLUSIONS) {
      throw new IllegalArgumentException("SOURCE_PREPARATION_NOT_READY");
    }
    if (sourcePreparationOutput.sourcePreparationCheckpoint() == null
        || sourcePreparationOutput.selectedSourceBasis() == null
        || sourcePreparationOutput.selectedSourceBasis().kind()
            != SelectedSourceBasis.Kind.PREPARED_V1) {
      throw failure("SOURCE_BASIS_NOT_BOUND");
    }

    SavedSourcePreparation reopened =
        Objects.requireNonNull(reopenedPreparationSupplier.get(), "reopened source preparation");
    if (!sourcePreparationOutput.sourcePreparationCheckpoint().equals(reopened.reportReference())) {
      throw failure("SOURCE_BASIS_MISMATCH");
    }
    SelectedSourceBasis actual = SelectedSourceBasisProjector.fromPrepared(reopened);
    SourceBasisGuard.requireMatch(sourcePreparationOutput.selectedSourceBasis(), actual);
    return actual;
  }

  /**
   * Fresh-reopens the exact source selection declared by the configuration.
   *
   * <p>The prepared branch verifies the named source-preparation run, its saved output, and the
   * published report before projecting the basis. The legacy branch is deliberately limited to a
   * complete local-Git capture: this method never infers a bounded scope from a material or state
   * file.
   */
  static SelectedSourceBasis reopenConfiguredSelectedSourceBasis(
      RepositoryRunConfiguration configuration, RunStoreHandle store) {
    Objects.requireNonNull(configuration, "repository run configuration");
    Objects.requireNonNull(store, "run store");
    SourceSelection selection = configuration.sourceSelection();
    if (selection == null) {
      throw failure("SOURCE_SELECTION_INVALID");
    }
    return switch (selection.kind()) {
      case PREPARED_SOURCE -> {
        AnalysisRunId preparationRunId = selection.preparationRunId();
        AnalysisRunReference preparationRun =
            RunStoreBootstrap.reopenAnalysisRun(store, preparationRunId);
        if (preparationRun.lifecycleState() != AnalysisRunLifecycleState.FINISHED) {
          throw new IllegalArgumentException("SOURCE_PREPARATION_NOT_FINISHED");
        }
        PersistedAnalysisRunRequest request =
            RunStoreBootstrap.reopenPersistedAnalysisRunRequest(store, preparationRunId);
        if (request.request().requestKind() != AnalysisRunRequest.RequestKind.SOURCE_PREPARATION) {
          throw failure("SOURCE_SELECTION_INVALID");
        }
        AnalysisRunOutput output =
            RunStoreBootstrap.reopenAnalysisRunOutput(store, preparationRunId)
                .orElseThrow(() -> failure("SOURCE_BASIS_NOT_BOUND"));
        CanonicalModuleArtifactStore modules = inputModuleArtifacts(configuration, store);
        CanonicalAnalysisStepArtifactStore steps = inputStepArtifacts(configuration, store);
        SourcePreparationReader reader =
            new SourcePreparationReader(
                modules,
                steps,
                new PreparedSourceArchive(
                    configuration.captureWorkspace().resolve("prepared-source-archive")));
        yield reopenPreparedSelection(
            selection, output, () -> reader.reopen(output.sourcePreparationCheckpoint()));
      }
      case LEGACY_REGISTRATION -> {
        RegisteredSourceCapture capture =
            new LocalGitSourceRegistry(configuration.captureWorkspace())
                .reopen(selection.sourceRegistrationId());
        if (!selection
            .sourceRegistrationId()
            .equals(capture.sourceRegistrationRef().artifactId())) {
          throw failure("SOURCE_BASIS_MISMATCH");
        }
        SourceRegistrationReference registration =
            new SourceRegistrationReference(
                capture.sourceRegistrationRef().artifactId(),
                capture.snapshotId(),
                capture.snapshotManifestRef(),
                capture.captureReceiptRef());
        yield SelectedSourceBasisProjector.fromLegacy(
            registration, InventoryScope.completeCapture());
      }
    };
  }

  /**
   * Requires a persisted analysis run to retain the exact configured source basis before a
   * downstream execution can initialize any external tool or model consumer.
   */
  static SelectedSourceBasis requireConfiguredAnalysisSourceBasis(
      RepositoryRunConfiguration configuration, RunStoreHandle store, AnalysisRunId analysisRunId) {
    Objects.requireNonNull(configuration, "repository run configuration");
    Objects.requireNonNull(store, "run store");
    Objects.requireNonNull(analysisRunId, "analysis run id");

    SelectedSourceBasis expected = reopenConfiguredSelectedSourceBasis(configuration, store);
    PersistedAnalysisRunRequest persistedRequest =
        RunStoreBootstrap.reopenPersistedAnalysisRunRequest(store, analysisRunId);
    AnalysisRunOutput persistedOutput =
        RunStoreBootstrap.reopenAnalysisRunOutput(store, analysisRunId)
            .orElseThrow(() -> failure("SOURCE_BASIS_NOT_BOUND"));
    requireAnalysisSourceBasis(
        expected,
        persistedRequest,
        persistedOutput,
        () -> reopenConfiguredSelectedSourceBasis(configuration, store));
    return expected;
  }

  /**
   * Checks one persisted analysis run against a basis that the caller has already fresh-reopened.
   * Repeated references to the same run are deliberately checked once without changing the caller's
   * required ordering of distinct upstream runs.
   */
  private static void requireSavedAnalysisRunBasis(
      SelectedSourceBasis expectedSourceBasis,
      RunStoreHandle store,
      Set<AnalysisRunId> alreadyGated,
      AnalysisRunId analysisRunId) {
    Objects.requireNonNull(expectedSourceBasis, "expected source basis");
    Objects.requireNonNull(store, "run store");
    Objects.requireNonNull(alreadyGated, "already gated runs");
    Objects.requireNonNull(analysisRunId, "analysis run id");
    if (!alreadyGated.add(analysisRunId)) {
      return;
    }
    PersistedAnalysisRunRequest persistedRequest =
        RunStoreBootstrap.reopenPersistedAnalysisRunRequest(store, analysisRunId);
    AnalysisRunOutput persistedOutput =
        RunStoreBootstrap.reopenAnalysisRunOutput(store, analysisRunId)
            .orElseThrow(() -> failure("SOURCE_BASIS_NOT_BOUND"));
    requireAnalysisSourceBasis(
        expectedSourceBasis, persistedRequest, persistedOutput, () -> expectedSourceBasis);
  }

  /** Runs the exact configured maintenance mode and returns a process-style exit code. */
  public static int execute(String[] arguments, PrintWriter output, PrintWriter errors) {
    Objects.requireNonNull(arguments, "arguments");
    Objects.requireNonNull(output, "output");
    Objects.requireNonNull(errors, "errors");
    try {
      Arguments parsed = Arguments.parse(arguments);
      RepositoryRunConfiguration configuration = RepositoryRunConfiguration.load(parsed.config());
      if (parsed.materialRunId() == null && configuration.modelJobs() != null
          && configuration.modelJobs().readingBudget() != null
          && Set.of(MODE_ACTIVITIES, MODE_ACTIVITIES_SAMPLE, MODE_BUSINESS_PROCESSES).contains(parsed.mode()))
        throw failure("SHARED_READING_REQUIRES_EXPLICIT_TECHNICAL_MATERIAL");
      if (parsed.materialRunId() != null) {
        if (parsed.processPreflight()) {
          prepareCodeReadingBusinessProcessCapacity(configuration, parsed, output);
        } else if (parsed.activityContinuation() != null) {
          executeActivityContinuation(configuration, parsed, output);
        } else if (parsed.activityReviewResume() != null) {
          executeRecoveredActivityReview(configuration, parsed, output);
        } else if (MODE_ACTIVITIES.equals(parsed.mode())) {
          executeCodeReadingActivities(configuration, parsed.reuseFromModelBatchId(), parsed.retryFailedFromModelBatchId(),
              parsed.packetId(), parsed.runId(), output, parsed.materialRunId(), parsed.technicalConfiguration());
        } else {
          executeCodeReadingBusinessProcesses(configuration, parsed.activityModelBatchId(), parsed.reuseFromModelBatchId(),
              parsed.catalogFromModelBatchId(), parsed.focusQuestion(), parsed.runId(), output,
              parsed.materialRunId(), parsed.technicalConfiguration());
        }
        output.flush(); errors.flush(); return 0;
      }
      switch (parsed.mode()) {
        case MODE_CAPTURE_LOCAL_GIT -> executeCaptureLocalGit(configuration, output);
        case MODE_START -> executeStart(configuration, parsed.sourceRegistrationId(), output);
        case MODE_EXPORT_MATERIALS_STATE ->
            executeExportMaterialsState(configuration, parsed.outputState(), output);
        case MODE_ACTIVITIES_SAMPLE ->
            executeActivitiesSample(
                configuration,
                parsed.materialId(),
                parsed.reuseFromModelBatchId(),
                parsed.runId(),
                output);
        case MODE_ACTIVITIES ->
            executeActivities(
                configuration,
                parsed.reuseFromModelBatchId(),
                parsed.retryFailedFromModelBatchId(),
                parsed.packetId(),
                parsed.reuseOnly(),
                parsed.runId(),
                output);
        case MODE_BUSINESS_PROCESSES ->
            executeBusinessProcesses(
                configuration,
                parsed.activityModelBatchId(),
                parsed.reuseFromModelBatchId(),
                parsed.catalogFromModelBatchId(),
                parsed.focusQuestion(),
                parsed.runId(),
                output);
        case MODE_INSPECT -> executeInspect(configuration, parsed.runId(), output);
        case MODE_ARTIFACT ->
            executeArtifact(
                configuration,
                parsed.runId(),
                parsed.businessOutputArtifactKey(),
                parsed.maxBytes(),
                parsed.artifactFormat(),
                parsed.artifactOutput(),
                output);
        case MODE_RENDER -> executeRender(configuration, parsed.runId(), output);
        default -> throw failure("MODE_UNSUPPORTED");
      }
      output.flush();
      errors.flush();
      return 0;
    } catch (RuntimeException failure) {
      errors.printf("REPOSITORY_RUN_FAILED:%s%n", code(failure));
      if (!(failure instanceof LauncherException)) {
        failure.printStackTrace(errors);
      }
      output.flush();
      errors.flush();
      return 2;
    }
  }

  static void executeCaptureLocalGit(RepositoryRunConfiguration configuration, PrintWriter output) {
    SourceRegistrationReference registration = captureConfiguredSource(configuration);
    output.printf("sourceRegistrationId=%s%n", registration.sourceRegistrationId().value());
  }

  static void executeStart(
      RepositoryRunConfiguration configuration,
      ArtifactId sourceRegistrationId,
      PrintWriter output) {
    if (sourceRegistrationId == null) {
      throw failure("ARGUMENTS_INVALID");
    }
    LocalGitSourceRegistry sourceRegistry =
        new LocalGitSourceRegistry(configuration.captureWorkspace());
    RegisteredSourceCapture capture = sourceRegistry.reopen(sourceRegistrationId);
    verifyConfiguredCapture(configuration, capture);
    FrozenInput frozen = FrozenInput.create(configuration, capture);
    AnalysisRunRequest request =
        requestTemplate(configuration, frozen).create(sourceRegistrationId);
    try (RunStoreHandle store = RunStoreBootstrap.open(configuration.runStore())) {
      AnalysisRunReference queued = RunStoreBootstrap.queueAnalysisRun(store, request);
      output.printf("runId=%s%n", queued.runId().value());
      output.printf("lifecycleState=%s%n", queued.lifecycleState());
    }
  }

  static SourceRegistrationReference captureConfiguredSource(
      RepositoryRunConfiguration configuration) {
    return new LocalGitCommitCaptureAdapter(
            configuration.captureWorkspace(), configuration.gitExecutable())
        .capture(
            new LocalGitCaptureRequestTemplate(
                    configuration.repositoryIdentity(),
                    configuration.capturePolicyRef(),
                    configuration.resourceBudgetRef())
                .create(configuration.repositoryPath(), configuration.commitId()));
  }

  static void verifyConfiguredCapture(
      RepositoryRunConfiguration configuration, RegisteredSourceCapture capture) {
    if (!configuration.repositoryIdentity().equals(capture.declaredRepositoryIdentity())
        || !configuration.commitId().equals(capture.commitId())) {
      throw failure("CAPTURE_IDENTITY_INVALID");
    }
  }

  static AnalysisRunRequestTemplate requestTemplate(
      RepositoryRunConfiguration configuration, FrozenInput frozen) {
    return new AnalysisRunRequestTemplate(
        frozen.reference(),
        configuration.profileBundleRef(),
        configuration.resourceBudgetRef(),
        configuration.toolchainRef(),
        configuration.schemaBundleRef(),
        configuration.promptBundleRef(),
        null,
        artifactReference(configuration.policyRegistry().reference()),
        configuration.candidateSeriesRef());
  }

  static void executeExportMaterialsState(
      RepositoryRunConfiguration configuration, Path outputState, PrintWriter output) {
    if (outputState == null) {
      throw failure("ARGUMENTS_INVALID");
    }
    ObjectNode old = readState(configuration.stateFile(), configuration.canonicalJson());
    AnalysisRunId sourceRunId = AnalysisRunId.parse(stateText(old, "runId"));
    LegacyFlowMaterialRunStateCodec.DiscoveredMaterialCheckpoint discovered =
        LegacyFlowMaterialRunStateCodec.discoverMaterialCheckpoint(
            configuration.runStore(), sourceRunId, configuration.canonicalJson());
    try (RunStoreHandle store = RunStoreBootstrap.open(configuration.runStore())) {
      CanonicalModuleArtifactStore modules = moduleArtifacts(configuration, store);
      CanonicalAnalysisStepArtifactStore steps = stepArtifacts(configuration, store);
      LegacyFlowMaterialRunStateCodec.exportReviewedFlowMaterials(
          configuration.stateFile(),
          outputState,
          configuration.baseConfigurationSha256().value(),
          steps,
          modules,
          discovered.reference(),
          configuration.materialProfile(),
          discovered.moduleVersion(),
          configuration.canonicalJson());
      BusinessMaterialBuildResult materials =
          LegacyFlowMaterialRunStateCodec.reopenFlowMaterials(
              outputState, modules, configuration.canonicalJson());
      output.printf("sourceRunId=%s%n", sourceRunId.value());
      output.printf("businessMaterialCount=%d%n", materials.materialSet().materials().size());
      output.printf("materialsStateFile=%s%n", outputState);
    }
  }

  static void executeActivitiesSample(
      RepositoryRunConfiguration configuration,
      String materialId,
      AnalysisRunId reuseFromModelBatchId,
      AnalysisRunId requestedRunId,
      PrintWriter output) {
    LegacyFlowMaterialRunStateCodec.SavedState state = loadFlowMaterialState(configuration);
    try (RunStoreHandle store = RunStoreBootstrap.open(configuration.runStore())) {
      CanonicalModuleArtifactStore modules = inputModuleArtifacts(configuration, store);
      SelectedSourceBasis verifiedBasis =
          verifyConfiguredMaterialSource(configuration, store, state);
      if (verifiedBasis != null && reuseFromModelBatchId != null) {
        requireConfiguredAnalysisSourceBasis(configuration, store, reuseFromModelBatchId);
      }
      ModelJobsConfiguration modelJobs = configuration.requireModelJobsForExecution();
      BusinessMaterialBuildResult materials =
          new org.sourceanalysis.app.analysis.interpretation.material
                  .BusinessMaterialCheckpointReader(modules)
              .reopen(state.materialsCheckpoint());
      BusinessMaterialBuildResult sample = exactSample(materials, materialId);
      AnalysisRunReference running =
          startModelBatch(
              store,
              state.sourceRunId(),
              artifactReference(configuration.policyRegistry().reference()),
              requestedRunId,
              verifiedBasis);
      try {
        validateReuseBatch(store, modelJobs, state, running.runId(), reuseFromModelBatchId);
        writeModelJobExecutionConfiguration(
            configuration,
            modelJobs,
            state,
            running.runId(),
            reuseFromModelBatchId,
            "MATERIAL_IDS",
            List.of(materialId),
            1);
        ModelJobExecutionConfiguration execution =
            modelJobExecutionConfiguration(
                modelJobs,
                running.runId(),
                reuseFromModelBatchId,
                configuration.activityReadingProfile());
        ActivityExplanationResult result =
            ActivityExplainer.forExecution(execution)
                .explain(new ExplainActivitiesRequest(sample, configuration.activityProfile(), 1));
        Path resultFile =
            writeSampleResult(modelJobs.outputDirectory(), running.runId(), materialId, result);
        AnalysisRunReference finished =
            RunStoreBootstrap.transitionAnalysisRun(
                store,
                running.runId(),
                AnalysisRunLifecycleState.RUNNING,
                AnalysisRunLifecycleState.FINISHED);
        output.printf("sourceRunId=%s%n", state.sourceRunId().value());
        output.printf("modelBatchId=%s%n", finished.runId().value());
        output.printf("activitySampleFile=%s%n", resultFile);
      } catch (RuntimeException failure) {
        markFailed(store, running.runId(), failure);
        throw failure;
      }
    }
  }

  static void executeActivities(
      RepositoryRunConfiguration configuration,
      AnalysisRunId reuseFromModelBatchId,
      AnalysisRunId requestedRunId,
      PrintWriter output) {
    executeActivities(configuration, reuseFromModelBatchId, null, null, requestedRunId, output);
  }

  static void executeActivities(
      RepositoryRunConfiguration configuration,
      AnalysisRunId reuseFromModelBatchId,
      AnalysisRunId retryFailedFromModelBatchId,
      String packetId,
      AnalysisRunId requestedRunId,
      PrintWriter output) {
    executeActivities(
        configuration,
        reuseFromModelBatchId,
        retryFailedFromModelBatchId,
        packetId,
        false,
        requestedRunId,
        output);
  }

  static void executeActivities(
      RepositoryRunConfiguration configuration,
      AnalysisRunId reuseFromModelBatchId,
      AnalysisRunId retryFailedFromModelBatchId,
      String packetId,
      boolean reuseOnly,
      AnalysisRunId requestedRunId,
      PrintWriter output) {
    if (reuseOnly) {
      if (reuseFromModelBatchId == null
          || retryFailedFromModelBatchId != null
          || packetId != null) {
        throw failure("ARGUMENTS_INVALID");
      }
      executeReuseOnlyActivities(configuration, reuseFromModelBatchId, requestedRunId, output);
      return;
    }
    if (SavedCodeReadingMaterialRunStateCodec.SCHEMA_VERSION.equals(materialStateSchema(configuration))) {
      executeCodeReadingActivities(
          configuration,
          reuseFromModelBatchId,
          retryFailedFromModelBatchId,
          packetId,
          requestedRunId,
          output);
      return;
    }
    if (retryFailedFromModelBatchId != null || packetId != null) {
      throw failure("STEP05_ACTIVITY_SCOPE_REQUIRES_STEP05_MATERIALS");
    }
    LegacyFlowMaterialRunStateCodec.SavedState state = loadFlowMaterialState(configuration);
    try (RunStoreHandle store = RunStoreBootstrap.open(configuration.runStore())) {
      CanonicalModuleArtifactStore inputModules = inputModuleArtifacts(configuration, store);
      CanonicalModuleArtifactStore outputModules = moduleArtifacts(configuration, store);
      SelectedSourceBasis verifiedBasis =
          verifyConfiguredMaterialSource(configuration, store, state);
      if (verifiedBasis != null && reuseFromModelBatchId != null) {
        requireConfiguredAnalysisSourceBasis(configuration, store, reuseFromModelBatchId);
      }
      ModelJobsConfiguration modelJobs = configuration.requireModelJobsForExecution();
      BusinessMaterialBuildResult materials =
          new org.sourceanalysis.app.analysis.interpretation.material
                  .BusinessMaterialCheckpointReader(inputModules)
              .reopen(state.materialsCheckpoint());
      java.util.concurrent.atomic.AtomicReference<ActivityExplanationResult> completedActivities =
          new java.util.concurrent.atomic.AtomicReference<>();
      RepositoryAnalysisRunCoordinator coordinator =
          RepositoryAnalysisRunCoordinator.configured(
              request -> {
                if (request.intent() != AnalysisExecutionIntent.EXPLAIN_ACTIVITIES
                    || request.exactMaterialId() != null) {
                  throw failure("ANALYSIS_EXECUTION_INTENT_INVALID");
                }
                validateReuseBatch(store, modelJobs, state, request.runId(), reuseFromModelBatchId);
                writeModelJobExecutionConfiguration(
                    configuration,
                    modelJobs,
                    state,
                    request.runId(),
                    reuseFromModelBatchId,
                    "ALL_MATERIALS",
                    List.of(),
                    configuration.maxMaterialsToStart());
                ModelJobExecutionConfiguration execution =
                    modelJobExecutionConfiguration(
                        modelJobs,
                        request.runId(),
                        reuseFromModelBatchId,
                        configuration.activityReadingProfile());
                ActivityExplanationResult activities =
                    ActivityExplainer.forExecution(outputModules, execution)
                        .explain(
                            new ExplainActivitiesRequest(
                                materials,
                                configuration.activityProfile(),
                                configuration.maxMaterialsToStart()));
                completedActivities.set(activities);
                return withSelectedSourceBasis(
                    new AnalysisRunOutput(
                        state.sourceRunId(),
                        state.materialsCheckpoint(),
                        activities.checkpoint(),
                        null,
                        null),
                    verifiedBasis);
              });
      LocalRepositoryAnalysisAgent agent = new LocalRepositoryAnalysisAgent(store, coordinator);
      AnalysisRunRequest sourceRequest =
          RunStoreBootstrap.reopenPersistedAnalysisRunRequest(store, state.sourceRunId()).request();
      AnalysisRunRequest batchRequest =
          verifiedBasis == null
              ? modelBatchRequest(
                  sourceRequest, artifactReference(configuration.policyRegistry().reference()))
              : modelBatchRequest(
                  sourceRequest,
                  verifiedBasis,
                  artifactReference(configuration.policyRegistry().reference()));
      AnalysisRunReference queued = queuedRun(store, agent, requestedRunId, batchRequest);
      AnalysisRunReference finished =
          agent.executeStep(
              new AnalysisStepExecutionRequest(
                  queued.runId(), AnalysisExecutionIntent.EXPLAIN_ACTIVITIES, null, null));
      ActivityExplanationResult activities = completedActivities.get();
      if (activities == null) {
        throw failure("ACTIVITY_EXPLANATION_RESULT_INVALID");
      }
      output.printf("sourceRunId=%s%n", state.sourceRunId().value());
      output.printf("modelBatchId=%s%n", finished.runId().value());
      output.printf("lifecycleState=%s%n", finished.lifecycleState());
      output.printf("activityCheckpoint=%s%n", activities.checkpoint().moduleReceiptId().value());
    }
  }

  private static void executeReuseOnlyActivities(
      RepositoryRunConfiguration configuration,
      AnalysisRunId reuseFromModelBatchId,
      AnalysisRunId requestedRunId,
      PrintWriter output) {
    if (!SavedCodeReadingMaterialRunStateCodec.SCHEMA_VERSION.equals(materialStateSchema(configuration))) {
      throw failure("STEP05_ACTIVITY_SCOPE_REQUIRES_STEP05_MATERIALS");
    }
    CodeReadingMaterialInput state =
        SavedCodeReadingMaterialRunStateCodec.load(configuration.stateFile(), configuration.canonicalJson());
    if (!state.materialProfile().equals(configuration.readingMaterialProfile())) {
      throw failure("MATERIALS_STATE_CONFIGURATION_MISMATCH");
    }
    try (RunStoreHandle store = RunStoreBootstrap.open(configuration.runStore())) {
      CanonicalAnalysisStepArtifactStore sourceSteps = inputStepArtifacts(configuration, store);
      CanonicalModuleArtifactStore outputModules = moduleArtifacts(configuration, store);
      SelectedSourceBasis verifiedBasis = verifyConfiguredCodeReadingSource(configuration, store, state);
      if (verifiedBasis != null) {
        requireConfiguredAnalysisSourceBasis(configuration, store, reuseFromModelBatchId);
      }
      ModelJobsConfiguration modelJobs = configuration.requireModelJobsForStorage();
      CodeReadingMaterialSet materials =
          SavedCodeReadingMaterialRunStateCodec.reopen(
              configuration.stateFile(), sourceSteps, configuration.canonicalJson());
      java.util.concurrent.atomic.AtomicReference<ActivityExplanationResult> completed =
          new java.util.concurrent.atomic.AtomicReference<>();
      RepositoryAnalysisRunCoordinator coordinator =
          RepositoryAnalysisRunCoordinator.configured(
              request -> {
                if (request.intent() != AnalysisExecutionIntent.EXPLAIN_ACTIVITIES
                    || request.exactMaterialId() != null) {
                  throw failure("ANALYSIS_EXECUTION_INTENT_INVALID");
                }
                validateCodeReadingReuseBatch(
                    store, modelJobs, state, request.runId(), reuseFromModelBatchId);
                AnalysisRunOutput sourceOutput =
                    RunStoreBootstrap.reopenAnalysisRunOutput(store, reuseFromModelBatchId)
                        .orElseThrow(() -> failure("MODEL_REUSE_SOURCE_OUTPUT_MISSING"));
                if (!sourceOutput.hasActivityCheckpoint()
                    || !state
                        .readingMaterialCheckpoint()
                        .equals(sourceOutput.readingMaterialCheckpoint())) {
                  throw failure("MODEL_REUSE_MATERIALS_MISMATCH");
                }
                ActivityExplanationResult sourceActivities =
                    new ActivityExplanationCheckpointReader(
                            activityInputModuleArtifacts(
                                configuration, store, reuseFromModelBatchId))
                        .reopen(sourceOutput.activityCheckpoint());
                writeCodeReadingReuseOnlyModelJobExecutionConfiguration(
                    configuration, modelJobs, state, request.runId(), reuseFromModelBatchId);
                ActivityExplanationResult unpersisted =
                    reuseOnlyHistoricalActivities(
                        configuration,
                        store,
                        modelJobs,
                        state,
                        materials,
                        reuseFromModelBatchId,
                        sourceOutput,
                        sourceActivities);
                List<ActivityPacketCompletion> packetCompletion =
                    unpersisted
                        .packetCompletion()
                        .orElseThrow(() -> failure("ACTIVITY_PACKET_COMPLETION_NOT_READY"));
                org.sourceanalysis.app.artifact.ModulePublicationReference checkpoint =
                    activityCheckpointPublisher(configuration, outputModules)
                        .publishStep05(
                            request.runId(),
                            state.readingMaterialCheckpoint(),
                            sourceSteps,
                            artifactControls(
                                RunStoreBootstrap.reopenPersistedAnalysisRunRequest(
                                        store, request.runId())
                                    .request()),
                            materials,
                            unpersisted.reviewedActivities(),
                            unpersisted.coverage(),
                            unpersisted.unexplainedActivityEntries(),
                            packetCompletion);
                ActivityExplanationResult activities =
                    new ActivityExplanationResult(
                        unpersisted.reviewedActivities(),
                        unpersisted.coverage(),
                        unpersisted.unexplainedActivityEntries(),
                        packetCompletion,
                        checkpoint);
                writeCodeReadingActivityBatchResult(
                    configuration,
                    modelJobs,
                    state,
                    request.runId(),
                    materials,
                    activities,
                    Set.of(),
                    reuseFromModelBatchId,
                    sourceOutput.activityCheckpoint());
                reportPacketCompletion(output, packetCompletion);
                completed.set(activities);
                return withSelectedSourceBasis(
                    AnalysisRunOutput.codeReadingActivities(
                        state.sourceRunId(),
                        state.readingMaterialCheckpoint(),
                        checkpoint,
                        step05ActivityBatchComplete(
                            materials.coverage(), activities.coverage(), packetCompletion)),
                    verifiedBasis);
              });
      LocalRepositoryAnalysisAgent agent = new LocalRepositoryAnalysisAgent(store, coordinator);
      AnalysisRunRequest sourceRequest =
          RunStoreBootstrap.reopenPersistedAnalysisRunRequest(store, state.sourceRunId()).request();
      AnalysisRunRequest batchRequest =
          verifiedBasis == null
              ? modelBatchRequest(
                  sourceRequest, artifactReference(configuration.policyRegistry().reference()))
              : modelBatchRequest(
                  sourceRequest,
                  verifiedBasis,
                  artifactReference(configuration.policyRegistry().reference()));
      AnalysisRunReference queued = queuedRun(store, agent, requestedRunId, batchRequest);
      AnalysisRunReference finished =
          agent.executeStep(
              new AnalysisStepExecutionRequest(
                  queued.runId(), AnalysisExecutionIntent.EXPLAIN_ACTIVITIES, null, null));
      ActivityExplanationResult activities = completed.get();
      if (activities == null) {
        throw failure("ACTIVITY_EXPLANATION_RESULT_INVALID");
      }
      output.printf("sourceRunId=%s%n", state.sourceRunId().value());
      output.printf("modelBatchId=%s%n", finished.runId().value());
      output.printf("lifecycleState=%s%n", finished.lifecycleState());
      output.printf("activityCheckpoint=%s%n", activities.checkpoint().moduleReceiptId().value());
      output.printf("selectedPacketCount=%d%n", materials.packets().size());
      output.printf(
          "activityBatchResult=%s%n", step05ActivityBatchResultPath(modelJobs, finished.runId()));
      if (finished.lifecycleState() == AnalysisRunLifecycleState.FAILED) {
        throw failure("ACTIVITY_BATCH_PARTIAL");
      }
    }
  }

  private static ActivityExplanationResult reuseOnlyHistoricalActivities(
      RepositoryRunConfiguration configuration,
      RunStoreHandle store,
      ModelJobsConfiguration modelJobs,
      CodeReadingMaterialInput materialsState,
      CodeReadingMaterialSet materials,
      AnalysisRunId sourceBatchId,
      AnalysisRunOutput sourceOutput,
      ActivityExplanationResult sourceActivities) {
    return reuseOnlyHistoricalActivities(
        configuration,
        store,
        modelJobs,
        materialsState,
        materials,
        sourceBatchId,
        sourceOutput,
        sourceActivities,
        new java.util.HashSet<>());
  }

  private static ActivityExplanationResult reuseOnlyHistoricalActivities(
      RepositoryRunConfiguration configuration,
      RunStoreHandle store,
      ModelJobsConfiguration modelJobs,
      CodeReadingMaterialInput materialsState,
      CodeReadingMaterialSet materials,
      AnalysisRunId sourceBatchId,
      AnalysisRunOutput sourceOutput,
      ActivityExplanationResult sourceActivities,
      Set<AnalysisRunId> visited) {
    AnalysisRunId verifiedBatchId = sourceBatchId;
    AnalysisRunOutput verifiedOutput = sourceOutput;
    ActivityExplanationResult verifiedActivities = sourceActivities;
    if (!visited.add(sourceBatchId)) {
      throw failure("ACTIVITY_BATCH_RESULT_ADOPTION_INVALID");
    }
    while (true) {
      java.util.Optional<SavedActivityBatchAdoption> adoption =
          readCodeReadingActivityBatchAdoption(
              modelJobs, materialsState, verifiedBatchId, verifiedOutput, verifiedActivities);
      if (adoption.isEmpty()) {
        break;
      }
      SavedActivityBatchAdoption declared = adoption.orElseThrow();
      if (!visited.add(declared.modelBatchId())) {
        throw failure("ACTIVITY_BATCH_RESULT_ADOPTION_INVALID");
      }
      validateCodeReadingReuseBatch(
          store, modelJobs, materialsState, verifiedBatchId, declared.modelBatchId());
      AnalysisRunOutput originOutput =
          RunStoreBootstrap.reopenAnalysisRunOutput(store, declared.modelBatchId())
              .orElseThrow(() -> failure("MODEL_REUSE_SOURCE_OUTPUT_MISSING"));
      if (!originOutput.hasActivityCheckpoint()
          || !materialsState
              .readingMaterialCheckpoint()
              .equals(originOutput.readingMaterialCheckpoint())
          || !declared.activityCheckpoint().equals(originOutput.activityCheckpoint())) {
        throw failure("ACTIVITY_BATCH_RESULT_ADOPTION_INVALID");
      }
      ActivityExplanationResult originActivities =
          new ActivityExplanationCheckpointReader(
                  activityInputModuleArtifacts(configuration, store, declared.modelBatchId()))
              .reopen(originOutput.activityCheckpoint());
      requireUnchangedAdoptedActivities(sourceActivities, originActivities);
      verifiedBatchId = declared.modelBatchId();
      verifiedOutput = originOutput;
      verifiedActivities = originActivities;
    }
    java.util.Optional<SavedActivityBatchCarryForward> carry =
        readStep05ActivityBatchCarryForward(
            modelJobs, materialsState, verifiedBatchId, verifiedOutput, verifiedActivities);
    ActivityExplanationResult audited =
        carry.isPresent()
            ? auditCarriedCodeReadingActivities(
                configuration,
                store,
                modelJobs,
                materialsState,
                materials,
                verifiedBatchId,
                verifiedActivities,
                carry.orElseThrow(),
                visited)
            : ActivityExplainer.reuseHistoricalActivities(
                modelJobs.journalDirectory(), materials, verifiedActivities, verifiedBatchId);
    List<ActivityPacketCompletion> completion =
        audited
            .packetCompletion()
            .orElseThrow(() -> failure("ACTIVITY_PACKET_COMPLETION_NOT_READY"));
    return new ActivityExplanationResult(
        sourceActivities.reviewedActivities(),
        sourceActivities.coverage(),
        sourceActivities.unexplainedActivityEntries(),
        completion,
        sourceActivities.checkpoint());
  }

  private static ActivityExplanationResult auditCarriedCodeReadingActivities(
      RepositoryRunConfiguration configuration,
      RunStoreHandle store,
      ModelJobsConfiguration modelJobs,
      CodeReadingMaterialInput materialsState,
      CodeReadingMaterialSet materials,
      AnalysisRunId batchId,
      ActivityExplanationResult batchActivities,
      SavedActivityBatchCarryForward carry,
      Set<AnalysisRunId> visited) {
    validateCodeReadingReuseBatch(store, modelJobs, materialsState, batchId, carry.modelBatchId());
    AnalysisRunOutput originOutput =
        RunStoreBootstrap.reopenAnalysisRunOutput(store, carry.modelBatchId())
            .orElseThrow(() -> failure("ACTIVITY_BATCH_RESULT_ADOPTION_INVALID"));
    if (!originOutput.hasActivityCheckpoint()
        || !materialsState
            .readingMaterialCheckpoint()
            .equals(originOutput.readingMaterialCheckpoint())
        || !carry.activityCheckpoint().equals(originOutput.activityCheckpoint())) {
      throw failure("ACTIVITY_BATCH_RESULT_ADOPTION_INVALID");
    }
    ActivityExplanationResult originActivities =
        new ActivityExplanationCheckpointReader(
                activityInputModuleArtifacts(configuration, store, carry.modelBatchId()))
            .reopen(originOutput.activityCheckpoint());
    ActivityExplanationResult auditedOrigin =
        reuseOnlyHistoricalActivities(
            configuration,
            store,
            modelJobs,
            materialsState,
            materials,
            carry.modelBatchId(),
            originOutput,
            originActivities,
            visited);
    requireUnselectedPacketRecords(materials.coverage(), auditedOrigin, carry.selectedPacketIds());
    requireUnchangedCarriedActivities(
        materials.coverage(), batchActivities, auditedOrigin, carry.selectedPacketIds());
    ActivityExplanationResult auditedNew =
        ActivityExplainer.reuseHistoricalActivities(
            modelJobs.journalDirectory(), materials, batchActivities, batchId);
    Map<String, ActivityPacketCompletion> originByPacket = new LinkedHashMap<>();
    auditedOrigin
        .packetCompletion()
        .orElseThrow()
        .forEach(item -> originByPacket.put(item.packetId(), item));
    List<ActivityPacketCompletion> combined =
        auditedNew.packetCompletion().orElseThrow().stream()
            .map(
                item ->
                    carry.selectedPacketIds().contains(item.packetId())
                        ? item
                        : originByPacket.get(item.packetId()))
            .toList();
    if (combined.stream().anyMatch(Objects::isNull)
        || !sameCodeReadingPacketCompletion(
            JSON.valueToTree(combined), batchActivities.packetCompletion().orElseThrow())) {
      throw failure("ACTIVITY_BATCH_RESULT_ADOPTION_INVALID");
    }
    return new ActivityExplanationResult(
        batchActivities.reviewedActivities(),
        batchActivities.coverage(),
        batchActivities.unexplainedActivityEntries(),
        combined,
        batchActivities.checkpoint());
  }

  static void requireUnchangedCarriedActivities(
      List<CodeReadingMaterialSet.EntryCoverage> materialCoverage,
      ActivityExplanationResult selected,
      ActivityExplanationResult origin,
      Set<String> selectedPacketIds) {
    Set<String> carriedEntryIds =
        materialCoverage.stream()
            .filter(entry -> entry.packetIds().stream().noneMatch(selectedPacketIds::contains))
            .map(CodeReadingMaterialSet.EntryCoverage::entryId)
            .collect(java.util.stream.Collectors.toSet());
    if (!sameCarriedRecords(
            selected.reviewedActivities().stream()
                .filter(item -> !selectedPacketIds.contains(item.materialId()))
                .toList(),
            origin.reviewedActivities().stream()
                .filter(item -> !selectedPacketIds.contains(item.materialId()))
                .toList(),
            ReviewedActivity::activityId)
        || !sameCarriedRecords(
            selected.unexplainedActivityEntries().stream()
                .filter(item -> !selectedPacketIds.contains(item.materialId()))
                .toList(),
            origin.unexplainedActivityEntries().stream()
                .filter(item -> !selectedPacketIds.contains(item.materialId()))
                .toList(),
            item -> List.of(item.materialId(), item.entryId()))
        || !sameCarriedRecords(
            selected.coverage().stream()
                .filter(item -> carriedEntryIds.contains(item.entryId()))
                .toList(),
            origin.coverage().stream()
                .filter(item -> carriedEntryIds.contains(item.entryId()))
                .toList(),
            ActivityEntryCoverage::entryId)) {
      throw failure("ACTIVITY_BATCH_RESULT_ADOPTION_INVALID");
    }
  }

  private static <T> boolean sameCarriedRecords(
      List<T> selected, List<T> origin, Function<T, ?> identity) {
    Map<Object, T> selectedById = new HashMap<>();
    Map<Object, T> originById = new HashMap<>();
    for (T item : selected) {
      if (selectedById.putIfAbsent(identity.apply(item), item) != null) {
        return false;
      }
    }
    for (T item : origin) {
      if (originById.putIfAbsent(identity.apply(item), item) != null) {
        return false;
      }
    }
    return selectedById.equals(originById);
  }

  private static java.util.Optional<SavedActivityBatchAdoption> readCodeReadingActivityBatchAdoption(
      ModelJobsConfiguration modelJobs,
      CodeReadingMaterialInput materialsState,
      AnalysisRunId batchId,
      AnalysisRunOutput output,
      ActivityExplanationResult activities) {
    Path path = step05ActivityBatchResultPath(modelJobs, batchId);
    try {
      ObjectNode execution = readModelJobExecutionConfiguration(modelJobs, batchId);
      requireCodeReadingModelJobExecutionConfiguration(execution);
      boolean reuseOnly =
          "REUSE_ONLY".equals(stateText(stateObject(execution, "executionScope"), "mode"));
      if (!Files.exists(path, LinkOption.NOFOLLOW_LINKS)) {
        if (reuseOnly
            || expectsMixedCodeReadingActivityRecord(
                execution, activities.packetCompletion().map(List::size).orElse(0))) {
          throw failure("ACTIVITY_BATCH_RESULT_ADOPTION_INVALID");
        }
        return java.util.Optional.empty();
      }
    } catch (SecurityException invalid) {
      throw failure("ACTIVITY_BATCH_RESULT_ADOPTION_INVALID", invalid);
    }
    try {
      ObjectNode record = readState(path, new CanonicalJsonCodec());
      String schemaVersion = stateText(record, "schemaVersion");
      ObjectNode execution = readModelJobExecutionConfiguration(modelJobs, batchId);
      requireCodeReadingModelJobExecutionConfiguration(execution);
      if (expectsMixedCodeReadingActivityRecord(
              execution, activities.packetCompletion().map(List::size).orElse(0))
          != "activity-batch-result-v3".equals(schemaVersion)) {
        throw failure("ACTIVITY_BATCH_RESULT_ADOPTION_INVALID");
      }
      if ("activity-batch-result-v1".equals(schemaVersion)) {
        requireStateFields(
            record,
            Set.of(
                "activityCheckpoint",
                "analyzedEntryCount",
                "modelBatchId",
                "readingMaterialCheckpoint",
                "schemaVersion",
                "selectedPacketCount",
                "sourceRunId",
                "totalPacketCount",
                "unprocessedEntries",
                "unprocessedEntryCount"));
        requireCodeReadingActivityBatchIdentity(record, materialsState, batchId, output);
        requireCodeReadingActivityBatchSummary(record);
        if ("REUSE_ONLY".equals(stateText(stateObject(execution, "executionScope"), "mode"))) {
          throw failure("ACTIVITY_BATCH_RESULT_ADOPTION_INVALID");
        }
        return java.util.Optional.empty();
      }
      if (!"activity-batch-result-v2".equals(schemaVersion)) {
        if ("activity-batch-result-v3".equals(schemaVersion)) {
          requireCodeReadingActivityBatchIdentity(record, materialsState, batchId, output);
          requireCodeReadingActivityBatchSummary(record);
          if (!sameCodeReadingPacketCompletion(
              record.path("packetCompletion"), activities.packetCompletion().orElseThrow())) {
            throw failure("ACTIVITY_BATCH_RESULT_ADOPTION_INVALID");
          }
          if ("REUSE_ONLY".equals(stateText(stateObject(execution, "executionScope"), "mode"))) {
            throw failure("ACTIVITY_BATCH_RESULT_ADOPTION_INVALID");
          }
          return java.util.Optional.empty();
        }
        throw failure("ACTIVITY_BATCH_RESULT_ADOPTION_INVALID");
      }
      requireStateFields(
          record,
          Set.of(
              "activityCheckpoint",
              "adoptedActivityCheckpoint",
              "adoptedFromModelBatchId",
              "analyzedEntryCount",
              "modelBatchId",
              "packetCompletion",
              "readingMaterialCheckpoint",
              "schemaVersion",
              "selectedPacketCount",
              "sourceRunId",
              "totalPacketCount",
              "unprocessedEntries",
              "unprocessedEntryCount"));
      requireCodeReadingActivityBatchIdentity(record, materialsState, batchId, output);
      requireCodeReadingActivityBatchSummary(record);
      if (!sameCodeReadingPacketCompletion(
          record.path("packetCompletion"), activities.packetCompletion().orElseThrow())) {
        throw failure("ACTIVITY_BATCH_RESULT_ADOPTION_INVALID");
      }
      if (record.path("adoptedFromModelBatchId").isNull()
          && record.path("adoptedActivityCheckpoint").isNull()) {
        if ("REUSE_ONLY".equals(stateText(stateObject(execution, "executionScope"), "mode"))) {
          throw failure("ACTIVITY_BATCH_RESULT_ADOPTION_INVALID");
        }
        return java.util.Optional.empty();
      }
      AnalysisRunId adoptedFrom = AnalysisRunId.parse(stateText(record, "adoptedFromModelBatchId"));
      org.sourceanalysis.app.artifact.ModulePublicationReference adoptedCheckpoint =
          LegacyFlowMaterialRunStateCodec.loadCheckpoint(stateObject(record, "adoptedActivityCheckpoint"));
      return java.util.Optional.of(new SavedActivityBatchAdoption(adoptedFrom, adoptedCheckpoint));
    } catch (LauncherException invalid) {
      if ("ACTIVITY_BATCH_RESULT_ADOPTION_INVALID".equals(invalid.code())) {
        throw invalid;
      }
      throw failure("ACTIVITY_BATCH_RESULT_ADOPTION_INVALID", invalid);
    } catch (RuntimeException invalid) {
      throw failure("ACTIVITY_BATCH_RESULT_ADOPTION_INVALID", invalid);
    }
  }

  private static java.util.Optional<SavedActivityBatchCarryForward>
      readStep05ActivityBatchCarryForward(
          ModelJobsConfiguration modelJobs,
          CodeReadingMaterialInput materialsState,
          AnalysisRunId batchId,
          AnalysisRunOutput output,
          ActivityExplanationResult activities) {
    Path path = step05ActivityBatchResultPath(modelJobs, batchId);
    if (!Files.exists(path, LinkOption.NOFOLLOW_LINKS)) {
      ObjectNode execution = readModelJobExecutionConfiguration(modelJobs, batchId);
      requireCodeReadingModelJobExecutionConfiguration(execution);
      if (expectsMixedCodeReadingActivityRecord(
          execution, activities.packetCompletion().map(List::size).orElse(0))) {
        throw failure("ACTIVITY_BATCH_RESULT_ADOPTION_INVALID");
      }
      return java.util.Optional.empty();
    }
    try {
      ObjectNode record = readState(path, new CanonicalJsonCodec());
      if (!"activity-batch-result-v3".equals(stateText(record, "schemaVersion"))) {
        return java.util.Optional.empty();
      }
      requireStateFields(
          record,
          Set.of(
              "activityCheckpoint",
              "adoptedActivityCheckpoint",
              "adoptedFromModelBatchId",
              "analyzedEntryCount",
              "carriedActivityCheckpoint",
              "carriedFromModelBatchId",
              "modelBatchId",
              "packetCompletion",
              "readingMaterialCheckpoint",
              "schemaVersion",
              "selectedPacketCount",
              "selectedPacketIds",
              "sourceRunId",
              "totalPacketCount",
              "unprocessedEntries",
              "unprocessedEntryCount"));
      requireCodeReadingActivityBatchIdentity(record, materialsState, batchId, output);
      requireCodeReadingActivityBatchSummary(record);
      if (!record.path("adoptedFromModelBatchId").isNull()
          || !record.path("adoptedActivityCheckpoint").isNull()
          || !sameCodeReadingPacketCompletion(
              record.path("packetCompletion"), activities.packetCompletion().orElseThrow())) {
        throw failure("ACTIVITY_BATCH_RESULT_ADOPTION_INVALID");
      }
      JsonNode selected = record.path("selectedPacketIds");
      if (!selected.isArray()
          || selected.isEmpty()
          || selected.size() != record.path("selectedPacketCount").intValue()
          || selected.size() >= record.path("totalPacketCount").intValue()) {
        throw failure("ACTIVITY_BATCH_RESULT_ADOPTION_INVALID");
      }
      Set<String> selectedIds = new HashSet<>();
      selected.forEach(
          item -> {
            if (!item.isTextual() || !selectedIds.add(item.textValue())) {
              throw failure("ACTIVITY_BATCH_RESULT_ADOPTION_INVALID");
            }
          });
      if (!activities.packetCompletion().orElseThrow().stream()
          .map(ActivityPacketCompletion::packetId)
          .collect(java.util.stream.Collectors.toSet())
          .containsAll(selectedIds)) {
        throw failure("ACTIVITY_BATCH_RESULT_ADOPTION_INVALID");
      }
      ObjectNode execution = readModelJobExecutionConfiguration(modelJobs, batchId);
      requireCodeReadingModelJobExecutionConfiguration(execution);
      ObjectNode scope = stateObject(execution, "executionScope");
      Set<String> scopedPacketIds = new HashSet<>();
      JsonNode scoped = scope.path("packetIds");
      if (!scoped.isArray()) {
        throw failure("ACTIVITY_BATCH_RESULT_ADOPTION_INVALID");
      }
      scoped.forEach(
          item -> {
            if (!item.isTextual() || !scopedPacketIds.add(item.textValue())) {
              throw failure("ACTIVITY_BATCH_RESULT_ADOPTION_INVALID");
            }
          });
      if (!"SELECTED_CODE_READING_PACKETS".equals(stateText(scope, "mode"))
          || !selectedIds.equals(scopedPacketIds)
          || !stateText(record, "carriedFromModelBatchId")
              .equals(stateText(execution, "reuseFromModelBatchId"))
          || execution.path("retryFailedFromModelBatchId").isNull()) {
        throw failure("ACTIVITY_BATCH_RESULT_ADOPTION_INVALID");
      }
      return java.util.Optional.of(
          new SavedActivityBatchCarryForward(
              AnalysisRunId.parse(stateText(record, "carriedFromModelBatchId")),
              LegacyFlowMaterialRunStateCodec.loadCheckpoint(stateObject(record, "carriedActivityCheckpoint")),
              Set.copyOf(selectedIds)));
    } catch (RuntimeException invalid) {
      throw failure("ACTIVITY_BATCH_RESULT_ADOPTION_INVALID", invalid);
    }
  }

  private static boolean expectsMixedCodeReadingActivityRecord(ObjectNode execution, int totalPacketCount) {
    if (!STEP05_MODEL_JOB_EXECUTION_CONFIGURATION_SCHEMA.equals(
            stateText(execution, "schemaVersion"))
        || execution.path("reuseFromModelBatchId").isNull()
        || execution.path("retryFailedFromModelBatchId").isNull()) {
      return false;
    }
    ObjectNode scope = stateObject(execution, "executionScope");
    JsonNode packetIds = scope.path("packetIds");
    return "SELECTED_CODE_READING_PACKETS".equals(stateText(scope, "mode"))
        && packetIds.isArray()
        && !packetIds.isEmpty()
        && packetIds.size() < totalPacketCount;
  }

  private static void requireCodeReadingActivityBatchIdentity(
      ObjectNode record,
      CodeReadingMaterialInput materialsState,
      AnalysisRunId batchId,
      AnalysisRunOutput output) {
    if (!batchId.value().equals(stateText(record, "modelBatchId"))
        || !materialsState.sourceRunId().value().equals(stateText(record, "sourceRunId"))
        || !materialsState
            .readingMaterialCheckpoint()
            .equals(
                SavedCodeReadingMaterialRunStateCodec.loadCheckpoint(
                    stateObject(record, "readingMaterialCheckpoint")))
        || !output
            .activityCheckpoint()
            .equals(
                LegacyFlowMaterialRunStateCodec.loadCheckpoint(stateObject(record, "activityCheckpoint")))) {
      throw failure("ACTIVITY_BATCH_RESULT_ADOPTION_INVALID");
    }
  }

  private static void requireCodeReadingActivityBatchSummary(ObjectNode record) {
    for (String field :
        List.of(
            "totalPacketCount",
            "selectedPacketCount",
            "analyzedEntryCount",
            "unprocessedEntryCount")) {
      JsonNode value = record.path(field);
      if (!value.isIntegralNumber() || !value.canConvertToInt() || value.intValue() < 0) {
        throw failure("ACTIVITY_BATCH_RESULT_ADOPTION_INVALID");
      }
    }
    JsonNode unprocessed = record.path("unprocessedEntries");
    if (!unprocessed.isArray()
        || unprocessed.size() != record.path("unprocessedEntryCount").intValue()
        || record.path("selectedPacketCount").intValue()
            > record.path("totalPacketCount").intValue()) {
      throw failure("ACTIVITY_BATCH_RESULT_ADOPTION_INVALID");
    }
  }

  private static boolean sameCodeReadingPacketCompletion(
      JsonNode saved, List<ActivityPacketCompletion> published) {
    if (!saved.isArray() || saved.size() != published.size()) {
      return false;
    }
    Map<String, JsonNode> expected = new HashMap<>();
    for (ActivityPacketCompletion completion : published) {
      if (expected.put(completion.packetId(), JSON.valueToTree(completion)) != null) {
        return false;
      }
    }
    Set<String> seen = new HashSet<>();
    for (JsonNode item : saved) {
      JsonNode packetId = item.path("packetId");
      if (!packetId.isTextual()
          || !seen.add(packetId.textValue())
          || !item.equals(expected.get(packetId.textValue()))) {
        return false;
      }
    }
    return true;
  }

  private static void requireUnchangedAdoptedActivities(
      ActivityExplanationResult selected, ActivityExplanationResult origin) {
    if (!selected.reviewedActivities().equals(origin.reviewedActivities())
        || !selected.coverage().equals(origin.coverage())
        || !selected.unexplainedActivityEntries().equals(origin.unexplainedActivityEntries())) {
      throw failure("ACTIVITY_BATCH_RESULT_ADOPTION_INVALID");
    }
  }

  private record SavedActivityBatchAdoption(
      AnalysisRunId modelBatchId,
      org.sourceanalysis.app.artifact.ModulePublicationReference activityCheckpoint) {}

  private record SavedActivityBatchCarryForward(
      AnalysisRunId modelBatchId,
      org.sourceanalysis.app.artifact.ModulePublicationReference activityCheckpoint,
      Set<String> selectedPacketIds) {}

  static void requireMixedOnlineRetryScope(
      Set<String> executing,
      Set<String> ownPrivatePacketIds,
      ActivityExplanationResult auditedSource) {
    Map<String, ActivityPacketCompletion> byPacket = new HashMap<>();
    for (ActivityPacketCompletion completion :
        auditedSource
            .packetCompletion()
            .orElseThrow(() -> failure("ACTIVITY_MIXED_ONLINE_REUSE_UNSUPPORTED"))) {
      if (byPacket.putIfAbsent(completion.packetId(), completion) != null) {
        throw failure("ACTIVITY_MIXED_ONLINE_REUSE_UNSUPPORTED");
      }
    }
    for (String packetId : executing) {
      ActivityPacketCompletion completion = byPacket.get(packetId);
      if (completion == null
          || completion.completion() == ActivityPacketCompletion.Completion.COMPLETE) {
        throw failure("ACTIVITY_MIXED_ONLINE_REUSE_UNSUPPORTED");
      }
      if (!ownPrivatePacketIds.contains(packetId)
          && (!completion.completedSliceKeys().isEmpty()
              || auditedSource.reviewedActivities().stream()
                  .anyMatch(activity -> packetId.equals(activity.materialId()))
              || auditedSource.unexplainedActivityEntries().stream()
                  .anyMatch(entry -> packetId.equals(entry.materialId())))) {
        // This mixed source does not own the packet's private stages. Re-executing it would
        // silently discard reviewed content carried from an older batch.
        throw failure("ACTIVITY_MIXED_ONLINE_REUSE_UNSUPPORTED");
      }
    }
  }

  private static void requireCodeReadingBatchSource(RepositoryRunConfiguration configuration,
      RunStoreHandle store, CodeReadingMaterialInput input, AnalysisRunId batch) {
    if (input.verifiedSourceBasis() == null) requireConfiguredAnalysisSourceBasis(configuration, store, batch);
    else requireSavedAnalysisRunBasis(input.verifiedSourceBasis(), store, new java.util.HashSet<>(), batch);
  }

  private static AnalysisRunOutput codeReadingActivityOutput(CodeReadingMaterialInput input,
      AnalysisRunId source, AnalysisStepPublicationReference material,
      org.sourceanalysis.app.artifact.ModulePublicationReference activity, boolean complete) {
    return input.verifiedSourceBasis() == null ? AnalysisRunOutput.codeReadingActivities(source, material, activity, complete)
        : AnalysisRunOutput.codeReadingActivities(input.verifiedSourceBasis(), source, material, activity, complete);
  }

  private static void executeActivityContinuation(
      RepositoryRunConfiguration configuration, Arguments arguments, PrintWriter output) {
    ObjectNode declaration = readActivityRecoveryObject(arguments.activityContinuation());
    String operation = stateText(declaration, "operation");
    String target = stateText(declaration, "target");
    if (!Set.of("PREPARE", "EXECUTE", "REOPEN").contains(operation)) {
      throw failure("ACTIVITY_CONTINUATION_OPERATION_INVALID");
    }
    if ("CUMULATIVE".equals(target)) {
      executeActivityCumulative(configuration, arguments, declaration, operation, output);
      return;
    }
    if ("READING_CAMPAIGN".equals(target)) {
      executeContinuationReadingCampaign(configuration, arguments, declaration, operation, output);
      return;
    }
    var fields = new HashSet<>(Set.of("operation", "target", "originalRun", "originalConfiguration", "packetId"));
    String preparedReceipt = "PREPARE".equals(operation) ? null : activityRecoveryDigest(declaration, "preparedSha256");
    if (preparedReceipt != null) fields.add("preparedSha256");
    if ("REOPEN".equals(operation)) fields.add("destinationRun");
    switch (target) {
      case "NEXT_SELECTION" -> fields.add("planJobKey");
      case "SLICE" -> fields.addAll(Set.of("planJobKey", "sliceKey"));
      case "CAPTURED_REVIEW" -> {
        fields.addAll(Set.of("draftReservationId", "draftSha256", "reviewReservationId", "reviewSha256"));
        if (declaration.has("childCaptureDirectory")) fields.add("childCaptureDirectory");
        if (declaration.has("reviewChildCaptureDirectory")) {
          fields.addAll(Set.of("reviewChildCaptureDirectory", "reviewChildCaptureReceipt"));
        }
      }
      default -> throw failure("ACTIVITY_CONTINUATION_TARGET_INVALID");
    }
    if (Set.of("NEXT_SELECTION", "SLICE").contains(target) && declaration.has("priorSelection")) {
      fields.add("priorSelection");
    }
    if ("NEXT_SELECTION".equals(target) && declaration.has("bodyOrder")) fields.add("bodyOrder");
    if ("NEXT_SELECTION".equals(target) && declaration.has("failedSelectionReservationId")) {
      fields.add("failedSelectionReservationId");
    }
    if ("NEXT_SELECTION".equals(target) && declaration.has("repartitionSliceKey")) {
      fields.add("repartitionSliceKey");
    }
    requireFields(declaration, fields);
    var bodyOrder = activitySelectionBodyOrder(declaration);
    String failedReservation = activityFailedSelectionReservation(declaration);
    String repartitionSlice = activityCapacityRepartitionSlice(declaration);
    var destinationJobs = configuration.requireModelJobsForStorage();
    var destinationProvider = destinationJobs.requireCurrentSerialCodexProvider();
    if (!Set.of("default", "fast").contains(destinationProvider.serviceTier())) {
      throw failure("ACTIVITY_CONTINUATION_PROVIDER_TIER_REQUIRED");
    }
    var original = RepositoryRunConfiguration.load(argumentPath(stateText(declaration, "originalConfiguration")));
    var originalRun = AnalysisRunId.parse(stateText(declaration, "originalRun"));
    var originalJobs = original.requireModelJobsForStorage();
    requireContinuationJournal(destinationJobs, originalJobs);
    CodeReadingMaterialInput state = loadCodeReadingInput(
        configuration, arguments.materialRunId(), arguments.technicalConfiguration());
    requireSharedReadingBudget(destinationJobs, state);
    var frozen = authenticateActivityContinuationOriginal(configuration, original, state, originalRun);
    var originStage = new PrivateModelJobResultStore(originalJobs.journalDirectory(), originalRun, "activity");
    var originProviderStore = new PrivateModelJobResultStore(
        originalJobs.journalDirectory(), originalRun, "configured-reading");
    var budget = reopenSharedReadingBudget(originProviderStore, originalJobs.readingBudget());
    var dispatchBudget = reopenSharedReadingBudget(originProviderStore, destinationJobs.readingBudget());
    originProviderStore.verifyOntologyReadingBudgetContinuation(budget, dispatchBudget);
    var packet = state.authenticatedMaterials().packets().stream()
        .filter(item -> item.packetId().equals(declaration.path("packetId").asText()))
        .findFirst().orElseThrow(() -> failure("ACTIVITY_CONTINUATION_PACKET_MISSING"));
    var scope = stateObject(frozen, "executionScope");
    if (!"ALL_CODE_READING_PACKETS".equals(scope.path("mode").asText())
        && (!"SELECTED_CODE_READING_PACKETS".equals(scope.path("mode").asText())
            || java.util.stream.StreamSupport.stream(scope.path("packetIds").spliterator(), false)
                .noneMatch(item -> packet.packetId().equals(item.asText())))) {
      throw failure("ACTIVITY_CONTINUATION_PACKET_OUTSIDE_SOURCE");
    }
    var codec = configuration.canonicalJson();
    ObjectNode intent = declaration.deepCopy();
    intent.remove(List.of("operation", "destinationRun", "preparedSha256"));
    if (Set.of("NEXT_SELECTION", "SLICE").contains(target)) {
      intent.put("originalConfiguration", argumentPath(stateText(intent, "originalConfiguration")).toString());
    }
    var receipt = JsonNodeFactory.instance.objectNode()
        .put("schemaVersion", "activity-exact-continuation-preparation")
        .put("target", target).put("originalRun", originalRun.value())
        .put("materialRun", state.sourceRunId().value()).put("materialBasisSha256", state.materialBasisSha256())
        .put("originalFreezeSha256", sha256(codec.encodeCanonical(frozen).copyToByteArray()))
        .put("providerTier", destinationProvider.serviceTier()).put("cohortId", dispatchBudget.cohortId());
    receipt.set("intent", intent);
    if (Set.of("NEXT_SELECTION", "SLICE").contains(target)) {
      receipt.set("dispatchConfiguration", activitySelectionExecution(configuration, arguments.config()));
    }
    try {
      switch (target) {
        case "NEXT_SELECTION" -> {
          var view = new ActivityMaterialProjector().project(packet, original.activityProfile());
          var origin = new ActivitySelectionOrigin(original, originalJobs, originStage, view, intent,
              stateText(receipt, "originalFreezeSha256"));
          var selection = declaration.has("priorSelection")
              ? nextActivityContinuationSelection(reopenActivityContinuationSelection(configuration, state, origin,
                  stateObject(declaration, "priorSelection")), bodyOrder, configuration)
              : prepareActivitySelection(configuration, origin);
          String priorKey = SharedReadingBudgetProvider.logicalKey(selection.previousRequest());
          var ledgerState = originProviderStore.readingRequestState(budget, priorKey);
          receipt.put("verifiedPrefixDecisions", selection.recoveredDecisions())
              .put("historicalNativeStatus", selection.previousOutcome()).put("historicalLedgerStatus", ledgerState.name());
          receipt.set("request", activityContinuationRequest(codec, selection.request()));
          boolean eligible = ledgerState == PrivateModelJobResultStore.ReadingRequestState.ABSENT
              && Set.of("NOT_STARTED", "STARTED_NO_TERMINAL").contains(selection.previousOutcome());
          if (failedReservation != null) {
            receipt.set("historicalFailedSelection", authenticateFailedActivitySelection(
                origin, selection, failedReservation, originalRun, originProviderStore, budget, ledgerState));
            eligible = true;
          }
          if (repartitionSlice != null) {
            receipt.set("historicalClosedCapacityScope", authenticateClosedActivityCapacityScope(
                origin, selection, originalRun, originProviderStore, budget, repartitionSlice));
            eligible = true;
          }
          receipt.put("eligible", eligible).put("plannedStarts", eligible ? 1 : 0);
          continueActivitySelection(configuration, arguments.config(), state, destinationJobs, declaration, receipt, operation,
              preparedReceipt, selection, originProviderStore, dispatchBudget, output);
        }
        case "SLICE" -> {
          var view = new ActivityMaterialProjector().project(packet, original.activityProfile());
          String sliceKey = stateText(declaration, "sliceKey");
          ActivityReadingCoordinator.ContinuationSliceScope selected;
          if (declaration.has("priorSelection")) {
            var origin = new ActivitySelectionOrigin(original, originalJobs, originStage, view, intent,
                stateText(receipt, "originalFreezeSha256"));
            var savedSelection = reopenActivityContinuationSelection(configuration, state, origin,
                stateObject(declaration, "priorSelection"));
            selected = ActivityReadingCoordinator.prepareContinuationSliceScopeFromSelection(
                savedSelection.plan(), configuration.activityReadingProfile(), sliceKey,
                original.activityReadingProfile(),
                originStage.readActivityReadingPlan(activityRecoveryDigest(declaration, "planJobKey")).orElse(null));
          } else {
            var plan = originStage.readActivityReadingPlan(activityRecoveryDigest(declaration, "planJobKey"))
                .orElseThrow(() -> failure("ACTIVITY_CONTINUATION_ORIGINAL_PLAN_MISSING"));
            selected = ActivityReadingCoordinator.prepareContinuationSliceScope(view, original.activityReadingProfile(),
                configuration.activityReadingProfile(), plan, sliceKey);
          }
          continueActivitySlice(configuration, original, state, destinationJobs, originalJobs, declaration,
              receipt, operation, preparedReceipt, selected, originStage, originProviderStore, budget,
              dispatchBudget, output);
        }
        case "CAPTURED_REVIEW" -> {
          var draft = authenticateRecoveredActivityDraft(declaration, originalRun, originalJobs, originProviderStore,
              budget, activityRecoveryDigest(declaration, "draftReservationId"), frozen, codec, true);
          if (!packet.packetId().equals(draft.savedReadingPlan().path("packetId").asText())) {
            throw failure("ACTIVITY_CONTINUATION_CAPTURE_PACKET_MISMATCH");
          }
          var captured = authenticateActivityCapturedReview(declaration, originalRun, originalJobs,
              originProviderStore, budget, codec);
          var verifier = ActivityExplainer.forExecution(activityReviewVerificationConfiguration(
              configuration, destinationJobs, originalRun));
          var ready = verifier.prepareCapturedReview(packet, original.activityProfile(), draft, captured);
          receipt.put("sliceKey", ready.sliceKey()).put("reviewInputSha256", ready.inputSha256())
              .put("reviewSchemaSha256", ready.outputSchemaSha256()).put("plannedStarts", 0).put("eligible", true);
          receipt.set("captureOrigin", captured.origin());
          continueCapturedActivity(configuration, original, state, destinationJobs, declaration, receipt, operation,
              preparedReceipt, packet, draft, captured, output);
        }
        default -> throw failure("ACTIVITY_CONTINUATION_TARGET_INVALID");
      }
    } catch (IOException unavailable) {
      throw failure("ACTIVITY_CONTINUATION_IO_FAILED");
    }
  }

  private static void executeContinuationReadingCampaign(RepositoryRunConfiguration configuration,
      Arguments arguments, ObjectNode declaration, String operation, PrintWriter output) {
    if (!Set.of("PREPARE", "EXECUTE").contains(operation)) throw failure("ACTIVITY_CONTINUATION_OPERATION_INVALID");
    Set<String> fields = new HashSet<>(Set.of("target", "operation", "authorizationId", "maxNewStarts",
        "expectedUnsettledRequestKeys"));
    String expected = null;
    if ("EXECUTE".equals(operation)) {
      fields.add("preparedSha256");
      expected = activityRecoveryDigest(declaration, "preparedSha256");
    }
    requireFields(declaration, fields);
    if (!declaration.path("expectedUnsettledRequestKeys").isArray()) {
      throw failure("ACTIVITY_CONTINUATION_LEDGER_MISMATCH");
    }
    List<String> held = new java.util.ArrayList<>();
    for (JsonNode key : declaration.path("expectedUnsettledRequestKeys")) {
      if (!key.isTextual()) throw failure("ACTIVITY_CONTINUATION_LEDGER_MISMATCH");
      held.add(key.textValue());
    }
    var jobs = configuration.requireModelJobsForStorage();
    var state = loadCodeReadingInput(configuration, arguments.materialRunId(), arguments.technicalConfiguration());
    requireSharedReadingBudget(jobs, state);
    var ledger = new PrivateModelJobResultStore(jobs.journalDirectory(), state.sourceRunId(), "configured-reading");
    var parent = reopenSharedReadingBudget(ledger, jobs.readingBudget());
    var grant = ledger.prepareAuthorizedReadingCampaignWithCarry(parent,
        activityRecoveryDigest(declaration, "authorizationId"), statePositiveInt(declaration, "maxNewStarts"), held);
    var receipt = JsonNodeFactory.instance.objectNode().put("target", "READING_CAMPAIGN")
        .put("eligible", true).put("plannedStarts", 0).put("materialBasisSha256", state.materialBasisSha256());
    receipt.set("authorization", grant);
    verifyActivityContinuationReceipt(configuration.canonicalJson(), receipt, expected, output);
    if (expected != null) {
      var bound = ledger.bindAuthorizedReadingCampaign(parent, grant);
      ObjectNode config = jobs.readingBudget().deepCopy();
      config.put("cohortId", bound.cohortId()).put("maxStarts", bound.maxStarts())
          .put("maxConcurrency", bound.maxConcurrency());
      receipt.set("readingBudget", config);
      output.println(receipt.toPrettyString());
    }
  }

  private static void requireContinuationJournal(ModelJobsConfiguration destination, ModelJobsConfiguration history) {
    if (!destination.journalDirectory().equals(history.journalDirectory())
        || destination.readingBudget() == null || history.readingBudget() == null) {
      throw failure("ACTIVITY_CONTINUATION_LEDGER_MISMATCH");
    }
  }

  private static void verifyContinuationLedgerLineage(
      ModelJobsConfiguration destination, ModelJobsConfiguration history, AnalysisRunId owner) {
    requireContinuationJournal(destination, history);
    var ledger = new PrivateModelJobResultStore(history.journalDirectory(), owner, "configured-reading");
    ledger.verifyOntologyReadingBudgetContinuation(reopenSharedReadingBudget(ledger, history.readingBudget()),
        reopenSharedReadingBudget(ledger, destination.readingBudget()));
  }

  private static ObjectNode authenticateActivityContinuationOriginal(
      RepositoryRunConfiguration current, RepositoryRunConfiguration original, CodeReadingMaterialInput state,
      AnalysisRunId originalRun) {
    var jobs = original.requireModelJobsForStorage();
    var frozen = readModelJobExecutionConfiguration(jobs, originalRun);
    requireCodeReadingModelJobExecutionConfiguration(frozen);
    try (var store = RunStoreBootstrap.open(original.runStore())) {
      if (!state.verifiedSourceBasis().equals(RunStoreBootstrap.reopenPersistedAnalysisRunRequest(store, originalRun)
          .request().selectedSourceBasis())) {
        throw failure("ACTIVITY_CONTINUATION_SOURCE_MISMATCH");
      }
    }
    if (!originalRun.value().equals(stateText(frozen, "modelBatchId"))
        || !state.sourceRunId().value().equals(stateText(frozen, "sourceRunId"))
        || !jobs.canonicalSha256().equals(stateText(frozen, "modelJobsSha256"))
        || !current.canonicalJson().encodeCanonical(jobs.normalizedNonSecretDocument())
            .equals(current.canonicalJson().encodeCanonical(frozen.path("modelJobs")))
        || !state.materialBasisSha256().equals(stateText(frozen, "materialBasisSha256"))
        || !state.readingMaterialCheckpoint().equals(SavedCodeReadingMaterialRunStateCodec.loadCheckpoint(
            stateObject(frozen, "readingMaterialCheckpoint")))
        || !current.canonicalJson().encodeCanonical(activityReadingProfileJson(original.activityReadingProfile()))
            .equals(current.canonicalJson().encodeCanonical(frozen.path("activityReading")))) {
      throw failure("ACTIVITY_CONTINUATION_FROZEN_MISMATCH");
    }
    return frozen;
  }

  private static ObjectNode activityContinuationRequest(CanonicalJsonCodec codec, StructuredModelRequest request) {
    var value = JsonNodeFactory.instance.objectNode().put("taskId", request.taskId()).put("kind", request.taskKind())
        .put("maxOutputBytes", request.maxOutputBytes())
        .put("inputSha256", sha256(request.untrustedInputJson().copyToByteArray()))
        .put("schemaSha256", sha256(request.outputJsonSchema().copyToByteArray()))
        .put("promptSha256", sha256(request.systemInstructions().getBytes(StandardCharsets.UTF_8)))
        .put("inputBytes", request.untrustedInputJson().size());
    return value;
  }

  private static String verifyActivityContinuationReceipt(CanonicalJsonCodec codec, ObjectNode receipt,
      String preparedReceipt, PrintWriter output) {
    String hash = sha256(codec.encodeCanonical(receipt).copyToByteArray());
    if (preparedReceipt == null) {
      output.println(receipt.deepCopy().put("preparedSha256", hash).toPrettyString());
    } else if (!hash.equals(preparedReceipt) || !receipt.path("eligible").asBoolean()) {
      throw failure("ACTIVITY_CONTINUATION_NOT_PREPARED");
    }
    return hash;
  }

  private static ActivityExplainer.CapturedReview authenticateActivityCapturedReview(ObjectNode declaration,
      AnalysisRunId originalRun, ModelJobsConfiguration jobs, PrivateModelJobResultStore store,
      PrivateModelJobResultStore.ReadingBudgetBinding budget, CanonicalJsonCodec codec) throws IOException {
    return authenticateActivityCapturedReview(declaration, originalRun, jobs, store, budget, codec, null);
  }

  private static ActivityExplainer.CapturedReview authenticateActivityCapturedReview(ObjectNode declaration,
      AnalysisRunId originalRun, ModelJobsConfiguration jobs, PrivateModelJobResultStore store,
      PrivateModelJobResultStore.ReadingBudgetBinding budget, CanonicalJsonCodec codec,
      PrivateModelJobResultStore.CompletedOntologyReadingVerification completed) throws IOException {
    String reservation = activityRecoveryDigest(declaration, "reviewReservationId");
    String digest = activityRecoveryDigest(declaration, "reviewSha256");
    ObjectNode sent = store.readStageAttemptRecord(reservation, "provider-call", 1, "request")
        .orElseThrow(() -> failure("ACTIVITY_CAPTURED_REVIEW_PROVIDER_REQUEST_MISSING"));
    ObjectNode binding = stateObject(sent, "binding");
    ObjectNode details = stateObject(sent, "details");
    String task = stateText(binding, "taskKey");
    String[] parts = task.split(":");
    var provider = jobs.requireCurrentSerialCodexProvider();
    if (parts.length != 4 || !"activity".equals(parts[0]) || !parts[1].matches("[0-9a-f]{64}")
        || !"activity_review".equals(parts[2]) || !parts[3].matches("attempt-[1-9][0-9]*")
        || !"REQUEST".equals(sent.path("event").asText()) || !"ACTIVITY_REVIEW".equals(binding.path("kind").asText())
        || !originalRun.value().equals(binding.path("runId").asText())
        || !reservation.equals(binding.path("physicalAttemptKey").asText())
        || !budget.cohortId().equals(binding.path("cohortId").asText())
        || !budget.sourceBasisSha256().equals(binding.path("sourceBasisSha256").asText())
        || budget.maxStarts() != binding.path("maxStarts").asInt(-1)
        || budget.maxConcurrency() != binding.path("maxConcurrency").asInt(-1)
        || !"configured-reading".equals(binding.path("phase").asText())
        || !provider.serviceTier().equals(details.path("serviceTier").asText())
        || provider.fast() != details.path("fastMode").asBoolean()
        || !provider.model().equals(details.path("model").asText())
        || !provider.reasoningEffort().equals(details.path("reasoningEffort").asText())) {
      throw failure("ACTIVITY_CAPTURED_REVIEW_PROVIDER_BINDING_MISMATCH");
    }
    var oldRuntime = new ModelRuntimeIdentityV1(provider.fast() ? "codex_subscription_fast" : "codex_subscription",
        provider.model(), provider.reasoningEffort(), "read-only");
    var activity = new PrivateModelJobResultStore(jobs.journalDirectory(), originalRun, "activity");
    int attempt = Integer.parseInt(parts[3].substring("attempt-".length()));
    var nativeRequest = activity.readStageAttemptRecord(parts[1], "REVIEW", attempt, "request")
        .orElseThrow(() -> failure("ACTIVITY_CAPTURED_REVIEW_NATIVE_REQUEST_MISSING"));
    if (!task.equals(nativeRequest.path("taskId").asText())
        || !"ACTIVITY_REVIEW".equals(nativeRequest.path("taskKind").asText())
        || !jobs.requireCurrentSerialCodexProviderKey().equals(nativeRequest.path("providerBindingKey").asText())
        || !provider.quotaScope().equals(nativeRequest.path("quotaScope").asText())) {
      throw failure("ACTIVITY_CAPTURED_REVIEW_NATIVE_REQUEST_MISMATCH");
    }
    var request = new StructuredModelRequest(task, "ACTIVITY_REVIEW", stateText(nativeRequest, "systemInstructions"),
        codec.encodeCanonical(stateObject(nativeRequest, "input")), codec.encodeCanonical(stateObject(nativeRequest, "outputSchema")),
        statePositiveInt(nativeRequest, "maxOutputBytes"));
    byte[] stdin = request.presentedPrompt().getBytes(StandardCharsets.UTF_8);
    byte[] schema = request.outputJsonSchema().copyToByteArray();
    String logical = SharedReadingBudgetProvider.logicalKey(request);
    if (!logical.equals(binding.path("logicalRequestKey").asText())
        || !RunJournalStructuredProvider.requestKey(request, oldRuntime).equals(binding.path("requestKey").asText())
        || !sha256(stdin).equals(details.path("stdinSha256").asText())
        || stdin.length != details.path("stdinUtf8Bytes").asInt(-1)
        || !sha256(schema).equals(details.path("schemaSha256").asText())
        || schema.length != details.path("schemaUtf8Bytes").asInt(-1)) {
      throw failure("ACTIVITY_CAPTURED_REVIEW_REQUEST_MISMATCH");
    }
    if (completed == null) store.verifyConfiguredReadingReservation(budget, reservation, logical, false);
    else completed.verifyConfiguredReservation(store, budget, reservation, logical);
    var originalOutcome = store.readStageAttemptRecord(reservation, "provider-call", 1, "outcome");
    var origin = JsonNodeFactory.instance.objectNode().put("originalRun", originalRun.value())
        .put("cohortId", budget.cohortId()).put("reviewReservationId", reservation).put("reviewSha256", digest)
        .put("providerRequestSha256", sha256(codec.encodeCanonical(sent).copyToByteArray()))
        .put("providerOutcomePresent", originalOutcome.isPresent());
    byte[] raw;
    if (declaration.has("reviewChildCaptureDirectory")) {
      if (originalOutcome.isPresent()) throw failure("ACTIVITY_CAPTURED_REVIEW_CHILD_AMBIGUOUS");
      Path child = argumentPath(stateText(declaration, "reviewChildCaptureDirectory"));
      authenticateArchivedActivityReviewCapture(declaration, jobs, originalRun, reservation, details, child, codec, origin);
      raw = readActivityRecoveryBytes(child.resolve("response.json"), request.maxOutputBytes());
      byte[] stdout = readActivityRecoveryBytes(child.resolve("stdout.txt"), request.maxOutputBytes() + 1L);
      if (!Arrays.equals(stdin, readActivityRecoveryBytes(child.resolve("request.stdin"), stdin.length))
          || !Arrays.equals(schema, readActivityRecoveryBytes(child.resolve("response-schema.json"), schema.length))
          || stdout.length != raw.length + 1 || stdout[raw.length] != '\n'
          || !Arrays.equals(raw, 0, raw.length, stdout, 0, raw.length)) {
        throw failure("ACTIVITY_CAPTURED_REVIEW_CHILD_MISMATCH");
      }
      origin.put("captureKind", "MATCHED_CHILD_RESPONSE").put("childStdoutSha256", sha256(stdout));
    } else {
      var outcome = originalOutcome.orElseThrow(() -> failure("ACTIVITY_CAPTURED_REVIEW_OUTCOME_MISSING"));
      if (!binding.equals(outcome.path("binding"))
          || !sent.path("invocationId").equals(outcome.path("invocationId"))
          || !"OUTCOME".equals(outcome.path("event").asText())
          || outcome.at("/details/exitCode").asInt(-1) != 0
          || !outcome.at("/details/requestStarted").asBoolean() || !outcome.at("/details/requestEnded").asBoolean()
          || !digest.equals(outcome.at("/details/response/sha256").asText())
          || !"FULL".equals(outcome.at("/details/response/sha256Scope").asText())) {
        throw failure("ACTIVITY_CAPTURED_REVIEW_OUTCOME_MISMATCH");
      }
      Path capture = jobs.journalDirectory().resolve("model-jobs").resolve(originalRun.value().substring("analysis-run:".length()))
          .resolve("configured-reading").resolve(reservation).resolve("ontology-raw.json");
      var wrapper = readActivityRecoveryObject(capture);
      if (!"COMPLETE".equals(wrapper.path("status").asText())) {
        throw failure("ACTIVITY_CAPTURED_REVIEW_RAW_INCOMPLETE");
      }
      raw = Base64.getDecoder().decode(stateText(wrapper, "capturedUtf8Base64"));
      if (raw.length != wrapper.path("actualBytes").asInt(-1)
          || raw.length != outcome.at("/details/response/actualBytes").asInt(-1)) {
        throw failure("ACTIVITY_CAPTURED_REVIEW_RAW_MISMATCH");
      }
      origin.put("captureKind", "MATCHED_PROVIDER_OUTCOME")
          .put("providerOutcomeSha256", sha256(codec.encodeCanonical(outcome).copyToByteArray()));
    }
    if (raw.length > request.maxOutputBytes() || !digest.equals(sha256(raw))) {
      throw failure("ACTIVITY_CAPTURED_REVIEW_DIGEST_MISMATCH");
    }
    return new ActivityExplainer.CapturedReview(nativeRequest, ImmutableBytes.copyOf(raw), oldRuntime, origin);
  }

  private static void authenticateArchivedActivityReviewCapture(ObjectNode declaration, ModelJobsConfiguration jobs,
      AnalysisRunId run, String reservation, ObjectNode details, Path child, CanonicalJsonCodec codec,
      ObjectNode origin) throws IOException {
    Path path = argumentPath(stateText(declaration, "reviewChildCaptureReceipt"));
    byte[] bytes = readActivityRecoveryBytes(path, 256 * 1024L);
    JsonNode rows = codec.parseStrictJson(ImmutableBytes.copyOf(bytes));
    if (!rows.isArray()) throw failure("ACTIVITY_CAPTURED_REVIEW_CHILD_RECEIPT_INVALID");
    var matches = new java.util.ArrayList<JsonNode>();
    rows.forEach(row -> {
      if (reservation.equals(row.path("reservationId").asText())
          && "ACTIVITY_REVIEW".equals(row.path("kind").asText())) matches.add(row);
    });
    if (matches.size() != 1) throw failure("ACTIVITY_CAPTURED_REVIEW_CHILD_RECEIPT_INVALID");
    JsonNode receipt = matches.get(0);
    var invocation = details.path("argv");
    String outputPath = null;
    for (int i = 0; i + 1 < invocation.size(); i++) {
      if ("--output-last-message".equals(invocation.get(i).asText())) {
        if (outputPath != null) throw failure("ACTIVITY_CAPTURED_REVIEW_CHILD_RECEIPT_INVALID");
        outputPath = invocation.get(i + 1).asText();
      }
    }
    Path expectedRequest = jobs.journalDirectory().resolve("model-jobs")
        .resolve(run.value().substring("analysis-run:".length())).resolve("configured-reading")
        .resolve(reservation).resolve("provider-call").resolve("attempt-1").resolve("request.json");
    if (outputPath == null || !outputPath.equals(receipt.path("originalChildOutput").asText())
        || !expectedRequest.toString().equals(receipt.path("originalProviderRequest").asText())
        || !receipt.has("providerOutcomePresent") || receipt.path("providerOutcomePresent").asBoolean()) {
      throw failure("ACTIVITY_CAPTURED_REVIEW_CHILD_RECEIPT_INVALID");
    }
    for (String file : List.of("response.json", "stdout.txt", "request.stdin", "response-schema.json", "stderr.txt")) {
      JsonNode captured = receipt.path("captureFiles").path(file);
      byte[] content = readActivityRecoveryBytes(child.resolve(file), 2_000_000L);
      if (content.length != captured.path("size").asInt(-1)
          || !sha256(content).equals(captured.path("sha256").asText())) {
        throw failure("ACTIVITY_CAPTURED_REVIEW_CHILD_RECEIPT_INVALID");
      }
    }
    origin.put("childCaptureReceiptSha256", sha256(bytes)).put("originalChildOutput", outputPath);
  }

  private record ActivitySelectionOrigin(RepositoryRunConfiguration original, ModelJobsConfiguration jobs,
      PrivateModelJobResultStore stages, ActivityMaterialView view, ObjectNode intent, String freezeSha256) {}

  private record SavedActivitySelection(AnalysisRunId run, ObjectNode receipt, ObjectNode decision,
      RepositoryRunConfiguration configuration) {}

  private static ActivityReadingCoordinator.NextSelectionBodyOrder activitySelectionBodyOrder(ObjectNode intent) {
    if (!intent.has("bodyOrder")) return ActivityReadingCoordinator.NextSelectionBodyOrder.SOURCE_ORDER;
    if (!"NEXT_SELECTION".equals(intent.path("target").asText())
        || !"REQUESTED_MISSING_FIRST".equals(stateText(intent, "bodyOrder"))) {
      throw failure("ACTIVITY_CONTINUATION_SELECTION_BODY_ORDER_INVALID");
    }
    return ActivityReadingCoordinator.NextSelectionBodyOrder.REQUESTED_MISSING_FIRST;
  }

  static String activityFailedSelectionReservation(ObjectNode intent) {
    if (!intent.has("failedSelectionReservationId")) return null;
    if (!"NEXT_SELECTION".equals(intent.path("target").asText()) || intent.has("priorSelection")) {
      throw failure("ACTIVITY_CONTINUATION_FAILED_SELECTION_INTENT_INVALID");
    }
    return activityRecoveryDigest(intent, "failedSelectionReservationId");
  }

  static String activityCapacityRepartitionSlice(ObjectNode intent) {
    if (!intent.has("repartitionSliceKey")) return null;
    if (!"NEXT_SELECTION".equals(intent.path("target").asText()) || intent.has("priorSelection")
        || intent.has("bodyOrder") || intent.has("failedSelectionReservationId")) {
      throw failure("ACTIVITY_CONTINUATION_CAPACITY_REPARTITION_INTENT_INVALID");
    }
    return stateText(intent, "repartitionSliceKey");
  }

  private static ObjectNode authenticateClosedActivityCapacityScope(ActivitySelectionOrigin origin,
      ActivityReadingCoordinator.PreparedSelection selection, AnalysisRunId originalRun,
      PrivateModelJobResultStore providerStore, PrivateModelJobResultStore.ReadingBudgetBinding budget,
      String repartitionSlice) {
    String jobKey = activityRecoveryDigest(origin.intent(), "planJobKey");
    var saved = origin.stages().readActivityReadingPlan(jobKey)
        .orElseThrow(() -> failure("ACTIVITY_CONTINUATION_ORIGINAL_PLAN_MISSING"));
    var decisions = saved.path("decisions");
    if (!"SUCCESS".equals(selection.previousOutcome()) || !decisions.isArray()
        || decisions.isEmpty() || decisions.size() != selection.recoveredDecisions()) {
      throw failure("ACTIVITY_CONTINUATION_CAPACITY_SCOPE_UNPROVEN");
    }
    var codec = origin.original().canonicalJson();
    var previous = readCompletedActivitySelection(codec, origin.jobs(), originalRun,
        selection.previousRequest(), providerStore, budget, null);
    if (!previous.response().equals(codec.encodeCanonical(decisions.get(decisions.size() - 1)))) {
      throw failure("ACTIVITY_CONTINUATION_CAPACITY_SCOPE_UNPROVEN");
    }
    return JsonNodeFactory.instance.objectNode().put("sliceKey", repartitionSlice)
        .put("originalPlanSha256", sha256(codec.encodeCanonical(saved).copyToByteArray()))
        .put("providerRequestSha256", sha256(codec.encodeCanonical(previous.request()).copyToByteArray()))
        .put("providerOutcomeSha256", sha256(codec.encodeCanonical(previous.outcome()).copyToByteArray()));
  }

  private static ObjectNode authenticateFailedActivitySelection(ActivitySelectionOrigin origin,
      ActivityReadingCoordinator.PreparedSelection selection, String reservation, AnalysisRunId originalRun,
      PrivateModelJobResultStore providerStore, PrivateModelJobResultStore.ReadingBudgetBinding budget,
      PrivateModelJobResultStore.ReadingRequestState ledgerState) {
    var previous = selection.previousRequest();
    if (!"FAILED".equals(selection.previousOutcome())
        || ledgerState != PrivateModelJobResultStore.ReadingRequestState.FINISHED) {
      throw failure("ACTIVITY_CONTINUATION_FAILED_SELECTION_NOT_SETTLED");
    }
    var codec = origin.original().canonicalJson();
    var capture = readCompletedActivitySelection(codec, origin.jobs(), originalRun, previous, providerStore, budget,
        reservation);
    var proof = verifyFailedActivitySelectionNative(codec, origin.stages(),
        activityRecoveryDigest(origin.intent(), "planJobKey"), stateText(origin.intent(), "packetId"),
        previous, selection.request(), capture.response());
    proof.put("reservationId", reservation).put("historicalLogicalKey", SharedReadingBudgetProvider.logicalKey(previous));
    proof.put("providerRequestSha256", sha256(codec.encodeCanonical(capture.request()).copyToByteArray()));
    proof.put("providerOutcomeSha256", sha256(codec.encodeCanonical(capture.outcome()).copyToByteArray()));
    return proof;
  }

  static ObjectNode verifyFailedActivitySelectionNative(CanonicalJsonCodec codec, PrivateModelJobResultStore stages,
      String job, String packetId, StructuredModelRequest previous, StructuredModelRequest next,
      ImmutableBytes response) {
    String taskPrefix = "activity-reading:" + packetId + ":";
    String prefix = taskPrefix + "selection:";
    if (!previous.taskId().startsWith(prefix) || !"ACTIVITY_READING_PLAN".equals(previous.taskKind())) {
      throw failure("ACTIVITY_CONTINUATION_FAILED_SELECTION_NATIVE_MISMATCH");
    }
    String[] phase = previous.taskId().substring(prefix.length()).split(":attempt-", -1);
    if (phase.length != 2 || !phase[0].matches("0|[1-9][0-9]{0,8}") || !phase[1].matches("[1-9][0-9]{0,8}")
        || !next.taskId().equals(taskPrefix + "continuation-selection:" + phase[0] + ":attempt-1")
        || !previous.taskKind().equals(next.taskKind())) {
      throw failure("ACTIVITY_CONTINUATION_FAILED_SELECTION_NATIVE_MISMATCH");
    }
    int attempt = Integer.parseInt(phase[1]);
    String stage = "READING_selection_" + phase[0];
    String reason = "RESPONSE_SCHEMA_INVALID";
    var nativeRequest = activitySelectionAttempt("REQUEST", attempt, null).put("packetId", packetId)
        .put("taskId", previous.taskId()).put("taskKind", previous.taskKind()).put("inputBase64",
            Base64.getEncoder().encodeToString(previous.untrustedInputJson().copyToByteArray()));
    if (!stages.readStageAttemptRecord(job, stage, attempt, "request").filter(nativeRequest::equals).isPresent()
        || !stages.readStageAttemptRecord(job, stage, attempt, "started")
            .filter(activitySelectionAttempt("STARTED", attempt, null)::equals).isPresent()
        || !stages.readStageAttemptRecord(job, stage, attempt, "validation")
            .filter(activitySelectionAttempt("INVALID", attempt, reason)::equals).isPresent()
        || !stages.readStageAttemptRecord(job, stage, attempt, "outcome")
            .filter(activitySelectionAttempt("FAILED", attempt, reason)::equals).isPresent()) {
      throw failure("ACTIVITY_CONTINUATION_FAILED_SELECTION_NATIVE_MISMATCH");
    }
    var saved = stages.readStageAttemptRecord(job, stage, attempt, "response")
        .orElseThrow(() -> failure("ACTIVITY_CONTINUATION_FAILED_SELECTION_NATIVE_MISMATCH"));
    String responseBase64 = stateText(saved, "responseBase64");
    var nativeResponse = ImmutableBytes.copyOf(Base64.getDecoder().decode(responseBase64));
    if (!saved.equals(activitySelectionAttempt("RESPONSE", attempt, null).put("responseBase64", responseBase64))
        || nativeResponse.size() > previous.maxOutputBytes()
        || !codec.canonicalizeStrictJson(nativeResponse).equals(response)) {
      throw failure("ACTIVITY_CONTINUATION_FAILED_SELECTION_RAW_MISMATCH");
    }
    verifyRepairedActivityEntryMapping(codec, previous, next, response);
    return JsonNodeFactory.instance.objectNode().put("stage", stage).put("attempt", attempt).put("reason", reason)
        .put("nativeRequestSha256", sha256(codec.encodeCanonical(nativeRequest).copyToByteArray()))
        .put("nativeResponseSha256", sha256(nativeResponse.copyToByteArray()));
  }

  private static ObjectNode activitySelectionAttempt(String status, int attempt, String reason) {
    var event = JsonNodeFactory.instance.objectNode().put("schemaVersion", "activity-reading-attempt-v1")
        .put("status", status).put("attemptOrdinal", attempt);
    return reason == null ? event.putNull("reasonCode") : event.put("reasonCode", reason);
  }

  private static void verifyRepairedActivityEntryMapping(CanonicalJsonCodec codec, StructuredModelRequest previous,
      StructuredModelRequest next, ImmutableBytes response) {
    var oldInput = codec.parseCanonical(previous.untrustedInputJson());
    var newInput = codec.parseCanonical(next.untrustedInputJson());
    var oldEntries = oldInput.path("entryKeys");
    var table = newInput.path("entries");
    var slices = codec.parseCanonical(response).path("slices");
    if (oldInput.has("entries") || !oldEntries.isArray() || oldEntries.isEmpty()
        || !oldEntries.equals(newInput.path("entryKeys")) || !table.isArray() || table.size() != oldEntries.size()
        || !slices.isArray() || java.util.stream.StreamSupport.stream(slices.spliterator(), false)
            .noneMatch(slice -> slice.path("entryKeys").isArray() && slice.path("entryKeys").isEmpty())) {
      throw failure("ACTIVITY_CONTINUATION_FAILED_SELECTION_MAPPING_NOT_REPAIRED");
    }
    var complete = new HashSet<String>();
    newInput.path("completeUnits").forEach(unit -> complete.add(unit.path("ref").asText()));
    for (int index = 0; index < table.size(); index++) {
      var row = table.get(index);
      String method = row.path("methodRef").asText();
      if (!oldEntries.get(index).equals(row.path("key")) || method.isBlank() || !complete.contains(method)) {
        throw failure("ACTIVITY_CONTINUATION_FAILED_SELECTION_MAPPING_NOT_REPAIRED");
      }
    }
  }

  private static ActivityReadingCoordinator.PreparedSelection prepareActivitySelection(
      RepositoryRunConfiguration execution, ActivitySelectionOrigin origin) {
    return prepareActivitySelection(execution, origin, origin.intent());
  }

  private static ActivityReadingCoordinator.PreparedSelection prepareActivitySelection(
      RepositoryRunConfiguration execution, ActivitySelectionOrigin origin, ObjectNode intent) {
    String repartitionSlice = activityCapacityRepartitionSlice(intent);
    String planJobKey = activityRecoveryDigest(origin.intent(), "planJobKey");
    var capacity = execution.requireModelJobsForStorage().requireCurrentSerialCodexProvider().capacity();
    if (repartitionSlice != null) {
      var prepared = ActivityReadingCoordinator.prepareClosedScopeSelection(origin.view(),
          origin.original().activityReadingProfile(), execution.activityReadingProfile(), origin.jobs().activityRetry(),
          origin.stages(), planJobKey, capacity, repartitionSlice);
      requireClosedActivityScopeStillOversized(execution, origin, planJobKey, repartitionSlice);
      return prepared;
    }
    return ActivityReadingCoordinator.prepareNextSelection(origin.view(), origin.original().activityReadingProfile(),
        execution.activityReadingProfile(), origin.jobs().activityRetry(), origin.stages(),
        planJobKey, capacity, activitySelectionBodyOrder(intent));
  }

  private static void requireClosedActivityScopeStillOversized(RepositoryRunConfiguration configuration,
      ActivitySelectionOrigin origin, String planJobKey, String sliceKey) {
    var saved = origin.stages().readActivityReadingPlan(planJobKey)
        .orElseThrow(() -> failure("ACTIVITY_CONTINUATION_ORIGINAL_PLAN_MISSING"));
    try {
      var scope = ActivityReadingCoordinator.prepareContinuationSliceScope(origin.view(),
          origin.original().activityReadingProfile(), configuration.activityReadingProfile(), saved, sliceKey);
      var jobs = configuration.requireModelJobsForStorage();
      var owner = AnalysisRunId.parse(stateText(origin.intent(), "originalRun"));
      var verifier = ActivityExplainer.forExecution(activityReviewVerificationConfiguration(configuration, jobs, owner));
      verifier.prepareContinuationSlice(scope.current(), configuration.activityProfile());
    } catch (IllegalArgumentException | IllegalStateException blocked) {
      String reason = blocked.getMessage();
      if (reason != null && Set.of("ACTIVITY_CONTINUATION_FINAL_SLICE_MISSING", "ACTIVITY_SLICE_INPUT_CAPACITY_EXCEEDED",
          "ACTIVITY_REVIEW_INPUT_BUDGET", "ACTIVITY_MODEL_CONTEXT_CAPACITY_EXCEEDED").contains(reason)) {
        return;
      }
      throw blocked;
    }
    throw failure("ACTIVITY_CONTINUATION_SCOPE_FITS_CURRENT_CAPACITY");
  }

  private static ActivityReadingCoordinator.SelectionAdvance reopenActivityContinuationSelection(
      RepositoryRunConfiguration destination, CodeReadingMaterialInput state, ActivitySelectionOrigin origin,
      ObjectNode leafReference) throws IOException {
    var codec = destination.canonicalJson();
    var jobs = destination.requireModelJobsForStorage();
    var chain = new java.util.ArrayDeque<SavedActivitySelection>();
    var seen = new HashSet<AnalysisRunId>();
    long maxHops = (long) origin.original().activityReadingProfile().maxNavigationPages()
        + destination.activityReadingProfile().maxReadingRounds() + 1;
    ObjectNode reference = leafReference;
    try (RunStoreHandle store = RunStoreBootstrap.open(destination.runStore())) {
      while (reference != null) {
        requireFields(reference, Set.of("run", "preparedSha256"));
        var run = AnalysisRunId.parse(stateText(reference, "run"));
        String key = activityRecoveryDigest(reference, "preparedSha256");
        if (!seen.add(run) || seen.size() > maxHops
            || RunStoreBootstrap.reopenAnalysisRun(store, run).lifecycleState()
                != AnalysisRunLifecycleState.FINISHED) {
          throw failure("ACTIVITY_CONTINUATION_SELECTION_CHAIN_INVALID");
        }
        ObjectNode identity = readActivityRecoveryObject(activityContinuationBoundIdentity(jobs, run));
        if (!key.equals(identity.path("preparedSha256").asText())
            || !"NEXT_SELECTION".equals(identity.path("target").asText())
            || !state.verifiedSourceBasis().equals(
                RunStoreBootstrap.reopenPersistedAnalysisRunRequest(store, run).request().selectedSourceBasis())) {
          throw failure("ACTIVITY_CONTINUATION_SELECTION_CHAIN_INVALID");
        }
        var saved = new PrivateModelJobResultStore(jobs.journalDirectory(), run, "activity");
        ObjectNode decision = saved.readActivityReadingPlan(key)
            .orElseThrow(() -> failure("ACTIVITY_CONTINUATION_SELECTION_NOT_SAVED"));
        ObjectNode receipt = stateObject(decision, "continuationPreparation");
        ObjectNode intent = stateObject(receipt, "intent");
        activitySelectionBodyOrder(intent);
        if (!key.equals(decision.path("continuationPreparedSha256").asText())
            || !key.equals(sha256(codec.encodeCanonical(receipt).copyToByteArray()))
            || !"activity-exact-continuation-preparation".equals(receipt.path("schemaVersion").asText())
            || !"NEXT_SELECTION".equals(receipt.path("target").asText())
            || !receipt.path("eligible").asBoolean() || receipt.path("plannedStarts").asInt() != 1
            || !state.sourceRunId().value().equals(receipt.path("materialRun").asText())
            || !state.materialBasisSha256().equals(receipt.path("materialBasisSha256").asText())
            || !origin.freezeSha256().equals(receipt.path("originalFreezeSha256").asText())) {
          throw failure("ACTIVITY_CONTINUATION_SELECTION_CHAIN_INVALID");
        }
        for (String field : List.of("originalRun", "originalConfiguration", "packetId", "planJobKey")) {
          if (!stateText(origin.intent(), field).equals(stateText(intent, field))) {
            throw failure("ACTIVITY_CONTINUATION_SELECTION_CHAIN_INVALID");
          }
        }
        String bindingKey = activityContinuationBindingKey(codec, receipt, key);
        ObjectNode binding = readActivityRecoveryObject(
            jobs.journalDirectory().resolve("activity-continuation-" + bindingKey + ".json"));
        if (!binding.equals(receipt.deepCopy().put("destinationRun", run.value()))) {
          throw failure("ACTIVITY_CONTINUATION_SELECTION_CHAIN_INVALID");
        }
        ObjectNode settings = stateObject(decision, "continuationExecution");
        Path configPath = argumentPath(stateText(settings, "configuration"));
        var historicalExecution = RepositoryRunConfiguration.load(configPath);
        var historicalJobs = historicalExecution.requireModelJobsForStorage();
        if ((receipt.has("dispatchConfiguration") && !settings.equals(receipt.path("dispatchConfiguration")))
            || !settings.equals(activitySelectionExecution(historicalExecution, configPath))
            || !destination.runStore().equals(historicalExecution.runStore())
            || !receipt.path("providerTier").asText()
                .equals(historicalJobs.requireCurrentSerialCodexProvider().serviceTier())
            || !receipt.path("cohortId").asText().equals(historicalJobs.readingBudget().path("cohortId").asText())) {
          throw failure("ACTIVITY_CONTINUATION_SELECTION_EXECUTION_DRIFT");
        }
        verifyContinuationLedgerLineage(jobs, historicalJobs, run);
        verifyContinuationLedgerLineage(historicalJobs, origin.jobs(), run);
        chain.addFirst(new SavedActivitySelection(run, receipt, decision, historicalExecution));
        reference = intent.has("priorSelection") ? stateObject(intent, "priorSelection") : null;
      }
    }
    var first = chain.getFirst().configuration();
    var firstIntent = stateObject(chain.getFirst().receipt(), "intent");
    var selection = prepareActivitySelection(first, origin, firstIntent);
    while (!chain.isEmpty()) {
      var step = chain.removeFirst();
      if (selection.recoveredDecisions() != step.receipt().path("verifiedPrefixDecisions").asInt(-1)
          || !selection.previousOutcome().equals(step.receipt().path("historicalNativeStatus").asText())
          || !activityContinuationRequest(codec, selection.request()).equals(step.receipt().path("request"))) {
        throw failure("ACTIVITY_CONTINUATION_SELECTION_DRIFT");
      }
      String failedReservation = activityFailedSelectionReservation(stateObject(step.receipt(), "intent"));
      if (failedReservation != null) {
        var originalRun = AnalysisRunId.parse(stateText(origin.intent(), "originalRun"));
        var providers = new PrivateModelJobResultStore(origin.jobs().journalDirectory(), originalRun, "configured-reading");
        var budget = reopenSharedReadingBudget(providers, origin.jobs().readingBudget());
        var ledgerState = providers.readingRequestState(budget, SharedReadingBudgetProvider.logicalKey(selection.previousRequest()));
        if (!authenticateFailedActivitySelection(origin, selection, failedReservation, originalRun, providers, budget,
            ledgerState).equals(step.receipt().path("historicalFailedSelection"))) {
          throw failure("ACTIVITY_CONTINUATION_FAILED_SELECTION_PROOF_MISMATCH");
        }
      } else if (step.receipt().has("historicalFailedSelection") || "FAILED".equals(selection.previousOutcome())) {
        throw failure("ACTIVITY_CONTINUATION_FAILED_SELECTION_PROOF_MISMATCH");
      }
      String repartitionSlice = activityCapacityRepartitionSlice(stateObject(step.receipt(), "intent"));
      if (repartitionSlice != null) {
        var originalRun = AnalysisRunId.parse(stateText(origin.intent(), "originalRun"));
        var providers = new PrivateModelJobResultStore(origin.jobs().journalDirectory(), originalRun, "configured-reading");
        var budget = reopenSharedReadingBudget(providers, origin.jobs().readingBudget());
        if (!authenticateClosedActivityCapacityScope(origin, selection, originalRun, providers, budget, repartitionSlice)
            .equals(step.receipt().path("historicalClosedCapacityScope"))) {
          throw failure("ACTIVITY_CONTINUATION_CAPACITY_SCOPE_PROOF_MISMATCH");
        }
      } else if (step.receipt().has("historicalClosedCapacityScope") || "SUCCESS".equals(selection.previousOutcome())) {
        throw failure("ACTIVITY_CONTINUATION_CAPACITY_SCOPE_PROOF_MISMATCH");
      }
      var answer = verifySavedActivitySelection(step.configuration(), step.run(), selection, step.decision());
      if (chain.isEmpty()) return answer;
      var next = chain.getFirst();
      selection = nextActivityContinuationSelection(answer,
          activitySelectionBodyOrder(stateObject(next.receipt(), "intent")), next.configuration());
    }
    throw failure("ACTIVITY_CONTINUATION_SELECTION_CHAIN_INVALID");
  }

  private static ActivityReadingCoordinator.PreparedSelection nextActivityContinuationSelection(
      ActivityReadingCoordinator.SelectionAdvance previous, ActivityReadingCoordinator.NextSelectionBodyOrder order,
      RepositoryRunConfiguration next) {
    return previous.next(order, next.activityReadingProfile(),
        next.requireModelJobsForStorage().requireCurrentSerialCodexProvider().capacity());
  }

  private static ObjectNode activitySelectionExecution(RepositoryRunConfiguration configuration, Path path) {
    var execution = JsonNodeFactory.instance.objectNode().put("configuration", path.toString())
        .put("baseConfigurationSha256", configuration.baseConfigurationSha256().value())
        .put("modelJobsSha256", configuration.requireModelJobsForStorage().canonicalSha256());
    execution.set("activityReading", activityReadingProfileJson(configuration.activityReadingProfile()));
    return execution;
  }

  private static ActivityReadingCoordinator.SelectionAdvance verifySavedActivitySelection(
      RepositoryRunConfiguration config, AnalysisRunId run,
      ActivityReadingCoordinator.PreparedSelection selection, ObjectNode saved) {
    var codec = config.canonicalJson();
    var jobs = config.requireModelJobsForStorage();
    var store = new PrivateModelJobResultStore(jobs.journalDirectory(), run, "configured-reading");
    var budget = reopenSharedReadingBudget(store, jobs.readingBudget());
    ImmutableBytes response = readCompletedActivitySelection(codec, jobs, run, selection.request(), store, budget,
        null).response();
    if (!Base64.getEncoder().encodeToString(response.copyToByteArray())
        .equals(stateText(saved, "continuationResponseBase64"))) {
      throw failure("ACTIVITY_CONTINUATION_SELECTION_RAW_MISMATCH");
    }
    var advance = selection.advance(response);
    ObjectNode old = saved.deepCopy();
    old.remove(List.of("continuationPreparedSha256", "continuationResponseBase64",
        "continuationPreparation", "continuationExecution"));
    if (!codec.encodeCanonical(advance.plan().toPrivateRecord()).equals(codec.encodeCanonical(old))) {
      throw failure("ACTIVITY_CONTINUATION_SELECTION_DRIFT");
    }
    return advance;
  }

  private record CompletedActivitySelection(ImmutableBytes response, ObjectNode request, ObjectNode outcome) {}

  private static CompletedActivitySelection readCompletedActivitySelection(CanonicalJsonCodec codec,
      ModelJobsConfiguration jobs, AnalysisRunId run, StructuredModelRequest request, PrivateModelJobResultStore store,
      PrivateModelJobResultStore.ReadingBudgetBinding budget, String expectedReservation) {
    var provider = jobs.requireCurrentSerialCodexProvider();
    String logical = SharedReadingBudgetProvider.logicalKey(request);
    String physical = SharedReadingBudgetProvider.physicalKey(
        configuredReadingExecutionIdentity(run, jobs.requireCurrentSerialCodexProviderKey(), provider), request);
    if (expectedReservation != null && !expectedReservation.equals(physical)) {
      throw failure("ACTIVITY_CONTINUATION_FAILED_SELECTION_RESERVATION_MISMATCH");
    }
    store.verifyConfiguredReadingReservation(budget, physical, logical, true);
    var started = store.readStageAttemptRecord(physical, "provider-call", 1, "request")
        .orElseThrow(() -> failure("ACTIVITY_CONTINUATION_SELECTION_REQUEST_MISSING"));
    var outcome = store.readStageAttemptRecord(physical, "provider-call", 1, "outcome")
        .orElseThrow(() -> failure("ACTIVITY_CONTINUATION_SELECTION_OUTCOME_MISSING"));
    var raw = store.readOntologyRaw(physical)
        .orElseThrow(() -> failure("ACTIVITY_CONTINUATION_SELECTION_RAW_MISSING"));
    ObjectNode binding = stateObject(started, "binding");
    ObjectNode details = stateObject(started, "details");
    var runtime = new ModelRuntimeIdentityV1(provider.fast() ? "codex_subscription_fast" : "codex_subscription",
        provider.model(), provider.reasoningEffort(), "read-only");
    byte[] stdin = request.presentedPrompt().getBytes(StandardCharsets.UTF_8);
    byte[] schema = request.outputJsonSchema().copyToByteArray();
    if (raw.status() != StructuredModelRawCapture.Status.COMPLETE
        || !"REQUEST".equals(started.path("event").asText()) || !"OUTCOME".equals(outcome.path("event").asText())
        || !binding.equals(outcome.path("binding")) || !started.path("invocationId").equals(outcome.path("invocationId"))
        || !run.value().equals(binding.path("runId").asText()) || !budget.cohortId().equals(binding.path("cohortId").asText())
        || !physical.equals(binding.path("physicalAttemptKey").asText())
        || !logical.equals(binding.path("logicalRequestKey").asText())
        || !request.taskId().equals(binding.path("taskKey").asText())
        || !request.taskKind().equals(binding.path("kind").asText())
        || !RunJournalStructuredProvider.requestKey(request, runtime).equals(binding.path("requestKey").asText())
        || !sha256(stdin).equals(details.path("stdinSha256").asText())
        || stdin.length != details.path("stdinUtf8Bytes").asInt(-1)
        || !sha256(schema).equals(details.path("schemaSha256").asText())
        || schema.length != details.path("schemaUtf8Bytes").asInt(-1)
        || !provider.serviceTier().equals(details.path("serviceTier").asText())
        || provider.fast() != details.path("fastMode").asBoolean()
        || outcome.at("/details/exitCode").asInt(-1) != 0
        || !outcome.at("/details/requestStarted").asBoolean() || !outcome.at("/details/requestEnded").asBoolean()
        || !"FULL".equals(outcome.at("/details/response/sha256Scope").asText())
        || !sha256(raw.capturedUtf8().copyToByteArray()).equals(outcome.at("/details/response/sha256").asText())
        || raw.actualBytes() != outcome.at("/details/response/actualBytes").asLong(-1)) {
      throw failure("ACTIVITY_CONTINUATION_SELECTION_PROVIDER_MISMATCH");
    }
    return new CompletedActivitySelection(codec.canonicalizeStrictJson(raw.capturedUtf8()), started, outcome);
  }

  private static void continueActivitySelection(RepositoryRunConfiguration configuration, Path configPath,
      CodeReadingMaterialInput state,
      ModelJobsConfiguration jobs, ObjectNode declaration, ObjectNode receipt, String operation, String expected,
      ActivityReadingCoordinator.PreparedSelection selection, PrivateModelJobResultStore historicalProvider,
      PrivateModelJobResultStore.ReadingBudgetBinding budget, PrintWriter output) throws IOException {
    saveActivityContinuation(configuration, state, jobs, declaration, receipt, operation, expected, output,
        (store, destination, request, write) -> {
          String key = sha256(configuration.canonicalJson().encodeCanonical(receipt).copyToByteArray());
          var saved = new PrivateModelJobResultStore(jobs.journalDirectory(), destination, "activity");
          ObjectNode record;
          if (write) {
            requireUnstartedContinuationRequest(historicalProvider, budget, selection.request());
            var current = jobs.requireCurrentSerialCodexProvider();
            var response = providerBinding(jobs, jobs.requireCurrentSerialCodexProviderKey(), current, destination)
                .provider().generate(selection.request());
            record = selection.applyAnswer(response.responseJson());
            record.put("continuationPreparedSha256", key).put("continuationResponseBase64",
                Base64.getEncoder().encodeToString(response.responseJson().copyToByteArray()));
            record.set("continuationPreparation", receipt);
            record.set("continuationExecution", activitySelectionExecution(configuration, configPath));
            saved.writeDecision(key, record);
          } else {
            record = saved.readActivityReadingPlan(key)
                .orElseThrow(() -> failure("ACTIVITY_CONTINUATION_SELECTION_NOT_SAVED"));
            if (!key.equals(record.path("continuationPreparedSha256").asText())) {
              throw failure("ACTIVITY_CONTINUATION_SELECTION_DRIFT");
            }
            verifySavedActivitySelection(configuration, destination, selection, record);
          }
          output.println("selectionFinishReading=" + record.path("finishReading").asBoolean());
          output.println("selectionPreparedSha256=" + key);
          output.println("selectionFinalSliceKeys=" + record.path("finalSliceKeys"));
          return null;
        });
  }

  private static void continueActivitySlice(RepositoryRunConfiguration configuration,
      RepositoryRunConfiguration original, CodeReadingMaterialInput state, ModelJobsConfiguration jobs,
      ModelJobsConfiguration originalJobs, ObjectNode declaration, ObjectNode receipt, String operation, String expected,
      ActivityReadingCoordinator.ContinuationSliceScope scope, PrivateModelJobResultStore historicalStage,
      PrivateModelJobResultStore historicalProvider, PrivateModelJobResultStore.ReadingBudgetBinding budget,
      PrivateModelJobResultStore.ReadingBudgetBinding dispatchBudget, PrintWriter output) throws IOException {
    if (jobs.activityRetry().maxAttempts("DRAFT") != 1 || jobs.activityRetry().maxAttempts("REVIEW") != 1) {
      throw failure("ACTIVITY_CONTINUATION_SLICE_RETRY_NOT_EXACT");
    }
    AnalysisRunId originalRun = AnalysisRunId.parse(receipt.path("originalRun").asText());
    var verifier = ActivityExplainer.forExecution(activityReviewVerificationConfiguration(
        configuration, jobs, originalRun));
    ActivityReadingPlan plan = scope.current();
    var ready = verifier.prepareContinuationSlice(plan, configuration.activityProfile());
    var draftState = PrivateModelJobResultStore.ReadingRequestState.ABSENT;
    boolean historicalDraft = false;
    boolean historicalReview = false;
    if (scope.historical() != null) {
      var oldVerifier = ActivityExplainer.forExecution(
          activityReviewVerificationConfiguration(original, originalJobs, originalRun));
      var old = oldVerifier.historicalContinuationDrafts(scope.historical(), original.activityProfile());
      receipt.put("historicalSliceJobKey", old.jobKey());
      historicalDraft = hasHistoricalActivityStage(historicalStage, old.jobKey(),
          "DRAFT", originalJobs.activityRetry().maxAttempts("DRAFT"));
      historicalReview = hasHistoricalActivityStage(historicalStage, old.jobKey(),
          "REVIEW", originalJobs.activityRetry().maxAttempts("REVIEW"));
      String provider = originalJobs.requireCurrentSerialCodexProviderKey();
      String identity = configuredReadingExecutionIdentity(originalRun, provider, originalJobs.provider(provider));
      for (StructuredModelRequest request : old.requests()) {
        var attempt = historicalProvider.readingRequestState(budget, SharedReadingBudgetProvider.logicalKey(request),
            SharedReadingBudgetProvider.physicalKey(identity, request));
        if (attempt == PrivateModelJobResultStore.ReadingRequestState.UNSETTLED) {
          draftState = attempt;
          break;
        }
        if (attempt == PrivateModelJobResultStore.ReadingRequestState.FINISHED) draftState = attempt;
      }
    }
    boolean eligible = draftState == PrivateModelJobResultStore.ReadingRequestState.ABSENT
        && !historicalDraft && !historicalReview;
    receipt.put("sliceKey", ready.sliceKey()).put("sliceJobKey", ready.jobKey())
        .put("reviewInputUpperBound", ready.reviewInputUpperBound()).put("eligible", eligible)
        .put("plannedStarts", eligible ? 2 : 0).put("historicalDraft", historicalDraft)
        .put("historicalReview", historicalReview).put("historicalDraftLedgerStatus", draftState.name());
    receipt.set("request", activityContinuationRequest(configuration.canonicalJson(), ready.draftRequest()));
    var codec = configuration.canonicalJson();
    ObjectNode fullPlan = plan.toPrivateRecord();
    receipt.put("continuationPlanSha256", sha256(codec.encodeCanonical(fullPlan).copyToByteArray()));
    saveActivityContinuation(configuration, state, jobs, declaration, receipt, operation, expected, output,
        (store, destination, request, write) -> {
          var proofStore = new PrivateModelJobResultStore(jobs.journalDirectory(), destination, "activity");
          var proof = JsonNodeFactory.instance.objectNode().put("destinationRun", destination.value());
          proof.set("preparation", receipt);
          proof.set("plan", fullPlan);
          ActivityExplainer executor;
          if (write) {
            requireUnstartedContinuationRequest(historicalProvider, dispatchBudget, ready.draftRequest());
            proofStore.writeDecision("activity-continuation-slice", proof);
            executor = ActivityExplainer.forExecution(modelJobExecutionConfiguration(jobs, destination, null, configuration.activityReadingProfile()));
          } else {
            var archived = proofStore.readActivityReadingPlan("activity-continuation-slice")
                .orElseThrow(() -> failure("ACTIVITY_CONTINUATION_SLICE_PROOF_MISSING"));
            if (!codec.encodeCanonical(proof).equals(codec.encodeCanonical(archived))) {
              throw failure("ACTIVITY_CONTINUATION_SLICE_PROOF_MISMATCH");
            }
            executor = ActivityExplainer.forExecution(activityReviewVerificationConfiguration(
                configuration, jobs, destination));
          }
          var result = isolatedActivityReviewResult(state.authenticatedMaterials(), ready.packetId(),
              executor.explain(plan, configuration.activityProfile()));
          return completeActivityContinuation(configuration, state, store, destination, request, write, result);
        });
  }

  static boolean hasHistoricalActivityStage(PrivateModelJobResultStore store, String jobKey, String stage,
      int maxAttempts) {
    if (store.readStageSuccess(jobKey, stage).isPresent()) return true;
    for (int attempt = 1; attempt <= maxAttempts; attempt++) {
      if (store.readStageAttemptRecord(jobKey, stage, attempt, "response").isPresent()
          || store.readStageAttemptRecord(jobKey, stage, attempt, "outcome").isPresent()) return true;
    }
    return false;
  }

  private static void requireUnstartedContinuationRequest(PrivateModelJobResultStore store,
      PrivateModelJobResultStore.ReadingBudgetBinding budget, StructuredModelRequest request) {
    if (store.readingDispatchRequestState(budget, SharedReadingBudgetProvider.logicalKey(request))
        != PrivateModelJobResultStore.ReadingRequestState.ABSENT) {
      throw failure("ACTIVITY_CONTINUATION_REQUEST_ALREADY_DISPATCHED");
    }
  }

  private static void continueCapturedActivity(RepositoryRunConfiguration configuration,
      RepositoryRunConfiguration original, CodeReadingMaterialInput state, ModelJobsConfiguration jobs,
      ObjectNode declaration, ObjectNode receipt, String operation, String expected,
      CodeReadingMaterialSet.Packet packet, ActivityExplainer.RecoveredDraft draft,
      ActivityExplainer.CapturedReview captured, PrintWriter output) throws IOException {
    saveActivityContinuation(configuration, state, jobs, declaration, receipt, operation, expected, output,
        (store, destination, request, write) -> {
          var verifier = ActivityExplainer.forExecution(activityReviewVerificationConfiguration(
              configuration, jobs, destination));
          var source = write ? verifier.recoverCapturedReview(packet, original.activityProfile(), draft, captured)
              : verifier.reopenCapturedReview(packet, original.activityProfile(), draft, captured);
          var result = isolatedActivityReviewResult(state.authenticatedMaterials(), packet.packetId(), source);
          return completeActivityContinuation(configuration, state, store, destination, request, write, result);
        });
  }

  @FunctionalInterface
  private interface ActivityContinuationOperation {
    AnalysisRunOutput apply(RunStoreHandle store, AnalysisRunId destination, AnalysisRunRequest request, boolean write);
  }

  private static void saveActivityContinuation(RepositoryRunConfiguration configuration, CodeReadingMaterialInput state,
      ModelJobsConfiguration jobs, ObjectNode declaration, ObjectNode receipt, String operation, String expected,
      PrintWriter output, ActivityContinuationOperation action) throws IOException {
    String digest = verifyActivityContinuationReceipt(configuration.canonicalJson(), receipt, expected, output);
    if ("PREPARE".equals(operation)) return;
    var codec = configuration.canonicalJson();
    String bindingKey = activityContinuationBindingKey(codec, receipt, digest);
    Path bindingFile = jobs.journalDirectory().resolve("activity-continuation-" + bindingKey + ".json");
    Path lockFile = jobs.journalDirectory().resolve("activity-continuation-" + bindingKey + ".lock");
    try (RunStoreHandle store = RunStoreBootstrap.open(configuration.runStore());
        FileChannel lock = FileChannel.open(lockFile, StandardOpenOption.CREATE, StandardOpenOption.WRITE,
            LinkOption.NOFOLLOW_LINKS);
        var held = lock.tryLock()) {
      if (held == null) throw failure("ACTIVITY_CONTINUATION_BUSY");
      var request = modelBatchRequest(codeReadingSourceRequest(configuration, store, state),
          state.verifiedSourceBasis(), artifactReference(configuration.policyRegistry().reference()));
      String target = receipt.path("target").asText();
      if ("CUMULATIVE".equals(target)) {
        request = activityContinuationRunRequest(request, "activity-cumulative:", digest);
      } else if ("SLICE".equals(target)) {
        request = activityContinuationRunRequest(request, "activity-continuation-slice:", digest);
      }
      var record = receipt.deepCopy();
      AnalysisRunId run;
      boolean write = !Files.exists(bindingFile, LinkOption.NOFOLLOW_LINKS);
      if (write) {
        if (!"EXECUTE".equals(operation)) throw failure("ACTIVITY_CONTINUATION_BINDING_MISSING");
        if (Set.of("NEXT_SELECTION", "SLICE").contains(target)) configuration.requireModelJobsForExecution();
        run = queuedRun(store, null, null, request).runId();
        record.put("destinationRun", run.value());
        writeIdempotentlyAtomically(bindingFile, codec.encodeCanonical(record).copyToByteArray(),
            "ACTIVITY_CONTINUATION_BINDING_INVALID", "ACTIVITY_CONTINUATION_BINDING_DRIFT",
            "ACTIVITY_CONTINUATION_BINDING_WRITE_FAILED");
        writeIdempotentlyAtomically(activityContinuationBoundIdentity(jobs, run),
            codec.encodeCanonical(JsonNodeFactory.instance.objectNode().put("preparedSha256", digest)
                .put("target", receipt.path("target").asText())).copyToByteArray(),
            "ACTIVITY_CONTINUATION_BINDING_INVALID", "ACTIVITY_CONTINUATION_BINDING_DRIFT",
            "ACTIVITY_CONTINUATION_BINDING_WRITE_FAILED");
        RunStoreBootstrap.transitionAnalysisRun(store, run, AnalysisRunLifecycleState.QUEUED,
            AnalysisRunLifecycleState.RUNNING);
      } else {
        var saved = readActivityRecoveryObject(bindingFile);
        run = AnalysisRunId.parse(stateText(saved, "destinationRun"));
        if (!codec.encodeCanonical(record.put("destinationRun", run.value())).equals(codec.encodeCanonical(saved))
            || "REOPEN".equals(operation) && !run.value().equals(stateText(declaration, "destinationRun"))
            || !request.equals(RunStoreBootstrap.reopenPersistedAnalysisRunRequest(store, run).request())
            || !digest.equals(readActivityRecoveryObject(activityContinuationBoundIdentity(jobs, run))
                .path("preparedSha256").asText())) {
          throw failure("ACTIVITY_CONTINUATION_BINDING_DRIFT");
        }
      }
      try {
        AnalysisRunOutput result = action.apply(store, run, request, write);
        if (write) {
          if (result != null) RunStoreBootstrap.recordAnalysisRunOutput(store, run, result);
          RunStoreBootstrap.transitionAnalysisRun(store, run, AnalysisRunLifecycleState.RUNNING,
              result != null && !result.hasCompletedActivities()
                  ? AnalysisRunLifecycleState.FAILED : AnalysisRunLifecycleState.FINISHED);
        }
      } catch (RuntimeException rejected) {
        if (write) RunStoreBootstrap.transitionAnalysisRun(store, run, AnalysisRunLifecycleState.RUNNING,
            AnalysisRunLifecycleState.FAILED);
        throw rejected;
      }
      output.printf("modelBatchId=%s%nactivityContinuation=%s%n", run.value(), write ? "SAVED" : "REOPENED");
    } catch (OverlappingFileLockException busy) {
      throw failure("ACTIVITY_CONTINUATION_BUSY");
    }
  }

  static String activityContinuationBindingKey(CanonicalJsonCodec codec, ObjectNode receipt, String preparedSha256) {
    if (!Set.of("NEXT_SELECTION", "SLICE").contains(receipt.path("target").asText())) return preparedSha256;
    ObjectNode intent = stateObject(receipt, "intent").deepCopy();
    intent.remove("originalConfiguration");
    intent.remove("bodyOrder");
    intent.remove("failedSelectionReservationId");
    intent.put("materialBasisSha256", stateText(receipt, "materialBasisSha256"));
    return sha256(codec.encodeCanonical(intent).copyToByteArray());
  }

  private static AnalysisRunRequest activityContinuationRunRequest(
      AnalysisRunRequest original, String prefix, String digest) {
    return AnalysisRunRequest.analysis(original.selectedSourceBasis(), original.frozenRepositoryRequestRef(),
        original.profileBundleRef(), original.resourceBudgetRef(), original.toolchainRef(), original.schemaBundleRef(),
        original.promptBundleRef(), original.organizationRegistrySeedRef(), original.artifactPolicyRegistryRef(),
        new ArtifactReference(new ArtifactId(prefix + digest), new Sha256Digest(digest)),
        original.readerCandidateRound(), original.parentCandidateRef(), original.approvedFindingRefs());
  }

  private static void verifyCumulativeActivityAdmission(RepositoryRunConfiguration configuration, RunStoreHandle store,
      CodeReadingMaterialInput state, AnalysisRunId batch, ActivityExplanationResult published) {
    var request = RunStoreBootstrap.reopenPersistedAnalysisRunRequest(store, batch).request();
    String seriesId = request.candidateSeriesRef().artifactId().value();
    if (!seriesId.startsWith("activity-cumulative:")) return;
    String expected = seriesId.substring("activity-cumulative:".length());
    var jobs = configuration.requireModelJobsForStorage();
    var receipt = readActivityRecoveryObject(jobs.journalDirectory().resolve("activity-continuation-" + expected + ".json"));
    if (!batch.value().equals(receipt.path("destinationRun").asText())
        || !state.materialBasisSha256().equals(receipt.path("materialBasisSha256").asText())
        || !"CUMULATIVE".equals(receipt.path("target").asText())) {
      throw failure("ACTIVITY_CUMULATIVE_ADMISSION_MISMATCH");
    }
    ObjectNode preparation = receipt.deepCopy();
    preparation.remove("destinationRun");
    var codec = configuration.canonicalJson();
    if (!expected.equals(sha256(codec.encodeCanonical(preparation).copyToByteArray()))
        || !expected.equals(request.candidateSeriesRef().sha256().value())) {
      throw failure("ACTIVITY_CUMULATIVE_ADMISSION_MISMATCH");
    }
    try {
      var expectedResult = deriveActivityCumulative(configuration, jobs, state, stateObject(receipt, "intent"));
      String digest = activityCumulativeDigest(codec, expectedResult);
      if (!digest.equals(receipt.path("outputSha256").asText())
          || !samePublishedActivities(expectedResult, published)) {
        throw failure("ACTIVITY_CUMULATIVE_ADMISSION_MISMATCH");
      }
    } catch (IOException unavailable) {
      throw failure("ACTIVITY_CUMULATIVE_ADMISSION_MISMATCH");
    }
  }

  private static Path activityContinuationBoundIdentity(ModelJobsConfiguration jobs, AnalysisRunId run) {
    return jobs.journalDirectory().resolve("activity-continuation-run-" + run.value().substring("analysis-run:".length()) + ".json");
  }

  private static AnalysisRunOutput completeActivityContinuation(RepositoryRunConfiguration configuration,
      CodeReadingMaterialInput state, RunStoreHandle store, AnalysisRunId destination, AnalysisRunRequest request,
      boolean write, ActivityExplanationResult expected) {
    var modules = moduleArtifacts(configuration, store);
    if (write) {
      var checkpoint = activityCheckpointPublisher(configuration, modules).publishStep05(
          destination, state.readingMaterialCheckpoint(), inputStepArtifacts(configuration, store),
          artifactControls(request), state.authenticatedMaterials(), expected.reviewedActivities(), expected.coverage(),
          expected.unexplainedActivityEntries(), expected.packetCompletion().orElseThrow());
      boolean complete = !expected.packetCompletion().orElseThrow().isEmpty()
          && expected.packetCompletion().orElseThrow().stream().allMatch(p ->
              ActivityPacketCompletion.Completion.COMPLETE.equals(p.completion()));
      return codeReadingActivityOutput(state, state.sourceRunId(), state.readingMaterialCheckpoint(), checkpoint, complete);
    }
    var current = RunStoreBootstrap.reopenAnalysisRunOutput(store, destination)
        .filter(AnalysisRunOutput::hasActivityCheckpoint)
        .orElseThrow(() -> failure("ACTIVITY_CONTINUATION_PUBLICATION_MISSING"));
    var actual = new ActivityExplanationCheckpointReader(modules).reopen(current.activityCheckpoint());
    if (!current.readingMaterialCheckpoint().equals(state.readingMaterialCheckpoint())
        || !samePublishedActivities(expected, actual)) {
      throw failure("ACTIVITY_CONTINUATION_PUBLICATION_DRIFT");
    }
    return current;
  }

  static boolean samePublishedActivities(ActivityExplanationResult expected, ActivityExplanationResult actual) {
    var packetOrder = java.util.Comparator.comparing(ActivityPacketCompletion::packetId);
    var activityOrder = java.util.Comparator.comparing(ReviewedActivity::activityId);
    return expected.reviewedActivities().stream().sorted(activityOrder).toList()
        .equals(actual.reviewedActivities().stream().sorted(activityOrder).toList())
        && expected.coverage().equals(actual.coverage())
        && expected.unexplainedActivityEntries().equals(actual.unexplainedActivityEntries())
        && expected.packetCompletion().map(values -> values.stream().sorted(packetOrder).toList())
            .equals(actual.packetCompletion().map(values -> values.stream().sorted(packetOrder).toList()));
  }

  private static void executeActivityCumulative(RepositoryRunConfiguration configuration,
      Arguments arguments, ObjectNode declaration, String operation, PrintWriter output) {
    var fields = new HashSet<>(Set.of("operation", "target", "baselineRun", "plans", "slices"));
    if (declaration.has("coverageBasis")) fields.add("coverageBasis");
    String expected = "PREPARE".equals(operation) ? null : activityRecoveryDigest(declaration, "preparedSha256");
    if (expected != null) fields.add("preparedSha256");
    if ("REOPEN".equals(operation)) fields.add("destinationRun");
    requireFields(declaration, fields);
    var jobs = configuration.requireModelJobsForStorage();
    String tier = jobs.requireCurrentSerialCodexProvider().serviceTier();
    if (!Set.of("default", "fast").contains(tier)) throw failure("ACTIVITY_CONTINUATION_PROVIDER_TIER_REQUIRED");
    var state = loadCodeReadingInput(configuration, arguments.materialRunId(), arguments.technicalConfiguration());
    requireSharedReadingBudget(jobs, state);
    try {
      var result = deriveActivityCumulative(configuration, jobs, state, declaration);
      var codec = configuration.canonicalJson();
      var sealed = declaration.deepCopy();
      sealed.remove(List.of("operation", "preparedSha256", "destinationRun"));
      var receipt = JsonNodeFactory.instance.objectNode().put("schemaVersion", "activity-exact-continuation-preparation")
          .put("target", "CUMULATIVE").put("materialRun", state.sourceRunId().value())
          .put("materialBasisSha256", state.materialBasisSha256()).put("eligible", true)
          .put("plannedStarts", 0).put("providerTier", tier).put("activities", result.reviewedActivities().size())
          .put("outputSha256", activityCumulativeDigest(codec, result));
      receipt.set("intent", sealed);
      var counts = result.packetCompletion().orElseThrow();
      receipt.put("packetCount", counts.size()).put("completedPackets", counts.stream()
          .filter(item -> ActivityPacketCompletion.Completion.COMPLETE.equals(item.completion())).count());
      saveActivityContinuation(configuration, state, jobs, declaration, receipt, operation, expected,
          output, (store, destination, request, write) ->
              completeActivityContinuation(configuration, state, store, destination, request, write, result));
    } catch (IOException inaccessible) {
      throw failure("ACTIVITY_CUMULATIVE_IO_FAILED");
    }
  }

  private static String activityCumulativeDigest(CanonicalJsonCodec codec, ActivityExplanationResult result) {
    var mapper = new com.fasterxml.jackson.databind.ObjectMapper();
    var values = JsonNodeFactory.instance.objectNode();
    values.set("activities", mapper.valueToTree(result.reviewedActivities()));
    values.set("coverage", mapper.valueToTree(result.coverage()));
    values.set("packetCompletion", mapper.valueToTree(result.packetCompletion().orElseThrow()));
    values.set("unexplained", mapper.valueToTree(result.unexplainedActivityEntries()));
    return sha256(codec.encodeCanonical(values).copyToByteArray());
  }

  private static ActivityExplanationResult deriveActivityCumulative(RepositoryRunConfiguration configuration,
      ModelJobsConfiguration jobs, CodeReadingMaterialInput state, ObjectNode declaration) throws IOException {
    var coverageBasis = !declaration.has("coverageBasis") ? ActivityHistoricalReuseResolver.CumulativeCoverageBasis.AS_ARCHIVED
        : switch (stateText(declaration, "coverageBasis")) {
          case "EXACT_SETTLED_ACTIVITY_SCOPE" -> ActivityHistoricalReuseResolver.CumulativeCoverageBasis.EXACT_SETTLED_ACTIVITY_SCOPE;
          case "EXACT_RETAINED_ACTIVITY_SCOPE" -> ActivityHistoricalReuseResolver.CumulativeCoverageBasis.EXACT_RETAINED_ACTIVITY_SCOPE;
          default -> throw failure("ACTIVITY_CUMULATIVE_COVERAGE_BASIS_INVALID");
        };
    var materials = state.authenticatedMaterials();
    var resolver = new ActivityHistoricalReuseResolver(jobs.journalDirectory());
    var baselineRun = AnalysisRunId.parse(stateText(declaration, "baselineRun"));
    if (!declaration.path("plans").isArray() || !declaration.path("slices").isArray()
        || declaration.path("plans").isEmpty() && declaration.path("slices").isEmpty()) {
      throw failure("ACTIVITY_CUMULATIVE_INPUT_MISSING");
    }
    Map<ImmutableBytes, SettledActivityLedger> settledLedgers = new HashMap<>();
    try (var store = RunStoreBootstrap.open(configuration.runStore())) {
      requireCodeReadingBatchSource(configuration, store, state, baselineRun);
      var baseline = reopenCodeReadingActivitiesForReuse(configuration, store, state, baselineRun);
      var baselineRequest = RunStoreBootstrap.reopenPersistedAnalysisRunRequest(store, baselineRun).request();
      if (baselineRequest.candidateSeriesRef().artifactId().value().startsWith("activity-cumulative:")) {
        throw failure("ACTIVITY_CUMULATIVE_ORIGINAL_BASELINE_REQUIRED");
      }
      Map<String, ObjectNode> currentPlans = new java.util.LinkedHashMap<>();
      for (JsonNode value : declaration.path("plans")) {
        ObjectNode plan = stateObjectValue(value);
        String packetId = stateText(plan, "packetId");
        ObjectNode saved;
        if ("CONTINUATION".equals(plan.path("kind").asText())) {
          requireFields(plan, Set.of("kind", "run", "packetId", "sliceKey"));
          saved = reopenContinuedSlicePlan(configuration, jobs, store, state, plan);
        } else if ("FINAL_SELECTION".equals(plan.path("kind").asText())) {
          requireFields(plan, Set.of("kind", "packetId", "originalRun", "originalConfiguration",
              "planJobKey", "selection"));
          saved = reopenCumulativeFinalSelection(configuration, state, plan, packetId);
        } else {
          requireFields(plan, Set.of("packetId", "originalRun", "originalConfiguration", "planJobKey"));
          saved = certifiedCumulativePlan(configuration, state, plan, packetId);
        }
        if (currentPlans.putIfAbsent(packetId, saved) != null) throw failure("ACTIVITY_CUMULATIVE_DUPLICATE_PLAN");
      }
      List<ActivityHistoricalReuseResolver.VerifiedSlice> slices = new java.util.ArrayList<>();
      for (JsonNode value : declaration.path("slices")) {
        ObjectNode source = stateObjectValue(value);
        String type = stateText(source, "kind");
        if ("SETTLED".equals(type)) {
          slices.add(certifySettledCumulativeSlice(configuration, jobs, state, source, resolver, settledLedgers));
          continue;
        }
        var parent = AnalysisRunId.parse(stateText(source, "run"));
        requireCodeReadingBatchSource(configuration, store, state, parent);
        var publication = reopenCodeReadingActivitiesForReuse(configuration, store, state, parent);
        String packetId = stateText(source, "packetId");
        var packet = materials.packets().stream().filter(item -> packetId.equals(item.packetId()))
            .findFirst().orElseThrow(() -> failure("ACTIVITY_CUMULATIVE_PACKET_MISSING"));
        if ("NATIVE".equals(type)) {
          requireFields(source, Set.of("kind", "run", "packetId", "sliceKey", "jobKey",
              "originalRun", "originalConfiguration", "planJobKey"));
          var plan = certifiedCumulativePlan(configuration, state, source, packetId);
          slices.add(resolver.certifySlice(packet, plan, stateText(source, "sliceKey"), parent,
              activityRecoveryDigest(source, "jobKey"), publication));
        } else if ("CONTINUATION".equals(type)) {
          requireFields(source, Set.of("kind", "run", "packetId", "sliceKey"));
          var plan = reopenContinuedSlicePlan(configuration, jobs, store, state, source);
          var proof = continuationSliceProof(jobs, parent);
          String jobKey = activityRecoveryDigest(stateObject(proof, "preparation"), "sliceJobKey");
          slices.add(resolver.certifySlice(packet, plan, stateText(source, "sliceKey"), parent, jobKey, publication));
        } else if ("RECOVERED".equals(type) || "CAPTURED".equals(type)) {
          var required = new HashSet<>(Set.of("kind", "run", "packetId", "originalRun",
              "originalConfiguration", "recoveryConfiguration", "draftReservationId", "draftSha256"));
          boolean settledReview = "RECOVERED".equals(type) && source.has("failedReviewReservationId");
          if (settledReview) required.addAll(Set.of("failedReviewReservationId", "planJobKey"));
          if (source.has("childCaptureDirectory")) required.add("childCaptureDirectory");
          if ("CAPTURED".equals(type)) {
            required.addAll(Set.of("reviewReservationId", "reviewSha256"));
            if (source.has("reviewChildCaptureDirectory")) {
              required.addAll(Set.of("reviewChildCaptureDirectory", "reviewChildCaptureReceipt"));
            }
          }
          requireFields(source, required);
          var original = RepositoryRunConfiguration.load(argumentPath(stateText(source, "originalConfiguration")));
          var originalRun = AnalysisRunId.parse(stateText(source, "originalRun"));
          var originalJobs = original.requireModelJobsForStorage();
          var recovery = RepositoryRunConfiguration.load(argumentPath(stateText(source, "recoveryConfiguration")));
          var recoveryJobs = recovery.requireModelJobsForStorage();
          if (settledReview && (source.has("childCaptureDirectory")
              || !compactActivityReviewProfile(original.activityProfile(), recovery.activityProfile()))) {
            throw failure("ACTIVITY_REVIEW_RECOVERY_CONFIGURATION_MISMATCH");
          }
          verifyContinuationLedgerLineage(jobs, originalJobs, originalRun);
          verifyContinuationLedgerLineage(jobs, recoveryJobs, parent);
          var frozen = authenticateActivityContinuationOriginal(configuration, original, state, originalRun);
          var originStore = new PrivateModelJobResultStore(originalJobs.journalDirectory(), originalRun, "configured-reading");
          var originBudget = reopenSharedReadingBudget(originStore, originalJobs.readingBudget());
          var reservation = activityRecoveryDigest(source, "draftReservationId");
          var draft = settledReview
              ? authenticateSettledActivityReviewDraft(source, originalRun, originalJobs, originStore,
                  originBudget, reservation, frozen, configuration.canonicalJson())
              : authenticateRecoveredActivityDraft(source, originalRun, originalJobs, originStore, originBudget,
                  reservation, frozen, configuration.canonicalJson(), "CAPTURED".equals(type));
          var verifier = ActivityExplainer.forExecution(activityReviewVerificationConfiguration(recovery, recoveryJobs, parent));
          ActivityExplanationResult rederived;
          if ("CAPTURED".equals(type)) {
            var captured = authenticateActivityCapturedReview(source, originalRun, originalJobs, originStore,
                originBudget, configuration.canonicalJson());
            rederived = verifier.reopenCapturedReview(packet, original.activityProfile(), draft, captured);
          } else {
            rederived = verifier.reopenRecoveredReview(packet, recovery.activityProfile(), draft);
          }
          slices.add(resolver.certifyReopenedSlice(packet, draft, parent, publication, rederived));
        } else {
          throw failure("ACTIVITY_CUMULATIVE_SLICE_KIND_INVALID");
        }
      }
      return resolver.aggregate(materials, baseline, currentPlans, slices, coverageBasis);
    } finally {
      settledLedgers.values().forEach(ledger -> ledger.completed().close());
    }
  }

  private record SettledActivityLedger(PrivateModelJobResultStore.ReadingBudgetBinding binding,
      PrivateModelJobResultStore.CompletedOntologyReadingVerification completed) {}

  private static SettledActivityLedger openSettledActivityLedger(PrivateModelJobResultStore owner,
      ObjectNode history, ObjectNode dispatch) {
    PrivateModelJobResultStore.ReadingBudgetBinding bound;
    if (history.equals(dispatch)) {
      // A conventional frozen identity can be reconstructed without scanning any events. The
      // completed view subsequently authenticates both the exact limits and every ledger event.
      bound = owner.bindFrozenOntologyReadingBudget(stateText(history, "cohortId"),
          stateText(history, "sourceBasisSha256"), sharedReadingBudgetEntries(history),
          statePositiveInt(history, "maxStarts"), statePositiveInt(history, "maxConcurrency"));
    } else {
      bound = reopenSharedReadingBudget(owner, history);
      owner.verifyOntologyReadingBudgetContinuation(bound, reopenSharedReadingBudget(owner, dispatch));
    }
    return new SettledActivityLedger(bound, owner.openCompletedOntologyReadingVerification(bound));
  }

  private static ActivityHistoricalReuseResolver.VerifiedSlice certifySettledCumulativeSlice(
      RepositoryRunConfiguration configuration, ModelJobsConfiguration jobs, CodeReadingMaterialInput state,
      ObjectNode source, ActivityHistoricalReuseResolver resolver,
      Map<ImmutableBytes, SettledActivityLedger> settledLedgers) throws IOException {
    requireFields(source, Set.of("kind", "originalRun", "originalConfiguration", "packetId", "sliceKey",
        "planJobKey", "draftReservationId", "draftSha256", "reviewReservationId", "reviewSha256"));
    var original = RepositoryRunConfiguration.load(argumentPath(stateText(source, "originalConfiguration")));
    var originalRun = AnalysisRunId.parse(stateText(source, "originalRun"));
    var originalJobs = original.requireModelJobsForStorage();
    requireContinuationJournal(jobs, originalJobs);
    var frozen = authenticateActivityContinuationOriginal(configuration, original, state, originalRun);
    var codec = configuration.canonicalJson();
    String packetId = stateText(source, "packetId");
    var packet = state.authenticatedMaterials().packets().stream()
        .filter(item -> packetId.equals(item.packetId()))
        .findFirst().orElseThrow(() -> failure("ACTIVITY_CUMULATIVE_PACKET_MISSING"));
    var originalActivity = new PrivateModelJobResultStore(originalJobs.journalDirectory(), originalRun, "activity");
    var plan = originalActivity.readActivityReadingPlan(activityRecoveryDigest(source, "planJobKey"))
        .orElseThrow(() -> failure("ACTIVITY_CONTINUATION_ORIGINAL_PLAN_MISSING"));
    if (!packetId.equals(stateText(plan, "packetId"))) throw failure("ACTIVITY_CUMULATIVE_PLAN_PACKET_MISMATCH");
    var originalProvider = new PrivateModelJobResultStore(originalJobs.journalDirectory(), originalRun, "configured-reading");
    ObjectNode originalBudget = originalJobs.readingBudget();
    var ledger = settledLedgers.computeIfAbsent(codec.encodeCanonical(originalBudget),
        key -> openSettledActivityLedger(originalProvider, originalBudget, jobs.readingBudget()));
    var budget = ledger.binding();
    var draft = authenticateRecoveredActivityDraft(source, originalRun, originalJobs, originalProvider, budget,
        activityRecoveryDigest(source, "draftReservationId"), frozen, codec, true, plan, ledger.completed());
    var draftRequest = draft.savedDraftRequest();
    if (!stateText(source, "sliceKey").equals(draftRequest.at("/input/interpretationScope/sliceKey").asText())) {
      throw failure("ACTIVITY_CUMULATIVE_SETTLED_SLICE_MISMATCH");
    }
    var review = authenticateActivityCapturedReview(source, originalRun, originalJobs, originalProvider, budget, codec,
        ledger.completed());
    var verifier = ActivityExplainer.forExecution(activityReviewVerificationConfiguration(original, originalJobs, originalRun));
    var rederived = verifier.rederiveCapturedReview(packet, original.activityProfile(), draft, review);
    return resolver.certifySettledSlice(packet, originalRun, activityRecoveryDigest(draftRequest, "jobKey"),
        draft, review, rederived);
  }

  private static ObjectNode continuationSliceProof(ModelJobsConfiguration jobs, AnalysisRunId owner) {
    return new PrivateModelJobResultStore(jobs.journalDirectory(), owner, "activity")
        .readActivityReadingPlan("activity-continuation-slice")
        .orElseThrow(() -> failure("ACTIVITY_CONTINUATION_SLICE_PROOF_MISSING"));
  }

  private static ObjectNode reopenContinuedSlicePlan(RepositoryRunConfiguration configuration,
      ModelJobsConfiguration jobs, RunStoreHandle store, CodeReadingMaterialInput state, ObjectNode reference) {
    AnalysisRunId owner = AnalysisRunId.parse(stateText(reference, "run"));
    requireCodeReadingBatchSource(configuration, store, state, owner);
    var frozen = RunStoreBootstrap.reopenPersistedAnalysisRunRequest(store, owner).request().candidateSeriesRef();
    String expected = frozen.sha256().value();
    if (!(("activity-continuation-slice:" + expected).equals(frozen.artifactId().value()))) {
      throw failure("ACTIVITY_CONTINUATION_SLICE_PROOF_MISMATCH");
    }
    var proof = continuationSliceProof(jobs, owner);
    var preparation = stateObject(proof, "preparation");
    if (!state.materialBasisSha256().equals(preparation.path("materialBasisSha256").asText())) {
      throw failure("ACTIVITY_CONTINUATION_SLICE_PROOF_MISMATCH");
    }
    return verifyContinuedSlicePlan(configuration.canonicalJson(), proof, owner.value(), expected,
        stateText(reference, "packetId"), stateText(reference, "sliceKey"));
  }

  static ObjectNode verifyContinuedSlicePlan(CanonicalJsonCodec codec, ObjectNode proof, String owner,
      String preparationSha, String packetId, String sliceKey) {
    requireFields(proof, Set.of("destinationRun", "preparation", "plan"));
    var preparation = stateObject(proof, "preparation");
    var plan = stateObject(proof, "plan");
    if (!owner.equals(proof.path("destinationRun").asText())
        || !"SLICE".equals(preparation.path("target").asText())
        || !packetId.equals(preparation.at("/intent/packetId").asText())
        || !packetId.equals(plan.path("packetId").asText())
        || !sliceKey.equals(preparation.path("sliceKey").asText())
        || !preparationSha.equals(sha256(codec.encodeCanonical(preparation).copyToByteArray()))
        || !sha256(codec.encodeCanonical(plan).copyToByteArray())
            .equals(preparation.path("continuationPlanSha256").asText())) {
      throw failure("ACTIVITY_CONTINUATION_SLICE_PROOF_MISMATCH");
    }
    return plan;
  }

  private static ObjectNode certifiedCumulativePlan(RepositoryRunConfiguration configuration, CodeReadingMaterialInput state,
      ObjectNode declaration, String packetId) {
    var original = RepositoryRunConfiguration.load(argumentPath(stateText(declaration, "originalConfiguration")));
    var originalRun = AnalysisRunId.parse(stateText(declaration, "originalRun"));
    var originalJobs = original.requireModelJobsForStorage();
    var currentJobs = configuration.requireModelJobsForStorage();
    verifyContinuationLedgerLineage(currentJobs, originalJobs, originalRun);
    authenticateActivityContinuationOriginal(configuration, original, state, originalRun);
    var store = new PrivateModelJobResultStore(originalJobs.journalDirectory(), originalRun, "activity");
    var saved = store.readActivityReadingPlan(activityRecoveryDigest(declaration, "planJobKey"))
        .orElseThrow(() -> failure("ACTIVITY_CONTINUATION_ORIGINAL_PLAN_MISSING"));
    if (!packetId.equals(stateText(saved, "packetId"))) throw failure("ACTIVITY_CUMULATIVE_PLAN_PACKET_MISMATCH");
    return saved;
  }

  private static ObjectNode reopenCumulativeFinalSelection(RepositoryRunConfiguration configuration,
      CodeReadingMaterialInput state, ObjectNode declaration, String packetId) throws IOException {
    var original = RepositoryRunConfiguration.load(argumentPath(stateText(declaration, "originalConfiguration")));
    var originalRun = AnalysisRunId.parse(stateText(declaration, "originalRun"));
    var originalJobs = original.requireModelJobsForStorage();
    requireContinuationJournal(configuration.requireModelJobsForStorage(), originalJobs);
    var frozen = authenticateActivityContinuationOriginal(configuration, original, state, originalRun);
    var packet = state.authenticatedMaterials().packets().stream()
        .filter(item -> packetId.equals(item.packetId())).findFirst()
        .orElseThrow(() -> failure("ACTIVITY_CUMULATIVE_PACKET_MISSING"));
    var stages = new PrivateModelJobResultStore(originalJobs.journalDirectory(), originalRun, "activity");
    var view = new ActivityMaterialProjector().project(packet, original.activityProfile());
    var origin = new ActivitySelectionOrigin(original, originalJobs, stages, view, declaration,
        sha256(configuration.canonicalJson().encodeCanonical(frozen).copyToByteArray()));
    var saved = reopenActivityContinuationSelection(configuration, state, origin,
        stateObject(declaration, "selection")).plan().toPrivateRecord();
    if (!packetId.equals(stateText(saved, "packetId")) || !saved.path("finishReading").asBoolean()
        || saved.path("remainingNavigationPages").asInt(-1) != 0) {
      throw failure("ACTIVITY_CUMULATIVE_SELECTION_NOT_FINAL");
    }
    return saved;
  }

  private static ObjectNode stateObjectValue(JsonNode element) {
    if (!(element instanceof ObjectNode value)) throw failure("ACTIVITY_CONTINUATION_DECLARATION_INVALID");
    return value;
  }

  private static void executeRecoveredActivityReview(
      RepositoryRunConfiguration configuration, Arguments arguments, PrintWriter output) {
    Path declarationPath = arguments.activityReviewResume();
    ObjectNode declaration = readActivityRecoveryObject(declarationPath);
    boolean childCapture = declaration.has("childCaptureDirectory");
    boolean settledReview = declaration.has("failedReviewReservationId");
    Set<String> fields = new HashSet<>(Set.of(
        "originalConfiguration", "originalRun", "baselineRun", "draftReservationId", "draftSha256"));
    if (childCapture) fields.add("childCaptureDirectory");
    if (settledReview) fields.addAll(Set.of("failedReviewReservationId", "planJobKey"));
    requireFields(declaration, fields);
    AnalysisRunId originalRun = AnalysisRunId.parse(stateText(declaration, "originalRun"));
    AnalysisRunId baselineRun = AnalysisRunId.parse(stateText(declaration, "baselineRun"));
    String reservation = activityRecoveryDigest(declaration, "draftReservationId");
    RepositoryRunConfiguration original = RepositoryRunConfiguration.load(
        argumentPath(stateText(declaration, "originalConfiguration")));
    ModelJobsConfiguration originalJobs = original.requireModelJobsForStorage();
    ModelJobsConfiguration currentJobs = configuration.requireModelJobsForStorage();
    var before = originalJobs.requireCurrentSerialCodexProvider();
    var current = currentJobs.requireCurrentSerialCodexProvider();
    if (originalJobs.readingBudget() == null
        || (!settledReview && !originalJobs.readingBudget().equals(currentJobs.readingBudget()))
        || !(settledReview ? "fast" : "default").equals(current.serviceTier())
        || !"fast".equals(before.serviceTier())
        || !before.model().equals(current.model())
        || !before.reasoningEffort().equals(current.reasoningEffort())
        || !(settledReview
            ? !childCapture && compactActivityReviewProfile(original.activityProfile(), configuration.activityProfile())
            : original.activityProfile().equals(configuration.activityProfile()))
        || !original.activityReadingProfile().equals(configuration.activityReadingProfile())
        || originalRun.equals(baselineRun)) {
      throw failure("ACTIVITY_REVIEW_RECOVERY_CONFIGURATION_MISMATCH");
    }
    if (settledReview) verifyContinuationLedgerLineage(currentJobs, originalJobs, originalRun);
    CodeReadingMaterialInput state = loadCodeReadingInput(
        configuration, arguments.materialRunId(), arguments.technicalConfiguration());
    requireSharedReadingBudget(currentJobs, state);
    var originStore = new PrivateModelJobResultStore(originalJobs.journalDirectory(), originalRun,
        "configured-reading");
    var originBudget = reopenSharedReadingBudget(originStore, originalJobs.readingBudget());
    String target = sha256((originBudget.cohortId() + "\n" + originalRun.value() + "\n" + reservation)
        .getBytes(StandardCharsets.UTF_8));
    Path binding = currentJobs.journalDirectory().resolve("activity-review-resume-" + target + ".json");
    Path lock = currentJobs.journalDirectory().resolve("activity-review-resume-" + target + ".lock");
    try (RunStoreHandle originalStore = RunStoreBootstrap.open(original.runStore());
         RunStoreHandle store = RunStoreBootstrap.open(configuration.runStore());
         FileChannel channel = FileChannel.open(lock, StandardOpenOption.CREATE, StandardOpenOption.WRITE,
             LinkOption.NOFOLLOW_LINKS);
         var held = channel.tryLock()) {
      if (held == null) throw failure("ACTIVITY_REVIEW_RECOVERY_BUSY");
      var lifecycle = RunStoreBootstrap.reopenAnalysisRun(originalStore, originalRun).lifecycleState();
      if ((settledReview
          ? !Set.of(AnalysisRunLifecycleState.FAILED, AnalysisRunLifecycleState.FINISHED).contains(lifecycle)
          : lifecycle != AnalysisRunLifecycleState.RUNNING)
          || !state.verifiedSourceBasis().equals(
              RunStoreBootstrap.reopenPersistedAnalysisRunRequest(originalStore, originalRun)
                  .request().selectedSourceBasis())) {
        throw failure("ACTIVITY_REVIEW_RECOVERY_ORIGINAL_RUN_MISMATCH");
      }
      ObjectNode frozen = readModelJobExecutionConfiguration(originalJobs, originalRun);
      requireCodeReadingModelJobExecutionConfiguration(frozen);
      if (!originalRun.value().equals(stateText(frozen, "modelBatchId"))
          || !state.sourceRunId().value().equals(stateText(frozen, "sourceRunId"))
          || !originalJobs.canonicalSha256().equals(stateText(frozen, "modelJobsSha256"))
          || !configuration.canonicalJson().encodeCanonical(originalJobs.normalizedNonSecretDocument())
              .equals(configuration.canonicalJson().encodeCanonical(frozen.path("modelJobs")))
          || !state.materialBasisSha256().equals(stateText(frozen, "materialBasisSha256"))
          || !state.readingMaterialCheckpoint().equals(SavedCodeReadingMaterialRunStateCodec
              .loadCheckpoint(stateObject(frozen, "readingMaterialCheckpoint")))
          || !activityReadingProfileJson(original.activityReadingProfile()).equals(frozen.path("activityReading"))) {
        throw failure("ACTIVITY_REVIEW_RECOVERY_ORIGINAL_FREEZE_MISMATCH");
      }
      requireCodeReadingBatchSource(configuration, store, state, baselineRun);
      ActivityExplanationResult baseline = reopenCodeReadingActivitiesForReuse(configuration, store, state, baselineRun);
      CanonicalAnalysisStepArtifactStore steps = inputStepArtifacts(configuration, store);
      CodeReadingMaterialSet materials = reopenCodeReadingInput(configuration, state, steps);
      var codec = configuration.canonicalJson();
      ActivityExplainer.RecoveredDraft recovered = settledReview
          ? authenticateSettledActivityReviewDraft(declaration, originalRun, originalJobs,
              originStore, originBudget, reservation, frozen, codec)
          : authenticateRecoveredActivityDraft(declaration, originalRun, originalJobs, originStore,
              originBudget, reservation, frozen, codec);
      String packetId = recovered.savedReadingPlan().path("packetId").asText();
      CodeReadingMaterialSet.Packet packet = materials.packets().stream()
          .filter(item -> item.packetId().equals(packetId)).findFirst()
          .orElseThrow(() -> failure("ACTIVITY_REVIEW_RECOVERY_PACKET_MISSING"));
      if (baseline.packetCompletion().orElseThrow().stream().noneMatch(item ->
          item.packetId().equals(packetId) && item.completion() != ActivityPacketCompletion.Completion.COMPLETE)) {
        throw failure("ACTIVITY_REVIEW_RECOVERY_BASELINE_SCOPE_MISMATCH");
      }
      if (settledReview) {
        var verifier = ActivityExplainer.forExecution(activityReviewVerificationConfiguration(
            configuration, currentJobs, originalRun));
        verifier.prepareRecoveredDraftReview(packet, configuration.activityProfile(), recovered);
      }
      AnalysisRunRequest batchRequest = modelBatchRequest(codeReadingSourceRequest(configuration, store, state),
          state.verifiedSourceBasis(), artifactReference(configuration.policyRegistry().reference()));
      ObjectNode frozenTarget = declaration.deepCopy();
      frozenTarget.set("origin", recovered.origin());
      frozenTarget.put("currentModelJobsSha256", currentJobs.canonicalSha256());
      frozenTarget.put("materialBasisSha256", state.materialBasisSha256());
      frozenTarget.put("baselineReceipt", baseline.checkpoint().moduleReceiptId().value());
      ObjectNode existing = Files.exists(binding, LinkOption.NOFOLLOW_LINKS)
          ? readActivityRecoveryObject(binding) : null;
      AnalysisRunId destination;
      if (existing == null) {
        AnalysisRunReference queued = queuedRun(store, null, null, batchRequest);
        destination = queued.runId();
        frozenTarget.put("destinationRun", destination.value());
        writeIdempotentlyAtomically(binding, configuration.canonicalJson().encodeCanonical(frozenTarget).copyToByteArray(),
            "ACTIVITY_REVIEW_RECOVERY_BINDING_INVALID", "ACTIVITY_REVIEW_RECOVERY_BINDING_CONFLICT",
            "ACTIVITY_REVIEW_RECOVERY_BINDING_WRITE_FAILED");
      } else {
        destination = AnalysisRunId.parse(stateText(existing, "destinationRun"));
        if (!frozenTarget.put("destinationRun", destination.value()).equals(existing)) {
          throw failure("ACTIVITY_REVIEW_RECOVERY_BINDING_CONFLICT");
        }
      }
      var run = RunStoreBootstrap.reopenAnalysisRun(store, destination);
      if (!batchRequest.equals(RunStoreBootstrap.reopenPersistedAnalysisRunRequest(store, destination).request())) {
        throw failure("ACTIVITY_REVIEW_RECOVERY_DESTINATION_REQUEST_MISMATCH");
      }
      CanonicalModuleArtifactStore modules = moduleArtifacts(configuration, store);
      if (run.lifecycleState() != AnalysisRunLifecycleState.QUEUED) {
        var saved = RunStoreBootstrap.reopenAnalysisRunOutput(store, destination)
            .filter(AnalysisRunOutput::hasActivityCheckpoint);
        var verifier = ActivityExplainer.forExecution(activityReviewVerificationConfiguration(
            configuration, currentJobs, destination));
        var expected = isolatedActivityReviewResult(materials, packetId,
            verifier.reopenRecoveredReview(packet, configuration.activityProfile(), recovered));
        if (saved.isEmpty()) {
          if (run.lifecycleState() == AnalysisRunLifecycleState.FAILED) {
            RunStoreBootstrap.transitionAnalysisRun(store, destination, AnalysisRunLifecycleState.FAILED,
                AnalysisRunLifecycleState.RUNNING);
          } else if (run.lifecycleState() != AnalysisRunLifecycleState.RUNNING) {
            throw failure("ACTIVITY_REVIEW_RECOVERY_DESTINATION_STATE_MISMATCH");
          }
          AnalysisRunOutput restored = publishRecoveredActivityReview(
              configuration, state, steps, modules, materials, destination, batchRequest, expected);
          RunStoreBootstrap.recordAnalysisRunOutput(store, destination, restored);
          RunStoreBootstrap.transitionAnalysisRun(store, destination, AnalysisRunLifecycleState.RUNNING,
              AnalysisRunLifecycleState.FAILED);
          printActivityRecovery(output, destination, baselineRun, restored.activityCheckpoint(), "SAVED_REVIEW_PUBLISHED");
          return;
        }
        var checkpoint = saved.get().activityCheckpoint();
        var actual = new ActivityExplanationCheckpointReader(modules).reopen(checkpoint);
        if (!samePublishedActivities(expected, actual)) {
          throw failure("ACTIVITY_REVIEW_RECOVERY_PUBLICATION_MISMATCH");
        }
        if (run.lifecycleState() == AnalysisRunLifecycleState.RUNNING) {
          RunStoreBootstrap.transitionAnalysisRun(store, destination, AnalysisRunLifecycleState.RUNNING,
              AnalysisRunLifecycleState.FAILED);
        }
        printActivityRecovery(output, destination, baselineRun, checkpoint, "REOPENED");
        return;
      }
      queuedRun(store, null, destination, batchRequest);
      currentJobs.requireActivityCapacity();
      var verifier = ActivityExplainer.forExecution(activityReviewVerificationConfiguration(
          configuration, currentJobs, destination));
      var prepared = verifier.prepareRecoveredDraftReview(packet, configuration.activityProfile(), recovered);
      output.printf("reviewPacket=%s%nreviewSlice=%s%nreviewInputSha256=%s%nreviewSchemaSha256=%s%n",
          packetId, prepared.sliceKey(), prepared.inputSha256(), prepared.outputSchemaSha256());
      output.flush();
      configuration.requireModelJobsForExecution();
      var coordinator = RepositoryAnalysisRunCoordinator.configured(request -> {
        if (request.intent() != AnalysisExecutionIntent.EXPLAIN_ACTIVITIES || !destination.equals(request.runId())) {
          throw failure("ANALYSIS_EXECUTION_INTENT_INVALID");
        }
        var explainer = ActivityExplainer.forExecution(modelJobExecutionConfiguration(
            currentJobs, destination, null, configuration.activityReadingProfile()));
        var selected = explainer.reviewRecoveredDraft(packet, configuration.activityProfile(), recovered);
        var published = isolatedActivityReviewResult(materials, packetId, selected);
        return publishRecoveredActivityReview(
            configuration, state, steps, modules, materials, destination, batchRequest, published);
      });
      var finished = new LocalRepositoryAnalysisAgent(store, coordinator).executeStep(
          new AnalysisStepExecutionRequest(destination, AnalysisExecutionIntent.EXPLAIN_ACTIVITIES, null, null));
      var saved = RunStoreBootstrap.reopenAnalysisRunOutput(store, finished.runId())
          .filter(AnalysisRunOutput::hasActivityCheckpoint)
          .orElseThrow(() -> failure("ACTIVITY_REVIEW_RECOVERY_NOT_PUBLISHED"));
      printActivityRecovery(output, destination, baselineRun, saved.activityCheckpoint(), "PUBLISHED");
    } catch (OverlappingFileLockException busy) {
      throw failure("ACTIVITY_REVIEW_RECOVERY_BUSY", busy);
    } catch (IOException unavailable) {
      throw failure("ACTIVITY_REVIEW_RECOVERY_IO_FAILED", unavailable);
    }
  }

  private static AnalysisRunOutput publishRecoveredActivityReview(
      RepositoryRunConfiguration configuration, CodeReadingMaterialInput state,
      CanonicalAnalysisStepArtifactStore steps, CanonicalModuleArtifactStore modules,
      CodeReadingMaterialSet materials, AnalysisRunId destination, AnalysisRunRequest request,
      ActivityExplanationResult published) {
    var checkpoint = activityCheckpointPublisher(configuration, modules).publishStep05(
        destination, state.readingMaterialCheckpoint(), steps, artifactControls(request), materials,
        published.reviewedActivities(), published.coverage(), published.unexplainedActivityEntries(),
        published.packetCompletion().orElseThrow());
    return withSelectedSourceBasis(codeReadingActivityOutput(state, state.sourceRunId(),
        state.readingMaterialCheckpoint(), checkpoint, false), state.verifiedSourceBasis());
  }

  private static void printActivityRecovery(PrintWriter output, AnalysisRunId destination,
      AnalysisRunId baseline, org.sourceanalysis.app.artifact.ModulePublicationReference checkpoint,
      String disposition) {
    output.printf("modelBatchId=%s%nbaselineModelBatchId=%s%nactivityCheckpoint=%s%nreviewRecovery=%s%n",
        destination.value(), baseline.value(), checkpoint.moduleReceiptId().value(), disposition);
  }

  private static ModelJobExecutionConfiguration activityReviewVerificationConfiguration(
      RepositoryRunConfiguration configuration, ModelJobsConfiguration jobs, AnalysisRunId run) {
    String key = jobs.requireCurrentSerialCodexProviderKey();
    ModelJobProviderConfiguration provider = jobs.provider(key);
    var runtime = new ModelRuntimeIdentityV1(
        provider.fast() ? "codex_subscription_fast" : "codex_subscription",
        provider.model(), provider.reasoningEffort(), "read-only");
    return new ModelJobExecutionConfiguration(jobs.maxConcurrentJobs(),
        Map.of(key, new ModelJobProviderBinding(key, provider.quotaScope(), provider.maxConcurrentJobs(),
            List.of(request -> { throw failure("ACTIVITY_REVIEW_RECOVERY_READ_ONLY"); }), runtime, provider.capacity())),
        jobs.routing(), jobs.journalDirectory(), run, null, jobs.activityRetry(), configuration.activityReadingProfile(), null);
  }

  private static boolean compactActivityReviewProfile(
      ActivityExplanationProfile original, ActivityExplanationProfile current) {
    return !original.compactReviewJson() && current.equals(new ActivityExplanationProfile(
        original.maxModelInputBytes(), original.maxModelOutputBytes(), original.maxActivitiesPerMaterial(),
        original.maxValuesPerField(), original.maxTextCharsPerValue(), true));
  }

  private static ActivityExplainer.RecoveredDraft authenticateSettledActivityReviewDraft(
      ObjectNode declaration, AnalysisRunId originalRun, ModelJobsConfiguration jobs,
      PrivateModelJobResultStore providerStore, PrivateModelJobResultStore.ReadingBudgetBinding budget,
      String draftReservation, ObjectNode frozen, CanonicalJsonCodec codec) throws IOException {
    var stages = new PrivateModelJobResultStore(jobs.journalDirectory(), originalRun, "activity");
    var plan = stages.readActivityReadingPlan(activityRecoveryDigest(declaration, "planJobKey"))
        .orElseThrow(() -> failure("ACTIVITY_CONTINUATION_ORIGINAL_PLAN_MISSING"));
    var draft = authenticateRecoveredActivityDraft(declaration, originalRun, jobs, providerStore, budget,
        draftReservation, frozen, codec, true, plan, null);
    String reservation = activityRecoveryDigest(declaration, "failedReviewReservationId");
    var sent = providerStore.readStageAttemptRecord(reservation, "provider-call", 1, "request")
        .orElseThrow(() -> failure("ACTIVITY_REVIEW_RECOVERY_PROVIDER_REQUEST_MISSING"));
    var outcome = providerStore.readStageAttemptRecord(reservation, "provider-call", 1, "outcome")
        .orElseThrow(() -> failure("ACTIVITY_REVIEW_RECOVERY_PROVIDER_OUTCOME_MISSING"));
    var savedDraft = draft.savedDraftRequest();
    String jobKey = activityRecoveryDigest(savedDraft, "jobKey");
    var binding = stateObject(sent, "binding");
    String prefix = "activity:" + jobKey + ":activity_review:attempt-";
    String task = stateText(binding, "taskKey");
    if (!task.startsWith(prefix) || !task.substring(prefix.length()).matches("[1-9][0-9]{0,8}")) {
      throw failure("ACTIVITY_REVIEW_RECOVERY_SETTLED_REVIEW_MISMATCH");
    }
    int attempt = Integer.parseInt(task.substring(prefix.length()));
    var request = stages.readStageAttemptRecord(jobKey, "REVIEW", attempt, "request")
        .orElseThrow(() -> failure("ACTIVITY_REVIEW_RECOVERY_SETTLED_REVIEW_MISMATCH"));
    var nativeOutcome = stages.readStageAttemptRecord(jobKey, "REVIEW", attempt, "outcome")
        .orElseThrow(() -> failure("ACTIVITY_REVIEW_RECOVERY_SETTLED_REVIEW_MISMATCH"));
    var input = codec.encodeCanonical(stateObject(request, "input"));
    var schema = codec.encodeCanonical(stateObject(request, "outputSchema"));
    String instructions = stateText(request, "systemInstructions");
    var wire = new StructuredModelRequest(task, "ACTIVITY_REVIEW", instructions, input, schema,
        statePositiveInt(request, "maxOutputBytes"));
    if (!"model-job-stage-request-v1".equals(request.path("schemaVersion").asText())
        || !"REVIEW".equals(request.path("stageKey").asText())
        || !"ACTIVITY_REVIEW".equals(request.path("taskKind").asText())
        || !jobKey.equals(request.path("jobKey").asText()) || !task.equals(request.path("taskId").asText())
        || request.path("attemptOrdinal").asInt(-1) != attempt
        || !request.path("providerBindingKey").equals(savedDraft.path("providerBindingKey"))
        || !request.path("quotaScope").equals(savedDraft.path("quotaScope"))
        || wire.maxOutputBytes() != savedDraft.path("maxOutputBytes").asInt(-1)
        || !"FAILED".equals(nativeOutcome.path("status").asText())
        || !nativeOutcome.path("requestStarted").asBoolean() || !nativeOutcome.path("requestEnded").asBoolean()
        || stages.readStageSuccess(jobKey, "REVIEW").isPresent()) {
      throw failure("ACTIVITY_REVIEW_RECOVERY_SETTLED_REVIEW_MISMATCH");
    }
    verifySettledActivityReviewCall(originalRun, jobs, providerStore, budget, reservation,
        wire, draft.runtimeIdentity(), sent, outcome);
    var origin = draft.origin();
    origin.putObject("settledReviewFailure").put("reservationId", reservation)
        .put("reviewInputSha256", sha256(input.copyToByteArray()))
        .put("reviewSchemaSha256", sha256(schema.copyToByteArray()))
        .put("reviewPromptSha256", sha256(instructions.getBytes(StandardCharsets.UTF_8)))
        .put("providerOutcomeSha256", sha256(codec.encodeCanonical(outcome).copyToByteArray()));
    return new ActivityExplainer.RecoveredDraft(draft.savedReadingPlan(), savedDraft,
        draft.rawDraft(), draft.runtimeIdentity(), origin);
  }

  private static void verifySettledActivityReviewCall(AnalysisRunId originalRun, ModelJobsConfiguration jobs,
      PrivateModelJobResultStore providerStore, PrivateModelJobResultStore.ReadingBudgetBinding budget,
      String reservation, StructuredModelRequest request, ModelRuntimeIdentityV1 runtime,
      ObjectNode sent, ObjectNode outcome) {
    String providerKey = jobs.requireCurrentSerialCodexProviderKey();
    var provider = jobs.provider(providerKey);
    var identity = configuredReadingExecutionIdentity(originalRun, providerKey, provider);
    String logical = SharedReadingBudgetProvider.logicalKey(request);
    byte[] stdin = request.presentedPrompt().getBytes(StandardCharsets.UTF_8);
    var schema = request.outputJsonSchema();
    var binding = stateObject(sent, "binding");
    if (!reservation.equals(SharedReadingBudgetProvider.physicalKey(identity, request))
        || !reservation.equals(binding.path("physicalAttemptKey").asText())
        || !logical.equals(binding.path("logicalRequestKey").asText())
        || !"ACTIVITY_REVIEW".equals(binding.path("kind").asText())
        || !originalRun.value().equals(binding.path("runId").asText())
        || !budget.cohortId().equals(binding.path("cohortId").asText())
        || !RunJournalStructuredProvider.requestKey(request, runtime).equals(binding.path("requestKey").asText())
        || !sha256(stdin).equals(sent.at("/details/stdinSha256").asText())
        || stdin.length != sent.at("/details/stdinUtf8Bytes").asInt(-1)
        || !sha256(schema.copyToByteArray()).equals(sent.at("/details/schemaSha256").asText())
        || schema.size() != sent.at("/details/schemaUtf8Bytes").asInt(-1)
        || !provider.serviceTier().equals(sent.at("/details/serviceTier").asText())
        || provider.fast() != sent.at("/details/fastMode").asBoolean()
        || !"REQUEST".equals(sent.path("event").asText()) || !"OUTCOME".equals(outcome.path("event").asText())
        || !binding.equals(outcome.path("binding")) || !sent.path("invocationId").equals(outcome.path("invocationId"))
        || !outcome.at("/details/requestStarted").asBoolean() || !outcome.at("/details/requestEnded").asBoolean()
        || outcome.at("/details/exitCode").asInt(0) == 0
        || outcome.at("/details/response/actualBytes").asInt(-1) != 0
        || !"FULL".equals(outcome.at("/details/response/sha256Scope").asText())
        || !sha256(new byte[0]).equals(outcome.at("/details/response/sha256").asText())) {
      throw failure("ACTIVITY_REVIEW_RECOVERY_SETTLED_REVIEW_MISMATCH");
    }
    providerStore.verifyConfiguredReadingReservation(budget, reservation, logical, true);
  }

  private static ActivityExplainer.RecoveredDraft authenticateRecoveredActivityDraft(
      ObjectNode declaration, AnalysisRunId originalRun, ModelJobsConfiguration jobs,
      PrivateModelJobResultStore store, PrivateModelJobResultStore.ReadingBudgetBinding budget,
      String reservation, ObjectNode frozen, CanonicalJsonCodec codec) throws IOException {
    return authenticateRecoveredActivityDraft(declaration, originalRun, jobs, store, budget, reservation,
        frozen, codec, false);
  }

  private static ActivityExplainer.RecoveredDraft authenticateRecoveredActivityDraft(
      ObjectNode declaration, AnalysisRunId originalRun, ModelJobsConfiguration jobs,
      PrivateModelJobResultStore store, PrivateModelJobResultStore.ReadingBudgetBinding budget,
      String reservation, ObjectNode frozen, CanonicalJsonCodec codec, boolean completedDraft) throws IOException {
    return authenticateRecoveredActivityDraft(declaration, originalRun, jobs, store, budget, reservation,
        frozen, codec, completedDraft, null, null);
  }

  private static ActivityExplainer.RecoveredDraft authenticateRecoveredActivityDraft(
      ObjectNode declaration, AnalysisRunId originalRun, ModelJobsConfiguration jobs,
      PrivateModelJobResultStore store, PrivateModelJobResultStore.ReadingBudgetBinding budget,
      String reservation, ObjectNode frozen, CanonicalJsonCodec codec, boolean completedDraft,
      ObjectNode exactPlan, PrivateModelJobResultStore.CompletedOntologyReadingVerification completed) throws IOException {
    ObjectNode sent = store.readStageAttemptRecord(reservation, "provider-call", 1, "request")
        .orElseThrow(() -> failure("ACTIVITY_REVIEW_RECOVERY_PROVIDER_REQUEST_MISSING"));
    ObjectNode binding = stateObject(sent, "binding");
    ObjectNode details = stateObject(sent, "details");
    String task = stateText(binding, "taskKey");
    String[] parts = task.split(":");
    if (parts.length != 4 || !"activity".equals(parts[0]) || !parts[1].matches("[0-9a-f]{64}")
        || !"activity_draft".equals(parts[2]) || !parts[3].matches("attempt-[1-9][0-9]*")
        || !"REQUEST".equals(stateText(sent, "event"))
        || !"ACTIVITY_DRAFT".equals(stateText(binding, "kind"))
        || !originalRun.value().equals(stateText(binding, "runId"))
        || !reservation.equals(stateText(binding, "physicalAttemptKey"))
        || !budget.cohortId().equals(stateText(binding, "cohortId"))
        || !budget.sourceBasisSha256().equals(stateText(binding, "sourceBasisSha256"))
        || budget.maxStarts() != binding.path("maxStarts").asInt(-1)
        || budget.maxConcurrency() != binding.path("maxConcurrency").asInt(-1)
        || !"configured-reading".equals(binding.path("phase").asText())) {
      throw failure("ACTIVITY_REVIEW_RECOVERY_PROVIDER_BINDING_MISMATCH");
    }
    ModelJobProviderConfiguration provider = jobs.requireCurrentSerialCodexProvider();
    if (!provider.serviceTier().equals(details.path("serviceTier").asText())
        || provider.fast() != details.path("fastMode").asBoolean()
        || !provider.model().equals(details.path("model").asText())
        || !provider.reasoningEffort().equals(details.path("reasoningEffort").asText())) {
      throw failure("ACTIVITY_REVIEW_RECOVERY_HISTORICAL_RUNTIME_MISMATCH");
    }
    String logical = activityRecoveryDigest(binding, "logicalRequestKey");
    if (completedDraft) {
      if (completed == null) store.verifyConfiguredReadingReservation(budget, reservation, logical, true);
      else completed.verifyConfiguredReservation(store, budget, reservation, logical);
    } else {
      store.verifyOntologyPreDispatchReservation(budget, reservation, logical);
    }
    Path oldJournal = jobs.journalDirectory().resolve("model-jobs")
        .resolve(originalRun.value().substring("analysis-run:".length()));
    Path activityJournal = oldJournal.resolve("activity");
    ObjectNode stage = readActivityRecoveryObject(
        activityJournal.resolve(parts[1]).resolve("DRAFT").resolve(parts[3]).resolve("request.json"));
    if (!task.equals(stateText(stage, "taskId")) || !"ACTIVITY_DRAFT".equals(stateText(stage, "taskKind"))
        || !jobs.requireCurrentSerialCodexProviderKey().equals(stateText(stage, "providerBindingKey"))
        || !provider.quotaScope().equals(stateText(stage, "quotaScope"))) {
      throw failure("ACTIVITY_REVIEW_RECOVERY_DRAFT_STAGE_MISMATCH");
    }
    var oldRuntime = new ModelRuntimeIdentityV1(provider.fast() ? "codex_subscription_fast" : "codex_subscription",
        provider.model(), provider.reasoningEffort(), "read-only");
    var request = new StructuredModelRequest(task, "ACTIVITY_DRAFT", stateText(stage, "systemInstructions"),
        codec.encodeCanonical(stateObject(stage, "input")), codec.encodeCanonical(stateObject(stage, "outputSchema")),
        statePositiveInt(stage, "maxOutputBytes"));
    byte[] stdin = request.presentedPrompt().getBytes(StandardCharsets.UTF_8);
    byte[] schema = request.outputJsonSchema().copyToByteArray();
    if (!sha256(stdin).equals(stateText(details, "stdinSha256"))
        || stdin.length != details.path("stdinUtf8Bytes").asInt(-1)
        || !sha256(schema).equals(stateText(details, "schemaSha256"))
        || schema.length != details.path("schemaUtf8Bytes").asInt(-1)
        || !RunJournalStructuredProvider.requestKey(request, oldRuntime).equals(binding.path("requestKey").asText())
        || !SharedReadingBudgetProvider.logicalKey(request).equals(binding.path("logicalRequestKey").asText())) {
      throw failure("ACTIVITY_REVIEW_RECOVERY_ACTUAL_INPUT_MISMATCH");
    }
    JsonNode readingPacket = stage.at("/input/readingPacket");
    ObjectNode plan = exactPlan;
    if (plan == null) {
      List<ObjectNode> plans = new java.util.ArrayList<>();
      try (var paths = Files.list(activityJournal)) {
        for (Path directory : paths.filter(path -> path.getFileName().toString().matches("[0-9a-f]{64}")).toList()) {
          Path decision = directory.resolve("decision-result.json");
          if (!Files.exists(decision, LinkOption.NOFOLLOW_LINKS)) continue;
          ObjectNode candidate = readActivityRecoveryObject(decision);
          for (JsonNode slice : candidate.path("slices")) {
            if (readingPacket.equals(slice.path("readingPacket"))) {
              plans.add(candidate);
              break;
            }
          }
        }
      }
      if (plans.size() != 1) throw failure("ACTIVITY_REVIEW_RECOVERY_SAVED_SLICE_NOT_UNIQUE");
      plan = plans.get(0);
    }
    String packet = stateText(plan, "packetId");
    ObjectNode scope = stateObject(frozen, "executionScope");
    if (!"ALL_CODE_READING_PACKETS".equals(scope.path("mode").asText())
        && (!"SELECTED_CODE_READING_PACKETS".equals(scope.path("mode").asText())
            || java.util.stream.StreamSupport.stream(scope.path("packetIds").spliterator(), false)
                .noneMatch(item -> packet.equals(item.asText())))) {
      throw failure("ACTIVITY_REVIEW_RECOVERY_SAVED_SLICE_OUTSIDE_ORIGINAL_SCOPE");
    }
    var outcome = store.readStageAttemptRecord(reservation, "provider-call", 1, "outcome");
    String digest = activityRecoveryDigest(declaration, "draftSha256");
    byte[] raw;
    ObjectNode origin = JsonNodeFactory.instance.objectNode().put("runId", originalRun.value())
        .put("draftReservationId", reservation).put("draftSha256", digest)
        .put("providerRequestSha256", sha256(codec.encodeCanonical(sent).copyToByteArray()))
        .put("originalFreezeSha256", sha256(codec.encodeCanonical(frozen).copyToByteArray()))
        .put("providerRequestKey", stateText(binding, "requestKey")).put("cohortId", budget.cohortId());
    if (declaration.has("childCaptureDirectory")) {
      if (outcome.isPresent()) throw failure("ACTIVITY_REVIEW_RECOVERY_CHILD_CAPTURE_AMBIGUOUS");
      Path child = argumentPath(stateText(declaration, "childCaptureDirectory"));
      raw = readActivityRecoveryBytes(child.resolve("response.json"), request.maxOutputBytes());
      byte[] stdout = readActivityRecoveryBytes(child.resolve("stdout.txt"), request.maxOutputBytes() + 1L);
      if (!Arrays.equals(stdin, readActivityRecoveryBytes(child.resolve("request.stdin"), stdin.length))
          || !Arrays.equals(schema, readActivityRecoveryBytes(child.resolve("response-schema.json"), schema.length))
          || stdout.length != raw.length + 1 || stdout[raw.length] != '\n'
          || !Arrays.equals(raw, 0, raw.length, stdout, 0, raw.length)) {
        throw failure("ACTIVITY_REVIEW_RECOVERY_CHILD_CAPTURE_MISMATCH");
      }
      origin.put("captureKind", "MATCHED_CHILD_RESPONSE");
      origin.put("childStdoutSha256", sha256(stdout));
    } else {
      ObjectNode returned = outcome.orElseThrow(() -> failure("ACTIVITY_REVIEW_RECOVERY_PROVIDER_OUTCOME_MISSING"));
      if (!binding.equals(returned.path("binding"))
          || !stateText(sent, "invocationId").equals(returned.path("invocationId").asText())
          || !"OUTCOME".equals(returned.path("event").asText())
          || returned.at("/details/exitCode").asInt(-1) != 0
          || !returned.at("/details/requestStarted").asBoolean() || !returned.at("/details/requestEnded").asBoolean()
          || !digest.equals(returned.at("/details/response/sha256").asText())
          || !"FULL".equals(returned.at("/details/response/sha256Scope").asText())) {
        throw failure("ACTIVITY_REVIEW_RECOVERY_PROVIDER_OUTCOME_MISMATCH");
      }
      ObjectNode capture = readActivityRecoveryObject(
          oldJournal.resolve("configured-reading").resolve(reservation).resolve("ontology-raw.json"));
      if (!"COMPLETE".equals(capture.path("status").asText())) {
        throw failure("ACTIVITY_REVIEW_RECOVERY_PROVIDER_CAPTURE_INCOMPLETE");
      }
      raw = Base64.getDecoder().decode(stateText(capture, "capturedUtf8Base64"));
      if (raw.length != capture.path("actualBytes").asInt(-1)
          || raw.length != returned.at("/details/response/actualBytes").asInt(-1)) {
        throw failure("ACTIVITY_REVIEW_RECOVERY_PROVIDER_CAPTURE_MISMATCH");
      }
      origin.put("captureKind", "MATCHED_PROVIDER_OUTCOME");
      origin.put("providerOutcomeSha256", sha256(codec.encodeCanonical(returned).copyToByteArray()));
    }
    if (!digest.equals(sha256(raw))) throw failure("ACTIVITY_REVIEW_RECOVERY_DRAFT_SHA_MISMATCH");
    if (completedDraft) {
      var nativeActivity = new PrivateModelJobResultStore(jobs.journalDirectory(), originalRun, "activity");
      var success = nativeActivity.readStageSuccess(parts[1], "DRAFT")
          .orElseThrow(() -> failure("ACTIVITY_RECOVERED_DRAFT_SUCCESS_MISSING"));
      if (!request.taskId().endsWith(":attempt-" + success.path("attemptOrdinal").asInt(-1))
          || !"SUCCESS".equals(success.path("status").asText())
          || !parts[1].equals(success.path("jobKey").asText())
          || !codec.encodeCanonical(success.path("response")).equals(
              codec.encodeCanonical(codec.parseStrictJson(ImmutableBytes.copyOf(raw))))) {
        throw failure("ACTIVITY_RECOVERED_DRAFT_SUCCESS_DRIFT");
      }
    }
    return new ActivityExplainer.RecoveredDraft(plan, stage, ImmutableBytes.copyOf(raw), oldRuntime, origin);
  }

  private static String activityRecoveryDigest(ObjectNode object, String key) {
    String digest = stateText(object, key);
    if (!digest.matches("[0-9a-f]{64}")) throw failure("ACTIVITY_REVIEW_RECOVERY_DIGEST_INVALID");
    return digest;
  }

  private static ObjectNode readActivityRecoveryObject(Path path) {
    JsonNode value = new CanonicalJsonCodec().parseStrictJson(
        ImmutableBytes.copyOf(readActivityRecoveryBytes(path, 20_000_000)));
    if (!(value instanceof ObjectNode object)) throw failure("ACTIVITY_REVIEW_RECOVERY_SOURCE_INVALID");
    return object;
  }

  private static byte[] readActivityRecoveryBytes(Path path, long maximum) {
    try {
      for (Path segment = path; segment != null; segment = segment.getParent()) {
        if (Files.isSymbolicLink(segment)) throw failure("ACTIVITY_REVIEW_RECOVERY_SOURCE_INVALID");
      }
      if (!Files.isRegularFile(path, LinkOption.NOFOLLOW_LINKS) || Files.size(path) > maximum) {
        throw failure("ACTIVITY_REVIEW_RECOVERY_SOURCE_INVALID");
      }
      byte[] bytes = Files.readAllBytes(path);
      if (bytes.length > maximum) throw failure("ACTIVITY_REVIEW_RECOVERY_SOURCE_INVALID");
      return bytes;
    } catch (IOException unavailable) {
      throw failure("ACTIVITY_REVIEW_RECOVERY_SOURCE_INVALID", unavailable);
    }
  }

  static ActivityExplanationResult isolatedActivityReviewResult(CodeReadingMaterialSet materials,
      String packetId, ActivityExplanationResult selected) {
    List<ActivityEntryCoverage> coverage = materials.coverage().stream().map(entry ->
        selected.coverage().stream().filter(item -> item.entryId().equals(entry.entryId())).findFirst()
            .orElseGet(() -> new ActivityEntryCoverage(entry.entryId(), "NOT_ANALYZED", List.of(),
                entry.status() == CodeReadingMaterialSet.CoverageStatus.NOT_COLLECTED && !entry.limitations().isEmpty()
                    ? entry.limitations().get(0) : "NOT_SELECTED_FOR_ACTIVITY_BATCH")))
        .sorted(java.util.Comparator.comparing(ActivityEntryCoverage::entryId)).toList();
    List<ActivityPacketCompletion> packets = materials.packets().stream().map(packet -> {
      if (packetId.equals(packet.packetId())) {
        return selected.packetCompletion().orElseThrow().stream()
            .filter(item -> item.packetId().equals(packetId)).findFirst().orElseThrow();
      }
      List<String> entries = packet.entries().stream().map(entry -> entry.entryId()).toList();
      return new ActivityPacketCompletion(packet.packetId(), entries, ActivityPacketCompletion.Completion.UNDETERMINED,
          List.of(), List.of(), List.of(new ActivityPacketCompletion.IncompleteScope(
              null, entries, "NOT_SELECTED_FOR_ACTIVITY_BATCH")));
    }).sorted(java.util.Comparator.comparing(ActivityPacketCompletion::packetId)).toList();
    return new ActivityExplanationResult(selected.reviewedActivities(), coverage,
        selected.unexplainedActivityEntries(), packets, null);
  }

  private static AnalysisRunOutput codeReadingProcessOutput(CodeReadingMaterialInput input,
      AnalysisRunId source, AnalysisStepPublicationReference material,
      org.sourceanalysis.app.artifact.ModulePublicationReference activity,
      org.sourceanalysis.app.artifact.ModulePublicationReference process) {
    return input.verifiedSourceBasis() == null ? AnalysisRunOutput.codeReadingProcesses(source, material, activity, process)
        : AnalysisRunOutput.codeReadingProcesses(input.verifiedSourceBasis(), source, material, activity, process);
  }

  private static CodeReadingMaterialInput loadCodeReadingInput(RepositoryRunConfiguration configuration,
      AnalysisRunId materialRun, Path technicalConfiguration) {
    if (materialRun == null)
      return SavedCodeReadingMaterialRunStateCodec.load(configuration.stateFile(), configuration.canonicalJson());
    try (RunStoreHandle store = RunStoreBootstrap.open(configuration.runStore())) {
      AnalysisRunRequest request = RunStoreBootstrap.reopenPersistedAnalysisRunRequest(store, materialRun).request();
      if (request.requestKind() != AnalysisRunRequest.RequestKind.TECHNICAL_ANALYSIS
          || request.technicalAnalysisInputs().operation() != AnalysisRunRequest.TechnicalOperation.ASSEMBLE_MATERIALS
          || request.technicalAnalysisInputs().materialProduct() != AnalysisRunRequest.MaterialProduct.CODE_READING_MATERIALS)
        throw failure("TECHNICAL_MATERIAL_PUBLICATION_CONTRACT_MISMATCH");
      SourceSelection selection = configuration.sourceSelection();
      if (selection == null || selection.kind() != SourceSelection.Kind.PREPARED_SOURCE
          || request.selectedSourceBasis() == null
          || !selection.preparationRunId().equals(request.selectedSourceBasis().preparedSource().publication().address().runId()))
        throw failure("SOURCE_BASIS_MISMATCH");
      return TechnicalAnalysisConfiguredRuntime.reopenBusinessReadingMaterials(technicalConfiguration,
          configuration.runStore(), store, materialRun, request.selectedSourceBasis());
    }
  }

  private static CodeReadingMaterialSet reopenCodeReadingInput(RepositoryRunConfiguration configuration,
      CodeReadingMaterialInput input, CanonicalAnalysisStepArtifactStore steps) {
    return input.authenticatedMaterials() != null ? input.authenticatedMaterials()
        : SavedCodeReadingMaterialRunStateCodec.reopen(configuration.stateFile(), steps, configuration.canonicalJson());
  }

  private static AnalysisRunRequest codeReadingSourceRequest(RepositoryRunConfiguration configuration,
      RunStoreHandle store, CodeReadingMaterialInput input) {
    if (input.verifiedSourceBasis() == null)
      return RunStoreBootstrap.reopenPersistedAnalysisRunRequest(store, input.sourceRunId()).request();
    ObjectNode frozen = SavedCodeReadingMaterialRunStateCodec.checkpointJson(input.readingMaterialCheckpoint());
    frozen.put("materialBasisSha256", input.materialBasisSha256());
    return AnalysisRunRequest.analysis(input.verifiedSourceBasis(), reference("frozen-material-input", frozen, configuration.canonicalJson()),
        configuration.profileBundleRef(), configuration.resourceBudgetRef(), configuration.toolchainRef(),
        configuration.schemaBundleRef(), configuration.promptBundleRef(), null,
        artifactReference(configuration.policyRegistry().reference()), configuration.candidateSeriesRef(),
        org.sourceanalysis.app.runtime.ReaderCandidateRound.ROUND_1, null, List.of());
  }

  private static String materialStateSchema(RepositoryRunConfiguration configuration) {
    Path path = configuration.stateFile();
    try {
      if (!Files.isRegularFile(path, LinkOption.NOFOLLOW_LINKS)
          || Files.isSymbolicLink(path)
          || Files.size(path) > CONFIG_MAX_BYTES) {
        throw failure("MATERIALS_STATE_INVALID");
      }
      JsonNode state =
          configuration
              .canonicalJson()
              .parseStrictJson(ImmutableBytes.copyOf(Files.readAllBytes(path)));
      if (!(state instanceof ObjectNode) || !state.path("schemaVersion").isTextual()) {
        throw failure("MATERIALS_STATE_INVALID");
      }
      return state.path("schemaVersion").textValue();
    } catch (IOException | SecurityException invalid) {
      throw failure("MATERIALS_STATE_INVALID", invalid);
    }
  }

  private static void executeCodeReadingActivities(
      RepositoryRunConfiguration configuration,
      AnalysisRunId reuseFromModelBatchId,
      AnalysisRunId retryFailedFromModelBatchId,
      String packetId,
      AnalysisRunId requestedRunId,
      PrintWriter output) {
    executeCodeReadingActivities(configuration, reuseFromModelBatchId, retryFailedFromModelBatchId,
        packetId, requestedRunId, output, null, null);
  }

  private static void executeCodeReadingActivities(
      RepositoryRunConfiguration configuration,
      AnalysisRunId reuseFromModelBatchId,
      AnalysisRunId retryFailedFromModelBatchId,
      String packetId,
      AnalysisRunId requestedRunId,
      PrintWriter output, AnalysisRunId materialRun, Path technicalConfiguration) {
    CodeReadingMaterialInput state =
        loadCodeReadingInput(configuration, materialRun, technicalConfiguration);
    if (!state.materialProfile().equals(configuration.readingMaterialProfile())) {
      throw failure("MATERIALS_STATE_CONFIGURATION_MISMATCH");
    }
    try (RunStoreHandle store = RunStoreBootstrap.open(configuration.runStore())) {
      CanonicalAnalysisStepArtifactStore sourceSteps = inputStepArtifacts(configuration, store);
      CanonicalModuleArtifactStore outputModules = moduleArtifacts(configuration, store);
      SelectedSourceBasis verifiedBasis = verifyConfiguredCodeReadingSource(configuration, store, state);
      if (verifiedBasis != null) {
        if (reuseFromModelBatchId != null) {
          requireCodeReadingBatchSource(configuration, store, state, reuseFromModelBatchId);
        }
        if (retryFailedFromModelBatchId != null
            && !retryFailedFromModelBatchId.equals(reuseFromModelBatchId)) {
          requireCodeReadingBatchSource(configuration, store, state, retryFailedFromModelBatchId);
        }
      }
      ModelJobsConfiguration modelJobs = configuration.requireModelJobsForExecution();
      modelJobs.requireActivityCapacity();
      CodeReadingMaterialSet materials =
          reopenCodeReadingInput(configuration, state, sourceSteps);
      requireSharedReadingBudget(modelJobs, state);
      Set<String> selectedPacketIds =
          selectedCodeReadingPackets(
              configuration,
              store,
              outputModules,
              modelJobs,
              state,
              materials,
              reuseFromModelBatchId,
              requestedRunId,
              retryFailedFromModelBatchId,
              packetId);
      ActivityExplanationResult carryForward =
          reuseFromModelBatchId == null
              ? null
              : reopenCodeReadingActivitiesForReuse(configuration, store, state, reuseFromModelBatchId);
      if (carryForward != null) {
        AnalysisRunOutput reusableOutput =
            RunStoreBootstrap.reopenAnalysisRunOutput(store, reuseFromModelBatchId)
                .orElseThrow(() -> failure("MODEL_REUSE_SOURCE_OUTPUT_MISSING"));
        Set<String> executing =
            selectedPacketIds.isEmpty()
                ? materials.packets().stream()
                    .map(CodeReadingMaterialSet.Packet::packetId)
                    .collect(java.util.stream.Collectors.toSet())
                : selectedPacketIds;
        if (readCodeReadingActivityBatchAdoption(
                modelJobs, state, reuseFromModelBatchId, reusableOutput, carryForward)
            .isPresent()) {
          boolean completedAdoptedPacketSelected =
              carryForward.packetCompletion().orElseThrow().stream()
                  .anyMatch(
                      item ->
                          executing.contains(item.packetId())
                              && item.completion() == ActivityPacketCompletion.Completion.COMPLETE);
          if (completedAdoptedPacketSelected) {
            throw failure("ACTIVITY_ADOPTED_ONLINE_REUSE_UNSUPPORTED");
          }
        }
        readStep05ActivityBatchCarryForward(
                modelJobs, state, reuseFromModelBatchId, reusableOutput, carryForward)
            .ifPresent(
                mixed -> {
                  ActivityExplanationResult auditedSource =
                      reuseOnlyHistoricalActivities(
                          configuration,
                          store,
                          modelJobs,
                          state,
                          materials,
                          reuseFromModelBatchId,
                          reusableOutput,
                          carryForward);
                  requireMixedOnlineRetryScope(executing, mixed.selectedPacketIds(), auditedSource);
                });
      }
      if (carryForward != null && retryFailedFromModelBatchId != null) {
        requireUnselectedPacketRecords(materials.coverage(), carryForward, selectedPacketIds);
      }
      java.util.concurrent.atomic.AtomicReference<ActivityExplanationResult> completed =
          new java.util.concurrent.atomic.AtomicReference<>();
      RepositoryAnalysisRunCoordinator coordinator =
          RepositoryAnalysisRunCoordinator.configured(
              request -> {
                if (request.intent() != AnalysisExecutionIntent.EXPLAIN_ACTIVITIES
                    || request.exactMaterialId() != null) {
                  throw failure("ANALYSIS_EXECUTION_INTENT_INVALID");
                }
                validateCodeReadingReuseBatch(
                    store, modelJobs, state, request.runId(), reuseFromModelBatchId);
                writeCodeReadingModelJobExecutionConfiguration(
                    configuration,
                    modelJobs,
                    state,
                    request.runId(),
                    reuseFromModelBatchId,
                    retryFailedFromModelBatchId,
                    selectedPacketIds);
                ModelJobExecutionConfiguration execution =
                    modelJobExecutionConfiguration(
                        modelJobs,
                        request.runId(),
                        reuseFromModelBatchId,
                        configuration.activityReadingProfile());
                ActivityExplanationResult executed =
                    ActivityExplainer.forExecution(execution)
                        .explain(
                            new ExplainCodeReadingMaterialsRequest(
                                materials,
                                configuration.activityProfile(),
                                configuration.maxMaterialsToStart(),
                                selectedPacketIds));
                ActivityExplanationResult unpersisted =
                    carryForward == null || retryFailedFromModelBatchId == null
                        ? executed
                        : carryForwardCompletePackets(
                            materials.coverage(), executed, carryForward, selectedPacketIds);
                List<ActivityPacketCompletion> packetCompletion =
                    unpersisted
                        .packetCompletion()
                        .orElseThrow(() -> failure("ACTIVITY_PACKET_COMPLETION_NOT_READY"));
                org.sourceanalysis.app.artifact.ModulePublicationReference checkpoint =
                    activityCheckpointPublisher(configuration, outputModules)
                        .publishStep05(
                            request.runId(),
                            state.readingMaterialCheckpoint(),
                            sourceSteps,
                            artifactControls(
                                RunStoreBootstrap.reopenPersistedAnalysisRunRequest(
                                        store, request.runId())
                                    .request()),
                            materials,
                            unpersisted.reviewedActivities(),
                            unpersisted.coverage(),
                            unpersisted.unexplainedActivityEntries(),
                            packetCompletion);
                ActivityExplanationResult activities =
                    new ActivityExplanationResult(
                        unpersisted.reviewedActivities(),
                        unpersisted.coverage(),
                        unpersisted.unexplainedActivityEntries(),
                        packetCompletion,
                        checkpoint);
                boolean mixedRetry =
                    carryForward != null
                        && retryFailedFromModelBatchId != null
                        && selectedPacketIds.size() < materials.packets().size();
                ObjectNode batchResult =
                    mixedRetry
                        ? writeCodeReadingActivityBatchResult(
                            configuration,
                            modelJobs,
                            state,
                            request.runId(),
                            materials,
                            activities,
                            selectedPacketIds,
                            null,
                            null,
                            reuseFromModelBatchId,
                            carryForward.checkpoint())
                        : writeCodeReadingActivityBatchResult(
                            configuration,
                            modelJobs,
                            state,
                            request.runId(),
                            materials,
                            activities,
                            selectedPacketIds);
                batchResult
                    .path("unprocessedEntries")
                    .forEach(
                        failed ->
                            failed
                                .path("packetFailures")
                                .forEach(
                                    packetFailure ->
                                        output.printf(
                                            "failedPacket=%s entry=%s slice=%s stage=%s attempts=%d/%d reason=%s nextAction=%s%n",
                                            packetFailure.path("materialId").asText(),
                                            failed.path("entryId").asText(),
                                            packetFailure.path("sliceKey").asText("-"),
                                            packetFailure.path("stageKey").asText("-"),
                                            packetFailure.path("attemptsUsed").asInt(),
                                            packetFailure.path("maxAttempts").asInt(),
                                            packetFailure.path("reasonCode").asText(),
                                            packetFailure.path("nextAction").asText())));
                completed.set(activities);
                boolean complete =
                    step05ActivityBatchComplete(
                        materials.coverage(), activities.coverage(), packetCompletion);
                return withSelectedSourceBasis(
                    codeReadingActivityOutput(state,
                        state.sourceRunId(),
                        state.readingMaterialCheckpoint(),
                        checkpoint,
                        complete),
                    verifiedBasis);
              });
      LocalRepositoryAnalysisAgent agent = new LocalRepositoryAnalysisAgent(store, coordinator);
      AnalysisRunRequest sourceRequest =
          codeReadingSourceRequest(configuration, store, state);
      AnalysisRunRequest batchRequest =
          verifiedBasis == null
              ? modelBatchRequest(
                  sourceRequest, artifactReference(configuration.policyRegistry().reference()))
              : modelBatchRequest(
                  sourceRequest,
                  verifiedBasis,
                  artifactReference(configuration.policyRegistry().reference()));
      AnalysisRunReference queued = queuedRun(store, agent, requestedRunId, batchRequest);
      AnalysisRunReference finished =
          agent.executeStep(
              new AnalysisStepExecutionRequest(
                  queued.runId(), AnalysisExecutionIntent.EXPLAIN_ACTIVITIES, null, null));
      ActivityExplanationResult activities = completed.get();
      if (activities == null) {
        throw failure("ACTIVITY_EXPLANATION_RESULT_INVALID");
      }
      output.printf("sourceRunId=%s%n", state.sourceRunId().value());
      output.printf("modelBatchId=%s%n", finished.runId().value());
      output.printf("lifecycleState=%s%n", finished.lifecycleState());
      output.printf("activityCheckpoint=%s%n", activities.checkpoint().moduleReceiptId().value());
      long failedPackets =
          activities.coverage().stream()
              .filter(SourceAnalysisExecution::needsActivityRetry)
              .count();
      output.printf("notAnalyzedEntries=%d%n", failedPackets);
      output.printf("selectedPacketCount=%d%n", selectedPacketIds.size());
      activities.packetCompletion().ifPresent(values -> reportPacketCompletion(output, values));
      output.printf(
          "activityBatchResult=%s%n", step05ActivityBatchResultPath(modelJobs, finished.runId()));
      reportableUnprocessedEntries(activities.coverage()).stream()
          .forEach(
              entry ->
                  output.printf(
                      "unprocessedEntry=%s reason=%s%n", entry.entryId(), entry.reasonCode()));
      if (finished.lifecycleState() == AnalysisRunLifecycleState.FAILED) {
        throw failure("ACTIVITY_BATCH_PARTIAL");
      }
    }
  }

  static List<String> retryablePacketIds(
      List<CodeReadingMaterialSet.EntryCoverage> materialCoverage,
      List<ActivityEntryCoverage> activityCoverage) {
    Map<String, CodeReadingMaterialSet.EntryCoverage> sourceEntries = new LinkedHashMap<>();
    for (CodeReadingMaterialSet.EntryCoverage entry : materialCoverage) {
      if (sourceEntries.putIfAbsent(entry.entryId(), entry) != null) {
        throw failure("ACTIVITY_RETRY_COVERAGE_INVALID");
      }
    }
    java.util.Set<String> failed = new java.util.TreeSet<>();
    for (ActivityEntryCoverage entry : activityCoverage) {
      CodeReadingMaterialSet.EntryCoverage source = sourceEntries.remove(entry.entryId());
      if (source == null) {
        throw failure("ACTIVITY_RETRY_COVERAGE_INVALID");
      }
      if (needsActivityRetry(entry)
          && !"NOT_SELECTED_FOR_ACTIVITY_BATCH".equals(entry.reasonCode())
          && !"NOT_ANALYZED_EXECUTION_CAPACITY".equals(entry.reasonCode())) {
        failed.addAll(source.packetIds());
      }
    }
    if (!sourceEntries.isEmpty()) {
      throw failure("ACTIVITY_RETRY_COVERAGE_INVALID");
    }
    return List.copyOf(failed);
  }

  static List<String> retryablePacketIds(
      List<CodeReadingMaterialSet.EntryCoverage> materialCoverage,
      List<ActivityEntryCoverage> activityCoverage,
      List<ActivityPacketCompletion> packetCompletion) {
    java.util.Set<String> failed =
        new java.util.TreeSet<>(retryablePacketIds(materialCoverage, activityCoverage));
    Map<String, java.util.Set<String>> expectedEntries = new LinkedHashMap<>();
    for (CodeReadingMaterialSet.EntryCoverage entry : materialCoverage) {
      for (String packetId : entry.packetIds()) {
        expectedEntries
            .computeIfAbsent(packetId, ignored -> new java.util.TreeSet<>())
            .add(entry.entryId());
      }
    }
    for (ActivityPacketCompletion completion : packetCompletion) {
      java.util.Set<String> expected = expectedEntries.remove(completion.packetId());
      if (expected == null || !expected.equals(Set.copyOf(completion.entryIds()))) {
        throw failure("ACTIVITY_RETRY_PACKET_COMPLETION_INVALID");
      }
      if (completion.completion() != ActivityPacketCompletion.Completion.COMPLETE
          && completion.incompleteScopes().stream()
              .anyMatch(
                  scope ->
                      !"NOT_SELECTED_FOR_ACTIVITY_BATCH".equals(scope.reasonCode())
                          && !"NOT_ANALYZED_EXECUTION_CAPACITY".equals(scope.reasonCode()))) {
        failed.add(completion.packetId());
      }
    }
    if (!expectedEntries.isEmpty()) {
      throw failure("ACTIVITY_RETRY_PACKET_COMPLETION_INVALID");
    }
    return List.copyOf(expandSharedEntryPackets(materialCoverage, failed));
  }

  private static java.util.SortedSet<String> expandSharedEntryPackets(
      List<CodeReadingMaterialSet.EntryCoverage> materialCoverage, Set<String> selectedPacketIds) {
    java.util.SortedSet<String> expandedPackets = new java.util.TreeSet<>(selectedPacketIds);
    boolean changed;
    do {
      changed = false;
      for (CodeReadingMaterialSet.EntryCoverage entry : materialCoverage) {
        if (entry.packetIds().stream().anyMatch(expandedPackets::contains)) {
          changed |= expandedPackets.addAll(entry.packetIds());
        }
      }
    } while (changed);
    return expandedPackets;
  }

  private static Path step05ActivityBatchResultPath(
      ModelJobsConfiguration modelJobs, AnalysisRunId batchId) {
    return modelJobs
        .journalDirectory()
        .resolve(
            "activity-batch-" + sha256(batchId.value().getBytes(StandardCharsets.UTF_8)) + ".json");
  }

  private static ObjectNode writeCodeReadingActivityBatchResult(
      RepositoryRunConfiguration configuration,
      ModelJobsConfiguration modelJobs,
      CodeReadingMaterialInput state,
      AnalysisRunId batchId,
      CodeReadingMaterialSet materials,
      ActivityExplanationResult activities,
      Set<String> selectedPacketIds) {
    return writeCodeReadingActivityBatchResult(
        configuration,
        modelJobs,
        state,
        batchId,
        materials,
        activities,
        selectedPacketIds,
        null,
        null);
  }

  private static ObjectNode writeCodeReadingActivityBatchResult(
      RepositoryRunConfiguration configuration,
      ModelJobsConfiguration modelJobs,
      CodeReadingMaterialInput state,
      AnalysisRunId batchId,
      CodeReadingMaterialSet materials,
      ActivityExplanationResult activities,
      Set<String> selectedPacketIds,
      AnalysisRunId adoptedFromModelBatchId,
      org.sourceanalysis.app.artifact.ModulePublicationReference adoptedActivityCheckpoint) {
    return writeCodeReadingActivityBatchResult(
        configuration,
        modelJobs,
        state,
        batchId,
        materials,
        activities,
        selectedPacketIds,
        adoptedFromModelBatchId,
        adoptedActivityCheckpoint,
        null,
        null);
  }

  private static ObjectNode writeCodeReadingActivityBatchResult(
      RepositoryRunConfiguration configuration,
      ModelJobsConfiguration modelJobs,
      CodeReadingMaterialInput state,
      AnalysisRunId batchId,
      CodeReadingMaterialSet materials,
      ActivityExplanationResult activities,
      Set<String> selectedPacketIds,
      AnalysisRunId adoptedFromModelBatchId,
      org.sourceanalysis.app.artifact.ModulePublicationReference adoptedActivityCheckpoint,
      AnalysisRunId carriedFromModelBatchId,
      org.sourceanalysis.app.artifact.ModulePublicationReference carriedActivityCheckpoint) {
    ObjectNode result = JsonNodeFactory.instance.objectNode();
    if ((adoptedFromModelBatchId == null) != (adoptedActivityCheckpoint == null)) {
      throw failure("ACTIVITY_BATCH_RESULT_ADOPTION_INVALID");
    }
    if ((carriedFromModelBatchId == null) != (carriedActivityCheckpoint == null)
        || (carriedFromModelBatchId != null && adoptedFromModelBatchId != null)) {
      throw failure("ACTIVITY_BATCH_RESULT_ADOPTION_INVALID");
    }
    result.put(
        "schemaVersion",
        carriedFromModelBatchId == null ? "activity-batch-result-v2" : "activity-batch-result-v3");
    result.put("modelBatchId", batchId.value());
    result.put("sourceRunId", state.sourceRunId().value());
    result.set(
        "readingMaterialCheckpoint",
        SavedCodeReadingMaterialRunStateCodec.checkpointJson(state.readingMaterialCheckpoint()));
    result.set("activityCheckpoint", LegacyFlowMaterialRunStateCodec.checkpointJson(activities.checkpoint()));
    result.set(
        "packetCompletion",
        JSON.valueToTree(
            activities
                .packetCompletion()
                .orElseThrow(() -> failure("ACTIVITY_PACKET_COMPLETION_NOT_READY"))));
    if (adoptedFromModelBatchId == null) {
      result.putNull("adoptedFromModelBatchId");
      result.putNull("adoptedActivityCheckpoint");
    } else {
      result.put("adoptedFromModelBatchId", adoptedFromModelBatchId.value());
      result.set(
          "adoptedActivityCheckpoint",
          LegacyFlowMaterialRunStateCodec.checkpointJson(adoptedActivityCheckpoint));
    }
    if (carriedFromModelBatchId != null) {
      if (selectedPacketIds.isEmpty() || selectedPacketIds.size() >= materials.packets().size()) {
        throw failure("ACTIVITY_BATCH_RESULT_ADOPTION_INVALID");
      }
      result.put("carriedFromModelBatchId", carriedFromModelBatchId.value());
      result.set(
          "carriedActivityCheckpoint",
          LegacyFlowMaterialRunStateCodec.checkpointJson(carriedActivityCheckpoint));
      ArrayNode selected = result.putArray("selectedPacketIds");
      selectedPacketIds.stream().sorted().forEach(selected::add);
    }
    result.put("totalPacketCount", materials.packets().size());
    result.put(
        "selectedPacketCount",
        selectedPacketIds.isEmpty() ? materials.packets().size() : selectedPacketIds.size());
    ArrayNode failures = result.putArray("unprocessedEntries");
    Map<String, ObjectNode> packetFailures = savedActivityPacketFailures(modelJobs, batchId);
    Map<String, CodeReadingMaterialSet.EntryCoverage> sourceByEntry = new LinkedHashMap<>();
    for (CodeReadingMaterialSet.EntryCoverage source : materials.coverage()) {
      if (sourceByEntry.putIfAbsent(source.entryId(), source) != null) {
        throw failure("ACTIVITY_BATCH_COVERAGE_INVALID");
      }
    }
    int analyzed = 0;
    for (ActivityEntryCoverage entry : activities.coverage()) {
      CodeReadingMaterialSet.EntryCoverage source = sourceByEntry.remove(entry.entryId());
      if (source == null) {
        throw failure("ACTIVITY_BATCH_COVERAGE_INVALID");
      }
      if (needsActivityRetry(entry)) {
        ObjectNode failed = failures.addObject();
        failed.put("entryId", entry.entryId());
        ArrayNode packetIds = failed.putArray("packetIds");
        source.packetIds().stream().sorted().forEach(packetIds::add);
        failed.put("reasonCode", entry.reasonCode());
        failed.put("sourceStatus", source.status().name());
        appendActivityFailureDetails(failed, source.packetIds(), packetFailures);
      } else {
        analyzed++;
      }
    }
    if (!sourceByEntry.isEmpty()) {
      throw failure("ACTIVITY_BATCH_COVERAGE_INVALID");
    }
    result.put("analyzedEntryCount", analyzed);
    result.put("unprocessedEntryCount", failures.size());
    writeIdempotentlyAtomically(
        step05ActivityBatchResultPath(modelJobs, batchId),
        configuration.canonicalJson().encodeCanonical(result).copyToByteArray(),
        "ACTIVITY_BATCH_RESULT_DESTINATION_INVALID",
        "ACTIVITY_BATCH_RESULT_CONFLICT",
        "ACTIVITY_BATCH_RESULT_WRITE_FAILED");
    return result;
  }

  static boolean step05ActivityBatchComplete(
      List<CodeReadingMaterialSet.EntryCoverage> sourceCoverage,
      List<ActivityEntryCoverage> activityCoverage) {
    Map<String, ActivityEntryCoverage> byEntry = new LinkedHashMap<>();
    for (ActivityEntryCoverage entry : activityCoverage) {
      if (byEntry.putIfAbsent(entry.entryId(), entry) != null) {
        throw failure("ACTIVITY_BATCH_COVERAGE_INVALID");
      }
    }
    for (CodeReadingMaterialSet.EntryCoverage entry : sourceCoverage) {
      if (entry.status() != CodeReadingMaterialSet.CoverageStatus.NOT_COLLECTED) {
        ActivityEntryCoverage activity = byEntry.get(entry.entryId());
        if (activity == null || needsActivityRetry(activity)) {
          return false;
        }
      }
    }
    return true;
  }

  static boolean step05ActivityBatchComplete(
      List<CodeReadingMaterialSet.EntryCoverage> sourceCoverage,
      List<ActivityEntryCoverage> activityCoverage,
      List<ActivityPacketCompletion> packetCompletion) {
    Objects.requireNonNull(packetCompletion, "packet completion");
    return step05ActivityBatchComplete(sourceCoverage, activityCoverage)
        && packetCompletion.stream()
            .allMatch(
                packet -> packet.completion() == ActivityPacketCompletion.Completion.COMPLETE);
  }

  static List<ActivityEntryCoverage> reportableUnprocessedEntries(
      List<ActivityEntryCoverage> coverage) {
    return coverage.stream()
        .filter(SourceAnalysisExecution::needsActivityRetry)
        .filter(entry -> !"NOT_SELECTED_FOR_ACTIVITY_BATCH".equals(entry.reasonCode()))
        .toList();
  }

  private static boolean needsActivityRetry(ActivityEntryCoverage entry) {
    return "NOT_ANALYZED".equals(entry.disposition()) || entry.requiredScopeIncomplete();
  }

  private static void reportPacketCompletion(
      PrintWriter output, List<ActivityPacketCompletion> packetCompletion) {
    packetCompletion.stream()
        .filter(packet -> packet.completion() != ActivityPacketCompletion.Completion.COMPLETE)
        .forEach(
            packet ->
                packet
                    .incompleteScopes()
                    .forEach(
                        scope ->
                            output.printf(
                                "incompletePacket=%s completion=%s entries=%s slice=%s reason=%s%n",
                                packet.packetId(),
                                packet.completion(),
                                String.join(",", scope.entryIds()),
                                scope.sliceKey() == null ? "-" : scope.sliceKey(),
                                scope.reasonCode())));
  }

  private static Map<String, ObjectNode> savedActivityPacketFailures(
      ModelJobsConfiguration modelJobs, AnalysisRunId batchId) {
    Map<String, ObjectNode> byPacket = new LinkedHashMap<>();
    new PrivateModelJobResultStore(modelJobs.journalDirectory(), batchId, "activity")
        .listTerminalFailures()
        .forEach(
            saved -> {
              String packetId = saved.path("materialId").asText();
              if (packetId.isBlank()
                  || !"activity-job-failure-v1".equals(saved.path("schemaVersion").asText())
                  || !"FAILED".equals(saved.path("status").asText())
                  || byPacket.putIfAbsent(packetId, saved) != null) {
                throw failure("ACTIVITY_BATCH_FAILURE_RECORD_INVALID");
              }
            });
    return Map.copyOf(byPacket);
  }

  static void appendActivityFailureDetails(
      ObjectNode failed, List<String> packetIds, Map<String, ObjectNode> packetFailures) {
    ArrayNode details = failed.putArray("packetFailures");
    packetIds.stream()
        .sorted()
        .map(packetFailures::get)
        .filter(Objects::nonNull)
        .forEach(details::add);
  }

  private static Set<String> selectedCodeReadingPackets(
      RepositoryRunConfiguration configuration,
      RunStoreHandle store,
      CanonicalModuleArtifactStore outputModules,
      ModelJobsConfiguration modelJobs,
      CodeReadingMaterialInput state,
      CodeReadingMaterialSet materials,
      AnalysisRunId reuseFrom,
      AnalysisRunId requestedRunId,
      AnalysisRunId retryFrom,
      String packetId) {
    if (retryFrom == null) {
      return selectedInitialPackets(packetId);
    }
    validateCodeReadingReuseBatch(store, modelJobs, state, requestedRunId, retryFrom);
    AnalysisRunOutput prior =
        RunStoreBootstrap.reopenAnalysisRunOutput(store, retryFrom)
            .orElseThrow(() -> failure("ACTIVITY_RETRY_SOURCE_OUTPUT_MISSING"));
    if (!prior.hasActivityCheckpoint()
        || !state.readingMaterialCheckpoint().equals(prior.readingMaterialCheckpoint())) {
      throw failure("ACTIVITY_RETRY_MATERIALS_MISMATCH");
    }
    ActivityExplanationResult previous =
        new ActivityExplanationCheckpointReader(
                activityInputModuleArtifacts(configuration, store, retryFrom))
            .reopen(prior.activityCheckpoint());
    if (reuseFrom != null) {
      validateCodeReadingReuseBatch(store, modelJobs, state, requestedRunId, reuseFrom);
      AnalysisRunOutput reuseOutput =
          RunStoreBootstrap.reopenAnalysisRunOutput(store, reuseFrom)
              .orElseThrow(() -> failure("MODEL_REUSE_SOURCE_OUTPUT_MISSING"));
      if (!reuseOutput.hasActivityCheckpoint()
          || !state.readingMaterialCheckpoint().equals(reuseOutput.readingMaterialCheckpoint())) {
        throw failure("MODEL_REUSE_MATERIALS_MISMATCH");
      }
      new ActivityExplanationCheckpointReader(
              activityInputModuleArtifacts(configuration, store, reuseFrom))
          .reopen(reuseOutput.activityCheckpoint())
          .packetCompletion()
          .orElseThrow(() -> failure("ACTIVITY_REUSE_PACKET_COMPLETION_NOT_READY"));
    }
    List<String> failed =
        retryablePacketIds(
            materials.coverage(),
            previous.coverage(),
            previous
                .packetCompletion()
                .orElseThrow(() -> failure("ACTIVITY_RETRY_PACKET_COMPLETION_NOT_READY")));
    if (failed.isEmpty()) {
      throw failure("ACTIVITY_RETRY_HAS_NO_FAILED_PACKETS");
    }
    if (packetId != null && !failed.contains(packetId)) {
      throw failure("ACTIVITY_RETRY_PACKET_NOT_FAILED");
    }
    return Set.copyOf(
        packetId == null
            ? failed
            : expandSharedEntryPackets(materials.coverage(), Set.of(packetId)));
  }

  private static ActivityExplanationResult reopenCodeReadingActivitiesForReuse(
      RepositoryRunConfiguration configuration,
      RunStoreHandle store,
      CodeReadingMaterialInput state,
      AnalysisRunId reuseFrom) {
    AnalysisRunOutput output =
        RunStoreBootstrap.reopenAnalysisRunOutput(store, reuseFrom)
            .orElseThrow(() -> failure("MODEL_REUSE_SOURCE_OUTPUT_MISSING"));
    if (!output.hasActivityCheckpoint()
        || !state.readingMaterialCheckpoint().equals(output.readingMaterialCheckpoint())) {
      throw failure("MODEL_REUSE_MATERIALS_MISMATCH");
    }
    return new ActivityExplanationCheckpointReader(
            activityInputModuleArtifacts(configuration, store, reuseFrom))
        .reopen(output.activityCheckpoint());
  }

  private static void requireUnselectedPacketRecords(
      List<CodeReadingMaterialSet.EntryCoverage> materialCoverage,
      ActivityExplanationResult reusable,
      Set<String> selectedPacketIds) {
    Set<String> expectedPacketIds = new HashSet<>();
    materialCoverage.forEach(entry -> expectedPacketIds.addAll(entry.packetIds()));
    Map<String, ActivityPacketCompletion> byPacket = new LinkedHashMap<>();
    for (ActivityPacketCompletion completion :
        reusable
            .packetCompletion()
            .orElseThrow(() -> failure("ACTIVITY_REUSE_PACKET_COMPLETION_NOT_READY"))) {
      if (byPacket.putIfAbsent(completion.packetId(), completion) != null) {
        throw failure("ACTIVITY_REUSE_PACKET_COMPLETION_INVALID");
      }
    }
    if (!byPacket.keySet().equals(expectedPacketIds)
        || !expectedPacketIds.containsAll(selectedPacketIds)) {
      throw failure("ACTIVITY_REUSE_PACKET_COMPLETION_INVALID");
    }
    for (CodeReadingMaterialSet.EntryCoverage entry : materialCoverage) {
      long selected = entry.packetIds().stream().filter(selectedPacketIds::contains).count();
      if (selected != 0 && selected != entry.packetIds().size()) {
        throw failure("ACTIVITY_RETRY_SHARED_ENTRY_INCOMPLETE");
      }
    }
  }

  static ActivityExplanationResult carryForwardCompletePackets(
      List<CodeReadingMaterialSet.EntryCoverage> materialCoverage,
      ActivityExplanationResult executed,
      ActivityExplanationResult reusable,
      Set<String> selectedPacketIds) {
    requireUnselectedPacketRecords(materialCoverage, reusable, selectedPacketIds);
    Map<String, ActivityEntryCoverage> executedCoverage = new LinkedHashMap<>();
    Map<String, ActivityEntryCoverage> reusableCoverage = new LinkedHashMap<>();
    executed.coverage().forEach(entry -> executedCoverage.put(entry.entryId(), entry));
    reusable.coverage().forEach(entry -> reusableCoverage.put(entry.entryId(), entry));
    Set<String> expectedEntryIds = new HashSet<>();
    for (CodeReadingMaterialSet.EntryCoverage source : materialCoverage) {
      expectedEntryIds.add(source.entryId());
    }
    if (!executedCoverage.keySet().equals(expectedEntryIds)
        || !reusableCoverage.keySet().equals(expectedEntryIds)) {
      throw failure("ACTIVITY_RETRY_COVERAGE_INVALID");
    }
    List<ActivityEntryCoverage> mergedCoverage =
        materialCoverage.stream()
            .map(
                source ->
                    source.packetIds().stream().anyMatch(selectedPacketIds::contains)
                        ? executedCoverage.get(source.entryId())
                        : reusableCoverage.get(source.entryId()))
            .toList();
    List<ReviewedActivity> mergedActivities =
        java.util.stream.Stream.concat(
                executed.reviewedActivities().stream()
                    .filter(activity -> selectedPacketIds.contains(activity.materialId())),
                reusable.reviewedActivities().stream()
                    .filter(activity -> !selectedPacketIds.contains(activity.materialId())))
            .sorted(java.util.Comparator.comparing(ReviewedActivity::activityId))
            .toList();
    List<UnexplainedActivityEntry> mergedUnexplained =
        java.util.stream.Stream.concat(
                executed.unexplainedActivityEntries().stream()
                    .filter(entry -> selectedPacketIds.contains(entry.materialId())),
                reusable.unexplainedActivityEntries().stream()
                    .filter(entry -> !selectedPacketIds.contains(entry.materialId())))
            .sorted(
                java.util.Comparator.comparing(UnexplainedActivityEntry::materialId)
                    .thenComparing(UnexplainedActivityEntry::entryId))
            .toList();
    Map<String, ActivityPacketCompletion> reusableByPacket = new LinkedHashMap<>();
    reusable
        .packetCompletion()
        .orElseThrow(() -> failure("ACTIVITY_REUSE_PACKET_COMPLETION_NOT_READY"))
        .forEach(completion -> reusableByPacket.put(completion.packetId(), completion));
    List<ActivityPacketCompletion> mergedCompletion =
        executed
            .packetCompletion()
            .orElseThrow(() -> failure("ACTIVITY_RETRY_PACKET_COMPLETION_NOT_READY"))
            .stream()
            .map(
                completion ->
                    selectedPacketIds.contains(completion.packetId())
                        ? completion
                        : reusableByPacket.get(completion.packetId()))
            .toList();
    if (mergedCompletion.stream().anyMatch(Objects::isNull)) {
      throw failure("ACTIVITY_REUSE_PACKET_COMPLETION_INVALID");
    }
    return new ActivityExplanationResult(
        mergedActivities, mergedCoverage, mergedUnexplained, mergedCompletion, null);
  }

  static Set<String> selectedInitialPackets(String packetIds) {
    if (packetIds == null) {
      return Set.of();
    }
    java.util.Set<String> selected = new java.util.TreeSet<>();
    for (String raw : packetIds.split(",", -1)) {
      String packetId = raw.trim();
      if (!packetId.startsWith("packet:")
          || packetId.length() == "packet:".length()
          || !selected.add(packetId)) {
        throw failure("ACTIVITY_PACKET_SELECTION_INVALID");
      }
    }
    return java.util.Collections.unmodifiableSet(selected);
  }

  static SelectedSourceBasis verifyConfiguredCodeReadingSource(
      RepositoryRunConfiguration configuration,
      RunStoreHandle store,
      CodeReadingMaterialInput state) {
    if (state.verifiedSourceBasis() != null) {
      SourceSelection selection = configuration.sourceSelection();
      if (selection == null || selection.kind() != SourceSelection.Kind.PREPARED_SOURCE
          || !selection.preparationRunId().equals(state.sourceRunId())) throw failure("SOURCE_BASIS_MISMATCH");
      return state.verifiedSourceBasis();
    }
    if (configuration.sourceSelection() != null) {
      SelectedSourceBasis expectedBasis =
          requireConfiguredAnalysisSourceBasis(configuration, store, state.sourceRunId());
      return requireMaterialProvenance(
          expectedBasis,
          () ->
              actualLegacyMaterialBasis(
                  configuration,
                  inputStepArtifacts(configuration, store),
                  state.inventoryPublication()));
    }
    org.sourceanalysis.app.runtime.PersistedAnalysisRunRequest source =
        RunStoreBootstrap.reopenPersistedAnalysisRunRequest(store, state.sourceRunId());
    RegisteredSourceCapture capture =
        new LocalGitSourceRegistry(configuration.captureWorkspace())
            .reopen(source.request().sourceRegistrationId());
    if (!source
            .request()
            .sourceRegistrationId()
            .equals(capture.sourceRegistrationRef().artifactId())
        || !configuration.repositoryIdentity().equals(capture.declaredRepositoryIdentity())
        || !configuration.commitId().equals(capture.commitId())) {
      throw failure("MATERIALS_STATE_SOURCE_MISMATCH");
    }
    return null;
  }

  static void executeBusinessProcesses(
      RepositoryRunConfiguration configuration,
      AnalysisRunId activityModelBatchId,
      AnalysisRunId reuseFromModelBatchId,
      AnalysisRunId catalogFromModelBatchId,
      String focusQuestion,
      AnalysisRunId requestedRunId,
      PrintWriter output) {
    if (SavedCodeReadingMaterialRunStateCodec.SCHEMA_VERSION.equals(materialStateSchema(configuration))) {
      executeCodeReadingBusinessProcesses(
          configuration,
          activityModelBatchId,
          reuseFromModelBatchId,
          catalogFromModelBatchId,
          focusQuestion,
          requestedRunId,
          output);
      return;
    }
    LegacyFlowMaterialRunStateCodec.SavedState materialState = loadFlowMaterialState(configuration);
    try (RunStoreHandle store = RunStoreBootstrap.open(configuration.runStore())) {
      CanonicalModuleArtifactStore inputModules = inputModuleArtifacts(configuration, store);
      CanonicalModuleArtifactStore outputModules = moduleArtifacts(configuration, store);
      CanonicalAnalysisStepArtifactStore inputAnalysisSteps =
          inputStepArtifacts(configuration, store);
      SelectedSourceBasis verifiedBasis;
      if (configuration.sourceSelection() == null) {
        verifiedBasis = verifyConfiguredMaterialSource(configuration, store, materialState);
      } else {
        SelectedSourceBasis configuredBasis =
            reopenConfiguredSelectedSourceBasis(configuration, store);
        java.util.Set<AnalysisRunId> gatedRuns = new java.util.LinkedHashSet<>();
        requireSavedAnalysisRunBasis(
            configuredBasis, store, gatedRuns, materialState.sourceRunId());
        requireSavedAnalysisRunBasis(configuredBasis, store, gatedRuns, activityModelBatchId);
        if (reuseFromModelBatchId != null) {
          requireSavedAnalysisRunBasis(configuredBasis, store, gatedRuns, reuseFromModelBatchId);
        }
        if (catalogFromModelBatchId != null) {
          requireSavedAnalysisRunBasis(configuredBasis, store, gatedRuns, catalogFromModelBatchId);
        }
        verifiedBasis =
            requireMaterialProvenance(
                configuredBasis,
                () -> {
                  verifySavedM10MaterialLink(configuration, store, materialState);
                  return actualLegacyMaterialBasis(
                      configuration,
                      inputAnalysisSteps,
                      processSourceInventory(inputAnalysisSteps, materialState));
                });
      }
      ModelJobsConfiguration modelJobs = configuration.requireModelJobsForExecution();
      java.util.concurrent.atomic.AtomicReference<BusinessProcessWorkflowResult>
          completedProcesses = new java.util.concurrent.atomic.AtomicReference<>();
      RepositoryAnalysisRunCoordinator coordinator =
          RepositoryAnalysisRunCoordinator.configured(
              request -> {
                if (request.intent() != AnalysisExecutionIntent.DISCOVER_PROCESSES
                    || !activityModelBatchId.equals(request.upstreamRunId())) {
                  throw failure("ANALYSIS_EXECUTION_INTENT_INVALID");
                }
                validateReuseBatch(
                    store, modelJobs, materialState, request.runId(), reuseFromModelBatchId);
                ProcessDiscoveryRequest readingRequest =
                    assembleProcessDiscoveryRequest(
                        configuration,
                        store,
                        inputModules,
                        inputAnalysisSteps,
                        modelJobs,
                        materialState,
                        activityModelBatchId,
                        request.runId(),
                        catalogFromModelBatchId,
                        focusQuestion);
                validateProcessReuseActivity(
                    modelJobs, readingRequest.activities().checkpoint(), reuseFromModelBatchId);
                validateProcessReuseReadingInputs(
                    configuration, modelJobs, reuseFromModelBatchId, readingRequest);
                writeProcessModelJobExecutionConfiguration(
                    configuration,
                    modelJobs,
                    materialState,
                    readingRequest.activities().checkpoint(),
                    request.runId(),
                    reuseFromModelBatchId,
                    readingRequest);
                ModelJobExecutionConfiguration execution =
                    modelJobExecutionConfiguration(
                        modelJobs,
                        request.runId(),
                        reuseFromModelBatchId,
                        configuration.activityReadingProfile());
                AnalysisRunRequest outputRequest =
                    RunStoreBootstrap.reopenPersistedAnalysisRunRequest(store, request.runId())
                        .request();
                BusinessProcessWorkflowResult result =
                    new PersistedBusinessProcessRunExecutor(
                            inputModules,
                            outputModules,
                            artifactControls(outputRequest),
                            execution,
                            readingRequest.profile())
                        .withSemanticPublication(configuration.usesSemanticBusinessPublications())
                        .execute(readingRequest);
                completedProcesses.set(result);
                return withSelectedSourceBasis(
                    new AnalysisRunOutput(
                        materialState.sourceRunId(),
                        readingRequest.materials().checkpoint(),
                        readingRequest.activities().checkpoint(),
                        result.publication().checkpoint(),
                        null),
                    verifiedBasis);
              });
      LocalRepositoryAnalysisAgent agent = new LocalRepositoryAnalysisAgent(store, coordinator);
      AnalysisRunRequest sourceRequest =
          RunStoreBootstrap.reopenPersistedAnalysisRunRequest(store, materialState.sourceRunId())
              .request();
      AnalysisRunRequest batchRequest =
          verifiedBasis == null
              ? modelBatchRequest(
                  sourceRequest, artifactReference(configuration.policyRegistry().reference()))
              : modelBatchRequest(
                  sourceRequest,
                  verifiedBasis,
                  artifactReference(configuration.policyRegistry().reference()));
      AnalysisRunReference queued = queuedRun(store, agent, requestedRunId, batchRequest);
      AnalysisRunReference finished =
          agent.executeStep(
              new AnalysisStepExecutionRequest(
                  queued.runId(),
                  AnalysisExecutionIntent.DISCOVER_PROCESSES,
                  activityModelBatchId,
                  null));
      BusinessProcessWorkflowResult result = completedProcesses.get();
      if (result == null) {
        throw failure("BUSINESS_PROCESS_RESULT_INVALID");
      }
      Path document = businessProcessesPath(configuration, finished.runId());
      output.printf("sourceRunId=%s%n", materialState.sourceRunId().value());
      output.printf("activityModelBatchId=%s%n", activityModelBatchId.value());
      output.printf("modelBatchId=%s%n", finished.runId().value());
      output.printf("lifecycleState=%s%n", finished.lifecycleState());
      output.printf("businessProcessCount=%d%n", result.publication().catalog().processes().size());
      output.printf(
          "semanticDeliveryStatus=%s%n", result.publication().coverage().semanticDeliveryStatus());
      output.printf("businessProcessesFile=%s%n", document);
    }
  }

  private static void executeCodeReadingBusinessProcesses(
      RepositoryRunConfiguration configuration,
      AnalysisRunId activityModelBatchId,
      AnalysisRunId reuseFromModelBatchId,
      AnalysisRunId catalogFromModelBatchId,
      String focusQuestion,
      AnalysisRunId requestedRunId,
      PrintWriter output) {
    executeCodeReadingBusinessProcesses(configuration, activityModelBatchId, reuseFromModelBatchId,
        catalogFromModelBatchId, focusQuestion, requestedRunId, output, null, null);
  }

  private static void prepareCodeReadingBusinessProcessCapacity(
      RepositoryRunConfiguration configuration, Arguments arguments, PrintWriter output) {
    var state = loadCodeReadingInput(configuration, arguments.materialRunId(), arguments.technicalConfiguration());
    if (!state.materialProfile().equals(configuration.readingMaterialProfile())) {
      throw failure("MATERIALS_STATE_CONFIGURATION_MISMATCH");
    }
    var batch = arguments.activityModelBatchId();
    var jobs = configuration.requireModelJobsForStorage();
    requireSharedReadingBudget(jobs, state);
    try (RunStoreHandle store = RunStoreBootstrap.open(configuration.runStore())) {
      verifyConfiguredCodeReadingSource(configuration, store, state);
      requireCodeReadingBatchSource(configuration, store, state, batch);
      var inputs = inputStepArtifacts(configuration, store);
      var modules = moduleArtifacts(configuration, store);
      var materials = reopenCodeReadingInput(configuration, state, inputs);
      var request = assembleCodeReadingProcessDiscoveryRequest(configuration, store, modules, inputs,
          state, materials, batch, batch, arguments.focusQuestion());
      var controls = artifactControls(RunStoreBootstrap.reopenPersistedAnalysisRunRequest(store, batch).request());
      var execution = activityReviewVerificationConfiguration(configuration, jobs, batch);
      var preparation = new PersistedBusinessProcessRunExecutor(
              modules, inputs, modules, controls, execution, request.profile())
          .withSemanticPublication(configuration.usesSemanticBusinessPublications())
          .withBoundedProcessReading(true)
          .prepareCapacity(request);
      var envelope = JsonNodeFactory.instance.objectNode()
          .put("materialRun", arguments.materialRunId().value()).put("activityRun", batch.value());
      envelope.set("capacityPreflight", new com.fasterxml.jackson.databind.ObjectMapper().valueToTree(preparation));
      output.println(envelope.toPrettyString());
    }
  }

  private static void executeCodeReadingBusinessProcesses(
      RepositoryRunConfiguration configuration,
      AnalysisRunId activityModelBatchId,
      AnalysisRunId reuseFromModelBatchId,
      AnalysisRunId catalogFromModelBatchId,
      String focusQuestion,
      AnalysisRunId requestedRunId,
      PrintWriter output, AnalysisRunId materialRun, Path technicalConfiguration) {
    if (catalogFromModelBatchId != null) {
      throw failure("PROCESS_CATALOG_INPUT_REQUIRES_MATCHING_ACTIVITY_SOURCE");
    }
    CodeReadingMaterialInput state =
        loadCodeReadingInput(configuration, materialRun, technicalConfiguration);
    if (!state.materialProfile().equals(configuration.readingMaterialProfile())) {
      throw failure("MATERIALS_STATE_CONFIGURATION_MISMATCH");
    }
    try (RunStoreHandle store = RunStoreBootstrap.open(configuration.runStore())) {
      CanonicalAnalysisStepArtifactStore inputSteps = inputStepArtifacts(configuration, store);
      CanonicalModuleArtifactStore outputModules = moduleArtifacts(configuration, store);
      SelectedSourceBasis verifiedBasis = verifyConfiguredCodeReadingSource(configuration, store, state);
      if (verifiedBasis != null) {
        requireCodeReadingBatchSource(configuration, store, state, activityModelBatchId);
        if (reuseFromModelBatchId != null) {
          requireCodeReadingBatchSource(configuration, store, state, reuseFromModelBatchId);
        }
      }
      ModelJobsConfiguration modelJobs = configuration.requireModelJobsForExecution();
      CodeReadingMaterialSet materials =
          reopenCodeReadingInput(configuration, state, inputSteps);
      requireSharedReadingBudget(modelJobs, state);
      java.util.concurrent.atomic.AtomicReference<BusinessProcessWorkflowResult> completed =
          new java.util.concurrent.atomic.AtomicReference<>();
      RepositoryAnalysisRunCoordinator coordinator =
          RepositoryAnalysisRunCoordinator.configured(
              request -> {
                if (request.intent() != AnalysisExecutionIntent.DISCOVER_PROCESSES
                    || !activityModelBatchId.equals(request.upstreamRunId())) {
                  throw failure("ANALYSIS_EXECUTION_INTENT_INVALID");
                }
                validateCodeReadingReuseBatch(
                    store, modelJobs, state, request.runId(), reuseFromModelBatchId);
                ProcessDiscoveryRequest readingRequest =
                    assembleCodeReadingProcessDiscoveryRequest(
                        configuration,
                        store,
                        outputModules,
                        inputSteps,
                        state,
                        materials,
                        activityModelBatchId,
                        request.runId(),
                        focusQuestion);
                validateProcessReuseActivity(
                    modelJobs, readingRequest.activities().checkpoint(), reuseFromModelBatchId);
                validateCodeReadingProcessReuseInputs(
                    configuration, modelJobs, reuseFromModelBatchId, readingRequest);
                boolean bounded = usesBoundedCodeReadingProcess(modelJobs, request.runId(),
                    reuseFromModelBatchId, materialRun != null, readingRequest.profile());
                writeCodeReadingProcessModelJobExecutionConfiguration(
                    configuration, modelJobs, state, readingRequest, request.runId(), reuseFromModelBatchId, bounded);
                ModelJobExecutionConfiguration execution =
                    modelJobExecutionConfiguration(
                        modelJobs,
                        request.runId(),
                        reuseFromModelBatchId,
                        configuration.activityReadingProfile());
                AnalysisRunRequest outputRequest =
                    RunStoreBootstrap.reopenPersistedAnalysisRunRequest(store, request.runId())
                        .request();
                BusinessProcessWorkflowResult result =
                    new PersistedBusinessProcessRunExecutor(
                            outputModules,
                            inputSteps,
                            outputModules,
                            artifactControls(outputRequest),
                            execution,
                            readingRequest.profile())
                        .withSemanticPublication(configuration.usesSemanticBusinessPublications())
                        .withBoundedProcessReading(bounded)
                        .execute(readingRequest);
                completed.set(result);
                return withSelectedSourceBasis(
                    codeReadingProcessOutput(state,
                        state.sourceRunId(),
                        state.readingMaterialCheckpoint(),
                        readingRequest.activities().checkpoint(),
                        result.publication().checkpoint()),
                    verifiedBasis);
              });
      LocalRepositoryAnalysisAgent agent = new LocalRepositoryAnalysisAgent(store, coordinator);
      AnalysisRunRequest sourceRequest =
          codeReadingSourceRequest(configuration, store, state);
      AnalysisRunRequest batchRequest =
          verifiedBasis == null
              ? modelBatchRequest(
                  sourceRequest, artifactReference(configuration.policyRegistry().reference()))
              : modelBatchRequest(
                  sourceRequest,
                  verifiedBasis,
                  artifactReference(configuration.policyRegistry().reference()));
      AnalysisRunReference queued = queuedRun(store, agent, requestedRunId, batchRequest);
      AnalysisRunReference finished =
          agent.executeStep(
              new AnalysisStepExecutionRequest(
                  queued.runId(),
                  AnalysisExecutionIntent.DISCOVER_PROCESSES,
                  activityModelBatchId,
                  null));
      BusinessProcessWorkflowResult result = completed.get();
      if (result == null) {
        throw failure("BUSINESS_PROCESS_RESULT_INVALID");
      }
      output.printf("sourceRunId=%s%n", state.sourceRunId().value());
      output.printf("activityModelBatchId=%s%n", activityModelBatchId.value());
      output.printf("modelBatchId=%s%n", finished.runId().value());
      output.printf("lifecycleState=%s%n", finished.lifecycleState());
      output.printf("businessProcessCount=%d%n", result.publication().catalog().processes().size());
      output.printf(
          "semanticDeliveryStatus=%s%n", result.publication().coverage().semanticDeliveryStatus());
      output.printf(
          "businessProcessesFile=%s%n", businessProcessesPath(configuration, finished.runId()));
    }
  }

  static ProcessDiscoveryRequest assembleCodeReadingProcessDiscoveryRequest(
      RepositoryRunConfiguration configuration,
      RunStoreHandle store,
      CanonicalModuleArtifactStore activityModules,
      CanonicalAnalysisStepArtifactStore inputSteps,
      CodeReadingMaterialInput materialState,
      CodeReadingMaterialSet materials,
      AnalysisRunId activityModelBatchId,
      AnalysisRunId outputRunId,
      String focusQuestion) {
    AnalysisRunOutput activityOutput =
        RunStoreBootstrap.reopenAnalysisRunOutput(store, activityModelBatchId)
            .orElseThrow(() -> failure("ACTIVITY_MODEL_BATCH_OUTPUT_MISSING"));
    if (!activityOutput.hasActivityCheckpoint()
        || !materialState
            .readingMaterialCheckpoint()
            .equals(activityOutput.readingMaterialCheckpoint())
        || !materialState.sourceRunId().equals(activityOutput.sourceRunId())) {
      throw failure("ACTIVITY_MODEL_BATCH_INPUT_MISMATCH");
    }
    if (!activityOutput.hasCompletedActivities()) throw failure("PROCESS_DISCOVERY_PARTIAL_ACTIVITY_INPUT");
    if (!activityModelBatchId.equals(activityOutput.activityCheckpoint().address().runId()))
      throw failure("ACTIVITY_MODEL_BATCH_INPUT_MISMATCH");
    ActivityExplanationResult activities =
        new ActivityExplanationCheckpointReader(activityModules)
            .reopen(activityOutput.activityCheckpoint());
    verifyCumulativeActivityAdmission(configuration, store, materialState, activityModelBatchId, activities);
    org.sourceanalysis.app.analysis.inventory.VerifiedSourceTextReader sourceTextReader =
        materialState.sourceTextReader() != null ? materialState.sourceTextReader() :
        new PersistedVerifiedSourceTextReader(
            inputSteps, new LocalGitSourceRegistry(configuration.captureWorkspace()));
    return new ProcessDiscoveryRequest(
        activities,
        materials,
        materialState.readingMaterialCheckpoint(),
        configuration.requireProcessDiscoveryProfile(),
        outputRunId,
        materials.header().sourceInventory(),
        sourceTextReader,
        null,
        focusQuestion);
  }

  /**
   * Opens the fixed Activity/M10/frozen-source inputs for one already-queued process model batch.
   *
   * <p>This is package-visible so the fixed acceptance driver uses the exact same durable input
   * validation as the configured CLI; it is not a second command or public Agent request.
   */
  static ProcessDiscoveryRequest assembleProcessDiscoveryRequest(
      RepositoryRunConfiguration configuration,
      RunStoreHandle store,
      CanonicalModuleArtifactStore inputModules,
      CanonicalAnalysisStepArtifactStore analysisSteps,
      ModelJobsConfiguration modelJobs,
      LegacyFlowMaterialRunStateCodec.SavedState materialState,
      AnalysisRunId activityModelBatchId,
      AnalysisRunId outputRunId,
      AnalysisRunId catalogFromModelBatchId,
      String focusQuestion) {
    Objects.requireNonNull(configuration, "repository configuration");
    Objects.requireNonNull(store, "run store");
    Objects.requireNonNull(inputModules, "input module artifacts");
    Objects.requireNonNull(analysisSteps, "analysis step artifacts");
    Objects.requireNonNull(modelJobs, "model jobs configuration");
    Objects.requireNonNull(materialState, "saved material state");
    Objects.requireNonNull(activityModelBatchId, "activity model batch ID");
    Objects.requireNonNull(outputRunId, "process output run ID");

    AnalysisRunOutput activityOutput =
        RunStoreBootstrap.reopenAnalysisRunOutput(store, activityModelBatchId)
            .orElseThrow(() -> failure("ACTIVITY_MODEL_BATCH_OUTPUT_MISSING"));
    if (activityOutput.activityCheckpoint() == null
        || !activityOutput
            .businessMaterialCheckpoint()
            .equals(materialState.materialsCheckpoint())) {
      throw failure("ACTIVITY_MODEL_BATCH_INPUT_MISMATCH");
    }
    ActivityExplanationResult activities =
        new ActivityExplanationCheckpointReader(inputModules)
            .reopen(activityOutput.activityCheckpoint());
    BusinessMaterialBuildResult materials =
        new org.sourceanalysis.app.analysis.interpretation.material
                .BusinessMaterialCheckpointReader(inputModules)
            .reopen(materialState.materialsCheckpoint());
    VerifiedSourceInventoryReference sourceInventory =
        processSourceInventory(analysisSteps, materialState);
    PersistedVerifiedSourceTextReader sourceTextReader =
        new PersistedVerifiedSourceTextReader(
            analysisSteps, new LocalGitSourceRegistry(configuration.captureWorkspace()));
    ImmutableBytes savedCatalogInput =
        reopenCatalogInput(
            store,
            configuration,
            modelJobs,
            materialState,
            activities.checkpoint(),
            catalogFromModelBatchId);
    return new ProcessDiscoveryRequest(
        activities,
        materials,
        configuration.requireProcessDiscoveryProfile(),
        outputRunId,
        sourceInventory,
        sourceTextReader,
        savedCatalogInput,
        focusQuestion);
  }

  static void validateProcessReuseActivity(
      ModelJobsConfiguration modelJobs,
      org.sourceanalysis.app.artifact.ModulePublicationReference activityCheckpoint,
      AnalysisRunId reuseFromModelBatchId) {
    if (reuseFromModelBatchId == null) {
      return;
    }
    ObjectNode execution = readModelJobExecutionConfiguration(modelJobs, reuseFromModelBatchId);
    JsonNode saved = execution.path("activityCheckpoint");
    if (!saved.isObject()
        || !activityCheckpoint.equals(LegacyFlowMaterialRunStateCodec.loadCheckpoint((ObjectNode) saved))) {
      throw failure("MODEL_REUSE_ACTIVITY_MISMATCH");
    }
  }

  static VerifiedSourceInventoryReference processSourceInventory(
      CanonicalAnalysisStepArtifactStore analysisSteps, LegacyFlowMaterialRunStateCodec.SavedState materials) {
    ReopenedAnalysisStepPublication flows =
        analysisSteps.reopen(materials.businessFlows().publication());
    if (!materials.businessFlows().publication().equals(flows.reference())
        || flows.reference().address().analysisStepKey() != AnalysisStepKey.BUSINESS_FLOWS
        || !materials.sourceRunId().equals(flows.reference().address().runId())) {
      throw failure("PROCESS_SOURCE_INVENTORY_MISMATCH");
    }
    List<AnalysisStepPublicationReference> inventories =
        flows.receipt().upstreamAnalysisStepReferences().stream()
            .filter(
                value ->
                    value.address().analysisStepKey() == AnalysisStepKey.VERIFIED_SOURCE_INVENTORY)
            .toList();
    if (inventories.size() != 1
        || !materials.sourceRunId().equals(inventories.get(0).address().runId())) {
      throw failure("PROCESS_SOURCE_INVENTORY_MISMATCH");
    }
    return new VerifiedSourceInventoryReference(inventories.get(0));
  }

  static ImmutableBytes reopenCatalogInput(
      RunStoreHandle store,
      RepositoryRunConfiguration configuration,
      ModelJobsConfiguration modelJobs,
      LegacyFlowMaterialRunStateCodec.SavedState materials,
      org.sourceanalysis.app.artifact.ModulePublicationReference activityCheckpoint,
      AnalysisRunId catalogFromModelBatchId) {
    if (catalogFromModelBatchId == null) {
      return null;
    }
    if (catalogFromModelBatchId.equals(materials.sourceRunId())) {
      throw failure("PROCESS_CATALOG_INPUT_SOURCE_INVALID");
    }
    AnalysisRunReference catalog =
        RunStoreBootstrap.reopenAnalysisRun(store, catalogFromModelBatchId);
    if (catalog.lifecycleState() == AnalysisRunLifecycleState.QUEUED
        || catalog.lifecycleState() == AnalysisRunLifecycleState.RUNNING) {
      throw failure("PROCESS_CATALOG_INPUT_NOT_STOPPED");
    }
    ObjectNode execution = readModelJobExecutionConfiguration(modelJobs, catalogFromModelBatchId);
    try {
      if (!MODEL_JOB_EXECUTION_CONFIGURATION_SCHEMA.equals(stateText(execution, "schemaVersion"))
          || !materials.sourceRunId().value().equals(stateText(execution, "sourceRunId"))
          || !materials
              .materialsCheckpoint()
              .equals(
                  LegacyFlowMaterialRunStateCodec.loadCheckpoint(
                      stateObject(execution, "materialsCheckpoint")))
          || !activityCheckpoint.equals(
              LegacyFlowMaterialRunStateCodec.loadCheckpoint(stateObject(execution, "activityCheckpoint")))) {
        throw failure("PROCESS_CATALOG_INPUT_MISMATCH");
      }
    } catch (LauncherException invalid) {
      if ("PROCESS_CATALOG_INPUT_MISMATCH".equals(invalid.getMessage())) {
        throw invalid;
      }
      throw failure("PROCESS_CATALOG_INPUT_MISMATCH", invalid);
    }
    PrivateModelJobResultStore results =
        new PrivateModelJobResultStore(
            modelJobs.journalDirectory(), catalogFromModelBatchId, "process-catalog");
    ObjectNode pair =
        results
            .readCatalogInput("business-catalog-merge")
            .or(() -> results.readCatalogInput("business-catalog"))
            .orElseThrow(() -> failure("PROCESS_CATALOG_INPUT_INVALID"));
    return configuration.canonicalJson().encodeCanonical(pair);
  }

  static void validateProcessReuseReadingInputs(
      RepositoryRunConfiguration configuration,
      ModelJobsConfiguration modelJobs,
      AnalysisRunId reuseFromModelBatchId,
      ProcessDiscoveryRequest readingRequest) {
    if (reuseFromModelBatchId == null) {
      return;
    }
    ObjectNode execution = readModelJobExecutionConfiguration(modelJobs, reuseFromModelBatchId);
    if (!PROCESS_MODEL_JOB_EXECUTION_CONFIGURATION_SCHEMA.equals(
            stateText(execution, "schemaVersion"))
        || !sourceInventoryReferenceJson(readingRequest.sourceInventoryReference())
            .equals(execution.path("sourceInventoryReference"))
        || !savedCatalogInputLineageOrNull(configuration, readingRequest.savedCatalogInput())
            .equals(execution.path("savedCatalogInput"))
        || !focusQuestionNode(readingRequest.focusQuestion())
            .equals(execution.path("focusQuestion"))) {
      throw failure("MODEL_REUSE_READING_INPUT_MISMATCH");
    }
  }

  static void validateCodeReadingProcessReuseInputs(
      RepositoryRunConfiguration configuration,
      ModelJobsConfiguration modelJobs,
      AnalysisRunId reuseFromModelBatchId,
      ProcessDiscoveryRequest readingRequest) {
    if (reuseFromModelBatchId == null) {
      return;
    }
    ObjectNode execution = readModelJobExecutionConfiguration(modelJobs, reuseFromModelBatchId);
    requireCodeReadingModelJobExecutionConfiguration(execution);
    if (!"BUSINESS_PROCESSES".equals(stateText(stateObject(execution, "executionScope"), "mode"))
        || !sourceInventoryReferenceJson(readingRequest.sourceInventoryReference())
            .equals(execution.path("sourceInventoryReference"))
        || !savedCatalogInputLineageOrNull(configuration, readingRequest.savedCatalogInput())
            .equals(execution.path("savedCatalogInput"))
        || !focusQuestionNode(readingRequest.focusQuestion())
            .equals(execution.path("focusQuestion"))) {
      throw failure("MODEL_REUSE_READING_INPUT_MISMATCH");
    }
  }

  private static JsonNode savedCatalogInputLineageOrNull(
      RepositoryRunConfiguration configuration, ImmutableBytes savedCatalogInput) {
    return savedCatalogInput == null
        ? JsonNodeFactory.instance.nullNode()
        : savedCatalogInputLineage(configuration.canonicalJson(), savedCatalogInput);
  }

  private static JsonNode focusQuestionNode(String focusQuestion) {
    return focusQuestion == null
        ? JsonNodeFactory.instance.nullNode()
        : JsonNodeFactory.instance.textNode(focusQuestion);
  }

  static void executeInspect(
      RepositoryRunConfiguration configuration, AnalysisRunId runId, PrintWriter output) {
    try (RunStoreHandle store = RunStoreBootstrap.open(configuration.runStore())) {
      RunInspection inspection = new LocalRepositoryAnalysisAgent(store).inspect(runId.value());
      output.printf("runId=%s%n", inspection.analysisRun().runId().value());
      output.printf("lifecycleState=%s%n", inspection.analysisRun().lifecycleState());
      if (inspection.output() != null) {
        output.printf("completedActivities=%s%n", inspection.output().hasCompletedActivities());
        output.printf("completedProcesses=%s%n", inspection.output().hasCompletedProcesses());
        output.printf("completedReport=%s%n", inspection.output().hasCompletedReport());
        output.printf("completedReadingMaterials=%s%n", inspection.output().hasReadingMaterials());
        if (inspection.output().hasActivityCheckpoint()) {
          ActivityExplanationResult activities =
              new ActivityExplanationCheckpointReader(moduleArtifacts(configuration, store))
                  .reopen(inspection.output().activityCheckpoint());
          activities
              .packetCompletion()
              .ifPresent(
                  completion -> {
                    output.printf("packetCompletionCount=%d%n", completion.size());
                    reportPacketCompletion(output, completion);
                  });
        }
      }
    }
  }

  static void executeArtifact(
      RepositoryRunConfiguration configuration,
      AnalysisRunId runId,
      BusinessOutputArtifactKey key,
      int maxBytes,
      String artifactFormat,
      Path artifactOutput,
      PrintWriter output) {
    try (RunStoreHandle store = RunStoreBootstrap.open(configuration.runStore())) {
      if (artifactFormat == null) {
        CanonicalModuleArtifactStore modules = moduleArtifacts(configuration, store);
        CanonicalAnalysisStepArtifactStore steps = inputStepArtifacts(configuration, store);
        LocalRepositoryAnalysisAgent agent =
            new LocalRepositoryAnalysisAgent(
                store, null, null, new BusinessCheckpointArtifactReader(modules, steps));
        ArtifactView artifact = agent.artifact(new ArtifactQuery(runId.value(), key, maxBytes));
        output.print(artifact.contentUtf8());
        return;
      }
      if (!"markdown".equals(artifactFormat)
          || artifactOutput == null
          || key != BusinessOutputArtifactKey.CODE_READING_MATERIALS
          || maxBytes <= 0) {
        throw failure("ARGUMENTS_INVALID");
      }
      CanonicalAnalysisStepArtifactStore steps = inputStepArtifacts(configuration, store);
      if (RunStoreBootstrap.reopenAnalysisRun(store, runId).lifecycleState()
          != AnalysisRunLifecycleState.FINISHED) {
        throw failure("ANALYSIS_RUN_ARTIFACT_NOT_READY");
      }
      AnalysisRunOutput analysisOutput =
          RunStoreBootstrap.reopenAnalysisRunOutput(store, runId)
              .orElseThrow(() -> failure("BUSINESS_ARTIFACT_QUERY_INVALID"));
      if (!runId.equals(analysisOutput.sourceRunId())
          || analysisOutput.readingMaterialCheckpoint() == null) {
        throw failure("BUSINESS_ARTIFACT_QUERY_INVALID");
      }
      byte[] markdown =
          CodeReadingMaterialMarkdown.render(
                  new CodeReadingMaterialReader(steps)
                      .reopen(analysisOutput.readingMaterialCheckpoint()))
              .getBytes(StandardCharsets.UTF_8);
      if (markdown.length > maxBytes) {
        throw failure("BUSINESS_ARTIFACT_QUERY_BUDGET_EXCEEDED");
      }
      writeNewAtomically(
          artifactOutput,
          markdown,
          "ARTIFACT_OUTPUT_DESTINATION_INVALID",
          "ARTIFACT_OUTPUT_WRITE_FAILED");
      output.printf("artifactOutput=%s%n", artifactOutput);
    }
  }

  static void executeRender(
      RepositoryRunConfiguration configuration, AnalysisRunId runId, PrintWriter output) {
    try (RunStoreHandle store = RunStoreBootstrap.open(configuration.runStore())) {
      CanonicalModuleArtifactStore modules = inputModuleArtifacts(configuration, store);
      LocalRepositoryAnalysisAgent agent =
          new LocalRepositoryAnalysisAgent(
              store, null, new BusinessReportCheckpointRenderer(modules), null);
      RenderedDocumentReference rendered = agent.render(runId.value());
      output.printf("runId=%s%n", rendered.runId().value());
      output.printf("documentSha256=%s%n", rendered.documentSha256().value());
      output.printf("sizeBytes=%d%n", rendered.sizeBytes());
    }
  }

  static CanonicalModuleArtifactStore moduleArtifacts(
      RepositoryRunConfiguration configuration, RunStoreHandle store) {
    return new FileSystemCanonicalModuleArtifactStore(
        store,
        configuration.canonicalJson(),
        configuration.policyRegistry(),
        configuration.storeLimits());
  }

  /** Selects one declared immutable registry before reopening an Activity checkpoint. */
  static CanonicalModuleArtifactStore activityInputModuleArtifacts(
      RepositoryRunConfiguration configuration, RunStoreHandle store, AnalysisRunId batchId) {
    ArtifactReference persistedRegistry =
        RunStoreBootstrap.reopenPersistedAnalysisRunRequest(store, batchId)
            .request()
            .artifactPolicyRegistryRef();
    CanonicalArtifactPolicyRegistry selected;
    if (persistedRegistry.equals(artifactReference(configuration.policyRegistry().reference()))) {
      selected = configuration.policyRegistry();
    } else if (configuration.historicalActivityPolicyRegistry() != null
        && persistedRegistry.equals(
            artifactReference(configuration.historicalActivityPolicyRegistry().reference()))) {
      selected = configuration.historicalActivityPolicyRegistry();
    } else {
      throw failure("ACTIVITY_INPUT_POLICY_REGISTRY_MISMATCH");
    }
    return new FileSystemCanonicalModuleArtifactStore(
        store, configuration.canonicalJson(), selected, configuration.storeLimits());
  }

  static CanonicalModuleArtifactStore inputModuleArtifacts(
      RepositoryRunConfiguration configuration, RunStoreHandle store) {
    return new FileSystemCanonicalModuleArtifactStore(
        store,
        configuration.canonicalJson(),
        configuration.inputPolicyRegistry(),
        configuration.storeLimits());
  }

  static CanonicalAnalysisStepArtifactStore stepArtifacts(
      RepositoryRunConfiguration configuration, RunStoreHandle store) {
    return new FileSystemCanonicalAnalysisStepArtifactStore(
        store,
        configuration.canonicalJson(),
        configuration.policyRegistry(),
        configuration.storeLimits());
  }

  /** Reopens frozen upstream step artifacts under their configured input-policy registry. */
  static CanonicalAnalysisStepArtifactStore inputStepArtifacts(
      RepositoryRunConfiguration configuration, RunStoreHandle store) {
    return new FileSystemCanonicalAnalysisStepArtifactStore(
        store,
        configuration.canonicalJson(),
        configuration.inputPolicyRegistry(),
        configuration.storeLimits());
  }

  /** Maps one configured binding for legacy direct inspection and single-Provider seams. */
  static ActivityJobExecutionConfiguration activityJobExecutionConfiguration(
      ModelJobsConfiguration modelJobs, String providerBindingKey, AnalysisRunId runId) {
    if (modelJobs.readingBudget() != null) throw failure("SHARED_READING_DIRECT_ROUTE_FORBIDDEN");
    ModelJobProviderConfiguration provider = modelJobs.provider(providerBindingKey);
    String upstream =
        provider.kind() == ModelProviderKind.CODEX_SUBSCRIPTION
            ? (provider.fast() ? "codex_subscription_fast" : "codex_subscription")
            : "openai_api";
    return new ActivityJobExecutionConfiguration(
        Math.min(modelJobs.maxConcurrentJobs(), provider.maxConcurrentJobs()),
        providerBindingKey,
        provider.quotaScope(),
        modelJobs.journalDirectory(),
        runId,
        new ModelRuntimeIdentityV1(
            upstream, provider.model(), provider.reasoningEffort(), "read-only"));
  }

  static ModelJobExecutionConfiguration modelJobExecutionConfiguration(
      ModelJobsConfiguration modelJobs,
      AnalysisRunId runId,
      AnalysisRunId reuseFromModelBatchId,
      ActivityReadingProfile activityReadingProfile) {
    Map<String, ModelJobProviderBinding> providers = new LinkedHashMap<>();
    modelJobs.providers().entrySet().stream()
        .sorted(Map.Entry.comparingByKey())
        .forEach(
            entry ->
                providers.put(
                    entry.getKey(),
                    providerBinding(modelJobs, entry.getKey(), entry.getValue(), runId)));
    return new ModelJobExecutionConfiguration(
        modelJobs.maxConcurrentJobs(),
        providers,
        modelJobs.routing(),
        modelJobs.journalDirectory(),
        runId,
        reuseFromModelBatchId,
        modelJobs.activityRetry(),
        activityReadingProfile);
  }

  static ModelJobProviderBinding providerBinding(
      ModelJobsConfiguration modelJobs,
      String providerKey,
      ModelJobProviderConfiguration configuration,
      AnalysisRunId modelBatchId) {
    String upstream =
        configuration.kind() == ModelProviderKind.CODEX_SUBSCRIPTION
            ? (configuration.fast() ? "codex_subscription_fast" : "codex_subscription")
            : "openai_api";
    ModelRuntimeIdentityV1 expected =
        new ModelRuntimeIdentityV1(
            upstream, configuration.model(), configuration.reasoningEffort(), "read-only");
    Path providerJournal =
        providerJournalDirectory(modelJobs.journalDirectory(), providerKey, modelBatchId);
    List<StructuredModelProvider> clients =
        configuration.authentication().environmentNames().stream()
            .map(
                environmentName ->
                    journaledProvider(modelJobs, modelBatchId, providerKey, configuration, environmentName, providerJournal, expected))
            .toList();
    return new ModelJobProviderBinding(
        providerKey,
        configuration.quotaScope(),
        configuration.maxConcurrentJobs(),
        clients,
        expected,
        configuration.capacity());
  }

  private static String configuredReadingExecutionIdentity(
      AnalysisRunId batch, String providerKey, ModelJobProviderConfiguration configuration) {
    return batch.value() + ":" + providerKey + ":" + configuration.model() + ":" + configuration.serviceTier();
  }

  private static StructuredModelProvider journaledProvider(ModelJobsConfiguration modelJobs,
      AnalysisRunId batch, String providerKey, ModelJobProviderConfiguration configuration,
      String environmentName, Path providerJournal, ModelRuntimeIdentityV1 expected) {
    PrivateModelJobResultStore store = modelJobs.readingBudget() == null ? null
        : new PrivateModelJobResultStore(modelJobs.journalDirectory(), batch, "configured-reading");
    var budget = store == null ? null : reopenSharedReadingBudget(store, modelJobs.readingBudget());
    String executionIdentity = configuredReadingExecutionIdentity(batch, providerKey, configuration);
    Function<StructuredModelRequest,
        Consumer<CodexSubscriptionCallRecord>> observers = null;
    if (configuration.usesSharedReadingRoute() && store != null) {
      observers = request -> {
        String key = RunJournalStructuredProvider.requestKey(request, expected);
        String physical = SharedReadingBudgetProvider.physicalKey(executionIdentity, request);
        ObjectNode binding = JsonNodeFactory.instance.objectNode().put("runId", batch.value())
            .put("phase", "configured-reading").put("taskKey", request.taskId()).put("kind", request.taskKind())
            .put("requestKey", key).put("journalRequest", providerJournal.resolve("request-" + key + ".json").toString())
            .put("physicalAttemptKey", physical).put("logicalRequestKey", SharedReadingBudgetProvider.logicalKey(request))
            .put("cohortId", budget.cohortId()).put("sourceBasisSha256", budget.sourceBasisSha256())
            .put("maxStarts", budget.maxStarts()).put("maxConcurrency", budget.maxConcurrency());
        return observation -> {
          ObjectNode record = observation.toJson(); record.set("binding", binding.deepCopy());
          store.writeStageAttemptRecord(physical, "provider-call", 1,
              observation.event() == CodexSubscriptionCallRecord.Event.REQUEST
                  ? "request" : "outcome", record);
        };
      };
    }
    StructuredModelProvider delegate = configuredProvider(configuration, environmentName, observers);
    if (store != null) {
      delegate = new SharedReadingBudgetProvider(store, budget, executionIdentity, delegate);
    }
    return new RunJournalStructuredProvider(providerJournal, expected, delegate);
  }

  static StructuredModelProvider journaledProvider(ModelJobProviderConfiguration configuration,
      String environmentName, Path providerJournal, ModelRuntimeIdentityV1 expected) {
    if (configuration.usesSharedReadingRoute()) throw failure("SHARED_READING_DIRECT_ROUTE_FORBIDDEN");
    return new RunJournalStructuredProvider(providerJournal, expected, configuredProvider(configuration, environmentName));
  }

  private static StructuredModelProvider configuredProvider(ModelJobProviderConfiguration configuration, String environmentName) {
    return configuredProvider(configuration, environmentName, null);
  }

  private static StructuredModelProvider configuredProvider(ModelJobProviderConfiguration configuration, String environmentName,
      Function<StructuredModelRequest,
          Consumer<CodexSubscriptionCallRecord>> observers) {
    String credential = System.getenv(environmentName);
    if (credential == null || credential.isBlank()) {
      throw failure("MODEL_AUTH_ENV_MISSING");
    }
    StructuredModelProvider delegate;
    if (configuration.kind() == ModelProviderKind.CODEX_SUBSCRIPTION) {
      CodexSubscriptionProfile profile = new CodexSubscriptionProfile(
                  configuration.executable(),
                  Path.of(credential),
                  configuration.model(),
                  configuration.reasoningEffort(),
                  configuration.timeout());
      if (configuration.fast()) {
        StructuredModelProvider fast =
            CodexSubscriptionStructuredProvider.forFastProvidedMaterials(profile, observers);
        delegate = new StructuredModelProvider() {
          @Override public StructuredModelResponse generate(
              StructuredModelRequest request) {
            return generate(request, ignored -> {});
          }
          @Override public StructuredModelResponse generate(
              StructuredModelRequest request,
              Consumer<StructuredModelRawCapture> rawObserver) {
            var response = fast.generate(request, rawObserver);
            ModelRuntimeIdentityV1 actual = response.runtimeIdentity();
            if (!new ModelRuntimeIdentityV1("codex_subscription", configuration.model(), configuration.reasoningEffort(), "read-only").equals(actual))
              throw new StructuredModelProviderFailure("RUNTIME_IDENTITY_MISMATCH", true, true);
            return new StructuredModelResponse(response.responseJson(),
                new ModelRuntimeIdentityV1("codex_subscription_fast", actual.model(), actual.reasoningEffort(), actual.sandbox()));
          }
        };
      } else if (configuration.usesSharedReadingRoute()) {
        delegate = CodexSubscriptionStructuredProvider.forRefinementMaterials(profile, observers);
      } else {
        delegate = new CodexSubscriptionStructuredProvider(profile);
      }
    } else {
      delegate =
          new OpenAiResponsesStructuredProvider(
              new OpenAiResponsesProfile(
                  URI.create(configuration.endpoint()),
                  credential,
                  configuration.model(),
                  configuration.reasoningEffort(),
                  configuration.timeout()));
    }
    return delegate;
  }

  private static PrivateModelJobResultStore.ReadingBudgetBinding reopenSharedReadingBudget(
      PrivateModelJobResultStore store, ObjectNode budget) {
    List<String> entries = sharedReadingBudgetEntries(budget);
    return store.reopenOntologyReadingBudget(stateText(budget, "cohortId"), stateText(budget, "sourceBasisSha256"),
        entries, statePositiveInt(budget, "maxStarts"), statePositiveInt(budget, "maxConcurrency"));
  }

  private static List<String> sharedReadingBudgetEntries(ObjectNode budget) {
    List<String> entries = new java.util.ArrayList<>();
    for (JsonNode entry : budget.path("entryIds")) {
      if (!entry.isTextual()) throw failure("READING_BUDGET_BINDING_INVALID");
      entries.add(entry.asText());
    }
    return entries;
  }

  private static void requireSharedReadingBudget(ModelJobsConfiguration modelJobs,
      CodeReadingMaterialInput input) {
    if (input.verifiedSourceBasis() != null && (modelJobs.readingBudget() == null
        || modelJobs.providers().values().stream().anyMatch(value -> !value.usesSharedReadingRoute())))
      throw failure("FRESH_READING_FAST_SHARED_BUDGET_REQUIRED");
    if (modelJobs.readingBudget() == null) return;
    if (input.verifiedSourceBasis() == null) throw failure("READING_BUDGET_SOURCE_MISMATCH");
    var store = new PrivateModelJobResultStore(modelJobs.journalDirectory(), input.sourceRunId(), "configured-reading");
    var binding = reopenSharedReadingBudget(store, modelJobs.readingBudget());
    String sourceSha = sha256(configurationSourceBasisBytes(input.verifiedSourceBasis()));
    if (!binding.sourceBasisSha256().equals(sourceSha))
      throw failure("READING_BUDGET_SOURCE_MISMATCH");
  }

  private static byte[] configurationSourceBasisBytes(SelectedSourceBasis basis) {
    return new CanonicalJsonCodec().encodeCanonical(org.sourceanalysis.app.runtime.OntologyRuntimeCodec.encodeSelectedSourceBasis(basis)).copyToByteArray();
  }

  static Path providerJournalDirectory(
      Path journalRoot, String providerKey, AnalysisRunId modelBatchId) {
    Path providers = checkedDirectory(journalRoot, "providers");
    Path provider = checkedDirectory(providers, providerKey);
    return checkedDirectory(
        provider, sha256(modelBatchId.value().getBytes(StandardCharsets.UTF_8)));
  }

  static Path checkedDirectory(Path parent, String name) {
    Path child = parent.resolve(name);
    try {
      if (Files.exists(child, LinkOption.NOFOLLOW_LINKS)) {
        if (Files.isSymbolicLink(child) || !Files.isDirectory(child, LinkOption.NOFOLLOW_LINKS)) {
          throw failure("MODEL_JOURNAL_DIRECTORY_INVALID");
        }
      } else {
        Files.createDirectory(child);
      }
      return child.toRealPath();
    } catch (IOException | SecurityException invalid) {
      throw failure("MODEL_JOURNAL_DIRECTORY_INVALID", invalid);
    }
  }

  static LegacyFlowMaterialRunStateCodec.SavedState loadFlowMaterialState(RepositoryRunConfiguration configuration) {
    LegacyFlowMaterialRunStateCodec.SavedState state;
    try {
      state = LegacyFlowMaterialRunStateCodec.load(configuration.stateFile(), configuration.canonicalJson());
    } catch (IllegalArgumentException invalid) {
      if (invalid.getMessage() != null
          && invalid.getMessage().startsWith("MATERIALS_STATE_V3_INVALID")) {
        throw failure("MATERIALS_STATE_INVALID", invalid);
      }
      throw invalid;
    }
    if (!state.materialProfile().equals(configuration.materialProfile())) {
      throw failure("MATERIALS_STATE_CONFIGURATION_MISMATCH");
    }
    return state;
  }

  static AnalysisRunReference startModelBatch(
      RunStoreHandle store,
      AnalysisRunId sourceRunId,
      ArtifactReference outputPolicy,
      AnalysisRunId requestedRunId) {
    return startModelBatch(store, sourceRunId, outputPolicy, requestedRunId, null);
  }

  static AnalysisRunReference startModelBatch(
      RunStoreHandle store,
      AnalysisRunId sourceRunId,
      ArtifactReference outputPolicy,
      AnalysisRunId requestedRunId,
      SelectedSourceBasis verifiedBasis) {
    org.sourceanalysis.app.runtime.PersistedAnalysisRunRequest source =
        RunStoreBootstrap.reopenPersistedAnalysisRunRequest(store, sourceRunId);
    AnalysisRunRequest expected =
        verifiedBasis == null
            ? modelBatchRequest(source.request(), outputPolicy)
            : modelBatchRequest(source.request(), verifiedBasis, outputPolicy);
    AnalysisRunReference queued = queuedRun(store, null, requestedRunId, expected);
    return RunStoreBootstrap.transitionAnalysisRun(
        store, queued.runId(), AnalysisRunLifecycleState.QUEUED, AnalysisRunLifecycleState.RUNNING);
  }

  static AnalysisRunReference queuedRun(
      RunStoreHandle store,
      LocalRepositoryAnalysisAgent agent,
      AnalysisRunId requestedRunId,
      AnalysisRunRequest expectedRequest) {
    if (requestedRunId == null) {
      return agent == null
          ? RunStoreBootstrap.queueAnalysisRun(store, expectedRequest)
          : agent.start(expectedRequest);
    }
    AnalysisRunReference queued = RunStoreBootstrap.reopenAnalysisRun(store, requestedRunId);
    AnalysisRunRequest actual =
        RunStoreBootstrap.reopenPersistedAnalysisRunRequest(store, requestedRunId).request();
    if (queued.lifecycleState() != AnalysisRunLifecycleState.QUEUED
        || !actual.equals(expectedRequest)) {
      throw failure("QUEUED_RUN_INPUT_MISMATCH");
    }
    return queued;
  }

  static AnalysisRunRequest modelBatchRequest(
      AnalysisRunRequest source, ArtifactReference outputPolicy) {
    Objects.requireNonNull(source, "source analysis run request");
    Objects.requireNonNull(outputPolicy, "output artifact policy registry");
    if (!source.usesLegacyV2Wire()) {
      return AnalysisRunRequest.analysis(
          source.selectedSourceBasis(),
          source.frozenRepositoryRequestRef(),
          source.profileBundleRef(),
          source.resourceBudgetRef(),
          source.toolchainRef(),
          source.schemaBundleRef(),
          source.promptBundleRef(),
          source.organizationRegistrySeedRef(),
          outputPolicy,
          source.candidateSeriesRef(),
          source.readerCandidateRound(),
          source.parentCandidateRef(),
          source.approvedFindingRefs());
    }
    return new AnalysisRunRequest(
        source.sourceRegistrationId(),
        source.frozenRepositoryRequestRef(),
        source.profileBundleRef(),
        source.resourceBudgetRef(),
        source.toolchainRef(),
        source.schemaBundleRef(),
        source.promptBundleRef(),
        source.organizationRegistrySeedRef(),
        outputPolicy,
        source.candidateSeriesRef(),
        source.readerCandidateRound(),
        source.parentCandidateRef(),
        source.approvedFindingRefs());
  }

  /**
   * Creates a v3 model-batch request from an historical or prepared source request, binding the
   * source basis independently reopened by the caller. This deliberately never infers the basis
   * from a legacy source-registration ID.
   */
  static AnalysisRunRequest modelBatchRequest(
      AnalysisRunRequest source,
      SelectedSourceBasis explicitSelectedBasis,
      ArtifactReference outputPolicy) {
    Objects.requireNonNull(source, "source analysis run request");
    Objects.requireNonNull(explicitSelectedBasis, "explicit selected source basis");
    Objects.requireNonNull(outputPolicy, "output artifact policy registry");
    return AnalysisRunRequest.analysis(
        explicitSelectedBasis,
        source.frozenRepositoryRequestRef(),
        source.profileBundleRef(),
        source.resourceBudgetRef(),
        source.toolchainRef(),
        source.schemaBundleRef(),
        source.promptBundleRef(),
        source.organizationRegistrySeedRef(),
        outputPolicy,
        source.candidateSeriesRef(),
        source.readerCandidateRound(),
        source.parentCandidateRef(),
        source.approvedFindingRefs());
  }

  static AnalysisRunOutput withSelectedSourceBasis(
      AnalysisRunOutput shape, SelectedSourceBasis selectedSourceBasis) {
    Objects.requireNonNull(shape, "analysis run output shape");
    return selectedSourceBasis == null
        ? shape
        : AnalysisRunOutput.analysisV7(shape, selectedSourceBasis);
  }

  static ArtifactControls artifactControls(AnalysisRunRequest request) {
    return new ArtifactControls(
        request.toolchainRef().sha256(),
        request.profileBundleRef().sha256(),
        request.schemaBundleRef().sha256(),
        request.promptBundleRef().sha256(),
        new ArtifactPolicyRegistryReference(
            request.artifactPolicyRegistryRef().artifactId(),
            request.artifactPolicyRegistryRef().sha256()));
  }

  static SelectedSourceBasis verifyConfiguredMaterialSource(
      RepositoryRunConfiguration configuration,
      RunStoreHandle store,
      LegacyFlowMaterialRunStateCodec.SavedState state) {
    if (configuration.sourceSelection() != null) {
      SelectedSourceBasis expectedBasis =
          requireConfiguredAnalysisSourceBasis(configuration, store, state.sourceRunId());
      CanonicalAnalysisStepArtifactStore steps = inputStepArtifacts(configuration, store);
      CanonicalModuleArtifactStore modules = inputModuleArtifacts(configuration, store);
      return requireMaterialProvenance(
          expectedBasis,
          () -> {
            LegacyFlowMaterialRunStateCodec.verifyMaterialLink(state, steps, modules);
            return actualLegacyMaterialBasis(
                configuration, steps, processSourceInventory(steps, state));
          });
    }
    verifySavedM10MaterialLink(configuration, store, state);
    org.sourceanalysis.app.runtime.PersistedAnalysisRunRequest source =
        RunStoreBootstrap.reopenPersistedAnalysisRunRequest(store, state.sourceRunId());
    RegisteredSourceCapture capture =
        new LocalGitSourceRegistry(configuration.captureWorkspace())
            .reopen(source.request().sourceRegistrationId());
    LegacyFlowMaterialRunStateCodec.verifyConfiguredSource(
        state,
        source.request().sourceRegistrationId(),
        capture,
        configuration.repositoryIdentity(),
        configuration.commitId());
    return null;
  }

  /**
   * Reopens both sides of the historical M10 link before a source basis is derived from the
   * reachable Step01 publication. This is deliberately earlier than model configuration loading.
   */
  private static void verifySavedM10MaterialLink(
      RepositoryRunConfiguration configuration,
      RunStoreHandle store,
      LegacyFlowMaterialRunStateCodec.SavedState state) {
    LegacyFlowMaterialRunStateCodec.verifyMaterialLink(
        state,
        inputStepArtifacts(configuration, store),
        inputModuleArtifacts(configuration, store));
  }

  /**
   * Admits a historical material state only when its own contract can establish the selected source
   * basis.
   *
   * <p>The current v4 Step05 and v3 M10 state contracts tie their material payload to an analysis
   * run, but do not carry a {@link
   * org.sourceanalysis.app.analysis.inventory.PreparedSourceReference} or the effective exclusions.
   * A prepared selection cannot treat that run-level declaration as provenance of the actual
   * material. Reject it until a material contract can be reopened and projected to the same
   * complete prepared basis. Legacy configured selections retain their existing run-level admission
   * behavior.
   */
  private static SelectedSourceBasis requireMaterialProvenance(
      SelectedSourceBasis expectedBasis, Supplier<SelectedSourceBasis> actualLegacyMaterialBasis) {
    Objects.requireNonNull(expectedBasis, "expected source basis");
    Objects.requireNonNull(actualLegacyMaterialBasis, "actual legacy material basis supplier");
    if (expectedBasis.kind() == SelectedSourceBasis.Kind.PREPARED_V1) {
      throw new IllegalArgumentException("SOURCE_BASIS_MISMATCH");
    }
    SelectedSourceBasis actualBasis =
        Objects.requireNonNull(actualLegacyMaterialBasis.get(), "actual legacy material basis");
    SourceBasisGuard.requireMatch(expectedBasis, actualBasis);
    return actualBasis;
  }

  /**
   * Projects the source identity from the Step01 inventory actually referenced by a legacy
   * Step05/M10 material state. This reads only Step01 metadata and capture proof, never a source
   * blob, JDT session, or model configuration.
   */
  private static SelectedSourceBasis actualLegacyMaterialBasis(
      RepositoryRunConfiguration configuration,
      CanonicalAnalysisStepArtifactStore steps,
      VerifiedSourceInventoryReference inventoryPublication) {
    PersistedVerifiedSourceTextReader reader =
        new PersistedVerifiedSourceTextReader(
            steps, new LocalGitSourceRegistry(configuration.captureWorkspace()));
    VerifiedSourceInventoryIdentity identity = reader.reopenIdentity(inventoryPublication);
    return SelectedSourceBasisProjector.fromLegacy(
        identity.sourceRegistrationRef(), identity.inventoryScope());
  }

  static void validateReuseBatch(
      RunStoreHandle store,
      ModelJobsConfiguration modelJobs,
      LegacyFlowMaterialRunStateCodec.SavedState materials,
      AnalysisRunId modelBatchId,
      AnalysisRunId reuseFromModelBatchId) {
    if (reuseFromModelBatchId == null) {
      return;
    }
    if (reuseFromModelBatchId.equals(modelBatchId)
        || reuseFromModelBatchId.equals(materials.sourceRunId())) {
      throw failure("MODEL_REUSE_SOURCE_INVALID");
    }
    AnalysisRunReference source = RunStoreBootstrap.reopenAnalysisRun(store, reuseFromModelBatchId);
    if (source.lifecycleState() == AnalysisRunLifecycleState.QUEUED
        || source.lifecycleState() == AnalysisRunLifecycleState.RUNNING) {
      throw failure("MODEL_REUSE_SOURCE_NOT_STOPPED");
    }
    ObjectNode execution = readModelJobExecutionConfiguration(modelJobs, reuseFromModelBatchId);
    String schemaVersion = stateText(execution, "schemaVersion");
    if (!Set.of(
                MODEL_JOB_EXECUTION_CONFIGURATION_SCHEMA,
                PROCESS_MODEL_JOB_EXECUTION_CONFIGURATION_SCHEMA)
            .contains(schemaVersion)
        || !materials.sourceRunId().value().equals(stateText(execution, "sourceRunId"))
        || !materials
            .materialsCheckpoint()
            .equals(
                LegacyFlowMaterialRunStateCodec.loadCheckpoint(
                    stateObject(execution, "materialsCheckpoint")))) {
      throw failure("MODEL_REUSE_MATERIALS_MISMATCH");
    }
  }

  static void validateCodeReadingReuseBatch(
      RunStoreHandle store,
      ModelJobsConfiguration modelJobs,
      CodeReadingMaterialInput materials,
      AnalysisRunId modelBatchId,
      AnalysisRunId reuseFromModelBatchId) {
    if (reuseFromModelBatchId == null) {
      return;
    }
    if (reuseFromModelBatchId.equals(modelBatchId)
        || reuseFromModelBatchId.equals(materials.sourceRunId())) {
      throw failure("MODEL_REUSE_SOURCE_INVALID");
    }
    AnalysisRunReference source = RunStoreBootstrap.reopenAnalysisRun(store, reuseFromModelBatchId);
    if (source.lifecycleState() == AnalysisRunLifecycleState.QUEUED
        || source.lifecycleState() == AnalysisRunLifecycleState.RUNNING) {
      throw failure("MODEL_REUSE_SOURCE_NOT_STOPPED");
    }
    ObjectNode prior = readModelJobExecutionConfiguration(modelJobs, reuseFromModelBatchId);
    requireCodeReadingModelJobExecutionConfiguration(prior);
    if (!materials.sourceRunId().value().equals(stateText(prior, "sourceRunId"))
        || !materials
            .readingMaterialCheckpoint()
            .equals(
                SavedCodeReadingMaterialRunStateCodec.loadCheckpoint(
                    stateObject(prior, "readingMaterialCheckpoint")))) {
      throw failure("MODEL_REUSE_MATERIALS_MISMATCH");
    }
  }

  private static void writeCodeReadingModelJobExecutionConfiguration(
      RepositoryRunConfiguration configuration,
      ModelJobsConfiguration modelJobs,
      CodeReadingMaterialInput materials,
      AnalysisRunId modelBatchId,
      AnalysisRunId reuseFromModelBatchId,
      AnalysisRunId retryFailedFromModelBatchId,
      Set<String> selectedPacketIds) {
    writeCodeReadingModelJobExecutionConfiguration(
        configuration,
        modelJobs,
        materials,
        modelBatchId,
        reuseFromModelBatchId,
        retryFailedFromModelBatchId,
        selectedPacketIds.isEmpty() ? "ALL_CODE_READING_PACKETS" : "SELECTED_CODE_READING_PACKETS",
        configuration.maxMaterialsToStart(),
        selectedPacketIds);
  }

  private static void writeCodeReadingReuseOnlyModelJobExecutionConfiguration(
      RepositoryRunConfiguration configuration,
      ModelJobsConfiguration modelJobs,
      CodeReadingMaterialInput materials,
      AnalysisRunId modelBatchId,
      AnalysisRunId reuseFromModelBatchId) {
    writeCodeReadingModelJobExecutionConfiguration(
        configuration,
        modelJobs,
        materials,
        modelBatchId,
        reuseFromModelBatchId,
        null,
        "REUSE_ONLY",
        Integer.MAX_VALUE,
        Set.of());
  }

  private static void writeCodeReadingModelJobExecutionConfiguration(
      RepositoryRunConfiguration configuration,
      ModelJobsConfiguration modelJobs,
      CodeReadingMaterialInput materials,
      AnalysisRunId modelBatchId,
      AnalysisRunId reuseFromModelBatchId,
      AnalysisRunId retryFailedFromModelBatchId,
      String executionScopeMode,
      int maxMaterialsToStart,
      Set<String> selectedPacketIds) {
    ObjectNode record = JsonNodeFactory.instance.objectNode();
    record.put("schemaVersion", STEP05_MODEL_JOB_EXECUTION_CONFIGURATION_SCHEMA);
    record.put("modelBatchId", modelBatchId.value());
    record.put("sourceRunId", materials.sourceRunId().value());
    record.set(
        "readingMaterialCheckpoint",
        SavedCodeReadingMaterialRunStateCodec.checkpointJson(materials.readingMaterialCheckpoint()));
    record.put("materialBasisSha256", materials.materialBasisSha256());
    if (reuseFromModelBatchId == null) {
      record.putNull("reuseFromModelBatchId");
    } else {
      record.put("reuseFromModelBatchId", reuseFromModelBatchId.value());
    }
    if (retryFailedFromModelBatchId == null) {
      record.putNull("retryFailedFromModelBatchId");
    } else {
      record.put("retryFailedFromModelBatchId", retryFailedFromModelBatchId.value());
    }
    ObjectNode scope = record.putObject("executionScope");
    scope.put("mode", executionScopeMode);
    scope.put("maxMaterialsToStart", maxMaterialsToStart);
    ArrayNode packetIds = scope.putArray("packetIds");
    selectedPacketIds.stream().sorted().forEach(packetIds::add);
    record.put("modelJobsSha256", modelJobs.canonicalSha256());
    record.set("modelJobs", modelJobs.normalizedNonSecretDocument());
    record.set(
        "activityReading", activityReadingProfileJson(configuration.activityReadingProfile()));
    Path destination =
        modelJobs
            .journalDirectory()
            .resolve(
                "model-job-execution-"
                    + sha256(modelBatchId.value().getBytes(StandardCharsets.UTF_8))
                    + ".json");
    writeIdempotentlyAtomically(
        destination,
        configuration.canonicalJson().encodeCanonical(record).copyToByteArray(),
        "MODEL_EXECUTION_CONFIGURATION_DESTINATION_INVALID",
        "MODEL_EXECUTION_CONFIGURATION_CONFLICT",
        "MODEL_EXECUTION_CONFIGURATION_WRITE_FAILED");
  }

  private static final String BOUNDED_PROCESS_READING_CONTRACT = "global-assessment-with-candidate-material";

  private static boolean usesBoundedCodeReadingProcess(ModelJobsConfiguration jobs, AnalysisRunId batch,
      AnalysisRunId reuseFrom, boolean freshStep05, ProcessDiscoveryProfile profile) {
    Path saved = jobs.journalDirectory().resolve("model-job-execution-"
        + sha256(batch.value().getBytes(StandardCharsets.UTF_8)) + ".json");
    if (Files.exists(saved, LinkOption.NOFOLLOW_LINKS) || reuseFrom != null) {
      ObjectNode prior = readModelJobExecutionConfiguration(jobs,
          Files.exists(saved, LinkOption.NOFOLLOW_LINKS) ? batch : reuseFrom);
      requireCodeReadingModelJobExecutionConfiguration(prior);
      boolean bounded = BOUNDED_PROCESS_READING_CONTRACT.equals(prior.path("processReadingContract").asText());
      if (bounded && !processReadingProfileJson(profile).equals(prior.path("processReadingProfile"))) {
        throw failure("PROCESS_READING_PROFILE_MISMATCH");
      }
      return bounded;
    }
    return freshStep05;
  }

  static void writeCodeReadingProcessModelJobExecutionConfiguration(
      RepositoryRunConfiguration configuration,
      ModelJobsConfiguration modelJobs,
      CodeReadingMaterialInput materials,
      ProcessDiscoveryRequest readingRequest,
      AnalysisRunId modelBatchId,
      AnalysisRunId reuseFromModelBatchId) {
    writeCodeReadingProcessModelJobExecutionConfiguration(configuration, modelJobs, materials, readingRequest,
        modelBatchId, reuseFromModelBatchId, false);
  }

  private static void writeCodeReadingProcessModelJobExecutionConfiguration(
      RepositoryRunConfiguration configuration, ModelJobsConfiguration modelJobs, CodeReadingMaterialInput materials,
      ProcessDiscoveryRequest readingRequest, AnalysisRunId modelBatchId, AnalysisRunId reuseFromModelBatchId,
      boolean bounded) {
    if (!readingRequest.usesCodeReadingMaterials()
        || !modelBatchId.equals(readingRequest.outputRunId())
        || !materials
            .readingMaterialCheckpoint()
            .equals(readingRequest.codeReadingMaterialCheckpoint())
        || readingRequest.sourceInventoryReference() == null
        || readingRequest.sourceTextReader() == null) {
      throw failure("MODEL_EXECUTION_CONFIGURATION_READING_INPUT_INVALID");
    }
    ObjectNode record = JsonNodeFactory.instance.objectNode();
    record.put("schemaVersion", STEP05_MODEL_JOB_EXECUTION_CONFIGURATION_SCHEMA);
    record.put("modelBatchId", modelBatchId.value());
    record.put("sourceRunId", materials.sourceRunId().value());
    record.set(
        "readingMaterialCheckpoint",
        SavedCodeReadingMaterialRunStateCodec.checkpointJson(materials.readingMaterialCheckpoint()));
    record.put("materialBasisSha256", materials.materialBasisSha256());
    record.set(
        "activityCheckpoint",
        LegacyFlowMaterialRunStateCodec.checkpointJson(readingRequest.activities().checkpoint()));
    if (reuseFromModelBatchId == null) {
      record.putNull("reuseFromModelBatchId");
    } else {
      record.put("reuseFromModelBatchId", reuseFromModelBatchId.value());
    }
    ObjectNode scope = record.putObject("executionScope");
    scope.put("mode", "BUSINESS_PROCESSES");
    scope.putArray("packetIds");
    scope.put("maxMaterialsToStart", Integer.MAX_VALUE);
    record.set(
        "sourceInventoryReference",
        sourceInventoryReferenceJson(readingRequest.sourceInventoryReference()));
    record.putNull("savedCatalogInput");
    if (readingRequest.focusQuestion() == null) {
      record.putNull("focusQuestion");
    } else {
      record.put("focusQuestion", readingRequest.focusQuestion());
    }
    record.put("modelJobsSha256", modelJobs.canonicalSha256());
    record.set("modelJobs", modelJobs.normalizedNonSecretDocument());
    record.set(
        "activityReading", activityReadingProfileJson(configuration.activityReadingProfile()));
    if (bounded) {
      record.put("processReadingContract", BOUNDED_PROCESS_READING_CONTRACT);
      record.set("processReadingProfile", processReadingProfileJson(readingRequest.profile()));
    }
    Path destination =
        modelJobs
            .journalDirectory()
            .resolve(
                "model-job-execution-"
                    + sha256(modelBatchId.value().getBytes(StandardCharsets.UTF_8))
                    + ".json");
    writeIdempotentlyAtomically(
        destination,
        configuration.canonicalJson().encodeCanonical(record).copyToByteArray(),
        "MODEL_EXECUTION_CONFIGURATION_DESTINATION_INVALID",
        "MODEL_EXECUTION_CONFIGURATION_CONFLICT",
        "MODEL_EXECUTION_CONFIGURATION_WRITE_FAILED");
  }

  private static ObjectNode activityReadingProfileJson(ActivityReadingProfile profile) {
    if (profile == null) {
      throw failure("CONFIGURATION_INVALID");
    }
    ObjectNode value = JsonNodeFactory.instance.objectNode();
    value.put("maxModelInputBytes", profile.maxModelInputBytes());
    value.put("maxModelOutputBytes", profile.maxModelOutputBytes());
    value.put("maxNavigationPages", profile.maxNavigationPages());
    value.put("maxReadingRounds", profile.maxReadingRounds());
    value.put("maxSlicesPerPacket", profile.maxSlicesPerPacket());
    return value;
  }

  private static void requireCodeReadingModelJobExecutionConfiguration(ObjectNode execution) {
    String schemaVersion = stateText(execution, "schemaVersion");
    boolean current = STEP05_MODEL_JOB_EXECUTION_CONFIGURATION_SCHEMA.equals(schemaVersion);
    if (!current
        && !HISTORICAL_STEP05_MODEL_JOB_EXECUTION_CONFIGURATION_SCHEMA.equals(schemaVersion)) {
      throw failure("MATERIALS_STATE_INVALID");
    }
    ObjectNode scope = stateObject(execution, "executionScope");
    requireStateFields(scope, Set.of("maxMaterialsToStart", "mode", "packetIds"));
    int maxMaterialsToStart = statePositiveInt(scope, "maxMaterialsToStart");
    if (!(scope.path("packetIds") instanceof ArrayNode)) {
      throw failure("MATERIALS_STATE_INVALID");
    }
    String mode = stateText(scope, "mode");
    Set<String> expectedFields;
    if ("BUSINESS_PROCESSES".equals(mode)) {
      expectedFields =
          Set.of(
              "activityCheckpoint",
              "executionScope",
              "focusQuestion",
              "materialBasisSha256",
              "modelBatchId",
              "modelJobs",
              "modelJobsSha256",
              "readingMaterialCheckpoint",
              "reuseFromModelBatchId",
              "savedCatalogInput",
              "schemaVersion",
              "sourceInventoryReference",
              "sourceRunId");
    } else if (Set.of("ALL_CODE_READING_PACKETS", "SELECTED_CODE_READING_PACKETS").contains(mode)
        || (current && "REUSE_ONLY".equals(mode))) {
      expectedFields =
          Set.of(
              "executionScope",
              "materialBasisSha256",
              "modelBatchId",
              "modelJobs",
              "modelJobsSha256",
              "readingMaterialCheckpoint",
              "retryFailedFromModelBatchId",
              "reuseFromModelBatchId",
              "schemaVersion",
              "sourceRunId");
      if ("REUSE_ONLY".equals(mode)
          && (maxMaterialsToStart != Integer.MAX_VALUE || !scope.path("packetIds").isEmpty())) {
        throw failure("MATERIALS_STATE_INVALID");
      }
    } else {
      throw failure("MATERIALS_STATE_INVALID");
    }
    java.util.HashSet<String> versionedFields = new java.util.HashSet<>(expectedFields);
    if (current) {
      versionedFields.add("activityReading");
      requirePersistedActivityReadingProfile(stateObject(execution, "activityReading"));
    }
    if (execution.has("processReadingContract")) {
      if (!current || !"BUSINESS_PROCESSES".equals(mode)
          || !BOUNDED_PROCESS_READING_CONTRACT.equals(stateText(execution, "processReadingContract"))) {
        throw failure("MATERIALS_STATE_INVALID");
      }
      var profile = stateObject(execution, "processReadingProfile");
      var fields = Set.of("maxCardsPerCatalogShard", "maxActivitiesPerCandidate", "maxRequestedSourceRefs",
          "maxRequestedSourceChars", "maxModelInputBytes", "maxModelOutputBytes", "maxProcessesPerCandidate",
          "maxValuesPerField", "maxTextCharsPerValue");
      requireStateFields(profile, fields);
      fields.forEach(field -> statePositiveInt(profile, field));
      versionedFields.addAll(Set.of("processReadingContract", "processReadingProfile"));
    }
    requireStateFields(execution, versionedFields);
  }

  private static ObjectNode processReadingProfileJson(ProcessDiscoveryProfile profile) {
    return JsonNodeFactory.instance.objectNode().put("maxCardsPerCatalogShard", profile.maxCardsPerCatalogShard())
        .put("maxActivitiesPerCandidate", profile.maxActivitiesPerCandidate())
        .put("maxRequestedSourceRefs", profile.maxRequestedSourceRefs())
        .put("maxRequestedSourceChars", profile.maxRequestedSourceChars())
        .put("maxModelInputBytes", profile.maxModelInputBytes()).put("maxModelOutputBytes", profile.maxModelOutputBytes())
        .put("maxProcessesPerCandidate", profile.maxProcessesPerCandidate())
        .put("maxValuesPerField", profile.maxValuesPerField()).put("maxTextCharsPerValue", profile.maxTextCharsPerValue());
  }

  private static ActivityReadingProfile requirePersistedActivityReadingProfile(ObjectNode value) {
    requireStateFields(
        value,
        Set.of(
            "maxModelInputBytes",
            "maxModelOutputBytes",
            "maxNavigationPages",
            "maxReadingRounds",
            "maxSlicesPerPacket"));
    return new ActivityReadingProfile(
        statePositiveInt(value, "maxModelInputBytes"),
        statePositiveInt(value, "maxModelOutputBytes"),
        statePositiveInt(value, "maxNavigationPages"),
        statePositiveInt(value, "maxReadingRounds"),
        statePositiveInt(value, "maxSlicesPerPacket"));
  }

  private static int statePositiveInt(ObjectNode parent, String field) {
    JsonNode value = parent.get(field);
    if (value == null
        || !value.canConvertToInt()
        || !value.isIntegralNumber()
        || value.intValue() < 1) {
      throw failure("MATERIALS_STATE_INVALID");
    }
    return value.intValue();
  }

  static BusinessMaterialBuildResult exactSample(
      BusinessMaterialBuildResult materials, String materialId) {
    BusinessMaterial selected =
        materials.materialSet().materials().stream()
            .filter(material -> materialId.equals(material.materialId()))
            .findFirst()
            .orElseThrow(() -> failure("MATERIAL_ID_NOT_FOUND"));
    List<BusinessMaterialEntryCoverage> coverage =
        materials.materialSet().entryCoverage().stream()
            .filter(entry -> materialId.equals(entry.materialId()))
            .toList();
    if (coverage.isEmpty()
        || !coverage.stream()
            .map(BusinessMaterialEntryCoverage::entryId)
            .collect(java.util.stream.Collectors.toSet())
            .equals(Set.copyOf(selected.entryIds()))) {
      throw failure("MATERIAL_ENTRY_COVERAGE_INVALID");
    }
    return new BusinessMaterialBuildResult(
        new BusinessMaterialSet(
            materials.materialSet().materialSetId(), List.of(selected), coverage),
        materials.checkpoint());
  }

  static Path writeSampleResult(
      Path outputDirectory,
      AnalysisRunId modelBatchId,
      String materialId,
      ActivityExplanationResult result) {
    requireExistingDirectory(outputDirectory, "SAMPLE_OUTPUT_DIRECTORY_INVALID");
    Path batchDirectory =
        checkedOutputDirectory(
            outputDirectory, sha256(modelBatchId.value().getBytes(StandardCharsets.UTF_8)));
    JsonNode value = JSON.valueToTree(result);
    Path destination =
        batchDirectory.resolve(
            sha256(materialId.getBytes(StandardCharsets.UTF_8)) + "-activity.json");
    writeNewAtomically(
        destination,
        new CanonicalJsonCodec().encodeCanonical(value).copyToByteArray(),
        "SAMPLE_OUTPUT_DESTINATION_INVALID",
        "SAMPLE_OUTPUT_WRITE_FAILED");
    return destination;
  }

  static Path checkedOutputDirectory(Path parent, String name) {
    Path child = parent.resolve(name);
    try {
      if (Files.exists(child, LinkOption.NOFOLLOW_LINKS)) {
        if (Files.isSymbolicLink(child) || !Files.isDirectory(child, LinkOption.NOFOLLOW_LINKS)) {
          throw failure("SAMPLE_OUTPUT_DIRECTORY_INVALID");
        }
      } else {
        Files.createDirectory(child);
      }
      return child.toRealPath();
    } catch (IOException | SecurityException invalid) {
      throw failure("SAMPLE_OUTPUT_DIRECTORY_INVALID", invalid);
    }
  }

  static Path businessProcessesPath(RepositoryRunConfiguration configuration, AnalysisRunId runId) {
    Path document =
        configuration
            .runStore()
            .resolve("runs")
            .resolve(runId.value().replace(":", "--"))
            .resolve("steps")
            .resolve(AnalysisStepKey.REPOSITORY_KNOWLEDGE.directoryName())
            .resolve("modules")
            .resolve("01-business-process-publisher")
            .resolve("business-processes.md");
    try {
      if (!Files.isRegularFile(document, LinkOption.NOFOLLOW_LINKS)
          || Files.isSymbolicLink(document)) {
        throw failure("BUSINESS_PROCESSES_LOCATION_INVALID");
      }
      return document;
    } catch (SecurityException failure) {
      throw failure("BUSINESS_PROCESSES_LOCATION_INVALID", failure);
    }
  }

  static void markFailed(RunStoreHandle store, AnalysisRunId runId, RuntimeException failure) {
    try {
      RunStoreBootstrap.transitionAnalysisRun(
          store, runId, AnalysisRunLifecycleState.RUNNING, AnalysisRunLifecycleState.FAILED);
    } catch (RuntimeException transitionFailure) {
      failure.addSuppressed(transitionFailure);
    }
  }

  static void writeModelJobExecutionConfiguration(
      RepositoryRunConfiguration configuration,
      ModelJobsConfiguration modelJobs,
      LegacyFlowMaterialRunStateCodec.SavedState materials,
      AnalysisRunId modelBatchId,
      AnalysisRunId reuseFromModelBatchId,
      String scopeMode,
      List<String> materialIds,
      int maxMaterialsToStart) {
    ObjectNode record = JsonNodeFactory.instance.objectNode();
    record.put("schemaVersion", MODEL_JOB_EXECUTION_CONFIGURATION_SCHEMA);
    record.put("modelBatchId", modelBatchId.value());
    record.put("sourceRunId", materials.sourceRunId().value());
    record.set(
        "materialsCheckpoint",
        LegacyFlowMaterialRunStateCodec.checkpointJson(materials.materialsCheckpoint()));
    if (reuseFromModelBatchId == null) {
      record.putNull("reuseFromModelBatchId");
    } else {
      record.put("reuseFromModelBatchId", reuseFromModelBatchId.value());
    }
    ObjectNode scope = record.putObject("executionScope");
    scope.put("mode", scopeMode);
    ArrayNode selected = scope.putArray("materialIds");
    materialIds.stream().sorted().forEach(selected::add);
    scope.put("maxMaterialsToStart", maxMaterialsToStart);
    record.put("modelJobsSha256", modelJobs.canonicalSha256());
    record.set("modelJobs", modelJobs.normalizedNonSecretDocument());
    Path destination =
        modelJobs
            .journalDirectory()
            .resolve(
                "model-job-execution-"
                    + sha256(modelBatchId.value().getBytes(StandardCharsets.UTF_8))
                    + ".json");
    writeIdempotentlyAtomically(
        destination,
        configuration.canonicalJson().encodeCanonical(record).copyToByteArray(),
        "MODEL_EXECUTION_CONFIGURATION_DESTINATION_INVALID",
        "MODEL_EXECUTION_CONFIGURATION_CONFLICT",
        "MODEL_EXECUTION_CONFIGURATION_WRITE_FAILED");
  }

  static void writeProcessModelJobExecutionConfiguration(
      RepositoryRunConfiguration configuration,
      ModelJobsConfiguration modelJobs,
      LegacyFlowMaterialRunStateCodec.SavedState materials,
      org.sourceanalysis.app.artifact.ModulePublicationReference activityCheckpoint,
      AnalysisRunId modelBatchId,
      AnalysisRunId reuseFromModelBatchId) {
    ObjectNode record = JsonNodeFactory.instance.objectNode();
    record.put("schemaVersion", MODEL_JOB_EXECUTION_CONFIGURATION_SCHEMA);
    record.put("modelBatchId", modelBatchId.value());
    record.put("sourceRunId", materials.sourceRunId().value());
    record.set(
        "materialsCheckpoint",
        LegacyFlowMaterialRunStateCodec.checkpointJson(materials.materialsCheckpoint()));
    record.set("activityCheckpoint", LegacyFlowMaterialRunStateCodec.checkpointJson(activityCheckpoint));
    if (reuseFromModelBatchId == null) {
      record.putNull("reuseFromModelBatchId");
    } else {
      record.put("reuseFromModelBatchId", reuseFromModelBatchId.value());
    }
    ObjectNode scope = record.putObject("executionScope");
    scope.put("mode", "BUSINESS_PROCESSES");
    scope.putArray("materialIds");
    scope.put("maxMaterialsToStart", Integer.MAX_VALUE);
    record.put("modelJobsSha256", modelJobs.canonicalSha256());
    record.set("modelJobs", modelJobs.normalizedNonSecretDocument());
    Path destination =
        modelJobs
            .journalDirectory()
            .resolve(
                "model-job-execution-"
                    + sha256(modelBatchId.value().getBytes(StandardCharsets.UTF_8))
                    + ".json");
    writeIdempotentlyAtomically(
        destination,
        configuration.canonicalJson().encodeCanonical(record).copyToByteArray(),
        "MODEL_EXECUTION_CONFIGURATION_DESTINATION_INVALID",
        "MODEL_EXECUTION_CONFIGURATION_CONFLICT",
        "MODEL_EXECUTION_CONFIGURATION_WRITE_FAILED");
  }

  /**
   * Persists the complete, immutable process-reading inputs for the v3 process execution path.
   *
   * <p>The reader itself is deliberately not serialized: its complete verified-inventory
   * publication is the reproducible address, while the caller reopens the reader from that address.
   */
  static void writeProcessModelJobExecutionConfiguration(
      RepositoryRunConfiguration configuration,
      ModelJobsConfiguration modelJobs,
      LegacyFlowMaterialRunStateCodec.SavedState materials,
      org.sourceanalysis.app.artifact.ModulePublicationReference activityCheckpoint,
      AnalysisRunId modelBatchId,
      AnalysisRunId reuseFromModelBatchId,
      ProcessDiscoveryRequest readingRequest) {
    Objects.requireNonNull(configuration, "repository configuration");
    Objects.requireNonNull(modelJobs, "model jobs configuration");
    Objects.requireNonNull(materials, "saved material state");
    Objects.requireNonNull(activityCheckpoint, "activity checkpoint");
    Objects.requireNonNull(modelBatchId, "model batch ID");
    Objects.requireNonNull(readingRequest, "process reading request");
    if (!modelBatchId.equals(readingRequest.outputRunId())
        || !activityCheckpoint.equals(readingRequest.activities().checkpoint())
        || !materials.materialsCheckpoint().equals(readingRequest.materials().checkpoint())
        || readingRequest.sourceInventoryReference() == null
        || readingRequest.sourceTextReader() == null) {
      throw failure("MODEL_EXECUTION_CONFIGURATION_READING_INPUT_INVALID");
    }

    ObjectNode record = JsonNodeFactory.instance.objectNode();
    record.put("schemaVersion", PROCESS_MODEL_JOB_EXECUTION_CONFIGURATION_SCHEMA);
    record.put("modelBatchId", modelBatchId.value());
    record.put("sourceRunId", materials.sourceRunId().value());
    record.set(
        "materialsCheckpoint",
        LegacyFlowMaterialRunStateCodec.checkpointJson(materials.materialsCheckpoint()));
    record.set("activityCheckpoint", LegacyFlowMaterialRunStateCodec.checkpointJson(activityCheckpoint));
    if (reuseFromModelBatchId == null) {
      record.putNull("reuseFromModelBatchId");
    } else {
      record.put("reuseFromModelBatchId", reuseFromModelBatchId.value());
    }
    ObjectNode scope = record.putObject("executionScope");
    scope.put("mode", "BUSINESS_PROCESSES");
    scope.putArray("materialIds");
    scope.put("maxMaterialsToStart", Integer.MAX_VALUE);
    record.set(
        "sourceInventoryReference",
        sourceInventoryReferenceJson(readingRequest.sourceInventoryReference()));
    if (readingRequest.savedCatalogInput() == null) {
      record.putNull("savedCatalogInput");
    } else {
      record.set(
          "savedCatalogInput",
          savedCatalogInputLineage(
              configuration.canonicalJson(), readingRequest.savedCatalogInput()));
    }
    if (readingRequest.focusQuestion() == null) {
      record.putNull("focusQuestion");
    } else {
      record.put("focusQuestion", readingRequest.focusQuestion());
    }
    record.put("modelJobsSha256", modelJobs.canonicalSha256());
    record.set("modelJobs", modelJobs.normalizedNonSecretDocument());
    Path destination =
        modelJobs
            .journalDirectory()
            .resolve(
                "model-job-execution-"
                    + sha256(modelBatchId.value().getBytes(StandardCharsets.UTF_8))
                    + ".json");
    writeIdempotentlyAtomically(
        destination,
        configuration.canonicalJson().encodeCanonical(record).copyToByteArray(),
        "MODEL_EXECUTION_CONFIGURATION_DESTINATION_INVALID",
        "MODEL_EXECUTION_CONFIGURATION_CONFLICT",
        "MODEL_EXECUTION_CONFIGURATION_WRITE_FAILED");
  }

  private static ObjectNode sourceInventoryReferenceJson(
      VerifiedSourceInventoryReference sourceInventoryReference) {
    org.sourceanalysis.app.artifact.AnalysisStepPublicationReference publication =
        sourceInventoryReference.publication();
    ObjectNode value = JsonNodeFactory.instance.objectNode();
    ObjectNode publicationValue = value.putObject("publication");
    ObjectNode address = publicationValue.putObject("address");
    address.put("runId", publication.address().runId().value());
    address.put("analysisStepKey", publication.address().analysisStepKey().name());
    publicationValue.put(
        "analysisStepArtifactRoot", publication.analysisStepArtifactRoot().value());
    publicationValue.put("analysisStepReceiptId", publication.analysisStepReceiptId().value());
    publicationValue.put(
        "analysisStepReceiptSha256", publication.analysisStepReceiptSha256().value());
    return value;
  }

  private static ObjectNode savedCatalogInputLineage(
      CanonicalJsonCodec canonicalJson, ImmutableBytes savedCatalogInput) {
    JsonNode parsed;
    try {
      parsed = canonicalJson.parseCanonical(savedCatalogInput);
    } catch (IllegalArgumentException invalid) {
      throw failure("MODEL_EXECUTION_CONFIGURATION_READING_INPUT_INVALID", invalid);
    }
    if (!(parsed instanceof ObjectNode pair)
        || !"model-job-reviewed-result-v2".equals(catalogPairText(pair, "schemaVersion"))
        || !"COMPLETED".equals(catalogPairText(pair, "status"))) {
      throw failure("MODEL_EXECUTION_CONFIGURATION_READING_INPUT_INVALID");
    }
    String runId = catalogPairText(pair, "runId");
    String phase = catalogPairText(pair, "phase");
    String jobKey = catalogPairText(pair, "jobKey");
    String fingerprint = catalogPairText(pair, "inputFingerprint");
    if (!(pair.path("draft") instanceof ObjectNode)
        || !(pair.path("review") instanceof ObjectNode)) {
      throw failure("MODEL_EXECUTION_CONFIGURATION_READING_INPUT_INVALID");
    }
    ObjectNode lineage = JsonNodeFactory.instance.objectNode();
    lineage.put("runId", runId);
    lineage.put("phase", phase);
    lineage.put("jobKey", jobKey);
    lineage.put("inputFingerprint", fingerprint);
    byte[] bytes = savedCatalogInput.copyToByteArray();
    lineage.put("bytesSha256", sha256(bytes));
    lineage.put("bytesSize", bytes.length);
    return lineage;
  }

  private static String catalogPairText(ObjectNode pair, String field) {
    JsonNode value = pair.get(field);
    if (value == null || !value.isTextual() || value.textValue().isBlank()) {
      throw failure("MODEL_EXECUTION_CONFIGURATION_READING_INPUT_INVALID");
    }
    return value.textValue();
  }

  static ObjectNode readModelJobExecutionConfiguration(
      ModelJobsConfiguration modelJobs, AnalysisRunId modelBatchId) {
    Path source =
        modelJobs
            .journalDirectory()
            .resolve(
                "model-job-execution-"
                    + sha256(modelBatchId.value().getBytes(StandardCharsets.UTF_8))
                    + ".json");
    return readState(source, new CanonicalJsonCodec());
  }

  static void requireFreshStateDestination(Path stateFile) {
    try {
      Path parent = stateFile.getParent();
      if (parent == null
          || Files.isSymbolicLink(stateFile)
          || Files.exists(stateFile, LinkOption.NOFOLLOW_LINKS)
          || Files.isSymbolicLink(parent)
          || !Files.isDirectory(parent, LinkOption.NOFOLLOW_LINKS)) {
        throw failure("STATE_DESTINATION_INVALID");
      }
    } catch (SecurityException failure) {
      throw failure("STATE_DESTINATION_INVALID", failure);
    }
  }

  static void requireExistingDirectory(Path directory, String code) {
    try {
      if (directory == null
          || Files.isSymbolicLink(directory)
          || !Files.isDirectory(directory, LinkOption.NOFOLLOW_LINKS)) {
        throw failure(code);
      }
    } catch (SecurityException failure) {
      throw failure(code, failure);
    }
  }

  static void writeNewAtomically(
      Path destination, byte[] bytes, String destinationInvalidCode, String writeFailedCode) {
    Path temporary = null;
    try {
      Path parent = destination.getParent();
      if (parent == null || Files.exists(destination, LinkOption.NOFOLLOW_LINKS)) {
        throw failure(destinationInvalidCode);
      }
      temporary = Files.createTempFile(parent, ".repository-run-", ".tmp");
      Files.write(temporary, bytes);
      try {
        Files.move(temporary, destination, StandardCopyOption.ATOMIC_MOVE);
      } catch (AtomicMoveNotSupportedException unavailable) {
        Files.move(temporary, destination);
      }
    } catch (IOException failure) {
      throw failure(writeFailedCode, failure);
    } finally {
      if (temporary != null) {
        try {
          Files.deleteIfExists(temporary);
        } catch (IOException ignored) {
          // The destination is authoritative. A failed cleanup is a local diagnostic only.
        }
      }
    }
  }

  static void writeIdempotentlyAtomically(
      Path destination,
      byte[] bytes,
      String destinationInvalidCode,
      String conflictCode,
      String writeFailedCode) {
    Path temporary = null;
    try {
      Path parent = destination.getParent();
      if (parent == null
          || Files.isSymbolicLink(parent)
          || !Files.isDirectory(parent, LinkOption.NOFOLLOW_LINKS)
          || Files.isSymbolicLink(destination)) {
        throw failure(destinationInvalidCode);
      }
      if (Files.exists(destination, LinkOption.NOFOLLOW_LINKS)) {
        requireIdenticalExisting(destination, bytes, conflictCode);
        return;
      }
      temporary = Files.createTempFile(parent, ".repository-run-", ".tmp");
      Files.write(temporary, bytes);
      try {
        // createLink never replaces an existing destination. Moving with ATOMIC_MOVE leaves
        // replacement semantics implementation-defined when a concurrent writer wins.
        Files.createLink(destination, temporary);
      } catch (FileAlreadyExistsException raced) {
        requireIdenticalExisting(destination, bytes, conflictCode);
      } catch (UnsupportedOperationException unavailable) {
        throw failure(writeFailedCode, unavailable);
      }
    } catch (IOException failure) {
      throw failure(writeFailedCode, failure);
    } finally {
      if (temporary != null) {
        try {
          Files.deleteIfExists(temporary);
        } catch (IOException ignored) {
          // A completed destination or rejected collision remains authoritative.
        }
      }
    }
  }

  static void requireIdenticalExisting(Path destination, byte[] expected, String conflictCode)
      throws IOException {
    if (!Files.isRegularFile(destination, LinkOption.NOFOLLOW_LINKS)
        || Files.isSymbolicLink(destination)
        || !Arrays.equals(expected, Files.readAllBytes(destination))) {
      throw failure(conflictCode);
    }
  }

  static String code(Throwable failure) {
    if (failure instanceof LauncherException launcher) {
      return launcher.code();
    }
    return "EXECUTION_FAILED";
  }

  static LauncherException failure(String code) {
    return new LauncherException(code, null);
  }

  static LauncherException failure(String code, Throwable cause) {
    return new LauncherException(code, cause);
  }

  private record Arguments(
      Path config,
      String mode,
      String materialId,
      String packetId,
      Path outputState,
      AnalysisRunId activityModelBatchId,
      AnalysisRunId reuseFromModelBatchId,
      AnalysisRunId retryFailedFromModelBatchId,
      boolean reuseOnly,
      AnalysisRunId catalogFromModelBatchId,
      String focusQuestion,
      AnalysisRunId runId,
      ArtifactId sourceRegistrationId,
      BusinessOutputArtifactKey businessOutputArtifactKey,
      Integer maxBytes,
      String artifactFormat,
      Path artifactOutput,
      AnalysisRunId materialRunId,
      Path technicalConfiguration,
      Path activityReviewResume,
      Path activityContinuation,
      boolean processPreflight) {

    private static Arguments parse(String[] arguments) {
      if (arguments.length < 4
          || !"--config".equals(arguments[0])
          || !"--mode".equals(arguments[2])) {
        throw failure("ARGUMENTS_INVALID");
      }
      Path config = argumentPath(arguments[1]);
      String mode = arguments[3];
      String materialId = null;
      AnalysisRunId materialRunId = null;
      Path technicalConfiguration = null;
      Path activityReviewResume = null;
      Path activityContinuation = null;
      boolean processPreflight = false;
      String packetId = null;
      Path outputState = null;
      AnalysisRunId activityModelBatchId = null;
      AnalysisRunId reuseFromModelBatchId = null;
      AnalysisRunId retryFailedFromModelBatchId = null;
      boolean reuseOnly = false;
      AnalysisRunId catalogFromModelBatchId = null;
      String focusQuestion = null;
      AnalysisRunId runId = null;
      ArtifactId sourceRegistrationId = null;
      BusinessOutputArtifactKey businessOutputArtifactKey = null;
      Integer maxBytes = null;
      String artifactFormat = null;
      Path artifactOutput = null;
      for (int index = 4; index < arguments.length; ) {
        String option = arguments[index];
        if ("--reuse-only".equals(option)) {
          if (reuseOnly) {
            throw failure("ARGUMENTS_INVALID");
          }
          reuseOnly = true;
          index++;
          continue;
        }
        if ("--process-preflight".equals(option)) {
          if (processPreflight) throw failure("ARGUMENTS_INVALID");
          processPreflight = true;
          index++;
          continue;
        }
        if (index + 1 >= arguments.length || arguments[index + 1].startsWith("--")) {
          throw failure("ARGUMENTS_INVALID");
        }
        String value = arguments[index + 1];
        if (value.isBlank()) {
          throw failure("ARGUMENTS_INVALID");
        }
        switch (option) {
          case "--material-id" -> materialId = value;
          case "--material-run" -> materialRunId = argumentRunId(value);
          case "--technical-config" -> technicalConfiguration = argumentPath(value);
          case "--activity-review-resume" -> {
            if (activityReviewResume != null) throw failure("ARGUMENTS_INVALID");
            activityReviewResume = argumentPath(value);
          }
          case "--activity-continuation" -> {
            if (activityContinuation != null) throw failure("ARGUMENTS_INVALID");
            activityContinuation = argumentPath(value);
          }
          case "--packet-id" -> packetId = value;
          case "--output-state" -> outputState = argumentPath(value);
          case "--activity-model-batch" -> activityModelBatchId = argumentRunId(value);
          case "--reuse-from-model-batch" -> reuseFromModelBatchId = argumentRunId(value);
          case "--retry-failed-from-model-batch" ->
              retryFailedFromModelBatchId = argumentRunId(value);
          case "--catalog-from-model-batch" -> catalogFromModelBatchId = argumentRunId(value);
          case "--focus-question" -> focusQuestion = value;
          case "--run" -> runId = argumentRunId(value);
          case "--source-registration" -> {
            try {
              sourceRegistrationId = ArtifactId.parse(value);
            } catch (IllegalArgumentException invalid) {
              throw failure("ARGUMENTS_INVALID", invalid);
            }
            if (!sourceRegistrationId.value().startsWith("source-registration:")) {
              throw failure("ARGUMENTS_INVALID");
            }
          }
          case "--key" -> {
            try {
              businessOutputArtifactKey = BusinessOutputArtifactKey.valueOf(value);
            } catch (IllegalArgumentException invalid) {
              throw failure("ARGUMENTS_INVALID", invalid);
            }
          }
          case "--max-bytes" -> {
            try {
              maxBytes = Integer.valueOf(value);
            } catch (NumberFormatException invalid) {
              throw failure("ARGUMENTS_INVALID", invalid);
            }
            if (maxBytes <= 0) {
              throw failure("ARGUMENTS_INVALID");
            }
          }
          case "--format" -> artifactFormat = value;
          case "--output" -> artifactOutput = argumentPath(value);
          default -> throw failure("ARGUMENTS_INVALID");
        }
        index += 2;
      }
      Arguments parsed =
          new Arguments(
              config,
              mode,
              materialId,
              packetId,
              outputState,
              activityModelBatchId,
              reuseFromModelBatchId,
              retryFailedFromModelBatchId,
              reuseOnly,
              catalogFromModelBatchId,
              focusQuestion,
              runId,
              sourceRegistrationId,
              businessOutputArtifactKey,
              maxBytes,
              artifactFormat,
              artifactOutput, materialRunId, technicalConfiguration, activityReviewResume, activityContinuation,
              processPreflight);
      if ((materialRunId == null) != (technicalConfiguration == null)
          || materialRunId != null && (!Set.of(MODE_ACTIVITIES, MODE_BUSINESS_PROCESSES).contains(mode)
              || materialId != null || reuseOnly)) throw failure("ARGUMENTS_INVALID");
      validateMode(parsed, arguments.length);
      return parsed;
    }

    private static void validateMode(Arguments arguments, int argumentCount) {
      if (arguments.processPreflight() && (!MODE_BUSINESS_PROCESSES.equals(arguments.mode())
          || arguments.materialRunId() == null || arguments.activityModelBatchId() == null
          || arguments.runId() != null || arguments.reuseFromModelBatchId() != null
          || arguments.catalogFromModelBatchId() != null)) throw failure("ARGUMENTS_INVALID");
      if (arguments.activityContinuation() != null && (!MODE_ACTIVITIES.equals(arguments.mode())
          || arguments.materialRunId() == null || arguments.runId() != null
          || arguments.packetId() != null || arguments.reuseFromModelBatchId() != null
          || arguments.retryFailedFromModelBatchId() != null || arguments.activityReviewResume() != null
          || arguments.reuseOnly())) throw failure("ARGUMENTS_INVALID");
      if (arguments.activityReviewResume() != null && (!MODE_ACTIVITIES.equals(arguments.mode())
          || arguments.materialRunId() == null || arguments.runId() != null
          || arguments.packetId() != null || arguments.reuseFromModelBatchId() != null
          || arguments.retryFailedFromModelBatchId() != null || arguments.reuseOnly())) {
        throw failure("ARGUMENTS_INVALID");
      }
      if (!MODE_ACTIVITIES.equals(arguments.mode())
          && (arguments.packetId() != null
              || arguments.retryFailedFromModelBatchId() != null
              || arguments.reuseOnly())) {
        throw failure("ARGUMENTS_INVALID");
      }
      if (MODE_CAPTURE_LOCAL_GIT.equals(arguments.mode()) && argumentCount != 4) {
        throw failure("ARGUMENTS_INVALID");
      }
      if (MODE_START.equals(arguments.mode())
          && (arguments.sourceRegistrationId() == null || argumentCount != 6)) {
        throw failure("ARGUMENTS_INVALID");
      }
      if (MODE_EXPORT_MATERIALS_STATE.equals(arguments.mode())
          && (arguments.outputState() == null
              || arguments.materialId() != null
              || arguments.activityModelBatchId() != null
              || arguments.reuseFromModelBatchId() != null
              || argumentCount != 6)) {
        throw failure("ARGUMENTS_INVALID");
      }
      if (MODE_ACTIVITIES_SAMPLE.equals(arguments.mode())
          && (arguments.materialId() == null
              || arguments.outputState() != null
              || arguments.activityModelBatchId() != null)) {
        throw failure("ARGUMENTS_INVALID");
      }
      if (MODE_BUSINESS_PROCESSES.equals(arguments.mode())
          && (arguments.activityModelBatchId() == null
              || arguments.materialId() != null
              || arguments.outputState() != null)) {
        throw failure("ARGUMENTS_INVALID");
      }
      if (!MODE_BUSINESS_PROCESSES.equals(arguments.mode())
          && (arguments.catalogFromModelBatchId() != null || arguments.focusQuestion() != null)) {
        throw failure("ARGUMENTS_INVALID");
      }
      if (MODE_ACTIVITIES.equals(arguments.mode())
          && (arguments.materialId() != null
              || arguments.outputState() != null
              || arguments.activityModelBatchId() != null
              || (arguments.reuseOnly()
                  && (arguments.reuseFromModelBatchId() == null
                      || arguments.retryFailedFromModelBatchId() != null
                      || arguments.packetId() != null)))) {
        throw failure("ARGUMENTS_INVALID");
      }
      if (MODE_INSPECT.equals(arguments.mode())
          && (arguments.runId() == null
              || arguments.businessOutputArtifactKey() != null
              || arguments.maxBytes() != null
              || argumentCount != 6)) {
        throw failure("ARGUMENTS_INVALID");
      }
      if (MODE_RENDER.equals(arguments.mode())
          && (arguments.runId() == null
              || arguments.businessOutputArtifactKey() != null
              || arguments.maxBytes() != null
              || argumentCount != 6)) {
        throw failure("ARGUMENTS_INVALID");
      }
      if (MODE_ARTIFACT.equals(arguments.mode())
          && (arguments.runId() == null
              || arguments.businessOutputArtifactKey() == null
              || arguments.maxBytes() == null
              || (arguments.artifactFormat() == null && arguments.artifactOutput() != null)
              || (arguments.artifactFormat() != null
                  && (!"markdown".equals(arguments.artifactFormat())
                      || arguments.artifactOutput() == null
                      || arguments.businessOutputArtifactKey()
                          != BusinessOutputArtifactKey.CODE_READING_MATERIALS))
              || (arguments.artifactFormat() == null && argumentCount != 10)
              || (arguments.artifactFormat() != null && argumentCount != 14))) {
        throw failure("ARGUMENTS_INVALID");
      }
      if (!Set.of(
                  MODE_INSPECT,
                  MODE_ARTIFACT,
                  MODE_RENDER,
                  MODE_ACTIVITIES,
                  MODE_ACTIVITIES_SAMPLE,
                  MODE_BUSINESS_PROCESSES)
              .contains(arguments.mode())
          && (arguments.runId() != null
              || arguments.businessOutputArtifactKey() != null
              || arguments.maxBytes() != null
              || arguments.artifactFormat() != null
              || arguments.artifactOutput() != null)) {
        throw failure("ARGUMENTS_INVALID");
      }
      if (!MODE_START.equals(arguments.mode()) && arguments.sourceRegistrationId() != null) {
        throw failure("ARGUMENTS_INVALID");
      }
    }

    private static AnalysisRunId argumentRunId(String value) {
      try {
        return AnalysisRunId.parse(value);
      } catch (IllegalArgumentException invalid) {
        throw failure("ARGUMENTS_INVALID", invalid);
      }
    }
  }

  private record FrozenInput(ArtifactReference reference, ImmutableBytes bytes) {

    private static FrozenInput create(
        RepositoryRunConfiguration configuration, RegisteredSourceCapture capture) {
      ObjectNode frozen = JsonNodeFactory.instance.objectNode();
      frozen.put("schemaVersion", "frozen-repository-request-v2");
      ObjectNode origin = frozen.putObject("expectedOrigin");
      origin.put("kind", "GIT_SHA1_COMMIT");
      origin.put("repositoryUrl", configuration.repositoryIdentity());
      origin.put("revision40", configuration.commitId());
      frozen.set("captureReceiptRef", referenceNode(capture.captureReceiptRef()));
      frozen.set("snapshotManifestRef", referenceNode(capture.snapshotManifestRef()));
      ObjectNode scope = frozen.putObject("inventoryScope");
      scope.put("kind", "COMPLETE_CAPTURE");
      scope.putNull("scopeRoot");
      scope.put("declaredPathCount", capture.manifestEntries().size());
      frozen.set("verificationPolicyRef", referenceNode(configuration.verificationPolicyRef()));
      frozen.set("capabilityProfileRef", referenceNode(configuration.capabilityProfileRef()));
      frozen.set("resourceBudgetRef", referenceNode(configuration.resourceBudgetRef()));
      ImmutableBytes bytes = configuration.canonicalJson().encodeCanonical(frozen);
      return new FrozenInput(contentReference("frozen-request", bytes), bytes);
    }
  }

  static Sha256Digest baseConfigurationSha256(
      ObjectNode document, CanonicalJsonCodec canonicalJson) {
    ObjectNode baseDocument = document.deepCopy();
    baseDocument.remove("inputPolicyRegistry");
    object(baseDocument, "sourceAnalysis").remove(List.of("activityReading", "modelJobs"));
    if (baseDocument.has("business")) {
      object(baseDocument, "business").remove("processDiscovery");
    }
    return Sha256Digest.parse(
        sha256(canonicalJson.encodeCanonical(baseDocument).copyToByteArray()));
  }

  static ObjectNode readConfiguration(Path path, CanonicalJsonCodec canonicalJson) {
    try {
      if (!Files.isRegularFile(path, LinkOption.NOFOLLOW_LINKS)
          || Files.isSymbolicLink(path)
          || Files.size(path) > CONFIG_MAX_BYTES) {
        throw failure("CONFIGURATION_INVALID");
      }
      try (JsonParser parser = YAML.getFactory().createParser(Files.readAllBytes(path))) {
        JsonNode parsed = YAML.readTree(parser);
        if (!(parsed instanceof ObjectNode object) || parser.nextToken() != null) {
          throw failure("CONFIGURATION_INVALID");
        }
        return object;
      }
    } catch (IOException | IllegalArgumentException failure) {
      throw failure("CONFIGURATION_INVALID", failure);
    }
  }

  static ObjectNode readState(Path path, CanonicalJsonCodec canonicalJson) {
    try {
      if (!Files.isRegularFile(path, LinkOption.NOFOLLOW_LINKS)
          || Files.isSymbolicLink(path)
          || Files.size(path) > CONFIG_MAX_BYTES) {
        throw failure("MATERIALS_STATE_INVALID");
      }
      JsonNode parsed =
          canonicalJson.parseCanonical(ImmutableBytes.copyOf(Files.readAllBytes(path)));
      if (!(parsed instanceof ObjectNode object)) {
        throw failure("MATERIALS_STATE_INVALID");
      }
      return object;
    } catch (IOException | IllegalArgumentException failure) {
      throw failure("MATERIALS_STATE_INVALID", failure);
    }
  }

  static List<ApprovedClasspathEntry> approvedClasspath(JsonNode value) {
    if (!(value instanceof ArrayNode entries)) {
      throw failure("CONFIGURATION_INVALID");
    }
    List<ApprovedClasspathEntry> approved = new java.util.ArrayList<>(entries.size());
    for (JsonNode entry : entries) {
      if (!entry.isTextual() || entry.textValue().isBlank()) {
        throw failure("CONFIGURATION_INVALID");
      }
      Path path = absolutePath(entry.textValue(), "approved classpath entry");
      try {
        if (!Files.isRegularFile(path, LinkOption.NOFOLLOW_LINKS) || Files.isSymbolicLink(path)) {
          throw failure("CONFIGURATION_INVALID");
        }
        approved.add(new ApprovedClasspathEntry(path, sha256(path)));
      } catch (IOException | SecurityException failure) {
        throw failure("CONFIGURATION_INVALID", failure);
      }
    }
    return List.copyOf(approved);
  }

  static List<String> selectedEntryIds(JsonNode value) {
    if (value == null) {
      return List.of();
    }
    if (!(value instanceof ArrayNode entries)) {
      throw failure("CONFIGURATION_INVALID");
    }
    List<String> selected = new java.util.ArrayList<>(entries.size());
    for (JsonNode entry : entries) {
      if (!entry.isTextual() || entry.textValue().isBlank()) {
        throw failure("CONFIGURATION_INVALID");
      }
      selected.add(entry.textValue());
    }
    selected.sort(java.util.Comparator.naturalOrder());
    if (new java.util.HashSet<>(selected).size() != selected.size()) {
      throw failure("CONFIGURATION_INVALID");
    }
    return List.copyOf(selected);
  }

  private static ActivityExplanationCheckpointPublisher activityCheckpointPublisher(
      RepositoryRunConfiguration configuration, CanonicalModuleArtifactStore outputModules) {
    ActivityExplanationCheckpointPublisher publisher = new ActivityExplanationCheckpointPublisher(outputModules);
    return configuration.usesSemanticBusinessPublications() ? publisher.withSemanticPublication() : publisher;
  }

  static CanonicalArtifactPolicyRegistry loadPolicies(
      Path policyPath, CanonicalJsonCodec canonicalJson) {
    try {
      if (!Files.isRegularFile(policyPath, LinkOption.NOFOLLOW_LINKS)
          || Files.isSymbolicLink(policyPath)
          || Files.size(policyPath) > CONFIG_MAX_BYTES) {
        throw failure("POLICY_RESOURCE_INVALID");
      }
      JsonNode parsed =
          canonicalJson.parseStrictJson(ImmutableBytes.copyOf(Files.readAllBytes(policyPath)));
      if (!(parsed instanceof ObjectNode set)) {
        throw failure("POLICY_RESOURCE_INVALID");
      }
      requireFields(set, Set.of("policies", "schemaVersion"));
      requireText(set, "schemaVersion", POLICY_SCHEMA);
      ObjectNode registryWithoutId = JsonNodeFactory.instance.objectNode();
      registryWithoutId.set("policies", set.get("policies"));
      registryWithoutId.put("schemaVersion", "artifact-policy-registry-v2");
      ImmutableBytes canonicalWithoutId = canonicalJson.encodeCanonical(registryWithoutId);
      String id = "artifact-policy-registry:" + sha256(frame(POLICY_ID_DOMAIN, canonicalWithoutId));
      ObjectNode registry = registryWithoutId.deepCopy();
      registry.put("artifactPolicyRegistryId", id);
      return CanonicalArtifactPolicyRegistry.load(
          canonicalJson.encodeCanonical(registry), canonicalJson);
    } catch (IOException | IllegalArgumentException failure) {
      throw failure("POLICY_RESOURCE_INVALID", failure);
    }
  }

  static Path resolvePolicyPath(Path configPath, String policyPath) {
    try {
      Path candidate = Path.of(policyPath);
      if (!candidate.isAbsolute()) {
        Path parent = configPath.getParent();
        if (parent == null) throw failure("POLICY_RESOURCE_INVALID");
        candidate = parent.resolve(candidate);
      }
      return candidate.toAbsolutePath().normalize();
    } catch (RuntimeException failure) {
      throw failure("POLICY_RESOURCE_INVALID", failure);
    }
  }

  static BusinessMaterialProfile materialProfile(ObjectNode value) {
    requireFields(
        value,
        Set.of(
            "maxEntriesPerMaterial",
            "maxLinesPerRef",
            "maxMaterialChars",
            "maxSourceRefsPerMaterial"));
    return new BusinessMaterialProfile(
        positiveInt(value, "maxSourceRefsPerMaterial"),
        positiveInt(value, "maxLinesPerRef"),
        positiveInt(value, "maxMaterialChars"),
        positiveInt(value, "maxEntriesPerMaterial"));
  }

  static ActivityExplanationProfile activityProfile(ObjectNode value) {
    requireFieldsAllowingOptional(
        value,
        Set.of(
            "maxActivitiesPerMaterial",
            "maxModelInputBytes",
            "maxModelOutputBytes",
            "maxTextCharsPerValue",
            "maxValuesPerField"),
        Set.of("compactReviewJson"));
    JsonNode compactReviewJson = value.get("compactReviewJson");
    if (compactReviewJson != null && !compactReviewJson.isBoolean()) {
      throw failure("CONFIGURATION_INVALID");
    }
    return new ActivityExplanationProfile(
        positiveInt(value, "maxModelInputBytes"),
        positiveInt(value, "maxModelOutputBytes"),
        positiveInt(value, "maxActivitiesPerMaterial"),
        positiveInt(value, "maxValuesPerField"),
        positiveInt(value, "maxTextCharsPerValue"),
        compactReviewJson != null && compactReviewJson.booleanValue());
  }

  static ProcessDiscoveryProfile processDiscoveryProfile(ObjectNode value) {
    requireFields(
        value,
        Set.of(
            "maxActivitiesPerCandidate",
            "maxCardsPerCatalogShard",
            "maxModelInputBytes",
            "maxModelOutputBytes",
            "maxProcessesPerCandidate",
            "maxRequestedSourceChars",
            "maxRequestedSourceRefs",
            "maxTextCharsPerValue",
            "maxValuesPerField"));
    return new ProcessDiscoveryProfile(
        positiveInt(value, "maxCardsPerCatalogShard"),
        positiveInt(value, "maxActivitiesPerCandidate"),
        positiveInt(value, "maxRequestedSourceRefs"),
        positiveInt(value, "maxRequestedSourceChars"),
        positiveInt(value, "maxModelInputBytes"),
        positiveInt(value, "maxModelOutputBytes"),
        positiveInt(value, "maxProcessesPerCandidate"),
        positiveInt(value, "maxValuesPerField"),
        positiveInt(value, "maxTextCharsPerValue"));
  }

  static void requireProfileFields(ObjectNode profile, ObjectNode input) {
    for (java.util.Iterator<String> names = profile.fieldNames(); names.hasNext(); ) {
      String name = names.next();
      if (!profile.get(name).equals(input.get(name))) {
        throw failure("CONFIGURATION_PROFILE_DRIFT");
      }
    }
  }

  static ArtifactReference reference(String prefix, ObjectNode content, CanonicalJsonCodec json) {
    return contentReference(prefix, json.encodeCanonical(content));
  }

  static ArtifactReference contentReference(String prefix, ImmutableBytes bytes) {
    String digest = sha256(bytes.copyToByteArray());
    return new ArtifactReference(
        ArtifactId.parse(prefix + ":" + digest), Sha256Digest.parse(digest));
  }

  static ArtifactReference artifactReference(ArtifactPolicyRegistryReference reference) {
    return new ArtifactReference(reference.artifactId(), reference.sha256());
  }

  static ObjectNode referenceNode(ArtifactReference reference) {
    return JsonNodeFactory.instance
        .objectNode()
        .put("artifactId", reference.artifactId().value())
        .put("sha256", reference.sha256().value());
  }

  static ObjectNode object(ObjectNode parent, String field) {
    JsonNode value = parent.get(field);
    if (!(value instanceof ObjectNode object)) {
      throw failure("CONFIGURATION_INVALID");
    }
    return object;
  }

  static ObjectNode stateObject(ObjectNode parent, String field) {
    JsonNode value = parent.get(field);
    if (!(value instanceof ObjectNode object)) {
      throw failure("MATERIALS_STATE_INVALID");
    }
    return object;
  }

  static String requiredText(ObjectNode parent, String field) {
    JsonNode value = parent.get(field);
    if (value == null || !value.isTextual() || value.textValue().isBlank()) {
      throw failure("CONFIGURATION_INVALID");
    }
    return value.textValue();
  }

  static String stateText(ObjectNode parent, String field) {
    JsonNode value = parent.get(field);
    if (value == null || !value.isTextual() || value.textValue().isBlank()) {
      throw failure("MATERIALS_STATE_INVALID");
    }
    return value.textValue();
  }

  static void requireText(ObjectNode parent, String field, String expected) {
    if (!expected.equals(requiredText(parent, field))) {
      throw failure("CONFIGURATION_INVALID");
    }
  }

  static void requireFields(ObjectNode object, Set<String> expected) {
    Set<String> actual = new java.util.HashSet<>();
    object.fieldNames().forEachRemaining(actual::add);
    if (!actual.equals(expected)) {
      throw failure("CONFIGURATION_INVALID");
    }
  }

  static void requireFieldsAllowingOptional(
      ObjectNode object, Set<String> required, Set<String> optional) {
    Set<String> actual = new java.util.HashSet<>();
    object.fieldNames().forEachRemaining(actual::add);
    Set<String> allowed = new java.util.HashSet<>(required);
    allowed.addAll(optional);
    if (!actual.containsAll(required) || !allowed.containsAll(actual)) {
      throw failure("CONFIGURATION_INVALID");
    }
  }

  static void requireStateFields(ObjectNode object, Set<String> expected) {
    Set<String> actual = new java.util.HashSet<>();
    object.fieldNames().forEachRemaining(actual::add);
    if (!actual.equals(expected)) {
      throw failure("MATERIALS_STATE_INVALID");
    }
  }

  static int positiveInt(ObjectNode parent, String field) {
    int value = nonnegativeInt(parent, field);
    if (value < 1) throw failure("CONFIGURATION_INVALID");
    return value;
  }

  static int nonnegativeInt(ObjectNode parent, String field) {
    JsonNode value = parent.get(field);
    if (value == null
        || !value.canConvertToInt()
        || !value.isIntegralNumber()
        || value.intValue() < 0) {
      throw failure("CONFIGURATION_INVALID");
    }
    return value.intValue();
  }

  static long positiveLong(ObjectNode parent, String field) {
    long value = nonnegativeLong(parent, field);
    if (value < 1L) throw failure("CONFIGURATION_INVALID");
    return value;
  }

  static long nonnegativeLong(ObjectNode parent, String field) {
    JsonNode value = parent.get(field);
    if (value == null
        || !value.canConvertToLong()
        || !value.isIntegralNumber()
        || value.longValue() < 0L) {
      throw failure("CONFIGURATION_INVALID");
    }
    return value.longValue();
  }

  static void requireSameValue(ObjectNode first, ObjectNode second, String field) {
    if (!Objects.equals(first.get(field), second.get(field))) {
      throw failure("CONFIGURATION_PROFILE_DRIFT");
    }
  }

  static Path absolutePath(String value, String label) {
    try {
      Path path = Path.of(value);
      if (!path.isAbsolute()) throw failure("CONFIGURATION_INVALID");
      return path.normalize();
    } catch (RuntimeException failure) {
      throw failure("CONFIGURATION_INVALID", failure);
    }
  }

  static Path optionalAbsolutePath(ObjectNode parent, String field) {
    return parent.has(field) ? absolutePath(requiredText(parent, field), field) : null;
  }

  static void requireSupportedHttpsEndpoint(String value) {
    try {
      java.net.URI endpoint = new java.net.URI(value);
      if (!"https".equals(endpoint.getScheme())
          || endpoint.getHost() == null
          || endpoint.getUserInfo() != null
          || endpoint.getFragment() != null) {
        throw failure("CONFIGURATION_INVALID");
      }
    } catch (java.net.URISyntaxException failure) {
      throw failure("CONFIGURATION_INVALID", failure);
    }
  }

  static ObjectMapper yaml() {
    YAMLFactory factory = new YAMLFactory();
    factory.enable(JsonParser.Feature.STRICT_DUPLICATE_DETECTION);
    return new ObjectMapper(factory);
  }

  static Path argumentPath(String value) {
    try {
      Path path = Path.of(value);
      if (!path.isAbsolute()) {
        throw failure("ARGUMENTS_INVALID");
      }
      return path.normalize();
    } catch (RuntimeException failure) {
      if (failure instanceof LauncherException) {
        throw failure;
      }
      throw failure("ARGUMENTS_INVALID", failure);
    }
  }

  static byte[] frame(String domain, ImmutableBytes content) {
    return concatenate(
        frame(domain.getBytes(StandardCharsets.UTF_8)), frame(content.copyToByteArray()));
  }

  static byte[] frame(byte[] value) {
    return ByteBuffer.allocate(Long.BYTES + value.length)
        .order(ByteOrder.BIG_ENDIAN)
        .putLong(value.length)
        .put(value)
        .array();
  }

  static byte[] concatenate(byte[] first, byte[] second) {
    byte[] combined = new byte[first.length + second.length];
    System.arraycopy(first, 0, combined, 0, first.length);
    System.arraycopy(second, 0, combined, first.length, second.length);
    return combined;
  }

  static String sha256(byte[] bytes) {
    try {
      return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
    } catch (NoSuchAlgorithmException unavailable) {
      throw new IllegalStateException("SHA-256 is unavailable", unavailable);
    }
  }

  static Sha256Digest sha256(Path path) throws IOException {
    try {
      MessageDigest digest = MessageDigest.getInstance("SHA-256");
      try (var input = Files.newInputStream(path)) {
        byte[] buffer = new byte[16 * 1024];
        int count;
        while ((count = input.read(buffer)) >= 0) {
          digest.update(buffer, 0, count);
        }
      }
      return Sha256Digest.parse(HexFormat.of().formatHex(digest.digest()));
    } catch (NoSuchAlgorithmException unavailable) {
      throw new IllegalStateException("SHA-256 is unavailable", unavailable);
    }
  }

  static final class LauncherException extends RuntimeException {

    private final String code;

    private LauncherException(String code, Throwable cause) {
      super(code, cause);
      this.code = code;
    }

    private String code() {
      return code;
    }
  }
}
