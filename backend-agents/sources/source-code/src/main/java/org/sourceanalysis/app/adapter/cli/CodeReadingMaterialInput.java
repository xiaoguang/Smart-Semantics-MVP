package org.sourceanalysis.app.adapter.cli;

import org.sourceanalysis.app.analysis.inventory.VerifiedSourceInventoryReference;
import org.sourceanalysis.app.analysis.inventory.VerifiedSourceTextReader;
import org.sourceanalysis.app.analysis.material.CodeReadingMaterialProfile;
import org.sourceanalysis.app.analysis.material.CodeReadingMaterialSet;
import org.sourceanalysis.app.artifact.AnalysisRunId;
import org.sourceanalysis.app.artifact.AnalysisStepPublicationReference;
import org.sourceanalysis.app.runtime.SelectedSourceBasis;

/** In-memory input metadata; historical state retains its own exact codec. */
interface CodeReadingMaterialInput {
  AnalysisRunId sourceRunId();
  AnalysisStepPublicationReference readingMaterialCheckpoint();
  VerifiedSourceInventoryReference inventoryPublication();
  CodeReadingMaterialProfile materialProfile();
  String materialBasisSha256();
  default CodeReadingMaterialSet authenticatedMaterials() { return null; }
  default SelectedSourceBasis verifiedSourceBasis() { return null; }
  default VerifiedSourceTextReader sourceTextReader() { return null; }
}
