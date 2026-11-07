package org.sourceanalysis.app.analysis.knowledge;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.util.Arrays;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyRoundResultSet;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyProfile;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyRequestFactory;
import org.sourceanalysis.app.analysis.interpretation.ontology.PreparedOntologyUseRequest;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyTaskManifest;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUseJobOutcome;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUseMaterials;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUseScopeSelection;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyTaskPlanner;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUseKind;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUsePublishedOutcome;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUseRoundResultSet;
import org.sourceanalysis.app.analysis.interpretation.ontology.UseTaskManifest;
import org.sourceanalysis.app.artifact.AnalysisRunId;
import org.sourceanalysis.app.artifact.AnalysisStepKey;
import org.sourceanalysis.app.artifact.AnalysisStepModuleAddress;
import org.sourceanalysis.app.artifact.AnalysisStepPublicationReference;
import org.sourceanalysis.app.artifact.ArtifactControls;
import org.sourceanalysis.app.artifact.CanonicalModuleArtifactStore;
import org.sourceanalysis.app.artifact.CanonicalModulePayload;
import org.sourceanalysis.app.artifact.ModuleCompletionStatus;
import org.sourceanalysis.app.artifact.ModuleInstallRequest;
import org.sourceanalysis.app.artifact.ModulePublicationReference;
import org.sourceanalysis.app.runtime.SelectedSourceBasis;

/** Publishes the receipt-last checkpoint for the singleton ontology round. */
public final class OntologyCheckpointPublisher {
  private final CanonicalModuleArtifactStore modules;

  private final String scopedProjectionRule;
  private final String firstLayerValidationPolicy;
  private final boolean semanticPublication;

  public OntologyCheckpointPublisher(CanonicalModuleArtifactStore modules) {
    this(modules, null);
  }

  public OntologyCheckpointPublisher(CanonicalModuleArtifactStore modules, String scopedProjectionRule) {
    this(modules, scopedProjectionRule, null);
  }

  public OntologyCheckpointPublisher(CanonicalModuleArtifactStore modules, String scopedProjectionRule,
      String firstLayerValidationPolicy) {
    this(modules, scopedProjectionRule, firstLayerValidationPolicy, false);
  }

  private OntologyCheckpointPublisher(CanonicalModuleArtifactStore modules,
      String scopedProjectionRule, String firstLayerValidationPolicy, boolean semanticPublication) {
    this.semanticPublication = semanticPublication;
    this.modules = Objects.requireNonNull(modules, "module artifact store");
    new OntologyRequestFactory(scopedProjectionRule, firstLayerValidationPolicy);
    this.scopedProjectionRule = scopedProjectionRule;
    this.firstLayerValidationPolicy = firstLayerValidationPolicy;
  }

  public OntologyCheckpointPublisher withSemanticPublication() {
    return withSemanticPublication(true);
  }

  public OntologyCheckpointPublisher withSemanticPublication(boolean enabled) {
    return new OntologyCheckpointPublisher(modules, scopedProjectionRule,
        firstLayerValidationPolicy, enabled);
  }

  private String publicationSchema(String legacy) {
    return semanticPublication ? OntologyUsePublicationContract.semanticSchema(legacy) : legacy;
  }

