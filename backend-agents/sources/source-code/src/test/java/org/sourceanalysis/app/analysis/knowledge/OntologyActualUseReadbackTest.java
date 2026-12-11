package org.sourceanalysis.app.analysis.knowledge;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.junit.jupiter.api.Test;
import org.sourceanalysis.app.artifact.CanonicalJsonCodec;

/** Neutral module cases. No customer after-images, Provider, shared budget or publication. */
class OntologyActualUseReadbackTest {
  static final JsonNodeFactory N=JsonNodeFactory.instance;
  static final CanonicalJsonCodec C=new CanonicalJsonCodec();

  @Test void actualUsePresentsComposedOperandsRatherThanAuthorNarrative() {
    ObjectNode f=fixture("MEASURE","measure:amount");
    var prepared=prepare(f);JsonNode sent=sent(prepared);
    JsonNode tree=sent.at("/currentRecord/actualUseReadback/formula");
    assertThat(tree.path("operator").asText()).isEqualTo("MULTIPLY");
    assertThat(tree.at("/operands/1/recordRef").asText()).isEqualTo("measure:amount");
    assertThat(tree.at("/operands/1/usedExpression/operator").asText()).isEqualTo("MULTIPLY");
    assertThat(tree.at("/operands/1/usedExpression/operands/0/recordRef").asText()).isEqualTo("measure:quantity");
    assertThat(tree.at("/operands/1/usedExpression/operands/1/actualValue/expression").asText()).isEqualTo("unit_cost");
    assertThat(sent.path("currentRecord").has("referenceComparisons")).isFalse();
    assertThat(OntologyRefinementMaterial.prepareScopedLive("CHECK",(ObjectNode)sent,(ObjectNode)f.path("sourceMap")).request()).isEqualTo(prepared.request());
    ObjectNode textOnly=fixture("MEASURE","measure:amount");
    ((ObjectNode)textOnly.at("/input/records/0/value/formula")).put("explanation","A misleading explanation").putObject("sourceExpression").put("state","KNOWN").put("value","Different narrative").putNull("reason");
    ((ObjectNode)textOnly.at("/sourceMap/nativeRepairPolicy")).put("currentPreimageSha256",hash(textOnly.at("/input/records/0/value")));
    assertThat(sent(prepare(textOnly)).at("/currentRecord/actualUseReadback")).isEqualTo(sent.at("/currentRecord/actualUseReadback"));
  }

  @Test void changedInputKeepsBothOrderedOccurrencesAndOpaqueBoundary() {
    ObjectNode f=fixture("MEASURE","measure:quantity");JsonNode current=sent(prepare(f)).path("currentRecord");
    JsonNode tree=current.at("/actualUseReadback/formula");
    assertThat(tree.path("operands")).hasSize(2);
    assertThat(tree.at("/operands/0/recordRef").asText()).isEqualTo("measure:quantity");
    assertThat(tree.at("/operands/1/recordRef").asText()).isEqualTo("measure:quantity");
    assertThat(tree.at("/operands/0/occurrencePath")).isNotEqualTo(tree.at("/operands/1/occurrencePath"));
    assertThat(tree.at("/operands/0/usedExpression/state").asText()).isEqualTo("OPAQUE");
    assertThat(tree.at("/operands/0/usedExpression/usedExpression").isMissingNode()).isTrue();
    assertThat(current.path("valueSha256").asText()).isEqualTo(hash(current.path("value")));
    var prepared=prepare(f);
    assertThat(OntologyRefinementMaterial.scopedLiveV2ReviewIssues(prepared,accept(prepared))).as("Closed wrong-role input must reach real semantic review; this is only a simulated ACCEPT").isEmpty();
  }

