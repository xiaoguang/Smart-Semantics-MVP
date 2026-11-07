package org.sourceanalysis.app.analysis.knowledge;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Read-only semantic projection of an already verified, public current business view. */
public final class OntologyBusinessReadingProjection {
  private OntologyBusinessReadingProjection() {}

  public static ObjectNode project(ObjectNode catalog) {
    JsonNode derived = catalog.path("derivedView").isObject() ? catalog.path("derivedView") : catalog;
    OntologyCatalogPublisher.requireCurrentPublicSafety(derived, "/derivedView");
    if (!derived.path("effectiveCatalog").isObject())
      throw new IllegalArgumentException("business reading catalog required");
    ObjectNode result = JsonNodeFactory.instance.objectNode();
    for (String field : List.of("schemaVersion", "semanticCorrespondenceResolution",
        "businessReadinessAssessment", "semanticRelationCompletion", "presentationData", "memberEvidence", "dispositions")) {
      if (derived.has(field)) result.set(field, derived.path(field));
    }
    JsonNode basis = catalog.path("sourceBasis").isObject()
        ? catalog.path("sourceBasis") : derived.path("sourceBasis");
    if (basis.isObject()) {
      OntologyCatalogPublisher.requireCurrentPublicSafety(basis, "/sourceBasis");
      result.set("sourceBasis", basis);
    }
    JsonNode source = derived.path("effectiveCatalog");
    ObjectNode effective = result.putObject("effectiveCatalog");
    source.fields().forEachRemaining(field -> {
      if (!"records".equals(field.getKey())) effective.set(field.getKey(), field.getValue());
    });
    JsonNode resolution = derived.path("semanticCorrespondenceResolution");
    Set<String> quantityRefs = new HashSet<>();
    for (JsonNode presentation : resolution.path("quantityPresentations"))
      quantityRefs.add(presentation.path("recordRef").asText());
    ArrayNode records = effective.putArray("records");
    for (JsonNode original : source.path("records")) {
      if (!original.isObject()) throw new IllegalArgumentException("business reading record required");
      String id = original.path("id").asText(original.path("key").asText());
      records.add(quantityRefs.contains(id)
          ? OntologyRelationSemanticCompletion.quantityReadingRecord(original, resolution)
          : original);
    }
    return result;
  }
}
