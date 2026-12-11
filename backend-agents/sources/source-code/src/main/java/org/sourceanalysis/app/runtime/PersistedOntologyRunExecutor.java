package org.sourceanalysis.app.runtime;

import org.sourceanalysis.app.analysis.knowledge.OntologyUsePublicationContract;

import com.fasterxml.jackson.core.JsonFactory;
import com.fasterxml.jackson.core.JsonGenerator;
import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.core.JsonToken;
import com.fasterxml.jackson.core.StreamReadFeature;
import com.fasterxml.jackson.core.StreamWriteConstraints;
import com.fasterxml.jackson.core.json.JsonWriteFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.security.DigestInputStream;
import java.security.DigestOutputStream;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import org.sourceanalysis.app.adapter.provider.StructuredModelRawCapture;
import org.sourceanalysis.app.analysis.interpretation.ontology.FirstRoundInputs;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyEvidenceCorpus;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyJobOutcome;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyProfile;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyReadingProjector;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyRecordRef;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyRequestFactory;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyRoundResultSet;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyTaskExecutor;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyTaskManifest;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyTaskPlanner;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUseJobOutcome;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUseKind;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUseWireContract;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUseMaterials;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUsePrerequisites;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUsePublishedOutcome;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUseRequestAssembler;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUseRoundResultSet;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUseWireContract;
import org.sourceanalysis.app.analysis.interpretation.ontology.PreparedOntologyUseRequest;
import org.sourceanalysis.app.analysis.interpretation.ontology.UseTaskManifest;
import org.sourceanalysis.app.analysis.knowledge.CanonicalBusinessProcessPublisher;
import org.sourceanalysis.app.analysis.knowledge.OntologyBusinessRefiner;
import org.sourceanalysis.app.analysis.knowledge.OntologyCatalogPublisher;
import org.sourceanalysis.app.analysis.knowledge.OntologyCheckpointPublisher;
import org.sourceanalysis.app.analysis.knowledge.OntologyCheckpointReader;
import org.sourceanalysis.app.analysis.knowledge.OntologyDiscoveryCoordinator;
import org.sourceanalysis.app.analysis.knowledge.OntologyDiscoveryRequest;
import org.sourceanalysis.app.analysis.knowledge.OntologyDiscoveryResult;
import org.sourceanalysis.app.analysis.knowledge.OntologyPublication;
import org.sourceanalysis.app.analysis.knowledge.OntologyPublicationContext;
import org.sourceanalysis.app.analysis.knowledge.OntologyPublicationSupport;
import org.sourceanalysis.app.analysis.knowledge.OntologyRecordCorrectionLoop;
import org.sourceanalysis.app.analysis.knowledge.OntologyRecordCorrectionPolicy;
import org.sourceanalysis.app.analysis.knowledge.OntologyRefinementInput;
import org.sourceanalysis.app.analysis.knowledge.OntologyRefinementOverlay;
import org.sourceanalysis.app.analysis.knowledge.OntologyReviewedSupplement;
import org.sourceanalysis.app.analysis.knowledge.OntologySingleCheckpoint;
import org.sourceanalysis.app.analysis.knowledge.OntologyUseCatalogInput;
import org.sourceanalysis.app.analysis.knowledge.OntologyUseCheckpoint;
import org.sourceanalysis.app.analysis.knowledge.OntologyUsePublicationContext;
import org.sourceanalysis.app.analysis.knowledge.OntologyUseSelection;
import org.sourceanalysis.app.artifact.AnalysisRunId;
import org.sourceanalysis.app.artifact.AnalysisStepModuleAddress;
import org.sourceanalysis.app.artifact.ArtifactControls;
import org.sourceanalysis.app.artifact.CanonicalAnalysisStepArtifactStore;
import org.sourceanalysis.app.artifact.CanonicalJsonCodec;
import org.sourceanalysis.app.artifact.CanonicalModuleArtifactStore;
import org.sourceanalysis.app.artifact.ImmutableBytes;
import org.sourceanalysis.app.artifact.ModulePublicationReference;
import org.sourceanalysis.app.artifact.RunStoreBootstrap;
import org.sourceanalysis.app.artifact.RunStoreHandle;
import org.sourceanalysis.app.runtime.modeljob.BoundedModelJobExecutor;
import org.sourceanalysis.app.runtime.modeljob.ModelJobExecutionConfiguration;
import org.sourceanalysis.app.runtime.modeljob.PrivateModelJobResultStore;

/** Executes one already-queued, immutable ontology recognition or catalog run. */
public final class PersistedOntologyRunExecutor {
  private static final Set<String> ONTOLOGY_PHASES =
      Set.of(
          "activity",
          "processGroup",
          "repositorySummary",
          "report",
          "ontologySingleEntry",
          "ontologyEntryPair");

  private final RunStoreHandle store;
  private final Function<OntologyRunInputs, OntologyEvidenceCorpus> sourceLoader;
  private final CanonicalModuleArtifactStore modules;
  private final CanonicalAnalysisStepArtifactStore steps;
  private final Function<AnalysisRunId, ModelJobExecutionConfiguration> configurationFactory;
  private final ArtifactControls explicitOutputControls;
  private final OntologyUseExecutionContext useExecutionContext;
  private final OntologyRefinementExecutionContext refinementExecutionContext;
  private final boolean savedOutcomesOnly;
  private final OntologyCheckpointReader.ScopedProjectionVerifier scopedProjectionVerifier;

  /** Test-compatible composition: the frozen evidence controls are also the output controls. */
  public PersistedOntologyRunExecutor(
      RunStoreHandle store,
      Function<OntologyRunInputs, OntologyEvidenceCorpus> sourceLoader,
      CanonicalModuleArtifactStore modules,
      CanonicalAnalysisStepArtifactStore steps,
      Function<AnalysisRunId, ModelJobExecutionConfiguration> configurationFactory) {
    this(store, sourceLoader, modules, steps, configurationFactory, null, null, null);
  }

  /**
   * Production composition may freeze a distinct output artifact policy from the model-config
   * reference before supplying this executor.
   */
  public PersistedOntologyRunExecutor(
      RunStoreHandle store,
      Function<OntologyRunInputs, OntologyEvidenceCorpus> sourceLoader,
      CanonicalModuleArtifactStore modules,
      CanonicalAnalysisStepArtifactStore steps,
      Function<AnalysisRunId, ModelJobExecutionConfiguration> configurationFactory,
      ArtifactControls outputControls) {
    this(store, sourceLoader, modules, steps, configurationFactory, outputControls, null, null);
  }

  /**
   * Private v8 composition. A non-null context selects the use-first branch without changing the
   * persisted public run request or the exact legacy constructor behavior.
   */
  public PersistedOntologyRunExecutor(
      RunStoreHandle store,
      Function<OntologyRunInputs, OntologyEvidenceCorpus> sourceLoader,
      CanonicalModuleArtifactStore modules,
      CanonicalAnalysisStepArtifactStore steps,
      Function<AnalysisRunId, ModelJobExecutionConfiguration> configurationFactory,
      ArtifactControls outputControls,
      OntologyUseExecutionContext useExecutionContext) {
    this(
        store,
        sourceLoader,
        modules,
        steps,
        configurationFactory,
        outputControls,
        useExecutionContext,
        null);
  }

  /**
   * Private v9 composition. The context is selected before any source/corpus loading so a
   * refinement run cannot trigger a JDT/source-capture or legacy manifest path.
   */
  public PersistedOntologyRunExecutor(
      RunStoreHandle store,
      Function<OntologyRunInputs, OntologyEvidenceCorpus> sourceLoader,
      CanonicalModuleArtifactStore modules,
      CanonicalAnalysisStepArtifactStore steps,
      Function<AnalysisRunId, ModelJobExecutionConfiguration> configurationFactory,
      ArtifactControls outputControls,
      OntologyUseExecutionContext useExecutionContext,
      OntologyRefinementExecutionContext refinementExecutionContext) {
    this(store, sourceLoader, modules, steps, configurationFactory, outputControls,
        useExecutionContext, refinementExecutionContext, null, false);
  }

  public PersistedOntologyRunExecutor(RunStoreHandle store,
      Function<OntologyRunInputs, OntologyEvidenceCorpus> sourceLoader,
      CanonicalModuleArtifactStore modules, CanonicalAnalysisStepArtifactStore steps,
      Function<AnalysisRunId, ModelJobExecutionConfiguration> configurationFactory,
      ArtifactControls outputControls, OntologyUseExecutionContext useExecutionContext,
      OntologyRefinementExecutionContext refinementExecutionContext,
      OntologyCheckpointReader.ScopedProjectionVerifier scopedProjectionVerifier) {
    this(store, sourceLoader, modules, steps, configurationFactory, outputControls,
        useExecutionContext, refinementExecutionContext, scopedProjectionVerifier, false);
  }

  private PersistedOntologyRunExecutor(
      RunStoreHandle store,
      Function<OntologyRunInputs, OntologyEvidenceCorpus> sourceLoader,
      CanonicalModuleArtifactStore modules,
      CanonicalAnalysisStepArtifactStore steps,
      Function<AnalysisRunId, ModelJobExecutionConfiguration> configurationFactory,
      ArtifactControls outputControls,
      OntologyUseExecutionContext useExecutionContext,
      OntologyRefinementExecutionContext refinementExecutionContext,
      OntologyCheckpointReader.ScopedProjectionVerifier scopedProjectionVerifier,
      boolean savedOutcomesOnly) {
    this.store = Objects.requireNonNull(store, "run store");
    this.sourceLoader = Objects.requireNonNull(sourceLoader, "ontology source loader");
    this.modules = Objects.requireNonNull(modules, "module artifact store");
    this.steps = Objects.requireNonNull(steps, "analysis step artifact store");
    this.configurationFactory =
        Objects.requireNonNull(configurationFactory, "model execution configuration factory");
    this.explicitOutputControls = outputControls;
    this.useExecutionContext = useExecutionContext;
    if (useExecutionContext != null && refinementExecutionContext != null) {
      throw invalid("ONTOLOGY_PRIVATE_EXECUTION_CONTEXT_CONFLICT");
    }
    this.refinementExecutionContext = refinementExecutionContext;
    this.savedOutcomesOnly = savedOutcomesOnly;
    this.scopedProjectionVerifier = scopedProjectionVerifier;
  }

  /** Creates a recovery executor that never starts or reuses another run's model jobs. */
  public PersistedOntologyRunExecutor withSavedOutcomesOnly() {
    return new PersistedOntologyRunExecutor(store, sourceLoader, modules, steps,
        configurationFactory, explicitOutputControls, useExecutionContext,
        refinementExecutionContext, scopedProjectionVerifier, true);
  }

  public AnalysisRunOutput execute(AnalysisStepExecutionRequest executionRequest) {
    Objects.requireNonNull(executionRequest, "analysis step execution request");

    PersistedAnalysisRunRequest persisted =
        RunStoreBootstrap.reopenPersistedAnalysisRunRequest(store, executionRequest.runId());
    AnalysisRunRequest savedRequest = persisted.request();
    if (savedRequest.requestKind() != AnalysisRunRequest.RequestKind.ONTOLOGY_ANALYSIS) {
      throw invalid("ONTOLOGY_PERSISTED_REQUEST_KIND_INVALID");
    }
    OntologyRunInputs inputs = savedRequest.ontologyInputs();
    SelectedSourceBasis sourceBasis = savedRequest.selectedSourceBasis();
    if (savedOutcomesOnly
        && (useExecutionContext == null
            || refinementExecutionContext != null
            || inputs.scopeSelection() == null
            || !(inputs.operation() == OntologyRunInputs.Operation.CATALOG
                    && executionRequest.intent() == AnalysisExecutionIntent.CONSOLIDATE_SCOPED_ONTOLOGY
                || inputs.operation() == OntologyRunInputs.Operation.SINGLE
                    && executionRequest.intent() == AnalysisExecutionIntent.RECOGNIZE_ONTOLOGY))) {
      throw invalid("SAVED_OUTCOME_SCOPED_READING_REQUIRED");
    }
    requireOntologyRequestShape(executionRequest, inputs, sourceBasis);

    AnalysisRunReference current =
        RunStoreBootstrap.reopenAnalysisRun(store, executionRequest.runId());
    if (current.lifecycleState() != AnalysisRunLifecycleState.RUNNING) {
      throw invalid("ONTOLOGY_RUN_NOT_RUNNING");
    }

    if (refinementExecutionContext != null
        && refinementExecutionContext.isSeparatedBusinessView()) {
      if (inputs.operation() != OntologyRunInputs.Operation.CATALOG
          || inputs.scopeSelection() == null) {
        throw invalid("ONTOLOGY_SEPARATED_BUSINESS_REQUEST_INVALID");
      }
      ArtifactControls separatedControls =
          explicitOutputControls == null
              ? inputs.evidenceInput().expectedControls()
              : explicitOutputControls;
      if (separatedControls == null) throw invalid("ONTOLOGY_OUTPUT_CONTROLS_MISSING");
      OntologyRunOutput output =
          refinementExecutionContext.executeSeparatedBusinessView(
              executionRequest.runId(), separatedControls);
      ModulePublicationReference checkpoint = output.catalogCheckpoint();
      if (output.kind() != OntologyRunOutput.Kind.ONTOLOGY_SCOPED_CATALOG
          || output.singleCheckpoint() != null
          || checkpoint == null
          || !(checkpoint.address() instanceof AnalysisStepModuleAddress address)
          || !executionRequest.runId().equals(address.runId())
          || checkpoint.moduleArtifactRoot() == null
          || checkpoint.moduleReceiptId() == null
          || checkpoint.moduleReceiptSha256() == null
          || !output.sourceBasis().equals(sourceBasis)
          || !output.evidencePublication().equals(inputs.evidenceInput().step05Reference())
          || !output.manifestFingerprint().equals(inputs.manifestFingerprint())) {
        throw invalid("ONTOLOGY_SEPARATED_BUSINESS_OUTPUT_INVALID");
      }
      return AnalysisRunOutput.ontology(output);
    }

    List<AuthenticatedLocal> authenticatedLocals =
        refinementExecutionContext == null
            ? requireScopedContext(executionRequest.runId(), inputs, sourceBasis)
            : null;
    if (inputs.scopeSelection() != null
        && inputs.operation() == OntologyRunInputs.Operation.CATALOG) {
      new OntologyCheckpointReader(modules, steps)
          .verifyScopedEvidence(inputs.evidenceInput().step05Reference(), sourceBasis);
    }

    ArtifactControls outputControls =
        explicitOutputControls == null
            ? inputs.evidenceInput().expectedControls()
            : explicitOutputControls;
    if (outputControls == null) {
      throw invalid("ONTOLOGY_OUTPUT_CONTROLS_MISSING");
    }

    if (refinementExecutionContext != null) {
      return executeRefinement(executionRequest, inputs, sourceBasis, outputControls);
    }

    OntologyEvidenceCorpus corpus =
        Objects.requireNonNull(sourceLoader.apply(inputs), "ontology evidence corpus");
    if (!corpus.sourceKey().equals(OntologyEvidenceCorpus.sourceKeyFor(sourceBasis))) {
      throw invalid("ONTOLOGY_EVIDENCE_SOURCE_KEY_INVALID");
    }

    if (useExecutionContext != null) {
      return executeUses(
          executionRequest, inputs, sourceBasis, outputControls, corpus, authenticatedLocals);
    }

    OntologyTaskManifest fullManifest = OntologyTaskPlanner.plan(corpus, inputs.profile());
    String manifestFingerprint = sha256Canonical(fullManifest.canonicalJson());
    if (!manifestFingerprint.equals(inputs.manifestFingerprint())) {
      throw invalid("ONTOLOGY_MANIFEST_FINGERPRINT_MISMATCH");
    }
    requireSelectedRefs(fullManifest, inputs.operation(), inputs.selectedTaskRefs());

    return switch (inputs.operation()) {
      case SINGLE ->
          executeSingles(
              executionRequest.runId(),
              inputs,
              sourceBasis,
              outputControls,
              corpus,
              fullManifest,
              manifestFingerprint);
      case CATALOG ->
          executeCatalog(
              executionRequest,
              inputs,
              sourceBasis,
              outputControls,
              corpus,
              fullManifest,
              manifestFingerprint);
    };
  }

  private AnalysisRunOutput executeScopedCatalogRefinement(
      AnalysisStepExecutionRequest executionRequest,
      OntologyRunInputs inputs,
      SelectedSourceBasis sourceBasis,
      ArtifactControls outputControls,
      OntologyRefinementExecutionContext context,
      OntologyRefinementInput input) {
    if (inputs.operation() != OntologyRunInputs.Operation.CATALOG
        || inputs.firstRoundCheckpoint() != null
        || executionRequest.intent() != AnalysisExecutionIntent.CONSOLIDATE_SCOPED_ONTOLOGY
        || inputs.scopeSelection() == null
        || (!context.tasks().isEmpty() && context.scopedReadingBudgetProof() == null)
        || context.reviewedSupplement() != null
        || (context.businessView() != null
            && (!context.tasks().isEmpty() || context.hasRecordCorrectionPolicy()))
        || (context.hasRecordCorrectionPolicy()
            && (!OntologyRecordCorrectionPolicy.VERSION_V3.equals(
                    context.recordCorrectionPolicy().schemaVersion())
                || context.scopedProtectedOriginal() == null
                || !context.tasks().isEmpty()))
        || context.verifiedRefinementBase() != null) {
      throw invalid("ONTOLOGY_REFINEMENT_EXECUTION_REQUEST_INVALID");
    }
    ObjectNode wire = input.toJson();
    ObjectNode base = (ObjectNode) wire.get("baseCheckpoint");
    ModulePublicationReference reference =
        OntologyPublicationSupport.metadataModuleReference(
            (ObjectNode) base.get("catalogCheckpoint"));
    if (!(reference.address() instanceof AnalysisStepModuleAddress baseAddress)) {
      throw invalid("ONTOLOGY_REFINEMENT_SOURCE_BASIS_INVALID");
    }
    PersistedAnalysisRunRequest savedBase =
        RunStoreBootstrap.reopenPersistedAnalysisRunRequest(store, baseAddress.runId());
    AnalysisRunRequest baseRequest = savedBase.request();
    AnalysisRunOutput savedBaseOutput =
        RunStoreBootstrap.reopenAnalysisRunOutput(store, baseAddress.runId())
            .orElseThrow(() -> invalid("ONTOLOGY_REFINEMENT_SOURCE_BASIS_INVALID"));
    if (savedBaseOutput.ontologyOutput() == null
        || savedBaseOutput.ontologyOutput().kind() != OntologyRunOutput.Kind.ONTOLOGY_SCOPED_CATALOG
        || !reference.equals(savedBaseOutput.ontologyOutput().catalogCheckpoint())
        || savedBase.analysisRun().lifecycleState() != AnalysisRunLifecycleState.FINISHED
        || baseRequest.requestKind() != AnalysisRunRequest.RequestKind.ONTOLOGY_ANALYSIS
        || !sourceBasis.equals(baseRequest.selectedSourceBasis())
        || baseRequest.ontologyInputs().operation() != OntologyRunInputs.Operation.CATALOG
        || baseRequest.ontologyInputs().firstRoundCheckpoint() != null
        || !Objects.equals(
            inputs.navigationPublication(), baseRequest.ontologyInputs().navigationPublication())
        || !Objects.equals(
            inputs.persistencePublication(), baseRequest.ontologyInputs().persistencePublication())
        || !Objects.equals(inputs.scopeSelection(), baseRequest.ontologyInputs().scopeSelection())
        || !inputs.profile().equals(baseRequest.ontologyInputs().profile())
        || !inputs.evidenceInput().equals(baseRequest.ontologyInputs().evidenceInput())
        || !inputs.selectedTaskRefs().equals(baseRequest.ontologyInputs().selectedTaskRefs())
        || !inputs
            .manifestFingerprint()
            .equals(baseRequest.ontologyInputs().manifestFingerprint())) {
      throw invalid("ONTOLOGY_REFINEMENT_SOURCE_BASIS_INVALID");
    }
    var reader = new OntologyCheckpointReader(context.refinementBaseModules(), steps, null, scopedProjectionVerifier);
    var verified = reader.reopenScopedCatalog(reference, sourceBasis);
    var selection = verified.verifiedScopedSelection();
    OntologyUseKind kind = inputs.scopeSelection().readingKind();
    if (selection == null
        || (kind != null
            && kind != OntologyUseKind.REFERENCE
            && kind != OntologyUseKind.BUSINESS_BINDING)
        || !Objects.equals(kind, selection.readingKind())
        || !verified.prerequisiteRuns().equals(inputs.scopeSelection().prerequisiteRuns())
        || !selection.scopeReceiptSha256().equals(inputs.scopeSelection().receiptSha256())
        || !selection.finalTaskRefs().equals(input.scope().taskRefs())
        || !inputs.selectedTaskRefs().equals(Set.copyOf(selection.finalTaskRefs()))
        || !verified.evidencePublication().equals(inputs.evidenceInput().step05Reference())
        || !verified.manifest().oldManifestFingerprint().equals(inputs.manifestFingerprint())
        || !verified.publishedOutcomes().stream()
            .map(OntologyUsePublishedOutcome::taskRef)
            .sorted()
            .toList()
            .equals(selection.stageTaskRefs())
        || verified.publishedOutcomes().stream()
            .anyMatch(
                outcome ->
                    outcome.kind() == OntologyUseKind.LOCAL
                        || outcome.kind() != verified.manifest().task(outcome.taskRef()).kind()
                        || (kind != null && outcome.kind() != kind))
        || !OntologyRefinementInput.readScopedCatalog(verified, input.scope(), input.budget())
            .toJson()
            .equals(wire)) {
      throw invalid("ONTOLOGY_REFINEMENT_SOURCE_BASIS_INVALID");
    }
    boolean executionComplete =
        verified.publishedOutcomes().stream()
            .allMatch(
                outcome -> outcome.status() != OntologyUseJobOutcome.Status.UNCERTAIN_STARTED);
    boolean contractComplete =
        verified.publishedOutcomes().stream()
            .allMatch(OntologyUsePublishedOutcome::contractComplete);
    boolean originalScopeComplete;
    if (kind == null) {
      Map<String, OntologyUsePublishedOutcome> locals = new LinkedHashMap<>();
      for (var prior : verified.verifiedPrerequisites()) {
        for (var outcome : prior.publishedOutcomes()) {
          if (outcome.kind() == OntologyUseKind.LOCAL
              && locals.putIfAbsent(outcome.taskRef(), outcome) != null)
            throw invalid("ONTOLOGY_REFINEMENT_SOURCE_BASIS_INVALID");
        }
      }
      originalScopeComplete =
          verified.manifest().tasks().stream()
                  .map(UseTaskManifest.Task::taskRef)
                  .sorted()
                  .toList()
                  .equals(selection.finalTaskRefs())
              && selection.finalTaskRefs().stream()
                  .filter(ref -> verified.manifest().task(ref).kind() == OntologyUseKind.LOCAL)
                  .allMatch(
                      ref -> {
                        var local = locals.get(ref);
                        return local != null
                            && local.contractComplete()
                            && (local.status() == OntologyUseJobOutcome.Status.SUCCEEDED
                                || local.status() == OntologyUseJobOutcome.Status.REUSED);
                      });
    } else {
      originalScopeComplete =
          verified.manifest().tasks().stream()
              .filter(task -> task.kind() == kind)
              .map(UseTaskManifest.Task::taskRef)
              .sorted()
              .toList()
              .equals(selection.stageTaskRefs());
    }
    ScopedRefinementReadings readings =
        context.hasRecordCorrectionPolicy()
            ? executeScopedProtectedCorrection(executionRequest, inputs, context, input)
            : executeScopedRefinementReadings(executionRequest, inputs, context);
    executionComplete = executionComplete && readings.executionComplete();
    contractComplete = contractComplete && readings.contractComplete();
    boolean requiredScopeComplete = originalScopeComplete && executionComplete && contractComplete;
    OntologyCatalogPublisher publisher =
        new OntologyCatalogPublisher(
            context.refinementBaseModules(), steps, modules, outputControls, null, scopedProjectionVerifier);
    OntologyPublication publication =
        context.businessView() != null
            ? publisher.publishBusinessView(
                executionRequest.runId(),
                outputControls,
                input,
                context.businessView(),
                readings.executionComplete(),
                readings.contractComplete())
            : context.hasRecordCorrectionPolicy()
                ? publisher.publishScopedProtectedRefined(
                    executionRequest.runId(),
                    outputControls,
                    input,
                    readings.catalog(),
                    readings.executionComplete(),
                    readings.contractComplete(),
                    context.recordCorrectionPolicy(),
                    context.scopedProtectedOriginal(),
                    readings.protectedPatchResultStore(),
                    readings.protectedPatchResult())
                : context.scopedV2Material()
                ? publisher.publishScopedRefinedV2(
                    executionRequest.runId(), outputControls, input, readings.catalog(),
                    readings.executionComplete(), readings.contractComplete(), readings.readingEvidence())
                : publisher.publishScopedRefined(
                    executionRequest.runId(),
                    outputControls,
                    input,
                    readings.catalog(),
                    readings.executionComplete(),
                    readings.contractComplete());
    return AnalysisRunOutput.ontology(
        new OntologyRunOutput(
            OntologyRunOutput.Kind.ONTOLOGY_SCOPED_CATALOG,
            null,
            publication.checkpoint(),
            inputs.evidenceInput().step05Reference(),
            sourceBasis,
            inputs.manifestFingerprint(),
            executionComplete,
            contractComplete,
            requiredScopeComplete,
            contractComplete ? "CANDIDATE_UNREVIEWED" : "CONTRACT_INVALID"));
  }

