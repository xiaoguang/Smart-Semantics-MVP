package org.sourceanalysis.app.analysis.knowledge;

import static org.assertj.core.api.Assertions.*;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.lang.reflect.Method;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Pure consumer values only; relation definitions come from the actual finite Policy, not a fake Verified. */
class OntologyNativeRelationSetMembershipTest {
  static final JsonNodeFactory N=JsonNodeFactory.instance;
  static String hash(JsonNode value){return OntologyNativeRelationSetRepairTest.hash(value);}
  record Fixture(ObjectNode directory,ObjectNode view,ObjectNode packet,ObjectNode scopes,ObjectNode after){}

  static Fixture fixture()throws Exception {
    ObjectNode[] source=OntologyNativeRelationSetLocalClaimCheckTest.endpointFixture();
    var checked=OntologyRefinementMaterial.prepareScopedLive("CHECK",source[0],source[1]);
    var policy=OntologyRecordCorrectionPolicy.reopenNativeRelationSet((ObjectNode)checked.sourceMap().path("nativeRelationSetPolicy"));
    ObjectNode proposal=(ObjectNode)checked.input().path("actualProposal");
    ObjectNode after=policy.materializeReviewed(OntologyNativeRelationSetRepairTest.before(),proposal,
        checked.input(),OntologyNativeRelationSetLocalClaimCheckTest.accepted(checked));
    ObjectNode directory=N.objectNode(),view=N.objectNode(),catalog=view.putObject("effectiveCatalog");
    ArrayNode originals=directory.putArray("records"),records=catalog.putArray("records"),objects=catalog.putArray("objects"),relations=catalog.putArray("relations");
    ArrayNode members=view.putObject("nativeReviews").putArray("members");
    for(int i=1;i<=2;i++) {
      String ref=i==1?"object:one":"object:two";
      ObjectNode original=originals.addObject().put("recordRef",ref).put("category","entities").put("recordValidationState","VALID_FOR_REVIEW");
      original.set("nativeRef",OntologyNativeRelationSetRepairTest.entity(i));
      ObjectNode value=null;for(JsonNode row:checked.input().path("records"))if(ref.equals(row.path("recordRef").asText()))value=((ObjectNode)row.path("value")).deepCopy();
      if(value==null)throw new AssertionError("Neutral endpoint definition absent");
      original.set("nativeValue",value);original.putArray("issues");
      ObjectNode projected=value.deepCopy().put("id",ref).put("kind","objects").put("name",value.path("businessName").asText());records.add(projected);objects.add(projected.deepCopy());
      ObjectNode member=members.addObject().put("recordRef",ref).put("disposition","ADOPTED");member.putObject("claim").put("disposition","KEEP");member.putObject("independentReview").put("decision","ACCEPT");
    }
    ObjectNode old=originals.addObject().put("recordRef","record:neutral").put("category","relations").put("recordValidationState","ISOLATED");
    old.putObject("nativeRef").put("taskRef","local:neutral").put("category","relations").put("path","/ontology/relations/0");
    old.set("nativeValue",OntologyNativeRelationSetRepairTest.before());old.putArray("issues");
    ObjectNode corrections=view.putObject("nativeCorrections");corrections.putArray("amendments");corrections.putObject("currentDefinitions");
    ObjectNode replacement=corrections.putArray("relationSetReplacements").addObject()
        .put("recordRef","record:neutral").put("beforeSha256",hash(old.path("nativeValue")))
        .put("disposition","ADOPTED").put("originalDisposition","SUPERSEDED").put("replacementId","replacement:neutral")
        .put("proposalTaskRef","correct:neutral").put("checkTaskRef","check:neutral")
        .put("proposalSha256",hash(proposal)).put("checkSha256",hash(OntologyNativeRelationSetLocalClaimCheckTest.accepted(checked)))
        .put("proposalRawSha256","a".repeat(64)).put("checkRawSha256","b".repeat(64));
    replacement.set("after",after);
    replacement.set("independentReview",OntologyNativeRelationSetLocalClaimCheckTest.accepted(checked));
    ObjectNode witnesses=replacement.putObject("endpointDefinitionWitnesses");
    for(JsonNode relation:after.path("relations"))for(String role:List.of("fromRef","toRef")) {
      String ref=relation.path("definition").path(role).asText();
      for(JsonNode row:checked.input().path("records"))if(ref.equals(row.path("recordRef").asText())) {
        ObjectNode witness=N.objectNode().put("valueSha256",hash(row.path("value")));
        witness.set("nativeRef",row.path("nativeRef").deepCopy());witnesses.set(ref,witness);
      }
    }
    for(JsonNode relation:after.path("relations")) {
      ObjectNode projected=((ObjectNode)relation.path("definition")).deepCopy().put("id",relation.path("recordRef").asText())
          .put("key",relation.path("recordRef").asText()).put("kind","relations").put("name",relation.at("/definition/businessName").asText());
      projected.set("nativeRef",relation.path("definitionRef").deepCopy());records.add(projected);relations.add(projected.deepCopy());
    }
    ObjectNode packet=N.objectNode();packet.set("sourceUnits",checked.input().path("sourceUnits"));packet.set("codeUnits",checked.input().path("codeUnits"));
    ObjectNode scopes=N.objectNode();ObjectNode scope=scopes.putArray("scopes").addObject().put("scopeRef","scope:neutral");
    scope.putArray("primaryRecordRefs").add("record:neutral");scope.putArray("contextRecordRefs").add("object:one").add("object:two");
    scope.putArray("taskRefs").add("record:neutral");scope.put("problem","record:neutral");
    return new Fixture(directory,view,packet,scopes,after);
  }

