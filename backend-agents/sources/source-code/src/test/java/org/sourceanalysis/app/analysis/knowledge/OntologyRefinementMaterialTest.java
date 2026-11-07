package org.sourceanalysis.app.analysis.knowledge;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.annotation.JsonAutoDetect;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.PropertyAccessor;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;
import org.sourceanalysis.app.adapter.provider.StructuredModelRequest;

/**
 * Direct T02/T05 material and citation-boundary contract.
 *
 * <p>The production material type is deliberately invoked through a very small package-private
 * helper seam. This keeps the tests independent from its eventual nested value types while still
 * failing clearly when the class or helper contract has not been added.
 */
class OntologyRefinementMaterialTest {
  private static final ObjectMapper JSON =
      new ObjectMapper()
          .setVisibility(PropertyAccessor.ALL, JsonAutoDetect.Visibility.ANY)
          .setSerializationInclusion(JsonInclude.Include.NON_NULL);
  private static final String MATERIAL =
      "org.sourceanalysis.app.analysis.knowledge.OntologyRefinementMaterial";

  @Test
  void continuousBlocksDoNotCrossAProjectionSeam() throws Exception {
    ObjectNode fixture = fixture("material-local.json");
    List<ObjectNode> blocks = projectBlocks(input(fixture), sourceMap(fixture));

    assertThat(blocks).extracting(row -> text(row, "bodyRef")).contains("B1359~1", "B1359~2");
    assertThat(blocks)
        .filteredOn(row -> "B1359~1".equals(text(row, "bodyRef")))
        .allSatisfy(
            row -> assertThat(text(row, "text")).doesNotContain("<template slot=\"footer\">")
        );
    assertThat(blocks)
        .filteredOn(row -> "B1359~2".equals(text(row, "bodyRef")))
        .allSatisfy(row -> assertThat(text(row, "text")).doesNotContain("<template>\r\n  <div"));
  }

  @Test
  void quoteLocationUsesUtf16OffsetsForCrLfAndNonBmpText() throws Exception {
    ObjectNode fixture = fixture("material-utf16.json");
    List<ObjectNode> locations =
        locateQuote(sourceMap(fixture), "😀\r\n后", "src/Utf16.java");

    assertThat(locations).hasSize(1);
    ObjectNode location = locations.get(0);
    assertThat(integer(location, "startOffsetUtf16", "startOffset")).isEqualTo(1);
    assertThat(integer(location, "lengthUtf16", "length")).isEqualTo(5);
    assertThat(text(location, "path")).isEqualTo("src/Utf16.java");
  }

  @Test
  void samePhysicalBlockKeepsDistinctUsesWhileSharingItsBody() throws Exception {
    ObjectNode fixture = fixture("material-local.json");
    List<ObjectNode> blocks = projectBlocks(input(fixture), sourceMap(fixture));
    List<ObjectNode> shared =
        blocks.stream()
            .filter(row -> "B1359~1".equals(text(row, "bodyRef")))
            .toList();

    assertThat(shared).hasSize(2);
    assertThat(shared)
        .extracting(row -> text(row, "bodyRef"))
        .containsExactly("B1359~1", "B1359~1");
    assertThat(shared)
        .extracting(row -> text(row, "originalBodyRef"))
        .containsExactly("B1359", "B1359");
    Set<Set<String>> uses =
        shared.stream()
            .map(OntologyRefinementMaterialTest::useRefs)
            .map(LinkedHashSet::new)
            .collect(Collectors.toCollection(LinkedHashSet::new));
    assertThat(uses).containsExactlyInAnyOrder(Set.of("U122"), Set.of("U137"));
    Set<String> navigatedSources =
        shared.stream()
            .map(OntologyRefinementMaterialTest::sourceRefs)
            .flatMap(Set::stream)
            .collect(Collectors.toCollection(LinkedHashSet::new));
    assertThat(navigatedSources).containsExactlyInAnyOrder("S5027", "S5028");
    assertThat(shared.get(0).toString()).doesNotContain("actualLocalDiagnostics", "registration-1");
  }

