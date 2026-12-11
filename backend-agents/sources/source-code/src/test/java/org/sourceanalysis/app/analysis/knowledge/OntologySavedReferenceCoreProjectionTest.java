package org.sourceanalysis.app.analysis.knowledge;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Pure derivation contract only; authority comes from openSavedReferenceCore and is not tested here. */
class OntologySavedReferenceCoreProjectionTest {
  private static final JsonNodeFactory N = JsonNodeFactory.instance;
  private static final List<String> EXCLUDED =
      List.of("actions", "cardinality", "conditions", "lifecycle", "optionality", "results", "wholeRecord");
  private static final String TARGET = "record:target";
  private static final String SCOPE = "scope:use";
  private static final String HOLDER_PATH = "/ontology/entities/0";
  private static final String TARGET_PATH = "/ontology/entities/1";
  private static final String HOLDER_DEFINITION_PATH =
      "/evidenceMaterial/taskPrerequisites/0/response/ontology/entities/0";
  private static final String TARGET_DEFINITION_PATH =
      "/evidenceMaterial/taskPrerequisites/0/response/ontology/entities/1";

  @Test
  void derivesOnlyTheSameScopeTwoRoleCoreAndKeepsKnownOneAsCandidate() {
    Fixture f = fixture();

    ObjectNode projected = project(f, f.acceptance());

    assertThat(projected.path("schemaVersion").asText()).isEqualTo("ontology-saved-reference-core-view");
    JsonNode core = projected.path("acceptedReferenceCores").get(0);
    assertThat(projected.path("acceptedReferenceCores")).hasSize(1);
    assertThat(core.path("targetRecordRef").asText()).isEqualTo(TARGET);
    assertThat(core.path("scopeRef").asText()).isEqualTo(SCOPE);
    assertThat(core.path("relationKind").asText()).isEqualTo("REFERENCE");
    assertThat(core.path("fieldHolderRef")).isEqualTo(nativeEntityRef("definition-task", HOLDER_PATH));
    assertThat(core.path("referencedEntityRef")).isEqualTo(nativeEntityRef("definition-task", TARGET_PATH));
    assertThat(core.path("carrier")).isEqualTo(f.before().path("carrier"));
    assertThat(core.path("direction").asText()).isEqualTo("FIELD_HOLDER_TO_REFERENCED");
    assertThat(core.has("cardinality")).isFalse();
    assertThat(core.path("coreSha256").asText()).isEqualTo(hash(coreBody(f)));
    assertThat(core.path("adoptionState").asText()).isEqualTo("ADOPTED");
    assertThat(core.path("cardinalityState").asText()).isEqualTo("NOT_ADOPTED");

    JsonNode quantity = projected.path("candidateSourceIndex").get(0);
    assertThat(projected.path("candidateSourceIndex")).hasSize(1);
    assertThat(quantity.path("targetRecordRef").asText()).isEqualTo(TARGET);
    assertThat(quantity.path("currentValueSha256").asText()).isEqualTo(hash(f.before()));
    assertThat(quantity.path("candidateAfterSha256").asText()).isEqualTo(hash(f.after()));
    assertThat(quantity.path("cardinalityState").asText()).isEqualTo("NOT_ADOPTED");
    assertThat(quantity.path("cardinalityReviewState").asText()).isEqualTo("SCOPE_UNRESOLVED");
    assertThat(quantity.path("cardinalitySources")).isEqualTo(cardinalitySources(f));

    assertThat(projected.path("recordPool")).isEqualTo(f.parentView().path("recordPool"));
    assertThat(projected.path("effectiveMembership")).isEqualTo(f.parentView().path("effectiveMembership"));
    assertThat(projected.path("candidateMembership")).isEqualTo(f.parentView().path("candidateMembership"));
    assertThat(membershipRefs(projected.path("effectiveMembership"))).doesNotContain(TARGET);
    assertThat(membershipRefs(projected.path("effectiveMembership"))).containsExactly("record:sibling");
    assertThat(membershipRefs(projected.path("candidateMembership"))).containsExactly(TARGET);
    assertThat(projected.path("recordPool").get(0).at("/value/cardinality"))
        .isEqualTo(f.before().path("cardinality"));
  }

