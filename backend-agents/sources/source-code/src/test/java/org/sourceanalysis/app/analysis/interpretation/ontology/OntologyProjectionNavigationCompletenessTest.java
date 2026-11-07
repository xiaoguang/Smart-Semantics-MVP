package org.sourceanalysis.app.analysis.interpretation.ontology;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

class OntologyProjectionNavigationCompletenessTest {
  private static final String ENTRY_ID = "entry-navigation-completeness";
  private static final String FRONTEND_PATH = "web/neutral.vue";
  private static final String FIRST_BODY = "reservation-form-000";
  private static final String SECOND_BODY = "reservation-summary-111";
  private static final String FIRST_UNIT_ID = "web/neutral.vue@sha:100:20:TEMPLATE";
  private static final String SECOND_UNIT_ID = "web/neutral.vue@sha:120:23:TEMPLATE";
  private static final String FIRST_HASH = "b".repeat(64);
  private static final String SECOND_HASH = "c".repeat(64);
  private static final String OBSERVATION_ID = "private-long-observation-id";
  private static final String DIAGNOSTIC = "private-long-diagnostic-detail";

  @Test
  void retainsFrontendBindingObservationsAndRoutesOnlyAliasedUnitReferences() {
    ObjectNode entry = frontendObservationEntry();
    OntologyReadingPacket packet =
        new OntologyReadingProjector()
            .project(
                OntologyT03T04T05Fixture.corpus(entry),
                OntologyT03T04T05Fixture.singleton("task-frontend-navigation", ENTRY_ID));
    ObjectNode input = packet.input();
    ObjectNode sourceMap = packet.sourceMap();

    assertThat(input.path("pageContexts")).hasSize(2);
    Set<String> purposes = new LinkedHashSet<>();
    Set<String> pageBodies = new LinkedHashSet<>();
    String firstMaterial = materialForBody(input, FIRST_BODY);
    String secondMaterial = materialForBody(input, SECOND_BODY);
    String firstAlias = aliasFor(sourceMap, FIRST_UNIT_ID);
    String secondAlias = aliasFor(sourceMap, SECOND_UNIT_ID);

    for (JsonNode page : input.path("pageContexts")) {
      purposes.add(page.path("pageBusinessPurpose").asText());
      assertThat(page.path("requestConditions")).hasSize(1);
      assertThat(page.path("requestConditions").get(0).path("expression").asText())
          .isEqualTo("category==='ISSUE'");
      assertThat(page.path("requestConditions").get(0).path("branch").asText()).isEqualTo("THEN");

      for (JsonNode sourceUnit : page.path("sourceUnits")) {
        String materialRef = sourceUnit.path("materialRef").asText();
        assertThat(materialRef).isNotBlank();
        pageBodies.add(OntologyT03T04T05Fixture.bodyForMaterial(input, materialRef));
      }

      assertThat(page.path("observations")).hasSize(1);
      JsonNode observation = page.path("observations").get(0);
      assertThat(observation.path("kind").asText()).isEqualTo("TEMPLATE_EVENT_BINDING");
      assertThat(observation.path("eventName").asText()).isEqualTo("ok");
      assertThat(textValues(observation.path("formalParameters")))
          .containsExactly("quantity", "originNumber");
      assertThat(textValues(observation.path("actualArguments")))
          .containsExactly("this.form.quantity", "this.originNumber");
      assertThat(observation.path("argumentBindings")).hasSize(1);
      assertThat(observation.path("argumentBindings").get(0).path("formal").asText())
          .isEqualTo("quantity");
      assertThat(observation.path("argumentBindings").get(0).path("actual").asText())
          .isEqualTo("this.form.quantity");
      assertThat(hasRoutedReference(observation, "from", firstMaterial, firstAlias)).isTrue();
      assertThat(hasRoutedReference(observation, "to", secondMaterial, secondAlias)).isTrue();
    }

    assertThat(purposes).containsExactlyInAnyOrder("create-form", "review-form");
    assertThat(pageBodies).containsExactlyInAnyOrder(FIRST_BODY, SECOND_BODY);

    String visible = input.toString();
    assertThat(visible)
        .doesNotContain(
            FIRST_UNIT_ID, SECOND_UNIT_ID, FIRST_HASH, SECOND_HASH, OBSERVATION_ID, DIAGNOSTIC);

    String privateEvidence = sourceMap.path("originalEntries").path(ENTRY_ID).toString();
    assertThat(privateEvidence)
        .contains(
            FIRST_UNIT_ID, SECOND_UNIT_ID, FIRST_HASH, SECOND_HASH, OBSERVATION_ID, DIAGNOSTIC);
  }

