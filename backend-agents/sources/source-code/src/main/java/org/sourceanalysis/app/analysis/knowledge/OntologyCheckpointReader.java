package org.sourceanalysis.app.analysis.knowledge;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyJobOutcome;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyRoundResultSet;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyTaskManifest;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUseKind;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUsePublishedOutcome;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUseRequestAssembler;
import org.sourceanalysis.app.analysis.interpretation.ontology.UseTaskManifest;
import org.sourceanalysis.app.artifact.AnalysisStepPublicationReference;
import org.sourceanalysis.app.artifact.AnalysisStepReceipt;
import org.sourceanalysis.app.artifact.ArtifactControls;
import org.sourceanalysis.app.artifact.CanonicalAnalysisStepArtifactStore;
import org.sourceanalysis.app.artifact.CanonicalModuleArtifactStore;
import org.sourceanalysis.app.artifact.ImmutableBytes;
import org.sourceanalysis.app.artifact.ModuleCompletionStatus;
import org.sourceanalysis.app.artifact.ModulePublicationReference;
import org.sourceanalysis.app.artifact.ModuleReceipt;
import org.sourceanalysis.app.artifact.ReopenedAnalysisStepPublication;
import org.sourceanalysis.app.artifact.ReopenedModulePublication;
import org.sourceanalysis.app.artifact.VerifiedCanonicalPayload;
import org.sourceanalysis.app.runtime.SelectedSourceBasis;

/**
 * Fresh-reopens and verifies the singleton ontology checkpoint and its Step 05 evidence context.
 */
public final class OntologyCheckpointReader {
  private final CanonicalModuleArtifactStore modules;
  private final CanonicalAnalysisStepArtifactStore steps;
  private final org.sourceanalysis.app.analysis.inventory.VerifiedSourceTextReader sourceReader;
  private final ScopedProjectionVerifier projectionVerifier;

  /** Authenticates one scoped publication against its persisted run and frozen rule. */
  @FunctionalInterface
  public interface ScopedProjectionVerifier {
    void verify(ModulePublicationReference checkpoint, SelectedSourceBasis sourceBasis,
        UseTaskManifest manifest, OntologyVerifiedScopedSelection selection,
        List<OntologyUsePublishedOutcome> outcomes);
  }

  public OntologyCheckpointReader(
      CanonicalModuleArtifactStore modules, CanonicalAnalysisStepArtifactStore steps) {
    this(modules, steps, null);
  }

  public OntologyCheckpointReader(
      CanonicalModuleArtifactStore modules, CanonicalAnalysisStepArtifactStore steps,
      org.sourceanalysis.app.analysis.inventory.VerifiedSourceTextReader sourceReader) {
    this(modules, steps, sourceReader, null);
  }

  public OntologyCheckpointReader(
      CanonicalModuleArtifactStore modules, CanonicalAnalysisStepArtifactStore steps,
      org.sourceanalysis.app.analysis.inventory.VerifiedSourceTextReader sourceReader,
      ScopedProjectionVerifier projectionVerifier) {
    this.modules = Objects.requireNonNull(modules, "module artifact store");
    this.steps = Objects.requireNonNull(steps, "analysis step artifact store");
    this.sourceReader = sourceReader;
    this.projectionVerifier = projectionVerifier;
  }

  private void verifyScopedProjection(ModulePublicationReference checkpoint, SelectedSourceBasis basis,
      UseTaskManifest manifest, OntologyVerifiedScopedSelection selection,
      List<OntologyUsePublishedOutcome> outcomes) {
    if (projectionVerifier != null && selection != null) {
      projectionVerifier.verify(checkpoint, basis, manifest, selection, List.copyOf(outcomes));
      return;
    }
    for (OntologyUsePublishedOutcome outcome : outcomes) {
      ObjectNode map = outcome.sourceMap();
      if (map != null && (map.has("projectionReceipt") || map.has("projectionReceiptSha256")))
        throw invalidUse();
    }
  }

  public void verifyScopedEvidence(
      AnalysisStepPublicationReference evidence, SelectedSourceBasis sourceBasis) {
    Objects.requireNonNull(evidence, "evidence publication");
    Objects.requireNonNull(sourceBasis, "source basis");
    OntologyPublicationSupport.requireStepIdentity(evidence, 5, "BUSINESS_FLOWS");
    ReopenedAnalysisStepPublication reopened = steps.reopen(evidence);
    if (!evidence.equals(reopened.reference())) throw invalidUse();
    verifiedEvidenceReceipt(evidence, reopened.receipt());
    verifyEvidenceBasis(reopened, sourceBasis);
  }

  public OntologySingleCheckpoint reopenSingles(
      ModulePublicationReference checkpoint, SelectedSourceBasis sourceBasis) {
    Objects.requireNonNull(checkpoint, "checkpoint");
    Objects.requireNonNull(sourceBasis, "source basis");
    OntologyPublicationSupport.requireStepIdentity(
        checkpoint.address(), 12, "ontology-single-recognizer");
    ReopenedModulePublication reopened = modules.reopen(checkpoint);
    if (!checkpoint.equals(reopened.reference())
        || !checkpoint.address().equals(reopened.receipt().address())
        || !"v1".equals(reopened.receipt().moduleVersion())
        || reopened.receipt().status() != ModuleCompletionStatus.SUCCEEDED
        || !reopened.receipt().gapRefs().isEmpty()) {
      throw invalid();
    }
    Map<String, VerifiedCanonicalPayload> payloads = payloads(reopened.payloads());
    ObjectNode manifestDocument =
        OntologyPublicationSupport.standaloneDocument(
            required(payloads, OntologyPublicationSupport.MANIFEST_FILE),
            OntologyPublicationSupport.MANIFEST_FILE,
            OntologyPublicationSupport.MANIFEST_TYPE,
            OntologyPublicationSupport.MANIFEST_SCHEMA);
    ObjectNode nativeManifest = manifestDocument.deepCopy();
    nativeManifest.remove("artifactType");
    nativeManifest.remove("artifactId");
    OntologyTaskManifest manifest =
        OntologyTaskManifest.reopen(
            OntologyPublicationSupport.json().encodeCanonical(nativeManifest));
    if (!Arrays.equals(
        manifest.canonicalJson().copyToByteArray(),
        OntologyPublicationSupport.json().encodeCanonical(nativeManifest).copyToByteArray())) {
      throw invalid();
    }
    VerifiedCanonicalPayload resultPayload =
        required(payloads, OntologyPublicationSupport.RESULTS_FILE);
    if (!OntologyPublicationSupport.RESULTS_TYPE.equals(resultPayload.descriptor().artifactType())
        || !OntologyPublicationSupport.RESULTS_SCHEMA.equals(
            resultPayload.descriptor().schemaVersion())) {
      throw invalid();
    }
    OntologyRoundResultSet results = parseResults(resultPayload.canonicalUtf8(), manifest);
    ObjectNode coverage =
        OntologyPublicationSupport.standaloneDocument(
            required(payloads, OntologyPublicationSupport.COVERAGE_FILE),
            OntologyPublicationSupport.COVERAGE_FILE,
            OntologyPublicationSupport.COVERAGE_TYPE,
            OntologyPublicationSupport.COVERAGE_SCHEMA);
    OntologyPublicationSupport.requireCoverageShape(coverage);
    AnalysisStepPublicationReference evidence =
        OntologyPublicationSupport.metadataValue(
            object(coverage, "evidencePublication"), AnalysisStepPublicationReference.class);
    SelectedSourceBasis storedBasis =
        OntologyPublicationSupport.metadataValue(
            object(coverage, "sourceBasis"), SelectedSourceBasis.class);
    ArtifactControls storedControls =
        OntologyPublicationSupport.metadataValue(
            object(coverage, "controls"), ArtifactControls.class);
    if (!storedBasis.equals(sourceBasis)
        || !object(coverage, "sourceBasis")
            .equals(OntologyPublicationSupport.metadataNode(sourceBasis))
        || !storedControls.equals(reopened.receipt().controls())
        || !manifest.sourceKey().equals(OntologyPublicationSupport.sourceKeyFor(sourceBasis))) {
      throw invalid();
    }
    ObjectNode expectedCoverage =
        OntologyPublicationSupport.coverageDocument(
            evidence, sourceBasis, storedControls, manifest, results);
    ObjectNode actualCoverage = coverage.deepCopy();
    actualCoverage.remove("artifactId");
    actualCoverage.remove("artifactType");
    if (!Arrays.equals(
        OntologyPublicationSupport.json().encodeCanonical(actualCoverage).copyToByteArray(),
        OntologyPublicationSupport.json().encodeCanonical(expectedCoverage).copyToByteArray())) {
      throw invalid();
    }
    OntologyPublicationSupport.requireStepIdentity(evidence, 5, "BUSINESS_FLOWS");
    ReopenedAnalysisStepPublication reopenedEvidence = steps.reopen(evidence);
    if (!evidence.equals(reopenedEvidence.reference())
        || !frozenEvidenceControls(manifest, reopenedEvidence.receipt().controls())) {
      throw invalid();
    }
    return new OntologySingleCheckpoint(
        manifest, results, evidence, sourceBasis, checkpoint, storedControls);
  }

  /** Fresh-reopens only the compact v2 LOCAL checkpoint; v1 remains on {@link #reopenSingles}. */
  public OntologyUseCheckpoint reopenUses(
      ModulePublicationReference checkpoint, SelectedSourceBasis sourceBasis) {
    Objects.requireNonNull(checkpoint, "checkpoint");
    Objects.requireNonNull(sourceBasis, "source basis");
    OntologyPublicationSupport.requireStepIdentity(
        checkpoint.address(), 12, "ontology-single-recognizer");
    ReopenedModulePublication reopened = modules.reopen(checkpoint);
    if (OntologyUsePublicationContract.isScopedProducer(reopened.receipt().moduleVersion())) {
      return reopenScopedLocal(checkpoint, sourceBasis, reopened);
    }
    if (!checkpoint.equals(reopened.reference())
        || !checkpoint.address().equals(reopened.receipt().address())
        || !checkpoint.moduleReceiptId().equals(reopened.receipt().moduleReceiptId())
        || !checkpoint.moduleArtifactRoot().equals(reopened.receipt().moduleArtifactRoot())
        || !"v2".equals(reopened.receipt().moduleVersion())
        || (reopened.receipt().status() != ModuleCompletionStatus.SUCCEEDED
            && reopened.receipt().status() != ModuleCompletionStatus.SUCCEEDED_WITH_GAPS)) {
      throw invalidUse();
    }
    Map<String, VerifiedCanonicalPayload> payloads = payloads(reopened.payloads());
    UseTaskManifest manifest =
        OntologyPublicationSupport.useManifest(
            required(payloads, OntologyPublicationSupport.MANIFEST_FILE));
    if (!manifest.sourceKey().equals(OntologyPublicationSupport.sourceKeyFor(sourceBasis))) {
      throw invalidUse();
    }
    VerifiedCanonicalPayload resultsPayload = required(payloads, OntologyPublicationSupport.RESULTS_FILE);
    if (!OntologyPublicationSupport.RESULTS_TYPE.equals(resultsPayload.descriptor().artifactType())
        || !OntologyPublicationSupport.USE_RESULTS_SCHEMA.equals(
            resultsPayload.descriptor().schemaVersion())) {
      throw invalidUse();
    }
    List<ObjectNode> records = OntologyPublicationSupport.parseCanonicalJsonl(resultsPayload.canonicalUtf8());
    if (records.isEmpty()) throw invalidUse();
    ObjectNode header = records.get(0);
    requireExact(
        header,
        Set.of("schemaVersion", "artifactType", "recordKind", "context"),
        OntologyPublicationSupport.USE_RESULTS_SCHEMA,
        OntologyPublicationSupport.RESULTS_TYPE,
        "HEADER");
    ObjectNode context = object(header, "context");
    requireFields(
        context,
        Set.of("sourceKey", "manifestSha256", "selectedTaskRefs", "outcomeCount", "executionComplete"));
    List<String> selectedRefs = stringArray(context, "selectedTaskRefs");
    if (!manifest.sourceKey().equals(text(context, "sourceKey"))
        || !OntologyCheckpointPublisher.manifestHash(manifest).equals(text(context, "manifestSha256"))
        || count(context, "outcomeCount") != records.size() - 1
        || !context.path("executionComplete").isBoolean()) throw invalidUse();
    List<OntologyUsePublishedOutcome> outcomes = new ArrayList<>();
    Set<String> seen = new LinkedHashSet<>();
    for (int index = 1; index < records.size(); index++) {
      ObjectNode row = records.get(index);
      requireFields(
          row,
          Set.of(
              "schemaVersion",
              "artifactType",
              "recordKind",
              "outcome",
              "outcomeSha256",
              "sourceMapSha256",
              "sourceMap"));
      if (!OntologyPublicationSupport.USE_RESULTS_SCHEMA.equals(text(row, "schemaVersion"))
          || !OntologyPublicationSupport.RESULTS_TYPE.equals(text(row, "artifactType"))
          || !"OUTCOME".equals(text(row, "recordKind"))) throw invalidUse();
      ObjectNode outcomeJson = object(row, "outcome");
      if (!OntologyCheckpointPublisher.hash(outcomeJson).equals(text(row, "outcomeSha256"))) {
        throw invalidUse();
      }
      ObjectNode sourceMap = nullableObject(row, "sourceMap");
      JsonNode sourceMapHash = row.get("sourceMapSha256");
      if (sourceMap == null) {
        if (sourceMapHash == null || !sourceMapHash.isNull()) throw invalidUse();
      } else if (!sourceMapHash.isTextual()
          || !OntologyCheckpointPublisher.hash(sourceMap).equals(sourceMapHash.textValue())) {
        throw invalidUse();
      }
      OntologyUsePublishedOutcome outcome = OntologyUsePublishedOutcome.reopen(outcomeJson, sourceMap);
      UseTaskManifest.Task task = manifest.task(outcome.taskRef());
      if (task.kind() != OntologyUseKind.LOCAL
          || task.kind() != outcome.kind()
          || !seen.add(outcome.taskRef())) throw invalidUse();
      outcomes.add(outcome);
    }
    if (!selectedRefs.equals(outcomes.stream().map(OntologyUsePublishedOutcome::taskRef).sorted().toList())
        || context.path("executionComplete").booleanValue()
            != outcomes.stream()
                .noneMatch(value -> value.status() == org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUseJobOutcome.Status.UNCERTAIN_STARTED)) {
      throw invalidUse();
    }
    ObjectNode coverage =
        OntologyPublicationSupport.standaloneDocument(
            required(payloads, OntologyPublicationSupport.COVERAGE_FILE),
            OntologyPublicationSupport.COVERAGE_FILE,
            OntologyPublicationSupport.COVERAGE_TYPE,
            OntologyPublicationSupport.USE_COVERAGE_SCHEMA);
    ObjectNode coverageBody = coverage.deepCopy();
    coverageBody.remove("artifactType");
    coverageBody.remove("artifactId");
    OntologyUseSelection selection = selection(coverageBody);
    if (!selectedRefs.equals(selection.selectedUseTaskRefs())) throw invalidUse();
    AnalysisStepPublicationReference evidence =
        OntologyPublicationSupport.metadataValue(object(coverageBody, "evidencePublication"), AnalysisStepPublicationReference.class);
    SelectedSourceBasis storedBasis =
        OntologyPublicationSupport.metadataValue(object(coverageBody, "sourceBasis"), SelectedSourceBasis.class);
    ArtifactControls controls =
        OntologyPublicationSupport.metadataValue(object(coverageBody, "controls"), ArtifactControls.class);
    if (!sourceBasis.equals(storedBasis)
        || !sourceBasis.equals(storedBasis)
        || !controls.equals(reopened.receipt().controls())
        || !OntologyPublicationSupport.metadataNode(sourceBasis).equals(object(coverageBody, "sourceBasis"))) {
      throw invalidUse();
    }
    ObjectNode expectedCoverage =
        OntologyCheckpointPublisher.useCoverageForPublished(
            evidence, sourceBasis, controls, manifest, outcomes, selection, null);
    if (!Arrays.equals(
        OntologyPublicationSupport.json().encodeCanonical(coverageBody).copyToByteArray(),
        OntologyPublicationSupport.json().encodeCanonical(expectedCoverage).copyToByteArray())) {
      throw invalidUse();
    }
    OntologyPublicationSupport.requireStepIdentity(evidence, 5, "BUSINESS_FLOWS");
    ReopenedAnalysisStepPublication reopenedEvidence = steps.reopen(evidence);
    if (!evidence.equals(reopenedEvidence.reference())) {
      throw invalidUse();
    }
    verifyScopedProjection(checkpoint, sourceBasis, manifest, null, outcomes);
    return new OntologyUseCheckpoint(
        manifest,
        outcomes,
        evidence,
        sourceBasis,
        checkpoint,
        controls,
        selection,
        verifiedCheckpointReceipt(checkpoint, controls, reopened.receipt()),
        verifiedEvidenceReceipt(evidence, reopenedEvidence.receipt()));
  }

