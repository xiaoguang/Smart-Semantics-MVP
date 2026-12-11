package org.sourceanalysis.app.analysis.knowledge;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.lang.reflect.Method;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.sourceanalysis.app.artifact.CanonicalJsonCodec;

/** Pure material transformation fixtures never construct or claim a verified current context. */
class OntologyNativeRelationSetPreparationTest {
  private static final JsonNodeFactory N = JsonNodeFactory.instance;
  private static final CanonicalJsonCodec C = new CanonicalJsonCodec();
  private static final String TARGET = "record:neutral", OPERATION = "operation:select";

  @Test void preservesTheAuthenticatedInputAndAddsOnlyExactInScopeReadOnlyOperations() throws Exception {
    Fixture f = fixture(); ObjectNode oldGoal = f.goal().deepCopy();
    ObjectNode prepared = prepare(f);
    assertThat(f.goal()).isEqualTo(oldGoal);
    assertThat(prepared.path("stableIdentity")).isEqualTo(oldGoal.path("stableIdentity"));
    assertThat(prepared.path("nextRound").asInt()).isEqualTo(2);
    assertThat(prepared.at("/sourceMap/nativeRelationSetPolicy/parentCatalogSha256").asText()).isEqualTo("c".repeat(64));
    assertThat(prepared.at("/sourceMap/nativeRelationSetPolicy/baseRepairPolicy")).isEqualTo(oldGoal.at("/sourceMap/nativeRepairPolicy"));
    assertThat(prepared.at("/sourceMap/nativeRelationSetPolicy/operationRefs")).containsExactly(N.textNode(OPERATION));
    assertThat(prepared.at("/sourceMap/nativeRelationSetPolicy/scopeRefs")).containsExactly(
        N.textNode("original-task:local:neutral"), N.textNode("reference:selection#comparison-1"));
    assertThat(prepared.at("/sourceMap/nativeRelationSetPolicy/inboundReferences")).isEmpty();
    assertThat(prepared.at("/input/schemaVersion").asText()).isEqualTo("ontology-native-relation-set-material");
    assertThat(prepared.at("/input/allowedChanges/0/fields")).isEmpty();
    assertThat(prepared.at("/input/allowedChanges/0/statementKinds")).containsExactly(
        N.textNode("RELATION_FACT"), N.textNode("RELATION_FACET"));
    assertThat(prepared.at("/input/questions/0/operationRefs")).containsExactly(N.textNode(OPERATION));
    JsonNode operation = null;
    for (JsonNode row : prepared.at("/input/records")) {
      assertThat(row.path("recordRef").asText()).isNotEqualTo("operation:outside");
      if (OPERATION.equals(row.path("recordRef").asText())) operation = row;
    }
    assertThat(operation).isNotNull();
    assertThat(operation.path("value")).isEqualTo(f.current().path(OPERATION));
    assertThat(operation.at("/value/definition").isMissingNode()).isTrue();
    assertThat(prepared.at("/input/lockedRecordRefs")).contains(N.textNode(OPERATION));
    for (String key : List.of("sourceUnits", "codeUnits", "taskContexts", "knownIssues", "priorProposal", "errors"))
      assertThat(prepared.at("/input/" + key)).as(key).isEqualTo(oldGoal.at("/input/" + key));
    for (int i = 0; i < oldGoal.at("/input/records").size(); i++)
      assertThat(prepared.at("/input/records/" + i)).isEqualTo(oldGoal.at("/input/records/" + i));
  }

  @Test void sourceDriftOrAnExactInboundBusinessReferenceCannotBecomeReplacementAuthority() throws Exception {
    Fixture sourceDrift = fixture(); sourceDrift.provenance().with("taskAuthentication").with("local:neutral").put("readable", false);
    assertThatThrownBy(() -> prepare(sourceDrift)).hasCauseInstanceOf(IllegalArgumentException.class);
    Fixture inbound = fixture(); inbound.current().putObject("record:dependent").set("relationRef", inbound.goal().at("/input/records/0/nativeRef").deepCopy());
    assertThatThrownBy(() -> prepare(inbound)).hasCauseInstanceOf(IllegalArgumentException.class)
        .hasStackTraceContaining("RELATION_SET_INBOUND_AUTHORITY_REQUIRED");
  }

