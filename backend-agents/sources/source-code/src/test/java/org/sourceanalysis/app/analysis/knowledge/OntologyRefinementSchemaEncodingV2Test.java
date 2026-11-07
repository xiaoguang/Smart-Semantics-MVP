package org.sourceanalysis.app.analysis.knowledge;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.networknt.schema.SchemaRegistry;
import com.networknt.schema.SpecificationVersion;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.sourceanalysis.app.analysis.knowledge.OntologyRefinementInput.PreparedRead;
import org.sourceanalysis.app.analysis.knowledge.OntologyRefinementInput.Task;
import org.sourceanalysis.app.artifact.CanonicalJsonCodec;

/** Large synthetic source menus exercise the explicit compact-schema encoding marker. */
class OntologyRefinementSchemaEncodingV2Test {

  private static final ObjectMapper JSON = new ObjectMapper();
  private static final CanonicalJsonCodec CANONICAL = new CanonicalJsonCodec();
  private static final String TASK_REF = "synthetic-schema-task";
  private static final String TASK_KEY = "synthetic-schema-build";
  private static final String SLOT = "slot-synthetic";
  private static final String SLOT_ALL = "slot-all-source-support";
  private static final String SCHEMA_ENCODING = "shared-enum-defs-v1";
  private static final String SOURCE_TEXT = "class GeneratedSource { String value() { return \"x\"; } }";
  private static final int SOURCE_COUNT = 416;

  @Test
  void markedV2BuilderFactorsLongSourceEnumsWithoutChangingAllowedResponseValues() {
    Fixture fixture = fixture(true);
    PreparedRead prepared = prepare(fixture);
    ObjectNode schema = prepared.schema();

    assertThat(schema.has("$defs"))
        .as("the explicit marker must select shared enum definitions")
        .isTrue();
    assertThat(prepared.sourceMap().path("schemaEncoding").asText()).isEqualTo(SCHEMA_ENCODING);
    PreparedRead markerless = prepare(fixture(false));
    assertThat(prepared.input()).isEqualTo(markerless.input());
    assertThat(prepared.request().untrustedInputJson().copyToByteArray())
        .isEqualTo(markerless.request().untrustedInputJson().copyToByteArray());
    assertThat(prepared.request().systemInstructions())
        .isEqualTo(markerless.request().systemInstructions());

    List<String> expectedKeys = fixture.sourceKeys();
    List<String> supportKeys = expectedKeys.subList(0, 2);
    assertThat(resolveEnum(schema, schema.at("/properties/readRequests/items/properties/existingSourceKeys/items")))
        .containsExactlyElementsOf(expectedKeys);
    assertThat(
            resolveEnum(
                schema,
                schema.at(
                    "/properties/issues/items/properties/support/items/properties/sourceKey")))
        .containsExactlyElementsOf(expectedKeys);
    assertThat(
            resolveEnum(
                schema,
                schema.at(
                    "/properties/byTarget/properties/"
                        + SLOT
                        + "/properties/records/properties/objects/items/properties/support/items/properties/sourceKey")))
        .containsExactlyElementsOf(supportKeys);
    assertThat(
            resolveEnum(
                schema,
                schema.at(
                    "/properties/byTarget/properties/"
                        + SLOT_ALL
                        + "/properties/records/properties/objects/items/properties/support/items/properties/sourceKey")))
        .containsExactlyElementsOf(expectedKeys);

    assertThat(CANONICAL.encodeCanonical(schema).size())
        .as("factored response schema bytes for %s long source keys", SOURCE_COUNT)
        .isLessThan(80_000);
    int compactSchemaBytes = prepared.request().outputJsonSchema().size();
    int markerlessSchemaBytes = markerless.request().outputJsonSchema().size();
    assertThat(compactSchemaBytes).isEqualTo(CANONICAL.encodeCanonical(schema).size());
    assertThat(prepared.presentedUtf8Bytes())
        .as("structured request bytes change only by the response schema byte delta")
        .isEqualTo(
            markerless.presentedUtf8Bytes() - markerlessSchemaBytes + compactSchemaBytes);
    assertThat(prepared.presentedUtf8Bytes())
        .as("factoring reduces the complete request even when the synthetic input itself is large")
        .isLessThan(markerless.presentedUtf8Bytes());
  }

