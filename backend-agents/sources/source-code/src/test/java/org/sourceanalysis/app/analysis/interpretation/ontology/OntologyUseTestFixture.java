package org.sourceanalysis.app.analysis.interpretation.ontology;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Small package-private helpers shared by the P05 direct tests. */
final class OntologyUseTestFixture {
  static final ObjectMapper JSON = new ObjectMapper();

  private OntologyUseTestFixture() {}

  static OntologyUseTaskPlannerTest.Fixture p03() {
    return OntologyUseTaskPlannerTest.fixture();
  }

  static OntologyUseTaskPlannerTest.Fixture p03Scoped() {
    return OntologyUseTaskPlannerTest.scopedSharedBackendFixture();
  }

  static OntologyUseTaskPlannerTest.Fixture p03ComputationNavigation() {
    ObjectNode entry = computationNavigationEntry();
    Map<String, JsonNode> entries = new LinkedHashMap<>();
    entries.put(entry.path("entryId").asText(), entry);
    OntologyEvidenceCorpus corpus =
        new OntologyEvidenceCorpus("snapshot-neutral", entries);
    OntologyUseMaterials materials = new OntologyReadingProjector().prepareUses(corpus);
    return new OntologyUseTaskPlannerTest.Fixture(
        corpus, materials, OntologyTaskPlanner.plan(corpus, OntologyUseTaskPlannerTest.profile()));
  }

  static OntologyUseTaskPlannerTest.Fixture p03ComputationNavigationWithAggregateCaller() {
    ObjectNode entry = computationNavigationCallerEntry();
    Map<String, JsonNode> entries = new LinkedHashMap<>();
    entries.put(entry.path("entryId").asText(), entry);
    OntologyEvidenceCorpus corpus =
        new OntologyEvidenceCorpus("snapshot-neutral", entries);
    OntologyUseMaterials materials = new OntologyReadingProjector().prepareUses(corpus);
    return new OntologyUseTaskPlannerTest.Fixture(
        corpus, materials, OntologyTaskPlanner.plan(corpus, OntologyUseTaskPlannerTest.profile()));
  }

  private static ObjectNode computationNavigationEntry() {
    ObjectNode entry =
        JSON.createObjectNode()
            .put("entryId", "computation-navigation-entry")
            .put("sourceKey", "snapshot-neutral");
    ObjectNode java = entry.putObject("java");
    ArrayNode methods = java.putArray("methods");
    addMethod(
        methods,
        "neutral.Calculator#empty",
        "empty",
        "void empty() {\n}\n",
        "void");
    addMethod(
        methods,
        "neutral.Calculator#assignOnly",
        "assignOnly",
        "void assignOnly(NeutralRecord record) {\n"
            + "  record.setAmount(record.getAmount());\n"
            + "}\n",
        "void");
    addMethod(
        methods,
        "neutral.Calculator#calculate",
        "calculate",
        "int calculate(int count) {\n"
            + "  int total = count * 2 + 1;\n"
            + "  return total;\n"
            + "}\n",
        "int");
    java.putArray("calls");
    java.putArray("supportingSources");
    java.putArray("hydrationReceipt");
    java.putArray("diagnostics");

    String xml =
        "<mapper namespace=\"neutral.CalculationMapper\">\n"
            + "  <resultMap id=\"aggregateResult\"><id property=\"bucket\" column=\"bucket\"/></resultMap>\n"
            + "  <sql id=\"columns\"><include refid=\"neutral.CalculationMapper.amountColumn\"/></sql>\n"
            + "  <sql id=\"amountColumn\">amount</sql>\n"
            + "  <select id=\"aggregate\" resultMap=\"neutral.CalculationMapper.aggregateResult\">"
            + "SELECT SUM(amount) AS total_amount FROM neutral_values "
            + "<include refid=\"neutral.CalculationMapper.columns\"/> GROUP BY bucket</select>\n"
            + "</mapper>\n";
    ObjectNode persistence = entry.putObject("persistence");
    persistence
        .putArray("resources")
        .addObject()
        .put("resourcePath", "mapper/calculation.xml")
        .put("namespace", "neutral.CalculationMapper")
        .put("rawSource", xml);
    persistence
        .putArray("statements")
        .addObject()
        .put("statementRef", "stmt-aggregate")
        .put("resourceRef", "mapper/calculation.xml")
        .put("namespace", "neutral.CalculationMapper")
        .put("statementKind", "select")
        .put("statementId", "aggregate")
        .put("databaseId", "default")
        .putArray("dependencyRefs");
    persistence.putArray("bindings");
    persistence.putArray("sqlAnalyses");
    persistence.putArray("diagnostics");
    return entry;
  }