  private AnalysisRunOutput executeRefinement(
      AnalysisStepExecutionRequest executionRequest,
      OntologyRunInputs inputs,
      SelectedSourceBasis sourceBasis,
      ArtifactControls outputControls) {
    OntologyRefinementExecutionContext context = refinementExecutionContext;
    OntologyRefinementInput input = context.input();
    ObjectNode inputWire = input.toJson();
    if (context.protectedByTarget() != null)
      return executeProtectedByTarget(executionRequest, inputs, sourceBasis, outputControls, context);
    if (context.nativeAdoption() != null) {
      if (!context.tasks().isEmpty() || inputs.operation() != OntologyRunInputs.Operation.CATALOG
          || inputs.scopeSelection() == null || context.nativeAdoptionVerifier() == null) {
        throw invalid("ONTOLOGY_REFINEMENT_EXECUTION_REQUEST_INVALID");
      }
      ModulePublicationReference base = OntologyPublicationSupport.metadataModuleReference(
          (ObjectNode) inputWire.path("baseCheckpoint").path("catalogCheckpoint"));
      AnalysisStepModuleAddress address = (AnalysisStepModuleAddress) base.address();
      OntologyRunOutput prior = RunStoreBootstrap.reopenAnalysisRunOutput(store, address.runId())
          .orElseThrow(() -> invalid("ONTOLOGY_REFINEMENT_SOURCE_BASIS_INVALID")).ontologyOutput();
      if (prior == null || !base.equals(prior.catalogCheckpoint()) || !sourceBasis.equals(prior.sourceBasis()))
        throw invalid("ONTOLOGY_REFINEMENT_SOURCE_BASIS_INVALID");
      OntologyRunOutput inherited = context.nativeAdoptionVerifier().verify(context.nativeAdoption()).originalOutput();
      OntologyPublication publication = new OntologyCatalogPublisher(context.refinementBaseModules(), steps, modules, outputControls)
          .publishNativeRelationAdoption(executionRequest.runId(), outputControls,
              context.nativeAdoption(), context.nativeAdoptionVerifier());
      return AnalysisRunOutput.ontology(new OntologyRunOutput(OntologyRunOutput.Kind.ONTOLOGY_SCOPED_CATALOG,
          null, publication.checkpoint(), inputs.evidenceInput().step05Reference(), sourceBasis,
          inputs.manifestFingerprint(), inherited.executionComplete(), inherited.contractComplete(),
          inherited.requiredScopeComplete(), inherited.semanticReviewState()));
    }
    if (OntologyRefinementInput.VERSION_V2.equals(inputWire.path("schemaVersion").asText())
        && "ontology-refinement-scoped-base-v2"
            .equals(inputWire.path("baseCheckpoint").path("schemaVersion").asText())) {
      return executeScopedCatalogRefinement(
          executionRequest, inputs, sourceBasis, outputControls, context, input);
    }
    boolean scoped =
        OntologyRefinementInput.VERSION_V2.equals(inputWire.path("schemaVersion").asText())
            && "ontology-refinement-scoped-base-v1"
                .equals(inputWire.path("baseCheckpoint").path("schemaVersion").asText());
    if (scoped) {
      if (inputs.operation() != OntologyRunInputs.Operation.CATALOG
          || inputs.firstRoundCheckpoint() != null
          || executionRequest.intent() != AnalysisExecutionIntent.CONSOLIDATE_SCOPED_ONTOLOGY
          || inputs.scopeSelection() == null
          || inputs.scopeSelection().readingKind() != OntologyUseKind.COMPUTATION
          || !inputs.scopeSelection().prerequisiteRuns().isEmpty()
          || (!context.tasks().isEmpty() && context.scopedReadingBudgetProof() == null)
          || context.reviewedSupplement() != null
          || context.hasRecordCorrectionPolicy()
          || context.verifiedRefinementBase() != null) {
        throw invalid("ONTOLOGY_REFINEMENT_EXECUTION_REQUEST_INVALID");
      }
      ObjectNode base = (ObjectNode) inputWire.get("baseCheckpoint");
      ModulePublicationReference baseReference =
          OntologyPublicationSupport.metadataModuleReference(
              (ObjectNode) base.get("catalogCheckpoint"));
      var verified =
          new OntologyCheckpointReader(context.refinementBaseModules(), steps, null, scopedProjectionVerifier)
              .reopenScopedComputation(baseReference, sourceBasis);
      var selection = verified.verifiedScopedSelection();
      if (selection == null
          || selection.readingKind() != OntologyUseKind.COMPUTATION
          || !selection.scopeReceiptSha256().equals(inputs.scopeSelection().receiptSha256())
          || !selection.scopeReceiptSha256().equals(base.path("scopeReceiptSha256").asText())
          || !selection.finalTaskRefs().equals(input.scope().taskRefs())
          || !inputs.selectedTaskRefs().equals(Set.copyOf(selection.finalTaskRefs()))
          || !verified.evidencePublication().equals(inputs.evidenceInput().step05Reference())
          || !OntologyPublicationSupport.metadataNode(verified.evidencePublication())
              .equals(base.get("evidencePublication"))
          || !verified.manifest().oldManifestFingerprint().equals(inputs.manifestFingerprint())
          || !sourceBasis.equals(
              OntologyPublicationSupport.metadataValue(
                  input.sourceBasis(), SelectedSourceBasis.class))) {
        throw invalid("ONTOLOGY_REFINEMENT_SOURCE_BASIS_INVALID");
      }
      boolean executionComplete =
          verified.publishedOutcomes().stream()
              .allMatch(
                  outcome -> outcome.status() != OntologyUseJobOutcome.Status.UNCERTAIN_STARTED);
      boolean contractComplete =
          verified.publishedOutcomes().stream()
              .allMatch(OntologyUsePublishedOutcome::contractComplete);
      List<String> allRefs =
          verified.manifest().tasks().stream()
              .filter(task -> task.kind() == OntologyUseKind.COMPUTATION)
              .map(UseTaskManifest.Task::taskRef)
              .sorted()
              .toList();
      List<String> actualRefs =
          verified.publishedOutcomes().stream()
              .map(OntologyUsePublishedOutcome::taskRef)
              .sorted()
              .toList();
      ScopedRefinementReadings readings =
          executeScopedRefinementReadings(executionRequest, inputs, context);
      executionComplete = executionComplete && readings.executionComplete();
      contractComplete = contractComplete && readings.contractComplete();
      boolean requiredScopeComplete =
          allRefs.equals(actualRefs) && executionComplete && contractComplete;
      OntologyRefinementInput.EffectiveCatalog effective = readings.catalog();
      OntologyCatalogPublisher publisher =
          new OntologyCatalogPublisher(
              context.refinementBaseModules(), steps, modules, outputControls, null, scopedProjectionVerifier);
      OntologyPublication publication =
          context.businessView() != null
              ? publisher.publishBusinessView(
                  executionRequest.runId(),
                  outputControls,
                  input,
                  context.businessView(),
                  readings.executionComplete(),
                  readings.contractComplete())
              : publisher.publishScopedRefined(
                  executionRequest.runId(),
                  outputControls,
                  input,
                  effective,
                  readings.executionComplete(),
                  readings.contractComplete());
      return AnalysisRunOutput.ontology(
          new OntologyRunOutput(
              OntologyRunOutput.Kind.ONTOLOGY_SCOPED_CATALOG,
              null,
              publication.checkpoint(),
              inputs.evidenceInput().step05Reference(),
              sourceBasis,
              inputs.manifestFingerprint(),
              executionComplete,
              contractComplete,
              requiredScopeComplete,
              contractComplete ? "CANDIDATE_UNREVIEWED" : "CONTRACT_INVALID"));
    }
    if (inputs.operation() != OntologyRunInputs.Operation.CATALOG
        || inputs.firstRoundCheckpoint() == null
        || executionRequest.intent() != AnalysisExecutionIntent.CONSOLIDATE_ONTOLOGY) {
      throw invalid("ONTOLOGY_REFINEMENT_EXECUTION_REQUEST_INVALID");
    }
    SelectedSourceBasis refinementBasis;
    try {
      refinementBasis =
          OntologyPublicationSupport.metadataValue(input.sourceBasis(), SelectedSourceBasis.class);
    } catch (IllegalArgumentException invalid) {
      throw invalid("ONTOLOGY_REFINEMENT_SOURCE_BASIS_INVALID");
    }
    if (!sourceBasis.equals(refinementBasis)) {
      throw invalid("ONTOLOGY_REFINEMENT_SOURCE_BASIS_INVALID");
    }
    OntologyRefinementInput.EffectiveCatalog baseline = context.baselineEffectiveCatalog();
    OntologyReviewedSupplement reviewedSupplement = context.reviewedSupplement();
    if (reviewedSupplement != null) {
      baseline = reviewedSupplement.apply(baseline);
    }
    OntologyRefinementInput.EffectiveCatalog effectiveCatalog;
    if (context.requiresProvider() || context.hasRecordCorrectionPolicy()) {
      List<OntologyRefinementInput.PreparedRead> prepared = context.preparedReads();
      ModelJobExecutionConfiguration configuration =
          requireConfiguration(executionRequest.runId(), inputs.profile());
      var binding = configuration.binding("ontologyEntryPair", 0);
      Map<String, Integer> caps = new LinkedHashMap<>();
      configuration
          .providers()
          .forEach(
              (key, provider) ->
                  caps.put(
                      key,
                      Math.min(provider.maxConcurrentJobs(), input.budget().maxConcurrency())));
      BoundedModelJobExecutor executor =
          new BoundedModelJobExecutor(
              Math.min(configuration.maxConcurrentJobs(), input.budget().maxConcurrency()), caps);
      PrivateModelJobResultStore resultStore =
          new PrivateModelJobResultStore(
              configuration.journalDirectory(), executionRequest.runId(), "ontology-refinement");
      OntologyBusinessRefiner refiner = new OntologyBusinessRefiner(binding, executor, resultStore);
      List<OntologyRefinementInput.ReadingResult> results =
          new ArrayList<>(
              prepared.isEmpty()
                  ? List.of()
                  : refiner.execute(input, prepared, context.exactReuses()));
      OntologyRecordCorrectionLoop.Batch correctionBatch = null;
      if (context.hasRecordCorrectionPolicy()) {
        // History is audited as private typed correction state. It is deliberately not appended
        // to this result list: already-adopted historical PATCH bodies must not be overlaid a
        // second time on the current reviewed baseline.
        OntologyRecordCorrectionLoop loop = new OntologyRecordCorrectionLoop(resultStore);
        correctionBatch =
            loop.begin(
                input,
                context.recordCorrectionPolicy(),
                context.recordCorrectionSourceTexts(),
                results);
        // Each finite recipe carries its physical round. The bound makes an accidental fourth
        // transition a fail-closed programming error rather than an unbounded retry mechanism.
        for (int dispatches = 0; !correctionBatch.preparedReads().isEmpty(); dispatches++) {
          if (dispatches >= 3) {
            throw invalid("ONTOLOGY_RECORD_CORRECTION_ROUND_LIMIT_EXCEEDED");
          }
          List<OntologyRefinementInput.ReadingResult> patchResults =
              refiner.execute(
                  input,
                  correctionBatch.preparedReads(),
                  correctionBatch.exactReuses(),
                  correctionBatch.recordCorrectionAttempts());
          results.addAll(patchResults);
          correctionBatch = loop.advance(correctionBatch, patchResults);
        }
      }
      effectiveCatalog =
          appendActualRawArtifacts(
              OntologyRefinementOverlay.apply(input, baseline, results), resultStore, results);
      if (correctionBatch != null) {
        effectiveCatalog = appendRecordCorrectionReceipt(effectiveCatalog, correctionBatch);
      }
    } else {
      effectiveCatalog = OntologyRefinementOverlay.apply(input, baseline, List.of());
    }
    OntologyCatalogPublisher publisher =
        new OntologyCatalogPublisher(
            context.refinementBaseModules(), steps, modules, outputControls, null, scopedProjectionVerifier);
    OntologyPublication publication =
        context.verifiedRefinementBase() == null
            ? publisher.publishRefined(
                executionRequest.runId(), outputControls, input, effectiveCatalog)
            : publisher.publishRefined(
                executionRequest.runId(),
                outputControls,
                input,
                effectiveCatalog,
                context.verifiedRefinementBase());
    return AnalysisRunOutput.ontology(
        new OntologyRunOutput(
            OntologyRunOutput.Kind.ONTOLOGY_CATALOG,
            inputs.firstRoundCheckpoint(),
            publication.checkpoint(),
            inputs.evidenceInput().step05Reference(),
            sourceBasis,
            inputs.manifestFingerprint(),
            true,
            false,
            true,
            "CANDIDATE_UNREVIEWED"));
  }

  private AnalysisRunOutput executeProtectedByTarget(
      AnalysisStepExecutionRequest request, OntologyRunInputs inputs, SelectedSourceBasis basis,
      ArtifactControls controls, OntologyRefinementExecutionContext context) {
    var protectedContext = context.protectedByTarget();
    if (protectedContext == null || !context.tasks().isEmpty()
        || context.scopedReadingBudgetProof() == null
        || inputs.operation() != OntologyRunInputs.Operation.CATALOG
        || inputs.scopeSelection() == null) throw invalid("ONTOLOGY_PROTECTED_CORRECTION_BINDING_INVALID");
    var config = requireConfiguration(request.runId(), inputs.profile());
    var binding = config.binding("ontologyEntryPair", 0);
    Map<String, Integer> caps = new LinkedHashMap<>();
    config.providers().forEach((key, provider) -> caps.put(key,
        Math.min(provider.maxConcurrentJobs(), context.input().budget().maxConcurrency())));
    var executor = new BoundedModelJobExecutor(
        Math.min(config.maxConcurrentJobs(), context.input().budget().maxConcurrency()), caps);
    var results = new PrivateModelJobResultStore(config.journalDirectory(), request.runId(), "ontology-refinement");
    var loop = new OntologyRecordCorrectionLoop(results);
    var history = protectedContext.verifier().verifyHistory();
    var batch = loop.beginForV8ProtectedOriginal(context.input(), protectedContext.policy(),
        protectedContext.sourceTexts(), protectedContext.original(), history);
    if (batch.preparedReads().size() != 1 || batch.recordCorrectionAttempts().size() != 1)
      throw invalid("ONTOLOGY_PROTECTED_CORRECTION_PATCH_NOT_UNIQUE");
    var refiner = new OntologyBusinessRefiner(binding, executor, results);
    var budget = scopedRefinementReadingBudget(config, request.runId(), context.scopedReadingBudgetProof());
    var readings = refiner.executeScopedFast(context.input(), batch.preparedReads(), batch.exactReuses(),
        batch.recordCorrectionAttempts(), budget);
    if (readings.size() != 1) throw invalid("ONTOLOGY_PROTECTED_CORRECTION_PATCH_NOT_UNIQUE");
    var patch = loop.verifyV8EffectivePatch(request.runId(), protectedContext.policy(),
        protectedContext.original(), protectedContext.policy().targets().get(0).recipes().get(history.nextRound() - 1),
        protectedContext.sourceTexts());
    ObjectNode receipt = com.fasterxml.jackson.databind.node.JsonNodeFactory.instance.objectNode();
    receipt.put("schemaVersion", "ontology-protected-by-target-receipt-v1");
    receipt.set("retainedParentCheckpoint", protectedContext.retainedParentWire());
    receipt.set("policy", protectedContext.policy().toJson());
    receipt.put("patchRunId", request.runId().value());
    receipt.set("patchResult", patch.result().toJson());
    receipt.put("patchStartedSha256", patch.startedSha256());
    receipt.put("patchOutcomeSha256", patch.outcomeSha256());
    receipt.put("patchRawSha256", patch.rawSha256());
    var verified = protectedContext.verifier().verify(receipt);
    OntologyRunOutput inherited = verified.originalOutput();
    if (!basis.equals(inherited.sourceBasis()) || !inputs.manifestFingerprint().equals(inherited.manifestFingerprint())
        || !inputs.evidenceInput().step05Reference().equals(inherited.evidencePublication()))
      throw invalid("ONTOLOGY_PROTECTED_CORRECTION_BINDING_INVALID");
    var publication = new OntologyCatalogPublisher(context.refinementBaseModules(), steps, modules, controls)
        .publishProtectedByTarget(request.runId(), controls, receipt, protectedContext.verifier());
    return AnalysisRunOutput.ontology(new OntologyRunOutput(OntologyRunOutput.Kind.ONTOLOGY_SCOPED_CATALOG,
        null, publication.checkpoint(), inherited.evidencePublication(), basis, inputs.manifestFingerprint(),
        inherited.executionComplete(), inherited.contractComplete(), inherited.requiredScopeComplete(),
        inherited.semanticReviewState()));
  }

  /**
   * Executes the one v3-only protected PATCH against the authenticated saved BUILD response. The
   * baseline is the already authenticated complete v5 effective catalog; this path never
   * reconstructs a v4 approximation and never re-submits the BUILD task.
   */
  private ScopedRefinementReadings executeScopedProtectedCorrection(
      AnalysisStepExecutionRequest executionRequest,
      OntologyRunInputs inputs,
      OntologyRefinementExecutionContext context,
      OntologyRefinementInput input) {
    OntologyRefinementExecutionContext.ScopedProtectedOriginal protectedOriginal =
        context.scopedProtectedOriginal();
    OntologyRecordCorrectionPolicy policy = context.recordCorrectionPolicy();
    requireScopedProtectedCorrectionBinding(context, input, policy, protectedOriginal);
    ModelJobExecutionConfiguration configuration =
        requireConfiguration(executionRequest.runId(), inputs.profile());
    var binding = configuration.binding("ontologyEntryPair", 0);
    Map<String, Integer> caps = new LinkedHashMap<>();
    configuration
        .providers()
        .forEach(
            (key, provider) ->
                caps.put(
                    key, Math.min(provider.maxConcurrentJobs(), input.budget().maxConcurrency())));
    BoundedModelJobExecutor executor =
        new BoundedModelJobExecutor(
            Math.min(configuration.maxConcurrentJobs(), input.budget().maxConcurrency()), caps);
    PrivateModelJobResultStore resultStore =
        new PrivateModelJobResultStore(
            configuration.journalDirectory(), executionRequest.runId(), "ontology-refinement");
    OntologyBusinessRefiner refiner = new OntologyBusinessRefiner(binding, executor, resultStore);
    var budgetBinding =
        scopedRefinementReadingBudget(
            configuration, executionRequest.runId(), context.scopedReadingBudgetProof());
    OntologyRecordCorrectionLoop loop = new OntologyRecordCorrectionLoop(resultStore);
    OntologyRecordCorrectionLoop.Batch batch =
        loop.beginForScopedGeneratedOriginal(
            input, policy, context.recordCorrectionSourceTexts(), protectedOriginal);
    if (batch.preparedReads().size() != 1 || batch.recordCorrectionAttempts().size() != 1) {
      throw invalid("ONTOLOGY_PROTECTED_CORRECTION_PATCH_NOT_UNIQUE");
    }
    List<OntologyRefinementInput.ReadingResult> patchResults =
        refiner.execute(
            input,
            batch.preparedReads(),
            batch.exactReuses(),
            batch.recordCorrectionAttempts(),
            budgetBinding);
    if (patchResults.size() != 1) {
      throw invalid("ONTOLOGY_PROTECTED_CORRECTION_PATCH_NOT_UNIQUE");
    }
    OntologyRecordCorrectionLoop.Batch finished = loop.advance(batch, patchResults);
    if (!finished.preparedReads().isEmpty()) {
      throw invalid("ONTOLOGY_RECORD_CORRECTION_ROUND_LIMIT_EXCEEDED");
    }
    OntologyRefinementInput.EffectiveCatalog effective =
        OntologyRefinementOverlay.apply(
            input, protectedOriginal.priorEffectiveCatalog(), patchResults);
    effective = appendActualRawArtifacts(effective, resultStore, patchResults);
    effective = appendRecordCorrectionReceipt(effective, finished);
    ObjectNode outcome = patchResults.get(0).toJson();
    ObjectNode metadata = outcome.path("metadata") instanceof ObjectNode value ? value : null;
    boolean executionComplete =
        metadata != null
            && metadata.path("requestStarted").asBoolean(false)
            && metadata.path("requestEnded").asBoolean(false);
    boolean contractComplete =
        metadata != null
            && outcome.path("response").isObject()
            && metadata.path("structureValid").asBoolean(false);
    return new ScopedRefinementReadings(
        effective, executionComplete, contractComplete, resultStore, patchResults.get(0), Map.of());
  }

  /** Rechecks the compact execution handoff before a Provider may observe the protected packet. */
  private static void requireScopedProtectedCorrectionBinding(
      OntologyRefinementExecutionContext context,
      OntologyRefinementInput input,
      OntologyRecordCorrectionPolicy policy,
      OntologyRefinementExecutionContext.ScopedProtectedOriginal protectedOriginal) {
    if (policy == null
        || protectedOriginal == null
        || !OntologyRecordCorrectionPolicy.VERSION_V3.equals(policy.schemaVersion())
        || !context.tasks().isEmpty()
        || context.scopedReadingBudgetProof() == null
        || policy.targets().size() != 1) {
      throw invalid("ONTOLOGY_PROTECTED_CORRECTION_BINDING_INVALID");
    }
    OntologyRecordCorrectionPolicy.Target target = policy.targets().get(0);
    OntologyRecordCorrectionPolicy.OriginalBuildReceipt receipt = target.originalBuildReceipt();
    if (receipt == null
        || !receipt.priorV5Checkpoint().equals(protectedOriginal.priorV5Checkpoint())
        || !receipt
            .taskKey()
            .equals(protectedOriginal.originalReading().toJson().path("taskKey").asText())) {
      throw invalid("ONTOLOGY_PROTECTED_CORRECTION_BINDING_INVALID");
    }
    ObjectNode inputWire = input.toJson();
    SelectedSourceBasis inputBasis =
        OntologyPublicationSupport.metadataValue(input.sourceBasis(), SelectedSourceBasis.class);
    ObjectNode prior = protectedOriginal.priorEffectiveCatalog().toJson();
    if (!inputWire.path("sourceBasis").equals(prior.path("sourceBasis"))
        || !inputWire.path("scope").equals(prior.path("scope"))
        || !inputWire.path("baseCheckpoint").equals(prior.path("baseCheckpoint"))
        || !policy.sourceBasisKey().equals(OntologyPublicationSupport.sourceKeyFor(inputBasis))
        || !protectedOriginal.priorV5Checkpoint().equals(receipt.priorV5Checkpoint())) {
      throw invalid("ONTOLOGY_PROTECTED_CORRECTION_BINDING_INVALID");
    }
  }

  private ScopedRefinementReadings executeScopedRefinementReadings(
      AnalysisStepExecutionRequest executionRequest,
      OntologyRunInputs inputs,
      OntologyRefinementExecutionContext context) {
    OntologyRefinementInput input = context.input();
    if ((context.scopedFastMaterial() || context.requiresProvider())
        && context.scopedReadingBudgetProof() == null) {
      throw invalid("ONTOLOGY_SCOPED_CONTEXT_INVALID");
    }
    if (!context.requiresProvider())
      return new ScopedRefinementReadings(
          OntologyRefinementOverlay.apply(input, List.of()), true, true);
    List<OntologyRefinementInput.PreparedRead> prepared = context.preparedReads();
    ModelJobExecutionConfiguration configuration =
        requireConfiguration(executionRequest.runId(), inputs.profile());
    var binding = configuration.binding("ontologyEntryPair", 0);
    Map<String, Integer> caps = new LinkedHashMap<>();
    configuration
        .providers()
        .forEach(
            (key, provider) ->
                caps.put(
                    key, Math.min(provider.maxConcurrentJobs(), input.budget().maxConcurrency())));
    BoundedModelJobExecutor executor =
        new BoundedModelJobExecutor(
            Math.min(configuration.maxConcurrentJobs(), input.budget().maxConcurrency()), caps);
    PrivateModelJobResultStore resultStore =
        new PrivateModelJobResultStore(
            configuration.journalDirectory(), executionRequest.runId(), "ontology-refinement");
    OntologyBusinessRefiner refiner = new OntologyBusinessRefiner(binding, executor, resultStore);
    var budgetBinding =
        scopedRefinementReadingBudget(
            configuration, executionRequest.runId(), context.scopedReadingBudgetProof());
    List<OntologyRefinementInput.ReadingResult> results =
        context.scopedFastMaterial()
            ? refiner.executeScopedFast(input, prepared, context.exactReuses(), budgetBinding)
            : refiner.execute(input, prepared, context.exactReuses(), Map.of(), budgetBinding);
    boolean executionComplete =
        results.stream()
            .allMatch(
                result -> {
                  JsonNode metadata = result.toJson().path("metadata");
                  return !metadata.path("requestStarted").asBoolean(false)
                      || metadata.path("requestEnded").asBoolean(false);
                });
    boolean contractComplete =
        results.stream()
            .allMatch(
                result -> {
                  JsonNode reading = result.toJson();
                  JsonNode structureValid = reading.path("metadata").path("structureValid");
                  return reading.path("response").isObject()
                      && structureValid.isBoolean()
                      && structureValid.booleanValue();
                });
    return new ScopedRefinementReadings(
        appendActualRawArtifacts(
            OntologyRefinementOverlay.apply(input, results), resultStore, results),
        executionComplete,
        contractComplete,
        context.scopedV2Material() ? refinementReadingEvidence(context, results, resultStore) : Map.of());
  }

  private static Map<String, ObjectNode> refinementReadingEvidence(
      OntologyRefinementExecutionContext context,
      List<OntologyRefinementInput.ReadingResult> results,
      PrivateModelJobResultStore resultStore) {
    Map<String, OntologyRefinementInput.Task> tasks = new LinkedHashMap<>();
    for (var task : context.tasks()) tasks.put(task.task().path("taskKey").asText(), task);
    Map<String, ObjectNode> evidence = new LinkedHashMap<>();
    for (var result : results) {
      ObjectNode reading = result.toJson();
      String key = reading.path("taskKey").asText();
      var task = tasks.get(key);
      if (task == null || evidence.containsKey(key)) throw invalid("ONTOLOGY_REFINEMENT_READING_RESULT_INVALID");
      ObjectNode row = JsonNodeFactory.instance.objectNode();
      row.put("schemaVersion", "ontology-refinement-reading-evidence-v2");
      row.put("taskKey", key);
      row.put("sequence", evidence.size());
      row.set("actualInput", task.verifiedActualInput());
      row.set("readingResult", reading);
      var capture = resultStore.readOntologyRaw(key).orElse(null);
      if (capture != null && capture.status() == StructuredModelRawCapture.Status.COMPLETE
          && capture.capturedUtf8() != null)
        row.put("rawSha256", OntologyPublicationSupport.sha256Hex(capture.capturedUtf8().copyToByteArray()));
      else row.putNull("rawSha256");
      evidence.put(key, row);
    }
    return Map.copyOf(evidence);
  }

  private PrivateModelJobResultStore.ReadingBudgetBinding scopedRefinementReadingBudget(
      ModelJobExecutionConfiguration configuration,
      AnalysisRunId runId,
      OntologyUseExecutionContext.ScopedReadingBudgetProof proof) {
    if (proof == null
        || !runId.equals(configuration.runId())
        || configuration.maxConcurrentJobs() != proof.maxConcurrency()
        || !configuration.binding("ontologyEntryPair", 0).quotaScope().equals(proof.quotaScope())) {
      throw invalid("ONTOLOGY_SCOPED_CONTEXT_INVALID");
    }
    try {
      Path journal = configuration.journalDirectory().toRealPath();
      if (!journal.equals(proof.journalDirectory().toRealPath())) {
        throw invalid("ONTOLOGY_SCOPED_CONTEXT_INVALID");
      }
      Path root = journal.resolve("ontology-reading-budgets-v2");
      Path cohort = root.resolve(proof.cohortId());
      if (Files.isSymbolicLink(root)
          || Files.isSymbolicLink(cohort)
          || !Files.isDirectory(root, LinkOption.NOFOLLOW_LINKS)
          || !Files.isDirectory(cohort, LinkOption.NOFOLLOW_LINKS)
          || !root.equals(root.toRealPath())
          || !cohort.equals(cohort.toRealPath())) {
        throw invalid("ONTOLOGY_SCOPED_CONTEXT_INVALID");
      }
      for (String file : List.of("reservation.lock", "initialization.json", "limits.json")) {
        if (Files.isSymbolicLink(cohort.resolve(file))
            || !Files.isRegularFile(cohort.resolve(file), LinkOption.NOFOLLOW_LINKS)) {
          throw invalid("ONTOLOGY_SCOPED_CONTEXT_INVALID");
        }
      }
      for (String directory : List.of("starts", "observed", "finished")) {
        if (Files.isSymbolicLink(cohort.resolve(directory))
            || !Files.isDirectory(cohort.resolve(directory), LinkOption.NOFOLLOW_LINKS)) {
          throw invalid("ONTOLOGY_SCOPED_CONTEXT_INVALID");
        }
      }
      var store =
          new PrivateModelJobResultStore(
              configuration.journalDirectory(), runId, "ontology-refinement");
      var actual =
          store.bindFrozenOntologyReadingBudget(
              proof.cohortId(), proof.sourceBasisSha256(),
              proof.completeGeneratedEntryIds(),
              proof.maxStarts(),
              proof.cohortMaxConcurrency());
      if (!actual.cohortId().equals(proof.cohortId())
          || !actual.sourceBasisSha256().equals(proof.sourceBasisSha256())
          || !actual.entryIds().equals(proof.completeGeneratedEntryIds())
          || actual.maxStarts() != proof.maxStarts()
          || actual.maxConcurrency() != proof.cohortMaxConcurrency()) {
        throw invalid("ONTOLOGY_SCOPED_CONTEXT_INVALID");
      }
      store.ontologyReadingBudget(actual);
      return actual;
    } catch (IOException | SecurityException invalidJournal) {
      throw invalid("ONTOLOGY_SCOPED_CONTEXT_INVALID");
    }
  }

  private record ScopedRefinementReadings(
      OntologyRefinementInput.EffectiveCatalog catalog,
      boolean executionComplete,
      boolean contractComplete,
      PrivateModelJobResultStore protectedPatchResultStore,
      OntologyRefinementInput.ReadingResult protectedPatchResult,
      Map<String, ObjectNode> readingEvidence) {
    private ScopedRefinementReadings(
        OntologyRefinementInput.EffectiveCatalog catalog, boolean executionComplete,
        boolean contractComplete, Map<String, ObjectNode> readingEvidence) {
      this(catalog, executionComplete, contractComplete, null, null, readingEvidence);
    }
    private ScopedRefinementReadings(
        OntologyRefinementInput.EffectiveCatalog catalog,
        boolean executionComplete,
        boolean contractComplete) {
      this(catalog, executionComplete, contractComplete, null, null, Map.of());
    }
  }

  /**
   * Carries each complete, newly captured response from the private job store into the published
   * effective catalog without changing or replacing inherited raw artifacts. Verified terminal
   * failures with incomplete captures retain their diagnostics without publishing partial raw.
   */
  private static OntologyRefinementInput.EffectiveCatalog appendActualRawArtifacts(
      OntologyRefinementInput.EffectiveCatalog catalog,
      PrivateModelJobResultStore resultStore,
      List<OntologyRefinementInput.ReadingResult> results) {
    ObjectNode effective = catalog.toJson();
    JsonNode rawNode = effective.get("rawArtifacts");
    if (!(rawNode instanceof ArrayNode rawArtifacts)) {
      throw invalid("ONTOLOGY_REFINEMENT_EFFECTIVE_RAW_ARTIFACTS_INVALID");
    }
    Set<String> identities = new LinkedHashSet<>();
    for (JsonNode value : rawArtifacts) {
      if (!(value instanceof ObjectNode raw)
          || !raw.path("taskRef").isTextual()
          || !raw.path("diagnostic").isTextual()
          || !raw.path("rawBytes").isTextual()) {
        throw invalid("ONTOLOGY_REFINEMENT_EFFECTIVE_RAW_ARTIFACTS_INVALID");
      }
      if (!identities.add(
          raw.path("taskRef").textValue() + "\u0000" + raw.path("diagnostic").textValue())) {
        throw invalid("ONTOLOGY_REFINEMENT_EFFECTIVE_RAW_ARTIFACTS_INVALID");
      }
    }
    for (OntologyRefinementInput.ReadingResult result : results) {
      ObjectNode reading = result.toJson();
      ObjectNode metadata = reading.path("metadata") instanceof ObjectNode value ? value : null;
      if (metadata == null || !metadata.path("requestStarted").isBoolean()) {
        throw invalid("ONTOLOGY_REFINEMENT_READING_RESULT_INVALID");
      }
      if (!metadata.path("requestStarted").booleanValue()) {
        continue;
      }
      String taskKey = reading.path("taskKey").asText();
      if (taskKey.isBlank()) {
        throw invalid("ONTOLOGY_REFINEMENT_READING_RESULT_INVALID");
      }
      StructuredModelRawCapture capture =
          resultStore
              .readOntologyRaw(taskKey)
              .orElseThrow(() -> invalid("ONTOLOGY_REFINEMENT_RAW_CAPTURE_MISSING"));
      if (!metadata.path("requestEnded").isBoolean()
          || !metadata.path("requestEnded").booleanValue()) {
        throw invalid("ONTOLOGY_REFINEMENT_RAW_CAPTURE_INCOMPLETE");
      }
      if (capture.status() != StructuredModelRawCapture.Status.COMPLETE
          || capture.capturedUtf8() == null) {
        if (!isVerifiedTerminalRawFailure(reading, metadata, capture, resultStore, taskKey)) {
          throw invalid("ONTOLOGY_REFINEMENT_RAW_CAPTURE_INCOMPLETE");
        }
        continue;
      }
      byte[] rawBytes = capture.capturedUtf8().copyToByteArray();
      String rawText = new String(rawBytes, StandardCharsets.UTF_8);
      if (!Arrays.equals(rawBytes, rawText.getBytes(StandardCharsets.UTF_8))) {
        throw invalid("ONTOLOGY_REFINEMENT_RAW_CAPTURE_NOT_UTF8");
      }
      String diagnostic = "ACTUAL_MODEL_RESPONSE_CAPTURED";
      if (!identities.add(taskKey + "\u0000" + diagnostic)) {
        throw invalid("ONTOLOGY_REFINEMENT_RAW_CAPTURE_DUPLICATE");
      }
      ObjectNode raw =
          rawArtifacts
              .addObject()
              .put("taskRef", taskKey)
              .put("diagnostic", diagnostic)
              .put("rawBytes", rawText);
      if (OntologyRefinementInput.EffectiveCatalog.VERSION_V2.equals(
          effective.path("schemaVersion").asText())) {
        for (JsonNode node : effective.path("projectionData").path("taskDispositions")) {
          if (taskKey.equals(node.path("taskRef").asText())) {
            ((ArrayNode) node.get("rawArtifacts")).add(raw.deepCopy());
          }
        }
      }
    }
    return new OntologyRefinementInput.EffectiveCatalog(effective);
  }

  private static boolean isVerifiedTerminalRawFailure(
      ObjectNode reading,
      ObjectNode metadata,
      StructuredModelRawCapture capture,
      PrivateModelJobResultStore resultStore,
      String taskKey) {
    JsonNode diagnostics = reading.path("diagnostics");
    JsonNode rawReceipt = reading.path("rawResponse");
    if (!reading.path("response").isNull()
        || !metadata.path("structureValid").isBoolean()
        || metadata.path("structureValid").booleanValue()
        || !metadata.path("rawCaptureStatus").isTextual()
        || !capture.status().name().equals(metadata.path("rawCaptureStatus").textValue())
        || !diagnostics.isArray()
        || diagnostics.isEmpty()
        || !rawReceipt.isObject()
        || !rawReceipt.path("status").isTextual()
        || !capture.status().name().equals(rawReceipt.path("status").textValue())
        || !rawReceipt.path("actualBytes").isIntegralNumber()
        || !rawReceipt.path("actualBytes").canConvertToLong()
        || rawReceipt.path("actualBytes").longValue() != capture.actualBytes()
        || !rawReceipt.path("retentionLimitBytes").isIntegralNumber()
        || !rawReceipt.path("retentionLimitBytes").canConvertToLong()
        || rawReceipt.path("retentionLimitBytes").longValue() != capture.retentionLimitBytes()) {
      return false;
    }
    for (JsonNode diagnostic : diagnostics) {
      if (!diagnostic.path("code").isTextual() || diagnostic.path("code").textValue().isBlank()) {
        return false;
      }
    }
    ObjectNode saved = resultStore.readOntologyOutcome(taskKey).orElse(null);
    if (saved == null) {
      return false;
    }
    CanonicalJsonCodec codec = new CanonicalJsonCodec();
    return Arrays.equals(
        codec.encodeCanonical(saved).copyToByteArray(),
        codec.encodeCanonical(reading).copyToByteArray());
  }

