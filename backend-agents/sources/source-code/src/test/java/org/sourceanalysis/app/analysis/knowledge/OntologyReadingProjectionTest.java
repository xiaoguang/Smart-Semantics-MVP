package org.sourceanalysis.app.analysis.knowledge;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import org.junit.jupiter.api.Test;

/** T06 behavior contract for the one effective-catalog reading projection. */
class OntologyReadingProjectionTest {

  private static final ObjectMapper JSON = new ObjectMapper();
  private static final String PROJECTION =
      "org.sourceanalysis.app.analysis.knowledge.OntologyReadingProjection";
  private static final String RESOURCE_ROOT = "/refinement-v1/";

  @Test
  void keepsDocumentDetailProductWarehouseSourceAndQuantityLinks() throws Exception {
    ObjectNode result = projectWire(baseline());
    ObjectNode document = record(result, "documents", "doc-order-001");

    assertThat(document.path("detailLines")).hasSize(2);
    assertThat(document.path("detailLines").findValuesAsText("key"))
        .containsExactly("line-order-east", "line-order-west");
    assertThat(document.path("detailLines").findValuesAsText("productRef"))
        .containsExactly("product-apple", "product-apple");
    assertThat(document.path("detailLines").findValuesAsText("warehouseRef"))
        .containsExactly("warehouse-east", "warehouse-west");
    assertThat(document.path("detailLines").findValuesAsText("sourceLineRef"))
        .containsExactly("source-line-east", "source-line-west");
    assertThat(document.path("detailLines").findValuesAsText("quantityRef"))
        .containsExactly("quantity-east", "quantity-west");

    assertThat(result.path("graph").path("edges").findValuesAsText("relationKey"))
        .contains(
            "rel-order-east-product",
            "rel-order-east-warehouse",
            "rel-order-east-source",
            "rel-order-east-quantity",
            "rel-order-west-product",
            "rel-order-west-warehouse",
            "rel-order-west-source",
            "rel-order-west-quantity");

    assertThat(result.path("graph").path("nodes").findValuesAsText("key"))
        .contains(
            "doc-order-001",
            "product-apple",
            "warehouse-east",
            "warehouse-west",
            "source-line-east",
            "source-line-west",
            "quantity-east",
            "quantity-west")
        .doesNotContain("line-order-east", "line-order-west");
    assertThat(edgesForLine(result, "line-order-east").findValuesAsText("from"))
        .containsOnly("doc-order-001");
    assertThat(edgesForLine(result, "line-order-west").findValuesAsText("from"))
        .containsOnly("doc-order-001");
    assertThat(edgeBetween(result, "doc-order-001", "product-apple").path("lineRef").asText())
        .isEqualTo("line-order-east");
    assertThat(edgeBetween(result, "doc-order-001", "warehouse-east").path("lineRef").asText())
        .isEqualTo("line-order-east");
    assertThat(edgeBetween(result, "doc-order-001", "source-line-east").path("lineRef").asText())
        .isEqualTo("line-order-east");
    assertThat(edgeBetween(result, "doc-order-001", "quantity-east").path("lineRef").asText())
        .isEqualTo("line-order-east");
    assertThat(edgeBetween(result, "doc-order-001", "warehouse-west").path("lineRef").asText())
        .isEqualTo("line-order-west");
    assertThat(edgeBetween(result, "doc-order-001", "source-line-west").path("lineRef").asText())
        .isEqualTo("line-order-west");
    assertThat(edgeBetween(result, "doc-order-001", "quantity-west").path("lineRef").asText())
        .isEqualTo("line-order-west");
  }

