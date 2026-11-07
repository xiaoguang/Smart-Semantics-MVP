package org.sourceanalysis.app.analysis.interpretation.ontology;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** P02 bounded machine-write proof contract over the public {@code prepareUses} seam. */
final class OntologyXmlWriteBindingTest {
  private static final ObjectMapper JSON = new ObjectMapper();
  private static final String SOURCE_KEY = "snapshot-neutral-xml-write";
  private static final String XML_PATH = "mapper/neutral.xml";
  private static final String JAVA_PATH = "src/main/java/neutral/ReservationMapper.java";
  private static final String MAPPER = "neutral.ReservationMapper";
  private static final String METHOD_KEY = MAPPER + "#save(NeutralRecord)";
  private static final String CANDIDATE_METHOD_KEY = MAPPER + "#candidateSave(NeutralRecord)";
  private static final String TABLE = "neutral_reservation";
  private static final String ID_COLUMN = "reservation_id";
  private static final String SOURCE_COLUMN = "source_no";
  private static final String ID_PROPERTY = "reservationId";
  private static final String SOURCE_PROPERTY = "sourceNo";
  private static final String JAVA_MAPPER_SOURCE =
      "package neutral;\n"
          + "\n"
          + "public interface ReservationMapper {\n"
          + "  int save(NeutralRecord record);\n"
          + "  int idInsert(NeutralRecord record);\n"
          + "  int idUpdate(NeutralRecord record);\n"
          + "  int dynamicOk(NeutralRecord record);\n"
          + "  int guardMismatch(NeutralRecord record);\n"
          + "  int reversed(NeutralRecord record);\n"
          + "  int countMismatch(NeutralRecord record);\n"
          + "  int update(NeutralRecord record);\n"
          + "  int supported(NeutralRecord record);\n"
          + "  int placeholder(NeutralRecord record);\n"
          + "  int nestedChoose(NeutralRecord record);\n"
          + "  int duplicate(NeutralRecord record);\n"
          + "  int arithmetic(NeutralRecord record);\n"
          + "  int candidateSave(NeutralRecord record);\n"
          + "}\n";

  @Test
  void staticInsertMapsColumnsToPropertiesAndKeepsStablePrivateBindingKeys() {
    String xml = staticInsertXml("save");
    ObjectNode entry =
        entry(
            xml,
            List.of(statement("stmt-static-insert", "save", "insert")),
            List.of(binding("binding-static", METHOD_KEY, exactNature(), "stmt-static-insert")));

    OntologyUseMaterials first = prepare(entry);
    OntologyUseMaterials second = prepare(entry.deepCopy());
    assertInputShape(first.input());

    List<JsonNode> firstBindings = writeBindings(first);
    assertThat(firstBindings).hasSize(2);
    Map<String, JsonNode> byColumn = byColumn(firstBindings);
    assertThat(byColumn).containsOnlyKeys(ID_COLUMN, SOURCE_COLUMN);
    assertBinding(
        first,
        byColumn.get(ID_COLUMN),
        "INSERT",
        TABLE,
        ID_COLUMN,
        ID_PROPERTY,
        "stmt-static-insert",
        METHOD_KEY);
    assertBinding(
        first,
        byColumn.get(SOURCE_COLUMN),
        "INSERT",
        TABLE,
        SOURCE_COLUMN,
        SOURCE_PROPERTY,
        "stmt-static-insert",
        METHOD_KEY);

    Map<String, String> firstKeys = bindingKeys(firstBindings);
    assertThat(bindingKeys(writeBindings(second))).isEqualTo(firstKeys);
    for (JsonNode binding : firstBindings) {
      assertThat(binding.path("entryCallContext").path("state").asText())
          .isEqualTo("NOT_VERIFIED");
      assertThat(binding.path("entryCallContext").path("state").asText())
          .isNotEqualTo("VERIFIED");
    }
  }

  @Test
  void mirroredDynamicInsertRequiresSameConditionsOrderAndCountWithoutEvaluation() {
    String xml = dynamicInsertXml();
    List<StatementSpec> statements =
        List.of(
            statement("stmt-dynamic-ok", "dynamicOk", "insert"),
            statement("stmt-dynamic-guard-mismatch", "guardMismatch", "insert"),
            statement("stmt-dynamic-reversed", "reversed", "insert"),
            statement("stmt-dynamic-count", "countMismatch", "insert"));
    OntologyUseMaterials materials =
        prepare(
            entry(
                xml,
                statements,
                List.of(
                    binding(
                        "binding-dynamic-ok",
                        methodKey("dynamicOk"),
                        exactNature(),
                        "stmt-dynamic-ok"),
                    binding(
                        "binding-dynamic-guard-mismatch",
                        methodKey("guardMismatch"),
                        exactNature(),
                        "stmt-dynamic-guard-mismatch"),
                    binding(
                        "binding-dynamic-reversed",
                        methodKey("reversed"),
                        exactNature(),
                        "stmt-dynamic-reversed"),
                    binding(
                        "binding-dynamic-count",
                        methodKey("countMismatch"),
                        exactNature(),
                        "stmt-dynamic-count"))));
    assertInputShape(materials.input());

    List<JsonNode> supported =
        writeBindingsForStatement(materials, "stmt-dynamic-ok");
    assertThat(supported).hasSize(2);
    assertThat(supported).extracting(binding -> binding.path("column").asText())
        .containsExactly(ID_COLUMN, SOURCE_COLUMN);
    assertThat(supported)
        .extracting(binding -> binding.path("propertyPath").asText())
        .containsExactly(ID_PROPERTY, SOURCE_PROPERTY);
    assertThat(supported.get(0).path("guard").toString())
        .contains("reservationId != null")
        .doesNotContain("true", "false");
    assertThat(supported.get(1).path("guard").toString())
        .contains("sourceNo != null")
        .doesNotContain("true", "false");
    assertThat(statementBody(materials, supported.get(0))).contains("\r\n");
    assertBinding(
        materials,
        supported.get(0),
        "INSERT",
        TABLE,
        ID_COLUMN,
        ID_PROPERTY,
        "stmt-dynamic-ok",
        methodKey("dynamicOk"));
    assertBinding(
        materials,
        supported.get(1),
        "INSERT",
        TABLE,
        SOURCE_COLUMN,
        SOURCE_PROPERTY,
        "stmt-dynamic-ok",
        methodKey("dynamicOk"));
    for (JsonNode binding : supported) assertEvidenceIsContiguous(materials, binding);

    for (String unsupported : List.of(
        "stmt-dynamic-guard-mismatch", "stmt-dynamic-reversed", "stmt-dynamic-count")) {
      assertThat(writeBindingsForStatement(materials, unsupported))
          .as("no exact proof for %s", unsupported)
          .isEmpty();
      assertThat(diagnosticForStatement(materials, unsupported))
          .as("diagnostic for %s", unsupported)
          .isNotNull();
      assertThat(statementBody(materials, unsupported)).contains("<insert");
    }
  }

