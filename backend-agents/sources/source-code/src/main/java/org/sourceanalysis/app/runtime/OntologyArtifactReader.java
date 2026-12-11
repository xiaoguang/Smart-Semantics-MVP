package org.sourceanalysis.app.runtime;

import org.sourceanalysis.app.analysis.knowledge.OntologyUsePublicationContract;

import com.fasterxml.jackson.core.JsonFactory;
import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.core.JsonToken;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.LinkedHashSet;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUseJobOutcome;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUseKind;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUsePublishedOutcome;
import org.sourceanalysis.app.analysis.interpretation.ontology.UseTaskManifest;
import org.sourceanalysis.app.analysis.knowledge.OntologyAdmissionDecision;
import org.sourceanalysis.app.analysis.knowledge.OntologyBusinessViewImport;
import org.sourceanalysis.app.analysis.knowledge.OntologyCatalogCodec;
import org.sourceanalysis.app.analysis.knowledge.OntologyCatalogConsolidator;
import org.sourceanalysis.app.analysis.knowledge.OntologyCatalogPublisher;
import org.sourceanalysis.app.analysis.knowledge.OntologyCatalogRenderer;
import org.sourceanalysis.app.analysis.knowledge.OntologyCheckpointReader;
import org.sourceanalysis.app.analysis.knowledge.OntologyPublicationSupport;
import org.sourceanalysis.app.analysis.knowledge.OntologyRefinementInput;
import org.sourceanalysis.app.analysis.knowledge.OntologyScopedCatalogCheckpoint;
import org.sourceanalysis.app.analysis.knowledge.OntologyScopedComputationCheckpoint;
import org.sourceanalysis.app.analysis.knowledge.OntologyUseCatalogView;
import org.sourceanalysis.app.analysis.knowledge.OntologyUseCheckpoint;
import org.sourceanalysis.app.analysis.knowledge.OntologyVerifiedScopedSelection;
import org.sourceanalysis.app.artifact.AnalysisRunId;
import org.sourceanalysis.app.artifact.AnalysisStepKey;
import org.sourceanalysis.app.artifact.AnalysisStepModuleAddress;
import org.sourceanalysis.app.artifact.AnalysisStepPublicationReference;
import org.sourceanalysis.app.analysis.knowledge.OntologyCitationLifecycleContract;
import org.sourceanalysis.app.analysis.knowledge.OntologyNativeReadingHandoff;
import org.sourceanalysis.app.artifact.ArtifactControls;
import org.sourceanalysis.app.artifact.ArtifactDescriptor;
import org.sourceanalysis.app.artifact.ArtifactId;
import org.sourceanalysis.app.artifact.ArtifactReference;
import org.sourceanalysis.app.artifact.CanonicalAnalysisStepArtifactStore;
import org.sourceanalysis.app.artifact.CanonicalJsonCodec;
import org.sourceanalysis.app.artifact.CanonicalMediaType;
import org.sourceanalysis.app.artifact.CanonicalModuleArtifactStore;
import org.sourceanalysis.app.artifact.ImmutableBytes;
import org.sourceanalysis.app.artifact.ModulePublicationReference;
import org.sourceanalysis.app.artifact.ModuleReceipt;
import org.sourceanalysis.app.artifact.ReopenedModulePublication;
import org.sourceanalysis.app.artifact.Sha256Digest;
import org.sourceanalysis.app.artifact.VerifiedCanonicalPayload;

/** Closed, path-free reader for the Step07 ontology catalog and its derived views. */
public final class OntologyArtifactReader implements CompletedBusinessArtifactReader {
  /** Bounded whole-artifact routes determined solely from a verified producer receipt. */
  public static List<BusinessOutputArtifactKey> receiptVisibleKeys(String moduleVersion) {
    if (OntologyNativeReadingHandoff.ISSUE_GUIDED_PRODUCER.equals(moduleVersion))
      return List.of(BusinessOutputArtifactKey.ONTOLOGY_CATALOG, BusinessOutputArtifactKey.ONTOLOGY_COVERAGE,
          BusinessOutputArtifactKey.ONTOLOGY_SOURCE_MAP, BusinessOutputArtifactKey.ONTOLOGY_ADMISSION,
          BusinessOutputArtifactKey.ONTOLOGY_VIEW_HTML, BusinessOutputArtifactKey.ONTOLOGY_VIEW_MARKDOWN,
          BusinessOutputArtifactKey.ONTOLOGY_CANDIDATE_VIEW_HTML);
    if (OntologyNativeReadingHandoff.PRODUCER.equals(moduleVersion))
      return List.of(BusinessOutputArtifactKey.ONTOLOGY_CATALOG, BusinessOutputArtifactKey.ONTOLOGY_COVERAGE,
          BusinessOutputArtifactKey.ONTOLOGY_SOURCE_MAP, BusinessOutputArtifactKey.ONTOLOGY_ADMISSION,
          BusinessOutputArtifactKey.ONTOLOGY_VIEW_HTML, BusinessOutputArtifactKey.ONTOLOGY_VIEW_MARKDOWN);
    if (Set.of("v4", "v5", "v9", OntologyUsePublicationContract.PRODUCER).contains(moduleVersion))
      return List.of(BusinessOutputArtifactKey.ONTOLOGY_CATALOG, BusinessOutputArtifactKey.ONTOLOGY_COVERAGE,
          BusinessOutputArtifactKey.ONTOLOGY_SOURCE_MAP, BusinessOutputArtifactKey.ONTOLOGY_ADMISSION);
    if (Set.of("v27", "v28", "v29", "v30", "v31", "v32", OntologyCitationLifecycleContract.PRODUCER).contains(moduleVersion))
      return List.of(BusinessOutputArtifactKey.ONTOLOGY_CATALOG, BusinessOutputArtifactKey.ONTOLOGY_COVERAGE,
          BusinessOutputArtifactKey.ONTOLOGY_ADMISSION, BusinessOutputArtifactKey.ONTOLOGY_VIEW_MARKDOWN,
          BusinessOutputArtifactKey.ONTOLOGY_VIEW_HTML, BusinessOutputArtifactKey.ONTOLOGY_BUSINESS_READING);
    return List.of();
  }
  private java.util.function.Supplier<org.sourceanalysis.app.analysis.knowledge.OntologyReviewedComposition.VerifiedNativeReviews>
      nativeReviewVerifier;
  private ArtifactReference nativeReviewInput;

  private java.util.function.Supplier<org.sourceanalysis.app.analysis.knowledge.OntologyReviewedComposition.VerifiedNativeContinuation>
      nativeContinuationVerifier;
  private ArtifactReference nativeContinuationInput;

  private java.util.function.Supplier<org.sourceanalysis.app.analysis.knowledge.OntologyReviewedComposition.VerifiedCumulativeNative>
      cumulativeNativeVerifier;
  private ArtifactReference cumulativeNativeInput;

  /** Reauthenticates both owners and reconstructs the cumulative five-file publication. */
  public static OntologyArtifactReader forCumulativeNative(CanonicalModuleArtifactStore modules,
      CanonicalAnalysisStepArtifactStore steps,
      java.util.function.Supplier<org.sourceanalysis.app.analysis.knowledge.OntologyReviewedComposition.VerifiedCumulativeNative> verifier,
      ArtifactReference privateInput) {
    OntologyArtifactReader reader = new OntologyArtifactReader(modules, steps);
    reader.cumulativeNativeVerifier = java.util.Objects.requireNonNull(verifier);
    reader.cumulativeNativeInput = java.util.Objects.requireNonNull(privateInput);
    return reader;
  }

  /** Explicit continuation contract; the supplier reauthenticates both native and retained sources. */
  public static OntologyArtifactReader forNativeContinuation(CanonicalModuleArtifactStore modules,
      CanonicalAnalysisStepArtifactStore steps,
      java.util.function.Supplier<org.sourceanalysis.app.analysis.knowledge.OntologyReviewedComposition.VerifiedNativeContinuation> verifier,
      ArtifactReference privateInput) {
    OntologyArtifactReader reader = new OntologyArtifactReader(modules, steps);
    reader.nativeContinuationVerifier = java.util.Objects.requireNonNull(verifier);
    reader.nativeContinuationInput = java.util.Objects.requireNonNull(privateInput);
    return reader;
  }

  private java.util.function.Supplier<org.sourceanalysis.app.analysis.knowledge.OntologyReviewedComposition.VerifiedSavedReferenceCore>
      savedReferenceCoreVerifier;
  private ArtifactReference savedReferenceCoreInput;

  public static OntologyArtifactReader forSavedReferenceCore(CanonicalModuleArtifactStore modules,
      CanonicalAnalysisStepArtifactStore steps,
      java.util.function.Supplier<org.sourceanalysis.app.analysis.knowledge.OntologyReviewedComposition.VerifiedSavedReferenceCore> verifier,
      ArtifactReference privateInput) {
    OntologyArtifactReader reader = new OntologyArtifactReader(modules, steps);
    reader.savedReferenceCoreVerifier = java.util.Objects.requireNonNull(verifier);
    reader.savedReferenceCoreInput = java.util.Objects.requireNonNull(privateInput);
    return reader;
  }

  /** Rebuilds from authenticated native parents and actual READ/CHECK receipts on every independent read. */
  public static OntologyArtifactReader forNativeFirstReadingReviews(CanonicalModuleArtifactStore modules,
      CanonicalAnalysisStepArtifactStore steps,
      java.util.function.Supplier<org.sourceanalysis.app.analysis.knowledge.OntologyReviewedComposition.VerifiedNativeReviews> verifier,
      ArtifactReference privateInput) {
    OntologyArtifactReader reader = new OntologyArtifactReader(modules, steps);
    reader.nativeReviewVerifier = java.util.Objects.requireNonNull(verifier);
    reader.nativeReviewInput = java.util.Objects.requireNonNull(privateInput);
    return reader;
  }

  private java.util.function.Supplier<org.sourceanalysis.app.analysis.knowledge.OntologyReviewedComposition.VerifiedScopedRelations>
      scopedRelationVerifier;
  private ArtifactReference scopedRelationInput;

  /** The verifier must issue a freshly authenticated projection, never a saved verified marker. */
  public static OntologyArtifactReader forScopedRelations(CanonicalModuleArtifactStore modules,
      CanonicalAnalysisStepArtifactStore steps,
      java.util.function.Supplier<org.sourceanalysis.app.analysis.knowledge.OntologyReviewedComposition.VerifiedScopedRelations> verifier,
      ArtifactReference privateInput) {
    OntologyArtifactReader reader = new OntologyArtifactReader(modules, steps);
    reader.scopedRelationVerifier = java.util.Objects.requireNonNull(verifier);
    reader.scopedRelationInput = java.util.Objects.requireNonNull(privateInput);
    return reader;
  }
  private java.util.function.Supplier<org.sourceanalysis.app.analysis.knowledge.OntologyReviewedComposition.Verified>
      reviewedCompositionVerifier;
  private ArtifactReference reviewedCompositionInput;

  /** The verifier must issue a freshly authenticated projection, never a saved verified marker. */
  public static OntologyArtifactReader forReviewedCompositions(CanonicalModuleArtifactStore modules,
      CanonicalAnalysisStepArtifactStore steps,
      java.util.function.Supplier<org.sourceanalysis.app.analysis.knowledge.OntologyReviewedComposition.Verified> verifier,
      ArtifactReference privateInput) {
    OntologyArtifactReader reader = new OntologyArtifactReader(modules, steps);
    reader.reviewedCompositionVerifier = java.util.Objects.requireNonNull(verifier);
    reader.reviewedCompositionInput = java.util.Objects.requireNonNull(privateInput);
    return reader;
  }
  private final CanonicalModuleArtifactStore modules;
  private final CanonicalModuleArtifactStore refinementBaseModules;
  private final CanonicalModuleArtifactStore protectedPriorModules;
  private final CanonicalAnalysisStepArtifactStore steps;
  private final org.sourceanalysis.app.analysis.inventory.PreparedVerifiedSourceTextReader sourceTextReader;
  private final CanonicalJsonCodec json = new CanonicalJsonCodec();
  private org.sourceanalysis.app.adapter.cli.ConfiguredNativeAdoptionVerifier nativeAdoptionVerifier;
  private org.sourceanalysis.app.adapter.cli.ConfiguredByTargetCorrectionVerifier byTargetVerifier;
  private OntologyCheckpointReader.ScopedProjectionVerifier scopedProjectionVerifier;

  public OntologyArtifactReader(CanonicalModuleArtifactStore modules) {
    this.modules = java.util.Objects.requireNonNull(modules, "module artifact store");
    this.refinementBaseModules = modules;
    this.protectedPriorModules = modules;
    this.steps = null;
    this.sourceTextReader = null;
  }

  /** Enables exact fresh reopening of the P10 use-first branch. */
  public OntologyArtifactReader(
      CanonicalModuleArtifactStore modules, CanonicalAnalysisStepArtifactStore steps) {
    this.modules = java.util.Objects.requireNonNull(modules, "module artifact store");
    this.refinementBaseModules = modules;
    this.protectedPriorModules = modules;
    this.steps = java.util.Objects.requireNonNull(steps, "analysis step artifact store");
    this.sourceTextReader = null;
  }

  /**
   * Reopens v3 outputs with their output registry while retaining the exact historical registry
   * needed to validate their immutable v2 base. The legacy constructors deliberately keep one store
   * for both roles.
   */
  public OntologyArtifactReader(
      CanonicalModuleArtifactStore outputModules,
      CanonicalAnalysisStepArtifactStore steps,
      CanonicalModuleArtifactStore refinementBaseModules) {
    this.modules = java.util.Objects.requireNonNull(outputModules, "output module artifact store");
    this.steps = java.util.Objects.requireNonNull(steps, "analysis step artifact store");
    this.refinementBaseModules =
        java.util.Objects.requireNonNull(
            refinementBaseModules, "refinement base module artifact store");
    this.protectedPriorModules = outputModules;
    this.sourceTextReader = null;
  }

  /** Source-aware reader for nonzero v2 refinement evidence. */
  public OntologyArtifactReader(
      CanonicalModuleArtifactStore outputModules, CanonicalAnalysisStepArtifactStore steps,
      CanonicalModuleArtifactStore refinementBaseModules,
      org.sourceanalysis.app.analysis.inventory.PreparedVerifiedSourceTextReader sourceTextReader) {
    this(outputModules, steps, refinementBaseModules, outputModules, sourceTextReader);
  }

  /**
   * Adds the exact prior-v5 policy store needed only by the closed v6 protected reader. Existing
   * v3/v5 callers retain the three-argument constructor and never reinterpret their registries.
   */
  public OntologyArtifactReader(
      CanonicalModuleArtifactStore outputModules,
      CanonicalAnalysisStepArtifactStore steps,
      CanonicalModuleArtifactStore refinementBaseModules,
      CanonicalModuleArtifactStore protectedPriorModules) {
    this(outputModules, steps, refinementBaseModules, protectedPriorModules, null);
  }

  public OntologyArtifactReader(
      CanonicalModuleArtifactStore outputModules, CanonicalAnalysisStepArtifactStore steps,
      CanonicalModuleArtifactStore refinementBaseModules,
      CanonicalModuleArtifactStore protectedPriorModules,
      org.sourceanalysis.app.analysis.inventory.PreparedVerifiedSourceTextReader sourceTextReader) {
    this.modules = java.util.Objects.requireNonNull(outputModules, "output module artifact store");
    this.steps = java.util.Objects.requireNonNull(steps, "analysis step artifact store");
    this.refinementBaseModules = java.util.Objects.requireNonNull(refinementBaseModules);
    this.protectedPriorModules = java.util.Objects.requireNonNull(protectedPriorModules);
    this.sourceTextReader = sourceTextReader;
  }

  public OntologyArtifactReader(
      CanonicalModuleArtifactStore outputModules, CanonicalAnalysisStepArtifactStore steps,
      CanonicalModuleArtifactStore refinementBaseModules, CanonicalModuleArtifactStore protectedPriorModules,
      org.sourceanalysis.app.analysis.inventory.PreparedVerifiedSourceTextReader sourceTextReader,
      OntologyCheckpointReader.ScopedProjectionVerifier scopedProjectionVerifier) {
    this(outputModules, steps, refinementBaseModules, protectedPriorModules, sourceTextReader);
    this.scopedProjectionVerifier = java.util.Objects.requireNonNull(scopedProjectionVerifier);
  }

  private OntologyCheckpointReader scopedCheckpointReader(CanonicalModuleArtifactStore sourceModules) {
    return new OntologyCheckpointReader(sourceModules, steps, sourceTextReader, scopedProjectionVerifier);
  }

  private OntologyArtifactReader routedScopedReader(CanonicalModuleArtifactStore output,
      CanonicalModuleArtifactStore base, CanonicalModuleArtifactStore prior) {
    return scopedProjectionVerifier == null
        ? new OntologyArtifactReader(output, steps, base, prior, sourceTextReader)
        : new OntologyArtifactReader(output, steps, base, prior, sourceTextReader, scopedProjectionVerifier);
  }

  /** Installs the configured, run-bound verifier used only for native adoption publications. */
  public OntologyArtifactReader(
      CanonicalModuleArtifactStore outputModules, CanonicalAnalysisStepArtifactStore steps,
      CanonicalModuleArtifactStore refinementBaseModules,
      org.sourceanalysis.app.analysis.inventory.PreparedVerifiedSourceTextReader sourceTextReader,
      org.sourceanalysis.app.adapter.cli.ConfiguredNativeAdoptionVerifier nativeAdoptionVerifier) {
    this(outputModules, steps, refinementBaseModules, outputModules, sourceTextReader);
    this.nativeAdoptionVerifier = java.util.Objects.requireNonNull(nativeAdoptionVerifier);
  }

  /** Installs the configured verifier for protected-by-target publications. */
  public OntologyArtifactReader(
      CanonicalModuleArtifactStore outputModules, CanonicalAnalysisStepArtifactStore steps,
      CanonicalModuleArtifactStore refinementBaseModules,
      org.sourceanalysis.app.analysis.inventory.PreparedVerifiedSourceTextReader sourceTextReader,
      org.sourceanalysis.app.adapter.cli.ConfiguredNativeAdoptionVerifier nativeAdoptionVerifier,
      org.sourceanalysis.app.adapter.cli.ConfiguredByTargetCorrectionVerifier byTargetVerifier) {
    this(outputModules, steps, refinementBaseModules, outputModules, sourceTextReader);
    this.nativeAdoptionVerifier = nativeAdoptionVerifier;
    this.byTargetVerifier = java.util.Objects.requireNonNull(byTargetVerifier);
  }

  /** Recomputes one native adoption using configured source and private capture authority. */
  public ObjectNode reopenNativeRelationAdoption(ModulePublicationReference checkpoint) {
    if (checkpoint == null || nativeAdoptionVerifier == null) throw invalid();
    requireUseCatalogCheckpoint(checkpoint);
    ReopenedModulePublication publication = modules.reopen(checkpoint);
    if (!checkpoint.equals(publication.reference()) || !"v9".equals(publication.receipt().moduleVersion())) throw invalid();
    Map<String, VerifiedCanonicalPayload> payloads = refinedPayloads(publication.payloads());
    VerifiedCanonicalPayload catalogPayload = require(payloads, OntologyCatalogPublisher.CATALOG_FILE,
        OntologyCatalogPublisher.CATALOG_TYPE, "ontology-native-relation-adoption-catalog-v1", CanonicalMediaType.APPLICATION_JSON);
    VerifiedCanonicalPayload coverage = require(payloads, OntologyCatalogPublisher.COVERAGE_FILE,
        OntologyCatalogPublisher.COVERAGE_TYPE, "ontology-native-relation-adoption-coverage-v1", CanonicalMediaType.APPLICATION_JSON);
    VerifiedCanonicalPayload admission = require(payloads, OntologyCatalogPublisher.ADMISSION_FILE,
        OntologyCatalogPublisher.ADMISSION_TYPE, "ontology-native-relation-adoption-admission-v1", CanonicalMediaType.APPLICATION_JSON);
    VerifiedCanonicalPayload log = require(payloads, OntologyCatalogPublisher.REFINEMENT_FILE,
        OntologyCatalogPublisher.REFINEMENT_TYPE, "ontology-native-relation-adoption-log-v1", CanonicalMediaType.APPLICATION_X_NDJSON);
    VerifiedCanonicalPayload map = require(payloads, OntologyCatalogPublisher.SOURCE_MAP_FILE,
        OntologyCatalogPublisher.SOURCE_MAP_TYPE, "ontology-native-relation-adoption-source-map-v1", CanonicalMediaType.APPLICATION_X_NDJSON);
    ObjectNode document = object(catalogPayload.canonicalUtf8());
    requireEnvelope(document, catalogPayload, "ontology-native-relation-adoption-catalog-v1", OntologyCatalogPublisher.CATALOG_TYPE);
    ObjectNode coverageDocument = object(coverage.canonicalUtf8());
    ObjectNode admissionDocument = object(admission.canonicalUtf8());
    requireEnvelope(coverageDocument, coverage, "ontology-native-relation-adoption-coverage-v1", OntologyCatalogPublisher.COVERAGE_TYPE);
    requireEnvelope(admissionDocument, admission, "ontology-native-relation-adoption-admission-v1", OntologyCatalogPublisher.ADMISSION_TYPE);
    for (VerifiedCanonicalPayload payload : List.of(log, map)) {
      List<ObjectNode> records = OntologyPublicationSupport.parseCanonicalJsonl(payload.canonicalUtf8());
      if (records.size() != 1) throw invalid();
      ObjectNode header = records.get(0);
      requireFields(header, Set.of("schemaVersion", "artifactType", "recordKind"));
      if (!payload.descriptor().schemaVersion().equals(text(header, "schemaVersion"))
          || !payload.descriptor().artifactType().equals(text(header, "artifactType"))
          || !"HEADER".equals(text(header, "recordKind"))) throw invalid();
    }
    ObjectNode saved = withoutEnvelope(document);
    ObjectNode coverageValue = withoutEnvelope(coverageDocument);
    ObjectNode admissionValue = withoutEnvelope(admissionDocument);
    requireFields(coverageValue, Set.of("schemaVersion", "catalogSha256"));
    requireFields(admissionValue, Set.of("schemaVersion", "catalogSha256", "coverageSha256"));
    if (!hash(saved).equals(text(coverageValue, "catalogSha256"))
        || !hash(saved).equals(text(admissionValue, "catalogSha256"))
        || !hash(coverageValue).equals(text(admissionValue, "coverageSha256"))) throw invalid();
    requireFields(saved, Set.of("schemaVersion", "effectiveCatalog", "derivedView", "nativeRelationAdoption"));
    var verified = nativeAdoptionVerifier.verify(requiredObject(saved, "nativeRelationAdoption"));
    if (!publication.receipt().upstreamArtifacts().equals(verified.upstream())) throw invalid();
    ObjectNode recomputed = verified.wrapper();
    if (!sameCanonical(saved, recomputed)) throw invalid();
    return recomputed;
  }

  /** Recomputes the protected publication through a configured run-bound verifier. */
  public ObjectNode reopenProtectedByTarget(ModulePublicationReference checkpoint) {
    return reopenProtectedByTargetVerified(checkpoint).wrapper();
  }

  /** Reopens a protected parent and verifies the saved run's public claims in the same pass. */
  public ObjectNode reopenProtectedByTarget(ModulePublicationReference checkpoint, OntologyRunOutput output) {
    ProtectedReopened verified = reopenProtectedByTargetVerified(checkpoint);
    requireProtectedOutput(checkpoint, output, verified.originalOutput());
    return verified.wrapper();
  }

  /** Current semantic data projected from one authenticated protected publication. */
  public static final class VerifiedCurrentSemanticState {
    private final ModulePublicationReference checkpoint;
    private final OntologyRunOutput originalOutput;
    private final ArtifactDescriptor catalogDescriptor;
    private final ObjectNode semanticProjection;

    private VerifiedCurrentSemanticState(
        ModulePublicationReference checkpoint,
        OntologyRunOutput originalOutput,
        ArtifactDescriptor catalogDescriptor,
        ObjectNode semanticProjection) {
      this.checkpoint = checkpoint;
      this.originalOutput = originalOutput;
      this.catalogDescriptor = catalogDescriptor;
      this.semanticProjection = semanticProjection;
    }

    public ModulePublicationReference checkpoint() {
      return checkpoint;
    }

    public OntologyRunOutput originalOutput() {
      return originalOutput;
    }

    public ArtifactDescriptor catalogDescriptor() {
      return catalogDescriptor;
    }

    public ObjectNode semanticProjection() {
      return semanticProjection.deepCopy();
    }
  }

  /**
   * Authenticates the v10 publication and its output claims before projecting current semantics.
   * This does not grant semantic admission or establish equivalence to another source.
   */
  public VerifiedCurrentSemanticState reopenCurrentSemanticState(
      ModulePublicationReference checkpoint, OntologyRunOutput output) {
    ProtectedReopened verified = reopenProtectedByTargetVerified(checkpoint);
    requireProtectedOutput(checkpoint, output, verified.originalOutput());
    ObjectNode projection = OntologyBusinessViewImport.projectCurrentSemanticState(verified.wrapper());
    return new VerifiedCurrentSemanticState(
        checkpoint, verified.originalOutput(), verified.catalogDescriptor(), projection);
  }

  /** Reopens a v11 handoff through the configured canonical module store. */
  public OntologyBusinessViewImport.VerifiedSemanticHandoff reopenSemanticHandoff(
      ModulePublicationReference checkpoint) {
    return OntologyBusinessViewImport.reopenSemanticHandoff(modules, checkpoint);
  }

  /** Reopens a v12 view and recomputes it from its bound v11 handoff. */
  public OntologyBusinessViewImport.VerifiedCurrentBusinessView reopenCurrentBusinessView(
      ModulePublicationReference checkpoint) {
    return OntologyBusinessViewImport.reopenCurrentBusinessView(modules, checkpoint);
  }

  private static void requireProtectedOutput(
      ModulePublicationReference checkpoint, OntologyRunOutput output, OntologyRunOutput original) {
    if (output == null || output.kind() != OntologyRunOutput.Kind.ONTOLOGY_SCOPED_CATALOG
        || output.singleCheckpoint() != null || !checkpoint.equals(output.catalogCheckpoint())
        || !output.sourceBasis().equals(original.sourceBasis())
        || !output.evidencePublication().equals(original.evidencePublication())
        || !output.manifestFingerprint().equals(original.manifestFingerprint())
        || output.executionComplete() != original.executionComplete()
        || output.contractComplete() != original.contractComplete()
        || output.requiredScopeComplete() != original.requiredScopeComplete()
        || !output.semanticReviewState().equals(original.semanticReviewState())) throw invalid();
  }

  private static void requireSeparatedOutput(
      ModulePublicationReference checkpoint, OntologyRunOutput output, OntologyRunOutput original) {
    if (output == null || output.kind() != OntologyRunOutput.Kind.ONTOLOGY_SCOPED_CATALOG
        || output.singleCheckpoint() != null || !checkpoint.equals(output.catalogCheckpoint())
        || !output.sourceBasis().equals(original.sourceBasis())
        || !output.evidencePublication().equals(original.evidencePublication())
        || !output.manifestFingerprint().equals(original.manifestFingerprint())
        || !output.executionComplete()
        || output.contractComplete() != original.contractComplete()
        || output.requiredScopeComplete() != original.requiredScopeComplete()
        || !output.semanticReviewState().equals(original.semanticReviewState())) throw invalid();
  }

  private record ProtectedReopened(
      ObjectNode wrapper, OntologyRunOutput originalOutput, ArtifactDescriptor catalogDescriptor) {}

  private ProtectedReopened reopenProtectedByTargetVerified(ModulePublicationReference checkpoint) {
    if (checkpoint == null || byTargetVerifier == null) throw invalid();
    requireUseCatalogCheckpoint(checkpoint);
    ReopenedModulePublication publication = modules.reopen(checkpoint);
    if (!checkpoint.equals(publication.reference()) || !"v10".equals(publication.receipt().moduleVersion())
        || publication.receipt().status() != org.sourceanalysis.app.artifact.ModuleCompletionStatus.SUCCEEDED_WITH_GAPS) throw invalid();
    Map<String, VerifiedCanonicalPayload> payloads = refinedPayloads(publication.payloads());
    VerifiedCanonicalPayload catalogPayload = require(payloads, OntologyCatalogPublisher.CATALOG_FILE,
        OntologyCatalogPublisher.CATALOG_TYPE, "ontology-protected-by-target-catalog-v1", CanonicalMediaType.APPLICATION_JSON);
    VerifiedCanonicalPayload coverage = require(payloads, OntologyCatalogPublisher.COVERAGE_FILE,
        OntologyCatalogPublisher.COVERAGE_TYPE, "ontology-protected-by-target-coverage-v1", CanonicalMediaType.APPLICATION_JSON);
    VerifiedCanonicalPayload admission = require(payloads, OntologyCatalogPublisher.ADMISSION_FILE,
        OntologyCatalogPublisher.ADMISSION_TYPE, "ontology-protected-by-target-admission-v1", CanonicalMediaType.APPLICATION_JSON);
    VerifiedCanonicalPayload log = require(payloads, OntologyCatalogPublisher.REFINEMENT_FILE,
        OntologyCatalogPublisher.REFINEMENT_TYPE, "ontology-protected-by-target-log-v1", CanonicalMediaType.APPLICATION_X_NDJSON);
    VerifiedCanonicalPayload map = require(payloads, OntologyCatalogPublisher.SOURCE_MAP_FILE,
        OntologyCatalogPublisher.SOURCE_MAP_TYPE, "ontology-protected-by-target-source-map-v1", CanonicalMediaType.APPLICATION_X_NDJSON);
    ObjectNode document = object(catalogPayload.canonicalUtf8());
    requireEnvelope(document, catalogPayload, "ontology-protected-by-target-catalog-v1", OntologyCatalogPublisher.CATALOG_TYPE);
    ObjectNode coverageDocument = object(coverage.canonicalUtf8());
    ObjectNode admissionDocument = object(admission.canonicalUtf8());
    requireEnvelope(coverageDocument, coverage, "ontology-protected-by-target-coverage-v1", OntologyCatalogPublisher.COVERAGE_TYPE);
    requireEnvelope(admissionDocument, admission, "ontology-protected-by-target-admission-v1", OntologyCatalogPublisher.ADMISSION_TYPE);
    for (VerifiedCanonicalPayload payload : List.of(log, map)) {
      List<ObjectNode> records = OntologyPublicationSupport.parseCanonicalJsonl(payload.canonicalUtf8());
      if (records.size() != 1) throw invalid();
      ObjectNode header = records.get(0);
      requireFields(header, Set.of("schemaVersion", "artifactType", "recordKind"));
      if (!payload.descriptor().schemaVersion().equals(text(header, "schemaVersion"))
          || !payload.descriptor().artifactType().equals(text(header, "artifactType"))
          || !"HEADER".equals(text(header, "recordKind"))) throw invalid();
    }
    ObjectNode saved = withoutEnvelope(document);
    ObjectNode coverageValue = withoutEnvelope(coverageDocument);
    ObjectNode admissionValue = withoutEnvelope(admissionDocument);
    requireFields(coverageValue, Set.of("schemaVersion", "catalogSha256"));
    requireFields(admissionValue, Set.of("schemaVersion", "catalogSha256", "coverageSha256"));
    if (!hash(saved).equals(text(coverageValue, "catalogSha256"))
        || !hash(saved).equals(text(admissionValue, "catalogSha256"))
        || !hash(coverageValue).equals(text(admissionValue, "coverageSha256"))) throw invalid();
    requireFields(saved, Set.of("schemaVersion", "effectiveCatalog", "derivedView", "protectedByTargetCorrection"));
    var verified = byTargetVerifier.verify(requiredObject(saved, "protectedByTargetCorrection"));
    if (!publication.receipt().upstreamArtifacts().equals(verified.upstream())) throw invalid();
    ObjectNode recomputed = verified.wrapper();
    if (!sameCanonical(saved, recomputed)) throw invalid();
    return new ProtectedReopened(recomputed, verified.originalOutput(), catalogPayload.descriptor());
  }

  @Override
  public ArtifactView read(AnalysisRunId runId, AnalysisRunOutput output, ArtifactQuery query) {
    if (query == null || runId == null || !runId.value().equals(query.runId())) throw invalid();
    if (query.businessOutputArtifactKey() == BusinessOutputArtifactKey.ONTOLOGY_CORRECTION_DRAFT) {
      if (output == null || output.ontologyOutput() == null
          || output.ontologyOutput().kind() != OntologyRunOutput.Kind.ONTOLOGY_SCOPED_CATALOG
          || output.ontologyOutput().catalogCheckpoint() == null
          || !output.ontologyOutput().sourceBasis().equals(output.selectedSourceBasis())
          || !output.ontologyOutput().evidencePublication().address().runId().equals(output.sourceRunId())) throw invalid();
      return org.sourceanalysis.app.analysis.knowledge.OntologyCorrectionDraftArtifact.read(
          modules, runId, output.ontologyOutput().catalogCheckpoint(), query.taskRef(), query.maxBytes());
    }
    if (query.businessOutputArtifactKey() != BusinessOutputArtifactKey.ONTOLOGY_TASK_RESULT) {
      return CompletedBusinessArtifactReader.super.read(runId, output, query);
    }
    return readScopedTaskResult(runId, output, query);
  }

  private ArtifactView readScopedTaskResult(
      AnalysisRunId runId, AnalysisRunOutput output, ArtifactQuery query) {
    if (output == null || steps == null || query.taskRef() == null || query.taskRef().isBlank()) {
      throw invalid();
    }
    OntologyRunOutput ontology = output.ontologyOutput();
    if (ontology != null && ontology.kind() == OntologyRunOutput.Kind.ONTOLOGY_SCOPED_SINGLE) {
      return readScopedLocalTaskResult(runId, output, query, ontology);
    }
    if (ontology == null
        || ontology.kind() != OntologyRunOutput.Kind.ONTOLOGY_SCOPED_CATALOG
        || ontology.singleCheckpoint() != null
        || ontology.catalogCheckpoint() == null
        || !(ontology.catalogCheckpoint().address() instanceof AnalysisStepModuleAddress address)
        || !runId.equals(address.runId())
        || address.analysisStepKey() != AnalysisStepKey.REPOSITORY_KNOWLEDGE
        || address.moduleNumber() != 6
        || !"ontology-catalog-publisher".equals(address.moduleKey())) {
      throw invalid();
    }
    ReopenedModulePublication raw = modules.reopen(ontology.catalogCheckpoint());
    if (!ontology.catalogCheckpoint().equals(raw.reference())
        || !OntologyUsePublicationContract.isScopedProducer(raw.receipt().moduleVersion())) throw invalid();
    boolean catalogStage = isScopedCatalogStage(raw);

    OntologyCheckpointReader reader = scopedCheckpointReader(modules);
    UseTaskManifest manifest;
    List<OntologyUsePublishedOutcome> outcomes;
    OntologyVerifiedScopedSelection selection;
    AnalysisStepPublicationReference evidence;
    List<
            org.sourceanalysis.app.analysis.knowledge.OntologyScopedCatalogCheckpoint
                .VerifiedPrerequisite>
        prerequisites = List.of();
    if (catalogStage) {
      var verified =
          reader.reopenScopedCatalog(ontology.catalogCheckpoint(), ontology.sourceBasis());
      if (!verified.checkpoint().equals(ontology.catalogCheckpoint())
          || !verified.sourceBasis().equals(ontology.sourceBasis())) throw invalid();
      manifest = verified.manifest();
      outcomes = verified.publishedOutcomes();
      selection = verified.verifiedScopedSelection();
      evidence = verified.evidencePublication();
      prerequisites = verified.verifiedPrerequisites();
    } else {
      var verified =
          reader.reopenScopedComputation(ontology.catalogCheckpoint(), ontology.sourceBasis());
      if (!verified.checkpoint().equals(ontology.catalogCheckpoint())
          || !verified.sourceBasis().equals(ontology.sourceBasis())) throw invalid();
      manifest = verified.manifest();
      outcomes = verified.publishedOutcomes();
      selection = verified.verifiedScopedSelection();
      evidence = verified.evidencePublication();
    }
    validateScopedClaims(
        ontology, manifest, outcomes, selection, evidence, prerequisites, catalogStage);
    if (outcomes.stream().noneMatch(outcome -> query.taskRef().equals(outcome.taskRef())))
      throw invalid();
    OntologyUsePublishedOutcome selected =
        outcomes.stream()
            .filter(outcome -> query.taskRef().equals(outcome.taskRef()))
            .findFirst()
            .orElseThrow(OntologyArtifactReader::invalid);
    return taskResultView(runId, output, query, manifest, selected, "catalogCheckpoint");
  }

