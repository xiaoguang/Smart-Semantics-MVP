package org.sourceanalysis.app.analysis.knowledge;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** Pure structural coverage; this validator result does not grant publication authority. */
class OntologyRefinementOverlayRecordedDependencyTest {
  private static final ObjectMapper JSON = new ObjectMapper();
  private static final String TASK = "neutral-build-task";
  private static final String SLOT = "neutral-build-slot";

  @Test
  void selfAndForwardActionTargetsAreAllowedButInvalidDetailParentsAndDependenciesAreRejected() {
    ObjectNode main = document("main");
    main.putArray("actions").addObject().putArray("targets").add("main").add("detail").add("external");
    ObjectNode detail = detail("detail", "main");
    ArrayNode validObjects = JSON.createArrayNode().add(main).add(detail).add(document("independent"));
    ArrayNode validNamespace = namespace("main", "detail", "independent");

    List<ObjectNode> closed =
        OntologyRefinementOverlay.validateRecordedObjectDependencies(
            catalog(), validObjects, validNamespace, Set.of("main"), Set.of("external"));
    String mainAddress = address("main", "objects");
    String detailAddress = address("detail", "objects");
    assertThat(keys(closed)).containsExactly(mainAddress, detailAddress);
    ArrayNode targets = (ArrayNode) closed.get(0).at("/actions/0/targets");
    assertThat(targets).hasSize(3);
    assertThat(targets.get(0).asText()).isEqualTo(mainAddress);
    assertThat(targets.get(1).asText()).isEqualTo(detailAddress);
    assertThat(targets.get(2).asText()).isEqualTo("external");
    assertThat(closed.get(1).path("documentRef").asText()).isEqualTo(mainAddress);
    assertThat(keys(closed)).doesNotContain(address("independent", "objects"));

    ArrayNode selfParent = JSON.createArrayNode().add(document("main")).add(detail("detail", "detail"));
    assertRejected(catalog(), selfParent, namespace("main", "detail"), Set.of("detail"), Set.of());

    ObjectNode cyclicMain = JSON.createObjectNode().put("key", "main").put("kind", "DETAIL_LINE");
    cyclicMain.put("documentRef", "detail");
    cyclicMain.putArray("actions").addObject().putArray("targets").add("main").add("detail");
    ArrayNode parentCycle = JSON.createArrayNode().add(cyclicMain).add(detail("detail", "main"));
    assertRejected(catalog(), parentCycle, namespace("main", "detail"), Set.of("main"), Set.of());

    ObjectNode unknownTarget = document("main");
    unknownTarget.putArray("actions").addObject().putArray("targets").add("main").add("missing");
    assertRejected(
        catalog(),
        JSON.createArrayNode().add(unknownTarget),
        namespace("main"),
        Set.of("main"),
        Set.of());

    ObjectNode wrongCategoryTarget = document("main");
    wrongCategoryTarget
        .putArray("actions")
        .addObject()
        .putArray("targets")
        .add("main")
        .add("relation-key");
    ArrayNode wrongCategoryObjects =
        JSON.createArrayNode().add(wrongCategoryTarget).add(document("relation-key"));
    ArrayNode wrongCategoryNamespace = namespace("main");
    wrongCategoryNamespace
        .addObject()
        .put("localKey", "relation-key")
        .put("category", "relations")
        .put("address", address("relation-key", "relations"));
    assertRejected(
        catalog(), wrongCategoryObjects, wrongCategoryNamespace, Set.of("main"), Set.of());

    ArrayNode collidingNamespace = namespace("main", "detail");
    ((ObjectNode) collidingNamespace.path(1)).put("address", address("main", "objects"));
    assertRejected(
        catalog(),
        JSON.createArrayNode().add(document("main")).add(detail("detail", "main")),
        collidingNamespace,
        Set.of("main"),
        Set.of());

    ArrayNode duplicateRawKey = JSON.createArrayNode().add(document("main")).add(document("main"));
    assertRejected(catalog(), duplicateRawKey, namespace("main"), Set.of("main"), Set.of());
  }

  private static void assertRejected(
      ObjectNode catalog,
      ArrayNode objects,
      ArrayNode namespace,
      Set<String> required,
      Set<String> external) {
    assertThatThrownBy(
            () ->
                OntologyRefinementOverlay.validateRecordedObjectDependencies(
                    catalog, objects, namespace, required, external))
        .isInstanceOf(IllegalArgumentException.class);
  }

  private static ObjectNode catalog() {
    return JSON.createObjectNode().put("schemaVersion", "neutral-catalog");
  }

  private static ObjectNode document(String key) {
    return JSON.createObjectNode().put("key", key).put("kind", "DOCUMENT");
  }

  private static ObjectNode detail(String key, String parent) {
    return JSON.createObjectNode()
        .put("key", key)
        .put("kind", "DETAIL_LINE")
        .put("documentRef", parent);
  }

  private static ArrayNode namespace(String... keys) {
    ArrayNode result = JSON.createArrayNode();
    for (String key : keys) {
      result
          .addObject()
          .put("localKey", key)
          .put("category", "objects")
          .put("address", address(key, "objects"));
    }
    return result;
  }

  private static String address(String key, String category) {
    return "response-local:" + TASK + ":" + SLOT + ":" + category + ":" + key;
  }

  private static List<String> keys(List<ObjectNode> objects) {
    return objects.stream().map(value -> value.path("key").asText()).toList();
  }
}
