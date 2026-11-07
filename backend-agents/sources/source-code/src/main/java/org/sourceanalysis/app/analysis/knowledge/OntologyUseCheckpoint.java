package org.sourceanalysis.app.analysis.knowledge;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUsePublishedOutcome;
import org.sourceanalysis.app.analysis.interpretation.ontology.UseTaskManifest;
import org.sourceanalysis.app.artifact.AnalysisStepPublicationReference;
import org.sourceanalysis.app.artifact.AnalysisStepReceipt;
import org.sourceanalysis.app.artifact.ArtifactControls;
import org.sourceanalysis.app.artifact.ModulePublicationReference;
import org.sourceanalysis.app.artifact.ModuleReceipt;
import org.sourceanalysis.app.runtime.SelectedSourceBasis;

/** Fresh-reopened compact Step06 checkpoint; it never exposes a private prepared snapshot. */
public record OntologyUseCheckpoint(
    UseTaskManifest manifest,
    List<OntologyUsePublishedOutcome> publishedOutcomes,
    AnalysisStepPublicationReference evidencePublication,
    SelectedSourceBasis sourceBasis,
    ModulePublicationReference checkpoint,
    ArtifactControls controls,
    OntologyUseSelection selection,
    ModuleReceipt verifiedCheckpointReceipt,
    AnalysisStepReceipt verifiedEvidenceReceipt,
    OntologyVerifiedScopedSelection verifiedScopedSelection) {
  public OntologyUseCheckpoint {
    Objects.requireNonNull(manifest, "use manifest");
    Objects.requireNonNull(publishedOutcomes, "published outcomes");
    Objects.requireNonNull(evidencePublication, "evidence publication");
    Objects.requireNonNull(sourceBasis, "source basis");
    Objects.requireNonNull(checkpoint, "checkpoint");
    Objects.requireNonNull(controls, "controls");
    Objects.requireNonNull(selection, "selection");
    publishedOutcomes = List.copyOf(new ArrayList<>(publishedOutcomes));
  }

  public OntologyUseCheckpoint(
      UseTaskManifest manifest,
      List<OntologyUsePublishedOutcome> publishedOutcomes,
      AnalysisStepPublicationReference evidencePublication,
      SelectedSourceBasis sourceBasis,
      ModulePublicationReference checkpoint,
      ArtifactControls controls,
      OntologyUseSelection selection,
      ModuleReceipt verifiedCheckpointReceipt,
      AnalysisStepReceipt verifiedEvidenceReceipt) {
    this(manifest, publishedOutcomes, evidencePublication, sourceBasis, checkpoint, controls,
        selection, verifiedCheckpointReceipt, verifiedEvidenceReceipt, null);
  }

  public OntologyUseCheckpoint(
      UseTaskManifest manifest,
      List<OntologyUsePublishedOutcome> publishedOutcomes,
      AnalysisStepPublicationReference evidencePublication,
      SelectedSourceBasis sourceBasis,
      ModulePublicationReference checkpoint,
      ArtifactControls controls,
      OntologyUseSelection selection) {
    this(
        manifest,
        publishedOutcomes,
        evidencePublication,
        sourceBasis,
        checkpoint,
        controls,
        selection,
        null,
        null);
  }
}
