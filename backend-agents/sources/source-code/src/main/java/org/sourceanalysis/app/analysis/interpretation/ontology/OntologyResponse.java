package org.sourceanalysis.app.analysis.interpretation.ontology;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.networknt.schema.Schema;
import com.networknt.schema.SchemaRegistry;
import com.networknt.schema.SpecificationVersion;
import java.util.HashSet;
import java.util.Objects;
import java.util.Set;
import org.sourceanalysis.app.artifact.CanonicalJsonCodec;
import org.sourceanalysis.app.artifact.ImmutableBytes;

/** Immutable, validated ontology response with canonical persistence bytes. */
public final class OntologyResponse {
  private static final CanonicalJsonCodec CANONICAL_JSON = new CanonicalJsonCodec();

  private final ObjectNode value;
  private final ImmutableBytes canonicalJson;

  private OntologyResponse(ObjectNode value, ImmutableBytes canonicalJson) {
    this.value = value;
    this.canonicalJson = canonicalJson;
  }

  /**
   * Parses one strict external JSON value, validates it, and stores its canonical representation.
   */
  public static OntologyResponse parse(ImmutableBytes utf8Json, JsonNode schemaJson) {
    Objects.requireNonNull(utf8Json, "utf8Json");
    JsonNode parsed = CANONICAL_JSON.parseStrictJson(utf8Json);
    return fromParsed(parsed, schemaJson);
  }

  /** Reopens an already canonical persisted response and proves both canonicality and validity. */
  public static OntologyResponse reopen(ImmutableBytes canonicalUtf8Json, JsonNode schemaJson) {
    Objects.requireNonNull(canonicalUtf8Json, "canonicalUtf8Json");
    JsonNode parsed = CANONICAL_JSON.parseCanonical(canonicalUtf8Json);
    return fromParsed(parsed, schemaJson);
  }

  /** Returns a defensive JSON copy suitable for callers to inspect or modify. */
  public ObjectNode toJson() {
    return value.deepCopy();
  }

  /** Returns the canonical bytes that are safe to persist and later reopen. */
  public ImmutableBytes canonicalJson() {
    return ImmutableBytes.copyOf(canonicalJson.copyToByteArray());
  }

  private static OntologyResponse fromParsed(JsonNode parsed, JsonNode schemaJson) {
    Objects.requireNonNull(schemaJson, "schemaJson");
    if (!(parsed instanceof ObjectNode object)) {
      throw new IllegalArgumentException("ontology response must be a JSON object");
    }
    validateSchema(object, schemaJson);
    validateResponseLocalReferences(object);
    ObjectNode owned = object.deepCopy();
    return new OntologyResponse(owned, CANONICAL_JSON.encodeCanonical(owned));
  }

  private static void validateSchema(JsonNode value, JsonNode schemaJson) {
    Schema schema =
        SchemaRegistry.withDefaultDialect(SpecificationVersion.DRAFT_2020_12).getSchema(schemaJson);
    var errors = schema.validate(value);
    if (!errors.isEmpty()) {
      throw new IllegalArgumentException("ontology response violates its schema: " + errors);
    }
  }

  /**
   * Checks the response-local evidence registry. Cross-category semantic linkage intentionally
   * remains outside this transport contract, but a fact may never cite a nonexistent selection.
   */
  private static void validateResponseLocalReferences(ObjectNode value) {
    Set<String> selections = uniqueIds(value, "evidenceSelections", "selectionRef");
    uniqueIds(value, "facts", "factRef");
    uniqueIds(value, "conditions", "localId");
    uniqueIds(value, "sourceBindings", "localId");
    uniqueIds(value, "valueStages", "localId");
    uniqueIds(value, "businessCandidates", "candidateRef");
    uniqueIds(value, "quantityComparisons", "localId");
    uniqueIds(value, "unknowns", "localId");
    uniqueIds(value, "conflicts", "localId");

    for (JsonNode fact : value.withArray("facts")) {
      String selection = fact.path("evidenceSelectionRef").asText();
      if (!selections.contains(selection)) {
        throw new IllegalArgumentException(
            "fact references an unknown evidence selection: " + selection);
      }
    }
    ObjectNode ontology = (ObjectNode) value.get("ontology");
    for (String category : OntologyWireContract.ONTOLOGY_CATEGORIES) {
      uniqueIds(ontology, category, "localId");
    }
  }

  private static Set<String> uniqueIds(ObjectNode parent, String arrayName, String idName) {
    Set<String> ids = new HashSet<>();
    for (JsonNode item : parent.withArray(arrayName)) {
      String id = item.path(idName).asText();
      if (!ids.add(id)) {
        throw new IllegalArgumentException("duplicate " + idName + " in " + arrayName + ": " + id);
      }
    }
    return ids;
  }
}
