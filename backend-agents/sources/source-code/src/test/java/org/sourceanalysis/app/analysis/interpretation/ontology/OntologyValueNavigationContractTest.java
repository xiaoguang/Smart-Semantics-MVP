package org.sourceanalysis.app.analysis.interpretation.ontology;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.StreamSupport;
import org.junit.jupiter.api.Test;

class OntologyValueNavigationContractTest {
  private static final ObjectMapper JSON = new ObjectMapper();

  @Test
  void findsExplicitJavaAndJavascriptNumericCandidatesWithoutRuntimeClaims() {
    String javaBody =
        "class Example {\n"
            + "  BigDecimal calculate(int formAmount) {\n"
            + "    BigDecimal localAmount = new BigDecimal(\"2\");\n"
            + "    int count = formAmount;\n"
            + "    localAmount = formAmount;\n"
            + "    return localAmount;\n"
            + "  }\n"
            + "}\n";
    String javascriptBody =
        "function submit(form) {\n"
            + "  let localTotal = form.amount + 1;\n"
            + "  const tax = localTotal * 2;\n"
            + "  form.amount = tax;\n"
            + "  return localTotal;\n"
            + "}\n";

    ObjectNode input = inputWithMaterials(javaBody, javascriptBody);
    ObjectNode enriched = new OntologyValueNavigation().enrich(input);

    assertThat(input.has("valueReadingTasks")).isFalse();
    assertThat(enriched).isNotSameAs(input);
    assertThat(enriched.path("bodies")).hasSize(2);
    assertThat(enriched.path("valueReadingTasks").isArray()).isTrue();
    assertThat(enriched.path("valueReadingTasks")).isNotEmpty();
    assertThat(enriched.path("sourceLocations"))
        .hasSizeGreaterThan(input.path("sourceLocations").size());

    Map<String, String> bodyByMaterial = new HashMap<>();
    for (JsonNode material : enriched.path("materials")) {
      String materialRef = material.path("materialRef").asText();
      String bodyRef = material.path("bodyRef").asText();
      for (JsonNode body : enriched.path("bodies")) {
        if (bodyRef.equals(body.path("bodyRef").asText())) {
          bodyByMaterial.put(materialRef, body.path("exactText").asText());
        }
      }
    }

    List<JsonNode> candidates = candidateLocations(enriched);
    assertThat(candidates).isNotEmpty();
    assertThat(candidates)
        .allSatisfy(
            location -> {
              String materialRef = location.path("materialRef").asText();
              String body = bodyByMaterial.get(materialRef);
              int start = location.path("startOffsetUtf16").asInt(-1);
              int length = location.path("lengthUtf16").asInt(-1);
              assertThat(body).isNotNull();
              assertThat(start).isGreaterThanOrEqualTo(0);
              assertThat(length).isGreaterThan(0);
              assertThat(start + length).isLessThanOrEqualTo(body.length());
              assertThat(body.substring(start, start + length)).isNotBlank();
              assertThat(location.path("supportClassification").asText()).isEqualTo("CANDIDATE");
              assertThat(location.path("syntaxKind").asText()).isNotBlank();
              assertThat(location.path("discoveryBasis").asText()).isNotBlank();
              assertThat(location.path("executionContextHint").asText()).isNotBlank();
            });

    List<String> candidateText =
        candidates.stream()
            .map(
                location -> {
                  String body = bodyByMaterial.get(location.path("materialRef").asText());
                  int start = location.path("startOffsetUtf16").asInt();
                  int length = location.path("lengthUtf16").asInt();
                  return body.substring(start, start + length);
                })
            .toList();
    assertThat(candidateText).anyMatch(value -> value.contains("localAmount"));
    assertThat(candidateText).anyMatch(value -> value.contains("form.amount"));
    assertThat(candidateText).anyMatch(value -> value.contains("localTotal"));
    assertThat(candidateText).anyMatch(value -> value.contains("tax"));

    Set<String> candidateRefs =
        candidates.stream()
            .map(location -> location.path("locationRef").asText())
            .collect(java.util.stream.Collectors.toSet());
    for (JsonNode seed : enriched.path("valueReadingTasks")) {
      assertThat(seed.has("seedRef")).isTrue();
      assertThat(seed.has("materialRef")).isTrue();
      assertThat(seed.has("bindingHint")).isTrue();
      assertThat(seed.has("executionContext")).isTrue();
      assertThat(seed.has("locationRefs")).isTrue();
      assertThat(seed.path("locationRefs").isArray()).isTrue();
      assertThat(seed.has("discoveryBasis")).isTrue();
      assertThat(seed.has("limitations")).isTrue();
      assertThat(seed.has("inferredBusinessMeaning")).isFalse();
      assertThat(seed.has("assumedRuntimeOrder")).isFalse();
      for (JsonNode ref : seed.path("locationRefs")) {
        assertThat(candidateRefs).contains(ref.asText());
      }
    }
  }

