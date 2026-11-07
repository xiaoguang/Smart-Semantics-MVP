package org.sourceanalysis.app.analysis.knowledge;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.io.InputStream;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.LinkedHashSet;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyRecordRef;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUseKind;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUsePrerequisites;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUseResponse;
import org.sourceanalysis.app.artifact.CanonicalJsonCodec;

/** Direct fixed-owned REFERENCE detail projection by exact published source address. */
class OntologyFreshReferenceOwnerProjectionTest {
  private static final ObjectMapper JSON = new ObjectMapper();
  private static final CanonicalJsonCodec CANONICAL = new CanonicalJsonCodec();

  @Test
  void attachesReferencePropertiesAndIdentitiesThroughUseFirstEntityCatalogAddress()
      throws Exception {
    ReferenceFixture fixture = referenceFixture();
    OntologyRefinementInput.EffectiveCatalog effective =
        OntologyRefinementOverlay.apply(fixture.input(), List.of());
    ObjectNode view = OntologyFreshCandidateView.project(fixture.input(), effective);
    JsonNode catalog = view.path("effectiveCatalog");

    JsonNode owner = objectByKey(catalog.path("objects"), fixture.ownerKey());
    assertThat(owner).isNotNull();
    assertThat(owner.path("businessName").asText()).isEqualTo(fixture.ownerName());
    assertThat(owner.path("responsibility").asText()).isEqualTo(fixture.ownerResponsibility());
    assertThat(owner.path("properties").findValuesAsText("key"))
        .contains(fixture.propertyRecordKey());
    assertThat(owner.path("properties").findValuesAsText("businessName"))
        .contains(fixture.propertyName());
    assertThat(owner.path("identities").findValuesAsText("key"))
        .contains(fixture.identityRecordKey());
    assertThat(owner.path("identities").findValuesAsText("identityKind"))
        .contains(fixture.identityKind());

    JsonNode sameNameDecoy = objectByKey(catalog.path("objects"), fixture.decoyKey());
    assertThat(sameNameDecoy).isNotNull();
    assertThat(sameNameDecoy.path("businessName").asText()).isEqualTo(fixture.ownerName());
    assertThat(sameNameDecoy.path("responsibility").asText())
        .isEqualTo("same-name decoy at a different LOCAL address");
    assertThat(sameNameDecoy.path("properties")).isEmpty();
    assertThat(sameNameDecoy.path("identities")).isEmpty();

    assertThat(view.path("effectiveCatalog").path("scenarios"))
        .as("fixed-owned REFERENCE detail does not create a business scenario")
        .isEmpty();
    assertThat(view.path("issues").toString())
        .doesNotContain(fixture.propertyRecordKey(), fixture.identityRecordKey());

    JsonNode binding = firstBinding(fixture.referencePayload());
    String relationPath = fixture.relationPath();
    String relationKey =
        sourceRecordKey(
            fixture.referenceTaskRef(), "relations", relationPath, fixture.referenceFingerprint());
    JsonNode relation = objectByKey(catalog.path("relations"), relationKey);
    assertThat(relation).isNotNull();
    assertThat(relation.path("carrier"))
        .isEqualTo(binding.path("relation").path("carrier"));
    assertThat(relation.path("cardinality"))
        .isEqualTo(binding.path("relation").path("cardinality"));
    assertThat(relation.path("reference")).isEqualTo(binding.path("reference"));
    assertThat(relation.path("handoff")).isEqualTo(binding.path("handoff"));

    String html = new OntologyCatalogRenderer().htmlFreshCandidateView(view);
    JsonNode browserData = embeddedData(html);
    JsonNode browserOwner = objectByKey(browserData.path("objects"), fixture.ownerKey());
    assertThat(browserOwner).isNotNull();
    ObjectNode safeLocator = fixture.ownerLocator().deepCopy();
    safeLocator.remove("evidence");
    assertThat(browserOwner.path("instanceLocator")).isEqualTo(safeLocator);
    assertThat(browserOwner.path("instanceLocator").findValues("evidence")).isEmpty();
    JsonNode browserRelation = objectByKey(browserData.path("relations"), relationKey);
    assertThat(browserRelation).isNotNull();
    assertThat(browserRelation.path("carrier"))
        .isEqualTo(binding.path("relation").path("carrier"));
    assertThat(browserRelation.path("cardinality"))
        .isEqualTo(binding.path("relation").path("cardinality"));
    assertPublicReferenceFields(binding.path("reference"), browserRelation.path("reference"));
    assertPublicHandoffFields(binding.path("handoff"), browserRelation.path("handoff"));
    assertThat(browserRelation.findValues("evidence")).isEmpty();
    assertThat(browserRelation.findValues("sourceEvidence")).isEmpty();
    assertThat(html)
        .contains("来源引用", "承接", "关系基数")
        .contains(binding.path("relation").path("carrier").path("value").path("expression").asText())
        .contains(binding.path("relation").path("cardinality").path("from").path("scope").asText());
  }