  @Test
  void duplicateQuoteAtDifferentPhysicalPositionsReturnsBothCandidatesWithoutARegisteredHint()
      throws Exception {
    ObjectNode sourceMap = sourceMap(fixture("material-quotes.json"));
    List<ObjectNode> locations = locateQuote(sourceMap, "same", "");

    assertThat(locations).hasSize(2);
    assertThat(locations)
        .extracting(row -> integer(row, "startOffsetUtf16", "startOffset"))
        .containsExactlyInAnyOrder(9, 25);
    Set<String> candidates =
        locations.stream()
            .map(OntologyRefinementMaterialTest::sourceRefs)
            .flatMap(Set::stream)
            .collect(Collectors.toCollection(LinkedHashSet::new));
    assertThat(candidates).containsExactlyInAnyOrder("S-quote-first", "S-quote-second");

    assertThat(locateQuote(sourceMap, "same", "src/Quote.js:25")).hasSize(2);
    List<ObjectNode> registered = locateQuote(sourceMap, "same", "S-quote-second#part-2");
    assertThat(registered).hasSize(1);
    assertThat(integer(registered.get(0), "startOffsetUtf16", "startOffset")).isEqualTo(25);
    assertThat(sourceRefs(registered.get(0))).containsExactly("S-quote-second");
  }

  @Test
  void quoteLocationKeepsProjectedAndNonzeroPhysicalOffsetsDistinct() throws Exception {
    List<ObjectNode> locations =
        locateQuote(sourceMap(fixture("material-nonzero-source-start.json")), "same", "");

    assertThat(locations).hasSize(1);
    ObjectNode location = locations.get(0);
    assertThat(integer(location, "projectedStartOffsetUtf16")).isEqualTo(1);
    assertThat(integer(location, "startOffsetUtf16", "startOffset")).isEqualTo(101);
    assertThat(text(location, "path")).isEqualTo("src/Offset.java");
  }

  @Test
  void actualRegisteredMetadataUsesBodyOriginWhenRangeIsTrimmed() throws Exception {
    ObjectNode fixture = fixture("material-registered-metadata.json");
    String body =
        "List<UserBusiness> getBasicDataByKeyIdAndType(\n"
            + "            @Param(\"keyId\") String keyId,\n"
            + "            @Param(\"type\") String type);";

    List<ObjectNode> blocks = projectBlocks(input(fixture), sourceMap(fixture));
    assertThat(blocks).hasSize(1);
    assertThat(text(blocks.get(0), "text")).isEqualTo(body);
    assertThat(integer(blocks.get(0), "sourceStartOffsetUtf16", "sourceStart")).isEqualTo(447);

    List<ObjectNode> locations =
        locateQuote(sourceMap(fixture), "getBasicDataByKeyIdAndType", "");
    assertThat(locations).hasSize(1);
    assertThat(integer(locations.get(0), "startOffsetUtf16", "startOffset")).isEqualTo(466);
    assertThat(integer(locations.get(0), "projectedStartOffsetUtf16")).isEqualTo(19);
    assertThat(text(locations.get(0), "path")).isEqualTo(
        "jshERP-boot/src/main/java/com/jsh/erp/datasource/mappers/UserBusinessMapperEx.java");
  }

  @Test
  void uniquePhysicalQuoteRemainsAddressableAndRetainsTheOriginalHint() throws Exception {
    String hint = "S-unique#part-1";
    List<ObjectNode> locations =
        locateQuote(sourceMap(fixture("material-quotes.json")), "默认值", hint);

    assertThat(locations).hasSize(1);
    ObjectNode location = locations.get(0);
    assertThat(text(location, "hint", "originalHint", "sourceHint")).isEqualTo(hint);
    assertThat(sourceRefs(location)).containsExactly("S-unique");
    assertThat(text(location, "blockRef")).isEqualTo("part-1");
    assertThat(text(location, "path")).isEqualTo("src/Defaults.java");
    assertThat(integer(location, "startOffsetUtf16", "startOffset")).isEqualTo(36);
  }