  public ModulePublicationReference publishSingles(
      AnalysisRunId run,
      ArtifactControls controls,
      AnalysisStepPublicationReference evidence,
      SelectedSourceBasis sourceBasis,
      OntologyTaskManifest manifest,
      OntologyRoundResultSet results) {
    Objects.requireNonNull(run, "analysis run");
    Objects.requireNonNull(controls, "artifact controls");
    Objects.requireNonNull(evidence, "evidence publication");
    Objects.requireNonNull(sourceBasis, "source basis");
    Objects.requireNonNull(manifest, "ontology task manifest");
    Objects.requireNonNull(results, "ontology round results");
    if (!manifest.sourceKey().equals(OntologyPublicationSupport.sourceKeyFor(sourceBasis))) {
      throw new IllegalArgumentException(
          "ontology manifest source key does not match the selected source basis");
    }
    OntologyPublicationSupport.validateSingles(manifest, results);
    JsonNode parsed = OntologyPublicationSupport.json().parseCanonical(manifest.canonicalJson());
    if (!(parsed instanceof ObjectNode nativeManifest)
        || !Arrays.equals(
            manifest.canonicalJson().copyToByteArray(),
            OntologyPublicationSupport.json()
                .encodeCanonical(manifest.toJson())
                .copyToByteArray())) {
      throw new IllegalArgumentException("ontology task manifest is not frozen canonical content");
    }
    CanonicalModulePayload manifestPayload =
        OntologyPublicationSupport.standalonePayload(
            modules,
            OntologyPublicationSupport.MANIFEST_FILE,
            OntologyPublicationSupport.MANIFEST_TYPE,
            OntologyPublicationSupport.MANIFEST_SCHEMA,
            nativeManifest);
    CanonicalModulePayload resultsPayload =
        OntologyPublicationSupport.jsonlPayload(
            modules,
            OntologyPublicationSupport.RESULTS_FILE,
            OntologyPublicationSupport.RESULTS_TYPE,
            OntologyPublicationSupport.RESULTS_SCHEMA,
            OntologyPublicationSupport.singleResultRecords(manifest, results));
    CanonicalModulePayload coveragePayload =
        OntologyPublicationSupport.standalonePayload(
            modules,
            OntologyPublicationSupport.COVERAGE_FILE,
            OntologyPublicationSupport.COVERAGE_TYPE,
            OntologyPublicationSupport.COVERAGE_SCHEMA,
            OntologyPublicationSupport.coverageDocument(
                evidence, sourceBasis, controls, manifest, results));
    return modules
        .install(
            new ModuleInstallRequest(
                new AnalysisStepModuleAddress(
                    run, AnalysisStepKey.FLOW_INTERPRETATION, 12, "ontology-single-recognizer"),
                "v1",
                List.of(),
                controls,
                ModuleCompletionStatus.SUCCEEDED,
                List.of(),
                List.of(coveragePayload, resultsPayload, manifestPayload)))
        .reference();
  }

  /**
   * Publishes only the finite, compact LOCAL slice of a use-first manifest as the v2 checkpoint.
   * The original private P08 prepared snapshots remain in the model-job journal.
   */
  public ModulePublicationReference publishUses(
      AnalysisRunId run,
      ArtifactControls controls,
      AnalysisStepPublicationReference evidence,
      SelectedSourceBasis sourceBasis,
      UseTaskManifest manifest,
      OntologyUseRoundResultSet results,
      OntologyUseSelection selection) {
    Objects.requireNonNull(run, "analysis run");
    Objects.requireNonNull(controls, "artifact controls");
    Objects.requireNonNull(evidence, "evidence publication");
    Objects.requireNonNull(sourceBasis, "source basis");
    Objects.requireNonNull(manifest, "use manifest");
    Objects.requireNonNull(results, "use round results");
    Objects.requireNonNull(selection, "use selection");
    if (!manifest.sourceKey().equals(OntologyPublicationSupport.sourceKeyFor(sourceBasis))) {
      throw invalid();
    }
    List<UseTaskManifest.Task> selected =
        manifest.expandSelection(selection.oldSingleTaskRefs(), selection.oldPairTaskRefs());
    List<String> expected =
        selected.stream()
            .filter(task -> task.kind() == OntologyUseKind.LOCAL)
            .map(UseTaskManifest.Task::taskRef)
            .sorted()
            .toList();
    if (!selection.oldPairTaskRefs().isEmpty()
        || !expected.equals(selection.selectedUseTaskRefs())
        || !outcomeRefs(results).equals(new LinkedHashSet<>(expected))) {
      throw invalid();
    }
    for (OntologyUseJobOutcome outcome : results.outcomes()) {
      UseTaskManifest.Task task = manifest.task(outcome.taskRef());
      if (task.kind() != OntologyUseKind.LOCAL || task.kind() != outcome.kind()) throw invalid();
    }
    CanonicalModulePayload manifestPayload =
        OntologyPublicationSupport.standalonePayload(
            modules,
            OntologyPublicationSupport.MANIFEST_FILE,
            OntologyPublicationSupport.MANIFEST_TYPE,
            OntologyPublicationSupport.USE_MANIFEST_SCHEMA,
            manifest.toJson());
    CanonicalModulePayload resultsPayload =
        OntologyPublicationSupport.jsonlPayload(
            modules,
            OntologyPublicationSupport.RESULTS_FILE,
            OntologyPublicationSupport.RESULTS_TYPE,
            OntologyPublicationSupport.USE_RESULTS_SCHEMA,
            useResultRecords(
                OntologyPublicationSupport.RESULTS_TYPE,
                manifest,
                results,
                selection.selectedUseTaskRefs(),
                true));
    ObjectNode coverage = useCoverage(evidence, sourceBasis, controls, manifest, results, selection, null);
    CanonicalModulePayload coveragePayload =
        OntologyPublicationSupport.standalonePayload(
            modules,
            OntologyPublicationSupport.COVERAGE_FILE,
            OntologyPublicationSupport.COVERAGE_TYPE,
            OntologyPublicationSupport.USE_COVERAGE_SCHEMA,
            coverage);
    boolean fullyComplete = results.executionComplete() && allContractComplete(results);
    return modules
        .install(
            new ModuleInstallRequest(
                new AnalysisStepModuleAddress(
                    run, AnalysisStepKey.FLOW_INTERPRETATION, 12, "ontology-single-recognizer"),
                "v2",
                List.of(),
                controls,
                fullyComplete
                    ? ModuleCompletionStatus.SUCCEEDED
                    : ModuleCompletionStatus.SUCCEEDED_WITH_GAPS,
                fullyComplete ? List.of() : List.of("ONTOLOGY_USE_EXECUTION_OR_CONTRACT_INCOMPLETE"),
                List.of(coveragePayload, resultsPayload, manifestPayload).stream()
                    .sorted(Comparator.comparing(CanonicalModulePayload::fileName))
                    .toList()))
        .reference();
  }