  private static void assertPublicReferenceFields(JsonNode source, JsonNode browser) {
    assertThat(browser.path("state")).isEqualTo(source.path("state"));
    assertThat(browser.path("fieldPath")).isEqualTo(source.path("fieldPath"));
    if (source.at("/fieldPath/value/expression").isMissingNode()) {
      assertThat(browser.at("/fieldPath/value/expression").isMissingNode()).isTrue();
    } else {
      assertThat(browser.at("/fieldPath/value/expression"))
          .isEqualTo(source.at("/fieldPath/value/expression"));
    }
    assertThat(browser.path("targetIdentity").path("state"))
        .isEqualTo(source.path("targetIdentity").path("state"));
    assertThat(browser.path("guard").path("state"))
        .isEqualTo(source.path("guard").path("state"));
    for (String stage : List.of("selection", "assignment", "request", "javaBinding")) {
      assertThat(browser.path(stage).path("state"))
          .as("public reference %s state is preserved", stage)
          .isEqualTo(source.path(stage).path("state"));
      assertThat(browser.path(stage).path("meaning"))
          .as("public reference %s meaning is preserved", stage)
          .isEqualTo(source.path(stage).path("meaning"));
    }
  }

  private static void assertPublicHandoffFields(JsonNode source, JsonNode browser) {
    assertThat(browser.path("state")).isEqualTo(source.path("state"));
    for (String field : List.of("sourceContribution", "currentUse", "businessOutcome")) {
      assertThat(browser.path(field).path("state"))
          .as("public handoff %s state is preserved", field)
          .isEqualTo(source.path(field).path("state"));
      assertThat(browser.path(field).path("reason"))
          .as("public handoff %s reason is preserved", field)
          .isEqualTo(source.path(field).path("reason"));
    }
  }

