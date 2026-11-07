package org.sourceanalysis.app.analysis.knowledge;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.node.ObjectNode;
import com.fasterxml.jackson.databind.JsonNode;
import java.lang.reflect.InvocationTargetException;
import java.util.Base64;
import com.fasterxml.jackson.databind.node.ArrayNode;
import org.sourceanalysis.app.artifact.CanonicalJsonCodec;
import org.junit.jupiter.api.Test;

/** Synthetic native evidence is required before any live amendment can be projected. */
class OntologyScopedLiveAdoptionTest {
  @Test
  void emptyNativeSessionsCannotAuthorizeAnAmendment() {
    var fixture = OntologyReviewedCompositionTest.fixture();
    ObjectNode input = OntologyReviewedCompositionTest.N.objectNode()
        .put("schemaVersion", "ontology-scoped-reading-input-v1")
        .put("sourceSnapshotId", fixture.sources().snapshotId());
    input.putObject("recordPreimages");
    input.set("sourceUnits", fixture.input().path("sourceUnits").deepCopy());
    input.putArray("sessions"); input.putArray("executionTaskRefs");
    assertThatThrownBy(() -> project(fixture.view(), input, fixture.sources()))
        .isInstanceOf(IllegalArgumentException.class);
  }

  @Test
  void nativeProposalAndIndependentCheckCanBeAdopted() {
    var f = liveFixture();
    ObjectNode result = project(f.base().view(), f.input(), f.base().sources());
    assertThat(result.at("/effectiveCatalog/objects/0/meaning").asText()).isEqualTo("A supported meaning");
    assertThat(result.at("/scopedRelations/liveAmendments")).hasSize(1);
    assertThat(result.at("/scopedRelations/adoptedItems/0/itemRef").asText()).isEqualTo("preserved");
    assertThat(f.base().view().at("/effectiveCatalog/objects/0/meaning").asText()).isEqualTo("Before");
  }

  @Test
  void laterCorrectionCanAmendUntouchedSiblingOnSameRecord() {
    assertSiblingCorrection("A supported meaning");
  }

  @Test
  void acceptedNoOpStillLocksFieldAgainstLaterOverwrite() {
    assertSiblingCorrection("Before");
  }