  @Test
  void ignoresCommentsStringsAndTextBlocksAndRecordsUnsupportedLanguages() {
    String javaBody =
        "void read() {\n"
            + "  // int fakeComment = 77;\n"
            + "  String fakeString = \"BigDecimal fakeString = 88;\";\n"
            + "  String fakeTextBlock = \"\"\"\n"
            + "      let fakeTextBlock = 99;\n"
            + "      \"\"\";\n"
            + "  int real = 1;\n"
            + "  real = real + 1;\n"
            + "  return;\n"
            + "}\n";
    ObjectNode input = JSON.createObjectNode();
    input
        .putArray("bodies")
        .addObject()
        .put("bodyRef", "body-java")
        .put("language", "JAVA")
        .put("exactText", javaBody);
    input
        .withArray("bodies")
        .addObject()
        .put("bodyRef", "body-unsupported")
        .put("language", "KOTLIN")
        .put("exactText", "val fake = 7");
    input
        .putArray("materials")
        .addObject()
        .put("materialRef", "material-java")
        .put("bodyRef", "body-java")
        .put("executionContext", "java");
    input
        .withArray("materials")
        .addObject()
        .put("materialRef", "material-unsupported")
        .put("bodyRef", "body-unsupported")
        .put("executionContext", "kotlin");
    input.putArray("sourceLocations");

    ObjectNode enriched = new OntologyValueNavigation().enrich(input);
    List<String> candidateText =
        candidateLocations(enriched).stream()
            .map(
                location -> {
                  JsonNode material =
                      StreamSupport.stream(enriched.path("materials").spliterator(), false)
                          .filter(
                              value ->
                                  value
                                      .path("materialRef")
                                      .asText()
                                      .equals(location.path("materialRef").asText()))
                          .findFirst()
                          .orElseThrow();
                  String bodyRef = material.path("bodyRef").asText();
                  String body =
                      StreamSupport.stream(enriched.path("bodies").spliterator(), false)
                          .filter(value -> value.path("bodyRef").asText().equals(bodyRef))
                          .findFirst()
                          .orElseThrow()
                          .path("exactText")
                          .asText();
                  int start = location.path("startOffsetUtf16").asInt();
                  return body.substring(start, start + location.path("lengthUtf16").asInt());
                })
            .toList();

    assertThat(candidateText).allMatch(value -> !value.contains("fake"));
    assertThat(enriched.toString().toUpperCase()).contains("UNSUPPORTED");
  }