  @Test
  void nativeDynamicInsertAcceptsValueTrimPrefixAndRejectsAmbiguousLayouts() {
    String xml = nativeDynamicInsertXml();
    List<StatementSpec> statements =
        List.of(
            statement("stmt-native-dynamic-ok", "dynamicOk", "insert"),
            statement("stmt-native-duplicate-values", "duplicate", "insert"),
            statement("stmt-native-wrong-suffix", "guardMismatch", "insert"),
            statement("stmt-native-count", "countMismatch", "insert"),
            statement("stmt-native-guard", "reversed", "insert"),
            statement("stmt-native-mixed-prefix", "nestedChoose", "insert"));
    OntologyUseMaterials materials =
        prepare(
            entry(
                xml,
                statements,
                List.of(
                    binding(
                        "binding-native-dynamic-ok",
                        methodKey("dynamicOk"),
                        exactNature(),
                        "stmt-native-dynamic-ok"),
                    binding(
                        "binding-native-duplicate-values",
                        methodKey("duplicate"),
                        exactNature(),
                        "stmt-native-duplicate-values"),
                    binding(
                        "binding-native-wrong-suffix",
                        methodKey("guardMismatch"),
                        exactNature(),
                        "stmt-native-wrong-suffix"),
                    binding(
                        "binding-native-count",
                        methodKey("countMismatch"),
                        exactNature(),
                        "stmt-native-count"),
                    binding(
                        "binding-native-guard",
                        methodKey("reversed"),
                        exactNature(),
                        "stmt-native-guard"),
                    binding(
                        "binding-native-mixed-prefix",
                        methodKey("nestedChoose"),
                        exactNature(),
                        "stmt-native-mixed-prefix"))));

    List<JsonNode> supported = writeBindingsForStatement(materials, "stmt-native-dynamic-ok");
    assertThat(supported).hasSize(2);
    assertThat(supported)
        .extracting(binding -> binding.path("guard").toString())
        .containsExactly("[\"reservationId != null\"]", "[\"sourceNo != null\"]");
    assertThat(supported)
        .extracting(binding -> binding.path("column").asText())
        .containsExactly(ID_COLUMN, SOURCE_COLUMN);
    assertThat(supported)
        .extracting(binding -> binding.path("propertyPath").asText())
        .containsExactly(ID_PROPERTY, SOURCE_PROPERTY);
    assertThat(statementBody(materials, supported.get(0)))
        .contains("\r\n")
        .contains("prefix=\"values (\"")
        .doesNotContain("\r\n    VALUES\r\n");
    assertBinding(
        materials,
        supported.get(0),
        "INSERT",
        TABLE,
        ID_COLUMN,
        ID_PROPERTY,
        "stmt-native-dynamic-ok",
        methodKey("dynamicOk"));
    assertBinding(
        materials,
        supported.get(1),
        "INSERT",
        TABLE,
        SOURCE_COLUMN,
        SOURCE_PROPERTY,
        "stmt-native-dynamic-ok",
        methodKey("dynamicOk"));
    for (JsonNode binding : supported) assertEvidenceIsContiguous(materials, binding);

    for (String unsupported :
        List.of(
            "stmt-native-duplicate-values",
            "stmt-native-wrong-suffix",
            "stmt-native-count",
            "stmt-native-guard",
            "stmt-native-mixed-prefix")) {
      assertThat(writeBindingsForStatement(materials, unsupported))
          .as("no exact proof for %s", unsupported)
          .isEmpty();
      assertThat(diagnosticForStatement(materials, unsupported))
          .as("diagnostic for %s", unsupported)
          .isNotNull();
      assertThat(statementBody(materials, unsupported)).contains("<insert");
    }
  }

  @Test
  void simpleUpdateWritesOnlySetPropertyAndNeverWhereSelectOrDelete() {
    String xml = updateXml();
    List<StatementSpec> statements =
        List.of(
            statement("stmt-update", "update", "update"),
            statement("stmt-select", "select", "select"),
            statement("stmt-delete", "delete", "delete"));
    OntologyUseMaterials materials =
        prepare(
            entry(
                xml,
                statements,
                List.of(binding("binding-update", methodKey("update"), exactNature(), "stmt-update"))));
    assertInputShape(materials.input());

    List<JsonNode> bindings = writeBindings(materials);
    assertThat(bindings).hasSize(1);
    JsonNode update = bindings.get(0);
    assertThat(update.path("operation").asText()).isEqualTo("UPDATE");
    assertThat(update.path("table").asText()).isEqualTo(TABLE);
    assertThat(update.path("column").asText()).isEqualTo(SOURCE_COLUMN);
    assertThat(update.path("propertyPath").asText()).isEqualTo(SOURCE_PROPERTY);
    assertThat(update.path("column").asText()).isNotEqualTo("id");
    assertThat(update.path("propertyPath").asText()).isNotEqualTo("id");
    assertThat(writeBindingsForStatement(materials, "stmt-select")).isEmpty();
    assertThat(writeBindingsForStatement(materials, "stmt-delete")).isEmpty();
    assertBinding(
        materials,
        update,
        "UPDATE",
        TABLE,
        SOURCE_COLUMN,
        SOURCE_PROPERTY,
        "stmt-update",
        methodKey("update"));
  }