  @Test
  void doesNotCartesianJoinSameProductRowsAcrossWarehouseSourceOrQuantity() throws Exception {
    ObjectNode result = projectWire(baseline());
    ObjectNode document = record(result, "documents", "doc-order-001");
    ObjectNode east = record(document, "detailLines", "line-order-east");
    ObjectNode west = record(document, "detailLines", "line-order-west");

    assertThat(east.path("productRef").asText()).isEqualTo("product-apple");
    assertThat(east.path("warehouseRef").asText()).isEqualTo("warehouse-east");
    assertThat(east.path("sourceLineRef").asText()).isEqualTo("source-line-east");
    assertThat(east.path("quantityRef").asText()).isEqualTo("quantity-east");
    assertThat(west.path("productRef").asText()).isEqualTo("product-apple");
    assertThat(west.path("warehouseRef").asText()).isEqualTo("warehouse-west");
    assertThat(west.path("sourceLineRef").asText()).isEqualTo("source-line-west");
    assertThat(west.path("quantityRef").asText()).isEqualTo("quantity-west");

    assertThat(edgesForLine(result, "line-order-east").findValuesAsText("to"))
        .containsExactlyInAnyOrder(
            "product-apple", "warehouse-east", "source-line-east", "quantity-east");
    assertThat(edgesForLine(result, "line-order-west").findValuesAsText("to"))
        .containsExactlyInAnyOrder(
            "product-apple", "warehouse-west", "source-line-west", "quantity-west");
    assertThat(edgeBetween(result, "line-order-east", "warehouse-west")).isNull();
    assertThat(edgeBetween(result, "line-order-west", "warehouse-east")).isNull();
    assertThat(edgeBetween(result, "line-order-east", "source-line-west")).isNull();
    assertThat(edgeBetween(result, "line-order-west", "source-line-east")).isNull();
    assertThat(edgeBetween(result, "line-order-east", "quantity-west")).isNull();
    assertThat(edgeBetween(result, "line-order-west", "quantity-east")).isNull();
  }

  @Test
  void keepsTransferSourceAndTargetWarehouseRolesSeparate() throws Exception {
    ObjectNode result = projectWire(baseline());
    ObjectNode document = record(result, "documents", "doc-transfer-001");
    ObjectNode line = record(document, "detailLines", "line-transfer-001");

    assertThat(line.path("sourceWarehouseRef").asText()).isEqualTo("warehouse-east");
    assertThat(line.path("targetWarehouseRef").asText()).isEqualTo("warehouse-west");
    assertThat(edge(result, "rel-transfer-source").path("role").asText())
        .isEqualTo("SOURCE_WAREHOUSE");
    assertThat(edge(result, "rel-transfer-source").path("to").asText())
        .isEqualTo("warehouse-east");
    assertThat(edge(result, "rel-transfer-target").path("role").asText())
        .isEqualTo("TARGET_WAREHOUSE");
    assertThat(edge(result, "rel-transfer-target").path("to").asText())
        .isEqualTo("warehouse-west");
  }

  @Test
  void exposesObjectAttributesAndRelationExplanationInDetails() throws Exception {
    ObjectNode result = projectWire(baseline());
    ObjectNode product = record(result, "objects", "product-apple");
    ObjectNode relation = record(result, "relations", "rel-order-east-product");

    assertThat(product.path("attributes").findValuesAsText("key"))
        .containsExactly("materialCode", "unit");
    assertThat(product.path("attributes").findValuesAsText("value"))
        .containsExactly("APPLE-001", "箱");
    assertThat(relation.path("businessMeaning").asText())
        .isEqualTo("订单明细指向本行商品");
    assertThat(relation.path("from").asText()).isEqualTo("line-order-east");
    assertThat(relation.path("connectionFields").findValuesAsText("field"))
        .containsExactly("productId", "lineId");
    assertThat(relation.path("constraints").findValuesAsText("text"))
        .containsExactly("仅对当前订单明细生效");
    assertThat(relation.path("conditions").findValuesAsText("text"))
        .containsExactly("明细状态为有效");
    assertThat(relation.path("actions").findValuesAsText("text"))
        .containsExactly("保存订单时保留商品引用");
    assertThat(relation.path("results").findValuesAsText("text"))
        .containsExactly("订单可按商品追溯");
  }

  @Test
  void doesNotRepairByDisplayNameOrInventMissingRoleAndKeepsIsolationReadable() throws Exception {
    ObjectNode result = projectWire(baseline());

    assertThat(record(result, "objects", "product-apple").path("name").asText())
        .isEqualTo("苹果");
    assertThat(record(result, "objects", "product-apple-copy").path("name").asText())
        .isEqualTo("苹果");
    assertThat(result.path("graph").path("edges").findValuesAsText("relationKey"))
        .doesNotContain("rel-missing-role");
    assertThat(edgeBetween(result, "product-apple", "product-apple-copy")).isNull();
    assertThat(result.path("issues").findValuesAsText("caseId"))
        .contains("issue-missing-role");
    assertThat(result.path("isolated").findValuesAsText("key"))
        .contains("rel-missing-role");
    assertThat(record(result, "issues", "issue-missing-role").path("assessment").asText())
        .isEqualTo("NEEDS_REVIEW");
  }

