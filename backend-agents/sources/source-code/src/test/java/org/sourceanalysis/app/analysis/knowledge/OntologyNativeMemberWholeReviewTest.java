package org.sourceanalysis.app.analysis.knowledge;

import static org.assertj.core.api.Assertions.*;
import com.fasterxml.jackson.databind.*;
import com.fasterxml.jackson.databind.node.*;
import java.util.*;
import java.lang.reflect.*;
import org.junit.jupiter.api.Test;
import org.sourceanalysis.app.artifact.CanonicalJsonCodec;

/** Neutral current-record checks; no PATCH or customer afterimage is manufactured. */
class OntologyNativeMemberWholeReviewTest {
 @Test void newMemberReadSchemaCannotSuggestOtherStatementKindsOrReuseInsteadOfItsSummary() {
  var f=fixture(1);var read=OntologyRefinementMaterial.prepareScopedLive("READ",(ObjectNode)f.path("input"),(ObjectNode)f.path("sourceMap"));
  assertThat(read.schema().at("/$defs/statement/anyOf")).hasSize(1);
  assertThat(read.schema().at("/$defs/statement/anyOf/0/properties/kind/const").asText()).isEqualTo("MEMBER_REVIEW");
  assertThat(read.schema().at("/$defs/answer/properties/items/items/anyOf")).hasSize(1);
 }
 static final JsonNodeFactory N=JsonNodeFactory.instance;static final CanonicalJsonCodec JSON=new CanonicalJsonCodec();
 static final String CONTRACT="current-record-with-separate-diagnostics";
 static ObjectNode fixture(int count){
  var full=OntologyActualUseApplicabilityTest.completeEntity();var original=(ObjectNode)full.path("input");var input=OntologyNativeReviewMaterialTest.input(count).put("schemaVersion","ontology-issue-guided-native-reading");
  for(int i=0;i<count;i++){var row=(ObjectNode)input.path("records").get(i);row.put("category","objects");var value=(ObjectNode)row.path("value");value.set("definition",original.at("/records/0/value").deepCopy());((ObjectNode)value.path("nativeRef")).put("taskRef","local:neutral").put("category","entities").put("path","/ontology/entities/"+i);value.putArray("knownIssues");}
  input.set("sourceUnits",original.path("sourceUnits").deepCopy());input.set("codeUnits",original.path("codeUnits").deepCopy());input.set("taskContexts",original.path("taskContexts").deepCopy());
  var map=OntologyNativeReviewMaterialTest.binding("READ","native-read");((ObjectNode)map.path("scopedReadingTask")).put("protocolVersion","issue-guided-native-review").putArray("scopeTaskRefs").add("local:neutral");map.put("nativeReadingRepresentation",OntologyNativeReadingHandoff.CLOSED_SCHEMA_USE_CONTEXT_REPRESENTATION).put("nativeMemberReviewContract",CONTRACT);map.set("nativeSourceAliases",full.at("/sourceMap/nativeSourceAliases").deepCopy());
  var f=N.objectNode();f.set("input",input);f.set("sourceMap",map);return f;
 }
 static OntologyRefinementInput.PreparedRead check(ObjectNode f){
  var input=((ObjectNode)f.path("input")).deepCopy();var proposal=OntologyNativeReviewMaterialTest.answer(input).put("schemaVersion","ontology-issue-guided-native-response");
  input.put("taskRef","member-check");input.set("actualProposal",proposal);input.set("atoms",OntologyRefinementMaterial.scopedLiveAtoms(proposal));var map=((ObjectNode)f.path("sourceMap")).deepCopy();((ObjectNode)map.path("scopedReadingTask")).put("stage","CHECK").put("taskKey","member-check");return OntologyRefinementMaterial.prepareScopedLive("CHECK",input,map);
 }
 @Test void oneSummaryPerQuestionAndOneCurrentDefinitionLocationForEachTarget(){
  var f=fixture(2);var read=OntologyRefinementMaterial.prepareScopedLive("READ",(ObjectNode)f.path("input"),(ObjectNode)f.path("sourceMap"));
  assertThat(read.schema().at("/$defs/answer/properties/items/maxItems").asInt()).isEqualTo(1);
  var doubleAnswer=OntologyNativeReviewMaterialTest.answer((ObjectNode)f.path("input")).put("schemaVersion","ontology-issue-guided-native-response");var items=(ArrayNode)doubleAnswer.at("/questionAnswers/question:0/items");items.add(items.get(0).deepCopy());assertThatThrownBy(()->OntologyRefinementMaterial.parseScopedLive(read,JSON.encodeCanonical(doubleAnswer))).isInstanceOf(IllegalArgumentException.class);
  var prepared=check(f);var sent=JSON.parseCanonical(prepared.request().untrustedInputJson());assertThat(sent.path("currentRecords").size()).isEqualTo(2);
  assertThat(sent.at("/currentRecords/record:0/definitionPointer").asText()).isEqualTo("/records/0/value/definition");assertThat(sent.at("/currentRecords/record:0").has("value")).isFalse();assertThat(sent.path("records")).isEqualTo(f.at("/input/records"));
  assertThat(prepared.schema().at("/properties/recordReviews/properties/record:0").isObject()).isTrue();
  var legacy=((ObjectNode)f.path("sourceMap")).deepCopy();legacy.remove("nativeMemberReviewContract");assertThat(OntologyRefinementMaterial.prepareScopedLive("READ",(ObjectNode)f.path("input"),legacy).schema().at("/$defs/answer/properties/items/maxItems").isMissingNode()).isTrue();
 }
 static ObjectNode response(OntologyRefinementInput.PreparedRead prepared){
  var input=prepared.input();var sent=JSON.parseCanonical(prepared.request().untrustedInputJson());var out=N.objectNode().put("schemaVersion","ontology-issue-guided-native-response").put("taskRef",prepared.request().taskId());
  var atoms=out.putObject("atomicReviews");for(var atom:input.path("atoms")){var verdict=atoms.putObject(atom.path("atomRef").asText()).put("decision","ACCEPT").put("reason","Neutral proposal fact matches provided source");verdict.putArray("evidence").addObject().put("unitRef","unit:ui").put("startLine",1).put("endLine",1);verdict.putArray("issues");}
  var unanswered=out.putObject("unansweredRequirements");for(var q:input.path("questions"))unanswered.putArray(q.path("questionRef").asText());var reviews=out.putObject("recordReviews");
  sent.path("currentRecords").fields().forEachRemaining(e->{var r=reviews.putObject(e.getKey()).put("recordRef",e.getKey()).put("valueSha256",e.getValue().path("valueSha256").asText()).put("decision","ACCEPT").put("reason","Neutral bounded current definition supported");r.putObject("knownIssueDispositions");r.putArray("remainingIssues");r.putArray("evidence").addObject().put("unitRef","unit:ui").put("startLine",1).put("endLine",1);r.putObject("semanticChecks");var limits=r.putObject("retainedLimits");e.getValue().path("declaredUnknowns").fieldNames().forEachRemaining(path->limits.putObject(path).put("disposition","RETAIN_AS_LIMIT").put("reason","Keep the explicitly bounded unknown"));});return out;
 }
 static ObjectNode results(OntologyRefinementInput.PreparedRead prepared,ObjectNode response)throws Exception {Method m=OntologyRefinementMaterial.class.getDeclaredMethod("nativeMemberRecordReviewResults",OntologyRefinementInput.PreparedRead.class,ObjectNode.class);m.setAccessible(true);return(ObjectNode)m.invoke(null,prepared,response);}
 @Test void modelCannotSubstituteCurrentLocationAndHistoricalMultiProposalRemainsHistorical() {
  var f=fixture(1);var prepared=check(f);var presented=(ObjectNode)JSON.parseCanonical(prepared.request().untrustedInputJson());
  ((ObjectNode)presented.at("/currentRecords/record:0")).put("definitionPointer","/records/9/value/definition");
  assertThatThrownBy(()->OntologyRefinementMaterial.prepareScopedLive("CHECK",presented,prepared.sourceMap())).isInstanceOf(IllegalArgumentException.class);
  var raw=((ObjectNode)f.path("input")).deepCopy();var old=OntologyNativeReviewMaterialTest.answer(raw).put("schemaVersion","ontology-issue-guided-native-response");var items=(ArrayNode)old.at("/questionAnswers/question:0/items");items.add(items.get(0).deepCopy());raw.put("taskRef","member-check");raw.set("actualProposal",old);raw.set("atoms",OntologyRefinementMaterial.scopedLiveAtoms(old));
  var map=prepared.sourceMap().deepCopy();map.putObject("savedNativeProposal").put("sourceRun","analysis-run:"+"a".repeat(64)).put("sourceTask","native-read").put("responseSchema","ontology-issue-guided-native-response").put("responseSha256",OntologyPublicationSupport.sha256Hex(JSON.encodeCanonical(old).copyToByteArray()));
  assertThat(OntologyRefinementMaterial.prepareScopedLive("CHECK",raw,map).input().path("atoms")).hasSize(2);
 }
 @Test void exactCurrentCitationFailureStaysOpenEvenIfTheModelAcceptsTheRecord()throws Exception {
  var f=fixture(1);var input=(ObjectNode)f.path("input");((ObjectNode)input.at("/records/0/value/definition/evidence/0")).put("contextBefore","this text does not precede the quote");
  var packet=N.objectNode();packet.set("sourceUnits",input.path("sourceUnits").deepCopy());packet.set("codeUnits",input.path("codeUnits").deepCopy());var refs=packet.putObject("taskCodeUnits").putArray("local:neutral");for(var unit:input.path("codeUnits"))refs.add(unit.path("unitRef").asText());
  var goal=N.objectNode();goal.set("input",input);goal.set("sourceMap",f.path("sourceMap"));var m=OntologyReviewedComposition.class.getDeclaredMethod("appendCurrentCitationIssues",ArrayNode.class,ObjectNode.class,ObjectNode.class,List.class);m.setAccessible(true);m.invoke(null,N.arrayNode().add(goal),packet,N.objectNode(),List.of("record:0"));
  var known=input.at("/records/0/value/knownIssues");assertThat(known).isNotEmpty();var prepared=check(f);var answer=response(prepared);var statuses=(ObjectNode)answer.at("/recordReviews/record:0/knownIssueDispositions");for(var issue:known)statuses.put(issue.path("issueRef").asText(),"OPEN");
  var parsed=OntologyRefinementMaterial.parseScopedLive(prepared,JSON.encodeCanonical(answer));var result=results(prepared,parsed);assertThat(result.at("/record:0/wholeAccepted").asBoolean()).isFalse();assertThat(result.at("/record:0/diagnostics")).isNotEmpty();
  statuses.put(known.get(0).path("issueRef").asText(),"RESOLVED");assertThatThrownBy(()->OntologyRefinementMaterial.parseScopedLive(prepared,JSON.encodeCanonical(answer))).isInstanceOf(IllegalArgumentException.class);
 }
 @Test void rejectingTheCurrentRecordMustKeepPreciselyLocatedDiagnostics()throws Exception {
  var prepared=check(fixture(1));var positive=response(prepared);var parsed=OntologyRefinementMaterial.parseScopedLive(prepared,JSON.encodeCanonical(positive));assertThat(results(prepared,parsed).at("/record:0/wholeAccepted").asBoolean()).isTrue();
  var negative=positive.deepCopy();var review=(ObjectNode)negative.at("/recordReviews/record:0");review.put("decision","REJECT");review.withArray("remainingIssues").addObject().put("fieldPath","/businessName").put("problemCode","BUSINESS_RULE").put("problem","Neutral naming contradicts provided source");
  var rejected=OntologyRefinementMaterial.parseScopedLive(prepared,JSON.encodeCanonical(negative));var result=results(prepared,rejected);assertThat(result.at("/record:0/wholeAccepted").asBoolean()).isFalse();assertThat(result.at("/record:0/diagnostics/0/fieldPath").asText()).isEqualTo("/businessName");assertThat(OntologyRefinementMaterial.scopedLiveV2ReviewIssues(prepared,rejected)).as("A valid diagnosis is not an invalid payload merely because the current before is wrong").isEmpty();
  review.put("valueSha256","f".repeat(64));assertThatThrownBy(()->OntologyRefinementMaterial.parseScopedLive(prepared,JSON.encodeCanonical(negative))).isInstanceOf(IllegalArgumentException.class);
  review.put("valueSha256",positive.at("/recordReviews/record:0/valueSha256").asText());((ObjectNode)review.at("/remainingIssues/0")).put("fieldPath","/definition/businessName");assertThatThrownBy(()->OntologyRefinementMaterial.parseScopedLive(prepared,JSON.encodeCanonical(negative))).isInstanceOf(IllegalArgumentException.class);
 }
 @Test void unresolvedTypedParentCannotBeAcceptedEvenWhenNoFormulaOrEndpointIsPresent()throws Exception {
  var f=fixture(1);var value=(ObjectNode)f.at("/input/records/0/value/definition");var absent=N.objectNode().put("taskRef","local:neutral").put("category","entities").put("path","/ontology/entities/99");((ObjectNode)value.path("parentEntity")).put("state","KNOWN").set("ref",absent);
  var issue=N.objectNode().put("issueRef","issue:parent").put("code","ONTOLOGY_RECORD_REFERENCE_INVALID").put("fieldPath","/ontology/entities/0/parentEntity/ref").put("expected","an exact record in the authenticated first-reading namespace");issue.set("actual",absent);
  ((ArrayNode)f.at("/input/records/0/value/knownIssues")).add(issue);var proof=((ObjectNode)f.path("sourceMap")).putObject("currentReferenceDiagnostics").putObject("record:0").put("valueSha256",OntologyActualUseReadbackTest.hash(value)).put("namespaceReadable",true);proof.putArray("issues").add(issue);
  var prepared=check(f);var answer=response(prepared);((ObjectNode)answer.at("/recordReviews/record:0/knownIssueDispositions")).put("issue:parent","RESOLVED");
  assertThatThrownBy(()->OntologyRefinementMaterial.parseScopedLive(prepared,JSON.encodeCanonical(answer))).isInstanceOf(IllegalArgumentException.class);
  ((ObjectNode)answer.at("/recordReviews/record:0/knownIssueDispositions")).put("issue:parent","OPEN");var parsed=OntologyRefinementMaterial.parseScopedLive(prepared,JSON.encodeCanonical(answer));var result=results(prepared,parsed);assertThat(result.at("/record:0/wholeAccepted").asBoolean()).isFalse();assertThat(result.at("/record:0/diagnostics").toString()).contains("/parentEntity/ref");
 }
 @Test void badWholeCitationWithholdsOnlyThatTargetAndDoesNotAuthorizeModelDiagnostics()throws Exception {
  var prepared=check(fixture(2));var answer=response(prepared);var bad=(ObjectNode)answer.at("/recordReviews/record:0");
  ((ObjectNode)bad.at("/evidence/0")).put("endLine",999999);
  bad.withArray("remainingIssues").addObject().put("fieldPath","/businessName").put("problemCode","BUSINESS_RULE").put("problem","A diagnosis without valid evidence must not grant edit authority");
  var parsed=OntologyRefinementMaterial.parseScopedLive(prepared,JSON.encodeCanonical(answer));var result=results(prepared,parsed);
  assertThat(result.at("/record:0/wholeAccepted").asBoolean()).isFalse();
  assertThat(result.at("/record:0/structuralIssues").toString()).contains("EVIDENCE_OUTSIDE_UNIT");
  assertThat(result.at("/record:0/diagnostics")).isEmpty();assertThat(result.at("/record:0/unresolved")).hasSize(1);
  assertThat(result.at("/record:1/wholeAccepted").asBoolean()).isTrue();
  assertThat(OntologyRefinementMaterial.scopedLiveV2ReviewIssues(prepared,parsed)).isEmpty();
 }
 @Test void invalidSemanticEvidenceWithholdsOnlyItsRecordWithoutThrowing()throws Exception {
  var f=fixture(2);var value=(ObjectNode)f.at("/input/records/0/value/definition");value.set("fromEntityRef",f.at("/input/records/0/value/nativeRef").deepCopy());
  var prepared=check(f);var answer=response(prepared);var semantic=((ObjectNode)answer.at("/recordReviews/record:0/semanticChecks")).putObject("/fromEntityRef").put("decision","ACCEPT").put("reason","Unsupported range");
  semantic.putArray("evidence").addObject().put("unitRef","unit:ui").put("startLine",1).put("endLine",999999);
  var result=results(prepared,OntologyRefinementMaterial.parseScopedLive(prepared,JSON.encodeCanonical(answer)));
  assertThat(result.at("/record:0/wholeAccepted").asBoolean()).isFalse();assertThat(result.at("/record:1/wholeAccepted").asBoolean()).isTrue();
  assertThat(result.at("/record:0/structuralIssues").toString()).contains("/fromEntityRef").contains("EVIDENCE_OUTSIDE_UNIT");
 }
 @Test void semanticEvidenceMustUseTheSameTargetAndOperationGrantAsTheWholeVerdict()throws Exception {
  var f=fixture(1);var value=(ObjectNode)f.at("/input/records/0/value/definition");value.set("fromEntityRef",f.at("/input/records/0/value/nativeRef").deepCopy());
  var map=(ObjectNode)f.path("sourceMap");var extra=map.putArray("supplementUnits").addObject();extra.putArray("codeUnits").addObject().put("unitRef","unit:one");map.putArray("supplementAuthorization");var prepared=check(f);var answer=response(prepared);var semantic=(ObjectNode)answer.at("/recordReviews/record:0/semanticChecks");var entry=semantic.putObject("/fromEntityRef").put("decision","ACCEPT").put("reason","Neutral endpoint shown in this source");entry.putArray("evidence").addObject().put("unitRef","unit:one").put("startLine",1).put("endLine",1);
  var parsed=OntologyRefinementMaterial.parseScopedLive(prepared,JSON.encodeCanonical(answer));assertThat(results(prepared,parsed).at("/record:0/wholeAccepted").asBoolean()).isFalse();
 }

}
