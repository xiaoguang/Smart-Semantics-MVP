package org.sourceanalysis.app.analysis.knowledge;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.util.Base64;
import org.junit.jupiter.api.Test;
import org.sourceanalysis.app.artifact.CanonicalJsonCodec;
import org.sourceanalysis.app.artifact.ImmutableBytes;

/** Synthetic v2 native envelopes exercise only the bounded decision types. */
class OntologyScopedLiveV2AdoptionTest {
  private static final CanonicalJsonCodec JSON = new CanonicalJsonCodec();
  private static final String QUESTION = "question:device-meaning";

  @Test
  void historicalMigrationRetiresOneCitationAcrossTwoAcceptedValues() throws Exception {
    var n = OntologyReviewedCompositionTest.N;
    ObjectNode ancestor = n.objectNode();
    ancestor.putObject("effectiveCatalog").putArray("objects").addObject()
        .put("id","entry").put("kind","objects").put("meaning","Original");
    ancestor.putObject("scopedRelations").putArray("liveAmendments");
    ancestor.withObject("/scopedRelations").putArray("liveQuestionDispositions");
    ObjectNode parent = ancestor.deepCopy();
    ((ObjectNode) parent.at("/effectiveCatalog/objects/0")).put("meaning","First accepted");
    ObjectNode old = ((ArrayNode) parent.at("/scopedRelations/liveAmendments")).addObject()
        .put("itemRef","native:atom:old").put("atomRef","atom:old").put("questionRef","question:old")
        .put("recordRef","entry").put("field","meaning").put("before","Original").put("after","First accepted")
        .put("proposalTaskRef","old-read").put("checkTaskRef","old-check");
    old.putArray("evidence").addObject().put("unitRef","save::source").put("startLine",1).put("endLine",2);
    old.withArray("evidence").addObject().put("unitRef","update::source").put("startLine",4).put("endLine",5);
    addHistoryPositions(old,"old");
    ObjectNode current = parent.deepCopy();
    ((ObjectNode) current.at("/effectiveCatalog/objects/0")).put("meaning","Second accepted");
    ObjectNode next = old.deepCopy().put("itemRef","native:atom:next").put("atomRef","atom:next").put("questionRef","question:next")
        .put("before","First accepted").put("after","Second accepted")
        .put("proposalTaskRef","next-read").put("checkTaskRef","next-check");
    next.putArray("evidence").addObject().put("unitRef","update::source").put("startLine",1).put("endLine",9);
    addHistoryPositions(next,"next");
    ((ArrayNode) current.at("/scopedRelations/liveAmendments")).add(next);
    ((ArrayNode) current.at("/scopedRelations/liveQuestionDispositions")).addObject()
        .put("questionRef","question:next").putArray("acceptedItemRefs").add("native:atom:next");
    ObjectNode selection = n.objectNode().put("oldItemRef","native:atom:old").put("oldCitationIndex",1)
        .put("successorItemRef","native:atom:next").put("successorCitationIndex",0);
    ObjectNode physicalOld = n.objectNode().put("unitRef","update::source").put("snapshot","frozen").put("path","src/Device.java")
        .put("sha256","a".repeat(64)).put("unitStart",60).put("unitEnd",68).put("start",63).put("end",64);
    ObjectNode physicalNew = physicalOld.deepCopy().put("start",60).put("end",68);
    var method = OntologyReviewedComposition.class.getDeclaredMethod("projectEvidenceHistory",
        ObjectNode.class,ObjectNode.class,ObjectNode.class,ObjectNode.class,ObjectNode.class,ObjectNode.class);
    method.setAccessible(true);
    ObjectNode result = (ObjectNode) method.invoke(null,ancestor,parent,current,selection,physicalOld,physicalNew);
    assertThat(result.path("effectiveCatalog")).isEqualTo(current.path("effectiveCatalog"));
    assertThat(result.at("/scopedRelations/liveAmendments")).isEqualTo(current.at("/scopedRelations/liveAmendments"));
    assertThat(result.at("/scopedRelations/evidenceIndex/0/status").asText()).isEqualTo("CURRENT");
    assertThat(result.at("/scopedRelations/evidenceIndex/1/status").asText()).isEqualTo("HISTORICAL");
    assertThat(result.at("/scopedRelations/evidenceIndex/2/status").asText()).isEqualTo("CURRENT");
    assertThat(result.at("/scopedRelations/evidenceSupersessions/0/newEvidence")).hasSize(1);
    assertThat(current.at("/scopedRelations/evidenceIndex").isMissingNode()).isTrue();
    assertThatThrownBy(() -> method.invoke(null,ancestor,parent,current,selection,physicalOld,
        physicalNew.deepCopy().put("path","src/Other.java")))
        .hasCauseInstanceOf(IllegalArgumentException.class);
    assertThatThrownBy(() -> method.invoke(null,ancestor,parent,current,selection.deepCopy().put("oldCitationIndex",0),
        physicalOld,physicalNew)).hasCauseInstanceOf(IllegalArgumentException.class);
    assertThatThrownBy(() -> method.invoke(null,ancestor,parent,result,selection,physicalOld,physicalNew))
        .hasCauseInstanceOf(IllegalArgumentException.class);
    assertThatThrownBy(() -> method.invoke(null,parent,parent,current,selection,physicalOld,physicalNew))
        .hasCauseInstanceOf(IllegalArgumentException.class);
  }

  private static void addHistoryPositions(ObjectNode item, String key) {
    ArrayNode positions = item.putArray("sourcePositions");
    for (String role : java.util.List.of("read","check")) {
      positions.addObject().put("taskRef",key+"-"+role)
          .put("pointer",role.equals("read") ? "/questionAnswers/question/statements/0" : "/atomicReviews/atom:"+key)
          .put("responseSha256","a".repeat(64)).put("rawCaptureSha256","b".repeat(64)).put("valueSha256","c".repeat(64));
    }
  }

  @Test
  void existingRecordFieldAmendmentWorksInV2() {
    ArrayNode statements=OntologyReviewedCompositionTest.N.arrayNode();
    ObjectNode field=OntologyReviewedCompositionTest.N.objectNode().put("kind","RECORD_FIELD").put("targetRef","entry")
        .put("field","meaning").put("value","V2 supported meaning").put("scope","selected scope");
    field.putArray("evidence").addObject().put("unitRef","source-1::source").put("startLine",1).put("endLine",1); statements.add(field);
    var f=fixture(statements,"PROPOSE"); ObjectNode result=OntologyScopedLiveAdoptionTest.project(f.base().view(),f.input(),f.base().sources());
    assertThat(result.at("/effectiveCatalog/objects/0/meaning").asText()).isEqualTo("V2 supported meaning");
    assertThat(result.at("/scopedRelations/liveQuestionDispositions/0/acceptedItemRefs")).hasSize(1);
  }

