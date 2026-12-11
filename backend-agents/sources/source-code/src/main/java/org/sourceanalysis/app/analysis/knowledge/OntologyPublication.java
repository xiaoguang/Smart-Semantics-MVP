package org.sourceanalysis.app.analysis.knowledge;

import com.fasterxml.jackson.databind.node.ObjectNode;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import org.sourceanalysis.app.artifact.ModulePublicationReference;

/**
 * Immutable result of a receipt-last ontology catalog publication.
 * For the shared-body format, catalog is the business/header projection; the complete carrier
 * lives in the checkpoint artifact and its task manifest is reopened through the strict reader.
 */
public record OntologyPublication(
    ObjectNode catalog,
    ObjectNode coverage,
    Map<String, ObjectNode> sourceMaps,
    ObjectNode admission,
    ModulePublicationReference checkpoint) {

  public OntologyPublication {
    catalog = copy(catalog, "catalog");
    coverage = copy(coverage, "coverage");
    admission = copy(admission, "admission");
    checkpoint = Objects.requireNonNull(checkpoint, "checkpoint");
    sourceMaps = freeze(sourceMaps);
  }

  @Override
  public ObjectNode catalog() {
    return catalog.deepCopy();
  }

  @Override
  public ObjectNode coverage() {
    return coverage.deepCopy();
  }

  @Override
  public ObjectNode admission() {
    return admission.deepCopy();
  }

  @Override
  public Map<String, ObjectNode> sourceMaps() {
    return freeze(sourceMaps);
  }

  private static ObjectNode copy(ObjectNode value, String name) {
    return Objects.requireNonNull(value, name).deepCopy();
  }

  private static Map<String, ObjectNode> freeze(Map<String, ObjectNode> values) {
    Objects.requireNonNull(values, "source maps");
    Map<String, ObjectNode> result = new LinkedHashMap<>();
    values.forEach(
        (key, value) -> {
          if (key == null
              || key.isBlank()
              || value == null
              || result.putIfAbsent(key, value.deepCopy()) != null) {
            throw new IllegalArgumentException("ontology source maps are invalid");
          }
        });
    return Collections.unmodifiableMap(result);
  }
}
