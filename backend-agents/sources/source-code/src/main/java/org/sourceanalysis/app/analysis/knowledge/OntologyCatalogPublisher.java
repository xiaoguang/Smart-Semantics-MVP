package org.sourceanalysis.app.analysis.knowledge;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import org.sourceanalysis.app.adapter.provider.StructuredModelRawCapture;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyEvidenceCorpus;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyJobOutcome;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyProfile;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyRecordRef;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyRequestFactory;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyRoundResultSet;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyTaskManifest;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyTaskPlanner;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUseJobOutcome;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUseKind;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUseMaterials;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUsePrerequisites;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUsePublishedOutcome;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUseRequestAssembler;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUseRoundResultSet;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUseScopeSelection;
import org.sourceanalysis.app.analysis.interpretation.ontology.PreparedOntologyUseRequest;
import org.sourceanalysis.app.analysis.interpretation.ontology.UseTaskManifest;
import org.sourceanalysis.app.artifact.AnalysisRunId;
import org.sourceanalysis.app.artifact.AnalysisStepKey;
import org.sourceanalysis.app.artifact.AnalysisStepModuleAddress;
import org.sourceanalysis.app.artifact.AnalysisStepPublicationReference;
import org.sourceanalysis.app.artifact.AnalysisStepReceipt;
import org.sourceanalysis.app.artifact.ArtifactControls;
import org.sourceanalysis.app.artifact.ArtifactReference;
import org.sourceanalysis.app.artifact.CanonicalAnalysisStepArtifactStore;
import org.sourceanalysis.app.artifact.CanonicalJsonCodec;
import org.sourceanalysis.app.artifact.CanonicalModuleArtifactStore;
import org.sourceanalysis.app.artifact.CanonicalModulePayload;
import org.sourceanalysis.app.artifact.ImmutableBytes;
import org.sourceanalysis.app.artifact.InstalledModulePublication;
import org.sourceanalysis.app.artifact.ModuleCompletionStatus;
import org.sourceanalysis.app.artifact.ModuleInstallRequest;
import org.sourceanalysis.app.artifact.ModulePublicationReference;
import org.sourceanalysis.app.artifact.ModuleReceipt;
import org.sourceanalysis.app.artifact.ReopenedAnalysisStepPublication;
import org.sourceanalysis.app.artifact.ReopenedModulePublication;
import org.sourceanalysis.app.runtime.OntologyArtifactReader;
import org.sourceanalysis.app.runtime.OntologyRefinementExecutionContext;
import org.sourceanalysis.app.runtime.OntologyRunInputs;
import org.sourceanalysis.app.runtime.OntologyRuntimeCodec;
import org.sourceanalysis.app.runtime.SelectedSourceBasis;
import org.sourceanalysis.app.runtime.modeljob.PrivateModelJobResultStore;

/** Receipt-last publisher for the closed Step07 ontology catalog artifact set. */
public final class OntologyCatalogPublisher implements BusinessProcessPublisher {
  public static final String MODULE_VERSION = "v1";
  public static final String CATALOG_FILE = "ontology-catalog.json";
  public static final String PAIR_RESULTS_FILE = "ontology-pair-results.jsonl";
  public static final String COVERAGE_FILE = "ontology-coverage.json";
  public static final String SOURCE_MAP_FILE = "ontology-source-map.jsonl";
  public static final String ADMISSION_FILE = "ontology-admission.json";
  public static final String REFINEMENT_FILE = "ontology-refinement.jsonl";
  public static final String CATALOG_TYPE = "REPOSITORY_KNOWLEDGE_ONTOLOGY_CATALOG";
  public static final String PAIR_RESULTS_TYPE = "REPOSITORY_KNOWLEDGE_ONTOLOGY_PAIR_RESULTS";
  public static final String COVERAGE_TYPE = "REPOSITORY_KNOWLEDGE_ONTOLOGY_COVERAGE";
  public static final String SOURCE_MAP_TYPE = "REPOSITORY_KNOWLEDGE_ONTOLOGY_SOURCE_MAP";
  public static final String ADMISSION_TYPE = "REPOSITORY_KNOWLEDGE_ONTOLOGY_ADMISSION";
  public static final String REFINEMENT_TYPE = "REPOSITORY_KNOWLEDGE_ONTOLOGY_REFINEMENT";
  public static final String CATALOG_SCHEMA = "ontology-catalog-v1";
  public static final String ROUND_SCHEMA = "ontology-round-result-v1";
  public static final String COVERAGE_SCHEMA = "ontology-coverage-v1";
  public static final String SOURCE_MAP_SCHEMA = "ontology-source-map-v1";
  public static final String ADMISSION_SCHEMA = "ontology-admission-v1";
  public static final String REFINEMENT_CATALOG_SCHEMA = "ontology-refinement-catalog-v1";
  public static final String REFINEMENT_LOG_SCHEMA = "ontology-refinement-log-v1";
  public static final String REFINEMENT_COVERAGE_SCHEMA = "ontology-refinement-coverage-v1";
  public static final String REFINEMENT_SOURCE_MAP_SCHEMA = "ontology-refinement-source-map-v1";
  public static final String REFINEMENT_ADMISSION_SCHEMA = "ontology-refinement-admission-v1";
  private static final java.util.regex.Pattern CURRENT_LOCAL_UNIX_PATH =
      java.util.regex.Pattern.compile("(^|[\\s\"'=])/(?:home|private|var|tmp|Volumes|mnt)/");
  private static final java.util.regex.Pattern CURRENT_LOCAL_WINDOWS_PATH =
      java.util.regex.Pattern.compile("(^|[\\s\"'=])[A-Za-z]:[\\\\/]");
  private static final Set<String> CURRENT_PRIVATE_FIELDS =
      Set.of("rawBytes", "rawArtifacts", "sourceMaps", "semanticSeed", "sourceRequest",
          "reviewedViewPlan", "currentProjection", "originalRecord");


  private final CanonicalModuleArtifactStore inputModules;
  private final CanonicalAnalysisStepArtifactStore inputSteps;
  private final CanonicalModuleArtifactStore outputModules;
  private final org.sourceanalysis.app.artifact.ArtifactControls outputControls;
  private final String scopedProjectionRule;
  private final String firstLayerValidationPolicy;
  private final boolean semanticPublication;
  private final OntologyCheckpointReader.ScopedProjectionVerifier scopedProjectionVerifier;
  private final OntologyCatalogCodec catalogCodec = new OntologyCatalogCodec();

  public OntologyCatalogPublisher(
      CanonicalModuleArtifactStore inputModules,
      CanonicalAnalysisStepArtifactStore inputSteps,
      CanonicalModuleArtifactStore outputModules,
      org.sourceanalysis.app.artifact.ArtifactControls outputControls) {
    this(inputModules, inputSteps, outputModules, outputControls, null, null);
  }

  public OntologyCatalogPublisher(CanonicalModuleArtifactStore inputModules,
      CanonicalAnalysisStepArtifactStore inputSteps, CanonicalModuleArtifactStore outputModules,
      org.sourceanalysis.app.artifact.ArtifactControls outputControls, String scopedProjectionRule,
      OntologyCheckpointReader.ScopedProjectionVerifier scopedProjectionVerifier) {
    this(inputModules, inputSteps, outputModules, outputControls, scopedProjectionRule,
        scopedProjectionVerifier, null);
  }

  public OntologyCatalogPublisher(CanonicalModuleArtifactStore inputModules,
      CanonicalAnalysisStepArtifactStore inputSteps, CanonicalModuleArtifactStore outputModules,
      org.sourceanalysis.app.artifact.ArtifactControls outputControls, String scopedProjectionRule,
      OntologyCheckpointReader.ScopedProjectionVerifier scopedProjectionVerifier,
      String firstLayerValidationPolicy) {
    this(inputModules, inputSteps, outputModules, outputControls, scopedProjectionRule,
        scopedProjectionVerifier, firstLayerValidationPolicy, false);
  }

  private OntologyCatalogPublisher(CanonicalModuleArtifactStore inputModules,
      CanonicalAnalysisStepArtifactStore inputSteps, CanonicalModuleArtifactStore outputModules,
      ArtifactControls outputControls, String scopedProjectionRule,
      OntologyCheckpointReader.ScopedProjectionVerifier scopedProjectionVerifier,
      String firstLayerValidationPolicy, boolean semanticPublication) {
    this.semanticPublication = semanticPublication;
    this.inputModules = Objects.requireNonNull(inputModules, "input modules");
    this.inputSteps = Objects.requireNonNull(inputSteps, "input steps");
    this.outputModules = Objects.requireNonNull(outputModules, "output modules");
    this.outputControls = Objects.requireNonNull(outputControls, "output controls");
    new OntologyRequestFactory(scopedProjectionRule, firstLayerValidationPolicy);
    this.scopedProjectionRule = scopedProjectionRule;
    this.firstLayerValidationPolicy = firstLayerValidationPolicy;
    this.scopedProjectionVerifier = scopedProjectionVerifier;
  }

  public OntologyCatalogPublisher withSemanticUsePublication(boolean enabled) {
    return new OntologyCatalogPublisher(inputModules, inputSteps, outputModules, outputControls,
        scopedProjectionRule, scopedProjectionVerifier, firstLayerValidationPolicy, enabled);
  }

  private String usePublicationSchema(String legacy) {
    return semanticPublication ? OntologyUsePublicationContract.semanticSchema(legacy) : legacy;
  }

  private boolean readingDrivenRecords() {
    return OntologyRequestFactory.isReadingDrivenValidationPolicy(firstLayerValidationPolicy);
  }

  private String businessBindingProtocol() {
    return readingDrivenRecords()
        ? org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUseWireContract
            .readingDrivenSchemaId(OntologyUseKind.BUSINESS_BINDING)
        : "urn:sourceanalysis:ontology-business-binding-response-v2";
  }

  @Override
  public OntologyPublication publish(OntologyDiscoveryResult result) {
    Objects.requireNonNull(result, "ontology discovery result");
    OntologyPublicationContext context = result.context();
    if (!outputControls.equals(context.controls())) throw invalid();
    OntologySingleCheckpoint first =
        new OntologyCheckpointReader(inputModules, inputSteps)
            .reopenSingles(context.firstRoundCheckpoint(), context.sourceBasis());
    verifyFrozenFirst(result, context, first);
    ObjectNode catalog = catalogCodec.recordJson(result.catalog());
    byte[] catalogBytes = catalogCodec.encode(catalog).copyToByteArray();
    String catalogHash = OntologyPublicationSupport.sha256Hex(catalogBytes);
    String manifestHash =
        OntologyPublicationSupport.sha256Hex(first.manifest().canonicalJson().copyToByteArray());
    ObjectNode coverage = coverage(context, first, result.pairResults(), manifestHash);
    OntologyAdmissionDecision decision =
        new OntologyAdmissionDecision(
            catalogHash,
            manifestHash,
            "ontology-response-v1",
            "CANDIDATE_UNREVIEWED",
            "UNREVIEWED");
    ObjectNode admission = admission(decision, catalogHash, manifestHash);
    Map<String, ObjectNode> sourceMaps = checkedSourceMaps(result, first);

    ReopenedModulePublication reopenedFirst = inputModules.reopen(first.checkpoint());
    ReopenedAnalysisStepPublication reopenedEvidence =
        inputSteps.reopen(first.evidencePublication());
    if (!first.checkpoint().equals(reopenedFirst.reference())
        || !first.evidencePublication().equals(reopenedEvidence.reference())) throw invalid();
    Map<String, ArtifactReference> upstream = new LinkedHashMap<>();
    reopenedFirst.receipt().payloadArtifacts().forEach(value -> add(upstream, value));
    reopenedEvidence.receipt().semanticArtifacts().forEach(value -> add(upstream, value));

    boolean complete =
        first.results().executionComplete()
            && result.pairResults().executionComplete()
            && OntologyPublicationSupport.allContractComplete(first.results())
            && OntologyPublicationSupport.allContractComplete(result.pairResults());
    InstalledModulePublication installed =
        outputModules.install(
            new ModuleInstallRequest(
                new AnalysisStepModuleAddress(
                    context.outputRunId(),
                    AnalysisStepKey.REPOSITORY_KNOWLEDGE,
                    6,
                    "ontology-catalog-publisher"),
                MODULE_VERSION,
                upstream.values().stream()
                    .sorted(
                        Comparator.comparing((ArtifactReference ref) -> ref.artifactId().value())
                            .thenComparing(ref -> ref.sha256().value()))
                    .toList(),
                outputControls,
                complete
                    ? ModuleCompletionStatus.SUCCEEDED
                    : ModuleCompletionStatus.SUCCEEDED_WITH_GAPS,
                complete ? List.of() : List.of("ONTOLOGY_EXECUTION_OR_CONTRACT_INCOMPLETE"),
                List.of(
                        OntologyPublicationSupport.standalonePayload(
                            outputModules, CATALOG_FILE, CATALOG_TYPE, CATALOG_SCHEMA, catalog),
                        OntologyPublicationSupport.jsonlPayload(
                            outputModules,
                            PAIR_RESULTS_FILE,
                            PAIR_RESULTS_TYPE,
                            ROUND_SCHEMA,
                            pairRecords(first.manifest(), result.pairResults())),
                        OntologyPublicationSupport.standalonePayload(
                            outputModules, COVERAGE_FILE, COVERAGE_TYPE, COVERAGE_SCHEMA, coverage),
                        OntologyPublicationSupport.jsonlPayload(
                            outputModules,
                            SOURCE_MAP_FILE,
                            SOURCE_MAP_TYPE,
                            SOURCE_MAP_SCHEMA,
                            sourceMapRecords(
                                first.manifest(),
                                sourceMaps,
                                allOutcomes(first.results(), result.pairResults()))),
                        OntologyPublicationSupport.standalonePayload(
                            outputModules,
                            ADMISSION_FILE,
                            ADMISSION_TYPE,
                            ADMISSION_SCHEMA,
                            admission))
                    .stream()
                    .sorted(
                        Comparator.comparing(
                            org.sourceanalysis.app.artifact.CanonicalModulePayload::fileName))
                    .toList()));
    return new OntologyPublication(
        catalog, coverage, sourceMaps, decision.toJson(), installed.reference());
  }

  /** Publishes the finite v2 R/C/B catalog without performing semantic admission or graph work. */
  public OntologyPublication publishUses(OntologyUseCatalogInput input) {
    return publishUses(input, null);
  }

  /** Publishes the independent scoped COMPUTATION stage without a first checkpoint. */
  public OntologyPublication publishScopedComputation(
      AnalysisRunId run,
      ArtifactControls controls,
      AnalysisStepPublicationReference evidence,
      SelectedSourceBasis sourceBasis,
      UseTaskManifest manifest,
      OntologyUseMaterials materials,
      OntologyUseRoundResultSet results,
      OntologyUseScopeSelection typedPageSelection,
      List<String> explicitLegacyTaskRefs,
      List<String> finalTaskRefs,
      OntologyUseKind readingKind,
      OntologyProfile profile,
      Map<String, PreparedOntologyUseRequest> preparedByTask) {
    return publishScopedComputation(run, controls, evidence, sourceBasis, manifest, materials,
        results, typedPageSelection, explicitLegacyTaskRefs, finalTaskRefs, readingKind, profile,
        preparedByTask, List.of());
  }

  public OntologyPublication publishScopedComputation(
      AnalysisRunId run, ArtifactControls controls, AnalysisStepPublicationReference evidence,
      SelectedSourceBasis sourceBasis, UseTaskManifest manifest, OntologyUseMaterials materials,
      OntologyUseRoundResultSet results, OntologyUseScopeSelection typedPageSelection,
      List<String> explicitLegacyTaskRefs, List<String> finalTaskRefs, OntologyUseKind readingKind,
      OntologyProfile profile, Map<String, PreparedOntologyUseRequest> preparedByTask,
      List<String> affectedTaskRefs) {
    Objects.requireNonNull(run);
    Objects.requireNonNull(controls);
    Objects.requireNonNull(evidence);
    Objects.requireNonNull(sourceBasis);
    Objects.requireNonNull(manifest);
    Objects.requireNonNull(materials);
    Objects.requireNonNull(results);
    Objects.requireNonNull(typedPageSelection);
    if (semanticPublication && !affectedTaskRefs.isEmpty()) throw invalid();
    Objects.requireNonNull(profile);
    Objects.requireNonNull(preparedByTask);
    if (!outputControls.equals(controls)
        || (readingKind != null && readingKind != OntologyUseKind.COMPUTATION)
        || !manifest.sourceKey().equals(OntologyPublicationSupport.sourceKeyFor(sourceBasis))
        || !manifest.sourceKey().equals(materials.sourceKey())) throw invalid();
    OntologyPublicationSupport.requireStepIdentity(evidence, 5, "BUSINESS_FLOWS");
    ReopenedAnalysisStepPublication reopened = inputSteps.reopen(evidence);
    if (!evidence.equals(reopened.reference())
        || !matchesEvidenceReceipt(evidence, reopened.receipt())) throw invalid();
    OntologyCheckpointReader.verifyEvidenceBasis(reopened, sourceBasis);
    OntologyUseScopeSelection actual =
        OntologyTaskPlanner.selectFrontendUses(
            materials, manifest, Set.copyOf(typedPageSelection.additionalEntryIds()));
    if (actual.hasBlockingGaps() || !actual.receipt().equals(typedPageSelection.receipt()))
      throw invalid();
    List<String> restrictions = OntologyCheckpointPublisher.sortedRefs(explicitLegacyTaskRefs);
    List<String> finalRefs =
        OntologyCheckpointPublisher.scopedFinalRefs(
            manifest, actual.directTaskRefs(), restrictions);
    if (!finalRefs.equals(finalTaskRefs)) throw invalid();
    List<String> eligible = finalRefs.stream()
        .filter(ref -> manifest.task(ref).kind() == OntologyUseKind.COMPUTATION).toList();
    List<String> stage = affectedTaskRefs.isEmpty() ? eligible
        : OntologyCheckpointPublisher.sortedRefs(affectedTaskRefs);
    if (!eligible.containsAll(stage) || (!affectedTaskRefs.isEmpty() && !stage.equals(affectedTaskRefs))) throw invalid();
    if (stage.isEmpty()
        || (readingKind == null
            && finalRefs.stream()
                .map(manifest::task)
                .anyMatch(
                    task ->
                        task.kind() != OntologyUseKind.LOCAL
                            && task.kind() != OntologyUseKind.COMPUTATION))
        || !outcomeRefs(results).equals(new LinkedHashSet<>(stage))) throw invalid();
    String receiptHash = OntologyCheckpointPublisher.hash(actual.receipt());
    String finalHash = OntologyCheckpointPublisher.selectionHash(finalRefs);
    Set<String> preparedRefs = new LinkedHashSet<>();
    Map<String, ObjectNode> sourceMaps = new LinkedHashMap<>();
    OntologyRequestFactory factory = new OntologyRequestFactory(scopedProjectionRule, firstLayerValidationPolicy);
    for (OntologyUseJobOutcome outcome : results.outcomes()) {
      UseTaskManifest.Task task = manifest.task(outcome.taskRef());
      if (task.kind() != OntologyUseKind.COMPUTATION
          || outcome.kind() != task.kind()
          || !task.dependencyTaskRefs().isEmpty()) throw invalid();
      if (outcome.status() == OntologyUseJobOutcome.Status.BLOCKED_BY_DEPENDENCY) {
        OntologyUseJobOutcome.fromJson(outcome.toJson());
        if (outcome.preparedSnapshot() != null) throw invalid();
      } else {
        preparedRefs.add(outcome.taskRef());
        PreparedOntologyUseRequest prepared = preparedByTask.get(outcome.taskRef());
        if (prepared == null) throw invalid();
        factory.requireScopedComputationResultBinding(
            manifest, outcome, prepared, profile, receiptHash, finalHash, readingKind);
      }
      ObjectNode sourceMap = OntologyUsePublishedOutcome.from(outcome).sourceMap();
      if ((outcome.status() == OntologyUseJobOutcome.Status.BLOCKED_BY_DEPENDENCY)
          != (sourceMap == null)) throw invalid();
      if (sourceMap != null) sourceMaps.put(outcome.taskRef(), sourceMap);
    }
    if (!preparedByTask.keySet().equals(preparedRefs)) throw invalid();
    String manifestHash = OntologyCheckpointPublisher.manifestHash(manifest);
    boolean sharedManifest = OntologyUsePublicationContract.isSharedManifestSchema(manifest.storageSchemaVersion());
    if (sharedManifest && !semanticPublication) throw invalid();
    ObjectNode nativeManifest = null;
    if (!sharedManifest) {
      JsonNode nativeTree = OntologyPublicationSupport.json().parseStrictJson(manifest.canonicalJson());
      if (!(nativeTree instanceof ObjectNode object)) throw invalid();
      nativeManifest = object;
      if (!manifestHash.equals(OntologyPublicationSupport.canonicalValueSha256(nativeManifest))) throw invalid();
    }
    ObjectNode catalog = JsonNodeFactory.instance.objectNode();
    catalog.put("schemaVersion", sharedManifest ? OntologyUsePublicationContract.sharedCatalogSchemaForManifest(manifest.storageSchemaVersion())
        : usePublicationSchema("ontology-use-catalog-v2"));
    catalog.put("sourceKey", manifest.sourceKey());
    catalog.put("manifestSha256", manifestHash);
    if (!sharedManifest) catalog.set("nativeManifestV1", nativeManifest);
    catalog.putNull("firstCheckpoint");
    catalog.putArray("prerequisiteRuns");
    catalog.put("operation", "CATALOG");
    if (readingKind == null) catalog.putNull("readingKind");
    else catalog.put("readingKind", readingKind.name());
    catalog.put("scopeReceiptSha256", receiptHash);
    catalog.put("selectedScopeSha256", OntologyCheckpointPublisher.selectionHash(stage));
    catalog.put("publicationState", "CANDIDATE_UNREVIEWED");
    ArrayNode candidates = catalog.putArray("candidateRecords");
    ArrayNode metrics = catalog.putArray("programMetrics");
    ArrayNode proposalsArray = catalog.putArray("proposalRefs");
    ArrayNode failures = catalog.putArray("isolatedFailures");
    List<ObjectNode> candidateValues = new ArrayList<>(),
        metricValues = new ArrayList<>(),
        proposalValues = new ArrayList<>(),
        failureValues = new ArrayList<>();
    for (OntologyUseJobOutcome outcome : results.outcomes()) {
      OntologyUsePublishedOutcome compact = OntologyUsePublishedOutcome.from(outcome);
      ObjectNode sourceMap = sourceMaps.get(outcome.taskRef());
      if (compact.response().isEmpty() || sourceMap == null) {
        failureValues.add(isolatedFailure(compact));
        continue;
      }
      String sourceMapHash = OntologyCheckpointPublisher.hash(sourceMap);
      validReferences(compact.validation())
          .forEach(
              ref ->
                  candidateValues.add(
                      candidate(ref, compact.responseFingerprint(), sourceMapHash)));
      metricValues.addAll(programMetrics(compact));
      proposalValues.addAll(proposals(compact));
    }
    candidateValues.sort(
        Comparator.comparing((ObjectNode value) -> value.path("ref").path("taskRef").asText())
            .thenComparing(value -> value.path("ref").path("category").asText())
            .thenComparing(value -> value.path("ref").path("path").asText()));
    metricValues.sort(Comparator.comparing(value -> value.path("programId").asText()));
    proposalValues.sort(
        Comparator.comparing((ObjectNode value) -> value.path("taskRef").asText())
            .thenComparing(value -> value.path("path").asText()));
    failureValues.sort(Comparator.comparing(value -> value.path("taskRef").asText()));
    rejectDuplicate(candidateValues, value -> value.path("ref").toString());
    rejectDuplicate(metricValues, value -> value.path("programId").asText());
    rejectDuplicate(
        proposalValues, value -> value.path("taskRef").asText() + value.path("path").asText());
    candidateValues.forEach(candidates::add);
    metricValues.forEach(metrics::add);
    proposalValues.forEach(proposalsArray::add);
    failureValues.forEach(failures::add);
    List<ObjectNode> records =
        new ArrayList<>(
            OntologyCheckpointPublisher.useResultRecords(
                PAIR_RESULTS_TYPE, manifest, results, stage, false));
    for (ObjectNode row : records) {
      row.put("schemaVersion", usePublicationSchema("ontology-use-round-result-v2"));
      if ("OUTCOME".equals(row.path("recordKind").asText()))
        row.put("outcomeWireVersion", "ontology-use-published-outcome-v1");
    }
    ObjectNode resultContext = (ObjectNode) records.get(0).get("context");
    resultContext.put("scopeReceiptSha256", receiptHash);
    resultContext.put("operation", "CATALOG");
    if (readingKind == null) resultContext.putNull("readingKind");
    else resultContext.put("readingKind", readingKind.name());
    resultContext.putArray("prerequisiteRuns");
    List<OntologyUsePublishedOutcome> published =
        results.outcomes().stream()
            .map(OntologyUsePublishedOutcome::from)
            .sorted(Comparator.comparing(OntologyUsePublishedOutcome::taskRef))
            .toList();
    ObjectNode coverage =
        OntologyCheckpointPublisher.scopedCoverage(
            evidence,
            sourceBasis,
            controls,
            manifest,
            published,
            actual.receipt(),
            restrictions,
            finalRefs,
            stage,
            readingKind);
    coverage.put("schemaVersion", usePublicationSchema("ontology-use-coverage-v2"));
    if (!affectedTaskRefs.isEmpty()) {
      coverage.put("schemaVersion", "ontology-use-coverage-v3");
      stage.forEach(coverage.with("selectedScope").putArray("affectedTaskRefs")::add);
    }
    coverage.put("operation", "CATALOG");
    List<String> allC =
        manifest.tasks().stream()
            .filter(task -> task.kind() == OntologyUseKind.COMPUTATION)
            .map(UseTaskManifest.Task::taskRef)
            .sorted()
            .toList();
    boolean complete = results.executionComplete() && allContractComplete(results);
    coverage.with("counts").put("plannedInManifest", allC.size());
    coverage.put("requiredScopeComplete", allC.equals(stage) && complete);
    List<ObjectNode> maps = new ArrayList<>();
    ObjectNode mapHeader = JsonNodeFactory.instance.objectNode();
    mapHeader.put("schemaVersion", usePublicationSchema("ontology-use-source-map-v2"));
    mapHeader.put("artifactType", SOURCE_MAP_TYPE);
    mapHeader.put("recordKind", "HEADER");
    ObjectNode mapContext = mapHeader.putObject("context");
    mapContext.put("sourceKey", manifest.sourceKey());
    mapContext.put("manifestSha256", manifestHash);
    mapContext.put("scopeReceiptSha256", receiptHash);
    mapContext.put("operation", "CATALOG");
    if (readingKind == null) mapContext.putNull("readingKind");
    else mapContext.put("readingKind", readingKind.name());
    mapContext.putArray("prerequisiteRuns");
    mapContext.putNull("firstCheckpoint");
    mapContext.put("outcomeCount", results.outcomes().size());
    maps.add(mapHeader);
    published.forEach(
        outcome -> {
          ObjectNode row = JsonNodeFactory.instance.objectNode();
          row.put("schemaVersion", usePublicationSchema("ontology-use-source-map-v2"));
          row.put("artifactType", SOURCE_MAP_TYPE);
          row.put("recordKind", "SOURCE_MAP");
          row.put("taskRef", outcome.taskRef());
          ObjectNode sourceMap = sourceMaps.get(outcome.taskRef());
          if (sourceMap == null) {
            row.putNull("sourceMap");
            row.putNull("sourceMapSha256");
          } else {
            row.set("sourceMap", sourceMap.deepCopy());
            row.put("sourceMapSha256", OntologyCheckpointPublisher.hash(sourceMap));
          }
          maps.add(row);
        });
    ObjectNode scope = JsonNodeFactory.instance.objectNode();
    scope.put("manifestSha256", manifestHash);
    scope.put("finalTaskRefsSha256", finalHash);
    scope.put("stageTaskRefsSha256", OntologyCheckpointPublisher.selectionHash(stage));
    scope.put("operation", "CATALOG");
    if (readingKind == null) scope.putNull("readingKind");
    else scope.put("readingKind", readingKind.name());
    scope.put("stageKind", "COMPUTATION");
    scope.putArray("prerequisiteRuns");
    ObjectNode admission =
        useAdmission(
            sharedManifest ? OntologyPublicationSupport.sharedUseCatalogSha256(catalog, manifest)
                : OntologyCheckpointPublisher.hash(catalog),
            OntologyCheckpointPublisher.hash(scope),
            results);
    admission.put("schemaVersion", usePublicationSchema("ontology-use-admission-v2"));
    admission.with("decision").put("contractVersion", usePublicationSchema("ontology-use-catalog-v2"));
    Map<String, ArtifactReference> upstreamRefs = new LinkedHashMap<>();
    reopened.receipt().semanticArtifacts().forEach(value -> add(upstreamRefs, value));
    List<ArtifactReference> upstream =
        upstreamRefs.values().stream()
            .sorted(
                Comparator.comparing((ArtifactReference ref) -> ref.artifactId().value())
                    .thenComparing(ref -> ref.sha256().value()))
            .toList();
    InstalledModulePublication installed =
        outputModules.install(
            new ModuleInstallRequest(
                new AnalysisStepModuleAddress(
                    run, AnalysisStepKey.REPOSITORY_KNOWLEDGE, 6, "ontology-catalog-publisher"),
                semanticPublication ? OntologyUsePublicationContract.PRODUCER : affectedTaskRefs.isEmpty() ? "v4" : "v9",
                upstream,
                controls,
                complete
                    ? ModuleCompletionStatus.SUCCEEDED
                    : ModuleCompletionStatus.SUCCEEDED_WITH_GAPS,
                complete ? List.of() : List.of("ONTOLOGY_USE_EXECUTION_OR_CONTRACT_INCOMPLETE"),
                List.of(
                        encodeOwnedScopedCatalog(catalog, manifest),
                        OntologyPublicationSupport.jsonlPayload(
                            outputModules,
                            PAIR_RESULTS_FILE,
                            PAIR_RESULTS_TYPE,
                            usePublicationSchema("ontology-use-round-result-v2"),
                            records),
                        OntologyPublicationSupport.standalonePayload(
                            outputModules,
                            COVERAGE_FILE,
                            COVERAGE_TYPE,
                            affectedTaskRefs.isEmpty() ? usePublicationSchema("ontology-use-coverage-v2") : "ontology-use-coverage-v3",
                            coverage),
                        OntologyPublicationSupport.jsonlPayload(
                            outputModules,
                            SOURCE_MAP_FILE,
                            SOURCE_MAP_TYPE,
                            usePublicationSchema("ontology-use-source-map-v2"),
                            maps),
                        OntologyPublicationSupport.standalonePayload(
                            outputModules,
                            ADMISSION_FILE,
                            ADMISSION_TYPE,
                            usePublicationSchema("ontology-use-admission-v2"),
                            admission))
                    .stream()
                    .sorted(
                        Comparator.comparing(
                            org.sourceanalysis.app.artifact.CanonicalModulePayload::fileName))
                    .toList()));
    // The public value is restored only after the Store's independent parsing has returned.
    if (!sharedManifest) nativeManifest.setAll(manifest.toJson());
    return new OntologyPublication(catalog, coverage, sourceMaps, admission, installed.reference());
  }

  /** Publishes a scoped R/B or mixed catalog bound to reopened prerequisites. */
  public OntologyPublication publishScopedCatalog(
      AnalysisRunId run,
      ArtifactControls controls,
      AnalysisStepPublicationReference evidence,
      SelectedSourceBasis sourceBasis,
      UseTaskManifest manifest,
      OntologyEvidenceCorpus corpus,
      OntologyUseMaterials materials,
      OntologyUseRoundResultSet results,
      OntologyUseScopeSelection typedPageSelection,
      List<String> explicitLegacyTaskRefs,
      List<String> finalTaskRefs,
      OntologyUseKind readingKind,
      OntologyProfile profile,
      Map<String, PreparedOntologyUseRequest> preparedByTask,
      Map<String, OntologyUsePrerequisites> prerequisitesByTask,
      List<OntologyRunInputs.PrerequisiteRun> prerequisiteRuns) {
    return publishScopedCatalog(run, controls, evidence, sourceBasis, manifest, corpus, materials,
        results, typedPageSelection, explicitLegacyTaskRefs, finalTaskRefs, readingKind, profile,
        preparedByTask, prerequisitesByTask, prerequisiteRuns, List.of());
  }

  public OntologyPublication publishScopedCatalog(
      AnalysisRunId run,
      ArtifactControls controls,
      AnalysisStepPublicationReference evidence,
      SelectedSourceBasis sourceBasis,
      UseTaskManifest manifest,
      OntologyEvidenceCorpus corpus,
      OntologyUseMaterials materials,
      OntologyUseRoundResultSet results,
      OntologyUseScopeSelection typedPageSelection,
      List<String> explicitLegacyTaskRefs,
      List<String> finalTaskRefs,
      OntologyUseKind readingKind,
      OntologyProfile profile,
      Map<String, PreparedOntologyUseRequest> preparedByTask,
      Map<String, OntologyUsePrerequisites> prerequisitesByTask,
      List<OntologyRunInputs.PrerequisiteRun> prerequisiteRuns,
      List<String> affectedTaskRefs) {
    return publishScopedCatalog(run, controls, evidence, sourceBasis, manifest, corpus, materials,
        results, typedPageSelection, explicitLegacyTaskRefs, finalTaskRefs, readingKind, profile,
        preparedByTask, prerequisitesByTask, prerequisiteRuns, affectedTaskRefs,
        corpus.sourceSupport().map(value -> value.sources()).orElse(null));
  }

  public OntologyPublication publishScopedCatalog(
      AnalysisRunId run, ArtifactControls controls, AnalysisStepPublicationReference evidence,
      SelectedSourceBasis sourceBasis, UseTaskManifest manifest, OntologyEvidenceCorpus corpus,
      OntologyUseMaterials materials, OntologyUseRoundResultSet results,
      OntologyUseScopeSelection typedPageSelection, List<String> explicitLegacyTaskRefs,
      List<String> finalTaskRefs, OntologyUseKind readingKind, OntologyProfile profile,
      Map<String, PreparedOntologyUseRequest> preparedByTask,
      Map<String, OntologyUsePrerequisites> prerequisitesByTask,
      List<OntologyRunInputs.PrerequisiteRun> prerequisiteRuns, List<String> affectedTaskRefs,
      org.sourceanalysis.app.analysis.inventory.VerifiedSourceTextSet verifiedSourceTexts) {
    return publishScopedCatalog(run, controls, evidence, sourceBasis, manifest, corpus, materials,
        results, typedPageSelection, explicitLegacyTaskRefs, finalTaskRefs, readingKind, profile,
        preparedByTask, prerequisitesByTask, prerequisiteRuns, affectedTaskRefs, verifiedSourceTexts,
        "ontology-use-reference-v3-corroboration-v1");
  }

