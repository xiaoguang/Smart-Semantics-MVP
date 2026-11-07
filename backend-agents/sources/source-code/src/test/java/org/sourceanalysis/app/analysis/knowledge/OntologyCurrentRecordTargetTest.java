package org.sourceanalysis.app.analysis.knowledge;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.function.Consumer;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.sourceanalysis.app.adapter.provider.StructuredModelRawCapture;
import org.sourceanalysis.app.analysis.inventory.VerifiedSourceTextDocument;
import org.sourceanalysis.app.analysis.inventory.VerifiedSourceTextSet;
import org.sourceanalysis.app.artifact.AnalysisRunId;
import org.sourceanalysis.app.artifact.ArtifactControls;
import org.sourceanalysis.app.artifact.ArtifactReference;
import org.sourceanalysis.app.artifact.CanonicalJsonCodec;
import org.sourceanalysis.app.artifact.ImmutableBytes;
import org.sourceanalysis.app.artifact.Sha256Digest;
import org.sourceanalysis.app.runtime.modeljob.PrivateModelJobResultStore;

/** Small saved journals and finite forward witnesses; no large real-material dependencies. */
class OntologyCurrentRecordTargetTest {
  private static final CanonicalJsonCodec JSON = new CanonicalJsonCodec();
  private static final String TASK = "bounded-build", SLOT = "slot-1";
  @TempDir Path temporary;

  @Test
  void authenticatesTwoActualOldPoliciesAndKeepsFailedTerminalHistoryWithoutNewRecipe() throws Exception {
    entry();
    try (HistoryFixture f = historyFixture()) {
      Object history = authenticate(f.rows, f.sources);
      assertThat((List<?>) getter(history, "recordedAttempts")).hasSize(2);
      assertThat((String) getter(history, "stableIdentity")).isEqualTo(f.policies.get(0).targets().get(0).stableIdentity());
      List<?> attempts = (List<?>) getter(history, "recordedAttempts");
      assertThat((Boolean) getter(attempts.get(0), "structureValid")).isFalse();
      assertThat((Boolean) getter(attempts.get(1), "structureValid")).isTrue();
    }
  }

  @Test
  void policyBytesAndEachOriginalCapMustMatchTheActualHistoricalPolicy() throws Exception {
    entry();
    try (HistoryFixture f = historyFixture()) {
      Object badBytes = recorded("old-1.json", ImmutableBytes.copyOf("{}".getBytes(StandardCharsets.UTF_8)),
          f.policies.get(0), f.originals.get(0), 1, f.attempts.get(0), f.stores.get(0));
      assertThatThrownBy(() -> authenticate(List.of(badBytes, f.rows.get(1)), f.sources)).isInstanceOf(IllegalArgumentException.class);
      Object wrongCap = recorded("old-1.json", JSON.encodeCanonical(f.policies.get(0).toJson()),
          f.policies.get(0), f.originals.get(1), 1, f.attempts.get(0), f.stores.get(0));
      assertThatThrownBy(() -> authenticate(List.of(wrongCap, f.rows.get(1)), f.sources)).isInstanceOf(IllegalArgumentException.class);
    }
  }

  @Test
  void historicalRawOrRoundDriftCannotBecomeAnAuthenticatedRetainedPatch() throws Exception {
    entry();
    try (HistoryFixture f = historyFixture()) {
      var a = f.attempts.get(1);
      var drift = new OntologyRecordCorrectionPolicy.HistoricalAttempt(a.priorRunId(), a.taskKey(), a.inputFingerprint(), a.outcomeSha256(), "0".repeat(64));
      Object row = recorded("old-2.json", JSON.encodeCanonical(f.policies.get(1).toJson()), f.policies.get(1), f.originals.get(1), 2, drift, f.stores.get(1));
      assertThatThrownBy(() -> authenticate(List.of(f.rows.get(0), row), f.sources)).isInstanceOf(IllegalArgumentException.class);
      assertThatThrownBy(() -> authenticate(List.of(f.rows.get(1), f.rows.get(0)), f.sources)).isInstanceOf(IllegalArgumentException.class);
    }
  }