  private void assertSiblingCorrection(String acceptedMeaning) {
    var f=liveFixture(); ArrayNode rows=(ArrayNode)f.input().at("/sessions/0/readings");
    ((ArrayNode)f.input().path("executionTaskRefs")).add("correct-task").add("check-correction-task");
    ObjectNode read=readInput((ObjectNode)rows.get(0)); ((ArrayNode)read.at("/allowedChanges/0/fields")).add("name");
    ObjectNode proposal=(ObjectNode)rows.get(0).at("/outcome/response").deepCopy(); ObjectNode answer=(ObjectNode)proposal.path("questionAnswers").elements().next();
    ((ObjectNode)answer.at("/items/0/statement")).put("value",acceptedMeaning);
    ObjectNode second=(ObjectNode)answer.path("items").get(0).deepCopy(); ((ObjectNode)second.path("statement")).put("field","name").put("value","Earlier rejected name");
    ((ArrayNode)answer.path("items")).add(second);
    ObjectNode readMap=(ObjectNode)rows.get(0).at("/outcome/metadata/sourceMap").deepCopy(); rows.set(0,nativeRow("READ",read,readMap,proposal));
    ObjectNode check=readInput((ObjectNode)rows.get(1)); ((ArrayNode)check.at("/allowedChanges/0/fields")).add("name");
    check.set("actualProposal",proposal); ArrayNode atoms=OntologyRefinementMaterial.scopedLiveAtoms(proposal); check.set("atoms",atoms);
    ObjectNode review=(ObjectNode)rows.get(1).at("/outcome/response").deepCopy(), reviews=(ObjectNode)review.path("atomicReviews");
    ObjectNode verdict=(ObjectNode)reviews.elements().next().deepCopy(); reviews.removeAll();
    reviews.set(atoms.get(0).path("atomRef").asText(),verdict); reviews.set(atoms.get(1).path("atomRef").asText(),verdict.deepCopy().put("decision","REJECT"));
    ObjectNode checkMap=(ObjectNode)rows.get(1).at("/outcome/metadata/sourceMap").deepCopy(); rows.set(1,nativeRow("CHECK",check,checkMap,review));
    ObjectNode correction=read.deepCopy().put("schemaVersion","scoped-atomic-correction-material-v2").put("taskRef","correct-task");
    correction.set("priorProposal",proposal.deepCopy()); correction.putArray("errors"); correction.putArray("lockedRecordRefs");
    ObjectNode correctMap=readMap.deepCopy(); ((ObjectNode)correctMap.path("scopedReadingTask")).put("stage","CORRECT").put("taskKey","correct-task").putArray("scopeTaskRefs").add("correct-task");
    ObjectNode corrected=proposal.deepCopy().put("schemaVersion","scoped-atomic-correction-response-v2").put("taskRef","correct-task");
    ObjectNode correctedAnswer=(ObjectNode)corrected.path("questionAnswers").elements().next(); ((ArrayNode)correctedAnswer.path("items")).remove(0);
    ((ObjectNode)correctedAnswer.at("/items/0/statement")).put("value","Corrected name");
    ObjectNode overwrite=(ObjectNode)answer.path("items").get(0).deepCopy();
    ((ObjectNode)overwrite.path("statement")).put("value","Overwrite already accepted meaning");
    ((ArrayNode)correctedAnswer.path("items")).add(overwrite);
    rows.add(nativeRow("CORRECT",correction,correctMap,corrected));
    ObjectNode check2=check.deepCopy().put("taskRef","check-correction-task"); check2.set("actualProposal",corrected);
    ArrayNode atoms2=OntologyRefinementMaterial.scopedLiveAtoms(corrected); check2.set("atoms",atoms2);
    ObjectNode review2=review.deepCopy().put("taskRef","check-correction-task"), reviews2=(ObjectNode)review2.path("atomicReviews"); reviews2.removeAll(); reviews2.set(atoms2.get(0).path("atomRef").asText(),verdict.deepCopy());
    reviews2.set(atoms2.get(1).path("atomRef").asText(),verdict.deepCopy());
    ObjectNode checkMap2=checkMap.deepCopy(); ((ObjectNode)checkMap2.path("scopedReadingTask")).put("taskKey","check-correction-task").putArray("scopeTaskRefs").add("check-correction-task");
    rows.add(nativeRow("CHECK",check2,checkMap2,review2));
    ObjectNode result=project(f.base().view(),f.input(),f.base().sources());
    assertThat(result.at("/effectiveCatalog/objects/0/meaning").asText()).isEqualTo(acceptedMeaning);
    assertThat(result.at("/effectiveCatalog/objects/0/name").asText()).isEqualTo("Corrected name");
    assertThat(result.at("/scopedRelations/liveAmendments")).hasSize(2);
  }

  @Test
  void executionTaskListMustUniquelyCoverBothPairJobs() {
    var missing=liveFixture(); ((ArrayNode)missing.input().path("executionTaskRefs")).remove(1);
    assertThatThrownBy(() -> project(missing.base().view(),missing.input(),missing.base().sources())).isInstanceOf(IllegalArgumentException.class);
    var duplicate=liveFixture(); ((ArrayNode)duplicate.input().path("executionTaskRefs")).add("read-task");
    assertThatThrownBy(() -> project(duplicate.base().view(),duplicate.input(),duplicate.base().sources())).isInstanceOf(IllegalArgumentException.class);
  }

  @Test
  void rawDriftIsRejectedOnReconstruction() {
    var f = liveFixture();
    ((ObjectNode) f.input().at("/sessions/0/readings/0/raw")).put("capturedUtf8Base64", Base64.getEncoder().encodeToString("{}".getBytes(java.nio.charset.StandardCharsets.UTF_8)));
    assertThatThrownBy(() -> project(f.base().view(), f.input(), f.base().sources())).isInstanceOf(IllegalArgumentException.class);
  }

