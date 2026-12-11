package org.sourceanalysis.app.analysis.knowledge;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.util.concurrent.atomic.AtomicReference;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.sourceanalysis.app.adapter.provider.StructuredModelProvider;
import org.sourceanalysis.app.adapter.provider.StructuredModelRequest;
import org.sourceanalysis.app.adapter.provider.StructuredModelResponse;
import org.sourceanalysis.app.analysis.interpretation.ModelRuntimeIdentityV1;
import org.sourceanalysis.app.artifact.CanonicalJsonCodec;

/** New protocol at the actual request boundary; scripted answers are not business validation. */
class OntologyNativeReviewMaterialTest {
  private static final JsonNodeFactory N = JsonNodeFactory.instance;
  private static final CanonicalJsonCodec JSON = new CanonicalJsonCodec();

  @Test void schemaEnumInterningCannotOverwriteExistingNamesOrLeaveDanglingReferences() throws Exception {
    ObjectNode schema=N.objectNode().put("type","object");var definitions=schema.putObject("$defs");
    definitions.putObject("sharedStringChoice1").put("const","preserved old definition");definitions.putObject("verdict").put("type","string");
    var properties=schema.putObject("properties");for(String key:java.util.List.of("a","b"))properties.putObject(key).put("type","string").putArray("enum").add("left").add("right");
    properties.putObject("result").put("$ref","#/$defs/verdict");
    var intern=OntologyRefinementMaterial.class.getDeclaredMethod("shareRepeatedStringEnums",ObjectNode.class,boolean.class);intern.setAccessible(true);intern.invoke(null,schema,true);
    assertThat(schema.at("/$defs/sharedStringChoice1/const").asText()).isEqualTo("preserved old definition");
    assertThat(schema.at("/properties/a/$ref").asText()).isNotEqualTo("#/$defs/sharedStringChoice1");assertLocalRefsResolve(schema,schema);
    var guard=OntologyRefinementMaterial.class.getDeclaredMethod("requireLocalSchemaReferences",ObjectNode.class,JsonNode.class);guard.setAccessible(true);
    guard.invoke(null,schema,schema);properties.putObject("dangling").put("$ref","#/$defs/missing");
    assertThatThrownBy(()->guard.invoke(null,schema,schema)).hasCauseInstanceOf(IllegalArgumentException.class);
  }

  @Test void mappedNativeCheckKeepsExistingSchemaDefinitionsBeforeProvider() {
    ObjectNode input=input(1).put("schemaVersion","ontology-issue-guided-native-reading");
    ((ObjectNode)input.at("/taskContexts/local:one")).putArray("businessUses");
    var proposal=answer(input).put("schemaVersion","ontology-issue-guided-native-response");
    input.put("taskRef","native-check");input.set("actualProposal",proposal);input.set("atoms",OntologyRefinementMaterial.scopedLiveAtoms(proposal));
    var map=binding("CHECK","native-check");((ObjectNode)map.path("scopedReadingTask")).put("protocolVersion","issue-guided-native-review");
    map.put("nativeReadingRepresentation","use-and-source-lines-with-closed-schema");
    var prepared=OntologyRefinementMaterial.prepareScopedLive("CHECK",input,map);
    JsonNode schema=prepared.schema();assertThat(schema.at("/$defs/verdict").isObject()).isTrue();assertLocalRefsResolve(schema,schema);
    ObjectNode result=N.objectNode().put("schemaVersion","ontology-issue-guided-native-response").put("taskRef","native-check");
    var verdicts=result.putObject("atomicReviews");
    for(var atom:input.path("atoms")) {var review=verdicts.putObject(atom.path("atomRef").asText()).put("decision","ACCEPT").put("reason","Structural contract probe");review.putArray("evidence").addObject().put("unitRef","unit:one").put("startLine",1).put("endLine",1);review.putArray("issues");}
    var missing=result.putObject("unansweredRequirements");for(var q:input.path("questions"))missing.putArray(q.path("questionRef").asText());
    assertThat(OntologyRefinementMaterial.parseScopedLive(prepared,JSON.encodeCanonical(result))).isEqualTo(result);
    var legacy=map.deepCopy().put("nativeReadingRepresentation","use-and-numbered-source-context");
    assertThat(OntologyRefinementMaterial.prepareScopedLive("CHECK",input,legacy).schema().at("/$defs/verdict").isMissingNode()).as("Old failed request representation must remain exactly readable, not silently repaired").isTrue();
  }
  private static void assertLocalRefsResolve(JsonNode root,JsonNode value) {
    if(value.isObject()) {if(value.has("$ref")){String ref=value.path("$ref").asText();assertThat(ref).startsWith("#/");assertThat(root.at(ref.substring(1)).isMissingNode()).as(ref).isFalse();}value.elements().forEachRemaining(child->assertLocalRefsResolve(root,child));}
    else if(value.isArray())value.forEach(child->assertLocalRefsResolve(root,child));
  }

  @Test void numberedSourcePresentationHasOneBodyAndRestoresExactOriginalBytes() throws Exception {
    ObjectNode input=input(1),map=binding("READ","native-read");
    ((ObjectNode)map.path("scopedReadingTask")).put("protocolVersion","issue-guided-native-review");
    input.put("schemaVersion","ontology-issue-guided-native-reading");
    var context=(ObjectNode)input.at("/taskContexts/local:one");context.putArray("businessUses");
    String original="select delta,\r\n       unit_cost\n";
    ((ObjectNode)input.at("/sourceUnits/0")).put("text",original);
    ((ObjectNode)input.at("/codeUnits/0")).put("endLine",3);
    ObjectNode selected=map.deepCopy().put("nativeReadingRepresentation","use-and-numbered-source-context");
    var prepared=OntologyRefinementMaterial.prepareScopedLive("READ",input,selected);
    ObjectNode actual=(ObjectNode)JSON.parseCanonical(prepared.request().untrustedInputJson());
    assertThat(actual.at("/sourceUnits/0/text").asText()).isEqualTo("L1\tselect delta,\r\nL2\t       unit_cost\nL3\t");
    assertThat(actual.path("sourceUnits")).hasSize(1);
    assertThat(OntologyRefinementMaterial.prepareScopedLive("READ",actual,selected).request()).isEqualTo(prepared.request());
    ObjectNode wrong=actual.deepCopy();((ObjectNode)wrong.at("/sourceUnits/0")).put("text",actual.at("/sourceUnits/0/text").asText().replace("L2\t","L3\t"));
    assertThatThrownBy(()->OntologyRefinementMaterial.prepareScopedLive("READ",wrong,selected)).isInstanceOf(IllegalArgumentException.class);
    ObjectNode unnumbered=map.deepCopy().put("nativeReadingRepresentation","use-and-source-context");
    var old=OntologyRefinementMaterial.prepareScopedLive("READ",input,unnumbered);
    assertThat(JSON.parseCanonical(old.request().untrustedInputJson()).at("/sourceUnits/0/text").asText()).isEqualTo(original);
    assertThat(prepared.request().untrustedInputJson().size()-old.request().untrustedInputJson().size()).isLessThan(100);
    assertThat(prepared.request().presentedUtf8Bytes()-old.request().presentedUtf8Bytes()).isLessThan(1024);
  }

  @Test void useContextSelectionReachesReadAndCheckWithoutChangingEvidenceOrPermissions() throws Exception {
    ObjectNode input=input(2),map=binding("READ","native-read");
    ((ObjectNode)map.path("scopedReadingTask")).put("protocolVersion","issue-guided-native-review");
    input.put("schemaVersion","ontology-issue-guided-native-reading");
    ObjectNode context=(ObjectNode)input.at("/taskContexts/local:one");
    var uses=context.putArray("businessUses");
    var use=uses.addObject().put("useRef","use:request").put("role","PAGE_OPERATION")
        .put("pagePath","ui/Request.vue").put("httpMethod","POST").put("resolvedPath","/requests/save")
        .put("candidateState","CANDIDATE").put("resolution","UNRESOLVED_REQUEST");
    use.putArray("argumentBindings").addObject().put("parameterIndex",0).put("expression","formData");
    ObjectNode selected=map.deepCopy().put("nativeReadingRepresentation","use-and-source-context");
    var prepared=OntologyRefinementMaterial.prepareScopedLive("READ",input,selected);
    AtomicReference<StructuredModelRequest> captured=new AtomicReference<>();
    StructuredModelProvider provider=request->{captured.set(request);return new StructuredModelResponse(JSON.encodeCanonical(answer(input).put("schemaVersion","ontology-issue-guided-native-response")),new ModelRuntimeIdentityV1("scripted","luna","low","read-only"));};
    provider.generate(prepared.request());
    JsonNode sent=JSON.parseCanonical(captured.get().untrustedInputJson());
    assertThat(sent.path("taskContexts")).isEqualTo(input.path("taskContexts"));
    for(String key:java.util.List.of("records","sourceUnits","codeUnits","allowedChanges"))assertThat(sent.path(key)).isEqualTo(input.path(key));
    assertThatThrownBy(()->OntologyRefinementMaterial.prepareScopedLive("READ",input,map)).isInstanceOf(IllegalArgumentException.class);
    ObjectNode missing=input.deepCopy();((ObjectNode)missing.at("/taskContexts/local:one")).remove("businessUses");
    assertThatThrownBy(()->OntologyRefinementMaterial.prepareScopedLive("READ",missing,selected)).isInstanceOf(IllegalArgumentException.class);
    var check=input.deepCopy().put("taskRef","native-check");var proposal=answer(input).put("schemaVersion","ontology-issue-guided-native-response");
    check.set("actualProposal",proposal);check.set("atoms",OntologyRefinementMaterial.scopedLiveAtoms(proposal));
    ObjectNode checkMap=selected.deepCopy();((ObjectNode)checkMap.path("scopedReadingTask")).put("taskKey","native-check").put("stage","CHECK");
    var reviewed=OntologyRefinementMaterial.prepareScopedLive("CHECK",check,checkMap);
    assertThat(JSON.parseCanonical(reviewed.request().untrustedInputJson()).path("taskContexts")).isEqualTo(sent.path("taskContexts"));
  }

