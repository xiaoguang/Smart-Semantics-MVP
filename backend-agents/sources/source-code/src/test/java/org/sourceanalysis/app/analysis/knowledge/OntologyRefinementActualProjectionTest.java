package org.sourceanalysis.app.analysis.knowledge;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.LinkedHashSet;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** T06 direct contract against a bounded, source-derived run-4 projection excerpt. */
class OntologyRefinementActualProjectionTest {

  private static final ObjectMapper JSON = new ObjectMapper();
  private static final String PROJECTION =
      "org.sourceanalysis.app.analysis.knowledge.OntologyReadingProjection";
  private static final String RESOURCE = "/refinement-v1/actual-run4-projection.json";
  private static final String BACKGROUND_RESOURCE =
      "/refinement-v1/actual-run4-background-boundary.json";

  @Test
  void nestsOnlyExplicitlyMappedRun4OrderAndReceiptLines() throws Exception {
    ObjectNode result = projectWire(actualRun4Excerpt());

    ObjectNode order = record(result, "documents", "o146", true);
    ObjectNode receipt = record(result, "documents", "o188", true);
    assertThat(order.path("kind").asText()).isEqualTo("DOCUMENT");
    assertThat(receipt.path("kind").asText()).isEqualTo("DOCUMENT");
    assertThat(order.path("detailLineRefs").size()).isEqualTo(1);
    assertThat(order.path("detailLineRefs").get(0).asText()).isEqualTo("o161");
    assertThat(receipt.path("detailLineRefs").size()).isEqualTo(1);
    assertThat(receipt.path("detailLineRefs").get(0).asText()).isEqualTo("o209");

    ObjectNode orderLine = record(order, "detailLines", "o161");
    ObjectNode receiptLine = record(receipt, "detailLines", "o209");
    assertThat(orderLine.path("kind").asText()).isEqualTo("DETAIL_LINE");
    assertThat(orderLine.path("documentRef").asText()).isEqualTo("o146");
    assertThat(orderLine.path("existingRef").asText()).isEqualTo("d587");
    assertThat(orderLine.path("facets")).hasSize(1);
    assertThat(receiptLine.path("kind").asText()).isEqualTo("DETAIL_LINE");
    assertThat(receiptLine.path("documentRef").asText()).isEqualTo("o188");
    assertThat(receiptLine.path("existingRef").asText()).isEqualTo("d593");
    assertThat(receiptLine.path("facets")).hasSize(1);

    assertThat(record(result, "objects", "o161")).isNull();
    assertThat(record(result, "objects", "o209")).isNull();
    assertThat(record(result, "objects", "o146")).isNull();
    assertThat(record(result, "objects", "o188")).isNull();
  }

  @Test
  void keepsActualRun4LineEndpointsAndUsesOwningDocumentsForGraphEdges() throws Exception {
    ObjectNode result = projectWire(actualRun4Excerpt());

    assertEdge(edge(result, "l20"), "o146", "o379", "o161", "o379", "o161");
    assertEdge(edge(result, "l27"), "o188", "o379", "o209", "o379", "o209");
    assertEdge(edge(result, "l186"), "o188", "o324", "o209", "o324", "o209");

    assertThat(relation(result, "l20").path("from").asText()).isEqualTo("o161");
    assertThat(relation(result, "l20").path("to").asText()).isEqualTo("o379");
    assertThat(relation(result, "l20").path("decision").path("assessment").asText())
        .isEqualTo("VERIFIED");
    assertThat(relation(result, "l186").path("from").asText()).isEqualTo("o209");
    assertThat(relation(result, "l186").path("to").asText()).isEqualTo("o324");

    assertThat(result.path("graph").path("nodes").findValuesAsText("key"))
        .contains("o146", "o188", "o379", "o324")
        .doesNotContain("o161", "o209");
    assertThat(edge(result, "l20").path("role").asText())
        .isNotIn("PRODUCT", "WAREHOUSE");
    assertThat(edge(result, "l186").path("role").asText())
        .isNotIn("PRODUCT", "WAREHOUSE");
  }

