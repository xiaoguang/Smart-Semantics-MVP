package org.sourceanalysis.app.analysis.knowledge;

import java.util.List;
import java.util.Objects;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUsePublishedOutcome;
import org.sourceanalysis.app.analysis.interpretation.ontology.UseTaskManifest;
import org.sourceanalysis.app.artifact.AnalysisStepPublicationReference;
import org.sourceanalysis.app.artifact.AnalysisStepReceipt;
import org.sourceanalysis.app.artifact.ArtifactControls;
import org.sourceanalysis.app.artifact.ModulePublicationReference;
import org.sourceanalysis.app.artifact.ModuleReceipt;
import org.sourceanalysis.app.artifact.VerifiedCanonicalPayload;
import org.sourceanalysis.app.runtime.SelectedSourceBasis;

/** Verified independent Step07 computation publication and its actual Step05 evidence. */
public record OntologyScopedComputationCheckpoint(
    UseTaskManifest manifest,
    List<OntologyUsePublishedOutcome> publishedOutcomes,
    SelectedSourceBasis sourceBasis,
    ModulePublicationReference checkpoint,
    AnalysisStepPublicationReference evidencePublication,
    ArtifactControls controls,
    ModuleReceipt verifiedCheckpointReceipt,
    AnalysisStepReceipt verifiedEvidenceReceipt,
    List<VerifiedCanonicalPayload> verifiedPayloads,
    OntologyVerifiedScopedSelection verifiedScopedSelection) {
  public OntologyScopedComputationCheckpoint {
    Objects.requireNonNull(manifest, "manifest");
    publishedOutcomes = List.copyOf(publishedOutcomes);
    Objects.requireNonNull(sourceBasis, "source basis");
    Objects.requireNonNull(checkpoint, "checkpoint");
    Objects.requireNonNull(evidencePublication, "evidence publication");
    Objects.requireNonNull(controls, "controls");
    Objects.requireNonNull(verifiedCheckpointReceipt, "checkpoint receipt");
    Objects.requireNonNull(verifiedEvidenceReceipt, "evidence receipt");
    verifiedPayloads = List.copyOf(verifiedPayloads);
  }

  public OntologyScopedComputationCheckpoint(
      UseTaskManifest manifest,
      List<OntologyUsePublishedOutcome> publishedOutcomes,
      SelectedSourceBasis sourceBasis,
      ModulePublicationReference checkpoint,
      AnalysisStepPublicationReference evidencePublication,
      ArtifactControls controls,
      ModuleReceipt verifiedCheckpointReceipt,
      AnalysisStepReceipt verifiedEvidenceReceipt,
      List<VerifiedCanonicalPayload> verifiedPayloads) {
    this(manifest, publishedOutcomes, sourceBasis, checkpoint, evidencePublication, controls,
        verifiedCheckpointReceipt, verifiedEvidenceReceipt, verifiedPayloads, null);
  }
}
