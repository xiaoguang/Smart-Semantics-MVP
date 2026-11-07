package org.sourceanalysis.app.analysis.interpretation.ontology;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.util.LinkedHashSet;
import java.util.Objects;
import java.util.Set;

/** Immutable first-round response snapshots supplied only to a pair task. */
public final class FirstRoundInputs {
  private static final JsonNodeFactory JSON = JsonNodeFactory.instance;
  private static final Set<String> ROOT_FIELDS =
      Set.of(
          "taskRef",
          "evidenceSelections",
          "facts",
          "conditions",
          "sourceBindings",
          "valueStages",
          "businessCandidates",
          "typeAssessments",
          "quantityComparisons",
          "locationReviews",
          "valueSummaries",
          "correspondences",
          "amendments",
          "unknowns",
          "conflicts",
          "ontology",
          "scopeAssessment");

  private final Snapshot left;
  private final Snapshot right;

  private FirstRoundInputs(Snapshot left, Snapshot right) {
    this.left = left;
    this.right = right;
  }

  public static FirstRoundInputs none() {
    return new FirstRoundInputs(null, null);
  }

  public static FirstRoundInputs pair(
      JsonNode leftResponse,
      JsonNode leftValidation,
      JsonNode rightResponse,
      JsonNode rightValidation) {
    Snapshot left = new Snapshot(copyResponse(leftResponse), copyValidation(leftValidation));
    Snapshot right = new Snapshot(copyResponse(rightResponse), copyValidation(rightValidation));
    if (left.response.path("taskRef").asText().equals(right.response.path("taskRef").asText())) {
      throw new IllegalArgumentException("first-round task references must be distinct");
    }
    return new FirstRoundInputs(left, right);
  }

  public boolean isPair() {
    return left != null;
  }

  public ObjectNode leftResponse() {
    return snapshot("left").response.deepCopy();
  }

  public ObjectNode rightResponse() {
    return snapshot("right").response.deepCopy();
  }

  public ObjectNode leftValidation() {
    return snapshot("left").validation.deepCopy();
  }

  public ObjectNode rightValidation() {
    return snapshot("right").validation.deepCopy();
  }

  /** Exact deterministic transport shape: NONE is [], otherwise left followed by right. */
  public ArrayNode toJson() {
    ArrayNode result = JSON.arrayNode();
    if (!isPair()) return result;
    result.add(snapshotJson("left", left));
    result.add(snapshotJson("right", right));
    return result;
  }

  private Snapshot snapshot(String side) {
    if (!isPair()) throw new IllegalStateException("first-round inputs are absent: " + side);
    return "left".equals(side) ? left : right;
  }

  private static ObjectNode snapshotJson(String side, Snapshot snapshot) {
    ObjectNode value = JSON.objectNode();
    value.put("side", side);
    value.set("response", snapshot.response.deepCopy());
    value.set("validation", snapshot.validation.deepCopy());
    return value;
  }

  /* This deliberately checks only transport closure. Semantic repair is a later-round concern. */
  private static ObjectNode copyResponse(JsonNode raw) {
    if (!(raw instanceof ObjectNode root)) {
      throw new IllegalArgumentException("first-round response must be an object");
    }
    requireExactFields(root, ROOT_FIELDS, "first-round response");
    JsonNode task = root.get("taskRef");
    if (!task.isTextual() || task.textValue().isBlank()) {
      throw new IllegalArgumentException("first-round response taskRef must be nonblank");
    }
    for (String name : OntologyWireContract.ROOT_ARRAYS) requireArray(root.get(name), name);
    if (!(root.get("ontology") instanceof ObjectNode ontology)) {
      throw new IllegalArgumentException("first-round response ontology must be an object");
    }
    requireExactFields(
        ontology, new LinkedHashSet<>(OntologyWireContract.ONTOLOGY_CATEGORIES), "ontology");
    for (String category : OntologyWireContract.ONTOLOGY_CATEGORIES)
      requireArray(ontology.get(category), category);
    if (!(root.get("scopeAssessment") instanceof ObjectNode scope)) {
      throw new IllegalArgumentException("first-round response scopeAssessment must be an object");
    }
    requireExactFields(scope, Set.of("summary", "conclusion", "limitations"), "scopeAssessment");
    if (!scope.path("summary").isTextual() || !scope.path("conclusion").isTextual()) {
      throw new IllegalArgumentException("first-round scopeAssessment must contain text fields");
    }
    requireArray(scope.get("limitations"), "scopeAssessment.limitations");
    return root.deepCopy();
  }

  private static ObjectNode copyValidation(JsonNode raw) {
    if (!(raw instanceof ObjectNode object)) {
      throw new IllegalArgumentException("first-round validation snapshot must be an object");
    }
    return object.deepCopy();
  }

  private static void requireArray(JsonNode value, String name) {
    if (!(value instanceof ArrayNode))
      throw new IllegalArgumentException(name + " must be an array");
  }

  private static void requireExactFields(ObjectNode value, Set<String> expected, String name) {
    Set<String> actual = new LinkedHashSet<>();
    value.fieldNames().forEachRemaining(actual::add);
    if (!actual.equals(expected)) throw new IllegalArgumentException(name + " is not closed");
  }

  private record Snapshot(ObjectNode response, ObjectNode validation) {
    private Snapshot {
      response = Objects.requireNonNull(response, "response");
      validation = Objects.requireNonNull(validation, "validation");
    }
  }
}