  @Test void reconstructedReadbackRejectsForgeryAndPreservesLegacyRequest() {
    ObjectNode f=fixture("SOURCE_EXPRESSION","unit_cost");var prepared=prepare(f);ObjectNode shown=(ObjectNode)sent(prepared);
    assertThat(shown.at("/currentRecord/value/formula/operands/1/expression").asText()).isEqualTo("unit_cost");
    assertThat(OntologyRefinementMaterial.scopedLiveV2ReviewIssues(prepared,accept(prepared))).isEmpty();
    assertThat(shown.at("/currentRecord/actualUseReadback/formula").isObject()).isTrue();
    ObjectNode forged=shown.deepCopy();((ObjectNode)forged.at("/currentRecord/actualUseReadback/formula")).put("operator","ADD");
    assertThatThrownBy(()->OntologyRefinementMaterial.prepareScopedLive("CHECK",forged,(ObjectNode)f.path("sourceMap"))).isInstanceOf(IllegalArgumentException.class);
    ObjectNode legacy=((ObjectNode)f.path("sourceMap")).deepCopy().put("nativeCurrentValidation","reference-closed-claim-checks");
    var prior=OntologyRefinementMaterial.prepareScopedLive("CHECK",(ObjectNode)f.path("input"),legacy);
    assertThat(sent(prior).at("/currentRecord/referenceComparisons").isObject()).isTrue();
    assertThat(sent(prior).path("currentRecord").has("actualUseReadback")).isFalse();
    assertThat(OntologyRefinementMaterial.prepareScopedLive("CHECK",(ObjectNode)sent(prior),legacy).request()).isEqualTo(prior.request());
  }

  @Test void neutralPositiveUsesTheCompleteFirstLayerMetricRecordContract() throws Exception {
    ObjectNode f=fixture("SOURCE_EXPRESSION","unit_cost"),input=N.objectNode();input.putObject("task").put("taskRef","local:neutral").put("kind","LOCAL");
    for(String key:java.util.List.of("sourceUnits","uses","bodyStore","necessaryLinks","technicalGaps","selectionInventory"))input.putArray(key);
    ((ArrayNode)input.path("sourceUnits")).addObject().put("unitRef","source:one");
    var method=org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUseWireContract.class.getDeclaredMethod("schemaFor",org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUseKind.class,String.class,ObjectNode.class);method.setAccessible(true);
    JsonNode full=(JsonNode)method.invoke(null,org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUseKind.LOCAL,"local:neutral",input);
    ObjectNode metric=N.objectNode().put("$schema","https://json-schema.org/draft/2020-12/schema").put("$ref","#/$defs/metric");metric.set("$defs",full.path("$defs"));
    var schema=com.networknt.schema.SchemaRegistry.withDefaultDialect(com.networknt.schema.SpecificationVersion.DRAFT_2020_12).getSchema(metric);
    assertThat(schema.validate(sent(prepare(f)).at("/currentRecord/value"))).isEmpty();
  }

  @Test void traversedDependencyFailureUsesOriginalTargetSlotAndIgnoresUnusedSibling() {
    ObjectNode f=fixture("SOURCE_EXPRESSION","unit_cost");
    var definitions=(ArrayNode)f.at("/input/records");
    ObjectNode amount=(ObjectNode)definitions.get(5).path("value");
    ((ObjectNode)f.at("/sourceMap/currentReferenceDiagnostics/measure:amount")).putArray("issues").addObject().put("code","ONTOLOGY_RECORD_REFERENCE_INVALID");
    var legal=prepare(f);assertThat(OntologyRefinementMaterial.scopedLiveV2ReviewIssues(legal,accept(legal))).isEmpty();
    f=fixture("MEASURE","measure:amount");definitions=(ArrayNode)f.at("/input/records");amount=(ObjectNode)definitions.get(5).path("value");
    amount.putObject("expression").put("operator","IDENTITY").putArray("operands").addObject().put("kind","MEASURE").set("ref",ref(2));
    ObjectNode leaf=definitions.addObject().put("recordRef","measure:leaf").put("category","measures");leaf.set("nativeRef",ref(2));leaf.putObject("value").putObject("expression").put("operator","IDENTITY").putArray("operands").addObject().put("kind","MEASURE").set("ref",ref(99));
    var proofs=(ObjectNode)f.at("/sourceMap/currentReferenceDiagnostics");proof(proofs,"measure:amount",amount);
    proof(proofs,"measure:leaf",leaf.path("value")).putArray("issues").addObject().put("code","ONTOLOGY_RECORD_REFERENCE_INVALID");
    var checked=prepare(f);var issues=OntologyRefinementMaterial.scopedLiveV2ReviewIssues(checked,accept(checked));
    assertThat(issues.toString()).contains("CURRENT_OPERAND_REFERENCE_INVALID");
    assertThat(issues.toString()).contains("/formula/operands/1/ref");
  }