  /** Publishes the bounded mechanical state through the existing catalog/coverage hash path. */
  private static OntologyRefinementInput.EffectiveCatalog appendRecordCorrectionReceipt(
      OntologyRefinementInput.EffectiveCatalog catalog, OntologyRecordCorrectionLoop.Batch batch) {
    ObjectNode effective = catalog.toJson();
    if (!(effective.get("metadata") instanceof ObjectNode metadata)) {
      throw invalid("ONTOLOGY_RECORD_CORRECTION_METADATA_INVALID");
    }
    ObjectNode receipt = metadata.putObject("recordCorrectionLoop");
    receipt.put("schemaVersion", "ontology-record-correction-receipt-v1");
    ArrayNode issues = receipt.putArray("issues");
    for (OntologyRecordCorrectionLoop.Issue issue : batch.issues()) {
      issues
          .addObject()
          .put("stableIdentity", issue.stableIdentity())
          .put("recordPath", issue.recordPath())
          .put("code", issue.code())
          .put("detail", issue.detail());
    }
    ArrayNode states = receipt.putArray("states");
    for (OntologyRecordCorrectionLoop.TargetState state : batch.targetStates()) {
      states
          .addObject()
          .put("stableIdentity", state.stableIdentity())
          .put("state", state.state())
          .put("countedPhysicalStarts", state.countedPhysicalStarts())
          .put("occupiedAttemptSlots", state.occupiedAttemptSlots())
          .put("nextRound", state.nextRound());
    }
    return new OntologyRefinementInput.EffectiveCatalog(effective);
  }

  private AnalysisRunOutput executeUses(
      AnalysisStepExecutionRequest executionRequest,
      OntologyRunInputs inputs,
      SelectedSourceBasis sourceBasis,
      ArtifactControls outputControls,
      OntologyEvidenceCorpus loadedCorpus,
      List<AuthenticatedLocal> authenticatedLocals) {
    OntologyUseExecutionContext context = useExecutionContext;
    if (!loadedCorpus.sourceKey().equals(context.corpus().sourceKey())
        || !loadedCorpus.sourceKey().equals(context.materials().sourceKey())) {
      throw invalid("ONTOLOGY_USE_CONTEXT_SOURCE_KEY_INVALID");
    }
    UseTaskManifest manifest = context.manifest();
    if (!manifest.sourceKey().equals(loadedCorpus.sourceKey())
        || !inputs.manifestFingerprint().equals(manifest.oldManifestFingerprint())) {
      throw invalid("ONTOLOGY_USE_MANIFEST_BINDING_INVALID");
    }

    if (inputs.scopeSelection() != null) {
      return inputs.operation() == OntologyRunInputs.Operation.SINGLE
          ? executeScopedLocal(
              executionRequest.runId(), inputs, sourceBasis, outputControls, context)
          : inputs.scopeSelection().readingKind() == OntologyUseKind.REFERENCE
              ? executeScopedReference(
                  executionRequest.runId(),
                  inputs,
                  sourceBasis,
                  outputControls,
                  context,
                  authenticatedLocals)
              : inputs.scopeSelection().readingKind() == OntologyUseKind.BUSINESS_BINDING
                  ? executeScopedBusinessBinding(
                      executionRequest.runId(),
                      inputs,
                      sourceBasis,
                      outputControls,
                      context,
                      authenticatedLocals)
                  : isScopedMixedCatalog(inputs, context)
                      ? executeScopedMixedCatalog(
                          executionRequest.runId(),
                          inputs,
                          sourceBasis,
                          outputControls,
                          context,
                          authenticatedLocals)
                      : executeScopedComputation(
                          executionRequest.runId(), inputs, sourceBasis, outputControls, context);
    }

    return switch (inputs.operation()) {
      case SINGLE ->
          executeUseSingles(executionRequest.runId(), inputs, sourceBasis, outputControls, context);
      case CATALOG ->
          executeUseCatalog(executionRequest, inputs, sourceBasis, outputControls, context);
    };
  }

  private record AuthenticatedLocal(
      OntologyRunInputs.PrerequisiteRun prior, List<OntologyUsePublishedOutcome> outcomes) {}

  private List<AuthenticatedLocal> requireScopedContext(
      AnalysisRunId runId, OntologyRunInputs inputs, SelectedSourceBasis sourceBasis) {
    OntologyUseExecutionContext context = useExecutionContext;
    OntologyUseExecutionContext.ScopedBinding binding =
        context == null ? null : context.scopedBinding();
    if (inputs.scopeSelection() == null) {
      if (binding != null) throw invalid("ONTOLOGY_SCOPED_CONTEXT_INVALID");
      return List.of();
    }
    OntologyRunInputs.ScopedSelection scope = inputs.scopeSelection();
    boolean reference =
        inputs.operation() == OntologyRunInputs.Operation.CATALOG
            && scope.readingKind() == OntologyUseKind.REFERENCE;
    boolean businessBinding =
        inputs.operation() == OntologyRunInputs.Operation.CATALOG
            && scope.readingKind() == OntologyUseKind.BUSINESS_BINDING;
    boolean mixed = context != null && isScopedMixedCatalog(inputs, context);
    if (binding == null
        || binding.readingBudgetProof() == null
        || refinementExecutionContext != null
        || (inputs.operation() == OntologyRunInputs.Operation.SINGLE
            ? scope.readingKind() != null && scope.readingKind() != OntologyUseKind.LOCAL
            : scope.readingKind() != null
                && scope.readingKind() != OntologyUseKind.COMPUTATION
                && scope.readingKind() != OntologyUseKind.REFERENCE
                && scope.readingKind() != OntologyUseKind.BUSINESS_BINDING)
        || inputs.firstRoundCheckpoint() != null
        || context.firstUseCheckpoint() != null
        || scope.readingKind() != binding.readingKind()
        || ((reference || businessBinding || mixed)
            ? scope.prerequisiteRuns().isEmpty()
            : !scope.prerequisiteRuns().isEmpty())
        || !scope.receiptSha256().equals(binding.receiptSha256())
        || !scope.receiptSha256().equals(canonicalHash(binding.pageSelection().receipt()))
        || !binding.finalTaskRefs().equals(inputs.selectedTaskRefs().stream().sorted().toList())
        || !context.manifest().sourceKey().equals(OntologyEvidenceCorpus.sourceKeyFor(sourceBasis))
        || !context.manifest().oldManifestFingerprint().equals(inputs.manifestFingerprint())
        || !context.expandedSelection().stream()
            .map(UseTaskManifest.Task::taskRef)
            .sorted()
            .toList()
            .equals(binding.finalTaskRefs())) {
      throw invalid("ONTOLOGY_SCOPED_CONTEXT_INVALID");
    }
    try {
      var actual =
          OntologyTaskPlanner.selectFrontendUses(
              context.materials(),
              context.manifest(),
              Set.copyOf(binding.pageSelection().additionalEntryIds()));
      var proof = binding.readingBudgetProof();
      String sourceSha = canonicalHash(OntologyRuntimeCodec.encodeSelectedSourceBasis(sourceBasis));
      var rebound =
          new PrivateModelJobResultStore(
                  proof.journalDirectory(),
                  inputs.evidenceInput().expectedRunId(),
                  "ontology-single-entry")
              .bindFrozenOntologyReadingBudget(
                  proof.cohortId(), sourceSha,
                  actual.entryIds().stream().sorted().toList(),
                  proof.maxStarts(),
                  proof.cohortMaxConcurrency());
      if (!proof.journalDirectory().equals(proof.journalDirectory().toRealPath())
          || actual.hasBlockingGaps()
          || !actual.receipt().equals(binding.pageSelection().receipt())
          || !proof.sourceBasisSha256().equals(sourceSha)
          || !proof.completeGeneratedEntryIds().equals(actual.entryIds().stream().sorted().toList())
          || !proof.cohortId().equals(rebound.cohortId())
          || !proof.sourceBasisSha256().equals(rebound.sourceBasisSha256())
          || !proof.completeGeneratedEntryIds().equals(rebound.entryIds())
          || proof.maxStarts() != rebound.maxStarts()
          || proof.cohortMaxConcurrency() != rebound.maxConcurrency()
          || !proof
              .quotaScope()
              .equals(context.providerExecutionIdentity().path("quotaScope").asText())) {
        throw invalid("ONTOLOGY_SCOPED_CONTEXT_INVALID");
      }
      verifyFrozenScopedBudget(inputs, proof, binding.affectedTaskRefs(), context);
      Set<String> allowed =
          binding.explicitLegacyTaskRefs().isEmpty()
              ? null
              : context.manifest().expandLegacyRoots(binding.explicitLegacyTaskRefs()).stream()
                  .map(UseTaskManifest.Task::taskRef)
                  .collect(java.util.stream.Collectors.toSet());
      java.util.TreeSet<String> finalRefs = new java.util.TreeSet<>();
      java.util.ArrayDeque<String> pending = new java.util.ArrayDeque<>();
      for (String ref : actual.directTaskRefs()) {
        if ((allowed == null || allowed.contains(ref)) && finalRefs.add(ref)) pending.add(ref);
      }
      while (!pending.isEmpty()) {
        for (String ref : context.manifest().task(pending.removeFirst()).dependencyTaskRefs()) {
          if (finalRefs.add(ref)) pending.add(ref);
        }
      }
      List<UseTaskManifest.Task> selected =
          binding.finalTaskRefs().stream().map(context.manifest()::task).toList();
      OntologyUseKind stageKind =
          inputs.operation() == OntologyRunInputs.Operation.SINGLE
              ? OntologyUseKind.LOCAL
              : reference
                  ? OntologyUseKind.REFERENCE
                  : businessBinding
                      ? OntologyUseKind.BUSINESS_BINDING
                      : OntologyUseKind.COMPUTATION;
      if (!List.copyOf(finalRefs).equals(binding.finalTaskRefs())
          || (mixed ? nonLocalRefs(selected).isEmpty() : taskRefs(selected, stageKind).isEmpty())
          || ((stageKind == OntologyUseKind.COMPUTATION || mixed)
              && selected.stream()
                  .anyMatch(
                      task ->
                          task.kind() == OntologyUseKind.COMPUTATION
                              && !task.dependencyTaskRefs().isEmpty()))
          || ((reference || mixed)
              && selected.stream()
                  .filter(task -> task.kind() == OntologyUseKind.REFERENCE)
                  .flatMap(task -> task.dependencyTaskRefs().stream())
                  .anyMatch(ref -> context.manifest().task(ref).kind() != OntologyUseKind.LOCAL))
          || (mixed
              && selected.stream()
                  .filter(task -> task.kind() == OntologyUseKind.BUSINESS_BINDING)
                  .flatMap(task -> task.dependencyTaskRefs().stream())
                  .anyMatch(
                      ref ->
                          context.manifest().task(ref).kind() == OntologyUseKind.BUSINESS_BINDING))
          || (!mixed
              && stageKind == OntologyUseKind.COMPUTATION
              && scope.readingKind() == null
              && selected.stream()
                  .anyMatch(
                      task ->
                          task.kind() != OntologyUseKind.LOCAL
                              && task.kind() != OntologyUseKind.COMPUTATION))) {
        throw invalid("ONTOLOGY_SCOPED_CONTEXT_INVALID");
      }
    } catch (java.io.IOException | RuntimeException invalidBinding) {
      throw invalid("ONTOLOGY_SCOPED_CONTEXT_INVALID");
    }
    return (mixed && !binding.affectedTaskRefs().isEmpty())
        ? authenticateScopedBusinessPriors(runId, inputs, sourceBasis, context.manifest())
        : (reference || mixed)
        ? authenticateScopedLocals(runId, inputs, sourceBasis, context.manifest())
        : businessBinding
            ? authenticateScopedBusinessPriors(runId, inputs, sourceBasis, context.manifest())
            : List.of();
  }

  private static List<String> affectedStage(
      OntologyUseExecutionContext.ScopedBinding binding, List<String> eligible) {
    List<String> stage = binding.affectedTaskRefs().isEmpty() ? eligible : binding.affectedTaskRefs();
    if (stage.isEmpty() || !eligible.containsAll(stage))
      throw invalid("ONTOLOGY_USE_OUTCOME_SCOPE_INVALID");
    return stage;
  }

  private static boolean isScopedMixedCatalog(
      OntologyRunInputs inputs, OntologyUseExecutionContext context) {
    return inputs.operation() == OntologyRunInputs.Operation.CATALOG
        && inputs.scopeSelection().readingKind() == null
        && inputs.selectedTaskRefs().stream()
            .map(context.manifest()::task)
            .anyMatch(
                task ->
                    task.kind() == OntologyUseKind.REFERENCE
                        || task.kind() == OntologyUseKind.BUSINESS_BINDING);
  }

  private List<AuthenticatedLocal> authenticateScopedLocals(
      AnalysisRunId runId,
      OntologyRunInputs inputs,
      SelectedSourceBasis sourceBasis,
      UseTaskManifest manifest) {
    List<AuthenticatedLocal> authenticated = new ArrayList<>();
    Set<String> allRefs = new LinkedHashSet<>();
    String previousKey = null;
    for (OntologyRunInputs.PrerequisiteRun prior : inputs.scopeSelection().prerequisiteRuns()) {
      if (prior == null
          || prior.runId().equals(runId)
          || (previousKey != null && previousKey.compareTo(prior.referenceKey()) >= 0)
          || !prior.sourceKey().equals(manifest.sourceKey())
          || !prior.useManifestSha256().equals(manifest.canonicalSha256())) {
        throw invalid("ONTOLOGY_SCOPED_CONTEXT_INVALID");
      }
      previousKey = prior.referenceKey();
      PersistedAnalysisRunRequest saved =
          RunStoreBootstrap.reopenPersistedAnalysisRunRequest(store, prior.runId());
      AnalysisRunRequest request = saved.request();
      JsonNode savedJson = new CanonicalJsonCodec().parseStrictJson(saved.canonicalJson());
      if (!OntologyRuntimeCodec.SCOPED_REQUEST_SCHEMA.equals(
              savedJson.path("schemaVersion").asText())
          || !prior.runId().equals(saved.analysisRun().runId())
          || saved.analysisRun().lifecycleState() != AnalysisRunLifecycleState.FINISHED
          || request.requestKind() != AnalysisRunRequest.RequestKind.ONTOLOGY_ANALYSIS
          || request.ontologyInputs().operation() != OntologyRunInputs.Operation.SINGLE
          || request.ontologyInputs().scopeSelection() == null
          || request.ontologyInputs().firstRoundCheckpoint() != null
          || !request.ontologyInputs().scopeSelection().prerequisiteRuns().isEmpty()
          || !sourceBasis.equals(request.selectedSourceBasis())
          || !inputs.evidenceInput().equals(request.ontologyInputs().evidenceInput())
          || !inputs.manifestFingerprint().equals(request.ontologyInputs().manifestFingerprint())) {
        throw invalid("ONTOLOGY_SCOPED_CONTEXT_INVALID");
      }
      AnalysisRunOutput savedOutput =
          RunStoreBootstrap.reopenAnalysisRunOutput(store, prior.runId())
              .orElseThrow(() -> invalid("ONTOLOGY_SCOPED_CONTEXT_INVALID"));
      OntologyRunOutput output = savedOutput.ontologyOutput();
      if (output == null
          || output.kind() != OntologyRunOutput.Kind.ONTOLOGY_SCOPED_SINGLE
          || !prior.checkpoint().equals(output.singleCheckpoint())
          || output.catalogCheckpoint() != null
          || !sourceBasis.equals(output.sourceBasis())
          || !inputs.evidenceInput().step05Reference().equals(output.evidencePublication())
          || !inputs.manifestFingerprint().equals(output.manifestFingerprint())) {
        throw invalid("ONTOLOGY_SCOPED_CONTEXT_INVALID");
      }
      OntologyUseCheckpoint checkpoint =
          new OntologyCheckpointReader(modules, steps, scopedSourceReader(sourceBasis), scopedProjectionVerifier)
              .reopenUses(prior.checkpoint(), sourceBasis);
      List<String> frozenAffected = checkpoint.verifiedCheckpointReceipt() != null
              && "v9".equals(checkpoint.verifiedCheckpointReceipt().moduleVersion())
          ? verifyBusinessPriorFrozen(request.ontologyInputs(), sourceBasis, manifest, savedJson,
              useExecutionContext.scopedBinding().readingBudgetProof().journalDirectory(), useExecutionContext)
          : List.of();
      var verified = checkpoint.verifiedScopedSelection();
      var savedScope = request.ontologyInputs().scopeSelection();
      List<String> finalRefs =
          request.ontologyInputs().selectedTaskRefs().stream().sorted().toList();
      List<String> localRefs =
          finalRefs.stream()
              .filter(ref -> manifest.task(ref).kind() == OntologyUseKind.LOCAL)
              .toList();
      if (!frozenAffected.isEmpty()) localRefs = frozenAffected;
      List<String> outcomeRefs =
          checkpoint.publishedOutcomes().stream()
              .map(OntologyUsePublishedOutcome::taskRef)
              .toList();
      ArrayNode refsJson = com.fasterxml.jackson.databind.node.JsonNodeFactory.instance.arrayNode();
      outcomeRefs.forEach(refsJson::add);
      if (!prior.checkpoint().equals(checkpoint.checkpoint())
          || checkpoint.verifiedCheckpointReceipt() == null
          || checkpoint.verifiedEvidenceReceipt() == null
          || !matchesScopedSubsetProducer(frozenAffected, checkpoint.verifiedCheckpointReceipt())
          || !sourceBasis.equals(checkpoint.sourceBasis())
          || !inputs.evidenceInput().step05Reference().equals(checkpoint.evidencePublication())
          || !manifest.sourceKey().equals(checkpoint.manifest().sourceKey())
          || !manifest.canonicalSha256().equals(checkpoint.manifest().canonicalSha256())
          || verified == null
          || !savedScope.receiptSha256().equals(verified.scopeReceiptSha256())
          || !finalRefs.equals(verified.finalTaskRefs())
          || !localRefs.equals(verified.stageTaskRefs())
          || !Objects.equals(savedScope.readingKind(), verified.readingKind())
          || !outcomeRefs.equals(localRefs)
          || !prior.outcomeTaskRefsSha256().equals(canonicalHash(refsJson))) {
        throw invalid("ONTOLOGY_SCOPED_CONTEXT_INVALID");
      }
      for (OntologyUsePublishedOutcome outcome : checkpoint.publishedOutcomes()) {
        if (outcome.kind() != OntologyUseKind.LOCAL
            || manifest.task(outcome.taskRef()).kind() != OntologyUseKind.LOCAL
            || !allRefs.add(outcome.taskRef())) throw invalid("ONTOLOGY_SCOPED_CONTEXT_INVALID");
      }
      authenticated.add(new AuthenticatedLocal(prior, checkpoint.publishedOutcomes()));
    }
    return List.copyOf(authenticated);
  }

  /** Authenticate every explicit B prior against its saved request and its real publication. */
  private List<AuthenticatedLocal> authenticateScopedBusinessPriors(
      AnalysisRunId runId,
      OntologyRunInputs inputs,
      SelectedSourceBasis sourceBasis,
      UseTaskManifest manifest) {
    List<AuthenticatedLocal> authenticated = new ArrayList<>();
    Set<String> allRefs = new LinkedHashSet<>();
    String previousKey = null;
    var reader = new OntologyCheckpointReader(modules, steps, scopedSourceReader(sourceBasis), scopedProjectionVerifier);
    for (var prior : inputs.scopeSelection().prerequisiteRuns()) {
      if (prior == null
          || prior.runId().equals(runId)
          || (previousKey != null && previousKey.compareTo(prior.referenceKey()) >= 0)
          || !prior.sourceKey().equals(manifest.sourceKey())
          || !prior.useManifestSha256().equals(manifest.canonicalSha256())
          || !(prior.checkpoint().address() instanceof AnalysisStepModuleAddress address)
          || !prior.runId().equals(address.runId())) {
        throw invalid("ONTOLOGY_SCOPED_CONTEXT_INVALID");
      }
      previousKey = prior.referenceKey();
      var saved = RunStoreBootstrap.reopenPersistedAnalysisRunRequest(store, prior.runId());
      var request = saved.request();
      JsonNode savedJson = new CanonicalJsonCodec().parseStrictJson(saved.canonicalJson());
      if (!OntologyRuntimeCodec.SCOPED_REQUEST_SCHEMA.equals(
              savedJson.path("schemaVersion").asText())
          || !prior.runId().equals(saved.analysisRun().runId())
          || saved.analysisRun().lifecycleState() != AnalysisRunLifecycleState.FINISHED
          || request.requestKind() != AnalysisRunRequest.RequestKind.ONTOLOGY_ANALYSIS
          || request.ontologyInputs().scopeSelection() == null
          || request.ontologyInputs().firstRoundCheckpoint() != null
          || !sourceBasis.equals(request.selectedSourceBasis())
          || !inputs.evidenceInput().equals(request.ontologyInputs().evidenceInput())
          || !inputs.manifestFingerprint().equals(request.ontologyInputs().manifestFingerprint())) {
        throw invalid("ONTOLOGY_SCOPED_CONTEXT_INVALID");
      }
      var priorInputs = request.ontologyInputs();
      var scope = priorInputs.scopeSelection();
      boolean mixed = isScopedMixedCatalog(priorInputs, useExecutionContext);
      OntologyUseKind kind;
      if (priorInputs.operation() == OntologyRunInputs.Operation.SINGLE) {
        if ((scope.readingKind() != null && scope.readingKind() != OntologyUseKind.LOCAL)
            || !scope.prerequisiteRuns().isEmpty())
          throw invalid("ONTOLOGY_SCOPED_CONTEXT_INVALID");
        kind = OntologyUseKind.LOCAL;
      } else if (scope.readingKind() == OntologyUseKind.REFERENCE || mixed) {
        if (scope.prerequisiteRuns().isEmpty()) throw invalid("ONTOLOGY_SCOPED_CONTEXT_INVALID");
        kind = mixed ? null : OntologyUseKind.REFERENCE;
      } else if (scope.readingKind() == OntologyUseKind.COMPUTATION
          || scope.readingKind() == null) {
        if (!scope.prerequisiteRuns().isEmpty()) throw invalid("ONTOLOGY_SCOPED_CONTEXT_INVALID");
        kind = OntologyUseKind.COMPUTATION;
      } else throw invalid("ONTOLOGY_SCOPED_CONTEXT_INVALID");
      List<String> frozenAffected = verifyBusinessPriorFrozen(
          priorInputs,
          sourceBasis,
          manifest,
          savedJson,
          useExecutionContext.scopedBinding().readingBudgetProof().journalDirectory(), useExecutionContext);
      var savedOutput =
          RunStoreBootstrap.reopenAnalysisRunOutput(store, prior.runId())
              .orElseThrow(() -> invalid("ONTOLOGY_SCOPED_CONTEXT_INVALID"));
      var output = savedOutput.ontologyOutput();
      if (output == null
          || !sourceBasis.equals(output.sourceBasis())
          || !inputs.evidenceInput().step05Reference().equals(output.evidencePublication())
          || !inputs.manifestFingerprint().equals(output.manifestFingerprint())
          || (kind == OntologyUseKind.LOCAL
              ? output.kind() != OntologyRunOutput.Kind.ONTOLOGY_SCOPED_SINGLE
                  || !prior.checkpoint().equals(output.singleCheckpoint())
                  || output.catalogCheckpoint() != null
              : output.kind() != OntologyRunOutput.Kind.ONTOLOGY_SCOPED_CATALOG
                  || !prior.checkpoint().equals(output.catalogCheckpoint())
                  || output.singleCheckpoint() != null)) {
        throw invalid("ONTOLOGY_SCOPED_CONTEXT_INVALID");
      }
      org.sourceanalysis.app.analysis.knowledge.OntologyVerifiedScopedSelection verified;
      UseTaskManifest actualManifest;
      List<OntologyUsePublishedOutcome> outcomes;
      if (kind == OntologyUseKind.LOCAL) {
        var checkpoint = reader.reopenUses(prior.checkpoint(), sourceBasis);
        if (!prior.checkpoint().equals(checkpoint.checkpoint())
            || checkpoint.verifiedCheckpointReceipt() == null
            || checkpoint.verifiedEvidenceReceipt() == null
            || !matchesScopedSubsetProducer(frozenAffected, checkpoint.verifiedCheckpointReceipt())
            || !sourceBasis.equals(checkpoint.sourceBasis())
            || !inputs.evidenceInput().step05Reference().equals(checkpoint.evidencePublication())) {
          throw invalid("ONTOLOGY_SCOPED_CONTEXT_INVALID");
        }
        verified = checkpoint.verifiedScopedSelection();
        actualManifest = checkpoint.manifest();
        outcomes = checkpoint.publishedOutcomes();
      } else if (kind == OntologyUseKind.REFERENCE || mixed) {
        var checkpoint = reader.reopenScopedCatalog(prior.checkpoint(), sourceBasis);
        if (!prior.checkpoint().equals(checkpoint.checkpoint())
            || checkpoint.verifiedCheckpointReceipt() == null
            || checkpoint.verifiedEvidenceReceipt() == null
            || !matchesScopedSubsetProducer(frozenAffected, checkpoint.verifiedCheckpointReceipt())
            || !sourceBasis.equals(checkpoint.sourceBasis())
            || !inputs.evidenceInput().step05Reference().equals(checkpoint.evidencePublication())
            || !scope.prerequisiteRuns().equals(checkpoint.prerequisiteRuns())) {
          throw invalid("ONTOLOGY_SCOPED_CONTEXT_INVALID");
        }
        verified = checkpoint.verifiedScopedSelection();
        actualManifest = checkpoint.manifest();
        outcomes = checkpoint.publishedOutcomes();
      } else {
        var checkpoint = reader.reopenScopedComputation(prior.checkpoint(), sourceBasis);
        if (!prior.checkpoint().equals(checkpoint.checkpoint())
            || checkpoint.verifiedCheckpointReceipt() == null
            || checkpoint.verifiedEvidenceReceipt() == null
            || !matchesScopedSubsetProducer(frozenAffected, checkpoint.verifiedCheckpointReceipt())
            || !sourceBasis.equals(checkpoint.sourceBasis())
            || !inputs.evidenceInput().step05Reference().equals(checkpoint.evidencePublication())) {
          throw invalid("ONTOLOGY_SCOPED_CONTEXT_INVALID");
        }
        verified = checkpoint.verifiedScopedSelection();
        actualManifest = checkpoint.manifest();
        outcomes = checkpoint.publishedOutcomes();
      }
      List<String> finalRefs = priorInputs.selectedTaskRefs().stream().sorted().toList();
      List<String> stageRefs =
          finalRefs.stream().filter(ref -> mixed
              ? manifest.task(ref).kind() != OntologyUseKind.LOCAL
              : manifest.task(ref).kind() == kind).toList();
      if (!frozenAffected.isEmpty()) {
        if (!stageRefs.containsAll(frozenAffected)) throw invalid("ONTOLOGY_SCOPED_CONTEXT_INVALID");
        stageRefs = frozenAffected;
      }
      List<String> outcomeRefs =
          outcomes.stream().map(OntologyUsePublishedOutcome::taskRef).toList();
      ArrayNode refsJson = com.fasterxml.jackson.databind.node.JsonNodeFactory.instance.arrayNode();
      outcomeRefs.forEach(refsJson::add);
      if (verified == null
          || !scope.receiptSha256().equals(verified.scopeReceiptSha256())
          || !finalRefs.equals(verified.finalTaskRefs())
          || !stageRefs.equals(verified.stageTaskRefs())
          || !Objects.equals(scope.readingKind(), verified.readingKind())
          || !manifest.sourceKey().equals(actualManifest.sourceKey())
          || !manifest.canonicalSha256().equals(actualManifest.canonicalSha256())
          || !outcomeRefs.equals(stageRefs)
          || !prior.outcomeTaskRefsSha256().equals(canonicalHash(refsJson))) {
        throw invalid("ONTOLOGY_SCOPED_CONTEXT_INVALID");
      }
      for (var outcome : outcomes) {
        if (outcome.kind() != manifest.task(outcome.taskRef()).kind()
            || !allRefs.add(outcome.taskRef())) throw invalid("ONTOLOGY_SCOPED_CONTEXT_INVALID");
      }
      authenticated.add(new AuthenticatedLocal(prior, outcomes));
    }
    return List.copyOf(authenticated);
  }

  private org.sourceanalysis.app.analysis.inventory.VerifiedSourceTextReader scopedSourceReader(
      SelectedSourceBasis basis) {
    if (useExecutionContext.verifiedSourceTexts() == null || basis.preparedSource() == null) return null;
    var sources = useExecutionContext.verifiedSourceTexts();
    return reference -> {
      if (!basis.preparedSource().publication().equals(reference.publication()))
        throw invalid("ONTOLOGY_SCOPED_CONTEXT_INVALID");
      return sources;
    };
  }

