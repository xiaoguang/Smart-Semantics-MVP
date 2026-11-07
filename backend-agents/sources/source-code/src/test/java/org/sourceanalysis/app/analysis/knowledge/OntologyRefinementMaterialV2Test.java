package org.sourceanalysis.app.analysis.knowledge;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.networknt.schema.SchemaRegistry;
import com.networknt.schema.SpecificationVersion;
import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;
import org.assertj.core.api.SoftAssertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.sourceanalysis.app.adapter.provider.StructuredModelProvider;
import org.sourceanalysis.app.adapter.provider.StructuredModelRawCapture;
import org.sourceanalysis.app.adapter.provider.StructuredModelRequest;
import org.sourceanalysis.app.adapter.provider.StructuredModelResponse;
import org.sourceanalysis.app.analysis.interpretation.ModelRuntimeIdentityV1;
import org.sourceanalysis.app.analysis.knowledge.OntologyRefinementInput.PreparedRead;
import org.sourceanalysis.app.analysis.knowledge.OntologyRefinementInput.Task;
import org.sourceanalysis.app.artifact.AnalysisRunId;
import org.sourceanalysis.app.artifact.ImmutableBytes;
import org.sourceanalysis.app.runtime.modeljob.BoundedModelJobExecutor;
import org.sourceanalysis.app.runtime.modeljob.PrivateModelJobResultStore;

/** Fixed-slot V2 material and response contract for service-ticket fixtures. */
class OntologyRefinementMaterialV2Test {

  private static final ObjectMapper JSON = new ObjectMapper();
  private static final String TASK_REF = "ontology-use-local-canonical-l";
  private static final String TASK_KEY = TASK_REF;
  private static final String SOURCE_KEY = "source-basis:" + "a".repeat(64);
  private static final String SLOT_KEY = "slot-ticket-view";
  private static final String HANDLER_KEY = "ticket-handler";
  private static final String POLICY_KEY = "ticket-policy-reader";
  private static final int UNIT_SOURCE_BASE_UTF16 = 37;
  private static final String SOURCE_TEXT =
      "final class ServiceTicketHandler {\n"
          + "  String parentFor(String ticketId) { return ticketId; }\n"
          + "  boolean canSave(String state) { return state.equals(\"ACTIVE\"); }\n"
          + "}\n";
  private static final ModelRuntimeIdentityV1 IDENTITY =
      new ModelRuntimeIdentityV1("scripted", "service-ticket-fixture", "minimal", "read-only");

  @TempDir Path temporaryDirectory;

  @Test
  void v2FactoryBuildsClosedFixedSlotSchemaWithBusinessViewFields() throws Exception {
    MaterialFixture fixture = fixture();
    PreparedRead prepared = prepareActualV2(fixture);
    ObjectNode schema = prepared.schema();

    assertThat(publicFactory()).isNotNull();
    assertThat(prepared.request().taskId()).isEqualTo(TASK_KEY);
    assertThat(schema.at("/properties/schemaVersion/const").asText())
        .isEqualTo("ontology-refinement-response-v2");
    assertThat(fieldNames(schema.path("properties")))
        .containsExactlyInAnyOrder(
            "schemaVersion", "taskKey", "byTarget", "readRequests", "issues");
    assertThat(schema.path("additionalProperties").asBoolean()).isFalse();

    JsonNode byTarget = schema.at("/properties/byTarget");
    assertThat(byTarget.path("additionalProperties").asBoolean()).isFalse();
    assertThat(fieldNames(byTarget.path("properties"))).containsExactly(SLOT_KEY);
    assertThat(strings(byTarget.path("required"))).containsExactly(SLOT_KEY);

    JsonNode slot = byTarget.path("properties").path(SLOT_KEY);
    assertThat(slot.path("additionalProperties").asBoolean()).isFalse();
    assertThat(fieldNames(slot.path("properties"))).containsExactlyInAnyOrder("status", "records");
    assertThat(strings(slot.at("/properties/status/enum")))
        .containsExactlyInAnyOrder("PROPOSED", "NO_SUPPORTED_ADDITION");
    JsonNode records = slot.path("properties").path("records");
    assertThat(records.path("additionalProperties").asBoolean()).isFalse();
    assertThat(fieldNames(records.path("properties")))
        .containsExactlyInAnyOrder("objects", "links");
    assertThat(strings(records.path("required"))).containsExactlyInAnyOrder("objects", "links");
    assertThat(records.path("properties").has("actions")).isFalse();
    assertThat(slot.path("properties").has("targetRef")).isFalse();
    assertThat(slot.path("properties").has("facet")).isFalse();

    JsonNode objectItem = records.at("/properties/objects/items");
    assertThat(strings(objectItem.at("/properties/kind/enum")))
        .containsExactlyInAnyOrder("DOCUMENT", "DETAIL_LINE");
    assertThat(objectItem.at("/properties/documentRef").isObject()).isTrue();
    JsonNode linkItem = records.at("/properties/links/items");
    assertNullableReferencePair(linkItem.at("/properties/referenceDirection"));
    assertNullableReferencePair(linkItem.at("/properties/businessDirection"));

    JsonNode connections = linkItem.at("/properties/connections");
    assertThat(connections.path("type").asText()).isEqualTo("array");
    assertThat(connections.at("/items/additionalProperties").asBoolean()).isFalse();
    assertThat(fieldNames(connections.at("/items/properties")))
        .containsExactlyInAnyOrder(
            "holderRef", "holderField", "targetRef", "targetIdentityField", "support");
    assertThat(strings(connections.at("/items/required")))
        .containsExactlyInAnyOrder(
            "holderRef", "holderField", "targetRef", "targetIdentityField", "support");

    JsonNode condition = linkItem.at("/properties/conditions/items");
    assertThat(fieldNames(condition.path("properties")))
        .contains("kind", "when", "support", "operationScope");
    assertThat(strings(condition.path("required")))
        .contains("kind", "when", "support", "operationScope");
    assertThat(strings(condition.at("/properties/operationScope/enum")))
        .containsExactlyInAnyOrder(
            "RELATION_ESTABLISHMENT",
            "PAGE_SELECTION",
            "SAVE_PERMISSION",
            "ACTION_TRIGGER",
            "RESULT_WRITEBACK",
            "UNRESOLVED");

    // Reading permission is broader than citation permission. A readable policy source cannot
    // support a proposal in this slot unless the slot's program-owned support list permits it.
    assertThat(
            strings(
                records.at(
                    "/properties/objects/items/properties/support/items/properties/sourceKey/enum")))
        .containsExactly(HANDLER_KEY);
    assertThat(
            strings(
                records.at(
                    "/properties/links/items/properties/connections/items/properties/support/items/properties/sourceKey/enum")))
        .containsExactly(HANDLER_KEY);
    assertThat(
            strings(
                schema.at(
                    "/properties/readRequests/items/properties/existingSourceKeys/items/enum")))
        .containsExactlyInAnyOrder(HANDLER_KEY, POLICY_KEY);
    assertThat(fieldNames(schema.at("/properties/readRequests/items/properties")))
        .containsExactlyInAnyOrder(
            "question", "affectedKeys", "whyCurrentMaterialIsInsufficient", "existingSourceKeys");
    assertThat(fieldNames(schema.at("/properties/issues/items/properties")))
        .containsExactlyInAnyOrder("key", "affectedKeys", "problem", "support");
  }

  @Test
  void v3LinksOnlySlotRestrictsTypedEndpointsToIssuedObjectKeys() throws Exception {
    MaterialFixture fixture = linksOnlyFixtureWithNonObjectCandidate();
    PreparedRead prepared = prepareActualV3(fixture);
    JsonNode presented = assertActualV3RequestCopies(prepared);
    JsonNode schema = prepared.schema();

    assertThat(presented.path("schemaVersion").asText())
        .isEqualTo("ontology-refinement-material-v3");
    assertThat(schema.at("/properties/schemaVersion/const").asText())
        .isEqualTo("ontology-refinement-response-v3");
    assertThat(presented.toString()).doesNotContain("shortKey");
    assertThat(presented.path("candidates").findValuesAsText("key"))
        .contains("ticket-document", "ticket-line");

    List<String> issuedObjects = List.of("ticket-document", "ticket-line");
    JsonNode link =
        schema.at(
            "/properties/byTarget/properties/slot-ticket-view/properties/records/properties/links/items");
    List<JsonNode> references =
        List.of(
            link.at("/properties/from"),
            link.at("/properties/to"),
            link.at("/properties/owners/items"),
            pairEndpoint(link.at("/properties/referenceDirection"), "fromRef"),
            pairEndpoint(link.at("/properties/referenceDirection"), "toRef"),
            pairEndpoint(link.at("/properties/businessDirection"), "fromRef"),
            pairEndpoint(link.at("/properties/businessDirection"), "toRef"),
            link.at("/properties/connections/items/properties/holderRef"),
            link.at("/properties/connections/items/properties/targetRef"));

    for (JsonNode reference : references) {
      assertThat(strings(reference.path("enum"))).containsExactlyElementsOf(issuedObjects);
      for (String rejected : List.of("ticket-doc", "采购订单", "unknown-object", "Service ticket")) {
        assertSchemaRejects(reference, rejected);
      }
    }
    assertThat(link.at("/properties/documentRef").isMissingNode())
        .as("a links-only slot cannot emit object records with documentRef")
        .isTrue();
  }

  @Test
  void v3ObjectSlotUsesLocalDefinitionsAndAllowsUncopiedCandidateReferences() throws Exception {
    MaterialFixture fixture = fixture();
    PreparedRead prepared = prepareActualV3(fixture);
    JsonNode presented = assertActualV3RequestCopies(prepared);
    JsonNode schema = prepared.schema();
    JsonNode object =
        schema.at(
            "/properties/byTarget/properties/slot-ticket-view/properties/records/properties/objects/items");
    JsonNode objectKey = object.at("/properties/key");
    JsonNode documentRef = object.at("/properties/documentRef");

    assertThat(presented.toString()).doesNotContain("shortKey");
    assertThat(presented.path("candidates").findValuesAsText("key"))
        .contains("ticket-document", "ticket-line");
    assertSchemaAccepts(objectKey, "local:new-ticket");
    for (String rejected : List.of("ticket-document", "ticket-line", "freeform-key", "服务工单")) {
      assertSchemaRejects(objectKey, rejected);
    }
    assertSchemaAccepts(documentRef, "ticket-document");
    assertSchemaAccepts(documentRef, "local:new-ticket");
    for (String rejected : List.of("ticket-doc", "采购订单", "unknown-object", "Service ticket")) {
      assertSchemaRejects(documentRef, rejected);
    }

    // Referencing an issued old object does not require copying it into the response's objects.
    ObjectNode response = JSON.createObjectNode();
    response.put("schemaVersion", "ontology-refinement-response-v3");
    response.put("taskKey", TASK_KEY);
    ObjectNode byTarget = response.putObject("byTarget");
    ObjectNode slot = byTarget.putObject(SLOT_KEY);
    slot.put("status", "PROPOSED");
    ObjectNode records = slot.putObject("records");
    records.putArray("objects");
    ObjectNode edge = linkRecord("candidate-edge", "ticket-document", "ticket-line");
    removeV3QuoteFields(edge);
    for (JsonNode connection : edge.path("connections")) {
      ((ObjectNode) connection).put("holderRef", "ticket-line");
      ((ObjectNode) connection).put("targetRef", "ticket-document");
    }
    records.putArray("links").add(edge);
    response.putArray("readRequests");
    response.putArray("issues");

    assertThat(
            SchemaRegistry.withDefaultDialect(SpecificationVersion.DRAFT_2020_12)
                .getSchema(schema)
                .validate(response))
        .isEmpty();
  }