  @Test
  void projectsOnlyExplicitSupplementRelationBindingsAndKeepsCanonicalRelationUntouched()
      throws Exception {
    ObjectNode catalog = baseline();
    ObjectNode canonicalRelation = record(catalog, "relations", "rel-order-east-product").deepCopy();
    catalog.putArray("measures").add(supplementRecord("supplement-measure", "数量"));
    catalog.withArray("measures").add(supplementRecord("same-name-unbound", "数量"));
    catalog.putArray("metrics").add(supplementRecord("supplement-metric", "指标"));
    catalog.putArray("rules").add(supplementRecord("supplement-rule", "规则"));
    catalog.putArray("effects").add(supplementRecord("supplement-effect", "影响"));

    ArrayNode bindings = catalog.putObject("projectionData").putArray("supplementRelationBindings");
    ObjectNode valid = bindings.addObject().put("relationKey", "rel-order-east-product");
    ObjectNode validRefs = valid.putObject("recordRefs");
    validRefs.putArray("measures").add("supplement-measure");
    validRefs.putArray("metrics").add("supplement-metric");
    validRefs.putArray("rules").add("supplement-rule");
    validRefs.putArray("effects").add("supplement-effect");
    bindings.add(valid.deepCopy());

    ObjectNode wrongRelation = bindings.addObject().put("relationKey", "missing-relation");
    wrongRelation.putObject("recordRefs").putArray("measures").add("supplement-measure");
    ObjectNode wrongMember = bindings.addObject().put("relationKey", "rel-order-east-product");
    wrongMember.putObject("recordRefs").putArray("measures").add("missing-measure");

    ObjectNode result = projectWire(catalog);
    ObjectNode projectedRelation = record(result, "relations", "rel-order-east-product");
    JsonNode supplementRecordsNode = projectedRelation.path("supplementRecords");
    assertThat(supplementRecordsNode.isObject())
        .as("explicit supplement relation bindings must produce relation details")
        .isTrue();
    ObjectNode supplementRecords = (ObjectNode) supplementRecordsNode;

    assertThat(supplementRecords.path("measures")).hasSize(1);
    assertThat(supplementRecords.path("measures").findValuesAsText("key"))
        .containsExactly("supplement-measure");
    assertThat(supplementRecords.path("metrics").findValuesAsText("key"))
        .containsExactly("supplement-metric");
    assertThat(supplementRecords.path("rules").findValuesAsText("key"))
        .containsExactly("supplement-rule");
    assertThat(supplementRecords.path("effects").findValuesAsText("key"))
        .containsExactly("supplement-effect");
    assertThat(supplementRecords.toString()).doesNotContain("same-name-unbound");
    assertThat(projectedRelation.path("measures"))
        .isEqualTo(supplementRecords.path("measures"));
    assertThat(projectedRelation.path("metrics"))
        .isEqualTo(supplementRecords.path("metrics"));
    assertThat(projectedRelation.path("rules"))
        .isEqualTo(supplementRecords.path("rules"));
    assertThat(projectedRelation.path("effects"))
        .isEqualTo(supplementRecords.path("effects"));

    ObjectNode projectedCore = projectedRelation.deepCopy();
    projectedCore.remove("supplementRecords");
    projectedCore.remove("measures");
    projectedCore.remove("metrics");
    projectedCore.remove("rules");
    projectedCore.remove("effects");
    assertThat(projectedCore).isEqualTo(canonicalRelation);
    assertThat(catalog.path("relations").get(0)).isEqualTo(canonicalRelation);
    assertThat(result.path("issues").toString())
        .contains("missing-relation", "missing-measure");
  }

  @Test
  void rendererKeepsBoundRelationEffectAndMeasureBusinessUnitInEmbeddedData() throws Exception {
    ObjectNode catalog = baseline();
    try (InputStream stream =
        getClass().getResourceAsStream(RESOURCE_ROOT + "canonical-base.json")) {
      catalog.set("sourceBasis", JSON.readTree(stream).path("sourceBasis").deepCopy());
    }
    ObjectNode measure = supplementRecord("supplement-measure", "数量");
    measure.putObject("businessUnit").put("name", "箱").put("meaning", "订单数量的计量单位");
    catalog.putArray("measures").add(measure);
    catalog.putArray("metrics");
    catalog.putArray("rules");
    catalog.putArray("effects").add(supplementRecord("supplement-effect", "库存已更新"));

    ArrayNode bindings = catalog.putObject("projectionData").putArray("supplementRelationBindings");
    ObjectNode binding = bindings.addObject().put("relationKey", "rel-order-east-product");
    ObjectNode refs = binding.putObject("recordRefs");
    refs.putArray("measures").add("supplement-measure");
    refs.putArray("metrics");
    refs.putArray("rules");
    refs.putArray("effects").add("supplement-effect");
    catalog.putArray("quarantined");
    catalog.putArray("rawArtifacts");

    String html =
        new OntologyCatalogRenderer()
            .htmlRefined(new OntologyRefinementInput.EffectiveCatalog(catalog));
    ObjectNode browserData = (ObjectNode) JSON.readTree(embeddedData(html));
    ObjectNode relation = record(browserData, "relations", "rel-order-east-product");

    assertThat(relation.path("effects").findValuesAsText("key"))
        .containsExactly("supplement-effect");
    JsonNode renderedMeasure = relation.path("measures").get(0);
    assertThat(renderedMeasure.path("businessUnit").path("name").asText()).isEqualTo("箱");
    assertThat(renderedMeasure.path("businessUnit").path("meaning").asText())
        .isEqualTo("订单数量的计量单位");
  }

