package org.sourceanalysis.app.analysis.knowledge;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.List;
import java.util.function.Consumer;
import org.junit.jupiter.api.Test;
import org.sourceanalysis.app.analysis.inventory.VerifiedSourceTextSet;
import org.sourceanalysis.app.analysis.knowledge.OntologyRecordCorrectionPolicy.CurrentPolicy;
import org.sourceanalysis.app.artifact.CanonicalJsonCodec;

/** Pure projection contracts; no journal, reservation, Provider or adoption is invoked. */
class OntologyCurrentRecordPatchTest {
  private static final ObjectMapper JSON = new ObjectMapper();
  private static final CanonicalJsonCodec CANONICAL = new CanonicalJsonCodec();

  @Test
  void projectsOverTheFullCurrentRecordAndRestoresOnlyNewConnectionEvidence() throws Exception {
    var fixture = OntologyCurrentPatchMaterialTest.fixture();
    CurrentPolicy policy = fixture.policy();
    ObjectNode before = policy.currentBaseline().currentEditBefore().record();
    ObjectNode response = response(policy);
    ObjectNode originalResponse = response.deepCopy();

    Object result = project(policy, response, fixture.sources());
    ObjectNode after = (ObjectNode) member(result, "after");
    assertThat(after.path("meaning").asText()).isEqualTo("corrected current meaning");
    for (String field : List.of("kind", "id", "key", "from", "to", "sourceReview", "support")) {
      assertThat(after.get(field)).isEqualTo(before.get(field));
    }
    assertThat(after.path("connections").get(1)).isEqualTo(before.path("connections").get(1));
    assertThat(after.at("/connections/0/support/0/quote").asText())
        .isEqualTo(new String(fixture.sources().documents().get(0).rawUtf8().copyToByteArray(), StandardCharsets.UTF_8));
    assertThat(member(result, "changedFields")).isEqualTo(List.of("/meaning", "/connections/0"));
    ArrayNode receipts = (ArrayNode) member(result, "sourceReceipts");
    assertThat(receipts.size()).isEqualTo(1);
    assertThat(receipts.get(0).path("schemaVersion").asText()).isEqualTo("ontology-source-unit-location-v1");
    assertThat(receipts.get(0).path("sourceKey").asText()).isEqualTo("ticket-handler");
    assertThat(receipts.get(0).has("text")).isFalse();
    assertThat(response).isEqualTo(originalResponse);
    assertThat(policy.currentBaseline().currentEditBefore().record()).isEqualTo(before);

    ((ObjectNode) member(result, "after")).removeAll();
    ((ArrayNode) member(result, "sourceReceipts")).removeAll();
    assertThat((ObjectNode) member(result, "after")).isEqualTo(after);
    assertThat(((ArrayNode) member(result, "sourceReceipts")).size()).isEqualTo(1);
    assertThatThrownBy(((List<?>) member(result, "changedFields"))::clear)
        .isInstanceOf(UnsupportedOperationException.class);
  }

  @Test
  void validatesTheExactV4SchemaTaskAllowedFieldsAndSignedConnectionIndices() throws Exception {
    var fixture = OntologyCurrentPatchMaterialTest.fixture();
    for (Consumer<ObjectNode> mutation : List.<Consumer<ObjectNode>>of(
        value -> value.put("schemaVersion", "ontology-refinement-response-v3"),
        value -> value.put("taskKey", "different-current-task"),
        value -> value.putArray("globalFacts"),
        value -> value.withObject("patch").withObject("changes").put("status", "ADOPTED"),
        value -> ((ObjectNode) value.at("/patch/connectionEdits/0")).put("originalIndex", 1),
        value -> value.withObject("patch").withArray("connectionEdits")
            .add(value.at("/patch/connectionEdits/0").deepCopy()),
        value -> value.withObject("patch").putArray("connectionEdits"))) {
      ObjectNode value = response(fixture.policy());
      mutation.accept(value);
      assertThatThrownBy(() -> project(fixture.policy(), value, fixture.sources()))
          .isInstanceOf(IllegalArgumentException.class);
    }
  }