  @Test
  void derivedNativeRevisionAndFiniteAcceptanceUseTheStoredDefinitionRatherThanThePublicRow()throws Exception {
    Fixture f=fixture();ObjectNode original=f.view().deepCopy();
    ObjectNode qualified=OntologyReviewedComposition.projectIssueGuidedMembership(f.directory(),f.view(),f.packet(),f.scopes());
    for(JsonNode relation:f.after().path("relations")) {
      JsonNode pooled=null;for(JsonNode row:qualified.path("recordPool"))if(relation.path("recordRef").equals(row.path("recordRef")))pooled=row;
      assertThat(pooled).isNotNull();
      assertThat(pooled.path("revisionSha256").asText()).isEqualTo(hash(relation.path("definition")));
      assertThat(qualified.path("issueDispositions").path(relation.path("recordRef").asText()).path("status").asText()).isEqualTo("EFFECTIVE");
      assertThat(pooled.path("nativeFieldNames")).extracting(JsonNode::asText).doesNotContain("id","key","kind","nativeRef","cardinality","optional");
    }
    assertThat(qualified.path("effectiveMembership")).hasSize(4);
    assertThat(f.view()).isEqualTo(original);
    assertThat(qualified.at("/nativeCorrections/relationSetReplacements/0/after/retainedOriginalFacets/cardinality"))
        .isEqualTo(OntologyNativeRelationSetRepairTest.before().path("cardinality"));
  }

  @Test
  void missingFiniteRoleWitnessKeepsAnUnreviewedEndpointDependencyAndTheOldEdgeRetired()throws Exception {
    Fixture f=fixture();((ObjectNode)f.view().at("/nativeReviews/members/1")).put("disposition","CANDIDATE");
    ((ObjectNode)f.view().at("/nativeCorrections/relationSetReplacements/0")).remove("endpointDefinitionWitnesses");
    ObjectNode qualified=OntologyReviewedComposition.projectIssueGuidedMembership(f.directory(),f.view(),f.packet(),f.scopes());
    for(JsonNode relation:f.after().path("relations"))
      assertThat(qualified.path("issueDispositions").path(relation.path("recordRef").asText()).path("status").asText())
          .isEqualTo("DEPENDENCY_NOT_EFFECTIVE");
    assertThat(qualified.path("effectiveMembership")).hasSize(1);
    ObjectNode effective=OntologyReviewedComposition.issueGuidedViewForMembership(qualified,false);
    assertThat(effective.at("/effectiveCatalog/overviewGraph/edges")).isEmpty();
    for(JsonNode row:qualified.path("recordPool"))assertThat(row.path("recordRef").asText()).isNotEqualTo("record:neutral");
    assertThat(f.view().at("/nativeCorrections/relationSetReplacements/0/after/originalValue"))
        .isEqualTo(OntologyNativeRelationSetRepairTest.before());
  }

  static void retainOldEndpointBehaviorIssue(Fixture f) {
    ObjectNode endpoint=(ObjectNode)f.directory().at("/records/0");
    endpoint.put("recordValidationState","ISOLATED").withArray("issues").addObject()
        .put("issueRef","old:behavior").put("code","ONTOLOGY_QUOTE_MISMATCH").put("severity","ERROR")
        .put("fieldPath","/ontology/entities/1/behavior/0/evidence/0");
    ((ObjectNode)f.view().at("/nativeReviews/members/0")).put("disposition","CANDIDATE");
  }