  public ModulePublicationReference publishScopedLocal(
      AnalysisRunId run, ArtifactControls controls, AnalysisStepPublicationReference evidence,
      SelectedSourceBasis sourceBasis, UseTaskManifest manifest, OntologyUseMaterials materials,
      OntologyUseRoundResultSet results, OntologyUseScopeSelection typedPageSelection,
      List<String> explicitLegacyTaskRefs, List<String> finalTaskRefs, OntologyUseKind readingKind,
      OntologyProfile profile, Map<String, PreparedOntologyUseRequest> preparedByTask) {
    return publishScopedLocal(run, controls, evidence, sourceBasis, manifest, materials, results,
        typedPageSelection, explicitLegacyTaskRefs, finalTaskRefs, readingKind, profile,
        preparedByTask, List.of());
  }

  public ModulePublicationReference publishScopedLocal(
      AnalysisRunId run, ArtifactControls controls, AnalysisStepPublicationReference evidence,
      SelectedSourceBasis sourceBasis, UseTaskManifest manifest, OntologyUseMaterials materials,
      OntologyUseRoundResultSet results, OntologyUseScopeSelection typedPageSelection,
      List<String> explicitLegacyTaskRefs, List<String> finalTaskRefs, OntologyUseKind readingKind,
      OntologyProfile profile, Map<String, PreparedOntologyUseRequest> preparedByTask,
      List<String> affectedTaskRefs) {
    if (semanticPublication && !affectedTaskRefs.isEmpty()) throw invalid();
    Objects.requireNonNull(run); Objects.requireNonNull(controls); Objects.requireNonNull(evidence);
    Objects.requireNonNull(sourceBasis); Objects.requireNonNull(manifest); Objects.requireNonNull(materials);
    Objects.requireNonNull(results); Objects.requireNonNull(typedPageSelection);
    if (readingKind != null && readingKind != OntologyUseKind.LOCAL) throw invalid();
    OntologyPublicationSupport.requireStepIdentity(evidence, 5, "BUSINESS_FLOWS");
    if (!manifest.sourceKey().equals(OntologyPublicationSupport.sourceKeyFor(sourceBasis))) throw invalid();
    OntologyUseScopeSelection actual = OntologyTaskPlanner.selectFrontendUses(
        materials, manifest, Set.copyOf(typedPageSelection.additionalEntryIds()));
    if (!actual.gaps().isEmpty() || !actual.receipt().equals(typedPageSelection.receipt())) throw invalid();
    List<String> restrictions = sortedRefs(explicitLegacyTaskRefs);
    List<String> finalRefs = scopedFinalRefs(manifest, actual.directTaskRefs(), restrictions);
    if (!finalRefs.equals(finalTaskRefs)) throw invalid();
    List<String> eligible = finalRefs.stream().filter(ref -> manifest.task(ref).kind() == OntologyUseKind.LOCAL).toList();
    List<String> stage = affectedTaskRefs.isEmpty() ? eligible : sortedRefs(affectedTaskRefs);
    if (stage.isEmpty() || !eligible.containsAll(stage)
        || (!affectedTaskRefs.isEmpty() && !stage.equals(affectedTaskRefs))
        || !outcomeRefs(results).equals(new LinkedHashSet<>(stage))) throw invalid();
    for (OntologyUseJobOutcome outcome : results.outcomes()) {
      if (outcome.kind() != OntologyUseKind.LOCAL || manifest.task(outcome.taskRef()).kind() != outcome.kind()) throw invalid();
    }
    ObjectNode receipt = actual.receipt();
    String receiptHash = hash(receipt);
    String finalRefsHash = selectionHash(finalRefs);
    Objects.requireNonNull(profile, "profile");
    Objects.requireNonNull(preparedByTask, "prepared requests");
    if (preparedByTask.entrySet().stream().anyMatch(entry -> entry.getKey() == null || entry.getValue() == null)) {
      throw invalid();
    }
    Set<String> preparedRefs = new LinkedHashSet<>();
    OntologyRequestFactory factory = new OntologyRequestFactory(scopedProjectionRule, firstLayerValidationPolicy);
    for (OntologyUseJobOutcome outcome : results.outcomes()) {
      if (outcome.status() == OntologyUseJobOutcome.Status.BLOCKED_BY_DEPENDENCY) {
        // Reopen the denominator-only outcome under its existing strict state contract.
        OntologyUseJobOutcome.fromJson(outcome.toJson());
        if (outcome.preparedSnapshot() != null) throw invalid();
      } else {
        preparedRefs.add(outcome.taskRef());
        PreparedOntologyUseRequest prepared = preparedByTask.get(outcome.taskRef());
        if (prepared == null) throw invalid();
        factory.requireScopedLocalResultBinding(manifest, outcome, prepared, profile,
            receiptHash, finalRefsHash, readingKind);
      }
    }
    if (!preparedByTask.keySet().equals(preparedRefs)) throw invalid();
    JsonNode nativeTree = OntologyPublicationSupport.json().parseStrictJson(manifest.canonicalJson());
    if (!(nativeTree instanceof ObjectNode nativeManifest)) throw invalid();
    ObjectNode carrier = com.fasterxml.jackson.databind.node.JsonNodeFactory.instance.objectNode();
    carrier.put("schemaVersion", publicationSchema("ontology-use-task-manifest-v2"));
    carrier.put("nativeManifestSha256", manifestHash(manifest));
    carrier.set("nativeManifestV1", nativeManifest);
    CanonicalModulePayload manifestPayload = OntologyPublicationSupport.standalonePayload(
        modules, OntologyPublicationSupport.MANIFEST_FILE, OntologyPublicationSupport.MANIFEST_TYPE,
        publicationSchema("ontology-use-task-manifest-v2"), carrier);
    List<ObjectNode> records = new ArrayList<>(useResultRecords(
        OntologyPublicationSupport.RESULTS_TYPE, manifest, results, stage, true));
    for (ObjectNode row : records) {
      row.put("schemaVersion", publicationSchema("ontology-use-round-result-v2"));
      if ("OUTCOME".equals(row.path("recordKind").asText())) row.put("outcomeWireVersion", "ontology-use-published-outcome-v1");
    }
    ObjectNode context = (ObjectNode) records.get(0).get("context");
    context.put("scopeReceiptSha256", receiptHash);
    context.put("operation", "SINGLE");
    if (readingKind == null) context.putNull("readingKind"); else context.put("readingKind", readingKind.name());
    context.putArray("prerequisiteRuns");
    CanonicalModulePayload resultsPayload = OntologyPublicationSupport.jsonlPayload(
        modules, OntologyPublicationSupport.RESULTS_FILE, OntologyPublicationSupport.RESULTS_TYPE,
        publicationSchema("ontology-use-round-result-v2"), records);
    List<OntologyUsePublishedOutcome> published = results.outcomes().stream()
        .map(OntologyUsePublishedOutcome::from).sorted(Comparator.comparing(OntologyUsePublishedOutcome::taskRef)).toList();
    ObjectNode coverage = scopedCoverage(evidence, sourceBasis, controls, manifest, published,
        receipt, restrictions, finalRefs, stage, readingKind);
    coverage.put("schemaVersion", publicationSchema("ontology-use-coverage-v2"));
    if (!affectedTaskRefs.isEmpty()) {
      coverage.put("schemaVersion", "ontology-use-coverage-v3");
      stage.forEach(coverage.with("selectedScope").putArray("affectedTaskRefs")::add);
    }
    CanonicalModulePayload coveragePayload = OntologyPublicationSupport.standalonePayload(
        modules, OntologyPublicationSupport.COVERAGE_FILE, OntologyPublicationSupport.COVERAGE_TYPE,
        affectedTaskRefs.isEmpty() ? publicationSchema("ontology-use-coverage-v2") : "ontology-use-coverage-v3", coverage);
    boolean complete = results.executionComplete() && allContractComplete(results);
    return modules.install(new ModuleInstallRequest(
        new AnalysisStepModuleAddress(run, AnalysisStepKey.FLOW_INTERPRETATION, 12, "ontology-single-recognizer"),
        semanticPublication ? OntologyUsePublicationContract.PRODUCER : affectedTaskRefs.isEmpty() ? "v4" : "v9", List.of(), controls,
        complete ? ModuleCompletionStatus.SUCCEEDED : ModuleCompletionStatus.SUCCEEDED_WITH_GAPS,
        complete ? List.of() : List.of("ONTOLOGY_USE_EXECUTION_OR_CONTRACT_INCOMPLETE"),
        List.of(coveragePayload, resultsPayload, manifestPayload))).reference();
  }

