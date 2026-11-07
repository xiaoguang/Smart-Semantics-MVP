package org.sourceanalysis.app.analysis.knowledge;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.fasterxml.jackson.databind.JsonNode;
import java.util.List;
import java.lang.reflect.InvocationTargetException;
import org.junit.jupiter.api.Test;
import org.sourceanalysis.app.artifact.CanonicalJsonCodec;

class OntologyScopedLiveMaterialV2Test {
  private static final CanonicalJsonCodec JSON = new CanonicalJsonCodec();
  private static final String TARGET = "record:device";
  private static final String OTHER = "record:other";
  private static final String QUESTION = "question:device-meaning";

  @Test
  void v2KeepsValidSiblingsAndReportsKnownReferencesOutsideTheQuestion() {
    ObjectNode input = input();
    var prepared = OntologyRefinementMaterial.prepareScopedLive("READ", input, binding());
    ObjectNode response = response();
    ArrayNode items = (ArrayNode) response.path("questionAnswers").path(QUESTION).path("items");
    add(items, statement("RECORD_FIELD").put("field", "meaning").put("value", "Meaning"));
    ObjectNode boundary = statement("OBJECT_BOUNDARY").put("decision", "PART_WHOLE");
    boundary.putArray("relatedObjectRefs").add(OTHER);
    boundary.put("partRef", OTHER).put("wholeRef", TARGET);
    add(items, boundary);
    add(items, statement("RELATION_FACT").put("relationKind", "ASSOCIATION").put("fromRef", TARGET).put("toRef", OTHER));
    ObjectNode facet = statement("RELATION_FACET").put("ownerRelationRef", "relation:accepted").put("facet", "ACTION");
    facet.putArray("operationRefs").add("operation:known");
    facet.putArray("connections");
    add(items, facet);
    ObjectNode display = statement("DISPLAY_SUGGESTION").put("mode", "NEST").put("compositionRef", "relation:composition");
    display.putArray("relatedObjectRefs").add(OTHER);
    add(items, display);

    assertThat(OntologyRefinementMaterial.parseScopedLive(prepared, JSON.encodeCanonical(response))).isEqualTo(response);
    assertThat(OntologyRefinementMaterial.scopedLiveV2Issues(prepared, response)).isEmpty();
    ObjectNode bad = response.deepCopy();
    ((ObjectNode) bad.path("questionAnswers").path(QUESTION).path("items").get(3).path("statement"))
        .putArray("operationRefs").add("operation:other");
    ((ObjectNode) bad.path("questionAnswers").path(QUESTION).path("items").get(1).path("statement"))
        .put("targetRef", OTHER);
    ((ObjectNode) bad.path("questionAnswers").path(QUESTION).path("items").get(4).path("statement"))
        .put("compositionRef", "relation:accepted");
    ObjectNode parsed = OntologyRefinementMaterial.parseScopedLive(prepared, JSON.encodeCanonical(bad));
    ArrayNode issues = OntologyRefinementMaterial.scopedLiveV2Issues(prepared, parsed);
    ArrayNode atoms = OntologyRefinementMaterial.scopedLiveAtoms(parsed);
    assertThat(issues).hasSize(3);
    assertThat(issues.toString()).contains(atoms.get(1).path("atomRef").asText(),
        atoms.get(3).path("atomRef").asText(), atoms.get(4).path("atomRef").asText());
    assertThat(issues.toString()).doesNotContain(atoms.get(0).path("atomRef").asText(),
        atoms.get(2).path("atomRef").asText());
  }

  @Test
  void recognizedButUnpermittedKindAndFieldProducePerAtomIssues() {
    ObjectNode input = input();
    ObjectNode permission = (ObjectNode) input.path("allowedChanges").get(0);
    permission.putArray("statementKinds").add("RECORD_FIELD");
    var prepared = OntologyRefinementMaterial.prepareScopedLive("READ", input, binding());
    ObjectNode response = response();
    ArrayNode items = (ArrayNode) response.path("questionAnswers").path(QUESTION).path("items");
    add(items, statement("RECORD_FIELD").put("field", "name").put("value", "Name"));
    add(items, statement("RELATION_FACT").put("relationKind", "ASSOCIATION").put("fromRef", TARGET).put("toRef", OTHER));
    ObjectNode parsed = OntologyRefinementMaterial.parseScopedLive(prepared, JSON.encodeCanonical(response));
    assertThat(OntologyRefinementMaterial.scopedLiveV2Issues(prepared, parsed).toString())
        .contains("FIELD_NOT_ALLOWED", "STATEMENT_NOT_ALLOWED");
  }

