package org.sourceanalysis.app.analysis.knowledge;

import static org.assertj.core.api.Assertions.*;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.*;
import java.lang.reflect.Method;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.sourceanalysis.app.artifact.CanonicalJsonCodec;

/** Neutral contract examples only; no customer correction or expected business answer. */
class OntologyNativeRelationSetRepairTest {
  static final JsonNodeFactory N=JsonNodeFactory.instance;
  static final CanonicalJsonCodec C=new CanonicalJsonCodec();
  static String hash(JsonNode n){return OntologyPublicationSupport.sha256Hex(C.encodeCanonical(n).copyToByteArray());}
  static ObjectNode before(){ObjectNode n=N.objectNode().put("businessName","Mixed reference").put("meaning","Two reference roles").put("relationKind","REFERENCE").put("mechanism","Declared reference fields").put("nature","SOURCE_IMPLEMENTATION");
    n.set("fromEntityRef",entity(1));n.set("toEntityRef",entity(2));n.putObject("carrier").put("expression","a/b");n.putArray("conditions");n.putArray("evidence");n.putArray("limitations").add("Original scope limit");n.putObject("cardinality").put("originalKnownMinimum",0);n.putObject("optional").put("state","KNOWN").put("value",true);return n;}
  static ObjectNode entity(int i){return N.objectNode().put("taskRef","local:neutral").put("category","entities").put("path","/ontology/entities/"+i);}
  static ObjectNode input(){ObjectNode n=OntologyNativeIssueRepairTest.repairInput(before());n.put("schemaVersion","ontology-native-relation-set-material");n.putArray("knownIssues");n.putObject("taskContexts").putObject("local:neutral").putArray("businessUses");
    n.withArray("records").addObject().put("recordRef","action:select").put("category","actions").putObject("value").put("businessName","Neutral selection operation");
    ((ObjectNode)n.at("/questions/0")).putArray("operationRefs").add("action:select");
    ((ObjectNode)n.at("/allowedChanges/0")).putArray("fields");((ObjectNode)n.at("/allowedChanges/0")).putArray("statementKinds").add("RELATION_FACT").add("RELATION_FACET");return n;}
  static ObjectNode map(String stage,String task)throws Exception {Method m=OntologyNativeIssueRepairTest.class.getDeclaredMethod("policy",ObjectNode.class,String.class,String.class,String.class);m.setAccessible(true);ObjectNode base=(ObjectNode)m.invoke(null,before(),"relations","/ontology/relations/0","/toEntityRef");
    String body=input().at("/sourceUnits/0/text").asText();base.putArray("citationUnits").addObject().put("unitRef","unit:one").put("sourceRef","source:one").put("startLine",1).put("endLine",1).put("bodySha256",OntologyPublicationSupport.sha256Hex(body.getBytes(java.nio.charset.StandardCharsets.UTF_8)));
    ObjectNode n=OntologyNativeIssueRepairTest.repairMap(base,stage,task).put("nativeRelationRepairMode","reviewed-relation-set-replacement");ObjectNode p=n.putObject("nativeRelationSetPolicy").put("schemaVersion","ontology-native-relation-set-repair-policy").put("parentCatalogSha256","c".repeat(64));p.set("baseRepairPolicy",base);p.putArray("operationRefs").add("action:select");p.putArray("scopeRefs").add("scope:neutral");p.putArray("acceptedItems");p.putArray("inboundReferences");return n;}
  static ObjectNode citation(){return N.objectNode().put("unitRef","unit:one").put("startLine",1).put("endLine",1);}
  static ObjectNode proposal(){ObjectNode n=N.objectNode().put("schemaVersion","ontology-native-relation-set-response").put("taskRef","repair:one");ObjectNode a=n.putObject("questionAnswers").putObject("issue:one").put("outcome","PROPOSE");a.putArray("missingSources");ArrayNode items=a.putArray("items");
    for(int i=1;i<=2;i++){ObjectNode s=items.addObject().put("mode","NEW_STATEMENT").putObject("statement").put("kind","RELATION_FACT").put("targetRef","record:neutral").put("localKey","r"+i).put("fromRef",i==1?"object:one":"object:two").put("toRef",i==1?"object:two":"object:one").put("relationKind","REFERENCE").put("businessName","Reference role "+i).put("meaning","Declared role "+i).put("mechanism","field "+i).put("nature","SOURCE_IMPLEMENTATION").put("scope","scope:neutral");s.putArray("scopeRefs").add("scope:neutral");s.putArray("limitations");s.putArray("evidence").add(citation());ObjectNode c=s.putObject("carrier").put("state","KNOWN").put("expression","ref"+i).put("scopeExpression","Holder "+i).putNull("reason");c.putArray("evidence").add(citation());}
    ObjectNode f=items.addObject().put("mode","NEW_STATEMENT").putObject("statement").put("kind","RELATION_FACET").put("targetRef","record:neutral").put("localKey","f1").put("facet","CONDITION").put("scopeKind","RELATION_SET").put("scope","scope:neutral").put("text","Joint operation constraint").put("expression","exclusive").put("meaning","Both cannot hold for this operation");f.putArray("ownerKeys").add("r1").add("r2");f.putArray("operationRefs").add("action:select");f.putArray("connections");f.putArray("evidence").add(citation());
    ObjectNode coverage=a.putObject("originalCoverage");before().fieldNames().forEachRemaining(k->{if(!Set.of("cardinality","optional").contains(k)){ObjectNode row=coverage.putObject("/"+k).put("disposition",Set.of("conditions","limitations").contains(k)?"RETAINED_UNRESOLVED":"CORRECTED_WITH_EVIDENCE").put("reason","Original field disposition");row.putArray("statementKeys");if(!Set.of("conditions","limitations").contains(k))row.withArray("statementKeys").add("r1").add("r2");}});return n;}
  static OntologyRefinementInput.PreparedRead checked(ObjectNode proposal)throws Exception {ObjectNode n=input().put("taskRef","check:one");n.remove(List.of("priorProposal","errors","lockedRecordRefs"));n.set("actualProposal",proposal);n.set("atoms",OntologyRefinementMaterial.scopedLiveAtoms(proposal));return OntologyRefinementMaterial.prepareScopedLive("CHECK",n,map("CHECK","check:one"));}