  @Test
  void explicitBoundaryRolesDoNotGenerateAnExtraRelation() {
    ArrayNode statements=OntologyReviewedCompositionTest.N.arrayNode(); ObjectNode boundary=statement("OBJECT_BOUNDARY").put("decision","PART_WHOLE").put("partRef","entry").put("wholeRef","session");
    boundary.putArray("relatedObjectRefs").add("session"); statements.add(boundary);
    var f=fixture(statements,"PROPOSE"); ObjectNode result=OntologyScopedLiveAdoptionTest.project(f.base().view(),f.input(),f.base().sources());
    assertThat(result.at("/scopedRelations/boundaryDecisions/0/partRef").asText()).isEqualTo("entry");
    assertThat(result.at("/scopedRelations/boundaryDecisions/0/wholeRef").asText()).isEqualTo("session");
    assertThat(result.at("/scopedRelations/adoptedItems")).hasSize(2);
  }

  @Test
  void mixedIndependentlyReviewedFiniteStatementsAreProjected() {
    ArrayNode statements = OntologyReviewedCompositionTest.N.arrayNode();
    ObjectNode boundary=statement("OBJECT_BOUNDARY").put("decision","INDEPENDENT_WITH_ASSOCIATIONS");
    boundary.putArray("relatedObjectRefs").add("session"); statements.add(boundary);
    ObjectNode relation=statement("RELATION_FACT").put("relationKind","ASSOCIATION").put("fromRef","entry").put("toRef","session"); statements.add(relation);
    ObjectNode facet=statement("RELATION_FACET").put("ownerRelationRef","relation:existing").put("facet","CONDITION");
    facet.putArray("operationRefs").add("operation:query"); facet.putArray("connections"); statements.add(facet);
    ObjectNode display=statement("DISPLAY_SUGGESTION").put("mode","RELATED_PANEL"); display.putArray("relatedObjectRefs").add("session"); display.putNull("compositionRef"); statements.add(display);
    var f=fixture(statements,"PROPOSE"); ObjectNode before=f.base().view().deepCopy();
    ObjectNode result=OntologyScopedLiveAdoptionTest.project(f.base().view(),f.input(),f.base().sources());
    assertThat(result.at("/scopedRelations/boundaryDecisions")).hasSize(1);
    assertThat(result.at("/scopedRelations/adoptedItems")).hasSize(3);
    assertThat(result.at("/scopedRelations/facets")).hasSize(1);
    assertThat(result.at("/scopedRelations/displaySuggestions")).hasSize(1);
    assertThat(result.at("/scopedRelations/liveQuestionDispositions/0/outcome").asText()).isEqualTo("PROPOSE");
    assertThat(result.at("/scopedRelations/liveQuestionDispositions/0/acceptedItemRefs")).hasSize(4);
    assertThat(result.at("/scopedRelations/adoptedItems/0")).isEqualTo(before.at("/scopedRelations/adoptedItems/0"));
    assertThat(f.base().view()).isEqualTo(before);
  }

  @Test
  void unresolvedQuestionWithoutItemsRemainsVisible() {
    var f=fixture(OntologyReviewedCompositionTest.N.arrayNode(),"UNRESOLVED");
    ObjectNode result=OntologyScopedLiveAdoptionTest.project(f.base().view(),f.input(),f.base().sources());
    JsonNode disposition=result.at("/scopedRelations/liveQuestionDispositions/0");
    assertThat(disposition.path("questionRef").asText()).isEqualTo(QUESTION);
    assertThat(disposition.path("problem").asText()).isEqualTo("Confirm the meaning from the supplied source unit.");
    assertThat(disposition.path("targetRefs")).containsExactly(OntologyReviewedCompositionTest.N.textNode("entry"),OntologyReviewedCompositionTest.N.textNode("session"));
    assertThat(disposition.path("outcome").asText()).isEqualTo("UNRESOLVED");
    assertThat(disposition.path("acceptedItemRefs")).isEmpty();
    assertThat(disposition.path("missingSources")).containsExactly(OntologyReviewedCompositionTest.N.textNode("Specific source is missing"));
    assertThat(disposition.path("unansweredRequirements")).hasSize(1);
  }

  @Test
  void blockedScopeQuestionRemainsUnresolvedBesideACompletedScope() {
    ArrayNode statements = OntologyReviewedCompositionTest.N.arrayNode();
    statements.add(statement("RELATION_FACT").put("relationKind", "ASSOCIATION")
        .put("fromRef", "entry").put("toRef", "session"));
    var f = v3Fixture(statements, "PROPOSE");
    ObjectNode blocked = f.input().withArray("scopeObservations").addObject()
        .put("scopeRef", "scope:blocked").put("state", "BLOCKED")
        .put("reason", "SEMANTIC_DEPENDENCY_UNRESOLVED");
    ObjectNode question = blocked.putArray("questions").addObject()
        .put("questionRef", "question:blocked-meaning").put("problem", "Confirm the meaning with complete source scope.");
    question.putArray("targetRefs").add("entry");
    question.putArray("requestedFacets").add("meaning");
    question.putArray("operationRefs");
    blocked.putArray("taskRefs");

    ObjectNode result = OntologyScopedLiveAdoptionTest.project(f.base().view(), f.input(), f.base().sources());

    assertThat(result.at("/scopedRelations/adoptedItems")).hasSize(f.base().view().at("/scopedRelations/adoptedItems").size() + 1);
    JsonNode disposition = dispositionFor(result, "question:blocked-meaning");
    assertThat(disposition.path("outcome").asText()).isEqualTo("UNRESOLVED");
    assertThat(disposition.path("acceptedItemRefs")).isEmpty();
    assertThat(disposition.at("/reasons/0/code").asText()).isEqualTo("SEMANTIC_DEPENDENCY_UNRESOLVED");
  }