  private ArtifactView readScopedLocalTaskResult(
      AnalysisRunId runId, AnalysisRunOutput output, ArtifactQuery query, OntologyRunOutput ontology) {
    var verified = verifyScopedLocal(runId, ontology);
    OntologyUsePublishedOutcome selected =
        verified.publishedOutcomes().stream()
            .filter(outcome -> query.taskRef().equals(outcome.taskRef()))
            .findFirst()
            .orElseThrow(OntologyArtifactReader::invalid);
    return taskResultView(runId, output, query, verified.manifest(), selected, "singleCheckpoint");
  }

  private org.sourceanalysis.app.analysis.knowledge.OntologyUseCheckpoint verifyScopedLocal(
      AnalysisRunId runId, OntologyRunOutput ontology) {
    if (ontology.catalogCheckpoint() != null
        || ontology.singleCheckpoint() == null
        || !(ontology.singleCheckpoint().address() instanceof AnalysisStepModuleAddress address)
        || !runId.equals(address.runId())
        || address.analysisStepKey() != AnalysisStepKey.FLOW_INTERPRETATION
        || address.moduleNumber() != 12
        || !"ontology-single-recognizer".equals(address.moduleKey())) {
      throw invalid();
    }
    org.sourceanalysis.app.analysis.knowledge.OntologyUseCheckpoint verified =
        scopedCheckpointReader(modules)
            .reopenUses(ontology.singleCheckpoint(), ontology.sourceBasis());
    var selection = verified.verifiedScopedSelection();
    var manifest = verified.manifest();
    var outcomes = verified.publishedOutcomes();
    if (verified.verifiedCheckpointReceipt() == null
        || !OntologyUsePublicationContract.isScopedProducer(verified.verifiedCheckpointReceipt().moduleVersion())
        || selection == null
        || !verified.checkpoint().equals(ontology.singleCheckpoint())
        || !verified.sourceBasis().equals(ontology.sourceBasis())
        || !verified.evidencePublication().equals(ontology.evidencePublication())
        || !manifest.oldManifestFingerprint().equals(ontology.manifestFingerprint()))
      throw invalid();
    List<String> refs =
        outcomes.stream().map(OntologyUsePublishedOutcome::taskRef).sorted().toList();
    if (!refs.equals(selection.stageTaskRefs())
        || new java.util.HashSet<>(refs).size() != refs.size()
        || outcomes.stream()
            .anyMatch(
                outcome ->
                    outcome.kind() != OntologyUseKind.LOCAL
                        || manifest.task(outcome.taskRef()).kind() != OntologyUseKind.LOCAL))
      throw invalid();
    boolean executionComplete =
        outcomes.stream()
            .allMatch(
                outcome -> outcome.status() != OntologyUseJobOutcome.Status.UNCERTAIN_STARTED);
    boolean contractComplete =
        outcomes.stream().allMatch(OntologyUsePublishedOutcome::contractComplete);
    List<String> allLocalRefs =
        manifest.tasks().stream()
            .filter(task -> task.kind() == OntologyUseKind.LOCAL)
            .map(UseTaskManifest.Task::taskRef)
            .sorted()
            .toList();
    boolean requiredScopeComplete =
        allLocalRefs.equals(refs) && executionComplete && contractComplete;
    if (executionComplete != ontology.executionComplete()
        || contractComplete != ontology.contractComplete()
        || requiredScopeComplete != ontology.requiredScopeComplete()
        || !(contractComplete ? "CANDIDATE_UNREVIEWED" : "CONTRACT_INVALID")
            .equals(ontology.semanticReviewState())) throw invalid();
    return verified;
  }

  private ArtifactView taskResultView(
      AnalysisRunId runId,
      AnalysisRunOutput output,
      ArtifactQuery query,
      UseTaskManifest manifest,
      OntologyUsePublishedOutcome selected,
      String checkpointField) {
    ObjectNode result = JsonNodeFactory.instance.objectNode();
    result.put("schemaVersion", "ontology-task-result-v1");
    result.put("runId", runId.value());
    result.put("taskRef", selected.taskRef());
    result.put("kind", selected.kind().name());
    result.put("status", selected.status().name());
    result.put("sourceKey", manifest.sourceKey());
    result.set(
        "publication",
        new OntologyRuntimeCodec()
            .outputJson(output)
            .path("ontologyOutput")
            .path(checkpointField)
            .deepCopy());
    result.set("outcome", selected.toJson());
    if (selected.response().isPresent()
        && org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUseResponse.hasProgramResolvedEndpoints(selected.response().get().schemaVersion())) {
      ObjectNode resolution = org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUseResponse
          .resolveReferenceEndpoints(selected.response().get(), selected.sourceMap()).toJson();
      result.set("programResolution", resolution);
      result.put("programResolutionSha256", OntologyPublicationSupport.sha256Hex(json.encodeCanonical(resolution).copyToByteArray()));
      result.put("actualInputFingerprint", selected.inputFingerprint());
    }
    byte[] bytes = json.encodeCanonical(result).copyToByteArray();
    if (bytes.length > query.maxBytes()) throw invalid();
    String digest = OntologyPublicationSupport.sha256Hex(bytes);
    return new ArtifactView(
        runId,
        query.businessOutputArtifactKey(),
        new ArtifactReference(
            ArtifactId.parse("ontology-task-result:" + digest), Sha256Digest.parse(digest)),
        "ontology-task-result-v1",
        "application/json",
        new String(bytes, StandardCharsets.UTF_8));
  }

  private void validateScopedClaims(
      OntologyRunOutput ontology,
      UseTaskManifest manifest,
      List<OntologyUsePublishedOutcome> outcomes,
      OntologyVerifiedScopedSelection selection,
      AnalysisStepPublicationReference evidence,
      List<OntologyScopedCatalogCheckpoint.VerifiedPrerequisite> prerequisites,
      boolean catalogStage) {
    if (selection == null
        || !evidence.equals(ontology.evidencePublication())
        || !manifest.oldManifestFingerprint().equals(ontology.manifestFingerprint()))
      throw invalid();
    List<String> actualRefs =
        outcomes.stream().map(OntologyUsePublishedOutcome::taskRef).sorted().toList();
    if (!actualRefs.equals(selection.stageTaskRefs())
        || new java.util.HashSet<>(actualRefs).size() != actualRefs.size()) throw invalid();
    for (OntologyUsePublishedOutcome outcome : outcomes) {
      if (manifest.task(outcome.taskRef()).kind() != outcome.kind()) throw invalid();
    }
    boolean executionComplete =
        outcomes.stream()
            .allMatch(
                outcome -> outcome.status() != OntologyUseJobOutcome.Status.UNCERTAIN_STARTED);
    boolean contractComplete =
        outcomes.stream().allMatch(OntologyUsePublishedOutcome::contractComplete);
    boolean requiredScopeComplete;
    if (catalogStage && selection.readingKind() == null) {
      List<String> allRefs =
          manifest.tasks().stream().map(UseTaskManifest.Task::taskRef).sorted().toList();
      Map<String, OntologyUsePublishedOutcome> locals = new LinkedHashMap<>();
      for (var prior : prerequisites) {
        for (OntologyUsePublishedOutcome outcome : prior.publishedOutcomes()) {
          if (outcome.kind() == OntologyUseKind.LOCAL
              && locals.putIfAbsent(outcome.taskRef(), outcome) != null) throw invalid();
        }
      }
      requiredScopeComplete =
          allRefs.equals(selection.finalTaskRefs())
              && actualRefs.equals(selection.finalTaskRefs().stream()
                  .filter(ref -> manifest.task(ref).kind() != OntologyUseKind.LOCAL).toList())
              && selection.finalTaskRefs().stream()
                  .filter(ref -> manifest.task(ref).kind() == OntologyUseKind.LOCAL)
                  .allMatch(
                      ref -> {
                        OntologyUsePublishedOutcome local = locals.get(ref);
                        return local != null
                            && local.contractComplete()
                            && (local.status() == OntologyUseJobOutcome.Status.SUCCEEDED
                                || local.status() == OntologyUseJobOutcome.Status.REUSED);
                      })
              && executionComplete
              && contractComplete;
    } else {
      OntologyUseKind kind = catalogStage ? selection.readingKind() : OntologyUseKind.COMPUTATION;
      List<String> allRefs =
          manifest.tasks().stream()
              .filter(task -> task.kind() == kind)
              .map(UseTaskManifest.Task::taskRef)
              .sorted()
              .toList();
      requiredScopeComplete = allRefs.equals(actualRefs) && executionComplete && contractComplete;
    }
    if (executionComplete != ontology.executionComplete()
        || contractComplete != ontology.contractComplete()
        || requiredScopeComplete != ontology.requiredScopeComplete()
        || !(contractComplete ? "CANDIDATE_UNREVIEWED" : "CONTRACT_INVALID")
            .equals(ontology.semanticReviewState())) throw invalid();
  }

  /** Checks the saved scoped output claims against its freshly reopened catalog. */
  public void verifyScopedCatalogOutputClaims(
      OntologyRunOutput output, OntologyScopedCatalogCheckpoint checkpoint) {
    if (output == null || checkpoint == null || output.kind() != OntologyRunOutput.Kind.ONTOLOGY_SCOPED_CATALOG
        || !checkpoint.checkpoint().equals(output.catalogCheckpoint())
        || !checkpoint.sourceBasis().equals(output.sourceBasis())) throw invalid();
    validateScopedClaims(output, checkpoint.manifest(), checkpoint.publishedOutcomes(),
        checkpoint.verifiedScopedSelection(), checkpoint.evidencePublication(),
        checkpoint.verifiedPrerequisites(), true);
  }

  /** Selects a typed verifier only; that verifier authenticates the complete publication. */
  private boolean isScopedCatalogStage(ReopenedModulePublication publication) {
    VerifiedCanonicalPayload catalog =
        publication.payloads().stream()
            .filter(
                value ->
                    OntologyCatalogPublisher.CATALOG_FILE.equals(value.descriptor().fileName()))
            .reduce(
                (left, right) -> {
                  throw invalid();
                })
            .orElseThrow(OntologyArtifactReader::invalid);
    boolean readingSeen = false;
    boolean stageKindsSeen = false;
    String readingKind = null;
    try (JsonParser parser = new JsonFactory().createParser(catalog.canonicalUtf8().openStream())) {
      if (parser.nextToken() != JsonToken.START_OBJECT) throw invalid();
      while (parser.nextToken() != JsonToken.END_OBJECT) {
        if (parser.currentToken() != JsonToken.FIELD_NAME) throw invalid();
        String field = parser.currentName();
        JsonToken value = parser.nextToken();
        if (value == null) throw invalid();
        if ("readingKind".equals(field)) {
          if (readingSeen || (value != JsonToken.VALUE_NULL && value != JsonToken.VALUE_STRING)) {
            throw invalid();
          }
          readingSeen = true;
          if (value == JsonToken.VALUE_STRING) readingKind = parser.getText();
        } else if ("stageKinds".equals(field)) {
          if (stageKindsSeen) throw invalid();
          stageKindsSeen = true;
        }
        parser.skipChildren();
      }
      if (parser.nextToken() != null || !readingSeen) throw invalid();
    } catch (IOException ex) {
      throw invalid();
    }
    if (readingKind != null
        && !Set.of("REFERENCE", "BUSINESS_BINDING", "COMPUTATION").contains(readingKind))
      throw invalid();
    return stageKindsSeen
        || "REFERENCE".equals(readingKind)
        || "BUSINESS_BINDING".equals(readingKind);
  }

  @Override
  public ArtifactView read(
      AnalysisRunId runId, AnalysisRunOutput output, BusinessOutputArtifactKey key, int maxBytes) {
    return read(runId, output, key, maxBytes, null);
  }

  /** An operation-local parent value, issued only after the normal five-file verification. */
  public static final class VerifiedCatalogRead {
    private final OntologyArtifactReader owner;
    private final AnalysisRunId run;
    private final AnalysisRunOutput output;
    private final ArtifactReference reference;
    private ObjectNode catalog;
    private VerifiedCatalogRead(OntologyArtifactReader owner, AnalysisRunId run,
        AnalysisRunOutput output, ArtifactReference reference, ObjectNode catalog) {
      this.owner = owner; this.run = run; this.output = output;
      this.reference = reference; this.catalog = catalog;
    }
    public ArtifactReference reference() { return reference; }
    private ObjectNode require(OntologyArtifactReader owner, AnalysisRunId run,
        AnalysisRunOutput output, String sha) {
      if (catalog == null || this.owner != owner || !this.run.equals(run)
          || !this.output.equals(output) || !reference.sha256().value().equals(sha)) throw invalid();
      return catalog;
    }
    /** Transfers ownership once; no mutable tree remains in the verification capability. */
    public ObjectNode consume(OntologyArtifactReader owner, AnalysisRunId run,
        AnalysisRunOutput output, String sha) {
      ObjectNode value = require(owner, run, output, sha); catalog = null; return value;
    }
  }

  private static final class CatalogCapture {
    private ObjectNode catalog;
    private ArtifactReference reference;
    private void accept(VerifiedCanonicalPayload saved, ObjectNode catalog, int maxBytes) {
      if (this.catalog != null || saved.canonicalUtf8().size() > maxBytes) throw invalid();
      this.reference = OntologyArtifactReader.reference(saved); this.catalog = catalog;
    }
  }

  public VerifiedCatalogRead readVerifiedCatalog(AnalysisRunId run, AnalysisRunOutput output, int maxBytes) {
    CatalogCapture capture = new CatalogCapture();
    ArtifactView legacy = read(run, output, BusinessOutputArtifactKey.ONTOLOGY_CATALOG, maxBytes, capture);
    // Older producers retain their exact authenticated reading contract. Only the recent
    // five-file branches can hand their already parsed catalog across without re-encoding.
    if (capture.catalog == null) {
      if (legacy == null) throw invalid();
      capture.reference = legacy.immutableReference();
      capture.catalog = object(ImmutableBytes.copyOf(legacy.contentUtf8().getBytes(StandardCharsets.UTF_8)));
    }
    return new VerifiedCatalogRead(this, run, output, capture.reference, capture.catalog);
  }

