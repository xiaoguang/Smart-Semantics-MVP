package org.sourceanalysis.app.analysis.knowledge;

import com.fasterxml.jackson.databind.node.ObjectNode;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyRoundResultSet;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyTaskManifest;

/** Immutable typed result of the Step07 ontology-pair seam. */
public record OntologyDiscoveryResult(
    OntologyPublicationContext context,
    OntologyTaskManifest manifest,
    OntologyRoundResultSet firstRoundResults,
    OntologyRoundResultSet pairResults,
    ObjectNode catalog,
    Map<String, ObjectNode> sourceMaps) {

  public OntologyDiscoveryResult {
    context = Objects.requireNonNull(context, "ontology publication context");
    manifest = Objects.requireNonNull(manifest, "ontology task manifest");
    firstRoundResults = Objects.requireNonNull(firstRoundResults, "first-round results");
    pairResults = Objects.requireNonNull(pairResults, "pair results");
    catalog = Objects.requireNonNull(catalog, "ontology catalog").deepCopy();
    sourceMaps = freeze(sourceMaps);
  }

  public OntologyDiscoveryResult(
      OntologyPublicationContext context,
      OntologyTaskManifest manifest,
      OntologyRoundResultSet pairResults,
      ObjectNode catalog,
      Map<String, ObjectNode> sourceMaps) {
    this(
        context,
        manifest,
        new OntologyRoundResultSet(java.util.List.of()),
        pairResults,
        catalog,
        sourceMaps);
  }

  @Override
  public ObjectNode catalog() {
    return catalog.deepCopy();
  }

  @Override
  public Map<String, ObjectNode> sourceMaps() {
    return copy(sourceMaps);
  }

  private static Map<String, ObjectNode> freeze(Map<String, ObjectNode> values) {
    Objects.requireNonNull(values, "ontology source maps");
    LinkedHashMap<String, ObjectNode> copied = new LinkedHashMap<>();
    for (Map.Entry<String, ObjectNode> entry : values.entrySet()) {
      if (entry.getKey() == null || entry.getKey().isBlank() || entry.getValue() == null) {
        throw new IllegalArgumentException(
            "ontology source maps must have nonblank keys and object values");
      }
      copied.put(entry.getKey(), entry.getValue().deepCopy());
    }
    return Collections.unmodifiableMap(copied);
  }

  private static Map<String, ObjectNode> copy(Map<String, ObjectNode> values) {
    LinkedHashMap<String, ObjectNode> copied = new LinkedHashMap<>();
    values.forEach((taskRef, sourceMap) -> copied.put(taskRef, sourceMap.deepCopy()));
    return Collections.unmodifiableMap(copied);
  }
}