  static List<String> sortedRefs(List<String> refs) {
    Objects.requireNonNull(refs);
    java.util.TreeSet<String> sorted = new java.util.TreeSet<>();
    for (String ref : refs) if (ref == null || ref.isBlank() || !sorted.add(ref)) throw invalid();
    return List.copyOf(sorted);
  }

  static List<String> scopedFinalRefs(UseTaskManifest manifest, List<String> direct, List<String> restrictions) {
    Set<String> allowed = restrictions.isEmpty() ? null : manifest.expandLegacyRoots(restrictions).stream()
        .map(UseTaskManifest.Task::taskRef).collect(java.util.stream.Collectors.toSet());
    java.util.TreeSet<String> refs = new java.util.TreeSet<>();
    java.util.ArrayDeque<String> queue = new java.util.ArrayDeque<>();
    for (String ref : direct) if (allowed == null || allowed.contains(ref)) {
      manifest.task(ref); if (refs.add(ref)) queue.add(ref);
    }
    while (!queue.isEmpty()) for (String ref : manifest.task(queue.removeFirst()).dependencyTaskRefs()) {
      if (refs.add(ref)) queue.add(ref);
    }
    return List.copyOf(refs);
  }

  static ObjectNode scopedCoverage(Object evidence, SelectedSourceBasis basis, ArtifactControls controls,
      UseTaskManifest manifest, List<OntologyUsePublishedOutcome> outcomes, ObjectNode receipt,
      List<String> restrictions, List<String> finalRefs, List<String> stage, OntologyUseKind kind) {
    ObjectNode value = useCoverageForPublished(evidence, basis, controls, manifest, outcomes,
        new OntologyUseSelection(List.of(), List.of(), stage), null);
    value.put("schemaVersion", "ontology-use-coverage-v2");
    ObjectNode scope = value.putObject("selectedScope");
    scope.put("mode", "FRONTEND_REGISTERED");
    scope.set("receipt", receipt.deepCopy());
    scope.put("scopeReceiptSha256", hash(receipt));
    restrictions.forEach(scope.putArray("explicitLegacyTaskRefs")::add);
    finalRefs.forEach(scope.putArray("finalTaskRefs")::add);
    scope.put("finalTaskRefsSha256", selectionHash(finalRefs));
    stage.forEach(scope.putArray("stageTaskRefs")::add);
    scope.put("stageTaskRefsSha256", selectionHash(stage));
    if (outcomes.stream().anyMatch(outcome -> outcome.status() != OntologyUseJobOutcome.Status.SUCCEEDED
        && outcome.status() != OntologyUseJobOutcome.Status.REUSED)) value.put("requiredScopeComplete", false);
    value.put("operation", "SINGLE");
    if (kind == null) value.putNull("readingKind"); else value.put("readingKind", kind.name());
    value.putArray("prerequisiteRuns");
    return value;
  }