  @Test
  void nativeGuardedUpdateAcceptsTrailingWhitespaceButKeepsOtherShapesUnsupported() {
    String xml = nativeGuardedUpdateXml();
    List<StatementSpec> statements =
        List.of(
            statement("stmt-native-update", "update", "update"),
            statement("stmt-native-multiple", "guardMismatch", "update"),
            statement("stmt-native-arithmetic", "arithmetic", "update"),
            statement("stmt-native-nested", "nestedChoose", "update"),
            statement("stmt-native-static-trailing", "candidateSave", "update"));
    OntologyUseMaterials materials =
        prepare(
            entry(
                xml,
                statements,
                List.of(
                    binding(
                        "binding-native-update",
                        methodKey("update"),
                        exactNature(),
                        "stmt-native-update"),
                    binding(
                        "binding-native-multiple",
                        methodKey("guardMismatch"),
                        exactNature(),
                        "stmt-native-multiple"),
                    binding(
                        "binding-native-arithmetic",
                        methodKey("arithmetic"),
                        exactNature(),
                        "stmt-native-arithmetic"),
                    binding(
                        "binding-native-nested",
                        methodKey("nestedChoose"),
                        exactNature(),
                        "stmt-native-nested"),
                    binding(
                        "binding-native-static-trailing",
                        methodKey("candidateSave"),
                        exactNature(),
                        "stmt-native-static-trailing"))));

    List<JsonNode> supported = writeBindingsForStatement(materials, "stmt-native-update");
    assertThat(supported).hasSize(1);
    JsonNode update = supported.get(0);
    assertThat(update.path("guard").toString()).isEqualTo("[\"sourceNo != null\"]");
    assertThat(update.path("column").asText()).isEqualTo(SOURCE_COLUMN);
    assertThat(update.path("propertyPath").asText()).isEqualTo(SOURCE_PROPERTY);
    assertThat(update.path("column").asText()).isNotEqualTo("id");
    assertThat(update.path("propertyPath").asText()).isNotEqualTo("id");
    assertThat(update.path("columnEvidence").path("quote").asText()).isEqualTo(SOURCE_COLUMN);
    assertThat(update.path("valueEvidence").path("quote").asText())
        .isEqualTo("#{" + SOURCE_PROPERTY + ",jdbcType=VARCHAR}");
    assertThat(statementBody(materials, update)).contains("\r\n");
    assertBinding(
        materials,
        update,
        "UPDATE",
        TABLE,
        SOURCE_COLUMN,
        SOURCE_PROPERTY,
        "stmt-native-update",
        methodKey("update"));
    assertEvidenceIsContiguous(materials, update);

    for (String unsupported :
        List.of(
            "stmt-native-multiple",
            "stmt-native-arithmetic",
            "stmt-native-nested",
            "stmt-native-static-trailing")) {
      assertThat(writeBindingsForStatement(materials, unsupported))
          .as("no exact proof for %s", unsupported)
          .isEmpty();
      assertThat(diagnosticForStatement(materials, unsupported))
          .as("diagnostic for %s", unsupported)
          .isNotNull();
      assertThat(statementBody(materials, unsupported)).contains("<update");
    }
  }

  @Test
  void writableIdColumnEvidenceUsesTheSqlSiteForInsertAndUpdate() {
    String xml = idColumnXml();
    OntologyUseMaterials materials =
        prepare(
            entry(
                xml,
                List.of(
                    statement("stmt-id-insert", "idInsert", "insert"),
                    statement("stmt-id-update", "idUpdate", "update")),
                List.of(
                    binding("binding-id-insert", methodKey("idInsert"), exactNature(), "stmt-id-insert"),
                    binding("binding-id-update", methodKey("idUpdate"), exactNature(), "stmt-id-update"))));

    List<JsonNode> insert = writeBindingsForStatement(materials, "stmt-id-insert");
    assertThat(insert).hasSize(2);
    JsonNode insertId = byColumn(insert).get("id");
    assertBinding(
        materials,
        insertId,
        "INSERT",
        TABLE,
        "id",
        "id",
        "stmt-id-insert",
        methodKey("idInsert"));
    assertEvidenceAtSqlLocation(materials, insertId, "(id,", 1);

    List<JsonNode> update = writeBindingsForStatement(materials, "stmt-id-update");
    assertThat(update).hasSize(1);
    JsonNode updateId = update.get(0);
    assertBinding(
        materials,
        updateId,
        "UPDATE",
        TABLE,
        "id",
        "id",
        "stmt-id-update",
        methodKey("idUpdate"));
    assertEvidenceAtSqlLocation(materials, updateId, "id =", 0);
  }

  @Test
  void sameMapperBindingAcrossEntriesRetainsEntryOwnedProofsAndSharedBodies() {
    String xml = staticInsertXml("save");
    ObjectNode first =
        entry(
            "neutral-xml-write-entry-a",
            xml,
            List.of(statement("stmt-shared", "save", "insert")),
            List.of(binding("binding-shared", METHOD_KEY, exactNature(), "stmt-shared")));
    ObjectNode second =
        entry(
            "neutral-xml-write-entry-b",
            xml,
            List.of(statement("stmt-shared", "save", "insert")),
            List.of(binding("binding-shared", METHOD_KEY, exactNature(), "stmt-shared")));

    OntologyUseMaterials materials = prepare(first, second);
    List<JsonNode> bindings = writeBindings(materials);
    assertThat(bindings).hasSize(4);
    assertThat(bindings).extracting(binding -> binding.path("entryId").asText())
        .containsExactlyInAnyOrder(
            "neutral-xml-write-entry-a",
            "neutral-xml-write-entry-a",
            "neutral-xml-write-entry-b",
            "neutral-xml-write-entry-b");
    assertThat(bindings).extracting(binding -> binding.path("column").asText())
        .containsExactlyInAnyOrder(ID_COLUMN, SOURCE_COLUMN, ID_COLUMN, SOURCE_COLUMN);
    Map<String, List<JsonNode>> bindingsByStatement = new LinkedHashMap<>();
    Map<String, List<JsonNode>> bindingsByEntry = new LinkedHashMap<>();
    for (JsonNode binding : bindings) {
      bindingsByStatement
          .computeIfAbsent(binding.path("statementRef").asText(), ignored -> new ArrayList<>())
          .add(binding);
      bindingsByEntry
          .computeIfAbsent(binding.path("entryId").asText(), ignored -> new ArrayList<>())
          .add(binding);
    }
    assertThat(bindingsByStatement).hasSize(2);
    assertThat(bindingsByStatement.values()).allSatisfy(rows -> assertThat(rows).hasSize(2));
    assertThat(bindingsByEntry).containsOnlyKeys(
        "neutral-xml-write-entry-a", "neutral-xml-write-entry-b");
    for (Map.Entry<String, List<JsonNode>> owned : bindingsByEntry.entrySet()) {
      assertThat(owned.getValue()).hasSize(2);
      assertThat(owned.getValue())
          .allSatisfy(
              binding ->
                  assertThat(binding.path("entryId").asText()).isEqualTo(owned.getKey()));
      assertThat(owned.getValue()).extracting(binding -> binding.path("statementRef").asText())
          .hasSize(2);
      Set<String> ownedStatementRefs = new LinkedHashSet<>();
      for (JsonNode binding : owned.getValue()) {
        ownedStatementRefs.add(binding.path("statementRef").asText());
      }
      assertThat(ownedStatementRefs).hasSize(1);
    }
    assertThat(materials.sourceMap().path("originalEntries").toString())
        .contains("neutral-xml-write-entry-a", "neutral-xml-write-entry-b");
    Set<String> entryOwnedKeys = new LinkedHashSet<>();
    for (JsonNode binding : bindings) {
      entryOwnedKeys.add(
          binding.path("entryId").asText() + "\u0000" + binding.path("bindingKey").asText());
    }
    assertThat(entryOwnedKeys).hasSize(4);
    assertThat(materials.input().path("bodyStore")).hasSize(2);
    assertThat(materials.input().path("sourceUnits")).hasSize(4);

    assertThat(writeBindings(prepare(first.deepCopy()))).hasSize(2);
  }