  @Test
  void boundaryRolesAndKnownCitationRangesAreCheckedPerAtom() {
    var prepared = OntologyRefinementMaterial.prepareScopedLive("READ", input(), binding());
    ObjectNode response = response();
    ArrayNode items = (ArrayNode) response.path("questionAnswers").path(QUESTION).path("items");
    ObjectNode boundary = statement("OBJECT_BOUNDARY").put("decision", "PART_WHOLE").put("partRef", TARGET).put("wholeRef", TARGET);
    boundary.putArray("relatedObjectRefs").add(OTHER);
    add(items, boundary);
    ObjectNode field = statement("RECORD_FIELD").put("field", "meaning").put("value", "Meaning");
    ((ObjectNode) field.path("evidence").get(0)).put("endLine", 2);
    add(items, field);
    ObjectNode parsed = OntologyRefinementMaterial.parseScopedLive(prepared, JSON.encodeCanonical(response));
    assertThat(OntologyRefinementMaterial.scopedLiveV2Issues(prepared, parsed).toString())
        .contains("BOUNDARY_ROLES_INVALID", "EVIDENCE_OUTSIDE_UNIT");
  }

  @Test
  void supplementalCitationIsLimitedToItsFrozenQuestionTargetAndOperation() {
    ObjectNode input = input();
    input.withArray("sourceUnits").addObject().put("sourceRef", "source:supplement")
        .put("text", "Supplemental source supports the question.");
    input.withArray("codeUnits").addObject().put("unitRef", "unit:supplement")
        .put("sourceRef", "source:supplement").put("startLine", 1).put("endLine", 1);
    ObjectNode otherPermission = input.withArray("allowedChanges").addObject().put("recordRef", OTHER);
    otherPermission.putArray("fields");
    otherPermission.putArray("statementKinds").add("RELATION_FACET");

    ObjectNode sourceMap = binding();
    ObjectNode grant = sourceMap.putArray("supplementAuthorization").addObject()
        .put("unitRef", "unit:supplement").put("questionRef", QUESTION);
    grant.putArray("targetRefs").add(TARGET);
    grant.putArray("operationRefs").add("operation:known");
    var prepared = OntologyRefinementMaterial.prepareScopedLive("READ", input, sourceMap);

    ObjectNode response = response();
    addFacet((ArrayNode) response.at("/questionAnswers/" + QUESTION + "/items"), TARGET, "operation:known");
    addFacet((ArrayNode) response.at("/questionAnswers/question:other/items"), OTHER, "operation:other");
    for (String questionRef : List.of(QUESTION, "question:other")) {
      for (JsonNode item : response.path("questionAnswers").path(questionRef).path("items")) {
        ((ObjectNode) item.at("/statement/evidence/0")).put("unitRef", "unit:supplement");
      }
    }

    ObjectNode parsed = OntologyRefinementMaterial.parseScopedLive(prepared, JSON.encodeCanonical(response));
    ArrayNode atoms = OntologyRefinementMaterial.scopedLiveAtoms(parsed);
    ArrayNode issues = OntologyRefinementMaterial.scopedLiveV2Issues(prepared, parsed);

    assertThat(issues).hasSize(1);
    assertThat(issues.get(0).path("atomRef").asText()).isEqualTo(atoms.get(1).path("atomRef").asText());
    assertThat(issues.get(0).path("decision").asText()).isEqualTo("REJECT");
    assertThat(issues.get(0).path("problem").asText()).contains("SUPPLEMENT");
  }