  @Test
  void unsafePublicAtomIsIsolatedWithoutLeakingItsClaimOrErasingSibling() {
    ArrayNode statements = OntologyReviewedCompositionTest.N.arrayNode();
    statements.add(statement("RELATION_FACT").put("relationKind", "ASSOCIATION")
        .put("fromRef", "entry").put("toRef", "session"));
    ObjectNode unsafe = statement("RELATION_FACET").put("ownerRelationRef", "relation:existing")
        .put("facet", "ACTION");
    unsafe.putArray("operationRefs").add("operation:query");
    unsafe.putArray("connections");
    unsafe.put("text", "PRIVATE-PATH-MARKER /Users/example/private/source.java");
    statements.add(unsafe);
    var f = v3Fixture(statements, "PROPOSE");

    ObjectNode result = OntologyScopedLiveAdoptionTest.project(f.base().view(), f.input(), f.base().sources());

    assertThat(result.at("/scopedRelations/adoptedItems")).hasSize(f.base().view().at("/scopedRelations/adoptedItems").size() + 1);
    JsonNode badCandidate = result.at("/scopedRelations/liveCandidates/1");
    assertThat(badCandidate.path("disposition").asText()).isEqualTo("ISOLATED");
    assertThat(badCandidate.path("reason").asText()).isEqualTo("PUBLIC_CONTENT_UNSAFE");
    assertThat(badCandidate.has("statement")).isFalse();
    assertThat(result.toString()).doesNotContain("PRIVATE-PATH-MARKER", "/Users/example/private/source.java");
  }

  @Test
  void v3ReplacesOnlyTheSelectedAcceptedCitationWithoutChangingItsBusinessValue() {
    ArrayNode fieldStatement = OntologyReviewedCompositionTest.N.arrayNode();
    fieldStatement.add(recordField("A supported meaning"));
    var parent = v3Fixture(fieldStatement, "PROPOSE");
    ObjectNode parentView = OntologyScopedLiveAdoptionTest.project(
        parent.base().view(), parent.input(), parent.base().sources());
    String oldItemRef = parentView.at("/scopedRelations/liveAmendments/0/itemRef").asText();
    String currentMeaning = parentView.at("/effectiveCatalog/objects/0/meaning").asText();

    var child = v3Fixture(fieldStatement.deepCopy(), "PROPOSE");
    ObjectNode childInput = child.input();
    ObjectNode currentEntry = (ObjectNode) parentView.at("/effectiveCatalog/objects/0");
    ((ObjectNode) childInput.path("recordPreimages")).put(
        "entry", OntologyReviewedCompositionTest.canonicalHash(currentEntry));
    ObjectNode secondPhysicalUnit = (ObjectNode) childInput.path("sourceUnits").get(0).deepCopy();
    secondPhysicalUnit.put("id", "source-2");
    childInput.withArray("sourceUnits").add(secondPhysicalUnit);

    ArrayNode rows = (ArrayNode) childInput.at("/sessions/0/readings");
    ObjectNode proposal = (ObjectNode) rows.get(0).at("/outcome/response").deepCopy();
    setFirstEvidenceUnit(proposal, "source-2::source");
    ObjectNode readInput = input((ObjectNode) rows.get(0));
    bindSecondPhysicalUnit(readInput, currentEntry);
    ObjectNode readMap = (ObjectNode) rows.get(0).at("/outcome/metadata/sourceMap").deepCopy();
    rows.set(0, OntologyScopedLiveAdoptionTest.nativeRow("READ", readInput, readMap, proposal));

    ObjectNode checkInput = input((ObjectNode) rows.get(1));
    bindSecondPhysicalUnit(checkInput, currentEntry);
    checkInput.set("actualProposal", proposal.deepCopy());
    ArrayNode atoms = OntologyRefinementMaterial.scopedLiveAtoms(proposal);
    checkInput.set("atoms", atoms);
    ObjectNode review = (ObjectNode) rows.get(1).at("/outcome/response").deepCopy();
    ObjectNode reviews = (ObjectNode) review.path("atomicReviews");
    ObjectNode verdict = (ObjectNode) reviews.elements().next().deepCopy();
    reviews.removeAll();
    ((ObjectNode) verdict.path("evidence").get(0)).put("unitRef", "source-2::source");
    reviews.set(atoms.get(0).path("atomRef").asText(), verdict);
    ObjectNode checkMap = (ObjectNode) rows.get(1).at("/outcome/metadata/sourceMap").deepCopy();
    rows.set(1, OntologyScopedLiveAdoptionTest.nativeRow("CHECK", checkInput, checkMap, review));

    childInput.withArray("evidenceReplacements").addObject()
        .put("questionRef", QUESTION).put("oldItemRef", oldItemRef).put("oldCitationIndex", 0);
    ObjectNode result = OntologyScopedLiveAdoptionTest.project(parentView, childInput, child.base().sources());

    assertThat(result.at("/effectiveCatalog/objects/0/meaning").asText()).isEqualTo(currentMeaning);
    JsonNode replacement = result.at("/scopedRelations/evidenceSupersessions/0");
    assertThat(replacement.path("questionRef").asText()).isEqualTo(QUESTION);
    assertThat(replacement.path("oldItemRef").asText()).isEqualTo(oldItemRef);
    assertThat(replacement.path("oldCitationIndex").asInt(-1)).isZero();
    assertThat(replacement.path("newItemRef").asText()).startsWith("native:");
  }

  @Test
  void replacementFreezeBindsAnExistingCurrentCitationAndRejectsRetiredOrWrongSlots() {
    ArrayNode statements = OntologyReviewedCompositionTest.N.arrayNode().add(recordField("A supported meaning"));
    var f = v3Fixture(statements,"PROPOSE");
    ObjectNode view = OntologyScopedLiveAdoptionTest.project(f.base().view(),f.input(),f.base().sources());
    String oldRef = view.at("/scopedRelations/liveAmendments/0/itemRef").asText();
    ObjectNode catalog = OntologyReviewedCompositionTest.N.objectNode(); catalog.set("derivedView",view);
    ObjectNode declaration = OntologyReviewedCompositionTest.N.objectNode();
    ObjectNode group = declaration.putArray("scopes").addObject();
    ObjectNode question = group.putArray("questions").addObject().put("questionRef",QUESTION);
    question.putArray("targetRefs").add("entry");
    ObjectNode permission = group.putArray("allowedChanges").addObject().put("recordRef","entry");
    permission.putArray("fields").add("meaning"); permission.putArray("statementKinds").add("RECORD_FIELD");
    ObjectNode selector = group.putArray("evidenceReplacements").addObject().put("questionRef",QUESTION)
        .put("oldItemRef",oldRef).put("oldCitationIndex",0);
    ArrayNode witnesses = OntologyReviewedComposition.freezeLiveReplacementWitnesses(catalog,declaration);
    assertThat(witnesses).hasSize(1);
    JsonNode old = view.at("/scopedRelations/liveAmendments/0");
    ObjectNode expected = OntologyReviewedCompositionTest.N.objectNode().put("questionRef",QUESTION)
        .put("oldItemRef",oldRef).put("oldCitationIndex",0).put("recordRef","entry").put("field","meaning")
        .put("oldItemSha256",OntologyReviewedCompositionTest.canonicalHash(old))
        .put("oldCitationSha256",OntologyReviewedCompositionTest.canonicalHash(old.path("evidence").get(0)))
        .put("recordPreimageSha256",OntologyReviewedCompositionTest.canonicalHash(view.at("/effectiveCatalog/objects/0")));
    expected.set("oldSourcePositions",old.path("sourcePositions").deepCopy());
    assertThat(witnesses.get(0)).isEqualTo(expected);
    selector.put("oldCitationIndex",1);
    assertThatThrownBy(() -> OntologyReviewedComposition.freezeLiveReplacementWitnesses(catalog,declaration))
        .isInstanceOf(IllegalArgumentException.class);
    selector.put("oldCitationIndex",0);
    view.withObject("/scopedRelations").withArray("evidenceSupersessions").addObject()
        .put("oldItemRef",oldRef).put("oldCitationIndex",0);
    assertThatThrownBy(() -> OntologyReviewedComposition.freezeLiveReplacementWitnesses(catalog,declaration))
        .isInstanceOf(IllegalArgumentException.class);
  }