  @Test
  void keepsSameBodyOwnersAndScopesSeparateWithoutDuplicatingBodyText() {
    String body = "int amount = 1; amount = amount + 1; return amount;";
    ObjectNode input = JSON.createObjectNode();
    input
        .putArray("bodies")
        .addObject()
        .put("bodyRef", "body-shared")
        .put("language", "JAVA")
        .put("exactText", body);
    ArrayNode materials = input.putArray("materials");
    materials
        .addObject()
        .put("materialRef", "material-left")
        .put("bodyRef", "body-shared")
        .put("ownerUseRef", "use-left")
        .put("executionContext", "left");
    materials
        .addObject()
        .put("materialRef", "material-right")
        .put("bodyRef", "body-shared")
        .put("ownerUseRef", "use-right")
        .put("executionContext", "right");
    input.putArray("sourceLocations");

    ObjectNode enriched = new OntologyValueNavigation().enrich(input);
    List<JsonNode> seeds =
        StreamSupport.stream(enriched.path("valueReadingTasks").spliterator(), false).toList();

    assertThat(enriched.path("bodies")).hasSize(1);
    assertThat(enriched.toString()).doesNotContain(body + body);
    assertThat(
            seeds.stream()
                .map(seed -> seed.path("seedRef").asText())
                .collect(java.util.stream.Collectors.toSet()))
        .hasSize(seeds.size());
    assertThat(seeds).anyMatch(seed -> "material-left".equals(seed.path("materialRef").asText()));
    assertThat(seeds).anyMatch(seed -> "material-right".equals(seed.path("materialRef").asText()));
    assertThat(seeds).allMatch(seed -> !seed.path("materialRef").asText().isBlank());
  }

  @Test
  void projectorAddsValueNavigationAtFinalInputConstruction() {
    String body = "BigDecimal read(int formAmount) { int local = formAmount; return local; }";
    ObjectNode entry = OntologyT03T04T05Fixture.javaEntry("navigation-entry", body);
    OntologyTaskManifest.SingletonTask task =
        new OntologyTaskManifest.SingletonTask("task-navigation", "navigation-entry", Set.of());

    ObjectNode projected =
        new OntologyReadingProjector()
            .project(OntologyT03T04T05Fixture.corpus(entry), task)
            .input();

    assertThat(projected.path("valueReadingTasks").isArray()).isTrue();
    assertThat(projected.path("bodies"))
        .anyMatch(bodyNode -> body.equals(bodyNode.path("exactText").asText()));
    assertThat(projected.path("sourceLocations"))
        .anyMatch(location -> "WHOLE_BODY".equals(location.path("locationKind").asText()));
  }

  private static ObjectNode inputWithMaterials(String javaBody, String javascriptBody) {
    ObjectNode input = JSON.createObjectNode();
    input.putArray("bodies");
    input
        .withArray("bodies")
        .addObject()
        .put("bodyRef", "body-java")
        .put("language", "JAVA")
        .put("exactText", javaBody);
    input
        .withArray("bodies")
        .addObject()
        .put("bodyRef", "body-js")
        .put("language", "JAVASCRIPT")
        .put("exactText", javascriptBody);
    input.putArray("materials");
    material(input, "material-java", "body-java", "java-owner", "java-context");
    material(input, "material-js", "body-js", "js-owner", "js-context");
    input.putArray("sourceLocations");
    wholeBody(input, "material-java", javaBody, "java-context");
    wholeBody(input, "material-js", javascriptBody, "js-context");
    return input;
  }

  private static void material(
      ObjectNode input, String materialRef, String bodyRef, String owner, String context) {
    input
        .withArray("materials")
        .addObject()
        .put("materialRef", materialRef)
        .put("bodyRef", bodyRef)
        .put("ownerUseRef", owner)
        .put("executionContext", context);
  }

  private static void wholeBody(ObjectNode input, String materialRef, String body, String context) {
    input
        .withArray("sourceLocations")
        .addObject()
        .put("locationRef", "whole-" + materialRef)
        .put("materialRef", materialRef)
        .put("startOffsetUtf16", 0)
        .put("lengthUtf16", body.length())
        .put("locationKind", "WHOLE_BODY")
        .put("executionContext", context);
  }

  private static List<JsonNode> candidateLocations(ObjectNode enriched) {
    List<JsonNode> result = new ArrayList<>();
    for (JsonNode location : enriched.path("sourceLocations")) {
      if ("CANDIDATE".equals(location.path("supportClassification").asText())) {
        result.add(location);
      }
    }
    return result;
  }
}