  @Test
  void unsupportedXmlAndCandidateBindingStayDiagnosticWhileSupportedStatementStillProves() {
    String xml = unsupportedXml();
    List<StatementSpec> statements =
        List.of(
            statement("stmt-supported", "supported", "insert"),
            statement("stmt-placeholder", "placeholder", "insert"),
            statement("stmt-nested-choose", "nestedChoose", "insert"),
            statement("stmt-duplicate", "duplicate", "insert"),
            statement("stmt-arithmetic", "arithmetic", "update"),
            statement("stmt-candidate", "candidate", "insert"));
    List<BindingSpec> bindings =
        List.of(
            binding("binding-supported", methodKey("supported"), exactNature(), "stmt-supported"),
            binding(
                "binding-placeholder", methodKey("placeholder"), exactNature(), "stmt-placeholder"),
            binding(
                "binding-nested-choose", methodKey("nestedChoose"), exactNature(), "stmt-nested-choose"),
            binding("binding-duplicate", methodKey("duplicate"), exactNature(), "stmt-duplicate"),
            binding("binding-arithmetic", methodKey("arithmetic"), exactNature(), "stmt-arithmetic"),
            binding(
                "binding-candidate",
                CANDIDATE_METHOD_KEY,
                "CANDIDATE",
                "stmt-candidate"));
    OntologyUseMaterials materials = prepare(entry(xml, statements, bindings));
    assertInputShape(materials.input());

    List<JsonNode> supported = writeBindingsForStatement(materials, "stmt-supported");
    assertThat(supported).hasSize(2);
    assertThat(supported).allSatisfy(binding -> assertEvidenceIsContiguous(materials, binding));

    Map<String, String> unsupportedMarkers =
        Map.of(
            "stmt-placeholder", "${rawValue}",
            "stmt-nested-choose", "<choose>",
            "stmt-duplicate", ID_COLUMN + ", " + ID_COLUMN,
            "stmt-arithmetic", "amount = amount + #{delta}");
    for (Map.Entry<String, String> unsupported : unsupportedMarkers.entrySet()) {
      assertThat(writeBindingsForStatement(materials, unsupported.getKey()))
          .as("no exact proof for %s", unsupported.getKey())
          .isEmpty();
      assertThat(diagnosticForStatement(materials, unsupported.getKey()))
          .as("diagnostic for %s", unsupported.getKey())
          .isNotNull();
      assertThat(statementBody(materials, unsupported.getKey()))
          .as("original relevant XML remains in the selected source unit")
          .contains(unsupported.getValue());
    }
    assertThat(writeBindingsForStatement(materials, "stmt-candidate")).isEmpty();
    assertThat(statementBody(materials, "stmt-candidate")).contains("<insert");
  }

  private static OntologyUseMaterials prepare(ObjectNode entry) {
    Map<String, JsonNode> entries = new LinkedHashMap<>();
    entries.put(entry.path("entryId").asText(), entry);
    return new OntologyReadingProjector()
        .prepareUses(new OntologyEvidenceCorpus(SOURCE_KEY, entries));
  }

  private static OntologyUseMaterials prepare(ObjectNode... entries) {
    Map<String, JsonNode> sourceEntries = new LinkedHashMap<>();
    for (ObjectNode entry : entries) sourceEntries.put(entry.path("entryId").asText(), entry);
    return new OntologyReadingProjector()
        .prepareUses(new OntologyEvidenceCorpus(SOURCE_KEY, sourceEntries));
  }

  private static ObjectNode entry(
      String xml, List<StatementSpec> statements, List<BindingSpec> bindings) {
    return entry("neutral-xml-write-entry", xml, statements, bindings);
  }

  private static ObjectNode entry(
      String entryId, String xml, List<StatementSpec> statements, List<BindingSpec> bindings) {
    ObjectNode entry =
        JSON.createObjectNode().put("entryId", entryId).put("sourceKey", SOURCE_KEY);
    Set<String> methodKeys = new LinkedHashSet<>();
    for (BindingSpec binding : bindings) methodKeys.add(binding.methodKey());
    ArrayNode methods = entry.putObject("java").putArray("methods");
    for (String methodKey : methodKeys) {
      String methodName = methodKey.substring(methodKey.indexOf('#') + 1, methodKey.indexOf('('));
      String declaration = methodDeclaration(methodName);
      int start = JAVA_MAPPER_SOURCE.indexOf(declaration);
      if (start < 0) throw new AssertionError("fixture declaration missing: " + methodName);
      ObjectNode method = methods.addObject();
      method
          .put("methodKey", methodKey)
          .put("kind", "METHOD")
          .put("declaringType", MAPPER)
          .put("name", methodName)
          .put("bodyPresent", false)
          .set("source", sourceSlice(JAVA_PATH, JAVA_MAPPER_SOURCE, start, declaration.length()));
    }

    ObjectNode persistence = entry.putObject("persistence");
    persistence
        .putArray("resources")
        .addObject()
        .put("resourcePath", XML_PATH)
        .put("namespace", MAPPER)
        .put("rawSource", xml);
    ArrayNode savedStatements = persistence.putArray("statements");
    for (StatementSpec specification : statements) {
      ObjectNode statement = savedStatements.addObject();
      statement
          .put("statementRef", specification.statementRef())
          .put("resourceRef", XML_PATH)
          .put("namespace", MAPPER)
          .put("statementKind", specification.statementKind())
          .put("statementId", specification.statementId())
          .put("databaseId", "default");
      ArrayNode dependencies = statement.putArray("dependencyRefs");
      for (DependencySpec dependency : specification.dependencies()) {
        dependencies
            .addObject()
            .put("kind", dependency.kind())
            .put("reference", dependency.reference())
            .put("resolution", dependency.resolution());
      }
    }
    ArrayNode savedBindings = persistence.putArray("bindings");
    for (BindingSpec specification : bindings) {
      ObjectNode binding = savedBindings.addObject();
      binding
          .put("bindingKey", specification.bindingKey())
          .put("javaInterfaceFqn", MAPPER)
          .put("methodKey", specification.methodKey())
          .put("methodSignature", specification.methodKey().substring(specification.methodKey().indexOf('#') + 1))
          .put("candidateNature", specification.candidateNature());
      ArrayNode refs = binding.putArray("statementRefs");
      for (String statementRef : specification.statementRefs()) {
        refs.addObject().put("statementRef", statementRef).put("databaseId", "default");
      }
      binding.putArray("parameters");
    }
    persistence.putArray("sqlAnalyses");
    persistence.putArray("diagnostics");
    return entry;
  }