  static List<ObjectNode> useResultRecords(
      String artifactType,
      UseTaskManifest manifest,
      OntologyUseRoundResultSet results,
      List<String> selectedTaskRefs,
      boolean inlineSourceMaps) {
    List<OntologyUseJobOutcome> ordered = new ArrayList<>(results.outcomes());
    ordered.sort(Comparator.comparing(OntologyUseJobOutcome::taskRef));
    ObjectNode header = com.fasterxml.jackson.databind.node.JsonNodeFactory.instance.objectNode();
    header.put("schemaVersion", OntologyPublicationSupport.USE_RESULTS_SCHEMA);
    header.put("artifactType", artifactType);
    header.put("recordKind", "HEADER");
    ObjectNode context = header.putObject("context");
    context.put("sourceKey", manifest.sourceKey());
    context.put("manifestSha256", manifestHash(manifest));
    com.fasterxml.jackson.databind.node.ArrayNode refs = context.putArray("selectedTaskRefs");
    selectedTaskRefs.forEach(refs::add);
    context.put("outcomeCount", ordered.size());
    context.put("executionComplete", results.executionComplete());
    List<ObjectNode> records = new ArrayList<>();
    records.add(header);
    for (OntologyUseJobOutcome value : ordered) {
      OntologyUsePublishedOutcome outcome = OntologyUsePublishedOutcome.from(value);
      ObjectNode json = outcome.toJson();
      ObjectNode record = com.fasterxml.jackson.databind.node.JsonNodeFactory.instance.objectNode();
      record.put("schemaVersion", OntologyPublicationSupport.USE_RESULTS_SCHEMA);
      record.put("artifactType", artifactType);
      record.put("recordKind", "OUTCOME");
      record.set("outcome", json);
      record.put("outcomeSha256", hash(json));
      ObjectNode sourceMap = outcome.sourceMap();
      if (sourceMap == null) record.putNull("sourceMapSha256");
      else record.put("sourceMapSha256", hash(sourceMap));
      if (inlineSourceMaps) {
        if (sourceMap == null) record.putNull("sourceMap");
        else record.set("sourceMap", sourceMap);
      }
      records.add(record);
    }
    return List.copyOf(records);
  }