  @Test void oneOwnedDirectoryIndexUsesCurrentValuesKeepsSiblingsAndDoesNotChangeInputs() throws Exception {
    ObjectNode directory = N.objectNode(); ArrayNode records = directory.putArray("records");
    records.addObject().put("recordRef", "record:changed").putObject("nativeValue").put("meaning", "original value");
    records.addObject().put("recordRef", "record:sibling").putObject("nativeValue").put("meaning", "correct sibling");
    ObjectNode view = N.objectNode(), corrections = view.putObject("nativeCorrections");
    corrections.putObject("currentDefinitions").putObject("record:changed").put("meaning", "accepted current value");
    ArrayNode types = corrections.putArray("typeDefinitions");
    ObjectNode accepted = types.addObject().put("recordRef", "type:accepted");
    accepted.putObject("receipt").put("disposition", "ADOPTED"); accepted.putObject("definition").put("meaning", "accepted definition");
    ObjectNode candidate = types.addObject().put("recordRef", "type:candidate");
    candidate.putObject("receipt").put("disposition", "CANDIDATE"); candidate.putObject("definition").put("meaning", "unaccepted definition");
    ObjectNode oldDirectory = directory.deepCopy(), oldView = view.deepCopy(); Method method;
    try {
      method = OntologyReviewedComposition.class.getDeclaredMethod("relationSetCurrentNativeValues", ObjectNode.class, ObjectNode.class);
    } catch (NoSuchMethodException missing) {
      throw new AssertionError("Relation-set preparation must index one owned directory instead of repeatedly calling its defensive getter", missing);
    }
    method.setAccessible(true); ObjectNode current = (ObjectNode) method.invoke(null, directory, view);
    assertThat(current.path("record:changed").path("meaning").asText()).isEqualTo("accepted current value");
    assertThat(current.path("record:sibling").path("meaning").asText()).isEqualTo("correct sibling");
    assertThat(current.path("type:accepted").path("meaning").asText()).isEqualTo("accepted definition");
    assertThat(current.has("type:candidate")).isFalse();
    assertThat(directory).isEqualTo(oldDirectory); assertThat(view).isEqualTo(oldView);
  }

  private static ObjectNode prepare(Fixture f) throws Exception {
    Method method;
    try {
      method = OntologyReviewedComposition.class.getDeclaredMethod("prepareNativeRelationSetGoal",
          ObjectNode.class, ArrayNode.class, ObjectNode.class, ObjectNode.class, ObjectNode.class, ObjectNode.class);
    } catch (NoSuchMethodException missing) {
      throw new AssertionError("Current correction preparation needs a finite relation-set material conversion without manufacturing a verified capability", missing);
    }
    method.setAccessible(true);
    return (ObjectNode) method.invoke(null, f.goal(), f.groups(), f.directory(), f.provenance(), f.current(), f.proof());
  }

  private static Fixture fixture() throws Exception {
    ObjectNode before = OntologyNativeRelationSetRepairTest.before();
    ObjectNode map = OntologyNativeRelationSetRepairTest.map("CORRECT", "repair:one");
    map.remove(List.of("nativeRelationRepairMode", "nativeRelationSetPolicy"));
    ObjectNode proof = N.objectNode(); proof.putObject("catalogRef").putObject("sha256").put("value", "c".repeat(64));
    map.put("nativeCurrentSourceSha256", hash(proof));
    map.putObject("nativeEndpointScopeOrigins").putArray("object:one").addObject()
        .put("referenceTaskRef", "reference:selection").put("comparisonRef", "comparison-1");
    ObjectNode input = OntologyNativeIssueRepairTest.repairInput(before);
    input.putArray("knownIssues"); input.putObject("taskContexts").putObject("local:neutral").putArray("businessUses");
    ObjectNode goal = N.objectNode().put("initialStage", "CORRECT").put("nextRound", 2)
        .put("stableIdentity", map.at("/nativeRepairPolicy/stableIdentity").asText());
    goal.set("input", input); goal.set("sourceMap", map);
    ObjectNode action = N.objectNode().put("businessName", "Select a registered source");
    action.set("ownerEntityRef", OntologyNativeRelationSetRepairTest.entity(1));
    ObjectNode actionRef = N.objectNode().put("taskRef", "local:neutral").put("category", "actions").put("path", "/ontology/actions/0");
    ObjectNode directory = N.objectNode(); ArrayNode records = directory.putArray("records");
    ObjectNode target = records.addObject().put("recordRef", TARGET).put("category", "relations");
    target.set("nativeRef", input.at("/records/0/nativeRef").deepCopy()); target.set("nativeValue", before.deepCopy());
    ObjectNode registered = records.addObject().put("recordRef", OPERATION).put("category", "actions");
    registered.set("nativeRef", actionRef); registered.set("nativeValue", action.deepCopy());
    registered.putObject("originalAnchor").put("originalTaskKey", "local:neutral");
    ObjectNode outside = records.addObject().put("recordRef", "operation:outside").put("category", "actions");
    outside.set("nativeRef", actionRef.deepCopy().put("taskRef", "local:outside")); outside.set("nativeValue", action.deepCopy());
    ObjectNode current = N.objectNode(); current.set(TARGET, before.deepCopy()); current.set(OPERATION, action.deepCopy()); current.set("operation:outside", action.deepCopy());
    ObjectNode group = N.objectNode(); ArrayNode supplied = group.putObject("input").putArray("records");
    ObjectNode sourceAction = supplied.addObject().put("recordRef", OPERATION).put("category", "actions").putObject("value");
    sourceAction.set("nativeRef", actionRef.deepCopy()); sourceAction.set("definition", action.deepCopy());
    ObjectNode provenance = N.objectNode(); provenance.putObject("taskAuthentication").putObject("local:neutral").put("readable", true);
    return new Fixture(goal, N.arrayNode().add(group), directory, provenance, current, proof);
  }

  private static String hash(JsonNode value) {
    return OntologyPublicationSupport.sha256Hex(C.encodeCanonical(value).copyToByteArray());
  }
  private record Fixture(ObjectNode goal, ArrayNode groups, ObjectNode directory,
      ObjectNode provenance, ObjectNode current, ObjectNode proof) {}
}