  @Test void multipleRelationsAndJointOwnerReachTheActualCheckWithoutQuantityInheritance()throws Exception {
    var p=OntologyRefinementMaterial.prepareScopedLive("CORRECT",input(),map("CORRECT","repair:one"));ObjectNode proposal=proposal();OntologyRefinementMaterial.parseScopedLive(p,C.encodeCanonical(proposal));var check=checked(proposal);JsonNode sent=C.parseStrictJson(check.request().untrustedInputJson());
    assertThat(sent.at("/currentRelationSet/relations")).hasSize(2);assertThat(sent.at("/currentRelationSet/facets")).hasSize(1);
    assertThat(sent.at("/currentRelationSet/facets/0/ownerRefs")).hasSize(2);assertThat(sent.at("/currentRelationSet/relations/0/definition/cardinality").isMissingNode()).isTrue();
    assertThat(sent.at("/currentRelationSet/retainedOriginalFacets/cardinality")).isEqualTo(before().path("cardinality"));
    assertThat(sent.at("/currentRelationSet/relations/0/definition/facetReviewStates/cardinality").asText()).isEqualTo("NOT_REVIEWED_FOR_THIS_RELATION");
    assertThat(checked(proposal).request().untrustedInputJson()).isEqualTo(check.request().untrustedInputJson());
  }
  @Test void duplicateFacetKeyAndUnknownOwnerAreRejectedBeforeCheck()throws Exception {
    ObjectNode a=proposal();((ObjectNode)a.at("/questionAnswers/issue:one/items/2/statement")).put("localKey","r1");assertThatThrownBy(()->checked(a)).isInstanceOf(IllegalArgumentException.class);
    ObjectNode b=proposal();((ArrayNode)b.at("/questionAnswers/issue:one/items/2/statement/ownerKeys")).add("missing");assertThatThrownBy(()->checked(b)).isInstanceOf(IllegalArgumentException.class);
  }
  @Test void originalCoverageCannotPointToAbsentFactsOrLoseOneField()throws Exception {
    ObjectNode a=proposal();((ObjectNode)a.at("/questionAnswers/issue:one/originalCoverage")).remove("/mechanism");assertThatThrownBy(()->checked(a)).isInstanceOf(IllegalArgumentException.class);
    ObjectNode b=proposal();((ArrayNode)b.at("/questionAnswers/issue:one/originalCoverage/~1meaning/statementKeys")).add("not-a-fact");assertThatThrownBy(()->checked(b)).isInstanceOf(IllegalArgumentException.class);
  }
  @Test void wholeSetRejectIsNotHiddenByAllAtomicAccepts()throws Exception {
    var check=checked(proposal());ObjectNode review=accepted(check);
    ObjectNode whole=review.with("replacementReview").put("decision","REJECT").put("reason","Original scope not fully covered");whole.putArray("remainingIssues").add("Original alternative omitted");
    OntologyRefinementMaterial.parseScopedLive(check,C.encodeCanonical(review));
    assertThat(OntologyRefinementMaterial.scopedLiveV2ReviewIssues(check,review)).isNotEmpty();
  }
  static ObjectNode accepted(OntologyRefinementInput.PreparedRead check){
    boolean units=OntologyRecordCorrectionPolicy.reopenNativeRelationSet((ObjectNode)check.sourceMap().path("nativeRelationSetPolicy")).programLocatedUnits();
    ObjectNode citation=units?N.objectNode().put("unitRef","unit:one"):citation();
    ObjectNode review=N.objectNode().put("schemaVersion",check.schema().at("/properties/schemaVersion/const").asText()).put("taskRef","check:one");ObjectNode atoms=review.putObject("atomicReviews");
    for(JsonNode atom:check.input().path("atoms")){ObjectNode r=atoms.putObject(atom.path("atomRef").asText()).put("decision","ACCEPT").put("reason","Neutral support");r.putArray("evidence").add(citation.deepCopy());}
    review.putObject("unansweredRequirements").putArray("issue:one");review.putObject("replacementReview").put("decision","ACCEPT").put("reason","Complete neutral replacement").putArray("remainingIssues");
    ObjectNode roles=review.putObject("relationReviews");for(JsonNode relation:check.input().at("/currentRelationSet/relations")){ObjectNode r=roles.putObject(relation.path("localKey").asText()).put("endpoints","ACCEPT").put("fieldDirection","ACCEPT").put("conditions","ACCEPT").put("evidenceSupport","ACCEPT").put("reason","Actual roles checked");r.putArray("evidence").add(citation.deepCopy());}
    ObjectNode coverage=review.putObject("coverageReviews");check.input().at("/currentRelationSet/originalCoverage").fieldNames().forEachRemaining(k->coverage.putObject(k).put("decision","ACCEPT").put("reason","Exact original field disposition checked"));return review;
  }
  @Test void actualRolesAndCoverageMustBeAcceptedNotJustTheAtoms()throws Exception {
    var check=checked(proposal());ObjectNode good=accepted(check);
    OntologyRefinementMaterial.parseScopedLive(check,C.encodeCanonical(good));assertThat(OntologyRefinementMaterial.scopedLiveV2ReviewIssues(check,good)).isEmpty();
    ObjectNode sourceMap=check.sourceMap().deepCopy().put("nativeCurrentValidation","program-located-citation-support");
    var currentCheck=OntologyRefinementMaterial.prepareScopedLive("CHECK",check.input(),sourceMap);
    assertThat(OntologyRefinementMaterial.nativeReviewForAdoption(currentCheck,good)).isEqualTo(good);
    ObjectNode wrong=good.deepCopy();((ObjectNode)wrong.at("/relationReviews/r1")).put("endpoints","REJECT");assertThat(OntologyRefinementMaterial.scopedLiveV2ReviewIssues(check,wrong)).isNotEmpty();
    ObjectNode lost=good.deepCopy();((ObjectNode)lost.at("/coverageReviews/~1mechanism")).put("decision","REJECT");assertThat(OntologyRefinementMaterial.scopedLiveV2ReviewIssues(check,lost)).isNotEmpty();
  }
  @Test void sourceDriftIsRejectedBeforeProviderPreparation()throws Exception {
    ObjectNode changed=input();((ObjectNode)changed.at("/sourceUnits/0")).put("text","A changed body");assertThatThrownBy(()->OntologyRefinementMaterial.prepareScopedLive("CORRECT",changed,map("CORRECT","repair:one"))).isInstanceOf(IllegalArgumentException.class);
  }
  @Test void savedAfterimageAndNewQuantitiesCannotBeInjected()throws Exception {
    ObjectNode proposed=proposal();((ObjectNode)proposed.at("/questionAnswers/issue:one/items/0/statement")).putObject("cardinality").put("maximum",1);assertThatThrownBy(()->checked(proposed)).isInstanceOf(IllegalArgumentException.class);
    var check=checked(proposal());ObjectNode tampered=check.input().deepCopy();((ObjectNode)tampered.at("/currentRelationSet/relations/0/definition")).put("meaning","Injected afterimage");
    assertThatThrownBy(()->OntologyRefinementMaterial.prepareScopedLive("CHECK",tampered,map("CHECK","check:one"))).isInstanceOf(IllegalArgumentException.class);
  }
  @Test void actualFilledEndpointsAndSourceContextAreProgramOwnedInTheSentMaterial()throws Exception {
    var check=checked(proposal());JsonNode sent=C.parseStrictJson(check.request().untrustedInputJson());
    assertThat(sent.path("citationContexts").isArray()).isTrue();
    assertThat(sent.at("/originalActualUseReadback/fromEntityRef/state").asText()).isEqualTo("RESOLVED");
    assertThat(sent.at("/actualRelationReadbacks/r1/fromEntityRef/recordRef").asText()).isEqualTo("object:one");
    assertThat(sent.at("/actualRelationReadbacks/r2/fromEntityRef/recordRef").asText()).isEqualTo("object:two");
    assertThat(sent.path("taskContexts")).isEqualTo(input().path("taskContexts"));
    assertThat(sent.path("sourceUnits")).isEqualTo(input().path("sourceUnits"));
    ObjectNode restored=OntologyRefinementMaterial.authenticateNativeRepairPresentedInput(check.input(),check.sourceMap());
    assertThat(restored.has("citationContexts")).isFalse();assertThat(restored.has("currentRelationSet")).isFalse();
    assertThat(restored.path("actualProposal")).isEqualTo(proposal());
    assertThat(restored.path("sourceUnits")).isEqualTo(input().path("sourceUnits"));
    ObjectNode tampered=check.input().deepCopy();tampered.with("actualRelationReadbacks").remove("r1");
    assertThatThrownBy(()->OntologyRefinementMaterial.prepareScopedLive("CHECK",tampered,map("CHECK","check:one"))).isInstanceOf(IllegalArgumentException.class);
    assertThatThrownBy(()->OntologyRefinementMaterial.authenticateNativeRepairPresentedInput(tampered,map("CHECK","check:one"))).isInstanceOf(IllegalArgumentException.class);
  }
  @Test void programLocatedUnitsLiftToTheSameFullSourceWithoutChangingLegacyTupleContract()throws Exception {
    ObjectNode map=map("CORRECT","repair:one");map.with("nativeRelationSetPolicy").put("schemaVersion","ontology-native-relation-set-policy-with-program-located-units");
    ObjectNode proposal=proposal().put("schemaVersion","ontology-native-relation-set-response-with-unit-references");removeCoordinates(proposal);
    var prepared=OntologyRefinementMaterial.prepareScopedLive("CORRECT",input(),map);OntologyRefinementMaterial.parseScopedLive(prepared,C.encodeCanonical(proposal));
    var policy=OntologyRecordCorrectionPolicy.reopenNativeRelationSet((ObjectNode)map.path("nativeRelationSetPolicy"));
    ObjectNode actual=policy.materialize(before(),proposal,input()),old=OntologyRecordCorrectionPolicy.reopenNativeRelationSet((ObjectNode)map("CORRECT","repair:one").path("nativeRelationSetPolicy")).materialize(before(),proposal(),input());
    assertThat(actual.path("evidencePool")).isEqualTo(old.path("evidencePool"));
    for(int i=0;i<2;i++) {
      ObjectNode a=((ObjectNode)actual.at("/relations/"+i+"/definition")).deepCopy(),b=((ObjectNode)old.at("/relations/"+i+"/definition")).deepCopy();
      assertThat(a.path("jointFacetRefs")).containsExactly(actual.at("/facets/0/facetRef"));a.remove("jointFacetRefs");b.remove("jointFacetRefs");assertThat(a).isEqualTo(b);
    }
    assertThat(actual.at("/retainedOriginalFacets")).isEqualTo(old.at("/retainedOriginalFacets"));
    assertThatThrownBy(()->OntologyRefinementMaterial.parseScopedLive(OntologyRefinementMaterial.prepareScopedLive("CORRECT",input(),map("CORRECT","repair:one")),C.encodeCanonical(proposal))).isInstanceOf(IllegalArgumentException.class);
    ObjectNode forged=proposal.deepCopy();((ObjectNode)forged.at("/questionAnswers/issue:one/items/0/statement/evidence/0")).put("startLine",1).put("endLine",1);
    assertThatThrownBy(()->OntologyRefinementMaterial.parseScopedLive(prepared,C.encodeCanonical(forged))).isInstanceOf(IllegalArgumentException.class);
  }
  static void removeCoordinates(JsonNode value) {
    if(value.isObject()){ObjectNode object=(ObjectNode)value;if(object.has("unitRef")&&object.has("startLine")&&object.has("endLine"))object.remove(List.of("startLine","endLine"));}
    if(value.isContainerNode())value.forEach(OntologyNativeRelationSetRepairTest::removeCoordinates);
  }
  @Test void unresolvedCoverageIsReviewableButIsNotAcceptedByCandidateMaterialization()throws Exception {
    ObjectNode map=map("CORRECT","repair:one");map.with("nativeRelationSetPolicy").put("schemaVersion","ontology-native-relation-set-policy-with-program-located-units");
    ObjectNode proposal=proposal().put("schemaVersion","ontology-native-relation-set-response-with-unit-references");removeCoordinates(proposal);
    ((ObjectNode)proposal.at("/questionAnswers/issue:one/originalCoverage/~1businessName")).put("disposition","RETAINED_UNRESOLVED");
    var prepared=OntologyRefinementMaterial.prepareScopedLive("CORRECT",input(),map);OntologyRefinementMaterial.parseScopedLive(prepared,C.encodeCanonical(proposal));
    ObjectNode in=input().put("taskRef","check:one");in.remove(List.of("priorProposal","errors","lockedRecordRefs"));in.set("actualProposal",proposal);in.set("atoms",OntologyRefinementMaterial.scopedLiveAtoms(proposal));map.with("scopedReadingTask").put("taskKey","check:one").put("stage","CHECK");
    var checked=OntologyRefinementMaterial.prepareScopedLive("CHECK",in,map);
    assertThat(checked.input().at("/currentRelationSet/originalCoverage/~1businessName/disposition").asText()).isEqualTo("RETAINED_UNRESOLVED");
    ObjectNode rejected=accepted(checked);rejected.with("coverageReviews").with("/businessName").put("decision","REJECT");
    assertThat(OntologyRefinementMaterial.scopedLiveV2ReviewIssues(checked,rejected)).isNotEmpty();
  }
  @Test void sharedQuotesKeepCompleteAuthenticatedTextAndRecoverTheExactOriginalCheck()throws Exception {
    ObjectNode map=map("CHECK","check:one");map.with("nativeRelationSetPolicy").put("schemaVersion","ontology-native-relation-set-policy-with-shared-source-quotes");
    ObjectNode proposal=proposal().put("schemaVersion","ontology-native-relation-set-response-with-unit-references");removeCoordinates(proposal);
    ObjectNode in=input().put("taskRef","check:one");in.remove(List.of("priorProposal","errors","lockedRecordRefs"));in.set("actualProposal",proposal);in.set("atoms",OntologyRefinementMaterial.scopedLiveAtoms(proposal));
    var p=OntologyRefinementMaterial.prepareScopedLive("CHECK",in,map);ObjectNode visible=(ObjectNode)C.parseStrictJson(p.request().untrustedInputJson());
    assertThat(visible.path("sourceUnits")).isEqualTo(in.path("sourceUnits"));
    assertThat(visible.path("actualProposal")).isEqualTo(proposal);assertThat(visible.path("atoms")).isEqualTo(in.path("atoms"));
    for(JsonNode e:visible.at("/currentRelationSet/evidencePool")){assertThat(e.has("quote")).isFalse();assertThat(e.path("quoteRef").asText()).isEqualTo("#/sourceUnits/0/text");}
    for(JsonNode e:p.input().at("/currentRelationSet/evidencePool"))assertThat(e.path("quote")).isEqualTo(input().at("/sourceUnits/0/text"));
    assertThat(OntologyRefinementMaterial.authenticateNativeRepairPresentedInput(visible,map)).isEqualTo(in);
    assertThat(OntologyRefinementMaterial.prepareScopedLive("CHECK",visible,map).request().untrustedInputJson()).isEqualTo(p.request().untrustedInputJson());
    ObjectNode bad=visible.deepCopy();for(JsonNode e:bad.at("/currentRelationSet/evidencePool"))((ObjectNode)e).put("quoteRef","#/records/0/value/meaning");
    assertThatThrownBy(()->OntologyRefinementMaterial.authenticateNativeRepairPresentedInput(bad,map)).isInstanceOf(IllegalArgumentException.class);
    ObjectNode duplicate=in.deepCopy();duplicate.withArray("sourceUnits").add(((ObjectNode)duplicate.at("/sourceUnits/0")).deepCopy().put("sourceRef","source:other-identity"));
    ObjectNode other=(ObjectNode)C.parseStrictJson(OntologyRefinementMaterial.prepareScopedLive("CHECK",duplicate,map).request().untrustedInputJson());
    for(JsonNode e:other.at("/currentRelationSet/evidencePool"))((ObjectNode)e).put("quoteRef","#/sourceUnits/1/text");
    assertThatThrownBy(()->OntologyRefinementMaterial.authenticateNativeRepairPresentedInput(other,map)).isInstanceOf(IllegalArgumentException.class);
  }
}