  private static ReferenceFixture referenceFixture() throws Exception {
    Class<?> relationTest =
        Class.forName(
            "org.sourceanalysis.app.analysis.interpretation.ontology.OntologyScopedRelationRequestTest");
    Object referenceCase = invokeStatic(relationTest, "multipleConcreteDefinitionsCase");
    Object prepared =
        invokeStatic(
            relationTest,
            "prepareScopedRelationUse",
            new Class<?>[] {referenceCase.getClass()},
            referenceCase);
    Object packet = invoke(prepared, "packet");
    Object task = invoke(packet, "task");
    String referenceTaskRef = (String) invoke(task, "taskRef");
    ObjectNode referenceSourceMap = (ObjectNode) invoke(packet, "sourceMap");

    Class<?> validationTest =
        Class.forName(
            "org.sourceanalysis.app.analysis.interpretation.ontology.OntologyScopedReferenceValidationTest");
    ObjectNode rawReference =
        (ObjectNode) invokeStatic(
            validationTest,
            "sourceResponse",
            new Class<?>[] {prepared.getClass()},
            prepared);
    OntologyUseResponse parsedReference =
        (OntologyUseResponse)
            invokeStatic(
                validationTest,
                "parseV2",
                new Class<?>[] {prepared.getClass(), ObjectNode.class},
                prepared,
                rawReference);
    ObjectNode referencePayload = parsedReference.toJson();

    String detailKey = detailKeyWithFixedOwnedIdentityAndProperty(referencePayload);
    JsonNode ownerAddress = referenceSourceMap.path("useFirstEntityCatalog").path(detailKey);
    assertThat(ownerAddress.path("taskRef").asText()).isNotBlank();
    assertThat(ownerAddress.path("category").asText()).isEqualTo("entities");
    assertThat(ownerAddress.path("path").asText()).startsWith("/ontology/entities/");
    String ownerTaskRef = ownerAddress.path("taskRef").asText();
    String ownerPath = ownerAddress.path("path").asText();

    Object prerequisites = invoke(referenceCase, "prerequisites");
    @SuppressWarnings("unchecked")
    List<Object> snapshots = (List<Object>) invoke(prerequisites, "snapshots");
    List<ObjectNode> outcomes = new ArrayList<>();
    LinkedHashSet<String> taskRefs = new LinkedHashSet<>();
    String ownerName = null;
    String ownerResponsibility = null;
    String decoyPath = null;
    ObjectNode ownerLocator = null;
    for (Object snapshot : snapshots) {
      String taskRef = (String) invoke(snapshot, "taskRef");
      OntologyUseKind kind = (OntologyUseKind) invoke(snapshot, "kind");
      OntologyUseResponse sourceResponse =
          (OntologyUseResponse) invoke(snapshot, "response");
      ObjectNode payload = sourceResponse.toJson();
      if (ownerTaskRef.equals(taskRef)) {
        JsonNode rawOwner = payload.at(ownerPath);
        assertThat(rawOwner.isObject()).isTrue();
        ownerName = rawOwner.path("businessName").asText();
        ownerResponsibility = rawOwner.path("responsibility").asText();
        ownerLocator = (ObjectNode) rawOwner.path("instanceLocator").deepCopy();
        ArrayNode entities = (ArrayNode) payload.at("/ontology/entities");
        int decoyIndex = entities.size();
        ObjectNode decoy = ((ObjectNode) rawOwner).deepCopy();
        decoy.put("responsibility", "same-name decoy at a different LOCAL address");
        entities.add(decoy);
        decoyPath = "/ontology/entities/" + decoyIndex;
      }
      List<OntologyRecordRef> directory =
          OntologyUsePrerequisites.completeRecordDirectory(taskRef, kind, payload);
      outcomes.add(syntheticOutcome(taskRef, kind, payload, directory));
      taskRefs.add(taskRef);
    }
    assertThat(ownerName).isNotBlank();
    assertThat(ownerResponsibility).isNotBlank();
    assertThat(decoyPath).isNotBlank();

    List<OntologyRecordRef> referenceDirectory =
        OntologyUsePrerequisites.completeRecordDirectory(
            referenceTaskRef, OntologyUseKind.REFERENCE, referencePayload);
    outcomes.add(
        syntheticOutcome(
            referenceTaskRef,
            OntologyUseKind.REFERENCE,
            referencePayload,
            referenceDirectory));
    taskRefs.add(referenceTaskRef);

    ObjectNode first = fixtureJson("canonical-base.json");
    first.putArray("records");
    ObjectNode aggregateSourceMap = JSON.createObjectNode();
    aggregateSourceMap.set("sourceBasis", first.path("sourceBasis").deepCopy());
    aggregateSourceMap.put("inputOrigin", "CANONICAL_PUBLICATION");
    aggregateSourceMap.put("checkpointRef", "ontology-checkpoint/fresh-reference-owner-test");
    ArrayNode mapRecordKeys = aggregateSourceMap.putArray("recordKeys");
    taskRefs.forEach(mapRecordKeys::add);
    OntologyRefinementInput synthetic =
        OntologyRefinementInput.readCanonicalWire(
            first,
            outcomes,
            aggregateSourceMap,
            new OntologyRefinementInput.Scope(
                "fresh-reference-owner-scope", List.copyOf(taskRefs)),
            new OntologyRefinementInput.Budget("fresh-reference-owner-plan", 1, 1, 0));
    ObjectNode wire = synthetic.toJson();
    String referenceSourceMapRef = "canonical-outcome:" + referenceTaskRef;
    ObjectNode referenceMapRow = JSON.createObjectNode().put("ref", referenceSourceMapRef);
    referenceMapRow.set("value", referenceSourceMap.deepCopy());
    ((ArrayNode) wire.path("sourceMaps")).add(referenceMapRow);

    String ownerFingerprint = null;
    String referenceFingerprint = null;
    for (JsonNode recordNode : wire.path("records")) {
      ObjectNode record = (ObjectNode) recordNode;
      String taskRef = record.path("taskRef").asText();
      String fingerprint = sha256(CANONICAL.encodeCanonical(record.path("payload")).copyToByteArray());
      record.put("responseFingerprint", fingerprint);
      for (JsonNode keyNode : record.path("recordKeys")) {
        ((ObjectNode) keyNode).put("responseFingerprint", fingerprint);
      }
      if (ownerTaskRef.equals(taskRef)) ownerFingerprint = fingerprint;
      if (referenceTaskRef.equals(taskRef)) {
        referenceFingerprint = fingerprint;
        ((ArrayNode) record.path("sourceMapRefs")).removeAll().add(referenceSourceMapRef);
      }
    }
    OntologyRefinementInput input = OntologyRefinementInput.reopen(wire);
    String ownerKey = sourceRecordKey(ownerTaskRef, "entities", ownerPath, ownerFingerprint);
    String decoyKey = sourceRecordKey(ownerTaskRef, "entities", decoyPath, ownerFingerprint);
    String detailBase = "/entityDetails/" + pointerToken(detailKey);
    String propertyRecordKey =
        sourceRecordKey(
            referenceTaskRef,
            "properties",
            detailBase + "/properties/0",
            referenceFingerprint);
    String identityRecordKey =
        sourceRecordKey(
            referenceTaskRef,
            "identities",
            detailBase + "/identities/0",
            referenceFingerprint);
    JsonNode detail = referencePayload.path("entityDetails").path(detailKey);
    String firstSceneKey = firstFieldName(referencePayload.path("comparisons"));
    String relationPath =
        "/comparisons/" + pointerToken(firstSceneKey) + "/bindings/0/relation";
    return new ReferenceFixture(
        input,
        ownerKey,
        decoyKey,
        ownerName,
        ownerResponsibility,
        ownerLocator,
        detail.path("properties").path(0).path("businessName").asText(),
        detail.path("identities").path(0).path("identityKind").asText(),
        propertyRecordKey,
        identityRecordKey,
        referenceTaskRef,
        referencePayload,
        referenceFingerprint,
        relationPath);
  }