  private static StatementSpec statement(String reference, String id, String kind) {
    return new StatementSpec(reference, id, kind, List.of());
  }

  private static BindingSpec binding(
      String key, String methodKey, String nature, String... statementRefs) {
    return new BindingSpec(key, methodKey, nature, List.of(statementRefs));
  }

  private static BindingSpec binding(
      String key, String methodKey, String nature, List<String> statementRefs) {
    return new BindingSpec(key, methodKey, nature, List.copyOf(statementRefs));
  }

  private static String exactNature() {
    return "EXACT_NAMESPACE_AND_METHOD_ID";
  }

  private static String methodKey(String methodName) {
    return MAPPER + "#" + methodName + "(NeutralRecord)";
  }

  private static List<JsonNode> writeBindings(OntologyUseMaterials materials) {
    List<JsonNode> result = new ArrayList<>();
    for (JsonNode binding : materials.sourceMap().path("writeBindings")) result.add(binding);
    return result;
  }

  private static List<JsonNode> writeBindingsForStatement(
      OntologyUseMaterials materials, String originalStatementRef) {
    String sourceRef = sourceRefForStatement(materials, originalStatementRef);
    List<JsonNode> result = new ArrayList<>();
    for (JsonNode binding : writeBindings(materials)) {
      String statementRef = binding.path("statementRef").asText();
      if (sourceRef.equals(statementRef)) result.add(binding);
    }
    return result;
  }

  private static Map<String, JsonNode> byColumn(List<JsonNode> bindings) {
    Map<String, JsonNode> result = new LinkedHashMap<>();
    for (JsonNode binding : bindings) result.put(binding.path("column").asText(), binding);
    return result;
  }

  private static Map<String, String> bindingKeys(List<JsonNode> bindings) {
    Map<String, String> result = new LinkedHashMap<>();
    for (JsonNode binding : bindings) {
      result.put(binding.path("column").asText(), binding.path("bindingKey").asText());
    }
    return result;
  }

  private static void assertBinding(
      OntologyUseMaterials materials,
      JsonNode binding,
      String operation,
      String table,
      String column,
      String property,
      String originalStatementRef,
      String expectedMethodKey) {
    assertThat(binding).isNotNull();
    assertThat(binding.path("operation").asText()).isEqualTo(operation);
    assertThat(binding.path("table").asText()).isEqualTo(table);
    assertThat(binding.path("column").asText()).isEqualTo(column);
    assertThat(binding.path("propertyPath").asText()).isEqualTo(property);
    assertThat(binding.path("entryId").asText()).isEqualTo("neutral-xml-write-entry");
    assertThat(binding.path("bindingKey").asText()).isNotBlank();
    assertThat(binding.path("methodKey").asText()).isEqualTo(expectedMethodKey);
    JsonNode mapperLink = binding.path("mapperLink");
    assertThat(mapperLink.isMissingNode()).isFalse();
    String linkRef =
        mapperLink.isTextual() ? mapperLink.asText() : mapperLink.path("linkRef").asText();
    assertThat(linkRef).isNotBlank();
    assertThat(materials.input().path("necessaryLinks").toString()).contains(linkRef);
    assertThat(binding.toString()).contains("PERSISTENCE_BINDING", exactNature());
    assertThat(binding.path("entryCallContext").path("state").asText())
        .isEqualTo("NOT_VERIFIED");
    assertThat(binding.path("statementRef").asText())
        .isEqualTo(sourceRefForStatement(materials, originalStatementRef));
    assertEvidenceIsContiguous(materials, binding);
  }

  private static void assertEvidenceIsContiguous(
      OntologyUseMaterials materials, JsonNode binding) {
    String statementRef = binding.path("statementRef").asText();
    assertThat(statementRef).as("binding statementRef").isNotBlank();
    String body = statementBody(materials, binding);

    JsonNode columnEvidence = binding.path("columnEvidence");
    JsonNode valueEvidence = binding.path("valueEvidence");
    assertThat(columnEvidence.isObject()).as("columnEvidence object").isTrue();
    assertThat(valueEvidence.isObject()).as("valueEvidence object").isTrue();
    assertEvidence(statementRef, body, columnEvidence, binding.path("column"), "columnEvidence");
    assertEvidence(
        statementRef, body, valueEvidence, binding.path("propertyPath"), "valueEvidence");

    assertThat(columnEvidence.path("quote").asText())
        .as("columnEvidence must prove the selected column")
        .contains(binding.path("column").asText());
    assertThat(valueEvidence.path("quote").asText())
        .as("valueEvidence must prove the selected parameter")
        .contains("#{" + binding.path("propertyPath").asText());
  }

  private static void assertEvidence(
      String statementRef,
      String body,
      JsonNode evidence,
      JsonNode expectedToken,
      String field) {
    assertThat(evidence.path("sourceRef").asText())
        .as(field + " sourceRef")
        .isEqualTo(statementRef);
    String quote = evidence.path("quote").asText();
    assertThat(quote).as(field + " quote").isNotBlank();
    assertThat(body.indexOf(quote))
        .as(field + " must be an exact source substring for " + statementRef)
        .isGreaterThanOrEqualTo(0);
    assertThat(quote).contains(expectedToken.asText());
  }

  private static void assertEvidenceAtSqlLocation(
      OntologyUseMaterials materials,
      JsonNode binding,
      String sqlMarker,
      int columnOffsetWithinMarker) {
    String body = statementBody(materials, binding);
    JsonNode evidence = binding.path("columnEvidence");
    String before = evidence.path("contextBefore").asText();
    String quote = evidence.path("quote").asText();
    String after = evidence.path("contextAfter").asText();
    String reconstructed = before + quote + after;
    int marker = body.indexOf(sqlMarker);
    assertThat(marker).as("SQL marker %s", sqlMarker).isGreaterThanOrEqualTo(0);
    int expectedColumn = marker + columnOffsetWithinMarker;
    int start = expectedColumn - before.length();
    assertThat(start).as("evidence context start").isGreaterThanOrEqualTo(0);
    assertThat(start + reconstructed.length()).isLessThanOrEqualTo(body.length());
    assertThat(body.substring(start, start + reconstructed.length()))
        .as("Evidence context must identify the SQL column rather than the XML id attribute")
        .isEqualTo(reconstructed);
    assertThat(reconstructed).doesNotContain("id=\"");
    assertThat(body.substring(expectedColumn, expectedColumn + quote.length())).isEqualTo(quote);
  }

