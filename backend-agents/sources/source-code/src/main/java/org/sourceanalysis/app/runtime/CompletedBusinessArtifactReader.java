package org.sourceanalysis.app.runtime;

import org.sourceanalysis.app.artifact.AnalysisRunId;

/** Read-only boundary for bounded inspection of canonical business checkpoint payloads. */
@FunctionalInterface
public interface CompletedBusinessArtifactReader {

  /**
   * Fresh-reopens and returns exactly one named public business payload, or rejects it as a whole.
   */
  ArtifactView read(
      AnalysisRunId runId,
      AnalysisRunOutput output,
      BusinessOutputArtifactKey businessOutputArtifactKey,
      int maxBytes);

  /** Reads a validated typed selector, rejecting menus without configured source context. */
  default ArtifactView read(AnalysisRunId runId, AnalysisRunOutput output, ArtifactQuery query) {
    if (query.businessOutputArtifactKey()
        == BusinessOutputArtifactKey.ONTOLOGY_REFINEMENT_SOURCE_MENU) {
      throw new IllegalStateException("ONTOLOGY_REFINEMENT_SOURCE_MENU_NOT_CONFIGURED");
    }
    return read(runId, output, query.businessOutputArtifactKey(), query.maxBytes());
  }
}