  private static ObjectNode syntheticOutcome(
      String taskRef,
      OntologyUseKind kind,
      ObjectNode payload,
      List<OntologyRecordRef> directory) {
    ObjectNode outcome = JSON.createObjectNode();
    outcome.put("schemaVersion", "ontology-use-published-outcome-v1");
    outcome.put("fixtureKind", "SYNTHETIC_VERIFIED_TYPED_PROJECTION");
    outcome.put("inputOrigin", "CANONICAL_PUBLICATION");
    outcome.put("taskRef", taskRef);
    outcome.put("kind", kind.name());
    outcome.put("status", "SUCCEEDED");
    ArrayNode recordKeys = outcome.putArray("recordKeys");
    directory.forEach(reference -> recordKeys.add(reference.toJson()));
    outcome.putObject("legacyValidation")
        .put("contractComplete", true)
        .put("validReferences", true)
        .put("admissionState", "WITHHELD");
    outcome.set("payload", payload.deepCopy());
    return outcome;
  }

  private static String detailKeyWithFixedOwnedIdentityAndProperty(ObjectNode response) {
    var fields = response.path("entityDetails").fields();
    while (fields.hasNext()) {
      var entry = fields.next();
      if (entry.getValue().path("identities").isArray()
          && !entry.getValue().path("identities").isEmpty()
          && entry.getValue().path("properties").isArray()
          && !entry.getValue().path("properties").isEmpty()) {
        return entry.getKey();
      }
    }
    throw new AssertionError("schema-valid REFERENCE fixture has no identity/property fixedOwned detail");
  }