  @Test
  void staleBeforeAndChangedFrozenSourceAreRejected() {
    var f = liveFixture();
    ((ObjectNode)f.base().view().at("/effectiveCatalog/objects/0")).put("meaning", "Concurrent change");
    assertThatThrownBy(() -> project(f.base().view(), f.input(), f.base().sources())).isInstanceOf(IllegalArgumentException.class);
    var g = liveFixture();
    ((ObjectNode)g.input().at("/sourceUnits/0")).put("sourceSha256", "0".repeat(64));
    assertThatThrownBy(() -> project(g.base().view(), g.input(), g.base().sources())).isInstanceOf(IllegalArgumentException.class);
  }

  @Test
  void matchingTypedAndGenericAliasesAreAmendedTogether() {
    var f=aliasedFixture(); ObjectNode before=f.base().view().deepCopy();
    ObjectNode result=project(f.base().view(),f.input(),f.base().sources());
    assertThat(result.at("/effectiveCatalog/objects/0/meaning").asText()).isEqualTo("A supported meaning");
    assertThat(result.at("/effectiveCatalog/records/0")).isEqualTo(result.at("/effectiveCatalog/objects/0"));
    assertThat(result.at("/effectiveCatalog/objects/1")).isEqualTo(before.at("/effectiveCatalog/objects/1"));
    assertThat(f.base().view()).isEqualTo(before);
  }

  @Test
  void mismatchedSameBucketOrCrossCategoryAliasesAreRejected() {
    var mismatch=aliasedFixture(); ((ObjectNode)mismatch.base().view().at("/effectiveCatalog/records/0")).put("meaning","different payload");
    assertThatThrownBy(() -> project(mismatch.base().view(),mismatch.input(),mismatch.base().sources())).isInstanceOf(IllegalArgumentException.class);
    var duplicate=aliasedFixture(); ObjectNode catalog=duplicate.base().view().withObject("/effectiveCatalog");
    catalog.withArray("objects").add(catalog.at("/objects/0").deepCopy());
    assertThatThrownBy(() -> project(duplicate.base().view(),duplicate.input(),duplicate.base().sources())).isInstanceOf(IllegalArgumentException.class);
    var cross=aliasedFixture(); ObjectNode crossCatalog=cross.base().view().withObject("/effectiveCatalog");
    crossCatalog.putArray("properties").addObject().put("id","entry").put("kind","properties").put("meaning","Before");
    assertThatThrownBy(() -> project(cross.base().view(),cross.input(),cross.base().sources())).isInstanceOf(IllegalArgumentException.class);
  }

  private static LiveFixture aliasedFixture() {
    var f=liveFixture(); ObjectNode catalog=f.base().view().withObject("/effectiveCatalog");
    ObjectNode target=(ObjectNode)catalog.at("/objects/0"); target.put("kind","objects");
    catalog.withArray("records").add(target.deepCopy());
    ((ObjectNode)f.input().path("recordPreimages")).put("entry",OntologyReviewedCompositionTest.canonicalHash(target));
    ArrayNode rows=(ArrayNode)f.input().at("/sessions/0/readings");
    for (int i=0;i<rows.size();i++) {
      ObjectNode row=(ObjectNode)rows.get(i), material=readInput(row); ((ObjectNode)material.at("/records/0")).set("value",target.deepCopy());
      ObjectNode map=(ObjectNode)row.at("/outcome/metadata/sourceMap").deepCopy(), response=(ObjectNode)row.at("/outcome/response").deepCopy();
      rows.set(i,nativeRow(i==0?"READ":"CHECK",material,map,response));
    }
    return f;
  }

  @Test
  void nativePropertyAmendmentUsesTheExistingPropertyRecord() {
    var f = liveFixture("properties", "property-1");
    ObjectNode result = project(f.base().view(), f.input(), f.base().sources());
    assertThat(result.at("/effectiveCatalog/properties/0/meaning").asText()).isEqualTo("A supported meaning");
  }