  @Test void nativeReadAndCheckReceiveTaskLocalCitationBridgeOnlyWhenFrozenSelectionRequestsIt() throws Exception {
    ObjectNode input=input(2).put("schemaVersion","ontology-issue-guided-native-reading");
    var value=(ObjectNode)input.at("/records/0/value");
    ((ObjectNode)value.path("nativeRef")).put("taskRef","local:one");
    ((ObjectNode)value.path("definition")).putArray("evidence").addObject().put("sourceRef","S7").put("quote","unchanged original quote");
    ObjectNode map=binding("READ","native-read");
    ((ObjectNode)map.path("scopedReadingTask")).put("protocolVersion","issue-guided-native-review");
    String codeRef=input.at("/codeUnits/0/unitRef").asText();
    var aliases=map.putObject("nativeSourceAliases");aliases.putObject("local:one").put("S7",codeRef);
    ObjectNode secondValue=(ObjectNode)input.at("/records/1/value");
    ((ObjectNode)secondValue.path("nativeRef")).put("taskRef","local:two");
    ((ObjectNode)secondValue.path("definition")).putArray("evidence").addObject().put("sourceRef","S7").put("quote","different original quote");
    input.withArray("sourceUnits").addObject().put("sourceRef","source:two").put("text","A separate device has its own identity.");
    input.withArray("codeUnits").addObject().put("unitRef","unit:two").put("sourceRef","source:two").put("startLine",1).put("endLine",1);
    aliases.putObject("local:two").put("S7","unit:two");
    ((ObjectNode)input.path("taskContexts")).set("local:two",input.at("/taskContexts/local:one").deepCopy());
    ((ObjectNode)map.path("scopedReadingTask")).withArray("scopeTaskRefs").add("local:two");
    var original=OntologyRefinementMaterial.prepareScopedLive("READ",input,map);
    ObjectNode selected=map.deepCopy().put("nativeReadingRepresentation","referenced-source-context");
    var prepared=OntologyRefinementMaterial.prepareScopedLive("READ",input,selected);
    JsonNode sent=JSON.parseStrictJson(prepared.request().untrustedInputJson());
    assertThat(sent.at("/citationContexts/0/unitRef").asText()).isEqualTo(codeRef);
    assertThat(sent.at("/citationContexts/1/unitRef").asText()).isEqualTo("unit:two");
    AtomicReference<StructuredModelRequest> captured=new AtomicReference<>();
    StructuredModelProvider provider=request->{captured.set(request);return new StructuredModelResponse(JSON.encodeCanonical(answer(input)),
        new ModelRuntimeIdentityV1("scripted","luna","low","read-only"));};
    provider.generate(prepared.request());
    assertThat(JSON.parseStrictJson(captured.get().untrustedInputJson())).isEqualTo(sent);
    assertThat(sent.path("records")).isEqualTo(input.path("records"));
    assertThat(sent.path("sourceUnits")).isEqualTo(input.path("sourceUnits"));
    assertThat(sent.path("allowedChanges")).isEqualTo(input.path("allowedChanges"));
    assertThat(prepared.request().systemInstructions()).contains("citationContexts");
    assertThat(OntologyRefinementMaterial.prepareScopedLive("READ",(ObjectNode)sent,selected).request()).isEqualTo(prepared.request());
    var forged=(ObjectNode)sent.deepCopy();((ObjectNode)forged.at("/citationContexts/0")).put("unitRef","unit:wrong");
    assertThatThrownBy(()->OntologyRefinementMaterial.prepareScopedLive("READ",forged,selected)).isInstanceOf(IllegalArgumentException.class);
    assertThat(OntologyRefinementMaterial.prepareScopedLive("READ",input,map).request()).isEqualTo(original.request());
    ObjectNode check=input.deepCopy().put("taskRef","native-check"),proposal=answer(input).put("schemaVersion","ontology-issue-guided-native-response");
    check.set("actualProposal",proposal);check.set("atoms",OntologyRefinementMaterial.scopedLiveAtoms(proposal));
    ObjectNode checkMap=selected.deepCopy();((ObjectNode)checkMap.path("scopedReadingTask")).put("stage","CHECK").put("taskKey","native-check");
    var actualCheck=OntologyRefinementMaterial.prepareScopedLive("CHECK",check,checkMap);
    assertThat(JSON.parseStrictJson(actualCheck.request().untrustedInputJson()).path("citationContexts")).isEqualTo(sent.path("citationContexts"));
  }

  @Test void issueGuidedMaterialSendsKnownFailuresAndClosesUnavailableMenus() throws Exception {
    ObjectNode input = input(1).put("schemaVersion", "ontology-issue-guided-native-reading");
    ((ObjectNode) input.at("/records/0")).put("category", "metrics");
    ObjectNode value = (ObjectNode) input.at("/records/0/value");
    value.put("recordValidationState", "ISOLATED");
    value.putArray("knownIssues").addObject().put("issueRef", "issue:one")
        .put("code", "INVALID_OPERAND_ROLE").put("fieldPath", "/ontology/metrics/0/formula/operands/0");
    ObjectNode map = binding("READ", "native-read");
    ((ObjectNode) map.path("scopedReadingTask")).put("protocolVersion", "issue-guided-native-review");
    OntologyRefinementInput.PreparedRead prepared;
    try { prepared = OntologyRefinementMaterial.prepareScopedLive("READ", input, map); }
    catch (IllegalArgumentException missing) { throw new AssertionError("Issue-guided material must have an explicit closed protocol", missing); }
    AtomicReference<StructuredModelRequest> actual = new AtomicReference<>();
    StructuredModelProvider provider = request -> {
      actual.set(request); return new StructuredModelResponse(JSON.encodeCanonical(answer(input)),
          new ModelRuntimeIdentityV1("scripted", "luna", "low", "read-only"));
    };
    provider.generate(prepared.request());
    assertThat(JSON.parseCanonical(actual.get().untrustedInputJson())).isEqualTo(input);
    assertThat(actual.get().systemInstructions()).contains("已知问题", "不能", "独立");
    JsonNode schema = JSON.parseCanonical(actual.get().outputJsonSchema());
    assertNoEmptyEnum(schema);
    assertThat(schema.toString()).doesNotContain("\"const\":\"RELATION_FACT\"", "\"const\":\"OBJECT_BOUNDARY\"");
  }