  @Test
  void aMissingFiniteAcceptanceCannotProduceAnAdoptedCore() {
    Fixture f = fixture();

    assertThatThrownBy(() -> project(f, null))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("SCOPED_ACCEPTANCE_REQUIRED");
  }

  @Test
  void targetAlreadyPublishedAsAWholeEffectiveRelationIsRejectedWithoutDemotion() {
    Fixture f = fixture();
    ((ArrayNode) f.parentView().path("effectiveMembership")).addObject()
        .put("recordRef", TARGET).put("revisionSha256", hash(f.before()));

    assertThatThrownBy(() -> project(f, f.acceptance()))
        .isInstanceOf(IllegalArgumentException.class);
  }

  @Test
  void finiteAcceptanceCannotSupplyItsOwnEndpointOrDirection() {
    Fixture f = fixture();
    ObjectNode forged = f.acceptance();
    forged.put("fieldHolderRef", "entity:unreviewed");
    forged.put("direction", "REFERENCED_TO_FIELD_HOLDER");

    assertThatThrownBy(() -> project(f, forged))
        .isInstanceOf(IllegalArgumentException.class);
  }

  @Test
  void alteredCheckDiffCannotAuthorizeADifferentCandidateAfterimage() {
    Fixture f = fixture();
    ObjectNode changedCheck = f.checkRequest().deepCopy();
    ((ObjectNode) changedCheck.at("/input/actualProposal/actualDiff")).remove("/toEntityRef");

    assertThatThrownBy(() -> OntologyReviewedComposition.projectSavedReferenceCore(
        f.parentView(), f.correctRequest(), f.correctResponse(), changedCheck, f.checkResponse(), f.acceptance()))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("SAVED_REFERENCE_AFTERIMAGE");
  }

  @Test
  void acceptanceDigestMustMatchTheReconstructedCore() {
    Fixture f = fixture();
    ObjectNode wrongCoreDigest = f.acceptance();
    wrongCoreDigest.put("coreSha256", "0".repeat(64));

    assertThatThrownBy(() -> project(f, wrongCoreDigest))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("SCOPED_ACCEPTANCE_DRIFT");
  }

  private static ObjectNode project(Fixture f, ObjectNode acceptance) {
    return OntologyReviewedComposition.projectSavedReferenceCore(
        f.parentView(), f.correctRequest(), f.correctResponse(), f.checkRequest(), f.checkResponse(), acceptance);
  }

