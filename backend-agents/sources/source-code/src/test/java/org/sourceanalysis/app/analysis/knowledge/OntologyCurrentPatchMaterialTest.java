package org.sourceanalysis.app.analysis.knowledge;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.networknt.schema.SchemaRegistry;
import com.networknt.schema.SpecificationVersion;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.sourceanalysis.app.analysis.inventory.VerifiedSourceTextDocument;
import org.sourceanalysis.app.analysis.inventory.VerifiedSourceTextSet;
import org.sourceanalysis.app.analysis.knowledge.OntologyRecordCorrectionPolicy.CurrentPolicy;
import org.sourceanalysis.app.analysis.knowledge.OntologyRefinementInput.PreparedRead;
import org.sourceanalysis.app.artifact.ArtifactControls;
import org.sourceanalysis.app.artifact.ArtifactId;
import org.sourceanalysis.app.artifact.ArtifactPolicyRegistryReference;
import org.sourceanalysis.app.artifact.ArtifactReference;
import org.sourceanalysis.app.artifact.CanonicalJsonCodec;
import org.sourceanalysis.app.artifact.ImmutableBytes;
import org.sourceanalysis.app.artifact.Sha256Digest;

/** Exercises actual prepared request bytes with the complete existing service-ticket source recipe. */
class OntologyCurrentPatchMaterialTest {
  private static final ObjectMapper JSON = new ObjectMapper();
  private static final CanonicalJsonCodec CANONICAL = new CanonicalJsonCodec();
  private static final String TASK_KEY = "current-relation-patch-round-3";
  private static final String OBJECT_A = "current:object-a";
  private static final String OBJECT_B = "current:object-b";

  @Test
  void preparesTheFullCurrentTargetOnceWithTheActualV4PromptSourcesAndSchema() throws Exception {
    Fixture fixture = fixture();
    PreparedRead prepared = prepare(fixture.policy(), fixture.sources());
    JsonNode input = JSON.readTree(prepared.request().untrustedInputJson().copyToByteArray());
    JsonNode schema = JSON.readTree(prepared.request().outputJsonSchema().copyToByteArray());

    assertThat(prepared.request().taskId()).isEqualTo(TASK_KEY);
    assertThat(prepared.request().taskKind()).isEqualTo("PATCH");
    assertThat(input).isEqualTo(prepared.input());
    assertThat(schema).isEqualTo(prepared.schema());
    assertThat(input.path("schemaVersion").asText()).isEqualTo("ontology-refinement-material-v4");
    assertThat(input.path("taskKey").asText()).isEqualTo(TASK_KEY);
    assertThat(input.path("candidates").size()).isEqualTo(3);
    assertThat(input.path("candidates").get(0).path("record"))
        .isEqualTo(fixture.policy().currentBaseline().currentEditBefore().record());
    assertThat(input.path("candidates").get(0).at("/record/support/0/quote").asText())
        .isEqualTo("retained original evidence");
    assertThat(input.path("candidates").get(0).at("/record/connections/1/retainedSibling").asText())
        .isEqualTo("correct current sibling");
    assertThat(input.at("/patch/preimageSha256").asText())
        .isEqualTo(fixture.policy().currentBaseline().currentEditBefore().recordSha256())
        .isNotEqualTo(fixture.policy().originAnchor().originalPreimageSha256());
    assertThat(input.at("/patch/lockedFields"))
        .isEqualTo(fixture.policy().toJson().at("/permissions/lockedFields"));
    assertThat(fieldNames(input.path("originAnchor")))
        .containsExactlyInAnyOrder("stableIdentity", "originalTaskKey", "originalPreimageSha256");
    assertThat(input.has("historicalAttempts")).isFalse();
    assertThat(input.has("originalBuildReceipt")).isFalse();
    assertThat(input.path("sourceBodies").size()).isEqualTo(1);
    assertThat(input.path("sourceUses").size()).isEqualTo(2);
    assertThat(input.path("sourceBodies").get(0).path("text").asText())
        .isEqualTo(new String(fixture.sources().documents().get(0).rawUtf8().copyToByteArray(), StandardCharsets.UTF_8));
    assertThat(prepared.request().systemInstructions())
        .contains("originAnchor", "currentEditBefore", "readRequests", "锁", "support", "兄弟");
    assertThat(prepared.request().presentedPrompt())
        .contains("current meaning", "ServiceTicketHandler", "EXPLAIN_CURRENT_MEANING");
  }