  @Test
  void exactAcceptedCurrentRoleMayServeItsRelationWithoutAcceptingTheEndpointOrOtherDependents()throws Exception {
    Fixture f=fixture();retainOldEndpointBehaviorIssue(f);
    ObjectNode property=f.directory().withArray("records").addObject().put("recordRef","property:dependent")
        .put("category","properties").put("recordValidationState","VALID_FOR_REVIEW");
    property.putObject("nativeRef").put("taskRef","local:neutral").put("category","properties").put("path","/ontology/properties/0");
    ObjectNode value=property.putObject("nativeValue").put("businessName","A separate dependent property");
    value.set("ownerEntityRef",f.directory().at("/records/0/nativeRef").deepCopy());property.putArray("issues");
    f.view().with("effectiveCatalog").withArray("records").add(value.deepCopy()
        .put("id","property:dependent").put("kind","properties").put("ownerRef","object:one"));
    ObjectNode member=f.view().with("nativeReviews").withArray("members").addObject()
        .put("recordRef","property:dependent").put("disposition","ADOPTED");
    member.putObject("claim").put("disposition","KEEP");member.putObject("independentReview").put("decision","ACCEPT");
    ObjectNode original=f.view().deepCopy();
    ObjectNode qualified=OntologyReviewedComposition.projectIssueGuidedMembership(f.directory(),f.view(),f.packet(),f.scopes());
    for(JsonNode relation:f.after().path("relations"))
      assertThat(qualified.path("issueDispositions").path(relation.path("recordRef").asText()).path("status").asText())
          .isEqualTo("EFFECTIVE");
    assertThat(qualified.at("/issueDispositions/object:one/status").asText()).isEqualTo("KNOWN_ISSUE_OPEN");
    assertThat(qualified.at("/issueDispositions/property:dependent/status").asText()).isEqualTo("DEPENDENCY_NOT_EFFECTIVE");
    assertThat(qualified.at("/nativeReviews/members/0/disposition").asText()).isEqualTo("CANDIDATE");
    assertThat(f.view()).isEqualTo(original);
    assertThat(f.directory().at("/records/0/issues/0/code").asText()).isEqualTo("ONTOLOGY_QUOTE_MISMATCH");
  }

  @Test
  void staleDefinitionsWrongAddressesAndRejectedRoleCannotBorrowFiniteEndpointEligibility()throws Exception {
    for(String failure:List.of("missing","stale","wrong-address","rejected-role")) {
      Fixture f=fixture();retainOldEndpointBehaviorIssue(f);
      ObjectNode replacement=(ObjectNode)f.view().at("/nativeCorrections/relationSetReplacements/0");
      ObjectNode witness=(ObjectNode)replacement.at("/endpointDefinitionWitnesses/object:one");
      if("missing".equals(failure))replacement.remove("endpointDefinitionWitnesses");
      if("stale".equals(failure))witness.put("valueSha256","0".repeat(64));
      if("wrong-address".equals(failure))witness.set("nativeRef",OntologyNativeRelationSetRepairTest.entity(99));
      if("rejected-role".equals(failure)) {
        ObjectNode review=(ObjectNode)replacement.path("independentReview");
        review.with("relationReviews").with("r1").put("endpoints","REJECT");
        replacement.put("checkSha256",hash(review));f.after().put("reviewSha256",hash(review));
      }
      ObjectNode qualified=OntologyReviewedComposition.projectIssueGuidedMembership(f.directory(),f.view(),f.packet(),f.scopes());
      String relation=f.after().at("/relations/0/recordRef").asText();
      assertThat(qualified.path("issueDispositions").path(relation).path("status").asText())
          .as(failure).isEqualTo("DEPENDENCY_NOT_EFFECTIVE");
      assertThat(qualified.at("/issueDispositions/object:one/status").asText()).isEqualTo("KNOWN_ISSUE_OPEN");
    }
  }

  static Object invoke(String name,Class<?>[] types,Object...args)throws Exception {
    Method method=OntologyReviewedComposition.class.getDeclaredMethod(name,types);method.setAccessible(true);
    return method.invoke(null,args);
  }