  private static String statementBody(OntologyUseMaterials materials, JsonNode binding) {
    String statementRef = binding.path("statementRef").asText();
    JsonNode sourceUnit = sourceUnitForRef(materials, statementRef);
    assertThat(sourceUnit.path("role").asText()).isEqualTo("PERSISTENCE");
    return bodyForUnit(materials, sourceUnit);
  }

  private static String statementBody(OntologyUseMaterials materials, String originalStatementRef) {
    String sourceRef = sourceRefForStatement(materials, originalStatementRef);
    JsonNode sourceUnit = sourceUnitForRef(materials, sourceRef);
    assertThat(sourceUnit).as("PERSISTENCE source unit for %s", originalStatementRef).isNotNull();
    assertThat(sourceUnit.path("role").asText()).isEqualTo("PERSISTENCE");
    return bodyForUnit(materials, sourceUnit);
  }

  private static JsonNode sourceUnitForRef(OntologyUseMaterials materials, String sourceRef) {
    for (JsonNode unit : materials.input().path("sourceUnits")) {
      if (sourceRef.equals(unit.path("unitRef").asText())) return unit;
    }
    throw new AssertionError("No exact source unit for " + sourceRef);
  }

  private static String bodyForUnit(OntologyUseMaterials materials, JsonNode sourceUnit) {
    String bodyRef = sourceUnit.path("bodyRef").asText();
    for (JsonNode body : materials.input().path("bodyStore")) {
      if (bodyRef.equals(body.path("bodyRef").asText())) return body.path("text").asText();
    }
    throw new AssertionError("No body for source unit " + sourceUnit.path("unitRef").asText());
  }

  private static String sourceRefForStatement(
      OntologyUseMaterials materials, String originalStatementRef) {
    for (JsonNode alias : materials.sourceMap().path("aliases").path("sourceUnits")) {
      if (originalStatementRef.equals(alias.path("original").asText()))
        return alias.path("alias").asText();
    }
    throw new AssertionError("No source-unit alias for " + originalStatementRef);
  }

  private static JsonNode diagnosticForStatement(
      OntologyUseMaterials materials, String originalStatementRef) {
    String sourceRef = sourceRefForStatement(materials, originalStatementRef);
    for (JsonNode diagnostic : materials.sourceMap().path("writeBindingDiagnostics")) {
      if (sourceRef.equals(diagnostic.path("statementRef").asText())) return diagnostic;
    }
    return null;
  }

  private static void assertInputShape(ObjectNode input) {
    Set<String> fields = new LinkedHashSet<>();
    input.fieldNames().forEachRemaining(fields::add);
    assertThat(fields)
        .containsExactlyInAnyOrder(
            "bodyStore",
            "sourceUnits",
            "useInventory",
            "selectionInventory",
            "necessaryLinks",
            "technicalGaps");
    assertThat(input.get("writeBindings")).isNull();
  }

  private static ObjectNode sourceSlice(String path, String fullText, int start, int length) {
    if (start < 0 || length < 0 || start > fullText.length() - length) {
      throw new AssertionError("fixture source range must select a real declaration");
    }
    int end = length == 0 ? start : start + length - 1;
    return JSON.createObjectNode()
        .put("path", path)
        .put("sourceSha256", sha256(fullText))
        .put("startLine", lineNumberAt(fullText, start))
        .put("endLine", lineNumberAt(fullText, end))
        .put("startOffsetUtf16", start)
        .put("lengthUtf16", length)
        .put("text", fullText.substring(start, start + length));
  }

  private static String methodDeclaration(String methodName) {
    return "  int " + methodName + "(NeutralRecord record);\n";
  }

  private static int lineNumberAt(String text, int offset) {
    return 1 + (int) text.substring(0, offset).chars().filter(character -> character == '\n').count();
  }

  private static String staticInsertXml(String id) {
    return "<mapper namespace=\""
        + MAPPER
        + "\">\r\n"
        + "  <insert id=\""
        + id
        + "\">\r\n"
        + "    INSERT INTO "
        + TABLE
        + " ("
        + ID_COLUMN
        + ", "
        + SOURCE_COLUMN
        + ")\r\n"
        + "    VALUES (#{"
        + ID_PROPERTY
        + ",jdbcType=VARCHAR}, #{"
        + SOURCE_PROPERTY
        + ",jdbcType=VARCHAR})\r\n"
        + "  </insert>\r\n"
        + "</mapper>\r\n";
  }

  private static String idColumnXml() {
    return "<mapper namespace=\""
        + MAPPER
        + "\">\r\n"
        + "  <insert id=\"idInsert\">\r\n"
        + "    INSERT INTO "
        + TABLE
        + " (id, "
        + SOURCE_COLUMN
        + ") VALUES (#{id}, #{"
        + SOURCE_PROPERTY
        + "})\r\n"
        + "  </insert>\r\n"
        + "  <update id=\"idUpdate\">\r\n"
        + "    UPDATE "
        + TABLE
        + " <set>id = #{id},</set> WHERE "
        + SOURCE_COLUMN
        + " = #{"
        + SOURCE_PROPERTY
        + "}\r\n"
        + "  </update>\r\n"
        + "</mapper>\r\n";
  }