  @Test
  void fieldWithoutOperationUsesOnlyAUniqueFrozenQuestionOperation() {
    ObjectNode input = input();
    input.withArray("sourceUnits").addObject().put("sourceRef", "source:supplement").put("text", "One line.");
    input.withArray("codeUnits").addObject().put("unitRef", "unit:supplement").put("sourceRef", "source:supplement")
        .put("startLine", 1).put("endLine", 1);
    ObjectNode map = binding(), grant = map.putArray("supplementAuthorization").addObject()
        .put("unitRef", "unit:supplement").put("questionRef", QUESTION);
    grant.putArray("targetRefs").add(TARGET); grant.putArray("operationRefs").add("operation:known");
    ObjectNode response = response(), field = statement("RECORD_FIELD").put("field", "meaning").put("value", "Meaning");
    ((ObjectNode) field.path("evidence").get(0)).put("unitRef", "unit:supplement");
    add((ArrayNode) response.at("/questionAnswers/" + QUESTION + "/items"),field);
    var prepared = OntologyRefinementMaterial.prepareScopedLive("READ",input,map);
    assertThat(OntologyRefinementMaterial.scopedLiveV2Issues(prepared,response)).isEmpty();
    ((ObjectNode) input.path("questions").get(0)).withArray("operationRefs").add("operation:other");
    var ambiguous = OntologyRefinementMaterial.prepareScopedLive("READ",input,map);
    assertThat(OntologyRefinementMaterial.scopedLiveV2Issues(ambiguous,response).toString()).contains("SUPPLEMENT_NOT_AUTHORIZED");
  }

  @Test
  void checkReportsOutOfRangeKnownCitationOnItsAtomAndRejectsUnknownUnits() throws Exception {
    ObjectNode input = OntologyScopedLiveMaterialTest.input("CHECK");
    input.put("schemaVersion", "scoped-atomic-review-material-v3");
    ((ObjectNode) input.path("actualProposal")).put("schemaVersion", "scoped-atomic-correction-response-v3");
    input.set("atoms", OntologyRefinementMaterial.scopedLiveAtoms((ObjectNode) input.path("actualProposal")));
    ObjectNode map = OntologyScopedLiveMaterialTest.sourceMap("CHECK");
    ((ObjectNode) map.path("scopedReadingTask")).put("protocolVersion", "scoped-live-v2");
    var prepared = OntologyRefinementMaterial.prepareScopedLive("CHECK", input, map);
    String atom = input.path("atoms").get(0).path("atomRef").asText();
    ObjectNode response = OntologyReviewedCompositionTest.N.objectNode().put("schemaVersion", "scoped-atomic-review-response-v3").put("taskRef", "task:synthetic-live-reading");
    ObjectNode review = response.putObject("atomicReviews").putObject(atom).put("decision", "ACCEPT").put("reason", "Supported");
    review.putArray("evidence").addObject().put("unitRef", "unit:device-definition").put("startLine", 1).put("endLine", 2);
    response.putObject("unansweredRequirements").putArray(QUESTION);
    ObjectNode parsed = OntologyRefinementMaterial.parseScopedLive(prepared, JSON.encodeCanonical(response));
    ArrayNode issues;
    try {
      issues = (ArrayNode) OntologyRefinementMaterial.class.getMethod("scopedLiveV2ReviewIssues", OntologyRefinementInput.PreparedRead.class, ObjectNode.class).invoke(null, prepared, parsed);
    } catch (NoSuchMethodException missing) {
      throw new AssertionError("review issue helper missing", missing);
    } catch (InvocationTargetException failure) {
      throw new AssertionError(failure.getCause());
    }
    assertThat(issues).hasSize(1);
    assertThat(issues.get(0).path("atomRef").asText()).isEqualTo(atom);
    assertThat(issues.get(0).path("decision").asText()).isEqualTo("REJECT");
    ObjectNode unknown = response.deepCopy();
    ((ObjectNode) unknown.path("atomicReviews").path(atom).path("evidence").get(0)).put("unitRef", "unit:unknown");
    assertThatThrownBy(() -> OntologyRefinementMaterial.parseScopedLive(prepared, JSON.encodeCanonical(unknown)))
        .isInstanceOf(IllegalArgumentException.class);
  }