  public OntologyPublication publishScopedCatalog(
      AnalysisRunId run, ArtifactControls controls, AnalysisStepPublicationReference evidence,
      SelectedSourceBasis sourceBasis, UseTaskManifest manifest, OntologyEvidenceCorpus corpus,
      OntologyUseMaterials materials, OntologyUseRoundResultSet results,
      OntologyUseScopeSelection typedPageSelection, List<String> explicitLegacyTaskRefs,
      List<String> finalTaskRefs, OntologyUseKind readingKind, OntologyProfile profile,
      Map<String, PreparedOntologyUseRequest> preparedByTask,
      Map<String, OntologyUsePrerequisites> prerequisitesByTask,
      List<OntologyRunInputs.PrerequisiteRun> prerequisiteRuns, List<String> affectedTaskRefs,
      org.sourceanalysis.app.analysis.inventory.VerifiedSourceTextSet verifiedSourceTexts,
      String expectedReferenceProtocol) {
    return publishScopedCatalog(run, controls, evidence, sourceBasis, manifest, corpus, materials,
        results, typedPageSelection, explicitLegacyTaskRefs, finalTaskRefs, readingKind, profile,
        preparedByTask, prerequisitesByTask, prerequisiteRuns, affectedTaskRefs, verifiedSourceTexts,
        expectedReferenceProtocol, null);
  }

  public OntologyPublication publishScopedCatalog(
      AnalysisRunId run, ArtifactControls controls, AnalysisStepPublicationReference evidence,
      SelectedSourceBasis sourceBasis, UseTaskManifest manifest, OntologyEvidenceCorpus corpus,
      OntologyUseMaterials materials, OntologyUseRoundResultSet results,
      OntologyUseScopeSelection typedPageSelection, List<String> explicitLegacyTaskRefs,
      List<String> finalTaskRefs, OntologyUseKind readingKind, OntologyProfile profile,
      Map<String, PreparedOntologyUseRequest> preparedByTask,
      Map<String, OntologyUsePrerequisites> prerequisitesByTask,
      List<OntologyRunInputs.PrerequisiteRun> prerequisiteRuns, List<String> affectedTaskRefs,
      org.sourceanalysis.app.analysis.inventory.VerifiedSourceTextSet verifiedSourceTexts,
      String expectedReferenceProtocol,
      org.sourceanalysis.app.adapter.cli.VerifiedNativeRecordCorrectionTarget nativeTarget) {
    return publishScopedCatalog(run, controls, evidence, sourceBasis, manifest, corpus, materials,
        results, typedPageSelection, explicitLegacyTaskRefs, finalTaskRefs, readingKind, profile,
        preparedByTask, prerequisitesByTask, prerequisiteRuns, affectedTaskRefs, verifiedSourceTexts,
        expectedReferenceProtocol, nativeTarget, null);
  }

  public OntologyPublication publishScopedCatalog(
      AnalysisRunId run, ArtifactControls controls, AnalysisStepPublicationReference evidence,
      SelectedSourceBasis sourceBasis, UseTaskManifest manifest, OntologyEvidenceCorpus corpus,
      OntologyUseMaterials materials, OntologyUseRoundResultSet results,
      OntologyUseScopeSelection typedPageSelection, List<String> explicitLegacyTaskRefs,
      List<String> finalTaskRefs, OntologyUseKind readingKind, OntologyProfile profile,
      Map<String, PreparedOntologyUseRequest> preparedByTask,
      Map<String, OntologyUsePrerequisites> prerequisitesByTask,
      List<OntologyRunInputs.PrerequisiteRun> prerequisiteRuns, List<String> affectedTaskRefs,
      org.sourceanalysis.app.analysis.inventory.VerifiedSourceTextSet verifiedSourceTexts,
      String expectedReferenceProtocol,
      org.sourceanalysis.app.adapter.cli.VerifiedNativeRecordCorrectionTarget nativeTarget,
      org.sourceanalysis.app.adapter.cli.VerifiedSourceSelectionReading sourceSelection) {
    boolean sourceSelectionPublication = semanticPublication && affectedTaskRefs != null
        && !affectedTaskRefs.isEmpty();
    if (run == null
        || controls == null
        || evidence == null
        || sourceBasis == null
        || manifest == null
        || corpus == null
        || materials == null
        || results == null
        || typedPageSelection == null
        || explicitLegacyTaskRefs == null
        || finalTaskRefs == null
        || profile == null
        || preparedByTask == null
        || prerequisitesByTask == null
        || prerequisiteRuns == null
        || affectedTaskRefs == null
        || (sourceSelectionPublication && (sourceSelection == null || nativeTarget != null
            || readingKind != null
            || !OntologyUsePublicationContract.SHARED_MATERIALS_MANIFEST_SCHEMA.equals(manifest.storageSchemaVersion())
            || !org.sourceanalysis.app.analysis.interpretation.ontology.ReferenceReadingCapability
                .SOURCE_SELECTION_READING.referenceProtocol().equals(expectedReferenceProtocol)
            || !OntologyUsePublicationContract.sourceSelectionPolicies(new CanonicalJsonCodec()).reference()
                .equals(controls.artifactPolicyRegistryRef())
            || !sourceSelection.sourceBasisSha256().equals(OntologyCheckpointPublisher.hash(
                OntologyRuntimeCodec.encodeSelectedSourceBasis(sourceBasis)))))
        || prerequisiteRuns.isEmpty()
        || !outputControls.equals(controls)
        || (readingKind != null
            && readingKind != OntologyUseKind.REFERENCE
            && readingKind != OntologyUseKind.BUSINESS_BINDING)
        || !manifest.sourceKey().equals(OntologyPublicationSupport.sourceKeyFor(sourceBasis))
        || !manifest.sourceKey().equals(materials.sourceKey())) throw invalid();
    OntologyPublicationSupport.requireStepIdentity(evidence, 5, "BUSINESS_FLOWS");
    ReopenedAnalysisStepPublication reopened = inputSteps.reopen(evidence);
    if (!evidence.equals(reopened.reference())
        || !matchesEvidenceReceipt(evidence, reopened.receipt())) throw invalid();
    OntologyCheckpointReader.verifyEvidenceBasis(reopened, sourceBasis);
    OntologyUseScopeSelection actual =
        OntologyTaskPlanner.selectFrontendUses(
            materials, manifest, Set.copyOf(typedPageSelection.additionalEntryIds()));
    if (actual.hasBlockingGaps() || !actual.receipt().equals(typedPageSelection.receipt()))
      throw invalid();
    List<String> restrictions = OntologyCheckpointPublisher.sortedRefs(explicitLegacyTaskRefs);
    List<String> finalRefs =
        OntologyCheckpointPublisher.scopedFinalRefs(
            manifest, actual.directTaskRefs(), restrictions);
    if (!finalRefs.equals(finalTaskRefs)) throw invalid();
    boolean mixed = readingKind == null;
    List<String> eligible =
        finalRefs.stream()
            .filter(
                ref ->
                    mixed
                        ? manifest.task(ref).kind() != OntologyUseKind.LOCAL
                        : manifest.task(ref).kind() == readingKind)
            .toList();
    List<String> stage = affectedTaskRefs.isEmpty() ? eligible :
        OntologyCheckpointPublisher.sortedRefs(affectedTaskRefs);
    if (!eligible.containsAll(stage) || (!affectedTaskRefs.isEmpty()
        && !stage.equals(affectedTaskRefs)))
      throw invalid();
    if (sourceSelectionPublication) {
      if (stage.size() != 2 || !stage.contains(sourceSelection.taskRef())
          || manifest.task(sourceSelection.taskRef()).kind() != OntologyUseKind.REFERENCE
          || !"SOURCE_SELECTION".equals(manifest.task(sourceSelection.taskRef()).recipeMetadata().path("kindVariant").asText())
          || stage.stream().filter(ref -> manifest.task(ref).kind() == OntologyUseKind.BUSINESS_BINDING
              && manifest.task(ref).dependencyTaskRefs().contains(sourceSelection.taskRef())).count() != 1)
        throw invalid();
    }
    if (mixed && affectedTaskRefs.isEmpty()
        && stage.stream()
            .map(manifest::task)
            .noneMatch(
                task ->
                    task.kind() == OntologyUseKind.REFERENCE
                        || task.kind() == OntologyUseKind.BUSINESS_BINDING)) throw invalid();
    List<String> stageKinds =
        stage.stream().map(ref -> manifest.task(ref).kind().name()).distinct().sorted().toList();
    if (stage.isEmpty() || !outcomeRefs(results).equals(new LinkedHashSet<>(stage)))
      throw invalid();
    boolean programResolutionLayout = !affectedTaskRefs.isEmpty() && stage.stream()
        .anyMatch(ref -> manifest.task(ref).kind() == OntologyUseKind.REFERENCE);
    if (programResolutionLayout) for (String ref : stage) {
      PreparedOntologyUseRequest prepared = preparedByTask.get(ref);
      if (prepared != null && manifest.task(ref).kind() == OntologyUseKind.REFERENCE) {
        org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUseRequestAssembler.verifyReferenceProtocol(
            prepared.packet().input(), prepared.packet().sourceMap(), expectedReferenceProtocol);
        org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUseRequestAssembler.verifyReferenceEvidenceMenu(
            prepared.packet().input(), prepared.packet().sourceMap());
        org.sourceanalysis.app.analysis.interpretation.ontology.OntologySourceSupport.verifyIssuedEvidenceUnits(
            manifest, ref, prepared.packet().sourceMap(), sourceBasis,
            Objects.requireNonNull(verifiedSourceTexts, "verified source texts"));
      }
    }
    String receiptHash = OntologyCheckpointPublisher.hash(actual.receipt());
    String finalHash = OntologyCheckpointPublisher.selectionHash(finalRefs);
    String manifestHash = OntologyCheckpointPublisher.manifestHash(manifest);
    if (!manifestHash.equals(manifest.canonicalSha256())) throw invalid();
    Map<String, OntologyUsePublishedOutcome> localOutcomes = new LinkedHashMap<>();
    Map<String, OntologyUsePrerequisites.Snapshot> localSnapshots = new LinkedHashMap<>();
    Map<String, ArtifactReference> upstreamRefs = new LinkedHashMap<>();
    reopened.receipt().semanticArtifacts().forEach(value -> add(upstreamRefs, value));
    OntologyCheckpointReader.BusinessPriorDirectory businessDirectory =
        (readingKind == OntologyUseKind.BUSINESS_BINDING || (mixed && !affectedTaskRefs.isEmpty()))
            ? new OntologyCheckpointReader(inputModules, inputSteps, sourceReaderFor(verifiedSourceTexts, sourceBasis), scopedProjectionVerifier)
                .reopenBusinessPriors(prerequisiteRuns, sourceBasis, evidence, manifest)
            : null;
    if (businessDirectory != null) {
      businessDirectory
          .receipts()
          .forEach(
              receipt -> receipt.payloadArtifacts().forEach(value -> add(upstreamRefs, value)));
    }
    String priorKey = null;
    if (businessDirectory == null)
      for (OntologyRunInputs.PrerequisiteRun prior : prerequisiteRuns) {
        if (prior == null
            || (priorKey != null && priorKey.compareTo(prior.referenceKey()) >= 0)
            || !manifest.sourceKey().equals(prior.sourceKey())
            || !manifestHash.equals(prior.useManifestSha256())) throw invalid();
        priorKey = prior.referenceKey();
        OntologyUseCheckpoint checkpoint =
            new OntologyCheckpointReader(inputModules, inputSteps, sourceReaderFor(verifiedSourceTexts, sourceBasis), scopedProjectionVerifier)
                .reopenUses(prior.checkpoint(), sourceBasis);
        if (!prior.checkpoint().equals(checkpoint.checkpoint())
            || !prior
                .runId()
                .equals(((AnalysisStepModuleAddress) checkpoint.checkpoint().address()).runId())
            || checkpoint.verifiedCheckpointReceipt() == null
            || checkpoint.verifiedEvidenceReceipt() == null
            || checkpoint.verifiedScopedSelection() == null
            || !OntologyUsePublicationContract.isScopedProducer(checkpoint.verifiedCheckpointReceipt().moduleVersion())
            || !evidence.equals(checkpoint.evidencePublication())
            || !sourceBasis.equals(checkpoint.sourceBasis())
            || !manifest.sourceKey().equals(checkpoint.manifest().sourceKey())
            || !manifestHash.equals(checkpoint.manifest().canonicalSha256())) throw invalid();
        List<String> localRefs =
            checkpoint.publishedOutcomes().stream()
                .map(OntologyUsePublishedOutcome::taskRef)
                .sorted()
                .toList();
        if ((mixed && localRefs.isEmpty())
            || !localRefs.equals(checkpoint.verifiedScopedSelection().stageTaskRefs())
            || !OntologyCheckpointPublisher.selectionHash(localRefs)
                .equals(prior.outcomeTaskRefsSha256())) throw invalid();
        for (OntologyUsePublishedOutcome local : checkpoint.publishedOutcomes()) {
          if (local.kind() != OntologyUseKind.LOCAL
              || manifest.task(local.taskRef()).kind() != OntologyUseKind.LOCAL
              || localOutcomes.putIfAbsent(local.taskRef(), local) != null) throw invalid();
          if (local.structureValid() && local.response().isPresent()) {
            OntologyUsePrerequisites.Snapshot snapshot;
            try {
              ObjectNode validation = local.validation();
              List<OntologyRecordRef> refs = validReferences(validation);
              validation.remove(
                  List.of(
                      "structureValid",
                      "contractComplete",
                      "semanticReviewState",
                      "validReferenceCatalog",
                      "admission"));
              snapshot =
                  new OntologyUsePrerequisites.Snapshot(
                      local.taskRef(), local.kind(), local.response().get(), validation, refs);
            } catch (IllegalArgumentException invalidSnapshot) {
              if (!mixed) throw invalidSnapshot;
              continue;
            }
            try {
              OntologyUsePrerequisites.of(List.of(snapshot));
              localSnapshots.put(local.taskRef(), snapshot);
            } catch (IllegalArgumentException invalidSnapshot) {
              // An unusable authentic LOCAL response can only block dependent REFERENCE work.
            }
          }
        }
        checkpoint
            .verifiedCheckpointReceipt()
            .payloadArtifacts()
            .forEach(value -> add(upstreamRefs, value));
      }
    Set<String> preparedRefs = new LinkedHashSet<>();
    Map<String, ObjectNode> sourceMaps = new LinkedHashMap<>();
    OntologyRequestFactory factory = new OntologyRequestFactory(scopedProjectionRule, firstLayerValidationPolicy);
    if (mixed) {
      validateMixedScopedOutcomes(
          manifest,
          corpus,
          materials,
          results,
          finalRefs,
          profile,
          receiptHash,
          finalHash,
          preparedByTask,
          prerequisitesByTask,
          prerequisiteRuns,
          OntologyRunInputs.ScopedSelection.effectivePrior(
              businessDirectory == null ? localSnapshots : businessDirectory.snapshots(), affectedTaskRefs),
          OntologyRunInputs.ScopedSelection.effectivePrior(
              businessDirectory == null ? Map.of() : businessDirectory.outcomes(), affectedTaskRefs),
          sourceMaps,
          !affectedTaskRefs.isEmpty(), expectedReferenceProtocol, nativeTarget, sourceSelection);
    } else
      for (OntologyUseJobOutcome outcome : results.outcomes()) {
        UseTaskManifest.Task task = manifest.task(outcome.taskRef());
        if (task.kind() != readingKind || outcome.kind() != task.kind()) throw invalid();
        Set<String> dependencies = new LinkedHashSet<>(task.dependencyTaskRefs());
        if (dependencies.size() != task.dependencyTaskRefs().size()) throw invalid();
        OntologyUsePrerequisites verifiedBusiness =
            businessDirectory == null
                ? null
                : OntologyCheckpointReader.businessPrerequisites(
                    manifest, outcome.taskRef(), businessDirectory, readingDrivenRecords());
        boolean missing = businessDirectory != null && verifiedBusiness == null;
        if (businessDirectory == null)
          for (String ref : dependencies) {
            if (manifest.task(ref).kind() != OntologyUseKind.LOCAL) throw invalid();
            if (!localSnapshots.containsKey(ref)) missing = true;
          }
        if (outcome.status() == OntologyUseJobOutcome.Status.BLOCKED_BY_DEPENDENCY) {
          List<String> reasons = scopedCatalogBlockedReasons(task, missing, manifest, materials);
          boolean runtimeForm =
              reasons.stream()
                  .anyMatch(
                      reason ->
                          sameCanonical(
                              outcome.toJson(),
                              OntologyUseJobOutcome.blocked(
                                      outcome.taskRef(), readingKind, "ontologyEntryPair", reason)
                                  .toJson()));
          if (!runtimeForm && !affectedTaskRefs.isEmpty() && !missing)
            runtimeForm = matchesCapacityReceipt(outcome);
          if (!runtimeForm && !missing
              && readingKind == OntologyUseKind.BUSINESS_BINDING) {
            PreparedOntologyUseRequest prepared = preparedByTask.get(outcome.taskRef());
            OntologyUsePrerequisites supplied = prerequisitesByTask.get(outcome.taskRef());
            if (prepared == null || supplied == null) throw invalid();
            verifyEmptyBindingPreparation(factory, manifest, outcome, prepared, corpus, materials,
                verifiedBusiness, profile, receiptHash, finalHash, readingKind, prerequisiteRuns);
            preparedRefs.add(outcome.taskRef());
            runtimeForm = true;
          }
          if (!runtimeForm) throw invalid();
        } else {
          if (missing) throw invalid();
          preparedRefs.add(outcome.taskRef());
          PreparedOntologyUseRequest prepared = preparedByTask.get(outcome.taskRef());
          OntologyUsePrerequisites supplied = prerequisitesByTask.get(outcome.taskRef());
          if (prepared == null || supplied == null) throw invalid();
          Set<String> suppliedRefs = new LinkedHashSet<>();
          for (OntologyUsePrerequisites.Snapshot snapshot : supplied.snapshots()) {
            if (snapshot == null
                || !suppliedRefs.add(snapshot.taskRef())
                || !dependencies.contains(snapshot.taskRef())
                || snapshot.kind() != manifest.task(snapshot.taskRef()).kind()) throw invalid();
            OntologyUsePrerequisites.Snapshot local =
                businessDirectory == null
                    ? localSnapshots.get(snapshot.taskRef())
                    : businessDirectory.snapshots().get(snapshot.taskRef());
            if (local == null
                || !local.response().canonicalJson().equals(snapshot.response().canonicalJson())
                || !sameCanonical(local.diagnostics(), snapshot.diagnostics())
                || !new LinkedHashSet<>(local.validReferences())
                    .equals(new LinkedHashSet<>(snapshot.validReferences()))) throw invalid();
          }
          if (!suppliedRefs.equals(dependencies)) throw invalid();
          if (programResolutionLayout && readingKind == OntologyUseKind.REFERENCE) {
            if (!prepared.packet().sourceMap().has("referencePriorCorroboration")) throw invalid();
            List<OntologyUsePrerequisites.Snapshot> actualDependencies = new ArrayList<>();
            for (String ref : task.dependencyTaskRefs()) {
              OntologyUsePrerequisites.Snapshot snapshot = businessDirectory == null
                  ? localSnapshots.get(ref) : businessDirectory.snapshots().get(ref);
              if (snapshot == null) throw invalid();
              actualDependencies.add(snapshot);
            }
            org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUseRequestAssembler.verifyReferenceAuthority(
                manifest, outcome.taskRef(), prepared.packet().sourceMap(), OntologyUsePrerequisites.of(actualDependencies),
                expectedReferenceProtocol, prepared.packet().input());
          }
          factory.requireScopedRelationResultBinding(
              manifest,
              outcome,
              prepared,
              corpus,
              materials,
              businessDirectory == null ? supplied : verifiedBusiness,
              profile,
              receiptHash,
              finalHash,
              readingKind,
              readingKind == OntologyUseKind.REFERENCE
                  ? (programResolutionLayout ? expectedReferenceProtocol
                      : org.sourceanalysis.app.analysis.interpretation.ontology.ReferenceReadingCapability
                          .forOrdinaryReading(firstLayerValidationPolicy).referenceProtocol())
                  : businessBindingProtocol(),
              prerequisiteRuns, nativeTarget);
        }
        OntologyUsePublishedOutcome compactOutcome = OntologyUsePublishedOutcome.from(outcome);
        if (readingKind == OntologyUseKind.BUSINESS_BINDING
            && compactOutcome.response().isPresent()
            && (!businessBindingProtocol()
                    .equals(compactOutcome.response().get().schemaVersion())
                || !businessBindingProtocol()
                    .equals(compactOutcome.outputSchema().path("$id").asText()))) throw invalid();
        ObjectNode sourceMap = compactOutcome.sourceMap();
        if ((outcome.status() == OntologyUseJobOutcome.Status.BLOCKED_BY_DEPENDENCY)
                != (sourceMap == null)
            || (sourceMap != null
                && !manifest.sourceKey().equals(sourceMap.path("sourceKey").asText())))
          throw invalid();
        if (sourceMap != null) sourceMaps.put(outcome.taskRef(), sourceMap);
      }
    if (!mixed
        && (!preparedByTask.keySet().equals(preparedRefs)
            || !prerequisitesByTask.keySet().equals(preparedRefs))) throw invalid();
    boolean sharedManifest = OntologyUsePublicationContract.isSharedManifestSchema(manifest.storageSchemaVersion());
    if (sharedManifest && !semanticPublication) throw invalid();
    ObjectNode nativeManifest = null;
    if (!sharedManifest) {
      JsonNode nativeTree = OntologyPublicationSupport.json().parseStrictJson(manifest.canonicalJson());
      if (!(nativeTree instanceof ObjectNode object)) throw invalid();
      nativeManifest = object;
      if (!manifestHash.equals(OntologyPublicationSupport.canonicalValueSha256(nativeManifest))) throw invalid();
    }
    ObjectNode catalog = JsonNodeFactory.instance.objectNode();
    catalog.put("schemaVersion", sharedManifest ? OntologyUsePublicationContract.sharedCatalogSchemaForManifest(manifest.storageSchemaVersion())
        : usePublicationSchema("ontology-use-catalog-v2"));
    catalog.put("sourceKey", manifest.sourceKey());
    catalog.put("manifestSha256", manifestHash);
    if (!sharedManifest) catalog.set("nativeManifestV1", nativeManifest);
    catalog.putNull("firstCheckpoint");
    catalog.set("prerequisiteRuns", OntologyRuntimeCodec.prerequisiteRunsToJson(prerequisiteRuns));
    catalog.put("operation", "CATALOG");
    if (readingKind == null) catalog.putNull("readingKind");
    else catalog.put("readingKind", readingKind.name());
    if (mixed) putMixedStageProfile(catalog, stageKinds);
    catalog.put("scopeReceiptSha256", receiptHash);
    catalog.put("selectedScopeSha256", OntologyCheckpointPublisher.selectionHash(stage));
    catalog.put("publicationState", "CANDIDATE_UNREVIEWED");
    ArrayNode candidates = catalog.putArray("candidateRecords");
    ArrayNode metrics = catalog.putArray("programMetrics");
    ArrayNode proposalsArray = catalog.putArray("proposalRefs");
    ArrayNode failures = catalog.putArray("isolatedFailures");
    List<ObjectNode> candidateValues = new ArrayList<>(),
        metricValues = new ArrayList<>(),
        proposalValues = new ArrayList<>(),
        failureValues = new ArrayList<>();
    for (OntologyUseJobOutcome outcome : results.outcomes()) {
      OntologyUsePublishedOutcome compact = OntologyUsePublishedOutcome.from(outcome);
      ObjectNode sourceMap = sourceMaps.get(outcome.taskRef());
      if (compact.response().isEmpty() || sourceMap == null) {
        failureValues.add(isolatedFailure(compact));
        continue;
      }
      String sourceMapHash = OntologyCheckpointPublisher.hash(sourceMap);
      validReferences(compact.validation())
          .forEach(
              ref ->
                  candidateValues.add(
                      candidate(ref, compact.responseFingerprint(), sourceMapHash)));
      metricValues.addAll(programMetrics(compact));
      proposalValues.addAll(proposals(compact));
    }
    candidateValues.sort(
        Comparator.comparing((ObjectNode value) -> value.path("ref").path("taskRef").asText())
            .thenComparing(value -> value.path("ref").path("category").asText())
            .thenComparing(value -> value.path("ref").path("path").asText()));
    metricValues.sort(Comparator.comparing(value -> value.path("programId").asText()));
    proposalValues.sort(
        Comparator.comparing((ObjectNode value) -> value.path("taskRef").asText())
            .thenComparing(value -> value.path("path").asText()));
    failureValues.sort(Comparator.comparing(value -> value.path("taskRef").asText()));
    rejectDuplicate(candidateValues, value -> value.path("ref").toString());
    rejectDuplicate(metricValues, value -> value.path("programId").asText());
    rejectDuplicate(
        proposalValues, value -> value.path("taskRef").asText() + value.path("path").asText());
    candidateValues.forEach(candidates::add);
    metricValues.forEach(metrics::add);
    proposalValues.forEach(proposalsArray::add);
    failureValues.forEach(failures::add);
    List<ObjectNode> records =
        new ArrayList<>(
            OntologyCheckpointPublisher.useResultRecords(
                PAIR_RESULTS_TYPE, manifest, results, stage, false));
    for (ObjectNode row : records) {
      row.put("schemaVersion", programResolutionLayout ? usePublicationSchema("ontology-use-round-result-v3") : usePublicationSchema("ontology-use-round-result-v2"));
      if ("OUTCOME".equals(row.path("recordKind").asText())) {
        row.put("outcomeWireVersion", "ontology-use-published-outcome-v1");
        if (programResolutionLayout) {
          String taskRef = row.path("outcome").path("taskRef").asText();
          OntologyUseJobOutcome publishedOutcome = results.outcomes().stream()
              .filter(value -> taskRef.equals(value.taskRef())).findFirst().orElseThrow(OntologyCatalogPublisher::invalid);
          ObjectNode sourceMap = sourceMaps.get(taskRef);
          if (publishedOutcome.kind() == OntologyUseKind.REFERENCE && publishedOutcome.response().isPresent()) {
            ObjectNode resolution = org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUseResponse
                .resolveReferenceV3(publishedOutcome.response().get(), sourceMap).toJson();
            row.set("programResolution", resolution);
            row.put("programResolutionSha256", OntologyCheckpointPublisher.hash(resolution));
            row.put("actualInputFingerprint", publishedOutcome.inputFingerprint());
          } else {
            row.putNull("programResolution"); row.putNull("programResolutionSha256"); row.putNull("actualInputFingerprint");
          }
        }
      }
    }
    ObjectNode resultContext = (ObjectNode) records.get(0).get("context");
    resultContext.put("scopeReceiptSha256", receiptHash);
    resultContext.put("operation", "CATALOG");
    if (readingKind == null) resultContext.putNull("readingKind");
    else resultContext.put("readingKind", readingKind.name());
    if (mixed) putMixedStageProfile(resultContext, stageKinds);
    resultContext.set(
        "prerequisiteRuns", OntologyRuntimeCodec.prerequisiteRunsToJson(prerequisiteRuns));
    List<OntologyUsePublishedOutcome> published =
        results.outcomes().stream()
            .map(OntologyUsePublishedOutcome::from)
            .sorted(Comparator.comparing(OntologyUsePublishedOutcome::taskRef))
            .collect(java.util.stream.Collectors.toCollection(ArrayList::new));
    ObjectNode coverage =
        OntologyCheckpointPublisher.scopedCoverage(
            evidence,
            sourceBasis,
            controls,
            manifest,
            published,
            actual.receipt(),
            restrictions,
            finalRefs,
            stage,
            readingKind);
    // Coverage owns only its small projection. Do not retain a second set of complete source maps.
    published.clear();
    coverage.put("schemaVersion", usePublicationSchema("ontology-use-coverage-v2"));
    if (!affectedTaskRefs.isEmpty()) {
      coverage.put("schemaVersion", sourceSelectionPublication
          ? OntologyUsePublicationContract.sourceSelectionSchema("ontology-use-coverage-v3")
          : "ontology-use-coverage-v3");
      stage.forEach(coverage.with("selectedScope").putArray("affectedTaskRefs")::add);
    }
    coverage.put("operation", "CATALOG");
    if (mixed) putMixedStageProfile(coverage, stageKinds);
    coverage.set("prerequisiteRuns", OntologyRuntimeCodec.prerequisiteRunsToJson(prerequisiteRuns));
    List<String> allR =
        manifest.tasks().stream()
            .filter(
                task -> mixed ? task.kind() != OntologyUseKind.LOCAL : task.kind() == readingKind)
            .map(UseTaskManifest.Task::taskRef)
            .sorted()
            .toList();
    boolean complete = results.executionComplete() && allContractComplete(results);
    coverage.with("counts").put("plannedInManifest", allR.size());
    coverage.put("requiredScopeComplete", allR.equals(stage) && complete);
    ObjectNode mapHeader = JsonNodeFactory.instance.objectNode();
    mapHeader.put("schemaVersion", usePublicationSchema("ontology-use-source-map-v2"));
    mapHeader.put("artifactType", SOURCE_MAP_TYPE);
    mapHeader.put("recordKind", "HEADER");
    ObjectNode mapContext = mapHeader.putObject("context");
    mapContext.put("sourceKey", manifest.sourceKey());
    mapContext.put("manifestSha256", manifestHash);
    mapContext.put("scopeReceiptSha256", receiptHash);
    mapContext.put("stageTaskRefsSha256", OntologyCheckpointPublisher.selectionHash(stage));
    mapContext.put("operation", "CATALOG");
    if (readingKind == null) mapContext.putNull("readingKind");
    else mapContext.put("readingKind", readingKind.name());
    if (mixed) putMixedStageProfile(mapContext, stageKinds);
    mapContext.set(
        "prerequisiteRuns", OntologyRuntimeCodec.prerequisiteRunsToJson(prerequisiteRuns));
    mapContext.putNull("firstCheckpoint");
    mapContext.put("outcomeCount", results.outcomes().size());
    List<ObjectNode> maps = scopedSourceMapRows(usePublicationSchema("ontology-use-source-map-v2"),
        mapHeader, results.outcomes().stream().map(OntologyUseJobOutcome::taskRef).toList(), sourceMaps);
    ObjectNode scope = JsonNodeFactory.instance.objectNode();
    scope.put("manifestSha256", manifestHash);
    scope.put("scopeReceiptSha256", receiptHash);
    scope.put("finalTaskRefsSha256", finalHash);
    scope.put("stageTaskRefsSha256", OntologyCheckpointPublisher.selectionHash(stage));
    scope.put("operation", "CATALOG");
    if (readingKind == null) scope.putNull("readingKind");
    else scope.put("readingKind", readingKind.name());
    if (mixed) putMixedStageProfile(scope, stageKinds);
    else scope.put("stageKind", readingKind.name());
    scope.set("prerequisiteRuns", OntologyRuntimeCodec.prerequisiteRunsToJson(prerequisiteRuns));
    ObjectNode admission =
        useAdmission(
            sharedManifest ? OntologyPublicationSupport.sharedUseCatalogSha256(catalog, manifest)
                : OntologyCheckpointPublisher.hash(catalog),
            OntologyCheckpointPublisher.hash(scope),
            results);
    admission.put("schemaVersion", usePublicationSchema("ontology-use-admission-v2"));
    admission.with("decision").put("contractVersion", usePublicationSchema("ontology-use-catalog-v2"));
    List<ArtifactReference> upstream =
        upstreamRefs.values().stream()
            .sorted(
                Comparator.comparing((ArtifactReference ref) -> ref.artifactId().value())
                    .thenComparing(ref -> ref.sha256().value()))
            .toList();
    InstalledModulePublication installed =
        outputModules.install(
            new ModuleInstallRequest(
                new AnalysisStepModuleAddress(
                    run, AnalysisStepKey.REPOSITORY_KNOWLEDGE, 6, "ontology-catalog-publisher"),
                semanticPublication ? OntologyUsePublicationContract.PRODUCER : affectedTaskRefs.isEmpty() ? "v4" : "v9",
                upstream,
                controls,
                complete
                    ? ModuleCompletionStatus.SUCCEEDED
                    : ModuleCompletionStatus.SUCCEEDED_WITH_GAPS,
                complete ? List.of() : List.of("ONTOLOGY_USE_EXECUTION_OR_CONTRACT_INCOMPLETE"),
                List.of(
                        encodeOwnedScopedCatalog(catalog, manifest),
                        OntologyPublicationSupport.jsonlPayload(
                            outputModules,
                            PAIR_RESULTS_FILE,
                            PAIR_RESULTS_TYPE,
                            programResolutionLayout ? usePublicationSchema("ontology-use-round-result-v3") : usePublicationSchema("ontology-use-round-result-v2"),
                            records),
                        OntologyPublicationSupport.standalonePayload(
                            outputModules,
                            COVERAGE_FILE,
                            COVERAGE_TYPE,
                            affectedTaskRefs.isEmpty() ? usePublicationSchema("ontology-use-coverage-v2")
                                : sourceSelectionPublication ? OntologyUsePublicationContract.sourceSelectionSchema("ontology-use-coverage-v3")
                                    : "ontology-use-coverage-v3",
                            coverage),
                        OntologyPublicationSupport.jsonlPayload(
                            outputModules,
                            SOURCE_MAP_FILE,
                            SOURCE_MAP_TYPE,
                            usePublicationSchema("ontology-use-source-map-v2"),
                            maps),
                        OntologyPublicationSupport.standalonePayload(
                            outputModules,
                            ADMISSION_FILE,
                            ADMISSION_TYPE,
                            usePublicationSchema("ontology-use-admission-v2"),
                            admission))
                    .stream()
                    .sorted(
                        Comparator.comparing(
                            org.sourceanalysis.app.artifact.CanonicalModulePayload::fileName))
                    .toList()));
    // The public value is restored only after the Store's independent parsing has returned.
    if (!sharedManifest) nativeManifest.setAll(manifest.toJson());
    return new OntologyPublication(catalog, coverage, sourceMaps, admission, installed.reference());
  }

  /**
   * Rows borrow only the caller method's newly authenticated, exclusively owned source-map values.
   * Encoding and installation are read-only; the public publication still makes defensive copies.
   */
  private static List<ObjectNode> scopedSourceMapRows(String schema, ObjectNode header,
      List<String> taskRefs, Map<String, ObjectNode> ownedSourceMaps) {
    List<ObjectNode> rows = new ArrayList<>();
    rows.add(header);
    for (String taskRef : taskRefs.stream().sorted().toList()) {
      ObjectNode row = JsonNodeFactory.instance.objectNode().put("schemaVersion", schema)
          .put("artifactType", SOURCE_MAP_TYPE).put("recordKind", "SOURCE_MAP").put("taskRef", taskRef);
      ObjectNode sourceMap = ownedSourceMaps.get(taskRef);
      if (sourceMap == null) {
        row.putNull("sourceMap");
        row.putNull("sourceMapSha256");
      } else {
        row.set("sourceMap", sourceMap);
        row.put("sourceMapSha256", OntologyPublicationSupport.canonicalValueSha256(sourceMap));
      }
      rows.add(row);
    }
    return rows;
  }