  @Test
  void diagnosticsAndRegistrationsStayOutOfMaterialWhileBusinessConditionStaysComplete() {
    ObjectNode fixture = fixture("material-local.json");
    ObjectNode input = input(fixture);
    ObjectNode body = input.withArray("bodyStore").addObject();
    body.put("bodyRef", "B-condition~1");
    body.put("originalBodyRef", "B-condition");
    body.put("language", "JAVA");
    body.put(
        "text",
        "if (priceLimit.contains(\"4\")) {\r\n  return BigDecimal.ZERO;\r\n}\r\nreturn price;");
    ObjectNode conditionUnit = input.withArray("sourceUnits").addObject();
    conditionUnit.put("role", "BACKEND_IMPLEMENTATION");
    conditionUnit.put("unitRef", "S-condition");
    conditionUnit.putArray("selectionRefs");
    conditionUnit.putArray("useRefs").add("U-condition");
    conditionUnit
        .putArray("blocks")
        .addObject()
        .put("blockRef", "part-1")
        .put("bodyRef", "B-condition~1");

    List<ObjectNode> blocks = projectBlocks(input, sourceMap(fixture));
    String visible =
        blocks.stream().map(row -> text(row, "text")).collect(Collectors.joining("\n"));
    assertThat(visible).contains("priceLimit.contains(\"4\")", "BigDecimal.ZERO", "return price");
    assertThat(visible).doesNotContain("DIAGNOSTIC_ONLY", "QUOTE_OUTSIDE_SELECTED_BODY", "登记状态");
    List<ObjectNode> conditions =
        blocks.stream().filter(row -> "B-condition~1".equals(text(row, "bodyRef"))).toList();
    assertThat(conditions).hasSize(1);
    assertThat(conditions)
        .allSatisfy(
            row -> {
              assertThat(text(row, "originalBodyRef")).isEqualTo("B-condition");
              assertThat(sourceRefs(row)).contains("S-condition");
            });
  }

  @Test
  void buildWireDeduplicatesSharedBodiesKeepsIndependentUsesAndRetainsCandidateFacets()
      throws Exception {
    ObjectNode actualInput = input(fixture("material-local.json"));
    ObjectNode sourceMap = sourceMap(fixture("material-local.json"));
    ObjectNode wire = fixture("material-wire.json");
    appendUnselectedMissingMaterial(actualInput, sourceMap, wire);
    ObjectNode task = wire.path("buildTask").deepCopy();
    StructuredModelRequest request = requestOf(prepareWire(actualInput, sourceMap, task));

    assertThat(request.taskId()).isEqualTo("build-local-shared");
    assertThat(request.taskKind()).isEqualTo("BUILD");
    ObjectNode presented = requestInput(request);

    List<ObjectNode> bodies = arrayRows(presented, "sourceBodies");
    assertThat(bodies).hasSize(2);
    assertThat(bodies)
        .extracting(row -> text(row, "bodyRef"))
        .containsExactlyInAnyOrder("B1359~1", "B1359~2");
    for (ObjectNode body : bodies) {
      ObjectNode expected = bodyByRef(actualInput, text(body, "bodyRef"));
      assertThat(text(body, "text")).isEqualTo(text(expected, "text"));
      assertThat(text(body, "originalBodyRef")).isEqualTo("B1359");
    }

    List<ObjectNode> sourceUses = arrayRows(presented, "sourceUses");
    assertThat(sourceUses).hasSize(2);
    List<String> expectedSourceRefs =
        arrayRows(task, "sourceMenu").stream()
            .map(row -> text(row, "sourceRef"))
            .distinct()
            .toList();
    assertThat(expectedSourceRefs).containsExactly("S5027", "S5028");
    assertThat(sourceUses)
        .extracting(row -> text(row, "sourceRef"))
        .containsExactlyElementsOf(expectedSourceRefs);
    String sourceBasisKey = text(sourceMap, "sourceKey");
    assertThat(sourceUses)
        .allSatisfy(
            row -> {
              String sourceRef = text(row, "sourceRef");
              ObjectNode sourceUnit = rowBy(arrayRows(actualInput, "sourceUnits"), "unitRef", sourceRef);
              List<ObjectNode> expectedMenus =
                  arrayRows(task, "sourceMenu").stream()
                      .filter(menu -> sourceRef.equals(text(menu, "sourceRef")))
                      .toList();
              assertThat(expectedMenus).hasSize(2);
              assertThat(row.has("sourceKey")).isFalse();
              assertThat(row.path("useRefs").isArray()).isTrue();
              assertThat(textValues(row.path("useRefs")))
                  .containsExactlyElementsOf(textValues(sourceUnit.path("useRefs")));
              assertThat(row.path("blockRefs").isArray()).isTrue();
              assertThat(textValues(row.path("blockRefs")))
                  .containsExactlyInAnyOrder("part-1", "part-2");
              List<ObjectNode> presentedBlocks = arrayRows(row, "blocks");
              assertThat(presentedBlocks).hasSize(2);
              assertThat(presentedBlocks)
                  .extracting(block -> text(block, "sourceKey"))
                  .containsExactlyInAnyOrderElementsOf(
                      expectedMenus.stream().map(menu -> text(menu, "shortKey")).toList());
              for (ObjectNode menu : expectedMenus) {
                String blockRef = text(menu, "blockRef");
                ObjectNode expectedBlock = rowBy(arrayRows(sourceUnit, "blocks"), "blockRef", blockRef);
                ObjectNode presentedBlock = rowBy(presentedBlocks, "blockRef", blockRef);
                assertThat(text(presentedBlock, "sourceKey")).isEqualTo(text(menu, "shortKey"));
                assertThat(text(presentedBlock, "bodyRef"))
                    .isEqualTo(text(expectedBlock, "bodyRef"));
              }
            });
    assertThat(bodies.toString()).doesNotContain(sourceBasisKey);
    assertThat(sourceUses.toString()).doesNotContain(sourceBasisKey);

    assertThat(presented.has("bodyStore")).isFalse();
    assertThat(presented.has("sourceUnits")).isFalse();
    assertThat(presented.has("actualLocalDiagnostics")).isFalse();
    assertThat(presented.has("actualDeclaredRecords")).isFalse();
    assertThat(presented.has("privatePreparedPacket")).isFalse();

    List<ObjectNode> candidates = arrayRows(presented, "candidates");
    assertThat(candidates).hasSize(2);
    ObjectNode expectedCandidate = arrayRows(task, "candidateMenu").get(0);
    ObjectNode actualCandidate = rowBy(candidates, "shortKey", text(expectedCandidate, "shortKey"));
    assertThat(actualCandidate.path("record")).isEqualTo(expectedCandidate.path("record"));
    assertThat(actualCandidate.path("sourceFacets"))
        .isEqualTo(expectedCandidate.path("sourceFacets"));

    ObjectNode selectedMissing = task.deepCopy();
    ((ObjectNode) sourceMenu(selectedMissing).get(0))
        .put("sourceRef", "S-unselected-missing")
        .put("blockRef", "part-1");
    assertPrepareRejected(actualInput, sourceMap, selectedMissing);
  }

