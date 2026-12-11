package org.sourceanalysis.app.analysis.knowledge;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.lang.reflect.Method;
import org.junit.jupiter.api.Test;

/** Program location is a byte/range fact, never a semantic acceptance. */
class OntologyProgramLocatedEvidenceTest {
  private static final JsonNodeFactory N = JsonNodeFactory.instance;

  @Test void questionKindCannotTreatAnActionAsAnEntityOrRelation() {
    ObjectNode goal = goal(); ((ObjectNode) goal.at("/input/records/0")).put("category", "actions");
    assertThatThrownBy(() -> OntologyRefinementMaterial.prepareScopedLive("READ", (ObjectNode) goal.path("input"), (ObjectNode) goal.path("sourceMap")))
        .isInstanceOf(IllegalArgumentException.class);
  }

  @Test void explicitContextSurvivesAnUnmatchedOldQuoteWithoutPretendingItWasLocated() throws Exception {
    ObjectNode packet = packet(); String xml = "    <result column=\"reference\"/>";
    source(packet, "one", "schema/Mapping.xml", 0, xml); packet.putObject("recordSourceTasks").put("record:one", "task:one");
    ObjectNode material = (ObjectNode) goal().at("/input/evidenceMaterial"); material.putObject("task").put("taskRef", "task:one").put("kind", "LOCAL");
    ((ObjectNode) material.at("/bodyStore/0")).put("text", xml);
    ArrayNode records = N.arrayNode(); ObjectNode row = records.addObject().put("recordRef", "record:one").put("category", "relations");
    ObjectNode value = row.putObject("value").put("relationKind", "REFERENCE");
    value.putArray("evidence").addObject().put("sourceRef", "S:one").put("quote", "      <result column=\"reference\"/>");
    value.putObject("carrier").putObject("value").putObject("context").put("sourceRef", "S:one");
    ObjectNode menu = menu("record:one"); ArrayNode goals = build(records, packet, material, menu);
    assertThat(goals.at("/0/input/providedEvidence/items/0/locationStatus").asText()).isEqualTo("NOT_LOCATED");
    String id = goals.at("/0/input/questions/0/questionRef").asText();
    assertThat(goals.at("/0/input/providedEvidence/declaredContextSources").path(id).path(0).path("role").asText())
        .isEqualTo("DECLARED_CONTEXT_NOT_EXACT_QUOTE_OR_SEMANTIC_ACCEPTANCE");
    assertThat(goals.at("/0/input/evidenceMaterial")).isEqualTo(material);
    assertThat(goals.at("/0/sourceMap/existingClaimLocationWitness/items/0/originalEvidence/quote").asText()).startsWith("      ");
  }

  @Test void multipleAssociationsViewsAndOperationConditionsSurviveRenamingAndInputPermutation() throws Exception {
    for (String scenario : java.util.List.of("employee-projects", "equipment-view-entries", "save-query-roles")) {
      ObjectNode packet = packet(); source(packet, "one", "neutral/Source.java", 0, "record.number");
      ObjectNode owners = packet.putObject("recordSourceTasks");
      ObjectNode material = (ObjectNode) goal().at("/input/evidenceMaterial"); material.putObject("task").put("taskRef", "task:one").put("kind", "LOCAL");
      ArrayNode records = N.arrayNode(); ObjectNode menu = menu("relation:first");
      ObjectNode second = ((ObjectNode) menu.at("/questions/0")).deepCopy(); second.putArray("targetRefs").add("relation:second"); menu.withArray("questions").add(second);
      int n = 0;
      for (String ref : java.util.List.of("relation:first", "relation:second")) {
        ObjectNode row = records.addObject().put("recordRef", ref).put("category", "relations");owners.put(ref, "task:one");
        ObjectNode value = row.putObject("value").put("relationKind", "REFERENCE").put("name", scenario + n).put("from", "same:subject").put("to", "same:participant");
        value.putArray("conditions").add(n++ == 0 ? "save-only" : "query-only");
      }
      ArrayNode expected = build(records, packet, material, menu);
      ArrayNode reversed = N.arrayNode().add(records.get(1)).add(records.get(0));
      assertThat(build(reversed, packet, material, menu)).isEqualTo(expected);
      assertThat(expected.at("/0/input/records")).hasSize(2);
      assertThat(expected.at("/0/input/questions")).hasSize(2);
      assertThat(expected.at("/0/input/records/0/value/conditions/0").asText()).isEqualTo("save-only");
      assertThat(expected.at("/0/input/records/1/value/conditions/0").asText()).isEqualTo("query-only");
      for (int i = 0; i < records.size(); i++) {
        String id = "renamed:" + i; ((ObjectNode) records.get(i)).put("recordRef", id); owners.put(id, "task:one");
        ((ObjectNode) menu.at("/questions/" + i)).putArray("targetRefs").add(id);
        ((ObjectNode) records.get(i).path("value")).put("name", "different label " + i);
      }
      assertThat(build(records, packet, material, menu).at("/0/input/records")).hasSize(2);
    }
  }

  private static ObjectNode menu(String target) {
    ObjectNode menu = N.objectNode().put("schemaVersion", "ontology-existing-claim-questions").put("materialTaskRef", "task:one").put("scopeRef", "scope:one");
    ObjectNode question = menu.putArray("questions").addObject().put("questionKind", "EXISTING_RELATION_REFERENCE");
    question.putArray("targetRefs").add(target);question.putArray("reviewedFields").add("relationKind");question.putArray("operationRefs");question.putArray("sourceObservationRefs");
    return menu;
  }

