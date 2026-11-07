package org.sourceanalysis.app.runtime;

import java.util.Objects;
import java.util.regex.Pattern;
import org.sourceanalysis.app.artifact.AnalysisStepKey;
import org.sourceanalysis.app.artifact.AnalysisStepModuleAddress;
import org.sourceanalysis.app.artifact.AnalysisStepPublicationReference;
import org.sourceanalysis.app.artifact.ModulePublicationReference;

/** Persisted result boundary for an ontology recognition or consolidation run. */
public record OntologyRunOutput(
    Kind kind,
    ModulePublicationReference singleCheckpoint,
    ModulePublicationReference catalogCheckpoint,
    AnalysisStepPublicationReference evidencePublication,
    SelectedSourceBasis sourceBasis,
    String manifestFingerprint,
    boolean executionComplete,
    boolean contractComplete,
    boolean requiredScopeComplete,
    String semanticReviewState) {

  public enum Kind {
    ONTOLOGY_SINGLE,
    ONTOLOGY_CATALOG,
    ONTOLOGY_SCOPED_SINGLE,
    ONTOLOGY_SCOPED_CATALOG
  }

  public enum SemanticReviewState {
    CANDIDATE_UNREVIEWED,
    PARTIAL_SUPPORTED,
    REJECTED_SEMANTICS,
    ACCEPTED_WITHIN_SCOPE,
    CONTRACT_INVALID
  }

  private static final Pattern SHA_256 = Pattern.compile("[0-9a-f]{64}");

  public OntologyRunOutput {
    Objects.requireNonNull(kind, "ontology output kind");
    Objects.requireNonNull(evidencePublication, "ontology evidence publication");
    Objects.requireNonNull(sourceBasis, "ontology source basis");
    if (manifestFingerprint == null || !SHA_256.matcher(manifestFingerprint).matches()) {
      throw new IllegalArgumentException("ONTOLOGY_MANIFEST_FINGERPRINT_INVALID");
    }
    if (evidencePublication.address().analysisStepKey() != AnalysisStepKey.BUSINESS_FLOWS) {
      throw new IllegalArgumentException("ONTOLOGY_EVIDENCE_PUBLICATION_INVALID");
    }
    try {
      SemanticReviewState.valueOf(semanticReviewState);
    } catch (RuntimeException invalid) {
      throw new IllegalArgumentException("ONTOLOGY_SEMANTIC_REVIEW_STATE_INVALID", invalid);
    }
    switch (kind) {
      case ONTOLOGY_SINGLE, ONTOLOGY_SCOPED_SINGLE -> {
        requireSingle(singleCheckpoint);
        if (catalogCheckpoint != null) {
          throw new IllegalArgumentException("ONTOLOGY_SINGLE_CATALOG_CHECKPOINT_NOT_ALLOWED");
        }
      }
      case ONTOLOGY_CATALOG -> {
        requireSingle(singleCheckpoint);
        requireCatalog(catalogCheckpoint);
      }
      case ONTOLOGY_SCOPED_CATALOG -> {
        if (singleCheckpoint != null) {
          throw new IllegalArgumentException("ONTOLOGY_SCOPED_CATALOG_SINGLE_CHECKPOINT_NOT_ALLOWED");
        }
        requireCatalog(catalogCheckpoint);
      }
    }
  }

  private static void requireSingle(ModulePublicationReference reference) {
    if (!(reference != null
        && reference.address() instanceof AnalysisStepModuleAddress address
        && address.analysisStepKey() == AnalysisStepKey.FLOW_INTERPRETATION
        && address.moduleNumber() == 12
        && "ontology-single-recognizer".equals(address.moduleKey()))) {
      throw new IllegalArgumentException("ONTOLOGY_SINGLE_CHECKPOINT_INVALID");
    }
  }

  private static void requireCatalog(ModulePublicationReference reference) {
    if (!(reference != null
        && reference.address() instanceof AnalysisStepModuleAddress address
        && address.analysisStepKey() == AnalysisStepKey.REPOSITORY_KNOWLEDGE
        && address.moduleNumber() == 6
        && "ontology-catalog-publisher".equals(address.moduleKey()))) {
      throw new IllegalArgumentException("ONTOLOGY_CATALOG_CHECKPOINT_INVALID");
    }
  }
}