  @Test
  void currentObjectsHaveTheirOwnViewProvenanceAndNoInventedTaskOwnership() throws Exception {
    Fixture fixture = fixture();
    PreparedRead prepared = prepare(fixture.policy(), fixture.sources());
    ObjectNode wire = fixture.policy().toJson();
    for (int index = 1; index <= 2; index++) {
      JsonNode candidate = prepared.input().path("candidates").get(index);
      String key = index == 1 ? OBJECT_A : OBJECT_B;
      assertThat(candidate.path("category").asText()).isEqualTo("objects");
      assertThat(candidate.path("key").asText()).isEqualTo(key);
      assertThat(candidate.has("taskRef")).isFalse();
      assertThat(candidate.has("shortKey")).isFalse();
      JsonNode facet = candidate.path("sourceFacets").get(0);
      assertThat(facet.path("sourceKind").asText()).isEqualTo("CURRENT_VIEW_RECORD_V1");
      assertThat(facet.path("checkpoint")).isEqualTo(wire.at("/currentBaseline/viewBefore/checkpoint"));
      assertThat(facet.path("category").asText()).isEqualTo("objects");
      assertThat(facet.path("recordId").asText()).isEqualTo(key);
      assertThat(facet.path("recordSha256").asText())
          .isEqualTo(wire.path("permissions").path("currentObjectCandidates").get(index - 1).path("recordSha256").asText());
      JsonNode mapping = prepared.sourceMap().path("currentObjectCandidates").get(index - 1);
      assertThat(mapping.path("key").asText()).isEqualTo(key);
      assertThat(mapping.path("sourceFacets")).isEqualTo(candidate.path("sourceFacets"));
    }
  }

  @Test
  void actualV4SchemaAdmitsSignedChangesAndCurrentObjectReadRequestsOnly() throws Exception {
    PreparedRead prepared = prepare(fixture().policy(), fixture().sources());
    JsonNode schema = JSON.readTree(prepared.request().outputJsonSchema().copyToByteArray());
    assertThat(fieldNames(schema.path("properties")))
        .containsExactlyInAnyOrder("schemaVersion", "taskKey", "patch", "readRequests", "issues");
    assertThat(fieldNames(schema.at("/properties/patch/properties")))
        .containsExactlyInAnyOrder("support", "changes", "connectionEdits");
    assertThat(fieldNames(schema.at("/properties/patch/properties/changes/properties")))
        .containsExactly("meaning");
    ObjectNode valid = response();
    assertSchemaAccepts(schema, valid);

    ObjectNode wrongVersion = valid.deepCopy().put("schemaVersion", "ontology-refinement-response-v3");
    assertSchemaRejects(schema, wrongVersion);
    ObjectNode extraFacts = valid.deepCopy();
    extraFacts.putArray("globalFacts");
    assertSchemaRejects(schema, extraFacts);
    ObjectNode wrongChange = valid.deepCopy();
    wrongChange.withObject("patch").withObject("changes").put("from", OBJECT_B);
    assertSchemaRejects(schema, wrongChange);
    ObjectNode wrongSlot = valid.deepCopy();
    ((ObjectNode) wrongSlot.at("/patch/connectionEdits/0")).put("originalIndex", 1);
    assertSchemaRejects(schema, wrongSlot);
    ObjectNode outsideObject = valid.deepCopy();
    outsideObject.withObject("patch").withArray("connectionEdits").get(0)
        .withObject("replacement").put("holderRef", "outside-current-menu");
    assertSchemaRejects(schema, outsideObject);
    ObjectNode outsideRead = valid.deepCopy();
    ((ObjectNode) outsideRead.path("readRequests").get(0)).putArray("affectedKeys").add("outside-current-menu");
    assertSchemaRejects(schema, outsideRead);
    ObjectNode wrongSource = valid.deepCopy();
    ((ObjectNode) wrongSource.at("/patch/support/0")).put("sourceKey", "unselected-source");
    assertSchemaRejects(schema, wrongSource);
  }