  @Test
  void factoredResponseSchemaAcceptsOnlyIssuedAndSlotSupportedKeys() {
    Fixture fixture = fixture(true);
    ObjectNode schema = prepare(fixture).schema();
    var validator =
        SchemaRegistry.withDefaultDialect(SpecificationVersion.DRAFT_2020_12).getSchema(schema);
    String readableKey = fixture.sourceKeys().get(0);

    ObjectNode globalAllowed = baseResponse();
    globalAllowed
        .withArray("readRequests")
        .addObject()
        .put("question", "synthetic")
        .putArray("affectedKeys")
        .add("candidate-generated");
    ObjectNode request = (ObjectNode) globalAllowed.path("readRequests").get(0);
    request.put("whyCurrentMaterialIsInsufficient", "synthetic fixture");
    request.putArray("existingSourceKeys").add(readableKey);
    assertThat(validator.validate(globalAllowed)).isEmpty();

    ObjectNode unknownGlobal = globalAllowed.deepCopy();
    ((ObjectNode) unknownGlobal.path("readRequests").get(0))
        .withArray("existingSourceKeys")
        .set(0, JSON.getNodeFactory().textNode("locator-" + "f".repeat(64)));
    assertThat(validator.validate(unknownGlobal)).isNotEmpty();

    ObjectNode slotAllowed = baseResponse();
    ObjectNode byTarget = (ObjectNode) slotAllowed.path("byTarget");
    ObjectNode slot = (ObjectNode) byTarget.path(SLOT);
    slot.put("status", "PROPOSED");
    ObjectNode slotRecords = slot.putObject("records");
    slotRecords.putArray("objects").add(objectRecord(readableKey));
    slotRecords.putArray("links");
    slotRecords.putArray("actions");
    assertThat(validator.validate(slotAllowed)).isEmpty();

    ObjectNode outsideSlot = slotAllowed.deepCopy();
    ObjectNode support =
        (ObjectNode)
            outsideSlot.at("/byTarget/" + SLOT + "/records/objects/0/support/0");
    support.put("sourceKey", fixture.sourceKeys().get(2));
    assertThat(validator.validate(outsideSlot)).isNotEmpty();

    ObjectNode allSourcesAllowed = baseResponse();
    ObjectNode allSourcesSlot = (ObjectNode) allSourcesAllowed.at("/byTarget/" + SLOT_ALL);
    allSourcesSlot.put("status", "PROPOSED");
    ObjectNode allRecords = allSourcesSlot.putObject("records");
    allRecords.putArray("objects").add(objectRecord(fixture.sourceKeys().get(3)));
    allRecords.putArray("links");
    allRecords.putArray("actions");
    assertThat(validator.validate(allSourcesAllowed)).isEmpty();
  }

  @Test
  void markerlessScopedV2KeepsLegacyInlineSchemaAndUnknownMarkersFailClosed() {
    Fixture legacyFixture = fixture(false);
    PreparedRead legacy = prepare(legacyFixture);
    assertThat(legacy.schema().has("$defs")).isFalse();
    assertThat(
            strings(
                legacy.schema()
                    .at("/properties/readRequests/items/properties/existingSourceKeys/items/enum")))
        .containsExactlyElementsOf(legacyFixture.sourceKeys());
    assertThat(CANONICAL.encodeCanonical(legacy.schema()).size()).isGreaterThan(200_000);

    ObjectNode normalTask = legacyFixture.task().deepCopy();
    normalTask.with("modelConfiguration").put("serviceTier", "default").put("fastMode", false);
    PreparedRead normalV2 =
        OntologyRefinementMaterial.prepareActualV2(
            legacyFixture.actualInput(), legacyFixture.sourceMap(), new Task(normalTask));
    assertThat(CANONICAL.encodeCanonical(legacy.schema()).copyToByteArray())
        .as("markerless scoped-fast V2 leaves the existing V2 schema bytes unchanged")
        .isEqualTo(CANONICAL.encodeCanonical(normalV2.schema()).copyToByteArray());

    Fixture unknownMarker = fixture(false);
    unknownMarker.sourceMap().put("schemaEncoding", "unrecognized-enum-wire-v9");
    assertThatThrownBy(() -> prepare(unknownMarker)).isInstanceOf(IllegalArgumentException.class);

    Fixture malformedMarker = fixture(false);
    malformedMarker.sourceMap().put("schemaEncoding", 7);
    assertThatThrownBy(() -> prepare(malformedMarker)).isInstanceOf(IllegalArgumentException.class);
  }

