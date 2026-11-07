package org.sourceanalysis.app.analysis.interpretation.ontology;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.sourceanalysis.app.artifact.ImmutableBytes;

class OntologyResponseContractTest {
  private static final String TASK = "entry-task-1";
  private static final String OTHER_TASK = "entry-task-2";
  private static final List<String> ROOT_ARRAYS =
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
  private static final List<String> ONTOLOGY_CATEGORIES =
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
  void generatedSchemaFreezesTaskAndInputReferenceEnums() {
    JsonNode schema =
        OntologySchemaFactory.forTask(
            TASK, set("m-1", "m-2"), set("u-1"), set("l-1", "l-2"), Map.of());

    assertThat(schema.at("/properties/taskRef/const").asText()).isEqualTo(TASK);
    assertThat(
            values(
                referenceEnum(
                    schema, "/properties/evidenceSelections/items/properties/materialRef")))
        .containsExactlyInAnyOrder("m-1", "m-2");
    assertThat(
            values(referenceEnum(schema, "/properties/evidenceSelections/items/properties/useRef")))
        .containsExactly("u-1");
    assertThat(
            values(
                referenceEnum(
                    schema, "/properties/evidenceSelections/items/properties/locationRef")))
        .containsExactlyInAnyOrder("l-1", "l-2");
  }

  @Test
  void emptyResponseIsClosedAndCanonicalRoundTripIsStable() {
    ObjectNode json = emptyResponse(TASK);
    JsonNode schema = OntologySchemaFactory.forTask(TASK, Set.of(), Set.of(), Set.of(), Map.of());

    OntologyResponse first = OntologyResponse.parse(utf8(" \n" + json + "\n "), schema);
    OntologyResponse second = OntologyResponse.parse(first.canonicalJson(), schema);

    assertThat(first.toJson()).isEqualTo(json);
    assertThat(second.toJson()).isEqualTo(first.toJson());
    assertThat(second.canonicalJson()).isEqualTo(first.canonicalJson());
    assertThat(second.toJson().has("schemaVersion")).isFalse();
    assertThat(json.get("ontology").isObject()).isTrue();
    assertThat(ROOT_ARRAYS).allSatisfy(name -> assertThat(json.get(name).isArray()).isTrue());
    assertThat(ONTOLOGY_CATEGORIES)
        .allSatisfy(name -> assertThat(json.get("ontology").get(name).isArray()).isTrue());
  }

  @Test
  void toJsonIsDefensive() {
    ObjectNode json = emptyResponse(TASK);
    JsonNode schema = OntologySchemaFactory.forTask(TASK, Set.of(), Set.of(), Set.of(), Map.of());
    OntologyResponse response = OntologyResponse.parse(utf8(json.toString()), schema);

    response.toJson().withArray("facts").addObject().put("invented", true);

    assertThat(response.toJson()).isEqualTo(json);
    assertThat(response.canonicalJson())
        .isEqualTo(new org.sourceanalysis.app.artifact.CanonicalJsonCodec().encodeCanonical(json));
  }

  @Test
  void strictParserRejectsDuplicateTrailingMissingAndExtraRootJson() {
    JsonNode schema = OntologySchemaFactory.forTask(TASK, Set.of(), Set.of(), Set.of(), Map.of());
    String valid = emptyResponse(TASK).toString();

    assertThatThrownBy(
            () ->
                OntologyResponse.parse(
                    utf8(
                        valid.replaceFirst(
                            "\"taskRef\"", "\"taskRef\":\"entry-task-1\",\"taskRef\"")),
                    schema))
        .isInstanceOf(RuntimeException.class);
    assertThatThrownBy(() -> OntologyResponse.parse(utf8(valid + " {}"), schema))
        .isInstanceOf(RuntimeException.class);
    assertThatThrownBy(
            () ->
                OntologyResponse.parse(
                    utf8(valid.replace("\"taskRef\":\"entry-task-1\",", "")), schema))
        .isInstanceOf(RuntimeException.class);
    assertThatThrownBy(
            () ->
                OntologyResponse.parse(
                    utf8(valid.substring(0, valid.length() - 1) + ",\"unexpected\":[]}"), schema))
        .isInstanceOf(RuntimeException.class);
  }