  @Test
  void typedPropertyInGenericRecordsBucketIsAmended() {
    var f=liveFixture("properties", "property-1");
    ObjectNode catalog=f.base().view().withObject("/effectiveCatalog");
    ObjectNode property=(ObjectNode)catalog.path("properties").get(0).deepCopy(); property.put("kind","properties");
    catalog.remove("properties"); catalog.withArray("records").add(property);
    ((ObjectNode)f.input().path("recordPreimages")).put("property-1",OntologyReviewedCompositionTest.canonicalHash(property));
    ArrayNode rows=(ArrayNode)f.input().at("/sessions/0/readings");
    for (int i=0;i<rows.size();i++) {
      ObjectNode row=(ObjectNode)rows.get(i), material=readInput(row); ((ObjectNode)material.at("/records/0")).set("value",property.deepCopy());
      ObjectNode map=(ObjectNode)row.at("/outcome/metadata/sourceMap").deepCopy(), response=(ObjectNode)row.at("/outcome/response").deepCopy();
      rows.set(i,nativeRow(i==0?"READ":"CHECK",material,map,response));
    }
    assertThat(project(f.base().view(),f.input(),f.base().sources()).at("/effectiveCatalog/records/0/meaning").asText()).isEqualTo("A supported meaning");
  }

  @Test
  void rejectedSiblingDoesNotEraseAcceptedItem() {
    var f=liveFixture(); ArrayNode rows=(ArrayNode)f.input().at("/sessions/0/readings");
    ObjectNode read=readInput((ObjectNode)rows.get(0)), proposal=(ObjectNode)rows.get(0).at("/outcome/response").deepCopy();
    ObjectNode answer=(ObjectNode)proposal.path("questionAnswers").elements().next();
    ObjectNode sibling=(ObjectNode)answer.path("items").get(0).deepCopy();
    ((ObjectNode)sibling.path("statement")).put("value","Rejected interpretation"); ((ArrayNode)answer.path("items")).add(sibling);
    ObjectNode sourceMap=(ObjectNode)rows.get(0).at("/outcome/metadata/sourceMap").deepCopy(); rows.set(0,nativeRow("READ",read,sourceMap,proposal));
    ObjectNode check=readInput((ObjectNode)rows.get(1)), review=(ObjectNode)rows.get(1).at("/outcome/response").deepCopy();
    check.set("actualProposal",proposal); ArrayNode atoms=OntologyRefinementMaterial.scopedLiveAtoms(proposal); check.set("atoms",atoms);
    ObjectNode reviews=(ObjectNode)review.path("atomicReviews"); ObjectNode first=(ObjectNode)reviews.elements().next().deepCopy(); reviews.removeAll();
    reviews.set(atoms.get(0).path("atomRef").asText(),first); ObjectNode second=first.deepCopy().put("decision","REJECT");
    reviews.set(atoms.get(1).path("atomRef").asText(),second);
    ObjectNode checkMap=(ObjectNode)rows.get(1).at("/outcome/metadata/sourceMap").deepCopy(); rows.set(1,nativeRow("CHECK",check,checkMap,review));
    ObjectNode result=project(f.base().view(),f.input(),f.base().sources());
    assertThat(result.at("/effectiveCatalog/objects/0/meaning").asText()).isEqualTo("A supported meaning");
    assertThat(result.at("/scopedRelations/liveAmendments")).hasSize(1);
    assertThat(result.at("/scopedRelations/liveCandidates/1/disposition").asText()).isEqualTo("ISOLATED");
  }

