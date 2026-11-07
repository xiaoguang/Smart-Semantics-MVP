package org.sourceanalysis.app.analysis.interpretation.ontology;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.sourceanalysis.app.artifact.CanonicalJsonCodec;

class OntologyFirstRoundAndSchemaContractTest {
  private static final JsonNodeFactory J = JsonNodeFactory.instance;
  private static final List<String> ROOT =
      List.of(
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
          "conflicts");
  private static final List<String> CATEGORIES =
      List.of(
          "objectTypes",
          "identityCandidates",
          "properties",
          "relations",
          "actions",
          "rules",
          "processes",
          "dimensions",
          "measures",
          "metrics");

  @Test
  void firstRoundInputsFreezesTwoCompleteRawSnapshotsAndEmitsExactPairShape() {
    FirstRoundInputs none = FirstRoundInputs.none();
    assertThat(none.isPair()).isFalse();
    assertThat(none.toJson()).isEmpty();

    ObjectNode left = complete("left-task");
    ObjectNode right = complete("right-task");
    FirstRoundInputs pair =
        FirstRoundInputs.pair(
            left, J.objectNode().put("status", "VALIDATED"),
            right, J.objectNode().put("status", "VALIDATED"));

    assertThat(pair.isPair()).isTrue();
    assertThat(pair.leftResponse()).isEqualTo(left);
    assertThat(pair.rightResponse()).isEqualTo(right);
    assertThat(pair.toJson()).hasSize(2);
    assertThat(pair.toJson().get(0).fieldNames())
        .toIterable()
        .containsExactly("side", "response", "validation");
    assertThat(pair.toJson().get(0).path("side").asText()).isEqualTo("left");
    assertThat(pair.toJson().get(1).path("side").asText()).isEqualTo("right");

    pair.leftResponse().put("taskRef", "changed");
    assertThat(pair.leftResponse().path("taskRef").asText()).isEqualTo("left-task");
    left.put("taskRef", "changed-again");
    assertThat(pair.toJson().get(0).path("response").path("taskRef").asText())
        .isEqualTo("left-task");

    assertThatThrownBy(
            () ->
                FirstRoundInputs.pair(
                    complete("same-task"), J.objectNode(), complete("same-task"), J.objectNode()))
        .isInstanceOf(IllegalArgumentException.class);
    assertThatThrownBy(
            () ->
                FirstRoundInputs.pair(
                    complete(""), J.objectNode(), complete("right-task"), J.objectNode()))
        .isInstanceOf(IllegalArgumentException.class);
  }

  @Test
  void schemaFreezesCatalogsPairSidesDeclarationsAndInlineProcessStages() {
    JsonNode single =
        OntologySchemaFactory.forTask(
            "single-task", Set.of(), Set.of(), Set.of(), Set.of(), FirstRoundInputs.none());
    assertThat(single.at("/properties/correspondences/maxItems").asInt()).isZero();
    assertThat(single.at("/properties/amendments/maxItems").asInt()).isZero();
    assertThat(single.toString()).doesNotContain("\"not\"");
    assertThat(
            enumValues(
                single, single.at("/properties/sourceBindings/items/properties/declarationRef")))
        .containsExactly((String) null);
    assertThat(single.at("/$defs/condition/properties/useRefs/maxItems").asInt()).isZero();

    ObjectNode left = complete("left-task");
    ObjectNode right = complete("right-task");
    addObjectType(left, "same-id");
    addObjectType(left, "left-only");
    addObjectType(right, "same-id");
    addObjectType(right, "right-only");
    JsonNode pair =
        OntologySchemaFactory.forTask(
            "pair-task",
            Set.of("material"),
            Set.of("use"),
            Set.of("location"),
            Set.of("decl"),
            FirstRoundInputs.pair(left, J.objectNode(), right, J.objectNode()));

    assertThat(pair.at("/properties/correspondences/maxItems").isMissingNode()).isTrue();
    assertThat(pair.at("/properties/amendments/maxItems").isMissingNode()).isTrue();
    assertThat(pair.at("/properties/correspondences/items/properties/leftTaskRef/const").asText())
        .isEqualTo("left-task");
    assertThat(pair.at("/properties/correspondences/items/properties/rightTaskRef/const").asText())
        .isEqualTo("right-task");
    assertThat(
            enumValues(pair, pair.at("/properties/correspondences/items/properties/leftObjectRef")))
        .contains("left-only", "same-id")
        .doesNotContain("right-only");
    assertThat(
            enumValues(
                pair, pair.at("/properties/correspondences/items/properties/rightObjectRef")))
        .contains("right-only", "same-id")
        .doesNotContain("left-only");
    assertThat(
            enumValues(
                pair,
                pair.at(
                    "/properties/correspondences/items/properties/priorEntityRefs/properties/left/items")))
        .contains("left-only", "same-id")
        .doesNotContain("right-only");
    assertThat(
            enumValues(
                pair,
                pair.at(
                    "/properties/correspondences/items/properties/priorEntityRefs/properties/right/items")))
        .contains("right-only", "same-id")
        .doesNotContain("left-only");
    assertThat(
            enumValues(pair, pair.at("/properties/sourceBindings/items/properties/declarationRef")))
        .contains("decl")
        .containsNull()
        .doesNotContain("invented");

    JsonNode process = pair.at("/$defs/process");
    assertThat(process.at("/properties/stageRefs").isMissingNode()).isTrue();
    assertThat(process.at("/properties/stages/items/required"))
        .extracting(JsonNode::asText)
        .contains("localId", "name", "useRefs", "actionRefs", "conditionRefs", "factRefs");
    assertThat(pair.at("/$defs/valueStage/properties/stageRefs").isMissingNode()).isTrue();
  }

