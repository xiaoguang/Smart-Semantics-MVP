package org.sourceanalysis.app.analysis.knowledge;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.lang.reflect.Method;
import java.util.Base64;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.sourceanalysis.app.artifact.CanonicalJsonCodec;

class OntologyRecordedBuildNamespaceTest {
  private static final JsonNodeFactory JSON = JsonNodeFactory.instance;
  private static final CanonicalJsonCodec CODEC = new CanonicalJsonCodec();

  @Test
  void recordedNamespaceUsesOnlyProvenEarlierKeysAndKeepsUnrelatedIsolationLocal()
      throws Exception {
    Method method = entry();
    ObjectNode reading = reading();
    String address = "response-local:neutral-build:slot:objects:document";
    ArrayNode normal = (ArrayNode) method.invoke(null, reading, "slot", Set.of());
    assertThat(normal.path(0).path("address").asText()).isEqualTo(address);
    ArrayNode collision = (ArrayNode) method.invoke(null, reading, "slot", Set.of(address));
    assertThat(collision.path(0).path("address").asText()).isEqualTo(address + ":2");
    ObjectNode response = (ObjectNode) reading.path("response");
    ArrayNode objects = (ArrayNode) response.at("/byTarget/slot/records/objects");
    objects.add(objects.get(0).deepCopy());
    ArrayNode duplicate = (ArrayNode) method.invoke(null, reading, "slot", Set.of());
    assertThat(duplicate).hasSize(1);
    assertThat(duplicate.path(0).path("localKey").asText()).isEqualTo("relation");
  }

  @Test
  void unknownSlotAndNonBuildCannotIssueRecordedNamespace() throws Exception {
    Method method = entry();
    assertThatThrownBy(() -> method.invoke(null, reading(), "other", Set.of()))
        .hasCauseInstanceOf(IllegalArgumentException.class);
    ObjectNode changed = reading();
    changed.put("kind", "PATCH");
    assertThatThrownBy(() -> method.invoke(null, changed, "slot", Set.of()))
        .hasCauseInstanceOf(IllegalArgumentException.class);
  }

  private static Method entry() {
    try {
      Method method = OntologyRefinementOverlay.class.getDeclaredMethod(
          "recordedBuildNamespace", ObjectNode.class, String.class, Set.class);
      method.setAccessible(true);
      return method;
    } catch (NoSuchMethodException missing) {
      throw new AssertionError("RED: bounded recorded BUILD namespace projection is missing", missing);
    }
  }

  private static ObjectNode reading() {
    ObjectNode input = JSON.objectNode().put("schemaVersion", "ontology-refinement-material-v2")
        .put("taskKey", "neutral-build").put("kind", "BUILD");
    input.putArray("candidates");
    ObjectNode result = JSON.objectNode().put("taskKey", "neutral-build").put("kind", "BUILD");
    ObjectNode request = result.putObject("request").put("taskId", "neutral-build").put("taskKind", "BUILD");
    request.put("inputBase64", Base64.getEncoder().encodeToString(CODEC.encodeCanonical(input).copyToByteArray()));
    request.put("schemaBase64", Base64.getEncoder().encodeToString(CODEC.encodeCanonical(JSON.objectNode()).copyToByteArray()));
    ObjectNode response = result.putObject("response").put("schemaVersion", "ontology-refinement-response-v2")
        .put("taskKey", "neutral-build");
    ObjectNode records = response.putObject("byTarget").putObject("slot").putObject("records");
    records.putArray("objects").addObject().put("key", "document").put("kind", "DOCUMENT");
    records.putArray("links").addObject().put("key", "relation").put("from", "document").put("to", "document");
    result.putObject("metadata").putObject("sourceMap").putObject("targetSlots")
        .putObject("slot").putArray("requestedKinds").add("objects").add("links");
    return result;
  }
}
