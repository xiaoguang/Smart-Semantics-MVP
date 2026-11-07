package org.sourceanalysis.app.analysis.knowledge;

import java.util.Objects;
import org.sourceanalysis.app.artifact.AnalysisRunId;
import org.sourceanalysis.app.artifact.AnalysisStepPublicationReference;
import org.sourceanalysis.app.artifact.ArtifactControls;
import org.sourceanalysis.app.artifact.ModulePublicationReference;
import org.sourceanalysis.app.runtime.SelectedSourceBasis;

/** Immutable publication bindings for ontology-catalog production. */
public record OntologyPublicationContext(
    AnalysisRunId outputRunId,
    ArtifactControls controls,
    AnalysisStepPublicationReference evidencePublication,
    ModulePublicationReference firstRoundCheckpoint,
    SelectedSourceBasis sourceBasis) {

  public OntologyPublicationContext {
    Objects.requireNonNull(outputRunId, "output run ID");
    Objects.requireNonNull(controls, "artifact controls");
    Objects.requireNonNull(evidencePublication, "evidence publication");
    Objects.requireNonNull(firstRoundCheckpoint, "first-round checkpoint");
    Objects.requireNonNull(sourceBasis, "source basis");
  }
}