  @Test
  void buildWireClosesSchemaToTaskKindsAndAllowsMultipleObjectsAndOwnerFacets()
      throws Exception {
    ObjectNode fixture = fixture("material-local.json");
    ObjectNode task = wireTask("buildTask");
    StructuredModelRequest request = requestOf(prepareWire(input(fixture), sourceMap(fixture), task));
    ObjectNode presented = requestInput(request);
    ObjectNode schema = requestSchema(request);

    List<ObjectNode> candidates = arrayRows(presented, "candidates");
    assertThat(candidates).hasSize(2);
    assertThat(candidates)
        .extracting(row -> text(row, "category"))
        .containsOnly("objects");
    assertThat(candidates).allSatisfy(row -> assertThat(text(row, "key")).isNotBlank());
    assertThat(candidates)
        .filteredOn(row -> "OWNER_CONTEXT".equals(text(row, "role")))
        .hasSize(1);
    assertThat(candidates)
        .allSatisfy(
            row -> {
              assertThat(text(row.path("record"), "category")).isEqualTo("objects");
              assertThat(row.path("record").path("owners").isArray()).isTrue();
            });

    assertThat(schema.path("properties").isObject()).isTrue();
    assertThat(propertyNames(schema.path("properties")))
        .containsExactlyInAnyOrder(
            "objects",
            "links",
            "schemaVersion",
            "taskKey",
            "explicitDecisions",
            "readRequests",
            "issues");
    assertClosedObjectSchemas(schema);

  }

  @Test
  void patchWireBindsTargetAndAllowedFieldsWithoutBeforeAfterAndRejectsRoundFour()
      throws Exception {
    ObjectNode fixture = fixture("material-local.json");
    ObjectNode task = patchTask();
    StructuredModelRequest request = requestOf(prepareWire(input(fixture), sourceMap(fixture), task));

    assertThat(request.taskId()).isEqualTo("patch-local-order");
    assertThat(request.taskKind()).isEqualTo("PATCH");
    ObjectNode presented = requestInput(request);
    String visible = request.systemInstructions() + "\n" + presented;
    assertThat(visible)
        .contains(
            "entity.order",
            "e".repeat(64),
            "MISSING_OWNER",
            "WRONG_CONDITION",
            "meaning",
            "conditions");
    String schema = new String(request.outputJsonSchema().copyToByteArray(), StandardCharsets.UTF_8);
    assertThat(schema).contains("meaning", "conditions");
    assertThat(schema).doesNotContain("\"before\"", "\"after\"", "\"fullCatalog\"");

    ObjectNode roundFour = task.deepCopy();
    roundFour.put("round", 4);
    assertPrepareRejected(input(fixture), sourceMap(fixture), roundFour);
  }