  /** Reopens the independent Step07 v4 COMPUTATION publication and its actual Step05 basis. */
  public OntologyScopedComputationCheckpoint reopenScopedComputation(
      ModulePublicationReference checkpoint, SelectedSourceBasis sourceBasis) {
    Objects.requireNonNull(checkpoint, "checkpoint");
    Objects.requireNonNull(sourceBasis, "source basis");
    if (!(checkpoint.address() instanceof org.sourceanalysis.app.artifact.AnalysisStepModuleAddress address)
        || address.analysisStepKey() != org.sourceanalysis.app.artifact.AnalysisStepKey.REPOSITORY_KNOWLEDGE
        || address.moduleNumber() != 6 || !"ontology-catalog-publisher".equals(address.moduleKey())) throw invalidUse();
    ReopenedModulePublication reopened = modules.reopen(checkpoint);
    ModuleReceipt moduleReceipt = reopened.receipt();
    boolean affectedVersion = "v9".equals(moduleReceipt.moduleVersion());
    if (!checkpoint.equals(reopened.reference()) || !OntologyUsePublicationContract.isScopedProducer(moduleReceipt.moduleVersion())
        || (moduleReceipt.status() != ModuleCompletionStatus.SUCCEEDED
            && moduleReceipt.status() != ModuleCompletionStatus.SUCCEEDED_WITH_GAPS)) throw invalidUse();
    verifiedCheckpointReceipt(checkpoint, moduleReceipt.controls(), moduleReceipt);
    Map<String, VerifiedCanonicalPayload> files = new LinkedHashMap<>();
    for (VerifiedCanonicalPayload payload : reopened.payloads()) {
      if (files.putIfAbsent(payload.descriptor().fileName(), payload) != null) throw invalidUse();
    }
    if (!files.keySet().equals(Set.of(OntologyCatalogPublisher.CATALOG_FILE,
        OntologyCatalogPublisher.PAIR_RESULTS_FILE, OntologyCatalogPublisher.COVERAGE_FILE,
        OntologyCatalogPublisher.SOURCE_MAP_FILE, OntologyCatalogPublisher.ADMISSION_FILE))) throw invalidUse();
    // Parse the catalog once: its native manifest can be large and must not be deep-copied.
    VerifiedCanonicalPayload catalogPayload = required(files, OntologyCatalogPublisher.CATALOG_FILE);
    checkPayload(catalogPayload, OntologyCatalogPublisher.CATALOG_TYPE, "ontology-use-catalog-v2");
    boolean sharedManifest = OntologyUsePublicationContract.isSharedCatalogSchema(catalogPayload.descriptor().schemaVersion());
    OntologyPublicationSupport.SharedUseCarrier sharedCarrier = sharedManifest
        ? OntologyPublicationSupport.sharedUseCatalog(catalogPayload) : null;
    ObjectNode catalog;
    if (sharedManifest) catalog = sharedCarrier.header();
    else {
      JsonNode catalogParsed = OntologyPublicationSupport.json().parseCanonical(catalogPayload.canonicalUtf8());
      if (!(catalogParsed instanceof ObjectNode object)
          || !catalogPayload.descriptor().artifactId().value().equals(text(object, "artifactId"))
          || !OntologyCatalogPublisher.CATALOG_TYPE.equals(text(object, "artifactType"))) throw invalidUse();
      catalog = object;
      catalog.remove("artifactId"); catalog.remove("artifactType");
    }
    Set<String> catalogFields = new LinkedHashSet<>(Set.of("schemaVersion", "sourceKey", "manifestSha256",
        "firstCheckpoint", "prerequisiteRuns", "operation", "readingKind", "scopeReceiptSha256",
        "selectedScopeSha256", "publicationState", "candidateRecords", "programMetrics", "proposalRefs", "isolatedFailures"));
    if (!sharedManifest) catalogFields.add("nativeManifestV1");
    requireFields(catalog, catalogFields);
    if (!OntologyUsePublicationContract.matchesSchema("ontology-use-catalog-v2", text(catalog, "schemaVersion"))) throw invalidUse();
    UseTaskManifest manifest = sharedManifest ? sharedCarrier.manifest()
        : UseTaskManifest.reopen(object(catalog, "nativeManifestV1"));
    if ((!sharedManifest && !manifest.canonicalSha256().equals(OntologyCheckpointPublisher.hash(object(catalog, "nativeManifestV1"))))
        || !manifest.canonicalSha256().equals(text(catalog, "manifestSha256"))
        || !manifest.sourceKey().equals(text(catalog, "sourceKey"))
        || !manifest.sourceKey().equals(OntologyPublicationSupport.sourceKeyFor(sourceBasis))) throw invalidUse();
    ObjectNode coverage = OntologyPublicationSupport.standaloneDocument(
        required(files, OntologyCatalogPublisher.COVERAGE_FILE), OntologyCatalogPublisher.COVERAGE_FILE,
        OntologyCatalogPublisher.COVERAGE_TYPE, affectedVersion ? "ontology-use-coverage-v3" : "ontology-use-coverage-v2");
    coverage.remove("artifactId"); coverage.remove("artifactType");
    ObjectNode scope = object(coverage, "selectedScope");
    requireFields(scope, affectedVersion
        ? Set.of("mode", "receipt", "scopeReceiptSha256", "explicitLegacyTaskRefs", "finalTaskRefs", "finalTaskRefsSha256", "stageTaskRefs", "stageTaskRefsSha256", "affectedTaskRefs")
        : Set.of("mode", "receipt", "scopeReceiptSha256", "explicitLegacyTaskRefs", "finalTaskRefs", "finalTaskRefsSha256", "stageTaskRefs", "stageTaskRefsSha256"));
    ObjectNode receipt = object(scope, "receipt");
    String receiptHash = OntologyCheckpointPublisher.hash(receipt);
    if (!"FRONTEND_REGISTERED".equals(text(scope, "mode"))
        || !receiptHash.equals(text(scope, "scopeReceiptSha256"))) throw invalidUse();
    List<String> direct = verifyScopedReceipt(manifest, receipt);
    List<String> restrictions = stringArray(scope, "explicitLegacyTaskRefs");
    List<String> finalRefs = stringArray(scope, "finalTaskRefs");
    List<String> stage = stringArray(scope, "stageTaskRefs");
    if (!finalRefs.equals(OntologyCheckpointPublisher.scopedFinalRefs(manifest, direct, restrictions))
        || !OntologyCheckpointPublisher.selectionHash(finalRefs).equals(text(scope, "finalTaskRefsSha256"))
        || (affectedVersion ? (!stage.equals(stringArray(scope, "affectedTaskRefs"))
            || !finalRefs.containsAll(stage)
            || stage.stream().anyMatch(ref -> manifest.task(ref).kind() != OntologyUseKind.COMPUTATION))
            : !stage.equals(finalRefs.stream().filter(ref -> manifest.task(ref).kind() == OntologyUseKind.COMPUTATION).toList()))
        || stage.isEmpty() || !OntologyCheckpointPublisher.selectionHash(stage).equals(text(scope, "stageTaskRefsSha256"))) throw invalidUse();
    JsonNode kindNode = coverage.get("readingKind");
    if (kindNode == null || !(kindNode.isNull() || (kindNode.isTextual() && "COMPUTATION".equals(kindNode.textValue())))
        || (kindNode.isNull() && finalRefs.stream().map(manifest::task).anyMatch(task ->
            task.kind() != OntologyUseKind.LOCAL && task.kind() != OntologyUseKind.COMPUTATION))) throw invalidUse();
    OntologyUseKind kind = kindNode.isNull() ? null : OntologyUseKind.COMPUTATION;
    for (String ref : stage) if (!manifest.task(ref).dependencyTaskRefs().isEmpty()) throw invalidUse();
    if (!"CATALOG".equals(text(coverage, "operation")) || !emptyArray(coverage, "prerequisiteRuns")
        || !coverage.has("firstCheckpoint") || !coverage.get("firstCheckpoint").isNull()
        || !"CATALOG".equals(text(catalog, "operation")) || !kindNode.equals(catalog.get("readingKind"))
        || !emptyArray(catalog, "prerequisiteRuns") || !catalog.get("firstCheckpoint").isNull()
        || !receiptHash.equals(text(catalog, "scopeReceiptSha256"))
        || !OntologyCheckpointPublisher.selectionHash(stage).equals(text(catalog, "selectedScopeSha256"))
        || !"CANDIDATE_UNREVIEWED".equals(text(catalog, "publicationState"))) throw invalidUse();
    AnalysisStepPublicationReference evidence = OntologyPublicationSupport.metadataValue(
        object(coverage, "evidencePublication"), AnalysisStepPublicationReference.class);
    SelectedSourceBasis storedBasis = OntologyPublicationSupport.metadataValue(object(coverage, "sourceBasis"), SelectedSourceBasis.class);
    ArtifactControls controls = OntologyPublicationSupport.metadataValue(object(coverage, "controls"), ArtifactControls.class);
    if (!sourceBasis.equals(storedBasis) || !OntologyPublicationSupport.metadataNode(sourceBasis).equals(object(coverage, "sourceBasis"))
        || !controls.equals(moduleReceipt.controls())) throw invalidUse();
    OntologyPublicationSupport.requireStepIdentity(evidence, 5, "BUSINESS_FLOWS");
    ReopenedAnalysisStepPublication reopenedEvidence = steps.reopen(evidence);
    if (!evidence.equals(reopenedEvidence.reference())) throw invalidUse();
    AnalysisStepReceipt evidenceReceipt = verifiedEvidenceReceipt(evidence, reopenedEvidence.receipt());
    verifyEvidenceBasis(reopenedEvidence, sourceBasis);
    Map<String, org.sourceanalysis.app.artifact.ArtifactReference> upstream = new LinkedHashMap<>();
    evidenceReceipt.semanticArtifacts().forEach(value -> upstream.putIfAbsent(value.artifactId().value(),
        new org.sourceanalysis.app.artifact.ArtifactReference(value.artifactId(), value.sha256())));
    List<org.sourceanalysis.app.artifact.ArtifactReference> expectedUpstream = upstream.values().stream()
        .sorted(java.util.Comparator.comparing((org.sourceanalysis.app.artifact.ArtifactReference ref) -> ref.artifactId().value())
            .thenComparing(ref -> ref.sha256().value())).toList();
    if (!expectedUpstream.equals(moduleReceipt.upstreamArtifacts())) throw invalidUse();

    VerifiedCanonicalPayload resultPayload = required(files, OntologyCatalogPublisher.PAIR_RESULTS_FILE);
    VerifiedCanonicalPayload mapPayload = required(files, OntologyCatalogPublisher.SOURCE_MAP_FILE);
    checkPayload(resultPayload, OntologyCatalogPublisher.PAIR_RESULTS_TYPE, "ontology-use-round-result-v2");
    checkPayload(mapPayload, OntologyCatalogPublisher.SOURCE_MAP_TYPE, "ontology-use-source-map-v2");
    List<ObjectNode> rows = OntologyPublicationSupport.parseCanonicalJsonl(resultPayload.canonicalUtf8());
    List<ObjectNode> maps = OntologyPublicationSupport.parseCanonicalJsonl(mapPayload.canonicalUtf8());
    if (rows.isEmpty() || maps.isEmpty() || rows.size() != stage.size() + 1 || maps.size() != rows.size()) throw invalidUse();
    requireExact(rows.get(0), Set.of("schemaVersion", "artifactType", "recordKind", "context"),
        "ontology-use-round-result-v2", OntologyCatalogPublisher.PAIR_RESULTS_TYPE, "HEADER");
    ObjectNode resultContext = object(rows.get(0), "context");
    requireFields(resultContext, Set.of("sourceKey", "manifestSha256", "scopeReceiptSha256", "operation",
        "readingKind", "prerequisiteRuns", "selectedTaskRefs", "outcomeCount", "executionComplete"));
    requireExact(maps.get(0), Set.of("schemaVersion", "artifactType", "recordKind", "context"),
        "ontology-use-source-map-v2", OntologyCatalogPublisher.SOURCE_MAP_TYPE, "HEADER");
    ObjectNode mapContext = object(maps.get(0), "context");
    requireFields(mapContext, Set.of("sourceKey", "manifestSha256", "scopeReceiptSha256", "operation",
        "readingKind", "prerequisiteRuns", "firstCheckpoint", "outcomeCount"));
    for (ObjectNode context : List.of(resultContext, mapContext)) {
      if (!manifest.sourceKey().equals(text(context, "sourceKey"))
          || !manifest.canonicalSha256().equals(text(context, "manifestSha256"))
          || !receiptHash.equals(text(context, "scopeReceiptSha256")) || !"CATALOG".equals(text(context, "operation"))
          || !kindNode.equals(context.get("readingKind")) || !emptyArray(context, "prerequisiteRuns")
          || count(context, "outcomeCount") != stage.size()) throw invalidUse();
    }
    if (!mapContext.get("firstCheckpoint").isNull() || !stage.equals(stringArray(resultContext, "selectedTaskRefs"))
        || !resultContext.path("executionComplete").isBoolean()) throw invalidUse();
    List<OntologyUsePublishedOutcome> outcomes = new ArrayList<>();
    for (int i = 0; i < stage.size(); i++) {
      ObjectNode row = rows.get(i + 1), mapRow = maps.get(i + 1);
      requireExact(row, Set.of("schemaVersion", "artifactType", "recordKind", "outcome", "outcomeSha256", "sourceMapSha256", "outcomeWireVersion"),
          "ontology-use-round-result-v2", OntologyCatalogPublisher.PAIR_RESULTS_TYPE, "OUTCOME");
      requireExact(mapRow, Set.of("schemaVersion", "artifactType", "recordKind", "taskRef", "sourceMap", "sourceMapSha256"),
          "ontology-use-source-map-v2", OntologyCatalogPublisher.SOURCE_MAP_TYPE, "SOURCE_MAP");
      ObjectNode outcomeJson = object(row, "outcome"), map = nullableObject(mapRow, "sourceMap");
      if (!stage.get(i).equals(text(mapRow, "taskRef")) || !"ontology-use-published-outcome-v1".equals(text(row, "outcomeWireVersion"))
          || !OntologyCheckpointPublisher.hash(outcomeJson).equals(text(row, "outcomeSha256"))
          || !Objects.equals(row.get("sourceMapSha256"), mapRow.get("sourceMapSha256"))) throw invalidUse();
      JsonNode mapHash = mapRow.get("sourceMapSha256");
      if (map == null ? mapHash == null || !mapHash.isNull()
          : mapHash == null || !mapHash.isTextual() || !OntologyCheckpointPublisher.hash(map).equals(mapHash.textValue())) throw invalidUse();
      OntologyUsePublishedOutcome outcome = OntologyUsePublishedOutcome.reopen(outcomeJson, map);
      if (affectedVersion && outcome.validation().path("diagnostics").findValue("preparation") != null
          && !matchesCapacityReceipt(outcome)) throw invalidUse();
      if (!stage.get(i).equals(outcome.taskRef()) || outcome.kind() != OntologyUseKind.COMPUTATION
          || !OntologyPublicationSupport.json().encodeCanonical(outcome.toJson()).equals(
              OntologyPublicationSupport.json().encodeCanonical(outcomeJson))
          || ((map == null) != (outcome.status() == org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUseJobOutcome.Status.BLOCKED_BY_DEPENDENCY))) throw invalidUse();
      if (outcome.response().isPresent()
          && org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUseWireContract
              .readingDrivenSchemaId(OntologyUseKind.COMPUTATION).equals(outcome.response().get().schemaVersion()))
        org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUseRequestAssembler.verifyReadingDrivenAuthority(
            manifest, outcome.taskRef(), map,
            org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUsePrerequisites.none(), null);
      outcomes.add(outcome);
    }
    ObjectNode expected = OntologyCheckpointPublisher.scopedCoverage(evidence, sourceBasis, controls,
        manifest, outcomes, receipt, restrictions, finalRefs, stage, kind);
    expected.put("schemaVersion", OntologyUsePublicationContract.schemaForProducer(
        moduleReceipt.moduleVersion(), "ontology-use-coverage-v2"));
    if (affectedVersion) {
      expected.put("schemaVersion", "ontology-use-coverage-v3");
      stage.forEach(expected.with("selectedScope").putArray("affectedTaskRefs")::add);
    }
    expected.put("operation", "CATALOG");
    List<String> allC = manifest.tasks().stream().filter(task -> task.kind() == OntologyUseKind.COMPUTATION)
        .map(UseTaskManifest.Task::taskRef).sorted().toList();
    boolean complete = expected.path("executionComplete").booleanValue() && expected.path("contractComplete").booleanValue();
    expected.with("counts").put("plannedInManifest", allC.size());
    expected.put("requiredScopeComplete", allC.equals(stage) && complete);
    if (!OntologyPublicationSupport.json().encodeCanonical(expected).equals(OntologyPublicationSupport.json().encodeCanonical(coverage))
        || !expected.get("executionComplete").equals(resultContext.get("executionComplete"))
        || moduleReceipt.status() != (complete ? ModuleCompletionStatus.SUCCEEDED : ModuleCompletionStatus.SUCCEEDED_WITH_GAPS)
        || !moduleReceipt.gapRefs().equals(complete ? List.of() : List.of("ONTOLOGY_USE_EXECUTION_OR_CONTRACT_INCOMPLETE"))) throw invalidUse();
    verifyComputationCatalog(catalog, outcomes);
    ObjectNode admission = OntologyPublicationSupport.standaloneDocument(
        required(files, OntologyCatalogPublisher.ADMISSION_FILE), OntologyCatalogPublisher.ADMISSION_FILE,
        OntologyCatalogPublisher.ADMISSION_TYPE, "ontology-use-admission-v2");
    admission.remove("artifactId"); admission.remove("artifactType");
    requireFields(admission, Set.of("schemaVersion", "catalogSha256", "scopeSha256", "decision"));
    ObjectNode scopeBinding = com.fasterxml.jackson.databind.node.JsonNodeFactory.instance.objectNode();
    scopeBinding.put("manifestSha256", manifest.canonicalSha256());
    scopeBinding.put("finalTaskRefsSha256", OntologyCheckpointPublisher.selectionHash(finalRefs));
    scopeBinding.put("stageTaskRefsSha256", OntologyCheckpointPublisher.selectionHash(stage));
    scopeBinding.put("operation", "CATALOG"); scopeBinding.set("readingKind", kindNode);
    scopeBinding.put("stageKind", "COMPUTATION"); scopeBinding.putArray("prerequisiteRuns");
    ObjectNode decision = object(admission, "decision");
    requireFields(decision, Set.of("contractVersion", "responseSetSha256", "state", "reviewBasis", "admittedRecordRefs", "admittedProgramIds"));
    if (!OntologyUsePublicationContract.matchesSchema("ontology-use-admission-v2", text(admission, "schemaVersion"))
        || !(sharedManifest ? OntologyPublicationSupport.sharedUseCatalogSha256(catalog, manifest)
            : OntologyCheckpointPublisher.hash(catalog)).equals(text(admission, "catalogSha256"))
        || !OntologyCheckpointPublisher.hash(scopeBinding).equals(text(admission, "scopeSha256"))
        || !OntologyUsePublicationContract.matchesSchema("ontology-use-catalog-v2", text(decision, "contractVersion"))
        || !responseSetSha256(outcomes).equals(text(decision, "responseSetSha256"))
        || !"WITHHELD".equals(text(decision, "state")) || !"UNREVIEWED".equals(text(decision, "reviewBasis"))
        || !emptyArray(decision, "admittedRecordRefs") || !emptyArray(decision, "admittedProgramIds")) throw invalidUse();
    var verifiedSelection = new OntologyVerifiedScopedSelection(text(scope, "scopeReceiptSha256"), finalRefs, stage, kind);
    verifyScopedProjection(checkpoint, sourceBasis, manifest, verifiedSelection, outcomes);
    return new OntologyScopedComputationCheckpoint(manifest, outcomes, sourceBasis, checkpoint, evidence, controls,
        moduleReceipt, evidenceReceipt, reopened.payloads(), verifiedSelection);
  }