  @Test
  void explicitTenCategoryFixtureHasStableCanonicalRoundTrip() {
    ObjectNode fixture = complete("roundtrip-task");
    JsonNode schema =
        OntologySchemaFactory.forTask(
            "roundtrip-task", Set.of(), Set.of(), Set.of(), Set.of(), FirstRoundInputs.none());
    CanonicalJsonCodec codec = new CanonicalJsonCodec();
    OntologyResponse first = OntologyResponse.parse(codec.encodeCanonical(fixture), schema);
    OntologyResponse reopened = OntologyResponse.reopen(first.canonicalJson(), schema);
    assertThat(reopened.toJson()).isEqualTo(fixture);
    assertThat(reopened.canonicalJson()).isEqualTo(first.canonicalJson());
    assertThat(CATEGORIES)
        .allSatisfy(category -> assertThat(fixture.path("ontology").path(category)).isNotNull());
  }

  private static ObjectNode complete(String task) {
    ObjectNode root = J.objectNode().put("taskRef", task);
    ROOT.forEach(root::putArray);
    ObjectNode ontology = root.putObject("ontology");
    CATEGORIES.forEach(ontology::putArray);
    root.putObject("scopeAssessment")
        .put("summary", "Explicit fixture")
        .put("conclusion", "INSUFFICIENT_EVIDENCE")
        .putArray("limitations");

    ontology.withArray("objectTypes").add(objectType());
    ontology.withArray("identityCandidates").add(identity());
    ontology.withArray("properties").add(property());
    ontology.withArray("relations").add(relation());
    ontology.withArray("actions").add(action());
    ontology.withArray("rules").add(rule());
    ontology.withArray("processes").add(process());
    ontology.withArray("dimensions").add(dimension());
    ontology.withArray("measures").add(measure());
    ontology.withArray("metrics").add(metric());
    return root;
  }

  private static ObjectNode base(String id) {
    ObjectNode n = J.objectNode();
    n.put("localId", id);
    n.put("name", id);
    n.put("meaning", "meaning");
    n.put("nature", "ANALYSIS_PROPOSAL");
    n.putArray("useRefs");
    n.putArray("conditionRefs");
    n.putArray("factRefs");
    n.putArray("limitations");
    return n;
  }

  private static ObjectNode objectType() {
    ObjectNode n = base("object-1");
    n.put("businessThing", "order");
    n.put("responsibility", "owns orders");
    n.put("instanceHandling", "one instance");
    n.put("modelingKind", "ENTITY");
    n.putNull("baseObjectRef");
    n.putArray("typeDiscriminators");
    n.putArray("candidateRefs");
    return n;
  }

  private static ObjectNode identity() {
    ObjectNode n = base("identity-1");
    n.put("objectRef", "object-1");
    n.putArray("fields");
    n.put("role", "business key");
    n.put("uniqueScope", "order");
    n.put("uniquenessStatus", "UNKNOWN");
    n.put("generation", "source");
    n.putArray("usages");
    return n;
  }

  private static ObjectNode property() {
    ObjectNode n = base("property-1");
    n.put("ownerObjectRef", "object-1");
    n.put("fieldExpression", "id");
    n.put("dataType", "string");
    n.put("propertyRole", "identifier");
    n.putArray("valueDomain");
    n.putNull("defaultValue");
    n.putArray("readConditionRefs");
    n.putArray("writeConditionRefs");
    return n;
  }

  private static ObjectNode relation() {
    ObjectNode n = base("relation-1");
    n.put("sourceObjectRef", "object-1");
    n.put("targetObjectRef", "object-1");
    n.putNull("sourceCandidateRef");
    n.putNull("targetCandidateRef");
    n.put("direction", "self");
    n.put("carrier", "id");
    n.put("mechanism", "reference");
    n.put("optional", false);
    ObjectNode nested = n.putObject("cardinality");
    nested.put("minimum", "0");
    nested.put("maximum", "many");
    nested.putArray("basisRefs");
    return n;
  }

  private static ObjectNode action() {
    ObjectNode n = base("action-1");
    n.putArray("participantObjectRefs");
    n.putArray("triggers");
    n.putArray("inputRefs");
    n.putArray("preconditionRefs");
    n.put("operation", "read");
    n.putArray("outputRefs");
    n.putArray("changes");
    n.put("rejection", "unknown");
    n.putArray("sideEffects");
    n.put("path", "path");
    n.putArray("ruleRefs");
    n.withArray("participantObjectRefs").add("object-1");
    n.withArray("ruleRefs").add("rule-1");
    return n;
  }