  @Test void cyclesAndDepthStopAreExplicitRatherThanExpandedAsSourceMath() {
    ObjectNode f=fixture("MEASURE","measure:quantity");
    ObjectNode quantity=(ObjectNode)f.at("/input/records/4/value");quantity.putObject("expression").put("operator","IDENTITY").putArray("operands").addObject().put("kind","MEASURE").set("ref",ref(0));
    proof((ObjectNode)f.at("/sourceMap/currentReferenceDiagnostics"),"measure:quantity",quantity);
    assertThat(sent(prepare(f)).at("/currentRecord/actualUseReadback").toString()).contains("BACK_REFERENCE");
    quantity.putObject("expression").put("operator","IDENTITY").putArray("operands").addObject().put("kind","MEASURE").set("ref",ref(3));
    proof((ObjectNode)f.at("/sourceMap/currentReferenceDiagnostics"),"measure:quantity",quantity);
    for(int i=3;i<14;i++) {
      var row=((ArrayNode)f.at("/input/records")).addObject().put("recordRef","measure:chain"+i).put("category","measures");row.set("nativeRef",ref(i));
      var exp=row.putObject("value").putObject("expression").put("operator","IDENTITY");var operand=exp.putArray("operands").addObject();
      if(i<13)operand.put("kind","MEASURE").set("ref",ref(i+1));else operand.put("kind","LITERAL").put("expression","quantity");
      proof((ObjectNode)f.at("/sourceMap/currentReferenceDiagnostics"),row.path("recordRef").asText(),row.path("value"));
    }
    var checked=prepare(f);assertThat(sent(checked).at("/currentRecord/actualUseReadback").toString()).contains("UNEXPANDED_LIMIT");
    assertThat(OntologyRefinementMaterial.scopedLiveV2ReviewIssues(checked,accept(checked)).toString()).contains("CURRENT_ACTUAL_USE_NOT_EXPANDED");
  }

  @Test void nonComputationalReferencesKeepTheirOriginalAcceptanceCheck() {
    ObjectNode f=fixture("SOURCE_EXPRESSION","unit_cost");
    ((ObjectNode)f.at("/input/records/0/value")).putArray("dimensionRefs").add(ref(99).put("category","dimensions"));
    ((ObjectNode)f.at("/sourceMap/nativeRepairPolicy")).put("currentPreimageSha256",hash(f.at("/input/records/0/value")));
    var checked=prepare(f);
    assertThat(OntologyRefinementMaterial.scopedLiveV2ReviewIssues(checked,accept(checked)).toString()).contains("CURRENT_REFERENCE_CONTEXT_NOT_RESOLVED").contains("/dimensionRefs/0");
  }

  @Test void opaqueAndNonMeasureOperandsCannotHideInvalidDirectReferences() {
    for(String scenario:java.util.List.of("OTHER","UNKNOWN","QUERY","CALL","TRANSFORM")) {
      ObjectNode f=fixture("SOURCE_EXPRESSION","unit_cost");ObjectNode formula=(ObjectNode)f.at("/input/records/0/value/formula");
      ObjectNode operand=(ObjectNode)formula.at("/operands/0");
      if(java.util.Set.of("OTHER","UNKNOWN").contains(scenario)){formula.put("operator",scenario);operand.set("ref",ref(99));}
      else {operand.put("kind",scenario);operand.set("ref",ref(99).put("category",scenario.equals("QUERY")?"queryResults":scenario.equals("CALL")?"calls":"transforms"));}
      ((ObjectNode)f.at("/sourceMap/nativeRepairPolicy")).put("currentPreimageSha256",hash(f.at("/input/records/0/value")));
      var checked=prepare(f);
      assertThat(OntologyRefinementMaterial.scopedLiveV2ReviewIssues(checked,accept(checked)).toString()).as(scenario).contains("CURRENT_REFERENCE_CONTEXT_NOT_RESOLVED");
    }
  }