  @Test void exactReviewedIssueReachesActualQuestionWithoutSupplyingAfterimage() throws Exception {
    ObjectNode input=input(1).put("schemaVersion","ontology-issue-guided-native-reading"), map=binding("READ","native-read");
    ((ObjectNode)map.path("scopedReadingTask")).put("protocolVersion","issue-guided-native-review");
    map.putObject("nativeRecordAnchors").putObject("record:0").put("originalRawSha256","b".repeat(64));
    var groups=N.arrayNode();var goal=groups.addObject().put("scopeRef","scope:one");goal.set("input",input);goal.set("sourceMap",map);
    ObjectNode issueFocus=N.objectNode().put("schemaVersion","ontology-native-issue-focus").put("author","source-review:neutral");
    String before=OntologyPublicationSupport.sha256Hex(JSON.encodeCanonical(input.at("/records/0/value/definition")).copyToByteArray());
    issueFocus.putArray("issues").addObject().put("recordRef","record:0").put("nativeValueSha256",before).put("originalRawSha256","b".repeat(64))
        .put("fieldPath","/meaning").put("problem","The saved explanation and the selected role contradict each other; determine which is supported by the source.");
    String digest=OntologyPublicationSupport.sha256Hex(JSON.encodeCanonical(issueFocus).copyToByteArray());
    java.lang.reflect.Method apply;
    try {apply=OntologyRefinementMaterial.class.getMethod("withNativeIssueFocus",com.fasterxml.jackson.databind.node.ArrayNode.class,ObjectNode.class,String.class);}
    catch(NoSuchMethodException missing){throw new AssertionError("Known source-review contradictions must reach the actual reading instead of remaining only in the conversation",missing);}
    var result=(com.fasterxml.jackson.databind.node.ArrayNode)apply.invoke(null,groups,issueFocus,digest);
    ObjectNode preparedInput=(ObjectNode)result.at("/0/input"),preparedMap=(ObjectNode)result.at("/0/sourceMap");
    var prepared=OntologyRefinementMaterial.prepareScopedLive("READ",preparedInput,preparedMap);
    JsonNode actual=JSON.parseCanonical(prepared.request().untrustedInputJson());
    assertThat(actual.at("/questions/0/problem").asText()).contains("/meaning","selected role contradict");
    for(String field:java.util.List.of("records","sourceUnits","codeUnits","allowedChanges","acceptedRecords","taskContexts"))assertThat(actual.path(field)).isEqualTo(input.path(field));
    assertThat(groups.at("/0/input/questions/0/problem").asText()).isEqualTo("Review this registered member");
    assertThat(preparedMap.path("nativeIssueFocus").toString()).contains("source-review:neutral",digest);
    assertThat(new String(prepared.request().untrustedInputJson().copyToByteArray(),java.nio.charset.StandardCharsets.UTF_8)).doesNotContain(digest,"originalRawSha256","source-review:neutral");
    ObjectNode drift=issueFocus.deepCopy();((ObjectNode)drift.at("/issues/0")).put("nativeValueSha256","0".repeat(64));
    String driftHash=OntologyPublicationSupport.sha256Hex(JSON.encodeCanonical(drift).copyToByteArray());
    assertThatThrownBy(()->apply.invoke(null,groups,drift,driftHash)).hasCauseInstanceOf(IllegalArgumentException.class);
    ObjectNode answer=issueFocus.deepCopy();((ObjectNode)answer.at("/issues/0")).put("after","A manually supplied answer");
    String answerHash=OntologyPublicationSupport.sha256Hex(JSON.encodeCanonical(answer).copyToByteArray());
    assertThatThrownBy(()->apply.invoke(null,groups,answer,answerHash)).hasCauseInstanceOf(IllegalArgumentException.class);
    ObjectNode outside=issueFocus.deepCopy();((ObjectNode)outside.at("/issues/0")).put("recordRef","record:outside");
    String outsideHash=OntologyPublicationSupport.sha256Hex(JSON.encodeCanonical(outside).copyToByteArray());
    assertThatThrownBy(()->apply.invoke(null,groups,outside,outsideHash)).hasCauseInstanceOf(IllegalArgumentException.class);
  }

  @Test void issueGuidedIndependentCheckBindsNewResponseAndCannotMixLegacyProtocol() {
    ObjectNode input = input(1).put("schemaVersion", "ontology-issue-guided-native-reading");
    ObjectNode proposal = answer(input).put("schemaVersion", "ontology-issue-guided-native-response");
    ObjectNode check = input.deepCopy().put("taskRef", "native-check");
    check.set("actualProposal", proposal); check.set("atoms", OntologyRefinementMaterial.scopedLiveAtoms(proposal));
    ObjectNode binding = binding("CHECK", "native-check");
    ((ObjectNode) binding.path("scopedReadingTask")).put("protocolVersion", "issue-guided-native-review");
    var prepared = OntologyRefinementMaterial.prepareScopedLive("CHECK", check, binding);
    assertNoEmptyEnum(JSON.parseCanonical(prepared.request().outputJsonSchema()));
    assertThatThrownBy(() -> OntologyRefinementMaterial.prepareScopedLive("CHECK", check, binding("CHECK", "native-check")))
        .isInstanceOf(IllegalArgumentException.class);
    ((ObjectNode) check.path("actualProposal")).put("schemaVersion", "ontology-native-reading-review-response");
    assertThatThrownBy(() -> OntologyRefinementMaterial.prepareScopedLive("CHECK", check, binding))
        .isInstanceOf(IllegalArgumentException.class);
  }