  private static Fixture fixture() {
    ObjectNode before = N.objectNode()
        .put("businessName", "Receipt references supplier")
        .put("meaning", "Receipt points to a supplier through its source field")
        .put("relationKind", "REFERENCE");
    before.set("fromEntityRef", nativeEntityRef("original-task", "/ontology/entities/0"));
    before.set("toEntityRef", nativeEntityRef("original-task", "/ontology/entities/2"));
    ObjectNode carrier = N.objectNode().put("state", "KNOWN");
    carrier.putObject("value").put("expression", "link_number");
    carrier.with("value").putObject("context").put("scopeExpression", "purchase_receipt")
        .put("sourceRef", "source:header");
    before.set("carrier", carrier);
    ObjectNode originalCardinality = N.objectNode();
    originalCardinality.set("from", cardinalityFor("UNKNOWN", null, "Receipt"));
    originalCardinality.set("to", cardinalityFor("UNKNOWN", null, "Supplier"));
    before.set("cardinality", originalCardinality);
    before.putArray("limitations");
    ObjectNode cardinalityByRole = N.objectNode();
    ObjectNode holderCardinality = cardinalityByRole.putObject("holder");
    holderCardinality.putObject("minimum").put("state", "KNOWN").put("value", 0)
        .put("reason", "A receipt may have no referenced order in this bounded fixture.");
    holderCardinality.putObject("maximum").put("state", "KNOWN").put("value", 1)
        .put("reason", "One source field names at most one order.");
    ObjectNode referencedCardinality = cardinalityByRole.putObject("referenced");
    referencedCardinality.putObject("minimum").put("state", "KNOWN").put("value", 0)
        .put("reason", "An order may have no receipt in this bounded fixture.");
    referencedCardinality.putObject("maximum").put("state", "KNOWN").put("value", 1)
        .put("reason", "One bounded source field points to at most one order.");
    ObjectNode material = evidenceMaterial();
    ObjectNode correctRequest = request("correct-task", before, material);
    ObjectNode correctResponse = N.objectNode()
        .put("schemaVersion", "field-reference-role-correction-experiment")
        .put("taskRef", "correct-task")
        .put("decision", "PROPOSE_REPAIR");
    correctResponse.putObject("roles")
        .put("fieldHolderKey", "holder")
        .put("referencedEntityKey", "target");
    correctResponse.set("cardinalityByRole", cardinalityByRole);
    correctResponse.putArray("businessUnknowns");
    correctResponse.put("reason", "The bounded roles identify one source field direction.");

    ObjectNode after = trialAfter(before, correctResponse, material);

    ObjectNode checkRequest = request("check-task", before, material.deepCopy());
    ObjectNode actualProposal = checkRequest.with("input").putObject("actualProposal");
    actualProposal.set("roleAnswer", correctResponse.deepCopy());
    actualProposal.set("currentAfterValue", after.deepCopy());
    actualProposal.put("beforeSha256", hash(before));
    actualProposal.put("afterSha256", hash(after));
    ObjectNode diff = actualProposal.putObject("actualDiff");
    for (var fields = after.fieldNames(); fields.hasNext();) {
      String field = fields.next();
      if (!before.path(field).equals(after.path(field))) {
        ObjectNode change = diff.putObject("/" + field);
        change.set("before", before.path(field).deepCopy());
        change.set("after", after.path(field).deepCopy());
      }
    }
    ObjectNode checkResponse = N.objectNode()
        .put("schemaVersion", "field-reference-role-correction-check-experiment")
        .put("taskRef", "check-task")
        .put("decision", "ACCEPT");

    ObjectNode parentView = parentView(before);
    Fixture fixture = new Fixture(parentView, correctRequest, correctResponse, checkRequest,
        checkResponse, before, after, cardinalityByRole, null);
    return fixture.withAcceptance(acceptance(fixture));
  }

  private static ObjectNode request(String taskRef, ObjectNode before, ObjectNode evidenceMaterial) {
    ObjectNode input = N.objectNode().put("taskRef", taskRef).put("scopeRef", SCOPE);
    input.putArray("records").addObject()
        .put("recordRef", TARGET).put("category", "relations").set("value", before.deepCopy());
    input.set("evidenceMaterial", evidenceMaterial.deepCopy());
    input.set("providedEvidence", evidenceMaterial.path("entityCatalog").deepCopy());
    ObjectNode correctionTask = input.putObject("correctionTask")
        .put("factKind", "FIELD_REFERENCE")
        .put("targetRef", TARGET)
        .put("currentValueSha256", hash(before))
        .put("carrierPath", "/records/0/value/carrier");
    correctionTask.putObject("roleRule").put("from", "FIELD_HOLDER").put("to", "REFERENCED_OBJECT");
    ObjectNode choices = correctionTask.putObject("entityChoices");
    choices.set("holder", entityChoice("Receipt", HOLDER_DEFINITION_PATH, "CURRENT"));
    choices.set("target", entityChoice("Order", TARGET_DEFINITION_PATH, "PARTICIPANT"));
    ObjectNode request = N.objectNode().put("schemaVersion", "field-reference-role-correction-request");
    request.set("input", input);
    return request;
  }

  private static ObjectNode evidenceMaterial() {
    ObjectNode material = N.objectNode();
    ObjectNode catalog = material.putObject("entityCatalog");
    catalog.set("holder", entityChoice("Receipt", HOLDER_DEFINITION_PATH, "CURRENT"));
    catalog.set("target", entityChoice("Order", TARGET_DEFINITION_PATH, "PARTICIPANT"));
    ArrayNode prerequisites = material.putArray("taskPrerequisites");
    ObjectNode definitionTask = prerequisites.addObject().put("taskRef", "definition-task");
    ArrayNode entities = definitionTask.putObject("response").putObject("ontology").putArray("entities");
    entities.addObject().put("businessName", "Receipt").put("meaning", "A received goods header");
    entities.addObject().put("businessName", "Order").put("meaning", "A purchase order header");
    return material;
  }