  private static ObjectNode rule() {
    ObjectNode n = base("rule-1");
    n.putArray("actionRefs");
    n.putArray("objectRefs");
    n.set("predicate", expression());
    n.put("onSatisfied", "continue");
    n.put("onRejected", "stop");
    n.put("exceptionHandling", "unknown");
    n.put("defaultHandling", "unknown");
    n.put("ordering", "source");
    n.putArray("configurationRefs");
    n.putArray("loopConditionRefs");
    n.withArray("actionRefs").add("action-1");
    n.withArray("objectRefs").add("object-1");
    ((ObjectNode) n.get("predicate")).put("operator", "EQ");
    return n;
  }

  private static ObjectNode process() {
    ObjectNode n = base("process-1");
    n.put("scenario", "scenario");
    n.putArray("stages");
    n.putArray("entryConditionRefs");
    n.putArray("exitConditionRefs");
    n.putArray("actionRefs");
    n.putArray("handoffs");
    n.putArray("transitions");
    n.put("result", "result");
    n.putArray("gaps");
    n.withArray("actionRefs").add("action-1");
    ObjectNode stage = n.withArray("stages").addObject();
    stage.put("localId", "business-stage-1").put("name", "read");
    stage.putArray("useRefs");
    stage.putArray("actionRefs").add("action-1");
    stage.putArray("conditionRefs");
    stage.putArray("factRefs");
    return n;
  }

  private static ObjectNode dimension() {
    ObjectNode n = base("dimension-1");
    n.put("observedObjectRef", "object-1");
    n.putArray("propertyRefs");
    n.putArray("relationRefs");
    n.putArray("values");
    n.putArray("hierarchies");
    n.putArray("usage");
    n.put("granularity", "one");
    n.put("scope", "source");
    n.withArray("propertyRefs").add("property-1");
    n.withArray("relationRefs").add("relation-1");
    return n;
  }

  private static ObjectNode measure() {
    ObjectNode n = base("measure-1");
    n.putArray("objectRefs");
    n.put("role", "count");
    n.putArray("sourceBindingRefs");
    n.set("expression", expression());
    n.putArray("selfBindingRefs");
    n.putArray("directInputBindings");
    n.putArray("stageRefs");
    n.put("granularity", "row");
    n.put("aggregation", "count");
    n.putArray("filterConditionRefs");
    n.putArray("joinRelationRefs");
    n.put("deduplication", "none");
    n.put("timeContext", "none");
    n.put("unit", "count");
    n.put("conversion", "none");
    n.put("nullHandling", "ignore");
    n.put("defaultHandling", "none");
    n.put("rounding", "none");
    n.put("postProcessing", "none");
    n.putArray("observationExitRefs");
    return n;
  }

  private static ObjectNode metric() {
    ObjectNode n = base("metric-1");
    n.put("businessQuestion", "how many?");
    n.put("metricNature", "ANALYSIS_PROPOSAL");
    n.set("expression", expression());
    n.putArray("operandRefs");
    n.putArray("measureRefs");
    n.putArray("dimensionRefs");
    n.put("granularity", "row");
    n.put("scope", "source");
    n.put("unit", "count");
    n.putArray("filterConditionRefs");
    n.put("timeContext", "none");
    n.putArray("boundaries");
    n.putArray("comparisonRefs");
    n.withArray("measureRefs").add("measure-1");
    n.withArray("operandRefs").add("measure-1");
    n.withArray("dimensionRefs").add("dimension-1");
    ((ObjectNode) n.get("expression")).withArray("operands").removeAll();
    ((ObjectNode) n.get("expression"))
        .withArray("operands")
        .addObject()
        .put("kind", "MEASURE")
        .put("measureRef", "measure-1");
    ((ObjectNode) n.get("expression"))
        .withArray("operands")
        .addObject()
        .put("kind", "CONSTANT")
        .put("value", "0");
    return n;
  }

  private static ObjectNode expression() {
    ObjectNode n = J.objectNode();
    n.put("operator", "ADD");
    n.putArray("operands");
    n.putNull("resultBindingRef");
    n.putArray("conditionRefs");
    n.putNull("sourceExpression");
    n.putNull("gap");
    n.withArray("operands").addObject().put("kind", "CONSTANT").put("value", "0");
    n.withArray("operands").addObject().put("kind", "CONSTANT").put("value", "0");
    return n;
  }

  private static void addObjectType(ObjectNode response, String id) {
    ((ObjectNode) response.get("ontology")).withArray("objectTypes").addObject().put("localId", id);
  }

  private static List<String> enumValues(JsonNode schema, JsonNode node) {
    while (node.has("$ref")) node = schema.at(node.path("$ref").asText().substring(1));
    List<String> values = new ArrayList<>();
    if (node.has("enum")) {
      node.get("enum").forEach(value -> values.add(value.isNull() ? null : value.asText()));
    }
    if (node.has("anyOf"))
      node.get("anyOf").forEach(value -> values.addAll(enumValues(schema, value)));
    if ("null".equals(node.path("type").asText())) values.add(null);
    return values;
  }
}