  @Test void authenticatedLegacyReadContinuesWithOneNewCheckAndNoCopiedAnswer() throws Exception {
    var priorRun = org.sourceanalysis.app.artifact.AnalysisRunId.parse("analysis-run:" + "8".repeat(64));
    var currentRun = org.sourceanalysis.app.artifact.AnalysisRunId.parse("analysis-run:" + "9".repeat(64));
    var root = java.nio.file.Files.createTempDirectory("native-saved-check-").toRealPath();
    var oldStore = new org.sourceanalysis.app.runtime.modeljob.PrivateModelJobResultStore(root, priorRun, "ontology-refinement");
    var priorBudget = oldStore.bindOntologyReadingBudget("a".repeat(64), java.util.List.of("entry:one"), 4, 1);
    var authorization = N.objectNode().put("schemaVersion", "ontology-authorized-reading-campaign").put("authorizationId", "c".repeat(64))
        .put("journalRootSha256", OntologyPublicationSupport.sha256Hex(root.toString().getBytes(java.nio.charset.StandardCharsets.UTF_8)))
        .put("sourceBasisSha256", priorBudget.sourceBasisSha256()).put("priorCohortId", priorBudget.cohortId())
        .put("priorSnapshotSha256", OntologyPublicationSupport.sha256Hex(JSON.encodeCanonical(oldStore.ontologyReadingBudget(priorBudget)).copyToByteArray()))
        .put("maxNewStarts", 4).put("maxConcurrency", 1);
    authorization.putArray("entryIds").add("entry:one");
    var shared = oldStore.bindAuthorizedReadingCampaign(priorBudget, authorization);
    var calls = new java.util.concurrent.atomic.AtomicInteger();
    StructuredModelProvider provider = new StructuredModelProvider() {
      public StructuredModelResponse generate(StructuredModelRequest request) { throw new AssertionError("capture required"); }
      public StructuredModelResponse generate(StructuredModelRequest request, java.util.function.Consumer<org.sourceanalysis.app.adapter.provider.StructuredModelRawCapture> capture) {
        calls.incrementAndGet(); ObjectNode actual = (ObjectNode) JSON.parseStrictJson(request.untrustedInputJson()); ObjectNode response;
        if (request.taskKind().equals("ONTOLOGY_SCOPED_READ")) response = answer(actual);
        else {
          assertThat(actual.at("/actualProposal/schemaVersion").asText()).isEqualTo("ontology-native-reading-review-response");
          assertThat(actual.at("/records/0/value/knownIssues/0/code").asText()).isEqualTo("RECORDED_ISSUE");
          response = N.objectNode().put("schemaVersion", "ontology-issue-guided-native-response").put("taskRef", request.taskId());
          var reviews = response.putObject("atomicReviews");
          for (var atom : actual.path("atoms")) {
            var review = reviews.putObject(atom.path("atomRef").asText()).put("decision", "ACCEPT").put("reason", "Independent current check");
            review.putArray("evidence").addObject().put("unitRef", "unit:one").put("startLine", 1).put("endLine", 1); review.putArray("issues");
          }
          var missing = response.putObject("unansweredRequirements"); for (var question : actual.path("questions")) missing.putArray(question.path("questionRef").asText());
        }
        var raw = JSON.encodeCanonical(response); capture.accept(org.sourceanalysis.app.adapter.provider.StructuredModelRawCapture.fromActual(raw));
        return new StructuredModelResponse(raw, new ModelRuntimeIdentityV1("scripted", "luna", "low", "read-only"));
      }
    };
    var scope = new OntologyRefinementInput.Scope("neutral", java.util.List.of("local:one"));
    var budget = new OntologyRefinementInput.Budget("neutral", 4, 1, 0);
    var oldRefiner = new OntologyBusinessRefiner(provider, new org.sourceanalysis.app.runtime.modeljob.BoundedModelJobExecutor(1, java.util.Map.of("ontology-refinement", 1)), oldStore);
    ObjectNode oldInput = input(2).put("taskRef", "native-old-read");
    var oldPrepared = OntologyRefinementMaterial.prepareScopedLive("READ", oldInput, binding("READ", "native-old-read"));
    oldRefiner.executeScopedLive(scope, budget, java.util.List.of(oldPrepared), java.util.Map.of(), shared);
    assertThat(calls).hasValue(1);
    ObjectNode current = oldInput.deepCopy().put("schemaVersion", "ontology-issue-guided-native-reading").put("taskRef", "native-current-read");
    ((ObjectNode) current.at("/records/0/value")).putArray("knownIssues").addObject().put("code", "RECORDED_ISSUE");
    ObjectNode map = binding("READ", "native-current-read"); ((ObjectNode) map.path("scopedReadingTask")).put("protocolVersion", "issue-guided-native-review");
    ObjectNode goal = N.objectNode().put("scopeRef", current.path("scopeRef").asText()).put("initialStage", "READ").putNull("stableIdentity").put("nextRound", 1);
    goal.set("input", current); goal.set("sourceMap", map);
    java.lang.reflect.Method bind;
    try { bind = OntologyReviewedComposition.class.getMethod("bindSavedNativeProposal", ObjectNode.class, org.sourceanalysis.app.runtime.modeljob.PrivateModelJobResultStore.class,
        org.sourceanalysis.app.artifact.AnalysisRunId.class, String.class, org.sourceanalysis.app.runtime.modeljob.PrivateModelJobResultStore.ReadingBudgetBinding.class); }
    catch (NoSuchMethodException missing) { throw new AssertionError("A compatible saved READ needs an authenticated CHECK-only continuation", missing); }
    goal = (ObjectNode) bind.invoke(null, goal, oldStore, priorRun, "native-old-read", shared);
    var store = new org.sourceanalysis.app.runtime.modeljob.PrivateModelJobResultStore(root, currentRun, "ontology-refinement");
    var refiner = new OntologyBusinessRefiner(provider, new org.sourceanalysis.app.runtime.modeljob.BoundedModelJobExecutor(1, java.util.Map.of("ontology-refinement", 1)), store);
    var goals = N.arrayNode().add(goal);
    var report = new OntologyRecordCorrectionLoop(store).executeNativeReviewBatch(currentRun, scope, budget, shared, refiner, goals, 1);
    assertThat(calls).hasValue(2); assertThat(report.path("modelStarts").asInt()).isEqualTo(1);
    assertThat(report.path("tasks")).hasSize(1); assertThat(report.at("/dispositions/0/state").asText()).isEqualTo("CHECKED");
    var sessions = OntologyRecordCorrectionLoop.reopenScopedLiveSessions(store, currentRun, goals, report);
    assertThat(sessions.at("/0/readings")).hasSize(2); assertThat(calls).hasValue(2);
    java.lang.reflect.Method reconstruct;
    try { reconstruct=OntologyRecordCorrectionLoop.class.getDeclaredMethod("executeScopedLive",
        org.sourceanalysis.app.artifact.AnalysisRunId.class, OntologyRefinementInput.Scope.class, OntologyRefinementInput.Budget.class,
        org.sourceanalysis.app.runtime.modeljob.PrivateModelJobResultStore.ReadingBudgetBinding.class, OntologyBusinessRefiner.class,
        com.fasterxml.jackson.databind.node.ArrayNode.class,int.class,
        org.sourceanalysis.app.runtime.modeljob.PrivateModelJobResultStore.CompletedOntologyReadingVerification.class); }
    catch(NoSuchMethodException missing) {throw new AssertionError("Completed batch reconstruction must reuse its fresh operation-bound ledger proof",missing);}
    reconstruct.setAccessible(true);
    try(var proof=store.openCompletedOntologyReadingVerification(shared)) {
      var replay=(ObjectNode)reconstruct.invoke(new OntologyRecordCorrectionLoop(store),currentRun,scope,budget,shared,refiner,goals,1,proof);
      assertThat(replay.path("newModelStarts").asInt()).isZero();assertThat(calls).hasValue(2);
      proof.close();
      assertThatThrownBy(()->reconstruct.invoke(new OntologyRecordCorrectionLoop(store),currentRun,scope,budget,shared,refiner,goals,1,proof))
          .hasCauseInstanceOf(IllegalStateException.class);
      assertThat(calls).hasValue(2);
    }

    assertThat(store.readOntologyOutcome("native-old-read")).isEmpty(); assertThat(oldStore.readOntologyOutcome("native-old-read")).isPresent();
    ObjectNode view = N.objectNode(), catalog = view.putObject("effectiveCatalog"); var records = catalog.putArray("records"); var origins = view.putArray("origins");
    for (String category : java.util.List.of("objects", "identities", "properties", "relations", "actions", "rules", "processes", "dimensions", "measures", "metrics")) catalog.putArray(category);
    for (var original : current.path("records")) {
      String ref = original.path("recordRef").asText(), category = original.path("category").asText();
      var projected = ((ObjectNode) original.at("/value/definition")).deepCopy().put("id", ref).put("kind", category);
      records.add(projected); ((com.fasterxml.jackson.databind.node.ArrayNode) catalog.path(category)).add(projected.deepCopy());
      var origin = origins.addObject().put("recordRef", ref).put("nativeValueSha256", OntologyPublicationSupport.sha256Hex(JSON.encodeCanonical(original.at("/value/definition")).copyToByteArray()));
      origin.set("nativeRef", original.at("/value/nativeRef").deepCopy());
    }
    for (var member : OntologyReviewedComposition.projectNativeReviewedMembers(view, sessions).at("/nativeReviews/members"))
      assertThat(member.path("disposition").asText()).isEqualTo("ADOPTED");
    // Reopened pair preserves the exact historical proposal; it is not relabelled as a new READ.
    assertThat(sessions.at("/0/readings/0/outcome/taskKey").asText()).isEqualTo("native-old-read");
    ObjectNode tampered = goal.deepCopy(); ((ObjectNode) tampered.at("/sourceMap/savedNativeProposal")).put("responseSha256", "0".repeat(64));
    assertThatThrownBy(() -> new OntologyRecordCorrectionLoop(store).executeScopedLive(currentRun, scope, budget, shared, refiner, N.arrayNode().add(tampered), 1))
        .isInstanceOf(IllegalArgumentException.class);
  }

  @Test void issueGuidedRejectsTransportMetadataWhileLegacyCanStillReopenIt() {
    ObjectNode legacy = input(1), oldMap = binding("READ", "native-read");
    ((ObjectNode) legacy.at("/sourceUnits/0")).put("bodySha256", "a".repeat(64)).putObject("physical").put("path", "private/source.java");
    ((ObjectNode) legacy.at("/codeUnits/0")).put("physicalKind", "saved-unit");
    assertThat(OntologyRefinementMaterial.prepareScopedLive("READ", legacy, oldMap)).isNotNull();
    ObjectNode guided = legacy.deepCopy().put("schemaVersion", "ontology-issue-guided-native-reading");
    ObjectNode map = oldMap.deepCopy();
    ((ObjectNode) map.path("scopedReadingTask")).put("protocolVersion", "issue-guided-native-review");
    assertThatThrownBy(() -> OntologyRefinementMaterial.prepareScopedLive("READ", guided, map))
        .as("New model representation must not silently retain physical registration")
        .isInstanceOf(IllegalArgumentException.class);
  }

  private static void assertNoEmptyEnum(com.fasterxml.jackson.databind.JsonNode value) {
    if (value.isObject()) {
      if (value.has("enum")) assertThat(value.path("enum")).isNotEmpty();
      value.elements().forEachRemaining(OntologyNativeReviewMaterialTest::assertNoEmptyEnum);
    } else if (value.isArray()) value.elements().forEachRemaining(OntologyNativeReviewMaterialTest::assertNoEmptyEnum);
  }

  @Test void nativePhysicalLineRangesCountActualNewlinesRatherThanEscapedCharacters() {
    ObjectNode input=input(1);
    ((ObjectNode)input.at("/sourceUnits/0")).put("text","first\nsecond\n");
    ((ObjectNode)input.at("/codeUnits/0")).put("endLine",3);
    var prepared=OntologyRefinementMaterial.prepareScopedLive("READ",input,binding("READ","native-read"));
    ObjectNode response=answer(input);
    ((ObjectNode)response.at("/questionAnswers/question:0/items/0/statement/evidence/0"))
        .put("startLine",2).put("endLine",2);
    assertThat(OntologyRefinementMaterial.scopedLiveV2Issues(prepared,response)).isEmpty();
  }

  @Test void nativeExecutionClaimsComeFromThisReviewRatherThanInheritedSourceFlags() throws Exception {
    ObjectNode report=N.objectNode().put("unknownStarts",0);
    report.putArray("dispositions").addObject().put("state","CHECKED");
    ObjectNode view=N.objectNode();view.putObject("nativeReviews").putArray("members")
      .addObject().put("disposition","ADOPTED");
    java.lang.reflect.Method method;
    try { method=OntologyReviewedComposition.class.getDeclaredMethod("nativeExecutionState",ObjectNode.class,ObjectNode.class); }
    catch(NoSuchMethodException absent){throw new AssertionError("Native execution must not inherit unrelated first-reading completion flags",absent);}
    method.setAccessible(true);ObjectNode state=(ObjectNode)method.invoke(null,report,view);
    assertThat(state.path("executionComplete").asBoolean()).isTrue();
    assertThat(state.path("contractComplete").asBoolean()).isTrue();
    assertThat(state.path("requiredScopeComplete").asBoolean()).isTrue();
    assertThat(state.path("semanticReviewState").asText()).isEqualTo("PARTIAL_SUPPORTED");
    report.withArray("dispositions").addObject().put("state","CHECK_NOT_COMPLETE");
    state=(ObjectNode)method.invoke(null,report,view);
    assertThat(state.path("executionComplete").asBoolean()).isTrue();
    assertThat(state.path("contractComplete").asBoolean()).isFalse();
    assertThat(state.path("requiredScopeComplete").asBoolean()).isFalse();
    assertThat(state.path("semanticReviewState").asText()).isEqualTo("PARTIAL_SUPPORTED");
    report.put("unknownStarts",1);state=(ObjectNode)method.invoke(null,report,view);
    assertThat(state.path("executionComplete").asBoolean()).isFalse();
  }