  private static ObjectNode entityChoice(String name, String definitionPath, String role) {
    return N.objectNode().put("businessName", name).put("definitionPath", definitionPath).put("role", role);
  }

  private static ObjectNode cardinalityFor(String state, ObjectNode roleBounds, String scopeName) {
    ObjectNode cardinality = N.objectNode();
    if (roleBounds == null) {
      cardinality.putObject("minimum").put("state", state).putNull("value")
          .put("reason", "No bounded baseline value");
      cardinality.putObject("maximum").put("state", state).putNull("value")
          .put("reason", "No bounded baseline value");
    } else {
      cardinality.set("minimum", roleBounds.path("minimum").deepCopy());
      cardinality.set("maximum", roleBounds.path("maximum").deepCopy());
    }
    cardinality.put("scope", scopeName);
    return cardinality;
  }

  private static ObjectNode parentView(ObjectNode targetBefore) {
    ObjectNode parent = N.objectNode().put("schemaVersion", "ontology-issue-guided-business-view");
    ObjectNode target = parent.putArray("recordPool").addObject()
        .put("recordRef", TARGET).put("revisionSha256", hash(targetBefore));
    ArrayNode nativeFields = target.putArray("nativeFieldNames");
    targetBefore.fieldNames().forEachRemaining(nativeFields::add);
    target.set("value", targetBefore.deepCopy());
    ObjectNode sibling = N.objectNode().put("id", "record:sibling").put("kind", "relations")
        .put("fromEntityRef", "entity:vendor").put("toEntityRef", "entity:payment");
    sibling.putObject("carrier").put("expression", "vendor_id");
    ObjectNode siblingRow = parent.withArray("recordPool").addObject()
        .put("recordRef", "record:sibling").put("revisionSha256", hash(sibling));
    siblingRow.putArray("nativeFieldNames").add("fromEntityRef").add("toEntityRef").add("carrier");
    siblingRow.set("value", sibling);
    parent.putArray("effectiveMembership").addObject()
        .put("recordRef", "record:sibling").put("revisionSha256", hash(sibling));
    parent.putArray("candidateMembership").addObject()
        .put("recordRef", TARGET).put("revisionSha256", hash(targetBefore));
    return parent;
  }

  private static ObjectNode acceptance(Fixture f) {
    ObjectNode acceptance = N.objectNode()
        .put("schemaVersion", "ontology-saved-reference-core-acceptance")
        .put("selection", "FIELD_REFERENCE_CORE")
        .put("targetRecordRef", TARGET)
        .put("parentCatalogSha256", "b".repeat(64))
        .put("currentValueSha256", hash(f.before()))
        .put("candidateAfterSha256", hash(f.after()))
        .put("coreSha256", hash(coreBody(f)))
        .put("correctRequestSha256", hash(f.correctRequest()))
        .put("checkRequestSha256", hash(f.checkRequest()))
        .put("author", "Codex delegated operator")
        .put("acceptedAt", "2026-11-12T12:00:00Z")
        .put("authorizationRef", "user-authorization:" + "c".repeat(64));
    acceptance.set("excludedFacets", strings(EXCLUDED));
    return acceptance;
  }

  private static ObjectNode coreBody(Fixture f) {
    ObjectNode core = N.objectNode()
        .put("targetRecordRef", TARGET)
        .put("scopeRef", SCOPE)
        .put("relationKind", "REFERENCE");
    core.set("fieldHolderRef", nativeEntityRef("definition-task", HOLDER_PATH));
    core.set("referencedEntityRef", nativeEntityRef("definition-task", TARGET_PATH));
    core.set("carrier", f.before().path("carrier").deepCopy());
    core.put("direction", "FIELD_HOLDER_TO_REFERENCED");
    return core;
  }