  private static ArrayNode build(ArrayNode records, ObjectNode packet, ObjectNode material, ObjectNode menu) throws Exception {
    Method method = OntologyRefinementMaterial.class.getDeclaredMethod("prepareExistingClaimReviewGoals", ArrayNode.class, ObjectNode.class, ObjectNode.class, ObjectNode.class, ObjectNode.class, String.class);
    method.setAccessible(true); return (ArrayNode) method.invoke(null, records, packet, material, menu, goal().at("/sourceMap/scopedReadingTask/modelConfiguration"), "snapshot:neutral");
  }

  @Test void preparedExistingClaimGoalsKeepCurrentValueAndFullHistoricalContextSeparate() throws Exception {
    ObjectNode source = packet(); source(source, "one", "one/File.java", 0, "record.number");
    source.putObject("recordSourceTasks").put("record:one", "task:one");
    ArrayNode records = N.arrayNode(); ObjectNode record = records.addObject().put("recordRef", "record:one").put("category", "relations");
    record.putObject("value").put("relationKind", "REFERENCE").put("meaning", "current afterimage").putArray("evidence")
        .addObject().put("sourceRef", "wrong-old-alias").put("quote", "record.number");
    ObjectNode material = (ObjectNode) goal().at("/input/evidenceMaterial"); material.putObject("task").put("taskRef", "task:one").put("kind", "LOCAL");
    material.remove(java.util.List.of("taskPrerequisites", "writeBindings"));
    material.put("historicalMeaning", "old original context");
    ObjectNode menu = N.objectNode().put("schemaVersion", "ontology-existing-claim-questions").put("materialTaskRef", "task:one").put("scopeRef", "scope:one");
    ObjectNode question = menu.putArray("questions").addObject().put("questionKind", "EXISTING_RELATION_REFERENCE");
    question.putArray("targetRefs").add("record:one");question.putArray("reviewedFields").add("relationKind");question.putArray("operationRefs");question.putArray("sourceObservationRefs");
    Method build = OntologyRefinementMaterial.class.getDeclaredMethod("prepareExistingClaimReviewGoals", ArrayNode.class, ObjectNode.class,
        ObjectNode.class, ObjectNode.class, ObjectNode.class, String.class);
    build.setAccessible(true);
    ArrayNode goals = (ArrayNode) build.invoke(null, records, source, material, menu,
        goal().at("/sourceMap/scopedReadingTask/modelConfiguration"), "snapshot:neutral");
    assertThat(goals.at("/0/input/evidenceMaterial")).isEqualTo(material);
    assertThat(goals.at("/0/input/records/0/value/meaning").asText()).isEqualTo("current afterimage");
    assertThat(goals.at("/0/input/providedEvidence/items/0/locationStatus").asText()).isEqualTo("UNIQUE_PHYSICAL_MATCH");
    assertThat(goals.at("/0/sourceMap/existingClaimLocationWitness/items/0/originalEvidence/sourceRef").asText()).isEqualTo("wrong-old-alias");
    question.withArray("operationRefs").add("unregistered:operation");
    assertThatThrownBy(() -> build.invoke(null, records, source, material, menu,
        goal().at("/sourceMap/scopedReadingTask/modelConfiguration"), "snapshot:neutral")).hasCauseInstanceOf(IllegalArgumentException.class);
    question.withArray("operationRefs").removeAll();
    question.withArray("targetRefs").removeAll().add("unknown:record");
    assertThatThrownBy(() -> build.invoke(null, records, source, material, menu,
        goal().at("/sourceMap/scopedReadingTask/modelConfiguration"), "snapshot:neutral")).hasCauseInstanceOf(IllegalArgumentException.class);
  }

  @Test void finiteAgreementCannotAdoptBusinessValuesAndMissingPairRemainsIncomplete() throws Exception {
    ObjectNode goal = goal(); ArrayNode goals = N.arrayNode().add(goal), sessions = N.arrayNode();
    ObjectNode session = sessions.addObject().put("sessionRef", "scope:one"); ArrayNode readings = session.putArray("readings");
    for (String stage : java.util.List.of("READ", "CHECK")) {
      ObjectNode row = readings.addObject(), outcome = row.putObject("outcome").put("taskKey", "task:" + stage);
      ObjectNode response = outcome.putObject("response").put("schemaVersion", "ontology-existing-claim-response").put("taskRef", "task:" + stage);
      response.putObject("questionAnswers").putObject("question:one").put("conclusion", "SUPPORTED")
          .put("reason", "Untrusted private explanation /private/source").putArray("limitations");
      outcome.putObject("metadata").putObject("sourceMap").putObject("scopedReadingTask").put("stage", stage);
    }
    Method compare = OntologyReviewedComposition.class.getDeclaredMethod("existingClaimReceipts", ArrayNode.class, ArrayNode.class);
    compare.setAccessible(true);
    ArrayNode receipts = (ArrayNode) compare.invoke(null, goals, sessions);
    assertThat(receipts.at("/0/pairState").asText()).isEqualTo("AGREED");
    assertThat(receipts.at("/0/adoption").asText()).isEqualTo("NOT_APPLIED");
    assertThat(receipts.toString()).doesNotContain("Untrusted private explanation", "/private/source");
    assertThat(goal).isEqualTo(goal());
    ((ObjectNode) readings.at("/1/outcome/response/questionAnswers/question:one")).put("conclusion", "CONTRADICTED");
    assertThat(((ArrayNode) compare.invoke(null, goals, sessions)).at("/0/pairState").asText()).isEqualTo("DISAGREED");
    readings.remove(1);
    assertThat(((ArrayNode) compare.invoke(null, goals, sessions)).at("/0/pairState").asText()).isEqualTo("INCOMPLETE");
  }

