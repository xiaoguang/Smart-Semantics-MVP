package org.sourceanalysis.app.analysis.knowledge;

import static org.assertj.core.api.Assertions.*;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.junit.jupiter.api.Test;

class OntologyScopedRelationFacetTest {
  @Test void queryConditionCannotBorrowSaveEvidenceAndCorrectSiblingIsRetained() {
    var f=OntologyScopedRelationAdoptionTest.fixture();var i=fullInput(f);var n=OntologyReviewedCompositionTest.N;
    String body="entry.setSessionId(session.getId());";
    var material=n.objectNode().put("schemaVersion","ontology-scoped-relation-material-v1").put("taskRef","scope-check").put("scopeRef","session-work");
    material.putArray("objects").addObject().put("objectRef","entry");material.withArray("objects").addObject().put("objectRef","session");
    material.putArray("evidence").addObject().put("ref","source-1").put("text",body);
    material.withArray("evidence").addObject().put("ref","source-2").put("text",body);
    for(String op:new String[]{"query","save"}) {
      var operation=material.withArray("operations").addObject().put("ref",op);
      operation.putArray("objectRefs").add("entry");operation.putArray("sourceRefs").add(op.equals("query")?"source-2":"source-1");
    }
    material.putArray("questions");material.putArray("priorClaims");
    var prepared=OntologyRefinementMaterial.prepareScopedRelations(material,n.objectNode());
    var response=n.objectNode().put("schemaVersion","ontology-scoped-relation-response-v1").put("taskRef","scope-check").put("scopeRef","session-work");
    for(String id:new String[]{"entry","session"}) {var a=response.withObject("/objectAssessments").putObject(id).put("identityExplanation","");a.putArray("evidence");a.putArray("remainingQuestions");}
    var relation=response.putArray("relationClaims").addObject().put("localKey","r1").put("kind","ASSOCIATION")
        .put("fromRef","entry").put("toRef","session").put("meaning","reviewed scope candidate");
    relation.putNull("existingRelationRef");relation.putNull("referenceDirection");relation.putNull("businessDirection");
    relation.putArray("scopeRefs").add("session-work");relation.putArray("evidence").addObject().put("sourceRef","source-1").put("quote",body);
    for(String field:new String[]{"connections","conditions","actions","results"})relation.putArray(field);
    for(String op:new String[]{"query","save"}) {
      var c=relation.withArray("conditions").addObject().put("localKey",op).put("operationRef",op).put("text","condition for "+op);
      c.putArray("evidence").addObject().put("sourceRef","source-1").put("quote",body);
    }
    response.putArray("constraintClaims");response.putArray("displaySuggestions");response.putArray("issues");
    var row=n.objectNode().put("taskRef","scope-check").put("format","SCOPED_RELATION_V1");
    var units=f.input().path("sourceUnits").deepCopy();((com.fasterxml.jackson.databind.node.ArrayNode)units).add(((ObjectNode)units.get(0)).deepCopy().put("id","source-2"));row.set("sourceUnits",units);row.putNull("review");
    var request=n.objectNode();request.set("input",material);request.set("schema",prepared.schema());
    OntologyReviewedCompositionTest.transport(row,"request",request);OntologyReviewedCompositionTest.transport(row,"response",response);
    var raw=OntologyReviewedCompositionTest.decoded(savedReading(),"rawCapture");var bytes=OntologyReviewedCompositionTest.JSON.encodeCanonical(response).copyToByteArray();
    raw.put("actualBytes",bytes.length).put("capturedBytes",bytes.length).put("capturedSha256",OntologyReviewedCompositionTest.hash(bytes))
        .put("capturedUtf8Base64",java.util.Base64.getEncoder().encodeToString(bytes));OntologyReviewedCompositionTest.transport(row,"rawCapture",raw);
    i.withArray("savedReadings").add(row);var after=fullProject(f.view(),i,f);
    assertThat(after.at("/scopedRelations/facets")).anySatisfy(v->{assertThat(v.at("/originalClaim/operationRef").asText()).isEqualTo("query");assertThat(v.path("operationCheck").asText()).isEqualTo("INVALID");assertThat(v.path("disposition").asText()).isEqualTo("ISOLATED");});
    assertThat(after.at("/scopedRelations/facets")).anySatisfy(v->{assertThat(v.at("/originalClaim/operationRef").asText()).isEqualTo("save");assertThat(v.path("operationCheck").asText()).isEqualTo("VERIFIED");assertThat(v.path("disposition").asText()).isEqualTo("CANDIDATE");});
    assertThat(after.at("/scopedRelations/adoptedItems")).hasSize(1);
  }
  @Test void savedDefinitionCannotQuietlyReplaceTheCurrentEndpointIdentity() {
    var f=OntologyScopedRelationAdoptionTest.fixture();var i=fullInput(f);var saved=savedReading();
    var request=OntologyReviewedCompositionTest.decoded(saved,"request");
    var definition=request.withObject("/input").putArray("definitions").addObject().put("objectRef","entry").putObject("definition");
    definition.put("id","entry").put("name","different object");
    OntologyReviewedCompositionTest.transport(saved,"request",request);i.withArray("savedReadings").add(saved);
    assertThatThrownBy(()->fullProject(f.view(),i,f)).isInstanceOf(IllegalArgumentException.class);
  }
  @Test void historicalScopeFieldDoesNotTurnAnAssociationDecisionIntoComposition() {
    var f=OntologyScopedRelationAdoptionTest.fixture();var i=fullInput(f);var saved=savedReading();
    var answer=OntologyReviewedCompositionTest.decoded(saved,"response");
    ((ObjectNode)answer.at("/byObject/entry/membershipScopes/0")).put("decision","ASSOCIATION");
    OntologyReviewedCompositionTest.transport(saved,"response",answer);
    var raw=OntologyReviewedCompositionTest.decoded(saved,"rawCapture");var bytes=OntologyReviewedCompositionTest.JSON.encodeCanonical(answer).copyToByteArray();
    raw.put("actualBytes",bytes.length).put("capturedBytes",bytes.length).put("capturedSha256",OntologyReviewedCompositionTest.hash(bytes))
        .put("capturedUtf8Base64",java.util.Base64.getEncoder().encodeToString(bytes));
    OntologyReviewedCompositionTest.transport(saved,"rawCapture",raw);i.withArray("savedReadings").add(saved);
    assertThat(fullProject(f.view(),i,f).at("/scopedRelations/candidateItems"))
        .noneSatisfy(v->assertThat(v.path("kind").asText()).isEqualTo("PART_WHOLE"));
  }
  @Test void cumulativeProjectionRetainsPreviouslyAdoptedAssociation() {
    var f = OntologyScopedRelationAdoptionTest.fixture();
    ObjectNode before = OntologyScopedRelationAdoptionTest.project(f);
    var input = fullInput(f); input.withArray("selectedClaims").removeAll();
    ObjectNode after = fullProject(before, input, f);
    assertThat(after.at("/scopedRelations/adoptedItems")).isEqualTo(before.at("/scopedRelations/adoptedItems"));
    assertThat(after.path("effectiveCatalog")).isEqualTo(before.path("effectiveCatalog"));
  }

