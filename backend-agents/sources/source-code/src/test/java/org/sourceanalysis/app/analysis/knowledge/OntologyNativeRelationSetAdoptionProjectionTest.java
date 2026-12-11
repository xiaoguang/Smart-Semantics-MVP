package org.sourceanalysis.app.analysis.knowledge;

import static org.assertj.core.api.Assertions.*;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.*;
import java.lang.reflect.*;
import java.util.*;
import org.junit.jupiter.api.Test;

/** Pure values only: no Verified authority is constructed or claimed by these fixtures. */
class OntologyNativeRelationSetAdoptionProjectionTest {
  static final JsonNodeFactory N=JsonNodeFactory.instance;
  static ObjectNode view(){ObjectNode v=N.objectNode(),catalog=v.putObject("effectiveCatalog");ArrayNode records=catalog.putArray("records"),relations=catalog.putArray("relations");
    ObjectNode target=OntologyNativeRelationSetRepairTest.before().put("id","record:neutral").put("key","record:neutral").put("kind","relations").put("name","Old mixed reference");records.add(target);relations.add(target.deepCopy());
    ObjectNode other=N.objectNode().put("id","protected:relation").put("key","protected:relation").put("kind","relations").put("name","Protected role");other.putArray("orderedOperands").add("x").add("x").add("y");records.add(other);relations.add(other.deepCopy());
    ObjectNode layer=v.putObject("nativeCorrections");layer.putArray("amendments").addObject().put("recordRef","protected:relation").put("disposition","ADOPTED").put("revisionSha256","a".repeat(64));layer.putArray("candidates");layer.putObject("currentDefinitions").putObject("protected:relation").put("meaning","Protected current value");return v;}
  static ObjectNode capture(OntologyRefinementInput.PreparedRead p,ObjectNode response){ObjectNode root=N.objectNode(),outcome=root.putObject("outcome").put("taskKey",p.request().taskId()).put("kind",p.request().taskKind());
    outcome.set("response",response);outcome.putObject("metadata").set("sourceMap",p.sourceMap());ObjectNode request=outcome.putObject("request");request.put("inputBase64",Base64.getEncoder().encodeToString(p.request().untrustedInputJson().copyToByteArray())).put("schemaBase64",Base64.getEncoder().encodeToString(p.request().outputJsonSchema().copyToByteArray())).put("systemInstructions",p.request().systemInstructions());
    root.putObject("raw").put("status","COMPLETE").put("capturedUtf8Base64",Base64.getEncoder().encodeToString(OntologyNativeRelationSetRepairTest.C.encodeCanonical(response).copyToByteArray()));return root;}
  record Fixture(ObjectNode goal,ObjectNode session,ObjectNode review){}
  static Fixture fixture(boolean rejectExtra)throws Exception {
    ObjectNode in=OntologyNativeRelationSetRepairTest.input(),map=OntologyNativeRelationSetRepairTest.map("CORRECT","repair:one");map.with("nativeRelationSetPolicy").put("schemaVersion","ontology-native-relation-set-policy-with-shared-source-quotes");
    var correct=OntologyRefinementMaterial.prepareScopedLive("CORRECT",in,map);ObjectNode p=OntologyNativeRelationSetRepairTest.proposal().put("schemaVersion","ontology-native-relation-set-response-with-unit-references");OntologyNativeRelationSetRepairTest.removeCoordinates(p);
    ObjectNode checkMap=map.deepCopy().put("nativeRelationSetCheckMode","review-bound-source-evidence-by-local-claim");checkMap.with("scopedReadingTask").put("stage","CHECK").put("taskKey","check:one");ObjectNode checkInput=in.deepCopy().put("taskRef","check:one");checkInput.remove(List.of("priorProposal","errors","lockedRecordRefs"));checkInput.set("actualProposal",p);checkInput.set("atoms",OntologyRefinementMaterial.scopedLiveAtoms(p));var checked=OntologyRefinementMaterial.prepareScopedLive("CHECK",checkInput,checkMap);
    ObjectNode review=OntologyNativeRelationSetLocalClaimCheckTest.accepted(checked);if(rejectExtra)review.with("atomicReviews").with("f1").put("decision","REJECT").put("reason","Unneeded extra not established");
    ObjectNode goal=N.objectNode().put("stableIdentity",map.at("/nativeRepairPolicy/stableIdentity").asText());goal.set("input",in);goal.set("sourceMap",map);
    ObjectNode session=N.objectNode();session.putArray("readings").add(capture(correct,p)).add(capture(checked,review));return new Fixture(goal,session,review);
  }
  static void project(ObjectNode view,Fixture f)throws Exception {Method m=OntologyReviewedComposition.class.getDeclaredMethod("projectNativeRepairSession",ObjectNode.class,ObjectNode.class,ObjectNode.class,ObjectNode.class,Set.class);m.setAccessible(true);try{m.invoke(null,view,f.goal(),f.session(),view.path("nativeCorrections"),new HashSet<String>());}catch(InvocationTargetException x){if(x.getCause() instanceof Exception e)throw e;throw x;}}
  @Test void acceptedSetReplacesOnlyTargetAndRetainsOriginalUnprovenFacetsAndProtectedValues()throws Exception {
    var f=fixture(false);ObjectNode before=view(),after=before.deepCopy();project(after,f);
    assertThat(after.at("/nativeCorrections/relationSetReplacements")).hasSize(1);JsonNode replacement=after.at("/nativeCorrections/relationSetReplacements/0");
    assertThat(replacement.path("disposition").asText()).isEqualTo("ADOPTED");assertThat(replacement.path("originalDisposition").asText()).isEqualTo("SUPERSEDED");
    assertThat(replacement.at("/after/relations")).hasSize(2);assertThat(replacement.at("/after/retainedOriginalFacets/cardinality")).isEqualTo(OntologyNativeRelationSetRepairTest.before().path("cardinality"));
    JsonNode endpointWitnesses=replacement.path("endpointDefinitionWitnesses");
    assertThat(endpointWitnesses).hasSize(2);
    for(String endpoint:List.of("object:one","object:two")) {
      JsonNode source=null;for(JsonNode row:f.goal().at("/input/records"))if(endpoint.equals(row.path("recordRef").asText()))source=row;
      assertThat(source).isNotNull();assertThat(endpointWitnesses.path(endpoint).path("nativeRef")).isEqualTo(source.path("nativeRef"));
      assertThat(endpointWitnesses.path(endpoint).path("valueSha256").asText()).isEqualTo(OntologyNativeRelationSetRepairTest.hash(source.path("value")));
      assertThat(endpointWitnesses.path(endpoint).has("accepted")).isFalse();
    }
    assertThat(after.at("/nativeCorrections/amendments")).isEqualTo(before.at("/nativeCorrections/amendments"));assertThat(after.at("/nativeCorrections/currentDefinitions/protected:relation")).isEqualTo(before.at("/nativeCorrections/currentDefinitions/protected:relation"));
    assertThat(after.at("/effectiveCatalog/records")).hasSize(3);for(JsonNode row:after.at("/effectiveCatalog/records"))assertThat(row.path("id").asText()).isNotEqualTo("record:neutral");
    assertThat(after.at("/effectiveCatalog/relations/2")).isEqualTo(before.at("/effectiveCatalog/relations/1"));
    ObjectNode snapshot=after.deepCopy();project(after,f);assertThat(after).isEqualTo(snapshot);
  }
  @Test void rejectedExtraStaysCandidateAndDoesNotAppearInTheAdoptedFacetLinks()throws Exception {
    var f=fixture(true);ObjectNode after=view();project(after,f);
    JsonNode a=after.at("/nativeCorrections/relationSetReplacements/0/after");assertThat(a.path("relations")).hasSize(2);assertThat(a.path("facets")).isEmpty();assertThat(a.path("isolatedItems")).hasSize(1);
    for(JsonNode row:a.path("relations"))assertThat(row.at("/definition/jointFacetRefs")).isEmpty();
  }
  @Test void wholeRejectOrChangedCurrentValueNeverDeactivatesTheOldRecord()throws Exception {
    var f=fixture(false);f.review().with("replacementReview").put("decision","REJECT");ObjectNode unchanged=view();
    assertThatThrownBy(()->project(unchanged,f)).isInstanceOf(IllegalArgumentException.class);
    assertThat(unchanged).isEqualTo(view());
    var g=fixture(false);ObjectNode drift=view();((ObjectNode)drift.at("/effectiveCatalog/records/0")).put("meaning","Drifted current meaning");ObjectNode copy=drift.deepCopy();
    assertThatThrownBy(()->project(drift,g)).isInstanceOf(IllegalArgumentException.class);assertThat(drift).isEqualTo(copy);
  }
}