  @Test
  void requiresNewPatchAndReplacementSupportFromTheActualFrozenSourceMenu() throws Exception {
    var fixture = OntologyCurrentPatchMaterialTest.fixture();
    for (Consumer<ObjectNode> mutation : List.<Consumer<ObjectNode>>of(
        value -> value.withObject("patch").putArray("support"),
        value -> value.withObject("patch").withArray("connectionEdits").get(0)
            .withObject("replacement").putArray("support"),
        value -> ((ObjectNode) value.at("/patch/support/0")).put("sourceKey", "not-issued"),
        value -> ((ObjectNode) value.at("/patch/connectionEdits/0/replacement/support/0"))
            .put("sourceKey", "not-issued"))) {
      ObjectNode value = response(fixture.policy());
      mutation.accept(value);
      assertThatThrownBy(() -> project(fixture.policy(), value, fixture.sources()))
          .isInstanceOf(IllegalArgumentException.class);
    }
    ObjectNode driftWire = fixture.policy().toJson();
    for (JsonNode body : driftWire.at("/nextRecipe/actualInput/bodyStore")) {
      ((ObjectNode) body).put("text", body.path("text").asText().replace("ACTIVE", "CLOSED"));
    }
    for (JsonNode body : driftWire.at("/nextRecipe/sourceMap/originalBodies")) {
      ((ObjectNode) body).put("text", body.path("text").asText().replace("ACTIVE", "CLOSED"));
    }
    CurrentPolicy drift = OntologyRecordCorrectionPolicy.reopenCurrent(driftWire);
    assertThatThrownBy(() -> project(drift, response(drift), fixture.sources()))
        .isInstanceOf(IllegalArgumentException.class);
  }

  @Test
  void signedDeletionKeepsTheExactUneditedSiblingAndOriginalSupport() throws Exception {
    var fixture = OntologyCurrentPatchMaterialTest.fixture();
    ObjectNode response = response(fixture.policy());
    ((ObjectNode) response.at("/patch/connectionEdits/0")).putNull("replacement");

    Object result = project(fixture.policy(), response, fixture.sources());
    ObjectNode after = (ObjectNode) member(result, "after");
    ObjectNode before = fixture.policy().currentBaseline().currentEditBefore().record();
    assertThat(after.path("connections").size()).isEqualTo(1);
    assertThat(after.path("connections").get(0)).isEqualTo(before.path("connections").get(1));
    assertThat(after.path("support")).isEqualTo(before.path("support"));
    assertThat(after.path("sourceReview")).isEqualTo(before.path("sourceReview"));
    assertThat(member(result, "changedFields")).isEqualTo(List.of("/meaning", "/connections/0"));
  }

  @Test
  void aValidSchemaReplacementCannotDeleteAnExistingCurrentChildLock() throws Exception {
    var fixture = OntologyCurrentPatchMaterialTest.fixture();
    ObjectNode wire = fixture.policy().toJson();
    ObjectNode record = (ObjectNode) wire.at("/currentBaseline/currentEditBefore/record");
    record.putObject("meaning").put("explanation", "current explanation").put("qualifier", "locked qualifier");
    wire.withObject("permissions").withArray("lockedFields").add("/meaning/qualifier");
    rebindCurrent(wire);
    CurrentPolicy childLocked = OntologyRecordCorrectionPolicy.reopenCurrent(wire);

    assertThatThrownBy(() -> project(childLocked, response(childLocked), fixture.sources()))
        .isInstanceOf(IllegalArgumentException.class);
  }