  @Test void badCitationIsIsolatedWithoutDeletingCorrectConnectionAndUnreviewedComposition() {
    var f = OntologyScopedRelationAdoptionTest.fixture(); var i = fullInput(f);
    ObjectNode saved = savedReading(); i.withArray("savedReadings").add(saved);
    ObjectNode after = fullProject(f.view(), i, f);
    assertThat(after.at("/scopedRelations/adoptedItems")).hasSize(1);
    JsonNode claims = after.at("/scopedRelations/candidateItems");
    assertThat(claims).anySatisfy(v -> assertThat(v.path("kind").asText()).isEqualTo("PART_WHOLE"));
    assertThat(after.at("/scopedRelations/facets")).anySatisfy(v -> {
      assertThat(v.path("facet").asText()).isEqualTo("connectionFields");
      assertThat(v.path("sourceCheck").asText()).isEqualTo("VERIFIED");
      assertThat(v.path("semanticReview").asText()).isEqualTo("NOT_REVIEWED");
    });
    assertThat(after.at("/scopedRelations/citations")).anySatisfy(v -> {
      assertThat(v.path("sourceCheck").asText()).isEqualTo("INVALID");
      assertThat(v.path("reason").asText()).isEqualTo("NON_CONTINUOUS_OR_INVENTED");
    });
  }