  @Test void businessCompletionKeepsTechnicalDispositionWithoutDemandingBusinessAdoption() throws Exception {
    ObjectNode report=N.objectNode().put("unknownStarts",0),plan=N.objectNode().put("primaryReviewRole","BUSINESS_DEFINITION");
    var dispositions=report.putArray("dispositions");
    dispositions.addObject().put("scopeRef","scope:expense").put("state","CHECKED");
    dispositions.addObject().put("scopeRef","scope:query").put("state","BLOCKED").put("reason","NO_BUSINESS_PRIMARY");
    var scopes=plan.putArray("scopes");
    scopes.addObject().put("scopeRef","scope:expense").putArray("primaryRecordRefs").add("record:expense");
    var auxiliary=scopes.addObject().put("scopeRef","scope:query");auxiliary.putArray("primaryRecordRefs");auxiliary.putArray("auxiliaryPrimaryRecordRefs").add("record:query");
    ObjectNode view=N.objectNode();view.putObject("nativeReviews").putArray("members").addObject().put("disposition","ADOPTED");
    var before=report.deepCopy();
    java.lang.reflect.Method method;
    try{method=OntologyReviewedComposition.class.getDeclaredMethod("nativeExecutionState",ObjectNode.class,ObjectNode.class,ObjectNode.class);}
    catch(NoSuchMethodException missing){throw new AssertionError("Business completion must use the frozen responsibility partition, without rewriting technical BLOCKED as CHECKED",missing);}
    method.setAccessible(true);ObjectNode state=(ObjectNode)method.invoke(null,report,view,plan);
    assertThat(state.path("requiredScopeComplete").asBoolean()).isTrue();
    assertThat(state.path("contractComplete").asBoolean()).isTrue();
    assertThat(state.path("businessScopeCount").asInt()).isEqualTo(1);
    assertThat(state.path("auxiliaryScopeCount").asInt()).isEqualTo(1);
    assertThat(report).isEqualTo(before);
    ((ObjectNode)dispositions.get(0)).put("state","CHECK_NOT_COMPLETE");
    assertThat(((ObjectNode)method.invoke(null,report,view,plan)).path("requiredScopeComplete").asBoolean()).isFalse();
    ((ObjectNode)dispositions.get(1)).put("reason","UNKNOWN_STARTED");
    assertThatThrownBy(()->method.invoke(null,report,view,plan)).hasCauseInstanceOf(IllegalArgumentException.class);
    assertThat(method.invoke(null,before,view,N.objectNode())).isEqualTo(OntologyReviewedComposition.nativeExecutionState(before,view));
  }

  @Test void auxiliaryMemberReviewsHaveTheirOwnDenominatorAndDoNotHideBusinessGaps() throws Exception {
    ObjectNode directory = N.objectNode();
    directory.putArray("records").addObject().put("recordRef", "business:a");
    directory.withArray("records").addObject().put("recordRef", "business:b");
    directory.withArray("records").addObject().put("recordRef", "auxiliary:a");
    ObjectNode view = N.objectNode();
    view.putObject("effectiveCatalog").putArray("records").addObject().put("id", "business:a");
    view.withObject("/effectiveCatalog").withArray("records").addObject().put("id", "business:b");
    var reviews = view.putObject("nativeReviews").putArray("members");
    reviews.addObject().put("recordRef", "business:a").put("disposition", "ADOPTED");
    reviews.addObject().put("recordRef", "auxiliary:a").put("disposition", "CANDIDATE");
    var method = OntologyReviewedComposition.class.getDeclaredMethod("nativeReviewCoverageCounts", ObjectNode.class, ObjectNode.class);
    method.setAccessible(true); ObjectNode counts = (ObjectNode) method.invoke(null, directory, view);
    assertThat(counts.path("nativeMemberCount").asInt()).isEqualTo(3);
    assertThat(counts.path("businessDefinitionCount").asInt()).isEqualTo(2);
    assertThat(counts.path("confirmedBusinessDefinitionCount").asInt()).isEqualTo(1);
    assertThat(counts.path("candidateBusinessDefinitionCount").asInt()).isZero();
    assertThat(counts.path("auxiliaryReviewCount").asInt()).isEqualTo(1);
    assertThat(counts.path("unreviewedBusinessDefinitionCount").asInt()).isEqualTo(1);
    assertThat(counts.path("unreviewedMemberCount").asInt()).isEqualTo(1);
  }

  @Test void sendsAllNativeMembersOnceWithSharedSchemaAndNoPatchPermission() throws Exception {
    ObjectNode input = input(3), map = binding("READ", "native-read");
    var prepared = OntologyRefinementMaterial.prepareScopedLive("READ", input, map);
    AtomicReference<StructuredModelRequest> captured = new AtomicReference<>();
    StructuredModelProvider provider = request -> {
      captured.set(request);
      return new StructuredModelResponse(JSON.encodeCanonical(answer(input)),
          new ModelRuntimeIdentityV1("scripted", "luna", "low", "read-only"));
    };
    var returned = provider.generate(prepared.request());
    assertThat(JSON.parseCanonical(captured.get().untrustedInputJson())).isEqualTo(input);
    assertThat(captured.get().systemInstructions()).contains("MEMBER_REVIEW", "独立", "上下文");
    assertThat(captured.get().outputJsonSchema().size()).isLessThan(64_000);
    assertThat(JSON.parseCanonical(captured.get().outputJsonSchema()).toString()).doesNotContain("RECORD_FIELD");
    var parsed = OntologyRefinementMaterial.parseScopedLive(prepared, returned.responseJson());
    assertThat(OntologyRefinementMaterial.scopedLiveAtoms(parsed)).hasSize(3);
    assertThat(OntologyRefinementMaterial.scopedLiveV2Issues(prepared, parsed)).isEmpty();
    var large = OntologyRefinementMaterial.prepareScopedLive("READ", input(120), map);
    assertThat(large.request().outputJsonSchema().size()).isLessThan(64_000);
    ObjectNode elevated = input.deepCopy();
    ((ObjectNode) elevated.at("/allowedChanges/0")).putArray("fields").add("meaning");
    assertThatThrownBy(() -> OntologyRefinementMaterial.prepareScopedLive("READ", elevated, map))
        .isInstanceOf(IllegalArgumentException.class);
  }

  @Test void independentCheckBindsActualProposalAndIsolatesBadEvidence() {
    ObjectNode readInput = input(3), proposal = answer(readInput);
    ObjectNode check = readInput.deepCopy().put("taskRef", "native-check");
    check.set("actualProposal", proposal);
    check.set("atoms", OntologyRefinementMaterial.scopedLiveAtoms(proposal));
    var prepared = OntologyRefinementMaterial.prepareScopedLive("CHECK", check, binding("CHECK", "native-check"));
    ObjectNode result = N.objectNode().put("schemaVersion", "ontology-native-reading-review-response")
        .put("taskRef", "native-check");
    ObjectNode verdicts = result.putObject("atomicReviews");
    int index = 0;
    for (var atom : check.path("atoms")) {
      var review = verdicts.putObject(atom.path("atomRef").asText()).put("decision", "ACCEPT").put("reason", "Matches supplied material");
      review.putArray("evidence").addObject().put("unitRef", "unit:one").put("startLine", 1).put("endLine", index++ == 0 ? 99 : 1);
    }
    ObjectNode missing = result.putObject("unansweredRequirements");
    for (var question : check.path("questions")) missing.putArray(question.path("questionRef").asText());
    var parsed = OntologyRefinementMaterial.parseScopedLive(prepared, JSON.encodeCanonical(result));
    assertThat(OntologyRefinementMaterial.scopedLiveV2ReviewIssues(prepared, parsed)).hasSize(1);
    ObjectNode wrong = check.deepCopy();
    ((ObjectNode) wrong.at("/atoms/0")).put("pointer", "/unrelated");
    assertThatThrownBy(() -> OntologyRefinementMaterial.prepareScopedLive("CHECK", wrong, binding("CHECK", "native-check")))
        .isInstanceOf(IllegalArgumentException.class);
  }

  @Test void independentReviewedNativeAssociationIsActuallyAdoptedAlongsideMemberReviews() throws Exception {
    runNativeScopes(1, false, false, "FACT");
  }

  @Test void nativeConnectionFacetRequiresAndCanUseAcceptedExactOwnerReview() throws Exception {
    runNativeScopes(1, false, false, "FACET");
  }

  @Test void existingExecutorRunsNativeReadAndIndependentCheckWithoutRewritingItsMaterial() throws Exception {
    runNativeScopes(1, false, false);
  }

