package org.sourceanalysis.app.analysis.knowledge;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.networknt.schema.Schema;
import com.networknt.schema.SchemaRegistry;
import com.networknt.schema.SpecificationVersion;
import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.Base64;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.sourceanalysis.app.adapter.provider.StructuredModelRequest;

/** Direct behavior contracts for the public typed refinement presentation seams. */
class OntologyRefinementTypedPresentationTest {
  private static final ObjectMapper JSON = new ObjectMapper();
  private static final String PROJECTION =
      "org.sourceanalysis.app.analysis.knowledge.OntologyReadingProjection";
  private static final String OVERLAY =
      "org.sourceanalysis.app.analysis.knowledge.OntologyRefinementOverlay";
  private static final String RESOURCE_ROOT = "/refinement-v1/";

  @Test
  void typedProjectionKeepsExplicitDocumentGoodsWarehouseEdgesAndDetailContent() throws Exception {
    OntologyRefinementInput input = canonicalInput();
    OntologyRefinementInput.EffectiveCatalog catalog =
        typedCatalog(fixture("projection-baseline.json"), input);

    ObjectNode result =
        (ObjectNode)
            invoke(
                publicStaticMethod(
                    PROJECTION,
                    "project",
                    OntologyRefinementInput.EffectiveCatalog.class),
                null,
                catalog);

    ObjectNode document = record(result, "documents", "doc-order-001");
    assertThat(document.path("detailLines").findValuesAsText("key"))
        .containsExactly("line-order-east", "line-order-west");
    assertThat(document.path("detailLines").get(0).path("productRef").asText())
        .isEqualTo("product-apple");
    assertThat(document.path("detailLines").get(0).path("warehouseRef").asText())
        .isEqualTo("warehouse-east");
    assertThat(document.path("detailLines").get(0))
        .isEqualTo(catalog.toJson().at("/detailLines/0"));
    assertThat(record(result, "objects", "product-apple").path("attributes"))
        .isEqualTo(catalog.toJson().at("/objects/2/attributes"));

    assertEdge(result, "doc-order-001", "product-apple", "line-order-east", "line-order-east");
    assertEdge(
        result, "doc-order-001", "warehouse-east", "line-order-east", "line-order-east");
    assertThat(record(result, "relations", "rel-order-east-product").path("connectionFields"))
        .isEqualTo(catalog.toJson().at("/relations/0/connectionFields"));
    assertThat(edgeBetween(result, "doc-order-001", "product-apple-copy")).isNull();
    assertThat(result.path("graph").path("edges").findValuesAsText("lineRef"))
        .contains("line-order-east");
  }

  @Test
  void typedOverlayWithEmptyResultsPreservesBaselineFacetsRelationsBasisAndScope() throws Exception {
    OntologyRefinementInput input = canonicalInput();
    ObjectNode baselineWire = fixture("refined-effective-catalog.json");
    OntologyRefinementInput.EffectiveCatalog baseline = typedCatalog(baselineWire, input);

    Method typedApply =
        publicStaticMethod(
            OVERLAY,
            "apply",
            OntologyRefinementInput.class,
            OntologyRefinementInput.EffectiveCatalog.class,
            List.class);
    assertThat(
            publicStaticMethod(
                OVERLAY, "apply", OntologyRefinementInput.class, List.class).getReturnType())
        .isEqualTo(OntologyRefinementInput.EffectiveCatalog.class);

    OntologyRefinementInput.EffectiveCatalog result =
        (OntologyRefinementInput.EffectiveCatalog)
            invoke(typedApply, null, input, baseline, List.of());
    ObjectNode resultWire = result.toJson();

    assertThat(resultWire.path("sourceBasis")).isEqualTo(input.sourceBasis());
    assertThat(resultWire.path("scope"))
        .isEqualTo(input.toJson().path("scope"));
    assertThat(resultWire.path("objects")).isEqualTo(baseline.toJson().path("objects"));
    assertThat(resultWire.path("relations")).isEqualTo(baseline.toJson().path("relations"));
    assertThat(resultWire.at("/objects/0/sourceFacets")).isEqualTo(
        baseline.toJson().at("/objects/0/sourceFacets"));
    assertThat(resultWire.at("/objects/1/sourceFacets")).isEqualTo(
        baseline.toJson().at("/objects/1/sourceFacets"));
  }

