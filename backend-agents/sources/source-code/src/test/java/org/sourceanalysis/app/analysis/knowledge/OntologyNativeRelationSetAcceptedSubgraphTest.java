package org.sourceanalysis.app.analysis.knowledge;

import static org.assertj.core.api.Assertions.*;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.*;
import java.lang.reflect.*;
import org.junit.jupiter.api.Test;

class OntologyNativeRelationSetAcceptedSubgraphTest {
  static final JsonNodeFactory N=JsonNodeFactory.instance;
  static ObjectNode reviewed(ObjectNode proposal)throws Exception {
    var check=OntologyNativeRelationSetRepairTest.checked(proposal);
    ObjectNode review=OntologyNativeRelationSetRepairTest.accepted(check);
    review.with("replacementReview").put("subject","INDEPENDENTLY_ACCEPTED_SUBGRAPH");
    for(JsonNode atom:check.input().path("atoms"))if("f1".equals(atom.at("/value/statement/localKey").asText()))
      review.with("atomicReviews").with(atom.path("atomRef").asText()).put("decision","REJECT").put("reason","New extra constraint not established");
    check.input().at("/currentRelationSet/originalCoverage").fields().forEachRemaining(e->{
      ObjectNode r=(ObjectNode)review.path("coverageReviews").get(e.getKey());r.set("acceptedStatementKeys",e.getValue().path("statementKeys").deepCopy());
    });return review;
  }
  static ObjectNode apply(ObjectNode proposal,ObjectNode review)throws Exception {
    var target=OntologyRecordCorrectionPolicy.reopenNativeRelationSet((ObjectNode)OntologyNativeRelationSetRepairTest.map("CORRECT","repair:one").path("nativeRelationSetPolicy"));
    try{return (ObjectNode)target.getClass().getMethod("materializeReviewed",ObjectNode.class,ObjectNode.class,ObjectNode.class,ObjectNode.class)
      .invoke(target,OntologyNativeRelationSetRepairTest.before(),proposal,OntologyNativeRelationSetRepairTest.input(),review);}
    catch(InvocationTargetException e){if(e.getCause() instanceof Exception failure)throw failure;throw e;}
  }
  @Test void acceptedFactsCanReplaceOriginalWithoutAdoptingAnUnneededRejectedExtra()throws Exception {
    ObjectNode proposal=OntologyNativeRelationSetRepairTest.proposal(),copy=proposal.deepCopy(),review=reviewed(proposal);ObjectNode value=apply(proposal,review);
    assertThat(value.path("relations")).hasSize(2);assertThat(value.path("facets")).isEmpty();assertThat(value.path("isolatedItems")).hasSize(1);
    for(JsonNode row:value.path("relations"))assertThat(row.at("/definition/jointFacetRefs")).isEmpty();
    assertThat(value.path("originalCoverage")).isEqualTo(proposal.at("/questionAnswers/issue:one/originalCoverage"));
    assertThat(value.at("/retainedOriginalFacets/cardinality")).isEqualTo(OntologyNativeRelationSetRepairTest.before().path("cardinality"));
    assertThat(proposal).isEqualTo(copy);
  }
  @Test void rejectedStatementCannotBeClaimedAsAcceptedOriginalCoverage()throws Exception {
    ObjectNode p=OntologyNativeRelationSetRepairTest.proposal(),r=reviewed(p);
    ((ObjectNode)r.path("coverageReviews").get("/conditions")).withArray("acceptedStatementKeys").add("f1");
    assertThatThrownBy(()->apply(p,r)).isInstanceOf(IllegalArgumentException.class).hasMessageContaining("COVERAGE");
  }
  @Test void acceptedFacetCannotOutliveARejectedOwner()throws Exception {
    ObjectNode p=OntologyNativeRelationSetRepairTest.proposal(),r=reviewed(p);
    for(JsonNode atom:OntologyRefinementMaterial.scopedLiveAtoms(p)){
      String key=atom.at("/value/statement/localKey").asText();
      r.with("atomicReviews").with(atom.path("atomRef").asText()).put("decision","r2".equals(key)?"REJECT":"ACCEPT");
    }
    assertThatThrownBy(()->apply(p,r)).isInstanceOf(IllegalArgumentException.class).hasMessageContaining("OWNER");
  }
  @Test void emptyRequiredMappingAndWholeRejectCannotBeRelabeledAsAdoption()throws Exception {
    ObjectNode p=OntologyNativeRelationSetRepairTest.proposal(),r=reviewed(p);
    ((ObjectNode)r.path("coverageReviews").get("/toEntityRef")).putArray("acceptedStatementKeys");
    assertThatThrownBy(()->apply(p,r)).isInstanceOf(IllegalArgumentException.class).hasMessageContaining("COVERAGE");
    ObjectNode bad=reviewed(p);bad.with("replacementReview").put("decision","REJECT");
    assertThatThrownBy(()->apply(p,bad)).isInstanceOf(IllegalArgumentException.class).hasMessageContaining("REVIEW");
  }
  @Test void localClaimKeysBindToTheExactOriginalAtomWithoutHashOrderGuessing()throws Exception {
    ObjectNode p=OntologyNativeRelationSetRepairTest.proposal(),r=reviewed(p).put("schemaVersion","ontology-native-relation-set-check-by-local-claim");
    ObjectNode byKey=N.objectNode();for(JsonNode atom:OntologyRefinementMaterial.scopedLiveAtoms(p))byKey.set(atom.at("/value/statement/localKey").asText(),r.path("atomicReviews").get(atom.path("atomRef").asText()));
    r.set("atomicReviews",byKey);ObjectNode value=apply(p,r);
    assertThat(value.path("relations")).hasSize(2);assertThat(value.at("/isolatedItems/0/localKey").asText()).isEqualTo("f1");
    byKey.set("not-proposed",byKey.remove("r1"));assertThatThrownBy(()->apply(p,r)).isInstanceOf(IllegalArgumentException.class);
  }
  @Test void existingContextQuoteLocationDoesNotAssertItsBusinessMeaningOrBorrowOtherSources()throws Exception {
    var target=OntologyRecordCorrectionPolicy.reopenNativeRelationSet((ObjectNode)OntologyNativeRelationSetRepairTest.map("CORRECT","repair:one").path("nativeRelationSetPolicy"));
    var method=target.getClass().getMethod("locateContextQuote",String.class,String.class,ObjectNode.class);
    ObjectNode input=OntologyNativeRelationSetRepairTest.input();String text=input.at("/sourceUnits/0/text").asText();
    JsonNode positions=(JsonNode)method.invoke(target,"unit:one",text,input);
    assertThat(positions).hasSize(1);assertThat(positions.get(0).path("unitRef").asText()).isEqualTo("unit:one");
    assertThat(positions.get(0).path("semanticAcceptance").asText()).isEqualTo("NOT_ESTABLISHED_BY_LOCATION");
    assertThat((JsonNode)method.invoke(target,"unit:one","not in source",input)).isEmpty();
    assertThatThrownBy(()->method.invoke(target,"unit:outside",text,input)).isInstanceOf(InvocationTargetException.class);
  }

}