  @Test
  void leavesUnmappedReturnCandidateAndMaterialExtensionVisibleWithoutGuessingParents() throws Exception {
    ObjectNode result = projectWire(actualRun4Excerpt());

    ObjectNode returnLine = record(result, "objects", "o232", true);
    assertThat(returnLine.path("viewRole").asText()).isEqualTo("CORE");
    assertThat(returnLine.path("review").path("status").asText())
        .isEqualTo("REVIEWED_CANDIDATE");
    assertThat(returnLine.has("kind")).isFalse();
    assertThat(returnLine.has("documentRef")).isFalse();
    assertThat(record(result, "documents", "o224")).isNull();
    for (JsonNode document : result.path("documents")) {
      assertThat(document.path("detailLines").findValuesAsText("key")).doesNotContain("o232");
    }
    assertThat(edgeBetween(result, "o224", "o232")).isNull();

    assertThat(relation(result, "l193").path("from").asText()).isEqualTo("o224");
    assertThat(relation(result, "l193").path("to").asText()).isEqualTo("o188");
    assertThat(relation(result, "l170").path("from").asText()).isEqualTo("o232");
    assertThat(relation(result, "l170").path("to").asText()).isEqualTo("o209");
    assertThat(relation(result, "l198").path("to").asText()).isEqualTo("o379");
    assertThat(relation(result, "l199").path("to").asText()).isEqualTo("o324");

    ObjectNode materialExtension = record(result, "objects", "o20", true);
    assertThat(materialExtension.path("viewRole").asText()).isEqualTo("DETAIL");
    assertThat(materialExtension.has("kind")).isFalse();
    assertThat(result.path("documents").findValuesAsText("key"))
        .doesNotContain("o20", "o232");
  }

  @Test
  void preservesActualDirectionsAndMapsExplicitLineEndpointsWithoutHiddenGraphNodes()
      throws Exception {
    ObjectNode input = clippedActualRun4LineRelations();
    ObjectNode result = projectWire(input);

    assertEdge(edge(result, "l3"), "o188", "o379", "o209", "o379", "o209");
    assertEdge(edge(result, "l12"), "o379", "o188", "o379", "o209", "o209");
    assertEdge(edge(result, "l271"), "o324", "o167", "o324", "o172", "o172");
    assertEdge(edge(result, "l170"), "o224", "o188", "o232", "o209", "o232");
    assertEdge(edge(result, "l186"), "o188", "o324", "o209", "o324", "o209");

    assertThat(relation(result, "l3").path("from").asText()).isEqualTo("o209");
    assertThat(relation(result, "l3").path("to").asText()).isEqualTo("o379");
    assertThat(relation(result, "l12").path("from").asText()).isEqualTo("o379");
    assertThat(relation(result, "l12").path("to").asText()).isEqualTo("o209");
    assertThat(relation(result, "l12").path("lineRef").asText()).isEqualTo("o209");
    assertThat(relation(result, "l271").path("from").asText()).isEqualTo("o324");
    assertThat(relation(result, "l271").path("to").asText()).isEqualTo("o172");
    assertThat(relation(result, "l271").path("lineRef").asText()).isEqualTo("o172");
    assertThat(relation(result, "l170").path("from").asText()).isEqualTo("o232");
    assertThat(relation(result, "l170").path("to").asText()).isEqualTo("o209");
    assertThat(relation(result, "l170").path("lineRef").asText()).isEqualTo("o232");
    assertThat(relation(result, "l170").path("relatedSource").asText()).isEqualTo("o209");

    Set<String> visibleNodes =
        new LinkedHashSet<>(result.path("graph").path("nodes").findValuesAsText("key"));
    assertThat(visibleNodes).doesNotContain("o161", "o209", "o232");
    for (JsonNode graphEdge : result.path("graph").path("edges")) {
      assertThat(visibleNodes)
          .contains(graphEdge.path("from").asText(), graphEdge.path("to").asText());
    }
  }

