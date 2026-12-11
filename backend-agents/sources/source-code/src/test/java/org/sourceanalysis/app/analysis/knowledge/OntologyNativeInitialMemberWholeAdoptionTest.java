package org.sourceanalysis.app.analysis.knowledge;
import static org.assertj.core.api.Assertions.*;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.*;
import java.lang.reflect.*;import java.util.*;
import org.junit.jupiter.api.Test;

/** Exercises first-member adoption through the actual material/projection consumers. */
class OntologyNativeInitialMemberWholeAdoptionTest {
 static final JsonNodeFactory N=JsonNodeFactory.instance;
 static ArrayNode session(ObjectNode f,boolean issue) {
  f.set("input",OntologyNativeMemberWholeReviewTest.JSON.parseCanonical(OntologyNativeMemberWholeReviewTest.JSON.encodeCanonical(f.path("input"))));
  var in=(ObjectNode)f.path("input");var map=(ObjectNode)f.path("sourceMap");var read=OntologyRefinementMaterial.prepareScopedLive("READ",in,map);
  var proposal=OntologyNativeReviewMaterialTest.answer(in).put("schemaVersion","ontology-issue-guided-native-response");
  if(issue)((ObjectNode)proposal.at("/questionAnswers/question:0/items/0/statement")).put("disposition","ISSUE").put("problemCode","OTHER").put("field","/businessName").put("text","Neutral before requires a precise name review");
  var ci=in.deepCopy().put("taskRef","member-check");ci.set("actualProposal",proposal);ci.set("atoms",OntologyRefinementMaterial.scopedLiveAtoms(proposal));var cm=map.deepCopy();((ObjectNode)cm.path("scopedReadingTask")).put("stage","CHECK").put("taskKey","member-check");var check=OntologyRefinementMaterial.prepareScopedLive("CHECK",ci,cm);var answer=OntologyNativeMemberWholeReviewTest.response(check);
  if(issue){var whole=(ObjectNode)answer.at("/recordReviews/record:0");whole.put("decision","REJECT");whole.withArray("remainingIssues").addObject().put("fieldPath","/businessName").put("problemCode","BUSINESS_RULE").put("problem","Neutral before name is not supported");}
  var out=N.arrayNode();var rows=out.addObject().put("sessionRef",in.path("scopeRef").asText()).putArray("readings");int index=0;
  for(var prepared:List.of(read,check)){var response=index++==0?proposal:answer;var row=rows.addObject();var outcome=row.putObject("outcome").put("taskKey",prepared.request().taskId());outcome.putObject("request").put("inputBase64",Base64.getEncoder().encodeToString(prepared.request().untrustedInputJson().copyToByteArray()));outcome.putObject("metadata").set("sourceMap",prepared.sourceMap());outcome.set("response",response);row.putObject("raw").put("capturedUtf8Base64",Base64.getEncoder().encodeToString(OntologyNativeMemberWholeReviewTest.JSON.encodeCanonical(response).copyToByteArray()));}return out;
 }
 static ObjectNode project(ObjectNode view,ArrayNode sessions)throws Exception{var m=OntologyReviewedComposition.class.getDeclaredMethod("projectNativeReviewedMembers",ObjectNode.class,ArrayNode.class,boolean.class,Set.class);m.setAccessible(true);return(ObjectNode)m.invoke(null,view,sessions,false,Set.of());}
 static ObjectNode first(ObjectNode f){var v=OntologyNativeMemberWholeAdoptionTest.view((ObjectNode)f.path("input"));((ArrayNode)v.at("/nativeReviews/members")).removeAll();return v;}
 @Test void aFirstWholeAcceptanceMustKeepTheActualMemberAndItsNewBatchWithoutInventingAPrior()throws Exception {
  var f=OntologyNativeMemberWholeReviewTest.fixture(1);var before=first(f);var after=project(before,session(f,false));
  assertThat(after.at("/nativeReviews/members")).hasSize(1);var receipt=after.at("/nativeReviews/currentRecordReviews/0");assertThat(receipt.path("wholeAccepted").asBoolean()).isTrue();assertThat(receipt.has("priorMemberBatch")).isFalse();assertThat(receipt.path("memberBatch").isObject()).isTrue();
  assertThat(OntologyNativeMemberWholeAdoptionTest.membership((ObjectNode)f.path("input"),after).path("effectiveMembership")).hasSize(1);
  var drift=first(f);((ObjectNode)drift.at("/origins/0")).put("nativeValueSha256","f".repeat(64));assertThatThrownBy(()->project(drift,session(f,false))).hasCauseInstanceOf(IllegalArgumentException.class);
  assertThatThrownBy(()->project(OntologyNativeMemberWholeAdoptionTest.view((ObjectNode)f.path("input")),session(f,false))).hasCauseInstanceOf(IllegalArgumentException.class);
 }
 @Test void aFirstRejectedBeforeStillProvidesPreciseDiagnosticsForTheExistingCorrectionPolicy()throws Exception {
  var f=OntologyNativeMemberWholeReviewTest.fixture(1);var after=project(first(f),session(f,true));assertThat(after.at("/nativeReviews/members")).hasSize(1);assertThat(after.at("/nativeReviews/currentRecordReviews/0/wholeAccepted").asBoolean()).isFalse();
  var goals=N.arrayNode();goals.addObject().set("input",f.path("input"));var m=OntologyReviewedComposition.class.getDeclaredMethod("nativeRepairMembers",ArrayNode.class,ObjectNode.class);m.setAccessible(true);var repairs=(ArrayNode)m.invoke(null,goals,after);assertThat(repairs).hasSize(1);assertThat(repairs.at("/0/repairDiagnostics/0/fieldPath").asText()).isEqualTo("/businessName");assertThat(after.at("/nativeReviews/currentRecordReviews/0/memberBatch").isObject()).isTrue();
 }
}