  @Test
  void preservesArbitraryFrontendArgumentsAndNestedRequestFieldsWithoutProvenance() {
    ObjectNode entry = frontendObservationEntry();
    for (JsonNode pageNode : entry.path("frontend").path("pageContexts")) {
      ObjectNode page = (ObjectNode) pageNode;
      page.putObject("actualArguments")
          .put("originReference", "this.originNumber")
          .put("handlingMode", "automatic")
          .put("sourceSha256", FIRST_HASH)
          .put("sourceUnitId", FIRST_UNIT_ID);
      ((ObjectNode) page.path("requestConditions").get(0))
          .putObject("requestParameters")
          .put("originReference", "request.originNumber")
          .put("handlingMode", "manual")
          .put("sourceSha256", SECOND_HASH)
          .put("sourceUnitId", SECOND_UNIT_ID);
    }

    ObjectNode input =
        new OntologyReadingProjector()
            .project(
                OntologyT03T04T05Fixture.corpus(entry),
                OntologyT03T04T05Fixture.singleton("task-frontend-business-fields", ENTRY_ID))
            .input();

    for (JsonNode page : input.path("pageContexts")) {
      JsonNode actualArguments = page.path("actualArguments");
      assertThat(actualArguments.path("originReference").asText()).isEqualTo("this.originNumber");
      assertThat(actualArguments.path("handlingMode").asText()).isEqualTo("automatic");
      assertThat(actualArguments.has("sourceSha256")).isFalse();
      assertThat(actualArguments.has("sourceUnitId")).isFalse();

      JsonNode requestParameters = page.path("requestConditions").get(0).path("requestParameters");
      assertThat(requestParameters.path("originReference").asText())
          .isEqualTo("request.originNumber");
      assertThat(requestParameters.path("handlingMode").asText()).isEqualTo("manual");
      assertThat(requestParameters.has("sourceSha256")).isFalse();
      assertThat(requestParameters.has("sourceUnitId")).isFalse();
    }

    assertThat(OntologyT03T04T05Fixture.bodyTexts(input))
        .containsExactlyInAnyOrder(FIRST_BODY, SECOND_BODY);
  }