  @Test
  void v3ActionTargetsUseIssuedObjectAndActionKeysOnly() throws Exception {
    PreparedRead withoutObjectDefinitions =
        prepareActualV3(actionTargetsFixture(false));
    JsonNode noObjectInput = assertActualV3RequestCopies(withoutObjectDefinitions);
    JsonNode noObjectSchema = withoutObjectDefinitions.schema();
    JsonNode noObjectRecords =
        noObjectSchema.at(
            "/properties/byTarget/properties/slot-ticket-view/properties/records/properties");
    JsonNode noObjectActionTargets =
        noObjectRecords.at("/actions/items/properties/targets/items");
    JsonNode noObjectLink = noObjectRecords.at("/links/items");
    List<String> objectAndActionKeys =
        List.of("ticket-document", "ticket-line", "ticket-save-action");

    assertThat(noObjectInput.toString()).doesNotContain("shortKey");
    JsonNode issuedTargetSchema = issuedEnumBranch(noObjectSchema, noObjectActionTargets);
    assertThat(issuedTargetSchema).isNotNull();
    assertThat(strings(issuedTargetSchema.path("enum")))
        .containsExactlyElementsOf(objectAndActionKeys);
    for (String accepted : objectAndActionKeys)
      assertSchemaAcceptsFromRoot(noObjectSchema, noObjectActionTargets, accepted);
    for (String rejected :
        List.of(
            "ticket-count-measure", "ticket-action", "unknown-object", "Service ticket", "订单动作")) {
      assertSchemaRejectsFromRoot(noObjectSchema, noObjectActionTargets, rejected);
    }
    for (String endpoint : List.of("from", "to")) {
      JsonNode endpointSchema = noObjectLink.at("/properties/" + endpoint);
      JsonNode issuedEndpointSchema = issuedEnumBranch(noObjectSchema, endpointSchema);
      assertThat(issuedEndpointSchema).isNotNull();
      assertThat(strings(issuedEndpointSchema.path("enum")))
          .containsExactly("ticket-document", "ticket-line");
      assertSchemaRejectsFromRoot(noObjectSchema, endpointSchema, "ticket-save-action");
      assertSchemaRejectsFromRoot(noObjectSchema, endpointSchema, "ticket-count-measure");
      assertSchemaRejectsFromRoot(noObjectSchema, endpointSchema, "unknown-object");
    }
    assertSchemaAcceptsFromRoot(noObjectSchema, noObjectActionTargets, "local:new-target");

    PreparedRead withObjectDefinitions = prepareActualV3(actionTargetsFixture(true));
    JsonNode withObjectSchema = withObjectDefinitions.schema();
    JsonNode withObjectTargets =
        withObjectSchema.at(
            "/properties/byTarget/properties/slot-ticket-view/properties/records/properties/actions/items/properties/targets/items");
    assertSchemaAcceptsFromRoot(withObjectSchema, withObjectTargets, "local:new-target");

    PreparedRead measuresOnly = prepareActualV3(measuresOnlyFixture());
    JsonNode measuresOnlySchema = measuresOnly.schema();
    JsonNode measureOwners =
        measuresOnlySchema.at(
            "/properties/byTarget/properties/slot-ticket-view/properties/records/properties/measures/items/properties/owners/items");
    assertSchemaRejectsFromRoot(measuresOnlySchema, measureOwners, "local:new-target");
  }

  @Test
  void v3FastMaterialPreservesTheSharedEnumRecipe() throws Exception {
    MaterialFixture base = fixture();
    ObjectNode sourceMap = base.sourceMap().deepCopy();
    sourceMap.put(
        "schemaEncoding", OntologyRefinementMaterial.SHARED_ENUM_SCHEMA_ENCODING);
    ObjectNode task = base.task().deepCopy();
    task.with("modelConfiguration").put("serviceTier", "fast").put("fastMode", true);
    MaterialFixture fastFixture =
        new MaterialFixture(base.actualInput(), sourceMap, task);

    PreparedRead fastV2 = prepareScopedFastV2(fastFixture);
    assertThat(fastV2.schema().path("$defs").isObject()).isTrue();
    PreparedRead fastV3 = prepareActualV3(fastFixture);
    JsonNode presented = assertActualV3RequestCopies(fastV3);

    assertThat(presented.path("schemaVersion").asText())
        .isEqualTo("ontology-refinement-material-v3");
    assertThat(fastV3.schema().at("/properties/schemaVersion/const").asText())
        .isEqualTo("ontology-refinement-response-v3");
    assertThat(fastV3.schema().path("$defs")).isEqualTo(fastV2.schema().path("$defs"));
  }

  @Test
  void v3ResolverReturnsTheExactRegisteredUnitAndUtf16Coordinates() throws Exception {
    MaterialFixture fixture = unitEvidenceFixture();
    String originalText =
        fixture.sourceMap().path("originalBodies").get(0).path("text").asText();
    String expectedText = fixture.actualInput().path("bodyStore").get(0).path("text").asText();
    int projectedStart = originalText.indexOf("😀");
    int sourceBase = UNIT_SOURCE_BASE_UTF16;
    String expectedPath = "src/main/java/fixture/tickets/ServiceTicket.java";

    ObjectNode receipt =
        resolveIssuedUnit(fixture.actualInput(), fixture.sourceMap(), fixture.task(), HANDLER_KEY);

    assertThat(receipt.path("schemaVersion").asText())
        .isEqualTo("ontology-source-unit-receipt-v1");
    assertThat(receipt.path("verification").asText())
        .isEqualTo("REGISTERED_CONTINUOUS_UNIT");
    assertThat(fieldNames(receipt))
        .containsExactlyInAnyOrder(
            "schemaVersion",
            "verification",
            "sourceKey",
            "sourceTaskRef",
            "sourceBasisKey",
            "sourceRef",
            "blockRef",
            "path",
            "sha256",
            "sourceStartOffsetUtf16",
            "lengthUtf16",
            "text");
    assertThat(receipt.path("sourceKey").asText()).isEqualTo(HANDLER_KEY);
    assertThat(receipt.path("sourceTaskRef").asText()).isEqualTo(TASK_REF);
    assertThat(receipt.path("sourceBasisKey").asText()).isEqualTo(SOURCE_KEY);
    assertThat(receipt.path("sourceRef").asText()).isEqualTo("S-ticket-handler");
    assertThat(receipt.path("blockRef").asText()).isEqualTo("part-1");
    assertThat(receipt.path("path").asText()).isEqualTo(expectedPath);
    assertThat(receipt.path("sha256").asText()).isEqualTo(sha256(originalText));
    assertThat(receipt.path("sourceStartOffsetUtf16").asInt())
        .isEqualTo(sourceBase + projectedStart);
    assertThat(receipt.path("lengthUtf16").asInt()).isEqualTo(expectedText.length());
    assertThat(receipt.path("text").asText()).isEqualTo(expectedText);
    assertThat(expectedText).contains("\r\n", "😀");
  }

  @Test
  void v3ResolverRejectsUnknownAmbiguousAndDiscontinuousSourceUnits() throws Exception {
    MaterialFixture fixture = unitEvidenceFixture();
    assertThatThrownBy(
            () ->
                resolveIssuedUnit(
                    fixture.actualInput(),
                    fixture.sourceMap(),
                    fixture.task(),
                    "unissued-source"))
        .isInstanceOf(IllegalArgumentException.class);

    ObjectNode ambiguousTask = fixture.task().deepCopy();
    ObjectNode duplicate =
        ambiguousTask.withArray("sourceMenu").addObject();
    duplicate.setAll((ObjectNode) ambiguousTask.path("sourceMenu").get(0).deepCopy());
    duplicate.put("sourceRef", "S-ticket-policy");
    assertThatThrownBy(
            () ->
                resolveIssuedUnit(
                    fixture.actualInput(), fixture.sourceMap(), ambiguousTask, HANDLER_KEY))
        .isInstanceOf(IllegalArgumentException.class);

    ObjectNode discontinuousInput = fixture.actualInput().deepCopy();
    ObjectNode body = (ObjectNode) discontinuousInput.withArray("bodyStore").get(0);
    body.put("text", body.path("text").asText() + "unregistered suffix");
    assertThatThrownBy(
            () ->
                resolveIssuedUnit(
                    discontinuousInput, fixture.sourceMap(), fixture.task(), HANDLER_KEY))
        .isInstanceOf(IllegalArgumentException.class);
  }

  @Test
  void v3SupportUsesSlotAllowedSourceKeysWithoutQuoteOrReadOnlyLeakage() throws Exception {
    MaterialFixture fixture = fixture();
    PreparedRead prepared = prepareActualV3(fixture);
    JsonNode input = assertActualV3RequestCopies(prepared);
    JsonNode schema = prepared.schema();
    JsonNode slotRoles = input.at("/targetSlots/slot-ticket-view/sourceRoles");
    assertThat(strings(slotRoles.path("readableSourceKeys")))
        .containsExactly(HANDLER_KEY, POLICY_KEY);
    assertThat(strings(slotRoles.path("supportSourceKeys"))).containsExactly(HANDLER_KEY);

    ObjectNode readOnlyUnit =
        resolveIssuedUnit(fixture.actualInput(), fixture.sourceMap(), fixture.task(), POLICY_KEY);
    assertThat(readOnlyUnit.path("sourceKey").asText()).isEqualTo(POLICY_KEY);

    JsonNode supportItem =
        schema.at(
            "/properties/byTarget/properties/slot-ticket-view/properties/records/properties/objects/items/properties/support/items");
    JsonNode issuedSupportSchema = issuedEnumBranch(schema, supportItem);
    assertThat(issuedSupportSchema).isNotNull();
    assertThat(strings(issuedSupportSchema.path("enum")))
        .containsExactly(HANDLER_KEY);

    ObjectNode supportedUnit = JSON.createObjectNode().put("sourceKey", HANDLER_KEY);
    assertSchemaAcceptsObjectFromRoot(schema, supportItem, supportedUnit);
    assertSchemaRejectsObjectFromRoot(schema, supportItem, JSON.createObjectNode());
    assertSchemaRejectsObjectFromRoot(
        schema, supportItem, JSON.createObjectNode().put("sourceKey", POLICY_KEY));
    assertSchemaRejectsObjectFromRoot(
        schema,
        supportItem,
        JSON.createObjectNode().put("sourceKey", HANDLER_KEY).put("quote", "parentFor(ticketId)"));
  }