  @Test void existingClaimReviewRetainsFullMaterialAndDoesNotAskForCoordinates() throws Exception {
    ObjectNode goal = goal();
    ObjectNode input = (ObjectNode) goal.path("input"), map = (ObjectNode) goal.path("sourceMap");
    var prepared = OntologyRefinementMaterial.prepareScopedLive("READ", input, map);
    var codec = new org.sourceanalysis.app.artifact.CanonicalJsonCodec();
    var sent = codec.parseStrictJson(prepared.request().untrustedInputJson());
    assertThat(sent.path("evidenceMaterial")).isEqualTo(input.path("evidenceMaterial"));
    assertThat(prepared.schema().toString()).doesNotContain("unitRef", "startLine", "endLine", "quote", "actualProposal");
    ObjectNode response = N.objectNode().put("schemaVersion", "ontology-existing-claim-response").put("taskRef", input.path("taskRef").asText());
    response.putObject("questionAnswers").putObject("question:one").put("conclusion", "UNRESOLVED")
        .put("reason", "A bounded fixture is not a customer business answer.").putArray("limitations").add("No business adoption");
    assertThat(OntologyRefinementMaterial.parseScopedLive(prepared, codec.encodeCanonical(response))).isEqualTo(response);
    ((ObjectNode) response.at("/questionAnswers/question:one")).put("unitRef", "injected");
    assertThatThrownBy(() -> OntologyRefinementMaterial.parseScopedLive(prepared, codec.encodeCanonical(response))).isInstanceOf(IllegalArgumentException.class);
    assertThatThrownBy(() -> OntologyRefinementMaterial.prepareScopedLive("CORRECT", input, map)).isInstanceOf(IllegalArgumentException.class);
  }

  @Test void programMaterialMenuContractAcceptsReadOnlyAnswerWithoutCoordinateClaims() {
    ObjectNode goal = programMaterialMenuGoal();
    ObjectNode input = (ObjectNode) goal.path("input");
    ObjectNode sourceMap = (ObjectNode) goal.path("sourceMap");

    var prepared = OntologyRefinementMaterial.prepareScopedLive("READ", input, sourceMap);
    assertThat(prepared.input().path("evidenceMaterial")).isEqualTo(input.path("evidenceMaterial"));
    assertThat(prepared.schema().path("properties").path("schemaVersion").path("const").asText())
        .isEqualTo("ontology-existing-claim-with-program-material-menu-response");

    ObjectNode response = N.objectNode().put("schemaVersion", "ontology-existing-claim-with-program-material-menu-response")
        .put("taskRef", input.path("taskRef").asText());
    response.putObject("questionAnswers").putObject("question:one").put("conclusion", "UNRESOLVED")
        .put("reason", "The relation remains a separate business judgment.")
        .putArray("materialRequests").removeAll();
    ((ObjectNode) response.at("/questionAnswers/question:one")).putArray("businessUnknowns");
    var codec = new org.sourceanalysis.app.artifact.CanonicalJsonCodec();
    assertThat(OntologyRefinementMaterial.parseScopedLive(prepared, codec.encodeCanonical(response))).isEqualTo(response);
  }

  @Test void programMaterialMenuRejectsARequestWhenTheProgramMenuIsEmpty() {
    ObjectNode goal = programMaterialMenuGoal();
    ObjectNode input = (ObjectNode) goal.path("input"), sourceMap = (ObjectNode) goal.path("sourceMap");
    var prepared = OntologyRefinementMaterial.prepareScopedLive("READ", input, sourceMap);
    ObjectNode response = N.objectNode().put("schemaVersion", "ontology-existing-claim-with-program-material-menu-response")
        .put("taskRef", input.path("taskRef").asText());
    response.putObject("questionAnswers").putObject("question:one").put("conclusion", "UNRESOLVED")
        .put("reason", "No registered material item answers this uncertainty.")
        .putArray("materialRequests").add("material:not-in-this-question");
    ((ObjectNode) response.at("/questionAnswers/question:one")).putArray("businessUnknowns");
    var codec = new org.sourceanalysis.app.artifact.CanonicalJsonCodec();
    assertThatThrownBy(() -> OntologyRefinementMaterial.parseScopedLive(prepared, codec.encodeCanonical(response)))
        .isInstanceOf(IllegalArgumentException.class);
  }