  @Test
  void patchSchemaRequiresEveryWhitelistedFieldAndNoAdditionalPatchKeys() {
    ObjectNode fixture = fixture("material-local.json");
    ObjectNode task = patchTask();
    ObjectNode schema = requestSchema(buildRequest(input(fixture), sourceMap(fixture), task));

    assertObjectSchemasRequireEveryProperty(schema);

    ObjectNode patchSchema = (ObjectNode) schema.path("properties").path("patch");
    List<String> expectedPatchKeys = new ArrayList<>();
    expectedPatchKeys.add("support");
    expectedPatchKeys.addAll(textValues(task.path("allowedFields")));
    assertThat(propertyNames(patchSchema.path("properties")))
        .containsExactlyInAnyOrderElementsOf(expectedPatchKeys)
        .doesNotContain("before", "after", "fullCatalog");
    assertThat(textValues(patchSchema.path("required")))
        .containsExactlyInAnyOrderElementsOf(expectedPatchKeys);
  }

  @Test
  void wireRejectsUnregisteredOrOutOfScopeMenusAndFastModeAndExposesExactRequestMeasurements()
      throws Exception {
    ObjectNode fixture = fixture("material-local.json");
    ObjectNode actualInput = input(fixture);
    ObjectNode sourceMap = sourceMap(fixture);
    ObjectNode task = wireTask("buildTask");
    Object prepared = prepareWire(actualInput, sourceMap, task);
    StructuredModelRequest request = requestOf(prepared);

    assertThat(preparedJson(prepared, "input")).isEqualTo(requestInput(request));
    assertThat(preparedJson(prepared, "schema")).isEqualTo(requestSchema(request));
    assertThat(preparedLong(prepared, "presentedUtf8Bytes"))
        .isEqualTo(request.presentedUtf8Bytes());

    ObjectNode unregisteredSource = task.deepCopy();
    ((ObjectNode) sourceMenu(unregisteredSource).get(0)).put("blockRef", "part-missing");
    assertPrepareRejected(actualInput, sourceMap, unregisteredSource);

    ObjectNode duplicateMenuKey = task.deepCopy();
    ((ObjectNode) sourceMenu(duplicateMenuKey).get(1))
        .put("shortKey", sourceMenu(duplicateMenuKey).get(0).path("shortKey").asText());
    assertPrepareRejected(actualInput, sourceMap, duplicateMenuKey);

    ObjectNode outsideScope = task.deepCopy();
    ((ObjectNode) sourceMenu(outsideScope).get(0))
        .put("sourceTaskRef", "task-outside-scope");
    assertPrepareRejected(actualInput, sourceMap, outsideScope);

    ObjectNode unknownCandidate = patchTask();
    unknownCandidate.put("targetKey", "entity.unknown");
    assertPrepareRejected(actualInput, sourceMap, unknownCandidate);

    ObjectNode fastServiceWithoutFastMode = task.deepCopy();
    fastServiceWithoutFastMode
        .with("modelConfiguration")
        .put("serviceTier", "fast")
        .put("fastMode", false);
    assertPrepareRejected(actualInput, sourceMap, fastServiceWithoutFastMode);

    ObjectNode crossedFastMode = task.deepCopy();
    crossedFastMode.with("modelConfiguration").put("fastMode", true);
    assertPrepareRejected(actualInput, sourceMap, crossedFastMode);
  }

  private static List<ObjectNode> projectBlocks(ObjectNode input, ObjectNode sourceMap) {
    Object result = invoke("projectBlocks", input, sourceMap);
    return objectRows(result, "projectBlocks");
  }

  private static List<ObjectNode> locateQuote(ObjectNode sourceMap, String quote, String hint) {
    Object result = invoke("locateQuote", sourceMap, quote, hint);
    return objectRows(result, "locateQuote");
  }