  @Test
  void v2BuildWithoutSlotsUsesRootRecordArraysAndKeepsBusinessViewFields() throws Exception {
    MaterialFixture fixture = noSlotFixture();
    PreparedRead prepared = prepareActualV2(fixture);
    JsonNode schema = prepared.schema();
    JsonNode presented = JSON.readTree(prepared.request().untrustedInputJson().copyToByteArray());

    assertThat(prepared.request().taskKind()).isEqualTo("BUILD");
    assertThat(fixture.actualInput().has("targetSlots")).isFalse();
    assertThat(presented.has("targetSlots")).isFalse();
    assertThat(schema.at("/properties/schemaVersion/const").asText())
        .isEqualTo("ontology-refinement-response-v2");
    assertThat(fieldNames(schema.path("properties")))
        .containsExactlyInAnyOrder(
            "schemaVersion", "taskKey", "objects", "links", "readRequests", "issues");
    assertThat(schema.path("additionalProperties").asBoolean()).isFalse();
    assertThat(schema.path("properties").has("byTarget")).isFalse();
    assertThat(strings(schema.path("required")))
        .containsExactlyInAnyOrder(
            "schemaVersion", "taskKey", "objects", "links", "readRequests", "issues");

    JsonNode objects = schema.at("/properties/objects/items");
    assertThat(strings(objects.at("/properties/kind/enum")))
        .containsExactlyInAnyOrder("DOCUMENT", "DETAIL_LINE");
    assertThat(objects.at("/properties/documentRef").isObject()).isTrue();
    JsonNode links = schema.at("/properties/links/items");
    assertNullableReferencePair(links.at("/properties/referenceDirection"));
    assertNullableReferencePair(links.at("/properties/businessDirection"));
    assertThat(links.at("/properties/connections/type").asText()).isEqualTo("array");
  }

  @Test
  void preparedRequestKeepsSharedSourceBodiesAndSourceUsesAndProgramOwnedSlots() throws Exception {
    MaterialFixture fixture = fixture();
    PreparedRead prepared = prepareActualV2(fixture);
    JsonNode presented = JSON.readTree(prepared.request().untrustedInputJson().copyToByteArray());

    assertThat(presented.path("schemaVersion").asText())
        .isEqualTo("ontology-refinement-material-v2");
    assertThat(presented.path("sourceBodies")).hasSize(1);
    assertThat(presented.path("sourceBodies").get(0).path("bodyRef").asText())
        .isEqualTo("B-service-ticket");
    assertThat(presented.path("sourceUses")).hasSize(2);
    assertThat(presented.path("sourceUses").findValuesAsText("sourceRef"))
        .containsExactly("S-ticket-handler", "S-ticket-policy");
    assertThat(presented.has("sources")).isFalse();
    JsonNode presentedSlot = presented.at("/targetSlots/slot-ticket-view");
    JsonNode actualSlot = fixture.actualInput().at("/targetSlots/slot-ticket-view");
    assertThat(presentedSlot.path("facet")).isEqualTo(actualSlot.path("facet"));
    assertThat(presentedSlot.path("requestedKinds")).isEqualTo(actualSlot.path("requestedKinds"));
    assertThat(presentedSlot.path("sourceRoles")).isEqualTo(actualSlot.path("sourceRoles"));
    assertThat(presentedSlot.has("targetRef")).isFalse();
    assertThat(presentedSlot.has("responseFingerprint")).isFalse();
    assertThat(presentedSlot.has("projectionPointer")).isFalse();
    assertThat(presentedSlot.has("recordPointer")).isFalse();
    assertThat(presentedSlot.toString()).doesNotContain("ontology-use-local-canonical-l");
    assertThat(prepared.sourceMap().path("targetSlots").path(SLOT_KEY).path("targetRef"))
        .isEqualTo(fixture.actualInput().path("targetSlots").path(SLOT_KEY).path("targetRef"));
    assertThat(prepared.sourceMap().path("targetSlots").path(SLOT_KEY).path("sourceRoles"))
        .isEqualTo(fixture.actualInput().path("targetSlots").path(SLOT_KEY).path("sourceRoles"));
  }

  @Test
  void legacyFactoryStillBuildsOnlyTheStrictV1ResponseContract() throws Exception {
    MaterialFixture fixture = fixture();
    PreparedRead v1 =
        OntologyRefinementMaterial.prepareActual(
            fixture.actualInput(), fixture.sourceMap(), new Task(fixture.task()));
    PreparedRead v2 = prepareActualV2(fixture);

    assertThat(v1.schema().at("/properties/schemaVersion/const").asText())
        .isEqualTo("ontology-refinement-response-v1");
    assertThat(v1.schema().at("/properties/objects/items/properties/kind").isMissingNode())
        .isTrue();
    assertThat(
            v1.schema().at("/properties/links/items/properties/referenceDirection").isMissingNode())
        .isTrue();
    assertThat(
            v1.schema().at("/properties/links/items/properties/businessDirection").isMissingNode())
        .isTrue();
    assertThat(v1.schema().at("/properties/links/items/properties/connections").isMissingNode())
        .isTrue();
    assertThat(
            SchemaRegistry.withDefaultDialect(SpecificationVersion.DRAFT_2020_12)
                .getSchema(v1.schema())
                .validate(validV2Response()))
        .isNotEmpty();
  }

  @Test
  void scriptedProviderRoundTripsV2RequestAndPersistsTheClosedResponse() throws Exception {
    MaterialFixture fixture = fixture();
    PreparedRead prepared = prepareActualV2(fixture);
    ObjectNode response = validV2Response();
    ScriptedProvider provider = new ScriptedProvider(JSON.writeValueAsBytes(response));
    PrivateModelJobResultStore store = store("v2-valid");

    List<OntologyRefinementInput.ReadingResult> results =
        refiner(provider, store).execute(refinementInput(), List.of(prepared));
    ObjectNode saved = store.readOntologyOutcome(TASK_KEY).orElseThrow();
    JsonNode capturedRequest =
        JSON.readTree(provider.request().untrustedInputJson().copyToByteArray());
    JsonNode capturedSchema =
        JSON.readTree(provider.request().outputJsonSchema().copyToByteArray());

    assertThat(provider.calls().get()).isEqualTo(1);
    assertThat(provider.request().taskKind()).isEqualTo("BUILD");
    assertThat(capturedRequest.path("sourceBodies")).hasSize(1);
    assertThat(capturedRequest.path("sourceUses")).hasSize(2);
    assertThat(capturedSchema).isEqualTo(prepared.schema());
    assertThat(results).hasSize(1);
    assertThat(results.get(0).toJson().path("metadata").path("structureValid").asBoolean())
        .isTrue();
    assertThat(saved.path("metadata").path("structureValid").asBoolean()).isTrue();
    assertThat(saved.path("response")).isEqualTo(response);
    assertThat(
            saved
                .path("response")
                .at("/byTarget/slot-ticket-view/records/objects/1/documentRef")
                .asText())
        .isEqualTo("proposed-ticket-document");
    assertThat(
            saved
                .path("response")
                .at("/byTarget/slot-ticket-view/records/links/0/referenceDirection/fromRef")
                .asText())
        .isEqualTo("proposed-ticket-document");
    assertThat(
            saved
                .path("response")
                .at("/byTarget/slot-ticket-view/records/links/0/businessDirection/fromRef")
                .asText())
        .isEqualTo("proposed-ticket-line");
    assertThat(
            saved
                .path("response")
                .at("/byTarget/slot-ticket-view/records/links/0/connections")
                .findValuesAsText("holderField"))
        .containsExactly("serviceTicketId", "policyId");
    assertThat(
            saved
                .path("response")
                .at("/byTarget/slot-ticket-view/records/links/0/conditions/0/operationScope")
                .asText())
        .isEqualTo("SAVE_PERMISSION");
    assertThat(saved.path("response").has("globalFactIds")).isFalse();
    assertThat(store.readOntologyRaw(TASK_KEY)).isPresent();
  }