  @Test
  void rejectsChangedSourceBodiesAgainstTheSuppliedFrozenDocuments() throws Exception {
    Fixture fixture = fixture();
    ObjectNode wire = fixture.policy().toJson();
    ObjectNode recipe = wire.withObject("nextRecipe");
    for (JsonNode body : recipe.path("actualInput").path("bodyStore")) {
      ((ObjectNode) body).put("text", body.path("text").asText().replace("ACTIVE", "CLOSED"));
    }
    for (JsonNode body : recipe.path("sourceMap").path("originalBodies")) {
      ((ObjectNode) body).put("text", body.path("text").asText().replace("ACTIVE", "CLOSED"));
    }
    CurrentPolicy forged = OntologyRecordCorrectionPolicy.reopenCurrent(wire);

    assertThatThrownBy(() -> prepare(forged, fixture.sources()))
        .isInstanceOf(IllegalArgumentException.class);
  }

  @Test
  void rejectsCurrentMenuCollisionsAndRecipeTaskRoundMismatch() throws Exception {
    Fixture fixture = fixture();
    ObjectNode collisionWire = fixture.policy().toJson();
    ObjectNode object = (ObjectNode) collisionWire.at("/permissions/currentObjectCandidates/0");
    String target = collisionWire.at("/currentBaseline/targetDefinition/recordId").asText();
    object.put("key", target);
    ObjectNode record = object.withObject("record").put("id", target).put("key", target);
    object.put("recordSha256", digest(CANONICAL.encodeCanonical(record).copyToByteArray()));
    CurrentPolicy collision = OntologyRecordCorrectionPolicy.reopenCurrent(collisionWire);
    assertThatThrownBy(() -> prepare(collision, fixture.sources()))
        .isInstanceOf(IllegalArgumentException.class);

    ObjectNode wrongRoundWire = fixture.policy().toJson();
    wrongRoundWire.withObject("nextRecipe").withObject("taskTemplate").put("round", 2);
    CurrentPolicy wrongRound = OntologyRecordCorrectionPolicy.reopenCurrent(wrongRoundWire);
    assertThatThrownBy(() -> prepare(wrongRound, fixture.sources()))
        .isInstanceOf(IllegalArgumentException.class);

    ObjectNode wrongBasisWire = fixture.policy().toJson();
    wrongBasisWire.withObject("nextRecipe").withObject("sourceMap").put("sourceKey", "other-frozen-basis");
    CurrentPolicy wrongBasis = OntologyRecordCorrectionPolicy.reopenCurrent(wrongBasisWire);
    assertThatThrownBy(() -> prepare(wrongBasis, fixture.sources()))
        .isInstanceOf(IllegalArgumentException.class);
  }

  @Test
  void assemblyIsDeterministicAndKeepsItsInputPolicyAndBoundedRequestDetached() throws Exception {
    Fixture fixture = fixture();
    ObjectNode before = fixture.policy().toJson();
    PreparedRead first = prepare(fixture.policy(), fixture.sources());
    PreparedRead second = prepare(fixture.policy(), fixture.sources());

    assertThat(first.request()).isEqualTo(second.request());
    assertThat(first.request().maxOutputBytes()).isEqualTo(1_000_000);
    assertThat(first.presentedUtf8Bytes()).isEqualTo(first.request().presentedUtf8Bytes());
    first.input().removeAll();
    first.schema().removeAll();
    first.sourceMap().removeAll();
    assertThat(fixture.policy().toJson()).isEqualTo(before);
    assertThat(first.input()).isEqualTo(second.input());
  }

