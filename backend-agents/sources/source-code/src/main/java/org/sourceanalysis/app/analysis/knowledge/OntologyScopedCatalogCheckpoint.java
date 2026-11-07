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
import org.sourceanalysis.app.runtime.OntologyRunInputs;
import org.sourceanalysis.app.runtime.SelectedSourceBasis;

/** Verified REFERENCE or BUSINESS_BINDING publication and its authenticated predecessors. */
public record OntologyScopedCatalogCheckpoint(
    UseTaskManifest manifest,
    List<OntologyUsePublishedOutcome> publishedOutcomes,
    SelectedSourceBasis sourceBasis,
    ModulePublicationReference checkpoint,
    AnalysisStepPublicationReference evidencePublication,
    ArtifactControls controls,
    ModuleReceipt verifiedCheckpointReceipt,
    AnalysisStepReceipt verifiedEvidenceReceipt,
    List<VerifiedCanonicalPayload> verifiedPayloads,
    OntologyVerifiedScopedSelection verifiedScopedSelection,
    List<OntologyRunInputs.PrerequisiteRun> prerequisiteRuns,
    List<VerifiedPrerequisite> verifiedPrerequisites) {
  public record VerifiedPrerequisite(
      OntologyRunInputs.PrerequisiteRun reference,
      List<OntologyUsePublishedOutcome> publishedOutcomes) {
    public VerifiedPrerequisite {
      Objects.requireNonNull(reference, "reference");
      publishedOutcomes = List.copyOf(publishedOutcomes);
    }
  }

  public OntologyScopedCatalogCheckpoint {
    Objects.requireNonNull(manifest, "manifest");
    publishedOutcomes = List.copyOf(publishedOutcomes);
    Objects.requireNonNull(sourceBasis, "source basis");
    Objects.requireNonNull(checkpoint, "checkpoint");
    Objects.requireNonNull(evidencePublication, "evidence publication");
    Objects.requireNonNull(controls, "controls");
    Objects.requireNonNull(verifiedCheckpointReceipt, "checkpoint receipt");
    Objects.requireNonNull(verifiedEvidenceReceipt, "evidence receipt");
    verifiedPayloads = List.copyOf(verifiedPayloads);
    Objects.requireNonNull(verifiedScopedSelection, "verified scoped selection");
    prerequisiteRuns = List.copyOf(prerequisiteRuns);
    verifiedPrerequisites = List.copyOf(verifiedPrerequisites);
    if (prerequisiteRuns.isEmpty() || prerequisiteRuns.size() != verifiedPrerequisites.size()) {
      throw new IllegalArgumentException("ONTOLOGY_PREREQUISITE_INVALID");
    }
    String previous = null;
    for (int i = 0; i < prerequisiteRuns.size(); i++) {
      var prior = prerequisiteRuns.get(i);
      if ((previous != null && previous.compareTo(prior.referenceKey()) >= 0)
          || !prior.equals(verifiedPrerequisites.get(i).reference())) {
        throw new IllegalArgumentException("ONTOLOGY_PREREQUISITE_INVALID");
      }
      previous = prior.referenceKey();
    }
  }
}