  private static String dynamicInsertXml() {
    return "<mapper namespace=\""
        + MAPPER
        + "\">\r\n"
        + "  <insert id=\"dynamicOk\">\r\n"
        + "    INSERT INTO "
        + TABLE
        + "\r\n"
        + "    <trim prefix=\"(\" suffix=\")\" suffixOverrides=\",\">\r\n"
        + "      <if test=\"reservationId != null\">"
        + ID_COLUMN
        + ",</if>\r\n"
        + "      <if test=\"sourceNo != null\">"
        + SOURCE_COLUMN
        + ",</if>\r\n"
        + "    </trim>\r\n"
        + "    VALUES\r\n"
        + "    <trim prefix=\"(\" suffix=\")\" suffixOverrides=\",\">\r\n"
        + "      <if test=\"reservationId != null\">#{"
        + ID_PROPERTY
        + ",jdbcType=VARCHAR},</if>\r\n"
        + "      <if test=\"sourceNo != null\">#{"
        + SOURCE_PROPERTY
        + ",jdbcType=VARCHAR},</if>\r\n"
        + "    </trim>\r\n"
        + "  </insert>\r\n"
        + "  <insert id=\"guardMismatch\">\r\n"
        + "    INSERT INTO "
        + TABLE
        + "\r\n"
        + "    <trim prefix=\"(\" suffix=\")\" suffixOverrides=\",\">\r\n"
        + "      <if test=\"reservationId != null\">"
        + ID_COLUMN
        + ",</if>\r\n"
        + "      <if test=\"sourceNo != null\">"
        + SOURCE_COLUMN
        + ",</if>\r\n"
        + "    </trim>\r\n"
        + "    VALUES\r\n"
        + "    <trim prefix=\"(\" suffix=\")\" suffixOverrides=\",\">\r\n"
        + "      <if test=\"reservationId == null\">#{"
        + ID_PROPERTY
        + "},</if>\r\n"
        + "      <if test=\"sourceNo != null\">#{"
        + SOURCE_PROPERTY
        + "},</if>\r\n"
        + "    </trim>\r\n"
        + "  </insert>\r\n"
        + "  <insert id=\"reversed\">\r\n"
        + "    INSERT INTO "
        + TABLE
        + "\r\n"
        + "    <trim prefix=\"(\" suffix=\")\" suffixOverrides=\",\">\r\n"
        + "      <if test=\"reservationId != null\">"
        + ID_COLUMN
        + ",</if>\r\n"
        + "      <if test=\"sourceNo != null\">"
        + SOURCE_COLUMN
        + ",</if>\r\n"
        + "    </trim>\r\n"
        + "    VALUES\r\n"
        + "    <trim prefix=\"(\" suffix=\")\" suffixOverrides=\",\">\r\n"
        + "      <if test=\"sourceNo != null\">#{"
        + SOURCE_PROPERTY
        + "},</if>\r\n"
        + "      <if test=\"reservationId != null\">#{"
        + ID_PROPERTY
        + "},</if>\r\n"
        + "    </trim>\r\n"
        + "  </insert>\r\n"
        + "  <insert id=\"countMismatch\">\r\n"
        + "    INSERT INTO "
        + TABLE
        + "\r\n"
        + "    <trim prefix=\"(\" suffix=\")\" suffixOverrides=\",\">\r\n"
        + "      <if test=\"reservationId != null\">"
        + ID_COLUMN
        + ",</if>\r\n"
        + "      <if test=\"sourceNo != null\">"
        + SOURCE_COLUMN
        + ",</if>\r\n"
        + "    </trim>\r\n"
        + "    VALUES\r\n"
        + "    <trim prefix=\"(\" suffix=\")\" suffixOverrides=\",\">\r\n"
        + "      <if test=\"reservationId != null\">#{"
        + ID_PROPERTY
        + "},</if>\r\n"
        + "    </trim>\r\n"
        + "  </insert>\r\n"
        + "</mapper>\r\n";
  }

  private static String nativeDynamicInsertXml() {
    return "<mapper namespace=\""
        + MAPPER
        + "\">\r\n"
        + "  <insert id=\"dynamicOk\">\r\n"
        + "    INSERT INTO "
        + TABLE
        + "\r\n"
        + "    <trim prefix=\"(\" suffix=\")\" suffixOverrides=\",\">\r\n"
        + "      <if test=\"reservationId != null\">"
        + ID_COLUMN
        + ",</if>\r\n"
        + "      <if test=\"sourceNo != null\">"
        + SOURCE_COLUMN
        + ",</if>\r\n"
        + "    </trim>\r\n"
        + "    <trim prefix=\"values (\" suffix=\")\" suffixOverrides=\",\">\r\n"
        + "      <if test=\"reservationId != null\">#{"
        + ID_PROPERTY
        + ",jdbcType=VARCHAR},</if>\r\n"
        + "      <if test=\"sourceNo != null\">#{"
        + SOURCE_PROPERTY
        + ",jdbcType=VARCHAR},</if>\r\n"
        + "    </trim>\r\n"
        + "  </insert>\r\n"
        + "  <insert id=\"duplicate\">\r\n"
        + "    INSERT INTO "
        + TABLE
        + "\r\n"
        + "    <trim prefix=\"(\" suffix=\")\" suffixOverrides=\",\">\r\n"
        + "      <if test=\"reservationId != null\">"
        + ID_COLUMN
        + ",</if>\r\n"
        + "      <if test=\"sourceNo != null\">"
        + SOURCE_COLUMN
        + ",</if>\r\n"
        + "    </trim>\r\n"
        + "    VALUES\r\n"
        + "    <trim prefix=\"values (\" suffix=\")\" suffixOverrides=\",\">\r\n"
        + "      <if test=\"reservationId != null\">#{"
        + ID_PROPERTY
        + "},</if>\r\n"
        + "      <if test=\"sourceNo != null\">#{"
        + SOURCE_PROPERTY
        + "},</if>\r\n"
        + "    </trim>\r\n"
        + "  </insert>\r\n"
        + "  <insert id=\"guardMismatch\">\r\n"
        + "    INSERT INTO "
        + TABLE
        + "\r\n"
        + "    <trim prefix=\"(\" suffix=\")\" suffixOverrides=\",\">\r\n"
        + "      <if test=\"reservationId != null\">"
        + ID_COLUMN
        + ",</if>\r\n"
        + "      <if test=\"sourceNo != null\">"
        + SOURCE_COLUMN
        + ",</if>\r\n"
        + "    </trim>\r\n"
        + "    <trim prefix=\"values (\" suffix=\"]\" suffixOverrides=\",\">\r\n"
        + "      <if test=\"reservationId != null\">#{"
        + ID_PROPERTY
        + "},</if>\r\n"
        + "      <if test=\"sourceNo != null\">#{"
        + SOURCE_PROPERTY
        + "},</if>\r\n"
        + "    </trim>\r\n"
        + "  </insert>\r\n"
        + "  <insert id=\"countMismatch\">\r\n"
        + "    INSERT INTO "
        + TABLE
        + "\r\n"
        + "    <trim prefix=\"(\" suffix=\")\" suffixOverrides=\",\">\r\n"
        + "      <if test=\"reservationId != null\">"
        + ID_COLUMN
        + ",</if>\r\n"
        + "      <if test=\"sourceNo != null\">"
        + SOURCE_COLUMN
        + ",</if>\r\n"
        + "    </trim>\r\n"
        + "    <trim prefix=\"values (\" suffix=\")\" suffixOverrides=\",\">\r\n"
        + "      <if test=\"reservationId != null\">#{"
        + ID_PROPERTY
        + "},</if>\r\n"
        + "    </trim>\r\n"
        + "  </insert>\r\n"
        + "  <insert id=\"reversed\">\r\n"
        + "    INSERT INTO "
        + TABLE
        + "\r\n"
        + "    <trim prefix=\"(\" suffix=\")\" suffixOverrides=\",\">\r\n"
        + "      <if test=\"reservationId != null\">"
        + ID_COLUMN
        + ",</if>\r\n"
        + "      <if test=\"sourceNo != null\">"
        + SOURCE_COLUMN
        + ",</if>\r\n"
        + "    </trim>\r\n"
        + "    <trim prefix=\"values (\" suffix=\")\" suffixOverrides=\",\">\r\n"
        + "      <if test=\"reservationId == null\">#{"
        + ID_PROPERTY
        + "},</if>\r\n"
        + "      <if test=\"sourceNo != null\">#{"
        + SOURCE_PROPERTY
        + "},</if>\r\n"
        + "    </trim>\r\n"
        + "  </insert>\r\n"
        + "  <insert id=\"nestedChoose\">\r\n"
        + "    INSERT INTO "
        + TABLE
        + "\r\n"
        + "    <trim prefix=\"values (\" suffix=\")\" suffixOverrides=\",\">\r\n"
        + "      <if test=\"reservationId != null\">"
        + ID_COLUMN
        + ",</if>\r\n"
        + "      <if test=\"sourceNo != null\">"
        + SOURCE_COLUMN
        + ",</if>\r\n"
        + "    </trim>\r\n"
        + "    <trim prefix=\"(\" suffix=\")\" suffixOverrides=\",\">\r\n"
        + "      <if test=\"reservationId != null\">#{"
        + ID_PROPERTY
        + "},</if>\r\n"
        + "      <if test=\"sourceNo != null\">#{"
        + SOURCE_PROPERTY
        + "},</if>\r\n"
        + "    </trim>\r\n"
        + "  </insert>\r\n"
        + "</mapper>\r\n";
  }