  @Test
  void v2OverlayRetainsSlotIdentityAndRewritesEveryOrderedReferenceAsCandidate() throws Exception {
    MaterialFixture fixture = fixture();
    PreparedRead prepared = prepareActualV2(fixture);
    ObjectNode response = validV2Response();
    ScriptedProvider provider = new ScriptedProvider(JSON.writeValueAsBytes(response));
    PrivateModelJobResultStore store = store("v2-overlay");
    OntologyRefinementInput input = refinementInput();

    List<OntologyRefinementInput.ReadingResult> readings =
        refiner(provider, store).execute(input, List.of(prepared));
    assertThat(readings).hasSize(1);
    assertThat(readings.get(0).toJson().path("response").path("byTarget").has(SLOT_KEY)).isTrue();

    OntologyRefinementInput.EffectiveCatalog emptyBaseline =
        OntologyRefinementOverlay.apply(input, List.of());
    ObjectNode collisionBaseline = emptyBaseline.toJson();
    ObjectNode existingDocument = collisionBaseline.withArray("objects").addObject();
    existingDocument.put("key", "proposed-ticket-document");
    existingDocument.put("name", "Existing service document");
    existingDocument.put("kind", "DOCUMENT");
    existingDocument.put("candidateState", "CURRENT");
    existingDocument.put("adoptionState", "ADOPTED");
    existingDocument.put("formalState", "FORMALLY_ADMITTED");
    ObjectNode existingLine = collisionBaseline.withArray("objects").addObject();
    existingLine.put("key", "proposed-ticket-line");
    existingLine.put("name", "Existing detail line");
    existingLine.put("kind", "DETAIL_LINE");
    existingLine.put("candidateState", "CANDIDATE");
    existingLine.put("adoptionState", "NOT_ADOPTED");
    existingLine.put("formalState", "NOT_FORMALLY_ADMITTED");

    OntologyRefinementInput.EffectiveCatalog result =
        OntologyRefinementOverlay.apply(
            input, OntologyRefinementInput.EffectiveCatalog.reopen(collisionBaseline), readings);
    ObjectNode effective = result.toJson();

    JsonNode document = candidateForSlot(effective.path("objects"), SLOT_KEY, "DOCUMENT");
    assertThat(document)
        .as("the generated document is retained beside the pre-existing colliding key")
        .isNotNull();
    String generatedDocumentRef = document.path("key").asText();
    assertThat(generatedDocumentRef)
        .startsWith("response-local:" + TASK_KEY + ":" + SLOT_KEY + ":");
    assertThat(generatedDocumentRef).isNotEqualTo("proposed-ticket-document");
    assertThat(document.path("targetRef"))
        .isEqualTo(fixture.actualInput().path("targetSlots").path(SLOT_KEY).path("targetRef"));
    assertThat(document.path("targetSlot").asText()).isEqualTo(SLOT_KEY);
    assertThat(document.path("candidateState").asText()).isEqualTo("CANDIDATE");
    assertThat(document.path("adoptionState").asText()).isEqualTo("NOT_ADOPTED");
    assertThat(document.path("formalState").asText()).isEqualTo("NOT_FORMALLY_ADMITTED");

    JsonNode detailLine = candidateForSlot(effective.path("objects"), SLOT_KEY, "DETAIL_LINE");
    assertThat(detailLine.path("kind").asText()).isEqualTo("DETAIL_LINE");
    assertThat(detailLine.path("documentRef").asText()).isEqualTo(generatedDocumentRef);
    String generatedLineRef = detailLine.path("key").asText();
    assertThat(generatedLineRef).startsWith("response-local:" + TASK_KEY + ":" + SLOT_KEY + ":");
    assertThat(effective.path("objects").findValuesAsText("key"))
        .contains(
            "proposed-ticket-document",
            "proposed-ticket-line",
            generatedDocumentRef,
            generatedLineRef);
    JsonNode acceptedBefore = recordByKey(effective.path("objects"), "proposed-ticket-document");
    assertThat(acceptedBefore.path("name").asText()).isEqualTo("Existing service document");
    assertThat(acceptedBefore.path("candidateState").asText()).isEqualTo("CURRENT");
    assertThat(acceptedBefore.path("adoptionState").asText()).isEqualTo("ADOPTED");
    assertThat(acceptedBefore.path("formalState").asText()).isEqualTo("FORMALLY_ADMITTED");
    assertThat(detailLine.path("targetRef")).isEqualTo(document.path("targetRef"));
    assertThat(detailLine.path("targetSlot").asText()).isEqualTo(SLOT_KEY);
    assertThat(detailLine.path("adoptionState").asText()).isEqualTo("NOT_ADOPTED");

    List<JsonNode> slotRelations = recordsForSlot(effective.path("relations"), SLOT_KEY);
    assertThat(slotRelations).hasSize(1);
    JsonNode relation = slotRelations.get(0);
    assertThat(relation.path("from").asText()).isEqualTo(generatedDocumentRef);
    assertThat(relation.path("to").asText()).isEqualTo(generatedLineRef);
    assertThat(relation.at("/referenceDirection/fromRef").asText()).isEqualTo(generatedDocumentRef);
    assertThat(relation.at("/referenceDirection/toRef").asText()).isEqualTo(generatedLineRef);
    assertThat(relation.at("/businessDirection/fromRef").asText()).isEqualTo(generatedLineRef);
    assertThat(relation.at("/businessDirection/toRef").asText()).isEqualTo(generatedDocumentRef);
    assertThat(relation.path("connections").findValuesAsText("holderField"))
        .containsExactly("serviceTicketId", "policyId");
    assertThat(relation.path("connections").findValuesAsText("holderRef"))
        .containsExactly(generatedLineRef, generatedLineRef);
    assertThat(relation.path("connections").findValuesAsText("targetRef"))
        .containsExactly(generatedDocumentRef, generatedDocumentRef);
    assertThat(relation.path("conditions").get(0).path("operationScope").asText())
        .isEqualTo("SAVE_PERMISSION");
    assertThat(relation.path("targetRef")).isEqualTo(document.path("targetRef"));
    assertThat(relation.path("targetSlot").asText()).isEqualTo(SLOT_KEY);
    assertThat(relation.path("adoptionState").asText()).isEqualTo("NOT_ADOPTED");
    assertThat(relation.at("/support/0/sourceKey").asText()).isEqualTo(HANDLER_KEY);
    assertThat(relation.at("/connections/0/support/0/sourceKey").asText()).isEqualTo(HANDLER_KEY);
    assertThat(effective.path("issues").findValuesAsText("reasonCode"))
        .contains("UNKNOWN_TYPED_ENDPOINT");
    assertThat(store.readOntologyRaw(TASK_KEY)).isPresent();
  }

  @Test
  void overlayRetainsRawButIsolatesSchemaValidDetailLineWithoutDocumentBinding() throws Exception {
    ObjectNode response = validV2Response();
    ((ObjectNode) response.at("/byTarget/slot-ticket-view/records/objects/1"))
        .putNull("documentRef");
    byte[] responseBytes = JSON.writeValueAsBytes(response);

    V2OverlayRun run = runV2Overlay(response, "v2-null-detail-document-ref");
    ObjectNode saved = run.store().readOntologyOutcome(TASK_KEY).orElseThrow();

    assertThat(run.readings().get(0).toJson().path("metadata").path("structureValid").asBoolean())
        .isTrue();
    assertThat(saved.path("response")).isEqualTo(response);
    assertThat(run.store().readOntologyRaw(TASK_KEY))
        .hasValueSatisfying(
            raw -> assertThat(raw.capturedUtf8().copyToByteArray()).isEqualTo(responseBytes));
    assertThat(candidateForSlot(run.effective().toJson().path("objects"), SLOT_KEY, "DOCUMENT"))
        .isNotNull();
    assertThat(candidateForSlot(run.effective().toJson().path("objects"), SLOT_KEY, "DETAIL_LINE"))
        .as("a schema-valid null parent does not create a complete detail-line candidate")
        .isNull();
  }

  @Test
  void overlayDoesNotAdoptRecordsFromNoSupportedAdditionSlot() throws Exception {
    ObjectNode response = validV2Response();
    ((ObjectNode) response.at("/byTarget/slot-ticket-view")).put("status", "NO_SUPPORTED_ADDITION");
    byte[] responseBytes = JSON.writeValueAsBytes(response);

    V2OverlayRun run = runV2Overlay(response, "v2-no-supported-addition-with-records");
    ObjectNode saved = run.store().readOntologyOutcome(TASK_KEY).orElseThrow();
    ObjectNode effective = run.effective().toJson();

    assertThat(run.readings().get(0).toJson().path("metadata").path("structureValid").asBoolean())
        .isTrue();
    assertThat(saved.path("response")).isEqualTo(response);
    assertThat(run.store().readOntologyRaw(TASK_KEY))
        .hasValueSatisfying(
            raw -> assertThat(raw.capturedUtf8().copyToByteArray()).isEqualTo(responseBytes));
    assertThat(recordsForSlot(effective.path("objects"), SLOT_KEY)).isEmpty();
    assertThat(recordsForSlot(effective.path("relations"), SLOT_KEY)).isEmpty();
  }

  @Test
  void overlayIsolatesSchemaValidEdgesWithInvalidTypedNestedReferences() throws Exception {
    List<TypedReferenceCase> cases =
        List.of(
            new TypedReferenceCase(
                "connection-holder-missing", "connection-holder", "missing-object"),
            new TypedReferenceCase(
                "connection-holder-wrong-category", "connection-holder", "ticket-line-owner"),
            new TypedReferenceCase(
                "connection-target-missing", "connection-target", "missing-object"),
            new TypedReferenceCase(
                "connection-target-wrong-category", "connection-target", "ticket-line-owner"),
            new TypedReferenceCase(
                "reference-direction-from-wrong-category", "reference-from", "ticket-line-owner"),
            new TypedReferenceCase(
                "reference-direction-to-missing", "reference-to", "missing-object"),
            new TypedReferenceCase(
                "business-direction-from-missing", "business-from", "missing-object"),
            new TypedReferenceCase(
                "business-direction-to-wrong-category", "business-to", "ticket-line-owner"));
    SoftAssertions softly = new SoftAssertions();

    for (TypedReferenceCase candidate : cases) {
      ObjectNode response = validResponseWithTypedReferenceFailure(candidate);
      byte[] responseBytes = JSON.writeValueAsBytes(response);
      V2OverlayRun run = runV2Overlay(response, "v2-invalid-typed-ref-" + candidate.name());
      ObjectNode saved = run.store().readOntologyOutcome(TASK_KEY).orElseThrow();
      ObjectNode effective = run.effective().toJson();

      softly
          .assertThat(
              run.readings().get(0).toJson().path("metadata").path("structureValid").asBoolean())
          .as(candidate.name() + " remains a schema-valid response")
          .isTrue();
      softly
          .assertThat(saved.path("response"))
          .as(candidate.name() + " raw structured response is retained")
          .isEqualTo(response);
      softly
          .assertThat(run.store().readOntologyRaw(TASK_KEY))
          .as(candidate.name() + " provider raw answer is retained")
          .hasValueSatisfying(
              raw ->
                  softly
                      .assertThat(raw.capturedUtf8().copyToByteArray())
                      .as(candidate.name() + " exact captured bytes")
                      .isEqualTo(responseBytes));
      softly
          .assertThat(candidateForSlot(effective.path("objects"), SLOT_KEY, "DOCUMENT"))
          .as(candidate.name() + " keeps valid document sibling")
          .isNotNull();
      softly
          .assertThat(candidateForSlot(effective.path("objects"), SLOT_KEY, "DETAIL_LINE"))
          .as(candidate.name() + " keeps valid detail-line sibling")
          .isNotNull();
      softly
          .assertThat(recordsForSlot(effective.path("relations"), SLOT_KEY))
          .as(candidate.name() + " isolates only the edge with the bad nested reference")
          .hasSize(1);
    }

    softly.assertAll();
  }