  /** Consumes only this method's parsed tree, never the immutable source manifest. */
  private CanonicalModulePayload encodeOwnedScopedCatalog(ObjectNode catalog, UseTaskManifest manifest) {
    if (OntologyUsePublicationContract.isSharedCatalogSchema(catalog.path("schemaVersion").asText()))
      return OntologyPublicationSupport.sharedUseCatalogPayload(outputModules, catalog, manifest);
    CanonicalModulePayload payload = OntologyPublicationSupport.standalonePayload(
        outputModules, CATALOG_FILE, CATALOG_TYPE, catalog.path("schemaVersion").asText(), catalog);
    ((ObjectNode) catalog.get("nativeManifestV1")).removeAll();
    return payload;
  }

  private static void putMixedStageProfile(ObjectNode target, List<String> stageKinds) {
    target.put("stageProfile", "MIXED_CATALOG");
    ArrayNode kinds = target.putArray("stageKinds");
    stageKinds.forEach(kinds::add);
  }

  /** Rebind same-run dependencies to authenticated outcomes, never to supplied proof carriers. */
  private static org.sourceanalysis.app.analysis.inventory.VerifiedSourceTextReader sourceReaderFor(
      org.sourceanalysis.app.analysis.inventory.VerifiedSourceTextSet sources, SelectedSourceBasis basis) {
    if (sources == null || basis.preparedSource() == null) return null;
    return reference -> {
      if (!basis.preparedSource().publication().equals(reference.publication())) throw invalid();
      return sources;
    };
  }

  private void validateMixedScopedOutcomes(
      UseTaskManifest manifest,
      OntologyEvidenceCorpus corpus,
      OntologyUseMaterials materials,
      OntologyUseRoundResultSet results,
      List<String> finalRefs,
      OntologyProfile profile,
      String receiptHash,
      String finalHash,
      Map<String, PreparedOntologyUseRequest> preparedByTask,
      Map<String, OntologyUsePrerequisites> prerequisitesByTask,
      List<OntologyRunInputs.PrerequisiteRun> prerequisiteRuns,
      Map<String, OntologyUsePrerequisites.Snapshot> localSnapshots,
      Map<String, OntologyUsePublishedOutcome> priorOutcomes,
      Map<String, ObjectNode> sourceMaps,
      boolean affectedVersion, String expectedReferenceProtocol,
      org.sourceanalysis.app.adapter.cli.VerifiedNativeRecordCorrectionTarget nativeTarget,
      org.sourceanalysis.app.adapter.cli.VerifiedSourceSelectionReading sourceSelection) {
    Map<String, OntologyUseJobOutcome> outcomes = new LinkedHashMap<>();
    for (OntologyUseJobOutcome outcome : results.outcomes()) {
      if (outcomes.putIfAbsent(outcome.taskRef(), outcome) != null) throw invalid();
    }
    Map<String, OntologyUsePrerequisites.Snapshot> usable = new LinkedHashMap<>(localSnapshots);
    Set<String> preparedRefs = new LinkedHashSet<>();
    OntologyRequestFactory factory = new OntologyRequestFactory(scopedProjectionRule, firstLayerValidationPolicy);
    // C and R are authenticated before any B, independently of lexical task ordering.
    for (boolean businessPass : List.of(false, true)) {
      for (OntologyUseJobOutcome outcome : results.outcomes()) {
        UseTaskManifest.Task task = manifest.task(outcome.taskRef());
        OntologyUseKind kind = task.kind();
        if ((kind == OntologyUseKind.BUSINESS_BINDING) != businessPass) continue;
        if (outcome.kind() != kind
            || (kind != OntologyUseKind.COMPUTATION
                && kind != OntologyUseKind.REFERENCE
                && kind != OntologyUseKind.BUSINESS_BINDING)) throw invalid();
        Set<String> dependencyRefs = new LinkedHashSet<>(task.dependencyTaskRefs());
        if (dependencyRefs.size() != task.dependencyTaskRefs().size()
            || !finalRefs.containsAll(dependencyRefs)
            || (kind == OntologyUseKind.COMPUTATION && !dependencyRefs.isEmpty())) throw invalid();
        List<OntologyUsePrerequisites.Snapshot> dependencySnapshots = new ArrayList<>();
        List<OntologyUsePublishedOutcome> referenceOutcomes = new ArrayList<>();
        boolean missing = false;
        for (String ref : task.dependencyTaskRefs()) {
          OntologyUseKind dependencyKind = manifest.task(ref).kind();
          if ((kind == OntologyUseKind.REFERENCE && dependencyKind != OntologyUseKind.LOCAL)
              || (kind == OntologyUseKind.BUSINESS_BINDING
                  && dependencyKind != OntologyUseKind.LOCAL
                  && dependencyKind != OntologyUseKind.REFERENCE
                  && dependencyKind != OntologyUseKind.COMPUTATION)) throw invalid();
          OntologyUsePrerequisites.Snapshot snapshot = usable.get(ref);
          if (snapshot == null) {
            missing = true;
            continue;
          }
          if (snapshot.kind() != dependencyKind) throw invalid();
          dependencySnapshots.add(snapshot);
          if (dependencyKind == OntologyUseKind.REFERENCE) {
            OntologyUseJobOutcome reference = outcomes.get(ref);
            OntologyUsePublishedOutcome prior = priorOutcomes.get(ref);
            if (reference != null && prior != null) throw invalid();
            if (reference != null) referenceOutcomes.add(OntologyUsePublishedOutcome.from(reference));
            else if (prior != null) referenceOutcomes.add(prior);
            else missing = true;
          }
        }
        OntologyUsePrerequisites verified = null;
        if (!missing) {
          try {
            verified =
                kind == OntologyUseKind.BUSINESS_BINDING && !readingDrivenRecords()
                    ? OntologyUsePrerequisites.withPublishedReferenceEndpointProofs(
                        dependencySnapshots, referenceOutcomes)
                    : OntologyUsePrerequisites.of(dependencySnapshots);
          } catch (IllegalArgumentException unusable) {
            missing = true;
          }
        }
        if (outcome.status() == OntologyUseJobOutcome.Status.BLOCKED_BY_DEPENDENCY) {
          List<String> reasons = scopedCatalogBlockedReasons(task, missing, manifest, materials);
          boolean runtimeForm =
              reasons.stream()
                  .anyMatch(
                      reason ->
                          sameCanonical(
                              outcome.toJson(),
                              OntologyUseJobOutcome.blocked(
                                      outcome.taskRef(), kind, "ontologyEntryPair", reason)
                                  .toJson()));
          if (!runtimeForm && affectedVersion && !missing)
            runtimeForm = matchesCapacityReceipt(outcome);
          if (!runtimeForm && !missing
              && kind == OntologyUseKind.BUSINESS_BINDING) {
            PreparedOntologyUseRequest prepared = preparedByTask.get(outcome.taskRef());
            OntologyUsePrerequisites supplied = prerequisitesByTask.get(outcome.taskRef());
            if (prepared == null || supplied == null) throw invalid();
            verifyEmptyBindingPreparation(factory, manifest, outcome, prepared, corpus, materials,
                verified, profile, receiptHash, finalHash, null, prerequisiteRuns);
            preparedRefs.add(outcome.taskRef());
            runtimeForm = true;
          }
          if (!runtimeForm) throw invalid();
        } else {
          if (missing) throw invalid();
          PreparedOntologyUseRequest prepared = preparedByTask.get(outcome.taskRef());
          OntologyUsePrerequisites supplied = prerequisitesByTask.get(outcome.taskRef());
          if (prepared == null || supplied == null) throw invalid();
          Set<String> suppliedRefs = new LinkedHashSet<>();
          for (OntologyUsePrerequisites.Snapshot snapshot : supplied.snapshots()) {
            if (snapshot == null
                || !suppliedRefs.add(snapshot.taskRef())
                || !dependencyRefs.contains(snapshot.taskRef())) throw invalid();
            OntologyUsePrerequisites.Snapshot actual = usable.get(snapshot.taskRef());
            if (actual == null
                || actual.kind() != snapshot.kind()
                || !actual.response().canonicalJson().equals(snapshot.response().canonicalJson())
                || !sameCanonical(actual.diagnostics(), snapshot.diagnostics())
                || !new LinkedHashSet<>(actual.validReferences())
                    .equals(new LinkedHashSet<>(snapshot.validReferences()))) throw invalid();
          }
          if (!suppliedRefs.equals(dependencyRefs)) throw invalid();
          if (affectedVersion && kind == OntologyUseKind.REFERENCE) {
            if (!prepared.packet().sourceMap().has("referencePriorCorroboration")) throw invalid();
            org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUseRequestAssembler.verifyReferenceAuthority(
                manifest, outcome.taskRef(), prepared.packet().sourceMap(), verified,
                expectedReferenceProtocol, prepared.packet().input());
          }
          preparedRefs.add(outcome.taskRef());
          if (kind == OntologyUseKind.COMPUTATION) {
            factory.requireScopedComputationResultBinding(
                manifest, outcome, prepared, profile, receiptHash, finalHash, null);
          } else {
            factory.requireScopedRelationResultBinding(
                manifest,
                outcome,
                prepared,
                corpus,
                materials,
                verified,
                profile,
                receiptHash,
                finalHash,
                null,
                kind == OntologyUseKind.REFERENCE
                    ? (affectedVersion ? expectedReferenceProtocol
                        : org.sourceanalysis.app.analysis.interpretation.ontology.ReferenceReadingCapability
                            .forOrdinaryReading(firstLayerValidationPolicy).referenceProtocol())
                    : businessBindingProtocol(),
                prerequisiteRuns, nativeTarget,
                kind == OntologyUseKind.REFERENCE && sourceSelection != null
                    && outcome.taskRef().equals(sourceSelection.taskRef()) ? sourceSelection : null);
          }
          if (kind != OntologyUseKind.BUSINESS_BINDING && outcome.snapshot().isPresent()) {
            OntologyUsePrerequisites.Snapshot snapshot = outcome.snapshot().get();
            if (!outcome.taskRef().equals(snapshot.taskRef()) || kind != snapshot.kind())
              throw invalid();
            try {
              OntologyUsePrerequisites.of(List.of(snapshot));
              usable.put(outcome.taskRef(), snapshot);
            } catch (IllegalArgumentException unusable) {
              // A validly bound but unusable response blocks only its dependents.
            }
          }
        }
        OntologyUsePublishedOutcome compact = OntologyUsePublishedOutcome.from(outcome);
        if (kind == OntologyUseKind.BUSINESS_BINDING
            && compact.response().isPresent()
            && (!businessBindingProtocol()
                    .equals(compact.response().get().schemaVersion())
                || !businessBindingProtocol()
                    .equals(compact.outputSchema().path("$id").asText()))) throw invalid();
        ObjectNode sourceMap = compact.sourceMap();
        if ((outcome.status() == OntologyUseJobOutcome.Status.BLOCKED_BY_DEPENDENCY)
                != (sourceMap == null)
            || (sourceMap != null
                && !manifest.sourceKey().equals(sourceMap.path("sourceKey").asText())))
          throw invalid();
        if (sourceMap != null) sourceMaps.put(outcome.taskRef(), sourceMap);
      }
    }
    if (!preparedByTask.keySet().equals(preparedRefs)
        || !prerequisitesByTask.keySet().equals(preparedRefs)) throw invalid();
  }

  private static boolean matchesCapacityReceipt(OntologyUseJobOutcome outcome) {
    JsonNode diagnostics = outcome.validation().path("diagnostics");
    if (!diagnostics.isArray() || diagnostics.size() != 1
        || !(diagnostics.get(0).get("preparation") instanceof ObjectNode receipt)) return false;
    try {
      return sameCanonical(outcome.toJson(), OntologyUseJobOutcome.blockedCapacity(
          outcome.taskRef(), outcome.kind(), "ontologyEntryPair", receipt).toJson());
    } catch (IllegalArgumentException invalid) {
      return false;
    }
  }

  private static void verifyEmptyBindingPreparation(
      OntologyRequestFactory factory, UseTaskManifest manifest, OntologyUseJobOutcome outcome,
      PreparedOntologyUseRequest supplied, OntologyEvidenceCorpus corpus, OntologyUseMaterials materials,
      OntologyUsePrerequisites verified, OntologyProfile profile, String receiptHash, String finalHash,
      OntologyUseKind readingKind, List<OntologyRunInputs.PrerequisiteRun> prerequisiteRuns) {
    if (verified == null) throw invalid();
    PreparedOntologyUseRequest expected = factory.prepareScopedRelationUse(
        manifest, outcome.taskRef(), corpus, materials, verified, profile, supplied.executionIdentity(),
        receiptHash, finalHash, readingKind, "urn:sourceanalysis:ontology-business-binding-response-v2",
        prerequisiteRuns);
    if (!expected.fingerprint().equals(supplied.fingerprint())
        || !expected.packet().input().equals(supplied.packet().input())
        || !expected.packet().sourceMap().equals(supplied.packet().sourceMap())
        || !expected.measurements().equals(supplied.measurements())
        || !sameCanonical(outcome.toJson(), OntologyUseJobOutcome.blockedNoValidatedBindings(expected).toJson()))
      throw invalid();
  }

  private static List<String> scopedCatalogBlockedReasons(
      UseTaskManifest.Task task,
      boolean missing,
      UseTaskManifest manifest,
      OntologyUseMaterials materials) {
    if (missing) return List.of("MISSING_REQUIRED_SOURCE");
    if (OntologyUseRequestAssembler.isAuthenticSingleSidedGeneralLinkResidual(
        manifest, task, materials)) {
      return List.of(
          "MISSING_REQUIRED_SOURCE",
          "ONTOLOGY_USE_REQUEST_CAPACITY_EXCEEDED",
          "UNRESOLVED_USE_PAIR");
    }
    ObjectNode recipe = task.recipeMetadata();
    JsonNode candidates = recipe.get("candidates");
    if (task.kind() == OntologyUseKind.REFERENCE
        && "SOURCE_SELECTION".equals(recipe.path("kindVariant").asText())
        && candidates != null
        && candidates.isArray()
        && candidates.isEmpty()) {
      if (hasUnresolvedSourceOwnerProof(manifest, task)) {
        return List.of(
            "MISSING_REQUIRED_SOURCE",
            "ONTOLOGY_USE_REQUEST_CAPACITY_EXCEEDED",
            "NO_LITERAL_CANDIDATE",
            "UNRESOLVED_SOURCE_OWNER");
      }
      return List.of(
          "MISSING_REQUIRED_SOURCE",
          "ONTOLOGY_USE_REQUEST_CAPACITY_EXCEEDED",
          "NO_LITERAL_CANDIDATE");
    }
    if (hasUnresolvedSourceOwnerProof(manifest, task)) {
      return List.of(
          "MISSING_REQUIRED_SOURCE",
          "ONTOLOGY_USE_REQUEST_CAPACITY_EXCEEDED",
          "UNRESOLVED_SOURCE_OWNER");
    }
    return List.of("MISSING_REQUIRED_SOURCE", "ONTOLOGY_USE_REQUEST_CAPACITY_EXCEEDED");
  }