  private static ObjectNode computationNavigationCallerEntry() {
    ObjectNode entry =
        JSON.createObjectNode()
            .put("entryId", "computation-navigation-caller-entry")
            .put("sourceKey", "snapshot-neutral");
    ObjectNode java = entry.putObject("java");
    ArrayNode methods = java.putArray("methods");
    addMethod(
        methods,
        "neutral.Calculator#empty",
        "empty",
        "void empty() {\n}\n",
        "void");
    addMethod(
        methods,
        "neutral.Calculator#assignOnly",
        "assignOnly",
        "void assignOnly(NeutralRecord record) {\n"
            + "  record.setAmount(record.getAmount());\n"
            + "}\n",
        "void");
    addMethod(
        methods,
        "neutral.Calculator#doubleCount",
        "doubleCount",
        "int doubleCount(int count) {\n"
            + "  return count * 2;\n"
            + "}\n",
        "int");
    addMethod(
        methods,
        "neutral.Calculator#readState",
        "readState",
        "String readState(int baseline) {\n"
            + "  Integer aggregate = calculationMapper.aggregate();\n"
            + "  if (aggregate == null) {\n"
            + "    return \"EMPTY\";\n"
            + "  }\n"
            + "  if (aggregate.compareTo(baseline) > 0) {\n"
            + "    return \"ABOVE\";\n"
            + "  }\n"
            + "  return \"BASELINE\";\n"
            + "}\n",
        "String");
    addDeclarationMethod(
        methods,
        "neutral.CalculationMapper#aggregate",
        "aggregate",
        "Integer aggregate();\n",
        "Integer");

    ArrayNode calls = java.putArray("calls");
    calls
        .addObject()
        .put("callKey", "call-read-state-aggregate")
        .put("callerMethodKey", "neutral.Calculator#readState")
        .put("kind", "METHOD")
        .put("expression", "calculationMapper.aggregate()")
        .put("resolution", "RESOLVED")
        .put("resolutionDetail", "saved declaration target")
        .putArray("targets")
        .addObject()
        .put("methodKey", "neutral.CalculationMapper#aggregate")
        .put("expansion", "DECLARATION_ONLY");
    java.putArray("supportingSources");
    java.putArray("hydrationReceipt");
    java.putArray("diagnostics");

    String xml =
        "<mapper namespace=\"neutral.CalculationMapper\">\n"
            + "  <resultMap id=\"aggregateResult\"><id property=\"bucket\" column=\"bucket\"/></resultMap>\n"
            + "  <sql id=\"columns\"><include refid=\"neutral.CalculationMapper.amountColumn\"/></sql>\n"
            + "  <sql id=\"amountColumn\">amount</sql>\n"
            + "  <select id=\"aggregate\" resultMap=\"neutral.CalculationMapper.aggregateResult\">"
            + "SELECT SUM(amount) AS total_amount FROM neutral_values "
            + "<include refid=\"neutral.CalculationMapper.columns\"/> GROUP BY bucket</select>\n"
            + "</mapper>\n";
    ObjectNode persistence = entry.putObject("persistence");
    persistence
        .putArray("resources")
        .addObject()
        .put("resourcePath", "mapper/calculation.xml")
        .put("namespace", "neutral.CalculationMapper")
        .put("rawSource", xml);
    persistence
        .putArray("statements")
        .addObject()
        .put("statementRef", "stmt-aggregate")
        .put("resourceRef", "mapper/calculation.xml")
        .put("namespace", "neutral.CalculationMapper")
        .put("statementKind", "select")
        .put("statementId", "aggregate")
        .put("databaseId", "default")
        .putArray("dependencyRefs");
    persistence
        .putArray("bindings")
        .addObject()
        .put("bindingKey", "neutral-calculation-binding")
        .put("methodKey", "neutral.CalculationMapper#aggregate")
        .putArray("statementRefs")
        .addObject()
        .put("statementRef", "stmt-aggregate")
        .put("databaseId", "default");
    persistence.putArray("sqlAnalyses");
    persistence.putArray("diagnostics");
    return entry;
  }

  private static void addMethod(
      ArrayNode methods, String methodKey, String name, String body, String returnType) {
    methods
        .addObject()
        .put("methodKey", methodKey)
        .put("kind", "METHOD")
        .put("declaringType", "neutral.Calculator")
        .put("name", name)
        .put("declaredRole", "SERVICE")
        .put("returnTypeText", returnType)
        .put("bodyPresent", true)
        .set("source", source("src/main/java/neutral/Calculator.java", body));
  }

  private static void addDeclarationMethod(
      ArrayNode methods, String methodKey, String name, String declaration, String returnType) {
    methods
        .addObject()
        .put("methodKey", methodKey)
        .put("kind", "METHOD")
        .put("declaringType", "neutral.CalculationMapper")
        .put("name", name)
        .put("declaredRole", "MAPPER")
        .put("returnTypeText", returnType)
        .put("bodyPresent", false)
        .set("source", source("src/main/java/neutral/CalculationMapper.java", declaration));
  }

  private static ObjectNode source(String path, String text) {
    return JSON.createObjectNode()
        .put("path", path)
        .put("startLine", 1)
        .put("endLine", 1 + (int) text.chars().filter(character -> character == '\n').count())
        .put("startOffsetUtf16", 0)
        .put("lengthUtf16", text.length())
        .put("sha256", sha256(text))
        .put("text", text);
  }

  private static String sha256(String text) {
    try {
      return java.util.HexFormat.of()
          .formatHex(
              MessageDigest.getInstance("SHA-256")
                  .digest(text.getBytes(StandardCharsets.UTF_8)));
    } catch (Exception unavailable) {
      throw new AssertionError(unavailable);
    }
  }

  static ObjectNode executionIdentity() {
    return JSON.createObjectNode()
        .put("providerId", "neutral-test-provider")
        .put("model", "neutral-test-model")
        .put("reasoningEffort", "xhigh")
        .put("serviceTier", "fast")
        .put("launcherSha256", "a".repeat(64));
  }

  static String resource(String path) {
    try (InputStream stream = OntologyUseTestFixture.class.getClassLoader().getResourceAsStream(path)) {
      if (stream == null) throw new AssertionError("missing frozen test resource: " + path);
      return new String(stream.readAllBytes(), StandardCharsets.UTF_8);
    } catch (IOException failure) {
      throw new AssertionError("cannot read frozen test resource: " + path, failure);
    }
  }

  static List<String> fieldNames(JsonNode object) {
    List<String> names = new ArrayList<>();
    object.fieldNames().forEachRemaining(names::add);
    return names;
  }

  static int occurrences(String text, String value) {
    if (value.isEmpty()) return 0;
    int count = 0;
    int from = 0;
    while ((from = text.indexOf(value, from)) >= 0) {
      count++;
      from += value.length();
    }
    return count;
  }
}