  @Test
  void preservesBigDecimalReturnAndQualifiedFieldNavigationAndDeduplicatesSharedPosition() {
    String body =
        "BigDecimal calculate() {\n"
            + "  BigDecimal amount = BigDecimal.ZERO;\n"
            + "  this.panel.amount = amount.add(BigDecimal.ONE);\n"
            + "  return amount;\n"
            + "}\n";
    ObjectNode entry = javaEntry("entry-big-decimal", body);
    ObjectNode input = projectJava("task-big-decimal", entry);
    String materialRef = input.path("materials").get(0).path("materialRef").asText();

    assertThat(OntologyT03T04T05Fixture.bodyForMaterial(input, materialRef)).isEqualTo(body);

    JsonNode amountTask = taskWithHint(input, "JAVA_NUMERIC_DECLARATION_OR_PARAMETER:amount");
    JsonNode panelTask = taskWithHint(input, "JAVA_QUALIFIED_FIELD:this.panel.amount");
    assertThat(amountTask).isNotNull();
    assertThat(panelTask).isNotNull();
    assertThat(amountTask.path("seedRef").asText())
        .isNotEqualTo(panelTask.path("seedRef").asText());

    int sharedStart = body.indexOf("this.panel.amount");
    int sharedEnd = body.indexOf(';', sharedStart);
    List<JsonNode> sharedLocations =
        candidateLocations(input).stream()
            .filter(
                location ->
                    location.path("startOffsetUtf16").asInt() == sharedStart
                        && location.path("lengthUtf16").asInt() == sharedEnd - sharedStart)
            .toList();
    assertThat(sharedLocations).hasSize(1);
    String sharedLocationRef = sharedLocations.get(0).path("locationRef").asText();
    assertThat(textValues(amountTask.path("locationRefs"))).contains(sharedLocationRef);
    assertThat(textValues(panelTask.path("locationRefs"))).contains(sharedLocationRef);

    List<String> candidateTexts = candidateTexts(input, body);
    assertThat(containsFragment(candidateTexts, "BigDecimal amount = BigDecimal.ZERO")).isTrue();
    assertThat(containsFragment(candidateTexts, "this.panel.amount = amount.add(BigDecimal.ONE)"))
        .isTrue();
    assertThat(containsFragment(candidateTexts, "return amount")).isTrue();
  }

  @Test
  void suppressesNonArithmeticIdQueriesWhileKeepingFinancialAmountStatementNavigation() {
    String body =
        "BigDecimal calculate() {\n"
            + "  long idQuery = query.getId();\n"
            + "  BigDecimal financialAmount = BigDecimal.ZERO;\n"
            + "  financialAmount = financialAmount.add(BigDecimal.ONE);\n"
            + "  this.panel.amount = financialAmount;\n"
            + "  return financialAmount;\n"
            + "}\n";
    ObjectNode entry = javaEntry("entry-financial-navigation", body);
    ObjectNode input = projectJava("task-financial-navigation", entry);

    for (JsonNode task : input.path("valueReadingTasks")) {
      assertThat(task.path("bindingHint").asText()).doesNotContain("idQuery");
    }

    List<JsonNode> financialTasks =
        stream(input.path("valueReadingTasks"), "bindingHint", "financialAmount");
    assertThat(financialTasks).isNotEmpty();

    Map<String, JsonNode> locationsByRef = new HashMap<>();
    for (JsonNode location : candidateLocations(input)) {
      locationsByRef.put(location.path("locationRef").asText(), location);
    }
    List<JsonNode> financialLocations = new ArrayList<>();
    for (JsonNode task : financialTasks) {
      for (String locationRef : textValues(task.path("locationRefs"))) {
        JsonNode location = locationsByRef.get(locationRef);
        if (location != null && !financialLocations.contains(location)) {
          financialLocations.add(location);
        }
      }
    }

    Set<String> positions = new HashSet<>();
    Set<String> kinds = new LinkedHashSet<>();
    List<String> fragments = new ArrayList<>();
    for (JsonNode location : financialLocations) {
      int start = location.path("startOffsetUtf16").asInt();
      int length = location.path("lengthUtf16").asInt();
      positions.add(start + ":" + length);
      kinds.add(location.path("syntaxKind").asText());
      fragments.add(body.substring(start, start + length).trim());
      assertThat(length).isGreaterThan("financialAmount".length());
    }
    assertThat(positions).hasSize(financialLocations.size());
    assertThat(kinds).contains("DEFAULT_OR_INITIALIZATION", "CALCULATION", "VALUE_USE");
    assertThat(containsFragment(fragments, "BigDecimal financialAmount = BigDecimal.ZERO"))
        .isTrue();
    assertThat(containsFragment(fragments, "financialAmount = financialAmount.add(BigDecimal.ONE)"))
        .isTrue();
    assertThat(containsFragment(fragments, "this.panel.amount = financialAmount")).isTrue();
    assertThat(containsFragment(fragments, "return financialAmount")).isTrue();
  }

