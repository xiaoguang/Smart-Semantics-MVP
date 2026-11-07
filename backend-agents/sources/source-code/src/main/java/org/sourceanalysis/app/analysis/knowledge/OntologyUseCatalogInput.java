package org.sourceanalysis.app.analysis.knowledge;

import com.fasterxml.jackson.databind.node.ObjectNode;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUseRoundResultSet;
import org.sourceanalysis.app.analysis.interpretation.ontology.UseTaskManifest;

/** Complete finite input for a v2 Step07 use-first catalog publication. */
public record OntologyUseCatalogInput(
    OntologyUsePublicationContext context,
    OntologyUseCheckpoint firstRound,
    UseTaskManifest manifest,
    OntologyUseRoundResultSet pairResults,
    Map<String, ObjectNode> sourceMaps,
    OntologyUseSelection selection) {
  public OntologyUseCatalogInput {
    Objects.requireNonNull(context, "publication context");
    Objects.requireNonNull(firstRound, "first round checkpoint");
    Objects.requireNonNull(manifest, "use manifest");
    Objects.requireNonNull(pairResults, "pair results");
    Objects.requireNonNull(selection, "selection");
    sourceMaps = freeze(sourceMaps);
  }

  @Override
  public Map<String, ObjectNode> sourceMaps() {
    return freeze(sourceMaps);
  }

  private static Map<String, ObjectNode> freeze(Map<String, ObjectNode> values) {
    Objects.requireNonNull(values, "source maps");
    Map<String, ObjectNode> result = new LinkedHashMap<>();
    values.forEach(
        (taskRef, sourceMap) -> {
          if (taskRef == null
              || taskRef.isBlank()
              || sourceMap == null
              || result.putIfAbsent(taskRef, sourceMap.deepCopy()) != null) {
            throw new IllegalArgumentException("use catalog source maps are invalid");
          }
        });
    return Map.copyOf(result);
  }
}