  @Test
  void currentSourcesMustEqualTheAuthenticatedHistoricalSetIncludingAllDocumentBytes() throws Exception {
    entry();
    try (HistoryFixture f = historyFixture()) {
      Object history = authenticate(f.rows, f.sources);
      VerifiedSourceTextSet s = f.sources;
      VerifiedSourceTextDocument d = s.documents().get(0);
      var copied = new VerifiedSourceTextDocument(d.fileId(), d.path(), d.gitMode(), d.mediaType(),
          d.sizeBytes(), d.sha256(), ImmutableBytes.copyOf(d.rawUtf8().copyToByteArray()));
      var equivalent = new VerifiedSourceTextSet(s.snapshotId(), s.inventoryScopeKind(), s.repositoryCompletionEligible(),
          s.capabilityProfileRef(), s.sourceInventoryRef(), s.verifiedSnapshotRef(), s.controls(), List.of(copied));
      requireSources(history, equivalent);
      assertThat((String) getter(history, "originalAddress"))
          .isEqualTo("response-local:bounded-build:slot-1:relations:isolated-link");

      var wrongInventory = new ArtifactReference(s.sourceInventoryRef().artifactId(), new Sha256Digest("0".repeat(64)));
      var wrongControls = new ArtifactControls(new Sha256Digest("0".repeat(64)), s.controls().profileSha256(),
          s.controls().schemaBundleSha256(), s.controls().promptBundleSha256(), s.controls().artifactPolicyRegistryRef());
      byte[] changedBytes = d.rawUtf8().copyToByteArray(); changedBytes[0] ^= 1;
      var changedDocument = new VerifiedSourceTextDocument(d.fileId(), d.path(), d.gitMode(), d.mediaType(),
          changedBytes.length, new Sha256Digest(OntologyPublicationSupport.sha256Hex(changedBytes)), ImmutableBytes.copyOf(changedBytes));
      var wrongPath = new VerifiedSourceTextDocument(d.fileId(), "different/source.java", d.gitMode(), d.mediaType(),
          d.sizeBytes(), d.sha256(), d.rawUtf8());
      for (VerifiedSourceTextSet changed : List.of(
          new VerifiedSourceTextSet("snapshot:" + "0".repeat(64), s.inventoryScopeKind(), s.repositoryCompletionEligible(), s.capabilityProfileRef(), s.sourceInventoryRef(), s.verifiedSnapshotRef(), s.controls(), s.documents()),
          new VerifiedSourceTextSet(s.snapshotId(), "COMPLETE_CAPTURE", true, s.capabilityProfileRef(), s.sourceInventoryRef(), s.verifiedSnapshotRef(), s.controls(), s.documents()),
          new VerifiedSourceTextSet(s.snapshotId(), s.inventoryScopeKind(), s.repositoryCompletionEligible(), s.capabilityProfileRef(), wrongInventory, s.verifiedSnapshotRef(), s.controls(), s.documents()),
          new VerifiedSourceTextSet(s.snapshotId(), s.inventoryScopeKind(), s.repositoryCompletionEligible(), s.capabilityProfileRef(), s.sourceInventoryRef(), s.verifiedSnapshotRef(), wrongControls, s.documents()),
          new VerifiedSourceTextSet(s.snapshotId(), s.inventoryScopeKind(), s.repositoryCompletionEligible(), s.capabilityProfileRef(), s.sourceInventoryRef(), s.verifiedSnapshotRef(), s.controls(), List.of(wrongPath)),
          new VerifiedSourceTextSet(s.snapshotId(), s.inventoryScopeKind(), s.repositoryCompletionEligible(), s.capabilityProfileRef(), s.sourceInventoryRef(), s.verifiedSnapshotRef(), s.controls(), List.of(changedDocument)))) {
        assertThatThrownBy(() -> requireSources(history, changed)).isInstanceOf(IllegalArgumentException.class);
      }
    }
  }