  private static ObjectNode projectWire(ObjectNode effectiveCatalog) throws Exception {
    Class<?> projection = loadType(PROJECTION);
    Method project = method(projection, "projectWire", ObjectNode.class);
    Object value = invoke(project, null, effectiveCatalog);
    if (!(value instanceof ObjectNode object)) {
      throw new AssertionError("projectWire must return ObjectNode, got " + value);
    }
    return object;
  }

  private static ObjectNode baseline() throws IOException {
    try (InputStream stream =
        OntologyReadingProjectionTest.class.getResourceAsStream(
            RESOURCE_ROOT + "projection-baseline.json")) {
      if (stream == null) {
        throw new IOException("missing fixture: projection-baseline.json");
      }
      return (ObjectNode) JSON.readTree(stream);
    }
  }

  private static ObjectNode record(ObjectNode input, String kind, String key) {
    JsonNode records = input.path(kind);
    for (JsonNode value : records) {
      if (key.equals(value.path("key").asText())) {
        return (ObjectNode) value;
      }
    }
    throw new AssertionError("missing projection record " + kind + ":" + key);
  }

  private static ArrayNode edgesForLine(ObjectNode input, String lineKey) {
    ArrayNode matches = JSON.createArrayNode();
    for (JsonNode edge : input.path("graph").path("edges")) {
      if (lineKey.equals(edge.path("lineRef").asText())) {
        matches.add(edge);
      }
    }
    return matches;
  }

  private static ObjectNode edge(ObjectNode input, String relationKey) {
    for (JsonNode value : input.path("graph").path("edges")) {
      if (relationKey.equals(value.path("relationKey").asText())) {
        return (ObjectNode) value;
      }
    }
    throw new AssertionError("missing projection graph edge " + relationKey);
  }

  private static ObjectNode edgeBetween(ObjectNode input, String from, String to) {
    for (JsonNode edge : input.path("graph").path("edges")) {
      if (from.equals(edge.path("from").asText()) && to.equals(edge.path("to").asText())) {
        return (ObjectNode) edge;
      }
    }
    return null;
  }

  private static ObjectNode supplementRecord(String key, String name) {
    return JSON.createObjectNode()
        .put("key", key)
        .put("name", name)
        .put("meaning", "显式绑定的补充关系记录");
  }

  private static String embeddedData(String html) {
    String opening = "<script id=\"refined-ontology-data\" type=\"application/json\">";
    int start = html.indexOf(opening);
    assertThat(start).as("renderer must embed a browser dataset").isGreaterThanOrEqualTo(0);
    int contentStart = start + opening.length();
    int end = html.indexOf("</script>", contentStart);
    assertThat(end).as("embedded browser dataset must close").isGreaterThan(contentStart);
    return html.substring(contentStart, end);
  }

  private static Class<?> loadType(String name) {
    try {
      return Class.forName(name);
    } catch (ClassNotFoundException missing) {
      throw new AssertionError("missing reading projection seam: " + name, missing);
    }
  }

  private static Method method(Class<?> type, String name, Class<?>... parameterTypes) {
    try {
      Method method = type.getDeclaredMethod(name, parameterTypes);
      if (!Modifier.isStatic(method.getModifiers())) {
        throw new AssertionError("reading projection API must be static: " + name);
      }
      return method;
    } catch (NoSuchMethodException missing) {
      throw new AssertionError(
          "missing reading projection API: " + type.getName() + "." + name, missing);
    }
  }

  private static Object invoke(Method method, Object target, Object... args) throws Exception {
    try {
      method.setAccessible(true);
      return method.invoke(target, args);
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