  @Test
  void keepsActualMechanismBackgroundRecordsForTraceButExcludesThemFromBusinessGraph()
      throws Exception {
    ObjectNode input = actualRun4Excerpt();
    ObjectNode background = actualRun4BackgroundExcerpt();
    input.withArray("objects").add(background.path("objects").get(0).deepCopy());
    input.withArray("links").add(background.path("links").get(0).deepCopy());

    ObjectNode result = projectWire(input);

    assertThat(record(result, "objects", "o382", true))
        .isEqualTo(background.path("objects").get(0));
    assertThat(relation(result, "l308")).isEqualTo(background.path("links").get(0));
    assertThat(result.path("graph").path("nodes").findValuesAsText("key"))
        .contains("o146", "o188", "o379", "o324")
        .doesNotContain("o382");
    assertThat(edgeOrNull(result, "l308")).isNull();
    assertThat(result.path("graph").path("edges").findValuesAsText("relationKey"))
        .contains("l20", "l27", "l186")
        .doesNotContain("l308");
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

  private static ObjectNode actualRun4Excerpt() throws IOException {
    try (InputStream stream = OntologyRefinementActualProjectionTest.class.getResourceAsStream(RESOURCE)) {
      if (stream == null) {
        throw new IOException("missing fixture: actual-run4-projection.json");
      }
      return (ObjectNode) JSON.readTree(stream);
    }
  }

  private static ObjectNode actualRun4BackgroundExcerpt() throws IOException {
    try (InputStream stream =
        OntologyRefinementActualProjectionTest.class.getResourceAsStream(BACKGROUND_RESOURCE)) {
      if (stream == null) {
        throw new IOException("missing fixture: actual-run4-background-boundary.json");
      }
      return (ObjectNode) JSON.readTree(stream);
    }
  }

  private static ObjectNode clippedActualRun4LineRelations() throws IOException {
    ObjectNode input = actualRun4Excerpt().deepCopy();

    // These mappings are explicit fixture data; no parent is inferred from a name.
    ObjectNode returnDocument = record(input, "objects", "o224", true);
    returnDocument.put("kind", "DOCUMENT");
    returnDocument.putArray("detailLineRefs").add("o232");
    ObjectNode returnLine = record(input, "objects", "o232", true);
    returnLine.put("kind", "DETAIL_LINE");
    returnLine.put("documentRef", "o224");
    input
        .withArray("objects")
        .addObject()
        .put("key", "o167")
        .put("name", "请购单")
        .put("kind", "DOCUMENT")
        .putArray("detailLineRefs")
        .add("o172");
    input
        .withArray("objects")
        .addObject()
        .put("key", "o172")
        .put("name", "请购单明细")
        .put("kind", "DETAIL_LINE")
        .put("documentRef", "o167");

    var links = input.putArray("links");
    links.removeAll();
    links.add(relation("l3", "o209", "o379").put("lineRef", "o209"));
    links.add(relation("l12", "o379", "o209").put("lineRef", "o209"));
    links.add(relation("l271", "o324", "o172").put("lineRef", "o172"));
    links.add(
        relation("l170", "o232", "o209")
            .put("lineRef", "o232")
            .put("relatedSource", "o209"));
    links.add(relation("l186", "o209", "o324").put("lineRef", "o209"));
    return input;
  }

  private static ObjectNode relation(String key, String from, String to) {
    return JSON.createObjectNode().put("key", key).put("from", from).put("to", to);
  }

  private static ObjectNode record(ObjectNode input, String collection, String key) {
    JsonNode records = input.path(collection);
    if (!records.isArray()) {
      return null;
    }
    for (JsonNode value : records) {
      if (key.equals(value.path("key").asText())) {
        return (ObjectNode) value;
      }
    }
    return null;
  }

  private static ObjectNode record(ObjectNode input, String collection, String key, boolean required) {
    ObjectNode found = record(input, collection, key);
    if (required && found == null) {
      throw new AssertionError("missing projection record " + collection + ":" + key);
    }
    return found;
  }

  private static ObjectNode edge(ObjectNode input, String relationKey) {
    ObjectNode found = edgeOrNull(input, relationKey);
    if (found == null) {
      throw new AssertionError("missing projection graph edge " + relationKey);
    }
    return found;
  }

  private static void assertEdge(
      ObjectNode edge,
      String from,
      String to,
      String originalFrom,
      String originalTo,
      String lineRef) {
    assertThat(edge.path("from").asText()).isEqualTo(from);
    assertThat(edge.path("to").asText()).isEqualTo(to);
    assertThat(edge.path("originalFrom").asText()).isEqualTo(originalFrom);
    assertThat(edge.path("originalTo").asText()).isEqualTo(originalTo);
    assertThat(edge.path("lineRef").asText()).isEqualTo(lineRef);
  }

  private static ObjectNode edgeOrNull(ObjectNode input, String relationKey) {
    for (JsonNode value : input.path("graph").path("edges")) {
      if (relationKey.equals(value.path("relationKey").asText())) {
        return (ObjectNode) value;
      }
    }
    return null;
  }

  private static ObjectNode edgeBetween(ObjectNode input, String from, String to) {
    for (JsonNode value : input.path("graph").path("edges")) {
      if (from.equals(value.path("from").asText()) && to.equals(value.path("to").asText())) {
        return (ObjectNode) value;
      }
    }
    return null;
  }

  private static ObjectNode relation(ObjectNode input, String key) {
    ObjectNode found = record(input, "relations", key);
    if (found == null) {
      throw new AssertionError("missing projected relation " + key);
    }
    return found;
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