  @Test
  void forwardProjectionPreservesFullNativeFieldsAndComparesItsPublicProjection() throws Exception {
    entry(); ForwardFixture f = forwardFixture();
    Object projected = forward(f);
    ObjectNode full = (ObjectNode) getter(projected, "full");
    assertThat(full.path("from").asText()).isEqualTo("old-from");
    assertThat(full.path("to").asText()).isEqualTo("old-to");
    assertThat(full.path("operation").asText()).isEqualTo("ENTITY_WRITE");
    assertThat(full.path("relationFacet").asText()).isEqualTo("action-result");
    assertThat(full.path("sourceReview").isObject()).isTrue();
    assertThat(full).isNotEqualTo(f.publicRecord);
    assertThat(f.plan.at("/decisions/0/expectedRecordSha256").asText()).isEqualTo(hash(f.nativeRecord));
    assertThat((ObjectNode) getter(projected, "publicRecord")).isEqualTo(f.publicRecord);
  }

  @Test
  void missingDependenciesForgedAcceptancesAndDefinitionDriftStopForwardAuthentication() throws Exception {
    entry();
    for (Consumer<ForwardFixture> mutation : List.<Consumer<ForwardFixture>>of(
        f -> f.dependencies.remove(0),
        f -> f.dependencies.add(f.dependencies.get(0).deepCopy()),
        f -> ((ObjectNode) f.plan.at("/decisions/0")).put("expectedRecordSha256", "0".repeat(64)),
        f -> ((ObjectNode) f.plan.at("/decisions/0")).put("disposition", "DEFER"),
        f -> f.definitions.get(0).put("name", "changed definition"),
        f -> f.operation.put("recordRef", "different-current-record"))) {
      ForwardFixture f = forwardFixture(); mutation.accept(f);
      assertThatThrownBy(() -> forward(f)).isInstanceOf(IllegalArgumentException.class);
    }
  }

  @Test
  void carryForwardRequiresEveryConsumedPathArrayMemberAndSourceReviewToRemainExact() throws Exception {
    entry(); ForwardFixture f = forwardFixture(); ObjectNode before = (ObjectNode) getter(forward(f), "full");
    ObjectNode changedMeaning = before.deepCopy().put("meaning", "new explanation");
    assertThat(dependencies(before)).isEqualTo(dependencies(changedMeaning));
    for (Consumer<ObjectNode> mutation : List.<Consumer<ObjectNode>>of(
        x -> x.put("from", "different endpoint"),
        x -> ((ObjectNode) x.path("referenceDirection")).put("toRef", "different endpoint"),
        x -> ((ObjectNode) x.path("connections").get(0)).put("holderRef", "different endpoint"),
        x -> x.withArray("connections").add(x.path("connections").get(0).deepCopy()),
        x -> x.withObject("sourceReview").put("state", "changed source scope"),
        x -> x.put("operation", "QUERY"))) {
      ObjectNode after = before.deepCopy(); mutation.accept(after);
      assertThat(dependencies(after)).isNotEqualTo(dependencies(before));
    }
  }