  @Test
  void typedReferencesMustBeCurrentMenuMembersAndRemainCoherentWithCurrentEndpoints() throws Exception {
    var fixture = OntologyCurrentPatchMaterialTest.fixture();
    ObjectNode value = response(fixture.policy());
    value.withObject("patch").withArray("connectionEdits").get(0).withObject("replacement")
        .put("holderRef", "outside-menu");
    assertThatThrownBy(() -> project(fixture.policy(), value, fixture.sources()))
        .isInstanceOf(IllegalArgumentException.class);

    ObjectNode wire = fixture.policy().toJson();
    wire.withObject("permissions").putArray("allowedPatchFields").add("from").add("connections");
    wire.withObject("nextRecipe").withObject("taskTemplate").putArray("allowedFields").add("from").add("connections");
    ObjectNode record = (ObjectNode) wire.at("/currentBaseline/currentEditBefore/record");
    record.putObject("referenceDirection").put("fromRef", "current:object-a").put("toRef", "current:object-b");
    rebindCurrent(wire);
    CurrentPolicy endpoints = OntologyRecordCorrectionPolicy.reopenCurrent(wire);
    ObjectNode changedEndpoint = response(endpoints);
    changedEndpoint.withObject("patch").putObject("changes").put("from", "current:object-b");
    changedEndpoint.withObject("patch").withArray("connectionEdits").get(0).withObject("replacement")
        .put("holderRef", "current:object-b").put("targetRef", "current:object-b");
    assertThatThrownBy(() -> project(endpoints, changedEndpoint, fixture.sources()))
        .isInstanceOf(IllegalArgumentException.class);
    changedEndpoint.withObject("patch").withObject("changes").put("from", "outside-menu");
    assertThatThrownBy(() -> project(endpoints, changedEndpoint, fixture.sources()))
        .isInstanceOf(IllegalArgumentException.class);
  }

  @Test
  void nullDirectionsDoNotAllowAChangedEndpointToInvalidateAnUneditedDirectSibling() throws Exception {
    var fixture = OntologyCurrentPatchMaterialTest.fixture();
    CurrentPolicy policy = endpointChangePolicy(fixture.policy(), true, false);
    for (boolean deleteSignedSlot : List.of(false, true)) {
      ObjectNode changed = endpointChangeResponse(policy, deleteSignedSlot);
      assertThatThrownBy(() -> project(policy, changed, fixture.sources()))
          .isInstanceOf(IllegalArgumentException.class);
    }
  }

  @Test
  void endpointChangePreservesOriginalDifferentRoleAndMultihopSiblings() throws Exception {
    var fixture = OntologyCurrentPatchMaterialTest.fixture();
    CurrentPolicy policy = endpointChangePolicy(fixture.policy(), false, false);

    Object result = project(policy, endpointChangeResponse(policy, false), fixture.sources());
    ObjectNode after = (ObjectNode) member(result, "after");
    ObjectNode before = policy.currentBaseline().currentEditBefore().record();
    assertThat(after.path("from").asText()).isEqualTo("current:object-c");
    assertThat(after.path("connections").get(1)).isEqualTo(before.path("connections").get(1));
    assertThat(after.path("fieldConnections")).isEqualTo(before.path("fieldConnections"));
  }

  @Test
  void noneditableDirectFieldConnectionBlocksEndpointChangeWhileSignedDeletionKeepsOtherRoles() throws Exception {
    var fixture = OntologyCurrentPatchMaterialTest.fixture();
    CurrentPolicy directFields = endpointChangePolicy(fixture.policy(), false, true);
    assertThatThrownBy(() -> project(directFields, endpointChangeResponse(directFields, true), fixture.sources()))
        .isInstanceOf(IllegalArgumentException.class);

    CurrentPolicy otherRoleFields = endpointChangePolicy(fixture.policy(), false, false);
    Object result = project(otherRoleFields, endpointChangeResponse(otherRoleFields, true), fixture.sources());
    ObjectNode after = (ObjectNode) member(result, "after");
    ObjectNode before = otherRoleFields.currentBaseline().currentEditBefore().record();
    assertThat(after.path("connections").size()).isEqualTo(1);
    assertThat(after.path("connections").get(0)).isEqualTo(before.path("connections").get(1));
    assertThat(after.path("fieldConnections")).isEqualTo(before.path("fieldConnections"));
  }