  @Test void programMaterialMenuChoicesStayWithTheirQuestionAndRejectDuplicates() {
    ObjectNode goal = programMaterialMenuGoal();
    ObjectNode input = (ObjectNode) goal.path("input");
    ArrayNode records = (ArrayNode) input.path("records"); records.removeAll();
    ArrayNode questions = (ArrayNode) input.path("questions"); questions.removeAll();
    for (String suffix : java.util.List.of("a", "b")) {
      String recordRef = "record:" + suffix, taskRef = "task:" + suffix;
      ObjectNode relation = records.addObject().put("recordRef", recordRef).put("category", "relations");
      ObjectNode value = relation.putObject("value").put("relationKind", "REFERENCE");
      value.putObject("fromEntityRef").put("taskRef", taskRef).put("category", "entities").put("path", "/ontology/entities/999");
      value.putObject("toEntityRef").put("taskRef", taskRef).put("category", "entities").put("path", "/ontology/entities/1000");
      ObjectNode question = questions.addObject().put("questionRef", "question:" + suffix)
          .put("questionKind", "EXISTING_RELATION_REFERENCE").put("scopeRef", input.path("scopeRef").asText());
      question.putArray("targetRefs").add(recordRef); question.putArray("reviewedFields").add("relationKind"); question.putArray("operationRefs");
    }
    ObjectNode material = (ObjectNode) input.path("evidenceMaterial");
    material.putArray("taskPrerequisites"); material.putObject("entityCatalog");
    ObjectNode inventory = OntologyRefinementMaterial.programMaterialInventory(input);
    assertThat(inventory.path("preparationErrors").size()).isZero();
    ObjectNode provided = (ObjectNode) input.path("providedEvidence");
    provided.set("definitionAvailability", inventory.path("definitionAvailability").deepCopy());
    provided.set("materialRequestMenu", inventory.path("materialRequestMenu").deepCopy());

    String aRequest = menuIdForRecord(inventory.path("materialRequestMenu"), "/records/0/");
    String bRequest = menuIdForRecord(inventory.path("materialRequestMenu"), "/records/1/");
    assertThat(aRequest).isNotEqualTo(bRequest);
    var prepared = OntologyRefinementMaterial.prepareScopedLive("READ", input, (ObjectNode) goal.path("sourceMap"));
    ObjectNode response = N.objectNode().put("schemaVersion", "ontology-existing-claim-with-program-material-menu-response")
        .put("taskRef", input.path("taskRef").asText());
    ObjectNode answers = response.putObject("questionAnswers");
    claimAnswer(answers, "question:a", aRequest);
    claimAnswer(answers, "question:b", bRequest);
    var codec = new org.sourceanalysis.app.artifact.CanonicalJsonCodec();
    assertThat(OntologyRefinementMaterial.parseScopedLive(prepared, codec.encodeCanonical(response))).isEqualTo(response);

    ((ObjectNode) answers.path("question:a")).putArray("materialRequests").add(bRequest);
    assertThatThrownBy(() -> OntologyRefinementMaterial.parseScopedLive(prepared, codec.encodeCanonical(response)))
        .isInstanceOf(IllegalArgumentException.class);
    ((ObjectNode) answers.path("question:a")).putArray("materialRequests").add(aRequest).add(aRequest);
    assertThatThrownBy(() -> OntologyRefinementMaterial.parseScopedLive(prepared, codec.encodeCanonical(response)))
        .isInstanceOf(IllegalArgumentException.class);
  }

  @Test void programMaterialBuilderRecoversExactDefinitionWithoutChangingCurrentClaimOrMaterial() {
    ObjectNode material = materialWithDefinitions(false);
    ObjectNode authenticatedOriginalMaterial = materialWithDefinitions(true);
    ObjectNode materialBefore = material.deepCopy(), originalBefore = authenticatedOriginalMaterial.deepCopy();
    ArrayNode records = N.arrayNode();
    ObjectNode relation = records.addObject().put("recordRef", "record:relation").put("category", "relations");
    ObjectNode value = relation.putObject("value").put("relationKind", "REFERENCE").put("meaning", "current value remains unchanged");
    value.set("fromEntityRef", entityRef("task:source", 0));
    value.set("toEntityRef", entityRef("task:source", 1));
    ArrayNode recordsBefore = records.deepCopy();
    ObjectNode packet = packet();
    packet.putObject("recordSourceTasks").put("record:relation", "task:source");
    packet.withObject("/taskCodeUnits").putArray("task:source");
    packet.withObject("/taskSourceAliases").putObject("task:source");
    ObjectNode menu = claimMenu();
    ObjectNode model = (ObjectNode) goal().at("/sourceMap/scopedReadingTask/modelConfiguration");

    ArrayNode goals = OntologyRefinementMaterial.prepareProgramMaterialReviewGoals(records, packet, material, menu,
        model, "snapshot:unchanged", authenticatedOriginalMaterial);

    assertThat(records).isEqualTo(recordsBefore);
    assertThat(material).isEqualTo(materialBefore);
    assertThat(authenticatedOriginalMaterial).isEqualTo(originalBefore);
    assertThat(goals).hasSize(1);
    ObjectNode prepared = (ObjectNode) goals.path(0);
    assertThat(prepared.at("/input/records")).isEqualTo(recordsBefore);
    assertThat(prepared.at("/input/records/0/value/meaning").asText()).isEqualTo("current value remains unchanged");
    assertThat(prepared.at("/input/evidenceMaterial/bodyStore")).isEqualTo(material.path("bodyStore"));
    assertThat(prepared.at("/input/evidenceMaterial/uses")).isEqualTo(material.path("uses"));
    assertThat(prepared.at("/input/evidenceMaterial/necessaryLinks")).isEqualTo(material.path("necessaryLinks"));
    assertThat(prepared.at("/input/evidenceMaterial/technicalGaps")).isEqualTo(material.path("technicalGaps"));
    assertThat(prepared.at("/input/evidenceMaterial/taskPrerequisites/0/response/ontology/entities")).hasSize(2);
    assertThat(prepared.at("/input/evidenceMaterial/entityCatalog/catalog:to/definitionPath").asText())
        .isEqualTo("/evidenceMaterial/taskPrerequisites/0/response/ontology/entities/1");
    assertThat(prepared.at("/input/providedEvidence/materialRequestMenu").size()).isZero();
    assertThat(prepared.at("/input/providedEvidence/definitionAvailability").toString()).contains("PRESENT");
    boolean recoveredExactOwnerPath = false;
    for (JsonNode definition : prepared.at("/sourceMap/programMaterialPreparation/definitions")) {
      if (definition.path("taskRef").asText().equals("task:source")
          && definition.path("category").asText().equals("entities")
          && definition.path("path").asText().equals("/ontology/entities/1")
          && definition.path("outboundDefinitionPath").asText()
              .equals("/evidenceMaterial/taskPrerequisites/0/response/ontology/entities/1")) {
        recoveredExactOwnerPath = true;
      }
    }
    assertThat(recoveredExactOwnerPath).isTrue();
  }