  static ObjectNode useCoverage(
      Object evidence,
      SelectedSourceBasis sourceBasis,
      ArtifactControls controls,
      UseTaskManifest manifest,
      OntologyUseRoundResultSet results,
      OntologyUseSelection selection,
      ModulePublicationReference firstCheckpoint) {
    ObjectNode value = com.fasterxml.jackson.databind.node.JsonNodeFactory.instance.objectNode();
    value.put("schemaVersion", OntologyPublicationSupport.USE_COVERAGE_SCHEMA);
    value.put("metadataSchemaVersion", OntologyPublicationSupport.METADATA_SCHEMA);
    value.set("evidencePublication", OntologyPublicationSupport.metadataNode(evidence));
    value.set("sourceBasis", OntologyPublicationSupport.metadataNode(sourceBasis));
    value.set("controls", OntologyPublicationSupport.metadataNode(controls));
    value.put("sourceKey", manifest.sourceKey());
    value.put("manifestSha256", manifestHash(manifest));
    ObjectNode scope = value.putObject("selectedScope");
    scope.set("oldTaskRefs", selection.oldTaskRefsJson());
    com.fasterxml.jackson.databind.node.ArrayNode expanded = scope.putArray("expandedTaskRefs");
    selection.selectedUseTaskRefs().forEach(expanded::add);
    scope.put("expandedSelectionSha256", selectionHash(selection.selectedUseTaskRefs()));
    ObjectNode counts = value.putObject("counts");
    long planned = manifest.tasks().stream().filter(task -> task.kind() == OntologyUseKind.LOCAL).count();
    counts.put("plannedInManifest", planned);
    counts.put("selected", selection.selectedUseTaskRefs().size());
    counts.put("outcomes", results.outcomes().size());
    counts.put("started", results.outcomes().stream().filter(value2 -> value2.completeMetadata().path("requestStarted").asBoolean(false)).count());
    counts.put("completed", results.outcomes().stream().filter(value2 -> value2.completeMetadata().path("requestEnded").asBoolean(false)).count());
    counts.put("reused", results.outcomes().stream().filter(value2 -> value2.status() == OntologyUseJobOutcome.Status.REUSED).count());
    counts.put("blocked", results.outcomes().stream().filter(value2 -> value2.status() == OntologyUseJobOutcome.Status.BLOCKED_BY_DEPENDENCY).count());
    counts.put("failed", results.outcomes().stream().filter(value2 -> value2.status() != OntologyUseJobOutcome.Status.SUCCEEDED && value2.status() != OntologyUseJobOutcome.Status.REUSED && value2.status() != OntologyUseJobOutcome.Status.BLOCKED_BY_DEPENDENCY).count());
    value.put("executionComplete", results.executionComplete());
    value.put("contractComplete", allContractComplete(results));
    value.put("requiredScopeComplete", requiredScopeComplete(manifest, results, selection));
    value.put("semanticReviewState", "CANDIDATE_UNREVIEWED");
    value.put("publicationState", "CANDIDATE_UNREVIEWED");
    value.put("unreviewed", true);
    if (firstCheckpoint == null) value.putNull("firstCheckpoint");
    else value.set("firstCheckpoint", OntologyPublicationSupport.metadataNode(firstCheckpoint));
    return value;
  }