  @Test void newlineRecoveryAndAmbiguityAreDifferentAndNeverAutoAccept() {
    var f = OntologyScopedRelationAdoptionTest.fixture();
    assertThat(citation("a\r\nb", "a\nb").path("sourceCheck").asText()).isEqualTo("VERIFIED");
    assertThat(citation("same\nsame", "same").path("sourceCheck").asText()).isEqualTo("AMBIGUOUS");
    assertThat(citation("a\nx\nb", "a\nb").path("sourceCheck").asText()).isEqualTo("INVALID");
  }

  @Test void operationConditionsAndDisplaySuggestionCannotCreateCompositionOrExclusiveParent() {
    var f = OntologyScopedRelationAdoptionTest.fixture(); var i = fullInput(f);
    i.withArray("savedReadings").add(savedReading());
    ObjectNode after = fullProject(f.view(), i, f);
    assertThat(after.path("reviewedComposition")).isEqualTo(f.view().path("reviewedComposition"));
    assertThat(after.at("/scopedRelations/facets")).anySatisfy(v -> {
      assertThat(v.path("facet").asText()).isEqualTo("conditions");
      assertThat(v.path("operationCheck").asText()).isEqualTo("NOT_VERIFIED");
    });
    assertThat(after.at("/scopedRelations/displaySuggestions/0/disposition").asText()).isEqualTo("CANDIDATE");
    assertThat(after.at("/scopedRelations/displaySuggestions/0/diagnostic").asText()).isEqualTo("COMPOSITION_NOT_ADOPTED");
  }
  @Test void wrongSourceMapTaskNamespaceIsRejectedAndCumulativeReplayIsIdempotent() {
    var f = OntologyScopedRelationAdoptionTest.fixture(); var i=fullInput(f); i.withArray("savedReadings").add(savedReading());
    var first=fullProject(f.view(),i,f); var replay=fullProject(first,i,f);
    assertThat(replay).isEqualTo(first);
    ((ObjectNode)i.at("/savedReadings/0/sourceUnits/0")).put("id","other-task-source");
    assertThatThrownBy(()->fullProject(f.view(),i,f)).isInstanceOf(IllegalArgumentException.class);
  }

  @Test void exactExternalReviewMayAdoptOneValidFacetWithoutAcceptingOtherFacets() {
    var f=OntologyScopedRelationAdoptionTest.fixture(); var i=fullInput(f); var saved=savedReading();
    var response=OntologyReviewedCompositionTest.decoded(saved,"response");
    var review=OntologyReviewedCompositionTest.N.objectNode().put("schemaVersion","ontology-scoped-relation-source-review-v1")
        .put("reviewer",OntologyReviewedCompositionTest.AUTHOR).put("responseSha256",saved.path("responseSha256").asText());
    var pointer="/warehouseSerialRelation/connectionFields/0"; var original=response.at(pointer);
    review.putArray("accepted").addObject().put("pointer",pointer)
        .put("valueSha256",OntologyReviewedCompositionTest.canonicalHash(original)).set("originalValue",original.deepCopy());
    review.putArray("rejected");
    OntologyReviewedCompositionTest.transport(saved.putObject("review"),"original",review);
    i.withArray("savedReadings").add(saved);
    var after=fullProject(f.view(),i,f);
    assertThat(after.at("/scopedRelations/facets")).anySatisfy(v->{
      assertThat(v.path("facet").asText()).isEqualTo("connectionFields");
      assertThat(v.path("disposition").asText()).isEqualTo("ADOPTED");
    });
    assertThat(after.at("/scopedRelations/facets")).anySatisfy(v->{
      assertThat(v.path("facet").asText()).isEqualTo("conditions");
      assertThat(v.path("disposition").asText()).isEqualTo("CANDIDATE");
    });
    assertThat(after.at("/scopedRelations/candidateItems")).isNotEmpty();
    assertThat(after.path("reviewedComposition")).isEqualTo(f.view().path("reviewedComposition"));
  }

