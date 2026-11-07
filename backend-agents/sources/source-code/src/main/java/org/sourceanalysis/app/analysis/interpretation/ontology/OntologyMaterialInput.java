package org.sourceanalysis.app.analysis.interpretation.ontology;

import java.util.Objects;
import org.sourceanalysis.app.analysis.material.publish.EntryEvidenceContract;
import org.sourceanalysis.app.artifact.AnalysisRunId;
import org.sourceanalysis.app.artifact.AnalysisStepKey;
import org.sourceanalysis.app.artifact.AnalysisStepPublicationReference;
import org.sourceanalysis.app.artifact.ArtifactControls;
import org.sourceanalysis.app.runtime.SelectedSourceBasis;

/** Exact, externally selected Step 05 material boundary for ontology planning. */
public record OntologyMaterialInput(
    AnalysisStepPublicationReference step05Reference,
    AnalysisRunId expectedRunId,
    SelectedSourceBasis independentlySelectedBasis,
    ArtifactControls expectedControls,
    String entrySchema) {

  public OntologyMaterialInput {
    Objects.requireNonNull(step05Reference, "step05Reference");
    Objects.requireNonNull(expectedRunId, "expectedRunId");
    Objects.requireNonNull(independentlySelectedBasis, "independentlySelectedBasis");
    Objects.requireNonNull(expectedControls, "expectedControls");
    if (!step05Reference.address().runId().equals(expectedRunId)
        || step05Reference.address().analysisStepKey() != AnalysisStepKey.BUSINESS_FLOWS) {
      throw new IllegalArgumentException(
          "ontology material must name its exact Step 05 publication");
    }
    if (!EntryEvidenceContract.ENTRY_SCHEMA.equals(entrySchema)
        && !EntryEvidenceContract.hasFrontendRequestContext(entrySchema)) {
      throw new IllegalArgumentException("ontology material entry schema is unsupported");
    }
    if (independentlySelectedBasis.kind() != SelectedSourceBasis.Kind.PREPARED_V1) {
      throw new IllegalArgumentException("legacy capture is not supported for ontology material");
    }
  }

  /** Compatibility alias for callers which call the externally selected value an expectation. */
  public SelectedSourceBasis expectedSourceBasis() {
    return independentlySelectedBasis;
  }

  /** Compatibility alias retaining the shorter historic terminology. */
  public SelectedSourceBasis selectedSourceBasis() {
    return independentlySelectedBasis;
  }
}