  @Test
  void onlyRegisteredTypedScopeArraysExpandTheOldTargetAndPreserveOrderAndText()throws Exception {
    Fixture f=fixture();ObjectNode scope=(ObjectNode)f.scopes().at("/scopes/0");
    List<String> fields=List.of("primaryRecordRefs","auxiliaryPrimaryRecordRefs","readableRecordRefs",
        "auxiliaryReadableRecordRefs","contextRecordRefs","readableContextRecordRefs","blockedRecordRefs",
        "nonAdoptableRecordRefs","readingRecordOrder");
    for(String field:fields)scope.putArray(field).add("record:neutral").add("other:kept");
    scope.putArray("unknownArray").add("record:neutral");
    scope.putArray("gaps").addObject().put("recordRef","record:neutral");
    f.scopes().putArray("unassignedRecordRefs").add("record:neutral");
    f.after().withArray("reusedRelations").addObject().put("itemRef","existing:relation");
    ObjectNode before=f.scopes().deepCopy();
    ObjectNode projected=(ObjectNode)invoke("relationSetScopeProjection",new Class<?>[]{ObjectNode.class,ObjectNode.class},f.scopes(),f.view());
    for(String field:fields)assertThat(projected.at("/scopes/0/"+field)).extracting(JsonNode::asText)
        .containsExactly(f.after().at("/relations/0/recordRef").asText(),f.after().at("/relations/1/recordRef").asText(),"existing:relation","other:kept");
    assertThat(projected.at("/scopes/0/taskRefs/0").asText()).isEqualTo("record:neutral");
    assertThat(projected.at("/scopes/0/problem").asText()).isEqualTo("record:neutral");
    assertThat(projected.at("/scopes/0/unknownArray/0").asText()).isEqualTo("record:neutral");
    assertThat(projected.at("/scopes/0/gaps/0/recordRef").asText()).isEqualTo("record:neutral");
    assertThat(projected.path("unassignedRecordRefs")).hasSize(3);
    assertThat(f.scopes()).isEqualTo(before);
  }

  @Test
  void sourceOriginsPointToActualDerivedDefinitionsAndOneStoredJointFacet()throws Exception {
    Fixture f=fixture();ObjectNode original=f.view().deepCopy();
    ArrayNode origins=(ArrayNode)invoke("relationSetDerivedOrigins",new Class<?>[]{ObjectNode.class},f.view());
    assertThat(origins).hasSize(2);
    for(int i=0;i<origins.size();i++) {
      JsonNode origin=origins.get(i),relation=f.after().path("relations").get(i);
      assertThat(origin.path("recordRef")).isEqualTo(relation.path("recordRef"));
      assertThat(origin.path("definitionRef")).isEqualTo(relation.path("definitionRef"));
      assertThat(origin.path("nativeValueSha256").asText()).isEqualTo(hash(relation.path("definition")));
      assertThat(origin.path("originRecordRef").asText()).isEqualTo("record:neutral");
      assertThat(origin.path("proposalTaskRef").asText()).isEqualTo("correct:neutral");
      assertThat(origin.path("checkTaskRef").asText()).isEqualTo("check:neutral");
      assertThat(origin.path("proposalRawSha256").asText()).isEqualTo("a".repeat(64));
      assertThat(origin.path("checkRawSha256").asText()).isEqualTo("b".repeat(64));
      assertThat(origin.at("/location/path").asText()).isEqualTo("/after/relations/"+i+"/definition");
      assertThat(origin.path("evidencePoolRefs")).isNotEmpty();
      for(JsonNode ref:origin.path("evidencePoolRefs"))assertThat(f.after().path("evidencePool").has(ref.asText())).isTrue();
      assertThat(origin.path("facetOrigins")).hasSize(1);
      assertThat(origin.at("/facetOrigins/0/facetRef")).isEqualTo(f.after().at("/facets/0/facetRef"));
      assertThat(origin.at("/facetOrigins/0/location/path").asText()).isEqualTo("/after/facets/0");
      assertThat(origin.at("/facetOrigins/0/location/replacementId").asText()).isEqualTo("replacement:neutral");
      assertThat(origin.has("definition")).isFalse();
      assertThat(origin.at("/facetOrigins/0").has("definitionRef")).isFalse();
    }
    assertThat(f.after().path("facets")).hasSize(1);assertThat(f.view()).isEqualTo(original);
  }

  @Test
  void driftedPublicValueOrMissingEvidenceOriginCannotEnterTheNewProjection()throws Exception {
    Fixture f=fixture();((ObjectNode)f.view().at("/effectiveCatalog/records/2")).put("meaning","Changed public claim");
    assertThatThrownBy(()->OntologyReviewedComposition.projectIssueGuidedMembership(f.directory(),f.view(),f.packet(),f.scopes()))
        .isInstanceOf(IllegalArgumentException.class);
    Fixture missing=fixture();String evidence=missing.after().path("evidencePool").fieldNames().next();
    ((ObjectNode)missing.after().path("evidencePool")).remove(evidence);
    assertThatThrownBy(()->invoke("relationSetDerivedOrigins",new Class<?>[]{ObjectNode.class},missing.view()))
        .hasCauseInstanceOf(IllegalArgumentException.class);
  }

  @Test
  void theNewWrappedPartialViewStillCannotMasqueradeAsAWholeBusinessView() {
    ObjectNode partial=N.objectNode().put("schemaVersion",OntologyReviewedComposition.NATIVE_RELATION_SET_CONTINUATION_VIEW);
    assertThatThrownBy(()->OntologyReviewedComposition.issueGuidedViewForMembership(partial,false))
        .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("PARTIAL_VALUE_NOT_SUPPORTED");
  }
}