  @Test void issueGuidedRunsExistingProviderCheckAndSavedReopenWithoutAnotherCall() throws Exception {
    try { runNativeScopes(1, false, false, "GUIDED"); }
    catch (IllegalArgumentException missing) { throw new AssertionError("The issue-guided protocol must traverse the actual Loop and Provider", missing); }
  }

  @Test void independentCheckCanDiscoverAnIssueEvenWhenReadSaidKeep() throws Exception {
    runNativeScopes(1, false, false, "GUIDED_CHECK_ISSUE");
  }

  @Test void authorizedCampaignRunsAndIndependentlyReopensMoreThanFiveNativeScopes() throws Exception {
    runNativeScopes(6, true, false);
  }

  @Test void independentNativeScopesUseExistingPoolConcurrentlyWithoutDuplicateStarts() throws Exception {
    runNativeScopes(2, true, true);
  }

  @Test void currentRecheckActuallyCallsReadAndCheckInsteadOfInheritedReplay() throws Exception {
    runNativeScopes(1,true,false,"CURRENT_NO_REPLAY");
  }

  @Test void nativeBatchKeepsCorrectSiblingAfterMalformedReadWithoutAnotherStart() throws Exception {
    runNativeScopes(2, true, true, "READ");
  }

  @Test void nativeBatchKeepsCorrectSiblingAfterMalformedCheckWithoutAnotherStart() throws Exception {
    runNativeScopes(2, true, true, "CHECK");
  }

  @Test void nativeMemberAdoptionRequiresItsOwnIndependentAcceptAndKeepsCorrectSiblings() throws Exception {
    runNativeScopes(1, true, false, "REJECT");
  }

  @Test void nativeMemberPrivateTextIsIsolatedWithoutLeakingOrDroppingCorrectSiblings() throws Exception {
    runNativeScopes(1, true, false, "PRIVATE");
  }
  @Test void nativeOwnReadingReopenRequiresItsExactSharedBudgetCompletion() throws Exception {
    runNativeScopes(1,true,false,"COMPLETION_DRIFT");
  }

  private void runNativeScopes(int count, boolean campaign, boolean parallel) throws Exception {
    runNativeScopes(count, campaign, parallel, null);
  }