  private static boolean hasUnresolvedSourceOwnerProof(UseTaskManifest manifest, UseTaskManifest.Task task) {
    if (OntologyUseRequestAssembler.isAuthenticAmbiguousSourceOwnerReference(manifest, task)) return true;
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

  /**
   * Publishes a separately addressed reviewed use catalog. The default overload remains the exact
   * P09 candidate path; this overload validates the supplied closed review against the actual first
   * checkpoint and compact R/C/B outcomes before persisting its derived overlay.
   */
  public OntologyPublication publishUses(
      OntologyUseCatalogInput input, ObjectNode fullReviewAdmission) {
    Objects.requireNonNull(input, "ontology use catalog input");
    OntologyUsePublicationContext context = input.context();
    if (!outputControls.equals(context.controls())
        || !context.firstRoundCheckpoint().equals(input.firstRound().checkpoint())
        || !context.evidencePublication().equals(input.firstRound().evidencePublication())
        || !context.sourceBasis().equals(input.firstRound().sourceBasis())
        || !(input.manifest() == input.firstRound().manifest()
            || sameCanonical(input.manifest().toJson(), input.firstRound().manifest().toJson()))) {
      throw invalid();
    }
    List<UseTaskManifest.Task> closure =
        input
            .manifest()
            .expandSelection(
                input.selection().oldSingleTaskRefs(), input.selection().oldPairTaskRefs());
    List<String> expectedPairs =
        closure.stream()
            .filter(task -> task.kind() != OntologyUseKind.LOCAL)
            .map(UseTaskManifest.Task::taskRef)
            .sorted()
            .toList();
    if (!input
            .firstRound()
            .selection()
            .oldSingleTaskRefs()
            .equals(input.selection().oldSingleTaskRefs())
        || !expectedPairs.equals(input.selection().selectedUseTaskRefs())
        || !outcomeRefs(input.pairResults()).equals(new LinkedHashSet<>(expectedPairs))) {
      throw invalid();
    }
    Map<String, ObjectNode> sourceMaps = checkedUseSourceMaps(input);
    for (OntologyUseJobOutcome outcome : input.pairResults().outcomes()) {
      UseTaskManifest.Task task = input.manifest().task(outcome.taskRef());
      if (task.kind() == OntologyUseKind.LOCAL || task.kind() != outcome.kind()) throw invalid();
    }
    String manifestHash = OntologyCheckpointPublisher.manifestHash(input.manifest());
    ObjectNode catalog = useCatalog(input, sourceMaps, manifestHash);
    ObjectNode coverage =
        OntologyCheckpointPublisher.useCoverage(
            context.evidencePublication(),
            context.sourceBasis(),
            context.controls(),
            input.manifest(),
            input.pairResults(),
            input.selection(),
            context.firstRoundCheckpoint());
    ObjectNode coverageCounts = (ObjectNode) coverage.get("counts");
    long plannedPairs =
        input.manifest().tasks().stream()
            .filter(task -> task.kind() != OntologyUseKind.LOCAL)
            .count();
    coverageCounts.put("plannedInManifest", plannedPairs);
    List<String> allNonLocal =
        input.manifest().tasks().stream()
            .filter(task -> task.kind() != OntologyUseKind.LOCAL)
            .map(UseTaskManifest.Task::taskRef)
            .sorted()
            .toList();
    coverage.put(
        "requiredScopeComplete",
        allNonLocal.equals(input.selection().selectedUseTaskRefs())
            && input.pairResults().executionComplete()
            && allContractComplete(input.pairResults()));
    // Step07 is always a candidate publication. P09 never turns structural validity into admission.
    String catalogHash =
        OntologyPublicationSupport.sha256Hex(
            OntologyPublicationSupport.json().encodeCanonical(catalog).copyToByteArray());
    String scopeHash = scopeHash(manifestHash, input.selection(), context.firstRoundCheckpoint());
    ObjectNode admission = useAdmission(catalogHash, scopeHash, input.pairResults());
    if (fullReviewAdmission != null) {
      List<OntologyUsePublishedOutcome> compactOutcomes =
          input.pairResults().outcomes().stream().map(OntologyUsePublishedOutcome::from).toList();
      OntologyUseCatalogView view =
          new OntologyCatalogConsolidator()
              .consolidateUses(
                  input.firstRound(),
                  input.manifest(),
                  compactOutcomes,
                  catalog,
                  fullReviewAdmission);
      admission = reviewedAdmission(fullReviewAdmission, view);
    }

    ModuleReceipt firstReceipt = input.firstRound().verifiedCheckpointReceipt();
    if (firstReceipt == null) {
      ReopenedModulePublication reopenedFirst = inputModules.reopen(context.firstRoundCheckpoint());
      if (!context.firstRoundCheckpoint().equals(reopenedFirst.reference())) throw invalid();
      firstReceipt = reopenedFirst.receipt();
    }
    AnalysisStepReceipt evidenceReceipt = input.firstRound().verifiedEvidenceReceipt();
    if (evidenceReceipt == null) {
      ReopenedAnalysisStepPublication reopenedEvidence =
          inputSteps.reopen(context.evidencePublication());
      if (!context.evidencePublication().equals(reopenedEvidence.reference())) throw invalid();
      evidenceReceipt = reopenedEvidence.receipt();
    }
    if (!matchesCheckpointReceipt(
            context.firstRoundCheckpoint(), input.firstRound().controls(), firstReceipt)
        || !matchesEvidenceReceipt(context.evidencePublication(), evidenceReceipt)) {
      throw invalid();
    }
    Map<String, ArtifactReference> upstream = new LinkedHashMap<>();
    firstReceipt.payloadArtifacts().forEach(value -> add(upstream, value));
    evidenceReceipt.semanticArtifacts().forEach(value -> add(upstream, value));
    boolean complete =
        input.pairResults().executionComplete() && allContractComplete(input.pairResults());
    InstalledModulePublication installed =
        outputModules.install(
            new ModuleInstallRequest(
                new AnalysisStepModuleAddress(
                    context.outputRunId(),
                    AnalysisStepKey.REPOSITORY_KNOWLEDGE,
                    6,
                    "ontology-catalog-publisher"),
                "v2",
                upstream.values().stream()
                    .sorted(
                        Comparator.comparing((ArtifactReference ref) -> ref.artifactId().value())
                            .thenComparing(ref -> ref.sha256().value()))
                    .toList(),
                outputControls,
                complete
                    ? ModuleCompletionStatus.SUCCEEDED
                    : ModuleCompletionStatus.SUCCEEDED_WITH_GAPS,
                complete ? List.of() : List.of("ONTOLOGY_USE_EXECUTION_OR_CONTRACT_INCOMPLETE"),
                List.of(
                        OntologyPublicationSupport.standalonePayload(
                            outputModules,
                            CATALOG_FILE,
                            CATALOG_TYPE,
                            "ontology-use-catalog-v1",
                            catalog),
                        OntologyPublicationSupport.jsonlPayload(
                            outputModules,
                            PAIR_RESULTS_FILE,
                            PAIR_RESULTS_TYPE,
                            OntologyPublicationSupport.USE_RESULTS_SCHEMA,
                            usePairRecords(
                                input.manifest(), input.pairResults(), input.selection())),
                        OntologyPublicationSupport.standalonePayload(
                            outputModules,
                            COVERAGE_FILE,
                            COVERAGE_TYPE,
                            OntologyPublicationSupport.USE_COVERAGE_SCHEMA,
                            coverage),
                        OntologyPublicationSupport.jsonlPayload(
                            outputModules,
                            SOURCE_MAP_FILE,
                            SOURCE_MAP_TYPE,
                            "ontology-use-source-map-v1",
                            useSourceMapRecords(
                                input.manifest(),
                                context.firstRoundCheckpoint(),
                                input.pairResults(),
                                sourceMaps)),
                        OntologyPublicationSupport.standalonePayload(
                            outputModules,
                            ADMISSION_FILE,
                            ADMISSION_TYPE,
                            "ontology-use-admission-v1",
                            admission))
                    .stream()
                    .sorted(
                        Comparator.comparing(
                            org.sourceanalysis.app.artifact.CanonicalModulePayload::fileName))
                    .toList()));
    return new OntologyPublication(catalog, coverage, sourceMaps, admission, installed.reference());
  }

  /** Publishes a scoped refinement only after independently reopening its v4 base. */
  public OntologyPublication publishScopedRefined(
      AnalysisRunId outputRunId,
      ArtifactControls controls,
      OntologyRefinementInput input,
      OntologyRefinementInput.EffectiveCatalog effectiveCatalog) {
    return publishScopedRefinedInternal(outputRunId, controls, input, effectiveCatalog, null, null, null);
  }

  /** Publishes scoped refinement with the status of its executed readings signed in coverage. */
  public OntologyPublication publishScopedRefined(
      AnalysisRunId outputRunId,
      ArtifactControls controls,
      OntologyRefinementInput input,
      OntologyRefinementInput.EffectiveCatalog effectiveCatalog,
      boolean refinementExecutionComplete,
      boolean refinementContractComplete) {
    return publishScopedRefinedInternal(
        outputRunId,
        controls,
        input,
        effectiveCatalog,
        refinementExecutionComplete,
        refinementContractComplete, null);
  }

  /** Publishes the configured verifier's recomputed native adoption as a distinct v9 product. */
  public OntologyPublication publishNativeRelationAdoption(
      AnalysisRunId runId, ArtifactControls controls, ObjectNode adoption,
      org.sourceanalysis.app.adapter.cli.ConfiguredNativeAdoptionVerifier verifier) {
    if (runId == null || controls == null || !outputControls.equals(controls) || verifier == null) throw invalid();
    var verified = verifier.verify(adoption);
    ObjectNode catalog = verified.wrapper();
    String catalogHash = hash(catalog);
    ObjectNode coverage = com.fasterxml.jackson.databind.node.JsonNodeFactory.instance.objectNode();
    coverage.put("schemaVersion", "ontology-native-relation-adoption-coverage-v1");
    coverage.put("catalogSha256", catalogHash);
    ObjectNode admission = com.fasterxml.jackson.databind.node.JsonNodeFactory.instance.objectNode();
    admission.put("schemaVersion", "ontology-native-relation-adoption-admission-v1");
    admission.put("catalogSha256", catalogHash);
    admission.put("coverageSha256", hash(coverage));
    List<ObjectNode> log = List.of(nativeAdoptionHeader("ontology-native-relation-adoption-log-v1", REFINEMENT_TYPE));
    List<ObjectNode> maps = List.of(nativeAdoptionHeader("ontology-native-relation-adoption-source-map-v1", SOURCE_MAP_TYPE));
    var installed = outputModules.install(new ModuleInstallRequest(
        new AnalysisStepModuleAddress(runId, AnalysisStepKey.REPOSITORY_KNOWLEDGE, 6, "ontology-catalog-publisher"),
        "v9", verified.upstream(), controls, ModuleCompletionStatus.SUCCEEDED_WITH_GAPS,
        List.of("ONTOLOGY_REFINEMENT_FORMAL_ADMISSION_WITHHELD"),
        List.of(
            OntologyPublicationSupport.standalonePayload(outputModules, CATALOG_FILE, CATALOG_TYPE,
                "ontology-native-relation-adoption-catalog-v1", catalog),
            OntologyPublicationSupport.standalonePayload(outputModules, COVERAGE_FILE, COVERAGE_TYPE,
                "ontology-native-relation-adoption-coverage-v1", coverage),
            OntologyPublicationSupport.standalonePayload(outputModules, ADMISSION_FILE, ADMISSION_TYPE,
                "ontology-native-relation-adoption-admission-v1", admission),
            OntologyPublicationSupport.jsonlPayload(outputModules, REFINEMENT_FILE, REFINEMENT_TYPE,
                "ontology-native-relation-adoption-log-v1", log),
            OntologyPublicationSupport.jsonlPayload(outputModules, SOURCE_MAP_FILE, SOURCE_MAP_TYPE,
                "ontology-native-relation-adoption-source-map-v1", maps)).stream()
            .sorted(java.util.Comparator.comparing(org.sourceanalysis.app.artifact.CanonicalModulePayload::fileName)).toList()));
    return new OntologyPublication(catalog, coverage, Map.of(), admission, installed.reference());
  }

  private static ObjectNode nativeAdoptionHeader(String schema, String type) {
    return com.fasterxml.jackson.databind.node.JsonNodeFactory.instance.objectNode()
        .put("schemaVersion", schema).put("artifactType", type).put("recordKind", "HEADER");
  }

  /** Installs only a run-bound, independently recomputed protected-by-target wrapper. */
  public OntologyPublication publishProtectedByTarget(
      AnalysisRunId runId, ArtifactControls controls, ObjectNode receipt,
      org.sourceanalysis.app.adapter.cli.ConfiguredByTargetCorrectionVerifier verifier) {
    if (runId == null || controls == null || !outputControls.equals(controls)
        || receipt == null || verifier == null || !runId.value().equals(receipt.path("patchRunId").asText())) throw invalid();
    var verified = verifier.verify(receipt);
    ObjectNode catalog = verified.wrapper();
    if (!fieldNames(catalog).equals(Set.of("schemaVersion", "effectiveCatalog", "derivedView", "protectedByTargetCorrection"))) throw invalid();
    if (!"ontology-protected-by-target-catalog-v1".equals(catalog.path("schemaVersion").asText())
        || !sameCanonical(receipt, catalog.path("protectedByTargetCorrection"))) throw invalid();
    String catalogHash = hash(catalog);
    ObjectNode coverage = com.fasterxml.jackson.databind.node.JsonNodeFactory.instance.objectNode();
    coverage.put("schemaVersion", "ontology-protected-by-target-coverage-v1");
    coverage.put("catalogSha256", catalogHash);
    ObjectNode admission = com.fasterxml.jackson.databind.node.JsonNodeFactory.instance.objectNode();
    admission.put("schemaVersion", "ontology-protected-by-target-admission-v1");
    admission.put("catalogSha256", catalogHash);
    admission.put("coverageSha256", hash(coverage));
    List<ObjectNode> log = List.of(nativeAdoptionHeader("ontology-protected-by-target-log-v1", REFINEMENT_TYPE));
    List<ObjectNode> maps = List.of(nativeAdoptionHeader("ontology-protected-by-target-source-map-v1", SOURCE_MAP_TYPE));
    var installed = outputModules.install(new ModuleInstallRequest(
        new AnalysisStepModuleAddress(runId, AnalysisStepKey.REPOSITORY_KNOWLEDGE, 6, "ontology-catalog-publisher"),
        "v10", verified.upstream(), controls, ModuleCompletionStatus.SUCCEEDED_WITH_GAPS,
        List.of("ONTOLOGY_REFINEMENT_FORMAL_ADMISSION_WITHHELD"),
        List.of(
            OntologyPublicationSupport.standalonePayload(outputModules, CATALOG_FILE, CATALOG_TYPE,
                "ontology-protected-by-target-catalog-v1", catalog),
            OntologyPublicationSupport.standalonePayload(outputModules, COVERAGE_FILE, COVERAGE_TYPE,
                "ontology-protected-by-target-coverage-v1", coverage),
            OntologyPublicationSupport.standalonePayload(outputModules, ADMISSION_FILE, ADMISSION_TYPE,
                "ontology-protected-by-target-admission-v1", admission),
            OntologyPublicationSupport.jsonlPayload(outputModules, REFINEMENT_FILE, REFINEMENT_TYPE,
                "ontology-protected-by-target-log-v1", log),
            OntologyPublicationSupport.jsonlPayload(outputModules, SOURCE_MAP_FILE, SOURCE_MAP_TYPE,
                "ontology-protected-by-target-source-map-v1", maps)).stream()
            .sorted(java.util.Comparator.comparing(org.sourceanalysis.app.artifact.CanonicalModulePayload::fileName)).toList()));
    return new OntologyPublication(catalog, coverage, Map.of(), admission, installed.reference());
  }

  /** Publishes the native-parent review product only from a source/journal-issued authority. */
  public OntologyPublication publishSavedReferenceCore(AnalysisRunId runId, ArtifactControls controls,
      OntologyReviewedComposition.VerifiedSavedReferenceCore verified, ArtifactReference privateInput) {
    if (runId == null || controls == null || !outputControls.equals(controls) || verified == null || privateInput == null
        || !OntologyNativeReadingHandoff.publicationPolicies(new CanonicalJsonCodec(), true).reference()
            .equals(controls.artifactPolicyRegistryRef())) throw invalid();
    return installNativeReviewDocuments(runId, controls,
        OntologyReviewedComposition.documentsSavedReferenceCore(runId, verified, privateInput),
        OntologyNativeReadingHandoff.ISSUE_GUIDED_PRODUCER, verified.upstream(privateInput));
  }

  /** Publishes native reviews under their unchanged frozen contract. */
  public OntologyPublication publishNativeFirstReadingReviews(AnalysisRunId runId, ArtifactControls controls,
      OntologyReviewedComposition.VerifiedNativeReviews verified, ArtifactReference privateInput) {
    if (runId == null || controls == null || !outputControls.equals(controls) || verified == null || privateInput == null
        || !OntologyNativeReadingHandoff.publicationPolicies(new CanonicalJsonCodec(), verified.issueGuided()).reference()
            .equals(controls.artifactPolicyRegistryRef())) throw invalid();
    return installNativeReviewDocuments(runId, controls,
        OntologyReviewedComposition.documentsNativeFirstReadingReviews(runId, verified, privateInput),
        verified.producerVersion(), verified.upstream(privateInput));
  }

  /** Only an issued continuation can combine native results with retained finite acceptance. */
  public OntologyPublication publishNativeContinuation(AnalysisRunId runId, ArtifactControls controls,
      OntologyReviewedComposition.VerifiedNativeContinuation verified, ArtifactReference privateInput) {
    if (runId == null || controls == null || !outputControls.equals(controls) || verified == null || privateInput == null
        || !OntologyNativeReadingHandoff.publicationPolicies(new CanonicalJsonCodec(), true).reference()
            .equals(controls.artifactPolicyRegistryRef())) throw invalid();
    Map<String, JsonNode> documents = OntologyReviewedComposition.documentsNativeContinuation(runId, verified, privateInput);
    ObjectNode catalog = object(documents.get(CATALOG_FILE), CATALOG_FILE);
    if (!OntologyReviewedComposition.isNativeContinuationPublication(catalog.path("recipeVersion").asText(),
        catalog.at("/derivedView/schemaVersion").asText())) throw invalid();
    return installNativeReviewDocuments(runId, controls, documents,
        OntologyNativeReadingHandoff.ISSUE_GUIDED_PRODUCER, verified.upstream(privateInput));
  }

  /** Publishes a cumulative view only from its authenticated two-source authority. */
  public OntologyPublication publishCumulativeNative(AnalysisRunId runId, ArtifactControls controls,
      OntologyReviewedComposition.VerifiedCumulativeNative verified, ArtifactReference privateInput) {
    if (runId == null || controls == null || !outputControls.equals(controls) || verified == null || privateInput == null
        || !OntologyNativeReadingHandoff.publicationPolicies(new CanonicalJsonCodec(), true).reference()
            .equals(controls.artifactPolicyRegistryRef())) throw invalid();
    Map<String, JsonNode> documents = OntologyReviewedComposition.documentsCumulativeNative(runId, verified, privateInput);
    ObjectNode catalog = object(documents.get(CATALOG_FILE), CATALOG_FILE);
    if (!OntologyReviewedComposition.CUMULATIVE_NATIVE_RECIPE.equals(catalog.path("recipeVersion").asText())
        || !OntologyReviewedComposition.CUMULATIVE_NATIVE_VIEW.equals(catalog.at("/derivedView/schemaVersion").asText())
        || !OntologyNativeReadingHandoff.ISSUE_GUIDED_PRODUCER.equals(verified.producerVersion())) throw invalid();
    return installNativeReviewDocuments(runId, controls, documents, verified.producerVersion(), verified.upstream(privateInput));
  }

  private OntologyPublication installNativeReviewDocuments(AnalysisRunId runId, ArtifactControls controls,
      Map<String, JsonNode> documents, String producer, List<ArtifactReference> upstream) {
    if (!documents.keySet().equals(Set.of(CATALOG_FILE, COVERAGE_FILE, ADMISSION_FILE, REFINEMENT_FILE, SOURCE_MAP_FILE))) throw invalid();
    List<org.sourceanalysis.app.artifact.CanonicalModulePayload> payloads = new ArrayList<>();
    for (String file : List.of(CATALOG_FILE, COVERAGE_FILE, ADMISSION_FILE, REFINEMENT_FILE, SOURCE_MAP_FILE)) {
      String type = switch (file) {
        case CATALOG_FILE -> CATALOG_TYPE;
        case COVERAGE_FILE -> COVERAGE_TYPE;
        case ADMISSION_FILE -> ADMISSION_TYPE;
        case REFINEMENT_FILE -> REFINEMENT_TYPE;
        case SOURCE_MAP_FILE -> SOURCE_MAP_TYPE;
        default -> throw invalid();
      };
      JsonNode document = documents.get(file); boolean rows = file.endsWith(".jsonl");
      String schema = requiredText(object(rows ? document.get(0) : document, file), "schemaVersion");
      requireBusinessViewExposure(type, schema, rows
          ? org.sourceanalysis.app.artifact.PublicContentExposure.METADATA_ONLY
          : org.sourceanalysis.app.artifact.PublicContentExposure.PATH_FREE_COMPLETE_UTF8);
      if (rows) {
        List<ObjectNode> values = new ArrayList<>(); document.forEach(value -> values.add(object(value, file)));
        payloads.add(OntologyPublicationSupport.jsonlPayload(outputModules, file, type, schema, values));
      } else payloads.add(OntologyPublicationSupport.standalonePayload(outputModules, file, type, schema, object(document, file)));
    }
    var installed = outputModules.install(new org.sourceanalysis.app.artifact.ModuleInstallRequest(
        new AnalysisStepModuleAddress(runId, AnalysisStepKey.REPOSITORY_KNOWLEDGE, 6, "ontology-catalog-publisher"),
        producer, upstream, controls,
        ModuleCompletionStatus.SUCCEEDED_WITH_GAPS, List.of("ONTOLOGY_REFINEMENT_FORMAL_ADMISSION_WITHHELD"),
        payloads.stream().sorted(Comparator.comparing(org.sourceanalysis.app.artifact.CanonicalModulePayload::fileName)).toList()));
    return new OntologyPublication(object(documents.get(CATALOG_FILE), CATALOG_FILE),
        object(documents.get(COVERAGE_FILE), COVERAGE_FILE), Map.of(),
        object(documents.get(ADMISSION_FILE), ADMISSION_FILE), installed.reference());
  }

  /** Publishes only the source-authenticated finite composition projection; starts no model task. */
  public OntologyPublication publishScopedRelations(AnalysisRunId runId, ArtifactControls controls,
      OntologyReviewedComposition.VerifiedScopedRelations verified, ArtifactReference privateInput) {
    if (runId == null || controls == null || !outputControls.equals(controls)
        || verified == null || privateInput == null) throw invalid();
    if (verified.usesSemanticCitationLifecyclePublication()
        && !OntologyCitationLifecycleContract.policies(new CanonicalJsonCodec()).reference()
            .equals(controls.artifactPolicyRegistryRef())) throw invalid();
    Map<String, JsonNode> documents = OntologyReviewedComposition.documentsScopedRelations(runId, verified, privateInput);
    List<org.sourceanalysis.app.artifact.CanonicalModulePayload> payloads = new ArrayList<>();
    for (String file : List.of(CATALOG_FILE, COVERAGE_FILE, ADMISSION_FILE, REFINEMENT_FILE, SOURCE_MAP_FILE)) {
      String type = switch (file) {
        case CATALOG_FILE -> CATALOG_TYPE;
        case COVERAGE_FILE -> COVERAGE_TYPE;
        case ADMISSION_FILE -> ADMISSION_TYPE;
        case REFINEMENT_FILE -> REFINEMENT_TYPE;
        case SOURCE_MAP_FILE -> SOURCE_MAP_TYPE;
        default -> throw invalid();
      };
      JsonNode document = documents.get(file); boolean rows = file.endsWith(".jsonl");
      String schema = requiredText(object(rows ? document.get(0) : document, file), "schemaVersion");
      requireBusinessViewExposure(type, schema, rows
          ? org.sourceanalysis.app.artifact.PublicContentExposure.METADATA_ONLY
          : org.sourceanalysis.app.artifact.PublicContentExposure.PATH_FREE_COMPLETE_UTF8);
      if (rows) {
        List<ObjectNode> values = new ArrayList<>(); document.forEach(v -> values.add(object(v, file)));
        payloads.add(OntologyPublicationSupport.jsonlPayload(outputModules, file, type, schema, values));
      } else {
        ObjectNode body = object(document, file);
        requireCurrentPublicSafety(body, "/" + file);
        payloads.add(OntologyPublicationSupport.standalonePayload(outputModules, file, type, schema, body));
      }
    }
    var installed = outputModules.install(new org.sourceanalysis.app.artifact.ModuleInstallRequest(
        new AnalysisStepModuleAddress(runId, AnalysisStepKey.REPOSITORY_KNOWLEDGE, 6, "ontology-catalog-publisher"),
        verified.producerVersion(), verified.upstream(privateInput), controls,
        ModuleCompletionStatus.SUCCEEDED_WITH_GAPS, List.of("ONTOLOGY_REFINEMENT_FORMAL_ADMISSION_WITHHELD"),
        payloads.stream().sorted(Comparator.comparing(org.sourceanalysis.app.artifact.CanonicalModulePayload::fileName)).toList()));
    return new OntologyPublication(object(documents.get(CATALOG_FILE), CATALOG_FILE),
        object(documents.get(COVERAGE_FILE), COVERAGE_FILE), Map.of(),
        object(documents.get(ADMISSION_FILE), ADMISSION_FILE), installed.reference());
  }

  /** Publishes only the source-authenticated finite composition projection; starts no model task. */
  public OntologyPublication publishReviewedCompositions(AnalysisRunId runId, ArtifactControls controls,
      OntologyReviewedComposition.Verified verified, ArtifactReference privateInput) {
    if (runId == null || controls == null || !outputControls.equals(controls)
        || verified == null || privateInput == null) throw invalid();
    Map<String, JsonNode> documents = OntologyReviewedComposition.documents(runId, verified, privateInput);
    List<org.sourceanalysis.app.artifact.CanonicalModulePayload> payloads = new ArrayList<>();
    for (String file : List.of(CATALOG_FILE, COVERAGE_FILE, ADMISSION_FILE, REFINEMENT_FILE, SOURCE_MAP_FILE)) {
      String type = switch (file) {
        case CATALOG_FILE -> CATALOG_TYPE;
        case COVERAGE_FILE -> COVERAGE_TYPE;
        case ADMISSION_FILE -> ADMISSION_TYPE;
        case REFINEMENT_FILE -> REFINEMENT_TYPE;
        case SOURCE_MAP_FILE -> SOURCE_MAP_TYPE;
        default -> throw invalid();
      };
      JsonNode document = documents.get(file); boolean rows = file.endsWith(".jsonl");
      String schema = requiredText(object(rows ? document.get(0) : document, file), "schemaVersion");
      requireBusinessViewExposure(type, schema, rows
          ? org.sourceanalysis.app.artifact.PublicContentExposure.METADATA_ONLY
          : org.sourceanalysis.app.artifact.PublicContentExposure.PATH_FREE_COMPLETE_UTF8);
      if (rows) {
        List<ObjectNode> values = new ArrayList<>(); document.forEach(v -> values.add(object(v, file)));
        payloads.add(OntologyPublicationSupport.jsonlPayload(outputModules, file, type, schema, values));
      } else {
        ObjectNode body = object(document, file);
        requireCurrentPublicSafety(body, "/" + file);
        payloads.add(OntologyPublicationSupport.standalonePayload(outputModules, file, type, schema, body));
      }
    }
    var installed = outputModules.install(new org.sourceanalysis.app.artifact.ModuleInstallRequest(
        new AnalysisStepModuleAddress(runId, AnalysisStepKey.REPOSITORY_KNOWLEDGE, 6, "ontology-catalog-publisher"),
        OntologyReviewedComposition.PRODUCER_VERSION, verified.upstream(privateInput), controls,
        ModuleCompletionStatus.SUCCEEDED_WITH_GAPS, List.of("ONTOLOGY_REFINEMENT_FORMAL_ADMISSION_WITHHELD"),
        payloads.stream().sorted(Comparator.comparing(org.sourceanalysis.app.artifact.CanonicalModulePayload::fileName)).toList()));
    return new OntologyPublication(object(documents.get(CATALOG_FILE), CATALOG_FILE),
        object(documents.get(COVERAGE_FILE), COVERAGE_FILE), Map.of(),
        object(documents.get(ADMISSION_FILE), ADMISSION_FILE), installed.reference());
  }

  /** Publishes only the configured verifier's current-record result and exact program bindings. */
  public OntologyPublication publishCurrentRecordCorrection(
      AnalysisRunId runId,
      ArtifactControls controls,
      ObjectNode receipt,
      org.sourceanalysis.app.adapter.cli.ConfiguredByTargetCorrectionVerifier verifier) {
    if (runId == null
        || controls == null
        || !outputControls.equals(controls)
        || receipt == null
        || verifier == null) throw invalid();
    ObjectNode correction = receipt.deepCopy();
    if (!runId.value().equals(requiredText(correction, "publicationRunId"))) throw invalid();
    var verified = verifier.verify(correction.deepCopy());
    if (verified == null) throw invalid();
    ObjectNode wrapper = verified.wrapper();
    Map<String, JsonNode> documents = currentRecordCorrectionDocuments(runId, wrapper, correction);
    if (verified.originalOutput().catalogCheckpoint() == null
        || !sameCanonical(
            requiredObject(wrapper, "historicalOutput"),
            OntologyPublicationSupport.metadataNode(verified.originalOutput()))
        || !sameCanonical(
            requiredObject(wrapper, "sourceBasis"),
            OntologyPublicationSupport.metadataNode(verified.originalOutput().sourceBasis())))
      throw invalid();
    List<org.sourceanalysis.app.artifact.CanonicalModulePayload> payloads = new ArrayList<>();
    for (String file :
        List.of(CATALOG_FILE, COVERAGE_FILE, ADMISSION_FILE, REFINEMENT_FILE, SOURCE_MAP_FILE)) {
      String type =
          switch (file) {
            case CATALOG_FILE -> CATALOG_TYPE;
            case COVERAGE_FILE -> COVERAGE_TYPE;
            case ADMISSION_FILE -> ADMISSION_TYPE;
            case REFINEMENT_FILE -> REFINEMENT_TYPE;
            case SOURCE_MAP_FILE -> SOURCE_MAP_TYPE;
            default -> throw invalid();
          };
      JsonNode document = documents.get(file);
      boolean rows = file.endsWith(".jsonl");
      ObjectNode header = object(rows ? document.get(0) : document, file);
      String schema = requiredText(header, "schemaVersion");
      requireBusinessViewExposure(
          type,
          schema,
          rows
              ? org.sourceanalysis.app.artifact.PublicContentExposure.METADATA_ONLY
              : org.sourceanalysis.app.artifact.PublicContentExposure.PATH_FREE_COMPLETE_UTF8);
      payloads.add(
          rows
              ? OntologyPublicationSupport.jsonlPayload(
                  outputModules,
                  file,
                  type,
                  schema,
                  List.of(object(document.get(0), file), object(document.get(1), file)))
              : OntologyPublicationSupport.standalonePayload(
                  outputModules, file, type, schema, header));
    }
    var installed =
        outputModules.install(
            new ModuleInstallRequest(
                new AnalysisStepModuleAddress(
                    runId, AnalysisStepKey.REPOSITORY_KNOWLEDGE, 6, "ontology-catalog-publisher"),
                "v25",
                verified.upstream(),
                controls,
                ModuleCompletionStatus.SUCCEEDED_WITH_GAPS,
                List.of("ONTOLOGY_REFINEMENT_FORMAL_ADMISSION_WITHHELD"),
                payloads.stream()
                    .sorted(
                        Comparator.comparing(
                            org.sourceanalysis.app.artifact.CanonicalModulePayload::fileName))
                    .toList()));
    return new OntologyPublication(
        object(documents.get(CATALOG_FILE), CATALOG_FILE),
        object(documents.get(COVERAGE_FILE), COVERAGE_FILE),
        Map.of(),
        object(documents.get(ADMISSION_FILE), ADMISSION_FILE),
        installed.reference());
  }

  /**
   * Projects an already authenticated wrapper into three bodies and two header/entry arrays. This
   * deterministic function grants no source authority; each caller authenticates separately.
   * Returned mutable trees are owned copies and cannot modify the supplied wrapper or receipt.
   */
  public static Map<String, JsonNode> currentRecordCorrectionDocuments(
      AnalysisRunId runId, ObjectNode authenticatedWrapper, ObjectNode receipt) {
    if (runId == null || authenticatedWrapper == null || receipt == null) throw invalid();
    ObjectNode wrapper = authenticatedWrapper.deepCopy(), correction = receipt.deepCopy();
    if (!runId.value().equals(requiredText(correction, "publicationRunId"))) throw invalid();
    if (!fieldNames(wrapper)
            .equals(
                Set.of(
                    "schemaVersion",
                    "sourceBasis",
                    "publishedScope",
                    "derivedView",
                    "currentRecordCorrection",
                    "privateCurrentRecord",
                    "historicalOutput"))
        || !"ontology-current-record-correction-wrapper-v1"
            .equals(requiredText(wrapper, "schemaVersion"))
        || !sameCanonical(correction, requiredObject(wrapper, "currentRecordCorrection")))
      throw invalid();
    ObjectNode basis = requiredObject(wrapper, "sourceBasis");
    ObjectNode scope = requiredObject(wrapper, "publishedScope");
    ObjectNode historical = requiredObject(wrapper, "historicalOutput");
    if (!sameCanonical(basis, requiredObject(historical, "sourceBasis"))
        || !hash(scope).equals(requiredText(correction, "sourceScopeSha256"))
        || !hash(basis).equals(requiredText(correction, "sourceBasisSha256"))) throw invalid();
    ObjectNode handoff = requiredObject(correction, "handoffCheckpoint");
    ObjectNode base = requiredObject(correction, "baseViewCheckpoint");
    ModulePublicationReference handoffRef = currentCorrectionParent(handoff);
    ModulePublicationReference baseRef = currentCorrectionParent(base);
    if (handoffRef.equals(baseRef)) throw invalid();
    ObjectNode privateRecord = requiredObject(wrapper, "privateCurrentRecord");
    if (!fieldNames(privateRecord)
        .equals(Set.of("beforeFull", "candidateAfterFull", "effectiveAfterFull"))) throw invalid();
    for (String field : List.of("beforeFull", "candidateAfterFull", "effectiveAfterFull"))
      requiredObject(privateRecord, field);
    ObjectNode execution = requiredObject(correction, "execution");
    requireCurrentCorrectionExecution(execution, correction);
    ObjectNode sourceReferences = requiredObject(correction, "sourceReferences");
    ObjectNode derived = requiredObject(wrapper, "derivedView");

    String catalogSchema = "ontology-current-business-view-catalog-v3";
    String coverageSchema = "ontology-current-business-view-coverage-v3";
    String admissionSchema = "ontology-current-business-view-admission-v3";
    String logSchema = "ontology-current-business-view-log-v3";
    String mapSchema = "ontology-current-business-view-source-map-v3";
    String recipe = "ontology-current-business-view-recipe-v15";

    String correctionHash = hash(correction);
    ObjectNode catalog = JsonNodeFactory.instance.objectNode();
    catalog.put("schemaVersion", catalogSchema);
    catalog.set("sourceBasis", basis);
    catalog.set("scope", scope);
    catalog.set("handoffCheckpoint", handoff);
    catalog.set("baseViewCheckpoint", base);
    catalog.put("recipeVersion", recipe);
    catalog.set("derivedView", derived);
    catalog.put("currentRecordCorrectionSha256", correctionHash);
    String catalogHash = hash(catalog);
    ObjectNode coverage = JsonNodeFactory.instance.objectNode();
    coverage.put("schemaVersion", coverageSchema);
    coverage.put("catalogSha256", catalogHash);
    coverage.set("historicalOutput", historical);
    coverage.set("execution", execution);
    ObjectNode counts = coverage.putObject("counts");
    ObjectNode effective = requiredObject(derived, "effectiveCatalog");
    for (String field : List.of("objects", "relations", "records"))
      counts.put(field, requiredArray(effective, field).size());
    counts.put("issues", requiredArray(derived, "issues").size());
    ObjectNode admission = JsonNodeFactory.instance.objectNode();
    admission.put("schemaVersion", admissionSchema);
    admission.put("catalogSha256", catalogHash);
    admission.put("coverageSha256", hash(coverage));
    admission.put("admission", "WITHHELD");
    admission.put("formallyAdmitted", false);
    admission.put("semanticReviewState", requiredText(historical, "semanticReviewState"));
    requireCurrentPublicSafety(catalog, "");
    requireCurrentPublicSafety(coverage, "");
    requireCurrentPublicSafety(admission, "");

    ObjectNode binding = nativeAdoptionHeader(logSchema, REFINEMENT_TYPE);
    binding.put("recordKind", "CURRENT_RECORD_BINDING");
    binding.put("recipeVersion", recipe);
    binding.put("catalogSha256", catalogHash);
    binding.put("currentRecordCorrectionSha256", correctionHash);
    binding.set("privateCurrentRecord", privateRecord);
    binding.set("currentRecordCorrection", correction);
    binding.set("historicalOutput", historical);
    List<ObjectNode> logRecords =
        List.of(nativeAdoptionHeader(logSchema, REFINEMENT_TYPE), binding);
    ObjectNode references = nativeAdoptionHeader(mapSchema, SOURCE_MAP_TYPE);
    references.put("recordKind", "CURRENT_RECORD_REFERENCES");
    references.put("recipeVersion", recipe);
    references.set("handoffCheckpoint", handoff);
    references.set("baseViewCheckpoint", base);
    references.put("catalogSha256", catalogHash);
    references.put("bindingSha256", hash(binding));
    references.put(
        "refinementLogSha256",
        OntologyPublicationSupport.sha256Hex(
            OntologyPublicationSupport.canonicalJsonl(logRecords).copyToByteArray()));
    references.put("currentRecordCorrectionSha256", correctionHash);
    references.set("sourceReferences", sourceReferences);
    ArrayNode log = JsonNodeFactory.instance.arrayNode().addAll(logRecords);
    ArrayNode maps =
        JsonNodeFactory.instance
            .arrayNode()
            .add(nativeAdoptionHeader(mapSchema, SOURCE_MAP_TYPE))
            .add(references);
    return Map.of(
        CATALOG_FILE,
        catalog,
        COVERAGE_FILE,
        coverage,
        ADMISSION_FILE,
        admission,
        REFINEMENT_FILE,
        log,
        SOURCE_MAP_FILE,
        maps);
  }

  private static ModulePublicationReference currentCorrectionParent(ObjectNode wire) {
    ModulePublicationReference reference = OntologyPublicationSupport.metadataModuleReference(wire);
    if (!(reference.address() instanceof AnalysisStepModuleAddress address)
        || address.analysisStepKey() != AnalysisStepKey.REPOSITORY_KNOWLEDGE
        || address.moduleNumber() != 6
        || !"ontology-catalog-publisher".equals(address.moduleKey())) throw invalid();
    return reference;
  }

  private static void requireCurrentCorrectionExecution(
      ObjectNode execution, ObjectNode correction) {
    if (!fieldNames(execution).equals(Set.of("tasks", "modelStarts", "mode"))
        || !execution.path("modelStarts").isInt()) throw invalid();
    int starts = execution.path("modelStarts").intValue();
    ArrayNode tasks = requiredArray(execution, "tasks");
    String mode = requiredText(execution, "mode");
    if ("adoptSavedPatch".equals(mode)) {
      if (starts != 0 || !tasks.isEmpty()) throw invalid();
    } else if ("newRequest".equals(mode)) {
      String task = requiredText(requiredObject(correction, "candidate"), "taskKey");
      if (starts < 0
          || starts > 1
          || tasks.size() != 1
          || !tasks.get(0).isTextual()
          || !task.equals(tasks.get(0).textValue())) throw invalid();
    } else throw invalid();
  }

  /** Publishes an authenticated in-memory semantic handoff without upgrading its admission. */
  public OntologyPublication publishSemanticHandoff(
      AnalysisRunId runId,
      ArtifactControls controls,
      OntologyBusinessViewImport.VerifiedSemanticHandoff handoff) {
    if (runId == null || controls == null || handoff == null || !outputControls.equals(controls)) {
      throw invalid();
    }
    handoff.requireFormalProvenance();
    String catalogSchema = "ontology-semantic-handoff-catalog-v1";
    String logSchema = "ontology-semantic-handoff-log-v1";
    String mapSchema = "ontology-semantic-handoff-source-map-v1";
    String coverageSchema = "ontology-semantic-handoff-coverage-v1";
    String admissionSchema = "ontology-semantic-handoff-admission-v1";
    var privateExposure = org.sourceanalysis.app.artifact.PublicContentExposure.METADATA_ONLY;
    var publicExposure = org.sourceanalysis.app.artifact.PublicContentExposure.PATH_FREE_COMPLETE_UTF8;
    requireBusinessViewExposure(CATALOG_TYPE, catalogSchema, privateExposure);
    requireBusinessViewExposure(REFINEMENT_TYPE, logSchema, privateExposure);
    requireBusinessViewExposure(SOURCE_MAP_TYPE, mapSchema, privateExposure);
    requireBusinessViewExposure(COVERAGE_TYPE, coverageSchema, publicExposure);
    requireBusinessViewExposure(ADMISSION_TYPE, admissionSchema, publicExposure);

    ObjectNode state = handoff.semanticState();
    ObjectNode current = requiredObject(state, "currentProjection");
    ObjectNode origin = requiredObject(state, "currentOrigin");
    ObjectNode reviewed = requiredObject(state, "reviewedBinding");
    ModulePublicationReference currentCheckpoint =
        OntologyPublicationSupport.metadataModuleReference(requiredObject(origin, "checkpoint"));
    ModulePublicationReference reviewedCheckpoint =
        OntologyPublicationSupport.metadataModuleReference(
            requiredObject(reviewed, "parentCheckpoint"));
    var currentDescriptor =
        OntologyPublicationSupport.metadataValue(
            requiredObject(origin, "catalogDescriptor"),
            org.sourceanalysis.app.artifact.ArtifactDescriptor.class);
    Map<String, ArtifactReference> upstream = new LinkedHashMap<>();
    add(upstream, currentDescriptor);
    for (ModulePublicationReference ref : List.of(currentCheckpoint, reviewedCheckpoint)) {
      ArtifactReference receipt =
          new ArtifactReference(
              org.sourceanalysis.app.artifact.ArtifactId.parse(ref.moduleReceiptId().value()),
              ref.moduleReceiptSha256());
      ArtifactReference previous = upstream.putIfAbsent(receipt.artifactId().value(), receipt);
      if (previous != null && !previous.equals(receipt)) throw invalid();
    }

    ObjectNode catalog = JsonNodeFactory.instance.objectNode();
    catalog.put("schemaVersion", catalogSchema);
    catalog.set("sourceBasis", requiredObject(state, "sourceBasis").deepCopy());
    catalog.set("scope", requiredObject(state, "scope").deepCopy());
    catalog.set("semanticState", state);
    String catalogHash = hash(catalog);
    ObjectNode coverage = JsonNodeFactory.instance.objectNode();
    coverage.put("schemaVersion", coverageSchema);
    coverage.put("catalogSha256", catalogHash);
    coverage.put("semanticStateSha256", hash(state));
    coverage.put("sealingProvenanceSha256", hash(requiredObject(state, "sealingProvenance")));
    coverage.set(
        "historicalOutput", OntologyPublicationSupport.metadataNode(handoff.originalOutput()));
    ObjectNode execution = coverage.putObject("execution");
    execution.putArray("tasks");
    execution.put("modelStarts", 0);
    ObjectNode counts = coverage.putObject("counts");
    for (String name : List.of("sourceRecords", "candidateRecords", "unadoptedRecords",
        "taskDispositions", "protectedRecords", "protectedDependencies", "archivedFieldRefs",
        "projectionIssues")) {
      counts.put(name, requiredArray(current, name).size());
    }
    ObjectNode admission = JsonNodeFactory.instance.objectNode();
    admission.put("schemaVersion", admissionSchema);
    admission.put("catalogSha256", catalogHash);
    admission.put("coverageSha256", hash(coverage));
    admission.put("admission", "WITHHELD");
    admission.put("formallyAdmitted", false);
    admission.put("semanticReviewState", handoff.originalOutput().semanticReviewState());

    ObjectNode provenance = JsonNodeFactory.instance.objectNode();
    provenance.put("schemaVersion", mapSchema);
    provenance.put("artifactType", SOURCE_MAP_TYPE);
    provenance.put("recordKind", "HANDOFF_ORIGINS");
    provenance.set("currentOrigin", origin.deepCopy());
    provenance.set("reviewedBinding", reviewed.deepCopy());
    provenance.set("archivedFieldRefs", requiredArray(current, "archivedFieldRefs").deepCopy());
    provenance.put("sealingProvenanceSha256", coverage.path("sealingProvenanceSha256").asText());
    ObjectNode logEntry = JsonNodeFactory.instance.objectNode();
    logEntry.put("schemaVersion", logSchema);
    logEntry.put("artifactType", REFINEMENT_TYPE);
    logEntry.put("recordKind", "HANDOFF_BINDING");
    logEntry.put("catalogSha256", catalogHash);
    logEntry.put("semanticStateSha256", coverage.path("semanticStateSha256").asText());
    logEntry.put("sealingProvenanceSha256", coverage.path("sealingProvenanceSha256").asText());
    List<ObjectNode> log = List.of(nativeAdoptionHeader(logSchema, REFINEMENT_TYPE), logEntry);
    List<ObjectNode> maps = List.of(nativeAdoptionHeader(mapSchema, SOURCE_MAP_TYPE), provenance);
    var installed = outputModules.install(new ModuleInstallRequest(
        new AnalysisStepModuleAddress(
            runId, AnalysisStepKey.REPOSITORY_KNOWLEDGE, 6, "ontology-catalog-publisher"),
        "v11",
        upstream.values().stream()
            .sorted(Comparator.comparing((ArtifactReference ref) -> ref.artifactId().value())
                .thenComparing(ref -> ref.sha256().value()))
            .toList(),
        controls,
        ModuleCompletionStatus.SUCCEEDED_WITH_GAPS,
        List.of("ONTOLOGY_REFINEMENT_FORMAL_ADMISSION_WITHHELD"),
        List.of(
            OntologyPublicationSupport.standalonePayload(outputModules, CATALOG_FILE, CATALOG_TYPE,
                catalogSchema, catalog),
            OntologyPublicationSupport.standalonePayload(outputModules, COVERAGE_FILE, COVERAGE_TYPE,
                coverageSchema, coverage),
            OntologyPublicationSupport.standalonePayload(outputModules, ADMISSION_FILE, ADMISSION_TYPE,
                admissionSchema, admission),
            OntologyPublicationSupport.jsonlPayload(outputModules, REFINEMENT_FILE, REFINEMENT_TYPE,
                logSchema, log),
            OntologyPublicationSupport.jsonlPayload(outputModules, SOURCE_MAP_FILE, SOURCE_MAP_TYPE,
                mapSchema, maps)).stream()
            .sorted(Comparator.comparing(org.sourceanalysis.app.artifact.CanonicalModulePayload::fileName))
            .toList()));
    return new OntologyPublication(catalog, coverage, Map.of(), admission, installed.reference());
  }

  /** Publishes a readiness projection from two already authenticated compact inputs. */
  public OntologyPublication publishCurrentBusinessView(
      AnalysisRunId runId, ArtifactControls controls, OntologyBusinessReadiness.Context context,
      String planSha256) {
    if (runId == null || controls == null || context == null || !outputControls.equals(controls)
        || planSha256 == null || !planSha256.matches("[0-9a-f]{64}")
        || context.currentViewCheckpoint() == null || context.adoptionPlan() == null) throw invalid();
    String catalogSchema = "ontology-current-business-view-catalog-v2";
    String coverageSchema = "ontology-current-business-view-coverage-v2";
    String admissionSchema = "ontology-current-business-view-admission-v2";
    String logSchema = "ontology-current-business-view-log-v2";
    String mapSchema = "ontology-current-business-view-source-map-v2";
    String recipe = "ontology-current-business-view-recipe-v14";
    var publicExposure = org.sourceanalysis.app.artifact.PublicContentExposure.PATH_FREE_COMPLETE_UTF8;
    var privateExposure = org.sourceanalysis.app.artifact.PublicContentExposure.METADATA_ONLY;
    requireBusinessViewExposure(CATALOG_TYPE, catalogSchema, publicExposure);
    requireBusinessViewExposure(COVERAGE_TYPE, coverageSchema, publicExposure);
    requireBusinessViewExposure(ADMISSION_TYPE, admissionSchema, publicExposure);
    requireBusinessViewExposure(REFINEMENT_TYPE, logSchema, privateExposure);
    requireBusinessViewExposure(SOURCE_MAP_TYPE, mapSchema, privateExposure);
    ObjectNode adoption = context.adoptionPlan();
    ObjectNode derived = (ObjectNode) OntologyBusinessReadiness.derive(context).path("derivedView");
    ObjectNode catalog = JsonNodeFactory.instance.objectNode();
    catalog.put("schemaVersion", catalogSchema);
    catalog.set("sourceBasis", OntologyPublicationSupport.metadataNode(context.sourceBasis()));
    catalog.set("scope", context.publishedScope());
    catalog.set(
        "handoffCheckpoint", OntologyPublicationSupport.metadataNode(context.handoffCheckpoint()));
    catalog.put("recipeVersion", recipe);
    catalog.set("derivedView", derived);
    catalog.put("adoptionPlanSha256", hash(adoption));
    ObjectNode decisions = catalog.putObject("dispositionCounts");
    for (String disposition : List.of("APPLY", "DEFER", "REJECT")) {
      int count = 0;
      for (JsonNode row : derived.path("dispositions"))
        if ("ADOPTION_DECISION".equals(row.path("kind").asText())
            && disposition.equals(row.path("status").asText())) count++;
      decisions.put(disposition, count);
    }
    String catalogHash = hash(catalog);
    ObjectNode coverage = JsonNodeFactory.instance.objectNode();
    coverage.put("schemaVersion", coverageSchema);
    coverage.put("catalogSha256", catalogHash);
    coverage.set(
        "historicalOutput", OntologyPublicationSupport.metadataNode(context.originalOutput()));
    ObjectNode execution = coverage.putObject("execution");
    execution.putArray("tasks");
    execution.put("modelStarts", 0);
    ObjectNode counts = coverage.putObject("counts");
    JsonNode effective = derived.path("effectiveCatalog");
    for (String field : List.of("objects", "relations", "records"))
      counts.put(field, effective.path(field).size());
    counts.put("issues", derived.path("issues").size());
    ObjectNode admission = JsonNodeFactory.instance.objectNode();
    admission.put("schemaVersion", admissionSchema);
    admission.put("catalogSha256", catalogHash);
    admission.put("coverageSha256", hash(coverage));
    admission.put("admission", context.admission());
    admission.put("formallyAdmitted", false);
    admission.put("semanticReviewState", context.originalOutput().semanticReviewState());
    requireCurrentPublicSafety(catalog, "");
    requireCurrentPublicSafety(coverage, "");
    requireCurrentPublicSafety(admission, "");
    ObjectNode log = nativeAdoptionHeader(logSchema, REFINEMENT_TYPE);
    log.put("recordKind", "CURRENT_VIEW_BINDING");
    log.set(
        "handoffCheckpoint", OntologyPublicationSupport.metadataNode(context.handoffCheckpoint()));
    log.put("recipeVersion", recipe);
    log.put("catalogSha256", catalogHash);
    log.set("adoptionPlan", adoption);
    ObjectNode map = nativeAdoptionHeader(mapSchema, SOURCE_MAP_TYPE);
    map.put("recordKind", "HANDOFF_REFERENCE");
    map.set(
        "handoffCheckpoint", OntologyPublicationSupport.metadataNode(context.handoffCheckpoint()));
    map.set(
        "baseViewCheckpoint",
        OntologyPublicationSupport.metadataNode(context.currentViewCheckpoint()));
    map.put("recipeVersion", recipe);
    map.put("adoptionPlanSha256", hash(adoption));
    map.put("planSha256", planSha256);
    map.put("currentDerivedViewSha256", hash(context.currentDerivedView()));
    map.put("inputVerification", context.inputVerification());
    map.put("sourceReadState", context.sourceReadState());
    ObjectNode reads = map.putObject("publicationReadCounts");
    context.publicationReadCounts().forEach(reads::put);
    ObjectNode materialization = map.putObject("materializationCounts");
    context.materializationCounts().forEach(materialization::put);
    Map<String, ArtifactReference> upstream = new LinkedHashMap<>();
    context.handoffDescriptors().forEach(descriptor -> add(upstream, descriptor));
    context.currentViewDescriptors().forEach(descriptor -> add(upstream, descriptor));
    for (ModulePublicationReference input : List.of(context.handoffCheckpoint(), context.currentViewCheckpoint())) {
      ArtifactReference ref = new ArtifactReference(
          org.sourceanalysis.app.artifact.ArtifactId.parse(input.moduleReceiptId().value()), input.moduleReceiptSha256());
      ArtifactReference previous = upstream.putIfAbsent(ref.artifactId().value(), ref);
      if (previous != null && !previous.equals(ref)) throw invalid();
    }
    var installed =
        outputModules.install(
            new ModuleInstallRequest(
                new AnalysisStepModuleAddress(
                    runId, AnalysisStepKey.REPOSITORY_KNOWLEDGE, 6, "ontology-catalog-publisher"),
                "v24",
                upstream.values().stream()
                    .sorted(
                        Comparator.comparing((ArtifactReference ref) -> ref.artifactId().value())
                            .thenComparing(ref -> ref.sha256().value()))
                    .toList(),
                controls,
                ModuleCompletionStatus.SUCCEEDED_WITH_GAPS,
                List.of("ONTOLOGY_REFINEMENT_FORMAL_ADMISSION_WITHHELD"),
                List.of(
                        OntologyPublicationSupport.standalonePayload(
                            outputModules, CATALOG_FILE, CATALOG_TYPE, catalogSchema, catalog),
                        OntologyPublicationSupport.standalonePayload(
                            outputModules, COVERAGE_FILE, COVERAGE_TYPE, coverageSchema, coverage),
                        OntologyPublicationSupport.standalonePayload(
                            outputModules,
                            ADMISSION_FILE,
                            ADMISSION_TYPE,
                            admissionSchema,
                            admission),
                        OntologyPublicationSupport.jsonlPayload(
                            outputModules,
                            REFINEMENT_FILE,
                            REFINEMENT_TYPE,
                            logSchema,
                            List.of(nativeAdoptionHeader(logSchema, REFINEMENT_TYPE), log)),
                        OntologyPublicationSupport.jsonlPayload(
                            outputModules,
                            SOURCE_MAP_FILE,
                            SOURCE_MAP_TYPE,
                            mapSchema,
                            List.of(nativeAdoptionHeader(mapSchema, SOURCE_MAP_TYPE), map)))
                    .stream()
                    .sorted(
                        Comparator.comparing(
                            org.sourceanalysis.app.artifact.CanonicalModulePayload::fileName))
                    .toList()));
    return new OntologyPublication(catalog, coverage, Map.of(), admission, installed.reference());
  }

  /** Publishes the public projection of a deterministically derived current business view. */
  public OntologyPublication publishCurrentBusinessView(
      AnalysisRunId runId,
      ArtifactControls controls,
      OntologyBusinessViewImport.VerifiedCurrentBusinessView currentView) {
    if (runId == null || controls == null || currentView == null || !outputControls.equals(controls))
      throw invalid();
    ObjectNode adoption = currentView.adoptionPlan();
    boolean v13 = adoption != null;
    boolean v14 = currentView.semanticCompletionEnabled();
    boolean v15 = currentView.semanticResolutionEnabled();
    boolean v17 = currentView.independentSourceQualificationEnabled();
    boolean v18 = currentView.scopedSourceRecoveryEnabled();
    boolean v23 = currentView.businessReadinessAssessmentEnabled();
    boolean v22 = currentView.quantityRolePresentationEnabled();
    boolean v21 = currentView.scopedGraphEdgePreservationEnabled();
    boolean v20 = currentView.scopedReferenceAdoptionEnabled();
    boolean v19 = currentView.historicalWitnessCompatibilityEnabled();
    boolean v16 = currentView.protectedCorrespondenceEnabled();
    String family = v13 ? "v2" : "v1";
    String recipe =
        v23
            ? "ontology-current-business-view-recipe-v13"
            : v22
                ? "ontology-current-business-view-recipe-v12"
                : v21
                    ? "ontology-current-business-view-recipe-v11"
                    : v20
                        ? "ontology-current-business-view-recipe-v10"
                        : v19
                            ? "ontology-current-business-view-recipe-v9"
                            : v18
                                ? "ontology-current-business-view-recipe-v8"
                                : v17
                                    ? "ontology-current-business-view-recipe-v7"
                                    : v16
                                        ? "ontology-current-business-view-recipe-v6"
                                        : v15
                                            ? "ontology-current-business-view-recipe-v5"
                                            : v14
                                                ? "ontology-current-business-view-recipe-v4"
                                                : v13
                                                    ? "ontology-current-business-view-recipe-v3"
                                                    : "ontology-current-business-view-recipe-v2";
    String catalogSchema = "ontology-current-business-view-catalog-" + family;
    String logSchema = "ontology-current-business-view-log-" + family;
    String mapSchema = "ontology-current-business-view-source-map-" + family;
    String coverageSchema = "ontology-current-business-view-coverage-" + family;
    String admissionSchema = "ontology-current-business-view-admission-" + family;
    var privateExposure = org.sourceanalysis.app.artifact.PublicContentExposure.METADATA_ONLY;
    var publicExposure = org.sourceanalysis.app.artifact.PublicContentExposure.PATH_FREE_COMPLETE_UTF8;
    requireBusinessViewExposure(CATALOG_TYPE, catalogSchema, publicExposure);
    requireBusinessViewExposure(REFINEMENT_TYPE, logSchema, privateExposure);
    requireBusinessViewExposure(SOURCE_MAP_TYPE, mapSchema, privateExposure);
    requireBusinessViewExposure(COVERAGE_TYPE, coverageSchema, publicExposure);
    requireBusinessViewExposure(ADMISSION_TYPE, admissionSchema, publicExposure);
    var handoff = currentView.handoff();
    ModulePublicationReference checkpoint = currentView.handoffCheckpoint();
    if (!checkpoint.equals(handoff.checkpoint())) throw invalid();

    ObjectNode catalog = JsonNodeFactory.instance.objectNode();
    catalog.put("schemaVersion", catalogSchema);
    catalog.set("sourceBasis", OntologyPublicationSupport.metadataNode(handoff.sourceBasis()));
    catalog.set("scope", handoff.publishedScope());
    catalog.set("handoffCheckpoint", OntologyPublicationSupport.metadataNode(checkpoint));
    catalog.put("recipeVersion", recipe);
    ObjectNode derived = currentView.derivedView();
    catalog.set("derivedView", v15 ? publicResolvedSemanticBusinessView(derived)
        : v14 ? publicSemanticCurrentBusinessView(derived)
        : v13 ? publicCurrentBusinessViewV2(derived) : publicBusinessView(derived));
    if (v13) {
      catalog.put("adoptionPlanSha256", hash(adoption));
      ObjectNode decisions = catalog.putObject("dispositionCounts");
      for (String disposition : List.of("APPLY", "DEFER", "REJECT")) {
        int count = 0;
        for (JsonNode row : derived.path("dispositions"))
          if ("ADOPTION_DECISION".equals(row.path("kind").asText())
              && disposition.equals(row.path("status").asText())) count++;
        decisions.put(disposition, count);
      }
    }
    String catalogHash = hash(catalog);
    ObjectNode coverage = JsonNodeFactory.instance.objectNode();
    coverage.put("schemaVersion", coverageSchema);
    coverage.put("catalogSha256", catalogHash);
    coverage.set(
        "historicalOutput", OntologyPublicationSupport.metadataNode(handoff.originalOutput()));
    ObjectNode execution = coverage.putObject("execution");
    execution.putArray("tasks");
    execution.put("modelStarts", 0);
    ObjectNode counts = coverage.putObject("counts");
    JsonNode effective = catalog.path("derivedView").path("effectiveCatalog");
    counts.put("objects", effective.path("objects").size());
    counts.put("relations", effective.path("relations").size());
    counts.put("records", effective.path("records").size());
    counts.put("issues", catalog.path("derivedView").path("issues").size());
    ObjectNode admission = JsonNodeFactory.instance.objectNode();
    admission.put("schemaVersion", admissionSchema);
    admission.put("catalogSha256", catalogHash);
    admission.put("coverageSha256", hash(coverage));
    admission.put("admission", "WITHHELD");
    admission.put("formallyAdmitted", false);
    admission.put("semanticReviewState", handoff.originalOutput().semanticReviewState());

    requireCurrentPublicSafety(catalog, "");
    requireCurrentPublicSafety(coverage, "");
    requireCurrentPublicSafety(admission, "");

    ObjectNode logEntry = nativeAdoptionHeader(logSchema, REFINEMENT_TYPE);
    logEntry.put("recordKind", "CURRENT_VIEW_BINDING");
    logEntry.set("handoffCheckpoint", OntologyPublicationSupport.metadataNode(checkpoint));
    logEntry.put("recipeVersion", recipe);
    logEntry.put("catalogSha256", catalogHash);
    if (v13) logEntry.set("adoptionPlan", adoption);
    ObjectNode mapEntry = nativeAdoptionHeader(mapSchema, SOURCE_MAP_TYPE);
    mapEntry.put("recordKind", "HANDOFF_REFERENCE");
    mapEntry.set("handoffCheckpoint", OntologyPublicationSupport.metadataNode(checkpoint));
    mapEntry.put("recipeVersion", recipe);
    if (v13) mapEntry.put("adoptionPlanSha256", hash(adoption));
    Map<String, ArtifactReference> upstream = new LinkedHashMap<>();
    handoff.publishedDescriptors().forEach(descriptor -> add(upstream, descriptor));
    ArtifactReference receipt = new ArtifactReference(
        org.sourceanalysis.app.artifact.ArtifactId.parse(checkpoint.moduleReceiptId().value()),
        checkpoint.moduleReceiptSha256());
    if (v20) {
      ModulePublicationReference base = currentView.scopedBaseCheckpoint();
      ArtifactReference baseReceipt = new ArtifactReference(org.sourceanalysis.app.artifact.ArtifactId.parse(base.moduleReceiptId().value()), base.moduleReceiptSha256());
      upstream.put(baseReceipt.artifactId().value(), baseReceipt);
    }
    ArtifactReference previous = upstream.putIfAbsent(receipt.artifactId().value(), receipt);
    if (previous != null && !previous.equals(receipt)) throw invalid();
    var installed =
        outputModules.install(
            new ModuleInstallRequest(
                new AnalysisStepModuleAddress(
                    runId, AnalysisStepKey.REPOSITORY_KNOWLEDGE, 6, "ontology-catalog-publisher"),
                v23
                    ? "v23"
                    : v22
                        ? "v22"
                        : v21
                            ? "v21"
                            : v20
                                ? "v20"
                                : v19
                                    ? "v19"
                                    : v18
                                        ? "v18"
                                        : v17
                                            ? "v17"
                                            : v16
                                                ? "v16"
                                                : v15 ? "v15" : v14 ? "v14" : v13 ? "v13" : "v12",
                upstream.values().stream()
                    .sorted(
                        Comparator.comparing((ArtifactReference ref) -> ref.artifactId().value())
                            .thenComparing(ref -> ref.sha256().value()))
                    .toList(),
                controls,
                ModuleCompletionStatus.SUCCEEDED_WITH_GAPS,
                List.of("ONTOLOGY_REFINEMENT_FORMAL_ADMISSION_WITHHELD"),
                List.of(
                        OntologyPublicationSupport.standalonePayload(
                            outputModules, CATALOG_FILE, CATALOG_TYPE, catalogSchema, catalog),
                        OntologyPublicationSupport.standalonePayload(
                            outputModules, COVERAGE_FILE, COVERAGE_TYPE, coverageSchema, coverage),
                        OntologyPublicationSupport.standalonePayload(
                            outputModules,
                            ADMISSION_FILE,
                            ADMISSION_TYPE,
                            admissionSchema,
                            admission),
                        OntologyPublicationSupport.jsonlPayload(
                            outputModules,
                            REFINEMENT_FILE,
                            REFINEMENT_TYPE,
                            logSchema,
                            List.of(nativeAdoptionHeader(logSchema, REFINEMENT_TYPE), logEntry)),
                        OntologyPublicationSupport.jsonlPayload(
                            outputModules,
                            SOURCE_MAP_FILE,
                            SOURCE_MAP_TYPE,
                            mapSchema,
                            List.of(nativeAdoptionHeader(mapSchema, SOURCE_MAP_TYPE), mapEntry)))
                    .stream()
                    .sorted(
                        Comparator.comparing(
                            org.sourceanalysis.app.artifact.CanonicalModulePayload::fileName))
                    .toList()));
    return new OntologyPublication(catalog, coverage, Map.of(), admission, installed.reference());
  }

  /** Explicit v4 metadata projection; original records and old v2/v3 projection stay unchanged. */
  public static ObjectNode publicSemanticCurrentBusinessView(ObjectNode derived) {
    ObjectNode result = publicCurrentBusinessViewV2(derived);
    ObjectNode completion = JsonNodeFactory.instance.objectNode();
    JsonNode source = derived.path("semanticRelationCompletion");
    completion.set("schemaVersion", source.path("schemaVersion").deepCopy());
    completion.set("claim", source.path("claim").deepCopy());
    for (String field : List.of("parentFacts", "operationFacts", "issues"))
      completion.set(field, source.path(field).deepCopy());
    Map<String, JsonNode> records = new LinkedHashMap<>();
    for (JsonNode record : result.path("effectiveCatalog").path("relations"))
      records.put(record.path("id").asText(record.path("key").asText()), record);
    ArrayNode candidates = completion.putArray("comparisonCandidates");
    for (JsonNode candidate : source.path("comparisonCandidates")) {
      JsonNode record = records.get(candidate.path("recordRef").asText());
      if (record == null) throw new IllegalArgumentException("comparison candidate record missing");
      ObjectNode row = candidates.addObject();
      for (String field :
          List.of("currentRecordRef", "recordRef", "status", "namespace", "matchFields"))
        row.set(field, candidate.path(field).deepCopy());
      row.set("record", record.deepCopy());
    }
    result.set("semanticRelationCompletion", completion);
    requireCurrentPublicSafety(result, "");
    return result;
  }

  /** Finite, path-free correspondence receipts; no new semantic admission is implied. */
  public static ObjectNode publicResolvedSemanticBusinessView(ObjectNode derived) {
    ObjectNode result = publicSemanticCurrentBusinessView(derived);
    JsonNode source = derived.path("semanticCorrespondenceResolution");
    boolean readiness =
        "ontology-semantic-correspondence-resolution-v7"
            .equals(source.path("schemaVersion").asText());
    boolean quantityRole =
        readiness
            || "ontology-semantic-correspondence-resolution-v6"
                .equals(source.path("schemaVersion").asText());
    boolean scoped =
        quantityRole
            || "ontology-semantic-correspondence-resolution-v5"
                .equals(source.path("schemaVersion").asText());
    boolean sourceRecovery =
        scoped
            || "ontology-semantic-correspondence-resolution-v4"
                .equals(source.path("schemaVersion").asText());
    boolean protectedView =
        sourceRecovery
            || Set.of(
                    "ontology-semantic-correspondence-resolution-v2",
                    "ontology-semantic-correspondence-resolution-v3")
                .contains(source.path("schemaVersion").asText());
    if (!source.isObject()
        || !(protectedView
            || "ontology-semantic-correspondence-resolution-v1"
                .equals(source.path("schemaVersion").asText())))
      throw new IllegalArgumentException("resolved semantic metadata required");
    Set<String> fields =
        new java.util.HashSet<>(
            Set.of(
                "schemaVersion",
                "claim",
                "representations",
                "parentComparisons",
                "relationComparisons",
                "propertyGroups"));
    if (protectedView)
      fields.addAll(
          Set.of(
              "recordCorrespondences", "sharedParentChecks", "adoptionReceipts", "displayGroups"));
    if (sourceRecovery) {
      fields.add("scopeAssessments");
      if (!source.path("scopeAssessments").isArray())
        throw new IllegalArgumentException("source scope rows required");
    }
    if (scoped) for (String field : List.of("useScopeDecisions", "operationPairDecisions")) {
      fields.add(field);
        if (!source.path(field).isArray())
          throw new IllegalArgumentException("scoped decisions required");
    }
    if (quantityRole) for (String field:List.of("quantityPresentations","relationRoleGroups")) {
      fields.add(field);
        if (!source.path(field).isArray())
          throw new IllegalArgumentException("quantity/role rows required");
    }
    if (readiness)
      for (String field :
          List.of("typeScopeAssessments", "quantityComparability", "effectConditions")) {
      fields.add(field);
        if (!source.path(field).isArray())
          throw new IllegalArgumentException("business readiness rows required");
    }
    source
        .fieldNames()
        .forEachRemaining(
            field -> {
              if (!fields.contains(field))
                throw new IllegalArgumentException("unsupported resolution metadata");
            });
    for (String field :
        List.of("representations", "parentComparisons", "relationComparisons", "propertyGroups"))
      if (!source.path(field).isArray())
        throw new IllegalArgumentException("resolution rows required");
    if (protectedView)
      for (String field :
          List.of(
              "recordCorrespondences", "sharedParentChecks", "adoptionReceipts", "displayGroups"))
        if (!source.path(field).isArray())
          throw new IllegalArgumentException("protected resolution rows required");
    result.set("semanticCorrespondenceResolution", source.deepCopy());
    requireCurrentPublicSafety(result, "");
    return result;
  }

  static void requireCurrentPublicSafety(JsonNode value, String pointer) {
    if (value.isTextual()) {
      String text = value.textValue();
      if (text.contains("/Users/") || text.contains(".workspace/")
          || CURRENT_LOCAL_UNIX_PATH.matcher(text).find()
          || CURRENT_LOCAL_WINDOWS_PATH.matcher(text).find()) {
        throw new IllegalArgumentException(
            "current business view contains a local path at " + pointer);
      }
    } else if (value.isArray()) {
      for (int index = 0; index < value.size(); index++)
        requireCurrentPublicSafety(value.get(index), pointer + "/" + index);
    } else if (value.isObject()) {
      value
          .fields()
          .forEachRemaining(
              field -> {
                String name = field.getKey();
                String child = pointer + "/" + name.replace("~", "~0").replace("/", "~1");
                if (CURRENT_PRIVATE_FIELDS.contains(name)) {
                  throw new IllegalArgumentException(
                      "current business view contains private content at " + child);
                }
                requireCurrentPublicSafety(field.getValue(), child);
              });
    }
  }

  /** Publishes versioned nonzero-v2 reading evidence under the existing scoped catalog. */
  public OntologyPublication publishScopedRefinedV2(
      AnalysisRunId outputRunId, ArtifactControls controls, OntologyRefinementInput input,
      OntologyRefinementInput.EffectiveCatalog effectiveCatalog, boolean executionComplete,
      boolean contractComplete, Map<String, ObjectNode> readingEvidence) {
    if (input == null || readingEvidence == null || readingEvidence.isEmpty()
        || !"ontology-refinement-scoped-base-v2".equals(
            input.toJson().path("baseCheckpoint").path("schemaVersion").asText())) throw invalid();
    return publishScopedRefinedInternal(outputRunId, controls, input, effectiveCatalog,
        executionComplete, contractComplete, readingEvidence);
  }

  private OntologyPublication publishScopedRefinedInternal(
      AnalysisRunId outputRunId,
      ArtifactControls controls,
      OntologyRefinementInput input,
      OntologyRefinementInput.EffectiveCatalog effectiveCatalog,
      Boolean refinementExecutionComplete,
      Boolean refinementContractComplete,
      Map<String, ObjectNode> readingEvidence) {
    if (outputRunId == null
        || controls == null
        || input == null
        || effectiveCatalog == null
        || !outputControls.equals(controls)) {
      throw invalid();
    }
    if (readingEvidence != null) {
      requireBusinessViewExposure(
          REFINEMENT_TYPE, "ontology-refinement-log-v2",
          org.sourceanalysis.app.artifact.PublicContentExposure.METADATA_ONLY);
      requireBusinessViewExposure(
          SOURCE_MAP_TYPE, "ontology-refinement-source-map-v2",
          org.sourceanalysis.app.artifact.PublicContentExposure.METADATA_ONLY);
      requireBusinessViewExposure(
          CATALOG_TYPE, "ontology-refinement-catalog-v2",
          org.sourceanalysis.app.artifact.PublicContentExposure.METADATA_ONLY);
      for (String[] policy : List.of(
          new String[] {COVERAGE_TYPE, "ontology-refinement-coverage-v2"},
          new String[] {ADMISSION_TYPE, "ontology-refinement-admission-v2"})) {
        requireBusinessViewExposure(policy[0], policy[1],
            org.sourceanalysis.app.artifact.PublicContentExposure.PATH_FREE_COMPLETE_UTF8);
      }
    }
    ObjectNode inputWire = input.toJson();
    ObjectNode effective = effectiveCatalog.toJson();
    if (!OntologyRefinementInput.VERSION_V2.equals(inputWire.path("schemaVersion").asText())
        || !OntologyRefinementInput.EffectiveCatalog.VERSION_V2.equals(
            effective.path("schemaVersion").asText())
        || !Set.of("ontology-refinement-scoped-base-v1", "ontology-refinement-scoped-base-v2")
            .contains(requiredObject(inputWire, "baseCheckpoint").path("schemaVersion").asText())) {
      throw invalid();
    }
    ModulePublicationReference reference = refinementBaseReference(inputWire);
    SelectedSourceBasis sourceBasis =
        OntologyPublicationSupport.metadataValue(input.sourceBasis(), SelectedSourceBasis.class);
    ReopenedScopedRefinementBase reopened =
        reopenScopedRefinementBase(
            reference, sourceBasis, inputWire, input.scope(), input.budget());
    ObjectNode verified = reopened.inputWire();
    for (String field :
        List.of("sourceBasis", "scope", "budget", "baseCheckpoint", "publishedStage")) {
      if (!sameCanonical(inputWire.get(field), verified.get(field))) throw invalid();
    }
    if (!scopedCanonicalRecords(inputWire).equals(scopedCanonicalRecords(verified))
        || !scopedCanonicalSourceMaps(inputWire).equals(scopedCanonicalSourceMaps(verified))
        || ("ontology-refinement-scoped-base-v2"
                .equals(requiredObject(inputWire, "baseCheckpoint").path("schemaVersion").asText())
            && !hash(inputWire).equals(hash(verified)))) {
      throw invalid();
    }
    ModuleReceipt receipt = reopened.receipt();
    ArtifactControls baseControls =
        OntologyPublicationSupport.metadataValue(
            requiredObject(requiredObject(verified, "baseCheckpoint"), "controls"),
            ArtifactControls.class);
    if (!matchesCheckpointReceipt(reference, baseControls, receipt)
        || !OntologyUsePublicationContract.isCompleteScopedProducer(receipt.moduleVersion())
        || !baseControls.equals(receipt.controls())) {
      throw invalid();
    }

    bindEffectiveCatalog(inputWire, effective);
    OntologyRefinementInput.EffectiveCatalog bound =
        OntologyRefinementInput.EffectiveCatalog.reopen(effective);
    // The overlay's existing binding checks each disposition and candidate against this input.
    OntologyRefinementOverlay.apply(input, bound, List.of());
    effective = bound.toJson();
    ArrayNode rawArtifacts = requiredArray(effective, "rawArtifacts");
    requireRefinementRawArtifactUnion(requiredArray(inputWire, "rawArtifacts"), rawArtifacts);
    if (readingEvidence != null) {
      validateReadingEvidenceBeforeInstall(input, effective, rawArtifacts, readingEvidence);
    }
    ObjectNode catalog = effective.deepCopy();
    catalog.remove("rawArtifacts");
    String catalogHash = hash(catalog);
    List<ObjectNode> refinementRecords =
        scopedRefinementSchema(
            refinementRecords(rawArtifacts, catalog), "ontology-refinement-log-v2");
    Map<String, ObjectNode> sourceMaps =
        new LinkedHashMap<>(supplementSourceMaps(catalog, refinementSourceMaps(inputWire)));
    if (readingEvidence != null) {
      Set<Integer> sequences = new java.util.HashSet<>();
      String evidenceVersion = null;
      for (var entry : readingEvidence.entrySet()) {
        ObjectNode value = entry.getValue();
        String version = value.path("schemaVersion").asText();
        if (!Set.of(
                    "ontology-refinement-reading-evidence-v1",
                    "ontology-refinement-reading-evidence-v2")
                .contains(version)
            || !entry.getKey().equals(value.path("taskKey").asText())
            || sourceMaps.putIfAbsent("refinement-reading:" + entry.getKey(), value.deepCopy())
                != null) throw invalid();
        if (evidenceVersion != null && !evidenceVersion.equals(version)) throw invalid();
        evidenceVersion = version;
        if ("ontology-refinement-reading-evidence-v2".equals(version)) {
          JsonNode sequence = value.get("sequence");
          if (sequence == null || !sequence.isIntegralNumber() || !sequence.canConvertToInt()
              || sequence.intValue() < 0 || !sequences.add(sequence.intValue())) throw invalid();
        }
      }
      if ("ontology-refinement-reading-evidence-v2".equals(evidenceVersion))
        for (int index = 0; index < readingEvidence.size(); index++)
          if (!sequences.contains(index)) throw invalid();
    }
    List<ObjectNode> sourceMapRecords =
        scopedRefinementSourceMapRecords(inputWire, sourceMaps, verified);
    if (readingEvidence != null) {
      for (ObjectNode row : sourceMapRecords) {
        if (row.path("ref").asText().startsWith("refinement-reading:"))
          row.put("verificationState", "REQUIRES_READING_VERIFICATION");
      }
    }
    ObjectNode coverage =
        refinementCoverage(
            inputWire, catalogHash, rawArtifacts.size(), refinementRecords, sourceMaps.size());
    coverage.put("schemaVersion", "ontology-refinement-coverage-v2");
    if (refinementExecutionComplete != null && refinementContractComplete != null) {
      coverage.put("refinementExecutionComplete", refinementExecutionComplete.booleanValue());
      coverage.put("refinementContractComplete", refinementContractComplete.booleanValue());
    }
    ObjectNode admission = refinementAdmission(inputWire, catalogHash, hash(coverage));
    admission.put("schemaVersion", "ontology-refinement-admission-v2");
    Map<String, ArtifactReference> upstream = new LinkedHashMap<>();
    receipt.payloadArtifacts().forEach(value -> add(upstream, value));
    InstalledModulePublication installed =
        outputModules.install(
            new ModuleInstallRequest(
                new AnalysisStepModuleAddress(
                    outputRunId,
                    AnalysisStepKey.REPOSITORY_KNOWLEDGE,
                    6,
                    "ontology-catalog-publisher"),
                readingEvidence == null ? "v5" : "v8",
                upstream.values().stream()
                    .sorted(
                        Comparator.comparing((ArtifactReference ref) -> ref.artifactId().value())
                            .thenComparing(ref -> ref.sha256().value()))
                    .toList(),
                controls,
                ModuleCompletionStatus.SUCCEEDED_WITH_GAPS,
                List.of("ONTOLOGY_REFINEMENT_FORMAL_ADMISSION_WITHHELD"),
                List.of(
                        OntologyPublicationSupport.standalonePayload(
                            outputModules,
                            CATALOG_FILE,
                            CATALOG_TYPE,
                            "ontology-refinement-catalog-v2",
                            catalog),
                        OntologyPublicationSupport.jsonlPayload(
                            outputModules,
                            REFINEMENT_FILE,
                            REFINEMENT_TYPE,
                            "ontology-refinement-log-v2",
                            refinementRecords),
                        OntologyPublicationSupport.standalonePayload(
                            outputModules,
                            COVERAGE_FILE,
                            COVERAGE_TYPE,
                            "ontology-refinement-coverage-v2",
                            coverage),
                        OntologyPublicationSupport.jsonlPayload(
                            outputModules,
                            SOURCE_MAP_FILE,
                            SOURCE_MAP_TYPE,
                            "ontology-refinement-source-map-v2",
                            sourceMapRecords),
                        OntologyPublicationSupport.standalonePayload(
                            outputModules,
                            ADMISSION_FILE,
                            ADMISSION_TYPE,
                            "ontology-refinement-admission-v2",
                            admission))
                    .stream()
                    .sorted(
                        Comparator.comparing(
                            org.sourceanalysis.app.artifact.CanonicalModulePayload::fileName))
                    .toList()));
    return new OntologyPublication(catalog, coverage, sourceMaps, admission, installed.reference());
  }

  /** Replays the actual readings before installation; physical source is independently checked by the reader. */
  private static void validateReadingEvidenceBeforeInstall(
      OntologyRefinementInput input, ObjectNode effective, ArrayNode rawArtifacts,
      Map<String, ObjectNode> evidence) {
    Map<RefinementRawArtifactIdentity, String> inherited =
        refinementRawArtifactBytes(requiredArray(input.toJson(), "rawArtifacts"));
    Map<RefinementRawArtifactIdentity, String> actual = refinementRawArtifactBytes(rawArtifacts);
    List<Map.Entry<String, ObjectNode>> ordered = new ArrayList<>(evidence.entrySet());
    boolean sequenceV2 =
        ordered.stream()
            .allMatch(
                entry ->
                    "ontology-refinement-reading-evidence-v2"
                        .equals(entry.getValue().path("schemaVersion").asText()));
    if (sequenceV2)
      ordered.sort(Comparator.comparingInt(entry -> entry.getValue().path("sequence").intValue()));
    else ordered.sort(Map.Entry.comparingByKey());
    List<OntologyRefinementInput.ReadingResult> readings = new ArrayList<>();
    Set<RefinementRawArtifactIdentity> allowedNewRaw = new LinkedHashSet<>();
    for (var entry : ordered) {
      String key = entry.getKey();
      ObjectNode value = entry.getValue();
      String version = value.path("schemaVersion").asText();
      Set<String> fields =
          sequenceV2
              ? Set.of(
                  "schemaVersion",
                  "taskKey",
                  "sequence",
                  "actualInput",
                  "readingResult",
                  "rawSha256")
              : Set.of("schemaVersion", "taskKey", "actualInput", "readingResult", "rawSha256");
      if (!fieldNames(value).equals(fields)
          || !(sequenceV2
                  ? "ontology-refinement-reading-evidence-v2"
                  : "ontology-refinement-reading-evidence-v1")
              .equals(version)
          || !key.equals(requiredText(value, "taskKey"))
          || input.scope().taskRefs().contains(key)) throw invalid();
      ObjectNode material = requiredObject(value, "actualInput");
      ObjectNode reading = requiredObject(value, "readingResult");
      OntologyRefinementInput.ReadingResult result = OntologyRefinementInput.ReadingResult.reopen(reading);
      ObjectNode metadata = requiredObject(reading, "metadata");
      ObjectNode sourceMap = requiredObject(metadata, "sourceMap");
      ObjectNode task = requiredObject(metadata, "frozenTask");
      if (!key.equals(requiredText(reading, "taskKey"))
          || !key.equals(requiredText(task, "taskKey"))
          || !"BUILD".equals(requiredText(reading, "kind"))
          || !"BUILD".equals(requiredText(task, "kind"))
          || !task.equals(requiredObject(sourceMap, "refinementTask"))) throw invalid();
      for (JsonNode taskRef : requiredArray(task, "scopeTaskRefs"))
        if (!taskRef.isTextual() || !input.scope().taskRefs().contains(taskRef.textValue())) throw invalid();
      for (JsonNode candidate : requiredArray(task, "candidateMenu")) {
        if (!(candidate instanceof ObjectNode object)
            || !OntologyRefinementInput.matchesCanonicalCandidate(
                input.canonicalCandidateMenu(List.of(requiredText(object, "taskRef"))), object))
          throw invalid();
      }
      ObjectNode slots = requiredObject(material, "targetSlots");
      if (slots.isEmpty() || !slots.equals(requiredObject(sourceMap, "targetSlots")))
        throw invalid();
      for (var it = slots.fields(); it.hasNext(); ) {
        var slotEntry = it.next();
        ObjectNode slot = object(slotEntry.getValue(), "target slot");
        if (slotEntry.getKey().isBlank()
            || !fieldNames(slot)
                .equals(Set.of("targetRef", "facet", "requestedKinds", "sourceRoles")))
          throw invalid();
        int matches = 0;
        for (JsonNode candidate : requiredArray(task, "candidateMenu")) {
          JsonNode facets = candidate.path("sourceFacets");
          if (facets.isArray() && facets.size() == 1 && facets.get(0).equals(slot.path("targetRef"))
              && candidate.path("record").equals(slot.path("facet"))) matches++;
        }
        if (matches != 1) throw invalid();
      }
      var prepared = OntologyRefinementMaterial.prepareScopedFastV2(
          material, sourceMap, new OntologyRefinementInput.Task(task, material, sourceMap));
      ObjectNode request = requiredObject(reading, "request");
      try {
        if (!Arrays.equals(
                java.util.Base64.getDecoder().decode(requiredText(request, "inputBase64")),
                prepared.request().untrustedInputJson().copyToByteArray())
            || !Arrays.equals(
                java.util.Base64.getDecoder().decode(requiredText(request, "schemaBase64")),
                prepared.request().outputJsonSchema().copyToByteArray())
            || !requiredText(request, "systemInstructions")
                .equals(prepared.request().systemInstructions())
            || !key.equals(requiredText(request, "taskId"))
            || !"BUILD".equals(requiredText(request, "taskKind"))
            || request.path("maxOutputBytes").asLong(-1) != prepared.request().maxOutputBytes()
            || request.path("presentedUtf8Bytes").asLong(-1) != prepared.presentedUtf8Bytes()
            || !prepared.sourceMap().equals(sourceMap)) throw invalid();
      } catch (IllegalArgumentException malformed) { throw invalid(); }
      RefinementRawArtifactIdentity rawIdentity =
          new RefinementRawArtifactIdentity(key, "ACTUAL_MODEL_RESPONSE_CAPTURED");
      String raw = actual.get(rawIdentity);
      JsonNode rawSha = value.get("rawSha256");
      if (raw == null) {
        if (rawSha == null || !rawSha.isNull() || !reading.path("response").isNull())
          throw invalid();
        if (metadata.path("requestStarted").asBoolean(false)
            && (!metadata.path("requestEnded").asBoolean(false)
                || "COMPLETE".equals(metadata.path("rawCaptureStatus").asText()))) throw invalid();
      } else {
        allowedNewRaw.add(rawIdentity);
        byte[] bytes = raw.getBytes(StandardCharsets.UTF_8);
        if (rawSha == null
            || !rawSha.isTextual()
            || !OntologyPublicationSupport.sha256Hex(bytes).equals(rawSha.textValue())
            || !metadata.path("requestStarted").asBoolean(false)
            || !metadata.path("requestEnded").asBoolean(false)
            || !"COMPLETE".equals(metadata.path("rawCaptureStatus").asText())
            || !"COMPLETE".equals(reading.path("rawResponse").path("status").asText())
            || reading.path("rawResponse").path("actualBytes").asLong(-1) != bytes.length)
          throw invalid();
        if (reading.path("response").isObject()) {
          JsonNode parsed = OntologyPublicationSupport.json().parseStrictJson(ImmutableBytes.copyOf(bytes));
          if (!parsed.equals(reading.path("response"))) throw invalid();
        }
      }
      readings.add(result);
    }
    for (var raw : actual.keySet())
      if (!inherited.containsKey(raw) && !allowedNewRaw.contains(raw)) throw invalid();
    ObjectNode replay = OntologyRefinementOverlay.apply(input, readings).toJson();
    ObjectNode published = effective.deepCopy();
    replay.remove("rawArtifacts");
    published.remove("rawArtifacts");
    if (!sameCanonical(replay, published)) throw invalid();
  }

  /** Reopens one scoped v4 base for this publisher's independent validation boundary. */
  private ReopenedScopedRefinementBase reopenScopedRefinementBase(
      ModulePublicationReference reference,
      SelectedSourceBasis sourceBasis,
      ObjectNode inputWire,
      OntologyRefinementInput.Scope scope,
      OntologyRefinementInput.Budget budget) {
    if (reference == null
        || sourceBasis == null
        || inputWire == null
        || scope == null
        || budget == null
        || inputSteps == null) {
      throw invalid();
    }
    OntologyCheckpointReader reader = new OntologyCheckpointReader(inputModules, inputSteps, null, scopedProjectionVerifier);
    String baseSchema = requiredObject(inputWire, "baseCheckpoint").path("schemaVersion").asText();
    if ("ontology-refinement-scoped-base-v1".equals(baseSchema)) {
      OntologyScopedComputationCheckpoint verified =
          reader.reopenScopedComputation(reference, sourceBasis);
      OntologyVerifiedScopedSelection selection = verified.verifiedScopedSelection();
      ModuleReceipt receipt = verified.verifiedCheckpointReceipt();
      if (selection == null
          || selection.readingKind() != OntologyUseKind.COMPUTATION
          || receipt == null
          || !OntologyUsePublicationContract.isCompleteScopedProducer(receipt.moduleVersion())
          || !reference.equals(verified.checkpoint())
          || !sourceBasis.equals(verified.sourceBasis())
          || !scope.taskRefs().equals(selection.finalTaskRefs())) {
        throw invalid();
      }
      return new ReopenedScopedRefinementBase(
          OntologyRefinementInput.readScopedCanonical(
                  verified.sourceBasis(),
                  verified.checkpoint(),
                  verified.evidencePublication(),
                  verified.controls(),
                  selection,
                  verified.publishedOutcomes(),
                  scope,
                  budget)
              .toJson(),
          receipt);
    }
    if ("ontology-refinement-scoped-base-v2".equals(baseSchema)) {
      OntologyScopedCatalogCheckpoint verified = reader.reopenScopedCatalog(reference, sourceBasis);
      OntologyVerifiedScopedSelection selection = verified.verifiedScopedSelection();
      ModuleReceipt receipt = verified.verifiedCheckpointReceipt();
      if (selection == null
          || receipt == null
          || !OntologyUsePublicationContract.isCompleteScopedProducer(receipt.moduleVersion())
          || !reference.equals(verified.checkpoint())
          || !sourceBasis.equals(verified.sourceBasis())
          || !scope.taskRefs().equals(selection.finalTaskRefs())) {
        throw invalid();
      }
      return new ReopenedScopedRefinementBase(
          OntologyRefinementInput.readScopedCatalog(verified, scope, budget).toJson(), receipt);
    }
    throw invalid();
  }

  private record ReopenedScopedRefinementBase(ObjectNode inputWire, ModuleReceipt receipt) {}

  /** Publishes one already verified business view without replaying its derivation. */
  public OntologyPublication publishBusinessView(
      AnalysisRunId outputRunId,
      ArtifactControls controls,
      OntologyRefinementInput input,
      OntologyBusinessViewImport.VerifiedBusinessView verifiedView,
      boolean refinementExecutionComplete,
      boolean refinementContractComplete) {
    if (outputRunId == null
        || controls == null
        || input == null
        || verifiedView == null
        || !outputControls.equals(controls)
        || (!verifiedView.sourceReviewOnly() && !verifiedView.retainedProfile())) throw invalid();
    requireBusinessViewExposure(
        REFINEMENT_TYPE,
        "ontology-refinement-log-v3",
        org.sourceanalysis.app.artifact.PublicContentExposure.METADATA_ONLY);
    requireBusinessViewExposure(
        SOURCE_MAP_TYPE,
        "ontology-refinement-source-map-v3",
        org.sourceanalysis.app.artifact.PublicContentExposure.METADATA_ONLY);
    for (String[] policy :
        List.of(
            new String[] {CATALOG_TYPE, "ontology-refinement-catalog-v3"},
            new String[] {COVERAGE_TYPE, "ontology-refinement-coverage-v3"},
            new String[] {ADMISSION_TYPE, "ontology-refinement-admission-v3"})) {
      requireBusinessViewExposure(
          policy[0],
          policy[1],
          org.sourceanalysis.app.artifact.PublicContentExposure.PATH_FREE_COMPLETE_UTF8);
    }
    ObjectNode inputWire = input.toJson();
    if (!OntologyRefinementInput.VERSION_V2.equals(inputWire.path("schemaVersion").asText()))
      throw invalid();
    ModulePublicationReference base = refinementBaseReference(inputWire);
    SelectedSourceBasis basis =
        OntologyPublicationSupport.metadataValue(input.sourceBasis(), SelectedSourceBasis.class);
    verifiedView.requireBinding(basis, base, input.scope(), input.budget());
    ReopenedScopedRefinementBase reopened =
        reopenScopedRefinementBase(base, basis, inputWire, input.scope(), input.budget());
    if (!sameCanonical(inputWire, reopened.inputWire())
        || !OntologyUsePublicationContract.isCompleteScopedProducer(reopened.receipt().moduleVersion())) {
      throw invalid();
    }
    ObjectNode derived = verifiedView.derivedView();
    if (!"ontology-derived-view-v1".equals(derived.path("schemaVersion").asText())) throw invalid();
    ObjectNode catalog = JsonNodeFactory.instance.objectNode();
    catalog.put("schemaVersion", "ontology-refinement-catalog-v3");
    catalog.set("sourceBasis", OntologyRuntimeCodec.encodeSelectedSourceBasis(basis));
    catalog.set("scope", requiredObject(inputWire, "scope").deepCopy());
    catalog.set("baseCheckpoint", requiredObject(inputWire, "baseCheckpoint").deepCopy());
    catalog.set("derivedView", publicBusinessView(derived));
    ArrayNode rawArtifacts = requiredArray(inputWire, "rawArtifacts");
    List<ObjectNode> refinementRows =
        scopedRefinementSchema(
            refinementRecords(rawArtifacts, catalog), "ontology-refinement-log-v3");
    Map<String, ObjectNode> sourceMaps = new LinkedHashMap<>(refinementSourceMaps(inputWire));
    if (sourceMaps.putIfAbsent("business-view:verified-evidence", verifiedView.privateLineage())
        != null) throw invalid();
    List<ObjectNode> sourceRows =
        scopedRefinementSchema(
            scopedRefinementSourceMapRecords(inputWire, sourceMaps, reopened.inputWire()),
            "ontology-refinement-source-map-v3");
    for (ObjectNode row : sourceRows) {
      if ("HEADER".equals(row.path("recordKind").asText())) {
        requiredObject(row, "context")
            .set("sourceBasis", OntologyRuntimeCodec.encodeSelectedSourceBasis(basis));
      }
      if ("business-view:verified-evidence".equals(row.path("ref").asText())) {
        row.put("verificationState", "MATCHES_VERIFIED_DERIVED_VIEW");
      }
    }
    ObjectNode coverage =
        refinementCoverage(
            inputWire, hash(catalog), rawArtifacts.size(), refinementRows, sourceMaps.size());
    coverage.put("schemaVersion", "ontology-refinement-coverage-v3");
    coverage.set("sourceBasis", OntologyRuntimeCodec.encodeSelectedSourceBasis(basis));
    coverage.put("refinementExecutionComplete", refinementExecutionComplete);
    coverage.put("refinementContractComplete", refinementContractComplete);
    ObjectNode admission = refinementAdmission(inputWire, hash(catalog), hash(coverage));
    admission.put("schemaVersion", "ontology-refinement-admission-v3");
    admission.set("sourceBasis", OntologyRuntimeCodec.encodeSelectedSourceBasis(basis));
    Map<String, ArtifactReference> upstream = new LinkedHashMap<>();
    reopened.receipt().payloadArtifacts().forEach(value -> add(upstream, value));
    InstalledModulePublication installed =
        outputModules.install(
            new ModuleInstallRequest(
                new AnalysisStepModuleAddress(
                    outputRunId,
                    AnalysisStepKey.REPOSITORY_KNOWLEDGE,
                    6,
                    "ontology-catalog-publisher"),
                "v7",
                upstream.values().stream()
                    .sorted(
                        Comparator.comparing((ArtifactReference ref) -> ref.artifactId().value())
                            .thenComparing(ref -> ref.sha256().value()))
                    .toList(),
                controls,
                ModuleCompletionStatus.SUCCEEDED_WITH_GAPS,
                List.of("ONTOLOGY_REFINEMENT_FORMAL_ADMISSION_WITHHELD"),
                List.of(
                        OntologyPublicationSupport.standalonePayload(
                            outputModules,
                            CATALOG_FILE,
                            CATALOG_TYPE,
                            "ontology-refinement-catalog-v3",
                            catalog),
                        OntologyPublicationSupport.jsonlPayload(
                            outputModules,
                            REFINEMENT_FILE,
                            REFINEMENT_TYPE,
                            "ontology-refinement-log-v3",
                            refinementRows),
                        OntologyPublicationSupport.standalonePayload(
                            outputModules,
                            COVERAGE_FILE,
                            COVERAGE_TYPE,
                            "ontology-refinement-coverage-v3",
                            coverage),
                        OntologyPublicationSupport.jsonlPayload(
                            outputModules,
                            SOURCE_MAP_FILE,
                            SOURCE_MAP_TYPE,
                            "ontology-refinement-source-map-v3",
                            sourceRows),
                        OntologyPublicationSupport.standalonePayload(
                            outputModules,
                            ADMISSION_FILE,
                            ADMISSION_TYPE,
                            "ontology-refinement-admission-v3",
                            admission))
                    .stream()
                    .sorted(
                        Comparator.comparing(
                            org.sourceanalysis.app.artifact.CanonicalModulePayload::fileName))
                    .toList()));
    return new OntologyPublication(catalog, coverage, sourceMaps, admission, installed.reference());
  }

  private void requireBusinessViewExposure(
      String type, String schema, org.sourceanalysis.app.artifact.PublicContentExposure expected) {
    if (outputModules
            .resolveArtifactPolicy(
                new org.sourceanalysis.app.artifact.ArtifactPolicyKey(type, schema))
            .publicContentExposure()
        != expected) throw invalid();
  }

  /** Returns the path-free public part of the supported finite source-review view. */
  public static ObjectNode publicBusinessView(ObjectNode derived) {
    boolean retained = derived.path("presentationData").isObject();
    if (!retained) validatePublicFiniteMetrics(derived.path("effectiveCatalog"));
    ObjectNode result = derived.deepCopy();
    if (retained) {
      result.set("effectiveCatalog", retainedPublicNode(derived.path("effectiveCatalog"), ""));
      ObjectNode presentation = JsonNodeFactory.instance.objectNode();
      for (String key :
          List.of(
              "schemaVersion",
              "typeViews",
              "relations",
              "normalizedRecords",
              "referenceObjectNames")) {
        if (derived.path("presentationData").has(key)) {
          presentation.set(key, retainedPublicNode(derived.path("presentationData").get(key), key));
        }
      }
      if (derived.path("presentationData").path("latestReviewed").isArray()) {
        ArrayNode statements = presentation.putArray("latestReviewed");
        for (JsonNode row : derived.path("presentationData").path("latestReviewed")) {
          ObjectNode statement = statements.addObject();
          for (String key :
              List.of("scopeKey", "scopeLabel", "recordRef", "relationLabel", "layer", "facet")) {
            if (row.path(key).isTextual())
              statement.set(key, retainedPublicNode(row.path(key), key));
          }
          for (String key : List.of("statement", "operationScope", "kind")) {
            if (row.path("raw").path(key).isTextual())
              statement.set(key, retainedPublicNode(row.path("raw").path(key), key));
          }
          statement.put("authority", "REAL_MODEL_ANSWER");
          ArrayNode refs = statement.putArray("sourceRefs");
          for (JsonNode witness : row.path("witnesses")) {
            ObjectNode ref = refs.addObject();
            for (String key : List.of("unitRef", "sourceRef", "symbol", "bodySha256")) {
              if (witness.path(key).isTextual())
                ref.set(key, retainedPublicNode(witness.path(key), key));
            }
          }
        }
      }
      result.set("presentationData", presentation);
    }
    ArrayNode publicMembers = JsonNodeFactory.instance.arrayNode();
    for (JsonNode value : derived.path("memberEvidence")) {
      String kind = value.path("kind").asText(value.path("originalRecord").path("kind").asText());
      String id = value.path("id").asText(value.path("originalRecord").path("id").asText());
      if (kind.isBlank() && id.isBlank()) continue;
      ObjectNode row = publicMembers.addObject();
      if (!kind.isBlank()) row.put("kind", kind);
      if (!id.isBlank()) row.put("id", id);
      String authority =
          value
              .path("authority")
              .asText(value.has("facet") ? "FINITE_SOURCE_REVIEW" : "HISTORICAL_VIEW");
      row.put("authority", authority);
      if (value.path("sourceBasis").path("sourceVersionId").isTextual()) {
        row.set("sourceVersionId", value.path("sourceBasis").path("sourceVersionId").deepCopy());
      }
      if (value.path("status").isTextual()) row.set("status", value.path("status").deepCopy());
      JsonNode raw = value.path("rawRecord");
      for (String field :
          List.of(
              "candidate",
              "adopted",
              "sourceReviewed",
              "formallyAdmitted",
              "candidateState",
              "adoptionState",
              "sourceReviewState",
              "formalState",
              "evidenceStatus")) {
        JsonNode status = raw.get(field);
        if (status != null && (status.isBoolean() || status.isTextual() || status.isNull())) {
          row.set(field, status.deepCopy());
        }
      }
      JsonNode reviewStatus = raw.path("review").path("status");
      if (reviewStatus.isTextual()) row.set("reviewStatus", reviewStatus.deepCopy());
      JsonNode facetStatus = value.path("facet").path("status");
      if (facetStatus.isTextual()) row.set("facetStatus", facetStatus.deepCopy());
      JsonNode mappingStatus = value.path("sourceMappingStatus");
      if (mappingStatus.isTextual()) row.set("sourceMappingStatus", mappingStatus.deepCopy());
    }
    result.set("memberEvidence", publicMembers);
    ArrayNode publicDispositions = JsonNodeFactory.instance.arrayNode();
    for (JsonNode value : derived.path("dispositions")) {
      ObjectNode row = publicDispositions.addObject();
      for (String field : List.of("kind", "status", "authority", "projectionPointer", "target")) {
        if (value.has(field)) row.set(field, value.get(field).deepCopy());
      }
    }
    result.set("dispositions", publicDispositions);
    return result;
  }

  /** Projects typed relation fields for the newer current view without changing v12 projection. */
  public static ObjectNode publicCurrentBusinessViewV2(ObjectNode derived) {
    if (derived == null) throw invalid();
    ObjectNode result = publicBusinessView(derived);
    Map<String, JsonNode> objectsByReference = new LinkedHashMap<>();
    JsonNode objects = derived.path("effectiveCatalog").path("objects");
    if (!objects.isArray()) throw invalid();
    for (JsonNode value : objects) {
      if (!(value instanceof ObjectNode object)) continue;
      for (String field : List.of("id", "key")) {
        JsonNode reference = object.get(field);
        if (reference == null || reference.isNull()) continue;
        if (!reference.isTextual() || reference.textValue().isBlank()) continue;
        JsonNode existing = objectsByReference.putIfAbsent(reference.textValue(), object);
        if (existing != null && existing != object)
          objectsByReference.put(reference.textValue(), JsonNodeFactory.instance.nullNode());
      }
    }
    restoreCurrentTypedRelations(
        derived.path("effectiveCatalog"), result.path("effectiveCatalog"), "", objectsByReference);
    restoreCurrentTypedRelations(
        derived.path("presentationData"), result.path("presentationData"), "", objectsByReference);
    JsonNode sourceDispositions = derived.path("dispositions");
    JsonNode projectedDispositions = result.path("dispositions");
    if (sourceDispositions.isArray() && projectedDispositions.isArray()
        && sourceDispositions.size() == projectedDispositions.size()) {
      for (int index = 0; index < sourceDispositions.size(); index++) {
        JsonNode source = sourceDispositions.get(index);
        if ("ADOPTION_DECISION".equals(source.path("kind").asText())
            && projectedDispositions.get(index) instanceof ObjectNode receipt) {
          for (String field : List.of("decisionId", "reasonCode")) {
            JsonNode value = source.get(field);
            if (value != null && value.isTextual()) receipt.set(field, retainedPublicNode(value, field));
          }
        }
      }
    }
    requireCurrentPublicSafety(result, "");
    return result;
  }

  private static void restoreCurrentTypedRelations(
      JsonNode original, JsonNode projected, String collection, Map<String, JsonNode> objectsByReference) {
    if (original == null || projected == null) return;
    if (original.isArray() && projected.isArray()) {
      if (original.size() != projected.size()) throw invalid();
      for (int index = 0; index < original.size(); index++)
        restoreCurrentTypedRelations(original.get(index), projected.get(index), collection, objectsByReference);
      return;
    }
    if (!(original instanceof ObjectNode source) || !(projected instanceof ObjectNode target)) return;
    boolean relation = "relations".equals(collection)
        || ("records".equals(collection) && "relations".equals(source.path("kind").asText()))
        || ("edges".equals(collection)
            && (source.path("recordRef").isTextual() || source.path("relationKey").isTextual()));
    if (relation) restoreCurrentRelationFields(source, target, objectsByReference);
    source.fields().forEachRemaining(field -> {
      if (target.has(field.getKey()))
        restoreCurrentTypedRelations(field.getValue(), target.get(field.getKey()), field.getKey(), objectsByReference);
    });
  }

  private static void restoreCurrentRelationFields(
      ObjectNode source, ObjectNode target, Map<String, JsonNode> objectsByReference) {
    for (String field : List.of("referenceDirection", "businessDirection")) {
      JsonNode original = source.get(field);
      if (original == null || original.isNull()) continue;
      if (!(original instanceof ObjectNode direction)) continue;
      if (!(target.path(field) instanceof ObjectNode projected)) throw invalid();
      for (String key : List.of("fromRef", "toRef"))
        restoreCurrentTypedText(direction, projected, key);
    }
    for (String field : List.of("connections", "fieldConnections")) {
      JsonNode original = source.get(field);
      if (original == null || original.isNull()) continue;
      if (!(original instanceof ArrayNode connections)) continue;
      if (!(target.path(field) instanceof ArrayNode projected) || connections.size() != projected.size()) throw invalid();
      for (int index = 0; index < connections.size(); index++) {
        if (!(connections.get(index) instanceof ObjectNode connection)
            || !(projected.get(index) instanceof ObjectNode publicConnection)) throw invalid();
        List<String> keys = List.of("holderField", "holderRef", "targetIdentityField", "targetRef");
        boolean hasTypedFields = keys.stream().anyMatch(connection::has);
        if (!hasTypedFields) continue;
        for (String key : keys) restoreCurrentTypedText(connection, publicConnection, key);
        String holderField = requiredCurrentTypedText(connection, "holderField");
        String holderRef = requiredCurrentTypedText(connection, "holderRef");
        String targetField = requiredCurrentTypedText(connection, "targetIdentityField");
        String targetRef = requiredCurrentTypedText(connection, "targetRef");
        String holderName = requiredCurrentObjectName(objectsByReference, holderRef);
        String targetName = requiredCurrentObjectName(objectsByReference, targetRef);
        publicConnection.put("source", holderName + "." + holderField);
        publicConnection.put("target", targetName + "." + targetField);
      }
    }
  }

  private static void restoreCurrentTypedText(ObjectNode source, ObjectNode target, String field) {
    JsonNode value = source.get(field);
    if (value == null) return;
    if (!value.isTextual() || value.textValue().isBlank()) throw invalid();
    target.set(field, retainedPublicNode(value, field));
  }

  private static String requiredCurrentTypedText(ObjectNode source, String field) {
    JsonNode value = source.get(field);
    if (value == null || !value.isTextual() || value.textValue().isBlank()) throw invalid();
    return retainedPublicNode(value, field).textValue();
  }

  private static String requiredCurrentObjectName(Map<String, JsonNode> objectsByReference, String reference) {
    JsonNode object = objectsByReference.get(reference);
    if (object == null) throw invalid();
    JsonNode name = object.get("name");
    if (name == null || !name.isTextual() || name.textValue().isBlank()) throw invalid();
    return retainedPublicNode(name, "name").textValue();
  }

  private static final Set<String> RETAINED_PUBLIC_FIELDS =
      Set.of(
          "schemaVersion",
          "title",
          "subtitle",
          "date",
          "id",
          "key",
          "name",
          "label",
          "kind",
          "meaning",
          "identity",
          "objects",
          "relations",
          "records",
          "scopes",
          "scenarios",
          "presentation",
          "overviewContext",
          "overviewGraph",
          "typeViews",
          "normalizedRecords",
          "properties",
          "actions",
          "rules",
          "measures",
          "metrics",
          "dimensions",
          "processes",
          "effects",
          "displayRole",
          "contentParent",
          "contentRefs",
          "contentRecordRefs",
          "contentRelationRefs",
          "contentBasis",
          "contents",
          "object",
          "owners",
          "targets",
          "operands",
          "members",
          "steps",
          "view",
          "graph",
          "edges",
          "nodes",
          "nodeRefs",
          "coreNodeRefs",
          "omittedRefs",
          "omittedRelationRefs",
          "recordRef",
          "recordRefs",
          "catalogRefs",
          "graphicalRecordRefs",
          "relationRefs",
          "actionRefs",
          "actorRefs",
          "mainObjectRefs",
          "supportObjectRefs",
          "referenceObjectRefs",
          "observationRefs",
          "contextRefs",
          "technicalRefs",
          "coreObjects",
          "sourceObjects",
          "from",
          "to",
          "originalFrom",
          "originalTo",
          "referenceFrom",
          "referenceTo",
          "flowFrom",
          "flowTo",
          "intermediateRefs",
          "originalEdge",
          "role",
          "projectionDestination",
          "facets",
          "definitionFacets",
          "sourceFacets",
          "primaryFacet",
          "relationFacet",
          "fields",
          "field",
          "source",
          "target",
          "connections",
          "fieldConnections",
          "conditions",
          "rejectionConditions",
          "results",
          "result",
          "outcomes",
          "participants",
          "actor",
          "when",
          "stage",
          "operation",
          "optional",
          "cause",
          "changes",
          "transitions",
          "appliesTo",
          "origin",
          "support",
          "boundaries",
          "exceptions",
          "filters",
          "formula",
          "formulaLabel",
          "expression",
          "valueType",
          "quantityKind",
          "unit",
          "grain",
          "time",
          "usage",
          "people",
          "finance",
          "warehouses",
          "goods",
          "business",
          "version",
          "type",
          "subType",
          "oldObjectRef",
          "referenceProperties",
          "displayProperties",
          "savedInputTables",
          "savedLineObservations",
          "columns",
          "ownerId",
          "contentRef",
          "rawPointer",
          "rawName",
          "displayMeaning",
          "meaningQuarantineRef",
          "businessDirection",
          "referenceDirection",
          "fromTypeKey",
          "toTypeKey",
          "carrierFields",
          "directionsAreInterpretationsOf",
          "rejections",
          "config",
          "explanation",
          "displayDirection",
          "storedDirection",
          "fieldLinks",
          "businessConditions",
          "businessRejections",
          "businessActions",
          "businessResults",
          "statusDictionaryEvidence",
          "limits",
          "businessUnit",
          "claim",
          "stored",
          "targetStored",
          "level",
          "fromTo",
          "reference",
          "candidate",
          "adopted",
          "sourceReviewed",
          "formallyAdmitted",
          "candidateState",
          "adoptionState",
          "sourceReviewState",
          "formalState",
          "author",
          "sourceVersionId",
          "sourceVersion",
          "sourceRef",
          "action",
          "condition",
          "field-reference",
          "person-role",
          "action-result",
          "business-handoff",
          "content",
          "observation",
          "rowBindings",
          "resourceRoles",
          "contextGroups",
          "nodeMappings",
          "nodeRoles",
          "nodeLabels",
          "relationFacetLabels",
          "referenceObjectNames",
          "evidence",
          "taskKey",
          "originalRelationKey",
          "sourceKey",
          "bodyRef",
          "physicalPath",
          "physicalFileSha256",
          "physicalRangeUtf16",
          "startOffsetUtf16",
          "lengthUtf16",
          "sentBodyUtf8Sha256",
          "sentBodyLines",
          "exactSliceUtf8Sha256");
  private static final Set<String> RETAINED_KEYED_MAPS =
      Set.of(
          "resourceRoles",
          "contextGroups",
          "nodeMappings",
          "nodeRoles",
          "nodeLabels",
          "relationFacetLabels",
          "referenceObjectNames");

  private static JsonNode retainedPublicNode(JsonNode value, String field) {
    if (value.isTextual()) {
      String text = value.asText();
      if (text.contains("/Users/") || text.contains(".workspace/")) throw invalid();
      return value.deepCopy();
    }
    if (value.isArray()) {
      ArrayNode result = JsonNodeFactory.instance.arrayNode();
      for (JsonNode item : value) result.add(retainedPublicNode(item, field));
      return result;
    }
    if (!(value instanceof ObjectNode object)) return value.deepCopy();
    ObjectNode result = JsonNodeFactory.instance.objectNode();
    boolean keyedMap = RETAINED_KEYED_MAPS.contains(field);
    object
        .fields()
        .forEachRemaining(
            entry -> {
              String key = entry.getKey();
              if ("path".equals(key)) {
                if (entry.getValue().isArray())
                  result.set(key, retainedPublicNode(entry.getValue(), key));
              } else if (keyedMap || RETAINED_PUBLIC_FIELDS.contains(key)) {
                result.set(key, retainedPublicNode(entry.getValue(), key));
              }
            });
    return result;
  }

  // The current producer accepts only this finite source-review profile. Unknown fields remain
  // in the private verified view and cannot be installed under a path-free public policy.
  private static void validatePublicFiniteMetrics(JsonNode catalog) {
    requireOnlyFields(catalog, Set.of("data"));
    JsonNode data = catalog.path("data");
    requireOnlyFields(data, Set.of("normalizedRecords"));
    JsonNode normalized = data.path("normalizedRecords");
    requireOnlyFields(normalized, Set.of("metrics"));
    JsonNode metrics = normalized.path("metrics");
    if (!metrics.isArray()) throw invalid();
    Set<String> fields =
        Set.of(
            "key",
            "kind",
            "name",
            "businessName",
            "meaning",
            "formula",
            "candidateState",
            "adoptionState",
            "sourceReviewState",
            "formalState",
            "candidate",
            "adopted",
            "sourceReviewed",
            "formallyAdmitted");
    for (JsonNode metric : metrics) {
      requireOnlyFields(metric, fields);
      if (!metric.path("key").isTextual()
          || !"metrics".equals(metric.path("kind").asText())
          || !metric.path("meaning").isNull()) throw invalid();
      var metricFields = metric.fields();
      Set<String> booleanFields =
          Set.of("candidate", "adopted", "sourceReviewed", "formallyAdmitted");
      while (metricFields.hasNext()) {
        var field = metricFields.next();
        if ("formula".equals(field.getKey()) || field.getValue().isNull()) continue;
        if (booleanFields.contains(field.getKey())
            ? !field.getValue().isBoolean()
            : !field.getValue().isTextual()) throw invalid();
      }
      JsonNode formula = metric.path("formula");
      requireOnlyFields(formula, Set.of("expression", "operands"));
      if (!formula.path("expression").isTextual() || !formula.path("operands").isArray())
        throw invalid();
      for (JsonNode operand : formula.path("operands")) {
        if (operand.isTextual()) continue;
        requireOnlyFields(operand, Set.of("key", "role"));
        if (!operand.path("key").isTextual() || !operand.path("role").isTextual()) throw invalid();
      }
    }
  }

  private static void requireOnlyFields(JsonNode node, Set<String> allowed) {
    if (!node.isObject()) throw invalid();
    var names = node.fieldNames();
    while (names.hasNext()) if (!allowed.contains(names.next())) throw invalid();
  }

  /**
   * Publishes the closed v6 protected PATCH variant. The v5 catalog is reopened as a whole and
   * remains the effective baseline; a PATCH proposal may add only its actual capture, review
   * proposal, and bounded correction receipt.
   */
  public OntologyPublication publishScopedProtectedRefined(
      AnalysisRunId outputRunId,
      ArtifactControls controls,
      OntologyRefinementInput input,
      OntologyRefinementInput.EffectiveCatalog effectiveCatalog,
      boolean refinementExecutionComplete,
      boolean refinementContractComplete,
      OntologyRecordCorrectionPolicy policy,
      OntologyRefinementExecutionContext.ScopedProtectedOriginal protectedOriginal,
      PrivateModelJobResultStore patchResultStore,
      OntologyRefinementInput.ReadingResult returnedPatchResult) {
    if (outputRunId == null
        || controls == null
        || input == null
        || effectiveCatalog == null
        || policy == null
        || protectedOriginal == null
        || patchResultStore == null
        || returnedPatchResult == null
        || !outputControls.equals(controls)
        || !OntologyRecordCorrectionPolicy.VERSION_V3.equals(policy.schemaVersion())
        || policy.targets().size() != 1) {
      throw invalid();
    }
    OntologyRecordCorrectionPolicy.Target target = policy.targets().get(0);
    OntologyRecordCorrectionPolicy.OriginalBuildReceipt originalReceipt =
        target.originalBuildReceipt();
    if (originalReceipt == null
        || !originalReceipt.priorV5Checkpoint().equals(protectedOriginal.priorV5Checkpoint())) {
      throw invalid();
    }
    ImmutableBytes actualPatchRaw =
        verifyProtectedPatchPublicationBoundary(target, patchResultStore, returnedPatchResult);
    String patchTaskKey = requiredText(returnedPatchResult.toJson(), "taskKey");
    ObjectNode inputWire = OntologyRefinementInput.reopen(input.toJson()).toJson();
    ObjectNode effective =
        OntologyRefinementInput.EffectiveCatalog.reopen(effectiveCatalog.toJson()).toJson();
    if (!OntologyRefinementInput.VERSION_V2.equals(inputWire.path("schemaVersion").asText())
        || !OntologyRefinementInput.EffectiveCatalog.VERSION_V2.equals(
            effective.path("schemaVersion").asText())
        || !"ontology-refinement-scoped-base-v2"
            .equals(requiredObject(inputWire, "baseCheckpoint").path("schemaVersion").asText())) {
      throw invalid();
    }
    OntologyArtifactReader priorReader =
        new OntologyArtifactReader(protectedOriginal.priorV5Modules(), inputSteps, inputModules);
    OntologyRefinementInput.EffectiveCatalog priorEffective =
        priorReader.reopenScopedRefined(protectedOriginal.priorV5Checkpoint());
    if (!sameCanonical(
        priorEffective.toJson(), protectedOriginal.priorEffectiveCatalog().toJson())) {
      throw invalid();
    }
    ReopenedModulePublication priorPublication =
        protectedOriginal.priorV5Modules().reopen(protectedOriginal.priorV5Checkpoint());
    if (!protectedOriginal.priorV5Checkpoint().equals(priorPublication.reference())
        || !"v5".equals(priorPublication.receipt().moduleVersion())) {
      throw invalid();
    }
    verifyProtectedPriorCatalog(
        inputWire,
        effective,
        priorEffective.toJson(),
        target,
        protectedOriginal,
        returnedPatchResult);
    bindEffectiveCatalog(inputWire, effective);
    effective = OntologyRefinementInput.EffectiveCatalog.reopen(effective).toJson();
    OntologyRefinementOverlay.apply(
        input, OntologyRefinementInput.EffectiveCatalog.reopen(effective), List.of());
    ArrayNode rawArtifacts = requiredArray(effective, "rawArtifacts");
    requireRefinementRawArtifactUnion(requiredArray(inputWire, "rawArtifacts"), rawArtifacts);
    ObjectNode patchRaw = protectedPatchRaw(rawArtifacts, patchTaskKey);
    if (!Arrays.equals(
        actualPatchRaw.copyToByteArray(),
        requiredText(patchRaw, "rawBytes").getBytes(StandardCharsets.UTF_8))) {
      throw invalid();
    }
    ObjectNode catalog = effective.deepCopy();
    catalog.remove("rawArtifacts");
    ObjectNode protectedReceipt =
        protectedCorrectionReceipt(inputWire, policy, target, protectedOriginal, patchRaw);
    requiredObject(catalog, "metadata").set("protectedCorrection", protectedReceipt.deepCopy());
    catalog.put("schemaVersion", "ontology-refinement-protected-catalog-v1");
    String catalogHash = hash(catalog);
    List<ObjectNode> refinementRecords =
        scopedRefinementSchema(
            refinementRecords(rawArtifacts, catalog), "ontology-refinement-protected-log-v1");
    Map<String, ObjectNode> sourceMaps =
        supplementSourceMaps(catalog, refinementSourceMaps(inputWire));
    ModulePublicationReference baseReference = refinementBaseReference(inputWire);
    SelectedSourceBasis sourceBasis =
        OntologyPublicationSupport.metadataValue(input.sourceBasis(), SelectedSourceBasis.class);
    ObjectNode verified =
        new OntologyArtifactReader(inputModules, inputSteps)
            .openScopedRefinementBase(baseReference, sourceBasis, input.scope(), input.budget())
            .toJson();
    List<ObjectNode> sourceMapRecords =
        scopedRefinementSchema(
            scopedRefinementSourceMapRecords(inputWire, sourceMaps, verified),
            "ontology-refinement-protected-source-map-v1");
    ObjectNode coverage =
        refinementCoverage(
            inputWire, catalogHash, rawArtifacts.size(), refinementRecords, sourceMaps.size());
    coverage.put("schemaVersion", "ontology-refinement-protected-coverage-v1");
    coverage.put("refinementExecutionComplete", refinementExecutionComplete);
    coverage.put("refinementContractComplete", refinementContractComplete);
    coverage.set("protectedCorrection", protectedReceipt.deepCopy());
    ObjectNode admission = refinementAdmission(inputWire, catalogHash, hash(coverage));
    admission.put("schemaVersion", "ontology-refinement-protected-admission-v1");
    admission.set("protectedCorrection", protectedReceipt.deepCopy());

    ReopenedModulePublication basePublication = inputModules.reopen(baseReference);
    ModuleReceipt baseReceipt = basePublication.receipt();
    ArtifactControls baseControls =
        OntologyPublicationSupport.metadataValue(
            requiredObject(requiredObject(verified, "baseCheckpoint"), "controls"),
            ArtifactControls.class);
    if (!baseReference.equals(basePublication.reference())
        || !matchesCheckpointReceipt(baseReference, baseControls, baseReceipt)
        || !OntologyUsePublicationContract.isCompleteScopedProducer(baseReceipt.moduleVersion())
        || !baseControls.equals(baseReceipt.controls())) {
      throw invalid();
    }
    Map<String, ArtifactReference> upstream = new LinkedHashMap<>();
    baseReceipt.payloadArtifacts().forEach(value -> add(upstream, value));
    priorPublication.receipt().payloadArtifacts().forEach(value -> add(upstream, value));
    InstalledModulePublication installed =
        outputModules.install(
            new ModuleInstallRequest(
                new AnalysisStepModuleAddress(
                    outputRunId,
                    AnalysisStepKey.REPOSITORY_KNOWLEDGE,
                    6,
                    "ontology-catalog-publisher"),
                "v6",
                upstream.values().stream()
                    .sorted(
                        Comparator.comparing((ArtifactReference ref) -> ref.artifactId().value())
                            .thenComparing(ref -> ref.sha256().value()))
                    .toList(),
                controls,
                ModuleCompletionStatus.SUCCEEDED_WITH_GAPS,
                List.of("ONTOLOGY_REFINEMENT_FORMAL_ADMISSION_WITHHELD"),
                List.of(
                        OntologyPublicationSupport.standalonePayload(
                            outputModules,
                            CATALOG_FILE,
                            CATALOG_TYPE,
                            "ontology-refinement-protected-catalog-v1",
                            catalog),
                        OntologyPublicationSupport.jsonlPayload(
                            outputModules,
                            REFINEMENT_FILE,
                            REFINEMENT_TYPE,
                            "ontology-refinement-protected-log-v1",
                            refinementRecords),
                        OntologyPublicationSupport.standalonePayload(
                            outputModules,
                            COVERAGE_FILE,
                            COVERAGE_TYPE,
                            "ontology-refinement-protected-coverage-v1",
                            coverage),
                        OntologyPublicationSupport.jsonlPayload(
                            outputModules,
                            SOURCE_MAP_FILE,
                            SOURCE_MAP_TYPE,
                            "ontology-refinement-protected-source-map-v1",
                            sourceMapRecords),
                        OntologyPublicationSupport.standalonePayload(
                            outputModules,
                            ADMISSION_FILE,
                            ADMISSION_TYPE,
                            "ontology-refinement-protected-admission-v1",
                            admission))
                    .stream()
                    .sorted(
                        Comparator.comparing(
                            org.sourceanalysis.app.artifact.CanonicalModulePayload::fileName))
                    .toList()));
    return new OntologyPublication(catalog, coverage, sourceMaps, admission, installed.reference());
  }

  private static void verifyProtectedPriorCatalog(
      ObjectNode input,
      ObjectNode effective,
      ObjectNode prior,
      OntologyRecordCorrectionPolicy.Target target,
      OntologyRefinementExecutionContext.ScopedProtectedOriginal protectedOriginal,
      OntologyRefinementInput.ReadingResult returnedPatchResult) {
    if (!sameCanonical(requiredObject(input, "sourceBasis"), requiredObject(prior, "sourceBasis"))
        || !sameCanonical(requiredObject(input, "scope"), requiredObject(prior, "scope"))
        || !sameCanonical(
            requiredObject(input, "baseCheckpoint"), requiredObject(prior, "baseCheckpoint"))) {
      throw invalid();
    }
    for (String field :
        List.of(
            "objects",
            "detailLines",
            "relations",
            "actions",
            "rules",
            "measures",
            "metrics",
            "dimensions",
            "effects",
            "processes",
            "issues",
            "isolated",
            "quarantined",
            "decisions",
            "agentDecisions",
            "projectionData")) {
      JsonNode priorValue = prior.get(field);
      JsonNode effectiveValue = effective.get(field);
      if (priorValue == null || effectiveValue == null) {
        if (priorValue != null
            || effectiveValue != null
            || !List.of(
                    "actions",
                    "rules",
                    "measures",
                    "metrics",
                    "dimensions",
                    "effects",
                    "processes",
                    "decisions",
                    "agentDecisions",
                    "projectionData")
                .contains(field)) throw invalid();
      } else if (!sameCanonical(priorValue, effectiveValue)) throw invalid();
    }
    ObjectNode priorMetadata = requiredObject(prior, "metadata").deepCopy();
    ObjectNode effectiveMetadata = requiredObject(effective, "metadata").deepCopy();
    effectiveMetadata.remove("recordCorrectionLoop");
    if (!sameCanonical(priorMetadata, effectiveMetadata)
        || !(requiredObject(effective, "metadata").get("recordCorrectionLoop")
            instanceof ObjectNode)) {
      throw invalid();
    }
    ArrayNode priorDecisions =
        prior.has("modelDecisions")
            ? requiredArray(prior, "modelDecisions")
            : JsonNodeFactory.instance.arrayNode();
    ArrayNode effectiveDecisions = requiredArray(effective, "modelDecisions");
    if (effectiveDecisions.size() != priorDecisions.size() + 1) throw invalid();
    for (int index = 0; index < priorDecisions.size(); index++) {
      if (!sameCanonical(priorDecisions.get(index), effectiveDecisions.get(index))) throw invalid();
    }
    ObjectNode proposal =
        object(effectiveDecisions.get(priorDecisions.size()), "protected PATCH proposal");
    if (!"PATCH".equals(requiredText(proposal, "kind"))
        || !target.category().equals(requiredObject(proposal, "target").path("targetKind").asText())
        || !target.recordKey().equals(requiredObject(proposal, "target").path("targetKey").asText())
        || !"CANDIDATE".equals(requiredText(proposal, "candidateState"))
        || !"NOT_ADOPTED".equals(requiredText(proposal, "adoptionState"))
        || !"NOT_FORMALLY_ADMITTED".equals(requiredText(proposal, "formalState"))
        || !sameCanonical(
            requiredObject(proposal, "patch"),
            requiredObject(returnedPatchResult.toJson(), "response").path("patch"))) {
      throw invalid();
    }
    ArrayNode priorRaw = requiredArray(prior, "rawArtifacts");
    ArrayNode effectiveRaw = requiredArray(effective, "rawArtifacts");
    if (effectiveRaw.size() != priorRaw.size() + 1) throw invalid();
    for (int index = 0; index < priorRaw.size(); index++) {
      if (!sameCanonical(priorRaw.get(index), effectiveRaw.get(index))) throw invalid();
    }
    ObjectNode original = null;
    for (JsonNode candidate : requiredArray(prior, effectiveCategory(target.category()))) {
      if (target.recordKey().equals(candidate.path("key").asText())) {
        if (original != null) throw invalid();
        original = object(candidate, "protected original record");
      }
    }
    ObjectNode originalResponse =
        object(
            protectedOriginal.originalReading().toJson().get("response"), "saved BUILD response");
    ObjectNode responseOriginal =
        exactlyOneResponseRecord(originalResponse, target.category(), target.recordKey());
    if (original == null
        || !target.originalPreimageSha256().equals(hash(responseOriginal))
        || !effectiveRecordContains(original, responseOriginal)) {
      throw invalid();
    }
    ObjectNode originalRaw = null;
    for (JsonNode candidate : priorRaw) {
      if (target.originalTaskKey().equals(candidate.path("taskRef").asText())
          && "ACTUAL_MODEL_RESPONSE_CAPTURED".equals(candidate.path("diagnostic").asText())) {
        if (originalRaw != null) throw invalid();
        originalRaw = object(candidate, "protected original raw");
      }
    }
    if (originalRaw == null
        || !target
            .originalBuildReceipt()
            .rawSha256()
            .equals(
                OntologyPublicationSupport.sha256Hex(
                    requiredText(originalRaw, "rawBytes").getBytes(StandardCharsets.UTF_8)))) {
      throw invalid();
    }
    JsonNode capturedOriginalResponse =
        protectedOriginal.originalReading().toJson().path("response");
    try {
      JsonNode rawResponse =
          OntologyPublicationSupport.json()
              .parseStrictJson(
                  org.sourceanalysis.app.artifact.ImmutableBytes.copyOf(
                      requiredText(originalRaw, "rawBytes").getBytes(StandardCharsets.UTF_8)));
      if (!sameCanonical(rawResponse, capturedOriginalResponse)) throw invalid();
    } catch (RuntimeException invalidRaw) {
      throw invalid();
    }
  }

  /**
   * Publication-time private boundary for the one PATCH about to become a public v6 proposal. A
   * fresh reader deliberately cannot use this private journal; it reopens the public v4/v5 lineage
   * instead.
   */
  private static ImmutableBytes verifyProtectedPatchPublicationBoundary(
      OntologyRecordCorrectionPolicy.Target target,
      PrivateModelJobResultStore resultStore,
      OntologyRefinementInput.ReadingResult returnedPatchResult) {
    ObjectNode returned = returnedPatchResult.toJson();
    String taskKey = requiredText(returned, "taskKey");
    ObjectNode started =
        resultStore.readOntologyStarted(taskKey).orElseThrow(OntologyCatalogPublisher::invalid);
    ObjectNode saved =
        resultStore.readOntologyOutcome(taskKey).orElseThrow(OntologyCatalogPublisher::invalid);
    StructuredModelRawCapture capture =
        resultStore.readOntologyRaw(taskKey).orElseThrow(OntologyCatalogPublisher::invalid);
    ObjectNode metadata = requiredObject(saved, "metadata");
    ObjectNode frozenTask = requiredObject(metadata, "frozenTask");
    ObjectNode request = requiredObject(saved, "request");
    ObjectNode rawReceipt = requiredObject(saved, "rawResponse");
    String inputFingerprint = requiredText(started, "inputFingerprint");
    int round = frozenTask.path("round").asInt(-1);
    OntologyRecordCorrectionPolicy.RoundRecipe recipe =
        round >= 1 && round <= target.recipes().size() ? target.recipes().get(round - 1) : null;
    if (!sameCanonical(saved, returned)
        || !"ontology-refinement-started-v1".equals(requiredText(started, "schemaVersion"))
        || !taskKey.equals(requiredText(started, "taskKey"))
        || !"PATCH".equals(requiredText(started, "kind"))
        || !taskKey.equals(requiredText(saved, "taskKey"))
        || !"PATCH".equals(requiredText(saved, "kind"))
        || !taskKey.equals(requiredText(request, "taskId"))
        || !"PATCH".equals(requiredText(request, "taskKind"))
        || !inputFingerprint.equals(requiredText(metadata, "inputFingerprint"))
        || !metadata.path("requestStarted").asBoolean(false)
        || !metadata.path("requestEnded").asBoolean(false)
        || !metadata.path("structureValid").asBoolean(false)
        || !"PATCH".equals(requiredText(frozenTask, "kind"))
        || !taskKey.equals(requiredText(frozenTask, "taskKey"))
        || !target.category().equals(requiredText(frozenTask, "targetKind"))
        || !target.recordKey().equals(requiredText(frozenTask, "targetKey"))
        || !target.originalPreimageSha256().equals(requiredText(frozenTask, "preimageSha256"))
        || round < 1
        || recipe == null
        || recipe.round() != round
        || !taskKey.equals(protectedPatchTaskKey(target, round))
        || capture.status() != StructuredModelRawCapture.Status.COMPLETE
        || capture.capturedUtf8() == null
        || !capture.status().name().equals(requiredText(metadata, "rawCaptureStatus"))
        || !capture.status().name().equals(requiredText(rawReceipt, "status"))
        || rawReceipt.path("actualBytes").asLong(Long.MIN_VALUE) != capture.actualBytes()
        || rawReceipt.path("retentionLimitBytes").asLong(Long.MIN_VALUE)
            != capture.retentionLimitBytes()) {
      throw invalid();
    }
    ObjectNode actualSourceMap = requiredObject(metadata, "sourceMap").deepCopy();
    JsonNode correctionBinding = actualSourceMap.remove("recordCorrection");
    JsonNode preparedTask = actualSourceMap.remove("refinementTask");
    ObjectNode recipeSourceMap = recipe.sourceMap();
    recipeSourceMap.remove("refinementTask");
    if (!(correctionBinding instanceof ObjectNode correction)
        || !target.stableIdentity().equals(requiredText(correction, "stableIdentity"))
        || correction.path("round").asInt(-1) != round
        || !(preparedTask instanceof ObjectNode)
        || !sameCanonical(preparedTask, frozenTask)
        || !sameCanonical(actualSourceMap, recipeSourceMap)) {
      throw invalid();
    }
    JsonNode response = saved.get("response");
    try {
      JsonNode captured = OntologyPublicationSupport.json().parseStrictJson(capture.capturedUtf8());
      if (!(response instanceof ObjectNode) || !sameCanonical(captured, response)) {
        throw invalid();
      }
    } catch (RuntimeException malformed) {
      throw invalid();
    }
    return capture.capturedUtf8();
  }

  private static String protectedPatchTaskKey(
      OntologyRecordCorrectionPolicy.Target target, int round) {
    if (round < 1 || round > 3) throw invalid();
    return "record-correction-" + target.stableIdentity() + "-r" + round;
  }

  private static ObjectNode exactlyOneResponseRecord(
      ObjectNode response, String category, String key) {
    JsonNode values = response.get(category);
    if (!(values instanceof ArrayNode records)) throw invalid();
    ObjectNode selected = null;
    for (JsonNode value : records) {
      if (value instanceof ObjectNode record && key.equals(record.path("key").asText())) {
        if (selected != null) throw invalid();
        selected = record;
      }
    }
    if (selected == null) throw invalid();
    return selected;
  }

  private static boolean effectiveRecordContains(ObjectNode effective, ObjectNode savedRecord) {
    var fields = savedRecord.fields();
    while (fields.hasNext()) {
      var field = fields.next();
      if (!sameCanonical(effective.get(field.getKey()), field.getValue())) return false;
    }
    return true;
  }

  private static ObjectNode protectedPatchRaw(ArrayNode rawArtifacts, String taskKey) {
    ObjectNode patch = null;
    for (JsonNode value : rawArtifacts) {
      if (taskKey.equals(value.path("taskRef").asText())
          && "ACTUAL_MODEL_RESPONSE_CAPTURED".equals(value.path("diagnostic").asText())) {
        if (patch != null) throw invalid();
        patch = object(value, "protected PATCH raw");
      }
    }
    if (patch == null) throw invalid();
    return patch.deepCopy();
  }

  private static String effectiveCategory(String policyCategory) {
    return "links".equals(policyCategory) ? "relations" : policyCategory;
  }

  private static ObjectNode protectedCorrectionReceipt(
      ObjectNode input,
      OntologyRecordCorrectionPolicy policy,
      OntologyRecordCorrectionPolicy.Target target,
      OntologyRefinementExecutionContext.ScopedProtectedOriginal protectedOriginal,
      ObjectNode patchRaw) {
    OntologyRecordCorrectionPolicy.OriginalBuildReceipt original = target.originalBuildReceipt();
    ObjectNode receipt = JsonNodeFactory.instance.objectNode();
    receipt.put("schemaVersion", "ontology-refinement-protected-receipt-v1");
    receipt.set("baseV4Checkpoint", requiredObject(input, "baseCheckpoint").deepCopy());
    receipt.set(
        "priorV5Checkpoint",
        OntologyPublicationSupport.metadataNode(protectedOriginal.priorV5Checkpoint()));
    receipt.put("sourceBasisKey", policy.sourceBasisKey());
    ObjectNode targetNode = receipt.putObject("target");
    targetNode.put("stableIdentity", target.stableIdentity());
    targetNode.put("originalTaskKey", target.originalTaskKey());
    targetNode.put("category", target.category());
    targetNode.put("recordKey", target.recordKey());
    targetNode.putNull("recordPath");
    targetNode.put("originalPreimageSha256", target.originalPreimageSha256());
    ObjectNode originalNode = receipt.putObject("originalBuild");
    originalNode.put("priorRunId", original.priorRunId());
    originalNode.put("taskKey", original.taskKey());
    originalNode.put("startedSha256", original.startedSha256());
    originalNode.put("inputFingerprint", original.inputFingerprint());
    originalNode.put("outcomeSha256", original.outcomeSha256());
    originalNode.put("rawSha256", original.rawSha256());
    ObjectNode patch = receipt.putObject("patch");
    patch.put("taskKey", requiredText(patchRaw, "taskRef"));
    patch.put("diagnostic", requiredText(patchRaw, "diagnostic"));
    patch.put(
        "rawSha256",
        OntologyPublicationSupport.sha256Hex(
            requiredText(patchRaw, "rawBytes").getBytes(StandardCharsets.UTF_8)));
    patch.put("rawArtifactSha256", hash(patchRaw));
    return receipt;
  }

  private static Map<String, ObjectNode> scopedCanonicalRecords(ObjectNode input) {
    Map<String, ObjectNode> records = new LinkedHashMap<>();
    for (JsonNode value : requiredArray(input, "records")) {
      ObjectNode record = object(value, "refinement record");
      if ("CANONICAL_PUBLICATION".equals(requiredText(record, "sourceKind"))
          && records.putIfAbsent(requiredText(record, "taskRef"), record) != null) {
        throw invalid();
      }
    }
    return records;
  }

  private static Map<String, ObjectNode> scopedCanonicalSourceMaps(ObjectNode input) {
    Map<String, ObjectNode> maps = new LinkedHashMap<>();
    refinementSourceMaps(input)
        .forEach(
            (ref, value) -> {
              if (ref.startsWith("canonical-outcome:")) maps.put(ref, value);
            });
    return maps;
  }

  private static List<ObjectNode> scopedRefinementSchema(List<ObjectNode> rows, String schema) {
    for (ObjectNode row : rows) row.put("schemaVersion", schema);
    return rows;
  }

  private static List<ObjectNode> scopedRefinementSourceMapRecords(
      ObjectNode input, Map<String, ObjectNode> sourceMaps, ObjectNode verified) {
    Map<String, ObjectNode> baseMaps = refinementSourceMaps(verified);
    List<ObjectNode> rows =
        scopedRefinementSchema(
            refinementSourceMapRecords(input, sourceMaps), "ontology-refinement-source-map-v2");
    for (ObjectNode row : rows) {
      if ("SOURCE_MAP".equals(requiredText(row, "recordKind"))) {
        row.put(
            "verificationState",
            sameCanonical(baseMaps.get(requiredText(row, "ref")), requiredObject(row, "value"))
                ? "MATCHES_REOPENED_BASE"
                : "UNVERIFIED");
      }
    }
    return rows;
  }

  /**
   * Publishes the separately addressed v3 second-layer catalog.
   *
   * <p>V3 preserves the v2 checkpoint as an immutable upstream input. It deliberately does not
   * write a synthetic R/C/B result file: the refinement log contains the supplied raw artifacts
   * once, while the catalog stores the applied effective structure without those raw bytes.
   */
  public OntologyPublication publishRefined(
      org.sourceanalysis.app.artifact.AnalysisRunId outputRunId,
      ArtifactControls controls,
      OntologyRefinementInput input,
      OntologyRefinementInput.EffectiveCatalog effectiveCatalog) {
    if (outputRunId == null
        || controls == null
        || input == null
        || effectiveCatalog == null
        || !outputControls.equals(controls)) {
      throw invalid();
    }

    ObjectNode inputWire = input.toJson();
    ModulePublicationReference baseReference = verifyRefinementBase(input, inputWire);
    ObjectNode effective = effectiveCatalog.toJson();
    bindEffectiveCatalog(inputWire, effective);

    ArrayNode rawArtifacts = requiredArray(effective, "rawArtifacts");
    requireRefinementRawArtifactUnion(requiredArray(inputWire, "rawArtifacts"), rawArtifacts);
    ObjectNode catalog = effective.deepCopy();
    catalog.remove("rawArtifacts");
    String catalogHash = hash(catalog);
    List<ObjectNode> refinementRecords = refinementRecords(rawArtifacts, catalog);
    Map<String, ObjectNode> sourceMaps =
        supplementSourceMaps(catalog, refinementSourceMaps(inputWire));
    List<ObjectNode> sourceMapRecords = refinementSourceMapRecords(inputWire, sourceMaps);
    ObjectNode coverage =
        refinementCoverage(
            inputWire, catalogHash, rawArtifacts.size(), refinementRecords, sourceMaps.size());
    ObjectNode admission = refinementAdmission(inputWire, catalogHash, hash(coverage));

    ReopenedModulePublication base = inputModules.reopen(baseReference);
    if (!baseReference.equals(base.reference()) || !"v2".equals(base.receipt().moduleVersion())) {
      throw invalid();
    }
    Map<String, ArtifactReference> upstream = new LinkedHashMap<>();
    base.receipt().payloadArtifacts().forEach(value -> add(upstream, value));

    InstalledModulePublication installed =
        outputModules.install(
            new ModuleInstallRequest(
                new AnalysisStepModuleAddress(
                    outputRunId,
                    AnalysisStepKey.REPOSITORY_KNOWLEDGE,
                    6,
                    "ontology-catalog-publisher"),
                "v3",
                upstream.values().stream()
                    .sorted(
                        Comparator.comparing((ArtifactReference ref) -> ref.artifactId().value())
                            .thenComparing(ref -> ref.sha256().value()))
                    .toList(),
                controls,
                ModuleCompletionStatus.SUCCEEDED_WITH_GAPS,
                List.of("ONTOLOGY_REFINEMENT_FORMAL_ADMISSION_WITHHELD"),
                List.of(
                        OntologyPublicationSupport.standalonePayload(
                            outputModules,
                            CATALOG_FILE,
                            CATALOG_TYPE,
                            REFINEMENT_CATALOG_SCHEMA,
                            catalog),
                        OntologyPublicationSupport.jsonlPayload(
                            outputModules,
                            REFINEMENT_FILE,
                            REFINEMENT_TYPE,
                            REFINEMENT_LOG_SCHEMA,
                            refinementRecords),
                        OntologyPublicationSupport.standalonePayload(
                            outputModules,
                            COVERAGE_FILE,
                            COVERAGE_TYPE,
                            REFINEMENT_COVERAGE_SCHEMA,
                            coverage),
                        OntologyPublicationSupport.jsonlPayload(
                            outputModules,
                            SOURCE_MAP_FILE,
                            SOURCE_MAP_TYPE,
                            REFINEMENT_SOURCE_MAP_SCHEMA,
                            sourceMapRecords),
                        OntologyPublicationSupport.standalonePayload(
                            outputModules,
                            ADMISSION_FILE,
                            ADMISSION_TYPE,
                            REFINEMENT_ADMISSION_SCHEMA,
                            admission))
                    .stream()
                    .sorted(
                        Comparator.comparing(
                            org.sourceanalysis.app.artifact.CanonicalModulePayload::fileName))
                    .toList()));
    return new OntologyPublication(catalog, coverage, sourceMaps, admission, installed.reference());
  }

  /**
   * Publishes v3 from the v2 base freshly verified by {@link OntologyArtifactReader} in this
   * execution.
   *
   * <p>The binding is an additional closed trust boundary, not a receipt supplied by an arbitrary
   * caller. This overload does not reopen v2: it derives the v3 upstream references from the
   * Reader-verified v2 receipt after validating the input and exact owning stores.
   */
  public OntologyPublication publishRefined(
      org.sourceanalysis.app.artifact.AnalysisRunId outputRunId,
      ArtifactControls controls,
      OntologyRefinementInput input,
      OntologyRefinementInput.EffectiveCatalog effectiveCatalog,
      OntologyArtifactReader.VerifiedRefinementBase verifiedRefinementBase) {
    if (outputRunId == null
        || controls == null
        || input == null
        || effectiveCatalog == null
        || !outputControls.equals(controls)) {
      throw invalid();
    }

    ObjectNode inputWire = input.toJson();
    ModuleReceipt baseReceipt = verifyBoundRefinementBase(input, inputWire, verifiedRefinementBase);
    ObjectNode effective = effectiveCatalog.toJson();
    bindEffectiveCatalog(inputWire, effective);

    ArrayNode rawArtifacts = requiredArray(effective, "rawArtifacts");
    requireRefinementRawArtifactUnion(requiredArray(inputWire, "rawArtifacts"), rawArtifacts);
    ObjectNode catalog = effective.deepCopy();
    catalog.remove("rawArtifacts");
    String catalogHash = hash(catalog);
    List<ObjectNode> refinementRecords = refinementRecords(rawArtifacts, catalog);
    Map<String, ObjectNode> sourceMaps =
        supplementSourceMaps(catalog, refinementSourceMaps(inputWire));
    List<ObjectNode> sourceMapRecords = refinementSourceMapRecords(inputWire, sourceMaps);
    ObjectNode coverage =
        refinementCoverage(
            inputWire, catalogHash, rawArtifacts.size(), refinementRecords, sourceMaps.size());
    ObjectNode admission = refinementAdmission(inputWire, catalogHash, hash(coverage));

    Map<String, ArtifactReference> upstream = new LinkedHashMap<>();
    baseReceipt.payloadArtifacts().forEach(value -> add(upstream, value));

    InstalledModulePublication installed =
        outputModules.install(
            new ModuleInstallRequest(
                new AnalysisStepModuleAddress(
                    outputRunId,
                    AnalysisStepKey.REPOSITORY_KNOWLEDGE,
                    6,
                    "ontology-catalog-publisher"),
                "v3",
                upstream.values().stream()
                    .sorted(
                        Comparator.comparing((ArtifactReference ref) -> ref.artifactId().value())
                            .thenComparing(ref -> ref.sha256().value()))
                    .toList(),
                controls,
                ModuleCompletionStatus.SUCCEEDED_WITH_GAPS,
                List.of("ONTOLOGY_REFINEMENT_FORMAL_ADMISSION_WITHHELD"),
                List.of(
                        OntologyPublicationSupport.standalonePayload(
                            outputModules,
                            CATALOG_FILE,
                            CATALOG_TYPE,
                            REFINEMENT_CATALOG_SCHEMA,
                            catalog),
                        OntologyPublicationSupport.jsonlPayload(
                            outputModules,
                            REFINEMENT_FILE,
                            REFINEMENT_TYPE,
                            REFINEMENT_LOG_SCHEMA,
                            refinementRecords),
                        OntologyPublicationSupport.standalonePayload(
                            outputModules,
                            COVERAGE_FILE,
                            COVERAGE_TYPE,
                            REFINEMENT_COVERAGE_SCHEMA,
                            coverage),
                        OntologyPublicationSupport.jsonlPayload(
                            outputModules,
                            SOURCE_MAP_FILE,
                            SOURCE_MAP_TYPE,
                            REFINEMENT_SOURCE_MAP_SCHEMA,
                            sourceMapRecords),
                        OntologyPublicationSupport.standalonePayload(
                            outputModules,
                            ADMISSION_FILE,
                            ADMISSION_TYPE,
                            REFINEMENT_ADMISSION_SCHEMA,
                            admission))
                    .stream()
                    .sorted(
                        Comparator.comparing(
                            org.sourceanalysis.app.artifact.CanonicalModulePayload::fileName))
                    .toList()));
    return new OntologyPublication(catalog, coverage, sourceMaps, admission, installed.reference());
  }

  private ModulePublicationReference verifyRefinementBase(
      OntologyRefinementInput input, ObjectNode inputWire) {
    ModulePublicationReference reference = refinementBaseReference(inputWire);
    SelectedSourceBasis sourceBasis =
        OntologyPublicationSupport.metadataValue(input.sourceBasis(), SelectedSourceBasis.class);
    OntologyArtifactReader.VerifiedRefinementBase base =
        new OntologyArtifactReader(inputModules, inputSteps)
            .openRefinementBase(reference, sourceBasis, input.scope(), input.budget())
            .binding();
    if (!sameCanonical(
            input.sourceBasis(), OntologyPublicationSupport.metadataNode(base.sourceBasis()))
        || !sameCanonical(requiredObject(inputWire, "scope"), input.scope().toJson())
        || !sameCanonical(base.scope().toJson(), input.scope().toJson())
        || !sameCanonical(requiredObject(inputWire, "baseCheckpoint"), base.baseCheckpoint())) {
      throw invalid();
    }
    base.requireCanonicalSourceMaps(inputWire);
    return reference;
  }

  /** Validates the Reader-private same-execution trust object before any v3 installation work. */
  private ModuleReceipt verifyBoundRefinementBase(
      OntologyRefinementInput input,
      ObjectNode inputWire,
      OntologyArtifactReader.VerifiedRefinementBase verifiedRefinementBase) {
    if (verifiedRefinementBase == null
        || !verifiedRefinementBase.isOwnedBy(inputModules, inputSteps)) {
      throw invalid();
    }
    ModulePublicationReference reference = refinementBaseReference(inputWire);
    if (!reference.equals(verifiedRefinementBase.reference())
        || !sameCanonical(
            input.sourceBasis(),
            OntologyPublicationSupport.metadataNode(verifiedRefinementBase.sourceBasis()))
        || !sameCanonical(
            requiredObject(inputWire, "scope"), verifiedRefinementBase.scope().toJson())
        || !sameCanonical(
            requiredObject(inputWire, "baseCheckpoint"), verifiedRefinementBase.baseCheckpoint())) {
      throw invalid();
    }
    verifiedRefinementBase.requireCanonicalSourceMaps(inputWire);

    ModuleReceipt receipt = verifiedRefinementBase.receipt();
    ArtifactControls receiptControls = verifiedRefinementBase.controls();
    if (receipt == null
        || receiptControls == null
        || receipt.controls() == null
        || receiptControls.artifactPolicyRegistryRef() == null
        || !receiptControls.equals(receipt.controls())
        || !receiptControls
            .artifactPolicyRegistryRef()
            .equals(receipt.controls().artifactPolicyRegistryRef())
        || !matchesCheckpointReceipt(reference, receiptControls, receipt)
        || !"v2".equals(receipt.moduleVersion())) {
      throw invalid();
    }
    return receipt;
  }

  private static ModulePublicationReference refinementBaseReference(ObjectNode inputWire) {
    ObjectNode checkpoint = requiredObject(inputWire, "baseCheckpoint");
    ModulePublicationReference reference =
        OntologyPublicationSupport.metadataModuleReference(
            requiredObject(checkpoint, "catalogCheckpoint"));
    if (!(reference.address() instanceof AnalysisStepModuleAddress address)
        || address.analysisStepKey() != AnalysisStepKey.REPOSITORY_KNOWLEDGE
        || address.moduleNumber() != 6
        || !"ontology-catalog-publisher".equals(address.moduleKey())) {
      throw invalid();
    }
    return reference;
  }

  private static void bindEffectiveCatalog(ObjectNode input, ObjectNode effective) {
    ObjectNode inputSourceBasis = requiredObject(input, "sourceBasis");
    ObjectNode inputScope = requiredObject(input, "scope");
    ObjectNode inputCheckpoint = requiredObject(input, "baseCheckpoint");
    if ((effective.has("sourceBasis")
            && !sameCanonical(requiredObject(effective, "sourceBasis"), inputSourceBasis))
        || (effective.has("scope")
            && !sameCanonical(requiredObject(effective, "scope"), inputScope))
        || (effective.has("baseCheckpoint")
            && !sameCanonical(requiredObject(effective, "baseCheckpoint"), inputCheckpoint))) {
      throw invalid();
    }
    effective.set("sourceBasis", inputSourceBasis.deepCopy());
    effective.set("scope", inputScope.deepCopy());
    effective.set("baseCheckpoint", inputCheckpoint.deepCopy());
  }

  /**
   * Keeps program-owned inherited raw captures byte-stable while permitting the owning runtime to
   * carry additional actual captures in the effective catalog.
   *
   * <p>The effective array remains the persisted/logged order. This method only validates the
   * finite union; it does not create, replace, reorder, or otherwise mutate a raw artifact.
   */
  private static void requireRefinementRawArtifactUnion(
      ArrayNode inputRawArtifacts, ArrayNode effectiveRawArtifacts) {
    Map<RefinementRawArtifactIdentity, String> inherited =
        refinementRawArtifactBytes(inputRawArtifacts);
    Set<RefinementRawArtifactIdentity> effectiveIdentities = new LinkedHashSet<>();
    for (JsonNode value : effectiveRawArtifacts) {
      RefinementRawArtifact artifact = RefinementRawArtifact.from(value);
      if (!effectiveIdentities.add(artifact.identity())) throw invalid();
      if (inherited.containsKey(artifact.identity())
          && !inherited.get(artifact.identity()).equals(artifact.rawBytes())) {
        throw invalid();
      }
    }
    if (!effectiveIdentities.containsAll(inherited.keySet())) throw invalid();
  }

  private static Map<RefinementRawArtifactIdentity, String> refinementRawArtifactBytes(
      ArrayNode rawArtifacts) {
    Map<RefinementRawArtifactIdentity, String> values = new LinkedHashMap<>();
    for (JsonNode value : rawArtifacts) {
      RefinementRawArtifact artifact = RefinementRawArtifact.from(value);
      if (values.putIfAbsent(artifact.identity(), artifact.rawBytes()) != null) throw invalid();
    }
    return Map.copyOf(values);
  }

  private record RefinementRawArtifactIdentity(String taskRef, String diagnostic) {}

  private record RefinementRawArtifact(String taskRef, String diagnostic, String rawBytes) {
    private static RefinementRawArtifact from(JsonNode value) {
      ObjectNode rawArtifact = object(value, "refinement raw artifact");
      if (!fieldNames(rawArtifact).equals(Set.of("taskRef", "diagnostic", "rawBytes"))) {
        throw invalid();
      }
      return new RefinementRawArtifact(
          requiredText(rawArtifact, "taskRef"),
          requiredText(rawArtifact, "diagnostic"),
          requiredText(rawArtifact, "rawBytes"));
    }

    private RefinementRawArtifactIdentity identity() {
      return new RefinementRawArtifactIdentity(taskRef, diagnostic);
    }
  }

  private static ObjectNode refinementCoverage(
      ObjectNode input,
      String catalogHash,
      int rawArtifactCount,
      List<ObjectNode> refinementRecords,
      int sourceMapCount) {
    ObjectNode coverage = JsonNodeFactory.instance.objectNode();
    coverage.put("schemaVersion", REFINEMENT_COVERAGE_SCHEMA);
    coverage.set("sourceBasis", requiredObject(input, "sourceBasis").deepCopy());
    coverage.set("scope", requiredObject(input, "scope").deepCopy());
    coverage.set("budget", requiredObject(input, "budget").deepCopy());
    coverage.set("baseCheckpoint", requiredObject(input, "baseCheckpoint").deepCopy());
    coverage.put("inputOrigin", requiredText(input, "inputOrigin"));
    coverage.put("inputSha256", hash(input));
    coverage.put("catalogSha256", catalogHash);
    coverage.put("rawArtifactCount", rawArtifactCount);
    coverage.put("decisionAddressCount", refinementRecords.size() - rawArtifactCount - 1);
    ObjectNode counts = coverage.putObject("counts");
    counts.put("records", requiredArray(input, "records").size());
    counts.put("sourceMaps", sourceMapCount);
    counts.put("rawArtifacts", rawArtifactCount);
    return coverage;
  }

  private static ObjectNode refinementAdmission(
      ObjectNode input, String catalogHash, String coverageHash) {
    ObjectNode admission = JsonNodeFactory.instance.objectNode();
    admission.put("schemaVersion", REFINEMENT_ADMISSION_SCHEMA);
    admission.set("sourceBasis", requiredObject(input, "sourceBasis").deepCopy());
    admission.set("scope", requiredObject(input, "scope").deepCopy());
    admission.set("baseCheckpoint", requiredObject(input, "baseCheckpoint").deepCopy());
    admission.put("catalogSha256", catalogHash);
    admission.put("coverageSha256", coverageHash);
    ObjectNode states = admission.putObject("states");
    states.put("candidate", "PRESENT");
    states.put("adopted", "DECLARED_BY_EFFECTIVE_CATALOG");
    states.put("sourceReviewed", "NOT_ASSERTED");
    states.put("formallyAdmitted", "WITHHELD");
    return admission;
  }

  private static List<ObjectNode> refinementRecords(ArrayNode rawArtifacts, ObjectNode catalog) {
    List<ObjectNode> records = new ArrayList<>();
    ObjectNode header = JsonNodeFactory.instance.objectNode();
    header.put("schemaVersion", REFINEMENT_LOG_SCHEMA);
    header.put("artifactType", REFINEMENT_TYPE);
    header.put("recordKind", "HEADER");
    ObjectNode context = header.putObject("context");
    context.set("sourceBasis", requiredObject(catalog, "sourceBasis").deepCopy());
    context.set("scope", requiredObject(catalog, "scope").deepCopy());
    context.set("baseCheckpoint", requiredObject(catalog, "baseCheckpoint").deepCopy());
    context.put("catalogSha256", hash(catalog));
    context.put("rawArtifactCount", rawArtifacts.size());
    List<ObjectNode> decisionAddresses = decisionAddresses(catalog);
    context.put("decisionAddressCount", decisionAddresses.size());
    records.add(header);
    for (JsonNode rawArtifact : rawArtifacts) {
      if (!(rawArtifact instanceof ObjectNode raw)) throw invalid();
      ObjectNode row = JsonNodeFactory.instance.objectNode();
      row.put("schemaVersion", REFINEMENT_LOG_SCHEMA);
      row.put("artifactType", REFINEMENT_TYPE);
      row.put("recordKind", "RAW_ARTIFACT");
      row.set("rawArtifact", raw.deepCopy());
      row.put("rawArtifactSha256", hash(raw));
      records.add(row);
    }
    records.addAll(decisionAddresses);
    return List.copyOf(records);
  }

  private static List<ObjectNode> decisionAddresses(ObjectNode catalog) {
    List<ObjectNode> rows = new ArrayList<>();
    for (String arrayName : List.of("decisions", "agentDecisions", "modelDecisions")) {
      JsonNode node = catalog.get(arrayName);
      if (node == null) continue;
      if (!(node instanceof ArrayNode decisions)) throw invalid();
      for (int index = 0; index < decisions.size(); index++) {
        JsonNode decision = decisions.get(index);
        ObjectNode row = JsonNodeFactory.instance.objectNode();
        row.put("schemaVersion", REFINEMENT_LOG_SCHEMA);
        row.put("artifactType", REFINEMENT_TYPE);
        row.put("recordKind", "DECISION_ADDRESS");
        row.put("array", arrayName);
        row.put("index", index);
        row.put("decisionSha256", hash(decision));
        rows.add(row);
      }
    }
    return List.copyOf(rows);
  }

  private static Map<String, ObjectNode> refinementSourceMaps(ObjectNode input) {
    Map<String, ObjectNode> values = new LinkedHashMap<>();
    for (JsonNode node : requiredArray(input, "sourceMaps")) {
      ObjectNode entry = object(node, "refinement source map");
      if (!fieldNames(entry).equals(Set.of("ref", "value"))) throw invalid();
      String ref = requiredText(entry, "ref");
      ObjectNode value = requiredObject(entry, "value");
      if (values.putIfAbsent(ref, value.deepCopy()) != null) throw invalid();
    }
    return Map.copyOf(values);
  }

  /**
   * Carries mechanically verified reviewed evidence into the existing source-map artifact without
   * changing its wire schema. The effective catalog has no raw model response here; it retains only
   * the reviewed receipt and the exact source receipts admitted by the typed supplement.
   */
  private static Map<String, ObjectNode> supplementSourceMaps(
      ObjectNode catalog, Map<String, ObjectNode> inherited) {
    Map<String, ObjectNode> merged = new LinkedHashMap<>();
    inherited.forEach((key, value) -> merged.put(key, value.deepCopy()));
    JsonNode projectionData = catalog.get("projectionData");
    if (!(projectionData instanceof ObjectNode projection)
        || projection.get("supplementReviewReceipt") == null) {
      return Map.copyOf(merged);
    }
    ObjectNode reviewReceipt = requiredObject(projection, "supplementReviewReceipt");
    ArrayNode evidence = requiredArray(projection, "supplementEvidenceIndex");
    ObjectNode reviewValue = JsonNodeFactory.instance.objectNode();
    reviewValue.set("reviewedSupplementReceipt", reviewReceipt.deepCopy());
    putSupplementSourceMap(merged, "reviewed-supplement:review-receipt", reviewValue);
    for (JsonNode evidenceNode : evidence) {
      ObjectNode receipt = object(evidenceNode, "reviewed supplement source receipt");
      String basisRef = requiredText(receipt, "basisRef");
      ObjectNode evidenceValue = JsonNodeFactory.instance.objectNode();
      evidenceValue.set("reviewedSupplementSourceReceipt", receipt.deepCopy());
      putSupplementSourceMap(
          merged, "reviewed-supplement:source-receipt:" + basisRef, evidenceValue);
    }
    return Map.copyOf(merged);
  }

  private static void putSupplementSourceMap(
      Map<String, ObjectNode> sourceMaps, String ref, ObjectNode value) {
    if (sourceMaps.putIfAbsent(ref, value) != null) {
      throw invalid();
    }
  }

  private static List<ObjectNode> refinementSourceMapRecords(
      ObjectNode input, Map<String, ObjectNode> sourceMaps) {
    List<ObjectNode> records = new ArrayList<>();
    ObjectNode header = JsonNodeFactory.instance.objectNode();
    header.put("schemaVersion", REFINEMENT_SOURCE_MAP_SCHEMA);
    header.put("artifactType", SOURCE_MAP_TYPE);
    header.put("recordKind", "HEADER");
    ObjectNode context = header.putObject("context");
    context.set("sourceBasis", requiredObject(input, "sourceBasis").deepCopy());
    context.set("scope", requiredObject(input, "scope").deepCopy());
    context.set("baseCheckpoint", requiredObject(input, "baseCheckpoint").deepCopy());
    context.put("sourceMapCount", sourceMaps.size());
    records.add(header);
    sourceMaps.entrySet().stream()
        .sorted(Map.Entry.comparingByKey())
        .forEach(
            entry -> {
              ObjectNode row = JsonNodeFactory.instance.objectNode();
              row.put("schemaVersion", REFINEMENT_SOURCE_MAP_SCHEMA);
              row.put("artifactType", SOURCE_MAP_TYPE);
              row.put("recordKind", "SOURCE_MAP");
              row.put("ref", entry.getKey());
              row.set("value", entry.getValue().deepCopy());
              row.put("valueSha256", hash(entry.getValue()));
              records.add(row);
            });
    return List.copyOf(records);
  }

  private static String hash(JsonNode value) {
    return OntologyPublicationSupport.sha256Hex(
        OntologyPublicationSupport.json().encodeCanonical(value).copyToByteArray());
  }

  private static ObjectNode requiredObject(ObjectNode parent, String field) {
    return object(parent.get(field), field);
  }

  private static ObjectNode object(JsonNode value, String description) {
    if (!(value instanceof ObjectNode object)) throw invalid();
    return object;
  }

  private static ArrayNode requiredArray(ObjectNode parent, String field) {
    JsonNode value = parent.get(field);
    if (!(value instanceof ArrayNode array)) throw invalid();
    return array;
  }

  private static boolean matchesCheckpointReceipt(
      ModulePublicationReference reference, ArtifactControls controls, ModuleReceipt receipt) {
    return receipt != null
        && reference.address().equals(receipt.address())
        && reference.moduleReceiptId().equals(receipt.moduleReceiptId())
        && reference.moduleArtifactRoot().equals(receipt.moduleArtifactRoot())
        && controls.equals(receipt.controls());
  }

  private static boolean matchesEvidenceReceipt(
      AnalysisStepPublicationReference reference, AnalysisStepReceipt receipt) {
    return receipt != null
        && reference.address().equals(receipt.address())
        && reference.analysisStepReceiptId().equals(receipt.analysisStepReceiptId())
        && reference.analysisStepArtifactRoot().equals(receipt.analysisStepArtifactRoot());
  }

  private static ObjectNode reviewedAdmission(
      ObjectNode submitted, OntologyUseCatalogView acceptedView) {
    ObjectNode result = Objects.requireNonNull(submitted, "full review admission").deepCopy();
    JsonNode rendered = acceptedView.toJson().get("admission");
    if (!(rendered instanceof ObjectNode accepted)
        || !(result.get("decision") instanceof ObjectNode decision)) {
      throw invalid();
    }
    JsonNode reviewBasis = accepted.get("reviewBasis");
    JsonNode acceptedRecords = accepted.get("admittedRecordRefs");
    JsonNode acceptedPrograms = accepted.get("admittedProgramIds");
    if (!(reviewBasis instanceof ObjectNode)
        || !(acceptedRecords instanceof ArrayNode)
        || !(acceptedPrograms instanceof ArrayNode)) {
      throw invalid();
    }
    decision.set("reviewBasis", reviewBasis.deepCopy());
    decision.set("admittedRecordRefs", acceptedRecords.deepCopy());
    decision.set("admittedProgramIds", acceptedPrograms.deepCopy());
    return result;
  }

  @Override
  public BusinessProcessPublication publish(ProcessDiscoveryResult result) {
    throw new UnsupportedOperationException(
        "ontology catalog publisher accepts OntologyDiscoveryResult");
  }

  private static Map<String, ObjectNode> checkedUseSourceMaps(OntologyUseCatalogInput input) {
    Map<String, ObjectNode> supplied = input.sourceMaps();
    Map<String, ObjectNode> result = new LinkedHashMap<>();
    for (OntologyUseJobOutcome outcome : input.pairResults().outcomes()) {
      OntologyUsePublishedOutcome compact = OntologyUsePublishedOutcome.from(outcome);
      ObjectNode actual = compact.sourceMap();
      ObjectNode suppliedMap = supplied.get(outcome.taskRef());
      if (actual == null) {
        if (suppliedMap != null) throw invalid();
      } else {
        if (suppliedMap == null || !sameCanonical(actual, suppliedMap)) throw invalid();
        result.put(outcome.taskRef(), actual);
      }
    }
    if (!result.keySet().equals(supplied.keySet())) throw invalid();
    return Map.copyOf(result);
  }

  private static ObjectNode useCatalog(
      OntologyUseCatalogInput input, Map<String, ObjectNode> sourceMaps, String manifestHash) {
    ObjectNode catalog = JsonNodeFactory.instance.objectNode();
    catalog.put("schemaVersion", "ontology-use-catalog-v1");
    catalog.put("sourceKey", input.manifest().sourceKey());
    catalog.put("manifestSha256", manifestHash);
    catalog.set(
        "firstCheckpoint",
        OntologyPublicationSupport.metadataNode(input.context().firstRoundCheckpoint()));
    catalog.put(
        "selectedScopeSha256",
        OntologyCheckpointPublisher.selectionHash(input.selection().selectedUseTaskRefs()));
    catalog.put("publicationState", "CANDIDATE_UNREVIEWED");
    ArrayNode candidates = catalog.putArray("candidateRecords");
    ArrayNode metrics = catalog.putArray("programMetrics");
    ArrayNode proposals = catalog.putArray("proposalRefs");
    ArrayNode failures = catalog.putArray("isolatedFailures");
    List<ObjectNode> candidateValues = new ArrayList<>();
    List<ObjectNode> metricValues = new ArrayList<>();
    List<ObjectNode> proposalValues = new ArrayList<>();
    List<ObjectNode> failureValues = new ArrayList<>();
    for (OntologyUseJobOutcome outcome : input.pairResults().outcomes()) {
      OntologyUsePublishedOutcome compact = OntologyUsePublishedOutcome.from(outcome);
      ObjectNode sourceMap = sourceMaps.get(outcome.taskRef());
      if (compact.response().isEmpty() || sourceMap == null) {
        failureValues.add(isolatedFailure(compact));
        continue;
      }
      String sourceMapHash = OntologyCheckpointPublisher.hash(sourceMap);
      validReferences(compact.validation())
          .forEach(
              ref ->
                  candidateValues.add(
                      candidate(ref, compact.responseFingerprint(), sourceMapHash)));
      metricValues.addAll(programMetrics(compact));
      proposalValues.addAll(proposals(compact));
    }
    candidateValues.sort(
        Comparator.comparing((ObjectNode value) -> value.path("ref").path("taskRef").asText())
            .thenComparing(value -> value.path("ref").path("category").asText())
            .thenComparing(value -> value.path("ref").path("path").asText()));
    metricValues.sort(Comparator.comparing(value -> value.path("programId").asText()));
    proposalValues.sort(
        Comparator.comparing((ObjectNode value) -> value.path("taskRef").asText())
            .thenComparing(value -> value.path("path").asText()));
    failureValues.sort(Comparator.comparing(value -> value.path("taskRef").asText()));
    rejectDuplicate(candidateValues, value -> value.path("ref").toString());
    rejectDuplicate(metricValues, value -> value.path("programId").asText());
    rejectDuplicate(
        proposalValues, value -> value.path("taskRef").asText() + value.path("path").asText());
    candidateValues.forEach(candidates::add);
    metricValues.forEach(metrics::add);
    proposalValues.forEach(proposals::add);
    failureValues.forEach(failures::add);
    return catalog;
  }

  private static ObjectNode candidate(
      OntologyRecordRef ref, String responseFingerprint, String sourceMapSha256) {
    ObjectNode value = JsonNodeFactory.instance.objectNode();
    value.set("ref", ref.toJson());
    value.put("responseFingerprint", responseFingerprint);
    value.put("sourceMapSha256", sourceMapSha256);
    value.put("semanticReviewState", "CANDIDATE_UNREVIEWED");
    value.put("admissionState", "WITHHELD");
    return value;
  }

  private static ObjectNode isolatedFailure(OntologyUsePublishedOutcome outcome) {
    ObjectNode value = JsonNodeFactory.instance.objectNode();
    value.put("taskRef", outcome.taskRef());
    value.putNull("ref");
    ArrayNode codes = value.putArray("diagnosticCodes");
    JsonNode diagnostics = outcome.validation().get("diagnostics");
    if (diagnostics instanceof ArrayNode values) {
      values.forEach(
          item -> {
            JsonNode code = item.get("code");
            if (code != null && code.isTextual() && !code.textValue().isBlank())
              codes.add(code.textValue());
          });
    }
    return value;
  }

  private static List<OntologyRecordRef> validReferences(ObjectNode validation) {
    JsonNode node = validation.get("validReferenceCatalog");
    if (!(node instanceof ArrayNode values)) throw invalid();
    List<OntologyRecordRef> result = new ArrayList<>();
    Set<OntologyRecordRef> seen = new LinkedHashSet<>();
    for (JsonNode item : values) {
      if (!(item instanceof ObjectNode reference)
          || !fieldNames(reference).equals(Set.of("taskRef", "category", "path"))) throw invalid();
      OntologyRecordRef parsed =
          new OntologyRecordRef(
              requiredText(reference, "taskRef"),
              requiredText(reference, "category"),
              requiredText(reference, "path"));
      if (!seen.add(parsed)) throw invalid();
      result.add(parsed);
    }
    return List.copyOf(result);
  }

  private static List<ObjectNode> programMetrics(OntologyUsePublishedOutcome outcome) {
    JsonNode values = outcome.validation().path("derivedOntology").path("metrics");
    if (!values.isArray()) return List.of();
    List<ObjectNode> result = new ArrayList<>();
    for (int index = 0; index < values.size(); index++) {
      if (!(values.get(index) instanceof ObjectNode metric)) throw invalid();
      JsonNode comparisonRef = metric.get("comparisonRef");
      JsonNode family = metric.get("family");
      JsonNode ownerRefs = metric.get("ownerRefs");
      JsonNode operator = metric.get("operator");
      JsonNode measureRefs = metric.get("measureRefs");
      JsonNode boundaries = metric.get("boundaries");
      boolean bindingV2 =
          outcome
              .response()
              .map(
                  response ->
                      "urn:sourceanalysis:ontology-business-binding-response-v2"
                          .equals(response.schemaVersion()))
              .orElse(false);
      JsonNode bindingRef = metric.get("bindingRef");
      if (comparisonRef == null
          || !family.isTextual()
          || !(ownerRefs instanceof ArrayNode)
          || !operator.isTextual()
          || !(measureRefs instanceof ArrayNode)
          || boundaries == null
          || (bindingV2 && !(bindingRef instanceof ObjectNode))) throw invalid();
      ObjectNode value = JsonNodeFactory.instance.objectNode();
      value.put(
          "programId",
          programMetricId(
              outcome.taskRef(), comparisonRef, operator.textValue(), measureRefs, boundaries));
      ObjectNode source = value.putObject("source");
      source.put("taskRef", outcome.taskRef());
      source.put("responseFingerprint", outcome.responseFingerprint());
      source.put("validationPointer", "/derivedOntology/metrics/" + index);
      if (bindingV2) value.set("bindingRef", bindingRef.deepCopy());
      value.set("comparisonRef", comparisonRef.deepCopy());
      value.put("family", family.textValue());
      value.set("ownerRefs", ownerRefs.deepCopy());
      value.put("nature", "ANALYSIS_PROPOSAL");
      value.put("operator", operator.textValue());
      value.set("measureRefs", measureRefs.deepCopy());
      value.set("boundaries", boundaries.deepCopy());
      ObjectNode dependencies = value.putObject("dependencies");
      if (bindingV2) dependencies.set("bindingRef", bindingRef.deepCopy());
      dependencies.set("comparisonRef", comparisonRef.deepCopy());
      dependencies.set("measureRefs", measureRefs.deepCopy());
      dependencies.set("ownerRefs", ownerRefs.deepCopy());
      value.put("semanticReviewState", "CANDIDATE_UNREVIEWED");
      value.put("admissionState", "WITHHELD");
      result.add(value);
    }
    return result;
  }

  private static List<ObjectNode> proposals(OntologyUsePublishedOutcome outcome) {
    if (outcome.kind() != OntologyUseKind.REFERENCE
        && outcome.kind() != OntologyUseKind.BUSINESS_BINDING) return List.of();
    ObjectNode response = outcome.response().orElseThrow().toJson();
    List<ObjectNode> result = new ArrayList<>();
    collectProposalPointers(result, outcome.taskRef(), outcome.kind(), response, "");
    return result;
  }

  private static void collectProposalPointers(
      List<ObjectNode> target,
      String taskRef,
      OntologyUseKind kind,
      JsonNode value,
      String pointer) {
    if (value instanceof ObjectNode object) {
      object
          .fields()
          .forEachRemaining(
              entry -> {
                String next = pointer + "/" + escape(entry.getKey());
                if ("typeCorrespondences".equals(entry.getKey())
                    && entry.getValue() instanceof ObjectNode values) {
                  values
                      .fields()
                      .forEachRemaining(
                          item ->
                              proposal(target, taskRef, kind, next + "/" + escape(item.getKey())));
                } else if ("correctionRequests".equals(entry.getKey())
                    && entry.getValue() instanceof ArrayNode values) {
                  for (int index = 0; index < values.size(); index++)
                    proposal(target, taskRef, kind, next + "/" + index);
                }
                collectProposalPointers(target, taskRef, kind, entry.getValue(), next);
              });
    } else if (value instanceof ArrayNode array) {
      for (int index = 0; index < array.size(); index++) {
        collectProposalPointers(target, taskRef, kind, array.get(index), pointer + "/" + index);
      }
    }
  }

  private static void proposal(
      List<ObjectNode> target, String taskRef, OntologyUseKind kind, String path) {
    ObjectNode value = JsonNodeFactory.instance.objectNode();
    value.put("taskRef", taskRef);
    value.put("kind", kind.name());
    value.put("path", path);
    value.put("applicationState", "PENDING_REVIEW");
    target.add(value);
  }

  private static List<ObjectNode> usePairRecords(
      UseTaskManifest manifest, OntologyUseRoundResultSet pairs, OntologyUseSelection selection) {
    return OntologyCheckpointPublisher.useResultRecords(
        PAIR_RESULTS_TYPE, manifest, pairs, selection.selectedUseTaskRefs(), false);
  }

  private static List<ObjectNode> useSourceMapRecords(
      UseTaskManifest manifest,
      org.sourceanalysis.app.artifact.ModulePublicationReference firstCheckpoint,
      OntologyUseRoundResultSet pairs,
      Map<String, ObjectNode> sourceMaps) {
    List<ObjectNode> records = new ArrayList<>();
    ObjectNode header = JsonNodeFactory.instance.objectNode();
    header.put("schemaVersion", "ontology-use-source-map-v1");
    header.put("artifactType", SOURCE_MAP_TYPE);
    header.put("recordKind", "HEADER");
    ObjectNode context = header.putObject("context");
    context.put("sourceKey", manifest.sourceKey());
    context.put("manifestSha256", OntologyCheckpointPublisher.manifestHash(manifest));
    context.set("firstCheckpoint", OntologyPublicationSupport.metadataNode(firstCheckpoint));
    context.put("outcomeCount", pairs.outcomes().size());
    records.add(header);
    sourceMaps.entrySet().stream()
        .sorted(Map.Entry.comparingByKey())
        .forEach(
            entry -> {
              ObjectNode record = JsonNodeFactory.instance.objectNode();
              record.put("schemaVersion", "ontology-use-source-map-v1");
              record.put("artifactType", SOURCE_MAP_TYPE);
              record.put("recordKind", "SOURCE_MAP");
              record.put("taskRef", entry.getKey());
              record.set("sourceMap", entry.getValue().deepCopy());
              record.put("sourceMapSha256", OntologyCheckpointPublisher.hash(entry.getValue()));
              records.add(record);
            });
    return List.copyOf(records);
  }

  private static ObjectNode useAdmission(
      String catalogHash, String scopeHash, OntologyUseRoundResultSet pairs) {
    ObjectNode document = JsonNodeFactory.instance.objectNode();
    document.put("schemaVersion", "ontology-use-admission-v1");
    document.put("catalogSha256", catalogHash);
    document.put("scopeSha256", scopeHash);
    ObjectNode decision = document.putObject("decision");
    decision.put("contractVersion", "ontology-use-catalog-v1");
    decision.put("responseSetSha256", responseSetHash(pairs));
    decision.put("state", "WITHHELD");
    decision.put("reviewBasis", "UNREVIEWED");
    decision.putArray("admittedRecordRefs");
    decision.putArray("admittedProgramIds");
    return document;
  }

  private static String scopeHash(
      String manifestHash,
      OntologyUseSelection selection,
      org.sourceanalysis.app.artifact.ModulePublicationReference checkpoint) {
    return framedHash(
        "ontology-use-catalog-scope-v1",
        manifestHash.getBytes(StandardCharsets.UTF_8),
        OntologyCheckpointPublisher.selectionHash(selection.selectedUseTaskRefs())
            .getBytes(StandardCharsets.UTF_8),
        OntologyPublicationSupport.json()
            .encodeCanonical(OntologyPublicationSupport.metadataNode(checkpoint))
            .copyToByteArray());
  }

  private static String responseSetHash(OntologyUseRoundResultSet pairs) {
    List<ObjectNode> compact = new ArrayList<>();
    pairs.outcomes().stream()
        .sorted(Comparator.comparing(OntologyUseJobOutcome::taskRef))
        .forEach(outcome -> compact.add(OntologyUsePublishedOutcome.from(outcome).toJson()));
    ArrayNode values = JsonNodeFactory.instance.arrayNode();
    compact.forEach(values::add);
    return OntologyPublicationSupport.sha256Hex(
        OntologyPublicationSupport.json().encodeCanonical(values).copyToByteArray());
  }

  static String programMetricId(
      String taskRef,
      JsonNode comparisonRef,
      String operator,
      JsonNode measureRefs,
      JsonNode boundaries) {
    return "program-metric-"
        + framedHash(
            "ontology-program-metric-v1",
            taskRef.getBytes(StandardCharsets.UTF_8),
            OntologyPublicationSupport.json().encodeCanonical(comparisonRef).copyToByteArray(),
            operator.getBytes(StandardCharsets.UTF_8),
            OntologyPublicationSupport.json().encodeCanonical(measureRefs).copyToByteArray(),
            OntologyPublicationSupport.json().encodeCanonical(boundaries).copyToByteArray());
  }

  private static String framedHash(String domain, byte[]... values) {
    try {
      MessageDigest digest = MessageDigest.getInstance("SHA-256");
      digest.update(frame(domain.getBytes(StandardCharsets.UTF_8)));
      for (byte[] value : values) digest.update(frame(value));
      return java.util.HexFormat.of().formatHex(digest.digest());
    } catch (Exception unavailable) {
      throw new IllegalStateException("SHA-256 is unavailable", unavailable);
    }
  }

  private static byte[] frame(byte[] value) {
    return ByteBuffer.allocate(Long.BYTES + value.length).putLong(value.length).put(value).array();
  }

  private static boolean allContractComplete(OntologyUseRoundResultSet values) {
    return values.outcomes().stream().allMatch(OntologyUseJobOutcome::contractComplete);
  }

  private static Set<String> outcomeRefs(OntologyUseRoundResultSet values) {
    Set<String> result = new LinkedHashSet<>();
    for (OntologyUseJobOutcome outcome : values.outcomes()) {
      if (!result.add(outcome.taskRef())) throw invalid();
    }
    return result;
  }

  private static boolean sameCanonical(JsonNode left, JsonNode right) {
    return left != null
        && right != null
        && OntologyPublicationSupport.json()
            .encodeCanonical(left)
            .equals(OntologyPublicationSupport.json().encodeCanonical(right));
  }

  private static Set<String> fieldNames(ObjectNode value) {
    Set<String> fields = new LinkedHashSet<>();
    value.fieldNames().forEachRemaining(fields::add);
    return fields;
  }

  private static String requiredText(ObjectNode value, String field) {
    JsonNode result = value.get(field);
    if (result == null || !result.isTextual() || result.textValue().isBlank()) throw invalid();
    return result.textValue();
  }

  private static void rejectDuplicate(
      List<ObjectNode> values, java.util.function.Function<ObjectNode, String> key) {
    Set<String> seen = new LinkedHashSet<>();
    for (ObjectNode value : values) if (!seen.add(key.apply(value))) throw invalid();
  }

  private static String escape(String value) {
    return value.replace("~", "~0").replace("/", "~1");
  }

  private static void verifyFrozenFirst(
      OntologyDiscoveryResult result,
      OntologyPublicationContext context,
      OntologySingleCheckpoint first) {
    if (!context.firstRoundCheckpoint().equals(first.checkpoint())
        || !context.evidencePublication().equals(first.evidencePublication())
        || !context.sourceBasis().equals(first.sourceBasis())
        || !Arrays.equals(
            result.manifest().canonicalJson().copyToByteArray(),
            first.manifest().canonicalJson().copyToByteArray())
        || !Arrays.equals(
            OntologyPublicationSupport.canonicalJsonl(
                    OntologyPublicationSupport.singleResultRecords(
                        result.manifest(), result.firstRoundResults()))
                .copyToByteArray(),
            OntologyPublicationSupport.canonicalJsonl(
                    OntologyPublicationSupport.singleResultRecords(
                        first.manifest(), first.results()))
                .copyToByteArray())) {
      throw invalid();
    }
  }

  private static ObjectNode coverage(
      OntologyPublicationContext context,
      OntologySingleCheckpoint first,
      OntologyRoundResultSet pairs,
      String manifestHash) {
    ObjectNode value = JsonNodeFactory.instance.objectNode();
    value.put("schemaVersion", COVERAGE_SCHEMA);
    value.put("metadataSchemaVersion", OntologyPublicationSupport.METADATA_SCHEMA);
    value.set(
        "evidencePublication",
        OntologyPublicationSupport.metadataNode(context.evidencePublication()));
    value.set("sourceBasis", OntologyPublicationSupport.metadataNode(context.sourceBasis()));
    value.set("controls", OntologyPublicationSupport.metadataNode(context.controls()));
    value.put("sourceKey", OntologyPublicationSupport.sourceKeyFor(context.sourceBasis()));
    value.put("manifestSha256", manifestHash);
    ObjectNode counts = value.putObject("counts");
    int fullManifestPairs = first.manifest().pairs().size();
    int selectedPairs = pairs.outcomes().size();
    counts.put("fullManifestSingletons", first.manifest().singletons().size());
    counts.put("selectedSingletons", first.results().outcomes().size());
    counts.put(
        "notSelectedSingletons",
        first.manifest().singletons().size() - first.results().outcomes().size());
    counts.put("firstRoundOutcomes", first.results().outcomes().size());
    counts.put("pairRoundOutcomes", pairs.outcomes().size());
    counts.put("fullManifestPairs", fullManifestPairs);
    counts.put("selectedPairs", selectedPairs);
    counts.put("notSelectedPairs", fullManifestPairs - selectedPairs);
    counts.put(
        "pairContractIncomplete",
        pairs.outcomes().stream().filter(value2 -> !value2.contractComplete()).count());
    value.put(
        "executionComplete", first.results().executionComplete() && pairs.executionComplete());
    value.put(
        "contractComplete",
        OntologyPublicationSupport.allContractComplete(first.results())
            && OntologyPublicationSupport.allContractComplete(pairs));
    value.put("requiredScopeComplete", requiredScopeComplete(first, pairs));
    value.put("modelSemanticState", "CANDIDATE_UNREVIEWED");
    value.put("publicationState", "CANDIDATE_UNREVIEWED");
    value.put("unreviewed", true);
    return value;
  }

  private static boolean requiredScopeComplete(
      OntologySingleCheckpoint first, OntologyRoundResultSet pairs) {
    if (!first.results().executionComplete()
        || !pairs.executionComplete()
        || !OntologyPublicationSupport.allContractComplete(first.results())
        || !OntologyPublicationSupport.allContractComplete(pairs)
        || first.results().outcomes().size() != first.manifest().singletons().size()
        || pairs.outcomes().size() != first.manifest().pairs().size()) {
      return false;
    }

    Set<String> expectedPairRefs = new LinkedHashSet<>();
    first.manifest().pairs().forEach(task -> expectedPairRefs.add(task.taskRef()));
    Set<String> outcomePairRefs = new LinkedHashSet<>();
    for (OntologyJobOutcome outcome : pairs.outcomes()) {
      if (outcome == null || !outcomePairRefs.add(outcome.taskRef())) {
        return false;
      }
    }
    return outcomePairRefs.equals(expectedPairRefs);
  }

  private static ObjectNode admission(
      OntologyAdmissionDecision decision, String catalogHash, String scopeHash) {
    ObjectNode value = JsonNodeFactory.instance.objectNode();
    value.put("schemaVersion", ADMISSION_SCHEMA);
    value.set("admission", decision.toJson());
    value.put("catalogSha256", catalogHash);
    value.put("scopeSha256", scopeHash);
    return value;
  }

  private static List<ObjectNode> pairRecords(
      OntologyTaskManifest manifest, OntologyRoundResultSet pairs) {
    List<ObjectNode> result = new ArrayList<>();
    ObjectNode header = JsonNodeFactory.instance.objectNode();
    header.put("schemaVersion", ROUND_SCHEMA);
    header.put("artifactType", PAIR_RESULTS_TYPE);
    header.put("recordKind", "HEADER");
    header
        .putObject("context")
        .put(
            "manifestSha256",
            OntologyPublicationSupport.sha256Hex(manifest.canonicalJson().copyToByteArray()))
        .put("sourceKey", manifest.sourceKey())
        .put("outcomeCount", pairs.outcomes().size())
        .put("executionComplete", pairs.executionComplete());
    result.add(header);
    for (OntologyJobOutcome outcome : pairs.outcomes()) {
      ObjectNode outcomeJson = outcome.toJson();
      ObjectNode row = JsonNodeFactory.instance.objectNode();
      row.put("schemaVersion", ROUND_SCHEMA);
      row.put("artifactType", PAIR_RESULTS_TYPE);
      row.put("recordKind", "OUTCOME");
      row.set("outcome", outcomeJson);
      row.put(
          "outcomeSha256",
          OntologyPublicationSupport.sha256Hex(
              OntologyPublicationSupport.json().encodeCanonical(outcomeJson).copyToByteArray()));
      result.add(row);
    }
    return List.copyOf(result);
  }

  private static Map<String, ObjectNode> checkedSourceMaps(
      OntologyDiscoveryResult result, OntologySingleCheckpoint first) {
    Set<String> tasks = new LinkedHashSet<>();
    allOutcomes(first.results(), result.pairResults()).forEach(value -> tasks.add(value.taskRef()));
    Map<String, ObjectNode> maps = result.sourceMaps();
    if (!maps.keySet().equals(tasks)) throw invalid();
    return maps;
  }

  private static List<ObjectNode> sourceMapRecords(
      OntologyTaskManifest manifest,
      Map<String, ObjectNode> maps,
      List<OntologyJobOutcome> outcomes) {
    Map<String, OntologyJobOutcome> byTask = new LinkedHashMap<>();
    outcomes.forEach(
        value -> {
          if (byTask.putIfAbsent(value.taskRef(), value) != null) throw invalid();
        });
    List<ObjectNode> result = new ArrayList<>();
    ObjectNode header = JsonNodeFactory.instance.objectNode();
    header.put("schemaVersion", SOURCE_MAP_SCHEMA);
    header.put("artifactType", SOURCE_MAP_TYPE);
    header.put("recordKind", "HEADER");
    header
        .putObject("context")
        .put(
            "manifestSha256",
            OntologyPublicationSupport.sha256Hex(manifest.canonicalJson().copyToByteArray()))
        .put("sourceKey", manifest.sourceKey())
        .put("taskCount", maps.size());
    result.add(header);
    maps.entrySet().stream()
        .sorted(Map.Entry.comparingByKey())
        .forEach(
            entry -> {
              OntologyJobOutcome outcome = byTask.get(entry.getKey());
              if (outcome == null) throw invalid();
              ObjectNode row = JsonNodeFactory.instance.objectNode();
              row.put("schemaVersion", SOURCE_MAP_SCHEMA);
              row.put("artifactType", SOURCE_MAP_TYPE);
              row.put("recordKind", "SOURCE_MAP");
              row.put("taskRef", entry.getKey());
              row.put(
                  "preparedSnapshotSha256",
                  OntologyPublicationSupport.sha256Hex(
                      OntologyPublicationSupport.json()
                          .encodeCanonical(outcome.preparedSnapshot())
                          .copyToByteArray()));
              row.set("sourceMap", entry.getValue().deepCopy());
              result.add(row);
            });
    return List.copyOf(result);
  }

  private static List<OntologyJobOutcome> allOutcomes(
      OntologyRoundResultSet first, OntologyRoundResultSet pairs) {
    List<OntologyJobOutcome> result = new ArrayList<>(first.outcomes());
    result.addAll(pairs.outcomes());
    result.sort(Comparator.comparing(OntologyJobOutcome::taskRef));
    return result;
  }

  private static void add(
      Map<String, ArtifactReference> target,
      org.sourceanalysis.app.artifact.ArtifactDescriptor descriptor) {
    ArtifactReference ref = new ArtifactReference(descriptor.artifactId(), descriptor.sha256());
    target.putIfAbsent(ref.artifactId().value(), ref);
  }

  private static IllegalArgumentException invalid() {
    return new IllegalArgumentException("ontology catalog publication is invalid");
  }
}