  @Test
  void blockedReplacementKeepsItsOldCitationWhileIndependentSiblingIsAdopted() {
    ArrayNode oldStatements = OntologyReviewedCompositionTest.N.arrayNode().add(recordField("A supported meaning"));
    var parent = v3Fixture(oldStatements,"PROPOSE");
    ObjectNode parentView = OntologyScopedLiveAdoptionTest.project(parent.base().view(),parent.input(),parent.base().sources());
    String oldRef = parentView.at("/scopedRelations/liveAmendments/0/itemRef").asText();
    ObjectNode currentEntry = (ObjectNode) parentView.at("/effectiveCatalog/objects/0");

    ArrayNode sibling = OntologyReviewedCompositionTest.N.arrayNode();
    sibling.add(statement("RELATION_FACT").put("relationKind","ASSOCIATION").put("fromRef","entry").put("toRef","session"));
    var child = v3Fixture(sibling,"PROPOSE");
    ((ObjectNode) child.input().path("recordPreimages")).put("entry",OntologyReviewedCompositionTest.canonicalHash(currentEntry));
    ArrayNode rows = (ArrayNode) child.input().at("/sessions/0/readings");
    for (int i=0;i<rows.size();i++) {
      ObjectNode row = (ObjectNode) rows.get(i), material = input(row);
      ((ObjectNode) material.path("records").get(0)).set("value",currentEntry.deepCopy());
      ObjectNode map = (ObjectNode) row.at("/outcome/metadata/sourceMap").deepCopy();
      ObjectNode response = (ObjectNode) row.at("/outcome/response").deepCopy();
      rows.set(i,OntologyScopedLiveAdoptionTest.nativeRow(i==0?"READ":"CHECK",material,map,response));
    }
    ObjectNode blocked = child.input().withArray("scopeObservations").addObject().put("scopeRef","scope:blocked")
        .put("state","BLOCKED").put("reason","SEMANTIC_DEPENDENCY_UNRESOLVED");
    ObjectNode question = blocked.putArray("questions").addObject().put("questionRef","question:blocked-replacement")
        .put("problem","Review the original evidence.");
    question.putArray("targetRefs").add("entry"); question.putArray("requestedFacets").add("meaning"); question.putArray("operationRefs");
    blocked.putArray("taskRefs");
    child.input().withArray("evidenceReplacements").addObject().put("questionRef","question:blocked-replacement")
        .put("oldItemRef",oldRef).put("oldCitationIndex",0);

    ObjectNode result = OntologyScopedLiveAdoptionTest.project(parentView,child.input(),child.base().sources());
    assertThat(result.at("/scopedRelations/adoptedItems")).hasSize(parentView.at("/scopedRelations/adoptedItems").size()+1);
    assertThat(dispositionFor(result,"question:blocked-replacement").path("status").asText()).isEqualTo("UNRESOLVED");
    assertThat(result.at("/scopedRelations/evidenceSupersessions")).isEmpty();
    assertThat(result.at("/scopedRelations/evidenceIndex/0/itemRef").asText()).isEqualTo(oldRef);
    assertThat(result.at("/scopedRelations/evidenceIndex/0/status").asText()).isEqualTo("CURRENT");
  }

  @Test
  void unrelatedAcceptedClaimDoesNotResolveAnUnfulfilledReplacementQuestion() {
    ArrayNode oldStatements = OntologyReviewedCompositionTest.N.arrayNode().add(recordField("A supported meaning"));
    var parent = v3Fixture(oldStatements,"PROPOSE");
    ObjectNode parentView = OntologyScopedLiveAdoptionTest.project(parent.base().view(),parent.input(),parent.base().sources());
    String oldRef = parentView.at("/scopedRelations/liveAmendments/0/itemRef").asText();
    ObjectNode currentEntry = (ObjectNode) parentView.at("/effectiveCatalog/objects/0");
    ArrayNode sibling = OntologyReviewedCompositionTest.N.arrayNode();
    sibling.add(statement("RELATION_FACT").put("relationKind","ASSOCIATION").put("fromRef","entry").put("toRef","session"));
    var child = v3Fixture(sibling,"PROPOSE");
    ((ObjectNode) child.input().path("recordPreimages")).put("entry",OntologyReviewedCompositionTest.canonicalHash(currentEntry));
    ArrayNode rows = (ArrayNode) child.input().at("/sessions/0/readings");
    for (int i=0;i<rows.size();i++) {
      ObjectNode row = (ObjectNode) rows.get(i), material = input(row);
      ((ObjectNode) material.path("records").get(0)).set("value",currentEntry.deepCopy());
      ObjectNode map = (ObjectNode) row.at("/outcome/metadata/sourceMap").deepCopy();
      ObjectNode response = (ObjectNode) row.at("/outcome/response").deepCopy();
      rows.set(i,OntologyScopedLiveAdoptionTest.nativeRow(i==0?"READ":"CHECK",material,map,response));
    }
    ObjectNode observation = child.input().withArray("scopeObservations").addObject()
        .put("scopeRef",child.input().at("/sessions/0/sessionRef").asText()).put("state","CHECKED").put("reason","CHECKED");
    observation.set("questions",input((ObjectNode) rows.get(0)).path("questions").deepCopy());
    observation.set("taskRefs",child.input().path("executionTaskRefs").deepCopy());
    child.input().withArray("evidenceReplacements").addObject().put("questionRef",QUESTION)
        .put("oldItemRef",oldRef).put("oldCitationIndex",0);

    ObjectNode result = OntologyScopedLiveAdoptionTest.project(parentView,child.input(),child.base().sources());
    assertThat(result.at("/scopedRelations/currentQuestionDispositions/0/status").asText()).isEqualTo("PARTIAL");
    assertThat(result.at("/scopedRelations/currentQuestionDispositions/0/reasons").toString())
        .contains("EVIDENCE_REPLACEMENT_UNRESOLVED");
    assertThat(result.at("/scopedRelations/evidenceIndex/0/status").asText()).isEqualTo("CURRENT");
  }

