package org.sourceanalysis.app.analysis.knowledge;

import java.util.List;
import java.util.Objects;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUseKind;

/** Scope values verified against a scoped publication's canonical coverage. */
public record OntologyVerifiedScopedSelection(
    String scopeReceiptSha256,
    List<String> finalTaskRefs,
    List<String> stageTaskRefs,
    OntologyUseKind readingKind) {
  public OntologyVerifiedScopedSelection {
    Objects.requireNonNull(scopeReceiptSha256, "scope receipt SHA-256");
    finalTaskRefs = List.copyOf(finalTaskRefs);
    stageTaskRefs = List.copyOf(stageTaskRefs);
  }
}