  @Test
  void providerResponseRejectsMissingExtraAndDuplicateFixedSlots() throws Exception {
    MaterialFixture fixture = fixture();
    PreparedRead prepared = prepareActualV2(fixture);
    ObjectNode valid = validV2Response();
    ObjectNode missing = valid.deepCopy();
    ((ObjectNode) missing.path("byTarget")).remove(SLOT_KEY);
    ObjectNode missingDetailLineDocumentRef = valid.deepCopy();
    ((ObjectNode) missingDetailLineDocumentRef.at("/byTarget/slot-ticket-view/records/objects/1"))
        .remove("documentRef");
    ObjectNode extra = valid.deepCopy();
    extra
        .with("byTarget")
        .set("unregistered-slot", valid.path("byTarget").path(SLOT_KEY).deepCopy());
    List<ResponseCase> cases =
        List.of(
            new ResponseCase("missing", JSON.writeValueAsBytes(missing)),
            new ResponseCase("extra", JSON.writeValueAsBytes(extra)),
            new ResponseCase(
                "missing-detail-line-document-ref",
                JSON.writeValueAsBytes(missingDetailLineDocumentRef)),
            new ResponseCase(
                "duplicate", duplicateSlotResponse(valid).getBytes(StandardCharsets.UTF_8)));

    for (ResponseCase candidate : cases) {
      ScriptedProvider provider = new ScriptedProvider(candidate.bytes());
      PrivateModelJobResultStore store = store("v2-invalid-" + candidate.name());
      OntologyRefinementInput.ReadingResult result =
          refiner(provider, store).execute(refinementInput(), List.of(prepared)).get(0);
      ObjectNode saved = store.readOntologyOutcome(TASK_KEY).orElseThrow();

      assertThat(provider.calls().get()).as(candidate.name()).isEqualTo(1);
      assertThat(result.toJson().path("metadata").path("structureValid").asBoolean())
          .as(candidate.name())
          .isFalse();
      assertThat(saved.path("metadata").path("structureValid").asBoolean())
          .as(candidate.name())
          .isFalse();
      assertThat(saved.path("metadata").path("requestStarted").asBoolean()).isTrue();
      assertThat(store.readOntologyRaw(TASK_KEY)).isPresent();
      assertThat(store.readOntologyRaw(TASK_KEY).orElseThrow().capturedUtf8().copyToByteArray())
          .isEqualTo(candidate.bytes());
    }
  }

  @Test
  void v2QuoteLocationsFollowIssuedRegistrationOrderWhileV1LookupRemainsStable() {
    ObjectNode sourceMap = fixture().sourceMap().deepCopy();
    ObjectNode sourceMapBefore = sourceMap.deepCopy();
    List<ObjectNode> legacyBefore =
        OntologyRefinementMaterial.locateQuote(sourceMap, "parentFor", null);
    List<ObjectNode> orderedV2 =
        OntologyRefinementMaterial.locateQuoteV2(sourceMap, "parentFor", null);

    assertThat(orderedV2).hasSize(1);
    assertThat(strings(orderedV2.get(0).path("sourceRefs")))
        .containsExactly("S-ticket-handler", "S-ticket-policy");
    assertThat(strings(orderedV2.get(0).path("registeredHints")))
        .containsExactly("S-ticket-handler#part-1", "S-ticket-policy#part-1");
    assertThat(strings(orderedV2.get(0).path("blockRefs"))).containsExactly("part-1");

    ObjectNode reversedSourceMap = sourceMap.deepCopy();
    reverse(reversedSourceMap.withArray("readingBlocks"));
    List<ObjectNode> reversedV2 =
        OntologyRefinementMaterial.locateQuoteV2(reversedSourceMap, "parentFor", null);
    assertThat(reversedV2).hasSize(1);
    assertThat(strings(reversedV2.get(0).path("sourceRefs")))
        .containsExactly("S-ticket-policy", "S-ticket-handler");
    assertThat(strings(reversedV2.get(0).path("registeredHints")))
        .containsExactly("S-ticket-policy#part-1", "S-ticket-handler#part-1");
    assertThat(reversedV2.get(0).path("blockRef").asText()).isEqualTo("part-1");
    for (String physicalField :
        List.of(
            "path",
            "sha256",
            "projectedStartOffsetUtf16",
            "startOffsetUtf16",
            "sourceStartOffsetUtf16",
            "lengthUtf16")) {
      assertThat(reversedV2.get(0).path(physicalField))
          .as("registration order does not change physical field %s", physicalField)
          .isEqualTo(orderedV2.get(0).path(physicalField));
    }
    List<ObjectNode> reversedLegacy =
        OntologyRefinementMaterial.locateQuote(reversedSourceMap, "parentFor", null);
    assertThat(reversedLegacy).hasSize(1);
    assertThat(reversedLegacy.get(0).path("path")).isEqualTo(orderedV2.get(0).path("path"));
    assertThat(strings(reversedLegacy.get(0).path("sourceRefs")))
        .containsExactlyInAnyOrder("S-ticket-handler", "S-ticket-policy");

    List<ObjectNode> legacyAfter =
        OntologyRefinementMaterial.locateQuote(sourceMap, "parentFor", null);
    assertThat(legacyBefore)
        .as("the existing default quote entrypoint remains the v1 control")
        .isEqualTo(legacyAfter)
        .hasSize(1);
    assertThat(strings(legacyBefore.get(0).path("sourceRefs")))
        .containsExactlyInAnyOrder("S-ticket-handler", "S-ticket-policy");
    assertThat(legacyBefore.get(0).path("path")).isEqualTo(orderedV2.get(0).path("path"));
    assertThat(sourceMap).isEqualTo(sourceMapBefore);
  }

  @Test
  void targetSlotCannotInjectAnOutputSchema() {
    MaterialFixture fixture = fixture();
    fixture
        .actualInput()
        .with("targetSlots")
        .with(SLOT_KEY)
        .putObject("responseSchema")
        .put("type", "object");

    assertThatThrownBy(() -> prepareActualV2(fixture)).isInstanceOf(IllegalArgumentException.class);
  }

  @Test
  void scopedFastV2FactoryKeepsTheExistingFastConfigurationBoundary() throws Exception {
    MaterialFixture fastFixture = fixture();
    ObjectNode fastTask = fastFixture.task().deepCopy();
    fastTask.with("modelConfiguration").put("serviceTier", "fast").put("fastMode", true);
    PreparedRead fastPrepared =
        prepareScopedFastV2(
            new MaterialFixture(fastFixture.actualInput(), fastFixture.sourceMap(), fastTask));

    assertThat(fastPrepared.schema().at("/properties/schemaVersion/const").asText())
        .isEqualTo("ontology-refinement-response-v2");
    MaterialFixture normalFixture = fixture();
    PreparedRead legacyNormal =
        OntologyRefinementMaterial.prepareActual(
            normalFixture.actualInput(), normalFixture.sourceMap(), new Task(normalFixture.task()));
    assertThat(legacyNormal.schema().at("/properties/schemaVersion/const").asText())
        .isEqualTo("ontology-refinement-response-v1");
    assertThatThrownBy(
            () ->
                OntologyRefinementMaterial.prepareScopedFast(
                    normalFixture.actualInput(),
                    normalFixture.sourceMap(),
                    new Task(normalFixture.task())))
        .isInstanceOf(IllegalArgumentException.class);
    assertThatThrownBy(() -> prepareScopedFastV2(normalFixture))
        .isInstanceOf(IllegalArgumentException.class);
  }

  private static Method publicFactory() throws Exception {
    Method factory =
        OntologyRefinementMaterial.class.getMethod(
            "prepareActualV2", ObjectNode.class, ObjectNode.class, Task.class);
    assertThat(Modifier.isPublic(factory.getModifiers())).isTrue();
    assertThat(Modifier.isStatic(factory.getModifiers())).isTrue();
    assertThat(factory.getReturnType()).isEqualTo(PreparedRead.class);
    return factory;
  }

  private static PreparedRead prepareActualV3(MaterialFixture fixture) throws Exception {
    try {
      Method factory =
          OntologyRefinementMaterial.class.getMethod(
              "prepareActualV3", ObjectNode.class, ObjectNode.class, Task.class);
      assertThat(Modifier.isPublic(factory.getModifiers())).isTrue();
      assertThat(Modifier.isStatic(factory.getModifiers())).isTrue();
      assertThat(factory.getReturnType()).isEqualTo(PreparedRead.class);
      return (PreparedRead)
          factory.invoke(null, fixture.actualInput(), fixture.sourceMap(), new Task(fixture.task()));
    } catch (InvocationTargetException failure) {
      Throwable cause = failure.getCause();
      if (cause instanceof Exception exception) throw exception;
      if (cause instanceof Error error) throw error;
      throw new AssertionError(cause);
    } catch (NoSuchMethodException missing) {
      throw new AssertionError(
          "missing v3 material API: OntologyRefinementMaterial.prepareActualV3(actualInput, sourceMap, Task)",
          missing);
    }
  }

  private static ObjectNode resolveIssuedUnit(
      ObjectNode actualInput, ObjectNode sourceMap, ObjectNode taskWire, String issuedSourceKey)
      throws Exception {
    try {
      Method resolver =
          OntologyRefinementMaterial.class.getDeclaredMethod(
              "resolveIssuedUnit",
              ObjectNode.class,
              ObjectNode.class,
              ObjectNode.class,
              String.class);
      resolver.setAccessible(true);
      Object result = resolver.invoke(null, actualInput, sourceMap, taskWire, issuedSourceKey);
      assertThat(result).isInstanceOf(ObjectNode.class);
      return ((ObjectNode) result).deepCopy();
    } catch (InvocationTargetException failure) {
      Throwable cause = failure.getCause();
      if (cause instanceof Exception exception) throw exception;
      if (cause instanceof Error error) throw error;
      throw new AssertionError(cause);
    } catch (NoSuchMethodException missing) {
      throw new AssertionError(
          "missing registered V3 evidence API: "
              + "OntologyRefinementMaterial.resolveIssuedUnit(actualInput, sourceMap, taskWire, issuedSourceKey)",
          missing);
    }
  }

  private static JsonNode assertActualV3RequestCopies(PreparedRead prepared) throws Exception {
    JsonNode actualInput =
        JSON.readTree(prepared.request().untrustedInputJson().copyToByteArray());
    JsonNode actualSchema = JSON.readTree(prepared.request().outputJsonSchema().copyToByteArray());
    assertThat(actualInput).isEqualTo(prepared.input());
    assertThat(actualSchema).isEqualTo(prepared.schema());
    return actualInput;
  }

  private static JsonNode pairEndpoint(JsonNode pairSchema, String endpoint) {
    if ("object".equals(pairSchema.path("type").asText())) {
      return pairSchema.at("/properties/" + endpoint);
    }
    JsonNode branches = pairSchema.has("anyOf") ? pairSchema.path("anyOf") : pairSchema.path("oneOf");
    for (JsonNode branch : branches) {
      if ("object".equals(branch.path("type").asText())) {
        return branch.at("/properties/" + endpoint);
      }
    }
    throw new AssertionError("reference pair schema has no object branch: " + pairSchema);
  }