  @Test void programMaterialInventoryKeepsPresentNullEmptyAmbiguousAndSameNameOwnersDistinct() {
    ObjectNode goal = programMaterialMenuGoal();
    ObjectNode input = (ObjectNode) goal.path("input");
    ArrayNode records = (ArrayNode) input.path("records"); records.removeAll();
    ArrayNode questions = (ArrayNode) input.path("questions"); questions.removeAll();
    ObjectNode prerequisites = (ObjectNode) input.path("evidenceMaterial");
    prerequisites.putObject("entityCatalog");
    ArrayNode owners = prerequisites.putArray("taskPrerequisites");
    addDefinitionOwner(owners, "task:present", "PRESENT");
    addDefinitionOwner(owners, "task:null", "NULL");
    addDefinitionOwner(owners, "task:empty-string", "EMPTY_STRING");
    addDefinitionOwner(owners, "task:empty-array", "EMPTY_ARRAY");
    addDefinitionOwner(owners, "task:empty-object", "EMPTY_OBJECT");
    addDefinitionOwner(owners, "task:ambiguous", "AMBIGUOUS");
    addDefinitionOwner(owners, "task:ambiguous", "AMBIGUOUS");
    addDefinitionOwner(owners, "task:same-name-other-owner", "PRESENT");

    String[] tasks = {"task:present", "task:null", "task:empty-string", "task:empty-array", "task:empty-object", "task:ambiguous", "task:missing"};
    String[] expected = {"PRESENT", "NULL", "EMPTY_STRING", "EMPTY_ARRAY", "EMPTY_OBJECT", "AMBIGUOUS", "ABSENT"};
    for (int i = 0; i < tasks.length; i++) {
      String recordRef = "record:" + i;
      ObjectNode relation = records.addObject().put("recordRef", recordRef).put("category", "relations");
      relation.putObject("value").put("relationKind", "REFERENCE").set("fromEntityRef", entityRef(tasks[i], 0));
      ObjectNode question = questions.addObject().put("questionRef", "question:" + i)
          .put("questionKind", "EXISTING_RELATION_REFERENCE").put("scopeRef", input.path("scopeRef").asText());
      question.putArray("targetRefs").add(recordRef); question.putArray("reviewedFields").add("relationKind"); question.putArray("operationRefs");
    }

    ObjectNode inventory = OntologyRefinementMaterial.programMaterialInventory(input);
    for (int i = 0; i < expected.length; i++)
      assertThat(inventory.path("definitionAvailability").path("/records/" + i + "/value/fromEntityRef").asText())
          .as("record %s keeps its exact owner state", i).isEqualTo(expected[i]);
    assertThat(inventory.path("materialRequestMenu").size()).isEqualTo(6);
  }

  @Test void definitionPathWithMissingOwnerIsInvalidButMissingEntityUnderKnownOwnerIsSelectable() {
    ObjectNode invalidGoal = programMaterialMenuGoal();
    ObjectNode invalidInput = (ObjectNode) invalidGoal.path("input");
    ObjectNode invalidMaterial = (ObjectNode) invalidInput.path("evidenceMaterial");
    invalidMaterial.putArray("taskPrerequisites");
    invalidMaterial.putObject("entityCatalog").putObject("catalog:bad-owner")
        .put("definitionPath", "/evidenceMaterial/taskPrerequisites/7/response/ontology/entities/0");
    setMaterialInventory(invalidInput);
    assertThatThrownBy(() -> OntologyRefinementMaterial.prepareScopedLive("READ", invalidInput,
        (ObjectNode) invalidGoal.path("sourceMap"))).isInstanceOf(IllegalArgumentException.class);

    ObjectNode validGoal = programMaterialMenuGoal();
    ObjectNode validInput = (ObjectNode) validGoal.path("input");
    ObjectNode validMaterial = (ObjectNode) validInput.path("evidenceMaterial");
    ObjectNode owner = validMaterial.putArray("taskPrerequisites").addObject().put("taskRef", "task:source");
    owner.putObject("response").putObject("ontology").putArray("entities");
    validMaterial.putObject("entityCatalog").putObject("catalog:missing-entity")
        .put("definitionPath", "/evidenceMaterial/taskPrerequisites/0/response/ontology/entities/7");
    setMaterialInventory(validInput);
    assertThat(OntologyRefinementMaterial.prepareScopedLive("READ", validInput,
        (ObjectNode) validGoal.path("sourceMap"))).isNotNull();
  }