  private static ObjectNode nativeEntityRef(String taskRef, String path) {
    return N.objectNode().put("taskRef", taskRef).put("category", "entities").put("path", path);
  }

  private static ObjectNode trialAfter(ObjectNode before, ObjectNode roleAnswer, ObjectNode material) {
    String holderKey = roleAnswer.at("/roles/fieldHolderKey").asText();
    String targetKey = roleAnswer.at("/roles/referencedEntityKey").asText();
    String holderName = material.at("/entityCatalog/" + holderKey + "/businessName").asText();
    String targetName = material.at("/entityCatalog/" + targetKey + "/businessName").asText();
    String carrier = before.at("/carrier/value/expression").asText();
    ObjectNode after = before.deepCopy()
        .put("businessName", holderName + "引用" + targetName)
        .put("meaning", holderName + "通过" + carrier + "引用" + targetName);
    after.set("fromEntityRef", selectedEntityRef(material, holderKey));
    after.set("toEntityRef", selectedEntityRef(material, targetKey));
    ObjectNode roleCardinality = (ObjectNode) roleAnswer.path("cardinalityByRole");
    ObjectNode cardinality = N.objectNode();
    cardinality.set("from", cardinalityFor("KNOWN", (ObjectNode) roleCardinality.path("holder"), holderName));
    cardinality.set("to", cardinalityFor("KNOWN", (ObjectNode) roleCardinality.path("referenced"), targetName));
    after.set("cardinality", cardinality);
    after.set("limitations", roleAnswer.path("businessUnknowns").deepCopy());
    return after;
  }

  private static ObjectNode selectedEntityRef(ObjectNode material, String roleKey) {
    String[] path = material.at("/entityCatalog/" + roleKey + "/definitionPath").asText().split("/");
    int prerequisiteIndex = Integer.parseInt(path[3]);
    String taskRef = material.path("taskPrerequisites").get(prerequisiteIndex).path("taskRef").asText();
    return nativeEntityRef(taskRef, "/" + path[5] + "/" + path[6] + "/" + path[7]);
  }

  private static ArrayNode cardinalitySources(Fixture f) {
    ArrayNode sources = N.arrayNode();
    sources.addObject().put("origin", "CURRENT").put("pointer", "/input/records/0/value/cardinality")
        .put("sha256", hash(f.before().path("cardinality")));
    sources.addObject().put("origin", "CORRECT_RESPONSE").put("pointer", "/cardinalityByRole")
        .put("sha256", hash(f.cardinalityByRole()));
    sources.addObject().put("origin", "CHECK_REQUEST").put("pointer", "/input/actualProposal/currentAfterValue/cardinality")
        .put("sha256", hash(f.after().path("cardinality")));
    return sources;
  }

  private static ArrayNode strings(List<String> values) {
    ArrayNode array = N.arrayNode();
    values.forEach(array::add);
    return array;
  }

  private static List<String> membershipRefs(JsonNode membership) {
    java.util.ArrayList<String> refs = new java.util.ArrayList<>();
    membership.forEach(row -> refs.add(row.path("recordRef").asText()));
    return refs;
  }

  private static String hash(JsonNode value) {
    byte[] bytes = new org.sourceanalysis.app.artifact.CanonicalJsonCodec()
        .encodeCanonical(value).copyToByteArray();
    try {
      return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
    } catch (NoSuchAlgorithmException impossible) {
      throw new AssertionError(impossible);
    }
  }

  private record Fixture(ObjectNode parentView, ObjectNode correctRequest, ObjectNode correctResponse,
      ObjectNode checkRequest, ObjectNode checkResponse, ObjectNode before, ObjectNode after,
      ObjectNode cardinalityByRole, ObjectNode accepted) {
    private Fixture withAcceptance(ObjectNode value) {
      return new Fixture(parentView, correctRequest, correctResponse, checkRequest, checkResponse,
          before, after, cardinalityByRole, value);
    }
    private ObjectNode acceptance() { return accepted.deepCopy(); }
  }
}
