package org.sourceanalysis.app.analysis.knowledge;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.util.LinkedHashSet;
import java.util.Set;
import org.sourceanalysis.app.artifact.CanonicalJsonCodec;
import org.sourceanalysis.app.artifact.ImmutableBytes;

/** Strict canonical codec for candidate-unreviewed ontology catalog publications. */
public final class OntologyCatalogCodec {
  private static final CanonicalJsonCodec JSON = new CanonicalJsonCodec();
  private static final Set<String> REQUIRED =
      Set.of(
          "schemaVersion",
          "publicationState",
          "records",
          "auxiliaryRecords",
          "correspondences",
          "amendments",
          "conflicts",
          "resolvedReferences",
          "coverage",
          "isolatedFailures");
  private static final Set<String> OPTIONAL = Set.of("producerVersion");
  private static final Set<String> USE_FIELDS =
      Set.of(
          "schemaVersion",
          "sourceKey",
          "manifestSha256",
          "firstCheckpoint",
          "selectedScopeSha256",
          "publicationState",
          "candidateRecords",
          "programMetrics",
          "proposalRefs",
          "isolatedFailures");

  public ImmutableBytes encode(ObjectNode catalog) {
    return JSON.encodeCanonical(recordJson(catalog));
  }

  public ObjectNode decode(ImmutableBytes canonicalUtf8) {
    JsonNode value = JSON.parseCanonical(canonicalUtf8);
    if (!(value instanceof ObjectNode object)) {
      throw invalid();
    }
    return recordJson(object);
  }

  public ObjectNode recordJson(ObjectNode catalog) {
    if (catalog == null) {
      throw invalid();
    }
    Set<String> fields = new LinkedHashSet<>();
    catalog.fieldNames().forEachRemaining(fields::add);
    Set<String> permitted = new LinkedHashSet<>(REQUIRED);
    permitted.addAll(OPTIONAL);
    if (!fields.containsAll(REQUIRED)
        || !permitted.containsAll(fields)
        || !"ontology-catalog-v1".equals(text(catalog, "schemaVersion"))
        || !"CANDIDATE_UNREVIEWED".equals(text(catalog, "publicationState"))
        || !array(catalog, "records")
        || !array(catalog, "auxiliaryRecords")
        || !array(catalog, "correspondences")
        || !array(catalog, "amendments")
        || !array(catalog, "conflicts")
        || !array(catalog, "resolvedReferences")
        || !array(catalog, "isolatedFailures")
        || !(catalog.get("coverage") instanceof ObjectNode coverage)
        || !coverage.path("unreviewed").isBoolean()
        || !coverage.path("unreviewed").booleanValue()) {
      throw invalid();
    }
    if (catalog.has("producerVersion") && !catalog.path("producerVersion").isTextual()) {
      throw invalid();
    }
    return catalog.deepCopy();
  }

  public ObjectNode decodeUse(ImmutableBytes canonicalUtf8) {
    JsonNode value = JSON.parseCanonical(canonicalUtf8);
    if (!(value instanceof ObjectNode object)) throw invalid();
    return recordUseJson(object);
  }

  public ObjectNode recordUseJson(ObjectNode catalog) {
    if (catalog == null || !fields(catalog).equals(USE_FIELDS)
        || !"ontology-use-catalog-v1".equals(text(catalog, "schemaVersion"))
        || !"CANDIDATE_UNREVIEWED".equals(text(catalog, "publicationState"))
        || !hash(catalog, "manifestSha256")
        || !hash(catalog, "selectedScopeSha256")
        || !(catalog.get("firstCheckpoint") instanceof ObjectNode)
        || !array(catalog, "candidateRecords")
        || !array(catalog, "programMetrics")
        || !array(catalog, "proposalRefs")
        || !array(catalog, "isolatedFailures")) {
      throw invalid();
    }
    return catalog.deepCopy();
  }

  private static boolean array(ObjectNode value, String field) {
    return value.get(field) instanceof ArrayNode;
  }

  private static String text(ObjectNode value, String field) {
    JsonNode node = value.get(field);
    if (node == null || !node.isTextual() || node.textValue().isBlank()) {
      throw invalid();
    }
    return node.textValue();
  }

  private static Set<String> fields(ObjectNode value) {
    Set<String> result = new LinkedHashSet<>();
    value.fieldNames().forEachRemaining(result::add);
    return result;
  }

  private static boolean hash(ObjectNode value, String field) {
    JsonNode node = value.get(field);
    return node != null && node.isTextual() && node.textValue().matches("[0-9a-f]{64}");
  }

  private static IllegalArgumentException invalid() {
    return new IllegalArgumentException("ontology catalog is invalid");
  }
}
