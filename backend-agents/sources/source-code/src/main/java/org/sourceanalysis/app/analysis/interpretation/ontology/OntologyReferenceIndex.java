package org.sourceanalysis.app.analysis.interpretation.ontology;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Typed response-local registry. Bare identifiers are intentionally never global. */
public final class OntologyReferenceIndex {
  private static final Map<String, String> ROOT =
      Map.ofEntries(
          Map.entry("evidenceSelections", "selectionRef"), Map.entry("facts", "factRef"),
          Map.entry("conditions", "localId"), Map.entry("sourceBindings", "localId"),
          Map.entry("valueStages", "localId"), Map.entry("businessCandidates", "candidateRef"),
          Map.entry("typeAssessments", "candidateRef"), Map.entry("quantityComparisons", "localId"),
          Map.entry("locationReviews", "locationRef"), Map.entry("valueSummaries", "quantityRef"),
          Map.entry("correspondences", "localId"), Map.entry("amendments", "localId"),
          Map.entry("unknowns", "localId"), Map.entry("conflicts", "localId"));

  private final Map<String, Map<String, JsonNode>> values = new LinkedHashMap<>();
  private final List<String> duplicates = new ArrayList<>();

  private OntologyReferenceIndex(ObjectNode root) {
    ROOT.forEach((category, field) -> add(category, root.path(category), field));
    JsonNode ontology = root.path("ontology");
    for (String category : OntologyWireContract.ONTOLOGY_CATEGORIES)
      add(category, ontology.path(category), "localId");
  }

  public static OntologyReferenceIndex of(ObjectNode root) {
    return new OntologyReferenceIndex(root);
  }

  public boolean has(String category, String id) {
    return id != null && values.getOrDefault(category, Map.of()).containsKey(id);
  }

  public JsonNode get(String category, String id) {
    return values.getOrDefault(category, Map.of()).get(id);
  }

  public Set<String> ids(String category) {
    return Set.copyOf(values.getOrDefault(category, Map.of()).keySet());
  }

  public Set<String> categories() {
    return Set.copyOf(values.keySet());
  }

  public List<String> duplicates() {
    return List.copyOf(duplicates);
  }

  private void add(String category, JsonNode array, String idField) {
    Map<String, JsonNode> categoryValues =
        values.computeIfAbsent(category, ignored -> new LinkedHashMap<>());
    if (!array.isArray()) return;
    for (JsonNode item : array) {
      JsonNode value = item.get(idField);
      if (value == null || !value.isTextual() || value.textValue().isBlank()) continue;
      String id = value.textValue();
      if (categoryValues.putIfAbsent(id, item) != null) duplicates.add(category + ":" + id);
    }
  }
}