  private static JsonNode firstBinding(ObjectNode response) {
    String sceneKey = firstFieldName(response.path("comparisons"));
    return response.path("comparisons").path(sceneKey).path("bindings").get(0);
  }

  private static String firstFieldName(JsonNode object) {
    var fields = object.fieldNames();
    if (!fields.hasNext()) throw new AssertionError("expected a fixed REFERENCE scene");
    return fields.next();
  }

  private static JsonNode embeddedData(String html) throws Exception {
    String opening = "<script id=\"business-view-data\" type=\"application/json\">";
    int start = html.indexOf(opening);
    if (start < 0) throw new AssertionError("business-view-data script is missing");
    start += opening.length();
    int end = html.indexOf("</script>", start);
    if (end < start) throw new AssertionError("business-view-data script is unterminated");
    return JSON.readTree(html.substring(start, end));
  }

  private static ObjectNode fixtureJson(String name) throws Exception {
    try (InputStream input =
        OntologyFreshReferenceOwnerProjectionTest.class.getResourceAsStream(
            "/refinement-v1/" + name)) {
      if (input == null) throw new IllegalStateException("missing neutral fixture " + name);
      return (ObjectNode) JSON.readTree(input);
    }
  }

  private static ObjectNode objectByKey(JsonNode objects, String key) {
    for (JsonNode object : objects) {
      if (key.equals(object.path("key").asText())) return (ObjectNode) object;
    }
    return null;
  }

  private static String sourceRecordKey(
      String taskRef, String category, String path, String responseFingerprint) {
    ObjectNode identity =
        JSON.createObjectNode()
            .put("sourceKind", "CURRENT_CANONICAL_RECORD_V1")
            .put("taskRef", taskRef)
            .put("category", category)
            .put("path", path)
            .put("responseFingerprint", responseFingerprint);
    return "raw-record-v1-" + sha256(CANONICAL.encodeCanonical(identity).copyToByteArray());
  }

  private static String pointerToken(String value) {
    return value.replace("~", "~0").replace("/", "~1");
  }

  private static String sha256(byte[] bytes) {
    try {
      return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
    } catch (java.security.NoSuchAlgorithmException unavailable) {
      throw new AssertionError(unavailable);
    }
  }

  private static Object invokeStatic(Class<?> type, String methodName) throws Exception {
    return invokeStatic(type, methodName, new Class<?>[0]);
  }

  private static Object invokeStatic(
      Class<?> type, String methodName, Class<?>[] parameterTypes, Object... arguments)
      throws Exception {
    Method method = type.getDeclaredMethod(methodName, parameterTypes);
    method.setAccessible(true);
    return invokeMethod(method, null, arguments);
  }

  private static Object invoke(Object receiver, String methodName) throws Exception {
    Method method = receiver.getClass().getDeclaredMethod(methodName);
    method.setAccessible(true);
    return invokeMethod(method, receiver);
  }

  private static Object invokeMethod(Method method, Object receiver, Object... arguments)
      throws Exception {
    try {
      return method.invoke(receiver, arguments);
    } catch (InvocationTargetException failure) {
      Throwable cause = failure.getCause();
      if (cause instanceof Exception exception) throw exception;
      if (cause instanceof Error error) throw error;
      throw new AssertionError(cause);
    }
  }

  private record ReferenceFixture(
      OntologyRefinementInput input,
      String ownerKey,
      String decoyKey,
      String ownerName,
      String ownerResponsibility,
      ObjectNode ownerLocator,
      String propertyName,
      String identityKind,
      String propertyRecordKey,
      String identityRecordKey,
      String referenceTaskRef,
      ObjectNode referencePayload,
      String referenceFingerprint,
      String relationPath) {}
}