  private static PreparedRead prepare(Fixture fixture) {
    return OntologyRefinementMaterial.prepareScopedFastV2(
        fixture.actualInput(), fixture.sourceMap(), new Task(fixture.task()));
  }

  private static Fixture fixture(boolean marked) {
    ObjectNode actualInput = JSON.createObjectNode();
    ObjectNode body = actualInput.putArray("bodyStore").addObject();
    body.put("bodyRef", "body-generated");
    body.put("originalBodyRef", "body-generated-original");
    body.put("language", "JAVA");
    body.put("text", SOURCE_TEXT);

    ObjectNode sourceMap = JSON.createObjectNode();
    sourceMap.putArray("originalBodies")
        .addObject()
        .put("bodyRef", "body-generated-original")
        .put("language", "JAVA")
        .put("text", SOURCE_TEXT);
    String sourceHash = sha256(SOURCE_TEXT);
    ObjectNode origin = sourceMap.putArray("bodyOrigins").addObject();
    origin.put("bodyRef", "body-generated-original");
    origin
        .putObject("range")
        .put("path", "synthetic/GeneratedSource.java")
        .put("sha256", sourceHash)
        .put("startOffsetUtf16", 0)
        .put("lengthUtf16", SOURCE_TEXT.length());

    ObjectNode task = JSON.createObjectNode();
    task.put("taskKey", TASK_KEY);
    task.put("kind", "BUILD");
    task.put("question", "Describe only the synthetic fixture candidates.");
    task.putArray("scopeTaskRefs").add(TASK_REF);
    ObjectNode candidate = task.putArray("candidateMenu").addObject();
    candidate.put("shortKey", "candidate-generated");
    candidate.put("taskRef", TASK_REF);
    candidate.put("category", "objects");
    candidate.put("key", "candidate-generated");
    candidate.putObject("record").put("key", "candidate-generated").put("kind", "DOCUMENT");
    candidate.putArray("sourceFacets");
    ArrayNode sourceMenu = task.putArray("sourceMenu");
    ArrayNode sourceUnits = actualInput.putArray("sourceUnits");
    ArrayNode readings = sourceMap.putArray("readingBlocks");
    ArrayNode locators = sourceMap.putArray("sourceLocators");

    List<String> sourceKeys = new ArrayList<>(SOURCE_COUNT);
    for (int index = 0; index < SOURCE_COUNT; index++) {
      sourceKeys.add("locator-" + sha256("synthetic-locator-" + index));
    }
    ObjectNode targetSlots = actualInput.putObject("targetSlots");
    addSlot(targetSlots, SLOT, sourceKeys, sourceKeys.subList(0, 2));
    addSlot(targetSlots, SLOT_ALL, sourceKeys, sourceKeys);

    for (int index = 0; index < SOURCE_COUNT; index++) {
      String digest = sha256("synthetic-locator-" + index);
      String key = sourceKeys.get(index);
      String sourceRef = "unit-" + index;
      String blockRef = "block-" + index;

      sourceMenu
          .addObject()
          .put("shortKey", key)
          .put("sourceTaskRef", TASK_REF)
          .put("sourceKey", "physical-" + digest)
          .put("sourceRef", sourceRef)
          .put("blockRef", blockRef);
      ObjectNode unit = sourceUnits.addObject();
      unit.put("role", "SYNTHETIC_SOURCE");
      unit.put("unitRef", sourceRef);
      unit.putArray("selectionRefs");
      unit.putArray("useRefs").add("synthetic-use-" + index);
      unit.putArray("blocks").addObject().put("blockRef", blockRef).put("bodyRef", "body-generated");

      ObjectNode reading = readings.addObject();
      reading.put("sourceRef", sourceRef);
      reading.put("blockRef", blockRef);
      reading.put("bodyRef", "body-generated");
      reading.put("originalBodyRef", "body-generated-original");
      reading
          .putObject("sourceRange")
          .put("bodyRef", "body-generated-original")
          .put("projectedStartOffsetUtf16", 0)
          .put("sourceStartOffsetUtf16", 0)
          .put("lengthUtf16", SOURCE_TEXT.length())
          .put("path", "synthetic/GeneratedSource.java")
          .put("sha256", sourceHash);
      ObjectNode locator = locators.addObject();
      locator.put("unitRef", sourceRef);
      locator.put("path", "synthetic/GeneratedSource.java");
      locator
          .putObject("range")
          .put("startOffsetUtf16", 0)
          .put("lengthUtf16", SOURCE_TEXT.length())
          .put("sha256", sourceHash);
    }

    task.putArray("recordKinds").add("objects").add("links").add("actions");
    ObjectNode configuration = task.putObject("modelConfiguration");
    configuration.put("model", "synthetic-fixture");
    configuration.put("reasoningEffort", "minimal");
    configuration.put("serviceTier", "fast");
    configuration.put("fastMode", true);
    if (marked) sourceMap.put("schemaEncoding", SCHEMA_ENCODING);
    return new Fixture(actualInput, sourceMap, task, List.copyOf(sourceKeys));
  }