  private void runNativeScopes(int count, boolean campaign, boolean parallel, String malformedStage) throws Exception {
    var run = new org.sourceanalysis.app.artifact.AnalysisRunId("analysis-run:" + "4".repeat(64));
    var journal = java.nio.file.Files.createTempDirectory("native-review-test-").toRealPath();
    var store = new org.sourceanalysis.app.runtime.modeljob.PrivateModelJobResultStore(journal, run, "ontology-refinement");
    var prior = store.bindOntologyReadingBudget("a".repeat(64), java.util.List.of("b".repeat(64)), 4, parallel ? 2 : 1);
    var shared = prior;
    if (campaign) {
      ObjectNode authorization = N.objectNode().put("schemaVersion", "ontology-authorized-reading-campaign")
          .put("authorizationId", "c".repeat(64))
          .put("journalRootSha256", OntologyPublicationSupport.sha256Hex(journal.toString().getBytes(java.nio.charset.StandardCharsets.UTF_8)))
          .put("sourceBasisSha256", prior.sourceBasisSha256()).put("priorCohortId", prior.cohortId())
          .put("priorSnapshotSha256", OntologyPublicationSupport.sha256Hex(JSON.encodeCanonical(store.ontologyReadingBudget(prior)).copyToByteArray()))
          .put("maxNewStarts", 2 * count).put("maxConcurrency", parallel ? 2 : 1);
      authorization.putArray("entryIds").add("b".repeat(64));
      shared = store.bindAuthorizedReadingCampaign(prior, authorization);
    }
    boolean currentRecheck="CURRENT_NO_REPLAY".equals(malformedStage);
    var calls = new java.util.concurrent.atomic.AtomicInteger();
    var readsEntered = new java.util.concurrent.CountDownLatch(parallel ? 2 : 0);
    StructuredModelProvider provider = new StructuredModelProvider() {
      public StructuredModelResponse generate(StructuredModelRequest r) { throw new AssertionError("Raw observer required"); }
      public StructuredModelResponse generate(StructuredModelRequest request,
          java.util.function.Consumer<org.sourceanalysis.app.adapter.provider.StructuredModelRawCapture> observer) {
        calls.incrementAndGet();
        ObjectNode actual = (ObjectNode) JSON.parseStrictJson(request.untrustedInputJson());
        assertThat(actual.path("schemaVersion").asText()).isEqualTo(malformedStage != null && malformedStage.startsWith("GUIDED")
            ? "ontology-issue-guided-native-reading" : "ontology-native-reading-review-material");
        if(currentRecheck) {
          assertThat(actual.path("questions")).hasSize(1);assertThat(actual.at("/questions/0/targetRefs/0").asText()).isEqualTo("record:0");
          assertThat(actual.path("records")).hasSize(3);
        }
        ObjectNode response;
        if (request.taskKind().equals("ONTOLOGY_SCOPED_READ")) {
          readsEntered.countDown();
          try { if (!readsEntered.await(5, java.util.concurrent.TimeUnit.SECONDS)) throw new AssertionError("Independent native READ scopes did not enter the existing pool concurrently"); }
          catch (InterruptedException interrupted) { throw new AssertionError(interrupted); }
          response = answer(actual);
          if ("FACT".equals(malformedStage)) {
            var statement = ((com.fasterxml.jackson.databind.node.ArrayNode) response.at("/questionAnswers/question:0/items"))
                .addObject().put("mode", "NEW_STATEMENT").putObject("statement")
                .put("kind", "RELATION_FACT").put("targetRef", "record:0").put("relationKind", "ASSOCIATION")
                .put("fromRef", "record:0").put("toRef", "record:1").put("scope", "registered purpose")
                .put("text", "An ordinary association supported by the selected source.");
            statement.putArray("evidence").addObject().put("unitRef", "unit:one").put("startLine", 1).put("endLine", 1);
          }
          if ("FACET".equals(malformedStage)) {
            var statement = ((com.fasterxml.jackson.databind.node.ArrayNode) response.at("/questionAnswers/question:2/items"))
                .addObject().put("mode", "NEW_STATEMENT").putObject("statement")
                .put("kind", "RELATION_FACET").put("targetRef", "record:2").put("ownerRelationRef", "record:2")
                .put("facet", "CONNECTION").put("scope", "registered purpose").put("text", "Exact stored reference fields.");
            statement.putArray("operationRefs");
            statement.putArray("connections").addObject().put("sourceField", "sourceId").put("targetField", "id").put("meaning", "Stored reference");
            statement.putArray("evidence").addObject().put("unitRef", "unit:one").put("startLine", 1).put("endLine", 1);
          }
        }
        else {
          response = N.objectNode().put("schemaVersion", "ontology-native-reading-review-response").put("taskRef", request.taskId());
          var reviews = response.putObject("atomicReviews");
          for (var atom : actual.path("atoms")) reviews.putObject(atom.path("atomRef").asText())
              .put("decision", "ACCEPT").put("reason", "Independent evidence agrees")
              .putArray("evidence").addObject().put("unitRef", "unit:one").put("startLine", 1).put("endLine", 1);
          if ("REJECT".equals(malformedStage))
            ((ObjectNode) reviews.elements().next()).put("decision", "REJECT").put("reason", "This member is not supported by its evidence");
          var unanswered = response.putObject("unansweredRequirements");
          for (var question : actual.path("questions")) unanswered.putArray(question.path("questionRef").asText());
        }
        if (malformedStage != null && malformedStage.startsWith("GUIDED")) {
          response.put("schemaVersion", "ontology-issue-guided-native-response");
          if (response.has("atomicReviews")) {
            for (var review : response.path("atomicReviews")) ((ObjectNode) review).putArray("issues");
            if ("GUIDED_CHECK_ISSUE".equals(malformedStage)) {
              ObjectNode review = (ObjectNode) response.path("atomicReviews").elements().next();
              review.put("decision", "REJECT").put("reason", "The current meaning is unsupported");
              review.withArray("issues").addObject().put("targetRef", "record:0").put("fieldPath", "/meaning")
                  .put("problemCode", "GENERIC").put("text", "The meaning exceeds the supplied implementation").putArray("operationRefs");
            }
          }
        }
        if ("scope:0".equals(actual.path("scopeRef").asText())
            && (("READ".equals(malformedStage) && request.taskKind().equals("ONTOLOGY_SCOPED_READ"))
                || ("CHECK".equals(malformedStage) && request.taskKind().equals("ONTOLOGY_SCOPED_CHECK"))))
          response = N.objectNode();
        if ("PRIVATE".equals(malformedStage) && request.taskKind().equals("ONTOLOGY_SCOPED_READ"))
          ((ObjectNode) response.at("/questionAnswers/question:0/items/0/statement")).put("text", "/Users/private/should-stay-private");
        var raw = JSON.encodeCanonical(response);
        observer.accept(org.sourceanalysis.app.adapter.provider.StructuredModelRawCapture.fromActual(raw));
        return new StructuredModelResponse(raw, new ModelRuntimeIdentityV1("scripted", "luna", "low", "read-only"));
      }
    };
    var refiner = new OntologyBusinessRefiner(provider,
        new org.sourceanalysis.app.runtime.modeljob.BoundedModelJobExecutor(parallel ? 2 : 1, java.util.Map.of("ontology-refinement", parallel ? 2 : 1)), store);
    var goals = N.arrayNode();
    for (int i = 0; i < count; i++) {
      String scope = "scope:" + i;
      ObjectNode goal = goals.addObject().put("scopeRef", scope).put("initialStage", "READ").putNull("stableIdentity").put("nextRound", 1);
      ObjectNode material = input(3).put("scopeRef", scope), map = binding("READ", "native-read");
      ((ObjectNode) map.path("scopedReadingTask")).put("scopeRef", scope);
      if (malformedStage != null && malformedStage.startsWith("GUIDED")) {
        material.put("schemaVersion", "ontology-issue-guided-native-reading");
        ((ObjectNode) map.path("scopedReadingTask")).put("protocolVersion", "issue-guided-native-review");
      }
      if ("FACET".equals(malformedStage)) {
        ((ObjectNode) material.at("/records/1")).put("category", "objects");
        ((ObjectNode) material.at("/records/2")).put("category", "relations");
        ((ObjectNode) material.at("/records/2/value/definition")).put("fromRef", "record:0").put("toRef", "record:1");
        ((com.fasterxml.jackson.databind.node.ArrayNode) material.at("/allowedChanges/2/statementKinds")).add("RELATION_FACET");
      }
      if ("FACT".equals(malformedStage)) {
        ((ObjectNode) material.at("/records/1")).put("category", "objects");
        ((com.fasterxml.jackson.databind.node.ArrayNode) material.at("/allowedChanges/0/statementKinds")).add("RELATION_FACT");
      }
      if (campaign) { map.putArray("supplementAuthorization"); map.putObject("supplementUnits"); }
      goal.set("input", material); goal.set("sourceMap", map);
    }
    if(currentRecheck) {
      var parent=N.objectNode();var members=parent.putObject("nativeReviews").putArray("members");
      for(var record:goals.at("/0/input/records"))members.addObject().put("recordRef",record.path("recordRef").asText()).put("disposition","CANDIDATE");
      ((ObjectNode)goals.at("/0/sourceMap")).putObject("savedNativeProposal").put("sourceRun","must never be used for this new read");
      var prepare=OntologyReviewedComposition.class.getDeclaredMethod("prepareCurrentReviewGoals",com.fasterxml.jackson.databind.node.ArrayNode.class,ObjectNode.class,java.util.List.class,boolean.class);
      prepare.setAccessible(true);prepare.invoke(null,goals,parent,java.util.List.of("record:0"),true);
    }
    int limit = campaign ? 2 * count : 4;
    var loop = new OntologyRecordCorrectionLoop(store);
    var scopeInput = new OntologyRefinementInput.Scope("selected", java.util.List.of("local:one"));
    var budget = new OntologyRefinementInput.Budget("bounded", limit, parallel ? 2 : 1, 0);
    ObjectNode report;
    if (parallel || currentRecheck) {
      try {
        var method = OntologyRecordCorrectionLoop.class.getMethod("executeNativeReviewBatch",
            org.sourceanalysis.app.artifact.AnalysisRunId.class, OntologyRefinementInput.Scope.class,
            OntologyRefinementInput.Budget.class, org.sourceanalysis.app.runtime.modeljob.PrivateModelJobResultStore.ReadingBudgetBinding.class,
            OntologyBusinessRefiner.class, com.fasterxml.jackson.databind.node.ArrayNode.class, int.class);
        report = (ObjectNode) method.invoke(loop, run, scopeInput, budget, shared, refiner, goals, limit);
      } catch (NoSuchMethodException missing) { throw new AssertionError("Native scopes need existing-pool bounded READ and CHECK batch execution", missing); }
    } else report = loop.executeScopedLive(run, scopeInput, budget, shared, refiner, goals, limit);
    int expectedStarts = 2 * count - ("READ".equals(malformedStage) ? 1 : 0);
    assertThat(calls).hasValue(expectedStarts);
    assertThat(report.path("newModelStarts").asInt()).isEqualTo(expectedStarts);
    for (var disposition : report.path("dispositions")) {
      String expected = malformedStage != null && !Set.of("FACT", "FACET", "GUIDED", "COMPLETION_DRIFT", "CURRENT_NO_REPLAY").contains(malformedStage) && disposition.path("scopeRef").asText().equals("scope:0")
          ? "READ".equals(malformedStage) ? "PROPOSAL_NOT_COMPLETE" : Set.of("REJECT", "GUIDED_CHECK_ISSUE").contains(malformedStage) ? "CORRECTION_ORIGIN_REQUIRED" : "PRIVATE".equals(malformedStage) ? "CHECKED" : "CHECK_NOT_COMPLETE" : "CHECKED";
      assertThat(disposition.path("state").asText()).isEqualTo(expected);
    }
    assertThat(report.at("/sessions/0/readings")).hasSize(2);
    assertThat(store.ontologyReadingBudget(shared).path("observedStarts").asInt()).isEqualTo(expectedStarts);
    if("COMPLETION_DRIFT".equals(malformedStage)) {
      String task=report.path("tasks").get(0).asText();
      String fp=store.readOntologyStarted(task).orElseThrow().path("inputFingerprint").asText();
      String key=store.ontologyReadingAttemptKey("ontology-refinement",task,fp);
      java.nio.file.Files.delete(journal.resolve("ontology-reading-budgets-v2").resolve(shared.cohortId()).resolve("finished").resolve(key+".json"));
      var sameShared=shared;
      assertThatThrownBy(()->OntologyRecordCorrectionLoop.reopenScopedLiveSessions(store,run,goals,report,sameShared,limit)).isInstanceOf(RuntimeException.class);
      return;
    }
    if (count == 1 && !currentRecheck) {
      ObjectNode nativeView = N.objectNode(); var effective = nativeView.putObject("effectiveCatalog");
      var values = effective.putArray("records"); var origins = nativeView.putArray("origins");
      for (var selected : goals.at("/0/input/records")) {
        var definition = selected.at("/value/definition").deepCopy();
        ObjectNode record = ((ObjectNode) definition).put("id", selected.path("recordRef").asText())
            .put("kind", selected.path("category").asText()); values.add(record);
        var category = selected.path("category").asText();
        if (!effective.has(category)) effective.putArray(category);
        ((com.fasterxml.jackson.databind.node.ArrayNode) effective.path(category)).add(record.deepCopy());
        ObjectNode origin = origins.addObject().put("recordRef", selected.path("recordRef").asText())
            .put("nativeValueSha256", OntologyPublicationSupport.sha256Hex(JSON.encodeCanonical(selected.at("/value/definition")).copyToByteArray()));
        origin.set("nativeRef", selected.at("/value/nativeRef").deepCopy());
      }
      ObjectNode before = nativeView.deepCopy();
      java.lang.reflect.Method projection;
      try { projection = OntologyReviewedComposition.class.getDeclaredMethod("projectNativeReviewedMembers", ObjectNode.class, com.fasterxml.jackson.databind.node.ArrayNode.class); }
      catch (NoSuchMethodException missing) { throw new AssertionError("Native member reviews need finite adoption independent of old sealed catalogs", missing); }
      projection.setAccessible(true);
      ObjectNode after = (ObjectNode) projection.invoke(null, nativeView, report.path("sessions"));
      assertThat(nativeView).isEqualTo(before);
      assertThat(after.at("/nativeReviews/members")).hasSize(3);
      int adopted = 0;
      for (var review : after.at("/nativeReviews/members")) if (review.path("disposition").asText().equals("ADOPTED")) adopted++;
      assertThat(adopted).isEqualTo(Set.of("REJECT", "PRIVATE", "GUIDED_CHECK_ISSUE").contains(malformedStage == null ? "" : malformedStage) ? 2 : 3);
      if ("GUIDED_CHECK_ISSUE".equals(malformedStage)) {
        assertThat(after.at("/nativeReviews/detectedIssues")).hasSize(1);
        assertThat(after.at("/nativeReviews/detectedIssues/0/issue/fieldPath").asText()).isEqualTo("/meaning");
        assertThat(after.at("/nativeReviews/detectedIssues/0/verdict/decision").asText()).isEqualTo("REJECT");
      }
      assertThat(after.toString()).doesNotContain("/Users/private/");
      ObjectNode preserved = after.deepCopy(); preserved.remove("nativeReviews");
      if ("FACT".equals(malformedStage)) {
        assertThat(after.at("/scopedRelations/adoptedItems")).hasSize(1);
        assertThat(after.at("/scopedRelations/adoptedItems/0/fromRef").asText()).isEqualTo("record:0");
        assertThat(after.at("/scopedRelations/adoptedItems/0/toRef").asText()).isEqualTo("record:1");
        preserved.remove("scopedRelations");
      }
      if ("FACET".equals(malformedStage)) {
        assertThat(after.at("/scopedRelations/facets")).hasSize(1);
        assertThat(after.at("/scopedRelations/facets/0/ownerRelationRef").asText()).isEqualTo("record:2");
        assertThat(after.at("/scopedRelations/facets/0/fromRef").asText()).isEqualTo("record:0");
        assertThat(after.at("/scopedRelations/facets/0/toRef").asText()).isEqualTo("record:1");
        preserved.remove("scopedRelations");
      }
      assertThat(preserved).isEqualTo(before);
      if(malformedStage==null) {
        ObjectNode current=nativeView.deepCopy();
        ObjectNode inherited=current.putObject("nativeReviews").putArray("members").addObject()
            .put("recordRef","record:already-reviewed").put("disposition","ADOPTED").put("originalReceipt","retained");
        current.putObject("nativeCorrections").putObject("currentDefinitions")
            .set("record:0",goals.at("/0/input/records/0/value/definition").deepCopy());
        ((ObjectNode)current.at("/origins/0")).put("nativeValueSha256","f".repeat(64));
        var oldProjection=(ObjectNode)projection.invoke(null,current,report.path("sessions"));
        assertThat(oldProjection.at("/nativeReviews/members/0/reason").asText()).isEqualTo("NATIVE_DEFINITION_DRIFT");
        var currentProjection=OntologyReviewedComposition.class.getDeclaredMethod("projectNativeReviewedMembers",
            ObjectNode.class,com.fasterxml.jackson.databind.node.ArrayNode.class,boolean.class);
        currentProjection.setAccessible(true);
        var appended=(ObjectNode)currentProjection.invoke(null,current,report.path("sessions"),true);
        assertThat(appended.at("/nativeReviews/members")).hasSize(4);
        assertThat(appended.at("/nativeReviews/members/0")).isEqualTo(inherited);
        assertThat(appended.at("/nativeReviews/members/1/disposition").asText()).isEqualTo("ADOPTED");
        assertThat(appended.path("origins")).isEqualTo(current.path("origins"));
        var drift=current.deepCopy();((ObjectNode)drift.at("/nativeCorrections/currentDefinitions/record:0")).put("meaning","different value");
        var refused=(ObjectNode)currentProjection.invoke(null,drift,report.path("sessions"),true);
        assertThat(refused.at("/nativeReviews/members/1/reason").asText()).isEqualTo("NATIVE_DEFINITION_DRIFT");
        assertThatThrownBy(()->currentProjection.invoke(null,appended,report.path("sessions"),true))
            .hasCauseInstanceOf(IllegalArgumentException.class);
      }
      ObjectNode unresolved = nativeView.deepCopy();
      unresolved.putArray("projectionIssues").addObject().put("recordRef", "record:2")
          .put("reason", "DIRECTION_ENDPOINT_MAPPING_INVALID");
      ObjectNode isolated = (ObjectNode) projection.invoke(null, unresolved, report.path("sessions"));
      for (var member : isolated.at("/nativeReviews/members")) {
        if (member.path("recordRef").asText().equals("record:2")) {
          assertThat(member.path("disposition").asText()).isEqualTo("CANDIDATE");
          assertThat(member.path("reason").asText()).isEqualTo("NATIVE_PROJECTION_INCOMPLETE");
        } else {
          var priorReview = java.util.stream.StreamSupport.stream(after.at("/nativeReviews/members").spliterator(), false)
              .filter(v -> v.path("recordRef").equals(member.path("recordRef"))).findFirst().orElseThrow();
          assertThat(member).isEqualTo(priorReview);
        }
      }
    }
    if (campaign) {
      if (limit > 10) assertThatThrownBy(() -> OntologyRecordCorrectionLoop.reopenScopedLiveSessions(store, run, goals, report))
          .isInstanceOf(IllegalArgumentException.class);
      java.lang.reflect.Method reopen;
      try { reopen = OntologyRecordCorrectionLoop.class.getMethod("reopenScopedLiveSessions",
          org.sourceanalysis.app.runtime.modeljob.PrivateModelJobResultStore.class,
          org.sourceanalysis.app.artifact.AnalysisRunId.class, com.fasterxml.jackson.databind.node.ArrayNode.class,
          ObjectNode.class, org.sourceanalysis.app.runtime.modeljob.PrivateModelJobResultStore.ReadingBudgetBinding.class, int.class); }
      catch (NoSuchMethodException absent) { throw new AssertionError("Authorized native sessions need their exact frozen start bound on reopen", absent); }
      assertThat(reopen.invoke(null, store, run, goals, report, shared, limit)).isEqualTo(report.path("sessions"));
      java.lang.reflect.Method observations;
      try { observations = OntologyRecordCorrectionLoop.class.getMethod("reopenScopedLiveObservations",
          org.sourceanalysis.app.runtime.modeljob.PrivateModelJobResultStore.class,
          org.sourceanalysis.app.artifact.AnalysisRunId.class, com.fasterxml.jackson.databind.node.ArrayNode.class,
          ObjectNode.class, org.sourceanalysis.app.runtime.modeljob.PrivateModelJobResultStore.ReadingBudgetBinding.class, int.class); }
      catch (NoSuchMethodException absent) { throw new AssertionError("Native campaign dispositions need the same bounded independent reconstruction", absent); }
      assertThat((com.fasterxml.jackson.databind.node.ArrayNode) observations.invoke(null, store, run, goals, report, shared, limit)).hasSize(count);
    }
  }