  /** Stream the addressed v12 file and bind its small identity fields to the saved request. */
  private static List<String> verifyBusinessPriorFrozen(
      OntologyRunInputs inputs,
      SelectedSourceBasis sourceBasis,
      UseTaskManifest manifest,
      JsonNode savedRequest,
      Path journal, OntologyUseExecutionContext context) {
    var reference = inputs.modelExecutionConfigurationRef();
    String hash = reference.sha256().value();
    Path directory = journal.resolve("ontology-configurations");
    Path file = directory.resolve(hash + ".json");
    try {
      if (!reference.artifactId().value().equals("model-job-execution-config:" + hash)
          || Files.isSymbolicLink(directory)
          || !directory.equals(directory.toRealPath())
          || Files.isSymbolicLink(file)
          || !Files.isRegularFile(file, LinkOption.NOFOLLOW_LINKS)) {
        throw invalid("ONTOLOGY_SCOPED_CONTEXT_INVALID");
      }
      MessageDigest digest = MessageDigest.getInstance("SHA-256");
      JsonFactory factory =
          JsonFactory.builder().enable(StreamReadFeature.STRICT_DUPLICATE_DETECTION).build();
      var mapper = new com.fasterxml.jackson.databind.ObjectMapper();
      JsonNode basis = null,
          selected = null,
          orchestration = null,
          upstream = null,
          profile = null,
          manifestIdentity = null,
          projection = null, firstLayerRules = null, campaign = null, frontendWitness = null,
          modelSettings = null, executionBinding = null;
      String normalizedProjection = null, sharedPriorPromptDigest = null;
      String schema = null, manifestSha = null, embeddedManifestSha = null;
      boolean refinementNull = false;
      Set<String> fields = new LinkedHashSet<>();
      Set<String> useFields = new LinkedHashSet<>();
      try (var stream =
              new DigestInputStream(Files.newInputStream(file, LinkOption.NOFOLLOW_LINKS), digest);
          JsonParser parser = factory.createParser(stream)) {
        if (parser.nextToken() != JsonToken.START_OBJECT)
          throw invalid("ONTOLOGY_SCOPED_CONTEXT_INVALID");
        while (parser.nextToken() != JsonToken.END_OBJECT) {
          if (parser.currentToken() != JsonToken.FIELD_NAME)
            throw invalid("ONTOLOGY_SCOPED_CONTEXT_INVALID");
          String field = parser.currentName();
          fields.add(field);
          parser.nextToken();
          if ("schemaVersion".equals(field)) schema = parser.getValueAsString();
          else if ("sourceBasis".equals(field)) basis = mapper.readTree(parser);
          else if ("upstreamRefs".equals(field)) upstream = mapper.readTree(parser);
          else if ("profile".equals(field)) profile = mapper.readTree(parser);
          else if ("modelSettings".equals(field)) modelSettings = mapper.readTree(parser);
          else if ("manifest".equals(field)) manifestIdentity = mapper.readTree(parser);
          else if ("modelEvidenceProjection".equals(field)) projection = mapper.readTree(parser);
          else if ("normalizedConfig".equals(field)) {
            if (projection != null && org.sourceanalysis.app.analysis.interpretation.ontology.OntologyRequestFactory.SCOPED_SHARED_PRIOR_READING_PROJECTION
                .equals(projection.path("ruleVersion").asText()))
              normalizedProjection = readFrozenConfiguration(parser).projection();
            else parser.skipChildren();
          }
          else if ("firstLayerRules".equals(field)) firstLayerRules = mapper.readTree(parser);
          else if ("readingCampaign".equals(field)) campaign = mapper.readTree(parser);
          else if ("savedFrontendProjection".equals(field)) frontendWitness = mapper.readTree(parser);
          else if ("refinementExecution".equals(field)) {
            refinementNull = parser.currentToken() == JsonToken.VALUE_NULL;
            parser.skipChildren();
          }
          else if ("selectedScope".equals(field)) selected = mapper.readTree(parser);
          else if ("orchestration".equals(field)) orchestration = mapper.readTree(parser);
          else if ("useExecution".equals(field)) {
            if (parser.currentToken() != JsonToken.START_OBJECT)
              throw invalid("ONTOLOGY_SCOPED_CONTEXT_INVALID");
            while (parser.nextToken() != JsonToken.END_OBJECT) {
              if (parser.currentToken() != JsonToken.FIELD_NAME)
                throw invalid("ONTOLOGY_SCOPED_CONTEXT_INVALID");
              String name = parser.currentName();
              useFields.add(name);
              parser.nextToken();
              if ("useManifestSha256".equals(name)) {
                if (parser.currentToken() != JsonToken.VALUE_STRING)
                  throw invalid("ONTOLOGY_SCOPED_CONTEXT_INVALID");
                manifestSha = parser.getText();
              } else if ("resourceDigests".equals(name)) {
                JsonNode resources = mapper.readTree(parser);
                sharedPriorPromptDigest = resources.path("sharedPriorReadingCommonSha256").asText(null);
              } else if ("executionBinding".equals(name)) {
                executionBinding = mapper.readTree(parser);
              } else if ("useManifest".equals(name)) {
                if (OntologyUsePublicationContract.usesSharedSourceBodyConfiguration(schema)) {
                  JsonNode value = mapper.readTree(parser);
                  if (!(value instanceof ObjectNode ref)) throw invalid("ONTOLOGY_SCOPED_CONTEXT_INVALID");
                  embeddedManifestSha = verifySharedFrozenManifestReference(journal, ref, manifest, schema);
                } else embeddedManifestSha = hashFrozenNativeManifest(parser);
              } else parser.skipChildren();
            }
          } else parser.skipChildren();
        }
        if (parser.nextToken() != null) throw invalid("ONTOLOGY_SCOPED_CONTEXT_INVALID");
      }
      ArrayNode refs = com.fasterxml.jackson.databind.node.JsonNodeFactory.instance.arrayNode();
      inputs.selectedTaskRefs().stream().sorted().forEach(refs::add);
      JsonNode kind =
          inputs.scopeSelection().readingKind() == null
              ? com.fasterxml.jackson.databind.node.JsonNodeFactory.instance.nullNode()
              : com.fasterxml.jackson.databind.node.JsonNodeFactory.instance.textNode(
                  inputs.scopeSelection().readingKind().name());
      if (!hash.equals(java.util.HexFormat.of().formatHex(digest.digest()))
          || !("model-job-execution-config-v12".equals(schema)
              || "model-job-execution-config-v30".equals(schema)
              || usesSourceValidatedUseConfiguration(schema)
              || "model-job-execution-config-v16".equals(schema)
              || "model-job-execution-config-v17".equals(schema))
          || !fields.equals(
              usesSourceValidatedUseConfiguration(schema) ? frozenUseFields(schema, campaign != null, frontendWitness != null) :
              "model-job-execution-config-v30".equals(schema) ? Set.of(
                  "schemaVersion", "normalizedConfig", "profile", "sourceBasis", "upstreamRefs",
                  "selectedScope", "manifest", "outputControls", "modelSettings", "useExecution",
                  "refinementExecution", "orchestration", "modelEvidenceProjection") : Set.of(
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
                  "orchestration"))
          || (("model-job-execution-config-v30".equals(schema) || usesSourceValidatedUseConfiguration(schema))
              && (!refinementNull || !(projection instanceof ObjectNode rule) || rule.size() != 1
                  || ((OntologyUsePublicationContract.SEPARATED_MODEL_EVIDENCE_CONFIGURATION.equals(schema)
                      || "ontology-source-selection-reading-execution".equals(schema))
                      ? !org.sourceanalysis.app.analysis.interpretation.ontology.OntologyRequestFactory.isScopedReadingProjection(rule.path("ruleVersion").asText())
                      : !org.sourceanalysis.app.analysis.interpretation.ontology.OntologyRequestFactory.SCOPED_PROJECTION_V1.equals(rule.path("ruleVersion").asText()))))
          || (org.sourceanalysis.app.analysis.interpretation.ontology.OntologyRequestFactory.SCOPED_SHARED_PRIOR_READING_PROJECTION
              .equals(projection == null ? null : projection.path("ruleVersion").asText())
              && (!org.sourceanalysis.app.analysis.interpretation.ontology.OntologyRequestFactory.SCOPED_SHARED_PRIOR_READING_PROJECTION.equals(normalizedProjection)
                  || !org.sourceanalysis.app.analysis.interpretation.ontology.OntologyRequestFactory.sharedPriorReadingPromptSha256().equals(sharedPriorPromptDigest)))
          || (usesSourceValidatedUseConfiguration(schema) && !validFirstLayerRules(firstLayerRules))
          || !OntologyRuntimeCodec.encodeSelectedSourceBasis(sourceBasis).equals(basis)
          || upstream == null
          || !upstream
              .path("evidenceInput")
              .equals(savedRequest.path("ontologyInputs").path("evidenceInput"))
          || !upstream
              .path("navigationPublication")
              .equals(savedRequest.path("ontologyInputs").path("navigationPublication"))
          || !upstream
              .path("persistencePublication")
              .equals(savedRequest.path("ontologyInputs").path("persistencePublication"))
          || !upstream.path("firstRoundCheckpoint").isNull()
          || profile == null
          || !OntologyRuntimeCodec.matchesFrozenProfile(profile, inputs.profile())
          || manifestIdentity == null
          || !manifestIdentity.isObject()
          || manifestIdentity.size() != 2
          || !manifestIdentity.path("fingerprint").isTextual()
          || !inputs.manifestFingerprint().equals(manifestIdentity.path("fingerprint").textValue())
          || !manifest
              .oldManifestFingerprint()
              .equals(manifestIdentity.path("fingerprint").textValue())
          || !manifestIdentity.path("profileFingerprint").isTextual()
          || !canonicalHash(profile).equals(manifestIdentity.path("profileFingerprint").textValue())
          || selected == null
          || !inputs.operation().name().equals(selected.path("operation").asText())
          || !refs.equals(selected.path("taskRefs"))
          || !useFields.equals(
              Set.of(
                  "useManifest",
                  "useManifestSha256",
                  "materialFingerprint",
                  "expandedTaskRefs",
                  "expandedSelectionSha256",
                  "frontendTool",
                  "frontendLocators",
                  "resourceDigests",
                  "executionBinding"))
          || !manifest.canonicalSha256().equals(manifestSha)
          || !manifest.canonicalSha256().equals(embeddedManifestSha)
          || orchestration == null
          || !kind.equals(orchestration.get("readingKind"))
          || !OntologyRuntimeCodec.prerequisiteRunsToJson(
                  inputs.scopeSelection().prerequisiteRuns())
              .equals(orchestration.get("prerequisiteRuns"))
          || !inputs
              .scopeSelection()
              .receiptSha256()
              .equals(orchestration.path("identity").path("scopeReceiptSha256").asText())
          || !inputs
              .scopeSelection()
              .receiptSha256()
              .equals(canonicalHash(orchestration.path("scope").path("receipt")))) {
        throw invalid("ONTOLOGY_SCOPED_CONTEXT_INVALID");
      }
      verifyFrozenFrontendWitness(schema, frontendWitness, context.corpus().provenance().get("savedFrontendProjection"));
      if (campaign != null) {
        JsonNode budget = orchestration.path("budget");
        if (modelSettings == null || !modelSettings.path("maxConcurrentJobs").isIntegralNumber()
            || !modelSettings.path("maxConcurrentJobs").canConvertToInt()
            || !budget.path("maxConcurrency").isIntegralNumber()
            || !budget.path("maxConcurrency").canConvertToInt()
            || modelSettings.path("maxConcurrentJobs").intValue() != budget.path("maxConcurrency").intValue()
            || executionBinding == null || !executionBinding.path("quotaScope").isTextual()
            || !executionBinding.path("quotaScope").equals(budget.path("quotaScope")))
          throw invalid("ONTOLOGY_SCOPED_CONTEXT_INVALID");
        verifyPriorFrozenCampaign(campaign, budget, orchestration.path("scope").path("receipt"),
            basis, journal);
      }
      JsonNode affected = orchestration.path("scope").get("affectedTaskRefs");
      if ("model-job-execution-config-v12".equals(schema) || "model-job-execution-config-v30".equals(schema)
          || (usesSourceValidatedUseConfiguration(schema)
              && !"ontology-source-selection-reading-execution".equals(schema))) {
        if (affected != null) throw invalid("ONTOLOGY_SCOPED_CONTEXT_INVALID");
        return List.of();
      }
      if (affected == null || !affected.isArray() || affected.isEmpty())
        throw invalid("ONTOLOGY_SCOPED_CONTEXT_INVALID");
      List<String> result = new ArrayList<>();
      String previous = null;
      for (JsonNode item : affected) {
        if (!item.isTextual() || item.textValue().isBlank()
            || (previous != null && previous.compareTo(item.textValue()) >= 0)
            || !inputs.selectedTaskRefs().contains(item.textValue()))
          throw invalid("ONTOLOGY_SCOPED_CONTEXT_INVALID");
        previous = item.textValue();
        result.add(previous);
      }
      if ("model-job-execution-config-v17".equals(schema)) {
        Set<String> names = new LinkedHashSet<>();
        orchestration.fieldNames().forEachRemaining(names::add);
        JsonNode goalWire = orchestration.get("nativeReferenceRecordCorrectionGoal");
        if (!(goalWire instanceof ObjectNode goalObject)) throw invalid("ONTOLOGY_SCOPED_CONTEXT_INVALID");
        var goal = org.sourceanalysis.app.analysis.knowledge.OntologyNativeReferenceRecordCorrectionGoal.parse(goalObject);
        Set<String> expectedFields = new LinkedHashSet<>(Set.of("scope", "readingKind", "prerequisiteRuns", "modelProtocol", "budget", "identity",
            "nativeReferenceRecordCorrectionGoal", "nativeReferenceRecordCorrectionGoalSha256"));
        if (goal.priorNativeRAttempt() != null) expectedFields.add("feedbackPromptSha256");
        if (!names.equals(expectedFields) || (goal.priorNativeRAttempt() != null
            && !org.sourceanalysis.app.analysis.interpretation.ontology.OntologyRequestFactory.feedbackPromptSha256()
                .equals(orchestration.path("feedbackPromptSha256").asText()))) throw invalid("ONTOLOGY_SCOPED_CONTEXT_INVALID");
        if (!goal.canonicalSha256().equals(orchestration.path("nativeReferenceRecordCorrectionGoalSha256").asText())
            || !goal.useManifestSha256().equals(manifest.canonicalSha256())
            || !goal.scopeReceiptSha256().equals(inputs.scopeSelection().receiptSha256())
            || !goal.sourceBasisSha256().equals(canonicalHash(OntologyRuntimeCodec.encodeSelectedSourceBasis(sourceBasis)))
            || !result.equals(List.of(goal.originalRecord().taskRef()))
            || !"REFERENCE".equals(orchestration.path("readingKind").asText()))
          throw invalid("ONTOLOGY_SCOPED_CONTEXT_INVALID");
      }
      if ("ontology-source-selection-reading-execution".equals(schema)) {
        Set<String> names = new LinkedHashSet<>(); orchestration.fieldNames().forEachRemaining(names::add);
        JsonNode goal = orchestration.path("sourceSelectionGoal");
        if (!names.equals(Set.of("scope", "readingKind", "prerequisiteRuns", "modelProtocol", "budget", "identity",
                "sourceSelectionGoal", "feedbackPromptSha256"))
            || !goal.isObject() || goal.size() != 2 || !goal.path("path").isTextual()
            || !goal.path("sha256").asText().matches("[0-9a-f]{64}")
            || !org.sourceanalysis.app.analysis.interpretation.ontology.OntologyRequestFactory.feedbackPromptSha256()
                .equals(orchestration.path("feedbackPromptSha256").asText())
            || !org.sourceanalysis.app.analysis.interpretation.ontology.ReferenceReadingCapability.SOURCE_SELECTION_READING.catalogProtocol()
                .equals(orchestration.path("modelProtocol").asText())) throw invalid("ONTOLOGY_SCOPED_CONTEXT_INVALID");
      }
      return List.copyOf(result);
    } catch (IOException | NoSuchAlgorithmException | SecurityException failure) {
      throw invalid("ONTOLOGY_SCOPED_CONTEXT_INVALID");
    }
  }

  /**
   * Binds the addressed private shared graph to the already authenticated publication manifest.
   * Source/material/profile/request checks remain with the existing predecessor reader.
   */
  private static String verifySharedFrozenManifestReference(
      Path journal, ObjectNode reference, UseTaskManifest manifest, String frozenSchema)
      throws IOException, NoSuchAlgorithmException {
    if (!OntologyUsePublicationContract.usesSharedSourceBodyConfiguration(frozenSchema))
      throw invalid("ONTOLOGY_SCOPED_CONTEXT_INVALID");
    String expectedReferenceSchema = (OntologyUsePublicationContract.SEPARATED_MODEL_EVIDENCE_CONFIGURATION.equals(frozenSchema)
        || OntologyUsePublicationContract.SOURCE_SELECTION_EXECUTION_CONFIGURATION.equals(frozenSchema))
        ? "ontology-use-shared-materials-manifest-reference" : "ontology-use-shared-manifest-reference";
    Set<String> fields = new LinkedHashSet<>();
    reference.fieldNames().forEachRemaining(fields::add);
    if (!fields.equals(Set.of("schemaVersion", "storageSha256", "sourceKey",
            "logicalSha256", "materialFingerprint"))
        || fields.stream().anyMatch(field -> !reference.path(field).isTextual())
        || !expectedReferenceSchema.equals(reference.path("schemaVersion").asText())
        || !manifest.sourceKey().equals(reference.path("sourceKey").asText())
        || !manifest.canonicalSha256().equals(reference.path("logicalSha256").asText())
        || !manifest.materialFingerprint().equals(reference.path("materialFingerprint").asText()))
      throw invalid("ONTOLOGY_SCOPED_CONTEXT_INVALID");
    String hash = reference.path("storageSha256").asText();
    UseTaskManifest physical = "ontology-use-shared-materials-manifest-reference".equals(reference.path("schemaVersion").asText())
        ? manifest.asSharedMaterials() : manifest.asSharedSourceBodies();
    if (!hash.matches("[0-9a-f]{64}") || !physical.storageSha256().equals(hash))
      throw invalid("ONTOLOGY_SCOPED_CONTEXT_INVALID");
    Path directory = journal.resolve("ontology-configurations");
    Path file = directory.resolve(hash + ".use-task-manifest.json");
    if (Files.isSymbolicLink(directory) || !directory.equals(directory.toRealPath())
        || Files.isSymbolicLink(file) || !Files.isRegularFile(file, LinkOption.NOFOLLOW_LINKS))
      throw invalid("ONTOLOGY_SCOPED_CONTEXT_INVALID");
    MessageDigest digest = MessageDigest.getInstance("SHA-256");
    try (var input = new DigestInputStream(
        Files.newInputStream(file, LinkOption.NOFOLLOW_LINKS), digest)) {
      input.transferTo(java.io.OutputStream.nullOutputStream());
    }
    if (!hash.equals(java.util.HexFormat.of().formatHex(digest.digest())))
      throw invalid("ONTOLOGY_SCOPED_CONTEXT_INVALID");
    return manifest.canonicalSha256();
  }