  @Test
  void schemaInvalidReadingIsolatesBadRecordAndRetainsIndependentValidSibling() throws Exception {
    OntologyRefinementInput input = canonicalInput();
    OntologyRefinementInput.PreparedRead prepared = preparedBuildRead("ontology-use-local-canonical-l");
    ObjectNode response = responseSkeleton(prepared);
    ArrayNode objects = response.withArray("objects");
    ObjectNode valid = objectFromSchema(prepared.schema().at("/properties/objects/items"));
    valid.put("key", "typed.probe.order");
    objects.add(valid);
    ObjectNode bad = valid.deepCopy();
    bad.put("key", "owner.supplier");
    bad.put("clearlyBadRecord", true);
    objects.add(bad);

    Schema schema = schema(prepared.schema());
    assertThat(schema.validate(response)).isNotEmpty();
    OntologyRefinementInput.ReadingResult reading =
        readingResult(prepared.request(), response, false, "ONTOLOGY_REFINEMENT_RESPONSE_SCHEMA_INVALID");
    assertThat(reading.toJson().path("metadata").path("structureValid").asBoolean()).isFalse();
    assertThat(reading.toJson().path("diagnostics").findValuesAsText("code"))
        .containsExactly("ONTOLOGY_REFINEMENT_RESPONSE_SCHEMA_INVALID");

    OntologyRefinementInput.EffectiveCatalog result =
        (OntologyRefinementInput.EffectiveCatalog)
            invoke(
                publicStaticMethod(
                    OVERLAY,
                    "apply",
                    OntologyRefinementInput.class,
                    OntologyRefinementInput.EffectiveCatalog.class,
                    List.class),
                null,
                input,
                emptyCatalog(input),
                List.of(reading));
    ObjectNode resultWire = result.toJson();

    assertThat(resultWire.path("objects").findValuesAsText("key")).contains("typed.probe.order");
    assertThat(resultWire.path("objects").findValuesAsText("key"))
        .doesNotContain("owner.supplier");
    assertThat(resultWire.path("isolated").toString()).contains("owner.supplier");
    assertThat(resultWire.path("issues").toString())
        .contains("ONTOLOGY_REFINEMENT_RESPONSE_SCHEMA_INVALID");
  }

  @Test
  void materialSchemaAllowsTwoNewLocalObjectsAndPostResponseDropsOnlyUndefinedLink() throws Exception {
    OntologyRefinementInput.PreparedRead prepared = preparedBuildRead("ontology-use-local-canonical-l");
    ObjectNode validResponse = localResponse(prepared, false);
    Schema schema = schema(prepared.schema());
    assertThat(schema.validate(validResponse))
        .as("new local object keys and their typed link must be schema-valid")
        .isEmpty();

    ObjectNode response = localResponse(prepared, true);
    assertThat(schema.validate(response))
        .as("undefined endpoint is a post-response resolution issue, not a schema issue")
        .isEmpty();
    OntologyRefinementInput.ReadingResult reading =
        readingResult(prepared.request(), response, true);

    OntologyRefinementInput.EffectiveCatalog result =
        (OntologyRefinementInput.EffectiveCatalog)
            invoke(
                publicStaticMethod(
                    OVERLAY,
                    "apply",
                    OntologyRefinementInput.class,
                    OntologyRefinementInput.EffectiveCatalog.class,
                    List.class),
                null,
                canonicalInput(),
                emptyCatalog(canonicalInput()),
                List.of(reading));
    ObjectNode resultWire = result.toJson();

    assertThat(resultWire.path("objects").findValuesAsText("key"))
        .containsExactly("typed.probe.order", "local-a", "local-b");
    assertThat(resultWire.path("relations").findValuesAsText("key"))
        .contains("local-link");
    assertThat(resultWire.path("relations").findValuesAsText("key"))
        .doesNotContain("undefined-link");
    assertThat(resultWire.path("isolated").toString()).contains("undefined-link");
  }

  private static OntologyRefinementInput canonicalInput() throws IOException {
    ObjectNode first = fixture("canonical-base.json");
    ObjectNode sourceMap = JsonNodeFactory.instance.objectNode();
    sourceMap.set("sourceBasis", first.path("sourceBasis").deepCopy());
    sourceMap.put("inputOrigin", "CANONICAL_PUBLICATION");
    sourceMap.put("checkpointRef", "ontology-checkpoint/formal-20261020");
    sourceMap.putArray("recordKeys")
        .add("ontology-use-local-canonical-l")
        .add("ontology-use-reference-joint-multi-subject");
    OntologyRefinementInput.Scope scope =
        new OntologyRefinementInput.Scope(
            "scope-typed-presentation",
            List.of(
                "ontology-use-local-canonical-l",
                "ontology-use-reference-joint-multi-subject"));
    OntologyRefinementInput.Budget budget =
        new OntologyRefinementInput.Budget("typed-presentation", 2, 2, 0);
    return OntologyRefinementInput.readCanonicalWire(
        first, List.of(fixture("joint-multi-subject.json")), sourceMap, scope, budget);
  }