  private static Object prepareWire(ObjectNode actualInput, ObjectNode sourceMap, ObjectNode task) {
    return invoke("prepareWire", actualInput, sourceMap, task);
  }

  private static StructuredModelRequest buildRequest(
      ObjectNode actualInput, ObjectNode sourceMap, ObjectNode task) {
    return OntologyRefinementMaterial.prepareActual(
            actualInput, sourceMap, new OntologyRefinementInput.Task(task))
        .request();
  }

  private static StructuredModelRequest requestOf(Object prepared) {
    Object request = instanceAccessor(prepared, "request");
    if (!(request instanceof StructuredModelRequest structured)) {
      throw new AssertionError("PreparedRead.request() must return StructuredModelRequest");
    }
    return structured;
  }

  private static ObjectNode requestInput(StructuredModelRequest request) {
    return objectBytes(request.untrustedInputJson().copyToByteArray(), "request input");
  }

  private static ObjectNode requestSchema(StructuredModelRequest request) {
    return objectBytes(request.outputJsonSchema().copyToByteArray(), "request schema");
  }

  private static JsonNode preparedJson(Object prepared, String accessor) {
    Object value = instanceAccessor(prepared, accessor);
    if (value instanceof JsonNode node) return node;
    if (value instanceof byte[] bytes) return parseJson(bytes, "PreparedRead." + accessor + "()");
    return JSON.valueToTree(value);
  }

  private static long preparedLong(Object prepared, String accessor) {
    Object value = instanceAccessor(prepared, accessor);
    if (value instanceof Number number) return number.longValue();
    if (value instanceof JsonNode node && node.isIntegralNumber()) return node.longValue();
    throw new AssertionError("PreparedRead." + accessor + "() must return an integer");
  }

  private static ObjectNode objectBytes(byte[] bytes, String description) {
    JsonNode value = parseJson(bytes, description);
    if (!(value instanceof ObjectNode object)) {
      throw new AssertionError(description + " must be a JSON object");
    }
    return object;
  }

  private static JsonNode parseJson(byte[] bytes, String description) {
    try {
      return JSON.readTree(bytes);
    } catch (IOException failure) {
      throw new AssertionError(description + " is not valid JSON", failure);
    }
  }

  private static Object instanceAccessor(Object target, String methodName) {
    if (target == null) throw new AssertionError("Cannot access " + methodName + " on null");
    Method method =
        Arrays.stream(target.getClass().getDeclaredMethods())
            .filter(candidate -> candidate.getName().equals(methodName))
            .filter(candidate -> candidate.getParameterCount() == 0)
            .findFirst()
            .orElseThrow(
                () ->
                    new AssertionError(
                        "Expected PreparedRead." + methodName + "() accessor is missing"));
    try {
      method.setAccessible(true);
      return method.invoke(target);
    } catch (IllegalAccessException access) {
      throw new AssertionError("Cannot invoke PreparedRead." + methodName + "()", access);
    } catch (InvocationTargetException failure) {
      throw new AssertionError(
          "PreparedRead." + methodName + "() accessor failed", failure.getCause());
    }
  }

  private static ObjectNode wireTask(String taskName) {
    ObjectNode wire = fixture("material-wire.json");
    JsonNode task = wire.get(taskName);
    if (!(task instanceof ObjectNode object)) {
      throw new AssertionError("Missing wire task: " + taskName);
    }
    return object.deepCopy();
  }

  private static void appendUnselectedMissingMaterial(
      ObjectNode actualInput, ObjectNode sourceMap, ObjectNode wire) {
    actualInput
        .withArray("sourceUnits")
        .add(wire.path("unselectedMissingInputUnit").deepCopy());
    sourceMap
        .withArray("readingBlocks")
        .add(wire.path("unselectedMissingReadingBlock").deepCopy());
  }

  private static ObjectNode patchTask() {
    ObjectNode task = wireTask("buildTask");
    task.put("taskKey", "patch-local-order");
    task.put("kind", "PATCH");
    task.put("targetKind", "objects");
    task.put("targetKey", "entity.order");
    task.put("preimageSha256", "e".repeat(64));
    task.putArray("allowedFields").add("meaning").add("conditions");
    task.putArray("namedErrors").add("MISSING_OWNER").add("WRONG_CONDITION");
    task.put("round", 1);
    return task;
  }