  @Test
  void checkForDifferentActualProposalIsRejected() {
    var f=liveFixture(); ArrayNode rows=(ArrayNode)f.input().at("/sessions/0/readings"); ObjectNode check=readInput((ObjectNode)rows.get(1));
    ObjectNode changed=(ObjectNode)check.path("actualProposal").deepCopy(); ObjectNode answer=(ObjectNode)changed.path("questionAnswers").elements().next();
    ((ObjectNode)answer.at("/items/0/statement")).put("value","Different proposal"); check.set("actualProposal",changed);
    ArrayNode atoms=OntologyRefinementMaterial.scopedLiveAtoms(changed); check.set("atoms",atoms);
    ObjectNode review=(ObjectNode)rows.get(1).at("/outcome/response").deepCopy(), reviews=(ObjectNode)review.path("atomicReviews");
    JsonNode verdict=reviews.elements().next().deepCopy(); reviews.removeAll(); reviews.set(atoms.get(0).path("atomRef").asText(),verdict);
    ObjectNode map=(ObjectNode)rows.get(1).at("/outcome/metadata/sourceMap").deepCopy(); rows.set(1,nativeRow("CHECK",check,map,review));
    assertThatThrownBy(() -> project(f.base().view(),f.input(),f.base().sources())).isInstanceOf(IllegalArgumentException.class);
  }

  @Test
  void alteredCheckAtomCannotAuthenticate() {
    var f=liveFixture(); ObjectNode row=(ObjectNode)f.input().at("/sessions/0/readings/1"); ObjectNode check=readInput(row);
    ((ObjectNode)check.at("/atoms/0/value/statement")).put("value","Altered atom");
    ((ObjectNode)row.at("/outcome/request")).put("inputBase64",Base64.getEncoder().encodeToString(CODEC.encodeCanonical(check).copyToByteArray()));
    assertThatThrownBy(() -> project(f.base().view(),f.input(),f.base().sources())).isInstanceOf(IllegalArgumentException.class);
  }

  @Test
  void sameJobCannotCheckItself() {
    var f=liveFixture(); ArrayNode rows=(ArrayNode)f.input().at("/sessions/0/readings");
    ObjectNode check=readInput((ObjectNode)rows.get(1)).put("taskRef","read-task");
    ObjectNode map=(ObjectNode)rows.get(1).at("/outcome/metadata/sourceMap").deepCopy();
    ((ObjectNode)map.path("scopedReadingTask")).put("taskKey","read-task").putArray("scopeTaskRefs").add("read-task");
    ObjectNode review=(ObjectNode)rows.get(1).at("/outcome/response").deepCopy(); review.put("taskRef","read-task");
    rows.set(1,nativeRow("CHECK",check,map,review));
    assertThatThrownBy(() -> project(f.base().view(),f.input(),f.base().sources())).isInstanceOf(IllegalArgumentException.class);
  }

  @Test
  void fieldsOutsideFrozenPermissionAreRejected() {
    var f=liveFixture(); ArrayNode rows=(ArrayNode)f.input().at("/sessions/0/readings");
    ObjectNode read=readInput((ObjectNode)rows.get(0)), proposal=(ObjectNode)rows.get(0).at("/outcome/response").deepCopy();
    ObjectNode answer=(ObjectNode)proposal.path("questionAnswers").elements().next(); ((ObjectNode)answer.at("/items/0/statement")).put("field","name");
    ObjectNode map=(ObjectNode)rows.get(0).at("/outcome/metadata/sourceMap").deepCopy(); rows.set(0,nativeRow("READ",read,map,proposal));
    assertThatThrownBy(() -> project(f.base().view(),f.input(),f.base().sources())).isInstanceOf(IllegalArgumentException.class);
  }

  private static ObjectNode readInput(ObjectNode row) {
    byte[] bytes=Base64.getDecoder().decode(row.at("/outcome/request/inputBase64").asText());
    return (ObjectNode)CODEC.parseStrictJson(org.sourceanalysis.app.artifact.ImmutableBytes.copyOf(bytes));
  }

  record LiveFixture(OntologyReviewedCompositionTest.Fixture base, ObjectNode input) {}
  private static final CanonicalJsonCodec CODEC = new CanonicalJsonCodec();