  @Test void originalDefinitionPathCannotBeReboundToAnotherPrerequisiteOwnerByArrayOrder() {
    ObjectNode goal = programMaterialMenuGoal();
    ObjectNode input = (ObjectNode) goal.path("input");
    ArrayNode records = (ArrayNode) input.path("records"); records.removeAll();
    ObjectNode relation = records.addObject().put("recordRef", "record:relation").put("category", "relations");
    relation.putObject("value").put("relationKind", "REFERENCE").putObject("fromEntityRef")
        .put("definitionPath", "/evidenceMaterial/taskPrerequisites/0/response/ontology/entities/0");
    ArrayNode questions = (ArrayNode) input.path("questions"); questions.removeAll();
    ObjectNode question = questions.addObject().put("questionRef", "question:owner")
        .put("questionKind", "EXISTING_RELATION_REFERENCE").put("scopeRef", input.path("scopeRef").asText());
    question.putArray("targetRefs").add("record:relation");
    question.putArray("reviewedFields").add("relationKind").add("fromEntityRef"); question.putArray("operationRefs");

    ObjectNode current = (ObjectNode) input.path("evidenceMaterial");
    current.putObject("task").put("taskRef", "task:material").put("kind", "REFERENCE");
    current.putArray("taskPrerequisites").addObject().put("taskRef", "task:B")
        .putObject("response").putObject("ontology").putArray("entities");
    ObjectNode original = N.objectNode().put("schemaVersion", "ontology-material-context-v1");
    original.putObject("task").put("taskRef", "task:material").put("kind", "REFERENCE");
    original.putArray("taskPrerequisites").addObject().put("taskRef", "task:A")
        .putObject("response").putObject("ontology").putArray("entities")
        .addObject().put("businessName", "Owner A definition").put("role", "source-A");

    assertThatThrownBy(() -> OntologyRefinementMaterial.prepareProgramMaterial(input, original))
        .isInstanceOf(IllegalArgumentException.class);
  }

  @Test void catalogDefinitionPathCannotFollowAReorderedPrerequisiteInsteadOfItsOriginalOwner() {
    ObjectNode goal = programMaterialMenuGoal();
    ObjectNode input = (ObjectNode) goal.path("input");
    ArrayNode records = (ArrayNode) input.path("records"); records.removeAll();
    ObjectNode relation = records.addObject().put("recordRef", "record:relation").put("category", "relations");
    relation.putObject("value").put("relationKind", "REFERENCE").set("fromEntityRef", entityRef("task:A", 0));
    ArrayNode questions = (ArrayNode) input.path("questions"); questions.removeAll();
    ObjectNode question = questions.addObject().put("questionRef", "question:owner")
        .put("questionKind", "EXISTING_RELATION_REFERENCE").put("scopeRef", input.path("scopeRef").asText());
    question.putArray("targetRefs").add("record:relation");
    question.putArray("reviewedFields").add("relationKind").add("fromEntityRef"); question.putArray("operationRefs");

    ObjectNode current = (ObjectNode) input.path("evidenceMaterial");
    current.putObject("task").put("taskRef", "task:material").put("kind", "REFERENCE");
    ArrayNode currentOwners = current.putArray("taskPrerequisites");
    currentOwners.addObject().put("taskRef", "task:B").putObject("response").putObject("ontology").putArray("entities");
    currentOwners.addObject().put("taskRef", "task:A").putObject("response").putObject("ontology").putArray("entities");
    current.putObject("entityCatalog").putObject("catalog:A")
        .put("definitionPath", "/evidenceMaterial/taskPrerequisites/0/response/ontology/entities/0");

    ObjectNode original = N.objectNode().put("schemaVersion", "ontology-material-context-v1");
    original.putObject("task").put("taskRef", "task:material").put("kind", "REFERENCE");
    ArrayNode originalOwners = original.putArray("taskPrerequisites");
    originalOwners.addObject().put("taskRef", "task:A").putObject("response").putObject("ontology")
        .putArray("entities").addObject().put("businessName", "Owner A definition").put("role", "source-A");
    originalOwners.addObject().put("taskRef", "task:B").putObject("response").putObject("ontology").putArray("entities");
    original.putObject("entityCatalog").set("catalog:A", entityRef("task:A", 0));

    assertThatThrownBy(() -> OntologyRefinementMaterial.prepareProgramMaterial(input, original))
        .isInstanceOf(IllegalArgumentException.class);
  }

  private static void setMaterialInventory(ObjectNode input) {
    ObjectNode inventory = OntologyRefinementMaterial.programMaterialInventory(input);
    ObjectNode provided = (ObjectNode) input.path("providedEvidence");
    provided.set("definitionAvailability", inventory.path("definitionAvailability").deepCopy());
    provided.set("materialRequestMenu", inventory.path("materialRequestMenu").deepCopy());
  }

  private static String menuIdForRecord(JsonNode menu, String pointerPrefix) {
    var fields = menu.fields();
    while (fields.hasNext()) {
      var entry = fields.next();
      for (JsonNode referenceAt : entry.getValue().path("referenceAts"))
        if (referenceAt.asText().startsWith(pointerPrefix)) return entry.getKey();
    }
    throw new AssertionError("No program material menu item for " + pointerPrefix);
  }

  private static void claimAnswer(ObjectNode answers, String questionRef, String menuId) {
    answers.putObject(questionRef).put("conclusion", "UNRESOLVED")
        .put("reason", "The business relationship is a separate judgment.")
        .putArray("materialRequests").add(menuId);
    ((ObjectNode) answers.path(questionRef)).putArray("businessUnknowns");
  }