  private static ArrayNode sourceMenu(ObjectNode task) {
    JsonNode menu = task.get("sourceMenu");
    if (!(menu instanceof ArrayNode array)) {
      throw new AssertionError("sourceMenu must be an array");
    }
    return array;
  }

  private static List<ObjectNode> arrayRows(ObjectNode parent, String field) {
    return arrayRows(parent.get(field), field);
  }

  private static List<ObjectNode> arrayRows(JsonNode value, String field) {
    if (!(value instanceof ArrayNode array)) {
      throw new AssertionError(field + " must be an array");
    }
    List<ObjectNode> rows = new ArrayList<>();
    for (JsonNode row : array) {
      if (!(row instanceof ObjectNode object)) {
        throw new AssertionError(field + " must contain object rows");
      }
      rows.add(object);
    }
    return rows;
  }

  private static ObjectNode rowBy(List<ObjectNode> rows, String field, String expected) {
    List<ObjectNode> matches =
        rows.stream().filter(row -> expected.equals(text(row, field))).toList();
    if (matches.size() != 1) {
      throw new AssertionError(
          "Expected one " + field + " row for " + expected + ", got " + matches.size());
    }
    return matches.get(0);
  }

  private static ObjectNode bodyByRef(ObjectNode input, String bodyRef) {
    return rowBy(arrayRows(input, "bodyStore"), "bodyRef", bodyRef);
  }

  private static List<String> textValues(JsonNode values) {
    if (values == null || !values.isArray()) {
      throw new AssertionError("Expected a text array, got " + values);
    }
    List<String> result = new ArrayList<>();
    for (JsonNode value : values) {
      if (!value.isTextual()) throw new AssertionError("Expected text array value, got " + value);
      result.add(value.textValue());
    }
    return result;
  }

  private static List<String> propertyNames(JsonNode properties) {
    if (properties == null || !properties.isObject()) {
      throw new AssertionError("Expected a JSON object of schema properties");
    }
    List<String> names = new ArrayList<>();
    properties.fieldNames().forEachRemaining(names::add);
    return names;
  }

  private static void assertObjectSchemasRequireEveryProperty(JsonNode schema) {
    if (schema == null || schema.isNull()) return;
    if (schema.isObject()) {
      if ("object".equals(schema.path("type").asText())) {
        List<String> properties = propertyNames(schema.path("properties"));
        List<String> required = textValues(schema.path("required"));
        assertThat(required).doesNotHaveDuplicates();
        assertThat(required)
            .as("every object schema property must be required: %s", schema)
            .containsExactlyInAnyOrderElementsOf(properties);
        assertThat(required).hasSize(properties.size());
      }
      schema.fields().forEachRemaining(entry -> assertObjectSchemasRequireEveryProperty(entry.getValue()));
    } else if (schema.isArray()) {
      schema.forEach(OntologyRefinementMaterialTest::assertObjectSchemasRequireEveryProperty);
    }
  }

  private static void assertClosedObjectSchemas(JsonNode schema) {
    if (schema == null) return;
    if (schema.isObject()) {
      if ("object".equals(schema.path("type").asText())) {
        assertThat(schema.has("additionalProperties")).isTrue();
        assertThat(schema.path("additionalProperties").isBoolean()).isTrue();
        assertThat(schema.path("additionalProperties").booleanValue()).isFalse();
      }
      schema.fields().forEachRemaining(entry -> assertClosedObjectSchemas(entry.getValue()));
    } else if (schema.isArray()) {
      schema.forEach(OntologyRefinementMaterialTest::assertClosedObjectSchemas);
    }
  }

  private static void assertPrepareRejected(
      ObjectNode actualInput, ObjectNode sourceMap, ObjectNode task) {
    try {
      prepareWire(actualInput, sourceMap, task);
      throw new AssertionError("Expected prepareWire to reject task " + text(task, "taskKey"));
    } catch (AssertionError rejected) {
      if (rejected.getCause() == null) throw rejected;
      assertThat(rejected.getCause())
          .as("prepareWire rejection should be a validation failure")
          .isInstanceOfAny(IllegalArgumentException.class, IllegalStateException.class);
    }
  }