  static LiveFixture liveFixture() { return liveFixture("objects", "entry"); }
  static LiveFixture liveFixture(String category, String ref) {
    var f = OntologyReviewedCompositionTest.fixture();
    ObjectNode record = "objects".equals(category) ? (ObjectNode)f.view().at("/effectiveCatalog/objects/0")
        : f.view().withObject("/effectiveCatalog").putArray(category).addObject().put("id",ref).put("name","Synthetic");
    record.put("meaning", "Before");
    ObjectNode layer=f.view().putObject("scopedRelations").put("schemaVersion", "ontology-scoped-relation-view-v2");
    layer.putArray("adoptedItems").addObject().put("itemRef", "preserved");
    ObjectNode input = OntologyReviewedCompositionTest.N.objectNode().put("schemaVersion", "ontology-scoped-reading-input-v1")
        .put("sourceSnapshotId", f.sources().snapshotId());
    input.putArray("executionTaskRefs").add("read-task").add("check-task");
    input.putObject("recordPreimages").put(ref, OntologyReviewedCompositionTest.canonicalHash(record));
    input.set("sourceUnits", f.input().path("sourceUnits").deepCopy());
    ObjectNode sourceMap = OntologyScopedLiveMaterialTest.sourceMap("READ");
    ObjectNode material = OntologyScopedLiveMaterialTest.input("READ");
    material.put("taskRef", "read-task").put("sourceBasis", f.sources().snapshotId());
    ((ObjectNode)sourceMap.path("scopedReadingTask")).put("taskKey", "read-task");
    ((ObjectNode)sourceMap.path("scopedReadingTask")).putArray("scopeTaskRefs").add("read-task");
    ObjectNode menu = (ObjectNode) material.at("/records/0"); menu.put("recordRef",ref).put("category",category); menu.set("value",record.deepCopy());
    ObjectNode question = (ObjectNode)material.at("/questions/0"); question.putArray("targetRefs").add(ref);
    ObjectNode allowed = (ObjectNode)material.at("/allowedChanges/0"); allowed.put("recordRef", ref);
    ObjectNode source = (ObjectNode)material.at("/sourceUnits/0"); source.put("sourceRef", "source-1").put("text", "entry.setSessionId(session.getId());");
    ObjectNode unit = (ObjectNode)material.at("/codeUnits/0"); unit.put("unitRef", "source-1::source").put("sourceRef", "source-1").put("startLine", 1).put("endLine", 1);
    ObjectNode proposal=OntologyReviewedCompositionTest.N.objectNode().put("schemaVersion","ontology-scoped-relation-response-v2").put("taskRef","read-task");
    ObjectNode answer=proposal.putObject("questionAnswers").putObject(question.path("questionRef").asText()).put("outcome","PROPOSE");
    ObjectNode statement=answer.putArray("items").addObject().put("mode","NEW_STATEMENT").putObject("statement");
    statement.put("kind","RECORD_FIELD").put("targetRef",ref).put("field","meaning").put("value","A supported meaning").put("scope","selected scope");
    statement.putArray("evidence").addObject().put("unitRef","source-1::source").put("startLine",1).put("endLine",1);
    answer.putArray("missingSources");
    ObjectNode checkInput=material.deepCopy().put("schemaVersion","scoped-atomic-review-material-v2").put("taskRef","check-task");
    checkInput.set("actualProposal",proposal.deepCopy()); ArrayNode atoms=OntologyRefinementMaterial.scopedLiveAtoms(proposal); checkInput.set("atoms",atoms);
    ObjectNode checkMap=sourceMap.deepCopy(); ((ObjectNode)checkMap.path("scopedReadingTask")).put("taskKey","check-task").put("stage","CHECK");
    ((ObjectNode)checkMap.path("scopedReadingTask")).putArray("scopeTaskRefs").add("check-task");
    ObjectNode review=OntologyReviewedCompositionTest.N.objectNode().put("schemaVersion","scoped-atomic-review-response-v2").put("taskRef","check-task");
    ObjectNode verdict=review.putObject("atomicReviews").putObject(atoms.get(0).path("atomRef").asText()).put("decision","ACCEPT").put("reason","Supported by source");
    verdict.putArray("evidence").addObject().put("unitRef","source-1::source").put("startLine",1).put("endLine",1);
    review.putObject("unansweredRequirements").putArray(question.path("questionRef").asText());
    ObjectNode session=input.putArray("sessions").addObject().put("sessionRef","session-1"); session.putArray("questionRefs").add(question.path("questionRef").asText());
    ArrayNode rows=session.putArray("readings"); rows.add(nativeRow("READ",material,sourceMap,proposal)); rows.add(nativeRow("CHECK",checkInput,checkMap,review));
    return new LiveFixture(f,input);
  }