  private ArtifactView read(AnalysisRunId runId, AnalysisRunOutput output,
      BusinessOutputArtifactKey key, int maxBytes, CatalogCapture capture) {
    if (runId == null || output == null || !ontologyKey(key) || maxBytes <= 0) throw invalid();
    OntologyRunOutput ontology = output.ontologyOutput();
    if (ontology != null && ontology.kind() == OntologyRunOutput.Kind.ONTOLOGY_SCOPED_SINGLE) {
      if (steps == null || (key != BusinessOutputArtifactKey.ONTOLOGY_VIEW_HTML
          && key != BusinessOutputArtifactKey.ONTOLOGY_VIEW_MARKDOWN)) throw invalid();
      var verified = verifyScopedLocal(runId, ontology);
      boolean sharedMaterials = OntologyUsePublicationContract.PRODUCER.equals(
              verified.verifiedCheckpointReceipt().moduleVersion())
          && OntologyUsePublicationContract.SHARED_MATERIALS_MANIFEST_SCHEMA.equals(
              verified.manifest().storageSchemaVersion());
      if (!"v9".equals(verified.verifiedCheckpointReceipt().moduleVersion()) && !sharedMaterials) throw invalid();
      ReopenedModulePublication publication = modules.reopen(ontology.singleCheckpoint());
      VerifiedCanonicalPayload payload = publication.payloads().stream()
          .filter(value -> "ontology-single-results.jsonl".equals(value.descriptor().fileName()))
          .reduce((left, right) -> { throw invalid(); }).orElseThrow(OntologyArtifactReader::invalid);
      ObjectNode view = org.sourceanalysis.app.analysis.knowledge.OntologyFreshCandidateView
          .projectPublishedLocal(verified);
      OntologyCatalogRenderer renderer = new OntologyCatalogRenderer();
      boolean html = key == BusinessOutputArtifactKey.ONTOLOGY_VIEW_HTML;
      String body = html ? renderer.htmlFreshCandidateView(view) : renderer.markdownBusinessView(view);
      if (body.getBytes(StandardCharsets.UTF_8).length > maxBytes) throw invalid();
      return new ArtifactView(runId, key, reference(payload),
          html ? "ontology-view-html-v1" : "ontology-view-markdown-v1",
          html ? "text/html" : "text/markdown", body);
    }
    if (ontology == null
        || ontology.catalogCheckpoint() == null
        || !(ontology.catalogCheckpoint().address() instanceof AnalysisStepModuleAddress address)
        || !runId.equals(address.runId())
        || address.analysisStepKey() != AnalysisStepKey.REPOSITORY_KNOWLEDGE
        || address.moduleNumber() != 6
        || !"ontology-catalog-publisher".equals(address.moduleKey())) throw invalid();
    if (ontology.kind() == OntologyRunOutput.Kind.ONTOLOGY_SCOPED_CATALOG) {
      if (ontology.singleCheckpoint() != null) throw invalid();
      ReopenedModulePublication publication = modules.reopen(ontology.catalogCheckpoint());
      if (!ontology.catalogCheckpoint().equals(publication.reference())) throw invalid();
      if (cumulativeNativeVerifier != null)
        return readCumulativeNative(runId, ontology.catalogCheckpoint(), key, maxBytes, publication, output, capture);
      if (nativeContinuationVerifier != null)
        return readNativeContinuation(runId, ontology.catalogCheckpoint(), key, maxBytes, publication, output, capture);
      if (savedReferenceCoreVerifier != null)
        return readSavedReferenceCore(runId, ontology.catalogCheckpoint(), key, maxBytes, publication, output);
      if (Set.of(OntologyNativeReadingHandoff.PRODUCER, OntologyNativeReadingHandoff.ISSUE_GUIDED_PRODUCER).contains(publication.receipt().moduleVersion()))
        return readNativeFirstReadingReviews(runId, ontology.catalogCheckpoint(), key, maxBytes, publication, output);
      if (Set.of("v11", "v12", "v13", "v14", "v15", "v16", "v17", "v18", "v19", "v20", "v21", "v22", "v23", "v24", "v25", "v27", "v28", "v29", "v30", "v31", "v32", OntologyCitationLifecycleContract.PRODUCER).contains(publication.receipt().moduleVersion())) {
        return readSeparatedBusinessView(
            runId, ontology.catalogCheckpoint(), key, maxBytes, publication, output, capture);
      }
      if (steps == null) throw invalid();
      if (publication.payloads().stream().anyMatch(p -> OntologyCatalogPublisher.CATALOG_FILE.equals(p.descriptor().fileName())
          && "ontology-native-relation-adoption-catalog-v1".equals(p.descriptor().schemaVersion()))) {
        ObjectNode wrapper = reopenNativeRelationAdoption(ontology.catalogCheckpoint());
        OntologyRunOutput originalOutput = nativeAdoptionVerifier.verify(
            requiredObject(wrapper, "nativeRelationAdoption")).originalOutput();
        if (!ontology.sourceBasis().equals(originalOutput.sourceBasis())
            || !ontology.evidencePublication().equals(originalOutput.evidencePublication())
            || !ontology.manifestFingerprint().equals(originalOutput.manifestFingerprint())
            || ontology.executionComplete() != originalOutput.executionComplete()
            || ontology.contractComplete() != originalOutput.contractComplete()
            || ontology.requiredScopeComplete() != originalOutput.requiredScopeComplete()
            || !ontology.semanticReviewState().equals(originalOutput.semanticReviewState())
            || publication.receipt().status() != org.sourceanalysis.app.artifact.ModuleCompletionStatus.SUCCEEDED_WITH_GAPS) throw invalid();
        boolean html = key == BusinessOutputArtifactKey.ONTOLOGY_VIEW_HTML;
        boolean markdown = key == BusinessOutputArtifactKey.ONTOLOGY_VIEW_MARKDOWN;
        if (!html && !markdown && key != BusinessOutputArtifactKey.ONTOLOGY_CATALOG) throw invalid();
        String body = html ? new OntologyCatalogRenderer().htmlFreshCandidateView(requiredObject(wrapper, "derivedView"))
            : markdown ? new OntologyCatalogRenderer().markdownBusinessView(requiredObject(wrapper, "derivedView"))
            : new String(json.encodeCanonical(wrapper).copyToByteArray(), StandardCharsets.UTF_8);
        if (body.getBytes(StandardCharsets.UTF_8).length > maxBytes) throw invalid();
        VerifiedCanonicalPayload catalog = refinedPayloads(publication.payloads()).get(OntologyCatalogPublisher.CATALOG_FILE);
        return new ArtifactView(runId, key, reference(catalog),
            html ? "ontology-view-html-v1" : markdown ? "ontology-view-markdown-v1" : "ontology-native-relation-adoption-catalog-v1",
            html ? "text/html" : markdown ? "text/markdown" : "application/json", body);
      }
      if (publication.payloads().stream().anyMatch(p -> OntologyCatalogPublisher.CATALOG_FILE.equals(p.descriptor().fileName())
          && "ontology-protected-by-target-catalog-v1".equals(p.descriptor().schemaVersion()))) {
        ObjectNode wrapper = reopenProtectedByTarget(ontology.catalogCheckpoint(), ontology);
        if (publication.receipt().status() != org.sourceanalysis.app.artifact.ModuleCompletionStatus.SUCCEEDED_WITH_GAPS) throw invalid();
        if (key == BusinessOutputArtifactKey.ONTOLOGY_ADMISSION || key == BusinessOutputArtifactKey.ONTOLOGY_COVERAGE) {
          String file = key == BusinessOutputArtifactKey.ONTOLOGY_ADMISSION
              ? OntologyCatalogPublisher.ADMISSION_FILE : OntologyCatalogPublisher.COVERAGE_FILE;
          VerifiedCanonicalPayload payload = refinedPayloads(publication.payloads()).get(file);
          if (payload == null || modules.resolveArtifactPolicy(
              new org.sourceanalysis.app.artifact.ArtifactPolicyKey(payload.descriptor().artifactType(),
                  payload.descriptor().schemaVersion())).publicContentExposure()
              != org.sourceanalysis.app.artifact.PublicContentExposure.PATH_FREE_COMPLETE_UTF8) throw invalid();
          String body = new String(payload.canonicalUtf8().copyToByteArray(), StandardCharsets.UTF_8);
          if (body.getBytes(StandardCharsets.UTF_8).length > maxBytes) throw invalid();
          return new ArtifactView(runId, key, reference(payload), payload.descriptor().schemaVersion(),
              payload.descriptor().mediaType().wireValue(), body);
        }
        boolean html = key == BusinessOutputArtifactKey.ONTOLOGY_VIEW_HTML;
        boolean markdown = key == BusinessOutputArtifactKey.ONTOLOGY_VIEW_MARKDOWN;
        if (!html && !markdown && key != BusinessOutputArtifactKey.ONTOLOGY_CATALOG) throw invalid();
        String body = html ? new OntologyCatalogRenderer().htmlFreshCandidateView(requiredObject(wrapper, "derivedView"))
            : markdown ? new OntologyCatalogRenderer().markdownBusinessView(requiredObject(wrapper, "derivedView"))
            : new String(json.encodeCanonical(wrapper).copyToByteArray(), StandardCharsets.UTF_8);
        if (body.getBytes(StandardCharsets.UTF_8).length > maxBytes) throw invalid();
        VerifiedCanonicalPayload catalog = refinedPayloads(publication.payloads()).get(OntologyCatalogPublisher.CATALOG_FILE);
        return new ArtifactView(runId, key, reference(catalog),
            html ? "ontology-view-html-v1" : markdown ? "ontology-view-markdown-v1" : "ontology-protected-by-target-catalog-v1",
            html ? "text/html" : markdown ? "text/markdown" : "application/json", body);
      }
      if (OntologyUsePublicationContract.isScopedProducer(publication.receipt().moduleVersion())) {
        return isScopedCatalogStage(publication)
            ? readScopedCatalog(runId, ontology, key, maxBytes)
            : readScopedComputation(runId, ontology, key, maxBytes);
      }
      boolean businessV7 = "v7".equals(publication.receipt().moduleVersion());
      boolean protectedV6 = "v6".equals(publication.receipt().moduleVersion());
      if (!Set.of("v5", "v8").contains(publication.receipt().moduleVersion()) && !protectedV6 && !businessV7)
        throw invalid();
      if (businessV7) reopenBusinessView(ontology.catalogCheckpoint());
      ObjectNode catalog =
          businessV7
              ? withoutEnvelope(
                  object(
                      refinedPayloads(publication.payloads())
                          .get(OntologyCatalogPublisher.CATALOG_FILE)
                          .canonicalUtf8()))
              : (protectedV6
                      ? reopenScopedProtectedRefined(
                          ontology.catalogCheckpoint(), publication, true)
                      : reopenScopedRefined(ontology.catalogCheckpoint(), publication, true))
                  .toJson();
      ObjectNode base = requiredObject(catalog, "baseCheckpoint");
      ModulePublicationReference baseReference =
          metadataModuleReference(requiredObject(base, "catalogCheckpoint"));
      OntologyCheckpointReader baseReader =
          scopedCheckpointReader(refinementBaseModules);
      UseTaskManifest manifest;
      List<OntologyUsePublishedOutcome> outcomes;
      OntologyUseKind ownedKind;
      OntologyVerifiedScopedSelection catalogSelection = null;
      List<OntologyScopedCatalogCheckpoint.VerifiedPrerequisite> catalogPrerequisites = List.of();
      if ("ontology-refinement-scoped-base-v1".equals(text(base, "schemaVersion"))) {
        OntologyScopedComputationCheckpoint verified =
            baseReader.reopenScopedComputation(baseReference, ontology.sourceBasis());
        if (!baseReference.equals(verified.checkpoint())
            || !verified.sourceBasis().equals(ontology.sourceBasis())
            || !verified.evidencePublication().equals(ontology.evidencePublication()))
          throw invalid();
        manifest = verified.manifest();
        outcomes = verified.publishedOutcomes();
        ownedKind = OntologyUseKind.COMPUTATION;
      } else if ("ontology-refinement-scoped-base-v2".equals(text(base, "schemaVersion"))) {
        OntologyScopedCatalogCheckpoint verified =
            baseReader.reopenScopedCatalog(baseReference, ontology.sourceBasis());
        OntologyVerifiedScopedSelection selection = verified.verifiedScopedSelection();
        OntologyUseKind stageKind = selection == null ? null : selection.readingKind();
        if (!baseReference.equals(verified.checkpoint())
            || !verified.sourceBasis().equals(ontology.sourceBasis())
            || !verified.evidencePublication().equals(ontology.evidencePublication())
            || selection == null
            || (stageKind != null
                && stageKind != OntologyUseKind.REFERENCE
                && stageKind != OntologyUseKind.BUSINESS_BINDING)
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
                            || (stageKind != null && outcome.kind() != stageKind))) throw invalid();
        manifest = verified.manifest();
        outcomes = verified.publishedOutcomes();
        ownedKind = stageKind;
        catalogSelection = selection;
        catalogPrerequisites = verified.verifiedPrerequisites();
      } else {
        throw invalid();
      }
      boolean executionComplete =
          outcomes.stream()
              .allMatch(
                  outcome -> outcome.status() != OntologyUseJobOutcome.Status.UNCERTAIN_STARTED);
      boolean contractComplete =
          outcomes.stream().allMatch(OntologyUsePublishedOutcome::contractComplete);
      VerifiedCanonicalPayload coveragePayload =
          require(
              refinedPayloads(publication.payloads()),
              OntologyCatalogPublisher.COVERAGE_FILE,
              OntologyCatalogPublisher.COVERAGE_TYPE,
              businessV7
                  ? "ontology-refinement-coverage-v3"
                  : protectedV6
                      ? "ontology-refinement-protected-coverage-v1"
                      : "ontology-refinement-coverage-v2",
              CanonicalMediaType.APPLICATION_JSON);
      ObjectNode coverage = withoutEnvelope(object(coveragePayload.canonicalUtf8()));
      if (coverage.has("refinementExecutionComplete")) {
        executionComplete =
            executionComplete && coverage.get("refinementExecutionComplete").booleanValue();
        contractComplete =
            contractComplete && coverage.get("refinementContractComplete").booleanValue();
      }
      boolean originalScopeComplete;
      if (catalogSelection != null && ownedKind == null) {
        Map<String, OntologyUsePublishedOutcome> locals = new LinkedHashMap<>();
        for (var prior : catalogPrerequisites) {
          for (var outcome : prior.publishedOutcomes()) {
            if (outcome.kind() == OntologyUseKind.LOCAL
                && locals.putIfAbsent(outcome.taskRef(), outcome) != null) throw invalid();
          }
        }
        originalScopeComplete =
            manifest.tasks().stream()
                    .map(UseTaskManifest.Task::taskRef)
                    .sorted()
                    .toList()
                    .equals(catalogSelection.finalTaskRefs())
                && catalogSelection.finalTaskRefs().stream()
                    .filter(ref -> manifest.task(ref).kind() == OntologyUseKind.LOCAL)
                    .allMatch(
                        ref -> {
                          var local = locals.get(ref);
                          return local != null
                              && local.contractComplete()
                              && (local.status() == OntologyUseJobOutcome.Status.SUCCEEDED
                                  || local.status() == OntologyUseJobOutcome.Status.REUSED);
                        });
      } else {
        List<String> allRefs =
            manifest.tasks().stream()
                .filter(task -> task.kind() == ownedKind)
                .map(UseTaskManifest.Task::taskRef)
                .sorted()
                .toList();
        List<String> actualRefs =
            outcomes.stream().map(OntologyUsePublishedOutcome::taskRef).sorted().toList();
        originalScopeComplete = allRefs.equals(actualRefs);
      }
      boolean requiredScopeComplete =
          originalScopeComplete && executionComplete && contractComplete;
      if (!manifest.oldManifestFingerprint().equals(ontology.manifestFingerprint())
          || executionComplete != ontology.executionComplete()
          || contractComplete != ontology.contractComplete()
          || requiredScopeComplete != ontology.requiredScopeComplete()
          || !(contractComplete ? "CANDIDATE_UNREVIEWED" : "CONTRACT_INVALID")
              .equals(ontology.semanticReviewState())) throw invalid();
      return businessV7
          ? readBusinessView(runId, ontology.catalogCheckpoint(), key, maxBytes, publication)
          : readRefined(runId, ontology.catalogCheckpoint(), key, maxBytes, publication);
    }
    if (ontology.kind() != OntologyRunOutput.Kind.ONTOLOGY_CATALOG) throw invalid();
    return read(runId, ontology.catalogCheckpoint(), key, maxBytes);
  }

  private ArtifactView readScopedCatalog(
      AnalysisRunId runId,
      OntologyRunOutput ontology,
      BusinessOutputArtifactKey key,
      int maxBytes) {
    OntologyScopedCatalogCheckpoint verified =
        scopedCheckpointReader(modules)
            .reopenScopedCatalog(ontology.catalogCheckpoint(), ontology.sourceBasis());
    if (!verified.checkpoint().equals(ontology.catalogCheckpoint())
        || !verified.sourceBasis().equals(ontology.sourceBasis())) throw invalid();
    validateScopedClaims(
        ontology,
        verified.manifest(),
        verified.publishedOutcomes(),
        verified.verifiedScopedSelection(),
        verified.evidencePublication(),
        verified.verifiedPrerequisites(),
        true);
    if ("v9".equals(verified.verifiedCheckpointReceipt().moduleVersion())
        && (key == BusinessOutputArtifactKey.ONTOLOGY_VIEW_HTML
            || key == BusinessOutputArtifactKey.ONTOLOGY_VIEW_MARKDOWN)) {
      VerifiedCanonicalPayload catalogPayload = verified.verifiedPayloads().stream()
          .filter(payload -> OntologyCatalogPublisher.CATALOG_FILE.equals(payload.descriptor().fileName()))
          .reduce((left, right) -> { throw invalid(); }).orElseThrow(OntologyArtifactReader::invalid);
      ObjectNode view = org.sourceanalysis.app.analysis.knowledge.OntologyFreshCandidateView
          .projectPublishedCatalog(verified);
      OntologyCatalogRenderer renderer = new OntologyCatalogRenderer();
      boolean html = key == BusinessOutputArtifactKey.ONTOLOGY_VIEW_HTML;
      String body = html ? renderer.htmlFreshCandidateView(view) : renderer.markdownBusinessView(view);
      if (body.getBytes(StandardCharsets.UTF_8).length > maxBytes) throw invalid();
      return new ArtifactView(runId, key, reference(catalogPayload),
          html ? "ontology-view-html-v1" : "ontology-view-markdown-v1",
          html ? "text/html" : "text/markdown", body);
    }
    String file =
        switch (key) {
          case ONTOLOGY_CATALOG -> OntologyCatalogPublisher.CATALOG_FILE;
          case ONTOLOGY_COVERAGE -> OntologyCatalogPublisher.COVERAGE_FILE;
          case ONTOLOGY_SOURCE_MAP -> OntologyCatalogPublisher.SOURCE_MAP_FILE;
          case ONTOLOGY_ADMISSION -> OntologyCatalogPublisher.ADMISSION_FILE;
          default -> throw invalid();
        };
    VerifiedCanonicalPayload selected =
        verified.verifiedPayloads().stream()
            .filter(payload -> file.equals(payload.descriptor().fileName()))
            .reduce(
                (left, right) -> {
                  throw invalid();
                })
            .orElseThrow(OntologyArtifactReader::invalid);
    if (selected.canonicalUtf8().size() > maxBytes) throw invalid();
    String body = new String(selected.canonicalUtf8().copyToByteArray(), StandardCharsets.UTF_8);
    return new ArtifactView(
        runId,
        key,
        reference(selected),
        selected.descriptor().schemaVersion(),
        selected.descriptor().mediaType().wireValue(),
        body);
  }

  private ArtifactView readScopedComputation(
      AnalysisRunId runId,
      OntologyRunOutput ontology,
      BusinessOutputArtifactKey key,
      int maxBytes) {
    OntologyScopedComputationCheckpoint verified =
        scopedCheckpointReader(modules)
            .reopenScopedComputation(ontology.catalogCheckpoint(), ontology.sourceBasis());
    boolean executionComplete =
        verified.publishedOutcomes().stream()
            .allMatch(
                outcome -> outcome.status() != OntologyUseJobOutcome.Status.UNCERTAIN_STARTED);
    boolean contractComplete =
        verified.publishedOutcomes().stream()
            .allMatch(OntologyUsePublishedOutcome::contractComplete);
    List<String> allComputationRefs =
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
    boolean requiredScopeComplete =
        allComputationRefs.equals(actualRefs) && executionComplete && contractComplete;
    if (!verified.checkpoint().equals(ontology.catalogCheckpoint())
        || !verified.sourceBasis().equals(ontology.sourceBasis())
        || !verified.evidencePublication().equals(ontology.evidencePublication())
        || !verified.manifest().oldManifestFingerprint().equals(ontology.manifestFingerprint())
        || executionComplete != ontology.executionComplete()
        || contractComplete != ontology.contractComplete()
        || requiredScopeComplete != ontology.requiredScopeComplete()
        || !(contractComplete ? "CANDIDATE_UNREVIEWED" : "CONTRACT_INVALID")
            .equals(ontology.semanticReviewState())) throw invalid();
    String file =
        switch (key) {
          case ONTOLOGY_CATALOG -> OntologyCatalogPublisher.CATALOG_FILE;
          case ONTOLOGY_COVERAGE -> OntologyCatalogPublisher.COVERAGE_FILE;
          case ONTOLOGY_SOURCE_MAP -> OntologyCatalogPublisher.SOURCE_MAP_FILE;
          case ONTOLOGY_ADMISSION -> OntologyCatalogPublisher.ADMISSION_FILE;
          default -> throw invalid();
        };
    VerifiedCanonicalPayload selected =
        verified.verifiedPayloads().stream()
            .filter(payload -> file.equals(payload.descriptor().fileName()))
            .findFirst()
            .orElseThrow(OntologyArtifactReader::invalid);
    if (selected.canonicalUtf8().size() > maxBytes) throw invalid();
    String body = new String(selected.canonicalUtf8().copyToByteArray(), StandardCharsets.UTF_8);
    return new ArtifactView(
        runId,
        key,
        reference(selected),
        selected.descriptor().schemaVersion(),
        selected.descriptor().mediaType().wireValue(),
        body);
  }

  public ArtifactView read(
      AnalysisRunId runId,
      ModulePublicationReference checkpoint,
      BusinessOutputArtifactKey key,
      int maxBytes) {
    if (runId == null || checkpoint == null || !ontologyKey(key) || maxBytes <= 0) throw invalid();
    ReopenedModulePublication publication = modules.reopen(checkpoint);
    if (!checkpoint.equals(publication.reference())
        || !(checkpoint.address() instanceof AnalysisStepModuleAddress address)
        || !runId.equals(address.runId())
        || address.analysisStepKey() != AnalysisStepKey.REPOSITORY_KNOWLEDGE
        || address.moduleNumber() != 6
        || !"ontology-catalog-publisher".equals(address.moduleKey())) throw invalid();
    if (cumulativeNativeVerifier != null)
      return readCumulativeNative(runId, checkpoint, key, maxBytes, publication, null, null);
    if (nativeContinuationVerifier != null)
      return readNativeContinuation(runId, checkpoint, key, maxBytes, publication, null, null);
    if (savedReferenceCoreVerifier != null)
      return readSavedReferenceCore(runId, checkpoint, key, maxBytes, publication, null);
    if (Set.of(OntologyNativeReadingHandoff.PRODUCER, OntologyNativeReadingHandoff.ISSUE_GUIDED_PRODUCER).contains(publication.receipt().moduleVersion()))
      return readNativeFirstReadingReviews(runId, checkpoint, key, maxBytes, publication, null);
    if (Set.of("v11", "v12", "v13", "v14", "v15", "v16", "v17", "v18", "v19", "v20", "v21", "v22", "v23", "v24", "v25", "v27", "v28", "v29", "v30", "v31", "v32", OntologyCitationLifecycleContract.PRODUCER).contains(publication.receipt().moduleVersion())) {
      return readSeparatedBusinessView(runId, checkpoint, key, maxBytes, publication, null);
    }
    if ("v1".equals(publication.receipt().moduleVersion())) {
      return readLegacyEntityCatalog(runId, checkpoint, key, maxBytes, publication);
    }
    if ("v2".equals(publication.receipt().moduleVersion()) && steps != null) {
      return readUse(runId, checkpoint, key, maxBytes, publication);
    }
    if ("v3".equals(publication.receipt().moduleVersion())) {
      return readRefined(runId, checkpoint, key, maxBytes, publication);
    }
    if ("v5".equals(publication.receipt().moduleVersion())
        || "v8".equals(publication.receipt().moduleVersion())) {
      return readRefined(runId, checkpoint, key, maxBytes, publication);
    }
    if ("v6".equals(publication.receipt().moduleVersion())) {
      return readRefined(runId, checkpoint, key, maxBytes, publication);
    }
    if ("v7".equals(publication.receipt().moduleVersion())) {
      return readBusinessView(runId, checkpoint, key, maxBytes, publication);
    }
    throw invalid();
  }

  /**
   * Reopens the v2 first-round checkpoint and joint outcomes as the immutable refinement base.
   *
   * <p>This intentionally stops before the legacy catalog admission overlay: a withheld catalog
   * remains readable candidate evidence for the second-layer refinement boundary.
   */
  public OntologyRefinementInput readRefinementBase(
      ModulePublicationReference catalogCheckpoint,
      SelectedSourceBasis expectedBasis,
      OntologyRefinementInput.Scope scope,
      OntologyRefinementInput.Budget budget) {
    return openRefinementBase(catalogCheckpoint, expectedBasis, scope, budget).input();
  }

  /** Independently reopens a supported scoped v4 base before constructing its refinement input. */
  public OntologyRefinementInput openScopedRefinementBase(
      ModulePublicationReference scopedCheckpoint,
      SelectedSourceBasis expectedBasis,
      OntologyRefinementInput.Scope scope,
      OntologyRefinementInput.Budget budget) {
    return openScopedRefinementBase(scopedCheckpoint, expectedBasis, scope, budget, null);
  }

  private OntologyRefinementInput openScopedRefinementBase(
      ModulePublicationReference scopedCheckpoint, SelectedSourceBasis expectedBasis,
      OntologyRefinementInput.Scope scope, OntologyRefinementInput.Budget budget,
      java.util.function.Consumer<OntologyScopedCatalogCheckpoint> catalogClaims) {
    if (scopedCheckpoint == null
        || expectedBasis == null
        || scope == null
        || budget == null
        || steps == null) {
      throw invalid();
    }
    requireUseCatalogCheckpoint(scopedCheckpoint);
    ReopenedModulePublication publication = modules.reopen(scopedCheckpoint);
    if (!scopedCheckpoint.equals(publication.reference())
        || !OntologyUsePublicationContract.isCompleteScopedProducer(publication.receipt().moduleVersion())) throw invalid();
    VerifiedCanonicalPayload catalog =
        publication.payloads().stream()
            .filter(
                value ->
                    OntologyCatalogPublisher.CATALOG_FILE.equals(value.descriptor().fileName()))
            .reduce(
                (left, right) -> {
                  throw invalid();
                })
            .orElseThrow(OntologyArtifactReader::invalid);
    ObjectNode catalogDocument = object(catalog.canonicalUtf8());
    JsonNode kind = catalogDocument.get("readingKind");
    boolean mixed =
        kind != null
            && kind.isNull()
            && "MIXED_CATALOG".equals(catalogDocument.path("stageProfile").asText());
    if (kind == null || (!kind.isTextual() && !mixed)) throw invalid();
    OntologyCheckpointReader reader = scopedCheckpointReader(modules);
    if (mixed
        || "REFERENCE".equals(kind.textValue())
        || "BUSINESS_BINDING".equals(kind.textValue())) {
      OntologyScopedCatalogCheckpoint verified =
          reader.reopenScopedCatalog(scopedCheckpoint, expectedBasis);
      OntologyVerifiedScopedSelection selection = verified.verifiedScopedSelection();
      if (selection == null
          || (mixed
              ? selection.readingKind() != null
              : selection.readingKind() == null
                  || !kind.textValue().equals(selection.readingKind().name()))
          || !OntologyUsePublicationContract.isCompleteScopedProducer(verified.verifiedCheckpointReceipt().moduleVersion())
          || !scopedCheckpoint.equals(verified.checkpoint())
          || !expectedBasis.equals(verified.sourceBasis())
          || !scope.taskRefs().equals(selection.finalTaskRefs())) throw invalid();
      if (catalogClaims != null) catalogClaims.accept(verified);
      return OntologyRefinementInput.readScopedCatalog(verified, scope, budget);
    }
    if (!"COMPUTATION".equals(kind.textValue()) || catalogClaims != null) throw invalid();
    OntologyScopedComputationCheckpoint verified =
        reader.reopenScopedComputation(scopedCheckpoint, expectedBasis);
    OntologyVerifiedScopedSelection selection = verified.verifiedScopedSelection();
    if (selection == null
        || !OntologyUsePublicationContract.isCompleteScopedProducer(verified.verifiedCheckpointReceipt().moduleVersion())
        || !scopedCheckpoint.equals(verified.checkpoint())
        || !expectedBasis.equals(verified.sourceBasis())
        || !scope.taskRefs().equals(selection.finalTaskRefs())) {
      throw invalid();
    }
    return OntologyRefinementInput.readScopedCanonical(
        verified.sourceBasis(),
        verified.checkpoint(),
        verified.evidencePublication(),
        verified.controls(),
        selection,
        verified.publishedOutcomes(),
        scope,
        budget);
  }

  /**
   * Freshly opens one v2 refinement base and returns the canonical handoff with its same-execution
   * verification binding.
   *
   * <p>The binding is constructed only after the complete v2 reader checks have passed. It carries
   * identity and receipt metadata only; it never retains the reopened publication or its payload
   * bytes. Public calls always open again, and no process-wide cache participates in this path.
   */
  public OpenedRefinementBase openRefinementBase(
      ModulePublicationReference catalogCheckpoint,
      SelectedSourceBasis expectedBasis,
      OntologyRefinementInput.Scope scope,
      OntologyRefinementInput.Budget budget) {
    if (catalogCheckpoint == null || expectedBasis == null || scope == null || budget == null) {
      throw invalid();
    }
    if (refinementBaseModules != modules) {
      return (scopedProjectionVerifier == null
              ? new OntologyArtifactReader(refinementBaseModules, steps)
              : routedScopedReader(refinementBaseModules, refinementBaseModules, refinementBaseModules))
          .openRefinementBase(catalogCheckpoint, expectedBasis, scope, budget);
    }
    requireUseCatalogCheckpoint(catalogCheckpoint);
    ReopenedModulePublication publication = modules.reopen(catalogCheckpoint);
    if (!catalogCheckpoint.equals(publication.reference())
        || steps == null
        || !"v2".equals(publication.receipt().moduleVersion())) {
      throw invalid();
    }
    UseValues values = reopenUseValues(publication);
    if (!expectedBasis.equals(values.first().sourceBasis())) {
      throw invalid();
    }
    if (!values.first().controls().equals(publication.receipt().controls())) {
      throw invalid();
    }

    OntologyUseCheckpoint scopedFirst = scopedFirst(values.first(), scope);
    List<OntologyUsePublishedOutcome> scopedJoint = scopedOutcomes(values.pairOutcomes(), scope);
    requireExactScope(
        values.first().manifest(), scopedFirst.publishedOutcomes(), scopedJoint, scope);
    OntologyRefinementInput input =
        OntologyRefinementInput.readCanonical(
            scopedFirst, scopedJoint, values.catalogSourceMap(), scope, budget, catalogCheckpoint);
    ObjectNode inputWire = input.toJson();
    Map<String, String> canonicalSourceMapDigests = new LinkedHashMap<>();
    JsonNode sourceMaps = inputWire.get("sourceMaps");
    if (!(sourceMaps instanceof ArrayNode)) throw invalid();
    for (JsonNode sourceMap : sourceMaps) {
      if (!(sourceMap instanceof ObjectNode entry)) throw invalid();
      String ref = text(entry, "ref");
      if ((ref.equals("canonical-source-map") || ref.startsWith("canonical-outcome:"))
          && canonicalSourceMapDigests.putIfAbsent(ref, hash(requiredObject(entry, "value")))
              != null) {
        throw invalid();
      }
    }
    if (!canonicalSourceMapDigests.containsKey("canonical-source-map")) throw invalid();
    return new OpenedRefinementBase(
        input,
        new VerifiedRefinementBase(
            catalogCheckpoint,
            publication.receipt(),
            values.first().sourceBasis(),
            scope,
            requiredObject(inputWire, "baseCheckpoint"),
            canonicalSourceMapDigests,
            modules,
            steps));
  }

  /**
   * Reopens the independent v3 refinement publication without interpreting it as a v2 R/C/B
   * catalog. The log owns raw artifacts; the stored catalog deliberately omits those bytes.
   */
  public OntologyRefinementInput.EffectiveCatalog reopenRefined(
      ModulePublicationReference checkpoint) {
    if (checkpoint == null) throw invalid();
    requireUseCatalogCheckpoint(checkpoint);
    ReopenedModulePublication publication = modules.reopen(checkpoint);
    return reopenRefined(checkpoint, publication);
  }

  /** Reopens a scoped v5 refinement against its independently verified v4 base. */
  public OntologyRefinementInput.EffectiveCatalog reopenScopedRefined(
      ModulePublicationReference checkpoint) {
    if (checkpoint == null) throw invalid();
    requireUseCatalogCheckpoint(checkpoint);
    return reopenScopedRefined(checkpoint, modules.reopen(checkpoint), true);
  }

  /** A source-aware, freshly verified v8 parent and the exact input used to replay it. */
  public static final class OpenedScopedRefinementParent {
    private final ModulePublicationReference checkpoint;
    private final OntologyRefinementInput input;
    private final OntologyRefinementInput.EffectiveCatalog effective;
    private final Map<String, ObjectNode> readingEvidence;
    private final List<ObjectNode> isolatedReplayEvidence;
    private final List<ObjectNode> isolatedReplayTrace;

    private OpenedScopedRefinementParent(ModulePublicationReference checkpoint,
        OntologyRefinementInput input, OntologyRefinementInput.EffectiveCatalog effective,
        Map<String, ObjectNode> readingEvidence, List<ObjectNode> isolatedReplayEvidence,
        List<ObjectNode> isolatedReplayTrace) {
      this.checkpoint = checkpoint;
      this.input = input;
      this.effective = effective;
      this.readingEvidence = Map.copyOf(readingEvidence);
      this.isolatedReplayEvidence = isolatedReplayEvidence.stream().map(ObjectNode::deepCopy).toList();
      this.isolatedReplayTrace = isolatedReplayTrace.stream().map(ObjectNode::deepCopy).toList();
    }

    public ModulePublicationReference checkpoint() { return checkpoint; }
    public OntologyRefinementInput input() { return input; }
    public OntologyRefinementInput.EffectiveCatalog effectiveCatalog() { return effective; }
    public ObjectNode readingEvidence(String taskKey) {
      ObjectNode value = readingEvidence.get(taskKey);
      if (value == null) throw invalid();
      return value.deepCopy();
    }
    public ObjectNode isolatedReplayEvidence(String taskKey, String targetSlot, String category, String rawRecordPath) {
      ObjectNode matched = null;
      for (ObjectNode value : isolatedReplayEvidence) {
        if (value.path("taskKey").asText().equals(taskKey)
            && value.path("targetSlot").asText().equals(targetSlot)
            && value.path("category").asText().equals(category)
            && value.path("recordPath").asText().equals(rawRecordPath)) {
          if (matched != null) throw invalid();
          matched = value;
        }
      }
      if (matched == null) throw invalid();
      return matched.deepCopy();
    }
    /** Typed namespace conversion only; callers must separately authenticate any input record. */
    public ObjectNode rewriteIsolatedReplayRecord(
        String taskKey, String targetSlot, String category, String rawRecordPath, ObjectNode record) {
      isolatedReplayEvidence(taskKey, targetSlot, category, rawRecordPath);
      ObjectNode matched = null;
      for (ObjectNode trace : isolatedReplayTrace)
        if (taskKey.equals(trace.path("taskKey").asText()) && targetSlot.equals(trace.path("targetSlot").asText())
            && category.equals(trace.path("category").asText()) && rawRecordPath.equals(trace.path("recordPath").asText())) {
          if (matched != null) throw invalid();
          matched = trace;
        }
      if (matched == null || !record.path("key").equals(matched.path("rawRecord").path("key"))
          || !(matched.path("namespace") instanceof ArrayNode namespace)) throw invalid();
      return org.sourceanalysis.app.analysis.knowledge.OntologyRefinementOverlay.rewriteWithRecordedNamespace(record, category, namespace);
    }
    public ArrayNode isolatedReplayNamespace(String taskKey, String targetSlot, String category, String rawRecordPath) {
      isolatedReplayEvidence(taskKey, targetSlot, category, rawRecordPath);
      ObjectNode matched = null;
      for (ObjectNode trace : isolatedReplayTrace)
        if (taskKey.equals(trace.path("taskKey").asText()) && targetSlot.equals(trace.path("targetSlot").asText())
            && category.equals(trace.path("category").asText()) && rawRecordPath.equals(trace.path("recordPath").asText())) {
          if (matched != null) throw invalid();
          matched = trace;
        }
      if (matched == null || !(matched.path("namespace") instanceof ArrayNode namespace)) throw invalid();
      return namespace.deepCopy();
    }
  }

  /** Replays the complete v8 parent before exposing its paired input and effective catalog. */
  public OpenedScopedRefinementParent openScopedRefinementParent(ModulePublicationReference checkpoint) {
    return openScopedRefinementParentInternal(checkpoint, null);
  }

  public OpenedScopedRefinementParent openScopedRefinementParent(
      ModulePublicationReference checkpoint, AnalysisRunId runId, AnalysisRunOutput output) {
    if (checkpoint == null || runId == null || output == null || output.ontologyOutput() == null
        || output.ontologyOutput().kind() != OntologyRunOutput.Kind.ONTOLOGY_SCOPED_CATALOG
        || output.ontologyOutput().singleCheckpoint() != null
        || !checkpoint.equals(output.ontologyOutput().catalogCheckpoint())
        || !(checkpoint.address() instanceof AnalysisStepModuleAddress address)
        || !runId.equals(address.runId()) || address.analysisStepKey() != AnalysisStepKey.REPOSITORY_KNOWLEDGE
        || address.moduleNumber() != 6 || !"ontology-catalog-publisher".equals(address.moduleKey())
        || steps == null) throw invalid();
    return openScopedRefinementParentInternal(checkpoint, output.ontologyOutput());
  }

  private OpenedScopedRefinementParent openScopedRefinementParentInternal(
      ModulePublicationReference checkpoint, OntologyRunOutput output) {
    if (checkpoint == null || sourceTextReader == null) throw invalid();
    ReopenedModulePublication publication = modules.reopen(checkpoint);
    if (!checkpoint.equals(publication.reference()) || !"v8".equals(publication.receipt().moduleVersion())) throw invalid();
    requireUseCatalogCheckpoint(checkpoint);
    List<ObjectNode> trace = new java.util.ArrayList<>();
    ReopenedRefinementPayloads reopened =
        reopenRefinementPayloads(checkpoint, publication, true, true, false, trace, output);
    OntologyRefinementInput.EffectiveCatalog effective = reopened.effective();
    Map<String, VerifiedCanonicalPayload> payloads = refinedPayloads(publication.payloads());
    ObjectNode catalog = reopened.catalog();
    OntologyRefinementInput input = OntologyRefinementInput.reopen(reopened.scopedInput());
    Map<String, ObjectNode> readings = new java.util.LinkedHashMap<>();
    OntologyPublicationSupport.forEachCanonicalJsonl(
        payloads.get(OntologyCatalogPublisher.SOURCE_MAP_FILE).canonicalUtf8(), row -> {
          String ref = row.path("ref").asText();
          if (!ref.startsWith("refinement-reading:")) return;
          ObjectNode value = requiredObject(row, "value");
          String key = text(value, "taskKey");
          if (!ref.equals("refinement-reading:" + key)
              || readings.putIfAbsent(key, value.deepCopy()) != null) throw invalid();
        });
    List<ObjectNode> isolatedEvidence = new java.util.ArrayList<>();
    for (ObjectNode item : trace) {
      ObjectNode row = requiredObject(item, "isolatedRow");
      int matches = 0;
      for (JsonNode saved : catalog.path("isolated"))
        if (sameCanonical(row, saved)) matches++;
      if (matches != 1) continue;
      ObjectNode evidence = com.fasterxml.jackson.databind.node.JsonNodeFactory.instance.objectNode();
      evidence.put("schemaVersion", "ontology-v8-isolated-replay-evidence-v1");
      for (String field : List.of("taskKey", "targetSlot", "category", "recordPath", "namespaceAddress"))
        evidence.put(field, text(item, field));
      evidence.put("rawRecordSha256", hash(requiredObject(item, "rawRecord")));
      evidence.put("isolatedRecordSha256", hash(requiredObject(row, "record")));
      evidence.put("isolationReason", text(row, "isolationReason"));
      evidence.set("isolatedRow", row.deepCopy());
      isolatedEvidence.add(evidence);
    }
    return new OpenedScopedRefinementParent(checkpoint, input, effective, readings, isolatedEvidence, trace);
  }

  /** Freshly verifies the v7 five-file publication and returns its single saved derivation. */
  public ObjectNode reopenBusinessView(ModulePublicationReference checkpoint) {
    return reopenBusinessViewLineage(checkpoint).derivedView();
  }

  /**
   * The internal derivation and plan saved together by one verified v7 publication. The plan's
   * presence here does not establish its applicability to records from another publication.
   */
  public static final class VerifiedBusinessViewLineage {
    private final ModulePublicationReference checkpoint;
    private final ObjectNode derivedView;
    private final ObjectNode reviewedViewPlan;

    private VerifiedBusinessViewLineage(
        ModulePublicationReference checkpoint, ObjectNode derivedView, ObjectNode reviewedViewPlan) {
      this.checkpoint = checkpoint;
      this.derivedView = derivedView.deepCopy();
      this.reviewedViewPlan = reviewedViewPlan.deepCopy();
    }

    public ModulePublicationReference checkpoint() {
      return checkpoint;
    }

    public ObjectNode derivedView() {
      return derivedView.deepCopy();
    }

    public ObjectNode reviewedViewPlan() {
      return reviewedViewPlan.deepCopy();
    }
  }

  /** Freshly verifies one v7 publication and reads its saved internal derivation and plan. */
  public VerifiedBusinessViewLineage reopenBusinessViewLineage(
      ModulePublicationReference checkpoint) {
    if (checkpoint == null || steps == null) throw invalid();
    ReopenedModulePublication publication = modules.reopen(checkpoint);
    if (!checkpoint.equals(publication.reference())
        || !"v7".equals(publication.receipt().moduleVersion())) {
      throw invalid();
    }
    Map<String, VerifiedCanonicalPayload> payloads = refinedPayloads(publication.payloads());
    VerifiedCanonicalPayload catalogPayload =
        require(
            payloads,
            OntologyCatalogPublisher.CATALOG_FILE,
            OntologyCatalogPublisher.CATALOG_TYPE,
            "ontology-refinement-catalog-v3",
            CanonicalMediaType.APPLICATION_JSON);
    VerifiedCanonicalPayload coveragePayload =
        require(
            payloads,
            OntologyCatalogPublisher.COVERAGE_FILE,
            OntologyCatalogPublisher.COVERAGE_TYPE,
            "ontology-refinement-coverage-v3",
            CanonicalMediaType.APPLICATION_JSON);
    VerifiedCanonicalPayload admissionPayload =
        require(
            payloads,
            OntologyCatalogPublisher.ADMISSION_FILE,
            OntologyCatalogPublisher.ADMISSION_TYPE,
            "ontology-refinement-admission-v3",
            CanonicalMediaType.APPLICATION_JSON);
    VerifiedCanonicalPayload logPayload =
        require(
            payloads,
            OntologyCatalogPublisher.REFINEMENT_FILE,
            OntologyCatalogPublisher.REFINEMENT_TYPE,
            "ontology-refinement-log-v3",
            CanonicalMediaType.APPLICATION_X_NDJSON);
    VerifiedCanonicalPayload mapPayload =
        require(
            payloads,
            OntologyCatalogPublisher.SOURCE_MAP_FILE,
            OntologyCatalogPublisher.SOURCE_MAP_TYPE,
            "ontology-refinement-source-map-v3",
            CanonicalMediaType.APPLICATION_X_NDJSON);
    ObjectNode catalogDocument = object(catalogPayload.canonicalUtf8());
    ObjectNode coverageDocument = object(coveragePayload.canonicalUtf8());
    ObjectNode admissionDocument = object(admissionPayload.canonicalUtf8());
    requireEnvelope(
        catalogDocument,
        catalogPayload,
        "ontology-refinement-catalog-v3",
        OntologyCatalogPublisher.CATALOG_TYPE);
    requireEnvelope(
        coverageDocument,
        coveragePayload,
        "ontology-refinement-coverage-v3",
        OntologyCatalogPublisher.COVERAGE_TYPE);
    requireEnvelope(
        admissionDocument,
        admissionPayload,
        "ontology-refinement-admission-v3",
        OntologyCatalogPublisher.ADMISSION_TYPE);
    ObjectNode catalog = withoutEnvelope(catalogDocument);
    ObjectNode coverage = withoutEnvelope(coverageDocument);
    ObjectNode admission = withoutEnvelope(admissionDocument);
    requireFields(
        catalog, Set.of("schemaVersion", "sourceBasis", "scope", "baseCheckpoint", "derivedView"));
    ObjectNode derived = requiredObject(catalog, "derivedView");
    if (!"ontology-derived-view-v1".equals(text(derived, "schemaVersion"))
        || !derived.path("effectiveCatalog").isObject()
        || !derived.path("memberEvidence").isArray()
        || !derived.path("aliases").isArray()
        || !derived.path("issues").isArray()
        || !derived.path("dispositions").isArray()) throw invalid();
    validateRefinementCoverage(catalog, coverage, "ontology-refinement-coverage-v3");
    validateRefinementAdmission(catalog, coverage, admission, "ontology-refinement-admission-v3");
    SelectedSourceBasis basis =
        OntologyRuntimeCodec.decodeSelectedSourceBasis(requiredObject(catalog, "sourceBasis"));
    ObjectNode baseCatalog = catalog.deepCopy();
    baseCatalog.set("sourceBasis", OntologyPublicationSupport.metadataNode(basis));
    ObjectNode input = validateScopedRefinementBase(baseCatalog, coverage, publication, false);
    ArrayNode raw =
        refinementRawArtifacts(logPayload, catalog, coverage, true, "ontology-refinement-log-v3");
    if (!sameCanonical(raw, input.path("rawArtifacts"))) throw invalid();
    validateRefinementSourceMaps(
        mapPayload, catalog, coverage, null, input, "ontology-refinement-source-map-v3");
    return privateBusinessView(checkpoint, mapPayload, derived);
  }

  /**
   * Reopens only the closed v6 protected variant, including its exact prior-v5 publication and
   * original BUILD raw-response linkage. It is intentionally not an alias for the v5 reader.
   */
  public OntologyRefinementInput.EffectiveCatalog reopenScopedProtectedRefined(
      ModulePublicationReference checkpoint) {
    if (checkpoint == null) throw invalid();
    requireUseCatalogCheckpoint(checkpoint);
    return reopenScopedProtectedRefined(checkpoint, modules.reopen(checkpoint), true);
  }

  /**
   * Interprets one publication that the caller has already freshly reopened and bound to {@code
   * checkpoint}. This private overload keeps a public artifact read to one physical module-store
   * reopen while preserving a new reopen at every public entry point.
   */
  private OntologyRefinementInput.EffectiveCatalog reopenRefined(
      ModulePublicationReference checkpoint, ReopenedModulePublication publication) {
    return reopenRefined(checkpoint, publication, true);
  }

  /**
   * Reopens the complete v3 publication for a derived view without retaining private raw artifact
   * bytes after their log rows have been checked.
   */
  private OntologyRefinementInput.EffectiveCatalog reopenRefinedForProjection(
      ModulePublicationReference checkpoint, ReopenedModulePublication publication) {
    return reopenRefined(checkpoint, publication, false);
  }

  private OntologyRefinementInput.EffectiveCatalog reopenRefined(
      ModulePublicationReference checkpoint,
      ReopenedModulePublication publication,
      boolean retainRawArtifacts) {
    if (checkpoint == null || publication == null) throw invalid();
    requireUseCatalogCheckpoint(checkpoint);
    if (!checkpoint.equals(publication.reference())
        || !"v3".equals(publication.receipt().moduleVersion())) {
      throw invalid();
    }
    return reopenRefinementPayloads(checkpoint, publication, retainRawArtifacts, false, false);
  }

  private OntologyRefinementInput.EffectiveCatalog reopenScopedRefined(
      ModulePublicationReference checkpoint,
      ReopenedModulePublication publication,
      boolean retainRawArtifacts) {
    if (checkpoint == null || publication == null) throw invalid();
    requireUseCatalogCheckpoint(checkpoint);
    if (!checkpoint.equals(publication.reference())
        || !Set.of("v5", "v8").contains(publication.receipt().moduleVersion())) throw invalid();
    if ("v8".equals(publication.receipt().moduleVersion()) && sourceTextReader == null) throw invalid();
    return reopenRefinementPayloads(checkpoint, publication, retainRawArtifacts, true, false);
  }

  private OntologyRefinementInput.EffectiveCatalog reopenScopedProtectedRefined(
      ModulePublicationReference checkpoint,
      ReopenedModulePublication publication,
      boolean retainRawArtifacts) {
    if (checkpoint == null || publication == null) throw invalid();
    requireUseCatalogCheckpoint(checkpoint);
    if (!checkpoint.equals(publication.reference())
        || !"v6".equals(publication.receipt().moduleVersion())) throw invalid();
    return reopenRefinementPayloads(checkpoint, publication, retainRawArtifacts, true, true);
  }

  private OntologyRefinementInput.EffectiveCatalog reopenRefinementPayloads(
      ModulePublicationReference checkpoint,
      ReopenedModulePublication publication,
      boolean retainRawArtifacts,
      boolean scoped,
      boolean protectedV6) {
    return reopenRefinementPayloads(checkpoint, publication, retainRawArtifacts, scoped, protectedV6, null, null).effective();
  }

  private record ReopenedRefinementPayloads(
      OntologyRefinementInput.EffectiveCatalog effective, ObjectNode scopedInput, ObjectNode catalog) {}

  private ReopenedRefinementPayloads reopenRefinementPayloads(
      ModulePublicationReference checkpoint,
      ReopenedModulePublication publication,
      boolean retainRawArtifacts,
      boolean scoped,
      boolean protectedV6,
      List<ObjectNode> isolatedTrace, OntologyRunOutput outputClaims) {
    String catalogSchema =
        protectedV6
            ? "ontology-refinement-protected-catalog-v1"
            : scoped
                ? "ontology-refinement-catalog-v2"
                : OntologyCatalogPublisher.REFINEMENT_CATALOG_SCHEMA;
    String coverageSchema =
        protectedV6
            ? "ontology-refinement-protected-coverage-v1"
            : scoped
                ? "ontology-refinement-coverage-v2"
                : OntologyCatalogPublisher.REFINEMENT_COVERAGE_SCHEMA;
    String admissionSchema =
        protectedV6
            ? "ontology-refinement-protected-admission-v1"
            : scoped
                ? "ontology-refinement-admission-v2"
                : OntologyCatalogPublisher.REFINEMENT_ADMISSION_SCHEMA;
    String logSchema =
        protectedV6
            ? "ontology-refinement-protected-log-v1"
            : scoped
                ? "ontology-refinement-log-v2"
                : OntologyCatalogPublisher.REFINEMENT_LOG_SCHEMA;
    String sourceMapSchema =
        protectedV6
            ? "ontology-refinement-protected-source-map-v1"
            : scoped
                ? "ontology-refinement-source-map-v2"
                : OntologyCatalogPublisher.REFINEMENT_SOURCE_MAP_SCHEMA;
    Map<String, VerifiedCanonicalPayload> payloads = refinedPayloads(publication.payloads());
    VerifiedCanonicalPayload catalogPayload =
        require(
            payloads,
            OntologyCatalogPublisher.CATALOG_FILE,
            OntologyCatalogPublisher.CATALOG_TYPE,
            catalogSchema,
            CanonicalMediaType.APPLICATION_JSON);
    VerifiedCanonicalPayload coveragePayload =
        require(
            payloads,
            OntologyCatalogPublisher.COVERAGE_FILE,
            OntologyCatalogPublisher.COVERAGE_TYPE,
            coverageSchema,
            CanonicalMediaType.APPLICATION_JSON);
    VerifiedCanonicalPayload admissionPayload =
        require(
            payloads,
            OntologyCatalogPublisher.ADMISSION_FILE,
            OntologyCatalogPublisher.ADMISSION_TYPE,
            admissionSchema,
            CanonicalMediaType.APPLICATION_JSON);
    VerifiedCanonicalPayload refinementPayload =
        require(
            payloads,
            OntologyCatalogPublisher.REFINEMENT_FILE,
            OntologyCatalogPublisher.REFINEMENT_TYPE,
            logSchema,
            CanonicalMediaType.APPLICATION_X_NDJSON);
    VerifiedCanonicalPayload sourceMapPayload =
        require(
            payloads,
            OntologyCatalogPublisher.SOURCE_MAP_FILE,
            OntologyCatalogPublisher.SOURCE_MAP_TYPE,
            sourceMapSchema,
            CanonicalMediaType.APPLICATION_X_NDJSON);

    ObjectNode catalogDocument = object(catalogPayload.canonicalUtf8());
    ObjectNode coverageDocument = object(coveragePayload.canonicalUtf8());
    ObjectNode admissionDocument = object(admissionPayload.canonicalUtf8());
    requireEnvelope(
        catalogDocument, catalogPayload, catalogSchema, OntologyCatalogPublisher.CATALOG_TYPE);
    requireEnvelope(
        coverageDocument, coveragePayload, coverageSchema, OntologyCatalogPublisher.COVERAGE_TYPE);
    requireEnvelope(
        admissionDocument,
        admissionPayload,
        admissionSchema,
        OntologyCatalogPublisher.ADMISSION_TYPE);

    ObjectNode catalog = withoutEnvelope(catalogDocument);
    if (catalog.has("rawArtifacts")) throw invalid();
    if ("v8".equals(publication.receipt().moduleVersion())
        && !"ontology-refinement-scoped-base-v2".equals(
            catalog.path("baseCheckpoint").path("schemaVersion").asText())) throw invalid();
    ObjectNode coverage = withoutEnvelope(coverageDocument);
    ObjectNode admission = withoutEnvelope(admissionDocument);
    validateRefinementCoverage(catalog, coverage, coverageSchema);
    validateRefinementAdmission(catalog, coverage, admission, admissionSchema);
    ObjectNode scopedInput =
        scoped ? validateScopedRefinementBase(catalog, coverage, publication, protectedV6,
            outputClaims == null ? null : verified -> verifyScopedUseOutputClaims(verified, coverage, outputClaims)) : null;
    VerifiedRefinementBase verifiedBase = scoped ? null : validateRefinementBase(catalog, coverage);
    ArrayNode rawArtifacts =
        refinementRawArtifacts(
            refinementPayload, catalog, coverage, scoped || retainRawArtifacts, logSchema);
    boolean readingV8 = "v8".equals(publication.receipt().moduleVersion());
    validateRefinementSourceMaps(
        sourceMapPayload, catalog, coverage, verifiedBase, scopedInput, sourceMapSchema, readingV8);
    if (scoped) validateScopedCatalog(catalog, coverage, scopedInput, rawArtifacts);
    if (readingV8) validateSourceBoundReadingEvidence(sourceMapPayload, catalog, scopedInput, rawArtifacts, isolatedTrace);
    if (protectedV6) {
      validateProtectedScopedCatalog(
          publication, catalog, coverage, admission, rawArtifacts, scopedInput);
    }

    ObjectNode effective = catalog.deepCopy();
    if (protectedV6) {
      effective.put("schemaVersion", OntologyRefinementInput.EffectiveCatalog.VERSION_V2);
    }
    effective.set(
        "rawArtifacts", retainRawArtifacts ? rawArtifacts : JsonNodeFactory.instance.arrayNode());
    return new ReopenedRefinementPayloads(
        OntologyRefinementInput.EffectiveCatalog.reopen(effective), scopedInput, catalog);
  }

  private ArtifactView readSeparatedBusinessView(
      AnalysisRunId runId,
      ModulePublicationReference checkpoint,
      BusinessOutputArtifactKey key,
      int maxBytes,
      ReopenedModulePublication publication,
      AnalysisRunOutput output) {
    return readSeparatedBusinessView(runId, checkpoint, key, maxBytes, publication, output, null);
  }

  private ArtifactView readSeparatedBusinessView(AnalysisRunId runId, ModulePublicationReference checkpoint,
      BusinessOutputArtifactKey key, int maxBytes, ReopenedModulePublication publication,
      AnalysisRunOutput output, CatalogCapture capture) {
    if (Set.of("v28","v29","v30","v31","v32",OntologyCitationLifecycleContract.PRODUCER).contains(publication.receipt().moduleVersion()))
      return readScopedRelationView(runId, checkpoint, key, maxBytes, publication, output, capture);
    if ("v27".equals(publication.receipt().moduleVersion()))
      return readReviewedCompositionView(runId, checkpoint, key, maxBytes, publication, output, capture);
    if ("v25".equals(publication.receipt().moduleVersion()))
      return readCurrentRecordBusinessView(runId, checkpoint, key, maxBytes, publication, output, capture);
    boolean view = Set.of("v12", "v13", "v14", "v15", "v16", "v17", "v18", "v19", "v20", "v21", "v22", "v23", "v24").contains(publication.receipt().moduleVersion());
    if ("v24".equals(publication.receipt().moduleVersion()))
      return readCompactBusinessView(runId, checkpoint, key, maxBytes, publication, output);
    if (key == BusinessOutputArtifactKey.ONTOLOGY_BUSINESS_READING) {
      if ("v23".equals(publication.receipt().moduleVersion()))
        return readPersistedBusinessReading(runId, checkpoint, maxBytes, publication, output);
      if (!"v12".equals(publication.receipt().moduleVersion())) throw invalid();
    }
    CanonicalModuleArtifactStore preloaded = preloadedPublicationStore(checkpoint, publication);
    OntologyRunOutput original;
    OntologyBusinessViewImport.VerifiedCurrentBusinessView verifiedView = null;
    if (view) {
      verifiedView = OntologyBusinessViewImport.reopenCurrentBusinessView(preloaded, checkpoint);
      original = verifiedView.originalOutput();
    } else {
      var verified = OntologyBusinessViewImport.reopenSemanticHandoff(preloaded, checkpoint);
      original = verified.originalOutput();
    }
    if (output != null) {
      OntologyRunOutput current = output.ontologyOutput();
      requireSeparatedOutput(checkpoint, current, original);
      if (!original.sourceBasis().equals(output.selectedSourceBasis())
          || !original.evidencePublication().address().runId().equals(output.sourceRunId())) {
        throw invalid();
      }
    }
    boolean html = key == BusinessOutputArtifactKey.ONTOLOGY_VIEW_HTML;
    boolean markdown = key == BusinessOutputArtifactKey.ONTOLOGY_VIEW_MARKDOWN;
    boolean reading = key == BusinessOutputArtifactKey.ONTOLOGY_BUSINESS_READING;
    String file = switch (key) {
      case ONTOLOGY_CATALOG, ONTOLOGY_VIEW_HTML, ONTOLOGY_VIEW_MARKDOWN, ONTOLOGY_BUSINESS_READING -> {
        if (!view) throw invalid();
        yield OntologyCatalogPublisher.CATALOG_FILE;
      }
      case ONTOLOGY_COVERAGE -> OntologyCatalogPublisher.COVERAGE_FILE;
      case ONTOLOGY_ADMISSION -> OntologyCatalogPublisher.ADMISSION_FILE;
      default -> throw invalid();
    };
    VerifiedCanonicalPayload selected = refinedPayloads(publication.payloads()).get(file);
    if (selected == null
        || modules.resolveArtifactPolicy(new org.sourceanalysis.app.artifact.ArtifactPolicyKey(
                selected.descriptor().artifactType(), selected.descriptor().schemaVersion()))
            .publicContentExposure()
            != org.sourceanalysis.app.artifact.PublicContentExposure.PATH_FREE_COMPLETE_UTF8) {
      throw invalid();
    }
    String body;
    if (html || markdown || reading) {
      ObjectNode publicCatalog = withoutEnvelope(object(selected.canonicalUtf8()));
      OntologyCatalogRenderer renderer = new OntologyCatalogRenderer();
      if (reading) {
        ObjectNode envelope = JsonNodeFactory.instance.objectNode();
        envelope.put("schemaVersion", "ontology-business-reading-v1");
        ObjectNode origin = envelope.putObject("sourceCatalog");
        origin.put("artifactId", selected.descriptor().artifactId().value());
        origin.put("sha256", selected.descriptor().sha256().value());
        origin.put("recipeVersion", publicCatalog.path("recipeVersion").asText());
        origin.set("handoffCheckpoint", publicCatalog.path("handoffCheckpoint"));
        String prefix = envelope.toString();
        body = prefix.substring(0, prefix.length() - 1) + ",\"dataset\":"
            + org.sourceanalysis.app.analysis.knowledge.OntologyBusinessReadingProjection.project(publicCatalog) + "}";
      } else {
        body = html ? renderer.htmlBusinessView(publicCatalog, verifiedView)
            : renderer.markdownBusinessView(publicCatalog);
      }
    } else {
      if (selected.canonicalUtf8().size() > maxBytes) throw invalid();
      body = new String(selected.canonicalUtf8().copyToByteArray(), StandardCharsets.UTF_8);
    }
    if (body.getBytes(StandardCharsets.UTF_8).length > maxBytes) throw invalid();
    return new ArtifactView(
        runId,
        key,
        reference(selected),
        html ? "ontology-view-html-v1" : markdown ? "ontology-view-markdown-v1"
            : reading ? "ontology-business-reading-v1" : selected.descriptor().schemaVersion(),
        html ? "text/html" : markdown ? "text/markdown"
            : reading ? "application/json" : selected.descriptor().mediaType().wireValue(),
        body);
  }

  /** An authenticated selection; its contents are copied and cannot be supplied by callers. */
  public static final class VerifiedLiveScope {
    private final ObjectNode selection;
    private final ArrayNode replacementWitnesses;
    private VerifiedLiveScope(ObjectNode selection, ArrayNode replacementWitnesses) {
      this.selection = selection.deepCopy();
      this.replacementWitnesses = replacementWitnesses.deepCopy();
    }
    public ObjectNode selection() { return selection.deepCopy(); }
    public ArrayNode replacementWitnesses() { return replacementWitnesses.deepCopy(); }
  }

  /**
   * Reopens both publications before selecting current values and sealed historical origins.
   * The caller must also authenticate the base run's frozen handoff lineage.
   */
  public static VerifiedLiveScope openLiveSecondLayerScope(
      OntologyArtifactReader baseReader, OntologyArtifactReader handoffReader,
      AnalysisRunId baseRun, AnalysisRunOutput baseOutput, ModulePublicationReference handoffCheckpoint,
      String expectedBaseSha256, ArrayNode recordRefs, ArrayNode correctionRefs) {
    return openLiveSecondLayerScope(baseReader, handoffReader, baseRun, baseOutput, handoffCheckpoint,
        expectedBaseSha256, recordRefs, correctionRefs, null);
  }

  public static VerifiedLiveScope openLiveSecondLayerScope(
      OntologyArtifactReader baseReader, OntologyArtifactReader handoffReader,
      AnalysisRunId baseRun, AnalysisRunOutput baseOutput, ModulePublicationReference handoffCheckpoint,
      String expectedBaseSha256, ArrayNode recordRefs, ArrayNode correctionRefs, ArrayNode scopedGroups) {
    return openLiveSecondLayerScope(baseReader,handoffReader,baseRun,baseOutput,handoffCheckpoint,
        expectedBaseSha256,recordRefs,correctionRefs,scopedGroups,null);
  }

  /** The optional v3 declaration derives old-slot witnesses from the same verified catalog. */
  public static VerifiedLiveScope openLiveSecondLayerScope(
      OntologyArtifactReader baseReader, OntologyArtifactReader handoffReader,
      AnalysisRunId baseRun, AnalysisRunOutput baseOutput, ModulePublicationReference handoffCheckpoint,
      String expectedBaseSha256, ArrayNode recordRefs, ArrayNode correctionRefs, ArrayNode scopedGroups,
      ObjectNode replacementDeclaration) {
    return openLiveSecondLayerScope(baseReader, handoffReader, baseRun, baseOutput,
        handoffCheckpoint, expectedBaseSha256, recordRefs, correctionRefs, scopedGroups,
        replacementDeclaration, baseReader.readVerifiedCatalog(baseRun, baseOutput, 32 * 1048576));
  }

  public static VerifiedLiveScope openLiveSecondLayerScope(
      OntologyArtifactReader baseReader, OntologyArtifactReader handoffReader,
      AnalysisRunId baseRun, AnalysisRunOutput baseOutput, ModulePublicationReference handoffCheckpoint,
      String expectedBaseSha256, ArrayNode recordRefs, ArrayNode correctionRefs, ArrayNode scopedGroups,
      ObjectNode replacementDeclaration, VerifiedCatalogRead parent) {
    if (baseReader == null || handoffReader == null || baseRun == null || baseOutput == null
        || baseOutput.ontologyOutput() == null || handoffCheckpoint == null) throw invalid();
    if (replacementDeclaration != null && (!"ontology-scoped-live-scope-v3".equals(replacementDeclaration.path("schemaVersion").asText())
        || scopedGroups == null || !scopedGroups.equals(replacementDeclaration.path("scopes")))) throw invalid();
    ObjectNode catalog = parent.require(baseReader, baseRun, baseOutput, expectedBaseSha256);
    var handoff = handoffReader.reopenSemanticHandoff(handoffCheckpoint);
    if (!handoff.sourceBasis().equals(baseOutput.selectedSourceBasis())
        || !OntologyPublicationSupport.metadataNode(handoff.sourceBasis()).equals(catalog.path("sourceBasis"))) throw invalid();
    ObjectNode state = handoff.semanticState();
    ObjectNode view = requiredObject(catalog, "derivedView"); ObjectNode closures = null;
    if (scopedGroups != null) {
      closures = JsonNodeFactory.instance.objectNode(); LinkedHashSet<String> all = new LinkedHashSet<>();
      for (JsonNode value : scopedGroups) {
        ObjectNode group = requiredObjectNode(value); String scopeRef = text(group, "scopeRef");
        if (closures.has(scopeRef) || !group.path("recordRefs").isArray()) throw invalid();
        ObjectNode closure = scopedLiveSemanticClosure(view, (ArrayNode) group.path("recordRefs"));
        closures.set(scopeRef, closure); for (JsonNode ref : closure.path("recordRefs")) all.add(ref.asText());
      }
      ArrayNode expanded = JsonNodeFactory.instance.arrayNode(); all.forEach(expanded::add); recordRefs = expanded;
    }
    ObjectNode selection = scopedGroups == null ? selectScopedLiveRecords(view, state, recordRefs)
        : selectScopedReviewRecordsWithCompositionRoles(view, state, recordRefs);
    if (closures != null) selection.set("scopeClosures", closures);
    ObjectNode archive = requiredObject(requiredObject(state, "sealingProvenance"), "archiveInventory");
    java.util.Map<String, ObjectNode> opened = new java.util.HashMap<>();
    ObjectNode origins = requiredObject(selection, "origins");
    Set<String> requested = new LinkedHashSet<>();
    for (JsonNode value : correctionRefs) {
      if (!value.isTextual() || value.asText().isBlank() || !requested.add(value.asText()) || !origins.has(value.asText())) throw invalid();
    }
    for (String ref : requested) {
      ObjectNode origin = requiredObject(origins, ref);
      if (!"HISTORICAL_SOURCE_ELIGIBLE".equals(origin.path("originStatus").asText())) {
        origin.put("rawOriginAuthenticated", false).put("rawOriginFailure", "ORIGINAL_ARCHIVE_AUTHENTICATION_FAILED"); continue;
      }
      try { origins.set(ref, authenticateScopedLegacyOrigin(origin, archive, opened)); }
      catch (IllegalArgumentException | IllegalStateException failure) {
        origin.put("rawOriginAuthenticated", false).put("rawOriginFailure", "ORIGINAL_ARCHIVE_AUTHENTICATION_FAILED");
      }
    }
    ArrayNode replacementWitnesses = replacementDeclaration == null ? JsonNodeFactory.instance.arrayNode()
        : org.sourceanalysis.app.analysis.knowledge.OntologyReviewedComposition.freezeLiveReplacementWitnesses(catalog, replacementDeclaration);
    return new VerifiedLiveScope(selection, replacementWitnesses);
  }

  /** The sealed recipe's rawRecord may already be normalized; only archived bytes are original. */
  private static ObjectNode authenticateScopedLegacyOrigin(ObjectNode origin, ObjectNode archive) {
    return authenticateScopedLegacyOrigin(origin, archive, new java.util.HashMap<>());
  }

  private static ObjectNode authenticateScopedLegacyOrigin(ObjectNode origin, ObjectNode archive,
      java.util.Map<String, ObjectNode> opened) {
    ObjectNode provenance = requiredObject(origin, "provenance");
    java.nio.file.Path responsePath = java.nio.file.Path.of(text(provenance, "responsePath"));
    ObjectNode response = readScopedSignedLegacyObject(responsePath, archive, opened);
    ObjectNode request = readScopedSignedLegacyObject(java.nio.file.Path.of(text(provenance, "requestPath")), archive, opened);
    ObjectNode capture = readScopedSignedLegacyObject(responsePath.resolveSibling("raw.json"), archive, opened);
    if (!text(provenance, "buildTask").equals(request.path("taskId").asText())
        || !text(provenance, "responseFingerprint").equals(hashStatic(response))
        || !"ontology-thin-model-call-raw-v1".equals(capture.path("schemaVersion").asText())
        || !"COMPLETE".equals(capture.path("status").asText())) throw invalid();
    byte[] raw;
    try { raw = java.util.Base64.getDecoder().decode(text(capture, "capturedUtf8Base64")); }
    catch (IllegalArgumentException malformed) { throw invalid(); }
    if (capture.path("actualBytes").asLong(-1) != raw.length
        || capture.path("capturedBytes").asLong(-1) != raw.length
        || !OntologyPublicationSupport.sha256Hex(raw).equals(text(capture, "capturedSha256"))
        || !response.equals(new CanonicalJsonCodec().parseStrictJson(ImmutableBytes.copyOf(raw)))) throw invalid();
    JsonNode original = response.at(text(provenance, "recordPointer"));
    if (!(original instanceof ObjectNode) || !text(provenance, "originalKey").equals(original.path("key").asText())) throw invalid();
    ObjectNode result = origin.deepCopy();
    result.set("originalRawRecord", original.deepCopy());
    result.put("originalKey", text(provenance, "originalKey")).put("rawOriginAuthenticated", true)
        .put("originalRawFormat", "SEALED_LEGACY_THIN_MODEL_RAW")
        .put("originalRecordSha256", hashStatic(original));
    return result;
  }

  private static ObjectNode readScopedSignedLegacyObject(java.nio.file.Path file, ObjectNode archive,
      java.util.Map<String, ObjectNode> opened) {
    if (!file.isAbsolute() || !file.normalize().equals(file)) throw invalid();
    ObjectNode signed = null;
    for (JsonNode value : archive.path("entries")) {
      String relative = value.path("relativePath").asText();
      if (relative.isBlank() || relative.startsWith("/") || relative.contains("\\")
          || java.util.Arrays.stream(relative.split("/", -1)).anyMatch(p -> p.isBlank() || p.equals(".") || p.equals(".."))) throw invalid();
      if (!file.endsWith(relative)) continue;
      boolean root = false;
      for (JsonNode r : archive.path("roots")) if (r.path("rootId").equals(value.path("rootId"))) root = true;
      if (!root || signed != null) throw invalid(); signed = requiredObjectNode(value);
    }
    if (signed == null || !signed.path("bytes").canConvertToInt() || signed.path("bytes").asInt() < 0
        || signed.path("bytes").asInt() > 8 * 1048576) throw invalid();
    ObjectNode cached = opened.get(file.toString()); if (cached != null) return cached;
    try {
      java.nio.file.Path part = file.getRoot();
      for (java.nio.file.Path component : file) {
        part = part.resolve(component); if (java.nio.file.Files.isSymbolicLink(part)) throw invalid();
      }
      if (!java.nio.file.Files.isRegularFile(file, java.nio.file.LinkOption.NOFOLLOW_LINKS)
          || java.nio.file.Files.size(file) != signed.path("bytes").asInt()) throw invalid();
      byte[] bytes;
      try (var stream = java.nio.file.Files.newInputStream(file, java.nio.file.LinkOption.NOFOLLOW_LINKS)) {
        bytes = stream.readNBytes(8 * 1048576 + 1);
      }
      if (bytes.length != signed.path("bytes").asInt()
          || !OntologyPublicationSupport.sha256Hex(bytes).equals(text(signed, "sha256"))) throw invalid();
      ObjectNode value = requiredObjectNode(new CanonicalJsonCodec().parseStrictJson(ImmutableBytes.copyOf(bytes)));
      opened.put(file.toString(), value); return value;
    } catch (java.io.IOException unavailable) { throw invalid(); }
  }

  /** Expands only explicit typed semantic links in an already authenticated catalog. */
  private static ObjectNode scopedLiveSemanticClosure(ObjectNode view, ArrayNode selected) {
    ObjectNode effective = requiredObject(view, "effectiveCatalog");
    LinkedHashSet<String> visited = new LinkedHashSet<>(); ArrayList<String> queue = new ArrayList<>();
    Set<String> roots = new LinkedHashSet<>(); Map<String, ObjectNode> links = new LinkedHashMap<>();
    ObjectNode out = JsonNodeFactory.instance.objectNode(); ArrayNode refs = out.putArray("recordRefs"), reasons = out.putArray("reasons"), gaps = out.putArray("gaps");
    for (JsonNode ref : selected) {
      if (!ref.isTextual() || ref.asText().isBlank() || !visited.add(ref.asText())) throw invalid();
      roots.add(ref.asText()); queue.add(ref.asText());
    }
    for (int i = 0; i < queue.size(); i++) {
      if (queue.size() > 4096) throw invalid();
      String ref = queue.get(i); ScopedClosureRecord found = resolveScopedClosureRecord(effective, ref);
      if (found == null) {
        if (roots.contains(ref)) throw invalid();
        gaps.add(links.get(ref).deepCopy()); continue;
      }
      refs.add(ref); if (links.containsKey(ref)) reasons.add(links.get(ref).deepCopy());
      ObjectNode row = found.value(); String kind = found.category();
      for (String field : List.of("ownerRef", "ownerObjectRef", "effectiveOwnerRef"))
        addScopedClosureRefs(row.path(field), ref, "OWNER", visited, queue, links);
      for (String field : List.of("ownerRefs", "effectiveOwnerRefs", "owners"))
        addScopedClosureRefs(row.path(field), ref, "OWNER", visited, queue, links);
      if ("relations".equals(kind)) for (String field : List.of("from", "to", "fromRef", "toRef"))
        addScopedClosureRefs(row.path(field), ref, "RELATION_ENDPOINT", visited, queue, links);
      addScopedClosureRefs(row.path("inputRefs"), ref, "FORMULA_INPUT", visited, queue, links);
      addScopedClosureRefs(row.path("operands"), ref, "FORMULA_INPUT", visited, queue, links);
      addScopedClosureRefs(row.path("formula").path("operands"), ref, "FORMULA_INPUT", visited, queue, links);
    }
    return out;
  }

  private static void addScopedClosureRefs(JsonNode value, String parent, String reason,
      Set<String> visited, List<String> queue, Map<String, ObjectNode> links) {
    if (value.isMissingNode() || value.isNull()) return;
    if (value.isArray()) { for (JsonNode item : value) addScopedClosureRefs(item, parent, reason, visited, queue, links); return; }
    if (!value.isTextual() || value.asText().isBlank()) throw invalid();
    if (visited.add(value.asText())) {
      queue.add(value.asText());
      links.put(value.asText(), JsonNodeFactory.instance.objectNode().put("recordRef", value.asText()).put("viaRef", parent).put("reason", reason));
    }
  }

  private record ScopedClosureRecord(ObjectNode value, String category) {}

  /** Resolve only a visited reference using the same generic/typed alias rules as selection. */
  private static ScopedClosureRecord resolveScopedClosureRecord(ObjectNode effective, String ref) {
    String category = null; ObjectNode generic = null, typed = null;
    for (String candidate : List.of("records", "objects", "detailLines", "relations", "actions", "rules", "measures", "metrics", "dimensions", "effects", "processes")) {
      JsonNode rows = effective.path(candidate); if (!rows.isArray()) continue; ObjectNode match = null;
      for (JsonNode value : rows) {
        if (!(value instanceof ObjectNode row)) continue;
        if (!ref.equals(row.path("id").asText()) && !ref.equals(row.path("key").asText())) continue;
        if (match != null) throw invalid(); match = row;
      }
      if (match == null) continue;
      if ("records".equals(candidate)) generic = match;
      else { if (typed != null) throw invalid(); typed = match; category = candidate; }
    }
    if (generic == null && typed == null) return null;
    if (generic != null) {
      String kind = text(generic, "kind");
      if (!Set.of("objects", "properties", "detailLines", "relations", "actions", "rules", "measures", "metrics", "dimensions", "effects", "processes").contains(kind)) throw invalid();
      if (typed != null && (!kind.equals(category) || !new CanonicalJsonCodec().encodeCanonical(generic).equals(new CanonicalJsonCodec().encodeCanonical(typed)))) throw invalid();
      if (typed == null) category = kind;
    }
    return new ScopedClosureRecord(typed == null ? generic : typed, category);
  }

  /** Carries roles only when the authenticated accepted relation explicitly identifies both endpoints. */
  private static ObjectNode selectScopedReviewRecordsWithCompositionRoles(ObjectNode view, ObjectNode state, ArrayNode recordRefs) {
    ObjectNode selection = selectScopedLiveRecords(view, state, recordRefs);
    Map<String, ObjectNode> accepted = new LinkedHashMap<>();
    for (JsonNode value : selection.path("acceptedRecords")) {
      ObjectNode row = requiredObjectNode(value); accepted.put(text(row, "itemRef"), row);
    }
    JsonNode originals = view.path("scopedRelations").path("adoptedItems");
    if (originals.isArray()) for (JsonNode value : originals) {
      if (!(value instanceof ObjectNode item) || !"ADOPTED".equals(item.path("disposition").asText())) continue;
      ObjectNode row = accepted.get(item.path("itemRef").asText()); if (row == null) continue;
      JsonNode part = item.path("partRef"), whole = item.path("wholeRef");
      if (part.isMissingNode() && whole.isMissingNode()) continue;
      if (!part.isTextual() || part.asText().isBlank() || !whole.isTextual() || whole.asText().isBlank()
          || part.equals(whole) || !Set.of(text(row, "fromRef"), text(row, "toRef")).equals(Set.of(part.asText(), whole.asText()))) throw invalid();
      row.set("partRef", part.deepCopy()); row.set("wholeRef", whole.deepCopy());
    }
    return selection;
  }

  /** Operates only on already reopened state; declarations never supply record values. */
  private static ObjectNode selectScopedLiveRecords(ObjectNode view, ObjectNode state, ArrayNode recordRefs) {
    JsonNode seed = state.path("reviewedKnowledge").path("semanticSeed");
    String profile = seed.path("profile").asText();
    if (!Set.of("BASELINE", "FINITE", "RETAINED", "HISTORICAL").contains(profile)
        || !seed.path("inputs").isObject()
        || ("HISTORICAL".equals(profile) && !seed.path("inputs").path("records").isArray())) throw invalid();
    ObjectNode effective = requiredObject(view, "effectiveCatalog");
    ObjectNode result = JsonNodeFactory.instance.objectNode();
    ArrayNode records = result.putArray("records"); ObjectNode preimages = result.putObject("recordPreimages");
    ObjectNode origins = result.putObject("origins"); Set<String> seen = new LinkedHashSet<>();
    for (JsonNode selected : recordRefs) {
      if (!selected.isTextual() || selected.asText().isBlank() || !seen.add(selected.asText())) throw invalid();
      String ref = selected.asText(), category = null; ObjectNode generic = null, typed = null;
      for (String candidate : List.of("records", "objects", "detailLines", "relations", "actions", "rules", "measures", "metrics", "dimensions", "effects", "processes")) {
        JsonNode rows = effective.path(candidate); if (!rows.isArray()) continue;
        ObjectNode match = null;
        for (JsonNode row : rows) {
          if (!(row instanceof ObjectNode record)) throw invalid();
          if (ref.equals(record.path("id").asText()) || ref.equals(record.path("key").asText())) {
            if (match != null) throw invalid(); match = record;
          }
        }
        if (match == null) continue;
        if ("records".equals(candidate)) generic = match;
        else {
          if (typed != null) throw invalid();
          typed = match; category = candidate;
        }
      }
      if (generic == null && typed == null) throw invalid();
      if (generic != null) {
        String kind = text(generic, "kind");
        if (!Set.of("objects", "properties", "detailLines", "relations", "actions", "rules", "measures", "metrics", "dimensions", "effects", "processes").contains(kind)) throw invalid();
        if (typed != null && (!kind.equals(category)
            || !new CanonicalJsonCodec().encodeCanonical(generic).equals(new CanonicalJsonCodec().encodeCanonical(typed)))) throw invalid();
        if (typed == null) category = kind;
      }
      ObjectNode current = typed == null ? generic : typed;
      ObjectNode row = records.addObject().put("recordRef", ref).put("category", category);
      row.set("value", current.deepCopy()); preimages.put(ref, hashStatic(current));
      ObjectNode origin = null;
      for (JsonNode candidate : seed.path("inputs").path("records")) {
        JsonNode saved = candidate.path("record");
        if (!ref.equals(saved.path("id").asText())) continue;
        if (!candidate.path("sourceEligible").asBoolean(false)) continue;
        if (origin != null
            || !ref.equals(saved.path("rawRecord").path("key").asText())
            || !ref.equals(saved.path("facet").path("recordRef").asText())
            || !saved.path("kind").equals(saved.path("facet").path("kind"))
            || !"VERIFIED".equals(saved.path("facet").path("status").asText())
            || (current.has("kind") && !current.path("kind").equals(saved.path("kind")))
            || !saved.path("witnesses").isArray() || saved.path("witnesses").isEmpty()) throw invalid();
        ObjectNode provenance = requiredObject(requiredObjectNode(saved), "provenance");
        text(provenance, "buildTask"); text(provenance, "recordPointer");
        if (!text(provenance, "responseFingerprint").matches("[0-9a-f]{64}")) throw invalid();
        origin = requiredObjectNode(saved).deepCopy(); origin.put("originStatus", "HISTORICAL_SOURCE_ELIGIBLE");
      }
      if (origin == null) origin = JsonNodeFactory.instance.objectNode().put("originStatus", "CURRENT_ONLY");
      origins.set(ref, origin);
    }
    if (seen.isEmpty()) throw invalid();
    ArrayNode accepted = result.putArray("acceptedRecords"); Set<String> acceptedRefs = new LinkedHashSet<>();
    Map<String, ObjectNode> acceptedRelations = new LinkedHashMap<>();
    JsonNode layer = view.path("scopedRelations"), relationRows = layer.path("adoptedItems");
    if (relationRows.isArray()) for (JsonNode value : relationRows) {
      if (!(value instanceof ObjectNode item) || !"ADOPTED".equals(item.path("disposition").asText())) continue;
      if (!seen.contains(item.path("fromRef").asText()) && !seen.contains(item.path("toRef").asText())) continue;
      String ref = text(item, "itemRef");
      if (!acceptedRefs.add(ref) || acceptedRelations.putIfAbsent(ref, item) != null) throw invalid();
      ObjectNode row = accepted.addObject().put("itemRef", ref);
      for (String field : List.of("kind", "fromRef", "toRef", "ownerRelationRef", "facet", "scopeRef"))
        if (item.has(field)) row.set(field, item.get(field).deepCopy());
      if (item.has("originalClaim")) row.set("claim", item.get("originalClaim").deepCopy());
    }
    JsonNode facetRows = layer.path("facets");
    if (facetRows.isArray()) for (JsonNode value : facetRows) {
      if (!(value instanceof ObjectNode item) || !"ADOPTED".equals(item.path("disposition").asText())) continue;
      String owner = item.path("ownerRelationRef").asText("");
      ObjectNode relation = owner.isBlank() ? null : acceptedRelations.get(owner);
      if (!owner.isBlank() && relation == null) continue;
      if (owner.isBlank() && !seen.contains(item.path("fromRef").asText()) && !seen.contains(item.path("toRef").asText())) continue;
      String ref = text(item, "itemRef"); if (!acceptedRefs.add(ref)) throw invalid();
      ObjectNode row = accepted.addObject().put("itemRef", ref);
      for (String field : List.of("kind", "ownerRelationRef", "facet", "scopeRef"))
        if (item.has(field)) row.set(field, item.get(field).deepCopy());
      if (relation != null) {
        row.put("fromRef", text(relation, "fromRef")); row.put("toRef", text(relation, "toRef"));
      } else {
        for (String field : List.of("fromRef", "toRef")) if (item.has(field)) row.set(field, item.get(field).deepCopy());
      }
      if (item.has("originalClaim")) row.set("claim", item.get("originalClaim").deepCopy());
    }
    return result;
  }

  private ArtifactView readNativeContinuation(AnalysisRunId runId, ModulePublicationReference checkpoint,
      BusinessOutputArtifactKey key, int maxBytes, ReopenedModulePublication publication,
      AnalysisRunOutput output, CatalogCapture capture) {
    if (nativeContinuationVerifier == null || nativeContinuationInput == null || !checkpoint.equals(publication.reference())
        || !OntologyNativeReadingHandoff.ISSUE_GUIDED_PRODUCER.equals(publication.receipt().moduleVersion())
        || publication.receipt().status() != org.sourceanalysis.app.artifact.ModuleCompletionStatus.SUCCEEDED_WITH_GAPS
        || !publication.receipt().gapRefs().equals(List.of("ONTOLOGY_REFINEMENT_FORMAL_ADMISSION_WITHHELD"))) throw invalid();
    if (Set.of(BusinessOutputArtifactKey.ONTOLOGY_VIEW_HTML, BusinessOutputArtifactKey.ONTOLOGY_CANDIDATE_VIEW_HTML,
        BusinessOutputArtifactKey.ONTOLOGY_VIEW_MARKDOWN, BusinessOutputArtifactKey.ONTOLOGY_BUSINESS_READING).contains(key))
      throw new IllegalArgumentException("PARTIAL_VALUE_NOT_SUPPORTED");
    var verified = nativeContinuationVerifier.get();
    if (verified == null || !verified.upstream(nativeContinuationInput).equals(publication.receipt().upstreamArtifacts())) throw invalid();
    Map<String, JsonNode> expected = org.sourceanalysis.app.analysis.knowledge.OntologyReviewedComposition
        .documentsNativeContinuation(runId, verified, nativeContinuationInput);
    JsonNode catalog = expected.get(OntologyCatalogPublisher.CATALOG_FILE);
    if (catalog == null || !org.sourceanalysis.app.analysis.knowledge.OntologyReviewedComposition.isNativeContinuationPublication(
        catalog.path("recipeVersion").asText(), catalog.at("/derivedView/schemaVersion").asText())) throw invalid();
    return readNativeReviewDocuments(runId, checkpoint, key, maxBytes, publication, output, capture, expected,
        catalog, () -> verified.outputFor(checkpoint));
  }

  private ArtifactView readCumulativeNative(AnalysisRunId runId, ModulePublicationReference checkpoint,
      BusinessOutputArtifactKey key, int maxBytes, ReopenedModulePublication publication,
      AnalysisRunOutput output, CatalogCapture capture) {
    if (cumulativeNativeVerifier == null || cumulativeNativeInput == null || !checkpoint.equals(publication.reference())
        || !OntologyNativeReadingHandoff.ISSUE_GUIDED_PRODUCER.equals(publication.receipt().moduleVersion())
        || publication.receipt().status() != org.sourceanalysis.app.artifact.ModuleCompletionStatus.SUCCEEDED_WITH_GAPS
        || !publication.receipt().gapRefs().equals(List.of("ONTOLOGY_REFINEMENT_FORMAL_ADMISSION_WITHHELD"))) throw invalid();
    if (Set.of(BusinessOutputArtifactKey.ONTOLOGY_VIEW_HTML, BusinessOutputArtifactKey.ONTOLOGY_CANDIDATE_VIEW_HTML,
        BusinessOutputArtifactKey.ONTOLOGY_VIEW_MARKDOWN, BusinessOutputArtifactKey.ONTOLOGY_BUSINESS_READING).contains(key))
      throw new IllegalArgumentException("PARTIAL_VALUE_NOT_SUPPORTED");
    var verified = cumulativeNativeVerifier.get();
    if (verified == null || !OntologyNativeReadingHandoff.ISSUE_GUIDED_PRODUCER.equals(verified.producerVersion())
        || !verified.upstream(cumulativeNativeInput).equals(publication.receipt().upstreamArtifacts())) throw invalid();
    Map<String, JsonNode> expected = org.sourceanalysis.app.analysis.knowledge.OntologyReviewedComposition
        .documentsCumulativeNative(runId, verified, cumulativeNativeInput);
    JsonNode catalog = expected.get(OntologyCatalogPublisher.CATALOG_FILE);
    if (catalog == null
        || !org.sourceanalysis.app.analysis.knowledge.OntologyReviewedComposition.CUMULATIVE_NATIVE_RECIPE.equals(catalog.path("recipeVersion").asText())
        || !org.sourceanalysis.app.analysis.knowledge.OntologyReviewedComposition.CUMULATIVE_NATIVE_VIEW.equals(catalog.at("/derivedView/schemaVersion").asText())) throw invalid();
    return readNativeReviewDocuments(runId, checkpoint, key, maxBytes, publication, output, capture, expected,
        catalog, () -> verified.outputFor(checkpoint));
  }

  private ArtifactView readNativeReviewDocuments(AnalysisRunId runId, ModulePublicationReference checkpoint,
      BusinessOutputArtifactKey key, int maxBytes, ReopenedModulePublication publication,
      AnalysisRunOutput output, CatalogCapture capture, Map<String, JsonNode> expected, JsonNode catalog,
      java.util.function.Supplier<OntologyRunOutput> expectedOutput) {
    Map<String, VerifiedCanonicalPayload> payloads = refinedPayloads(publication.payloads());
    if (!payloads.keySet().equals(expected.keySet())
        || !expected.keySet().equals(Set.of(OntologyCatalogPublisher.CATALOG_FILE, OntologyCatalogPublisher.COVERAGE_FILE,
            OntologyCatalogPublisher.ADMISSION_FILE, OntologyCatalogPublisher.REFINEMENT_FILE, OntologyCatalogPublisher.SOURCE_MAP_FILE))) throw invalid();
    for (String file : expected.keySet()) {
      JsonNode value = expected.get(file); boolean rows = file.endsWith(".jsonl");
      String type = switch (file) {
        case OntologyCatalogPublisher.CATALOG_FILE -> OntologyCatalogPublisher.CATALOG_TYPE;
        case OntologyCatalogPublisher.COVERAGE_FILE -> OntologyCatalogPublisher.COVERAGE_TYPE;
        case OntologyCatalogPublisher.ADMISSION_FILE -> OntologyCatalogPublisher.ADMISSION_TYPE;
        case OntologyCatalogPublisher.REFINEMENT_FILE -> OntologyCatalogPublisher.REFINEMENT_TYPE;
        case OntologyCatalogPublisher.SOURCE_MAP_FILE -> OntologyCatalogPublisher.SOURCE_MAP_TYPE;
        default -> throw invalid();
      };
      String schema = (rows ? value.get(0) : value).path("schemaVersion").asText();
      var policy = modules.resolveArtifactPolicy(new org.sourceanalysis.app.artifact.ArtifactPolicyKey(type, schema));
      if (policy.publicContentExposure() != (rows ? org.sourceanalysis.app.artifact.PublicContentExposure.METADATA_ONLY
          : org.sourceanalysis.app.artifact.PublicContentExposure.PATH_FREE_COMPLETE_UTF8)) throw invalid();
      VerifiedCanonicalPayload saved = require(payloads, file, type, schema,
          rows ? CanonicalMediaType.APPLICATION_X_NDJSON : CanonicalMediaType.APPLICATION_JSON);
      JsonNode actual;
      if (rows) {
        ArrayNode array = JsonNodeFactory.instance.arrayNode();
        OntologyPublicationSupport.parseCanonicalJsonl(saved.canonicalUtf8()).forEach(array::add); actual = array;
      } else {
        ObjectNode envelope = object(saved.canonicalUtf8()); requireEnvelope(envelope, saved, schema, type); actual = withoutEnvelope(envelope);
      }
      if (!sameCanonical(actual, value)) throw invalid();
    }
    if (output != null && !expectedOutput.get().equals(output.ontologyOutput())) throw invalid();
    String file = switch (key) {
      case ONTOLOGY_CATALOG -> OntologyCatalogPublisher.CATALOG_FILE;
      case ONTOLOGY_COVERAGE -> OntologyCatalogPublisher.COVERAGE_FILE;
      case ONTOLOGY_ADMISSION -> OntologyCatalogPublisher.ADMISSION_FILE;
      case ONTOLOGY_SOURCE_MAP -> OntologyCatalogPublisher.SOURCE_MAP_FILE;
      default -> throw invalid();
    };
    VerifiedCanonicalPayload selected = payloads.get(file);
    if (selected.canonicalUtf8().size() > maxBytes) throw invalid();
    if (capture != null && key == BusinessOutputArtifactKey.ONTOLOGY_CATALOG)
      capture.accept(selected, (ObjectNode) catalog, maxBytes);
    return new ArtifactView(runId, key, reference(selected), selected.descriptor().schemaVersion(),
        selected.descriptor().mediaType().wireValue(), new String(selected.canonicalUtf8().copyToByteArray(), StandardCharsets.UTF_8));
  }

  private ArtifactView readSavedReferenceCore(AnalysisRunId runId, ModulePublicationReference checkpoint,
      BusinessOutputArtifactKey key, int maxBytes, ReopenedModulePublication publication, AnalysisRunOutput output) {
    if (savedReferenceCoreVerifier == null || savedReferenceCoreInput == null || !checkpoint.equals(publication.reference())
        || !OntologyNativeReadingHandoff.ISSUE_GUIDED_PRODUCER.equals(publication.receipt().moduleVersion())
        || publication.receipt().status() != org.sourceanalysis.app.artifact.ModuleCompletionStatus.SUCCEEDED_WITH_GAPS
        || !publication.receipt().gapRefs().equals(List.of("ONTOLOGY_REFINEMENT_FORMAL_ADMISSION_WITHHELD"))) throw invalid();
    if (Set.of(BusinessOutputArtifactKey.ONTOLOGY_VIEW_HTML, BusinessOutputArtifactKey.ONTOLOGY_CANDIDATE_VIEW_HTML,
        BusinessOutputArtifactKey.ONTOLOGY_VIEW_MARKDOWN, BusinessOutputArtifactKey.ONTOLOGY_BUSINESS_READING).contains(key))
      throw new IllegalArgumentException("PARTIAL_VALUE_NOT_SUPPORTED");
    var verified = savedReferenceCoreVerifier.get();
    if (verified == null || !verified.upstream(savedReferenceCoreInput).equals(publication.receipt().upstreamArtifacts())) throw invalid();
    Map<String, JsonNode> expected = org.sourceanalysis.app.analysis.knowledge.OntologyReviewedComposition
        .documentsSavedReferenceCore(runId, verified, savedReferenceCoreInput);
    Map<String, VerifiedCanonicalPayload> payloads = refinedPayloads(publication.payloads());
    if (!payloads.keySet().equals(expected.keySet())) throw invalid();
    for (String file : expected.keySet()) {
      JsonNode value = expected.get(file); boolean rows = file.endsWith(".jsonl");
      String type = switch (file) {
        case OntologyCatalogPublisher.CATALOG_FILE -> OntologyCatalogPublisher.CATALOG_TYPE;
        case OntologyCatalogPublisher.COVERAGE_FILE -> OntologyCatalogPublisher.COVERAGE_TYPE;
        case OntologyCatalogPublisher.ADMISSION_FILE -> OntologyCatalogPublisher.ADMISSION_TYPE;
        case OntologyCatalogPublisher.REFINEMENT_FILE -> OntologyCatalogPublisher.REFINEMENT_TYPE;
        case OntologyCatalogPublisher.SOURCE_MAP_FILE -> OntologyCatalogPublisher.SOURCE_MAP_TYPE;
        default -> throw invalid();
      };
      String schema = (rows ? value.get(0) : value).path("schemaVersion").asText();
      var policy = modules.resolveArtifactPolicy(new org.sourceanalysis.app.artifact.ArtifactPolicyKey(type, schema));
      if (policy.publicContentExposure() != (rows ? org.sourceanalysis.app.artifact.PublicContentExposure.METADATA_ONLY
          : org.sourceanalysis.app.artifact.PublicContentExposure.PATH_FREE_COMPLETE_UTF8)) throw invalid();
      VerifiedCanonicalPayload saved = require(payloads, file, type, schema,
          rows ? CanonicalMediaType.APPLICATION_X_NDJSON : CanonicalMediaType.APPLICATION_JSON);
      JsonNode actual;
      if (rows) { ArrayNode array = JsonNodeFactory.instance.arrayNode();
        OntologyPublicationSupport.parseCanonicalJsonl(saved.canonicalUtf8()).forEach(array::add); actual = array;
      } else { ObjectNode envelope = object(saved.canonicalUtf8()); requireEnvelope(envelope, saved, schema, type); actual = withoutEnvelope(envelope); }
      if (!sameCanonical(actual, value)) throw invalid();
    }
    if (output != null && !verified.outputFor(checkpoint).equals(output.ontologyOutput())) throw invalid();
    String file = switch (key) {
      case ONTOLOGY_CATALOG -> OntologyCatalogPublisher.CATALOG_FILE;
      case ONTOLOGY_COVERAGE -> OntologyCatalogPublisher.COVERAGE_FILE;
      case ONTOLOGY_ADMISSION -> OntologyCatalogPublisher.ADMISSION_FILE;
      case ONTOLOGY_SOURCE_MAP -> OntologyCatalogPublisher.SOURCE_MAP_FILE;
      default -> throw invalid();
    };
    VerifiedCanonicalPayload selected = payloads.get(file);
    String body = new String(selected.canonicalUtf8().copyToByteArray(), StandardCharsets.UTF_8);
    if (selected.canonicalUtf8().size() > maxBytes) throw invalid();
    return new ArtifactView(runId, key, reference(selected), selected.descriptor().schemaVersion(),
        selected.descriptor().mediaType().wireValue(), body);
  }

  private ArtifactView readNativeFirstReadingReviews(AnalysisRunId runId,
      ModulePublicationReference checkpoint, BusinessOutputArtifactKey key, int maxBytes,
      ReopenedModulePublication publication, AnalysisRunOutput output) {
    if (nativeReviewVerifier == null || nativeReviewInput == null
        || !checkpoint.equals(publication.reference())
        || !Set.of(OntologyNativeReadingHandoff.PRODUCER, OntologyNativeReadingHandoff.ISSUE_GUIDED_PRODUCER).contains(publication.receipt().moduleVersion())
        || publication.receipt().status() != org.sourceanalysis.app.artifact.ModuleCompletionStatus.SUCCEEDED_WITH_GAPS
        || !publication.receipt().gapRefs().equals(List.of("ONTOLOGY_REFINEMENT_FORMAL_ADMISSION_WITHHELD"))) throw invalid();
    var verified = nativeReviewVerifier.get();
    if (verified == null || !verified.producerVersion().equals(publication.receipt().moduleVersion())
        || !verified.upstream(nativeReviewInput).equals(publication.receipt().upstreamArtifacts())) throw invalid();
    if (key == BusinessOutputArtifactKey.ONTOLOGY_CANDIDATE_VIEW_HTML && !verified.issueGuided()) throw invalid();
    Map<String, JsonNode> expected = org.sourceanalysis.app.analysis.knowledge.OntologyReviewedComposition
        .documentsNativeFirstReadingReviews(runId, verified, nativeReviewInput);
    Map<String, VerifiedCanonicalPayload> payloads = refinedPayloads(publication.payloads());
    if (!payloads.keySet().equals(expected.keySet())) throw invalid();
    for (String file : expected.keySet()) {
      JsonNode value = expected.get(file); boolean rows = file.endsWith(".jsonl");
      JsonNode header = rows ? value.get(0) : value;
      String type = switch (file) {
        case OntologyCatalogPublisher.CATALOG_FILE -> OntologyCatalogPublisher.CATALOG_TYPE;
        case OntologyCatalogPublisher.COVERAGE_FILE -> OntologyCatalogPublisher.COVERAGE_TYPE;
        case OntologyCatalogPublisher.ADMISSION_FILE -> OntologyCatalogPublisher.ADMISSION_TYPE;
        case OntologyCatalogPublisher.REFINEMENT_FILE -> OntologyCatalogPublisher.REFINEMENT_TYPE;
        case OntologyCatalogPublisher.SOURCE_MAP_FILE -> OntologyCatalogPublisher.SOURCE_MAP_TYPE;
        default -> throw invalid();
      };
      String schema = header.path("schemaVersion").asText();
      var policy = modules.resolveArtifactPolicy(new org.sourceanalysis.app.artifact.ArtifactPolicyKey(type, schema));
      if (policy.publicContentExposure() != (rows ? org.sourceanalysis.app.artifact.PublicContentExposure.METADATA_ONLY
          : org.sourceanalysis.app.artifact.PublicContentExposure.PATH_FREE_COMPLETE_UTF8)) throw invalid();
      VerifiedCanonicalPayload saved = require(payloads, file, type, schema,
          rows ? CanonicalMediaType.APPLICATION_X_NDJSON : CanonicalMediaType.APPLICATION_JSON);
      JsonNode actual;
      if (rows) {
        ArrayNode array = JsonNodeFactory.instance.arrayNode();
        OntologyPublicationSupport.parseCanonicalJsonl(saved.canonicalUtf8()).forEach(array::add); actual = array;
      } else {
        ObjectNode envelope = object(saved.canonicalUtf8()); requireEnvelope(envelope, saved, schema, type);
        actual = withoutEnvelope(envelope);
      }
      if (!sameCanonical(actual, value)) throw invalid();
    }
    if (output != null && !verified.outputFor(checkpoint).equals(output.ontologyOutput())) throw invalid();
    String file = switch (key) {
      case ONTOLOGY_CATALOG, ONTOLOGY_VIEW_HTML, ONTOLOGY_CANDIDATE_VIEW_HTML, ONTOLOGY_VIEW_MARKDOWN -> OntologyCatalogPublisher.CATALOG_FILE;
      case ONTOLOGY_COVERAGE -> OntologyCatalogPublisher.COVERAGE_FILE;
      case ONTOLOGY_ADMISSION -> OntologyCatalogPublisher.ADMISSION_FILE;
      case ONTOLOGY_SOURCE_MAP -> OntologyCatalogPublisher.SOURCE_MAP_FILE;
      default -> throw invalid();
    };
    VerifiedCanonicalPayload selected = payloads.get(file);
    boolean html = key == BusinessOutputArtifactKey.ONTOLOGY_VIEW_HTML || key == BusinessOutputArtifactKey.ONTOLOGY_CANDIDATE_VIEW_HTML;
    boolean markdown = key == BusinessOutputArtifactKey.ONTOLOGY_VIEW_MARKDOWN;
    String body;
    if (html || markdown) {
      ObjectNode catalog = (ObjectNode) expected.get(OntologyCatalogPublisher.CATALOG_FILE);
      body = nativeReviewPresentation(catalog, key, verified.issueGuided());
    } else body = new String(selected.canonicalUtf8().copyToByteArray(), StandardCharsets.UTF_8);
    if (body.getBytes(StandardCharsets.UTF_8).length > maxBytes) throw invalid();
    return new ArtifactView(runId, key, reference(selected), html ? "ontology-native-view-html"
        : markdown ? "ontology-native-view-markdown" : selected.descriptor().schemaVersion(),
        html ? "text/html" : markdown ? "text/markdown" : selected.descriptor().mediaType().wireValue(), body);
  }

  /** Presentation follows the authenticated exact contract; ordinary records have no membership projection. */
  private static String nativeReviewPresentation(ObjectNode catalog, BusinessOutputArtifactKey key, boolean issueGuided) {
    boolean html = key == BusinessOutputArtifactKey.ONTOLOGY_VIEW_HTML || key == BusinessOutputArtifactKey.ONTOLOGY_CANDIDATE_VIEW_HTML;
    if (!html && key != BusinessOutputArtifactKey.ONTOLOGY_VIEW_MARKDOWN) throw invalid();
    if (org.sourceanalysis.app.analysis.knowledge.OntologyReviewedCompositionPresentation.usesReadingDrivenView(catalog))
      return html ? org.sourceanalysis.app.analysis.knowledge.OntologyReviewedCompositionPresentation.readingDrivenHtml(catalog)
          : org.sourceanalysis.app.analysis.knowledge.OntologyReviewedCompositionPresentation.readingDrivenMarkdown(catalog);
    if (issueGuided) {
      catalog = catalog.deepCopy(); catalog.set("derivedView", org.sourceanalysis.app.analysis.knowledge.OntologyReviewedComposition
          .issueGuidedViewForMembership((ObjectNode) catalog.path("derivedView"), key == BusinessOutputArtifactKey.ONTOLOGY_CANDIDATE_VIEW_HTML));
    }
    return html ? nativeReviewHtml(catalog) : new OntologyCatalogRenderer().markdownBusinessView(catalog);
  }

  /** Display-only adaptation after native publication authentication; never changes accepted values. */
  private static String nativeReviewHtml(ObjectNode catalog) {
    ObjectNode source = (ObjectNode) catalog.path("derivedView");
    ObjectNode view = JsonNodeFactory.instance.objectNode().setAll(source);
    if (!view.has("sourceBasis") && catalog.has("sourceBasis"))
      view.set("sourceBasis", catalog.get("sourceBasis"));
    ObjectNode effective = JsonNodeFactory.instance.objectNode()
        .setAll((ObjectNode) source.path("effectiveCatalog"));
    view.set("effectiveCatalog", effective);
    ObjectNode presentation = JsonNodeFactory.instance.objectNode();
    if (source.path("presentationData") instanceof ObjectNode existing) presentation.setAll(existing);
    ObjectNode normalized = presentation.putObject("normalizedRecords");
    for (String category : List.of("objects", "relations", "properties", "actions", "rules",
        "measures", "metrics", "dimensions", "processes", "effects")) normalized.putArray(category);
    ArrayNode records = JsonNodeFactory.instance.arrayNode();
    for (JsonNode original : source.path("effectiveCatalog").path("records")) {
      JsonNode display = original;
      if (original instanceof ObjectNode object
          && object.path("name").asText().isBlank()
          && object.path("businessQuestion").isTextual()
          && !object.path("businessQuestion").asText().isBlank()) {
        ObjectNode labelled = JsonNodeFactory.instance.objectNode().setAll(object);
        labelled.set("name", object.get("businessQuestion"));
        display = labelled;
      }
      records.add(display);
      JsonNode category = normalized.get(original.path("kind").asText());
      if (category instanceof ArrayNode rows) rows.add(display);
    }
    effective.set("records", records);
    view.set("presentationData", presentation);
    String html = new OntologyCatalogRenderer().htmlFreshCandidateView(view);
    String purpose = source.path("viewPurpose").asText();
    if (!purpose.isEmpty()) {
      boolean candidate;
      if ("CANDIDATE_DIAGNOSTIC".equals(purpose)) candidate = true;
      else if ("EFFECTIVE_BUSINESS".equals(purpose)) candidate = false;
      else throw invalid();
      String title = candidate ? "候选诊断图" : "有效业务本体";
      String explanation = candidate ? "查看尚未解决的候选及必要上下文；上下文不重复计为待审对象。" : "查看已满足当前采用及依赖检查的业务定义；完整语义验收状态以正式目录为准。";
      html = html.replace("<title>业务本体全景</title>", "<title>" + title + "</title>")
          .replace("<h1>业务本体全景</h1>", "<h1>" + title + "</h1>")
          .replace("按业务对象、联系和已有定义阅读当前目录。", explanation);
    }
    return html;
  }

  private ArtifactView readScopedRelationView(AnalysisRunId runId,
      ModulePublicationReference checkpoint, BusinessOutputArtifactKey key, int maxBytes,
      ReopenedModulePublication publication, AnalysisRunOutput output, CatalogCapture capture) {
    if (scopedRelationVerifier == null || scopedRelationInput == null
        || !checkpoint.equals(publication.reference())
        || publication.receipt().status() != org.sourceanalysis.app.artifact.ModuleCompletionStatus.SUCCEEDED_WITH_GAPS
        || !publication.receipt().gapRefs().equals(List.of("ONTOLOGY_REFINEMENT_FORMAL_ADMISSION_WITHHELD"))) throw invalid();
    var verified = scopedRelationVerifier.get();
    if (verified == null || !verified.producerVersion().equals(publication.receipt().moduleVersion())
        || !verified.upstream(scopedRelationInput).equals(publication.receipt().upstreamArtifacts())) throw invalid();
    Map<String, JsonNode> expected = org.sourceanalysis.app.analysis.knowledge.OntologyReviewedComposition
        .documentsScopedRelations(runId, verified, scopedRelationInput);
    ObjectNode capturedCatalog = null;
    Map<String, VerifiedCanonicalPayload> payloads = refinedPayloads(publication.payloads());
    if (!payloads.keySet().equals(expected.keySet())) throw invalid();
    for (String file : expected.keySet()) {
      JsonNode value = expected.get(file); boolean rows = file.endsWith(".jsonl");
      JsonNode header = rows ? value.get(0) : value;
      String type = switch (file) {
        case OntologyCatalogPublisher.CATALOG_FILE -> OntologyCatalogPublisher.CATALOG_TYPE;
        case OntologyCatalogPublisher.COVERAGE_FILE -> OntologyCatalogPublisher.COVERAGE_TYPE;
        case OntologyCatalogPublisher.ADMISSION_FILE -> OntologyCatalogPublisher.ADMISSION_TYPE;
        case OntologyCatalogPublisher.REFINEMENT_FILE -> OntologyCatalogPublisher.REFINEMENT_TYPE;
        case OntologyCatalogPublisher.SOURCE_MAP_FILE -> OntologyCatalogPublisher.SOURCE_MAP_TYPE;
        default -> throw invalid();
      };
      String schema = header.path("schemaVersion").asText();
      var policy = modules.resolveArtifactPolicy(new org.sourceanalysis.app.artifact.ArtifactPolicyKey(type, schema));
      if (policy.publicContentExposure() != (rows ? org.sourceanalysis.app.artifact.PublicContentExposure.METADATA_ONLY
          : org.sourceanalysis.app.artifact.PublicContentExposure.PATH_FREE_COMPLETE_UTF8)) throw invalid();
      VerifiedCanonicalPayload saved = require(payloads, file, type, schema,
          rows ? CanonicalMediaType.APPLICATION_X_NDJSON : CanonicalMediaType.APPLICATION_JSON);
      JsonNode actual;
      if (rows) {
        ArrayNode array = JsonNodeFactory.instance.arrayNode();
        OntologyPublicationSupport.parseCanonicalJsonl(saved.canonicalUtf8()).forEach(array::add); actual = array;
      } else {
        ObjectNode envelope = object(saved.canonicalUtf8()); requireEnvelope(envelope, saved, schema, type);
        if (capture != null && file.equals(OntologyCatalogPublisher.CATALOG_FILE)) capturedCatalog = envelope;
        actual = withoutEnvelope(envelope);
      }
      if (!sameCanonical(actual, value)) throw invalid();
    }
    if (output != null) requireSeparatedOutput(checkpoint, output.ontologyOutput(), verified.originalOutput());
    ObjectNode catalog = (ObjectNode) expected.get(OntologyCatalogPublisher.CATALOG_FILE);
    String file = switch (key) {
      case ONTOLOGY_CATALOG, ONTOLOGY_VIEW_HTML, ONTOLOGY_VIEW_MARKDOWN, ONTOLOGY_BUSINESS_READING -> OntologyCatalogPublisher.CATALOG_FILE;
      case ONTOLOGY_COVERAGE -> OntologyCatalogPublisher.COVERAGE_FILE;
      case ONTOLOGY_ADMISSION -> OntologyCatalogPublisher.ADMISSION_FILE;
      default -> throw invalid();
    };
    VerifiedCanonicalPayload selected = payloads.get(file);
    if (capture != null) {
      if (key != BusinessOutputArtifactKey.ONTOLOGY_CATALOG || capturedCatalog == null) throw invalid();
      capture.accept(selected, capturedCatalog, maxBytes); return null;
    }
    String body;
    if (key == BusinessOutputArtifactKey.ONTOLOGY_VIEW_HTML)
      body = org.sourceanalysis.app.analysis.knowledge.OntologyReviewedCompositionPresentation.scopedHtml(catalog);
    else if (key == BusinessOutputArtifactKey.ONTOLOGY_VIEW_MARKDOWN)
      body = org.sourceanalysis.app.analysis.knowledge.OntologyReviewedCompositionPresentation.scopedMarkdown(catalog);
    else if (key == BusinessOutputArtifactKey.ONTOLOGY_BUSINESS_READING) {
      ObjectNode envelope = JsonNodeFactory.instance.objectNode().put("schemaVersion", verified.usesSemanticCitationLifecyclePublication() ? "ontology-business-reading-with-citation-lifecycle" : verified.usesCitationLifecyclePublicationContract()?"ontology-scoped-relation-reading-v5":verified.liveFullReadings()?"ontology-scoped-relation-reading-v4":verified.liveReadings()?"ontology-scoped-relation-reading-v3":verified.savedRepairs()?"ontology-scoped-relation-reading-v2":"ontology-scoped-relation-reading-v1");
      envelope.putObject("sourceCatalog").put("artifactId", selected.descriptor().artifactId().value())
          .put("sha256", selected.descriptor().sha256().value()).put("recipeVersion", catalog.path("recipeVersion").asText());
      envelope.set("dataset", org.sourceanalysis.app.analysis.knowledge.OntologyReviewedCompositionPresentation.scopedReading(catalog));
      body = envelope.toString();
    } else body = new String(selected.canonicalUtf8().copyToByteArray(), StandardCharsets.UTF_8);
    if (body.getBytes(StandardCharsets.UTF_8).length > maxBytes) throw invalid();
    return new ArtifactView(runId, key, reference(selected), selected.descriptor().schemaVersion(),
        key == BusinessOutputArtifactKey.ONTOLOGY_VIEW_HTML ? "text/html" : key == BusinessOutputArtifactKey.ONTOLOGY_VIEW_MARKDOWN ? "text/markdown" : "application/json", body);
  }

  private ArtifactView readReviewedCompositionView(AnalysisRunId runId,
      ModulePublicationReference checkpoint, BusinessOutputArtifactKey key, int maxBytes,
      ReopenedModulePublication publication, AnalysisRunOutput output, CatalogCapture capture) {
    if (reviewedCompositionVerifier == null || reviewedCompositionInput == null
        || !checkpoint.equals(publication.reference())
        || publication.receipt().status() != org.sourceanalysis.app.artifact.ModuleCompletionStatus.SUCCEEDED_WITH_GAPS
        || !publication.receipt().gapRefs().equals(List.of("ONTOLOGY_REFINEMENT_FORMAL_ADMISSION_WITHHELD"))) throw invalid();
    var verified = reviewedCompositionVerifier.get();
    if (verified == null || !verified.upstream(reviewedCompositionInput).equals(publication.receipt().upstreamArtifacts())) throw invalid();
    Map<String, JsonNode> expected = org.sourceanalysis.app.analysis.knowledge.OntologyReviewedComposition
        .documents(runId, verified, reviewedCompositionInput);
    ObjectNode capturedCatalog = null;
    Map<String, VerifiedCanonicalPayload> payloads = refinedPayloads(publication.payloads());
    if (!payloads.keySet().equals(expected.keySet())) throw invalid();
    for (String file : expected.keySet()) {
      JsonNode value = expected.get(file); boolean rows = file.endsWith(".jsonl");
      JsonNode header = rows ? value.get(0) : value;
      String type = switch (file) {
        case OntologyCatalogPublisher.CATALOG_FILE -> OntologyCatalogPublisher.CATALOG_TYPE;
        case OntologyCatalogPublisher.COVERAGE_FILE -> OntologyCatalogPublisher.COVERAGE_TYPE;
        case OntologyCatalogPublisher.ADMISSION_FILE -> OntologyCatalogPublisher.ADMISSION_TYPE;
        case OntologyCatalogPublisher.REFINEMENT_FILE -> OntologyCatalogPublisher.REFINEMENT_TYPE;
        case OntologyCatalogPublisher.SOURCE_MAP_FILE -> OntologyCatalogPublisher.SOURCE_MAP_TYPE;
        default -> throw invalid();
      };
      String schema = header.path("schemaVersion").asText();
      var policy = modules.resolveArtifactPolicy(new org.sourceanalysis.app.artifact.ArtifactPolicyKey(type, schema));
      if (policy.publicContentExposure() != (rows ? org.sourceanalysis.app.artifact.PublicContentExposure.METADATA_ONLY
          : org.sourceanalysis.app.artifact.PublicContentExposure.PATH_FREE_COMPLETE_UTF8)) throw invalid();
      VerifiedCanonicalPayload saved = require(payloads, file, type, schema,
          rows ? CanonicalMediaType.APPLICATION_X_NDJSON : CanonicalMediaType.APPLICATION_JSON);
      JsonNode actual;
      if (rows) {
        ArrayNode array = JsonNodeFactory.instance.arrayNode();
        OntologyPublicationSupport.parseCanonicalJsonl(saved.canonicalUtf8()).forEach(array::add); actual = array;
      } else {
        ObjectNode envelope = object(saved.canonicalUtf8()); requireEnvelope(envelope, saved, schema, type);
        if (capture != null && file.equals(OntologyCatalogPublisher.CATALOG_FILE)) capturedCatalog = envelope;
        actual = withoutEnvelope(envelope);
      }
      if (!sameCanonical(actual, value)) throw invalid();
    }
    if (output != null) requireSeparatedOutput(checkpoint, output.ontologyOutput(), verified.originalOutput());
    ObjectNode catalog = (ObjectNode) expected.get(OntologyCatalogPublisher.CATALOG_FILE);
    String file = switch (key) {
      case ONTOLOGY_CATALOG, ONTOLOGY_VIEW_HTML, ONTOLOGY_VIEW_MARKDOWN, ONTOLOGY_BUSINESS_READING -> OntologyCatalogPublisher.CATALOG_FILE;
      case ONTOLOGY_COVERAGE -> OntologyCatalogPublisher.COVERAGE_FILE;
      case ONTOLOGY_ADMISSION -> OntologyCatalogPublisher.ADMISSION_FILE;
      default -> throw invalid();
    };
    VerifiedCanonicalPayload selected = payloads.get(file);
    if (capture != null) {
      if (key != BusinessOutputArtifactKey.ONTOLOGY_CATALOG || capturedCatalog == null) throw invalid();
      capture.accept(selected, capturedCatalog, maxBytes); return null;
    }
    String body;
    if (key == BusinessOutputArtifactKey.ONTOLOGY_VIEW_HTML)
      body = org.sourceanalysis.app.analysis.knowledge.OntologyReviewedCompositionPresentation.html(catalog);
    else if (key == BusinessOutputArtifactKey.ONTOLOGY_VIEW_MARKDOWN)
      body = org.sourceanalysis.app.analysis.knowledge.OntologyReviewedCompositionPresentation.markdown(catalog);
    else if (key == BusinessOutputArtifactKey.ONTOLOGY_BUSINESS_READING) {
      ObjectNode envelope = JsonNodeFactory.instance.objectNode().put("schemaVersion", "ontology-business-reading-v1");
      envelope.putObject("sourceCatalog").put("artifactId", selected.descriptor().artifactId().value())
          .put("sha256", selected.descriptor().sha256().value()).put("recipeVersion", org.sourceanalysis.app.analysis.knowledge.OntologyReviewedComposition.RECIPE_VERSION);
      envelope.set("dataset", org.sourceanalysis.app.analysis.knowledge.OntologyReviewedCompositionPresentation.reading(catalog));
      body = envelope.toString();
    } else body = new String(selected.canonicalUtf8().copyToByteArray(), StandardCharsets.UTF_8);
    if (body.getBytes(StandardCharsets.UTF_8).length > maxBytes) throw invalid();
    return new ArtifactView(runId, key, reference(selected), selected.descriptor().schemaVersion(),
        key == BusinessOutputArtifactKey.ONTOLOGY_VIEW_HTML ? "text/html" : key == BusinessOutputArtifactKey.ONTOLOGY_VIEW_MARKDOWN ? "text/markdown" : "application/json", body);
  }

  /** Reauthenticates current PATCH provenance and recomputes all five persisted documents. */
  private ArtifactView readCurrentRecordBusinessView(AnalysisRunId runId,
      ModulePublicationReference checkpoint, BusinessOutputArtifactKey key, int maxBytes,
      ReopenedModulePublication publication, AnalysisRunOutput output, CatalogCapture capture) {
    if (byTargetVerifier == null || !checkpoint.equals(publication.reference())
        || !"v25".equals(publication.receipt().moduleVersion())
        || publication.receipt().status() != org.sourceanalysis.app.artifact.ModuleCompletionStatus.SUCCEEDED_WITH_GAPS)
      throw invalid();
    ObjectNode capturedCatalog = null;
    Map<String, VerifiedCanonicalPayload> payloads = refinedPayloads(publication.payloads());
    Map<String, com.fasterxml.jackson.databind.JsonNode> saved = new LinkedHashMap<>();
    for (String part : List.of("catalog", "coverage", "admission", "log", "source-map")) {
      boolean rows = part.equals("log") || part.equals("source-map");
      String file = switch (part) {
        case "catalog" -> OntologyCatalogPublisher.CATALOG_FILE;
        case "coverage" -> OntologyCatalogPublisher.COVERAGE_FILE;
        case "admission" -> OntologyCatalogPublisher.ADMISSION_FILE;
        case "log" -> OntologyCatalogPublisher.REFINEMENT_FILE;
        case "source-map" -> OntologyCatalogPublisher.SOURCE_MAP_FILE;
        default -> throw invalid();
      };
      String type = switch (part) {
        case "catalog" -> OntologyCatalogPublisher.CATALOG_TYPE;
        case "coverage" -> OntologyCatalogPublisher.COVERAGE_TYPE;
        case "admission" -> OntologyCatalogPublisher.ADMISSION_TYPE;
        case "log" -> OntologyCatalogPublisher.REFINEMENT_TYPE;
        case "source-map" -> OntologyCatalogPublisher.SOURCE_MAP_TYPE;
        default -> throw invalid();
      };
      String schema = "ontology-current-business-view-" + part + "-v3";
      var payload = require(payloads, file, type, schema, rows
          ? CanonicalMediaType.APPLICATION_X_NDJSON : CanonicalMediaType.APPLICATION_JSON);
      var policy = modules.resolveArtifactPolicy(new org.sourceanalysis.app.artifact.ArtifactPolicyKey(type, schema));
      if (policy.publicContentExposure() != (rows
          ? org.sourceanalysis.app.artifact.PublicContentExposure.METADATA_ONLY
          : org.sourceanalysis.app.artifact.PublicContentExposure.PATH_FREE_COMPLETE_UTF8)) throw invalid();
      if (rows) {
        ArrayNode values = JsonNodeFactory.instance.arrayNode();
        OntologyPublicationSupport.parseCanonicalJsonl(payload.canonicalUtf8()).forEach(values::add);
        if (values.size() != 2) throw invalid();
        saved.put(file, values);
      } else {
        ObjectNode document = object(payload.canonicalUtf8());
        requireEnvelope(document, payload, schema, type);
        if (capture != null && file.equals(OntologyCatalogPublisher.CATALOG_FILE)) capturedCatalog = document;
        saved.put(file, withoutEnvelope(document));
      }
    }
    if (!(saved.get(OntologyCatalogPublisher.REFINEMENT_FILE).get(1) instanceof ObjectNode binding)) throw invalid();
    ObjectNode receipt = requiredObject(binding, "currentRecordCorrection");
    var verified = byTargetVerifier.verify(receipt.deepCopy());
    if (verified == null || !publication.receipt().upstreamArtifacts().equals(verified.upstream())) throw invalid();
    ObjectNode wrapper = verified.wrapper();
    if (!sameCanonical(requiredObject(wrapper, "historicalOutput"),
        OntologyPublicationSupport.metadataNode(verified.originalOutput()))) throw invalid();
    Map<String, com.fasterxml.jackson.databind.JsonNode> recomputed =
        OntologyCatalogPublisher.currentRecordCorrectionDocuments(runId, wrapper, receipt);
    if (!saved.keySet().equals(recomputed.keySet())) throw invalid();
    for (String file : saved.keySet())
      if (!sameCanonical(saved.get(file), recomputed.get(file))) throw invalid();
    if (output != null) requireProtectedOutput(checkpoint, output.ontologyOutput(), verified.originalOutput());
    boolean html = key == BusinessOutputArtifactKey.ONTOLOGY_VIEW_HTML;
    boolean markdown = key == BusinessOutputArtifactKey.ONTOLOGY_VIEW_MARKDOWN;
    boolean reading = key == BusinessOutputArtifactKey.ONTOLOGY_BUSINESS_READING;
    String file = switch (key) {
      case ONTOLOGY_CATALOG, ONTOLOGY_VIEW_HTML, ONTOLOGY_VIEW_MARKDOWN, ONTOLOGY_BUSINESS_READING -> OntologyCatalogPublisher.CATALOG_FILE;
      case ONTOLOGY_COVERAGE -> OntologyCatalogPublisher.COVERAGE_FILE;
      case ONTOLOGY_ADMISSION -> OntologyCatalogPublisher.ADMISSION_FILE;
      default -> throw invalid();
    };
    var selected = payloads.get(file);
    if (capture != null) {
      if (key != BusinessOutputArtifactKey.ONTOLOGY_CATALOG || capturedCatalog == null) throw invalid();
      capture.accept(selected, capturedCatalog, maxBytes); return null;
    }
    ObjectNode catalog = (ObjectNode) recomputed.get(OntologyCatalogPublisher.CATALOG_FILE);
    String body;
    if (html) body = new OntologyCatalogRenderer().htmlBusinessView(catalog);
    else if (markdown) body = new OntologyCatalogRenderer().markdownBusinessView(catalog);
    else if (reading) {
      ObjectNode envelope = JsonNodeFactory.instance.objectNode();
      envelope.put("schemaVersion", "ontology-business-reading-v1");
      ObjectNode origin = envelope.putObject("sourceCatalog");
      origin.put("artifactId", selected.descriptor().artifactId().value());
      origin.put("sha256", selected.descriptor().sha256().value());
      origin.put("recipeVersion", catalog.path("recipeVersion").asText());
      origin.set("handoffCheckpoint", catalog.path("handoffCheckpoint"));
      String prefix = envelope.toString();
      body = prefix.substring(0, prefix.length() - 1) + ",\"dataset\":"
          + org.sourceanalysis.app.analysis.knowledge.OntologyBusinessReadingProjection.project(catalog) + "}";
    } else body = new String(selected.canonicalUtf8().copyToByteArray(), StandardCharsets.UTF_8);
    if (body.getBytes(StandardCharsets.UTF_8).length > maxBytes) throw invalid();
    return new ArtifactView(runId, key, reference(selected), html ? "ontology-view-html-v1"
        : markdown ? "ontology-view-markdown-v1" : reading ? "ontology-business-reading-v1" : selected.descriptor().schemaVersion(),
        html ? "text/html" : markdown ? "text/markdown" : reading ? "application/json" : selected.descriptor().mediaType().wireValue(), body);
  }

  private ArtifactView readCompactBusinessView(AnalysisRunId runId, ModulePublicationReference checkpoint,
      BusinessOutputArtifactKey key, int maxBytes, ReopenedModulePublication publication,
      AnalysisRunOutput output) {
    var verified = org.sourceanalysis.app.analysis.knowledge.OntologyCompactBusinessViewReader.open(
        modules, checkpoint, publication);
    if (output != null) {
      OntologyRunOutput original = verified.originalOutput();
      requireSeparatedOutput(checkpoint, output.ontologyOutput(), original);
      if (!original.sourceBasis().equals(output.selectedSourceBasis())
          || !original.evidencePublication().address().runId().equals(output.sourceRunId())) throw invalid();
    }
    boolean html = key == BusinessOutputArtifactKey.ONTOLOGY_VIEW_HTML;
    boolean markdown = key == BusinessOutputArtifactKey.ONTOLOGY_VIEW_MARKDOWN;
    boolean reading = key == BusinessOutputArtifactKey.ONTOLOGY_BUSINESS_READING;
    String file = switch (key) {
      case ONTOLOGY_CATALOG, ONTOLOGY_VIEW_HTML, ONTOLOGY_VIEW_MARKDOWN, ONTOLOGY_BUSINESS_READING -> OntologyCatalogPublisher.CATALOG_FILE;
      case ONTOLOGY_COVERAGE -> OntologyCatalogPublisher.COVERAGE_FILE;
      case ONTOLOGY_ADMISSION -> OntologyCatalogPublisher.ADMISSION_FILE;
      default -> throw invalid();
    };
    VerifiedCanonicalPayload selected = refinedPayloads(publication.payloads()).get(file);
    if (selected == null) throw invalid();
    String body;
    if (html) {
      String core = new OntologyCatalogRenderer().htmlBusinessView(verified.catalog());
      body = org.sourceanalysis.app.analysis.knowledge.OntologyBusinessReadinessPresentation.append(
          core, requiredObject(verified.catalog(), "derivedView"),
          verified.context().publicationReadCounts(), verified.context().materializationCounts(),
          verified.context().sourceReadState(), verified.context().inputVerification());
    } else if (markdown) {
      body = new OntologyCatalogRenderer().markdownBusinessView(verified.catalog());
    } else if (reading) {
      ObjectNode envelope = JsonNodeFactory.instance.objectNode();
      envelope.put("schemaVersion", "ontology-business-reading-v1");
      ObjectNode origin = envelope.putObject("sourceCatalog");
      origin.put("artifactId", selected.descriptor().artifactId().value());
      origin.put("sha256", selected.descriptor().sha256().value());
      origin.put("recipeVersion", verified.catalog().path("recipeVersion").asText());
      origin.put("inputVerification", verified.context().inputVerification());
      origin.set("handoffCheckpoint", verified.catalog().path("handoffCheckpoint"));
      appendBusinessReadingVerification(envelope, verified.context());
      String prefix = envelope.toString();
      body = prefix.substring(0, prefix.length() - 1) + ",\"dataset\":"
          + org.sourceanalysis.app.analysis.knowledge.OntologyBusinessReadingProjection.project(verified.catalog()) + "}";
    } else {
      if (selected.canonicalUtf8().size() > maxBytes) throw invalid();
      body = new String(selected.canonicalUtf8().copyToByteArray(), StandardCharsets.UTF_8);
    }
    if (body.getBytes(StandardCharsets.UTF_8).length > maxBytes) throw invalid();
    return new ArtifactView(runId, key, reference(selected),
        html ? "ontology-view-html-v1" : markdown ? "ontology-view-markdown-v1"
            : reading ? "ontology-business-reading-v1" : selected.descriptor().schemaVersion(),
        html ? "text/html" : markdown ? "text/markdown"
            : reading ? "application/json" : selected.descriptor().mediaType().wireValue(), body);
  }

  private ArtifactView readPersistedBusinessReading(
      AnalysisRunId runId, ModulePublicationReference checkpoint, int maxBytes,
      ReopenedModulePublication publication, AnalysisRunOutput output) {
    VerifiedCanonicalPayload selected = refinedPayloads(publication.payloads())
        .get(OntologyCatalogPublisher.CATALOG_FILE);
    if (selected == null || modules.resolveArtifactPolicy(new org.sourceanalysis.app.artifact.ArtifactPolicyKey(
        selected.descriptor().artifactType(), selected.descriptor().schemaVersion())).publicContentExposure()
        != org.sourceanalysis.app.artifact.PublicContentExposure.PATH_FREE_COMPLETE_UTF8) throw invalid();
    ModulePublicationReference handoff = readingHandoffCheckpoint(selected);
    var context = org.sourceanalysis.app.analysis.knowledge.OntologyBusinessReadiness.open(
        preloadedBusinessReadingStore(checkpoint, publication, handoff), handoff, checkpoint);
    if (output != null) {
      OntologyRunOutput original = context.originalOutput();
      requireSeparatedOutput(checkpoint, output.ontologyOutput(), original);
      if (!original.sourceBasis().equals(output.selectedSourceBasis())
          || !original.evidencePublication().address().runId().equals(output.sourceRunId())) throw invalid();
    }
    ObjectNode envelope = JsonNodeFactory.instance.objectNode();
    envelope.put("schemaVersion", "ontology-business-reading-v1");
    ObjectNode origin = envelope.putObject("sourceCatalog");
    origin.put("artifactId", selected.descriptor().artifactId().value());
    origin.put("sha256", selected.descriptor().sha256().value());
    origin.put("recipeVersion", context.recipeVersion());
    origin.put("inputVerification", context.inputVerification());
    origin.set("handoffCheckpoint", OntologyPublicationSupport.metadataNode(handoff));
    appendBusinessReadingVerification(envelope, context);
    String prefix = envelope.toString();
    String body = prefix.substring(0, prefix.length() - 1) + ",\"dataset\":"
        + context.businessReading() + "}";
    if (body.getBytes(StandardCharsets.UTF_8).length > maxBytes) throw invalid();
    return new ArtifactView(runId, BusinessOutputArtifactKey.ONTOLOGY_BUSINESS_READING,
        reference(selected), "ontology-business-reading-v1", "application/json", body);
  }

  private static void appendBusinessReadingVerification(ObjectNode envelope,
      org.sourceanalysis.app.analysis.knowledge.OntologyBusinessReadiness.Context context) {
    ObjectNode verification = envelope.putObject("verification");
    verification.put("sourceReadState", context.sourceReadState());
    ObjectNode reads = verification.putObject("publicationReadCounts");
    context.publicationReadCounts().forEach(reads::put);
    ObjectNode materialization = verification.putObject("materializationCounts");
    context.materializationCounts().forEach(materialization::put);
  }

  private static ModulePublicationReference readingHandoffCheckpoint(VerifiedCanonicalPayload catalog) {
    var mapper = new com.fasterxml.jackson.databind.ObjectMapper();
    try (JsonParser parser = mapper.getFactory().createParser(catalog.canonicalUtf8().openStream())) {
      if (parser.nextToken() != JsonToken.START_OBJECT) throw invalid();
      while (parser.nextToken() != JsonToken.END_OBJECT) {
        if (parser.currentToken() != JsonToken.FIELD_NAME) throw invalid();
        String field = parser.currentName();
        JsonToken value = parser.nextToken();
        if (value == null) throw invalid();
        if ("handoffCheckpoint".equals(field)) {
          JsonNode reference = mapper.readTree(parser);
          if (!(reference instanceof ObjectNode object)) throw invalid();
          return OntologyPublicationSupport.metadataModuleReference(object);
        }
        parser.skipChildren();
      }
      throw invalid();
    } catch (IOException failure) {
      throw invalid();
    }
  }

  /** Reuses the verified current publication; only its named v11 handoff may be opened. */
  private CanonicalModuleArtifactStore preloadedBusinessReadingStore(
      ModulePublicationReference checkpoint, ReopenedModulePublication publication,
      ModulePublicationReference handoff) {
    return new CanonicalModuleArtifactStore() {
      private boolean handoffRead;
      private boolean currentRead;
      @Override public org.sourceanalysis.app.artifact.InstalledModulePublication install(
          org.sourceanalysis.app.artifact.ModuleInstallRequest request) { throw invalid(); }
      @Override public org.sourceanalysis.app.artifact.CanonicalArtifactPolicy resolveArtifactPolicy(
          org.sourceanalysis.app.artifact.ArtifactPolicyKey key) { return modules.resolveArtifactPolicy(key); }
      @Override public CanonicalModuleArtifactStore.VerifiedPublicationBytes readVerifiedPublicationBytes(
          ModulePublicationReference reference, Set<String> selectedPayloadFileNames) {
        if (handoffRead || !handoff.equals(reference)) throw invalid();
        handoffRead = true;
        return modules.readVerifiedPublicationBytes(reference, selectedPayloadFileNames);
      }
      @Override public ReopenedModulePublication reopen(ModulePublicationReference reference) {
        if (handoffRead && !currentRead && checkpoint.equals(reference)) {
          currentRead = true;
          return publication;
        }
        throw invalid();
      }
    };
  }

  /** Reuses the already opened outer publication while allowing exactly its v11 dependency. */
  private CanonicalModuleArtifactStore preloadedPublicationStore(
      ModulePublicationReference checkpoint, ReopenedModulePublication publication) {
    return new CanonicalModuleArtifactStore() {
      private boolean consumed;
      private int dependencyCount;

      @Override
      public org.sourceanalysis.app.artifact.InstalledModulePublication install(
          org.sourceanalysis.app.artifact.ModuleInstallRequest request) {
        throw invalid();
      }

      @Override
      public org.sourceanalysis.app.artifact.CanonicalArtifactPolicy resolveArtifactPolicy(
          org.sourceanalysis.app.artifact.ArtifactPolicyKey key) {
        return modules.resolveArtifactPolicy(key);
      }

      @Override
      public ReopenedModulePublication reopen(ModulePublicationReference reference) {
        if (checkpoint.equals(reference)) {
          if (consumed) throw invalid();
          consumed = true;
          return publication;
        }
        if (!consumed || dependencyCount >= (Set.of("v20", "v21", "v22", "v23").contains(publication.receipt().moduleVersion()) ? 2 : 1)
            || !Set.of("v12", "v13", "v14", "v15", "v16", "v17", "v18", "v19", "v20", "v21", "v22", "v23").contains(publication.receipt().moduleVersion()))
          throw invalid();
        dependencyCount++;
        return modules.reopen(reference);
      }
    };
  }

  private ArtifactView readBusinessView(
      AnalysisRunId runId,
      ModulePublicationReference checkpoint,
      BusinessOutputArtifactKey key,
      int maxBytes,
      ReopenedModulePublication publication) {
    reopenBusinessView(checkpoint);
    Map<String, VerifiedCanonicalPayload> payloads = refinedPayloads(publication.payloads());
    boolean html = key == BusinessOutputArtifactKey.ONTOLOGY_VIEW_HTML;
    boolean markdown = key == BusinessOutputArtifactKey.ONTOLOGY_VIEW_MARKDOWN;
    boolean rendered = html || markdown;
    VerifiedCanonicalPayload selected =
        switch (key) {
          case ONTOLOGY_CATALOG, ONTOLOGY_VIEW_HTML, ONTOLOGY_VIEW_MARKDOWN ->
              payloads.get(OntologyCatalogPublisher.CATALOG_FILE);
          case ONTOLOGY_COVERAGE -> payloads.get(OntologyCatalogPublisher.COVERAGE_FILE);
          case ONTOLOGY_ADMISSION -> payloads.get(OntologyCatalogPublisher.ADMISSION_FILE);
          default -> throw invalid();
        };
    if (selected == null
        || modules
                .resolveArtifactPolicy(
                    new org.sourceanalysis.app.artifact.ArtifactPolicyKey(
                        selected.descriptor().artifactType(),
                        selected.descriptor().schemaVersion()))
                .publicContentExposure()
            != org.sourceanalysis.app.artifact.PublicContentExposure.PATH_FREE_COMPLETE_UTF8) {
      throw invalid();
    }
    ObjectNode publicCatalog = rendered ? withoutEnvelope(object(selected.canonicalUtf8())) : null;
    String body =
        html
            ? new OntologyCatalogRenderer().htmlBusinessView(publicCatalog)
            : markdown
                ? new OntologyCatalogRenderer().markdownBusinessView(publicCatalog)
                : new String(selected.canonicalUtf8().copyToByteArray(), StandardCharsets.UTF_8);
    if (body.getBytes(StandardCharsets.UTF_8).length > maxBytes) throw invalid();
    return new ArtifactView(
        runId,
        key,
        reference(selected),
        html
            ? "ontology-view-html-v1"
            : markdown ? "ontology-view-markdown-v1" : selected.descriptor().schemaVersion(),
        html
            ? "text/html"
            : markdown ? "text/markdown" : selected.descriptor().mediaType().wireValue(),
        body);
  }

  private ArtifactView readRefined(
      AnalysisRunId runId,
      ModulePublicationReference checkpoint,
      BusinessOutputArtifactKey key,
      int maxBytes,
      ReopenedModulePublication publication) {
    // The public read already freshly reopened this publication and validated its checkpoint.
    boolean rendered =
        key == BusinessOutputArtifactKey.ONTOLOGY_VIEW_MARKDOWN
            || key == BusinessOutputArtifactKey.ONTOLOGY_VIEW_HTML;
    OntologyRefinementInput.EffectiveCatalog catalog =
        "v6".equals(publication.receipt().moduleVersion())
            ? reopenScopedProtectedRefined(checkpoint, publication, !rendered)
            : Set.of("v5", "v8").contains(publication.receipt().moduleVersion())
                ? reopenScopedRefined(checkpoint, publication, !rendered)
                : rendered
                    ? reopenRefinedForProjection(checkpoint, publication)
                    : reopenRefined(checkpoint, publication);
    Map<String, VerifiedCanonicalPayload> payloads = refinedPayloads(publication.payloads());
    VerifiedCanonicalPayload selected;
    String body;
    boolean readingV8 = "v8".equals(publication.receipt().moduleVersion());
    if (readingV8 && !rendered
        && (key == BusinessOutputArtifactKey.ONTOLOGY_CATALOG
            || key == BusinessOutputArtifactKey.ONTOLOGY_SOURCE_MAP)) throw invalid();
    if (rendered) {
      selected = payloads.get(OntologyCatalogPublisher.CATALOG_FILE);
      OntologyCatalogRenderer renderer = new OntologyCatalogRenderer();
      if (readingV8) {
        ObjectNode coverage = withoutEnvelope(object(
            payloads.get(OntologyCatalogPublisher.COVERAGE_FILE).canonicalUtf8()));
        ObjectNode input = validateScopedRefinementBase(catalog.toJson(), coverage, publication, false);
        ObjectNode view = org.sourceanalysis.app.analysis.knowledge.OntologyFreshCandidateView.project(
            OntologyRefinementInput.reopen(input), catalog);
        body = key == BusinessOutputArtifactKey.ONTOLOGY_VIEW_HTML
            ? renderer.htmlFreshCandidateView(view) : renderer.markdownBusinessView(view);
      } else {
        body = key == BusinessOutputArtifactKey.ONTOLOGY_VIEW_HTML
            ? renderer.htmlRefined(catalog) : renderer.markdownRefined(catalog);
      }
    } else {
      selected =
          switch (key) {
            case ONTOLOGY_CATALOG -> payloads.get(OntologyCatalogPublisher.CATALOG_FILE);
            case ONTOLOGY_COVERAGE -> payloads.get(OntologyCatalogPublisher.COVERAGE_FILE);
            case ONTOLOGY_SOURCE_MAP -> payloads.get(OntologyCatalogPublisher.SOURCE_MAP_FILE);
            case ONTOLOGY_ADMISSION -> payloads.get(OntologyCatalogPublisher.ADMISSION_FILE);
            default -> throw invalid();
          };
      body = new String(selected.canonicalUtf8().copyToByteArray(), StandardCharsets.UTF_8);
    }
    if (body.getBytes(StandardCharsets.UTF_8).length > maxBytes) throw invalid();
    return new ArtifactView(
        runId,
        key,
        reference(selected),
        rendered
            ? key == BusinessOutputArtifactKey.ONTOLOGY_VIEW_HTML
                ? "ontology-view-html-v1"
                : "ontology-view-markdown-v1"
            : selected.descriptor().schemaVersion(),
        rendered
            ? key == BusinessOutputArtifactKey.ONTOLOGY_VIEW_HTML ? "text/html" : "text/markdown"
            : selected.descriptor().mediaType().wireValue(),
        body);
  }

  private void validateRefinementCoverage(ObjectNode catalog, ObjectNode coverage, String schema) {
    Set<String> fields =
        new java.util.HashSet<>(
            Set.of(
                "schemaVersion",
                "sourceBasis",
                "scope",
                "budget",
                "baseCheckpoint",
                "inputOrigin",
                "inputSha256",
                "catalogSha256",
                "rawArtifactCount",
                "decisionAddressCount",
                "counts"));
    if (("ontology-refinement-coverage-v2".equals(schema)
            || "ontology-refinement-coverage-v3".equals(schema))
        && (coverage.has("refinementExecutionComplete")
            || coverage.has("refinementContractComplete"))) {
      fields.add("refinementExecutionComplete");
      fields.add("refinementContractComplete");
      if (!coverage.path("refinementExecutionComplete").isBoolean()
          || !coverage.path("refinementContractComplete").isBoolean()) throw invalid();
    }
    if ("ontology-refinement-protected-coverage-v1".equals(schema)) {
      fields.add("refinementExecutionComplete");
      fields.add("refinementContractComplete");
      fields.add("protectedCorrection");
      if (!coverage.path("refinementExecutionComplete").isBoolean()
          || !coverage.path("refinementContractComplete").isBoolean()
          || !coverage.path("protectedCorrection").isObject()) throw invalid();
    }
    requireFields(coverage, fields);
    ObjectNode sourceBasis = requiredObject(coverage, "sourceBasis");
    ObjectNode scope = requiredObject(coverage, "scope");
    ObjectNode budget = requiredObject(coverage, "budget");
    ObjectNode checkpoint = requiredObject(coverage, "baseCheckpoint");
    int rawArtifactCount = nonNegativeInt(coverage, "rawArtifactCount");
    int decisionAddressCount = nonNegativeInt(coverage, "decisionAddressCount");
    if (!schema.equals(text(coverage, "schemaVersion"))
        || !sameCanonical(sourceBasis, requiredObject(catalog, "sourceBasis"))
        || !sameCanonical(scope, requiredObject(catalog, "scope"))
        || !sameCanonical(checkpoint, requiredObject(catalog, "baseCheckpoint"))
        || !hash(catalog).equals(text(coverage, "catalogSha256"))
        || !text(coverage, "inputSha256").matches("[0-9a-f]{64}")) {
      throw invalid();
    }
    validateRefinementScope(scope);
    validateRefinementBudget(budget);
    try {
      OntologyRefinementInput.InputOrigin.valueOf(text(coverage, "inputOrigin"));
    } catch (IllegalArgumentException unsupported) {
      throw invalid();
    }
    ObjectNode counts = requiredObject(coverage, "counts");
    requireFields(counts, Set.of("records", "sourceMaps", "rawArtifacts"));
    nonNegativeInt(counts, "records");
    nonNegativeInt(counts, "sourceMaps");
    if (nonNegativeInt(counts, "rawArtifacts") != rawArtifactCount) {
      throw invalid();
    }
  }

  private void validateRefinementAdmission(
      ObjectNode catalog, ObjectNode coverage, ObjectNode admission, String schema) {
    Set<String> fields =
        new java.util.HashSet<>(
            Set.of(
                "schemaVersion",
                "sourceBasis",
                "scope",
                "baseCheckpoint",
                "catalogSha256",
                "coverageSha256",
                "states"));
    if ("ontology-refinement-protected-admission-v1".equals(schema)) {
      fields.add("protectedCorrection");
      if (!admission.path("protectedCorrection").isObject()) throw invalid();
    }
    requireFields(admission, fields);
    if (!schema.equals(text(admission, "schemaVersion"))
        || !sameCanonical(
            requiredObject(admission, "sourceBasis"), requiredObject(catalog, "sourceBasis"))
        || !sameCanonical(requiredObject(admission, "scope"), requiredObject(catalog, "scope"))
        || !sameCanonical(
            requiredObject(admission, "baseCheckpoint"), requiredObject(catalog, "baseCheckpoint"))
        || !hash(catalog).equals(text(admission, "catalogSha256"))
        || !hash(coverage).equals(text(admission, "coverageSha256"))) {
      throw invalid();
    }
    ObjectNode states = requiredObject(admission, "states");
    requireFields(states, Set.of("candidate", "adopted", "sourceReviewed", "formallyAdmitted"));
    if (!"PRESENT".equals(text(states, "candidate"))
        || !"DECLARED_BY_EFFECTIVE_CATALOG".equals(text(states, "adopted"))
        || !"NOT_ASSERTED".equals(text(states, "sourceReviewed"))
        || !"WITHHELD".equals(text(states, "formallyAdmitted"))) {
      throw invalid();
    }
  }

  private VerifiedRefinementBase validateRefinementBase(ObjectNode catalog, ObjectNode coverage) {
    ObjectNode baseCheckpoint = requiredObject(catalog, "baseCheckpoint");
    ModulePublicationReference base =
        metadataModuleReference(requiredObject(baseCheckpoint, "catalogCheckpoint"));
    requireUseCatalogCheckpoint(base);
    try {
      ObjectNode scope = requiredObject(catalog, "scope");
      ObjectNode budget = requiredObject(coverage, "budget");
      SelectedSourceBasis basis =
          OntologyPublicationSupport.metadataValue(
              requiredObject(catalog, "sourceBasis"), SelectedSourceBasis.class);
      return (scopedProjectionVerifier == null
              ? new OntologyArtifactReader(refinementBaseModules, steps)
              : routedScopedReader(refinementBaseModules, refinementBaseModules, refinementBaseModules))
          .openRefinementBase(
              base,
              basis,
              new OntologyRefinementInput.Scope(
                  text(scope, "fingerprint"), distinctTexts(scope, "taskRefs")),
              new OntologyRefinementInput.Budget(
                  text(budget, "planId"),
                  positiveInt(budget, "maxStarts"),
                  positiveInt(budget, "maxConcurrency"),
                  nonNegativeInt(budget, "usedStarts")))
          .binding();
    } catch (RuntimeException invalidBase) {
      throw invalid();
    }
  }

  private ObjectNode validateScopedRefinementBase(
      ObjectNode catalog,
      ObjectNode coverage,
      ReopenedModulePublication publication,
      boolean protectedV6) {
    return validateScopedRefinementBase(catalog, coverage, publication, protectedV6, null);
  }

  private ObjectNode validateScopedRefinementBase(
      ObjectNode catalog, ObjectNode coverage, ReopenedModulePublication publication,
      boolean protectedV6, java.util.function.Consumer<OntologyScopedCatalogCheckpoint> catalogClaims) {
    ObjectNode checkpoint = requiredObject(catalog, "baseCheckpoint");
    if (!Set.of("ontology-refinement-scoped-base-v1", "ontology-refinement-scoped-base-v2")
        .contains(text(checkpoint, "schemaVersion"))) {
      throw invalid();
    }
    ModulePublicationReference base =
        metadataModuleReference(requiredObject(checkpoint, "catalogCheckpoint"));
    requireUseCatalogCheckpoint(base);
    ObjectNode scope = requiredObject(catalog, "scope");
    ObjectNode budget = requiredObject(coverage, "budget");
    SelectedSourceBasis basis =
        OntologyPublicationSupport.metadataValue(
            requiredObject(catalog, "sourceBasis"), SelectedSourceBasis.class);
    ReopenedModulePublication basePublication = refinementBaseModules.reopen(base);
    boolean nativeV9 = "v8".equals(publication.receipt().moduleVersion())
        && "v9".equals(basePublication.receipt().moduleVersion());
    var typedScope = new OntologyRefinementInput.Scope(text(scope, "fingerprint"), distinctTexts(scope, "taskRefs"));
    var typedBudget = new OntologyRefinementInput.Budget(text(budget, "planId"), positiveInt(budget, "maxStarts"),
        positiveInt(budget, "maxConcurrency"), nonNegativeInt(budget, "usedStarts"));
    OntologyRefinementInput input;
    if (nativeV9) {
      if (sourceTextReader == null || !"ontology-refinement-scoped-base-v2".equals(text(checkpoint, "schemaVersion"))) throw invalid();
      var actual = scopedCheckpointReader(refinementBaseModules)
          .reopenScopedCatalog(base, basis);
      if (!base.equals(actual.checkpoint()) || !basis.equals(actual.sourceBasis())
          || !typedScope.taskRefs().equals(actual.verifiedScopedSelection().finalTaskRefs())) throw invalid();
      if (catalogClaims != null) catalogClaims.accept(actual);
      input = OntologyRefinementInput.readScopedCatalog(actual, typedScope, typedBudget);
    } else {
      input = (scopedProjectionVerifier == null
              ? new OntologyArtifactReader(refinementBaseModules, steps, refinementBaseModules, sourceTextReader)
              : routedScopedReader(refinementBaseModules, refinementBaseModules, refinementBaseModules))
          .openScopedRefinementBase(base, basis, typedScope, typedBudget, catalogClaims);
    }
    ObjectNode wire = input.toJson();
    if (!sameCanonical(checkpoint, requiredObject(wire, "baseCheckpoint"))) throw invalid();
    ModuleReceipt receipt = basePublication.receipt();
    ArtifactControls baseControls =
        OntologyPublicationSupport.metadataValue(
            requiredObject(requiredObject(wire, "baseCheckpoint"), "controls"),
            ArtifactControls.class);
    if (!base.equals(basePublication.reference())
        || !(nativeV9 ? "v9".equals(receipt.moduleVersion()) : OntologyUsePublicationContract.isCompleteScopedProducer(receipt.moduleVersion()))
        || !baseControls.equals(receipt.controls())
        || !sameCanonical(
            requiredObject(checkpoint, "controls"),
            OntologyPublicationSupport.metadataNode(receipt.controls()))) throw invalid();
    Set<ArtifactReference> upstream = new java.util.HashSet<>();
    receipt
        .payloadArtifacts()
        .forEach(
            descriptor ->
                upstream.add(new ArtifactReference(descriptor.artifactId(), descriptor.sha256())));
    if (!protectedV6
        && !upstream.equals(new java.util.HashSet<>(publication.receipt().upstreamArtifacts()))) {
      throw invalid();
    }
    // The input itself is not stored in v5. Only the independently reconstructed canonical
    // input can currently prove its declared digest; other origins must fail closed.
    if (!text(wire, "inputOrigin").equals(text(coverage, "inputOrigin"))
        || !hash(wire).equals(text(coverage, "inputSha256"))) throw invalid();
    return wire;
  }

  private void verifyScopedUseOutputClaims(
      OntologyScopedCatalogCheckpoint verified, ObjectNode coverage, OntologyRunOutput output) {
    var selection = verified.verifiedScopedSelection();
    var manifest = verified.manifest();
    var outcomes = verified.publishedOutcomes();
    var kind = selection == null ? null : selection.readingKind();
    if (!verified.sourceBasis().equals(output.sourceBasis())
        || !verified.evidencePublication().equals(output.evidencePublication())
        || selection == null || (kind != null && kind != OntologyUseKind.REFERENCE
            && kind != OntologyUseKind.BUSINESS_BINDING)
        || !outcomes.stream().map(OntologyUsePublishedOutcome::taskRef).sorted().toList().equals(selection.stageTaskRefs())
        || outcomes.stream().anyMatch(row -> row.kind() == OntologyUseKind.LOCAL
            || row.kind() != manifest.task(row.taskRef()).kind() || (kind != null && row.kind() != kind))) throw invalid();
    boolean execution = outcomes.stream().allMatch(row -> row.status() != OntologyUseJobOutcome.Status.UNCERTAIN_STARTED);
    boolean contract = outcomes.stream().allMatch(OntologyUsePublishedOutcome::contractComplete);
    if (coverage.has("refinementExecutionComplete")) {
      execution &= coverage.get("refinementExecutionComplete").booleanValue();
      contract &= coverage.get("refinementContractComplete").booleanValue();
    }
    boolean scopeComplete;
    if (kind == null) {
      Map<String, OntologyUsePublishedOutcome> locals = new LinkedHashMap<>();
      for (var prior : verified.verifiedPrerequisites()) for (var row : prior.publishedOutcomes())
        if (row.kind() == OntologyUseKind.LOCAL && locals.putIfAbsent(row.taskRef(), row) != null) throw invalid();
      scopeComplete = manifest.tasks().stream().map(UseTaskManifest.Task::taskRef).sorted().toList()
          .equals(selection.finalTaskRefs()) && selection.finalTaskRefs().stream()
          .filter(ref -> manifest.task(ref).kind() == OntologyUseKind.LOCAL).allMatch(ref -> {
            var local = locals.get(ref);
            return local != null && local.contractComplete()
                && (local.status() == OntologyUseJobOutcome.Status.SUCCEEDED || local.status() == OntologyUseJobOutcome.Status.REUSED);
          });
    } else {
      scopeComplete = manifest.tasks().stream().filter(task -> task.kind() == kind)
          .map(UseTaskManifest.Task::taskRef).sorted().toList()
          .equals(outcomes.stream().map(OntologyUsePublishedOutcome::taskRef).sorted().toList());
    }
    if (!manifest.oldManifestFingerprint().equals(output.manifestFingerprint())
        || execution != output.executionComplete() || contract != output.contractComplete()
        || (scopeComplete && execution && contract) != output.requiredScopeComplete()
        || !(contract ? "CANDIDATE_UNREVIEWED" : "CONTRACT_INVALID").equals(output.semanticReviewState())) throw invalid();
  }

  private void validateScopedCatalog(
      ObjectNode catalog, ObjectNode coverage, ObjectNode input, ArrayNode rawArtifacts) {
    JsonNode recordsNode = input.get("records");
    if (!(recordsNode instanceof ArrayNode records)) throw invalid();
    ObjectNode projection = requiredObject(catalog, "projectionData");
    JsonNode candidatesNode = projection.get("candidateRecords");
    JsonNode dispositionsNode = projection.get("taskDispositions");
    if (!(candidatesNode instanceof ArrayNode candidates)
        || !(dispositionsNode instanceof ArrayNode dispositions)
        || candidates.size() != records.size()
        || nonNegativeInt(requiredObject(coverage, "counts"), "records") != records.size()) {
      throw invalid();
    }
    Map<String, ObjectNode> expectedRecords = new LinkedHashMap<>();
    for (JsonNode node : records) {
      if (!(node instanceof ObjectNode record)
          || expectedRecords.putIfAbsent(text(record, "taskRef"), record) != null) throw invalid();
    }
    Set<String> found = new java.util.HashSet<>();
    for (JsonNode node : candidates) {
      if (!(node instanceof ObjectNode candidate)) throw invalid();
      ObjectNode record = requiredObject(candidate, "record");
      String task = text(record, "taskRef");
      ObjectNode expected = expectedRecords.get(task);
      ObjectNode identity = requiredObject(candidate, "identity");
      if (expected == null
          || !found.add(task)
          || !sameCanonical(record, expected)
          || !sameCanonical(candidate.get("recordKeys"), record.get("recordKeys"))) throw invalid();
      for (String field :
          List.of("taskRef", "kind", "sourceKind", "responseFingerprint", "inputFingerprint")) {
        if (!sameCanonical(identity.get(field), record.get(field))) throw invalid();
      }
    }
    ObjectNode stage = requiredObject(input, "publishedStage");
    Map<String, JsonNode> outcomes = new LinkedHashMap<>();
    for (JsonNode node : stage.withArray("outcomes")) {
      if (!(node instanceof ObjectNode outcome)
          || outcomes.putIfAbsent(text(outcome, "taskRef"), outcome) != null) throw invalid();
    }
    List<String> finalRefs = distinctTexts(stage, "finalTaskRefs");
    Set<String> tasks = new java.util.HashSet<>();
    for (JsonNode node : dispositions) {
      if (!(node instanceof ObjectNode disposition)) throw invalid();
      String task = text(disposition, "taskRef");
      if (!finalRefs.contains(task) || !tasks.add(task)) throw invalid();
      JsonNode outcome = outcomes.get(task);
      if (outcome == null) {
        if (!"NOT_IN_STAGE".equals(text(disposition, "answerState"))
            || disposition.has("publishedStatus")) throw invalid();
      } else if (!outcome.path("status").equals(disposition.get("publishedStatus"))
          || !(outcome.path("responsePresent").booleanValue() ? "PRESENT" : "MISSING_RESPONSE")
              .equals(text(disposition, "answerState"))) throw invalid();
      ArrayNode expectedRaw = JsonNodeFactory.instance.arrayNode();
      for (JsonNode artifact : rawArtifacts) {
        if (task.equals(artifact.path("taskRef").asText())) expectedRaw.add(artifact.deepCopy());
      }
      if (!sameCanonical(disposition.get("rawArtifacts"), expectedRaw)) throw invalid();
      JsonNode identities = disposition.get("candidates");
      if (!(identities instanceof ArrayNode values)) throw invalid();
      ObjectNode record = expectedRecords.get(task);
      if (values.size() != (record == null ? 0 : 1)) throw invalid();
      if (record != null) {
        ObjectNode identity = (ObjectNode) values.get(0);
        for (String field :
            List.of(
                "taskRef",
                "kind",
                "sourceKind",
                "responseFingerprint",
                "inputFingerprint",
                "recordKeys",
                "rawParts",
                "privateMetadata",
                "outcomeMetadata",
                "sourceMapRefs")) {
          if (!sameCanonical(identity.get(field), record.get(field))) throw invalid();
        }
        ArrayNode expectedMaps = JsonNodeFactory.instance.arrayNode();
        for (JsonNode ref : record.withArray("sourceMapRefs")) {
          for (JsonNode map : input.withArray("sourceMaps")) {
            if (ref.equals(map.get("ref"))) expectedMaps.add(map.deepCopy());
          }
        }
        if (!sameCanonical(identity.get("sourceMaps"), expectedMaps)) throw invalid();
      }
    }
    if (!tasks.equals(new java.util.HashSet<>(finalRefs))) throw invalid();
  }

  /** Validates the v6 receipt against both independently reopened upstream publications. */
  private void validateProtectedScopedCatalog(
      ReopenedModulePublication publication,
      ObjectNode catalog,
      ObjectNode coverage,
      ObjectNode admission,
      ArrayNode rawArtifacts,
      ObjectNode scopedInput) {
    ObjectNode metadata = requiredObject(catalog, "metadata");
    ObjectNode receipt = requiredObject(metadata, "protectedCorrection");
    if (!sameCanonical(receipt, requiredObject(coverage, "protectedCorrection"))
        || !sameCanonical(receipt, requiredObject(admission, "protectedCorrection"))) {
      throw invalid();
    }
    requireFields(
        receipt,
        Set.of(
            "schemaVersion",
            "baseV4Checkpoint",
            "priorV5Checkpoint",
            "sourceBasisKey",
            "target",
            "originalBuild",
            "patch"));
    if (!"ontology-refinement-protected-receipt-v1".equals(text(receipt, "schemaVersion"))
        || !sameCanonical(
            requiredObject(receipt, "baseV4Checkpoint"), requiredObject(catalog, "baseCheckpoint"))
        || !text(receipt, "sourceBasisKey")
            .equals(
                OntologyPublicationSupport.sourceKeyFor(
                    OntologyPublicationSupport.metadataValue(
                        requiredObject(catalog, "sourceBasis"), SelectedSourceBasis.class)))) {
      throw invalid();
    }
    ObjectNode target = requiredObject(receipt, "target");
    requireFields(
        target,
        Set.of(
            "stableIdentity",
            "originalTaskKey",
            "category",
            "recordKey",
            "recordPath",
            "originalPreimageSha256"));
    if (!target.path("recordPath").isNull()
        || !target.path("stableIdentity").asText().matches("[0-9a-f]{64}")
        || !target.path("originalPreimageSha256").asText().matches("[0-9a-f]{64}")
        || text(target, "originalTaskKey").isBlank()
        || text(target, "category").isBlank()
        || text(target, "recordKey").isBlank()) {
      throw invalid();
    }
    ObjectNode original = requiredObject(receipt, "originalBuild");
    requireFields(
        original,
        Set.of(
            "priorRunId",
            "taskKey",
            "startedSha256",
            "inputFingerprint",
            "outcomeSha256",
            "rawSha256"));
    for (String field :
        List.of("startedSha256", "inputFingerprint", "outcomeSha256", "rawSha256")) {
      if (!text(original, field).matches("[0-9a-f]{64}")) throw invalid();
    }
    if (!text(target, "originalTaskKey").equals(text(original, "taskKey"))) throw invalid();
    ObjectNode patch = requiredObject(receipt, "patch");
    requireFields(patch, Set.of("taskKey", "diagnostic", "rawSha256", "rawArtifactSha256"));
    if (!text(patch, "rawSha256").matches("[0-9a-f]{64}")
        || !text(patch, "rawArtifactSha256").matches("[0-9a-f]{64}")
        || !"ACTUAL_MODEL_RESPONSE_CAPTURED".equals(text(patch, "diagnostic"))
        || !protectedPatchTaskKey(text(patch, "taskKey"), text(target, "stableIdentity"))) {
      throw invalid();
    }
    ModulePublicationReference priorReference =
        metadataModuleReference(requiredObject(receipt, "priorV5Checkpoint"));
    requireUseCatalogCheckpoint(priorReference);
    ReopenedModulePublication priorPublication = protectedPriorModules.reopen(priorReference);
    if (!priorReference.equals(priorPublication.reference())
        || !"v5".equals(priorPublication.receipt().moduleVersion())) {
      throw invalid();
    }
    if (!(priorPublication.reference().address() instanceof AnalysisStepModuleAddress priorAddress)
        || !text(original, "priorRunId").equals(priorAddress.runId().value())) {
      throw invalid();
    }
    OntologyRefinementInput.EffectiveCatalog priorEffective =
        (scopedProjectionVerifier == null
            ? new OntologyArtifactReader(protectedPriorModules, steps, refinementBaseModules)
            : routedScopedReader(protectedPriorModules, refinementBaseModules, protectedPriorModules))
            .reopenScopedRefined(priorReference);
    ObjectNode prior = priorEffective.toJson();
    if (!sameCanonical(requiredObject(prior, "sourceBasis"), requiredObject(catalog, "sourceBasis"))
        || !sameCanonical(requiredObject(prior, "scope"), requiredObject(catalog, "scope"))
        || !sameCanonical(
            requiredObject(prior, "baseCheckpoint"), requiredObject(catalog, "baseCheckpoint"))
        || !sameCanonical(
            requiredObject(scopedInput, "baseCheckpoint"),
            requiredObject(catalog, "baseCheckpoint"))) {
      throw invalid();
    }
    verifyProtectedCatalogContinuity(catalog, prior, rawArtifacts, target, original, patch);
    ModulePublicationReference base =
        metadataModuleReference(
            requiredObject(requiredObject(catalog, "baseCheckpoint"), "catalogCheckpoint"));
    ReopenedModulePublication basePublication = refinementBaseModules.reopen(base);
    Set<ArtifactReference> expectedUpstreams = new java.util.HashSet<>();
    basePublication
        .receipt()
        .payloadArtifacts()
        .forEach(
            descriptor ->
                expectedUpstreams.add(
                    new ArtifactReference(descriptor.artifactId(), descriptor.sha256())));
    priorPublication
        .receipt()
        .payloadArtifacts()
        .forEach(
            descriptor ->
                expectedUpstreams.add(
                    new ArtifactReference(descriptor.artifactId(), descriptor.sha256())));
    if (!expectedUpstreams.equals(
        new java.util.HashSet<>(publication.receipt().upstreamArtifacts()))) {
      throw invalid();
    }
  }

  private void verifyProtectedCatalogContinuity(
      ObjectNode catalog,
      ObjectNode prior,
      ArrayNode currentRaw,
      ObjectNode target,
      ObjectNode originalReceipt,
      ObjectNode patchReceipt) {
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
      JsonNode catalogValue = catalog.get(field);
      if (priorValue == null || catalogValue == null) {
        if (priorValue != null
            || catalogValue != null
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
      } else if (!sameCanonical(priorValue, catalogValue)) throw invalid();
    }
    ObjectNode priorMetadata = requiredObject(prior, "metadata").deepCopy();
    ObjectNode metadata = requiredObject(catalog, "metadata").deepCopy();
    metadata.remove("recordCorrectionLoop");
    metadata.remove("protectedCorrection");
    if (!sameCanonical(priorMetadata, metadata)
        || !requiredObject(catalog, "metadata").has("recordCorrectionLoop")) {
      throw invalid();
    }
    ArrayNode priorDecisions =
        prior.has("modelDecisions")
            ? requiredArray(prior, "modelDecisions")
            : JsonNodeFactory.instance.arrayNode();
    ArrayNode decisions = requiredArray(catalog, "modelDecisions");
    if (decisions.size() != priorDecisions.size() + 1) throw invalid();
    for (int index = 0; index < priorDecisions.size(); index++) {
      if (!sameCanonical(priorDecisions.get(index), decisions.get(index))) throw invalid();
    }
    ObjectNode proposal = requiredObjectNode(decisions.get(priorDecisions.size()));
    if (!"PATCH".equals(text(proposal, "kind"))
        || !text(target, "category")
            .equals(requiredObject(proposal, "target").path("targetKind").asText())
        || !text(target, "recordKey")
            .equals(requiredObject(proposal, "target").path("targetKey").asText())
        || !"CANDIDATE".equals(text(proposal, "candidateState"))
        || !"NOT_ADOPTED".equals(text(proposal, "adoptionState"))
        || !"NOT_FORMALLY_ADMITTED".equals(text(proposal, "formalState"))) {
      throw invalid();
    }
    ArrayNode priorRaw = requiredArray(prior, "rawArtifacts");
    if (currentRaw.size() != priorRaw.size() + 1) throw invalid();
    for (int index = 0; index < priorRaw.size(); index++) {
      if (!sameCanonical(priorRaw.get(index), currentRaw.get(index))) throw invalid();
    }
    ObjectNode originalRecord = null;
    String effectiveCategory =
        "links".equals(text(target, "category")) ? "relations" : text(target, "category");
    for (JsonNode value : requiredArray(prior, effectiveCategory)) {
      if (text(target, "recordKey").equals(value.path("key").asText())) {
        if (originalRecord != null) throw invalid();
        originalRecord = requiredObjectNode(value);
      }
    }
    if (originalRecord == null) {
      throw invalid();
    }
    ObjectNode originalRaw = rawArtifact(priorRaw, text(originalReceipt, "taskKey"));
    ObjectNode patchRaw = rawArtifact(currentRaw, text(patchReceipt, "taskKey"));
    if (!text(originalReceipt, "rawSha256").equals(rawUtf8Sha256(originalRaw))
        || !text(patchReceipt, "rawSha256").equals(rawUtf8Sha256(patchRaw))
        || !text(patchReceipt, "rawArtifactSha256").equals(hash(patchRaw))) {
      throw invalid();
    }
    try {
      JsonNode originalResponse =
          json.parseStrictJson(
              ImmutableBytes.copyOf(
                  text(originalRaw, "rawBytes").getBytes(StandardCharsets.UTF_8)));
      JsonNode patchResponse =
          json.parseStrictJson(
              ImmutableBytes.copyOf(text(patchRaw, "rawBytes").getBytes(StandardCharsets.UTF_8)));
      ObjectNode savedOriginal =
          exactlyOneResponseRecord(
              originalResponse, text(target, "category"), text(target, "recordKey"));
      if (!text(originalReceipt, "taskKey").equals(originalResponse.path("taskKey").asText())
          || !text(patchReceipt, "taskKey").equals(patchResponse.path("taskKey").asText())
          || !text(target, "originalPreimageSha256").equals(hash(savedOriginal))
          || !effectiveRecordContains(originalRecord, savedOriginal)
          || !sameCanonical(
              requiredObject(proposal, "patch"), requiredObjectNode(patchResponse.path("patch")))) {
        throw invalid();
      }
    } catch (RuntimeException malformed) {
      throw invalid();
    }
  }

  private static ObjectNode rawArtifact(ArrayNode rows, String taskKey) {
    ObjectNode found = null;
    for (JsonNode row : rows) {
      if (taskKey.equals(row.path("taskRef").asText())
          && "ACTUAL_MODEL_RESPONSE_CAPTURED".equals(row.path("diagnostic").asText())) {
        if (found != null) throw invalid();
        found = requiredObjectNode(row);
      }
    }
    if (found == null) throw invalid();
    return found;
  }

  private static boolean protectedPatchTaskKey(String taskKey, String stableIdentity) {
    if (taskKey == null || stableIdentity == null || !stableIdentity.matches("[0-9a-f]{64}")) {
      return false;
    }
    for (int round = 1; round <= 3; round++) {
      if (("record-correction-" + stableIdentity + "-r" + round).equals(taskKey)) return true;
    }
    return false;
  }

  private static ObjectNode exactlyOneResponseRecord(
      JsonNode response, String category, String key) {
    JsonNode values = response.path(category);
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

  private boolean effectiveRecordContains(ObjectNode effective, ObjectNode savedRecord) {
    var fields = savedRecord.fields();
    while (fields.hasNext()) {
      var field = fields.next();
      if (!sameCanonical(effective.get(field.getKey()), field.getValue())) return false;
    }
    return true;
  }

  private static String rawUtf8Sha256(ObjectNode raw) {
    return OntologyPublicationSupport.sha256Hex(
        text(raw, "rawBytes").getBytes(StandardCharsets.UTF_8));
  }

  private ArrayNode refinementRawArtifacts(
      VerifiedCanonicalPayload payload,
      ObjectNode catalog,
      ObjectNode coverage,
      boolean retainRawArtifacts,
      String schema) {
    ArrayNode rawArtifacts = JsonNodeFactory.instance.arrayNode();
    int expectedDecisionCount = refinementDecisionAddressCount(catalog);
    long[] rowCount = {0};
    int[] rawCount = {-1};
    int[] decisionCount = {-1};
    Set<String> rawIdentities = new java.util.HashSet<>();
    OntologyPublicationSupport.forEachCanonicalJsonl(
        payload.canonicalUtf8(),
        row -> {
          long rowIndex = rowCount[0]++;
          if (rowIndex == 0) {
            validateRefinementLogHeader(
                row, catalog, coverage, expectedDecisionCount, rawCount, decisionCount, schema);
            return;
          }
          if (rawCount[0] < 0 || decisionCount[0] < 0) {
            throw invalid();
          }
          if (rowIndex <= rawCount[0]) {
            requireFields(
                row,
                Set.of(
                    "schemaVersion",
                    "artifactType",
                    "recordKind",
                    "rawArtifact",
                    "rawArtifactSha256"));
            ObjectNode rawArtifact = requiredObject(row, "rawArtifact");
            if (!schema.equals(text(row, "schemaVersion"))
                || !OntologyCatalogPublisher.REFINEMENT_TYPE.equals(text(row, "artifactType"))
                || !"RAW_ARTIFACT".equals(text(row, "recordKind"))
                || !hash(rawArtifact).equals(text(row, "rawArtifactSha256"))) {
              throw invalid();
            }
            if ("ontology-refinement-log-v2".equals(schema)
                || "ontology-refinement-log-v3".equals(schema)
                || "ontology-refinement-protected-log-v1".equals(schema)) {
              requireFields(rawArtifact, Set.of("taskRef", "rawBytes", "diagnostic"));
              String taskRef = text(rawArtifact, "taskRef");
              text(rawArtifact, "rawBytes");
              String diagnostic = text(rawArtifact, "diagnostic");
              if (!rawIdentities.add(taskRef + "\u0000" + diagnostic)) throw invalid();
            }
            if (retainRawArtifacts) {
              rawArtifacts.add(rawArtifact.deepCopy());
            }
            return;
          }
          long decisionIndex = rowIndex - rawCount[0] - 1L;
          if (decisionIndex < 0 || decisionIndex >= decisionCount[0]) {
            throw invalid();
          }
          if (!sameCanonical(
              row, refinementDecisionAddressRow(catalog, Math.toIntExact(decisionIndex), schema))) {
            throw invalid();
          }
        });
    if (rowCount[0] == 0
        || rawCount[0] < 0
        || decisionCount[0] < 0
        || rowCount[0] != 1L + rawCount[0] + decisionCount[0]) {
      throw invalid();
    }
    return rawArtifacts;
  }

  private void validateRefinementLogHeader(
      ObjectNode header,
      ObjectNode catalog,
      ObjectNode coverage,
      int expectedDecisionCount,
      int[] rawCount,
      int[] decisionCount,
      String schema) {
    requireFields(header, Set.of("schemaVersion", "artifactType", "recordKind", "context"));
    if (!schema.equals(text(header, "schemaVersion"))
        || !OntologyCatalogPublisher.REFINEMENT_TYPE.equals(text(header, "artifactType"))
        || !"HEADER".equals(text(header, "recordKind"))) {
      throw invalid();
    }
    ObjectNode context = requiredObject(header, "context");
    requireFields(
        context,
        Set.of(
            "sourceBasis",
            "scope",
            "baseCheckpoint",
            "catalogSha256",
            "rawArtifactCount",
            "decisionAddressCount"));
    int declaredRawCount = nonNegativeInt(context, "rawArtifactCount");
    int declaredDecisionCount = nonNegativeInt(context, "decisionAddressCount");
    if (!sameCanonical(
            requiredObject(context, "sourceBasis"), requiredObject(catalog, "sourceBasis"))
        || !sameCanonical(requiredObject(context, "scope"), requiredObject(catalog, "scope"))
        || !sameCanonical(
            requiredObject(context, "baseCheckpoint"), requiredObject(catalog, "baseCheckpoint"))
        || !hash(catalog).equals(text(context, "catalogSha256"))
        || declaredRawCount != coverage.path("rawArtifactCount").asInt(-1)
        || declaredDecisionCount != coverage.path("decisionAddressCount").asInt(-1)
        || declaredDecisionCount != expectedDecisionCount) {
      throw invalid();
    }
    rawCount[0] = declaredRawCount;
    decisionCount[0] = declaredDecisionCount;
  }

  private void validateRefinementSourceMaps(
      VerifiedCanonicalPayload payload,
      ObjectNode catalog,
      ObjectNode coverage,
      VerifiedRefinementBase verifiedBase,
      ObjectNode scopedInput,
      String schema) {
    validateRefinementSourceMaps(payload, catalog, coverage, verifiedBase, scopedInput, schema, false);
  }

  private void validateRefinementSourceMaps(
      VerifiedCanonicalPayload payload, ObjectNode catalog, ObjectNode coverage,
      VerifiedRefinementBase verifiedBase, ObjectNode scopedInput, String schema, boolean readingV8) {
    Map<String, String> canonicalMaps = new LinkedHashMap<>();
    Map<String, ObjectNode> scopedBaseMaps = new LinkedHashMap<>();
    if (scopedInput != null) {
      for (JsonNode node : scopedInput.withArray("sourceMaps")) {
        ObjectNode entry = (ObjectNode) node;
        String ref = text(entry, "ref");
        ObjectNode value = requiredObject(entry, "value");
        if (canonicalMaps.putIfAbsent(ref, hash(value)) != null) throw invalid();
        scopedBaseMaps.put(ref, value);
      }
    } else {
      canonicalMaps.putAll(verifiedBase.canonicalSourceMapDigests());
    }
    java.util.LinkedHashSet<String> refs = new java.util.LinkedHashSet<>();
    long[] rowCount = {0};
    int[] sourceMapCount = {-1};
    int expectedCoverageCount = nonNegativeInt(requiredObject(coverage, "counts"), "sourceMaps");
    OntologyPublicationSupport.forEachCanonicalJsonl(
        payload.canonicalUtf8(),
        row -> {
          long rowIndex = rowCount[0]++;
          if (rowIndex == 0) {
            validateRefinementSourceMapHeader(
                row, catalog, expectedCoverageCount, sourceMapCount, schema);
            return;
          }
          requireFields(
              row,
              scopedInput != null
                  ? Set.of(
                      "schemaVersion",
                      "artifactType",
                      "recordKind",
                      "ref",
                      "value",
                      "valueSha256",
                      "verificationState")
                  : Set.of(
                      "schemaVersion",
                      "artifactType",
                      "recordKind",
                      "ref",
                      "value",
                      "valueSha256"));
          ObjectNode value = requiredObject(row, "value");
          String ref = text(row, "ref");
          String valueHash = hash(value);
          boolean readingEvidence = readingV8 && ref.startsWith("refinement-reading:");
          boolean verifiedViewIndex =
              "ontology-refinement-source-map-v3".equals(schema)
                  && "business-view:verified-evidence".equals(ref);
          if (verifiedViewIndex)
            reconstructBusinessView(requiredObject(catalog, "derivedView"), value);
          if (!schema.equals(text(row, "schemaVersion"))
              || !OntologyCatalogPublisher.SOURCE_MAP_TYPE.equals(text(row, "artifactType"))
              || !"SOURCE_MAP".equals(text(row, "recordKind"))
              || !valueHash.equals(text(row, "valueSha256"))
              || (scopedInput == null
                  && canonicalMaps.containsKey(ref)
                  && !canonicalMaps.get(ref).equals(valueHash))
              || (scopedInput != null
                  && (ref.equals("canonical-source-map") || ref.startsWith("canonical-outcome:"))
                  && !canonicalMaps.containsKey(ref))
              || (scopedInput != null
                  && scopedBaseMaps.containsKey(ref)
                  && !sameCanonical(scopedBaseMaps.get(ref), value))
              || (scopedInput != null
                  && !(readingEvidence
                          ? "REQUIRES_READING_VERIFICATION"
                          : verifiedViewIndex
                          ? "MATCHES_VERIFIED_DERIVED_VIEW"
                          : sameCanonical(scopedBaseMaps.get(ref), value)
                              ? "MATCHES_REOPENED_BASE"
                              : "UNVERIFIED")
                      .equals(text(row, "verificationState")))
              || !refs.add(ref)) {
            throw invalid();
          }
        });
    if (rowCount[0] == 0
        || sourceMapCount[0] < 0
        || rowCount[0] - 1L != sourceMapCount[0]
        || rowCount[0] - 1L != expectedCoverageCount
        || ("ontology-refinement-source-map-v3".equals(schema)
            && !refs.contains("business-view:verified-evidence"))
        || !refs.containsAll(canonicalMaps.keySet())) {
      throw invalid();
    }
  }

  private void validateSourceBoundReadingEvidence(
      VerifiedCanonicalPayload sourceMapPayload, ObjectNode catalog, ObjectNode input,
      ArrayNode rawArtifacts, List<ObjectNode> isolatedTrace) {
    if (sourceTextReader == null || input == null) throw invalid();
    SelectedSourceBasis basis = OntologyPublicationSupport.metadataValue(
        requiredObject(input, "sourceBasis"), SelectedSourceBasis.class);
    if (basis.kind() != SelectedSourceBasis.Kind.PREPARED_V1 || basis.preparedSource() == null)
      throw invalid();
    var texts = sourceTextReader.reopen(
        new org.sourceanalysis.app.analysis.inventory.VerifiedSourceInventoryReference(
            basis.preparedSource().publication()));
    ObjectNode base = requiredObject(input, "baseCheckpoint");
    ModulePublicationReference reference = metadataModuleReference(requiredObject(base, "catalogCheckpoint"));
    var parentReader = scopedCheckpointReader(refinementBaseModules);
    if (!"ontology-refinement-scoped-base-v2".equals(text(base, "schemaVersion"))) throw invalid();
    var parent = parentReader.reopenScopedCatalog(reference, basis);
    OntologyVerifiedScopedSelection selection = parent.verifiedScopedSelection();
    List<OntologyUsePublishedOutcome> outcomes = parent.publishedOutcomes();
    OntologyRefinementInput typedInput = OntologyRefinementInput.reopen(input);
    List<OntologyRefinementInput.ReadingResult> readings = new ArrayList<>();
    Map<Integer, OntologyRefinementInput.ReadingResult> orderedReadings = new java.util.TreeMap<>();
    String[] evidenceVersion = {null};
    Set<String> keys = new java.util.LinkedHashSet<>();
    OntologyPublicationSupport.forEachCanonicalJsonl(sourceMapPayload.canonicalUtf8(), row -> {
      String ref = row.path("ref").asText();
      if (!ref.startsWith("refinement-reading:")) return;
      ObjectNode value = requiredObject(row, "value");
      String version = text(value, "schemaVersion");
      boolean ordered = "ontology-refinement-reading-evidence-v2".equals(version);
      if (!ordered && !"ontology-refinement-reading-evidence-v1".equals(version)) throw invalid();
      if (evidenceVersion[0] != null && !evidenceVersion[0].equals(version)) throw invalid();
      evidenceVersion[0] = version;
      requireFields(value, ordered
          ? Set.of("schemaVersion", "taskKey", "sequence", "actualInput", "readingResult", "rawSha256")
          : Set.of("schemaVersion", "taskKey", "actualInput", "readingResult", "rawSha256"));
      String key = text(value, "taskKey");
      if (!ref.equals("refinement-reading:" + key) || !keys.add(key)
          || typedInput.scope().taskRefs().contains(key)) throw invalid();
      ObjectNode actual = requiredObject(value, "actualInput");
      ObjectNode reading = requiredObject(value, "readingResult");
      var result = OntologyRefinementInput.ReadingResult.reopen(reading);
      ObjectNode metadata = requiredObject(reading, "metadata");
      ObjectNode sourceMap = requiredObject(metadata, "sourceMap");
      ObjectNode task = requiredObject(metadata, "frozenTask");
      if (!key.equals(text(reading, "taskKey")) || !key.equals(text(task, "taskKey"))
          || !"BUILD".equals(text(task, "kind"))
          || !task.equals(requiredObject(sourceMap, "refinementTask"))) throw invalid();
      for (JsonNode taskRef : task.withArray("scopeTaskRefs"))
        if (!taskRef.isTextual() || !typedInput.scope().taskRefs().contains(taskRef.textValue()))
          throw invalid();
      for (JsonNode candidate : task.withArray("candidateMenu")) {
        String taskRef = candidate.path("taskRef").asText();
        if (!(candidate instanceof ObjectNode candidateObject)
            || !OntologyRefinementInput.matchesCanonicalCandidate(
                typedInput.canonicalCandidateMenu(List.of(taskRef)), candidateObject)) throw invalid();
      }
      ObjectNode slots = requiredObject(actual, "targetSlots");
      if (!slots.equals(requiredObject(sourceMap, "targetSlots")) || slots.isEmpty()) throw invalid();
      for (var it = slots.fields(); it.hasNext(); ) {
        var entry = it.next();
        if (entry.getKey().isBlank() || !(entry.getValue() instanceof ObjectNode slot)) throw invalid();
        requireFields(slot, Set.of("targetRef", "facet", "requestedKinds", "sourceRoles"));
        boolean found = false;
        for (JsonNode candidate : task.withArray("candidateMenu")) {
          JsonNode facets = candidate.path("sourceFacets");
          if (facets.isArray() && facets.size() == 1 && facets.get(0).equals(slot.path("targetRef"))
              && candidate.path("record").equals(slot.path("facet"))) {
            if (found) throw invalid();
            found = true;
          }
        }
        if (!found) throw invalid();
      }
      String sourceTask = null;
      ObjectNode menu = null;
      for (JsonNode source : task.withArray("sourceMenu")) {
        String current = source.path("sourceTaskRef").asText();
        if (sourceTask == null) {
          sourceTask = current;
          if (!selection.stageTaskRefs().contains(current)) throw invalid();
          var matching = outcomes.stream().filter(outcome -> current.equals(outcome.taskRef())).toList();
          if (matching.size() != 1) throw invalid();
          menu = org.sourceanalysis.app.analysis.knowledge.OntologyRefinementSourceMenu.compile(
              reference, basis, selection, matching.get(0), current,
              OntologyPublicationSupport.sourceKeyFor(basis), texts);
          if (!text(sourceMap, "sourceMenuReceiptSha256").equals(text(menu, "sourceMenuReceiptSha256")))
            throw invalid();
        }
        if (!current.equals(sourceTask)) throw invalid();
        ObjectNode item = null;
        for (JsonNode node : menu.withArray("items")) {
          boolean match = true;
          for (String field : List.of("shortKey", "sourceTaskRef", "sourceKey", "sourceRef", "blockRef"))
            if (!source.path(field).equals(node.path(field))) match = false;
          if (match) { if (item != null) throw invalid(); item = (ObjectNode) node; }
        }
        if (item == null) throw invalid();
        ObjectNode locator = null;
        for (JsonNode node : sourceMap.withArray("sourceLocators"))
          if (source.path("sourceRef").equals(node.path("unitRef"))) {
            if (locator != null) throw invalid();
            locator = (ObjectNode) node;
          }
        ObjectNode physical = requiredObject(item, "physical");
        if (locator == null || !physical.path("path").equals(locator.path("path"))
            || !physical.path("sha256").equals(locator.path("sha256"))
            || !physical.path("range").equals(locator.path("range"))) throw invalid();
      }
      if (sourceTask == null) throw invalid();
      org.sourceanalysis.app.analysis.knowledge.OntologyRefinementMaterial.verifyScopedFastFrozenSourceRecipe(
          actual, sourceMap, task, texts);
      var prepared = org.sourceanalysis.app.analysis.knowledge.OntologyRefinementMaterial.prepareScopedFastV2(
          actual, sourceMap, new OntologyRefinementInput.Task(task, actual, sourceMap));
      ObjectNode request = requiredObject(reading, "request");
      try {
        if (!java.util.Arrays.equals(java.util.Base64.getDecoder().decode(text(request, "inputBase64")),
                prepared.request().untrustedInputJson().copyToByteArray())
            || !java.util.Arrays.equals(java.util.Base64.getDecoder().decode(text(request, "schemaBase64")),
                prepared.request().outputJsonSchema().copyToByteArray())
            || !text(request, "systemInstructions").equals(prepared.request().systemInstructions())
            || !key.equals(text(request, "taskId")) || !"BUILD".equals(text(request, "taskKind"))
            || request.path("maxOutputBytes").asLong(-1) != prepared.request().maxOutputBytes()
            || request.path("presentedUtf8Bytes").asLong(-1) != prepared.presentedUtf8Bytes()
            || !prepared.sourceMap().equals(sourceMap)) throw invalid();
      } catch (IllegalArgumentException malformed) { throw invalid(); }
      JsonNode rawSha = value.get("rawSha256");
      ObjectNode raw = null;
      for (JsonNode item : rawArtifacts)
        if (key.equals(item.path("taskRef").asText())
            && "ACTUAL_MODEL_RESPONSE_CAPTURED".equals(item.path("diagnostic").asText())) {
          if (raw != null) throw invalid();
          raw = (ObjectNode) item;
        }
      if (raw == null) {
        if (rawSha == null || !rawSha.isNull() || !reading.path("response").isNull()) throw invalid();
      } else {
        byte[] bytes = text(raw, "rawBytes").getBytes(StandardCharsets.UTF_8);
        if (!rawSha.isTextual() || !OntologyPublicationSupport.sha256Hex(bytes).equals(rawSha.textValue()))
          throw invalid();
        if (!metadata.path("requestStarted").asBoolean(false)
            || !metadata.path("requestEnded").asBoolean(false)
            || !"COMPLETE".equals(metadata.path("rawCaptureStatus").asText())
            || !"COMPLETE".equals(reading.path("rawResponse").path("status").asText())
            || reading.path("rawResponse").path("actualBytes").asLong(-1) != bytes.length)
          throw invalid();
        if (reading.path("response").isObject()) {
          JsonNode parsed = json.parseStrictJson(ImmutableBytes.copyOf(bytes));
          if (!parsed.equals(reading.path("response"))) throw invalid();
        }
      }
      if (ordered) {
        JsonNode sequence = value.get("sequence");
        if (sequence == null || !sequence.isIntegralNumber() || !sequence.canConvertToInt()
            || sequence.intValue() < 0 || orderedReadings.putIfAbsent(sequence.intValue(), result) != null)
          throw invalid();
      } else readings.add(result);
    });
    if (!orderedReadings.isEmpty()) {
      for (int index = 0; index < orderedReadings.size(); index++) {
        OntologyRefinementInput.ReadingResult result = orderedReadings.get(index);
        if (result == null) throw invalid();
        readings.add(result);
      }
    }
    if (readings.isEmpty()) throw invalid();
    ObjectNode replay = (isolatedTrace == null
        ? org.sourceanalysis.app.analysis.knowledge.OntologyRefinementOverlay.apply(typedInput, readings)
        : org.sourceanalysis.app.analysis.knowledge.OntologyRefinementOverlay.applyWithIsolatedTrace(
            typedInput, readings, isolatedTrace)).toJson();
    replay.remove("rawArtifacts");
    if (!sameV2ReadingReplay(replay, catalog)) throw invalid();
  }

  private VerifiedBusinessViewLineage privateBusinessView(
      ModulePublicationReference checkpoint,
      VerifiedCanonicalPayload sourceMap,
      ObjectNode publicView) {
    ObjectNode[] lineage = {null};
    OntologyPublicationSupport.forEachCanonicalJsonl(
        sourceMap.canonicalUtf8(),
        row -> {
          if ("business-view:verified-evidence".equals(row.path("ref").asText())) {
            if (lineage[0] != null) throw invalid();
            lineage[0] = requiredObject(row, "value");
          }
        });
    if (lineage[0] == null) throw invalid();
    ObjectNode reconstructed = reconstructBusinessView(publicView, lineage[0]);
    return new VerifiedBusinessViewLineage(
        checkpoint, reconstructed, requiredObject(lineage[0], "reviewedViewPlan"));
  }

  private ObjectNode reconstructBusinessView(ObjectNode publicView, ObjectNode lineage) {
    requireFields(lineage, Set.of("schemaVersion", "internalDerived", "reviewedViewPlan"));
    if (!"ontology-business-view-private-lineage-v1".equals(text(lineage, "schemaVersion"))
        || !lineage.path("internalDerived").isObject()
        || !"ontology-reviewed-view-plan-v1"
            .equals(lineage.path("reviewedViewPlan").path("schemaVersion").asText())) {
      throw invalid();
    }
    ObjectNode reconstructed = requiredObject(lineage, "internalDerived").deepCopy();
    if (!sameCanonical(OntologyCatalogPublisher.publicBusinessView(reconstructed), publicView))
      throw invalid();
    return reconstructed;
  }

  private void validateRefinementSourceMapHeader(
      ObjectNode header,
      ObjectNode catalog,
      int expectedCoverageCount,
      int[] sourceMapCount,
      String schema) {
    requireFields(header, Set.of("schemaVersion", "artifactType", "recordKind", "context"));
    if (!schema.equals(text(header, "schemaVersion"))
        || !OntologyCatalogPublisher.SOURCE_MAP_TYPE.equals(text(header, "artifactType"))
        || !"HEADER".equals(text(header, "recordKind"))) {
      throw invalid();
    }
    ObjectNode context = requiredObject(header, "context");
    requireFields(context, Set.of("sourceBasis", "scope", "baseCheckpoint", "sourceMapCount"));
    int declaredSourceMapCount = nonNegativeInt(context, "sourceMapCount");
    if (!sameCanonical(
            requiredObject(context, "sourceBasis"), requiredObject(catalog, "sourceBasis"))
        || !sameCanonical(requiredObject(context, "scope"), requiredObject(catalog, "scope"))
        || !sameCanonical(
            requiredObject(context, "baseCheckpoint"), requiredObject(catalog, "baseCheckpoint"))
        || declaredSourceMapCount != expectedCoverageCount) {
      throw invalid();
    }
    sourceMapCount[0] = declaredSourceMapCount;
  }

  private static int refinementDecisionAddressCount(ObjectNode catalog) {
    long count = 0;
    for (String arrayName : List.of("decisions", "agentDecisions", "modelDecisions")) {
      JsonNode node = catalog.get(arrayName);
      if (node == null) continue;
      if (!(node instanceof ArrayNode decisions)) throw invalid();
      count += decisions.size();
      if (count > Integer.MAX_VALUE) throw invalid();
    }
    return (int) count;
  }

  private static ObjectNode refinementDecisionAddressRow(
      ObjectNode catalog, int addressIndex, String schema) {
    if (addressIndex < 0) throw invalid();
    int remaining = addressIndex;
    for (String arrayName : List.of("decisions", "agentDecisions", "modelDecisions")) {
      JsonNode node = catalog.get(arrayName);
      if (node == null) continue;
      if (!(node instanceof ArrayNode decisions)) throw invalid();
      if (remaining >= decisions.size()) {
        remaining -= decisions.size();
        continue;
      }
      ObjectNode row = JsonNodeFactory.instance.objectNode();
      row.put("schemaVersion", schema);
      row.put("artifactType", OntologyCatalogPublisher.REFINEMENT_TYPE);
      row.put("recordKind", "DECISION_ADDRESS");
      row.put("array", arrayName);
      row.put("index", remaining);
      row.put("decisionSha256", hashStatic(decisions.get(remaining)));
      return row;
    }
    throw invalid();
  }

  private static void validateRefinementScope(ObjectNode scope) {
    requireFields(scope, Set.of("fingerprint", "taskRefs"));
    new OntologyRefinementInput.Scope(text(scope, "fingerprint"), distinctTexts(scope, "taskRefs"));
  }

  private static void validateRefinementBudget(ObjectNode budget) {
    requireFields(budget, Set.of("planId", "maxStarts", "maxConcurrency", "usedStarts"));
    new OntologyRefinementInput.Budget(
        text(budget, "planId"),
        positiveInt(budget, "maxStarts"),
        positiveInt(budget, "maxConcurrency"),
        nonNegativeInt(budget, "usedStarts"));
  }

  private static List<String> distinctTexts(ObjectNode value, String field) {
    JsonNode node = value.get(field);
    if (!(node instanceof ArrayNode values) || values.isEmpty()) throw invalid();
    java.util.LinkedHashSet<String> seen = new java.util.LinkedHashSet<>();
    for (JsonNode item : values) {
      if (!item.isTextual() || item.textValue().isBlank() || !seen.add(item.textValue())) {
        throw invalid();
      }
    }
    return List.copyOf(seen);
  }

  private static int positiveInt(ObjectNode value, String field) {
    int result = nonNegativeInt(value, field);
    if (result < 1) throw invalid();
    return result;
  }

  private static int nonNegativeInt(ObjectNode value, String field) {
    JsonNode node = value.get(field);
    if (node == null || !node.isInt() || node.intValue() < 0) throw invalid();
    return node.intValue();
  }

  private boolean sameCanonical(JsonNode left, JsonNode right) {
    return left != null
        && right != null
        && json.encodeCanonical(left).equals(json.encodeCanonical(right));
  }

  boolean sameV2ReadingReplay(JsonNode replay, JsonNode saved) {
    if (!(replay instanceof ObjectNode actual) || !(saved instanceof ObjectNode expected)
        || actual.size() != expected.size()) return false;
    Set<String> candidateArrays = Set.of(
        "objects", "detailLines", "relations", "actions", "rules", "measures", "metrics",
        "dimensions", "effects", "processes");
    for (var fields = actual.fields(); fields.hasNext(); ) {
      var field = fields.next();
      JsonNode other = expected.get(field.getKey());
      if (other == null) return false;
      if (candidateArrays.contains(field.getKey())
          && field.getValue() instanceof ArrayNode left && other instanceof ArrayNode right) {
        if (left.size() != right.size()) return false;
        for (int i = 0; i < left.size(); i++) {
          JsonNode a = left.get(i), b = right.get(i);
          if (a instanceof ObjectNode candidate && b instanceof ObjectNode savedCandidate
              && candidate.path("candidate").isBoolean()
              && candidate.path("candidate").booleanValue()
              && savedCandidate.path("candidate").isBoolean()
              && savedCandidate.path("candidate").booleanValue()
              && "CANDIDATE".equals(candidate.path("candidateState").asText())
              && "CANDIDATE".equals(savedCandidate.path("candidateState").asText())
              && "NOT_ADOPTED".equals(candidate.path("adoptionState").asText())
              && "NOT_ADOPTED".equals(savedCandidate.path("adoptionState").asText())
              && candidate.path("adopted").isBoolean()
              && !candidate.path("adopted").booleanValue()
              && savedCandidate.path("adopted").isBoolean()
              && !savedCandidate.path("adopted").booleanValue()) {
            if (!sameCandidateReplay(candidate, savedCandidate)) return false;
          } else if (!sameCanonical(a, b)) return false;
        }
      } else if (!sameCanonical(field.getValue(), other)) return false;
    }
    return true;
  }

  private boolean sameCandidateReplay(ObjectNode actual, ObjectNode expected) {
    if (actual.size() != expected.size()) return false;
    for (var fields = actual.fields(); fields.hasNext(); ) {
      var field = fields.next();
      JsonNode other = expected.get(field.getKey());
      if (other == null) return false;
      if ("sourceReview".equals(field.getKey())
          && field.getValue() instanceof ObjectNode left && other instanceof ObjectNode right) {
        if (!sameSourceReviewReplay(left, right)) return false;
      } else if (!sameCanonical(field.getValue(), other)) return false;
    }
    return true;
  }

  private boolean sameSourceReviewReplay(ObjectNode actual, ObjectNode expected) {
    if (actual.size() != expected.size()) return false;
    for (var fields = actual.fields(); fields.hasNext(); ) {
      var field = fields.next();
      JsonNode other = expected.get(field.getKey());
      if (other == null) return false;
      if ("receipts".equals(field.getKey())
          && field.getValue() instanceof ArrayNode left && other instanceof ArrayNode right) {
        if (left.size() != right.size()) return false;
        for (int i = 0; i < left.size(); i++) {
          if (!(left.get(i) instanceof ObjectNode a) || !(right.get(i) instanceof ObjectNode b)
              || !sameSourceReceiptReplay(a, b)) return false;
        }
      } else if (!sameCanonical(field.getValue(), other)) return false;
    }
    return true;
  }

  private boolean sameSourceReceiptReplay(ObjectNode actual, ObjectNode expected) {
    if (actual.size() != expected.size()) return false;
    for (var fields = actual.fields(); fields.hasNext(); ) {
      var field = fields.next();
      JsonNode other = expected.get(field.getKey());
      if (other == null) return false;
      if ("location".equals(field.getKey())
          && field.getValue() instanceof ObjectNode left && other instanceof ObjectNode right) {
        if (!sameSourceLocationReplay(left, right)) return false;
      } else if (!sameCanonical(field.getValue(), other)) return false;
    }
    return true;
  }

  private boolean sameSourceLocationReplay(ObjectNode actual, ObjectNode expected) {
    if (actual.size() != expected.size()) return false;
    Set<String> orderedFields = Set.of("blockRef", "sourceRefs", "blockRefs", "registeredHints");
    for (var fields = actual.fields(); fields.hasNext(); ) {
      var field = fields.next();
      JsonNode other = expected.get(field.getKey());
      if (other == null || (!orderedFields.contains(field.getKey())
          && !sameCanonical(field.getValue(), other))) return false;
    }
    Map<String, List<String>> left = validLocationRegistrations(actual);
    Map<String, List<String>> right = validLocationRegistrations(expected);
    return left != null && left.equals(right);
  }

  private static Map<String, List<String>> validLocationRegistrations(ObjectNode location) {
    if (!(location.get("sourceRefs") instanceof ArrayNode sources)
        || !(location.get("blockRefs") instanceof ArrayNode blocks)
        || !(location.get("registeredHints") instanceof ArrayNode hints)
        || !location.path("blockRef").isTextual() || hints.isEmpty()) return null;
    Set<String> hintSet = new java.util.LinkedHashSet<>();
    for (JsonNode hint : hints)
      if (!hint.isTextual() || hint.textValue().isBlank() || !hintSet.add(hint.textValue())) return null;
    Map<String, List<String>> pairs = new LinkedHashMap<>();
    for (JsonNode source : sources) {
      if (!source.isTextual() || source.textValue().isBlank()) return null;
      for (JsonNode block : blocks) {
        if (!block.isTextual() || block.textValue().isBlank()) return null;
        String hint = source.textValue() + "#" + block.textValue();
        if (hintSet.contains(hint)
            && pairs.putIfAbsent(hint, List.of(source.textValue(), block.textValue())) != null)
          return null;
      }
    }
    if (pairs.size() != hintSet.size()) return null;
    Set<String> sourceOrder = new java.util.LinkedHashSet<>();
    Set<String> blockOrder = new java.util.LinkedHashSet<>();
    for (JsonNode hint : hints) {
      List<String> pair = pairs.get(hint.textValue());
      if (pair == null) return null;
      sourceOrder.add(pair.get(0));
      blockOrder.add(pair.get(1));
    }
    if (sources.size() != sourceOrder.size() || blocks.size() != blockOrder.size()) return null;
    int index = 0;
    for (String source : sourceOrder) if (!source.equals(sources.get(index++).textValue())) return null;
    index = 0;
    for (String block : blockOrder) if (!block.equals(blocks.get(index++).textValue())) return null;
    if (!location.path("blockRef").textValue().equals(blocks.get(0).textValue())) return null;
    JsonNode originalHint = location.get("originalHint");
    if (originalHint != null && (!originalHint.isTextual() || !hintSet.contains(originalHint.textValue()))) return null;
    return pairs;
  }

  private static String hashStatic(JsonNode value) {
    return OntologyPublicationSupport.sha256Hex(
        new CanonicalJsonCodec().encodeCanonical(value).copyToByteArray());
  }

  private ArtifactView readLegacyEntityCatalog(
      AnalysisRunId runId,
      ModulePublicationReference checkpoint,
      BusinessOutputArtifactKey key,
      int maxBytes,
      ReopenedModulePublication publication) {
    if (!"v1".equals(publication.receipt().moduleVersion())) throw invalid();
    Map<String, VerifiedCanonicalPayload> payloads = payloads(publication.payloads());
    VerifiedCanonicalPayload catalogPayload =
        require(
            payloads,
            OntologyCatalogPublisher.CATALOG_FILE,
            OntologyCatalogPublisher.CATALOG_TYPE,
            OntologyCatalogPublisher.CATALOG_SCHEMA,
            CanonicalMediaType.APPLICATION_JSON);
    ObjectNode catalogDocument = object(catalogPayload.canonicalUtf8());
    requireEnvelope(
        catalogDocument,
        catalogPayload,
        OntologyCatalogPublisher.CATALOG_SCHEMA,
        OntologyCatalogPublisher.CATALOG_TYPE);
    ObjectNode catalogRecord = catalogDocument.deepCopy();
    catalogRecord.remove("artifactType");
    catalogRecord.remove("artifactId");
    ObjectNode catalog = new OntologyCatalogCodec().decode(json.encodeCanonical(catalogRecord));
    VerifiedCanonicalPayload coveragePayload =
        require(
            payloads,
            OntologyCatalogPublisher.COVERAGE_FILE,
            OntologyCatalogPublisher.COVERAGE_TYPE,
            OntologyCatalogPublisher.COVERAGE_SCHEMA,
            CanonicalMediaType.APPLICATION_JSON);
    VerifiedCanonicalPayload admissionPayload =
        require(
            payloads,
            OntologyCatalogPublisher.ADMISSION_FILE,
            OntologyCatalogPublisher.ADMISSION_TYPE,
            OntologyCatalogPublisher.ADMISSION_SCHEMA,
            CanonicalMediaType.APPLICATION_JSON);
    ObjectNode coverage = object(coveragePayload.canonicalUtf8());
    ObjectNode admissionDocument = object(admissionPayload.canonicalUtf8());
    requireEnvelope(
        coverage,
        coveragePayload,
        OntologyCatalogPublisher.COVERAGE_SCHEMA,
        OntologyCatalogPublisher.COVERAGE_TYPE);
    requireEnvelope(
        admissionDocument,
        admissionPayload,
        OntologyCatalogPublisher.ADMISSION_SCHEMA,
        OntologyCatalogPublisher.ADMISSION_TYPE);
    validateCoverage(coverage);
    validateAdmission(catalog, coverage, admissionDocument);
    validateJsonl(
        require(
            payloads,
            OntologyCatalogPublisher.PAIR_RESULTS_FILE,
            OntologyCatalogPublisher.PAIR_RESULTS_TYPE,
            OntologyCatalogPublisher.ROUND_SCHEMA,
            CanonicalMediaType.APPLICATION_X_NDJSON),
        "OUTCOME");
    validateJsonl(
        require(
            payloads,
            OntologyCatalogPublisher.SOURCE_MAP_FILE,
            OntologyCatalogPublisher.SOURCE_MAP_TYPE,
            OntologyCatalogPublisher.SOURCE_MAP_SCHEMA,
            CanonicalMediaType.APPLICATION_X_NDJSON),
        "SOURCE_MAP");

    String schema;
    String media;
    String body;
    ArtifactReference reference;
    if (key == BusinessOutputArtifactKey.ONTOLOGY_VIEW_MARKDOWN
        || key == BusinessOutputArtifactKey.ONTOLOGY_VIEW_HTML) {
      ObjectNode admission = (ObjectNode) admissionDocument.get("admission");
      OntologyCatalogRenderer renderer = new OntologyCatalogRenderer();
      boolean html = key == BusinessOutputArtifactKey.ONTOLOGY_VIEW_HTML;
      body = html ? renderer.html(catalog, admission) : renderer.markdown(catalog, admission);
      schema = html ? "ontology-view-html-v1" : "ontology-view-markdown-v1";
      media = html ? "text/html" : "text/markdown";
      reference = reference(catalogPayload);
    } else {
      VerifiedCanonicalPayload selected =
          switch (key) {
            case ONTOLOGY_CATALOG -> catalogPayload;
            case ONTOLOGY_COVERAGE -> coveragePayload;
            case ONTOLOGY_SOURCE_MAP -> payloads.get(OntologyCatalogPublisher.SOURCE_MAP_FILE);
            case ONTOLOGY_ADMISSION -> admissionPayload;
            default -> throw invalid();
          };
      body = new String(selected.canonicalUtf8().copyToByteArray(), StandardCharsets.UTF_8);
      schema = selected.descriptor().schemaVersion();
      media = selected.descriptor().mediaType().wireValue();
      reference = reference(selected);
    }
    if (body.getBytes(StandardCharsets.UTF_8).length > maxBytes) throw invalid();
    return new ArtifactView(runId, key, reference, schema, media, body);
  }

  /**
   * Reopens the P09 compact artifacts and the pinned LOCAL checkpoint before deriving one P10 view.
   * Raw artifact keys always return their canonical P09 bytes; only the two view keys use the
   * finite consumer.
   */
  private ArtifactView readUse(
      AnalysisRunId runId,
      ModulePublicationReference checkpoint,
      BusinessOutputArtifactKey key,
      int maxBytes,
      ReopenedModulePublication publication) {
    if (steps == null || !"v2".equals(publication.receipt().moduleVersion())) throw invalid();
    UseValues values = reopenUseValues(publication);
    OntologyUseCatalogView view =
        new OntologyCatalogConsolidator()
            .consolidateUses(
                values.first(),
                values.first().manifest(),
                values.pairOutcomes(),
                values.catalog(),
                values.admission());

    String schema;
    String media;
    String body;
    ArtifactReference reference;
    if (key == BusinessOutputArtifactKey.ONTOLOGY_VIEW_MARKDOWN
        || key == BusinessOutputArtifactKey.ONTOLOGY_VIEW_HTML) {
      OntologyCatalogRenderer renderer = new OntologyCatalogRenderer();
      boolean html = key == BusinessOutputArtifactKey.ONTOLOGY_VIEW_HTML;
      body = html ? renderer.htmlUse(view) : renderer.markdownUse(view);
      schema = html ? "ontology-view-html-v1" : "ontology-view-markdown-v1";
      media = html ? "text/html" : "text/markdown";
      // A derived view has no invented artifact: its reference truthfully names the catalog input.
      reference = reference(values.catalogPayload());
    } else {
      VerifiedCanonicalPayload selected =
          switch (key) {
            case ONTOLOGY_CATALOG -> values.catalogPayload();
            case ONTOLOGY_COVERAGE -> values.coveragePayload();
            case ONTOLOGY_SOURCE_MAP -> values.sourceMapPayload();
            case ONTOLOGY_ADMISSION -> values.admissionPayload();
            default -> throw invalid();
          };
      body = new String(selected.canonicalUtf8().copyToByteArray(), StandardCharsets.UTF_8);
      schema = selected.descriptor().schemaVersion();
      media = selected.descriptor().mediaType().wireValue();
      reference = reference(selected);
    }
    if (body.getBytes(StandardCharsets.UTF_8).length > maxBytes) throw invalid();
    return new ArtifactView(runId, key, reference, schema, media, body);
  }

  /** Reuses the exact v2 five-payload reopening checks for views and refinement-base reading. */
  private UseValues reopenUseValues(ReopenedModulePublication publication) {
    if (steps == null || !"v2".equals(publication.receipt().moduleVersion())) throw invalid();
    Map<String, VerifiedCanonicalPayload> payloads = payloads(publication.payloads());
    VerifiedCanonicalPayload catalogPayload =
        require(
            payloads,
            OntologyCatalogPublisher.CATALOG_FILE,
            OntologyCatalogPublisher.CATALOG_TYPE,
            "ontology-use-catalog-v1",
            CanonicalMediaType.APPLICATION_JSON);
    VerifiedCanonicalPayload coveragePayload =
        require(
            payloads,
            OntologyCatalogPublisher.COVERAGE_FILE,
            OntologyCatalogPublisher.COVERAGE_TYPE,
            OntologyPublicationSupport.USE_COVERAGE_SCHEMA,
            CanonicalMediaType.APPLICATION_JSON);
    VerifiedCanonicalPayload admissionPayload =
        require(
            payloads,
            OntologyCatalogPublisher.ADMISSION_FILE,
            OntologyCatalogPublisher.ADMISSION_TYPE,
            "ontology-use-admission-v1",
            CanonicalMediaType.APPLICATION_JSON);
    VerifiedCanonicalPayload pairPayload =
        require(
            payloads,
            OntologyCatalogPublisher.PAIR_RESULTS_FILE,
            OntologyCatalogPublisher.PAIR_RESULTS_TYPE,
            OntologyPublicationSupport.USE_RESULTS_SCHEMA,
            CanonicalMediaType.APPLICATION_X_NDJSON);
    VerifiedCanonicalPayload sourceMapPayload =
        require(
            payloads,
            OntologyCatalogPublisher.SOURCE_MAP_FILE,
            OntologyCatalogPublisher.SOURCE_MAP_TYPE,
            "ontology-use-source-map-v1",
            CanonicalMediaType.APPLICATION_X_NDJSON);

    ObjectNode catalogDocument = object(catalogPayload.canonicalUtf8());
    ObjectNode coverageDocument = object(coveragePayload.canonicalUtf8());
    ObjectNode admissionDocument = object(admissionPayload.canonicalUtf8());
    requireEnvelope(
        catalogDocument,
        catalogPayload,
        "ontology-use-catalog-v1",
        OntologyCatalogPublisher.CATALOG_TYPE);
    requireEnvelope(
        coverageDocument,
        coveragePayload,
        OntologyPublicationSupport.USE_COVERAGE_SCHEMA,
        OntologyCatalogPublisher.COVERAGE_TYPE);
    requireEnvelope(
        admissionDocument,
        admissionPayload,
        "ontology-use-admission-v1",
        OntologyCatalogPublisher.ADMISSION_TYPE);

    ObjectNode catalogRecord = withoutEnvelope(catalogDocument);
    ObjectNode catalog = new OntologyCatalogCodec().decodeUse(json.encodeCanonical(catalogRecord));
    ObjectNode coverage = withoutEnvelope(coverageDocument);
    ObjectNode admission = withoutEnvelope(admissionDocument);
    ModulePublicationReference firstReference =
        metadataModuleReference(requiredObject(catalog, "firstCheckpoint"));
    SelectedSourceBasis sourceBasis =
        OntologyPublicationSupport.metadataValue(
            requiredObject(coverage, "sourceBasis"), SelectedSourceBasis.class);
    OntologyUseCheckpoint first =
        scopedCheckpointReader(modules).reopenUses(firstReference, sourceBasis);
    validateUseCoverage(coverage, catalog, first, publication);

    SourceMaps sourceMaps = useSourceMaps(sourceMapPayload, first.manifest(), firstReference);
    List<OntologyUsePublishedOutcome> pairOutcomes =
        usePairOutcomes(pairPayload, first.manifest(), sourceMaps.byTask(), coverage);
    return new UseValues(
        catalogPayload,
        coveragePayload,
        admissionPayload,
        sourceMapPayload,
        catalog,
        admission,
        first,
        pairOutcomes,
        sourceMaps.catalogEvidence());
  }

  private SourceMaps useSourceMaps(
      VerifiedCanonicalPayload payload,
      UseTaskManifest manifest,
      ModulePublicationReference firstReference) {
    List<ObjectNode> rows = OntologyPublicationSupport.parseCanonicalJsonl(payload.canonicalUtf8());
    if (rows.isEmpty()) throw invalid();
    ObjectNode header = rows.get(0);
    requireFields(header, Set.of("schemaVersion", "artifactType", "recordKind", "context"));
    if (!"ontology-use-source-map-v1".equals(text(header, "schemaVersion"))
        || !OntologyCatalogPublisher.SOURCE_MAP_TYPE.equals(text(header, "artifactType"))
        || !"HEADER".equals(text(header, "recordKind"))) throw invalid();
    ObjectNode context = requiredObject(header, "context");
    requireFields(
        context, Set.of("sourceKey", "manifestSha256", "firstCheckpoint", "outcomeCount"));
    if (!manifest.sourceKey().equals(text(context, "sourceKey"))
        || !manifest.canonicalSha256().equals(text(context, "manifestSha256"))
        || !OntologyPublicationSupport.metadataNode(firstReference)
            .equals(context.get("firstCheckpoint"))
        || !context.path("outcomeCount").isIntegralNumber()) throw invalid();
    Map<String, ObjectNode> maps = new LinkedHashMap<>();
    for (int index = 1; index < rows.size(); index++) {
      ObjectNode row = rows.get(index);
      requireFields(
          row,
          Set.of(
              "schemaVersion",
              "artifactType",
              "recordKind",
              "taskRef",
              "sourceMap",
              "sourceMapSha256"));
      if (!"ontology-use-source-map-v1".equals(text(row, "schemaVersion"))
          || !OntologyCatalogPublisher.SOURCE_MAP_TYPE.equals(text(row, "artifactType"))
          || !"SOURCE_MAP".equals(text(row, "recordKind"))) throw invalid();
      String taskRef = text(row, "taskRef");
      ObjectNode map = requiredObject(row, "sourceMap");
      if (!hash(map).equals(text(row, "sourceMapSha256"))
          || manifest.task(taskRef).kind() == OntologyUseKind.LOCAL
          || maps.putIfAbsent(taskRef, map.deepCopy()) != null) throw invalid();
    }
    return new SourceMaps(Map.copyOf(maps), catalogSourceMapEvidence(payload, context));
  }

  private List<OntologyUsePublishedOutcome> usePairOutcomes(
      VerifiedCanonicalPayload payload,
      UseTaskManifest manifest,
      Map<String, ObjectNode> sourceMaps,
      ObjectNode coverage) {
    List<ObjectNode> rows = OntologyPublicationSupport.parseCanonicalJsonl(payload.canonicalUtf8());
    if (rows.isEmpty()) throw invalid();
    ObjectNode header = rows.get(0);
    requireFields(header, Set.of("schemaVersion", "artifactType", "recordKind", "context"));
    if (!OntologyPublicationSupport.USE_RESULTS_SCHEMA.equals(text(header, "schemaVersion"))
        || !OntologyCatalogPublisher.PAIR_RESULTS_TYPE.equals(text(header, "artifactType"))
        || !"HEADER".equals(text(header, "recordKind"))) throw invalid();
    ObjectNode context = requiredObject(header, "context");
    requireFields(
        context,
        Set.of(
            "sourceKey",
            "manifestSha256",
            "selectedTaskRefs",
            "outcomeCount",
            "executionComplete"));
    List<String> selected = textArray(context, "selectedTaskRefs");
    List<String> coverageSelection =
        textArray(requiredObject(coverage, "selectedScope"), "expandedTaskRefs");
    if (!manifest.sourceKey().equals(text(context, "sourceKey"))
        || !manifest.canonicalSha256().equals(text(context, "manifestSha256"))
        || !selected.equals(coverageSelection)
        || context.path("outcomeCount").asInt(-1) != rows.size() - 1
        || !context.path("executionComplete").isBoolean()) throw invalid();
    Map<String, OntologyUsePublishedOutcome> outcomes = new LinkedHashMap<>();
    for (int index = 1; index < rows.size(); index++) {
      ObjectNode row = rows.get(index);
      requireFields(
          row,
          Set.of(
              "schemaVersion",
              "artifactType",
              "recordKind",
              "outcome",
              "outcomeSha256",
              "sourceMapSha256"));
      if (!OntologyPublicationSupport.USE_RESULTS_SCHEMA.equals(text(row, "schemaVersion"))
          || !OntologyCatalogPublisher.PAIR_RESULTS_TYPE.equals(text(row, "artifactType"))
          || !"OUTCOME".equals(text(row, "recordKind"))) throw invalid();
      ObjectNode outcomeJson = requiredObject(row, "outcome");
      String taskRef = text(outcomeJson, "taskRef");
      ObjectNode map = sourceMaps.get(taskRef);
      JsonNode mapHash = row.get("sourceMapSha256");
      if (!hash(outcomeJson).equals(text(row, "outcomeSha256"))
          || (map == null
              ? mapHash == null || !mapHash.isNull()
              : !mapHash.isTextual() || !hash(map).equals(mapHash.textValue()))) throw invalid();
      OntologyUsePublishedOutcome outcome = OntologyUsePublishedOutcome.reopen(outcomeJson, map);
      if (!outcomeJson.equals(outcome.toJson())
          || outcome.kind() == OntologyUseKind.LOCAL
          || manifest.task(taskRef).kind() != outcome.kind()
          || outcomes.putIfAbsent(taskRef, outcome) != null) throw invalid();
    }
    if (!selected.equals(outcomes.keySet().stream().sorted().toList())) throw invalid();
    List<OntologyUsePublishedOutcome> result =
        outcomes.values().stream()
            .sorted(java.util.Comparator.comparing(OntologyUsePublishedOutcome::taskRef))
            .toList();
    if (!outcomes.keySet().containsAll(sourceMaps.keySet())) throw invalid();
    boolean complete =
        result.stream()
            .noneMatch(
                outcome ->
                    outcome.status()
                        == org.sourceanalysis.app.analysis.interpretation.ontology
                            .OntologyUseJobOutcome.Status.UNCERTAIN_STARTED);
    if (context.path("executionComplete").booleanValue() != complete
        || coverage.path("executionComplete").booleanValue() != complete
        || coverage.path("contractComplete").booleanValue()
            != result.stream().allMatch(OntologyUsePublishedOutcome::contractComplete))
      throw invalid();
    return List.copyOf(result);
  }

  private static ObjectNode catalogSourceMapEvidence(
      VerifiedCanonicalPayload payload, ObjectNode context) {
    ObjectNode value = JsonNodeFactory.instance.objectNode();
    value.put("fileName", payload.descriptor().fileName());
    value.put("schemaVersion", payload.descriptor().schemaVersion());
    value.put("artifactType", payload.descriptor().artifactType());
    value.put("artifactId", payload.descriptor().artifactId().value());
    value.put("sha256", payload.descriptor().sha256().value());
    value.put("mediaType", payload.descriptor().mediaType().wireValue());
    value.set("context", context.deepCopy());
    return value;
  }

  private static OntologyUseCheckpoint scopedFirst(
      OntologyUseCheckpoint first, OntologyRefinementInput.Scope scope) {
    List<OntologyUsePublishedOutcome> outcomes = scopedOutcomes(first.publishedOutcomes(), scope);
    return new OntologyUseCheckpoint(
        first.manifest(),
        outcomes,
        first.evidencePublication(),
        first.sourceBasis(),
        first.checkpoint(),
        first.controls(),
        first.selection(),
        first.verifiedCheckpointReceipt(),
        first.verifiedEvidenceReceipt());
  }

  private static List<OntologyUsePublishedOutcome> scopedOutcomes(
      List<OntologyUsePublishedOutcome> outcomes, OntologyRefinementInput.Scope scope) {
    return outcomes.stream()
        .filter(outcome -> scope.taskRefs().contains(outcome.taskRef()))
        .toList();
  }

  private static void requireExactScope(
      UseTaskManifest manifest,
      List<OntologyUsePublishedOutcome> first,
      List<OntologyUsePublishedOutcome> joint,
      OntologyRefinementInput.Scope scope) {
    for (String taskRef : scope.taskRefs()) {
      try {
        manifest.task(taskRef);
      } catch (IllegalArgumentException unknownManifestTask) {
        throw invalid();
      }
    }
    java.util.LinkedHashSet<String> actual = new java.util.LinkedHashSet<>();
    for (OntologyUsePublishedOutcome outcome : first) {
      if (!actual.add(outcome.taskRef())) throw invalid();
    }
    for (OntologyUsePublishedOutcome outcome : joint) {
      if (!actual.add(outcome.taskRef())) throw invalid();
    }
  }

  private static void requireUseCatalogCheckpoint(ModulePublicationReference checkpoint) {
    if (!(checkpoint.address() instanceof AnalysisStepModuleAddress address)
        || address.analysisStepKey() != AnalysisStepKey.REPOSITORY_KNOWLEDGE
        || address.moduleNumber() != 6
        || !"ontology-catalog-publisher".equals(address.moduleKey())) {
      throw invalid();
    }
  }

  /** One freshly verified canonical input and its Reader-private trust binding. */
  public static final class OpenedRefinementBase {
    private final OntologyRefinementInput input;
    private final VerifiedRefinementBase binding;

    private OpenedRefinementBase(OntologyRefinementInput input, VerifiedRefinementBase binding) {
      this.input = java.util.Objects.requireNonNull(input, "refinement input");
      this.binding = java.util.Objects.requireNonNull(binding, "verified refinement base");
    }

    public OntologyRefinementInput input() {
      return input;
    }

    public VerifiedRefinementBase binding() {
      return binding;
    }
  }

  /**
   * Reader-created proof that one exact v2 base was freshly reopened in this execution.
   *
   * <p>This is deliberately not a record: callers cannot manufacture a receipt-bearing binding. It
   * retains only the verified v2 identity and small metadata needed by the same-execution Publisher
   * handoff, never the reopened publication or verified payload bytes.
   */
  public static final class VerifiedRefinementBase {
    private final ModulePublicationReference reference;
    private final ModuleReceipt receipt;
    private final SelectedSourceBasis sourceBasis;
    private final OntologyRefinementInput.Scope scope;
    private final ObjectNode baseCheckpoint;
    private final Map<String, String> canonicalSourceMapDigests;
    private final CanonicalModuleArtifactStore moduleStore;
    private final CanonicalAnalysisStepArtifactStore stepStore;

    private VerifiedRefinementBase(
        ModulePublicationReference reference,
        ModuleReceipt receipt,
        SelectedSourceBasis sourceBasis,
        OntologyRefinementInput.Scope scope,
        ObjectNode baseCheckpoint,
        Map<String, String> canonicalSourceMapDigests,
        CanonicalModuleArtifactStore moduleStore,
        CanonicalAnalysisStepArtifactStore stepStore) {
      this.reference = java.util.Objects.requireNonNull(reference, "v2 reference");
      this.receipt = java.util.Objects.requireNonNull(receipt, "v2 receipt");
      this.sourceBasis = java.util.Objects.requireNonNull(sourceBasis, "source basis");
      this.scope = java.util.Objects.requireNonNull(scope, "refinement scope");
      this.baseCheckpoint =
          java.util.Objects.requireNonNull(baseCheckpoint, "base checkpoint").deepCopy();
      this.canonicalSourceMapDigests = Map.copyOf(canonicalSourceMapDigests);
      this.moduleStore = java.util.Objects.requireNonNull(moduleStore, "v2 module store");
      this.stepStore = java.util.Objects.requireNonNull(stepStore, "v2 step store");
    }

    public ModulePublicationReference reference() {
      return reference;
    }

    public ModuleReceipt receipt() {
      return receipt;
    }

    public org.sourceanalysis.app.artifact.ArtifactControls controls() {
      return receipt.controls();
    }

    public SelectedSourceBasis sourceBasis() {
      return sourceBasis;
    }

    public OntologyRefinementInput.Scope scope() {
      return scope;
    }

    public ObjectNode baseCheckpoint() {
      return baseCheckpoint.deepCopy();
    }

    /** Digests of the canonical roles independently reconstructed from the verified v2 base. */
    public Map<String, String> canonicalSourceMapDigests() {
      return canonicalSourceMapDigests;
    }

    private boolean matchesCanonicalSourceMap(String ref, String valueHash) {
      String expected = canonicalSourceMapDigests.get(ref);
      return expected == null || expected.equals(valueHash);
    }

    /** Requires all known canonical roles while allowing other legitimate source-map roles. */
    public void requireCanonicalSourceMaps(ObjectNode inputWire) {
      JsonNode maps = inputWire.get("sourceMaps");
      if (!(maps instanceof ArrayNode)) throw invalid();
      Set<String> found = new java.util.HashSet<>();
      for (JsonNode node : maps) {
        if (!(node instanceof ObjectNode entry)) throw invalid();
        String ref = text(entry, "ref");
        if (canonicalSourceMapDigests.containsKey(ref)) {
          if (!found.add(ref)
              || !matchesCanonicalSourceMap(ref, hashStatic(requiredObject(entry, "value")))) {
            throw invalid();
          }
        }
      }
      if (!found.containsAll(canonicalSourceMapDigests.keySet())) throw invalid();
    }

    /** Checks exact object ownership without exposing either store as a reusable external path. */
    public boolean isOwnedBy(
        CanonicalModuleArtifactStore expectedModuleStore,
        CanonicalAnalysisStepArtifactStore expectedStepStore) {
      return moduleStore == expectedModuleStore && stepStore == expectedStepStore;
    }
  }

  private record SourceMaps(Map<String, ObjectNode> byTask, ObjectNode catalogEvidence) {}

  private record UseValues(
      VerifiedCanonicalPayload catalogPayload,
      VerifiedCanonicalPayload coveragePayload,
      VerifiedCanonicalPayload admissionPayload,
      VerifiedCanonicalPayload sourceMapPayload,
      ObjectNode catalog,
      ObjectNode admission,
      OntologyUseCheckpoint first,
      List<OntologyUsePublishedOutcome> pairOutcomes,
      ObjectNode catalogSourceMap) {}

  private void validateUseCoverage(
      ObjectNode coverage,
      ObjectNode catalog,
      OntologyUseCheckpoint first,
      ReopenedModulePublication publication) {
    requireFields(
        coverage,
        Set.of(
            "schemaVersion",
            "metadataSchemaVersion",
            "evidencePublication",
            "sourceBasis",
            "controls",
            "sourceKey",
            "manifestSha256",
            "selectedScope",
            "counts",
            "executionComplete",
            "contractComplete",
            "requiredScopeComplete",
            "semanticReviewState",
            "publicationState",
            "unreviewed",
            "firstCheckpoint"));
    if (!OntologyPublicationSupport.USE_COVERAGE_SCHEMA.equals(text(coverage, "schemaVersion"))
        || !OntologyPublicationSupport.METADATA_SCHEMA.equals(
            text(coverage, "metadataSchemaVersion"))
        || !first.manifest().sourceKey().equals(text(coverage, "sourceKey"))
        || !first.manifest().canonicalSha256().equals(text(coverage, "manifestSha256"))
        || !OntologyPublicationSupport.metadataNode(first.evidencePublication())
            .equals(coverage.get("evidencePublication"))
        || !OntologyPublicationSupport.metadataNode(first.sourceBasis())
            .equals(coverage.get("sourceBasis"))
        || !OntologyPublicationSupport.metadataNode(first.controls())
            .equals(coverage.get("controls"))
        || !OntologyPublicationSupport.metadataNode(first.checkpoint())
            .equals(coverage.get("firstCheckpoint"))
        || !first.controls().equals(publication.receipt().controls())
        || !"CANDIDATE_UNREVIEWED".equals(text(coverage, "semanticReviewState"))
        || !"CANDIDATE_UNREVIEWED".equals(text(coverage, "publicationState"))
        || !coverage.path("unreviewed").isBoolean()
        || !coverage.path("unreviewed").booleanValue()
        || !(coverage.get("counts") instanceof ObjectNode)
        || !(coverage.get("selectedScope") instanceof ObjectNode)
        || !coverage.path("executionComplete").isBoolean()
        || !coverage.path("contractComplete").isBoolean()
        || !coverage.path("requiredScopeComplete").isBoolean()) throw invalid();
    ObjectNode selectedScope = requiredObject(coverage, "selectedScope");
    List<String> selected = textArray(selectedScope, "expandedTaskRefs");
    if (!selectionHash(selected).equals(catalog.path("selectedScopeSha256").asText())
        || !OntologyPublicationSupport.metadataNode(first.checkpoint())
            .equals(catalog.get("firstCheckpoint"))) {
      throw invalid();
    }
  }

  private static ObjectNode withoutEnvelope(ObjectNode document) {
    ObjectNode body = document.deepCopy();
    body.remove("artifactType");
    body.remove("artifactId");
    return body;
  }

  private static ObjectNode requiredObject(ObjectNode value, String field) {
    JsonNode node = value.get(field);
    if (!(node instanceof ObjectNode object)) throw invalid();
    return object;
  }

  private static ArrayNode requiredArray(ObjectNode value, String field) {
    JsonNode node = value.get(field);
    if (!(node instanceof ArrayNode array)) throw invalid();
    return array;
  }

  private static ObjectNode requiredObjectNode(JsonNode value) {
    if (!(value instanceof ObjectNode object)) throw invalid();
    return object;
  }

  /** Decodes the nested metadata envelope, whose address is the concrete registered step module. */
  private static ModulePublicationReference metadataModuleReference(ObjectNode value) {
    return OntologyPublicationSupport.metadataModuleReference(value);
  }

  private static String text(ObjectNode value, String field) {
    JsonNode node = value.get(field);
    if (node == null || !node.isTextual() || node.textValue().isBlank()) throw invalid();
    return node.textValue();
  }

  private static void requireFields(ObjectNode value, Set<String> expected) {
    java.util.LinkedHashSet<String> actual = new java.util.LinkedHashSet<>();
    value.fieldNames().forEachRemaining(actual::add);
    if (!actual.equals(expected)) throw invalid();
  }

  private static List<String> textArray(ObjectNode value, String field) {
    JsonNode node = value.get(field);
    if (!(node instanceof ArrayNode array)) throw invalid();
    List<String> result = new ArrayList<>();
    String previous = null;
    for (JsonNode item : array) {
      if (!item.isTextual()
          || item.textValue().isBlank()
          || (previous != null && previous.compareTo(item.textValue()) >= 0)) {
        throw invalid();
      }
      result.add(item.textValue());
      previous = item.textValue();
    }
    return List.copyOf(result);
  }

  private String selectionHash(List<String> selected) {
    ArrayNode values = com.fasterxml.jackson.databind.node.JsonNodeFactory.instance.arrayNode();
    selected.forEach(values::add);
    return OntologyPublicationSupport.sha256Hex(json.encodeCanonical(values).copyToByteArray());
  }

  private String hash(ObjectNode value) {
    return OntologyPublicationSupport.sha256Hex(json.encodeCanonical(value).copyToByteArray());
  }

  private static Map<String, VerifiedCanonicalPayload> payloads(
      List<VerifiedCanonicalPayload> values) {
    if (values.size() != 5) throw invalid();
    Map<String, VerifiedCanonicalPayload> result = new LinkedHashMap<>();
    for (VerifiedCanonicalPayload value : values)
      if (result.putIfAbsent(value.descriptor().fileName(), value) != null) throw invalid();
    if (!result
        .keySet()
        .equals(
            Set.of(
                OntologyCatalogPublisher.CATALOG_FILE,
                OntologyCatalogPublisher.PAIR_RESULTS_FILE,
                OntologyCatalogPublisher.COVERAGE_FILE,
                OntologyCatalogPublisher.SOURCE_MAP_FILE,
                OntologyCatalogPublisher.ADMISSION_FILE))) throw invalid();
    return result;
  }

  private static Map<String, VerifiedCanonicalPayload> refinedPayloads(
      List<VerifiedCanonicalPayload> values) {
    if (values.size() != 5) throw invalid();
    Map<String, VerifiedCanonicalPayload> result = new LinkedHashMap<>();
    for (VerifiedCanonicalPayload value : values) {
      if (result.putIfAbsent(value.descriptor().fileName(), value) != null) throw invalid();
    }
    if (!result
        .keySet()
        .equals(
            Set.of(
                OntologyCatalogPublisher.CATALOG_FILE,
                OntologyCatalogPublisher.COVERAGE_FILE,
                OntologyCatalogPublisher.SOURCE_MAP_FILE,
                OntologyCatalogPublisher.ADMISSION_FILE,
                OntologyCatalogPublisher.REFINEMENT_FILE))) {
      throw invalid();
    }
    return result;
  }

  private static VerifiedCanonicalPayload require(
      Map<String, VerifiedCanonicalPayload> values,
      String name,
      String type,
      String schema,
      CanonicalMediaType media) {
    VerifiedCanonicalPayload value = values.get(name);
    if (value == null
        || !type.equals(value.descriptor().artifactType())
        || !schema.equals(value.descriptor().schemaVersion())
        || value.descriptor().mediaType() != media) throw invalid();
    return value;
  }

  private ObjectNode object(ImmutableBytes bytes) {
    JsonNode value = json.parseCanonical(bytes);
    if (!(value instanceof ObjectNode object)) throw invalid();
    return object;
  }

  private static void requireEnvelope(
      ObjectNode value, VerifiedCanonicalPayload payload, String schema, String type) {
    if (!schema.equals(value.path("schemaVersion").asText())
        || !type.equals(value.path("artifactType").asText())
        || !payload.descriptor().artifactId().value().equals(value.path("artifactId").asText()))
      throw invalid();
  }

  private void validateJsonl(VerifiedCanonicalPayload payload, String expectedKind) {
    List<ObjectNode> records =
        OntologyPublicationSupport.parseCanonicalJsonl(payload.canonicalUtf8());
    if (records.isEmpty() || !"HEADER".equals(records.get(0).path("recordKind").asText()))
      throw invalid();
    for (ObjectNode row : records)
      if (!payload.descriptor().schemaVersion().equals(row.path("schemaVersion").asText())
          || !payload.descriptor().artifactType().equals(row.path("artifactType").asText())
          || (row != records.get(0) && !expectedKind.equals(row.path("recordKind").asText())))
        throw invalid();
  }

  private static void validateCoverage(ObjectNode coverage) {
    if (!coverage.path("sourceKey").isTextual()
        || coverage.path("sourceKey").asText().isBlank()
        || !coverage.path("manifestSha256").asText().matches("[0-9a-f]{64}")
        || !coverage.path("executionComplete").isBoolean()
        || !coverage.path("contractComplete").isBoolean()
        || !coverage.path("requiredScopeComplete").isBoolean()
        || !"CANDIDATE_UNREVIEWED".equals(coverage.path("modelSemanticState").asText())
        || !coverage.path("unreviewed").asBoolean()) throw invalid();
  }

  private static void validateAdmission(
      ObjectNode catalog, ObjectNode coverage, ObjectNode document) {
    if (!(document.get("admission") instanceof ObjectNode admission)) throw invalid();
    String catalogHash =
        OntologyPublicationSupport.sha256Hex(
            new OntologyCatalogCodec().encode(catalog).copyToByteArray());
    String scopeHash = coverage.path("manifestSha256").asText();
    if (!catalogHash.equals(document.path("catalogSha256").asText())
        || !scopeHash.equals(document.path("scopeSha256").asText())
        || !OntologyAdmissionDecision.fromJson(admission)
            .matches(catalogHash, scopeHash, "ontology-response-v1")) throw invalid();
  }

  private static ArtifactReference reference(VerifiedCanonicalPayload payload) {
    return new ArtifactReference(payload.descriptor().artifactId(), payload.descriptor().sha256());
  }

  private static boolean ontologyKey(BusinessOutputArtifactKey key) {
    return key == BusinessOutputArtifactKey.ONTOLOGY_CATALOG
        || key == BusinessOutputArtifactKey.ONTOLOGY_COVERAGE
        || key == BusinessOutputArtifactKey.ONTOLOGY_SOURCE_MAP
        || key == BusinessOutputArtifactKey.ONTOLOGY_ADMISSION
        || key == BusinessOutputArtifactKey.ONTOLOGY_VIEW_MARKDOWN
        || key == BusinessOutputArtifactKey.ONTOLOGY_VIEW_HTML
        || key == BusinessOutputArtifactKey.ONTOLOGY_CANDIDATE_VIEW_HTML
        || key == BusinessOutputArtifactKey.ONTOLOGY_BUSINESS_READING;
  }

  private static IllegalArgumentException invalid() {
    return new IllegalArgumentException("ontology artifact query is invalid");
  }
}