  private static JsonNode issuedEnumBranch(JsonNode rootSchema, JsonNode schema) {
    if (schema.path("enum").isArray()) return schema;
    JsonNode reference = schema.path("$ref");
    if (reference.isTextual() && reference.asText().startsWith("#/")) {
      JsonNode resolved = rootSchema.at(reference.asText().substring(1));
      if (!resolved.isMissingNode()) {
        JsonNode found = issuedEnumBranch(rootSchema, resolved);
        if (found != null) return found;
      }
    }
    for (String keyword : List.of("anyOf", "oneOf", "allOf")) {
      for (JsonNode branch : schema.path(keyword)) {
        JsonNode found = issuedEnumBranch(rootSchema, branch);
        if (found != null) return found;
      }
    }
    JsonNode properties = schema.path("properties");
    if (properties.isObject()) {
      Iterator<JsonNode> propertySchemas = properties.elements();
      while (propertySchemas.hasNext()) {
        JsonNode found = issuedEnumBranch(rootSchema, propertySchemas.next());
        if (found != null) return found;
      }
    }
    if (schema.has("items")) {
      JsonNode found = issuedEnumBranch(rootSchema, schema.path("items"));
      if (found != null) return found;
    }
    return null;
  }

  private static void assertSchemaAcceptsFromRoot(
      JsonNode rootSchema, JsonNode schema, String value) {
    assertSchemaFromRoot(rootSchema, schema, JSON.getNodeFactory().textNode(value), true);
  }

  private static void assertSchemaRejectsFromRoot(
      JsonNode rootSchema, JsonNode schema, String value) {
    assertSchemaFromRoot(rootSchema, schema, JSON.getNodeFactory().textNode(value), false);
  }

  private static void assertSchemaAcceptsObjectFromRoot(
      JsonNode rootSchema, JsonNode schema, JsonNode value) {
    assertSchemaFromRoot(rootSchema, schema, value, true);
  }

  private static void assertSchemaRejectsObjectFromRoot(
      JsonNode rootSchema, JsonNode schema, JsonNode value) {
    assertSchemaFromRoot(rootSchema, schema, value, false);
  }

  private static void assertSchemaFromRoot(
      JsonNode rootSchema, JsonNode schema, JsonNode value, boolean accepted) {
    ObjectNode probe = JSON.createObjectNode();
    probe.put("type", "object");
    probe.put("additionalProperties", false);
    if (rootSchema.path("$schema").isTextual()) {
      probe.set("$schema", rootSchema.path("$schema").deepCopy());
    }
    if (rootSchema.path("$defs").isObject()) {
      probe.set("$defs", rootSchema.path("$defs").deepCopy());
    }
    ObjectNode properties = probe.putObject("properties");
    properties.set("value", schema.deepCopy());
    probe.putArray("required").add("value");
    ObjectNode instance = JSON.createObjectNode();
    instance.set("value", value.deepCopy());
    var violations =
        SchemaRegistry.withDefaultDialect(SpecificationVersion.DRAFT_2020_12)
            .getSchema(probe)
            .validate(instance);
    if (accepted) assertThat(violations).isEmpty();
    else assertThat(violations).isNotEmpty();
  }

  private static void removeV3QuoteFields(JsonNode value) {
    if (value instanceof ObjectNode object) {
      object.remove("quote");
      List<JsonNode> children = new ArrayList<>();
      object.elements().forEachRemaining(children::add);
      children.forEach(OntologyRefinementMaterialV2Test::removeV3QuoteFields);
    } else if (value instanceof ArrayNode array) {
      array.forEach(OntologyRefinementMaterialV2Test::removeV3QuoteFields);
    }
  }

  private static void assertSchemaAccepts(JsonNode schema, String value) {
    assertThat(
            SchemaRegistry.withDefaultDialect(SpecificationVersion.DRAFT_2020_12)
                .getSchema(schema)
                .validate(JSON.getNodeFactory().textNode(value)))
        .isEmpty();
  }

  private static void assertSchemaRejects(JsonNode schema, String value) {
    assertThat(
            SchemaRegistry.withDefaultDialect(SpecificationVersion.DRAFT_2020_12)
                .getSchema(schema)
                .validate(JSON.getNodeFactory().textNode(value)))
        .isNotEmpty();
  }

  private static PreparedRead prepareActualV2(MaterialFixture fixture) throws Exception {
    try {
      return (PreparedRead)
          publicFactory()
              .invoke(null, fixture.actualInput(), fixture.sourceMap(), new Task(fixture.task()));
    } catch (InvocationTargetException failure) {
      Throwable cause = failure.getCause();
      if (cause instanceof Exception exception) throw exception;
      if (cause instanceof Error error) throw error;
      throw new AssertionError(cause);
    } catch (NoSuchMethodException missing) {
      throw new AssertionError(
          "missing v2 material API: OntologyRefinementMaterial.prepareActualV2(actualInput, sourceMap, Task)",
          missing);
    }
  }

  private static PreparedRead prepareScopedFastV2(MaterialFixture fixture) throws Exception {
    try {
      Method factory =
          OntologyRefinementMaterial.class.getMethod(
              "prepareScopedFastV2", ObjectNode.class, ObjectNode.class, Task.class);
      assertThat(Modifier.isPublic(factory.getModifiers())).isTrue();
      assertThat(Modifier.isStatic(factory.getModifiers())).isTrue();
      assertThat(factory.getReturnType()).isEqualTo(PreparedRead.class);
      return (PreparedRead)
          factory.invoke(
              null, fixture.actualInput(), fixture.sourceMap(), new Task(fixture.task()));
    } catch (InvocationTargetException failure) {
      Throwable cause = failure.getCause();
      if (cause instanceof Exception exception) throw exception;
      if (cause instanceof Error error) throw error;
      throw new AssertionError(cause);
    } catch (NoSuchMethodException missing) {
      throw new AssertionError(
          "missing v2 material API: OntologyRefinementMaterial.prepareScopedFastV2(actualInput, sourceMap, Task)",
          missing);
    }
  }

  private static void assertNullableReferencePair(JsonNode value) {
    JsonNode branches = value.has("anyOf") ? value.path("anyOf") : value.path("oneOf");
    assertThat(branches.isArray()).isTrue();
    JsonNode objectBranch = null;
    boolean permitsNull = false;
    for (JsonNode branch : branches) {
      if ("object".equals(branch.path("type").asText())) objectBranch = branch;
      if ("null".equals(branch.path("type").asText())) permitsNull = true;
    }
    assertThat(permitsNull).isTrue();
    assertThat(objectBranch).isNotNull();
    assertThat(objectBranch.path("additionalProperties").asBoolean()).isFalse();
    assertThat(fieldNames(objectBranch.path("properties")))
        .containsExactlyInAnyOrder("fromRef", "toRef");
    assertThat(strings(objectBranch.path("required")))
        .containsExactlyInAnyOrder("fromRef", "toRef");
  }

  private static ObjectNode validV2Response() {
    ObjectNode response = JSON.createObjectNode();
    response.put("schemaVersion", "ontology-refinement-response-v2");
    response.put("taskKey", TASK_KEY);
    ObjectNode byTarget = response.putObject("byTarget");
    ObjectNode slot = byTarget.putObject(SLOT_KEY);
    slot.put("status", "PROPOSED");
    ObjectNode records = slot.putObject("records");
    ArrayNode objects = records.putArray("objects");
    objects.add(objectRecord("proposed-ticket-document", "DOCUMENT", null));
    objects.add(objectRecord("proposed-ticket-line", "DETAIL_LINE", "proposed-ticket-document"));

    ArrayNode links = records.putArray("links");
    links.add(linkRecord("ticket-line-owner", "proposed-ticket-document", "proposed-ticket-line"));
    // The second edge has one bad local endpoint. Overlay must isolate this relation only and
    // keep the first valid relation and its document/detail-line siblings.
    links.add(
        linkRecord("ticket-line-invalid-edge", "missing-service-object", "proposed-ticket-line"));

    response.putArray("readRequests");
    response.putArray("issues");
    return response;
  }

  private static ObjectNode validResponseWithTypedReferenceFailure(TypedReferenceCase failure) {
    ObjectNode response = validV2Response();
    ObjectNode edge = (ObjectNode) response.at("/byTarget/slot-ticket-view/records/links/1");
    edge.put("from", "proposed-ticket-document");
    edge.put("to", "proposed-ticket-line");
    edge.set("referenceDirection", pair("proposed-ticket-document", "proposed-ticket-line"));
    edge.set("businessDirection", pair("proposed-ticket-line", "proposed-ticket-document"));
    ArrayNode connections = (ArrayNode) edge.path("connections");
    connections.set(0, connection("proposed-ticket-document", "serviceTicketId"));
    connections.set(1, connection("proposed-ticket-document", "policyId"));

    switch (failure.location()) {
      case "connection-holder" ->
          ((ObjectNode) connections.get(0)).put("holderRef", failure.value());
      case "connection-target" ->
          ((ObjectNode) connections.get(0)).put("targetRef", failure.value());
      case "reference-from" ->
          ((ObjectNode) edge.path("referenceDirection")).put("fromRef", failure.value());
      case "reference-to" ->
          ((ObjectNode) edge.path("referenceDirection")).put("toRef", failure.value());
      case "business-from" ->
          ((ObjectNode) edge.path("businessDirection")).put("fromRef", failure.value());
      case "business-to" ->
          ((ObjectNode) edge.path("businessDirection")).put("toRef", failure.value());
      default ->
          throw new IllegalArgumentException(
              "unsupported typed-reference fixture: " + failure.location());
    }
    return response;
  }

  private static ObjectNode objectRecord(String key, String kind, String documentRef) {
    ObjectNode identity = JSON.createObjectNode();
    identity.put("name", kind.equals("DOCUMENT") ? "Service ticket" : "Service ticket line");
    identity.put("meaning", "A proposed service ticket record.");
    identity.putArray("support");

    ObjectNode value = JSON.createObjectNode();
    value.put("key", key);
    value.put("name", kind.equals("DOCUMENT") ? "Service ticket" : "Service ticket line");
    value.put("meaning", "A proposed service ticket record.");
    value.set("identity", identity);
    value.putArray("properties");
    value.putArray("relationships");
    value.putArray("owners");
    value.putArray("conditions");
    value.putArray("actions");
    value.putArray("results");
    value.putArray("support").add(citation());
    value.put("kind", kind);
    if (documentRef == null) value.putNull("documentRef");
    else value.put("documentRef", documentRef);
    return value;
  }

  private static ObjectNode linkRecord(String key, String from, String to) {
    ObjectNode value = JSON.createObjectNode();
    value.put("key", key);
    value.put("name", "Service ticket line ownership");
    value.put("meaning", "A service ticket owns its detail line.");
    value.put("from", from);
    value.put("to", to);
    value.putArray("fields");
    ArrayNode conditions = value.putArray("conditions");
    ObjectNode condition = conditions.addObject();
    condition.put("when", "The service ticket is active.");
    condition.put("meaning", "Save is allowed while the ticket is active.");
    condition.putArray("support").add(citation());
    condition.put("kind", "STATE");
    condition.put("operationScope", "SAVE_PERMISSION");
    value.putArray("actions");
    value.putArray("results");
    value.putArray("owners");
    value.putArray("support").add(citation());
    value.set("referenceDirection", pair(from, to));
    value.set("businessDirection", pair(to, from));
    ArrayNode connections = value.putArray("connections");
    connections.add(connection(from, "serviceTicketId"));
    connections.add(connection(from, "policyId"));
    return value;
  }