  static ObjectNode fullInput(OntologyReviewedCompositionTest.Fixture f) {
    ObjectNode i = f.input().deepCopy().put("schemaVersion", "ontology-scoped-relation-input-v2");
    i.putArray("savedReadings"); i.putArray("history"); return i;
  }
  static ObjectNode savedReading() {
    var n = OntologyReviewedCompositionTest.N;
    var request = n.objectNode(); var input = request.putObject("input");
    input.putArray("objects").addObject().put("objectRef", "entry");
    input.withArray("objects").addObject().put("objectRef", "session");
    input.putArray("sourceUnits").addObject().put("ref", "source-1").put("text", "entry.setSessionId(session.getId());");
    var response = n.objectNode().put("schemaVersion", "inventory-membership-supplemental-response-v1");
    var member = response.putObject("byObject").putObject("entry");
    member.put("independentIdentity", true).put("identityReason", "stable identity"); member.putArray("identityEvidence");
    var m = member.putArray("membershipScopes").addObject().put("decision", "PART_OF").put("parentRef", "session")
        .put("scope", "session contents").put("reason", "member of session");
    m.putArray("evidence").addObject().put("sourceRef", "source-1").put("quote", "entry.setSessionId(session.getId());");
    m.putArray("conditions").add("save only"); m.putArray("limitations");
    member.putObject("display").put("mode", "NEST").put("reason", "proposal").putArray("entryObjectRefs").add("session");
    member.putArray("remainingGaps"); response.putArray("conflictsWithPriorAnswer");
    var rel = response.putObject("warehouseSerialRelation").put("from", "session").put("to", "entry").put("businessMeaning", "reference");
    rel.putArray("evidence");
    var connection = rel.putArray("connectionFields").addObject().put("fromField", "id").put("toField", "sessionId").put("role", "owner reference");
    connection.putArray("evidence").addObject().put("sourceRef", "source-1").put("quote", "entry.setSessionId(session.getId());");
    rel.putArray("conditions").add("query only"); rel.putArray("actions").add("save");
    rel.putArray("results").add("unknown effect"); rel.putArray("constraints"); rel.putArray("limitations");
    member.withArray("identityEvidence").addObject().put("sourceRef", "source-1").put("quote", "invented text");
    var saved = n.objectNode().put("format", "SUPPLEMENTAL_V1").put("taskRef", "supplement-1");
    saved.set("sourceUnits", OntologyScopedRelationAdoptionTest.fixture().input().path("sourceUnits").deepCopy());
    saved.putNull("review");
    OntologyReviewedCompositionTest.transport(saved, "request", request);
    OntologyReviewedCompositionTest.transport(saved, "response", response);
    var bytes = OntologyReviewedCompositionTest.JSON.encodeCanonical(response).copyToByteArray();
    var raw = n.objectNode().put("schemaVersion", "ontology-thin-model-call-raw-v1").put("status", "COMPLETE")
        .put("actualBytes", bytes.length).put("capturedBytes", bytes.length).put("retentionLimitBytes", 8L*1048576)
        .put("capturedSha256", OntologyReviewedCompositionTest.hash(bytes))
        .put("capturedUtf8Base64", java.util.Base64.getEncoder().encodeToString(bytes));
    OntologyReviewedCompositionTest.transport(saved, "rawCapture", raw);
    return saved;
  }
  static ObjectNode fullProject(ObjectNode base, ObjectNode input, OntologyReviewedCompositionTest.Fixture f) {
    try { return (ObjectNode) OntologyReviewedComposition.class.getDeclaredMethod("projectScopedRelations",
        ObjectNode.class,ObjectNode.class,org.sourceanalysis.app.analysis.inventory.VerifiedSourceTextSet.class,String.class)
        .invoke(null,base,input,f.sources(),OntologyReviewedCompositionTest.AUTHOR); }
    catch (java.lang.reflect.InvocationTargetException e) { throw (RuntimeException)e.getCause(); }
    catch (ReflectiveOperationException e) { throw new AssertionError(e); }
  }
  static ObjectNode citation(String source, String quote) {
    try { return (ObjectNode) OntologyReviewedComposition.class.getDeclaredMethod("checkContinuousCitation",String.class,String.class)
        .invoke(null,source,quote); }
    catch (java.lang.reflect.InvocationTargetException e) { throw (RuntimeException)e.getCause(); }
    catch (ReflectiveOperationException e) { throw new AssertionError("citation boundary missing",e); }
  }
}
