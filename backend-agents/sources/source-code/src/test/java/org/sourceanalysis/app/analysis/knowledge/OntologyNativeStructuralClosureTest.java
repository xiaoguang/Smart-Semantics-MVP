package org.sourceanalysis.app.analysis.knowledge;
import static org.assertj.core.api.Assertions.*;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.*;
import java.util.List;
import org.junit.jupiter.api.Test;

class OntologyNativeStructuralClosureTest {
 static final JsonNodeFactory N=JsonNodeFactory.instance;
 @Test void parentCoverageRequiresNewRuleAndExactCompleteCurrentReview() throws Exception {
  var method=OntologyReviewedComposition.class.getDeclaredMethod("nativePathWasAdopted",String.class,String.class,ObjectNode.class,JsonNode.class);method.setAccessible(true);
  var current=N.objectNode();current.putObject("formula").putArray("operands").addObject().put("kind","LITERAL").put("expression","unit_cost");String sha=OntologyActualUseReadbackTest.hash(current);
  var view=N.objectNode();var c=view.putObject("nativeCorrections");var a=c.putArray("amendments").addObject().put("recordRef","record:one").put("disposition","ADOPTED").put("afterSha256",sha);a.putObject("independentReview").put("decision","ACCEPT");a.putObject("changes").putObject("/formula/operands/0").put("kind","SOURCE_EXPRESSION");var whole=a.putObject("recordReview").put("recordRef","record:one").put("valueSha256",sha).put("decision","ACCEPT");whole.putArray("remainingIssues");whole.putObject("knownIssueDispositions").put("missing","RESOLVED");
  assertThat(method.invoke(null,"record:one","/formula/operands/0/ref",view,current)).isEqualTo(false);
  c.put("revisionClosure","reviewed-structural-issue-closure");assertThat(method.invoke(null,"record:one","/formula/operands/0/ref",view,current)).isEqualTo(true);
  for(String wrong:List.of("/formula/operands/01/ref","/formula/operands/1/ref","/formula","/formula/operands"))assertThat(method.invoke(null,"record:one",wrong,view,current)).isEqualTo(false);
  assertThat(method.invoke(null,"record:other","/formula/operands/0/ref",view,current)).isEqualTo(false);
  whole.put("decision","REJECT");assertThat(method.invoke(null,"record:one","/formula/operands/0/ref",view,current)).isEqualTo(false);whole.put("decision","ACCEPT");
  whole.put("valueSha256","0".repeat(64));assertThat(method.invoke(null,"record:one","/formula/operands/0/ref",view,current)).isEqualTo(false);
 }
 @Test void currentClosureIncludesNormalizedOwnersAndRejectsUnknownMaterial() throws Exception {
  var method=OntologyReviewedComposition.class.getDeclaredMethod("nativeDependencyClosure",ArrayNode.class,ObjectNode.class,List.class);method.setAccessible(true);
  var groups=N.arrayNode();var rows=groups.addObject().putObject("input").putArray("records");var records=N.objectNode().putObject("effectiveCatalog").putArray("records");var view=N.objectNode();view.putObject("effectiveCatalog").set("records",records);
  for(int n=0;n<3;n++){String id="record:"+n;var r=rows.addObject().put("recordRef",id);var v=r.putObject("value");v.putObject("nativeRef").put("taskRef","task:neutral").put("category","entities").put("path","/ontology/entities/"+n);v.putObject("definition").put("businessName","Neutral "+n);records.addObject().put("id",id).put("kind","objects");}
  ((ObjectNode)rows.at("/0/value/definition")).set("ownerEntityRef",rows.at("/1/value/nativeRef").deepCopy());((ObjectNode)records.get(1)).put("ownerRef","record:2");
  var actual=(ObjectNode)method.invoke(null,groups,view,List.of("record:0"));assertThat(actual.path("nodes")).hasSize(3);assertThat(actual.path("edges")).hasSize(2);assertThat(actual.path("complete").asBoolean()).isTrue();
  ((ObjectNode)records.get(2)).put("ownerRef","outside:missing");assertThatThrownBy(()->method.invoke(null,groups,view,List.of("record:0"))).hasCauseInstanceOf(IllegalArgumentException.class);
 }
 @Test void fiveNodeClosureNeedsEveryCurrentWholeReviewAndKeepsIndependentSibling() {
  var directory=N.objectNode();var originals=directory.putArray("records");var view=N.objectNode();var records=view.putObject("effectiveCatalog").putArray("records");var members=view.putObject("nativeReviews").putArray("members");var corrections=view.putObject("nativeCorrections");var definitions=corrections.putObject("currentDefinitions");var amendments=corrections.putArray("amendments");var scopes=N.objectNode();scopes.putArray("scopes");
  String[] categories={"metrics","measures","dimensions","entities","entities","entities"};
  var values=new ObjectNode[6];
  for(int i=0;i<6;i++) {
   String ref="record:"+i;var original=originals.addObject().put("recordRef",ref).put("category",categories[i]).put("recordValidationState","VALID_FOR_REVIEW");original.putObject("nativeRef").put("taskRef","task:neutral").put("category",categories[i]).put("path","/ontology/"+categories[i]+"/"+i);original.putArray("issues");values[i]=original.putObject("nativeValue").put("name","Neutral "+i);
   var member=members.addObject().put("recordRef",ref).put("disposition",i==5?"ADOPTED":"CANDIDATE");member.putObject("claim").put("disposition",i==0?"ISSUE":"KEEP");member.putObject("independentReview").put("decision",i==5?"ACCEPT":"REJECT");
  }
  values[0].putObject("formula").put("operator","MULTIPLY").putArray("operands").addObject().put("kind","MEASURE").set("ref",originals.at("/1/nativeRef").deepCopy());((ArrayNode)values[0].at("/formula/operands")).addObject().put("kind","MEASURE").putObject("ref").put("taskRef","task:neutral").put("category","measures").put("path","/ontology/measures/99");values[0].putArray("dimensionRefs").add(originals.at("/2/nativeRef").deepCopy());
  ((ObjectNode)originals.get(0)).withArray("issues").addObject().put("issueRef","missing:operand").put("code","ONTOLOGY_RECORD_REFERENCE_INVALID").put("severity","ERROR").put("fieldPath","/ontology/metrics/0/formula/operands/1/ref");((ObjectNode)members.at("/0/claim")).put("field","/formula/operands/1/ref");
  values[1].putObject("expression").put("operator","OTHER").putArray("operands").addObject().put("kind","MEASURE").set("ref",originals.at("/1/nativeRef").deepCopy());values[1].set("ownerEntityRef",originals.at("/3/nativeRef").deepCopy());values[1].putArray("valueStages");var summary=values[1].putObject("valueSummary").put("state","COMPLETE");summary.putArray("stageRefs");summary.putArray("gaps");((ObjectNode)originals.get(1)).withArray("issues").addObject().put("issueRef","summary:missing").put("code","ONTOLOGY_VALUE_SUMMARY_COMPLETE_INVALID").put("severity","ERROR").put("fieldPath","/ontology/measures/1/valueSummary/state").put("expected","complete summaries retain their necessary actual stages").put("actual","no stage references");values[2].set("ownerEntityRef",originals.at("/4/nativeRef").deepCopy());
  for(int i=0;i<6;i++) {
   var current=values[i].deepCopy();if(i==0)((ArrayNode)current.at("/formula/operands")).set(1,N.objectNode().put("kind","LITERAL").put("expression","unit_cost"));else if(i==1)((ObjectNode)current.path("valueSummary")).put("state","PARTIAL");else if(i<5)current.putArray("evidence").addObject().put("sourceRef","source:neutral").put("quote","actual source");
   records.addObject().put("id","record:"+i).put("kind",categories[i]);definitions.set("record:"+i,current);
   if(i==5)continue;var amendment=amendments.addObject().put("recordRef","record:"+i).put("disposition","ADOPTED").put("afterSha256",OntologyActualUseReadbackTest.hash(current));amendment.putObject("independentReview").put("decision","ACCEPT");var changes=amendment.putObject("changes");if(i==0)changes.putObject("/formula/operands/1").put("kind","SOURCE_EXPRESSION");else if(i==1)changes.put("/valueSummary/state","PARTIAL");else changes.putObject("/evidence/0").put("unitRef","unit:neutral").put("startLine",1).put("endLine",1);
   var whole=amendment.putObject("recordReview").put("recordRef","record:"+i).put("valueSha256",OntologyActualUseReadbackTest.hash(current)).put("decision","ACCEPT");whole.putArray("remainingIssues");var known=whole.putObject("knownIssueDispositions");if(i==0)known.put("missing:operand","RESOLVED");if(i==1)known.put("summary:missing","RESOLVED");
  }
  var untouched=view.deepCopy();assertThat(OntologyReviewedComposition.projectIssueGuidedMembership(directory,view,N.objectNode(),scopes).path("effectiveMembership")).hasSize(1);
  corrections.put("revisionClosure","reviewed-structural-issue-closure");var complete=OntologyReviewedComposition.projectIssueGuidedMembership(directory,view,N.objectNode(),scopes);assertThat(complete.path("effectiveMembership")).hasSize(6);assertThat(complete.at("/issueDispositions/record:0/status").asText()).isEqualTo("EFFECTIVE");assertThat(complete.at("/issueDispositions/record:1/issues/0/status").asText()).isEqualTo("CLOSED_BY_AUTHENTICATED_REVISION");
  var ownerWhole=amendments.at("/4/recordReview").deepCopy();((ObjectNode)amendments.get(4)).remove("recordReview");var atomicOnly=OntologyReviewedComposition.projectIssueGuidedMembership(directory,view,N.objectNode(),scopes);assertThat(atomicOnly.at("/issueDispositions/record:4/status").asText()).isEqualTo("SEMANTIC_REVIEW_PENDING");assertThat(atomicOnly.at("/issueDispositions/record:0/status").asText()).isEqualTo("DEPENDENCY_NOT_EFFECTIVE");((ObjectNode)amendments.get(4)).set("recordReview",ownerWhole);
  ((ObjectNode)amendments.at("/4/recordReview")).put("decision","REJECT");var blocked=OntologyReviewedComposition.projectIssueGuidedMembership(directory,view,N.objectNode(),scopes);assertThat(blocked.at("/issueDispositions/record:0/status").asText()).isEqualTo("DEPENDENCY_NOT_EFFECTIVE");assertThat(blocked.at("/issueDispositions/record:5/status").asText()).isEqualTo("EFFECTIVE");
  assertThat(originals.at("/1/nativeValue/valueSummary/state").asText()).isEqualTo("COMPLETE");assertThat(untouched.at("/nativeCorrections/revisionClosure").isMissingNode()).isTrue();
 }
}