  static ObjectNode useCoverageForPublished(
      Object evidence,
      SelectedSourceBasis sourceBasis,
      ArtifactControls controls,
      UseTaskManifest manifest,
      List<OntologyUsePublishedOutcome> outcomes,
      OntologyUseSelection selection,
      ModulePublicationReference firstCheckpoint) {
    ObjectNode value = com.fasterxml.jackson.databind.node.JsonNodeFactory.instance.objectNode();
    value.put("schemaVersion", OntologyPublicationSupport.USE_COVERAGE_SCHEMA);
    value.put("metadataSchemaVersion", OntologyPublicationSupport.METADATA_SCHEMA);
    value.set("evidencePublication", OntologyPublicationSupport.metadataNode(evidence));
    value.set("sourceBasis", OntologyPublicationSupport.metadataNode(sourceBasis));
    value.set("controls", OntologyPublicationSupport.metadataNode(controls));
    value.put("sourceKey", manifest.sourceKey());
    value.put("manifestSha256", manifestHash(manifest));
    ObjectNode scope = value.putObject("selectedScope");
    scope.set("oldTaskRefs", selection.oldTaskRefsJson());
    com.fasterxml.jackson.databind.node.ArrayNode expanded = scope.putArray("expandedTaskRefs");
    selection.selectedUseTaskRefs().forEach(expanded::add);
    scope.put("expandedSelectionSha256", selectionHash(selection.selectedUseTaskRefs()));
    ObjectNode counts = value.putObject("counts");
    long planned = manifest.tasks().stream().filter(task -> task.kind() == OntologyUseKind.LOCAL).count();
    counts.put("plannedInManifest", planned);
    counts.put("selected", selection.selectedUseTaskRefs().size());
    counts.put("outcomes", outcomes.size());
    counts.put("started", outcomes.stream().filter(value2 -> value2.completeMetadata().path("requestStarted").asBoolean(false)).count());
    counts.put("completed", outcomes.stream().filter(value2 -> value2.completeMetadata().path("requestEnded").asBoolean(false)).count());
    counts.put("reused", outcomes.stream().filter(value2 -> value2.status() == OntologyUseJobOutcome.Status.REUSED).count());
    counts.put("blocked", outcomes.stream().filter(value2 -> value2.status() == OntologyUseJobOutcome.Status.BLOCKED_BY_DEPENDENCY).count());
    counts.put("failed", outcomes.stream().filter(value2 -> value2.status() != OntologyUseJobOutcome.Status.SUCCEEDED && value2.status() != OntologyUseJobOutcome.Status.REUSED && value2.status() != OntologyUseJobOutcome.Status.BLOCKED_BY_DEPENDENCY).count());
    boolean executionComplete = outcomes.stream().noneMatch(value2 -> value2.status() == OntologyUseJobOutcome.Status.UNCERTAIN_STARTED);
    boolean contractComplete = outcomes.stream().allMatch(OntologyUsePublishedOutcome::contractComplete);
    value.put("executionComplete", executionComplete);
    value.put("contractComplete", contractComplete);
    List<String> allLocal =
        manifest.tasks().stream()
            .filter(task -> task.kind() == OntologyUseKind.LOCAL)
            .map(UseTaskManifest.Task::taskRef)
            .sorted()
            .toList();
    value.put(
        "requiredScopeComplete",
        allLocal.equals(selection.selectedUseTaskRefs()) && executionComplete && contractComplete);
    value.put("semanticReviewState", "CANDIDATE_UNREVIEWED");
    value.put("publicationState", "CANDIDATE_UNREVIEWED");
    value.put("unreviewed", true);
    if (firstCheckpoint == null) value.putNull("firstCheckpoint");
    else value.set("firstCheckpoint", OntologyPublicationSupport.metadataNode(firstCheckpoint));
    return value;
  }