  private static OntologyRefinementInput.EffectiveCatalog typedCatalog(
      ObjectNode source, OntologyRefinementInput input) {
    ObjectNode value = source.deepCopy();
    value.set("sourceBasis", input.sourceBasis());
    value.set("scope", input.toJson().path("scope").deepCopy());
    for (String field :
        List.of("objects", "detailLines", "relations", "issues", "isolated", "quarantined", "rawArtifacts")) {
      if (!value.has(field)) {
        value.putArray(field);
      }
    }
    return new OntologyRefinementInput.EffectiveCatalog(value);
  }

  private static OntologyRefinementInput.EffectiveCatalog emptyCatalog(
      OntologyRefinementInput input) {
    ObjectNode value =
        JSON.createObjectNode()
            .put("schemaVersion", OntologyRefinementInput.EffectiveCatalog.VERSION);
    value.set("sourceBasis", input.sourceBasis());
    value.set("scope", input.toJson().path("scope").deepCopy());
    for (String field :
        List.of("objects", "detailLines", "relations", "issues", "isolated", "quarantined", "rawArtifacts")) {
      value.putArray(field);
    }
    return new OntologyRefinementInput.EffectiveCatalog(value);
  }

  private static OntologyRefinementInput.PreparedRead preparedBuildRead(String taskKey)
      throws IOException {
    ObjectNode material = fixture("material-local.json");
    ObjectNode task = fixture("material-wire.json").path("buildTask").deepCopy();
    task.put("taskKey", taskKey);
    return OntologyRefinementMaterial.prepareActual(
        (ObjectNode) material.path("input").deepCopy(),
        (ObjectNode) material.path("sourceMap").deepCopy(),
        new OntologyRefinementInput.Task(task));
  }

  private static ObjectNode responseSkeleton(OntologyRefinementInput.PreparedRead prepared)
      throws IOException {
    ObjectNode schema = prepared.schema();
    ObjectNode response = objectFromSchema(schema);
    response.put("taskKey", prepared.request().taskId());
    return response;
  }

  private static ObjectNode localResponse(
      OntologyRefinementInput.PreparedRead prepared, boolean includeUndefinedLink)
      throws IOException {
    ObjectNode response = responseSkeleton(prepared);
    ArrayNode objects = response.withArray("objects");
    ObjectNode existingCandidate = objectFromSchema(prepared.schema().at("/properties/objects/items"));
    existingCandidate.put("key", "typed.probe.order");
    objects.add(existingCandidate);
    objects.add(localObject(prepared.schema(), "local-a"));
    objects.add(localObject(prepared.schema(), "local-b"));
    ArrayNode links = response.withArray("links");
    links.add(localLink(prepared.schema(), "local-link", "local-a", "local-b"));
    if (includeUndefinedLink) {
      links.add(localLink(prepared.schema(), "undefined-link", "local-a", "local-missing"));
    }
    return response;
  }

  private static ObjectNode localObject(ObjectNode responseSchema, String key) {
    ObjectNode value = objectFromSchema(responseSchema.at("/properties/objects/items"));
    value.put("key", key);
    return value;
  }

  private static ObjectNode localLink(
      ObjectNode responseSchema, String key, String from, String to) {
    ObjectNode value = objectFromSchema(responseSchema.at("/properties/links/items"));
    value.put("key", key);
    value.put("from", from);
    value.put("to", to);
    return value;
  }

  private static ObjectNode objectFromSchema(JsonNode schema) {
    if (!"object".equals(schema.path("type").asText())) {
      throw new AssertionError("expected object schema: " + schema);
    }
    ObjectNode result = JSON.createObjectNode();
    JsonNode properties = schema.path("properties");
    for (JsonNode required : schema.path("required")) {
      String field = required.asText();
      result.set(field, valueFromSchema(properties.path(field)));
    }
    return result;
  }

  private static JsonNode valueFromSchema(JsonNode schema) {
    if (schema.has("const")) {
      return schema.path("const").deepCopy();
    }
    if (schema.path("enum").isArray() && !schema.path("enum").isEmpty()) {
      return schema.path("enum").get(0).deepCopy();
    }
    return switch (schema.path("type").asText()) {
      case "object" -> objectFromSchema(schema);
      case "array" -> JSON.createArrayNode();
      case "boolean" -> JsonNodeFactory.instance.booleanNode(true);
      case "integer", "number" -> JsonNodeFactory.instance.numberNode(0);
      case "string" -> JsonNodeFactory.instance.textNode("fixture");
      default -> throw new AssertionError("unsupported fixture schema type: " + schema);
    };
  }

  private static OntologyRefinementInput.ReadingResult readingResult(
      StructuredModelRequest request, ObjectNode response, boolean structureValid, String... codes) {
    ObjectNode value = JSON.createObjectNode();
    value.put("schemaVersion", OntologyRefinementInput.ReadingResult.VERSION);
    value.put("taskKey", request.taskId());
    value.put("kind", request.taskKind());
    value.set("request", requestReceipt(request));
    value.putNull("rawResponse");
    value.set("response", response.deepCopy());
    ArrayNode diagnostics = value.putArray("diagnostics");
    for (String code : codes) {
      diagnostics.addObject().put("code", code);
    }
    value.putObject("metadata").put("structureValid", structureValid);
    return new OntologyRefinementInput.ReadingResult(value);
  }