  @Test
  void changedReplacementValueIsIsolatedWithoutErasingAnIndependentClaim() {
    assertRejectedReplacementPreservesSibling(true);
  }

  @Test
  void identicalOldCitationIsIsolatedWithoutErasingAnIndependentClaim() {
    assertRejectedReplacementPreservesSibling(false);
  }

  private static void assertRejectedReplacementPreservesSibling(boolean changedValue) {
    ArrayNode oldStatements = OntologyReviewedCompositionTest.N.arrayNode().add(recordField("A supported meaning"));
    var parent = v3Fixture(oldStatements,"PROPOSE");
    ObjectNode parentView = OntologyScopedLiveAdoptionTest.project(parent.base().view(),parent.input(),parent.base().sources());
    String oldRef = parentView.at("/scopedRelations/liveAmendments/0/itemRef").asText();
    ObjectNode currentEntry = (ObjectNode) parentView.at("/effectiveCatalog/objects/0");
    ArrayNode statements = OntologyReviewedCompositionTest.N.arrayNode();
    statements.add(recordField(changedValue?"Different meaning":"A supported meaning"));
    statements.add(statement("RELATION_FACT").put("relationKind","ASSOCIATION").put("fromRef","entry").put("toRef","session"));
    var child = v3Fixture(statements,"PROPOSE");
    ((ObjectNode) child.input().path("recordPreimages")).put("entry",OntologyReviewedCompositionTest.canonicalHash(currentEntry));
    ObjectNode extra = (ObjectNode) child.input().path("sourceUnits").get(0).deepCopy();
    extra.put("id","source-2"); child.input().withArray("sourceUnits").add(extra);
    ArrayNode rows = (ArrayNode) child.input().at("/sessions/0/readings");
    ObjectNode proposal = (ObjectNode) rows.get(0).at("/outcome/response").deepCopy();
    if (changedValue) setFirstEvidenceUnit(proposal,"source-2::source");
    ObjectNode readInput = input((ObjectNode) rows.get(0)); bindSecondPhysicalUnit(readInput,currentEntry);
    ObjectNode readMap = (ObjectNode) rows.get(0).at("/outcome/metadata/sourceMap").deepCopy();
    rows.set(0,OntologyScopedLiveAdoptionTest.nativeRow("READ",readInput,readMap,proposal));
    ObjectNode checkInput = input((ObjectNode) rows.get(1)); bindSecondPhysicalUnit(checkInput,currentEntry);
    checkInput.set("actualProposal",proposal.deepCopy());
    ArrayNode atoms = OntologyRefinementMaterial.scopedLiveAtoms(proposal); checkInput.set("atoms",atoms);
    ObjectNode review = (ObjectNode) rows.get(1).at("/outcome/response").deepCopy();
    ObjectNode reviews = (ObjectNode) review.path("atomicReviews");
    ObjectNode verdict = (ObjectNode) reviews.elements().next().deepCopy(); reviews.removeAll();
    for (JsonNode atom : atoms) reviews.set(atom.path("atomRef").asText(),verdict.deepCopy());
    ObjectNode checkMap = (ObjectNode) rows.get(1).at("/outcome/metadata/sourceMap").deepCopy();
    rows.set(1,OntologyScopedLiveAdoptionTest.nativeRow("CHECK",checkInput,checkMap,review));
    ObjectNode observation = child.input().withArray("scopeObservations").addObject()
        .put("scopeRef",child.input().at("/sessions/0/sessionRef").asText()).put("state","CHECKED").put("reason","CHECKED");
    observation.set("questions",readInput.path("questions").deepCopy());
    observation.set("taskRefs",child.input().path("executionTaskRefs").deepCopy());
    child.input().withArray("evidenceReplacements").addObject().put("questionRef",QUESTION)
        .put("oldItemRef",oldRef).put("oldCitationIndex",0);

    ObjectNode result = OntologyScopedLiveAdoptionTest.project(parentView,child.input(),child.base().sources());
    assertThat(result.at("/effectiveCatalog")).isEqualTo(parentView.at("/effectiveCatalog"));
    assertThat(result.at("/scopedRelations/adoptedItems")).hasSize(parentView.at("/scopedRelations/adoptedItems").size()+1);
    assertThat(result.at("/scopedRelations/evidenceSupersessions")).isEmpty();
    assertThat(result.at("/scopedRelations/evidenceIndex/0/status").asText()).isEqualTo("CURRENT");
    assertThat(result.at("/scopedRelations/liveCandidates").toString()).contains("EVIDENCE_REPLACEMENT_MISMATCH");
    assertThat(result.at("/scopedRelations/currentQuestionDispositions/0/status").asText()).isEqualTo("PARTIAL");
  }

  @Test
  void unsupportedNestAndWrongOperationAreIsolatedWithoutErasingAssociation() {
    ArrayNode statements=OntologyReviewedCompositionTest.N.arrayNode();
    statements.add(statement("RELATION_FACT").put("relationKind","ASSOCIATION").put("fromRef","entry").put("toRef","session"));
    ObjectNode facet=statement("RELATION_FACET").put("ownerRelationRef","relation:existing").put("facet","CONDITION");
    facet.putArray("operationRefs").add("operation:save"); facet.putArray("connections"); statements.add(facet);
    ObjectNode display=statement("DISPLAY_SUGGESTION").put("mode","NEST"); display.putArray("relatedObjectRefs").add("session"); display.put("compositionRef","relation:existing"); statements.add(display);
    var f=fixture(statements,"PROPOSE",true); ObjectNode result=OntologyScopedLiveAdoptionTest.project(f.base().view(),f.input(),f.base().sources());
    assertThat(result.at("/scopedRelations/adoptedItems")).hasSize(3);
    assertThat(result.at("/scopedRelations/facets")).isEmpty();
    assertThat(result.at("/scopedRelations/displaySuggestions")).isEmpty();
    assertThat(result.at("/scopedRelations/liveQuestionDispositions/0/isolatedAtomRefs")).hasSize(1);
    assertThat(result.at("/scopedRelations/liveQuestionDispositions/0/unsupportedAtomRefs")).hasSize(1);
  }

