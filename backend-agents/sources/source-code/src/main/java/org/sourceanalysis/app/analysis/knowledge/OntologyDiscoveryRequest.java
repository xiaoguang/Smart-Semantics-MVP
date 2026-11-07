package org.sourceanalysis.app.analysis.knowledge;

import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Objects;
import java.util.Set;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyEvidenceCorpus;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyRoundResultSet;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyTaskManifest;

/** Frozen input for the typed Step07 ontology-pair seam. */
public record OntologyDiscoveryRequest(
    OntologyEvidenceCorpus corpus,
    OntologyTaskManifest manifest,
    OntologyRoundResultSet firstRoundResults,
    Set<String> selectedPairTaskRefs,
    OntologyPublicationContext context) {

  public OntologyDiscoveryRequest {
    corpus = Objects.requireNonNull(corpus, "ontology evidence corpus");
    manifest = Objects.requireNonNull(manifest, "ontology task manifest");
    firstRoundResults = Objects.requireNonNull(firstRoundResults, "first-round results");
    context = Objects.requireNonNull(context, "ontology publication context");
    if (!corpus.sourceKey().equals(manifest.sourceKey())) {
      throw new IllegalArgumentException(
          "ontology manifest does not belong to the evidence corpus");
    }
    if (!corpus.sourceKey().equals(OntologyEvidenceCorpus.sourceKeyFor(context.sourceBasis()))) {
      throw new IllegalArgumentException(
          "ontology publication context does not bind the evidence corpus");
    }
    Objects.requireNonNull(selectedPairTaskRefs, "selected pair task references");
    LinkedHashSet<String> copied = new LinkedHashSet<>();
    for (String taskRef : selectedPairTaskRefs) {
      if (taskRef == null || taskRef.isBlank()) {
        throw new IllegalArgumentException("selected pair task references must be nonblank");
      }
      copied.add(taskRef);
    }
    selectedPairTaskRefs = Collections.unmodifiableSet(copied);
  }
}