  public OntologyScopedCatalogCheckpoint reopenScopedCatalog(
      ModulePublicationReference checkpoint, SelectedSourceBasis sourceBasis) {
    Objects.requireNonNull(checkpoint, "checkpoint");
    Objects.requireNonNull(sourceBasis, "source basis");
    if (!(checkpoint.address() instanceof org.sourceanalysis.app.artifact.AnalysisStepModuleAddress address)
        || address.analysisStepKey() != org.sourceanalysis.app.artifact.AnalysisStepKey.REPOSITORY_KNOWLEDGE
        || address.moduleNumber() != 6 || !"ontology-catalog-publisher".equals(address.moduleKey())) throw invalidUse();
    ReopenedModulePublication reopened = modules.reopen(checkpoint);
    ModuleReceipt moduleReceipt = reopened.receipt();
    if (!checkpoint.equals(reopened.reference())
        || !OntologyUsePublicationContract.isScopedProducer(moduleReceipt.moduleVersion())
        || (moduleReceipt.status() != ModuleCompletionStatus.SUCCEEDED
            && moduleReceipt.status() != ModuleCompletionStatus.SUCCEEDED_WITH_GAPS)) throw invalidUse();
    verifiedCheckpointReceipt(checkpoint, moduleReceipt.controls(), moduleReceipt);
    Map<String, VerifiedCanonicalPayload> files = new LinkedHashMap<>();
    for (VerifiedCanonicalPayload payload : reopened.payloads()) {
      if (files.putIfAbsent(payload.descriptor().fileName(), payload) != null) throw invalidUse();
    }
    if (!files.keySet().equals(Set.of(OntologyCatalogPublisher.CATALOG_FILE,
        OntologyCatalogPublisher.PAIR_RESULTS_FILE, OntologyCatalogPublisher.COVERAGE_FILE,
        OntologyCatalogPublisher.SOURCE_MAP_FILE, OntologyCatalogPublisher.ADMISSION_FILE))) throw invalidUse();
    boolean sourceSelectionVersion = isSourceSelectionReceipt(moduleReceipt);
    boolean affectedVersion = "v9".equals(moduleReceipt.moduleVersion()) || sourceSelectionVersion;
    // Parse the catalog once: its native manifest can be large and must not be deep-copied.
    VerifiedCanonicalPayload catalogPayload = required(files, OntologyCatalogPublisher.CATALOG_FILE);
    checkPayload(catalogPayload, OntologyCatalogPublisher.CATALOG_TYPE, "ontology-use-catalog-v2");
    boolean sharedManifest = OntologyUsePublicationContract.isSharedCatalogSchema(catalogPayload.descriptor().schemaVersion());
    if (sourceSelectionVersion && (!OntologyUsePublicationContract.SHARED_MATERIALS_CATALOG_SCHEMA
        .equals(catalogPayload.descriptor().schemaVersion()) || projectionVerifier == null)) throw invalidUse();
    OntologyPublicationSupport.SharedUseCarrier sharedCarrier = sharedManifest
        ? OntologyPublicationSupport.sharedUseCatalog(catalogPayload) : null;
    ObjectNode catalog;
    if (sharedManifest) catalog = sharedCarrier.header();
    else {
      JsonNode catalogParsed = OntologyPublicationSupport.json().parseCanonical(catalogPayload.canonicalUtf8());
      if (!(catalogParsed instanceof ObjectNode object)
          || !catalogPayload.descriptor().artifactId().value().equals(text(object, "artifactId"))
          || !OntologyCatalogPublisher.CATALOG_TYPE.equals(text(object, "artifactType"))) throw invalidUse();
      catalog = object;
      catalog.remove("artifactId"); catalog.remove("artifactType");
    }
    boolean mixed = catalog.has("readingKind") && catalog.get("readingKind").isNull();
    Set<String> catalogFields = new LinkedHashSet<>(Set.of("schemaVersion", "sourceKey", "manifestSha256",
        "firstCheckpoint", "prerequisiteRuns", "operation", "readingKind", "scopeReceiptSha256",
        "selectedScopeSha256", "publicationState", "candidateRecords", "programMetrics", "proposalRefs", "isolatedFailures"));
    if (!sharedManifest) catalogFields.add("nativeManifestV1");
    if (mixed) catalogFields.addAll(Set.of("stageProfile", "stageKinds"));
    requireFields(catalog, catalogFields);
    if (!OntologyUsePublicationContract.matchesSchema("ontology-use-catalog-v2", text(catalog, "schemaVersion"))) throw invalidUse();
    UseTaskManifest manifest = sharedManifest ? sharedCarrier.manifest()
        : UseTaskManifest.reopen(object(catalog, "nativeManifestV1"));
    if ((!sharedManifest && !manifest.canonicalSha256().equals(OntologyCheckpointPublisher.hash(object(catalog, "nativeManifestV1"))))
        || !manifest.canonicalSha256().equals(text(catalog, "manifestSha256"))
        || !manifest.sourceKey().equals(text(catalog, "sourceKey"))
        || !manifest.sourceKey().equals(OntologyPublicationSupport.sourceKeyFor(sourceBasis))) throw invalidUse();
    ObjectNode coverage = OntologyPublicationSupport.standaloneDocument(
        required(files, OntologyCatalogPublisher.COVERAGE_FILE), OntologyCatalogPublisher.COVERAGE_FILE,
        OntologyCatalogPublisher.COVERAGE_TYPE,
        affectedVersion ? "ontology-use-coverage-v3" : "ontology-use-coverage-v2");
    coverage.remove("artifactId"); coverage.remove("artifactType");
    ObjectNode scope = object(coverage, "selectedScope");
    requireFields(scope, affectedVersion
        ? Set.of("mode", "receipt", "scopeReceiptSha256", "explicitLegacyTaskRefs", "finalTaskRefs",
            "finalTaskRefsSha256", "stageTaskRefs", "stageTaskRefsSha256", "affectedTaskRefs")
        : Set.of("mode", "receipt", "scopeReceiptSha256", "explicitLegacyTaskRefs",
            "finalTaskRefs", "finalTaskRefsSha256", "stageTaskRefs", "stageTaskRefsSha256"));
    ObjectNode receipt = object(scope, "receipt");
    String receiptHash = OntologyCheckpointPublisher.hash(receipt);
    if (!"FRONTEND_REGISTERED".equals(text(scope, "mode"))
        || !receiptHash.equals(text(scope, "scopeReceiptSha256"))) throw invalidUse();
    List<String> direct = verifyScopedReceipt(manifest, receipt);
    List<String> restrictions = stringArray(scope, "explicitLegacyTaskRefs");
    List<String> finalRefs = stringArray(scope, "finalTaskRefs");
    List<String> stage = stringArray(scope, "stageTaskRefs");
    JsonNode kindNode = coverage.get("readingKind");
    if (kindNode == null || (mixed ? !kindNode.isNull() : !kindNode.isTextual()
        || !("REFERENCE".equals(kindNode.textValue()) || "BUSINESS_BINDING".equals(kindNode.textValue())))) throw invalidUse();
    OntologyUseKind kind = mixed ? null : OntologyUseKind.valueOf(kindNode.textValue());
    List<String> stageKinds = stage.stream().map(ref -> manifest.task(ref).kind().name()).distinct().sorted().toList();
    if (sourceSelectionVersion) {
      if (!mixed || stage.size() != 2 || !stageKinds.equals(List.of("BUSINESS_BINDING", "REFERENCE")))
        throw invalidUse();
      String reference = stage.stream().filter(ref -> manifest.task(ref).kind() == OntologyUseKind.REFERENCE)
          .findFirst().orElseThrow(OntologyCheckpointReader::invalidUse);
      String business = stage.stream().filter(ref -> manifest.task(ref).kind() == OntologyUseKind.BUSINESS_BINDING)
          .findFirst().orElseThrow(OntologyCheckpointReader::invalidUse);
      if (!"SOURCE_SELECTION".equals(manifest.task(reference).recipeMetadata().path("kindVariant").asText())
          || !manifest.task(business).dependencyTaskRefs().contains(reference)) throw invalidUse();
    }
    if (mixed) {
      if (!affectedVersion && !stageKinds.contains("REFERENCE") && !stageKinds.contains("BUSINESS_BINDING")) throw invalidUse();
      requireMixedProfile(catalog, stageKinds);
      requireMixedProfile(coverage, stageKinds);
    }
    if (!finalRefs.equals(OntologyCheckpointPublisher.scopedFinalRefs(manifest, direct, restrictions))
        || !OntologyCheckpointPublisher.selectionHash(finalRefs).equals(text(scope, "finalTaskRefsSha256"))
        || (affectedVersion
            ? (!stage.equals(stringArray(scope, "affectedTaskRefs"))
                || !finalRefs.containsAll(stage)
                || stage.stream().anyMatch(ref -> mixed
                    ? manifest.task(ref).kind() == OntologyUseKind.LOCAL
                    : manifest.task(ref).kind() != kind))
            : !stage.equals(finalRefs.stream().filter(ref -> mixed
                ? manifest.task(ref).kind() == OntologyUseKind.COMPUTATION || manifest.task(ref).kind() == OntologyUseKind.REFERENCE
                    || manifest.task(ref).kind() == OntologyUseKind.BUSINESS_BINDING
                : manifest.task(ref).kind() == kind).toList()))
        || stage.isEmpty() || !OntologyCheckpointPublisher.selectionHash(stage).equals(text(scope, "stageTaskRefsSha256"))) throw invalidUse();
    List<org.sourceanalysis.app.runtime.OntologyRunInputs.PrerequisiteRun> prerequisites =
        parsePrerequisiteRuns(catalog.get("prerequisiteRuns"));
    JsonNode priorWire = org.sourceanalysis.app.runtime.OntologyRuntimeCodec.prerequisiteRunsToJson(prerequisites);
    if (!sameCanonical(priorWire, catalog.get("prerequisiteRuns"))
        || !sameCanonical(priorWire, coverage.get("prerequisiteRuns"))
        || !"CATALOG".equals(text(coverage, "operation"))
        || !coverage.has("firstCheckpoint") || !coverage.get("firstCheckpoint").isNull()
        || !"CATALOG".equals(text(catalog, "operation")) || !kindNode.equals(catalog.get("readingKind"))
        || !catalog.get("firstCheckpoint").isNull()
        || !receiptHash.equals(text(catalog, "scopeReceiptSha256"))
        || !OntologyCheckpointPublisher.selectionHash(stage).equals(text(catalog, "selectedScopeSha256"))
        || !"CANDIDATE_UNREVIEWED".equals(text(catalog, "publicationState"))) throw invalidUse();
    AnalysisStepPublicationReference evidence = OntologyPublicationSupport.metadataValue(
        object(coverage, "evidencePublication"), AnalysisStepPublicationReference.class);
    SelectedSourceBasis storedBasis = OntologyPublicationSupport.metadataValue(object(coverage, "sourceBasis"), SelectedSourceBasis.class);
    ArtifactControls controls = OntologyPublicationSupport.metadataValue(object(coverage, "controls"), ArtifactControls.class);
    if (!sourceBasis.equals(storedBasis) || !OntologyPublicationSupport.metadataNode(sourceBasis).equals(object(coverage, "sourceBasis"))
        || !controls.equals(moduleReceipt.controls())) throw invalidUse();
    OntologyPublicationSupport.requireStepIdentity(evidence, 5, "BUSINESS_FLOWS");
    ReopenedAnalysisStepPublication reopenedEvidence = steps.reopen(evidence);
    if (!evidence.equals(reopenedEvidence.reference())) throw invalidUse();
    AnalysisStepReceipt evidenceReceipt = verifiedEvidenceReceipt(evidence, reopenedEvidence.receipt());
    verifyEvidenceBasis(reopenedEvidence, sourceBasis);
    Map<String, org.sourceanalysis.app.artifact.ArtifactReference> upstream = new LinkedHashMap<>();
    evidenceReceipt.semanticArtifacts().forEach(value -> upstream.putIfAbsent(value.artifactId().value(),
        new org.sourceanalysis.app.artifact.ArtifactReference(value.artifactId(), value.sha256())));
    List<OntologyScopedCatalogCheckpoint.VerifiedPrerequisite> verifiedPriors = new ArrayList<>();
    Set<String> localRefsSeen = new LinkedHashSet<>();
    Set<String> usableLocalRefs = new LinkedHashSet<>();
    Map<String, org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUsePrerequisites.Snapshot> usableLocalSnapshots = new LinkedHashMap<>();
    if (mixed && !affectedVersion) for (var prior : prerequisites) {
      if (!(prior.checkpoint().address() instanceof org.sourceanalysis.app.artifact.AnalysisStepModuleAddress localAddress)
          || localAddress.moduleNumber() != 12 || !"ontology-single-recognizer".equals(localAddress.moduleKey())) throw invalidUse();
    }
    BusinessPriorDirectory businessDirectory = mixed || kind == OntologyUseKind.BUSINESS_BINDING
        ? reopenBusinessPriors(prerequisites, sourceBasis, evidence, manifest) : null;
    if (mixed && businessDirectory.verified().stream().anyMatch(prior -> prior.publishedOutcomes().isEmpty())) throw invalidUse();
    if (businessDirectory != null) {
      verifiedPriors.addAll(businessDirectory.verified());
      businessDirectory.receipts().forEach(priorReceipt -> priorReceipt.payloadArtifacts().forEach(value ->
          upstream.putIfAbsent(value.artifactId().value(),
              new org.sourceanalysis.app.artifact.ArtifactReference(value.artifactId(), value.sha256()))));
    }
    if (businessDirectory == null) for (var prior : prerequisites) {
      OntologyUseCheckpoint local = reopenUses(prior.checkpoint(), sourceBasis);
      if (!prior.checkpoint().equals(local.checkpoint())
          || !(local.checkpoint().address() instanceof org.sourceanalysis.app.artifact.AnalysisStepModuleAddress localAddress)
          || !prior.runId().equals(localAddress.runId())
          || local.verifiedCheckpointReceipt() == null || local.verifiedEvidenceReceipt() == null
          || local.verifiedScopedSelection() == null || !OntologyUsePublicationContract.isScopedProducer(local.verifiedCheckpointReceipt().moduleVersion())
          || !evidence.equals(local.evidencePublication()) || !sourceBasis.equals(local.sourceBasis())
          || !manifest.sourceKey().equals(prior.sourceKey()) || !manifest.sourceKey().equals(local.manifest().sourceKey())
          || !manifest.canonicalSha256().equals(prior.useManifestSha256())
          || !manifest.canonicalSha256().equals(local.manifest().canonicalSha256())) throw invalidUse();
      List<String> refs = local.publishedOutcomes().stream().map(OntologyUsePublishedOutcome::taskRef).sorted().toList();
      if (!refs.equals(local.verifiedScopedSelection().stageTaskRefs())
          || !OntologyCheckpointPublisher.selectionHash(refs).equals(prior.outcomeTaskRefsSha256())) throw invalidUse();
      for (OntologyUsePublishedOutcome value : local.publishedOutcomes()) {
        if (value.kind() != OntologyUseKind.LOCAL || manifest.task(value.taskRef()).kind() != OntologyUseKind.LOCAL
            || !localRefsSeen.add(value.taskRef())) throw invalidUse();
        if (value.structureValid() && value.response().isPresent()) {
          ObjectNode validation = value.validation();
          JsonNode catalogRefs = validation.get("validReferenceCatalog");
          if (catalogRefs == null || !catalogRefs.isArray()) throw invalidUse();
          List<org.sourceanalysis.app.analysis.interpretation.ontology.OntologyRecordRef> validRefs = new ArrayList<>();
          Set<org.sourceanalysis.app.analysis.interpretation.ontology.OntologyRecordRef> seen = new LinkedHashSet<>();
          for (JsonNode item : catalogRefs) {
            if (!(item instanceof ObjectNode ref)) throw invalidUse();
            requireFields(ref, Set.of("taskRef", "category", "path"));
            var parsed = new org.sourceanalysis.app.analysis.interpretation.ontology.OntologyRecordRef(
                text(ref, "taskRef"), text(ref, "category"), text(ref, "path"));
            if (!seen.add(parsed)) throw invalidUse();
            validRefs.add(parsed);
          }
          validation.remove(List.of("structureValid", "contractComplete", "semanticReviewState", "validReferenceCatalog", "admission"));
          var snapshot = new org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUsePrerequisites.Snapshot(
              value.taskRef(), value.kind(), value.response().get(), validation, validRefs);
          try {
            org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUsePrerequisites.of(List.of(snapshot));
            usableLocalRefs.add(value.taskRef());
            usableLocalSnapshots.put(value.taskRef(), snapshot);
          } catch (IllegalArgumentException unusable) {
            // An authentic but unusable LOCAL response blocks only its dependents.
          }
        }
      }
      local.verifiedCheckpointReceipt().payloadArtifacts().forEach(value -> upstream.putIfAbsent(value.artifactId().value(),
          new org.sourceanalysis.app.artifact.ArtifactReference(value.artifactId(), value.sha256())));
      verifiedPriors.add(new OntologyScopedCatalogCheckpoint.VerifiedPrerequisite(prior, local.publishedOutcomes()));
    }
    List<org.sourceanalysis.app.artifact.ArtifactReference> expectedUpstream = upstream.values().stream()
        .sorted(java.util.Comparator.comparing((org.sourceanalysis.app.artifact.ArtifactReference ref) -> ref.artifactId().value())
            .thenComparing(ref -> ref.sha256().value())).toList();
    if (!expectedUpstream.equals(moduleReceipt.upstreamArtifacts())) throw invalidUse();

    VerifiedCanonicalPayload resultPayload = required(files, OntologyCatalogPublisher.PAIR_RESULTS_FILE);
    VerifiedCanonicalPayload mapPayload = required(files, OntologyCatalogPublisher.SOURCE_MAP_FILE);
    String resultSchema = resultPayload.descriptor().schemaVersion();
    boolean resolutionVersion = OntologyUsePublicationContract.matchesSchema("ontology-use-round-result-v3", resultSchema);
    if (sourceSelectionVersion && !resolutionVersion) throw invalidUse();
    if (resolutionVersion && (!affectedVersion || sourceReader == null
        || stage.stream().noneMatch(ref -> manifest.task(ref).kind() == OntologyUseKind.REFERENCE)
        || sourceBasis.kind() != SelectedSourceBasis.Kind.PREPARED_V1 || sourceBasis.preparedSource() == null)) throw invalidUse();
    if (!resolutionVersion && !OntologyUsePublicationContract.matchesSchema("ontology-use-round-result-v2", resultSchema)) throw invalidUse();
    checkPayload(resultPayload, OntologyCatalogPublisher.PAIR_RESULTS_TYPE, resultSchema);
    org.sourceanalysis.app.analysis.inventory.VerifiedSourceTextSet sourceTexts = resolutionVersion
        ? sourceReader.reopen(new org.sourceanalysis.app.analysis.inventory.VerifiedSourceInventoryReference(
            sourceBasis.preparedSource().publication())) : null;
    checkPayload(mapPayload, OntologyCatalogPublisher.SOURCE_MAP_TYPE, "ontology-use-source-map-v2");
    List<ObjectNode> rows = OntologyPublicationSupport.parseCanonicalJsonl(resultPayload.canonicalUtf8());
    List<ObjectNode> maps = OntologyPublicationSupport.parseCanonicalJsonl(mapPayload.canonicalUtf8());
    if (rows.isEmpty() || maps.isEmpty() || rows.size() != stage.size() + 1 || maps.size() != rows.size()) throw invalidUse();
    requireExact(rows.get(0), Set.of("schemaVersion", "artifactType", "recordKind", "context"),
        resultSchema, OntologyCatalogPublisher.PAIR_RESULTS_TYPE, "HEADER");
    ObjectNode resultContext = object(rows.get(0), "context");
    Set<String> resultFields = new LinkedHashSet<>(Set.of("sourceKey", "manifestSha256", "scopeReceiptSha256", "operation",
        "readingKind", "prerequisiteRuns", "selectedTaskRefs", "outcomeCount", "executionComplete"));
    if (mixed) resultFields.addAll(Set.of("stageProfile", "stageKinds"));
    requireFields(resultContext, resultFields);
    requireExact(maps.get(0), Set.of("schemaVersion", "artifactType", "recordKind", "context"),
        "ontology-use-source-map-v2", OntologyCatalogPublisher.SOURCE_MAP_TYPE, "HEADER");
    ObjectNode mapContext = object(maps.get(0), "context");
    Set<String> mapFields = new LinkedHashSet<>(Set.of("sourceKey", "manifestSha256", "scopeReceiptSha256", "operation",
        "readingKind", "prerequisiteRuns", "firstCheckpoint", "outcomeCount", "stageTaskRefsSha256"));
    if (mixed) mapFields.addAll(Set.of("stageProfile", "stageKinds"));
    requireFields(mapContext, mapFields);
    if (mixed) { requireMixedProfile(resultContext, stageKinds); requireMixedProfile(mapContext, stageKinds); }
    for (ObjectNode context : List.of(resultContext, mapContext)) {
      if (!manifest.sourceKey().equals(text(context, "sourceKey"))
          || !manifest.canonicalSha256().equals(text(context, "manifestSha256"))
          || !receiptHash.equals(text(context, "scopeReceiptSha256")) || !"CATALOG".equals(text(context, "operation"))
          || !kindNode.equals(context.get("readingKind")) || !sameCanonical(priorWire, context.get("prerequisiteRuns"))
          || count(context, "outcomeCount") != stage.size()) throw invalidUse();
    }
    if (!OntologyCheckpointPublisher.selectionHash(stage).equals(text(mapContext, "stageTaskRefsSha256"))
        || !mapContext.get("firstCheckpoint").isNull() || !stage.equals(stringArray(resultContext, "selectedTaskRefs"))
        || !resultContext.path("executionComplete").isBoolean()) throw invalidUse();
    List<OntologyUsePublishedOutcome> outcomes = new ArrayList<>();
    for (int i = 0; i < stage.size(); i++) {
      ObjectNode row = rows.get(i + 1), mapRow = maps.get(i + 1);
      requireExact(row, resolutionVersion
          ? Set.of("schemaVersion", "artifactType", "recordKind", "outcome", "outcomeSha256", "sourceMapSha256", "outcomeWireVersion", "programResolution", "programResolutionSha256", "actualInputFingerprint")
          : Set.of("schemaVersion", "artifactType", "recordKind", "outcome", "outcomeSha256", "sourceMapSha256", "outcomeWireVersion"),
          resultSchema, OntologyCatalogPublisher.PAIR_RESULTS_TYPE, "OUTCOME");
      requireExact(mapRow, Set.of("schemaVersion", "artifactType", "recordKind", "taskRef", "sourceMap", "sourceMapSha256"),
          "ontology-use-source-map-v2", OntologyCatalogPublisher.SOURCE_MAP_TYPE, "SOURCE_MAP");
      ObjectNode outcomeJson = object(row, "outcome"), map = nullableObject(mapRow, "sourceMap");
      if (!stage.get(i).equals(text(mapRow, "taskRef")) || !"ontology-use-published-outcome-v1".equals(text(row, "outcomeWireVersion"))
          || !OntologyCheckpointPublisher.hash(outcomeJson).equals(text(row, "outcomeSha256"))
          || !Objects.equals(row.get("sourceMapSha256"), mapRow.get("sourceMapSha256"))) throw invalidUse();
      JsonNode mapHash = mapRow.get("sourceMapSha256");
      if (map == null ? mapHash == null || !mapHash.isNull()
          : mapHash == null || !mapHash.isTextual() || !OntologyCheckpointPublisher.hash(map).equals(mapHash.textValue())) throw invalidUse();
      OntologyUsePublishedOutcome outcome = OntologyUsePublishedOutcome.reopen(outcomeJson, map);
      OntologyUseKind rowKind = manifest.task(stage.get(i)).kind();
      boolean readingDrivenRecords = readingDrivenOutcome(outcome);
      boolean readingDrivenReference = rowKind == OntologyUseKind.REFERENCE && readingDrivenRecords;
      boolean selectedEndpoints = outcome.response().isPresent()
          && org.sourceanalysis.app.analysis.interpretation.ontology.ReferenceReadingCapability.SELECTED_ENDPOINTS_WITH_QUOTES.referenceProtocol()
              .equals(outcome.response().get().schemaVersion());
      // This child schema must be authenticated against its run/frozen contract before return.
      if ((selectedEndpoints && (resolutionVersion || projectionVerifier == null))
          || (readingDrivenReference && resolutionVersion)) throw invalidUse();
      if (!stage.get(i).equals(outcome.taskRef()) || outcome.kind() != rowKind
          || !OntologyPublicationSupport.json().encodeCanonical(outcome.toJson()).equals(
              OntologyPublicationSupport.json().encodeCanonical(outcomeJson))
          || (map != null && !manifest.sourceKey().equals(text(map, "sourceKey")))
          || (outcome.response().isPresent() && ((!readingDrivenRecords && !(rowKind == OntologyUseKind.COMPUTATION ? "urn:sourceanalysis:ontology-computation-response-v1"
              : rowKind == OntologyUseKind.REFERENCE ? (selectedEndpoints
                  ? org.sourceanalysis.app.analysis.interpretation.ontology.ReferenceReadingCapability.SELECTED_ENDPOINTS_WITH_QUOTES.referenceProtocol()
                  : resolutionVersion ? "urn:sourceanalysis:ontology-reference-response-v3" : "urn:sourceanalysis:ontology-reference-response-v2")
              : "urn:sourceanalysis:ontology-business-binding-response-v2").equals(outcome.response().get().schemaVersion()))
              || !outcome.response().get().schemaVersion().equals(outcome.outputSchema().path("$id").asText())))
          || ((map == null) != (outcome.status() == org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUseJobOutcome.Status.BLOCKED_BY_DEPENDENCY))) throw invalidUse();
      if (readingDrivenRecords && rowKind != OntologyUseKind.BUSINESS_BINDING) {
        var actualSnapshots = businessDirectory == null ? usableLocalSnapshots : businessDirectory.snapshots();
        List<org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUsePrerequisites.Snapshot> dependencies = new ArrayList<>();
        for (String ref : manifest.task(outcome.taskRef()).dependencyTaskRefs()) {
          var dependency = actualSnapshots.get(ref);
          if (dependency == null) throw invalidUse();
          dependencies.add(dependency);
        }
        org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUseRequestAssembler.verifyReadingDrivenAuthority(
            manifest, outcome.taskRef(), map,
            org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUsePrerequisites.of(dependencies), null);
      }
      if (resolutionVersion) {
        if (rowKind == OntologyUseKind.REFERENCE && map != null) {
          if (!map.has("referencePriorCorroboration")) throw invalidUse();
          Map<String, org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUsePrerequisites.Snapshot> actualSnapshots =
              businessDirectory == null ? usableLocalSnapshots : businessDirectory.snapshots();
          List<org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUsePrerequisites.Snapshot> dependencies = new ArrayList<>();
          for (String ref : manifest.task(outcome.taskRef()).dependencyTaskRefs()) {
            var snapshot = actualSnapshots.get(ref);
            if (snapshot == null) throw invalidUse();
            dependencies.add(snapshot);
          }
          org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUseRequestAssembler.verifyReferenceAuthority(
              manifest, outcome.taskRef(), map,
              org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUsePrerequisites.of(dependencies));
          org.sourceanalysis.app.analysis.interpretation.ontology.OntologySourceSupport.verifyIssuedEvidenceUnits(
              manifest, outcome.taskRef(), map, sourceBasis, sourceTexts);
        }
        if (rowKind == OntologyUseKind.REFERENCE && outcome.response().isPresent()) {
          ObjectNode resolution = org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUseResponse
              .resolveReferenceV3(outcome.response().get(), map).toJson();
          if (!resolution.equals(row.get("programResolution"))
              || !OntologyCheckpointPublisher.hash(resolution).equals(text(row, "programResolutionSha256"))
              || !outcome.inputFingerprint().equals(text(row, "actualInputFingerprint"))) throw invalidUse();
        } else if (!row.path("programResolution").isNull() || !row.path("programResolutionSha256").isNull()
            || !row.path("actualInputFingerprint").isNull()) throw invalidUse();
      }
      if (mixed) { outcomes.add(outcome); continue; }
      List<String> dependencies = manifest.task(outcome.taskRef()).dependencyTaskRefs();
      Set<String> uniqueDependencies = new LinkedHashSet<>(dependencies);
      if (uniqueDependencies.size() != dependencies.size()) throw invalidUse();
      boolean missing = false;
      if (businessDirectory != null) {
        missing = businessPrerequisites(manifest, outcome.taskRef(), businessDirectory, readingDrivenRecords) == null;
      } else for (String ref : dependencies) {
        if (manifest.task(ref).kind() != OntologyUseKind.LOCAL) throw invalidUse();
        if (!usableLocalRefs.contains(ref)) missing = true;
      }
      if (outcome.status() == org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUseJobOutcome.Status.BLOCKED_BY_DEPENDENCY) {
        List<String> reasons = scopedCatalogBlockedReasons(manifest, manifest.task(outcome.taskRef()), missing);
        boolean runtimeForm = reasons.stream().anyMatch(reason -> sameCanonical(outcome.toJson(),
            OntologyUsePublishedOutcome.from(org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUseJobOutcome.blocked(
                outcome.taskRef(), kind, "ontologyEntryPair", reason)).toJson()));
        if (!runtimeForm && affectedVersion && !missing) runtimeForm = matchesCapacityReceipt(outcome);
        if (!runtimeForm && !missing && kind == OntologyUseKind.BUSINESS_BINDING) {
          verifyEmptyBusinessBinding(manifest, outcome, businessDirectory);
          runtimeForm = true;
        }
        if (!runtimeForm) throw invalidUse();
      } else {
        if (missing) throw invalidUse();
        if (businessDirectory != null)
          verifyBusinessOrigin(manifest, outcome.taskRef(), map, businessDirectory, readingDrivenRecords);
      }
      outcomes.add(outcome);
    }
    if (mixed) verifyMixedOutcomes(manifest, finalRefs, outcomes, businessDirectory,
        affectedVersion ? stage : List.of(), affectedVersion);
    ObjectNode expected = OntologyCheckpointPublisher.scopedCoverage(evidence, sourceBasis, controls,
        manifest, outcomes, receipt, restrictions, finalRefs, stage, kind);
    expected.put("schemaVersion", OntologyUsePublicationContract.schemaForProducer(
        moduleReceipt.moduleVersion(), "ontology-use-coverage-v2"));
    if (affectedVersion) {
      expected.put("schemaVersion", sourceSelectionVersion
          ? OntologyUsePublicationContract.sourceSelectionSchema("ontology-use-coverage-v3")
          : "ontology-use-coverage-v3");
      stage.forEach(expected.with("selectedScope").putArray("affectedTaskRefs")::add);
    }
    expected.put("operation", "CATALOG");
    expected.set("prerequisiteRuns", priorWire.deepCopy());
    if (mixed) putMixedProfile(expected, stageKinds);
    List<String> allR = manifest.tasks().stream().filter(task -> mixed ? task.kind() != OntologyUseKind.LOCAL : task.kind() == kind)
        .map(UseTaskManifest.Task::taskRef).sorted().toList();
    boolean complete = expected.path("executionComplete").booleanValue() && expected.path("contractComplete").booleanValue();
    expected.with("counts").put("plannedInManifest", allR.size());
    expected.put("requiredScopeComplete", allR.equals(stage) && complete);
    if (!OntologyPublicationSupport.json().encodeCanonical(expected).equals(OntologyPublicationSupport.json().encodeCanonical(coverage))
        || !expected.get("executionComplete").equals(resultContext.get("executionComplete"))
        || moduleReceipt.status() != (complete ? ModuleCompletionStatus.SUCCEEDED : ModuleCompletionStatus.SUCCEEDED_WITH_GAPS)
        || !moduleReceipt.gapRefs().equals(complete ? List.of() : List.of("ONTOLOGY_USE_EXECUTION_OR_CONTRACT_INCOMPLETE"))) throw invalidUse();
    verifyReferenceCatalog(catalog, outcomes);
    ObjectNode admission = OntologyPublicationSupport.standaloneDocument(
        required(files, OntologyCatalogPublisher.ADMISSION_FILE), OntologyCatalogPublisher.ADMISSION_FILE,
        OntologyCatalogPublisher.ADMISSION_TYPE, "ontology-use-admission-v2");
    admission.remove("artifactId"); admission.remove("artifactType");
    requireFields(admission, Set.of("schemaVersion", "catalogSha256", "scopeSha256", "decision"));
    ObjectNode scopeBinding = com.fasterxml.jackson.databind.node.JsonNodeFactory.instance.objectNode();
    scopeBinding.put("manifestSha256", manifest.canonicalSha256());
    scopeBinding.put("scopeReceiptSha256", receiptHash);
    scopeBinding.put("finalTaskRefsSha256", OntologyCheckpointPublisher.selectionHash(finalRefs));
    scopeBinding.put("stageTaskRefsSha256", OntologyCheckpointPublisher.selectionHash(stage));
    scopeBinding.put("operation", "CATALOG"); scopeBinding.set("readingKind", kindNode);
    if (mixed) putMixedProfile(scopeBinding, stageKinds); else scopeBinding.put("stageKind", kind.name());
    scopeBinding.set("prerequisiteRuns", priorWire.deepCopy());
    ObjectNode decision = object(admission, "decision");
    requireFields(decision, Set.of("contractVersion", "responseSetSha256", "state", "reviewBasis", "admittedRecordRefs", "admittedProgramIds"));
    if (!OntologyUsePublicationContract.matchesSchema("ontology-use-admission-v2", text(admission, "schemaVersion"))
        || !(sharedManifest ? OntologyPublicationSupport.sharedUseCatalogSha256(catalog, manifest)
            : OntologyCheckpointPublisher.hash(catalog)).equals(text(admission, "catalogSha256"))
        || !OntologyCheckpointPublisher.hash(scopeBinding).equals(text(admission, "scopeSha256"))
        || !OntologyUsePublicationContract.matchesSchema("ontology-use-catalog-v2", text(decision, "contractVersion"))
        || !responseSetSha256(outcomes).equals(text(decision, "responseSetSha256"))
        || !"WITHHELD".equals(text(decision, "state")) || !"UNREVIEWED".equals(text(decision, "reviewBasis"))
        || !emptyArray(decision, "admittedRecordRefs") || !emptyArray(decision, "admittedProgramIds")) throw invalidUse();
    var verifiedSelection = new OntologyVerifiedScopedSelection(text(scope, "scopeReceiptSha256"), finalRefs, stage, kind);
    verifyScopedProjection(checkpoint, sourceBasis, manifest, verifiedSelection, outcomes);
    return new OntologyScopedCatalogCheckpoint(manifest, outcomes, sourceBasis, checkpoint, evidence, controls,
        moduleReceipt, evidenceReceipt, reopened.payloads(), verifiedSelection,
        prerequisites, verifiedPriors);
  }