  private static ObjectNode frontendObservationEntry() {
    ObjectNode entry = OntologyT03T04T05Fixture.object();
    entry.put("entryId", ENTRY_ID).put("sourceKey", OntologyT03T04T05Fixture.SOURCE_KEY);
    ObjectNode frontend = entry.putObject("frontend");
    ArrayNode units = frontend.putArray("units");
    addFrontendUnit(units, FIRST_UNIT_ID, FIRST_BODY, 100, FIRST_HASH);
    addFrontendUnit(units, SECOND_UNIT_ID, SECOND_BODY, 120, SECOND_HASH);

    ArrayNode pages = frontend.putArray("pageContexts");
    addPage(pages, "create-form");
    addPage(pages, "review-form");
    return entry;
  }

  private static void addFrontendUnit(
      ArrayNode units, String unitId, String body, int start, String sourceHash) {
    ObjectNode unit = units.addObject();
    unit.put("sourceUnitId", unitId)
        .put("path", FRONTEND_PATH)
        .put("sourceUnitKind", "TEMPLATE")
        .put("text", body)
        .put("sourceSha256", sourceHash);
    unit.putObject("sourceUnitRange")
        .put("startOffsetUtf16", start)
        .put("lengthUtf16", body.length());
  }

  private static void addPage(ArrayNode pages, String purpose) {
    ObjectNode page = pages.addObject().put("pageBusinessPurpose", purpose);
    ArrayNode sourceUnits = page.putArray("sourceUnits");
    addPageUnit(sourceUnits, 100, FIRST_BODY.length());
    addPageUnit(sourceUnits, 120, SECOND_BODY.length());

    page.putArray("requestConditions")
        .addObject()
        .put("expression", "category==='ISSUE'")
        .put("branch", "THEN");

    ObjectNode observation = page.putArray("observations").addObject();
    observation
        .put("kind", "TEMPLATE_EVENT_BINDING")
        .put("eventName", "ok")
        .put("fromUnitRef", FIRST_UNIT_ID)
        .put("toUnitRef", SECOND_UNIT_ID)
        .put("sourceUnit", FIRST_UNIT_ID)
        .put("sourceSha256", FIRST_HASH)
        .put("observationId", OBSERVATION_ID)
        .put("diagnostic", DIAGNOSTIC)
        .put("detail", "unneeded-long-diagnostic-detail");
    observation.putArray("formalParameters").add("quantity").add("originNumber");
    observation.putArray("actualArguments").add("this.form.quantity").add("this.originNumber");
    observation
        .putArray("argumentBindings")
        .addObject()
        .put("formal", "quantity")
        .put("actual", "this.form.quantity");
    observation.putObject("callRange").put("startOffsetUtf16", 100).put("lengthUtf16", 12);
  }

  private static void addPageUnit(ArrayNode sourceUnits, int start, int length) {
    sourceUnits
        .addObject()
        .put("sourcePath", FRONTEND_PATH)
        .put("sourceUnitKind", "TEMPLATE")
        .putObject("sourceUnitRange")
        .put("startOffsetUtf16", start)
        .put("lengthUtf16", length);
  }

  private static ObjectNode javaEntry(String entryId, String body) {
    ObjectNode entry = OntologyT03T04T05Fixture.object();
    entry.put("entryId", entryId).put("sourceKey", OntologyT03T04T05Fixture.SOURCE_KEY);
    ObjectNode method = entry.putObject("java").putArray("methods").addObject();
    method
        .put("methodKey", "neutral.Workflow#execute")
        .put("kind", "METHOD")
        .put("declaringType", "neutral.Workflow")
        .put("name", "execute")
        .put("returnTypeText", "BigDecimal")
        .put("bodyPresent", true);
    method
        .putObject("source")
        .put("path", "src/main/java/neutral/Workflow.java")
        .put("startLine", 1)
        .put("endLine", 7)
        .put("startOffsetUtf16", 0)
        .put("lengthUtf16", body.length())
        .put("text", body);
    return entry;
  }