  static ObjectNode nativeRow(String stage,ObjectNode input,ObjectNode sourceMap,ObjectNode response) {
    var prepared=OntologyRefinementMaterial.prepareScopedLive(stage,input,sourceMap); var request=prepared.request();
    ObjectNode task=(ObjectNode)sourceMap.path("scopedReadingTask"); String fingerprint=OntologyBusinessRefiner.fingerprint(request,task);
    byte[] bytes=CODEC.encodeCanonical(response).copyToByteArray();
    ObjectNode wrapper=OntologyReviewedCompositionTest.N.objectNode(), outcome=wrapper.putObject("outcome");
    outcome.put("schemaVersion","ontology-refinement-reading-result-v1").put("taskKey",request.taskId()).put("kind",request.taskKind());
    outcome.putObject("request").put("schemaVersion","ontology-refinement-request-v1").put("taskId",request.taskId()).put("taskKind",request.taskKind())
        .put("systemInstructions",request.systemInstructions()).put("inputBase64",Base64.getEncoder().encodeToString(request.untrustedInputJson().copyToByteArray()))
        .put("schemaBase64",Base64.getEncoder().encodeToString(request.outputJsonSchema().copyToByteArray())).put("maxOutputBytes",request.maxOutputBytes()).put("presentedUtf8Bytes",request.presentedUtf8Bytes());
    outcome.putObject("rawResponse").put("status","COMPLETE").put("actualBytes",bytes.length).put("retentionLimitBytes",8L*1048576);
    outcome.set("response",response.deepCopy()); outcome.putArray("diagnostics");
    ObjectNode metadata=outcome.putObject("metadata").put("inputFingerprint",fingerprint).put("providerBindingKey","provider").put("quotaScope","quota")
        .put("requestStarted",true).put("requestEnded",true).put("structureValid",true).put("rawCaptureStatus","COMPLETE");
    metadata.set("modelConfiguration",task.path("modelConfiguration").deepCopy());metadata.set("frozenTask",task.deepCopy());metadata.set("sourceMap",sourceMap.deepCopy());
    metadata.putObject("returnedRuntimeIdentity").put("upstreamProvider","synthetic").put("model","luna").put("reasoningEffort","low").put("sandbox","synthetic");
    ObjectNode started=wrapper.putObject("started").put("schemaVersion","ontology-refinement-started-v1").put("taskKey",request.taskId()).put("kind",request.taskKind())
        .put("inputFingerprint",fingerprint).put("providerBindingKey","provider").put("quotaScope","quota").put("maxAttempts",1);
    started.set("modelConfiguration",task.path("modelConfiguration").deepCopy());
    wrapper.putObject("raw").put("schemaVersion","ontology-raw-capture-v1").put("status","COMPLETE").put("actualBytes",bytes.length)
        .put("retentionLimitBytes",8L*1048576).put("capturedUtf8Base64",Base64.getEncoder().encodeToString(bytes));
    return wrapper;
  }

  static ObjectNode project(ObjectNode view, ObjectNode input,
      org.sourceanalysis.app.analysis.inventory.VerifiedSourceTextSet sources) {
    try {
      var method = OntologyReviewedComposition.class.getDeclaredMethod("projectNativeScopedReadings",
          ObjectNode.class, ObjectNode.class,
          org.sourceanalysis.app.analysis.inventory.VerifiedSourceTextSet.class);
      method.setAccessible(true);
      return (ObjectNode) method.invoke(null, view, input, sources);
    } catch (InvocationTargetException failure) {
      if (failure.getCause() instanceof RuntimeException cause) throw cause;
      throw new AssertionError(failure.getCause());
    } catch (ReflectiveOperationException failure) {
      throw new AssertionError("Native scoped adoption is missing", failure);
    }
  }
}
