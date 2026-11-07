package org.sourceanalysis.app.analysis.knowledge;

import java.util.Objects;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyRoundResultSet;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyTaskManifest;
import org.sourceanalysis.app.artifact.AnalysisStepPublicationReference;
import org.sourceanalysis.app.artifact.ArtifactControls;
import org.sourceanalysis.app.artifact.ModulePublicationReference;
import org.sourceanalysis.app.runtime.SelectedSourceBasis;

/** Defensively-held, fresh-reopened singleton ontology checkpoint. */
public record OntologySingleCheckpoint(
    OntologyTaskManifest manifest,
    OntologyRoundResultSet results,
    AnalysisStepPublicationReference evidencePublication,
    SelectedSourceBasis sourceBasis,
    ModulePublicationReference checkpoint,
    ArtifactControls controls) {
  public OntologySingleCheckpoint {
    Objects.requireNonNull(manifest, "manifest");
    Objects.requireNonNull(results, "results");
    Objects.requireNonNull(evidencePublication, "evidence publication");
    Objects.requireNonNull(sourceBasis, "source basis");
    Objects.requireNonNull(checkpoint, "checkpoint");
    Objects.requireNonNull(controls, "controls");
    manifest = OntologyTaskManifest.reopen(manifest.canonicalJson());
    results = new OntologyRoundResultSet(results.outcomes());
  }

  @Override
  public OntologyRoundResultSet results() {
    return new OntologyRoundResultSet(results.outcomes());
  }
}