  private static ObjectNode connection(String target, String holderField) {
    ObjectNode value = JSON.createObjectNode();
    value.put("holderRef", "proposed-ticket-line");
    value.put("holderField", holderField);
    value.put("targetRef", target);
    value.put("targetIdentityField", "id");
    value.putArray("support").add(citation());
    return value;
  }

  private static ObjectNode citation() {
    ObjectNode citation = JSON.createObjectNode();
    citation.put("sourceKey", HANDLER_KEY);
    citation.put("quote", "parentFor(String ticketId)");
    return citation;
  }

  private static ObjectNode pair(String fromRef, String toRef) {
    return JSON.createObjectNode().put("fromRef", fromRef).put("toRef", toRef);
  }

  private static String duplicateSlotResponse(ObjectNode response) throws IOException {
    String slot = JSON.writeValueAsString(response.path("byTarget").path(SLOT_KEY));
    return "{\"schemaVersion\":\"ontology-refinement-response-v2\","
        + "\"taskKey\":\""
        + TASK_KEY
        + "\",\"byTarget\":{"
        + JSON.writeValueAsString(SLOT_KEY)
        + ":"
        + slot
        + ","
        + JSON.writeValueAsString(SLOT_KEY)
        + ":"
        + slot
        + "},\"readRequests\":[],\"issues\":[]}";
  }

  private static OntologyRefinementInput refinementInput() throws IOException {
    ObjectNode base = fixtureResource("canonical-base.json");
    ObjectNode sourceMap = JSON.createObjectNode();
    sourceMap.set("sourceBasis", base.path("sourceBasis").deepCopy());
    sourceMap.put("inputOrigin", "CANONICAL_PUBLICATION");
    sourceMap.put("checkpointRef", "ontology-checkpoint/service-ticket-v2-contract");
    sourceMap.putArray("recordKeys").add(TASK_REF);
    return OntologyRefinementInput.readCanonicalWire(
        base,
        List.of(),
        sourceMap,
        new OntologyRefinementInput.Scope("service-ticket-v2-scope", List.of(TASK_REF)),
        new OntologyRefinementInput.Budget("service-ticket-v2-plan", 1, 1, 0));
  }

  private PrivateModelJobResultStore store(String name) throws IOException {
    Path journal = Files.createDirectories(temporaryDirectory.resolve("journal-" + name));
    return new PrivateModelJobResultStore(
        journal, new AnalysisRunId("analysis-run:" + digest(name)), "ontology-refinement");
  }

  private static OntologyBusinessRefiner refiner(
      ScriptedProvider provider, PrivateModelJobResultStore store) {
    return new OntologyBusinessRefiner(
        provider,
        new BoundedModelJobExecutor(6, Map.of("ontology-refinement", 6, "fixture", 6)),
        store);
  }

  private V2OverlayRun runV2Overlay(ObjectNode response, String storeName) throws Exception {
    PreparedRead prepared = prepareActualV2(fixture());
    ScriptedProvider provider = new ScriptedProvider(JSON.writeValueAsBytes(response));
    PrivateModelJobResultStore store = store(storeName);
    OntologyRefinementInput input = refinementInput();
    List<OntologyRefinementInput.ReadingResult> readings =
        refiner(provider, store).execute(input, List.of(prepared));
    OntologyRefinementInput.EffectiveCatalog baseline =
        OntologyRefinementOverlay.apply(input, List.of());
    OntologyRefinementInput.EffectiveCatalog effective =
        OntologyRefinementOverlay.apply(input, baseline, readings);
    return new V2OverlayRun(store, readings, effective);
  }

  private static MaterialFixture fixture() {
    ObjectNode actualInput = JSON.createObjectNode();
    ObjectNode body = actualInput.putArray("bodyStore").addObject();
    body.put("bodyRef", "B-service-ticket");
    body.put("originalBodyRef", "B-service-ticket-original");
    body.put("language", "JAVA");
    body.put("text", SOURCE_TEXT);
    addSourceUnit(actualInput, "S-ticket-handler", "SERVICE_HANDLER", "U-service-ticket");
    addSourceUnit(actualInput, "S-ticket-policy", "SAVE_POLICY", "U-service-ticket-save");

    ObjectNode slot = actualInput.putObject("targetSlots").putObject(SLOT_KEY);
    ObjectNode target = slot.putObject("targetRef");
    target.put("taskRef", TASK_REF);
    target.put("category", "properties");
    target.put("recordPointer", "/objects/0/properties/0");
    target.put("responseFingerprint", "b".repeat(64));
    target.put("projectionPointer", "/records/0");
    ObjectNode facet = slot.putObject("facet");
    facet.put("kind", "properties");
    facet.put("recordRef", "ticket-status");
    facet.put("status", "VERIFIED");
    facet.put("originalAssessment", "VERIFIED");
    facet.put("confirmedError", false);
    facet.putArray("ownerRefs").add("ticket-document");
    facet.putArray("effectiveOwnerRefs").add("ticket-document");
    slot.putArray("requestedKinds").add("objects").add("links");
    ObjectNode roles = slot.putObject("sourceRoles");
    roles.putArray("readableSourceKeys").add(HANDLER_KEY).add(POLICY_KEY);
    roles.putArray("supportSourceKeys").add(HANDLER_KEY);
    roles.putObject("byRole").putArray("SERVICE_HANDLER").add(HANDLER_KEY);
    roles.with("byRole").putArray("SAVE_POLICY").add(POLICY_KEY);

    ObjectNode sourceMap = JSON.createObjectNode();
    sourceMap.put("schemaVersion", "business-view-experiment-v1");
    sourceMap.put("sourceKey", SOURCE_KEY);
    sourceMap.put("taskKey", TASK_KEY);
    ObjectNode scope = sourceMap.putObject("scope");
    scope.put("key", TASK_KEY);
    scope.put("name", "Service ticket handling");
    scope.put("purpose", "Describe one service ticket and its detail line.");
    scope.put("reason", "A compact synthetic service workflow.");
    scope.putNull("anchorDefinitionRef");
    scope.putArray("definitionRefs");
    scope.putArray("useRefs").add("U-service-ticket").add("U-service-ticket-save");
    scope.putArray("questions").add("How does a service ticket connect to its detail line?");
    sourceMap.put("catalogPath", "verified-parent-catalog.json");
    sourceMap.put("catalogSha256", "c".repeat(64));
    sourceMap.putArray("candidates");
    sourceMap.putArray("contextDefinitions");
    sourceMap.putArray("definitionMetadata");
    sourceMap.putArray("facts");
    sourceMap.putArray("members");
    sourceMap.putArray("sourceFacets");
    sourceMap.putArray("originReceipts");
    sourceMap
        .putObject("sources")
        .putObject("ticket-handler")
        .put("textSha256", sha256(SOURCE_TEXT));
    sourceMap
        .with("sources")
        .putObject("ticket-policy-reader")
        .put("textSha256", sha256(SOURCE_TEXT));
    sourceMap
        .putObject("useTaskMapping")
        .putArray(TASK_REF)
        .add("U-service-ticket")
        .add("U-service-ticket-save");
    ObjectNode original = sourceMap.putArray("originalBodies").addObject();
    original.put("bodyRef", "B-service-ticket-original");
    original.put("language", "JAVA");
    original.put("text", SOURCE_TEXT);
    int textLength = SOURCE_TEXT.length();
    String textSha = sha256(SOURCE_TEXT);
    for (String sourceRef : List.of("S-ticket-handler", "S-ticket-policy")) {
      ObjectNode reading = sourceMap.withArray("readingBlocks").addObject();
      reading.put("sourceRef", sourceRef);
      reading.put("blockRef", "part-1");
      reading.put("bodyRef", "B-service-ticket");
      reading.put("originalBodyRef", "B-service-ticket-original");
      reading
          .putObject("sourceRange")
          .put("bodyRef", "B-service-ticket-original")
          .put("projectedStartOffsetUtf16", 0)
          .put("sourceStartOffsetUtf16", 0)
          .put("lengthUtf16", textLength)
          .put("path", "src/main/java/fixture/tickets/ServiceTicket.java")
          .put("sha256", textSha);
      ObjectNode locator = sourceMap.withArray("sourceLocators").addObject();
      locator.put("unitRef", sourceRef);
      locator.put("originalIdentity", "fixture:service-ticket-handler");
      locator.put("path", "src/main/java/fixture/tickets/ServiceTicket.java");
      locator.put("sha256", textSha);
      locator.putObject("range").put("startOffsetUtf16", 0).put("lengthUtf16", textLength);
    }
    ObjectNode bodyOrigin = sourceMap.putArray("bodyOrigins").addObject();
    bodyOrigin.put("bodyRef", "B-service-ticket-original");
    bodyOrigin.put("originalIdentity", "fixture:service-ticket-handler");
    bodyOrigin.put("path", "src/main/java/fixture/tickets/ServiceTicket.java");
    bodyOrigin.put("sha256", textSha);
    bodyOrigin.putObject("range").put("startOffsetUtf16", 0).put("lengthUtf16", textLength);
    sourceMap.putArray("projectionSegments");

    ObjectNode task = JSON.createObjectNode();
    task.put("taskKey", TASK_KEY);
    task.put("kind", "BUILD");
    task.put("question", "Describe a service ticket and how its detail line connects.");
    task.putArray("scopeTaskRefs").add(TASK_REF);
    ArrayNode candidates = task.putArray("candidateMenu");
    addCandidate(candidates, "ticket-doc", "ticket-document", "DOCUMENT");
    addCandidate(candidates, "ticket-row", "ticket-line", "DETAIL_LINE");
    task.putArray("sourceMenu")
        .addObject()
        .put("shortKey", HANDLER_KEY)
        .put("sourceTaskRef", TASK_REF)
        .put("sourceKey", SOURCE_KEY)
        .put("sourceRef", "S-ticket-handler")
        .put("blockRef", "part-1");
    task.withArray("sourceMenu")
        .addObject()
        .put("shortKey", POLICY_KEY)
        .put("sourceTaskRef", TASK_REF)
        .put("sourceKey", SOURCE_KEY)
        .put("sourceRef", "S-ticket-policy")
        .put("blockRef", "part-1");
    task.putArray("recordKinds").add("objects").add("links").add("actions");
    ObjectNode modelConfig = task.putObject("modelConfiguration");
    modelConfig.put("model", "scripted-fixture");
    modelConfig.put("reasoningEffort", "minimal");
    modelConfig.put("serviceTier", "default");
    modelConfig.put("fastMode", false);
    return new MaterialFixture(actualInput, sourceMap, task);
  }