  private static CurrentPolicy endpointChangePolicy(CurrentPolicy base, boolean directSibling,
      boolean directFieldConnection) throws Exception {
    ObjectNode wire = base.toJson();
    wire.withObject("permissions").putArray("allowedPatchFields").add("from").add("connections");
    wire.withObject("nextRecipe").withObject("taskTemplate").putArray("allowedFields").add("from").add("connections");
    ObjectNode object = ((ObjectNode) wire.at("/permissions/currentObjectCandidates/0")).deepCopy();
    object.put("key", "current:object-c");
    object.withObject("record").put("id", "current:object-c").put("key", "current:object-c");
    object.put("recordSha256", HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
        .digest(CANONICAL.encodeCanonical(object.path("record")).copyToByteArray())));
    wire.withObject("permissions").withArray("currentObjectCandidates").add(object);
    ObjectNode record = (ObjectNode) wire.at("/currentBaseline/currentEditBefore/record");
    record.putNull("referenceDirection").putNull("businessDirection");
    ArrayNode connections = record.putArray("connections");
    connections.addObject().put("holderRef", "current:object-a").put("targetRef", "current:object-b")
        .put("holderField", "oldParentId").put("targetIdentityField", "id");
    connections.addObject().put("holderRef", directSibling ? "current:object-b" : "current:object-a")
        .put("targetRef", directSibling ? "current:object-a" : "current:object-c")
        .put("retainedRole", "keep exact current sibling");
    record.putArray("fieldConnections").addObject().put("holderRef", "current:object-a")
        .put("targetRef", directFieldConnection ? "current:object-b" : "current:object-c")
        .put("retainedRole", "keep exact field role");
    rebindCurrent(wire);
    return OntologyRecordCorrectionPolicy.reopenCurrent(wire);
  }

  private static ObjectNode endpointChangeResponse(CurrentPolicy policy, boolean deleteSignedSlot) {
    ObjectNode response = response(policy);
    response.withObject("patch").putObject("changes").put("from", "current:object-c");
    ObjectNode edit = (ObjectNode) response.at("/patch/connectionEdits/0");
    if (deleteSignedSlot) edit.putNull("replacement");
    else edit.withObject("replacement").put("holderRef", "current:object-c");
    return response;
  }

  static ObjectNode response(CurrentPolicy policy) {
    ObjectNode response = JSON.createObjectNode().put("schemaVersion", "ontology-refinement-response-v4")
        .put("taskKey", policy.nextRecipe().taskTemplate().path("taskKey").asText());
    ObjectNode patch = response.putObject("patch");
    patch.putArray("support").addObject().put("sourceKey", "ticket-handler");
    patch.putObject("changes").put("meaning", "corrected current meaning");
    ObjectNode connection = patch.putArray("connectionEdits").addObject().put("originalIndex", 0)
        .putObject("replacement");
    connection.put("holderRef", "current:object-a").put("holderField", "parentId")
        .put("targetRef", "current:object-b").put("targetIdentityField", "id");
    connection.putArray("support").addObject().put("sourceKey", "ticket-handler");
    response.putArray("readRequests");
    response.putArray("issues");
    return response;
  }

  private static void rebindCurrent(ObjectNode wire) throws Exception {
    JsonNode record = wire.at("/currentBaseline/currentEditBefore/record");
    String hash = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
        .digest(CANONICAL.encodeCanonical(record).copyToByteArray()));
    wire.withObject("currentBaseline").withObject("currentEditBefore").put("recordSha256", hash);
    wire.withObject("nextRecipe").withObject("taskTemplate").put("preimageSha256", hash);
    ((ObjectNode) wire.at("/nextRecipe/taskTemplate/candidateMenu/0")).set("record", record.deepCopy());
    ((ObjectNode) wire.at("/currentBaseline/forwardWitnesses/0")).put("afterSha256", hash);
  }

  private static Object project(CurrentPolicy policy, ObjectNode response, VerifiedSourceTextSet sources) {
    try {
      Class<?> type = Class.forName("org.sourceanalysis.app.analysis.knowledge.OntologyCurrentRecordPatch");
      Method method = type.getDeclaredMethod("project", CurrentPolicy.class, ObjectNode.class, VerifiedSourceTextSet.class);
      method.setAccessible(true);
      return invoke(method, null, policy, response, sources);
    } catch (ClassNotFoundException | NoSuchMethodException missing) {
      throw new AssertionError("pure current-record PATCH projector is missing", missing);
    }
  }

  private static Object member(Object receiver, String name) throws Exception {
    Method method = receiver.getClass().getDeclaredMethod(name);
    method.setAccessible(true);
    return invoke(method, receiver);
  }

  private static Object invoke(Method method, Object receiver, Object... arguments) {
    try {
      return method.invoke(receiver, arguments);
    } catch (InvocationTargetException failure) {
      if (failure.getCause() instanceof RuntimeException runtime) throw runtime;
      throw new AssertionError(failure.getCause());
    } catch (ReflectiveOperationException failure) {
      throw new AssertionError(failure);
    }
  }
}