  private HistoryFixture historyFixture() throws Exception {
    Object material = privateCall(OntologyRefinementMaterialV2Test.class, "fixture");
    ObjectNode sourceActual = (ObjectNode) getter(material, "actualInput"), sourceMap = (ObjectNode) getter(material, "sourceMap"), template = (ObjectNode) getter(material, "task");
    var physical = OntologyCurrentPatchMaterialTest.fixture().sources();
    OntologyBoundedGeneratedOriginalTest helper = new OntologyBoundedGeneratedOriginalTest(); helper.temporary = temporary;
    Method make = helper.getClass().getDeclaredMethod("fixture", Consumer.class); make.setAccessible(true);
    Consumer<Object> addSources = d -> {
      try {
        ObjectNode actual = field(d, "actualInput"), reading = field(d, "reading"), raw = field(d, "rawLink");
        JsonNode slots = actual.path("targetSlots").deepCopy(); actual.removeAll(); actual.setAll(sourceActual.deepCopy()); actual.set("targetSlots", slots);
        ObjectNode map = sourceMap.deepCopy(); map.put("sourceKey", fieldString(d, "sourceKey")); map.set("targetSlots", slots.deepCopy());
        ObjectNode frozen = template.deepCopy().put("taskKey", TASK); frozen.putArray("scopeTaskRefs").add("local-a").add("reference-a");
        for (JsonNode s : frozen.path("sourceMenu")) ((ObjectNode) s).put("sourceTaskRef", "local-a").put("sourceKey", fieldString(d, "sourceKey"));
        map.set("refinementTask", frozen.deepCopy()); ((ObjectNode) reading.path("metadata")).set("frozenTask", frozen); ((ObjectNode) reading.path("metadata")).set("sourceMap", map);
        raw.putArray("support").addObject().put("sourceKey", "ticket-handler").put("quote", actual.path("bodyStore").get(0).path("text").asText());
      } catch (Exception failure) { throw new IllegalStateException(failure); }
    };
    Object bounded = invoke(make, helper, addSources);
    ObjectNode base = ((ObjectNode) getter(bounded, "policy")).deepCopy();
    List<OntologyRecordCorrectionPolicy> policies = new ArrayList<>(); List<OntologyRecordCorrectionLoop.VerifiedByTargetOriginal> originals = new ArrayList<>();
    List<PrivateModelJobResultStore> stores = new ArrayList<>(); List<OntologyRecordCorrectionPolicy.HistoricalAttempt> attempts = new ArrayList<>(); List<Object> rows = new ArrayList<>();
    ObjectNode recipes = (ObjectNode) base.at("/targets/0/recipes/0");
    ObjectNode minimal = (ObjectNode) recipes.path("taskTemplate"); ObjectNode task = template.deepCopy();
    task.put("taskKey", "old-patch-1").put("kind", "PATCH").put("round", 1).put("targetKind", "links")
        .put("targetKey", minimal.path("targetKey").asText()).put("preimageSha256", minimal.path("preimageSha256").asText());
    task.putArray("scopeTaskRefs").add("local-a").add("reference-a");
    for (JsonNode s : task.path("sourceMenu")) ((ObjectNode) s).put("sourceTaskRef", "local-a").put("sourceKey", base.path("sourceBasisKey").asText());
    task.set("candidateMenu", minimal.path("candidateMenu").deepCopy()); task.putArray("allowedFields").add("from").add("name").add("to"); task.putArray("editableConnectionIndices");
    task.putArray("recordKinds").add("links"); task.set("namedErrors",recipes.path("namedErrors").deepCopy()); recipes.set("taskTemplate", task);
    ArrayNode required = recipes.putArray("requiredSourceBlocks");
    for(JsonNode selection:task.path("sourceMenu"))required.addObject().put("sourceRef",selection.path("sourceRef").asText()).put("blockRef",selection.path("blockRef").asText());
    ObjectNode target = (ObjectNode) base.path("targets").get(0); target.putArray("allowedPatchFields").add("from").add("name").add("to");
    for (int round=1; round<=2; round++) {
      ObjectNode wire = base.deepCopy(); ObjectNode rs = (ObjectNode) wire.at("/targets/0/recipes/0");
      if (round==2) { ObjectNode r2 = rs.deepCopy().put("round",2); ((ObjectNode) r2.path("taskTemplate")).put("round",2).put("taskKey","old-patch-2"); ((ArrayNode) wire.at("/targets/0/recipes")).add(r2); }
      var policy = OntologyRecordCorrectionPolicy.reopenProtectedV4(wire);
      var original = OntologyRecordCorrectionLoop.verifyByTargetOriginal((OntologyGeneratedOriginReader.VerifiedFacts) getter(bounded,"origin"),
          (OntologySelectedCanonicalOutcomeReader.VerifiedSelection) getter(bounded,"local"), (OntologySelectedCanonicalOutcomeReader.VerifiedSelection) getter(bounded,"reference"), policy, (PrivateModelJobResultStore) getter(bounded,"jobs"));
      var recipe = policy.targets().get(0).recipes().get(round-1);
      var prepared = OntologyRefinementMaterial.prepareActualPatchV3(recipe.actualInput(),recipe.sourceMap(),new OntologyRefinementInput.Task(recipe.taskTemplate()),original);
      var run = AnalysisRunId.parse("analysis-run:"+String.valueOf(round+5).repeat(64));
      var journal = new PrivateModelJobResultStore(Files.createDirectory(temporary.resolve("old-journal-"+round)),run,"ontology-refinement");
      String fingerprint = OntologyBusinessRefiner.fingerprint(prepared.request(),recipe.taskTemplate()), key = prepared.request().taskId();
      journal.seedOntologyRefinementHistoricalRecordAttempt(policy.targets().get(0).stableIdentity(),round,3,run.value(),key,fingerprint);
      ObjectNode started = object().put("schemaVersion","ontology-refinement-started-v1").put("taskKey",key).put("kind","PATCH").put("inputFingerprint",fingerprint).put("maxAttempts",1).put("providerBindingKey","scripted").put("quotaScope","fixture"); started.set("modelConfiguration",recipe.taskTemplate().path("modelConfiguration").deepCopy());
      ObjectNode response=object().put("schemaVersion","ontology-refinement-response-v3").put("taskKey",key);ObjectNode patch=response.putObject("patch");patch.putArray("support").addObject().put("sourceKey","ticket-handler");
      JsonNode menu=recipe.taskTemplate().path("candidateMenu"); patch.putObject("changes").put("name","old-corrected-"+round).put("from",menu.get(0).path("key").asText()).put("to",menu.get(1).path("key").asText());response.putArray("readRequests");response.putArray("issues");
      byte[] raw=JSON.encodeCanonical(response).copyToByteArray();
      ObjectNode outcome=object().put("schemaVersion",OntologyRefinementInput.ReadingResult.VERSION).put("taskKey",key).put("kind","PATCH");
      outcome.set("request",request(prepared));outcome.set("response",response);outcome.putArray("diagnostics");outcome.putObject("rawResponse").put("status","COMPLETE").put("actualBytes",raw.length).put("retentionLimitBytes",StructuredModelRawCapture.RETENTION_LIMIT_BYTES);
      ObjectNode metadata=outcome.putObject("metadata").put("inputFingerprint",fingerprint).put("providerBindingKey","scripted").put("quotaScope","fixture").put("requestStarted",true).put("requestEnded",true).put("structureValid",round==2).put("rawCaptureStatus","COMPLETE");metadata.set("modelConfiguration",recipe.taskTemplate().path("modelConfiguration").deepCopy());metadata.set("frozenTask",recipe.taskTemplate());ObjectNode map=prepared.sourceMap();map.putObject("recordCorrection").put("stableIdentity",policy.targets().get(0).stableIdentity()).put("round",round);metadata.set("sourceMap",map);
      journal.writeOntologyStarted(key,started);journal.writeOntologyOutcome(key,outcome);journal.writeOntologyRaw(key,StructuredModelRawCapture.fromActual(ImmutableBytes.copyOf(raw)));
      var attempt=new OntologyRecordCorrectionPolicy.HistoricalAttempt(run.value(),key,fingerprint,hash(outcome),OntologyPublicationSupport.sha256Hex(raw));
      policies.add(policy);originals.add(original);stores.add(journal);attempts.add(attempt);rows.add(recorded("old-"+round+".json",JSON.encodeCanonical(policy.toJson()),policy,original,round,attempt,journal));
    }
    return new HistoryFixture((AutoCloseable) bounded,physical,policies,originals,stores,attempts,rows);
  }