  private static MaterialFixture unitEvidenceFixture() {
    MaterialFixture base = fixture();
    ObjectNode actualInput = base.actualInput().deepCopy();
    ObjectNode sourceMap = base.sourceMap().deepCopy();
    String prefix = "prefix\r\n";
    String codeUnit =
        "😀\r\n"
            + "class ServiceTicketHandler {\r\n"
            + "  String parentFor(String ticketId) { return ticketId; }\r\n"
            + "}\r\n";
    String suffix = "suffix\r\n";
    String originalText = prefix + codeUnit + suffix;
    int projectedStart = originalText.indexOf("😀");
    int sourceBase = UNIT_SOURCE_BASE_UTF16;
    String projectedText = originalText.substring(projectedStart, originalText.length() - suffix.length());
    String expectedPath = "src/main/java/fixture/tickets/ServiceTicket.java";
    String sourceSha256 = sha256(originalText);

    ((ObjectNode) actualInput.withArray("bodyStore").get(0)).put("text", projectedText);
    ((ObjectNode) sourceMap.withArray("originalBodies").get(0)).put("text", originalText);
    ObjectNode origin = (ObjectNode) sourceMap.withArray("bodyOrigins").get(0);
    origin.put("path", expectedPath).put("sha256", sourceSha256);
    origin
        .with("range")
        .put("startOffsetUtf16", sourceBase)
        .put("lengthUtf16", originalText.length());

    for (JsonNode row : sourceMap.withArray("readingBlocks")) {
      ObjectNode readingBlock = (ObjectNode) row;
      readingBlock
          .with("sourceRange")
          .put("projectedStartOffsetUtf16", projectedStart)
          .put("sourceStartOffsetUtf16", sourceBase + projectedStart)
          .put("lengthUtf16", projectedText.length())
          .put("path", expectedPath)
          .put("sha256", sourceSha256);
    }
    for (JsonNode row : sourceMap.withArray("sourceLocators")) {
      ObjectNode locator = (ObjectNode) row;
      locator.put("path", expectedPath).put("sha256", sourceSha256);
      locator
          .with("range")
          .put("startOffsetUtf16", sourceBase)
          .put("lengthUtf16", originalText.length());
    }
    sourceMap.with("sources").with(HANDLER_KEY).put("textSha256", sourceSha256);
    sourceMap.with("sources").with(POLICY_KEY).put("textSha256", sourceSha256);
    return new MaterialFixture(actualInput, sourceMap, base.task().deepCopy());
  }

  private static MaterialFixture linksOnlyFixtureWithNonObjectCandidate() {
    MaterialFixture base = fixture();
    ObjectNode actualInput = base.actualInput().deepCopy();
    actualInput
        .with("targetSlots")
        .with(SLOT_KEY)
        .putArray("requestedKinds")
        .add("links");
    ObjectNode task = base.task().deepCopy();
    ObjectNode nonObjectCandidate = task.withArray("candidateMenu").addObject();
    nonObjectCandidate.put("shortKey", "ticket-link");
    nonObjectCandidate.put("taskRef", TASK_REF);
    nonObjectCandidate.put("category", "links");
    nonObjectCandidate.put("key", "ticket-line-owner");
    nonObjectCandidate
        .putObject("record")
        .put("key", "ticket-line-owner")
        .put("name", "Service ticket");
    nonObjectCandidate.putArray("sourceFacets");
    return new MaterialFixture(actualInput, base.sourceMap().deepCopy(), task);
  }

  private static MaterialFixture actionTargetsFixture(boolean permitsObjectDefinitions) {
    MaterialFixture base = fixture();
    ObjectNode actualInput = base.actualInput().deepCopy();
    ArrayNode requestedKinds =
        actualInput.with("targetSlots").with(SLOT_KEY).putArray("requestedKinds");
    if (permitsObjectDefinitions) requestedKinds.add("objects");
    requestedKinds.add("links").add("actions");

    ObjectNode task = base.task().deepCopy();
    ArrayNode candidates = task.withArray("candidateMenu");
    addCategorizedCandidate(
        candidates, "ticket-action", "ticket-save-action", "actions", "Save service ticket");
    addCategorizedCandidate(
        candidates, "ticket-count", "ticket-count-measure", "measures", "Service ticket");
    return new MaterialFixture(actualInput, base.sourceMap().deepCopy(), task);
  }

  private static MaterialFixture measuresOnlyFixture() {
    MaterialFixture base = fixture();
    ObjectNode actualInput = base.actualInput().deepCopy();
    actualInput
        .with("targetSlots")
        .with(SLOT_KEY)
        .putArray("requestedKinds")
        .add("measures");
    ObjectNode task = base.task().deepCopy();
    task.withArray("recordKinds").add("measures");
    addCategorizedCandidate(
        task.withArray("candidateMenu"),
        "ticket-count",
        "ticket-count-measure",
        "measures",
        "Service ticket");
    return new MaterialFixture(actualInput, base.sourceMap().deepCopy(), task);
  }

  private static void addCategorizedCandidate(
      ArrayNode candidates, String shortKey, String key, String category, String name) {
    ObjectNode candidate = candidates.addObject();
    candidate.put("shortKey", shortKey);
    candidate.put("taskRef", TASK_REF);
    candidate.put("category", category);
    candidate.put("key", key);
    candidate.putObject("record").put("key", key).put("name", name);
    candidate.putArray("sourceFacets");
  }

  private static MaterialFixture noSlotFixture() {
    MaterialFixture fixture = fixture();
    ObjectNode actualInput = fixture.actualInput().deepCopy();
    actualInput.remove("targetSlots");
    ObjectNode task = fixture.task().deepCopy();
    task.putArray("recordKinds").add("objects").add("links");
    return new MaterialFixture(actualInput, fixture.sourceMap().deepCopy(), task);
  }

  private static void addSourceUnit(
      ObjectNode actualInput, String sourceRef, String role, String useRef) {
    ObjectNode source = actualInput.withArray("sourceUnits").addObject();
    source.put("role", role);
    source.put("unitRef", sourceRef);
    source.putArray("selectionRefs");
    source.putArray("useRefs").add(useRef);
    source
        .putArray("blocks")
        .addObject()
        .put("blockRef", "part-1")
        .put("bodyRef", "B-service-ticket");
  }

  private static void addCandidate(ArrayNode candidates, String shortKey, String key, String kind) {
    ObjectNode candidate = candidates.addObject();
    candidate.put("shortKey", shortKey);
    candidate.put("taskRef", TASK_REF);
    candidate.put("category", "objects");
    candidate.put("key", key);
    ObjectNode record = candidate.putObject("record");
    record.put("key", key);
    record.put("kind", kind);
    record.put("name", kind.equals("DOCUMENT") ? "Service ticket" : "Service ticket line");
    record.put("meaning", "A synthetic service ticket record.");
    record.putArray("conditions");
    candidate.putArray("sourceFacets");
  }

  private static ObjectNode fixtureResource(String name) throws IOException {
    try (InputStream input =
        OntologyRefinementMaterialV2Test.class.getResourceAsStream("/refinement-v1/" + name)) {
      if (input == null) throw new IOException("missing fixture: " + name);
      return (ObjectNode) JSON.readTree(input);
    }
  }

  private static JsonNode candidateForSlot(JsonNode records, String slotKey, String kind) {
    for (JsonNode record : records) {
      if (slotKey.equals(record.path("targetSlot").asText())
          && kind.equals(record.path("kind").asText())) {
        return record;
      }
    }
    return null;
  }

  private static List<JsonNode> recordsForSlot(JsonNode records, String slotKey) {
    List<JsonNode> values = new ArrayList<>();
    for (JsonNode record : records) {
      if (slotKey.equals(record.path("targetSlot").asText())) values.add(record);
    }
    return values;
  }

  private static JsonNode recordByKey(JsonNode records, String key) {
    for (JsonNode record : records) {
      if (key.equals(record.path("key").asText())) return record;
    }
    return null;
  }

  private static Set<String> fieldNames(JsonNode object) {
    Set<String> names = new java.util.LinkedHashSet<>();
    Iterator<String> fields = object.fieldNames();
    fields.forEachRemaining(names::add);
    return names;
  }

  private static List<String> strings(JsonNode array) {
    List<String> values = new ArrayList<>();
    array.forEach(value -> values.add(value.asText()));
    return values;
  }

  private static void reverse(ArrayNode values) {
    for (int left = 0, right = values.size() - 1; left < right; left++, right--) {
      JsonNode saved = values.get(left).deepCopy();
      values.set(left, values.get(right).deepCopy());
      values.set(right, saved);
    }
  }

  private static String sha256(String text) {
    try {
      return HexFormat.of()
          .formatHex(
              MessageDigest.getInstance("SHA-256").digest(text.getBytes(StandardCharsets.UTF_8)));
    } catch (Exception unavailable) {
      throw new IllegalStateException(unavailable);
    }
  }

  private static String sha256(byte[] bytes) {
    try {
      return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
    } catch (Exception unavailable) {
      throw new IllegalStateException(unavailable);
    }
  }

  private static String digest(String text) {
    return sha256(text);
  }

  private record MaterialFixture(ObjectNode actualInput, ObjectNode sourceMap, ObjectNode task) {}

  private record ResponseCase(String name, byte[] bytes) {}

  private record TypedReferenceCase(String name, String location, String value) {}

  private record V2OverlayRun(
      PrivateModelJobResultStore store,
      List<OntologyRefinementInput.ReadingResult> readings,
      OntologyRefinementInput.EffectiveCatalog effective) {}

  private static final class ScriptedProvider implements StructuredModelProvider {
    private final byte[] response;
    private final AtomicInteger calls = new AtomicInteger();
    private StructuredModelRequest request;

    private ScriptedProvider(byte[] response) {
      this.response = response.clone();
    }

    @Override
    public StructuredModelResponse generate(StructuredModelRequest request) {
      throw new AssertionError("refiner must use the raw-capture Provider overload");
    }

    @Override
    public StructuredModelResponse generate(
        StructuredModelRequest request,
        java.util.function.Consumer<StructuredModelRawCapture> rawObserver) {
      this.request = request;
      calls.incrementAndGet();
      ImmutableBytes bytes = ImmutableBytes.copyOf(response);
      rawObserver.accept(StructuredModelRawCapture.fromActual(bytes));
      return new StructuredModelResponse(bytes, IDENTITY);
    }

    private StructuredModelRequest request() {
      return request;
    }

    private AtomicInteger calls() {
      return calls;
    }
  }
}