  private static void addSlot(
      ObjectNode slots, String key, List<String> readableKeys, List<String> supportKeys) {
    ObjectNode slot = slots.putObject(key);
    slot.putObject("targetRef").put("taskRef", TASK_REF).put("category", "objects");
    slot.putObject("facet").put("kind", "objects").put("recordRef", "candidate-generated");
    slot.putArray("requestedKinds").add("objects").add("links").add("actions");
    ObjectNode roles = slot.putObject("sourceRoles");
    ArrayNode readable = roles.putArray("readableSourceKeys");
    readableKeys.forEach(readable::add);
    ArrayNode support = roles.putArray("supportSourceKeys");
    supportKeys.forEach(support::add);
    roles.putObject("byRole").putArray("SYNTHETIC_SOURCE").add(readableKeys.get(0));
  }

  private static ObjectNode baseResponse() {
    ObjectNode response = JSON.createObjectNode();
    response.put("schemaVersion", "ontology-refinement-response-v2");
    response.put("taskKey", TASK_KEY);
    ObjectNode byTarget = response.putObject("byTarget");
    addEmptySlot(byTarget, SLOT);
    addEmptySlot(byTarget, SLOT_ALL);
    response.putArray("readRequests");
    response.putArray("issues");
    return response;
  }

  private static void addEmptySlot(ObjectNode byTarget, String key) {
    ObjectNode slot = byTarget.putObject(key);
    slot.put("status", "NO_SUPPORTED_ADDITION");
    ObjectNode records = slot.putObject("records");
    records.putArray("objects");
    records.putArray("links");
    records.putArray("actions");
  }

  private static ObjectNode objectRecord(String supportKey) {
    ObjectNode object = JSON.createObjectNode();
    object.put("key", "new-synthetic-object");
    object.put("name", "Synthetic object");
    object.put("meaning", "Synthetic fixture only.");
    object.put("kind", "DOCUMENT");
    object.putNull("documentRef");
    ObjectNode identity = object.putObject("identity");
    identity.put("name", "Synthetic object");
    identity.put("meaning", "Synthetic fixture only.");
    identity.putArray("support").add(support(supportKey));
    object.putArray("properties");
    object.putArray("relationships");
    object.putArray("owners");
    object.putArray("conditions");
    object.putArray("actions");
    object.putArray("results");
    object.putArray("support").add(support(supportKey));
    return object;
  }

  private static ObjectNode support(String key) {
    return JSON.createObjectNode().put("sourceKey", key).put("quote", "class GeneratedSource");
  }

  private static List<String> resolveEnum(ObjectNode root, JsonNode schema) {
    JsonNode resolved = schema;
    if (schema.has("$ref")) {
      String reference = schema.path("$ref").asText();
      assertThat(reference).startsWith("#/$defs/");
      resolved = root.path("$defs").path(reference.substring("#/$defs/".length()));
    }
    return strings(resolved.path("enum"));
  }

  private static List<String> strings(JsonNode values) {
    List<String> result = new ArrayList<>();
    values.forEach(value -> result.add(value.asText()));
    return result;
  }

  private static String sha256(String value) {
    try {
      return HexFormat.of()
          .formatHex(MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8)));
    } catch (Exception unavailable) {
      throw new IllegalStateException(unavailable);
    }
  }

  private record Fixture(
      ObjectNode actualInput, ObjectNode sourceMap, ObjectNode task, List<String> sourceKeys) {}
}