  private static ObjectNode requestReceipt(StructuredModelRequest request) {
    return JSON.createObjectNode()
        .put("schemaVersion", "ontology-refinement-request-v1")
        .put("taskId", request.taskId())
        .put("taskKind", request.taskKind())
        .put("systemInstructions", request.systemInstructions())
        .put(
            "inputBase64",
            Base64.getEncoder().encodeToString(request.untrustedInputJson().copyToByteArray()))
        .put(
            "schemaBase64",
            Base64.getEncoder().encodeToString(request.outputJsonSchema().copyToByteArray()))
        .put("maxOutputBytes", request.maxOutputBytes())
        .put("presentedUtf8Bytes", request.presentedUtf8Bytes());
  }

  private static Schema schema(ObjectNode schema) {
    return SchemaRegistry.withDefaultDialect(SpecificationVersion.DRAFT_2020_12)
        .getSchema(schema);
  }

  private static ObjectNode fixture(String name) throws IOException {
    try (InputStream stream =
        OntologyRefinementTypedPresentationTest.class.getResourceAsStream(RESOURCE_ROOT + name)) {
      if (stream == null) {
        throw new IOException("missing fixture: " + name);
      }
      return (ObjectNode) JSON.readTree(stream);
    }
  }

  private static ObjectNode record(ObjectNode input, String collection, String key) {
    for (JsonNode value : input.path(collection)) {
      if (key.equals(value.path("key").asText())) {
        return (ObjectNode) value;
      }
    }
    throw new AssertionError("missing presentation record " + collection + ":" + key);
  }

  private static ObjectNode edge(ObjectNode input, String from, String to) {
    for (JsonNode value : input.path("graph").path("edges")) {
      if (from.equals(value.path("from").asText()) && to.equals(value.path("to").asText())) {
        return (ObjectNode) value;
      }
    }
    throw new AssertionError("missing presentation edge " + from + " -> " + to);
  }

  private static void assertEdge(
      ObjectNode input,
      String from,
      String to,
      String lineRef,
      String originalFrom) {
    ObjectNode value = edge(input, from, to);
    assertThat(value.path("lineRef").asText()).isEqualTo(lineRef);
    assertThat(value.path("originalFrom").asText()).isEqualTo(originalFrom);
    assertThat(value.path("originalTo").asText()).isEqualTo(to);
  }

  private static ObjectNode edgeBetween(ObjectNode input, String from, String to) {
    for (JsonNode value : input.path("graph").path("edges")) {
      if (from.equals(value.path("from").asText()) && to.equals(value.path("to").asText())) {
        return (ObjectNode) value;
      }
    }
    return null;
  }

  private static Method publicStaticMethod(
      String typeName, String name, Class<?>... parameterTypes) {
    Class<?> type;
    try {
      type = Class.forName(typeName);
    } catch (ClassNotFoundException missing) {
      throw new AssertionError("missing typed presentation seam: " + typeName, missing);
    }
    assertThat(Modifier.isPublic(type.getModifiers()))
        .as("typed presentation type must be public: %s", typeName)
        .isTrue();
    assertThat(Modifier.isFinal(type.getModifiers()))
        .as("typed presentation type must be final: %s", typeName)
        .isTrue();
    try {
      Method method = type.getDeclaredMethod(name, parameterTypes);
      assertThat(Modifier.isPublic(method.getModifiers()))
          .as("typed presentation method must be public: %s.%s", typeName, name)
          .isTrue();
      assertThat(Modifier.isStatic(method.getModifiers()))
          .as("typed presentation method must be static: %s.%s", typeName, name)
          .isTrue();
      assertThat(method.getReturnType())
          .as("typed presentation return type: %s.%s", typeName, name)
          .isEqualTo(
              name.equals("project")
                  ? ObjectNode.class
                  : OntologyRefinementInput.EffectiveCatalog.class);
      return method;
    } catch (NoSuchMethodException missing) {
      throw new AssertionError(
          "missing typed presentation API: " + typeName + "." + name, missing);
    }
  }

  private static Object invoke(Method method, Object target, Object... arguments) throws Exception {
    try {
      method.setAccessible(true);
      return method.invoke(target, arguments);
    } catch (InvocationTargetException failure) {
      Throwable cause = failure.getCause();
      if (cause instanceof Exception exception) {
        throw exception;
      }
      if (cause instanceof Error error) {
        throw error;
      }
      throw failure;
    }
  }
}