  @Test
  void v2StagesUseSeparateMaterialAndResponseVersions() {
    for (String stage : List.of("READ", "CORRECT", "CHECK")) {
      ObjectNode input = OntologyScopedLiveMaterialTest.input(stage);
      input.put("schemaVersion", switch (stage) {
        case "READ" -> "ontology-scoped-relation-material-v3";
        case "CORRECT" -> "scoped-atomic-correction-material-v3";
        default -> "scoped-atomic-review-material-v3";
      });
      if (stage.equals("CHECK")) {
        ((ObjectNode) input.path("actualProposal")).put("schemaVersion", "scoped-atomic-correction-response-v3");
        input.set("atoms", OntologyRefinementMaterial.scopedLiveAtoms((ObjectNode) input.path("actualProposal")));
      }
      ObjectNode map = OntologyScopedLiveMaterialTest.sourceMap(stage);
      ((ObjectNode) map.path("scopedReadingTask")).put("protocolVersion", "scoped-live-v2");
      var prepared = OntologyRefinementMaterial.prepareScopedLive(stage, input, map);
      assertThat(prepared.schema().path("properties").path("schemaVersion").path("const").asText())
          .isEqualTo(switch (stage) {
            case "READ" -> "ontology-scoped-relation-response-v3";
            case "CORRECT" -> "scoped-atomic-correction-response-v3";
            default -> "scoped-atomic-review-response-v3";
          });
    }
  }

  private static ObjectNode input() {
    ObjectNode input = OntologyScopedLiveMaterialTest.input("READ");
    input.put("schemaVersion", "ontology-scoped-relation-material-v3");
    ((ArrayNode) input.path("records")).addObject().put("recordRef", OTHER).put("category", "objects").putObject("value").put("name", "Other");
    ((ObjectNode) input.path("questions").get(0)).putArray("operationRefs").add("operation:known");
    ObjectNode otherQuestion = ((ArrayNode) input.path("questions")).addObject().put("questionRef", "question:other");
    otherQuestion.putArray("targetRefs").add(OTHER);
    otherQuestion.putArray("requestedFacets");
    otherQuestion.putArray("operationRefs").add("operation:other");
    otherQuestion.put("problem", "Inspect another target.");
    ObjectNode changes = (ObjectNode) input.path("allowedChanges").get(0);
    changes.putArray("statementKinds").add("RECORD_FIELD").add("OBJECT_BOUNDARY").add("RELATION_FACT").add("RELATION_FACET").add("DISPLAY_SUGGESTION");
    ArrayNode accepted = (ArrayNode) input.path("acceptedRecords");
    accepted.addObject().put("itemRef", "relation:accepted").put("kind", "ASSOCIATION").put("fromRef", TARGET).put("toRef", OTHER);
    accepted.addObject().put("itemRef", "relation:composition").put("kind", "PART_WHOLE").put("fromRef", TARGET).put("toRef", OTHER);
    return input;
  }

  private static ObjectNode binding() {
    ObjectNode map = OntologyScopedLiveMaterialTest.sourceMap("READ");
    ((ObjectNode) map.path("scopedReadingTask")).put("protocolVersion", "scoped-live-v2");
    return map;
  }

  private static ObjectNode response() {
    ObjectNode response = OntologyReviewedCompositionTest.N.objectNode().put("schemaVersion", "ontology-scoped-relation-response-v3").put("taskRef", "task:synthetic-live-reading");
    ObjectNode answer = response.putObject("questionAnswers").putObject(QUESTION).put("outcome", "PROPOSE");
    answer.putArray("items");
    answer.putArray("missingSources");
    ObjectNode other = ((ObjectNode) response.path("questionAnswers")).putObject("question:other").put("outcome", "UNRESOLVED");
    other.putArray("items");
    other.putArray("missingSources");
    return response;
  }

  private static ObjectNode statement(String kind) {
    ObjectNode statement = OntologyReviewedCompositionTest.N.objectNode().put("kind", kind).put("targetRef", TARGET).put("scope", "Selected scope");
    if (!kind.equals("RECORD_FIELD")) statement.put("text", "Supported statement");
    statement.putArray("evidence").addObject().put("unitRef", "unit:device-definition").put("startLine", 1).put("endLine", 1);
    return statement;
  }

  private static void addFacet(ArrayNode items, String target, String operation) {
    ObjectNode facet = statement("RELATION_FACET").put("targetRef", target)
        .put("ownerRelationRef", "relation:accepted").put("facet", "ACTION");
    facet.putArray("operationRefs").add(operation);
    facet.putArray("connections");
    add(items, facet);
  }

  private static void add(ArrayNode items, ObjectNode statement) {
    items.addObject().put("mode", "NEW_STATEMENT").set("statement", statement);
  }
}