  static Fixture fixture() throws Exception {
    // Reuse the complete pre-existing material microfixture, including real TaskSpec/source units,
    // source ranges, original bodies and frozen text. The v5 decoder fixture supplies only anchors.
    Object existing = invokePrivate(OntologyRefinementMaterialV2Test.class, "fixture");
    ObjectNode actual = ((ObjectNode) invokePrivate(existing, "actualInput")).deepCopy();
    actual.remove("targetSlots");
    ObjectNode sourceMap = ((ObjectNode) invokePrivate(existing, "sourceMap")).deepCopy();
    ObjectNode task = ((ObjectNode) invokePrivate(existing, "task")).deepCopy();
    ObjectNode wire = (ObjectNode) invokePrivate(OntologyCurrentRecordCorrectionPolicyTest.class, "wire");
    String basisKey = sourceMap.path("sourceKey").asText();
    wire.withObject("sourceBasis").put("sourceBasisKey", basisKey);
    ObjectNode origin = wire.withObject("originAnchor");
    ObjectNode identity = JSON.createObjectNode().put("sourceBasisKey", basisKey);
    for (String field : List.of("originalTaskKey", "category", "recordKey", "recordPath", "originalPreimageSha256")) {
      identity.set(field, origin.get(field).deepCopy());
    }
    origin.put("stableIdentity", digest(CANONICAL.encodeCanonical(identity).copyToByteArray()));
    ObjectNode recipe = wire.withObject("nextRecipe");
    ObjectNode originalTask = recipe.withObject("taskTemplate");
    ObjectNode currentRecord = (ObjectNode) wire.at("/currentBaseline/currentEditBefore/record");
    currentRecord.withArray("support").addObject().put("sourceKey", "retained-source")
        .put("quote", "retained original evidence");
    ((ObjectNode) currentRecord.path("connections").get(1)).put("retainedSibling", "correct current sibling");
    String currentHash = digest(CANONICAL.encodeCanonical(currentRecord).copyToByteArray());
    wire.withObject("currentBaseline").withObject("currentEditBefore").put("recordSha256", currentHash);
    ((ObjectNode) wire.at("/currentBaseline/forwardWitnesses/0")).put("afterSha256", currentHash);
    originalTask.put("preimageSha256", currentHash);
    ((ObjectNode) originalTask.path("candidateMenu").get(0)).set("record", currentRecord.deepCopy());
    for (String field : List.of("kind", "targetKind", "targetKey", "preimageSha256", "allowedFields",
        "namedErrors", "editableConnectionIndices")) task.set(field, originalTask.get(field).deepCopy());
    task.put("taskKey", TASK_KEY).put("round", 3).put("question", "Explain only the named current relation problem.");
    task.putArray("recordKinds").add("links");
    ObjectNode target = task.putArray("candidateMenu").addObject();
    target.put("shortKey", "current-relation").put("taskRef", task.path("scopeTaskRefs").get(0).asText());
    target.put("category", "links").put("key", task.path("targetKey").asText());
    target.set("record", wire.at("/currentBaseline/currentEditBefore/record").deepCopy());
    target.putArray("sourceFacets");
    recipe.set("taskTemplate", task);
    recipe.set("actualInput", actual);
    recipe.set("sourceMap", sourceMap);
    ArrayNode required = recipe.putArray("requiredSourceBlocks");
    for (JsonNode selection : task.path("sourceMenu")) {
      required.addObject().put("sourceRef", selection.path("sourceRef").asText())
          .put("blockRef", selection.path("blockRef").asText());
    }
    ArrayNode objects = wire.withObject("permissions").withArray("currentObjectCandidates");
    ObjectNode second = objects.get(0).deepCopy();
    second.put("key", OBJECT_B);
    second.withObject("record").put("id", OBJECT_B).put("key", OBJECT_B).put("name", "second current object");
    second.put("recordSha256", digest(CANONICAL.encodeCanonical(second.path("record")).copyToByteArray()));
    objects.add(second);
    return new Fixture(OntologyRecordCorrectionPolicy.reopenCurrent(wire), frozenSources(sourceMap));
  }