  static boolean allContractComplete(OntologyUseRoundResultSet results) {
    return results.outcomes().stream().allMatch(OntologyUseJobOutcome::contractComplete);
  }

  static String manifestHash(UseTaskManifest manifest) {
    return manifest.canonicalSha256();
  }

  static String selectionHash(List<String> refs) {
    com.fasterxml.jackson.databind.node.ArrayNode array =
        com.fasterxml.jackson.databind.node.JsonNodeFactory.instance.arrayNode();
    refs.forEach(array::add);
    return OntologyPublicationSupport.sha256Hex(
        OntologyPublicationSupport.json().encodeCanonical(array).copyToByteArray());
  }

  static String hash(ObjectNode value) {
    return OntologyPublicationSupport.sha256Hex(
        OntologyPublicationSupport.json().encodeCanonical(value).copyToByteArray());
  }

  private static boolean requiredScopeComplete(
      UseTaskManifest manifest, OntologyUseRoundResultSet results, OntologyUseSelection selection) {
    List<String> allLocal =
        manifest.tasks().stream()
            .filter(task -> task.kind() == OntologyUseKind.LOCAL)
            .map(UseTaskManifest.Task::taskRef)
            .sorted()
            .toList();
    return allLocal.equals(selection.selectedUseTaskRefs())
        && results.executionComplete()
        && allContractComplete(results);
  }

  private static Set<String> outcomeRefs(OntologyUseRoundResultSet results) {
    LinkedHashSet<String> values = new LinkedHashSet<>();
    for (OntologyUseJobOutcome outcome : results.outcomes()) {
      if (!values.add(outcome.taskRef())) throw invalid();
    }
    return values;
  }

  private static IllegalArgumentException invalid() {
    return new IllegalArgumentException("ontology use checkpoint publication is invalid");
  }
}