  @Test
  void notEstablishedIsALimitationAndNeverAnOppositeRelation() {
    ArrayNode statements=OntologyReviewedCompositionTest.N.arrayNode(); ObjectNode boundary=statement("OBJECT_BOUNDARY").put("decision","NOT_ESTABLISHED");
    boundary.putArray("relatedObjectRefs").add("session"); statements.add(boundary);
    var f=fixture(statements,"PROPOSE"); ObjectNode result=OntologyScopedLiveAdoptionTest.project(f.base().view(),f.input(),f.base().sources());
    assertThat(result.at("/scopedRelations/boundaryDecisions/0/boundaryDecision").asText()).isEqualTo("NOT_ESTABLISHED");
    assertThat(result.at("/scopedRelations/adoptedItems")).hasSize(2);
    assertThat(result.at("/scopedRelations/liveQuestionDispositions/0/status").asText()).isEqualTo("PARTIAL");
    assertThat(result.at("/scopedRelations/liveQuestionDispositions/0/reasons/0/code").asText()).isEqualTo("BOUNDARY_NOT_ESTABLISHED");
  }

  @Test
  void questionTextPreservesBusinessSlashButRedactsPrivatePath() {
    var f=fixture(OntologyReviewedCompositionTest.N.arrayNode(),"UNRESOLVED");
    ArrayNode rows=(ArrayNode)f.input().at("/sessions/0/readings"); ObjectNode read=input((ObjectNode)rows.get(0));
    ObjectNode proposal=(ObjectNode)rows.get(0).at("/outcome/response").deepCopy(),answer=(ObjectNode)proposal.path("questionAnswers").path(QUESTION);
    answer.putArray("missingSources").add("数量/金额").add("/Users/example/private/source.java");
    ObjectNode readMap=(ObjectNode)rows.get(0).at("/outcome/metadata/sourceMap").deepCopy(); rows.set(0,OntologyScopedLiveAdoptionTest.nativeRow("READ",read,readMap,proposal));
    ObjectNode check=input((ObjectNode)rows.get(1)); check.set("actualProposal",proposal); check.set("atoms",OntologyRefinementMaterial.scopedLiveAtoms(proposal));
    ObjectNode checkMap=(ObjectNode)rows.get(1).at("/outcome/metadata/sourceMap").deepCopy(),review=(ObjectNode)rows.get(1).at("/outcome/response").deepCopy();
    rows.set(1,OntologyScopedLiveAdoptionTest.nativeRow("CHECK",check,checkMap,review));
    ObjectNode result=OntologyScopedLiveAdoptionTest.project(f.base().view(),f.input(),f.base().sources());
    assertThat(result.at("/scopedRelations/liveQuestionDispositions/0/missingSources/0").asText()).isEqualTo("数量/金额");
    assertThat(result.at("/scopedRelations/liveQuestionDispositions/0/missingSources/1").asText()).isEqualTo("[PATH_REDACTED]");
  }

  @Test
  void embeddedConnectionsRemainExplicitlyModelReviewed() {
    ArrayNode statements=OntologyReviewedCompositionTest.N.arrayNode();
    ObjectNode facet=statement("RELATION_FACET").put("ownerRelationRef","relation:existing").put("facet","CONDITION");
    facet.putArray("operationRefs").add("operation:query");
    facet.putArray("connections").addObject().put("sourceField","entry.sourceId").put("targetField","session.id").put("meaning","A model-reviewed field link");
    statements.add(facet); var f=fixture(statements,"PROPOSE");
    ObjectNode result=OntologyScopedLiveAdoptionTest.project(f.base().view(),f.input(),f.base().sources());
    assertThat(result.at("/scopedRelations/facets/0/fieldBindingCheck").asText()).isEqualTo("MODEL_REVIEWED_NOT_MACHINE_PROVEN");
  }

  @Test
  void identicalRelationAcrossLaterCorrectionRetainsOneFactAndBothWitnesses() {
    var f=repeatedRelationFixture(false); ObjectNode result=OntologyScopedLiveAdoptionTest.project(f.base().view(),f.input(),f.base().sources());
    assertThat(result.at("/scopedRelations/adoptedItems")).hasSize(3);
    String first=result.at("/scopedRelations/liveQuestionDispositions/0/acceptedItemRefs/0").asText();
    assertThat(result.at("/scopedRelations/liveQuestionDispositions/1/acceptedItemRefs/0").asText()).isEqualTo(first);
    assertThat(result.at("/scopedRelations/adoptedItems/2/sourcePositions")).hasSize(4);
    assertThat(result.at("/scopedRelations/adoptedItems/2/sourcePositions/2/taskRef").asText()).isEqualTo("correct-task");
    assertThat(result.at("/scopedRelations/adoptedItems/2/sourcePositions/3/taskRef").asText()).isEqualTo("check-correction-task");
  }

  @Test
  void differentRelationClaimAcrossCorrectionDoesNotFold() {
    var f=repeatedRelationFixture(true); ObjectNode result=OntologyScopedLiveAdoptionTest.project(f.base().view(),f.input(),f.base().sources());
    assertThat(result.at("/scopedRelations/adoptedItems")).hasSize(4);
    assertThat(result.at("/scopedRelations/liveQuestionDispositions/0/acceptedItemRefs/0").asText())
        .isNotEqualTo(result.at("/scopedRelations/liveQuestionDispositions/1/acceptedItemRefs/0").asText());
  }

  private static OntologyScopedLiveAdoptionTest.LiveFixture repeatedRelationFixture(boolean changedText) {
    ArrayNode statements=OntologyReviewedCompositionTest.N.arrayNode();
    statements.add(statement("RELATION_FACT").put("relationKind","ASSOCIATION").put("fromRef","entry").put("toRef","session"));
    var f=fixture(statements,"PROPOSE"); ArrayNode rows=(ArrayNode)f.input().at("/sessions/0/readings");
    ((ArrayNode)f.input().path("executionTaskRefs")).add("correct-task").add("check-correction-task");
    ObjectNode read=input((ObjectNode)rows.get(0)), prior=(ObjectNode)rows.get(0).at("/outcome/response").deepCopy();
    ObjectNode correction=read.deepCopy().put("schemaVersion","scoped-atomic-correction-material-v3").put("taskRef","correct-task");
    correction.set("priorProposal",prior.deepCopy()); correction.putArray("errors"); correction.putArray("lockedRecordRefs");
    ObjectNode correctionMap=(ObjectNode)rows.get(0).at("/outcome/metadata/sourceMap").deepCopy();
    ((ObjectNode)correctionMap.path("scopedReadingTask")).put("stage","CORRECT").put("taskKey","correct-task").putArray("scopeTaskRefs").add("correct-task");
    ObjectNode corrected=prior.deepCopy().put("schemaVersion","scoped-atomic-correction-response-v3").put("taskRef","correct-task");
    if(changedText)((ObjectNode)corrected.at("/questionAnswers/"+QUESTION+"/items/0/statement")).put("text","Different bounded statement");
    rows.add(OntologyScopedLiveAdoptionTest.nativeRow("CORRECT",correction,correctionMap,corrected));
    ObjectNode check=input((ObjectNode)rows.get(1)).put("taskRef","check-correction-task"); check.set("actualProposal",corrected);
    ArrayNode atoms=OntologyRefinementMaterial.scopedLiveAtoms(corrected); check.set("atoms",atoms);
    ObjectNode review=(ObjectNode)rows.get(1).at("/outcome/response").deepCopy(); review.put("taskRef","check-correction-task");
    ObjectNode reviews=(ObjectNode)review.path("atomicReviews"); ObjectNode verdict=(ObjectNode)reviews.elements().next().deepCopy(); reviews.removeAll(); reviews.set(atoms.get(0).path("atomRef").asText(),verdict);
    ObjectNode checkMap=(ObjectNode)rows.get(1).at("/outcome/metadata/sourceMap").deepCopy();
    ((ObjectNode)checkMap.path("scopedReadingTask")).put("taskKey","check-correction-task").putArray("scopeTaskRefs").add("check-correction-task");
    rows.add(OntologyScopedLiveAdoptionTest.nativeRow("CHECK",check,checkMap,review)); return f;
  }

