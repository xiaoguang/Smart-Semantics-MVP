package org.sourceanalysis.app.analysis.knowledge;
import static org.assertj.core.api.Assertions.*;
import com.fasterxml.jackson.databind.*;import com.fasterxml.jackson.databind.node.*;import java.util.*;import java.lang.reflect.*;import org.junit.jupiter.api.Test;
/** Exercises the actual projection/membership consumers, without customer afterimages. */
class OntologyNativeMemberWholeAdoptionTest {
 static final JsonNodeFactory N=JsonNodeFactory.instance;
 static String hash(JsonNode n){return OntologyActualUseReadbackTest.hash(n);}
 static ObjectNode view(ObjectNode input){
  var value=(ObjectNode)input.at("/records/0/value/definition");var view=N.objectNode();view.putObject("effectiveCatalog").putArray("records").add(value.deepCopy().put("id","record:0").put("kind","objects"));
  ((ObjectNode)view.path("effectiveCatalog")).putArray("objects").add(view.at("/effectiveCatalog/records/0").deepCopy());((ObjectNode)view.path("effectiveCatalog")).putArray("relations");
  var origin=view.putArray("origins").addObject().put("recordRef","record:0").put("nativeValueSha256",hash(value));origin.set("nativeRef",input.at("/records/0/value/nativeRef"));
  var members=view.putObject("nativeReviews").putArray("members");for(int i=0;i<2;i++){var member=members.addObject().put("recordRef","record:0").put("nativeValueSha256",hash(value)).put("proposalTaskRef","old-read").put("checkTaskRef","old-check").put("proposalRawSha256","a".repeat(64)).put("checkRawSha256","b".repeat(64)).put("atomRef","old-"+i).put("disposition","CANDIDATE");member.putObject("claim").put("disposition",i==0?"ISSUE":"NEEDS_SOURCE");}
  view.putObject("nativeCorrections").put("revisionClosure","reviewed-structural-issue-closure").putObject("currentDefinitions");return view;
 }
 static ObjectNode batch(ObjectNode view,String digest)throws Exception {var m=OntologyReviewedComposition.class.getDeclaredMethod("nativeMemberReviewBatch",ObjectNode.class,String.class,String.class);m.setAccessible(true);return(ObjectNode)m.invoke(null,view,"record:0",digest);}
 static ObjectNode project(ObjectNode view,ArrayNode sessions)throws Exception {var m=OntologyReviewedComposition.class.getDeclaredMethod("projectNativeReviewedMembers",ObjectNode.class,ArrayNode.class,boolean.class,Set.class);m.setAccessible(true);return(ObjectNode)m.invoke(null,view,sessions,true,Set.of("record:0"));}
 static ArrayNode sessions(ObjectNode f,ObjectNode view,boolean reject)throws Exception {
  f.set("input",OntologyNativeMemberWholeReviewTest.JSON.parseCanonical(OntologyNativeMemberWholeReviewTest.JSON.encodeCanonical(f.path("input"))));
  var input=(ObjectNode)f.path("input");var map=(ObjectNode)f.path("sourceMap");map.putObject("nativeMemberWholePriorBatch").set("record:0",batch(view,hash(input.at("/records/0/value/definition"))));
  var read=OntologyRefinementMaterial.prepareScopedLive("READ",input,map);var proposal=OntologyNativeReviewMaterialTest.answer(input).put("schemaVersion","ontology-issue-guided-native-response");
  var check=OntologyNativeMemberWholeReviewTest.check(f);var response=OntologyNativeMemberWholeReviewTest.response(check);
  if(reject){var verdict=(ObjectNode)response.at("/recordReviews/record:0");verdict.put("decision","REJECT");verdict.withArray("remainingIssues").addObject().put("fieldPath","/businessName").put("problemCode","BUSINESS_RULE").put("problem","The current name contradicts this neutral source");}
  var sessions=N.arrayNode();var rows=sessions.addObject().put("sessionRef",input.path("scopeRef").asText()).putArray("readings");int i=0;
  for(var prepared:List.of(read,check)){var r=rows.addObject();var out=r.putObject("outcome").put("taskKey",prepared.request().taskId());out.putObject("request").put("inputBase64",Base64.getEncoder().encodeToString(prepared.request().untrustedInputJson().copyToByteArray()));out.putObject("metadata").set("sourceMap",prepared.sourceMap());out.set("response",i==0?proposal:response);r.putObject("raw").put("capturedUtf8Base64",Base64.getEncoder().encodeToString(OntologyNativeMemberWholeReviewTest.JSON.encodeCanonical(i++==0?proposal:response).copyToByteArray()));}
  return sessions;
 }
 static ObjectNode membership(ObjectNode input,ObjectNode view){var directory=N.objectNode();var row=directory.putArray("records").addObject().put("recordRef","record:0").put("category","entities").put("recordValidationState","VALID_FOR_REVIEW");row.set("nativeValue",input.at("/records/0/value/definition"));row.set("nativeRef",input.at("/records/0/value/nativeRef"));row.putArray("issues");var packet=N.objectNode();packet.set("sourceUnits",input.path("sourceUnits"));packet.set("codeUnits",input.path("codeUnits"));var scopes=N.objectNode();scopes.putArray("scopes");return OntologyReviewedComposition.projectIssueGuidedMembership(directory,view,packet,scopes);}
 @Test void wholeAcceptanceCanSupersedeOnlyTheExactlyFrozenSameBatchDuplicate()throws Exception {
  var f=OntologyNativeMemberWholeReviewTest.fixture(1);var original=view((ObjectNode)f.path("input"));var sessions=sessions(f,original,false);var after=project(original,sessions);
  assertThat(after.at("/nativeReviews/members")).isEqualTo(original.at("/nativeReviews/members"));assertThat(after.at("/nativeReviews/currentRecordReviews/0/wholeAccepted").asBoolean()).isTrue();assertThat(membership((ObjectNode)f.path("input"),after).path("effectiveMembership")).hasSize(1);
  var drift=original.deepCopy();((ObjectNode)drift.at("/nativeReviews/members/0")).put("checkRawSha256","c".repeat(64));assertThatThrownBy(()->project(drift,sessions)).hasCauseInstanceOf(IllegalArgumentException.class);
 }
 @Test void rejectedWholeKeepsLocatedRepairDiagnosticsWithoutAdoptingOrDeletingOldMembers()throws Exception {
  var f=OntologyNativeMemberWholeReviewTest.fixture(1);var original=view((ObjectNode)f.path("input"));var after=project(original,sessions(f,original,true));assertThat(after.at("/nativeReviews/members")).isEqualTo(original.at("/nativeReviews/members"));assertThat(membership((ObjectNode)f.path("input"),after).path("effectiveMembership")).isEmpty();
  var goals=N.arrayNode();var goal=goals.addObject();goal.set("input",f.path("input"));goal.set("sourceMap",f.path("sourceMap"));var m=OntologyReviewedComposition.class.getDeclaredMethod("nativeRepairMembers",ArrayNode.class,ObjectNode.class);m.setAccessible(true);var repairs=(ArrayNode)m.invoke(null,goals,after);assertThat(repairs).hasSize(1);assertThat(repairs.at("/0/repairDiagnostics/0/fieldPath").asText()).isEqualTo("/businessName");
 }
 @Test void newerWholeRejectionBlocksAnEarlierAcceptanceOfTheSameCurrentValue()throws Exception {
  var f=OntologyNativeMemberWholeReviewTest.fixture(1);var original=view((ObjectNode)f.path("input"));var accepted=project(original,sessions(f,original,false));var after=project(accepted,sessions(f,accepted,true));assertThat(membership((ObjectNode)f.path("input"),after).path("effectiveMembership")).isEmpty();
 }
 @Test void exactWholeDiagnosticActuallyPreparesACorrectionAndDoesNotCarryMemberContractIntoRepair()throws Exception {
  var f=OntologyNativeMemberWholeReviewTest.fixture(1);var original=view((ObjectNode)f.path("input"));var after=project(original,sessions(f,original,true));var groups=N.arrayNode();var group=groups.addObject();group.set("input",f.path("input"));group.set("sourceMap",f.path("sourceMap"));var collect=OntologyReviewedComposition.class.getDeclaredMethod("nativeRepairMembers",ArrayNode.class,ObjectNode.class);collect.setAccessible(true);var members=(ArrayNode)collect.invoke(null,groups,after);
  var material=OntologyActualUseApplicabilityTest.completeEntity();var policy=(ObjectNode)material.at("/sourceMap/nativeRepairPolicy");((ObjectNode)group.path("sourceMap")).putObject("nativeRecordAnchors").set("record:0",policy);var goals=N.arrayNode();var unresolved=N.arrayNode();var append=OntologyReviewedComposition.class.getDeclaredMethod("appendIssueGuidedRepairGoal",ArrayNode.class,ArrayNode.class,ObjectNode.class,ObjectNode.class,JsonNode.class,String.class,org.sourceanalysis.app.runtime.modeljob.PrivateModelJobResultStore.class,boolean.class);append.setAccessible(true);var dir=java.nio.file.Files.createTempDirectory("native-whole-diagnostic-test");try{var store=new org.sourceanalysis.app.runtime.modeljob.PrivateModelJobResultStore(dir,org.sourceanalysis.app.artifact.AnalysisRunId.parse("analysis-run:"+"c".repeat(64)),"ontology-refinement");append.invoke(null,goals,unresolved,group,(ObjectNode)group.at("/input/records/0"),members.get(0),policy.path("sourceBasisKey").asText(),store,false);assertThat(unresolved).isEmpty();assertThat(goals).hasSize(1);assertThat(goals.at("/0/sourceMap/nativeMemberReviewContract").isMissingNode()).isTrue();assertThat(goals.at("/0/input/allowedChanges/0/fields")).containsExactly(N.textNode("/businessName"));}finally{try(var paths=java.nio.file.Files.walk(dir)){for(var path:paths.sorted(java.util.Comparator.reverseOrder()).toList())java.nio.file.Files.delete(path);}}
 }

}