  /**
   * Hashes the canonical native manifest while retaining only the current token and object keys.
   */
  private static String hashFrozenNativeManifest(JsonParser parser)
      throws IOException, NoSuchAlgorithmException {
    if (parser.currentToken() != JsonToken.START_OBJECT)
      throw invalid("ONTOLOGY_SCOPED_CONTEXT_INVALID");
    MessageDigest digest = MessageDigest.getInstance("SHA-256");
    JsonFactory writerFactory =
        JsonFactory.builder()
            .disable(JsonWriteFeature.WRITE_HEX_UPPER_CASE)
            .disable(JsonWriteFeature.ESCAPE_NON_ASCII)
            .disable(JsonWriteFeature.ESCAPE_FORWARD_SLASHES)
            .enable(JsonWriteFeature.COMBINE_UNICODE_SURROGATES_IN_UTF8)
            .streamWriteConstraints(
                StreamWriteConstraints.builder().maxNestingDepth(Integer.MAX_VALUE).build())
            .build();
    List<String> previousNames = new ArrayList<>();
    Set<String> rootFields = new LinkedHashSet<>();
    int depth = 0;
    try (JsonGenerator generator =
        writerFactory.createGenerator(
            new DigestOutputStream(OutputStream.nullOutputStream(), digest))) {
      JsonToken token = parser.currentToken();
      do {
        if (token == null) throw invalid("ONTOLOGY_SCOPED_CONTEXT_INVALID");
        if (token == JsonToken.FIELD_NAME || token == JsonToken.VALUE_STRING) {
          String value = parser.getText();
          for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            if (Character.isHighSurrogate(c)) {
              if (++i >= value.length() || !Character.isLowSurrogate(value.charAt(i))) {
                throw invalid("ONTOLOGY_SCOPED_CONTEXT_INVALID");
              }
            } else if (Character.isLowSurrogate(c))
              throw invalid("ONTOLOGY_SCOPED_CONTEXT_INVALID");
          }
          if (token == JsonToken.FIELD_NAME) {
            int index = previousNames.size() - 1;
            String previous = previousNames.get(index);
            if (previous != null
                && Arrays.compareUnsigned(
                        previous.getBytes(StandardCharsets.UTF_8),
                        value.getBytes(StandardCharsets.UTF_8))
                    >= 0) throw invalid("ONTOLOGY_SCOPED_CONTEXT_INVALID");
            previousNames.set(index, value);
            if (depth == 1) rootFields.add(value);
            generator.writeFieldName(value);
          } else generator.writeString(value);
        } else if (token == JsonToken.START_OBJECT) {
          generator.writeStartObject();
          previousNames.add(null);
          depth++;
        } else if (token == JsonToken.END_OBJECT) {
          generator.writeEndObject();
          previousNames.remove(previousNames.size() - 1);
          depth--;
        } else if (token == JsonToken.START_ARRAY) {
          generator.writeStartArray();
          depth++;
        } else if (token == JsonToken.END_ARRAY) {
          generator.writeEndArray();
          depth--;
        } else if (token == JsonToken.VALUE_NUMBER_INT)
          generator.writeNumber(parser.getBigIntegerValue());
        else if (token == JsonToken.VALUE_TRUE) generator.writeBoolean(true);
        else if (token == JsonToken.VALUE_FALSE) generator.writeBoolean(false);
        else if (token == JsonToken.VALUE_NULL) generator.writeNull();
        else throw invalid("ONTOLOGY_SCOPED_CONTEXT_INVALID");
        if (depth == 0) break;
        token = parser.nextToken();
      } while (true);
    }
    if (!rootFields.equals(
        Set.of(
            "schemaVersion",
            "sourceKey",
            "materialFingerprint",
            "oldManifestFingerprint",
            "tasks",
            "singleTaskExpansions",
            "pairTaskExpansions",
            "taskCount",
            "dependencyEdgeCount",
            "computationReuseCount",
            "gapCount",
            "integritySha256"))) {
      throw invalid("ONTOLOGY_SCOPED_CONTEXT_INVALID");
    }
    return java.util.HexFormat.of().formatHex(digest.digest());
  }

  /** Checks only the saved v12 budget and original journal without retaining the manifest. */
  private static void verifyFrozenScopedBudget(
      OntologyRunInputs inputs, OntologyUseExecutionContext.ScopedReadingBudgetProof proof,
      List<String> affectedTaskRefs, OntologyUseExecutionContext context)
      throws IOException {
    var reference = inputs.modelExecutionConfigurationRef();
    String hash = reference.sha256().value();
    if (!reference.artifactId().value().equals("model-job-execution-config:" + hash)) {
      throw invalid("ONTOLOGY_SCOPED_CONTEXT_INVALID");
    }
    Path journal = proof.journalDirectory();
    Path directory = journal.resolve("ontology-configurations");
    Path file = directory.resolve(hash + ".json");
    if (Files.isSymbolicLink(directory)
        || !Files.isDirectory(directory, LinkOption.NOFOLLOW_LINKS)
        || !directory.equals(directory.toRealPath())
        || Files.isSymbolicLink(file)
        || !Files.isRegularFile(file, LinkOption.NOFOLLOW_LINKS)) {
      throw invalid("ONTOLOGY_SCOPED_CONTEXT_INVALID");
    }
    MessageDigest digest;
    try {
      digest = MessageDigest.getInstance("SHA-256");
    } catch (NoSuchAlgorithmException unavailable) {
      throw new IllegalStateException(unavailable);
    }
    JsonFactory factory =
        JsonFactory.builder().enable(StreamReadFeature.STRICT_DUPLICATE_DETECTION).build();
    boolean budget = false;
    String originalJournal = null;
    boolean schema = false;
    boolean projection = false;
    boolean firstLayerRules = false, sourceManifestReference = false;
    String schemaName = null;
    String normalizedProjection = null, sharedPriorPromptDigest = null;
    JsonNode campaign = null, frontendWitness = null;
    Set<String> rootFields = new LinkedHashSet<>();
    try (var stream =
            new DigestInputStream(Files.newInputStream(file, LinkOption.NOFOLLOW_LINKS), digest);
        JsonParser parser = factory.createParser(stream)) {
      if (parser.nextToken() != JsonToken.START_OBJECT)
        throw invalid("ONTOLOGY_SCOPED_CONTEXT_INVALID");
      while (parser.nextToken() != JsonToken.END_OBJECT) {
        if (parser.currentToken() != JsonToken.FIELD_NAME)
          throw invalid("ONTOLOGY_SCOPED_CONTEXT_INVALID");
        String field = parser.currentName();
        if (!Set.of(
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
                "orchestration",
                "modelEvidenceProjection",
                "firstLayerRules", "readingCampaign", "savedFrontendProjection")
            .contains(field)) {
          throw invalid("ONTOLOGY_SCOPED_CONTEXT_INVALID");
        }
        rootFields.add(field);
        JsonToken token = parser.nextToken();
        if ("schemaVersion".equals(field)) {
          schemaName = token == JsonToken.VALUE_STRING ? parser.getText() : null;
          schema =
              token == JsonToken.VALUE_STRING
                  && (context.nativeCorrectionTarget() != null
                      ? "model-job-execution-config-v17".equals(parser.getText())
                      : context.sourceSelectionReading() != null
                      ? "ontology-source-selection-reading-execution".equals(parser.getText())
                      : affectedTaskRefs.isEmpty()
                          ? (context.scopedBinding().firstLayerValidationPolicy() != null
                              ? usesSourceValidatedUseConfiguration(parser.getText())
                              : context.scopedBinding().modelEvidenceProjection() == null
                              ? "model-job-execution-config-v12".equals(parser.getText())
                              : "model-job-execution-config-v30".equals(parser.getText()))
                          : "model-job-execution-config-v16".equals(parser.getText()));
        } else if ("modelEvidenceProjection".equals(field)) {
          JsonNode rule = new com.fasterxml.jackson.databind.ObjectMapper().readTree(parser);
          projection = rule.isObject() && rule.size() == 1 && rule.path("ruleVersion").isTextual()
              && rule.path("ruleVersion").textValue().equals(context.scopedBinding().modelEvidenceProjection());
        } else if ("firstLayerRules".equals(field)) {
          JsonNode rules = new com.fasterxml.jackson.databind.ObjectMapper().readTree(parser);
          firstLayerRules = validFirstLayerRules(rules)
              && rules.path("validationPolicy").asText().equals(context.scopedBinding().firstLayerValidationPolicy());
        } else if ("readingCampaign".equals(field)) {
          campaign = new com.fasterxml.jackson.databind.ObjectMapper().readTree(parser);
        } else if ("savedFrontendProjection".equals(field)) {
          frontendWitness = new com.fasterxml.jackson.databind.ObjectMapper().readTree(parser);
        } else if ("normalizedConfig".equals(field)) {
          var config = readFrozenConfiguration(parser);
          originalJournal = config.journal();
          normalizedProjection = config.projection();
        } else if ("useExecution".equals(field) && context.sourceSelectionReading() != null) {
          var verified = readSourceSharedUseExecution(parser, context.manifest());
          sourceManifestReference = verified.valid();
          sharedPriorPromptDigest = verified.sharedPriorPromptDigest();
        } else if ("useExecution".equals(field)
            && org.sourceanalysis.app.analysis.interpretation.ontology.OntologyRequestFactory.SCOPED_SHARED_PRIOR_READING_PROJECTION
                .equals(context.scopedBinding().modelEvidenceProjection())) {
          sharedPriorPromptDigest = readSharedPriorPromptDigest(parser);
        } else if ("orchestration".equals(field)) {
          budget = readFrozenBudget(parser, proof, affectedTaskRefs, inputs, context);
        } else {
          if ("refinementExecution".equals(field)
              ? token != JsonToken.VALUE_NULL
              : token != JsonToken.START_OBJECT) throw invalid("ONTOLOGY_SCOPED_CONTEXT_INVALID");
          parser.skipChildren();
        }
      }
      if (parser.nextToken() != null) throw invalid("ONTOLOGY_SCOPED_CONTEXT_INVALID");
    }
    if (!hash.equals(java.util.HexFormat.of().formatHex(digest.digest()))
        || !schema
        || !rootFields.equals(
            context.scopedBinding().firstLayerValidationPolicy() != null ? frozenUseFields(schemaName, campaign != null, frontendWitness != null) :
            context.scopedBinding().modelEvidenceProjection() != null ? Set.of(
                "schemaVersion", "normalizedConfig", "profile", "sourceBasis", "upstreamRefs",
                "selectedScope", "manifest", "outputControls", "modelSettings", "useExecution",
                "refinementExecution", "orchestration", "modelEvidenceProjection") : Set.of(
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
                "orchestration"))
        || ((OntologyUsePublicationContract.SEPARATED_MODEL_EVIDENCE_CONFIGURATION.equals(schemaName)
                || "ontology-source-selection-reading-execution".equals(schemaName))
            != org.sourceanalysis.app.analysis.interpretation.ontology.OntologyRequestFactory.isScopedReadingProjection(
                context.scopedBinding().modelEvidenceProjection()))
        || (org.sourceanalysis.app.analysis.interpretation.ontology.OntologyRequestFactory.SCOPED_SHARED_PRIOR_READING_PROJECTION
            .equals(context.scopedBinding().modelEvidenceProjection())
            && (!context.scopedBinding().modelEvidenceProjection().equals(normalizedProjection)
                || !org.sourceanalysis.app.analysis.interpretation.ontology.OntologyRequestFactory.sharedPriorReadingPromptSha256().equals(sharedPriorPromptDigest)))
        || (context.sourceSelectionReading() != null && !sourceManifestReference)
        || (context.scopedBinding().modelEvidenceProjection() != null && !projection)
        || (context.scopedBinding().firstLayerValidationPolicy() != null && !firstLayerRules)
        || originalJournal == null
        || !Path.of(originalJournal).equals(journal)
        || !budget) {
      throw invalid("ONTOLOGY_SCOPED_CONTEXT_INVALID");
    }
    verifyFrozenFrontendWitness(schemaName, frontendWitness, context.corpus().provenance().get("savedFrontendProjection"));
    verifyFrozenCampaign(campaign, journal, proof);
  }

  private static boolean matchesScopedSubsetProducer(List<String> affected,
      org.sourceanalysis.app.artifact.ModuleReceipt receipt) {
    return affected.isEmpty() ? OntologyUsePublicationContract.isCompleteScopedProducer(receipt.moduleVersion())
        : "v9".equals(receipt.moduleVersion()) || OntologyCheckpointReader.isSourceSelectionReceipt(receipt);
  }

  private static boolean usesSourceValidatedUseConfiguration(String schema) {
    return "model-job-execution-config-v38".equals(schema)
        || "ontology-source-selection-reading-execution".equals(schema)
        || OntologyUsePublicationContract.usesSharedSourceBodyConfiguration(schema)
        || OntologyUsePublicationContract.EXECUTION_CONFIGURATION.equals(schema)
        || OntologyUsePublicationContract.AUTHORIZED_EXECUTION_CONFIGURATION.equals(schema)
        || OntologyUsePublicationContract.SAVED_FRONTEND_EXECUTION_CONFIGURATION.equals(schema);
  }

  /** Exact extension shape shared by current execution and authenticated predecessor reading. */
  private static Set<String> frozenUseFields(String schema, boolean campaign) {
    return frozenUseFields(schema, campaign,
        OntologyUsePublicationContract.SAVED_FRONTEND_EXECUTION_CONFIGURATION.equals(schema));
  }

  private static Set<String> frozenUseFields(String schema, boolean campaign, boolean savedWitness) {
    boolean shared = OntologyUsePublicationContract.usesSharedSourceBodyConfiguration(schema);
    boolean saved = OntologyUsePublicationContract.SAVED_FRONTEND_EXECUTION_CONFIGURATION.equals(schema);
    boolean authorized = OntologyUsePublicationContract.AUTHORIZED_EXECUTION_CONFIGURATION.equals(schema);
    boolean sourceSelection = "ontology-source-selection-reading-execution".equals(schema);
    if (!usesSourceValidatedUseConfiguration(schema) || authorized && !campaign
        || sourceSelection && !campaign
        || campaign && !authorized && !saved && !shared && !sourceSelection
        || !shared && !sourceSelection && savedWitness != saved) throw invalid("ONTOLOGY_SCOPED_CONTEXT_INVALID");
    Set<String> fields = new LinkedHashSet<>(Set.of("schemaVersion", "normalizedConfig", "profile",
        "sourceBasis", "upstreamRefs", "selectedScope", "manifest", "outputControls", "modelSettings",
        "useExecution", "refinementExecution", "orchestration", "modelEvidenceProjection", "firstLayerRules"));
    if (savedWitness) fields.add("savedFrontendProjection");
    if (campaign) fields.add("readingCampaign");
    return Set.copyOf(fields);
  }

  private static void verifyFrozenFrontendWitness(String schema, JsonNode witness, JsonNode reopened) {
    if (OntologyUsePublicationContract.SAVED_FRONTEND_EXECUTION_CONFIGURATION.equals(schema)
        || (OntologyUsePublicationContract.usesSharedSourceBodyConfiguration(schema)
            || "ontology-source-selection-reading-execution".equals(schema)) && reopened != null) {
      if (witness == null || !witness.isObject() || !witness.equals(reopened))
        throw invalid("ONTOLOGY_SCOPED_CONTEXT_INVALID");
    } else if (witness != null) throw invalid("ONTOLOGY_SCOPED_CONTEXT_INVALID");
  }

  /** Authenticate a predecessor's campaign against its own frozen budget and scope. */
  private static void verifyPriorFrozenCampaign(JsonNode campaign, JsonNode budget,
      JsonNode receipt, JsonNode basis, Path journal) {
    if (budget == null || !budget.isObject() || budget.size() != 7
        || !budget.has("maxStarts") || !budget.has("maxConcurrency")
        || !budget.has("cohortMaxConcurrency") || !budget.has("quotaScope")
        || !budget.has("cohortId") || !budget.has("sourceBasisSha256")
        || !budget.has("completeGeneratedEntryIds")
        || !budget.path("maxStarts").isIntegralNumber() || !budget.path("maxStarts").canConvertToInt()
        || !budget.path("maxConcurrency").isIntegralNumber() || !budget.path("maxConcurrency").canConvertToInt()
        || !budget.path("cohortMaxConcurrency").isIntegralNumber() || !budget.path("cohortMaxConcurrency").canConvertToInt()
        || !budget.path("quotaScope").isTextual() || !budget.path("cohortId").isTextual()
        || !budget.path("sourceBasisSha256").isTextual()
        || !budget.path("completeGeneratedEntryIds").isArray()
        || receipt == null || !receipt.isObject()
        || !budget.path("completeGeneratedEntryIds").equals(receipt.path("entryIds"))
        || basis == null || !basis.isObject()
        || !canonicalHash(basis).equals(budget.path("sourceBasisSha256").textValue()))
      throw invalid("ONTOLOGY_SCOPED_CONTEXT_INVALID");
    List<String> entries = new ArrayList<>();
    for (JsonNode entry : budget.path("completeGeneratedEntryIds")) {
      if (!entry.isTextual()) throw invalid("ONTOLOGY_SCOPED_CONTEXT_INVALID");
      entries.add(entry.textValue());
    }
    var proof = new OntologyUseExecutionContext.ScopedReadingBudgetProof(
        journal, budget.path("cohortId").textValue(), budget.path("sourceBasisSha256").textValue(),
        entries, budget.path("maxStarts").intValue(), budget.path("maxConcurrency").intValue(),
        budget.path("cohortMaxConcurrency").intValue(), budget.path("quotaScope").textValue());
    verifyFrozenCampaign(campaign, journal, proof);
  }

  /** Reopen the exact authorization, never allocate or refill a campaign at this boundary. */
  private static void verifyFrozenCampaign(JsonNode campaign, Path journal,
      OntologyUseExecutionContext.ScopedReadingBudgetProof proof) {
    if (campaign == null) return;
    if (!campaign.isObject() || campaign.size() != 2 || !campaign.path("priorBudget").isObject()
        || !campaign.path("authorization").isObject()) throw invalid("ONTOLOGY_SCOPED_CONTEXT_INVALID");
    JsonNode prior = campaign.path("priorBudget");
    if (prior.size() != 5 || !prior.path("entryIds").isArray()) throw invalid("ONTOLOGY_SCOPED_CONTEXT_INVALID");
    List<String> entries = new ArrayList<>();
    for (JsonNode entry : prior.path("entryIds")) {
      if (!entry.isTextual()) throw invalid("ONTOLOGY_SCOPED_CONTEXT_INVALID");
      entries.add(entry.textValue());
    }
    var store = new PrivateModelJobResultStore(journal,
        AnalysisRunId.parse("analysis-run:" + proof.cohortId()), "frozen-reading-campaign-verification");
    var parent = store.reopenOntologyReadingBudget(prior.path("cohortId").asText(),
        prior.path("sourceBasisSha256").asText(), entries, prior.path("maxStarts").asInt(),
        prior.path("maxConcurrency").asInt());
    var actual = store.reopenAuthorizedReadingCampaign(parent, (ObjectNode) campaign.path("authorization"));
    if (!actual.cohortId().equals(proof.cohortId())
        || !actual.sourceBasisSha256().equals(proof.sourceBasisSha256())
        || !actual.entryIds().equals(proof.completeGeneratedEntryIds())
        || actual.maxStarts() != proof.maxStarts()
        || actual.maxConcurrency() != proof.cohortMaxConcurrency()) throw invalid("ONTOLOGY_SCOPED_CONTEXT_INVALID");
  }

  private static boolean validFirstLayerRules(JsonNode rules) {
    return rules != null && rules.isObject() && rules.size() == 2
        && org.sourceanalysis.app.analysis.interpretation.ontology.OntologyRequestFactory.FIRST_LAYER_MATERIAL_V2.equals(rules.path("materialProjection").asText())
        && org.sourceanalysis.app.analysis.interpretation.ontology.OntologyRequestFactory.supportsFirstLayerValidationPolicy(rules.path("validationPolicy").asText());
  }

  private record FrozenConfigurationFields(String journal, String projection) {}

  private record SourceSharedUseExecution(boolean valid, String sharedPriorPromptDigest) {}

  /** Compare the frozen path-free reference to Runtime's already authenticated manifest. */
  private static SourceSharedUseExecution readSourceSharedUseExecution(
      JsonParser parser, UseTaskManifest manifest) throws IOException {
    if (parser.currentToken() != JsonToken.START_OBJECT
        || !OntologyUsePublicationContract.SHARED_MATERIALS_MANIFEST_SCHEMA.equals(manifest.storageSchemaVersion()))
      throw invalid("ONTOLOGY_SCOPED_CONTEXT_INVALID");
    Set<String> fields = new LinkedHashSet<>();
    boolean reference = false, logical = false, material = false;
    String promptDigest = null;
    while (parser.nextToken() != JsonToken.END_OBJECT) {
      if (parser.currentToken() != JsonToken.FIELD_NAME) throw invalid("ONTOLOGY_SCOPED_CONTEXT_INVALID");
      String field = parser.currentName(); fields.add(field); parser.nextToken();
      if ("useManifest".equals(field)) reference = matchesSourceSharedManifestReference(parser, manifest);
      else if ("useManifestSha256".equals(field)) logical = parser.currentToken() == JsonToken.VALUE_STRING
          && manifest.canonicalSha256().equals(parser.getText());
      else if ("materialFingerprint".equals(field)) material = parser.currentToken() == JsonToken.VALUE_STRING
          && manifest.materialFingerprint().equals(parser.getText());
      else if ("resourceDigests".equals(field)) {
        JsonNode resources = new com.fasterxml.jackson.databind.ObjectMapper().readTree(parser);
        promptDigest = resources.path("sharedPriorReadingCommonSha256").asText(null);
      } else parser.skipChildren();
    }
    return new SourceSharedUseExecution(reference && logical && material && fields.equals(Set.of(
        "useManifest", "useManifestSha256", "materialFingerprint", "expandedTaskRefs",
        "expandedSelectionSha256", "frontendTool", "frontendLocators", "resourceDigests",
        "executionBinding")), promptDigest);
  }

  private static boolean matchesSourceSharedManifestReference(JsonParser parser, UseTaskManifest manifest)
      throws IOException {
    if (parser.currentToken() != JsonToken.START_OBJECT) throw invalid("ONTOLOGY_SCOPED_CONTEXT_INVALID");
    java.util.Map<String, String> expected = java.util.Map.of(
        "schemaVersion", "ontology-use-shared-materials-manifest-reference",
        "storageSha256", manifest.storageSha256(), "sourceKey", manifest.sourceKey(),
        "logicalSha256", manifest.canonicalSha256(), "materialFingerprint", manifest.materialFingerprint());
    Set<String> fields = new LinkedHashSet<>();
    boolean matches = true;
    while (parser.nextToken() != JsonToken.END_OBJECT) {
      if (parser.currentToken() != JsonToken.FIELD_NAME) throw invalid("ONTOLOGY_SCOPED_CONTEXT_INVALID");
      String field = parser.currentName(); fields.add(field);
      JsonToken token = parser.nextToken();
      if (token != JsonToken.VALUE_STRING || !Objects.equals(expected.get(field), parser.getText())) matches = false;
      parser.skipChildren();
    }
    return matches && fields.equals(expected.keySet());
  }

  private static FrozenConfigurationFields readFrozenConfiguration(JsonParser parser) throws IOException {
    if (parser.currentToken() != JsonToken.START_OBJECT)
      throw invalid("ONTOLOGY_SCOPED_CONTEXT_INVALID");
    String journal = null, projection = null;
    while (parser.nextToken() != JsonToken.END_OBJECT) {
      if (parser.currentToken() != JsonToken.FIELD_NAME)
        throw invalid("ONTOLOGY_SCOPED_CONTEXT_INVALID");
      String field = parser.currentName();
      parser.nextToken();
      if ("paths".equals(field)) {
        if (parser.currentToken() != JsonToken.START_OBJECT)
          throw invalid("ONTOLOGY_SCOPED_CONTEXT_INVALID");
        while (parser.nextToken() != JsonToken.END_OBJECT) {
          if (parser.currentToken() != JsonToken.FIELD_NAME)
            throw invalid("ONTOLOGY_SCOPED_CONTEXT_INVALID");
          String pathField = parser.currentName();
          JsonToken token = parser.nextToken();
          if ("journalDirectory".equals(pathField)) {
            if (token != JsonToken.VALUE_STRING) throw invalid("ONTOLOGY_SCOPED_CONTEXT_INVALID");
            journal = parser.getText();
          } else parser.skipChildren();
        }
      } else if ("ontology".equals(field) && parser.currentToken() == JsonToken.START_OBJECT) {
        while (parser.nextToken() != JsonToken.END_OBJECT) {
          if (parser.currentToken() != JsonToken.FIELD_NAME) throw invalid("ONTOLOGY_SCOPED_CONTEXT_INVALID");
          String name = parser.currentName();
          JsonToken token = parser.nextToken();
          if ("modelEvidenceProjection".equals(name) && token == JsonToken.VALUE_STRING)
            projection = parser.getText();
          else parser.skipChildren();
        }
      } else parser.skipChildren();
    }
    return new FrozenConfigurationFields(journal, projection);
  }

  private static String readSharedPriorPromptDigest(JsonParser parser) throws IOException {
    if (parser.currentToken() != JsonToken.START_OBJECT) throw invalid("ONTOLOGY_SCOPED_CONTEXT_INVALID");
    String digest = null;
    while (parser.nextToken() != JsonToken.END_OBJECT) {
      if (parser.currentToken() != JsonToken.FIELD_NAME) throw invalid("ONTOLOGY_SCOPED_CONTEXT_INVALID");
      String field = parser.currentName();
      parser.nextToken();
      if ("resourceDigests".equals(field)) {
        JsonNode resources = new com.fasterxml.jackson.databind.ObjectMapper().readTree(parser);
        digest = resources.path("sharedPriorReadingCommonSha256").asText(null);
      } else parser.skipChildren();
    }
    return digest;
  }

  private static boolean readFrozenBudget(
      JsonParser parser, OntologyUseExecutionContext.ScopedReadingBudgetProof proof,
      List<String> affectedTaskRefs, OntologyRunInputs inputs, OntologyUseExecutionContext context)
      throws IOException {
    if (parser.currentToken() != JsonToken.START_OBJECT)
      throw invalid("ONTOLOGY_SCOPED_CONTEXT_INVALID");
    boolean validBudget = false;
    boolean validScope = false;
    JsonNode goalWire = null;
    String goalSha = null;
    String feedbackPromptSha = null;
    JsonNode sourceGoal = null;
    String modelProtocol = null;
    var nativeTarget = context.nativeCorrectionTarget();
    var sourceSelection = context.sourceSelectionReading();
    Set<String> fields = new LinkedHashSet<>();
    while (parser.nextToken() != JsonToken.END_OBJECT) {
      if (parser.currentToken() != JsonToken.FIELD_NAME)
        throw invalid("ONTOLOGY_SCOPED_CONTEXT_INVALID");
      String field = parser.currentName();
      if (!Set.of("scope", "readingKind", "prerequisiteRuns", "modelProtocol", "budget", "identity",
          "nativeReferenceRecordCorrectionGoal", "nativeReferenceRecordCorrectionGoalSha256", "feedbackPromptSha256")
          .contains(field) && !"sourceSelectionGoal".equals(field)) throw invalid("ONTOLOGY_SCOPED_CONTEXT_INVALID");
      fields.add(field);
      parser.nextToken();
      if ("budget".equals(field)) validBudget = matchesFrozenBudget(parser, proof);
      else if ("nativeReferenceRecordCorrectionGoal".equals(field)) goalWire = new com.fasterxml.jackson.databind.ObjectMapper().readTree(parser);
      else if ("nativeReferenceRecordCorrectionGoalSha256".equals(field)) goalSha = parser.getValueAsString();
      else if ("feedbackPromptSha256".equals(field)) feedbackPromptSha = parser.getValueAsString();
      else if ("sourceSelectionGoal".equals(field)) sourceGoal = new com.fasterxml.jackson.databind.ObjectMapper().readTree(parser);
      else if ("modelProtocol".equals(field)) modelProtocol = parser.getValueAsString();
      else if ("scope".equals(field)) {
        JsonNode scope = new com.fasterxml.jackson.databind.ObjectMapper().readTree(parser);
        JsonNode actual = scope.get("affectedTaskRefs");
        if (affectedTaskRefs.isEmpty()) validScope = actual == null;
        else {
          ArrayNode expected = com.fasterxml.jackson.databind.node.JsonNodeFactory.instance.arrayNode();
          affectedTaskRefs.forEach(expected::add);
          validScope = expected.equals(actual);
        }
      } else parser.skipChildren();
    }
    Set<String> expected = new LinkedHashSet<>(Set.of(
        "scope", "readingKind", "prerequisiteRuns", "modelProtocol", "budget", "identity"));
    if (nativeTarget != null) {
      expected.add("nativeReferenceRecordCorrectionGoal");
      expected.add("nativeReferenceRecordCorrectionGoalSha256");
      if (!(goalWire instanceof ObjectNode goalObject)) return false;
      var goal = org.sourceanalysis.app.analysis.knowledge.OntologyNativeReferenceRecordCorrectionGoal.parse(goalObject);
      ObjectNode feedback = nativeTarget.correctionFeedback();
      if (goal.priorNativeRAttempt() != null) {
        expected.add("feedbackPromptSha256");
        if (!org.sourceanalysis.app.analysis.interpretation.ontology.OntologyRequestFactory.feedbackPromptSha256().equals(feedbackPromptSha)) return false;
      }
      if (goal.priorNativeRAttempt() == null ? feedback != null
          : feedback == null || !goalObject.path("priorNativeRAttempt").equals(feedback.path("priorNativeRAttempt"))
              || !goalObject.path("namedErrors").equals(feedback.path("namedErrors"))) return false;
      if (!goal.canonicalSha256().equals(goalSha)
          || !goal.sourceBasisSha256().equals(nativeTarget.sourceBasisSha256())
          || !goal.useManifestSha256().equals(context.manifest().canonicalSha256())
          || !goal.scopeReceiptSha256().equals(inputs.scopeSelection().receiptSha256())
          || !goal.originalRecord().taskRef().equals(nativeTarget.taskRef())
          || !goal.originalRecord().category().equals(nativeTarget.category())
          || !goal.originalRecord().path().equals(nativeTarget.path())
          || !goal.originalCheckpoint().moduleReceiptSha256().value().equals(nativeTarget.originalReceiptSha256())
          || !goal.derivedStableIdentity(context.manifest().sourceKey()).equals(nativeTarget.stableIdentity())
          || !goal.historicalAttempts().equals(nativeTarget.history())
          || !affectedTaskRefs.equals(List.of(nativeTarget.taskRef()))) return false;
    }
    if (sourceSelection != null) {
      expected.add("sourceSelectionGoal"); expected.add("feedbackPromptSha256");
      if (!(sourceGoal instanceof ObjectNode declaration) || declaration.size() != 2
          || !declaration.path("path").isTextual()
          || !sourceSelection.authenticationSha256().equals(declaration.path("sha256").asText())
          || !sourceSelection.sourceBasisSha256().equals(proof.sourceBasisSha256())
          || !affectedTaskRefs.contains(sourceSelection.taskRef())
          || !org.sourceanalysis.app.analysis.interpretation.ontology.OntologyRequestFactory.feedbackPromptSha256().equals(feedbackPromptSha)
          || !org.sourceanalysis.app.analysis.interpretation.ontology.ReferenceReadingCapability.SOURCE_SELECTION_READING.catalogProtocol().equals(modelProtocol)) return false;
    }
    return validBudget && validScope && fields.equals(expected);
  }

  private static boolean matchesFrozenBudget(
      JsonParser parser, OntologyUseExecutionContext.ScopedReadingBudgetProof proof)
      throws IOException {
    if (parser.currentToken() != JsonToken.START_OBJECT)
      throw invalid("ONTOLOGY_SCOPED_CONTEXT_INVALID");
    Set<String> fields = new LinkedHashSet<>();
    while (parser.nextToken() != JsonToken.END_OBJECT) {
      if (parser.currentToken() != JsonToken.FIELD_NAME)
        throw invalid("ONTOLOGY_SCOPED_CONTEXT_INVALID");
      String field = parser.currentName();
      fields.add(field);
      JsonToken token = parser.nextToken();
      boolean matches =
          switch (field) {
            case "maxStarts" ->
                token == JsonToken.VALUE_NUMBER_INT && parser.getIntValue() == proof.maxStarts();
            case "maxConcurrency" ->
                token == JsonToken.VALUE_NUMBER_INT
                    && parser.getIntValue() == proof.maxConcurrency();
            case "cohortMaxConcurrency" ->
                token == JsonToken.VALUE_NUMBER_INT
                    && parser.getIntValue() == proof.cohortMaxConcurrency();
            case "quotaScope" ->
                token == JsonToken.VALUE_STRING && parser.getText().equals(proof.quotaScope());
            case "cohortId" ->
                token == JsonToken.VALUE_STRING && parser.getText().equals(proof.cohortId());
            case "sourceBasisSha256" ->
                token == JsonToken.VALUE_STRING
                    && parser.getText().equals(proof.sourceBasisSha256());
            case "completeGeneratedEntryIds" ->
                matchesFrozenEntries(parser, proof.completeGeneratedEntryIds());
            default -> false;
          };
      if (!matches) throw invalid("ONTOLOGY_SCOPED_CONTEXT_INVALID");
    }
    return fields.equals(
        Set.of(
            "maxStarts",
            "maxConcurrency",
            "quotaScope",
            "cohortId",
            "sourceBasisSha256",
            "completeGeneratedEntryIds",
            "cohortMaxConcurrency"));
  }

  private static boolean matchesFrozenEntries(JsonParser parser, List<String> expected)
      throws IOException {
    if (parser.currentToken() != JsonToken.START_ARRAY) return false;
    int index = 0;
    while (parser.nextToken() != JsonToken.END_ARRAY) {
      if (parser.currentToken() != JsonToken.VALUE_STRING
          || index >= expected.size()
          || !parser.getText().equals(expected.get(index++))) return false;
    }
    return index == expected.size();
  }

  private PrivateModelJobResultStore.ReadingBudgetBinding scopedReadingBudget(
      ModelJobExecutionConfiguration configuration,
      AnalysisRunId runId,
      OntologyUseExecutionContext.ScopedBinding scoped,
      String phase) {
    var proof = scoped.readingBudgetProof();
    if (proof == null
        || !runId.equals(configuration.runId())
        || configuration.maxConcurrentJobs() != proof.maxConcurrency()) {
      throw invalid("ONTOLOGY_SCOPED_CONTEXT_INVALID");
    }
    try {
      if (!configuration
          .journalDirectory()
          .toRealPath()
          .equals(proof.journalDirectory().toRealPath())) {
        throw invalid("ONTOLOGY_SCOPED_CONTEXT_INVALID");
      }
      var actual =
          new PrivateModelJobResultStore(configuration.journalDirectory(), runId, phase)
              .bindFrozenOntologyReadingBudget(
                  proof.cohortId(), proof.sourceBasisSha256(),
                  proof.completeGeneratedEntryIds(),
                  proof.maxStarts(),
                  proof.cohortMaxConcurrency());
      if (!actual.cohortId().equals(proof.cohortId())
          || !actual.sourceBasisSha256().equals(proof.sourceBasisSha256())
          || !actual.entryIds().equals(proof.completeGeneratedEntryIds())
          || actual.maxStarts() != proof.maxStarts()
          || actual.maxConcurrency() != proof.cohortMaxConcurrency()) {
        throw invalid("ONTOLOGY_SCOPED_CONTEXT_INVALID");
      }
      return actual;
    } catch (java.io.IOException | SecurityException invalidJournal) {
      throw invalid("ONTOLOGY_SCOPED_CONTEXT_INVALID");
    }
  }

  private AnalysisRunOutput executeScopedLocal(
      AnalysisRunId runId,
      OntologyRunInputs inputs,
      SelectedSourceBasis sourceBasis,
      ArtifactControls outputControls,
      OntologyUseExecutionContext context) {
    UseTaskManifest manifest = context.manifest();
    OntologyUseExecutionContext.ScopedBinding binding = context.scopedBinding();
    List<String> finalRefs = inputs.selectedTaskRefs().stream().sorted().toList();
    List<UseTaskManifest.Task> selected = finalRefs.stream().map(manifest::task).toList();
    requireExactUseClosure(context, selected);
    List<String> eligibleLocalRefs = taskRefs(selected, OntologyUseKind.LOCAL);
    List<String> localRefs = binding.affectedTaskRefs().isEmpty()
        ? eligibleLocalRefs : binding.affectedTaskRefs();
    if (!eligibleLocalRefs.containsAll(localRefs)) throw invalid("ONTOLOGY_SCOPED_CONTEXT_INVALID");
    if (localRefs.isEmpty()) throw invalid("ONTOLOGY_SCOPED_CONTEXT_INVALID");
    ArrayNode finalArray = com.fasterxml.jackson.databind.node.JsonNodeFactory.instance.arrayNode();
    finalRefs.forEach(finalArray::add);
    String finalHash = canonicalHash(finalArray);
    Map<String, PreparedOntologyUseRequest> prepared = new LinkedHashMap<>();
    Map<String, OntologyUseJobOutcome> outcomes = new LinkedHashMap<>();
    OntologyRequestFactory factory = new OntologyRequestFactory(binding.modelEvidenceProjection(), binding.firstLayerValidationPolicy());
    for (String ref : localRefs) {
      try {
        prepared.put(
            ref,
            factory.prepareScopedLocalUse(
                manifest,
                ref,
                context.corpus(),
                context.materials(),
                inputs.profile(),
                context.providerExecutionIdentity(),
                inputs.scopeSelection().receiptSha256(),
                finalHash,
                binding.readingKind(),
                binding.modelProtocol(OntologyUseKind.LOCAL)));
      } catch (IllegalArgumentException blocked) {
        String code = localPreparationBlockCode(blocked);
        if (code == null) throw blocked;
        outcomes.put(
            ref,
            scopedPreparationBlocked(ref, OntologyUseKind.LOCAL, "ontologySingleEntry", code, blocked,
                !binding.affectedTaskRefs().isEmpty()));
      }
    }
    if (!prepared.isEmpty()) {
      ModelJobExecutionConfiguration configuration = requireConfiguration(runId, inputs.profile());
      requireUseBinding(configuration, context.providerExecutionIdentity());
      OntologyUseRoundResultSet executed =
          new OntologyTaskExecutor(configuration, savedOutcomesOnly)
              .executeUses(
                  List.copyOf(prepared.values()),
                  "ontologySingleEntry",
                  scopedReadingBudget(configuration, runId, binding, "ontology-single-entry"));
      for (OntologyUseJobOutcome outcome : executed.outcomes()) {
        if (outcomes.putIfAbsent(outcome.taskRef(), outcome) != null) {
          throw invalid("ONTOLOGY_USE_DUPLICATE_LOCAL_OUTCOME");
        }
      }
    }
    List<OntologyUseJobOutcome> ordered = new ArrayList<>();
    for (String ref : localRefs) {
      OntologyUseJobOutcome outcome = outcomes.get(ref);
      if (outcome == null) throw invalid("ONTOLOGY_USE_LOCAL_OUTCOME_MISSING");
      ordered.add(outcome);
    }
    OntologyUseRoundResultSet results = new OntologyUseRoundResultSet(ordered);
    requireExactUseOutcomes(results, localRefs, OntologyUseKind.LOCAL);
    ModulePublicationReference checkpoint =
        new OntologyCheckpointPublisher(modules, binding.modelEvidenceProjection(), binding.firstLayerValidationPolicy())
            .withSemanticPublication(binding.semanticPublication())
            .publishScopedLocal(
                runId,
                outputControls,
                inputs.evidenceInput().step05Reference(),
                sourceBasis,
                manifest,
                context.materials(),
                results,
                binding.pageSelection(),
                binding.explicitLegacyTaskRefs(),
                finalRefs,
                binding.readingKind(),
                inputs.profile(),
                prepared,
                binding.affectedTaskRefs());
    boolean contractComplete = allContractComplete(results);
    boolean requiredScopeComplete =
        allUseRefs(manifest, OntologyUseKind.LOCAL).equals(localRefs)
            && results.executionComplete()
            && contractComplete;
    return AnalysisRunOutput.ontology(
        new OntologyRunOutput(
            OntologyRunOutput.Kind.ONTOLOGY_SCOPED_SINGLE,
            checkpoint,
            null,
            inputs.evidenceInput().step05Reference(),
            sourceBasis,
            inputs.manifestFingerprint(),
            results.executionComplete(),
            contractComplete,
            requiredScopeComplete,
            contractComplete ? "CANDIDATE_UNREVIEWED" : "CONTRACT_INVALID"));
  }

  private AnalysisRunOutput executeScopedComputation(
      AnalysisRunId runId,
      OntologyRunInputs inputs,
      SelectedSourceBasis sourceBasis,
      ArtifactControls outputControls,
      OntologyUseExecutionContext context) {
    UseTaskManifest manifest = context.manifest();
    OntologyUseExecutionContext.ScopedBinding binding = context.scopedBinding();
    List<String> finalRefs = inputs.selectedTaskRefs().stream().sorted().toList();
    List<UseTaskManifest.Task> selected = finalRefs.stream().map(manifest::task).toList();
    requireExactUseClosure(context, selected);
    List<String> stage = affectedStage(binding, taskRefs(selected, OntologyUseKind.COMPUTATION));
    if (stage.isEmpty()) throw invalid("ONTOLOGY_SCOPED_CONTEXT_INVALID");
    ArrayNode finalArray = com.fasterxml.jackson.databind.node.JsonNodeFactory.instance.arrayNode();
    finalRefs.forEach(finalArray::add);
    String finalHash = canonicalHash(finalArray);
    Map<String, PreparedOntologyUseRequest> prepared = new LinkedHashMap<>();
    Map<String, OntologyUseJobOutcome> outcomes = new LinkedHashMap<>();
    OntologyRequestFactory factory = new OntologyRequestFactory(binding.modelEvidenceProjection(), binding.firstLayerValidationPolicy());
    for (String ref : stage) {
      try {
        prepared.put(
            ref,
            factory.prepareScopedComputationUse(
                manifest,
                ref,
                context.corpus(),
                context.materials(),
                inputs.profile(),
                context.providerExecutionIdentity(),
                inputs.scopeSelection().receiptSha256(),
                finalHash,
                binding.readingKind(),
                binding.modelProtocol(OntologyUseKind.COMPUTATION)));
      } catch (IllegalArgumentException blocked) {
        String code = localPreparationBlockCode(blocked);
        if (code == null) throw blocked;
        outcomes.put(
            ref,
            scopedPreparationBlocked(ref, OntologyUseKind.COMPUTATION, "ontologyEntryPair", code, blocked,
                !binding.affectedTaskRefs().isEmpty()));
      }
    }
    if (!prepared.isEmpty()) {
      ModelJobExecutionConfiguration configuration = requireConfiguration(runId, inputs.profile());
      requireUseBinding(configuration, context.providerExecutionIdentity());
      OntologyUseRoundResultSet executed =
          new OntologyTaskExecutor(configuration, savedOutcomesOnly)
              .executeUses(
                  List.copyOf(prepared.values()),
                  "ontologyEntryPair",
                  scopedReadingBudget(configuration, runId, binding, "ontology-entry-pair"));
      for (OntologyUseJobOutcome outcome : executed.outcomes()) {
        if (outcomes.putIfAbsent(outcome.taskRef(), outcome) != null)
          throw invalid("ONTOLOGY_USE_DUPLICATE_COMPUTATION_OUTCOME");
      }
    }
    List<OntologyUseJobOutcome> ordered = new ArrayList<>();
    for (String ref : stage) {
      OntologyUseJobOutcome outcome = outcomes.get(ref);
      if (outcome == null) throw invalid("ONTOLOGY_USE_COMPUTATION_OUTCOME_MISSING");
      ordered.add(outcome);
    }
    OntologyUseRoundResultSet results = new OntologyUseRoundResultSet(ordered);
    requireExactUseOutcomes(results, stage, OntologyUseKind.COMPUTATION);
    OntologyPublication publication =
        new OntologyCatalogPublisher(modules, steps, modules, outputControls, binding.modelEvidenceProjection(), scopedProjectionVerifier, binding.firstLayerValidationPolicy())
            .withSemanticUsePublication(binding.semanticPublication())
            .publishScopedComputation(
                runId,
                outputControls,
                inputs.evidenceInput().step05Reference(),
                sourceBasis,
                manifest,
                context.materials(),
                results,
                binding.pageSelection(),
                binding.explicitLegacyTaskRefs(),
                finalRefs,
                binding.readingKind(),
                inputs.profile(),
                prepared,
                binding.affectedTaskRefs());
    boolean contractComplete = allContractComplete(results);
    boolean requiredScopeComplete =
        allUseRefs(manifest, OntologyUseKind.COMPUTATION).equals(stage)
            && results.executionComplete()
            && contractComplete;
    return AnalysisRunOutput.ontology(
        new OntologyRunOutput(
            OntologyRunOutput.Kind.ONTOLOGY_SCOPED_CATALOG,
            null,
            publication.checkpoint(),
            inputs.evidenceInput().step05Reference(),
            sourceBasis,
            inputs.manifestFingerprint(),
            results.executionComplete(),
            contractComplete,
            requiredScopeComplete,
            contractComplete ? "CANDIDATE_UNREVIEWED" : "CONTRACT_INVALID"));
  }

  private AnalysisRunOutput executeScopedReference(
      AnalysisRunId runId,
      OntologyRunInputs inputs,
      SelectedSourceBasis sourceBasis,
      ArtifactControls outputControls,
      OntologyUseExecutionContext context,
      List<AuthenticatedLocal> authenticatedLocals) {
    UseTaskManifest manifest = context.manifest();
    OntologyUseExecutionContext.ScopedBinding binding = context.scopedBinding();
    List<String> finalRefs = inputs.selectedTaskRefs().stream().sorted().toList();
    List<UseTaskManifest.Task> selected = finalRefs.stream().map(manifest::task).toList();
    requireExactUseClosure(context, selected);
    List<String> stage = affectedStage(binding, taskRefs(selected, OntologyUseKind.REFERENCE));
    if (stage.isEmpty()) throw invalid("ONTOLOGY_SCOPED_CONTEXT_INVALID");
    ArrayNode finalArray = com.fasterxml.jackson.databind.node.JsonNodeFactory.instance.arrayNode();
    finalRefs.forEach(finalArray::add);
    String finalHash = canonicalHash(finalArray);
    Map<String, OntologyUsePrerequisites.Snapshot> snapshots = new LinkedHashMap<>();
    for (AuthenticatedLocal authenticated : authenticatedLocals) {
      for (OntologyUsePublishedOutcome local : authenticated.outcomes()) {
        if (local.structureValid() && local.response().isPresent()) {
          ObjectNode validation = local.validation();
          List<OntologyRecordRef> refs = scopedValidReferences(validation);
          validation.remove(
              List.of(
                  "structureValid",
                  "contractComplete",
                  "semanticReviewState",
                  "validReferenceCatalog",
                  "admission"));
          OntologyUsePrerequisites.Snapshot snapshot =
              new OntologyUsePrerequisites.Snapshot(
                  local.taskRef(), local.kind(), local.response().get(), validation, refs);
          try {
            OntologyUsePrerequisites.of(List.of(snapshot));
            snapshots.put(local.taskRef(), snapshot);
          } catch (IllegalArgumentException unusable) {
            // An authentic but unusable local outcome blocks its dependents.
          }
        }
      }
    }
    Map<String, PreparedOntologyUseRequest> prepared = new LinkedHashMap<>();
    Map<String, OntologyUsePrerequisites> prerequisites = new LinkedHashMap<>();
    Map<String, OntologyUseJobOutcome> outcomes = new LinkedHashMap<>();
    OntologyRequestFactory factory = new OntologyRequestFactory(binding.modelEvidenceProjection(), binding.firstLayerValidationPolicy());
    for (String ref : stage) {
      List<OntologyUsePrerequisites.Snapshot> dependencies = new ArrayList<>();
      boolean missing = false;
      for (String dependency : manifest.task(ref).dependencyTaskRefs()) {
        OntologyUsePrerequisites.Snapshot snapshot = snapshots.get(dependency);
        if (snapshot == null) missing = true;
        else dependencies.add(snapshot);
      }
      if (missing) {
        outcomes.put(
            ref,
            OntologyUseJobOutcome.blocked(
                ref, OntologyUseKind.REFERENCE, "ontologyEntryPair", "MISSING_REQUIRED_SOURCE"));
        continue;
      }
      OntologyUsePrerequisites taskPrerequisites = OntologyUsePrerequisites.of(dependencies);
      try {
        prepared.put(
            ref,
            factory.prepareScopedRelationUse(
                manifest,
                ref,
                context.corpus(),
                context.materials(),
                taskPrerequisites,
                inputs.profile(),
                context.providerExecutionIdentity(),
                inputs.scopeSelection().receiptSha256(),
                finalHash,
                OntologyUseKind.REFERENCE,
                binding.affectedTaskRefs().isEmpty()
                    ? org.sourceanalysis.app.analysis.interpretation.ontology.ReferenceReadingCapability
                        .forOrdinaryReading(binding.firstLayerValidationPolicy()).referenceProtocol()
                    : binding.referenceProtocol(),
                inputs.scopeSelection().prerequisiteRuns(), context.nativeCorrectionTarget()));
        prerequisites.put(ref, taskPrerequisites);
        if (!binding.affectedTaskRefs().isEmpty()) {
          if (!prepared.get(ref).packet().sourceMap().has("referencePriorCorroboration"))
            throw invalid("REFERENCE_AUTHORITY_MISSING");
          org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUseRequestAssembler.verifyReferenceAuthority(
              manifest, ref, prepared.get(ref).packet().sourceMap(), taskPrerequisites,
                  binding.referenceProtocol(), prepared.get(ref).packet().input());
          org.sourceanalysis.app.analysis.interpretation.ontology.OntologySourceSupport.verifyIssuedEvidenceUnits(
              manifest, ref, prepared.get(ref).packet().sourceMap(), sourceBasis,
              Objects.requireNonNull(context.verifiedSourceTexts(), "verified source texts"));
        }
      } catch (IllegalArgumentException blocked) {
        String code =
            localPreparationBlockCode(blocked, manifest.task(ref), manifest, context.materials());
        if (code == null) {
          try {
            recordScopedPreparationFailure(
                binding.readingBudgetProof().journalDirectory(), runId, manifest.task(ref), blocked);
          } catch (RuntimeException receiptFailure) {
            blocked.addSuppressed(receiptFailure);
          }
          throw blocked;
        }
        outcomes.put(
            ref,
            scopedPreparationBlocked(ref, OntologyUseKind.REFERENCE, "ontologyEntryPair", code, blocked,
                !binding.affectedTaskRefs().isEmpty()));
      }
    }
    if (!prepared.isEmpty()) {
      ModelJobExecutionConfiguration configuration = requireConfiguration(runId, inputs.profile());
      requireUseBinding(configuration, context.providerExecutionIdentity());
      var executor = new OntologyTaskExecutor(configuration, savedOutcomesOnly);
      var readingBudget = scopedReadingBudget(configuration, runId, binding, "ontology-entry-pair");
      OntologyUseRoundResultSet executed = context.nativeCorrectionTarget() == null
          ? executor.executeUses(List.copyOf(prepared.values()), "ontologyEntryPair", readingBudget)
          : executor.executeUses(List.copyOf(prepared.values()), "ontologyEntryPair", readingBudget,
              context.nativeCorrectionTarget());
      for (OntologyUseJobOutcome outcome : executed.outcomes()) {
        if (outcomes.putIfAbsent(outcome.taskRef(), outcome) != null) {
          throw invalid("ONTOLOGY_USE_DUPLICATE_REFERENCE_OUTCOME");
        }
      }
    }
    if (!outcomes.keySet().equals(new LinkedHashSet<>(stage))) {
      throw invalid("ONTOLOGY_USE_REFERENCE_OUTCOME_SCOPE_INVALID");
    }
    List<OntologyUseJobOutcome> ordered = new ArrayList<>();
    for (String ref : stage) {
      OntologyUseJobOutcome outcome = outcomes.get(ref);
      if (outcome == null) throw invalid("ONTOLOGY_USE_REFERENCE_OUTCOME_MISSING");
      ordered.add(outcome);
    }
    OntologyUseRoundResultSet results = new OntologyUseRoundResultSet(ordered);
    requireExactUseOutcomes(results, stage, OntologyUseKind.REFERENCE);
    OntologyPublication publication =
        new OntologyCatalogPublisher(modules, steps, modules, outputControls, binding.modelEvidenceProjection(), scopedProjectionVerifier, binding.firstLayerValidationPolicy())
            .withSemanticUsePublication(binding.semanticPublication())
            .publishScopedCatalog(
                runId,
                outputControls,
                inputs.evidenceInput().step05Reference(),
                sourceBasis,
                manifest,
                context.corpus(),
                context.materials(),
                results,
                binding.pageSelection(),
                binding.explicitLegacyTaskRefs(),
                finalRefs,
                OntologyUseKind.REFERENCE,
                inputs.profile(),
                prepared,
                prerequisites,
                inputs.scopeSelection().prerequisiteRuns(),
                binding.affectedTaskRefs(),
                context.verifiedSourceTexts(), binding.referenceProtocol(), context.nativeCorrectionTarget());
    boolean contractComplete = allContractComplete(results);
    boolean requiredScopeComplete =
        allUseRefs(manifest, OntologyUseKind.REFERENCE).equals(stage)
            && results.executionComplete()
            && contractComplete;
    return AnalysisRunOutput.ontology(
        new OntologyRunOutput(
            OntologyRunOutput.Kind.ONTOLOGY_SCOPED_CATALOG,
            null,
            publication.checkpoint(),
            inputs.evidenceInput().step05Reference(),
            sourceBasis,
            inputs.manifestFingerprint(),
            results.executionComplete(),
            contractComplete,
            requiredScopeComplete,
            contractComplete ? "CANDIDATE_UNREVIEWED" : "CONTRACT_INVALID"));
  }

  private AnalysisRunOutput executeScopedBusinessBinding(
      AnalysisRunId runId,
      OntologyRunInputs inputs,
      SelectedSourceBasis sourceBasis,
      ArtifactControls outputControls,
      OntologyUseExecutionContext context,
      List<AuthenticatedLocal> authenticatedPriors) {
    UseTaskManifest manifest = context.manifest();
    OntologyUseExecutionContext.ScopedBinding binding = context.scopedBinding();
    List<String> finalRefs = inputs.selectedTaskRefs().stream().sorted().toList();
    List<UseTaskManifest.Task> selected = finalRefs.stream().map(manifest::task).toList();
    requireExactUseClosure(context, selected);
    List<String> stage = affectedStage(binding, taskRefs(selected, OntologyUseKind.BUSINESS_BINDING));
    if (stage.isEmpty()) throw invalid("ONTOLOGY_SCOPED_CONTEXT_INVALID");
    ArrayNode finalArray = com.fasterxml.jackson.databind.node.JsonNodeFactory.instance.arrayNode();
    finalRefs.forEach(finalArray::add);
    String finalHash = canonicalHash(finalArray);
    Map<String, OntologyUsePublishedOutcome> published = new LinkedHashMap<>();
    Map<String, OntologyUsePrerequisites.Snapshot> snapshots = new LinkedHashMap<>();
    for (var authenticated : authenticatedPriors) {
      for (var outcome : authenticated.outcomes()) {
        published.put(outcome.taskRef(), outcome);
        if (outcome.structureValid() && outcome.response().isPresent()) {
          try {
            ObjectNode validation = outcome.validation();
            List<OntologyRecordRef> refs = scopedValidReferences(validation);
            validation.remove(
                List.of(
                    "structureValid",
                    "contractComplete",
                    "semanticReviewState",
                    "validReferenceCatalog",
                    "admission"));
            var snapshot =
                new OntologyUsePrerequisites.Snapshot(
                    outcome.taskRef(), outcome.kind(), outcome.response().get(), validation, refs);
            OntologyUsePrerequisites.of(List.of(snapshot));
            snapshots.put(outcome.taskRef(), snapshot);
          } catch (IllegalArgumentException unusable) {
            // Only dependents of this authentic but unusable outcome are blocked.
          }
        }
      }
    }
    Map<String, PreparedOntologyUseRequest> prepared = new LinkedHashMap<>();
    Map<String, OntologyUsePrerequisites> prerequisites = new LinkedHashMap<>();
    Map<String, OntologyUseJobOutcome> outcomes = new LinkedHashMap<>();
    OntologyRequestFactory factory = new OntologyRequestFactory(binding.modelEvidenceProjection(), binding.firstLayerValidationPolicy());
    for (String ref : stage) {
      List<OntologyUsePrerequisites.Snapshot> dependencies = new ArrayList<>();
      List<OntologyUsePublishedOutcome> referenceDependencies = new ArrayList<>();
      boolean missing = false;
      for (String dependency : manifest.task(ref).dependencyTaskRefs()) {
        var snapshot = snapshots.get(dependency);
        var actual = published.get(dependency);
        if (snapshot == null || actual == null) {
          missing = true;
        } else {
          dependencies.add(snapshot);
          if (actual.kind() == OntologyUseKind.REFERENCE) referenceDependencies.add(actual);
        }
      }
      OntologyUsePrerequisites taskPrerequisites = null;
      if (!missing) {
        try {
          taskPrerequisites =
              businessPrerequisites(binding, dependencies, referenceDependencies);
        } catch (IllegalArgumentException unusable) {
          missing = true;
        }
      }
      if (missing) {
        outcomes.put(
            ref,
            OntologyUseJobOutcome.blocked(
                ref,
                OntologyUseKind.BUSINESS_BINDING,
                "ontologyEntryPair",
                "MISSING_REQUIRED_SOURCE"));
        continue;
      }
      try {
        prepared.put(
            ref,
            factory.prepareScopedRelationUse(
                manifest,
                ref,
                context.corpus(),
                context.materials(),
                taskPrerequisites,
                inputs.profile(),
                context.providerExecutionIdentity(),
                inputs.scopeSelection().receiptSha256(),
                finalHash,
                OntologyUseKind.BUSINESS_BINDING,
                binding.modelProtocol(OntologyUseKind.BUSINESS_BINDING),
                inputs.scopeSelection().prerequisiteRuns()));
        prerequisites.put(ref, taskPrerequisites);
        var empty = emptyBindingOutcome(binding.readingBudgetProof().journalDirectory(), runId,
            prepared.get(ref));
        if (empty.isPresent()) outcomes.put(ref, empty.orElseThrow());
      } catch (IllegalArgumentException blocked) {
        String code = localPreparationBlockCode(blocked);
        if (code == null) throw blocked;
        outcomes.put(
            ref,
            scopedPreparationBlocked(ref, OntologyUseKind.BUSINESS_BINDING, "ontologyEntryPair", code, blocked,
                !binding.affectedTaskRefs().isEmpty()));
      }
    }
    List<PreparedOntologyUseRequest> dispatch = prepared.entrySet().stream()
        .filter(entry -> !outcomes.containsKey(entry.getKey())).map(Map.Entry::getValue).toList();
    if (!dispatch.isEmpty()) {
      ModelJobExecutionConfiguration configuration = requireConfiguration(runId, inputs.profile());
      requireUseBinding(configuration, context.providerExecutionIdentity());
      OntologyUseRoundResultSet executed =
          new OntologyTaskExecutor(configuration, savedOutcomesOnly)
              .executeUses(
                  dispatch,
                  "ontologyEntryPair",
                  scopedReadingBudget(configuration, runId, binding, "ontology-entry-pair"));
      for (OntologyUseJobOutcome outcome : executed.outcomes()) {
        if (outcomes.putIfAbsent(outcome.taskRef(), outcome) != null) {
          throw invalid("ONTOLOGY_USE_DUPLICATE_BUSINESS_BINDING_OUTCOME");
        }
      }
    }
    if (!outcomes.keySet().equals(new LinkedHashSet<>(stage))) {
      throw invalid("ONTOLOGY_USE_BUSINESS_BINDING_OUTCOME_SCOPE_INVALID");
    }
    List<OntologyUseJobOutcome> ordered = new ArrayList<>();
    for (String ref : stage) {
      OntologyUseJobOutcome outcome = outcomes.get(ref);
      if (outcome == null) throw invalid("ONTOLOGY_USE_BUSINESS_BINDING_OUTCOME_MISSING");
      ordered.add(outcome);
    }
    OntologyUseRoundResultSet results = new OntologyUseRoundResultSet(ordered);
    requireExactUseOutcomes(results, stage, OntologyUseKind.BUSINESS_BINDING);
    OntologyPublication publication =
        new OntologyCatalogPublisher(modules, steps, modules, outputControls, binding.modelEvidenceProjection(), scopedProjectionVerifier, binding.firstLayerValidationPolicy())
            .withSemanticUsePublication(binding.semanticPublication())
            .publishScopedCatalog(
                runId,
                outputControls,
                inputs.evidenceInput().step05Reference(),
                sourceBasis,
                manifest,
                context.corpus(),
                context.materials(),
                results,
                binding.pageSelection(),
                binding.explicitLegacyTaskRefs(),
                finalRefs,
                OntologyUseKind.BUSINESS_BINDING,
                inputs.profile(),
                prepared,
                prerequisites,
                inputs.scopeSelection().prerequisiteRuns(),
                binding.affectedTaskRefs(),
                context.verifiedSourceTexts(), binding.referenceProtocol(), context.nativeCorrectionTarget());
    boolean contractComplete = allContractComplete(results);
    boolean requiredScopeComplete =
        allUseRefs(manifest, OntologyUseKind.BUSINESS_BINDING).equals(stage)
            && results.executionComplete()
            && contractComplete;
    return AnalysisRunOutput.ontology(
        new OntologyRunOutput(
            OntologyRunOutput.Kind.ONTOLOGY_SCOPED_CATALOG,
            null,
            publication.checkpoint(),
            inputs.evidenceInput().step05Reference(),
            sourceBasis,
            inputs.manifestFingerprint(),
            results.executionComplete(),
            contractComplete,
            requiredScopeComplete,
            contractComplete ? "CANDIDATE_UNREVIEWED" : "CONTRACT_INVALID"));
  }

  /** Authenticates the original scope and prepares one request at a time, without dispatch. */
  public ObjectNode inspectScopedPreparation(AnalysisRunId runId, List<String> taskRefs) {
    return inspectScopedPreparation(runId, taskRefs, false, null);
  }

  /** Prepares current requests while retaining independently authenticated historical answers. */
  public ObjectNode inspectCurrentScopedPreparation(AnalysisRunId runId, List<String> taskRefs,
      ObjectNode originalExecutionIdentity) {
    if (originalExecutionIdentity == null || originalExecutionIdentity.isEmpty())
      throw invalid("ONTOLOGY_PREPARATION_ORIGINAL_EXECUTION_IDENTITY_REQUIRED");
    return inspectScopedPreparation(runId, taskRefs, true, originalExecutionIdentity.deepCopy());
  }

  private ObjectNode inspectScopedPreparation(AnalysisRunId runId, List<String> taskRefs,
      boolean currentReadiness, ObjectNode originalExecutionIdentity) {
    var persisted = RunStoreBootstrap.reopenPersistedAnalysisRunRequest(store, runId);
    var request = persisted.request();
    OntologyRunInputs inputs = request.ontologyInputs();
    if (inputs == null || inputs.operation() != OntologyRunInputs.Operation.CATALOG
        || inputs.scopeSelection() == null || inputs.scopeSelection().readingKind() != null
        || taskRefs == null || taskRefs.isEmpty()
        || !taskRefs.equals(taskRefs.stream().distinct().sorted().toList())
        || !inputs.selectedTaskRefs().containsAll(taskRefs)
        || useExecutionContext == null || useExecutionContext.scopedBinding() == null
        || !useExecutionContext.scopedBinding().affectedTaskRefs().isEmpty()
        || taskRefs.stream().anyMatch(ref -> useExecutionContext.manifest().task(ref).kind()
            == OntologyUseKind.LOCAL)) throw invalid("ONTOLOGY_PREPARATION_AUDIT_SCOPE_INVALID");
    var proof = useExecutionContext.scopedBinding().readingBudgetProof();
    Path cohort = proof.journalDirectory().resolve("ontology-reading-budgets-v2").resolve(proof.cohortId());
    // Store budget access is idempotent, but this read-only intent must never initialize a cohort.
    for (String file : List.of("initialization.json", "limits.json", "reservation.lock"))
      if (!Files.isRegularFile(cohort.resolve(file), LinkOption.NOFOLLOW_LINKS)
          || Files.isSymbolicLink(cohort.resolve(file)))
        throw invalid("ONTOLOGY_PREPARATION_AUDIT_EXISTING_BUDGET_REQUIRED");
    var authenticated = requireScopedContext(runId, inputs, request.selectedSourceBasis());
    Map<String, OntologyUsePrerequisites.Snapshot> snapshots = new LinkedHashMap<>();
    for (var prior : authenticated) for (var local : prior.outcomes()) {
      if (local.structureValid() && local.response().isPresent()) {
        try {
          ObjectNode validation = local.validation();
          var refs = scopedValidReferences(validation);
          validation.remove(List.of("structureValid", "contractComplete", "semanticReviewState",
              "validReferenceCatalog", "admission"));
          var snapshot = new OntologyUsePrerequisites.Snapshot(local.taskRef(), local.kind(),
              local.response().orElseThrow(), validation, refs);
          OntologyUsePrerequisites.of(List.of(snapshot));
          if (snapshots.putIfAbsent(local.taskRef(), snapshot) != null)
            throw invalid("ONTOLOGY_SCOPED_CONTEXT_INVALID");
        } catch (IllegalArgumentException unusable) { /* same independent-leaf handling as execution */ }
      }
    }
    var binding = useExecutionContext.scopedBinding();
    var journal = new PrivateModelJobResultStore(proof.journalDirectory(), runId, "ontology-entry-pair");
    ArrayNode scope = JsonNodeFactory.instance.arrayNode();
    inputs.selectedTaskRefs().stream().sorted().forEach(scope::add);
    String scopeHash = canonicalHash(scope);
    String control = inputs.selectedTaskRefs().stream().sorted()
        .filter(ref -> useExecutionContext.manifest().task(ref).kind() == OntologyUseKind.REFERENCE)
        .filter(ref -> journal.readOntologyOutcome(sha256Utf8(ref)).map(value ->
            value.path("structureValid").asBoolean(false)).orElse(false))
        .findFirst().orElseThrow(() -> invalid("ONTOLOGY_PREPARATION_CONTROL_REQUIRED"));
    ObjectNode controlReceipt = currentReadiness
        ? inspectHistoricalReferenceControl(runId, control, inputs, snapshots, scopeHash, journal,
            originalExecutionIdentity)
        : inspectScopedReference(runId, control, inputs, request.selectedSourceBasis(), snapshots, scopeHash, journal);
    if (!(currentReadiness ? "AUTHENTICATED_HISTORICAL_CONTROL" : "READY_SAVED_TERMINAL")
        .equals(controlReceipt.path("disposition").asText()))
      throw invalid("ONTOLOGY_PREPARATION_CONTROL_NOT_REPRODUCED");
    ObjectNode result = JsonNodeFactory.instance.objectNode();
    result.put("schemaVersion", currentReadiness ? "ontology-current-readiness-audit"
        : "ontology-use-preparation-audit");
    if (currentReadiness) result.put("executionAuthorized", false);
    result.put("runId", runId.value());
    result.put("requestSha256", sha256Canonical(persisted.canonicalJson()));
    result.put("frozenSha256", inputs.modelExecutionConfigurationRef().sha256().value());
    result.put("scopeSha256", scopeHash);
    result.put("selectedScopeCount", inputs.selectedTaskRefs().size());
    result.set("control", controlReceipt);
    // Only the exact declared dependency closure is prepared; no technical neighbours or jobs.
    Map<String, OntologyUsePublishedOutcome> published = new LinkedHashMap<>();
    for (var prior : authenticated) for (var outcome : prior.outcomes())
      published.put(outcome.taskRef(), outcome);
    Map<String, ObjectNode> dispositions = new LinkedHashMap<>();
    for (String ref : taskRefs) inspectSavedPreparationClosure(runId, ref, inputs,
        request.selectedSourceBasis(), snapshots, published, scopeHash, journal, dispositions,
        new java.util.HashSet<>(), currentReadiness, originalExecutionIdentity);
    ArrayNode rows = result.putArray("tasks");
    for (String ref : taskRefs) rows.add(dispositions.get(ref));
    result.put("preparedDependencyCount", dispositions.size() - taskRefs.size());
    result.set("continuationBudget", continuationBudgetReceipt(runId, inputs, dispositions, currentReadiness));
    result.put("providerStarts", 0);
    result.put("budgetReservations", 0);
    return result;
  }

  /** Finite planning only: this receipt cannot initialize, reserve or grant a model start. */
  private ObjectNode continuationBudgetReceipt(AnalysisRunId runId, OntologyRunInputs inputs,
      Map<String, ObjectNode> dispositions, boolean currentReadiness) {
    var proof = useExecutionContext.scopedBinding().readingBudgetProof();
    var history = new PrivateModelJobResultStore(proof.journalDirectory(), runId, "ontology-entry-pair");
    var binding = history.reopenOntologyReadingBudget(proof.cohortId(), proof.sourceBasisSha256(),
        proof.completeGeneratedEntryIds(), proof.maxStarts(), proof.cohortMaxConcurrency());
    ObjectNode snapshot = history.ontologyReadingBudget(binding);
    int remaining = Math.max(0, snapshot.path("maxStarts").asInt() - snapshot.path("reservedStarts").asInt());
    ObjectNode budget = JsonNodeFactory.instance.objectNode().put("schemaVersion", "ontology-continuation-budget-assessment")
        .put("cohortId", proof.cohortId()).put("executionAuthorizedStarts", 0)
        .put("remainingSharedStarts", remaining).put("newReservations", 0)
        .put("maximumFutureStartsUnderCurrentSharedBalance", remaining)
        .put("currentPreparedTaskCount", dispositions.size());
    budget.set("originalBudgetSnapshot", snapshot);
    ArrayNode ready = budget.putArray("readyPool");
    ArrayNode conditional = budget.putArray("conditionalPool");
    ArrayNode blocked = budget.putArray("blockedPool");
    int currentStage = 0;
    for (String ref : inputs.selectedTaskRefs())
      if (useExecutionContext.manifest().task(ref).kind() != OntologyUseKind.LOCAL) currentStage++;
    budget.put("scopeFullyCovered", currentStage == dispositions.size());
    budget.put("currentStageTaskCount", currentStage);
    for (ObjectNode row : dispositions.values()) {
      String ref = row.path("taskRef").asText();
      String state = row.path("disposition").asText();
      if ("READY_MISSING_OUTCOME".equals(state)
          && Set.of("PROVIDER_FAILED", "INVALID_CONTRACT", "CAPACITY_BLOCKED")
              .contains(row.path("historicalSavedStatus").asText())) {
        conditional.addObject().put("nodeRef", sha256Utf8(ref + "\nREAD"))
            .put("taskRef", ref).put("role", "READ").put("maxPhysicalStarts", 1)
            .put("trigger", "EXPLICIT_RETRY_AFTER_FAILURE_DIAGNOSIS")
            .put("requestFingerprint", row.path("fingerprint").asText())
            .put("historicalSavedStatus", row.path("historicalSavedStatus").asText());
      } else if ("READY_MISSING_OUTCOME".equals(state)
          && !row.path("historicalDependencyTaskRefs").isEmpty()) {
        ObjectNode node = conditional.addObject().put("nodeRef", sha256Utf8(ref + "\nREAD"))
            .put("taskRef", ref).put("role", "READ").put("maxPhysicalStarts", 1)
            .put("trigger", "AUTHENTICATED_HISTORICAL_PREREQUISITES_REQUIRE_EXECUTION_ELIGIBILITY")
            .put("requestFingerprint", row.path("fingerprint").asText());
        node.set("historicalDependencyTaskRefs", row.path("historicalDependencyTaskRefs"));
      } else if ("READY_MISSING_OUTCOME".equals(state)) {
        ready.addObject().put("nodeRef", sha256Utf8(ref + "\nREAD"))
            .put("taskRef", ref).put("role", "READ").put("maxPhysicalStarts", 1)
            .put("requestFingerprint", row.path("fingerprint").asText())
            .put("requiresSeparateExecutionAuthorization", true);
      } else if ("READY_SAVED_TERMINAL".equals(state)
          && Set.of("PROVIDER_FAILED", "INVALID_CONTRACT", "CAPACITY_BLOCKED").contains(row.path("savedStatus").asText())) {
        conditional.addObject().put("nodeRef", sha256Utf8(ref + "\nREAD"))
            .put("taskRef", ref).put("role", "READ").put("maxPhysicalStarts", 1)
            .put("trigger", "EXPLICIT_RETRY_AFTER_FAILURE_DIAGNOSIS")
            .put("requestFingerprint", row.path("fingerprint").asText());
      } else if (!"READY_SAVED_TERMINAL".equals(state)) {
        ObjectNode node = blocked.addObject().put("taskRef", ref).put("disposition", state);
        if (row.has("code")) node.set("code", row.get("code"));
        node.set("dependencies", row.path("dependencies"));
      }
    }
    budget.putObject("independentReviewPool").put("state", "REQUIRES_VERIFIED_HANDOFF_AND_FROZEN_TARGETS")
        .put("notPreparedByThisAudit", true).put("countsAsSeparatePhysicalStarts", true)
        .put("executionAuthorizedStarts", 0);
    budget.putObject("correctionPool").put("state", "REQUIRES_EXACT_TARGET_HISTORY_AND_ISSUE_SELECTION")
        .put("maximumRoundsPerStableTarget", 3).put("preserveHistoricalThreePlusOne", true)
        .put("correctionReviewCountsSeparately", true).put("executionAuthorizedStarts", 0)
        .put("sharedUpperBoundIncludingEveryRole", remaining);
    if (currentReadiness) {
      Path seal = proof.journalDirectory().resolve("ontology-reading-budgets-v2")
          .resolve(proof.cohortId()).resolve("sealed-by-campaign.json");
      return adjustCurrentReadinessBudget(budget, Files.exists(seal, LinkOption.NOFOLLOW_LINKS));
    }
    return budget;
  }

  /** A bounded report projection; it never discovers a successor or grants an allowance. */
  private static ObjectNode adjustCurrentReadinessBudget(ObjectNode budget, boolean sealed) {
    ObjectNode result = budget.deepCopy();
    JsonNode historical = result.path("originalBudgetSnapshot");
    int arithmetic = Math.max(0,
        historical.path("maxStarts").asInt() - historical.path("reservedStarts").asInt());
    int effective = sealed ? 0 : arithmetic;
    result.put("historicalArithmeticRemainingStarts", arithmetic)
        .put("frozenCohortSealPresent", sealed).put("currentDispatchRemainingStarts", effective)
        .put("remainingSharedStarts", effective)
        .put("maximumFutureStartsUnderCurrentSharedBalance", effective)
        .put("executionAuthorizedStarts", 0).put("newReservations", 0);
    ((ObjectNode) result.get("correctionPool")).put("sharedUpperBoundIncludingEveryRole", effective);
    return result;
  }

  /** Read-only preparation shares the real Factory and saved-outcome authenticator. */
  private void inspectSavedPreparationClosure(AnalysisRunId runId, String ref,
      OntologyRunInputs inputs, SelectedSourceBasis sourceBasis,
      Map<String, OntologyUsePrerequisites.Snapshot> snapshots,
      Map<String, OntologyUsePublishedOutcome> published, String scopeHash,
      PrivateModelJobResultStore journal, Map<String, ObjectNode> rows, Set<String> visiting,
      boolean currentReadiness, ObjectNode originalExecutionIdentity) {
    var task = useExecutionContext.manifest().task(ref);
    if (task.kind() == OntologyUseKind.LOCAL || rows.containsKey(ref)) return;
    if (!inputs.selectedTaskRefs().contains(ref) || !visiting.add(ref))
      throw invalid("ONTOLOGY_PREPARATION_AUDIT_SCOPE_INVALID");
    for (String dependency : task.dependencyTaskRefs())
      inspectSavedPreparationClosure(runId, dependency, inputs, sourceBasis, snapshots,
          published, scopeHash, journal, rows, visiting, currentReadiness, originalExecutionIdentity);
    visiting.remove(ref);
    ObjectNode row = JsonNodeFactory.instance.objectNode().put("taskRef", ref)
        .put("kind", task.kind().name()).putNull("fingerprint");
    task.dependencyTaskRefs().forEach(row.putArray("dependencies")::add);
    rows.put(ref, row);
    try {
      var dependencies = task.dependencyTaskRefs().stream().map(snapshots::get).toList();
      if (dependencies.stream().anyMatch(Objects::isNull)) {
        row.put("disposition", "BLOCKED_SOURCE_OR_DEPENDENCY").put("code", "MISSING_REQUIRED_SOURCE");
        return;
      }
      PreparedOntologyUseRequest prepared = prepareInspectionUse(inputs,
          OntologyUsePrerequisites.of(dependencies), published, scopeHash, ref,
          useExecutionContext.providerExecutionIdentity());
      row.put("fingerprint", prepared.fingerprint());
      row.set("measurements", prepared.measurements());
      if (currentReadiness) {
        inspectCurrentPreparedRow(runId, inputs, OntologyUsePrerequisites.of(dependencies),
            scopeHash, journal, published, snapshots, rows, prepared, row, originalExecutionIdentity);
      } else {
        var saved = OntologyTaskExecutor.inspectSavedUse(journal, runId, "ontologyEntryPair", prepared);
        row.put("disposition", saved.isPresent() ? "READY_SAVED_TERMINAL" : "READY_MISSING_OUTCOME");
        if (saved.isPresent()) {
          var outcome = saved.orElseThrow();
          row.put("savedStatus", outcome.status().name());
          retainInspectionPrerequisite(outcome, published, snapshots);
        } else if (task.kind() == OntologyUseKind.BUSINESS_BINDING
            && !OntologyUseWireContract.isReadingDrivenSchema(prepared.schema().path("$id").asText())
            && prepared.packet().input().path("availableBindings").isObject()
            && prepared.packet().input().path("availableBindings").size() == 0) {
          row.put("disposition", "BLOCKED_SOURCE_OR_DEPENDENCY").put("code", "NO_VALIDATED_BINDINGS");
        }
      }
    } catch (RuntimeException failure) {
      inspectPreparationFailure(row, failure, task,
          useExecutionContext.manifest(), useExecutionContext.materials());
    }
  }


  private ObjectNode inspectHistoricalReferenceControl(AnalysisRunId runId, String ref,
      OntologyRunInputs inputs, Map<String, OntologyUsePrerequisites.Snapshot> snapshots,
      String scopeHash, PrivateModelJobResultStore journal, ObjectNode originalExecutionIdentity) {
    var saved = journal.readOntologyOutcome(sha256Utf8(ref))
        .orElseThrow(() -> invalid("ONTOLOGY_PREPARATION_CONTROL_REQUIRED"));
    var recorded = OntologyUseJobOutcome.fromJson(saved);
    if (!ref.equals(recorded.taskRef()) || recorded.preparedSnapshot() == null)
      throw invalid("ONTOLOGY_PREPARATION_CONTROL_REQUIRED");
    var captured = OntologyRequestFactory.reopenCapturedLegacyReferenceRequest(
        useExecutionContext.manifest(), recorded.preparedSnapshot());
    if (!canonicalHash(originalExecutionIdentity).equals(canonicalHash(captured.executionIdentity())))
      throw invalid("ONTOLOGY_PREPARATION_ORIGINAL_EXECUTION_IDENTITY_MISMATCH");
    var task = useExecutionContext.manifest().task(ref);
    var dependencies = task.dependencyTaskRefs().stream().map(snapshots::get).toList();
    if (dependencies.stream().anyMatch(Objects::isNull)) throw invalid("MISSING_REQUIRED_SOURCE");
    var original = prepareInspectionUse(inputs, OntologyUsePrerequisites.of(dependencies),
        Map.of(), scopeHash, ref, originalExecutionIdentity);
    // This regenerated preparation binds the capture to the authenticated source and frozen rules.
    var authenticated = OntologyTaskExecutor.inspectSavedUse(journal, runId, "ontologyEntryPair", original)
        .orElseThrow(() -> invalid("ONTOLOGY_PREPARATION_CONTROL_REQUIRED"));
    if (!authenticated.structureValid()) throw invalid("ONTOLOGY_PREPARATION_CONTROL_NOT_REPRODUCED");
    ObjectNode receipt = JsonNodeFactory.instance.objectNode().put("taskRef", ref)
        .put("kind", task.kind().name()).put("disposition", "AUTHENTICATED_HISTORICAL_CONTROL")
        .put("fingerprint", original.fingerprint()).put("savedStatus", authenticated.status().name())
        .put("sourceMapSha256", canonicalHash(original.packet().sourceMap()))
        .put("manifestSha256", useExecutionContext.manifest().canonicalSha256())
        .put("scopeSha256", scopeHash).put("currentRequestReused", false);
    receipt.set("originalExecutionIdentity", original.executionIdentity());
    return receipt;
  }

  private record InspectedPreparationHistory(OntologyUseJobOutcome historical,
      boolean currentRequestMatches) {}

  /** Both preparations are generated by the authenticated caller; no capture is trusted alone. */
  private static InspectedPreparationHistory inspectCurrentPreparationHistory(
      PrivateModelJobResultStore journal, AnalysisRunId runId,
      PreparedOntologyUseRequest original, PreparedOntologyUseRequest current) {
    var historical = OntologyTaskExecutor.inspectSavedUse(journal, runId, "ontologyEntryPair", original)
        .orElse(null);
    boolean same = historical != null && original.fingerprint().equals(current.fingerprint())
        && original.packet().task().taskRef().equals(current.packet().task().taskRef())
        && original.packet().task().kind() == current.packet().task().kind()
        && original.request().taskId().equals(current.request().taskId())
        && original.request().taskKind().equals(current.request().taskKind())
        && original.request().systemInstructions().equals(current.request().systemInstructions())
        && original.request().untrustedInputJson().equals(current.request().untrustedInputJson())
        && original.request().outputJsonSchema().equals(current.request().outputJsonSchema())
        && original.request().maxOutputBytes() == current.request().maxOutputBytes()
        && canonicalHash(original.packet().input()).equals(canonicalHash(current.packet().input()))
        && canonicalHash(original.packet().sourceMap()).equals(canonicalHash(current.packet().sourceMap()))
        && canonicalHash(original.packet().organizationReceipt()).equals(canonicalHash(current.packet().organizationReceipt()))
        && canonicalHash(original.measurements()).equals(canonicalHash(current.measurements()))
        && canonicalHash(original.schema()).equals(canonicalHash(current.schema()))
        && canonicalHash(original.executionIdentity()).equals(canonicalHash(current.executionIdentity()));
    return new InspectedPreparationHistory(historical, same);
  }

  private void inspectCurrentPreparedRow(AnalysisRunId runId, OntologyRunInputs inputs,
      OntologyUsePrerequisites prerequisites, String scopeHash, PrivateModelJobResultStore journal,
      Map<String, OntologyUsePublishedOutcome> published,
      Map<String, OntologyUsePrerequisites.Snapshot> snapshots, Map<String, ObjectNode> rows,
      PreparedOntologyUseRequest prepared, ObjectNode row, ObjectNode originalExecutionIdentity) {
    String ref = prepared.packet().task().taskRef();
    var saved = journal.readOntologyOutcome(sha256Utf8(ref));
    OntologyUseJobOutcome historical = null;
    boolean matches = false;
    if (saved.isPresent()) {
      var recorded = OntologyUseJobOutcome.fromJson(saved.orElseThrow());
      if (!ref.equals(recorded.taskRef()) || recorded.kind() != prepared.packet().task().kind())
        throw invalid("ONTOLOGY_SAVED_OUTCOME_SCOPE_INVALID");
      row.put("historicalSavedStatus", recorded.status().name());
      if (recorded.preparedSnapshot() != null) {
        ObjectNode identity = (ObjectNode) recorded.preparedSnapshot().get("executionIdentity");
        if (recorded.kind() == OntologyUseKind.REFERENCE)
          identity = OntologyRequestFactory.reopenCapturedLegacyReferenceRequest(
              useExecutionContext.manifest(), recorded.preparedSnapshot()).executionIdentity();
        if (!canonicalHash(originalExecutionIdentity).equals(canonicalHash(identity)))
          throw invalid("ONTOLOGY_PREPARATION_ORIGINAL_EXECUTION_IDENTITY_MISMATCH");
        var original = prepareInspectionUse(inputs, prerequisites, published, scopeHash, ref,
            originalExecutionIdentity);
        var inspection = inspectCurrentPreparationHistory(journal, runId, original, prepared);
        historical = inspection.historical();
        matches = inspection.currentRequestMatches();
        row.put("historicalAuthenticated", true).put("historicalFingerprint", original.fingerprint());
      } else {
        // A failed preparation has no answer to reuse; its old receipt is not current readiness.
        row.put("historicalAuthenticated", false).put("historicalPreparedRequest", "ABSENT");
      }
    } else {
      // This also rejects an unknown STARTED instead of silently preparing a retry.
      OntologyTaskExecutor.inspectSavedUse(journal, runId, "ontologyEntryPair", prepared);
    }
    row.put("currentFingerprintMatchesSaved", matches);
    row.put("disposition", matches ? "READY_SAVED_TERMINAL" : "READY_MISSING_OUTCOME");
    if (historical != null) {
      if (matches) row.put("savedStatus", historical.status().name());
      retainInspectionPrerequisite(historical, published, snapshots);
    }
    ArrayNode historicalDependencies = row.putArray("historicalDependencyTaskRefs");
    for (String dependency : prepared.packet().task().dependencyTaskRefs()) {
      ObjectNode dependencyRow = rows.get(dependency);
      if (dependencyRow != null && !dependencyRow.path("currentFingerprintMatchesSaved").asBoolean(false))
        historicalDependencies.add(dependency);
    }
    if (prepared.packet().task().kind() == OntologyUseKind.BUSINESS_BINDING
        && !OntologyUseWireContract.isReadingDrivenSchema(prepared.schema().path("$id").asText())
        && prepared.packet().input().path("availableBindings").isObject()
        && prepared.packet().input().path("availableBindings").isEmpty()
        && !matches) {
      row.put("disposition", "ZERO_DISPATCH_EMPTY_BINDING_MENU").put("code", "NO_VALIDATED_BINDINGS")
          .put("businessConclusion", "NOT_DETERMINED");
    }
  }

  private static void retainInspectionPrerequisite(OntologyUseJobOutcome outcome,
      Map<String, OntologyUsePublishedOutcome> published,
      Map<String, OntologyUsePrerequisites.Snapshot> snapshots) {
    published.put(outcome.taskRef(), OntologyUsePublishedOutcome.from(outcome));
    outcome.snapshot().ifPresent(snapshot -> {
      try { OntologyUsePrerequisites.of(List.of(snapshot)); snapshots.put(outcome.taskRef(), snapshot); }
      catch (IllegalArgumentException unusable) { /* Genuine old answer is not a usable prerequisite. */ }
    });
  }

  private PreparedOntologyUseRequest prepareInspectionUse(OntologyRunInputs inputs,
      OntologyUsePrerequisites prerequisites, Map<String, OntologyUsePublishedOutcome> published,
      String scopeHash, String ref, ObjectNode executionIdentity) {
    var task = useExecutionContext.manifest().task(ref);
    List<OntologyUsePrerequisites.Snapshot> prerequisiteSnapshots = prerequisites.snapshots();
    var binding = useExecutionContext.scopedBinding();
    var factory = new OntologyRequestFactory(binding.modelEvidenceProjection(), binding.firstLayerValidationPolicy());
    PreparedOntologyUseRequest prepared;
    if (task.kind() == OntologyUseKind.REFERENCE) {
      prepared = factory.prepareScopedRelationUse(useExecutionContext.manifest(), ref,
          useExecutionContext.corpus(), useExecutionContext.materials(), prerequisites,
          inputs.profile(), executionIdentity, inputs.scopeSelection().receiptSha256(), scopeHash,
          null, "urn:sourceanalysis:ontology-reference-response-v2", inputs.scopeSelection().prerequisiteRuns());
    } else if (task.kind() == OntologyUseKind.COMPUTATION) {
      prepared = factory.prepareScopedComputationUse(useExecutionContext.manifest(), ref,
          useExecutionContext.corpus(), useExecutionContext.materials(), inputs.profile(),
          executionIdentity, inputs.scopeSelection().receiptSha256(),
          scopeHash, null, binding.modelProtocol(OntologyUseKind.COMPUTATION));
    } else {
      List<OntologyUsePublishedOutcome> references = new ArrayList<>();
      for (var dependency : prerequisiteSnapshots) if (dependency.kind() == OntologyUseKind.REFERENCE) {
        var proof = published.get(dependency.taskRef());
        if (proof == null) {
          throw invalid("MISSING_REQUIRED_SOURCE");
        }
        references.add(proof);
      }
      var boundPrerequisites = businessPrerequisites(binding, prerequisiteSnapshots, references);
      prepared = factory.prepareScopedRelationUse(useExecutionContext.manifest(), ref,
          useExecutionContext.corpus(), useExecutionContext.materials(), boundPrerequisites,
          inputs.profile(), executionIdentity,
          inputs.scopeSelection().receiptSha256(), scopeHash, null,
          binding.modelProtocol(OntologyUseKind.BUSINESS_BINDING), inputs.scopeSelection().prerequisiteRuns());
    }
    return prepared;
  }

  private ObjectNode inspectScopedReference(AnalysisRunId runId, String ref,
      OntologyRunInputs inputs, SelectedSourceBasis sourceBasis,
      Map<String, OntologyUsePrerequisites.Snapshot> snapshots, String scopeHash,
      PrivateModelJobResultStore journal) {
    var task = useExecutionContext.manifest().task(ref);
    ObjectNode row = JsonNodeFactory.instance.objectNode().put("taskRef", ref)
        .put("kind", task.kind().name()).putNull("fingerprint");
    task.dependencyTaskRefs().forEach(row.putArray("dependencies")::add);
    try {
      var dependencies = task.dependencyTaskRefs().stream().map(snapshots::get).toList();
      if (dependencies.stream().anyMatch(Objects::isNull)) {
        row.put("disposition", "BLOCKED_SOURCE_OR_DEPENDENCY");
        row.put("code", "MISSING_REQUIRED_SOURCE");
        return row;
      }
      var prepared = prepareScopedReference(inputs, sourceBasis, useExecutionContext,
          OntologyUsePrerequisites.of(dependencies), scopeHash, ref);
      row.put("fingerprint", prepared.fingerprint());
      row.set("measurements", prepared.measurements());
      var saved = OntologyTaskExecutor.inspectSavedUse(journal, runId, "ontologyEntryPair", prepared);
      row.put("disposition", saved.isPresent() ? "READY_SAVED_TERMINAL" : "READY_MISSING_OUTCOME");
      saved.ifPresent(value -> row.put("savedStatus", value.status().name()));
    } catch (RuntimeException failure) {
      inspectPreparationFailure(row, failure, task,
          useExecutionContext.manifest(), useExecutionContext.materials());
    }
    return row;
  }

  private static void inspectPreparationFailure(ObjectNode row, RuntimeException failure,
      UseTaskManifest.Task task, UseTaskManifest manifest, OntologyUseMaterials materials) {
    String code = failure instanceof IllegalArgumentException bad
        ? localPreparationBlockCode(bad, task, manifest, materials) : null;
    if (failure instanceof OntologyRequestFactory.CapacityExceededException capacity) {
      row.put("disposition", "BLOCKED_CAPACITY");
      row.set("capacityReceipt", capacity.preparationReceipt());
    } else if (code != null) row.put("disposition", "BLOCKED_SOURCE_OR_DEPENDENCY");
    else if (failure.getMessage() != null && failure.getMessage().startsWith("ONTOLOGY_JOB_UNCERTAIN_STARTED"))
      row.put("disposition", "UNCERTAIN_STARTED");
    else row.put("disposition", "ERROR");
    row.put("code", code == null ? row.path("disposition").asText() : code);
    var trace = new java.io.StringWriter(); failure.printStackTrace(new java.io.PrintWriter(trace));
    row.put("privateCause", trace.toString());
  }

  private static PreparedOntologyUseRequest prepareScopedReference(OntologyRunInputs inputs,
      SelectedSourceBasis basis, OntologyUseExecutionContext context,
      OntologyUsePrerequisites prerequisites, String finalHash, String ref) {
    var binding = context.scopedBinding();
    var prepared = new OntologyRequestFactory(binding.modelEvidenceProjection(), binding.firstLayerValidationPolicy())
        .prepareScopedRelationUse(context.manifest(), ref, context.corpus(), context.materials(),
            prerequisites, inputs.profile(), context.providerExecutionIdentity(),
            inputs.scopeSelection().receiptSha256(), finalHash, null,
            binding.affectedTaskRefs().isEmpty()
                ? org.sourceanalysis.app.analysis.interpretation.ontology.ReferenceReadingCapability
                    .forOrdinaryReading(binding.firstLayerValidationPolicy()).referenceProtocol()
                : binding.referenceProtocol(), inputs.scopeSelection().prerequisiteRuns(), context.nativeCorrectionTarget(),
            context.sourceSelectionReading() != null && ref.equals(context.sourceSelectionReading().taskRef())
                ? context.sourceSelectionReading() : null);
    if (!binding.affectedTaskRefs().isEmpty()) {
      if (!prepared.packet().sourceMap().has("referencePriorCorroboration"))
        throw invalid("REFERENCE_AUTHORITY_MISSING");
      OntologyUseRequestAssembler.verifyReferenceAuthority(context.manifest(), ref,
          prepared.packet().sourceMap(), prerequisites, binding.referenceProtocol(), prepared.packet().input());
      org.sourceanalysis.app.analysis.interpretation.ontology.OntologySourceSupport.verifyIssuedEvidenceUnits(
          context.manifest(), ref, prepared.packet().sourceMap(), basis,
          Objects.requireNonNull(context.verifiedSourceTexts(), "verified source texts"));
    }
    return prepared;
  }

  private AnalysisRunOutput executeScopedMixedCatalog(
      AnalysisRunId runId,
      OntologyRunInputs inputs,
      SelectedSourceBasis sourceBasis,
      ArtifactControls outputControls,
      OntologyUseExecutionContext context,
      List<AuthenticatedLocal> authenticatedLocals) {
    UseTaskManifest manifest = context.manifest();
    OntologyUseExecutionContext.ScopedBinding binding = context.scopedBinding();
    List<String> finalRefs = inputs.selectedTaskRefs().stream().sorted().toList();
    List<UseTaskManifest.Task> selected = finalRefs.stream().map(manifest::task).toList();
    requireExactUseClosure(context, selected);
    List<String> eligibleStage = nonLocalRefs(selected);
    List<String> stage = affectedStage(binding, eligibleStage);
    ArrayNode finalArray = com.fasterxml.jackson.databind.node.JsonNodeFactory.instance.arrayNode();
    finalRefs.forEach(finalArray::add);
    String finalHash = canonicalHash(finalArray);
    Map<String, OntologyUsePrerequisites.Snapshot> snapshots = new LinkedHashMap<>();
    Map<String, OntologyUsePublishedOutcome> locals = new LinkedHashMap<>();
    Map<String, OntologyUsePublishedOutcome> priorOutcomes = new LinkedHashMap<>();
    for (AuthenticatedLocal authenticated : authenticatedLocals) {
      for (OntologyUsePublishedOutcome local : authenticated.outcomes()) {
        if (priorOutcomes.putIfAbsent(local.taskRef(), local) != null)
          throw invalid("ONTOLOGY_SCOPED_CONTEXT_INVALID");
        if (local.kind() == OntologyUseKind.LOCAL) locals.put(local.taskRef(), local);
        if (local.structureValid() && local.response().isPresent()) {
          try {
            ObjectNode validation = local.validation();
            List<OntologyRecordRef> refs = scopedValidReferences(validation);
            validation.remove(
                List.of(
                    "structureValid",
                    "contractComplete",
                    "semanticReviewState",
                    "validReferenceCatalog",
                    "admission"));
            var snapshot =
                new OntologyUsePrerequisites.Snapshot(
                    local.taskRef(), local.kind(), local.response().get(), validation, refs);
            OntologyUsePrerequisites.of(List.of(snapshot));
            snapshots.put(local.taskRef(), snapshot);
          } catch (IllegalArgumentException unusable) {
            // An authentic but unusable outcome blocks only its dependents.
          }
        }
      }
    }
    if (binding.affectedTaskRefs().isEmpty() && stage.stream().anyMatch(priorOutcomes::containsKey))
      throw invalid("ONTOLOGY_SCOPED_CONTEXT_INVALID");
    priorOutcomes = OntologyRunInputs.ScopedSelection.effectivePrior(priorOutcomes, binding.affectedTaskRefs());
    snapshots = OntologyRunInputs.ScopedSelection.effectivePrior(snapshots, binding.affectedTaskRefs());
    Map<String, PreparedOntologyUseRequest> prepared = new LinkedHashMap<>();
    Map<String, OntologyUsePrerequisites> prerequisites = new LinkedHashMap<>();
    Map<String, OntologyUseJobOutcome> outcomes = new LinkedHashMap<>();
    OntologyRequestFactory factory = new OntologyRequestFactory(binding.modelEvidenceProjection(), binding.firstLayerValidationPolicy());
    List<String> firstBatch = new ArrayList<>();
    for (String ref : stage) {
      UseTaskManifest.Task task = manifest.task(ref);
      if (task.kind() == OntologyUseKind.BUSINESS_BINDING) continue;
      List<OntologyUsePrerequisites.Snapshot> dependencies = new ArrayList<>();
      boolean missing = false;
      for (String dependency : task.dependencyTaskRefs()) {
        var snapshot = snapshots.get(dependency);
        if (snapshot == null) missing = true;
        else dependencies.add(snapshot);
      }
      if (missing) {
        outcomes.put(
            ref,
            OntologyUseJobOutcome.blocked(
                ref, task.kind(), "ontologyEntryPair", "MISSING_REQUIRED_SOURCE"));
        continue;
      }
      try {
        if (task.kind() == OntologyUseKind.COMPUTATION) {
          prepared.put(
              ref,
              factory.prepareScopedComputationUse(
                  manifest,
                  ref,
                  context.corpus(),
                  context.materials(),
                  inputs.profile(),
                  context.providerExecutionIdentity(),
                  inputs.scopeSelection().receiptSha256(),
                  finalHash,
                  null,
                  binding.modelProtocol(OntologyUseKind.COMPUTATION)));
          prerequisites.put(ref, OntologyUsePrerequisites.none());
        } else if (task.kind() == OntologyUseKind.REFERENCE) {
          OntologyUsePrerequisites taskPrerequisites = OntologyUsePrerequisites.of(dependencies);
          prepared.put(ref, prepareScopedReference(inputs, sourceBasis, context,
              taskPrerequisites, finalHash, ref));
          prerequisites.put(ref, taskPrerequisites);
        } else {
          throw invalid("ONTOLOGY_USE_OUTCOME_SCOPE_INVALID");
        }
        firstBatch.add(ref);
      } catch (IllegalArgumentException blocked) {
        String code = localPreparationBlockCode(blocked, task, manifest, context.materials());
        if (code == null) {
          try {
            recordScopedPreparationFailure(
                binding.readingBudgetProof().journalDirectory(), runId, task, blocked);
          } catch (RuntimeException receiptFailure) {
            blocked.addSuppressed(receiptFailure);
          }
          throw blocked;
        }
        outcomes.put(
            ref, scopedPreparationBlocked(ref, task.kind(), "ontologyEntryPair", code, blocked,
                !binding.affectedTaskRefs().isEmpty()));
      }
    }
    ModelJobExecutionConfiguration configuration = null;
    if (!firstBatch.isEmpty()) {
      configuration = requireConfiguration(runId, inputs.profile());
      requireUseBinding(configuration, context.providerExecutionIdentity());
      executeScopedMixedBatch(
          runId, binding, configuration, firstBatch, prepared, outcomes, manifest);
    }
    for (String ref : firstBatch) {
      OntologyUseJobOutcome outcome = outcomes.get(ref);
      if (outcome.snapshot().isPresent()) {
        try {
          var snapshot = outcome.snapshot().get();
          OntologyUsePrerequisites.of(List.of(snapshot));
          snapshots.put(ref, snapshot);
        } catch (IllegalArgumentException unusable) {
          // A failed validation makes this result unavailable to dependents.
        }
      }
    }
    List<String> businessBatch = new ArrayList<>();
    for (String ref : stage) {
      UseTaskManifest.Task task = manifest.task(ref);
      if (task.kind() != OntologyUseKind.BUSINESS_BINDING) continue;
      List<OntologyUsePrerequisites.Snapshot> dependencies = new ArrayList<>();
      List<OntologyUsePublishedOutcome> referenceDependencies = new ArrayList<>();
      boolean missing = false;
      for (String dependency : task.dependencyTaskRefs()) {
        var snapshot = snapshots.get(dependency);
        if (snapshot == null) {
          missing = true;
        } else {
          dependencies.add(snapshot);
          if (snapshot.kind() == OntologyUseKind.REFERENCE) {
            OntologyUseJobOutcome actual = outcomes.get(dependency);
            OntologyUsePublishedOutcome prior = priorOutcomes.get(dependency);
            if (actual != null && prior != null) throw invalid("ONTOLOGY_SCOPED_CONTEXT_INVALID");
            if (actual != null) referenceDependencies.add(OntologyUsePublishedOutcome.from(actual));
            else if (prior != null) referenceDependencies.add(prior);
            else missing = true;
          }
        }
      }
      OntologyUsePrerequisites taskPrerequisites = null;
      if (!missing) {
        try {
          taskPrerequisites =
              businessPrerequisites(binding, dependencies, referenceDependencies);
        } catch (IllegalArgumentException unusable) {
          missing = true;
        }
      }
      if (missing) {
        outcomes.put(
            ref,
            OntologyUseJobOutcome.blocked(
                ref, task.kind(), "ontologyEntryPair", "MISSING_REQUIRED_SOURCE"));
        continue;
      }
      try {
        prepared.put(
            ref,
            factory.prepareScopedRelationUse(
                manifest,
                ref,
                context.corpus(),
                context.materials(),
                taskPrerequisites,
                inputs.profile(),
                context.providerExecutionIdentity(),
                inputs.scopeSelection().receiptSha256(),
                finalHash,
                null,
                binding.modelProtocol(OntologyUseKind.BUSINESS_BINDING),
                inputs.scopeSelection().prerequisiteRuns()));
        prerequisites.put(ref, taskPrerequisites);
        var empty = emptyBindingOutcome(binding.readingBudgetProof().journalDirectory(), runId,
            prepared.get(ref));
        if (empty.isPresent()) outcomes.put(ref, empty.orElseThrow());
        else businessBatch.add(ref);
      } catch (IllegalArgumentException blocked) {
        String code = localPreparationBlockCode(blocked);
        if (code == null) throw blocked;
        outcomes.put(
            ref, scopedPreparationBlocked(ref, task.kind(), "ontologyEntryPair", code, blocked,
                !binding.affectedTaskRefs().isEmpty()));
      }
    }
    if (!businessBatch.isEmpty()) {
      if (configuration == null) {
        configuration = requireConfiguration(runId, inputs.profile());
        requireUseBinding(configuration, context.providerExecutionIdentity());
      }
      executeScopedMixedBatch(
          runId, binding, configuration, businessBatch, prepared, outcomes, manifest);
    }
    List<OntologyUseJobOutcome> ordered = new ArrayList<>();
    for (String ref : stage) {
      OntologyUseJobOutcome outcome = outcomes.get(ref);
      if (outcome == null || outcome.kind() != manifest.task(ref).kind()) {
        throw invalid("ONTOLOGY_USE_OUTCOME_SCOPE_INVALID");
      }
      ordered.add(outcome);
    }
    OntologyUseRoundResultSet results = new OntologyUseRoundResultSet(ordered);
    requireExactUseOutcomes(results, stage, null);
    OntologyPublication publication =
        new OntologyCatalogPublisher(modules, steps, modules, outputControls, binding.modelEvidenceProjection(), scopedProjectionVerifier, binding.firstLayerValidationPolicy())
            .withSemanticUsePublication(binding.semanticPublication())
            .publishScopedCatalog(
                runId,
                outputControls,
                inputs.evidenceInput().step05Reference(),
                sourceBasis,
                manifest,
                context.corpus(),
                context.materials(),
                results,
                binding.pageSelection(),
                binding.explicitLegacyTaskRefs(),
                finalRefs,
                null,
                inputs.profile(),
                prepared,
                prerequisites,
                inputs.scopeSelection().prerequisiteRuns(),
                binding.affectedTaskRefs(),
                context.verifiedSourceTexts(), binding.referenceProtocol(), context.nativeCorrectionTarget(),
                context.sourceSelectionReading());
    boolean contractComplete = allContractComplete(results);
    boolean requiredScopeComplete =
        allUseRefs(manifest, null).equals(finalRefs)
            && stage.equals(eligibleStage)
            && taskRefs(selected, OntologyUseKind.LOCAL).stream()
                .allMatch(
                    ref -> {
                      OntologyUsePublishedOutcome local = locals.get(ref);
                      return local != null
                          && local.contractComplete()
                          && (local.status() == OntologyUseJobOutcome.Status.SUCCEEDED
                              || local.status() == OntologyUseJobOutcome.Status.REUSED);
                    })
            && results.executionComplete()
            && contractComplete;
    return AnalysisRunOutput.ontology(
        new OntologyRunOutput(
            OntologyRunOutput.Kind.ONTOLOGY_SCOPED_CATALOG,
            null,
            publication.checkpoint(),
            inputs.evidenceInput().step05Reference(),
            sourceBasis,
            inputs.manifestFingerprint(),
            results.executionComplete(),
            contractComplete,
            requiredScopeComplete,
            contractComplete ? "CANDIDATE_UNREVIEWED" : "CONTRACT_INVALID"));
  }

  private void executeScopedMixedBatch(
      AnalysisRunId runId,
      OntologyUseExecutionContext.ScopedBinding binding,
      ModelJobExecutionConfiguration configuration,
      List<String> refs,
      Map<String, PreparedOntologyUseRequest> prepared,
      Map<String, OntologyUseJobOutcome> outcomes,
      UseTaskManifest manifest) {
    OntologyUseRoundResultSet executed =
        new OntologyTaskExecutor(configuration, savedOutcomesOnly)
            .executeUses(
                refs.stream().map(prepared::get).toList(),
                "ontologyEntryPair",
                scopedReadingBudget(configuration, runId, binding, "ontology-entry-pair"));
    requireExactUseOutcomes(executed, refs, null);
    for (OntologyUseJobOutcome outcome : executed.outcomes()) {
      if (outcome.kind() != manifest.task(outcome.taskRef()).kind()
          || outcomes.putIfAbsent(outcome.taskRef(), outcome) != null) {
        throw invalid("ONTOLOGY_USE_OUTCOME_SCOPE_INVALID");
      }
    }
  }

  private static List<OntologyRecordRef> scopedValidReferences(ObjectNode validation) {
    if (!(validation.get("validReferenceCatalog") instanceof ArrayNode values)) {
      throw invalid("ONTOLOGY_SCOPED_CONTEXT_INVALID");
    }
    List<OntologyRecordRef> refs = new ArrayList<>();
    Set<OntologyRecordRef> seen = new LinkedHashSet<>();
    for (JsonNode item : values) {
      if (!(item instanceof ObjectNode value)
          || value.size() != 3
          || !value.path("taskRef").isTextual()
          || !value.path("category").isTextual()
          || !value.path("path").isTextual()) throw invalid("ONTOLOGY_SCOPED_CONTEXT_INVALID");
      OntologyRecordRef ref =
          new OntologyRecordRef(
              value.path("taskRef").textValue(),
              value.path("category").textValue(),
              value.path("path").textValue());
      if (!seen.add(ref)) throw invalid("ONTOLOGY_SCOPED_CONTEXT_INVALID");
      refs.add(ref);
    }
    return List.copyOf(refs);
  }

  private static String canonicalHash(JsonNode value) {
    return sha256Canonical(new CanonicalJsonCodec().encodeCanonical(value));
  }

  private AnalysisRunOutput executeUseSingles(
      AnalysisRunId runId,
      OntologyRunInputs inputs,
      SelectedSourceBasis sourceBasis,
      ArtifactControls outputControls,
      OntologyUseExecutionContext context) {
    UseTaskManifest manifest = context.manifest();
    List<UseTaskManifest.Task> closure =
        manifest.expandSelection(inputs.selectedTaskRefs(), Set.of());
    requireExactUseClosure(context, closure);
    List<String> localRefs = taskRefs(closure, OntologyUseKind.LOCAL);
    OntologyUseSelection selection =
        new OntologyUseSelection(
            inputs.selectedTaskRefs().stream().sorted().toList(), List.of(), localRefs);

    List<PreparedOntologyUseRequest> prepared = new java.util.ArrayList<>();
    OntologyRequestFactory factory = new OntologyRequestFactory();
    Map<String, OntologyUseJobOutcome> outcomes = new LinkedHashMap<>();
    for (String ref : localRefs) {
      try {
        prepared.add(
            factory.prepareUse(
                manifest,
                ref,
                context.corpus(),
                context.materials(),
                OntologyUsePrerequisites.none(),
                inputs.profile(),
                context.providerExecutionIdentity()));
      } catch (IllegalArgumentException blocked) {
        String code = localPreparationBlockCode(blocked);
        if (code == null) throw blocked;
        outcomes.put(
            ref,
            OntologyUseJobOutcome.blocked(ref, OntologyUseKind.LOCAL, "ontologySingleEntry", code));
      }
    }
    if (!prepared.isEmpty()) {
      ModelJobExecutionConfiguration configuration = requireConfiguration(runId, inputs.profile());
      requireUseBinding(configuration, context.providerExecutionIdentity());
      OntologyUseRoundResultSet executed =
          new OntologyTaskExecutor(configuration, savedOutcomesOnly).executeUses(prepared, "ontologySingleEntry");
      for (OntologyUseJobOutcome outcome : executed.outcomes()) {
        if (outcomes.putIfAbsent(outcome.taskRef(), outcome) != null) {
          throw invalid("ONTOLOGY_USE_DUPLICATE_LOCAL_OUTCOME");
        }
      }
    }
    List<OntologyUseJobOutcome> ordered = new java.util.ArrayList<>();
    for (String ref : localRefs) {
      OntologyUseJobOutcome outcome = outcomes.get(ref);
      if (outcome == null) throw invalid("ONTOLOGY_USE_LOCAL_OUTCOME_MISSING");
      ordered.add(outcome);
    }
    OntologyUseRoundResultSet results = new OntologyUseRoundResultSet(ordered);
    requireExactUseOutcomes(results, localRefs, OntologyUseKind.LOCAL);
    ModulePublicationReference checkpoint =
        new OntologyCheckpointPublisher(modules)
            .publishUses(
                runId,
                outputControls,
                inputs.evidenceInput().step05Reference(),
                sourceBasis,
                manifest,
                results,
                selection);
    boolean contractComplete = allContractComplete(results);
    boolean requiredScopeComplete =
        allUseRefs(manifest, OntologyUseKind.LOCAL).equals(selection.selectedUseTaskRefs())
            && results.executionComplete()
            && contractComplete;
    return AnalysisRunOutput.ontology(
        new OntologyRunOutput(
            OntologyRunOutput.Kind.ONTOLOGY_SINGLE,
            checkpoint,
            null,
            inputs.evidenceInput().step05Reference(),
            sourceBasis,
            inputs.manifestFingerprint(),
            results.executionComplete(),
            contractComplete,
            requiredScopeComplete,
            contractComplete ? "CANDIDATE_UNREVIEWED" : "CONTRACT_INVALID"));
  }

  private AnalysisRunOutput executeUseCatalog(
      AnalysisStepExecutionRequest executionRequest,
      OntologyRunInputs inputs,
      SelectedSourceBasis sourceBasis,
      ArtifactControls outputControls,
      OntologyUseExecutionContext context) {
    OntologyUseCheckpoint first = context.firstUseCheckpoint();
    if (first == null) {
      first =
          new OntologyCheckpointReader(modules, steps)
              .reopenUses(inputs.firstRoundCheckpoint(), sourceBasis);
    }
    UseTaskManifest manifest = context.manifest();
    if (!inputs.firstRoundCheckpoint().equals(first.checkpoint())
        || !sourceBasis.equals(first.sourceBasis())
        || !manifest.sourceKey().equals(first.manifest().sourceKey())
        || !manifest.canonicalSha256().equals(first.manifest().canonicalSha256())
        || !first.evidencePublication().equals(inputs.evidenceInput().step05Reference())
        || !first.selection().oldPairTaskRefs().isEmpty()) {
      throw invalid("ONTOLOGY_USE_FIRST_CHECKPOINT_INVALID");
    }
    List<UseTaskManifest.Task> closure =
        manifest.expandSelection(first.selection().oldSingleTaskRefs(), inputs.selectedTaskRefs());
    requireExactUseClosure(context, closure);
    List<String> localRefs = taskRefs(closure, OntologyUseKind.LOCAL);
    List<String> pairRefs = nonLocalRefs(closure);
    OntologyUseSelection selection =
        new OntologyUseSelection(
            first.selection().oldSingleTaskRefs(),
            inputs.selectedTaskRefs().stream().sorted().toList(),
            pairRefs);
    Map<String, OntologyUsePublishedOutcome> published = new LinkedHashMap<>();
    for (OntologyUsePublishedOutcome outcome : first.publishedOutcomes()) {
      if (published.putIfAbsent(outcome.taskRef(), outcome) != null) {
        throw invalid("ONTOLOGY_USE_FIRST_CHECKPOINT_DUPLICATE_OUTCOME");
      }
    }
    List<OntologyUseJobOutcome> rehydrated = new java.util.ArrayList<>();
    OntologyRequestFactory factory = new OntologyRequestFactory();
    for (String ref : localRefs) {
      OntologyUsePublishedOutcome outcome = published.remove(ref);
      if (outcome == null) throw invalid("ONTOLOGY_USE_FIRST_CHECKPOINT_SCOPE_INVALID");
      if (outcome.status() == OntologyUseJobOutcome.Status.BLOCKED_BY_DEPENDENCY) {
        rehydrated.add(rehydrateBlockedLocal(outcome));
      } else {
        PreparedOntologyUseRequest prepared =
            factory.prepareUse(
                manifest,
                ref,
                context.corpus(),
                context.materials(),
                OntologyUsePrerequisites.none(),
                inputs.profile(),
                context.firstRoundExecutionIdentity());
        rehydrated.add(outcome.rehydrate(prepared));
      }
    }
    if (!published.isEmpty()) throw invalid("ONTOLOGY_USE_FIRST_CHECKPOINT_SCOPE_INVALID");
    OntologyUseRoundResultSet localResults = new OntologyUseRoundResultSet(rehydrated);
    requireExactUseOutcomes(localResults, localRefs, OntologyUseKind.LOCAL);

    ModelJobExecutionConfiguration configuration =
        requireConfiguration(executionRequest.runId(), inputs.profile());
    requireUseBinding(configuration, context.providerExecutionIdentity());
    OntologyUseRoundResultSet pairResults =
        new OntologyDiscoveryCoordinator(configuration)
            .discoverUses(manifest, context.corpus(), context.materials(), closure, localResults);
    requireExactUseOutcomes(pairResults, pairRefs, null);
    Map<String, com.fasterxml.jackson.databind.node.ObjectNode> sourceMaps = new LinkedHashMap<>();
    for (OntologyUseJobOutcome outcome : pairResults.outcomes()) {
      OntologyUsePublishedOutcome compact = OntologyUsePublishedOutcome.from(outcome);
      if (compact.sourceMap() != null) sourceMaps.put(outcome.taskRef(), compact.sourceMap());
    }
    OntologyUsePublicationContext publicationContext =
        new OntologyUsePublicationContext(
            executionRequest.runId(),
            outputControls,
            inputs.evidenceInput().step05Reference(),
            first.checkpoint(),
            sourceBasis);
    OntologyPublication publication =
        new OntologyCatalogPublisher(modules, steps, modules, outputControls)
            .publishUses(
                new OntologyUseCatalogInput(
                    publicationContext, first, manifest, pairResults, sourceMaps, selection));
    boolean contractComplete =
        allContractComplete(localResults) && allContractComplete(pairResults);
    boolean executionComplete = localResults.executionComplete() && pairResults.executionComplete();
    boolean requiredScopeComplete =
        allUseRefs(manifest, null)
                .equals(closure.stream().map(UseTaskManifest.Task::taskRef).sorted().toList())
            && executionComplete
            && contractComplete;
    return AnalysisRunOutput.ontology(
        new OntologyRunOutput(
            OntologyRunOutput.Kind.ONTOLOGY_CATALOG,
            first.checkpoint(),
            publication.checkpoint(),
            inputs.evidenceInput().step05Reference(),
            sourceBasis,
            inputs.manifestFingerprint(),
            executionComplete,
            contractComplete,
            requiredScopeComplete,
            contractComplete ? "CANDIDATE_UNREVIEWED" : "CONTRACT_INVALID"));
  }

  private AnalysisRunOutput executeSingles(
      AnalysisRunId runId,
      OntologyRunInputs inputs,
      SelectedSourceBasis sourceBasis,
      ArtifactControls outputControls,
      OntologyEvidenceCorpus corpus,
      OntologyTaskManifest fullManifest,
      String manifestFingerprint) {
    ModelJobExecutionConfiguration configuration = requireConfiguration(runId, inputs.profile());

    var projector = new OntologyReadingProjector();
    var factory = new OntologyRequestFactory();
    var requests =
        fullManifest.singletons().stream()
            .filter(task -> inputs.selectedTaskRefs().contains(task.taskRef()))
            .map(
                task ->
                    factory.prepareUnbounded(
                        projector.project(corpus, task), FirstRoundInputs.none(), inputs.profile()))
            .toList();
    OntologyRoundResultSet results =
        new OntologyTaskExecutor(configuration).execute(requests, "ontologySingleEntry");
    OutcomeScope scope = requireExactSelectedOutcomeScope(results, inputs.selectedTaskRefs());

    ModulePublicationReference checkpoint =
        new OntologyCheckpointPublisher(modules)
            .publishSingles(
                runId,
                outputControls,
                inputs.evidenceInput().step05Reference(),
                sourceBasis,
                fullManifest,
                results);

    OntologyRunOutput output =
        new OntologyRunOutput(
            OntologyRunOutput.Kind.ONTOLOGY_SINGLE,
            checkpoint,
            null,
            inputs.evidenceInput().step05Reference(),
            sourceBasis,
            manifestFingerprint,
            scope.executionComplete(),
            scope.allContractComplete(),
            scope.requiredScopeComplete()
                && inputs.selectedTaskRefs().size() == fullManifest.singletons().size(),
            scope.allContractComplete() ? "CANDIDATE_UNREVIEWED" : "CONTRACT_INVALID");
    return AnalysisRunOutput.ontology(output);
  }

  private AnalysisRunOutput executeCatalog(
      AnalysisStepExecutionRequest executionRequest,
      OntologyRunInputs inputs,
      SelectedSourceBasis sourceBasis,
      ArtifactControls outputControls,
      OntologyEvidenceCorpus corpus,
      OntologyTaskManifest fullManifest,
      String manifestFingerprint) {
    OntologySingleCheckpoint first =
        new OntologyCheckpointReader(modules, steps)
            .reopenSingles(inputs.firstRoundCheckpoint(), sourceBasis);
    requireFrozenFirstRound(first, inputs, sourceBasis, fullManifest, manifestFingerprint);

    // The composition root validates the immutable configuration-reference JSON before it creates
    // this opaque factory. The factory itself cannot prove the reference it was composed from.
    ModelJobExecutionConfiguration configuration =
        requireConfiguration(executionRequest.runId(), inputs.profile());

    OntologyPublicationContext context =
        new OntologyPublicationContext(
            executionRequest.runId(),
            outputControls,
            inputs.evidenceInput().step05Reference(),
            first.checkpoint(),
            sourceBasis);
    OntologyDiscoveryResult discovery =
        new OntologyDiscoveryCoordinator(configuration)
            .discover(
                new OntologyDiscoveryRequest(
                    corpus, fullManifest, first.results(), inputs.selectedTaskRefs(), context));
    OutcomeScope pairScope =
        requireExactSelectedOutcomeScope(discovery.pairResults(), inputs.selectedTaskRefs());

    OntologyPublication publication =
        new CanonicalBusinessProcessPublisher(modules, steps, modules, outputControls)
            .publish(discovery);
    boolean executionComplete = coverageFlag(publication, "executionComplete");
    boolean contractComplete = coverageFlag(publication, "contractComplete");
    boolean requiredScopeComplete = coverageFlag(publication, "requiredScopeComplete");
    if (executionComplete != pairScope.executionComplete()) {
      throw invalid("ONTOLOGY_CATALOG_EXECUTION_COVERAGE_INVALID");
    }

    OntologyRunOutput output =
        new OntologyRunOutput(
            OntologyRunOutput.Kind.ONTOLOGY_CATALOG,
            first.checkpoint(),
            publication.checkpoint(),
            inputs.evidenceInput().step05Reference(),
            sourceBasis,
            manifestFingerprint,
            executionComplete,
            contractComplete,
            requiredScopeComplete,
            contractComplete ? "CANDIDATE_UNREVIEWED" : "CONTRACT_INVALID");
    return AnalysisRunOutput.ontology(output);
  }

  private void requireOntologyRequestShape(
      AnalysisStepExecutionRequest request,
      OntologyRunInputs inputs,
      SelectedSourceBasis sourceBasis) {
    if (sourceBasis == null
        || !sourceBasis.equals(inputs.evidenceInput().expectedSourceBasis())
        || request.exactMaterialId() != null) {
      throw invalid("ONTOLOGY_PERSISTED_REQUEST_INVALID");
    }
    switch (inputs.operation()) {
      case SINGLE -> {
        if (request.intent() != AnalysisExecutionIntent.RECOGNIZE_ONTOLOGY
            || request.upstreamRunId() != null
            || inputs.firstRoundCheckpoint() != null) {
          throw invalid("ONTOLOGY_SINGLE_EXECUTION_REQUEST_INVALID");
        }
      }
      case CATALOG -> {
        if (inputs.scopeSelection() != null
            ? request.intent() != AnalysisExecutionIntent.CONSOLIDATE_SCOPED_ONTOLOGY
                || request.upstreamRunId() != null
                || inputs.firstRoundCheckpoint() != null
            : request.intent() != AnalysisExecutionIntent.CONSOLIDATE_ONTOLOGY
                || inputs.firstRoundCheckpoint() == null
                || !checkpointOwner(inputs.firstRoundCheckpoint())
                    .equals(request.upstreamRunId())) {
          throw invalid("ONTOLOGY_CATALOG_EXECUTION_REQUEST_INVALID");
        }
      }
    }
  }

  private static void requireExactUseClosure(
      OntologyUseExecutionContext context, List<UseTaskManifest.Task> expected) {
    List<String> actualRefs =
        context.expandedSelection().stream().map(UseTaskManifest.Task::taskRef).sorted().toList();
    List<String> expectedRefs =
        expected.stream().map(UseTaskManifest.Task::taskRef).sorted().toList();
    if (!actualRefs.equals(expectedRefs)) {
      throw invalid("ONTOLOGY_USE_EXPANDED_SELECTION_INVALID");
    }
  }

  private static void requireExactUseOutcomes(
      OntologyUseRoundResultSet results, List<String> expectedRefs, OntologyUseKind exactKind) {
    Map<String, OntologyUseJobOutcome> byRef = new LinkedHashMap<>();
    for (OntologyUseJobOutcome outcome : results.outcomes()) {
      if ((exactKind != null && outcome.kind() != exactKind)
          || (exactKind == null && outcome.kind() == OntologyUseKind.LOCAL)
          || byRef.putIfAbsent(outcome.taskRef(), outcome) != null) {
        throw invalid("ONTOLOGY_USE_OUTCOME_SCOPE_INVALID");
      }
    }
    if (!byRef.keySet().equals(new LinkedHashSet<>(expectedRefs))) {
      throw invalid("ONTOLOGY_USE_OUTCOME_SCOPE_INVALID");
    }
  }

  private static List<String> taskRefs(
      List<UseTaskManifest.Task> tasks, OntologyUseKind requiredKind) {
    return tasks.stream()
        .filter(task -> task.kind() == requiredKind)
        .map(UseTaskManifest.Task::taskRef)
        .sorted()
        .toList();
  }

  private static List<String> nonLocalRefs(List<UseTaskManifest.Task> tasks) {
    return tasks.stream()
        .filter(task -> task.kind() != OntologyUseKind.LOCAL)
        .map(UseTaskManifest.Task::taskRef)
        .sorted()
        .toList();
  }

  private static List<String> allUseRefs(UseTaskManifest manifest, OntologyUseKind kind) {
    return manifest.tasks().stream()
        .filter(task -> kind == null || task.kind() == kind)
        .map(UseTaskManifest.Task::taskRef)
        .sorted()
        .toList();
  }

  private static boolean allContractComplete(OntologyUseRoundResultSet results) {
    return results.outcomes().stream().allMatch(OntologyUseJobOutcome::contractComplete);
  }

  /** New ordinary records carry declarations; historical results retain their old endpoint proof. */
  private static OntologyUsePrerequisites businessPrerequisites(
      OntologyUseExecutionContext.ScopedBinding binding,
      List<OntologyUsePrerequisites.Snapshot> snapshots,
      List<OntologyUsePublishedOutcome> publishedReferences) {
    return OntologyRequestFactory.isReadingDrivenValidationPolicy(binding.firstLayerValidationPolicy())
        ? OntologyUsePrerequisites.of(snapshots)
        : OntologyUsePrerequisites.withPublishedReferenceEndpointProofs(snapshots, publishedReferences);
  }

  /** Exact historical terminal answers precede the guard; only a new empty request is blocked. */
  private static java.util.Optional<OntologyUseJobOutcome> emptyBindingOutcome(
      Path journalDirectory, AnalysisRunId runId, PreparedOntologyUseRequest prepared) {
    JsonNode bindings = prepared.packet().input().get("availableBindings");
    if (prepared.packet().task().kind() != OntologyUseKind.BUSINESS_BINDING
        || bindings == null || !bindings.isObject()) throw invalid("ONTOLOGY_BINDING_MENU_INVALID");
    if (!bindings.isEmpty()) return java.util.Optional.empty();
    if (OntologyUseWireContract.isReadingDrivenSchema(prepared.schema().path("$id").asText()))
      return java.util.Optional.empty();
    var journal = new PrivateModelJobResultStore(journalDirectory, runId, "ontology-entry-pair");
    var saved = OntologyTaskExecutor.inspectSavedUse(journal, runId, "ontologyEntryPair", prepared);
    if (saved.isPresent()) return saved;
    return java.util.Optional.of(OntologyUseJobOutcome.blockedNoValidatedBindings(prepared));
  }

  private static OntologyUseJobOutcome scopedPreparationBlocked(
      String ref, OntologyUseKind kind, String phase, String code,
      IllegalArgumentException failure, boolean affectedVersion) {
    if (affectedVersion && failure instanceof OntologyRequestFactory.CapacityExceededException capacity)
      return OntologyUseJobOutcome.blockedCapacity(ref, kind, phase, capacity.preparationReceipt());
    return OntologyUseJobOutcome.blocked(ref, kind, phase, code);
  }

  /** Keeps the original private cause without reserving or dispatching any model job. */
  private static String recordScopedPreparationFailure(
      Path journalDirectory, AnalysisRunId runId, UseTaskManifest.Task task,
      IllegalArgumentException failure) {
    ObjectNode receipt = com.fasterxml.jackson.databind.node.JsonNodeFactory.instance.objectNode();
    receipt.put("schemaVersion", "ontology-private-input-preparation-failure");
    receipt.put("taskRef", task.taskRef());
    receipt.put("kind", task.kind().name());
    var trace = new java.io.StringWriter();
    failure.printStackTrace(new java.io.PrintWriter(trace));
    receipt.put("privateStacktrace", trace.toString());
    String key = canonicalHash(receipt);
    new PrivateModelJobResultStore(journalDirectory, runId, "ontology-input-preparation")
        .writeTerminalFailure(key, receipt);
    return key;
  }

  private static String localPreparationBlockCode(IllegalArgumentException failure) {
    String message = failure.getMessage();
    if (message == null) return null;
    for (String code :
        List.of("MISSING_REQUIRED_SOURCE", "ONTOLOGY_USE_REQUEST_CAPACITY_EXCEEDED")) {
      if (message.startsWith(code + ":")) return code;
    }
    return null;
  }

  private static String localPreparationBlockCode(
      IllegalArgumentException failure, UseTaskManifest.Task task) {
    String existing = localPreparationBlockCode(failure);
    if (existing != null) return existing;
    String message = failure.getMessage();
    if (message != null && message.startsWith("NO_LITERAL_CANDIDATE:")) {
      ObjectNode recipe = task.recipeMetadata();
      JsonNode candidates = recipe.get("candidates");
      return task.kind() == OntologyUseKind.REFERENCE
              && "SOURCE_SELECTION".equals(recipe.path("kindVariant").asText())
              && candidates != null
              && candidates.isArray()
              && candidates.isEmpty()
          ? "NO_LITERAL_CANDIDATE"
          : null;
    }
    return "UNRESOLVED_SOURCE_OWNER".equals(message) && hasUnresolvedSourceOwnerProof(task)
        ? "UNRESOLVED_SOURCE_OWNER"
        : null;
  }

  private static String localPreparationBlockCode(
      IllegalArgumentException failure,
      UseTaskManifest.Task task,
      UseTaskManifest manifest,
      OntologyUseMaterials materials) {
    String existing = localPreparationBlockCode(failure, task);
    if (existing != null) return existing;
    if ("UNRESOLVED_SOURCE_OWNER".equals(failure.getMessage())
        && OntologyUseRequestAssembler.isAuthenticAmbiguousSourceOwnerReference(manifest, task))
      return "UNRESOLVED_SOURCE_OWNER";
    return "UNRESOLVED_USE_PAIR: this task has no exact frozen use pair"
                .equals(failure.getMessage())
            && OntologyUseRequestAssembler.isAuthenticSingleSidedGeneralLinkResidual(
                manifest, task, materials)
        ? "UNRESOLVED_USE_PAIR"
        : null;
  }

  private static boolean hasUnresolvedSourceOwnerProof(UseTaskManifest.Task task) {
    if (task.kind() != OntologyUseKind.REFERENCE) return false;
    ObjectNode recipe = task.recipeMetadata();
    JsonNode owners = recipe.get("currentOwnerUseRefs");
    JsonNode gaps = recipe.get("gaps");
    if (!"SOURCE_SELECTION".equals(recipe.path("kindVariant").asText())
        || owners == null
        || !owners.isArray()
        || !owners.isEmpty()
        || gaps == null
        || !gaps.isArray()) return false;
    for (JsonNode gap : gaps) {
      if (gap instanceof ObjectNode object
          && object.size() == 2
          && object.path("code").isTextual()
          && object.path("detail").isTextual()
          && "UNRESOLVED_SOURCE_OWNER".equals(object.path("code").textValue())
          && "The saved source selection has no exact root owner."
              .equals(object.path("detail").textValue())) {
        return true;
      }
    }
    return false;
  }

  /** Reopens an exact non-dispatch LOCAL denominator without fabricating a prepared packet. */
  private static OntologyUseJobOutcome rehydrateBlockedLocal(OntologyUsePublishedOutcome outcome) {
    if (outcome.kind() != OntologyUseKind.LOCAL
        || outcome.status() != OntologyUseJobOutcome.Status.BLOCKED_BY_DEPENDENCY
        || outcome.outputSchema() != null
        || outcome.sourceMap() != null
        || outcome.response().isPresent()) {
      throw invalid("ONTOLOGY_USE_FIRST_BLOCKED_OUTCOME_INVALID");
    }
    String code = null;
    for (com.fasterxml.jackson.databind.JsonNode diagnostic :
        outcome.validation().withArray("diagnostics")) {
      String candidate = diagnostic.path("code").asText();
      if ("MISSING_REQUIRED_SOURCE".equals(candidate)
          || "ONTOLOGY_USE_REQUEST_CAPACITY_EXCEEDED".equals(candidate)) {
        if (code != null) throw invalid("ONTOLOGY_USE_FIRST_BLOCKED_OUTCOME_INVALID");
        code = candidate;
      }
    }
    if (code == null) throw invalid("ONTOLOGY_USE_FIRST_BLOCKED_OUTCOME_INVALID");
    OntologyUseJobOutcome restored =
        OntologyUseJobOutcome.blocked(
            outcome.taskRef(), OntologyUseKind.LOCAL, "ontologySingleEntry", code);
    if (!sameCanonical(OntologyUsePublishedOutcome.from(restored).toJson(), outcome.toJson())) {
      throw invalid("ONTOLOGY_USE_FIRST_BLOCKED_OUTCOME_INVALID");
    }
    return restored;
  }

  private static boolean sameCanonical(
      com.fasterxml.jackson.databind.JsonNode first,
      com.fasterxml.jackson.databind.JsonNode second) {
    return first != null && first.equals(second);
  }

  private static void requireUseBinding(
      ModelJobExecutionConfiguration configuration,
      com.fasterxml.jackson.databind.node.ObjectNode expectedIdentity) {
    for (String phase : List.of("ontologySingleEntry", "ontologyEntryPair")) {
      for (var binding : configuration.providerRoute(phase)) {
        if (!expectedIdentity.equals(binding.ontologyUseExecutionIdentity())) {
          throw invalid("ONTOLOGY_USE_EXECUTION_BINDING_INVALID");
        }
      }
    }
  }

  private ModelJobExecutionConfiguration requireConfiguration(
      AnalysisRunId runId, OntologyProfile profile) {
    ModelJobExecutionConfiguration configuration =
        Objects.requireNonNull(configurationFactory.apply(runId), "model execution configuration");
    if (!runId.equals(configuration.runId())
        || !profile.equals(configuration.ontologyProfile())
        || !ONTOLOGY_PHASES.equals(configuration.routing().keySet())) {
      throw invalid("ONTOLOGY_MODEL_CONFIGURATION_INVALID");
    }
    return configuration;
  }

  private static void requireFrozenFirstRound(
      OntologySingleCheckpoint first,
      OntologyRunInputs inputs,
      SelectedSourceBasis sourceBasis,
      OntologyTaskManifest fullManifest,
      String manifestFingerprint) {
    if (!first.checkpoint().equals(inputs.firstRoundCheckpoint())
        || !first.sourceBasis().equals(sourceBasis)
        || !first.evidencePublication().equals(inputs.evidenceInput().step05Reference())
        || !manifestFingerprint.equals(sha256Canonical(first.manifest().canonicalJson()))
        || !Arrays.equals(
            first.manifest().canonicalJson().copyToByteArray(),
            fullManifest.canonicalJson().copyToByteArray())) {
      throw invalid("ONTOLOGY_FIRST_ROUND_FROZEN_INPUT_MISMATCH");
    }
    rejectUncertain(first.results());
  }

  private static void requireSelectedRefs(
      OntologyTaskManifest manifest,
      OntologyRunInputs.Operation operation,
      Set<String> selectedRefs) {
    Set<String> available = new LinkedHashSet<>();
    switch (operation) {
      case SINGLE -> manifest.singletons().forEach(task -> available.add(task.taskRef()));
      case CATALOG -> manifest.pairs().forEach(task -> available.add(task.taskRef()));
    }
    if (!available.containsAll(selectedRefs)) {
      throw invalid("ONTOLOGY_SELECTED_TASK_REFS_NOT_IN_FULL_MANIFEST");
    }
  }

  private static OutcomeScope requireExactSelectedOutcomeScope(
      OntologyRoundResultSet results, Set<String> selectedRefs) {
    rejectUncertain(results);
    LinkedHashMap<String, OntologyJobOutcome> byTask = new LinkedHashMap<>();
    for (OntologyJobOutcome outcome : results.outcomes()) {
      if (byTask.putIfAbsent(outcome.taskRef(), outcome) != null) {
        throw invalid("ONTOLOGY_DUPLICATE_TASK_OUTCOME");
      }
    }
    if (!byTask.keySet().equals(selectedRefs)) {
      throw invalid("ONTOLOGY_SELECTED_TASK_OUTCOME_SCOPE_INVALID");
    }
    boolean allContractComplete =
        byTask.values().stream().allMatch(OntologyJobOutcome::contractComplete);
    return new OutcomeScope(results.executionComplete(), allContractComplete, allContractComplete);
  }

  private static void rejectUncertain(OntologyRoundResultSet results) {
    if (results.outcomes().stream()
        .anyMatch(outcome -> outcome.status() == OntologyJobOutcome.Status.UNCERTAIN_STARTED)) {
      throw new IllegalStateException("ONTOLOGY_UNCERTAIN_STARTED_NO_FORMAL_CHECKPOINT");
    }
  }

  private static AnalysisRunId checkpointOwner(ModulePublicationReference checkpoint) {
    if (!(checkpoint.address() instanceof AnalysisStepModuleAddress address)) {
      throw invalid("ONTOLOGY_FIRST_ROUND_OWNER_INVALID");
    }
    return address.runId();
  }

  private static boolean coverageFlag(OntologyPublication publication, String name) {
    if (!publication.coverage().path(name).isBoolean()) {
      throw invalid("ONTOLOGY_CATALOG_COVERAGE_INVALID");
    }
    return publication.coverage().path(name).booleanValue();
  }

  private static String sha256Canonical(ImmutableBytes bytes) {
    return sha256Utf8(new String(bytes.copyToByteArray(), StandardCharsets.UTF_8));
  }

  private static String sha256Utf8(String value) {
    try {
      return java.util.HexFormat.of()
          .formatHex(
              MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8)));
    } catch (NoSuchAlgorithmException unavailable) {
      throw new IllegalStateException("SHA-256 is unavailable", unavailable);
    }
  }

  private static IllegalArgumentException invalid(String code) {
    return new IllegalArgumentException(code);
  }

  private record OutcomeScope(
      boolean executionComplete, boolean allContractComplete, boolean requiredScopeComplete) {}
}