  private static VerifiedSourceTextSet frozenSources(ObjectNode sourceMap) {
    String source = sourceMap.path("originalBodies").get(0).path("text").asText();
    byte[] bytes = source.getBytes(StandardCharsets.UTF_8);
    String path = sourceMap.path("readingBlocks").get(0).path("sourceRange").path("path").asText();
    String hash = digest(bytes);
    VerifiedSourceTextDocument document = new VerifiedSourceTextDocument(
        new ArtifactId("file:" + hash), path, "100644", "text/plain; charset=UTF-8", bytes.length,
        new Sha256Digest(hash), ImmutableBytes.copyOf(bytes));
    return new VerifiedSourceTextSet("snapshot:" + "a".repeat(64), "BOUNDED_PATH_SET", false,
        reference("capability-profile", "a"), reference("source-inventory", "b"),
        reference("verified-snapshot", "c"), new ArtifactControls(new Sha256Digest("d".repeat(64)),
            new Sha256Digest("e".repeat(64)), new Sha256Digest("f".repeat(64)), null,
            new ArtifactPolicyRegistryReference(new ArtifactId("artifact-policy-registry:" + "a".repeat(64)),
                new Sha256Digest("b".repeat(64)))), List.of(document));
  }

  private static ArtifactReference reference(String prefix, String character) {
    return new ArtifactReference(new ArtifactId(prefix + ":" + character.repeat(64)),
        new Sha256Digest(character.repeat(64)));
  }

  private static PreparedRead prepare(CurrentPolicy policy, VerifiedSourceTextSet sources) {
    try {
      Method method = OntologyRefinementMaterial.class.getMethod("prepareCurrentPatchV4",
          CurrentPolicy.class, VerifiedSourceTextSet.class);
      return (PreparedRead) invoke(method, null, policy, sources);
    } catch (NoSuchMethodException missing) {
      throw new AssertionError("current-policy PATCH material factory is missing", missing);
    }
  }

  private static Object invokePrivate(Object receiver, String name) throws Exception {
    Class<?> type = receiver instanceof Class<?> value ? value : receiver.getClass();
    Method method = type.getDeclaredMethod(name);
    method.setAccessible(true);
    return invoke(method, receiver instanceof Class<?> ? null : receiver);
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

  private static ObjectNode response() {
    ObjectNode response = JSON.createObjectNode().put("schemaVersion", "ontology-refinement-response-v4")
        .put("taskKey", TASK_KEY);
    ObjectNode patch = response.putObject("patch");
    patch.putArray("support").addObject().put("sourceKey", "ticket-handler");
    patch.putObject("changes").put("meaning", "source-supported corrected explanation");
    ObjectNode replacement = patch.putArray("connectionEdits").addObject().put("originalIndex", 0)
        .putObject("replacement");
    replacement.put("holderRef", OBJECT_A).put("holderField", "parentId").put("targetRef", OBJECT_B)
        .put("targetIdentityField", "id");
    replacement.putArray("support").addObject().put("sourceKey", "ticket-handler");
    ObjectNode read = response.putArray("readRequests").addObject().put("question", "Need the current object rule.")
        .put("whyCurrentMaterialIsInsufficient", "This one source unit does not establish the rule.");
    read.putArray("affectedKeys").add(OBJECT_A);
    read.putArray("existingSourceKeys").add("ticket-handler");
    ObjectNode issue = response.putArray("issues").addObject().put("key", "remaining-rule").put("problem", "rule not established");
    issue.putArray("affectedKeys").add(OBJECT_B);
    issue.putArray("support").addObject().put("sourceKey", "ticket-handler");
    return response;
  }

  private static void assertSchemaAccepts(JsonNode schema, JsonNode value) {
    assertThat(SchemaRegistry.withDefaultDialect(SpecificationVersion.DRAFT_2020_12)
        .getSchema(schema).validate(value)).isEmpty();
  }

  private static void assertSchemaRejects(JsonNode schema, JsonNode value) {
    assertThat(SchemaRegistry.withDefaultDialect(SpecificationVersion.DRAFT_2020_12)
        .getSchema(schema).validate(value)).isNotEmpty();
  }

  private static List<String> fieldNames(JsonNode node) {
    List<String> result = new ArrayList<>();
    node.fieldNames().forEachRemaining(result::add);
    return List.copyOf(result);
  }

  private static String digest(byte[] bytes) {
    try {
      return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
    } catch (java.security.NoSuchAlgorithmException impossible) {
      throw new AssertionError(impossible);
    }
  }

  record Fixture(CurrentPolicy policy, VerifiedSourceTextSet sources) {}
}
