package org.sourceanalysis.app.runtime;

import java.util.List;
import java.util.Objects;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyMaterialInput;
import org.sourceanalysis.app.analysis.material.EntryEvidenceProfile;
import org.sourceanalysis.app.artifact.AnalysisStepKey;
import org.sourceanalysis.app.artifact.AnalysisStepPublicationReference;
import org.sourceanalysis.app.artifact.ArtifactId;
import org.sourceanalysis.app.artifact.ArtifactReference;

/**
 * Closed, path-free request for one analysis execution.
 *
 * <p>The referenced immutable inputs are supplied before a run is queued. A source-preparation
 * request and an analysis request have disjoint typed inputs so neither branch fabricates the
 * other's references.
 */
public record AnalysisRunRequest(
    RequestKind requestKind,
    AnalysisInputs analysisInputs,
    SourcePreparationInputs sourcePreparationInputs,
    TechnicalAnalysisInputs technicalAnalysisInputs,
    SelectedSourceBasis selectedSourceBasis,
    OntologyRunInputs ontologyInputs) {

  /** The mutually exclusive persisted request branches. */
  public enum RequestKind {
    ANALYSIS,
    SOURCE_PREPARATION,
    TECHNICAL_ANALYSIS,
    ONTOLOGY_ANALYSIS
  }

  /** The three and only three separately persisted technical operations. */
  public enum TechnicalOperation {
    COLLECT_CODE,
    ANALYZE_PERSISTENCE,
    ASSEMBLE_MATERIALS
  }

  /** The material product selected for a technical run. */
  public enum MaterialProduct {
    CODE_READING_MATERIALS,
    ENTRY_EVIDENCE_V2,
    ENTRY_EVIDENCE_WITH_FRONTEND_REQUEST_CONTEXT;

    public boolean publishesEntryEvidence() {
      return this != CODE_READING_MATERIALS;
    }
  }

  /** The analysis-only immutable inputs, retaining the historical v2 construction shape. */
  public record AnalysisInputs(
      ArtifactId sourceRegistrationId,
      ArtifactReference frozenRepositoryRequestRef,
      ArtifactReference profileBundleRef,
      ArtifactReference resourceBudgetRef,
      ArtifactReference toolchainRef,
      ArtifactReference schemaBundleRef,
      ArtifactReference promptBundleRef,
      ArtifactReference organizationRegistrySeedRef,
      ArtifactReference artifactPolicyRegistryRef,
      ArtifactReference candidateSeriesRef,
      ReaderCandidateRound readerCandidateRound,
      ArtifactReference parentCandidateRef,
      List<ArtifactReference> approvedFindingRefs) {

    public AnalysisInputs {
      if (sourceRegistrationId != null
          && !sourceRegistrationId.value().startsWith("source-registration:")) {
        throw new IllegalArgumentException("analysis run requires a source registration ID");
      }
      require(frozenRepositoryRequestRef, "frozen repository request");
      require(profileBundleRef, "profile bundle");
      require(resourceBudgetRef, "resource budget");
      require(toolchainRef, "toolchain");
      require(schemaBundleRef, "schema bundle");
      require(promptBundleRef, "prompt bundle");
      require(artifactPolicyRegistryRef, "artifact policy registry");
      require(candidateSeriesRef, "candidate series");
      if (readerCandidateRound == null) {
        throw new IllegalArgumentException("reader candidate round is required");
      }
      approvedFindingRefs = List.copyOf(approvedFindingRefs);
      if (approvedFindingRefs.stream().anyMatch(Objects::isNull)) {
        throw new IllegalArgumentException("approved finding references must be non-null");
      }
      if (readerCandidateRound == ReaderCandidateRound.ROUND_1
          && (parentCandidateRef != null || !approvedFindingRefs.isEmpty())) {
        throw new IllegalArgumentException("round one cannot have a parent or approved findings");
      }
      if (readerCandidateRound == ReaderCandidateRound.ROUND_2
          && (parentCandidateRef == null || approvedFindingRefs.isEmpty())) {
        throw new IllegalArgumentException("round two requires a parent and approved findings");
      }
    }
  }

  /** The six and only six source-preparation references accepted by a v3 preparation run. */
  public record SourcePreparationInputs(
      ArtifactReference sourcePreparationRequestRef,
      ArtifactReference artifactPolicyRegistryRef,
      ArtifactReference schemaBundleRef,
      ArtifactReference resourceBudgetRef,
      ArtifactReference preparationProfileRef,
      ArtifactReference preparationToolchainRef) {

    public SourcePreparationInputs {
      require(sourcePreparationRequestRef, "source preparation request");
      require(artifactPolicyRegistryRef, "artifact policy registry");
      require(schemaBundleRef, "source preparation schema bundle");
      require(resourceBudgetRef, "source preparation resource budget");
      require(preparationProfileRef, "source preparation profile");
      require(preparationToolchainRef, "source preparation toolchain");
    }
  }

  /**
   * The frozen, path-free inputs for one technical operation and its exact prior publication.
   *
   * <p>The outer request owns the source basis because it is common to every request branch that
   * selects a prepared source.
   */
  public record TechnicalAnalysisInputs(
      TechnicalOperation operation,
      ArtifactReference technicalProfileRef,
      ArtifactReference resourceBudgetRef,
      ArtifactReference schemaBundleRef,
      ArtifactReference toolchainRef,
      ArtifactReference artifactPolicyRegistryRef,
      AnalysisStepPublicationReference upstreamPublication,
      MaterialProduct materialProduct,
      EntryEvidenceProfile entryEvidenceProfile) {

    public TechnicalAnalysisInputs {
      Objects.requireNonNull(operation, "technical analysis operation");
      require(technicalProfileRef, "technical profile");
      require(resourceBudgetRef, "technical resource budget");
      require(schemaBundleRef, "technical schema bundle");
      require(toolchainRef, "technical toolchain");
      require(artifactPolicyRegistryRef, "technical artifact policy registry");
      Objects.requireNonNull(upstreamPublication, "technical upstream publication");
      Objects.requireNonNull(materialProduct, "technical material product");
      if (materialProduct.publishesEntryEvidence()
          ? operation != TechnicalOperation.ASSEMBLE_MATERIALS || entryEvidenceProfile == null
          : entryEvidenceProfile != null) {
        throw new IllegalArgumentException("TECHNICAL_ANALYSIS_MATERIAL_PRODUCT_INVALID");
      }
      if (upstreamPublication.address() == null
          || upstreamPublication.address().analysisStepKey() != expectedUpstreamStep(operation)) {
        throw new IllegalArgumentException("TECHNICAL_ANALYSIS_UPSTREAM_PUBLICATION_INVALID");
      }
    }

    /** Preserves the historical v4 request construction and default material product. */
    public TechnicalAnalysisInputs(
        TechnicalOperation operation,
        ArtifactReference technicalProfileRef,
        ArtifactReference resourceBudgetRef,
        ArtifactReference schemaBundleRef,
        ArtifactReference toolchainRef,
        ArtifactReference artifactPolicyRegistryRef,
        AnalysisStepPublicationReference upstreamPublication) {
      this(
          operation,
          technicalProfileRef,
          resourceBudgetRef,
          schemaBundleRef,
          toolchainRef,
          artifactPolicyRegistryRef,
          upstreamPublication,
          MaterialProduct.CODE_READING_MATERIALS,
          null);
    }
  }

  public AnalysisRunRequest {
    Objects.requireNonNull(requestKind, "analysis run request kind");
    switch (requestKind) {
      case ANALYSIS -> {
        if (analysisInputs == null
            || sourcePreparationInputs != null
            || technicalAnalysisInputs != null
            || ontologyInputs != null) {
          throw new IllegalArgumentException("analysis run request branch is invalid");
        }
        if (selectedSourceBasis == null && analysisInputs.sourceRegistrationId() == null) {
          throw new IllegalArgumentException(
              "legacy analysis run requires a source registration ID");
        }
        if (selectedSourceBasis != null && analysisInputs.sourceRegistrationId() != null) {
          throw new IllegalArgumentException(
              "v3 analysis run must select its source through the saved source basis");
        }
      }
      case SOURCE_PREPARATION -> {
        if (analysisInputs != null
            || sourcePreparationInputs == null
            || technicalAnalysisInputs != null
            || selectedSourceBasis != null
            || ontologyInputs != null) {
          throw new IllegalArgumentException("source preparation request branch is invalid");
        }
      }
      case TECHNICAL_ANALYSIS -> {
        if (analysisInputs != null
            || sourcePreparationInputs != null
            || technicalAnalysisInputs == null
            || selectedSourceBasis == null
            || selectedSourceBasis.kind() != SelectedSourceBasis.Kind.PREPARED_V1
            || ontologyInputs != null
            || (technicalAnalysisInputs.operation() == TechnicalOperation.COLLECT_CODE
                && !technicalAnalysisInputs
                    .upstreamPublication()
                    .equals(selectedSourceBasis.preparedSource().publication()))) {
          throw new IllegalArgumentException("TECHNICAL_ANALYSIS_UPSTREAM_PUBLICATION_INVALID");
        }
      }
      case ONTOLOGY_ANALYSIS -> {
        if (analysisInputs != null
            || sourcePreparationInputs != null
            || technicalAnalysisInputs != null
            || ontologyInputs == null
            || selectedSourceBasis == null
            || !selectedSourceBasis.equals(ontologyInputs.evidenceInput().expectedSourceBasis())) {
          throw new IllegalArgumentException("ONTOLOGY_ANALYSIS_REQUEST_INVALID");
        }
      }
    }
  }

  /** Preserves the former five-component canonical construction contract. */
  public AnalysisRunRequest(
      RequestKind requestKind,
      AnalysisInputs analysisInputs,
      SourcePreparationInputs sourcePreparationInputs,
      TechnicalAnalysisInputs technicalAnalysisInputs,
      SelectedSourceBasis selectedSourceBasis) {
    this(
        requestKind,
        analysisInputs,
        sourcePreparationInputs,
        technicalAnalysisInputs,
        selectedSourceBasis,
        null);
  }

  /** Preserves the public v2 construction contract for legacy callers and strict v2 persistence. */
  public AnalysisRunRequest(
      ArtifactId sourceRegistrationId,
      ArtifactReference frozenRepositoryRequestRef,
      ArtifactReference profileBundleRef,
      ArtifactReference resourceBudgetRef,
      ArtifactReference toolchainRef,
      ArtifactReference schemaBundleRef,
      ArtifactReference promptBundleRef,
      ArtifactReference organizationRegistrySeedRef,
      ArtifactReference artifactPolicyRegistryRef,
      ArtifactReference candidateSeriesRef,
      ReaderCandidateRound readerCandidateRound,
      ArtifactReference parentCandidateRef,
      List<ArtifactReference> approvedFindingRefs) {
    this(
        RequestKind.ANALYSIS,
        new AnalysisInputs(
            sourceRegistrationId,
            frozenRepositoryRequestRef,
            profileBundleRef,
            resourceBudgetRef,
            toolchainRef,
            schemaBundleRef,
            promptBundleRef,
            organizationRegistrySeedRef,
            artifactPolicyRegistryRef,
            candidateSeriesRef,
            readerCandidateRound,
            parentCandidateRef,
            approvedFindingRefs),
        null,
        null,
        null);
  }

  /** Creates a v3 preparation request without source-registration, prompt, or candidate fields. */
  public static AnalysisRunRequest sourcePreparation(
      ArtifactReference sourcePreparationRequestRef,
      ArtifactReference artifactPolicyRegistryRef,
      ArtifactReference schemaBundleRef,
      ArtifactReference resourceBudgetRef,
      ArtifactReference preparationProfileRef,
      ArtifactReference preparationToolchainRef) {
    return new AnalysisRunRequest(
        RequestKind.SOURCE_PREPARATION,
        null,
        new SourcePreparationInputs(
            sourcePreparationRequestRef,
            artifactPolicyRegistryRef,
            schemaBundleRef,
            resourceBudgetRef,
            preparationProfileRef,
            preparationToolchainRef),
        null,
        null);
  }

  /** Creates a v3 analysis request with one already-bound, exact source basis. */
  public static AnalysisRunRequest analysis(
      SelectedSourceBasis selectedSourceBasis,
      ArtifactReference frozenRepositoryRequestRef,
      ArtifactReference profileBundleRef,
      ArtifactReference resourceBudgetRef,
      ArtifactReference toolchainRef,
      ArtifactReference schemaBundleRef,
      ArtifactReference promptBundleRef,
      ArtifactReference organizationRegistrySeedRef,
      ArtifactReference artifactPolicyRegistryRef,
      ArtifactReference candidateSeriesRef,
      ReaderCandidateRound readerCandidateRound,
      ArtifactReference parentCandidateRef,
      List<ArtifactReference> approvedFindingRefs) {
    Objects.requireNonNull(selectedSourceBasis, "selected source basis");
    return new AnalysisRunRequest(
        RequestKind.ANALYSIS,
        new AnalysisInputs(
            null,
            frozenRepositoryRequestRef,
            profileBundleRef,
            resourceBudgetRef,
            toolchainRef,
            schemaBundleRef,
            promptBundleRef,
            organizationRegistrySeedRef,
            artifactPolicyRegistryRef,
            candidateSeriesRef,
            readerCandidateRound,
            parentCandidateRef,
            approvedFindingRefs),
        null,
        null,
        selectedSourceBasis);
  }

  /** Creates a v4 request bound to one prepared source and one exact technical upstream. */
  public static AnalysisRunRequest technical(
      SelectedSourceBasis selectedSourceBasis, TechnicalAnalysisInputs technicalAnalysisInputs) {
    return new AnalysisRunRequest(
        RequestKind.TECHNICAL_ANALYSIS, null, null, technicalAnalysisInputs, selectedSourceBasis);
  }

  /** Creates a v7 ontology request over the independently selected, exact source basis. */
  public static AnalysisRunRequest ontology(
      OntologyRunInputs ontologyInputs, SelectedSourceBasis selectedSourceBasis) {
    Objects.requireNonNull(ontologyInputs, "ontology inputs");
    Objects.requireNonNull(selectedSourceBasis, "selected source basis");
    if (!selectedSourceBasis.equals(ontologyInputs.evidenceInput().expectedSourceBasis())) {
      throw new IllegalArgumentException("ONTOLOGY_ANALYSIS_SOURCE_BASIS_INVALID");
    }
    return new AnalysisRunRequest(
        RequestKind.ONTOLOGY_ANALYSIS,
        null,
        null,
        null,
        selectedSourceBasis,
        ontologyInputs);
  }

  /** True only for the original v2-compatible analysis construction. */
  public boolean usesLegacyV2Wire() {
    return requestKind == RequestKind.ANALYSIS && selectedSourceBasis == null;
  }

  public ArtifactId sourceRegistrationId() {
    ArtifactId sourceRegistration = analysisInputs().sourceRegistrationId();
    if (sourceRegistration != null) {
      return sourceRegistration;
    }
    if (selectedSourceBasis != null
        && selectedSourceBasis.kind() == SelectedSourceBasis.Kind.LEGACY_CAPTURE_V1) {
      return selectedSourceBasis.legacyCapture().sourceRegistrationId();
    }
    throw new IllegalStateException("ANALYSIS_RUN_SOURCE_REGISTRATION_NOT_SELECTED");
  }

  public ArtifactReference frozenRepositoryRequestRef() {
    return analysisInputs().frozenRepositoryRequestRef();
  }

  public ArtifactReference profileBundleRef() {
    return analysisInputs().profileBundleRef();
  }

  public ArtifactReference resourceBudgetRef() {
    return analysisInputs().resourceBudgetRef();
  }

  public ArtifactReference toolchainRef() {
    return analysisInputs().toolchainRef();
  }

  public ArtifactReference schemaBundleRef() {
    return analysisInputs().schemaBundleRef();
  }

  public ArtifactReference promptBundleRef() {
    return analysisInputs().promptBundleRef();
  }

  public ArtifactReference organizationRegistrySeedRef() {
    return analysisInputs().organizationRegistrySeedRef();
  }

  public ArtifactReference artifactPolicyRegistryRef() {
    return switch (requestKind) {
      case ANALYSIS -> analysisInputs().artifactPolicyRegistryRef();
      case SOURCE_PREPARATION -> sourcePreparationInputs().artifactPolicyRegistryRef();
      case TECHNICAL_ANALYSIS -> technicalAnalysisInputs().artifactPolicyRegistryRef();
      case ONTOLOGY_ANALYSIS -> throw new IllegalStateException("ANALYSIS_RUN_REQUEST_KIND_INVALID");
    };
  }

  public ArtifactReference candidateSeriesRef() {
    return analysisInputs().candidateSeriesRef();
  }

  public ReaderCandidateRound readerCandidateRound() {
    return analysisInputs().readerCandidateRound();
  }

  public ArtifactReference parentCandidateRef() {
    return analysisInputs().parentCandidateRef();
  }

  public List<ArtifactReference> approvedFindingRefs() {
    return analysisInputs().approvedFindingRefs();
  }

  public ArtifactReference sourcePreparationRequestRef() {
    return sourcePreparationInputs().sourcePreparationRequestRef();
  }

  public ArtifactReference preparationProfileRef() {
    return sourcePreparationInputs().preparationProfileRef();
  }

  public ArtifactReference preparationToolchainRef() {
    return sourcePreparationInputs().preparationToolchainRef();
  }

  public AnalysisInputs analysisInputs() {
    if (requestKind != RequestKind.ANALYSIS) {
      throw new IllegalStateException("ANALYSIS_RUN_REQUEST_KIND_INVALID");
    }
    return analysisInputs;
  }

  public SourcePreparationInputs sourcePreparationInputs() {
    if (requestKind != RequestKind.SOURCE_PREPARATION) {
      throw new IllegalStateException("ANALYSIS_RUN_REQUEST_KIND_INVALID");
    }
    return sourcePreparationInputs;
  }

  public TechnicalAnalysisInputs technicalAnalysisInputs() {
    return technicalAnalysisInputs;
  }

  public OntologyRunInputs ontologyInputs() {
    if (requestKind != RequestKind.ONTOLOGY_ANALYSIS) {
      throw new IllegalStateException("ANALYSIS_RUN_REQUEST_KIND_INVALID");
    }
    return ontologyInputs;
  }

  private static AnalysisStepKey expectedUpstreamStep(TechnicalOperation operation) {
    return switch (operation) {
      case COLLECT_CODE -> AnalysisStepKey.VERIFIED_SOURCE_INVENTORY;
      case ANALYZE_PERSISTENCE -> AnalysisStepKey.PROGRAM_GRAPHS;
      case ASSEMBLE_MATERIALS -> AnalysisStepKey.PROVEN_CODE_FACTS;
    };
  }

  private static void require(ArtifactReference reference, String label) {
    if (reference == null) {
      throw new IllegalArgumentException(label + " is required");
    }
  }
}