  private static void putMixedProfile(ObjectNode node, List<String> stageKinds) {
    node.put("stageProfile", "MIXED_CATALOG");
    var kinds = node.putArray("stageKinds");
    stageKinds.forEach(kinds::add);
  }

  private static void requireMixedProfile(ObjectNode node, List<String> stageKinds) {
    if (!"MIXED_CATALOG".equals(text(node, "stageProfile"))
        || !stageKinds.equals(stringArray(node, "stageKinds"))) throw invalidUse();
  }

  private static boolean readingDrivenOutcome(OntologyUsePublishedOutcome outcome) {
    ObjectNode schema = outcome.outputSchema();
    return schema != null
        && org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUseWireContract
            .readingDrivenSchemaId(outcome.kind()).equals(schema.path("$id").asText())
        && (outcome.response().isEmpty()
            || schema.path("$id").asText().equals(outcome.response().get().schemaVersion()));
  }

  private static void verifyMixedOutcomes(UseTaskManifest manifest, List<String> finalRefs,
      List<OntologyUsePublishedOutcome> outcomes, BusinessPriorDirectory priors,
      List<String> affectedTaskRefs, boolean affectedVersion) {
    Map<String, OntologyUsePublishedOutcome> authenticated =
        org.sourceanalysis.app.runtime.OntologyRunInputs.ScopedSelection.effectivePrior(priors.outcomes(), affectedTaskRefs);
    Map<String, org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUsePrerequisites.Snapshot> usable =
        org.sourceanalysis.app.runtime.OntologyRunInputs.ScopedSelection.effectivePrior(priors.snapshots(), affectedTaskRefs);
    // Rows are ordered by task ref, not by dependency level.
    for (boolean businessPass : List.of(false, true)) for (var outcome : outcomes) {
      OntologyUseKind kind = outcome.kind();
      if ((kind == OntologyUseKind.BUSINESS_BINDING) != businessPass) continue;
      List<String> dependencies = manifest.task(outcome.taskRef()).dependencyTaskRefs();
      if (new LinkedHashSet<>(dependencies).size() != dependencies.size()
          || !finalRefs.containsAll(dependencies)
          || (kind == OntologyUseKind.COMPUTATION && !dependencies.isEmpty())) throw invalidUse();
      boolean missing = false;
      for (String ref : dependencies) {
        OntologyUseKind dependencyKind = manifest.task(ref).kind();
        if ((kind == OntologyUseKind.REFERENCE && dependencyKind != OntologyUseKind.LOCAL)
            || (kind == OntologyUseKind.BUSINESS_BINDING && dependencyKind != OntologyUseKind.LOCAL
                && dependencyKind != OntologyUseKind.REFERENCE && dependencyKind != OntologyUseKind.COMPUTATION)) throw invalidUse();
        if (!usable.containsKey(ref)) missing = true;
      }
      BusinessPriorDirectory directory = new BusinessPriorDirectory(priors.verified(), priors.receipts(), authenticated, usable);
      boolean readingDrivenRecords = readingDrivenOutcome(outcome);
      if (kind == OntologyUseKind.BUSINESS_BINDING
          && businessPrerequisites(manifest, outcome.taskRef(), directory, readingDrivenRecords) == null) missing = true;
      if (outcome.status() == org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUseJobOutcome.Status.BLOCKED_BY_DEPENDENCY) {
        List<String> reasons = scopedCatalogBlockedReasons(manifest, manifest.task(outcome.taskRef()), missing);
        boolean runtimeForm = reasons.stream().anyMatch(reason -> sameCanonical(outcome.toJson(),
            OntologyUsePublishedOutcome.from(org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUseJobOutcome.blocked(
                outcome.taskRef(), kind, "ontologyEntryPair", reason)).toJson()));
        if (!runtimeForm && affectedVersion && !missing) runtimeForm = matchesCapacityReceipt(outcome);
        if (!runtimeForm && !missing && kind == OntologyUseKind.BUSINESS_BINDING) {
          verifyEmptyBusinessBinding(manifest, outcome, directory);
          runtimeForm = true;
        }
        if (!runtimeForm) throw invalidUse();
      } else {
        if (missing) throw invalidUse();
        if (kind == OntologyUseKind.BUSINESS_BINDING)
          verifyBusinessOrigin(manifest, outcome.taskRef(), outcome.sourceMap(), directory, readingDrivenRecords);
      }
      if (authenticated.putIfAbsent(outcome.taskRef(), outcome) != null) throw invalidUse();
      if (kind != OntologyUseKind.BUSINESS_BINDING && outcome.structureValid() && outcome.response().isPresent()) {
        try {
          ObjectNode validation = outcome.validation();
          JsonNode refs = validation.get("validReferenceCatalog");
          if (refs == null || !refs.isArray()) throw new IllegalArgumentException("invalid references");
          List<org.sourceanalysis.app.analysis.interpretation.ontology.OntologyRecordRef> parsed = new ArrayList<>();
          for (JsonNode item : refs) {
            if (!(item instanceof ObjectNode ref)) throw new IllegalArgumentException("invalid reference");
            requireFields(ref, Set.of("taskRef", "category", "path"));
            if (!outcome.taskRef().equals(text(ref, "taskRef"))) throw invalidUse();
            parsed.add(new org.sourceanalysis.app.analysis.interpretation.ontology.OntologyRecordRef(
                text(ref, "taskRef"), text(ref, "category"), text(ref, "path")));
          }
          validation.remove(List.of("structureValid", "contractComplete", "semanticReviewState", "validReferenceCatalog", "admission"));
          var snapshot = new org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUsePrerequisites.Snapshot(
              outcome.taskRef(), kind, outcome.response().get(), validation, parsed);
          org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUsePrerequisites.of(List.of(snapshot));
          usable.put(outcome.taskRef(), snapshot);
        } catch (IllegalArgumentException unusable) {
          // An authentic unusable response blocks only its declared dependents.
        }
      }
    }
  }