  @Test
  void nestCannotUseLegacyCompositionWithoutExplicitPartWholeRoles() {
    ArrayNode statements=OntologyReviewedCompositionTest.N.arrayNode();
    ObjectNode display=statement("DISPLAY_SUGGESTION").put("mode","NEST"); display.putArray("relatedObjectRefs").add("session"); display.put("compositionRef","relation:existing"); statements.add(display);
    var f=fixture(statements,"PROPOSE",false,true); ObjectNode result=OntologyScopedLiveAdoptionTest.project(f.base().view(),f.input(),f.base().sources());
    assertThat(result.at("/scopedRelations/displaySuggestions")).isEmpty();
    assertThat(result.at("/scopedRelations/liveQuestionDispositions/0/unsupportedAtomRefs")).hasSize(1);
  }

  @Test
  void possibleCycleThroughRolelessLegacyFactRemainsCandidate() {
    ArrayNode statements=OntologyReviewedCompositionTest.N.arrayNode();
    statements.add(statement("RELATION_FACT").put("relationKind","ASSOCIATION").put("fromRef","entry").put("toRef","session"));
    statements.add(statement("RELATION_FACT").put("relationKind","PART_WHOLE").put("fromRef","session").put("toRef","entry"));
    var f=fixture(statements,"PROPOSE",false,true); ObjectNode result=OntologyScopedLiveAdoptionTest.project(f.base().view(),f.input(),f.base().sources());
    assertThat(result.at("/scopedRelations/adoptedItems")).hasSize(3);
    assertThat(result.at("/scopedRelations/liveQuestionDispositions/0/unsupportedAtomRefs")).hasSize(1);
    assertThat(result.at("/scopedRelations/liveQuestionDispositions/0/reasons/0/code").asText()).isEqualTo("PART_WHOLE_ROLE_PROOF_MISSING");
  }

  @Test
  void newlyAcceptedPartWholeFactRecordsExplicitRoles() {
    ArrayNode statements=OntologyReviewedCompositionTest.N.arrayNode();
    statements.add(statement("RELATION_FACT").put("relationKind","PART_WHOLE").put("fromRef","entry").put("toRef","session"));
    var f=fixture(statements,"PROPOSE"); ObjectNode result=OntologyScopedLiveAdoptionTest.project(f.base().view(),f.input(),f.base().sources());
    assertThat(result.at("/scopedRelations/adoptedItems/2/partRef").asText()).isEqualTo("entry");
    assertThat(result.at("/scopedRelations/adoptedItems/2/wholeRef").asText()).isEqualTo("session");
  }

  @Test
  void nestRequiresAnExistingSameScopeCompositionAndCycleIsRejected() {
    ArrayNode statements=OntologyReviewedCompositionTest.N.arrayNode();
    ObjectNode display=statement("DISPLAY_SUGGESTION").put("mode","NEST"); display.putArray("relatedObjectRefs").add("session"); display.put("compositionRef","relation:existing"); statements.add(display);
    statements.add(statement("RELATION_FACT").put("relationKind","PART_WHOLE").put("fromRef","session").put("toRef","entry"));
    var f=fixture(statements,"PROPOSE",false,true,true); ObjectNode result=OntologyScopedLiveAdoptionTest.project(f.base().view(),f.input(),f.base().sources());
    assertThat(result.at("/scopedRelations/displaySuggestions")).hasSize(1);
    assertThat(result.at("/scopedRelations/adoptedItems")).hasSize(2);
    assertThat(result.at("/scopedRelations/liveQuestionDispositions/0/isolatedAtomRefs")).hasSize(1);
  }

  private static ObjectNode statement(String kind) {
    ObjectNode value=OntologyReviewedCompositionTest.N.objectNode().put("kind",kind).put("targetRef","entry").put("scope","selected scope").put("text","Synthetic bounded statement");
    if("OBJECT_BOUNDARY".equals(kind)) { value.putNull("partRef"); value.putNull("wholeRef"); }
    value.putArray("evidence").addObject().put("unitRef","source-1::source").put("startLine",1).put("endLine",1); return value;
  }

  private static ObjectNode recordField(String value) {
    ObjectNode field = statement("RECORD_FIELD").put("field", "meaning").put("value", value);
    field.remove("text");
    return field;
  }

  private static void bindSecondPhysicalUnit(ObjectNode material, ObjectNode currentEntry) {
    ((ObjectNode) material.path("records").get(0)).set("value", currentEntry.deepCopy());
    ObjectNode source = (ObjectNode) material.path("sourceUnits").get(0).deepCopy();
    source.put("sourceRef", "source-2");
    material.withArray("sourceUnits").add(source);
    material.withArray("codeUnits").addObject().put("unitRef", "source-2::source")
        .put("sourceRef", "source-2").put("startLine", 1).put("endLine", 1);
  }

  private static void setFirstEvidenceUnit(ObjectNode proposal, String unitRef) {
    ObjectNode statement = (ObjectNode) proposal.at(
        "/questionAnswers/" + QUESTION + "/items/0/statement");
    ((ObjectNode) statement.path("evidence").get(0)).put("unitRef", unitRef);
  }

