package org.sourceanalysis.app.analysis.interpretation.ontology;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Pure field ownership and reconstruction; these neutral values are not model answers. */
class OntologyGroupedReferenceReadingsTest {
  static final JsonNodeFactory N=JsonNodeFactory.instance;

  @Test void twoPartsRebuildTheFullRootWithoutClaimingAModelRawOrSemanticAcceptance() {
    Fixture f=new Fixture();var plan=OntologyGroupedReferenceReadings.plan(f.input,f.schema,f.map,List.of(List.of("P1"),List.of("P2")));
    var result=OntologyGroupedReferenceReadings.derive(f.input,f.schema,f.map,plan,List.of(f.capture(plan,0),f.capture(plan,1)));
    assertThat(result.response().at("/entityChecks").size()).isEqualTo(3);
    assertThat(result.response().at("/linkResults").size()).isEqualTo(2);
    assertThat(result.response().at("/scopeAssessment/readUseRefs")).isEqualTo(N.arrayNode().add("U1").add("U2").add("U3"));
    assertThat(result.response().at("/scopeAssessment/limitations")).isEqualTo(N.arrayNode().add("same limitation").add("same limitation"));
    assertThat(result.response().path("unknowns")).isEqualTo(N.arrayNode().add("same unknown").add("same unknown"));
    assertThat(result.resolution().path("relations")).isEmpty();
    assertThat(result.origins().path("/linkResults/P1/state").get(0).path("partKey")).isEqualTo(plan.at("/parts/0/partKey"));
    assertThat(result.formalAuthority()).isFalse();
    ObjectNode publicValue=result.response();publicValue.remove("entityChecks");
    assertThat(result.response().path("entityChecks").size()).isEqualTo(3);
  }

  @Test void missingDuplicateAndCrossOwnerFieldsAreRejected() {
    Fixture f=new Fixture();var plan=OntologyGroupedReferenceReadings.plan(f.input,f.schema,f.map,List.of(List.of("P1"),List.of("P2")));
    var one=f.capture(plan,0);var two=f.capture(plan,1);
    assertThatThrownBy(()->OntologyGroupedReferenceReadings.derive(f.input,f.schema,f.map,plan,List.of(one))).isInstanceOf(IllegalArgumentException.class);
    assertThatThrownBy(()->OntologyGroupedReferenceReadings.derive(f.input,f.schema,f.map,plan,List.of(one,one))).isInstanceOf(IllegalArgumentException.class);
    ObjectNode bad=two.deepCopy();((ObjectNode)bad.at("/response/entityChecks")).set("A",check());
    assertThatThrownBy(()->OntologyGroupedReferenceReadings.derive(f.input,f.schema,f.map,plan,List.of(one,bad))).isInstanceOf(IllegalArgumentException.class);
  }

  @Test void driftedTaskSourceSchemaPlanAndUnselectedScopeAreRejected() {
    Fixture f=new Fixture();var plan=OntologyGroupedReferenceReadings.plan(f.input,f.schema,f.map,List.of(List.of("P1"),List.of("P2")));
    var one=f.capture(plan,0);var two=f.capture(plan,1);
    ObjectNode wrongTask=one.deepCopy();((ObjectNode)wrongTask.path("response")).put("taskRef","other");
    assertThatThrownBy(()->OntologyGroupedReferenceReadings.derive(f.input,f.schema,f.map,plan,List.of(wrongTask,two))).isInstanceOf(IllegalArgumentException.class);
    ObjectNode wrongScope=one.deepCopy();((ArrayNode)wrongScope.at("/response/scopeAssessment/readUseRefs")).add("U3");
    assertThatThrownBy(()->OntologyGroupedReferenceReadings.derive(f.input,f.schema,f.map,plan,List.of(wrongScope,two))).isInstanceOf(IllegalArgumentException.class);
    ObjectNode otherMap=f.map.deepCopy();otherMap.put("drift",true);
    assertThatThrownBy(()->OntologyGroupedReferenceReadings.derive(f.input,f.schema,otherMap,plan,List.of(one,two))).isInstanceOf(IllegalArgumentException.class);
    ObjectNode otherSchema=f.schema.deepCopy();otherSchema.put("title","drift");
    assertThatThrownBy(()->OntologyGroupedReferenceReadings.derive(f.input,otherSchema,f.map,plan,List.of(one,two))).isInstanceOf(IllegalArgumentException.class);
    ObjectNode otherPlan=plan.deepCopy();((ObjectNode)otherPlan.at("/parts/1")).set("ownedAliases",N.arrayNode().add("A").add("C"));
    assertThatThrownBy(()->OntologyGroupedReferenceReadings.derive(f.input,f.schema,f.map,otherPlan,List.of(one,two))).isInstanceOf(IllegalArgumentException.class);
  }

  @Test void originalComparisonScopeCannotBeDroppedOrRepeated() {
    Fixture f=new Fixture();
    assertThatThrownBy(()->OntologyGroupedReferenceReadings.plan(f.input,f.schema,f.map,List.of(List.of("P1")))).isInstanceOf(IllegalArgumentException.class);
    assertThatThrownBy(()->OntologyGroupedReferenceReadings.plan(f.input,f.schema,f.map,List.of(List.of("P1"),List.of("P1","P2")))).isInstanceOf(IllegalArgumentException.class);
  }