  private static ForwardFixture forwardFixture() {
    ObjectNode nativeRecord=object().put("kind","relations").put("key","native-relation").put("name","relation").put("meaning","retained meaning").put("from","native-from").put("to","native-to");
    nativeRecord.putObject("sourceReview").put("state","SOURCE_REVIEWED").putArray("receipts");
    nativeRecord.putObject("referenceDirection").put("fromRef","native-from").put("toRef","native-to"); nativeRecord.putObject("businessDirection").put("fromRef","native-from").put("toRef","native-to");
    nativeRecord.putArray("connections").addObject().put("holderRef","native-from").put("holderField","foreignId").put("targetRef","native-to").put("targetIdentityField","id");
    ObjectNode origin=object();origin.putObject("checkpoint").put("fixture","origin");
    List<ObjectNode> dependencies=new ArrayList<>(List.of(object().put("key","native-from"),object().put("key","native-to")));
    List<ObjectNode> definitions=new ArrayList<>(List.of(object().put("id","old-from").put("name","from definition"),object().put("id","old-to").put("name","to definition")));
    ObjectNode plan=object();ArrayNode decisions=plan.putArray("decisions");
    for(int i=0;i<2;i++)decisions.addObject().put("decisionId","decision-"+i).put("targetKey","target").put("targetRecordRef","native-relation").put("expectedRecordSha256",hash(nativeRecord)).put("facet","ENDPOINT_DEFINITION").put("slot",i==0?"FROM":"TO").put("disposition","APPLY").put("proposalPointer","/byTarget/target/"+(i==0?"fromBinding":"toBinding")).put("targetDefinitionRef","priorView/"+(i==0?"old-from":"old-to")).put("expectedTargetDefinitionSha256",hash(definitions.get(i))).put("scopeRef","current/native-relation").put("reasonCode","SELECTED_EXISTING_PROPOSAL").putArray("evidenceRefs").add("proof-1");
    ObjectNode operation=object().put("kind","ENTITY_WRITE").put("recordRef",currentId(origin,"relations","native-relation")).put("coverage","NOT_VERIFIED");operation.putArray("filters");operation.putArray("sourceRefs").addObject().put("proofId","proof-1");
    ObjectNode full=OntologyCurrentRecordProjection.project(nativeRecord,origin,java.util.Map.of("native-from",currentId(origin,"objects","native-from"),"native-to",currentId(origin,"objects","native-to")),java.util.Map.of(currentId(origin,"objects","native-from"),"old-from",currentId(origin,"objects","native-to"),"old-to"),object().put("operation","ENTITY_WRITE").put("relationFacet","action-result"));
    ObjectNode envelope=object();envelope.putObject("presentationData");ObjectNode effective=envelope.putObject("effectiveCatalog");effective.putArray("objects").addAll(definitions);effective.putArray("relations").add(full);effective.putArray("records").add(full.deepCopy());envelope.putArray("dispositions");
    for(JsonNode decision:decisions)envelope.withArray("dispositions").addObject().put("kind","ADOPTION_DECISION").put("authority","VIEW_ADOPTION").put("decisionId",decision.path("decisionId").asText()).put("target","native-relation").put("status","APPLY").put("reasonCode","APPLIED");
    ObjectNode publicView=OntologyCatalogPublisher.publicCurrentBusinessViewV2(envelope);
    return new ForwardFixture(nativeRecord,origin,dependencies,plan,definitions,operation,publicView,(ObjectNode)publicView.at("/effectiveCatalog/relations/0"));
  }
  private static Object forward(ForwardFixture f) throws Exception { return invoke(entry().getDeclaredMethod("projectForward",ObjectNode.class,ObjectNode.class,List.class,ObjectNode.class,List.class,ObjectNode.class,ObjectNode.class),null,f.nativeRecord,f.origin,f.dependencies,f.plan,f.definitions,f.operation,f.publicView); }
  private static ObjectNode dependencies(ObjectNode full) throws Exception { return (ObjectNode) invoke(entry().getDeclaredMethod("dependencySnapshot",ObjectNode.class),null,full); }
  private static Object authenticate(List<?> rows, VerifiedSourceTextSet sources) throws Exception {return invoke(entry().getMethod("authenticateRecordedHistory",List.class,VerifiedSourceTextSet.class),null,rows,sources);}
  private static Object recorded(String name,ImmutableBytes bytes,OntologyRecordCorrectionPolicy policy,OntologyRecordCorrectionLoop.VerifiedByTargetOriginal original,int round,OntologyRecordCorrectionPolicy.HistoricalAttempt attempt,PrivateModelJobResultStore store) throws Exception {return Class.forName(entry().getName()+"$RecordedPatch").getConstructor(String.class,ImmutableBytes.class,OntologyRecordCorrectionPolicy.class,OntologyRecordCorrectionLoop.VerifiedByTargetOriginal.class,int.class,OntologyRecordCorrectionPolicy.HistoricalAttempt.class,PrivateModelJobResultStore.class).newInstance(name,bytes,policy,original,round,attempt,store);}
  private static Class<?> entry(){try{return Class.forName("org.sourceanalysis.app.analysis.knowledge.OntologyCurrentRecordTarget");}catch(ClassNotFoundException missing){throw new AssertionError("RED: authenticated current-record target factory is missing",missing);}}
  private static Object privateCall(Class<?> type,String name) throws Exception {Method m=type.getDeclaredMethod(name);m.setAccessible(true);return invoke(m,null);}
  private static Object getter(Object target,String name) throws Exception {Method m=target.getClass().getDeclaredMethod(name);m.setAccessible(true);return invoke(m,target);}
  private static void requireSources(Object history, VerifiedSourceTextSet sources) throws Exception {invoke(history.getClass().getMethod("requireCurrentSources", VerifiedSourceTextSet.class), history, sources);}
  private static ObjectNode field(Object target,String name) throws Exception {var f=target.getClass().getDeclaredField(name);f.setAccessible(true);return (ObjectNode)f.get(target);}
  private static String fieldString(Object target,String name) throws Exception {var f=target.getClass().getDeclaredField(name);f.setAccessible(true);return (String)f.get(target);}
  private static Object invoke(Method method,Object receiver,Object...args) throws Exception {method.setAccessible(true);try{return method.invoke(receiver,args);}catch(InvocationTargetException w){if(w.getCause() instanceof Exception e)throw e;if(w.getCause() instanceof Error e)throw e;throw w;}}
  private static ObjectNode request(OntologyRefinementInput.PreparedRead p){var r=p.request();return object().put("schemaVersion","ontology-refinement-request-v1").put("taskId",r.taskId()).put("taskKind",r.taskKind()).put("systemInstructions",r.systemInstructions()).put("inputBase64",Base64.getEncoder().encodeToString(r.untrustedInputJson().copyToByteArray())).put("schemaBase64",Base64.getEncoder().encodeToString(r.outputJsonSchema().copyToByteArray())).put("maxOutputBytes",r.maxOutputBytes()).put("presentedUtf8Bytes",r.presentedUtf8Bytes());}
  private static String currentId(ObjectNode o,String kind,String key){ObjectNode n=object().put("kind",kind).put("key",key);n.set("checkpoint",o.path("checkpoint"));return "current:"+hash(n);}
  private static String hash(JsonNode n){return OntologyPublicationSupport.sha256Hex(JSON.encodeCanonical(n).copyToByteArray());}
  private static ObjectNode object(){return JsonNodeFactory.instance.objectNode();}
  private record ForwardFixture(ObjectNode nativeRecord,ObjectNode origin,List<ObjectNode> dependencies,ObjectNode plan,List<ObjectNode> definitions,ObjectNode operation,ObjectNode publicView,ObjectNode publicRecord){}
  private record HistoryFixture(AutoCloseable bounded,VerifiedSourceTextSet sources,List<OntologyRecordCorrectionPolicy> policies,List<OntologyRecordCorrectionLoop.VerifiedByTargetOriginal> originals,List<PrivateModelJobResultStore> stores,List<OntologyRecordCorrectionPolicy.HistoricalAttempt> attempts,List<Object> rows) implements AutoCloseable{public void close() throws Exception{bounded.close();}}
}