  private static OntologyScopedLiveAdoptionTest.LiveFixture fixture(ArrayNode statements,String outcome) {
    return fixture(statements,outcome,false,false);
  }
  private static OntologyScopedLiveAdoptionTest.LiveFixture fixture(ArrayNode statements,String outcome,boolean includeSaveQuestion) {
    return fixture(statements,outcome,includeSaveQuestion,false);
  }
  private static OntologyScopedLiveAdoptionTest.LiveFixture fixture(ArrayNode statements,String outcome,boolean includeSaveQuestion,boolean partWhole) {
    return fixture(statements,outcome,includeSaveQuestion,partWhole,false);
  }
  private static OntologyScopedLiveAdoptionTest.LiveFixture fixture(ArrayNode statements,String outcome,boolean includeSaveQuestion,boolean partWhole,boolean explicitRoles) {
    var f=OntologyScopedLiveAdoptionTest.liveFixture(); f.input().put("schemaVersion","ontology-scoped-reading-input-v2");
    ObjectNode layer=f.base().view().withObject("/scopedRelations");
    layer.putArray("facets"); layer.putArray("boundaryDecisions"); layer.putArray("displaySuggestions");
    ObjectNode existing=layer.withArray("adoptedItems").addObject().put("itemRef","relation:existing").put("kind",partWhole?"PART_WHOLE":"ASSOCIATION")
        .put("fromRef","entry").put("toRef","session").put("scopeRef","scope:synthetic").put("disposition","ADOPTED");
    if(explicitRoles)existing.put("partRef","entry").put("wholeRef","session");
    ObjectNode second=(ObjectNode)f.base().view().at("/effectiveCatalog/objects/1");
    ((ObjectNode)f.input().path("recordPreimages")).put("session",OntologyReviewedCompositionTest.canonicalHash(second));
    ArrayNode rows=(ArrayNode)f.input().at("/sessions/0/readings"); ObjectNode read=input((ObjectNode)rows.get(0));
    read.put("schemaVersion","ontology-scoped-relation-material-v3");
    ObjectNode additional=read.withArray("records").addObject().put("recordRef","session").put("category","objects"); additional.set("value",second.deepCopy());
    ((ObjectNode)read.at("/questions/0")).withArray("targetRefs").add("session");
    ((ObjectNode)read.at("/questions/0")).withArray("operationRefs").add("operation:query");
    if(includeSaveQuestion) {
      ObjectNode q=read.withArray("questions").addObject().put("questionRef","question:save").put("problem","Confirm the save operation.");
      q.putArray("targetRefs").add("entry"); q.putArray("requestedFacets").add("meaning"); q.putArray("operationRefs").add("operation:save");
      ((ObjectNode)f.input().at("/sessions/0")).withArray("questionRefs").add("question:save");
    }
    ArrayNode kinds=((ObjectNode)read.at("/allowedChanges/0")).withArray("statementKinds");
    for(String kind:new String[]{"OBJECT_BOUNDARY","RELATION_FACT","RELATION_FACET","DISPLAY_SUGGESTION"})kinds.add(kind);
    ObjectNode accepted=existing.deepCopy(); accepted.remove("disposition"); read.withArray("acceptedRecords").add(accepted);
    ObjectNode proposal=OntologyReviewedCompositionTest.N.objectNode().put("schemaVersion","ontology-scoped-relation-response-v3").put("taskRef","read-task");
    ObjectNode answer=proposal.putObject("questionAnswers").putObject(QUESTION).put("outcome",outcome); ArrayNode items=answer.putArray("items");
    for(JsonNode statement:statements)items.addObject().put("mode","NEW_STATEMENT").set("statement",statement.deepCopy());
    ArrayNode missing=answer.putArray("missingSources"); if("UNRESOLVED".equals(outcome))missing.add("Specific source is missing");
    if(includeSaveQuestion) { ObjectNode other=((ObjectNode)proposal.path("questionAnswers")).putObject("question:save").put("outcome","UNRESOLVED"); other.putArray("items"); other.putArray("missingSources"); }
    ObjectNode readMap=(ObjectNode)rows.get(0).at("/outcome/metadata/sourceMap").deepCopy();
    ((ObjectNode)readMap.path("scopedReadingTask")).put("protocolVersion","scoped-live-v2");
    rows.set(0,OntologyScopedLiveAdoptionTest.nativeRow("READ",read,readMap,proposal));
    ObjectNode check=read.deepCopy().put("schemaVersion","scoped-atomic-review-material-v3").put("taskRef","check-task");
    check.set("actualProposal",proposal.deepCopy()); ArrayNode atoms=OntologyRefinementMaterial.scopedLiveAtoms(proposal); check.set("atoms",atoms);
    ObjectNode checkMap=readMap.deepCopy(); ((ObjectNode)checkMap.path("scopedReadingTask")).put("stage","CHECK").put("taskKey","check-task").putArray("scopeTaskRefs").add("check-task");
    ObjectNode review=OntologyReviewedCompositionTest.N.objectNode().put("schemaVersion","scoped-atomic-review-response-v3").put("taskRef","check-task"), reviews=review.putObject("atomicReviews");
    for(JsonNode atom:atoms) { ObjectNode verdict=reviews.putObject(atom.path("atomRef").asText()).put("decision","ACCEPT").put("reason","Synthetic source supports this statement");
      verdict.putArray("evidence").addObject().put("unitRef","source-1::source").put("startLine",1).put("endLine",1); }
    ArrayNode missingRequirements=review.putObject("unansweredRequirements").putArray(QUESTION);
    if("UNRESOLVED".equals(outcome))missingRequirements.addObject().put("originalFragment","Confirm the meaning").put("explanation","The cited source is still needed");
    if(includeSaveQuestion)((ObjectNode)review.path("unansweredRequirements")).putArray("question:save");
    rows.set(1,OntologyScopedLiveAdoptionTest.nativeRow("CHECK",check,checkMap,review)); return f;
  }

  private static OntologyScopedLiveAdoptionTest.LiveFixture v3Fixture(ArrayNode statements, String outcome) {
    var f = fixture(statements, outcome);
    f.input().put("schemaVersion", "ontology-scoped-reading-input-v3");
    f.input().putArray("scopeObservations");
    f.input().putArray("evidenceReplacements");
    return f;
  }

  private static JsonNode dispositionFor(ObjectNode view, String questionRef) {
    for (JsonNode disposition : view.at("/scopedRelations/liveQuestionDispositions")) {
      if (questionRef.equals(disposition.path("questionRef").asText())) return disposition;
    }
    throw new AssertionError("missing live disposition for " + questionRef);
  }

  private static ObjectNode input(ObjectNode row) {
    return (ObjectNode)JSON.parseStrictJson(ImmutableBytes.copyOf(Base64.getDecoder().decode(row.at("/outcome/request/inputBase64").asText())));
  }
}