  private static ObjectNode projectJava(String taskRef, ObjectNode entry) {
    return new OntologyReadingProjector()
        .project(
            OntologyT03T04T05Fixture.corpus(entry),
            OntologyT03T04T05Fixture.singleton(taskRef, entry.path("entryId").asText()))
        .input();
  }

  private static String materialForBody(ObjectNode input, String body) {
    for (JsonNode material : input.path("materials")) {
      String materialRef = material.path("materialRef").asText();
      if (body.equals(OntologyT03T04T05Fixture.bodyForMaterial(input, materialRef))) {
        return materialRef;
      }
    }
    throw new AssertionError("No material for body: " + body);
  }

  private static String aliasFor(ObjectNode sourceMap, String original) {
    for (JsonNode alias : sourceMap.path("aliases").path("sourceUnits")) {
      if (original.equals(alias.path("original").asText())) {
        return alias.path("alias").asText();
      }
    }
    throw new AssertionError("No source-unit alias for: " + original);
  }

  private static boolean hasRoutedReference(
      JsonNode node, String side, String materialRef, String unitAlias) {
    return hasRoutedReference(node, side.toLowerCase(Locale.ROOT), materialRef, unitAlias, false);
  }

  private static boolean hasRoutedReference(
      JsonNode node, String side, String materialRef, String unitAlias, boolean sideContext) {
    if (node == null) return false;
    if (node.isObject()) {
      var fields = node.fields();
      while (fields.hasNext()) {
        var field = fields.next();
        String name = field.getKey().toLowerCase(Locale.ROOT);
        boolean currentContext = sideContext || name.contains(side);
        JsonNode value = field.getValue();
        if (currentContext
            && isReferenceField(name)
            && value.isTextual()
            && (materialRef.equals(value.asText()) || unitAlias.equals(value.asText()))) {
          return true;
        }
        if (hasRoutedReference(value, side, materialRef, unitAlias, currentContext)) return true;
      }
    } else if (node.isArray()) {
      for (JsonNode value : node) {
        if (hasRoutedReference(value, side, materialRef, unitAlias, sideContext)) return true;
      }
    }
    return false;
  }

  private static boolean isReferenceField(String name) {
    return name.contains("ref") || name.contains("material") || name.contains("unit");
  }

  private static List<JsonNode> candidateLocations(ObjectNode input) {
    List<JsonNode> result = new ArrayList<>();
    for (JsonNode location : input.path("sourceLocations")) {
      if ("LEXICAL_CANDIDATE".equals(location.path("navigationSupport").asText())) {
        result.add(location);
      }
    }
    return result;
  }

  private static List<String> candidateTexts(ObjectNode input, String body) {
    List<String> result = new ArrayList<>();
    for (JsonNode location : candidateLocations(input)) {
      int start = location.path("startOffsetUtf16").asInt();
      int length = location.path("lengthUtf16").asInt();
      result.add(body.substring(start, start + length).trim());
    }
    return result;
  }

  private static JsonNode taskWithHint(ObjectNode input, String hint) {
    for (JsonNode task : input.path("valueReadingTasks")) {
      if (hint.equals(task.path("bindingHint").asText())) return task;
    }
    return null;
  }

  private static List<JsonNode> stream(JsonNode nodes, String field, String value) {
    List<JsonNode> result = new ArrayList<>();
    for (JsonNode node : nodes) {
      if (node.path(field).asText().contains(value)) result.add(node);
    }
    return result;
  }

  private static List<String> textValues(JsonNode node) {
    List<String> result = new ArrayList<>();
    if (node != null && node.isArray()) {
      for (JsonNode value : node) result.add(value.asText());
    }
    return result;
  }

  private static boolean containsFragment(List<String> values, String fragment) {
    for (String value : values) {
      if (value.contains(fragment)) return true;
    }
    return false;
  }
}