  private static String updateXml() {
    return "<mapper namespace=\""
        + MAPPER
        + "\">\r\n"
        + "  <update id=\"update\">\r\n"
        + "    UPDATE "
        + TABLE
        + "\r\n"
        + "    <set><if test=\"sourceNo != null\">"
        + SOURCE_COLUMN
        + " = #{"
        + SOURCE_PROPERTY
        + ",jdbcType=VARCHAR},</if></set>\r\n"
        + "    WHERE id = #{id,jdbcType=INTEGER}\r\n"
        + "  </update>\r\n"
        + "  <select id=\"select\">SELECT id FROM "
        + TABLE
        + " WHERE id = #{id}</select>\r\n"
        + "  <delete id=\"delete\">DELETE FROM "
        + TABLE
        + " WHERE id = #{id}</delete>\r\n"
        + "</mapper>\r\n";
  }

  private static String nativeGuardedUpdateXml() {
    return "<mapper namespace=\""
        + MAPPER
        + "\">\r\n"
        + "  <update id=\"update\">\r\n"
        + "    UPDATE "
        + TABLE
        + "\r\n"
        + "    <set>\r\n"
        + "      <if test=\"sourceNo != null\">"
        + SOURCE_COLUMN
        + " = #{"
        + SOURCE_PROPERTY
        + ",jdbcType=VARCHAR},\r\n"
        + "        </if>\r\n"
        + "    </set>\r\n"
        + "    WHERE id = #{id,jdbcType=INTEGER}\r\n"
        + "  </update>\r\n"
        + "  <update id=\"guardMismatch\">\r\n"
        + "    UPDATE "
        + TABLE
        + " <set><if test=\"sourceNo != null\">"
        + SOURCE_COLUMN
        + " = #{"
        + SOURCE_PROPERTY
        + "}, id = #{id},\r\n"
        + "      </if></set> WHERE id = #{id}\r\n"
        + "  </update>\r\n"
        + "  <update id=\"arithmetic\">\r\n"
        + "    UPDATE "
        + TABLE
        + " <set><if test=\"sourceNo != null\">amount = amount + #{delta},\r\n"
        + "      </if></set> WHERE id = #{id}\r\n"
        + "  </update>\r\n"
        + "  <update id=\"nestedChoose\">\r\n"
        + "    UPDATE "
        + TABLE
        + " <set><if test=\"sourceNo != null\"><choose><when test=\"sourceNo != null\">"
        + SOURCE_COLUMN
        + " = #{"
        + SOURCE_PROPERTY
        + "},</when></choose></if></set> WHERE id = #{id}\r\n"
        + "  </update>\r\n"
        + "  <update id=\"candidateSave\">\r\n"
        + "    UPDATE "
        + TABLE
        + " SET "
        + SOURCE_COLUMN
        + " = #{"
        + SOURCE_PROPERTY
        + "},\r\n"
        + "  </update>\r\n"
        + "</mapper>\r\n";
  }

  private static String unsupportedXml() {
    return "<mapper namespace=\""
        + MAPPER
        + "\">\r\n"
        + "  <insert id=\"supported\">INSERT INTO "
        + TABLE
        + " ("
        + ID_COLUMN
        + ", "
        + SOURCE_COLUMN
        + ") VALUES (#{"
        + ID_PROPERTY
        + "}, #{"
        + SOURCE_PROPERTY
        + "})</insert>\r\n"
        + "  <insert id=\"placeholder\">INSERT INTO "
        + TABLE
        + " ("
        + SOURCE_COLUMN
        + ") VALUES (${rawValue})</insert>\r\n"
        + "  <insert id=\"nestedChoose\"><choose><when test=\"sourceNo != null\"><if test=\"true\">"
        + SOURCE_COLUMN
        + "</if></when></choose></insert>\r\n"
        + "  <insert id=\"duplicate\">INSERT INTO "
        + TABLE
        + " ("
        + ID_COLUMN
        + ", "
        + ID_COLUMN
        + ") VALUES (#{"
        + ID_PROPERTY
        + "}, #{"
        + ID_PROPERTY
        + "})</insert>\r\n"
        + "  <update id=\"arithmetic\"><set>amount = amount + #{delta},</set> WHERE id = #{id}</update>\r\n"
        + "  <insert id=\"candidate\">INSERT INTO "
        + TABLE
        + " ("
        + SOURCE_COLUMN
        + ") VALUES (#{"
        + SOURCE_PROPERTY
        + "})</insert>\r\n"
        + "</mapper>\r\n";
  }

  private static String sha256(String text) {
    try {
      return java.util.HexFormat.of()
          .formatHex(
              MessageDigest.getInstance("SHA-256")
                  .digest(text.getBytes(StandardCharsets.UTF_8)));
    } catch (Exception impossible) {
      throw new AssertionError(impossible);
    }
  }

  private record StatementSpec(
      String statementRef, String statementId, String statementKind, List<DependencySpec> dependencies) {}

  private record DependencySpec(String kind, String reference, String resolution) {}

  private record BindingSpec(
      String bindingKey, String methodKey, String candidateNature, List<String> statementRefs) {}
}