  static ObjectNode input(int count) {
    ObjectNode value = N.objectNode().put("schemaVersion", "ontology-native-reading-review-material")
        .put("taskRef", "native-read").put("scopeRef", "scope:one").put("sourceBasis", "snapshot:neutral");
    var records = value.putArray("records"); var questions = value.putArray("questions"); var permissions = value.putArray("allowedChanges");
    for (int i = 0; i < count; i++) {
      String ref = "record:" + i;
      String category = i == 0 ? "objects" : i == 1 ? "identities" : "properties";
      var nativeValue = records.addObject().put("recordRef", ref).put("category", category).putObject("value");
      nativeValue.putObject("definition").put("meaning", "Saved native definition");
      nativeValue.putObject("nativeRef").put("taskRef", "local:one").put("category", category.equals("objects") ? "entities" : category)
          .put("path", "/ontology/" + (category.equals("objects") ? "entities" : category) + "/" + i);
      ObjectNode q = questions.addObject().put("questionRef", "question:" + i).put("problem", "Review this registered member");
      q.putArray("targetRefs").add(ref); q.putArray("requestedFacets").add("MEMBER_REVIEW"); q.putArray("operationRefs");
      var p = permissions.addObject().put("recordRef", ref); p.putArray("fields"); p.putArray("statementKinds").add("MEMBER_REVIEW");
    }
    var context = value.putObject("taskContexts").putObject("local:one");
    context.putObject("entityAliases"); context.putObject("endpointScopes"); context.putObject("relationBindings");
    value.putArray("acceptedRecords"); value.putArray("sourceMenu");
    value.putArray("sourceUnits").addObject().put("sourceRef", "source:one").put("text", "A registered request has a number and an amount.");
    value.putArray("codeUnits").addObject().put("unitRef", "unit:one").put("sourceRef", "source:one").put("startLine", 1).put("endLine", 1);
    return value;
  }
  static ObjectNode binding(String stage, String task) {
    ObjectNode value = N.objectNode(), b = value.putObject("scopedReadingTask");
    b.put("taskKey", task).put("stage", stage).put("scopeRef", "scope:one").put("protocolVersion", "native-first-reading-review");
    b.putArray("scopeTaskRefs").add("local:one");
    b.putObject("modelConfiguration").put("model", "luna").put("reasoningEffort", "low").put("serviceTier", "fast").put("fastMode", true);
    return value;
  }
  static ObjectNode answer(ObjectNode input) {
    ObjectNode value = N.objectNode().put("schemaVersion", "ontology-native-reading-review-response").put("taskRef", input.path("taskRef").asText());
    ObjectNode answers = value.putObject("questionAnswers");
    for (var question : input.path("questions")) {
      ObjectNode a = answers.putObject(question.path("questionRef").asText()).put("outcome", "ANSWERED"); a.putArray("missingSources");
      var statement = a.putArray("items").addObject().put("mode", "NEW_STATEMENT").putObject("statement")
          .put("kind", "MEMBER_REVIEW").put("targetRef", question.at("/targetRefs/0").asText())
          .put("disposition", "KEEP").put("problemCode", "NONE").putNull("field")
          .put("scope", "registered purpose").put("text", "Definition matches the supplied material.");
      statement.putArray("evidence").addObject().put("unitRef", "unit:one").put("startLine", 1).put("endLine", 1);
    }
    return value;
  }
}