  private static List<String> scopedCatalogBlockedReasons(
      UseTaskManifest manifest, UseTaskManifest.Task task, boolean missing) {
    if (missing) return List.of("MISSING_REQUIRED_SOURCE");
    if (OntologyUseRequestAssembler.isAuthenticSingleSidedGeneralLinkResidual(manifest, task)) {
      return List.of(
          "MISSING_REQUIRED_SOURCE", "ONTOLOGY_USE_REQUEST_CAPACITY_EXCEEDED", "UNRESOLVED_USE_PAIR");
    }
    ObjectNode recipe = task.recipeMetadata();
    JsonNode candidates = recipe.get("candidates");
    if (task.kind() == OntologyUseKind.REFERENCE
        && "SOURCE_SELECTION".equals(recipe.path("kindVariant").asText())
        && candidates != null && candidates.isArray() && candidates.isEmpty()) {
      if (hasUnresolvedSourceOwnerProof(manifest, task)) {
        return List.of("MISSING_REQUIRED_SOURCE", "ONTOLOGY_USE_REQUEST_CAPACITY_EXCEEDED",
            "NO_LITERAL_CANDIDATE", "UNRESOLVED_SOURCE_OWNER");
      }
      return List.of("MISSING_REQUIRED_SOURCE", "ONTOLOGY_USE_REQUEST_CAPACITY_EXCEEDED",
          "NO_LITERAL_CANDIDATE");
    }
    if (hasUnresolvedSourceOwnerProof(manifest, task)) {
      return List.of("MISSING_REQUIRED_SOURCE", "ONTOLOGY_USE_REQUEST_CAPACITY_EXCEEDED",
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
      if (gap instanceof ObjectNode object && object.size() == 2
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

  /** Authenticated, finite L/R/C publication directory for the B profile. */
  record BusinessPriorDirectory(
      List<OntologyScopedCatalogCheckpoint.VerifiedPrerequisite> verified,
      List<ModuleReceipt> receipts,
      Map<String, OntologyUsePublishedOutcome> outcomes,
      Map<String, org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUsePrerequisites.Snapshot> snapshots) {}

  BusinessPriorDirectory reopenBusinessPriors(
      List<org.sourceanalysis.app.runtime.OntologyRunInputs.PrerequisiteRun> priors,
      SelectedSourceBasis basis, AnalysisStepPublicationReference evidence, UseTaskManifest manifest) {
    List<OntologyScopedCatalogCheckpoint.VerifiedPrerequisite> verified = new ArrayList<>();
    List<ModuleReceipt> receipts = new ArrayList<>();
    Map<String, OntologyUsePublishedOutcome> outcomes = new LinkedHashMap<>();
    Map<String, org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUsePrerequisites.Snapshot> snapshots = new LinkedHashMap<>();
    String previous = null;
    for (var prior : priors) {
      if (prior == null || (previous != null && previous.compareTo(prior.referenceKey()) >= 0)
          || !manifest.sourceKey().equals(prior.sourceKey())
          || !manifest.canonicalSha256().equals(prior.useManifestSha256())) throw invalidUse();
      previous = prior.referenceKey();
      var address = (org.sourceanalysis.app.artifact.AnalysisStepModuleAddress) prior.checkpoint().address();
      UseTaskManifest actualManifest;
      List<OntologyUsePublishedOutcome> actual;
      ModuleReceipt receipt;
      OntologyVerifiedScopedSelection selection;
      AnalysisStepPublicationReference actualEvidence;
      OntologyUseKind priorKind;
      if (address.moduleNumber() == 12 && "ontology-single-recognizer".equals(address.moduleKey())) {
        var local = reopenUses(prior.checkpoint(), basis);
        actualManifest = local.manifest(); actual = local.publishedOutcomes();
        receipt = local.verifiedCheckpointReceipt(); selection = local.verifiedScopedSelection();
        actualEvidence = local.evidencePublication(); priorKind = OntologyUseKind.LOCAL;
      } else if (address.moduleNumber() == 6 && "ontology-catalog-publisher".equals(address.moduleKey())) {
        ReopenedModulePublication raw = modules.reopen(prior.checkpoint());
        Map<String, VerifiedCanonicalPayload> rawFiles = new LinkedHashMap<>();
        for (VerifiedCanonicalPayload payload : raw.payloads()) {
          if (rawFiles.putIfAbsent(payload.descriptor().fileName(), payload) != null) throw invalidUse();
        }
        ObjectNode coverage = OntologyPublicationSupport.standaloneDocument(
            required(rawFiles, OntologyCatalogPublisher.COVERAGE_FILE), OntologyCatalogPublisher.COVERAGE_FILE,
            OntologyCatalogPublisher.COVERAGE_TYPE,
            "v9".equals(raw.receipt().moduleVersion()) || isSourceSelectionReceipt(raw.receipt())
                ? "ontology-use-coverage-v3" : "ontology-use-coverage-v2");
        JsonNode reading = coverage.get("readingKind");
        boolean mixed = reading != null && reading.isNull()
            && stringArray(object(coverage, "selectedScope"), "finalTaskRefs").stream()
                .map(manifest::task)
                .anyMatch(task -> task.kind() == OntologyUseKind.REFERENCE
                    || task.kind() == OntologyUseKind.BUSINESS_BINDING);
        if (mixed || (reading != null && reading.isTextual() && "REFERENCE".equals(reading.textValue()))) {
          var reference = reopenScopedCatalog(prior.checkpoint(), basis);
          actualManifest = reference.manifest(); actual = reference.publishedOutcomes();
          receipt = reference.verifiedCheckpointReceipt(); selection = reference.verifiedScopedSelection();
          actualEvidence = reference.evidencePublication(); priorKind = mixed ? null : OntologyUseKind.REFERENCE;
        } else if (reading != null && (reading.isNull()
            || (reading.isTextual() && "COMPUTATION".equals(reading.textValue())))) {
          var computation = reopenScopedComputation(prior.checkpoint(), basis);
          actualManifest = computation.manifest(); actual = computation.publishedOutcomes();
          receipt = computation.verifiedCheckpointReceipt(); selection = computation.verifiedScopedSelection();
          actualEvidence = computation.evidencePublication(); priorKind = OntologyUseKind.COMPUTATION;
        } else throw invalidUse();
      } else throw invalidUse();
      if (!prior.runId().equals(address.runId()) || receipt == null || !OntologyUsePublicationContract.isScopedProducer(receipt.moduleVersion())
          || selection == null || !evidence.equals(actualEvidence)
          || !manifest.sourceKey().equals(actualManifest.sourceKey())
          || !manifest.canonicalSha256().equals(actualManifest.canonicalSha256())
          || (priorKind == null && selection.readingKind() != null)
          || (priorKind == OntologyUseKind.REFERENCE && selection.readingKind() != priorKind)
          || (priorKind == OntologyUseKind.COMPUTATION && selection.readingKind() != null
              && selection.readingKind() != priorKind)) throw invalidUse();
      List<String> refs = actual.stream().map(OntologyUsePublishedOutcome::taskRef).sorted().toList();
      if (!refs.equals(selection.stageTaskRefs())
          || !OntologyCheckpointPublisher.selectionHash(refs).equals(prior.outcomeTaskRefsSha256())) throw invalidUse();
      for (var outcome : actual) {
        if (outcome.kind() != manifest.task(outcome.taskRef()).kind()
            || (priorKind == null ? outcome.kind() == OntologyUseKind.LOCAL : outcome.kind() != priorKind)
            || outcomes.putIfAbsent(outcome.taskRef(), outcome) != null) throw invalidUse();
        ObjectNode map = outcome.sourceMap();
        if (map != null && !manifest.sourceKey().equals(map.path("sourceKey").asText())) throw invalidUse();
        if (outcome.response().isPresent() && outcome.kind() == OntologyUseKind.COMPUTATION
            && (!("urn:sourceanalysis:ontology-computation-response-v1".equals(outcome.response().get().schemaVersion())
                    || org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUseWireContract
                        .readingDrivenSchemaId(OntologyUseKind.COMPUTATION).equals(outcome.response().get().schemaVersion()))
                || !outcome.response().get().schemaVersion().equals(outcome.outputSchema().path("$id").asText()))) throw invalidUse();
        if (outcome.kind() != OntologyUseKind.BUSINESS_BINDING
            && outcome.structureValid() && outcome.response().isPresent()) {
          try {
            ObjectNode validation = outcome.validation();
            JsonNode catalog = validation.get("validReferenceCatalog");
            if (catalog == null || !catalog.isArray()) throw new IllegalArgumentException("invalid references");
            List<org.sourceanalysis.app.analysis.interpretation.ontology.OntologyRecordRef> refsList = new ArrayList<>();
            for (JsonNode item : catalog) {
              if (!(item instanceof ObjectNode ref)) throw new IllegalArgumentException("invalid reference");
              requireFields(ref, Set.of("taskRef", "category", "path"));
              refsList.add(new org.sourceanalysis.app.analysis.interpretation.ontology.OntologyRecordRef(
                  text(ref, "taskRef"), text(ref, "category"), text(ref, "path")));
            }
            validation.remove(List.of("structureValid", "contractComplete", "semanticReviewState", "validReferenceCatalog", "admission"));
            var snapshot = new org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUsePrerequisites.Snapshot(
                outcome.taskRef(), outcome.kind(), outcome.response().get(), validation, refsList);
            org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUsePrerequisites.of(List.of(snapshot));
            snapshots.put(outcome.taskRef(), snapshot);
          } catch (IllegalArgumentException unusable) {
            // A failed sibling affects only tasks that depend on it.
          }
        }
      }
      receipts.add(receipt);
      verified.add(new OntologyScopedCatalogCheckpoint.VerifiedPrerequisite(prior, actual));
    }
    return new BusinessPriorDirectory(List.copyOf(verified), List.copyOf(receipts), Map.copyOf(outcomes), Map.copyOf(snapshots));
  }

  static org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUsePrerequisites businessPrerequisites(
      UseTaskManifest manifest, String taskRef, BusinessPriorDirectory directory) {
    return businessPrerequisites(manifest, taskRef, directory, false);
  }

  static org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUsePrerequisites businessPrerequisites(
      UseTaskManifest manifest, String taskRef, BusinessPriorDirectory directory, boolean readingDrivenRecords) {
    List<org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUsePrerequisites.Snapshot> snapshots = new ArrayList<>();
    List<OntologyUsePublishedOutcome> references = new ArrayList<>();
    Set<String> seen = new LinkedHashSet<>();
    boolean missing = false;
    for (String ref : manifest.task(taskRef).dependencyTaskRefs()) {
      OntologyUseKind kind = manifest.task(ref).kind();
      if (!seen.add(ref) || !(kind == OntologyUseKind.LOCAL || kind == OntologyUseKind.REFERENCE
          || kind == OntologyUseKind.COMPUTATION)) throw invalidUse();
      var snapshot = directory.snapshots().get(ref);
      var outcome = directory.outcomes().get(ref);
      if (snapshot == null || outcome == null) { missing = true; continue; }
      snapshots.add(snapshot);
      if (kind == OntologyUseKind.REFERENCE) references.add(outcome);
    }
    if (missing) return null;
    try {
      if (readingDrivenRecords)
        return org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUsePrerequisites.of(snapshots);
      return org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUsePrerequisites
          .withPublishedReferenceEndpointProofs(snapshots, references);
    } catch (IllegalArgumentException unusable) {
      return null;
    }
  }

  private static boolean matchesCapacityReceipt(OntologyUsePublishedOutcome outcome) {
    JsonNode diagnostics = outcome.validation().path("diagnostics");
    if (!diagnostics.isArray() || diagnostics.size() != 1
        || !(diagnostics.get(0).get("preparation") instanceof ObjectNode receipt)) return false;
    try {
      String phase = outcome.kind() == OntologyUseKind.LOCAL ? "ontologySingleEntry" : "ontologyEntryPair";
      return sameCanonical(outcome.toJson(), OntologyUsePublishedOutcome.from(
          org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUseJobOutcome.blockedCapacity(
              outcome.taskRef(), outcome.kind(), phase, receipt)).toJson());
    } catch (IllegalArgumentException invalid) {
      return false;
    }
  }

  private static void verifyEmptyBusinessBinding(
      UseTaskManifest manifest, OntologyUsePublishedOutcome outcome, BusinessPriorDirectory directory) {
    if (directory == null || outcome.kind() != OntologyUseKind.BUSINESS_BINDING
        || outcome.response().isPresent() || outcome.sourceMap() != null || outcome.outputSchema() != null)
      throw invalidUse();
    ObjectNode actual = outcome.toJson();
    JsonNode diagnostics = actual.path("validation").path("diagnostics");
    if (!diagnostics.isArray() || diagnostics.size() != 1
        || !(diagnostics.get(0) instanceof ObjectNode diagnostic)
        || !"NO_VALIDATED_BINDINGS".equals(diagnostic.path("code").asText())
        || !(diagnostic.get("preparation") instanceof ObjectNode receipt)) throw invalidUse();
    requireFields(receipt, Set.of("schemaVersion", "taskRef", "kind", "inputFingerprint", "blockedAt",
        "contextKey", "referenceOrigins", "availableBindingCount", "measurements"));
    if (!"ontology-use-preparation-receipt-v1".equals(text(receipt, "schemaVersion"))
        || !outcome.taskRef().equals(text(receipt, "taskRef"))
        || !"BUSINESS_BINDING".equals(text(receipt, "kind"))
        || !outcome.inputFingerprint().equals(text(receipt, "inputFingerprint"))
        || !"BINDING_SELECTION".equals(text(receipt, "blockedAt"))
        || !receipt.path("availableBindingCount").isIntegralNumber()
        || receipt.path("availableBindingCount").asInt(-1) != 0) throw invalidUse();
    ObjectNode map = com.fasterxml.jackson.databind.node.JsonNodeFactory.instance.objectNode();
    map.set("useFirstReferenceOrigins", object(receipt, "referenceOrigins").deepCopy());
    map.putObject("availableBindings");
    verifyBusinessOrigin(manifest, outcome.taskRef(), map, directory);
    ObjectNode recipe = manifest.task(outcome.taskRef()).recipeMetadata();
    String referenceTask = text(recipe, "referenceTaskRef");
    ObjectNode referenceRecipe = manifest.task(referenceTask).recipeMetadata();
    ObjectNode context = object(receipt, "contextKey");
    String variant = text(recipe, "kindVariant");
    if (!variant.equals(text(context, "kindVariant"))
        || !referenceTask.equals(text(context, "referenceTask"))) throw invalidUse();
    if ("GENERAL_LINK".equals(variant)) {
      requireFields(context, Set.of("kindVariant", "referenceTask", "pairKey"));
      if (!text(recipe, "pairKey").equals(text(context, "pairKey"))) throw invalidUse();
    } else if ("SOURCE_SELECTION".equals(variant)) {
      requireFields(context, Set.of("kindVariant", "referenceTask", "comparisonKey", "selectionKey", "selectedSource"));
      List<String> keys = new ArrayList<>();
      for (JsonNode candidate : referenceRecipe.path("candidates")) keys.add(candidate.path("candidateKey").asText());
      keys.sort(String::compareTo);
      int index = keys.indexOf(text(recipe, "candidateKey"));
      if (index < 0 || !("comparison-" + (index + 1)).equals(text(context, "comparisonKey"))
          || !text(recipe, "selectionKey").equals(text(context, "selectionKey"))) throw invalidUse();
      ObjectNode referenceMap = directory.outcomes().get(referenceTask).sourceMap();
      JsonNode selectedSource = referenceMap.path("useFirstEndpointCatalog")
          .path("comparison-" + (index + 1)).path("selectedSource");
      if (!selectedSource.isObject() || !selectedSource.equals(context.get("selectedSource"))) throw invalidUse();
    } else throw invalidUse();
    ObjectNode measurements = object(receipt, "measurements");
    requireFields(measurements, Set.of("inputJsonUtf8Bytes", "outputSchemaUtf8Bytes", "instructionsUtf8Bytes",
        "sourceTextUtf8Bytes", "bodyStoreJsonUtf8Bytes", "taskPrerequisitesJsonUtf8Bytes",
        "modelOrganizationJsonUtf8Bytes", "privateOrganizationReceiptUtf8Bytes", "organizationReceiptUtf8Bytes",
        "priorLocalJsonUtf8Bytes", "priorReferenceComputationJsonUtf8Bytes", "providerWrapperUtf8Bytes",
        "presentedUtf8Bytes", "presentedUtf16CodeUnits"));
    measurements.elements().forEachRemaining(value -> {
      if (!value.isIntegralNumber() || !value.canConvertToLong() || value.longValue() < 0) throw invalidUse();
    });
    ObjectNode expected = OntologyUsePublishedOutcome.from(
        org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUseJobOutcome.blocked(
            outcome.taskRef(), OntologyUseKind.BUSINESS_BINDING, "ontologyEntryPair", "NO_VALIDATED_BINDINGS")).toJson();
    expected.put("inputFingerprint", outcome.inputFingerprint());
    ((ObjectNode) expected.path("validation").path("diagnostics").get(0)).set("preparation", receipt.deepCopy());
    if (!sameCanonical(expected, actual)) throw invalidUse();
  }

  private static void verifyBusinessOrigin(
      UseTaskManifest manifest, String taskRef, ObjectNode map, BusinessPriorDirectory directory) {
    verifyBusinessOrigin(manifest, taskRef, map, directory, false);
  }

  private static void verifyBusinessOrigin(
      UseTaskManifest manifest, String taskRef, ObjectNode map, BusinessPriorDirectory directory,
      boolean readingDrivenRecords) {
    if (readingDrivenRecords) {
      var prerequisites = businessPrerequisites(manifest, taskRef, directory, true);
      if (prerequisites == null) throw invalidUse();
      org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUseRequestAssembler.verifyReadingDrivenAuthority(
          manifest, taskRef, map, prerequisites, null);
      return;
    }
    String ref = manifest.task(taskRef).recipeMetadata().path("referenceTaskRef").asText();
    if (ref.isBlank() || !manifest.task(taskRef).dependencyTaskRefs().contains(ref)
        || manifest.task(ref).kind() != OntologyUseKind.REFERENCE || map == null) throw invalidUse();
    OntologyUsePublishedOutcome prior = directory.outcomes().get(ref);
    if (prior == null || prior.sourceMap() == null) throw invalidUse();
    ObjectNode origins = object(map, "useFirstReferenceOrigins");
    requireFields(origins, Set.of(ref));
    ObjectNode origin = object(origins, ref);
    requireFields(origin, Set.of("sourceKey", "inputFingerprint", "responseFingerprint", "sourceMapSha256"));
    if (!manifest.sourceKey().equals(text(origin, "sourceKey"))
        || !prior.inputFingerprint().equals(text(origin, "inputFingerprint"))
        || !prior.responseFingerprint().equals(text(origin, "responseFingerprint"))
        || !OntologyCheckpointPublisher.hash(prior.sourceMap()).equals(text(origin, "sourceMapSha256"))) throw invalidUse();
    verifyBusinessBindings(manifest, taskRef, map, directory, ref, prior);
  }

  private static void verifyBusinessBindings(
      UseTaskManifest manifest, String taskRef, ObjectNode map, BusinessPriorDirectory directory,
      String ref, OntologyUsePublishedOutcome prior) {
    try {
      var prerequisites = businessPrerequisites(manifest, taskRef, directory);
      if (prerequisites == null) throw invalidUse();
      var task = manifest.task(taskRef);
      var reference = manifest.task(ref);
      ObjectNode recipe = task.recipeMetadata(), referenceRecipe = reference.recipeMetadata();
      String variant = text(recipe, "kindVariant");
      if (!variant.equals(text(referenceRecipe, "kindVariant"))) throw invalidUse();
      boolean source = "SOURCE_SELECTION".equals(variant);
      if (!source && !"GENERAL_LINK".equals(variant)) throw invalidUse();
      String sceneKey;
      if (source) {
        String candidateKey = text(recipe, "candidateKey");
        JsonNode candidates = referenceRecipe.get("candidates");
        if (candidates == null || !candidates.isArray()) throw invalidUse();
        List<String> keys = new ArrayList<>();
        JsonNode matched = null;
        for (JsonNode candidate : candidates) {
          if (!(candidate instanceof ObjectNode candidateObject)) throw invalidUse();
          String key = text(candidateObject, "candidateKey");
          if (keys.contains(key)) throw invalidUse();
          keys.add(key);
          if (candidateKey.equals(key)) matched = candidate;
        }
        keys.sort(String::compareTo);
        if (matched == null || !matched.path("candidateUseRef").equals(recipe.get("candidateUseRef"))
            || !referenceRecipe.path("selectionKey").equals(recipe.get("selectionKey"))) throw invalidUse();
        sceneKey = "comparison-" + (keys.indexOf(candidateKey) + 1);
      } else {
        sceneKey = text(recipe, "pairKey");
        if (!sceneKey.equals(text(referenceRecipe, "pairKey"))) throw invalidUse();
        if (referenceRecipe.has("leftUseRef")) {
          for (String field : List.of("pairTaskRef", "pairKey", "leftUseRef", "rightUseRef", "pairingClue"))
            if (!referenceRecipe.path(field).equals(recipe.get(field))) throw invalidUse();
        }
      }
      ObjectNode priorMap = prior.sourceMap();
      ObjectNode scene = object(object(priorMap, "useFirstEndpointCatalog"), sceneKey);
      ObjectNode catalog = object(priorMap, "useFirstEntityCatalog");
      String a = source ? "candidate" : "left", b = source ? "current" : "right";
      String firstTask = text(scene, a + "Task"), secondTask = text(scene, b + "Task");
      String firstUse = text(scene, a + "Use"), secondUse = text(scene, b + "Use");
      for (String localRef : List.of(firstTask, secondTask)) {
        if (!task.dependencyTaskRefs().contains(localRef) || !reference.dependencyTaskRefs().contains(localRef)
            || manifest.task(localRef).kind() != OntologyUseKind.LOCAL || !directory.snapshots().containsKey(localRef)) throw invalidUse();
      }
      if (!firstUse.equals(text(manifest.task(firstTask).recipeMetadata(), "currentUseRef"))
          || !secondUse.equals(text(manifest.task(secondTask).recipeMetadata(), "currentUseRef"))) throw invalidUse();
      Set<String> expectedDependencies = new LinkedHashSet<>(List.of(ref, firstTask, secondTask));
      JsonNode computations = recipe.get("computationTaskRefs");
      if (computations == null || !computations.isArray()) throw invalidUse();
      for (JsonNode computation : computations) {
        if (!computation.isTextual() || manifest.task(computation.textValue()).kind() != OntologyUseKind.COMPUTATION
            || !expectedDependencies.add(computation.textValue())) throw invalidUse();
      }
      if (expectedDependencies.size() != task.dependencyTaskRefs().size()
          || !expectedDependencies.equals(new LinkedHashSet<>(task.dependencyTaskRefs()))) throw invalidUse();
      if (source) {
        JsonNode owners = referenceRecipe.get("currentOwnerUseRefs");
        if (owners == null || !owners.isArray() || owners.size() != 1 || !owners.get(0).isTextual()
            || !secondUse.equals(owners.get(0).textValue()) || !firstUse.equals(text(recipe, "candidateUseRef"))
            || !recipe.get("candidateKey").equals(scene.get("candidateKey"))
            || !recipe.get("selectionKey").equals(scene.get("selectionKey"))) throw invalidUse();
        var local = directory.snapshots().get(secondTask);
        String selection = text(recipe, "selectionKey");
        var observation = new org.sourceanalysis.app.analysis.interpretation.ontology.OntologyRecordRef(
            secondTask, "sourceObservations", "/sourceObservations/" + selection.replace("~", "~0").replace("/", "~1"));
        if (!org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUsePrerequisites.completeRecordDirectory(
            secondTask, OntologyUseKind.LOCAL, local.response().toJson()).contains(observation)
            || !observation.toJson().equals(scene.get("selectedSource"))) throw invalidUse();
      } else if (referenceRecipe.has("leftUseRef")
          && (!firstUse.equals(text(referenceRecipe, "leftUseRef"))
              || !secondUse.equals(text(referenceRecipe, "rightUseRef")))) throw invalidUse();
      else if (!source && !referenceRecipe.has("leftUseRef")
          && (reference.entryIds().size() != 2
              || !manifest.task(firstTask).entryIds().equals(List.of(reference.entryIds().get(0)))
              || !manifest.task(secondTask).entryIds().equals(List.of(reference.entryIds().get(1))))) throw invalidUse();
      ObjectNode first = object(scene, a + "Definitions"), second = object(scene, b + "Definitions");
      verifyBusinessMembers(first, catalog, directory.snapshots().get(firstTask));
      verifyBusinessMembers(second, catalog, directory.snapshots().get(secondTask));
      var r = directory.snapshots().get(ref);
      if (r == null || prior.response().isEmpty()) throw invalidUse();
      ObjectNode response = prior.response().get().toJson();
      String root = source ? "comparisons" : "linkResults";
      JsonNode responseScene = response.path(root).path(sceneKey);
      if (!responseScene.isObject()) throw invalidUse();
      String prefix = "/" + root + "/" + sceneKey.replace("~", "~0").replace("/", "~1") + "/bindings/";
      var relations = r.validReferences().stream().filter(value -> ref.equals(value.taskRef())
          && "relations".equals(value.category()) && value.path().startsWith(prefix)
          && value.path().substring(prefix.length()).matches("(?:0|[1-9][0-9]*)/relation"))
          .sorted(java.util.Comparator.comparing(value -> value.path())).toList();
      ObjectNode expected = com.fasterxml.jackson.databind.node.JsonNodeFactory.instance.objectNode();
      for (var relation : relations) {
        JsonNode binding = response.at(relation.path().substring(0, relation.path().length() - "/relation".length()));
        String firstAlias = binding.path(source ? "sourceEntityKey" : "leftEntityKey").asText();
        String secondAlias = binding.path(source ? "currentEntityKey" : "rightEntityKey").asText();
        JsonNode firstRef = first.get(firstAlias), secondRef = second.get(secondAlias);
        if (firstRef == null || secondRef == null
            || (source && !"YES".equals(responseScene.path("sourceMatches").path(firstAlias).path("matchesSelectedSource").asText()))
            || (!source && !"HAS_BINDINGS".equals(responseScene.path("state").asText()))) throw invalidUse();
        Set<JsonNode> endpoints = new LinkedHashSet<>(List.of(firstRef, secondRef));
        JsonNode body = binding.path("relation");
        JsonNode from, to;
        if (org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUseResponse.hasProgramResolvedEndpoints(prior.response().get().schemaVersion())) {
          var resolution = org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUseResponse
              .resolveReferenceEndpoints(prior.response().get(), priorMap);
          from = resolution.fromEntityRef(relation.path()).toJson();
          to = resolution.toEntityRef(relation.path()).toJson();
        } else {
          from = body.get("fromEntityRef"); to = body.get("toEntityRef");
        }
        if (from == null || to == null || !endpoints.equals(new LinkedHashSet<>(List.of(from, to)))) throw invalidUse();
        ObjectNode entry = expected.putObject("binding-" + (expected.size() + 1));
        entry.set("relationRef", relation.toJson());
        ObjectNode owners = entry.putObject("owners");
        owners.set(source ? "SOURCE" : "LEFT", firstRef.deepCopy());
        owners.set(source ? "CURRENT" : "RIGHT", secondRef.deepCopy());
      }
      if (!sameCanonical(expected, object(map, "availableBindings"))) throw invalidUse();
    } catch (IllegalArgumentException | NullPointerException | ClassCastException failure) {
      throw invalidUse();
    }
  }

  private static void verifyBusinessMembers(ObjectNode members, ObjectNode catalog,
      org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUsePrerequisites.Snapshot local) {
    if (local == null || local.kind() != OntologyUseKind.LOCAL) throw invalidUse();
    ObjectNode response = local.response().toJson();
    Set<JsonNode> expected = new LinkedHashSet<>();
    for (var record : org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUsePrerequisites.completeRecordDirectory(
        local.taskRef(), local.kind(), response)) {
      String kind = response.at(record.path()).path("modelingKind").asText();
      if ("entities".equals(record.category()) && ("BUSINESS_ENTITY".equals(kind) || "SUBTYPE".equals(kind)))
        expected.add(record.toJson());
    }
    Set<JsonNode> actual = new LinkedHashSet<>();
    Map<Integer, JsonNode> orderedAliases = new java.util.TreeMap<>();
    members.fields().forEachRemaining(entry -> {
      if (!(entry.getValue() instanceof ObjectNode value)) throw invalidUse();
      requireFields(value, Set.of("taskRef", "category", "path"));
      if (!entry.getValue().equals(catalog.get(entry.getKey())) || !actual.add(entry.getValue())) throw invalidUse();
      if (orderedAliases.put(businessEntityAliasNumber(entry.getKey()), entry.getValue()) != null) throw invalidUse();
    });
    if (!expected.equals(actual) || !new ArrayList<>(expected).equals(new ArrayList<>(orderedAliases.values()))) throw invalidUse();
  }

  private static int businessEntityAliasNumber(String alias) {
    if (!alias.matches("entity-[1-9][0-9]*")) throw invalidUse();
    try {
      return Integer.parseInt(alias.substring("entity-".length()));
    } catch (NumberFormatException failure) {
      throw invalidUse();
    }
  }

  private static void verifyReferenceCatalog(ObjectNode catalog, List<OntologyUsePublishedOutcome> outcomes) {
    List<ObjectNode> candidates = new ArrayList<>(), metrics = new ArrayList<>(), failures = new ArrayList<>(), proposals = new ArrayList<>();
    for (OntologyUsePublishedOutcome outcome : outcomes) {
      ObjectNode map = outcome.sourceMap();
      if (outcome.response().isEmpty() || map == null) {
        ObjectNode failure = com.fasterxml.jackson.databind.node.JsonNodeFactory.instance.objectNode();
        failure.put("taskRef", outcome.taskRef()); failure.putNull("ref");
        com.fasterxml.jackson.databind.node.ArrayNode codes = failure.putArray("diagnosticCodes");
        JsonNode diagnostics = outcome.validation().get("diagnostics");
        if (diagnostics != null && diagnostics.isArray()) diagnostics.forEach(item -> {
          JsonNode code = item.get("code");
          if (code != null && code.isTextual() && !code.textValue().isBlank()) codes.add(code.textValue());
        });
        failures.add(failure);
        continue;
      }
      JsonNode refs = outcome.validation().get("validReferenceCatalog");
      if (refs == null || !refs.isArray()) throw invalidUse();
      Set<String> seen = new LinkedHashSet<>();
      for (JsonNode refNode : refs) {
        if (!(refNode instanceof ObjectNode ref)) throw invalidUse();
        requireFields(ref, Set.of("taskRef", "category", "path"));
        if (!outcome.taskRef().equals(text(ref, "taskRef")) || text(ref, "category").isBlank()
            || text(ref, "path").isBlank() || !seen.add(ref.toString())) throw invalidUse();
        ObjectNode candidate = com.fasterxml.jackson.databind.node.JsonNodeFactory.instance.objectNode();
        candidate.set("ref", ref.deepCopy()); candidate.put("responseFingerprint", outcome.responseFingerprint());
        candidate.put("sourceMapSha256", OntologyCheckpointPublisher.hash(map));
        candidate.put("semanticReviewState", "CANDIDATE_UNREVIEWED"); candidate.put("admissionState", "WITHHELD");
        candidates.add(candidate);
      }
      collectReferenceProposals(proposals, outcome.taskRef(), outcome.kind(), outcome.response().orElseThrow().toJson(), "");
      JsonNode derived = outcome.validation().path("derivedOntology").path("metrics");
      if (derived.isArray()) for (int i = 0; i < derived.size(); i++) {
        if (!(derived.get(i) instanceof ObjectNode metric)) throw invalidUse();
        JsonNode comparison = metric.get("comparisonRef"), family = metric.get("family"), owners = metric.get("ownerRefs"),
            operator = metric.get("operator"), measures = metric.get("measureRefs"), boundaries = metric.get("boundaries");
        if (comparison == null || family == null || !family.isTextual() || owners == null || !owners.isArray()
            || operator == null || !operator.isTextual() || measures == null || !measures.isArray() || boundaries == null) throw invalidUse();
        boolean bindingV2 = outcome.kind() == OntologyUseKind.BUSINESS_BINDING;
        JsonNode binding = metric.get("bindingRef");
        if (bindingV2 && !(binding instanceof ObjectNode)) throw invalidUse();
        ObjectNode value = com.fasterxml.jackson.databind.node.JsonNodeFactory.instance.objectNode();
        value.put("programId", "program-metric-" + computationMetricHash(outcome.taskRef(), comparison, operator.textValue(), measures, boundaries));
        ObjectNode source = value.putObject("source"); source.put("taskRef", outcome.taskRef());
        source.put("responseFingerprint", outcome.responseFingerprint()); source.put("validationPointer", "/derivedOntology/metrics/" + i);
        if (bindingV2) value.set("bindingRef", binding.deepCopy());
        value.set("comparisonRef", comparison.deepCopy()); value.put("family", family.textValue()); value.set("ownerRefs", owners.deepCopy());
        value.put("nature", "ANALYSIS_PROPOSAL"); value.put("operator", operator.textValue());
        value.set("measureRefs", measures.deepCopy()); value.set("boundaries", boundaries.deepCopy());
        ObjectNode dependencies = value.putObject("dependencies");
        if (bindingV2) dependencies.set("bindingRef", binding.deepCopy());
        dependencies.set("comparisonRef", comparison.deepCopy());
        dependencies.set("measureRefs", measures.deepCopy()); dependencies.set("ownerRefs", owners.deepCopy());
        value.put("semanticReviewState", "CANDIDATE_UNREVIEWED"); value.put("admissionState", "WITHHELD"); metrics.add(value);
      }
    }
    candidates.sort(java.util.Comparator.comparing((ObjectNode value) -> value.path("ref").path("taskRef").asText())
        .thenComparing(value -> value.path("ref").path("category").asText()).thenComparing(value -> value.path("ref").path("path").asText()));
    metrics.sort(java.util.Comparator.comparing(value -> value.path("programId").asText()));
    proposals.sort(java.util.Comparator.comparing((ObjectNode value) -> value.path("taskRef").asText()).thenComparing(value -> value.path("path").asText()));
    failures.sort(java.util.Comparator.comparing(value -> value.path("taskRef").asText()));
    if (candidates.stream().map(value -> value.path("ref").toString()).distinct().count() != candidates.size()
        || metrics.stream().map(value -> value.path("programId").asText()).distinct().count() != metrics.size()
        || proposals.stream().map(value -> value.path("taskRef").asText() + value.path("path").asText()).distinct().count() != proposals.size()) throw invalidUse();
    com.fasterxml.jackson.databind.node.ArrayNode expectedCandidates = com.fasterxml.jackson.databind.node.JsonNodeFactory.instance.arrayNode();
    com.fasterxml.jackson.databind.node.ArrayNode expectedMetrics = com.fasterxml.jackson.databind.node.JsonNodeFactory.instance.arrayNode();
    com.fasterxml.jackson.databind.node.ArrayNode expectedFailures = com.fasterxml.jackson.databind.node.JsonNodeFactory.instance.arrayNode();
    com.fasterxml.jackson.databind.node.ArrayNode expectedProposals = com.fasterxml.jackson.databind.node.JsonNodeFactory.instance.arrayNode();
    proposals.forEach(expectedProposals::add);
    candidates.forEach(expectedCandidates::add); metrics.forEach(expectedMetrics::add); failures.forEach(expectedFailures::add);
    if (!sameCanonical(expectedCandidates, catalog.get("candidateRecords")) || !sameCanonical(expectedMetrics, catalog.get("programMetrics"))
        || !sameCanonical(expectedFailures, catalog.get("isolatedFailures")) || !sameCanonical(expectedProposals, catalog.get("proposalRefs"))) throw invalidUse();
  }

  private static void collectReferenceProposals(List<ObjectNode> target, String taskRef, OntologyUseKind kind, JsonNode value, String pointer) {
    if (value instanceof ObjectNode object) {
      object.fields().forEachRemaining(entry -> {
        String next = pointer + "/" + entry.getKey().replace("~", "~0").replace("/", "~1");
        if ("typeCorrespondences".equals(entry.getKey()) && entry.getValue() instanceof ObjectNode values) {
          values.fields().forEachRemaining(item -> addReferenceProposal(target, taskRef, kind, next + "/" + item.getKey().replace("~", "~0").replace("/", "~1")));
        } else if ("correctionRequests".equals(entry.getKey()) && entry.getValue().isArray()) {
          for (int i = 0; i < entry.getValue().size(); i++) addReferenceProposal(target, taskRef, kind, next + "/" + i);
        }
        collectReferenceProposals(target, taskRef, kind, entry.getValue(), next);
      });
    } else if (value.isArray()) {
      for (int i = 0; i < value.size(); i++) collectReferenceProposals(target, taskRef, kind, value.get(i), pointer + "/" + i);
    }
  }

  private static void addReferenceProposal(List<ObjectNode> target, String taskRef, OntologyUseKind kind, String path) {
    ObjectNode value = com.fasterxml.jackson.databind.node.JsonNodeFactory.instance.objectNode();
    value.put("taskRef", taskRef); value.put("kind", kind.name()); value.put("path", path);
    value.put("applicationState", "PENDING_REVIEW"); target.add(value);
  }

  private static boolean sameCanonical(JsonNode left, JsonNode right) {
    return left != null && right != null && OntologyPublicationSupport.json().encodeCanonical(left)
        .equals(OntologyPublicationSupport.json().encodeCanonical(right));
  }

  private static List<org.sourceanalysis.app.runtime.OntologyRunInputs.PrerequisiteRun> parsePrerequisiteRuns(JsonNode wire) {
    if (wire == null || !wire.isArray() || wire.isEmpty()) throw invalidUse();
    List<org.sourceanalysis.app.runtime.OntologyRunInputs.PrerequisiteRun> result = new ArrayList<>();
    String previous = null;
    for (JsonNode item : wire) {
      if (!(item instanceof ObjectNode value)) throw invalidUse();
      requireFields(value, Set.of("runId", "checkpoint", "sourceKey", "useManifestSha256", "outcomeTaskRefsSha256"));
      ObjectNode checkpoint = object(value, "checkpoint");
      requireFields(checkpoint, Set.of("address", "moduleArtifactRoot", "moduleReceiptId", "moduleReceiptSha256"));
      ObjectNode address = object(checkpoint, "address");
      requireFields(address, Set.of("runId", "analysisStepKey", "moduleNumber", "moduleKey"));
      if (!address.path("moduleNumber").isInt()) throw invalidUse();
      var module = new ModulePublicationReference(
          new org.sourceanalysis.app.artifact.AnalysisStepModuleAddress(
              org.sourceanalysis.app.artifact.AnalysisRunId.parse(text(address, "runId")),
              org.sourceanalysis.app.artifact.AnalysisStepKey.parse(text(address, "analysisStepKey")),
              address.path("moduleNumber").intValue(), text(address, "moduleKey")),
          org.sourceanalysis.app.artifact.ModuleArtifactRoot.parse(text(checkpoint, "moduleArtifactRoot")),
          org.sourceanalysis.app.artifact.ModuleReceiptId.parse(text(checkpoint, "moduleReceiptId")),
          org.sourceanalysis.app.artifact.Sha256Digest.parse(text(checkpoint, "moduleReceiptSha256")));
      var prior = new org.sourceanalysis.app.runtime.OntologyRunInputs.PrerequisiteRun(
          org.sourceanalysis.app.artifact.AnalysisRunId.parse(text(value, "runId")), module,
          text(value, "sourceKey"), text(value, "useManifestSha256"), text(value, "outcomeTaskRefsSha256"));
      if (previous != null && previous.compareTo(prior.referenceKey()) >= 0) throw invalidUse();
      previous = prior.referenceKey(); result.add(prior);
    }
    return List.copyOf(result);
  }

  private static void verifyComputationCatalog(ObjectNode catalog, List<OntologyUsePublishedOutcome> outcomes) {
    List<ObjectNode> candidates = new ArrayList<>(), metrics = new ArrayList<>(), failures = new ArrayList<>();
    for (OntologyUsePublishedOutcome outcome : outcomes) {
      ObjectNode map = outcome.sourceMap();
      if (outcome.response().isEmpty() || map == null) {
        ObjectNode failure = com.fasterxml.jackson.databind.node.JsonNodeFactory.instance.objectNode();
        failure.put("taskRef", outcome.taskRef()); failure.putNull("ref");
        com.fasterxml.jackson.databind.node.ArrayNode codes = failure.putArray("diagnosticCodes");
        JsonNode diagnostics = outcome.validation().get("diagnostics");
        if (diagnostics != null && diagnostics.isArray()) diagnostics.forEach(item -> {
          JsonNode code = item.get("code");
          if (code != null && code.isTextual() && !code.textValue().isBlank()) codes.add(code.textValue());
        });
        failures.add(failure);
        continue;
      }
      JsonNode refs = outcome.validation().get("validReferenceCatalog");
      if (refs == null || !refs.isArray()) throw invalidUse();
      Set<String> seen = new LinkedHashSet<>();
      for (JsonNode refNode : refs) {
        if (!(refNode instanceof ObjectNode ref)) throw invalidUse();
        requireFields(ref, Set.of("taskRef", "category", "path"));
        if (!outcome.taskRef().equals(text(ref, "taskRef")) || text(ref, "category").isBlank()
            || text(ref, "path").isBlank() || !seen.add(ref.toString())) throw invalidUse();
        ObjectNode candidate = com.fasterxml.jackson.databind.node.JsonNodeFactory.instance.objectNode();
        candidate.set("ref", ref.deepCopy()); candidate.put("responseFingerprint", outcome.responseFingerprint());
        candidate.put("sourceMapSha256", OntologyCheckpointPublisher.hash(map));
        candidate.put("semanticReviewState", "CANDIDATE_UNREVIEWED"); candidate.put("admissionState", "WITHHELD");
        candidates.add(candidate);
      }
      JsonNode derived = outcome.validation().path("derivedOntology").path("metrics");
      if (derived.isArray()) for (int i = 0; i < derived.size(); i++) {
        if (!(derived.get(i) instanceof ObjectNode metric)) throw invalidUse();
        JsonNode comparison = metric.get("comparisonRef"), family = metric.get("family"), owners = metric.get("ownerRefs"),
            operator = metric.get("operator"), measures = metric.get("measureRefs"), boundaries = metric.get("boundaries");
        if (comparison == null || family == null || !family.isTextual() || owners == null || !owners.isArray()
            || operator == null || !operator.isTextual() || measures == null || !measures.isArray() || boundaries == null) throw invalidUse();
        ObjectNode value = com.fasterxml.jackson.databind.node.JsonNodeFactory.instance.objectNode();
        value.put("programId", "program-metric-" + computationMetricHash(outcome.taskRef(), comparison, operator.textValue(), measures, boundaries));
        ObjectNode source = value.putObject("source"); source.put("taskRef", outcome.taskRef());
        source.put("responseFingerprint", outcome.responseFingerprint()); source.put("validationPointer", "/derivedOntology/metrics/" + i);
        value.set("comparisonRef", comparison.deepCopy()); value.put("family", family.textValue()); value.set("ownerRefs", owners.deepCopy());
        value.put("nature", "ANALYSIS_PROPOSAL"); value.put("operator", operator.textValue());
        value.set("measureRefs", measures.deepCopy()); value.set("boundaries", boundaries.deepCopy());
        ObjectNode dependencies = value.putObject("dependencies"); dependencies.set("comparisonRef", comparison.deepCopy());
        dependencies.set("measureRefs", measures.deepCopy()); dependencies.set("ownerRefs", owners.deepCopy());
        value.put("semanticReviewState", "CANDIDATE_UNREVIEWED"); value.put("admissionState", "WITHHELD"); metrics.add(value);
      }
    }
    candidates.sort(java.util.Comparator.comparing((ObjectNode value) -> value.path("ref").path("taskRef").asText())
        .thenComparing(value -> value.path("ref").path("category").asText()).thenComparing(value -> value.path("ref").path("path").asText()));
    metrics.sort(java.util.Comparator.comparing(value -> value.path("programId").asText()));
    failures.sort(java.util.Comparator.comparing(value -> value.path("taskRef").asText()));
    if (candidates.stream().map(value -> value.path("ref").toString()).distinct().count() != candidates.size()
        || metrics.stream().map(value -> value.path("programId").asText()).distinct().count() != metrics.size()) throw invalidUse();
    com.fasterxml.jackson.databind.node.ArrayNode expectedCandidates = com.fasterxml.jackson.databind.node.JsonNodeFactory.instance.arrayNode();
    com.fasterxml.jackson.databind.node.ArrayNode expectedMetrics = com.fasterxml.jackson.databind.node.JsonNodeFactory.instance.arrayNode();
    com.fasterxml.jackson.databind.node.ArrayNode expectedFailures = com.fasterxml.jackson.databind.node.JsonNodeFactory.instance.arrayNode();
    candidates.forEach(expectedCandidates::add); metrics.forEach(expectedMetrics::add); failures.forEach(expectedFailures::add);
    if (!expectedCandidates.equals(catalog.get("candidateRecords")) || !expectedMetrics.equals(catalog.get("programMetrics"))
        || !expectedFailures.equals(catalog.get("isolatedFailures")) || !emptyArray(catalog, "proposalRefs")) throw invalidUse();
  }

  private static String computationMetricHash(String taskRef, JsonNode comparison, String operator,
      JsonNode measures, JsonNode boundaries) {
    try {
      java.security.MessageDigest digest = java.security.MessageDigest.getInstance("SHA-256");
      for (byte[] bytes : List.of("ontology-program-metric-v1".getBytes(java.nio.charset.StandardCharsets.UTF_8),
          taskRef.getBytes(java.nio.charset.StandardCharsets.UTF_8),
          OntologyPublicationSupport.json().encodeCanonical(comparison).copyToByteArray(),
          operator.getBytes(java.nio.charset.StandardCharsets.UTF_8),
          OntologyPublicationSupport.json().encodeCanonical(measures).copyToByteArray(),
          OntologyPublicationSupport.json().encodeCanonical(boundaries).copyToByteArray())) {
        digest.update(java.nio.ByteBuffer.allocate(Long.BYTES).putLong(bytes.length).array()); digest.update(bytes);
      }
      return java.util.HexFormat.of().formatHex(digest.digest());
    } catch (java.security.NoSuchAlgorithmException impossible) {
      throw new IllegalStateException("SHA-256 is unavailable", impossible);
    }
  }

  /** Inspect only a Store-authenticated receipt; a schema label alone is not authority. */
  public static boolean isSourceSelectionReceipt(ModuleReceipt receipt) {
    if (receipt == null || !OntologyUsePublicationContract.PRODUCER.equals(receipt.moduleVersion())) return false;
    if (receipt.payloadArtifacts().stream().noneMatch(d -> OntologyCatalogPublisher.COVERAGE_FILE.equals(d.fileName())
        && OntologyUsePublicationContract.isSourceSelectionAffectedPublication(receipt.moduleVersion(), d.schemaVersion()))) return false;
    Map<String, String[]> expected = Map.of(
        OntologyCatalogPublisher.CATALOG_FILE, new String[] {OntologyCatalogPublisher.CATALOG_TYPE,
            OntologyUsePublicationContract.SHARED_MATERIALS_CATALOG_SCHEMA},
        OntologyCatalogPublisher.COVERAGE_FILE, new String[] {OntologyCatalogPublisher.COVERAGE_TYPE,
            OntologyUsePublicationContract.SOURCE_SELECTION_COVERAGE_SCHEMA},
        OntologyCatalogPublisher.PAIR_RESULTS_FILE, new String[] {OntologyCatalogPublisher.PAIR_RESULTS_TYPE,
            OntologyUsePublicationContract.semanticSchema("ontology-use-round-result-v3")},
        OntologyCatalogPublisher.SOURCE_MAP_FILE, new String[] {OntologyCatalogPublisher.SOURCE_MAP_TYPE,
            OntologyUsePublicationContract.semanticSchema("ontology-use-source-map-v2")},
        OntologyCatalogPublisher.ADMISSION_FILE, new String[] {OntologyCatalogPublisher.ADMISSION_TYPE,
            OntologyUsePublicationContract.semanticSchema("ontology-use-admission-v2")});
    if (receipt.controls() == null || !OntologyUsePublicationContract.sourceSelectionPolicies(
        new org.sourceanalysis.app.artifact.CanonicalJsonCodec()).reference()
        .equals(receipt.controls().artifactPolicyRegistryRef())) return false;
    Set<String> seen = new LinkedHashSet<>();
    for (var descriptor : receipt.payloadArtifacts()) {
      String[] spec = expected.get(descriptor.fileName());
      if (spec == null || !seen.add(descriptor.fileName()) || !spec[0].equals(descriptor.artifactType())
          || !spec[1].equals(descriptor.schemaVersion())
          || (descriptor.fileName().endsWith(".jsonl")
              ? org.sourceanalysis.app.artifact.CanonicalMediaType.APPLICATION_X_NDJSON
              : org.sourceanalysis.app.artifact.CanonicalMediaType.APPLICATION_JSON) != descriptor.mediaType()) return false;
    }
    return seen.equals(expected.keySet());
  }

  private static void checkPayload(VerifiedCanonicalPayload payload, String type, String schema) {
    if (!type.equals(payload.descriptor().artifactType()) || !OntologyUsePublicationContract.matchesSchema(schema, payload.descriptor().schemaVersion())) throw invalidUse();
  }

  private OntologyUseCheckpoint reopenScopedLocal(ModulePublicationReference checkpoint,
      SelectedSourceBasis sourceBasis, ReopenedModulePublication reopened) {
    if (!checkpoint.equals(reopened.reference())
        || !checkpoint.address().equals(reopened.receipt().address())
        || !checkpoint.moduleReceiptId().equals(reopened.receipt().moduleReceiptId())
        || !checkpoint.moduleArtifactRoot().equals(reopened.receipt().moduleArtifactRoot())
        || (reopened.receipt().status() != ModuleCompletionStatus.SUCCEEDED
            && reopened.receipt().status() != ModuleCompletionStatus.SUCCEEDED_WITH_GAPS)) throw invalidUse();
    boolean affectedVersion = "v9".equals(reopened.receipt().moduleVersion());
    Map<String, VerifiedCanonicalPayload> payloads = payloads(reopened.payloads());
    UseTaskManifest manifest = OntologyPublicationSupport.scopedUseManifest(
        required(payloads, OntologyPublicationSupport.MANIFEST_FILE));
    if (!manifest.sourceKey().equals(OntologyPublicationSupport.sourceKeyFor(sourceBasis))) throw invalidUse();
    ObjectNode coverage = OntologyPublicationSupport.standaloneDocument(
        required(payloads, OntologyPublicationSupport.COVERAGE_FILE), OntologyPublicationSupport.COVERAGE_FILE,
        OntologyPublicationSupport.COVERAGE_TYPE,
        affectedVersion ? "ontology-use-coverage-v3" : "ontology-use-coverage-v2");
    coverage.remove("artifactId"); coverage.remove("artifactType");
    ObjectNode scope = object(coverage, "selectedScope");
    requireFields(scope, affectedVersion
        ? Set.of("mode", "receipt", "scopeReceiptSha256", "explicitLegacyTaskRefs",
            "finalTaskRefs", "finalTaskRefsSha256", "stageTaskRefs", "stageTaskRefsSha256", "affectedTaskRefs")
        : Set.of("mode", "receipt", "scopeReceiptSha256", "explicitLegacyTaskRefs",
            "finalTaskRefs", "finalTaskRefsSha256", "stageTaskRefs", "stageTaskRefsSha256"));
    ObjectNode receipt = object(scope, "receipt");
    if (!"FRONTEND_REGISTERED".equals(text(scope, "mode"))
        || !OntologyCheckpointPublisher.hash(receipt).equals(text(scope, "scopeReceiptSha256"))) throw invalidUse();
    List<String> direct = verifyScopedReceipt(manifest, receipt);
    List<String> restrictions = stringArray(scope, "explicitLegacyTaskRefs");
    List<String> finalRefs = stringArray(scope, "finalTaskRefs");
    List<String> stage = stringArray(scope, "stageTaskRefs");
    if (!finalRefs.equals(OntologyCheckpointPublisher.scopedFinalRefs(manifest, direct, restrictions))
        || !OntologyCheckpointPublisher.selectionHash(finalRefs).equals(text(scope, "finalTaskRefsSha256"))
        || stage.isEmpty()
        || (affectedVersion
            ? (!stage.equals(stringArray(scope, "affectedTaskRefs"))
                || !finalRefs.containsAll(stage)
                || stage.stream().anyMatch(ref -> manifest.task(ref).kind() != OntologyUseKind.LOCAL))
            : !stage.equals(finalRefs.stream().filter(ref -> manifest.task(ref).kind() == OntologyUseKind.LOCAL).toList()))
        || !OntologyCheckpointPublisher.selectionHash(stage).equals(text(scope, "stageTaskRefsSha256"))) throw invalidUse();
    JsonNode kindNode = coverage.get("readingKind");
    if (kindNode == null || !(kindNode.isNull() || (kindNode.isTextual() && "LOCAL".equals(kindNode.textValue())))) throw invalidUse();
    OntologyUseKind kind = kindNode.isNull() ? null : OntologyUseKind.LOCAL;
    if (!"SINGLE".equals(text(coverage, "operation")) || !emptyArray(coverage, "prerequisiteRuns")
        || !coverage.path("firstCheckpoint").isNull()) throw invalidUse();
    AnalysisStepPublicationReference evidence = OntologyPublicationSupport.metadataValue(
        object(coverage, "evidencePublication"), AnalysisStepPublicationReference.class);
    SelectedSourceBasis storedBasis = OntologyPublicationSupport.metadataValue(object(coverage, "sourceBasis"), SelectedSourceBasis.class);
    ArtifactControls controls = OntologyPublicationSupport.metadataValue(object(coverage, "controls"), ArtifactControls.class);
    if (!sourceBasis.equals(storedBasis) || !controls.equals(reopened.receipt().controls())
        || !OntologyPublicationSupport.metadataNode(sourceBasis).equals(object(coverage, "sourceBasis"))) throw invalidUse();
    VerifiedCanonicalPayload resultsPayload = required(payloads, OntologyPublicationSupport.RESULTS_FILE);
    if (!OntologyPublicationSupport.RESULTS_TYPE.equals(resultsPayload.descriptor().artifactType())
        || !OntologyUsePublicationContract.matchesSchema("ontology-use-round-result-v2", resultsPayload.descriptor().schemaVersion())) throw invalidUse();
    List<ObjectNode> rows = OntologyPublicationSupport.parseCanonicalJsonl(resultsPayload.canonicalUtf8());
    if (rows.isEmpty()) throw invalidUse();
    ObjectNode header = rows.get(0);
    requireExact(header, Set.of("schemaVersion", "artifactType", "recordKind", "context"),
        "ontology-use-round-result-v2", OntologyPublicationSupport.RESULTS_TYPE, "HEADER");
    ObjectNode context = object(header, "context");
    requireFields(context, Set.of("sourceKey", "manifestSha256", "scopeReceiptSha256", "operation",
        "readingKind", "prerequisiteRuns", "selectedTaskRefs", "outcomeCount", "executionComplete"));
    if (!manifest.sourceKey().equals(text(context, "sourceKey"))
        || !manifest.canonicalSha256().equals(text(context, "manifestSha256"))
        || !text(scope, "scopeReceiptSha256").equals(text(context, "scopeReceiptSha256"))
        || !"SINGLE".equals(text(context, "operation")) || !kindNode.equals(context.get("readingKind"))
        || !emptyArray(context, "prerequisiteRuns") || !stage.equals(stringArray(context, "selectedTaskRefs"))
        || count(context, "outcomeCount") != rows.size() - 1 || !context.path("executionComplete").isBoolean()) throw invalidUse();
    List<OntologyUsePublishedOutcome> outcomes = new ArrayList<>();
    Set<String> seen = new LinkedHashSet<>();
    for (int i = 1; i < rows.size(); i++) {
      ObjectNode row = rows.get(i);
      requireExact(row, Set.of("schemaVersion", "artifactType", "recordKind", "outcome", "outcomeSha256",
          "sourceMapSha256", "sourceMap", "outcomeWireVersion"),
          "ontology-use-round-result-v2", OntologyPublicationSupport.RESULTS_TYPE, "OUTCOME");
      if (!"ontology-use-published-outcome-v1".equals(text(row, "outcomeWireVersion"))) throw invalidUse();
      ObjectNode outcomeJson = object(row, "outcome");
      if (!OntologyCheckpointPublisher.hash(outcomeJson).equals(text(row, "outcomeSha256"))) throw invalidUse();
      ObjectNode sourceMap = nullableObject(row, "sourceMap");
      JsonNode mapHash = row.get("sourceMapSha256");
      if (sourceMap == null ? mapHash == null || !mapHash.isNull()
          : mapHash == null || !mapHash.isTextual() || !OntologyCheckpointPublisher.hash(sourceMap).equals(mapHash.textValue())) throw invalidUse();
      OntologyUsePublishedOutcome outcome = OntologyUsePublishedOutcome.reopen(outcomeJson, sourceMap);
      if (affectedVersion && outcome.validation().path("diagnostics").findValue("preparation") != null
          && !matchesCapacityReceipt(outcome)) throw invalidUse();
      if (outcome.kind() != OntologyUseKind.LOCAL || manifest.task(outcome.taskRef()).kind() != outcome.kind()
          || !seen.add(outcome.taskRef())) throw invalidUse();
      outcomes.add(outcome);
    }
    if (!stage.equals(outcomes.stream().map(OntologyUsePublishedOutcome::taskRef).toList())) throw invalidUse();
    ObjectNode expected = OntologyCheckpointPublisher.scopedCoverage(evidence, sourceBasis, controls,
        manifest, outcomes, receipt, restrictions, finalRefs, stage, kind);
    expected.put("schemaVersion", OntologyUsePublicationContract.schemaForProducer(
        reopened.receipt().moduleVersion(), "ontology-use-coverage-v2"));
    if (affectedVersion) {
      expected.put("schemaVersion", "ontology-use-coverage-v3");
      stage.forEach(expected.with("selectedScope").putArray("affectedTaskRefs")::add);
    }
    if (!Arrays.equals(
            OntologyPublicationSupport.json().encodeCanonical(expected).copyToByteArray(),
            OntologyPublicationSupport.json().encodeCanonical(coverage).copyToByteArray())
        || !coverage.get("executionComplete").equals(context.get("executionComplete"))) throw invalidUse();
    boolean complete = coverage.path("executionComplete").booleanValue() && coverage.path("contractComplete").booleanValue();
    if (reopened.receipt().status() != (complete ? ModuleCompletionStatus.SUCCEEDED : ModuleCompletionStatus.SUCCEEDED_WITH_GAPS)
        || !reopened.receipt().gapRefs().equals(complete ? List.of() : List.of("ONTOLOGY_USE_EXECUTION_OR_CONTRACT_INCOMPLETE"))) throw invalidUse();
    OntologyPublicationSupport.requireStepIdentity(evidence, 5, "BUSINESS_FLOWS");
    ReopenedAnalysisStepPublication reopenedEvidence = steps.reopen(evidence);
    if (!evidence.equals(reopenedEvidence.reference())) throw invalidUse();
    verifyEvidenceBasis(reopenedEvidence, sourceBasis);
    OntologyUseSelection selection = new OntologyUseSelection(List.of(), List.of(), stage);
    var verifiedSelection = new OntologyVerifiedScopedSelection(text(scope, "scopeReceiptSha256"), finalRefs, stage, kind);
    verifyScopedProjection(checkpoint, sourceBasis, manifest, verifiedSelection, outcomes);
    return new OntologyUseCheckpoint(manifest, outcomes, evidence, sourceBasis, checkpoint, controls, selection,
        verifiedCheckpointReceipt(checkpoint, controls, reopened.receipt()),
        verifiedEvidenceReceipt(evidence, reopenedEvidence.receipt()),
        verifiedSelection);
  }

  static void verifyEvidenceBasis(ReopenedAnalysisStepPublication evidence, SelectedSourceBasis basis) {
    if (basis.kind() != SelectedSourceBasis.Kind.PREPARED_V1
        || !evidence.receipt().upstreamAnalysisStepReferences().contains(basis.preparedSource().publication())) throw invalidUse();
    List<VerifiedCanonicalPayload> indexes = evidence.semanticPayloads().stream()
        .filter(payload -> "entry-evidence-index.json".equals(payload.descriptor().fileName())
            && "ENTRY_EVIDENCE_INDEX".equals(payload.descriptor().artifactType())
            && Set.of("entry-evidence-index-v1", "entry-evidence-index-v2",
                org.sourceanalysis.app.analysis.material.publish.EntryEvidenceContract.FRONTEND_CONTEXT_INDEX_SCHEMA)
            .contains(payload.descriptor().schemaVersion()))
        .toList();
    if (indexes.size() != 1) throw invalidUse();
    JsonNode parsed = OntologyPublicationSupport.json().parseCanonical(indexes.get(0).canonicalUtf8());
    if (!(parsed instanceof ObjectNode index) || !(index.get("header") instanceof ObjectNode header)
        || !(header.get("sourceBasis") instanceof ObjectNode actual)) throw invalidUse();
    ObjectNode expected = org.sourceanalysis.app.runtime.OntologyRuntimeCodec.encodeSelectedSourceBasis(basis);
    if (!actual.has("legacyCapture")) expected.remove("legacyCapture");
    JsonNode inventoryPublication = header.path("sourceInventory").path("publication");
    if (!expected.equals(actual) || !basis.snapshotId().value().equals(header.path("sourceSnapshotId").asText())
        || (!expected.path("preparedSource").path("publication").equals(inventoryPublication)
            && !OntologyPublicationSupport.metadataNode(basis.preparedSource().publication()).equals(inventoryPublication))) throw invalidUse();
  }

  private static boolean emptyArray(ObjectNode node, String field) {
    return node.path(field).isArray() && node.path(field).isEmpty();
  }

  private static List<String> verifyScopedReceipt(UseTaskManifest manifest, ObjectNode receipt) {
    requireFields(receipt, Set.of("schemaVersion", "sourceKey", "materialFingerprint", "sourceMapSha256",
        "manifestFingerprint", "pageEntryIds", "additionalEntryIds", "entryIds", "directTaskRefs",
        "dependencyAdditions", "taskRefs", "excludedTaskRefs", "gaps"));
    if (!"ontology-use-scope-selection-v1".equals(text(receipt, "schemaVersion"))
        || !manifest.sourceKey().equals(text(receipt, "sourceKey"))
        || !manifest.materialFingerprint().equals(text(receipt, "materialFingerprint"))
        || !manifest.fingerprint().equals(text(receipt, "manifestFingerprint"))
        || !text(receipt, "sourceMapSha256").matches("[0-9a-f]{64}") || org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUseScopeSelection.hasBlockingGaps(receipt.get("gaps"))) throw invalidUse();
    List<String> pages = stringArray(receipt, "pageEntryIds");
    List<String> additional = stringArray(receipt, "additionalEntryIds");
    java.util.TreeSet<String> entries = new java.util.TreeSet<>(pages); entries.addAll(additional);
    if (!List.copyOf(entries).equals(stringArray(receipt, "entryIds"))) throw invalidUse();
    List<String> direct = manifest.tasks().stream().filter(task -> !task.entryIds().isEmpty()
        && entries.containsAll(task.entryIds())).map(UseTaskManifest.Task::taskRef).sorted().toList();
    if (!direct.equals(stringArray(receipt, "directTaskRefs"))) throw invalidUse();
    java.util.TreeSet<String> selected = new java.util.TreeSet<>(direct);
    java.util.ArrayDeque<String> pending = new java.util.ArrayDeque<>(direct);
    java.util.TreeMap<String, java.util.TreeSet<String>> parents = new java.util.TreeMap<>();
    while (!pending.isEmpty()) {
      String parent = pending.removeFirst();
      for (String dep : manifest.task(parent).dependencyTaskRefs()) {
        if (!direct.contains(dep)) parents.computeIfAbsent(dep, ignored -> new java.util.TreeSet<>()).add(parent);
        if (selected.add(dep)) pending.add(dep);
      }
    }
    com.fasterxml.jackson.databind.node.ArrayNode additions = com.fasterxml.jackson.databind.node.JsonNodeFactory.instance.arrayNode();
    parents.forEach((ref, requiredBy) -> {
      ObjectNode item = additions.addObject(); item.put("taskRef", ref);
      requiredBy.forEach(item.putArray("requiredByTaskRefs")::add);
    });
    java.util.TreeSet<String> excluded = new java.util.TreeSet<>();
    manifest.tasks().forEach(task -> excluded.add(task.taskRef())); excluded.removeAll(selected);
    if (!additions.equals(receipt.get("dependencyAdditions"))
        || !List.copyOf(selected).equals(stringArray(receipt, "taskRefs"))
        || !List.copyOf(excluded).equals(stringArray(receipt, "excludedTaskRefs"))) throw invalidUse();
    return direct;
  }

  private static ModuleReceipt verifiedCheckpointReceipt(
      ModulePublicationReference checkpoint, ArtifactControls controls, ModuleReceipt receipt) {
    if (receipt == null
        || !checkpoint.address().equals(receipt.address())
        || !checkpoint.moduleReceiptId().equals(receipt.moduleReceiptId())
        || !checkpoint.moduleArtifactRoot().equals(receipt.moduleArtifactRoot())
        || !controls.equals(receipt.controls())) {
      throw invalidUse();
    }
    return receipt;
  }

  private static AnalysisStepReceipt verifiedEvidenceReceipt(
      AnalysisStepPublicationReference evidence, AnalysisStepReceipt receipt) {
    if (receipt == null
        || !evidence.address().equals(receipt.address())
        || !evidence.analysisStepReceiptId().equals(receipt.analysisStepReceiptId())
        || !evidence.analysisStepArtifactRoot().equals(receipt.analysisStepArtifactRoot())) {
      throw invalidUse();
    }
    return receipt;
  }

  private static boolean frozenEvidenceControls(
      OntologyTaskManifest manifest, ArtifactControls controls) {
    ObjectNode wire = com.fasterxml.jackson.databind.node.JsonNodeFactory.instance.objectNode();
    wire.put("toolchainSha256", controls.toolchainSha256().value());
    wire.put("profileSha256", controls.profileSha256().value());
    wire.put("schemaBundleSha256", controls.schemaBundleSha256().value());
    if (controls.promptBundleSha256() == null) wire.putNull("promptBundleSha256");
    else wire.put("promptBundleSha256", controls.promptBundleSha256().value());
    wire.putObject("artifactPolicyRegistryRef")
        .put("artifactId", controls.artifactPolicyRegistryRef().artifactId().value())
        .put("sha256", controls.artifactPolicyRegistryRef().sha256().value());
    return wire.equals(manifest.provenance().path("controls"));
  }

  private static OntologyRoundResultSet parseResults(
      ImmutableBytes bytes, OntologyTaskManifest manifest) {
    List<ObjectNode> records = OntologyPublicationSupport.parseCanonicalJsonl(bytes);
    if (records.isEmpty()) {
      throw invalid();
    }
    ObjectNode header = records.get(0);
    if (!"HEADER".equals(text(header, "recordKind"))
        || !OntologyPublicationSupport.RESULTS_SCHEMA.equals(text(header, "schemaVersion"))
        || !OntologyPublicationSupport.RESULTS_TYPE.equals(text(header, "artifactType"))
        || !(header.get("context") instanceof ObjectNode)) {
      throw invalid();
    }
    List<OntologyJobOutcome> outcomes = new java.util.ArrayList<>();
    for (int index = 1; index < records.size(); index++) {
      ObjectNode record = records.get(index);
      if (!"OUTCOME".equals(text(record, "recordKind"))
          || !OntologyPublicationSupport.RESULTS_SCHEMA.equals(text(record, "schemaVersion"))
          || !OntologyPublicationSupport.RESULTS_TYPE.equals(text(record, "artifactType"))
          || !(record.get("outcome") instanceof ObjectNode outcomeJson)) {
        throw invalid();
      }
      String expectedHash =
          OntologyPublicationSupport.sha256Hex(
              OntologyPublicationSupport.json().encodeCanonical(outcomeJson).copyToByteArray());
      if (!expectedHash.equals(text(record, "outcomeSha256"))) {
        throw invalid();
      }
      OntologyJobOutcome outcome = OntologyJobOutcome.fromJson(outcomeJson);
      if (!outcomeJson.equals(outcome.toJson())) {
        throw invalid();
      }
      outcomes.add(outcome);
    }
    OntologyRoundResultSet result = new OntologyRoundResultSet(outcomes);
    OntologyPublicationSupport.validateSingles(manifest, result);
    if (!Arrays.equals(
        bytes.copyToByteArray(),
        OntologyPublicationSupport.canonicalJsonl(
                OntologyPublicationSupport.singleResultRecords(manifest, result))
            .copyToByteArray())) {
      throw invalid();
    }
    return result;
  }

  private static Map<String, VerifiedCanonicalPayload> payloads(
      List<VerifiedCanonicalPayload> values) {
    if (values.size() != 3) {
      throw invalid();
    }
    Map<String, VerifiedCanonicalPayload> result = new LinkedHashMap<>();
    for (VerifiedCanonicalPayload value : values) {
      if (result.putIfAbsent(value.descriptor().fileName(), value) != null) {
        throw invalid();
      }
    }
    if (!result
        .keySet()
        .equals(
            java.util.Set.of(
                OntologyPublicationSupport.MANIFEST_FILE,
                OntologyPublicationSupport.RESULTS_FILE,
                OntologyPublicationSupport.COVERAGE_FILE))) {
      throw invalid();
    }
    return result;
  }

  private static VerifiedCanonicalPayload required(
      Map<String, VerifiedCanonicalPayload> values, String name) {
    VerifiedCanonicalPayload value = values.get(name);
    if (value == null) {
      throw invalid();
    }
    return value;
  }

  private static ObjectNode object(ObjectNode value, String field) {
    JsonNode node = value.get(field);
    if (!(node instanceof ObjectNode object)) {
      throw invalid();
    }
    return object;
  }

  private static String text(ObjectNode value, String field) {
    JsonNode node = value.get(field);
    if (node == null || !node.isTextual() || node.textValue().isBlank()) {
      throw invalid();
    }
    return node.textValue();
  }

  private static void requireExact(
      ObjectNode value,
      Set<String> fields,
      String schemaVersion,
      String artifactType,
      String recordKind) {
    requireFields(value, fields);
    if (!OntologyUsePublicationContract.matchesSchema(schemaVersion, text(value, "schemaVersion"))
        || !artifactType.equals(text(value, "artifactType"))
        || !recordKind.equals(text(value, "recordKind"))) {
      throw invalidUse();
    }
  }

  private static void requireFields(ObjectNode value, Set<String> expected) {
    Set<String> actual = new LinkedHashSet<>();
    value.fieldNames().forEachRemaining(actual::add);
    if (!actual.equals(expected)) throw invalidUse();
  }

  private static List<String> stringArray(ObjectNode value, String field) {
    JsonNode node = value.get(field);
    if (!(node instanceof com.fasterxml.jackson.databind.node.ArrayNode array)) throw invalidUse();
    List<String> result = new ArrayList<>();
    String previous = null;
    for (JsonNode item : array) {
      if (!item.isTextual()
          || item.textValue().isBlank()
          || (previous != null && previous.compareTo(item.textValue()) >= 0)) {
        throw invalidUse();
      }
      previous = item.textValue();
      result.add(item.textValue());
    }
    return List.copyOf(result);
  }

  private static int count(ObjectNode value, String field) {
    JsonNode node = value.get(field);
    if (node == null || !node.isIntegralNumber() || !node.canConvertToInt() || node.intValue() < 0) {
      throw invalidUse();
    }
    return node.intValue();
  }

  private static ObjectNode nullableObject(ObjectNode value, String field) {
    JsonNode node = value.get(field);
    if (node == null) throw invalidUse();
    if (node.isNull()) return null;
    if (!(node instanceof ObjectNode object)) throw invalidUse();
    return object.deepCopy();
  }

  private static OntologyUseSelection selection(ObjectNode coverage) {
    ObjectNode scope = object(coverage, "selectedScope");
    requireFields(scope, Set.of("oldTaskRefs", "expandedTaskRefs", "expandedSelectionSha256"));
    ObjectNode old = object(scope, "oldTaskRefs");
    requireFields(old, Set.of("singleTaskRefs", "pairTaskRefs"));
    OntologyUseSelection selection =
        new OntologyUseSelection(
            stringArray(old, "singleTaskRefs"),
            stringArray(old, "pairTaskRefs"),
            stringArray(scope, "expandedTaskRefs"));
    if (!OntologyCheckpointPublisher.selectionHash(selection.selectedUseTaskRefs())
        .equals(text(scope, "expandedSelectionSha256"))) {
      throw invalidUse();
    }
    return selection;
  }

  /** Hashes the canonical outcome array without retaining the entire array or its bytes. */
  private static String responseSetSha256(List<OntologyUsePublishedOutcome> outcomes) {
    try {
      java.security.MessageDigest digest = java.security.MessageDigest.getInstance("SHA-256");
      var output = new java.security.DigestOutputStream(java.io.OutputStream.nullOutputStream(), digest);
      output.write('[');
      boolean first = true;
      for (OntologyUsePublishedOutcome outcome : outcomes) {
        if (!first) output.write(',');
        first = false;
        OntologyPublicationSupport.json().writeCanonical(outcome.toJson(), output);
      }
      output.write(']');
      return java.util.HexFormat.of().formatHex(digest.digest());
    } catch (java.io.IOException | java.security.NoSuchAlgorithmException failure) {
      throw new IllegalStateException("cannot hash ontology response set", failure);
    }
  }

  private static IllegalArgumentException invalidUse() {
    return new IllegalArgumentException("ontology use checkpoint is invalid");
  }

  private static IllegalArgumentException invalid() {
    return new IllegalArgumentException("ontology single checkpoint is invalid");
  }
}