  @org.junit.jupiter.api.Test void witnessedReferenceClosureIsProgramFactWhileBusinessRoleRemainsReviewed() throws Exception {
    var f=grounded("SOURCE_EXPRESSION","unit_cost");var p=prepare(f);
    assertThat(p.schema().at("/properties/recordReview/properties/knownIssueDispositions/properties/issue:missing/const").asText()).isEqualTo("RESOLVED");
    var r=accept(p);((ObjectNode)r.at("/recordReview/knownIssueDispositions")).put("issue:missing","RESOLVED");
    assertThat(OntologyRefinementMaterial.scopedLiveV2ReviewIssues(p,OntologyRefinementMaterial.parseScopedLive(p,C.encodeCanonical(r)))).isEmpty();
    var wrong=grounded("MEASURE","measure:quantity");var wp=prepare(wrong);var rejected=accept(wp);((ObjectNode)rejected.at("/recordReview/knownIssueDispositions")).put("issue:missing","RESOLVED");((ObjectNode)rejected.at("/semanticChecks/~1formula")).put("decision","REJECT");((ObjectNode)rejected.path("recordReview")).put("decision","REJECT");
    var issues=OntologyRefinementMaterial.scopedLiveV2ReviewIssues(wp,OntologyRefinementMaterial.parseScopedLive(wp,C.encodeCanonical(rejected)));
    assertThat(issues.toString()).contains("SEMANTIC_CLAIM_NOT_ACCEPTED").doesNotContain("KNOWN_RECORD_ISSUE_OPEN");
  }
  @org.junit.jupiter.api.Test void groundedRecheckDoesNotClearAnUnchangedMissingAddressOrMissingProof() throws Exception {
    var f=grounded("MEASURE","measure:quantity");var in=(ObjectNode)f.path("input");var map=(ObjectNode)f.path("sourceMap");var method=OntologyRefinementMaterial.class.getDeclaredMethod("mechanicalReferenceIssueDispositions",ObjectNode.class,ObjectNode.class,ObjectNode.class);method.setAccessible(true);
    var current=N.objectNode();current.set("value",in.at("/records/0/value").deepCopy());
    var states=(ObjectNode)method.invoke(null,in,map,current);assertThat(states.path("issue:missing").asText()).isEqualTo("OPEN");
    ((ObjectNode)map.at("/currentReferenceDiagnostics/record:neutral")).put("valueSha256","0".repeat(64));
    states=(ObjectNode)method.invoke(null,in,map,current);assertThat(states.path("issue:missing").asText()).isEqualTo("NEEDS_SOURCE");
    var drift=grounded("MEASURE","measure:quantity");((ObjectNode)drift.at("/sourceMap/currentReferenceDiagnostics/measure:quantity")).put("valueSha256","0".repeat(64));
    assertThat(prepare(drift).schema().at("/properties/recordReview/properties/knownIssueDispositions/properties/issue:missing/const").asText()).isEqualTo("NEEDS_SOURCE");
    var mismatch=grounded("MEASURE","measure:quantity");((ObjectNode)mismatch.at("/sourceMap/currentReferenceDiagnostics/record:neutral/issues/0")).put("expected","different exact predicate");
    assertThat(prepare(mismatch).schema().at("/properties/recordReview/properties/knownIssueDispositions/properties/issue:missing/const").asText()).isEqualTo("NEEDS_SOURCE");
    var missing=grounded("MEASURE","measure:quantity");((ObjectNode)missing.at("/sourceMap/currentReferenceDiagnostics")).remove("record:neutral");
    assertThat(prepare(missing).schema().at("/properties/recordReview/properties/knownIssueDispositions/properties/issue:missing/const").asText()).isEqualTo("NEEDS_SOURCE");
  }
  @org.junit.jupiter.api.Test void groundedContractRejectsContradictoryDispositionAndKeepsOtherProblemsModelOwned() throws Exception {
    var f=grounded("SOURCE_EXPRESSION","unit_cost");var other=((ArrayNode)f.at("/input/knownIssues")).addObject().put("issueRef","issue:semantic").put("code","ROLE_REQUIRES_REVIEW").put("fieldPath","/formula");
    var p=prepare(f);assertThat(p.schema().at("/properties/recordReview/properties/knownIssueDispositions/properties/issue:semantic/const").isMissingNode()).isTrue();
    var r=accept(p);var states=(ObjectNode)r.at("/recordReview/knownIssueDispositions");states.put("issue:missing","OPEN").put("issue:semantic","RESOLVED");
    assertThatThrownBy(()->OntologyRefinementMaterial.parseScopedLive(p,C.encodeCanonical(r))).isInstanceOf(IllegalArgumentException.class);
    assertThat(OntologyRefinementMaterial.scopedLiveV2ReviewIssues(p,r).toString()).contains("MECHANICAL_ISSUE_RECHECK_CONTRADICTION");
    var legacy=(ObjectNode)f.path("sourceMap");legacy.put("nativeCurrentValidation","source-compared-actual-use");var old=prepare(f);assertThat(old.schema().at("/properties/recordReview/properties/knownIssueDispositions/properties/issue:missing/const").isMissingNode()).isTrue();
  }
  @org.junit.jupiter.api.Test void outerAddressClosureCannotClearAnInvalidSelectedDependency() throws Exception {
    var f=grounded("MEASURE","measure:amount");((ArrayNode)f.at("/sourceMap/currentReferenceDiagnostics/measure:amount/issues")).addObject().put("code","ONTOLOGY_RECORD_REFERENCE_INVALID");var p=prepare(f);
    assertThat(p.schema().at("/properties/recordReview/properties/knownIssueDispositions/properties/issue:missing/const").asText()).isEqualTo("RESOLVED");var r=accept(p);((ObjectNode)r.at("/recordReview/knownIssueDispositions")).put("issue:missing","RESOLVED");
    assertThat(OntologyRefinementMaterial.scopedLiveV2ReviewIssues(p,r).toString()).contains("CURRENT_OPERAND_REFERENCE_INVALID");
  }
  static ObjectNode grounded(String kind,String selected) {
    ObjectNode f=fixture(kind,selected);((ObjectNode)f.path("sourceMap")).put("nativeCurrentValidation","mechanically-grounded-actual-use");
    ObjectNode issue=N.objectNode().put("issueRef","issue:missing").put("code","ONTOLOGY_RECORD_REFERENCE_INVALID").put("layer","CONTRACT").put("severity","ERROR").put("fieldPath","/ontology/metrics/0/formula/operands/1/ref").put("expected","an exact record in the authenticated first-reading namespace");issue.set("actual",ref(99));((ArrayNode)f.at("/input/knownIssues")).add(issue);
    var receipt=proof((ObjectNode)f.at("/sourceMap/currentReferenceDiagnostics"),"record:neutral",f.at("/input/records/0/value"));((ArrayNode)receipt.path("issues")).add(issue.deepCopy());return f;
  }