  @Test void canonicalObjectReorderingCannotChangeThePartPlan() {
    Fixture f=new Fixture();var groups=List.of(List.of("P1"),List.of("P2"));
    ObjectNode before=OntologyGroupedReferenceReadings.plan(f.input,f.schema,f.map,groups);
    ObjectNode reordered=f.input.deepCopy(),catalog=N.objectNode();
    for(String alias:List.of("B","A","C"))catalog.set(alias,f.input.path("entityCatalog").path(alias).deepCopy());
    reordered.set("entityCatalog",catalog);
    assertThat(OntologyGroupedReferenceReadings.plan(reordered,f.schema,f.map,groups)).isEqualTo(before);
  }

  @Test void illegalDuplicateReadUseInsideOnePartCannotBeLaunderedByTheUnion() {
    Fixture f=new Fixture();var plan=OntologyGroupedReferenceReadings.plan(f.input,f.schema,f.map,List.of(List.of("P1"),List.of("P2")));
    var one=f.capture(plan,0);var two=f.capture(plan,1);
    ((ArrayNode)one.at("/response/scopeAssessment/readUseRefs")).add("U1");
    assertThatThrownBy(()->OntologyGroupedReferenceReadings.derive(f.input,f.schema,f.map,plan,List.of(one,two))).isInstanceOf(IllegalArgumentException.class);
  }

  static ObjectNode check(){return N.objectNode().put("state","UNRESOLVED");}
  static ObjectNode closed(){return N.objectNode().put("type","object").put("additionalProperties",false).set("properties",N.objectNode());}
  static ObjectNode string(){return N.objectNode().put("type","string");}
  static ObjectNode array(JsonNode item){return N.objectNode().put("type","array").set("items",item);}
  static void field(ObjectNode schema,String key,JsonNode shape){((ObjectNode)schema.path("properties")).set(key,shape);schema.withArray("required").add(key);}
  static final class Fixture {
    final ObjectNode input=N.objectNode(),schema=closed(),map=N.objectNode();
    Fixture(){
      input.putObject("task").put("taskRef","reference:neutral").put("kindVariant","GENERAL_LINK");
      var aliases=input.putObject("entityCatalog");
      for(String a:List.of("A","B","C"))aliases.putObject(a).put("taskRef","local:"+a).put("category","entities").put("path","/ontology/entities/0");
      input.putArray("uses");for(String u:List.of("U1","U2","U3"))input.withArray("uses").addObject().put("useRef",u);
      var pairs=input.putObject("fixedLinkPairs");
      for(int i=1;i<=2;i++){var p=pairs.putObject("P"+i);p.putArray("leftDefinitions").add("A");p.putArray("rightDefinitions").add(i==1?"B":"C");p.put("leftUse","U1").put("rightUse","U"+(i+1));}
      map.set("useFirstEntityCatalog",aliases.deepCopy());map.putObject("issuedEvidenceUnits");var endpoints=map.putObject("useFirstEndpointCatalog");
      for(int i=1;i<=2;i++){var p=endpoints.putObject("P"+i);p.putObject("leftDefinitions").set("A",aliases.path("A"));String a=i==1?"B":"C";p.putObject("rightDefinitions").set(a,aliases.path(a));}
      schema.put("$id","urn:sourceanalysis:ontology-reference-response-v3");schema.put("$schema","https://json-schema.org/draft/2020-12/schema");
      field(schema,"taskRef",N.objectNode().put("const","reference:neutral"));field(schema,"kind",N.objectNode().put("const","REFERENCE"));field(schema,"kindVariant",N.objectNode().put("const","GENERAL_LINK"));
      var checks=closed();var details=closed();
      for(String a:List.of("A","B","C")){var shape=closed();field(shape,"state",N.objectNode().put("const","UNRESOLVED"));field(checks,a,shape);field(details,a,closed());}
      field(schema,"entityChecks",checks);field(schema,"entityDetails",details);field(schema,"typeCorrespondences",closed());
      var links=closed();for(String a:List.of("P1","P2")){var link=closed();field(link,"state",N.objectNode().put("const","UNRESOLVED"));field(link,"bindings",array(closed()));field(links,a,link);}field(schema,"linkResults",links);
      var scope=closed();field(scope,"readUseRefs",array(string()));field(scope,"limitations",array(string()));field(scope,"unresolvedScope",array(string()));field(schema,"scopeAssessment",scope);field(schema,"unknowns",array(string()));
    }
    ObjectNode capture(ObjectNode plan,int index){
      var spec=plan.at("/parts/"+index);ObjectNode result=N.objectNode().put("partKey",spec.path("partKey").asText());
      ObjectNode response=result.putObject("response").put("taskRef","reference:neutral").put("kind","REFERENCE").put("kindVariant","GENERAL_LINK");
      var checks=response.putObject("entityChecks");var details=response.putObject("entityDetails");
      for(JsonNode a:spec.path("ownedAliases")){checks.set(a.asText(),check());details.putObject(a.asText());}
      var links=response.putObject("linkResults");for(JsonNode a:spec.path("pairKeys")){var v=links.putObject(a.asText()).put("state","UNRESOLVED");v.putArray("bindings");}
      response.putObject("typeCorrespondences");response.putArray("unknowns").add("same unknown");var scope=response.putObject("scopeAssessment");scope.set("readUseRefs",spec.path("useRefs").deepCopy());scope.putArray("limitations").add("same limitation");scope.putArray("unresolvedScope").add("unproved");return result;
    }
  }
}