  private static ObjectNode materialWithDefinitions(boolean includeRecoveredDefinition) {
    ObjectNode material = N.objectNode().put("schemaVersion", "ontology-material-context-v1");
    material.putObject("task").put("taskRef", "task:material").put("kind", "REFERENCE");
    material.putArray("bodyStore").addObject().put("bodyRef", "body:retained").put("text", "retained body");
    material.putArray("uses").addObject().put("useRef", "use:retained");
    material.putArray("necessaryLinks").addObject().put("linkRef", "link:retained");
    material.putArray("writeBindings").addObject().put("bindingRef", "binding:retained");
    material.putArray("sourceUnits").addObject().put("sourceRef", "source:retained");
    material.putArray("technicalGaps").addObject().put("gapRef", "gap:retained");
    ObjectNode prerequisite = material.putArray("taskPrerequisites").addObject().put("taskRef", "task:source");
    ArrayNode entities = prerequisite.putObject("response").putObject("ontology").putArray("entities");
    entities.addObject().put("businessName", "Primary role").put("role", "requester");
    if (includeRecoveredDefinition) entities.addObject().put("businessName", "Linked role").put("role", "participant");
    material.putObject("entityCatalog").set("catalog:to", entityRef("task:source", 1));
    return material;
  }

  private static void addDefinitionOwner(ArrayNode owners, String taskRef, String state) {
    ObjectNode owner = owners.addObject().put("taskRef", taskRef);
    ArrayNode entities = owner.putObject("response").putObject("ontology").putArray("entities");
    switch (state) {
      case "PRESENT" -> entities.addObject().put("businessName", "Same label").put("role", "requester");
      case "NULL" -> entities.addNull();
      case "EMPTY_STRING" -> entities.add("");
      case "EMPTY_ARRAY" -> entities.addArray();
      case "EMPTY_OBJECT" -> entities.addObject();
      case "AMBIGUOUS" -> entities.addObject().put("businessName", "Ambiguous").put("role", "unknown");
      default -> throw new AssertionError("Unknown fixture state: " + state);
    }
  }

  private static ObjectNode entityRef(String taskRef, int index) {
    return N.objectNode().put("taskRef", taskRef).put("category", "entities").put("path", "/ontology/entities/" + index);
  }

  private static ObjectNode claimMenu() {
    ObjectNode menu = N.objectNode().put("schemaVersion", "ontology-existing-claim-questions")
        .put("materialTaskRef", "task:material").put("scopeRef", "scope:builder");
    ObjectNode question = menu.putArray("questions").addObject().put("questionKind", "EXISTING_RELATION_REFERENCE");
    question.putArray("targetRefs").add("record:relation");
    question.putArray("reviewedFields").add("relationKind").add("fromEntityRef").add("toEntityRef");
    question.putArray("operationRefs"); question.putArray("sourceObservationRefs");
    return menu;
  }

  static ObjectNode programMaterialMenuGoal() {
    ObjectNode goal = goal();
    ObjectNode input = (ObjectNode) goal.path("input");
    input.put("schemaVersion", "ontology-existing-claim-with-program-material-menu");
    ObjectNode providedEvidence = (ObjectNode) input.path("providedEvidence");
    providedEvidence.putObject("definitionAvailability");
    providedEvidence.putObject("materialRequestMenu");
    ((ObjectNode) goal.path("sourceMap")).put("nativeMemberReviewContract", "existing-claims-with-program-material-menu");
    return goal;
  }

  static ObjectNode goal() {
    ObjectNode goal = N.objectNode().put("scopeRef", "scope:one").put("initialStage", "READ").putNull("stableIdentity").put("nextRound", 1);
    ObjectNode input = goal.putObject("input").put("schemaVersion", "ontology-existing-claim-material")
        .put("taskRef", "native-read").put("scopeRef", "scope:one").put("sourceBasis", "snapshot:neutral");
    ObjectNode record = input.putArray("records").addObject().put("recordRef", "record:one").put("category", "relations");
    record.putObject("value").put("relationKind", "REFERENCE");
    ObjectNode question = input.putArray("questions").addObject().put("questionRef", "question:one")
        .put("questionKind", "EXISTING_RELATION_REFERENCE").put("scopeRef", "scope:one");
    question.putArray("targetRefs").add("record:one"); question.putArray("reviewedFields").add("relationKind"); question.putArray("operationRefs");
    ObjectNode material = input.putObject("evidenceMaterial");
    material.putArray("bodyStore").addObject().put("bodyRef", "body:one").put("text", "unchanged body");
    for (String key : java.util.List.of("uses", "necessaryLinks", "writeBindings", "taskPrerequisites", "sourceUnits", "technicalGaps"))
      material.putArray(key).addObject().put("retained", key);
    input.putObject("providedEvidence").putArray("items");
    ObjectNode map = goal.putObject("sourceMap").put("nativeMemberReviewContract", "existing-claims-with-program-located-evidence")
        .put("nativeReadingRepresentation", "use-and-source-context");
    ObjectNode task = map.putObject("scopedReadingTask").put("protocolVersion", "issue-guided-native-review")
        .put("taskKey", "native-read").put("stage", "READ").put("scopeRef", "scope:one");
    task.putArray("scopeTaskRefs").add("task:one");
    task.putObject("modelConfiguration").put("model", "luna").put("reasoningEffort", "low").put("serviceTier", "fast").put("fastMode", true);
    return goal;
  }