  private static Object invoke(String methodName, Object... arguments) {
    Class<?> type;
    try {
      type = Class.forName(MATERIAL);
    } catch (ClassNotFoundException missing) {
      throw new AssertionError("Expected production class is missing: " + MATERIAL, missing);
    }
    Method method =
        Arrays.stream(type.getDeclaredMethods())
            .filter(candidate -> candidate.getName().equals(methodName))
            .filter(candidate -> candidate.getParameterCount() == arguments.length)
            .filter(
                candidate -> {
                  Class<?>[] parameters = candidate.getParameterTypes();
                  for (int index = 0; index < parameters.length; index++) {
                    if (!parameters[index].isAssignableFrom(arguments[index].getClass())) return false;
                  }
                  return true;
                })
            .findFirst()
            .orElseThrow(
                () ->
                    new AssertionError(
                        "Expected package-private "
                            + methodName
                            + " helper on "
                            + MATERIAL));
    int visibility =
        method.getModifiers() & (Modifier.PUBLIC | Modifier.PROTECTED | Modifier.PRIVATE);
    if (!Modifier.isStatic(method.getModifiers()) || visibility != 0) {
      throw new AssertionError(methodName + " must be a static package-private helper");
    }
    try {
      method.setAccessible(true);
      return method.invoke(null, arguments);
    } catch (IllegalAccessException access) {
      throw new AssertionError("Cannot invoke " + methodName + " helper", access);
    } catch (InvocationTargetException failure) {
      throw new AssertionError(methodName + " helper failed", failure.getCause());
    }
  }

  private static List<ObjectNode> objectRows(Object result, String helper) {
    JsonNode tree = result instanceof JsonNode node ? node : JSON.valueToTree(result);
    if (tree.isObject() && tree.has("blocks")) tree = tree.get("blocks");
    if (!tree.isArray()) {
      throw new AssertionError(helper + " must return an array or collection of value rows");
    }
    List<ObjectNode> rows = new ArrayList<>();
    for (JsonNode row : tree) {
      if (!row.isObject()) throw new AssertionError(helper + " returned a non-object row: " + row);
      rows.add((ObjectNode) row);
    }
    return rows;
  }

  private static ObjectNode fixture(String name) {
    try (InputStream input = OntologyRefinementMaterialTest.class.getResourceAsStream("/refinement-v1/" + name)) {
      if (input == null) throw new AssertionError("Missing fixture: " + name);
      return (ObjectNode) JSON.readTree(input);
    } catch (IOException failure) {
      throw new AssertionError("Cannot read fixture: " + name, failure);
    }
  }

  private static ObjectNode input(ObjectNode fixture) {
    return fixture.path("input").deepCopy();
  }

  private static ObjectNode sourceMap(ObjectNode fixture) {
    return fixture.path("sourceMap").deepCopy();
  }

  private static String text(JsonNode row, String... fields) {
    JsonNode value = find(row, fields);
    if (value == null || !value.isTextual()) return "";
    return value.textValue();
  }

  private static int integer(JsonNode row, String... fields) {
    JsonNode value = find(row, fields);
    if (value == null || !value.isIntegralNumber() || !value.canConvertToInt()) {
      throw new AssertionError("Missing integer field " + Arrays.toString(fields) + " in " + row);
    }
    return value.intValue();
  }

  private static Set<String> useRefs(JsonNode row) {
    JsonNode refs = find(row, "useRefs");
    if (refs != null && refs.isArray()) {
      Set<String> values = new LinkedHashSet<>();
      refs.forEach(value -> values.add(value.textValue()));
      return values;
    }
    String one = text(row, "useRef");
    return one.isBlank() ? Set.of() : Set.of(one);
  }

  private static Set<String> sourceRefs(JsonNode row) {
    JsonNode refs =
        find(row, "sourceRefs", "sourceRef", "unitRefs", "unitRef", "sourceUnitRefs");
    if (refs != null && refs.isArray()) {
      Set<String> values = new LinkedHashSet<>();
      refs.forEach(value -> values.add(value.textValue()));
      return values;
    }
    return refs == null || !refs.isTextual() ? Set.of() : Set.of(refs.textValue());
  }

  private static JsonNode find(JsonNode row, String... fields) {
    for (String field : fields) {
      JsonNode direct = row.get(field);
      if (direct != null) return direct;
      for (String nested : List.of("location", "range", "sourceRange", "source", "physical")) {
        JsonNode parent = row.get(nested);
        if (parent != null && parent.isObject() && parent.has(field)) return parent.get(field);
      }
    }
    return null;
  }
}