  static ObjectNode fixture(String kind,String selected) {
    String body="SELECT quantity * unit_cost AS row_value FROM input_line";
    ObjectNode before=N.objectNode().put("businessQuestion","Per-entry amount").put("nature","SOURCE_IMPLEMENTATION").put("definitionState","EXISTING_IMPLEMENTATION").put("scope","One row of the supplied query");
    before.putObject("unit").put("state","UNKNOWN").putNull("value").put("reason","Currency not supplied");before.putArray("limitations").add("No cross-entry aggregation, conversion or rounding is claimed");
    before.putArray("conditions");before.putArray("dimensionRefs");before.putArray("gaps");
    before.putArray("evidence").addObject().put("sourceRef","source:one").put("quote",body).put("contextBefore","").put("contextAfter","");
    before.putObject("timeScope").put("state","NOT_APPLICABLE").putNull("value").put("reason","No time filter is declared");before.putObject("grain").put("state","KNOWN").put("value","One input_line row").putNull("reason");
    ObjectNode boundaries=before.putObject("boundaries");
    for(String name:java.util.List.of("zeroDenominator","negativeDifference","excessOverBaseline","rounding","nullValue","incomparableUnits")) {
      boolean unused=java.util.Set.of("zeroDenominator","negativeDifference","excessOverBaseline").contains(name);
      boundaries.putObject(name).put("state",unused?"NOT_APPLICABLE":"UNKNOWN").putNull("handling").put("reason",unused?"This operation is not asserted":"No separate convention is supplied").putArray("evidence");
    }
    var formula=before.putObject("formula").put("operator","MULTIPLY").put("explanation","Quantity times unit cost");formula.putObject("sourceExpression").put("state","KNOWN").put("value","quantity * unit_cost").putNull("reason");
    formula.putArray("operands").addObject().put("kind","MEASURE").set("ref",ref(0));((ArrayNode)formula.path("operands")).addObject().put("kind","MEASURE").set("ref",ref(99));
    ObjectNode input=OntologyNativeIssueRepairTest.repairInput(before);((ObjectNode)input.at("/records/0")).put("category","metrics");((ObjectNode)input.at("/records/0/nativeRef")).put("category","metrics").put("path","/ontology/metrics/0");
    ((ObjectNode)input.at("/allowedChanges/0")).putArray("fields").add("/formula/operands/1");input.putArray("knownIssues");
    input.putArray("sourceUnits").addObject().put("sourceRef","source:one").put("text",body);input.putArray("codeUnits").addObject().put("unitRef","unit:one").put("sourceRef","source:one").put("startLine",1).put("endLine",1);
    var quantity=((ArrayNode)input.path("records")).addObject().put("recordRef","measure:quantity").put("category","measures");quantity.set("nativeRef",ref(0));var q=quantity.putObject("value").put("quantityKind","PHYSICAL_QUANTITY").put("businessMeaning","The quantity input field of this query");var qe=q.putObject("expression").put("operator","OTHER");qe.putObject("sourceExpression").put("state","KNOWN").put("value","quantity").putNull("reason");qe.putArray("operands").addObject().put("kind","MEASURE").set("ref",ref(0));
    var amount=((ArrayNode)input.path("records")).addObject().put("recordRef","measure:amount").put("category","measures");amount.set("nativeRef",ref(1));var a=amount.putObject("value").put("quantityKind","MONETARY_AMOUNT");var ae=a.putObject("expression").put("operator","MULTIPLY");ae.putArray("operands").addObject().put("kind","MEASURE").set("ref",ref(0));((ArrayNode)ae.path("operands")).addObject().put("kind","LITERAL").put("expression","unit_cost");
    String sha=hash(before);ObjectNode wire=N.objectNode().put("schemaVersion","ontology-native-record-repair-with-source-expressions").put("sourceBasisKey","source:neutral").put("originalTaskKey","local:neutral").put("category","metrics").put("recordPath","/ontology/metrics/0").put("recordRef","record:neutral").put("originalPreimageSha256",sha).put("currentPreimageSha256",sha).put("originalRawSha256","a".repeat(64)).put("originalResponseSha256","b".repeat(64));
    wire.put("stableIdentity",OntologyRecordCorrectionPolicy.identity("source:neutral","local:neutral","metrics",null,"/ontology/metrics/0",sha));wire.putArray("allowedFieldPaths").add("/formula/operands/1");wire.putArray("lockedFieldPaths");wire.putArray("endpointCandidates");wire.putArray("sourceOperandPaths").add("/formula/operands/1");
    var candidates=wire.putArray("operandCandidates");candidates.addObject().put("fieldPath","/formula/operands/1").put("recordRef","measure:quantity").set("nativeRef",ref(0));candidates.addObject().put("fieldPath","/formula/operands/1").put("recordRef","measure:amount").set("nativeRef",ref(1));
    wire.putArray("citationUnits").addObject().put("unitRef","unit:one").put("sourceRef","source:one").put("startLine",1).put("endLine",1).put("bodySha256",OntologyPublicationSupport.sha256Hex(body.getBytes(java.nio.charset.StandardCharsets.UTF_8)));
    ObjectNode map=OntologyNativeIssueRepairTest.repairMap(wire,"CHECK","check:one").put("nativeReadingRepresentation",OntologyNativeReadingHandoff.CLOSED_SCHEMA_USE_CONTEXT_REPRESENTATION).put("nativeCurrentValidation","source-compared-actual-use");var proofs=map.putObject("currentReferenceDiagnostics");proof(proofs,"measure:quantity",q);proof(proofs,"measure:amount",a);
    var ctx=input.putObject("taskContexts").putObject("local:neutral");ctx.putObject("entityAliases");ctx.putObject("endpointScopes");ctx.putObject("relationBindings");ctx.putArray("businessUses");
    map.putObject("nativeSourceAliases").putObject("local:neutral").put("source:one","unit:one");
    input.put("taskRef","check:one");input.remove(java.util.List.of("priorProposal","errors","lockedRecordRefs"));var proposal=input.putObject("actualProposal").put("schemaVersion","ontology-issue-guided-native-response").put("taskRef","repair:one");var answer=proposal.putObject("questionAnswers").putObject("issue:one").put("outcome","PROPOSE");answer.putArray("missingSources");var st=answer.putArray("items").addObject().put("mode","NEW_STATEMENT").putObject("statement").put("kind","NATIVE_REPAIR").put("targetRef","record:neutral").put("scope","neutral module fixture");var choice=st.putObject("changes").putObject("/formula/operands/1").put("kind",kind);
    if("MEASURE".equals(kind))choice.put("recordRef",selected);else choice.put("expression",selected).put("unitRef","unit:one").put("startLine",1).put("endLine",1);
    st.putArray("evidence").addObject().put("unitRef","unit:one").put("startLine",1).put("endLine",1);input.set("atoms",OntologyRefinementMaterial.scopedLiveAtoms(proposal));
    ObjectNode f=N.objectNode();f.set("input",input);f.set("sourceMap",map);return f;
  }
  static ObjectNode ref(int i){return N.objectNode().put("taskRef","local:neutral").put("category","measures").put("path","/ontology/measures/"+i);}
  static ObjectNode proof(ObjectNode map,String id,JsonNode definition){var p=map.putObject(id).put("valueSha256",hash(definition)).put("namespaceReadable",true);p.putArray("issues");return p;}
  static OntologyRefinementInput.PreparedRead prepare(ObjectNode f){return OntologyRefinementMaterial.prepareScopedLive("CHECK",(ObjectNode)f.path("input"),(ObjectNode)f.path("sourceMap"));}
  static JsonNode sent(OntologyRefinementInput.PreparedRead p){return C.parseStrictJson(p.request().untrustedInputJson());}
  static String hash(JsonNode v){return OntologyPublicationSupport.sha256Hex(C.encodeCanonical(v).copyToByteArray());}
  static ObjectNode accept(OntologyRefinementInput.PreparedRead p){
    JsonNode in=p.input(),current=sent(p).path("currentRecord");ObjectNode r=N.objectNode().put("schemaVersion","ontology-issue-guided-native-response").put("taskRef",p.request().taskId());var verdicts=r.putObject("atomicReviews");
    for(JsonNode a:in.path("atoms"))verdicts.putObject(a.path("atomRef").asText()).put("decision","ACCEPT").put("reason","Simulated neutral acceptance").putArray("evidence").addObject().put("unitRef","unit:one").put("startLine",1).put("endLine",1);
    var unanswered=r.putObject("unansweredRequirements");for(JsonNode q:in.path("questions"))unanswered.putArray(q.path("questionRef").asText());
    var whole=r.putObject("recordReview").put("recordRef",current.path("recordRef").asText()).put("valueSha256",current.path("valueSha256").asText()).put("decision","ACCEPT").put("reason","Simulated bounded positive");whole.putObject("knownIssueDispositions");whole.putArray("remainingIssues");whole.putArray("evidence").addObject().put("unitRef","unit:one").put("startLine",1).put("endLine",1);
    r.putObject("semanticChecks").putObject("/formula").put("decision","ACCEPT").put("reason","Simulated formula comparison").putArray("evidence").addObject().put("unitRef","unit:one").put("startLine",1).put("endLine",1);r.putObject("retainedLimits").putObject("/unit").put("disposition","RETAIN_AS_LIMIT").put("reason","Unit remains unknown");return r;
  }
}