  @Test void overlappingSlicesCountTheSamePhysicalOccurrenceOnce() throws Exception {
    ObjectNode packet = packet();
    source(packet, "whole", "same/File.java", 0, "before\r\nrecord.number\r\nafter");
    source(packet, "method", "same/File.java", 8, "record.number\r\nafter");
    ObjectNode actual = locate(packet, "record.number");
    assertThat(actual.at("/items/0/locationStatus").asText()).isEqualTo("UNIQUE_PHYSICAL_MATCH");
    assertThat(actual.at("/items/0/physicalMatchCount").asInt()).isEqualTo(1);
    assertThat(actual.at("/items/0/matches/0/startOffsetUtf16").asInt()).isEqualTo(8);
    assertThat(actual.at("/items/0/matches/0/unitRefs")).hasSize(2);
  }

  @Test void identicalTextInDifferentFilesOrPositionsRemainsAmbiguous() throws Exception {
    ObjectNode packet = packet();
    source(packet, "one", "one/File.java", 0, "record.number");
    source(packet, "two", "two/File.java", 0, "record.number");
    assertThat(locate(packet, "record.number").at("/items/0/locationStatus").asText()).isEqualTo("AMBIGUOUS");
    ObjectNode repeated = packet();
    source(repeated, "one", "one/File.java", 0, "record.number\nrecord.number");
    assertThat(locate(repeated, "record.number").at("/items/0/physicalMatchCount").asInt()).isEqualTo(2);
  }

  @Test void lineEndingNormalizationDoesNotStripIndentationOrJoinDifferentSlices() throws Exception {
    ObjectNode packet = packet();
    source(packet, "one", "one/File.java", 12, "first\r\n  second");
    assertThat(locate(packet, "first\n  second").at("/items/0/locationStatus").asText()).isEqualTo("UNIQUE_PHYSICAL_MATCH");
    assertThat(locate(packet, "first\nsecond").at("/items/0/locationStatus").asText()).isEqualTo("NOT_LOCATED");
    ObjectNode separated = packet();
    source(separated, "one", "one/File.java", 0, "first\n");
    source(separated, "two", "one/File.java", 80, "second");
    assertThat(locate(separated, "first\nsecond").at("/items/0/locationStatus").asText()).isEqualTo("NOT_LOCATED");
  }

  @Test void wrongOldAliasIsKeptAndOtherTaskSourcesCannotBeBorrowed() throws Exception {
    ObjectNode packet = packet();
    source(packet, "one", "one/File.java", 0, "record.number");
    ((ArrayNode) packet.path("taskCodeUnits").path("task:one")).removeAll();
    assertThat(locate(packet, "record.number").at("/items/0/locationStatus").asText()).isEqualTo("NOT_LOCATED");
    packet.withObject("/taskCodeUnits").putArray("task:one").add("unit:one");
    ObjectNode original = evidence("record.number");
    ObjectNode actual = invoke(packet, N.arrayNode().add(original));
    assertThat(actual.at("/items/0/originalEvidence")).isEqualTo(original.path("originalEvidence"));
    assertThat(actual.at("/items/0/originalDeclaredSourceMatches").asBoolean()).isFalse();
    assertThat(actual.at("/items/0/semanticAcceptance").asText()).isEqualTo("NOT_ESTABLISHED_BY_LOCATION");
    assertThat(actual.toString()).doesNotContain("ADOPTED");
  }

  @Test void changedBodyDigestIsRejectedInsteadOfReturningAPosition() throws Exception {
    ObjectNode packet = packet();
    source(packet, "one", "one/File.java", 0, "record.number");
    ((ObjectNode) packet.at("/sourceUnits/0")).put("text", "changed.number");
    assertThatThrownBy(() -> locate(packet, "record.number")).hasCauseInstanceOf(IllegalArgumentException.class);
  }

  private static ObjectNode packet() {
    ObjectNode packet = N.objectNode();
    packet.putArray("sourceUnits"); packet.putArray("codeUnits");
    packet.putObject("taskCodeUnits").putArray("task:one");
    packet.putObject("taskSourceAliases").putObject("task:one");
    return packet;
  }

  private static void source(ObjectNode packet, String id, String path, int offset, String text) {
    ObjectNode source = packet.withArray("sourceUnits").addObject().put("sourceRef", "source:" + id)
        .put("text", text).put("bodySha256", OntologyPublicationSupport.sha256Hex(text.getBytes(java.nio.charset.StandardCharsets.UTF_8)));
    ObjectNode physical = source.putObject("physical").put("path", path).put("sha256", "a".repeat(64));
    physical.putObject("range").put("startOffsetUtf16", offset).put("lengthUtf16", text.length());
    packet.withArray("codeUnits").addObject().put("unitRef", "unit:" + id).put("sourceRef", "source:" + id)
        .put("startLine", 1).put("endLine", text.split("\n", -1).length);
    packet.withObject("/taskCodeUnits").withArray("task:one").add("unit:" + id);
    packet.withObject("/taskSourceAliases/task:one").put("S:" + id, "unit:" + id);
  }

  private static ObjectNode evidence(String quote) {
    ObjectNode row = N.objectNode().put("evidenceRef", "old:one").put("taskRef", "task:one").put("recordPath", "/relations/0/evidence/0");
    row.putObject("originalEvidence").put("sourceRef", "wrong-old-alias").put("quote", quote);
    return row;
  }

  private static ObjectNode locate(ObjectNode packet, String quote) throws Exception {
    return invoke(packet, N.arrayNode().add(evidence(quote)));
  }

  private static ObjectNode invoke(ObjectNode packet, ArrayNode rows) throws Exception {
    Method locate = OntologyRefinementMaterial.class.getDeclaredMethod("locateExistingEvidence", ObjectNode.class, ArrayNode.class);
    locate.setAccessible(true);
    return (ObjectNode) locate.invoke(null, packet, rows);
  }
}