  @Test
  void strictParserRejectsWrongTaskMissingOrExtraNestedOntologyCategory() {
    JsonNode schema = OntologySchemaFactory.forTask(TASK, Set.of(), Set.of(), Set.of(), Map.of());

    assertThatThrownBy(
            () -> OntologyResponse.parse(utf8(emptyResponse(OTHER_TASK).toString()), schema))
        .isInstanceOf(RuntimeException.class);
    ObjectNode missing = emptyResponse(TASK);
    ((ObjectNode) missing.get("ontology")).remove("metrics");
    assertThatThrownBy(() -> OntologyResponse.parse(utf8(missing.toString()), schema))
        .isInstanceOf(RuntimeException.class);
    ObjectNode extra = emptyResponse(TASK);
    ((ObjectNode) extra.get("ontology")).putArray("notAClosedCategory");
    assertThatThrownBy(() -> OntologyResponse.parse(utf8(extra.toString()), schema))
        .isInstanceOf(RuntimeException.class);
  }

  @Test
  void scopeAssessmentRequiresSummaryLimitationsAndAllowedConclusion() {
    JsonNode schema = OntologySchemaFactory.forTask(TASK, Set.of(), Set.of(), Set.of(), Map.of());
    ObjectNode missingSummary = emptyResponse(TASK);
    ((ObjectNode) missingSummary.get("scopeAssessment")).remove("summary");
    assertThatThrownBy(() -> OntologyResponse.parse(utf8(missingSummary.toString()), schema))
        .isInstanceOf(RuntimeException.class);
    ObjectNode badConclusion = emptyResponse(TASK);
    ((ObjectNode) badConclusion.get("scopeAssessment")).put("conclusion", "SUPPORTED");
    assertThatThrownBy(() -> OntologyResponse.parse(utf8(badConclusion.toString()), schema))
        .isInstanceOf(RuntimeException.class);
  }

  @Test
  void parserRejectsOutOfCatalogReferencesAndMalformedFactRecords() {
    JsonNode schema =
        OntologySchemaFactory.forTask(
            TASK, set("material-1"), set("use-1"), set("location-1"), Map.of());
    ObjectNode inventedSelection = emptyResponse(TASK);
    inventedSelection
        .withArray("evidenceSelections")
        .addObject()
        .put("materialRef", "material-404")
        .put("useRef", "use-404")
        .put("locationRef", "location-404")
        .put("quote", "not frozen evidence");
    assertThatThrownBy(() -> OntologyResponse.parse(utf8(inventedSelection.toString()), schema))
        .isInstanceOf(RuntimeException.class);

    ObjectNode inventedFact = emptyResponse(TASK);
    inventedFact
        .withArray("facts")
        .addObject()
        .put("factRef", "fact-1")
        .put("observation", "an unobserved payment completed")
        .put("evidenceSelectionRef", "selection-404");
    assertThatThrownBy(() -> OntologyResponse.parse(utf8(inventedFact.toString()), schema))
        .isInstanceOf(RuntimeException.class);
  }

  private static ObjectNode emptyResponse(String taskRef) {
    ObjectNode root = JsonNodeFactory.instance.objectNode().put("taskRef", taskRef);
    ROOT_ARRAYS.forEach(root::putArray);
    ObjectNode ontology = root.putObject("ontology");
    ONTOLOGY_CATEGORIES.forEach(ontology::putArray);
    ObjectNode assessment =
        root.putObject("scopeAssessment")
            .put("summary", "No business facts are supported by this empty fixture.")
            .put("conclusion", "NO_BUSINESS_LINK_SUPPORTED");
    assessment.putArray("limitations");
    return root;
  }

  private static List<String> values(JsonNode array) {
    List<String> values = new ArrayList<>();
    array.forEach(
        node -> {
          if (!node.isNull()) values.add(node.asText());
        });
    return values;
  }

  private static JsonNode referenceEnum(JsonNode schema, String pointer) {
    JsonNode node = schema.at(pointer);
    while (node.has("$ref")) {
      node = schema.at(node.path("$ref").asText().substring(1));
    }
    if (node.has("anyOf")) {
      for (JsonNode branch : node.path("anyOf")) {
        JsonNode resolved = branch;
        while (resolved.has("$ref"))
          resolved = schema.at(resolved.path("$ref").asText().substring(1));
        if (resolved.has("enum")) return resolved.path("enum");
      }
    }
    return node.path("enum");
  }

  private static Set<String> set(String... values) {
    return new LinkedHashSet<>(List.of(values));
  }

  private static ImmutableBytes utf8(String text) {
    return ImmutableBytes.copyOf(text.getBytes(StandardCharsets.UTF_8));
  }
}
