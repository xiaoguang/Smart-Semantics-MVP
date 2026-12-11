package org.sourceanalysis.app.analysis.knowledge;
import static org.assertj.core.api.Assertions.*;
import com.fasterxml.jackson.databind.*;import com.fasterxml.jackson.databind.node.*;import java.lang.reflect.*;import java.util.*;import org.junit.jupiter.api.Test;
/** Generic quotation facts, not customer business judgments. */
class OntologyNativeCitationGroundingTest {
 static final JsonNodeFactory N=JsonNodeFactory.instance;
 static ObjectNode fixture(String body,String quote,int first,int last){
  var f=OntologyActualUseApplicabilityTest.entity();var in=(ObjectNode)f.path("input");var map=(ObjectNode)f.path("sourceMap");var before=(ObjectNode)in.at("/records/0/value");var policy=(ObjectNode)map.path("nativeRepairPolicy");
  before.putArray("evidence").addObject().put("sourceRef","source:one").put("quote",quote).put("contextBefore","wrong context").put("contextAfter","");
  ((ObjectNode)in.at("/sourceUnits/0")).put("text",body);((ObjectNode)in.at("/codeUnits/0")).put("startLine",1).put("endLine",body.split("\n",-1).length);
  ((ObjectNode)policy.at("/citationUnits/0")).put("startLine",1).put("endLine",body.split("\n",-1).length).put("bodySha256",OntologyPublicationSupport.sha256Hex(body.getBytes(java.nio.charset.StandardCharsets.UTF_8)));
  policy.put("currentPreimageSha256",OntologyActualUseReadbackTest.hash(before)).put("originalPreimageSha256",OntologyActualUseReadbackTest.hash(before));policy.put("stableIdentity",OntologyRecordCorrectionLoop.scopedOriginalIdentity(policy.path("sourceBasisKey").asText(),policy.path("originalTaskKey").asText(),policy.path("category").asText(),policy.path("recordPath").asText(),before));policy.putArray("allowedFieldPaths").add("/evidence/0");policy.putArray("lockedFieldPaths");((ObjectNode)in.at("/allowedChanges/0")).putArray("fields").add("/evidence/0");
  var changes=(ObjectNode)in.at("/actualProposal/questionAnswers/issue:one/items/0/statement/changes");changes.removeAll();changes.putObject("/evidence/0").put("unitRef","unit:one").put("startLine",first).put("endLine",last);in.set("atoms",OntologyRefinementMaterial.scopedLiveAtoms((ObjectNode)in.path("actualProposal")));
  var issue=in.putArray("knownIssues").addObject().put("issueRef","quote:one").put("fieldPath","/ontology/entities/0/evidence/0").put("code","ONTOLOGY_QUOTE_MISMATCH").put("expected","one continuous citation in this task's authenticated retained source");
  var proof=map.putObject("currentCitationDiagnostics").putObject("record:neutral").put("valueSha256",OntologyActualUseReadbackTest.hash(before));proof.putArray("issues").add(issue.deepCopy());map.put("nativeCurrentValidation","citation-grounded-actual-use");return f;
 }
 @Test void matchingLocationsPreserveDuplicatesAndBroadContinuousRangesButRejectWrongCoordinate(){
  var f=fixture("head\r\nTARGET\r\n]\r\nTARGET\r\ntail","TARGET",2,2);var p=OntologyActualUseReadbackTest.prepare(f);
  assertThat(p.schema().at("/properties/recordReview/properties/knownIssueDispositions/properties/quote:one/const").asText()).isEqualTo("RESOLVED");
  var in=(ObjectNode)f.path("input");var map=(ObjectNode)f.path("sourceMap");var old=(ObjectNode)in.path("actualProposal");String pointer="/questionAnswers/issue:one/items/0/statement/changes";
  for(int[] range:List.of(new int[]{2,2},new int[]{4,4},new int[]{1,5})){((ObjectNode)old.at(pointer)).putObject("/evidence/0").put("unitRef","unit:one").put("startLine",range[0]).put("endLine",range[1]);in.set("atoms",OntologyRefinementMaterial.scopedLiveAtoms(old));assertThatCode(()->OntologyActualUseReadbackTest.prepare(f)).doesNotThrowAnyException();}
  ((ObjectNode)old.at(pointer)).putObject("/evidence/0").put("unitRef","unit:one").put("startLine",3).put("endLine",3);in.set("atoms",OntologyRefinementMaterial.scopedLiveAtoms(old));assertThatThrownBy(()->OntologyActualUseReadbackTest.prepare(f)).isInstanceOf(IllegalArgumentException.class);
  map.put("nativeCurrentValidation","schema-scoped-actual-use");assertThatCode(()->OntologyActualUseReadbackTest.prepare(f)).doesNotThrowAnyException();
 }
 @Test void aMechanicallyValidQuotationDoesNotAdoptAnUnsupportedBusinessClaim(){
  var f=fixture("head\nTARGET\n]","TARGET",2,2);var p=OntologyActualUseReadbackTest.prepare(f);var accepted=OntologyActualUseReadbackTest.accept(p);String atom=f.at("/input/atoms/0/atomRef").asText();
  var schema=p.schema();assertThat(schema.at("/properties/atomicReviews/properties").path(atom).at("/properties/decision/const").asText()).isEqualTo("ACCEPT");
  ((ObjectNode)accepted.at("/recordReview/knownIssueDispositions")).put("quote:one","RESOLVED");accepted.putObject("semanticChecks");accepted.putObject("retainedLimits");
  ((ObjectNode)accepted.at("/atomicReviews").path(atom)).set("evidence",schema.at("/properties/atomicReviews/properties").path(atom).at("/properties/evidence/const").deepCopy());
  ((ObjectNode)accepted.path("recordReview")).put("decision","REJECT");accepted.with("recordReview").putArray("remainingIssues").addObject().put("fieldPath","/meaning").put("problemCode","BUSINESS_RULE").put("problem","The quote exists but does not support the asserted meaning");
  var parsed=OntologyRefinementMaterial.parseScopedLive(p,OntologyActualUseReadbackTest.C.encodeCanonical(accepted));
  assertThat(OntologyRefinementMaterial.scopedLiveV2ReviewIssues(p,parsed).toString()).contains("WHOLE_RECORD_NOT_ACCEPTED");
  ((ObjectNode)accepted.at("/recordReview/remainingIssues/0")).put("fieldPath","/evidence/0/quote");assertThatThrownBy(()->OntologyRefinementMaterial.parseScopedLive(p,OntologyActualUseReadbackTest.C.encodeCanonical(accepted))).isInstanceOf(IllegalArgumentException.class);
  ((ObjectNode)accepted.at("/recordReview/remainingIssues/0")).put("fieldPath","/meaning");
  ((ObjectNode)accepted.at("/atomicReviews").path(atom)).put("decision","REJECT");assertThatThrownBy(()->OntologyRefinementMaterial.parseScopedLive(p,OntologyActualUseReadbackTest.C.encodeCanonical(accepted))).isInstanceOf(IllegalArgumentException.class);
 }
 @Test void zeroExactMatchesRemainAnExplicitGenericRepairAndSourceDriftNeverPasses(){
  var f=fixture("head\n  TARGET\n]","TARGET with another indent",2,2);assertThatCode(()->OntologyActualUseReadbackTest.prepare(f)).doesNotThrowAnyException();
  ((ObjectNode)f.at("/input/sourceUnits/0")).put("text","changed source");assertThatThrownBy(()->OntologyActualUseReadbackTest.prepare(f)).isInstanceOf(IllegalArgumentException.class);
 }
 @Test void exactProgramWitnessDoesNotDependOnHistoricalEnglishDiagnosticWording(){
  var f=fixture("head\nTARGET\n]","TARGET",2,2);
  ((ObjectNode)f.at("/input/knownIssues/0")).put("expected","one continuous quote in the declared frozen source body");
  ((ObjectNode)f.at("/sourceMap/currentCitationDiagnostics/record:neutral/issues/0")).put("expected","one continuous quote in the declared frozen source body");
  assertThat(OntologyActualUseReadbackTest.prepare(f).schema().at("/properties/recordReview/properties/knownIssueDispositions/properties/quote:one/const").asText()).isEqualTo("RESOLVED");
 }
}
